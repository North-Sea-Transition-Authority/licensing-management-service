package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.assignmentdetails;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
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
        "bareBeneficiaries.inputValue", Set.of("Enter the bare beneficiaries"),
        "preEmptionAgreements", Set.of("Select if this application is pursuant to pre-emption agreements"),
        "hasSuspendedWells", Set.of("Select if there are any suspended wells on the assignment acreage"),
        "hasPipelineChanges", Set.of("Select if there are any changes to pipelines covered by a PWA"),
        "thirdPartyApprovalsObtained", Set.of("Select if all third-party approvals have been obtained")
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

  @Test
  void isValid_whenFollowUpQuestionsShownButNotAnswered_thenErrors() {
    var form = validForm();
    form.setPreEmptionAgreements(true);
    form.setHasSuspendedWells(true);
    form.setHasPipelineChanges(true);
    form.setThirdPartyApprovalsObtained(false);
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    var isValid = validator.isValid(form, bindingResult, false);

    assertThat(isValid).isFalse();
    assertThat(ValidatorTestingUtil.extractErrorMessages(bindingResult)).isEqualTo(Map.of(
        "preEmptionRightsInvokable", Set.of("Select if any party could still invoke pre-emption rights"),
        "suspendedWells.inputValue", Set.of("Enter all suspended wells"),
        "pipelineReferences.inputValue", Set.of("Enter the relevant PWA references"),
        "outstandingApprovals.inputValue", Set.of("Enter the parties and approvals which are outstanding")
    ));
  }

  @Test
  void isValid_whenPreEmptionLatestDateAskedButNotAnswered_thenError() {
    var form = validForm();
    form.setPreEmptionAgreements(true);
    form.setPreEmptionRightsInvokable(true);
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    var isValid = validator.isValid(form, bindingResult, false);

    assertThat(isValid).isFalse();
    assertThat(ValidatorTestingUtil.extractErrorMessages(bindingResult)).isEqualTo(Map.of(
        "preEmptionLatestDate.dayInput.inputValue",
        Set.of("Enter the latest date at which this application could be pre-empted"),
        "preEmptionLatestDate.monthInput.inputValue", Set.of(""),
        "preEmptionLatestDate.yearInput.inputValue", Set.of("")
    ));
  }

  @ParameterizedTest
  @CsvSource({
      "true, false",
      "false, true"
  })
  void isValid_whenPreEmptionLatestDateNotAsked_thenNotRequired(boolean preEmptionAgreements,
                                                                 boolean preEmptionRightsInvokable) {
    var form = validForm();
    form.setPreEmptionAgreements(preEmptionAgreements);
    form.setPreEmptionRightsInvokable(preEmptionRightsInvokable);
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    var isValid = validator.isValid(form, bindingResult, false);

    assertThat(isValid).isTrue();
    assertThat(ValidatorTestingUtil.extractErrorMessages(bindingResult)).isEmpty();
  }

  @Test
  void isValid_whenFollowUpQuestionsShownAndAnswered_thenNoErrors() {
    var form = formWithFollowUpQuestionsShown("Answer");
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    var isValid = validator.isValid(form, bindingResult, false);

    assertThat(isValid).isTrue();
    assertThat(ValidatorTestingUtil.extractErrorMessages(bindingResult)).isEmpty();
  }

  private static LicenceAssignmentApplicationAssignmentDetailsForm validForm() {
    var form = new LicenceAssignmentApplicationAssignmentDetailsForm();
    form.getRetainedInterest().setInputValue("Retained interest");
    form.setMasterDeedUsed(true);
    form.getControllingInterestVotingArrangements().setInputValue("Voting arrangements");
    form.getBareBeneficiaries().setInputValue("Bare beneficiaries");
    form.setPreEmptionAgreements(false);
    form.setHasSuspendedWells(false);
    form.setHasPipelineChanges(false);
    form.setThirdPartyApprovalsObtained(true);
    return form;
  }

  private static LicenceAssignmentApplicationAssignmentDetailsForm formWithFollowUpQuestionsShown(String textAnswer) {
    var form = new LicenceAssignmentApplicationAssignmentDetailsForm();
    form.getRetainedInterest().setInputValue(textAnswer);
    form.setMasterDeedUsed(true);
    form.getControllingInterestVotingArrangements().setInputValue(textAnswer);
    form.getBareBeneficiaries().setInputValue(textAnswer);
    form.setPreEmptionAgreements(true);
    form.setPreEmptionRightsInvokable(true);
    form.getPreEmptionLatestDate().setDate(LocalDate.of(2027, 1, 31));
    form.setHasSuspendedWells(true);
    form.getSuspendedWells().setInputValue(textAnswer);
    form.setHasPipelineChanges(true);
    form.getPipelineReferences().setInputValue(textAnswer);
    form.setThirdPartyApprovalsObtained(false);
    form.getOutstandingApprovals().setInputValue(textAnswer);
    return form;
  }
}
