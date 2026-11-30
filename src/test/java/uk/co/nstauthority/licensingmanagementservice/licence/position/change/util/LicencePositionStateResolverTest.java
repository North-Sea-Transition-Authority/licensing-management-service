package uk.co.nstauthority.licensingmanagementservice.licence.position.change.util;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.partialsurrender.blocksurrendertype.BlockSurrenderType;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenceOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.PartialSurrenderOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.PartialSurrenderOperation.SurrenderDetails;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaDetails;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaSurrenderOutcome;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.ChronologicalPosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.ChronologicalPositionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.LicencePositionState;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.PositionChange;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.LicencePositionChangeType;

class LicencePositionStateResolverTest {
  private static final LicencePosition FIRST_POSITION = LicencePositionTestUtil.newBuilder().withPositionOrder(1).build();
  private static final LicencePosition SECOND_POSITION = LicencePositionTestUtil.newBuilder().withPositionOrder(2).build();
  private static final LicencePosition THIRD_POSITION = LicencePositionTestUtil.newBuilder().withPositionOrder(3).build();
  private static final LicencePosition FOURTH_POSITION = LicencePositionTestUtil.newBuilder().withPositionOrder(4).build();

  @Test
  void resolveStates_whenNoLicenseeChange_isEmpty() {
    var current = LicencePositionTestUtil.newBuilder().build();
    var currentChronological = ChronologicalPositionTestUtil.live(current);

    var result = LicencePositionStateResolver.resolve(List.of(currentChronological));

    assertThat(result.currentState(current.getId()).licenseeIds()).isEmpty();
  }

  @Test
  void resolveStates_withLicenseeChange_snapshotsEachPosition() {
    var earlierChronological = ChronologicalPositionTestUtil.live(
        FIRST_POSITION, LicenceOperation.newLicenseeOperation().withLicenseesToAdd(List.of(1, 2, 3)).build());
    var latestChronological = ChronologicalPositionTestUtil.live(
        SECOND_POSITION, LicenceOperation.newLicenseeOperation()
            .withLicenseesToAdd(List.of(4))
            .withLicenseesToRemove(List.of(1))
            .build());

    var result = LicencePositionStateResolver.resolve(List.of(earlierChronological, latestChronological));

    assertThat(result.currentState(FIRST_POSITION.getId()).licenseeIds()).isEqualTo(Set.of(1, 2, 3));
    assertThat(result.currentState(SECOND_POSITION.getId()).licenseeIds()).isEqualTo(Set.of(2, 3, 4));
  }

  @Test
  void resolveStates_carriesLicenseesForwardWhenPositionHasNoChange() {

    var oldestChronological = ChronologicalPositionTestUtil.live(
        FIRST_POSITION,
        LicenceOperation.newLicenseeOperation().withLicenseesToAdd(List.of(1, 2)).build()
    );
    var middleChronological = ChronologicalPositionTestUtil.live(
        SECOND_POSITION,
        LicenceOperation.newLicenseeOperation().withLicenseesToAdd(List.of(3, 4)).build()
    );
    var currentChronological = ChronologicalPositionTestUtil.live(THIRD_POSITION);
    var laterChronological = ChronologicalPositionTestUtil.live(
        FOURTH_POSITION,
        LicenceOperation.newLicenseeOperation().withLicenseesToRemove(List.of(2, 3)).build()
    );

    var result = LicencePositionStateResolver.resolve(
        List.of(oldestChronological, middleChronological, currentChronological, laterChronological)
    );

    // THIRD_POSITION has no change of its own, so it carries the licensees forward from the SECOND_POSITION
    assertThat(result.currentState(THIRD_POSITION.getId()).licenseeIds()).isEqualTo(Set.of(1, 2, 3, 4));
  }

  @Test
  void resolveStates_whenRemoveChange_skipsItAndCarriesPreviousLicenseesForward() {
    var current = LicencePositionTestUtil.newBuilder().withPositionOrder(2).build();

    var earlierChronological = ChronologicalPositionTestUtil.live(
        FIRST_POSITION, LicenceOperation.newLicenseeOperation().withLicenseesToAdd(List.of(1, 2)).build());

    var removeChange = new PositionChange(
        UUID.randomUUID().toString(),
        1,
        LicencePositionChangeType.REMOVE_CHANGE,
        List.of(LicenceOperation.newLicenseeOperation().withLicenseesToAdd(List.of(3, 4)).build())
    );
    var currentChronological = ChronologicalPosition.fromLicencePosition(
        current,
        current.getLicenceTransaction().getRegulatorReference(),
        current.getPositionDate(),
        current.getPositionDateOrder(),
        List.of(removeChange));

    var laterChronological = ChronologicalPositionTestUtil.live(THIRD_POSITION);

    var result = LicencePositionStateResolver.resolve(
        List.of(earlierChronological, currentChronological, laterChronological)
    );

    assertThat(result.currentState(current.getId()).licenseeIds()).isEqualTo(Set.of(1, 2));
    assertThat(result.currentState(THIRD_POSITION.getId()).licenseeIds()).isEqualTo(Set.of(1, 2));
  }

