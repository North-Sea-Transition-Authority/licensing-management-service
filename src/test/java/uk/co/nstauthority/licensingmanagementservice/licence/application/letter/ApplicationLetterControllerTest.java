package uk.co.nstauthority.licensingmanagementservice.licence.application.letter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;
import static uk.co.nstauthority.licensingmanagementservice.authentication.TestUserProvider.user;
import static uk.co.nstauthority.licensingmanagementservice.util.RedirectedToLoginUrlMatcher.redirectionToLoginUrl;

import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import uk.co.fivium.digitaldocumentlibrary.document.DocumentInstanceDto;
import uk.co.fivium.digitaldocumentlibrary.document.DocumentInstanceSectionsSummaryView;
import uk.co.fivium.digitaldocumentlibrary.document.DocumentInstanceService;
import uk.co.nstauthority.licensingmanagementservice.AbstractControllerTest;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.application.InvokingUserCanIssueApplicationDecision;
import uk.co.nstauthority.licensingmanagementservice.document.DocumentLinkingService;
import uk.co.nstauthority.licensingmanagementservice.document.instance.LmsDocumentInstanceService;
import uk.co.nstauthority.licensingmanagementservice.document.viewtemplates.DocumentInstanceDtoTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.Application;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.LicenceContinuationApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.letter.ContinuationApplicationDocumentActionsController;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.teams.Role;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamRoleTestUtil;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamTestUtil;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamType;
import uk.co.nstauthority.licensingmanagementservice.workarea.workareaitemview.WorkAreaDataItemType;
import uk.co.nstauthority.licensingmanagementservice.workarea.workareaitemview.WorkAreaItemView;

@WebMvcTest(ApplicationLetterController.class)
@ContextConfiguration(classes = ApplicationLetterController.class)
class ApplicationLetterControllerTest extends AbstractControllerTest {

  @MockitoBean
  private DocumentInstanceService documentInstanceService;

  @MockitoBean
  private LmsDocumentInstanceService lmsDocumentInstanceService;

  @MockitoBean
  private ApplicationLetterService applicationLetterService;

  @MockitoBean
  private ApplicationService applicationService;

  @MockitoBean
  private DocumentLinkingService documentLinkingService;

  @MockitoBean
  private Application application;

  @MockitoBean
  private DocumentInstanceSectionsSummaryView sectionsSummaryView;

  @MockitoBean
  private ApplicationLetterValidationService applicationLetterValidationService;

  private static final String SIGN_BUTTON_TEXT = "Approve and issue letter";

  private final UUID applicationId = UUID.randomUUID();

  private final DocumentInstanceDto documentInstance = DocumentInstanceDtoTestUtil.newBuilder().withTitle("Test Title").build();

  @Test
  void classAnnotations_presentAndCorrect() {
    assertThat(ApplicationLetterController.class).hasAnnotation(InvokingUserCanIssueApplicationDecision.class);
  }

  @Test
  void renderEditLetterOverview_whenNotLoggedIn_thenRedirectToLoginPage() throws Exception {
    mockMvc.perform(
            get(ReverseRouter.route(on(ApplicationLetterController.class).renderEditLetterOverview(
                ApplicationType.CONTINUATION_APPLICATION, UUID.randomUUID()
            )))
                .with(csrf())
        )
        .andExpect(redirectionToLoginUrl());
  }

