package uk.co.nstauthority.licensingmanagementservice.mockups.bespokemilestoneamendment;

import java.util.Map;
import uk.co.nstauthority.licensingmanagementservice.util.enumutil.Displayable;
import uk.co.nstauthority.licensingmanagementservice.util.enumutil.DisplayableEnumOptionUtil;

/**
 * Mockup copy of {@code RecordWorkProgrammeAmendmentSummaryOptions} worded for bespoke milestones.
 */
enum MockBespokeMilestoneDecisionSummaryOption implements Displayable {
  YES_NOW("Yes, I want to add it now", 10),
  NO_LATER("No, I will add one later", 20),
  NO_ALL_ADDED("No, I have added all bespoke milestones I need to", 30);

  private final String displayName;
  private final int displayOrder;

  MockBespokeMilestoneDecisionSummaryOption(String displayName, int displayOrder) {
    this.displayName = displayName;
    this.displayOrder = displayOrder;
  }

  @Override
  public String getDisplayName() {
    return displayName;
  }

  @Override
  public int getDisplayOrder() {
    return displayOrder;
  }

  static Map<String, String> getOptions() {
    return DisplayableEnumOptionUtil.getDisplayableOptions(MockBespokeMilestoneDecisionSummaryOption.class);
  }
}
