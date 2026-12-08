package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change;

public class AddPositionChangeForm {

  private String changeType;

  private String subarea;

  private String transferEquitySubarea;

  public String getChangeType() {
    return changeType;
  }

  public void setChangeType(String changeType) {
    this.changeType = changeType;
  }

  public String getSubarea() {
    return subarea;
  }

  public void setSubarea(String subarea) {
    this.subarea = subarea;
  }

  public String getTransferEquitySubarea() {
    return transferEquitySubarea;
  }

  public void setTransferEquitySubarea(String transferEquitySubarea) {
    this.transferEquitySubarea = transferEquitySubarea;
  }
}