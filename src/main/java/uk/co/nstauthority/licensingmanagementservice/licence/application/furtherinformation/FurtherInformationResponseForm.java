package uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation;

import java.util.ArrayList;
import java.util.List;
import uk.co.fivium.fileuploadlibrary.fds.UploadedFileForm;

public class FurtherInformationResponseForm {

  private String responseText;
  private List<UploadedFileForm> documents = new ArrayList<>();

  public String getResponseText() {
    return responseText;
  }

  public void setResponseText(String responseText) {
    this.responseText = responseText;
  }

  public List<UploadedFileForm> getDocuments() {
    return documents;
  }

  public void setDocuments(List<UploadedFileForm> documents) {
    this.documents = documents;
  }
}
