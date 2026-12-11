package uk.co.nstauthority.licensingmanagementservice.licence.position.change.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;
import static org.assertj.core.api.Assertions.tuple;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Month;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrection;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrectionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionPosition;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.action.ChangeActionController;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.partialsurrender.blocksurrendertype.BlockSurrenderType;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.partialsurrender.reviewandsubmit.PartialSurrenderReviewAndSubmitController;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.partialsurrender.tasklist.PartialSurrenderTaskListController;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.setequity.LicencePositionSetEquityController;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subarea.review.SubareaChangeReviewController;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareaequity.LicencePositionSubareaSetEquityController;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.transferequity.LicencePositionTransferEquityController;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.changeorder.CorrectChangeOrderController;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.correctchangetypeposition.CorrectPositionChangeTypeController;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenceOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.PartialSurrenderOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.PartialSurrenderOperation.SurrenderDetails;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SetEquityOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaDetails;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaSetEquityOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.TransferEquityOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChange;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChangeTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.ChronologicalPosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.ChronologicalPositionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.PositionChange;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.PositionChangeTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.AdministratorChangeView;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.ChangeViewUrls;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.LicencePositionChangeView;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.LicenseeChangeView;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.PartialSurrenderChangeView;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.SetEquityChangeView;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.SetEquityRow;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.SubareaChangeView;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.SubareaEquityChangeView;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.TransferEquityChangeHoldingView;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.TransferEquityChangeView;
import uk.co.nstauthority.licensingmanagementservice.licence.position.feature.FeatureSummary;
import uk.co.nstauthority.licensingmanagementservice.licence.position.feature.FeatureSummaryTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.LicencePositionChangeType;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

class LicencePositionChangeViewResolverTest {

  private static final int JOINING_ID = 100;
  private static final int WITHDRAWING_ID = 200;
  private static final String JOINING_NAME = "Joining Org Ltd";
  private static final String WITHDRAWING_NAME = "Withdrawing Org Ltd";
  private static final UUID FIRST_FEATURE_ID = UUID.randomUUID();
  private static final UUID SECOND_FEATURE_ID = UUID.randomUUID();
  private static final Map<UUID, FeatureSummary> FEATURES_BY_ID = Map.of(
      FIRST_FEATURE_ID, FeatureSummaryTestUtil.featureSummary("30/1a", new BigDecimal("100000000")),
      SECOND_FEATURE_ID, FeatureSummaryTestUtil.featureSummary("30/2", new BigDecimal("200000000")));

  private static final UUID SET_EQUITY_POSITION_ID = UUID.randomUUID();
  private static final int SET_EQUITY_ORG_ID = 300;
  private static final String SET_EQUITY_ORG_NAME = "Set Equity Org Ltd";
  private static final int TRANSFER_FROM_ID = 500;
  private static final int TRANSFER_TO_ID = 600;
  private static final String TRANSFER_FROM_NAME = "Transfer From Org Ltd";
  private static final String TRANSFER_TO_NAME = "Transfer To Org Ltd";
  private static final SubareaDetails SUBAREA_A = new SubareaDetails(UUID.randomUUID(), "Subarea A", "A");
  private static final String SUBAREA_KEY = subareaSetEquityOperation(SET_EQUITY_ORG_ID, BigDecimal.TEN).subareaKey();
  private static final String SUBAREA_LABEL = "Block 30/1a - Subarea A";
  private static final String SHORT_SUBAREA_LABEL = "Block 30/1a - A";

  private static final LicenceCorrection CORRECTION = LicenceCorrectionTestUtil.newBuilder().build();
  private static final LicencePosition LICENCE_POSITION = LicencePositionTestUtil.newBuilder().build();
  private static final LicencePositionStagedPayload POSITION_STAGED_PAYLOAD =
      LicencePositionStagedPayloadTestUtil.newBuilder().build();

  @Test
  void getChangeViews_filtersChangesNotOnCurrentPosition() {
    var currentLicencePosition = LicencePositionTestUtil.newBuilder().withPositionOrder(2).build();
    var previousLicencePosition = LicencePositionTestUtil.newBuilder().withPositionOrder(1).build();

    var previousChronologicalPosition = ChronologicalPositionTestUtil.live(
        previousLicencePosition,
        LicenceOperation.newAdministratorChange().withOperator(JOINING_ID).build()
    );
    var currentChronologicalPosition = ChronologicalPositionTestUtil.live(currentLicencePosition);

    var chronologicalPositions = List.of(previousChronologicalPosition, currentChronologicalPosition);
    var result = LicencePositionChangeViewResolver.getChangeViews(
        currentLicencePosition.getId(),
        chronologicalPositions,
        LicencePositionStateResolver.resolve(chronologicalPositions),
        Map.of(),
        Map.of(),
        null
    );

    assertThat(result).isEmpty();
  }

  @Test
  void buildLicenseeChange() {
    var currentLicencePosition = LicencePositionTestUtil.newBuilder().build();
    var currentChronologicalPosition = ChronologicalPositionTestUtil.live(
        currentLicencePosition,
        LicenceOperation.newLicenseeOperation().withLicenseesToAdd(List.of(JOINING_ID,2,3)).withLicenseesToRemove(List.of(WITHDRAWING_ID)).build()
    );

    var chronologicalPositions = List.of(currentChronologicalPosition);
    var result = LicencePositionChangeViewResolver.getChangeViews(
        currentLicencePosition.getId(),
        chronologicalPositions,
        LicencePositionStateResolver.resolve(chronologicalPositions),
        Map.of(JOINING_ID, JOINING_NAME, 2, "secondJoin", 3, "thirdJoin", WITHDRAWING_ID, WITHDRAWING_NAME),
        Map.of(),
        null
    );

    assertThat(result)
        .extracting(LicencePositionChangeView::type)
        .containsExactly(LicenceOperation.LICENSEE);

    assertThat(result)
        .singleElement()
        .isInstanceOf(LicenseeChangeView.class)
        .extracting(
            licencePositionChangeView -> ((LicenseeChangeView) licencePositionChangeView).withdrawingLicensees(),
            licencePositionChangeView -> ((LicenseeChangeView) licencePositionChangeView).joiningLicensees()
        )
        .containsExactly(List.of(WITHDRAWING_NAME), List.of(JOINING_NAME, "secondJoin", "thirdJoin"));
  }

  @Test
  void buildLicenseeChange_whenOrganisationNameNotFound_usesEmptyName() {
    var currentLicencePosition = LicencePositionTestUtil.newBuilder().build();

    var currentChronologicalPosition = ChronologicalPositionTestUtil.live(
        currentLicencePosition,
        LicenceOperation.newLicenseeOperation().withLicenseesToAdd(List.of(10)).build()
    );

    var chronologicalPositions = List.of(currentChronologicalPosition);
    var result = LicencePositionChangeViewResolver.getChangeViews(
        currentLicencePosition.getId(),
        chronologicalPositions,
        LicencePositionStateResolver.resolve(chronologicalPositions),
        Map.of(),
        Map.of(),
        null
    );

    assertThat(result)
        .singleElement()
        .extracting(licencePositionChangeView -> ((LicenseeChangeView) licencePositionChangeView).joiningLicensees())
        .isEqualTo(List.of("Not available"));
  }

  @Test
  void buildLicenseeChange_whenNoUrlContext_hasNoUrls() {
    var view = licenseeChangeView(LicencePositionChangeType.UPDATE_CHANGE_OPERATIONS, null);

    assertThat(view.urls().correct()).isNull();
    assertThat(view.urls().remove()).isNull();
    assertThat(view.urls().undo()).isNull();
  }

  @Test
  void buildLicenseeChange_withCorrectChange_hasCorrectUrl() {
    var view = licenseeChangeView(
        LicencePositionChangeType.UPDATE_CHANGE_OPERATIONS,
        PositionChangeUrlContext.forExecutedPosition(CORRECTION, LICENCE_POSITION, POSITION_STAGED_PAYLOAD)
    );

    assertThat(view.urls().correct()).endsWith("/correct");
    assertThat(view.urls().remove()).isNull();
    assertThat(view.urls().undo()).endsWith("/undo");
  }

  @Test
  void buildLicenseeChange_withAddChange_hasCorrectUrl() {
    var view = licenseeChangeView(
        LicencePositionChangeType.ADD_CHANGE,
        PositionChangeUrlContext.forExecutedPosition(CORRECTION, LICENCE_POSITION, POSITION_STAGED_PAYLOAD)
    );

    assertThat(view.urls().correct()).endsWith("/change/add?type=LICENSEE");
    assertThat(view.urls().remove()).isNull();
    assertThat(view.urls().undo()).endsWith("/undo");
  }

  @Test
  void buildLicenseeChange_whenUntouchedExecutedChange_populatesRemoveNotUndo() {
    var view = licenseeChangeView(
        null,
        PositionChangeUrlContext.forExecutedPosition(CORRECTION, LICENCE_POSITION, POSITION_STAGED_PAYLOAD)
    );

    assertThat(view.urls().correct()).endsWith("/correct");
    assertThat(view.urls().remove()).endsWith("/remove");
    assertThat(view.urls().undo()).isNull();
  }

  @Test
  void buildLicenseeChange_whenRemoveChange_populatesReinstateOnly() {
    var view = licenseeChangeView(
        LicencePositionChangeType.REMOVE_CHANGE,
        PositionChangeUrlContext.forExecutedPosition(CORRECTION, LICENCE_POSITION, POSITION_STAGED_PAYLOAD)
    );

    assertThat(view.urls().correct()).isNull();
    assertThat(view.urls().remove()).isNull();
    assertThat(view.urls().undo()).isNull();
    assertThat(view.urls().reinstate()).endsWith("/undo");
  }

  @Test
  void buildLicenseeChange_whenAddedPosition_populatesUndoNotRemove() {
    var view = licenseeChangeView(
        LicencePositionChangeType.ADD_CHANGE,
        PositionChangeUrlContext.forAddedPosition(CORRECTION, POSITION_STAGED_PAYLOAD)
    );

    assertThat(view.urls().remove()).isNull();
    assertThat(view.urls().undo()).endsWith("/undo");
  }

  private LicenseeChangeView licenseeChangeView(String changeType, PositionChangeUrlContext urlContext) {
    var currentLicencePosition = LicencePositionTestUtil.newBuilder().build();

    var change = new PositionChange(
        UUID.randomUUID().toString(),
        1,
        changeType,
        List.of(LicenceOperation
            .newLicenseeOperation()
            .withLicenseesToAdd(List.of(JOINING_ID, 2, 3))
            .withLicenseesToRemove(List.of(WITHDRAWING_ID))
            .build())
    );
    var currentChronologicalPosition = ChronologicalPosition.fromLicencePosition(
        currentLicencePosition,
        currentLicencePosition.getLicenceTransaction().getRegulatorReference(),
        currentLicencePosition.getPositionDate(),
        currentLicencePosition.getPositionDateOrder(),
        List.of(change));

    var chronologicalPositions = List.of(currentChronologicalPosition);
    var result = LicencePositionChangeViewResolver.getChangeViews(
        currentLicencePosition.getId(),
        chronologicalPositions,
        LicencePositionStateResolver.resolve(chronologicalPositions),
        Map.of(JOINING_ID, JOINING_NAME, 2, "secondJoin", 3, "thirdJoin", WITHDRAWING_ID, WITHDRAWING_NAME),
        Map.of(),
        urlContext
    );

    return (LicenseeChangeView) byType(result, LicenceOperation.LICENSEE);
  }

