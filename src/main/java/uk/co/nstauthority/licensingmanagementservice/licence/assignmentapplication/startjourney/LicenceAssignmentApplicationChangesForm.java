package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

import java.util.ArrayList;
import java.util.List;

public class LicenceAssignmentApplicationChangesForm {

  private List<String> changeTypes = new ArrayList<>();

  public List<String> getChangeTypes() {
    return changeTypes;
  }

  public void setChangeTypes(List<String> changeTypes) {
    this.changeTypes = changeTypes;
  }
}
