package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.supportinginformation;

import java.util.ArrayList;
import java.util.List;
import uk.co.fivium.fileuploadlibrary.fds.UploadedFileForm;
import uk.co.fivium.formlibrary.input.StringInput;

public class LicenceAssignmentApplicationSupportingInformationForm {

  private Boolean hasSupportingDocuments;

  private List<UploadedFileForm> documents = new ArrayList<>();

  private final StringInput additionalInformation = new StringInput(
      "additionalInformation",
      "additional information"
  );

  public Boolean getHasSupportingDocuments() {
    return hasSupportingDocuments;
  }

  public void setHasSupportingDocuments(Boolean hasSupportingDocuments) {
    this.hasSupportingDocuments = hasSupportingDocuments;
  }

  public List<UploadedFileForm> getDocuments() {
    return documents;
  }

  public void setDocuments(List<UploadedFileForm> documents) {
    this.documents = documents;
  }

  public StringInput getAdditionalInformation() {
    return additionalInformation;
  }
}