  @Test
  void buildAdministratorChange() {
    var currentLicencePosition = LicencePositionTestUtil.newBuilder().withPositionOrder(2).build();
    var previousLicencePosition = LicencePositionTestUtil.newBuilder().withPositionOrder(1).build();

    var previousChronologicalPosition = ChronologicalPositionTestUtil.live(
        previousLicencePosition,
        LicenceOperation.newAdministratorChange().withOperator(WITHDRAWING_ID).build()
    );
    var currentChronologicalPosition = ChronologicalPositionTestUtil.live(
        currentLicencePosition,
        LicenceOperation.newAdministratorChange().withOperator(JOINING_ID).build()
    );

    var chronologicalPositions = List.of(previousChronologicalPosition, currentChronologicalPosition);
    var result = LicencePositionChangeViewResolver.getChangeViews(
        currentLicencePosition.getId(),
        chronologicalPositions,
        LicencePositionStateResolver.resolve(chronologicalPositions),
        Map.of(JOINING_ID, JOINING_NAME, WITHDRAWING_ID, WITHDRAWING_NAME),
        Map.of(),
        null
    );

    assertThat(result)
        .singleElement()
        .isInstanceOf(AdministratorChangeView.class)
        .extracting(
            licencePositionChangeView -> ((AdministratorChangeView) licencePositionChangeView).withdrawingOrganisationName(),
            licencePositionChangeView -> ((AdministratorChangeView) licencePositionChangeView).joiningOrganisationName()
        )
        .containsExactly(WITHDRAWING_NAME, JOINING_NAME);
  }

  @Test
  void buildAdministratorChange_noPriorChange() {
    var currentLicencePosition = LicencePositionTestUtil.newBuilder().build();

    var currentChronologicalPosition = ChronologicalPositionTestUtil.live(
        currentLicencePosition,
        LicenceOperation.newAdministratorChange().withOperator(JOINING_ID).build()
    );

    var chronologicalPositions = List.of(currentChronologicalPosition);
    var result = LicencePositionChangeViewResolver.getChangeViews(
        currentLicencePosition.getId(),
        chronologicalPositions,
        LicencePositionStateResolver.resolve(chronologicalPositions),
        Map.of(JOINING_ID, JOINING_NAME),
        Map.of(),
        null
    );

    assertThat(result)
        .singleElement()
        .isInstanceOf(AdministratorChangeView.class)
        .extracting(
            licencePositionChangeView -> ((AdministratorChangeView) licencePositionChangeView).withdrawingOrganisationName(),
            licencePositionChangeView -> ((AdministratorChangeView) licencePositionChangeView).joiningOrganisationName()
        )
        .containsExactly(null, JOINING_NAME);
  }

  @Test
  void buildAdministratorChange_carriesChangeTypeFromCorrectionChange() {
    var currentLicencePosition = LicencePositionTestUtil.newBuilder().build();

    var correctionChange = new PositionChange(
        UUID.randomUUID().toString(),
        1,
        LicencePositionChangeType.ADD_CHANGE,
        List.of(LicenceOperation.newAdministratorChange().withOperator(JOINING_ID).build())
    );
    var currentChronologicalPosition = ChronologicalPosition.fromLicencePosition(
        currentLicencePosition,
        currentLicencePosition.getLicenceTransaction().getRegulatorReference(),
        currentLicencePosition.getPositionDate(),
        currentLicencePosition.getPositionDateOrder(),
        List.of(correctionChange));

    var chronologicalPositions = List.of(currentChronologicalPosition);
    var result = LicencePositionChangeViewResolver.getChangeViews(
        currentLicencePosition.getId(),
        chronologicalPositions,
        LicencePositionStateResolver.resolve(chronologicalPositions),
        Map.of(JOINING_ID, JOINING_NAME),
        Map.of(),
        null
    );

    assertThat(result)
        .singleElement()
        .isInstanceOf(AdministratorChangeView.class)
        .extracting(LicencePositionChangeView::changeType)
        .isEqualTo(LicencePositionChangeType.ADD_CHANGE);
  }

  @Test
  void buildAdministratorChange_whenUntouchedExecutedChange_populatesRemoveNotUndo() {
    var view = adminChangeView(
        null,
        PositionChangeUrlContext.forExecutedPosition(CORRECTION, LICENCE_POSITION, POSITION_STAGED_PAYLOAD)
    );

    assertThat(view.urls().correct()).endsWith("/correct");
    assertThat(view.urls().remove()).endsWith("/remove");
    assertThat(view.urls().undo()).isNull();
  }

  @Test
  void buildAdministratorChange_whenExecutedUpdateChange_populatesCorrectAndUndoNotRemove() {
    var view = adminChangeView(
        LicencePositionChangeType.UPDATE_CHANGE_OPERATIONS,
        PositionChangeUrlContext.forExecutedPosition(CORRECTION, LICENCE_POSITION, POSITION_STAGED_PAYLOAD)
    );

    assertThat(view.urls().correct()).endsWith("/correct");
    assertThat(view.urls().remove()).isNull();
    assertThat(view.urls().undo()).endsWith("/undo");
  }

  @Test
  void buildAdministratorChange_whenAddChange_populatesUndoNotRemove() {
    var view = adminChangeView(
        LicencePositionChangeType.ADD_CHANGE,
        PositionChangeUrlContext.forExecutedPosition(CORRECTION, LICENCE_POSITION, POSITION_STAGED_PAYLOAD)
    );

    assertThat(view.urls().correct()).endsWith("/change/add?type=ADMINISTRATOR");
    assertThat(view.urls().remove()).isNull();
    assertThat(view.urls().undo()).endsWith("/undo");
  }

  @Test
  void buildAdministratorChange_whenRemoveChange_populatesReinstateOnly() {
    var view = adminChangeView(
        LicencePositionChangeType.REMOVE_CHANGE,
        PositionChangeUrlContext.forExecutedPosition(CORRECTION, LICENCE_POSITION, POSITION_STAGED_PAYLOAD)
    );

    assertThat(view.urls().correct()).isNull();
    assertThat(view.urls().remove()).isNull();
    assertThat(view.urls().undo()).isNull();
    assertThat(view.urls().reinstate()).endsWith("/undo");
  }

  @Test
  void buildAdministratorChange_whenChangeMovedAway_hasNoUrls() {
    var movedAwayChange = new PositionChange(
        UUID.randomUUID().toString(),
        1,
        null,
        List.of(LicenceOperation.newAdministratorChange().withOperator(JOINING_ID).build())
    ).asMovedAway();

    var view = adminChangeViewFor(
        movedAwayChange,
        PositionChangeUrlContext.forExecutedPosition(CORRECTION, LICENCE_POSITION, POSITION_STAGED_PAYLOAD)
    );

    assertThat(view.urls()).hasAllNullFieldsOrProperties();
  }

  @Test
  void buildAdministratorChange_whenAddedPosition_populatesUndoNotRemove() {
    var view = adminChangeView(
        LicencePositionChangeType.ADD_CHANGE,
        PositionChangeUrlContext.forAddedPosition(CORRECTION, POSITION_STAGED_PAYLOAD)
    );

    assertThat(view.urls().remove()).isNull();
    assertThat(view.urls().undo()).endsWith("/undo");
  }

  @Test
  void buildAdministratorChange_whenNoUrlContext_hasNoUrls() {
    var view = adminChangeView(LicencePositionChangeType.UPDATE_CHANGE_OPERATIONS, null);

    assertThat(view.urls().correct()).isNull();
    assertThat(view.urls().remove()).isNull();
    assertThat(view.urls().undo()).isNull();
  }

  private AdministratorChangeView adminChangeView(String changeType, PositionChangeUrlContext urlContext) {
    return adminChangeViewFor(
        new PositionChange(
            UUID.randomUUID().toString(),
            1,
            changeType,
            List.of(LicenceOperation.newAdministratorChange().withOperator(JOINING_ID).build())
        ),
        urlContext
    );
  }

  private AdministratorChangeView adminChangeViewFor(PositionChange change, PositionChangeUrlContext urlContext) {
    var currentLicencePosition = LicencePositionTestUtil.newBuilder().build();

    var currentChronologicalPosition = ChronologicalPosition.fromLicencePosition(
        currentLicencePosition,
        currentLicencePosition.getLicenceTransaction().getRegulatorReference(),
        currentLicencePosition.getPositionDate(),
        currentLicencePosition.getPositionDateOrder(),
        List.of(change));

    var chronologicalPositions = List.of(currentChronologicalPosition);
    var result = LicencePositionChangeViewResolver.getChangeViews(
        currentLicencePosition.getId(),
        chronologicalPositions,
        LicencePositionStateResolver.resolve(chronologicalPositions),
        Map.of(JOINING_ID, JOINING_NAME),
        Map.of(),
        urlContext
    );

    return (AdministratorChangeView) byType(result, LicenceOperation.LICENCE_ADMINISTRATOR);
  }

  @Test
  void getChangeViews_buildsSetEquityChangeView() {
    var currentLicencePosition = LicencePositionTestUtil.newBuilder().build();

    var currentChronologicalPosition = ChronologicalPositionTestUtil.live(
        currentLicencePosition,
        new SetEquityOperation(300, BigDecimal.valueOf(75))
    );

    var chronologicalPositions = List.of(currentChronologicalPosition);
    var result = LicencePositionChangeViewResolver.getChangeViews(
        currentLicencePosition.getId(),
        chronologicalPositions,
        LicencePositionStateResolver.resolve(chronologicalPositions),
        Map.of(300, "Org"),
        Map.of(),
        null
    );

    var setEquityChangeView = (SetEquityChangeView) byType(result, LicenceOperation.SET_EQUITY);
    assertThat(setEquityChangeView)
        .usingRecursiveComparison()
        .withComparatorForType(BigDecimal::compareTo, BigDecimal.class)
        .isEqualTo(new SetEquityChangeView(
            List.of(new SetEquityRow("Org", BigDecimal.valueOf(75))),
            null,
            ChangeViewUrls.none()
        ));
  }

