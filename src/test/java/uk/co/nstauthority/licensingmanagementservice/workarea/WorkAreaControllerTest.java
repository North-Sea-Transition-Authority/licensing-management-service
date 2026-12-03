package uk.co.nstauthority.licensingmanagementservice.workarea;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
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
import static uk.co.nstauthority.licensingmanagementservice.util.RedirectedToLoginUrlMatcher.redirectionToLoginUrl;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import uk.co.nstauthority.licensingmanagementservice.AbstractControllerTest;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisationgroup.OrganisationGroupRestController;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationUnitQueryService;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationUnitRestController;
import uk.co.nstauthority.licensingmanagementservice.fds.searchselector.SearchSelectorService;
import uk.co.nstauthority.licensingmanagementservice.fds.tab.FdsBackendTab;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.application.SelectApplicationLicenceTypeController;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.query.SearchResultItem;
import uk.co.nstauthority.licensingmanagementservice.teams.RegulatorRoleService;
import uk.co.nstauthority.licensingmanagementservice.util.enumutil.DisplayableEnumOptionUtil;

@ContextConfiguration(classes = WorkAreaController.class)
class WorkAreaControllerTest extends AbstractControllerTest {

  @MockitoBean
  private WorkAreaService workAreaService;

  @MockitoBean
  private RegulatorRoleService regulatorRoleService;

  @MockitoBean
  private OrganisationUnitQueryService organisationUnitQueryService;

  @Test
  void getWorkArea_whenNotLoggedIn_thenRedirectToLoginUrl() throws Exception {
    mockMvc.perform(get(ReverseRouter.route(on(WorkAreaController.class).getWorkArea(null, null))))
        .andExpect(redirectionToLoginUrl());
  }

  @Test
  void renderWorkArea_whenNotLoggedIn_thenRedirectToLoginUrl() throws Exception {
    mockMvc.perform(post(ReverseRouter.route(on(WorkAreaController.class).renderWorkAreaResults(null, null)))
            .with(csrf()))
        .andExpect(redirectionToLoginUrl());
  }

  @Test
  void clearWorkAreaFilters_whenNotLoggedIn_thenRedirectToLoginUrl() throws Exception {
    mockMvc.perform(get(ReverseRouter.route(on(WorkAreaController.class).clearWorkAreaFilters(null, null))))
        .andExpect(redirectionToLoginUrl());
  }

