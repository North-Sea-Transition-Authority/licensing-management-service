package uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.uploaddsp;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import uk.co.fivium.fileuploadlibrary.fds.UploadedFileForm;
import uk.co.fivium.formlibrary.input.ThreeFieldDateInput;

public class UploadDspForm {

  public static final String FINAL_DSP_TARGET = "FINAL_DSP";

  private ThreeFieldDateInput decisionDate = new ThreeFieldDateInput("decisionDate", "decision date");
  private UploadDspAction dspAction;
  private List<UploadedFileForm> finalDecisionSupportPapers = new ArrayList<>();
  private List<UploadedFileForm> dspAddendums = new ArrayList<>();
  private String replaceTarget;
  private List<List<UploadedFileForm>> correctedAddendums = new ArrayList<>();

  public ThreeFieldDateInput getDecisionDate() {
    return decisionDate;
  }

  public void setDecisionDate(ThreeFieldDateInput decisionDate) {
    this.decisionDate = decisionDate;
  }

  public UploadDspAction getDspAction() {
    return dspAction;
  }

  public void setDspAction(UploadDspAction dspAction) {
    this.dspAction = dspAction;
  }

  public List<UploadedFileForm> getDspAddendums() {
    return dspAddendums;
  }

  public void setDspAddendums(List<UploadedFileForm> dspAddendums) {
    this.dspAddendums = dspAddendums;
  }

  public String getReplaceTarget() {
    return replaceTarget;
  }

  public void setReplaceTarget(String replaceTarget) {
    this.replaceTarget = replaceTarget;
  }

  public List<List<UploadedFileForm>> getCorrectedAddendums() {
    return correctedAddendums;
  }

  public void setCorrectedAddendums(List<List<UploadedFileForm>> correctedAddendums) {
    this.correctedAddendums = correctedAddendums;
  }

  public Optional<Integer> getReplacedAddendumIndex(List<UUID> addendumIds) {
    if (replaceTarget == null || FINAL_DSP_TARGET.equals(replaceTarget)) {
      return Optional.empty();
    }
    try {
      var index = addendumIds.indexOf(UUID.fromString(replaceTarget));
      return index < 0 ? Optional.empty() : Optional.of(index);
    } catch (IllegalArgumentException e) {
      return Optional.empty();
    }
  }

  public List<UploadedFileForm> getCorrectedAddendumFiles(int index) {
    return index < correctedAddendums.size() && correctedAddendums.get(index) != null
        ? correctedAddendums.get(index)
        : new ArrayList<>();
  }

  public List<UploadedFileForm> getFinalDecisionSupportPapers() {
    return finalDecisionSupportPapers;
  }

  public void setFinalDecisionSupportPapers(List<UploadedFileForm> finalDecisionSupportPapers) {
    this.finalDecisionSupportPapers = finalDecisionSupportPapers;
  }
}
