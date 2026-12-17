package uk.co.nstauthority.licensingmanagementservice.licence.continuation;

import java.time.Instant;
import java.util.UUID;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.LicenceSchedule;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduledetail.LicenceScheduleDetail;

public class LicenceContinuationApplicationTestUtil {

  private LicenceContinuationApplicationTestUtil() {}

  public static Builder builder() {
    return new Builder();
  }

  public static class Builder {
    private UUID id = UUID.randomUUID();
    private LicenceContinuationApplication licenceContinuationApplication;
    private Integer versionNumber = 1;
    private ApplicationStatus status = ApplicationStatus.DRAFT;
    private Instant submittedDatetime;
    private Long createdByWuaId;
    private Long submittedByWuaId;
    private String applicationReference;
    private LicenceType licenceType = LicenceType.SEAWARD_PRODUCTION;

    private Builder() {}

    public Builder withId(UUID id) {
      this.id = id;
      return this;
    }

    public Builder withLicenceContinuationApplication(LicenceContinuationApplication licenceContinuationApplication) {
      this.licenceContinuationApplication = licenceContinuationApplication;
      return this;
    }

    public Builder withVersionNumber(Integer versionNumber) {
      this.versionNumber = versionNumber;
      return this;
    }

    public Builder withStatus(ApplicationStatus status) {
      this.status = status;
      return this;
    }

    public Builder withSubmittedDatetime(Instant submittedDatetime) {
      this.submittedDatetime = submittedDatetime;
      return this;
    }

    public Builder withCreatedByWuaId(Long createdByWuaId) {
      this.createdByWuaId = createdByWuaId;
      return this;
    }

    public Builder withSubmittedByWuaId(Long submittedByWuaId) {
      this.submittedByWuaId = submittedByWuaId;
      return this;
    }

    public Builder withApplicationReference(String applicationReference) {
      this.applicationReference = applicationReference;
      return this;
    }

    public Builder withLicenceType(LicenceType licenceType) {
      this.licenceType = licenceType;
      return this;
    }

    public LicenceContinuationApplicationDetail build() {
      var licenceContinuationApplicationDetail = new LicenceContinuationApplicationDetail();
      licenceContinuationApplicationDetail.setId(id);
      licenceContinuationApplicationDetail.setVersionNumber(versionNumber);
      licenceContinuationApplicationDetail.setStatus(status);
      licenceContinuationApplicationDetail.setSubmittedDatetime(submittedDatetime);
      licenceContinuationApplicationDetail.setCreatedByWuaId(createdByWuaId);
      licenceContinuationApplicationDetail.setSubmittedByWuaId(submittedByWuaId);

      if (licenceContinuationApplication == null) {
        var app = new LicenceContinuationApplication();
        app.setId(UUID.randomUUID());
        app.setApplicationReference(applicationReference);
        var defaultLicence = new Licence();
        defaultLicence.setType(licenceType);
        var defaultSchedule = new LicenceSchedule();
        defaultSchedule.setLicence(defaultLicence);
        app.setLicenceSchedule(defaultSchedule);
        licenceContinuationApplicationDetail.setLicenceContinuationApplication(app);
      } else {
        licenceContinuationApplication.setApplicationReference(applicationReference);
        licenceContinuationApplicationDetail.setLicenceContinuationApplication(licenceContinuationApplication);
      }
      return licenceContinuationApplicationDetail;
    }
  }

  public static LicenceContinuationApplication createLicenceContinuationApplication(LicenceScheduleDetail licenceScheduleDetail) {
    var licenceContinuationApplication = new LicenceContinuationApplication();
    licenceContinuationApplication.setId(UUID.randomUUID());
    licenceContinuationApplication.setLicenceSchedule(licenceScheduleDetail.getLicenceSchedule());
    return licenceContinuationApplication;
  }

  public static LicenceContinuationApplicationDetail createLicenceContinuationApplicationDetail(LicenceScheduleDetail licenceScheduleDetail) {
    var licenceContinuationApplication = createLicenceContinuationApplication(licenceScheduleDetail);
    return builder()
        .withLicenceContinuationApplication(licenceContinuationApplication)
        .build();
  }
}