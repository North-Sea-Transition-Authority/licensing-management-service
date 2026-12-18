package uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.action;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventService;
import uk.co.nstauthority.licensingmanagementservice.caseevent.DecisionHistory;
import uk.co.nstauthority.licensingmanagementservice.components.actions.ActionItemView;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.Application;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation.FurtherInformationRequestService;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailRepository;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.teams.Role;
import uk.co.nstauthority.licensingmanagementservice.teams.Team;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamQueryService;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamRole;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamRoleTestUtil;

@ExtendWith(MockitoExtension.class)
class ScheduleWorkProgrammeApplicationActionServiceTest {

  private static final Long USER_WUA_ID = 2L;

  @Mock
  private TeamQueryService teamQueryService;

  @Mock
  private ScheduleWorkProgrammeApplicationDetailRepository detailRepository;

  @Mock
  private FurtherInformationRequestService furtherInformationRequestService;

  @Mock
  private CaseEventService caseEventService;

  @InjectMocks
  private ScheduleWorkProgrammeApplicationActionService scheduleWorkProgrammeApplicationActionService;

  private ServiceUserDetail serviceUserDetail;

  @BeforeEach
  void setUp() {
    serviceUserDetail = ServiceUserDetailTestUtil
        .newBuilder()
        .withWuaId(USER_WUA_ID)
        .build();
    lenient().when(caseEventService.getDecisionHistory(any(Application.class)))
        .thenReturn(new DecisionHistory(false, false));
  }

  @Test
  void getAvailableUserActionItems_allocateSteward_availableWhenSubmittedAndRoleAllowed() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();

