package uk.co.nstauthority.licensingmanagementservice.licence.internalapi;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceService;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceStatusType;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.licenceresponsibleorganisation.LicenceResponsibleOrganisation;
import uk.co.nstauthority.licensingmanagementservice.licence.licenceresponsibleorganisation.LicenceResponsibleOrganisationService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.LicenceScheduleStateService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.LicenceScheduleTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduledetail.LicenceScheduleDetailService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduledetail.LicenceScheduleDetailStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.status.LicenceStatusService;
import uk.co.nstauthority.licensingmanagementservice.teams.IndustryRoleService;

@ExtendWith(MockitoExtension.class)
class LicenceInternalApiServiceTest {

  @Mock
  private LicenceScheduleDetailService licenceScheduleDetailService;

  @Mock
  private IndustryRoleService industryRoleService;

  @Mock
  private LicenceResponsibleOrganisationService licenceResponsibleOrganisationService;

  @Mock
  private LicenceService licenceService;

  @Mock
  private LicenceStatusService licenceStatusService;

  @Mock
  private LicenceScheduleStateService licenceScheduleStateService;

  @InjectMocks
  private LicenceInternalApiService licenceInternalApiService;

  private ServiceUserDetail serviceUserDetail;

  @Test
  void searchLicencesByReferenceAndType() {
    var searchTerm = "term";
    var licenceType = LicenceType.SEAWARD_PRODUCTION;
    var licence = LicenceTestUtil.builder()
        .withId(1)
        .withLicenceReference("P001")
        .build();

    when(licenceService.searchLicencesByReferenceAndTypes(searchTerm, List.of(licenceType))).thenReturn(List.of(licence));

    var licenceJson = new LicenceJson(licence.getId(), licence.getLicenceReference());

    assertThat(licenceInternalApiService.searchLicencesByReferenceAndType(searchTerm, List.of(licenceType)))
        .isEqualTo(List.of(licenceJson));
  }

  @Test
  void searchLicencesWithInProgressSchedulesByReferenceTypeAndStatus() {
    serviceUserDetail = ServiceUserDetailTestUtil.newBuilder().withWuaId(1L).build();
    int authorizedUnitId = 99;
    when(industryRoleService.getEditorOrSubmitterOrganisationUnitIds(serviceUserDetail.wuaId())).thenReturn(Set.of(authorizedUnitId));

    var searchTerm = "term";
    var licenceType = LicenceType.CARBON_STORAGE;

    var licenceReference = "CS001";
    int id = 3;
    var licence = LicenceTestUtil.builder()
        .withId(id)
        .withLicenceReference(licenceReference)
        .withLicenceType(licenceType)
        .build();

    var licenceResponsibleOrganisation = new LicenceResponsibleOrganisation();
    licenceResponsibleOrganisation.setResponsibleOrganisationId(authorizedUnitId);
    licenceResponsibleOrganisation.setLicence(licence);
    when(licenceResponsibleOrganisationService.getAllByLicenceIn(List.of(licence))).thenReturn(List.of(licenceResponsibleOrganisation));

    var licenceSchedule = LicenceScheduleTestUtil.createLicenceSchedule(licence);
    var licenceScheduleDetail = LicenceScheduleTestUtil.createLicenceScheduleDetail(licenceSchedule);

    when(licenceScheduleDetailService.searchByLicenceReferenceLicenceTypeAndStatus(
        searchTerm,
        List.of(licenceType),
        LicenceScheduleDetailStatus.ACTIVE)
    ).thenReturn(List.of(licenceScheduleDetail));

    when(licenceStatusService.getCurrentStatusesByLicenceId(List.of(licence)))
        .thenReturn(Map.of(id, LicenceStatusType.EXTANT));

    var licenceJson = new LicenceJson(id, licenceReference);

    assertThat(licenceInternalApiService.searchLicencesWithInProgressSchedulesByReferenceTypeAndStatus(
        searchTerm,
        List.of(licenceType),
        LicenceScheduleDetailStatus.ACTIVE,
        serviceUserDetail
    ))
        .usingRecursiveComparison()
        .isEqualTo(List.of(licenceJson));
  }

