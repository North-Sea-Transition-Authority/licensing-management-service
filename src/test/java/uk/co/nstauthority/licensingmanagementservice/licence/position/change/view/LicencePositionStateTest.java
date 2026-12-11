package uk.co.nstauthority.licensingmanagementservice.licence.position.change.view;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.AdministratorOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.ExplorationOperatorOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenceOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenseeOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.StorageOperatorOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaDetails;

class LicencePositionStateTest {

  private static final UUID FIRST_BLOCK_ID = UUID.randomUUID();
  private static final UUID SECOND_BLOCK_ID = UUID.randomUUID();
  private static final UUID THIRD_BLOCK_ID = UUID.randomUUID();
  private static final UUID NOT_HELD_BLOCK_ID = UUID.randomUUID();
  private static final SubareaDetails FIRST_SUBAREA = new SubareaDetails(UUID.randomUUID(), "Subarea A", "A");
  private static final SubareaDetails SECOND_SUBAREA = new SubareaDetails(UUID.randomUUID(), "Subarea B", "B");
  private static final SubareaDetails THIRD_SUBAREA = new SubareaDetails(UUID.randomUUID(), "Subarea C", "C");

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("getOrganisationIdFor")
  void getOrganisationIdFor(
      Class<? extends LicenceOperation> operationType,
      Integer id
  ) {
    var state = LicencePositionState.EMPTY.withAdministratorId(1).withStorageOperatorId(2).withExplorationOperatorId(3);

    assertThat(state.getOrganisationIdFor(operationType)).isEqualTo(id);
  }

  private static Stream<Arguments> getOrganisationIdFor() {
    return Stream.of(
        Arguments.argumentSet("Licence Administrator", AdministratorOperation.class, 1),
        Arguments.argumentSet("Storage Operator", StorageOperatorOperation.class, 2),
        Arguments.argumentSet("Exploration Operator", ExplorationOperatorOperation.class, 3)
    );
  }

  @Test
  void getOrganisationIdFor_throwsIfUnsupportedType() {
    var state = LicencePositionState.EMPTY;
    assertThatThrownBy(() -> state.getOrganisationIdFor(LicenseeOperation.class))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Unsupported operation type for retrieving organisation id: " + LicenseeOperation.class);
  }

  @Test
  void subareasOf_whenBlockNotHeld_thenEmpty() {
    var state = LicencePositionState.EMPTY.withBlock(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA));

