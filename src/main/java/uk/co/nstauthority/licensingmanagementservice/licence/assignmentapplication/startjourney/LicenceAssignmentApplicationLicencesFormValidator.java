package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.validation.Errors;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;

@Service
class LicenceAssignmentApplicationLicencesFormValidator {

  boolean isValid(Errors errors, List<Licence> selectedLicences) {
    if (selectedLicences.isEmpty()) {
      errors.rejectValue("licenceSelector", "licenceSelector.required", "Add at least one licence");
    }

    return !errors.hasErrors();
  }

}
