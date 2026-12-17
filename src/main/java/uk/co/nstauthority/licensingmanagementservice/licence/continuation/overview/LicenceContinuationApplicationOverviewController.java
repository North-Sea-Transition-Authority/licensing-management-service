package uk.co.nstauthority.licensingmanagementservice.licence.continuation.overview;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import java.util.List;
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
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.continuationapplication.ContinuationApplicationHasStatus;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.continuationapplication.InvokingUserCanAccessContinuationApplication;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventService;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventView;
import uk.co.nstauthority.licensingmanagementservice.file.FileControllerHelperService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationDetailQueryService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.caseevent.CaseEventFileController;
import uk.co.nstauthority.licensingmanagementservice.licence.application.caseprocessing.OverviewTab;
import uk.co.nstauthority.licensingmanagementservice.licence.application.caseprocessing.OverviewTabService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.version.ApplicationVersionForm;
import uk.co.nstauthority.licensingmanagementservice.licence.application.version.ApplicationVersionOptions;
import uk.co.nstauthority.licensingmanagementservice.licence.application.version.ApplicationVersions;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.LicenceContinuationApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.LicenceContinuationService;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.decision.ContinuationDecisionSummarySectionService;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.decision.ContinuationLetterFileUsages;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.overview.action.LicenceContinuationActionService;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.reviewandsubmit.ContinuationSummarySectionService;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.tasklist.LicenceContinuationApplicationTaskListService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.LicenceScheduleStateService;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryItem;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.DiffMode;
import uk.co.nstauthority.licensingmanagementservice.teams.RegulatorRoleService;
import uk.co.nstauthority.licensingmanagementservice.workarea.workareaitemview.WorkAreaDataItemType;

@Controller
@RequestMapping("licence/continuation-application/{licenceContinuationApplicationDetailId}/overview")
@ContinuationApplicationHasStatus(value = {
    ApplicationStatus.SUBMITTED,
    ApplicationStatus.DRAFT,
    ApplicationStatus.ISSUE_DECISION,
    ApplicationStatus.COMPLETE,
    ApplicationStatus.WITHDRAWN
})
@InvokingUserCanAccessContinuationApplication(viewOnly = true)
@LogWorkAreaItemView(
    itemType = WorkAreaDataItemType.LICENCE_CONTINUATION_APPLICATION,
    pathVariable = "licenceContinuationApplicationDetailId"
)
public class LicenceContinuationApplicationOverviewController {

  private static final String DEFAULT_TAB = "overview";

  private final LicenceContinuationService licenceContinuationService;
  private final LicenceContinuationApplicationOverviewService overviewService;
  private final ApplicationDetailQueryService applicationDetailQueryService;
  private final ContinuationSummarySectionService continuationSummarySectionService;
  private final LicenceScheduleStateService licenceScheduleStateService;
  private final LicenceContinuationActionService  licenceContinuationActionService;
  private final FileControllerHelperService fileControllerHelperService;
  private final ContinuationDecisionSummarySectionService continuationIssuePdfSummarySectionService;
  private final RegulatorRoleService regulatorRoleService;
  private final CaseEventService caseEventService;
  private final OverviewTabService overviewTabService;
  private final LicenceContinuationApplicationTaskListService taskListService;
  private final ContinuationApplicationSummaryDiffService summaryDiffService;

  public LicenceContinuationApplicationOverviewController(
      LicenceContinuationService licenceContinuationService,
      LicenceContinuationApplicationOverviewService overviewService,
      ApplicationDetailQueryService applicationDetailQueryService,
      ContinuationSummarySectionService continuationSummarySectionService,
      LicenceScheduleStateService licenceScheduleStateService,
      LicenceContinuationActionService licenceContinuationActionService,
      FileControllerHelperService fileControllerHelperService,
      ContinuationDecisionSummarySectionService continuationIssuePdfSummarySectionService,
      RegulatorRoleService regulatorRoleService,
      CaseEventService caseEventService,
      OverviewTabService overviewTabService,
      LicenceContinuationApplicationTaskListService taskListService,
      ContinuationApplicationSummaryDiffService summaryDiffService
  ) {
    this.licenceContinuationService = licenceContinuationService;
    this.overviewService = overviewService;
    this.applicationDetailQueryService = applicationDetailQueryService;
    this.continuationSummarySectionService = continuationSummarySectionService;
    this.licenceScheduleStateService = licenceScheduleStateService;
    this.licenceContinuationActionService = licenceContinuationActionService;
    this.fileControllerHelperService = fileControllerHelperService;
    this.continuationIssuePdfSummarySectionService = continuationIssuePdfSummarySectionService;
    this.regulatorRoleService = regulatorRoleService;
    this.caseEventService = caseEventService;
    this.overviewTabService = overviewTabService;
    this.taskListService = taskListService;
    this.summaryDiffService = summaryDiffService;
  }

