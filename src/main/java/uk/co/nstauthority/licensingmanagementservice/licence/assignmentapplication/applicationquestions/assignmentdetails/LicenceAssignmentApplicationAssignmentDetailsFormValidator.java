package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.assignmentdetails;

import org.springframework.stereotype.Service;
import org.springframework.validation.Errors;
import org.springframework.validation.ValidationUtils;
import uk.co.fivium.formlibrary.validator.date.ThreeFieldDateInputValidator;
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

    ValidationUtils.rejectIfEmpty(
        errors,
        "preEmptionAgreements",
        "preEmptionAgreements.required",
        "Select if this application is pursuant to pre-emption agreements"
    );

    if (form.isPreEmptionRightsInvokableAsked()) {
      ValidationUtils.rejectIfEmpty(
          errors,
          "preEmptionRightsInvokable",
          "preEmptionRightsInvokable.required",
          "Select if any party could still invoke pre-emption rights"
      );
    }

    if (form.isPreEmptionLatestDateAsked()) {
      ThreeFieldDateInputValidator.builder()
          .emptyInputErrorMessage("Enter the latest date at which this application could be pre-empted")
          .validate(form.getPreEmptionLatestDate(), errors);
    }

    ValidationUtils.rejectIfEmpty(
        errors,
        "hasSuspendedWells",
        "hasSuspendedWells.required",
        "Select if there are any suspended wells on the assignment acreage"
    );

    if (form.isSuspendedWellsAsked()) {
      StringInputValidator.builder()
          .emptyInputErrorMessage("Enter all suspended wells")
          .validate(form.getSuspendedWells(), errors);
    }

    ValidationUtils.rejectIfEmpty(
        errors,
        "hasPipelineChanges",
        "hasPipelineChanges.required",
        "Select if there are any changes to pipelines covered by a PWA"
    );

    if (form.isPipelineReferencesAsked()) {
      StringInputValidator.builder()
          .emptyInputErrorMessage("Enter the relevant PWA references")
          .validate(form.getPipelineReferences(), errors);
    }

    ValidationUtils.rejectIfEmpty(
        errors,
        "thirdPartyApprovalsObtained",
        "thirdPartyApprovalsObtained.required",
        "Select if all third-party approvals have been obtained"
    );

    if (form.isOutstandingApprovalsAsked()) {
      StringInputValidator.builder()
          .emptyInputErrorMessage("Enter the parties and approvals which are outstanding")
          .validate(form.getOutstandingApprovals(), errors);
    }

    return !errors.hasErrors();
  }

}