  @Test
  void previousLicenseeState_returnsStateCarriedInBeforeTheGivenPosition() {
    var earlierChronological = ChronologicalPositionTestUtil.live(
        FIRST_POSITION,
        LicenceOperation.newLicenseeOperation().withLicenseesToAdd(List.of(1, 2, 3)).build()
    );
    var currentChronological = ChronologicalPositionTestUtil.live(
        SECOND_POSITION,
        LicenceOperation.newLicenseeOperation().withLicenseesToAdd(List.of(4, 5)).build()
    );

    var chronologicalPositions = List.of(earlierChronological, currentChronological);
    var result = LicencePositionStateResolver.resolve(chronologicalPositions);

    var previousState = result.previousState(SECOND_POSITION.getId());

    assertThat(previousState.licenseeIds()).isEqualTo(Set.of(1, 2, 3));
  }

  @Test
  void resolveStates_snapshotsAdministratorPerPosition() {
    var positionOne = LicencePositionTestUtil.newBuilder().withPositionOrder(1).build();
    var positionTwo = LicencePositionTestUtil.newBuilder().withPositionOrder(2).build();

    var chronologicalOne = ChronologicalPositionTestUtil.live(
        positionOne, LicenceOperation.newAdministratorChange().withOperator(1).build());
    var chronologicalTwo = ChronologicalPositionTestUtil.live(
        positionTwo, LicenceOperation.newAdministratorChange().withOperator(2).build());

    var result = LicencePositionStateResolver.resolve(List.of(chronologicalOne, chronologicalTwo));

    assertThat(result.currentState(positionOne.getId()).administratorId()).isEqualTo(1);
    assertThat(result.currentState(positionTwo.getId()).administratorId()).isEqualTo(2);
  }

  @Test
  void resolveStates_carriesAdministratorForwardWhenPositionHasNoChange() {
    var oldest = LicencePositionTestUtil.newBuilder().withPositionOrder(1).build();
    var middle = LicencePositionTestUtil.newBuilder().withPositionOrder(2).build();
    var current = LicencePositionTestUtil.newBuilder().withPositionOrder(3).build();
    var later = LicencePositionTestUtil.newBuilder().withPositionOrder(4).build();

    var oldestChronological = ChronologicalPositionTestUtil.live(
        oldest,
        LicenceOperation.newAdministratorChange().withOperator(1).build()
    );
    var middleChronological = ChronologicalPositionTestUtil.live(
        middle,
        LicenceOperation.newAdministratorChange().withOperator(2).build()
    );
    var currentChronological = ChronologicalPositionTestUtil.live(current);
    var laterChronological = ChronologicalPositionTestUtil.live(
        later,
        LicenceOperation.newAdministratorChange().withOperator(3).build()
    );

    var result = LicencePositionStateResolver.resolve(
        List.of(oldestChronological, middleChronological, currentChronological, laterChronological)
    );

    // current has no change of its own, so it carries the administrator forward from the middle position
    assertThat(result.currentState(current.getId()).administratorId()).isEqualTo(2);
  }

  @Test
  void resolveStates_whenRemoveChange_skipsItAndCarriesPreviousAdministratorForward() {
    var earlier = LicencePositionTestUtil.newBuilder().withPositionOrder(1).build();
    var current = LicencePositionTestUtil.newBuilder().withPositionOrder(2).build();
    var later = LicencePositionTestUtil.newBuilder().withPositionOrder(3).build();

    var earlierChronological = ChronologicalPositionTestUtil.live(
        earlier, LicenceOperation.newAdministratorChange().withOperator(1).build());

    var removeChange = new PositionChange(
        UUID.randomUUID().toString(),
        1,
        LicencePositionChangeType.REMOVE_CHANGE,
        List.of(LicenceOperation.newAdministratorChange().withOperator(2).build())
    );
    var currentChronological = ChronologicalPosition.fromLicencePosition(
        current,
        current.getLicenceTransaction().getRegulatorReference(),
        current.getPositionDate(),
        current.getPositionDateOrder(),
        List.of(removeChange));

    var laterChronological = ChronologicalPositionTestUtil.live(later);

    var result = LicencePositionStateResolver.resolve(
        List.of(earlierChronological, currentChronological, laterChronological)
    );

    assertThat(result.currentState(current.getId()).administratorId()).isEqualTo(1);
    assertThat(result.currentState(later.getId()).administratorId()).isEqualTo(1);
  }

