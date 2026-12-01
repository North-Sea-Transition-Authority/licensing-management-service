package uk.co.nstauthority.licensingmanagementservice.caseevent.casenote;

import java.util.ArrayList;
import java.util.List;
import uk.co.fivium.fileuploadlibrary.fds.UploadedFileForm;

public class CaseNoteForm {

  private String noteText;
  private List<UploadedFileForm> documents = new ArrayList<>();

  public String getNoteText() {
    return noteText;
  }

  public void setNoteText(String noteText) {
    this.noteText = noteText;
  }

  public List<UploadedFileForm> getDocuments() {
    return documents;
  }

  public void setDocuments(List<UploadedFileForm> documents) {
    this.documents = documents;
  }
}
