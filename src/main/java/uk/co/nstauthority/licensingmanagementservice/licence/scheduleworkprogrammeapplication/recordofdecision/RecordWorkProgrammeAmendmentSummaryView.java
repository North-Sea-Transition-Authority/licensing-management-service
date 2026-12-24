package uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.recordofdecision;

public record RecordWorkProgrammeAmendmentSummaryView(
    String workProgrammeDescription,
    String dueDate,
    String decision,
    String amendedDuration,
    String amendedText,
    String category,
    String commitment,
    String comments,
    boolean newActivity,
    String changeUrl,
    String removeUrl
) {

  public static RecordWorkProgrammeAmendmentSummaryView forDecision(
      String workProgrammeDescription,
      String dueDate,
      String decision,
      String amendedDuration,
      String amendedText,
      String changeUrl,
      String removeUrl
  ) {
    return new RecordWorkProgrammeAmendmentSummaryView(
        workProgrammeDescription, dueDate, decision, amendedDuration, amendedText, null, null, null, false,
        changeUrl, removeUrl);
  }

  public static RecordWorkProgrammeAmendmentSummaryView forNewActivity(
      String workProgrammeDescription,
      String dueDate,
      String category,
      String commitment,
      String comments,
      String changeUrl,
      String removeUrl
  ) {
    return new RecordWorkProgrammeAmendmentSummaryView(
        workProgrammeDescription, dueDate, null, null, null, category, commitment, comments, true,
        changeUrl, removeUrl);
  }
}