  @Test
  void resolveStates_whenPositionExcludedFromState_getsEntryButDoesNotContributeToFold() {
    var earlier = LicencePositionTestUtil.newBuilder().withPositionOrder(1).build();
    var excluded = LicencePositionTestUtil.newBuilder().withPositionOrder(2).build();
    var later = LicencePositionTestUtil.newBuilder().withPositionOrder(3).build();

    var earlierChronological = ChronologicalPositionTestUtil.live(
        earlier, LicenceOperation.newAdministratorChange().withOperator(1).build());
    var excludedChronological = ChronologicalPositionTestUtil.live(
        excluded, LicenceOperation.newAdministratorChange().withOperator(2).build());
    var laterChronological = ChronologicalPositionTestUtil.live(later);

    var result = LicencePositionStateResolver.resolve(
        List.of(earlierChronological, excludedChronological, laterChronological),
        Set.of(excluded.getId())
    );

    assertThat(result.currentState(excluded.getId()).administratorId()).isEqualTo(1);
    assertThat(result.previousState(excluded.getId()).administratorId()).isEqualTo(1);
    assertThat(result.currentState(later.getId()).administratorId()).isEqualTo(1);
  }

  @Test
  void resolveStates_whenNoAdministratorChange_isNull() {
    var current = LicencePositionTestUtil.newBuilder().build();
    var currentChronological = ChronologicalPositionTestUtil.live(current);

    var result = LicencePositionStateResolver.resolve(List.of(currentChronological));

    assertThat(result.currentState(current.getId()).administratorId()).isNull();
  }

  @Test
  void previousAdministratorState_returnsStateCarriedInBeforeTheGivenPosition() {
    var earlier = LicencePositionTestUtil.newBuilder().withPositionOrder(1).build();
    var current = LicencePositionTestUtil.newBuilder().withPositionOrder(2).build();

    var earlierChronological = ChronologicalPositionTestUtil.live(
        earlier,
        LicenceOperation.newAdministratorChange().withOperator(1).build()
    );
    var currentChronological = ChronologicalPositionTestUtil.live(
        current,
        LicenceOperation.newAdministratorChange().withOperator(2).build()
    );

    var chronologicalPositions = List.of(earlierChronological, currentChronological);
    var result = LicencePositionStateResolver.resolve(chronologicalPositions);

    var previousState = result.previousState(current.getId());

    assertThat(previousState.administratorId()).isEqualTo(1);
  }

  @Test
  void resolveStates_setEquityChange_replacesHoldersDroppingThoseNotInTheSet() {
    var first = LicencePositionTestUtil.newBuilder().withPositionOrder(1).build();
    var second = LicencePositionTestUtil.newBuilder().withPositionOrder(2).build();

    var firstChronological = ChronologicalPositionTestUtil.live(
        first,
        LicenceOperation.newSetEquityOperation().withTransferTo(1).withEquity(new BigDecimal("50")).build(),
        LicenceOperation.newSetEquityOperation().withTransferTo(2).withEquity(new BigDecimal("50")).build()
    );
    var secondChronological = ChronologicalPositionTestUtil.live(
        second,
        LicenceOperation.newSetEquityOperation().withTransferTo(1).withEquity(new BigDecimal("30")).build(),
        LicenceOperation.newSetEquityOperation().withTransferTo(3).withEquity(new BigDecimal("70")).build()
    );

    var result = LicencePositionStateResolver.resolve(
        List.of(firstChronological, secondChronological));

    assertThat(result.currentState(first.getId()).equityByOrganisationId())
        .isEqualTo(Map.of(1, new BigDecimal("50"), 2, new BigDecimal("50")));
    assertThat(result.currentState(second.getId()).equityByOrganisationId())
        .isEqualTo(Map.of(1, new BigDecimal("30"), 2, new BigDecimal("50"), 3, new BigDecimal("70")));
  }

