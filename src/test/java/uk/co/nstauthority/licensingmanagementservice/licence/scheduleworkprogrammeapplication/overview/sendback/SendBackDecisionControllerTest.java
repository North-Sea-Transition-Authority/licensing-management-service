package uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.sendback;

import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;
import static uk.co.nstauthority.licensingmanagementservice.authentication.TestUserProvider.user;
import static uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.sendback.SendBackDecisionController.ISSUE_DECISION_PAGE_TITLE;
import static uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.sendback.SendBackDecisionController.RECORD_DECISION_PAGE_TITLE;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import uk.co.nstauthority.licensingmanagementservice.AbstractControllerTest;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.fds.notificationbanner.NotificationBanner;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.ScheduleWorkProgrammeApplicationOverviewController;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.action.ScheduleWorkProgrammeApplicationActionItem;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.workarea.WorkAreaController;

@ContextConfiguration(classes = SendBackDecisionController.class)
class SendBackDecisionControllerTest extends AbstractControllerTest {

  private static final Long USER_WUA_ID = 1L;
  private static final ServiceUserDetail USER = ServiceUserDetailTestUtil.newBuilder()
      .withWuaId(USER_WUA_ID)
      .build();

  @MockitoBean
  private SendBackDecisionService sendBackDecisionService;

  @Test
  void renderSendBackToRecordDecision_noActionAccess_returnsForbidden() throws Exception {
    var applicationDetail = buildApplicationDetail(ApplicationStatus.ISSUE_DECISION);
    setupAccess(applicationDetail, List.of());

    mockMvc.perform(get(recordDecisionRenderUrl(applicationDetail)).with(user(USER)))
        .andExpect(status().isForbidden());
  }

  @Test
  void renderSendBackToRecordDecision_wrongStatus_returnsForbidden() throws Exception {
    var applicationDetail = buildApplicationDetail(ApplicationStatus.DSP_UPLOADED);
    setupAccess(applicationDetail, List.of(
        ScheduleWorkProgrammeApplicationActionItem.SEND_BACK_TO_RECORD_DECISION));

    mockMvc.perform(get(recordDecisionRenderUrl(applicationDetail)).with(user(USER)))
        .andExpect(status().isForbidden());
  }

  @Test
  void renderSendBackToRecordDecision_withAccess_returnsConfirmationPage() throws Exception {
    var applicationDetail = buildApplicationDetail(ApplicationStatus.ISSUE_DECISION);
    setupAccess(applicationDetail, List.of(
        ScheduleWorkProgrammeApplicationActionItem.SEND_BACK_TO_RECORD_DECISION));

    mockMvc.perform(get(recordDecisionRenderUrl(applicationDetail)).with(user(USER)))
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/scheduleWorkProgrammeApplication/sendBackConfirmation"))
        .andExpect(model().attribute("pageTitle", RECORD_DECISION_PAGE_TITLE))
        .andExpect(model().attribute("caption", "APP/1"))
        .andExpect(model().attribute("cancelUrl", cancelUrl(applicationDetail)));
  }

