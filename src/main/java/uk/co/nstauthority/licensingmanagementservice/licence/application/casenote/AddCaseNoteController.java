package uk.co.nstauthority.licensingmanagementservice.licence.application.casenote;

import java.util.UUID;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
import uk.co.fivium.fileuploadlibrary.fds.FileDeleteResponse;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.application.ApplicationActionEndPoint;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.application.InvokingUserCanAccessApplication;
import uk.co.nstauthority.licensingmanagementservice.caseevent.casenote.CaseNoteForm;
import uk.co.nstauthority.licensingmanagementservice.caseevent.casenote.CaseNoteFormValidator;
import uk.co.nstauthority.licensingmanagementservice.caseevent.casenote.CaseNoteService;
import uk.co.nstauthority.licensingmanagementservice.fds.notificationbanner.NotificationBanner;
import uk.co.nstauthority.licensingmanagementservice.file.ApplicationFileUsage;
import uk.co.nstauthority.licensingmanagementservice.file.FileControllerHelperService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeHandler;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeHandlerRegistry;
import uk.co.nstauthority.licensingmanagementservice.licence.application.CommonApplicationAction;
import uk.co.nstauthority.licensingmanagementservice.licence.application.caseprocessing.OverviewTab;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@Controller
@RequestMapping("/application/{applicationType}/{applicationDetailId}/case-note")
@InvokingUserCanAccessApplication
@ApplicationActionEndPoint(CommonApplicationAction.ADD_CASE_NOTE)
public class AddCaseNoteController {

  static final String PAGE_TITLE = "Add a case note";

  private final CaseNoteService caseNoteService;
  private final CaseNoteFormValidator caseNoteFormValidator;
  private final FileControllerHelperService fileControllerHelperService;
  private final ApplicationTypeHandlerRegistry applicationTypeHandlerRegistry;

  public AddCaseNoteController(
      CaseNoteService caseNoteService,
      CaseNoteFormValidator caseNoteFormValidator,
      FileControllerHelperService fileControllerHelperService,
      ApplicationTypeHandlerRegistry applicationTypeHandlerRegistry
  ) {
    this.caseNoteService = caseNoteService;
    this.caseNoteFormValidator = caseNoteFormValidator;
    this.fileControllerHelperService = fileControllerHelperService;
    this.applicationTypeHandlerRegistry = applicationTypeHandlerRegistry;
  }

  @GetMapping
  public ModelAndView render(
      ApplicationType applicationType,
      @PathVariable UUID applicationDetailId
  ) {
    var handler = applicationTypeHandlerRegistry.getHandler(applicationType);
    var applicationDetail = handler.getDetail(applicationDetailId);
    return getModelAndView(applicationType, handler, applicationDetail, new CaseNoteForm());
  }

  @PostMapping
  ModelAndView save(
      ApplicationType applicationType,
      @PathVariable UUID applicationDetailId,
      @ModelAttribute("form") CaseNoteForm form,
      BindingResult bindingResult,
      RedirectAttributes redirectAttributes
  ) {
    var handler = applicationTypeHandlerRegistry.getHandler(applicationType);
    var applicationDetail = handler.getDetail(applicationDetailId);

    if (!caseNoteFormValidator.isValid(form, bindingResult)) {
      return getModelAndView(applicationType, handler, applicationDetail, form);
    }

    var application = applicationDetail.getApplication();
    caseNoteService.addCaseNote(application, form);

    NotificationBanner.newSuccessBanner()
        .withHeadingContent("Case note added on %s".formatted(application.getApplicationReference()))
        .applyTo(redirectAttributes);

    return ReverseRouter.redirectToUrl(handler.getOverviewUrl(applicationDetail, OverviewTab.CASE_EVENTS));
  }

  @GetMapping("/files/{fileId}")
  public ResponseEntity<InputStreamResource> downloadFile(
      @PathVariable UUID fileId,
      ApplicationType applicationType,
      @PathVariable UUID applicationDetailId,
      ServiceUserDetail userDetail
  ) {
    return fileControllerHelperService.download(fileId, AddCaseNoteController::fileNotOnUnsavedNote, userDetail);
  }

  @PostMapping("/files/delete/{fileId}")
  ResponseEntity<FileDeleteResponse> deleteFile(
      @PathVariable UUID fileId,
      ApplicationType applicationType,
      @PathVariable UUID applicationDetailId,
      ServiceUserDetail userDetail
  ) {
    return fileControllerHelperService.deleteUnlinked(fileId, userDetail);
  }

  // Files on a note being written are not linked yet, so a linked file never belongs to this page.
  private static ApplicationFileUsage fileNotOnUnsavedNote() {
    throw new ResponseStatusException(HttpStatus.NOT_FOUND, "File is not part of an unsaved case note");
  }

  private ModelAndView getModelAndView(
      ApplicationType applicationType,
      ApplicationTypeHandler handler,
      ApplicationDetail applicationDetail,
      CaseNoteForm form
  ) {
    var fileUploadAttributes = fileControllerHelperService.fileUploadComponentAttributes(
        form.getDocuments(),
        this.getClass(),
        controller -> controller.downloadFile(null, applicationType, applicationDetail.getId(), null),
        controller -> controller.deleteFile(null, applicationType, applicationDetail.getId(), null)
    );

    return new ModelAndView("lms/licence/application/addCaseNote")
        .addObject("pageTitle", PAGE_TITLE)
        .addObject("caption", applicationDetail.getApplication().getApplicationReference())
        .addObject("form", form)
        .addObject("fileUploadAttributes", fileUploadAttributes)
        .addObject("backUrl", handler.getOverviewUrl(applicationDetail, null));
  }
}
