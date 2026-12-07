package uk.co.nstauthority.licensingmanagementservice.licence.application;

import java.util.Optional;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.teams.Role;

public final class DecisionIssuerRoles {

  private DecisionIssuerRoles() {
  }

  public static Optional<Role> getRequiredRoleForLicenceType(LicenceType licenceType) {
    if (licenceType == LicenceType.CARBON_STORAGE) {
      return Optional.of(Role.DECISION_ISSUER_CARBON_STORAGE);
    }
    if (licenceType == LicenceType.SEAWARD_PRODUCTION) {
      return Optional.of(Role.DECISION_ISSUER_OFFSHORE);
    }
    if (licenceType == LicenceType.LANDWARD_PRODUCTION) {
      return Optional.of(Role.DECISION_ISSUER_ONSHORE);
    }
    return Optional.empty();
  }
}
