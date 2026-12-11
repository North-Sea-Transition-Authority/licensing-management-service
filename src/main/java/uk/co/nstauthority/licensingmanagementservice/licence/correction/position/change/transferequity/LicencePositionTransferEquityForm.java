package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.transferequity;

import uk.co.fivium.formlibrary.input.DecimalInput;

public class LicencePositionTransferEquityForm {

  private String transferFrom;
  private String transferTo;
  private Boolean transferToNewOrganisation;
  private String newOrganisationTransferTo;
  private final DecimalInput equity = new DecimalInput("equity", "the equity to transfer");

  public String getTransferFrom() {
    return transferFrom;
  }

  public void setTransferFrom(String transferFrom) {
    this.transferFrom = transferFrom;
  }

  public String getTransferTo() {
    return transferTo;
  }

  public void setTransferTo(String transferTo) {
    this.transferTo = transferTo;
  }

  public Boolean getTransferToNewOrganisation() {
    return transferToNewOrganisation;
  }

  public void setTransferToNewOrganisation(Boolean transferToNewOrganisation) {
    this.transferToNewOrganisation = transferToNewOrganisation;
  }

  public String getNewOrganisationTransferTo() {
    return newOrganisationTransferTo;
  }

  public void setNewOrganisationTransferTo(String newOrganisationTransferTo) {
    this.newOrganisationTransferTo = newOrganisationTransferTo;
  }

  public DecimalInput getEquity() {
    return equity;
  }

  public boolean isTransferringToNewOrganisation() {
    return Boolean.TRUE.equals(transferToNewOrganisation);
  }

  public String selectedTransferTo() {
    return isTransferringToNewOrganisation() ? newOrganisationTransferTo : transferTo;
  }
}