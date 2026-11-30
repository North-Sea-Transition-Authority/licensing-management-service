package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.InvokingUserCanStartApplication;
import uk.co.nstauthority.licensingmanagementservice.breadcrumbs.Breadcrumbs;
import uk.co.nstauthority.licensingmanagementservice.breadcrumbs.BreadcrumbsUtil;
import uk.co.nstauthority.licensingmanagementservice.fds.notificationbanner.NotificationBanner;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationService;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.workarea.WorkAreaController;

@Controller
@RequestMapping("licence-assignment-application/{licenceAssignmentApplicationDetailId}/delete")
@InvokingUserCanStartApplication
public class LicenceAssignmentApplicationDeleteController {

  private final LicenceAssignmentApplicationStartJourneyService licenceAssignmentApplicationStartJourneyService;
  private final LicenceAssignmentApplicationService licenceAssignmentApplicationService;

  LicenceAssignmentApplicationDeleteController(
      LicenceAssignmentApplicationStartJourneyService licenceAssignmentApplicationStartJourneyService,
      LicenceAssignmentApplicationService licenceAssignmentApplicationService
  ) {
    this.licenceAssignmentApplicationStartJourneyService = licenceAssignmentApplicationStartJourneyService;
    this.licenceAssignmentApplicationService = licenceAssignmentApplicationService;
  }

  @GetMapping
  public ModelAndView renderForm(LicenceAssignmentApplicationDetail detail) {
    licenceAssignmentApplicationStartJourneyService.verifyDraftCanBeEditedOrThrow(detail);

    var taskListUrl = ReverseRouter.route(on(LicenceAssignmentApplicationTaskListController.class)
        .render(detail, null));

    var modelAndView = new ModelAndView("lms/licence/assignmentapplication/deleteConfirmation")
        .addObject("cancelUrl", taskListUrl)
        .addObject("actionUrl", ReverseRouter.route(on(LicenceAssignmentApplicationDeleteController.class)
            .delete(detail, null)));

    var breadcrumbs = Breadcrumbs.builder("Are you sure you want to delete this application?")
        .addWorkAreaBreadcrumb()
        .addTaskListBreadcrumb(taskListUrl)
        .build();

    BreadcrumbsUtil.addBreadcrumbsToModel(modelAndView, breadcrumbs);
    return modelAndView;
  }

  @PostMapping
  public ModelAndView delete(LicenceAssignmentApplicationDetail detail, RedirectAttributes redirectAttributes) {
    licenceAssignmentApplicationStartJourneyService.verifyDraftCanBeEditedOrThrow(detail);
    licenceAssignmentApplicationService.deleteDraft(detail);

    NotificationBanner.newSuccessBannerWithHeader(
        String.format("%s has been deleted", ApplicationType.LICENCE_ASSIGNMENT_APPLICATION.getDisplayName()),
        redirectAttributes
    );
    return ReverseRouter.redirect(on(WorkAreaController.class).getWorkArea(null, null));
  }
}