    TeamRole teamRole = TeamRoleTestUtil.newBuilder()
        .withRole(Role.STEWARD_OFFSHORE)
        .withTeam(new Team())
        .withWuaId(USER_WUA_ID)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(teamRole));

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .contains(ScheduleWorkProgrammeApplicationActionItem.ALLOCATE_STEWARD.toActionItemView(applicationDetail));
  }

  @Test
  void getAvailableUserActionItems_allocateSteward_notAvailableWhenWrongStatus() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.DRAFT)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();

    TeamRole teamRole = TeamRoleTestUtil.newBuilder()
        .withRole(Role.STEWARD_OFFSHORE)
        .withTeam(new Team())
        .withWuaId(USER_WUA_ID)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(teamRole));

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .doesNotContain(ScheduleWorkProgrammeApplicationActionItem.ALLOCATE_STEWARD.toActionItemView(applicationDetail));
  }

  @Test
  void getAvailableUserActionItems_allocateSteward_notAvailableWhenRoleNotAllowed() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();

    TeamRole teamRole = TeamRoleTestUtil.newBuilder()
        .withRole(Role.SCHEDULE_ADMINISTRATOR)
        .withTeam(new Team())
        .withWuaId(USER_WUA_ID)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(teamRole));

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .doesNotContain(ScheduleWorkProgrammeApplicationActionItem.ALLOCATE_STEWARD.toActionItemView(applicationDetail));
  }

  @Test
  void getAvailableUserActionItems_allocateSteward_notAvailableWhenRoleIsForDifferentLicenceType() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();

    TeamRole teamRole = TeamRoleTestUtil.newBuilder()
        .withRole(Role.STEWARD_CARBON_STORAGE)
        .withTeam(new Team())
        .withWuaId(USER_WUA_ID)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(teamRole));

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .doesNotContain(ScheduleWorkProgrammeApplicationActionItem.ALLOCATE_STEWARD.toActionItemView(applicationDetail));
  }

  @Test
  void getAvailableUserActionItems_uploadDsp_availableWhenCaseManagerAndSubmitted() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .withLicenceType(LicenceType.CARBON_STORAGE)
        .build();

    var teamRole = TeamRoleTestUtil.newBuilder()
        .withRole(Role.CASE_MANAGER_CARBON_STORAGE)
        .withTeam(new Team())
        .withWuaId(USER_WUA_ID)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(teamRole));

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .contains(ScheduleWorkProgrammeApplicationActionItem.UPLOAD_DSP.toActionItemView(applicationDetail, false));
  }

  @Test
  void getAvailableUserActionItems_uploadDsp_availableWhenUserIsAllocatedStewardAndSubmitted() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();
    applicationDetail.getScheduleWorkProgrammeApplication().setStewardWuaId(USER_WUA_ID);

    var teamRole = TeamRoleTestUtil.newBuilder()
        .withRole(Role.STEWARD_OFFSHORE)
        .withTeam(new Team())
        .withWuaId(USER_WUA_ID)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(teamRole));

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .contains(ScheduleWorkProgrammeApplicationActionItem.UPLOAD_DSP.toActionItemView(applicationDetail, true));
  }

  @Test
  void getAvailableUserActionItems_uploadDsp_availableAsSecondaryWhenCaseManagerAndDspUploaded() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.DSP_UPLOADED)
        .withLicenceType(LicenceType.CARBON_STORAGE)
        .build();

    var teamRole = TeamRoleTestUtil.newBuilder()
        .withRole(Role.CASE_MANAGER_CARBON_STORAGE)
        .withTeam(new Team())
        .withWuaId(USER_WUA_ID)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(teamRole));

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .contains(ScheduleWorkProgrammeApplicationActionItem.UPLOAD_DSP.toActionItemView(applicationDetail, false));
  }

  @Test
  void getAvailableUserActionItems_uploadDsp_notPrimaryForAllocatedStewardWhenDspUploaded() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.DSP_UPLOADED)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();
    applicationDetail.getScheduleWorkProgrammeApplication().setStewardWuaId(USER_WUA_ID);

    var teamRole = TeamRoleTestUtil.newBuilder()
        .withRole(Role.STEWARD_OFFSHORE)
        .withTeam(new Team())
        .withWuaId(USER_WUA_ID)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(teamRole));

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .contains(ScheduleWorkProgrammeApplicationActionItem.UPLOAD_DSP.toActionItemView(applicationDetail, false));
  }

  @Test
  void getAvailableUserActionItems_uploadDsp_notAvailableWhenNotCaseManagerAndNotAllocatedSteward() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();

    var teamRole = TeamRoleTestUtil.newBuilder()
        .withRole(Role.STEWARD_OFFSHORE)
        .withTeam(new Team())
        .withWuaId(USER_WUA_ID)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(teamRole));

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .doesNotContain(ScheduleWorkProgrammeApplicationActionItem.UPLOAD_DSP.toActionItemView(applicationDetail));
  }

  @Test
  void getAvailableUserActionItems_uploadDsp_notAvailableWhenWrongStatus() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.DRAFT)
        .withLicenceType(LicenceType.CARBON_STORAGE)
        .build();

    var teamRole = TeamRoleTestUtil.newBuilder()
        .withRole(Role.CASE_MANAGER_CARBON_STORAGE)
        .withTeam(new Team())
        .withWuaId(USER_WUA_ID)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(teamRole));

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .doesNotContain(ScheduleWorkProgrammeApplicationActionItem.UPLOAD_DSP.toActionItemView(applicationDetail));
  }

  @Test
  void getAvailableUserActionItems_uploadDsp_notAvailableWhenCaseManagerRoleIsForDifferentLicenceType() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();

    var teamRole = TeamRoleTestUtil.newBuilder()
        .withRole(Role.CASE_MANAGER_CARBON_STORAGE)
        .withTeam(new Team())
        .withWuaId(USER_WUA_ID)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(teamRole));

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .doesNotContain(ScheduleWorkProgrammeApplicationActionItem.UPLOAD_DSP.toActionItemView(applicationDetail));
  }

  @Test
  void getAvailableUserActionItems_recordDecision_availableWhenCaseManagerAndDspUploaded() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.DSP_UPLOADED)
        .withLicenceType(LicenceType.CARBON_STORAGE)
        .build();

    var teamRole = TeamRoleTestUtil.newBuilder()
        .withRole(Role.CASE_MANAGER_CARBON_STORAGE)
        .withTeam(new Team())
        .withWuaId(USER_WUA_ID)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(teamRole));

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .contains(ScheduleWorkProgrammeApplicationActionItem.RECORD_DECISION.toActionItemView(applicationDetail, true));
  }

  @Test
  void getAvailableUserActionItems_decisionAlreadyRecorded_correctDecisionRecordReplacesRecordDecision() {
    var applicationDetail = dspUploadedApplicationForCaseManager(new DecisionHistory(true, false));

    var actions = scheduleWorkProgrammeApplicationActionService
        .getAvailableUserActionItems(applicationDetail, serviceUserDetail);

    assertThat(actions)
        .contains(ScheduleWorkProgrammeApplicationActionItem.CORRECT_DECISION_RECORD
            .toActionItemView(applicationDetail, false))
        .extracting(ActionItemView::displayName)
        .doesNotContain(ScheduleWorkProgrammeApplicationActionItem.RECORD_DECISION.getDisplayName());
  }

  @Test
  void getAvailableUserActionItems_decisionAlreadyRecorded_correctDecisionRecordIsPrimaryWhenDspChanged() {
    var applicationDetail = dspUploadedApplicationForCaseManager(new DecisionHistory(true, true));

    assertThat(scheduleWorkProgrammeApplicationActionService
        .getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .contains(ScheduleWorkProgrammeApplicationActionItem.CORRECT_DECISION_RECORD
            .toActionItemView(applicationDetail, true));
  }

  @Test
  void getAvailableUserActionItems_decisionNeverRecorded_correctDecisionRecordNotAvailable() {
    var applicationDetail = dspUploadedApplicationForCaseManager(new DecisionHistory(false, false));

    var actions = scheduleWorkProgrammeApplicationActionService
        .getAvailableUserActionItems(applicationDetail, serviceUserDetail);

    assertThat(actions)
        .contains(ScheduleWorkProgrammeApplicationActionItem.RECORD_DECISION.toActionItemView(applicationDetail, true))
        .extracting(ActionItemView::displayName)
        .doesNotContain(ScheduleWorkProgrammeApplicationActionItem.CORRECT_DECISION_RECORD.getDisplayName());
  }

  @Test
  void getAvailableUserActionItems_recordDecision_notAvailableWhenWrongStatus() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.ISSUE_DECISION)
        .withLicenceType(LicenceType.CARBON_STORAGE)
        .build();

    var teamRole = TeamRoleTestUtil.newBuilder()
        .withRole(Role.CASE_MANAGER_CARBON_STORAGE)
        .withTeam(new Team())
        .withWuaId(USER_WUA_ID)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(teamRole));

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .doesNotContain(ScheduleWorkProgrammeApplicationActionItem.RECORD_DECISION.toActionItemView(applicationDetail));
  }

  @Test
  void getAvailableUserActionItems_recordDecision_notAvailableWhenNotCaseManager() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.DSP_UPLOADED)
        .withLicenceType(LicenceType.CARBON_STORAGE)
        .build();

    var teamRole = TeamRoleTestUtil.newBuilder()
        .withRole(Role.STEWARD_CARBON_STORAGE)
        .withTeam(new Team())
        .withWuaId(USER_WUA_ID)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(teamRole));

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .doesNotContain(ScheduleWorkProgrammeApplicationActionItem.RECORD_DECISION.toActionItemView(applicationDetail));
  }

  @Test
  void getAvailableUserActionItems_whenCaseManagerAndDraftDecision_thenUploadDspAndResumeDraftDecisionAvailable() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.DRAFT_DECISION)
        .withLicenceType(LicenceType.CARBON_STORAGE)
        .build();

    var teamRole = TeamRoleTestUtil.newBuilder()
        .withRole(Role.CASE_MANAGER_CARBON_STORAGE)
        .withTeam(new Team())
        .withWuaId(USER_WUA_ID)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(teamRole));

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .containsExactly(
            ScheduleWorkProgrammeApplicationActionItem.UPLOAD_DSP.toActionItemView(applicationDetail, false),
            ScheduleWorkProgrammeApplicationActionItem.RESUME_DRAFT_DECISION.toActionItemView(applicationDetail, true),
            ScheduleWorkProgrammeApplicationActionItem.ADD_CASE_NOTE.toActionItemView(applicationDetail));
  }

  @Test
  void getAvailableUserActionItems_whenNotCaseManagerAndDraftDecision_thenResumeDraftDecisionNotAvailable() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.DRAFT_DECISION)
        .withLicenceType(LicenceType.CARBON_STORAGE)
        .build();

    var teamRole = TeamRoleTestUtil.newBuilder()
        .withRole(Role.STEWARD_CARBON_STORAGE)
        .withTeam(new Team())
        .withWuaId(USER_WUA_ID)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(teamRole));

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .containsExactly(ScheduleWorkProgrammeApplicationActionItem.ADD_CASE_NOTE.toActionItemView(applicationDetail));
  }

  @Test
  void getAvailableUserActionItems_caseManagerAndStewardNotAssigned_allocateStewardIsPrimary() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .withLicenceType(LicenceType.CARBON_STORAGE)
        .build();

    TeamRole teamRole = TeamRoleTestUtil.newBuilder()
        .withRole(Role.CASE_MANAGER_CARBON_STORAGE)
        .withTeam(new Team())
        .withWuaId(USER_WUA_ID)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(teamRole));

    var availableActions = scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail);

    assertThat(availableActions)
        .contains(ScheduleWorkProgrammeApplicationActionItem.ALLOCATE_STEWARD.toActionItemView(applicationDetail, true))
        .contains(ScheduleWorkProgrammeApplicationActionItem.UPLOAD_DSP.toActionItemView(applicationDetail, false));
  }

  @Test
  void getAvailableUserActionItems_caseManagerAndStewardAlreadyAssigned_allocateStewardIsNotPrimary() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .withLicenceType(LicenceType.CARBON_STORAGE)
        .build();
    applicationDetail.getScheduleWorkProgrammeApplication().setStewardWuaId(99L);

    TeamRole teamRole = TeamRoleTestUtil.newBuilder()
        .withRole(Role.CASE_MANAGER_CARBON_STORAGE)
        .withTeam(new Team())
        .withWuaId(USER_WUA_ID)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(teamRole));

    var availableActions = scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail);

    assertThat(availableActions)
        .contains(ScheduleWorkProgrammeApplicationActionItem.ALLOCATE_STEWARD.toActionItemView(applicationDetail, false));
  }

  @Test
  void getAvailableUserActionItems_stewardAndStewardAssigned_recordFinalDecisionIsPrimary() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();
    applicationDetail.getScheduleWorkProgrammeApplication().setStewardWuaId(USER_WUA_ID);

    TeamRole teamRole = TeamRoleTestUtil.newBuilder()
        .withRole(Role.STEWARD_OFFSHORE)
        .withTeam(new Team())
        .withWuaId(USER_WUA_ID)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(teamRole));

    var availableActions = scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail);

    assertThat(availableActions)
        .contains(ScheduleWorkProgrammeApplicationActionItem.UPLOAD_DSP.toActionItemView(applicationDetail, true))
        .contains(ScheduleWorkProgrammeApplicationActionItem.ALLOCATE_STEWARD.toActionItemView(applicationDetail, false));
  }

  @Test
  void getAvailableUserActionItems_stewardAndStewardNotAssigned_allocateStewardIsNotPrimary() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();

    TeamRole teamRole = TeamRoleTestUtil.newBuilder()
        .withRole(Role.STEWARD_OFFSHORE)
        .withTeam(new Team())
        .withWuaId(USER_WUA_ID)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(teamRole));

    var availableActions = scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail);

    assertThat(availableActions)
        .contains(ScheduleWorkProgrammeApplicationActionItem.ALLOCATE_STEWARD.toActionItemView(applicationDetail, false));
  }

  @Test
  void getAvailableUserActionItems_requestUpdate_availableWhenNoLaterVersionExists() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(stewardTeamRole()));
    when(detailRepository.existsByApplicationAndVersionNumberGreaterThanAndStatusNot(
        applicationDetail.getScheduleWorkProgrammeApplication(),
        applicationDetail.getVersionNumber(),
        ApplicationStatus.DELETED
    )).thenReturn(false);

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .contains(ScheduleWorkProgrammeApplicationActionItem.REQUEST_UPDATE.toActionItemView(applicationDetail));
  }

  @Test
  void getAvailableUserActionItems_requestUpdate_notAvailableWhenOpenFurtherInformationRequestExists() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();
    applicationDetail.getScheduleWorkProgrammeApplication().setId(UUID.randomUUID());

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(stewardTeamRole()));
    when(detailRepository.existsByApplicationAndVersionNumberGreaterThanAndStatusNot(
        applicationDetail.getScheduleWorkProgrammeApplication(),
        applicationDetail.getVersionNumber(),
        ApplicationStatus.DELETED
    )).thenReturn(false);
    when(furtherInformationRequestService.hasOpenRequest(applicationDetail.getScheduleWorkProgrammeApplication().getId()))
        .thenReturn(true);

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .doesNotContain(ScheduleWorkProgrammeApplicationActionItem.REQUEST_UPDATE.toActionItemView(applicationDetail));
  }

  @Test
  void getAvailableUserActionItems_requestUpdate_notAvailableWhenLaterVersionExists() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(stewardTeamRole()));
    when(detailRepository.existsByApplicationAndVersionNumberGreaterThanAndStatusNot(
        applicationDetail.getScheduleWorkProgrammeApplication(),
        applicationDetail.getVersionNumber(),
        ApplicationStatus.DELETED
    )).thenReturn(true);

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .doesNotContain(ScheduleWorkProgrammeApplicationActionItem.REQUEST_UPDATE.toActionItemView(applicationDetail));
  }

  @Test
  void getAvailableUserActionItems_allocateSteward_availableWhenLaterVersionExists() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(stewardTeamRole()));
    when(detailRepository.existsByApplicationAndVersionNumberGreaterThanAndStatusNot(
        applicationDetail.getScheduleWorkProgrammeApplication(),
        applicationDetail.getVersionNumber(),
        ApplicationStatus.DELETED
    )).thenReturn(true);

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .contains(ScheduleWorkProgrammeApplicationActionItem.ALLOCATE_STEWARD.toActionItemView(applicationDetail, false));
  }

  @Test
  void getAvailableUserActionItems_uploadDsp_notAvailableWhenLaterVersionExists() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();
    var caseManagerRole = TeamRoleTestUtil.newBuilder()
        .withRole(Role.CASE_MANAGER_OFFSHORE)
        .withTeam(new Team())
        .withWuaId(USER_WUA_ID)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(caseManagerRole));
    when(detailRepository.existsByApplicationAndVersionNumberGreaterThanAndStatusNot(
        applicationDetail.getScheduleWorkProgrammeApplication(),
        applicationDetail.getVersionNumber(),
        ApplicationStatus.DELETED
    )).thenReturn(true);

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .extracting(ActionItemView::displayName)
        .doesNotContain(ScheduleWorkProgrammeApplicationActionItem.UPLOAD_DSP.getDisplayName());
  }

  @Test
  void getAvailableUserActionItems_issueDecisionAndDecisionIssuer_prepareLetterIsPrimaryAndSendBackIsSecondary() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.ISSUE_DECISION)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();
    var decisionIssuerRole = TeamRoleTestUtil.newBuilder()
        .withRole(Role.DECISION_ISSUER_OFFSHORE)
        .withTeam(new Team())
        .withWuaId(USER_WUA_ID)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(decisionIssuerRole));

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .containsExactly(
            ScheduleWorkProgrammeApplicationActionItem.PREPARE_DECISION_LETTER.toActionItemView(applicationDetail, true),
            ScheduleWorkProgrammeApplicationActionItem.SEND_BACK_TO_RECORD_DECISION.toActionItemView(applicationDetail, false),
            ScheduleWorkProgrammeApplicationActionItem.ADD_CASE_NOTE.toActionItemView(applicationDetail)
        );
  }

  @Test
  void getAvailableUserActionItems_issueDecisionAndDecisionIssuerForDifferentLicenceType_onlyAddCaseNote() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.ISSUE_DECISION)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();
    var decisionIssuerRole = TeamRoleTestUtil.newBuilder()
        .withRole(Role.DECISION_ISSUER_CARBON_STORAGE)
        .withTeam(new Team())
        .withWuaId(USER_WUA_ID)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(decisionIssuerRole));

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .containsExactly(ScheduleWorkProgrammeApplicationActionItem.ADD_CASE_NOTE.toActionItemView(applicationDetail));
  }

  @ParameterizedTest
  @EnumSource(value = Role.class, names = {
      "CASE_MANAGER_OFFSHORE",
      "STEWARD_OFFSHORE",
      "DECISION_ISSUER_OFFSHORE",
      "DECISION_ISSUER_ONSHORE",
      "DECISION_ISSUER_CARBON_STORAGE",
      "DECISION_EXECUTOR"
  })
  void getAvailableUserActionItems_whenCaseNoteRole_thenAddCaseNoteAvailable(Role role) {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(teamRole(role)));

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .contains(ScheduleWorkProgrammeApplicationActionItem.ADD_CASE_NOTE.toActionItemView(applicationDetail));
  }

  @Test
  void getAvailableUserActionItems_whenNotCaseNoteRole_thenAddCaseNoteNotAvailable() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID))
        .thenReturn(Set.of(teamRole(Role.CONTINUATION_REVIEWER_OFFSHORE)));

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .doesNotContain(ScheduleWorkProgrammeApplicationActionItem.ADD_CASE_NOTE.toActionItemView(applicationDetail));
  }

  @ParameterizedTest
  @EnumSource(value = ApplicationStatus.class, names = {
      "SUBMITTED",
      "DSP_UPLOADED",
      "DRAFT_DECISION",
      "ISSUE_DECISION",
      "COMPLETE",
      "WITHDRAWN"
  })
  void getAvailableUserActionItems_whenSubmittedOrLaterStatus_thenAddCaseNoteAvailable(ApplicationStatus status) {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(status)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(teamRole(Role.CASE_MANAGER_OFFSHORE)));

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .contains(ScheduleWorkProgrammeApplicationActionItem.ADD_CASE_NOTE.toActionItemView(applicationDetail));
  }

  @ParameterizedTest
  @EnumSource(value = ApplicationStatus.class, names = {"DRAFT", "DELETED"})
  void getAvailableUserActionItems_whenNotSubmitted_thenAddCaseNoteNotAvailable(ApplicationStatus status) {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(status)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(teamRole(Role.CASE_MANAGER_OFFSHORE)));

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .doesNotContain(ScheduleWorkProgrammeApplicationActionItem.ADD_CASE_NOTE.toActionItemView(applicationDetail));
  }

  @Test
  void getAvailableUserActionItems_whenLaterVersionExists_thenAddCaseNoteStillAvailable() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(stewardTeamRole()));
    when(detailRepository.existsByApplicationAndVersionNumberGreaterThanAndStatusNot(
        applicationDetail.getScheduleWorkProgrammeApplication(),
        applicationDetail.getVersionNumber(),
        ApplicationStatus.DELETED
    )).thenReturn(true);

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .contains(ScheduleWorkProgrammeApplicationActionItem.ADD_CASE_NOTE.toActionItemView(applicationDetail));
  }

  @Test
  void userCanUseAnyAction_whenOneOfTheActionsIsAvailable_thenTrue() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(stewardTeamRole()));

    var result = scheduleWorkProgrammeApplicationActionService.userCanUseAnyAction(
        applicationDetail,
        serviceUserDetail,
        List.of(
            ScheduleWorkProgrammeApplicationActionItem.UPLOAD_DSP,
            ScheduleWorkProgrammeApplicationActionItem.ALLOCATE_STEWARD
        )
    );

    assertThat(result).isTrue();
  }

  @Test
  void userCanUseAnyAction_whenActionNotAvailableForStatus_thenFalse() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.DRAFT)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(stewardTeamRole()));

    var result = scheduleWorkProgrammeApplicationActionService.userCanUseAnyAction(
        applicationDetail,
        serviceUserDetail,
        List.of(ScheduleWorkProgrammeApplicationActionItem.ALLOCATE_STEWARD)
    );

    assertThat(result).isFalse();
  }

  @Test
  void userCanUseAnyAction_whenUserLacksRoleAndIsNotAllocatedSteward_thenFalse() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(stewardTeamRole()));

    var result = scheduleWorkProgrammeApplicationActionService.userCanUseAnyAction(
        applicationDetail,
        serviceUserDetail,
        List.of(ScheduleWorkProgrammeApplicationActionItem.UPLOAD_DSP)
    );

    assertThat(result).isFalse();
  }

  @Test
  void userCanUseAnyAction_whenUserIsAllocatedSteward_thenTrue() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();
    applicationDetail.getScheduleWorkProgrammeApplication().setStewardWuaId(USER_WUA_ID);

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(stewardTeamRole()));

    var result = scheduleWorkProgrammeApplicationActionService.userCanUseAnyAction(
        applicationDetail,
        serviceUserDetail,
        List.of(ScheduleWorkProgrammeApplicationActionItem.UPLOAD_DSP)
    );

    assertThat(result).isTrue();
  }

  @Test
  void userCanUseAnyAction_whenLaterVersionExists_thenFalse() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(stewardTeamRole()));
    when(detailRepository.existsByApplicationAndVersionNumberGreaterThanAndStatusNot(
        applicationDetail.getScheduleWorkProgrammeApplication(),
        applicationDetail.getVersionNumber(),
        ApplicationStatus.DELETED
    )).thenReturn(true);

    var result = scheduleWorkProgrammeApplicationActionService.userCanUseAnyAction(
        applicationDetail,
        serviceUserDetail,
        List.of(ScheduleWorkProgrammeApplicationActionItem.REQUEST_UPDATE)
    );

    assertThat(result).isFalse();
  }

  @Test
  void userCanUseAnyAction_whenFurtherInformationRequestOpen_thenRequestUpdateNotAllowed() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();
    applicationDetail.getScheduleWorkProgrammeApplication().setId(UUID.randomUUID());

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(stewardTeamRole()));
    when(furtherInformationRequestService.hasOpenRequest(applicationDetail.getScheduleWorkProgrammeApplication().getId()))
        .thenReturn(true);

    var result = scheduleWorkProgrammeApplicationActionService.userCanUseAnyAction(
        applicationDetail,
        serviceUserDetail,
        List.of(ScheduleWorkProgrammeApplicationActionItem.REQUEST_UPDATE)
    );

    assertThat(result).isFalse();
  }

  @Test
  void getAvailableUserActionItems_withdraw_whenCaseManagerAndSubmitted_thenAvailable() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();
    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(teamRole(Role.CASE_MANAGER_OFFSHORE)));

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .contains(ScheduleWorkProgrammeApplicationActionItem.WITHDRAW.toActionItemView(applicationDetail));
  }

  @Test
  void getAvailableUserActionItems_withdraw_whenAllocatedStewardAndSubmitted_thenAvailable() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();
    applicationDetail.getScheduleWorkProgrammeApplication().setStewardWuaId(USER_WUA_ID);
    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(stewardTeamRole()));

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .contains(ScheduleWorkProgrammeApplicationActionItem.WITHDRAW.toActionItemView(applicationDetail));
  }

  @Test
  void getAvailableUserActionItems_withdraw_whenStewardNotAllocated_thenNotAvailable() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();
    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(stewardTeamRole()));

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .doesNotContain(ScheduleWorkProgrammeApplicationActionItem.WITHDRAW.toActionItemView(applicationDetail));
  }

  @ParameterizedTest
  @EnumSource(value = ApplicationStatus.class, names = "SUBMITTED", mode = EnumSource.Mode.EXCLUDE)
  void getAvailableUserActionItems_withdraw_whenNotSubmitted_thenNotAvailable(ApplicationStatus status) {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(status)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();
    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(teamRole(Role.CASE_MANAGER_OFFSHORE)));

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .doesNotContain(ScheduleWorkProgrammeApplicationActionItem.WITHDRAW.toActionItemView(applicationDetail));
  }

  private TeamRole teamRole(Role role) {
    return TeamRoleTestUtil.newBuilder()
        .withRole(role)
        .withTeam(new Team())
        .withWuaId(USER_WUA_ID)
        .build();
  }

  @ParameterizedTest
  @EnumSource(value = ApplicationStatus.class, names = {"SUBMITTED", "DRAFT_DECISION", "ISSUE_DECISION"})
  void getAvailableUserActionItems_correctDecisionRecord_notAvailableWhenWrongStatus(ApplicationStatus status) {
    var applicationDetail = applicationWithRecordedDecision(status, Role.CASE_MANAGER_OFFSHORE);

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .extracting(ActionItemView::displayName)
        .doesNotContain(ScheduleWorkProgrammeApplicationActionItem.CORRECT_DECISION_RECORD.getDisplayName());
  }

  @ParameterizedTest
  @EnumSource(value = Role.class, names = {"STEWARD_OFFSHORE", "CASE_MANAGER_CARBON_STORAGE"})
  void getAvailableUserActionItems_correctDecisionRecord_notAvailableWhenRoleNotAllowed(Role role) {
    var applicationDetail = applicationWithRecordedDecision(ApplicationStatus.DSP_UPLOADED, role);

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .extracting(ActionItemView::displayName)
        .doesNotContain(ScheduleWorkProgrammeApplicationActionItem.CORRECT_DECISION_RECORD.getDisplayName());
  }

  @Test
  void getAvailableUserActionItems_correctDecisionRecord_notAvailableWhenLaterVersionExists() {
    var applicationDetail = applicationWithRecordedDecision(ApplicationStatus.DSP_UPLOADED, Role.CASE_MANAGER_OFFSHORE);
    when(detailRepository.existsByApplicationAndVersionNumberGreaterThanAndStatusNot(
        applicationDetail.getScheduleWorkProgrammeApplication(),
        applicationDetail.getVersionNumber(),
        ApplicationStatus.DELETED
    )).thenReturn(true);

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .extracting(ActionItemView::displayName)
        .doesNotContain(ScheduleWorkProgrammeApplicationActionItem.CORRECT_DECISION_RECORD.getDisplayName());
  }

  @Test
  void getAvailableUserActionItems_issueDecisionAndCaseManager_onlyAddCaseNote() {
    var applicationDetail = applicationWithRecordedDecision(ApplicationStatus.ISSUE_DECISION, Role.CASE_MANAGER_OFFSHORE);

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .containsExactly(ScheduleWorkProgrammeApplicationActionItem.ADD_CASE_NOTE.toActionItemView(applicationDetail));
  }

  @Test
  void getAvailableUserActionItems_issueDecisionAndLaterVersionExists_onlyAddCaseNote() {
    var applicationDetail = applicationWithRecordedDecision(ApplicationStatus.ISSUE_DECISION, Role.DECISION_ISSUER_OFFSHORE);
    when(detailRepository.existsByApplicationAndVersionNumberGreaterThanAndStatusNot(
        applicationDetail.getScheduleWorkProgrammeApplication(),
        applicationDetail.getVersionNumber(),
        ApplicationStatus.DELETED
    )).thenReturn(true);

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .containsExactly(ScheduleWorkProgrammeApplicationActionItem.ADD_CASE_NOTE.toActionItemView(applicationDetail));
  }

  private ScheduleWorkProgrammeApplicationDetail applicationWithRecordedDecision(ApplicationStatus status, Role userRole) {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(status)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();
    var teamRole = TeamRoleTestUtil.newBuilder()
        .withRole(userRole)
        .withTeam(new Team())
        .withWuaId(USER_WUA_ID)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(teamRole));
    lenient().when(caseEventService.getDecisionHistory(applicationDetail.getScheduleWorkProgrammeApplication()))
        .thenReturn(new DecisionHistory(true, true));

    return applicationDetail;
  }

  private ScheduleWorkProgrammeApplicationDetail dspUploadedApplicationForCaseManager(DecisionHistory decisionHistory) {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.DSP_UPLOADED)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();
    var caseManagerRole = TeamRoleTestUtil.newBuilder()
        .withRole(Role.CASE_MANAGER_OFFSHORE)
        .withTeam(new Team())
        .withWuaId(USER_WUA_ID)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(caseManagerRole));
    when(caseEventService.getDecisionHistory(applicationDetail.getScheduleWorkProgrammeApplication()))
        .thenReturn(decisionHistory);

    return applicationDetail;
  }

  @Test
  void getAvailableUserActionItems_sendBackToIssueDecision_availableWhenDecisionRecordedAndDspUnchanged() {
    var applicationDetail = dspUploadedApplicationForCaseManager(new DecisionHistory(true, false));

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .contains(ScheduleWorkProgrammeApplicationActionItem.SEND_BACK_TO_ISSUE_DECISION.toActionItemView(applicationDetail, false));
  }

  @Test
  void getAvailableUserActionItems_sendBackToIssueDecision_notAvailableWhenNoDecisionWasRecorded() {
    var applicationDetail = dspUploadedApplicationForCaseManager(new DecisionHistory(false, false));

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .extracting(ActionItemView::displayName)
        .doesNotContain(ScheduleWorkProgrammeApplicationActionItem.SEND_BACK_TO_ISSUE_DECISION.getDisplayName());
  }

  @Test
  void getAvailableUserActionItems_sendBackToIssueDecision_notAvailableWhenDspChangedSinceDecision() {
    var applicationDetail = dspUploadedApplicationForCaseManager(new DecisionHistory(true, true));

    assertThat(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .extracting(ActionItemView::displayName)
        .doesNotContain(ScheduleWorkProgrammeApplicationActionItem.SEND_BACK_TO_ISSUE_DECISION.getDisplayName());
  }

  private TeamRole stewardTeamRole() {
    return TeamRoleTestUtil.newBuilder()
        .withRole(Role.STEWARD_OFFSHORE)
        .withTeam(new Team())
        .withWuaId(USER_WUA_ID)
        .build();
  }
}
