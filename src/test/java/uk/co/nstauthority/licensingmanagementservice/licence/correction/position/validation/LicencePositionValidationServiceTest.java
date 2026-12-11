package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.validation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Month;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.fivium.gisframework.feature.Line;
import uk.co.fivium.gisframework.relationship.BoundingBox;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceStatusType;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.partialsurrender.PartialSurrenderValidator;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareaend.SubareaEndValidator;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.BlockCreateOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.BlockEndOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenceOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaCreateOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaDetails;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaEndOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaSetEquityOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.util.LicencePositionStateResolver;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.ChronologicalPosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.ChronologicalPositionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.LicencePositionState;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.PositionChange;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.ResolvedStates;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadChangeType;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.LicencePositionChangeType;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.LicencePositionPayload;

@ExtendWith(MockitoExtension.class)
class LicencePositionValidationServiceTest {

  private static final LocalDate POSITION_DATE = LocalDate.of(2026, Month.JUNE, 18);
  private static final UUID BLOCK_FEATURE_ID = UUID.randomUUID();
  private static final SubareaDetails SUBAREA_A = new SubareaDetails(UUID.randomUUID(), "Subarea A", "A");
  private static final SubareaDetails SUBAREA_B = new SubareaDetails(UUID.randomUUID(), "Subarea B", "B");

  @Mock
  private PartialSurrenderValidator partialSurrenderValidator;

  @Mock
  private SpatialStateValidator spatialStateValidator;

  @Mock
  private SubareaEndValidator subareaEndValidator;

  @InjectMocks
  private LicencePositionValidationService service;

  @ParameterizedTest
  @NullSource
  @ValueSource(strings = {
      LicencePositionChangeType.ADD_CHANGE,
      LicencePositionChangeType.UPDATE_CHANGE_OPERATIONS,
      LicencePositionChangeType.UPDATE_CHANGE_ORDER
  })
  void validate_whenStagedPartialSurrenderHasFormErrors_thenFormErrorsReturnedAndBlockLinesNotLoaded(String changeType) {
    var blockFeatureId = UUID.randomUUID();
    var surrender = LicenceOperation.newPartialSurrenderOperation()
        .withSurrenderedFeatureIds(List.of(blockFeatureId))
        .build();
    var surrenderChange = change(changeType, surrender);
    var position = position(
        UUID.randomUUID(),
        POSITION_DATE,
        change(null, blockCreate(blockFeatureId)),
        surrenderChange,
        licenseeChange()
    );
    var positions = List.of(position);
    var corrections = List.of(stagedPayloadFor(addChange(surrenderChange.changeId())));
    when(partialSurrenderValidator.validateForms(surrender, LicencePositionState.EMPTY.withBlock(blockFeatureId, List.of())))
        .thenReturn(List.of("Surrender error"));

    var errors = service.validate(positions, LicencePositionStateResolver.resolve(positions), corrections, LicenceType.CARBON_STORAGE, LicenceStatusType.EXTANT);

    assertThat(errors).containsExactly(new PositionValidationError(
        position.id(),
        position.positionName(),
        surrenderChange.changeId(),
        LicenceOperation.PARTIAL_SURRENDER,
        "Surrender error"
    ));
    verify(partialSurrenderValidator, never()).getBlockLineBoundingBoxes(any());
  }

  @Test
  void validate_whenStagedPartialSurrendersHaveValidForms_thenBlockLinesForTheirDatesLoadedOnceAndErrorsReturnedInPositionOrder() {
    var blockFeatureId = UUID.randomUUID();
    var firstSurrender = LicenceOperation.newPartialSurrenderOperation()
        .withSurrenderedFeatureIds(List.of(blockFeatureId))
        .build();
    var firstSurrenderChange = change(LicencePositionChangeType.ADD_CHANGE, firstSurrender);
    var secondSurrender = LicenceOperation.newPartialSurrenderOperation()
        .withSurrenderedFeatureIds(List.of(blockFeatureId, UUID.randomUUID()))
        .build();
    var secondSurrenderChange = change(LicencePositionChangeType.ADD_CHANGE, secondSurrender);
    var thirdSurrender = LicenceOperation.newPartialSurrenderOperation()
        .withSurrenderedFeatureIds(List.of(UUID.randomUUID()))
        .build();
    var thirdSurrenderChange = change(LicencePositionChangeType.ADD_CHANGE, thirdSurrender);
    var first = position(
        UUID.randomUUID(),
        POSITION_DATE,
        change(null, blockCreate(blockFeatureId)),
        firstSurrenderChange,
        licenseeChange()
    );
    var second = position(UUID.randomUUID(), POSITION_DATE.plusDays(1), secondSurrenderChange);
    var third = position(UUID.randomUUID(), POSITION_DATE.plusDays(2), thirdSurrenderChange);
    var positions = List.of(first, second, third);
    var states = LicencePositionStateResolver.resolve(positions);
    var corrections = List.of(
        stagedPayloadFor(addChange(firstSurrenderChange.changeId())),
        stagedPayloadFor(addChange(secondSurrenderChange.changeId())),
        stagedPayloadFor(addChange(thirdSurrenderChange.changeId()))
    );
    var stateGoingIntoFirstSurrender = LicencePositionState.EMPTY.withBlock(blockFeatureId, List.of());
    when(partialSurrenderValidator.validateForms(firstSurrender, stateGoingIntoFirstSurrender))
        .thenReturn(List.of());
    when(partialSurrenderValidator.validateForms(secondSurrender, states.previousState(second.id())))
        .thenReturn(List.of("Form error"));
    when(partialSurrenderValidator.validateForms(thirdSurrender, states.previousState(third.id())))
        .thenReturn(List.of());
    var surrenderDates = Set.of(POSITION_DATE, POSITION_DATE.plusDays(1), POSITION_DATE.plusDays(2));
    var blockLines = Map.of(new Line(), new BoundingBox(0, 0, 1, 1));
    when(partialSurrenderValidator.getBlockLineBoundingBoxes(surrenderDates)).thenReturn(blockLines);
    when(partialSurrenderValidator.validateSpatially(
        firstSurrender,
        stateGoingIntoFirstSurrender,
        POSITION_DATE,
        firstSurrenderChange.changeId(),
        blockLines
    )).thenReturn(List.of("First overlap error"));
    when(partialSurrenderValidator.validateSpatially(
        thirdSurrender,
        states.previousState(third.id()),
        POSITION_DATE.plusDays(2),
        thirdSurrenderChange.changeId(),
        blockLines
    )).thenReturn(List.of("Third overlap error"));

    var errors = service.validate(positions, states, corrections, LicenceType.CARBON_STORAGE, LicenceStatusType.EXTANT);

    assertThat(errors).containsExactly(
        surrenderError(first, firstSurrenderChange, "First overlap error"),
        surrenderError(second, secondSurrenderChange, "Form error"),
        surrenderError(third, thirdSurrenderChange, "Third overlap error")
    );
    verify(partialSurrenderValidator).getBlockLineBoundingBoxes(surrenderDates);
  }

