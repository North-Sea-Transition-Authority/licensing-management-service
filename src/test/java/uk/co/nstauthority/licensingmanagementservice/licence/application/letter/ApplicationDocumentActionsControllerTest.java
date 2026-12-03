package uk.co.nstauthority.licensingmanagementservice.licence.application.letter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;
import static uk.co.nstauthority.licensingmanagementservice.authentication.TestUserProvider.user;
import static uk.co.nstauthority.licensingmanagementservice.util.RedirectedToLoginUrlMatcher.redirectionToLoginUrl;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import uk.co.fivium.digitaldocumentlibrary.document.DocumentInstanceDto;
import uk.co.fivium.digitaldocumentlibrary.document.DocumentInstanceNotFoundException;
import uk.co.fivium.digitaldocumentlibrary.document.DocumentInstanceSectionsSummaryView;
import uk.co.fivium.digitaldocumentlibrary.document.DocumentInstanceService;
import uk.co.nstauthority.licensingmanagementservice.AbstractControllerTest;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.application.InvokingUserCanIssueApplicationDecision;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.application.InvokingUserCanIssueApplicationDecisionInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.document.DocumentInstanceDtoTestUtil;
import uk.co.nstauthority.licensingmanagementservice.document.DocumentLinkingService;
import uk.co.nstauthority.licensingmanagementservice.document.DocumentTemplateDtoTestUtil;
import uk.co.nstauthority.licensingmanagementservice.document.instance.LmsDocumentInstanceService;
import uk.co.nstauthority.licensingmanagementservice.document.viewtemplates.LmsPdfRenderResult;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.LicenceContinuationApplication;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.LicenceContinuationApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.teams.RegulatorRoleService;
import uk.co.nstauthority.licensingmanagementservice.teams.Role;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamRoleTestUtil;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamTestUtil;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamType;

@WebMvcTest(ApplicationDocumentActionsController.class)
@ContextConfiguration(classes = ApplicationDocumentActionsController.class)
@Import({InvokingUserCanIssueApplicationDecisionInterceptorRule.class, RegulatorRoleService.class})
class ApplicationDocumentActionsControllerTest extends AbstractControllerTest {

  @MockitoBean
  private DocumentInstanceService documentInstanceService;

  @MockitoBean
  private LmsDocumentInstanceService lmsDocumentInstanceService;

  @MockitoBean
  private ApplicationService applicationService;

  @MockitoBean
  private DocumentLinkingService documentLinkingService;

  @MockitoBean
  private IssueLettersService issueLettersService;

  private final UUID applicationId = UUID.randomUUID();
  private final UUID documentInstanceId = UUID.randomUUID();
  private final ApplicationType applicationType = ApplicationType.CONTINUATION_APPLICATION;

  private final DocumentInstanceDto documentInstance = DocumentInstanceDtoTestUtil.newBuilder()
      .withItemReference(applicationId.toString())
      .withTitle("Test Letter Template")
      .withDocumentTemplate(DocumentTemplateDtoTestUtil.newBuilder().withTitle("Test Letter Template").build())
      .build();

  private LicenceContinuationApplicationDetail continuationApplicationDetail;

  @BeforeEach
  void setUp() {
    continuationApplicationDetail = new LicenceContinuationApplicationDetail();
    continuationApplicationDetail.setId(applicationId);
    continuationApplicationDetail.setStatus(ApplicationStatus.ISSUE_DECISION);

    when(licenceContinuationService.getLatestLicenceContinuationApplicationDetailByApplicationIdOrThrow(applicationId))
        .thenReturn(continuationApplicationDetail);

    givenRegulatorUserHasRole(Role.CONTINUATION_ISSUER);
  }

  @Test
  void classAnnotations_presentAndCorrect() {
    assertThat(ApplicationDocumentActionsController.class).hasAnnotation(InvokingUserCanIssueApplicationDecision.class);
  }

