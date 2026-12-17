package uk.co.nstauthority.licensingmanagementservice.licence.application;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import uk.co.fivium.energyportal.serviceproviders.epmq.ScopeType;
import uk.co.nstauthority.licensingmanagementservice.licence.licenceresponsibleorganisation.LicenceResponsibleOrganisationService;
import uk.co.nstauthority.licensingmanagementservice.teams.Role;
import uk.co.nstauthority.licensingmanagementservice.teams.Team;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamQueryService;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamRole;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamType;

@Service
public class ApplicationAccessService {

  private final TeamQueryService teamQueryService;
  private final LicenceResponsibleOrganisationService licenceResponsibleOrganisationService;

  private static final Set<Role> ALLOWED_DRAFTER_ROLES = Set.of(
      Role.EXTERNAL_APPLICATION_EDITOR,
      Role.APPLICATION_EDITOR,
      Role.APPLICATION_SUBMITTER
  );

  private static final Set<Role> ALLOWED_VIEWER_ROLES = Set.of(
      Role.EXTERNAL_APPLICATION_VIEWER,
      Role.VIEW_ORGANISATION_LICENCES
  );

  private static final Set<Role> VIEW_ACCESS_ROLES = Stream
      .concat(ALLOWED_DRAFTER_ROLES.stream(), ALLOWED_VIEWER_ROLES.stream())
      .collect(Collectors.toUnmodifiableSet());

  public ApplicationAccessService(
      TeamQueryService teamQueryService,
      LicenceResponsibleOrganisationService licenceResponsibleOrganisationService
  ) {
    this.teamQueryService = teamQueryService;
    this.licenceResponsibleOrganisationService = licenceResponsibleOrganisationService;
  }

  public boolean userHasAccessToApplication(
      ApplicationDetail applicationDetail,
      Map<Integer, Integer> orgUnitIdToGroupId,
      Long wuaId
  ) {
    return hasAccess(applicationDetail, orgUnitIdToGroupId, wuaId, ALLOWED_DRAFTER_ROLES);
  }

  public boolean userHasViewAccessToApplication(
      ApplicationDetail applicationDetail,
      Map<Integer, Integer> orgUnitIdToGroupId,
      Long wuaId
  ) {
    return hasAccess(applicationDetail, orgUnitIdToGroupId, wuaId, VIEW_ACCESS_ROLES);
  }

  private boolean hasAccess(
      ApplicationDetail applicationDetail,
      Map<Integer, Integer> orgUnitIdToGroupId,
      Long wuaId,
      Set<Role> industryRoles
  ) {
    var teamRoles = teamQueryService.getTeamRolesForUser(wuaId);

    var isRegulator = teamRoles.stream()
        .anyMatch(teamRole -> teamRole.getTeam().getTeamType().isRegulator());

    if (isRegulator && applicationDetail.hasBeenSubmitted()) {
      return true;
    }

    return hasIndustryAccess(applicationDetail, orgUnitIdToGroupId, teamRoles, industryRoles);
  }

  public boolean userHasIndustryEditAccessToApplication(ApplicationDetail applicationDetail, Long wuaId) {
    return userHasIndustryEditAccessToApplication(
        applicationDetail,
        licenceResponsibleOrganisationService.getOrgUnitToGroupIdMap(applicationDetail.getLicence()),
        teamQueryService.getTeamRolesForUser(wuaId)
    );
  }

  public boolean userHasIndustryEditAccessToApplication(
      ApplicationDetail applicationDetail,
      Map<Integer, Integer> orgUnitIdToGroupId,
      Set<TeamRole> teamRoles
  ) {
    return hasIndustryAccess(applicationDetail, orgUnitIdToGroupId, teamRoles, ALLOWED_DRAFTER_ROLES);
  }

  public boolean userHasIndustryViewAccessToApplication(
      ApplicationDetail applicationDetail,
      Map<Integer, Integer> orgUnitIdToGroupId,
      Set<TeamRole> teamRoles
  ) {
    return hasIndustryAccess(applicationDetail, orgUnitIdToGroupId, teamRoles, VIEW_ACCESS_ROLES);
  }

  private boolean hasIndustryAccess(
      ApplicationDetail applicationDetail,
      Map<Integer, Integer> orgUnitIdToGroupId,
      Set<TeamRole> teamRoles,
      Set<Role> allowedRoles
  ) {
    var application = applicationDetail.getApplication();
    var licenseeGroupIds = getApplicationLicenseeGroupIds(applicationDetail, orgUnitIdToGroupId);

    return teamRoles.stream()
        .filter(teamRole -> allowedRoles.contains(teamRole.getRole()))
        .map(TeamRole::getTeam)
        .anyMatch(team ->
            isExternalContributor(team, application)
            || isLicenseeOrgGroupMember(team, licenseeGroupIds)
        );
  }

  private Set<String> getApplicationLicenseeGroupIds(
      ApplicationDetail applicationDetail,
      Map<Integer, Integer> orgUnitIdToGroupId
  ) {
    if (applicationDetail.hasBeenSubmitted()) {
      return orgUnitIdToGroupId.values().stream()
          .map(String::valueOf)
          .collect(Collectors.toSet());
    }

    return Optional.ofNullable(applicationDetail.getResponsibleOrganisationUnitId())
        .map(orgUnitIdToGroupId::get)
        .map(groupId -> Set.of(String.valueOf(groupId)))
        .orElse(Set.of());
  }

  private boolean isLicenseeOrgGroupMember(Team team, Set<String> organisationGroupIds) {
    return team.getTeamType() == TeamType.ORGANISATION
        && ScopeType.ORGANISATION_GROUP.name().equals(team.getScopeType())
        && organisationGroupIds.contains(team.getScopeId());
  }

  private boolean isExternalContributor(Team team, Application application) {
    return team.getTeamType() == TeamType.EXTERNAL_CONTRIBUTORS
        && application.getId().toString().equals(team.getScopeId())
        && team.getScopeType().equals(application.getApplicationType().name());
  }

}