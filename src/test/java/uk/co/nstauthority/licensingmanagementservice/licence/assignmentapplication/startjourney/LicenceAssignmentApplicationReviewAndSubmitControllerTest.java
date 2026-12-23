package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;
import static uk.co.nstauthority.licensingmanagementservice.authentication.TestUserProvider.user;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.server.ResponseStatusException;
import uk.co.nstauthority.licensingmanagementservice.AbstractControllerTest;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.feedback.FeedbackController;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplication;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCard;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryDataView;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryItem;
import uk.co.nstauthority.licensingmanagementservice.summary.SummarySection;
import uk.co.nstauthority.licensingmanagementservice.workarea.WorkAreaController;

@ContextConfiguration(classes = LicenceAssignmentApplicationReviewAndSubmitController.class)
class LicenceAssignmentApplicationReviewAndSubmitControllerTest extends AbstractControllerTest {

  private final ServiceUserDetail organisationUser = ServiceUserDetailTestUtil.newBuilder().build();

  private final LicenceAssignmentApplicationDetail detail = new LicenceAssignmentApplicationDetail(UUID.randomUUID());

  @MockitoBean
  private LicenceAssignmentApplicationStartJourneyService licenceAssignmentApplicationStartJourneyService;

  @MockitoBean
  private LicenceAssignmentApplicationSummarySectionService licenceAssignmentApplicationSummarySectionService;

  @BeforeEach
  void setUp() {
    detail.setLicenceType(LicenceType.SEAWARD_PRODUCTION);
    detail.setStatus(ApplicationStatus.DRAFT);
    when(licenceAssignmentApplicationService.findDetailById(detail.getId())).thenReturn(Optional.of(detail));
  }

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  void render_whenDraftAndUserCanEdit_thenReviewPageRendered(boolean userCanSubmit) throws Exception {
    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(true);
    when(licenceAssignmentApplicationStartJourneyService.userCanSubmit(detail, organisationUser))
        .thenReturn(userCanSubmit);
    var summarySections = List.of(new SummarySection(10, List.of(SummaryItem.withCard(
        "Application details",
        SummaryCard.simpleSummaryCard(SummaryDataView.newStringKeyValue("Your reference", "REF"))
    ))));
    when(licenceAssignmentApplicationSummarySectionService.getSummarySections(detail, organisationUser))
        .thenReturn(summarySections);
    var taskListUrl = ReverseRouter.route(on(LicenceAssignmentApplicationTaskListController.class).render(detail, null));

    mockMvc.perform(
            get(ReverseRouter.route(on(LicenceAssignmentApplicationReviewAndSubmitController.class).render(detail, null)))
                .with(user(organisationUser))
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/assignmentapplication/reviewAndSubmit"))
        .andExpect(model().attribute("pageCaption", "Seaward production"))
        .andExpect(model().attribute("taskListUrl", taskListUrl))
        .andExpect(model().attribute("summarySections", summarySections))
        .andExpect(model().attribute("userCanSubmit", userCanSubmit));
  }

  @Test
  void render_whenApplicationCannotBeEdited_thenForbidden() throws Exception {
    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(true);
    doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN))
        .when(licenceAssignmentApplicationStartJourneyService)
        .verifyCanBeEditedOrThrow(detail);

    mockMvc.perform(
            get(ReverseRouter.route(on(LicenceAssignmentApplicationReviewAndSubmitController.class).render(detail, null)))
                .with(user(organisationUser))
        )
        .andExpect(status().isForbidden());
  }

  @Test
  void render_whenUserCannotStartApplication_thenForbidden() throws Exception {
    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(false);

    mockMvc.perform(
            get(ReverseRouter.route(on(LicenceAssignmentApplicationReviewAndSubmitController.class).render(detail, null)))
                .with(user(organisationUser))
        )
        .andExpect(status().isForbidden());
  }

  @Test
  void submit_whenUserCanSubmit_thenSubmittedAndConfirmationShown() throws Exception {
    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(true);
    var application = new LicenceAssignmentApplication();
    application.setApplicationReference("LAA/2026/1");
    when(licenceAssignmentApplicationService.submit(detail, organisationUser)).thenReturn(application);

    mockMvc.perform(
            post(ReverseRouter.route(on(LicenceAssignmentApplicationReviewAndSubmitController.class).submit(detail, null)))
                .with(user(organisationUser))
                .with(csrf())
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/application/submissionConfirmation"))
        .andExpect(model().attribute("feedbackUrl", ReverseRouter.route(on(FeedbackController.class).getFeedback(null))))
        .andExpect(model().attribute(
            "workAreaUrl",
            ReverseRouter.route(on(WorkAreaController.class).getWorkArea(null, null))
        ))
        .andExpect(model().attribute("applicationReference", "LAA/2026/1"));
  }

  @Test
  void submit_whenUserCannotSubmit_thenForbidden() throws Exception {
    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(true);
    doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "user cannot submit"))
        .when(licenceAssignmentApplicationStartJourneyService)
        .verifyCanBeSubmittedOrThrow(detail, organisationUser);

    mockMvc.perform(
            post(ReverseRouter.route(on(LicenceAssignmentApplicationReviewAndSubmitController.class).submit(detail, null)))
                .with(user(organisationUser))
                .with(csrf())
        )
        .andExpect(status().isForbidden())
        .andExpect(status().reason("user cannot submit"));

    verify(licenceAssignmentApplicationService, never()).submit(detail, organisationUser);
  }

  @Test
  void submit_whenApplicationCannotBeEdited_thenForbidden() throws Exception {
    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(true);
    doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "application cannot be edited"))
        .when(licenceAssignmentApplicationStartJourneyService)
        .verifyCanBeEditedOrThrow(detail);

    mockMvc.perform(
            post(ReverseRouter.route(on(LicenceAssignmentApplicationReviewAndSubmitController.class).submit(detail, null)))
                .with(user(organisationUser))
                .with(csrf())
        )
        .andExpect(status().isForbidden())
        .andExpect(status().reason("application cannot be edited"));

    verify(licenceAssignmentApplicationService, never()).submit(detail, organisationUser);
  }

  @Test
  void submit_whenUserCannotStartApplication_thenForbidden() throws Exception {
    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(false);

    mockMvc.perform(
            post(ReverseRouter.route(on(LicenceAssignmentApplicationReviewAndSubmitController.class).submit(detail, null)))
                .with(user(organisationUser))
                .with(csrf())
        )
        .andExpect(status().isForbidden())
        .andExpect(status().reason(
            "wuaId %s does not have permission to create application".formatted(organisationUser.wuaId())
        ));

    verify(licenceAssignmentApplicationService, never()).submit(detail, organisationUser);
  }
}
