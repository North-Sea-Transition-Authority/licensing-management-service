package uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim;

import java.time.LocalDate;
import java.time.Month;

class CsCaseTestUtil {

  private CsCaseTestUtil() {
  }

  static Builder newBuilder() {
    return new Builder();
  }

  static final class Builder {

    private int rowNumber = 5;
    private String changeId = "CS/2024/1/1";
    private String licenceReference = "CS901";
    private String status = "Completed";
    private LocalDate executionDate = LocalDate.of(2024, Month.FEBRUARY, 1);

    private Builder() {
    }

    Builder rowNumber(int rowNumber) {
      this.rowNumber = rowNumber;
      return this;
    }

    Builder changeId(String changeId) {
      this.changeId = changeId;
      return this;
    }

    Builder licenceReference(String licenceReference) {
      this.licenceReference = licenceReference;
      return this;
    }

    Builder status(String status) {
      this.status = status;
      return this;
    }

    Builder executionDate(LocalDate executionDate) {
      this.executionDate = executionDate;
      return this;
    }

    CsCase build() {
      return new CsCase(rowNumber, changeId, licenceReference, status, executionDate);
    }
  }
}
