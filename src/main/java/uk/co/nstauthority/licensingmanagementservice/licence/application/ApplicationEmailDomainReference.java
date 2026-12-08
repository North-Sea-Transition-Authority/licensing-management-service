package uk.co.nstauthority.licensingmanagementservice.licence.application;

import uk.co.fivium.digitalnotificationlibrary.core.notification.DomainReference;

public final class ApplicationEmailDomainReference {

  public static final String DOMAIN_TYPE = "APPLICATION";

  private ApplicationEmailDomainReference() {
  }

  public static DomainReference from(Application application) {
    return DomainReference.from(application.getId().toString(), DOMAIN_TYPE);
  }
}
