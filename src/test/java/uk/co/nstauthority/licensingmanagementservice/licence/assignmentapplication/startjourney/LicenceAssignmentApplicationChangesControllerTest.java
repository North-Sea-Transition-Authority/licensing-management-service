package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

import static org.hamcrest.Matchers.samePropertyValuesAs;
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
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.AddPositionChangeType;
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
  void renderSelectChanges_whenLicenceOfType_thenRenderChangeTypesSelectedForLicence() throws Exception {
    when(licenceService.findLicenceByIdOrThrow(1)).thenReturn(licence);
    var licenceIds = List.of(1, 2);
    var changes = List.of("1:LICENSEE", "2:FIELD_OPERATOR", "1:ADMINISTRATOR");
    var expectedForm = new LicenceAssignmentApplicationChangesForm();
    expectedForm.setChangeTypes(List.of("LICENSEE", "ADMINISTRATOR"));

    mockMvc.perform(
            get(ReverseRouter.route(on(LicenceAssignmentApplicationChangesController.class)
                .renderSelectChanges(LICENCE_TYPE, licence, licenceIds, changes)))
                .with(user(organisationUser))
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/assignmentapplication/selectChanges"))
        .andExpect(model().attribute("pageCaption", "Seaward production"))
        .andExpect(model().attribute("licenceReference", "P123"))
        .andExpect(model().attribute("form", samePropertyValuesAs(expectedForm)))
        .andExpect(model().attribute("changeTypeOptions", AddPositionChangeType.getAssignmentOptions(LICENCE_TYPE)))
        .andExpect(model().attribute(
            "backUrl",
            ReverseRouter.route(on(LicenceAssignmentApplicationTaskListController.class)
                .render(LICENCE_TYPE, licenceIds, changes, null))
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
                .renderSelectChanges(LICENCE_TYPE, landwardLicence, List.of(), List.of())))
                .with(user(organisationUser))
        )
        .andExpect(status().isNotFound());
  }

  @Test
  void selectChanges_whenChangeTypesSelected_thenRedirectToTaskListWithLicenceChangesReplaced() throws Exception {
    when(licenceService.findLicenceByIdOrThrow(1)).thenReturn(licence);

    mockMvc.perform(
            post(ReverseRouter.route(on(LicenceAssignmentApplicationChangesController.class)
                .selectChanges(LICENCE_TYPE, licence, List.of(1, 2), List.of("1:ADMINISTRATOR", "2:LICENSEE"),
                    null, null)))
                .param("changeTypes", "LICENSEE", "FIELD_OPERATOR")
                .with(user(organisationUser))
                .with(csrf())
        )
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(
            "/licences/start-application/seaward-production/licence-assignment-application/task-list"
                + "?licenceIds=1&licenceIds=2&changes=2:LICENSEE&changes=1:LICENSEE&changes=1:FIELD_OPERATOR"
        ));
  }

  @Test
  void selectChanges_whenNoChangeTypesSelected_thenRenderWithError() throws Exception {
    when(licenceService.findLicenceByIdOrThrow(1)).thenReturn(licence);

    mockMvc.perform(
            post(ReverseRouter.route(on(LicenceAssignmentApplicationChangesController.class)
                .selectChanges(LICENCE_TYPE, licence, List.of(), List.of(), null, null)))
                .with(user(organisationUser))
                .with(csrf())
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/assignmentapplication/selectChanges"))
        .andExpect(model().attributeHasFieldErrorCode("form", "changeTypes", "changeTypes.required"));
  }
}
