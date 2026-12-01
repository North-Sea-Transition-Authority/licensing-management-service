package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareaend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.fivium.gisframework.feature.Feature;
import uk.co.fivium.gisframework.feature.FeatureService;
import uk.co.nstauthority.licensingmanagementservice.exception.LmsEntityNotFoundException;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrection;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrectionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionPosition;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionStagedPayloadService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.SubareaOption;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenceOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaDetails;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaEndOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChange;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChangeTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.LicencePositionState;
import uk.co.nstauthority.licensingmanagementservice.licence.position.feature.FeatureTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.spatial.LicencePositionSpatialService;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadService;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.AddChange;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.LicencePositionChangeType;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.UpdateChangeOperations;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.LicencePositionPayload;

@ExtendWith(MockitoExtension.class)
class SubareaEndCorrectionServiceTest {

  private static final Licence LICENCE = LicenceTestUtil.builder()
      .withId(10)
      .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
      .build();
  private static final LicenceCorrection CORRECTION = LicenceCorrectionTestUtil.newBuilder()
      .withId(UUID.randomUUID())
      .withLicence(LICENCE)
      .build();
  private static final LicencePosition POSITION = LicencePositionTestUtil.newBuilder()
      .withId(UUID.randomUUID())
      .withLicence(LICENCE)
      .build();
  private static final CorrectionPosition EXECUTED_POSITION = new CorrectionPosition.Executed(CORRECTION, POSITION);
  private static final UUID FIRST_BLOCK_ID = UUID.randomUUID();
  private static final UUID SECOND_BLOCK_ID = UUID.randomUUID();
  private static final UUID UNNAMED_BLOCK_ID = UUID.randomUUID();
  private static final UUID MISSING_BLOCK_ID = UUID.randomUUID();
  private static final Feature FIRST_BLOCK = FeatureTestUtil.builder()
      .withId(FIRST_BLOCK_ID)
      .withFeatureName("30/1")
      .build();
  private static final Feature SECOND_BLOCK = FeatureTestUtil.builder()
      .withId(SECOND_BLOCK_ID)
      .withFeatureName("30/2")
      .build();
  private static final Feature UNNAMED_BLOCK = FeatureTestUtil.builder()
      .withId(UNNAMED_BLOCK_ID)
      .withFeatureName(null)
      .build();
  private static final SubareaDetails SUBAREA_A = new SubareaDetails(UUID.randomUUID(), "Subarea A", "A");
  private static final SubareaDetails SUBAREA_B = new SubareaDetails(UUID.randomUUID(), "Subarea B", "B");
  private static final SubareaDetails SUBAREA_C = new SubareaDetails(UUID.randomUUID(), "Subarea C", "C");

  @Mock
  private LicencePositionSpatialService licencePositionSpatialService;

  @Mock
  private CorrectionStagedPayloadService correctionStagedPayloadService;

  @Mock
  private LicencePositionStagedPayloadService licencePositionStagedPayloadService;

  @Mock
  private FeatureService featureService;

  @InjectMocks
  private SubareaEndCorrectionService subareaEndCorrectionService;

  @Captor
  private ArgumentCaptor<List<List<SubareaEndOperation>>> operationsPerChangeCaptor;

