package uk.co.nstauthority.licensingmanagementservice.licence.operation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Named.named;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.databind.json.JsonMapper;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrectionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.SubareaOption;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareatransferequity.LicencePositionSubareaTransferEquityController;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.validation.PositionValidationContextTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.validation.PositionValidationError;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.validation.SubareaEquityPositionRule;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChangeViewContext;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.util.ChangeUrlTarget;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.util.PositionChangeUrlContext;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.LicencePositionState;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.PositionChange;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.PositionChangeTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.ChangeViewUrls;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.SubareaTransferEquityChangeView;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.TransferEquityChangeHoldingView;
import uk.co.nstauthority.licensingmanagementservice.licence.position.feature.FeatureSummary;
import uk.co.nstauthority.licensingmanagementservice.licence.position.feature.FeatureTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.LicencePositionChangeType;
import uk.co.nstauthority.licensingmanagementservice.licence.transaction.TransactionValidationScope;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

class SubareaTransferEquityOperationTest {

  private static final UUID BLOCK_FEATURE_ID = UUID.randomUUID();
  private static final SubareaDetails SUBAREA = new SubareaDetails(UUID.randomUUID(), "Subarea A", "A");
  private static final SubareaDetails OTHER_SUBAREA = new SubareaDetails(UUID.randomUUID(), "Subarea B", "B");
  private static final int TRANSFER_FROM = 1;
  private static final int TRANSFER_TO = 2;

  @ParameterizedTest
  @MethodSource("transfers")
  void applyState_whenTransferring_thenMovesEquityWithinTheSubareaOnly(
      BigDecimal equity,
      Boolean retainBeneficialInterest,
      Map<Integer, BigDecimal> expectedSubareaEquity
  ) {
    var state = LicencePositionState.EMPTY
        .withSubareaEquity(BLOCK_FEATURE_ID, SUBAREA, Map.of(TRANSFER_FROM, new BigDecimal("60.5"), TRANSFER_TO, new BigDecimal("39.5")))
        .withSubareaEquity(BLOCK_FEATURE_ID, OTHER_SUBAREA, Map.of(TRANSFER_FROM, new BigDecimal("100")));
    var operation = operation(equity, retainBeneficialInterest);

    var result = operation.applyState(state);

    var expected = LicencePositionState.EMPTY
        .withSubareaEquity(BLOCK_FEATURE_ID, SUBAREA, expectedSubareaEquity)
        .withSubareaEquity(BLOCK_FEATURE_ID, OTHER_SUBAREA, Map.of(TRANSFER_FROM, new BigDecimal("100")));
    assertThat(result).isEqualTo(expected);
  }

  @Test
  void applyState_whenTransfereeHoldsNoEquity_thenAddsTransferee() {
    var state = LicencePositionState.EMPTY
        .withSubareaEquity(BLOCK_FEATURE_ID, SUBAREA, Map.of(TRANSFER_FROM, new BigDecimal("100")));
    var operation = operation(new BigDecimal("25"), null);

    var result = operation.applyState(state);

    var expected = LicencePositionState.EMPTY.withSubareaEquity(
        BLOCK_FEATURE_ID,
        SUBAREA,
        Map.of(TRANSFER_FROM, new BigDecimal("75"), TRANSFER_TO, new BigDecimal("25"))
    );
    assertThat(result).isEqualTo(expected);
  }

  @ParameterizedTest
  @EnumSource(value = LicenceType.class, names = {"SEAWARD_PRODUCTION", "LANDWARD_PRODUCTION"})
  void validate_whenProductionLicence_thenReturnsNoError(LicenceType licenceType) {
    var context = PositionValidationContextTestUtil.newBuilder()
        .withLicenceType(licenceType)
        .build();

    var result = operation(new BigDecimal("60"), null).validate(context);

    assertThat(result).isNull();
  }

  @ParameterizedTest
  @EnumSource(
      value = LicenceType.class,
      names = {"SEAWARD_PRODUCTION", "LANDWARD_PRODUCTION"},
      mode = EnumSource.Mode.EXCLUDE
  )
  void validate_whenNotProductionLicence_thenReturnsProductionOnlyError(LicenceType licenceType) {
    var context = PositionValidationContextTestUtil.newBuilder()
        .withLicenceType(licenceType)
        .build();

    var result = operation(BigDecimal.TEN, null).validate(context);

    var expected = PositionValidationError.forPosition(context, SubareaEquityPositionRule.PRODUCTION_LICENCE_ONLY);
    assertThat(result).isEqualTo(expected);
  }

  @ParameterizedTest
  @MethodSource("transferAmounts")
  void hasEnoughEquityToTransfer_whenTransferorHoldsEquityInTheSubarea_thenComparesTheTransferAgainstIt(
      BigDecimal equity,
      boolean expected
  ) {
    var state = LicencePositionState.EMPTY
        .withSubareaEquity(BLOCK_FEATURE_ID, SUBAREA, Map.of(TRANSFER_FROM, new BigDecimal("60")));

    var result = operation(equity, null).hasEnoughEquityToTransfer(state);

    assertThat(result).isEqualTo(expected);
  }

  @Test
  void hasEnoughEquityToTransfer_whenTransferorOnlyHoldsEnoughInAnotherSubarea_thenFalse() {
    var state = LicencePositionState.EMPTY
        .withSubareaEquity(BLOCK_FEATURE_ID, SUBAREA, Map.of(TRANSFER_FROM, new BigDecimal("10")))
        .withSubareaEquity(BLOCK_FEATURE_ID, OTHER_SUBAREA, Map.of(TRANSFER_FROM, new BigDecimal("100")));

    var result = operation(new BigDecimal("10.5"), null).hasEnoughEquityToTransfer(state);

    assertThat(result).isFalse();
  }

