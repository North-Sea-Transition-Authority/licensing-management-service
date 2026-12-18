package uk.co.nstauthority.licensingmanagementservice.licence.crosslicenceeventtracker;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

public class EventTrackerForm implements Serializable {

  @Serial
  private static final long serialVersionUID = 1L;

  private List<String> licenceTypes;
  private String roundIssuedOn;
  private List<String> requestTypes;
  private String fromDate;
  private String toDate;
  private Integer licenseeOrgUnitId;
  private Integer licenseeOrgGroupId;
  private List<String> eventStatuses;

  public String getRoundIssuedOn() {
    return roundIssuedOn;
  }

  public void setRoundIssuedOn(String roundIssuedOn) {
    this.roundIssuedOn = roundIssuedOn;
  }

  public List<String> getLicenceTypes() {
    return licenceTypes;
  }

  public void setLicenceTypes(List<String> licenceTypes) {
    this.licenceTypes = licenceTypes;
  }

  public List<String> getRequestTypes() {
    return requestTypes;
  }

  public void setRequestTypes(List<String> requestTypes) {
    this.requestTypes = requestTypes;
  }

  public String getFromDate() {
    return fromDate;
  }

  public void setFromDate(String fromDate) {
    this.fromDate = fromDate;
  }

  public String getToDate() {
    return toDate;
  }

  public void setToDate(String toDate) {
    this.toDate = toDate;
  }

  public Integer getLicenseeOrgUnitId() {
    return licenseeOrgUnitId;
  }

  public void setLicenseeOrgUnitId(Integer licenseeOrgUnitId) {
    this.licenseeOrgUnitId = licenseeOrgUnitId;
  }

  public Integer getLicenseeOrgGroupId() {
    return licenseeOrgGroupId;
  }

  public void setLicenseeOrgGroupId(Integer licenseeOrgGroupId) {
    this.licenseeOrgGroupId = licenseeOrgGroupId;
  }

  public List<String> getEventStatuses() {
    return eventStatuses;
  }

  public void setEventStatuses(List<String> eventStatuses) {
    this.eventStatuses = eventStatuses;
  }
}
