package uk.co.nstauthority.licensingmanagementservice.energyportal.organisations;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationUnitQueryService.ORGANISATION_UNITS_PROJECTION_ROOT;

import java.time.LocalDate;
import java.time.Month;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.fivium.energyportalapi.client.RequestPurpose;
import uk.co.fivium.energyportalapi.client.organisation.OrganisationApi;
import uk.co.fivium.energyportalapi.generated.types.OrganisationGroup;
import uk.co.fivium.energyportalapi.generated.types.OrganisationNameHistory;
import uk.co.fivium.energyportalapi.generated.types.OrganisationUnit;
import uk.co.nstauthority.licensingmanagementservice.correlationid.CorrelationIdUtil;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationNamePeriods.OrganisationNamePeriod;

@ExtendWith(MockitoExtension.class)
class OrganisationUnitQueryServiceTest {

  @Mock
  private OrganisationApi organisationApi;

  @Mock
  private OrganisationUnitRequestCache organisationUnitRequestCache;

  @Mock
  private OrganisationUnitNameHistoryRequestCache organisationUnitNameHistoryRequestCache;

  @InjectMocks
  private OrganisationUnitQueryService organisationUnitQueryService;

  @Test
  void searchOrganisationUnitsByIds() {
    var organisationUnit = new OrganisationUnit();
    organisationUnit.setOrganisationUnitId(1);
    organisationUnit.setName("org name");

    var organisationUnit2 = new OrganisationUnit();
    organisationUnit2.setOrganisationUnitId(2);
    organisationUnit2.setName("org name2");

    var orgUnitJson = new OrganisationUnitJson(
        organisationUnit.getOrganisationUnitId(),
        organisationUnit.getName()
    );

    var orgUnitJson2 = new OrganisationUnitJson(
        organisationUnit2.getOrganisationUnitId(),
        organisationUnit2.getName()
    );

    when(organisationUnitRequestCache.getOrganisationUnitsByIds(List.of(1, 2)))
        .thenReturn(List.of(organisationUnit, organisationUnit2));

    assertThat(organisationUnitQueryService.getOrganisationUnitsByIds(List.of(1,2)))
        .usingRecursiveComparison()
        .isEqualTo(List.of(orgUnitJson, orgUnitJson2));
  }

  @Test
  void getOrganisationUnitNamesByIds() {
    var organisationUnit = new OrganisationUnit();
    organisationUnit.setOrganisationUnitId(1);
    organisationUnit.setName("org name");

    var organisationUnit2 = new OrganisationUnit();
    organisationUnit2.setOrganisationUnitId(2);
    organisationUnit2.setName("org name2");

    when(organisationUnitRequestCache.getOrganisationUnitsByIds(List.of(1, 2)))
        .thenReturn(List.of(organisationUnit, organisationUnit2));

    assertThat(organisationUnitQueryService.getOrganisationUnitNamesByIds(List.of(1, 2)))
        .usingRecursiveComparison()
        .isEqualTo(Map.of(
            organisationUnit.getOrganisationUnitId(), organisationUnit.getName(),
            organisationUnit2.getOrganisationUnitId(), organisationUnit2.getName()
        ));
  }

  @Test
  void searchOrganisationUnitsWithName() {
    var organisationUnit = new OrganisationUnit();
    organisationUnit.setOrganisationUnitId(1);
    organisationUnit.setName("org name");

    var organisationUnit2 = new OrganisationUnit();
    organisationUnit2.setOrganisationUnitId(2);
    organisationUnit2.setName("org name2");

    var orgUnitJson = new OrganisationUnitJson(
        organisationUnit.getOrganisationUnitId(),
        organisationUnit.getName()
    );

    var orgUnitJson2 = new OrganisationUnitJson(
        organisationUnit2.getOrganisationUnitId(),
        organisationUnit2.getName()
    );

    when(organisationApi.searchOrganisationUnits(
            eq("org name"),
            eq(ORGANISATION_UNITS_PROJECTION_ROOT),
            any(),
            any()
        )
    ).thenReturn(List.of(organisationUnit, organisationUnit2));

    assertThat(organisationUnitQueryService.searchOrganisationUnitsWithName("org name"))
        .usingRecursiveComparison()
        .isEqualTo(List.of(orgUnitJson, orgUnitJson2));
  }

