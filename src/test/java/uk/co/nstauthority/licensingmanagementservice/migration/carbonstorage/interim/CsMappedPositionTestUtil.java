package uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim;

import java.time.LocalDate;
import java.time.Month;
import java.util.ArrayList;
import java.util.List;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenceOperation;

class CsMappedPositionTestUtil {

  private CsMappedPositionTestUtil() {
  }

  static Builder newBuilder() {
    return new Builder();
  }

  static final class Builder {

    private String changeId = "CS/2024/1/1";
    private LocalDate positionDate = LocalDate.of(2024, Month.FEBRUARY, 1);
    private final List<List<LicenceOperation>> changes = new ArrayList<>();

    private Builder() {
    }

    Builder changeId(String changeId) {
      this.changeId = changeId;
      return this;
    }

    Builder positionDate(LocalDate positionDate) {
      this.positionDate = positionDate;
      return this;
    }

    /**
     * Adds one change, made of the given operations, after any already added.
     */
    Builder change(LicenceOperation... operations) {
      this.changes.add(List.of(operations));
      return this;
    }

    CsMappedPosition build() {
      return new CsMappedPosition(changeId, positionDate, List.copyOf(changes));
    }
  }
}