  @Test
  void resolveStates_carriesEquityForwardToLaterPositionWithoutChange() {
    var withChange = LicencePositionTestUtil.newBuilder().build();
    var withoutChange = LicencePositionTestUtil.newBuilder().build();

    var withChangeChronological = ChronologicalPositionTestUtil.live(
        withChange,
        LicenceOperation.newSetEquityOperation().withTransferTo(1).withEquity(new BigDecimal("100")).build()
    );
    var withoutChangeChronological = ChronologicalPositionTestUtil.live(withoutChange);

    var result = LicencePositionStateResolver.resolve(
        List.of(withChangeChronological, withoutChangeChronological));

    assertThat(result.currentState(withoutChange.getId()).equityByOrganisationId())
        .isEqualTo(Map.of(1, new BigDecimal("100")));
  }

  @Test
  void resolveStates_transfer_movesEquityToExistingRecipient() {
    var setPosition = LicencePositionTestUtil.newBuilder().build();
    var transferPosition = LicencePositionTestUtil.newBuilder().build();

    var setChronological = ChronologicalPositionTestUtil.live(
        setPosition,
        LicenceOperation.newSetEquityOperation().withTransferTo(1).withEquity(new BigDecimal("60")).build(),
        LicenceOperation.newSetEquityOperation().withTransferTo(2).withEquity(new BigDecimal("40")).build()
    );
    var transferChronological = ChronologicalPositionTestUtil.live(
        transferPosition,
        LicenceOperation.newTransferEquityOperation()
            .withTransferFrom(1)
            .withTransferTo(2)
            .withEquity(new BigDecimal("10"))
            .build()
    );

    var result = LicencePositionStateResolver.resolve(
        List.of(setChronological, transferChronological));

    assertThat(result.currentState(transferPosition.getId()).equityByOrganisationId())
        .isEqualTo(Map.of(1, new BigDecimal("50"), 2, new BigDecimal("50")));
  }

  @Test
  void resolveStates_transfer_addsNewRecipientNotAlreadyHoldingEquity() {
    var setPosition = LicencePositionTestUtil.newBuilder().build();
    var transferPosition = LicencePositionTestUtil.newBuilder().build();

    var setChronological = ChronologicalPositionTestUtil.live(
        setPosition,
        LicenceOperation.newSetEquityOperation().withTransferTo(1).withEquity(new BigDecimal("100")).build()
    );
    var transferChronological = ChronologicalPositionTestUtil.live(
        transferPosition,
        LicenceOperation.newTransferEquityOperation()
            .withTransferFrom(1)
            .withTransferTo(3)
            .withEquity(new BigDecimal("30"))
            .build()
    );

    var result = LicencePositionStateResolver.resolve(
        List.of(setChronological, transferChronological));

    assertThat(result.currentState(transferPosition.getId()).equityByOrganisationId())
        .isEqualTo(Map.of(1, new BigDecimal("70"), 3, new BigDecimal("30")));
  }

  @Test
  void resolveStates_transfer_removesTransferOrLeftWithNoEquity() {
    var setPosition = LicencePositionTestUtil.newBuilder().build();
    var transferPosition = LicencePositionTestUtil.newBuilder().build();

    var setChronological = ChronologicalPositionTestUtil.live(
        setPosition,
        LicenceOperation.newSetEquityOperation().withTransferTo(1).withEquity(new BigDecimal("30")).build(),
        LicenceOperation.newSetEquityOperation().withTransferTo(2).withEquity(new BigDecimal("70")).build()
    );
    var transferChronological = ChronologicalPositionTestUtil.live(
        transferPosition,
        LicenceOperation.newTransferEquityOperation()
            .withTransferFrom(1)
            .withTransferTo(2)
            .withEquity(new BigDecimal("30"))
            .build()
    );

    var result = LicencePositionStateResolver.resolve(
        List.of(setChronological, transferChronological));

    assertThat(result.currentState(transferPosition.getId()).equityByOrganisationId())
        .isEqualTo(Map.of(2, new BigDecimal("100")));
  }

  @Test
  void resolveStates_transfer_keepsTransferorWithZeroEquityWhenRetainingBeneficialInterest() {
    var setPosition = LicencePositionTestUtil.newBuilder().build();
    var transferPosition = LicencePositionTestUtil.newBuilder().build();

    var setChronological = ChronologicalPositionTestUtil.live(
        setPosition,
        LicenceOperation.newSetEquityOperation().withTransferTo(1).withEquity(new BigDecimal("30")).build(),
        LicenceOperation.newSetEquityOperation().withTransferTo(2).withEquity(new BigDecimal("70")).build()
    );
    var transferChronological = ChronologicalPositionTestUtil.live(
        transferPosition,
        LicenceOperation.newTransferEquityOperation()
            .withTransferFrom(1)
            .withTransferTo(2)
            .withEquity(new BigDecimal("30"))
            .withRetainBeneficialInterest(true)
            .build()
    );

    var result = LicencePositionStateResolver.resolve(
        List.of(setChronological, transferChronological));

    assertThat(result.currentState(transferPosition.getId()).equityByOrganisationId())
        .isEqualTo(Map.of(1, new BigDecimal("0"), 2, new BigDecimal("100")));
  }

