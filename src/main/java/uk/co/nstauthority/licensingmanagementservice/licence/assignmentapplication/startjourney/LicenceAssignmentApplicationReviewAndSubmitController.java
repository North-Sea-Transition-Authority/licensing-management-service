package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.InvokingUserCanStartApplication;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@Controller
@RequestMapping("licence-assignment-application/{licenceAssignmentApplicationDetailId}/review-and-submit")
@InvokingUserCanStartApplication
public class LicenceAssignmentApplicationReviewAndSubmitController {

  private final LicenceAssignmentApplicationStartJourneyService licenceAssignmentApplicationStartJourneyService;
  private final LicenceAssignmentApplicationSummarySectionService licenceAssignmentApplicationSummarySectionService;

  LicenceAssignmentApplicationReviewAndSubmitController(
      LicenceAssignmentApplicationStartJourneyService licenceAssignmentApplicationStartJourneyService,
      LicenceAssignmentApplicationSummarySectionService licenceAssignmentApplicationSummarySectionService
  ) {
    this.licenceAssignmentApplicationStartJourneyService = licenceAssignmentApplicationStartJourneyService;
    this.licenceAssignmentApplicationSummarySectionService = licenceAssignmentApplicationSummarySectionService;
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
        );
  }
}
