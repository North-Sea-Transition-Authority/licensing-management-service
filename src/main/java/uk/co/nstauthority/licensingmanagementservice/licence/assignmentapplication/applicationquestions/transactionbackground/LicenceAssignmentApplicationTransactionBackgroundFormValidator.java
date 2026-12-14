package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.transactionbackground;

import org.springframework.stereotype.Service;
import org.springframework.validation.Errors;
import uk.co.fivium.formlibrary.validator.date.ThreeFieldDateInputValidator;
import uk.co.fivium.formlibrary.validator.string.StringInputValidator;

@Service
class LicenceAssignmentApplicationTransactionBackgroundFormValidator {

  boolean isValid(LicenceAssignmentApplicationTransactionBackgroundForm form, Errors errors) {
    ThreeFieldDateInputValidator.builder()
        .emptyInputErrorMessage("Enter the contractual effective date")
        .validate(form.getContractualEffectiveDate(), errors);

    StringInputValidator.builder()
        .emptyInputErrorMessage("Enter a description of the assignment")
        .validate(form.getAssignmentDescription(), errors);

    StringInputValidator.builder()
        .emptyInputErrorMessage("Enter a rationale")
        .validate(form.getRationale(), errors);

    return !errors.hasErrors();
  }

}
