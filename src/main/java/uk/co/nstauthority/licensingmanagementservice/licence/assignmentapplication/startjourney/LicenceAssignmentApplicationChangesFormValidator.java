package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

import org.springframework.stereotype.Service;
import org.springframework.validation.Errors;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.AddPositionChangeType;

@Service
class LicenceAssignmentApplicationChangesFormValidator {

  boolean isValid(
      LicenceAssignmentApplicationChangesForm form,
      Errors errors,
      LicenceType licenceType
  ) {
    var changeTypeOptions = AddPositionChangeType.getAssignmentOptions(licenceType);
    var changeTypes = form.getChangeTypes();

    if (changeTypes.isEmpty() || !changeTypeOptions.keySet().containsAll(changeTypes)) {
      errors.rejectValue("changeTypes", "changeTypes.required", "Select at least one change");
    }

    return !errors.hasErrors();
  }

}
