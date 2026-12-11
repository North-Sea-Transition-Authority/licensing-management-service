package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.supportinginformation;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import uk.co.nstauthority.licensingmanagementservice.file.FileUploadTestUtil;
import uk.co.nstauthority.licensingmanagementservice.validation.ValidatorTestingUtil;

class LicenceAssignmentApplicationSupportingInformationFormValidatorTest {

  private final LicenceAssignmentApplicationSupportingInformationFormValidator validator =
      new LicenceAssignmentApplicationSupportingInformationFormValidator();

  @Test
  void isValid_whenAnsweredWithoutAdditionalInformation_thenNoErrors() {
    var form = new LicenceAssignmentApplicationSupportingInformationForm();
    form.setHasSupportingDocuments(false);
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    var isValid = validator.isValid(form, bindingResult);

    assertThat(isValid).isTrue();
    assertThat(bindingResult.hasErrors()).isFalse();
  }

  @Test
  void isValid_whenNotAnswered_thenRequiredError() {
    var form = new LicenceAssignmentApplicationSupportingInformationForm();
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    var isValid = validator.isValid(form, bindingResult);

    assertThat(isValid).isFalse();
    assertThat(ValidatorTestingUtil.extractErrorMessages(bindingResult)).isEqualTo(Map.of(
        "hasSupportingDocuments", Set.of("Select if you have any supporting documents to provide with this application")
    ));
  }

  @Test
  void isValid_whenYesAndDocumentUploaded_thenNoErrors() {
    var form = new LicenceAssignmentApplicationSupportingInformationForm();
    form.setHasSupportingDocuments(true);
    form.setDocuments(List.of(FileUploadTestUtil.getUploadedFileFormWithDescription(
        FileUploadTestUtil.FILE_NAME_1,
        FileUploadTestUtil.FILE_DESCRIPTION_1
    )));
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    var isValid = validator.isValid(form, bindingResult);

    assertThat(isValid).isTrue();
    assertThat(bindingResult.hasErrors()).isFalse();
  }

  @Test
  void isValid_whenYesAndNoDocuments_thenError() {
    var form = new LicenceAssignmentApplicationSupportingInformationForm();
    form.setHasSupportingDocuments(true);
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    var isValid = validator.isValid(form, bindingResult);

    assertThat(isValid).isFalse();
    assertThat(ValidatorTestingUtil.extractErrorMessages(bindingResult)).isEqualTo(Map.of(
        "documents", Set.of("Upload at least one supporting document")
    ));
  }

  @Test
  void isValid_whenDocumentHasNoDescription_thenError() {
    var form = new LicenceAssignmentApplicationSupportingInformationForm();
    form.setHasSupportingDocuments(true);
    form.setDocuments(List.of(FileUploadTestUtil.getUploadedFileWithFileName(FileUploadTestUtil.FILE_NAME_1)));
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    var isValid = validator.isValid(form, bindingResult);

    assertThat(isValid).isFalse();
    assertThat(ValidatorTestingUtil.extractErrorMessages(bindingResult)).isEqualTo(Map.of(
        "documents[0].uploadedFileDescription", Set.of("Enter a file description")
    ));
  }

  @Test
  void isValid_whenNoAndDocumentHasNoDescription_thenNoErrors() {
    var form = new LicenceAssignmentApplicationSupportingInformationForm();
    form.setHasSupportingDocuments(false);
    form.setDocuments(List.of(FileUploadTestUtil.getUploadedFileWithFileName(FileUploadTestUtil.FILE_NAME_1)));
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    var isValid = validator.isValid(form, bindingResult);

    assertThat(isValid).isTrue();
    assertThat(bindingResult.hasErrors()).isFalse();
  }
}