  @Test
  void getChangeViews_whenChangeHasMultipleSetEquityOperations_mergesRowsIntoOneView() {
    var currentLicencePosition = LicencePositionTestUtil.newBuilder().build();

    var currentChronologicalPosition = ChronologicalPositionTestUtil.live(
        currentLicencePosition,
        new SetEquityOperation(300, BigDecimal.valueOf(40)),
        new SetEquityOperation(400, BigDecimal.valueOf(60))
    );

    var chronologicalPositions = List.of(currentChronologicalPosition);
    var result = LicencePositionChangeViewResolver.getChangeViews(
        currentLicencePosition.getId(),
        chronologicalPositions,
        LicencePositionStateResolver.resolve(chronologicalPositions),
        Map.of(300, "Org", 400, "Org2"),
        Map.of(),
        null
    );

    var setEquityChangeView = (SetEquityChangeView) byType(result, LicenceOperation.SET_EQUITY);
    assertThat(setEquityChangeView.rows())
        .extracting(SetEquityRow::organisationName, SetEquityRow::equity)
        .containsExactly(
            tuple("Org", BigDecimal.valueOf(40)),
            tuple("Org2", BigDecimal.valueOf(60)));
  }

  @Test
  void getChangeViews_whenChangeMixesSetAndTransferEquity_buildsSeparateCardsPerType() {
    var currentLicencePosition = LicencePositionTestUtil.newBuilder().build();

    var currentChronologicalPosition = ChronologicalPositionTestUtil.live(
        currentLicencePosition,
        new SetEquityOperation(300, BigDecimal.valueOf(75)),
        new TransferEquityOperation(400, 500, BigDecimal.TEN, true)
    );

    var chronologicalPositions = List.of(currentChronologicalPosition);
    var result = LicencePositionChangeViewResolver.getChangeViews(
        currentLicencePosition.getId(),
        chronologicalPositions,
        LicencePositionStateResolver.resolve(chronologicalPositions),
        Map.of(300, "Set Org", 400, "From Org", 500, "To Org"),
        Map.of(),
        null
    );

    assertThat(result)
        .extracting(LicencePositionChangeView::type)
        .containsExactly(LicenceOperation.SET_EQUITY, LicenceOperation.TRANSFER_EQUITY);
  }

  @Test
  void getChangeViews_whenSetEquityOrganisationNameNotFound_usesEmptyName() {
    var currentLicencePosition = LicencePositionTestUtil.newBuilder().build();

    var currentChronologicalPosition = ChronologicalPositionTestUtil.live(
        currentLicencePosition,
        new SetEquityOperation(300, BigDecimal.valueOf(75))
    );

    var chronologicalPositions = List.of(currentChronologicalPosition);
    var result = LicencePositionChangeViewResolver.getChangeViews(
        currentLicencePosition.getId(),
        chronologicalPositions,
        LicencePositionStateResolver.resolve(chronologicalPositions),
        Map.of(),
        Map.of(),
        null
    );

    var setEquityChangeView = (SetEquityChangeView) byType(result, LicenceOperation.SET_EQUITY);
    assertThat(setEquityChangeView.rows())
        .singleElement()
        .extracting(SetEquityRow::organisationName)
        .isEqualTo("Not available");
  }

  @Test
  void buildSetEquityChangeView_whenExecutedAddChange_buildsViewWithRowChangeTypeUpdateAndUndoUrls() {
    var correction = LicenceCorrectionTestUtil.newBuilder().build();
    var licencePosition = LicencePositionTestUtil.newBuilder().build();
    var changeId = UUID.randomUUID().toString();
    var urlContext = PositionChangeUrlContext.forExecutedPosition(correction, licencePosition, POSITION_STAGED_PAYLOAD);

    var view = setEquityChangeView(changeId, LicencePositionChangeType.ADD_CHANGE, urlContext);

    assertThat(view).isEqualTo(new SetEquityChangeView(
        List.of(new SetEquityRow(SET_EQUITY_ORG_NAME, BigDecimal.valueOf(75))),
        LicencePositionChangeType.ADD_CHANGE,
        new ChangeViewUrls(
            ReverseRouter.route(on(LicencePositionSetEquityController.class)
                .renderSummaryForPosition(new CorrectionPosition.Executed(correction, licencePosition))),
            null,
            ReverseRouter.route(on(ChangeActionController.class)
                .undoChange(correction, changeId, null, null)),
            null,
            null,
            correctPositionUrl(correction.getId(), SET_EQUITY_POSITION_ID, UUID.fromString(changeId)),
            null
        )
    ));
  }

  @Test
  void buildSetEquityChangeView_whenExecutedUpdateChangeOperations_buildsUpdateUrlToExecutedSummary() {
    var correction = LicenceCorrectionTestUtil.newBuilder().build();
    var licencePosition = LicencePositionTestUtil.newBuilder().build();
    var urlContext = PositionChangeUrlContext.forExecutedPosition(correction, licencePosition, POSITION_STAGED_PAYLOAD);

    var view = setEquityChangeView(LicencePositionChangeType.UPDATE_CHANGE_OPERATIONS, urlContext);

    assertThat(view.urls().correct()).isEqualTo(ReverseRouter.route(on(LicencePositionSetEquityController.class)
        .renderSummaryForPosition(new CorrectionPosition.Executed(correction, licencePosition))));
  }

  @Test
  void buildSetEquityChangeView_whenAddedPositionAddChange_buildsUpdateUrlToAddedSummary() {
    var correction = LicenceCorrectionTestUtil.newBuilder().build();
    var licencePositionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().build();
    var urlContext = PositionChangeUrlContext.forAddedPosition(correction, licencePositionStagedPayload);

    var view = setEquityChangeView(LicencePositionChangeType.ADD_CHANGE, urlContext);

    assertThat(view.urls().correct()).isEqualTo(ReverseRouter.route(on(LicencePositionSetEquityController.class)
        .renderSummaryForPosition(new CorrectionPosition.Staged(licencePositionStagedPayload))));
  }

  @Test
  void buildSetEquityChangeView_whenNoUrlContext_hasNoUpdateUrl() {
    var view = setEquityChangeView(LicencePositionChangeType.ADD_CHANGE, null);
    assertThat(view.urls().correct()).isNull();
  }

  @Test
  void buildSetEquityChangeView_whenUntouchedExecutedChange_hasNoUpdateUrl() {
    var urlContext = PositionChangeUrlContext.forExecutedPosition(CORRECTION, LICENCE_POSITION, null);
    var view = setEquityChangeView(null, urlContext);

    assertThat(view.urls().correct()).isNull();
  }

  @Test
  void buildSetEquityChangeView_whenUntouchedExecutedChange_populatesRemoveNotUndo() {
    var urlContext = PositionChangeUrlContext.forExecutedPosition(CORRECTION, LICENCE_POSITION, null);
    var view = setEquityChangeView(null, urlContext);

    assertThat(view.urls().remove()).endsWith("/remove");
    assertThat(view.urls().undo()).isNull();
  }

  @Test
  void buildSetEquityChangeView_whenExecutedUpdateChange_populatesUndoNotRemove() {
    var urlContext = PositionChangeUrlContext.forExecutedPosition(CORRECTION, LICENCE_POSITION, POSITION_STAGED_PAYLOAD);
    var view = setEquityChangeView(LicencePositionChangeType.UPDATE_CHANGE_OPERATIONS, urlContext);

    assertThat(view.urls().remove()).isNull();
    assertThat(view.urls().undo()).endsWith("/undo");
  }

  @Test
  void buildSetEquityChangeView_whenAddChange_populatesUndoNotRemove() {
    var urlContext = PositionChangeUrlContext.forExecutedPosition(CORRECTION, LICENCE_POSITION, POSITION_STAGED_PAYLOAD);
    var view = setEquityChangeView(LicencePositionChangeType.ADD_CHANGE, urlContext);

    assertThat(view.urls().remove()).isNull();
    assertThat(view.urls().undo()).endsWith("/undo");
  }

  @Test
  void buildSetEquityChangeView_whenRemoveChange_populatesReinstateOnly() {
    var urlContext = PositionChangeUrlContext.forExecutedPosition(CORRECTION, LICENCE_POSITION, POSITION_STAGED_PAYLOAD);
    var view = setEquityChangeView(LicencePositionChangeType.REMOVE_CHANGE, urlContext);

    assertThat(view.urls().remove()).isNull();
    assertThat(view.urls().undo()).isNull();
    assertThat(view.urls().reinstate()).endsWith("/undo");
  }

  @Test
  void buildSetEquityChangeView_whenAddedPosition_populatesUndoNotRemove() {
    var urlContext = PositionChangeUrlContext.forAddedPosition(CORRECTION, POSITION_STAGED_PAYLOAD);
    var view = setEquityChangeView(LicencePositionChangeType.ADD_CHANGE, urlContext);

    assertThat(view.urls().remove()).isNull();
    assertThat(view.urls().undo()).endsWith("/undo");
  }

  @Test
  void buildSetEquityChangeView_whenNoUrlContext_hasNoRemoveOrUndoUrls() {
    var view = setEquityChangeView(LicencePositionChangeType.ADD_CHANGE, null);

    assertThat(view.urls().remove()).isNull();
    assertThat(view.urls().undo()).isNull();
  }

  @Test
  void getChangeViews_buildsTransferEquityChangeView() {
    var previousPosition = LicencePositionTestUtil.newBuilder().withPositionOrder(1).build();
    var currentPosition = LicencePositionTestUtil.newBuilder().withPositionOrder(2).build();
    var changeId = UUID.randomUUID();
    var urlContext = PositionChangeUrlContext.forAddedPosition(CORRECTION, POSITION_STAGED_PAYLOAD);

    var previousChronological = ChronologicalPositionTestUtil.live(
        previousPosition,
        new SetEquityOperation(TRANSFER_FROM_ID, BigDecimal.valueOf(100)));
    var currentChronological = ChronologicalPosition.fromLicencePosition(
        currentPosition,
        currentPosition.getLicenceTransaction().getRegulatorReference(),
        currentPosition.getPositionDate(),
        currentPosition.getPositionDateOrder(),
        List.of(new PositionChange(changeId.toString(), 1, null,
            List.of(LicenceOperation.newTransferEquityOperation()
                .withTransferFrom(TRANSFER_FROM_ID)
                .withTransferTo(TRANSFER_TO_ID)
                .withEquity(BigDecimal.valueOf(30))
                .build()))));

    var chronologicalPositions = List.of(previousChronological, currentChronological);
    var result = LicencePositionChangeViewResolver.getChangeViews(
        currentPosition.getId(),
        chronologicalPositions,
        LicencePositionStateResolver.resolve(chronologicalPositions),
        Map.of(TRANSFER_FROM_ID, TRANSFER_FROM_NAME, TRANSFER_TO_ID, TRANSFER_TO_NAME),
        null,
        urlContext
    );

    var view = (TransferEquityChangeView) byType(result, LicenceOperation.TRANSFER_EQUITY);

    var expected = new TransferEquityChangeView(
        List.of(new TransferEquityChangeHoldingView(
            TRANSFER_FROM_NAME, BigDecimal.valueOf(100), BigDecimal.valueOf(70),
            TRANSFER_TO_NAME, BigDecimal.ZERO, BigDecimal.valueOf(30),
            BigDecimal.valueOf(30), null)),
        null,
        new ChangeViewUrls(null, null, null, null, null,
            correctPositionUrl(CORRECTION.getId(), currentPosition.getId(), changeId),
            null)
    );

    assertThat(view).isEqualTo(expected);
  }