  @Test
  void getRelinquishedSubareas_whenSubareasRelinquishedOnSeveralBlocks_thenOptionsForFoundBlocks() {
    givenStateAtEndOfPosition(
        EXECUTED_POSITION,
        LicencePositionState.EMPTY
            .withRelinquishedSubareas(SECOND_BLOCK_ID, List.of(SUBAREA_C))
            .withRelinquishedSubareas(FIRST_BLOCK_ID, List.of(SUBAREA_B, SUBAREA_A))
            .withRelinquishedSubareas(UNNAMED_BLOCK_ID, List.of(SUBAREA_A))
            .withRelinquishedSubareas(MISSING_BLOCK_ID, List.of(SUBAREA_B))
    );
    when(featureService.getFeaturesByIds(Set.of(FIRST_BLOCK_ID, SECOND_BLOCK_ID, UNNAMED_BLOCK_ID, MISSING_BLOCK_ID)))
        .thenReturn(List.of(FIRST_BLOCK, SECOND_BLOCK, UNNAMED_BLOCK));

    var result = subareaEndCorrectionService.getRelinquishedSubareas(EXECUTED_POSITION);

    assertThat(result).containsExactlyInAnyOrder(
        new SubareaOption(FIRST_BLOCK, SUBAREA_A),
        new SubareaOption(FIRST_BLOCK, SUBAREA_B),
        new SubareaOption(SECOND_BLOCK, SUBAREA_C),
        new SubareaOption(UNNAMED_BLOCK, SUBAREA_A)
    );
  }

  @Test
  void hasRelinquishedSubareas_whenLicenceIsNotProduction_thenFalseWithoutResolvingState() {
    var carbonStorageCorrection = LicenceCorrectionTestUtil.newBuilder()
        .withId(UUID.randomUUID())
        .withLicence(LicenceTestUtil.builder().withLicenceType(LicenceType.CARBON_STORAGE).build())
        .build();

    var result = subareaEndCorrectionService.hasRelinquishedSubareas(
        new CorrectionPosition.Executed(carbonStorageCorrection, POSITION)
    );

    assertThat(result).isFalse();
    verifyNoInteractions(licencePositionSpatialService, featureService);
  }

  @Test
  void hasRelinquishedSubareas_whenNoneRelinquished_thenFalseWithoutLookingUpBlocks() {
    givenStateAtEndOfPosition(EXECUTED_POSITION, LicencePositionState.EMPTY.withBlock(FIRST_BLOCK_ID, List.of(SUBAREA_A)));

    var result = subareaEndCorrectionService.hasRelinquishedSubareas(EXECUTED_POSITION);

    assertThat(result).isFalse();
    verifyNoInteractions(featureService);
  }

  @Test
  void hasRelinquishedSubareas_whenSomeRelinquished_thenTrue() {
    givenStateAtEndOfPosition(
        EXECUTED_POSITION,
        LicencePositionState.EMPTY
            .withRelinquishedSubareas(FIRST_BLOCK_ID, List.of(SUBAREA_A))
    );
    when(featureService.getFeaturesByIds(Set.of(FIRST_BLOCK_ID))).thenReturn(List.of(FIRST_BLOCK));

    var result = subareaEndCorrectionService.hasRelinquishedSubareas(EXECUTED_POSITION);

    assertThat(result).isTrue();
  }

  @Test
  void hasRelinquishedSubareas_whenNoRelinquishedBlockIsFound_thenFalse() {
    givenStateAtEndOfPosition(
        EXECUTED_POSITION,
        LicencePositionState.EMPTY
            .withRelinquishedSubareas(MISSING_BLOCK_ID, List.of(SUBAREA_A))
    );
    when(featureService.getFeaturesByIds(Set.of(MISSING_BLOCK_ID))).thenReturn(List.of());

    var result = subareaEndCorrectionService.hasRelinquishedSubareas(EXECUTED_POSITION);

    assertThat(result).isFalse();
  }

  @Test
  void commitSubareaEnd_whenExecutedPosition_thenStagesNewChangeEndingTheSubarea() {
    var updateStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().build();
    when(correctionStagedPayloadService.getOrBuildUpdatePositionStagedPayload(CORRECTION, POSITION))
        .thenReturn(updateStagedPayload);

    subareaEndCorrectionService.commitSubareaEnd(
        EXECUTED_POSITION,
        new SubareaOption(FIRST_BLOCK, SUBAREA_B)
    );

    verify(correctionStagedPayloadService).addChangesForExecutedPosition(
        eq(CORRECTION),
        eq(POSITION),
        eq(updateStagedPayload),
        operationsPerChangeCaptor.capture()
    );
    assertSingleChangeEnding(SUBAREA_B);
    verifyNoInteractions(licencePositionStagedPayloadService);
  }

