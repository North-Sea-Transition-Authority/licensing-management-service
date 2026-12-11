package uk.co.nstauthority.licensingmanagementservice.licence.position.change.util;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.Month;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationNamePeriods;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationNamePeriods.OrganisationNamePeriod;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationNamePeriodsTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.state.NameHistoryEntryView;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.state.OrganisationNameHistoryView;

class OrganisationNameContextTest {

  private static final LocalDate POSITION_DATE = LocalDate.of(2010, Month.JUNE, 1);
  private static final String UNKNOWN_NAME = "Unknown";

  private static final OrganisationNameContext NAME_CONTEXT = OrganisationNameContext.from(Map.of(
      1, new OrganisationNamePeriods("Shell plc", "SC204871", List.of(
          namePeriod("Shell UK Exploration", LocalDate.of(1987, Month.JANUARY, 12), LocalDate.of(1999, Month.MARCH, 3)),
          namePeriod("Shell Expro", LocalDate.of(1999, Month.MARCH, 3), LocalDate.of(2022, Month.JANUARY, 22)),
          namePeriod("Shell plc", LocalDate.of(2022, Month.JANUARY, 22), null)
      )),
      2, namePeriods("Never Renamed Ltd", namePeriod("Never Renamed Ltd", LocalDate.of(1980, Month.JANUARY, 1), null))
  ));

  @Test
  void getNameForDate() {
    var result = NAME_CONTEXT.getNameForDate(1, POSITION_DATE, UNKNOWN_NAME);

    assertThat(result).isEqualTo("Shell Expro");
  }

  @Test
  void getNameForDate_whenNoPeriodCoversTheDate_usesTheCurrentName() {
    var result = NAME_CONTEXT.getNameForDate(1, LocalDate.of(1900, Month.JANUARY, 1), UNKNOWN_NAME);

    assertThat(result).isEqualTo("Shell plc");
  }

  @Test
  void getNameForDate_whenTheOrganisationIsUnknown_usesTheUnknownName() {
    var result = NAME_CONTEXT.getNameForDate(3, POSITION_DATE, UNKNOWN_NAME);

    assertThat(result).isEqualTo(UNKNOWN_NAME);
  }

  @Test
  void getNameForDate_whenThereIsNoOrganisation_usesTheUnknownName() {
    var result = NAME_CONTEXT.getNameForDate(null, POSITION_DATE, UNKNOWN_NAME);

    assertThat(result).isEqualTo(UNKNOWN_NAME);
  }

  @Test
  void getDisplayNameForDate_whenTheOrganisationHasARegisteredNumber_thenNamedWithItsRegisteredNumber() {
    var result = NAME_CONTEXT.getDisplayNameForDate(1, POSITION_DATE, UNKNOWN_NAME);

    assertThat(result).isEqualTo("Shell Expro (SC204871)");
  }

  @Test
  void getDisplayNameForDate_whenTheOrganisationHasNoRegisteredNumber_thenNamedWithoutOne() {
    var result = NAME_CONTEXT.getDisplayNameForDate(2, POSITION_DATE, UNKNOWN_NAME);

    assertThat(result).isEqualTo("Never Renamed Ltd");
  }

  @Test
  void getDisplayNameForDate_whenTheOrganisationHasNoUsableName_thenUsesTheUnknownNameWithoutARegisteredNumber() {
    var nameContext = OrganisationNameContext.from(Map.of(
        1, new OrganisationNamePeriods(null, "SC204871", List.of())
    ));

    var result = nameContext.getDisplayNameForDate(1, POSITION_DATE, UNKNOWN_NAME);

    assertThat(result).isEqualTo(UNKNOWN_NAME);
  }

  @Test
  void getDisplayNameForDate_whenTheOrganisationIsUnknown_thenUsesTheUnknownName() {
    var result = NAME_CONTEXT.getDisplayNameForDate(3, POSITION_DATE, UNKNOWN_NAME);

    assertThat(result).isEqualTo(UNKNOWN_NAME);
  }

  @Test
  void getRegisteredNumber() {
    var result = NAME_CONTEXT.getRegisteredNumber(1);

    assertThat(result).isEqualTo("SC204871");
  }

  @ParameterizedTest
  @NullSource
  @ValueSource(ints = {2, 3})
  void getRegisteredNumber_whenTheOrganisationHasNoneOrIsUnknown_thenNull(Integer organisationUnitId) {
    var result = NAME_CONTEXT.getRegisteredNumber(organisationUnitId);

    assertThat(result).isNull();
  }

  @Test
  void getNamesForDate() {
    var result = NAME_CONTEXT.getNamesForDate(POSITION_DATE);

    assertThat(result).isEqualTo(Map.of(1, "Shell Expro", 2, "Never Renamed Ltd"));
  }

  @Test
  void getNamesForDate_whenThereIsNoDate_returnsTheCurrentNames() {
    var result = NAME_CONTEXT.getNamesForDate(null);

    assertThat(result).isEqualTo(Map.of(1, "Shell plc", 2, "Never Renamed Ltd"));
  }

  @Test
  void getNamesForDate_whenAnOrganisationHasNoUsableName_captionsItAsNotAvailable() {
    var nameContext = OrganisationNameContext.from(Map.of(
        1, namePeriods("  ", namePeriod("  ", LocalDate.of(1980, Month.JANUARY, 1), null))
    ));

    var result = nameContext.getNamesForDate(POSITION_DATE);

    assertThat(result).isEqualTo(Map.of(1, "Not available"));
  }

  @Test
  void getNameHistoryForDate() {
    var result = NAME_CONTEXT.getNameHistoryForDate(1, POSITION_DATE);

    assertThat(result).isEqualTo(new OrganisationNameHistoryView(
        "Shell Expro",
        "SC204871",
        List.of(new NameHistoryEntryView("Shell UK Exploration", "to 3 March 1999")),
        List.of(new NameHistoryEntryView("Shell plc", "from 22 January 2022"))
    ));
  }

  @Test
  void getNameHistoryForDate_whenThereIsNoDate_returnsNoNamesEitherSide() {
    var result = NAME_CONTEXT.getNameHistoryForDate(1, null);

    assertThat(result).isEqualTo(new OrganisationNameHistoryView("Shell plc", "SC204871", List.of(), List.of()));
  }

  @Test
  void getNameHistoryForDate_whenTheOrganisationIsUnknown_isHeadedByNotAvailable() {
    var result = NAME_CONTEXT.getNameHistoryForDate(3, POSITION_DATE);

    assertThat(result).isEqualTo(new OrganisationNameHistoryView("Not available", null, List.of(), List.of()));
  }

  private static OrganisationNamePeriods namePeriods(String currentName, OrganisationNamePeriod... namePeriods) {
    return OrganisationNamePeriodsTestUtil.newBuilder()
        .withCurrentName(currentName)
        .withRegisteredNumber(null)
        .withNamePeriods(namePeriods)
        .build();
  }

  private static OrganisationNamePeriod namePeriod(String name, LocalDate startDate, LocalDate endDate) {
    return new OrganisationNamePeriod(name, startDate, endDate);
  }
}