  @Test
  void getChangeViews_whenTransferEquityRetainsBeneficialInterest_passesFlagThrough() {
    var view = transferEquityChangeView(null, null, true);
    assertThat(view.holdings().getFirst().retainBeneficialInterest()).isTrue();
  }

  @Test
  void getChangeViews_whenTransferEquityOrganisationNamesNotFound_usesEmptyNames() {
    var previousPosition = LicencePositionTestUtil.newBuilder().withPositionOrder(1).build();
    var currentPosition = LicencePositionTestUtil.newBuilder().withPositionOrder(2).build();
    var urlContext = PositionChangeUrlContext.forAddedPosition(CORRECTION, POSITION_STAGED_PAYLOAD);

    var previousChronological = ChronologicalPositionTestUtil.live(
        previousPosition,
        new SetEquityOperation(TRANSFER_FROM_ID, BigDecimal.valueOf(100)));
    var currentChronological = ChronologicalPositionTestUtil.live(
        currentPosition,
        LicenceOperation.newTransferEquityOperation()
            .withTransferFrom(TRANSFER_FROM_ID)
            .withTransferTo(TRANSFER_TO_ID)
            .withEquity(BigDecimal.valueOf(30))
            .build());

    var chronologicalPositions = List.of(previousChronological, currentChronological);
    var result = LicencePositionChangeViewResolver.getChangeViews(
        currentPosition.getId(),
        chronologicalPositions,
        LicencePositionStateResolver.resolve(chronologicalPositions),
        Map.of(),
        null,
        urlContext
    );

    var view = (TransferEquityChangeView) byType(result, LicenceOperation.TRANSFER_EQUITY);

    var holding = view.holdings().getFirst();
    assertThat(holding.transferFromOrganisationName()).isEqualTo("Not available");
    assertThat(holding.transferToOrganisationName()).isEqualTo("Not available");
  }

  @Test
  void buildTransferEquityChangeView_whenExecutedAddChange_buildsUpdateUrlToExecutedSummary() {
    var correction = LicenceCorrectionTestUtil.newBuilder().build();
    var licencePosition = LicencePositionTestUtil.newBuilder().build();
    var urlContext = PositionChangeUrlContext.forExecutedPosition(correction, licencePosition, POSITION_STAGED_PAYLOAD);

    var view = transferEquityChangeView(LicencePositionChangeType.ADD_CHANGE, urlContext, null);

    assertThat(view.urls().correct()).isEqualTo(ReverseRouter.route(on(LicencePositionTransferEquityController.class)
        .renderSummaryForPosition(new CorrectionPosition.Executed(correction, licencePosition))));
  }

  @Test
  void buildTransferEquityChangeView_whenAddedPositionUpdateChangeOperations_buildsUpdateUrlToAddedSummary() {
    var correction = LicenceCorrectionTestUtil.newBuilder().build();
    var licencePositionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().build();
    var urlContext = PositionChangeUrlContext.forAddedPosition(correction, licencePositionStagedPayload);

    var view = transferEquityChangeView(LicencePositionChangeType.UPDATE_CHANGE_OPERATIONS, urlContext, null);

    assertThat(view.urls().correct()).isEqualTo(ReverseRouter.route(on(LicencePositionTransferEquityController.class)
        .renderSummaryForPosition(new CorrectionPosition.Staged(licencePositionStagedPayload))));
  }

  @Test
  void buildTransferEquityChangeView_whenNoUrlContext_hasNoUpdateUrl() {
    var view = transferEquityChangeView(LicencePositionChangeType.ADD_CHANGE, null, null);
    assertThat(view.urls().correct()).isNull();
  }

  @Test
  void buildTransferEquityChangeView_whenUntouchedExecutedChange_hasNoUpdateUrl() {
    var urlContext = PositionChangeUrlContext.forExecutedPosition(CORRECTION, LICENCE_POSITION, null);
    var view = transferEquityChangeView(null, urlContext, null);

    assertThat(view.urls().correct()).isNull();
  }

  @Test
  void buildTransferEquityChangeView_whenUntouchedExecutedChange_populatesRemoveNotUndo() {
    var urlContext = PositionChangeUrlContext.forExecutedPosition(CORRECTION, LICENCE_POSITION, null);
    var view = transferEquityChangeView(null, urlContext, null);

    assertThat(view.urls().remove()).endsWith("/remove");
    assertThat(view.urls().undo()).isNull();
  }

  @Test
  void buildTransferEquityChangeView_whenExecutedAddChange_populatesUndoNotRemove() {
    var urlContext = PositionChangeUrlContext.forExecutedPosition(CORRECTION, LICENCE_POSITION, POSITION_STAGED_PAYLOAD);
    var view = transferEquityChangeView(LicencePositionChangeType.ADD_CHANGE, urlContext, null);

    assertThat(view.urls().remove()).isNull();
    assertThat(view.urls().undo()).endsWith("/undo");
  }

  private SetEquityChangeView setEquityChangeView(String changeType, PositionChangeUrlContext urlContext) {
    return setEquityChangeView(UUID.randomUUID().toString(), changeType, urlContext);
  }

  private SetEquityChangeView setEquityChangeView(
      String changeId,
      String changeType,
      PositionChangeUrlContext urlContext
  ) {
    var currentLicencePosition = LicencePositionTestUtil.newBuilder().withId(SET_EQUITY_POSITION_ID).build();

    var change = new PositionChange(
        changeId,
        1,
        changeType,
        List.of(new SetEquityOperation(SET_EQUITY_ORG_ID, BigDecimal.valueOf(75))));
    var currentChronologicalPosition = ChronologicalPosition.fromLicencePosition(
        currentLicencePosition,
        currentLicencePosition.getLicenceTransaction().getRegulatorReference(),
        currentLicencePosition.getPositionDate(),
        currentLicencePosition.getPositionDateOrder(),
        List.of(change));

    var chronologicalPositions = List.of(currentChronologicalPosition);
    var result = LicencePositionChangeViewResolver.getChangeViews(
        currentLicencePosition.getId(),
        chronologicalPositions,
        LicencePositionStateResolver.resolve(chronologicalPositions),
        Map.of(SET_EQUITY_ORG_ID, SET_EQUITY_ORG_NAME),
        Map.of(),
        urlContext
    );

    return (SetEquityChangeView) byType(result, LicenceOperation.SET_EQUITY);
  }

  private TransferEquityChangeView transferEquityChangeView(
      String changeType,
      PositionChangeUrlContext urlContext,
      Boolean retainBeneficialInterest
  ) {
    var previousPosition = LicencePositionTestUtil.newBuilder().withPositionOrder(1).build();
    var currentPosition = LicencePositionTestUtil.newBuilder().withPositionOrder(2).build();

    var previousChronological = ChronologicalPositionTestUtil.live(
        previousPosition,
        new SetEquityOperation(TRANSFER_FROM_ID, BigDecimal.valueOf(100)));

    var transferChange = new PositionChange(
        UUID.randomUUID().toString(),
        1,
        changeType,
        List.of(LicenceOperation.newTransferEquityOperation()
            .withTransferFrom(TRANSFER_FROM_ID)
            .withTransferTo(TRANSFER_TO_ID)
            .withEquity(BigDecimal.valueOf(30))
            .withRetainBeneficialInterest(retainBeneficialInterest)
            .build()));
    var currentChronological = ChronologicalPosition.fromLicencePosition(
        currentPosition,
        currentPosition.getLicenceTransaction().getRegulatorReference(),
        currentPosition.getPositionDate(),
        currentPosition.getPositionDateOrder(),
        List.of(transferChange));

    var chronologicalPositions = List.of(previousChronological, currentChronological);
    var result = LicencePositionChangeViewResolver.getChangeViews(
        currentPosition.getId(),
        chronologicalPositions,
        LicencePositionStateResolver.resolve(chronologicalPositions),
        Map.of(TRANSFER_FROM_ID, TRANSFER_FROM_NAME, TRANSFER_TO_ID, TRANSFER_TO_NAME),
        null,
        urlContext
    );

    return (TransferEquityChangeView) byType(result, LicenceOperation.TRANSFER_EQUITY);
  }

  @Test
  void getChangeViews_buildsPartialSurrenderChangeView() {
    var currentLicencePosition = LicencePositionTestUtil.newBuilder()
        .withPositionDate(LocalDate.of(2026, Month.AUGUST, 1))
        .build();

    var currentChronologicalPosition = ChronologicalPositionTestUtil.live(
        currentLicencePosition,
        LicenceOperation.newPartialSurrenderOperation()
            .withSurrenderedFeatureIds(List.of(FIRST_FEATURE_ID, SECOND_FEATURE_ID))
            .withSurrenderDetails(blockSurrenders(Map.of(
                FIRST_FEATURE_ID, BlockSurrenderType.FULL_SURRENDER,
                SECOND_FEATURE_ID, BlockSurrenderType.PARTIAL_SURRENDER)))
            .build()
    );

    var result = changeViewsFor(currentLicencePosition.getId(), FEATURES_BY_ID, currentChronologicalPosition);

    assertThat(result)
        .singleElement()
        .isInstanceOf(PartialSurrenderChangeView.class);

    var partialSurrenderChangeView = (PartialSurrenderChangeView) byType(result, LicenceOperation.PARTIAL_SURRENDER);
    assertThat(partialSurrenderChangeView.blockRows()).containsExactly(
        new PartialSurrenderChangeView.BlockRow("Block 30/1a (100.00\u00A0km²)", List.of("Full surrender")),
        new PartialSurrenderChangeView.BlockRow("Block 30/2 (200.00\u00A0km²)", List.of("Partial surrender")));
  }

  @Test
  void getChangeViews_whenBlockNameNotFound_usesUnknownBlock() {
    var currentLicencePosition = LicencePositionTestUtil.newBuilder()
        .withPositionDate(LocalDate.of(2026, Month.AUGUST, 1))
        .build();

    var currentChronologicalPosition = ChronologicalPositionTestUtil.live(
        currentLicencePosition,
        LicenceOperation.newPartialSurrenderOperation()
            .withSurrenderedFeatureIds(List.of(FIRST_FEATURE_ID))
            .withSurrenderDetails(blockSurrenders(Map.of(FIRST_FEATURE_ID, BlockSurrenderType.FULL_SURRENDER)))
            .build()
    );

    var result = changeViewsFor(currentLicencePosition.getId(), Map.of(), currentChronologicalPosition);

    var partialSurrenderChangeView = (PartialSurrenderChangeView) byType(result, LicenceOperation.PARTIAL_SURRENDER);
    assertThat(partialSurrenderChangeView.blockRows())
        .containsExactly(new PartialSurrenderChangeView.BlockRow("Unknown block", List.of("Full surrender")));
  }

