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
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.server.ResponseStatusException;
import uk.co.nstauthority.licensingmanagementservice.AbstractControllerTest;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.SelectApplicationTypeService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.AddPositionChangeType;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.tasklist.TaskListSection;

@ContextConfiguration(classes = LicenceAssignmentApplicationTaskListController.class)
class LicenceAssignmentApplicationTaskListControllerTest extends AbstractControllerTest {

  private static final LicenceType LICENCE_TYPE = LicenceType.SEAWARD_PRODUCTION;

  private final ServiceUserDetail organisationUser = ServiceUserDetailTestUtil.newBuilder().build();

  @MockitoBean
  private SelectApplicationTypeService selectApplicationTypeService;

  @MockitoBean
  private LicenceAssignmentApplicationTaskListService licenceAssignmentApplicationTaskListService;

  @Test
  void render() throws Exception {
    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(true);
    var sections = List.of(new TaskListSection("Tailor your application", 10, List.of()));
    when(licenceAssignmentApplicationTaskListService.getSections(
        LICENCE_TYPE,
        List.of(1),
        List.of(new DeclaredChange(1, AddPositionChangeType.LICENSEE)),
        organisationUser
    )).thenReturn(sections);

    mockMvc.perform(
            get(ReverseRouter.route(on(LicenceAssignmentApplicationTaskListController.class)
                .render(LICENCE_TYPE, List.of(1), List.of("1:LICENSEE", "not-a-change"), null)))
                .with(user(organisationUser))
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/assignmentapplication/taskList"))
        .andExpect(model().attribute("pageCaption", "Seaward production"))
        .andExpect(model().attribute("taskListSections", sections));
  }

  @Test
  void render_whenLicenceAssignmentNotAvailableForLicenceType_thenNotFound() throws Exception {
    var licenceType = LicenceType.GAS_STORAGE;
    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(true);
    doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND))
        .when(selectApplicationTypeService)
        .verifyApplicationTypeCanBeStarted(licenceType, ApplicationType.LICENCE_ASSIGNMENT_APPLICATION);

    mockMvc.perform(
            get(ReverseRouter.route(on(LicenceAssignmentApplicationTaskListController.class)
                .render(licenceType, List.of(), List.of(), null)))
                .with(user(organisationUser))
        )
        .andExpect(status().isNotFound());
  }

  @Test
  void render_whenUserCannotStartApplication_thenForbidden() throws Exception {
    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(false);

    mockMvc.perform(
            get(ReverseRouter.route(on(LicenceAssignmentApplicationTaskListController.class)
                .render(LICENCE_TYPE, List.of(), List.of(), null)))
                .with(user(organisationUser))
        )
        .andExpect(status().isForbidden());
  }

  @Test
  void renderNotAvailable() throws Exception {
    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(true);
    var licenceIds = List.of(1);
    var changes = List.of("1:LICENSEE");

    mockMvc.perform(
            get(ReverseRouter.route(on(LicenceAssignmentApplicationTaskListController.class)
                .renderNotAvailable(LICENCE_TYPE, "Licensee", licenceIds, changes)))
                .with(user(organisationUser))
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/assignmentapplication/notAvailable"))
        .andExpect(model().attribute("pageCaption", "Seaward production"))
        .andExpect(model().attribute("section", "Licensee"))
        .andExpect(model().attribute(
            "backUrl",
            ReverseRouter.route(on(LicenceAssignmentApplicationTaskListController.class)
                .render(LICENCE_TYPE, licenceIds, changes, null))
        ));
  }
}
