package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.workprogramme;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import uk.co.nstauthority.licensingmanagementservice.validation.ValidatorTestingUtil;

class LicenceAssignmentApplicationWorkProgrammeFormValidatorTest {

  private final LicenceAssignmentApplicationWorkProgrammeFormValidator validator =
      new LicenceAssignmentApplicationWorkProgrammeFormValidator();

  @Test
  void isValid_whenCompleted_thenNoErrors() {
    var form = form(true, null);
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    var isValid = validator.isValid(form, bindingResult);

    assertThat(isValid).isTrue();
    assertThat(bindingResult.hasErrors()).isFalse();
  }

  @Test
  void isValid_whenNotCompletedWithRemainingObligations_thenNoErrors() {
    var form = form(false, "Two wells still to drill");
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    var isValid = validator.isValid(form, bindingResult);

    assertThat(isValid).isTrue();
    assertThat(bindingResult.hasErrors()).isFalse();
  }

  @Test
  void isValid_whenNothingAnswered_thenRequiredError() {
    var form = form(null, null);
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    var isValid = validator.isValid(form, bindingResult);

    assertThat(isValid).isFalse();
    assertThat(ValidatorTestingUtil.extractErrorMessages(bindingResult)).isEqualTo(Map.of(
        "workProgrammeCompleted", Set.of("Select if the work programme has been completed")
    ));
  }

  @Test
  void isValid_whenNotCompletedWithoutRemainingObligations_thenRequiredError() {
    var form = form(false, null);
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    var isValid = validator.isValid(form, bindingResult);

    assertThat(isValid).isFalse();
    assertThat(ValidatorTestingUtil.extractErrorMessages(bindingResult)).isEqualTo(Map.of(
        "remainingObligations.inputValue", Set.of("Enter the remaining obligations")
    ));
  }

  private static LicenceAssignmentApplicationWorkProgrammeForm form(Boolean workProgrammeCompleted,
                                                                    String remainingObligations) {
    var form = new LicenceAssignmentApplicationWorkProgrammeForm();
    form.setWorkProgrammeCompleted(workProgrammeCompleted);
    form.getRemainingObligations().setInputValue(remainingObligations);
    return form;
  }
}
