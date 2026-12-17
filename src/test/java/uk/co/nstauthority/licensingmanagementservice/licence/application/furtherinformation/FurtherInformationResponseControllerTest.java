package uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation;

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
import static uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation.FurtherInformationResponseController.PAGE_TITLE;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.validation.Errors;
import uk.co.fivium.fileuploadlibrary.fds.FileUploadComponentAttributes;
import uk.co.nstauthority.licensingmanagementservice.AbstractControllerTest;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.application.InvokingUserCanRespondToFurtherInformationRequest;
import uk.co.nstauthority.licensingmanagementservice.file.FileControllerHelperService;
import uk.co.nstauthority.licensingmanagementservice.file.FileUploadTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeHandler;
import uk.co.nstauthority.licensingmanagementservice.licence.application.caseprocessing.OverviewTab;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.LicenceScheduleTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCard;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryDataView;

@ContextConfiguration(classes = FurtherInformationResponseController.class)
class FurtherInformationResponseControllerTest extends AbstractControllerTest {

  private static final ServiceUserDetail USER = ServiceUserDetailTestUtil.newBuilder()
      .withWuaId(1L)
      .build();
  private static final FileUploadComponentAttributes FILE_UPLOAD_ATTRIBUTES = FileUploadTestUtil
      .getFileUploadComponentAttributesBuilder("form.documents")
      .build();
  private static final ApplicationType APPLICATION_TYPE = ApplicationType.SCHEDULE_AMENDMENT_APPLICATION;
  private static final String FIR_TAB_URL = "/overview?tab=fir";
  private static final String RESPONSE_TEXT = "The map is attached";
  private static final UUID REQUEST_ID = UUID.randomUUID();
  private static final SummaryCard REQUEST_SUMMARY_CARD = SummaryCard.simpleSummaryCardWithHeading(
      "Further information request",
      SummaryDataView.newStringKeyValue("Reason for request", "More detail needed")
  );

  @MockitoBean
  private FurtherInformationResponseFormValidator formValidator;

  @MockitoBean
  private FileControllerHelperService fileControllerHelperService;

  private final ApplicationTypeHandler handler = mock(ApplicationTypeHandler.class);

  private ScheduleWorkProgrammeApplicationDetail applicationDetail;
  private FurtherInformationRequest furtherInformationRequest;

  @BeforeEach
  void setUp() {
    var licence = LicenceTestUtil.builder().withLicenceType(LicenceType.CARBON_STORAGE).build();
    applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.createScheduleWorkProgrammeApplicationDetail(
        LicenceScheduleTestUtil.createLicenceScheduleDetail(LicenceScheduleTestUtil.createLicenceSchedule(licence)));
    applicationDetail.setStatus(ApplicationStatus.SUBMITTED);
    applicationDetail.getApplication().setId(UUID.randomUUID());
    applicationDetail.getApplication().setApplicationReference("CS1/2026/1");

    furtherInformationRequest = new FurtherInformationRequest();
    furtherInformationRequest.setId(REQUEST_ID);
    furtherInformationRequest.setApplicationId(applicationDetail.getApplication().getId());
    furtherInformationRequest.setStatus(FurtherInformationRequestStatus.OPEN);

    when(applicationTypeHandlerRegistry.getHandler(APPLICATION_TYPE)).thenReturn(handler);
    when(furtherInformationRequestService.getRequestDetailsSummaryCard(furtherInformationRequest))
        .thenReturn(REQUEST_SUMMARY_CARD);
    when(handler.getDetail(applicationDetail.getId())).thenReturn(applicationDetail);
    when(handler.getOverviewUrl(applicationDetail, OverviewTab.FURTHER_INFORMATION_REQUESTS)).thenReturn(FIR_TAB_URL);
  }

  @Test
  void classAnnotations_presentAndCorrect() {
    assertThat(FurtherInformationResponseController.class
        .getAnnotation(InvokingUserCanRespondToFurtherInformationRequest.class)).isNotNull();
  }

  @Test
  void render_whenCannotRespond_thenForbidden() throws Exception {
    givenUserCanRespond(false);

    mockMvc.perform(get(renderUrl()).with(user(USER)))
        .andExpect(status().isForbidden());
  }

  @Test
  void render_thenReturnsFormWithBackLinkToFirTab() throws Exception {
    givenUserPassesAccessChecks();
    mockFileUploadComponentAttributes();

    mockMvc.perform(get(renderUrl()).with(user(USER)))
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/application/furtherInformationResponse"))
        .andExpect(model().attribute("pageTitle", PAGE_TITLE))
        .andExpect(model().attribute("requestSummaryCard", REQUEST_SUMMARY_CARD))
        .andExpect(model().attribute("caption", "CS1/2026/1"))
        .andExpect(model().attribute("fileUploadAttributes", FILE_UPLOAD_ATTRIBUTES))
        .andExpect(model().attribute("backUrl", FIR_TAB_URL))
        .andExpect(model().attributeExists("form"));
  }

  @Test
  void save_whenFormValid_thenRespondsAndRedirectsToFirTab() throws Exception {
    givenUserPassesAccessChecks();
    when(formValidator.isValid(any(FurtherInformationResponseForm.class), any(Errors.class))).thenReturn(true);

    mockMvc.perform(
            post(saveUrl())
                .param("responseText", RESPONSE_TEXT)
                .with(user(USER))
                .with(csrf())
        )
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(FIR_TAB_URL));

    var formCaptor = ArgumentCaptor.forClass(FurtherInformationResponseForm.class);
    verify(furtherInformationRequestService)
        .saveResponse(eq(applicationDetail), eq(furtherInformationRequest), formCaptor.capture(), eq(USER));
    assertThat(formCaptor.getValue().getResponseText()).isEqualTo(RESPONSE_TEXT);
  }

  @Test
  void save_whenFormInvalid_thenReturnsFormWithoutResponding() throws Exception {
    givenUserPassesAccessChecks();
    when(formValidator.isValid(any(FurtherInformationResponseForm.class), any(Errors.class))).thenReturn(false);
    mockFileUploadComponentAttributes();

    mockMvc.perform(post(saveUrl()).with(user(USER)).with(csrf()))
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/application/furtherInformationResponse"));

    verify(furtherInformationRequestService, never()).saveResponse(any(), any(), any(), any());
  }

  private String renderUrl() {
    return ReverseRouter.route(on(FurtherInformationResponseController.class)
        .render(APPLICATION_TYPE, applicationDetail.getId(), REQUEST_ID));
  }

  private String saveUrl() {
    return ReverseRouter.route(on(FurtherInformationResponseController.class)
        .save(APPLICATION_TYPE, applicationDetail.getId(), REQUEST_ID, null, null, null, null));
  }

  @SuppressWarnings("unchecked")
  private void mockFileUploadComponentAttributes() {
    when(fileControllerHelperService.fileUploadComponentAttributes(
        eq(List.of()),
        eq(FurtherInformationResponseFileController.class),
        any(Function.class),
        any(Function.class)))
        .thenReturn(FILE_UPLOAD_ATTRIBUTES);
  }

  private void givenUserPassesAccessChecks() {
    givenUserCanRespond(true);
  }

  private void givenUserCanRespond(boolean canRespond) {
    when(furtherInformationRequestService.findRequestOnApplication(REQUEST_ID, applicationDetail.getApplication().getId())).thenReturn(Optional.of(furtherInformationRequest));
    when(applicationAccessService.userHasIndustryEditAccessToApplication(applicationDetail, USER.wuaId()))
        .thenReturn(canRespond);
  }
}
