package uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.recordofdecision;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;
import static uk.co.nstauthority.licensingmanagementservice.authentication.TestUserProvider.user;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.validation.BindingResult;
import org.springframework.validation.Errors;
import uk.co.nstauthority.licensingmanagementservice.AbstractControllerTest;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.scheduleworkprogrammeapplication.InvokingUserCanAccessScheduleApplication;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.scheduleworkprogrammeapplication.ScheduleAmendmentApplicationHasStatus;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationActionEndPointInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.common.LicenceScheduleRelativeOptionsService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduledetail.LicenceScheduleDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.workprogrammeactivity.WorkProgrammeActivityForm;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.workprogrammeactivity.WorkProgrammeActivityFormService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.workprogrammeactivity.WorkProgrammeActivityFormValidator;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.action.ScheduleWorkProgrammeApplicationActionItem;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@ContextConfiguration(classes = RecordNewWorkProgrammeActivityController.class)
class RecordNewWorkProgrammeActivityControllerTest extends AbstractControllerTest {

  private static final String ACTIVITY_VIEW_NAME = "lms/licence/schedule/createWorkProgrammeActivity";
  private static final String REMOVE_VIEW_NAME =
      "lms/licence/scheduleWorkProgrammeApplication/recordWorkProgrammeAmendmentRemove";
  private static final Long REGULATOR_WUA_ID = 1L;
  private static final ServiceUserDetail USER = ServiceUserDetailTestUtil.newBuilder()
      .withWuaId(REGULATOR_WUA_ID)
      .build();

  @MockitoBean
  private RecordWorkProgrammeAmendmentDetailsService recordWorkProgrammeAmendmentDetailsService;

  @MockitoBean
  private WorkProgrammeActivityFormValidator workProgrammeActivityFormValidator;

  @MockitoBean
  private WorkProgrammeActivityFormService workProgrammeActivityFormService;

  @MockitoBean
  private LicenceScheduleRelativeOptionsService licenceScheduleRelativeOptionsService;

  private UUID applicationDetailId;
  private UUID newActivityId;
  private ScheduleWorkProgrammeApplicationDetail applicationDetail;
  private LicenceScheduleDetail licenceScheduleDetail;

  @BeforeEach
  void setUp() {
    applicationDetailId = UUID.randomUUID();
    newActivityId = UUID.randomUUID();
    applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(applicationDetailId)
        .withStatus(ApplicationStatus.DRAFT_DECISION)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();
    licenceScheduleDetail = new LicenceScheduleDetail();
  }

  @Test
  void renderAddForm_classAnnotations_presentAndCorrect() {
    assertThat(RecordNewWorkProgrammeActivityController.class)
        .hasAnnotation(ScheduleAmendmentApplicationHasStatus.class)
        .hasAnnotation(InvokingUserCanAccessScheduleApplication.class)
        .hasAnnotation(ScheduleWorkProgrammeApplicationActionEndPointInterceptorRule.ActionEndPoint.class);
    assertThat(RecordNewWorkProgrammeActivityController.class
        .getAnnotation(ScheduleAmendmentApplicationHasStatus.class).value())
        .containsOnly(ApplicationStatus.DRAFT_DECISION);
    assertThat(RecordNewWorkProgrammeActivityController.class
        .getAnnotation(ScheduleWorkProgrammeApplicationActionEndPointInterceptorRule.ActionEndPoint.class).value())
        .containsOnly(ScheduleWorkProgrammeApplicationActionItem.RESUME_DRAFT_DECISION);
  }

  @Test
  void renderAddForm_noActionAccess_returnsForbidden() throws Exception {
    when(scheduleWorkProgrammeApplicationService.getDetailByIdOrThrow(applicationDetailId))
        .thenReturn(applicationDetail);
    when(applicationAccessService.userHasAccessToApplication(eq(applicationDetail), anyMap(), eq(REGULATOR_WUA_ID)))
        .thenReturn(true);
    when(scheduleWorkProgrammeApplicationActionService.userCanUseAnyAction(
        applicationDetail, USER, List.of(ScheduleWorkProgrammeApplicationActionItem.RESUME_DRAFT_DECISION)))
        .thenReturn(false);

    mockMvc.perform(
            get(ReverseRouter.route(on(RecordNewWorkProgrammeActivityController.class)
                .renderAddForm(applicationDetailId, null)))
                .with(user(USER)))
        .andExpect(status().isForbidden());
  }

