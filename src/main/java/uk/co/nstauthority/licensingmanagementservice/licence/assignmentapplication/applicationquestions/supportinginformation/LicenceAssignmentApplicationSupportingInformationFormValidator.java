package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.supportinginformation;

import org.apache.commons.lang3.BooleanUtils;
import org.springframework.stereotype.Service;
import org.springframework.validation.Errors;
import org.springframework.validation.ValidationUtils;
import uk.co.nstauthority.licensingmanagementservice.file.FileValidationUtil;

@Service
class LicenceAssignmentApplicationSupportingInformationFormValidator {

  boolean isValid(LicenceAssignmentApplicationSupportingInformationForm form, Errors errors) {
    ValidationUtils.rejectIfEmpty(
        errors,
        "hasSupportingDocuments",
        "hasSupportingDocuments.required",
        "Select if you have any supporting documents to provide with this application"
    );

    if (BooleanUtils.isTrue(form.getHasSupportingDocuments())) {
      FileValidationUtil.validator()
          .withMandatoryDescriptions(true)
          .withMinimumNumberOfFiles(1, "Upload at least one supporting document")
          .validate(errors, form.getDocuments(), "documents");
    }

    return !errors.hasErrors();
  }

}
