package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.supportinginformation;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import java.util.UUID;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;
import uk.co.fivium.fileuploadlibrary.fds.FileDeleteResponse;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.InvokingUserCanStartApplication;
import uk.co.nstauthority.licensingmanagementservice.file.FileControllerHelperService;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney.LicenceAssignmentApplicationStartJourneyService;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney.LicenceAssignmentApplicationTaskListController;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@Controller
@RequestMapping("licence-assignment-application/{licenceAssignmentApplicationDetailId}/supporting-information")
@InvokingUserCanStartApplication
public class LicenceAssignmentApplicationSupportingInformationController {

  private final LicenceAssignmentApplicationStartJourneyService licenceAssignmentApplicationStartJourneyService;
  private final LicenceAssignmentApplicationSupportingInformationService supportingInformationService;
  private final LicenceAssignmentApplicationSupportingInformationFormValidator formValidator;
  private final FileControllerHelperService fileControllerHelperService;

  LicenceAssignmentApplicationSupportingInformationController(
      LicenceAssignmentApplicationStartJourneyService licenceAssignmentApplicationStartJourneyService,
      LicenceAssignmentApplicationSupportingInformationService supportingInformationService,
      LicenceAssignmentApplicationSupportingInformationFormValidator formValidator,
      FileControllerHelperService fileControllerHelperService
  ) {
    this.licenceAssignmentApplicationStartJourneyService = licenceAssignmentApplicationStartJourneyService;
    this.supportingInformationService = supportingInformationService;
    this.formValidator = formValidator;
    this.fileControllerHelperService = fileControllerHelperService;
  }

  @GetMapping
  public ModelAndView render(LicenceAssignmentApplicationDetail detail) {
    licenceAssignmentApplicationStartJourneyService.verifyCanBeEditedOrThrow(detail);
    return getModelAndView(detail, supportingInformationService.getForm(detail));
  }

  @PostMapping
  ModelAndView save(
      LicenceAssignmentApplicationDetail detail,
      @ModelAttribute("form") LicenceAssignmentApplicationSupportingInformationForm form,
      BindingResult bindingResult
  ) {
    licenceAssignmentApplicationStartJourneyService.verifyCanBeEditedOrThrow(detail);
    if (!formValidator.isValid(form, bindingResult)) {
      return getModelAndView(detail, form);
    }

    supportingInformationService.save(detail, form);

    return ReverseRouter.redirect(on(LicenceAssignmentApplicationTaskListController.class).render(detail, null));
  }

  @GetMapping("/files/{fileId}")
  public ResponseEntity<InputStreamResource> downloadFile(
      LicenceAssignmentApplicationDetail detail,
      @PathVariable UUID fileId,
      ServiceUserDetail user
  ) {
    licenceAssignmentApplicationStartJourneyService.verifyCanBeEditedOrThrow(detail);
    return fileControllerHelperService.download(
        fileId,
        () -> LicenceAssignmentApplicationSupportingInformationFileUsage.fromApplication(detail),
        user
    );
  }

  @PostMapping("/files/delete/{fileId}")
  ResponseEntity<FileDeleteResponse> deleteFile(
      LicenceAssignmentApplicationDetail detail,
      @PathVariable UUID fileId,
      ServiceUserDetail user
  ) {
    licenceAssignmentApplicationStartJourneyService.verifyCanBeEditedOrThrow(detail);
    return fileControllerHelperService.delete(
        fileId,
        () -> LicenceAssignmentApplicationSupportingInformationFileUsage.fromApplication(detail),
        user
    );
  }

  private ModelAndView getModelAndView(LicenceAssignmentApplicationDetail detail,
                                       LicenceAssignmentApplicationSupportingInformationForm form) {
    return new ModelAndView("lms/licence/assignmentapplication/applicationquestions/supportinginformation/supportingInformation")
        .addObject("pageCaption", detail.getLicenceType().getDisplayName())
        .addObject("form", form)
        .addObject("hasOperatorChange", supportingInformationService.hasOperatorChange(detail))
        .addObject(
            "fileUploadAttributes",
            fileControllerHelperService.fileUploadComponentAttributes(
                form.getDocuments(),
                this.getClass(),
                controller -> controller.downloadFile(detail, null, null),
                controller -> controller.deleteFile(detail, null, null)
            )
        )
        .addObject(
            "backUrl",
            ReverseRouter.route(on(LicenceAssignmentApplicationTaskListController.class).render(detail, null))
        );
  }

}
