package uk.co.nstauthority.licensingmanagementservice.licence.staged;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Month;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenceOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.PartialSurrenderOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SetEquityOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaDetails;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaSetEquityOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChange;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChangeService;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChangeTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.PositionChange;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changeoperation.LicencePositionChangeOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.AddChange;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.LicencePositionChangeType;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.UpdateChangeOperations;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.CreateLicencePositionPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.CreateLicencePositionPayloadTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.LicencePositionPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.UpdateLicencePositionPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.UpdateLicencePositionPayloadTestUtil;

@ExtendWith(MockitoExtension.class)
class LicencePositionStagedPayloadServiceTest {

  private static final Licence LICENCE = LicenceTestUtil.builder().build();
  private static final LocalDate POSITION_DATE = LocalDate.of(2026, Month.JUNE, 5);
  private static final LicencePosition LICENCE_POSITION = LicencePositionTestUtil.newBuilder()
      .withLicence(LICENCE)
      .build();
  private static final LicencePositionStagedPayload POSITION_STAGED_PAYLOAD = LicencePositionStagedPayloadTestUtil.newBuilder().build();
  private static final Integer ADMINISTRATOR_ID = 116;

  @Mock
  private LicencePositionStagedPayloadRepository licencePositionStagedPayloadRepository;

  @Mock
  private LicencePositionChangeService licencePositionChangeService;

  @InjectMocks
  private LicencePositionStagedPayloadService licencePositionStagedPayloadService;

  @Captor
  private ArgumentCaptor<LicencePositionStagedPayload> licencePositionStagedPayloadCaptor;

  @Test
  void findByTargetLicencePositions() {
    var payload = LicencePositionStagedPayloadTestUtil.newBuilder().build();
    var position = LicencePositionTestUtil.newBuilder().build();
    when(licencePositionStagedPayloadRepository.findByTargetLicencePositionIn(List.of(position)))
        .thenReturn(List.of(payload));
    assertThat(licencePositionStagedPayloadService.findByTargetLicencePositions(List.of(position)))
        .isEqualTo(List.of(payload));
  }

  @Test
  void save() {
    when(licencePositionStagedPayloadRepository.save(POSITION_STAGED_PAYLOAD)).thenReturn(POSITION_STAGED_PAYLOAD);

    var result = licencePositionStagedPayloadService.save(POSITION_STAGED_PAYLOAD);

    assertThat(result).isEqualTo(POSITION_STAGED_PAYLOAD);
  }

  @Test
  void delete() {
    licencePositionStagedPayloadService.delete(POSITION_STAGED_PAYLOAD);

    verify(licencePositionStagedPayloadRepository).delete(POSITION_STAGED_PAYLOAD);
  }

  @Test
  void getRemovedPositionIds_returnsOnlyTheTargetsOfRemovePositionStagedPayloads() {
    var removedPosition = LicencePositionTestUtil.newBuilder().build();
    var updatedPosition = LicencePositionTestUtil.newBuilder().build();

    var removeStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withChangeType(LicencePositionStagedPayloadChangeType.REMOVE_POSITION)
        .withTargetLicencePosition(removedPosition)
        .withPayload(null)
        .build();
    var updateStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withChangeType(LicencePositionStagedPayloadChangeType.UPDATE_POSITION)
        .withTargetLicencePosition(updatedPosition)
        .build();
    var addStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withChangeType(LicencePositionStagedPayloadChangeType.ADD_POSITION)
        .withTargetLicencePosition(null)
        .build();

    var result = LicencePositionStagedPayloadService.getRemovedPositionIds(
        List.of(removeStagedPayload, updateStagedPayload, addStagedPayload));

    assertThat(result).containsExactly(removedPosition.getId());
  }

  @Test
  void getAddOperationsOfType_whenNoMatchingChange_returnsEmpty() {
    assertThat(licencePositionStagedPayloadService.getAddOperationsOfType(List.of(), SetEquityOperation.class))
        .isEmpty();
  }

  @Test
  void getAddOperationsOfType_returnsTheOperationsFromMatchingAddChanges() {
    var changes = List.of(setEquityChange(List.of(setEquityOp(1, 40), setEquityOp(2, 60))));

    assertThat(licencePositionStagedPayloadService.getAddOperationsOfType(changes, SetEquityOperation.class))
        .extracting(SetEquityOperation::transferTo)
        .containsExactly(1, 2);
  }

