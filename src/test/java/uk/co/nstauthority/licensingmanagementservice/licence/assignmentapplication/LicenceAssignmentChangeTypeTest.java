package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;

class LicenceAssignmentChangeTypeTest {

  @Test
  void getOptions_whenSeawardProductionLicence_thenSeawardChangeTypesInDisplayOrder() {
    var options = LicenceAssignmentChangeType.getOptions(LicenceType.SEAWARD_PRODUCTION);

    assertThat(options).containsExactly(
        entry(LicenceAssignmentChangeType.LICENCE_ADMINISTRATOR),
        entry(LicenceAssignmentChangeType.LICENSEE),
        entry(LicenceAssignmentChangeType.SUBAREA_OPERATOR),
        entry(LicenceAssignmentChangeType.SUBAREA_BENEFICIAL_INTEREST),
        entry(LicenceAssignmentChangeType.FIELD_OPERATOR),
        entry(LicenceAssignmentChangeType.FIELD_BENEFICIAL_INTEREST),
        entry(LicenceAssignmentChangeType.BLOCK_SUBAREA),
        entry(LicenceAssignmentChangeType.PRODUCING_AND_PRE_PRODUCING_AREA)
    );
  }

  @Test
  void getOptions_whenLandwardProductionLicence_thenLandwardChangeTypesInDisplayOrder() {
    var options = LicenceAssignmentChangeType.getOptions(LicenceType.LANDWARD_PRODUCTION);

    assertThat(options).containsExactly(
        entry(LicenceAssignmentChangeType.LICENCE_ADMINISTRATOR),
        entry(LicenceAssignmentChangeType.LICENSEE),
        entry(LicenceAssignmentChangeType.SUBAREA_OPERATOR),
        entry(LicenceAssignmentChangeType.SUBAREA_BENEFICIAL_INTEREST),
        entry(LicenceAssignmentChangeType.FIELD_OPERATOR),
        entry(LicenceAssignmentChangeType.FIELD_BENEFICIAL_INTEREST),
        entry(LicenceAssignmentChangeType.BLOCK_SUBAREA)
    );
  }

  @Test
  void getOptions_whenCarbonStorageLicence_thenCarbonStorageChangeTypesInDisplayOrder() {
    var options = LicenceAssignmentChangeType.getOptions(LicenceType.CARBON_STORAGE);

    assertThat(options).containsExactly(
        entry(LicenceAssignmentChangeType.LICENSEE),
        entry(LicenceAssignmentChangeType.STORAGE_OPERATOR),
        entry(LicenceAssignmentChangeType.EXPLORATION_OPERATOR)
    );
  }

  private static Map.Entry<String, String> entry(LicenceAssignmentChangeType changeType) {
    return Map.entry(changeType.name(), changeType.getDisplayName());
  }
}
