package uk.co.nstauthority.licensingmanagementservice.mockups.notmindedto;

import uk.co.fivium.formlibrary.input.ThreeFieldDateInput;

/**
 * Form for the approach 1 "Not minded to" screen. The reasons are written into the letter itself, so only the deadline
 * date is asked for. Nothing is validated or persisted.
 */
public class NotMindedToApproachOneMockupForm {

  private ThreeFieldDateInput deadlineDate = new ThreeFieldDateInput("deadlineDate", "deadline date");

  public ThreeFieldDateInput getDeadlineDate() {
    return deadlineDate;
  }

  public void setDeadlineDate(ThreeFieldDateInput deadlineDate) {
    this.deadlineDate = deadlineDate;
  }
}
