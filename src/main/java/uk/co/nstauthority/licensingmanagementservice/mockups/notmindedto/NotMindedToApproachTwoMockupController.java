package uk.co.nstauthority.licensingmanagementservice.mockups.notmindedto;

import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.view.RedirectView;
import uk.co.fivium.fileuploadlibrary.fds.FileDeleteResponse;
import uk.co.nstauthority.licensingmanagementservice.fds.notificationbanner.NotificationBanner;
import uk.co.nstauthority.licensingmanagementservice.file.FileControllerHelperService;

/**
 * Mockup of approach 2 for the not minded to process on a schedule and work programme application. Case managers and
 * stewards get a "Send not minded to letter" action on the application overview until the draft final decision has
 * been started. The action opens the "Not minded to" screen, which asks for a deadline date and the not minded to
 * letter. Sending it adds a "Not minded to letter sent" case event. The overview can be viewed in each application
 * state, as a case manager, to show when the action appears, and before or after the letter is sent and responded to.
 * Nothing is persisted.
 */
@Controller
@RequestMapping(NotMindedToApproachTwoMockupController.PAGE_URL)
@Profile("mockups")
public class NotMindedToApproachTwoMockupController {

  public static final String PAGE_URL = "/mockups/not-minded-to/approach-2";

  private final FileControllerHelperService fileControllerHelperService;

  NotMindedToApproachTwoMockupController(FileControllerHelperService fileControllerHelperService) {
    this.fileControllerHelperService = fileControllerHelperService;
  }

  private static final NotMindedToApproach APPROACH = NotMindedToApproach.APPROACH_2;

  @GetMapping
  ModelAndView renderStart() {
    return redirectTo(NotMindedToOverviewMockup.overviewUrl(
        APPROACH, NotMindedToMockupStatus.SUBMITTED, NotMindedToMockupProgress.NOT_SENT));
  }

  /**
   * The overview before a letter is sent, after it is sent, or after industry has responded.
   */
  @GetMapping({"/overview/{status}", "/overview/{status}/{progress}"})
  ModelAndView renderOverview(
      @PathVariable String status,
      @PathVariable(required = false) String progress,
      @RequestParam(defaultValue = "overview") String tab
  ) {
    return NotMindedToOverviewMockup.overview(
        APPROACH, NotMindedToMockupStatus.fromSlug(status), NotMindedToMockupProgress.fromSlug(progress), tab);
  }

  @GetMapping("/send-letter")
  ModelAndView renderSendLetter(@RequestParam(defaultValue = "submitted") String from) {
    var form = new NotMindedToMockupForm();

    return new ModelAndView("lms/mockups/notmindedto/approach2/notMindedTo")
        .addObject("form", form)
        .addObject("pageTitle", "Not minded to")
        .addObject("caption", NotMindedToOverviewMockup.LICENCE_TYPE.getDisplayName())
        .addObject("fileUploadAttributes", fileControllerHelperService.fileUploadComponentAttributes(
            form.getNotMindedToLetters(),
            this.getClass(),
            controller -> controller.downloadFile(null),
            controller -> controller.deleteFile(null),
            "form.notMindedToLetters"
        ))
        .addObject("backUrl", NotMindedToOverviewMockup.overviewUrl(
            APPROACH, NotMindedToMockupStatus.fromSlug(from), NotMindedToMockupProgress.NOT_SENT));
  }

  /**
   * Stands in for sending the letter: goes to the "Case events" tab of the overview, which now shows the "Not minded
   * to letter sent" event, with a success banner.
   */
  @PostMapping("/send-letter")
  ModelAndView submitSendLetter(
      @RequestParam(defaultValue = "submitted") String from,
      @ModelAttribute("form") NotMindedToMockupForm form,
      RedirectAttributes redirectAttributes
  ) {
    NotificationBanner.newSuccessBanner()
        .withHeadingContent("Not minded to letter sent for %s".formatted(NotMindedToMockupData.APPLICATION_REFERENCE))
        .applyTo(redirectAttributes);

    var overviewUrl = NotMindedToOverviewMockup.overviewUrl(
        APPROACH, NotMindedToMockupStatus.fromSlug(from), NotMindedToMockupProgress.LETTER_SENT);
    return redirectTo(overviewUrl + "?tab=" + MockOverviewTab.CASE_EVENTS.value());
  }

  // Files uploaded in the mockup are never linked to an application, so download and delete are stubs.
  @GetMapping("/files/{fileId}")
  ResponseEntity<InputStreamResource> downloadFile(@PathVariable UUID fileId) {
    return ResponseEntity.notFound().build();
  }

  @PostMapping("/files/delete/{fileId}")
  ResponseEntity<FileDeleteResponse> deleteFile(@PathVariable UUID fileId) {
    return ResponseEntity.ok().build();
  }

  private static ModelAndView redirectTo(String url) {
    return new ModelAndView(new RedirectView("/lms" + url));
  }
}
