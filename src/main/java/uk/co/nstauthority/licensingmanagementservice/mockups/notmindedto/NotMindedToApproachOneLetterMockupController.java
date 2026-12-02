package uk.co.nstauthority.licensingmanagementservice.mockups.notmindedto;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Profile;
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
import org.springframework.web.util.HtmlUtils;
import uk.co.nstauthority.licensingmanagementservice.breadcrumbs.Breadcrumbs;
import uk.co.nstauthority.licensingmanagementservice.breadcrumbs.BreadcrumbsUtil;
import uk.co.nstauthority.licensingmanagementservice.document.viewtemplates.LmsDocumentTemplateSectionForm;
import uk.co.nstauthority.licensingmanagementservice.fds.error.ErrorSummaryItem;
import uk.co.nstauthority.licensingmanagementservice.fds.notificationbanner.NotificationBanner;

/**
 * Mockup of sending a not minded to letter in approach 1, where the case manager writes the reasons into a copy of the
 * letter, as continuation letters are edited. Case managers and stewards get a "Send not minded to letter" action on
 * the application overview until the draft final decision has been started. It opens a "Not minded to" screen showing
 * the letter generated from the "Not Minded To Letter" template, whose reasons are a "??" placeholder, then asking for
 * the deadline date. The case manager edits the section in the rich text editor, the library cleans the content when
 * it is saved, and the screen can't be sent while the placeholder is still there. There is no signing or issuing step:
 * sending the screen sends the letter, which then shows on a new "Letters" tab. Nothing is persisted.
 */
@Controller
@RequestMapping(NotMindedToApproachOneMockupController.PAGE_URL)
@Profile("mockups")
public class NotMindedToApproachOneLetterMockupController {

  private static final String PAGE_URL = NotMindedToApproachOneMockupController.PAGE_URL;

  private static final NotMindedToApproach APPROACH = NotMindedToApproach.APPROACH_1;

  private static final String TEMPLATE_PATH = "lms/mockups/notmindedto/approach1/";

  private static final String SEND_LETTER_URL = PAGE_URL + "/send-letter";
  private static final String REASONS_ADDED_URL = SEND_LETTER_URL + "/reasons-added";
  private static final String EDIT_SECTION_URL = PAGE_URL + "/letter/section/edit";

  private static final String SECTION_ID = "1";

  private static final String TEMPLATE_CONTENT = NotMindedToApproachOneMockupController.SECTION_CONTENT;

  /**
   * What the case manager is assumed to have written in place of the placeholder, using the rich text editor's list
   * formatting to show it survives into the letter.
   */
  private static final String WRITTEN_REASONS = """
      <ul>
        <li><p>The Application does not show that the requested 1 year extension to Phase C is needed to complete \
      the appraisal of the 21/10-3 discovery.</p></li>
        <li><p>The Application does not include a firm commitment to drill the appraisal well during the extended \
      phase.</p></li>
      </ul>
      """;

  private static final String EDITED_CONTENT = TEMPLATE_CONTENT.replace(
      NotMindedToApproachOneMockupController.REASONS_PARAGRAPH,
      WRITTEN_REASONS
  );

  /**
   * The deadline is on the same screen as the letter, so it isn't known until the screen is sent.
   */
  private static final String DEADLINE_NOT_YET_KNOWN = "[deadline date]";

  /**
   * The overview before a letter is sent, after it is sent (with the letter on the "Letters" tab), or after industry
   * has responded.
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

  /**
   * The screen as first opened, with the letter just generated from the template. After a failed send it shows the
   * same error the continuation letter overview shows for a "??" placeholder left in.
   */
  @GetMapping("/send-letter")
  ModelAndView renderSendLetter(
      @RequestParam(defaultValue = "submitted") String from,
      @RequestParam(defaultValue = "false") boolean errors
  ) {
    var errorList = errors
        ? List.of(new ErrorSummaryItem(
            0,
            "summaryaccordion-%s-error".formatted(SECTION_ID),
            "There are invalid mail merge fields in %s".formatted(NotMindedToApproachOneMockupController.SECTION_TITLE)
        ))
        : List.<ErrorSummaryItem>of();

    return getSendLetter(from, false, errorList);
  }

