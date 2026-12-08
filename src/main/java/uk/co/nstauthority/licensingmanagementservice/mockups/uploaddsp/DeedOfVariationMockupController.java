package uk.co.nstauthority.licensingmanagementservice.mockups.uploaddsp;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import uk.co.fivium.fileuploadlibrary.fds.FileUploadComponentAttributes;
import uk.co.fivium.fileuploadlibrary.fds.UploadedFileForm;
import uk.co.nstauthority.licensingmanagementservice.breadcrumbs.Breadcrumbs;
import uk.co.nstauthority.licensingmanagementservice.breadcrumbs.BreadcrumbsUtil;
import uk.co.nstauthority.licensingmanagementservice.fds.notificationbanner.NotificationBanner;
import uk.co.nstauthority.licensingmanagementservice.file.FileControllerHelperService;
import uk.co.nstauthority.licensingmanagementservice.formatting.DateFormatUtil;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

// The deed is drafted offline, so LMS starts when the decision executor uploads the finished deed
@Controller
@RequestMapping("/mockups/upload-dsp/deed-of-variation")
@Profile("mockups")
public class DeedOfVariationMockupController {

  private static final String DEFAULT_SEND_BACK_REASON = "The signature page is missing";

  private final FileControllerHelperService fileControllerHelperService;
  private final UploadDspMockupJourneyStore journeyStore;

  DeedOfVariationMockupController(
      FileControllerHelperService fileControllerHelperService,
      UploadDspMockupJourneyStore journeyStore
  ) {
    this.fileControllerHelperService = fileControllerHelperService;
    this.journeyStore = journeyStore;
  }

  @GetMapping
  ModelAndView renderDeed() {
    var deedStatus = journeyStore.journey().deedStatus();
    if (deedStatus == UploadDspMockupJourney.DeedStatus.COMPLETE) {
      return ReverseRouter.redirect(on(UploadDspMockupController.class).renderOverviewExecution(null));
    }
    return getDeedModelAndView(new DeedOfVariationForm(), deedStatus != UploadDspMockupJourney.DeedStatus.NOT_STARTED);
  }

  // Not blocked on a missing licensee contact, so the mockup journey can continue
  @PostMapping
  ModelAndView sendToLicensees(
      @ModelAttribute("form") DeedOfVariationForm form,
      RedirectAttributes redirectAttributes
  ) {
    var signingDeadline = form.getSigningDeadline().getAsLocalDate().orElse(LocalDate.now().plusDays(28));
    var restart = journeyStore.journey().deedStatus() != UploadDspMockupJourney.DeedStatus.NOT_STARTED;
    journeyStore.update(journey -> journey.sendDeedToLicensees(signingDeadline));
    NotificationBanner.newSuccessBanner()
        .withHeadingContent(restart
            ? "Deed of variation re-uploaded and sent to the licensees for signature"
            : "Deed of variation sent to the licensees for signature")
        .applyTo(redirectAttributes);
    return ReverseRouter.redirect(on(UploadDspMockupController.class).renderOverviewExecution(null));
  }

  // Each licensee prints, signs and uploads their own copy
  @GetMapping("/signed/{licensee}")
  ModelAndView renderSignedDeed(@PathVariable("licensee") int licensee) {
    if (!journeyStore.journey().canUploadSignedDeed(licensee)) {
      return ReverseRouter.redirect(on(UploadDspMockupController.class).renderOverviewIndustry(licensee, null));
    }
    return getSignedDeedModelAndView(new SignedDeedForm(), licensee);
  }

  @PostMapping("/signed/{licensee}")
  ModelAndView submitSignedDeed(@PathVariable("licensee") int licensee, RedirectAttributes redirectAttributes) {
    journeyStore.update(journey -> journey.receiveSignedDeed(licensee));
    NotificationBanner.newSuccessBanner()
        .withHeadingContent("Signed deed of variation sent to the NSTA")
        .applyTo(redirectAttributes);
    return ReverseRouter.redirect(on(UploadDspMockupController.class).renderOverviewIndustry(licensee, null));
  }

  public record ScanRow(
      String licensee,
      String scanStatus,
      String scanActionUrl,
      String hardcopyStatus,
      String hardcopyActionUrl
  ) {
  }