  @Test
  void getWorkArea_whenLoggedIn_thenExpectWorkArea() throws Exception {
    var searchResultItem1 = SearchResultItem.newBuilder()
        .withLinkHeadingUrl("https://www.test.fivium/1")
        .build();
    var searchResultItem2 = SearchResultItem.newBuilder()
        .withLinkHeadingUrl("https://www.test.fivium/2")
        .build();
    var searchResultItem3 = SearchResultItem.newBuilder()
        .withLinkHeadingUrl("https://www.test.fivium/3")
        .build();

    var searchResultItems = List.of(
        searchResultItem1,
        searchResultItem2,
        searchResultItem3
    );

    when(workAreaService.getMyWorkResults(any(), any()))
        .thenReturn(searchResultItems);

    var modelAndView = mockMvc.perform(
            get(ReverseRouter.route(on(WorkAreaController.class).getWorkArea(null, null)))
                .with(user(regulatorUser))
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/workarea/workArea"))
        .andExpect(model().attribute("clearFilterUrl",
            ReverseRouter.route(on(WorkAreaController.class).clearWorkAreaFilters(null, null))))
        .andReturn()
        .getModelAndView();

    assertThat(modelAndView).isNotNull();
    var model = modelAndView.getModel();

    assertThat(model.get("workAreaItems")).isInstanceOf(List.class);
    var workAreaItems = (List<SearchResultItem>) model.get("workAreaItems");

    assertThat(workAreaItems).containsAll(searchResultItems);
  }

  @Test
  void getWorkArea_canStartApplication() throws Exception {
    var applicationUser = ServiceUserDetailTestUtil.newBuilder().build();
    when(industryRoleService.userHasEditorOrSubmitterRole(applicationUser.wuaId())).thenReturn(true);
    var modelAndView = mockMvc.perform(
            get(ReverseRouter.route(on(WorkAreaController.class).getWorkArea(null, null)))
                .with(user(applicationUser))
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/workarea/workArea"))
        .andExpect(model().attribute("clearFilterUrl",
            ReverseRouter.route(on(WorkAreaController.class).clearWorkAreaFilters(null, null))))
        .andExpect(model().attribute("canStartApplication", true))
        .andExpect(model().attribute("startApplicationUrl",
            ReverseRouter.route(on(SelectApplicationLicenceTypeController.class).renderSelectLicenceType())))
        .andReturn()
        .getModelAndView();

    assertThat(modelAndView).isNotNull();
  }

  @Test
  void getWorkArea_cantStartApplication() throws Exception {
    var applicationUser = ServiceUserDetailTestUtil.newBuilder().build();
    when(industryRoleService.userHasEditorOrSubmitterRole(applicationUser.wuaId())).thenReturn(false);
    var modelAndView = mockMvc.perform(
            get(ReverseRouter.route(on(WorkAreaController.class).getWorkArea(null, null)))
                .with(user(applicationUser))
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/workarea/workArea"))
        .andExpect(model().attribute("clearFilterUrl",
            ReverseRouter.route(on(WorkAreaController.class).clearWorkAreaFilters(null, null))))
        .andExpect(model().attribute("canStartApplication", false))
        .andReturn()
        .getModelAndView();

    assertThat(modelAndView).isNotNull();
  }

  @Test
  void getWorkArea_whenRegulatorUser_isRegulatorUserIsTrue() throws Exception {
    when(regulatorRoleService.isRegulator(regulatorUser)).thenReturn(true);

    mockMvc.perform(
            get(ReverseRouter.route(on(WorkAreaController.class).getWorkArea(null, null)))
                .with(user(regulatorUser))
        )
        .andExpect(status().isOk())
        .andExpect(model().attribute("isRegulatorUser", true));
  }

  @Test
  void getWorkArea_whenNonRegulatorUser_isRegulatorUserIsFalse() throws Exception {
    when(regulatorRoleService.isRegulator(regulatorUser)).thenReturn(false);

    mockMvc.perform(
            get(ReverseRouter.route(on(WorkAreaController.class).getWorkArea(null, null)))
                .with(user(regulatorUser))
        )
        .andExpect(status().isOk())
        .andExpect(model().attribute("isRegulatorUser", false));
  }

  @Test
  void getWorkArea_whenRegulatorUser_allSearchableStatusesAreOptions() throws Exception {
    when(regulatorRoleService.isRegulator(regulatorUser)).thenReturn(true);

    mockMvc.perform(
            get(ReverseRouter.route(on(WorkAreaController.class).getWorkArea(null, null)))
                .with(user(regulatorUser))
        )
        .andExpect(status().isOk())
        .andExpect(model().attribute("applicationStatuses", DisplayableEnumOptionUtil.getDisplayableOptions(
            ApplicationStatus.getSearchableStatuses())));
  }

  @Test
  void getWorkArea_whenNonRegulatorUser_regulatorOnlyStatusesAreNotOptions() throws Exception {
    when(regulatorRoleService.isRegulator(regulatorUser)).thenReturn(false);

    mockMvc.perform(
            get(ReverseRouter.route(on(WorkAreaController.class).getWorkArea(null, null)))
                .with(user(regulatorUser))
        )
        .andExpect(status().isOk())
        .andExpect(model().attribute("applicationStatuses", DisplayableEnumOptionUtil.getDisplayableOptions(
            Set.of(
                ApplicationStatus.DRAFT,
                ApplicationStatus.SUBMITTED,
                ApplicationStatus.COMPLETE,
                ApplicationStatus.WITHDRAWN
            ))));
  }

  @Test
  void getWorkArea_exposesLicenseeFilterUrlsAndPreselectedItems() throws Exception {
    when(organisationUnitQueryService.getOrganisationUnitSelectOption("1")).thenReturn(Map.of("1", "Org One"));
    when(organisationGroupQueryService.getOrganisationGroupSelectOption(2)).thenReturn(Map.of("2", "Group Two"));

    var form = new WorkAreaFilterForm();
    form.setLicenseeOrgUnitId(1);
    form.setLicenseeOrgGroupId(2);
    var workAreaSession = new WorkAreaSession(form);

    mockMvc.perform(
            get(ReverseRouter.route(on(WorkAreaController.class).getWorkArea(null, null)))
                .with(user(regulatorUser))
                .flashAttr("workAreaSession", workAreaSession)
        )
        .andExpect(status().isOk())
        .andExpect(model().attribute("licenseeOrgUnitUrl",
            SearchSelectorService.route(on(OrganisationUnitRestController.class).searchOrganisationUnits(null))))
        .andExpect(model().attribute("preSelectedLicenseeOrgUnit", Map.of("1", "Org One")))
        .andExpect(model().attribute("licenseeGroupOrgUnitUrl",
            SearchSelectorService.route(on(OrganisationGroupRestController.class).getOrganisationGroupSearchResults(null))))
        .andExpect(model().attribute("preSelectedLicenseeGroupOrgUnit", Map.of("2", "Group Two")));
  }

  @Test
  void renderWorkAreaResults_loggedIn_updateAndRedirect() throws Exception {
    mockMvc.perform(post(ReverseRouter.route(on(WorkAreaController.class).renderWorkAreaResults(null, null)))
            .with(user(regulatorUser))
            .with(csrf()))
        .andExpect(status().is3xxRedirection())
        .andExpect(
            redirectedUrl(
                ReverseRouter.route(
                    on(WorkAreaController.class)
                        .getWorkArea(null, null)))).andReturn();
  }

  @Test
  void clearWorkAreaFilters_loggedIn_clearSessionAndRedirect() throws Exception {
    mockMvc.perform(get(ReverseRouter.route(on(WorkAreaController.class).clearWorkAreaFilters(null, null)))
            .with(user(regulatorUser))
            .with(csrf()))
        .andExpect(status().is3xxRedirection())
        .andExpect(
            redirectedUrl(
                ReverseRouter.route(
                    on(WorkAreaController.class)
                        .getWorkArea(null, null))));
  }

  @Test
  void getAllWork_whenNotLoggedIn_thenRedirectToLoginUrl() throws Exception {
    mockMvc.perform(get(ReverseRouter.route(on(WorkAreaController.class).getAllWork(null, null))))
        .andExpect(redirectionToLoginUrl());
  }

  @Test
  void getWorkArea_whenLoggedIn_thenMyWorkTabIsCurrent() throws Exception {
    mockMvc.perform(
            get(ReverseRouter.route(on(WorkAreaController.class).getWorkArea(null, null)))
                .with(user(regulatorUser))
        )
        .andExpect(status().isOk())
        .andExpect(model().attribute("tabs", getExpectedTabs()))
        .andExpect(model().attribute("currentTab", getExpectedTabs().get(0)));
  }

  @Test
  void getAllWork_whenLoggedIn_thenExpectAllWorkItemsAndTab() throws Exception {
    var searchResultItems = List.of(
        SearchResultItem.newBuilder().withLinkHeadingUrl("https://www.test.fivium/1").build(),
        SearchResultItem.newBuilder().withLinkHeadingUrl("https://www.test.fivium/2").build()
    );

    when(workAreaService.getAllWorkResults(any(WorkAreaFilterForm.class), any(ServiceUserDetail.class)))
        .thenReturn(searchResultItems);

    mockMvc.perform(
            get(ReverseRouter.route(on(WorkAreaController.class).getAllWork(null, null)))
                .with(user(regulatorUser))
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/workarea/workArea"))
        .andExpect(model().attribute("workAreaItems", searchResultItems))
        .andExpect(model().attribute("tabs", getExpectedTabs()))
        .andExpect(model().attribute("currentTab", getExpectedTabs().get(1)))
        .andExpect(model().attribute("clearFilterUrl",
            ReverseRouter.route(on(WorkAreaController.class).clearAllWorkFilters(null, null))));
  }

  @Test
  void renderAllWorkResults_loggedIn_updateAndRedirectToAllWork() throws Exception {
    mockMvc.perform(post(ReverseRouter.route(on(WorkAreaController.class).renderAllWorkResults(null, null)))
            .with(user(regulatorUser))
            .with(csrf()))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(WorkAreaController.class).getAllWork(null, null))));
  }

  @Test
  void clearAllWorkFilters_loggedIn_clearSessionAndRedirectToAllWork() throws Exception {
    mockMvc.perform(get(ReverseRouter.route(on(WorkAreaController.class).clearAllWorkFilters(null, null)))
            .with(user(regulatorUser)))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(WorkAreaController.class).getAllWork(null, null))));
  }

  private List<FdsBackendTab> getExpectedTabs() {
    return List.of(
        new FdsBackendTab("My work", "my-work", ReverseRouter.route(on(WorkAreaController.class).getWorkArea(null, null))),
        new FdsBackendTab("All work", "all-work", ReverseRouter.route(on(WorkAreaController.class).getAllWork(null, null)))
    );
  }
}
