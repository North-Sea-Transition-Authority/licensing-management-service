package uk.co.nstauthority.licensingmanagementservice.mockups.bespokemilestoneamendment;

import java.util.List;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCard;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryDataView;

/**
 * A decision recorded against a bespoke milestone, mirroring {@code RecordWorkProgrammeAmendmentSummaryView}.
 * Extending the duration and amending the description are separate, so either or both can be set.
 */
public record MockBespokeMilestoneDecisionView(
    MockBespokeMilestone milestone,
    String extendedDuration,
    String amendedDescription
) {

  static final String EXTENDED_DURATION = "Extended by";
  static final String AMENDED_DESCRIPTION = "Amended milestone description";

  /**
   * Decisions against the two milestones requested on the bespoke milestone amendment mockup. The first only extends
   * the duration, the second both extends the duration and amends the description.
   */
  static List<MockBespokeMilestoneDecisionView> all() {
    return List.of(
        new MockBespokeMilestoneDecisionView(
            MockBespokeMilestone.CONCEPT_SELECT,
            "6 months",
            null
        ),
        new MockBespokeMilestoneDecisionView(
            MockBespokeMilestone.FIELD_DEVELOPMENT_PLAN_SUBMISSION,
            "3 months",
            "Submit a draft field development plan for the 21/10-3 discovery to the NSTA, followed by a final field " +
                "development plan within six months of the NSTA's feedback on the draft."
        )
    );
  }

  public boolean hasExtendedDuration() {
    return extendedDuration != null;
  }

  public boolean hasAmendedDescription() {
    return amendedDescription != null;
  }

  /**
   * One row for each change decided, in the style of {@code WorkProgrammeDecisionSummarySectionService}.
   */
  SummaryCard toSummaryCard() {
    var builder = SummaryDataView.newBuilder();

    if (hasExtendedDuration()) {
      builder.addStringValue(EXTENDED_DURATION, extendedDuration);
    }

    if (hasAmendedDescription()) {
      builder.addStringValue(AMENDED_DESCRIPTION, amendedDescription);
    }

    return SummaryCard.simpleSummaryCardWithHeading(milestone.description(), builder.build());
  }
}
