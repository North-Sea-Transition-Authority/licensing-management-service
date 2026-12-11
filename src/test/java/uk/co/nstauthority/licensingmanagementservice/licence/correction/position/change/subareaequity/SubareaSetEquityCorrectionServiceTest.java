package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareaequity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrection;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrectionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionPosition;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionStagedPayloadService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.SubareaOption;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenceOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaDetails;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaEquityOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaSetEquityOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaTransfer;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.LicencePositionState;
import uk.co.nstauthority.licensingmanagementservice.licence.position.feature.FeatureTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadChangeType;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadService;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.AddChange;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.UpdateLicencePositionPayload;

@ExtendWith(MockitoExtension.class)
class SubareaSetEquityCorrectionServiceTest {

  private static final Licence LICENCE = LicenceTestUtil.builder().build();
  private static final LicenceCorrection LICENCE_CORRECTION = LicenceCorrectionTestUtil.newBuilder()
      .withLicence(LICENCE)
      .build();
  private static final LicencePosition LICENCE_POSITION = LicencePositionTestUtil.newBuilder()
      .withLicence(LICENCE)
      .build();
  private static final UUID BLOCK_FEATURE_ID = UUID.randomUUID();
  private static final SubareaDetails SUBAREA_A = new SubareaDetails(UUID.randomUUID(), "Subarea A", "A");
  private static final SubareaDetails SUBAREA_B = new SubareaDetails(UUID.randomUUID(), "Subarea B", "B");
  private static final SubareaDetails NEW_SUBAREA = new SubareaDetails(UUID.randomUUID(), "Subarea A1", "A1");
  private static final SubareaDetails OTHER_NEW_SUBAREA = new SubareaDetails(UUID.randomUUID(), "Subarea A2", "A2");
  private static final Map<Integer, BigDecimal> EQUITY = Map.of(1, BigDecimal.valueOf(100));
  private static final Map<Integer, BigDecimal> OTHER_EQUITY = Map.of(2, BigDecimal.valueOf(100));
  private static final Map<Integer, BigDecimal> SHARED_EQUITY = Map.of(
      1, BigDecimal.valueOf(60),
      2, BigDecimal.valueOf(40)
  );
  private static final SubareaOption SUBAREA_A_OPTION = new SubareaOption(
      FeatureTestUtil.builder().withId(BLOCK_FEATURE_ID).build(),
      SUBAREA_A
  );

  @Mock
  private CorrectionStagedPayloadService correctionStagedPayloadService;

  @Mock
  private LicencePositionStagedPayloadService licencePositionStagedPayloadService;

  @InjectMocks
  private SubareaSetEquityCorrectionService subareaSetEquityCorrectionService;

  @Captor
  private ArgumentCaptor<Predicate<SubareaSetEquityOperation>> operationToReplaceCaptor;

  @Captor
  private ArgumentCaptor<List<? extends List<? extends LicenceOperation>>> operationsPerChangeCaptor;

  @Test
  void getCommittedSubareaSetEquityOperations_whenSeveralSubareas_thenOnlyThoseForTheSubarea() {
    var subareaAOperation = subareaSetEquityOperation(SUBAREA_A, 1, 40);
    var subareaBOperation = subareaSetEquityOperation(SUBAREA_B, 2, 60);
    var positionStagedPayload = positionStagedPayloadWith(subareaAOperation, subareaBOperation);

    when(licencePositionStagedPayloadService.getAddOperationsOfType(
        positionStagedPayload.getPayload().changes(), SubareaSetEquityOperation.class))
        .thenReturn(List.of(subareaAOperation, subareaBOperation));

    var result = subareaSetEquityCorrectionService
        .getCommittedSubareaSetEquityOperations(positionStagedPayload, SUBAREA_A_OPTION);

    assertThat(result).containsExactly(subareaAOperation);
  }

  @Test
  void getCommittedSubareaSetEquityOperations_whenExecutedPositionAndUpdatePositionStagedPayloadExists_thenOperationsForTheSubarea() {
    var subareaAOperation = subareaSetEquityOperation(SUBAREA_A, 1, 40);
    var positionStagedPayload = positionStagedPayloadWith(subareaAOperation);

    when(correctionStagedPayloadService.findUpdatePositionStagedPayload(LICENCE_CORRECTION, LICENCE_POSITION))
        .thenReturn(Optional.of(positionStagedPayload));
    when(licencePositionStagedPayloadService.getAddOperationsOfType(
        positionStagedPayload.getPayload().changes(), SubareaSetEquityOperation.class))
        .thenReturn(List.of(subareaAOperation));

    var result = subareaSetEquityCorrectionService.getCommittedSubareaSetEquityOperations(new CorrectionPosition.Executed(LICENCE_CORRECTION, LICENCE_POSITION), SUBAREA_A_OPTION);

    assertThat(result).containsExactly(subareaAOperation);
  }

