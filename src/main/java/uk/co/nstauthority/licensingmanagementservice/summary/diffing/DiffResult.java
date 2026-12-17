package uk.co.nstauthority.licensingmanagementservice.summary.diffing;

public enum DiffResult {
  SAME("", ""),
  ADDED("Added", "govuk-tag--green"),
  REMOVED("Removed", "govuk-tag--red"),
  UPDATED("Updated", "govuk-tag--blue");

  private final String label;
  private final String tagClass;

  DiffResult(String label, String tagClass) {
    this.label = label;
    this.tagClass = tagClass;
  }

  public String label() {
    return label;
  }

  public String tagClass() {
    return tagClass;
  }

  public boolean isChanged() {
    return this != SAME;
  }

  /**
   * An added or removed entry keeps its result; an entry present on both sides is updated only if its content changed.
   */
  public static DiffResult resolve(DiffResult matchResult, boolean contentChanged) {
    return switch (matchResult) {
      case ADDED, REMOVED -> matchResult;
      case SAME, UPDATED -> contentChanged ? UPDATED : SAME;
    };
  }
}
