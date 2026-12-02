package uk.co.nstauthority.licensingmanagementservice.mockups.schedule;

import java.util.Map;
import uk.co.nstauthority.licensingmanagementservice.util.enumutil.Displayable;
import uk.co.nstauthority.licensingmanagementservice.util.enumutil.DisplayableEnumOptionUtil;

/**
 * Mockup stand-in for {@code OtherScheduleEventCategory} with a BESPOKE_MILESTONE option added. Kept separate from the
 * real enum so the live other schedule event screen is untouched.
 */
public enum MockOtherScheduleEventCategory implements Displayable {
  MANDATORY_RELINQUISHMENT("Mandatory relinquishment", 1),
  BESPOKE_MILESTONE("Bespoke milestone", 2),
  OTHER_ACTIVITY("Other activity", 999);

  private final String displayName;
  private final int displayOrder;

  MockOtherScheduleEventCategory(String displayName, int displayOrder) {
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

  public static Map<String, String> getRadioOptions() {
    return DisplayableEnumOptionUtil.getDisplayableOptions(MockOtherScheduleEventCategory.class);
  }
}