  @Test
  void resolveStates_whenRemoveChange_leavesEquityUntouchedAndCarriesItForward() {
    var setPosition = LicencePositionTestUtil.newBuilder().build();
    var removePosition = LicencePositionTestUtil.newBuilder().build();

    var setChronological = ChronologicalPositionTestUtil.live(
        setPosition,
        LicenceOperation.newSetEquityOperation().withTransferTo(1).withEquity(new BigDecimal("50")).build(),
        LicenceOperation.newSetEquityOperation().withTransferTo(2).withEquity(new BigDecimal("50")).build()
    );

    var removeChange = new PositionChange(
        UUID.randomUUID().toString(),
        1,
        LicencePositionChangeType.REMOVE_CHANGE,
        List.of(LicenceOperation.newSetEquityOperation().withTransferTo(3).withEquity(new BigDecimal("100")).build())
    );
    var removeChronological = ChronologicalPosition.fromLicencePosition(
        removePosition,
        removePosition.getLicenceTransaction().getRegulatorReference(),
        removePosition.getPositionDate(),
        removePosition.getPositionDateOrder(),
        List.of(removeChange));

    var result = LicencePositionStateResolver.resolve(
        List.of(setChronological, removeChronological));

    assertThat(result.currentState(removePosition.getId()).equityByOrganisationId())
        .isEqualTo(Map.of(1, new BigDecimal("50"), 2, new BigDecimal("50")));
  }

  @Test
  void previousState_whenFirstPosition_isEmpty() {
    var current = LicencePositionTestUtil.newBuilder().build();
    var currentChronological = ChronologicalPositionTestUtil.live(
        current, LicenceOperation.newAdministratorChange().withOperator(2).build());

    var chronologicalPositions = List.of(currentChronological);
    var result = LicencePositionStateResolver.resolve(chronologicalPositions);

    var previousState = result.previousState(current.getId());

    assertThat(previousState.administratorId()).isNull();
  }

  @ParameterizedTest
  @MethodSource("spatialOperations")
  void resolveStates_whenAPositionCarriesASpatialOperation_thenTheOrganisationStateIsUnaffected(
      LicenceOperation spatialOperation
  ) {
    var earlier = LicencePositionTestUtil.newBuilder().withPositionOrder(1).build();
    var current = LicencePositionTestUtil.newBuilder().withPositionOrder(2).build();

    var earlierChronological = ChronologicalPositionTestUtil.live(
        earlier,
        LicenceOperation.newAdministratorChange().withOperator(1).build(),
        LicenceOperation.newSetEquityOperation().withTransferTo(1).withEquity(new BigDecimal("60")).build(),
        LicenceOperation.newSetEquityOperation().withTransferTo(2).withEquity(new BigDecimal("40")).build()
    );
    var currentChronological = ChronologicalPositionTestUtil.live(current, spatialOperation);

    var result = LicencePositionStateResolver.resolve(List.of(earlierChronological, currentChronological));

    assertThat(result.currentState(current.getId()))
        .usingRecursiveComparison()
        .ignoringFields("blockFeatureIdToSubareas")
        .withComparatorForType(BigDecimal::compareTo, BigDecimal.class)
        .isEqualTo(
            new LicencePositionState(1, null, null, Set.of(), Map.of(1, new BigDecimal("60"), 2, new BigDecimal("40")), Map.of(), Map.of(), Map.of())
        );
  }

