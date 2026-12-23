package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

import static org.hamcrest.Matchers.samePropertyValuesAs;
import static org.mockito.Mockito.verify;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.server.ResponseStatusException;
import uk.co.nstauthority.licensingmanagementservice.AbstractControllerTest;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationLicence;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.AddPositionChangeType;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@ContextConfiguration(classes = {
    LicenceAssignmentApplicationChangesController.class,
    LicenceAssignmentApplicationChangesFormValidator.class
})
class LicenceAssignmentApplicationChangesControllerTest extends AbstractControllerTest {

  private static final LicenceType LICENCE_TYPE = LicenceType.SEAWARD_PRODUCTION;

  private final ServiceUserDetail organisationUser = ServiceUserDetailTestUtil.newBuilder().build();

  private final LicenceAssignmentApplicationDetail detail = new LicenceAssignmentApplicationDetail(UUID.randomUUID());

  private final Licence licence = LicenceTestUtil.builder()
      .withId(1)
      .withLicenceType(LICENCE_TYPE)
      .withLicenceReference("P123")
      .build();

  private final LicenceAssignmentApplicationLicence applicationLicence = new LicenceAssignmentApplicationLicence();

  @MockitoBean
  private LicenceAssignmentApplicationStartJourneyService licenceAssignmentApplicationStartJourneyService;

  @BeforeEach
  void setUp() {
    detail.setLicenceType(LICENCE_TYPE);
    detail.setStatus(ApplicationStatus.DRAFT);
    applicationLicence.setLicence(licence);
    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(true);
    when(licenceAssignmentApplicationService.findDetailById(detail.getId())).thenReturn(Optional.of(detail));
    when(licenceService.findLicenceByIdOrThrow(1)).thenReturn(licence);
  }

  @Test
  void renderSelectChanges_whenChangeTypesSaved_thenTheyAreTicked() throws Exception {
    when(licenceAssignmentApplicationStartJourneyService.getApplicationLicence(detail, licence))
        .thenReturn(applicationLicence);
    when(licenceAssignmentApplicationService.getChangeTypesForLicence(applicationLicence))
        .thenReturn(List.of(AddPositionChangeType.LICENSEE, AddPositionChangeType.ADMINISTRATOR));
    var expectedForm = new LicenceAssignmentApplicationChangesForm();
    expectedForm.setChangeTypes(List.of("LICENSEE", "ADMINISTRATOR"));

    mockMvc.perform(
            get(ReverseRouter.route(on(LicenceAssignmentApplicationChangesController.class)
                .renderSelectChanges(detail, licence)))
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
            ReverseRouter.route(on(LicenceAssignmentApplicationTaskListController.class).render(detail, null))
        ));
  }

  @Test
  void renderSelectChanges_whenLicenceNotOnApplication_thenNotFound() throws Exception {
    when(licenceAssignmentApplicationStartJourneyService.getApplicationLicence(detail, licence))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

    mockMvc.perform(
            get(ReverseRouter.route(on(LicenceAssignmentApplicationChangesController.class)
                .renderSelectChanges(detail, licence)))
                .with(user(organisationUser))
        )
        .andExpect(status().isNotFound());
  }

  @Test
  void selectChanges_whenChangeTypesSelected_thenSaveAndRedirectToTaskList() throws Exception {
    when(licenceAssignmentApplicationStartJourneyService.getApplicationLicence(detail, licence))
        .thenReturn(applicationLicence);

    mockMvc.perform(
            post(ReverseRouter.route(on(LicenceAssignmentApplicationChangesController.class)
                .selectChanges(detail, licence, null, null)))
                .param("changeTypes", "LICENSEE", "FIELD_OPERATOR")
                .with(user(organisationUser))
                .with(csrf())
        )
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(LicenceAssignmentApplicationTaskListController.class)
            .render(detail, null))));

    verify(licenceAssignmentApplicationService).setChangeTypes(
        applicationLicence,
        List.of(AddPositionChangeType.LICENSEE, AddPositionChangeType.FIELD_OPERATOR)
    );
  }

  @Test
  void selectChanges_whenNoChangeTypesSelected_thenRenderWithError() throws Exception {
    when(licenceAssignmentApplicationStartJourneyService.getApplicationLicence(detail, licence))
        .thenReturn(applicationLicence);

    mockMvc.perform(
            post(ReverseRouter.route(on(LicenceAssignmentApplicationChangesController.class)
                .selectChanges(detail, licence, null, null)))
                .with(user(organisationUser))
                .with(csrf())
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/assignmentapplication/selectChanges"))
        .andExpect(model().attributeHasFieldErrorCode("form", "changeTypes", "changeTypes.required"));
  }
}