  @Test
  void replaceAddChangeFor_whenNoExistingChange_createsOneWithTheOperations() {
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withPayload(CreateLicencePositionPayloadTestUtil.newBuilder().withChanges(List.of()).build())
        .build();

    licencePositionStagedPayloadService.replaceAddChangeFor(
        positionStagedPayload, SetEquityOperation.class, List.of(setEquityOp(1, 100)));

    verify(licencePositionStagedPayloadRepository).save(licencePositionStagedPayloadCaptor.capture());
    var payload = (CreateLicencePositionPayload) licencePositionStagedPayloadCaptor.getValue().getPayload();
    assertThat(payload.changes()).hasSize(1);
  }

  @Test
  void replaceAddChangeFor_whenExistingChange_replacesItsOperations() {
    var positionStagedPayload = positionStagedPayloadWithSetEquity(List.of(setEquityOp(1, 40)));

    licencePositionStagedPayloadService.replaceAddChangeFor(
        positionStagedPayload, SetEquityOperation.class, List.of(setEquityOp(1, 40), setEquityOp(2, 60)));

    verify(licencePositionStagedPayloadRepository).save(licencePositionStagedPayloadCaptor.capture());
    var payload = (CreateLicencePositionPayload) licencePositionStagedPayloadCaptor.getValue().getPayload();
    var change = (AddChange) payload.changes().getFirst();
    assertThat(payload.changes()).hasSize(1);
    assertThat(change.operations()).hasSize(2);
  }

  @Test
  void replaceAddChangeFor_whenNoOperations_dropsTheChange() {
    var positionStagedPayload = positionStagedPayloadWithSetEquity(List.of(setEquityOp(1, 40)));

    licencePositionStagedPayloadService.replaceAddChangeFor(positionStagedPayload, SetEquityOperation.class, List.of());

    verify(licencePositionStagedPayloadRepository).save(licencePositionStagedPayloadCaptor.capture());
    var payload = (CreateLicencePositionPayload) licencePositionStagedPayloadCaptor.getValue().getPayload();
    assertThat(payload.changes()).isEmpty();
  }

  @Test
  void replaceAddChangeFor_retainsOtherChangeTypes() {
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withPayload(CreateLicencePositionPayloadTestUtil.newBuilder().withChanges(List.of()).build())
        .build();

    // seed an unrelated change type (administrator change) on the same position
    var administratorOperation = LicenceOperation.newAdministratorChange()
        .withOperator(ADMINISTRATOR_ID)
        .build();
    positionStagedPayload.setPayload(LicencePositionPayload.withChanges(
        positionStagedPayload.getPayload(),
        List.of(AddChange.buildOperationsChange(List.of(administratorOperation), 1))));

    licencePositionStagedPayloadService.replaceAddChangeFor(
        positionStagedPayload, SetEquityOperation.class, List.of(setEquityOp(1, 100)));

    var payload = (CreateLicencePositionPayload) positionStagedPayload.getPayload();
    assertThat(payload.changes()).hasSize(2);
    assertThat(licencePositionStagedPayloadService.getAddOperationsOfType(payload.changes(), SetEquityOperation.class))
        .extracting(SetEquityOperation::transferTo)
        .containsExactly(1);
  }

  private static SetEquityOperation setEquityOp(int transferTo, int equity) {
    return new SetEquityOperation(transferTo, BigDecimal.valueOf(equity));
  }

  private static LicencePositionStagedPayload positionStagedPayloadWithSetEquity(
      List<SetEquityOperation> operations) {
    var changeOperations = operations.stream()
        .map(operation -> (LicencePositionChangeOperation) LicencePositionChangeOperation.newLicencePositionAddOperation()
            .withOperationId(operation.id())
            .withOperation(operation)
            .build())
        .toList();
    var change = LicencePositionChangeType.addChange()
        .withChangeId(UUID.randomUUID().toString())
        .withChangeOrder(1)
        .withOperations(changeOperations)
        .build();
    var payload = CreateLicencePositionPayloadTestUtil.newBuilder()
        .withChanges(List.of(change))
        .build();
    return LicencePositionStagedPayloadTestUtil.newBuilder()
        .withTargetLicencePosition(null)
        .withPayload(payload)
        .build();
  }

