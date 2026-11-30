package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;
import org.hibernate.envers.Audited;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;

@Audited
@Entity(name = "licence_assignment_application_licences")
public class LicenceAssignmentApplicationLicence {

  @Id
  @UuidGenerator
  private UUID id;

  @ManyToOne
  @JoinColumn(name = "application_detail_id")
  private LicenceAssignmentApplicationDetail applicationDetail;

  @ManyToOne
  @JoinColumn(name = "licence_id")
  private Licence licence;

  private int displayOrder;

  public LicenceAssignmentApplicationLicence() {
  }

  LicenceAssignmentApplicationLicence(LicenceAssignmentApplicationDetail applicationDetail, Licence licence) {
    this.applicationDetail = applicationDetail;
    this.licence = licence;
  }

  public UUID getId() {
    return id;
  }

  public void setId(UUID id) {
    this.id = id;
  }

  public LicenceAssignmentApplicationDetail getApplicationDetail() {
    return applicationDetail;
  }

  public void setApplicationDetail(LicenceAssignmentApplicationDetail applicationDetail) {
    this.applicationDetail = applicationDetail;
  }

  public Licence getLicence() {
    return licence;
  }

  public void setLicence(Licence licence) {
    this.licence = licence;
  }

  public int getDisplayOrder() {
    return displayOrder;
  }

  public void setDisplayOrder(int displayOrder) {
    this.displayOrder = displayOrder;
  }
}
