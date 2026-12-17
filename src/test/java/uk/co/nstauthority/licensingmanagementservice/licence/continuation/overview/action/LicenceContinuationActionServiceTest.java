package uk.co.nstauthority.licensingmanagementservice.licence.continuation.overview.action;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.components.actions.ActionItemView;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation.FurtherInformationRequestService;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.LicenceContinuationApplicationDetailRepository;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.LicenceContinuationApplicationTestUtil;
import uk.co.nstauthority.licensingmanagementservice.teams.Role;
import uk.co.nstauthority.licensingmanagementservice.teams.Team;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamQueryService;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamRole;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamRoleTestUtil;

@ExtendWith(MockitoExtension.class)
class LicenceContinuationActionServiceTest {

  private static final Long USER_WUA_ID = 2L;

  @Mock
  private TeamQueryService teamQueryService;

  @Mock
  private LicenceContinuationApplicationDetailRepository detailRepository;

  @Mock
  private FurtherInformationRequestService furtherInformationRequestService;

  @InjectMocks
  private LicenceContinuationActionService licenceContinuationActionService;

  private ServiceUserDetail serviceUserDetail;

  @BeforeEach
  void setUp() {
    serviceUserDetail = ServiceUserDetailTestUtil.newBuilder()
        .withWuaId(USER_WUA_ID)
        .build();
  }

  @Test
  void getAvailableUserActionItems_confirmContinuation_availableWhenSubmittedAndRoleAllowed() {
    var applicationDetail = LicenceContinuationApplicationTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .build();

    TeamRole teamRole = TeamRoleTestUtil.newBuilder()
        .withRole(Role.CONTINUATION_REVIEWER_OFFSHORE)
        .withTeam(new Team())
        .withWuaId(USER_WUA_ID)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(teamRole));

    assertThat(licenceContinuationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .contains(
            LicenceContinuationActionItem.CONFIRM_CONTINUATION.toActionItemView(applicationDetail, true),
            LicenceContinuationActionItem.WITHDRAW_CONTINUATION.toActionItemView(applicationDetail, false)
        );
  }

  @Test
  void getAvailableUserActionItems_confirmContinuation_notAvailableWhenWrongStatus() {
    var applicationDetail = LicenceContinuationApplicationTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.DRAFT)
        .build();

