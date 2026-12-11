package uk.co.nstauthority.licensingmanagementservice.energyportal.organisations;

import jakarta.annotation.Nullable;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import uk.co.fivium.energyportalapi.client.RequestPurpose;
import uk.co.fivium.energyportalapi.client.organisation.OrganisationApi;
import uk.co.fivium.energyportalapi.generated.client.OrganisationUnitProjectionRoot;
import uk.co.fivium.energyportalapi.generated.client.OrganisationUnitsProjectionRoot;
import uk.co.fivium.energyportalapi.generated.types.Address;
import uk.co.fivium.energyportalapi.generated.types.OrganisationGroup;
import uk.co.fivium.energyportalapi.generated.types.OrganisationUnit;
import uk.co.nstauthority.licensingmanagementservice.correlationid.CorrelationIdUtil;

@Service
public class OrganisationUnitQueryService {

  public static final OrganisationUnitsProjectionRoot ORGANISATION_UNITS_PROJECTION_ROOT
      = new OrganisationUnitsProjectionRoot().organisationUnitId().name().registeredNumber().foreignRegisteredNumber()
          .isDuplicate();

  public static final OrganisationUnitProjectionRoot ORGANISATION_UNIT_GROUPS_PROJECTION_ROOT
      = new OrganisationUnitProjectionRoot().isDuplicate().organisationUnitId().organisationGroups().organisationGroupId().root();

  public static final OrganisationUnitsProjectionRoot ORGANISATION_UNITS_GROUPS_PROJECTION_ROOT
      = new OrganisationUnitsProjectionRoot().organisationUnitId().name()
          .organisationGroups().organisationGroupId().name().root();

  public static final OrganisationUnitsProjectionRoot ORGANISATION_UNITS_NAME_HISTORY_PROJECTION_ROOT
      = new OrganisationUnitsProjectionRoot().organisationUnitId().name().registeredNumber().foreignRegisteredNumber()
          .organisationNameHistory().name().startDate().endDate().root();

  private final OrganisationApi organisationApi;
  private final OrganisationUnitRequestCache organisationUnitRequestCache;
  private final OrganisationUnitNameHistoryRequestCache organisationUnitNameHistoryRequestCache;

  public OrganisationUnitQueryService(
      OrganisationApi organisationApi,
      OrganisationUnitRequestCache organisationUnitRequestCache,
      OrganisationUnitNameHistoryRequestCache organisationUnitNameHistoryRequestCache
  ) {
    this.organisationApi = organisationApi;
    this.organisationUnitRequestCache = organisationUnitRequestCache;
    this.organisationUnitNameHistoryRequestCache = organisationUnitNameHistoryRequestCache;
  }

  public List<OrganisationUnitJson> getOrganisationUnitsByIds(List<Integer> organisationUnitIds) {
    return getOrganisationUnitsByIdsFromEpa(organisationUnitIds)
        .stream()
        .map(OrganisationUnitJson::from)
        .toList();
  }

  public Map<Integer, String> getOrganisationUnitNamesByIds(Collection<Integer> organisationUnitIds) {
    return getOrganisationUnitsByIdsFromEpa(organisationUnitIds).stream()
        .collect(Collectors.toMap(OrganisationUnit::getOrganisationUnitId, OrganisationUnit::getName));
  }

  /**
   * Returns the name each of the given organisation units currently goes by along with every name it has been known
   * by, keyed by organisation unit id. Within a web request each organisation unit is fetched from the Energy Portal
   * once, however many times its names are asked for.
   */
  public Map<Integer, OrganisationNamePeriods> getOrganisationNameHistoriesByIds(Collection<Integer> organisationUnitIds) {
    return organisationUnitNameHistoryRequestCache.getOrganisationUnitsByIds(organisationUnitIds).stream()
        .collect(Collectors.toMap(
            OrganisationUnit::getOrganisationUnitId,
            organisationUnit -> OrganisationNamePeriods.from(
                organisationUnit.getName(),
                getRegisteredNumber(organisationUnit),
                organisationUnit.getOrganisationNameHistory()
            )
        ));
  }

