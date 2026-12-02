package uk.co.nstauthority.licensingmanagementservice.mockups.bespokemilestoneamendment;

import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.view.RedirectView;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.ScheduleWorkProgrammeApplicationContext;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.recordofdecision.RecordOfDecisionResponse;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCard;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryDataView;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryItem;
import uk.co.nstauthority.licensingmanagementservice.summary.SummarySection;
import uk.co.nstauthority.licensingmanagementservice.tasklist.TaskListItem;
import uk.co.nstauthority.licensingmanagementservice.tasklist.TaskListLabel;
import uk.co.nstauthority.licensingmanagementservice.tasklist.TaskListSection;

/**
 * Mockup of a case manager recording the decision against bespoke milestone amendments, working the same way as the
 * work programme amendment decision. "What is the decision?" asks whether there is a change to a bespoke milestone,
 * and a yes adds a "Bespoke milestone amendment details" task. One or more milestones are added, each with its duration
 * extended, its text amended, or both, and the decisions are shown on the record of decision summary. Uses the
 * same milestones as {@link BespokeMilestoneAmendmentMockupController}. Nothing is persisted.
 */
@Controller
@RequestMapping(BespokeMilestoneDecisionMockupController.PAGE_URL)
@Profile("mockups")
public class BespokeMilestoneDecisionMockupController {

  public static final String PAGE_URL = "/mockups/bespoke-milestone-decision";

  private static final String WHAT_IS_THE_DECISION_URL = PAGE_URL + "/what-is-the-decision";
  private static final String SELECT_MILESTONE_URL = PAGE_URL + "/select-milestone";
  private static final String MILESTONE_URL = PAGE_URL + "/milestone/";
  private static final String DECISION_SUMMARY_URL = PAGE_URL + "/summary";
  private static final String REVIEW_URL = PAGE_URL + "/review";

  private static final String TEMPLATE_PATH = "lms/mockups/bespokemilestoneamendment/decision/";

  private static final String DETAILS_PAGE_TITLE = "Bespoke milestone amendment details";

  /**
   * Matches the format {@code LicenceService.getLicencePageCaption} produces for the real screens.
   */
  private static final String PAGE_CAPTION = LicenceType.SEAWARD_PRODUCTION.getDisplayName() + " - P2411";

  @GetMapping
  ModelAndView renderTaskList() {
    var recordOfDecisionSection = new TaskListSection(
        "Record of decision",
        10,
        List.of(
            new TaskListItem("What is the decision?", TaskListLabel.COMPLETE, WHAT_IS_THE_DECISION_URL),
            new TaskListItem("Work programme amendment details", TaskListLabel.COMPLETE, PAGE_URL),
            new TaskListItem(DETAILS_PAGE_TITLE, TaskListLabel.NOT_COMPLETE, SELECT_MILESTONE_URL)
        )
    );

    var reviewSection = new TaskListSection(
        "Review",
        20,
        List.of(new TaskListItem("Review record of decision", REVIEW_URL))
    );

    var applicationContext = new ScheduleWorkProgrammeApplicationContext(
        "LMS/EAA/2026/14/1",
        PAGE_CAPTION,
        List.of(SummaryDataView.newBuilder()
            .addStringValue("Submitted by", "Alex Taylor (alex.taylor@example.com)")
            .addStringValue("Submission date", "2 November 2026 10:14")
            .addStringValue("Status", ApplicationStatus.DRAFT_DECISION.getDisplayName())
            .addStringValue("Steward", "Sam Patel")
            .build())
    );

    return new ModelAndView(TEMPLATE_PATH + "recordOfDecisionTaskList")
        .addObject("pageTitle", "Record of decision")
        .addObject("applicationContext", applicationContext)
        .addObject("viewApplicationUrl", BespokeMilestoneAmendmentMockupController.PAGE_URL + "/review-and-submit")
        .addObject("taskListSections", List.of(recordOfDecisionSection, reviewSection));
  }

  /**
   * Pre-filled with no duration change, and a change to both the work programme and a bespoke milestone.
   */
  @GetMapping("/what-is-the-decision")
  ModelAndView renderWhatIsTheDecision() {
    var form = new BespokeMilestoneDecisionMockupForm();
    form.setExtensionDecision(RecordOfDecisionResponse.NOT_REQUESTED);
    form.setWorkProgrammeDecision(RecordOfDecisionResponse.GRANTED);
    form.setBespokeMilestoneDecision(RecordOfDecisionResponse.GRANTED);

    return new ModelAndView(TEMPLATE_PATH + "whatIsTheDecision")
        .addObject("form", form)
        .addObject("pageTitle", "What is the decision?")
        .addObject("decisionOptions", RecordOfDecisionResponse.getOptions())
        .addObject("cancelUrl", PAGE_URL);
  }

  @PostMapping("/what-is-the-decision")
  ModelAndView submitWhatIsTheDecision(@ModelAttribute("form") BespokeMilestoneDecisionMockupForm form) {
    return redirectTo(PAGE_URL);
  }

