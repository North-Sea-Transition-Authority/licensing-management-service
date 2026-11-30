package uk.co.nstauthority.licensingmanagementservice.licence.position.change.util;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Month;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenceOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SetEquityOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChange;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChangeTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadChangeType;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changeoperation.LicencePositionChangeOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.AddChange;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.LicencePositionChangeType;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.UpdateChangeOperations;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.CreateLicencePositionPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.CreateLicencePositionPayloadTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.UpdateLicencePositionPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.UpdateLicencePositionPayloadTestUtil;

class LicencePositionChangeUtilTest {

  private static final int TRANSFER_TO_ID = 300;
  private static final LocalDate POSITION_DATE = LocalDate.of(2026, Month.JANUARY, 1);
  private static final int POSITION_DATE_ORDER = 1;
  private static final LicencePosition LICENCE_POSITION = LicencePositionTestUtil.newBuilder().build();

  @Test
  void removeChangeById_dropsMatchingChangeKeepsOthers() {
    var removedId = UUID.randomUUID().toString();
    var kept = setEquityAddChange(UUID.randomUUID().toString());
    var removed = setEquityAddChange(removedId);

    var result = LicencePositionChangeUtil.removeChangeById(List.of(kept, removed), removedId);

    assertThat(result).containsExactly(kept);
  }

  @Test
  void removeChangeById_whenNoMatch_returnsUnchanged() {
    var change = setEquityAddChange(UUID.randomUUID().toString());

    var result = LicencePositionChangeUtil.removeChangeById(List.of(change), UUID.randomUUID().toString());

    assertThat(result).containsExactly(change);
  }

  @Test
  void removeChangeById_alsoDropsTheChangeOrderCorrection() {
    var removedId = UUID.randomUUID().toString();
    var edit = setEquityAddChange(removedId);
    var order = LicencePositionChangeType.updateChangeOrder().withChangeId(removedId).withChangeOrder(2).build();

    var result = LicencePositionChangeUtil.removeChangeById(List.of(edit, order), removedId);

    assertThat(result).isEmpty();
  }

  @Test
  void removeChangesById_keepsTheChangeOrderCorrectionForThatChange() {
    var undoneId = UUID.randomUUID().toString();
    var edit = setEquityAddChange(undoneId);
    var order = LicencePositionChangeType.updateChangeOrder().withChangeId(undoneId).withChangeOrder(2).build();

    var result = LicencePositionChangeType.removeChangesById(List.of(edit, order), undoneId);

    assertThat(result).containsExactly(order);
  }

  @Test
  void removeChangesById_keepsOtherChangesUntouched() {
    var undoneId = UUID.randomUUID().toString();
    var otherId = UUID.randomUUID().toString();
    var otherEdit = setEquityAddChange(otherId);
    var otherOrder = LicencePositionChangeType.updateChangeOrder().withChangeId(otherId).withChangeOrder(1).build();

    var result = LicencePositionChangeType.removeChangesById(
        List.of(setEquityAddChange(undoneId), otherEdit, otherOrder), undoneId);

    assertThat(result).containsExactly(otherEdit, otherOrder);
  }

  @Test
  void isUpdateChangeOrder_whenUpdateChangeOrder_isTrue() {
    var change = LicencePositionChangeType.updateChangeOrder()
        .withChangeId(UUID.randomUUID().toString())
        .withChangeOrder(1)
        .build();

    assertThat(change.isUpdateChangeOrder()).isTrue();
  }

  @Test
  void isUpdateChangeOrder_whenAddChange_isFalse() {
    assertThat(setEquityAddChange(UUID.randomUUID().toString()).isUpdateChangeOrder()).isFalse();
  }

  @Test
  void positionDateAndOrderUnchanged_whenUpdatePositionWithNullDateAndOrder_returnsTrue() {
    var correction = updatePositionStagedPayload(null, null);

    assertThat(LicencePositionChangeUtil.positionDateAndOrderUnchanged(correction)).isTrue();
  }