  /** The UK registered number, or the foreign registered number for an organisation that has no UK one. */
  @Nullable
  private static String getRegisteredNumber(OrganisationUnit organisationUnit) {
    return Optional.ofNullable(StringUtils.trimToNull(organisationUnit.getRegisteredNumber()))
        .or(() -> Optional.ofNullable(StringUtils.trimToNull(organisationUnit.getForeignRegisteredNumber())))
        .orElse(null);
  }

  public Optional<String> getOrganisationUnitNameById(Integer responsibleOrganisationUnitId) {
    return getOrganisationUnit(responsibleOrganisationUnitId)
        .map(OrganisationUnit::getName);
  }

  public Map<String, String> getOrganisationUnitSelectOption(String organisationUnitId) {
    if (StringUtils.isBlank(organisationUnitId)) {
      return Map.of();
    }
    try {
      var organisationId = Integer.parseInt(organisationUnitId);
      return getOrganisationUnitNameById(organisationId)
          .map(name -> Map.of(organisationUnitId, name))
          .orElseGet(Map::of);
    } catch (NumberFormatException ex) {
      return Map.of();
    }
  }

  public Optional<Address> getOrganisationUnitAddressById(Integer responsibleOrganisationUnitId) {
    return getOrganisationUnit(responsibleOrganisationUnitId)
        .map(OrganisationUnit::getRegisteredAddress);
  }

  public Optional<OrganisationUnit> getOrganisationUnit(Integer responsibleOrganisationUnitId) {
    return getOrganisationUnitsByIdsFromEpa(List.of(responsibleOrganisationUnitId))
        .stream()
        .findFirst();
  }

  // The access rules, services and page often ask for the same organisation units within a request, so within a web
  // request each is fetched from the Energy Portal once and shared
  private List<OrganisationUnit> getOrganisationUnitsByIdsFromEpa(Collection<Integer> organisationUnitIds) {
    return organisationUnitRequestCache.getOrganisationUnitsByIds(organisationUnitIds);
  }

  public Optional<Integer> findOrganisationGroupIdByUnitId(Integer organisationUnitId) {
    return organisationApi.findOrganisationUnit(
                              organisationUnitId,
                              ORGANISATION_UNIT_GROUPS_PROJECTION_ROOT,
                              new RequestPurpose("Find organisation unit by ID"),
                              CorrelationIdUtil.getLogCorrelationId())
                          .flatMap(this::organisationGroupIdFromOrganisationUnit);
  }

  public List<Integer> findOrganisationGroupIdsByUnitIds(List<Integer> organisationUnitIds) {
    return organisationApi.getOrganisationUnitsByIds(
            organisationUnitIds,
            ORGANISATION_UNITS_GROUPS_PROJECTION_ROOT,
            new RequestPurpose("Get organisation units and org groups by org unit ids"),
            CorrelationIdUtil.getLogCorrelationId()
        ).stream()
        .map(this::organisationGroupIdFromOrganisationUnit)
        .flatMap(Optional::stream)
        .toList();
  }

  public Map<Integer, Integer> findOrganisationGroupIdMapByUnitIds(List<Integer> organisationUnitIds) {
    return organisationApi.getOrganisationUnitsByIds(
            organisationUnitIds,
            ORGANISATION_UNITS_GROUPS_PROJECTION_ROOT,
            new RequestPurpose("Get organisation units and org groups by org unit ids"),
            CorrelationIdUtil.getLogCorrelationId()
        ).stream()
        .filter(unit -> organisationGroupIdFromOrganisationUnit(unit).isPresent())
        .collect(Collectors.toMap(
            OrganisationUnit::getOrganisationUnitId,
            unit -> organisationGroupIdFromOrganisationUnit(unit).get()
        ));
  }

