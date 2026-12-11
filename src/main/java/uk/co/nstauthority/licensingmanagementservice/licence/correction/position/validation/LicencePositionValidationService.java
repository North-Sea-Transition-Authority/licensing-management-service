package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.validation;

import com.google.common.base.Suppliers;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import uk.co.fivium.gisframework.feature.Line;
import uk.co.fivium.gisframework.relationship.BoundingBox;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceStatusType;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.partialsurrender.PartialSurrenderValidator;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareaend.SubareaEndValidator;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.GeospatialLicenceOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenceOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.PartialSurrenderOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaEndOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaTransferEquityOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.util.LicencePositionStateResolver;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.ChronologicalPosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.LicencePositionState;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.PositionChange;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.ResolvedStates;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadChangeType;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.LicencePositionChangeType;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.UpdateLicencePositionPayload;

@Service
public class LicencePositionValidationService {

  private final PartialSurrenderValidator partialSurrenderValidator;
  private final SpatialStateValidator spatialStateValidator;
  private final SubareaEndValidator subareaEndValidator;

  LicencePositionValidationService(
      PartialSurrenderValidator partialSurrenderValidator,
      SpatialStateValidator spatialStateValidator,
      SubareaEndValidator subareaEndValidator
  ) {
    this.partialSurrenderValidator = partialSurrenderValidator;
    this.spatialStateValidator = spatialStateValidator;
    this.subareaEndValidator = subareaEndValidator;
  }

  public List<PositionValidationError> validate(
      List<ChronologicalPosition> allChronologicalPositions,
      ResolvedStates resolvedStates,
      List<LicencePositionStagedPayload> positionStagedPayloads,
      LicenceType licenceType,
      LicenceStatusType licenceStatusType
  ) {
    var positionValidationErrors = new ArrayList<PositionValidationError>();

    var transactionsWithMultipleChanges = licenceType == LicenceType.CARBON_STORAGE
        ? transactionIdsWithMultipleBeneficialInterestChanges(allChronologicalPositions)
        : Set.<UUID>of();

    var correctedChangeIds = getCorrectedChangeIds(allChronologicalPositions, positionStagedPayloads);
    var hasStagedSpatialChange = hasStagedSpatialChange(
        allChronologicalPositions,
        positionStagedPayloads,
        correctedChangeIds
    );
    var subareaEquityChangeKeysByTransactionId = subareaEquityChangeKeysByTransactionId(allChronologicalPositions);
    var subareaChangeBlockFeatureIdsByTransactionId = subareaChangeBlockFeatureIdsByTransactionId(allChronologicalPositions);

    // Memoize supplier allows for block lines to be lazily loaded once per page load only when needed.
    var blockLines = Suppliers.memoize(() -> partialSurrenderValidator.getBlockLineBoundingBoxes(
        getCorrectedPartialSurrenderDates(allChronologicalPositions, correctedChangeIds)
    ));

    var isFirstPosition = true;
    ChronologicalPosition lastPosition = allChronologicalPositions.isEmpty()
        ? null
        : allChronologicalPositions.getLast();

    for (var chronologicalPosition : allChronologicalPositions) {
      var isLastPosition = chronologicalPosition.equals(lastPosition);
      var positionValidationContext = new PositionValidationContext(
          chronologicalPosition,
          resolvedStates.currentState(chronologicalPosition.id()),
          resolvedStates.previousState(chronologicalPosition.id()),
          isFirstPosition,
          isLastPosition,
          licenceType,
          licenceStatusType
      );

      positionValidationErrors.addAll(chronologicalPosition.validate(positionValidationContext));
      if (hasStagedSpatialChange) {
        positionValidationErrors.addAll(
            validateSpatialChanges(positionValidationContext, correctedChangeIds, blockLines)
        );
      }

      if (chronologicalPosition.beneficialInterestChangeCount() > 0
          && transactionsWithMultipleChanges.contains(chronologicalPosition.transactionId())) {
        positionValidationErrors.add(PositionValidationError.forPosition(
            positionValidationContext,
            EquityPositionRule.SINGLE_CHANGE_PER_TRANSACTION
        ));
      }

      var transactionKeys = subareaEquityChangeKeysByTransactionId
          .getOrDefault(chronologicalPosition.transactionId(), List.of());
      var hasDuplicateSubareaChange = chronologicalPosition.subareaEquityChangeKeys().stream()
          .anyMatch(key -> Collections.frequency(transactionKeys, key) > 1);

      if (hasDuplicateSubareaChange) {
        positionValidationErrors.add(PositionValidationError.forPosition(
            positionValidationContext,
            SubareaEquityPositionRule.SINGLE_CHANGE_PER_SUBAREA_PER_TRANSACTION
        ));
      }

      var transactionBlockFeatureIds = subareaChangeBlockFeatureIdsByTransactionId
          .getOrDefault(chronologicalPosition.transactionId(), List.of());
      var hasDuplicateBlockSubareaChange = chronologicalPosition.subareaChangeBlockFeatureIds().stream()
          .anyMatch(blockFeatureId -> Collections.frequency(transactionBlockFeatureIds, blockFeatureId) > 1);

      if (hasDuplicateBlockSubareaChange) {
        positionValidationErrors.add(PositionValidationError.forPosition(
            positionValidationContext,
            SubareaPositionRule.SINGLE_CHANGE_PER_BLOCK_PER_TRANSACTION
        ));
      }

      isFirstPosition = false;
    }

    return positionValidationErrors;
  }

