package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.assignmentdetails;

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
@RequestMapping("licence-assignment-application/{licenceAssignmentApplicationDetailId}/assignment-details")
@InvokingUserCanStartApplication
public class LicenceAssignmentApplicationAssignmentDetailsController {

  private final LicenceAssignmentApplicationStartJourneyService licenceAssignmentApplicationStartJourneyService;
  private final LicenceAssignmentApplicationAssignmentDetailsService assignmentDetailsService;
  private final LicenceAssignmentApplicationAssignmentDetailsFormValidator formValidator;

  LicenceAssignmentApplicationAssignmentDetailsController(
      LicenceAssignmentApplicationStartJourneyService licenceAssignmentApplicationStartJourneyService,
      LicenceAssignmentApplicationAssignmentDetailsService assignmentDetailsService,
      LicenceAssignmentApplicationAssignmentDetailsFormValidator formValidator
  ) {
    this.licenceAssignmentApplicationStartJourneyService = licenceAssignmentApplicationStartJourneyService;
    this.assignmentDetailsService = assignmentDetailsService;
    this.formValidator = formValidator;
  }

  @GetMapping
  public ModelAndView render(LicenceAssignmentApplicationDetail detail) {
    licenceAssignmentApplicationStartJourneyService.verifyCanBeEditedOrThrow(detail);
    return getModelAndView(
        detail,
        LicenceAssignmentApplicationAssignmentDetailsForm.from(detail),
        assignmentDetailsService.counterpartyDeedApplies(detail)
    );
  }

  @PostMapping
  ModelAndView save(
      LicenceAssignmentApplicationDetail detail,
      @ModelAttribute("form") LicenceAssignmentApplicationAssignmentDetailsForm form,
      BindingResult bindingResult,
      RedirectAttributes redirectAttributes
  ) {
    licenceAssignmentApplicationStartJourneyService.verifyCanBeEditedOrThrow(detail);
    var counterpartyDeedApplies = assignmentDetailsService.counterpartyDeedApplies(detail);
    if (!formValidator.isValid(form, bindingResult, counterpartyDeedApplies)) {
      return getModelAndView(detail, form, counterpartyDeedApplies);
    }

    assignmentDetailsService.save(detail, form);
    NotificationBanner.newSuccessBannerWithHeader("Assignment details saved", redirectAttributes);

    return ReverseRouter.redirect(on(LicenceAssignmentApplicationTaskListController.class).render(detail, null));
  }

  private ModelAndView getModelAndView(LicenceAssignmentApplicationDetail detail,
                                       LicenceAssignmentApplicationAssignmentDetailsForm form,
                                       boolean counterpartyDeedApplies) {
    return new ModelAndView("lms/licence/assignmentapplication/applicationquestions/assignmentdetails/assignmentDetails")
        .addObject("pageCaption", detail.getLicenceType().getDisplayName())
        .addObject("form", form)
        .addObject("counterpartyDeedApplies", counterpartyDeedApplies)
        .addObject(
            "backUrl",
            ReverseRouter.route(on(LicenceAssignmentApplicationTaskListController.class).render(detail, null))
        );
  }

}
