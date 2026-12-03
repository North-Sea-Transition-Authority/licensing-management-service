package uk.co.nstauthority.licensingmanagementservice.licence.application.casenote;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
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
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import org.junit.jupiter.api.BeforeEach;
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
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.application.ApplicationActionEndPoint;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.application.ApplicationActionEndPointInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.application.InvokingUserCanAccessApplication;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.application.InvokingUserCanAccessApplicationInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.caseevent.casenote.CaseNoteForm;
import uk.co.nstauthority.licensingmanagementservice.caseevent.casenote.CaseNoteFormValidator;
import uk.co.nstauthority.licensingmanagementservice.caseevent.casenote.CaseNoteService;
import uk.co.nstauthority.licensingmanagementservice.file.FileControllerHelperService;
import uk.co.nstauthority.licensingmanagementservice.file.FileUploadTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeHandler;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeHandlerRegistry;
import uk.co.nstauthority.licensingmanagementservice.licence.application.CommonApplicationAction;
import uk.co.nstauthority.licensingmanagementservice.licence.application.caseprocessing.OverviewTab;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.LicenceScheduleTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@ContextConfiguration(classes = AddCaseNoteController.class)
@Import({ApplicationActionEndPointInterceptorRule.class, InvokingUserCanAccessApplicationInterceptorRule.class})
class AddCaseNoteControllerTest extends AbstractControllerTest {

  private static final ServiceUserDetail USER = ServiceUserDetailTestUtil.newBuilder()
      .withWuaId(1L)
      .build();
  private static final FileUploadComponentAttributes FILE_UPLOAD_ATTRIBUTES = FileUploadTestUtil
      .getFileUploadComponentAttributesBuilder("form.documents")
      .build();
  private static final String NOTE_TEXT = "Chased the operator for the missing map";
  private static final ApplicationType APPLICATION_TYPE = ApplicationType.SCHEDULE_AMENDMENT_APPLICATION;
  private static final String OVERVIEW_URL = "/overview";
  private static final String CASE_EVENTS_URL = "/overview?tab=CASE_EVENTS";

  @MockitoBean
  private CaseNoteService caseNoteService;

  @MockitoBean
  private CaseNoteFormValidator caseNoteFormValidator;

  @MockitoBean
  private FileControllerHelperService fileControllerHelperService;

  @MockitoBean
  private ApplicationTypeHandlerRegistry applicationTypeHandlerRegistry;

  private final ApplicationTypeHandler handler = mock(ApplicationTypeHandler.class);

  private ScheduleWorkProgrammeApplicationDetail applicationDetail;

  @BeforeEach
  void setUp() {
    var licence = LicenceTestUtil.builder().withLicenceType(LicenceType.CARBON_STORAGE).build();
    applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.createScheduleWorkProgrammeApplicationDetail(
        LicenceScheduleTestUtil.createLicenceScheduleDetail(LicenceScheduleTestUtil.createLicenceSchedule(licence)));
    applicationDetail.setStatus(ApplicationStatus.SUBMITTED);
    applicationDetail.getApplication().setApplicationReference("CS1/2026/1");

    when(applicationTypeHandlerRegistry.getHandler(APPLICATION_TYPE)).thenReturn(handler);
    when(handler.getDetail(applicationDetail.getId())).thenReturn(applicationDetail);
    when(handler.getOverviewUrl(applicationDetail, null)).thenReturn(OVERVIEW_URL);
    when(handler.getOverviewUrl(applicationDetail, OverviewTab.CASE_EVENTS)).thenReturn(CASE_EVENTS_URL);
  }

  @Test
  void classAnnotations_presentAndCorrect() {
    assertThat(AddCaseNoteController.class.getAnnotation(ApplicationActionEndPoint.class).value())
        .isEqualTo(CommonApplicationAction.ADD_CASE_NOTE);
    assertThat(AddCaseNoteController.class.getAnnotation(InvokingUserCanAccessApplication.class).viewOnly())
        .isFalse();
  }

  @Test
  void render_whenNoApplicationAccess_thenForbidden() throws Exception {
    givenUserHasApplicationAccess(false);

    mockMvc.perform(
            get(ReverseRouter.route(on(AddCaseNoteController.class).render(APPLICATION_TYPE, applicationDetail.getId())))
                .with(user(USER))
        )
        .andExpect(status().isForbidden());
  }

