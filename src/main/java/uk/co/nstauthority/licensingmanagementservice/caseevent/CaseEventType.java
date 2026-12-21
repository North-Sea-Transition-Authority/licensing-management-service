package uk.co.nstauthority.licensingmanagementservice.caseevent;

import java.util.EnumSet;
import java.util.Set;
import uk.co.nstauthority.licensingmanagementservice.util.enumutil.Displayable;

public enum CaseEventType implements Displayable {
  APPLICATION_SUBMITTED("Application submitted"),
  APPLICATION_UPDATE_REQUESTED("Application update requested"),
  APPLICATION_UPDATE_SUBMITTED("Application update submitted"),
  FURTHER_INFORMATION_REQUESTED("Further information requested"),
  FURTHER_INFORMATION_SUBMITTED("Further information submitted"),
  APPLICATION_WITHDRAWN("Application withdrawn"),
  CASE_NOTE_ADDED("Case note added"),
  CONTINUATION_CONFIRMED("Continuation confirmed"),
  CONTINUATION_ISSUED("Continuation issued"),
  DECISION_RECORDED("Decision recorded"),
  DECISION_SENT_BACK_TO_RECORD("Decision sent back to record decision"),
  DECISION_SENT_BACK_TO_ISSUE("Decision sent back to issue decision"),
  DRAFT_DECISION_STARTED("Draft decision started"),
  DSP_UPLOADED("DSP uploaded"),
  DSP_CORRECTED("DSP corrected"),
  DSP_ADDENDUM_UPLOADED("DSP addendum uploaded"),
  DSP_ADDENDUM_CORRECTED("DSP addendum corrected"),
  STEWARD_ALLOCATED("Steward allocated");

  public static final Set<CaseEventType> DSP_CHANGE_TYPES =
      Set.copyOf(EnumSet.of(DSP_CORRECTED, DSP_ADDENDUM_UPLOADED, DSP_ADDENDUM_CORRECTED));

  private final String displayName;

  CaseEventType(String displayName) {
    this.displayName = displayName;
  }

  @Override
  public String getDisplayName() {
    return displayName;
  }
}