  /**
   * Validates the spatial changes on a position. Each is validated as follows:
   * <ul>
   *   <li>Partial surrenders are only fully validated when corrected, as an untouched surrender was valid when
   *       entered.</li>
   *   <li>An untouched surrender is only validated that it leaves at least one block on the licence, as an earlier
   *       correction can change the blocks it starts from.</li>
   *   <li>Spatial state, subarea ends and subarea equity transfers are validated on every change, as an earlier
   *       correction (such as removing the partial surrender that relinquished a subarea) can make an untouched change
   *       invalid.</li>
   * </ul>
   */
  private List<PositionValidationError> validateSpatialChanges(
      PositionValidationContext positionValidationContext,
      Set<String> correctedChangeIds,
      Supplier<Map<Line, BoundingBox>> blockLines
  ) {
    var errors = new ArrayList<PositionValidationError>();

    var stateGoingIntoChange = positionValidationContext.previousState();
    for (var change : positionValidationContext.position().changes()) {
      if (!LicencePositionChangeType.REMOVE_CHANGE.equals(change.changeType())) {
        if (correctedChangeIds.contains(change.changeId())) {
          errors.addAll(validatePartialSurrenders(positionValidationContext, change, stateGoingIntoChange, blockLines));
        } else {
          errors.addAll(validateUntouchedPartialSurrenders(positionValidationContext, change, stateGoingIntoChange));
        }
        errors.addAll(spatialStateValidator.validate(positionValidationContext, change, stateGoingIntoChange));
        errors.addAll(validateSubareaEnds(positionValidationContext, change, stateGoingIntoChange));
        errors.addAll(validateSubareaTransferEquity(positionValidationContext, change, stateGoingIntoChange));
      }

      stateGoingIntoChange = LicencePositionStateResolver.applyChange(stateGoingIntoChange, change);
    }

    return errors;
  }

  private List<PositionValidationError> validatePartialSurrenders(
      PositionValidationContext positionValidationContext,
      PositionChange change,
      LicencePositionState stateGoingIntoChange,
      Supplier<Map<Line, BoundingBox>> blockLines
  ) {
    var errors = new ArrayList<PositionValidationError>();

    for (var operation : change.operations()) {
      if (operation instanceof PartialSurrenderOperation surrender) {
        var formErrors = partialSurrenderValidator.validateForms(surrender, stateGoingIntoChange);
        var surrenderErrors = formErrors.isEmpty()
            ? partialSurrenderValidator.validateSpatially(
            surrender,
            stateGoingIntoChange,
            positionValidationContext.position().date(),
            change.changeId(),
            blockLines.get()
        )
            : formErrors;
        surrenderErrors.forEach(message -> errors.add(PositionValidationError
            .forOperation(positionValidationContext, LicenceOperation.PARTIAL_SURRENDER, message)
            .withChangeId(change.changeId())));
      }
    }

    return errors;
  }

  private List<PositionValidationError> validateUntouchedPartialSurrenders(
      PositionValidationContext positionValidationContext,
      PositionChange change,
      LicencePositionState stateGoingIntoChange
  ) {
    return change.operations().stream()
        .filter(PartialSurrenderOperation.class::isInstance)
        .map(PartialSurrenderOperation.class::cast)
        .flatMap(surrender -> partialSurrenderValidator.validateAtLeastOneBlockLeftAfterPartialSurrender(surrender,
            stateGoingIntoChange).stream())
        .map(message -> PositionValidationError
            .forOperation(positionValidationContext, LicenceOperation.PARTIAL_SURRENDER, message)
            .withChangeId(change.changeId()))
        .toList();
  }

  private List<PositionValidationError> validateSubareaEnds(
      PositionValidationContext positionValidationContext,
      PositionChange change,
      LicencePositionState stateGoingIntoChange
  ) {
    var errors = new ArrayList<PositionValidationError>();

    var state = stateGoingIntoChange;
    for (var operation : change.operations()) {
      if (operation instanceof SubareaEndOperation subareaEnd) {
        subareaEndValidator.validate(subareaEnd, state).forEach(message -> errors.add(PositionValidationError
            .forOperation(positionValidationContext, LicenceOperation.SUBAREA_END, message)
            .withChangeId(change.changeId())));
      }
      state = operation.applyState(state);
    }

    return errors;
  }

