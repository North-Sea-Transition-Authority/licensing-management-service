package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change;

import java.util.Arrays;
import java.util.Map;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.util.enumutil.Displayable;
import uk.co.nstauthority.licensingmanagementservice.util.enumutil.DisplayableEnumOptionUtil;

public enum AddPositionChangeType implements Displayable {
  ADMINISTRATOR(10, "Licence administrator"),
  SET_EQUITY(20, "Set equity"),
  TRANSFER_EQUITY(30, "Transfer equity"),
  PARTIAL_SURRENDER(40, "Partial surrender"),
  SUBAREA(50, "Subarea change"),
  LICENSEE(60, "Licensee"),
  STORAGE_OPERATOR(70, "Storage operator"),
  EXPLORATION_OPERATOR(80, "Exploration operator"),
  SUBAREA_SET_EQUITY(90, "Subarea set equity change"),
  SUBAREA_TRANSFER_EQUITY(95, "Subarea transfer equity change"),
  SUBAREA_END(100, "Subarea end change"),
  SUBAREA_OPERATOR(110, "Subarea operator"),
  SUBAREA_BENEFICIAL_INTEREST(120, "Subarea beneficial interest"),
  FIELD_OPERATOR(130, "Field operator"),
  FIELD_BENEFICIAL_INTEREST(140, "Field beneficial interest"),
  BLOCK_SUBAREA(150, "Block subarea"),
  PRODUCING_AND_PRE_PRODUCING_AREA(160, "Producing and pre-producing area")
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

  public boolean isAvailableForCorrection(LicenceType licenceType) {
    return switch (this) {
      case ADMINISTRATOR, SUBAREA, SUBAREA_SET_EQUITY, SUBAREA_TRANSFER_EQUITY, SUBAREA_END -> licenceType.isProduction();
      case PARTIAL_SURRENDER, LICENSEE -> licenceType.isProduction() || LicenceType.CARBON_STORAGE == licenceType;
      case SET_EQUITY, TRANSFER_EQUITY, STORAGE_OPERATOR, EXPLORATION_OPERATOR -> LicenceType.CARBON_STORAGE.equals(licenceType);
      case SUBAREA_OPERATOR, SUBAREA_BENEFICIAL_INTEREST, FIELD_OPERATOR, FIELD_BENEFICIAL_INTEREST, BLOCK_SUBAREA,
           PRODUCING_AND_PRE_PRODUCING_AREA -> false;
    };
  }

  public boolean isAvailableForAssignment(LicenceType licenceType) {
    return switch (this) {
      case ADMINISTRATOR, SUBAREA_OPERATOR, SUBAREA_BENEFICIAL_INTEREST, FIELD_OPERATOR, FIELD_BENEFICIAL_INTEREST,
           BLOCK_SUBAREA -> licenceType.isProduction();
      case LICENSEE -> licenceType.isProduction() || LicenceType.CARBON_STORAGE == licenceType;
      case STORAGE_OPERATOR, EXPLORATION_OPERATOR -> LicenceType.CARBON_STORAGE == licenceType;
      case PRODUCING_AND_PRE_PRODUCING_AREA -> LicenceType.SEAWARD_PRODUCTION == licenceType;
      case SET_EQUITY, TRANSFER_EQUITY, PARTIAL_SURRENDER, SUBAREA, SUBAREA_SET_EQUITY, SUBAREA_TRANSFER_EQUITY,
           SUBAREA_END -> false;
    };
  }

  public static Map<String, String> getAssignmentOptions(LicenceType licenceType) {
    return DisplayableEnumOptionUtil.getDisplayableOptionsFromStream(
        Arrays.stream(values()).filter(changeType -> changeType.isAvailableForAssignment(licenceType))
    );
  }
}
