package uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.uploaddsp;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.validation.Errors;
import uk.co.fivium.fileuploadlibrary.fds.UploadedFileForm;
import uk.co.fivium.formlibrary.validator.date.ThreeFieldDateInputValidator;
import uk.co.nstauthority.licensingmanagementservice.file.FileValidationUtil;

@Service
public class UploadDspFormValidator {

  private final Clock clock;

  UploadDspFormValidator(Clock clock) {
    this.clock = clock;
  }

  boolean isValid(UploadDspForm form, Errors errors) {
    ThreeFieldDateInputValidator.builder()
        .emptyInputErrorMessage("Provide the decision date")
        .mustBeBeforeOrEqualTo(LocalDate.now(clock))
        .mustBeBeforeOrEqualToErrorMessage("Decision date must be today or in the past")
        .validate(form.getDecisionDate(), errors);

    validateFiles(
        form.getFinalDecisionSupportPapers(), errors, "finalDecisionSupportPapers", "Upload the Final Decision Support Paper");

    return !errors.hasErrors();
  }

  boolean isValidUpdate(UploadDspForm form, List<UUID> addendumIds, Errors errors) {
    if (form.getDspAction() == null) {
      errors.rejectValue("dspAction", "dspAction.required", "Select what you want to do");
    } else if (form.getDspAction() == UploadDspAction.ADD_ADDENDUM) {
      validateFiles(form.getDspAddendums(), errors, "dspAddendums", "Upload the DSP addendum");
    } else {
      validateCorrection(form, addendumIds, errors);
    }

    return !errors.hasErrors();
  }

  private void validateCorrection(UploadDspForm form, List<UUID> addendumIds, Errors errors) {
    var replacedAddendumIndex = form.getReplacedAddendumIndex(addendumIds);
    if (replacedAddendumIndex.isPresent()) {
      var index = replacedAddendumIndex.get();
      FileValidationUtil.validator()
          .withMinimumNumberOfFiles(1, "Upload the corrected DSP addendum")
          .validate(errors, form.getCorrectedAddendumFiles(index), "correctedAddendums[%d]".formatted(index));
    } else if (UploadDspForm.FINAL_DSP_TARGET.equals(form.getReplaceTarget())
        || (addendumIds.isEmpty() && StringUtils.isBlank(form.getReplaceTarget()))) {
      validateFiles(form.getFinalDecisionSupportPapers(), errors, "finalDecisionSupportPapers", "Upload the corrected DSP");
    } else {
      errors.rejectValue("replaceTarget", "replaceTarget.required", "Select which document you want to replace");
    }
  }

  private void validateFiles(List<UploadedFileForm> files, Errors errors, String path, String missingFilesMessage) {
    FileValidationUtil.validator()
        .withMinimumNumberOfFiles(1, missingFilesMessage)
        .validate(errors, files, path);
  }
}
