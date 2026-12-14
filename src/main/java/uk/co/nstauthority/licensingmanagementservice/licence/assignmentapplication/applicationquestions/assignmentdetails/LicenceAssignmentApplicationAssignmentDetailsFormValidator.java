package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.assignmentdetails;

import org.springframework.stereotype.Service;
import org.springframework.validation.Errors;
import org.springframework.validation.ValidationUtils;
import uk.co.fivium.formlibrary.validator.string.StringInputValidator;

@Service
class LicenceAssignmentApplicationAssignmentDetailsFormValidator {

  boolean isValid(LicenceAssignmentApplicationAssignmentDetailsForm form, Errors errors, boolean counterpartyDeedApplies) {
    StringInputValidator.builder()
        .emptyInputErrorMessage("Enter the retained interest")
        .validate(form.getRetainedInterest(), errors);

    ValidationUtils.rejectIfEmpty(
        errors,
        "masterDeedUsed",
        "masterDeedUsed.required",
        "Select if a master deed has been used"
    );

    if (form.isCounterpartyDeedAsked(counterpartyDeedApplies)) {
      ValidationUtils.rejectIfEmpty(
          errors,
          "counterpartyDeed",
          "counterpartyDeed.required",
          "Select if a counterparty deed has been used"
      );
    }

    StringInputValidator.builder()
        .emptyInputErrorMessage("Enter the controlling interest voting arrangements")
        .validate(form.getControllingInterestVotingArrangements(), errors);

    StringInputValidator.builder()
        .emptyInputErrorMessage("Enter the bare beneficiaries")
        .validate(form.getBareBeneficiaries(), errors);

    return !errors.hasErrors();
  }

}
