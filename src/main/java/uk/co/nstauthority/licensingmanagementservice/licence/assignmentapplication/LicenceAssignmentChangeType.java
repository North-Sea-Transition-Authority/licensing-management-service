package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication;

import java.util.Arrays;
import java.util.Map;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.util.enumutil.Displayable;
import uk.co.nstauthority.licensingmanagementservice.util.enumutil.DisplayableEnumOptionUtil;

public enum LicenceAssignmentChangeType implements Displayable {
  LICENCE_ADMINISTRATOR("Licence administrator"),
  LICENSEE("Licensee"),
  STORAGE_OPERATOR("Storage operator"),
  EXPLORATION_OPERATOR("Exploration operator"),
  SUBAREA_OPERATOR("Subarea operator"),
  SUBAREA_BENEFICIAL_INTEREST("Subarea beneficial interest"),
  FIELD_OPERATOR("Field operator"),
  FIELD_BENEFICIAL_INTEREST("Field beneficial interest"),
  BLOCK_SUBAREA("Block subarea"),
  PRODUCING_AND_PRE_PRODUCING_AREA("Producing and pre-producing area");

  private final String displayName;

  LicenceAssignmentChangeType(String displayName) {
    this.displayName = displayName;
  }

  @Override
  public int getDisplayOrder() {
    return ordinal();
  }

  @Override
  public String getDisplayName() {
    return displayName;
  }

  public boolean isAvailableFor(LicenceType licenceType) {
    return switch (this) {
      case LICENCE_ADMINISTRATOR, SUBAREA_OPERATOR, SUBAREA_BENEFICIAL_INTEREST, FIELD_OPERATOR,
           FIELD_BENEFICIAL_INTEREST, BLOCK_SUBAREA -> licenceType.isProduction();
      case LICENSEE -> licenceType.isProduction() || LicenceType.CARBON_STORAGE == licenceType;
      case STORAGE_OPERATOR, EXPLORATION_OPERATOR -> LicenceType.CARBON_STORAGE == licenceType;
      case PRODUCING_AND_PRE_PRODUCING_AREA -> LicenceType.SEAWARD_PRODUCTION == licenceType;
    };
  }

  public static Map<String, String> getOptions(LicenceType licenceType) {
    return DisplayableEnumOptionUtil.getDisplayableOptionsFromStream(
        Arrays.stream(values()).filter(changeType -> changeType.isAvailableFor(licenceType))
    );
  }
}
