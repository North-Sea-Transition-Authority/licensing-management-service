package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.server.ResponseStatusException;
import uk.co.nstauthority.licensingmanagementservice.AbstractControllerTest;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCard;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryDataView;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryItem;
import uk.co.nstauthority.licensingmanagementservice.summary.SummarySection;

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

  @Test
  void render_whenDraftAndUserCanEdit_thenReviewPageRendered() throws Exception {
    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(true);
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
        .andExpect(model().attribute("summarySections", summarySections));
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
}
