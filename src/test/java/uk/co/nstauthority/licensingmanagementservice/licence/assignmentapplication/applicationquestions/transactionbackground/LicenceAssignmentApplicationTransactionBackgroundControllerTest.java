package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.transactionbackground;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;
import static uk.co.nstauthority.licensingmanagementservice.authentication.TestUserProvider.user;

import java.time.LocalDate;
import java.time.Month;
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
import uk.co.nstauthority.licensingmanagementservice.fds.notificationbanner.NotificationBanner;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney.LicenceAssignmentApplicationStartJourneyService;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney.LicenceAssignmentApplicationTaskListController;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@ContextConfiguration(classes = {
    LicenceAssignmentApplicationTransactionBackgroundController.class,
    LicenceAssignmentApplicationTransactionBackgroundFormValidator.class
})
class LicenceAssignmentApplicationTransactionBackgroundControllerTest extends AbstractControllerTest {

  private final ServiceUserDetail organisationUser = ServiceUserDetailTestUtil.newBuilder().build();

  private final LicenceAssignmentApplicationDetail detail = new LicenceAssignmentApplicationDetail(UUID.randomUUID());

  @MockitoBean
  private LicenceAssignmentApplicationStartJourneyService licenceAssignmentApplicationStartJourneyService;

  @MockitoBean
  private LicenceAssignmentApplicationTransactionBackgroundService transactionBackgroundService;

  @BeforeEach
  void setUp() {
    detail.setLicenceType(LicenceType.SEAWARD_PRODUCTION);
    detail.setStatus(ApplicationStatus.DRAFT);
    when(licenceAssignmentApplicationService.findDetailById(detail.getId())).thenReturn(Optional.of(detail));
  }

  @Test
  void render() throws Exception {
    var form = new LicenceAssignmentApplicationTransactionBackgroundForm();

    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(true);
    when(transactionBackgroundService.getForm(detail)).thenReturn(form);

    mockMvc.perform(
            get(ReverseRouter.route(on(LicenceAssignmentApplicationTransactionBackgroundController.class).render(detail)))
                .with(user(organisationUser))
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/assignmentapplication/applicationquestions/transactionbackground/transactionBackground"))
        .andExpect(model().attribute("pageCaption", LicenceType.SEAWARD_PRODUCTION.getDisplayName()))
        .andExpect(model().attribute("form", form))
        .andExpect(model().attribute(
            "backUrl",
            ReverseRouter.route(on(LicenceAssignmentApplicationTaskListController.class).render(detail, null))
        ));
  }

  @Test
  void render_whenDraftCannotBeEdited_thenNotFound() throws Exception {
    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(true);
    doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND))
        .when(licenceAssignmentApplicationStartJourneyService)
        .verifyCanBeEditedOrThrow(detail);

    mockMvc.perform(
            get(ReverseRouter.route(on(LicenceAssignmentApplicationTransactionBackgroundController.class).render(detail)))
                .with(user(organisationUser))
        )
        .andExpect(status().isNotFound());
  }

  @Test
  void render_whenUserCannotStartApplication_thenForbidden() throws Exception {
    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(false);

    mockMvc.perform(
            get(ReverseRouter.route(on(LicenceAssignmentApplicationTransactionBackgroundController.class).render(detail)))
                .with(user(organisationUser))
        )
        .andExpect(status().isForbidden());
  }

  @Test
  void save_whenValid_thenSaveAndRedirectToTaskList() throws Exception {
    var form = new LicenceAssignmentApplicationTransactionBackgroundForm();
    form.getContractualEffectiveDate().setDate(LocalDate.of(2027, Month.JANUARY, 31));
    form.getAssignmentDescription().setInputValue("Sale of interest");
    form.getRationale().setInputValue("Portfolio change");

    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(true);

    mockMvc.perform(
            post(ReverseRouter.route(on(LicenceAssignmentApplicationTransactionBackgroundController.class)
                .save(detail, null, null, null)))
                .flashAttr("form", form)
                .with(user(organisationUser))
                .with(csrf())
        )
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(LicenceAssignmentApplicationTaskListController.class)
            .render(detail, null))))
        .andExpect(flash().attribute("notificationBanner", NotificationBanner.newSuccessBanner()
            .withHeadingContent("Transaction background and legal arrangements saved")
            .build()));

    verify(transactionBackgroundService).save(detail, form);
  }

  @Test
  void save_whenNotAnswered_thenRenderWithErrorsAndDoNotSave() throws Exception {
    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(true);

    mockMvc.perform(
            post(ReverseRouter.route(on(LicenceAssignmentApplicationTransactionBackgroundController.class)
                .save(detail, null, null, null)))
                .with(user(organisationUser))
                .with(csrf())
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/assignmentapplication/applicationquestions/transactionbackground/transactionBackground"))
        .andExpect(model().attributeHasFieldErrors(
            "form",
            "contractualEffectiveDate.dayInput.inputValue",
            "assignmentDescription.inputValue",
            "rationale.inputValue"
        ));

    verify(transactionBackgroundService, never()).save(any(), any());
  }

  @Test
  void save_whenDraftCannotBeEdited_thenNotFound() throws Exception {
    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(true);
    doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND))
        .when(licenceAssignmentApplicationStartJourneyService)
        .verifyCanBeEditedOrThrow(detail);

    mockMvc.perform(
            post(ReverseRouter.route(on(LicenceAssignmentApplicationTransactionBackgroundController.class)
                .save(detail, null, null, null)))
                .with(user(organisationUser))
                .with(csrf())
        )
        .andExpect(status().isNotFound());

    verify(transactionBackgroundService, never()).save(any(), any());
  }
}