  @Test
  void getChangeViews_whenPartialSurrenderHasNoOwnDate_usesThePositionDate() {
    var currentLicencePosition = LicencePositionTestUtil.newBuilder()
        .withPositionDate(LocalDate.of(2026, Month.AUGUST, 1))
        .build();

    var currentChronologicalPosition = ChronologicalPositionTestUtil.live(
        currentLicencePosition,
        LicenceOperation.newPartialSurrenderOperation()
            .withSurrenderedFeatureIds(List.of(FIRST_FEATURE_ID))
            .withSurrenderDetails(blockSurrenders(Map.of(FIRST_FEATURE_ID, BlockSurrenderType.FULL_SURRENDER)))
            .build()
    );

    var result = changeViewsFor(currentLicencePosition.getId(), FEATURES_BY_ID, currentChronologicalPosition);

    var partialSurrenderChangeView = (PartialSurrenderChangeView) byType(result, LicenceOperation.PARTIAL_SURRENDER);
    assertThat(partialSurrenderChangeView.surrenderDate()).isEqualTo("1 August 2026");
  }

  @Test
  void getChangeViews_whenPartialSurrenderHasItsOwnDate_usesThatDate() {
    var currentLicencePosition = LicencePositionTestUtil.newBuilder()
        .withPositionDate(LocalDate.of(2026, Month.AUGUST, 1))
        .build();

    var currentChronologicalPosition = ChronologicalPositionTestUtil.live(
        currentLicencePosition,
        LicenceOperation.newPartialSurrenderOperation()
            .withSurrenderDate(LocalDate.of(2026, Month.SEPTEMBER, 30))
            .withSurrenderedFeatureIds(List.of(FIRST_FEATURE_ID))
            .withSurrenderDetails(blockSurrenders(Map.of(FIRST_FEATURE_ID, BlockSurrenderType.FULL_SURRENDER)))
            .build()
    );

    var result = changeViewsFor(currentLicencePosition.getId(), FEATURES_BY_ID, currentChronologicalPosition);

    var partialSurrenderChangeView = (PartialSurrenderChangeView) byType(result, LicenceOperation.PARTIAL_SURRENDER);
    assertThat(partialSurrenderChangeView.surrenderDate()).isEqualTo("30 September 2026");
  }

  private static Map<UUID, PartialSurrenderOperation.SurrenderDetails> blockSurrenders(
      Map<UUID, BlockSurrenderType> typesByFeatureId) {
    return typesByFeatureId.entrySet().stream()
        .collect(Collectors.toMap(
            Map.Entry::getKey,
            entry -> new PartialSurrenderOperation.SurrenderDetails(entry.getValue(), UUID.randomUUID(), List.of())));
  }

  @Test
  void getChangeViews_whenABlockHasNoSurrenderTypeYet_thenTheBlockRowIsNotAvailable() {
    var currentLicencePosition = LicencePositionTestUtil.newBuilder()
        .withPositionDate(LocalDate.of(2026, Month.AUGUST, 1))
        .build();
    var currentChronologicalPosition = ChronologicalPositionTestUtil.live(
        currentLicencePosition,
        LicenceOperation.newPartialSurrenderOperation()
            .withSurrenderedFeatureIds(List.of(FIRST_FEATURE_ID, SECOND_FEATURE_ID))
            .withSurrenderDetails(blockSurrenders(Map.of(FIRST_FEATURE_ID, BlockSurrenderType.FULL_SURRENDER)))
            .build()
    );

    var result = changeViewsFor(currentLicencePosition.getId(), FEATURES_BY_ID, currentChronologicalPosition);

    assertThat((PartialSurrenderChangeView) byType(result, LicenceOperation.PARTIAL_SURRENDER))
        .extracting(PartialSurrenderChangeView::blockRows)
        .isEqualTo(List.of(
            new PartialSurrenderChangeView.BlockRow("Block 30/1a (100.00\u00A0km²)", List.of("Full surrender")),
            new PartialSurrenderChangeView.BlockRow("Block 30/2 (200.00\u00A0km²)", List.of("Not available")))
        );
  }

  @Test
  void getChangeViews_whenNoUrlContext_partialSurrenderHasNoCorrectUrl() {
    var currentLicencePosition = LicencePositionTestUtil.newBuilder()
        .withPositionDate(LocalDate.of(2026, Month.AUGUST, 1))
        .build();
    var currentChronologicalPosition = ChronologicalPositionTestUtil.live(
        currentLicencePosition,
        LicenceOperation.newPartialSurrenderOperation()
            .withSurrenderedFeatureIds(List.of(FIRST_FEATURE_ID))
            .withSurrenderDetails(blockSurrenders(Map.of(FIRST_FEATURE_ID, BlockSurrenderType.FULL_SURRENDER)))
            .build());

    var result = changeViewsFor(currentLicencePosition.getId(), FEATURES_BY_ID, currentChronologicalPosition);

    assertThat((PartialSurrenderChangeView) byType(result, LicenceOperation.PARTIAL_SURRENDER))
        .extracting(view -> view.urls().correct())
        .isNull();
  }

  @Test
  void getChangeViews_whenPartialSurrenderIsAnUntouchedLiveChange_linksToTheTaskListForThatChange() {
    var correction = LicenceCorrectionTestUtil.newBuilder().build();
    var positionId = UUID.randomUUID();
    var licencePosition = LicencePositionTestUtil.newBuilder().withId(positionId).build();
    var changeId = UUID.randomUUID().toString();
    var change = LicencePositionChangeTestUtil.newBuilder().withId(UUID.fromString(changeId)).build();

    var result = partialSurrenderChangeView(
        positionId, changeId, null,
        PositionChangeUrlContext.forExecutedPosition(correction, licencePosition, null)
    );

    assertThat(result.urls().correct()).isEqualTo(
        ReverseRouter.route(on(PartialSurrenderTaskListController.class)
            .renderForCorrectingChange(correction, licencePosition, change, null)));
  }

  @Test
  void getChangeViews_whenPartialSurrenderIsAlreadyCorrected_linksToTheStagedTaskList() {
    var correction = LicenceCorrectionTestUtil.newBuilder().build();
    var positionId = UUID.randomUUID();
    var licencePosition = LicencePositionTestUtil.newBuilder().withId(positionId).build();
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().build();

    var result = partialSurrenderChangeView(
        positionId, UUID.randomUUID().toString(),
        LicencePositionChangeType.UPDATE_CHANGE_OPERATIONS,
        PositionChangeUrlContext.forExecutedPosition(correction, licencePosition, positionStagedPayload)
    );

    assertThat(result.urls().correct()).isEqualTo(
        ReverseRouter.route(on(PartialSurrenderTaskListController.class)
            .renderTaskList(correction, positionStagedPayload, null)));
  }

  @Test
  void getChangeViews_whenPartialSurrenderStagedAsAnAddChange_linksToTheStagedTaskList() {
    var correction = LicenceCorrectionTestUtil.newBuilder().build();
    var positionId = UUID.randomUUID();
    var licencePosition = LicencePositionTestUtil.newBuilder().withId(positionId).build();
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().build();

    var result = partialSurrenderChangeView(
        positionId, UUID.randomUUID().toString(), LicencePositionChangeType.ADD_CHANGE,
        PositionChangeUrlContext.forExecutedPosition(correction, licencePosition, positionStagedPayload)
    );

    assertThat(result.urls().correct()).isEqualTo(
        ReverseRouter.route(on(PartialSurrenderTaskListController.class)
            .renderTaskList(correction, positionStagedPayload, null)));
  }

  @Test
  void getChangeViews_whenPartialSurrenderIsRemoved_hasNoCorrectUrl() {
    var correction = LicenceCorrectionTestUtil.newBuilder().build();
    var positionId = UUID.randomUUID();
    var licencePosition = LicencePositionTestUtil.newBuilder().withId(positionId).build();

    var result = partialSurrenderChangeView(
        positionId, UUID.randomUUID().toString(), LicencePositionChangeType.REMOVE_CHANGE,
        PositionChangeUrlContext.forExecutedPosition(correction, licencePosition, POSITION_STAGED_PAYLOAD)
    );

    assertThat(result.urls().correct()).isNull();
  }

  @Test
  void getChangeViews_whenPartialSurrenderOnAnAddedPosition_linksToTheStagedTaskList() {
    var correction = LicenceCorrectionTestUtil.newBuilder().build();
    var positionId = UUID.randomUUID();
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().build();

    var result = partialSurrenderChangeView(
        positionId, UUID.randomUUID().toString(), LicencePositionChangeType.ADD_CHANGE,
        PositionChangeUrlContext.forAddedPosition(correction, positionStagedPayload)
    );

    assertThat(result.urls().correct()).isEqualTo(
        ReverseRouter.route(on(PartialSurrenderTaskListController.class)
            .renderTaskList(correction, positionStagedPayload, null)));
  }

  @Test
  void getChangeViews_whenPartialSurrenderIsAnUntouchedLiveChange_populatesRemoveNotUndo() {
    var correction = LicenceCorrectionTestUtil.newBuilder().build();
    var positionId = UUID.randomUUID();
    var licencePosition = LicencePositionTestUtil.newBuilder().withId(positionId).build();
    var changeId = UUID.randomUUID().toString();
    var change = LicencePositionChangeTestUtil.newBuilder().withId(UUID.fromString(changeId)).build();

    var result = partialSurrenderChangeView(
        positionId, changeId, null,
        PositionChangeUrlContext.forExecutedPosition(correction, licencePosition, null)
    );

    assertThat(result.urls()).isEqualTo(new ChangeViewUrls(
        ReverseRouter.route(on(PartialSurrenderTaskListController.class)
            .renderForCorrectingChange(correction, licencePosition, change, null)),
        ReverseRouter.route(on(ChangeActionController.class)
            .removeChange(
                correction, licencePosition, change, null, null)),
        null,
        null,
        null,
        correctPositionUrl(correction.getId(), positionId, UUID.fromString(changeId)),
        ReverseRouter.route(on(PartialSurrenderReviewAndSubmitController.class)
            .renderReviewAndSubmitForCorrectingChange(correction, licencePosition, change, null))));
  }

  @ParameterizedTest
  @CsvSource({
      LicencePositionChangeType.ADD_CHANGE + ", true",
      LicencePositionChangeType.UPDATE_CHANGE_OPERATIONS + ", true",
      LicencePositionChangeType.REMOVE_CHANGE + ", false"
  })
  void getChangeViews_whenPartialSurrenderIsStagedInThisCorrection_populatesUndoOrReinstateNotRemove(
      String changeType,
      boolean correctable
  ) {
    var correction = LicenceCorrectionTestUtil.newBuilder().build();
    var positionId = UUID.randomUUID();
    var licencePosition = LicencePositionTestUtil.newBuilder().withId(positionId).build();
    var changeId = UUID.randomUUID().toString();
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().build();

    var result = partialSurrenderChangeView(
        positionId, changeId, changeType,
        PositionChangeUrlContext.forExecutedPosition(correction, licencePosition, positionStagedPayload)
    );

    var correctUrl = correctable
        ? ReverseRouter.route(on(PartialSurrenderTaskListController.class)
            .renderTaskList(correction, positionStagedPayload, null))
        : null;
    var undoUrl = ReverseRouter.route(on(ChangeActionController.class)
        .undoChange(correction, changeId, null, null));
    var viewUrl = correctable
        ? ReverseRouter.route(on(PartialSurrenderReviewAndSubmitController.class)
            .renderReviewAndSubmit(correction, positionStagedPayload, null))
        : null;

    assertThat(result.urls()).isEqualTo(new ChangeViewUrls(
        correctUrl,
        null,
        correctable ? undoUrl : null,
        correctable ? null : undoUrl,
        null,
        correctable ? correctPositionUrl(correction.getId(), positionId, UUID.fromString(changeId)) : null,
        viewUrl));
  }

