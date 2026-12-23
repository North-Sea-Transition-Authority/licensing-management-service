package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.assignmentdetails;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.Month;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.AddPositionChangeType;

@ExtendWith(MockitoExtension.class)
class LicenceAssignmentApplicationAssignmentDetailsServiceTest {

  private static final LocalDate PRE_EMPTION_LATEST_DATE = LocalDate.of(2027, Month.JANUARY, 31);

  private final LicenceAssignmentApplicationDetail detail = new LicenceAssignmentApplicationDetail(UUID.randomUUID());

  @Mock
  private LicenceAssignmentApplicationService licenceAssignmentApplicationService;

  private LicenceAssignmentApplicationAssignmentDetailsService assignmentDetailsService;

  @BeforeEach
  void setUp() {
    assignmentDetailsService = new LicenceAssignmentApplicationAssignmentDetailsService(
        licenceAssignmentApplicationService,
        new LicenceAssignmentApplicationAssignmentDetailsFormValidator()
    );
  }

  @Test
  void save_whenCounterpartyDeedAsked_thenAllAnswersSaved() {
    detail.setLicenceType(LicenceType.SEAWARD_PRODUCTION);
    givenChangeTypes(AddPositionChangeType.LICENSEE);

    assignmentDetailsService.save(detail, form(false));

    verify(licenceAssignmentApplicationService).saveDetail(detail);
    assertThat(detail).usingRecursiveComparison().isEqualTo(expectedDetail(false, true));
  }

  @Test
  void save_whenMasterDeedUsed_thenCounterpartyDeedCleared() {
    detail.setLicenceType(LicenceType.SEAWARD_PRODUCTION);
    detail.setCounterpartyDeed(true);
    givenChangeTypes(AddPositionChangeType.LICENSEE);

    assignmentDetailsService.save(detail, form(true));

    verify(licenceAssignmentApplicationService).saveDetail(detail);
    assertThat(detail).usingRecursiveComparison().isEqualTo(expectedDetail(true, null));
  }

  @Test
  void save_whenCounterpartyDeedNoLongerApplies_thenCounterpartyDeedCleared() {
    detail.setLicenceType(LicenceType.SEAWARD_PRODUCTION);
    detail.setCounterpartyDeed(true);
    givenChangeTypes(AddPositionChangeType.ADMINISTRATOR);

    assignmentDetailsService.save(detail, form(false));

    verify(licenceAssignmentApplicationService).saveDetail(detail);
    assertThat(detail).usingRecursiveComparison().isEqualTo(expectedDetail(false, null));
  }

