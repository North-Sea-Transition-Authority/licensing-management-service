package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.InvokingUserCanStartApplication;
import uk.co.nstauthority.licensingmanagementservice.feedback.FeedbackController;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationService;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.workarea.WorkAreaController;

@Controller
@RequestMapping("licence-assignment-application/{licenceAssignmentApplicationDetailId}/review-and-submit")
@InvokingUserCanStartApplication
public class LicenceAssignmentApplicationReviewAndSubmitController {

  private final LicenceAssignmentApplicationStartJourneyService licenceAssignmentApplicationStartJourneyService;
  private final LicenceAssignmentApplicationSummarySectionService licenceAssignmentApplicationSummarySectionService;
  private final LicenceAssignmentApplicationService licenceAssignmentApplicationService;

  LicenceAssignmentApplicationReviewAndSubmitController(
      LicenceAssignmentApplicationStartJourneyService licenceAssignmentApplicationStartJourneyService,
      LicenceAssignmentApplicationSummarySectionService licenceAssignmentApplicationSummarySectionService,
      LicenceAssignmentApplicationService licenceAssignmentApplicationService
  ) {
    this.licenceAssignmentApplicationStartJourneyService = licenceAssignmentApplicationStartJourneyService;
    this.licenceAssignmentApplicationSummarySectionService = licenceAssignmentApplicationSummarySectionService;
    this.licenceAssignmentApplicationService = licenceAssignmentApplicationService;
  }

  @GetMapping
  public ModelAndView render(LicenceAssignmentApplicationDetail detail, ServiceUserDetail user) {
    licenceAssignmentApplicationStartJourneyService.verifyCanBeEditedOrThrow(detail);

    var taskListUrl = ReverseRouter.route(on(LicenceAssignmentApplicationTaskListController.class).render(detail, null));

    return new ModelAndView("lms/licence/assignmentapplication/reviewAndSubmit")
        .addObject("pageCaption", detail.getLicenceType().getDisplayName())
        .addObject("taskListUrl", taskListUrl)
        .addObject(
            "summarySections",
            licenceAssignmentApplicationSummarySectionService.getSummarySections(detail, user)
        )
        .addObject("userCanSubmit", licenceAssignmentApplicationStartJourneyService.userCanSubmit(detail, user));
  }

  @PostMapping
  ModelAndView submit(LicenceAssignmentApplicationDetail detail, ServiceUserDetail user) {
    licenceAssignmentApplicationStartJourneyService.verifyCanBeEditedOrThrow(detail);
    licenceAssignmentApplicationStartJourneyService.verifyCanBeSubmittedOrThrow(detail, user);

    // TODO LMS2-224: validation for when an application cant be submitted
    var application = licenceAssignmentApplicationService.submit(detail, user);

    return new ModelAndView("lms/licence/application/submissionConfirmation")
        .addObject("feedbackUrl", ReverseRouter.route(on(FeedbackController.class).getFeedback(null)))
        .addObject("workAreaUrl", ReverseRouter.route(on(WorkAreaController.class).getWorkArea(null, null)))
        .addObject("applicationReference", application.getApplicationReference());
  }
}
