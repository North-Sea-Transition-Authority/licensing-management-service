package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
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
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.SelectApplicationTypeService;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationLicence;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationService;
import uk.co.nstauthority.licensingmanagementservice.licence.internalapi.LicenceJson;
import uk.co.nstauthority.licensingmanagementservice.licence.licenceresponsibleorganisation.LicenceResponsibleOrganisation;
import uk.co.nstauthority.licensingmanagementservice.licence.licenceresponsibleorganisation.LicenceResponsibleOrganisationService;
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
  private SelectApplicationTypeService selectApplicationTypeService;

  @Mock
  private LicenceAssignmentApplicationService licenceAssignmentApplicationService;

  @Mock
  private UserDetailService userDetailService;

  @Mock
  private LicenceResponsibleOrganisationService licenceResponsibleOrganisationService;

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
  void searchLicences_whenReferenceDoesNotContainTerm_thenExcluded() {
    var detail = detail(ApplicationStatus.DRAFT);
    var matchingLicence = licence(1, LICENCE_TYPE, "P1");
    var otherLicence = licence(2, LICENCE_TYPE, "P2");
    when(licenceResponsibleOrganisationService.getAllByResponsibleOrganisationIdIn(List.of(ORGANISATION_UNIT_ID)))
        .thenReturn(List.of(licensee(matchingLicence), licensee(otherLicence)));

    var result = licenceAssignmentApplicationStartJourneyService.searchLicences(detail, "p1");

    assertThat(result).containsExactly(new LicenceJson(1, "P1"));
  }

  @Test
  void searchLicences_whenLicencesFound_thenSortedByReference() {
    var detail = detail(ApplicationStatus.DRAFT);
    var laterLicence = licence(1, LICENCE_TYPE, "P10");
    var earlierLicence = licence(2, LICENCE_TYPE, "P2");
    when(licenceResponsibleOrganisationService.getAllByResponsibleOrganisationIdIn(List.of(ORGANISATION_UNIT_ID)))
        .thenReturn(List.of(licensee(laterLicence), licensee(earlierLicence)));

    var result = licenceAssignmentApplicationStartJourneyService.searchLicences(detail, "P");

    assertThat(result).containsExactly(new LicenceJson(2, "P2"), new LicenceJson(1, "P10"));
  }

  @Test
  void getSelectableLicences_whenLicenceOfOtherType_thenExcluded() {
    var detail = detail(ApplicationStatus.DRAFT);
    var licenceOfType = licence(1, LICENCE_TYPE, "P1");
    var licenceOfOtherType = licence(2, LicenceType.CARBON_STORAGE, "CS2");
    when(licenceResponsibleOrganisationService.getAllByResponsibleOrganisationIdIn(List.of(ORGANISATION_UNIT_ID)))
        .thenReturn(List.of(licensee(licenceOfType), licensee(licenceOfOtherType)));

    var result = licenceAssignmentApplicationStartJourneyService.getSelectableLicences(List.of(1, 2), detail);

    assertThat(result).containsExactly(licenceOfType);
  }

  @Test
  void getSelectableLicences_whenOrganisationNotLicensee_thenExcluded() {
    var detail = detail(ApplicationStatus.DRAFT);
    var licenseeLicence = licence(1, LICENCE_TYPE, "P1");
    when(licenceResponsibleOrganisationService.getAllByResponsibleOrganisationIdIn(List.of(ORGANISATION_UNIT_ID)))
        .thenReturn(List.of(licensee(licenseeLicence)));

    var result = licenceAssignmentApplicationStartJourneyService.getSelectableLicences(List.of(1, 2), detail);

    assertThat(result).containsExactly(licenseeLicence);
  }

  @Test
  void getSelectableLicences_whenLicencesFound_thenReturnedInSubmittedOrder() {
    var detail = detail(ApplicationStatus.DRAFT);
    var firstLicence = licence(1, LICENCE_TYPE, "P1");
    var secondLicence = licence(2, LICENCE_TYPE, "P2");
    when(licenceResponsibleOrganisationService.getAllByResponsibleOrganisationIdIn(List.of(ORGANISATION_UNIT_ID)))
        .thenReturn(List.of(licensee(firstLicence), licensee(secondLicence)));

    var result = licenceAssignmentApplicationStartJourneyService.getSelectableLicences(List.of(2, 1), detail);

    assertThat(result).containsExactly(secondLicence, firstLicence);
  }

  @Test
  void verifyCanBeEditedOrThrow_whenDraft_thenLicenceTypeOfDetailIsChecked() {
    var detail = detail(ApplicationStatus.DRAFT);
    var user = ServiceUserDetailTestUtil.newBuilder().build();
    when(userDetailService.getUserDetail()).thenReturn(user);
    when(industryRoleService.getEditorOrSubmitterOrganisationUnitIds(user.wuaId()))
        .thenReturn(Set.of(ORGANISATION_UNIT_ID));

    licenceAssignmentApplicationStartJourneyService.verifyCanBeEditedOrThrow(detail);

    verify(selectApplicationTypeService).verifyApplicationTypeCanBeStarted(
        LICENCE_TYPE,
        ApplicationType.LICENCE_ASSIGNMENT_APPLICATION
    );
  }

  @ParameterizedTest
  @EnumSource(value = ApplicationStatus.class, mode = EnumSource.Mode.EXCLUDE, names = "DRAFT")
  void verifyCanBeEditedOrThrow_whenNotDraft_thenForbidden(ApplicationStatus status) {
    var detail = detail(status);

    assertThatThrownBy(() -> licenceAssignmentApplicationStartJourneyService.verifyCanBeEditedOrThrow(detail))
        .isInstanceOfSatisfying(
            ResponseStatusException.class,
            exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN)
        );
  }

  @Test
  void verifyCanBeEditedOrThrow_whenUserNotInResponsibleOrganisation_thenForbidden() {
    var detail = detail(ApplicationStatus.DRAFT);
    var user = ServiceUserDetailTestUtil.newBuilder().build();
    when(userDetailService.getUserDetail()).thenReturn(user);
    when(industryRoleService.getEditorOrSubmitterOrganisationUnitIds(user.wuaId())).thenReturn(Set.of(20));

    assertThatThrownBy(() -> licenceAssignmentApplicationStartJourneyService.verifyCanBeEditedOrThrow(detail))
        .isInstanceOfSatisfying(
            ResponseStatusException.class,
            exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN)
        );
  }

  @Test
  void userCanSubmit() {
    var detail = detail(ApplicationStatus.DRAFT);
    var user = ServiceUserDetailTestUtil.newBuilder().build();
    when(industryRoleService.userIsSubmitterForOrganisationUnit(ORGANISATION_UNIT_ID, user.wuaId())).thenReturn(true);

    var result = licenceAssignmentApplicationStartJourneyService.userCanSubmit(detail, user);

    assertThat(result).isTrue();
  }

  @Test
  void verifyCanBeSubmittedOrThrow_whenUserIsSubmitter_thenNoException() {
    var detail = detail(ApplicationStatus.DRAFT);
    var user = ServiceUserDetailTestUtil.newBuilder().build();
    when(industryRoleService.userIsSubmitterForOrganisationUnit(ORGANISATION_UNIT_ID, user.wuaId())).thenReturn(true);

    assertThatNoException().isThrownBy(
        () -> licenceAssignmentApplicationStartJourneyService.verifyCanBeSubmittedOrThrow(detail, user)
    );
  }

  @Test
  void verifyCanBeSubmittedOrThrow_whenUserIsNotSubmitter_thenForbidden() {
    var detail = detail(ApplicationStatus.DRAFT);
    var user = ServiceUserDetailTestUtil.newBuilder().build();
    when(industryRoleService.userIsSubmitterForOrganisationUnit(ORGANISATION_UNIT_ID, user.wuaId())).thenReturn(false);

    assertThatThrownBy(() -> licenceAssignmentApplicationStartJourneyService.verifyCanBeSubmittedOrThrow(detail, user))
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
    detail.setLicenceType(LICENCE_TYPE);
    detail.setStatus(status);
    detail.setResponsibleOrganisationUnitId(ORGANISATION_UNIT_ID);
    return detail;
  }

  private static Licence licence(int id, LicenceType licenceType, String licenceReference) {
    return LicenceTestUtil.builder()
        .withId(id)
        .withLicenceType(licenceType)
        .withLicenceReference(licenceReference)
        .build();
  }

  private static LicenceResponsibleOrganisation licensee(Licence licence) {
    var licensee = new LicenceResponsibleOrganisation();
    licensee.setLicence(licence);
    licensee.setResponsibleOrganisationId(ORGANISATION_UNIT_ID);
    return licensee;
  }

  private static LicenceAssignmentApplicationLicence applicationLicence(int licenceId) {
    var applicationLicence = new LicenceAssignmentApplicationLicence();
    applicationLicence.setLicence(LicenceTestUtil.builder().withId(licenceId).build());
    return applicationLicence;
  }
}