  private List<PositionValidationError> validateSubareaTransferEquity(
      PositionValidationContext positionValidationContext,
      PositionChange change,
      LicencePositionState stateGoingIntoChange
  ) {
    var errors = new ArrayList<PositionValidationError>();

    var state = stateGoingIntoChange;
    for (var operation : change.operations()) {
      if (operation instanceof SubareaTransferEquityOperation subareaTransferEquity) {
        if (!subareaTransferEquity.hasEnoughEquityToTransfer(state)) {
          errors.add(PositionValidationError
              .forPosition(positionValidationContext, EquityOperationRule.INSUFFICIENT_EQUITY_TO_TRANSFER)
              .withChangeId(change.changeId()));
        } else if (subareaTransferEquity.retainBeneficialInterest() == null
            && subareaTransferEquity.transfersAllEquity(state)) {
          errors.add(PositionValidationError
              .forPosition(positionValidationContext, SubareaEquityPositionRule.WITHDRAWAL_DECISION_REQUIRED)
              .withChangeId(change.changeId()));
        }
      }
      state = operation.applyState(state);
    }

    return errors.stream().distinct().toList();
  }

  private static Set<String> getCorrectedChangeIds(
      List<ChronologicalPosition> chronologicalPositions,
      List<LicencePositionStagedPayload> positionStagedPayloads
  ) {
    var stagedChangeIds = positionStagedPayloads.stream()
        .filter(positionStagedPayload -> positionStagedPayload.getPayload() != null)
        .flatMap(positionStagedPayload -> positionStagedPayload.getPayload().changes().stream())
        .map(LicencePositionChangeType::changeId)
        .collect(Collectors.toSet());

    var movedPositionIds = positionStagedPayloads.stream()
        .filter(positionStagedPayload -> positionStagedPayload.getPayload() instanceof UpdateLicencePositionPayload payload
            && payload.changesPositionDate())
        .map(positionStagedPayload -> positionStagedPayload.getTargetLicencePosition().getId())
        .collect(Collectors.toSet());

    return chronologicalPositions.stream()
        .flatMap(chronologicalPosition -> chronologicalPosition.changes().stream()
            .filter(change -> movedPositionIds.contains(chronologicalPosition.id())
                || stagedChangeIds.contains(change.changeId())))
        .map(PositionChange::changeId)
        .collect(Collectors.toSet());
  }

  private static Set<LocalDate> getCorrectedPartialSurrenderDates(
      List<ChronologicalPosition> chronologicalPositions,
      Set<String> correctedChangeIds
  ) {
    return chronologicalPositions.stream()
        .filter(chronologicalPosition -> chronologicalPosition.changes().stream()
            .filter(change -> !LicencePositionChangeType.REMOVE_CHANGE.equals(change.changeType()))
            .filter(change -> correctedChangeIds.contains(change.changeId()))
            .flatMap(change -> change.operations().stream())
            .anyMatch(PartialSurrenderOperation.class::isInstance))
        .map(ChronologicalPosition::date)
        .collect(Collectors.toSet());
  }

  private static boolean hasStagedSpatialChange(
      List<ChronologicalPosition> chronologicalPositions,
      List<LicencePositionStagedPayload> positionStagedPayloads,
      Set<String> correctedChangeIds
  ) {
    var hasRemovedPosition = positionStagedPayloads.stream()
        .anyMatch(positionStagedPayload ->
            positionStagedPayload.getChangeType() == LicencePositionStagedPayloadChangeType.REMOVE_POSITION);

    return chronologicalPositions.stream()
        .flatMap(chronologicalPosition -> chronologicalPosition.changes().stream())
        .filter(change -> hasRemovedPosition || correctedChangeIds.contains(change.changeId()))
        .flatMap(change -> change.operations().stream())
        .anyMatch(GeospatialLicenceOperation.class::isInstance);
  }

  private static Set<UUID> transactionIdsWithMultipleBeneficialInterestChanges(
      List<ChronologicalPosition> chronologicalPositions
  ) {
    return chronologicalPositions.stream()
        .collect(Collectors.groupingBy(
            ChronologicalPosition::transactionId,
            Collectors.summingLong(ChronologicalPosition::beneficialInterestChangeCount)
        ))
        .entrySet().stream()
        .filter(entry -> entry.getValue() > 1)
        .map(Map.Entry::getKey)
        .collect(Collectors.toSet());
  }

  private static Map<UUID, List<String>> subareaEquityChangeKeysByTransactionId(
      List<ChronologicalPosition> chronologicalPositions
  ) {
    return chronologicalPositions.stream()
        .collect(Collectors.groupingBy(
            ChronologicalPosition::transactionId,
            Collectors.flatMapping(position -> position.subareaEquityChangeKeys().stream(), Collectors.toList())
        ));
  }

  private static Map<UUID, List<UUID>> subareaChangeBlockFeatureIdsByTransactionId(
      List<ChronologicalPosition> chronologicalPositions
  ) {
    return chronologicalPositions.stream()
        .collect(Collectors.groupingBy(
            ChronologicalPosition::transactionId,
            Collectors.flatMapping(position -> position.subareaChangeBlockFeatureIds().stream(), Collectors.toList())
        ));
  }
}