  @Test
  void renderAddForm_withAccess_showsTheActivityFormCancellingToTheSelectPage() throws Exception {
    setupPassingInterceptors();
    setupActivityPage();

    mockMvc.perform(
            get(ReverseRouter.route(on(RecordNewWorkProgrammeActivityController.class)
                .renderAddForm(applicationDetailId, null)))
                .with(user(USER)))
        .andExpect(status().isOk())
        .andExpect(view().name(ACTIVITY_VIEW_NAME))
        .andExpect(model().attribute("cancelUrl", ReverseRouter.route(
            on(SelectWorkProgrammeActivityController.class).renderForm(applicationDetailId, null))))
        .andExpect(model().attributeExists("form", "categoryRadioOptions", "commitmentRadioOptions",
            "activityDateRadioOptions", "termOptions", "phaseOptions", "relativeOptions", "pageCaption"));
  }

  @Test
  void submitAddForm_whenValid_savesAndRedirectsToTheSummary() throws Exception {
    setupPassingInterceptors();
    when(scheduleWorkProgrammeApplicationService.getCurrentScheduleDetailFromApplicationDetail(applicationDetail))
        .thenReturn(licenceScheduleDetail);
    when(workProgrammeActivityFormValidator.isValid(
        any(WorkProgrammeActivityForm.class), any(BindingResult.class), eq(licenceScheduleDetail)))
        .thenReturn(true);

    mockMvc.perform(
            post(ReverseRouter.route(on(RecordNewWorkProgrammeActivityController.class)
                .submitAddForm(applicationDetailId, null, null, null)))
                .with(user(USER))
                .with(csrf()))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(RecordWorkProgrammeAmendmentSummaryController.class)
            .renderForm(applicationDetailId, null))));

    verify(recordWorkProgrammeAmendmentDetailsService)
        .saveNewActivity(any(WorkProgrammeActivityForm.class), eq(applicationDetail), eq(licenceScheduleDetail), eq(null));
  }

  @Test
  void submitAddForm_whenInvalid_returnsTheFormWithoutSaving() throws Exception {
    setupPassingInterceptors();
    setupActivityPage();
    doAnswer(invocation -> {
      Errors errors = invocation.getArgument(1);
      errors.rejectValue("description", "description.required", "Enter the description of the activity");
      return false;
    }).when(workProgrammeActivityFormValidator)
        .isValid(any(WorkProgrammeActivityForm.class), any(BindingResult.class), eq(licenceScheduleDetail));

    mockMvc.perform(
            post(ReverseRouter.route(on(RecordNewWorkProgrammeActivityController.class)
                .submitAddForm(applicationDetailId, null, null, null)))
                .with(user(USER))
                .with(csrf()))
        .andExpect(status().isOk())
        .andExpect(view().name(ACTIVITY_VIEW_NAME))
        .andExpect(content().string(containsString("Enter the description of the activity")));

    verify(recordWorkProgrammeAmendmentDetailsService, never())
        .saveNewActivity(any(WorkProgrammeActivityForm.class), eq(applicationDetail), eq(licenceScheduleDetail), eq(null));
  }

  @Test
  void renderChangeForm_withAccess_showsTheSavedAnswersCancellingToTheSummary() throws Exception {
    setupPassingInterceptors();
    setupActivityPage();
    var form = new WorkProgrammeActivityForm();
    form.setDescription("Shoot 2D seismic");
    when(recordWorkProgrammeAmendmentDetailsService.getFilledNewActivityForm(applicationDetail, newActivityId))
        .thenReturn(form);

    mockMvc.perform(
            get(ReverseRouter.route(on(RecordNewWorkProgrammeActivityController.class)
                .renderChangeForm(applicationDetailId, newActivityId, null)))
                .with(user(USER)))
        .andExpect(status().isOk())
        .andExpect(view().name(ACTIVITY_VIEW_NAME))
        .andExpect(model().attribute("form", form))
        .andExpect(model().attribute("cancelUrl", ReverseRouter.route(
            on(RecordWorkProgrammeAmendmentSummaryController.class).renderForm(applicationDetailId, null))));
  }

  @Test
  void submitChangeForm_whenValid_updatesTheActivityAndRedirectsToTheSummary() throws Exception {
    setupPassingInterceptors();
    when(scheduleWorkProgrammeApplicationService.getCurrentScheduleDetailFromApplicationDetail(applicationDetail))
        .thenReturn(licenceScheduleDetail);
    when(workProgrammeActivityFormValidator.isValid(
        any(WorkProgrammeActivityForm.class), any(BindingResult.class), eq(licenceScheduleDetail)))
        .thenReturn(true);

    mockMvc.perform(
            post(ReverseRouter.route(on(RecordNewWorkProgrammeActivityController.class)
                .submitChangeForm(applicationDetailId, newActivityId, null, null, null)))
                .with(user(USER))
                .with(csrf()))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(RecordWorkProgrammeAmendmentSummaryController.class)
            .renderForm(applicationDetailId, null))));

    verify(recordWorkProgrammeAmendmentDetailsService)
        .saveNewActivity(any(WorkProgrammeActivityForm.class), eq(applicationDetail), eq(licenceScheduleDetail), eq(newActivityId));
  }

  @Test
  void renderRemove_withAccess_showsTheActivityToRemove() throws Exception {
    setupPassingInterceptors();
    when(recordWorkProgrammeAmendmentDetailsService.getNewActivityView(applicationDetail, newActivityId))
        .thenReturn(newActivityView());

    mockMvc.perform(
            get(ReverseRouter.route(on(RecordNewWorkProgrammeActivityController.class)
                .renderRemove(applicationDetailId, newActivityId, null)))
                .with(user(USER)))
        .andExpect(status().isOk())
        .andExpect(view().name(REMOVE_VIEW_NAME))
        .andExpect(model().attribute("pageTitle", RecordNewWorkProgrammeActivityController.REMOVE_PAGE_TITLE))
        .andExpect(model().attribute("actionUrl", ReverseRouter.route(
            on(RecordNewWorkProgrammeActivityController.class)
                .remove(applicationDetailId, newActivityId, null, null))))
        .andExpect(content().string(containsString("Shoot 2D seismic")));
  }

  @Test
  void remove_whenOtherDecisionsRemain_removesAndRedirectsToTheSummary() throws Exception {
    setupPassingInterceptors();
    when(recordWorkProgrammeAmendmentDetailsService.removeNewActivity(applicationDetail, newActivityId))
        .thenReturn("Shoot 2D seismic");
    when(recordWorkProgrammeAmendmentDetailsService.hasAmendmentDetails(applicationDetail)).thenReturn(true);

    mockMvc.perform(
            post(ReverseRouter.route(on(RecordNewWorkProgrammeActivityController.class)
                .remove(applicationDetailId, newActivityId, null, null)))
                .with(user(USER))
                .with(csrf()))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(RecordWorkProgrammeAmendmentSummaryController.class)
            .renderForm(applicationDetailId, null))))
        .andExpect(flash().attributeExists("notificationBanner"));

  }

  @Test
  void remove_whenLastDecisionRemoved_redirectsToTheSelectPage() throws Exception {
    setupPassingInterceptors();
    when(recordWorkProgrammeAmendmentDetailsService.removeNewActivity(applicationDetail, newActivityId))
        .thenReturn("Shoot 2D seismic");
    when(recordWorkProgrammeAmendmentDetailsService.hasAmendmentDetails(applicationDetail)).thenReturn(false);

    mockMvc.perform(
            post(ReverseRouter.route(on(RecordNewWorkProgrammeActivityController.class)
                .remove(applicationDetailId, newActivityId, null, null)))
                .with(user(USER))
                .with(csrf()))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(SelectWorkProgrammeActivityController.class)
            .renderForm(applicationDetailId, null))));

  }

  private RecordWorkProgrammeAmendmentSummaryView newActivityView() {
    return RecordWorkProgrammeAmendmentSummaryView.forNewActivity(
        "Shoot 2D seismic", "31 December 2030", "Drill well", "Firm", null, "/change-url", "/remove-url");
  }

  private void setupActivityPage() {
    when(scheduleWorkProgrammeApplicationService.getCurrentScheduleDetailFromApplicationDetail(applicationDetail))
        .thenReturn(licenceScheduleDetail);
    when(licenceService.getLicencePageCaption(applicationDetail.getLicence())).thenReturn("Seaward production - P123");
  }

  private void setupPassingInterceptors() {
    when(scheduleWorkProgrammeApplicationService.getDetailByIdOrThrow(applicationDetailId))
        .thenReturn(applicationDetail);
    when(applicationAccessService.userHasAccessToApplication(eq(applicationDetail), anyMap(), eq(REGULATOR_WUA_ID)))
        .thenReturn(true);
    when(scheduleWorkProgrammeApplicationActionService.userCanUseAnyAction(
        applicationDetail, USER, List.of(ScheduleWorkProgrammeApplicationActionItem.RESUME_DRAFT_DECISION)))
        .thenReturn(true);
  }
}