  @Test
  void render_whenNoActionAccess_thenForbidden() throws Exception {
    givenUserHasApplicationAccess(true);
    when(handler.userCanUseAction(applicationDetail, USER, CommonApplicationAction.ADD_CASE_NOTE)).thenReturn(false);

    mockMvc.perform(
            get(ReverseRouter.route(on(AddCaseNoteController.class).render(APPLICATION_TYPE, applicationDetail.getId())))
                .with(user(USER))
        )
        .andExpect(status().isForbidden());
  }

  @Test
  void render_thenReturnsFormWithBackLinkToOverview() throws Exception {
    givenUserPassesAccessChecks();
    mockFileUploadComponentAttributes();

    mockMvc.perform(
            get(ReverseRouter.route(on(AddCaseNoteController.class).render(APPLICATION_TYPE, applicationDetail.getId())))
                .with(user(USER))
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/application/addCaseNote"))
        .andExpect(model().attribute("pageTitle", PAGE_TITLE))
        .andExpect(model().attribute("caption", "CS1/2026/1"))
        .andExpect(model().attribute("fileUploadAttributes", FILE_UPLOAD_ATTRIBUTES))
        .andExpect(model().attribute("backUrl", OVERVIEW_URL))
        .andExpect(model().attributeExists("form"));
  }

  @Test
  void save_whenFormValid_thenAddsCaseNoteAndRedirectsToCaseEventsTab() throws Exception {
    givenUserPassesAccessChecks();
    when(caseNoteFormValidator.isValid(any(CaseNoteForm.class), any(Errors.class))).thenReturn(true);

    mockMvc.perform(
            post(ReverseRouter.route(on(AddCaseNoteController.class)
                .save(APPLICATION_TYPE, applicationDetail.getId(), null, null, null)))
                .param("noteText", NOTE_TEXT)
                .with(user(USER))
                .with(csrf())
        )
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(CASE_EVENTS_URL));

    var formCaptor = ArgumentCaptor.forClass(CaseNoteForm.class);
    verify(caseNoteService).addCaseNote(eq(applicationDetail.getApplication()), formCaptor.capture());
    assertThat(formCaptor.getValue().getNoteText()).isEqualTo(NOTE_TEXT);
  }

  @Test
  void save_whenFormInvalid_thenReturnsFormWithoutSaving() throws Exception {
    givenUserPassesAccessChecks();
    when(caseNoteFormValidator.isValid(any(CaseNoteForm.class), any(Errors.class))).thenReturn(false);
    mockFileUploadComponentAttributes();

    mockMvc.perform(
            post(ReverseRouter.route(on(AddCaseNoteController.class)
                .save(APPLICATION_TYPE, applicationDetail.getId(), null, null, null)))
                .with(user(USER))
                .with(csrf())
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/application/addCaseNote"));

    verify(caseNoteService, never()).addCaseNote(any(), any());
  }

  @Test
  void deleteFile_delegatesToDeleteUnlinked() throws Exception {
    var fileId = UUID.randomUUID();

    givenUserPassesAccessChecks();
    when(fileControllerHelperService.deleteUnlinked(fileId, USER))
        .thenReturn(ResponseEntity.ok(FileDeleteResponse.success(fileId)));

    mockMvc.perform(
            post(ReverseRouter.route(on(AddCaseNoteController.class)
                .deleteFile(fileId, APPLICATION_TYPE, applicationDetail.getId(), null)))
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

  private void givenUserPassesAccessChecks() {
    givenUserHasApplicationAccess(true);
    when(handler.userCanUseAction(applicationDetail, USER, CommonApplicationAction.ADD_CASE_NOTE)).thenReturn(true);
  }

  private void givenUserHasApplicationAccess(boolean hasAccess) {
    when(licenceResponsibleOrganisationService.getOrgUnitToGroupIdMap(applicationDetail.getLicence()))
        .thenReturn(Map.of());
    when(applicationAccessService.userHasAccessToApplication(applicationDetail, Map.of(), USER.wuaId()))
        .thenReturn(hasAccess);
  }
}
