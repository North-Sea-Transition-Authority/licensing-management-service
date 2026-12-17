package uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.uploaddsp;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import uk.co.fivium.fileuploadlibrary.fds.FileDeleteResponse;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.scheduleworkprogrammeapplication.InvokingUserCanAccessScheduleApplication;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.scheduleworkprogrammeapplication.ScheduleAmendmentApplicationHasStatus;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationActionEndPointInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.fds.notificationbanner.NotificationBanner;
import uk.co.nstauthority.licensingmanagementservice.file.FileControllerHelperService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.ScheduleWorkProgrammeApplicationOverviewController;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.action.ScheduleWorkProgrammeApplicationActionItem;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@Controller
@RequestMapping(
    "licence/schedule-work-programme-application/{scheduleWorkProgrammeApplicationDetailId}/upload-dsp")
@ScheduleAmendmentApplicationHasStatus({
    ApplicationStatus.SUBMITTED, ApplicationStatus.DSP_UPLOADED, ApplicationStatus.DRAFT_DECISION})
@InvokingUserCanAccessScheduleApplication
@ScheduleWorkProgrammeApplicationActionEndPointInterceptorRule.ActionEndPoint(
    ScheduleWorkProgrammeApplicationActionItem.UPLOAD_DSP)
public class UploadDspController {

  static final String PAGE_TITLE = "Upload DSP";

  private final UploadDspService uploadDspService;
  private final UploadDspFormValidator uploadDspFormValidator;
  private final FileControllerHelperService fileControllerHelperService;

  public UploadDspController(
      UploadDspService uploadDspService,
      UploadDspFormValidator uploadDspFormValidator,
      FileControllerHelperService fileControllerHelperService
  ) {
    this.uploadDspService = uploadDspService;
    this.uploadDspFormValidator = uploadDspFormValidator;
    this.fileControllerHelperService = fileControllerHelperService;
  }

  @GetMapping
  public ModelAndView render(
      @PathVariable UUID scheduleWorkProgrammeApplicationDetailId,
      ScheduleWorkProgrammeApplicationDetail applicationDetail
  ) {
    var form = hasExistingDsp(applicationDetail)
        ? new UploadDspForm()
        : uploadDspService.getFormForApplication(applicationDetail);
    return getModelAndView(applicationDetail, form);
  }

  @PostMapping
  ModelAndView save(
      @PathVariable UUID scheduleWorkProgrammeApplicationDetailId,
      ScheduleWorkProgrammeApplicationDetail applicationDetail,
      @ModelAttribute("form") UploadDspForm form,
      BindingResult bindingResult,
      RedirectAttributes redirectAttributes
  ) {
    var hasDsp = hasExistingDsp(applicationDetail);
    var application = applicationDetail.getScheduleWorkProgrammeApplication();
    var addendums = hasDsp ? uploadDspService.getAddendums(application) : List.<DspAddendum>of();
    var addendumIds = addendums.stream().map(DspAddendum::id).toList();
    if (hasDsp) {
      discardUnselectedFiles(form, addendumIds);
    }
    var valid = hasDsp
        ? uploadDspFormValidator.isValidUpdate(form, addendumIds, bindingResult)
        : uploadDspFormValidator.isValid(form, bindingResult);
    if (!valid) {
      return getModelAndView(applicationDetail, form);
    }

    String outcome;
    if (!hasDsp) {
      uploadDspService.uploadDsp(applicationDetail, form);
      outcome = "uploaded";
    } else if (form.getDspAction() == UploadDspAction.ADD_ADDENDUM) {
      uploadDspService.addAddendum(application, form);
      outcome = "addendum uploaded";
    } else {
      var replacedAddendumIndex = form.getReplacedAddendumIndex(addendumIds);
      if (replacedAddendumIndex.isPresent()) {
        var index = replacedAddendumIndex.get();
        uploadDspService.correctAddendum(application, addendums.get(index), form.getCorrectedAddendumFiles(index));
      } else {
        uploadDspService.correctDsp(application, form);
      }
      outcome = "corrected";
    }

    NotificationBanner.newSuccessBanner()
        .withHeadingContent(String.format("DSP %s on %s", outcome, application.getApplicationReference()))
        .applyTo(redirectAttributes);

    return ReverseRouter.redirect(on(ScheduleWorkProgrammeApplicationOverviewController.class)
        .renderOverview(scheduleWorkProgrammeApplicationDetailId, null, null, null, null));
  }

  @GetMapping("/files/{fileId}")
  public ResponseEntity<InputStreamResource> downloadFile(
      @PathVariable UUID fileId,
      @PathVariable UUID scheduleWorkProgrammeApplicationDetailId,
      ScheduleWorkProgrammeApplicationDetail applicationDetail,
      ServiceUserDetail userDetail
  ) {
    var application = applicationDetail.getScheduleWorkProgrammeApplication();
    return fileControllerHelperService.download(
        fileId,
        () -> UploadDspFileUsage.fromApplication(application),
        userDetail
    );
  }

