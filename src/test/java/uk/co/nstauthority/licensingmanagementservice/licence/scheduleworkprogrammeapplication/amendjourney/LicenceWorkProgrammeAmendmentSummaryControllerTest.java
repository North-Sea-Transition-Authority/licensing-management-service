package uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.amendjourney;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;
import static uk.co.nstauthority.licensingmanagementservice.authentication.TestUserProvider.user;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import uk.co.nstauthority.licensingmanagementservice.AbstractControllerTest;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.LicenceSchedule;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplication;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.tasklist.ScheduleWorkProgrammeApplicationTaskListController;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.tasklist.ScheduleWorkProgrammeApplicationTaskListSectionService;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.tasklist.ScheduleWorkProgrammeApplicationTaskListService;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.workarea.WorkAreaController;

@ContextConfiguration(classes = LicenceWorkProgrammeAmendmentSummaryController.class)
class LicenceWorkProgrammeAmendmentSummaryControllerTest extends AbstractControllerTest {

  @MockitoBean
  private LicenceWorkProgrammeAmendmentRepository licenceWorkProgrammeAmendmentRepository;

  @MockitoBean
  private LicenceWorkProgrammeAmendmentSummaryService licenceWorkProgrammeAmendmentSummaryService;

  @MockitoBean
  private LicenceWorkProgrammeAmendmentSummaryFormValidator licenceWorkProgrammeAmendmentSummaryFormValidator;

  @MockitoBean
  private ScheduleWorkProgrammeApplicationTaskListService scheduleWorkProgrammeApplicationTaskListService;

  @MockitoBean
  private ScheduleWorkProgrammeApplicationTaskListSectionService scheduleWorkProgrammeApplicationTaskListSectionService;

  private ServiceUserDetail organisationUser;
  private static final Long ORGANISATION_USER_WUA_ID = 2L;

  private ScheduleWorkProgrammeApplicationDetail scheduleWorkProgrammeApplicationDetail;

  private static final UUID SCHEDULE_APPLICATION_DETAIL_ID = UUID.randomUUID();

  @BeforeEach
  void setUp() {
    organisationUser = ServiceUserDetailTestUtil.newBuilder()
        .withWuaId(ORGANISATION_USER_WUA_ID)
        .build();

    var scheduleWorkProgrammeApplication = new  ScheduleWorkProgrammeApplication();
    scheduleWorkProgrammeApplication.setId(UUID.randomUUID());
    var licenceSchedule = new LicenceSchedule();
    licenceSchedule.setLicence(new Licence());
    scheduleWorkProgrammeApplication.setLicenceSchedule(licenceSchedule);

    scheduleWorkProgrammeApplicationDetail = new ScheduleWorkProgrammeApplicationDetail();
    scheduleWorkProgrammeApplicationDetail.setVersionNumber(1);
    scheduleWorkProgrammeApplicationDetail.setStatus(ApplicationStatus.DRAFT);
    scheduleWorkProgrammeApplicationDetail.setId(SCHEDULE_APPLICATION_DETAIL_ID);
    scheduleWorkProgrammeApplicationDetail.setAllLicenseesPermissionConfirmed(true);
    scheduleWorkProgrammeApplicationDetail.setScheduleWorkProgrammeApplication(scheduleWorkProgrammeApplication);

    when(scheduleWorkProgrammeApplicationService.getDetailByIdOrThrow(SCHEDULE_APPLICATION_DETAIL_ID)).thenReturn(
        scheduleWorkProgrammeApplicationDetail);
    when(swpApplicationRequestPurposeService.hasAmendableWorkProgrammeActivities(scheduleWorkProgrammeApplicationDetail))
        .thenReturn(true);
  }

