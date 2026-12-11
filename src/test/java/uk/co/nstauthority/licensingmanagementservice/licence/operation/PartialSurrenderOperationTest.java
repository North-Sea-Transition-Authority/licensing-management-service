package uk.co.nstauthority.licensingmanagementservice.licence.operation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.entry;

import jakarta.annotation.Nullable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Month;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import tools.jackson.databind.json.JsonMapper;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.partialsurrender.blocksurrendertype.BlockSurrenderType;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.PartialSurrenderOperation.SurrenderDetails;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChangeViewContext;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.LicencePositionState;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.PositionChange;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.ChangeViewUrls;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.PartialSurrenderChangeView;
import uk.co.nstauthority.licensingmanagementservice.licence.position.feature.FeatureSummary;
import uk.co.nstauthority.licensingmanagementservice.licence.position.feature.FeatureSummaryTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.transaction.TransactionValidationScope;

class PartialSurrenderOperationTest {

  private static final LocalDate SURRENDER_DATE = LocalDate.of(2026, Month.AUGUST, 1);
  private static final UUID FIRST_FEATURE_ID = UUID.randomUUID();
  private static final UUID SECOND_FEATURE_ID = UUID.randomUUID();
  private static final UUID COMMAND_JOURNEY_ID = UUID.randomUUID();
  private static final SubareaDetails FIRST_SUBAREA = new SubareaDetails(UUID.randomUUID(), "Subarea A", "A");
  private static final SubareaDetails SECOND_SUBAREA = new SubareaDetails(UUID.randomUUID(), "Subarea B", "B");
  private static final SubareaDetails CROPPED_SUBAREA = new SubareaDetails(UUID.randomUUID(), "Subarea B", "B");
  private static final SubareaDetails UNSCRIBED_SUBAREA = new SubareaDetails(null, "Unscribed", "U");
  private static final SubareaDetails THIRD_SUBAREA = new SubareaDetails(UUID.randomUUID(), "Subarea C", "C");
  private static final UUID SURRENDERED_PART_ID = UUID.randomUUID();
  private static final UUID FIRST_RETAINED_PART_ID = UUID.randomUUID();
  private static final UUID SECOND_RETAINED_PART_ID = UUID.randomUUID();
  private static final UUID MERGED_RETAINED_FEATURE_ID = UUID.randomUUID();
  private static final Map<UUID, FeatureSummary> BLOCK_ROW_FEATURES_BY_ID = Map.of(
      FIRST_FEATURE_ID, FeatureSummaryTestUtil.featureSummary("21/5", new BigDecimal("219100000")),
      FIRST_RETAINED_PART_ID, FeatureSummaryTestUtil.featureSummary("21/5a", new BigDecimal("100000000")),
      SECOND_RETAINED_PART_ID, FeatureSummaryTestUtil.featureSummary("21/5b", new BigDecimal("64200000")),
      MERGED_RETAINED_FEATURE_ID, FeatureSummaryTestUtil.featureSummary("21/5c", new BigDecimal("164200000"))
  );

  private static SurrenderDetails surrenderDetails(BlockSurrenderType type) {
    return new SurrenderDetails(type, UUID.randomUUID(), List.of());
  }

  @Test
  void build_thenFixedOperationId() {
    var operation = LicenceOperation.newPartialSurrenderOperation()
        .withSurrenderedFeatureIds(List.of(FIRST_FEATURE_ID))
        .build();

    assertThat(operation.id()).isEqualTo(PartialSurrenderOperation.PARTIAL_SURRENDER_OPERATION_ID);
  }

  @Test
  void build_whenSurrenderDateGiven_thenGivenDateUsed() {
    var operation = LicenceOperation.newPartialSurrenderOperation()
        .withSurrenderDate(SURRENDER_DATE)
        .withSurrenderedFeatureIds(List.of(FIRST_FEATURE_ID))
        .build();

    var expected = new PartialSurrenderOperation(SURRENDER_DATE, List.of(FIRST_FEATURE_ID), Map.of());
    assertThat(operation).isEqualTo(expected);
  }

  @Test
  void type() {
    var operation = LicenceOperation.newPartialSurrenderOperation()
        .withSurrenderedFeatureIds(List.of(FIRST_FEATURE_ID))
        .build();

    assertThat(operation.type()).isEqualTo(LicenceOperation.PARTIAL_SURRENDER);
  }

