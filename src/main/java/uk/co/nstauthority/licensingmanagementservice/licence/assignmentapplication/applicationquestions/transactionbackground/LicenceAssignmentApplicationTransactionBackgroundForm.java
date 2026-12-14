package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.transactionbackground;

import uk.co.fivium.formlibrary.input.StringInput;
import uk.co.fivium.formlibrary.input.ThreeFieldDateInput;

public class LicenceAssignmentApplicationTransactionBackgroundForm {

  private final ThreeFieldDateInput contractualEffectiveDate = new ThreeFieldDateInput(
      "contractualEffectiveDate",
      "a contractual effective date"
  );

  private final StringInput assignmentDescription = new StringInput(
      "assignmentDescription",
      "a description of the assignment"
  );

  private final StringInput rationale = new StringInput(
      "rationale",
      "a rationale"
  );

  public ThreeFieldDateInput getContractualEffectiveDate() {
    return contractualEffectiveDate;
  }

  public StringInput getAssignmentDescription() {
    return assignmentDescription;
  }

  public StringInput getRationale() {
    return rationale;
  }
}
