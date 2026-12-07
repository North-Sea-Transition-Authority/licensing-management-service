package uk.co.nstauthority.licensingmanagementservice.mockups.decisionjourney.durationchanges;

import java.util.HashMap;
import java.util.Map;
import uk.co.nstauthority.licensingmanagementservice.components.duration.ThreeFieldDurationInput;

public class DurationChangesMockupForm {

  private Map<String, String> changeType = new HashMap<>();
  private Map<String, ThreeFieldDurationInput> reduceDuration = new HashMap<>();
  private Map<String, ThreeFieldDurationInput> extendDuration = new HashMap<>();

  public Map<String, String> getChangeType() {
    return changeType;
  }

  public void setChangeType(Map<String, String> changeType) {
    this.changeType = changeType;
  }

  public Map<String, ThreeFieldDurationInput> getReduceDuration() {
    return reduceDuration;
  }

  public void setReduceDuration(Map<String, ThreeFieldDurationInput> reduceDuration) {
    this.reduceDuration = reduceDuration;
  }

  public Map<String, ThreeFieldDurationInput> getExtendDuration() {
    return extendDuration;
  }

  public void setExtendDuration(Map<String, ThreeFieldDurationInput> extendDuration) {
    this.extendDuration = extendDuration;
  }
}
