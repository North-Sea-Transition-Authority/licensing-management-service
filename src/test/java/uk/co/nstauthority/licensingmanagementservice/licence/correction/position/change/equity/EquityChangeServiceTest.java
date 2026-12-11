package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.equity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.fivium.gisframework.feature.FeatureService;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrection;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrectionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionStagedPayloadService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.setequity.SetEquityCorrectionService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.transferequity.TransferEquityCorrectionService;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenceOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SetEquityOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaDetails;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaSetEquityOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.TransferEquityOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChangeService;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChangeTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.SetEquityRow;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.TransferEquityHoldingView;
import uk.co.nstauthority.licensingmanagementservice.licence.position.feature.FeatureTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadChangeType;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadService;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changeoperation.LicencePositionChangeOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.LicencePositionChangeType;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.UpdateLicencePositionPayload;

@ExtendWith(MockitoExtension.class)
class EquityChangeServiceTest {

  private static final Licence LICENCE = LicenceTestUtil.builder().build();
  private static final LicenceCorrection LICENCE_CORRECTION = LicenceCorrectionTestUtil.newBuilder()
      .withLicence(LICENCE)
      .build();
  private static final String CORRECTION_REFERENCE = "TEST-REF";
  private static final LicencePosition LICENCE_POSITION = LicencePositionTestUtil.newBuilder()
      .withLicence(LICENCE)
      .build();
  private static final int TRANSFER_TO_ID = 116;
  private static final int TRANSFER_FROM_ID = 117;
  private static final String TRANSFER_TO_NAME = "Transfer To Org Ltd";
  private static final String TRANSFER_FROM_NAME = "Transfer From Org Ltd";
  private static final UUID BLOCK_FEATURE_ID = UUID.randomUUID();
  private static final SubareaDetails SUBAREA = new SubareaDetails(UUID.randomUUID(), "Subarea A", "A");

  @Mock
  private CorrectionStagedPayloadService correctionStagedPayloadService;

  @Mock
  private LicencePositionStagedPayloadService licencePositionStagedPayloadService;

  @Mock
  private LicencePositionChangeService licencePositionChangeService;

  @Mock
  private TransferEquityCorrectionService transferEquityCorrectionService;

  @Mock
  private SetEquityCorrectionService setEquityCorrectionService;

  @Mock
  private FeatureService featureService;

  @InjectMocks
  private EquityChangeService equityChangeService;

  @Test
  void getEquityChangeContext_whenSetEquityChange_returnsSetEquityRows() {
    var changeId = UUID.randomUUID().toString();
    var setEquityRow = new SetEquityRow(TRANSFER_TO_NAME, BigDecimal.TEN);
    givenStagedChange(setEquityAddChange(changeId), setEquityOperation());

    when(setEquityCorrectionService.getSetEquityViews(List.of(setEquityOperation())))
        .thenReturn(List.of(setEquityRow));
    when(transferEquityCorrectionService.getTransferEquityViews(List.of())).thenReturn(List.of());

    var context = equityChangeService.getEquityChangeContext(LICENCE_CORRECTION, changeId);

    assertThat(context).isEqualTo(new EquityChangeContext(List.of(setEquityRow), List.of(), null));
  }

  @Test
  void getEquityChangeContext_whenTransferEquityChange_returnsTransferRows() {
    var changeId = UUID.randomUUID().toString();
    var transferEquityRow = new TransferEquityHoldingView(TRANSFER_FROM_NAME, TRANSFER_TO_NAME, BigDecimal.TEN, null);
    givenStagedChange(transferEquityAddChange(changeId), transferEquityOperation());

    when(setEquityCorrectionService.getSetEquityViews(List.of())).thenReturn(List.of());
    when(transferEquityCorrectionService.getTransferEquityViews(List.of(transferEquityOperation())))
        .thenReturn(List.of(transferEquityRow));

    var context = equityChangeService.getEquityChangeContext(LICENCE_CORRECTION, changeId);

    assertThat(context).isEqualTo(new EquityChangeContext(List.of(), List.of(transferEquityRow), null));
  }

