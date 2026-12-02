package uk.co.nstauthority.licensingmanagementservice.mockups.bespokemilestoneamendment;

import java.util.EnumSet;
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
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCard;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryDataView;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryItem;
import uk.co.nstauthority.licensingmanagementservice.summary.SummarySection;
import uk.co.nstauthority.licensingmanagementservice.tasklist.TaskListItem;
import uk.co.nstauthority.licensingmanagementservice.tasklist.TaskListLabel;
import uk.co.nstauthority.licensingmanagementservice.tasklist.TaskListSection;

/**
 * Mockup of requesting amendments to bespoke milestones on a schedule and work programme application. Works the same
 * way as work programme amendments: "Amend bespoke milestones" is chosen on "What are you requesting to do?", which adds
 * a "Bespoke milestone amendment details" task. One or more milestones are added, each answering the same questions a
 * work programme activity does depending on whether it is linked to a relative date, and the requests are shown on the
 * application summary. Backed by hardcoded data so nothing is persisted.
 */
@Controller
@RequestMapping(BespokeMilestoneAmendmentMockupController.PAGE_URL)
@Profile("mockups")
public class BespokeMilestoneAmendmentMockupController {

  public static final String PAGE_URL = "/mockups/bespoke-milestone-amendment";

  private static final String REQUEST_PURPOSE_URL = PAGE_URL + "/request-purpose";
  private static final String SELECT_MILESTONE_URL = PAGE_URL + "/select-milestone";
  private static final String MILESTONE_URL = PAGE_URL + "/milestone/";
  private static final String AMENDMENT_SUMMARY_URL = PAGE_URL + "/summary";
  private static final String REVIEW_AND_SUBMIT_URL = PAGE_URL + "/review-and-submit";

  private static final String TEMPLATE_PATH = "lms/mockups/bespokemilestoneamendment/";

  private static final String AMENDMENTS_PAGE_TITLE = "Bespoke milestone amendments";

  /**
   * Matches the format {@code LicenceService.getLicencePageCaption} produces for the real screens.
   */
  private static final String PAGE_CAPTION = LicenceType.SEAWARD_PRODUCTION.getDisplayName() + " - P2411";

  @GetMapping
  ModelAndView renderTaskList() {
    var applicationDetailsSection = new TaskListSection(
        "Schedule and work programme application details",
        10,
        List.of(
            new TaskListItem("External contributors", TaskListLabel.COMPLETE, PAGE_URL),
            new TaskListItem("What are you requesting to do?", TaskListLabel.COMPLETE, REQUEST_PURPOSE_URL),
            new TaskListItem("Work programme amendment details", TaskListLabel.COMPLETE, PAGE_URL),
            new TaskListItem("Bespoke milestone amendment details", TaskListLabel.NOT_COMPLETE, SELECT_MILESTONE_URL),
            new TaskListItem("Supporting information", TaskListLabel.NOT_COMPLETE, PAGE_URL)
        )
    );

    var reviewSection = new TaskListSection(
        "Review and submit",
        20,
        List.of(new TaskListItem("Review and submit", REVIEW_AND_SUBMIT_URL))
    );

    return new ModelAndView(TEMPLATE_PATH + "taskList")
        .addObject("pageTitle", "Task list")
        .addObject("pageCaption", PAGE_CAPTION)
        .addObject("taskListSections", List.of(applicationDetailsSection, reviewSection))
        .addObject("deleteApplicationUrl", PAGE_URL);
  }

  @GetMapping("/request-purpose")
  ModelAndView renderRequestPurpose() {
    var form = new BespokeMilestoneAmendmentMockupForm();
    form.setRequestPurposes(EnumSet.of(
        MockSwpApplicationRequestPurposeOption.AMEND_THE_WORK_PROGRAMME,
        MockSwpApplicationRequestPurposeOption.AMEND_BESPOKE_MILESTONES
    ));

    return new ModelAndView(TEMPLATE_PATH + "requestPurpose")
        .addObject("form", form)
        .addObject("pageTitle", "What are you requesting to do?")
        .addObject("pageOptionsMap", MockSwpApplicationRequestPurposeOption.getOptions())
        .addObject("cancelUrl", PAGE_URL);
  }

  @PostMapping("/request-purpose")
  ModelAndView submitRequestPurpose(@ModelAttribute("form") BespokeMilestoneAmendmentMockupForm form) {
    return redirectTo(PAGE_URL);
  }

  @GetMapping("/select-milestone")
  ModelAndView renderSelectMilestone() {
    return new ModelAndView(TEMPLATE_PATH + "selectBespokeMilestone")
        .addObject("form", new BespokeMilestoneAmendmentMockupForm())
        .addObject("pageTitle", "What bespoke milestone are you requesting to amend?")
        .addObject("bespokeMilestones", MockBespokeMilestone.all())
        .addObject("cancelUrl", PAGE_URL);
  }

