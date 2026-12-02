package uk.co.nstauthority.licensingmanagementservice.mockups.notmindedto;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.web.servlet.ModelAndView;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventType;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventView;
import uk.co.nstauthority.licensingmanagementservice.components.actions.ActionItemView;
import uk.co.nstauthority.licensingmanagementservice.components.duration.ThreeFieldDuration;
import uk.co.nstauthority.licensingmanagementservice.components.duration.ThreeFieldDurationDisplayUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.PhaseType;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.ScheduleWorkProgrammeApplicationContext;
import uk.co.nstauthority.licensingmanagementservice.summary.ExternalUrlView;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCard;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryDataView;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryFileAndDetailsView;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryFileView;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryItem;
import uk.co.nstauthority.licensingmanagementservice.summary.SummarySection;

/**
 * The NSTA's application overview, shared by both not minded to approaches. Case managers and stewards get a "Send not
 * minded to letter" action until the draft final decision has been started, opening that approach's "Not minded to"
 * screen. Approach 1 adds a "Letters" tab for the generated letter. The "Case events" tab lists the existing events
 * plus a "Not minded to letter sent" event once the letter is sent, and a "Not minded to response received" event
 * once industry responds, latest first.
 */
final class NotMindedToOverviewMockup {

  static final LicenceType LICENCE_TYPE = LicenceType.SEAWARD_PRODUCTION;

  private static final String SEND_NOT_MINDED_TO_LETTER = "Send not minded to letter";

  private static final String STEWARD = "Sam Patel (sam.patel@example.com)";

  /**
   * A mock extension application, with the sections and labels the real summary section services produce for a
   * request to extend Phase C only: {@code LicenseeInformationSummarySectionService},
   * {@code ExtensionRequestDetailsSummarySectionService} and {@code SupportingInformationSummarySectionService}. There
   * is no work programme amendments section, as no amendment was requested.
   */
  private static final List<SummarySection> SUMMARY_SECTIONS = List.of(
      new SummarySection(10, List.of(SummaryItem.withCards("General details", List.of(
          SummaryCard.simpleSummaryCardWithHeading("Licence information", SummaryDataView.newBuilder()
              .addStringValue("Licence reference", "P2411")
              .addExternalUrlValue("View licence", new ExternalUrlView("View licence in PEARS", "#"))
              .build()),
          SummaryCard.simpleSummaryCardWithHeading("Licensee information", SummaryDataView.newBuilder()
              .addStringValue("Who is the licensee for this application?", "Example Energy (UK) Limited")
              .addStringValue("Have you confirmed this request is made on behalf of all licensees?", "Yes")
              .build()),
          SummaryCard.simpleSummaryCardWithHeading("External contributors", SummaryDataView.newBuilder()
              .addStringValue("External contributors required", "No")
              .build())
      )))),
      new SummarySection(20, List.of(SummaryItem.withCard("Extension details", SummaryCard.simpleSummaryCard(
          SummaryDataView.newBuilder()
              .addStringValue(
                  "%s extension duration".formatted(PhaseType.PHASE_C.getDisplayName()),
                  ThreeFieldDurationDisplayUtil.convertToDisplayText(new ThreeFieldDuration(1, 0, 0))
              )
              .build()
      )))),
      new SummarySection(40, List.of(
          SummaryItem.withCard("Supporting information", SummaryCard.simpleSummaryCard(SummaryDataView.newBuilder()
              .addStringValue("Reason for request",
                  "Appraisal of the 21/10-3 discovery has taken longer than planned because the rig contracted to " +
                      "drill the appraisal well was not available until late in Phase B.")
              .addStringValue("Licence progress",
                  "3D seismic has been reprocessed over the discovery and the appraisal well location has been " +
                      "agreed with the operator of the neighbouring licence.")
              .addStringValue("Plan during extension",
                  "Interpret the reprocessed seismic and decide whether to drill the appraisal well before the end " +
                      "of the extended Phase C.")
              .addStringValue("Impact on deliverables",
                  "The Phase C work programme activities move later by 12 months. No other deliverables change.")
              .build())),
          SummaryItem.withCard("Supporting information documents", SummaryCard.simpleSummaryCard(
              SummaryDataView.newStringKeyValue("Has supporting documents", "No")))
      ))
  );

  private NotMindedToOverviewMockup() {
  }

  static List<SummarySection> summarySections() {
    return SUMMARY_SECTIONS;
  }

