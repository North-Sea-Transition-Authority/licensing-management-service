package uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.recordofdecision;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;
import static uk.co.nstauthority.licensingmanagementservice.authentication.TestUserProvider.user;

import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import uk.co.nstauthority.licensingmanagementservice.AbstractControllerTest;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.scheduleworkprogrammeapplication.InvokingUserCanAccessScheduleApplication;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.scheduleworkprogrammeapplication.ScheduleAmendmentApplicationHasStatus;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationActionEndPointInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.file.ApplicationFileUsage;
import uk.co.nstauthority.licensingmanagementservice.file.FileControllerHelperService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.ScheduleWorkProgrammeApplicationContext;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.ScheduleWorkProgrammeApplicationOverviewController;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.action.ScheduleWorkProgrammeApplicationActionItem;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.uploaddsp.UploadDspFileUsage;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryDataView;
import uk.co.nstauthority.licensingmanagementservice.tasklist.TaskListItem;
import uk.co.nstauthority.licensingmanagementservice.tasklist.TaskListLabel;
import uk.co.nstauthority.licensingmanagementservice.tasklist.TaskListSection;
import uk.co.nstauthority.licensingmanagementservice.workarea.WorkAreaController;

@ContextConfiguration(classes = RecordOfDecisionTaskListController.class)
class RecordOfDecisionTaskListControllerTest extends AbstractControllerTest {

  private static final Long REGULATOR_WUA_ID = 1L;
  private static final ServiceUserDetail USER = ServiceUserDetailTestUtil.newBuilder()
      .withWuaId(REGULATOR_WUA_ID)
      .build();

  @MockitoBean
  private RecordOfDecisionTaskListService recordOfDecisionTaskListService;

  @MockitoBean
  private FileControllerHelperService fileControllerHelperService;

  @Test
  void getTaskList_classAnnotations_presentAndCorrect() {
    assertThat(RecordOfDecisionTaskListController.class)
        .hasAnnotation(ScheduleAmendmentApplicationHasStatus.class)
        .hasAnnotation(InvokingUserCanAccessScheduleApplication.class)
        .hasAnnotation(ScheduleWorkProgrammeApplicationActionEndPointInterceptorRule.ActionEndPoint.class);
    assertThat(RecordOfDecisionTaskListController.class
        .getAnnotation(ScheduleAmendmentApplicationHasStatus.class).value())
        .containsOnly(ApplicationStatus.DRAFT_DECISION);
    assertThat(RecordOfDecisionTaskListController.class
        .getAnnotation(ScheduleWorkProgrammeApplicationActionEndPointInterceptorRule.ActionEndPoint.class).value())
        .containsOnly(ScheduleWorkProgrammeApplicationActionItem.RESUME_DRAFT_DECISION);
  }

  @Test
  void getTaskList_noApplicationAccess_returnsForbidden() throws Exception {
    var applicationDetailId = UUID.randomUUID();
    var applicationDetail = buildApplicationDetail(applicationDetailId);

    when(scheduleWorkProgrammeApplicationService.getDetailByIdOrThrow(applicationDetailId))
        .thenReturn(applicationDetail);
    when(applicationAccessService.userHasAccessToApplication(eq(applicationDetail), anyMap(), eq(REGULATOR_WUA_ID)))
        .thenReturn(false);

    mockMvc.perform(
            get(ReverseRouter.route(on(RecordOfDecisionTaskListController.class)
                .getTaskList(applicationDetailId, null, null)))
                .with(user(USER)))
        .andExpect(status().isForbidden());
  }

