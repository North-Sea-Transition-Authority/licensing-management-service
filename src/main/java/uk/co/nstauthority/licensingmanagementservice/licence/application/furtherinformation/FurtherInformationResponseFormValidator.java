package uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation;

import org.springframework.stereotype.Service;
import org.springframework.validation.Errors;
import org.springframework.validation.ValidationUtils;
import uk.co.nstauthority.licensingmanagementservice.file.FileValidationUtil;

@Service
public class FurtherInformationResponseFormValidator {

  public boolean isValid(FurtherInformationResponseForm form, Errors errors) {
    ValidationUtils.rejectIfEmptyOrWhitespace(
        errors,
        "responseText",
        "responseText.required",
        "Enter a response to the further information request"
    );

    FileValidationUtil.validator()
        .withMandatoryDescriptions(true)
        .withMinimumNumberOfFiles(0, "")
        .validate(errors, form.getDocuments(), "documents");

    return !errors.hasErrors();
  }
}
