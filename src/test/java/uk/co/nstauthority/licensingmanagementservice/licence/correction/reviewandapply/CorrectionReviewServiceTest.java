package uk.co.nstauthority.licensingmanagementservice.licence.correction.reviewandapply;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.Month;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationNamePeriodsTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.CorrectionMarker;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrection;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrectionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionStagedPayloadService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.validation.PositionValidationError;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenceOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.ChronologicalPositionService;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionNameService;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionService;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.util.LicencePositionStateResolver;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.util.OrganisationNameContext;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.ChronologicalPosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.ChronologicalPositionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.PositionChange;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.PositionChangeTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.AdministratorChangeView;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.ChangeViewUrls;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.LicencePositionChangeView;
import uk.co.nstauthority.licensingmanagementservice.licence.position.transaction.LicenceTransactionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadChangeType;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.LicencePositionChangeType;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.UpdateChangeOperations;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.CreateLicencePositionPayloadTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.UpdateLicencePositionPayloadTestUtil;

@ExtendWith(MockitoExtension.class)
class CorrectionReviewServiceTest {

  private static final String EXECUTED_REFERENCE = "EXEC-1";
  private static final int JOINING_ID = 100;
  private static final String JOINING_NAME = "Joining Org Ltd";
  private static final int CORRECTED_JOINING_ID = 200;
  private static final String CORRECTED_JOINING_NAME = "Corrected Org Ltd";
  private static final OrganisationNameContext NAME_CONTEXT = OrganisationNameContext.from(Map.of(
      JOINING_ID, OrganisationNamePeriodsTestUtil.newBuilder().withCurrentName(JOINING_NAME).build(),
      CORRECTED_JOINING_ID, OrganisationNamePeriodsTestUtil.newBuilder().withCurrentName(CORRECTED_JOINING_NAME).build()
  ));

  @Mock
  private ChronologicalPositionService chronologicalPositionService;

  @Mock
  private CorrectionStagedPayloadService correctionStagedPayloadService;

  @Mock
  private LicencePositionService licencePositionService;

  @Mock
  private LicencePositionNameService licencePositionNameService;

  @InjectMocks
  private CorrectionReviewService correctionReviewService;

  private final LicenceCorrection correction = LicenceCorrectionTestUtil.newBuilder().build();

  @Test
  void getReviewPositions_returnsOnlyThePositionsTouchedByTheCorrection() {
    var updatedPosition = executedPosition();
    var addedPositionId = UUID.randomUUID();

    var updateStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withChangeType(LicencePositionStagedPayloadChangeType.UPDATE_POSITION)
        .withTargetLicencePosition(updatedPosition)
        .withPayload(UpdateLicencePositionPayloadTestUtil.newBuilder()
            .withCorrectionReference("COR-1")
            .build())
        .build();
    var addStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withChangeType(LicencePositionStagedPayloadChangeType.ADD_POSITION)
        .withTargetLicencePosition(null)
        .withPayload(CreateLicencePositionPayloadTestUtil.newBuilder()
            .withLicencePositionId(addedPositionId.toString())
            .withCorrectionReference("COR-2")
            .build())
        .build();

    var chronologicalPositions = List.of(
        chronologicalPosition(UUID.randomUUID(), LocalDate.of(2026, Month.JANUARY, 1), "random"),
        chronologicalPosition(updatedPosition.getId(), LocalDate.of(2026, Month.FEBRUARY, 1), EXECUTED_REFERENCE),
        chronologicalPosition(addedPositionId, LocalDate.of(2026, Month.MARCH, 1), "COR-2"));

    var correctedTimeline = stubTimelines(List.of(updateStagedPayload, addStagedPayload), Set.of(), chronologicalPositions, List.of());

    var result = correctionReviewService.getReviewPositions(correctedTimeline, List.of());

    assertThat(result).isEqualTo(List.of(
        new ReviewPositionView(
            updatedPosition.getId(), "1 February 2026", EXECUTED_REFERENCE, CorrectionMarker.POSITION_CORRECTED, List.of()),
        new ReviewPositionView(
            addedPositionId, "1 March 2026", "COR-2", CorrectionMarker.POSITION_ADDED, List.of())));
  }