  @Test
  void replaceAddChangeFor_whenUpdatePayload_rebuildsAsUpdatePayloadPreservingType() {
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withPayload(UpdateLicencePositionPayloadTestUtil.newBuilder().withChanges(List.of()).build())
        .build();

    licencePositionStagedPayloadService.replaceAddChangeFor(
        positionStagedPayload, SetEquityOperation.class, List.of(setEquityOp(1, 100)));

    verify(licencePositionStagedPayloadRepository).save(licencePositionStagedPayloadCaptor.capture());
    var payload = licencePositionStagedPayloadCaptor.getValue().getPayload();
    assertThat(payload).isInstanceOf(UpdateLicencePositionPayload.class);
    assertThat(payload.changes()).hasSize(1);
  }

  private static LicencePositionChangeType setEquityChange(List<SetEquityOperation> operations) {
    var changeOperations = operations.stream()
        .map(operation -> (LicencePositionChangeOperation) LicencePositionChangeOperation.newLicencePositionAddOperation()
            .withOperationId(operation.id())
            .withOperation(operation)
            .build())
        .toList();
    return LicencePositionChangeType.addChange()
        .withChangeId(UUID.randomUUID().toString())
        .withChangeOrder(1)
        .withOperations(changeOperations)
        .build();
  }

  @Test
  void resolveEffectiveDate_whenAddedPosition_returnsThePayloadEffectiveDate() {
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withTargetLicencePosition(null)
        .withPayload(CreateLicencePositionPayloadTestUtil.newBuilder()
            .withEffectiveDate(POSITION_DATE)
            .withChanges(List.of())
            .build())
        .build();

    assertThat(licencePositionStagedPayloadService.resolveEffectiveDate(positionStagedPayload)).isEqualTo(POSITION_DATE);
  }

  @Test
  void resolveEffectiveDate_whenExecutedPositionWithCorrectedDate_returnsTheCorrectedDate() {
    var correctedDate = POSITION_DATE.plusMonths(1);
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withTargetLicencePosition(LicencePositionTestUtil.newBuilder().withPositionDate(POSITION_DATE).build())
        .withChangeType(LicencePositionStagedPayloadChangeType.UPDATE_POSITION)
        .withPayload(UpdateLicencePositionPayloadTestUtil.newBuilder()
            .withEffectiveDate(correctedDate)
            .withChanges(List.of())
            .build())
        .build();

    assertThat(licencePositionStagedPayloadService.resolveEffectiveDate(positionStagedPayload)).isEqualTo(correctedDate);
  }

  @Test
  void resolveEffectiveDate_whenExecutedPositionWithNoCorrectedDate_returnsThePositionDate() {
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withTargetLicencePosition(LicencePositionTestUtil.newBuilder().withPositionDate(POSITION_DATE).build())
        .withChangeType(LicencePositionStagedPayloadChangeType.UPDATE_POSITION)
        .withPayload(UpdateLicencePositionPayloadTestUtil.newBuilder()
            .withEffectiveDate(null)
            .withChanges(List.of())
            .build())
        .build();

    assertThat(licencePositionStagedPayloadService.resolveEffectiveDate(positionStagedPayload)).isEqualTo(POSITION_DATE);
  }

  @Test
  void resolveEffectiveDate_whenExecutedPositionWithNoCorrectedDateAndNoTarget_thenThrows() {
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withTargetLicencePosition(null)
        .withChangeType(LicencePositionStagedPayloadChangeType.UPDATE_POSITION)
        .withPayload(UpdateLicencePositionPayloadTestUtil.newBuilder()
            .withEffectiveDate(null)
            .withChanges(List.of())
            .build())
        .build();

    assertThatThrownBy(() -> licencePositionStagedPayloadService.resolveEffectiveDate(positionStagedPayload))
        .isInstanceOf(IllegalStateException.class)
        .hasMessage(("Cannot resolve the effective date of licence position staged payload %s as it updates a position "
            + "but has no target").formatted(positionStagedPayload.getId()));
  }

  @Test
  void getCommittedChangeOfType_whenNoPositionStagedPayload_returnsEmpty() {
    assertThat(licencePositionStagedPayloadService.getCommittedChangeOfType(null, PartialSurrenderOperation.class))
        .isEmpty();
  }

  @Test
  void getCommittedChangeOfType_whenChangeOfTypeStaged_returnsTheOperation() {
    var operation = LicenceOperation.newPartialSurrenderOperation()
        .withSurrenderedFeatureIds(List.of(UUID.randomUUID()))
        .build();
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withPayload(CreateLicencePositionPayloadTestUtil.newBuilder()
            .withChanges(List.of(AddChange.buildOperationsChange(List.of(operation), 1)))
            .build())
        .build();

    assertThat(licencePositionStagedPayloadService.getCommittedChangeOfType(positionStagedPayload, PartialSurrenderOperation.class))
        .contains(operation);
  }