  @Test
  void validate_whenCorrectionRemovesPartialSurrender_thenRemovedSurrenderNotValidated() {
    var blockFeatureId = UUID.randomUUID();
    var surrender = LicenceOperation.newPartialSurrenderOperation()
        .withSurrenderedFeatureIds(List.of(blockFeatureId))
        .build();
    var removedSurrender = change(LicencePositionChangeType.REMOVE_CHANGE, surrender);
    var position = position(
        UUID.randomUUID(),
        POSITION_DATE,
        change(null, blockCreate(blockFeatureId)),
        removedSurrender
    );
    var positions = List.of(position);
    var corrections = List.of(stagedPayloadFor(
        LicencePositionChangeType.removeChange().withChangeId(removedSurrender.changeId()).build()));

    service.validate(positions, LicencePositionStateResolver.resolve(positions), corrections, LicenceType.CARBON_STORAGE, LicenceStatusType.EXTANT);

    verifyNoInteractions(partialSurrenderValidator);
  }

  @Test
  void validate_whenStagedSpatialChange_thenLiveSubareaEndCheckedAgainstStateGoingIntoItAndErrorsReturned() {
    var blockFeatureId = UUID.randomUUID();
    var subareaEnd = new SubareaEndOperation(blockFeatureId, SUBAREA_A);
    var liveSubareaEndChange = new PositionChange(
        UUID.randomUUID().toString(),
        1,
        null,
        List.of(blockCreate(blockFeatureId), subareaEnd)
    );
    var stagedBlockCreate = change(LicencePositionChangeType.ADD_CHANGE, blockCreate(UUID.randomUUID()));
    var position = position(UUID.randomUUID(), POSITION_DATE, liveSubareaEndChange, stagedBlockCreate, licenseeChange());
    var positions = List.of(position);
    var corrections = List.of(stagedPayloadFor(addChange(stagedBlockCreate.changeId())));
    when(subareaEndValidator.validate(subareaEnd, LicencePositionState.EMPTY.withBlock(blockFeatureId, List.of())))
        .thenReturn(List.of("Subarea end error"));

    var errors = service.validate(positions, LicencePositionStateResolver.resolve(positions), corrections, LicenceType.CARBON_STORAGE, LicenceStatusType.EXTANT);

    assertThat(errors).containsExactly(new PositionValidationError(
        position.id(),
        position.positionName(),
        liveSubareaEndChange.changeId(),
        LicenceOperation.SUBAREA_END,
        "Subarea end error"
    ));
  }

  @Test
  void validate_whenOnlyAnotherSpatialChangeIsStaged_thenUntouchedSurrenderOnlyCheckedForLastBlock() {
    var blockFeatureId = UUID.randomUUID();
    var liveSurrender = LicenceOperation.newPartialSurrenderOperation()
        .withSurrenderedFeatureIds(List.of(blockFeatureId))
        .build();
    var liveSurrenderChange = change(null, liveSurrender);
    var stagedBlockCreate = change(LicencePositionChangeType.ADD_CHANGE, blockCreate(UUID.randomUUID()));
    var position = position(
        UUID.randomUUID(),
        POSITION_DATE,
        change(null, blockCreate(blockFeatureId)),
        liveSurrenderChange,
        stagedBlockCreate,
        licenseeChange()
    );
    var positions = List.of(position);
    var corrections = List.of(stagedPayloadFor(addChange(stagedBlockCreate.changeId())));
    when(partialSurrenderValidator.validateAtLeastOneBlockLeftAfterPartialSurrender(
        liveSurrender,
        LicencePositionState.EMPTY.withBlock(blockFeatureId, List.of())
    )).thenReturn(List.of("Last block error"));

    var errors = service.validate(positions, LicencePositionStateResolver.resolve(positions), corrections, LicenceType.CARBON_STORAGE, LicenceStatusType.EXTANT);

    assertThat(errors).containsExactly(surrenderError(position, liveSurrenderChange, "Last block error"));
    verify(partialSurrenderValidator, never()).validateForms(any(), any());
    verify(partialSurrenderValidator, never()).getBlockLineBoundingBoxes(any());
  }

