package uk.co.nstauthority.licensingmanagementservice.licence.internalapi;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceReferenceComparator;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceService;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceStatusType;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.licenceresponsibleorganisation.LicenceResponsibleOrganisation;
import uk.co.nstauthority.licensingmanagementservice.licence.licenceresponsibleorganisation.LicenceResponsibleOrganisationService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.LicenceSchedule;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.LicenceScheduleStateService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduledetail.LicenceScheduleDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduledetail.LicenceScheduleDetailService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduledetail.LicenceScheduleDetailStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.status.LicenceStatusService;
import uk.co.nstauthority.licensingmanagementservice.teams.IndustryRoleService;

@Service
public class LicenceInternalApiService {

  private final LicenceResponsibleOrganisationService licenceResponsibleOrganisationService;
  private final LicenceScheduleDetailService licenceScheduleDetailService;
  private final IndustryRoleService industryRoleService;
  private final LicenceService licenceService;
  private final LicenceStatusService licenceStatusService;
  private final LicenceScheduleStateService licenceScheduleStateService;

  public LicenceInternalApiService(
      LicenceResponsibleOrganisationService licenceResponsibleOrganisationService,
      LicenceScheduleDetailService licenceScheduleDetailService,
      IndustryRoleService industryRoleService,
      LicenceService licenceService,
      LicenceStatusService licenceStatusService,
      LicenceScheduleStateService licenceScheduleStateService
  ) {
    this.licenceResponsibleOrganisationService = licenceResponsibleOrganisationService;
    this.licenceScheduleDetailService = licenceScheduleDetailService;
    this.industryRoleService = industryRoleService;
    this.licenceService = licenceService;
    this.licenceStatusService = licenceStatusService;
    this.licenceScheduleStateService = licenceScheduleStateService;
  }

  List<LicenceJson> searchLicencesByReferenceAndType(
      String searchTerm,
      List<LicenceType> types
  ) {
    return licenceService.searchLicencesByReferenceAndTypes(searchTerm, types)
        .stream()
        .map(this::toLicenceJson)
        .sorted(Comparator.comparing(LicenceJson::licenceReference, new LicenceReferenceComparator()))
        .toList();
  }

  List<LicenceJson> searchLicencesWithInProgressSchedulesByReferenceTypeAndStatus(
      String searchTerm,
      List<LicenceType> types,
      LicenceScheduleDetailStatus status,
      ServiceUserDetail serviceUserDetail
  ) {
    var licenceScheduleDetails = licenceScheduleDetailService.searchByLicenceReferenceLicenceTypeAndStatus(
        searchTerm,
        types,
        status
    );

    return getDetailsOfExtantLicencesForUser(licenceScheduleDetails, serviceUserDetail)
        .stream()
        .map(this::toLicenceJson)
        .toList();
  }

  List<LicenceJson> searchLicencesThatCanBeContinuedByReferenceAndType(
      String searchTerm,
      List<LicenceType> types,
      ServiceUserDetail serviceUserDetail
  ) {
    var licenceScheduleDetails = licenceScheduleDetailService.searchByLicenceReferenceLicenceTypeAndStatus(
        searchTerm,
        types,
        LicenceScheduleDetailStatus.ACTIVE
    );

    var detailsOfExtantLicencesForUser = getDetailsOfExtantLicencesForUser(licenceScheduleDetails, serviceUserDetail);

    return licenceScheduleStateService.getDetailsWithNextTermOrPhase(detailsOfExtantLicencesForUser)
        .stream()
        .map(this::toLicenceJson)
        .toList();
  }

  private List<LicenceScheduleDetail> getDetailsOfExtantLicencesForUser(
      List<LicenceScheduleDetail> licenceScheduleDetails,
      ServiceUserDetail serviceUserDetail
  ) {
    var usersOrganisationUnitIds = industryRoleService.getEditorOrSubmitterOrganisationUnitIds(serviceUserDetail.wuaId());

    var candidateLicences = licenceScheduleDetails.stream()
        .map(LicenceScheduleDetail::getLicenceSchedule)
        .map(LicenceSchedule::getLicence)
        .toList();

    var currentStatusesByLicenceId = licenceStatusService.getCurrentStatusesByLicenceId(candidateLicences);

    var licences = candidateLicences.stream()
        .filter(licence -> currentStatusesByLicenceId.get(licence.getId()) == LicenceStatusType.EXTANT)
        .toList();

    var organisationByLicence = licenceResponsibleOrganisationService.getAllByLicenceIn(licences).stream()
        .collect(Collectors.groupingBy(LicenceResponsibleOrganisation::getLicence));

    return licenceScheduleDetails.stream()
        .filter(detail -> currentStatusesByLicenceId.get(getLicence(detail).getId()) == LicenceStatusType.EXTANT)
        .filter(detail -> isUserInLicenseeOrganisation(getLicence(detail), organisationByLicence, usersOrganisationUnitIds))
        .sorted(Comparator.comparing(this::getLicencePrefix).thenComparing(this::getLicenceNumber))
        .toList();
  }

  private Licence getLicence(LicenceScheduleDetail licenceScheduleDetail) {
    return licenceScheduleDetail.getLicenceSchedule().getLicence();
  }

  private String getLicencePrefix(LicenceScheduleDetail licenceScheduleDetail) {
    return getLicence(licenceScheduleDetail).getPrefix();
  }

  private String getLicenceNumber(LicenceScheduleDetail licenceScheduleDetail) {
    return getLicence(licenceScheduleDetail).getLicenceNumber();
  }

  private boolean isUserInLicenseeOrganisation(
      Licence licence,
      Map<Licence, List<LicenceResponsibleOrganisation>> organisationByLicence,
      Set<Integer> usersOrganisationUnitIds
  ) {
    var organisations = organisationByLicence.getOrDefault(licence, Collections.emptyList());

    return organisations.stream()
        .anyMatch(org -> usersOrganisationUnitIds.contains(org.getResponsibleOrganisationId()));
  }

  private LicenceJson toLicenceJson(LicenceScheduleDetail licenceScheduleDetail) {
    return toLicenceJson(getLicence(licenceScheduleDetail));
  }

  private LicenceJson toLicenceJson(Licence licence) {
    return new LicenceJson(
        licence.getId(),
        licence.getLicenceReference()
    );
  }
}
