package uk.co.nstauthority.licensingmanagementservice.licence.position.currentstate;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.time.Month;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenceOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChangeTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.transaction.LicenceTransactionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.transaction.LicenceTransaction;
import uk.co.nstauthority.licensingmanagementservice.util.IntegrationTest;

@IntegrationTest
class LicenceStateSnapshotLoaderIntegrationTest {

  private static final int EXECUTED_LICENCE_ID = 9201;
  private static final int REMOVED_ONLY_LICENCE_ID = 9202;
  private static final int CORRECTED_LICENCE_ID = 9203;
  private static final int EXECUTED_ADMINISTRATOR_ID = 4242;
  private static final int REMOVED_ADMINISTRATOR_ID = 4343;
  private static final LocalDate FIRST_POSITION_DATE = LocalDate.of(2026, Month.JANUARY, 1);

  @Autowired
  private LicenceStateSnapshotLoader licenceStateSnapshotLoader;

  @Autowired
  private TransactionTemplate transactionTemplate;

  @Autowired
  private EntityManager em;

  // Committed for real, as Envers only writes audit rows on commit, so removed again in reverse order after each test
  private final List<Object> persistedEntities = new ArrayList<>();

  @AfterEach
  void tearDown() {
    transactionTemplate.executeWithoutResult(status -> persistedEntities.reversed()
        .forEach(entity -> em.remove(em.merge(entity))));
  }

  @Test
  void load_whenPositionsCommitted_thenCountsTheirAuditRowsAndOnlyIncludesExecutedPositions() {
    var auditRowCountBefore = licenceStateSnapshotLoader.countAuditRows();

    transactionTemplate.executeWithoutResult(status -> {
      var licenceTransaction = persist(LicenceTransactionTestUtil.newBuilder()
          .withId(null)
          .withRegulatorReference("XPT/9201")
          .build());
      persistPositionWithAdministrator(
          persist(licence(EXECUTED_LICENCE_ID)),
          licenceTransaction,
          FIRST_POSITION_DATE,
          LicencePositionStatus.EXECUTED,
          EXECUTED_ADMINISTRATOR_ID
      );
      persistPositionWithAdministrator(
          persist(licence(REMOVED_ONLY_LICENCE_ID)),
          licenceTransaction,
          FIRST_POSITION_DATE,
          LicencePositionStatus.REMOVED,
          REMOVED_ADMINISTRATOR_ID
      );
    });

    var result = licenceStateSnapshotLoader.load();

    assertThat(result.auditRowCount()).isEqualTo(auditRowCountBefore + 4);
    assertThat(result.getLicenceIdsInvolving(List.of(EXECUTED_ADMINISTRATOR_ID, REMOVED_ADMINISTRATOR_ID)))
        .isEqualTo(Set.of(EXECUTED_LICENCE_ID));
  }

  @Test
  void load_whenExecutedPositionFollowedByRemovedPosition_thenStateIsFromExecutedPosition() {
    transactionTemplate.executeWithoutResult(status -> {
      var licenceTransaction = persist(LicenceTransactionTestUtil.newBuilder()
          .withId(null)
          .withRegulatorReference("XPT/9203")
          .build());
      var licence = persist(licence(CORRECTED_LICENCE_ID));
      persistPositionWithAdministrator(
          licence,
          licenceTransaction,
          FIRST_POSITION_DATE,
          LicencePositionStatus.EXECUTED,
          EXECUTED_ADMINISTRATOR_ID
      );
      persistPositionWithAdministrator(
          licence,
          licenceTransaction,
          FIRST_POSITION_DATE.plusDays(1),
          LicencePositionStatus.REMOVED,
          REMOVED_ADMINISTRATOR_ID
      );
    });

    var result = licenceStateSnapshotLoader.load();

    assertThat(result.getLicenceIdsInvolving(List.of(EXECUTED_ADMINISTRATOR_ID))).isEqualTo(Set.of(CORRECTED_LICENCE_ID));
    assertThat(result.getLicenceIdsInvolving(List.of(REMOVED_ADMINISTRATOR_ID))).isEmpty();
  }

  private void persistPositionWithAdministrator(
      Licence licence,
      LicenceTransaction licenceTransaction,
      LocalDate positionDate,
      LicencePositionStatus status,
      int administratorId
  ) {
    var licencePosition = persist(LicencePositionTestUtil.newBuilder()
        .withId(null)
        .withLicence(licence)
        .withLicenceTransaction(licenceTransaction)
        .withPositionDate(positionDate)
        .withPositionOrder(1)
        .withStatus(status)
        .build());
    persist(LicencePositionChangeTestUtil.newBuilder()
        .withId(null)
        .withLicencePosition(licencePosition)
        .withOperations(List.of(LicenceOperation.newAdministratorChange().withOperator(administratorId).build()))
        .build());
  }

  private <T> T persist(T entity) {
    em.persist(entity);
    persistedEntities.add(entity);
    return entity;
  }

  private static Licence licence(int id) {
    return LicenceTestUtil.builder()
        .withId(id)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .withLicencePrefix("P")
        .withLicenceNumber(String.valueOf(id))
        .withLicenceReference("P" + id)
        .build();
  }
}