  // The scan and the hardcopies are tracked separately: the executor checks the scan and records the hardcopies
  @GetMapping("/signed-copies")
  ModelAndView renderSignedCopies() {
    var journey = journeyStore.journey();
    if (journey.deedStatus() != UploadDspMockupJourney.DeedStatus.LICENSEE_SIGNING) {
      return ReverseRouter.redirect(on(UploadDspMockupController.class).renderOverviewExecution(null));
    }
    var rows = new ArrayList<ScanRow>();
    for (var i = 0; i < UploadDspMockupJourney.LICENSEES.size(); i++) {
      var scanStatus = switch (journey.scanStatus(i)) {
        case AWAITING_SCAN -> "Awaiting the signed deed";
        case SCAN_RECEIVED -> "Signed deed received";
        case SENT_BACK -> "Sent back: " + journey.sendBackReason(i);
        case ACCEPTED -> journey.isAcceptedWithClericalErrors(i) ? "Accepted with clerical errors" : "Accepted";
      };
      var hardcopyStatus = journey.isHardcopyNotRequired(i)
          ? "Not required"
          : journey.isAwaitingHardcopy(i) ? "Awaiting the hardcopies" : "Received";
      var scanActionUrl = journey.scanStatus(i) == UploadDspMockupJourney.ScanStatus.SCAN_RECEIVED
          ? ReverseRouter.route(on(this.getClass()).renderCheck(i))
          : null;
      var hardcopyActionUrl = journey.isAwaitingHardcopy(i)
          ? ReverseRouter.route(on(this.getClass()).renderHardcopy(i))
          : null;
      rows.add(new ScanRow(UploadDspMockupJourney.LICENSEES.get(i).name(), scanStatus, scanActionUrl,
          hardcopyStatus, hardcopyActionUrl));
    }
    var modelAndView = new ModelAndView("lms/mockups/uploaddsp/signedCopies")
        .addObject("pageTitle", "Signed deeds and hardcopies")
        .addObject("caption", UploadDspMockupController.CAPTION)
        .addObject("rows", rows)
        .addObject("backUrl", UploadDspMockupController.executionUrl());
    return withBreadcrumbs(modelAndView, "Signed deeds and hardcopies", UploadDspMockupController.executionUrl());
  }

  @GetMapping("/signed-copies/{licensee}")
  ModelAndView renderCheck(@PathVariable("licensee") int licensee) {
    if (journeyStore.journey().scanStatus(licensee) != UploadDspMockupJourney.ScanStatus.SCAN_RECEIVED) {
      return ReverseRouter.redirect(on(this.getClass()).renderSignedCopies());
    }
    var form = new DeedCheckForm();
    var modelAndView = new ModelAndView("lms/mockups/uploaddsp/checkDeed")
        .addObject("pageTitle", "Check the signed deed")
        .addObject("caption", UploadDspMockupController.CAPTION)
        .addObject("form", form)
        .addObject("evidenceUpload", fileUploadAttributes(form.getClericalErrorEvidence(), "form.clericalErrorEvidence"))
        .addObject("licenseeName", UploadDspMockupJourney.LICENSEES.get(licensee).name())
        .addObject("backUrl", signedCopiesUrl());
    return withBreadcrumbs(modelAndView, "Check the signed deed", signedCopiesUrl());
  }

  // Nothing is validated: an outcome other than send back or clerical errors is treated as a pass
  @PostMapping("/signed-copies/{licensee}")
  ModelAndView submitCheck(
      @PathVariable("licensee") int licensee,
      @ModelAttribute("form") DeedCheckForm form,
      RedirectAttributes redirectAttributes
  ) {
    var name = UploadDspMockupJourney.LICENSEES.get(licensee).name();
    var sendBack = "SEND_BACK".equals(form.getOutcome());
    var clerical = "ACCEPT_WITH_ERRORS".equals(form.getOutcome());
    journeyStore.update(journey -> {
      if (sendBack) {
        journey.sendBackSignedDeed(licensee, StringUtils.defaultIfBlank(form.getReason(), DEFAULT_SEND_BACK_REASON));
      } else if (clerical) {
        journey.acceptSignedDeedWithClericalErrors(licensee);
      } else {
        journey.acceptSignedDeed(licensee);
      }
    });
    var message = sendBack ? "Signed deed of variation sent back to " + name
        : clerical ? "Signed deed of variation accepted with clerical errors for " + name
        : "Signed deed of variation accepted for " + name;
    NotificationBanner.newSuccessBanner().withHeadingContent(message).applyTo(redirectAttributes);
    return redirectToSignedCopiesOrOverview();
  }

