package uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim;

import java.math.BigDecimal;
import java.time.LocalDate;

class CsPartyTestUtil {

  private CsPartyTestUtil() {
  }

  static Builder newBuilder() {
    return new Builder();
  }

  static final class Builder {

    private String name = "Licensee Limited";
    private String registeredNumber = "00000001";
    private BigDecimal beneficialInterest;
    private LocalDate startDate;
    private LocalDate endDate;

    private Builder() {
    }

    Builder name(String name) {
      this.name = name;
      return this;
    }

    Builder registeredNumber(String registeredNumber) {
      this.registeredNumber = registeredNumber;
      return this;
    }

    Builder beneficialInterest(BigDecimal beneficialInterest) {
      this.beneficialInterest = beneficialInterest;
      return this;
    }

    Builder startDate(LocalDate startDate) {
      this.startDate = startDate;
      return this;
    }

    Builder endDate(LocalDate endDate) {
      this.endDate = endDate;
      return this;
    }

    CsParty build() {
      return new CsParty(name, registeredNumber, beneficialInterest, startDate, endDate);
    }
  }
}