  @Test
  void getChangeViews_whenPartialSurrenderIsOnAnAddedPosition_populatesUndoNotRemove() {
    var correction = LicenceCorrectionTestUtil.newBuilder().build();
    var positionId = UUID.randomUUID();
    var changeId = UUID.randomUUID().toString();
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().build();

    var result = partialSurrenderChangeView(
        positionId, changeId, LicencePositionChangeType.ADD_CHANGE,
        PositionChangeUrlContext.forAddedPosition(correction, positionStagedPayload)
    );

    assertThat(result.urls()).isEqualTo(new ChangeViewUrls(
        ReverseRouter.route(on(PartialSurrenderTaskListController.class)
            .renderTaskList(correction, positionStagedPayload, null)),
        null,
        ReverseRouter.route(on(ChangeActionController.class)
            .undoChange(correction, changeId, null, null)),
        null,
        null,
        correctPositionUrl(correction.getId(), positionId, UUID.fromString(changeId)),
        ReverseRouter.route(on(PartialSurrenderReviewAndSubmitController.class)
            .renderReviewAndSubmit(correction, positionStagedPayload, null))));
  }

  @Test
  void getChangeViews_whenNoUrlContext_partialSurrenderHasNoRemoveOrUndoUrl() {
    var positionId = UUID.randomUUID();

    var result = partialSurrenderChangeView(positionId, UUID.randomUUID().toString(), null, null);

    assertThat(result.urls()).isEqualTo(ChangeViewUrls.none());
  }

  private static PartialSurrenderChangeView partialSurrenderChangeView(
      UUID positionId,
      String changeId,
      String changeType,
      PositionChangeUrlContext urlContext
  ) {
    var operation = LicenceOperation.newPartialSurrenderOperation()
        .withSurrenderedFeatureIds(List.of(FIRST_FEATURE_ID))
        .withSurrenderDetails(blockSurrenders(Map.of(FIRST_FEATURE_ID, BlockSurrenderType.FULL_SURRENDER)))
        .build();
    var positions = List.of(ChronologicalPositionTestUtil.newBuilder()
        .withId(positionId)
        .withDate(LocalDate.of(2026, Month.AUGUST, 1))
        .withChanges(List.of(new PositionChange(changeId, 1, changeType, List.of(operation))))
        .build());

    var result = LicencePositionChangeViewResolver.getChangeViews(
        positionId,
        positions,
        LicencePositionStateResolver.resolve(positions),
        Map.of(),
        FEATURES_BY_ID,
        urlContext);

    return (PartialSurrenderChangeView) byType(result, LicenceOperation.PARTIAL_SURRENDER);
  }

  @Test
  void getChangeViews_buildsSubareaChangeView() {
    var currentLicencePosition = LicencePositionTestUtil.newBuilder().build();

    var currentChronologicalPosition = ChronologicalPositionTestUtil.live(
        currentLicencePosition,
        new SubareaOperation(FIRST_FEATURE_ID, List.of(), List.of()));

    var result = changeViewsFor(currentLicencePosition.getId(), FEATURES_BY_ID, currentChronologicalPosition);

    var expected = new SubareaChangeView(
        FEATURES_BY_ID.get(FIRST_FEATURE_ID).name(),
        List.of(),
        null,
        ChangeViewUrls.none()
    );
    assertThat(result).containsExactly(expected);
  }

  @Test
  void getChangeViews_whenSubareaBlockNameNotFound_usesUnknownBlock() {
    var currentLicencePosition = LicencePositionTestUtil.newBuilder().build();

    var currentChronologicalPosition = ChronologicalPositionTestUtil.live(
        currentLicencePosition,
        new SubareaOperation(FIRST_FEATURE_ID, List.of(), List.of()));

    var result = changeViewsFor(currentLicencePosition.getId(), Map.of(), currentChronologicalPosition);

    var subareaChangeView = (SubareaChangeView) byType(result, LicenceOperation.SUBAREA);
    assertThat(subareaChangeView.blockName()).isEqualTo("Unknown block");
  }

  @Test
  void getChangeViews_whenChangeSetsSubareaEquityForSeveralOrganisations_thenBuildsOneViewWithARowEach() {
    var currentLicencePosition = LicencePositionTestUtil.newBuilder().build();

    var currentChronologicalPosition = ChronologicalPositionTestUtil.live(
        currentLicencePosition,
        subareaSetEquityOperation(SET_EQUITY_ORG_ID, BigDecimal.valueOf(60)),
        subareaSetEquityOperation(TRANSFER_TO_ID, BigDecimal.valueOf(40)));

    var chronologicalPositions = List.of(currentChronologicalPosition);
    var result = LicencePositionChangeViewResolver.getChangeViews(
        currentLicencePosition.getId(),
        chronologicalPositions,
        LicencePositionStateResolver.resolve(chronologicalPositions),
        Map.of(SET_EQUITY_ORG_ID, SET_EQUITY_ORG_NAME, TRANSFER_TO_ID, TRANSFER_TO_NAME),
        FEATURES_BY_ID,
        null
    );

    var expected = new SubareaEquityChangeView(
        SHORT_SUBAREA_LABEL,
        List.of(
            new SetEquityRow(SET_EQUITY_ORG_NAME, BigDecimal.valueOf(60)),
            new SetEquityRow(TRANSFER_TO_NAME, BigDecimal.valueOf(40))),
        null,
        ChangeViewUrls.none()
    );
    assertThat(result).containsExactly(expected);
  }

  @Test
  void getChangeViews_whenSubareaEquityBlockAndOrganisationNamesNotFound_thenUsesUnknownBlockAndNotAvailable() {
    var currentLicencePosition = LicencePositionTestUtil.newBuilder().build();

    var currentChronologicalPosition = ChronologicalPositionTestUtil.live(
        currentLicencePosition,
        subareaSetEquityOperation(SET_EQUITY_ORG_ID, BigDecimal.valueOf(60)));

    var result = changeViewsFor(currentLicencePosition.getId(), Map.of(), currentChronologicalPosition);

    var expected = new SubareaEquityChangeView(
        "Unknown block - A",
        List.of(new SetEquityRow("Not available", BigDecimal.valueOf(60))),
        null,
        ChangeViewUrls.none()
    );
    assertThat(result).containsExactly(expected);
  }

  @Test
  void getChangeViews_whenExecutedSubareaEquityAddChange_thenCorrectLinksToExecutedSummaryAndUndoIsOffered() {
    var correction = LicenceCorrectionTestUtil.newBuilder().build();
    var licencePosition = LicencePositionTestUtil.newBuilder().build();
    var changeId = UUID.randomUUID().toString();
    var urlContext = PositionChangeUrlContext.forExecutedPosition(correction, licencePosition, POSITION_STAGED_PAYLOAD);

    var view = subareaEquityChangeView(changeId, LicencePositionChangeType.ADD_CHANGE, urlContext);

    var expected = new SubareaEquityChangeView(
        SHORT_SUBAREA_LABEL,
        List.of(new SetEquityRow(SET_EQUITY_ORG_NAME, BigDecimal.valueOf(75))),
        LicencePositionChangeType.ADD_CHANGE,
        new ChangeViewUrls(
            ReverseRouter.route(on(LicencePositionSubareaSetEquityController.class)
                .renderSummaryForPosition(new CorrectionPosition.Executed(correction, licencePosition), SUBAREA_KEY)),
            null,
            ReverseRouter.route(on(ChangeActionController.class)
                .undoChange(correction, changeId, null, null)),
            null,
            null,
            correctPositionUrl(correction.getId(), SET_EQUITY_POSITION_ID, UUID.fromString(changeId)),
            null
        )
    );
    assertThat(view).isEqualTo(expected);
  }

  @Test
  void getChangeViews_whenUntouchedExecutedSubareaEquityChange_thenRemoveIsOffered() {
    var changeId = UUID.randomUUID();
    var liveChange = LicencePositionChangeTestUtil.newBuilder().withId(changeId).build();
    var urlContext = PositionChangeUrlContext.forExecutedPosition(CORRECTION, LICENCE_POSITION, null);

    var view = subareaEquityChangeView(changeId.toString(), null, urlContext);

    var expected = new SubareaEquityChangeView(
        SHORT_SUBAREA_LABEL,
        List.of(new SetEquityRow(SET_EQUITY_ORG_NAME, BigDecimal.valueOf(75))),
        null,
        new ChangeViewUrls(
            null,
            ReverseRouter.route(on(ChangeActionController.class)
                .removeChange(CORRECTION, LICENCE_POSITION, liveChange, null, null)),
            null,
            null,
            null,
            correctPositionUrl(CORRECTION.getId(), SET_EQUITY_POSITION_ID, changeId),
            null
        )
    );
    assertThat(view).isEqualTo(expected);
  }

  @Test
  void getChangeViews_whenAddedPositionSubareaEquityAddChange_thenCorrectLinksToAddedSummaryForThatSubarea() {
    var correction = LicenceCorrectionTestUtil.newBuilder().build();
    var licencePositionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().build();
    var urlContext = PositionChangeUrlContext.forAddedPosition(correction, licencePositionStagedPayload);

    var view = subareaEquityChangeView(UUID.randomUUID().toString(), LicencePositionChangeType.ADD_CHANGE, urlContext);

    assertThat(view.urls().correct()).isEqualTo(ReverseRouter.route(on(LicencePositionSubareaSetEquityController.class)
        .renderSummaryForPosition(new CorrectionPosition.Staged(licencePositionStagedPayload), SUBAREA_KEY)));
  }

  private SubareaEquityChangeView subareaEquityChangeView(
      String changeId,
      String changeType,
      PositionChangeUrlContext urlContext
  ) {
    var currentLicencePosition = LicencePositionTestUtil.newBuilder().withId(SET_EQUITY_POSITION_ID).build();

    var change = new PositionChange(
        changeId,
        1,
        changeType,
        List.of(subareaSetEquityOperation(SET_EQUITY_ORG_ID, BigDecimal.valueOf(75))));
    var currentChronologicalPosition = ChronologicalPosition.fromLicencePosition(
        currentLicencePosition,
        currentLicencePosition.getLicenceTransaction().getRegulatorReference(),
        currentLicencePosition.getPositionDate(),
        currentLicencePosition.getPositionDateOrder(),
        List.of(change));

    var chronologicalPositions = List.of(currentChronologicalPosition);
    var result = LicencePositionChangeViewResolver.getChangeViews(
        currentLicencePosition.getId(),
        chronologicalPositions,
        LicencePositionStateResolver.resolve(chronologicalPositions),
        Map.of(SET_EQUITY_ORG_ID, SET_EQUITY_ORG_NAME),
        FEATURES_BY_ID,
        urlContext
    );

    return (SubareaEquityChangeView) byType(result, LicenceOperation.SUBAREA_SET_EQUITY);
  }

