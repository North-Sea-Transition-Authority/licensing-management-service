package uk.co.nstauthority.licensingmanagementservice.licence.search;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

public class LicenceSearchFilterForm implements Serializable {

  @Serial
  private static final long serialVersionUID = 155413159338411457L;

  private String licenceReference;
  private List<String> licenceTypes;
  private String roundIssuedOn;
  private List<String> licenceStatuses;
  private Integer licenseeOrgGroupId;
  private Integer licenseeOrgUnitId;

  public String getLicenceReference() {
    return licenceReference;
  }

  public void setLicenceReference(String licenceReference) {
    this.licenceReference = licenceReference;
  }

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

  public List<String> getLicenceStatuses() {
    return licenceStatuses;
  }

  public void setLicenceStatuses(List<String> licenceStatuses) {
    this.licenceStatuses = licenceStatuses;
  }

  public Integer getLicenseeOrgGroupId() {
    return licenseeOrgGroupId;
  }

  public void setLicenseeOrgGroupId(Integer licenseeOrgGroupId) {
    this.licenseeOrgGroupId = licenseeOrgGroupId;
  }

  public Integer getLicenseeOrgUnitId() {
    return licenseeOrgUnitId;
  }

  public void setLicenseeOrgUnitId(Integer licenseeOrgUnitId) {
    this.licenseeOrgUnitId = licenseeOrgUnitId;
  }
}
