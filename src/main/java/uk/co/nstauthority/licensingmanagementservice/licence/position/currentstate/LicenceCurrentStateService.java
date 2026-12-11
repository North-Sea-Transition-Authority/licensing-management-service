package uk.co.nstauthority.licensingmanagementservice.licence.position.currentstate;

import java.time.Duration;
import java.util.Collection;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.ReentrantLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

/**
 * The current state of every licence, held in memory so it is not folded from each licence's position timeline on
 * every request. The timeline stays the source of truth: the snapshot is rebuilt whenever the number of position
 * audit rows in the database differs from the number it was built from, so every instance picks up changes made by
 * any app instance.
 */
@Service
public class LicenceCurrentStateService {

  private static final Logger LOGGER = LoggerFactory.getLogger(LicenceCurrentStateService.class);

  private final LicenceStateSnapshotLoader licenceStateSnapshotLoader;
  private final ReentrantLock rebuildLock = new ReentrantLock();
  private final AtomicReference<LicenceStateSnapshot> snapshot = new AtomicReference<>();

  LicenceCurrentStateService(LicenceStateSnapshotLoader licenceStateSnapshotLoader) {
    this.licenceStateSnapshotLoader = licenceStateSnapshotLoader;
  }

  /**
   * Builds the snapshot in the background, so startup is not held up and the first search does not have to wait for it.
   */
  @EventListener(ApplicationReadyEvent.class)
  public void buildSnapshotOnStartup() {
    LOGGER.info("Building the licence state snapshot on startup");
    Thread.ofVirtual().name("licence-state-snapshot-startup").start(() -> {
      try {
        getSnapshot();
      } catch (RuntimeException exception) {
        LOGGER.error("Failed to build the licence state snapshot on startup", exception);
      }
    });
  }

  /**
   * The ids of the licences where any of the legal entities is involved at the licence's latest executed position -
   * e.g. as licence administrator, licensee, storage operator or equity holder.
   */
  public Set<Integer> getLicenceIdsInvolvingLegalEntities(Collection<Integer> legalEntityIds) {
    if (legalEntityIds.isEmpty()) {
      return Set.of();
    }
    return getSnapshot().getLicenceIdsInvolving(legalEntityIds);
  }

  private LicenceStateSnapshot getSnapshot() {
    var auditRowCount = licenceStateSnapshotLoader.countAuditRows();
    var currentSnapshot = snapshot.get();
    if (currentSnapshot != null && currentSnapshot.isBuiltFrom(auditRowCount)) {
      return currentSnapshot;
    }
    return rebuild(auditRowCount);
  }

  private LicenceStateSnapshot rebuild(long auditRowCount) {
    rebuildLock.lock();
    try {
      // Another thread may have rebuilt the snapshot while this one waited for the lock
      var currentSnapshot = snapshot.get();
      if (currentSnapshot != null && currentSnapshot.isBuiltFrom(auditRowCount)) {
        return currentSnapshot;
      }

      try {
        var startedAt = System.nanoTime();
        var rebuiltSnapshot = licenceStateSnapshotLoader.load();
        snapshot.set(rebuiltSnapshot);
        LOGGER.info(
            "Built the licence state snapshot of {} licences in {} ms",
            rebuiltSnapshot.licenceCount(),
            Duration.ofNanos(System.nanoTime() - startedAt).toMillis()
        );
        return rebuiltSnapshot;
      } catch (RuntimeException exception) {
        throw new IllegalStateException("The licence state snapshot could not be built", exception);
      }
    } finally {
      rebuildLock.unlock();
    }
  }
}