  @ParameterizedTest
  @NullAndEmptySource
  void constructor_whenSurrenderedFeatureIdsNullOrEmpty_thenThrows(List<UUID> surrenderedFeatureIds) {
    assertThatThrownBy(() -> new PartialSurrenderOperation(SURRENDER_DATE, surrenderedFeatureIds, Map.of()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("surrenderedFeatureIds must not be null or empty");
  }

  @ParameterizedTest
  @NullAndEmptySource
  void build_whenSurrenderedFeatureIdsNullOrEmpty_thenThrows(List<UUID> surrenderedFeatureIds) {
    var builder = LicenceOperation.newPartialSurrenderOperation()
        .withSurrenderedFeatureIds(surrenderedFeatureIds);

    assertThatThrownBy(builder::build)
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("surrenderedFeatureIds must not be null or empty");
  }

  @Test
  void build_whenFeatureIdRepeated_thenDeduplicated() {
    var operation = LicenceOperation.newPartialSurrenderOperation()
        .withSurrenderDate(SURRENDER_DATE)
        .withSurrenderedFeatureIds(List.of(FIRST_FEATURE_ID, FIRST_FEATURE_ID))
        .build();

    var expected = new PartialSurrenderOperation(SURRENDER_DATE, List.of(FIRST_FEATURE_ID), Map.of());
    assertThat(operation).isEqualTo(expected);
  }

  @Test
  void constructor_whenBlockSurrendersNull_thenDefaultsToEmptyMap() {
    var operation = new PartialSurrenderOperation(SURRENDER_DATE, List.of(FIRST_FEATURE_ID), null);

    assertThat(operation.featureIdToSurrenderDetails()).isEmpty();
  }

  @Test
  void constructor_whenBlockSurrendersProvided_thenRetained() {
    var blockSurrender = new SurrenderDetails(
        BlockSurrenderType.FULL_SURRENDER, COMMAND_JOURNEY_ID, List.of(FIRST_FEATURE_ID));
    var operation = new PartialSurrenderOperation(
        SURRENDER_DATE, List.of(FIRST_FEATURE_ID), Map.of(FIRST_FEATURE_ID, blockSurrender));

    assertThat(operation.featureIdToSurrenderDetails())
        .containsExactly(entry(FIRST_FEATURE_ID, blockSurrender));
  }

  @Test
  void hasUpdateOccurred_whenTheSameBlocksInADifferentOrder_thenFalse() {
    var live = new PartialSurrenderOperation(SURRENDER_DATE, List.of(FIRST_FEATURE_ID, SECOND_FEATURE_ID), Map.of());
    var corrected = new PartialSurrenderOperation(null, List.of(SECOND_FEATURE_ID, FIRST_FEATURE_ID), Map.of());

    assertThat(corrected.hasUpdateOccurred(live)).isFalse();
  }

  @Test
  void hasUpdateOccurred_whenABlockIsNoLongerSurrendered_thenTrue() {
    var live = new PartialSurrenderOperation(SURRENDER_DATE, List.of(FIRST_FEATURE_ID, SECOND_FEATURE_ID), Map.of());
    var corrected = new PartialSurrenderOperation(null, List.of(FIRST_FEATURE_ID), Map.of());

    assertThat(corrected.hasUpdateOccurred(live)).isTrue();
  }

  @Test
  void hasUpdateOccurred_whenASurrenderTypeIsSet_thenTrue() {
    var live = new PartialSurrenderOperation(SURRENDER_DATE, List.of(FIRST_FEATURE_ID), Map.of());
    var corrected = new PartialSurrenderOperation(null, List.of(FIRST_FEATURE_ID),
        Map.of(FIRST_FEATURE_ID, surrenderDetails(BlockSurrenderType.FULL_SURRENDER)));

    assertThat(corrected.hasUpdateOccurred(live)).isTrue();
  }

  @Test
  void hasUpdateOccurred_whenASurrenderTypeChanges_thenTrue() {
    var live = new PartialSurrenderOperation(SURRENDER_DATE, List.of(FIRST_FEATURE_ID),
        Map.of(FIRST_FEATURE_ID, surrenderDetails(BlockSurrenderType.PARTIAL_SURRENDER)));
    var corrected = new PartialSurrenderOperation(null, List.of(FIRST_FEATURE_ID),
        Map.of(FIRST_FEATURE_ID, surrenderDetails(BlockSurrenderType.FULL_SURRENDER)));

    assertThat(corrected.hasUpdateOccurred(live)).isTrue();
  }

  @Test
  void hasUpdateOccurred_whenASurrenderTypeMatchesTheLiveSurrenderTypeButTheJourneyDiffers_thenFalse() {
    var live = new PartialSurrenderOperation(SURRENDER_DATE, List.of(FIRST_FEATURE_ID),
        Map.of(FIRST_FEATURE_ID, surrenderDetails(BlockSurrenderType.PARTIAL_SURRENDER)));
    var corrected = new PartialSurrenderOperation(null, List.of(FIRST_FEATURE_ID),
        Map.of(FIRST_FEATURE_ID, surrenderDetails(BlockSurrenderType.PARTIAL_SURRENDER)));

    assertThat(corrected.hasUpdateOccurred(live)).isFalse();
  }

  @Test
  void build_whenSurrenderedFeatureIdsGiven_thenMatchesConstructor() {
    var operation = LicenceOperation.newPartialSurrenderOperation()
        .withSurrenderDate(SURRENDER_DATE)
        .withSurrenderedFeatureIds(List.of(FIRST_FEATURE_ID, SECOND_FEATURE_ID))
        .build();

    var expected = new PartialSurrenderOperation(SURRENDER_DATE, List.of(FIRST_FEATURE_ID, SECOND_FEATURE_ID), Map.of());
    assertThat(operation).isEqualTo(expected);
  }

  @ParameterizedTest
  @MethodSource("surrendersAndWhetherTheyTakeEffect")
  void takesEffect(
      Map<UUID, SurrenderDetails> featureIdToSurrenderDetails,
      boolean expected
  ) {
    var operation = new PartialSurrenderOperation(
        SURRENDER_DATE,
        List.of(FIRST_FEATURE_ID, SECOND_FEATURE_ID),
        featureIdToSurrenderDetails
    );

    assertThat(operation.takesEffect()).isEqualTo(expected);
  }

  private static Stream<Arguments> surrendersAndWhetherTheyTakeEffect() {
    var fullSurrender = surrenderDetails(BlockSurrenderType.FULL_SURRENDER);
    var partialSurrenderOnAJourney = surrenderDetails(BlockSurrenderType.PARTIAL_SURRENDER);
    var partialSurrenderWithAreasSelected = new SurrenderDetails(
        BlockSurrenderType.PARTIAL_SURRENDER,
        COMMAND_JOURNEY_ID,
        List.of(UUID.randomUUID()),
        List.of(UUID.randomUUID())
    );
    var executedPartialSurrender = new SurrenderDetails(
        BlockSurrenderType.PARTIAL_SURRENDER,
        null,
        List.of(),
        List.of(UUID.randomUUID())
    );

    return Stream.of(
        Arguments.of(Map.of(), false),
        Arguments.of(Map.of(FIRST_FEATURE_ID, fullSurrender), false),
        Arguments.of(Map.of(FIRST_FEATURE_ID, fullSurrender, SECOND_FEATURE_ID, partialSurrenderOnAJourney), false),
        Arguments.of(Map.of(FIRST_FEATURE_ID, fullSurrender, SECOND_FEATURE_ID, fullSurrender), true),
        Arguments.of(Map.of(FIRST_FEATURE_ID, fullSurrender, SECOND_FEATURE_ID, partialSurrenderWithAreasSelected), true),
        Arguments.of(Map.of(FIRST_FEATURE_ID, fullSurrender, SECOND_FEATURE_ID, executedPartialSurrender), true)
    );
  }

  @ParameterizedTest
  @MethodSource("surrenderDetailsAndWhetherTheyAreComplete")
  void isComplete(
      SurrenderDetails surrenderDetails,
      boolean expected
  ) {
    assertThat(surrenderDetails.isComplete()).isEqualTo(expected);
  }

  private static Stream<Arguments> surrenderDetailsAndWhetherTheyAreComplete() {
    return Stream.of(
        Arguments.of(surrenderDetails(BlockSurrenderType.FULL_SURRENDER), true),
        Arguments.of(surrenderDetails(BlockSurrenderType.PARTIAL_SURRENDER), false),
        Arguments.of(
            new SurrenderDetails(
                BlockSurrenderType.PARTIAL_SURRENDER,
                COMMAND_JOURNEY_ID,
                List.of(FIRST_FEATURE_ID),
                List.of(SECOND_FEATURE_ID)
            ),
            true
        )
    );
  }

  @ParameterizedTest
  @EnumSource(BlockSurrenderType.class)
  void isPartialSurrender(BlockSurrenderType type) {
    var details = surrenderDetails(type);

    assertThat(details.isPartialSurrender()).isEqualTo(type == BlockSurrenderType.PARTIAL_SURRENDER);
  }

  @ParameterizedTest
  @MethodSource("surrendersAndWhetherTheyHaveAPartialSurrender")
  void hasPartialSurrender(
      Map<UUID, SurrenderDetails> featureIdToSurrenderDetails,
      boolean expected
  ) {
    var operation = new PartialSurrenderOperation(
        SURRENDER_DATE,
        List.of(FIRST_FEATURE_ID, SECOND_FEATURE_ID),
        featureIdToSurrenderDetails
    );

    assertThat(operation.hasPartialSurrender()).isEqualTo(expected);
  }

  private static Stream<Arguments> surrendersAndWhetherTheyHaveAPartialSurrender() {
    var fullSurrender = surrenderDetails(BlockSurrenderType.FULL_SURRENDER);
    var partialSurrender = surrenderDetails(BlockSurrenderType.PARTIAL_SURRENDER);

    return Stream.of(
        Arguments.of(Map.of(), false),
        Arguments.of(Map.of(FIRST_FEATURE_ID, fullSurrender, SECOND_FEATURE_ID, fullSurrender), false),
        Arguments.of(Map.of(FIRST_FEATURE_ID, fullSurrender, SECOND_FEATURE_ID, partialSurrender), true)
    );
  }

  @Test
  void deserialise_whenPersistedUnderTheFormerFeatureIdsProperty_thenReadAsSurrenderedFeatureIds() throws Exception {
    var json = """
        {
          "type": "partial-surrender",
          "id": "00000000-0000-0000-0000-000000000001",
          "surrenderDate": "2026-08-01",
          "featureIds": ["%s"]
        }""".formatted(FIRST_FEATURE_ID);

    var operation = JsonMapper.builder().findAndAddModules().build().readValue(json, LicenceOperation.class);

    var expected = new PartialSurrenderOperation(SURRENDER_DATE, List.of(FIRST_FEATURE_ID), Map.of());
    assertThat(operation).isEqualTo(expected);
  }

  @Test
  void deserialise_whenPersistedBeforeRetainedFeatureIdsExisted_thenDefaultsToEmptyList() throws Exception {
    var json = """
        {
          "type": "partial-surrender",
          "id": "00000000-0000-0000-0000-000000000001",
          "surrenderDate": "2026-08-01",
          "surrenderedFeatureIds": ["%s"],
          "featureIdToSurrenderDetails": {
            "%s": {
              "type": "FULL_SURRENDER",
              "commandJourneyId": null,
              "surrenderedFeatureIds": ["%s"]
            }
          }
        }""".formatted(FIRST_FEATURE_ID, FIRST_FEATURE_ID, FIRST_FEATURE_ID);

    var operation = JsonMapper.builder().findAndAddModules().build().readValue(json, LicenceOperation.class);

    var expected = new PartialSurrenderOperation(
        SURRENDER_DATE,
        List.of(FIRST_FEATURE_ID),
        Map.of(FIRST_FEATURE_ID, new SurrenderDetails(BlockSurrenderType.FULL_SURRENDER, null, List.of(FIRST_FEATURE_ID)))
    );
    assertThat(operation).isEqualTo(expected);
  }

  @Test
  void commandJourneyIdOrThrow_whenCommandJourneyPresent_thenReturnsId() {
    var details = new SurrenderDetails(BlockSurrenderType.PARTIAL_SURRENDER, COMMAND_JOURNEY_ID, List.of());

    var result = details.commandJourneyIdOrThrow();

    assertThat(result).isEqualTo(COMMAND_JOURNEY_ID);
  }

  @Test
  void commandJourneyIdOrThrow_whenNoCommandJourney_thenThrows() {
    var details = new SurrenderDetails(BlockSurrenderType.PARTIAL_SURRENDER, null, List.of());

    assertThatThrownBy(details::commandJourneyIdOrThrow)
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("No split journey started for block surrender");
  }

  @Test
  void surrenderDetailsConstructor_whenSubareasNull_thenEmpty() {
    var details = new SurrenderDetails(
        BlockSurrenderType.PARTIAL_SURRENDER, COMMAND_JOURNEY_ID, List.of(), List.of(), null, null);

    var expected = new SurrenderDetails(
        BlockSurrenderType.PARTIAL_SURRENDER, COMMAND_JOURNEY_ID, List.of(), List.of(), Map.of(), null);
    assertThat(details).isEqualTo(expected);
  }

  @Test
  void withSubareas() {
    var details = new SurrenderDetails(
        BlockSurrenderType.PARTIAL_SURRENDER, COMMAND_JOURNEY_ID, List.of(FIRST_FEATURE_ID), List.of(SECOND_FEATURE_ID));
    var retainedFeatureIdToSubareas = Map.of(
        SECOND_FEATURE_ID, List.of(SubareaSurrenderOutcome.relinquished(FIRST_SUBAREA)));

    var result = details.withSubareas(retainedFeatureIdToSubareas);

    var expected = new SurrenderDetails(
        BlockSurrenderType.PARTIAL_SURRENDER,
        COMMAND_JOURNEY_ID,
        List.of(FIRST_FEATURE_ID),
        List.of(SECOND_FEATURE_ID),
        retainedFeatureIdToSubareas,
        null
    );
    assertThat(result).isEqualTo(expected);
  }

  @Test
  void withRetainedFeatureIds() {
    var retainedFeatureIdToSubareas = Map.of(
        SECOND_FEATURE_ID, List.of(SubareaSurrenderOutcome.relinquished(FIRST_SUBAREA))
    );
    var details = new SurrenderDetails(
        BlockSurrenderType.PARTIAL_SURRENDER,
        COMMAND_JOURNEY_ID,
        List.of(FIRST_FEATURE_ID),
        List.of(),
        retainedFeatureIdToSubareas,
        null
    );

    var result = details.withRetainedFeatureIds(List.of(SECOND_FEATURE_ID));

    var expected = new SurrenderDetails(
        BlockSurrenderType.PARTIAL_SURRENDER,
        COMMAND_JOURNEY_ID,
        List.of(FIRST_FEATURE_ID),
        List.of(SECOND_FEATURE_ID),
        retainedFeatureIdToSubareas,
        null
    );
    assertThat(result).isEqualTo(expected);
  }

  @ParameterizedTest
  @MethodSource("areasAndWhetherTheSelectionIsUpToDate")
  void isSelectionUpToDate(
      List<UUID> areaIds,
      boolean expected
  ) {
    var details = new SurrenderDetails(
        BlockSurrenderType.PARTIAL_SURRENDER,
        COMMAND_JOURNEY_ID,
        List.of(FIRST_FEATURE_ID),
        List.of(SECOND_FEATURE_ID)
    );

    assertThat(details.isSelectionUpToDate(areaIds)).isEqualTo(expected);
  }

  private static Stream<Arguments> areasAndWhetherTheSelectionIsUpToDate() {
    return Stream.of(
        Arguments.of(List.of(SECOND_FEATURE_ID, FIRST_FEATURE_ID), true),
        Arguments.of(List.of(FIRST_FEATURE_ID, UUID.randomUUID(), UUID.randomUUID()), false),
        Arguments.of(List.of(UUID.randomUUID(), SECOND_FEATURE_ID), false)
    );
  }

  @Test
  void croppedSubareaFeatureIds() {
    var details = surrenderDetails(BlockSurrenderType.PARTIAL_SURRENDER).withSubareas(
        Map.of(SECOND_FEATURE_ID, List.of(
            SubareaSurrenderOutcome.relinquished(FIRST_SUBAREA),
            SubareaSurrenderOutcome.cropped(SECOND_SUBAREA, CROPPED_SUBAREA)))
    );

    assertThat(details.croppedSubareaFeatureIds()).containsExactly(CROPPED_SUBAREA.featureId());
  }

  @Test
  void transactionValidationScope() {
    var details = surrenderDetails(BlockSurrenderType.PARTIAL_SURRENDER).withSubareas(
        Map.of(SECOND_FEATURE_ID, List.of(
            SubareaSurrenderOutcome.relinquished(FIRST_SUBAREA),
            SubareaSurrenderOutcome.cropped(SECOND_SUBAREA, CROPPED_SUBAREA),
            SubareaSurrenderOutcome.kept(UNSCRIBED_SUBAREA)))
    );

    var operation = LicenceOperation.newPartialSurrenderOperation()
        .withSurrenderedFeatureIds(List.of(FIRST_FEATURE_ID))
        .withSurrenderDetails(Map.of(FIRST_FEATURE_ID, details))
        .build();

    assertThat(operation.transactionValidationScope()).isEqualTo(TransactionValidationScope.PER_BLOCK);
  }

  @Test
  void featureIds_whenSurrenderDetailsCarrySubareas_thenIncludesTheirFeatureIdsSkippingThoseWithout() {
    var details = surrenderDetails(BlockSurrenderType.PARTIAL_SURRENDER).withSubareas(
        Map.of(SECOND_FEATURE_ID, List.of(
            SubareaSurrenderOutcome.relinquished(FIRST_SUBAREA),
            SubareaSurrenderOutcome.cropped(SECOND_SUBAREA, CROPPED_SUBAREA),
            SubareaSurrenderOutcome.kept(UNSCRIBED_SUBAREA)))
    );
    var operation = LicenceOperation.newPartialSurrenderOperation()
        .withSurrenderedFeatureIds(List.of(FIRST_FEATURE_ID))
        .withSurrenderDetails(Map.of(FIRST_FEATURE_ID, details))
        .build();

    assertThat(operation.featureIds()).containsExactlyInAnyOrder(
        FIRST_FEATURE_ID,
        FIRST_SUBAREA.featureId(),
        SECOND_SUBAREA.featureId(),
        CROPPED_SUBAREA.featureId()
    );
  }

  @Test
  void serialise_whenSurrenderDetailsCarrySubareas_thenRoundTrips() throws Exception {
    var details = surrenderDetails(BlockSurrenderType.PARTIAL_SURRENDER).withSubareas(
        Map.of(SECOND_FEATURE_ID, List.of(
            SubareaSurrenderOutcome.relinquished(FIRST_SUBAREA),
            SubareaSurrenderOutcome.cropped(SECOND_SUBAREA, CROPPED_SUBAREA)))
    );
    LicenceOperation operation = LicenceOperation.newPartialSurrenderOperation()
        .withSurrenderDate(SURRENDER_DATE)
        .withSurrenderedFeatureIds(List.of(FIRST_FEATURE_ID))
        .withSurrenderDetails(Map.of(FIRST_FEATURE_ID, details))
        .build();
    var objectMapper = JsonMapper.builder().findAndAddModules().build();

    var result = objectMapper.readValue(objectMapper.writeValueAsString(operation), LicenceOperation.class);

    assertThat(result).isEqualTo(operation);
  }

  @Test
  void applyState_whenSurrenderTakesEffect_thenSurrenderedBlocksSwappedForThePartsKeptWithTheirSubareas() {
    var keptBlockId = UUID.randomUUID();
    var retainedFeatureId = UUID.randomUUID();
    var state = LicencePositionState.EMPTY
        .withBlock(FIRST_FEATURE_ID, List.of(FIRST_SUBAREA, SECOND_SUBAREA, UNSCRIBED_SUBAREA))
        .withBlock(SECOND_FEATURE_ID, List.of())
        .withBlock(keptBlockId, List.of());
    var partialSurrenderDetails = new SurrenderDetails(
        BlockSurrenderType.PARTIAL_SURRENDER,
        null,
        List.of(),
        List.of(retainedFeatureId),
        Map.of(retainedFeatureId, List.of(
            SubareaSurrenderOutcome.relinquished(FIRST_SUBAREA),
            SubareaSurrenderOutcome.cropped(SECOND_SUBAREA, CROPPED_SUBAREA),
            SubareaSurrenderOutcome.kept(UNSCRIBED_SUBAREA)
        )),
        null
    );
    var fullSurrenderDetails = new SurrenderDetails(
        BlockSurrenderType.FULL_SURRENDER,
        null,
        List.of(SECOND_FEATURE_ID)
    );
    var operation = new PartialSurrenderOperation(
        SURRENDER_DATE,
        List.of(FIRST_FEATURE_ID, SECOND_FEATURE_ID),
        Map.of(FIRST_FEATURE_ID, partialSurrenderDetails, SECOND_FEATURE_ID, fullSurrenderDetails)
    );

    var result = operation.applyState(state);

    var expected = LicencePositionState.EMPTY
        .withBlock(keptBlockId, List.of())
        .withBlock(retainedFeatureId, List.of(CROPPED_SUBAREA, UNSCRIBED_SUBAREA))
        .withRelinquishedSubareas(retainedFeatureId, List.of(FIRST_SUBAREA));
    assertThat(result).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void applyState_whenSubareaLiesOffOnePartKeptButIsKeptOnAnother_thenOnlySubareasOffEveryPartAreRelinquished() {
    var firstRetainedFeatureId = UUID.randomUUID();
    var secondRetainedFeatureId = UUID.randomUUID();
    var state = LicencePositionState.EMPTY
        .withBlock(FIRST_FEATURE_ID, List.of(FIRST_SUBAREA, SECOND_SUBAREA));
    var surrenderDetails = new SurrenderDetails(
        BlockSurrenderType.PARTIAL_SURRENDER,
        null,
        List.of(),
        List.of(firstRetainedFeatureId, secondRetainedFeatureId),
        Map.of(
            firstRetainedFeatureId, List.of(
                SubareaSurrenderOutcome.relinquished(FIRST_SUBAREA),
                SubareaSurrenderOutcome.relinquished(SECOND_SUBAREA)
            ),
            secondRetainedFeatureId, List.of(
                SubareaSurrenderOutcome.relinquished(FIRST_SUBAREA),
                SubareaSurrenderOutcome.kept(SECOND_SUBAREA)
            )
        ),
        null
    );
    var operation = new PartialSurrenderOperation(
        SURRENDER_DATE,
        List.of(FIRST_FEATURE_ID),
        Map.of(FIRST_FEATURE_ID, surrenderDetails)
    );

    var result = operation.applyState(state);

    var expected = LicencePositionState.EMPTY
        .withBlock(firstRetainedFeatureId, List.of())
        .withBlock(secondRetainedFeatureId, List.of(SECOND_SUBAREA))
        .withRelinquishedSubareas(firstRetainedFeatureId, List.of(FIRST_SUBAREA));
    assertThat(result).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void applyState_whenBlockFullySurrendered_thenTheBlockAndAllItsSubareasAreEnded() {
    var state = LicencePositionState.EMPTY
        .withBlock(FIRST_FEATURE_ID, List.of(FIRST_SUBAREA))
        .withSubareaEquity(FIRST_FEATURE_ID, FIRST_SUBAREA, 1, new BigDecimal("100"))
        .withRelinquishedSubareas(FIRST_FEATURE_ID, List.of(SECOND_SUBAREA))
        .withSubareaEquity(FIRST_FEATURE_ID, SECOND_SUBAREA, 2, new BigDecimal("100"))
        .withBlock(SECOND_FEATURE_ID, List.of(THIRD_SUBAREA));
    var surrenderDetails = new SurrenderDetails(
        BlockSurrenderType.FULL_SURRENDER,
        null,
        List.of(FIRST_FEATURE_ID),
        List.of(),
        Map.of(FIRST_FEATURE_ID, List.of(SubareaSurrenderOutcome.relinquished(FIRST_SUBAREA))),
        null
    );
    var operation = new PartialSurrenderOperation(
        SURRENDER_DATE,
        List.of(FIRST_FEATURE_ID),
        Map.of(FIRST_FEATURE_ID, surrenderDetails)
    );

    var result = operation.applyState(state);

    var expected = LicencePositionState.EMPTY.withBlock(SECOND_FEATURE_ID, List.of(THIRD_SUBAREA));
    assertThat(result).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void applyState_whenSurrenderHasNotTakenEffect_thenUnchanged() {
    var state = LicencePositionState.EMPTY.withBlock(FIRST_FEATURE_ID, List.of(FIRST_SUBAREA));
    var operation = new PartialSurrenderOperation(
        SURRENDER_DATE,
        List.of(FIRST_FEATURE_ID),
        Map.of(FIRST_FEATURE_ID, surrenderDetails(BlockSurrenderType.PARTIAL_SURRENDER))
    );

    var result = operation.applyState(state);

    assertThat(result).usingRecursiveComparison().isEqualTo(state);
  }

  @Test
  void applyState_whenRetainedPartsMerged_thenTheMergedFeatureIsTheOneBlockKeptWithTheSubareas() {
    var mergedFeatureId = UUID.randomUUID();
    var state = LicencePositionState.EMPTY.withBlock(FIRST_FEATURE_ID, List.of(FIRST_SUBAREA, SECOND_SUBAREA));
    var operation = new PartialSurrenderOperation(
        SURRENDER_DATE,
        List.of(FIRST_FEATURE_ID),
        Map.of(FIRST_FEATURE_ID, mergedSurrenderDetails(mergedFeatureId, Map.of(mergedFeatureId, List.of(
            SubareaSurrenderOutcome.kept(FIRST_SUBAREA),
            SubareaSurrenderOutcome.cropped(SECOND_SUBAREA, CROPPED_SUBAREA)))))
    );

    var result = operation.applyState(state);

    var expected = LicencePositionState.EMPTY.withBlock(mergedFeatureId, List.of(FIRST_SUBAREA, CROPPED_SUBAREA));
    assertThat(result).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void applyState_whenSubareasHoldBeneficialInterests_thenSubareasKeptAndRelinquishedCarryThem() {
    var otherBlockId = UUID.randomUUID();
    var otherBlockSubarea = new SubareaDetails(UUID.randomUUID(), "Subarea D", "D");
    var fullySurrenderedBlockSubarea = new SubareaDetails(UUID.randomUUID(), "Subarea E", "E");
    var retainedFeatureId = UUID.randomUUID();

    var state = LicencePositionState.EMPTY
        .withBlock(FIRST_FEATURE_ID, List.of(FIRST_SUBAREA, SECOND_SUBAREA, THIRD_SUBAREA, UNSCRIBED_SUBAREA))
        .withBlock(SECOND_FEATURE_ID, List.of(fullySurrenderedBlockSubarea))
        .withBlock(otherBlockId, List.of(otherBlockSubarea))
        .withSubareaEquity(FIRST_FEATURE_ID, FIRST_SUBAREA, 1, new BigDecimal("100"))
        .withSubareaEquity(FIRST_FEATURE_ID, SECOND_SUBAREA, 2, new BigDecimal("60"))
        .withSubareaEquity(FIRST_FEATURE_ID, SECOND_SUBAREA, 3, new BigDecimal("40"))
        .withSubareaEquity(FIRST_FEATURE_ID, THIRD_SUBAREA, 4, new BigDecimal("100"))
        .withSubareaEquity(FIRST_FEATURE_ID, UNSCRIBED_SUBAREA, 5, new BigDecimal("100"))
        .withSubareaEquity(SECOND_FEATURE_ID, fullySurrenderedBlockSubarea, 6, new BigDecimal("100"))
        .withSubareaEquity(otherBlockId, otherBlockSubarea, 7, new BigDecimal("100"));

    var partialSurrenderDetails = new SurrenderDetails(
        BlockSurrenderType.PARTIAL_SURRENDER,
        null,
        List.of(),
        List.of(retainedFeatureId),
        Map.of(retainedFeatureId, List.of(
            SubareaSurrenderOutcome.relinquished(FIRST_SUBAREA),
            SubareaSurrenderOutcome.cropped(SECOND_SUBAREA, CROPPED_SUBAREA),
            SubareaSurrenderOutcome.kept(THIRD_SUBAREA),
            SubareaSurrenderOutcome.kept(UNSCRIBED_SUBAREA)
        )),
        null
    );
    var fullSurrenderDetails = new SurrenderDetails(
        BlockSurrenderType.FULL_SURRENDER,
        null,
        List.of(SECOND_FEATURE_ID),
        List.of(),
        Map.of(SECOND_FEATURE_ID, List.of(SubareaSurrenderOutcome.relinquished(fullySurrenderedBlockSubarea))),
        null
    );
    var operation = new PartialSurrenderOperation(
        SURRENDER_DATE,
        List.of(FIRST_FEATURE_ID, SECOND_FEATURE_ID),
        Map.of(FIRST_FEATURE_ID, partialSurrenderDetails, SECOND_FEATURE_ID, fullSurrenderDetails)
    );

    var result = operation.applyState(state);

    var expected = LicencePositionState.EMPTY
        .withBlock(otherBlockId, List.of(otherBlockSubarea))
        .withBlock(retainedFeatureId, List.of(CROPPED_SUBAREA, THIRD_SUBAREA, UNSCRIBED_SUBAREA))
        .withSubareaEquity(otherBlockId, otherBlockSubarea, 7, new BigDecimal("100"))
        .withSubareaEquity(retainedFeatureId, CROPPED_SUBAREA, 2, new BigDecimal("60"))
        .withSubareaEquity(retainedFeatureId, CROPPED_SUBAREA, 3, new BigDecimal("40"))
        .withSubareaEquity(retainedFeatureId, THIRD_SUBAREA, 4, new BigDecimal("100"))
        .withSubareaEquity(retainedFeatureId, UNSCRIBED_SUBAREA, 5, new BigDecimal("100"))
        .withRelinquishedSubareas(retainedFeatureId, List.of(FIRST_SUBAREA))
        .withSubareaEquity(retainedFeatureId, FIRST_SUBAREA, 1, new BigDecimal("100"));

    assertThat(result).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void applyState_whenSubareaCroppedOntoSeveralPartsKept_thenEachPartCarriesItsBeneficialInterests() {
    var secondCroppedSubarea = new SubareaDetails(UUID.randomUUID(), "Subarea B", "B");
    var state = LicencePositionState.EMPTY
        .withBlock(FIRST_FEATURE_ID, List.of(SECOND_SUBAREA))
        .withSubareaEquity(FIRST_FEATURE_ID, SECOND_SUBAREA, 1, new BigDecimal("70"))
        .withSubareaEquity(FIRST_FEATURE_ID, SECOND_SUBAREA, 2, new BigDecimal("30"));
    var surrenderDetails = new SurrenderDetails(
        BlockSurrenderType.PARTIAL_SURRENDER,
        null,
        List.of(SURRENDERED_PART_ID),
        List.of(FIRST_RETAINED_PART_ID, SECOND_RETAINED_PART_ID),
        Map.of(
            FIRST_RETAINED_PART_ID, List.of(SubareaSurrenderOutcome.cropped(SECOND_SUBAREA, CROPPED_SUBAREA)),
            SECOND_RETAINED_PART_ID, List.of(SubareaSurrenderOutcome.cropped(SECOND_SUBAREA, secondCroppedSubarea))
        ),
        null
    );
    var operation = new PartialSurrenderOperation(
        SURRENDER_DATE,
        List.of(FIRST_FEATURE_ID),
        Map.of(FIRST_FEATURE_ID, surrenderDetails)
    );

    var result = operation.applyState(state);

    var expected = LicencePositionState.EMPTY
        .withBlock(FIRST_RETAINED_PART_ID, List.of(CROPPED_SUBAREA))
        .withBlock(SECOND_RETAINED_PART_ID, List.of(secondCroppedSubarea))
        .withSubareaEquity(FIRST_RETAINED_PART_ID, CROPPED_SUBAREA, 1, new BigDecimal("70"))
        .withSubareaEquity(FIRST_RETAINED_PART_ID, CROPPED_SUBAREA, 2, new BigDecimal("30"))
        .withSubareaEquity(SECOND_RETAINED_PART_ID, secondCroppedSubarea, 1, new BigDecimal("70"))
        .withSubareaEquity(SECOND_RETAINED_PART_ID, secondCroppedSubarea, 2, new BigDecimal("30"));

    assertThat(result).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void applyState_whenRetainedPartsMerged_thenTheMergedFeatureCarriesTheBeneficialInterests() {
    var mergedFeatureId = UUID.randomUUID();
    var state = LicencePositionState.EMPTY
        .withBlock(FIRST_FEATURE_ID, List.of(FIRST_SUBAREA, SECOND_SUBAREA))
        .withSubareaEquity(FIRST_FEATURE_ID, FIRST_SUBAREA, 1, new BigDecimal("100"))
        .withSubareaEquity(FIRST_FEATURE_ID, SECOND_SUBAREA, 2, new BigDecimal("100"));
    var operation = new PartialSurrenderOperation(
        SURRENDER_DATE,
        List.of(FIRST_FEATURE_ID),
        Map.of(FIRST_FEATURE_ID, mergedSurrenderDetails(mergedFeatureId, Map.of(mergedFeatureId, List.of(
            SubareaSurrenderOutcome.kept(FIRST_SUBAREA),
            SubareaSurrenderOutcome.cropped(SECOND_SUBAREA, CROPPED_SUBAREA)))))
    );

    var result = operation.applyState(state);

    var expected = LicencePositionState.EMPTY
        .withBlock(mergedFeatureId, List.of(FIRST_SUBAREA, CROPPED_SUBAREA))
        .withSubareaEquity(mergedFeatureId, FIRST_SUBAREA, 1, new BigDecimal("100"))
        .withSubareaEquity(mergedFeatureId, CROPPED_SUBAREA, 2, new BigDecimal("100"));

    assertThat(result).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void applyState_whenSubareaHoldsNoBeneficialInterests_thenNoneCarriedForIt() {
    var retainedFeatureId = UUID.randomUUID();
    var state = LicencePositionState.EMPTY
        .withBlock(FIRST_FEATURE_ID, List.of(FIRST_SUBAREA, SECOND_SUBAREA))
        .withSubareaEquity(FIRST_FEATURE_ID, FIRST_SUBAREA, 1, new BigDecimal("100"));
    var surrenderDetails = new SurrenderDetails(
        BlockSurrenderType.PARTIAL_SURRENDER,
        null,
        List.of(),
        List.of(retainedFeatureId),
        Map.of(retainedFeatureId, List.of(
            SubareaSurrenderOutcome.kept(FIRST_SUBAREA),
            SubareaSurrenderOutcome.cropped(SECOND_SUBAREA, CROPPED_SUBAREA)
        )),
        null
    );
    var operation = new PartialSurrenderOperation(
        SURRENDER_DATE,
        List.of(FIRST_FEATURE_ID),
        Map.of(FIRST_FEATURE_ID, surrenderDetails)
    );

    var result = operation.applyState(state);

    var expected = LicencePositionState.EMPTY
        .withBlock(retainedFeatureId, List.of(FIRST_SUBAREA, CROPPED_SUBAREA))
        .withSubareaEquity(retainedFeatureId, FIRST_SUBAREA, 1, new BigDecimal("100"));

    assertThat(result).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void applyState_whenOnlyRelinquishedSubareasHoldBeneficialInterests_thenTheyKeepThemUnderThePartKept() {
    var retainedFeatureId = UUID.randomUUID();
    var state = LicencePositionState.EMPTY
        .withBlock(FIRST_FEATURE_ID, List.of(FIRST_SUBAREA, SECOND_SUBAREA))
        .withSubareaEquity(FIRST_FEATURE_ID, FIRST_SUBAREA, 1, new BigDecimal("100"));
    var surrenderDetails = new SurrenderDetails(
        BlockSurrenderType.PARTIAL_SURRENDER,
        null,
        List.of(),
        List.of(retainedFeatureId),
        Map.of(retainedFeatureId, List.of(
            SubareaSurrenderOutcome.relinquished(FIRST_SUBAREA),
            SubareaSurrenderOutcome.kept(SECOND_SUBAREA)
        )),
        null
    );
    var operation = new PartialSurrenderOperation(
        SURRENDER_DATE,
        List.of(FIRST_FEATURE_ID),
        Map.of(FIRST_FEATURE_ID, surrenderDetails)
    );

    var result = operation.applyState(state);

    var expected = LicencePositionState.EMPTY
        .withBlock(retainedFeatureId, List.of(SECOND_SUBAREA))
        .withRelinquishedSubareas(retainedFeatureId, List.of(FIRST_SUBAREA))
        .withSubareaEquity(retainedFeatureId, FIRST_SUBAREA, 1, new BigDecimal("100"));

    assertThat(result).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void applyState_whenPartKeptSurrenderedAgain_thenSubareasRelinquishedEarlierKeepTheirBeneficialInterests() {
    var firstRetainedFeatureId = UUID.randomUUID();
    var secondRetainedFeatureId = UUID.randomUUID();
    var state = LicencePositionState.EMPTY
        .withBlock(FIRST_FEATURE_ID, List.of(FIRST_SUBAREA, SECOND_SUBAREA))
        .withSubareaEquity(FIRST_FEATURE_ID, FIRST_SUBAREA, 1, new BigDecimal("100"))
        .withSubareaEquity(FIRST_FEATURE_ID, SECOND_SUBAREA, 2, new BigDecimal("100"));
    var firstSurrender = new PartialSurrenderOperation(
        SURRENDER_DATE,
        List.of(FIRST_FEATURE_ID),
        Map.of(FIRST_FEATURE_ID, new SurrenderDetails(
            BlockSurrenderType.PARTIAL_SURRENDER,
            null,
            List.of(),
            List.of(firstRetainedFeatureId),
            Map.of(firstRetainedFeatureId, List.of(
                SubareaSurrenderOutcome.relinquished(FIRST_SUBAREA),
                SubareaSurrenderOutcome.kept(SECOND_SUBAREA)
            )),
            null
        ))
    );
    var secondSurrender = new PartialSurrenderOperation(
        SURRENDER_DATE,
        List.of(firstRetainedFeatureId),
        Map.of(firstRetainedFeatureId, new SurrenderDetails(
            BlockSurrenderType.PARTIAL_SURRENDER,
            null,
            List.of(),
            List.of(secondRetainedFeatureId),
            Map.of(secondRetainedFeatureId, List.of(SubareaSurrenderOutcome.relinquished(SECOND_SUBAREA))),
            null
        ))
    );

    var result = secondSurrender.applyState(firstSurrender.applyState(state));

    var expected = LicencePositionState.EMPTY
        .withBlock(secondRetainedFeatureId, List.of())
        .withRelinquishedSubareas(firstRetainedFeatureId, List.of(FIRST_SUBAREA))
        .withSubareaEquity(firstRetainedFeatureId, FIRST_SUBAREA, 1, new BigDecimal("100"))
        .withRelinquishedSubareas(secondRetainedFeatureId, List.of(SECOND_SUBAREA))
        .withSubareaEquity(secondRetainedFeatureId, SECOND_SUBAREA, 2, new BigDecimal("100"));
    assertThat(result).usingRecursiveComparison().isEqualTo(expected);
  }

  @ParameterizedTest
  @MethodSource("surrenderDetailsAndTheirOutputRetainedFeatureIds")
  void outputRetainedFeatureIds(SurrenderDetails surrenderDetails, List<UUID> expectedOutputRetainedFeatureIds) {
    assertThat(surrenderDetails.outputRetainedFeatureIds()).isEqualTo(expectedOutputRetainedFeatureIds);
  }

  private static Stream<Arguments> surrenderDetailsAndTheirOutputRetainedFeatureIds() {
    var mergedFeatureId = UUID.randomUUID();
    return Stream.of(
        Arguments.of(mergedSurrenderDetails(mergedFeatureId, Map.of()), List.of(mergedFeatureId)),
        Arguments.of(
            new SurrenderDetails(
                BlockSurrenderType.PARTIAL_SURRENDER,
                COMMAND_JOURNEY_ID,
                List.of(SURRENDERED_PART_ID),
                List.of(FIRST_RETAINED_PART_ID)
            ),
            List.of(FIRST_RETAINED_PART_ID)
        ),
        Arguments.of(surrenderDetails(BlockSurrenderType.FULL_SURRENDER), List.of())
    );
  }

  @Test
  void mergedRetainedSourceFeatureIds_thenThePartsOfOnlyTheBlocksWhoseRetainedPartsWereMerged() {
    var unmergedDetails = new SurrenderDetails(
        BlockSurrenderType.PARTIAL_SURRENDER, COMMAND_JOURNEY_ID, List.of(), List.of(UUID.randomUUID()));
    var operation = new PartialSurrenderOperation(
        SURRENDER_DATE,
        List.of(FIRST_FEATURE_ID, SECOND_FEATURE_ID),
        Map.of(
            FIRST_FEATURE_ID, mergedSurrenderDetails(UUID.randomUUID(), Map.of()),
            SECOND_FEATURE_ID, unmergedDetails
        )
    );

    var result = operation.mergedRetainedSourceFeatureIds();

    assertThat(result).containsExactlyInAnyOrder(FIRST_RETAINED_PART_ID, SECOND_RETAINED_PART_ID);
  }

  @Test
  void createdFeatureIds_whenRetainedPartsMerged_thenTheMergedFeatureRatherThanTheParts() {
    var mergedFeatureId = UUID.randomUUID();
    var operation = new PartialSurrenderOperation(
        SURRENDER_DATE,
        List.of(FIRST_FEATURE_ID),
        Map.of(FIRST_FEATURE_ID, mergedSurrenderDetails(mergedFeatureId, Map.of()))
    );

    var result = operation.createdFeatureIds();

    assertThat(result).containsExactlyInAnyOrder(SURRENDERED_PART_ID, mergedFeatureId);
  }

  @Test
  void doInputsMatchPreviousStateOutputs_whenSurrenderedBlocksAndOutcomeSubareasHeld_thenTrue() {
    var state = LicencePositionState.EMPTY
        .withBlock(FIRST_FEATURE_ID, List.of(FIRST_SUBAREA, SECOND_SUBAREA))
        .withBlock(SECOND_FEATURE_ID, List.of());

    var result = surrenderCroppingSecondSubarea().doInputsMatchPreviousStateOutputs(state);

    assertThat(result).isTrue();
  }

  @Test
  void doInputsMatchPreviousStateOutputs_whenOutcomeSubareaNotHeld_thenFalse() {
    var state = LicencePositionState.EMPTY
        .withBlock(FIRST_FEATURE_ID, List.of(FIRST_SUBAREA, CROPPED_SUBAREA))
        .withBlock(SECOND_FEATURE_ID, List.of());

    var result = surrenderCroppingSecondSubarea().doInputsMatchPreviousStateOutputs(state);

    assertThat(result).isFalse();
  }

  @Test
  void createdFeatureIds_thenThePartsSplitFromTheBlocksAndTheSubareasCroppedToThem() {
    var result = surrenderOfAPartAndAWholeBlock().createdFeatureIds();

    assertThat(result).containsExactlyInAnyOrder(
        SURRENDERED_PART_ID,
        FIRST_RETAINED_PART_ID,
        SECOND_RETAINED_PART_ID,
        CROPPED_SUBAREA.featureId()
    );
  }

  @Test
  void endedFeatureIds_thenTheBlocksAndPartsGivenUpAndTheSubareasNotKeptOnAnyPart() {
    var result = surrenderOfAPartAndAWholeBlock().endedFeatureIds();

    assertThat(result).containsExactlyInAnyOrder(
        FIRST_FEATURE_ID,
        SECOND_FEATURE_ID,
        SURRENDERED_PART_ID,
        SECOND_SUBAREA.featureId(),
        THIRD_SUBAREA.featureId()
    );
  }

  @Test
  void outputRetainedFeatureIds_whenBlocksMergedUnmergedAndFullySurrendered_thenTheFeaturesKeptOfEachBlock() {
    var mergedFeatureId = UUID.randomUUID();
    var unmergedRetainedPartId = UUID.randomUUID();
    var fullySurrenderedBlockId = UUID.randomUUID();
    var operation = new PartialSurrenderOperation(
        SURRENDER_DATE,
        List.of(FIRST_FEATURE_ID, SECOND_FEATURE_ID, fullySurrenderedBlockId),
        Map.of(
            FIRST_FEATURE_ID, mergedSurrenderDetails(mergedFeatureId, Map.of()),
            SECOND_FEATURE_ID, new SurrenderDetails(
                BlockSurrenderType.PARTIAL_SURRENDER, null, List.of(), List.of(unmergedRetainedPartId)),
            fullySurrenderedBlockId, new SurrenderDetails(
                BlockSurrenderType.FULL_SURRENDER, null, List.of(fullySurrenderedBlockId))
        )
    );

    var result = operation.outputRetainedFeatureIds();

    assertThat(result).containsExactlyInAnyOrder(mergedFeatureId, unmergedRetainedPartId);
  }

  @ParameterizedTest
  @MethodSource("blockSurrendersAndTheirOutcomes")
  void getBlockRows_whenBlockSurrenderIsInAState_thenOutcomesDescribeIt(
      @Nullable SurrenderDetails surrenderDetails,
      List<String> expectedOutcomes
  ) {
    var operation = new PartialSurrenderOperation(
        SURRENDER_DATE,
        List.of(FIRST_FEATURE_ID),
        surrenderDetails == null ? Map.of() : Map.of(FIRST_FEATURE_ID, surrenderDetails)
    );

    var result = operation.getBlockRows(BLOCK_ROW_FEATURES_BY_ID);

    assertThat(result).containsExactly(
        new PartialSurrenderChangeView.BlockRow("Block 21/5 (219.10\u00A0km²)", expectedOutcomes));
  }

  private static Stream<Arguments> blockSurrendersAndTheirOutcomes() {
    return Stream.of(
        Arguments.of(null, List.of("Not available")),
        Arguments.of(
            new SurrenderDetails(BlockSurrenderType.FULL_SURRENDER, null, List.of(FIRST_FEATURE_ID)),
            List.of("Full surrender")
        ),
        // A partial surrender in progress
        Arguments.of(
            surrenderDetails(BlockSurrenderType.PARTIAL_SURRENDER),
            List.of("Partial surrender")
        ),
        // A completed partial surrender
        Arguments.of(
            mergedSurrenderDetails(MERGED_RETAINED_FEATURE_ID, Map.of()),
            List.of("Block 21/5c retained (164.20\u00A0km²)", "54.90\u00A0km² surrendered")
        )
    );
  }

  @Test
  void getBlockRows_whenARetainedFeatureIsNotResolved_thenUnknownBlockAndNoAreaSurrendered() {
    var operation = new PartialSurrenderOperation(
        SURRENDER_DATE,
        List.of(FIRST_FEATURE_ID),
        Map.of(FIRST_FEATURE_ID, new SurrenderDetails(
            BlockSurrenderType.PARTIAL_SURRENDER, null, List.of(), List.of(UUID.randomUUID())))
    );

    var result = operation.getBlockRows(BLOCK_ROW_FEATURES_BY_ID);

    assertThat(result).containsExactly(new PartialSurrenderChangeView.BlockRow(
        "Block 21/5 (219.10\u00A0km²)",
        List.of("Unknown block retained")
    ));
  }

  @Test
  void getBlockRows_whenARetainedFeatureHasNoArea_thenLabelledWithoutAreaAndNoAreaSurrendered() {
    var operation = new PartialSurrenderOperation(
        SURRENDER_DATE,
        List.of(FIRST_FEATURE_ID),
        Map.of(FIRST_FEATURE_ID, new SurrenderDetails(
            BlockSurrenderType.PARTIAL_SURRENDER, null, List.of(), List.of(FIRST_RETAINED_PART_ID)))
    );
    var featuresById = Map.of(
        FIRST_FEATURE_ID, FeatureSummaryTestUtil.featureSummary("21/5", new BigDecimal("219100000")),
        FIRST_RETAINED_PART_ID, FeatureSummaryTestUtil.featureSummary("21/5a", null)
    );

    var result = operation.getBlockRows(featuresById);

    assertThat(result).containsExactly(new PartialSurrenderChangeView.BlockRow(
        "Block 21/5 (219.10\u00A0km²)",
        List.of("Block 21/5a retained")
    ));
  }

  @Test
  void getChangeView_whenSurrenderTakesEffect_thenLicenceAreaBeforeSurrenderedAndAfter() {
    var operation = new PartialSurrenderOperation(
        SURRENDER_DATE,
        List.of(FIRST_FEATURE_ID, SECOND_FEATURE_ID),
        Map.of(
            FIRST_FEATURE_ID, new SurrenderDetails(
                BlockSurrenderType.PARTIAL_SURRENDER, null, List.of(), List.of(FIRST_RETAINED_PART_ID)),
            SECOND_FEATURE_ID, new SurrenderDetails(
                BlockSurrenderType.FULL_SURRENDER, null, List.of(SECOND_FEATURE_ID))
        )
    );
    var featuresById = Map.of(
        FIRST_FEATURE_ID, FeatureSummaryTestUtil.featureSummary("21/5", new BigDecimal("219100000")),
        SECOND_FEATURE_ID, FeatureSummaryTestUtil.featureSummary("21/6", new BigDecimal("219100000")),
        FIRST_RETAINED_PART_ID, FeatureSummaryTestUtil.featureSummary("21/5a", new BigDecimal("164200000"))
    );
    var previousState = LicencePositionState.EMPTY
        .withBlock(FIRST_FEATURE_ID, List.of())
        .withBlock(SECOND_FEATURE_ID, List.of());

    var result = operation.getChangeView(
        positionChange(operation),
        previousState,
        null,
        new LicencePositionChangeViewContext(Map.of(), featuresById),
        ChangeViewUrls.none()
    );

    var expected = new PartialSurrenderChangeView(
        "1 August 2026",
        List.of(
            new PartialSurrenderChangeView.BlockRow(
                "Block 21/5 (219.10\u00A0km²)",
                List.of("Block 21/5a retained (164.20\u00A0km²)", "54.90\u00A0km² surrendered")),
            new PartialSurrenderChangeView.BlockRow("Block 21/6 (219.10\u00A0km²)", List.of("Full surrender"))
        ),
        new PartialSurrenderChangeView.LicenceAreaRows("438.20\u00A0km²", "274.00\u00A0km² (63%)", "164.20\u00A0km²"),
        null,
        ChangeViewUrls.none()
    );
    assertThat(result).isEqualTo(expected);
  }

  @Test
  void getChangeView_whenSurrenderHasNotTakenEffect_thenNoLicenceAreaRows() {
    var operation = new PartialSurrenderOperation(
        SURRENDER_DATE,
        List.of(FIRST_FEATURE_ID),
        Map.of(FIRST_FEATURE_ID, surrenderDetails(BlockSurrenderType.PARTIAL_SURRENDER))
    );

    var result = operation.getChangeView(
        positionChange(operation),
        LicencePositionState.EMPTY.withBlock(FIRST_FEATURE_ID, List.of()),
        null,
        new LicencePositionChangeViewContext(Map.of(), BLOCK_ROW_FEATURES_BY_ID),
        ChangeViewUrls.none()
    );

    var expected = new PartialSurrenderChangeView(
        "1 August 2026",
        List.of(new PartialSurrenderChangeView.BlockRow("Block 21/5 (219.10\u00A0km²)", List.of("Partial surrender"))),
        null,
        null,
        ChangeViewUrls.none()
    );
    assertThat(result).isEqualTo(expected);
  }

  @Test
  void getChangeView_whenABlockAreaIsUnknown_thenNoLicenceAreaRows() {
    var operation = new PartialSurrenderOperation(
        SURRENDER_DATE,
        List.of(FIRST_FEATURE_ID),
        Map.of(
            FIRST_FEATURE_ID,
            new SurrenderDetails(BlockSurrenderType.FULL_SURRENDER, null, List.of(FIRST_FEATURE_ID))
        )
    );
    var previousState = LicencePositionState.EMPTY
        .withBlock(FIRST_FEATURE_ID, List.of())
        .withBlock(SECOND_FEATURE_ID, List.of());

    var result = operation.getChangeView(
        positionChange(operation),
        previousState,
        null,
        new LicencePositionChangeViewContext(Map.of(), BLOCK_ROW_FEATURES_BY_ID),
        ChangeViewUrls.none()
    );

    var expected = new PartialSurrenderChangeView(
        "1 August 2026",
        List.of(new PartialSurrenderChangeView.BlockRow("Block 21/5 (219.10\u00A0km²)", List.of("Full surrender"))),
        null,
        null,
        ChangeViewUrls.none()
    );
    assertThat(result).isEqualTo(expected);
  }

  private static PositionChange positionChange(PartialSurrenderOperation operation) {
    return new PositionChange(UUID.randomUUID().toString(), 1, null, List.of(operation));
  }

  private static SurrenderDetails mergedSurrenderDetails(
      UUID mergedFeatureId,
      Map<UUID, List<SubareaSurrenderOutcome>> retainedFeatureIdToSubareas
  ) {
    return new SurrenderDetails(
        BlockSurrenderType.PARTIAL_SURRENDER,
        COMMAND_JOURNEY_ID,
        List.of(SURRENDERED_PART_ID),
        List.of(FIRST_RETAINED_PART_ID, SECOND_RETAINED_PART_ID),
        retainedFeatureIdToSubareas,
        mergedFeatureId
    );
  }

  private static PartialSurrenderOperation surrenderOfAPartAndAWholeBlock() {
    var partialSurrenderDetails = new SurrenderDetails(
        BlockSurrenderType.PARTIAL_SURRENDER,
        null,
        List.of(SURRENDERED_PART_ID),
        List.of(FIRST_RETAINED_PART_ID, SECOND_RETAINED_PART_ID),
        Map.of(
            FIRST_RETAINED_PART_ID, List.of(
                SubareaSurrenderOutcome.kept(FIRST_SUBAREA),
                SubareaSurrenderOutcome.cropped(SECOND_SUBAREA, CROPPED_SUBAREA),
                SubareaSurrenderOutcome.kept(UNSCRIBED_SUBAREA)
            ),
            SECOND_RETAINED_PART_ID, List.of(
                SubareaSurrenderOutcome.relinquished(FIRST_SUBAREA),
                SubareaSurrenderOutcome.relinquished(SECOND_SUBAREA),
                SubareaSurrenderOutcome.relinquished(UNSCRIBED_SUBAREA)
            )
        ),
        null
    );
    var fullSurrenderDetails = new SurrenderDetails(
        BlockSurrenderType.FULL_SURRENDER,
        null,
        List.of(SECOND_FEATURE_ID),
        List.of(),
        Map.of(SECOND_FEATURE_ID, List.of(SubareaSurrenderOutcome.relinquished(THIRD_SUBAREA))),
        null
    );
    return new PartialSurrenderOperation(
        SURRENDER_DATE,
        List.of(FIRST_FEATURE_ID, SECOND_FEATURE_ID),
        Map.of(FIRST_FEATURE_ID, partialSurrenderDetails, SECOND_FEATURE_ID, fullSurrenderDetails)
    );
  }

  private static PartialSurrenderOperation surrenderCroppingSecondSubarea() {
    var retainedFeatureId = UUID.randomUUID();
    var surrenderDetails = new SurrenderDetails(
        BlockSurrenderType.PARTIAL_SURRENDER,
        COMMAND_JOURNEY_ID,
        List.of(),
        List.of(retainedFeatureId),
        Map.of(retainedFeatureId, List.of(
            SubareaSurrenderOutcome.relinquished(FIRST_SUBAREA),
            SubareaSurrenderOutcome.cropped(SECOND_SUBAREA, CROPPED_SUBAREA))),
        null
    );
    return new PartialSurrenderOperation(
        SURRENDER_DATE,
        List.of(FIRST_FEATURE_ID, SECOND_FEATURE_ID),
        Map.of(FIRST_FEATURE_ID, surrenderDetails)
    );
  }
}