  @Test
  void validate_whenCorrectionRemovesSubareaEnd_thenRemovedSubareaEndNotValidated() {
    var removedSubareaEnd = change(
        LicencePositionChangeType.REMOVE_CHANGE,
        new SubareaEndOperation(BLOCK_FEATURE_ID, SUBAREA_A)
    );
    var position = position(UUID.randomUUID(), POSITION_DATE, removedSubareaEnd);
    var positions = List.of(position);
    var corrections = List.of(stagedPayloadFor(
        LicencePositionChangeType.removeChange().withChangeId(removedSubareaEnd.changeId()).build()));

    service.validate(positions, LicencePositionStateResolver.resolve(positions), corrections, LicenceType.CARBON_STORAGE, LicenceStatusType.EXTANT);

    verifyNoInteractions(subareaEndValidator);
  }

  @Test
  void validate_whenStagedSubareaTransferIsCoveredByAnEarlierTransferInTheChange_thenReturnsNoErrors() {
    var setEquityPosition = position(UUID.randomUUID(), LocalDate.of(2026, Month.JUNE, 18), subareaSetEquityChange(SUBAREA_A));
    var transfers = subareaTransferEquityChange(subareaTransferEquity(1, 2, "60"), subareaTransferEquity(2, 3, "50"));
    var transferPosition = position(UUID.randomUUID(), LocalDate.of(2026, Month.JULY, 9), transfers);
    var positions = List.of(subareasCreatedPosition(), setEquityPosition, transferPosition);
    var corrections = List.of(stagedPayloadFor(addChange(transfers.changeId())));

    var errors = service.validate(positions, LicencePositionStateResolver.resolve(positions), corrections, LicenceType.SEAWARD_PRODUCTION, LicenceStatusType.EXTANT);

    assertThat(errors).isEmpty();
  }

  @Test
  void validate_whenStagedSubareaTransferIsMoreThanHeldGoingIntoIt_thenReturnsInsufficientEquityError() {
    var setEquityPosition = position(UUID.randomUUID(), LocalDate.of(2026, Month.JUNE, 18), subareaSetEquityChange(SUBAREA_A));
    var transfers = subareaTransferEquityChange(subareaTransferEquity(1, 2, "60"), subareaTransferEquity(2, 3, "70"));
    var transferPosition = position(UUID.randomUUID(), LocalDate.of(2026, Month.JULY, 9), transfers);
    var positions = List.of(subareasCreatedPosition(), setEquityPosition, transferPosition);
    var corrections = List.of(stagedPayloadFor(addChange(transfers.changeId())));

    var errors = service.validate(positions, LicencePositionStateResolver.resolve(positions), corrections, LicenceType.SEAWARD_PRODUCTION, LicenceStatusType.EXTANT);

    assertThat(errors).containsExactly(new PositionValidationError(
        transferPosition.id(),
        transferPosition.positionName(),
        transfers.changeId(),
        null,
        EquityOperationRule.INSUFFICIENT_EQUITY_TO_TRANSFER.getMessage()
    ));
  }

  @Test
  void validate_whenStagedSubareaTransferLeavesNoEquityWithoutWithdrawalAnswer_thenReturnsWithdrawalDecisionError() {
    var setEquityPosition = position(UUID.randomUUID(), LocalDate.of(2026, Month.JUNE, 18), subareaSetEquityChange(SUBAREA_A));
    var transfers = subareaTransferEquityChange(subareaTransferEquity(1, 2, "40"), subareaTransferEquity(1, 2, "60"));
    var transferPosition = position(UUID.randomUUID(), LocalDate.of(2026, Month.JULY, 9), transfers);
    var positions = List.of(subareasCreatedPosition(), setEquityPosition, transferPosition);
    var corrections = List.of(stagedPayloadFor(addChange(transfers.changeId())));

    var errors = service.validate(positions, LicencePositionStateResolver.resolve(positions), corrections, LicenceType.SEAWARD_PRODUCTION, LicenceStatusType.EXTANT);

    assertThat(errors).containsExactly(new PositionValidationError(
        transferPosition.id(),
        transferPosition.positionName(),
        transfers.changeId(),
        null,
        SubareaEquityPositionRule.WITHDRAWAL_DECISION_REQUIRED.getMessage()
    ));
  }

  @Test
  void validate_whenStagedSubareaTransferLeavesNoEquityWithWithdrawalAnswer_thenReturnsNoErrors() {
    var setEquityPosition = position(UUID.randomUUID(), LocalDate.of(2026, Month.JUNE, 18), subareaSetEquityChange(SUBAREA_A));
    var transfers = subareaTransferEquityChange(subareaTransferEquity(1, 2, "40"), subareaTransferEquity(1, 2, "60", false));
    var transferPosition = position(UUID.randomUUID(), LocalDate.of(2026, Month.JULY, 9), transfers);
    var positions = List.of(subareasCreatedPosition(), setEquityPosition, transferPosition);
    var corrections = List.of(stagedPayloadFor(addChange(transfers.changeId())));

    var errors = service.validate(positions, LicencePositionStateResolver.resolve(positions), corrections, LicenceType.SEAWARD_PRODUCTION, LicenceStatusType.EXTANT);

    assertThat(errors).isEmpty();
  }