  // Also where the executor scans and checks a hardcopy for a licensee who has not uploaded a scan, so nothing waits on them
  @GetMapping("/signed-copies/{licensee}/hardcopy")
  ModelAndView renderHardcopy(@PathVariable("licensee") int licensee) {
    if (!journeyStore.journey().isAwaitingHardcopy(licensee)) {
      return ReverseRouter.redirect(on(this.getClass()).renderSignedCopies());
    }
    var form = new DeedCheckForm();
    var scanMissing = journeyStore.journey().canUploadSignedDeed(licensee);
    var modelAndView = new ModelAndView("lms/mockups/uploaddsp/hardcopies")
        .addObject("pageTitle", "Record hardcopies")
        .addObject("caption", UploadDspMockupController.CAPTION)
        .addObject("form", form)
        .addObject("licenseeName", UploadDspMockupJourney.LICENSEES.get(licensee).name())
        .addObject("scanMissing", scanMissing)
        .addObject("hardcopyUpload", fileUploadAttributes(form.getPostedHardcopy(), "form.postedHardcopy"))
        .addObject("evidenceUpload", fileUploadAttributes(form.getClericalErrorEvidence(), "form.clericalErrorEvidence"))
        .addObject("backUrl", signedCopiesUrl());
    return withBreadcrumbs(modelAndView, "Record hardcopies", signedCopiesUrl());
  }

  @PostMapping("/signed-copies/{licensee}/hardcopy")
  ModelAndView recordHardcopy(
      @PathVariable("licensee") int licensee,
      @ModelAttribute("form") DeedCheckForm form,
      RedirectAttributes redirectAttributes
  ) {
    var name = UploadDspMockupJourney.LICENSEES.get(licensee).name();
    var notRequired = "NOT_REQUIRED".equals(form.getHardcopies());
    var sendBack = "SEND_BACK".equals(form.getOutcome());
    var clerical = "ACCEPT_WITH_ERRORS".equals(form.getOutcome());
    var checkedHere = !notRequired && journeyStore.journey().canUploadSignedDeed(licensee)
        && (!form.getPostedHardcopy().isEmpty() || form.getOutcome() != null);
    journeyStore.update(journey -> {
      if (notRequired) {
        journey.markHardcopyNotRequired(licensee);
      } else if (checkedHere && sendBack) {
        journey.receivePostedHardcopy(licensee);
        journey.sendBackSignedDeed(licensee, StringUtils.defaultIfBlank(form.getReason(), DEFAULT_SEND_BACK_REASON));
      } else if (checkedHere) {
        journey.receivePostedHardcopy(licensee);
        if (clerical) {
          journey.acceptSignedDeedWithClericalErrors(licensee);
        } else {
          journey.acceptSignedDeed(licensee);
        }
        journey.receiveHardcopy(licensee);
      } else {
        journey.receiveHardcopy(licensee);
      }
    });
    var message = notRequired ? "Hardcopies recorded as not required for " + name
        : checkedHere && sendBack ? "Hardcopies received and signed deed sent back to " + name
        : checkedHere ? "Hardcopies received and signed deed accepted" + (clerical ? " with clerical errors" : "") +
        " for " + name
        : "Hardcopies recorded as received from " + name;
    NotificationBanner.newSuccessBanner().withHeadingContent(message).applyTo(redirectAttributes);
    return redirectToSignedCopiesOrOverview();
  }

  // Stays on the hub while any licensee still has something outstanding
  private ModelAndView redirectToSignedCopiesOrOverview() {
    return journeyStore.journey().deedStatus() == UploadDspMockupJourney.DeedStatus.LICENSEE_SIGNING
        ? ReverseRouter.redirect(on(this.getClass()).renderSignedCopies())
        : ReverseRouter.redirect(on(UploadDspMockupController.class).renderOverviewExecution(null));
  }

  // The NSTA has signed the hardcopies, so the executor emails the scanned conformed copy to the licensees
  @GetMapping("/complete")
  ModelAndView renderComplete() {
    if (journeyStore.journey().deedStatus() != UploadDspMockupJourney.DeedStatus.NSTA_SIGNING) {
      return ReverseRouter.redirect(on(UploadDspMockupController.class).renderOverviewExecution(null));
    }
    return getCompleteModelAndView(new ExecutedDeedForm());
  }

  @PostMapping("/complete")
  ModelAndView complete(RedirectAttributes redirectAttributes) {
    journeyStore.update(UploadDspMockupJourney::sendConformedDeed);
    NotificationBanner.newSuccessBanner()
        .withHeadingContent("Conformed deed of variation sent to the licensees")
        .applyTo(redirectAttributes);
    return ReverseRouter.redirect(on(UploadDspMockupController.class).renderOverviewExecution(null));
  }