  private static SubareaSetEquityOperation subareaSetEquityOperation(int organisationId, BigDecimal equity) {
    return LicenceOperation.newSubareaSetEquityOperation()
        .withBlockFeatureId(FIRST_FEATURE_ID)
        .withSubarea(SUBAREA_A)
        .withTransferTo(organisationId)
        .withEquity(equity)
        .build();
  }

  private static List<LicencePositionChangeView> changeViewsFor(
      UUID currentPositionId,
      Map<UUID, FeatureSummary> featuresById,
      ChronologicalPosition... chronologicalPositions
  ) {
    var positions = List.of(chronologicalPositions);

    return LicencePositionChangeViewResolver.getChangeViews(
        currentPositionId,
        positions,
        LicencePositionStateResolver.resolve(positions),
        Map.of(),
        featuresById,
        null
    );
  }


  @Test
  void getChangeViews_whenMultipleOrderableChangeTypes_populatesCorrectChangeOrderUrlForEachChange() {
    var correction = LicenceCorrectionTestUtil.newBuilder().build();
    var positionId = UUID.randomUUID();
    var licencePosition = LicencePositionTestUtil.newBuilder().withId(positionId).build();
    var setEquityChangeId = UUID.randomUUID();
    var partialSurrenderChangeId = UUID.randomUUID();
    var setEquityLiveChange = LicencePositionChangeTestUtil.newBuilder().withId(setEquityChangeId).build();
    var partialSurrenderLiveChange = LicencePositionChangeTestUtil.newBuilder()
        .withId(partialSurrenderChangeId)
        .build();

    var result = changeOrderChangeViews(
        positionId,
        List.of(setEquityChange(setEquityChangeId.toString()),
            partialSurrenderChange(partialSurrenderChangeId.toString())),
        PositionChangeUrlContext.forExecutedPosition(correction, licencePosition, null)
    );

    assertThat(result)
        .extracting(LicencePositionChangeView::urls)
        .containsExactly(
            new ChangeViewUrls(
                null,
                ReverseRouter.route(on(ChangeActionController.class).removeChange(
                    correction, licencePosition, setEquityLiveChange, null, null)),
                null,
                null,
                ReverseRouter.route(on(CorrectChangeOrderController.class)
                    .renderCorrectChangeOrder(correction, positionId, setEquityChangeId)),
                correctPositionUrl(correction.getId(), positionId, setEquityChangeId),
                null),
            new ChangeViewUrls(
                ReverseRouter.route(on(PartialSurrenderTaskListController.class).renderForCorrectingChange(
                    correction, licencePosition, partialSurrenderLiveChange, null)),
                ReverseRouter.route(on(ChangeActionController.class)
                    .removeChange(
                        correction, licencePosition, partialSurrenderLiveChange, null, null)),
                null,
                null,
                ReverseRouter.route(on(CorrectChangeOrderController.class)
                    .renderCorrectChangeOrder(correction, positionId, partialSurrenderChangeId)),
                correctPositionUrl(correction.getId(), positionId, partialSurrenderChangeId),
                ReverseRouter.route(on(PartialSurrenderReviewAndSubmitController.class).renderReviewAndSubmitForCorrectingChange(
                    correction, licencePosition, partialSurrenderLiveChange, null))));
  }

  @Test
  void getChangeViews_whenTwoSubareaChanges_retainsBothCardsInOrderWithOwnReorderUrls() {
    var correction = LicenceCorrectionTestUtil.newBuilder().build();
    var positionId = UUID.randomUUID();
    var licencePosition = LicencePositionTestUtil.newBuilder().withId(positionId).build();
    var firstChangeId = UUID.randomUUID();
    var secondChangeId = UUID.randomUUID();

    var result = changeOrderChangeViews(
        positionId,
        List.of(
            new PositionChange(firstChangeId.toString(), 1, null, List.of(new SubareaOperation(FIRST_FEATURE_ID, List.of(), List.of()))),
            new PositionChange(secondChangeId.toString(), 2, null, List.of(new SubareaOperation(SECOND_FEATURE_ID, List.of(), List.of())))
        ),
        PositionChangeUrlContext.forExecutedPosition(correction, licencePosition, null)
    );

    assertThat(result)
        .extracting(LicencePositionChangeView::type, LicencePositionChangeView::urls)
        .containsExactly(
            tuple(LicenceOperation.SUBAREA, new ChangeViewUrls(
                ReverseRouter.route(on(SubareaChangeReviewController.class).renderLiveReview(
                    correction,
                    licencePosition,
                    new LicencePositionChange(firstChangeId),
                    null
                )),
                ReverseRouter.route(on(ChangeActionController.class).removeChange(
                    correction,
                    licencePosition,
                    new LicencePositionChange(firstChangeId),
                    null,
                    null
                )),
                null,
                null,
                ReverseRouter.route(on(CorrectChangeOrderController.class)
                    .renderCorrectChangeOrder(correction, positionId, firstChangeId)),
                correctPositionUrl(correction.getId(), positionId, firstChangeId),
                ReverseRouter.route(on(SubareaChangeReviewController.class).renderLiveReview(
                    correction,
                    licencePosition,
                    new LicencePositionChange(firstChangeId),
                    null
                ))
            )),
            tuple(LicenceOperation.SUBAREA, new ChangeViewUrls(
                ReverseRouter.route(on(SubareaChangeReviewController.class).renderLiveReview(
                    correction,
                    licencePosition,
                    new LicencePositionChange(secondChangeId),
                    null
                )),
                ReverseRouter.route(on(ChangeActionController.class).removeChange(
                    correction,
                    licencePosition,
                    new LicencePositionChange(secondChangeId),
                    null,
                    null
                )),
                null,
                null,
                ReverseRouter.route(on(CorrectChangeOrderController.class)
                    .renderCorrectChangeOrder(correction, positionId, secondChangeId)),
                correctPositionUrl(correction.getId(), positionId, secondChangeId),
                ReverseRouter.route(on(SubareaChangeReviewController.class).renderLiveReview(
                    correction,
                    licencePosition,
                    new LicencePositionChange(secondChangeId),
                    null
                ))
            ))
        );
  }

  @Test
  void getChangeViews_whenOnlyOneOrderableChangeType_hasNoCorrectChangeOrderUrl() {
    var correction = LicenceCorrectionTestUtil.newBuilder().build();
    var positionId = UUID.randomUUID();
    var licencePosition = LicencePositionTestUtil.newBuilder().withId(positionId).build();
    var changeId = UUID.randomUUID();
    var change = LicencePositionChangeTestUtil.newBuilder().withId(changeId).build();

    var result = changeOrderChangeViews(
        positionId,
        List.of(setEquityChange(changeId.toString())),
        PositionChangeUrlContext.forExecutedPosition(correction, licencePosition, null)
    );

    assertThat(result)
        .singleElement()
        .extracting(LicencePositionChangeView::urls)
        .isEqualTo(new ChangeViewUrls(
            null,
            ReverseRouter.route(on(ChangeActionController.class).removeChange(
                correction, licencePosition, change, null, null)),
            null,
            null,
            null,
            correctPositionUrl(correction.getId(), positionId, changeId),
            null));
  }

  @ParameterizedTest
  @MethodSource("hiddenOperations")
  void getChangeViews_whenAHiddenChangeAccompaniesASingleOrderableChange_hasNoCorrectChangeOrderUrl(
      LicenceOperation hiddenOperation
  ) {
    var correction = LicenceCorrectionTestUtil.newBuilder().build();
    var positionId = UUID.randomUUID();
    var licencePosition = LicencePositionTestUtil.newBuilder().withId(positionId).build();
    var changeId = UUID.randomUUID();
    var change = LicencePositionChangeTestUtil.newBuilder().withId(changeId).build();

    var result = changeOrderChangeViews(
        positionId,
        List.of(
            setEquityChange(changeId.toString()),
            new PositionChange(UUID.randomUUID().toString(), 2, null, List.of(hiddenOperation))),
        PositionChangeUrlContext.forExecutedPosition(correction, licencePosition, null)
    );

    assertThat(result)
        .singleElement()
        .extracting(LicencePositionChangeView::urls)
        .isEqualTo(new ChangeViewUrls(
            null,
            ReverseRouter.route(on(ChangeActionController.class).removeChange(
                correction, licencePosition, change, null, null)),
            null,
            null,
            null,
            correctPositionUrl(correction.getId(), positionId, changeId),
            null));
  }

  @Test
  void getChangeViews_whenChangeIsRemoved_hasNoCorrectChangeOrderUrlForThatChange() {
    var correction = LicenceCorrectionTestUtil.newBuilder().build();
    var positionId = UUID.randomUUID();
    var licencePosition = LicencePositionTestUtil.newBuilder().withId(positionId).build();
    var administratorChangeId = UUID.randomUUID();

    var result = changeOrderChangeViews(
        positionId,
        List.of(setEquityChange(UUID.randomUUID().toString()),
            partialSurrenderChange(UUID.randomUUID().toString()),
            administratorChange(administratorChangeId.toString(), LicencePositionChangeType.REMOVE_CHANGE)),
        PositionChangeUrlContext.forExecutedPosition(correction, licencePosition, null)
    );

    assertThat(result)
        .filteredOn(view -> view.type().equals(LicenceOperation.LICENCE_ADMINISTRATOR))
        .singleElement()
        .extracting(LicencePositionChangeView::urls)
        .isEqualTo(new ChangeViewUrls(
            null,
            null,
            null,
            ReverseRouter.route(on(ChangeActionController.class)
                .undoChange(correction, administratorChangeId.toString(), null, null)),
            null,
            null,
            null));
  }

  @Test
  void getChangeViews_whenNoUrlContext_hasNoCorrectChangeOrderUrl() {
    var positionId = UUID.randomUUID();

    var result = changeOrderChangeViews(
        positionId,
        List.of(setEquityChange(UUID.randomUUID().toString()),
            partialSurrenderChange(UUID.randomUUID().toString())),
        null
    );

    assertThat(result)
        .extracting(LicencePositionChangeView::urls)
        .containsOnly(ChangeViewUrls.none());
  }

  private static List<LicencePositionChangeView> changeOrderChangeViews(
      UUID positionId,
      List<PositionChange> changes,
      PositionChangeUrlContext urlContext
  ) {
    var positions = List.of(ChronologicalPositionTestUtil.newBuilder()
        .withId(positionId)
        .withChanges(changes)
        .build());

    return LicencePositionChangeViewResolver.getChangeViews(
        positionId,
        positions,
        LicencePositionStateResolver.resolve(positions),
        Map.of(JOINING_ID, JOINING_NAME, SET_EQUITY_ORG_ID, SET_EQUITY_ORG_NAME),
        FEATURES_BY_ID,
        urlContext);
  }

