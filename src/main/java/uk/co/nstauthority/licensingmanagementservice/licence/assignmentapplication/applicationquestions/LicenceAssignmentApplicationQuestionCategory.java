package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions;

import java.util.Collection;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.AddPositionChangeType;
import uk.co.nstauthority.licensingmanagementservice.util.enumutil.IgnoreMaterialisationRule;

@IgnoreMaterialisationRule
public enum LicenceAssignmentApplicationQuestionCategory {

  TRANSACTION_BACKGROUND("Transaction background and legal arrangements"),
  SUPPORTING_INFORMATION("Supporting information");

  private final String displayName;

  LicenceAssignmentApplicationQuestionCategory(String displayName) {
    this.displayName = displayName;
  }

  public String getDisplayName() {
    return displayName;
  }

  public boolean isApplicable(Collection<AddPositionChangeType> changeTypes) {
    return switch (this) {
      case TRANSACTION_BACKGROUND -> !changeTypes.isEmpty();
      case SUPPORTING_INFORMATION -> true;
    };
  }
}