  @Test
  void commitSubareaEnd_whenAddedPosition_thenStagesNewChangeEndingTheSubarea() {
    var stagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withLicenceCorrection(CORRECTION)
        .build();
    var addedPosition = new CorrectionPosition.Staged(stagedPayload);

    subareaEndCorrectionService.commitSubareaEnd(
        addedPosition,
        new SubareaOption(FIRST_BLOCK, SUBAREA_A)
    );

    verify(licencePositionStagedPayloadService).addChanges(eq(stagedPayload), operationsPerChangeCaptor.capture());
    assertSingleChangeEnding(SUBAREA_A);
    verifyNoInteractions(correctionStagedPayloadService);
  }

  @Test
  void getRelinquishedSubareasWithoutChange() {
    var changeId = UUID.randomUUID().toString();
    when(licencePositionSpatialService.getStateAtEndOfPositionWithoutChange(CORRECTION, POSITION.getId(), changeId))
        .thenReturn(LicencePositionState.EMPTY.withRelinquishedSubareas(FIRST_BLOCK_ID, List.of(SUBAREA_A)));
    when(featureService.getFeaturesByIds(Set.of(FIRST_BLOCK_ID))).thenReturn(List.of(FIRST_BLOCK));

    var result = subareaEndCorrectionService.getRelinquishedSubareasWithoutChange(EXECUTED_POSITION, changeId);

    assertThat(result).containsExactly(new SubareaOption(FIRST_BLOCK, SUBAREA_A));
  }

  @Test
  void getAddedSubareaEnd_whenChangeIsAdded_thenReturnsItsOperation() {
    var operation = new SubareaEndOperation(FIRST_BLOCK_ID, SUBAREA_A);
    var addedChange = AddChange.buildOperationsChange(List.of(operation), 1);
    givenStagedChange(List.of(addedChange), addedChange);
    when(licencePositionStagedPayloadService.findStagedChangeOperation(addedChange, SubareaEndOperation.class))
        .thenReturn(Optional.of(operation));

    var result = subareaEndCorrectionService.getAddedSubareaEnd(EXECUTED_POSITION, addedChange.changeId());

    assertThat(result).isEqualTo(operation);
  }

  @Test
  void getAddedSubareaEnd_whenChangeIsNotSubareaEnd_thenThrows() {
    var administratorChange = AddChange.buildOperationsChange(
        List.of(LicenceOperation.newAdministratorChange().withOperator(1).build()),
        1
    );
    var changeId = administratorChange.changeId();
    givenStagedChange(List.of(administratorChange), administratorChange);
    when(licencePositionStagedPayloadService.findStagedChangeOperation(administratorChange, SubareaEndOperation.class))
        .thenReturn(Optional.empty());

    assertThatThrownBy(() -> subareaEndCorrectionService.getAddedSubareaEnd(EXECUTED_POSITION, changeId))
        .isInstanceOf(LmsEntityNotFoundException.class)
        .hasMessage("Could not find subarea end change with id: %s".formatted(changeId));
  }

  @Test
  void getAddedSubareaEnd_whenPositionHasNoStagedPayload_thenThrows() {
    when(correctionStagedPayloadService.findPositionStagedPayload(EXECUTED_POSITION)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> subareaEndCorrectionService.getAddedSubareaEnd(EXECUTED_POSITION, "change-id"))
        .isInstanceOf(LmsEntityNotFoundException.class)
        .hasMessage("No position staged payload for position %s".formatted(POSITION.getId()));
  }

