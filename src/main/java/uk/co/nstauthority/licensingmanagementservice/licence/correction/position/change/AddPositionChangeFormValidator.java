package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change;

import java.util.Set;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.ValidationUtils;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrection;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.partialsurrender.PartialSurrenderCorrectionService;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.AdministratorOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.ExplorationOperatorOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenseeOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.PartialSurrenderOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SetEquityOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.StorageOperatorOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.TransferEquityOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChangeService;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayload;

@Component
public class AddPositionChangeFormValidator {

  private static final String CHANGE_TYPE_FIELD = "changeType";
  private static final String SUBAREA_FIELD = "subarea";
  private static final String TRANSFER_EQUITY_SUBAREA_FIELD = "transferEquitySubarea";

  private final LicencePositionChangeService licencePositionChangeService;
  private final PartialSurrenderCorrectionService partialSurrenderCorrectionService;

  public AddPositionChangeFormValidator(
      LicencePositionChangeService licencePositionChangeService,
      PartialSurrenderCorrectionService partialSurrenderCorrectionService
  ) {
    this.licencePositionChangeService = licencePositionChangeService;
    this.partialSurrenderCorrectionService = partialSurrenderCorrectionService;
  }

  public boolean hasErrors(
      AddPositionChangeForm form,
      Errors errors,
      LicenceCorrection correction,
      LicencePositionStagedPayload positionStagedPayload,
      Set<String> subareaKeys,
      boolean hasRelinquishedSubareas
  ) {
    ValidationUtils.rejectIfEmptyOrWhitespace(errors, CHANGE_TYPE_FIELD, "changeType.required",
        "Select the type of change to add");

    if (errors.hasErrors()) {
      return true;
    }

    var selected = parseChangeType(form.getChangeType());

    if (selected == null
        || !selected.isAvailableForCorrection(correction.getLicence().getType())
        || (AddPositionChangeType.SUBAREA_END == selected && !hasRelinquishedSubareas)) {
      errors.rejectValue(CHANGE_TYPE_FIELD, "changeType.invalid", "Select the type of change to add");
    } else if (changeAlreadyExists(selected, positionStagedPayload)) {
      errors.rejectValue(CHANGE_TYPE_FIELD, "changeType.exists",
          "%s has already been added to this position".formatted(selected.getDisplayName()));
    } else if (AddPositionChangeType.SUBAREA_SET_EQUITY == selected
        && (StringUtils.isBlank(form.getSubarea()) || !subareaKeys.contains(form.getSubarea()))) {
      errors.rejectValue(SUBAREA_FIELD, "subarea.invalid", "Select the subarea to set equity for");
    } else if (AddPositionChangeType.SUBAREA_TRANSFER_EQUITY == selected
        && (StringUtils.isBlank(form.getTransferEquitySubarea())
        || !subareaKeys.contains(form.getTransferEquitySubarea()))) {
      errors.rejectValue(TRANSFER_EQUITY_SUBAREA_FIELD, "transferEquitySubarea.invalid",
          "Select the subarea to transfer equity for");
    }

    return errors.hasErrors();
  }

  private AddPositionChangeType parseChangeType(String changeType) {
    try {
      return AddPositionChangeType.valueOf(changeType);
    } catch (IllegalArgumentException e) {
      return null;
    }
  }

  private boolean changeAlreadyExists(AddPositionChangeType selected, LicencePositionStagedPayload positionStagedPayload) {
    var livePositionId = positionStagedPayload.getTargetLicencePosition() != null
        ? positionStagedPayload.getTargetLicencePosition().getId()
        : null;
    return switch (selected) {
      case ADMINISTRATOR ->
          licencePositionChangeService.changeExists(livePositionId, AdministratorOperation.class);
      case SET_EQUITY -> licencePositionChangeService.changeExists(livePositionId, SetEquityOperation.class);
      case TRANSFER_EQUITY -> licencePositionChangeService.changeExists(livePositionId, TransferEquityOperation.class);
      case PARTIAL_SURRENDER ->
          licencePositionChangeService.changeExists(livePositionId, PartialSurrenderOperation.class)
              || partialSurrenderCorrectionService.hasStagedPartialSurrender(positionStagedPayload);
      case SUBAREA, SUBAREA_SET_EQUITY, SUBAREA_TRANSFER_EQUITY, SUBAREA_END, SUBAREA_OPERATOR, SUBAREA_BENEFICIAL_INTEREST,
           FIELD_OPERATOR, FIELD_BENEFICIAL_INTEREST, BLOCK_SUBAREA, PRODUCING_AND_PRE_PRODUCING_AREA -> false;
      case STORAGE_OPERATOR -> licencePositionChangeService.changeExists(livePositionId, StorageOperatorOperation.class);
      case EXPLORATION_OPERATOR -> licencePositionChangeService.changeExists(livePositionId, ExplorationOperatorOperation.class);
      case LICENSEE -> licencePositionChangeService.changeExists(livePositionId, LicenseeOperation.class);
    };
  }
}
