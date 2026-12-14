package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.workprogramme;

import org.apache.commons.lang3.BooleanUtils;
import org.springframework.stereotype.Service;
import org.springframework.validation.Errors;
import org.springframework.validation.ValidationUtils;
import uk.co.fivium.formlibrary.validator.string.StringInputValidator;

@Service
class LicenceAssignmentApplicationWorkProgrammeFormValidator {

  boolean isValid(LicenceAssignmentApplicationWorkProgrammeForm form, Errors errors) {
    ValidationUtils.rejectIfEmpty(
        errors,
        "workProgrammeCompleted",
        "workProgrammeCompleted.required",
        "Select if the work programme has been completed"
    );

    if (BooleanUtils.isFalse(form.getWorkProgrammeCompleted())) {
      StringInputValidator.builder()
          .emptyInputErrorMessage("Enter the remaining obligations")
          .validate(form.getRemainingObligations(), errors);
    }

    return !errors.hasErrors();
  }

}