  @GetMapping
  public ModelAndView renderOverview(
      @PathVariable UUID licenceContinuationApplicationDetailId,
      LicenceContinuationApplicationDetail applicationDetail,
      ServiceUserDetail serviceUserDetail,
      @RequestParam(name = "tab", defaultValue = DEFAULT_TAB) OverviewTab tab,
      @RequestParam(name = "diffMode", defaultValue = "no-diffing") DiffMode diffMode
  ) {
    var isRegulator = regulatorRoleService.isRegulator(serviceUserDetail);
    var overviewTabs = overviewTabService.getOverviewTabs(
        applicationDetail,
        ApplicationType.CONTINUATION_APPLICATION,
        serviceUserDetail,
        isRegulator,
        List.of(OverviewTab.OVERVIEW, OverviewTab.LETTER)
    );
    var availableTabs = overviewTabs.availableTabs();

    if (!availableTabs.contains(tab)) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN,
          "User with wuaId %d cannot view the %s tab".formatted(serviceUserDetail.wuaId(), tab.value()));
    }

    var applicationContext = overviewService.getApplicationContext(applicationDetail, applicationDetail.getLicence());
    var versions = getVersions(applicationDetail);
    var summarySectionDiffs = summaryDiffService.diffWithPrevious(applicationDetail, versions, diffMode, serviceUserDetail);
    var applicationActions = licenceContinuationActionService.getAvailableUserActionItems(applicationDetail, serviceUserDetail);

    var workProgrammeActivities = licenceScheduleStateService.getCurrentWorkProgrammeActivitiesViews(
        licenceContinuationService.getScheduleDetailFromApplicationDetail(applicationDetail)
    );

    var isReviewer = regulatorRoleService.isContinuationReviewer(serviceUserDetail);
    var isDraft = applicationDetail.getStatus() == ApplicationStatus.DRAFT;
    var hasIncompleteSections = isDraft && !taskListService.isSubmittable(applicationDetail, serviceUserDetail);

    var letterIssueSummarySection = continuationIssuePdfSummarySectionService
        .getSummarySection(applicationDetail)
        .orElse(null);

    var modelAndView = new ModelAndView("lms/licence/continuation/licenceContinuationApplicationOverview")
        .addObject("versionForm", ApplicationVersionOptions.getForm(applicationDetail, summarySectionDiffs.isPresent()))
        .addObject(
            "canDiffWithPrevious",
            summarySectionDiffs.isPresent() || versions.canDiffWithPrevious(applicationDetail)
        )
        .addObject("versionOptions", versions.options())
        .addObject("viewVersionUrl", ReverseRouter.route(on(LicenceContinuationApplicationOverviewController.class)
            .viewVersion(licenceContinuationApplicationDetailId, null, null)))
        .addObject("applicationContext", applicationContext)
        .addObject("letterIssueSummarySection", letterIssueSummarySection)
        .addObject("workProgrammeActivities", workProgrammeActivities)
        .addObject("accordionId", applicationDetail.getId())
        .addObject("isReviewer", isReviewer)
        .addObject("isDraft", isDraft)
        .addObject("hasIncompleteSections", hasIncompleteSections)
        .addObject("applicationActions", applicationActions)
        .addObject("availableTabs", availableTabs)
        .addObject("selectedTab", tab)
        .addObject("controllerUrl",
            ReverseRouter.route(on(LicenceContinuationApplicationOverviewController.class).renderOverview(
                licenceContinuationApplicationDetailId,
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
            continuationSummarySectionService.getSummarySections(applicationDetail, serviceUserDetail)
        )
    );

    if (tab == OverviewTab.CASE_EVENTS) {
      var caseEventCards = caseEventService.getCaseEventViews(
              applicationDetail.getLicenceContinuationApplication(),
              fileId -> ReverseRouter.route(on(CaseEventFileController.class)
                  .download(ApplicationType.CONTINUATION_APPLICATION, licenceContinuationApplicationDetailId, fileId))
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
      @PathVariable UUID licenceContinuationApplicationDetailId,
      LicenceContinuationApplicationDetail applicationDetail,
      @ModelAttribute("versionForm") ApplicationVersionForm form
  ) {
    var selectedDetailId = ApplicationVersionOptions.resolveSelectedDetailId(
        form,
        licenceContinuationApplicationDetailId,
        getVersions(applicationDetail).options()
    );

    return ReverseRouter.redirect(on(LicenceContinuationApplicationOverviewController.class)
        .renderOverview(
            selectedDetailId,
            null,
            null,
            null,
            DiffMode.of(form.isCompareWithPrevious())
        ));
  }

  @GetMapping("/files/{fileId}")
  public ResponseEntity<InputStreamResource> downloadLetter(
      @PathVariable UUID licenceContinuationApplicationDetailId,
      LicenceContinuationApplicationDetail applicationDetail,
      @PathVariable UUID fileId,
      ServiceUserDetail userDetail
  ) {
    return fileControllerHelperService.download(
        fileId,
        () -> ContinuationLetterFileUsages.fromApplication(applicationDetail),
        userDetail
    );
  }

  private ApplicationVersions getVersions(LicenceContinuationApplicationDetail applicationDetail) {
    return applicationDetailQueryService.getVersions(
        applicationDetail,
        LicenceContinuationApplicationOverviewService.VIEWABLE_STATUSES
    );
  }
}
