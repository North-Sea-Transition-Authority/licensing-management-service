package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.assignmentdetails;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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

import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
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
    LicenceAssignmentApplicationAssignmentDetailsController.class,
    LicenceAssignmentApplicationAssignmentDetailsFormValidator.class
})
class LicenceAssignmentApplicationAssignmentDetailsControllerTest extends AbstractControllerTest {

  private final ServiceUserDetail organisationUser = ServiceUserDetailTestUtil.newBuilder().build();

  private final LicenceAssignmentApplicationDetail detail = new LicenceAssignmentApplicationDetail(UUID.randomUUID());

  @MockitoBean
  private LicenceAssignmentApplicationStartJourneyService licenceAssignmentApplicationStartJourneyService;

  @MockitoBean
  private LicenceAssignmentApplicationAssignmentDetailsService assignmentDetailsService;

  @BeforeEach
  void setUp() {
    detail.setLicenceType(LicenceType.SEAWARD_PRODUCTION);
    detail.setStatus(ApplicationStatus.DRAFT);
    when(licenceAssignmentApplicationService.findDetailById(detail.getId())).thenReturn(Optional.of(detail));
  }

  @Test
  void render() throws Exception {
    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(true);
    when(assignmentDetailsService.counterpartyDeedApplies(detail)).thenReturn(true);
    detail.setRetainedInterest("Retained interest");

    var result = mockMvc.perform(
            get(ReverseRouter.route(on(LicenceAssignmentApplicationAssignmentDetailsController.class).render(detail)))
                .with(user(organisationUser))
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/assignmentapplication/applicationquestions/assignmentdetails/assignmentDetails"))
        .andExpect(model().attribute("pageCaption", "Seaward production"))
        .andExpect(model().attribute("counterpartyDeedApplies", true))
        .andExpect(model().attribute(
            "backUrl",
            ReverseRouter.route(on(LicenceAssignmentApplicationTaskListController.class).render(detail, null))
        ))
        .andReturn();

    var expectedForm = new LicenceAssignmentApplicationAssignmentDetailsForm();
    expectedForm.getRetainedInterest().setInputValue("Retained interest");
    assertThat(result.getModelAndView().getModel().get("form")).usingRecursiveComparison().isEqualTo(expectedForm);
  }

  @Test
  void render_whenDraftCannotBeEdited_thenNotFound() throws Exception {
    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(true);
    doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND))
        .when(licenceAssignmentApplicationStartJourneyService)
        .verifyCanBeEditedOrThrow(detail);

