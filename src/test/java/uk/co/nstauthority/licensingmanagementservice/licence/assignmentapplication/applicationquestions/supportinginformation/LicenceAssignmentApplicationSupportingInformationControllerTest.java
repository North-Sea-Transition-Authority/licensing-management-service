package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.supportinginformation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.server.ResponseStatusException;
import uk.co.nstauthority.licensingmanagementservice.AbstractControllerTest;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.file.FileControllerHelperService;
import uk.co.nstauthority.licensingmanagementservice.file.FileUploadTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney.LicenceAssignmentApplicationStartJourneyService;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney.LicenceAssignmentApplicationTaskListController;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@ContextConfiguration(classes = {
    LicenceAssignmentApplicationSupportingInformationController.class,
    LicenceAssignmentApplicationSupportingInformationFormValidator.class
})
class LicenceAssignmentApplicationSupportingInformationControllerTest extends AbstractControllerTest {

  private final ServiceUserDetail organisationUser = ServiceUserDetailTestUtil.newBuilder().build();

  private final LicenceAssignmentApplicationDetail detail = new LicenceAssignmentApplicationDetail(UUID.randomUUID());

  @MockitoBean
  private LicenceAssignmentApplicationStartJourneyService licenceAssignmentApplicationStartJourneyService;

  @MockitoBean
  private LicenceAssignmentApplicationSupportingInformationService supportingInformationService;

  @MockitoBean
  private FileControllerHelperService fileControllerHelperService;

  @BeforeEach
  void setUp() {
    detail.setLicenceType(LicenceType.CARBON_STORAGE);
    detail.setStatus(ApplicationStatus.DRAFT);
    when(licenceAssignmentApplicationService.findDetailById(detail.getId())).thenReturn(Optional.of(detail));
  }

  @Test
  void render() throws Exception {
    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(true);
    var form = new LicenceAssignmentApplicationSupportingInformationForm();
    when(supportingInformationService.getForm(detail)).thenReturn(form);
    when(supportingInformationService.hasOperatorChange(detail)).thenReturn(true);
    when(fileControllerHelperService.fileUploadComponentAttributes(
        eq(form.getDocuments()),
        eq(LicenceAssignmentApplicationSupportingInformationController.class),
        any(Function.class),
        any(Function.class)
    )).thenReturn(FileUploadTestUtil.FILE_UPLOAD_COMPONENT_ATTRIBUTES);

    mockMvc.perform(
            get(ReverseRouter.route(on(LicenceAssignmentApplicationSupportingInformationController.class).render(detail)))
                .with(user(organisationUser))
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/assignmentapplication/applicationquestions/supportinginformation/supportingInformation"))
        .andExpect(model().attribute("pageCaption", "Carbon storage"))
        .andExpect(model().attribute("form", form))
        .andExpect(model().attribute("hasOperatorChange", true))
        .andExpect(model().attribute("fileUploadAttributes", FileUploadTestUtil.FILE_UPLOAD_COMPONENT_ATTRIBUTES))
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
            get(ReverseRouter.route(on(LicenceAssignmentApplicationSupportingInformationController.class).render(detail)))
                .with(user(organisationUser))
        )
        .andExpect(status().isNotFound());
  }

  @Test
  void render_whenUserCannotStartApplication_thenForbidden() throws Exception {
    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(false);

    mockMvc.perform(
            get(ReverseRouter.route(on(LicenceAssignmentApplicationSupportingInformationController.class).render(detail)))
                .with(user(organisationUser))
        )
        .andExpect(status().isForbidden());
  }

