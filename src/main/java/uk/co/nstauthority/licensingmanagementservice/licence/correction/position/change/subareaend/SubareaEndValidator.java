package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareaend;

import jakarta.annotation.Nullable;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.validation.Errors;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionPosition;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionStagedPayloadService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.validation.SubareaEndOperationRule;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaEndOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.LicencePositionState;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadService;

@Service
public class SubareaEndValidator {

  private static final String SUBAREA_FIELD = "subarea";
  private static final String SUBAREA_ERROR = "Select the subarea to end";
  private static final String ALREADY_ENDED_ERROR = "Select a subarea that is not already ended by another change";

  private final CorrectionStagedPayloadService correctionStagedPayloadService;
  private final LicencePositionStagedPayloadService licencePositionStagedPayloadService;

  SubareaEndValidator(
      CorrectionStagedPayloadService correctionStagedPayloadService,
      LicencePositionStagedPayloadService licencePositionStagedPayloadService
  ) {
    this.correctionStagedPayloadService = correctionStagedPayloadService;
    this.licencePositionStagedPayloadService = licencePositionStagedPayloadService;
  }

  /**
   * Validates the subarea end form.
   *
   * @param form               the submitted form
   * @param errors             the errors to reject fields on
   * @param subareaKeys        the keys of the subareas that can be ended
   * @param correctionPosition the position the subarea end is on
   * @param changeId           the change being corrected, or null when adding a new change
   * @return true if the form has errors
   */
  boolean validate(
      SubareaEndForm form,
      Errors errors,
      Set<String> subareaKeys,
      CorrectionPosition correctionPosition,
      @Nullable String changeId
  ) {
    if (StringUtils.isBlank(form.getSubarea())) {
      errors.rejectValue(SUBAREA_FIELD, "subarea.required", SUBAREA_ERROR);
    } else if (!subareaKeys.contains(form.getSubarea())) {
      errors.rejectValue(SUBAREA_FIELD, "subarea.invalid", SUBAREA_ERROR);
    } else if (getSubareaKeysEndedByOtherChanges(correctionPosition, changeId).contains(form.getSubarea())) {
      errors.rejectValue(SUBAREA_FIELD, "subarea.alreadyEnded", ALREADY_ENDED_ERROR);
    }

    return errors.hasErrors();
  }

  /**
   * Validates a subarea end against the licence position state going into its change.
   *
   * @param subareaEnd           the subarea end operation being validated
   * @param stateGoingIntoChange the state before the operation
   * @return list of error messages
   */
  public List<String> validate(
      SubareaEndOperation subareaEnd,
      LicencePositionState stateGoingIntoChange
  ) {
    var relinquished = stateGoingIntoChange.relinquishedSubareasOf(subareaEnd.blockFeatureId())
        .contains(subareaEnd.endedSubarea());

    return subareaEnd.doInputsMatchPreviousStateOutputs(stateGoingIntoChange) && !relinquished
        ? List.of(SubareaEndOperationRule.NOT_RELINQUISHED.getMessage())
        : List.of();
  }

  private Set<String> getSubareaKeysEndedByOtherChanges(
      CorrectionPosition correctionPosition,
      @Nullable String changeId
  ) {
    var otherChanges = correctionStagedPayloadService.findPositionStagedPayload(correctionPosition)
        .map(positionStagedPayload -> positionStagedPayload.getPayload().changes())
        .orElse(List.of())
        .stream()
        .filter(change -> !change.changeId().equals(changeId))
        .toList();

    return licencePositionStagedPayloadService.getAddOperationsOfType(otherChanges, SubareaEndOperation.class).stream()
        .map(operation -> operation.endedSubarea().keyForBlockFeatureId(operation.blockFeatureId()))
        .collect(Collectors.toSet());
  }
}
