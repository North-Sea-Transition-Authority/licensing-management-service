package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.InvokingUserCanStartApplication;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@Controller
@RequestMapping("licence-assignment-application/{licenceAssignmentApplicationDetailId}/task-list")
@InvokingUserCanStartApplication
public class LicenceAssignmentApplicationTaskListController {

  private final LicenceAssignmentApplicationStartJourneyService licenceAssignmentApplicationStartJourneyService;
  private final LicenceAssignmentApplicationTaskListService licenceAssignmentApplicationTaskListService;

  LicenceAssignmentApplicationTaskListController(
      LicenceAssignmentApplicationStartJourneyService licenceAssignmentApplicationStartJourneyService,
      LicenceAssignmentApplicationTaskListService licenceAssignmentApplicationTaskListService
  ) {
    this.licenceAssignmentApplicationStartJourneyService = licenceAssignmentApplicationStartJourneyService;
    this.licenceAssignmentApplicationTaskListService = licenceAssignmentApplicationTaskListService;
  }

  @GetMapping
  public ModelAndView render(LicenceAssignmentApplicationDetail detail, ServiceUserDetail user) {
    licenceAssignmentApplicationStartJourneyService.verifyDraftCanBeEditedOrThrow(detail);

    return new ModelAndView("lms/licence/assignmentapplication/taskList")
        .addObject("pageCaption", detail.getLicenceType().getDisplayName())
        .addObject("taskListSections", licenceAssignmentApplicationTaskListService.getSections(detail, user))
        .addObject(
            "deleteApplicationUrl",
            ReverseRouter.route(on(LicenceAssignmentApplicationDeleteController.class).renderForm(detail))
        );
  }

  @GetMapping("/not-available")
  public ModelAndView renderNotAvailable(
      LicenceAssignmentApplicationDetail detail,
      @RequestParam("section") String section
  ) {
    licenceAssignmentApplicationStartJourneyService.verifyDraftCanBeEditedOrThrow(detail);

    return new ModelAndView("lms/licence/assignmentapplication/notAvailable")
        .addObject("pageCaption", detail.getLicenceType().getDisplayName())
        .addObject("section", section)
        .addObject(
            "backUrl",
            ReverseRouter.route(on(LicenceAssignmentApplicationTaskListController.class).render(detail, null))
        );
  }
}
