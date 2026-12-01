package uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation;

import uk.co.nstauthority.licensingmanagementservice.util.enumutil.Displayable;

public enum FurtherInformationRequestStatus implements Displayable {
  OPEN("Open", 10),
  RESPONDED("Responded", 20);

  private final String displayName;
  private final int displayOrder;

  FurtherInformationRequestStatus(String displayName, int displayOrder) {
    this.displayName = displayName;
    this.displayOrder = displayOrder;
  }

  @Override
  public String getDisplayName() {
    return displayName;
  }

  @Override
  public int getDisplayOrder() {
    return displayOrder;
  }
}
