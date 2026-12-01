package uk.co.nstauthority.licensingmanagementservice.caseevent.casenote;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.file.FileUploadTestUtil;
import uk.co.nstauthority.licensingmanagementservice.validation.ValidatorTestingUtil;

@ExtendWith(MockitoExtension.class)
class CaseNoteFormValidatorTest {

  private final CaseNoteFormValidator validator = new CaseNoteFormValidator();

  @Test
  void isValid_whenNoteTextAndNoFiles_thenValid() {
    var form = new CaseNoteForm();
    form.setNoteText("Chased the operator for the missing map");
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    var result = validator.isValid(form, bindingResult);

    assertThat(result).isTrue();
    assertThat(bindingResult.hasErrors()).isFalse();
  }

  @Test
  void isValid_whenNoteTextAndFilesWithDescriptions_thenValid() {
    var form = new CaseNoteForm();
    form.setNoteText("Chased the operator for the missing map");
    form.setDocuments(List.of(FileUploadTestUtil.getUploadedFileFormWithDescription("map.pdf", "Licence area map")));
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    var result = validator.isValid(form, bindingResult);

    assertThat(result).isTrue();
    assertThat(bindingResult.hasErrors()).isFalse();
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = "   ")
  void isValid_whenNoteTextBlank_thenNoteTextError(String noteText) {
    var form = new CaseNoteForm();
    form.setNoteText(noteText);
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    var result = validator.isValid(form, bindingResult);

    assertThat(result).isFalse();
    assertThat(ValidatorTestingUtil.extractErrorMessages(bindingResult))
        .isEqualTo(Map.of("noteText", Set.of("Enter the case note")));
  }

  @Test
  void isValid_whenFileHasNoDescription_thenDocumentsError() {
    var form = new CaseNoteForm();
    form.setNoteText("Chased the operator for the missing map");
    form.setDocuments(FileUploadTestUtil.documentFormsWithMissingDescription);
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    var result = validator.isValid(form, bindingResult);

    assertThat(result).isFalse();
    assertThat(ValidatorTestingUtil.extractErrors(bindingResult)).containsOnlyKeys("documents[1].uploadedFileDescription");
  }
}
