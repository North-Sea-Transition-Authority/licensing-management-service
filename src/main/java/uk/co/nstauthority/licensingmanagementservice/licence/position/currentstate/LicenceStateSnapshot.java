package uk.co.nstauthority.licensingmanagementservice.licence.position.currentstate;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.util.LicencePositionStateResolver;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.ChronologicalPosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.LicencePositionState;

/**
 * Every licence's state at its latest executed position, as at the moment it was built.
 *
 * @param auditRowCount the number of position and position change audit rows the snapshot was built from. A
 *                      different count in the database means the timeline has changed since.
 * @param currentStatesByLicenceId the state of every licence with an executed position whose state could be resolved
 * @param licenceIdsByLegalEntityId the licences each legal entity is involved in at their latest executed position,
 *                                  in any role
 */
record LicenceStateSnapshot(
    long auditRowCount,
    Map<Integer, LicencePositionState> currentStatesByLicenceId,
    Map<Integer, Set<Integer>> licenceIdsByLegalEntityId
) {

  private static final Logger LOGGER = LoggerFactory.getLogger(LicenceStateSnapshot.class);

  /**
   * Positions only record what changed, so each licence's state is folded from its full executed history. A licence
   * whose state cannot be resolved is left out, so one bad timeline does not stop every other licence being included.
   */
  static LicenceStateSnapshot of(long auditRowCount, Map<Integer, List<ChronologicalPosition>> positionsByLicenceId) {
    var statesByLicenceId = new HashMap<Integer, LicencePositionState>();
    positionsByLicenceId.forEach((licenceId, positions) -> {
      try {
        statesByLicenceId.put(
            licenceId,
            // Read only, as each state is shared by every request on the instance
            LicencePositionStateResolver.resolve(positions).currentState(positions.getLast().id()).asReadOnly()
        );
      } catch (RuntimeException exception) {
        LOGGER.error("Could not resolve the current state of licence {}, so it is left out of the licence state snapshot",
            licenceId, exception);
      }
    });

    var licenceIdsByLegalEntityId = new HashMap<Integer, Set<Integer>>();
    statesByLicenceId.forEach((licenceId, state) ->
        state.legalEntityOrganisationUnitIds().forEach(legalEntityId ->
            licenceIdsByLegalEntityId.computeIfAbsent(legalEntityId, id -> new HashSet<>()).add(licenceId)
        )
    );

    return new LicenceStateSnapshot(
        auditRowCount,
        Map.copyOf(statesByLicenceId),
        licenceIdsByLegalEntityId.entrySet().stream()
            .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, entry -> Set.copyOf(entry.getValue())))
    );
  }

  boolean isBuiltFrom(long currentAuditRowCount) {
    return auditRowCount == currentAuditRowCount;
  }

  int licenceCount() {
    return currentStatesByLicenceId.size();
  }

  Optional<LicencePositionState> getCurrentState(int licenceId) {
    return Optional.ofNullable(currentStatesByLicenceId.get(licenceId));
  }

  Set<Integer> getLicenceIdsInvolving(Collection<Integer> legalEntityIds) {
    return legalEntityIds.stream()
        .flatMap(legalEntityId -> licenceIdsByLegalEntityId.getOrDefault(legalEntityId, Set.of()).stream())
        .collect(Collectors.toUnmodifiableSet());
  }
}