  @Test
  void getReviewPositions_whenAnUntouchedPositionHasAnError_thenItIsIncludedWithoutAMarker() {
    var updatedPosition = executedPosition();
    var erroredPositionId = UUID.randomUUID();

    var updateStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withChangeType(LicencePositionStagedPayloadChangeType.UPDATE_POSITION)
        .withTargetLicencePosition(updatedPosition)
        .withPayload(UpdateLicencePositionPayloadTestUtil.newBuilder()
            .withCorrectionReference("COR-1")
            .build())
        .build();

    var chronologicalPositions = List.of(
        chronologicalPosition(erroredPositionId, LocalDate.of(2026, Month.JANUARY, 1), "err-1"),
        chronologicalPosition(updatedPosition.getId(), LocalDate.of(2026, Month.FEBRUARY, 1), EXECUTED_REFERENCE),
        chronologicalPosition(UUID.randomUUID(), LocalDate.of(2026, Month.MARCH, 1), "random-2"));

    var correctedTimeline = stubTimelines(List.of(updateStagedPayload), Set.of(), chronologicalPositions, List.of());

    var blockingError = new PositionValidationError(
        erroredPositionId, "1 January 2026", null, null, "Position is invalid");

    var result = correctionReviewService.getReviewPositions(correctedTimeline, List.of(blockingError));

    assertThat(result).isEqualTo(List.of(
        new ReviewPositionView(erroredPositionId, "1 January 2026", "err-1", null, List.of()),
        new ReviewPositionView(
            updatedPosition.getId(), "1 February 2026", EXECUTED_REFERENCE, CorrectionMarker.POSITION_CORRECTED, List.of())));
  }

  @Test
  void getReviewPositions_whenUpdatedPositionHasNoCorrectedReference_usesTheExecutedReference() {
    var updatedPosition = executedPosition();

    var updateStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withChangeType(LicencePositionStagedPayloadChangeType.UPDATE_POSITION)
        .withTargetLicencePosition(updatedPosition)
        .withPayload(UpdateLicencePositionPayloadTestUtil.newBuilder().build())
        .build();

    var chronologicalPositions =
        List.of(chronologicalPosition(updatedPosition.getId(), LocalDate.of(2026, Month.FEBRUARY, 1), EXECUTED_REFERENCE));

    var correctedTimeline = stubTimelines(List.of(updateStagedPayload), Set.of(), chronologicalPositions, List.of());

    var result = correctionReviewService.getReviewPositions(correctedTimeline, List.of());

    assertThat(result).isEqualTo(List.of(new ReviewPositionView(
        updatedPosition.getId(), "1 February 2026", EXECUTED_REFERENCE, CorrectionMarker.POSITION_CORRECTED, List.of())));
  }

  @Test
  void getReviewPositions_whenPositionRemoved_retainsThePositionAndTheChangesExecutedOnIt() {
    var removedPosition = executedPosition();

    var removeStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withChangeType(LicencePositionStagedPayloadChangeType.REMOVE_POSITION)
        .withTargetLicencePosition(removedPosition)
        .withPayload(null)
        .build();

    var changeId = UUID.randomUUID().toString();
    var chronologicalPositions = List.of(ChronologicalPositionTestUtil.newBuilder()
        .withReference(EXECUTED_REFERENCE)
        .withId(removedPosition.getId())
        .withDate(LocalDate.of(2026, Month.FEBRUARY, 1))
        .withChanges(List.of(administratorChange(changeId, 1, JOINING_ID, null)))
        .build());

    var correctedTimeline = stubTimelines(List.of(removeStagedPayload), Set.of(removedPosition.getId()), chronologicalPositions, List.of());

    var result = correctionReviewService.getReviewPositions(correctedTimeline, List.of());

    assertThat(result).isEqualTo(List.of(new ReviewPositionView(
        removedPosition.getId(),
        "1 February 2026",
        EXECUTED_REFERENCE,
        CorrectionMarker.POSITION_REMOVED,
        List.of(unchanged(administratorChangeView(changeId, JOINING_NAME, null), 1)))));
  }

