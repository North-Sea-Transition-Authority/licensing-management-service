package uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.ModelAndView;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.LogWorkAreaItemView;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.scheduleworkprogrammeapplication.InvokingUserCanAccessScheduleApplication;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.scheduleworkprogrammeapplication.ScheduleAmendmentApplicationHasStatus;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventService;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventView;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationDetailQueryService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.caseevent.CaseEventFileController;
import uk.co.nstauthority.licensingmanagementservice.licence.application.caseprocessing.OverviewTab;
import uk.co.nstauthority.licensingmanagementservice.licence.application.caseprocessing.OverviewTabService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.version.ApplicationVersionForm;
import uk.co.nstauthority.licensingmanagementservice.licence.application.version.ApplicationVersionOptions;
import uk.co.nstauthority.licensingmanagementservice.licence.application.version.ApplicationVersions;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.action.ScheduleWorkProgrammeApplicationActionService;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.reviewandsubmit.LicenceScheduleSummarySectionService;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.tasklist.ScheduleWorkProgrammeApplicationTaskListService;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryItem;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.DiffMode;
import uk.co.nstauthority.licensingmanagementservice.teams.RegulatorRoleService;
import uk.co.nstauthority.licensingmanagementservice.workarea.workareaitemview.WorkAreaDataItemType;

@Controller
@RequestMapping("licence/schedule-work-programme-application/{scheduleWorkProgrammeApplicationDetailId}/overview")
@ScheduleAmendmentApplicationHasStatus(value = {
    ApplicationStatus.DRAFT,
    ApplicationStatus.SUBMITTED,
    ApplicationStatus.DSP_UPLOADED,
    ApplicationStatus.DRAFT_DECISION,
    ApplicationStatus.ISSUE_DECISION,
    ApplicationStatus.WITHDRAWN
})
@InvokingUserCanAccessScheduleApplication(viewOnly = true)
@LogWorkAreaItemView(
    itemType = WorkAreaDataItemType.SCHEDULE_WORK_PROGRAMME_APPLICATION,
    pathVariable = "scheduleWorkProgrammeApplicationDetailId"
)
public class ScheduleWorkProgrammeApplicationOverviewController {

  private static final String DEFAULT_TAB = "overview";

  private final ScheduleWorkProgrammeApplicationOverviewService overviewService;
  private final ApplicationDetailQueryService applicationDetailQueryService;
  private final LicenceScheduleSummarySectionService licenceScheduleSummarySectionService;
  private final ScheduleWorkProgrammeApplicationActionService applicationActionService;
  private final RegulatorRoleService regulatorRoleService;
  private final CaseEventService caseEventService;
  private final OverviewTabService overviewTabService;
  private final ScheduleWorkProgrammeApplicationTaskListService taskListService;
  private final ScheduleWorkProgrammeApplicationSummaryDiffService summaryDiffService;

  public ScheduleWorkProgrammeApplicationOverviewController(
      ScheduleWorkProgrammeApplicationOverviewService overviewService,
      ApplicationDetailQueryService applicationDetailQueryService,
      LicenceScheduleSummarySectionService licenceScheduleSummarySectionService,
      ScheduleWorkProgrammeApplicationActionService applicationActionService,
      RegulatorRoleService regulatorRoleService,
      CaseEventService caseEventService,
      OverviewTabService overviewTabService,
      ScheduleWorkProgrammeApplicationTaskListService taskListService,
      ScheduleWorkProgrammeApplicationSummaryDiffService summaryDiffService
  ) {
    this.overviewService = overviewService;
    this.applicationDetailQueryService = applicationDetailQueryService;
    this.licenceScheduleSummarySectionService = licenceScheduleSummarySectionService;
    this.applicationActionService = applicationActionService;
    this.regulatorRoleService = regulatorRoleService;
    this.caseEventService = caseEventService;
    this.overviewTabService = overviewTabService;
    this.taskListService = taskListService;
    this.summaryDiffService = summaryDiffService;
  }