  @Test
  void save_whenValid_thenSaveAndRedirectToTaskList() throws Exception {
    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(true);
    var formCaptor = ArgumentCaptor.forClass(LicenceAssignmentApplicationSupportingInformationForm.class);

    mockMvc.perform(
            post(ReverseRouter.route(on(LicenceAssignmentApplicationSupportingInformationController.class)
                .save(detail, null, null)))
                .param("hasSupportingDocuments", "false")
                .param("additionalInformation.inputValue", "Some information")
                .with(user(organisationUser))
                .with(csrf())
        )
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(LicenceAssignmentApplicationTaskListController.class)
            .render(detail, null))));

    verify(supportingInformationService).save(eq(detail), formCaptor.capture());
    assertThat(formCaptor.getValue().getHasSupportingDocuments()).isFalse();
    assertThat(formCaptor.getValue().getAdditionalInformation().getInputValue()).isEqualTo("Some information");
  }

  @Test
  void save_whenNotAnswered_thenRenderWithErrorAndDoNotSave() throws Exception {
    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(true);
    when(fileControllerHelperService.fileUploadComponentAttributes(
        eq(List.of()),
        eq(LicenceAssignmentApplicationSupportingInformationController.class),
        any(Function.class),
        any(Function.class)
    )).thenReturn(FileUploadTestUtil.FILE_UPLOAD_COMPONENT_ATTRIBUTES);

    mockMvc.perform(
            post(ReverseRouter.route(on(LicenceAssignmentApplicationSupportingInformationController.class)
                .save(detail, null, null)))
                .with(user(organisationUser))
                .with(csrf())
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/assignmentapplication/applicationquestions/supportinginformation/supportingInformation"))
        .andExpect(model().attributeHasFieldErrorCode(
            "form",
            "hasSupportingDocuments",
            "hasSupportingDocuments.required"
        ));

    verify(supportingInformationService, never()).save(any(), any());
  }

  @Test
  void save_whenDraftCannotBeEdited_thenNotFound() throws Exception {
    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(true);
    doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND))
        .when(licenceAssignmentApplicationStartJourneyService)
        .verifyCanBeEditedOrThrow(detail);

    mockMvc.perform(
            post(ReverseRouter.route(on(LicenceAssignmentApplicationSupportingInformationController.class)
                .save(detail, null, null)))
                .param("hasSupportingDocuments", "false")
                .with(user(organisationUser))
                .with(csrf())
        )
        .andExpect(status().isNotFound());

    verify(supportingInformationService, never()).save(any(), any());
  }

  @Test
  void downloadFile() throws Exception {
    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(true);
    var fileId = UUID.randomUUID();
    var usageCaptor = ArgumentCaptor.forClass(Supplier.class);
    when(fileControllerHelperService.download(eq(fileId), usageCaptor.capture(), any(ServiceUserDetail.class)))
        .thenReturn(ResponseEntity.ok().build());

    mockMvc.perform(
            get(ReverseRouter.route(on(LicenceAssignmentApplicationSupportingInformationController.class)
                .downloadFile(detail, fileId, null)))
                .with(user(organisationUser))
        )
        .andExpect(status().isOk());

    assertThat(usageCaptor.getValue().get())
        .isEqualTo(LicenceAssignmentApplicationSupportingInformationFileUsage.fromApplication(detail));
  }

  @Test
  void downloadFile_whenDraftCannotBeEdited_thenNotFound() throws Exception {
    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(true);
    var fileId = UUID.randomUUID();
    doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND))
        .when(licenceAssignmentApplicationStartJourneyService)
        .verifyCanBeEditedOrThrow(detail);

    mockMvc.perform(
            get(ReverseRouter.route(on(LicenceAssignmentApplicationSupportingInformationController.class)
                .downloadFile(detail, fileId, null)))
                .with(user(organisationUser))
        )
        .andExpect(status().isNotFound());

    verifyNoInteractions(fileControllerHelperService);
  }

  @Test
  void deleteFile() throws Exception {
    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(true);
    var fileId = UUID.randomUUID();
    var usageCaptor = ArgumentCaptor.forClass(Supplier.class);
    when(fileControllerHelperService.delete(eq(fileId), usageCaptor.capture(), any(ServiceUserDetail.class)))
        .thenReturn(ResponseEntity.ok().build());

    mockMvc.perform(
            post(ReverseRouter.route(on(LicenceAssignmentApplicationSupportingInformationController.class)
                .deleteFile(detail, fileId, null)))
                .with(user(organisationUser))
                .with(csrf())
        )
        .andExpect(status().isOk());

    assertThat(usageCaptor.getValue().get())
        .isEqualTo(LicenceAssignmentApplicationSupportingInformationFileUsage.fromApplication(detail));
  }

  @Test
  void deleteFile_whenDraftCannotBeEdited_thenNotFound() throws Exception {
    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(true);
    var fileId = UUID.randomUUID();
    doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND))
        .when(licenceAssignmentApplicationStartJourneyService)
        .verifyCanBeEditedOrThrow(detail);

    mockMvc.perform(
            post(ReverseRouter.route(on(LicenceAssignmentApplicationSupportingInformationController.class)
                .deleteFile(detail, fileId, null)))
                .with(user(organisationUser))
                .with(csrf())
        )
        .andExpect(status().isNotFound());

    verifyNoInteractions(fileControllerHelperService);
  }
}