  @Test
  void getEquityChangeContext_whenSubareaSetEquityChange_returnsSubareaRowsAndLabel() {
    var changeId = UUID.randomUUID().toString();
    var subareaEquityRow = new SetEquityRow(TRANSFER_TO_NAME, BigDecimal.TEN);
    givenStagedChange(addChange(changeId, subareaSetEquityOperation()), subareaSetEquityOperation());

    when(setEquityCorrectionService.getSetEquityViews(List.of(subareaSetEquityOperation())))
        .thenReturn(List.of(subareaEquityRow));
    when(featureService.getFeaturesByIds(List.of(BLOCK_FEATURE_ID)))
        .thenReturn(List.of(FeatureTestUtil.builder().withId(BLOCK_FEATURE_ID).withFeatureName("21/1").build()));

    var context = equityChangeService.getEquityChangeContext(LICENCE_CORRECTION, changeId);

    assertThat(context).isEqualTo(
        new EquityChangeContext(List.of(subareaEquityRow), List.of(), "Block 21/1 - Subarea A"));
  }

  @Test
  void getEquityChangeContext_whenSubareaTransferEquityChange_returnsTransferRowsAndLabel() {
    var changeId = UUID.randomUUID().toString();
    var operation = LicenceOperation.newSubareaTransferEquityOperation()
        .withBlockFeatureId(BLOCK_FEATURE_ID)
        .withSubarea(SUBAREA)
        .withTransferFrom(TRANSFER_FROM_ID)
        .withTransferTo(TRANSFER_TO_ID)
        .withEquity(BigDecimal.TEN)
        .build();
    var transferEquityRow = new TransferEquityHoldingView(TRANSFER_FROM_NAME, TRANSFER_TO_NAME, BigDecimal.TEN, null);
    givenStagedChange(addChange(changeId, operation), operation);

    when(transferEquityCorrectionService.getTransferEquityViews(List.of(operation)))
        .thenReturn(List.of(transferEquityRow));
    when(featureService.getFeaturesByIds(List.of(BLOCK_FEATURE_ID)))
        .thenReturn(List.of(FeatureTestUtil.builder().withId(BLOCK_FEATURE_ID).withFeatureName("21/1").build()));

    var context = equityChangeService.getEquityChangeContext(LICENCE_CORRECTION, changeId);

    assertThat(context).isEqualTo(
        new EquityChangeContext(List.of(), List.of(transferEquityRow), "Block 21/1 - Subarea A"));
  }

  @Test
  void getEquityChangeContext_whenSubareaBlockNotFound_thenLabelIsUnknownBlock() {
    var changeId = UUID.randomUUID().toString();
    givenStagedChange(addChange(changeId, subareaSetEquityOperation()), subareaSetEquityOperation());

    var subareaEquityRows = List.of(new SetEquityRow(TRANSFER_TO_NAME, BigDecimal.TEN));

    when(setEquityCorrectionService.getSetEquityViews(List.of(subareaSetEquityOperation()))).thenReturn(subareaEquityRows);
    when(featureService.getFeaturesByIds(List.of(BLOCK_FEATURE_ID))).thenReturn(List.of());

    var context = equityChangeService.getEquityChangeContext(LICENCE_CORRECTION, changeId);

    assertThat(context).isEqualTo(new EquityChangeContext(subareaEquityRows, List.of(), "Unknown block - Subarea A"));
  }

  @Test
  void getExecutedEquityChangeContext_whenSetEquityChange_returnsSetEquityRows() {
    var changeId = UUID.randomUUID();
    var setEquityOperation = LicenceOperation.newSetEquityOperation()
        .withTransferTo(TRANSFER_TO_ID)
        .withEquity(BigDecimal.TEN)
        .build();
    var liveChange = LicencePositionChangeTestUtil.newBuilder()
        .withId(changeId)
        .withOperations(List.of(setEquityOperation))
        .build();
    var setEquityRow = new SetEquityRow(TRANSFER_TO_NAME, BigDecimal.TEN);

    when(licencePositionChangeService.getByIdOrThrow(changeId)).thenReturn(liveChange);
    when(setEquityCorrectionService.getSetEquityViews(List.of(setEquityOperation)))
        .thenReturn(List.of(setEquityRow));
    when(transferEquityCorrectionService.getTransferEquityViews(List.of())).thenReturn(List.of());

    var context = equityChangeService.getExecutedEquityChangeContext(changeId.toString());

    assertThat(context.setEquityRows()).containsExactly(setEquityRow);
    assertThat(context.transferEquityRows()).isEmpty();
  }