  @Test
  void correctAddedSubareaEnd_whenChangeIsSubareaEnd_thenReplacesItsOperation() {
    var otherChange = subareaEndChange(SECOND_BLOCK_ID, SUBAREA_C, 1);
    var addedChange = subareaEndChange(FIRST_BLOCK_ID, SUBAREA_A, 2);
    var positionStagedPayload = givenStagedChange(List.of(otherChange, addedChange), addedChange);

    subareaEndCorrectionService.correctAddedSubareaEnd(
        EXECUTED_POSITION,
        addedChange.changeId(),
        new SubareaOption(FIRST_BLOCK, SUBAREA_B)
    );

    verify(licencePositionStagedPayloadService).save(positionStagedPayload);
    assertThat(positionStagedPayload.getPayload().changes())
        .usingRecursiveComparison()
        .ignoringFieldsMatchingRegexes(".*operationId", ".*operation\\.id")
        .isEqualTo(List.of(
            otherChange,
            new AddChange(addedChange.changeId(), 2, subareaEndChange(FIRST_BLOCK_ID, SUBAREA_B, 2).operations())
        ));
  }

  @Test
  void correctAddedSubareaEnd_whenChangeIsNotSubareaEnd_thenThrowsWithoutSaving() {
    var administratorChange = AddChange.buildOperationsChange(
        List.of(LicenceOperation.newAdministratorChange().withOperator(1).build()),
        1
    );
    var changeId = administratorChange.changeId();
    var option = new SubareaOption(FIRST_BLOCK, SUBAREA_B);
    var positionStagedPayload = givenStagedChange(List.of(administratorChange), administratorChange);

    assertThatThrownBy(() -> subareaEndCorrectionService.correctAddedSubareaEnd(EXECUTED_POSITION, changeId, option))
        .isInstanceOf(LmsEntityNotFoundException.class)
        .hasMessage("Could not find subarea end change with id: %s".formatted(changeId));
    verify(licencePositionStagedPayloadService, never()).save(positionStagedPayload);
  }

  @Test
  void getCorrectedSubareaEnd_whenCorrectionHasStagedAnUpdate_thenReturnsTheStagedOperation() {
    var liveChange = liveSubareaEndChange();
    var stagedOperation = new SubareaEndOperation(FIRST_BLOCK_ID, SUBAREA_B);
    var stagedChange = UpdateChangeOperations.buildUpdateChange(liveChange.getId().toString(), stagedOperation);
    var positionStagedPayload = positionStagedPayloadWithChanges(List.of(stagedChange));
    when(correctionStagedPayloadService.findUpdatePositionStagedPayload(CORRECTION, POSITION))
        .thenReturn(Optional.of(positionStagedPayload));
    when(licencePositionStagedPayloadService.findStagedChange(positionStagedPayload, liveChange.getId().toString()))
        .thenReturn(Optional.of(stagedChange));
    when(licencePositionStagedPayloadService.findStagedChangeOperation(stagedChange, SubareaEndOperation.class))
        .thenReturn(Optional.of(stagedOperation));

    var result = subareaEndCorrectionService.getCorrectedSubareaEnd(CORRECTION, POSITION, liveChange);

    assertThat(result).isEqualTo(stagedOperation);
  }

  @Test
  void getCorrectedSubareaEnd_whenNotYetCorrected_thenReturnsTheLiveOperation() {
    var liveChange = liveSubareaEndChange();
    when(correctionStagedPayloadService.findUpdatePositionStagedPayload(CORRECTION, POSITION)).thenReturn(Optional.empty());

    var result = subareaEndCorrectionService.getCorrectedSubareaEnd(CORRECTION, POSITION, liveChange);

    assertThat(result).isEqualTo(liveChange.getOperations().getFirst());
  }

  @Test
  void getCorrectedSubareaEnd_whenChangeIsNotASubareaEnd_thenThrows() {
    var liveChange = LicencePositionChangeTestUtil.newBuilder()
        .withId(UUID.randomUUID())
        .withLicencePosition(POSITION)
        .build();
    when(correctionStagedPayloadService.findUpdatePositionStagedPayload(CORRECTION, POSITION)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> subareaEndCorrectionService.getCorrectedSubareaEnd(CORRECTION, POSITION, liveChange))
        .isInstanceOf(LmsEntityNotFoundException.class)
        .hasMessage("Could not find subarea end change with id: %s".formatted(liveChange.getId()));
  }