  /**
   * Goes to the details page for the chosen milestone, defaulting to the relative date milestone if none was picked.
   */
  @PostMapping("/select-milestone")
  ModelAndView submitSelectMilestone(@ModelAttribute("form") BespokeMilestoneAmendmentMockupForm form) {
    var milestone = MockBespokeMilestone.findById(form.getSelectedBespokeMilestoneId())
        .orElse(MockBespokeMilestone.CONCEPT_SELECT);
    return redirectTo(MILESTONE_URL + milestone.id());
  }

  @GetMapping("/milestone/{milestoneId}")
  ModelAndView renderMilestoneAmendment(@PathVariable String milestoneId) {
    var milestone = MockBespokeMilestone.findById(milestoneId)
        .orElse(MockBespokeMilestone.CONCEPT_SELECT);

    return new ModelAndView(TEMPLATE_PATH + "bespokeMilestoneAmendment")
        .addObject("form", new BespokeMilestoneAmendmentMockupForm())
        .addObject("pageTitle", AMENDMENTS_PAGE_TITLE)
        .addObject("milestone", milestone)
        .addObject("isLinkedRelativeDate", milestone.linkedToRelativeDate())
        .addObject("cancelUrl", PAGE_URL);
  }

  @PostMapping("/milestone/{milestoneId}")
  ModelAndView submitMilestoneAmendment(
      @PathVariable String milestoneId,
      @ModelAttribute("form") BespokeMilestoneAmendmentMockupForm form
  ) {
    return redirectTo(AMENDMENT_SUMMARY_URL);
  }

  @GetMapping("/summary")
  ModelAndView renderAmendmentSummary() {
    return new ModelAndView(TEMPLATE_PATH + "bespokeMilestoneAmendmentSummary")
        .addObject("form", new BespokeMilestoneAmendmentMockupForm())
        .addObject("pageTitle", AMENDMENTS_PAGE_TITLE)
        .addObject("amendments", MockBespokeMilestoneAmendmentView.all())
        .addObject("addAnotherOptions", MockBespokeMilestoneAmendmentSummaryOption.getOptions())
        .addObject("changeUrlPrefix", MILESTONE_URL)
        .addObject("removeUrl", AMENDMENT_SUMMARY_URL);
  }

  @PostMapping("/summary")
  ModelAndView submitAmendmentSummary(@ModelAttribute("form") BespokeMilestoneAmendmentMockupForm form) {
    return form.getAddAnotherOption() == MockBespokeMilestoneAmendmentSummaryOption.YES_NOW
        ? redirectTo(SELECT_MILESTONE_URL)
        : redirectTo(PAGE_URL);
  }

  @GetMapping("/review-and-submit")
  ModelAndView renderReviewAndSubmit() {
    return new ModelAndView(TEMPLATE_PATH + "reviewAndSubmit")
        .addObject("pageCaption", PAGE_CAPTION)
        .addObject("accordionId", "bespoke-milestone-amendment-mockup")
        .addObject("summarySections", getSummarySections())
        .addObject("cancelUrl", PAGE_URL);
  }

  @PostMapping("/review-and-submit")
  ModelAndView submitReviewAndSubmit() {
    return redirectTo(PAGE_URL);
  }

  /**
   * The work programme amendment section is included so the new section can be seen alongside the one it is modelled
   * on. Display orders sit the bespoke milestone section between it and supporting information.
   */
  private static List<SummarySection> getSummarySections() {
    var workProgrammeAmendment = SummaryCard.simpleSummaryCardWithHeading(
        "Drill well",
        SummaryDataView.newBuilder()
            .addStringValue("Work programme content change requested", "Yes")
            .addStringValue(
                "Requested change to content",
                "Reduce the minimum well depth from 3,000m to 2,500m below mean sea level."
            )
            .build()
    );

    var bespokeMilestoneAmendments = MockBespokeMilestoneAmendmentView.all().stream()
        .map(MockBespokeMilestoneAmendmentView::toSummaryCard)
        .toList();

    var supportingInformation = SummaryCard.simpleSummaryCard(
        SummaryDataView.newBuilder()
            .addStringValue(
                "Reason for request",
                "Appraisal results on the 21/10-3 discovery have changed the preferred development concept."
            )
            .addStringValue(
                "Licence progress",
                "The appraisal well has been drilled and the resulting well data submitted."
            )
            .addStringValue(
                "Impact on deliverables",
                "Field development plan submission moves later to allow for the revised concept."
            )
            .build()
    );

    return List.of(
        new SummarySection(30, List.of(SummaryItem.withCard("Work programme amendments", workProgrammeAmendment))),
        new SummarySection(35, List.of(SummaryItem.withCards(AMENDMENTS_PAGE_TITLE, bespokeMilestoneAmendments))),
        new SummarySection(40, List.of(SummaryItem.withCard("Supporting information", supportingInformation)))
    );
  }

  private static ModelAndView redirectTo(String url) {
    return new ModelAndView(new RedirectView("/lms" + url));
  }
}