  @Test
  void getTaskList_noActionAccess_returnsForbidden() throws Exception {
    var applicationDetailId = UUID.randomUUID();
    var applicationDetail = buildApplicationDetail(applicationDetailId);

    when(scheduleWorkProgrammeApplicationService.getDetailByIdOrThrow(applicationDetailId))
        .thenReturn(applicationDetail);
    when(applicationAccessService.userHasAccessToApplication(eq(applicationDetail), anyMap(), eq(REGULATOR_WUA_ID)))
        .thenReturn(true);
    when(scheduleWorkProgrammeApplicationActionService.userCanUseAnyAction(applicationDetail, USER, List.of(ScheduleWorkProgrammeApplicationActionItem.RESUME_DRAFT_DECISION)))
        .thenReturn(false);

    mockMvc.perform(
            get(ReverseRouter.route(on(RecordOfDecisionTaskListController.class)
                .getTaskList(applicationDetailId, null, null)))
                .with(user(USER)))
        .andExpect(status().isForbidden());
  }

  @Test
  void getTaskList_withAccess_returnsOk() throws Exception {
    var applicationDetailId = UUID.randomUUID();
    var applicationDetail = buildApplicationDetail(applicationDetailId);

    stubTaskListPage(applicationDetail);

    var workAreaUrl = ReverseRouter.route(on(WorkAreaController.class).getWorkArea(null, null));
    var viewApplicationUrl = ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
        .renderOverview(applicationDetailId, null, null, null, null));

