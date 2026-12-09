package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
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
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.internalapi.LicenceJson;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@ContextConfiguration(classes = {
    LicenceAssignmentApplicationLicencesRestController.class,
    SearchSelectorService.class
})
class LicenceAssignmentApplicationLicencesRestControllerTest extends AbstractControllerTest {

  private final ServiceUserDetail organisationUser = ServiceUserDetailTestUtil.newBuilder().build();

  private final LicenceAssignmentApplicationDetail detail = new LicenceAssignmentApplicationDetail(UUID.randomUUID());

  @MockitoBean
  private LicenceAssignmentApplicationStartJourneyService licenceAssignmentApplicationStartJourneyService;

  @BeforeEach
  void setUp() {
    detail.setLicenceType(LicenceType.SEAWARD_PRODUCTION);
    detail.setStatus(ApplicationStatus.DRAFT);
    when(industryRoleService.userHasEditorOrSubmitterRole(organisationUser.wuaId())).thenReturn(true);
    when(licenceAssignmentApplicationService.findDetailById(detail.getId())).thenReturn(Optional.of(detail));
  }

  @Test
  void searchLicences_whenDraftCanBeEdited_thenReturnLicences() throws Exception {
    when(licenceAssignmentApplicationStartJourneyService.searchLicences(detail, "P"))
        .thenReturn(List.of(new LicenceJson(1, "P1")));

    mockMvc.perform(
            get(ReverseRouter.route(on(LicenceAssignmentApplicationLicencesRestController.class)
                .searchLicences(detail, "P")))
                .with(user(organisationUser))
        )
        .andExpect(status().isOk())
        .andExpect(content().json("""
            {"results": [{"id": "1", "text": "P1"}]}
            """));
  }

  @Test
  void searchLicences_whenDraftCannotBeEdited_thenNotFound() throws Exception {
    doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND))
        .when(licenceAssignmentApplicationStartJourneyService)
        .verifyDraftCanBeEditedOrThrow(detail);

    mockMvc.perform(
            get(ReverseRouter.route(on(LicenceAssignmentApplicationLicencesRestController.class)
                .searchLicences(detail, "P")))
                .with(user(organisationUser))
        )
        .andExpect(status().isNotFound());
  }

}
