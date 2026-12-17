package uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.sendback;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import java.util.UUID;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.scheduleworkprogrammeapplication.InvokingUserCanAccessScheduleApplication;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.scheduleworkprogrammeapplication.ScheduleAmendmentApplicationHasStatus;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationActionEndPointInterceptorRule.ActionEndPoint;
import uk.co.nstauthority.licensingmanagementservice.fds.notificationbanner.NotificationBanner;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.ScheduleWorkProgrammeApplicationOverviewController;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.action.ScheduleWorkProgrammeApplicationActionItem;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.workarea.WorkAreaController;

@Controller
@RequestMapping("licence/schedule-work-programme-application/{scheduleWorkProgrammeApplicationDetailId}")
@InvokingUserCanAccessScheduleApplication
public class SendBackDecisionController {

  static final String RECORD_DECISION_PAGE_TITLE = pageTitle("record decision");
  static final String ISSUE_DECISION_PAGE_TITLE = pageTitle("issue decision");

  private final SendBackDecisionService sendBackDecisionService;

  public SendBackDecisionController(SendBackDecisionService sendBackDecisionService) {
    this.sendBackDecisionService = sendBackDecisionService;
  }

  @GetMapping("/send-back-to-record-decision")
  @ScheduleAmendmentApplicationHasStatus(ApplicationStatus.ISSUE_DECISION)
  @ActionEndPoint(ScheduleWorkProgrammeApplicationActionItem.SEND_BACK_TO_RECORD_DECISION)
  public ModelAndView renderSendBackToRecordDecision(
      @PathVariable UUID scheduleWorkProgrammeApplicationDetailId,
      ScheduleWorkProgrammeApplicationDetail applicationDetail
  ) {
    return confirmationPage(applicationDetail, RECORD_DECISION_PAGE_TITLE);
  }

  @PostMapping("/send-back-to-record-decision")
  @ScheduleAmendmentApplicationHasStatus(ApplicationStatus.ISSUE_DECISION)
  @ActionEndPoint(ScheduleWorkProgrammeApplicationActionItem.SEND_BACK_TO_RECORD_DECISION)
  ModelAndView sendBackToRecordDecision(
      @PathVariable UUID scheduleWorkProgrammeApplicationDetailId,
      ScheduleWorkProgrammeApplicationDetail applicationDetail,
      RedirectAttributes redirectAttributes
  ) {
    sendBackDecisionService.sendBackToRecordDecision(applicationDetail);
    return redirectToWorkArea(applicationDetail, "record decision", redirectAttributes);
  }

  @GetMapping("/send-back-to-issue-decision")
  @ScheduleAmendmentApplicationHasStatus(ApplicationStatus.DSP_UPLOADED)
  @ActionEndPoint(ScheduleWorkProgrammeApplicationActionItem.SEND_BACK_TO_ISSUE_DECISION)
  public ModelAndView renderSendBackToIssueDecision(
      @PathVariable UUID scheduleWorkProgrammeApplicationDetailId,
      ScheduleWorkProgrammeApplicationDetail applicationDetail
  ) {
    return confirmationPage(applicationDetail, ISSUE_DECISION_PAGE_TITLE);
  }

  @PostMapping("/send-back-to-issue-decision")
  @ScheduleAmendmentApplicationHasStatus(ApplicationStatus.DSP_UPLOADED)
  @ActionEndPoint(ScheduleWorkProgrammeApplicationActionItem.SEND_BACK_TO_ISSUE_DECISION)
  ModelAndView sendBackToIssueDecision(
      @PathVariable UUID scheduleWorkProgrammeApplicationDetailId,
      ScheduleWorkProgrammeApplicationDetail applicationDetail,
      RedirectAttributes redirectAttributes
  ) {
    sendBackDecisionService.sendBackToIssueDecision(applicationDetail);
    return redirectToWorkArea(applicationDetail, "issue decision", redirectAttributes);
  }

  private static String pageTitle(String destination) {
    return "Are you sure you want to send this application back to %s?".formatted(destination);
  }

  private static ModelAndView confirmationPage(ScheduleWorkProgrammeApplicationDetail applicationDetail, String pageTitle) {
    return new ModelAndView("lms/licence/scheduleWorkProgrammeApplication/sendBackConfirmation")
        .addObject("pageTitle", pageTitle)
        .addObject("caption", applicationDetail.getScheduleWorkProgrammeApplication().getApplicationReference())
        .addObject("cancelUrl", ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
            .renderOverview(applicationDetail.getId(), null, null, null, null)));
  }

  private static ModelAndView redirectToWorkArea(
      ScheduleWorkProgrammeApplicationDetail applicationDetail,
      String destination,
      RedirectAttributes redirectAttributes
  ) {
    NotificationBanner.newSuccessBanner()
        .withHeadingContent("Application %s sent back to %s".formatted(
            applicationDetail.getScheduleWorkProgrammeApplication().getApplicationReference(), destination))
        .applyTo(redirectAttributes);

    return ReverseRouter.redirect(on(WorkAreaController.class).getWorkArea(null, null));
  }
}
