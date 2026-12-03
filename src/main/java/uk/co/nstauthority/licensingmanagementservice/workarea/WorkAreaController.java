package uk.co.nstauthority.licensingmanagementservice.workarea;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import java.util.List;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.SessionAttributes;
import org.springframework.web.bind.support.SessionStatus;
import org.springframework.web.servlet.ModelAndView;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisationgroup.OrganisationGroupQueryService;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisationgroup.OrganisationGroupRestController;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationUnitQueryService;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationUnitRestController;
import uk.co.nstauthority.licensingmanagementservice.fds.searchselector.SearchSelectorService;
import uk.co.nstauthority.licensingmanagementservice.fds.tab.FdsBackendTab;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.SelectApplicationLicenceTypeController;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.phasedrelease.FeatureFlagService;
import uk.co.nstauthority.licensingmanagementservice.phasedrelease.ReleaseFeature;
import uk.co.nstauthority.licensingmanagementservice.query.SearchResultItem;
import uk.co.nstauthority.licensingmanagementservice.teams.IndustryRoleService;
import uk.co.nstauthority.licensingmanagementservice.teams.RegulatorRoleService;
import uk.co.nstauthority.licensingmanagementservice.util.enumutil.DisplayableEnumOptionUtil;

@Controller
@RequestMapping("/work-area")
@SessionAttributes("workAreaSession")
public class WorkAreaController {
  public static final String WORK_AREA_PAGE_NAME = "Work area";
  private static final String MY_WORK_TAB_ANCHOR = "my-work";
  private static final String ALL_WORK_TAB_ANCHOR = "all-work";

  private final WorkAreaService workAreaService;
  private final IndustryRoleService industryRoleService;
  private final FeatureFlagService featureFlagService;
  private final RegulatorRoleService regulatorRoleService;
  private final OrganisationUnitQueryService organisationUnitQueryService;
  private final OrganisationGroupQueryService organisationGroupQueryService;

  public WorkAreaController(
      WorkAreaService workAreaService,
      IndustryRoleService industryRoleService,
      FeatureFlagService featureFlagService,
      RegulatorRoleService regulatorRoleService,
      OrganisationUnitQueryService organisationUnitQueryService,
      OrganisationGroupQueryService organisationGroupQueryService
  ) {
    this.workAreaService = workAreaService;
    this.industryRoleService = industryRoleService;
    this.featureFlagService = featureFlagService;
    this.regulatorRoleService = regulatorRoleService;
    this.organisationUnitQueryService = organisationUnitQueryService;
    this.organisationGroupQueryService = organisationGroupQueryService;
  }

  @GetMapping
  public ModelAndView getWorkArea(@ModelAttribute("workAreaSession") WorkAreaSession workAreaSession, ServiceUserDetail user) {
    var form = workAreaSession.getWorkAreaFilterForm();
    return getModelAndView(
        form,
        user,
        MY_WORK_TAB_ANCHOR,
        workAreaService.getMyWorkResults(form, user),
        getClearFilterUrl()
    );
  }

  @GetMapping("/all-work")
  public ModelAndView getAllWork(@ModelAttribute("workAreaSession") WorkAreaSession workAreaSession, ServiceUserDetail user) {
    var form = workAreaSession.getWorkAreaFilterForm();
    return getModelAndView(
        form,
        user,
        ALL_WORK_TAB_ANCHOR,
        workAreaService.getAllWorkResults(form, user),
        getAllWorkClearFilterUrl()
    );
  }

  @PostMapping
  ModelAndView renderWorkAreaResults(@ModelAttribute("form") WorkAreaFilterForm form,
                                     @ModelAttribute("workAreaSession") WorkAreaSession workAreaSession) {
    workAreaSession.update(form);
    return ReverseRouter.redirect(on(WorkAreaController.class).getWorkArea(null, null));
  }

  @PostMapping("/all-work")
  ModelAndView renderAllWorkResults(@ModelAttribute("form") WorkAreaFilterForm form,
                                    @ModelAttribute("workAreaSession") WorkAreaSession workAreaSession) {
    workAreaSession.update(form);
    return ReverseRouter.redirect(on(WorkAreaController.class).getAllWork(null, null));
  }

