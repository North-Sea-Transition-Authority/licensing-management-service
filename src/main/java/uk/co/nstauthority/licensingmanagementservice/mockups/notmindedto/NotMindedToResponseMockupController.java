package uk.co.nstauthority.licensingmanagementservice.mockups.notmindedto;

import java.util.ArrayList;
import java.util.List;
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
import uk.co.nstauthority.licensingmanagementservice.fds.notificationbanner.NotificationBanner;
import uk.co.nstauthority.licensingmanagementservice.file.FileControllerHelperService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.ScheduleWorkProgrammeApplicationContext;
import uk.co.nstauthority.licensingmanagementservice.query.SearchResultItem;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCard;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCardAction;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryDataView;

/**
 * Mockup of an application submitter or external editor responding to a not minded to letter, for both approaches.
 * The work area links to a "Requests and notifications" tab on the submitted application, which shows a card with
 * the not minded to details and a "Respond" action. The response form shows the same details, then asks for further
 * information and optional supporting documents. Once submitted, the tab also lists the response details. Events on
 * the tab are in reverse date order, latest first. Nothing is persisted and no email is sent.
 */
@Controller
@RequestMapping(NotMindedToResponseMockupController.PAGE_URL)
@Profile("mockups")
public class NotMindedToResponseMockupController {

  public static final String PAGE_URL = "/mockups/not-minded-to/{approach}/industry";

  private static final String TEMPLATE_PATH = "lms/mockups/notmindedto/industry/";

  private static final String REQUESTS_AND_NOTIFICATIONS_TAB = "requests-and-notifications";

  private static final MockOverviewTab OVERVIEW_TAB = MockOverviewTab.OVERVIEW;

  private static final MockOverviewTab REQUESTS_TAB =
      new MockOverviewTab("Requests and notifications", REQUESTS_AND_NOTIFICATIONS_TAB, REQUESTS_AND_NOTIFICATIONS_TAB);


  private final FileControllerHelperService fileControllerHelperService;

  NotMindedToResponseMockupController(FileControllerHelperService fileControllerHelperService) {
    this.fileControllerHelperService = fileControllerHelperService;
  }

  @GetMapping
  ModelAndView renderStart(@PathVariable String approach) {
    return redirectTo(baseUrl(NotMindedToApproach.fromSlug(approach)) + "/work-area");
  }

  @GetMapping("/work-area")
  ModelAndView renderWorkArea(@PathVariable String approach) {
    return getWorkArea(NotMindedToApproach.fromSlug(approach), false);
  }

  @GetMapping("/work-area/responded")
  ModelAndView renderWorkAreaAfterResponse(@PathVariable String approach) {
    return getWorkArea(NotMindedToApproach.fromSlug(approach), true);
  }

  @GetMapping("/application")
  ModelAndView renderApplication(
      @PathVariable String approach,
      @RequestParam(defaultValue = REQUESTS_AND_NOTIFICATIONS_TAB) String tab
  ) {
    return getApplication(NotMindedToApproach.fromSlug(approach), tab, false);
  }

  @GetMapping("/application/responded")
  ModelAndView renderApplicationAfterResponse(
      @PathVariable String approach,
      @RequestParam(defaultValue = REQUESTS_AND_NOTIFICATIONS_TAB) String tab
  ) {
    return getApplication(NotMindedToApproach.fromSlug(approach), tab, true);
  }

  @GetMapping("/respond")
  ModelAndView renderRespond(@PathVariable String approach) {
    var notMindedToApproach = NotMindedToApproach.fromSlug(approach);
    var form = new NotMindedToResponseMockupForm();

    return new ModelAndView(TEMPLATE_PATH + "respond")
        .addObject("form", form)
        .addObject("pageTitle", "Respond to not minded to letter")
        .addObject("caption", NotMindedToMockupData.APPLICATION_REFERENCE)
        .addObject("approachName", notMindedToApproach.displayName())
        .addObject("notificationCards", List.of(getNotificationCard(notMindedToApproach, false)))
        // Reuses approach 2's stub file endpoints, as this controller's URL depends on the approach
        .addObject("fileUploadAttributes", fileControllerHelperService.fileUploadComponentAttributes(
            form.getSupportingDocuments(),
            NotMindedToApproachTwoMockupController.class,
            controller -> controller.downloadFile(null),
            controller -> controller.deleteFile(null),
            "form.supportingDocuments"
        ))
        .addObject("backUrl", applicationUrl(notMindedToApproach, false));
  }

  /**
   * Stands in for saving the response and emailing the NSTA: returns to the "Requests and notifications" tab, which
   * now also shows the response, with a success banner.
   */
  @PostMapping("/respond")
  ModelAndView submitRespond(
      @PathVariable String approach,
      @ModelAttribute("form") NotMindedToResponseMockupForm form,
      RedirectAttributes redirectAttributes
  ) {
    NotificationBanner.newSuccessBanner()
        .withHeadingContent("Response to the not minded to letter submitted")
        .withOtherContent("The NSTA has been told that you have responded.")
        .applyTo(redirectAttributes);

    return redirectTo(applicationUrl(NotMindedToApproach.fromSlug(approach), true));
  }

