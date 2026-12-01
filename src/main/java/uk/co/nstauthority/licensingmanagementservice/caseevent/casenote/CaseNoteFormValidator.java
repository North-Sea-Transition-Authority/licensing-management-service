package uk.co.nstauthority.licensingmanagementservice.caseevent.casenote;

import org.springframework.stereotype.Service;
import org.springframework.validation.Errors;
import org.springframework.validation.ValidationUtils;
import uk.co.nstauthority.licensingmanagementservice.file.FileValidationUtil;

@Service
public class CaseNoteFormValidator {

  public boolean isValid(CaseNoteForm form, Errors errors) {
    ValidationUtils.rejectIfEmptyOrWhitespace(
        errors,
        "noteText",
        "noteText.required",
        "Enter the case note"
    );

    FileValidationUtil.validator()
        .withMandatoryDescriptions(true)
        .withMinimumNumberOfFiles(0, "")
        .validate(errors, form.getDocuments(), "documents");

    return !errors.hasErrors();
  }
}