  @Test
  void searchOrganisationUnitsWithRegisteredNumber() {
    var organisationUnit = new OrganisationUnit();
    organisationUnit.setOrganisationUnitId(1);
    organisationUnit.setName("org name");

    var duplicateOrganisationUnit = new OrganisationUnit();
    duplicateOrganisationUnit.setOrganisationUnitId(2);
    duplicateOrganisationUnit.setName("org name duplicate");
    duplicateOrganisationUnit.setIsDuplicate(true);

    when(organisationApi.searchOrganisationUnits(
        null,
        "00305943",
        ORGANISATION_UNITS_PROJECTION_ROOT,
        new RequestPurpose("Search organisation units by registered number")
    )).thenReturn(List.of(organisationUnit, duplicateOrganisationUnit));

    var result = organisationUnitQueryService.searchOrganisationUnitsWithRegisteredNumber("00305943");

    assertThat(result).containsExactly(new OrganisationUnitJson(1, "org name"));
  }

  @Test
  void searchOrganisationUnitsWithNameCompareToList_includeFromList() {
    var organisationUnit = new OrganisationUnit();
    organisationUnit.setOrganisationUnitId(1);
    organisationUnit.setName("org name1");

    var organisationUnit2 = new OrganisationUnit();
    organisationUnit2.setOrganisationUnitId(2);
    organisationUnit2.setName("org name2");

    var organisationUnit3 = new OrganisationUnit();
    organisationUnit3.setOrganisationUnitId(3);
    organisationUnit3.setName("org name3");

    var orgUnitJson = new OrganisationUnitJson(
        organisationUnit.getOrganisationUnitId(),
        organisationUnit.getName()
    );

    var orgUnitJson2 = new OrganisationUnitJson(
        organisationUnit2.getOrganisationUnitId(),
        organisationUnit2.getName()
    );

    var previousNames = Set.of("org name1", "org name2");

    when(organisationApi.searchOrganisationUnits(
        "org name",
        ORGANISATION_UNITS_PROJECTION_ROOT,
        new RequestPurpose("Search organisation units by name"),
        CorrelationIdUtil.getLogCorrelationId()
        )
    ).thenReturn(List.of(organisationUnit, organisationUnit2, organisationUnit3));

    assertThat(organisationUnitQueryService.searchOrganisationUnitsWithNameCompareToList(
        "org name",
        previousNames,
        Set.of()
    ))
        .usingRecursiveComparison()
        .isEqualTo(List.of(orgUnitJson, orgUnitJson2));
  }

  @Test
  void searchOrganisationUnitsWithNameCompareToList_excludeFromList() {
    var organisationUnit = new OrganisationUnit();
    organisationUnit.setOrganisationUnitId(1);
    organisationUnit.setName("org name1");

    var organisationUnit2 = new OrganisationUnit();
    organisationUnit2.setOrganisationUnitId(2);
    organisationUnit2.setName("org name2");

    var organisationUnit3 = new OrganisationUnit();
    organisationUnit3.setOrganisationUnitId(3);
    organisationUnit3.setName("org name3");

    var orgUnitJson3 = new OrganisationUnitJson(
        organisationUnit3.getOrganisationUnitId(),
        organisationUnit3.getName()
    );

    var previousNames = Set.of("org name1", "org name2");

    when(organisationApi.searchOrganisationUnits(
            "org name",
            ORGANISATION_UNITS_PROJECTION_ROOT,
            new RequestPurpose("Search organisation units by name"),
            CorrelationIdUtil.getLogCorrelationId()
        )
    ).thenReturn(List.of(organisationUnit, organisationUnit2, organisationUnit3));

    assertThat(organisationUnitQueryService.searchOrganisationUnitsWithNameCompareToList(
        "org name",
        Set.of(),
        previousNames
    ))
        .usingRecursiveComparison()
        .isEqualTo(List.of(orgUnitJson3));
  }