  /**
   * The industry work area, with the application tagged and linking to its "Requests and notifications" tab while a
   * response is outstanding, in the same way an application is tagged "Update requested".
   */
  private ModelAndView getWorkArea(NotMindedToApproach approach, boolean responded) {
    var dataItemRow = SummaryDataView.newBuilder()
        .addStringValue("Licence", "P2411")
        .addStringValue("Licensees", "Example Energy (UK) Limited, Example North Sea Partners Limited")
        .addStringValue("Status", ApplicationStatus.SUBMITTED.getDisplayName())
        .addStringValue("Steward", "Sam Patel");

    if (!responded) {
      dataItemRow.addStringValue("Response deadline", NotMindedToMockupData.DEADLINE_DATE);
    }

    var item = SearchResultItem.newBuilder()
        .withLinkHeadingText("%s - %s".formatted(
            NotMindedToMockupData.APPLICATION_REFERENCE,
            ApplicationType.SCHEDULE_AMENDMENT_APPLICATION.getDisplayName().toLowerCase()
        ))
        .withLinkHeadingUrl(applicationUrl(approach, responded))
        .withCaptionText("Submitted 2 November 2026 10:14")
        .withDataItemRow(dataItemRow.build());

    if (!responded) {
      item.withTagText("Not minded to");
    }

    return new ModelAndView(TEMPLATE_PATH + "workArea")
        .addObject("pageTitle", "Work area")
        .addObject("approachName", approach.displayName())
        .addObject("workAreaItems", List.of(item.build()));
  }

  private ModelAndView getApplication(NotMindedToApproach approach, String tab, boolean responded) {
    var selectedTab = OVERVIEW_TAB.value().equals(tab) ? OVERVIEW_TAB.value() : REQUESTS_TAB.value();

    // Latest event first, so the response is shown above the not minded to details it answers
    var cards = new ArrayList<SummaryCard>();
    if (responded) {
      cards.add(getResponseCard());
    }
    cards.add(getNotificationCard(approach, !responded));

    return new ModelAndView(TEMPLATE_PATH + "applicationOverview")
        .addObject("approachName", approach.displayName())
        .addObject("responded", responded)
        .addObject("applicationContext", new ScheduleWorkProgrammeApplicationContext(
            NotMindedToMockupData.APPLICATION_REFERENCE,
            NotMindedToOverviewMockup.LICENCE_TYPE.getDisplayName() + " - P2411",
            List.of(SummaryDataView.newBuilder()
                .addStringValue("Submitted by", NotMindedToMockupData.RESPONDER)
                .addStringValue("Submission date", "2 November 2026 10:14")
                .addStringValue("Status", ApplicationStatus.SUBMITTED.getDisplayName())
                .build())
        ))
        .addObject("availableTabs", List.of(OVERVIEW_TAB, REQUESTS_TAB))
        .addObject("selectedTab", selectedTab)
        .addObject("controllerUrl", applicationPath(approach, responded))
        .addObject("summarySections", NotMindedToOverviewMockup.summarySections())
        .addObject("accordionId", "not-minded-to-industry-mockup")
        .addObject("eventCards", cards)
        .addObject("workAreaUrl", baseUrl(approach) + (responded ? "/work-area/responded" : "/work-area"));
  }

  /**
   * The not minded to details the NSTA sent. The reasons are in the letter, so it is linked rather than the reasons
   * shown on their own.
   */
  private static SummaryCard getNotificationCard(NotMindedToApproach approach, boolean withRespondAction) {
    var details = SummaryDataView.newBuilder()
        .addStringValue("Requested by", "North Sea Transition Authority")
        .addStringValue("Request date", "1 December 2026")
        .addStringValue("Response deadline", NotMindedToMockupData.DEADLINE_DATE)
        .addFileValue("Not minded to letter", NotMindedToMockupData.letterFile(approach));

    var card = SummaryCard.simpleSummaryCardWithHeading("Not minded to", details.build());

    return withRespondAction
        ? card.withAction(new SummaryCardAction("Respond", baseUrl(approach) + "/respond"))
        : card;
  }

  private static SummaryCard getResponseCard() {
    return SummaryCard.simpleSummaryCardWithHeading(
        "Response to not minded to",
        SummaryDataView.newBuilder()
            .addStringValue("Responded by", NotMindedToMockupData.RESPONDER)
            .addStringValue("Response date", NotMindedToMockupData.RESPONSE_DATE_TIME)
            .addStringValue("Further information provided", NotMindedToMockupData.RESPONSE_DETAILS)
            .addFileValue("Supporting documents", NotMindedToMockupData.supportingDocuments())
            .build()
    );
  }

  private static String baseUrl(NotMindedToApproach approach) {
    return approach.baseUrl() + "/industry";
  }

  private static String applicationPath(NotMindedToApproach approach, boolean responded) {
    return baseUrl(approach) + (responded ? "/application/responded" : "/application");
  }

  private static String applicationUrl(NotMindedToApproach approach, boolean responded) {
    return applicationPath(approach, responded) + "?tab=" + REQUESTS_AND_NOTIFICATIONS_TAB;
  }

  private static ModelAndView redirectTo(String url) {
    return new ModelAndView(new RedirectView("/lms" + url));
  }
}