  @Test
  void renderEditLetterOverview_whenContinuationIssuer_thenRendersWithSignButton() throws Exception {
    var appType = ApplicationType.CONTINUATION_APPLICATION;
    givenContinuationWithStatus(ApplicationStatus.ISSUE_DECISION);
    givenRegulatorUserHasRole(Role.CONTINUATION_ISSUER);
    givenLetter(appType);

    mockMvc.perform(
            get(ReverseRouter.route(on(ApplicationLetterController.class).renderEditLetterOverview(appType, applicationId)))
                .with(user(regulatorUser))
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/application/letter/editLetterOverview"))
        .andExpect(model().attribute("documentInstanceDto", documentInstance))
        .andExpect(model().attribute("pageTitle", "Test Title for Company Name"))
        .andExpect(model().attributeExists("accordionId"))
        .andExpect(model().attribute("documentInstanceSectionsSummaryView", sectionsSummaryView))
        .andExpect(model().attribute("reloadUrl", ReverseRouter.route(on(ApplicationDocumentActionsController.class).renderReloadDocumentPage(appType, applicationId, documentInstance.id()))))
        .andExpect(model().attribute("previewUrl", ReverseRouter.route(on(ApplicationDocumentActionsController.class).renderPreviewPdf(appType, applicationId, documentInstance.id(), null))))
        .andExpect(model().attribute("signUrl", ReverseRouter.route(on(ContinuationApplicationDocumentActionsController.class).approveAndSignDocument(appType, applicationId, documentInstance.id(), null, null))))
        .andExpect(content().string(containsString(SIGN_BUTTON_TEXT)));

    var captor = ArgumentCaptor.forClass(WorkAreaItemView.class);
    verify(workAreaItemViewService).logWorkAreaItemView(captor.capture());
    assertThat(captor.getValue()).usingRecursiveComparison().isEqualTo(
        new WorkAreaItemView(applicationId, WorkAreaDataItemType.LICENCE_CONTINUATION_APPLICATION, regulatorUser.wuaId())
    );
  }

  @Test
  void renderEditLetterOverview_whenScheduleAmendmentDecisionIssuer_thenRendersWithoutSignButton() throws Exception {
    var appType = ApplicationType.SCHEDULE_AMENDMENT_APPLICATION;
    givenScheduleAmendmentWithStatus(ApplicationStatus.ISSUE_DECISION);
    givenRegulatorUserHasRole(Role.DECISION_ISSUER_OFFSHORE);
    givenLetter(appType);

    mockMvc.perform(
            get(ReverseRouter.route(on(ApplicationLetterController.class).renderEditLetterOverview(appType, applicationId)))
                .with(user(regulatorUser))
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/application/letter/editLetterOverview"))
        .andExpect(model().attribute("documentInstanceDto", documentInstance))
        .andExpect(model().attribute("reloadUrl", ReverseRouter.route(on(ApplicationDocumentActionsController.class).renderReloadDocumentPage(appType, applicationId, documentInstance.id()))))
        .andExpect(model().attribute("previewUrl", ReverseRouter.route(on(ApplicationDocumentActionsController.class).renderPreviewPdf(appType, applicationId, documentInstance.id(), null))))
        .andExpect(model().attributeDoesNotExist("signUrl"))
        .andExpect(content().string(not(containsString(SIGN_BUTTON_TEXT))));

    verifyNoInteractions(workAreaItemViewService);
  }

  @Test
  void renderEditLetterOverview_whenContinuationAndUserIsNotContinuationIssuer_thenForbidden() throws Exception {
    givenRegulatorUserHasRole(Role.DECISION_ISSUER_OFFSHORE);

    mockMvc.perform(
            get(ReverseRouter.route(on(ApplicationLetterController.class).renderEditLetterOverview(
                ApplicationType.CONTINUATION_APPLICATION, applicationId
            )))
                .with(user(regulatorUser))
        )
        .andExpect(status().isForbidden());

    verifyNoInteractions(applicationLetterService);
  }

  @Test
  void renderEditLetterOverview_whenScheduleAmendmentDecisionIssuerForDifferentLicenceType_thenForbidden() throws Exception {
    givenScheduleAmendmentWithStatus(ApplicationStatus.ISSUE_DECISION);
    givenRegulatorUserHasRole(Role.DECISION_ISSUER_ONSHORE);

    mockMvc.perform(
            get(ReverseRouter.route(on(ApplicationLetterController.class).renderEditLetterOverview(
                ApplicationType.SCHEDULE_AMENDMENT_APPLICATION, applicationId
            )))
                .with(user(regulatorUser))
        )
        .andExpect(status().isForbidden());

    verifyNoInteractions(applicationLetterService);
  }

  @Test
  void renderEditLetterOverview_whenScheduleAmendmentNotIssuingDecision_thenForbidden() throws Exception {
    givenScheduleAmendmentWithStatus(ApplicationStatus.DRAFT_DECISION);
    givenRegulatorUserHasRole(Role.DECISION_ISSUER_OFFSHORE);

    mockMvc.perform(
            get(ReverseRouter.route(on(ApplicationLetterController.class).renderEditLetterOverview(
                ApplicationType.SCHEDULE_AMENDMENT_APPLICATION, applicationId
            )))
                .with(user(regulatorUser))
        )
        .andExpect(status().isForbidden());

    verifyNoInteractions(applicationLetterService);
  }

  private void givenLetter(ApplicationType applicationType) {
    when(applicationService.getApplication(applicationType, applicationId)).thenReturn(application);
    when(applicationLetterService.getOrCreateDocumentInstance(application)).thenReturn(documentInstance);
    when(lmsDocumentInstanceService.getDocumentInstanceSectionsSummaryView(documentInstance, true, application))
        .thenReturn(sectionsSummaryView);
    when(documentLinkingService.getApplicationCompanyNameFromDto(documentInstance)).thenReturn("Company Name");
  }

  private void givenContinuationWithStatus(ApplicationStatus status) {
    var detail = new LicenceContinuationApplicationDetail();
    detail.setId(applicationId);
    detail.setStatus(status);
    when(licenceContinuationService.getLatestLicenceContinuationApplicationDetailByApplicationIdOrThrow(applicationId))
        .thenReturn(detail);
  }

  private void givenScheduleAmendmentWithStatus(ApplicationStatus status) {
    var detail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withStatus(status)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();
    when(scheduleWorkProgrammeApplicationService.getLatestScheduleWorkProgrammeDetailByApplicationIdOrThrow(applicationId))
        .thenReturn(detail);
  }

  private void givenRegulatorUserHasRole(Role role) {
    when(teamQueryService.getTeamRolesForUser(regulatorUser.wuaId())).thenReturn(Set.of(
        TeamRoleTestUtil.newBuilder()
            .withRole(role)
            .withTeam(TeamTestUtil.newBuilder().withTeamType(TeamType.REGULATIONS_LICENSING).build())
            .withWuaId(regulatorUser.wuaId())
            .build()
    ));
  }
}