  @Test
  void resolveStates_whenBlocksAreCreatedAndEndedAcrossPositions_thenTheStateHoldsTheRemainingBlocks() {
    var keptBlockId = UUID.randomUUID();
    var endedBlockId = UUID.randomUUID();
    var earlier = LicencePositionTestUtil.newBuilder().withPositionOrder(1).build();
    var current = LicencePositionTestUtil.newBuilder().withPositionOrder(2).build();

    var earlierChronological = ChronologicalPositionTestUtil.live(
        earlier,
        LicenceOperation.newBlockCreateOperation().withFeatureIds(Set.of(keptBlockId, endedBlockId)).build()
    );
    var currentChronological = ChronologicalPositionTestUtil.live(
        current,
        LicenceOperation.newBlockEndOperation().withEndedFeatureIds(Set.of(endedBlockId)).build()
    );

    var result = LicencePositionStateResolver.resolve(List.of(earlierChronological, currentChronological));

    assertThat(result.previousState(current.getId()).blockFeatureIds())
        .containsExactlyInAnyOrder(keptBlockId, endedBlockId);
    assertThat(result.currentState(current.getId()).blockFeatureIds()).containsExactly(keptBlockId);
  }

  @Test
  void resolveStates_whenSubareaEquitySetAcrossPositions_thenHoldersMergeAndCarryForward() {
    var blockId = UUID.randomUUID();
    var subarea = new SubareaDetails(UUID.randomUUID(), "Subarea A", "A");

    var firstChronological = ChronologicalPositionTestUtil.live(
        FIRST_POSITION,
        subareaSetEquity(blockId, subarea, 1, "60"),
        subareaSetEquity(blockId, subarea, 2, "40")
    );
    var secondChronological = ChronologicalPositionTestUtil.live(
        SECOND_POSITION,
        subareaSetEquity(blockId, subarea, 1, "50"),
        subareaSetEquity(blockId, subarea, 3, "10")
    );
    var thirdChronological = ChronologicalPositionTestUtil.live(
        THIRD_POSITION,
        LicenceOperation.newAdministratorChange().withOperator(1).build()
    );

    var result = LicencePositionStateResolver.resolve(
        List.of(firstChronological, secondChronological, thirdChronological));

    var firstSubareaEquity = Map.of(blockId, Map.of(subarea, Map.of(1, new BigDecimal("60"), 2, new BigDecimal("40"))));
    var mergedSubareaEquity = Map.of(blockId, Map.of(subarea, Map.of(
        1, new BigDecimal("50"),
        2, new BigDecimal("40"),
        3, new BigDecimal("10")
    )));
    assertThat(result.currentState(FIRST_POSITION.getId()).blockFeatureIdToSubareaEquity())
        .isEqualTo(firstSubareaEquity);
    assertThat(result.currentState(SECOND_POSITION.getId()).blockFeatureIdToSubareaEquity())
        .isEqualTo(mergedSubareaEquity);
    assertThat(result.currentState(THIRD_POSITION.getId()).blockFeatureIdToSubareaEquity())
        .isEqualTo(mergedSubareaEquity);
  }

  @Test
  void resolveStates_whenSubareaEndedAtALaterPosition_thenItsHoldersAreDropped() {
    var blockId = UUID.randomUUID();
    var subarea = new SubareaDetails(UUID.randomUUID(), "Subarea A", "A");

    var firstChronological = ChronologicalPositionTestUtil.live(
        FIRST_POSITION,
        LicenceOperation.newBlockCreateOperation()
            .withFeatureIds(Set.of(blockId))
            .withCreatedSubareas(Map.of(blockId, List.of(subarea)))
            .build(),
        subareaSetEquity(blockId, subarea, 1, "100")
    );
    var secondChronological = ChronologicalPositionTestUtil.live(
        SECOND_POSITION,
        LicenceOperation.newSubareaEndOperation()
            .withBlockFeatureId(blockId)
            .withEndedSubarea(subarea)
            .build()
    );

    var result = LicencePositionStateResolver.resolve(List.of(firstChronological, secondChronological));

    assertThat(result.currentState(FIRST_POSITION.getId()).blockFeatureIdToSubareaEquity())
        .isEqualTo(Map.of(blockId, Map.of(subarea, Map.of(1, new BigDecimal("100")))));
    assertThat(result.currentState(SECOND_POSITION.getId()).blockFeatureIdToSubareaEquity()).isEmpty();
  }

