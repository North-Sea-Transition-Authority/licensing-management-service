package uk.co.nstauthority.licensingmanagementservice.licence.operation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.validation.PositionValidationContextTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.LicencePositionState;

class SubareaEndOperationTest {

  private static final UUID BLOCK_FEATURE_ID = UUID.randomUUID();
  private static final UUID FIRST_SUBAREA_FEATURE_ID = UUID.randomUUID();
  private static final UUID SECOND_SUBAREA_FEATURE_ID = UUID.randomUUID();
  private static final SubareaDetails FIRST_SUBAREA = new SubareaDetails(FIRST_SUBAREA_FEATURE_ID, "Subarea A", "A");
  private static final SubareaDetails SECOND_SUBAREA = new SubareaDetails(SECOND_SUBAREA_FEATURE_ID, "Subarea B", "B");

  @Test
  void constructor_whenIdNull_thenThrows() {
    assertThatThrownBy(() -> new SubareaEndOperation(null, BLOCK_FEATURE_ID, FIRST_SUBAREA))
        .isInstanceOf(NullPointerException.class)
        .hasMessage("id must not be null");
  }

  @Test
  void constructor_whenBlockFeatureIdNull_thenThrows() {
    assertThatThrownBy(() -> new SubareaEndOperation(null, FIRST_SUBAREA))
        .isInstanceOf(NullPointerException.class)
        .hasMessage("blockFeatureId must not be null");
  }

  @Test
  void constructor_whenEndedSubareaNull_thenThrows() {
    assertThatThrownBy(() -> new SubareaEndOperation(BLOCK_FEATURE_ID, null))
        .isInstanceOf(NullPointerException.class)
        .hasMessage("endedSubarea must not be null");
  }

  @Test
  void constructor_whenUsingConvenienceConstructor_thenGeneratesRandomId() {
    var first = new SubareaEndOperation(BLOCK_FEATURE_ID, FIRST_SUBAREA);
    var second = new SubareaEndOperation(BLOCK_FEATURE_ID, FIRST_SUBAREA);

    assertThat(first.id()).isNotEqualTo(second.id());
  }

  @Test
  void type() {
    var operation = new SubareaEndOperation(BLOCK_FEATURE_ID, FIRST_SUBAREA);

    assertThat(operation.type()).isEqualTo(LicenceOperation.SUBAREA_END);
  }

  @Test
  void displayName() {
    var operation = new SubareaEndOperation(BLOCK_FEATURE_ID, FIRST_SUBAREA);

    assertThat(operation.displayName()).isEqualTo("Subarea ended");
  }

  @Test
  void validate() {
    var operation = new SubareaEndOperation(BLOCK_FEATURE_ID, FIRST_SUBAREA);

    var result = operation.validate(PositionValidationContextTestUtil.newBuilder().build());

    assertThat(result).isNull();
  }

  @Test
  void featureIds_whenSubareaHasFeature_thenReturnsBlockAndSubareaFeatureIds() {
    var operation = new SubareaEndOperation(BLOCK_FEATURE_ID, FIRST_SUBAREA);

    assertThat(operation.featureIds()).containsExactlyInAnyOrder(BLOCK_FEATURE_ID, FIRST_SUBAREA_FEATURE_ID);
  }

  @Test
  void featureIds_whenSubareaHasNoFeature_thenItIsOmitted() {
    var operation = new SubareaEndOperation(BLOCK_FEATURE_ID, new SubareaDetails(null, "Unscribed", "U"));

    assertThat(operation.featureIds()).containsExactly(BLOCK_FEATURE_ID);
  }

  @Test
  void organisationIds() {
    var operation = new SubareaEndOperation(BLOCK_FEATURE_ID, FIRST_SUBAREA);

    assertThat(operation.organisationUnitIds()).isEmpty();
  }

  @Test
  void build() {
    var operation = LicenceOperation.newSubareaEndOperation()
        .withBlockFeatureId(BLOCK_FEATURE_ID)
        .withEndedSubarea(FIRST_SUBAREA)
        .build();

    var expected = new SubareaEndOperation(operation.id(), BLOCK_FEATURE_ID, FIRST_SUBAREA);
    assertThat(operation).isEqualTo(expected);
  }

