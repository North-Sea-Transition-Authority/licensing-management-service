package uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.uploaddsp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;
import static uk.co.nstauthority.licensingmanagementservice.authentication.TestUserProvider.user;
import static uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.uploaddsp.UploadDspController.PAGE_TITLE;

import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.validation.Errors;
import uk.co.fivium.fileuploadlibrary.core.UploadedFile;
import uk.co.fivium.fileuploadlibrary.fds.FileDeleteResponse;
import uk.co.fivium.fileuploadlibrary.fds.FileUploadComponentAttributes;
import uk.co.nstauthority.licensingmanagementservice.AbstractControllerTest;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.scheduleworkprogrammeapplication.InvokingUserCanAccessScheduleApplication;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.scheduleworkprogrammeapplication.ScheduleAmendmentApplicationHasStatus;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationActionEndPointInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.file.ApplicationFileUsage;
import uk.co.nstauthority.licensingmanagementservice.file.FileControllerHelperService;
import uk.co.nstauthority.licensingmanagementservice.file.FileUploadTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.LicenceScheduleTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplication;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.ScheduleWorkProgrammeApplicationOverviewController;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.action.ScheduleWorkProgrammeApplicationActionItem;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@ContextConfiguration(classes = UploadDspController.class)
class UploadDspControllerTest extends AbstractControllerTest {

  private static final String APPLICATION_REFERENCE = "SWP/2026/1";
  private static final String DECISION_IN_PROGRESS_WARNING =
      "A decision is already being recorded for this application. "
          + "Changes you make to the DSP will need to be reflected in that decision.";
  private static final Long REGULATOR_WUA_ID = 1L;
  private static final ServiceUserDetail USER = ServiceUserDetailTestUtil.newBuilder()
      .withWuaId(REGULATOR_WUA_ID)
      .build();
  private static final FileUploadComponentAttributes FILE_UPLOAD_ATTRIBUTES = FileUploadTestUtil
      .getFileUploadComponentAttributesBuilder("form.finalDecisionSupportPapers")
      .build();

  @MockitoBean
  private UploadDspService uploadDspService;

  @MockitoBean
  private UploadDspFormValidator uploadDspFormValidator;

  @MockitoBean
  private FileControllerHelperService fileControllerHelperService;

  @Test
  void render_classAnnotations_presentAndCorrect() {
    assertThat(UploadDspController.class)
        .hasAnnotation(ScheduleAmendmentApplicationHasStatus.class)
        .hasAnnotation(InvokingUserCanAccessScheduleApplication.class)
        .hasAnnotation(ScheduleWorkProgrammeApplicationActionEndPointInterceptorRule.ActionEndPoint.class);
    assertThat(UploadDspController.class.getAnnotation(ScheduleAmendmentApplicationHasStatus.class).value())
        .containsOnly(ApplicationStatus.SUBMITTED, ApplicationStatus.DSP_UPLOADED, ApplicationStatus.DRAFT_DECISION);
    assertThat(UploadDspController.class
        .getAnnotation(ScheduleWorkProgrammeApplicationActionEndPointInterceptorRule.ActionEndPoint.class).value())
        .containsOnly(ScheduleWorkProgrammeApplicationActionItem.UPLOAD_DSP);
  }

  @Test
  void render_noApplicationAccess_returnsForbidden() throws Exception {
    var applicationDetailId = UUID.randomUUID();
    var applicationDetail = buildApplicationDetail(applicationDetailId);

    when(scheduleWorkProgrammeApplicationService.getDetailByIdOrThrow(applicationDetailId))
        .thenReturn(applicationDetail);
    when(applicationAccessService.userHasAccessToApplication(
        eq(applicationDetail),
        anyMap(),
        eq(REGULATOR_WUA_ID)))
        .thenReturn(false);

    mockMvc.perform(
            get(ReverseRouter.route(on(UploadDspController.class).render(applicationDetailId, null)))
                .with(user(USER))
        )
        .andExpect(status().isForbidden());
  }

