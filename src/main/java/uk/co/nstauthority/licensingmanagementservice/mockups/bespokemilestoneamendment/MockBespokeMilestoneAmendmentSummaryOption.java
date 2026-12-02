package uk.co.nstauthority.licensingmanagementservice.mockups.bespokemilestoneamendment;

import java.util.Map;
import uk.co.nstauthority.licensingmanagementservice.util.enumutil.Displayable;
import uk.co.nstauthority.licensingmanagementservice.util.enumutil.DisplayableEnumOptionUtil;

/**
 * Mockup copy of {@code LicenceWorkProgrammeAmendmentSummaryOptions} worded for bespoke milestones.
 */
enum MockBespokeMilestoneAmendmentSummaryOption implements Displayable {
  YES_NOW("Yes, I want to request to amend it now", 10),
  YES_LATER("Yes, but I will request to amend it later", 20),
  NO("No, I have requested to amend all bespoke milestones I need to", 30);

  private final String displayName;
  private final int displayOrder;

  MockBespokeMilestoneAmendmentSummaryOption(String displayName, int displayOrder) {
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
    return DisplayableEnumOptionUtil.getDisplayableOptions(MockBespokeMilestoneAmendmentSummaryOption.class);
  }
}
