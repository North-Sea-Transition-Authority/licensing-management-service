package uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.uploaddsp;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import uk.co.nstauthority.licensingmanagementservice.file.FileUploadTestUtil;
import uk.co.nstauthority.licensingmanagementservice.validation.ValidatorTestingUtil;

class UploadDspFormValidatorCorrectionTest {

  private final UploadDspFormValidator validator = new UploadDspFormValidator(Clock.systemUTC());

  private UploadDspForm buildValidForm() {
    var form = new UploadDspForm();
    form.setDspAction(UploadDspAction.CORRECT);
    form.setFinalDecisionSupportPapers(List.of(
        FileUploadTestUtil.getUploadedFileFormWithDescription("corrected.pdf", "Corrected paper")));
    return form;
  }

  @Test
  void isValidUpdate_whenActionAndFile_returnsTrue() {
    var form = buildValidForm();
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    assertThat(validator.isValidUpdate(form, List.of(), bindingResult)).isTrue();
    assertThat(bindingResult.hasErrors()).isFalse();
  }

  @Test
  void isValidUpdate_whenNoAction_returnsFalse() {
    var form = buildValidForm();
    form.setDspAction(null);
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    assertThat(validator.isValidUpdate(form, List.of(), bindingResult)).isFalse();
    assertThat(bindingResult.hasFieldErrors("dspAction")).isTrue();
  }

  @Test
  void isValidUpdate_whenNoFiles_returnsFalse() {
    var form = buildValidForm();
    form.setFinalDecisionSupportPapers(List.of());
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    assertThat(validator.isValidUpdate(form, List.of(), bindingResult)).isFalse();
    assertThat(bindingResult.hasFieldErrors("finalDecisionSupportPapers")).isTrue();
  }

  @Test
  void isValidUpdate_whenCorrectingFinalDspAmongAddendums_returnsTrue() {
    var form = buildValidForm();
    form.setReplaceTarget(UploadDspForm.FINAL_DSP_TARGET);
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    assertThat(validator.isValidUpdate(form, List.of(UUID.randomUUID()), bindingResult)).isTrue();
  }

  @Test
  void isValidUpdate_whenCorrectingAddendumAndFile_returnsTrue() {
    var addendumIds = List.of(UUID.randomUUID(), UUID.randomUUID());
    var form = new UploadDspForm();
    form.setDspAction(UploadDspAction.CORRECT);
    form.setReplaceTarget(addendumIds.get(1).toString());
    form.setCorrectedAddendums(List.of(
        List.of(),
        List.of(FileUploadTestUtil.getUploadedFileFormWithDescription("corrected.pdf", "Corrected addendum"))));
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    assertThat(validator.isValidUpdate(form, addendumIds, bindingResult)).isTrue();
  }

  @Test
  void isValidUpdate_whenCorrectingAddendumWithNoFile_returnsFalse() {
    var addendumIds = List.of(UUID.randomUUID(), UUID.randomUUID());
    var form = new UploadDspForm();
    form.setDspAction(UploadDspAction.CORRECT);
    form.setReplaceTarget(addendumIds.get(1).toString());
    form.setCorrectedAddendums(List.of(List.of(), List.of()));
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    assertThat(validator.isValidUpdate(form, addendumIds, bindingResult)).isFalse();
    assertThat(bindingResult.hasFieldErrors("correctedAddendums[1]")).isTrue();
  }

  @Test
  void isValidUpdate_whenCorrectingAddendumWithSeveralFiles_returnsTrue() {
    var addendumIds = List.of(UUID.randomUUID());
    var form = new UploadDspForm();
    form.setDspAction(UploadDspAction.CORRECT);
    form.setReplaceTarget(addendumIds.get(0).toString());
    form.setCorrectedAddendums(List.of(List.of(
        FileUploadTestUtil.getUploadedFileFormWithDescription("one.pdf", "One"),
        FileUploadTestUtil.getUploadedFileFormWithDescription("two.pdf", "Two"))));
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    assertThat(validator.isValidUpdate(form, addendumIds, bindingResult)).isTrue();
  }

  @Test
  void isValidUpdate_whenAddendumsExistAndNoTargetSelected_returnsFalse() {
    var form = buildValidForm();
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    assertThat(validator.isValidUpdate(form, List.of(UUID.randomUUID()), bindingResult)).isFalse();
    assertThat(bindingResult.hasFieldErrors("replaceTarget")).isTrue();
  }

  @Test
  void isValidUpdate_whenTargetIsNotAnAddendumOfTheApplication_returnsFalse() {
    var form = buildValidForm();
    form.setReplaceTarget(UUID.randomUUID().toString());
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    assertThat(validator.isValidUpdate(form, List.of(UUID.randomUUID()), bindingResult)).isFalse();
    assertThat(bindingResult.hasFieldErrors("replaceTarget")).isTrue();
  }

  @Test
  void isValidUpdate_whenNoAddendumsExistButTargetNamesOne_returnsFalse() {
    var form = buildValidForm();
    form.setReplaceTarget(UUID.randomUUID().toString());
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    assertThat(validator.isValidUpdate(form, List.of(), bindingResult)).isFalse();
    assertThat(bindingResult.hasFieldErrors("replaceTarget")).isTrue();
  }

  @Test
  void isValidUpdate_whenAddendumActionAndFile_returnsTrue() {
    var form = new UploadDspForm();
    form.setDspAction(UploadDspAction.ADD_ADDENDUM);
    form.setDspAddendums(List.of(
        FileUploadTestUtil.getUploadedFileFormWithDescription("addendum.pdf", "Addendum")));
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    assertThat(validator.isValidUpdate(form, List.of(), bindingResult)).isTrue();
    assertThat(bindingResult.hasErrors()).isFalse();
  }

  @Test
  void isValidUpdate_whenAddendumActionAndNoAddendumFiles_returnsFalse() {
    var form = buildValidForm();
    form.setDspAction(UploadDspAction.ADD_ADDENDUM);
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    assertThat(validator.isValidUpdate(form, List.of(), bindingResult)).isFalse();
    assertThat(bindingResult.hasFieldErrors("dspAddendums")).isTrue();
    assertThat(bindingResult.hasFieldErrors("finalDecisionSupportPapers")).isFalse();
  }
}
