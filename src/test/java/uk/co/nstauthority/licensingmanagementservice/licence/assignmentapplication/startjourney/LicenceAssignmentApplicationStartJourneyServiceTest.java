package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.entry;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.authentication.UserDetailService;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationUnitQueryService;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceService;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.SelectApplicationTypeService;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationLicence;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationService;
import uk.co.nstauthority.licensingmanagementservice.teams.IndustryRoleService;

@ExtendWith(MockitoExtension.class)
class LicenceAssignmentApplicationStartJourneyServiceTest {

  private static final LicenceType LICENCE_TYPE = LicenceType.SEAWARD_PRODUCTION;
  private static final int ORGANISATION_UNIT_ID = 10;

  @Mock
  private IndustryRoleService industryRoleService;

  @Mock
  private OrganisationUnitQueryService organisationUnitQueryService;

  @Mock
  private LicenceService licenceService;

  @Mock
  private SelectApplicationTypeService selectApplicationTypeService;

  @Mock
  private LicenceAssignmentApplicationService licenceAssignmentApplicationService;

  @Mock
  private UserDetailService userDetailService;

  @InjectMocks
  private LicenceAssignmentApplicationStartJourneyService licenceAssignmentApplicationStartJourneyService;

  @Test
  void getOrganisationOptions() {
    var user = ServiceUserDetailTestUtil.newBuilder().build();
    when(industryRoleService.getEditorOrSubmitterOrganisationUnitIds(user.wuaId()))
        .thenReturn(new LinkedHashSet<>(List.of(1, 2)));
    when(organisationUnitQueryService.getOrganisationUnitNamesByIds(List.of(1, 2)))
        .thenReturn(Map.of(1, "beta organisation", 2, "Alpha organisation"));

    var result = licenceAssignmentApplicationStartJourneyService.getOrganisationOptions(user);

    assertThat(result).containsExactly(
        entry("2", "Alpha organisation"),
        entry("1", "beta organisation")
    );
  }

  @Test
  void getLicencesOfType_whenLicenceOfOtherType_thenExcluded() {
    var licenceOfType = LicenceTestUtil.builder()
        .withId(1)
        .withLicenceType(LICENCE_TYPE)
        .build();
    var licenceOfOtherType = LicenceTestUtil.builder()
        .withId(2)
        .withLicenceType(LicenceType.CARBON_STORAGE)
        .build();
    when(licenceService.getLicencesByIds(List.of(1, 2))).thenReturn(List.of(licenceOfType, licenceOfOtherType));

    var result = licenceAssignmentApplicationStartJourneyService.getLicencesOfType(List.of(1, 2), LICENCE_TYPE);

    assertThat(result).containsExactly(licenceOfType);
  }

  @Test
  void getLicencesOfType_whenLicencesFound_thenReturnedInSubmittedOrder() {
    var firstLicence = LicenceTestUtil.builder()
        .withId(1)
        .withLicenceType(LICENCE_TYPE)
        .build();
    var secondLicence = LicenceTestUtil.builder()
        .withId(2)
        .withLicenceType(LICENCE_TYPE)
        .build();
    when(licenceService.getLicencesByIds(List.of(2, 1))).thenReturn(List.of(firstLicence, secondLicence));

    var result = licenceAssignmentApplicationStartJourneyService.getLicencesOfType(List.of(2, 1), LICENCE_TYPE);

    assertThat(result).containsExactly(secondLicence, firstLicence);
  }

  @Test
  void verifyDraftCanBeEditedOrThrow_whenDraft_thenLicenceTypeOfDetailIsChecked() {
    var detail = detail(ApplicationStatus.DRAFT);
    var user = ServiceUserDetailTestUtil.newBuilder().build();
    when(userDetailService.getUserDetail()).thenReturn(user);
    when(industryRoleService.getEditorOrSubmitterOrganisationUnitIds(user.wuaId()))
        .thenReturn(Set.of(ORGANISATION_UNIT_ID));

    licenceAssignmentApplicationStartJourneyService.verifyDraftCanBeEditedOrThrow(detail);

    verify(selectApplicationTypeService).verifyApplicationTypeCanBeStarted(
        LicenceType.CARBON_STORAGE,
        ApplicationType.LICENCE_ASSIGNMENT_APPLICATION
    );
  }

  @ParameterizedTest
  @EnumSource(value = ApplicationStatus.class, mode = EnumSource.Mode.EXCLUDE, names = "DRAFT")
  void verifyDraftCanBeEditedOrThrow_whenNotDraft_thenForbidden(ApplicationStatus status) {
    var detail = detail(status);

    assertThatThrownBy(() -> licenceAssignmentApplicationStartJourneyService.verifyDraftCanBeEditedOrThrow(detail))
        .isInstanceOfSatisfying(
            ResponseStatusException.class,
            exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN)
        );
  }

  @Test
  void verifyDraftCanBeEditedOrThrow_whenUserNotInResponsibleOrganisation_thenForbidden() {
    var detail = detail(ApplicationStatus.DRAFT);
    var user = ServiceUserDetailTestUtil.newBuilder().build();
    when(userDetailService.getUserDetail()).thenReturn(user);
    when(industryRoleService.getEditorOrSubmitterOrganisationUnitIds(user.wuaId())).thenReturn(Set.of(20));

    assertThatThrownBy(() -> licenceAssignmentApplicationStartJourneyService.verifyDraftCanBeEditedOrThrow(detail))
        .isInstanceOfSatisfying(
            ResponseStatusException.class,
            exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN)
        );
  }

  @Test
  void getApplicationLicence_whenLicenceOnApplication_thenReturned() {
    var detail = detail(ApplicationStatus.DRAFT);
    var applicationLicence = applicationLicence(1);
    when(licenceAssignmentApplicationService.getLicences(detail))
        .thenReturn(List.of(applicationLicence(2), applicationLicence));

    var result = licenceAssignmentApplicationStartJourneyService.getApplicationLicence(
        detail,
        applicationLicence.getLicence()
    );

    assertThat(result).isSameAs(applicationLicence);
  }

  @Test
  void getApplicationLicence_whenLicenceNotOnApplication_thenNotFound() {
    var detail = detail(ApplicationStatus.DRAFT);
    when(licenceAssignmentApplicationService.getLicences(detail)).thenReturn(List.of(applicationLicence(2)));
    var licence = LicenceTestUtil.builder().withId(1).build();

    assertThatThrownBy(() -> licenceAssignmentApplicationStartJourneyService.getApplicationLicence(detail, licence))
        .isInstanceOfSatisfying(
            ResponseStatusException.class,
            exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND)
        );
  }

  private static LicenceAssignmentApplicationDetail detail(ApplicationStatus status) {
    var detail = new LicenceAssignmentApplicationDetail(UUID.randomUUID());
    detail.setLicenceType(LicenceType.CARBON_STORAGE);
    detail.setStatus(status);
    detail.setResponsibleOrganisationUnitId(ORGANISATION_UNIT_ID);
    return detail;
  }

  private static LicenceAssignmentApplicationLicence applicationLicence(int licenceId) {
    var applicationLicence = new LicenceAssignmentApplicationLicence();
    applicationLicence.setLicence(LicenceTestUtil.builder().withId(licenceId).build());
    return applicationLicence;
  }
}
