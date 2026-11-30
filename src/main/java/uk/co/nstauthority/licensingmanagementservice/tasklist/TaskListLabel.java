package uk.co.nstauthority.licensingmanagementservice.tasklist;

public enum TaskListLabel {

  NOT_COMPLETE,
  COMPLETE,
  CANNOT_START_YET,
  ;

  public static TaskListLabel notStartedOrComplete(boolean complete) {
    if (complete) {
      return COMPLETE;
    } else {
      return NOT_COMPLETE;
    }
  }
}
