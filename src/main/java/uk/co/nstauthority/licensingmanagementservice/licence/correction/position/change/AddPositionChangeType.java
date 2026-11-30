package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change;

import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.util.enumutil.Displayable;

public enum AddPositionChangeType implements Displayable {
  ADMINISTRATOR(10, "Administrator change"),
  SET_EQUITY(20, "Set equity"),
  TRANSFER_EQUITY(30, "Transfer equity"),
  PARTIAL_SURRENDER(40, "Partial surrender"),
  SUBAREA(50, "Subarea change"),
  LICENSEE(60, "Licensee change"),
  STORAGE_OPERATOR(70, "Storage operator change"),
  EXPLORATION_OPERATOR(80, "Exploration operator change"),
  SUBAREA_SET_EQUITY(90, "Subarea set equity change"),
  SUBAREA_END(100, "Subarea end change")
  ;

  private final int displayOrder;
  private final String displayName;

  AddPositionChangeType(int displayOrder, String displayName) {
    this.displayOrder = displayOrder;
    this.displayName = displayName;
  }

  @Override
  public int getDisplayOrder() {
    return displayOrder;
  }

  @Override
  public String getDisplayName() {
    return displayName;
  }

  public boolean isAvailableFor(LicenceType licenceType) {
    return switch (this) {
      case ADMINISTRATOR, SUBAREA, SUBAREA_SET_EQUITY, SUBAREA_END -> licenceType.isProduction();
      case PARTIAL_SURRENDER, LICENSEE -> licenceType.isProduction() || LicenceType.CARBON_STORAGE == licenceType;
      case SET_EQUITY, TRANSFER_EQUITY, STORAGE_OPERATOR, EXPLORATION_OPERATOR -> LicenceType.CARBON_STORAGE.equals(licenceType);
    };
  }
}