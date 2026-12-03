package uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
import uk.co.nstauthority.licensingmanagementservice.file.FileControllerHelperService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationDetailQueryService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.application.caseprocessing.OverviewTab;
import uk.co.nstauthority.licensingmanagementservice.licence.application.version.ApplicationVersionForm;
import uk.co.nstauthority.licensingmanagementservice.licence.application.version.ApplicationVersionOptions;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.action.ScheduleWorkProgrammeApplicationActionService;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.reviewandsubmit.LicenceScheduleSummarySectionService;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.tasklist.ScheduleWorkProgrammeApplicationTaskListService;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryItem;
import uk.co.nstauthority.licensingmanagementservice.teams.RegulatorRoleService;
import uk.co.nstauthority.licensingmanagementservice.workarea.workareaitemview.WorkAreaDataItemType;

@Controller
@RequestMapping("licence/schedule-work-programme-application/{scheduleWorkProgrammeApplicationDetailId}/overview")
@ScheduleAmendmentApplicationHasStatus(value = {
    ApplicationStatus.DRAFT,
    ApplicationStatus.SUBMITTED,
    ApplicationStatus.DSP_UPLOADED,
    ApplicationStatus.DRAFT_DECISION,
    ApplicationStatus.ISSUE_DECISION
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
  private final ScheduleWorkProgrammeApplicationTaskListService taskListService;
  private final FileControllerHelperService fileControllerHelperService;

  public ScheduleWorkProgrammeApplicationOverviewController(
      ScheduleWorkProgrammeApplicationOverviewService overviewService,
      ApplicationDetailQueryService applicationDetailQueryService,
      LicenceScheduleSummarySectionService licenceScheduleSummarySectionService,
      ScheduleWorkProgrammeApplicationActionService applicationActionService,
      RegulatorRoleService regulatorRoleService,
      CaseEventService caseEventService,
      ScheduleWorkProgrammeApplicationTaskListService taskListService,
      FileControllerHelperService fileControllerHelperService
  ) {
    this.overviewService = overviewService;
    this.applicationDetailQueryService = applicationDetailQueryService;
    this.licenceScheduleSummarySectionService = licenceScheduleSummarySectionService;
    this.applicationActionService = applicationActionService;
    this.regulatorRoleService = regulatorRoleService;
    this.caseEventService = caseEventService;
    this.taskListService = taskListService;
    this.fileControllerHelperService = fileControllerHelperService;
  }

  @GetMapping
  public ModelAndView renderOverview(
      @PathVariable UUID scheduleWorkProgrammeApplicationDetailId,
      ScheduleWorkProgrammeApplicationDetail applicationDetail,
      ServiceUserDetail serviceUserDetail,
      @RequestParam(name = "tab", defaultValue = DEFAULT_TAB) OverviewTab tab
  ) {
    var availableTabs = regulatorRoleService.isRegulator(serviceUserDetail)
        ? List.of(OverviewTab.OVERVIEW, OverviewTab.CASE_EVENTS)
        : List.of(OverviewTab.OVERVIEW);

    if (!availableTabs.contains(tab)) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN,
          "User with wuaId %d cannot view the %s tab".formatted(serviceUserDetail.wuaId(), tab.value()));
    }

    var licence = applicationDetail.getLicence();
    var applicationContext = overviewService.getApplicationContext(applicationDetail, licence);
    var summarySections = licenceScheduleSummarySectionService.getSummarySections(applicationDetail, serviceUserDetail);
    var applicationActions = applicationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail);
    var isDraft = applicationDetail.getStatus() == ApplicationStatus.DRAFT;
    var hasIncompleteSections = isDraft && !taskListService.isSubmittable(applicationDetail, serviceUserDetail);

    var versionOptions = getVersionOptions(applicationDetail);

    var modelAndView = new ModelAndView(
        "lms/licence/scheduleWorkProgrammeApplication/scheduleWorkProgrammeApplicationOverview")
        .addObject("versionForm", ApplicationVersionOptions.getForm(applicationDetail))
        .addObject("versionOptions", versionOptions)
        .addObject("viewVersionUrl", ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
            .viewVersion(scheduleWorkProgrammeApplicationDetailId, null, null)))
        .addObject("applicationContext", applicationContext)
        .addObject("summarySections", summarySections)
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
                null
            ))
        );

    if (tab == OverviewTab.CASE_EVENTS) {
      var caseEventCards = caseEventService.getCaseEventViews(
              applicationDetail.getScheduleWorkProgrammeApplication(),
              fileId -> ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
                  .downloadFile(scheduleWorkProgrammeApplicationDetailId, null, fileId, null))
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
        getVersionOptions(applicationDetail)
    );

    return ReverseRouter.redirect(on(ScheduleWorkProgrammeApplicationOverviewController.class)
        .renderOverview(selectedDetailId, null, null, null));
  }

  @GetMapping("/files/{fileId}")
  public ResponseEntity<InputStreamResource> downloadFile(
      @PathVariable UUID scheduleWorkProgrammeApplicationDetailId,
      ScheduleWorkProgrammeApplicationDetail applicationDetail,
      @PathVariable UUID fileId,
      ServiceUserDetail serviceUserDetail
  ) {
    if (!regulatorRoleService.isRegulator(serviceUserDetail)) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN,
          "User with wuaId %d cannot download case event files".formatted(serviceUserDetail.wuaId()));
    }

    return fileControllerHelperService.downloadIf(
        fileId,
        file -> caseEventService.isFileOnApplicationEvent(file.getId(), applicationDetail.getScheduleWorkProgrammeApplication())
    );
  }

  private Map<String, String> getVersionOptions(ScheduleWorkProgrammeApplicationDetail applicationDetail) {
    return applicationDetailQueryService.getVersionOptions(
        applicationDetail,
        ScheduleWorkProgrammeApplicationOverviewService.VIEWABLE_STATUSES
    );
  }
}