  @Test
  void validate_whenStagedSpatialChange_thenEveryNonRemovedChangeCheckedAgainstItsState() {
    var blockFeatureId = UUID.randomUUID();
    var subarea = new SubareaDetails(UUID.randomUUID(), "Subarea A", "A");
    var liveBlockCreate = new PositionChange(
        UUID.randomUUID().toString(),
        1,
        null,
        List.of(blockCreate(blockFeatureId), LicenceOperation.newLicenseeOperation().withLicenseesToAdd(List.of(888)).build())
    );
    var addedSubareaCreate = change(
        LicencePositionChangeType.ADD_CHANGE,
        new SubareaCreateOperation(blockFeatureId, List.of(subarea))
    );
    var removedBlockEnd = change(
        LicencePositionChangeType.REMOVE_CHANGE,
        new BlockEndOperation(List.of(blockFeatureId), List.of())
    );
    var first = position(UUID.randomUUID(), POSITION_DATE, liveBlockCreate);
    var second = position(UUID.randomUUID(), POSITION_DATE.plusDays(1), addedSubareaCreate, removedBlockEnd);
    var positions = List.of(first, second);
    var states = LicencePositionStateResolver.resolve(positions);
    var firstContext = new PositionValidationContext(
        first, states.currentState(first.id()), states.previousState(first.id()), true, false, LicenceType.CARBON_STORAGE, LicenceStatusType.EXTANT);
    var secondContext = new PositionValidationContext(
        second, states.currentState(second.id()), states.previousState(second.id()), false, true, LicenceType.CARBON_STORAGE, LicenceStatusType.EXTANT);
    var spatialError = PositionValidationError
        .forOperation(secondContext, LicenceOperation.SUBAREA_CREATE, "Spatial error")
        .withChangeId(addedSubareaCreate.changeId());
    when(spatialStateValidator.validate(firstContext, liveBlockCreate, LicencePositionState.EMPTY))
        .thenReturn(List.of());
    var stateAfterFirstPosition = LicencePositionState.EMPTY
        .withBlock(blockFeatureId, List.of())
        .withLicenseeIds(List.of(888), List.of());
    when(spatialStateValidator.validate(secondContext, addedSubareaCreate, stateAfterFirstPosition))
        .thenReturn(List.of(spatialError));

    var corrections = List.of(stagedPayloadFor(addChange(addedSubareaCreate.changeId())));

    var errors = service.validate(positions, states, corrections, LicenceType.CARBON_STORAGE, LicenceStatusType.EXTANT);

    assertThat(errors).containsExactly(spatialError);
    verify(spatialStateValidator, never()).validate(
        secondContext,
        removedBlockEnd,
        stateAfterFirstPosition.withBlock(blockFeatureId, List.of(subarea))
    );
  }

  @Test
  void validate_whenThePositionOfASurrenderIsMoved_thenTheSurrenderIsValidated() {
    var licencePosition = LicencePositionTestUtil.newBuilder().build();
    var surrender = LicenceOperation.newPartialSurrenderOperation()
        .withSurrenderedFeatureIds(List.of(UUID.randomUUID()))
        .build();
    var position = ChronologicalPositionTestUtil.live(licencePosition, surrender);
    var positions = List.of(position);
    var corrections = List.of(LicencePositionStagedPayloadTestUtil.newBuilder()
        .withChangeType(LicencePositionStagedPayloadChangeType.UPDATE_POSITION)
        .withTargetLicencePosition(licencePosition)
        .withPayload(LicencePositionPayload.newUpdateLicencePositionPayload().withEffectiveDate(POSITION_DATE).build())
        .build());
    when(partialSurrenderValidator.validateForms(surrender, LicencePositionState.EMPTY)).thenReturn(List.of());
    var blockLines = Map.of(new Line(), new BoundingBox(0, 0, 1, 1));
    when(partialSurrenderValidator.getBlockLineBoundingBoxes(Set.of(position.date()))).thenReturn(blockLines);

    service.validate(positions, LicencePositionStateResolver.resolve(positions), corrections, LicenceType.CARBON_STORAGE, LicenceStatusType.EXTANT);

    verify(partialSurrenderValidator).validateSpatially(
        surrender,
        LicencePositionState.EMPTY,
        position.date(),
        position.changes().getFirst().changeId(),
        blockLines
    );
  }

  @ParameterizedTest
  @MethodSource("stagedChangeTypes")
  void validate_whenCorrectionStagesChangeWithSpatialOperation_thenSpatialStateChecked(
      Function<String, LicencePositionChangeType> stagedChange
  ) {
    var liveBlockCreate = change(null, blockCreate(UUID.randomUUID()));
    var position = position(UUID.randomUUID(), POSITION_DATE, liveBlockCreate);
    var positions = List.of(position);
    var states = LicencePositionStateResolver.resolve(positions);
    var corrections = List.of(stagedPayloadFor(stagedChange.apply(liveBlockCreate.changeId())));

    service.validate(positions, states, corrections, LicenceType.CARBON_STORAGE, LicenceStatusType.EXTANT);

    verify(spatialStateValidator).validate(firstPositionContext(position, states), liveBlockCreate, LicencePositionState.EMPTY);
  }



  @ParameterizedTest
  @MethodSource("positionStagedPayloads")
  void validate_whenPositionWithSpatialOperationCorrected_thenSpatialStateChecked(
      LicencePositionStagedPayloadTestUtil positionStagedPayload
  ) {
    var licencePosition = LicencePositionTestUtil.newBuilder().build();
    var position = ChronologicalPositionTestUtil.live(licencePosition, blockCreate(UUID.randomUUID()));
    var positions = List.of(position);
    var states = LicencePositionStateResolver.resolve(positions);
    var corrections = List.of(positionStagedPayload.withTargetLicencePosition(licencePosition).build());

    service.validate(positions, states, corrections, LicenceType.CARBON_STORAGE, LicenceStatusType.EXTANT);

    verify(spatialStateValidator).validate(
        firstPositionContext(position, states),
        position.changes().getFirst(),
        LicencePositionState.EMPTY
    );
  }

  private static Stream<Arguments> positionStagedPayloads() {
    return Stream.of(
        Arguments.of(LicencePositionStagedPayloadTestUtil.newBuilder()
            .withChangeType(LicencePositionStagedPayloadChangeType.REMOVE_POSITION)
            .withPayload(null)),
        Arguments.of(LicencePositionStagedPayloadTestUtil.newBuilder()
            .withChangeType(LicencePositionStagedPayloadChangeType.UPDATE_POSITION)
            .withPayload(LicencePositionPayload.newUpdateLicencePositionPayload().withEffectiveDate(POSITION_DATE).build())),
        Arguments.of(LicencePositionStagedPayloadTestUtil.newBuilder()
            .withChangeType(LicencePositionStagedPayloadChangeType.UPDATE_POSITION)
            .withPayload(LicencePositionPayload.newUpdateLicencePositionPayload().withEffectiveDateOrder(2).build()))
    );
  }

