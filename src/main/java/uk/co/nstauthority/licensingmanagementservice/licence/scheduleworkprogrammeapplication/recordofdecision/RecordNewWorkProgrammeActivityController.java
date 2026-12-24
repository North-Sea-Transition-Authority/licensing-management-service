package uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.recordofdecision;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import java.util.UUID;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.scheduleworkprogrammeapplication.InvokingUserCanAccessScheduleApplication;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.scheduleworkprogrammeapplication.ScheduleAmendmentApplicationHasStatus;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationActionEndPointInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.breadcrumbs.Breadcrumbs;
import uk.co.nstauthority.licensingmanagementservice.breadcrumbs.BreadcrumbsUtil;
import uk.co.nstauthority.licensingmanagementservice.fds.notificationbanner.NotificationBanner;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.common.LicenceScheduleRelativeOptionsService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduledetail.LicenceScheduleDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.workprogrammeactivity.WorkProgrammeActivityCategory;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.workprogrammeactivity.WorkProgrammeActivityCommitment;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.workprogrammeactivity.WorkProgrammeActivityForm;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.workprogrammeactivity.WorkProgrammeActivityFormService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.workprogrammeactivity.WorkProgrammeActivityFormValidator;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationService;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.action.ScheduleWorkProgrammeApplicationActionItem;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.util.enumutil.DisplayableEnumOptionUtil;

@Controller
@RequestMapping(
    "licence/schedule-work-programme-application/{scheduleWorkProgrammeApplicationDetailId}" +
        "/work-programme-amendment-details/new-activity")
@ScheduleAmendmentApplicationHasStatus(value = ApplicationStatus.DRAFT_DECISION)
@InvokingUserCanAccessScheduleApplication
@ScheduleWorkProgrammeApplicationActionEndPointInterceptorRule.ActionEndPoint(
    ScheduleWorkProgrammeApplicationActionItem.RESUME_DRAFT_DECISION)
public class RecordNewWorkProgrammeActivityController {

  static final String REMOVE_PAGE_TITLE = "Are you sure you want to remove this work programme activity?";

  private final RecordWorkProgrammeAmendmentDetailsService recordWorkProgrammeAmendmentDetailsService;
  private final WorkProgrammeActivityFormValidator workProgrammeActivityFormValidator;
  private final WorkProgrammeActivityFormService workProgrammeActivityFormService;
  private final LicenceScheduleRelativeOptionsService licenceScheduleRelativeOptionsService;
  private final ScheduleWorkProgrammeApplicationService scheduleWorkProgrammeApplicationService;
  private final LicenceService licenceService;

  public RecordNewWorkProgrammeActivityController(
      RecordWorkProgrammeAmendmentDetailsService recordWorkProgrammeAmendmentDetailsService,
      WorkProgrammeActivityFormValidator workProgrammeActivityFormValidator,
      WorkProgrammeActivityFormService workProgrammeActivityFormService,
      LicenceScheduleRelativeOptionsService licenceScheduleRelativeOptionsService,
      ScheduleWorkProgrammeApplicationService scheduleWorkProgrammeApplicationService,
      LicenceService licenceService
  ) {
    this.recordWorkProgrammeAmendmentDetailsService = recordWorkProgrammeAmendmentDetailsService;
    this.workProgrammeActivityFormValidator = workProgrammeActivityFormValidator;
    this.workProgrammeActivityFormService = workProgrammeActivityFormService;
    this.licenceScheduleRelativeOptionsService = licenceScheduleRelativeOptionsService;
    this.scheduleWorkProgrammeApplicationService = scheduleWorkProgrammeApplicationService;
    this.licenceService = licenceService;
  }

  @GetMapping
  public ModelAndView renderAddForm(
      @PathVariable UUID scheduleWorkProgrammeApplicationDetailId,
      ScheduleWorkProgrammeApplicationDetail scheduleWorkProgrammeApplicationDetail
  ) {
    return getActivityModelAndView(
        new WorkProgrammeActivityForm(),
        scheduleWorkProgrammeApplicationDetail,
        ReverseRouter.route(on(SelectWorkProgrammeActivityController.class)
            .renderForm(scheduleWorkProgrammeApplicationDetailId, null)));
  }

