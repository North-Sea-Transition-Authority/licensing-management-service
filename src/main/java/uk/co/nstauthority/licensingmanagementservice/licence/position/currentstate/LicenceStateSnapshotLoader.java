package uk.co.nstauthority.licensingmanagementservice.licence.position.currentstate;

import jakarta.persistence.EntityManager;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.query.AuditEntity;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import uk.co.nstauthority.licensingmanagementservice.licence.position.ChronologicalPositionService;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChange;

@Component
class LicenceStateSnapshotLoader {

  private final EntityManager entityManager;
  private final ChronologicalPositionService chronologicalPositionService;

  LicenceStateSnapshotLoader(EntityManager entityManager, ChronologicalPositionService chronologicalPositionService) {
    this.entityManager = entityManager;
    this.chronologicalPositionService = chronologicalPositionService;
  }

  @Transactional(readOnly = true)
  public long countAuditRows() {
    var auditReader = AuditReaderFactory.get(entityManager);
    return countAuditRowsOf(auditReader, LicencePosition.class) +
        countAuditRowsOf(auditReader, LicencePositionChange.class);
  }

  private static long countAuditRowsOf(AuditReader auditReader, Class<?> entityClass) {
    // Only the audited entity, without joining its revision, and including the rows recording its deletion
    var selectEntitiesOnly = true;
    var selectDeletedEntities = true;
    return ((Number) auditReader.createQuery()
        .forRevisionsOfEntity(entityClass, selectEntitiesOnly, selectDeletedEntities)
        .addProjection(AuditEntity.revisionNumber().count())
        .getSingleResult())
        .longValue();
  }

  /**
   * Loads in a new transaction, so a caller's uncommitted changes never end up in the snapshot shared by every
   * request. The transaction is repeatable read, so the count, the positions and the changes all come from the same
   * point in time and a change committed part way through is never half applied.
   */
  @Transactional(readOnly = true, propagation = Propagation.REQUIRES_NEW, isolation = Isolation.REPEATABLE_READ)
  public LicenceStateSnapshot load() {
    var auditRowCount = countAuditRows();
    return LicenceStateSnapshot.of(
        auditRowCount,
        chronologicalPositionService.getAllLiveChronologicalPositionsByLicenceId()
    );
  }
}