  @GetMapping("/posted")
  ModelAndView renderPosted() {
    if (journeyStore.journey().deedStatus() != UploadDspMockupJourney.DeedStatus.POSTING_BACK) {
      return ReverseRouter.redirect(on(UploadDspMockupController.class).renderOverviewExecution(null));
    }
    var modelAndView = new ModelAndView("lms/mockups/uploaddsp/posted")
        .addObject("pageTitle", "Record hardcopies posted")
        .addObject("caption", UploadDspMockupController.CAPTION)
        .addObject("licensees", journeyStore.journey().licenseesWithHardcopies())
        .addObject("backUrl", UploadDspMockupController.executionUrl());
    return withBreadcrumbs(modelAndView, "Record hardcopies posted", UploadDspMockupController.executionUrl());
  }

  @PostMapping("/posted")
  ModelAndView recordPosted(RedirectAttributes redirectAttributes) {
    journeyStore.update(UploadDspMockupJourney::completeDeed);
    NotificationBanner.newSuccessBanner()
        .withHeadingContent("Deed of variation completed for " + UploadDspMockupController.APPLICATION_REFERENCE)
        .applyTo(redirectAttributes);
    return ReverseRouter.redirect(on(UploadDspMockupController.class).renderOverviewExecution(null));
  }

  private String signedCopiesUrl() {
    return ReverseRouter.route(on(this.getClass()).renderSignedCopies());
  }

  private ModelAndView getDeedModelAndView(DeedOfVariationForm form, boolean restart) {
    var title = restart ? "Re-upload the deed of variation" : "Deed of variation";
    var modelAndView = new ModelAndView("lms/mockups/uploaddsp/deedOfVariation")
        .addObject("pageTitle", title)
        .addObject("restart", restart)
        .addObject("caption", UploadDspMockupController.CAPTION)
        .addObject("form", form)
        .addObject("deedUpload", fileUploadAttributes(form.getDeedOfVariation(), "form.deedOfVariation"))
        .addObject("licensees", UploadDspMockupJourney.LICENSEES)
        .addObject("hasLicenseeWithoutContact",
            !restart && UploadDspMockupJourney.LICENSEES.stream().anyMatch(licensee -> licensee.contact() == null))
        .addObject("backUrl", UploadDspMockupController.executionUrl());
    return withBreadcrumbs(modelAndView, title, UploadDspMockupController.executionUrl());
  }

  private ModelAndView getSignedDeedModelAndView(SignedDeedForm form, int licensee) {
    var signingDeadline = journeyStore.journey().signingDeadline();
    var industryUrl = UploadDspMockupController.industryUrl(licensee);
    var modelAndView = new ModelAndView("lms/mockups/uploaddsp/signedDeed")
        .addObject("pageTitle", "Upload the signed deed of variation")
        .addObject("caption", UploadDspMockupController.CAPTION)
        .addObject("form", form)
        .addObject("licenseeName", UploadDspMockupJourney.LICENSEES.get(licensee).name())
        .addObject("sendBackReason", journeyStore.journey().sendBackReason(licensee))
        .addObject("signingDeadline", DateFormatUtil.convertToDisplayText(signingDeadline))
        .addObject("signedUpload", fileUploadAttributes(form.getSignedCounterparts(), "form.signedCounterparts"))
        .addObject("backUrl", industryUrl);
    return withBreadcrumbs(modelAndView, "Upload the signed deed of variation", industryUrl);
  }

  private ModelAndView getCompleteModelAndView(ExecutedDeedForm form) {
    var modelAndView = new ModelAndView("lms/mockups/uploaddsp/completeDeed")
        .addObject("pageTitle", "Send the conformed deed")
        .addObject("caption", UploadDspMockupController.CAPTION)
        .addObject("form", form)
        .addObject("licensees", UploadDspMockupJourney.LICENSEES)
        .addObject("executedUpload", fileUploadAttributes(form.getExecutedDeed(), "form.executedDeed"))
        .addObject("backUrl", UploadDspMockupController.executionUrl());
    return withBreadcrumbs(modelAndView, "Send the conformed deed", UploadDspMockupController.executionUrl());
  }

  private ModelAndView withBreadcrumbs(ModelAndView modelAndView, String pageTitle, String applicationUrl) {
    var breadcrumbs = Breadcrumbs.builder(pageTitle)
        .addWorkAreaBreadcrumb()
        .addBreadcrumb(UploadDspMockupController.APPLICATION_REFERENCE, applicationUrl)
        .build();
    BreadcrumbsUtil.addBreadcrumbsToModel(modelAndView, breadcrumbs);
    return modelAndView;
  }

  private FileUploadComponentAttributes fileUploadAttributes(List<UploadedFileForm> files, String path) {
    return fileControllerHelperService.fileUploadComponentAttributes(
        files,
        UploadDspMockupController.class,
        controller -> controller.downloadFile(null),
        controller -> controller.deleteFile(null),
        path
    );
  }
}