  @Test
  void correctLiveSubareaEnd() {
    var liveChangeId = UUID.randomUUID().toString();
    var otherChange = subareaEndChange(SECOND_BLOCK_ID, SUBAREA_C, 1);
    var previousCorrection = UpdateChangeOperations.buildUpdateChange(
        liveChangeId,
        new SubareaEndOperation(FIRST_BLOCK_ID, SUBAREA_A)
    );
    var positionStagedPayload = positionStagedPayloadWithChanges(List.of(previousCorrection, otherChange));
    when(correctionStagedPayloadService.getOrBuildUpdatePositionStagedPayload(CORRECTION, POSITION))
        .thenReturn(positionStagedPayload);

    subareaEndCorrectionService.correctLiveSubareaEnd(
        CORRECTION,
        POSITION,
        liveChangeId,
        new SubareaOption(FIRST_BLOCK, SUBAREA_B)
    );

    verify(licencePositionStagedPayloadService).save(positionStagedPayload);
    assertThat(positionStagedPayload.getPayload().changes())
        .usingRecursiveComparison()
        .ignoringFieldsMatchingRegexes(".*operationId", ".*operation\\.id")
        .isEqualTo(List.of(
            otherChange,
            UpdateChangeOperations.buildUpdateChange(liveChangeId, new SubareaEndOperation(FIRST_BLOCK_ID, SUBAREA_B))
        ));
  }

  private static LicencePositionChange liveSubareaEndChange() {
    return LicencePositionChangeTestUtil.newBuilder()
        .withId(UUID.randomUUID())
        .withLicencePosition(POSITION)
        .withOperations(List.of(new SubareaEndOperation(FIRST_BLOCK_ID, SUBAREA_A)))
        .build();
  }

  private static AddChange subareaEndChange(
      UUID blockFeatureId,
      SubareaDetails subarea,
      int changeOrder
  ) {
    return AddChange.buildOperationsChange(List.of(new SubareaEndOperation(blockFeatureId, subarea)), changeOrder);
  }

  private LicencePositionStagedPayload givenStagedChange(
      List<LicencePositionChangeType> changes,
      LicencePositionChangeType stagedChange
  ) {
    var positionStagedPayload = positionStagedPayloadWithChanges(changes);
    when(correctionStagedPayloadService.findPositionStagedPayload(EXECUTED_POSITION))
        .thenReturn(Optional.of(positionStagedPayload));
    when(licencePositionStagedPayloadService.getStagedChangeOrThrow(positionStagedPayload, stagedChange.changeId()))
        .thenReturn(stagedChange);
    return positionStagedPayload;
  }

  private static LicencePositionStagedPayload positionStagedPayloadWithChanges(List<LicencePositionChangeType> changes) {
    return LicencePositionStagedPayloadTestUtil.newBuilder()
        .withPayload(LicencePositionPayload.newUpdateLicencePositionPayload()
            .withChanges(changes)
            .build())
        .build();
  }

  private void assertSingleChangeEnding(SubareaDetails subarea) {
    assertThat(operationsPerChangeCaptor.getValue())
        .singleElement()
        .satisfies(operations -> assertThat(operations)
            .singleElement()
            .usingRecursiveComparison()
            .ignoringFields("id")
            .isEqualTo(new SubareaEndOperation(FIRST_BLOCK_ID, subarea)));
  }

  private void givenStateAtEndOfPosition(
      CorrectionPosition correctionPosition,
      LicencePositionState state
  ) {
    when(licencePositionSpatialService.getStateGoingIntoChange(
        correctionPosition.correction(),
        correctionPosition.positionId(),
        null
    )).thenReturn(state);
  }
}