  public Map<Integer, String> getOrganisationGroupNamesByUnitIds(Collection<Integer> organisationUnitIds) {
    if (organisationUnitIds.isEmpty()) {
      return Map.of();
    }

    return organisationApi.getOrganisationUnitsByIds(
            organisationUnitIds.stream().distinct().toList(),
            ORGANISATION_UNITS_GROUPS_PROJECTION_ROOT,
            new RequestPurpose("Get organisation group names by org unit ids"),
            CorrelationIdUtil.getLogCorrelationId()
        )
        .stream()
        .flatMap(unit -> organisationGroupNameFromOrganisationUnit(unit)
            .map(groupName -> Map.entry(unit.getOrganisationUnitId(), groupName))
            .stream())
        .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (first, duplicate) -> first));
  }

  private Optional<String> organisationGroupNameFromOrganisationUnit(OrganisationUnit organisationUnit) {
    if (organisationUnit.getOrganisationGroups() == null) {
      return Optional.empty();
    }

    return organisationUnit.getOrganisationGroups()
        .stream()
        .map(OrganisationGroup::getName)
        .filter(Objects::nonNull)
        .findFirst();
  }

  private Optional<Integer> organisationGroupIdFromOrganisationUnit(OrganisationUnit organisationUnit) {
    if (organisationUnit.getOrganisationGroups() == null) {
      return Optional.empty();
    }

    return organisationUnit.getOrganisationGroups()
                           // EPA returns a list, but there should only be a maximum of one organisation group per unit
                           .stream()
                           .map(OrganisationGroup::getOrganisationGroupId)
                           .filter(Objects::nonNull)
                           .findFirst();
  }

  public List<OrganisationUnitJson> searchOrganisationUnitsWithName(String organisationName) {
    return organisationApi.searchOrganisationUnits(
        organisationName,
        ORGANISATION_UNITS_PROJECTION_ROOT,
        new RequestPurpose("Search organisation units by name"),
        CorrelationIdUtil.getLogCorrelationId()
    )
        .stream()
        .filter(unit -> !BooleanUtils.isTrue(unit.getIsDuplicate()))
        .map(OrganisationUnitJson::from)
        .sorted(Comparator.comparing(OrganisationUnitJson::name))
        .toList();
  }

  /**
   * The organisation units registered under a Companies House number, leaving out any the Energy Portal has marked as
   * a duplicate of another.
   */
  public List<OrganisationUnitJson> searchOrganisationUnitsWithRegisteredNumber(String registeredNumber) {
    return organisationApi.searchOrganisationUnits(
        null,
        registeredNumber,
        ORGANISATION_UNITS_PROJECTION_ROOT,
        new RequestPurpose("Search organisation units by registered number")
    )
        .stream()
        .filter(unit -> !BooleanUtils.isTrue(unit.getIsDuplicate()))
        .map(OrganisationUnitJson::from)
        .toList();
  }

  public List<OrganisationUnitJson> searchOrganisationUnitsWithNameCompareToList(
      String organisationName,
      Set<String> includeNames,
      Set<String> excludeNames
  ) {
    return organisationApi.searchOrganisationUnits(
          organisationName,
          ORGANISATION_UNITS_PROJECTION_ROOT,
          new RequestPurpose("Search organisation units by name"),
          CorrelationIdUtil.getLogCorrelationId()
      )
      .stream()
      .filter(unit -> !BooleanUtils.isTrue(unit.getIsDuplicate()))
      .filter(organisationUnit -> filterByList(organisationUnit, includeNames, excludeNames))
      .map(OrganisationUnitJson::from)
      .sorted(Comparator.comparing(OrganisationUnitJson::name))
      .toList();
  }

  private boolean filterByList(OrganisationUnit unit, Set<String> includeNames, Set<String> excludeNames) {
    if (!includeNames.isEmpty()) {
      return includeNames.contains(unit.getName());
    } else if (!excludeNames.isEmpty()) {
      return !excludeNames.contains(unit.getName());
    }
    return true;
  }
}