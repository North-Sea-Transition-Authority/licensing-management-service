package uk.co.nstauthority.licensingmanagementservice.mockups.bespokemilestoneamendment;

import java.util.Set;
import uk.co.nstauthority.licensingmanagementservice.components.duration.ThreeFieldDurationInput;

/**
 * Single form shared by every page of the bespoke milestone amendment mockup. Each page only binds the fields it shows,
 * and nothing is validated or persisted. The amendment details fields mirror {@code LicenceWorkProgrammeAmendmentForm}.
 */
public class BespokeMilestoneAmendmentMockupForm {

  private Set<MockSwpApplicationRequestPurposeOption> requestPurposes;

  private String selectedBespokeMilestoneId;

  private Boolean durationExtensionRequired;

  private ThreeFieldDurationInput milestoneExtensionDuration =
      new ThreeFieldDurationInput("milestoneExtensionDuration", "extension duration");

  private Boolean additionalInfoRequired;

  private String milestoneAmendmentInformation;

  private MockBespokeMilestoneAmendmentSummaryOption addAnotherOption;

  public Set<MockSwpApplicationRequestPurposeOption> getRequestPurposes() {
    return requestPurposes;
  }

  public void setRequestPurposes(Set<MockSwpApplicationRequestPurposeOption> requestPurposes) {
    this.requestPurposes = requestPurposes;
  }

  public String getSelectedBespokeMilestoneId() {
    return selectedBespokeMilestoneId;
  }

  public void setSelectedBespokeMilestoneId(String selectedBespokeMilestoneId) {
    this.selectedBespokeMilestoneId = selectedBespokeMilestoneId;
  }

  public Boolean getDurationExtensionRequired() {
    return durationExtensionRequired;
  }

  public void setDurationExtensionRequired(Boolean durationExtensionRequired) {
    this.durationExtensionRequired = durationExtensionRequired;
  }

  public ThreeFieldDurationInput getMilestoneExtensionDuration() {
    return milestoneExtensionDuration;
  }

  public void setMilestoneExtensionDuration(ThreeFieldDurationInput milestoneExtensionDuration) {
    this.milestoneExtensionDuration = milestoneExtensionDuration;
  }

  public Boolean getAdditionalInfoRequired() {
    return additionalInfoRequired;
  }

  public void setAdditionalInfoRequired(Boolean additionalInfoRequired) {
    this.additionalInfoRequired = additionalInfoRequired;
  }

  public String getMilestoneAmendmentInformation() {
    return milestoneAmendmentInformation;
  }

  public void setMilestoneAmendmentInformation(String milestoneAmendmentInformation) {
    this.milestoneAmendmentInformation = milestoneAmendmentInformation;
  }

  public MockBespokeMilestoneAmendmentSummaryOption getAddAnotherOption() {
    return addAnotherOption;
  }

  public void setAddAnotherOption(MockBespokeMilestoneAmendmentSummaryOption addAnotherOption) {
    this.addAnotherOption = addAnotherOption;
  }
}
