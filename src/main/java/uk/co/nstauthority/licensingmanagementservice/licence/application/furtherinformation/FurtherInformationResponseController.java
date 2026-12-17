package uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.application.InvokingUserCanRespondToFurtherInformationRequest;
import uk.co.nstauthority.licensingmanagementservice.fds.notificationbanner.NotificationBanner;
import uk.co.nstauthority.licensingmanagementservice.file.FileControllerHelperService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeHandler;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeHandlerRegistry;
import uk.co.nstauthority.licensingmanagementservice.licence.application.caseprocessing.OverviewTab;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@Controller
@RequestMapping(
    "/application/{applicationType}/{applicationDetailId}/further-information-request/{furtherInformationRequestId}/respond"
)
@InvokingUserCanRespondToFurtherInformationRequest
public class FurtherInformationResponseController {

  static final String PAGE_TITLE = "Respond to further information request";

  private final FurtherInformationRequestService furtherInformationRequestService;
  private final FurtherInformationResponseFormValidator formValidator;
  private final FileControllerHelperService fileControllerHelperService;
  private final ApplicationTypeHandlerRegistry applicationTypeHandlerRegistry;

  public FurtherInformationResponseController(
      FurtherInformationRequestService furtherInformationRequestService,
      FurtherInformationResponseFormValidator formValidator,
      FileControllerHelperService fileControllerHelperService,
      ApplicationTypeHandlerRegistry applicationTypeHandlerRegistry
  ) {
    this.furtherInformationRequestService = furtherInformationRequestService;
    this.formValidator = formValidator;
    this.fileControllerHelperService = fileControllerHelperService;
    this.applicationTypeHandlerRegistry = applicationTypeHandlerRegistry;
  }

  @GetMapping
  public ModelAndView render(
      ApplicationType applicationType,
      @PathVariable UUID applicationDetailId,
      @PathVariable UUID furtherInformationRequestId
  ) {
    var handler = applicationTypeHandlerRegistry.getHandler(applicationType);
    var applicationDetail = handler.getDetail(applicationDetailId);
    var request = getRequest(applicationDetail, furtherInformationRequestId);
    return getModelAndView(applicationType, request, handler, applicationDetail, new FurtherInformationResponseForm());
  }

  @PostMapping
  ModelAndView save(
      ApplicationType applicationType,
      @PathVariable UUID applicationDetailId,
      @PathVariable UUID furtherInformationRequestId,
      @ModelAttribute("form") FurtherInformationResponseForm form,
      BindingResult bindingResult,
      ServiceUserDetail user,
      RedirectAttributes redirectAttributes
  ) {
    var handler = applicationTypeHandlerRegistry.getHandler(applicationType);
    var applicationDetail = handler.getDetail(applicationDetailId);

    var request = getRequest(applicationDetail, furtherInformationRequestId);

    if (!formValidator.isValid(form, bindingResult)) {
      return getModelAndView(applicationType, request, handler, applicationDetail, form);
    }

    furtherInformationRequestService.saveResponse(applicationDetail, request, form, user);

    NotificationBanner.newSuccessBanner()
        .withHeadingContent("Further information request response on %s submitted".formatted(
            applicationDetail.getApplication().getApplicationReference()))
        .applyTo(redirectAttributes);

    return ReverseRouter.redirectToUrl(
        handler.getOverviewUrl(applicationDetail, OverviewTab.FURTHER_INFORMATION_REQUESTS));
  }

  private FurtherInformationRequest getRequest(ApplicationDetail applicationDetail, UUID furtherInformationRequestId) {
    return furtherInformationRequestService
        .findRequestOnApplication(furtherInformationRequestId, applicationDetail.getApplication().getId())
        .orElseThrow(() -> new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "No further information request with id %s".formatted(furtherInformationRequestId)
        ));
  }

  private ModelAndView getModelAndView(
      ApplicationType applicationType,
      FurtherInformationRequest request,
      ApplicationTypeHandler handler,
      ApplicationDetail applicationDetail,
      FurtherInformationResponseForm form
  ) {
    var fileUploadAttributes = fileControllerHelperService.fileUploadComponentAttributes(
        form.getDocuments(),
        FurtherInformationResponseFileController.class,
        controller -> controller.download(
            applicationType, applicationDetail.getId(), request.getId(), null, null),
        controller -> controller.delete(
            applicationType, applicationDetail.getId(), request.getId(), null, null)
    );

    return new ModelAndView("lms/licence/application/furtherInformationResponse")
        .addObject("pageTitle", PAGE_TITLE)
        .addObject("requestSummaryCard", furtherInformationRequestService.getRequestDetailsSummaryCard(request))
        .addObject("caption", applicationDetail.getApplication().getApplicationReference())
        .addObject("form", form)
        .addObject("fileUploadAttributes", fileUploadAttributes)
        .addObject("backUrl", handler.getOverviewUrl(applicationDetail, OverviewTab.FURTHER_INFORMATION_REQUESTS));
  }
}
