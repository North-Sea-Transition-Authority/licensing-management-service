package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.transferequity;

import uk.co.nstauthority.licensingmanagementservice.licence.operation.EquityTransferrerOperation;

public class TransferEquityWithdrawForm {

  private Boolean retainBeneficialInterest;

  public static TransferEquityWithdrawForm from(EquityTransferrerOperation operation) {
    var form = new TransferEquityWithdrawForm();
    form.setRetainBeneficialInterest(operation.retainBeneficialInterest());
    return form;
  }

  public Boolean getRetainBeneficialInterest() {
    return retainBeneficialInterest;
  }

  public void setRetainBeneficialInterest(Boolean retainBeneficialInterest) {
    this.retainBeneficialInterest = retainBeneficialInterest;
  }
}