    mockMvc.perform(
            get(ReverseRouter.route(on(RecordOfDecisionTaskListController.class)
                .getTaskList(applicationDetailId, null, null)))
                .with(user(USER)))
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/scheduleWorkProgrammeApplication/recordOfDecisionTaskList"))
        .andExpect(model().attribute("pageTitle", RecordOfDecisionTaskListController.PAGE_TITLE))
        .andExpect(model().attributeExists("applicationContext", "taskListSections"))
        .andExpect(model().attribute("breadcrumbs", Map.of(
            workAreaUrl, "Work area",
            viewApplicationUrl, applicationDetail.getScheduleWorkProgrammeApplication().getApplicationReference())));
  }

  @Test
  void getTaskList_whenDspChangedSinceDecisionStarted_showsWarningAndEachChange() throws Exception {
    var applicationDetailId = UUID.randomUUID();
    var applicationDetail = buildApplicationDetail(applicationDetailId);

    stubTaskListPage(applicationDetail);
    when(recordOfDecisionTaskListService.getDspChangesSinceDecisionStarted(applicationDetail))
        .thenReturn(List.of("The DSP was replaced with a corrected version.", "2 DSP addendums were added."));

    mockMvc.perform(
            get(ReverseRouter.route(on(RecordOfDecisionTaskListController.class)
                .getTaskList(applicationDetailId, null, null)))
                .with(user(USER)))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("The DSP has changed since you started recording this decision.")))
        .andExpect(content().string(containsString("The DSP was replaced with a corrected version.")))
        .andExpect(content().string(containsString("2 DSP addendums were added.")));
  }

  @Test
  void getTaskList_whenDspNotChangedSinceDecisionStarted_doesNotShowWarning() throws Exception {
    var applicationDetailId = UUID.randomUUID();
    var applicationDetail = buildApplicationDetail(applicationDetailId);

    stubTaskListPage(applicationDetail);
    when(recordOfDecisionTaskListService.getDspChangesSinceDecisionStarted(applicationDetail))
        .thenReturn(List.of());

    mockMvc.perform(
            get(ReverseRouter.route(on(RecordOfDecisionTaskListController.class)
                .getTaskList(applicationDetailId, null, null)))
                .with(user(USER)))
        .andExpect(status().isOk())
        .andExpect(content().string(not(containsString("The DSP has changed"))));
  }

  @Test
  void downloadSignedDsp_downloadsAgainstApplicationDspUsage() throws Exception {
    var applicationDetailId = UUID.randomUUID();
    var fileId = UUID.randomUUID();
    var applicationDetail = buildApplicationDetail(applicationDetailId);
    ArgumentCaptor<Supplier<ApplicationFileUsage>> usageCaptor = ArgumentCaptor.captor();

    setupPassingInterceptors(applicationDetail);
    when(fileControllerHelperService.download(eq(fileId), any(), eq(USER)))
        .thenReturn(ResponseEntity.ok(new InputStreamResource(new ByteArrayInputStream(new byte[0]))));

    mockMvc.perform(
            get(ReverseRouter.route(on(RecordOfDecisionTaskListController.class)
                .downloadSignedDsp(fileId, applicationDetailId, null, null)))
                .with(user(USER)))
        .andExpect(status().isOk());

    verify(fileControllerHelperService).download(eq(fileId), usageCaptor.capture(), eq(USER));
    assertThat(usageCaptor.getValue().get())
        .isEqualTo(UploadDspFileUsage.fromApplication(applicationDetail.getScheduleWorkProgrammeApplication()));
  }

  @Test
  void downloadDspAddendum_downloadsAgainstApplicationAddendumUsage() throws Exception {
    var applicationDetailId = UUID.randomUUID();
    var fileId = UUID.randomUUID();
    var applicationDetail = buildApplicationDetail(applicationDetailId);
    ArgumentCaptor<Supplier<ApplicationFileUsage>> usageCaptor = ArgumentCaptor.captor();

    setupPassingInterceptors(applicationDetail);
    when(fileControllerHelperService.download(eq(fileId), any(), eq(USER)))
        .thenReturn(ResponseEntity.ok(new InputStreamResource(new ByteArrayInputStream(new byte[0]))));

    mockMvc.perform(
            get(ReverseRouter.route(on(RecordOfDecisionTaskListController.class)
                .downloadDspAddendum(fileId, applicationDetailId, null, null)))
                .with(user(USER)))
        .andExpect(status().isOk());

    verify(fileControllerHelperService).download(eq(fileId), usageCaptor.capture(), eq(USER));
    assertThat(usageCaptor.getValue().get())
        .isEqualTo(UploadDspFileUsage.addendumFromApplication(applicationDetail.getScheduleWorkProgrammeApplication()));
  }

  private void stubTaskListPage(ScheduleWorkProgrammeApplicationDetail applicationDetail) {
    setupPassingInterceptors(applicationDetail);
    when(recordOfDecisionTaskListService.getApplicationContext(applicationDetail))
        .thenReturn(new ScheduleWorkProgrammeApplicationContext(
            "LMS/EAA/2024/1",
            "Carbon storage licence - CS1",
            List.of(SummaryDataView.newBuilder().addStringValue("Submitted by", "John Smith").build())));
    when(recordOfDecisionTaskListService.getTaskListSections(
        any(RecordOfDecisionTaskListContext.class), any(ServiceUserDetail.class)))
        .thenReturn(List.of(new TaskListSection("Record of decision", 10,
            List.of(new TaskListItem("What is the decision?", TaskListLabel.NOT_COMPLETE, "#")))));
    when(recordOfDecisionTaskListService.getSignedDspSummaryItem(applicationDetail))
        .thenReturn(Optional.empty());
  }

  private ScheduleWorkProgrammeApplicationDetail buildApplicationDetail(UUID applicationDetailId) {
    return ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(applicationDetailId)
        .withStatus(ApplicationStatus.DRAFT_DECISION)
        .withApplicationReference("LMS/EAA/2024/1")
        .build();
  }

  private void setupPassingInterceptors(ScheduleWorkProgrammeApplicationDetail applicationDetail) {
    when(scheduleWorkProgrammeApplicationService.getDetailByIdOrThrow(applicationDetail.getId()))
        .thenReturn(applicationDetail);
    when(applicationAccessService.userHasAccessToApplication(
        eq(applicationDetail), anyMap(), eq(REGULATOR_WUA_ID)))
        .thenReturn(true);
    when(scheduleWorkProgrammeApplicationActionService.userCanUseAnyAction(applicationDetail, USER, List.of(ScheduleWorkProgrammeApplicationActionItem.RESUME_DRAFT_DECISION)))
        .thenReturn(true);
  }
}
