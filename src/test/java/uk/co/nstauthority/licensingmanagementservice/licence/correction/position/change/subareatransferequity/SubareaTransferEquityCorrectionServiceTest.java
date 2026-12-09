package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareatransferequity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaTransferEquityOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.feature.FeatureTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadService;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.AddChange;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.UpdateLicencePositionPayload;

@ExtendWith(MockitoExtension.class)
class SubareaTransferEquityCorrectionServiceTest {

  private static final Licence LICENCE = LicenceTestUtil.builder().build();
  private static final LicenceCorrection LICENCE_CORRECTION = LicenceCorrectionTestUtil.newBuilder()
      .withLicence(LICENCE)
      .build();
  private static final LicencePosition LICENCE_POSITION = LicencePositionTestUtil.newBuilder()
      .withLicence(LICENCE)
      .build();
  private static final CorrectionPosition EXECUTED_POSITION =
      new CorrectionPosition.Executed(LICENCE_CORRECTION, LICENCE_POSITION);
  private static final UUID BLOCK_FEATURE_ID = UUID.randomUUID();
  private static final SubareaDetails SUBAREA_A = new SubareaDetails(UUID.randomUUID(), "Subarea A", "A");
  private static final SubareaDetails SUBAREA_B = new SubareaDetails(UUID.randomUUID(), "Subarea B", "B");
  private static final SubareaOption SUBAREA_A_OPTION = new SubareaOption(
      FeatureTestUtil.builder().withId(BLOCK_FEATURE_ID).build(),
      SUBAREA_A
  );

  @Mock
  private CorrectionStagedPayloadService correctionStagedPayloadService;

  @Mock
  private LicencePositionStagedPayloadService licencePositionStagedPayloadService;

  @InjectMocks
  private SubareaTransferEquityCorrectionService subareaTransferEquityCorrectionService;

  @Captor
  private ArgumentCaptor<Predicate<SubareaTransferEquityOperation>> operationToReplaceCaptor;

  @Test
  void getCommittedSubareaTransferEquityOperations_whenStagedPosition_thenOnlyThoseForTheSubarea() {
    var subareaAOperation = operation(SUBAREA_A, 1, 2);
    var subareaBOperation = operation(SUBAREA_B, 1, 2);
    var positionStagedPayload = positionStagedPayloadWith(subareaAOperation, subareaBOperation);
    when(licencePositionStagedPayloadService.getAddOperationsOfType(
        positionStagedPayload.getPayload().changes(), SubareaTransferEquityOperation.class))
        .thenReturn(List.of(subareaAOperation, subareaBOperation));

    var result = subareaTransferEquityCorrectionService.getCommittedSubareaTransferEquityOperations(
        new CorrectionPosition.Staged(positionStagedPayload),
        SUBAREA_A_OPTION
    );

    assertThat(result).containsExactly(subareaAOperation);
  }

  @Test
  void getCommittedSubareaTransferEquityOperations_whenExecutedPositionWithUpdatePayload_thenOperationsForTheSubarea() {
    var subareaAOperation = operation(SUBAREA_A, 1, 2);
    var positionStagedPayload = positionStagedPayloadWith(subareaAOperation);
    when(correctionStagedPayloadService.findUpdatePositionStagedPayload(LICENCE_CORRECTION, LICENCE_POSITION))
        .thenReturn(Optional.of(positionStagedPayload));
    when(licencePositionStagedPayloadService.getAddOperationsOfType(
        positionStagedPayload.getPayload().changes(), SubareaTransferEquityOperation.class))
        .thenReturn(List.of(subareaAOperation));

    var result = subareaTransferEquityCorrectionService
        .getCommittedSubareaTransferEquityOperations(EXECUTED_POSITION, SUBAREA_A_OPTION);

    assertThat(result).containsExactly(subareaAOperation);
  }

  @Test
  void getCommittedSubareaTransferEquityOperations_whenExecutedPositionWithoutUpdatePayload_thenEmpty() {
    when(correctionStagedPayloadService.findUpdatePositionStagedPayload(LICENCE_CORRECTION, LICENCE_POSITION))
        .thenReturn(Optional.empty());

    var result = subareaTransferEquityCorrectionService
        .getCommittedSubareaTransferEquityOperations(EXECUTED_POSITION, SUBAREA_A_OPTION);

    assertThat(result).isEmpty();
  }

  @Test
  void commitSubareaTransferEquity_whenStagedPosition_replacesOnlyTheSubareasChangeWithCurrentSubareaDetails() {
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().build();
    var outdatedSubarea = new SubareaDetails(SUBAREA_A.featureId(), "Old subarea name", SUBAREA_A.shortName());

    subareaTransferEquityCorrectionService.commitSubareaTransferEquity(
        new CorrectionPosition.Staged(positionStagedPayload),
        SUBAREA_A_OPTION,
        List.of(operation(outdatedSubarea, 1, 2))
    );

    verify(licencePositionStagedPayloadService).replaceAddChangeFor(
        eq(positionStagedPayload),
        eq(SubareaTransferEquityOperation.class),
        operationToReplaceCaptor.capture(),
        eq(List.of(operation(SUBAREA_A, 1, 2))));
    assertThat(operationToReplaceCaptor.getValue())
        .accepts(operation(SUBAREA_A, 3, 4))
        .rejects(operation(SUBAREA_B, 1, 2));
  }

  @Test
  void commitSubareaTransferEquity_whenExecutedPosition_replacesOnlyTheSubareasChangeOnTheUpdatePayload() {
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withTargetLicencePosition(LICENCE_POSITION)
        .build();
    var operations = List.of(operation(SUBAREA_A, 1, 2));
    when(correctionStagedPayloadService.getOrBuildUpdatePositionStagedPayload(LICENCE_CORRECTION, LICENCE_POSITION))
        .thenReturn(positionStagedPayload);

    subareaTransferEquityCorrectionService.commitSubareaTransferEquity(EXECUTED_POSITION, SUBAREA_A_OPTION, operations);

    verify(correctionStagedPayloadService).replaceAddChangeForExecutedPosition(
        eq(positionStagedPayload),
        eq(SubareaTransferEquityOperation.class),
        operationToReplaceCaptor.capture(),
        eq(operations));
    assertThat(operationToReplaceCaptor.getValue())
        .accepts(operation(SUBAREA_A, 3, 4))
        .rejects(operation(SUBAREA_B, 1, 2));
  }

  private static SubareaTransferEquityOperation operation(SubareaDetails subarea, int transferFrom, int transferTo) {
    return LicenceOperation.newSubareaTransferEquityOperation()
        .withBlockFeatureId(BLOCK_FEATURE_ID)
        .withSubarea(subarea)
        .withTransferFrom(transferFrom)
        .withTransferTo(transferTo)
        .withEquity(BigDecimal.TEN)
        .build();
  }

  private static LicencePositionStagedPayload positionStagedPayloadWith(SubareaTransferEquityOperation... operations) {
    var change = AddChange.buildOperationsChange(List.of(operations), 1);
    var payload = new UpdateLicencePositionPayload(null, null, "TEST-REF", List.of(change));
    return LicencePositionStagedPayloadTestUtil.newBuilder().withPayload(payload).build();
  }
}