  @Test
  void getCommittedChangeOfType_whenNoChangeOfType_returnsEmpty() {
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withPayload(CreateLicencePositionPayloadTestUtil.newBuilder().withChanges(List.of()).build())
        .build();

    assertThat(licencePositionStagedPayloadService.getCommittedChangeOfType(positionStagedPayload, PartialSurrenderOperation.class))
        .isEmpty();
  }

  @Test
  void getAddOperationsOfType_ignoresOperationsStagedAsCorrections() {
    var added = LicenceOperation.newPartialSurrenderOperation()
        .withSurrenderedFeatureIds(List.of(UUID.randomUUID()))
        .build();
    var changes = List.<LicencePositionChangeType>of(
        AddChange.buildOperationsChange(List.of(added), 1),
        UpdateChangeOperations.buildUpdateChange(
            UUID.randomUUID().toString(),
            LicenceOperation.newPartialSurrenderOperation()
                .withSurrenderedFeatureIds(List.of(UUID.randomUUID()))
                .build()));

    assertThat(licencePositionStagedPayloadService.getAddOperationsOfType(changes, PartialSurrenderOperation.class))
        .containsExactly(added);
  }

  @Test
  void getChangesForAddedPosition_foldsAddedPositionStagedPayloadChanges() {
    var operation = new SubareaOperation(UUID.randomUUID(), List.of(), List.of());
    var addChange = AddChange.buildOperationsChange(List.of(operation), 1);
    var addedStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withPayload(CreateLicencePositionPayloadTestUtil.newBuilder()
            .withChanges(List.of(addChange))
            .build())
        .build();

    var result = licencePositionStagedPayloadService.getChangesForAddedPosition(addedStagedPayload);

    assertThat(result).containsExactly(
        new PositionChange(addChange.changeId(), 1, LicencePositionChangeType.ADD_CHANGE, List.of(operation)));
  }

  @Test
  void blockFeatureIdsAlreadyOperatedOnForAddedPosition_collectsFeatureIdsAcrossOperationTypes() {
    var subareaFeatureId = UUID.randomUUID();
    var surrenderFeatureIdOne = UUID.randomUUID();
    var surrenderFeatureIdTwo = UUID.randomUUID();
    var addedStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withPayload(CreateLicencePositionPayloadTestUtil.newBuilder()
            .withChanges(List.of(
                AddChange.buildOperationsChange(List.of(new SubareaOperation(subareaFeatureId, List.of(), List.of())), 1),
                AddChange.buildOperationsChange(List.of(
                    new PartialSurrenderOperation(
                        null, List.of(surrenderFeatureIdOne, surrenderFeatureIdTwo), null)), 2)))
            .build())
        .build();

    var result = licencePositionStagedPayloadService.blockFeatureIdsAlreadyOperatedOnForAddedPosition(addedStagedPayload);

    assertThat(result).containsExactlyInAnyOrder(subareaFeatureId, surrenderFeatureIdOne, surrenderFeatureIdTwo);
  }

  @Test
  void blockFeatureIdsAlreadyOperatedOnForAddedPosition_whenChangeIdExcluded_omitsThatChangesFeatureIds() {
    var excludedFeatureId = UUID.randomUUID();
    var excludedChange = AddChange.buildOperationsChange(List.of(new SubareaOperation(excludedFeatureId, List.of(), List.of())), 1);
    var retainedFeatureId = UUID.randomUUID();
    var retainedChange = AddChange.buildOperationsChange(List.of(new SubareaOperation(retainedFeatureId, List.of(), List.of())), 2);
    var addedStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withPayload(CreateLicencePositionPayloadTestUtil.newBuilder()
            .withChanges(List.of(excludedChange, retainedChange))
            .build())
        .build();

    var result = licencePositionStagedPayloadService.blockFeatureIdsAlreadyOperatedOnForAddedPosition(
        addedStagedPayload, excludedChange.changeId());

    assertThat(result).containsExactly(retainedFeatureId);
  }