  @ParameterizedTest
  @MethodSource("allEquityTransferAmounts")
  void transfersAllEquity_whenTransferorHoldsEquityInTheSubarea_thenComparesTheTransferAgainstIt(
      BigDecimal equity,
      boolean expected
  ) {
    var state = LicencePositionState.EMPTY
        .withSubareaEquity(BLOCK_FEATURE_ID, SUBAREA, Map.of(TRANSFER_FROM, new BigDecimal("60")));

    var result = operation(equity, null).transfersAllEquity(state);

    assertThat(result).isEqualTo(expected);
  }

  @Test
  void getChangeView() {
    var previousState = LicencePositionState.EMPTY
        .withSubareaEquity(BLOCK_FEATURE_ID, SUBAREA, Map.of(TRANSFER_FROM, new BigDecimal("60"), TRANSFER_TO, new BigDecimal("40")));
    var operation = operation(new BigDecimal("15"), null);
    var change = new PositionChange("change-id", 1, "ADD", List.of(operation));
    var context = new LicencePositionChangeViewContext(
        Map.of(TRANSFER_FROM, "Org one", TRANSFER_TO, "Org two"),
        Map.of(BLOCK_FEATURE_ID, new FeatureSummary(27700, "30/1", BigDecimal.ONE, "30", "1"))
    );

    var result = operation.getChangeView(change, previousState, null, context, ChangeViewUrls.none());

    var expected = new SubareaTransferEquityChangeView(
        "Block 30/1 - A",
        List.of(new TransferEquityChangeHoldingView(
            "Org one",
            new BigDecimal("60"),
            new BigDecimal("45"),
            "Org two",
            new BigDecimal("40"),
            new BigDecimal("55"),
            new BigDecimal("15"),
            null
        )),
        "ADD",
        ChangeViewUrls.none()
    );
    assertThat(result).isEqualTo(expected);
  }

  @Test
  void serialise_whenReadBack_thenEqualsOriginal() throws Exception {
    var objectMapper = JsonMapper.builder().build();
    var operation = operation(new BigDecimal("33.3333333333"), true);

    var json = objectMapper.writeValueAsString(operation);
    var result = objectMapper.readValue(json, LicenceOperation.class);

    assertThat(result).isEqualTo(operation);
  }

  @Test
  void getOperationUrls_whenChangeAddedInCorrection_thenCorrectsOnTheSubareasTransferSummary() {
    var target = new ChangeUrlTarget(
        PositionChangeUrlContext.forExecutedPosition(
            LicenceCorrectionTestUtil.newBuilder().build(),
            LicencePositionTestUtil.newBuilder().build(),
            null
        ),
        PositionChangeTestUtil.newBuilder().withChangeType(LicencePositionChangeType.ADD_CHANGE).build()
    );
    var subareaOption = new SubareaOption(FeatureTestUtil.builder().withId(BLOCK_FEATURE_ID).build(), SUBAREA);

    var result = operation(BigDecimal.TEN, null).getOperationUrls().correct(target);

    assertThat(result).isEqualTo(ReverseRouter.route(on(LicencePositionSubareaTransferEquityController.class)
        .renderSummaryForPosition(target.correctionPosition(), subareaOption)));
  }

  @Test
  void transactionValidationScope() {
    assertThat(operation(BigDecimal.ONE, null).transactionValidationScope())
        .isEqualTo(TransactionValidationScope.PER_SUBAREA);
  }

  private static SubareaTransferEquityOperation operation(BigDecimal equity, Boolean retainBeneficialInterest) {
    return LicenceOperation.newSubareaTransferEquityOperation()
        .withBlockFeatureId(BLOCK_FEATURE_ID)
        .withSubarea(SUBAREA)
        .withTransferFrom(TRANSFER_FROM)
        .withTransferTo(TRANSFER_TO)
        .withEquity(equity)
        .withRetainBeneficialInterest(retainBeneficialInterest)
        .build();
  }

  private static Stream<Arguments> transfers() {
    return Stream.of(
        Arguments.of(
            named("part of the transferor's equity", new BigDecimal("10.50")),
            null,
            Map.of(TRANSFER_FROM, new BigDecimal("50"), TRANSFER_TO, new BigDecimal("50"))
        ),
        Arguments.of(
            named("all of the transferor's equity, not retaining", new BigDecimal("60.5")),
            false,
            Map.of(TRANSFER_TO, new BigDecimal("100"))
        ),
        Arguments.of(
            named("all of the transferor's equity, retaining", new BigDecimal("60.5")),
            true,
            Map.of(TRANSFER_FROM, new BigDecimal("0"), TRANSFER_TO, new BigDecimal("100"))
        ),
        Arguments.of(
            named("more than the transferor holds", new BigDecimal("70")),
            null,
            Map.of(TRANSFER_TO, new BigDecimal("100"))
        )
    );
  }

  private static Stream<Arguments> transferAmounts() {
    return Stream.of(
        Arguments.of(named("less than the transferor holds", new BigDecimal("59.5")), true),
        Arguments.of(named("all the transferor holds", new BigDecimal("60.00")), true),
        Arguments.of(named("more than the transferor holds", new BigDecimal("60.5")), false)
    );
  }

  private static Stream<Arguments> allEquityTransferAmounts() {
    return Stream.of(
        Arguments.of(named("less than the transferor holds", new BigDecimal("59.5")), false),
        Arguments.of(named("all the transferor holds", new BigDecimal("60.00")), true)
    );
  }
}