  @Test
  void save_whenFollowUpQuestionsHidden_thenFollowUpAnswersCleared() {
    detail.setLicenceType(LicenceType.CARBON_STORAGE);
    setAnswers(detail, true, null);
    var form = form(true);
    form.setPreEmptionAgreements(false);
    form.setHasSuspendedWells(false);
    form.setHasPipelineChanges(false);
    form.setThirdPartyApprovalsObtained(true);

    assignmentDetailsService.save(detail, form);

    var expected = expectedDetail(true, null);
    expected.setPreEmptionAgreements(false);
    expected.setPreEmptionRightsInvokable(null);
    expected.setPreEmptionLatestDate(null);
    expected.setHasSuspendedWells(false);
    expected.setSuspendedWells(null);
    expected.setHasPipelineChanges(false);
    expected.setPipelineReferences(null);
    expected.setThirdPartyApprovalsObtained(true);
    expected.setOutstandingApprovals(null);
    verify(licenceAssignmentApplicationService).saveDetail(detail);
    assertThat(detail).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void save_whenPreEmptionRightsNotInvokable_thenLatestDateCleared() {
    detail.setLicenceType(LicenceType.CARBON_STORAGE);
    setAnswers(detail, true, null);
    var form = form(true);
    form.setPreEmptionRightsInvokable(false);

    assignmentDetailsService.save(detail, form);

    var expected = expectedDetail(true, null);
    expected.setPreEmptionRightsInvokable(false);
    expected.setPreEmptionLatestDate(null);
    verify(licenceAssignmentApplicationService).saveDetail(detail);
    assertThat(detail).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void isComplete_whenAllAnswered_thenTrue() {
    detail.setLicenceType(LicenceType.SEAWARD_PRODUCTION);
    givenChangeTypes(AddPositionChangeType.LICENSEE);
    setAnswers(detail, false, true);

    var isComplete = assignmentDetailsService.isComplete(detail);

    assertThat(isComplete).isTrue();
  }

  @Test
  void isComplete_whenCounterpartyDeedAskedButNotAnswered_thenFalse() {
    detail.setLicenceType(LicenceType.SEAWARD_PRODUCTION);
    givenChangeTypes(AddPositionChangeType.LICENSEE);
    setAnswers(detail, false, null);

    var isComplete = assignmentDetailsService.isComplete(detail);

    assertThat(isComplete).isFalse();
  }

  @Test
  void isComplete_whenNotAnswered_thenFalse() {
    detail.setLicenceType(LicenceType.CARBON_STORAGE);

    var isComplete = assignmentDetailsService.isComplete(detail);

    assertThat(isComplete).isFalse();
  }

  @ParameterizedTest
  @EnumSource(value = LicenceType.class, names = {"LANDWARD_PRODUCTION", "SEAWARD_PRODUCTION"})
  void counterpartyDeedApplies_whenProductionAndAnyLicenceHasLicenseeChange_thenTrue(LicenceType licenceType) {
    detail.setLicenceType(licenceType);
    givenChangeTypes(AddPositionChangeType.ADMINISTRATOR, AddPositionChangeType.LICENSEE);

    var result = assignmentDetailsService.counterpartyDeedApplies(detail);

    assertThat(result).isTrue();
  }

  @Test
  void counterpartyDeedApplies_whenProductionWithoutLicenseeChange_thenFalse() {
    detail.setLicenceType(LicenceType.SEAWARD_PRODUCTION);
    givenChangeTypes(AddPositionChangeType.ADMINISTRATOR, AddPositionChangeType.BLOCK_SUBAREA);

    var result = assignmentDetailsService.counterpartyDeedApplies(detail);

    assertThat(result).isFalse();
  }

  @ParameterizedTest
  @EnumSource(
      value = LicenceType.class,
      names = {"LANDWARD_PRODUCTION", "SEAWARD_PRODUCTION"},
      mode = EnumSource.Mode.EXCLUDE
  )
  void counterpartyDeedApplies_whenNotProduction_thenFalse(LicenceType licenceType) {
    detail.setLicenceType(licenceType);

    var result = assignmentDetailsService.counterpartyDeedApplies(detail);

    assertThat(result).isFalse();
    verifyNoInteractions(licenceAssignmentApplicationService);
  }

  private void givenChangeTypes(AddPositionChangeType... changeTypes) {
    when(licenceAssignmentApplicationService.getChangeTypesForApplication(detail)).thenReturn(List.of(changeTypes));
  }

  private LicenceAssignmentApplicationDetail expectedDetail(Boolean masterDeedUsed, Boolean counterpartyDeed) {
    var expected = new LicenceAssignmentApplicationDetail(detail.getId());
    expected.setLicenceType(detail.getLicenceType());
    setAnswers(expected, masterDeedUsed, counterpartyDeed);
    return expected;
  }

  private static void setAnswers(LicenceAssignmentApplicationDetail target,
                                 Boolean masterDeedUsed,
                                 Boolean counterpartyDeed) {
    target.setRetainedInterest("Retained interest");
    target.setMasterDeedUsed(masterDeedUsed);
    target.setCounterpartyDeed(counterpartyDeed);
    target.setControllingInterestVotingArrangements("Voting arrangements");
    target.setBareBeneficiaries("Bare beneficiaries");
    target.setPreEmptionAgreements(true);
    target.setPreEmptionRightsInvokable(true);
    target.setPreEmptionLatestDate(PRE_EMPTION_LATEST_DATE);
    target.setHasSuspendedWells(true);
    target.setSuspendedWells("Suspended wells");
    target.setHasPipelineChanges(true);
    target.setPipelineReferences("PWA references");
    target.setThirdPartyApprovalsObtained(false);
    target.setOutstandingApprovals("Outstanding approvals");
  }

  private static LicenceAssignmentApplicationAssignmentDetailsForm form(Boolean masterDeedUsed) {
    var form = new LicenceAssignmentApplicationAssignmentDetailsForm();
    form.getRetainedInterest().setInputValue("Retained interest");
    form.setMasterDeedUsed(masterDeedUsed);
    form.setCounterpartyDeed(true);
    form.getControllingInterestVotingArrangements().setInputValue("Voting arrangements");
    form.getBareBeneficiaries().setInputValue("Bare beneficiaries");
    form.setPreEmptionAgreements(true);
    form.setPreEmptionRightsInvokable(true);
    form.getPreEmptionLatestDate().setDate(PRE_EMPTION_LATEST_DATE);
    form.setHasSuspendedWells(true);
    form.getSuspendedWells().setInputValue("Suspended wells");
    form.setHasPipelineChanges(true);
    form.getPipelineReferences().setInputValue("PWA references");
    form.setThirdPartyApprovalsObtained(false);
    form.getOutstandingApprovals().setInputValue("Outstanding approvals");
    return form;
  }
}