  @Test
  void getReviewPositions_whenChangeOperationsCorrected_thenTheChangeItWasCorrectedFromIsShown() {
    var updatedPosition = executedPosition();
    var changeId = UUID.randomUUID().toString();

    var updateStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withChangeType(LicencePositionStagedPayloadChangeType.UPDATE_POSITION)
        .withTargetLicencePosition(updatedPosition)
        .withPayload(UpdateLicencePositionPayloadTestUtil.newBuilder()
            .withChanges(List.of(UpdateChangeOperations.buildUpdateChange(
                changeId,
                LicenceOperation.newAdministratorChange().withOperator(CORRECTED_JOINING_ID).build())))
            .build())
        .build();

    var correctedPositions = List.of(ChronologicalPositionTestUtil.newBuilder()
        .withId(updatedPosition.getId())
        .withReference(EXECUTED_REFERENCE)
        .withDate(LocalDate.of(2026, Month.FEBRUARY, 1))
        .withChanges(List.of(administratorChange(
            changeId, 1, CORRECTED_JOINING_ID, LicencePositionChangeType.UPDATE_CHANGE_OPERATIONS)))
        .build());

    var executedPositions = List.of(ChronologicalPositionTestUtil.newBuilder()
        .withId(updatedPosition.getId())
        .withReference(EXECUTED_REFERENCE)
        .withDate(LocalDate.of(2026, Month.FEBRUARY, 1))
        .withChanges(List.of(administratorChange(changeId, 1, JOINING_ID, null)))
        .build());

    var correctedTimeline = stubTimelines(List.of(updateStagedPayload), Set.of(), correctedPositions, executedPositions);

    var result = correctionReviewService.getReviewPositions(correctedTimeline, List.of());

    assertThat(result).isEqualTo(List.of(new ReviewPositionView(
        updatedPosition.getId(),
        "1 February 2026",
        EXECUTED_REFERENCE,
        CorrectionMarker.POSITION_CORRECTED,
        List.of(new ReviewChangeView(
            administratorChangeView(changeId, CORRECTED_JOINING_NAME, LicencePositionChangeType.UPDATE_CHANGE_OPERATIONS),
            administratorChangeView(changeId, JOINING_NAME, null),
            1,
            null,
            null)))));
  }

  @Test
  void getReviewPositions_whenExecutedChangeMovedToAnotherPosition_thenBothPositionsShowTheMove() {
    var sourcePosition = executedPosition();
    var targetPositionId = UUID.randomUUID();
    var changeId = UUID.randomUUID().toString();

    var addStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withChangeType(LicencePositionStagedPayloadChangeType.ADD_POSITION)
        .withTargetLicencePosition(null)
        .withPayload(CreateLicencePositionPayloadTestUtil.newBuilder()
            .withLicencePositionId(targetPositionId.toString())
            .withCorrectionReference("COR-1")
            .withChanges(List.of(UpdateChangeOperations.buildUpdateChange(
                changeId,
                LicenceOperation.newAdministratorChange().withOperator(JOINING_ID).build())))
            .build())
        .build();

    var correctedPositions = List.of(
        chronologicalPosition(sourcePosition.getId(), LocalDate.of(2026, Month.FEBRUARY, 1), EXECUTED_REFERENCE),
        ChronologicalPositionTestUtil.newBuilder()
            .withId(targetPositionId)
            .withReference(EXECUTED_REFERENCE)
            .withDate(LocalDate.of(2026, Month.MARCH, 1))
            .withChanges(List.of(administratorChange(
                changeId, 1, JOINING_ID, LicencePositionChangeType.UPDATE_CHANGE_OPERATIONS)))
            .build());

    var executedPositions = List.of(ChronologicalPositionTestUtil.newBuilder()
        .withId(sourcePosition.getId())
        .withReference(EXECUTED_REFERENCE)
        .withDate(LocalDate.of(2026, Month.FEBRUARY, 1))
        .withChanges(List.of(administratorChange(changeId, 1, JOINING_ID, null)))
        .build());

    var correctedTimeline = stubTimelines(List.of(addStagedPayload), Set.of(), correctedPositions, executedPositions);

    var result = correctionReviewService.getReviewPositions(correctedTimeline, List.of());

    assertThat(result).isEqualTo(List.of(
        new ReviewPositionView(
            sourcePosition.getId(),
            "1 February 2026",
            EXECUTED_REFERENCE,
            CorrectionMarker.POSITION_CORRECTED,
            List.of(new ReviewChangeView(
                administratorChangeView(changeId, JOINING_NAME, null),
                null,
                1,
                null,
                "1 March 2026 - %s".formatted(EXECUTED_REFERENCE)))),
        new ReviewPositionView(
            targetPositionId,
            "1 March 2026",
            EXECUTED_REFERENCE,
            CorrectionMarker.POSITION_ADDED,
            List.of(new ReviewChangeView(
                administratorChangeView(changeId, JOINING_NAME, LicencePositionChangeType.UPDATE_CHANGE_OPERATIONS),
                null,
                1,
                "1 February 2026 - %s".formatted(EXECUTED_REFERENCE),
                null)))));
    assertThat(result)
        .flatExtracting(ReviewPositionView::changes)
        .extracting(ReviewChangeView::marker)
        .containsExactly(CorrectionMarker.CHANGE_MOVED_TO, CorrectionMarker.CHANGE_MOVED_FROM);
  }

