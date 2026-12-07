package uk.co.nstauthority.licensingmanagementservice.mockups.decisionjourney;

import jakarta.servlet.http.HttpSession;
import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

// Sessions persist to the DB, so everything held here must be Serializable
public class DecisionJourneyMockupState implements Serializable {

  @Serial
  private static final long serialVersionUID = 1L;

  private static final String SESSION_KEY = "decisionJourneyMockupState";

  private String extensionDecision;
  private String workProgrammeDecision;
  private List<DurationChangeRow> durationChanges = new ArrayList<>();
  private List<AmendmentRow> amendments = new ArrayList<>();
  private boolean amendmentsComplete;

  public static DecisionJourneyMockupState get(HttpSession session) {
    if (session.getAttribute(SESSION_KEY) instanceof DecisionJourneyMockupState state) {
      return state;
    }
    var state = new DecisionJourneyMockupState();
    session.setAttribute(SESSION_KEY, state);
    return state;
  }

  // Required after mutating: JDBC sessions only persist attributes passed to setAttribute
  public void save(HttpSession session) {
    session.setAttribute(SESSION_KEY, this);
  }

  public static void reset(HttpSession session) {
    session.removeAttribute(SESSION_KEY);
  }

  public boolean isExtensionGranted() {
    return "GRANTED".equals(extensionDecision);
  }

  public boolean isWorkProgrammeGranted() {
    return "GRANTED".equals(workProgrammeDecision);
  }

  public boolean isDecisionAnswered() {
    return extensionDecision != null && workProgrammeDecision != null;
  }

  public boolean isDurationChangesComplete() {
    return !durationChanges.isEmpty();
  }

  public boolean isSubmittable() {
    return isDecisionAnswered()
        && (!isExtensionGranted() || isDurationChangesComplete())
        && (!isWorkProgrammeGranted() || amendmentsComplete);
  }

  public String getExtensionDecision() {
    return extensionDecision;
  }

  public void setExtensionDecision(String extensionDecision) {
    this.extensionDecision = extensionDecision;
  }

  public String getWorkProgrammeDecision() {
    return workProgrammeDecision;
  }

  public void setWorkProgrammeDecision(String workProgrammeDecision) {
    this.workProgrammeDecision = workProgrammeDecision;
  }

  public List<DurationChangeRow> getDurationChanges() {
    return durationChanges;
  }

  public void setDurationChanges(List<DurationChangeRow> durationChanges) {
    this.durationChanges = durationChanges;
  }

  public List<AmendmentRow> getAmendments() {
    return amendments;
  }

  public void setAmendments(List<AmendmentRow> amendments) {
    this.amendments = amendments;
  }

  public boolean isAmendmentsComplete() {
    return amendmentsComplete;
  }

  public void setAmendmentsComplete(boolean amendmentsComplete) {
    this.amendmentsComplete = amendmentsComplete;
  }

  public record DurationChangeRow(
      String displayName,
      String changeType,
      String changeDuration,
      String currentDuration,
      String currentEndDate,
      String change,
      String newDuration,
      String newEndDate
  ) implements Serializable {
  }

  public record AmendmentRow(
      String id,
      String description,
      String dueDate,
      String decision,
      String amendedDuration,
      String amendedText,
      String licences,
      String category,
      String commitment,
      String comments
  ) implements Serializable {
  }
}