  static ModelAndView overview(
      NotMindedToApproach approach,
      NotMindedToMockupStatus status,
      NotMindedToMockupProgress progress,
      String selectedTab
  ) {
    var tabs = approach.generatesLetter()
        ? List.of(MockOverviewTab.OVERVIEW, MockOverviewTab.LETTERS, MockOverviewTab.CASE_EVENTS)
        : List.of(MockOverviewTab.OVERVIEW, MockOverviewTab.CASE_EVENTS);

    var selected = tabs.stream()
        .map(MockOverviewTab::value)
        .filter(value -> value.equals(selectedTab))
        .findFirst()
        .orElse(MockOverviewTab.OVERVIEW.value());

    var modelAndView = new ModelAndView("lms/mockups/notmindedto/applicationOverview")
        .addObject("approachName", approach.displayName())
        .addObject("applicationContext", getApplicationContext(status))
        .addObject("applicationActions", getApplicationActions(approach, status, progress))
        .addObject("summarySections", SUMMARY_SECTIONS)
        .addObject("accordionId", "not-minded-to-mockup")
        .addObject("availableTabs", tabs)
        .addObject("selectedTab", selected)
        .addObject("controllerUrl", overviewUrl(approach, status, progress))
        .addObject("currentStatus", status.applicationStatus().getDisplayName())
        .addObject("statusLinks", getStatusLinks(approach, progress))
        .addObject("currentProgress", progress.displayName())
        .addObject("progressLinks", getProgressLinks(approach, status))
        .addObject("caseEventCards", getCaseEventCards(approach, status, progress));

    if (approach.generatesLetter() && progress.letterSent()) {
      modelAndView.addObject("sentLetter", getSentLetter(approach));
    }

    return modelAndView;
  }

  static String overviewUrl(
      NotMindedToApproach approach,
      NotMindedToMockupStatus status,
      NotMindedToMockupProgress progress
  ) {
    return approach.baseUrl() + "/overview/" + status.slug() + progress.urlSuffix();
  }

  static String sendLetterUrl(NotMindedToApproach approach, NotMindedToMockupStatus status) {
    return approach.baseUrl() + "/send-letter?from=" + status.slug();
  }

  private static ScheduleWorkProgrammeApplicationContext getApplicationContext(NotMindedToMockupStatus status) {
    return new ScheduleWorkProgrammeApplicationContext(
        NotMindedToMockupData.APPLICATION_REFERENCE,
        LICENCE_TYPE.getDisplayName() + " - P2411",
        List.of(SummaryDataView.newBuilder()
            .addStringValue("Submitted by", NotMindedToMockupData.RESPONDER)
            .addStringValue("Submission date", "2 November 2026 10:14")
            .addStringValue("Status", status.applicationStatus().getDisplayName())
            .addStringValue("Steward", "Sam Patel")
            .build())
    );
  }

  /**
   * The actions a case manager sees in each state, following {@code ScheduleWorkProgrammeApplicationActionService},
   * with the new action added while the draft final decision has not been started.
   */
  private static List<ActionItemView> getApplicationActions(
      NotMindedToApproach approach,
      NotMindedToMockupStatus status,
      NotMindedToMockupProgress progress
  ) {
    var currentUrl = overviewUrl(approach, status, progress);

    List<ActionItemView> statusActions = switch (status) {
      case SUBMITTED -> List.of(
          new ActionItemView("Allocate steward", 10, false, currentUrl, null),
          new ActionItemView("Upload DSP", 20, false, currentUrl, null),
          new ActionItemView("Updates and FIRs", 40, false, currentUrl, null)
      );
      case DSP_UPLOADED -> List.of(
          new ActionItemView("Upload DSP", 20, false, currentUrl, null),
          new ActionItemView("Record a decision", 30, true, currentUrl, null)
      );
      case DRAFT_DECISION -> List.of(
          new ActionItemView("Upload DSP", 20, false, currentUrl, null),
          new ActionItemView("Resume draft decision", 35, true, currentUrl, null)
      );
    };

    var actions = new ArrayList<>(statusActions);

    if (status.notMindedToAvailable()) {
      actions.add(new ActionItemView(SEND_NOT_MINDED_TO_LETTER, 45, false, sendLetterUrl(approach, status), null));
    }

    actions.add(new ActionItemView("Add a case note", 50, false, currentUrl, null));

    return actions;
  }

  /**
   * The letter details on the approach 1 "Letters" tab, laid out like the continuation letter details on a
   * continuation application.
   */
  private static SummaryItem getSentLetter(NotMindedToApproach approach) {
    var details = SummaryDataView.newBuilder()
        .addStringValue("Issued by", "Jordan Smith")
        .addStringValue("Issued date", NotMindedToMockupData.SENT_DATE_TIME)
        .addStringValue("Deadline date", NotMindedToMockupData.DEADLINE_DATE)
        .build();

    return SummaryItem.withCard(
        "Not minded to letter details",
        SummaryCard.filesAndDetailsSummaryCard(null, new SummaryFileAndDetailsView(
            details,
            List.of(new SummaryFileView("not-minded-to-letter", List.of(NotMindedToMockupData.letterFile(approach))))
        ))
    );
  }