  @PostMapping
  public ModelAndView submitAddForm(
      @PathVariable UUID scheduleWorkProgrammeApplicationDetailId,
      ScheduleWorkProgrammeApplicationDetail scheduleWorkProgrammeApplicationDetail,
      @ModelAttribute("form") WorkProgrammeActivityForm form,
      BindingResult bindingResult
  ) {
    return saveActivity(scheduleWorkProgrammeApplicationDetail, null, form, bindingResult,
        ReverseRouter.route(on(SelectWorkProgrammeActivityController.class)
            .renderForm(scheduleWorkProgrammeApplicationDetailId, null)));
  }

  @GetMapping("/{newWorkProgrammeActivityId}")
  public ModelAndView renderChangeForm(
      @PathVariable UUID scheduleWorkProgrammeApplicationDetailId,
      @PathVariable UUID newWorkProgrammeActivityId,
      ScheduleWorkProgrammeApplicationDetail scheduleWorkProgrammeApplicationDetail
  ) {
    return getActivityModelAndView(
        recordWorkProgrammeAmendmentDetailsService.getFilledNewActivityForm(
            scheduleWorkProgrammeApplicationDetail, newWorkProgrammeActivityId),
        scheduleWorkProgrammeApplicationDetail,
        getSummaryUrl(scheduleWorkProgrammeApplicationDetailId));
  }

  @PostMapping("/{newWorkProgrammeActivityId}")
  public ModelAndView submitChangeForm(
      @PathVariable UUID scheduleWorkProgrammeApplicationDetailId,
      @PathVariable UUID newWorkProgrammeActivityId,
      ScheduleWorkProgrammeApplicationDetail scheduleWorkProgrammeApplicationDetail,
      @ModelAttribute("form") WorkProgrammeActivityForm form,
      BindingResult bindingResult
  ) {
    return saveActivity(scheduleWorkProgrammeApplicationDetail, newWorkProgrammeActivityId, form, bindingResult,
        getSummaryUrl(scheduleWorkProgrammeApplicationDetailId));
  }

  @GetMapping("/{newWorkProgrammeActivityId}/remove")
  public ModelAndView renderRemove(
      @PathVariable UUID scheduleWorkProgrammeApplicationDetailId,
      @PathVariable UUID newWorkProgrammeActivityId,
      ScheduleWorkProgrammeApplicationDetail scheduleWorkProgrammeApplicationDetail
  ) {
    var taskListUrl = ReverseRouter.route(on(RecordOfDecisionTaskListController.class)
        .getTaskList(scheduleWorkProgrammeApplicationDetailId, null, null));

    var breadcrumbs = Breadcrumbs.builder(REMOVE_PAGE_TITLE)
        .addWorkAreaBreadcrumb()
        .addTaskListBreadcrumb(taskListUrl)
        .build();

    var modelAndView =
        new ModelAndView("lms/licence/scheduleWorkProgrammeApplication/recordWorkProgrammeAmendmentRemove")
            .addObject("pageTitle", REMOVE_PAGE_TITLE)
            .addObject("workProgrammeAmendment", recordWorkProgrammeAmendmentDetailsService
                .getNewActivityView(scheduleWorkProgrammeApplicationDetail, newWorkProgrammeActivityId))
            .addObject("actionUrl", ReverseRouter.route(on(RecordNewWorkProgrammeActivityController.class)
                .remove(scheduleWorkProgrammeApplicationDetailId, newWorkProgrammeActivityId, null, null)))
            .addObject("cancelUrl", getSummaryUrl(scheduleWorkProgrammeApplicationDetailId));

    BreadcrumbsUtil.addBreadcrumbsToModel(modelAndView, breadcrumbs);

    return modelAndView;
  }

