package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.assignmentdetails;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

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
    when(licenceAssignmentApplicationService.getChangeTypes(detail)).thenReturn(List.of(changeTypes));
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
  }

  private static LicenceAssignmentApplicationAssignmentDetailsForm form(Boolean masterDeedUsed) {
    var form = new LicenceAssignmentApplicationAssignmentDetailsForm();
    form.getRetainedInterest().setInputValue("Retained interest");
    form.setMasterDeedUsed(masterDeedUsed);
    form.setCounterpartyDeed(true);
    form.getControllingInterestVotingArrangements().setInputValue("Voting arrangements");
    form.getBareBeneficiaries().setInputValue("Bare beneficiaries");
    return form;
  }
}
