package uk.co.nstauthority.licensingmanagementservice.licence.application.casenote;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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
import static uk.co.nstauthority.licensingmanagementservice.licence.application.casenote.AddCaseNoteController.PAGE_TITLE;

import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.annotation.Import;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.validation.Errors;
import uk.co.fivium.fileuploadlibrary.fds.FileDeleteResponse;
import uk.co.fivium.fileuploadlibrary.fds.FileUploadComponentAttributes;
import uk.co.nstauthority.licensingmanagementservice.AbstractControllerTest;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.application.ApplicationActionEndPointInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.caseevent.casenote.CaseNoteForm;
import uk.co.nstauthority.licensingmanagementservice.caseevent.casenote.CaseNoteFormValidator;
import uk.co.nstauthority.licensingmanagementservice.caseevent.casenote.CaseNoteService;
import uk.co.nstauthority.licensingmanagementservice.file.FileControllerHelperService;
import uk.co.nstauthority.licensingmanagementservice.file.FileUploadTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.caseprocessing.OverviewTab;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.LicenceContinuationApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.LicenceContinuationApplicationTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.overview.LicenceContinuationApplicationOverviewController;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.overview.action.LicenceContinuationActionItem;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.overview.action.LicenceContinuationActionService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.LicenceScheduleTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.ScheduleWorkProgrammeApplicationOverviewController;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.action.ScheduleWorkProgrammeApplicationActionItem;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@ContextConfiguration(classes = AddCaseNoteController.class)
@Import(ApplicationActionEndPointInterceptorRule.class)
class AddCaseNoteControllerTest extends AbstractControllerTest {

  private static final ServiceUserDetail USER = ServiceUserDetailTestUtil.newBuilder()
      .withWuaId(1L)
      .build();
  private static final FileUploadComponentAttributes FILE_UPLOAD_ATTRIBUTES = FileUploadTestUtil
      .getFileUploadComponentAttributesBuilder("form.documents")
      .build();
  private static final String NOTE_TEXT = "Chased the operator for the missing map";

  @MockitoBean
  private CaseNoteService caseNoteService;

  @MockitoBean
  private CaseNoteFormValidator caseNoteFormValidator;

  @MockitoBean
  private FileControllerHelperService fileControllerHelperService;

  @MockitoBean
  private ApplicationService applicationService;

  @MockitoBean
  private LicenceContinuationActionService licenceContinuationActionService;

  @Test
  void classAnnotations_presentAndCorrect() {
    var actionEndPoint = AddCaseNoteController.class
        .getAnnotation(ApplicationActionEndPointInterceptorRule.ActionEndPoint.class);

    assertThat(actionEndPoint.continuation()).containsExactly(LicenceContinuationActionItem.ADD_CASE_NOTE);
    assertThat(actionEndPoint.scheduleAmendment()).containsExactly(ScheduleWorkProgrammeApplicationActionItem.ADD_CASE_NOTE);
  }

  @Test
  void render_whenNoActionAccess_thenForbidden() throws Exception {
    var applicationDetail = buildScheduleAmendmentDetail();

    when(scheduleWorkProgrammeApplicationService.getDetailByIdOrThrow(applicationDetail.getId()))
        .thenReturn(applicationDetail);
    when(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, USER))
        .thenReturn(List.of());