  @Test
  void validate_whenNoStagedSpatialChange_thenSpatialChangesNotValidated() {
    var licencePosition = LicencePositionTestUtil.newBuilder().build();
    var position = ChronologicalPositionTestUtil.live(licencePosition, blockCreate(UUID.randomUUID()));
    var stagedAdministratorChange = administratorChange();
    var positions = List.of(position, position(UUID.randomUUID(), POSITION_DATE, stagedAdministratorChange));
    var corrections = List.of(LicencePositionStagedPayloadTestUtil.newBuilder()
        .withChangeType(LicencePositionStagedPayloadChangeType.UPDATE_POSITION)
        .withTargetLicencePosition(licencePosition)
        .withPayload(LicencePositionPayload.newUpdateLicencePositionPayload()
            .withCorrectionReference("NEW_REFERENCE")
            .withChanges(List.of(addChange(stagedAdministratorChange.changeId())))
            .build())
        .build());

    service.validate(positions, LicencePositionStateResolver.resolve(positions), corrections, LicenceType.CARBON_STORAGE, LicenceStatusType.EXTANT);

    verifyNoInteractions(spatialStateValidator, partialSurrenderValidator);
  }

  @Test
  void validate_whenNoPositions_returnsNoErrors() {
    assertThat(service.validate(List.of(), LicencePositionStateResolver.resolve(List.of()), List.of(), LicenceType.CARBON_STORAGE, LicenceStatusType.EXTANT)).isEmpty();
  }

  @Test
  void validate_marksOnlyTheFirstPositionAsFirst() {
    // The first position has no admin change, so the flag is true and causes an error
    var first = ChronologicalPositionTestUtil.live(LicencePositionTestUtil.newBuilder().build());
    var second = ChronologicalPositionTestUtil.live(LicencePositionTestUtil.newBuilder().build());

    var chronologicalPositions = List.of(first, second);
    var states = LicencePositionStateResolver.resolve(chronologicalPositions);

    assertThat(service.validate(chronologicalPositions, states, List.of(), LicenceType.LANDWARD_PRODUCTION, LicenceStatusType.EXTANT))
        .extracting(PositionValidationError::positionId, PositionValidationError::message)
        .containsExactly(
            tuple(first.id(), AdministratorPositionRule.FIRST_POSITION_MUST_HAVE_ADMINISTRATOR.getMessage()),
            tuple(first.id(), LicenseePositionRule.FIRST_POSITION_MUST_HAVE_LICENSEE.getMessage()),
            tuple(second.id(), LicenseePositionRule.POSITION_MUST_HAVE_LICENSEES.getMessage()));
  }

  @Test
  void validate_aggregatesErrorsAcrossPositions() {
    var first = LicencePositionTestUtil.newBuilder().build();
    var second = LicencePositionTestUtil.newBuilder().build();
    var chronologicalPositions = List.of(
        ChronologicalPositionTestUtil.live(first),
        ChronologicalPositionTestUtil.live(
            second,
            LicenceOperation.newAdministratorChange().withOperator(2).build(),
            LicenceOperation.newAdministratorChange().withOperator(3).build(),
            LicenceOperation.newLicenseeOperation().withLicenseesToAdd(List.of(2)).build(),
            LicenceOperation.newLicenseeOperation().withLicenseesToAdd(List.of(3)).build())
    );
    var states = LicencePositionStateResolver.resolve(chronologicalPositions);

    assertThat(service.validate(chronologicalPositions, states, List.of(), LicenceType.LANDWARD_PRODUCTION, LicenceStatusType.EXTANT))
        .extracting(PositionValidationError::message)
        .containsExactlyInAnyOrder(AdministratorPositionRule.FIRST_POSITION_MUST_HAVE_ADMINISTRATOR.getMessage(),
            AdministratorPositionRule.ONLY_ONE_ADMINISTRATOR_CHANGE.getMessage(),
            LicenseePositionRule.FIRST_POSITION_MUST_HAVE_LICENSEE.getMessage(),
            LicenseePositionRule.ONLY_ONE_LICENSEE_CHANGE.getMessage());
  }

  @Test
  void validate_whenCarbonStorageLicence_aggregatesErrorsAcrossPositions() {
    var first = LicencePositionTestUtil.newBuilder().build();
    var second = LicencePositionTestUtil.newBuilder().build();
    var chronologicalPositions = List.of(
        ChronologicalPositionTestUtil.live(first),
        ChronologicalPositionTestUtil.live(
            second,
            LicenceOperation.newStorageOperatorOperation().withOperator(2).build(),
            LicenceOperation.newStorageOperatorOperation().withOperator(3).build(),
            LicenceOperation.newLicenseeOperation().withLicenseesToAdd(List.of(2)).build(),
            LicenceOperation.newLicenseeOperation().withLicenseesToAdd(List.of(3)).build())
    );
    var states = LicencePositionStateResolver.resolve(chronologicalPositions);

    assertThat(service.validate(chronologicalPositions, states, List.of(), LicenceType.CARBON_STORAGE, LicenceStatusType.EXTANT))
        .extracting(PositionValidationError::message)
        .containsExactlyInAnyOrder(StorageOperatorPositionRule.ONLY_ONE_STORAGE_OPERATOR_CHANGE.getMessage(),
            LicenseePositionRule.FIRST_POSITION_MUST_HAVE_LICENSEE.getMessage(),
            LicenseePositionRule.ONLY_ONE_LICENSEE_CHANGE.getMessage());
  }

