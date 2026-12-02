package uk.co.nstauthority.licensingmanagementservice.mockups.bespokemilestoneamendment;

import java.util.List;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCard;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryDataView;

/**
 * A requested amendment to a bespoke milestone, mirroring {@code LicenceWorkProgrammeAmendmentSummaryView}. The
 * completion date and content questions are only asked when the milestone is linked to a relative date, so only the
 * requested change is shown otherwise.
 */
public record MockBespokeMilestoneAmendmentView(
    MockBespokeMilestone milestone,
    String completionDateChangeRequestedDisplay,
    String requestedExtension,
    String contentChangeRequestedDisplay,
    String requestedChangeToContent
) {

  static final String COMPLETION_DATE_CHANGE_REQUESTED = "Completion date change requested";
  static final String REQUESTED_EXTENSION_TO_COMPLETION_DATE = "Requested extension to completion date";
  static final String MILESTONE_CONTENT_CHANGE_REQUESTED = "Milestone content change requested";
  static final String REQUESTED_CHANGE_TO_CONTENT = "Requested change to content";

  static List<MockBespokeMilestoneAmendmentView> all() {
    return List.of(
        new MockBespokeMilestoneAmendmentView(
            MockBespokeMilestone.CONCEPT_SELECT,
            "Yes",
            "6 months",
            "No",
            null
        ),
        new MockBespokeMilestoneAmendmentView(
            MockBespokeMilestone.FIELD_DEVELOPMENT_PLAN_SUBMISSION,
            null,
            null,
            null,
            "Split the milestone into a draft field development plan, due 1 January 2028, and a final field development " +
                "plan due six months after the NSTA's feedback on the draft."
        )
    );
  }

  public boolean hasRequestedExtension() {
    return requestedExtension != null;
  }

  public boolean hasRequestedChangeToContent() {
    return requestedChangeToContent != null;
  }

  /**
   * The same rows {@code WorkProgrammeAmendmentSummarySectionService} builds for a work programme amendment card.
   */
  SummaryCard toSummaryCard() {
    var builder = SummaryDataView.newBuilder();

    if (milestone.linkedToRelativeDate()) {
      builder.addStringValue(COMPLETION_DATE_CHANGE_REQUESTED, completionDateChangeRequestedDisplay);
      if (hasRequestedExtension()) {
        builder.addStringValue(REQUESTED_EXTENSION_TO_COMPLETION_DATE, requestedExtension);
      }
      builder.addStringValue(MILESTONE_CONTENT_CHANGE_REQUESTED, contentChangeRequestedDisplay);
    }

    if (hasRequestedChangeToContent()) {
      builder.addStringValue(REQUESTED_CHANGE_TO_CONTENT, requestedChangeToContent);
    }

    return SummaryCard.simpleSummaryCardWithHeading(milestone.category(), builder.build());
  }
}
