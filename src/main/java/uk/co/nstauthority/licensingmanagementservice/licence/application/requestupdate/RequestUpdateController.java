package uk.co.nstauthority.licensingmanagementservice.licence.application.requestupdate;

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
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.application.ApplicationActionEndPoint;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.application.InvokingUserCanAccessApplication;
import uk.co.nstauthority.licensingmanagementservice.fds.notificationbanner.NotificationBanner;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeHandler;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeHandlerRegistry;
import uk.co.nstauthority.licensingmanagementservice.licence.application.CommonApplicationAction;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@Controller
@RequestMapping("/application/{applicationType}/{applicationDetailId}/request-update")
@InvokingUserCanAccessApplication
@ApplicationActionEndPoint(CommonApplicationAction.REQUEST_UPDATE)
public class RequestUpdateController {

  static final String PAGE_TITLE = "Updates and FIRs";

  private final RequestUpdateService requestUpdateService;
  private final RequestUpdateFormValidator requestUpdateFormValidator;
  private final ApplicationTypeHandlerRegistry applicationTypeHandlerRegistry;

  public RequestUpdateController(
      RequestUpdateService requestUpdateService,
      RequestUpdateFormValidator requestUpdateFormValidator,
      ApplicationTypeHandlerRegistry applicationTypeHandlerRegistry
  ) {
    this.requestUpdateService = requestUpdateService;
    this.requestUpdateFormValidator = requestUpdateFormValidator;
    this.applicationTypeHandlerRegistry = applicationTypeHandlerRegistry;
  }

  @GetMapping
  public ModelAndView render(
      ApplicationType applicationType,
      @PathVariable UUID applicationDetailId
  ) {
    var handler = applicationTypeHandlerRegistry.getHandler(applicationType);
    var applicationDetail = handler.getDetail(applicationDetailId);
    return getModelAndView(handler, applicationDetail, new RequestUpdateForm());
  }

  @PostMapping
  ModelAndView save(
      ApplicationType applicationType,
      @PathVariable UUID applicationDetailId,
      @ModelAttribute("form") RequestUpdateForm form,
      BindingResult bindingResult,
      ServiceUserDetail user,
      RedirectAttributes redirectAttributes
  ) {
    var handler = applicationTypeHandlerRegistry.getHandler(applicationType);
    var applicationDetail = handler.getDetail(applicationDetailId);

    if (!requestUpdateFormValidator.isValid(form, bindingResult)) {
      return getModelAndView(handler, applicationDetail, form);
    }

    requestUpdateService.requestUpdate(handler, applicationDetail, form, user);

    var bannerSubject = form.getRequestType() == UpdateRequestType.FURTHER_INFORMATION_REQUEST
        ? "FIR"
        : "Update";

    NotificationBanner.newSuccessBanner()
        .withHeadingContent("%s requested on %s".formatted(
            bannerSubject,
            applicationDetail.getApplication().getApplicationReference()))
        .applyTo(redirectAttributes);

    return ReverseRouter.redirectToUrl(handler.getOverviewUrl(applicationDetail, null));
  }

  private ModelAndView getModelAndView(
      ApplicationTypeHandler handler,
      ApplicationDetail applicationDetail,
      RequestUpdateForm form
  ) {
    return new ModelAndView("lms/licence/application/requestUpdate")
        .addObject("pageTitle", PAGE_TITLE)
        .addObject("caption", applicationDetail.getApplication().getApplicationReference())
        .addObject("form", form)
        .addObject("requestTypes", UpdateRequestType.getOptions())
        .addObject("backUrl", handler.getOverviewUrl(applicationDetail, null));
  }
}