  @Test
  void validate_whenPositionsShareTransactionEachWithBeneficialInterestChange_flagsEachPosition() {
    var transactionId = UUID.randomUUID();
    var first = position(transactionId, LocalDate.of(2026, Month.JUNE, 18), setEquityChange(1, "100"), licenseeChange());
    var second = position(transactionId, LocalDate.of(2026, Month.JULY, 9), setEquityChange(1, "100"));

    var positions = List.of(first, second);
    var errors = service.validate(positions, LicencePositionStateResolver.resolve(positions), List.of(), LicenceType.CARBON_STORAGE, LicenceStatusType.EXTANT);

    assertThat(errors)
        .extracting(PositionValidationError::positionId, PositionValidationError::message)
        .containsExactly(
            tuple(first.id(), EquityPositionRule.SINGLE_CHANGE_PER_TRANSACTION.getMessage()),
            tuple(second.id(), EquityPositionRule.SINGLE_CHANGE_PER_TRANSACTION.getMessage()));
  }

  @Test
  void validate_whenPositionsHaveDistinctTransactions_doesNotFlagSingleChangeError() {
    var first = position(UUID.randomUUID(), LocalDate.of(2026, Month.JUNE, 18), setEquityChange(1, "100"), licenseeChange());
    var second = position(UUID.randomUUID(), LocalDate.of(2026, Month.JULY, 9), setEquityChange(1, "100"));

    var positions = List.of(first, second);
    var errors = service.validate(positions, LicencePositionStateResolver.resolve(positions), List.of(), LicenceType.CARBON_STORAGE, LicenceStatusType.EXTANT);

    assertThat(errors).isEmpty();
  }

  @Test
  void validate_whenSinglePositionHasTwoBeneficialInterestChanges_flagsSingleChangeError() {
    var position = position(UUID.randomUUID(), LocalDate.of(2026, Month.JUNE, 18),
        setEquityChange(1, "100"), setEquityChange(1, "100"), licenseeChange());

    var positions = List.of(position);
    var errors = service.validate(positions, LicencePositionStateResolver.resolve(positions), List.of(), LicenceType.CARBON_STORAGE, LicenceStatusType.EXTANT);

    assertThat(errors)
        .extracting(PositionValidationError::positionId, PositionValidationError::message)
        .containsExactly(tuple(position.id(), EquityPositionRule.SINGLE_CHANGE_PER_TRANSACTION.getMessage()));
  }

  @Test
  void validate_whenNotCarbonStorageLicence_flagsEachBeneficialInterestChangeAsCarbonStorageOnly() {
    var transactionId = UUID.randomUUID();
    var first = position(transactionId, LocalDate.of(2026, Month.JUNE, 18),
        administratorChange(), setEquityChange(1, "100"), licenseeChange());
    var second = position(transactionId, LocalDate.of(2026, Month.JULY, 9), setEquityChange(1, "100"));

    var positions = List.of(first, second);
    var errors = service.validate(positions, LicencePositionStateResolver.resolve(positions), List.of(), LicenceType.LANDWARD_PRODUCTION, LicenceStatusType.EXTANT);

    assertThat(errors)
        .extracting(PositionValidationError::positionId, PositionValidationError::message)
        .containsExactly(
            tuple(first.id(), EquityOperationRule.CARBON_STORAGE_LICENCE_ONLY.getMessage()),
            tuple(second.id(), EquityOperationRule.CARBON_STORAGE_LICENCE_ONLY.getMessage()));
  }

  @Test
  void validate_delegatesEquityValidationToEachPosition() {
    var position = position(UUID.randomUUID(), LocalDate.of(2026, Month.JUNE, 18), setEquityChange(1, "60"), licenseeChange());

    var positions = List.of(position);
    var errors = service.validate(positions, LicencePositionStateResolver.resolve(positions), List.of(), LicenceType.CARBON_STORAGE, LicenceStatusType.EXTANT);

    assertThat(errors)
        .extracting(PositionValidationError::positionId, PositionValidationError::message)
        .containsExactly(
            tuple(position.id(), EquityPositionRule.BENEFICIAL_INTERESTS_MUST_TOTAL_ONE_HUNDRED.getMessage()));
  }

  @Test
  void validate_whenOriginatingPositionSharesTransaction_returnsEquityErrorThenSingleChangeErrorForOriginOnly() {
    var transactionId = UUID.randomUUID();
    var first = position(transactionId, LocalDate.of(2026, Month.JUNE, 18), setEquityChange(1, "60"), licenseeChange());
    var second = position(transactionId, LocalDate.of(2026, Month.JULY, 9), setEquityChange(1, "60"));

    var positions = List.of(first, second);
    var errors = service.validate(positions, LicencePositionStateResolver.resolve(positions), List.of(), LicenceType.CARBON_STORAGE, LicenceStatusType.EXTANT);

    assertThat(errors)
        .extracting(PositionValidationError::positionId, PositionValidationError::message)
        .containsExactly(
            tuple(first.id(), EquityPositionRule.BENEFICIAL_INTERESTS_MUST_TOTAL_ONE_HUNDRED.getMessage()),
            tuple(first.id(), EquityPositionRule.SINGLE_CHANGE_PER_TRANSACTION.getMessage()),
            tuple(second.id(), EquityPositionRule.SINGLE_CHANGE_PER_TRANSACTION.getMessage()));
  }