  @Test
  void resolveStates_whenBlockPartiallySurrendered_thenSubareasLeftAndRelinquishedCarryTheirBeneficialInterests() {
    var blockId = UUID.randomUUID();
    var retainedFeatureId = UUID.randomUUID();
    var keptSubarea = new SubareaDetails(UUID.randomUUID(), "Subarea A", "A");
    var croppedSubarea = new SubareaDetails(UUID.randomUUID(), "Subarea B", "B");
    var croppedPart = new SubareaDetails(UUID.randomUUID(), "Subarea B", "B");
    var relinquishedSubarea = new SubareaDetails(UUID.randomUUID(), "Subarea C", "C");

    var firstChronological = ChronologicalPositionTestUtil.live(
        FIRST_POSITION,
        blockCreate(blockId, keptSubarea, croppedSubarea, relinquishedSubarea),
        subareaSetEquity(blockId, keptSubarea, 1, "100"),
        subareaSetEquity(blockId, croppedSubarea, 2, "60"),
        subareaSetEquity(blockId, croppedSubarea, 3, "40"),
        subareaSetEquity(blockId, relinquishedSubarea, 4, "100")
    );
    var secondChronological = ChronologicalPositionTestUtil.live(
        SECOND_POSITION,
        partialSurrender(blockId, retainedFeatureId, List.of(
            SubareaSurrenderOutcome.kept(keptSubarea),
            SubareaSurrenderOutcome.cropped(croppedSubarea, croppedPart),
            SubareaSurrenderOutcome.relinquished(relinquishedSubarea)
        ))
    );
    var thirdChronological = ChronologicalPositionTestUtil.live(
        THIRD_POSITION,
        LicenceOperation.newAdministratorChange().withOperator(1).build()
    );

    var result = LicencePositionStateResolver.resolve(
        List.of(firstChronological, secondChronological, thirdChronological));

    var expectedAfterSurrender = LicencePositionState.EMPTY
        .withBlock(retainedFeatureId, List.of(keptSubarea, croppedPart))
        .withSubareaEquity(retainedFeatureId, keptSubarea, 1, new BigDecimal("100"))
        .withSubareaEquity(retainedFeatureId, croppedPart, 2, new BigDecimal("60"))
        .withSubareaEquity(retainedFeatureId, croppedPart, 3, new BigDecimal("40"))
        .withRelinquishedSubareas(retainedFeatureId, List.of(relinquishedSubarea))
        .withSubareaEquity(retainedFeatureId, relinquishedSubarea, 4, new BigDecimal("100"));

    assertThat(result.currentState(SECOND_POSITION.getId()))
        .usingRecursiveComparison()
        .isEqualTo(expectedAfterSurrender);

    assertThat(result.currentState(THIRD_POSITION.getId()))
        .usingRecursiveComparison()
        .isEqualTo(expectedAfterSurrender.withAdministratorId(1));
  }

  @Test
  void resolveStates_whenBeneficialInterestsChangedBeforeASurrender_thenTheSurrenderCarriesTheChangedInterests() {
    var blockId = UUID.randomUUID();
    var retainedFeatureId = UUID.randomUUID();
    var subarea = new SubareaDetails(UUID.randomUUID(), "Subarea A", "A");

    var firstChronological = ChronologicalPositionTestUtil.live(
        FIRST_POSITION,
        blockCreate(blockId, subarea),
        subareaSetEquity(blockId, subarea, 1, "60"),
        subareaSetEquity(blockId, subarea, 2, "40")
    );
    var secondChronological = ChronologicalPositionTestUtil.live(
        SECOND_POSITION,
        subareaSetEquity(blockId, subarea, 1, "50"),
        subareaSetEquity(blockId, subarea, 3, "10")
    );
    var thirdChronological = ChronologicalPositionTestUtil.live(
        THIRD_POSITION,
        partialSurrender(blockId, retainedFeatureId, List.of(SubareaSurrenderOutcome.kept(subarea)))
    );

    var result = LicencePositionStateResolver.resolve(List.of(firstChronological, secondChronological, thirdChronological));

    assertThat(result.currentState(THIRD_POSITION.getId()).blockFeatureIdToSubareaEquity())
        .isEqualTo(Map.of(retainedFeatureId, Map.of(subarea, Map.of(
            1, new BigDecimal("50"),
            2, new BigDecimal("40"),
            3, new BigDecimal("10")
        ))));
  }

