package uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim;

import java.time.LocalDate;
import java.time.Month;
import java.util.List;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceStatusType;

class CsMappedLicenceTestUtil {

  private CsMappedLicenceTestUtil() {
  }

  static Builder newBuilder() {
    return new Builder();
  }

  static final class Builder {

    private String licenceReference = "CS901";
    private List<CsMappedPosition> positions = List.of();
    private LicenceStatusType status = LicenceStatusType.EXTANT;
    private LocalDate statusDate = LocalDate.of(2024, Month.FEBRUARY, 1);
    private List<Integer> licenseeIds = List.of();

    private Builder() {
    }

    Builder licenceReference(String licenceReference) {
      this.licenceReference = licenceReference;
      return this;
    }

    Builder positions(CsMappedPosition... positions) {
      this.positions = List.of(positions);
      return this;
    }

    Builder status(LicenceStatusType status) {
      this.status = status;
      return this;
    }

    Builder statusDate(LocalDate statusDate) {
      this.statusDate = statusDate;
      return this;
    }

    Builder licenseeIds(Integer... licenseeIds) {
      this.licenseeIds = List.of(licenseeIds);
      return this;
    }

    CsMappedLicence build() {
      return new CsMappedLicence(licenceReference, positions, status, statusDate, licenseeIds);
    }
  }
}
