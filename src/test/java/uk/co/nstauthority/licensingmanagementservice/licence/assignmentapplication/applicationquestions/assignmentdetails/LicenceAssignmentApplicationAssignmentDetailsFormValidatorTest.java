package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.assignmentdetails;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import uk.co.nstauthority.licensingmanagementservice.validation.ValidatorTestingUtil;

class LicenceAssignmentApplicationAssignmentDetailsFormValidatorTest {

  private final LicenceAssignmentApplicationAssignmentDetailsFormValidator validator =
      new LicenceAssignmentApplicationAssignmentDetailsFormValidator();

  @Test
  void isValid_whenAllAnswered_thenNoErrors() {
    var form = validForm();
    form.setMasterDeedUsed(false);
    form.setCounterpartyDeed(true);
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    var isValid = validator.isValid(form, bindingResult, true);

    assertThat(isValid).isTrue();
    assertThat(bindingResult.hasErrors()).isFalse();
  }

  @Test
  void isValid_whenNotAnswered_thenRequiredErrors() {
    var form = new LicenceAssignmentApplicationAssignmentDetailsForm();
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    var isValid = validator.isValid(form, bindingResult, true);

    assertThat(isValid).isFalse();
    assertThat(ValidatorTestingUtil.extractErrorMessages(bindingResult)).isEqualTo(Map.of(
        "retainedInterest.inputValue", Set.of("Enter the retained interest"),
        "masterDeedUsed", Set.of("Select if a master deed has been used"),
        "controllingInterestVotingArrangements.inputValue", Set.of("Enter the controlling interest voting arrangements"),
        "bareBeneficiaries.inputValue", Set.of("Enter the bare beneficiaries")
    ));
  }

  @Test
  void isValid_whenMasterDeedNotUsedAndCounterpartyDeedAskedButNotAnswered_thenError() {
    var form = validForm();
    form.setMasterDeedUsed(false);
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    var isValid = validator.isValid(form, bindingResult, true);

    assertThat(isValid).isFalse();
    assertThat(ValidatorTestingUtil.extractErrorMessages(bindingResult)).isEqualTo(Map.of(
        "counterpartyDeed", Set.of("Select if a counterparty deed has been used")
    ));
  }

  @ParameterizedTest
  @CsvSource({
      "true, true",
      "true, false",
      "false, false"
  })
  void isValid_whenCounterpartyDeedNotAsked_thenNotRequired(boolean masterDeedUsed, boolean counterpartyDeedApplies) {
    var form = validForm();
    form.setMasterDeedUsed(masterDeedUsed);
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    var isValid = validator.isValid(form, bindingResult, counterpartyDeedApplies);

    assertThat(isValid).isTrue();
    assertThat(bindingResult.hasErrors()).isFalse();
  }

  private static LicenceAssignmentApplicationAssignmentDetailsForm validForm() {
    var form = new LicenceAssignmentApplicationAssignmentDetailsForm();
    form.getRetainedInterest().setInputValue("Retained interest");
    form.setMasterDeedUsed(true);
    form.getControllingInterestVotingArrangements().setInputValue("Voting arrangements");
    form.getBareBeneficiaries().setInputValue("Bare beneficiaries");
    return form;
  }
}
