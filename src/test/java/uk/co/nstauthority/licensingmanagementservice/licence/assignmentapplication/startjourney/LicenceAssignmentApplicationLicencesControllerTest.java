package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

import static org.hamcrest.Matchers.samePropertyValuesAs;
import static org.mockito.Mockito.doThrow;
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
import uk.co.nstauthority.licensingmanagementservice.fds.searchselector.SearchSelectorService;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationLicence;
import uk.co.nstauthority.licensingmanagementservice.licence.internalapi.LicenceInternalApiRestController;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@ContextConfiguration(classes = {
    LicenceAssignmentApplicationLicencesController.class,
    LicenceAssignmentApplicationLicencesFormValidator.class
})
class LicenceAssignmentApplicationLicencesControllerTest extends AbstractControllerTest {

  private static final LicenceType LICENCE_TYPE = LicenceType.SEAWARD_PRODUCTION;

  private final ServiceUserDetail organisationUser = ServiceUserDetailTestUtil.newBuilder().build();

  private final LicenceAssignmentApplicationDetail detail = new LicenceAssignmentApplicationDetail(UUID.randomUUID());

  private final Licence licence = LicenceTestUtil.builder()
      .withId(1)
      .withLicenceType(LICENCE_TYPE)
      .withLicenceReference("P1")
      .build();

  @MockitoBean
  private LicenceAssignmentApplicationStartJourneyService licenceAssignmentApplicationStartJourneyService;

  @BeforeEach
  void setUp() {
    detail.setLicenceType(LICENCE_TYPE);
    detail.setStatus(ApplicationStatus.DRAFT);
    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(true);
    when(licenceAssignmentApplicationService.findDetailById(detail.getId())).thenReturn(Optional.of(detail));
  }

  @Test
  void render_whenLicencesSaved_thenRenderThemAsAdded() throws Exception {
    var applicationLicence = new LicenceAssignmentApplicationLicence();
    applicationLicence.setLicence(licence);
    when(licenceAssignmentApplicationService.getLicences(detail)).thenReturn(List.of(applicationLicence));
    var expectedForm = new LicenceAssignmentApplicationLicencesForm();
    expectedForm.setLicenceIds(List.of(1));

    mockMvc.perform(
            get(ReverseRouter.route(on(LicenceAssignmentApplicationLicencesController.class).render(detail)))
                .with(user(organisationUser))
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/assignmentapplication/selectLicences"))
        .andExpect(model().attribute("pageCaption", "Seaward production"))
        .andExpect(model().attribute("form", samePropertyValuesAs(expectedForm, "licenceSelector")))
        .andExpect(model().attribute("addedLicences", List.of(AddedLicence.from(licence))))
        .andExpect(model().attribute(
            "licenceSearchUrl",
            SearchSelectorService.route(on(LicenceInternalApiRestController.class)
                .searchLicencesByReferenceAndType(LICENCE_TYPE.getUrlSlug(), null))
        ))
        .andExpect(model().attribute(
            "backUrl",
            ReverseRouter.route(on(LicenceAssignmentApplicationTaskListController.class).render(detail, null))
        ));
  }

  @Test
  void render_whenDraftCannotBeEdited_thenNotFound() throws Exception {
    doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND))
        .when(licenceAssignmentApplicationStartJourneyService)
        .verifyDraftCanBeEditedOrThrow(detail);

    mockMvc.perform(
            get(ReverseRouter.route(on(LicenceAssignmentApplicationLicencesController.class).render(detail)))
                .with(user(organisationUser))
        )
        .andExpect(status().isNotFound());
  }

  @Test
  void submit_whenLicenceOfTypeAdded_thenSaveLicencesAndRedirectToTaskList() throws Exception {
    when(licenceAssignmentApplicationStartJourneyService.getLicencesOfType(List.of(1), LICENCE_TYPE))
        .thenReturn(List.of(licence));

    mockMvc.perform(
            post(ReverseRouter.route(on(LicenceAssignmentApplicationLicencesController.class)
                .submit(detail, null, null)))
                .param("licenceIds", "1")
                .with(user(organisationUser))
                .with(csrf())
        )
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(LicenceAssignmentApplicationTaskListController.class)
            .render(detail, null))));

    verify(licenceAssignmentApplicationService).setLicences(detail, List.of(licence));
  }

  @Test
  void submit_whenNoLicenceOfTypeAdded_thenRenderWithError() throws Exception {
    when(licenceAssignmentApplicationStartJourneyService.getLicencesOfType(List.of(1), LICENCE_TYPE))
        .thenReturn(List.of());

    mockMvc.perform(
            post(ReverseRouter.route(on(LicenceAssignmentApplicationLicencesController.class)
                .submit(detail, null, null)))
                .param("licenceIds", "1")
                .with(user(organisationUser))
                .with(csrf())
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/assignmentapplication/selectLicences"))
        .andExpect(model().attributeHasFieldErrorCode("form", "licenceSelector", "licenceSelector.required"))
        .andExpect(model().attribute("addedLicences", List.of()));
  }

  @Test
  void submit_whenLicenceIdOutOfIntegerRange_thenRenderWithError() throws Exception {
    mockMvc.perform(
            post(ReverseRouter.route(on(LicenceAssignmentApplicationLicencesController.class)
                .submit(detail, null, null)))
                .param("licenceIds", "2147483648")
                .with(user(organisationUser))
                .with(csrf())
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/assignmentapplication/selectLicences"))
        .andExpect(model().attributeHasFieldErrorCode("form", "licenceIds", "typeMismatch"));
  }
}
