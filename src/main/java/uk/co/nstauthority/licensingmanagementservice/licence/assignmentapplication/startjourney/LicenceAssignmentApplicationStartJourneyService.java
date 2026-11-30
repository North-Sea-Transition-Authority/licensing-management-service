package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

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
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceService;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.SelectApplicationTypeService;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationLicence;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationService;
import uk.co.nstauthority.licensingmanagementservice.teams.IndustryRoleService;
import uk.co.nstauthority.licensingmanagementservice.util.StreamUtil;

@Service
class LicenceAssignmentApplicationStartJourneyService {

  private final IndustryRoleService industryRoleService;
  private final OrganisationUnitQueryService organisationUnitQueryService;
  private final LicenceService licenceService;
  private final SelectApplicationTypeService selectApplicationTypeService;
  private final LicenceAssignmentApplicationService licenceAssignmentApplicationService;
  private final UserDetailService userDetailService;

  LicenceAssignmentApplicationStartJourneyService(
      IndustryRoleService industryRoleService,
      OrganisationUnitQueryService organisationUnitQueryService,
      LicenceService licenceService,
      SelectApplicationTypeService selectApplicationTypeService,
      LicenceAssignmentApplicationService licenceAssignmentApplicationService,
      UserDetailService userDetailService
  ) {
    this.industryRoleService = industryRoleService;
    this.organisationUnitQueryService = organisationUnitQueryService;
    this.licenceService = licenceService;
    this.selectApplicationTypeService = selectApplicationTypeService;
    this.licenceAssignmentApplicationService = licenceAssignmentApplicationService;
    this.userDetailService = userDetailService;
  }

  Map<String, String> getOrganisationOptions(ServiceUserDetail user) {
    var organisationUnitIds = industryRoleService.getEditorOrSubmitterOrganisationUnitIds(user.wuaId())
        .stream()
        .toList();

    return organisationUnitQueryService.getOrganisationUnitNamesByIds(organisationUnitIds).entrySet().stream()
        .sorted(Map.Entry.comparingByValue(String.CASE_INSENSITIVE_ORDER))
        .collect(StreamUtil.toLinkedHashMap(entry -> String.valueOf(entry.getKey()), Map.Entry::getValue));
  }

  List<Licence> getLicencesOfType(List<Integer> licenceIds, LicenceType licenceType) {
    Map<Integer, Licence> licencesById = licenceService.getLicencesByIds(licenceIds).stream()
        .filter(licence -> licence.getType() == licenceType)
        .collect(Collectors.toMap(Licence::getId, Function.identity()));

    return licenceIds.stream()
        .map(licencesById::get)
        .filter(Objects::nonNull)
        .toList();
  }

  void verifyDraftCanBeEditedOrThrow(LicenceAssignmentApplicationDetail detail) {
    selectApplicationTypeService.verifyApplicationTypeCanBeStarted(
        detail.getLicenceType(),
        ApplicationType.LICENCE_ASSIGNMENT_APPLICATION
    );
    if (detail.getStatus() != ApplicationStatus.DRAFT) {
      throw new ResponseStatusException(
          HttpStatus.FORBIDDEN,
          "Licence assignment application detail %s is not a draft".formatted(detail.getId())
      );
    }
    var wuaId = userDetailService.getUserDetail().wuaId();
    if (!industryRoleService.getEditorOrSubmitterOrganisationUnitIds(wuaId)
        .contains(detail.getResponsibleOrganisationUnitId())) {
      throw new ResponseStatusException(
          HttpStatus.FORBIDDEN,
          "wuaId %s cannot edit licence assignment application detail %s".formatted(wuaId, detail.getId())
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
}
