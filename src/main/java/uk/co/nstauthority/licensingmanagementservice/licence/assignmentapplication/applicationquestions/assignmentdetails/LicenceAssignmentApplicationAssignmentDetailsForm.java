package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.assignmentdetails;

import org.apache.commons.lang3.BooleanUtils;
import uk.co.fivium.formlibrary.input.StringInput;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;

public class LicenceAssignmentApplicationAssignmentDetailsForm {

  private final StringInput retainedInterest = new StringInput(
      "retainedInterest",
      "the retained interest"
  );

  private Boolean masterDeedUsed;

  private Boolean counterpartyDeed;

  private final StringInput controllingInterestVotingArrangements = new StringInput(
      "controllingInterestVotingArrangements",
      "the controlling interest voting arrangements"
  );

  private final StringInput bareBeneficiaries = new StringInput(
      "bareBeneficiaries",
      "the bare beneficiaries"
  );

  static LicenceAssignmentApplicationAssignmentDetailsForm from(LicenceAssignmentApplicationDetail detail) {
    var form = new LicenceAssignmentApplicationAssignmentDetailsForm();
    form.getRetainedInterest().setInputValue(detail.getRetainedInterest());
    form.setMasterDeedUsed(detail.getMasterDeedUsed());
    form.setCounterpartyDeed(detail.getCounterpartyDeed());
    form.getControllingInterestVotingArrangements().setInputValue(detail.getControllingInterestVotingArrangements());
    form.getBareBeneficiaries().setInputValue(detail.getBareBeneficiaries());
    return form;
  }

  public StringInput getRetainedInterest() {
    return retainedInterest;
  }

  public Boolean getMasterDeedUsed() {
    return masterDeedUsed;
  }

  public void setMasterDeedUsed(Boolean masterDeedUsed) {
    this.masterDeedUsed = masterDeedUsed;
  }

  public Boolean getCounterpartyDeed() {
    return counterpartyDeed;
  }

  public void setCounterpartyDeed(Boolean counterpartyDeed) {
    this.counterpartyDeed = counterpartyDeed;
  }

  public StringInput getControllingInterestVotingArrangements() {
    return controllingInterestVotingArrangements;
  }

  public StringInput getBareBeneficiaries() {
    return bareBeneficiaries;
  }

  boolean isCounterpartyDeedAsked(boolean counterpartyDeedApplies) {
    return counterpartyDeedApplies && BooleanUtils.isFalse(masterDeedUsed);
  }
}
