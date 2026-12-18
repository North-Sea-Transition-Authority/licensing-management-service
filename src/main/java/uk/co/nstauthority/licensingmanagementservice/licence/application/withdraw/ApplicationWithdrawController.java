package uk.co.nstauthority.licensingmanagementservice.licence.application.withdraw;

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
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.application.ApplicationActionEndPoint;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.application.InvokingUserCanAccessApplication;
import uk.co.nstauthority.licensingmanagementservice.fds.notificationbanner.NotificationBanner;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeHandler;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeHandlerRegistry;
import uk.co.nstauthority.licensingmanagementservice.licence.application.CommonApplicationAction;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.workarea.WorkAreaController;

@Controller
@RequestMapping("/application/{applicationType}/{applicationDetailId}/withdraw")
@InvokingUserCanAccessApplication
@ApplicationActionEndPoint(CommonApplicationAction.WITHDRAW)
public class ApplicationWithdrawController {

  private final ApplicationWithdrawService applicationWithdrawService;
  private final ApplicationWithdrawReasonValidator applicationWithdrawReasonValidator;
  private final ApplicationTypeHandlerRegistry applicationTypeHandlerRegistry;
  private final LicenceService licenceService;

  public ApplicationWithdrawController(
      ApplicationWithdrawService applicationWithdrawService,
      ApplicationWithdrawReasonValidator applicationWithdrawReasonValidator,
      ApplicationTypeHandlerRegistry applicationTypeHandlerRegistry,
      LicenceService licenceService
  ) {
    this.applicationWithdrawService = applicationWithdrawService;
    this.applicationWithdrawReasonValidator = applicationWithdrawReasonValidator;
    this.applicationTypeHandlerRegistry = applicationTypeHandlerRegistry;
    this.licenceService = licenceService;
  }

  @GetMapping
  public ModelAndView render(
      ApplicationType applicationType,
      @PathVariable UUID applicationDetailId
  ) {
    var handler = applicationTypeHandlerRegistry.getHandler(applicationType);
    var applicationDetail = handler.getDetail(applicationDetailId);
    return getModelAndView(handler, applicationDetail, new ApplicationWithdrawReasonForm());
  }

  @PostMapping
  ModelAndView withdraw(
      ApplicationType applicationType,
      @PathVariable UUID applicationDetailId,
      @ModelAttribute("form") ApplicationWithdrawReasonForm form,
      BindingResult bindingResult,
      RedirectAttributes redirectAttributes
  ) {
    var handler = applicationTypeHandlerRegistry.getHandler(applicationType);
    var applicationDetail = handler.getDetail(applicationDetailId);

    if (!applicationWithdrawReasonValidator.isValid(bindingResult)) {
      return getModelAndView(handler, applicationDetail, form);
    }

    applicationWithdrawService.withdraw(handler, applicationDetail, form.getReasonForWithdrawal());

    NotificationBanner.newSuccessBannerWithHeader(
        "%s %s for licence %s has been withdrawn".formatted(
            applicationType.getDisplayName(),
            applicationDetail.getApplication().getApplicationReference(),
            applicationDetail.getLicence().getLicenceReference()
        ),
        redirectAttributes
    );

    return ReverseRouter.redirect(on(WorkAreaController.class).getWorkArea(null, null));
  }

  private ModelAndView getModelAndView(
      ApplicationTypeHandler handler,
      ApplicationDetail applicationDetail,
      ApplicationWithdrawReasonForm form
  ) {
    var pageCaption = licenceService.getApplicationPageCaption(
        applicationDetail.getLicence(),
        applicationDetail.getApplication().getApplicationReference()
    );

    return new ModelAndView("lms/licence/application/withdrawApplication")
        .addObject("form", form)
        .addObject("pageCaption", pageCaption)
        .addObject("cancelUrl", handler.getOverviewUrl(applicationDetail, null));
  }
}