  @GetMapping
  public ModelAndView renderOverview(
      @PathVariable UUID scheduleWorkProgrammeApplicationDetailId,
      ScheduleWorkProgrammeApplicationDetail applicationDetail,
      ServiceUserDetail serviceUserDetail,
      @RequestParam(name = "tab", defaultValue = DEFAULT_TAB) OverviewTab tab,
      @RequestParam(name = "diffMode", defaultValue = "no-diffing") DiffMode diffMode
  ) {
    var isRegulator = regulatorRoleService.isRegulator(serviceUserDetail);
    var overviewTabs = overviewTabService.getOverviewTabs(
        applicationDetail,
        ApplicationType.SCHEDULE_AMENDMENT_APPLICATION,
        serviceUserDetail,
        isRegulator,
        List.of(OverviewTab.OVERVIEW)
    );
    var availableTabs = overviewTabs.availableTabs();

    if (!availableTabs.contains(tab)) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN,
          "User with wuaId %d cannot view the %s tab".formatted(serviceUserDetail.wuaId(), tab.value()));
    }

    var licence = applicationDetail.getLicence();
    var applicationContext = overviewService.getApplicationContext(applicationDetail, licence);
    var versions = getVersions(applicationDetail);
    var summarySectionDiffs = summaryDiffService.diffWithPrevious(applicationDetail, versions, diffMode, serviceUserDetail);
    var applicationActions = applicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail);
    var isDraft = applicationDetail.getStatus() == ApplicationStatus.DRAFT;
    var hasIncompleteSections = isDraft && !taskListService.isSubmittable(applicationDetail, serviceUserDetail);

    var modelAndView = new ModelAndView(
        "lms/licence/scheduleWorkProgrammeApplication/scheduleWorkProgrammeApplicationOverview")
        .addObject("versionForm", ApplicationVersionOptions.getForm(applicationDetail, summarySectionDiffs.isPresent()))
        .addObject(
            "canDiffWithPrevious",
            summarySectionDiffs.isPresent() || versions.canDiffWithPrevious(applicationDetail)
        )
        .addObject("versionOptions", versions.options())
        .addObject("viewVersionUrl", ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
            .viewVersion(scheduleWorkProgrammeApplicationDetailId, null, null)))
        .addObject("applicationContext", applicationContext)
        .addObject("accordionId", applicationDetail.getId())
        .addObject("applicationActions", applicationActions)
        .addObject("isDraft", isDraft)
        .addObject("hasIncompleteSections", hasIncompleteSections)
        .addObject("availableTabs", availableTabs)
        .addObject("selectedTab", tab)
        .addObject("controllerUrl",
            ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class).renderOverview(
                scheduleWorkProgrammeApplicationDetailId,
                applicationDetail,
                serviceUserDetail,
                null,
                null
            ))
        );

    if (tab == OverviewTab.FURTHER_INFORMATION_REQUESTS) {
      modelAndView.addObject("furtherInformationRequestsSummaryItem", overviewTabs.furtherInformationRequestsSummaryItem());
    }

    summarySectionDiffs.ifPresentOrElse(
        diffs -> modelAndView.addObject("summarySectionDiffs", diffs),
        () -> modelAndView.addObject(
            "summarySections",
            licenceScheduleSummarySectionService.getSummarySections(applicationDetail, serviceUserDetail)
        )
    );

    if (tab == OverviewTab.CASE_EVENTS) {
      var caseEventCards = caseEventService.getCaseEventViews(
              applicationDetail.getScheduleWorkProgrammeApplication(),
              fileId -> ReverseRouter.route(on(CaseEventFileController.class)
                  .download(ApplicationType.SCHEDULE_AMENDMENT_APPLICATION, scheduleWorkProgrammeApplicationDetailId, fileId))
          )
          .stream()
          .map(CaseEventView::toSummaryCard)
          .toList();
      modelAndView.addObject("caseEventsSummaryItem", new SummaryItem(OverviewTab.CASE_EVENTS.label(), caseEventCards));
    }

    return modelAndView;
  }

  @PostMapping("/version")
  public ModelAndView viewVersion(
      @PathVariable UUID scheduleWorkProgrammeApplicationDetailId,
      ScheduleWorkProgrammeApplicationDetail applicationDetail,
      @ModelAttribute("versionForm") ApplicationVersionForm form
  ) {
    var selectedDetailId = ApplicationVersionOptions.resolveSelectedDetailId(
        form,
        scheduleWorkProgrammeApplicationDetailId,
        getVersions(applicationDetail).options()
    );

    return ReverseRouter.redirect(on(ScheduleWorkProgrammeApplicationOverviewController.class)
        .renderOverview(
            selectedDetailId,
            null,
            null,
            null,
            DiffMode.of(form.isCompareWithPrevious())
        ));
  }

  private ApplicationVersions getVersions(ScheduleWorkProgrammeApplicationDetail applicationDetail) {
    return applicationDetailQueryService.getVersions(
        applicationDetail,
        ScheduleWorkProgrammeApplicationOverviewService.VIEWABLE_STATUSES
    );
  }
}