  @Test
  void replaceAddChangeFor_whenOperationToReplaceGiven_thenReplacesOnlyTheMatchingChange() {
    var blockFeatureId = UUID.randomUUID();
    var subareaA = new SubareaDetails(UUID.randomUUID(), "Subarea A", "A");
    var subareaB = new SubareaDetails(UUID.randomUUID(), "Subarea B", "B");
    var subareaBOperation = new SubareaSetEquityOperation(blockFeatureId, subareaB, 2, BigDecimal.valueOf(100));
    var replacementOperation = new SubareaSetEquityOperation(blockFeatureId, subareaA, 3, BigDecimal.valueOf(100));
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withPayload(CreateLicencePositionPayloadTestUtil.newBuilder()
            .withChanges(List.of(
                AddChange.buildOperationsChange(
                    List.of(new SubareaSetEquityOperation(blockFeatureId, subareaA, 1, BigDecimal.valueOf(100))), 1),
                AddChange.buildOperationsChange(List.of(subareaBOperation), 2)))
            .build())
        .build();

    licencePositionStagedPayloadService.replaceAddChangeFor(
        positionStagedPayload,
        SubareaSetEquityOperation.class,
        operation -> operation.subarea().equals(subareaA),
        List.of(replacementOperation));

    verify(licencePositionStagedPayloadRepository).save(licencePositionStagedPayloadCaptor.capture());
    var payload = (CreateLicencePositionPayload) licencePositionStagedPayloadCaptor.getValue().getPayload();
    assertThat(licencePositionStagedPayloadService.getAddOperationsOfType(payload.changes(), SubareaSetEquityOperation.class))
        .containsExactly(subareaBOperation, replacementOperation);
  }

  @Test
  void addChanges() {
    var blockFeatureId = UUID.randomUUID();
    var stagedChange = AddChange.buildOperationsChange(
        List.of(new SubareaSetEquityOperation(
            blockFeatureId, new SubareaDetails(UUID.randomUUID(), "Subarea C", "C"), 1, BigDecimal.valueOf(100))),
        1
    );
    var positionStagedPayload = updatePositionStagedPayloadWith(List.of(stagedChange));
    var subareaAOperation = new SubareaSetEquityOperation(
        blockFeatureId, new SubareaDetails(UUID.randomUUID(), "Subarea A", "A"), 2, BigDecimal.valueOf(100));
    var subareaBOperation = new SubareaSetEquityOperation(
        blockFeatureId, new SubareaDetails(UUID.randomUUID(), "Subarea B", "B"), 3, BigDecimal.valueOf(100));

    licencePositionStagedPayloadService.addChanges(
        positionStagedPayload,
        List.of(List.of(subareaAOperation), List.of(subareaBOperation))
    );

    verify(licencePositionStagedPayloadRepository).save(licencePositionStagedPayloadCaptor.capture());
    assertThat(licencePositionStagedPayloadCaptor.getValue().getPayload().changes())
        .usingRecursiveComparison()
        .ignoringFields("changeId", "operations.operationId")
        .isEqualTo(List.of(
            stagedChange,
            AddChange.buildOperationsChange(List.of(subareaAOperation), 2),
            AddChange.buildOperationsChange(List.of(subareaBOperation), 3)
        ));
  }

  @Test
  void getStagedChangeOrThrow_whenTheChangeIsStaged_thenReturnsIt() {
    var change = AddChange.buildOperationsChange(List.of(new SubareaOperation(UUID.randomUUID(), List.of(), List.of())), 1);
    var positionStagedPayload = updatePositionStagedPayloadWith(List.of(change));

    var result = licencePositionStagedPayloadService.getStagedChangeOrThrow(positionStagedPayload, change.changeId());

    assertThat(result).isEqualTo(change);
  }

  @Test
  void getStagedChangeOrThrow_whenOnlyAChangeOrderIsStagedForThatId_thenThrows() {
    var changeId = UUID.randomUUID().toString();
    var positionStagedPayload = updatePositionStagedPayloadWith(List.of(
        LicencePositionChangeType.updateChangeOrder().withChangeId(changeId).withChangeOrder(2).build()));

    assertThatThrownBy(() -> licencePositionStagedPayloadService.getStagedChangeOrThrow(positionStagedPayload, changeId))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining(changeId);
  }

  @Test
  void getStagedChangeOrThrow_whenTheChangeIsNotStaged_thenThrows() {
    var changeId = UUID.randomUUID().toString();
    var positionStagedPayload = updatePositionStagedPayloadWith(List.of());

    assertThatThrownBy(() -> licencePositionStagedPayloadService.getStagedChangeOrThrow(positionStagedPayload, changeId))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining(changeId);
  }

  @Test
  void resolveStagedChangeOperations_whenTheChangeStagesItsOwnOperations_thenReturnsThem() {
    var operation = new SubareaOperation(UUID.randomUUID(), List.of(), List.of());
    var change = AddChange.buildOperationsChange(List.of(operation), 1);

    var result = licencePositionStagedPayloadService.resolveStagedChangeOperations(change);

    assertThat(result).containsExactly(operation);
  }

