package uk.co.nstauthority.licensingmanagementservice.licence.licenceresponsibleorganisation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.fivium.energyportal.serviceproviders.epmq.ScopeType;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisationgroup.OrganisationGroupQueryService;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationUnitJson;
import uk.co.nstauthority.licensingmanagementservice.teams.Role;
import uk.co.nstauthority.licensingmanagementservice.teams.Team;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamQueryService;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamRole;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamRoleTestUtil;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamTestUtil;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamType;

@ExtendWith(MockitoExtension.class)
class LicenceOrganisationServiceTest {

  @Mock
  private TeamQueryService teamQueryService;

  @Mock
  private OrganisationGroupQueryService organisationGroupQueryService;

  @InjectMocks
  private LicenceOrganisationService licenceOrganisationService;

  @Mock
  private ServiceUserDetail serviceUserDetail;

  @Test
  void getUsersOrgUnits_WhenNoOrganisationGroupIds_returnsEmptyList() {
    when(serviceUserDetail.wuaId()).thenReturn(1L);
    when(teamQueryService.getTeamRolesForUser(1L)).thenReturn(Set.of());

    var result = licenceOrganisationService.getUsersOrgUnits(serviceUserDetail);

    assertThat(result).isEmpty();
  }

  @Test
  void getUsersOrgUnits_returnsOrganisationUnitsForOrganisationTeams() {
    when(serviceUserDetail.wuaId()).thenReturn(1L);

    Team team = mock(Team.class);
    TeamRole teamRole = mock(TeamRole.class);
    when(teamRole.getTeam()).thenReturn(team);
    when(team.getTeamType()).thenReturn(TeamType.ORGANISATION);
    when(team.getScopeType()).thenReturn(ScopeType.ORGANISATION_GROUP.name());
    when(team.getScopeId()).thenReturn("2");

    when(teamQueryService.getTeamRolesForUser(1L)).thenReturn(Set.of(teamRole));

    OrganisationUnitJson ou = new OrganisationUnitJson(2, "Org Two");
    when(organisationGroupQueryService.getOrganisationUnitsByOrganisationGroupIds(List.of(2))).thenReturn(List.of(ou));

    var result = licenceOrganisationService.getUsersOrgUnits(serviceUserDetail);

    assertThat(result).hasSize(1).contains(ou);
  }

  @Test
  void getUsersOrgUnitIds_whenUserHasAnyRoleInOrganisationGroups_returnsUnitIdsForAllGroups() {
    when(serviceUserDetail.wuaId()).thenReturn(1L);
    var viewerRole = TeamRoleTestUtil.newBuilder()
        .withRole(Role.VIEW_ORGANISATION_LICENCES)
        .withTeam(organisationGroupTeam("10"))
        .build();
    var submitterRole = TeamRoleTestUtil.newBuilder()
        .withRole(Role.APPLICATION_SUBMITTER)
        .withTeam(organisationGroupTeam("20"))
        .build();
    when(teamQueryService.getTeamRolesForUser(1L)).thenReturn(Set.of(viewerRole, submitterRole));
    when(organisationGroupQueryService.getOrganisationUnitsByOrganisationGroupIds(argThat(
        groupIds -> Set.copyOf(groupIds).equals(Set.of(10, 20))
    ))).thenReturn(List.of(new OrganisationUnitJson(5001, "Unit 1"), new OrganisationUnitJson(5002, "Unit 2")));

    var result = licenceOrganisationService.getUsersOrgUnitIds(serviceUserDetail);

    assertThat(result).containsExactly(5001, 5002);
  }

  @Test
  void getUsersOrgUnitIds_whenTeamsAreNotOrganisationGroupTeams_returnsEmptyList() {
    when(serviceUserDetail.wuaId()).thenReturn(1L);
    var regulatorTeam = TeamTestUtil.newBuilder()
        .withTeamType(TeamType.LICENCE_MANAGEMENT)
        .withScopeType(ScopeType.ORGANISATION_GROUP.name())
        .withScopeId("30")
        .build();
    var unitScopedTeam = TeamTestUtil.newBuilder()
        .withTeamType(TeamType.ORGANISATION)
        .withScopeType(ScopeType.ORGANISATION_UNIT.name())
        .withScopeId("40")
        .build();
    var regulatorRole = TeamRoleTestUtil.newBuilder().withTeam(regulatorTeam).build();
    var unitScopedRole = TeamRoleTestUtil.newBuilder().withTeam(unitScopedTeam).build();
    when(teamQueryService.getTeamRolesForUser(1L)).thenReturn(Set.of(regulatorRole, unitScopedRole));

    var result = licenceOrganisationService.getUsersOrgUnitIds(serviceUserDetail);

    assertThat(result).isEmpty();
  }

  @Test
  void getScopedOrgUnitNameOrThrow_whenUserManagesOrgUnit_returnsName() {
    when(serviceUserDetail.wuaId()).thenReturn(1L);

    Team team = mock(Team.class);
    TeamRole teamRole = mock(TeamRole.class);
    when(teamRole.getTeam()).thenReturn(team);
    when(team.getTeamType()).thenReturn(TeamType.ORGANISATION);
    when(team.getScopeType()).thenReturn(ScopeType.ORGANISATION_GROUP.name());
    when(team.getScopeId()).thenReturn("2");
    when(teamQueryService.getTeamRolesForUser(1L)).thenReturn(Set.of(teamRole));
    when(organisationGroupQueryService.getOrganisationUnitsByOrganisationGroupIds(List.of(2)))
        .thenReturn(List.of(new OrganisationUnitJson(20, "Org Twenty")));

    var name = licenceOrganisationService.getScopedOrgUnitNameOrThrow(serviceUserDetail, 20);

    assertThat(name).isEqualTo("Org Twenty");
  }

  private static Team organisationGroupTeam(String groupId) {
    return TeamTestUtil.newBuilder()
        .withTeamType(TeamType.ORGANISATION)
        .withScopeType(ScopeType.ORGANISATION_GROUP.name())
        .withScopeId(groupId)
        .build();
  }
}
