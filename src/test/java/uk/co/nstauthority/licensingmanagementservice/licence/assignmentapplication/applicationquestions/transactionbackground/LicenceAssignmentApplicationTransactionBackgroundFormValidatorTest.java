package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.transactionbackground;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.Month;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import uk.co.nstauthority.licensingmanagementservice.validation.ValidatorTestingUtil;

class LicenceAssignmentApplicationTransactionBackgroundFormValidatorTest {

  private final LicenceAssignmentApplicationTransactionBackgroundFormValidator validator =
      new LicenceAssignmentApplicationTransactionBackgroundFormValidator();

  @Test
  void isValid_whenAllAnswered_thenNoErrors() {
    var form = validForm();
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    var isValid = validator.isValid(form, bindingResult);

    assertThat(isValid).isTrue();
    assertThat(bindingResult.hasErrors()).isFalse();
  }

  @Test
  void isValid_whenNothingAnswered_thenRequiredErrors() {
    var form = new LicenceAssignmentApplicationTransactionBackgroundForm();
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    var isValid = validator.isValid(form, bindingResult);

    assertThat(isValid).isFalse();
    assertThat(ValidatorTestingUtil.extractErrorMessages(bindingResult)).isEqualTo(Map.of(
        "contractualEffectiveDate.dayInput.inputValue", Set.of("Enter the contractual effective date"),
        "contractualEffectiveDate.monthInput.inputValue", Set.of(""),
        "contractualEffectiveDate.yearInput.inputValue", Set.of(""),
        "assignmentDescription.inputValue", Set.of("Enter a description of the assignment"),
        "rationale.inputValue", Set.of("Enter a rationale")
    ));
  }

  private static LicenceAssignmentApplicationTransactionBackgroundForm validForm() {
    var form = new LicenceAssignmentApplicationTransactionBackgroundForm();
    form.getContractualEffectiveDate().setDate(LocalDate.of(2027, Month.JANUARY, 31));
    form.getAssignmentDescription().setInputValue("Sale of interest");
    form.getRationale().setInputValue("Portfolio change");
    return form;
  }
}