  @GetMapping("/send-letter/reasons-added")
  ModelAndView renderSendLetterWithReasons(@RequestParam(defaultValue = "submitted") String from) {
    return getSendLetter(from, true, List.of());
  }

  /**
   * Sending while the placeholder is still in the letter shows the error rather than sending.
   */
  @PostMapping("/send-letter")
  ModelAndView submitSendLetter(
      @RequestParam(defaultValue = "submitted") String from,
      @ModelAttribute("form") NotMindedToApproachOneMockupForm form
  ) {
    return redirectTo(SEND_LETTER_URL + "?from=" + from + "&errors=true");
  }

  /**
   * Stands in for saving the letter and sending it: goes to the "Letters" tab of the overview, with a success banner.
   */
  @PostMapping("/send-letter/reasons-added")
  ModelAndView submitSendLetterWithReasons(
      @RequestParam(defaultValue = "submitted") String from,
      @ModelAttribute("form") NotMindedToApproachOneMockupForm form,
      RedirectAttributes redirectAttributes
  ) {
    NotificationBanner.newSuccessBanner()
        .withHeadingContent("Not minded to letter sent for %s".formatted(NotMindedToMockupData.APPLICATION_REFERENCE))
        .applyTo(redirectAttributes);

    var overviewUrl = NotMindedToOverviewMockup.overviewUrl(
        APPROACH, NotMindedToMockupStatus.fromSlug(from), NotMindedToMockupProgress.LETTER_SENT);
    return redirectTo(overviewUrl + "?tab=" + MockOverviewTab.LETTERS.value());
  }

  /**
   * The real section editor, showing the letter's content with its mail merge fields and the reasons placeholder.
   */
  @GetMapping("/letter/section/edit")
  ModelAndView renderEditSection(@RequestParam(defaultValue = "submitted") String from) {
    var form = new LmsDocumentTemplateSectionForm();
    form.setTitle(NotMindedToApproachOneMockupController.SECTION_TITLE);
    form.setContent(TEMPLATE_CONTENT);
    form.setNumbered(false);
    form.setHasPageBreakBefore(false);

    var pageTitle = "Edit %s".formatted(NotMindedToApproachOneMockupController.SECTION_TITLE);

    var modelAndView = new ModelAndView(TEMPLATE_PATH + "editLetterSection")
        .addObject("form", form)
        .addObject("pageTitle", pageTitle)
        .addObject("mailMergeFieldViews", NotMindedToApproachOneMockupController.MAIL_MERGE_FIELDS)
        .addObject("cancelUrl", SEND_LETTER_URL + "?from=" + from);

    BreadcrumbsUtil.addBreadcrumbsToModel(modelAndView, Breadcrumbs.builder(pageTitle).build());

    return modelAndView;
  }

  /**
   * Stands in for saving the section with the reasons written in, returning to the "Not minded to" screen.
   */
  @PostMapping("/letter/section/edit")
  ModelAndView submitEditSection(
      @RequestParam(defaultValue = "submitted") String from,
      @ModelAttribute("form") LmsDocumentTemplateSectionForm form
  ) {
    return redirectTo(REASONS_ADDED_URL + "?from=" + from);
  }

  /**
   * Stands in for the preview PDF of the letter as it stands on the "Not minded to" screen.
   */
  @GetMapping("/letter/preview")
  ModelAndView renderPreview(
      @RequestParam(defaultValue = "submitted") String from,
      @RequestParam(defaultValue = "false") boolean reasonsAdded
  ) {
    var content = resolve(reasonsAdded ? EDITED_CONTENT : TEMPLATE_CONTENT, DEADLINE_NOT_YET_KNOWN, false);
    var backUrl = (reasonsAdded ? REASONS_ADDED_URL : SEND_LETTER_URL) + "?from=" + from;
    return getLetterPage(content, backUrl, "a preview of the letter before it is sent");
  }

