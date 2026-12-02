package uk.co.nstauthority.licensingmanagementservice.mockups.notmindedto;

import java.util.ArrayList;
import java.util.List;
import uk.co.fivium.fileuploadlibrary.fds.UploadedFileForm;
import uk.co.fivium.formlibrary.input.ThreeFieldDateInput;

/**
 * Form for the "Not minded to" screen, laid out like {@code UploadDspForm}. Nothing is validated or persisted.
 */
public class NotMindedToMockupForm {

  private ThreeFieldDateInput deadlineDate = new ThreeFieldDateInput("deadlineDate", "deadline date");

  private List<UploadedFileForm> notMindedToLetters = new ArrayList<>();

  public ThreeFieldDateInput getDeadlineDate() {
    return deadlineDate;
  }

  public void setDeadlineDate(ThreeFieldDateInput deadlineDate) {
    this.deadlineDate = deadlineDate;
  }

  public List<UploadedFileForm> getNotMindedToLetters() {
    return notMindedToLetters;
  }

  public void setNotMindedToLetters(List<UploadedFileForm> notMindedToLetters) {
    this.notMindedToLetters = notMindedToLetters;
  }
}
