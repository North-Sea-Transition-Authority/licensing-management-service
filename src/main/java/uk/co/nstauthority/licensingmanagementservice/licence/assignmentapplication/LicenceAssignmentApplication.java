package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import org.hibernate.envers.Audited;
import uk.co.nstauthority.licensingmanagementservice.licence.application.Application;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;

@Audited
@Entity
@DiscriminatorValue("LICENCE_ASSIGNMENT_APPLICATION")
public class LicenceAssignmentApplication extends Application {

  @Override
  public ApplicationType getApplicationType() {
    return ApplicationType.LICENCE_ASSIGNMENT_APPLICATION;
  }
}