  @Test
  void renderGeneratedPdf_whenUserIsNotContinuationIssuer_thenForbidden() throws Exception {
    givenRegulatorUserHasRole(Role.CONTINUATION_REVIEWER_OFFSHORE);

    mockMvc.perform(
            get(ReverseRouter.route(on(ApplicationDocumentActionsController.class).renderGeneratedPdf(applicationType, applicationId, documentInstanceId, null)))
                .with(user(regulatorUser))
        )
        .andExpect(status().isForbidden());

    verifyNoInteractions(documentInstanceService, lmsDocumentInstanceService);
  }

  @Test
  void renderGeneratedPdf_whenNotIssuingDecision_thenForbidden() throws Exception {
    continuationApplicationDetail.setStatus(ApplicationStatus.SUBMITTED);

    mockMvc.perform(
            get(ReverseRouter.route(on(ApplicationDocumentActionsController.class).renderGeneratedPdf(applicationType, applicationId, documentInstanceId, null)))
                .with(user(regulatorUser))
        )
        .andExpect(status().isForbidden());

    verifyNoInteractions(documentInstanceService, lmsDocumentInstanceService);
  }

  @Test
  void reloadDocument_whenDocumentBelongsToAnotherApplication_thenNotFound() throws Exception {
    var otherApplicationsDocument = DocumentInstanceDtoTestUtil.newBuilder()
        .withItemReference(UUID.randomUUID().toString())
        .build();
    when(documentInstanceService.getDocumentInstanceDtoOrThrow(documentInstanceId)).thenReturn(otherApplicationsDocument);

    mockMvc.perform(
            post(ReverseRouter.route(on(ApplicationDocumentActionsController.class).reloadDocument(applicationType, applicationId, documentInstanceId, null)))
                .with(user(regulatorUser))
                .with(csrf())
        )
        .andExpect(status().isNotFound());

    verify(documentInstanceService, never()).reloadDocumentInstance(otherApplicationsDocument);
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

  @Test
  void renderPreviewPdf_whenNotLoggedIn_thenRedirectToLoginPage() throws Exception {
    mockMvc.perform(
            get(ReverseRouter.route(on(ApplicationDocumentActionsController.class).renderPreviewPdf(applicationType, applicationId, documentInstanceId, null)))
        )
        .andExpect(redirectionToLoginUrl());
  }

  @Test
  void renderReloadDocumentPage_whenNotLoggedIn_thenRedirectToLoginPage() throws Exception {
    mockMvc.perform(
            get(ReverseRouter.route(on(ApplicationDocumentActionsController.class).renderReloadDocumentPage(applicationType, applicationId, documentInstanceId)))
        )
        .andExpect(redirectionToLoginUrl());
  }

  @Test
  void reloadDocument_whenNotLoggedIn_thenRedirectToLoginPage() throws Exception {
    mockMvc.perform(
        post(ReverseRouter.route(on(ApplicationDocumentActionsController.class).reloadDocument(applicationType, applicationId, documentInstanceId, null)))
            .with(csrf())
    ).andExpect(redirectionToLoginUrl());
  }

  @Test
  void renderPreviewPdf_redirectsToRenderPdf() throws Exception {
    mockMvc.perform(
            get(ReverseRouter.route(on(ApplicationDocumentActionsController.class).renderPreviewPdf(applicationType, applicationId, documentInstanceId, null )))
                .with(user(regulatorUser))
        )
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(ApplicationDocumentActionsController.class).renderGeneratedPdf(applicationType, applicationId, documentInstanceId, null))));
  }

  @Test
  void renderGeneratedPdf_whenNoInstance_assertNotFound() throws Exception {
    when(documentInstanceService.getDocumentInstanceDtoOrThrow(documentInstanceId))
        .thenThrow(DocumentInstanceNotFoundException.class);

    mockMvc.perform(
            get(ReverseRouter.route(on(ApplicationDocumentActionsController.class).renderGeneratedPdf(applicationType, applicationId, documentInstanceId, null)))
                .with(user(regulatorUser))
        )
        .andExpect(status().isNotFound());
  }

  @Test
  void renderGeneratedPdf_assertOk() throws Exception {
    var application = new LicenceContinuationApplication();
    application.setId(applicationId);
    when(applicationService.getApplication(applicationType, applicationId)).thenReturn(application);
    when(documentInstanceService.getDocumentInstanceDtoOrThrow(documentInstanceId)).thenReturn(documentInstance);

    var summaryViews = new DocumentInstanceSectionsSummaryView(List.of(), List.of(), Map.of());
    when(lmsDocumentInstanceService.getDocumentInstanceSectionsSummaryView(documentInstance, false, application))
        .thenReturn(summaryViews);

    var pdfBytes = new byte[]{1, 2, 3};
    var lmsPdfRenderResult = new LmsPdfRenderResult(new ByteArrayResource(pdfBytes), "<html></html>", Map.of());

    when(lmsDocumentInstanceService.renderAndSignPdf(
        application,
        true,
        documentInstance,
        summaryViews.topLevelDocumentInstanceSectionSummaryViews(),
        regulatorUser
    )).thenReturn(lmsPdfRenderResult);

    var expectedFileName = "PREVIEW Test Letter Template.pdf";

    mockMvc.perform(
            get(ReverseRouter.route(on(ApplicationDocumentActionsController.class).renderGeneratedPdf(applicationType, applicationId, documentInstanceId, null)))
                .with(user(regulatorUser))
        )
        .andExpect(status().isOk())
        .andExpect(content().contentType(MediaType.APPLICATION_PDF))
        .andExpect(content().bytes(pdfBytes))
        .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"%s\"".formatted(expectedFileName)));
  }

  @Test
  void renderReloadDocumentPage_whenNoInstance_assertNotFound() throws Exception {
    when(documentInstanceService.getDocumentInstanceDtoOrThrow(documentInstanceId))
        .thenThrow(DocumentInstanceNotFoundException.class);

    mockMvc.perform(
            get(ReverseRouter.route(on(ApplicationDocumentActionsController.class).renderReloadDocumentPage(applicationType, applicationId, documentInstanceId)))
                .with(user(regulatorUser))
        )
        .andExpect(status().isNotFound());
  }

  @Test
  void renderReloadDocumentPage_assertOk() throws Exception {
    when(documentInstanceService.getDocumentInstanceDtoOrThrow(documentInstanceId)).thenReturn(documentInstance);

    var companyName = "Test Company Ltd";
    when(documentLinkingService.getApplicationCompanyNameFromDto(documentInstance)).thenReturn(companyName);

    mockMvc.perform(
            get(ReverseRouter.route(on(ApplicationDocumentActionsController.class).renderReloadDocumentPage(applicationType, applicationId, documentInstanceId))).with(user(regulatorUser))
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/application/letter/reloadDocumentInstance"))
        .andExpect(model().attribute("documentTitle", "Test Letter Template"))
        .andExpect(model().attribute("companyName", companyName))
        .andExpect(model().attribute("cancelUrl", ReverseRouter.route(on(ApplicationLetterController.class).renderEditLetterOverview(applicationType, applicationId))));
  }

  @Test
  void reloadDocument_whenNoInstance_assertNotFound() throws Exception {
    when(documentInstanceService.getDocumentInstanceDtoOrThrow(documentInstanceId))
        .thenThrow(DocumentInstanceNotFoundException.class);

    mockMvc.perform(
            post(ReverseRouter.route(on(ApplicationDocumentActionsController.class).reloadDocument(applicationType, applicationId, documentInstanceId, null)))
                .with(user(regulatorUser))
                .with(csrf())
        )
        .andExpect(status().isNotFound());
  }

  @Test
  void reloadDocument_assertRedirected() throws Exception {
    when(documentInstanceService.getDocumentInstanceDtoOrThrow(documentInstanceId)).thenReturn(documentInstance);

    mockMvc.perform(
        post(ReverseRouter.route(on(ApplicationDocumentActionsController.class).reloadDocument(applicationType, applicationId, documentInstanceId, null)))
                     .with(user(regulatorUser))
                     .with(csrf())
        )
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(ApplicationLetterController.class).renderEditLetterOverview(applicationType, applicationId))));

    verify(documentInstanceService).reloadDocumentInstance(documentInstance);
  }
}