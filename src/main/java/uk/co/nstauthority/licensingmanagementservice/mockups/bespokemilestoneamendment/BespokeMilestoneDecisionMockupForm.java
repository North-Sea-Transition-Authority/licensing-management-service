package uk.co.nstauthority.licensingmanagementservice.mockups.bespokemilestoneamendment;

import uk.co.nstauthority.licensingmanagementservice.components.duration.ThreeFieldDurationInput;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.recordofdecision.RecordOfDecisionResponse;

/**
 * Single form shared by every page of the bespoke milestone decision mockup. Each page only binds the fields it shows,
 * and nothing is validated or persisted.
 */
public class BespokeMilestoneDecisionMockupForm {

  private RecordOfDecisionResponse extensionDecision;

  private RecordOfDecisionResponse workProgrammeDecision;

  private RecordOfDecisionResponse bespokeMilestoneDecision;

  private String selectedBespokeMilestoneId;

  private Boolean extendDuration;

  private ThreeFieldDurationInput extendedDuration = new ThreeFieldDurationInput("extendedDuration", "extended duration");

  private Boolean amendText;

  private String amendedDescription;

  private MockBespokeMilestoneDecisionSummaryOption addAnotherOption;

  public RecordOfDecisionResponse getExtensionDecision() {
    return extensionDecision;
  }

  public void setExtensionDecision(RecordOfDecisionResponse extensionDecision) {
    this.extensionDecision = extensionDecision;
  }

  public RecordOfDecisionResponse getWorkProgrammeDecision() {
    return workProgrammeDecision;
  }

  public void setWorkProgrammeDecision(RecordOfDecisionResponse workProgrammeDecision) {
    this.workProgrammeDecision = workProgrammeDecision;
  }

  public RecordOfDecisionResponse getBespokeMilestoneDecision() {
    return bespokeMilestoneDecision;
  }

  public void setBespokeMilestoneDecision(RecordOfDecisionResponse bespokeMilestoneDecision) {
    this.bespokeMilestoneDecision = bespokeMilestoneDecision;
  }

  public String getSelectedBespokeMilestoneId() {
    return selectedBespokeMilestoneId;
  }

  public void setSelectedBespokeMilestoneId(String selectedBespokeMilestoneId) {
    this.selectedBespokeMilestoneId = selectedBespokeMilestoneId;
  }

  public Boolean getExtendDuration() {
    return extendDuration;
  }

  public void setExtendDuration(Boolean extendDuration) {
    this.extendDuration = extendDuration;
  }

  public Boolean getAmendText() {
    return amendText;
  }

  public void setAmendText(Boolean amendText) {
    this.amendText = amendText;
  }

  public ThreeFieldDurationInput getExtendedDuration() {
    return extendedDuration;
  }

  public void setExtendedDuration(ThreeFieldDurationInput extendedDuration) {
    this.extendedDuration = extendedDuration;
  }

  public String getAmendedDescription() {
    return amendedDescription;
  }

  public void setAmendedDescription(String amendedDescription) {
    this.amendedDescription = amendedDescription;
  }

  public MockBespokeMilestoneDecisionSummaryOption getAddAnotherOption() {
    return addAnotherOption;
  }

  public void setAddAnotherOption(MockBespokeMilestoneDecisionSummaryOption addAnotherOption) {
    this.addAnotherOption = addAnotherOption;
  }
}