  @Test
  void validate_whenInvalidTotalCarriedAcrossPositions_flagsOnlyTheOriginatingPosition() {
    var origin = position(UUID.randomUUID(), LocalDate.of(2026, Month.JUNE, 18), setEquityChange(1, "60"), licenseeChange());
    var carriesForwardFirst = position(UUID.randomUUID(), LocalDate.of(2026, Month.JULY, 9));
    var carriesForwardSecond = position(UUID.randomUUID(), LocalDate.of(2026, Month.JULY, 16));

    var positions = List.of(origin, carriesForwardFirst, carriesForwardSecond);
    var errors = service.validate(positions, LicencePositionStateResolver.resolve(positions), List.of(), LicenceType.CARBON_STORAGE, LicenceStatusType.EXTANT);

    assertThat(errors)
        .extracting(PositionValidationError::positionId, PositionValidationError::message)
        .containsExactly(
            tuple(origin.id(), EquityPositionRule.BENEFICIAL_INTERESTS_MUST_TOTAL_ONE_HUNDRED.getMessage()));
  }

  @Test
  void validate_whenPositionsShareTransactionEachWithChangeToSameSubarea_flagsEachPosition() {
    var transactionId = UUID.randomUUID();
    var first = position(transactionId, LocalDate.of(2026, Month.JUNE, 18), subareaSetEquityChange(SUBAREA_A));
    var second = position(transactionId, LocalDate.of(2026, Month.JULY, 9), subareaSetEquityChange(SUBAREA_A));

    var positions = List.of(subareasCreatedPosition(), first, second);
    var errors = service.validate(positions, LicencePositionStateResolver.resolve(positions), List.of(), LicenceType.SEAWARD_PRODUCTION, LicenceStatusType.EXTANT);

    assertThat(errors).containsExactly(singleSubareaChangeError(first), singleSubareaChangeError(second));
  }

  @Test
  void validate_whenSinglePositionHasTwoChangesToSameSubarea_flagsPosition() {
    var position = position(UUID.randomUUID(), LocalDate.of(2026, Month.JUNE, 18),
        subareaSetEquityChange(SUBAREA_A), subareaSetEquityChange(SUBAREA_A));

    var positions = List.of(subareasCreatedPosition(), position);
    var errors = service.validate(positions, LicencePositionStateResolver.resolve(positions), List.of(), LicenceType.SEAWARD_PRODUCTION, LicenceStatusType.EXTANT);

    assertThat(errors).containsExactly(singleSubareaChangeError(position));
  }

  @Test
  void validate_whenPositionsShareTransactionWithChangesToDifferentSubareas_returnsNoErrors() {
    var transactionId = UUID.randomUUID();
    var first = position(transactionId, LocalDate.of(2026, Month.JUNE, 18), subareaSetEquityChange(SUBAREA_A));
    var second = position(transactionId, LocalDate.of(2026, Month.JULY, 9), subareaSetEquityChange(SUBAREA_B));

    var positions = List.of(subareasCreatedPosition(), first, second);
    var errors = service.validate(positions, LicencePositionStateResolver.resolve(positions), List.of(), LicenceType.SEAWARD_PRODUCTION, LicenceStatusType.EXTANT);

    assertThat(errors).isEmpty();
  }

  @Test
  void validate_whenChangesToSameSubareaOnDifferentTransactions_returnsNoErrors() {
    var first = position(UUID.randomUUID(), LocalDate.of(2026, Month.JUNE, 18), subareaSetEquityChange(SUBAREA_A));
    var second = position(UUID.randomUUID(), LocalDate.of(2026, Month.JULY, 9), subareaSetEquityChange(SUBAREA_A));

    var positions = List.of(subareasCreatedPosition(), first, second);
    var errors = service.validate(positions, LicencePositionStateResolver.resolve(positions), List.of(), LicenceType.SEAWARD_PRODUCTION, LicenceStatusType.EXTANT);

    assertThat(errors).isEmpty();
  }

  @Test
  void validate_whenPositionsShareTransactionEachWithSubareaChangeToSameBlock_flagsEachPosition() {
    var transactionId = UUID.randomUUID();
    var first = position(transactionId, LocalDate.of(2026, Month.JUNE, 18), subareaChange(SUBAREA_A, "A1"));
    var second = position(transactionId, LocalDate.of(2026, Month.JULY, 9), subareaChange(SUBAREA_B, "B1"));

    var positions = List.of(subareasCreatedPosition(), first, second);
    var errors = service.validate(positions, LicencePositionStateResolver.resolve(positions), List.of(), LicenceType.SEAWARD_PRODUCTION, LicenceStatusType.EXTANT);

    assertThat(errors).containsExactly(singleBlockSubareaChangeError(first), singleBlockSubareaChangeError(second));
  }

  @Test
  void validate_whenSubareaChangesToSameBlockOnDifferentTransactions_returnsNoErrors() {
    var first = position(UUID.randomUUID(), LocalDate.of(2026, Month.JUNE, 18), subareaChange(SUBAREA_A, "A1"));
    var second = position(UUID.randomUUID(), LocalDate.of(2026, Month.JULY, 9), subareaChange(SUBAREA_B, "B1"));

    var positions = List.of(subareasCreatedPosition(), first, second);
    var errors = service.validate(positions, LicencePositionStateResolver.resolve(positions), List.of(), LicenceType.SEAWARD_PRODUCTION, LicenceStatusType.EXTANT);

    assertThat(errors).isEmpty();
  }

  private static Stream<Arguments> stagedChangeTypes() {
    return Stream.of(
        Arguments.of((Function<String, LicencePositionChangeType>) LicencePositionValidationServiceTest::addChange),
        Arguments.of((Function<String, LicencePositionChangeType>) changeId ->
            LicencePositionChangeType.updateChangeOperations().withChangeId(changeId).withOperations(List.of()).build()),
        Arguments.of((Function<String, LicencePositionChangeType>) changeId ->
            LicencePositionChangeType.removeChange().withChangeId(changeId).build()),
        Arguments.of((Function<String, LicencePositionChangeType>) changeId ->
            LicencePositionChangeType.updateChangeOrder().withChangeId(changeId).withChangeOrder(2).build())
    );
  }