  @Test
  void searchLicencesWithInProgressSchedulesByReferenceTypeAndStatus_whenLicenceNotExtant_thenNotReturned() {
    serviceUserDetail = ServiceUserDetailTestUtil.newBuilder().withWuaId(1L).build();
    int authorizedUnitId = 99;
    when(industryRoleService.getEditorOrSubmitterOrganisationUnitIds(serviceUserDetail.wuaId())).thenReturn(Set.of(authorizedUnitId));

    var searchTerm = "term";
    var licenceType = LicenceType.CARBON_STORAGE;

    var extantLicenceReference = "CS001";
    int extantLicenceId = 3;
    var extantLicence = LicenceTestUtil.builder()
        .withId(extantLicenceId)
        .withLicenceReference(extantLicenceReference)
        .withLicenceType(licenceType)
        .build();

    var revokedLicence = LicenceTestUtil.builder()
        .withId(4)
        .withLicenceReference("CS002")
        .withLicenceType(licenceType)
        .build();

    var extantLicenceResponsibleOrganisation = new LicenceResponsibleOrganisation();
    extantLicenceResponsibleOrganisation.setResponsibleOrganisationId(authorizedUnitId);
    extantLicenceResponsibleOrganisation.setLicence(extantLicence);
    when(licenceResponsibleOrganisationService.getAllByLicenceIn(List.of(extantLicence)))
        .thenReturn(List.of(extantLicenceResponsibleOrganisation));

    var extantLicenceSchedule = LicenceScheduleTestUtil.createLicenceSchedule(extantLicence);
    var extantLicenceScheduleDetail = LicenceScheduleTestUtil.createLicenceScheduleDetail(extantLicenceSchedule);

    var revokedLicenceSchedule = LicenceScheduleTestUtil.createLicenceSchedule(revokedLicence);
    var revokedLicenceScheduleDetail = LicenceScheduleTestUtil.createLicenceScheduleDetail(revokedLicenceSchedule);

    when(licenceScheduleDetailService.searchByLicenceReferenceLicenceTypeAndStatus(
        searchTerm,
        List.of(licenceType),
        LicenceScheduleDetailStatus.ACTIVE)
    ).thenReturn(List.of(extantLicenceScheduleDetail, revokedLicenceScheduleDetail));

    when(licenceStatusService.getCurrentStatusesByLicenceId(List.of(extantLicence, revokedLicence)))
        .thenReturn(Map.of(
            extantLicenceId, LicenceStatusType.EXTANT,
            4, LicenceStatusType.REVOKED
        ));

    var licenceJson = new LicenceJson(extantLicenceId, extantLicenceReference);

    assertThat(licenceInternalApiService.searchLicencesWithInProgressSchedulesByReferenceTypeAndStatus(
        searchTerm,
        List.of(licenceType),
        LicenceScheduleDetailStatus.ACTIVE,
        serviceUserDetail
    ))
        .usingRecursiveComparison()
        .isEqualTo(List.of(licenceJson));
  }

  @Test
  void searchLicencesThatCanBeContinuedByReferenceAndType() {
    serviceUserDetail = ServiceUserDetailTestUtil.newBuilder().withWuaId(1L).build();
    int authorizedUnitId = 99;
    when(industryRoleService.getEditorOrSubmitterOrganisationUnitIds(serviceUserDetail.wuaId())).thenReturn(Set.of(authorizedUnitId));

    var searchTerm = "term";
    var licenceType = LicenceType.SEAWARD_PRODUCTION;

    var continuableLicence = LicenceTestUtil.builder()
        .withId(3)
        .withLicenceReference("P001")
        .withLicencePrefix("P")
        .withLicenceNumber("1")
        .withLicenceType(licenceType)
        .build();

    var lastTermLicence = LicenceTestUtil.builder()
        .withId(4)
        .withLicenceReference("P002")
        .withLicencePrefix("P")
        .withLicenceNumber("2")
        .withLicenceType(licenceType)
        .build();

    var continuableLicenceOrganisation = new LicenceResponsibleOrganisation();
    continuableLicenceOrganisation.setResponsibleOrganisationId(authorizedUnitId);
    continuableLicenceOrganisation.setLicence(continuableLicence);

    var lastTermLicenceOrganisation = new LicenceResponsibleOrganisation();
    lastTermLicenceOrganisation.setResponsibleOrganisationId(authorizedUnitId);
    lastTermLicenceOrganisation.setLicence(lastTermLicence);

    when(licenceResponsibleOrganisationService.getAllByLicenceIn(List.of(continuableLicence, lastTermLicence)))
        .thenReturn(List.of(continuableLicenceOrganisation, lastTermLicenceOrganisation));

    var continuableScheduleDetail = LicenceScheduleTestUtil.createLicenceScheduleDetail(
        LicenceScheduleTestUtil.createLicenceSchedule(continuableLicence));
    var lastTermScheduleDetail = LicenceScheduleTestUtil.createLicenceScheduleDetail(
        LicenceScheduleTestUtil.createLicenceSchedule(lastTermLicence));

    when(licenceScheduleDetailService.searchByLicenceReferenceLicenceTypeAndStatus(
        searchTerm,
        List.of(licenceType),
        LicenceScheduleDetailStatus.ACTIVE)
    ).thenReturn(List.of(continuableScheduleDetail, lastTermScheduleDetail));

    when(licenceStatusService.getCurrentStatusesByLicenceId(List.of(continuableLicence, lastTermLicence)))
        .thenReturn(Map.of(3, LicenceStatusType.EXTANT, 4, LicenceStatusType.EXTANT));

    when(licenceScheduleStateService.getDetailsWithNextTermOrPhase(List.of(continuableScheduleDetail, lastTermScheduleDetail)))
        .thenReturn(List.of(continuableScheduleDetail));

    var result = licenceInternalApiService.searchLicencesThatCanBeContinuedByReferenceAndType(
        searchTerm,
        List.of(licenceType),
        serviceUserDetail
    );

    assertThat(result)
        .usingRecursiveComparison()
        .isEqualTo(List.of(new LicenceJson(3, "P001")));
  }
}