    mockMvc.perform(
            get(ReverseRouter.route(on(LicenceAssignmentApplicationAssignmentDetailsController.class).render(detail)))
                .with(user(organisationUser))
        )
        .andExpect(status().isNotFound());
  }

  @Test
  void render_whenUserCannotStartApplication_thenForbidden() throws Exception {
    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(false);

    mockMvc.perform(
            get(ReverseRouter.route(on(LicenceAssignmentApplicationAssignmentDetailsController.class).render(detail)))
                .with(user(organisationUser))
        )
        .andExpect(status().isForbidden())
        .andExpect(status().reason(
            "wuaId %s does not have permission to create application".formatted(organisationUser.wuaId())
        ));
  }

  @Test
  void save_whenValid_thenSaveAndRedirectToTaskList() throws Exception {
    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(true);
    when(assignmentDetailsService.counterpartyDeedApplies(detail)).thenReturn(true);
    var formCaptor = ArgumentCaptor.forClass(LicenceAssignmentApplicationAssignmentDetailsForm.class);

    mockMvc.perform(
            post(ReverseRouter.route(on(LicenceAssignmentApplicationAssignmentDetailsController.class)
                .save(detail, null, null, null)))
                .param("retainedInterest.inputValue", "Retained interest")
                .param("masterDeedUsed", "false")
                .param("counterpartyDeed", "true")
                .param("controllingInterestVotingArrangements.inputValue", "Voting arrangements")
                .param("bareBeneficiaries.inputValue", "Bare beneficiaries")
                .param("preEmptionAgreements", "true")
                .param("preEmptionRightsInvokable", "true")
                .param("preEmptionLatestDate.dayInput.inputValue", "31")
                .param("preEmptionLatestDate.monthInput.inputValue", "1")
                .param("preEmptionLatestDate.yearInput.inputValue", "2027")
                .param("hasSuspendedWells", "true")
                .param("suspendedWells.inputValue", "Suspended wells")
                .param("hasPipelineChanges", "true")
                .param("pipelineReferences.inputValue", "PWA references")
                .param("thirdPartyApprovalsObtained", "false")
                .param("outstandingApprovals.inputValue", "Outstanding approvals")
                .with(user(organisationUser))
                .with(csrf())
        )
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(LicenceAssignmentApplicationTaskListController.class)
            .render(detail, null))))
        .andExpect(flash().attribute("notificationBanner", NotificationBanner.newSuccessBanner()
            .withHeadingContent("Assignment details saved")
            .build()));

    verify(assignmentDetailsService).save(eq(detail), formCaptor.capture());
    var expectedForm = new LicenceAssignmentApplicationAssignmentDetailsForm();
    expectedForm.getRetainedInterest().setInputValue("Retained interest");
    expectedForm.setMasterDeedUsed(false);
    expectedForm.setCounterpartyDeed(true);
    expectedForm.getControllingInterestVotingArrangements().setInputValue("Voting arrangements");
    expectedForm.getBareBeneficiaries().setInputValue("Bare beneficiaries");
    expectedForm.setPreEmptionAgreements(true);
    expectedForm.setPreEmptionRightsInvokable(true);
    expectedForm.getPreEmptionLatestDate().getDayInput().setInputValue("31");
    expectedForm.getPreEmptionLatestDate().getMonthInput().setInputValue("1");
    expectedForm.getPreEmptionLatestDate().getYearInput().setInputValue("2027");
    expectedForm.setHasSuspendedWells(true);
    expectedForm.getSuspendedWells().setInputValue("Suspended wells");
    expectedForm.setHasPipelineChanges(true);
    expectedForm.getPipelineReferences().setInputValue("PWA references");
    expectedForm.setThirdPartyApprovalsObtained(false);
    expectedForm.getOutstandingApprovals().setInputValue("Outstanding approvals");
    assertThat(formCaptor.getValue()).usingRecursiveComparison().isEqualTo(expectedForm);
  }

  @Test
  void save_whenCounterpartyDeedAskedAndNotAnswered_thenRenderWithErrorAndDoNotSave() throws Exception {
    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(true);
    when(assignmentDetailsService.counterpartyDeedApplies(detail)).thenReturn(true);

    var result = mockMvc.perform(
            post(ReverseRouter.route(on(LicenceAssignmentApplicationAssignmentDetailsController.class)
                .save(detail, null, null, null)))
                .param("retainedInterest.inputValue", "Retained interest")
                .param("masterDeedUsed", "false")
                .param("controllingInterestVotingArrangements.inputValue", "Voting arrangements")
                .param("bareBeneficiaries.inputValue", "Bare beneficiaries")
                .with(user(organisationUser))
                .with(csrf())
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/assignmentapplication/applicationquestions/assignmentdetails/assignmentDetails"))
        .andExpect(model().attribute("pageCaption", "Seaward production"))
        .andExpect(model().attribute("counterpartyDeedApplies", true))
        .andExpect(model().attribute(
            "backUrl",
            ReverseRouter.route(on(LicenceAssignmentApplicationTaskListController.class).render(detail, null))
        ))
        .andExpect(model().attributeHasFieldErrorCode("form", "counterpartyDeed", "counterpartyDeed.required"))
        .andReturn();

    var expectedForm = new LicenceAssignmentApplicationAssignmentDetailsForm();
    expectedForm.getRetainedInterest().setInputValue("Retained interest");
    expectedForm.setMasterDeedUsed(false);
    expectedForm.getControllingInterestVotingArrangements().setInputValue("Voting arrangements");
    expectedForm.getBareBeneficiaries().setInputValue("Bare beneficiaries");
    assertThat(result.getModelAndView().getModel().get("form")).usingRecursiveComparison().isEqualTo(expectedForm);
    verify(assignmentDetailsService, never()).save(any(), any());
  }

  @Test
  void save_whenNotAnswered_thenRenderWithErrorsAndDoNotSave() throws Exception {
    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(true);
    when(assignmentDetailsService.counterpartyDeedApplies(detail)).thenReturn(false);

    var result = mockMvc.perform(
            post(ReverseRouter.route(on(LicenceAssignmentApplicationAssignmentDetailsController.class)
                .save(detail, null, null, null)))
                .with(user(organisationUser))
                .with(csrf())
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/assignmentapplication/applicationquestions/assignmentdetails/assignmentDetails"))
        .andExpect(model().attribute("pageCaption", "Seaward production"))
        .andExpect(model().attribute("counterpartyDeedApplies", false))
        .andExpect(model().attribute(
            "backUrl",
            ReverseRouter.route(on(LicenceAssignmentApplicationTaskListController.class).render(detail, null))
        ))
        .andExpect(model().attributeHasFieldErrors(
            "form",
            "retainedInterest.inputValue",
            "masterDeedUsed",
            "controllingInterestVotingArrangements.inputValue",
            "bareBeneficiaries.inputValue",
            "preEmptionAgreements",
            "hasSuspendedWells",
            "hasPipelineChanges",
            "thirdPartyApprovalsObtained"
        ))
        .andReturn();

    assertThat(result.getModelAndView().getModel().get("form"))
        .usingRecursiveComparison()
        .isEqualTo(new LicenceAssignmentApplicationAssignmentDetailsForm());
    verify(assignmentDetailsService, never()).save(any(), any());
  }

  @Test
  void save_whenDraftCannotBeEdited_thenNotFound() throws Exception {
    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(true);
    doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND))
        .when(licenceAssignmentApplicationStartJourneyService)
        .verifyCanBeEditedOrThrow(detail);

    mockMvc.perform(
            post(ReverseRouter.route(on(LicenceAssignmentApplicationAssignmentDetailsController.class)
                .save(detail, null, null, null)))
                .param("masterDeedUsed", "true")
                .with(user(organisationUser))
                .with(csrf())
        )
        .andExpect(status().isNotFound());

    verify(assignmentDetailsService, never()).save(any(), any());
  }
}