  @PostMapping("/{newWorkProgrammeActivityId}/remove")
  public ModelAndView remove(
      @PathVariable UUID scheduleWorkProgrammeApplicationDetailId,
      @PathVariable UUID newWorkProgrammeActivityId,
      ScheduleWorkProgrammeApplicationDetail scheduleWorkProgrammeApplicationDetail,
      RedirectAttributes redirectAttributes
  ) {
    var description = recordWorkProgrammeAmendmentDetailsService.removeNewActivity(
        scheduleWorkProgrammeApplicationDetail, newWorkProgrammeActivityId);

    NotificationBanner.newSuccessBannerWithHeader(
        "Work programme activity %s has been removed".formatted(description),
        redirectAttributes);

    if (recordWorkProgrammeAmendmentDetailsService.hasAmendmentDetails(scheduleWorkProgrammeApplicationDetail)) {
      return ReverseRouter.redirect(on(RecordWorkProgrammeAmendmentSummaryController.class)
          .renderForm(scheduleWorkProgrammeApplicationDetailId, null));
    }

    return ReverseRouter.redirect(on(SelectWorkProgrammeActivityController.class)
        .renderForm(scheduleWorkProgrammeApplicationDetailId, null));
  }

  private ModelAndView saveActivity(
      ScheduleWorkProgrammeApplicationDetail applicationDetail,
      UUID newWorkProgrammeActivityId,
      WorkProgrammeActivityForm form,
      BindingResult bindingResult,
      String cancelUrl
  ) {
    var licenceScheduleDetail = scheduleWorkProgrammeApplicationService
        .getCurrentScheduleDetailFromApplicationDetail(applicationDetail);

    if (!workProgrammeActivityFormValidator.isValid(form, bindingResult, licenceScheduleDetail)) {
      return getActivityModelAndView(form, applicationDetail, licenceScheduleDetail, cancelUrl);
    }

    recordWorkProgrammeAmendmentDetailsService.saveNewActivity(
        form, applicationDetail, licenceScheduleDetail, newWorkProgrammeActivityId);

    return ReverseRouter.redirect(on(RecordWorkProgrammeAmendmentSummaryController.class)
        .renderForm(applicationDetail.getId(), null));
  }

  private ModelAndView getActivityModelAndView(
      WorkProgrammeActivityForm form,
      ScheduleWorkProgrammeApplicationDetail applicationDetail,
      String cancelUrl
  ) {
    return getActivityModelAndView(
        form,
        applicationDetail,
        scheduleWorkProgrammeApplicationService.getCurrentScheduleDetailFromApplicationDetail(applicationDetail),
        cancelUrl);
  }

  private ModelAndView getActivityModelAndView(
      WorkProgrammeActivityForm form,
      ScheduleWorkProgrammeApplicationDetail applicationDetail,
      LicenceScheduleDetail licenceScheduleDetail,
      String cancelUrl
  ) {
    var licence = applicationDetail.getLicence();

    return new ModelAndView("lms/licence/schedule/createWorkProgrammeActivity")
        .addObject("form", form)
        .addObject("categoryRadioOptions", WorkProgrammeActivityCategory.getCategoriesForLicenceType(licence.getType()))
        .addObject("commitmentRadioOptions",
            DisplayableEnumOptionUtil.getDisplayableOptions(WorkProgrammeActivityCommitment.class))
        .addObject("activityDateRadioOptions", workProgrammeActivityFormService.getDateOptions(licenceScheduleDetail))
        .addObject("termOptions", licenceScheduleRelativeOptionsService.getScheduleTermOptions(licenceScheduleDetail))
        .addObject("phaseOptions", licenceScheduleRelativeOptionsService.getSchedulePhaseOptions(licenceScheduleDetail))
        .addObject("relativeOptions", licenceScheduleRelativeOptionsService.getRelativeEventOptions(licenceScheduleDetail))
        .addObject("cancelUrl", cancelUrl)
        .addObject("pageCaption", licenceService.getLicencePageCaption(licence));
  }

  private String getSummaryUrl(UUID applicationDetailId) {
    return ReverseRouter.route(on(RecordWorkProgrammeAmendmentSummaryController.class)
        .renderForm(applicationDetailId, null));
  }
}
