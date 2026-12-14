package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.assignmentdetails;

import org.apache.commons.lang3.BooleanUtils;
import uk.co.fivium.formlibrary.input.StringInput;
import uk.co.fivium.formlibrary.input.ThreeFieldDateInput;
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

  private Boolean preEmptionAgreements;

  private Boolean preEmptionRightsInvokable;

  private final ThreeFieldDateInput preEmptionLatestDate = new ThreeFieldDateInput(
      "preEmptionLatestDate",
      "the latest date at which this application could be pre-empted"
  );

  private Boolean hasSuspendedWells;

  private final StringInput suspendedWells = new StringInput(
      "suspendedWells",
      "the suspended wells"
  );

  private Boolean hasPipelineChanges;

  private final StringInput pipelineReferences = new StringInput(
      "pipelineReferences",
      "the relevant PWA references"
  );

  private Boolean thirdPartyApprovalsObtained;

  private final StringInput outstandingApprovals = new StringInput(
      "outstandingApprovals",
      "the parties and approvals which are outstanding"
  );

  static LicenceAssignmentApplicationAssignmentDetailsForm from(LicenceAssignmentApplicationDetail detail) {
    var form = new LicenceAssignmentApplicationAssignmentDetailsForm();
    form.getRetainedInterest().setInputValue(detail.getRetainedInterest());
    form.setMasterDeedUsed(detail.getMasterDeedUsed());
    form.setCounterpartyDeed(detail.getCounterpartyDeed());
    form.getControllingInterestVotingArrangements().setInputValue(detail.getControllingInterestVotingArrangements());
    form.getBareBeneficiaries().setInputValue(detail.getBareBeneficiaries());
    form.setPreEmptionAgreements(detail.getPreEmptionAgreements());
    form.setPreEmptionRightsInvokable(detail.getPreEmptionRightsInvokable());
    if (detail.getPreEmptionLatestDate() != null) {
      form.getPreEmptionLatestDate().setDate(detail.getPreEmptionLatestDate());
    }
    form.setHasSuspendedWells(detail.getHasSuspendedWells());
    form.getSuspendedWells().setInputValue(detail.getSuspendedWells());
    form.setHasPipelineChanges(detail.getHasPipelineChanges());
    form.getPipelineReferences().setInputValue(detail.getPipelineReferences());
    form.setThirdPartyApprovalsObtained(detail.getThirdPartyApprovalsObtained());
    form.getOutstandingApprovals().setInputValue(detail.getOutstandingApprovals());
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

  public Boolean getPreEmptionAgreements() {
    return preEmptionAgreements;
  }

  public void setPreEmptionAgreements(Boolean preEmptionAgreements) {
    this.preEmptionAgreements = preEmptionAgreements;
  }

  public Boolean getPreEmptionRightsInvokable() {
    return preEmptionRightsInvokable;
  }

  public void setPreEmptionRightsInvokable(Boolean preEmptionRightsInvokable) {
    this.preEmptionRightsInvokable = preEmptionRightsInvokable;
  }

  public ThreeFieldDateInput getPreEmptionLatestDate() {
    return preEmptionLatestDate;
  }

  public Boolean getHasSuspendedWells() {
    return hasSuspendedWells;
  }

  public void setHasSuspendedWells(Boolean hasSuspendedWells) {
    this.hasSuspendedWells = hasSuspendedWells;
  }

  public StringInput getSuspendedWells() {
    return suspendedWells;
  }

  public Boolean getHasPipelineChanges() {
    return hasPipelineChanges;
  }

  public void setHasPipelineChanges(Boolean hasPipelineChanges) {
    this.hasPipelineChanges = hasPipelineChanges;
  }

  public StringInput getPipelineReferences() {
    return pipelineReferences;
  }

  public Boolean getThirdPartyApprovalsObtained() {
    return thirdPartyApprovalsObtained;
  }

  public void setThirdPartyApprovalsObtained(Boolean thirdPartyApprovalsObtained) {
    this.thirdPartyApprovalsObtained = thirdPartyApprovalsObtained;
  }

  public StringInput getOutstandingApprovals() {
    return outstandingApprovals;
  }

  boolean isCounterpartyDeedAsked(boolean counterpartyDeedApplies) {
    return counterpartyDeedApplies && BooleanUtils.isFalse(masterDeedUsed);
  }

  boolean isPreEmptionRightsInvokableAsked() {
    return BooleanUtils.isTrue(preEmptionAgreements);
  }

  boolean isPreEmptionLatestDateAsked() {
    return isPreEmptionRightsInvokableAsked() && BooleanUtils.isTrue(preEmptionRightsInvokable);
  }

  boolean isSuspendedWellsAsked() {
    return BooleanUtils.isTrue(hasSuspendedWells);
  }

  boolean isPipelineReferencesAsked() {
    return BooleanUtils.isTrue(hasPipelineChanges);
  }

  boolean isOutstandingApprovalsAsked() {
    return BooleanUtils.isFalse(thirdPartyApprovalsObtained);
  }
}