  @Test
  void getCommittedSubareaSetEquityOperations_whenExecutedPositionAndNoUpdatePositionStagedPayload_thenEmpty() {
    when(correctionStagedPayloadService.findUpdatePositionStagedPayload(LICENCE_CORRECTION, LICENCE_POSITION))
        .thenReturn(Optional.empty());

    var result = subareaSetEquityCorrectionService.getCommittedSubareaSetEquityOperations(new CorrectionPosition.Executed(LICENCE_CORRECTION, LICENCE_POSITION), SUBAREA_A_OPTION);

    assertThat(result).isEmpty();
  }

  @Test
  void commitSubareaSetEquity_replacesOnlyTheAddChangeForTheSubarea() {
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().build();
    var operations = List.of(subareaSetEquityOperation(SUBAREA_A, 1, 100));

    subareaSetEquityCorrectionService.commitSubareaSetEquity(positionStagedPayload, SUBAREA_A_OPTION, operations);

    verify(licencePositionStagedPayloadService).replaceAddChangeFor(
        eq(positionStagedPayload),
        eq(SubareaSetEquityOperation.class),
        operationToReplaceCaptor.capture(),
        eq(operations));
    assertThat(operationToReplaceCaptor.getValue())
        .accepts(subareaSetEquityOperation(SUBAREA_A, 2, 50))
        .rejects(subareaSetEquityOperation(SUBAREA_B, 1, 100));
  }

  @Test
  void commitSubareaSetEquity_whenOperationHasOutdatedSubareaDetails_thenCommittedWithCurrentDetails() {
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().build();
    var outdatedSubarea = new SubareaDetails(SUBAREA_A.featureId(), "Old subarea name", SUBAREA_A.shortName());
    var operations = List.of(subareaSetEquityOperation(outdatedSubarea, 1, 100));

    subareaSetEquityCorrectionService.commitSubareaSetEquity(positionStagedPayload, SUBAREA_A_OPTION, operations);

    verify(licencePositionStagedPayloadService).replaceAddChangeFor(
        eq(positionStagedPayload),
        eq(SubareaSetEquityOperation.class),
        any(),
        eq(List.of(subareaSetEquityOperation(SUBAREA_A, 1, 100))));
  }

  @Test
  void commitSubareaSetEquity_whenExecutedPosition_replacesOnlyTheAddChangeForTheSubareaOnTheUpdatePositionStagedPayload() {
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withChangeType(LicencePositionStagedPayloadChangeType.UPDATE_POSITION)
        .withTargetLicencePosition(LICENCE_POSITION)
        .build();
    var operations = List.of(subareaSetEquityOperation(SUBAREA_A, 1, 100));

    when(correctionStagedPayloadService.getOrBuildUpdatePositionStagedPayload(LICENCE_CORRECTION, LICENCE_POSITION))
        .thenReturn(positionStagedPayload);

    subareaSetEquityCorrectionService.commitSubareaSetEquity(new CorrectionPosition.Executed(LICENCE_CORRECTION, LICENCE_POSITION), SUBAREA_A_OPTION, operations);

    verify(correctionStagedPayloadService).replaceAddChangeForExecutedPosition(
        eq(positionStagedPayload),
        eq(SubareaSetEquityOperation.class),
        operationToReplaceCaptor.capture(),
        eq(operations));
    assertThat(operationToReplaceCaptor.getValue())
        .accepts(subareaSetEquityOperation(SUBAREA_A, 2, 50))
        .rejects(subareaSetEquityOperation(SUBAREA_B, 1, 100));
  }