    mockMvc.perform(
            get(ReverseRouter.route(on(AddCaseNoteController.class)
                .render(ApplicationType.SCHEDULE_AMENDMENT_APPLICATION, applicationDetail.getId())))
                .with(user(USER))
        )
        .andExpect(status().isForbidden());
  }

  @Test
  void render_whenScheduleAmendment_thenReturnsFormWithBackLinkToScheduleAmendmentOverview() throws Exception {
    var applicationDetail = buildScheduleAmendmentDetail();

    setupPassingInterceptors(applicationDetail);
    mockFileUploadComponentAttributes();

    mockMvc.perform(
            get(ReverseRouter.route(on(AddCaseNoteController.class)
                .render(ApplicationType.SCHEDULE_AMENDMENT_APPLICATION, applicationDetail.getId())))
                .with(user(USER))
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/application/addCaseNote"))
        .andExpect(model().attribute("pageTitle", PAGE_TITLE))
        .andExpect(model().attribute("caption", "CS1/2026/1"))
        .andExpect(model().attribute("fileUploadAttributes", FILE_UPLOAD_ATTRIBUTES))
        .andExpect(model().attribute("backUrl", ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
            .renderOverview(applicationDetail.getId(), null, null, null))))
        .andExpect(model().attributeExists("form"));
  }

  @Test
  void render_whenContinuation_thenReturnsFormWithBackLinkToContinuationOverview() throws Exception {
    var applicationDetail = buildContinuationDetail();

    setupPassingInterceptors(applicationDetail);
    mockFileUploadComponentAttributes();

    mockMvc.perform(
            get(ReverseRouter.route(on(AddCaseNoteController.class)
                .render(ApplicationType.CONTINUATION_APPLICATION, applicationDetail.getId())))
                .with(user(USER))
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/application/addCaseNote"))
        .andExpect(model().attribute("pageTitle", PAGE_TITLE))
        .andExpect(model().attribute("caption", "CS1/2026/2"))
        .andExpect(model().attribute("fileUploadAttributes", FILE_UPLOAD_ATTRIBUTES))
        .andExpect(model().attribute("backUrl", ReverseRouter.route(on(LicenceContinuationApplicationOverviewController.class)
            .renderOverview(applicationDetail.getId(), null, null, null))))
        .andExpect(model().attributeExists("form"));
  }

  @Test
  void save_whenScheduleAmendmentFormValid_thenAddsCaseNoteAndRedirectsToCaseEventsTab() throws Exception {
    var applicationDetail = buildScheduleAmendmentDetail();

    setupPassingInterceptors(applicationDetail);
    when(caseNoteFormValidator.isValid(any(CaseNoteForm.class), any(Errors.class))).thenReturn(true);

    mockMvc.perform(
            post(ReverseRouter.route(on(AddCaseNoteController.class)
                .save(ApplicationType.SCHEDULE_AMENDMENT_APPLICATION, applicationDetail.getId(), null, null, null)))
                .param("noteText", NOTE_TEXT)
                .with(user(USER))
                .with(csrf())
        )
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
            .renderOverview(applicationDetail.getId(), null, null, OverviewTab.CASE_EVENTS))));

    var formCaptor = ArgumentCaptor.forClass(CaseNoteForm.class);
    verify(caseNoteService).addCaseNote(eq(applicationDetail.getApplication()), formCaptor.capture());
    assertThat(formCaptor.getValue().getNoteText()).isEqualTo(NOTE_TEXT);
  }

  @Test
  void save_whenContinuationFormValid_thenAddsCaseNoteAndRedirectsToCaseEventsTab() throws Exception {
    var applicationDetail = buildContinuationDetail();

    setupPassingInterceptors(applicationDetail);
    when(caseNoteFormValidator.isValid(any(CaseNoteForm.class), any(Errors.class))).thenReturn(true);

    mockMvc.perform(
            post(ReverseRouter.route(on(AddCaseNoteController.class)
                .save(ApplicationType.CONTINUATION_APPLICATION, applicationDetail.getId(), null, null, null)))
                .param("noteText", NOTE_TEXT)
                .with(user(USER))
                .with(csrf())
        )
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(LicenceContinuationApplicationOverviewController.class)
            .renderOverview(applicationDetail.getId(), null, null, OverviewTab.CASE_EVENTS))));

    var formCaptor = ArgumentCaptor.forClass(CaseNoteForm.class);
    verify(caseNoteService).addCaseNote(eq(applicationDetail.getApplication()), formCaptor.capture());
    assertThat(formCaptor.getValue().getNoteText()).isEqualTo(NOTE_TEXT);
  }

  @Test
  void save_whenFormInvalid_thenReturnsFormWithoutSaving() throws Exception {
    var applicationDetail = buildScheduleAmendmentDetail();

    setupPassingInterceptors(applicationDetail);
    when(caseNoteFormValidator.isValid(any(CaseNoteForm.class), any(Errors.class))).thenReturn(false);
    mockFileUploadComponentAttributes();

    mockMvc.perform(
            post(ReverseRouter.route(on(AddCaseNoteController.class)
                .save(ApplicationType.SCHEDULE_AMENDMENT_APPLICATION, applicationDetail.getId(), null, null, null)))
                .with(user(USER))
                .with(csrf())
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/application/addCaseNote"));

    verify(caseNoteService, never()).addCaseNote(any(), any());
  }

  @Test
  void deleteFile_delegatesToDeleteUnlinked() throws Exception {
    var applicationDetail = buildScheduleAmendmentDetail();
    var fileId = UUID.randomUUID();

    setupPassingInterceptors(applicationDetail);
    when(fileControllerHelperService.deleteUnlinked(fileId, USER))
        .thenReturn(ResponseEntity.ok(FileDeleteResponse.success(fileId)));

    mockMvc.perform(
            post(ReverseRouter.route(on(AddCaseNoteController.class)
                .deleteFile(fileId, ApplicationType.SCHEDULE_AMENDMENT_APPLICATION, applicationDetail.getId(), null)))
                .with(user(USER))
                .with(csrf())
        )
        .andExpect(status().isOk());

    verify(fileControllerHelperService).deleteUnlinked(fileId, USER);
  }

  @SuppressWarnings("unchecked")
  private void mockFileUploadComponentAttributes() {
    when(fileControllerHelperService.fileUploadComponentAttributes(
        eq(List.of()),
        eq(AddCaseNoteController.class),
        any(Function.class),
        any(Function.class)))
        .thenReturn(FILE_UPLOAD_ATTRIBUTES);
  }

  private ScheduleWorkProgrammeApplicationDetail buildScheduleAmendmentDetail() {
    var licence = LicenceTestUtil.builder().withLicenceType(LicenceType.CARBON_STORAGE).build();
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.createScheduleWorkProgrammeApplicationDetail(
        LicenceScheduleTestUtil.createLicenceScheduleDetail(LicenceScheduleTestUtil.createLicenceSchedule(licence)));
    applicationDetail.setStatus(ApplicationStatus.SUBMITTED);
    applicationDetail.getApplication().setApplicationReference("CS1/2026/1");
    return applicationDetail;
  }

  private LicenceContinuationApplicationDetail buildContinuationDetail() {
    var licence = LicenceTestUtil.builder().withLicenceType(LicenceType.CARBON_STORAGE).build();
    var applicationDetail = LicenceContinuationApplicationTestUtil.createLicenceContinuationApplicationDetail(
        LicenceScheduleTestUtil.createLicenceScheduleDetail(LicenceScheduleTestUtil.createLicenceSchedule(licence)));
    applicationDetail.setStatus(ApplicationStatus.SUBMITTED);
    applicationDetail.getApplication().setApplicationReference("CS1/2026/2");
    return applicationDetail;
  }

  private void setupPassingInterceptors(ScheduleWorkProgrammeApplicationDetail applicationDetail) {
    when(scheduleWorkProgrammeApplicationService.getDetailByIdOrThrow(applicationDetail.getId()))
        .thenReturn(applicationDetail);
    when(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, USER))
        .thenReturn(List.of(ScheduleWorkProgrammeApplicationActionItem.ADD_CASE_NOTE.toActionItemView(applicationDetail)));
    when(applicationService.getApplicationDetail(ApplicationType.SCHEDULE_AMENDMENT_APPLICATION, applicationDetail.getId()))
        .thenReturn(applicationDetail);
  }

  private void setupPassingInterceptors(LicenceContinuationApplicationDetail applicationDetail) {
    when(licenceContinuationService.getDetailByIdOrThrow(applicationDetail.getId())).thenReturn(applicationDetail);
    when(licenceContinuationActionService.getAvailableUserActionItems(applicationDetail, USER))
        .thenReturn(List.of(LicenceContinuationActionItem.ADD_CASE_NOTE.toActionItemView(applicationDetail)));
    when(applicationService.getApplicationDetail(ApplicationType.CONTINUATION_APPLICATION, applicationDetail.getId()))
        .thenReturn(applicationDetail);
  }
}