  @GetMapping("/addendums/{fileId}")
  public ResponseEntity<InputStreamResource> downloadAddendum(
      @PathVariable UUID fileId,
      @PathVariable UUID scheduleWorkProgrammeApplicationDetailId,
      ScheduleWorkProgrammeApplicationDetail applicationDetail,
      ServiceUserDetail userDetail
  ) {
    var application = applicationDetail.getScheduleWorkProgrammeApplication();
    return fileControllerHelperService.download(
        fileId,
        () -> UploadDspFileUsage.addendumFromApplication(application),
        userDetail
    );
  }

  @PostMapping("/files/delete/{fileId}")
  ResponseEntity<FileDeleteResponse> deleteFile(
      @PathVariable UUID fileId,
      @PathVariable UUID scheduleWorkProgrammeApplicationDetailId,
      ScheduleWorkProgrammeApplicationDetail applicationDetail,
      ServiceUserDetail userDetail
  ) {
    return fileControllerHelperService.deleteUnlinked(fileId, userDetail);
  }

  private ModelAndView getModelAndView(
      ScheduleWorkProgrammeApplicationDetail applicationDetail,
      UploadDspForm form
  ) {
    var fileUploadAttributes = fileControllerHelperService.fileUploadComponentAttributes(
        form.getFinalDecisionSupportPapers(),
        this.getClass(),
        controller -> controller.downloadFile(null, applicationDetail.getId(), null, null),
        controller -> controller.deleteFile(null, applicationDetail.getId(), null, null),
        "form.finalDecisionSupportPapers"
    );

    var modelAndView = new ModelAndView("lms/licence/scheduleWorkProgrammeApplication/uploadDsp")
        .addObject("pageTitle", PAGE_TITLE)
        .addObject("caption", applicationDetail.getScheduleWorkProgrammeApplication().getApplicationReference())
        .addObject("form", form)
        .addObject("decisionInProgress", applicationDetail.getStatus() == ApplicationStatus.DRAFT_DECISION)
        .addObject("fileUploadAttributes", fileUploadAttributes)
        .addObject("backUrl", ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
            .renderOverview(applicationDetail.getId(), null, null, null, null)));

    if (hasExistingDsp(applicationDetail)) {
      var addendumUploadAttributes = fileControllerHelperService.fileUploadComponentAttributes(
          form.getDspAddendums(),
          this.getClass(),
          controller -> controller.downloadAddendum(null, applicationDetail.getId(), null, null),
          controller -> controller.deleteFile(null, applicationDetail.getId(), null, null),
          "form.dspAddendums"
      );
      var currentDsp = uploadDspService.getCurrentDsp(applicationDetail);
      var addendumCount = currentDsp.addendums().size();
      while (form.getCorrectedAddendums().size() < addendumCount) {
        form.getCorrectedAddendums().add(new ArrayList<>());
      }
      var correctedAddendumUploads = IntStream.range(0, addendumCount)
          .mapToObj(index -> fileControllerHelperService.fileUploadComponentAttributes(
              form.getCorrectedAddendumFiles(index),
              this.getClass(),
              controller -> controller.downloadAddendum(null, applicationDetail.getId(), null, null),
              controller -> controller.deleteFile(null, applicationDetail.getId(), null, null),
              "form.correctedAddendums[%d]".formatted(index)
          ))
          .toList();
      modelAndView
          .addObject("addendumUploadAttributes", addendumUploadAttributes)
          .addObject("correctedAddendumUploads", correctedAddendumUploads)
          .addObject("currentDsp", currentDsp)
          .addObject("dspActionOptions", UploadDspAction.getOptionsWithHintText());
    }
    return modelAndView;
  }

  // Both uploads share one page; only the chosen action's files are used, so drop the other's.
  private static void discardUnselectedFiles(UploadDspForm form, List<UUID> addendumIds) {
    if (form.getDspAction() == UploadDspAction.ADD_ADDENDUM) {
      form.setFinalDecisionSupportPapers(new ArrayList<>());
      form.setCorrectedAddendums(new ArrayList<>());
    } else if (form.getDspAction() == UploadDspAction.CORRECT) {
      form.setDspAddendums(new ArrayList<>());
      if (form.getReplacedAddendumIndex(addendumIds).isPresent()) {
        form.setFinalDecisionSupportPapers(new ArrayList<>());
      } else {
        form.setCorrectedAddendums(new ArrayList<>());
      }
    }
  }

  // SUBMITTED is the only allowed status without a DSP.
  private static boolean hasExistingDsp(ScheduleWorkProgrammeApplicationDetail applicationDetail) {
    return applicationDetail.getStatus() != ApplicationStatus.SUBMITTED;
  }
}
