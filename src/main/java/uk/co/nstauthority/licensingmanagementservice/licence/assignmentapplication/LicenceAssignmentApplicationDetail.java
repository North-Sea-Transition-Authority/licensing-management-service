package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication;

import com.google.common.annotations.VisibleForTesting;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.Hibernate;
import org.hibernate.envers.Audited;
import uk.co.nstauthority.licensingmanagementservice.endpointvalidation.PathVariableEntity;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationDetail;

@Audited
@Entity(name = "licence_assignment_application_details")
@DiscriminatorValue("LICENCE_ASSIGNMENT_APPLICATION")
@PathVariableEntity(pathVariableName = LicenceAssignmentApplicationDetail.LICENCE_ASSIGNMENT_APPLICATION_DETAIL_ID)
public class LicenceAssignmentApplicationDetail extends ApplicationDetail {

  public static final String LICENCE_ASSIGNMENT_APPLICATION_DETAIL_ID = "licenceAssignmentApplicationDetailId";

  @Enumerated(EnumType.STRING)
  private LicenceType licenceType;

  private String applicantReference;

  private LocalDate plannedDate;

  private Boolean hasSupportingDocuments;

  private String additionalInformation;

  private LocalDate contractualEffectiveDate;

  private String assignmentDescription;

  private String rationale;

  private String retainedInterest;

  private Boolean masterDeedUsed;

  private Boolean counterpartyDeed;

  private String controllingInterestVotingArrangements;

  private String bareBeneficiaries;

  private Boolean preEmptionAgreements;

  private Boolean preEmptionRightsInvokable;

  private LocalDate preEmptionLatestDate;

  private Boolean hasSuspendedWells;

  private String suspendedWells;

  private Boolean hasPipelineChanges;

  private String pipelineReferences;

  private Boolean thirdPartyApprovalsObtained;

  private String outstandingApprovals;

  private Boolean workProgrammeCompleted;

  private String remainingObligations;

  public LicenceAssignmentApplicationDetail() {
  }

  @VisibleForTesting
  public LicenceAssignmentApplicationDetail(UUID id) {
    super(id);
  }

  public LicenceAssignmentApplication getLicenceAssignmentApplication() {
    return (LicenceAssignmentApplication) Hibernate.unproxy(getApplication());
  }

  public void setLicenceAssignmentApplication(LicenceAssignmentApplication licenceAssignmentApplication) {
    setApplication(licenceAssignmentApplication);
  }

  public LicenceType getLicenceType() {
    return licenceType;
  }

  public void setLicenceType(LicenceType licenceType) {
    this.licenceType = licenceType;
  }

  public String getApplicantReference() {
    return applicantReference;
  }

  public void setApplicantReference(String applicantReference) {
    this.applicantReference = applicantReference;
  }

  public LocalDate getPlannedDate() {
    return plannedDate;
  }

  public void setPlannedDate(LocalDate plannedDate) {
    this.plannedDate = plannedDate;
  }

  public Boolean getHasSupportingDocuments() {
    return hasSupportingDocuments;
  }

  public void setHasSupportingDocuments(Boolean hasSupportingDocuments) {
    this.hasSupportingDocuments = hasSupportingDocuments;
  }

  public String getAdditionalInformation() {
    return additionalInformation;
  }

  public void setAdditionalInformation(String additionalInformation) {
    this.additionalInformation = additionalInformation;
  }

  public LocalDate getContractualEffectiveDate() {
    return contractualEffectiveDate;
  }

  public void setContractualEffectiveDate(LocalDate contractualEffectiveDate) {
    this.contractualEffectiveDate = contractualEffectiveDate;
  }

  public String getAssignmentDescription() {
    return assignmentDescription;
  }

  public void setAssignmentDescription(String assignmentDescription) {
    this.assignmentDescription = assignmentDescription;
  }

  public String getRationale() {
    return rationale;
  }

  public void setRationale(String rationale) {
    this.rationale = rationale;
  }

  public String getRetainedInterest() {
    return retainedInterest;
  }

  public void setRetainedInterest(String retainedInterest) {
    this.retainedInterest = retainedInterest;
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

  public String getControllingInterestVotingArrangements() {
    return controllingInterestVotingArrangements;
  }

  public void setControllingInterestVotingArrangements(String controllingInterestVotingArrangements) {
    this.controllingInterestVotingArrangements = controllingInterestVotingArrangements;
  }

  public String getBareBeneficiaries() {
    return bareBeneficiaries;
  }

  public void setBareBeneficiaries(String bareBeneficiaries) {
    this.bareBeneficiaries = bareBeneficiaries;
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

  public LocalDate getPreEmptionLatestDate() {
    return preEmptionLatestDate;
  }

  public void setPreEmptionLatestDate(LocalDate preEmptionLatestDate) {
    this.preEmptionLatestDate = preEmptionLatestDate;
  }

  public Boolean getHasSuspendedWells() {
    return hasSuspendedWells;
  }

  public void setHasSuspendedWells(Boolean hasSuspendedWells) {
    this.hasSuspendedWells = hasSuspendedWells;
  }

  public String getSuspendedWells() {
    return suspendedWells;
  }

  public void setSuspendedWells(String suspendedWells) {
    this.suspendedWells = suspendedWells;
  }

  public Boolean getHasPipelineChanges() {
    return hasPipelineChanges;
  }

  public void setHasPipelineChanges(Boolean hasPipelineChanges) {
    this.hasPipelineChanges = hasPipelineChanges;
  }

  public String getPipelineReferences() {
    return pipelineReferences;
  }

  public void setPipelineReferences(String pipelineReferences) {
    this.pipelineReferences = pipelineReferences;
  }

  public Boolean getThirdPartyApprovalsObtained() {
    return thirdPartyApprovalsObtained;
  }

  public void setThirdPartyApprovalsObtained(Boolean thirdPartyApprovalsObtained) {
    this.thirdPartyApprovalsObtained = thirdPartyApprovalsObtained;
  }

  public String getOutstandingApprovals() {
    return outstandingApprovals;
  }

  public void setOutstandingApprovals(String outstandingApprovals) {
    this.outstandingApprovals = outstandingApprovals;
  }

  public Boolean getWorkProgrammeCompleted() {
    return workProgrammeCompleted;
  }

  public void setWorkProgrammeCompleted(Boolean workProgrammeCompleted) {
    this.workProgrammeCompleted = workProgrammeCompleted;
  }

  public String getRemainingObligations() {
    return remainingObligations;
  }

  public void setRemainingObligations(String remainingObligations) {
    this.remainingObligations = remainingObligations;
  }
}
