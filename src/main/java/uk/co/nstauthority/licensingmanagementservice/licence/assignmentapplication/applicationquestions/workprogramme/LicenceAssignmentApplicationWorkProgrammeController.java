package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.workprogramme;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.InvokingUserCanStartApplication;
import uk.co.nstauthority.licensingmanagementservice.fds.notificationbanner.NotificationBanner;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney.LicenceAssignmentApplicationStartJourneyService;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney.LicenceAssignmentApplicationTaskListController;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@Controller
@RequestMapping("licence-assignment-application/{licenceAssignmentApplicationDetailId}/work-programme")
@InvokingUserCanStartApplication
public class LicenceAssignmentApplicationWorkProgrammeController {

  private final LicenceAssignmentApplicationStartJourneyService licenceAssignmentApplicationStartJourneyService;
  private final LicenceAssignmentApplicationWorkProgrammeService workProgrammeService;
  private final LicenceAssignmentApplicationWorkProgrammeFormValidator formValidator;

  LicenceAssignmentApplicationWorkProgrammeController(
      LicenceAssignmentApplicationStartJourneyService licenceAssignmentApplicationStartJourneyService,
      LicenceAssignmentApplicationWorkProgrammeService workProgrammeService,
      LicenceAssignmentApplicationWorkProgrammeFormValidator formValidator
  ) {
    this.licenceAssignmentApplicationStartJourneyService = licenceAssignmentApplicationStartJourneyService;
    this.workProgrammeService = workProgrammeService;
    this.formValidator = formValidator;
  }

  @GetMapping
  public ModelAndView render(LicenceAssignmentApplicationDetail detail) {
    licenceAssignmentApplicationStartJourneyService.verifyCanBeEditedOrThrow(detail);
    return getModelAndView(detail, workProgrammeService.getForm(detail));
  }

  @PostMapping
  ModelAndView save(
      LicenceAssignmentApplicationDetail detail,
      @ModelAttribute("form") LicenceAssignmentApplicationWorkProgrammeForm form,
      BindingResult bindingResult,
      RedirectAttributes redirectAttributes
  ) {
    licenceAssignmentApplicationStartJourneyService.verifyCanBeEditedOrThrow(detail);
    if (!formValidator.isValid(form, bindingResult)) {
      return getModelAndView(detail, form);
    }

    workProgrammeService.save(detail, form);
    NotificationBanner.newSuccessBannerWithHeader("Work programme details saved", redirectAttributes);

    return ReverseRouter.redirect(on(LicenceAssignmentApplicationTaskListController.class).render(detail, null));
  }

  private ModelAndView getModelAndView(LicenceAssignmentApplicationDetail detail,
                                       LicenceAssignmentApplicationWorkProgrammeForm form) {
    return new ModelAndView("lms/licence/assignmentapplication/applicationquestions/workprogramme/workProgramme")
        .addObject("pageCaption", detail.getLicenceType().getDisplayName())
        .addObject("form", form)
        .addObject(
            "backUrl",
            ReverseRouter.route(on(LicenceAssignmentApplicationTaskListController.class).render(detail, null))
        );
  }

}