  @Test
  void searchOrganisationUnitsWithNameCompareToList_emptyLists() {
    var organisationUnit = new OrganisationUnit();
    organisationUnit.setOrganisationUnitId(1);
    organisationUnit.setName("org name1");

    var organisationUnit2 = new OrganisationUnit();
    organisationUnit2.setOrganisationUnitId(2);
    organisationUnit2.setName("org name2");

    var organisationUnit3 = new OrganisationUnit();
    organisationUnit3.setOrganisationUnitId(3);
    organisationUnit3.setName("org name3");

    var orgUnitJson = new OrganisationUnitJson(
        organisationUnit.getOrganisationUnitId(),
        organisationUnit.getName()
    );

    var orgUnitJson2 = new OrganisationUnitJson(
        organisationUnit2.getOrganisationUnitId(),
        organisationUnit2.getName()
    );

    var orgUnitJson3 = new OrganisationUnitJson(
        organisationUnit3.getOrganisationUnitId(),
        organisationUnit3.getName()
    );

    when(organisationApi.searchOrganisationUnits(
            "org name",
            ORGANISATION_UNITS_PROJECTION_ROOT,
            new RequestPurpose("Search organisation units by name"),
            CorrelationIdUtil.getLogCorrelationId()
        )
    ).thenReturn(List.of(organisationUnit, organisationUnit2, organisationUnit3));

    assertThat(organisationUnitQueryService.searchOrganisationUnitsWithNameCompareToList(
        "org name",
        Set.of(),
        Set.of()
    ))
        .usingRecursiveComparison()
        .isEqualTo(List.of(orgUnitJson, orgUnitJson2, orgUnitJson3));
  }

  @Test
  void findOrganisationGroupIdByUnitId() {
    var group = new OrganisationGroup();
    group.setOrganisationGroupId(101);

    var organisationUnit = new OrganisationUnit();
    organisationUnit.setOrganisationGroups(List.of(group));

    when(organisationApi.findOrganisationUnit(
        eq(1),
        eq(OrganisationUnitQueryService.ORGANISATION_UNIT_GROUPS_PROJECTION_ROOT),
        any(),
        any()
    )).thenReturn(Optional.of(organisationUnit));

    assertThat(organisationUnitQueryService.findOrganisationGroupIdByUnitId(1))
        .contains(101);
  }

  @Test
  void findOrganisationGroupIdByUnitId_returnsEmptyWhenNotFound() {
    when(organisationApi.findOrganisationUnit(
        eq(99),
        any(),
        any(),
        any()
    )).thenReturn(Optional.empty());

    assertThat(organisationUnitQueryService.findOrganisationGroupIdByUnitId(99))
        .isEmpty();
  }

  @Test
  void findOrganisationGroupIdsByUnitIds_returnsGroupIdsForAllUnits() {
    var group1 = new OrganisationGroup();
    group1.setOrganisationGroupId(101);
    var group2 = new OrganisationGroup();
    group2.setOrganisationGroupId(202);

    var unit1 = new OrganisationUnit();
    unit1.setOrganisationGroups(List.of(group1));
    var unit2 = new OrganisationUnit();
    unit2.setOrganisationGroups(List.of(group2));

    when(organisationApi.getOrganisationUnitsByIds(eq(List.of(1, 2)), eq(OrganisationUnitQueryService.ORGANISATION_UNITS_GROUPS_PROJECTION_ROOT), any(), any()))
        .thenReturn(List.of(unit1, unit2));

    assertThat(organisationUnitQueryService.findOrganisationGroupIdsByUnitIds(List.of(1, 2)))
        .containsExactlyInAnyOrder(101, 202);
  }

