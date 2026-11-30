package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication;

import com.google.common.annotations.VisibleForTesting;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;
import org.hibernate.envers.Audited;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.AddPositionChangeType;

@Audited
@Entity(name = "licence_assignment_application_changes")
public class LicenceAssignmentApplicationChange {

  @Id
  @UuidGenerator
  private UUID id;

  @ManyToOne
  @JoinColumn(name = "application_licence_id")
  private LicenceAssignmentApplicationLicence applicationLicence;

  @Enumerated(EnumType.STRING)
  private AddPositionChangeType changeType;

  public LicenceAssignmentApplicationChange() {
  }

  LicenceAssignmentApplicationChange(
      LicenceAssignmentApplicationLicence applicationLicence,
      AddPositionChangeType changeType
  ) {
    this.applicationLicence = applicationLicence;
    this.changeType = changeType;
  }

  public UUID getId() {
    return id;
  }

  @VisibleForTesting
  public void setId(UUID id) {
    this.id = id;
  }

  public LicenceAssignmentApplicationLicence getApplicationLicence() {
    return applicationLicence;
  }

  public void setApplicationLicence(LicenceAssignmentApplicationLicence applicationLicence) {
    this.applicationLicence = applicationLicence;
  }

  public AddPositionChangeType getChangeType() {
    return changeType;
  }

  public void setChangeType(AddPositionChangeType changeType) {
    this.changeType = changeType;
  }
}