  private static String correctPositionUrl(UUID correctionId, UUID positionId, UUID changeId) {
    return ReverseRouter.route(on(CorrectPositionChangeTypeController.class)
        .renderMoveChangeTypePosition(correctionId, positionId, changeId, null));
  }

  private static PositionChange administratorChange(String changeId, String changeType) {
    return PositionChangeTestUtil.newBuilder()
        .withChangeId(changeId)
        .withChangeOrder(1)
        .withChangeType(changeType)
        .withAdministratorOperation(JOINING_ID)
        .build();
  }

  private static PositionChange setEquityChange(String changeId) {
    return PositionChangeTestUtil.newBuilder()
        .withChangeId(changeId)
        .withChangeOrder(2)
        .withSetEquityOperation(SET_EQUITY_ORG_ID, BigDecimal.valueOf(75))
        .build();
  }

  private static PositionChange partialSurrenderChange(String changeId) {
    return PositionChangeTestUtil.newBuilder()
        .withChangeId(changeId)
        .withChangeOrder(3)
        .withOperations(List.of(LicenceOperation.newPartialSurrenderOperation()
            .withSurrenderedFeatureIds(List.of(FIRST_FEATURE_ID))
            .withSurrenderDetails(Map.of(FIRST_FEATURE_ID, new SurrenderDetails(
                BlockSurrenderType.FULL_SURRENDER,
                UUID.randomUUID(),
                List.of(FIRST_FEATURE_ID)
            )))
            .build()))
        .build();
  }

  @Test
  void getChangeViews_returnsAViewPerChangeInChangeOrder() {
    var positionId = UUID.randomUUID();

    var result = changeOrderChangeViews(positionId, List.of(
        administratorChange(UUID.randomUUID().toString(), null),
        setEquityChange(UUID.randomUUID().toString()),
        partialSurrenderChange(UUID.randomUUID().toString())), null);

    assertThat(result)
        .extracting(LicencePositionChangeView::type)
        .containsExactly(
            LicenceOperation.LICENCE_ADMINISTRATOR,
            LicenceOperation.SET_EQUITY,
            LicenceOperation.PARTIAL_SURRENDER);
  }

  @Test
  void getChangeViews_whenTwoChangesShareAnOperationType_doesNotMergeThem() {
    var positionId = UUID.randomUUID();

    var result = changeOrderChangeViews(positionId, List.of(
        setEquityChange(UUID.randomUUID().toString()),
        setEquityChange(UUID.randomUUID().toString())), null);

    var expectedView = new SetEquityChangeView(
        List.of(new SetEquityRow(SET_EQUITY_ORG_NAME, BigDecimal.valueOf(75))),
        null,
        ChangeViewUrls.none());
    assertThat(result).containsExactly(expectedView, expectedView);
  }

  @Test
  void getChangeViewsByChangeId_keysEachChangesViewsByTheChangeTheyBelongTo() {
    var positionId = UUID.randomUUID();
    var administratorChangeId = UUID.randomUUID().toString();
    var setEquityChangeId = UUID.randomUUID().toString();

    var positions = List.of(ChronologicalPositionTestUtil.newBuilder()
        .withId(positionId)
        .withChanges(List.of(
            administratorChange(administratorChangeId, null),
            setEquityChange(setEquityChangeId)))
        .build());

    var result = LicencePositionChangeViewResolver.getChangeViewsByChangeId(
        positionId,
        positions,
        LicencePositionStateResolver.resolve(positions),
        Map.of(JOINING_ID, JOINING_NAME, SET_EQUITY_ORG_ID, SET_EQUITY_ORG_NAME),
        FEATURES_BY_ID,
        null);

    assertThat(result).containsExactly(
        Map.entry(administratorChangeId, List.of(new AdministratorChangeView(
            null, JOINING_NAME, administratorChangeId, null, ChangeViewUrls.none()))),
        Map.entry(setEquityChangeId, List.of(new SetEquityChangeView(
            List.of(new SetEquityRow(SET_EQUITY_ORG_NAME, BigDecimal.valueOf(75))), null, ChangeViewUrls.none()))));
  }

  private static LicencePositionChangeView byType(List<LicencePositionChangeView> views, String type) {
    return views.stream()
        .filter(view -> view.type().equals(type))
        .findFirst()
        .orElseThrow();
  }

  @Test
  void getOrderableChangeLabels_labelsSubareaByFeatureNameAndOtherChangesByDisplayName() {
    var subareaChangeId = UUID.randomUUID();
    var subareaChange = new PositionChange(
        subareaChangeId.toString(), 1, null, List.of(new SubareaOperation(FIRST_FEATURE_ID, List.of(), List.of())));

    var administratorOperation = LicenceOperation.newAdministratorChange().withOperator(JOINING_ID).build();
    var administratorChangeId = UUID.randomUUID();
    var administratorChange = new PositionChange(
        administratorChangeId.toString(), 2, null, List.of(administratorOperation));

    var result = LicencePositionChangeViewResolver.getOrderableChangeLabels(
        List.of(subareaChange, administratorChange), FEATURES_BY_ID);

    assertThat(result).containsExactly(
        entry(subareaChangeId, "Subarea change – 30/1a"),
        entry(administratorChangeId, administratorOperation.displayName()));
  }

  @Test
  void getOrderableChangeLabels_whenSubareaFeatureNameMissing_usesUnknownBlock() {
    var changeId = UUID.randomUUID();
    var change = new PositionChange(
        changeId.toString(), 1, null, List.of(new SubareaOperation(UUID.randomUUID(), List.of(), List.of())));

    var result = LicencePositionChangeViewResolver.getOrderableChangeLabels(List.of(change), Map.of());

    assertThat(result).containsExactly(entry(changeId, "Subarea change – Unknown block"));
  }

  @Test
  void getOrderableChangeLabels_whenSubareaSetEquityChange_thenLabelsByBlockAndSubarea() {
    var changeId = UUID.randomUUID();
    var change = new PositionChange(
        changeId.toString(), 1, null, List.of(subareaSetEquityOperation(SET_EQUITY_ORG_ID, BigDecimal.TEN)));

    var result = LicencePositionChangeViewResolver.getOrderableChangeLabels(List.of(change), FEATURES_BY_ID);

    assertThat(result).containsExactly(entry(changeId, "Subarea set equity – " + SUBAREA_LABEL));
  }

  @Test
  void getOrderableChangeLabels_whenSubareaTransferEquityChange_thenLabelsByBlockAndSubarea() {
    var changeId = UUID.randomUUID();
    var subareaTransferEquityOperation = LicenceOperation.newSubareaTransferEquityOperation()
        .withBlockFeatureId(FIRST_FEATURE_ID)
        .withSubarea(SUBAREA_A)
        .withTransferFrom(TRANSFER_FROM_ID)
        .withTransferTo(TRANSFER_TO_ID)
        .withEquity(BigDecimal.TEN)
        .build();
    var change = new PositionChange(changeId.toString(), 1, null, List.of(subareaTransferEquityOperation));

    var result = LicencePositionChangeViewResolver.getOrderableChangeLabels(List.of(change), FEATURES_BY_ID);

    assertThat(result).containsExactly(entry(changeId, "Subarea transfer equity – " + SUBAREA_LABEL));
  }

  @Test
  void getOrderableChangeLabels_whenSubareaEndChange_thenLabelsByBlock() {
    var changeId = UUID.randomUUID();
    var subareaEndOperation = LicenceOperation.newSubareaEndOperation()
        .withBlockFeatureId(FIRST_FEATURE_ID)
        .withEndedSubarea(new SubareaDetails(SECOND_FEATURE_ID, "Subarea A", "A"))
        .build();
    var change = new PositionChange(changeId.toString(), 1, null, List.of(subareaEndOperation));

    var result = LicencePositionChangeViewResolver.getOrderableChangeLabels(List.of(change), FEATURES_BY_ID);

    assertThat(result).containsExactly(entry(changeId, "Subarea end change – 30/1a"));
  }

  @Test
  void getOrderableChangeLabels_excludesNonOrderableChanges() {
    var orderableChangeId = UUID.randomUUID();
    var orderableChange = new PositionChange(
        orderableChangeId.toString(), 1, null, List.of(new SubareaOperation(FIRST_FEATURE_ID, List.of(), List.of())));

    var removedChange = new PositionChange(
        UUID.randomUUID().toString(), 2, LicencePositionChangeType.REMOVE_CHANGE,
        List.of(new SubareaOperation(SECOND_FEATURE_ID, List.of(), List.of())));

    var emptyChange = new PositionChange(UUID.randomUUID().toString(), 3, null, List.of());

    var result = LicencePositionChangeViewResolver.getOrderableChangeLabels(
        List.of(orderableChange, removedChange, emptyChange), FEATURES_BY_ID);

    assertThat(result).containsExactly(entry(orderableChangeId, "Subarea change – 30/1a"));
  }

  @ParameterizedTest
  @MethodSource("hiddenOperations")
  void getOrderableChangeLabels_excludesHiddenChanges(LicenceOperation hiddenOperation) {
    var orderableChangeId = UUID.randomUUID();
    var orderableChange = new PositionChange(
        orderableChangeId.toString(), 1, null, List.of(new SubareaOperation(FIRST_FEATURE_ID, List.of(), List.of())));

    var hiddenChange = new PositionChange(UUID.randomUUID().toString(), 2, null, List.of(hiddenOperation));

    var result = LicencePositionChangeViewResolver.getOrderableChangeLabels(
        List.of(orderableChange, hiddenChange), FEATURES_BY_ID);

    assertThat(result).containsExactly(entry(orderableChangeId, "Subarea change – 30/1a"));
  }

  @ParameterizedTest
  @MethodSource("hiddenOperations")
  void getChangeViews_whenAChangeCarriesAHiddenOperation_thenItProducesNoViewAndLeavesOtherChangesAlone(
      LicenceOperation hiddenOperation
  ) {
    var positionId = UUID.randomUUID();
    var administratorChangeId = UUID.randomUUID().toString();

    var result = changeOrderChangeViews(
        positionId,
        List.of(
            administratorChange(administratorChangeId, null),
            new PositionChange(UUID.randomUUID().toString(), 2, null, List.of(hiddenOperation))),
        null
    );

    assertThat(result).containsExactly(
        new AdministratorChangeView(null, JOINING_NAME, administratorChangeId, null, ChangeViewUrls.none())
    );
  }

  private static Stream<LicenceOperation> hiddenOperations() {
    return Stream.of(
        LicenceOperation.newBlockCreateOperation().withFeatureIds(List.of(FIRST_FEATURE_ID)).build(),
        LicenceOperation.newBlockRedefinitionOperation()
            .withReplacedFeatureIds(List.of(FIRST_FEATURE_ID))
            .build(),
        LicenceOperation.newBlockEndOperation().withEndedFeatureIds(List.of(FIRST_FEATURE_ID)).build(),
        LicenceOperation.newSubareaCreateOperation()
            .withBlockFeatureId(FIRST_FEATURE_ID)
            .withCreatedSubareas(List.of(new SubareaDetails(SECOND_FEATURE_ID, "Subarea A", "A")))
            .build()
    );
  }
}