  @Test
  void findOrganisationGroupIdsByUnitIds_skipsUnitsWithNullOrganisationGroups() {
    var unitNoGroup = new OrganisationUnit();

    when(organisationApi.getOrganisationUnitsByIds(eq(List.of(1)), eq(OrganisationUnitQueryService.ORGANISATION_UNITS_GROUPS_PROJECTION_ROOT), any(), any()))
        .thenReturn(List.of(unitNoGroup));

    assertThat(organisationUnitQueryService.findOrganisationGroupIdsByUnitIds(List.of(1))).isEmpty();
  }

  @Test
  void getOrganisationGroupNamesByUnitIds_whenUnitsGiven_returnsGroupNameOfEachGroupedUnit() {
    var group = new OrganisationGroup();
    group.setOrganisationGroupId(101);
    group.setName("Shell Group");

    var groupedUnit = new OrganisationUnit();
    groupedUnit.setOrganisationUnitId(1);
    groupedUnit.setOrganisationGroups(List.of(group));

    var ungroupedUnit = new OrganisationUnit();
    ungroupedUnit.setOrganisationUnitId(2);

    var emptyGroupsUnit = new OrganisationUnit();
    emptyGroupsUnit.setOrganisationUnitId(3);
    emptyGroupsUnit.setOrganisationGroups(List.of());

    when(organisationApi.getOrganisationUnitsByIds(
        eq(List.of(1, 2, 3)),
        eq(OrganisationUnitQueryService.ORGANISATION_UNITS_GROUPS_PROJECTION_ROOT),
        any(),
        any()
    )).thenReturn(List.of(groupedUnit, ungroupedUnit, emptyGroupsUnit));

    var result = organisationUnitQueryService.getOrganisationGroupNamesByUnitIds(List.of(1, 2, 3, 1));

    assertThat(result).isEqualTo(Map.of(1, "Shell Group"));
  }

  @Test
  void getOrganisationGroupNamesByUnitIds_whenNoOrganisationUnitIds_doesNotCallTheEnergyPortal() {
    var result = organisationUnitQueryService.getOrganisationGroupNamesByUnitIds(List.of());

    assertThat(result).isEmpty();
    verifyNoInteractions(organisationApi);
  }

  @Test
  void getOrganisationNameHistoriesByIds_returnsTheCurrentNameAndNameHistoryOfEveryUnit() {
    var renamedUnit = new OrganisationUnit();
    renamedUnit.setOrganisationUnitId(1);
    renamedUnit.setName("Current Name Ltd");
    renamedUnit.setRegisteredNumber("SC204871");
    renamedUnit.setOrganisationNameHistory(List.of(
        organisationNameHistory("Old Name Ltd", LocalDate.of(1990, Month.JANUARY, 1), LocalDate.of(2000, Month.MARCH, 3))
    ));

    var neverRenamedUnit = new OrganisationUnit();
    neverRenamedUnit.setOrganisationUnitId(2);
    neverRenamedUnit.setName("Never Renamed Ltd");
    neverRenamedUnit.setForeignRegisteredNumber("FR123");
    neverRenamedUnit.setOrganisationNameHistory(List.of());

    when(organisationUnitNameHistoryRequestCache.getOrganisationUnitsByIds(List.of(1, 2)))
        .thenReturn(List.of(renamedUnit, neverRenamedUnit));

    assertThat(organisationUnitQueryService.getOrganisationNameHistoriesByIds(List.of(1, 2)))
        .isEqualTo(Map.of(
            1, new OrganisationNamePeriods("Current Name Ltd", "SC204871", List.of(new OrganisationNamePeriod(
                "Old Name Ltd", LocalDate.of(1990, Month.JANUARY, 1), LocalDate.of(2000, Month.MARCH, 3)
            ))),
            2, new OrganisationNamePeriods("Never Renamed Ltd", "FR123", List.of())
        ));
  }