  @GetMapping("/select-milestone")
  ModelAndView renderSelectMilestone() {
    return new ModelAndView(TEMPLATE_PATH + "selectBespokeMilestone")
        .addObject("form", new BespokeMilestoneDecisionMockupForm())
        .addObject("pageTitle", "Which bespoke milestone forms part of the decision?")
        .addObject("bespokeMilestones", MockBespokeMilestone.all())
        .addObject("cancelUrl", PAGE_URL);
  }

  /**
   * Goes to the details page for the chosen milestone, defaulting to the first milestone if none was picked.
   */
  @PostMapping("/select-milestone")
  ModelAndView submitSelectMilestone(@ModelAttribute("form") BespokeMilestoneDecisionMockupForm form) {
    var milestone = MockBespokeMilestone.findById(form.getSelectedBespokeMilestoneId())
        .orElse(MockBespokeMilestone.CONCEPT_SELECT);
    return redirectTo(MILESTONE_URL + milestone.id());
  }

  @GetMapping("/milestone/{milestoneId}")
  ModelAndView renderMilestoneDecision(@PathVariable String milestoneId) {
    var milestone = MockBespokeMilestone.findById(milestoneId)
        .orElse(MockBespokeMilestone.CONCEPT_SELECT);

    return new ModelAndView(TEMPLATE_PATH + "bespokeMilestoneDecision")
        .addObject("form", new BespokeMilestoneDecisionMockupForm())
        .addObject("pageTitle", DETAILS_PAGE_TITLE)
        .addObject("milestone", milestone)
        .addObject("cancelUrl", PAGE_URL);
  }

  @PostMapping("/milestone/{milestoneId}")
  ModelAndView submitMilestoneDecision(
      @PathVariable String milestoneId,
      @ModelAttribute("form") BespokeMilestoneDecisionMockupForm form
  ) {
    return redirectTo(DECISION_SUMMARY_URL);
  }

  @GetMapping("/summary")
  ModelAndView renderDecisionSummary() {
    return new ModelAndView(TEMPLATE_PATH + "bespokeMilestoneDecisionSummary")
        .addObject("form", new BespokeMilestoneDecisionMockupForm())
        .addObject("pageTitle", "Bespoke milestone amendments")
        .addObject("decisions", MockBespokeMilestoneDecisionView.all())
        .addObject("summaryOptions", MockBespokeMilestoneDecisionSummaryOption.getOptions())
        .addObject("changeUrlPrefix", MILESTONE_URL)
        .addObject("removeUrl", DECISION_SUMMARY_URL)
        .addObject("cancelUrl", PAGE_URL);
  }

  @PostMapping("/summary")
  ModelAndView submitDecisionSummary(@ModelAttribute("form") BespokeMilestoneDecisionMockupForm form) {
    return form.getAddAnotherOption() == MockBespokeMilestoneDecisionSummaryOption.YES_NOW
        ? redirectTo(SELECT_MILESTONE_URL)
        : redirectTo(PAGE_URL);
  }

  @GetMapping("/review")
  ModelAndView renderReview() {
    return new ModelAndView(TEMPLATE_PATH + "reviewRecordOfDecision")
        .addObject("pageTitle", "Review record of decision")
        .addObject("pageCaption", PAGE_CAPTION)
        .addObject("accordionId", "bespoke-milestone-decision-mockup")
        .addObject("summarySections", getSummarySections())
        .addObject("cancelUrl", PAGE_URL);
  }

  @PostMapping("/review")
  ModelAndView submitReview() {
    return redirectTo(PAGE_URL);
  }

  /**
   * Mirrors {@code RecordOfDecisionSummarySectionService}: the decision responses, then the work programme decisions,
   * then the new bespoke milestone decisions. No duration change was requested, so that section is left out.
   */
  private static List<SummarySection> getSummarySections() {
    var decisionResponses = SummaryCard.simpleSummaryCard(
        SummaryDataView.newBuilder()
            .addStringValue("Is there a change to a phase/term duration?",
                RecordOfDecisionResponse.NOT_REQUESTED.getDisplayName())
            .addStringValue("Is there a change to a work programme activity?",
                RecordOfDecisionResponse.GRANTED.getDisplayName())
            .addStringValue("Is there a change to a bespoke milestone?",
                RecordOfDecisionResponse.GRANTED.getDisplayName())
            .build()
    );

    var workProgrammeDecision = SummaryCard.simpleSummaryCardWithHeading(
        "Drill an exploration well to a minimum depth of 3,000m below mean sea level",
        SummaryDataView.newBuilder()
            .addStringValue("Decision", "Extend duration or amend text")
            .addStringValue("Amended text",
                "Drill an exploration well to a minimum depth of 2,500m below mean sea level.")
            .build()
    );

    var bespokeMilestoneDecisions = MockBespokeMilestoneDecisionView.all().stream()
        .map(MockBespokeMilestoneDecisionView::toSummaryCard)
        .toList();

    return List.of(
        new SummarySection(10, List.of(SummaryItem.withCard("What is the decision?", decisionResponses))),
        new SummarySection(40, List.of(SummaryItem.withCard("Work programme amendment details", workProgrammeDecision))),
        new SummarySection(50, List.of(SummaryItem.withCards(DETAILS_PAGE_TITLE, bespokeMilestoneDecisions)))
    );
  }

  private static ModelAndView redirectTo(String url) {
    return new ModelAndView(new RedirectView("/lms" + url));
  }
}
