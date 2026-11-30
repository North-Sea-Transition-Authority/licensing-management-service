package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import uk.co.nstauthority.licensingmanagementservice.AbstractControllerTest;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.SelectApplicationTypeService;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentChangeType;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@ContextConfiguration(classes = {
    LicenceAssignmentApplicationChangesController.class,
    LicenceAssignmentApplicationChangesFormValidator.class
})
class LicenceAssignmentApplicationChangesControllerTest extends AbstractControllerTest {

  private static final LicenceType LICENCE_TYPE = LicenceType.SEAWARD_PRODUCTION;

  private final ServiceUserDetail organisationUser = ServiceUserDetailTestUtil.newBuilder().build();

  private final Licence licence = LicenceTestUtil.builder()
      .withId(1)
      .withLicenceType(LICENCE_TYPE)
      .withLicenceReference("P123")
      .build();

  @MockitoBean
  private SelectApplicationTypeService selectApplicationTypeService;

  @BeforeEach
  void setUp() {
    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(true);
  }

  @Test
  void renderSelectChanges_whenLicenceOfType_thenRenderChangeTypes() throws Exception {
    when(licenceService.findLicenceByIdOrThrow(1)).thenReturn(licence);

    mockMvc.perform(
            get(ReverseRouter.route(on(LicenceAssignmentApplicationChangesController.class)
                .renderSelectChanges(LICENCE_TYPE, licence)))
                .with(user(organisationUser))
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/assignmentapplication/selectChanges"))
        .andExpect(model().attribute("pageCaption", "Seaward production"))
        .andExpect(model().attribute("licenceReference", "P123"))
        .andExpect(model().attribute("changeTypeOptions", LicenceAssignmentChangeType.getOptions(LICENCE_TYPE)))
        .andExpect(model().attribute(
            "backUrl",
            ReverseRouter.route(on(LicenceAssignmentApplicationLicencesController.class).render(LICENCE_TYPE))
        ));
  }

  @Test
  void renderSelectChanges_whenLicenceNotOfType_thenNotFound() throws Exception {
    var landwardLicence = LicenceTestUtil.builder()
        .withId(2)
        .withLicenceType(LicenceType.LANDWARD_PRODUCTION)
        .build();
    when(licenceService.findLicenceByIdOrThrow(2)).thenReturn(landwardLicence);

    mockMvc.perform(
            get(ReverseRouter.route(on(LicenceAssignmentApplicationChangesController.class)
                .renderSelectChanges(LICENCE_TYPE, landwardLicence)))
                .with(user(organisationUser))
        )
        .andExpect(status().isNotFound());
  }

  @Test
  void selectChanges_whenChangeTypesSelected_thenRedirectToChanges() throws Exception {
    when(licenceService.findLicenceByIdOrThrow(1)).thenReturn(licence);

    mockMvc.perform(
            post(ReverseRouter.route(on(LicenceAssignmentApplicationChangesController.class)
                .selectChanges(LICENCE_TYPE, licence, null, null)))
                .param("changeTypes", "LICENSEE", "FIELD_OPERATOR")
                .with(user(organisationUser))
                .with(csrf())
        )
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(LicenceAssignmentApplicationChangesController.class)
            .renderSelectChanges(LICENCE_TYPE, licence))));
  }

  @Test
  void selectChanges_whenNoChangeTypesSelected_thenRenderWithError() throws Exception {
    when(licenceService.findLicenceByIdOrThrow(1)).thenReturn(licence);

    mockMvc.perform(
            post(ReverseRouter.route(on(LicenceAssignmentApplicationChangesController.class)
                .selectChanges(LICENCE_TYPE, licence, null, null)))
                .with(user(organisationUser))
                .with(csrf())
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/assignmentapplication/selectChanges"))
        .andExpect(model().attributeHasFieldErrorCode("form", "changeTypes", "changeTypes.required"));
  }
}
