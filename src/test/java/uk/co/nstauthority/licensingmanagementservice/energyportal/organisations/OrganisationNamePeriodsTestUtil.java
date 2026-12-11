package uk.co.nstauthority.licensingmanagementservice.energyportal.organisations;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class OrganisationNamePeriodsTestUtil {

  public static Builder newBuilder() {
    return new Builder();
  }

  public static class Builder {

    private String currentName = "Organisation";
    private String registeredNumber = "ORG123";
    private final List<OrganisationNamePeriods.OrganisationNamePeriod> namePeriods = new ArrayList<>();

    private Builder() {

    }

    public Builder withCurrentName(String currentName) {
      this.currentName = currentName;
      return this;
    }

    public Builder withRegisteredNumber(String registeredNumber) {
      this.registeredNumber = registeredNumber;
      return this;
    }

    public Builder withNamePeriod(String name, LocalDate startDate) {
      return withNamePeriod(name, startDate, null);
    }

    public Builder withNamePeriod(String name, LocalDate startDate, LocalDate endDate) {
      this.namePeriods.add(new OrganisationNamePeriods.OrganisationNamePeriod(name, startDate, endDate));
      return this;
    }

    public Builder withNamePeriods(OrganisationNamePeriods.OrganisationNamePeriod... namePeriods) {
      this.namePeriods.addAll(List.of(namePeriods));
      return this;
    }

    public OrganisationNamePeriods build() {
      return new OrganisationNamePeriods(currentName, registeredNumber, namePeriods);
    }

  }

}