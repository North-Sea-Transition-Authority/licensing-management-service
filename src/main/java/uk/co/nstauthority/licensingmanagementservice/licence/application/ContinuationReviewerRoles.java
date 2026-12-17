package uk.co.nstauthority.licensingmanagementservice.licence.application;

import java.util.Optional;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.teams.Role;

public final class ContinuationReviewerRoles {

  private ContinuationReviewerRoles() {
  }

  public static Optional<Role> getRequiredRoleForLicenceType(LicenceType licenceType) {
    if (licenceType == LicenceType.SEAWARD_PRODUCTION) {
      return Optional.of(Role.CONTINUATION_REVIEWER_OFFSHORE);
    }
    if (licenceType == LicenceType.LANDWARD_PRODUCTION) {
      return Optional.of(Role.CONTINUATION_REVIEWER_ONSHORE);
    }
    return Optional.empty();
  }
}
