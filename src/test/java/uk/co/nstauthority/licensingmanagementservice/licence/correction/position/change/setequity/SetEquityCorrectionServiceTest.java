package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.setequity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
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
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationUnitQueryService;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrection;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrectionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionPosition;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionStagedPayloadService;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenceOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SetEquityOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.SetEquityRow;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadChangeType;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadService;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changeoperation.LicencePositionChangeOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.LicencePositionChangeType;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.UpdateLicencePositionPayload;

@ExtendWith(MockitoExtension.class)
class SetEquityCorrectionServiceTest {

  private static final Licence LICENCE = LicenceTestUtil.builder().build();
  private static final LicenceCorrection LICENCE_CORRECTION = LicenceCorrectionTestUtil.newBuilder()
      .withLicence(LICENCE)
      .build();
  private static final String CORRECTION_REFERENCE = "TEST-REF";
  private static final LicencePosition LICENCE_POSITION = LicencePositionTestUtil.newBuilder()
      .withLicence(LICENCE)
      .build();
  private static final int TRANSFER_TO_ID = 116;

  @Mock
  private CorrectionStagedPayloadService correctionStagedPayloadService;

  @Mock
  private LicencePositionStagedPayloadService licencePositionStagedPayloadService;

  @Mock
  private OrganisationUnitQueryService organisationUnitQueryService;

  @InjectMocks
  private SetEquityCorrectionService setEquityCorrectionService;

  @Captor
  private ArgumentCaptor<Predicate<SetEquityOperation>> operationToReplaceCaptor;

  @Test
  void getCommittedSetEquityOperations_returnsSetEquityOperationsFromThePayload() {
    var change = setEquityAddChange(UUID.randomUUID().toString());
    var payload = new UpdateLicencePositionPayload(null, null, CORRECTION_REFERENCE, List.of(change));
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().withPayload(payload).build();
    var operations = List.of(setEquityOp(TRANSFER_TO_ID, 10));

    when(licencePositionStagedPayloadService.getAddOperationsOfType(List.of(change), SetEquityOperation.class))
        .thenReturn(operations);

    assertThat(setEquityCorrectionService.getCommittedSetEquityOperations(positionStagedPayload)).isEqualTo(operations);
  }

  @Test
  void commitSetEquity_replacesTheSetEquityAddChangeOnTheCorrection() {
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().build();
    var operations = List.of(setEquityOp(TRANSFER_TO_ID, 10));

    setEquityCorrectionService.commitSetEquity(positionStagedPayload, operations);

    verify(licencePositionStagedPayloadService).replaceAddChangeFor(positionStagedPayload, SetEquityOperation.class, operations);
  }

  @Test
  void getSetEquityViews_mapsOperationsToViewsWithResolvedNames() {
    when(organisationUnitQueryService.getOrganisationUnitNamesByIds(List.of(1, 2)))
        .thenReturn(Map.of(1, "Org One", 2, "Org Two"));

    var views = setEquityCorrectionService.getSetEquityViews(List.of(setEquityOp(1, 40), setEquityOp(2, 60)));

    assertThat(views)
        .extracting(SetEquityRow::organisationName, SetEquityRow::equity)
        .containsExactly(
            tuple("Org One", BigDecimal.valueOf(40)),
            tuple("Org Two", BigDecimal.valueOf(60))
        );
  }

  @Test
  void getSetEquityViews_whenNameUnknown_usesEmptyString() {
    when(organisationUnitQueryService.getOrganisationUnitNamesByIds(List.of(1))).thenReturn(Map.of());

    var views = setEquityCorrectionService.getSetEquityViews(List.of(setEquityOp(1, 40)));

    assertThat(views).singleElement().extracting(SetEquityRow::organisationName).isEqualTo("");
  }

  @Test
  void commitSetEquity_whenExecutedPosition_replacesSetEquityOnTheUpdatePositionStagedPayload() {
    var operations = List.of(setEquityOp(TRANSFER_TO_ID, 10));
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withChangeType(LicencePositionStagedPayloadChangeType.UPDATE_POSITION)
        .withTargetLicencePosition(LICENCE_POSITION)
        .build();

    when(correctionStagedPayloadService.getOrBuildUpdatePositionStagedPayload(LICENCE_CORRECTION, LICENCE_POSITION))
        .thenReturn(positionStagedPayload);

    setEquityCorrectionService.commitSetEquity(new CorrectionPosition.Executed(LICENCE_CORRECTION, LICENCE_POSITION), operations);

    verify(correctionStagedPayloadService).replaceAddChangeForExecutedPosition(
        eq(positionStagedPayload),
        eq(SetEquityOperation.class),
        operationToReplaceCaptor.capture(),
        eq(operations));
    assertThat(operationToReplaceCaptor.getValue())
        .accepts(setEquityOp(TRANSFER_TO_ID, 10), setEquityOp(1, 40));
  }

  @Test
  void getCommittedSetEquityOperations_whenExecutedPositionAndUpdatePositionStagedPayloadExists_returnsOperations() {
    var change = setEquityAddChange(UUID.randomUUID().toString());
    var payload = new UpdateLicencePositionPayload(null, null, CORRECTION_REFERENCE, List.of(change));
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withChangeType(LicencePositionStagedPayloadChangeType.UPDATE_POSITION)
        .withTargetLicencePosition(LICENCE_POSITION)
        .withPayload(payload)
        .build();
    var operations = List.of(setEquityOp(TRANSFER_TO_ID, 10));

    when(correctionStagedPayloadService.findUpdatePositionStagedPayload(LICENCE_CORRECTION, LICENCE_POSITION))
        .thenReturn(Optional.of(positionStagedPayload));
    when(licencePositionStagedPayloadService.getAddOperationsOfType(List.of(change), SetEquityOperation.class))
        .thenReturn(operations);

    assertThat(setEquityCorrectionService
        .getCommittedSetEquityOperations(new CorrectionPosition.Executed(LICENCE_CORRECTION, LICENCE_POSITION)))
        .isEqualTo(operations);
  }

  @Test
  void getCommittedSetEquityOperations_whenExecutedPositionAndNoPositionStagedPayload_returnsEmpty() {
    when(correctionStagedPayloadService.findUpdatePositionStagedPayload(LICENCE_CORRECTION, LICENCE_POSITION))
        .thenReturn(Optional.empty());

    assertThat(setEquityCorrectionService
        .getCommittedSetEquityOperations(new CorrectionPosition.Executed(LICENCE_CORRECTION, LICENCE_POSITION)))
        .isEmpty();
  }

  private static SetEquityOperation setEquityOp(int transferTo, int equity) {
    return new SetEquityOperation(transferTo, BigDecimal.valueOf(equity));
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
}