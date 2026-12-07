package uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.assertj.core.api.Assertions.tuple;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Month;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceStatusType;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenceOperation;

class CsLicenceMapperTest {

  private static final String LICENCE_REFERENCE = "CS901";

  private static final String ORGANISATION_A = "00000001";
  private static final String ORGANISATION_B = "00000002";
  private static final String ORGANISATION_C = "00000003";

  private static final Map<String, Integer> ORGANISATION_UNIT_IDS = Map.of(
      ORGANISATION_A, 101,
      ORGANISATION_B, 102,
      ORGANISATION_C, 103
  );

  private static final LocalDate AWARD_DATE = LocalDate.of(2020, Month.JANUARY, 1);
  private static final LocalDate CHANGE_DATE = LocalDate.of(2024, Month.JUNE, 7);

  private final CsLicenceMapper csLicenceMapper = new CsLicenceMapper();

  @Test
  void map_whenLicenceIsAwardedToASoleLicensee_thenItHoldsTheWholeInterestAndIsOperator() {
    var award = CsChangeRowTestUtil.newBuilder()
        .changeId("CS/2020/1/1")
        .dateFinalised(AWARD_DATE)
        .licensees(CsPartyTestUtil.newBuilder().registeredNumber(ORGANISATION_A).build())
        .explorationOperators(CsPartyTestUtil.newBuilder().registeredNumber(ORGANISATION_A).build())
        .build();

    var result = map(List.of(award), List.of());

    var expected = CsImportPlanTestUtil.newBuilder()
        .licences(CsMappedLicenceTestUtil.newBuilder()
            .licenceReference(LICENCE_REFERENCE)
            .positions(CsMappedPositionTestUtil.newBuilder()
                .changeId("CS/2020/1/1")
                .positionDate(AWARD_DATE)
                .change(addLicensees(List.of(101), List.of()))
                .change(setEquity(101, "100"))
                .change(explorationOperator(101))
                .build())
            .status(LicenceStatusType.EXTANT)
            .statusDate(AWARD_DATE)
            .licenseeIds(101)
            .build())
        .build();
    assertThat(result).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void map_whenRowStillListsTheLeavingLicensee_thenOnlyTheHoldersOnTheChangeDateAreKept() {
    var award = CsChangeRowTestUtil.newBuilder()
        .changeId("CS/2020/1/1")
        .dateFinalised(AWARD_DATE)
        .licensees(CsPartyTestUtil.newBuilder()
            .registeredNumber(ORGANISATION_A)
            .beneficialInterest(new BigDecimal("100.00"))
            .startDate(AWARD_DATE)
            .build())
        .explorationOperators(CsPartyTestUtil.newBuilder()
            .registeredNumber(ORGANISATION_A)
            .startDate(AWARD_DATE)
            .build())
        .build();
    var assignment = CsChangeRowTestUtil.newBuilder()
        .changeId("CS/2024/1/1")
        .dateFinalised(CHANGE_DATE)
        .licensees(
            CsPartyTestUtil.newBuilder()
                .registeredNumber(ORGANISATION_A)
                .beneficialInterest(new BigDecimal("100.00"))
                .startDate(AWARD_DATE)
                .endDate(CHANGE_DATE)
                .build(),
            CsPartyTestUtil.newBuilder()
                .registeredNumber(ORGANISATION_B)
                .beneficialInterest(new BigDecimal("100.00"))
                .startDate(CHANGE_DATE)
                .build()
        )
        .explorationOperators(
            CsPartyTestUtil.newBuilder()
                .registeredNumber(ORGANISATION_A)
                .startDate(AWARD_DATE)
                .endDate(CHANGE_DATE)
                .build(),
            CsPartyTestUtil.newBuilder()
                .registeredNumber(ORGANISATION_B)
                .startDate(CHANGE_DATE)
                .build()
        )
        .build();

    var result = map(List.of(award, assignment), List.of());

    var expected = CsImportPlanTestUtil.newBuilder()
        .licences(CsMappedLicenceTestUtil.newBuilder()
            .licenceReference(LICENCE_REFERENCE)
            .positions(
                CsMappedPositionTestUtil.newBuilder()
                    .changeId("CS/2020/1/1")
                    .positionDate(AWARD_DATE)
                    .change(addLicensees(List.of(101), List.of()))
                    .change(setEquity(101, "100.00"))
                    .change(explorationOperator(101))
                    .build(),
                CsMappedPositionTestUtil.newBuilder()
                    .changeId("CS/2024/1/1")
                    .positionDate(CHANGE_DATE)
                    .change(addLicensees(List.of(102), List.of(101)))
                    .change(setEquity(101, "0"), setEquity(102, "100.00"))
                    .change(explorationOperator(102))
                    .build()
            )
            .status(LicenceStatusType.EXTANT)
            .statusDate(AWARD_DATE)
            .licenseeIds(102)
            .build())
        .build();
    assertThat(result).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void map_whenRowsAreOutOfDateOrder_thenPositionsFollowTheDateFinalised() {
    var laterChange = CsChangeRowTestUtil.newBuilder()
        .rowNumber(2)
        .changeId("CS/2024/1/1")
        .dateFinalised(CHANGE_DATE)
        .build();
    var earlierChange = CsChangeRowTestUtil.newBuilder()
        .rowNumber(3)
        .changeId("CS/2020/1/1")
        .dateFinalised(AWARD_DATE)
        .build();
    var sameDayChange = CsChangeRowTestUtil.newBuilder()
        .rowNumber(4)
        .changeId("CS/2024/2/1")
        .dateFinalised(CHANGE_DATE)
        .build();

    var result = map(List.of(laterChange, earlierChange, sameDayChange), List.of());

    assertThat(result.licences().getFirst().positions())
        .extracting(CsMappedPosition::changeId, CsMappedPosition::positionDate)
        .containsExactly(
            tuple("CS/2020/1/1", AWARD_DATE),
            tuple("CS/2024/1/1", CHANGE_DATE),
            tuple("CS/2024/2/1", CHANGE_DATE)
        );
  }

  @Test
  void map_whenStorageOperatorTakesOver_thenExplorationOperatorIsRemoved() {
    var award = CsChangeRowTestUtil.newBuilder()
        .changeId("CS/2020/1/1")
        .dateFinalised(AWARD_DATE)
        .licensees(CsPartyTestUtil.newBuilder().registeredNumber(ORGANISATION_A).build())
        .explorationOperators(CsPartyTestUtil.newBuilder()
            .registeredNumber(ORGANISATION_A)
            .startDate(AWARD_DATE)
            .build())
        .build();
    var storagePermit = CsChangeRowTestUtil.newBuilder()
        .changeId("CS/2024/1/1")
        .dateFinalised(CHANGE_DATE)
        .licensees(CsPartyTestUtil.newBuilder().registeredNumber(ORGANISATION_A).build())
        .explorationOperators(CsPartyTestUtil.newBuilder()
            .registeredNumber(ORGANISATION_A)
            .startDate(AWARD_DATE)
            .endDate(CHANGE_DATE)
            .build())
        .storageOperators(CsPartyTestUtil.newBuilder()
            .registeredNumber(ORGANISATION_A)
            .startDate(CHANGE_DATE)
            .build())
        .build();

    var result = map(List.of(award, storagePermit), List.of());

    var expected = CsMappedPositionTestUtil.newBuilder()
        .changeId("CS/2024/1/1")
        .positionDate(CHANGE_DATE)
        .change(explorationOperator(null))
        .change(LicenceOperation.newStorageOperatorOperation().withOperator(101).build())
        .build();
    assertThat(result.licences().getFirst().positions().getLast()).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void map_whenRowNamesNoOperators_thenOperatorsAreLeftAsTheyWere() {
    var award = CsChangeRowTestUtil.newBuilder()
        .changeId("CS/2020/1/1")
        .dateFinalised(AWARD_DATE)
        .licensees(CsPartyTestUtil.newBuilder().registeredNumber(ORGANISATION_A).build())
        .explorationOperators(CsPartyTestUtil.newBuilder().registeredNumber(ORGANISATION_A).build())
        .build();
    var clauseAmendment = CsChangeRowTestUtil.newBuilder()
        .rowNumber(3)
        .changeId("CS/2024/1/1")
        .dateFinalised(CHANGE_DATE)
        .licensees(CsPartyTestUtil.newBuilder().registeredNumber(ORGANISATION_A).build())
        .build();

    var result = map(List.of(award, clauseAmendment), List.of());

    var expectedPosition = CsMappedPositionTestUtil.newBuilder()
        .changeId("CS/2024/1/1")
        .positionDate(CHANGE_DATE)
        .build();
    assertThat(result.licences().getFirst().positions().getLast())
        .usingRecursiveComparison()
        .isEqualTo(expectedPosition);
    assertThat(result.warnings()).containsExactly(
        "CS901 CS/2024/1/1 (Changes row 3): names no operators, so the operators are left as they were"
    );
  }

  @Test
  void map_whenSeveralOperatorsAreCurrent_thenTheOneThatStartedLastIsUsed() {
    var award = CsChangeRowTestUtil.newBuilder()
        .changeId("CS/2020/1/1")
        .dateFinalised(CHANGE_DATE)
        .licensees(CsPartyTestUtil.newBuilder().registeredNumber(ORGANISATION_A).build())
        .explorationOperators(
            CsPartyTestUtil.newBuilder()
                .name("Operator A Limited")
                .registeredNumber(ORGANISATION_A)
                .startDate(AWARD_DATE)
                .build(),
            CsPartyTestUtil.newBuilder()
                .name("Operator B Limited")
                .registeredNumber(ORGANISATION_B)
                .startDate(CHANGE_DATE)
                .build()
        )
        .build();

    var result = map(List.of(award), List.of());

    assertThat(result.licences().getFirst().positions().getFirst().changes())
        .contains(List.of(explorationOperator(102)));
    assertThat(result.warnings()).containsExactly(
        "CS901 CS/2020/1/1 (Changes row 2): 2 exploration operators are current (Operator A Limited, "
            + "Operator B Limited); Operator B Limited, which started last, is used"
    );
  }

  @Test
  void map_whenBeneficialInterestsDoNotAddUp_thenWarns() {
    var award = CsChangeRowTestUtil.newBuilder()
        .changeId("CS/2020/1/1")
        .dateFinalised(AWARD_DATE)
        .licensees(
            CsPartyTestUtil.newBuilder()
                .registeredNumber(ORGANISATION_A)
                .beneficialInterest(new BigDecimal("33.33"))
                .build(),
            CsPartyTestUtil.newBuilder()
                .registeredNumber(ORGANISATION_B)
                .beneficialInterest(new BigDecimal("33.33"))
                .build(),
            CsPartyTestUtil.newBuilder()
                .registeredNumber(ORGANISATION_C)
                .beneficialInterest(new BigDecimal("33.33"))
                .build()
        )
        .build();

    var result = map(List.of(award), List.of());

    assertThat(result.warnings()).containsExactly(
        "CS901 CS/2020/1/1 (Changes row 2): the licensees' beneficial interests add up to 99.99%"
    );
  }

  @Test
  void map_whenALicenseeAmongSeveralHasNoInterest_thenItsInterestIsLeftAsItWas() {
    var award = CsChangeRowTestUtil.newBuilder()
        .changeId("CS/2020/1/1")
        .dateFinalised(AWARD_DATE)
        .licensees(
            CsPartyTestUtil.newBuilder()
                .registeredNumber(ORGANISATION_A)
                .beneficialInterest(new BigDecimal("50"))
                .build(),
            CsPartyTestUtil.newBuilder()
                .registeredNumber(ORGANISATION_B)
                .build()
        )
        .build();

    var result = map(List.of(award), List.of());

    assertThat(result.licences().getFirst().positions().getFirst().changes())
        .contains(List.of(setEquity(101, "50")));
    assertThat(result.warnings()).containsExactly(
        "CS901 CS/2020/1/1 (Changes row 2): no beneficial interest is given for licensee 00000002, so it is left as "
            + "it was"
    );
  }

  @Test
  void map_whenChangesAreCheckedAgainstTheCaseTracker_thenPendingChangesAreSkippedAndDifferencesWarned() {
    var award = CsChangeRowTestUtil.newBuilder()
        .rowNumber(2)
        .changeId("CS/2020/1/1")
        .dateFinalised(AWARD_DATE)
        .licensees(CsPartyTestUtil.newBuilder().registeredNumber(ORGANISATION_A).build())
        .build();
    var pendingInChanges = CsChangeRowTestUtil.newBuilder()
        .rowNumber(3)
        .changeId("CS/2024/1/1")
        .dateFinalised(null)
        .transactionStatus("Pending")
        .build();
    var pendingInTracker = CsChangeRowTestUtil.newBuilder()
        .rowNumber(4)
        .changeId("CS/2024/2/1")
        .dateFinalised(CHANGE_DATE)
        .build();
    var cases = List.of(
        CsCaseTestUtil.newBuilder()
            .rowNumber(7)
            .changeId("CS/2020/1/1")
            .licenceReference(LICENCE_REFERENCE)
            .status("Completed")
            .executionDate(AWARD_DATE.plusDays(1))
            .build(),
        CsCaseTestUtil.newBuilder()
            .rowNumber(8)
            .changeId("CS/2024/2/1")
            .licenceReference(LICENCE_REFERENCE)
            .status("Pending")
            .executionDate(null)
            .build(),
        CsCaseTestUtil.newBuilder()
            .rowNumber(9)
            .changeId("CS/2024/3/1")
            .licenceReference(LICENCE_REFERENCE)
            .status("Completed")
            .executionDate(CHANGE_DATE)
            .build(),
        CsCaseTestUtil.newBuilder()
            .rowNumber(10)
            .changeId("CS/2024/4/1")
            .licenceReference(LICENCE_REFERENCE)
            .status("Pending")
            .executionDate(null)
            .build()
    );

    var result = map(List.of(award, pendingInChanges, pendingInTracker), cases);

    assertThat(result.licences().getFirst().positions())
        .extracting(CsMappedPosition::changeId)
        .containsExactly("CS/2020/1/1");
    assertThat(result.skipped()).containsExactly(
        "CS901 CS/2024/1/1 (Changes row 3): pending in the Changes file",
        "CS901 CS/2024/2/1 (Changes row 4): pending in the Case Tracker"
    );
    assertThat(result.warnings()).containsExactly(
        "CS901 CS/2020/1/1 (Changes row 2): finalised on 2020-01-01, but the Case Tracker executed it on 2020-01-02",
        "CS901 CS/2024/3/1 (Case Tracker row 9): completed in the Case Tracker, but has no row in the Changes file"
    );
  }

  @ParameterizedTest
  @CsvSource({
      "Extant, WP Amendment, EXTANT, 2020-01-01",
      "Terminated, Full Surrender, SURRENDERED, 2024-06-07",
      "Terminated, Licence Division, SPLIT_AND_TERMINATED, 2024-06-07",
      "Surrendered, Full Surrender, SURRENDERED, 2024-06-07",
      "Expired, Licence event, EXPIRED, 2024-06-07",
      "Revoked, Licence event, REVOKED, 2024-06-07"
  })
  void map_whenLastChangeSetsTheLicenceStatus_thenLicenceTakesIt(
      String licenceStatus,
      String transactionType,
      LicenceStatusType expectedStatus,
      LocalDate expectedStatusDate
  ) {
    var award = CsChangeRowTestUtil.newBuilder()
        .changeId("CS/2020/1/1")
        .dateFinalised(AWARD_DATE)
        .build();
    var lastChange = CsChangeRowTestUtil.newBuilder()
        .rowNumber(3)
        .changeId("CS/2024/1/1")
        .dateFinalised(CHANGE_DATE)
        .transactionType(transactionType)
        .licenceStatus(licenceStatus)
        .build();

    var result = map(List.of(award, lastChange), List.of());

    assertThat(result.licences())
        .extracting(CsMappedLicence::status, CsMappedLicence::statusDate)
        .containsExactly(tuple(expectedStatus, expectedStatusDate));
  }

  @Test
  void map_whenTerminatedByAChangeWithNoMatchingStatus_thenRecordsItAsSurrenderedAndWarns() {
    var termination = CsChangeRowTestUtil.newBuilder()
        .changeId("CS/2020/1/1")
        .dateFinalised(AWARD_DATE)
        .transactionType("Licence Termination")
        .licenceStatus("Terminated")
        .build();

    var result = map(List.of(termination), List.of());

    assertThat(result.licences()).extracting(CsMappedLicence::status).containsExactly(LicenceStatusType.SURRENDERED);
    assertThat(result.warnings()).contains(
        "CS901 CS/2020/1/1 (Changes row 2): terminated by a 'Licence Termination', which has no matching status; "
            + "recorded as surrendered"
    );
  }

  @Test
  void map_whenChangesCannotBeCarriedAcross_thenReportsEveryProblem() {
    var notCarbonStorage = CsChangeRowTestUtil.newBuilder()
        .rowNumber(2)
        .changeId("CS/2020/1/1")
        .licenceReference("P1")
        .dateFinalised(AWARD_DATE)
        .build();
    var notFinalised = CsChangeRowTestUtil.newBuilder()
        .rowNumber(3)
        .changeId("CS/2020/2/1")
        .dateFinalised(null)
        .build();
    var first = CsChangeRowTestUtil.newBuilder()
        .rowNumber(4)
        .changeId("CS/2020/3/1")
        .dateFinalised(AWARD_DATE)
        .build();
    var duplicate = CsChangeRowTestUtil.newBuilder()
        .rowNumber(5)
        .changeId("CS/2020/3/1")
        .dateFinalised(AWARD_DATE)
        .build();
    var unknownStatus = CsChangeRowTestUtil.newBuilder()
        .rowNumber(6)
        .changeId("CS/2020/1/1")
        .licenceReference("CS902")
        .dateFinalised(AWARD_DATE)
        .licenceStatus("Dormant")
        .build();
    var changes = List.of(notCarbonStorage, notFinalised, first, duplicate, unknownStatus);

    var exception = catchThrowableOfType(CsInterimImportException.class, () -> map(changes, List.of()));

    assertThat(exception.getErrors()).containsExactly(
        "P1 CS/2020/1/1 (Changes row 2): 'P1' is not a carbon storage licence number",
        "CS901 CS/2020/2/1 (Changes row 3): has no Date finalised",
        "CS901 CS/2020/3/1 (Changes row 5): the licence has more than one row for this change",
        "CS902 CS/2020/1/1 (Changes row 6): 'Dormant' is not a licence status this import knows"
    );
  }

  private CsImportPlan map(List<CsChangeRow> changes, List<CsCase> cases) {
    var upload = CsInterimUploadTestUtil.newBuilder()
        .changes(changes)
        .cases(cases)
        .build();
    return csLicenceMapper.map(upload, ORGANISATION_UNIT_IDS);
  }

  private static LicenceOperation addLicensees(List<Integer> licenseesToAdd, List<Integer> licenseesToRemove) {
    return LicenceOperation.newLicenseeOperation()
        .withLicenseesToAdd(licenseesToAdd)
        .withLicenseesToRemove(licenseesToRemove)
        .build();
  }

  private static LicenceOperation setEquity(int organisationUnitId, String equity) {
    return LicenceOperation.newSetEquityOperation()
        .withTransferTo(organisationUnitId)
        .withEquity(new BigDecimal(equity))
        .build();
  }

  private static LicenceOperation explorationOperator(Integer organisationUnitId) {
    return LicenceOperation.newExplorationOperatorOperation()
        .withOperator(organisationUnitId)
        .build();
  }
}
