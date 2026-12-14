package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.transactionbackground;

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
@RequestMapping("licence-assignment-application/{licenceAssignmentApplicationDetailId}/transaction-background")
@InvokingUserCanStartApplication
public class LicenceAssignmentApplicationTransactionBackgroundController {

  private final LicenceAssignmentApplicationStartJourneyService licenceAssignmentApplicationStartJourneyService;
  private final LicenceAssignmentApplicationTransactionBackgroundService transactionBackgroundService;
  private final LicenceAssignmentApplicationTransactionBackgroundFormValidator formValidator;

  LicenceAssignmentApplicationTransactionBackgroundController(
      LicenceAssignmentApplicationStartJourneyService licenceAssignmentApplicationStartJourneyService,
      LicenceAssignmentApplicationTransactionBackgroundService transactionBackgroundService,
      LicenceAssignmentApplicationTransactionBackgroundFormValidator formValidator
  ) {
    this.licenceAssignmentApplicationStartJourneyService = licenceAssignmentApplicationStartJourneyService;
    this.transactionBackgroundService = transactionBackgroundService;
    this.formValidator = formValidator;
  }

  @GetMapping
  public ModelAndView render(LicenceAssignmentApplicationDetail detail) {
    licenceAssignmentApplicationStartJourneyService.verifyCanBeEditedOrThrow(detail);
    return getModelAndView(detail, transactionBackgroundService.getForm(detail));
  }

  @PostMapping
  ModelAndView save(
      LicenceAssignmentApplicationDetail detail,
      @ModelAttribute("form") LicenceAssignmentApplicationTransactionBackgroundForm form,
      BindingResult bindingResult,
      RedirectAttributes redirectAttributes
  ) {
    licenceAssignmentApplicationStartJourneyService.verifyCanBeEditedOrThrow(detail);
    if (!formValidator.isValid(form, bindingResult)) {
      return getModelAndView(detail, form);
    }

    transactionBackgroundService.save(detail, form);
    NotificationBanner.newSuccessBannerWithHeader("Transaction background and legal arrangements saved", redirectAttributes);

    return ReverseRouter.redirect(on(LicenceAssignmentApplicationTaskListController.class).render(detail, null));
  }

  private ModelAndView getModelAndView(LicenceAssignmentApplicationDetail detail,
                                       LicenceAssignmentApplicationTransactionBackgroundForm form) {
    return new ModelAndView("lms/licence/assignmentapplication/applicationquestions/transactionbackground/transactionBackground")
        .addObject("pageCaption", detail.getLicenceType().getDisplayName())
        .addObject("form", form)
        .addObject(
            "backUrl",
            ReverseRouter.route(on(LicenceAssignmentApplicationTaskListController.class).render(detail, null))
        );
  }

}