  @Test
  void positionDateAndOrderUnchanged_whenDateMatchesLivePosition_returnsTrue() {
    var correction = updatePositionStagedPayload(POSITION_DATE, POSITION_DATE_ORDER);

    assertThat(LicencePositionChangeUtil.positionDateAndOrderUnchanged(correction)).isTrue();
  }

  @Test
  void positionDateAndOrderUnchanged_whenDateChanged_returnsFalse() {
    var correction = updatePositionStagedPayload(LocalDate.of(2026, Month.MARCH, 1), null);

    assertThat(LicencePositionChangeUtil.positionDateAndOrderUnchanged(correction)).isFalse();
  }

  @Test
  void positionDateAndOrderUnchanged_whenOrderChanged_returnsFalse() {
    var correction = updatePositionStagedPayload(null, 2);

    assertThat(LicencePositionChangeUtil.positionDateAndOrderUnchanged(correction)).isFalse();
  }

  @Test
  void operationsOf_change_returnsAddChangeOperations() {
    var operation = LicenceOperation.newSetEquityOperation().withTransferTo(TRANSFER_TO_ID).withEquity(BigDecimal.TEN)
        .build();
    var change = setEquityAddChange(UUID.randomUUID().toString(), operation);

    assertThat(LicencePositionChangeType.operationsOf(change)).containsExactly(operation);
  }

  @Test
  void operationsOf_change_whenUpdateChangeOperations_returnsUpdateOperations() {
    var operation = LicenceOperation.newSetEquityOperation().withTransferTo(TRANSFER_TO_ID).withEquity(BigDecimal.TEN)
        .build();
    var change = LicencePositionChangeType.updateChangeOperations()
        .withChangeId(UUID.randomUUID().toString())
        .withOperations(List.of(LicencePositionChangeOperation.newLicencePositionUpdateOperation()
            .withOperationId(operation.id())
            .withOperation(operation)
            .build()))
        .build();

    assertThat(LicencePositionChangeType.operationsOf(change)).containsExactly(operation);
  }

  @Test
  void operationsOf_change_whenRemoveChange_returnsEmpty() {
    var change = LicencePositionChangeType.removeChange().withChangeId(UUID.randomUUID().toString()).build();

    assertThat(LicencePositionChangeType.operationsOf(change)).isEmpty();
  }

  @Test
  void operationsOf_liveChange_returnsOperations() {
    var operation = LicenceOperation.newSetEquityOperation().withTransferTo(TRANSFER_TO_ID).withEquity(BigDecimal.TEN)
        .build();
    var liveChange = new LicencePositionChange();
    liveChange.setOperations(List.of(operation));

    assertThat(LicencePositionChange.operationsOf(liveChange)).containsExactly(operation);
  }

  @Test
  void operationsOf_liveChange_whenNullOperations_returnsEmpty() {
    assertThat(LicencePositionChange.operationsOf(new LicencePositionChange())).isEmpty();
  }

  @Test
  void getUpdatedChangePositionIds() {
    var addedPositionId = UUID.randomUUID();
    var updatedOnExecutedPosition = UpdateChangeOperations.buildUpdateChange(
        UUID.randomUUID().toString(),
        new SubareaOperation(UUID.randomUUID(), List.of(), List.of())
    );
    var updatedOnAddedPosition = UpdateChangeOperations.buildUpdateChange(
        UUID.randomUUID().toString(),
        new SubareaOperation(UUID.randomUUID(), List.of(), List.of())
    );
    var addChange = AddChange.buildOperationsChange(
        List.of(new SubareaOperation(UUID.randomUUID(), List.of(), List.of())),
        1
    );

    var result = LicencePositionChangeUtil.getUpdatedChangePositionIds(List.of(
        updateStagedPayloadFor(
            LICENCE_POSITION,
            UpdateLicencePositionPayloadTestUtil.newBuilder()
                .withChanges(List.of(updatedOnExecutedPosition))
                .build()
        ),
        addStagedPayloadFor(CreateLicencePositionPayloadTestUtil.newBuilder()
            .withLicencePositionId(addedPositionId.toString())
            .withChanges(List.of(updatedOnAddedPosition, addChange))
            .build()),
        removeStagedPayloadFor(LicencePositionTestUtil.newBuilder().build())
    ));

    assertThat(result).isEqualTo(Map.of(
        updatedOnExecutedPosition.changeId(), LICENCE_POSITION.getId(),
        updatedOnAddedPosition.changeId(), addedPositionId
    ));
  }