  @Test
  void resolveStagedChangeOperations_whenTheChangeRemovesALiveChange_thenReturnsTheLiveOperations() {
    var liveChangeId = UUID.randomUUID();
    var operation = new SubareaOperation(UUID.randomUUID(), List.of(), List.of());
    when(licencePositionChangeService.getByIdOrThrow(liveChangeId))
        .thenReturn(LicencePositionChangeTestUtil.newBuilder()
            .withId(liveChangeId)
            .withOperations(List.of(operation))
            .build());

    var result = licencePositionStagedPayloadService.resolveStagedChangeOperations(
        LicencePositionChangeType.removeChange().withChangeId(liveChangeId.toString()).build());

    assertThat(result).containsExactly(operation);
  }

  @Test
  void findStagedChangeOperation_whenTheChangeStagesAnOperationOfTheType_thenReturnsIt() {
    var subareaOperation = new SubareaOperation(UUID.randomUUID(), List.of(), List.of());
    var administratorOperation = LicenceOperation.newAdministratorChange().withOperator(ADMINISTRATOR_ID).build();
    var change = AddChange.buildOperationsChange(List.of(administratorOperation, subareaOperation), 1);

    var result = licencePositionStagedPayloadService.findStagedChangeOperation(change, SubareaOperation.class);

    assertThat(result).contains(subareaOperation);
  }

  @Test
  void findStagedChangeOperation_whenTheChangeStagesNoOperationOfTheType_thenReturnsEmpty() {
    var administratorOperation = LicenceOperation.newAdministratorChange().withOperator(ADMINISTRATOR_ID).build();
    var change = AddChange.buildOperationsChange(List.of(administratorOperation), 1);

    var result = licencePositionStagedPayloadService.findStagedChangeOperation(change, SubareaOperation.class);

    assertThat(result).isEmpty();
  }

  @Test
  void dropStagedChange_whenThePositionStagedPayloadIsLeftEmptyAndTheDateAndOrderAreUnchanged_thenDeletesIt() {
    var change = AddChange.buildOperationsChange(List.of(new SubareaOperation(UUID.randomUUID(), List.of(), List.of())), 1);
    var positionStagedPayload = updatePositionStagedPayloadWith(List.of(change));

    licencePositionStagedPayloadService.dropStagedChange(positionStagedPayload, change.changeId());

    verify(licencePositionStagedPayloadRepository).delete(positionStagedPayload);
    verify(licencePositionStagedPayloadRepository, never()).save(any());
  }

  @Test
  void dropStagedChange_whenOtherChangesRemain_thenSavesWithoutDeleting() {
    var change = AddChange.buildOperationsChange(List.of(new SubareaOperation(UUID.randomUUID(), List.of(), List.of())), 1);
    var retainedChange = AddChange.buildOperationsChange(List.of(new SubareaOperation(UUID.randomUUID(), List.of(), List.of())), 2);
    var positionStagedPayload = updatePositionStagedPayloadWith(List.of(change, retainedChange));

    licencePositionStagedPayloadService.dropStagedChange(positionStagedPayload, change.changeId());

    verify(licencePositionStagedPayloadRepository, never()).delete(any());
    verify(licencePositionStagedPayloadRepository).save(positionStagedPayload);
    assertThat(positionStagedPayload.getPayload().changes()).containsExactly(retainedChange);
  }

  @Test
  void dropStagedChange_whenAChangeOrderIsStagedForTheSameChange_thenThatIsKeptAndThePositionStagedPayloadSaved() {
    var change = AddChange.buildOperationsChange(List.of(new SubareaOperation(UUID.randomUUID(), List.of(), List.of())), 1);
    var changeOrder = LicencePositionChangeType.updateChangeOrder()
        .withChangeId(change.changeId()).withChangeOrder(2).build();
    var positionStagedPayload = updatePositionStagedPayloadWith(List.of(change, changeOrder));

    licencePositionStagedPayloadService.dropStagedChange(positionStagedPayload, change.changeId());

    verify(licencePositionStagedPayloadRepository, never()).delete(any());
    verify(licencePositionStagedPayloadRepository).save(positionStagedPayload);
    assertThat(positionStagedPayload.getPayload().changes()).containsExactly(changeOrder);
  }

