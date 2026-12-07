package uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim;

import java.time.LocalDate;
import java.time.Month;
import java.util.List;

class CsChangeRowTestUtil {

  private CsChangeRowTestUtil() {
  }

  static Builder newBuilder() {
    return new Builder();
  }

  static final class Builder {

    private int rowNumber = 2;
    private String changeId = "CS/2024/1/1";
    private String licenceReference = "CS901";
    private String transactionType = "Assignment";
    private String transactionStatus = "Concluded";
    private String licenceStatus = "Extant";
    private LocalDate dateFinalised = LocalDate.of(2024, Month.FEBRUARY, 1);
    private List<CsParty> licensees = List.of();
    private List<CsParty> explorationOperators = List.of();
    private List<CsParty> storageOperators = List.of();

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

    Builder transactionType(String transactionType) {
      this.transactionType = transactionType;
      return this;
    }

    Builder transactionStatus(String transactionStatus) {
      this.transactionStatus = transactionStatus;
      return this;
    }

    Builder licenceStatus(String licenceStatus) {
      this.licenceStatus = licenceStatus;
      return this;
    }

    Builder dateFinalised(LocalDate dateFinalised) {
      this.dateFinalised = dateFinalised;
      return this;
    }

    Builder licensees(CsParty... licensees) {
      this.licensees = List.of(licensees);
      return this;
    }

    Builder explorationOperators(CsParty... explorationOperators) {
      this.explorationOperators = List.of(explorationOperators);
      return this;
    }

    Builder storageOperators(CsParty... storageOperators) {
      this.storageOperators = List.of(storageOperators);
      return this;
    }

    CsChangeRow build() {
      return new CsChangeRow(
          rowNumber,
          changeId,
          licenceReference,
          transactionType,
          transactionStatus,
          licenceStatus,
          dateFinalised,
          licensees,
          explorationOperators,
          storageOperators
      );
    }
  }
}