  @Test
  void getReviewPositions_whenMovedChangeOperationsAlsoCorrected_thenTheChangeItWasCorrectedFromIsShown() {
    var sourcePosition = executedPosition();
    var targetPositionId = UUID.randomUUID();
    var changeId = UUID.randomUUID().toString();

    var addStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withChangeType(LicencePositionStagedPayloadChangeType.ADD_POSITION)
        .withTargetLicencePosition(null)
        .withPayload(CreateLicencePositionPayloadTestUtil.newBuilder()
            .withLicencePositionId(targetPositionId.toString())
            .withCorrectionReference("COR-1")
            .withChanges(List.of(UpdateChangeOperations.buildUpdateChange(
                changeId,
                LicenceOperation.newAdministratorChange().withOperator(CORRECTED_JOINING_ID).build())))
            .build())
        .build();

    var correctedPositions = List.of(
        chronologicalPosition(sourcePosition.getId(), LocalDate.of(2026, Month.FEBRUARY, 1), EXECUTED_REFERENCE),
        ChronologicalPositionTestUtil.newBuilder()
            .withId(targetPositionId)
            .withReference("COR-1")
            .withDate(LocalDate.of(2026, Month.MARCH, 1))
            .withChanges(List.of(administratorChange(
                changeId, 1, CORRECTED_JOINING_ID, LicencePositionChangeType.UPDATE_CHANGE_OPERATIONS)))
            .build());

    var executedPositions = List.of(ChronologicalPositionTestUtil.newBuilder()
        .withId(sourcePosition.getId())
        .withReference(EXECUTED_REFERENCE)
        .withDate(LocalDate.of(2026, Month.FEBRUARY, 1))
        .withChanges(List.of(administratorChange(changeId, 1, JOINING_ID, null)))
        .build());

    var correctedTimeline = stubTimelines(List.of(addStagedPayload), Set.of(), correctedPositions, executedPositions);

    var result = correctionReviewService.getReviewPositions(correctedTimeline, List.of());

    assertThat(result).isEqualTo(List.of(
        new ReviewPositionView(
            sourcePosition.getId(),
            "1 February 2026",
            EXECUTED_REFERENCE,
            CorrectionMarker.POSITION_CORRECTED,
            List.of(new ReviewChangeView(
                administratorChangeView(changeId, JOINING_NAME, null),
                null,
                1,
                null,
                "1 March 2026 - COR-1"))),
        new ReviewPositionView(
            targetPositionId,
            "1 March 2026",
            "COR-1",
            CorrectionMarker.POSITION_ADDED,
            List.of(new ReviewChangeView(
                administratorChangeView(changeId, CORRECTED_JOINING_NAME, LicencePositionChangeType.UPDATE_CHANGE_OPERATIONS),
                administratorChangeView(changeId, JOINING_NAME, null),
                1,
                "1 February 2026 - %s".formatted(EXECUTED_REFERENCE),
                null)))));
  }

  @Test
  void getAppliedPositions_returnsOnlyThePositionsTouchedByTheCorrection() {
    var untouchedPosition = executedPosition();
    var updatedPosition = executedPosition();
    var addedPosition = executedPosition();

    var updateStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withChangeType(LicencePositionStagedPayloadChangeType.UPDATE_POSITION)
        .withTargetLicencePosition(updatedPosition)
        .withPayload(UpdateLicencePositionPayloadTestUtil.newBuilder()
            .withCorrectionReference("COR-1")
            .build())
        .build();
    var addStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withChangeType(LicencePositionStagedPayloadChangeType.ADD_POSITION)
        .withTargetLicencePosition(null)
        .withPayload(CreateLicencePositionPayloadTestUtil.newBuilder()
            .withLicencePositionId(addedPosition.getId().toString())
            .withCorrectionReference("COR-2")
            .build())
        .build();

    stubAppliedTimeline(
        List.of(updateStagedPayload, addStagedPayload),
        List.of(untouchedPosition, updatedPosition, addedPosition),
        List.of(
            chronologicalPosition(untouchedPosition.getId(), LocalDate.of(2026, Month.JANUARY, 1), EXECUTED_REFERENCE),
            chronologicalPosition(updatedPosition.getId(), LocalDate.of(2026, Month.FEBRUARY, 1), EXECUTED_REFERENCE),
            chronologicalPosition(addedPosition.getId(), LocalDate.of(2026, Month.MARCH, 1), "COR-2")));

    var result = correctionReviewService.getAppliedPositions(correction);

    assertThat(result).isEqualTo(List.of(
        new ReviewPositionView(
            updatedPosition.getId(), "1 February 2026", EXECUTED_REFERENCE, CorrectionMarker.POSITION_CORRECTED, List.of()),
        new ReviewPositionView(
            addedPosition.getId(), "1 March 2026", "COR-2", CorrectionMarker.POSITION_ADDED, List.of())));
  }