  /**
   * Stands in for downloading the sent letter from the "Letters" tab.
   */
  @GetMapping("/letter")
  ModelAndView renderSentLetter(@RequestParam(defaultValue = "submitted") String from) {
    var backUrl = NotMindedToOverviewMockup.overviewUrl(
        APPROACH, NotMindedToMockupStatus.fromSlug(from), NotMindedToMockupProgress.LETTER_SENT) +
        "?tab=" + MockOverviewTab.LETTERS.value();
    var content = resolve(EDITED_CONTENT, NotMindedToMockupData.DEADLINE_DATE, false);
    return getLetterPage(content, backUrl, "the letter as sent, downloaded from the \"Letters\" tab");
  }

  private ModelAndView getSendLetter(String from, boolean reasonsAdded, List<ErrorSummaryItem> errorList) {
    var sendUrl = (reasonsAdded ? REASONS_ADDED_URL : SEND_LETTER_URL) + "?from=" + from;
    var editUrl = EDIT_SECTION_URL + "?from=" + from;

    var section = new MockDocumentSectionView(
        SECTION_ID,
        NotMindedToApproachOneMockupController.SECTION_TITLE,
        resolve(reasonsAdded ? EDITED_CONTENT : TEMPLATE_CONTENT, DEADLINE_NOT_YET_KNOWN, true),
        null,
        false,
        new MockDocumentSectionView.SectionUrls(sendUrl, sendUrl, sendUrl, editUrl, sendUrl),
        List.of()
    );

    return new ModelAndView(TEMPLATE_PATH + "notMindedTo")
        .addObject("form", new NotMindedToApproachOneMockupForm())
        .addObject("pageTitle", "Not minded to")
        .addObject("caption", NotMindedToOverviewMockup.LICENCE_TYPE.getDisplayName())
        .addObject("errorList", errorList)
        .addObject("reasonsAdded", reasonsAdded)
        .addObject("sendUrl", sendUrl)
        .addObject("sections", List.of(section))
        .addObject("accordionId", "not-minded-to-letter")
        .addObject("previewUrl", PAGE_URL + "/letter/preview?from=" + from + "&reasonsAdded=" + reasonsAdded)
        .addObject("reloadUrl", SEND_LETTER_URL + "?from=" + from)
        .addObject("backUrl", NotMindedToOverviewMockup.overviewUrl(
            APPROACH, NotMindedToMockupStatus.fromSlug(from), NotMindedToMockupProgress.NOT_SENT));
  }

  private ModelAndView getLetterPage(String content, String backUrl, String description) {
    return new ModelAndView(TEMPLATE_PATH + "generatedLetter")
        .addObject("pageTitle", NotMindedToApproachOneMockupController.TEMPLATE_TITLE)
        .addObject("caption", NotMindedToMockupData.APPLICATION_REFERENCE)
        .addObject("letterDescription", description)
        .addObject("letterContent", content)
        .addObject("backUrl", backUrl);
  }

  /**
   * Fills in the mail merge fields. When highlighted, filled fields and the "??" placeholder are wrapped in the same
   * green and red tags {@code DocumentInstanceMailMergeFieldFormatter} uses when a letter is viewed in the service.
   */
  private static String resolve(String content, String deadline, boolean highlighted) {
    var values = new HashMap<>(NotMindedToApproachOneMockupController.MAIL_MERGE_VALUES);
    values.put("DEADLINE_DATE", deadline);

    var resolved = content;
    for (Map.Entry<String, String> field : values.entrySet()) {
      var value = HtmlUtils.htmlEscape(field.getValue());
      resolved = resolved.replace(
          "((%s))".formatted(field.getKey()),
          highlighted ? "<span class=\"govuk-tag--green\">%s</span>".formatted(value) : value
      );
    }

    var placeholder = NotMindedToApproachOneMockupController.REASONS_PLACEHOLDER;
    return highlighted
        ? resolved.replace(placeholder, "<span class=\"govuk-tag--red\">%s</span>".formatted(placeholder))
        : resolved;
  }

  private static ModelAndView redirectTo(String url) {
    return new ModelAndView(new RedirectView("/lms" + url));
  }
}
