package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change;

import java.util.Set;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.ValidationUtils;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrection;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.AdministratorOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.ExplorationOperatorOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenceOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenseeOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.PartialSurrenderOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SetEquityOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.StorageOperatorOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaSetEquityOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaTransferEquityOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.TransferEquityOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.transaction.LicenceTransaction;
import uk.co.nstauthority.licensingmanagementservice.licence.transaction.LicenceTransactionService;

@Component
public class AddPositionChangeFormValidator {

  private static final String CHANGE_TYPE_FIELD = "changeType";
  private static final String SUBAREA_FIELD = "subarea";
  private static final String TRANSFER_EQUITY_SUBAREA_FIELD = "transferEquitySubarea";

  private final LicenceTransactionService licenceTransactionService;

  public AddPositionChangeFormValidator(
      LicenceTransactionService licenceTransactionService
  ) {
    this.licenceTransactionService = licenceTransactionService;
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
    var subarea = form.getSubarea();

    if (selected == null
        || !selected.isAvailableForCorrection(correction.getLicence().getType())
        || (AddPositionChangeType.SUBAREA_END == selected && !hasRelinquishedSubareas)) {
      errors.rejectValue(CHANGE_TYPE_FIELD, "changeType.invalid", "Select the type of change to add");
    } else if (AddPositionChangeType.SUBAREA_SET_EQUITY == selected
        && (StringUtils.isBlank(subarea) || !subareaKeys.contains(subarea))) {
      errors.rejectValue(SUBAREA_FIELD, "subarea.invalid", "Select the subarea to set equity for");
    } else if (AddPositionChangeType.SUBAREA_TRANSFER_EQUITY == selected
        && (StringUtils.isBlank(form.getTransferEquitySubarea())
        || !subareaKeys.contains(form.getTransferEquitySubarea()))) {
      errors.rejectValue(TRANSFER_EQUITY_SUBAREA_FIELD, "transferEquitySubarea.invalid",
          "Select the subarea to transfer equity for");
    } else if (changeOnTransactionAlreadyExists(selected, positionStagedPayload)) {
      errors.rejectValue(CHANGE_TYPE_FIELD, "changeType.exists",
          "%s change already exists on this transaction".formatted(selected.getDisplayName()));
    } else if (AddPositionChangeType.SUBAREA_SET_EQUITY == selected
        && changeOnSubareaOnTransactionAlreadyExists(subarea, positionStagedPayload, SubareaSetEquityOperation.class)) {
      errors.rejectValue(SUBAREA_FIELD, "subarea.exists",
          "%s change already exists for this subarea on this transaction".formatted(selected.getDisplayName()));
    } else if (AddPositionChangeType.SUBAREA_TRANSFER_EQUITY == selected
        && changeOnSubareaOnTransactionAlreadyExists(
            form.getTransferEquitySubarea(), positionStagedPayload, SubareaTransferEquityOperation.class)) {
      errors.rejectValue(TRANSFER_EQUITY_SUBAREA_FIELD, "transferEquitySubarea.exists",
          "%s change already exists for this subarea on this transaction".formatted(selected.getDisplayName()));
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

  private boolean changeOnTransactionAlreadyExists(
      AddPositionChangeType selected,
      LicencePositionStagedPayload positionStagedPayload
  ) {
    LicenceTransaction transaction = positionStagedPayload.getTargetLicencePosition() != null
        ? positionStagedPayload.getTargetLicencePosition().getLicenceTransaction()
        : null;
    LicenceType licenceType = positionStagedPayload.getTargetLicencePosition() != null
        ? positionStagedPayload.getTargetLicencePosition().getLicence().getType()
        : null;
    return switch (selected) {
      case ADMINISTRATOR ->
          licenceTransactionService.changeExistsOnTransaction(transaction, AdministratorOperation.class);
      case LICENSEE ->
          licenceTransactionService.changeExistsOnTransaction(transaction, LicenseeOperation.class);
      case STORAGE_OPERATOR ->
          licenceTransactionService.changeExistsOnTransaction(transaction, StorageOperatorOperation.class);
      case EXPLORATION_OPERATOR ->
          licenceTransactionService.changeExistsOnTransaction(transaction, ExplorationOperatorOperation.class);
      case SET_EQUITY ->
          licenceTransactionService.changeExistsOnTransaction(transaction, SetEquityOperation.class);
      case TRANSFER_EQUITY ->
          licenceTransactionService.changeExistsOnTransaction(transaction, TransferEquityOperation.class);
      case PARTIAL_SURRENDER ->
          LicenceType.CARBON_STORAGE.equals(licenceType) && licenceTransactionService.changeExistsOnTransaction(
              transaction,
              PartialSurrenderOperation.class);
      //Validated elsewhere
      case SUBAREA_SET_EQUITY, SUBAREA, SUBAREA_END, SUBAREA_TRANSFER_EQUITY -> false;
      //Operation not implemented yet
      case PRODUCING_AND_PRE_PRODUCING_AREA, SUBAREA_OPERATOR, SUBAREA_BENEFICIAL_INTEREST,
           FIELD_OPERATOR, FIELD_BENEFICIAL_INTEREST, BLOCK_SUBAREA -> false;
    };
  }

  private boolean changeOnSubareaOnTransactionAlreadyExists(
      String selectedSubarea,
      LicencePositionStagedPayload positionStagedPayload,
      Class<? extends LicenceOperation> operationType
  ) {
    LicenceTransaction transaction = positionStagedPayload.getTargetLicencePosition() != null
        ? positionStagedPayload.getTargetLicencePosition().getLicenceTransaction()
        : null;
    return licenceTransactionService.changeExistsOnSubareaOnTransaction(selectedSubarea, transaction, operationType);
  }
}
