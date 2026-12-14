package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.workprogramme;

import uk.co.fivium.formlibrary.input.StringInput;

public class LicenceAssignmentApplicationWorkProgrammeForm {

  private Boolean workProgrammeCompleted;

  private final StringInput remainingObligations = new StringInput(
      "remainingObligations",
      "the remaining obligations"
  );

  public Boolean getWorkProgrammeCompleted() {
    return workProgrammeCompleted;
  }

  public void setWorkProgrammeCompleted(Boolean workProgrammeCompleted) {
    this.workProgrammeCompleted = workProgrammeCompleted;
  }

  public StringInput getRemainingObligations() {
    return remainingObligations;
  }
}
