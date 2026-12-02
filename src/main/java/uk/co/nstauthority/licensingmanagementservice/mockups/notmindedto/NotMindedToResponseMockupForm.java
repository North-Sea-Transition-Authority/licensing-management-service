package uk.co.nstauthority.licensingmanagementservice.mockups.notmindedto;

import java.util.ArrayList;
import java.util.List;
import uk.co.fivium.fileuploadlibrary.fds.UploadedFileForm;

/**
 * Form for industry's response to a not minded to letter. Nothing is validated or persisted.
 */
public class NotMindedToResponseMockupForm {

  private String furtherInformation;

  private List<UploadedFileForm> supportingDocuments = new ArrayList<>();

  public String getFurtherInformation() {
    return furtherInformation;
  }

  public void setFurtherInformation(String furtherInformation) {
    this.furtherInformation = furtherInformation;
  }

  public List<UploadedFileForm> getSupportingDocuments() {
    return supportingDocuments;
  }

  public void setSupportingDocuments(List<UploadedFileForm> supportingDocuments) {
    this.supportingDocuments = supportingDocuments;
  }
}