  @Test
  void getOrganisationNameHistoriesByIds_whenUkRegisteredNumberHeld_thenUkRegisteredNumberUsed() {
    var organisationUnit = organisationUnitWithRegisteredNumbers(" SC204871 ", "FR123");

    when(organisationUnitNameHistoryRequestCache.getOrganisationUnitsByIds(List.of(1)))
        .thenReturn(List.of(organisationUnit));

    var result = organisationUnitQueryService.getOrganisationNameHistoriesByIds(List.of(1));

    assertThat(result).isEqualTo(Map.of(1, new OrganisationNamePeriods("Calder Offshore Limited", "SC204871", List.of())));
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = "  ")
  void getOrganisationNameHistoriesByIds_whenNoUkRegisteredNumber_thenForeignRegisteredNumberUsed(
      String registeredNumber
  ) {
    var organisationUnit = organisationUnitWithRegisteredNumbers(registeredNumber, " FR123 ");

    when(organisationUnitNameHistoryRequestCache.getOrganisationUnitsByIds(List.of(1)))
        .thenReturn(List.of(organisationUnit));

    var result = organisationUnitQueryService.getOrganisationNameHistoriesByIds(List.of(1));

    assertThat(result).isEqualTo(Map.of(1, new OrganisationNamePeriods("Calder Offshore Limited", "FR123", List.of())));
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = "  ")
  void getOrganisationNameHistoriesByIds_whenNeitherRegisteredNumberHeld_thenNoRegisteredNumber(
      String registeredNumber
  ) {
    var organisationUnit = organisationUnitWithRegisteredNumbers(registeredNumber, registeredNumber);

    when(organisationUnitNameHistoryRequestCache.getOrganisationUnitsByIds(List.of(1)))
        .thenReturn(List.of(organisationUnit));

    var result = organisationUnitQueryService.getOrganisationNameHistoriesByIds(List.of(1));

    assertThat(result).isEqualTo(Map.of(1, new OrganisationNamePeriods("Calder Offshore Limited", null, List.of())));
  }

  @Test
  void getOrganisationUnitSelectOption_isBlank_returnsEmptyMap() {
    assertThat(organisationUnitQueryService.getOrganisationUnitSelectOption("")).isEqualTo(Map.of());
  }

  @Test
  void getOrganisationUnitSelectOption_invalidInteger_returnsEmptyMap() {
    assertThat(organisationUnitQueryService.getOrganisationUnitSelectOption("21@1")).isEqualTo(Map.of());
  }

  @Test
  void getOrganisationUnitSelectOption_noOrganisationName_returnsEmptyMap() {
    when(organisationUnitRequestCache.getOrganisationUnitsByIds(List.of(1))).thenReturn(List.of());
    assertThat(organisationUnitQueryService.getOrganisationUnitSelectOption("1")).isEqualTo(Map.of());
  }

  @Test
  void getOrganisationUnitSelectOption_returnsMap() {
    when(organisationUnitRequestCache.getOrganisationUnitsByIds(List.of(1))).thenReturn(List.of(OrganisationUnitTestUtil.ORG_UNIT_1));
    assertThat(organisationUnitQueryService.getOrganisationUnitSelectOption("1"))
        .isEqualTo(Map.of("1", OrganisationUnitTestUtil.ORG_UNIT_1.getName()));
  }

  private static OrganisationNameHistory organisationNameHistory(String name, LocalDate startDate, LocalDate endDate) {
    var organisationNameHistory = new OrganisationNameHistory();
    organisationNameHistory.setName(name);
    organisationNameHistory.setStartDate(startDate);
    organisationNameHistory.setEndDate(endDate);
    return organisationNameHistory;
  }

  private static OrganisationUnit organisationUnitWithRegisteredNumbers(
      String registeredNumber,
      String foreignRegisteredNumber
  ) {
    return OrganisationUnit.newBuilder()
        .organisationUnitId(1)
        .name("Calder Offshore Limited")
        .registeredNumber(registeredNumber)
        .foreignRegisteredNumber(foreignRegisteredNumber)
        .build();
  }
}
