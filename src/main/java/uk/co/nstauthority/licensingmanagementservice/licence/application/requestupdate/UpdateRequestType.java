package uk.co.nstauthority.licensingmanagementservice.licence.application.requestupdate;

import java.util.Map;
import uk.co.nstauthority.licensingmanagementservice.util.enumutil.Displayable;
import uk.co.nstauthority.licensingmanagementservice.util.enumutil.DisplayableEnumOptionUtil;

public enum UpdateRequestType implements Displayable {
  APPLICATION_UPDATE("Application update", 10),
  FURTHER_INFORMATION_REQUEST("Further information request", 20);

  private final String displayName;
  private final int displayOrder;

  UpdateRequestType(String displayName, int displayOrder) {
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

  public static Map<String, String> getOptions() {
    return DisplayableEnumOptionUtil.getDisplayableOptions(UpdateRequestType.class);
  }
}