    TeamRole teamRole = TeamRoleTestUtil.newBuilder()
        .withRole(Role.CONTINUATION_REVIEWER_OFFSHORE)
        .withTeam(new Team())
        .withWuaId(USER_WUA_ID)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(teamRole));

    assertThat(licenceContinuationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .doesNotContain(
            LicenceContinuationActionItem.CONFIRM_CONTINUATION.toActionItemView(applicationDetail),
            LicenceContinuationActionItem.WITHDRAW_CONTINUATION.toActionItemView(applicationDetail)
        );
  }

  @Test
  void getAvailableUserActionItems_confirmContinuation_notAvailableWhenRoleNotAllowed() {
    var applicationDetail = LicenceContinuationApplicationTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .build();

    TeamRole teamRole = TeamRoleTestUtil.newBuilder()
        .withRole(Role.SCHEDULE_ADMINISTRATOR)
        .withTeam(new Team())
        .withWuaId(USER_WUA_ID)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(teamRole));

    assertThat(licenceContinuationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .doesNotContain(
            LicenceContinuationActionItem.CONFIRM_CONTINUATION.toActionItemView(applicationDetail),
            LicenceContinuationActionItem.WITHDRAW_CONTINUATION.toActionItemView(applicationDetail)
        );
  }

  @ParameterizedTest
  @CsvSource({
      "SEAWARD_PRODUCTION, CONTINUATION_REVIEWER_OFFSHORE",
      "LANDWARD_PRODUCTION, CONTINUATION_REVIEWER_ONSHORE"
  })
  void getAvailableUserActionItems_whenReviewerForLicenceType_thenReviewerActionsAvailable(
      LicenceType licenceType,
      Role reviewerRole
  ) {
    var applicationDetail = LicenceContinuationApplicationTestUtil.builder()
        .withStatus(ApplicationStatus.SUBMITTED)
        .withLicenceType(licenceType)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(teamRole(reviewerRole)));

    var result = licenceContinuationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail);

    assertThat(result).containsExactlyInAnyOrder(
        LicenceContinuationActionItem.CONFIRM_CONTINUATION.toActionItemView(applicationDetail, true),
        LicenceContinuationActionItem.WITHDRAW_CONTINUATION.toActionItemView(applicationDetail, false),
        LicenceContinuationActionItem.REQUEST_UPDATE.toActionItemView(applicationDetail, false),
        LicenceContinuationActionItem.ADD_CASE_NOTE.toActionItemView(applicationDetail, false)
    );
  }

  @ParameterizedTest
  @CsvSource({
      "SEAWARD_PRODUCTION, CONTINUATION_REVIEWER_ONSHORE",
      "LANDWARD_PRODUCTION, CONTINUATION_REVIEWER_OFFSHORE"
  })
  void getAvailableUserActionItems_whenReviewerForOtherLicenceType_thenOnlyAddCaseNoteAvailable(
      LicenceType licenceType,
      Role reviewerRole
  ) {
    var applicationDetail = LicenceContinuationApplicationTestUtil.builder()
        .withStatus(ApplicationStatus.SUBMITTED)
        .withLicenceType(licenceType)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(teamRole(reviewerRole)));

    var result = licenceContinuationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail);

    assertThat(result).containsExactly(
        LicenceContinuationActionItem.ADD_CASE_NOTE.toActionItemView(applicationDetail, false)
    );
  }

  @Test
  void getAvailableUserActionItems_correctlyAssignsPrimaryAndSecondaryFlags() {
    var applicationDetail = LicenceContinuationApplicationTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .build();

    TeamRole teamRole = TeamRoleTestUtil.newBuilder()
        .withRole(Role.CONTINUATION_REVIEWER_OFFSHORE)
        .withTeam(new Team())
        .withWuaId(USER_WUA_ID)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(teamRole));

    var availableActions = licenceContinuationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail);

    assertThat(availableActions).hasSize(4);
    assertThat(availableActions.get(0).primaryAction()).isTrue();
    assertThat(availableActions.get(1).primaryAction()).isFalse();
    assertThat(availableActions.get(2).primaryAction()).isFalse();
    assertThat(availableActions.get(3).primaryAction()).isFalse();
  }

  @Test
  void getAvailableUserActionItems_requestUpdate_availableWhenNoLaterVersionExists() {
    var applicationDetail = LicenceContinuationApplicationTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(reviewerTeamRole()));
    when(detailRepository.existsByApplicationAndVersionNumberGreaterThanAndStatusNot(
        applicationDetail.getLicenceContinuationApplication(),
        applicationDetail.getVersionNumber(),
        ApplicationStatus.DELETED
    )).thenReturn(false);

    assertThat(licenceContinuationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .contains(LicenceContinuationActionItem.REQUEST_UPDATE.toActionItemView(applicationDetail));
  }

  @Test
  void getAvailableUserActionItems_requestUpdate_notAvailableWhenOpenFurtherInformationRequestExists() {
    var applicationDetail = LicenceContinuationApplicationTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .build();
    applicationDetail.getLicenceContinuationApplication().setId(UUID.randomUUID());

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(reviewerTeamRole()));
    when(detailRepository.existsByApplicationAndVersionNumberGreaterThanAndStatusNot(
        applicationDetail.getLicenceContinuationApplication(),
        applicationDetail.getVersionNumber(),
        ApplicationStatus.DELETED
    )).thenReturn(false);
    when(furtherInformationRequestService.hasOpenRequest(applicationDetail.getLicenceContinuationApplication().getId()))
        .thenReturn(true);

    assertThat(licenceContinuationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .doesNotContain(LicenceContinuationActionItem.REQUEST_UPDATE.toActionItemView(applicationDetail));
  }

  @Test
  void getAvailableUserActionItems_requestUpdate_notAvailableWhenLaterVersionExists() {
    var applicationDetail = LicenceContinuationApplicationTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(reviewerTeamRole()));
    when(detailRepository.existsByApplicationAndVersionNumberGreaterThanAndStatusNot(
        applicationDetail.getLicenceContinuationApplication(),
        applicationDetail.getVersionNumber(),
        ApplicationStatus.DELETED
    )).thenReturn(true);

    assertThat(licenceContinuationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .doesNotContain(LicenceContinuationActionItem.REQUEST_UPDATE.toActionItemView(applicationDetail));
  }

  @Test
  void getAvailableUserActionItems_whenLaterVersionExists_confirmIsHiddenAndWithdrawStillAvailable() {
    var applicationDetail = LicenceContinuationApplicationTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(reviewerTeamRole()));
    when(detailRepository.existsByApplicationAndVersionNumberGreaterThanAndStatusNot(
        applicationDetail.getLicenceContinuationApplication(),
        applicationDetail.getVersionNumber(),
        ApplicationStatus.DELETED
    )).thenReturn(true);

    assertThat(licenceContinuationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .extracting(ActionItemView::displayName)
        .containsExactly(
            LicenceContinuationActionItem.WITHDRAW_CONTINUATION.getDisplayName(),
            LicenceContinuationActionItem.ADD_CASE_NOTE.getDisplayName()
        );
  }

  @ParameterizedTest
  @EnumSource(value = Role.class, names = {
      "CONTINUATION_REVIEWER_OFFSHORE",
      "CONTINUATION_REVIEWER_ONSHORE",
      "DECISION_ISSUER_OFFSHORE",
      "DECISION_ISSUER_ONSHORE",
      "DECISION_ISSUER_CARBON_STORAGE",
      "CONTINUATION_ISSUER",
      "DECISION_EXECUTOR"
  })
  void getAvailableUserActionItems_whenCaseNoteRole_thenAddCaseNoteAvailable(Role role) {
    var applicationDetail = LicenceContinuationApplicationTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(teamRole(role)));

    assertThat(licenceContinuationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .contains(LicenceContinuationActionItem.ADD_CASE_NOTE.toActionItemView(applicationDetail));
  }

  @Test
  void getAvailableUserActionItems_whenNotCaseNoteRole_thenAddCaseNoteNotAvailable() {
    var applicationDetail = LicenceContinuationApplicationTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(teamRole(Role.CASE_MANAGER_OFFSHORE)));

    assertThat(licenceContinuationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .doesNotContain(LicenceContinuationActionItem.ADD_CASE_NOTE.toActionItemView(applicationDetail));
  }

  @ParameterizedTest
  @EnumSource(value = ApplicationStatus.class, names = {"SUBMITTED", "ISSUE_DECISION", "COMPLETE", "WITHDRAWN"})
  void getAvailableUserActionItems_whenSubmittedOrLaterStatus_thenAddCaseNoteAvailable(ApplicationStatus status) {
    var applicationDetail = LicenceContinuationApplicationTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(status)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(reviewerTeamRole()));

    assertThat(licenceContinuationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .contains(LicenceContinuationActionItem.ADD_CASE_NOTE.toActionItemView(applicationDetail));
  }

  @ParameterizedTest
  @EnumSource(value = ApplicationStatus.class, names = {"DRAFT", "DELETED"})
  void getAvailableUserActionItems_whenNotSubmitted_thenAddCaseNoteNotAvailable(ApplicationStatus status) {
    var applicationDetail = LicenceContinuationApplicationTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(status)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(reviewerTeamRole()));

    assertThat(licenceContinuationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail))
        .doesNotContain(LicenceContinuationActionItem.ADD_CASE_NOTE.toActionItemView(applicationDetail));
  }

  @Test
  void userCanUseAnyAction_whenOneOfTheActionsIsAvailable_thenTrue() {
    var applicationDetail = LicenceContinuationApplicationTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.ISSUE_DECISION)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(reviewerTeamRole()));

    var result = licenceContinuationActionService.userCanUseAnyAction(
        applicationDetail,
        serviceUserDetail,
        List.of(LicenceContinuationActionItem.CONFIRM_CONTINUATION, LicenceContinuationActionItem.ADD_CASE_NOTE)
    );

    assertThat(result).isTrue();
  }

  @Test
  void userCanUseAnyAction_whenActionNotAvailableForStatus_thenFalse() {
    var applicationDetail = LicenceContinuationApplicationTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.ISSUE_DECISION)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(reviewerTeamRole()));

    var result = licenceContinuationActionService.userCanUseAnyAction(
        applicationDetail,
        serviceUserDetail,
        List.of(LicenceContinuationActionItem.CONFIRM_CONTINUATION)
    );

    assertThat(result).isFalse();
  }

  @Test
  void userCanUseAnyAction_whenUserLacksRole_thenFalse() {
    var applicationDetail = LicenceContinuationApplicationTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(teamRole(Role.SCHEDULE_ADMINISTRATOR)));

    var result = licenceContinuationActionService.userCanUseAnyAction(
        applicationDetail,
        serviceUserDetail,
        List.of(LicenceContinuationActionItem.CONFIRM_CONTINUATION)
    );

    assertThat(result).isFalse();
  }

  @Test
  void userCanUseAnyAction_whenLaterVersionExists_thenFalse() {
    var applicationDetail = LicenceContinuationApplicationTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .build();

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(reviewerTeamRole()));
    when(detailRepository.existsByApplicationAndVersionNumberGreaterThanAndStatusNot(
        applicationDetail.getLicenceContinuationApplication(),
        applicationDetail.getVersionNumber(),
        ApplicationStatus.DELETED
    )).thenReturn(true);

    var result = licenceContinuationActionService.userCanUseAnyAction(
        applicationDetail,
        serviceUserDetail,
        List.of(LicenceContinuationActionItem.REQUEST_UPDATE)
    );

    assertThat(result).isFalse();
  }

  @Test
  void userCanUseAnyAction_whenFurtherInformationRequestOpen_thenRequestUpdateNotAllowed() {
    var applicationDetail = LicenceContinuationApplicationTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.SUBMITTED)
        .build();
    applicationDetail.getLicenceContinuationApplication().setId(UUID.randomUUID());

    when(teamQueryService.getTeamRolesForUser(USER_WUA_ID)).thenReturn(Set.of(reviewerTeamRole()));
    when(furtherInformationRequestService.hasOpenRequest(applicationDetail.getLicenceContinuationApplication().getId()))
        .thenReturn(true);

    var result = licenceContinuationActionService.userCanUseAnyAction(
        applicationDetail,
        serviceUserDetail,
        List.of(LicenceContinuationActionItem.REQUEST_UPDATE)
    );

    assertThat(result).isFalse();
  }

  private TeamRole teamRole(Role role) {
    return TeamRoleTestUtil.newBuilder()
        .withRole(role)
        .withTeam(new Team())
        .withWuaId(USER_WUA_ID)
        .build();
  }

  private TeamRole reviewerTeamRole() {
    return TeamRoleTestUtil.newBuilder()
        .withRole(Role.CONTINUATION_REVIEWER_OFFSHORE)
        .withTeam(new Team())
        .withWuaId(USER_WUA_ID)
        .build();
  }
}
