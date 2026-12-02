package uk.co.nstauthority.licensingmanagementservice.mockups.schedule;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import uk.co.nstauthority.licensingmanagementservice.util.enumutil.Displayable;
import uk.co.nstauthority.licensingmanagementservice.util.enumutil.DisplayableEnumOptionUtil;

/**
 * Mockup stand-in for {@code ScheduleTimelineFilterOption} with a BESPOKE_MILESTONE filter added, so bespoke
 * milestones and mandatory relinquishments each have their own filter rather than falling under "Other schedule
 * events". Kept separate from the real enum so the live timeline is untouched.
 */
enum MockScheduleTimelineFilterOption implements Displayable {
  RATE("Rates", 1),
  WORK_PROGRAMME_ACTIVITY("Work programme activities", 2),
  MANDATORY_RELINQUISHMENT("Mandatory relinquishments", 3),
  BESPOKE_MILESTONE("Bespoke milestones", 4),
  AREA("Retention, development and pre-producing areas", 5),
  OTHER("Other schedule events", 6);

  private final String displayName;
  private final int displayOrder;

  MockScheduleTimelineFilterOption(String displayName, int displayOrder) {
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

  static List<String> getDefaults() {
    return Arrays.stream(values())
        .map(MockScheduleTimelineFilterOption::name)
        .toList();
  }

  static Map<String, String> getOptions() {
    return DisplayableEnumOptionUtil.getDisplayableOptions(MockScheduleTimelineFilterOption.class);
  }
}