  @Test
  void getAppliedPositions_whenPositionWasRemoved_thenItIsRetainedWithTheChangesExecutedOnIt() {
    var removedPosition = executedPosition();
    var changeId = UUID.randomUUID().toString();

    var removeStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withChangeType(LicencePositionStagedPayloadChangeType.REMOVE_POSITION)
        .withTargetLicencePosition(removedPosition)
        .withPayload(null)
        .build();

    stubAppliedTimeline(
        List.of(removeStagedPayload),
        List.of(),
        List.of(ChronologicalPositionTestUtil.newBuilder()
            .withId(removedPosition.getId())
            .withReference(EXECUTED_REFERENCE)
            .withDate(LocalDate.of(2026, Month.FEBRUARY, 1))
            .withChanges(List.of(administratorChange(changeId, 1, JOINING_ID, null)))
            .build()));

    var result = correctionReviewService.getAppliedPositions(correction);

    assertThat(result).isEqualTo(List.of(new ReviewPositionView(
        removedPosition.getId(),
        "1 February 2026",
        EXECUTED_REFERENCE,
        CorrectionMarker.POSITION_REMOVED,
        List.of(unchanged(administratorChangeView(changeId, JOINING_NAME, null), 1)))));
  }

  private void stubAppliedTimeline(
      List<LicencePositionStagedPayload> positionStagedPayloads,
      List<LicencePosition> executedPositions,
      List<ChronologicalPosition> appliedPositions
  ) {
    var removedPositions = positionStagedPayloads.stream()
        .filter(positionStagedPayload ->
            positionStagedPayload.getChangeType() == LicencePositionStagedPayloadChangeType.REMOVE_POSITION)
        .map(LicencePositionStagedPayload::getTargetLicencePosition);

    when(correctionStagedPayloadService.getPositionStagedPayloads(correction)).thenReturn(positionStagedPayloads);
    when(licencePositionService.getExecutedChronologicalLicencePositions(correction.getLicence()))
        .thenReturn(executedPositions);
    when(chronologicalPositionService.getLiveChronologicalPositions(
        Stream.concat(executedPositions.stream(), removedPositions).toList()))
        .thenReturn(appliedPositions);
    when(licencePositionNameService.getOrganisationNameContext(appliedPositions)).thenReturn(NAME_CONTEXT);
    when(licencePositionNameService.resolveFeatures(appliedPositions)).thenReturn(Map.of());
  }

  private CorrectedTimeline stubTimelines(
      List<LicencePositionStagedPayload> positionStagedPayloads,
      Set<UUID> removedPositionIds,
      List<ChronologicalPosition> correctedPositions,
      List<ChronologicalPosition> executedPositions
  ) {
    var bothTimelines = Stream.concat(correctedPositions.stream(), executedPositions.stream()).toList();

    when(chronologicalPositionService.getLiveChronologicalPositions(correction.getLicence()))
        .thenReturn(executedPositions);
    when(licencePositionNameService.getOrganisationNameContext(bothTimelines)).thenReturn(NAME_CONTEXT);
    when(licencePositionNameService.resolveFeatures(bothTimelines)).thenReturn(Map.of());

    return new CorrectedTimeline(
        correction,
        positionStagedPayloads,
        correctedPositions,
        LicencePositionStateResolver.resolve(correctedPositions, removedPositionIds)
    );
  }

  private static LicencePosition executedPosition() {
    return LicencePositionTestUtil.newBuilder()
        .withLicenceTransaction(LicenceTransactionTestUtil.newBuilder()
            .withRegulatorReference(EXECUTED_REFERENCE)
            .build())
        .build();
  }

  private static ChronologicalPosition chronologicalPosition(UUID positionId, LocalDate date, String reference) {
    return ChronologicalPositionTestUtil.newBuilder()
        .withReference(reference)
        .withId(positionId)
        .withDate(date)
        .build();
  }

  private static PositionChange administratorChange(
      String changeId,
      int changeOrder,
      int operatorId,
      String changeType
  ) {
    return PositionChangeTestUtil.newBuilder()
        .withChangeId(changeId)
        .withChangeOrder(changeOrder)
        .withChangeType(changeType)
        .withAdministratorOperation(operatorId)
        .build();
  }

  private static ReviewChangeView unchanged(LicencePositionChangeView change, int changeOrder) {
    return new ReviewChangeView(change, null, changeOrder, null, null);
  }

  private static AdministratorChangeView administratorChangeView(
      String changeId,
      String joiningOrganisationName,
      String changeType
  ) {
    return new AdministratorChangeView(null, joiningOrganisationName, changeId, changeType, ChangeViewUrls.none());
  }
}