  @Test
  void cascadeSubareaEquity_whenAddedPosition_stagesEachOutputSubareasEquityFromTheOriginalsInOneCall() {
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().withTargetLicencePosition(null).build();
    var state = stateWithSubareaEquity(Map.of(SUBAREA_A, SHARED_EQUITY, SUBAREA_B, SHARED_EQUITY));

    subareaSetEquityCorrectionService.cascadeSubareaEquity(
        positionStagedPayload,
        state,
        BLOCK_FEATURE_ID,
        List.of(new SubareaTransfer(List.of(SUBAREA_A, SUBAREA_B), List.of(NEW_SUBAREA, OTHER_NEW_SUBAREA)))
    );

    verify(licencePositionStagedPayloadService).addChanges(eq(positionStagedPayload), operationsPerChangeCaptor.capture());
    assertThat(operationsPerChangeCaptor.getValue())
        .usingRecursiveComparison()
        .ignoringCollectionOrder()
        .isEqualTo(List.of(
            List.of(subareaSetEquityOperation(NEW_SUBAREA, 1, 60), subareaSetEquityOperation(NEW_SUBAREA, 2, 40)),
            List.of(
                subareaSetEquityOperation(OTHER_NEW_SUBAREA, 1, 60),
                subareaSetEquityOperation(OTHER_NEW_SUBAREA, 2, 40)
            )
        ));
  }

  @Test
  void cascadeSubareaEquity_whenExecutedPosition_ordersTheNewSubareasEquityAfterTheLiveChanges() {
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withLicenceCorrection(LICENCE_CORRECTION)
        .withTargetLicencePosition(LICENCE_POSITION)
        .build();
    var state = stateWithSubareaEquity(Map.of(SUBAREA_A, EQUITY));

    subareaSetEquityCorrectionService.cascadeSubareaEquity(
        positionStagedPayload,
        state,
        BLOCK_FEATURE_ID,
        List.of(new SubareaTransfer(List.of(SUBAREA_A), List.of(NEW_SUBAREA)))
    );

    verify(correctionStagedPayloadService).addChangesForExecutedPosition(
        LICENCE_CORRECTION,
        LICENCE_POSITION,
        positionStagedPayload,
        List.of(List.of(subareaSetEquityOperation(NEW_SUBAREA, 1, 100)))
    );
  }

  @Test
  void cascadeSubareaEquity_whenLineageLostForOneTransfer_thenOnlyCascadesTheOther() {
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().withTargetLicencePosition(null).build();
    var state = stateWithSubareaEquity(Map.of(SUBAREA_A, EQUITY, SUBAREA_B, OTHER_EQUITY));

    subareaSetEquityCorrectionService.cascadeSubareaEquity(
        positionStagedPayload,
        state,
        BLOCK_FEATURE_ID,
        List.of(
            new SubareaTransfer(List.of(SUBAREA_A, SUBAREA_B), List.of(NEW_SUBAREA)),
            new SubareaTransfer(List.of(SUBAREA_A), List.of(OTHER_NEW_SUBAREA))
        )
    );

    verify(licencePositionStagedPayloadService).addChanges(
        positionStagedPayload,
        List.of(List.of(subareaSetEquityOperation(OTHER_NEW_SUBAREA, 1, 100)))
    );
  }

  @Test
  void cascadeSubareaEquity_whenEquityAlreadyStagedForOneOutput_thenOnlyCascadesTheOther() {
    var stagedOperation = subareaSetEquityOperation(NEW_SUBAREA, 2, 100);
    var positionStagedPayload = positionStagedPayloadWith(stagedOperation);
    var state = stateWithSubareaEquity(Map.of(SUBAREA_A, EQUITY));
    when(licencePositionStagedPayloadService.getAddOperationsOfType(
        positionStagedPayload.getPayload().changes(),
        SubareaEquityOperation.class
    )).thenReturn(List.of(stagedOperation));

    subareaSetEquityCorrectionService.cascadeSubareaEquity(
        positionStagedPayload,
        state,
        BLOCK_FEATURE_ID,
        List.of(new SubareaTransfer(List.of(SUBAREA_A), List.of(NEW_SUBAREA, OTHER_NEW_SUBAREA)))
    );

    verify(correctionStagedPayloadService).addChangesForExecutedPosition(
        positionStagedPayload.getLicenceCorrection(),
        positionStagedPayload.getTargetLicencePosition(),
        positionStagedPayload,
        List.of(List.of(subareaSetEquityOperation(OTHER_NEW_SUBAREA, 1, 100)))
    );
  }