    assertThat(state.subareasOf(NOT_HELD_BLOCK_ID)).isEmpty();
  }

  @Test
  void subareaEquityOf_whenSubareaHasEquity_thenItsEquity() {
    var equity = Map.of(1, new BigDecimal("100"));
    var state = LicencePositionState.EMPTY
        .withBlock(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA))
        .withSubareaEquity(FIRST_BLOCK_ID, FIRST_SUBAREA, 1, new BigDecimal("100"));

    assertThat(state.subareaEquityOf(FIRST_BLOCK_ID, FIRST_SUBAREA)).isEqualTo(equity);
  }

  @Test
  void subareaEquityOf_whenNoEquityOnBlock_thenEmpty() {
    var state = LicencePositionState.EMPTY.withBlock(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA));

    assertThat(state.subareaEquityOf(FIRST_BLOCK_ID, FIRST_SUBAREA)).isEmpty();
  }

  @Test
  void withBlock_whenBlockNotHeld_thenHeldWithItsSubareas() {
    var state = LicencePositionState.EMPTY.withBlock(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA, SECOND_SUBAREA));

    assertThat(state.blockFeatureIds()).containsExactly(FIRST_BLOCK_ID);
    assertThat(state.subareasOf(FIRST_BLOCK_ID)).containsExactly(FIRST_SUBAREA, SECOND_SUBAREA);
  }

  @Test
  void withBlock_whenBlockAlreadyHeld_thenSubareasAddedInOrderWithoutDuplicates() {
    var state = LicencePositionState.EMPTY.withBlock(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA, SECOND_SUBAREA));

    var result = state.withBlock(FIRST_BLOCK_ID, List.of(SECOND_SUBAREA, THIRD_SUBAREA));

    assertThat(result.blockFeatureIds()).containsExactly(FIRST_BLOCK_ID);
    assertThat(result.subareasOf(FIRST_BLOCK_ID)).containsExactly(FIRST_SUBAREA, SECOND_SUBAREA, THIRD_SUBAREA);
  }

  @Test
  void withBlock_thenOriginalStateUnchanged() {
    var state = LicencePositionState.EMPTY.withBlock(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA));

    state.withBlock(FIRST_BLOCK_ID, List.of(SECOND_SUBAREA));
    state.withBlock(SECOND_BLOCK_ID, List.of());

    assertThat(state.blockFeatureIds()).containsExactly(FIRST_BLOCK_ID);
    assertThat(state.subareasOf(FIRST_BLOCK_ID)).containsExactly(FIRST_SUBAREA);
  }

  @Test
  void withBlock_thenOrganisationStateKept() {
    var state = LicencePositionState.EMPTY
        .withAdministratorId(1)
        .withLicenseeIds(List.of(1, 2), List.of())
        .withEquityByOrganisationId(Map.of(1, BigDecimal.TEN));

    var result = state.withBlock(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA));

    var expected = new LicencePositionState(
        1,
        null,
        null,
        Set.of(1, 2),
        Map.of(1, BigDecimal.TEN),
        Map.of(FIRST_BLOCK_ID, Set.of(FIRST_SUBAREA)),
        Map.of(),
        Map.of()
    );
    assertThat(result).isEqualTo(expected);
  }

  @Test
  void withoutBlocks_whenSomeBlocksNotHeld_thenOnlyHeldBlocksRemoved() {
    var state = LicencePositionState.EMPTY
        .withBlock(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA))
        .withBlock(SECOND_BLOCK_ID, List.of(SECOND_SUBAREA));

    var result = state.withoutBlocks(List.of(FIRST_BLOCK_ID, NOT_HELD_BLOCK_ID));

    var expected = LicencePositionState.EMPTY.withBlock(SECOND_BLOCK_ID, List.of(SECOND_SUBAREA));
    assertThat(result).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void withSubareas_whenBlockHeld_thenSubareasAdded() {
    var state = LicencePositionState.EMPTY.withBlock(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA));

    var result = state.withSubareas(FIRST_BLOCK_ID, List.of(SECOND_SUBAREA));

    assertThat(result.subareasOf(FIRST_BLOCK_ID)).containsExactly(FIRST_SUBAREA, SECOND_SUBAREA);
  }

  @Test
  void withSubareas_whenBlockNotHeld_thenUnchanged() {
    var state = LicencePositionState.EMPTY.withBlock(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA));

    var result = state.withSubareas(NOT_HELD_BLOCK_ID, List.of(SECOND_SUBAREA));

    assertThat(result).usingRecursiveComparison().isEqualTo(state);
  }

  @Test
  void withoutSubareas_whenBlockHeld_thenSubareasRemoved() {
    var state = LicencePositionState.EMPTY.withBlock(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA, SECOND_SUBAREA));

    var result = state.withoutSubareas(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA));

    assertThat(result.blockFeatureIds()).containsExactly(FIRST_BLOCK_ID);
    assertThat(result.subareasOf(FIRST_BLOCK_ID)).containsExactly(SECOND_SUBAREA);
  }

  @Test
  void withoutSubareas_whenBlockNotHeld_thenUnchanged() {
    var state = LicencePositionState.EMPTY.withBlock(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA));

    var result = state.withoutSubareas(NOT_HELD_BLOCK_ID, List.of(FIRST_SUBAREA));

    assertThat(result).usingRecursiveComparison().isEqualTo(state);
  }

  @Test
  void hasFeatures_whenBlocksAndTheirSubareasHeld_thenTrue() {
    var state = LicencePositionState.EMPTY
        .withBlock(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA))
        .withBlock(SECOND_BLOCK_ID, List.of(SECOND_SUBAREA));

    var result = state.hasFeatures(List.of(FIRST_BLOCK_ID, SECOND_BLOCK_ID), List.of(FIRST_SUBAREA, SECOND_SUBAREA));

    assertThat(result).isTrue();
  }

  @Test
  void hasFeatures_whenBlockNotHeld_thenFalse() {
    var state = LicencePositionState.EMPTY.withBlock(FIRST_BLOCK_ID, List.of());

    var result = state.hasFeatures(List.of(FIRST_BLOCK_ID, NOT_HELD_BLOCK_ID), List.of());

    assertThat(result).isFalse();
  }

  @Test
  void hasFeatures_whenSubareaOnlyHeldOnAnotherBlock_thenFalse() {
    var state = LicencePositionState.EMPTY
        .withBlock(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA))
        .withBlock(SECOND_BLOCK_ID, List.of(SECOND_SUBAREA));

    var result = state.hasFeatures(List.of(FIRST_BLOCK_ID), List.of(SECOND_SUBAREA));

    assertThat(result).isFalse();
  }

  @Test
  void withSubareaEquity_whenSubareaHasNoHolders_thenOrganisationHoldsTheEquity() {
    var result = LicencePositionState.EMPTY.withSubareaEquity(FIRST_BLOCK_ID, FIRST_SUBAREA, 1, new BigDecimal("100"));

    assertThat(result.blockFeatureIdToSubareaEquity())
        .isEqualTo(Map.of(FIRST_BLOCK_ID, Map.of(FIRST_SUBAREA, Map.of(1, new BigDecimal("100")))));
  }

  @ParameterizedTest
  @CsvSource({
      "100.00, 100",
      "12.50, 12.5",
      "0.0, 0"
  })
  void withSubareaEquity_whenEquityHasTrailingZeros_thenStoredWithoutThem(String equity, String expectedEquity) {
    var result = LicencePositionState.EMPTY.withSubareaEquity(FIRST_BLOCK_ID, FIRST_SUBAREA, 1, new BigDecimal(equity));

    assertThat(result.blockFeatureIdToSubareaEquity())
        .isEqualTo(Map.of(FIRST_BLOCK_ID, Map.of(FIRST_SUBAREA, Map.of(1, new BigDecimal(expectedEquity)))));
  }

  @Test
  void withSubareaEquity_whenOrganisationAlreadyHolds_thenEquityReplacedAndOtherHoldersKept() {
    var state = LicencePositionState.EMPTY
        .withSubareaEquity(FIRST_BLOCK_ID, FIRST_SUBAREA, 1, new BigDecimal("60"))
        .withSubareaEquity(FIRST_BLOCK_ID, FIRST_SUBAREA, 2, new BigDecimal("40"));

    var result = state.withSubareaEquity(FIRST_BLOCK_ID, FIRST_SUBAREA, 1, new BigDecimal("50"));

    assertThat(result.blockFeatureIdToSubareaEquity())
        .isEqualTo(Map.of(FIRST_BLOCK_ID, Map.of(
            FIRST_SUBAREA, Map.of(1, new BigDecimal("50"), 2, new BigDecimal("40"))
        )));
  }

  @Test
  void withSubareaEquity_whenOtherSubareasAndBlocksHaveHolders_thenTheirHoldersUnchanged() {
    var state = LicencePositionState.EMPTY
        .withSubareaEquity(FIRST_BLOCK_ID, SECOND_SUBAREA, 2, new BigDecimal("100"))
        .withSubareaEquity(SECOND_BLOCK_ID, THIRD_SUBAREA, 3, new BigDecimal("100"));

    var result = state.withSubareaEquity(FIRST_BLOCK_ID, FIRST_SUBAREA, 1, new BigDecimal("100"));

    assertThat(result.blockFeatureIdToSubareaEquity())
        .isEqualTo(Map.of(
            FIRST_BLOCK_ID, Map.of(
                FIRST_SUBAREA, Map.of(1, new BigDecimal("100")),
                SECOND_SUBAREA, Map.of(2, new BigDecimal("100"))
            ),
            SECOND_BLOCK_ID, Map.of(THIRD_SUBAREA, Map.of(3, new BigDecimal("100")))
        ));
  }

  @Test
  void withSubareaEquity_whenHoldersGiven_thenSubareaHoldsThemAndOtherHoldersUnchanged() {
    var state = LicencePositionState.EMPTY
        .withSubareaEquity(FIRST_BLOCK_ID, SECOND_SUBAREA, 3, new BigDecimal("100"))
        .withSubareaEquity(SECOND_BLOCK_ID, THIRD_SUBAREA, 4, new BigDecimal("100"));

    var result = state.withSubareaEquity(
        FIRST_BLOCK_ID,
        FIRST_SUBAREA,
        Map.of(1, new BigDecimal("60"), 2, new BigDecimal("40"))
    );

    assertThat(result.blockFeatureIdToSubareaEquity())
        .isEqualTo(Map.of(
            FIRST_BLOCK_ID, Map.of(
                FIRST_SUBAREA, Map.of(1, new BigDecimal("60"), 2, new BigDecimal("40")),
                SECOND_SUBAREA, Map.of(3, new BigDecimal("100"))
            ),
            SECOND_BLOCK_ID, Map.of(THIRD_SUBAREA, Map.of(4, new BigDecimal("100")))
        ));
  }

  @Test
  void withSubareaEquity_whenNoHoldersGiven_thenStateUnchanged() {
    var state = LicencePositionState.EMPTY
        .withBlock(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA))
        .withSubareaEquity(FIRST_BLOCK_ID, SECOND_SUBAREA, 1, new BigDecimal("100"));

    var result = state.withSubareaEquity(FIRST_BLOCK_ID, FIRST_SUBAREA, Map.of());

    assertThat(result).isSameAs(state);
  }

  @Test
  void withSubareaEquity_whenHoldersGiven_thenOriginalStateUnchanged() {
    var state = LicencePositionState.EMPTY.withSubareaEquity(FIRST_BLOCK_ID, SECOND_SUBAREA, 3, new BigDecimal("100"));

    state.withSubareaEquity(FIRST_BLOCK_ID, FIRST_SUBAREA, Map.of(1, new BigDecimal("100")));

    assertThat(state.blockFeatureIdToSubareaEquity())
        .isEqualTo(Map.of(FIRST_BLOCK_ID, Map.of(SECOND_SUBAREA, Map.of(3, new BigDecimal("100")))));
  }

  @Test
  void withoutBlocks_whenBlockHasSubareaEquity_thenItsSubareaEquityRemoved() {
    var state = LicencePositionState.EMPTY
        .withBlock(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA))
        .withBlock(SECOND_BLOCK_ID, List.of(SECOND_SUBAREA))
        .withSubareaEquity(FIRST_BLOCK_ID, FIRST_SUBAREA, 1, new BigDecimal("100"))
        .withSubareaEquity(SECOND_BLOCK_ID, SECOND_SUBAREA, 2, new BigDecimal("100"));

    var result = state.withoutBlocks(List.of(FIRST_BLOCK_ID));

    assertThat(result.blockFeatureIdToSubareaEquity())
        .isEqualTo(Map.of(SECOND_BLOCK_ID, Map.of(SECOND_SUBAREA, Map.of(2, new BigDecimal("100")))));
  }

  @Test
  void withoutSubareas_whenSubareasHaveEquity_thenOnlyRemovedSubareaEquityDropped() {
    var state = LicencePositionState.EMPTY
        .withBlock(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA, SECOND_SUBAREA))
        .withSubareaEquity(FIRST_BLOCK_ID, FIRST_SUBAREA, 1, new BigDecimal("100"))
        .withSubareaEquity(FIRST_BLOCK_ID, SECOND_SUBAREA, 2, new BigDecimal("100"));

    var result = state.withoutSubareas(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA));

    assertThat(result.blockFeatureIdToSubareaEquity())
        .isEqualTo(Map.of(FIRST_BLOCK_ID, Map.of(SECOND_SUBAREA, Map.of(2, new BigDecimal("100")))));
  }

  @Test
  void withoutSubareas_whenLastSubareaWithEquityRemoved_thenBlockHasNoSubareaEquity() {
    var state = LicencePositionState.EMPTY
        .withBlock(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA, SECOND_SUBAREA))
        .withSubareaEquity(FIRST_BLOCK_ID, FIRST_SUBAREA, 1, new BigDecimal("100"));

    var result = state.withoutSubareas(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA));

    assertThat(result.blockFeatureIdToSubareaEquity()).isEmpty();
  }

  @Test
  void withSubareaEquity_thenOtherStateKept() {
    var state = LicencePositionState.EMPTY
        .withAdministratorId(1)
        .withStorageOperatorId(2)
        .withExplorationOperatorId(3)
        .withLicenseeIds(List.of(1, 2), List.of())
        .withEquityByOrganisationId(Map.of(1, BigDecimal.TEN))
        .withBlock(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA));

    var result = state.withSubareaEquity(FIRST_BLOCK_ID, FIRST_SUBAREA, 3, new BigDecimal("100"));

    var expected = new LicencePositionState(
        1,
        2,
        3,
        Set.of(1, 2),
        Map.of(1, BigDecimal.TEN),
        Map.of(FIRST_BLOCK_ID, Set.of(FIRST_SUBAREA)),
        Map.of(FIRST_BLOCK_ID, Map.of(FIRST_SUBAREA, Map.of(3, new BigDecimal("100")))),
        Map.of()
    );
    assertThat(result).isEqualTo(expected);
  }

  @Test
  void withOrganisationAndBlockChanges_whenSubareaEquityHeld_thenSubareaEquityKept() {
    var state = LicencePositionState.EMPTY
        .withBlock(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA))
        .withSubareaEquity(FIRST_BLOCK_ID, FIRST_SUBAREA, 3, new BigDecimal("100"));

    var result = state
        .withAdministratorId(1)
        .withStorageOperatorId(2)
        .withExplorationOperatorId(3)
        .withLicenseeIds(List.of(1, 2), List.of())
        .withEquityByOrganisationId(Map.of(1, BigDecimal.TEN))
        .withSubareas(FIRST_BLOCK_ID, List.of(SECOND_SUBAREA));

    var expected = new LicencePositionState(
        1,
        2,
        3,
        Set.of(1, 2),
        Map.of(1, BigDecimal.TEN),
        Map.of(FIRST_BLOCK_ID, Set.of(FIRST_SUBAREA, SECOND_SUBAREA)),
        Map.of(FIRST_BLOCK_ID, Map.of(FIRST_SUBAREA, Map.of(3, new BigDecimal("100")))),
        Map.of()
    );
    assertThat(result).isEqualTo(expected);
  }

  @Test
  void legalEntityOrganisationUnitIds_whenStateHasEveryRole_thenAllRoleHoldersReturnedWithoutDuplicates() {
    var state = new LicencePositionState(
        1,
        2,
        10,
        Set.of(1, 3),
        Map.of(3, new BigDecimal("50"), 4, new BigDecimal("50")),
        Map.of(FIRST_BLOCK_ID, Set.of(FIRST_SUBAREA)),
        Map.of(FIRST_BLOCK_ID, Map.of(FIRST_SUBAREA, Map.of(4, new BigDecimal("60"), 5, new BigDecimal("40")))),
        Map.of()
    );

    var result = state.legalEntityOrganisationUnitIds();

    assertThat(result).isEqualTo(Set.of(1, 2, 3, 4, 5, 10));
  }

  @Test
  void legalEntityOrganisationUnitIds_whenNoAdministratorOrStorageOperator_thenNullsExcluded() {
    var state = LicencePositionState.EMPTY.withLicenseeIds(List.of(1), List.of());

    var result = state.legalEntityOrganisationUnitIds();

    assertThat(result).isEqualTo(Set.of(1));
  }

  @Test
  void withRelinquishedSubareas_whenBlockAlreadyHasRelinquishedSubareas_thenAddedWithoutDuplicatesAndOtherStateKept() {
    var state = LicencePositionState.EMPTY
        .withAdministratorId(1)
        .withBlock(FIRST_BLOCK_ID, List.of(THIRD_SUBAREA))
        .withSubareaEquity(FIRST_BLOCK_ID, THIRD_SUBAREA, 2, new BigDecimal("100"))
        .withRelinquishedSubareas(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA));

    var result = state.withRelinquishedSubareas(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA, SECOND_SUBAREA));

    var expected = new LicencePositionState(
        1,
        null,
        null,
        Set.of(),
        Map.of(),
        Map.of(FIRST_BLOCK_ID, Set.of(THIRD_SUBAREA)),
        Map.of(FIRST_BLOCK_ID, Map.of(THIRD_SUBAREA, Map.of(2, new BigDecimal("100")))),
        Map.of(FIRST_BLOCK_ID, Set.of(FIRST_SUBAREA, SECOND_SUBAREA))
    );
    assertThat(result).isEqualTo(expected);
  }

  @Test
  void withRelinquishedSubareas_whenNoSubareas_thenUnchanged() {
    var state = LicencePositionState.EMPTY.withBlock(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA));

    var result = state.withRelinquishedSubareas(FIRST_BLOCK_ID, List.of());

    assertThat(result).isEqualTo(state);
  }

  @Test
  void withoutRelinquishedSubarea_whenOthersRemain_thenOnlyThatOneRemoved() {
    var state = LicencePositionState.EMPTY
        .withRelinquishedSubareas(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA, SECOND_SUBAREA))
        .withRelinquishedSubareas(SECOND_BLOCK_ID, List.of(FIRST_SUBAREA));

    var result = state.withoutRelinquishedSubarea(FIRST_BLOCK_ID, FIRST_SUBAREA);

    var expected = LicencePositionState.EMPTY
        .withRelinquishedSubareas(FIRST_BLOCK_ID, List.of(SECOND_SUBAREA))
        .withRelinquishedSubareas(SECOND_BLOCK_ID, List.of(FIRST_SUBAREA));
    assertThat(result).isEqualTo(expected);
  }

  @Test
  void withoutRelinquishedSubarea_whenLastRemoved_thenBlockHasNoRelinquishedSubareas() {
    var state = LicencePositionState.EMPTY.withRelinquishedSubareas(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA));

    var result = state.withoutRelinquishedSubarea(FIRST_BLOCK_ID, FIRST_SUBAREA);

    assertThat(result).isEqualTo(LicencePositionState.EMPTY);
  }

  @Test
  void withoutRelinquishedSubarea_whenSubareaHasBeneficialInterests_thenDropsThem() {
    var state = LicencePositionState.EMPTY
        .withRelinquishedSubareas(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA, SECOND_SUBAREA))
        .withSubareaEquity(FIRST_BLOCK_ID, FIRST_SUBAREA, 1, new BigDecimal("100"))
        .withSubareaEquity(FIRST_BLOCK_ID, SECOND_SUBAREA, 2, new BigDecimal("100"));

    var result = state.withoutRelinquishedSubarea(FIRST_BLOCK_ID, FIRST_SUBAREA);

    var expected = LicencePositionState.EMPTY
        .withRelinquishedSubareas(FIRST_BLOCK_ID, List.of(SECOND_SUBAREA))
        .withSubareaEquity(FIRST_BLOCK_ID, SECOND_SUBAREA, 2, new BigDecimal("100"));
    assertThat(result).isEqualTo(expected);
  }

  @Test
  void withoutRelinquishedSubarea_whenBlockHasNone_thenUnchanged() {
    var state = LicencePositionState.EMPTY.withBlock(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA));

    var result = state.withoutRelinquishedSubarea(FIRST_BLOCK_ID, FIRST_SUBAREA);

    assertThat(result).isEqualTo(state);
  }

  @Test
  void withoutBlocks_whenBlockHasRelinquishedSubareas_thenRelinquishedSubareasKept() {
    var state = LicencePositionState.EMPTY
        .withBlock(FIRST_BLOCK_ID, List.of())
        .withRelinquishedSubareas(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA));

    var result = state.withoutBlocks(List.of(FIRST_BLOCK_ID));

    var expected = LicencePositionState.EMPTY.withRelinquishedSubareas(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA));
    assertThat(result).isEqualTo(expected);
  }

  @Test
  void withoutBlocks_whenBlockHasRelinquishedSubareasWithBeneficialInterests_thenOnlyTheirBeneficialInterestsKept() {
    var state = LicencePositionState.EMPTY
        .withBlock(FIRST_BLOCK_ID, List.of(SECOND_SUBAREA))
        .withSubareaEquity(FIRST_BLOCK_ID, SECOND_SUBAREA, 2, new BigDecimal("100"))
        .withRelinquishedSubareas(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA))
        .withSubareaEquity(FIRST_BLOCK_ID, FIRST_SUBAREA, 1, new BigDecimal("100"));

    var result = state.withoutBlocks(List.of(FIRST_BLOCK_ID));

    var expected = LicencePositionState.EMPTY
        .withRelinquishedSubareas(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA))
        .withSubareaEquity(FIRST_BLOCK_ID, FIRST_SUBAREA, 1, new BigDecimal("100"));
    assertThat(result).isEqualTo(expected);
  }

  @Test
  void withoutBlocksAndSubareas_whenBlockHasSubareasEquityAndRelinquishedSubareas_thenAllRemovedAndOtherBlocksKept() {
    var state = LicencePositionState.EMPTY
        .withAdministratorId(1)
        .withBlock(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA))
        .withSubareaEquity(FIRST_BLOCK_ID, FIRST_SUBAREA, 1, new BigDecimal("100"))
        .withRelinquishedSubareas(FIRST_BLOCK_ID, List.of(SECOND_SUBAREA))
        .withSubareaEquity(FIRST_BLOCK_ID, SECOND_SUBAREA, 2, new BigDecimal("100"))
        .withBlock(SECOND_BLOCK_ID, List.of(THIRD_SUBAREA))
        .withSubareaEquity(SECOND_BLOCK_ID, THIRD_SUBAREA, 3, new BigDecimal("100"));

    var result = state.withoutBlocksAndSubareas(List.of(FIRST_BLOCK_ID));

    var expected = LicencePositionState.EMPTY
        .withAdministratorId(1)
        .withBlock(SECOND_BLOCK_ID, List.of(THIRD_SUBAREA))
        .withSubareaEquity(SECOND_BLOCK_ID, THIRD_SUBAREA, 3, new BigDecimal("100"));
    assertThat(result).isEqualTo(expected);
  }

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("hasSubareaOnBlock")
  void hasSubareaOnBlock(
      UUID blockFeatureId,
      SubareaDetails subarea,
      boolean expected
  ) {
    var state = LicencePositionState.EMPTY
        .withBlock(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA))
        .withRelinquishedSubareas(FIRST_BLOCK_ID, List.of(SECOND_SUBAREA))
        .withRelinquishedSubareas(SECOND_BLOCK_ID, List.of(SECOND_SUBAREA))
        .withBlock(THIRD_BLOCK_ID, List.of(THIRD_SUBAREA));

    var result = state.hasSubareaOnBlock(blockFeatureId, subarea);

    assertThat(result).isEqualTo(expected);
  }

  private static Stream<Arguments> hasSubareaOnBlock() {
    return Stream.of(
        Arguments.argumentSet("held on a block with none relinquished", THIRD_BLOCK_ID, THIRD_SUBAREA, true),
        Arguments.argumentSet("held on a block with some relinquished", FIRST_BLOCK_ID, FIRST_SUBAREA, true),
        Arguments.argumentSet("relinquished from a block held", FIRST_BLOCK_ID, SECOND_SUBAREA, true),
        Arguments.argumentSet("relinquished from a block not held", SECOND_BLOCK_ID, SECOND_SUBAREA, true),
        Arguments.argumentSet("neither held nor relinquished", FIRST_BLOCK_ID, THIRD_SUBAREA, false),
        Arguments.argumentSet("held on another block", SECOND_BLOCK_ID, FIRST_SUBAREA, false),
        Arguments.argumentSet("block not on the position", NOT_HELD_BLOCK_ID, FIRST_SUBAREA, false)
    );
  }

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("hasSubarea")
  void hasSubarea(
      SubareaDetails subarea,
      boolean expected
  ) {
    var state = LicencePositionState.EMPTY
        .withBlock(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA))
        .withRelinquishedSubareas(SECOND_BLOCK_ID, List.of(SECOND_SUBAREA));

    var result = state.hasSubarea(subarea);

    assertThat(result).isEqualTo(expected);
  }

  private static Stream<Arguments> hasSubarea() {
    return Stream.of(
        Arguments.argumentSet("held on a block", FIRST_SUBAREA, true),
        Arguments.argumentSet("relinquished from a block", SECOND_SUBAREA, true),
        Arguments.argumentSet("neither held nor relinquished", THIRD_SUBAREA, false)
    );
  }

  @Test
  void relinquishedSubareasOf_whenBlockHasNone_thenEmpty() {
    var state = LicencePositionState.EMPTY.withRelinquishedSubareas(FIRST_BLOCK_ID, List.of(FIRST_SUBAREA));

    assertThat(state.relinquishedSubareasOf(SECOND_BLOCK_ID)).isEmpty();
  }

  @Test
  void asReadOnly() {
    var blockFeatureId = UUID.randomUUID();
    var subarea = new SubareaDetails(UUID.randomUUID(), "Subarea", "A");
    var state = new LicencePositionState(
        1,
        2,
        3,
        new HashSet<>(Set.of(4)),
        new HashMap<>(Map.of(4, BigDecimal.TEN)),
        new HashMap<>(Map.of(blockFeatureId, new HashSet<>(Set.of(subarea)))),
        new HashMap<>(Map.of(blockFeatureId, new HashMap<>(Map.of(subarea, new HashMap<>(Map.of(4, BigDecimal.TEN)))))),
        new HashMap<>(Map.of(blockFeatureId, new HashSet<>(Set.of(subarea))))
    );

    var result = state.asReadOnly();

    assertThat(result).isEqualTo(state);
    assertThat(collectionsIn(state)).allSatisfy(collection -> assertThat(collection)
        .isInstanceOfAny(HashMap.class, HashSet.class)
        .isNotEqualTo(Map.of())
        .isNotEqualTo(Set.of()));
    assertThat(collectionsIn(result))
        .hasSameSizeAs(collectionsIn(state))
        .allSatisfy(collection -> assertThatThrownBy(() -> clear(collection))
            .isInstanceOf(UnsupportedOperationException.class));
  }

  private static List<Object> collectionsIn(LicencePositionState state) {
    var collections = new ArrayList<Object>();
    for (var component : LicencePositionState.class.getRecordComponents()) {
      try {
        addCollectionsIn(component.getAccessor().invoke(state), collections);
      } catch (ReflectiveOperationException exception) {
        throw new IllegalStateException("Could not read %s".formatted(component.getName()), exception);
      }
    }
    return collections;
  }

  private static void addCollectionsIn(Object value, List<Object> collections) {
    if (value instanceof Collection<?> collection) {
      collections.add(collection);
      collection.forEach(element -> addCollectionsIn(element, collections));
    } else if (value instanceof Map<?, ?> map) {
      collections.add(map);
      map.forEach((key, mapValue) -> {
        addCollectionsIn(key, collections);
        addCollectionsIn(mapValue, collections);
      });
    }
  }

  private static void clear(Object collection) {
    if (collection instanceof Collection<?> elements) {
      elements.clear();
    } else {
      ((Map<?, ?>) collection).clear();
    }
  }
}