  @Test
  void getExecutedEquityChangeContext_whenTransferEquityChange_returnsTransferRows() {
    var changeId = UUID.randomUUID();
    var transferEquityOperation = LicenceOperation.newTransferEquityOperation()
        .withTransferFrom(TRANSFER_FROM_ID)
        .withTransferTo(TRANSFER_TO_ID)
        .withEquity(BigDecimal.TEN)
        .build();
    var liveChange = LicencePositionChangeTestUtil.newBuilder()
        .withId(changeId)
        .withOperations(List.of(transferEquityOperation))
        .build();

    var transferEquityRow = new TransferEquityHoldingView(TRANSFER_FROM_NAME, TRANSFER_TO_NAME, BigDecimal.TEN, null);

    when(licencePositionChangeService.getByIdOrThrow(changeId)).thenReturn(liveChange);
    when(setEquityCorrectionService.getSetEquityViews(List.of())).thenReturn(List.of());
    when(transferEquityCorrectionService.getTransferEquityViews(List.of(transferEquityOperation)))
        .thenReturn(List.of(transferEquityRow));

    var context = equityChangeService.getExecutedEquityChangeContext(changeId.toString());

    assertThat(context.setEquityRows()).isEmpty();
    assertThat(context.transferEquityRows()).containsExactly(transferEquityRow);
  }

  private LicencePositionStagedPayload givenStagedChange(
      LicencePositionChangeType change,
      LicenceOperation... resolvedOperations
  ) {
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withChangeType(LicencePositionStagedPayloadChangeType.UPDATE_POSITION)
        .withTargetLicencePosition(LICENCE_POSITION)
        .withPayload(new UpdateLicencePositionPayload(null, null, CORRECTION_REFERENCE, List.of(change)))
        .build();

    when(correctionStagedPayloadService.getPositionStagedPayloadContainingChange(LICENCE_CORRECTION, change.changeId()))
        .thenReturn(positionStagedPayload);
    when(licencePositionStagedPayloadService.getStagedChangeOrThrow(positionStagedPayload, change.changeId()))
        .thenReturn(change);
    when(licencePositionStagedPayloadService.resolveStagedChangeOperations(change))
        .thenReturn(List.of(resolvedOperations));

    return positionStagedPayload;
  }

  private static SetEquityOperation setEquityOperation() {
    return LicenceOperation.newSetEquityOperation().withTransferTo(TRANSFER_TO_ID).withEquity(BigDecimal.TEN).build();
  }

  private static TransferEquityOperation transferEquityOperation() {
    return LicenceOperation.newTransferEquityOperation()
        .withTransferFrom(TRANSFER_FROM_ID)
        .withTransferTo(TRANSFER_TO_ID)
        .withEquity(BigDecimal.TEN)
        .build();
  }

  private static SubareaSetEquityOperation subareaSetEquityOperation() {
    return LicenceOperation.newSubareaSetEquityOperation()
        .withBlockFeatureId(BLOCK_FEATURE_ID)
        .withSubarea(SUBAREA)
        .withTransferTo(TRANSFER_TO_ID)
        .withEquity(BigDecimal.TEN)
        .build();
  }

  private LicencePositionChangeType addChange(String changeId, LicenceOperation operation) {
    return LicencePositionChangeType.addChange()
        .withChangeId(changeId)
        .withChangeOrder(1)
        .withOperations(List.of(LicencePositionChangeOperation.newLicencePositionAddOperation()
            .withOperationId(operation.id())
            .withOperation(operation)
            .build()))
        .build();
  }

  private LicencePositionChangeType setEquityAddChange(String changeId) {
    var operation = LicenceOperation.newSetEquityOperation()
        .withTransferTo(TRANSFER_TO_ID)
        .withEquity(BigDecimal.TEN)
        .build();
    return LicencePositionChangeType.addChange()
        .withChangeId(changeId)
        .withChangeOrder(1)
        .withOperations(List.of(LicencePositionChangeOperation.newLicencePositionAddOperation()
            .withOperationId(operation.id())
            .withOperation(operation)
            .build()))
        .build();
  }

  private LicencePositionChangeType transferEquityAddChange(String changeId) {
    var operation = LicenceOperation.newTransferEquityOperation()
        .withTransferFrom(TRANSFER_FROM_ID)
        .withTransferTo(TRANSFER_TO_ID)
        .withEquity(BigDecimal.TEN)
        .build();
    return LicencePositionChangeType.addChange()
        .withChangeId(changeId)
        .withChangeOrder(1)
        .withOperations(List.of(LicencePositionChangeOperation.newLicencePositionAddOperation()
            .withOperationId(operation.id())
            .withOperation(operation)
            .build()))
        .build();
  }
}