  @Test
  void dropStagedChange_whenThePositionDateWasAlsoCorrected_thenSavesWithoutDeleting() {
    var change = AddChange.buildOperationsChange(List.of(new SubareaOperation(UUID.randomUUID(), List.of(), List.of())), 1);
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withChangeType(LicencePositionStagedPayloadChangeType.UPDATE_POSITION)
        .withTargetLicencePosition(LICENCE_POSITION)
        .withPayload(UpdateLicencePositionPayloadTestUtil.newBuilder()
            .withEffectiveDate(LICENCE_POSITION.getPositionDate().plusMonths(1))
            .withEffectiveDateOrder(LICENCE_POSITION.getPositionDateOrder())
            .withChanges(List.of(change))
            .build())
        .build();

    licencePositionStagedPayloadService.dropStagedChange(positionStagedPayload, change.changeId());

    verify(licencePositionStagedPayloadRepository, never()).delete(any());
    verify(licencePositionStagedPayloadRepository).save(positionStagedPayload);
    assertThat(positionStagedPayload.getPayload().changes()).isEmpty();
  }

  @Test
  void dropStagedChange_whenThePositionStagedPayloadAddsThePosition_thenSavesWithoutDeleting() {
    var change = AddChange.buildOperationsChange(List.of(new SubareaOperation(UUID.randomUUID(), List.of(), List.of())), 1);
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withChangeType(LicencePositionStagedPayloadChangeType.ADD_POSITION)
        .withTargetLicencePosition(null)
        .withPayload(CreateLicencePositionPayloadTestUtil.newBuilder().withChanges(List.of(change)).build())
        .build();

    licencePositionStagedPayloadService.dropStagedChange(positionStagedPayload, change.changeId());

    verify(licencePositionStagedPayloadRepository, never()).delete(any());
    verify(licencePositionStagedPayloadRepository).save(positionStagedPayload);
    assertThat(positionStagedPayload.getPayload().changes()).isEmpty();
  }

  @Test
  void dropStagedChange_whenALiveChangeWasMovedOntoThisPosition_thenItsChangeOrderIsDroppedToo() {
    var movedLiveChange = LicencePositionChangeTestUtil.newBuilder()
        .withLicencePosition(LicencePositionTestUtil.newBuilder().build())
        .build();
    var movedChangeId = movedLiveChange.getId().toString();
    var retainedChange = AddChange.buildOperationsChange(
        List.of(new SubareaOperation(UUID.randomUUID(), List.of(), List.of())),
        1
    );
    var positionStagedPayload = updatePositionStagedPayloadWith(List.of(
        UpdateChangeOperations.buildUpdateChange(
            movedChangeId,
            new SubareaOperation(UUID.randomUUID(), List.of(), List.of())
        ),
        LicencePositionChangeType.updateChangeOrder().withChangeId(movedChangeId).withChangeOrder(2).build(),
        retainedChange
    ));

    when(licencePositionChangeService.findById(movedLiveChange.getId())).thenReturn(Optional.of(movedLiveChange));

    licencePositionStagedPayloadService.dropStagedChange(positionStagedPayload, movedChangeId);

    verify(licencePositionStagedPayloadRepository).save(positionStagedPayload);
    assertThat(positionStagedPayload.getPayload().changes()).containsExactly(retainedChange);
  }

  @Test
  void dropStagedChange_whenALiveChangeOnThisPositionWasCorrected_thenItsChangeOrderIsKept() {
    var liveChange = liveChangeWithOrder(1);
    var liveChangeId = liveChange.getId().toString();
    var changeOrder = LicencePositionChangeType.updateChangeOrder().withChangeId(liveChangeId).withChangeOrder(2).build();
    var positionStagedPayload = updatePositionStagedPayloadWith(List.of(
        UpdateChangeOperations.buildUpdateChange(
            liveChangeId,
            new SubareaOperation(UUID.randomUUID(), List.of(), List.of())
        ),
        changeOrder
    ));

    when(licencePositionChangeService.findById(liveChange.getId())).thenReturn(Optional.of(liveChange));

    licencePositionStagedPayloadService.dropStagedChange(positionStagedPayload, liveChangeId);

    verify(licencePositionStagedPayloadRepository).save(positionStagedPayload);
    assertThat(positionStagedPayload.getPayload().changes()).containsExactly(changeOrder);
  }