  @Test
  void sendBackToRecordDecision_sendsBackAndRedirectsToWorkAreaWithBanner() throws Exception {
    var applicationDetail = buildApplicationDetail(ApplicationStatus.ISSUE_DECISION);
    setupAccess(applicationDetail, List.of(
        ScheduleWorkProgrammeApplicationActionItem.SEND_BACK_TO_RECORD_DECISION));

    mockMvc.perform(
            post(ReverseRouter.route(on(SendBackDecisionController.class)
                .sendBackToRecordDecision(applicationDetail.getId(), null, null)))
                .with(user(USER))
                .with(csrf())
        )
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(WorkAreaController.class).getWorkArea(null, null))))
        .andExpect(flash().attribute("notificationBanner", NotificationBanner.newSuccessBanner()
            .withHeadingContent("Application APP/1 sent back to record decision")
            .build()));

    verify(sendBackDecisionService).sendBackToRecordDecision(applicationDetail);
  }

  @Test
  void renderSendBackToIssueDecision_noActionAccess_returnsForbidden() throws Exception {
    var applicationDetail = buildApplicationDetail(ApplicationStatus.DSP_UPLOADED);
    setupAccess(applicationDetail, List.of());

    mockMvc.perform(get(issueDecisionRenderUrl(applicationDetail)).with(user(USER)))
        .andExpect(status().isForbidden());
  }

  @Test
  void renderSendBackToIssueDecision_wrongStatus_returnsForbidden() throws Exception {
    var applicationDetail = buildApplicationDetail(ApplicationStatus.ISSUE_DECISION);
    setupAccess(applicationDetail, List.of(
        ScheduleWorkProgrammeApplicationActionItem.SEND_BACK_TO_ISSUE_DECISION));

    mockMvc.perform(get(issueDecisionRenderUrl(applicationDetail)).with(user(USER)))
        .andExpect(status().isForbidden());
  }

  @Test
  void renderSendBackToIssueDecision_withAccess_returnsConfirmationPage() throws Exception {
    var applicationDetail = buildApplicationDetail(ApplicationStatus.DSP_UPLOADED);
    setupAccess(applicationDetail, List.of(
        ScheduleWorkProgrammeApplicationActionItem.SEND_BACK_TO_ISSUE_DECISION));

    mockMvc.perform(get(issueDecisionRenderUrl(applicationDetail)).with(user(USER)))
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/scheduleWorkProgrammeApplication/sendBackConfirmation"))
        .andExpect(model().attribute("pageTitle", ISSUE_DECISION_PAGE_TITLE))
        .andExpect(model().attribute("caption", "APP/1"))
        .andExpect(model().attribute("cancelUrl", cancelUrl(applicationDetail)));
  }

  @Test
  void sendBackToIssueDecision_sendsBackAndRedirectsToWorkAreaWithBanner() throws Exception {
    var applicationDetail = buildApplicationDetail(ApplicationStatus.DSP_UPLOADED);
    setupAccess(applicationDetail, List.of(
        ScheduleWorkProgrammeApplicationActionItem.SEND_BACK_TO_ISSUE_DECISION));

    mockMvc.perform(
            post(ReverseRouter.route(on(SendBackDecisionController.class)
                .sendBackToIssueDecision(applicationDetail.getId(), null, null)))
                .with(user(USER))
                .with(csrf())
        )
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(WorkAreaController.class).getWorkArea(null, null))))
        .andExpect(flash().attribute("notificationBanner", NotificationBanner.newSuccessBanner()
            .withHeadingContent("Application APP/1 sent back to issue decision")
            .build()));

    verify(sendBackDecisionService).sendBackToIssueDecision(applicationDetail);
  }

  private String recordDecisionRenderUrl(ScheduleWorkProgrammeApplicationDetail applicationDetail) {
    return ReverseRouter.route(on(SendBackDecisionController.class)
        .renderSendBackToRecordDecision(applicationDetail.getId(), null));
  }

  private String issueDecisionRenderUrl(ScheduleWorkProgrammeApplicationDetail applicationDetail) {
    return ReverseRouter.route(on(SendBackDecisionController.class)
        .renderSendBackToIssueDecision(applicationDetail.getId(), null));
  }

  private String cancelUrl(ScheduleWorkProgrammeApplicationDetail applicationDetail) {
    return ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
        .renderOverview(applicationDetail.getId(), null, null, null, null));
  }

  private ScheduleWorkProgrammeApplicationDetail buildApplicationDetail(ApplicationStatus status) {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(status)
        .build();
    applicationDetail.getScheduleWorkProgrammeApplication().setApplicationReference("APP/1");
    return applicationDetail;
  }

  private void setupAccess(ScheduleWorkProgrammeApplicationDetail applicationDetail, List<ScheduleWorkProgrammeApplicationActionItem> actions) {
    when(scheduleWorkProgrammeApplicationService.getDetailByIdOrThrow(applicationDetail.getId()))
        .thenReturn(applicationDetail);
    when(applicationAccessService.userHasAccessToApplication(eq(applicationDetail), anyMap(), eq(USER_WUA_ID)))
        .thenReturn(true);
    when(scheduleWorkProgrammeApplicationActionService.userCanUseAnyAction(applicationDetail, USER, actions))
        .thenReturn(!actions.isEmpty());
  }
}
