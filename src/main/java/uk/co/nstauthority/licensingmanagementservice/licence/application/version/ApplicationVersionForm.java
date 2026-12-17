package uk.co.nstauthority.licensingmanagementservice.licence.application.version;

public class ApplicationVersionForm {

  private String applicationDetailId;
  private boolean compareWithPrevious;

  public String getApplicationDetailId() {
    return applicationDetailId;
  }

  public void setApplicationDetailId(String applicationDetailId) {
    this.applicationDetailId = applicationDetailId;
  }

  public boolean isCompareWithPrevious() {
    return compareWithPrevious;
  }

  public void setCompareWithPrevious(boolean compareWithPrevious) {
    this.compareWithPrevious = compareWithPrevious;
  }
}
