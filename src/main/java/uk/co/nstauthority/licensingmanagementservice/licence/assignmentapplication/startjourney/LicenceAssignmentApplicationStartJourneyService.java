package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.UserDetailService;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationUnitQueryService;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceReferenceComparator;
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
import uk.co.nstauthority.licensingmanagementservice.util.StreamUtil;

@Service
public class LicenceAssignmentApplicationStartJourneyService {

  private final IndustryRoleService industryRoleService;
  private final OrganisationUnitQueryService organisationUnitQueryService;
  private final SelectApplicationTypeService selectApplicationTypeService;
  private final LicenceAssignmentApplicationService licenceAssignmentApplicationService;
  private final UserDetailService userDetailService;
  private final LicenceResponsibleOrganisationService licenceResponsibleOrganisationService;

  LicenceAssignmentApplicationStartJourneyService(
      IndustryRoleService industryRoleService,
      OrganisationUnitQueryService organisationUnitQueryService,
      SelectApplicationTypeService selectApplicationTypeService,
      LicenceAssignmentApplicationService licenceAssignmentApplicationService,
      UserDetailService userDetailService,
      LicenceResponsibleOrganisationService licenceResponsibleOrganisationService
  ) {
    this.industryRoleService = industryRoleService;
    this.organisationUnitQueryService = organisationUnitQueryService;
    this.selectApplicationTypeService = selectApplicationTypeService;
    this.licenceAssignmentApplicationService = licenceAssignmentApplicationService;
    this.userDetailService = userDetailService;
    this.licenceResponsibleOrganisationService = licenceResponsibleOrganisationService;
  }

  Map<String, String> getOrganisationOptions(ServiceUserDetail user) {
    var organisationUnitIds = industryRoleService.getEditorOrSubmitterOrganisationUnitIds(user.wuaId())
        .stream()
        .toList();

    return organisationUnitQueryService.getOrganisationUnitNamesByIds(organisationUnitIds).entrySet().stream()
        .sorted(Map.Entry.comparingByValue(String.CASE_INSENSITIVE_ORDER))
        .collect(StreamUtil.toLinkedHashMap(entry -> String.valueOf(entry.getKey()), Map.Entry::getValue));
  }

  List<LicenceJson> searchLicences(LicenceAssignmentApplicationDetail detail, String term) {
    var lowerCaseTerm = term.toLowerCase();
    return getLicenseeLicences(detail).stream()
        .filter(licence -> licence.getLicenceReference().toLowerCase().contains(lowerCaseTerm))
        .map(licence -> new LicenceJson(licence.getId(), licence.getLicenceReference()))
        .sorted(Comparator.comparing(LicenceJson::licenceReference, new LicenceReferenceComparator()))
        .toList();
  }

  List<Licence> getSelectableLicences(List<Integer> licenceIds, LicenceAssignmentApplicationDetail detail) {
    Map<Integer, Licence> licencesById = getLicenseeLicences(detail).stream()
        .collect(Collectors.toMap(Licence::getId, Function.identity()));

    return licenceIds.stream()
        .map(licencesById::get)
        .filter(Objects::nonNull)
        .toList();
  }

  public void verifyCanBeEditedOrThrow(
      LicenceAssignmentApplicationDetail licenceAssignmentApplicationDetail
  ) {
    selectApplicationTypeService.verifyApplicationTypeCanBeStarted(
        licenceAssignmentApplicationDetail.getLicenceType(),
        ApplicationType.LICENCE_ASSIGNMENT_APPLICATION
    );
    if (licenceAssignmentApplicationDetail.getStatus() != ApplicationStatus.DRAFT) {
      throw new ResponseStatusException(
          HttpStatus.FORBIDDEN,
          "Licence assignment application detail %s is not a draft".formatted(licenceAssignmentApplicationDetail.getId())
      );
    }
    var wuaId = userDetailService.getUserDetail().wuaId();
    if (!industryRoleService.getEditorOrSubmitterOrganisationUnitIds(wuaId)
        .contains(licenceAssignmentApplicationDetail.getResponsibleOrganisationUnitId())) {
      throw new ResponseStatusException(
          HttpStatus.FORBIDDEN,
          "wuaId %s cannot edit licence assignment application detail %s".formatted(
              wuaId,
              licenceAssignmentApplicationDetail.getId()
          )
      );
    }
  }

  boolean userCanSubmit(LicenceAssignmentApplicationDetail detail, ServiceUserDetail user) {
    return industryRoleService.userIsSubmitterForOrganisationUnit(
        detail.getResponsibleOrganisationUnitId(),
        user.wuaId()
    );
  }

  void verifyCanBeSubmittedOrThrow(LicenceAssignmentApplicationDetail detail, ServiceUserDetail user) {
    if (!userCanSubmit(detail, user)) {
      throw new ResponseStatusException(
          HttpStatus.FORBIDDEN,
          "wuaId %s cannot submit licence assignment application detail %s".formatted(user.wuaId(), detail.getId())
      );
    }
  }

  LicenceAssignmentApplicationLicence getApplicationLicence(
      LicenceAssignmentApplicationDetail detail,
      Licence licence
  ) {
    return licenceAssignmentApplicationService.getLicences(detail).stream()
        .filter(applicationLicence -> applicationLicence.getLicence().getId().equals(licence.getId()))
        .findFirst()
        .orElseThrow(() -> new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Licence %d is not on licence assignment application detail %s".formatted(licence.getId(), detail.getId())
        ));
  }

  private List<Licence> getLicenseeLicences(LicenceAssignmentApplicationDetail detail) {
    return licenceResponsibleOrganisationService
        .getAllByResponsibleOrganisationIdIn(List.of(detail.getResponsibleOrganisationUnitId()))
        .stream()
        .map(LicenceResponsibleOrganisation::getLicence)
        .filter(licence -> licence.getType() == detail.getLicenceType())
        .toList();
  }
}