  @Test
  void render_noActionAccess_returnsForbidden() throws Exception {
    var applicationDetailId = UUID.randomUUID();
    var applicationDetail = buildApplicationDetail(applicationDetailId);

    when(scheduleWorkProgrammeApplicationService.getDetailByIdOrThrow(applicationDetailId))
        .thenReturn(applicationDetail);
    when(applicationAccessService.userHasAccessToApplication(
        eq(applicationDetail),
        anyMap(),
        eq(REGULATOR_WUA_ID)))
        .thenReturn(true);
    when(scheduleWorkProgrammeApplicationActionService.userCanUseAnyAction(applicationDetail, USER, List.of(ScheduleWorkProgrammeApplicationActionItem.UPLOAD_DSP)))
        .thenReturn(false);

    mockMvc.perform(
            get(ReverseRouter.route(on(UploadDspController.class).render(applicationDetailId, null)))
                .with(user(USER))
        )
        .andExpect(status().isForbidden());
  }

  @Test
  void render_withAccess_returnsOk() throws Exception {
    var applicationDetailId = UUID.randomUUID();
    var applicationDetail = buildApplicationDetail(applicationDetailId);

    setupPassingInterceptors(applicationDetail);
    when(uploadDspService.getFormForApplication(applicationDetail))
        .thenReturn(new UploadDspForm());
    mockFileUploadComponentAttributes();

    mockMvc.perform(
            get(ReverseRouter.route(on(UploadDspController.class).render(applicationDetailId, null)))
                .with(user(USER))
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/scheduleWorkProgrammeApplication/uploadDsp"))
        .andExpect(model().attribute("pageTitle", PAGE_TITLE))
        .andExpect(model().attribute("caption", APPLICATION_REFERENCE))
        .andExpect(model().attribute("fileUploadAttributes", FILE_UPLOAD_ATTRIBUTES))
        .andExpect(model().attributeExists("form", "backUrl"));
  }

  @Test
  void save_validForm_redirectsToOverview() throws Exception {
    var applicationDetailId = UUID.randomUUID();
    var applicationDetail = buildApplicationDetail(applicationDetailId);

    setupPassingInterceptors(applicationDetail);
    when(uploadDspFormValidator.isValid(any(UploadDspForm.class), any(Errors.class)))
        .thenReturn(true);

    mockMvc.perform(
            post(ReverseRouter.route(on(UploadDspController.class)
                .save(applicationDetailId, null, null, null, null)))
                .with(user(USER))
                .with(csrf())
        )
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
            .renderOverview(applicationDetailId, null, null, null, null))));
  }

  @Test
  void render_whenDspUploaded_showsCurrentDspWithEmptyForm() throws Exception {
    var applicationDetailId = UUID.randomUUID();
    var applicationDetail = buildApplicationDetail(applicationDetailId, ApplicationStatus.DSP_UPLOADED);
    var currentDsp = new CurrentDspView("15 March 2024", List.of(), List.of(), "Jane Smith, 16 March 2024 10:15");

    setupPassingInterceptors(applicationDetail);
    when(uploadDspService.getCurrentDsp(applicationDetail)).thenReturn(currentDsp);
    mockFileUploadComponentAttributes();

    mockMvc.perform(
            get(ReverseRouter.route(on(UploadDspController.class).render(applicationDetailId, null)))
                .with(user(USER))
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/scheduleWorkProgrammeApplication/uploadDsp"))
        .andExpect(model().attribute("currentDsp", currentDsp))
        .andExpect(model().attribute("dspActionOptions", UploadDspAction.getOptionsWithHintText()))
        .andExpect(model().attribute("addendumUploadAttributes", FILE_UPLOAD_ATTRIBUTES))
        .andExpect(content().string(containsString(UploadDspAction.CORRECT.getDisplayName())))
        .andExpect(content().string(containsString(UploadDspAction.CORRECT.getDescription())));
  }

  @Test
  void render_whenDecisionBeingRecorded_showsWarning() throws Exception {
    var applicationDetailId = UUID.randomUUID();
    var applicationDetail = buildApplicationDetail(applicationDetailId, ApplicationStatus.DRAFT_DECISION);
    var currentDsp = new CurrentDspView("15 March 2024", List.of(), List.of(), "Jane Smith, 16 March 2024 10:15");

    setupPassingInterceptors(applicationDetail);
    when(uploadDspService.getCurrentDsp(applicationDetail)).thenReturn(currentDsp);
    mockFileUploadComponentAttributes();

    mockMvc.perform(
            get(ReverseRouter.route(on(UploadDspController.class).render(applicationDetailId, null)))
                .with(user(USER))
        )
        .andExpect(status().isOk())
        .andExpect(content().string(containsString(DECISION_IN_PROGRESS_WARNING)));
  }

  @Test
  void render_whenNoDecisionBeingRecorded_doesNotShowWarning() throws Exception {
    var applicationDetailId = UUID.randomUUID();
    var applicationDetail = buildApplicationDetail(applicationDetailId);

    setupPassingInterceptors(applicationDetail);
    when(uploadDspService.getFormForApplication(applicationDetail)).thenReturn(new UploadDspForm());
    mockFileUploadComponentAttributes();

    mockMvc.perform(
            get(ReverseRouter.route(on(UploadDspController.class).render(applicationDetailId, null)))
                .with(user(USER))
        )
        .andExpect(status().isOk())
        .andExpect(content().string(not(containsString(DECISION_IN_PROGRESS_WARNING))));
  }

  @Test
  void save_whenDspUploadedAndValid_correctsDspAndRedirectsToOverview() throws Exception {
    var applicationDetailId = UUID.randomUUID();
    var applicationDetail = buildApplicationDetail(applicationDetailId, ApplicationStatus.DSP_UPLOADED);

    setupPassingInterceptors(applicationDetail);
    when(uploadDspFormValidator.isValidUpdate(any(UploadDspForm.class), anyList(), any(Errors.class)))
        .thenReturn(true);

    mockMvc.perform(
            post(ReverseRouter.route(on(UploadDspController.class)
                .save(applicationDetailId, null, null, null, null)))
                .with(user(USER))
                .with(csrf())
        )
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
            .renderOverview(applicationDetailId, null, null, null, null))));

    verify(uploadDspService).correctDsp(eq(applicationDetail.getScheduleWorkProgrammeApplication()), any(UploadDspForm.class));
  }

  @Test
  void save_whenCorrectingAddendumAndValid_correctsOnlyThatAddendumAndRedirectsToOverview() throws Exception {
    var applicationDetailId = UUID.randomUUID();
    var applicationDetail = buildApplicationDetail(applicationDetailId, ApplicationStatus.DSP_UPLOADED);
    var addendums = List.of(
        new DspAddendum(List.of(new UploadedFile(UUID.randomUUID()))),
        new DspAddendum(List.of(new UploadedFile(UUID.randomUUID()), new UploadedFile(UUID.randomUUID()))));
    var addendumIds = addendums.stream().map(DspAddendum::id).toList();

    setupPassingInterceptors(applicationDetail);
    when(uploadDspService.getAddendums(applicationDetail.getScheduleWorkProgrammeApplication())).thenReturn(addendums);
    when(uploadDspFormValidator.isValidUpdate(any(UploadDspForm.class), eq(addendumIds), any(Errors.class)))
        .thenReturn(true);

    mockMvc.perform(
            post(ReverseRouter.route(on(UploadDspController.class)
                .save(applicationDetailId, null, null, null, null)))
                .param("dspAction", UploadDspAction.CORRECT.name())
                .param("replaceTarget", addendumIds.get(1).toString())
                .with(user(USER))
                .with(csrf())
        )
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
            .renderOverview(applicationDetailId, null, null, null, null))));

    verify(uploadDspService).correctAddendum(applicationDetail.getScheduleWorkProgrammeApplication(), addendums.get(1), List.of());
    verify(uploadDspService, never()).correctDsp(any(ScheduleWorkProgrammeApplication.class), any(UploadDspForm.class));
  }

  @Test
  void save_whenAddendumActionAndValid_addsAddendumAndRedirectsToOverview() throws Exception {
    var applicationDetailId = UUID.randomUUID();
    var applicationDetail = buildApplicationDetail(applicationDetailId, ApplicationStatus.DSP_UPLOADED);

    setupPassingInterceptors(applicationDetail);
    when(uploadDspFormValidator.isValidUpdate(any(UploadDspForm.class), anyList(), any(Errors.class)))
        .thenReturn(true);

    mockMvc.perform(
            post(ReverseRouter.route(on(UploadDspController.class)
                .save(applicationDetailId, null, null, null, null)))
                .param("dspAction", UploadDspAction.ADD_ADDENDUM.name())
                .with(user(USER))
                .with(csrf())
        )
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
            .renderOverview(applicationDetailId, null, null, null, null))));

    verify(uploadDspService).addAddendum(eq(applicationDetail.getScheduleWorkProgrammeApplication()), any(UploadDspForm.class));
    verify(uploadDspService, never()).correctDsp(any(ScheduleWorkProgrammeApplication.class), any(UploadDspForm.class));
  }

  @Test
  void save_whenDspUploadedAndInvalid_returnsForm() throws Exception {
    var applicationDetailId = UUID.randomUUID();
    var applicationDetail = buildApplicationDetail(applicationDetailId, ApplicationStatus.DSP_UPLOADED);

    setupPassingInterceptors(applicationDetail);
    when(uploadDspFormValidator.isValidUpdate(any(UploadDspForm.class), anyList(), any(Errors.class)))
        .thenReturn(false);
    when(uploadDspService.getCurrentDsp(applicationDetail))
        .thenReturn(new CurrentDspView("15 March 2024", List.of(), List.of(), null));
    mockFileUploadComponentAttributes();

    mockMvc.perform(
            post(ReverseRouter.route(on(UploadDspController.class)
                .save(applicationDetailId, null, null, null, null)))
                .with(user(USER))
                .with(csrf())
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/scheduleWorkProgrammeApplication/uploadDsp"));
  }

  @Test
  void save_whenDecisionBeingRecordedAndInvalid_stillShowsWarning() throws Exception {
    var applicationDetailId = UUID.randomUUID();
    var applicationDetail = buildApplicationDetail(applicationDetailId, ApplicationStatus.DRAFT_DECISION);

    setupPassingInterceptors(applicationDetail);
    when(uploadDspFormValidator.isValidUpdate(any(UploadDspForm.class), anyList(), any(Errors.class)))
        .thenReturn(false);
    when(uploadDspService.getCurrentDsp(applicationDetail))
        .thenReturn(new CurrentDspView("15 March 2024", List.of(), List.of(), null));
    mockFileUploadComponentAttributes();

    mockMvc.perform(
            post(ReverseRouter.route(on(UploadDspController.class)
                .save(applicationDetailId, null, null, null, null)))
                .with(user(USER))
                .with(csrf())
        )
        .andExpect(status().isOk())
        .andExpect(content().string(containsString(DECISION_IN_PROGRESS_WARNING)));
  }

  @Test
  void save_invalidForm_returnsForm() throws Exception {
    var applicationDetailId = UUID.randomUUID();
    var applicationDetail = buildApplicationDetail(applicationDetailId);

    setupPassingInterceptors(applicationDetail);
    when(uploadDspFormValidator.isValid(any(UploadDspForm.class), any(Errors.class)))
        .thenReturn(false);
    mockFileUploadComponentAttributes();

    mockMvc.perform(
            post(ReverseRouter.route(on(UploadDspController.class)
                .save(applicationDetailId, null, null, null, null)))
                .with(user(USER))
                .with(csrf())
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/scheduleWorkProgrammeApplication/uploadDsp"));
  }

  @Test
  void downloadFile() throws Exception {
    var applicationDetailId = UUID.randomUUID();
    var fileId = UUID.randomUUID();
    var applicationDetail = buildApplicationDetail(applicationDetailId, ApplicationStatus.DSP_UPLOADED);
    ArgumentCaptor<Supplier<ApplicationFileUsage>> usageCaptor = ArgumentCaptor.captor();

    setupPassingInterceptors(applicationDetail);
    when(fileControllerHelperService.download(eq(fileId), any(), eq(USER)))
        .thenReturn(ResponseEntity.ok().build());

    mockMvc.perform(
            get(ReverseRouter.route(on(UploadDspController.class).downloadFile(fileId, applicationDetailId, null, null)))
                .with(user(USER))
        )
        .andExpect(status().isOk());

    verify(fileControllerHelperService).download(eq(fileId), usageCaptor.capture(), eq(USER));
    assertThat(usageCaptor.getValue().get())
        .isEqualTo(UploadDspFileUsage.fromApplication(applicationDetail.getScheduleWorkProgrammeApplication()));
  }

  @Test
  void downloadAddendum() throws Exception {
    var applicationDetailId = UUID.randomUUID();
    var fileId = UUID.randomUUID();
    var applicationDetail = buildApplicationDetail(applicationDetailId, ApplicationStatus.DSP_UPLOADED);
    ArgumentCaptor<Supplier<ApplicationFileUsage>> usageCaptor = ArgumentCaptor.captor();

    setupPassingInterceptors(applicationDetail);
    when(fileControllerHelperService.download(eq(fileId), any(), eq(USER)))
        .thenReturn(ResponseEntity.ok().build());

    mockMvc.perform(
            get(ReverseRouter.route(on(UploadDspController.class).downloadAddendum(fileId, applicationDetailId, null, null)))
                .with(user(USER))
        )
        .andExpect(status().isOk());

    verify(fileControllerHelperService).download(eq(fileId), usageCaptor.capture(), eq(USER));
    assertThat(usageCaptor.getValue().get())
        .isEqualTo(UploadDspFileUsage.addendumFromApplication(applicationDetail.getScheduleWorkProgrammeApplication()));
  }

  @Test
  void deleteFile_delegatesToDeleteUnlinked() throws Exception {
    var applicationDetailId = UUID.randomUUID();
    var fileId = UUID.randomUUID();
    var applicationDetail = buildApplicationDetail(applicationDetailId, ApplicationStatus.DSP_UPLOADED);

    setupPassingInterceptors(applicationDetail);
    when(fileControllerHelperService.deleteUnlinked(eq(fileId), any(ServiceUserDetail.class)))
        .thenReturn(ResponseEntity.ok(FileDeleteResponse.success(fileId)));

    mockMvc.perform(
            post(ReverseRouter.route(on(UploadDspController.class).deleteFile(fileId, applicationDetailId, null, null)))
                .with(user(USER))
                .with(csrf())
        )
        .andExpect(status().isOk());

  }

  private void mockFileUploadComponentAttributes() {
    when(fileControllerHelperService.fileUploadComponentAttributes(anyList(), any(Class.class), any(Function.class), any(Function.class), any(String.class)))
        .thenReturn(FILE_UPLOAD_ATTRIBUTES);
  }

  private ScheduleWorkProgrammeApplicationDetail buildApplicationDetail(UUID applicationDetailId) {
    return buildApplicationDetail(applicationDetailId, ApplicationStatus.SUBMITTED);
  }

  private ScheduleWorkProgrammeApplicationDetail buildApplicationDetail(
      UUID applicationDetailId,
      ApplicationStatus status
  ) {
    var licence = createLicence();
    var licenceSchedule = LicenceScheduleTestUtil.createLicenceSchedule(licence);
    var licenceScheduleDetail = LicenceScheduleTestUtil.createLicenceScheduleDetail(licenceSchedule);
    var swpApp = ScheduleWorkProgrammeApplicationDetailTestUtil.createScheduleWorkProgrammeApplication(licenceScheduleDetail);
    return ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(applicationDetailId)
        .withStatus(status)
        .withScheduleWorkProgrammeApplication(swpApp)
        .withApplicationReference(APPLICATION_REFERENCE)
        .build();
  }

  private void setupPassingInterceptors(ScheduleWorkProgrammeApplicationDetail applicationDetail) {
    when(scheduleWorkProgrammeApplicationService.getDetailByIdOrThrow(applicationDetail.getId()))
        .thenReturn(applicationDetail);
    when(applicationAccessService.userHasAccessToApplication(
        eq(applicationDetail),
        anyMap(),
        eq(REGULATOR_WUA_ID)))
        .thenReturn(true);
    when(scheduleWorkProgrammeApplicationActionService.userCanUseAnyAction(applicationDetail, USER, List.of(ScheduleWorkProgrammeApplicationActionItem.UPLOAD_DSP)))
        .thenReturn(true);
  }

  private Licence createLicence() {
    var licence = new Licence();
    licence.setId(1);
    licence.setType(LicenceType.CARBON_STORAGE);
    licence.setLicenceReference("CS1");
    return licence;
  }
}