  @Test
  void renderForm_withExistingAmendments() throws Exception {
    LicenceWorkProgrammeAmendmentRequest amendmentRequest = new LicenceWorkProgrammeAmendmentRequest();
    LicenceWorkProgrammeAmendmentSummaryForm form = new LicenceWorkProgrammeAmendmentSummaryForm();

    List<LicenceWorkProgrammeAmendmentSummaryView> amendmentViews = List.of(
        new LicenceWorkProgrammeAmendmentSummaryView("duration",
            "additionalInfo",
            "label",
            "extensionRequired",
            "information",
            LicenceWorkProgrammeAmendmentSummaryMode.VIEW,
            "changeUrl",
            "deleteUrl",false,
            false, false));

    when(licenceWorkProgrammeAmendmentRepository.findAllByScheduleWorkProgrammeApplicationDetails(
        scheduleWorkProgrammeApplicationDetail)).thenReturn(List.of(amendmentRequest));
    when(licenceWorkProgrammeAmendmentSummaryService.getLicenceWorkProgrammeAmendmentSummaryForm(
        scheduleWorkProgrammeApplicationDetail)).thenReturn(form);
    when(licenceWorkProgrammeAmendmentSummaryService.getWorkProgrammeAmendmentSummaryViews(
        scheduleWorkProgrammeApplicationDetail)).thenReturn(amendmentViews);
    when(applicationAccessService.userHasAccessToApplication(any(), any(), any())).thenReturn(true);

    mockMvc.perform(
            get(ReverseRouter.route(
                on(LicenceWorkProgrammeAmendmentSummaryController.class).renderForm(
                    SCHEDULE_APPLICATION_DETAIL_ID, null)))
                .with(user(organisationUser))
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/scheduleWorkProgrammeApplication/scheduleWorkProgrammeAmendmentSummary"))
        .andExpect(model().attribute("pageTitle", "Work programme amendments"))
        .andExpect(model().attribute("form", is(form)))
        .andExpect(model().attributeExists("licenceWorkProgrammeAmendmentSummaryOptions"))
        .andExpect(model().attribute("licenceWorkProgrammeAmendments", is(amendmentViews)))
        .andExpect(model().attribute("cancelUrl", (ReverseRouter.route  (on(
            ScheduleWorkProgrammeApplicationTaskListController.class)
            .getTaskList(scheduleWorkProgrammeApplicationDetail.getId(), null, null)))))
        .andExpect(model().attribute("breadcrumbs", Map.of(
            ReverseRouter.route(on(WorkAreaController.class).getWorkArea(null, null)), "Work area",
            ReverseRouter.route(on(ScheduleWorkProgrammeApplicationTaskListController.class).getTaskList(SCHEDULE_APPLICATION_DETAIL_ID, null, null)), "Task list"
        )))
        .andExpect(model().attribute("currentPage", LicenceWorkProgrammeAmendmentSummaryController.PAGE_TITLE));

    verify(licenceWorkProgrammeAmendmentRepository).findAllByScheduleWorkProgrammeApplicationDetails(
        scheduleWorkProgrammeApplicationDetail);
    verify(licenceWorkProgrammeAmendmentSummaryService).getLicenceWorkProgrammeAmendmentSummaryForm(
        scheduleWorkProgrammeApplicationDetail);
  }

  @Test
  void renderFormWithNoAmendmentsRedirectsToSelectPage() throws Exception {
    when(licenceWorkProgrammeAmendmentRepository.findAllByScheduleWorkProgrammeApplicationDetails(
        scheduleWorkProgrammeApplicationDetail)).thenReturn(List.of());
    when(applicationAccessService.userHasAccessToApplication(any(), any(), any())).thenReturn(true);

    mockMvc.perform(
            get(ReverseRouter.route(
                on(LicenceWorkProgrammeAmendmentSummaryController.class).renderForm(
                    SCHEDULE_APPLICATION_DETAIL_ID, null)))
                .with(user(organisationUser))
        )
        .andExpect(status().is3xxRedirection());

    verify(licenceWorkProgrammeAmendmentRepository).findAllByScheduleWorkProgrammeApplicationDetails(
        scheduleWorkProgrammeApplicationDetail);
    verify(licenceWorkProgrammeAmendmentSummaryService, never()).getLicenceWorkProgrammeAmendmentSummaryForm(any());
  }

  @Test
  void submitValidForm_withOptionSelectedYesNow() throws Exception {
    when(licenceWorkProgrammeAmendmentSummaryFormValidator.isValid(any())).thenReturn(true);
    when(applicationAccessService.userHasAccessToApplication(any(), any(), any())).thenReturn(true);

    mockMvc.perform(post(ReverseRouter.route(on(LicenceWorkProgrammeAmendmentSummaryController.class).submitForm(
            SCHEDULE_APPLICATION_DETAIL_ID,
               null,
               null,
               null
           )))
            .param(
                "licenceWorkProgrammeAmendmentSummaryOptions",
                LicenceWorkProgrammeAmendmentSummaryOptions.YES_NOW.getEnumName()
            )
            .with(user(organisationUser))
            .with(csrf()))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(SelectLicenceWorkAmendmentController.class)
            .renderForm(scheduleWorkProgrammeApplicationDetail.getId(), null))));
    verify(licenceWorkProgrammeAmendmentSummaryService).saveWorkProgrammeAmendmentSummaryForm(any(), any());
  }

  @Test
  void submitValidForm_withOptionSelectedNo() throws Exception {
    when(licenceWorkProgrammeAmendmentSummaryFormValidator.isValid(any())).thenReturn(true);
    when(applicationAccessService.userHasAccessToApplication(any(), any(), any())).thenReturn(true);

    mockMvc.perform(
               post(ReverseRouter.route(
                   on(LicenceWorkProgrammeAmendmentSummaryController.class).submitForm(
                       SCHEDULE_APPLICATION_DETAIL_ID, null, null, null)))
                   .param(
                       "licenceWorkProgrammeAmendmentSummaryOptions",
                       LicenceWorkProgrammeAmendmentSummaryOptions.NO.getEnumName()
                   )
                   .with(user(organisationUser))
                   .with(csrf()))
           .andExpect(status().is3xxRedirection())
           .andExpect(redirectedUrl(ReverseRouter.route(on(ScheduleWorkProgrammeApplicationTaskListController.class)
               .getTaskList(scheduleWorkProgrammeApplicationDetail.getId(), null, null))));
    verify(licenceWorkProgrammeAmendmentSummaryService).saveWorkProgrammeAmendmentSummaryForm(any(), any());
  }

  @Test
  void submitValidForm_withOptionSelectedYesLater() throws Exception {
    when(licenceWorkProgrammeAmendmentSummaryFormValidator.isValid(any())).thenReturn(true);
    when(applicationAccessService.userHasAccessToApplication(any(), any(), any())).thenReturn(true);

    mockMvc.perform(
               post(ReverseRouter.route(
                   on(LicenceWorkProgrammeAmendmentSummaryController.class).submitForm(
                       SCHEDULE_APPLICATION_DETAIL_ID, null, null, null)))
                   .param(
                       "licenceWorkProgrammeAmendmentSummaryOptions",
                       LicenceWorkProgrammeAmendmentSummaryOptions.YES_LATER.getEnumName()
                   )
                   .with(user(organisationUser))
                   .with(csrf()))
           .andExpect(status().is3xxRedirection())
           .andExpect(redirectedUrl(ReverseRouter.route(on(ScheduleWorkProgrammeApplicationTaskListController.class)
               .getTaskList(scheduleWorkProgrammeApplicationDetail.getId(), null, null))));
    verify(licenceWorkProgrammeAmendmentSummaryService).saveWorkProgrammeAmendmentSummaryForm(any(), any());
  }

  @Test
  void submitInvalidForm() throws Exception {
    LicenceWorkProgrammeAmendmentSummaryForm form = new LicenceWorkProgrammeAmendmentSummaryForm();

    List<LicenceWorkProgrammeAmendmentSummaryView> amendmentViews = List.of(
        new LicenceWorkProgrammeAmendmentSummaryView(
            "duration",
            "additionalInfo",
            "label",
            "extensionRequired",
            "information",
            LicenceWorkProgrammeAmendmentSummaryMode.VIEW,
            "changeUrl",
            "deleteUrl",false,
            false, false));

    when(licenceWorkProgrammeAmendmentSummaryFormValidator.isValid(any())).thenReturn(false);
    when(licenceWorkProgrammeAmendmentSummaryService.getWorkProgrammeAmendmentSummaryViews(
        scheduleWorkProgrammeApplicationDetail)).thenReturn(amendmentViews);
    when(applicationAccessService.userHasAccessToApplication(any(), any(), any())).thenReturn(true);

    mockMvc.perform(
            post(ReverseRouter.route(
                on(LicenceWorkProgrammeAmendmentSummaryController.class).submitForm(
                    SCHEDULE_APPLICATION_DETAIL_ID, null, form, null)))
                .with(user(organisationUser))
                .with(csrf())
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/scheduleWorkProgrammeApplication/scheduleWorkProgrammeAmendmentSummary"))
        .andExpect(model().attribute("pageTitle", "Work programme amendments"))
        .andExpect(model().attributeExists("licenceWorkProgrammeAmendmentSummaryOptions"))
        .andExpect(model().attribute("licenceWorkProgrammeAmendments", is(amendmentViews)))
        .andExpect(model().attribute("cancelUrl", (ReverseRouter.route  (on(
            ScheduleWorkProgrammeApplicationTaskListController.class)
            .getTaskList(scheduleWorkProgrammeApplicationDetail.getId(), null, null)))))
        .andExpect(model().attribute("breadcrumbs", Map.of(
            ReverseRouter.route(on(WorkAreaController.class).getWorkArea(null, null)), "Work area",
            ReverseRouter.route(on(ScheduleWorkProgrammeApplicationTaskListController.class).getTaskList(SCHEDULE_APPLICATION_DETAIL_ID, null, null)), "Task list"
        )))
        .andExpect(model().attribute("currentPage", LicenceWorkProgrammeAmendmentSummaryController.PAGE_TITLE));

    verify(licenceWorkProgrammeAmendmentSummaryFormValidator).isValid(any());
  }

  @Test
  void renderFormWithMultipleAmendments() throws Exception {
    LicenceWorkProgrammeAmendmentRequest amendmentRequest1 = new LicenceWorkProgrammeAmendmentRequest();
    LicenceWorkProgrammeAmendmentRequest amendmentRequest2 = new LicenceWorkProgrammeAmendmentRequest();
    LicenceWorkProgrammeAmendmentSummaryForm form = new LicenceWorkProgrammeAmendmentSummaryForm();

    List<LicenceWorkProgrammeAmendmentSummaryView> amendmentViews = List.of(
        new LicenceWorkProgrammeAmendmentSummaryView(
            "duration1",
            "additionalInfo1",
            "label1",
            "extensionRequired1",
            "information1",
            LicenceWorkProgrammeAmendmentSummaryMode.VIEW,
            "changeUrl1",
            "deleteUrl1",false,
            false, false),
        new LicenceWorkProgrammeAmendmentSummaryView(
            "duration2",
            "additionalInfo2",
            "label2",
            "extensionRequired2",
            "information2",
            LicenceWorkProgrammeAmendmentSummaryMode.VIEW,
            "changeUrl2",
            "deleteUrl2",false,
            false, false));

    when(licenceWorkProgrammeAmendmentRepository.findAllByScheduleWorkProgrammeApplicationDetails(
        scheduleWorkProgrammeApplicationDetail)).thenReturn(List.of(amendmentRequest1, amendmentRequest2));
    when(licenceWorkProgrammeAmendmentSummaryService.getLicenceWorkProgrammeAmendmentSummaryForm(
        scheduleWorkProgrammeApplicationDetail)).thenReturn(form);
    when(licenceWorkProgrammeAmendmentSummaryService.getWorkProgrammeAmendmentSummaryViews(
        scheduleWorkProgrammeApplicationDetail)).thenReturn(amendmentViews);
    when(applicationAccessService.userHasAccessToApplication(any(), any(), any())).thenReturn(true);

    mockMvc.perform(
            get(ReverseRouter.route(
                on(LicenceWorkProgrammeAmendmentSummaryController.class).renderForm(
                    SCHEDULE_APPLICATION_DETAIL_ID, null)))
                .with(user(organisationUser))
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/scheduleWorkProgrammeApplication/scheduleWorkProgrammeAmendmentSummary"))
        .andExpect(model().attribute("form", is(form)))
        .andExpect(model().attribute("licenceWorkProgrammeAmendments", hasSize(2)))
        .andExpect(model().attribute("licenceWorkProgrammeAmendments", is(amendmentViews)));

    verify(licenceWorkProgrammeAmendmentRepository).findAllByScheduleWorkProgrammeApplicationDetails(
        scheduleWorkProgrammeApplicationDetail);
  }

  @ParameterizedTest
  @EnumSource(value = ApplicationStatus.class, mode = EnumSource.Mode.EXCLUDE, names = "DRAFT")
  void renderPage_assertForbiddenOnNotDraft(ApplicationStatus status) throws Exception {
    var id = UUID.randomUUID();
    var submittedDetail = ScheduleWorkProgrammeApplicationDetailTestUtil
        .builder()
        .withId(id)
        .withStatus(status)
        .build();

    when(scheduleWorkProgrammeApplicationService.getDetailByIdOrThrow(id)).thenReturn(submittedDetail);
    when(applicationAccessService.userHasAccessToApplication(any(), any(), any())).thenReturn(true);

    mockMvc.perform(get(ReverseRouter.route(on(LicenceWorkProgrammeAmendmentSummaryController.class).renderForm(
        id, null))).with(user(organisationUser))).andExpect(status().isForbidden());
  }

  @ParameterizedTest
  @EnumSource(value = ApplicationStatus.class, mode = EnumSource.Mode.EXCLUDE, names = "DRAFT")
  void submitPage_assertForbiddenOnNotDraft(ApplicationStatus status) throws Exception {
    var id = UUID.randomUUID();
    var submittedDetail = ScheduleWorkProgrammeApplicationDetailTestUtil
        .builder()
        .withId(id)
        .withStatus(status)
        .build();

    when(scheduleWorkProgrammeApplicationService.getDetailByIdOrThrow(id)).thenReturn(submittedDetail);
    when(applicationAccessService.userHasAccessToApplication(any(), any(), any())).thenReturn(true);

    mockMvc.perform(post(ReverseRouter.route(on(LicenceWorkProgrammeAmendmentSummaryController.class).submitForm(
            id, null, null, null)))
            .with(user(organisationUser))
            .with(csrf()))
        .andExpect(status().isForbidden());
  }

  @Test
  void renderPage_assertForbiddenUserNoAccess() throws Exception {
    when(applicationAccessService.userHasAccessToApplication(any(), any(), any())).thenReturn(false);

    mockMvc.perform(get(ReverseRouter.route(on(LicenceWorkProgrammeAmendmentSummaryController.class).renderForm(
        SCHEDULE_APPLICATION_DETAIL_ID, null))).with(user(organisationUser))).andExpect(status().isForbidden());
  }

  @Test
  void submitPage_assertForbiddenUserNoAccess() throws Exception {
    when(applicationAccessService.userHasAccessToApplication(any(), any(), any())).thenReturn(false);

    mockMvc.perform(post(ReverseRouter.route(on(LicenceWorkProgrammeAmendmentSummaryController.class).submitForm(
               SCHEDULE_APPLICATION_DETAIL_ID, null, null, null)))
               .with(user(organisationUser))
               .with(csrf()))
           .andExpect(status().isForbidden());
  }
}