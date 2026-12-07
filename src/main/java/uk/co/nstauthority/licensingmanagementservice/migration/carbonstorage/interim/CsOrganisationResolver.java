package uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationUnitQueryService;

/**
 * Finds the Energy Portal organisation unit for each company the interim CS spreadsheet names. Companies are matched on
 * their Companies House number rather than their name, since the spreadsheet spells names inconsistently and keeps a
 * company's old name on older rows.
 */
@Service
class CsOrganisationResolver {

  private final OrganisationUnitQueryService organisationUnitQueryService;

  CsOrganisationResolver(OrganisationUnitQueryService organisationUnitQueryService) {
    this.organisationUnitQueryService = organisationUnitQueryService;
  }

  /**
   * The organisation unit id of each registered number.
   *
   * @param nameByRegisteredNumber the registered numbers to resolve, each with a name the spreadsheet gives the
   *                               company, which is only used to report the number when it cannot be resolved
   * @throws CsInterimImportException listing every number that matches no organisation unit, or more than one
   */
  Map<String, Integer> resolve(Map<String, String> nameByRegisteredNumber) {
    var organisationUnitIdByRegisteredNumber = new HashMap<String, Integer>();
    var errors = new ArrayList<String>();

    for (var entry : nameByRegisteredNumber.entrySet()) {
      var registeredNumber = entry.getKey();
      var name = entry.getValue();

      var organisationUnits = organisationUnitQueryService.searchOrganisationUnitsWithRegisteredNumber(registeredNumber);

      switch (organisationUnits.size()) {
        case 0 -> errors.add("No Energy Portal organisation has the registered number %s (%s)".formatted(
            registeredNumber,
            name
        ));
        case 1 -> organisationUnitIdByRegisteredNumber.put(
            registeredNumber,
            organisationUnits.getFirst().organisationUnitId()
        );
        default -> errors.add("%d Energy Portal organisations have the registered number %s (%s): %s".formatted(
            organisationUnits.size(),
            registeredNumber,
            name,
            organisationUnits.stream()
                .map(unit -> "%s (%d)".formatted(unit.name(), unit.organisationUnitId()))
                .collect(Collectors.joining(", "))
        ));
      }
    }

    if (!errors.isEmpty()) {
      throw new CsInterimImportException(errors);
    }

    return organisationUnitIdByRegisteredNumber;
  }
}
