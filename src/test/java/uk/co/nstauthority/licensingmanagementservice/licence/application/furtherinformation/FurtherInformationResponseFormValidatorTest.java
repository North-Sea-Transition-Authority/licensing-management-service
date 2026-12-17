package uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.validation.BeanPropertyBindingResult;
import uk.co.fivium.fileuploadlibrary.fds.UploadedFileForm;

class FurtherInformationResponseFormValidatorTest {

  private final FurtherInformationResponseFormValidator validator = new FurtherInformationResponseFormValidator();

  @Test
  void isValid_whenResponseTextEntered_thenValid() {
    var form = new FurtherInformationResponseForm();
    form.setResponseText("Here is the detail");
    var errors = new BeanPropertyBindingResult(form, "form");

    var result = validator.isValid(form, errors);

    assertThat(result).isTrue();
    assertThat(errors.hasErrors()).isFalse();
  }

  @Test
  void isValid_whenResponseTextBlank_thenInvalidWithRequiredError() {
    var form = new FurtherInformationResponseForm();
    form.setResponseText("   ");
    var errors = new BeanPropertyBindingResult(form, "form");

    var result = validator.isValid(form, errors);

    assertThat(result).isFalse();
    assertThat(errors.getFieldError("responseText").getDefaultMessage())
        .isEqualTo("Enter a response to the further information request");
  }

  @Test
  void isValid_whenDocumentHasBlankDescription_thenInvalidWithDocumentsError() {
    var form = new FurtherInformationResponseForm();
    form.setResponseText("Here is the detail");
    var document = new UploadedFileForm();
    document.setFileId(UUID.randomUUID());
    document.setFileDescription(" ");
    form.setDocuments(List.of(document));
    var errors = new BeanPropertyBindingResult(form, "form");

    var result = validator.isValid(form, errors);

    assertThat(result).isFalse();
    assertThat(errors.getFieldErrors()).anyMatch(error -> error.getField().startsWith("documents"));
  }
}