  @Test
  void withoutMovedAwayChanges() {
    var unstagedChange = liveChangeWithOrder(1);
    var changeUpdatedInPlace = liveChangeWithOrder(2);
    var movedAwayChange = liveChangeWithOrder(3);

    var result = LicencePositionChangeUtil.withoutMovedAwayChanges(
        List.of(unstagedChange, changeUpdatedInPlace, movedAwayChange),
        LICENCE_POSITION.getId(),
        Map.of(
            changeUpdatedInPlace.getId().toString(), LICENCE_POSITION.getId(),
            movedAwayChange.getId().toString(), UUID.randomUUID()
        )
    );

    assertThat(result).containsExactly(unstagedChange, changeUpdatedInPlace);
  }

  private LicencePositionStagedPayload updatePositionStagedPayload(LocalDate effectiveDate, Integer effectiveDateOrder) {
    var position = LicencePositionTestUtil.newBuilder()
        .withPositionDate(POSITION_DATE)
        .withPositionOrder(POSITION_DATE_ORDER)
        .build();
    var payload = new UpdateLicencePositionPayload(effectiveDate, effectiveDateOrder, "TEST-REF", List.of());
    return LicencePositionStagedPayloadTestUtil.newBuilder()
        .withChangeType(LicencePositionStagedPayloadChangeType.UPDATE_POSITION)
        .withTargetLicencePosition(position)
        .withPayload(payload)
        .build();
  }

  private LicencePositionChangeType setEquityAddChange(String changeId) {
    return setEquityAddChange(changeId,
        LicenceOperation.newSetEquityOperation().withTransferTo(TRANSFER_TO_ID).withEquity(BigDecimal.TEN).build());
  }

  private LicencePositionChangeType setEquityAddChange(String changeId, SetEquityOperation operation) {
    return LicencePositionChangeType.addChange()
        .withChangeId(changeId)
        .withChangeOrder(1)
        .withOperations(List.of(LicencePositionChangeOperation.newLicencePositionAddOperation()
            .withOperationId(operation.id())
            .withOperation(operation)
            .build()))
        .build();
  }

  private static LicencePositionChange liveChangeWithOrder(int changeOrder) {
    return LicencePositionChangeTestUtil.newBuilder()
        .withLicencePosition(LICENCE_POSITION)
        .withChangeOrder(changeOrder)
        .withOperations(List.of(new SubareaOperation(UUID.randomUUID(), List.of(), List.of())))
        .build();
  }

  private static LicencePositionStagedPayload updateStagedPayloadFor(LicencePosition target, UpdateLicencePositionPayload payload) {
    return LicencePositionStagedPayloadTestUtil.newBuilder()
        .withChangeType(LicencePositionStagedPayloadChangeType.UPDATE_POSITION)
        .withTargetLicencePosition(target)
        .withPayload(payload)
        .build();
  }

  private static LicencePositionStagedPayload removeStagedPayloadFor(LicencePosition target) {
    return LicencePositionStagedPayloadTestUtil.newBuilder()
        .withChangeType(LicencePositionStagedPayloadChangeType.REMOVE_POSITION)
        .withTargetLicencePosition(target)
        .build();
  }

  private static LicencePositionStagedPayload addStagedPayloadFor(CreateLicencePositionPayload payload) {
    return LicencePositionStagedPayloadTestUtil.newBuilder()
        .withChangeType(LicencePositionStagedPayloadChangeType.ADD_POSITION)
        .withPayload(payload)
        .build();
  }
}