  @Test
  void dropStagedChangeAndOrder_whenOtherChangesRemain_thenDropsTheChangeAndItsOrder() {
    var liveChange = liveChangeWithOrder(1);
    var liveChangeId = liveChange.getId().toString();
    var retainedChange = AddChange.buildOperationsChange(
        List.of(new SubareaOperation(UUID.randomUUID(), List.of(), List.of())),
        2
    );
    var positionStagedPayload = updatePositionStagedPayloadWith(List.of(
        UpdateChangeOperations.buildUpdateChange(
            liveChangeId,
            new SubareaOperation(UUID.randomUUID(), List.of(), List.of())
        ),
        LicencePositionChangeType.updateChangeOrder().withChangeId(liveChangeId).withChangeOrder(3).build(),
        retainedChange
    ));

    licencePositionStagedPayloadService.dropStagedChangeAndOrder(positionStagedPayload, liveChangeId);

    verify(licencePositionStagedPayloadRepository).save(positionStagedPayload);
    assertThat(positionStagedPayload.getPayload().changes()).containsExactly(retainedChange);
  }

  @Test
  void dropStagedChangeAndOrder_whenThePositionStagedPayloadWasOnlyBuilt_thenNeitherSavesNorDeletesIt() {
    var builtStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withId(null)
        .withChangeType(LicencePositionStagedPayloadChangeType.UPDATE_POSITION)
        .withTargetLicencePosition(LICENCE_POSITION)
        .withPayload(LicencePositionPayload.newUpdateLicencePositionPayload().withChanges(List.of()).build())
        .build();

    licencePositionStagedPayloadService.dropStagedChangeAndOrder(builtStagedPayload, UUID.randomUUID().toString());

    verify(licencePositionStagedPayloadRepository, never()).save(any());
    verify(licencePositionStagedPayloadRepository, never()).delete(any());
  }

  @Test
  void retrieveOperationsFromStagedPayloads_whenNoChanges_isEmpty() {
    assertThat(LicencePositionStagedPayloadService.getAllOperationsFromStagedPayloads(List.of())).isEmpty();
  }

  @Test
  void retrieveOperationsFromStagedPayloads_whenChanges_areFlattenedToList() {
    var operation1 = LicenceOperation.newLicenseeOperation().build();
    var operation2 = LicenceOperation.newAdministratorChange().withOperator(1).build();
    var operation3 = LicenceOperation.newExplorationOperatorOperation().withOperator(2).build();
    var changeOperation1 = LicencePositionChangeOperation.newLicencePositionUpdateOperation()
        .withOperationId(UUID.randomUUID()).withOperation(operation1).build();
    var changeOperation2 = LicencePositionChangeOperation.newLicencePositionUpdateOperation()
        .withOperationId(UUID.randomUUID()).withOperation(operation2).build();
    var changeOperation3 = LicencePositionChangeOperation.newLicencePositionUpdateOperation()
        .withOperationId(UUID.randomUUID()).withOperation(operation3).build();
    var changeType1 = LicencePositionChangeType.updateChangeOperations().withOperations(List.of(changeOperation1, changeOperation2)).build();
    var changeType2 = LicencePositionChangeType.updateChangeOperations().withOperations(List.of(changeOperation3)).build();
    var payload1 = CreateLicencePositionPayloadTestUtil.newBuilder().withChanges(List.of(changeType1)).build();
    var payload2 = UpdateLicencePositionPayloadTestUtil.newBuilder().withChanges(List.of(changeType2)).build();
    var stagedPayload1 = LicencePositionStagedPayloadTestUtil.newBuilder().withPayload(payload1).build();
    var stagedPayload2 = LicencePositionStagedPayloadTestUtil.newBuilder().withPayload(payload2).build();
    assertThat(LicencePositionStagedPayloadService.getAllOperationsFromStagedPayloads(List.of(stagedPayload1, stagedPayload2)))
        .isEqualTo(List.of(operation1, operation2, operation3));
  }

  private static LicencePositionChange liveChangeWithOrder(int changeOrder) {
    return LicencePositionChangeTestUtil.newBuilder()
        .withLicencePosition(LICENCE_POSITION)
        .withChangeOrder(changeOrder)
        .withOperations(List.of(new SubareaOperation(UUID.randomUUID(), List.of(), List.of())))
        .build();
  }

  private static LicencePositionStagedPayload updatePositionStagedPayloadWith(List<LicencePositionChangeType> changes) {
    return LicencePositionStagedPayloadTestUtil.newBuilder()
        .withChangeType(LicencePositionStagedPayloadChangeType.UPDATE_POSITION)
        .withTargetLicencePosition(LICENCE_POSITION)
        .withPayload(LicencePositionPayload.newUpdateLicencePositionPayload().withChanges(changes).build())
        .build();
  }
}