  @Test
  void deserialise_whenTypeIsSubareaEnd_thenReadsSubareaEndOperation() throws Exception {
    var json = """
        {
          "type": "subarea-end",
          "id": "00000000-0000-0000-0000-000000000001",
          "blockFeatureId": "%s",
          "endedSubarea": {"featureId": "%s", "name": "Subarea A", "shortName": "A"}
        }""".formatted(BLOCK_FEATURE_ID, FIRST_SUBAREA_FEATURE_ID);

    var operation = JsonMapper.builder().findAndAddModules().build().readValue(json, LicenceOperation.class);

    var expected = new SubareaEndOperation(
        UUID.fromString("00000000-0000-0000-0000-000000000001"),
        BLOCK_FEATURE_ID,
        FIRST_SUBAREA
    );
    assertThat(operation).isEqualTo(expected);
  }

  @Test
  void applyState() {
    var state = LicencePositionState.EMPTY.withBlock(BLOCK_FEATURE_ID, List.of(FIRST_SUBAREA, SECOND_SUBAREA));
    var operation = new SubareaEndOperation(BLOCK_FEATURE_ID, FIRST_SUBAREA);

    var result = operation.applyState(state);

    var expected = LicencePositionState.EMPTY.withBlock(BLOCK_FEATURE_ID, List.of(SECOND_SUBAREA));
    assertThat(result).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void doInputsMatchPreviousStateOutputs_whenEndedSubareaHeldOnBlock_thenTrue() {
    var state = LicencePositionState.EMPTY.withBlock(BLOCK_FEATURE_ID, List.of(FIRST_SUBAREA));
    var operation = new SubareaEndOperation(BLOCK_FEATURE_ID, FIRST_SUBAREA);

    var result = operation.doInputsMatchPreviousStateOutputs(state);

    assertThat(result).isTrue();
  }

  @Test
  void applyState_whenRelinquishedSubareaEnded_thenNoLongerRelinquishedAndItsBeneficialInterestsDropped() {
    var state = LicencePositionState.EMPTY
        .withBlock(BLOCK_FEATURE_ID, List.of())
        .withRelinquishedSubareas(BLOCK_FEATURE_ID, List.of(FIRST_SUBAREA, SECOND_SUBAREA))
        .withSubareaEquity(BLOCK_FEATURE_ID, FIRST_SUBAREA, 1, new BigDecimal("100"))
        .withSubareaEquity(BLOCK_FEATURE_ID, SECOND_SUBAREA, 2, new BigDecimal("100"));
    var operation = new SubareaEndOperation(BLOCK_FEATURE_ID, FIRST_SUBAREA);

    var result = operation.applyState(state);

    var expected = LicencePositionState.EMPTY
        .withBlock(BLOCK_FEATURE_ID, List.of())
        .withRelinquishedSubareas(BLOCK_FEATURE_ID, List.of(SECOND_SUBAREA))
        .withSubareaEquity(BLOCK_FEATURE_ID, SECOND_SUBAREA, 2, new BigDecimal("100"));
    assertThat(result).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void doInputsMatchPreviousStateOutputs_whenRelinquishedSubareaEndedFromBlockNotHeld_thenTrue() {
    var state = LicencePositionState.EMPTY.withRelinquishedSubareas(BLOCK_FEATURE_ID, List.of(FIRST_SUBAREA));
    var operation = new SubareaEndOperation(BLOCK_FEATURE_ID, FIRST_SUBAREA);

    var result = operation.doInputsMatchPreviousStateOutputs(state);

    assertThat(result).isTrue();
  }

  @Test
  void doInputsMatchPreviousStateOutputs_whenEndedSubareaNotHeld_thenFalse() {
    var state = LicencePositionState.EMPTY.withBlock(BLOCK_FEATURE_ID, List.of(SECOND_SUBAREA));
    var operation = new SubareaEndOperation(BLOCK_FEATURE_ID, FIRST_SUBAREA);

    var result = operation.doInputsMatchPreviousStateOutputs(state);

    assertThat(result).isFalse();
  }
}