  @GetMapping("/clear-filters")
  public ModelAndView clearWorkAreaFilters(@ModelAttribute("workAreaSession") WorkAreaSession workAreaSession,
                                           SessionStatus sessionStatus) {
    sessionStatus.setComplete();
    workAreaSession.clearSession();
    return ReverseRouter.redirect(on(WorkAreaController.class).getWorkArea(null, null));
  }

  @GetMapping("/all-work/clear-filters")
  public ModelAndView clearAllWorkFilters(@ModelAttribute("workAreaSession") WorkAreaSession workAreaSession,
                                          SessionStatus sessionStatus) {
    sessionStatus.setComplete();
    workAreaSession.clearSession();
    return ReverseRouter.redirect(on(WorkAreaController.class).getAllWork(null, null));
  }

  @ModelAttribute("workAreaSession")
  private WorkAreaSession getWorkAreaSessionWithDefaultFilters(@ModelAttribute("form") WorkAreaFilterForm form) {
    return new WorkAreaSession(form);
  }

  private String getClearFilterUrl() {
    return ReverseRouter.route(on(WorkAreaController.class).clearWorkAreaFilters(null, null));
  }

  private String getAllWorkClearFilterUrl() {
    return ReverseRouter.route(on(WorkAreaController.class).clearAllWorkFilters(null, null));
  }

  private @NotNull ModelAndView getModelAndView(
      WorkAreaFilterForm form,
      ServiceUserDetail user,
      String currentTabAnchor,
      List<SearchResultItem> workAreaItems,
      String clearFilterUrl
  ) {

    var isRegulator = regulatorRoleService.isRegulator(user);
    var tabs = getTabs();
    var currentTab = tabs.stream()
        .filter(tab -> tab.anchor().equals(currentTabAnchor))
        .findFirst()
        .orElseThrow();

    return new ModelAndView("lms/workarea/workArea")
        .addObject("pageTitle", WORK_AREA_PAGE_NAME)
        .addObject("tabs", tabs)
        .addObject("currentTab", currentTab)
        .addObject("workAreaItems", workAreaItems)
        .addObject("canStartApplication",
            featureFlagService.isEnabled(ReleaseFeature.START_APPLICATION)
                && industryRoleService.userHasEditorOrSubmitterRole(user.wuaId()))
        .addObject("startApplicationUrl", ReverseRouter
                .route(on(SelectApplicationLicenceTypeController.class).renderSelectLicenceType()))
        .addObject("form", form)
        .addObject("licenceTypes",
            DisplayableEnumOptionUtil.getDisplayableOptions(featureFlagService.filterEnabled(List.of(LicenceType.values()))))
        .addObject("applicationTypes",
            DisplayableEnumOptionUtil.getDisplayableOptions(featureFlagService.filterEnabled(List.of(ApplicationType.values()))))
        .addObject("applicationStatuses", DisplayableEnumOptionUtil.getDisplayableOptions(
            ApplicationStatus.getSearchableStatuses(isRegulator)))
        .addObject("isRegulatorUser", isRegulator)
        .addObject("licenseeOrgUnitUrl",
            SearchSelectorService.route(on(OrganisationUnitRestController.class).searchOrganisationUnits(null)))
        .addObject("preSelectedLicenseeOrgUnit", organisationUnitQueryService.getOrganisationUnitSelectOption(
            form.getLicenseeOrgUnitId() == null ? null : form.getLicenseeOrgUnitId().toString()))
        .addObject("licenseeGroupOrgUnitUrl",
            SearchSelectorService.route(on(OrganisationGroupRestController.class).getOrganisationGroupSearchResults(null)))
        .addObject("preSelectedLicenseeGroupOrgUnit",
            organisationGroupQueryService.getOrganisationGroupSelectOption(form.getLicenseeOrgGroupId()))
        .addObject("clearFilterUrl", clearFilterUrl);
  }

  private List<FdsBackendTab> getTabs() {
    return List.of(
        new FdsBackendTab(
            "My work",
            MY_WORK_TAB_ANCHOR,
            ReverseRouter.route(on(WorkAreaController.class).getWorkArea(null, null))
        ),
        new FdsBackendTab(
            "All work",
            ALL_WORK_TAB_ANCHOR,
            ReverseRouter.route(on(WorkAreaController.class).getAllWork(null, null))
        )
    );
  }
}