  @Test
  void resolveStates_whenPartialSurrenderRemoved_thenBeneficialInterestsStayOnTheOriginalBlock() {
    var blockId = UUID.randomUUID();
    var retainedFeatureId = UUID.randomUUID();
    var subarea = new SubareaDetails(UUID.randomUUID(), "Subarea A", "A");

    var firstChronological = ChronologicalPositionTestUtil.live(
        FIRST_POSITION,
        blockCreate(blockId, subarea),
        subareaSetEquity(blockId, subarea, 1, "100")
    );
    var removedSurrender = new PositionChange(
        UUID.randomUUID().toString(),
        1,
        LicencePositionChangeType.REMOVE_CHANGE,
        List.of(partialSurrender(blockId, retainedFeatureId, List.of(SubareaSurrenderOutcome.kept(subarea))))
    );
    var secondChronological = ChronologicalPosition.fromLicencePosition(
        SECOND_POSITION,
        SECOND_POSITION.getLicenceTransaction().getRegulatorReference(),
        SECOND_POSITION.getPositionDate(),
        SECOND_POSITION.getPositionDateOrder(),
        List.of(removedSurrender)
    );
    var thirdChronological = ChronologicalPositionTestUtil.live(THIRD_POSITION);

    var result = LicencePositionStateResolver.resolve(List.of(firstChronological, secondChronological, thirdChronological));

    var expected = LicencePositionState.EMPTY
        .withBlock(blockId, List.of(subarea))
        .withSubareaEquity(blockId, subarea, 1, new BigDecimal("100"));

    assertThat(result.currentState(THIRD_POSITION.getId())).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void resolveStates_whenSubareaEquitySetOnASubareaLeftByASurrender_thenAppliedOnTopOfTheCarriedInterests() {
    var blockId = UUID.randomUUID();
    var retainedFeatureId = UUID.randomUUID();
    var subarea = new SubareaDetails(UUID.randomUUID(), "Subarea A", "A");

    var firstChronological = ChronologicalPositionTestUtil.live(
        FIRST_POSITION,
        blockCreate(blockId, subarea),
        subareaSetEquity(blockId, subarea, 1, "60"),
        subareaSetEquity(blockId, subarea, 2, "40")
    );
    var secondChronological = ChronologicalPositionTestUtil.live(
        SECOND_POSITION,
        partialSurrender(blockId, retainedFeatureId, List.of(SubareaSurrenderOutcome.kept(subarea)))
    );
    var thirdChronological = ChronologicalPositionTestUtil.live(
        THIRD_POSITION,
        subareaSetEquity(retainedFeatureId, subarea, 1, "30"),
        subareaSetEquity(retainedFeatureId, subarea, 3, "30")
    );

    var result = LicencePositionStateResolver.resolve(
        List.of(firstChronological, secondChronological, thirdChronological));

    assertThat(result.currentState(THIRD_POSITION.getId()).blockFeatureIdToSubareaEquity())
        .isEqualTo(Map.of(retainedFeatureId, Map.of(subarea, Map.of(
            1, new BigDecimal("30"),
            2, new BigDecimal("40"),
            3, new BigDecimal("30")
        ))));
  }

  private static LicenceOperation blockCreate(UUID blockId, SubareaDetails... subareas) {
    return LicenceOperation.newBlockCreateOperation()
        .withFeatureIds(Set.of(blockId))
        .withCreatedSubareas(Map.of(blockId, List.of(subareas)))
        .build();
  }

  private static LicenceOperation partialSurrender(
      UUID blockId,
      UUID retainedFeatureId,
      List<SubareaSurrenderOutcome> outcomes
  ) {
    var surrenderDetails = new SurrenderDetails(
        BlockSurrenderType.PARTIAL_SURRENDER,
        null,
        List.of(),
        List.of(retainedFeatureId),
        Map.of(retainedFeatureId, outcomes),
        null
    );
    return new PartialSurrenderOperation(null, List.of(blockId), Map.of(blockId, surrenderDetails));
  }

  private static LicenceOperation subareaSetEquity(UUID blockId, SubareaDetails subarea, int organisationId, String equity) {
    return LicenceOperation.newSubareaSetEquityOperation()
        .withBlockFeatureId(blockId)
        .withSubarea(subarea)
        .withTransferTo(organisationId)
        .withEquity(new BigDecimal(equity))
        .build();
  }

  private static Stream<LicenceOperation> spatialOperations() {
    return Stream.of(
        LicenceOperation.newBlockCreateOperation().withFeatureIds(Set.of(UUID.randomUUID())).build(),
        LicenceOperation.newBlockRedefinitionOperation()
            .withReplacedFeatureIds(Set.of(UUID.randomUUID()))
            .build(),
        LicenceOperation.newBlockEndOperation().withEndedFeatureIds(Set.of(UUID.randomUUID())).build(),
        LicenceOperation.newSubAreaOperation().withBlockFeatureId(UUID.randomUUID()).build(),
        LicenceOperation.newSubareaCreateOperation().withBlockFeatureId(UUID.randomUUID()).build(),
        LicenceOperation.newSubareaEndOperation()
            .withBlockFeatureId(UUID.randomUUID())
            .withEndedSubarea(new SubareaDetails(UUID.randomUUID(), "Subarea A", "A"))
            .build()
    );
  }
}