  /**
   * Existing case events use the real {@link CaseEventView} cards. The two new events use the labels from their
   * stories, as the real cards always end with "Event by" and "Date" rows.
   */
  private static List<SummaryCard> getCaseEventCards(
      NotMindedToApproach approach,
      NotMindedToMockupStatus status,
      NotMindedToMockupProgress progress
  ) {
    var events = new ArrayList<DatedCard>();

    events.add(new DatedCard(Instant.parse("2026-11-02T10:14:00Z"), new CaseEventView(
        CaseEventType.APPLICATION_SUBMITTED, Map.of(), NotMindedToMockupData.RESPONDER,
        Instant.parse("2026-11-02T10:14:00Z")).toSummaryCard()));

    events.add(new DatedCard(Instant.parse("2026-11-04T15:12:00Z"), new CaseEventView(
        CaseEventType.STEWARD_ALLOCATED, Map.of("Allocated to", STEWARD), NotMindedToMockupData.SENT_BY,
        Instant.parse("2026-11-04T15:12:00Z")).toSummaryCard()));

    if (status != NotMindedToMockupStatus.SUBMITTED) {
      events.add(new DatedCard(Instant.parse("2026-11-20T09:30:00Z"), new CaseEventView(
          CaseEventType.DSP_UPLOADED,
          Map.of(),
          Map.of("DSP", List.of(NotMindedToMockupData.file("Final decision support paper.pdf", "320 KB", "#"))),
          STEWARD,
          Instant.parse("2026-11-20T09:30:00Z")).toSummaryCard()));
    }

    if (progress.letterSent()) {
      events.add(new DatedCard(NotMindedToMockupData.SENT_INSTANT, getLetterSentCard(approach)));
    }

    if (progress.responseReceived()) {
      events.add(new DatedCard(NotMindedToMockupData.RESPONSE_INSTANT, getResponseReceivedCard()));
    }

    if (status == NotMindedToMockupStatus.DRAFT_DECISION) {
      events.add(new DatedCard(Instant.parse("2027-01-14T10:00:00Z"), new CaseEventView(
          CaseEventType.DRAFT_DECISION_STARTED, Map.of(), NotMindedToMockupData.SENT_BY,
          Instant.parse("2027-01-14T10:00:00Z")).toSummaryCard()));
    }

    return events.stream()
        .sorted(Comparator.comparing(DatedCard::eventInstant).reversed())
        .map(DatedCard::card)
        .toList();
  }

  /**
   * Neither approach asks for the reasons as their own field, as they are written in the letter, so the event links to
   * the letter in place of a reasons row.
   */
  private static SummaryCard getLetterSentCard(NotMindedToApproach approach) {
    var details = SummaryDataView.newBuilder()
        .addStringValue("Notification sent by", NotMindedToMockupData.SENT_BY)
        .addStringValue("Notification date and time", NotMindedToMockupData.SENT_DATE_TIME)
        .addStringValue("Deadline", NotMindedToMockupData.DEADLINE_DATE)
        .addFileValue("Not minded to letter", NotMindedToMockupData.letterFile(approach));

    return SummaryCard.simpleSummaryCardWithHeading("Not minded to letter sent", details.build());
  }

  private static SummaryCard getResponseReceivedCard() {
    return SummaryCard.simpleSummaryCardWithHeading(
        "Not minded to response received",
        SummaryDataView.newBuilder()
            .addStringValue("Response by", NotMindedToMockupData.RESPONDER)
            .addStringValue("Response date and time", NotMindedToMockupData.RESPONSE_DATE_TIME)
            .addStringValue("Response details", NotMindedToMockupData.RESPONSE_DETAILS)
            .addFileValue("Supporting documents", NotMindedToMockupData.supportingDocuments())
            .build()
    );
  }

  private static Map<String, String> getStatusLinks(NotMindedToApproach approach, NotMindedToMockupProgress progress) {
    var links = new LinkedHashMap<String, String>();
    Arrays.stream(NotMindedToMockupStatus.values())
        .forEach(status -> links.put(
            status.applicationStatus().getDisplayName(),
            overviewUrl(approach, status, progress)
        ));
    return links;
  }

  private static Map<String, String> getProgressLinks(NotMindedToApproach approach, NotMindedToMockupStatus status) {
    var links = new LinkedHashMap<String, String>();
    Arrays.stream(NotMindedToMockupProgress.values())
        .forEach(progress -> links.put(progress.displayName(), overviewUrl(approach, status, progress)));
    return links;
  }

  private record DatedCard(Instant eventInstant, SummaryCard card) {
  }
}
