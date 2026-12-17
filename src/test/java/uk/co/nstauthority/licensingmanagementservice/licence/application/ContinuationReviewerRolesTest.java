package uk.co.nstauthority.licensingmanagementservice.licence.application;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.teams.Role;

@ExtendWith(MockitoExtension.class)
class ContinuationReviewerRolesTest {

  @Test
  void getRequiredRoleForLicenceType_whenSeawardProduction_thenContinuationReviewerOffshore() {
    assertThat(ContinuationReviewerRoles.getRequiredRoleForLicenceType(LicenceType.SEAWARD_PRODUCTION))
        .contains(Role.CONTINUATION_REVIEWER_OFFSHORE);
  }

  @Test
  void getRequiredRoleForLicenceType_whenLandwardProduction_thenContinuationReviewerOnshore() {
    assertThat(ContinuationReviewerRoles.getRequiredRoleForLicenceType(LicenceType.LANDWARD_PRODUCTION))
        .contains(Role.CONTINUATION_REVIEWER_ONSHORE);
  }

  @ParameterizedTest
  @EnumSource(
      value = LicenceType.class,
      mode = EnumSource.Mode.EXCLUDE,
      names = {"LANDWARD_PRODUCTION", "SEAWARD_PRODUCTION"}
  )
  void getRequiredRoleForLicenceType_whenNoContinuationReviewerRole_thenEmpty(LicenceType licenceType) {
    assertThat(ContinuationReviewerRoles.getRequiredRoleForLicenceType(licenceType)).isEmpty();
  }

  @Test
  void getRequiredRoleForLicenceType_whenNullLicenceType_thenEmpty() {
    assertThat(ContinuationReviewerRoles.getRequiredRoleForLicenceType(null)).isEmpty();
  }
}
