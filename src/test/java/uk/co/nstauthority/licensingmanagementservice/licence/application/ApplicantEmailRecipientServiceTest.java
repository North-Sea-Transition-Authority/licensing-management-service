package uk.co.nstauthority.licensingmanagementservice.licence.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationUnitQueryService;
import uk.co.nstauthority.licensingmanagementservice.licence.contact.LicenceContactService;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.teams.IndustryTeamService;
import uk.co.nstauthority.licensingmanagementservice.teams.Role;
import uk.co.nstauthority.licensingmanagementservice.teams.management.view.TeamMemberView;

@ExtendWith(MockitoExtension.class)
class ApplicantEmailRecipientServiceTest {

  private static final int ORG_UNIT_ID = 10;
  private static final int ORG_GROUP_ID = 20;

  @Mock
  private LicenceContactService licenceContactService;

  @Mock
  private IndustryTeamService industryTeamService;

  @Mock
  private OrganisationUnitQueryService organisationUnitQueryService;

  @InjectMocks
  private ApplicantEmailRecipientService service;

  private ApplicationDetail applicationDetail;

  @BeforeEach
  void setUp() {
    applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withResponsibleOrganisationUnitId(ORG_UNIT_ID)
        .build();
  }

  @Test
  void getRecipientEmails_whenSubmittersAndLicenceContact_thenReturnsBothInLowerCase() {
    when(organisationUnitQueryService.findOrganisationGroupIdByUnitId(ORG_UNIT_ID)).thenReturn(Optional.of(ORG_GROUP_ID));
    when(industryTeamService.getSubmitterDetails(ORG_GROUP_ID)).thenReturn(List.of(submitter("Submitter@Example.com")));
    when(licenceContactService.getContactEmailForLicensee(applicationDetail.getLicence(), ORG_UNIT_ID))
        .thenReturn(Optional.of("Contact@Example.com"));

    var result = service.getRecipientEmails(applicationDetail);

    assertThat(result).containsExactly("submitter@example.com", "contact@example.com");
  }

  @Test
  void getRecipientEmails_whenLicenceContactIsAlsoSubmitter_thenReturnsItOnce() {
    when(organisationUnitQueryService.findOrganisationGroupIdByUnitId(ORG_UNIT_ID)).thenReturn(Optional.of(ORG_GROUP_ID));
    when(industryTeamService.getSubmitterDetails(ORG_GROUP_ID)).thenReturn(List.of(submitter("Submitter@Example.com")));
    when(licenceContactService.getContactEmailForLicensee(applicationDetail.getLicence(), ORG_UNIT_ID))
        .thenReturn(Optional.of("submitter@example.com"));

    var result = service.getRecipientEmails(applicationDetail);

    assertThat(result).containsExactly("submitter@example.com");
  }

  @Test
  void getRecipientEmails_whenNoOrganisationGroup_thenReturnsLicenceContactOnly() {
    when(organisationUnitQueryService.findOrganisationGroupIdByUnitId(ORG_UNIT_ID)).thenReturn(Optional.empty());
    when(licenceContactService.getContactEmailForLicensee(applicationDetail.getLicence(), ORG_UNIT_ID))
        .thenReturn(Optional.of("contact@example.com"));

    var result = service.getRecipientEmails(applicationDetail);

    assertThat(result).containsExactly("contact@example.com");
    verifyNoInteractions(industryTeamService);
  }

  @Test
  void getRecipientEmails_whenLicenceContactBlank_thenReturnsSubmittersOnly() {
    when(organisationUnitQueryService.findOrganisationGroupIdByUnitId(ORG_UNIT_ID)).thenReturn(Optional.of(ORG_GROUP_ID));
    when(industryTeamService.getSubmitterDetails(ORG_GROUP_ID)).thenReturn(List.of(submitter("submitter@example.com")));
    when(licenceContactService.getContactEmailForLicensee(applicationDetail.getLicence(), ORG_UNIT_ID))
        .thenReturn(Optional.of(" "));

    var result = service.getRecipientEmails(applicationDetail);

    assertThat(result).containsExactly("submitter@example.com");
  }

  private TeamMemberView submitter(String email) {
    return new TeamMemberView(
        1L, "Mr", "Sub", "Mitter", email, "123", UUID.randomUUID(), List.of(Role.APPLICATION_SUBMITTER), false
    );
  }
}