  private static ChronologicalPosition position(UUID transactionId, LocalDate date, PositionChange... changes) {
    return new ChronologicalPosition(UUID.randomUUID(), transactionId, "REGULATOR_REFERENCE", date, 1, List.of(changes));
  }

  private static PositionChange change(String changeType, LicenceOperation operation) {
    return new PositionChange(UUID.randomUUID().toString(), 1, changeType, List.of(operation));
  }

  private static PositionValidationError surrenderError(
      ChronologicalPosition position,
      PositionChange change,
      String message
  ) {
    return new PositionValidationError(
        position.id(),
        position.positionName(),
        change.changeId(),
        LicenceOperation.PARTIAL_SURRENDER,
        message
    );
  }

  private static LicencePositionStagedPayload stagedPayloadFor(LicencePositionChangeType stagedChange) {
    return LicencePositionStagedPayloadTestUtil.newBuilder()
        .withChangeType(LicencePositionStagedPayloadChangeType.UPDATE_POSITION)
        .withPayload(LicencePositionPayload.newUpdateLicencePositionPayload().withChanges(List.of(stagedChange)).build())
        .build();
  }

  private static LicencePositionChangeType addChange(String changeId) {
    return LicencePositionChangeType.addChange().withChangeId(changeId).withChangeOrder(1).withOperations(List.of()).build();
  }

  private static PositionValidationContext firstPositionContext(ChronologicalPosition position, ResolvedStates states) {
    return new PositionValidationContext(
        position, states.currentState(position.id()), states.previousState(position.id()), true, true, LicenceType.CARBON_STORAGE, LicenceStatusType.EXTANT);
  }

  private static LicenceOperation blockCreate(UUID blockFeatureId) {
    return LicenceOperation.newBlockCreateOperation().withFeatureIds(List.of(blockFeatureId)).build();
  }

  private static ChronologicalPosition subareasCreatedPosition() {
    var createBlock = new PositionChange(
        UUID.randomUUID().toString(),
        1,
        null,
        List.of(new BlockCreateOperation(
            List.of(BLOCK_FEATURE_ID),
            Map.of(BLOCK_FEATURE_ID, List.of(SUBAREA_A, SUBAREA_B))
        ))
    );
    return position(UUID.randomUUID(), LocalDate.of(2026, Month.MAY, 1), administratorChange(), licenseeChange(), createBlock);
  }

  private static PositionChange administratorChange() {
    return new PositionChange(
        UUID.randomUUID().toString(),
        0,
        null,
        List.of(LicenceOperation.newAdministratorChange().withOperator(999).build())
    );
  }

  private static PositionChange licenseeChange() {
    return new PositionChange(
        UUID.randomUUID().toString(),
        0,
        null,
        List.of(LicenceOperation.newLicenseeOperation().withLicenseesToAdd(List.of(888)).build())
    );
  }

  private static PositionChange setEquityChange(int organisationId, String equity) {
    return new PositionChange(
        UUID.randomUUID().toString(),
        1,
        null,
        List.of(LicenceOperation.newSetEquityOperation()
            .withTransferTo(organisationId)
            .withEquity(new BigDecimal(equity))
            .build())
    );
  }

  private static PositionChange subareaSetEquityChange(SubareaDetails subarea) {
    return new PositionChange(
        UUID.randomUUID().toString(),
        1,
        null,
        List.of(new SubareaSetEquityOperation(BLOCK_FEATURE_ID, subarea, 1, new BigDecimal("100")))
    );
  }

  private static PositionChange subareaTransferEquityChange(LicenceOperation... transfers) {
    return new PositionChange(UUID.randomUUID().toString(), 1, LicencePositionChangeType.ADD_CHANGE, List.of(transfers));
  }

  private static LicenceOperation subareaTransferEquity(int transferFrom, int transferTo, String equity) {
    return subareaTransferEquity(transferFrom, transferTo, equity, null);
  }

  private static LicenceOperation subareaTransferEquity(
      int transferFrom,
      int transferTo,
      String equity,
      Boolean retainBeneficialInterest
  ) {
    return LicenceOperation.newSubareaTransferEquityOperation()
        .withBlockFeatureId(BLOCK_FEATURE_ID)
        .withSubarea(SUBAREA_A)
        .withTransferFrom(transferFrom)
        .withTransferTo(transferTo)
        .withEquity(new BigDecimal(equity))
        .withRetainBeneficialInterest(retainBeneficialInterest)
        .build();
  }

  private static PositionChange subareaChange(SubareaDetails replacedSubarea, String outputShortName) {
    return new PositionChange(
        UUID.randomUUID().toString(),
        1,
        null,
        List.of(new SubareaOperation(
            BLOCK_FEATURE_ID,
            List.of(replacedSubarea),
            List.of(new SubareaDetails(UUID.randomUUID(), "Subarea " + outputShortName, outputShortName))
        ))
    );
  }

  private static PositionValidationError singleBlockSubareaChangeError(ChronologicalPosition position) {
    return new PositionValidationError(
        position.id(),
        position.positionName(),
        null,
        null,
        SubareaPositionRule.SINGLE_CHANGE_PER_BLOCK_PER_TRANSACTION.getMessage()
    );
  }

  private static PositionValidationError singleSubareaChangeError(ChronologicalPosition position) {
    return new PositionValidationError(
        position.id(),
        position.positionName(),
        null,
        null,
        SubareaEquityPositionRule.SINGLE_CHANGE_PER_SUBAREA_PER_TRANSACTION.getMessage()
    );
  }
}