  @Test
  void cascadeSubareaEquity_whenTransferAlreadyStagedForOneOutput_thenOnlyCascadesTheOther() {
    var stagedOperation = LicenceOperation.newSubareaTransferEquityOperation()
        .withBlockFeatureId(BLOCK_FEATURE_ID)
        .withSubarea(NEW_SUBAREA)
        .withTransferFrom(1)
        .withTransferTo(2)
        .withEquity(BigDecimal.TEN)
        .build();
    var positionStagedPayload = positionStagedPayloadWith(stagedOperation);
    var state = stateWithSubareaEquity(Map.of(SUBAREA_A, EQUITY));
    when(licencePositionStagedPayloadService.getAddOperationsOfType(
        positionStagedPayload.getPayload().changes(),
        SubareaEquityOperation.class
    )).thenReturn(List.of(stagedOperation));

    subareaSetEquityCorrectionService.cascadeSubareaEquity(
        positionStagedPayload,
        state,
        BLOCK_FEATURE_ID,
        List.of(new SubareaTransfer(List.of(SUBAREA_A), List.of(NEW_SUBAREA, OTHER_NEW_SUBAREA)))
    );

    verify(correctionStagedPayloadService).addChangesForExecutedPosition(
        positionStagedPayload.getLicenceCorrection(),
        positionStagedPayload.getTargetLicencePosition(),
        positionStagedPayload,
        List.of(List.of(subareaSetEquityOperation(OTHER_NEW_SUBAREA, 1, 100)))
    );
  }

  @Test
  void cascadeSubareaEquity_whenNoOutputToCascadeTo_stagesNothing() {
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().build();
    var state = stateWithSubareaEquity(Map.of(SUBAREA_A, EQUITY, SUBAREA_B, OTHER_EQUITY));

    subareaSetEquityCorrectionService.cascadeSubareaEquity(
        positionStagedPayload,
        state,
        BLOCK_FEATURE_ID,
        List.of(new SubareaTransfer(List.of(SUBAREA_A, SUBAREA_B), List.of(NEW_SUBAREA)))
    );

    verify(licencePositionStagedPayloadService, never()).addChanges(any(), any());
    verify(correctionStagedPayloadService, never()).addChangesForExecutedPosition(any(), any(), any(), any());
  }

  @Test
  void isLineageLost_whenNoOriginalSubareas_thenLost() {
    var state = stateWithSubareaEquity(Map.of(SUBAREA_A, EQUITY));

    var result = subareaSetEquityCorrectionService.isLineageLost(state, BLOCK_FEATURE_ID, List.of());

    assertThat(result).isTrue();
  }

  @ParameterizedTest
  @MethodSource("lineageEquities")
  void isLineageLost(
      Map<Integer, BigDecimal> subareaAEquity,
      Map<Integer, BigDecimal> subareaBEquity,
      boolean expectedLineageLost
  ) {
    var state = stateWithSubareaEquity(Map.of(SUBAREA_A, subareaAEquity, SUBAREA_B, subareaBEquity));

    var result = subareaSetEquityCorrectionService.isLineageLost(
        state,
        BLOCK_FEATURE_ID,
        List.of(SUBAREA_A, SUBAREA_B)
    );

    assertThat(result).isEqualTo(expectedLineageLost);
  }

  private static Stream<Arguments> lineageEquities() {
    return Stream.of(
        Arguments.of(EQUITY, EQUITY, false),
        Arguments.of(EQUITY, OTHER_EQUITY, true),
        Arguments.of(Map.of(1, new BigDecimal("100")), Map.of(1, new BigDecimal("100.0")), false),
        Arguments.of(Map.of(), Map.of(), false)
    );
  }

  private static LicencePositionState stateWithSubareaEquity(
      Map<SubareaDetails, Map<Integer, BigDecimal>> equityBySubarea
  ) {
    var state = LicencePositionState.EMPTY.withBlock(BLOCK_FEATURE_ID, equityBySubarea.keySet());
    for (var subareaEquity : equityBySubarea.entrySet()) {
      for (var equity : subareaEquity.getValue().entrySet()) {
        state = state.withSubareaEquity(BLOCK_FEATURE_ID, subareaEquity.getKey(), equity.getKey(), equity.getValue());
      }
    }
    return state;
  }

  private static SubareaSetEquityOperation subareaSetEquityOperation(SubareaDetails subarea, int transferTo, int equity) {
    return new SubareaSetEquityOperation(BLOCK_FEATURE_ID, subarea, transferTo, BigDecimal.valueOf(equity));
  }

  private static LicencePositionStagedPayload positionStagedPayloadWith(LicenceOperation... operations) {
    var change = AddChange.buildOperationsChange(List.of(operations), 1);
    var payload = new UpdateLicencePositionPayload(null, null, "TEST-REF", List.of(change));
    return LicencePositionStagedPayloadTestUtil.newBuilder().withPayload(payload).build();
  }
}