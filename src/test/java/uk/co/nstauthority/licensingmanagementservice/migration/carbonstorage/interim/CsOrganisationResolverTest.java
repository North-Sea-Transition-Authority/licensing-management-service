package uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationUnitJson;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationUnitQueryService;

@ExtendWith(MockitoExtension.class)
class CsOrganisationResolverTest {

  @Mock
  private OrganisationUnitQueryService organisationUnitQueryService;

  @InjectMocks
  private CsOrganisationResolver csOrganisationResolver;

  @Test
  void resolve_whenEveryNumberMatchesOneOrganisation_thenReturnsTheirIds() {
    when(organisationUnitQueryService.searchOrganisationUnitsWithRegisteredNumber("00305943"))
        .thenReturn(List.of(new OrganisationUnitJson(101, "BP Exploration Operating Company Limited")));
    when(organisationUnitQueryService.searchOrganisationUnitsWithRegisteredNumber("SC612627"))
        .thenReturn(List.of(new OrganisationUnitJson(102, "Pale Blue Dot Energy (Acorn) Limited")));

    var result = csOrganisationResolver.resolve(Map.of(
        "00305943", "bp Exploration Operating Company Limited",
        "SC612627", "Pale Blue Dot Energy (Acorn) Limited"
    ));

    assertThat(result).isEqualTo(Map.of("00305943", 101, "SC612627", 102));
  }

  @Test
  void resolve_whenNumbersMatchNoOrganisationOrSeveral_thenReportsEach() {
    when(organisationUnitQueryService.searchOrganisationUnitsWithRegisteredNumber("00305943"))
        .thenReturn(List.of(new OrganisationUnitJson(101, "BP Exploration Operating Company Limited")));
    when(organisationUnitQueryService.searchOrganisationUnitsWithRegisteredNumber("BR024852"))
        .thenReturn(List.of());
    when(organisationUnitQueryService.searchOrganisationUnitsWithRegisteredNumber("SC612627"))
        .thenReturn(List.of(
            new OrganisationUnitJson(102, "Pale Blue Dot Energy (Acorn) Limited"),
            new OrganisationUnitJson(103, "Acorn Storage Limited")
        ));
    var nameByRegisteredNumber = new TreeMap<>(Map.of(
        "00305943", "bp Exploration Operating Company Limited",
        "BR024852", "Wintershall DEA Carbon Management Solutions B.V.",
        "SC612627", "Pale Blue Dot Energy (Acorn) Limited"
    ));

    var exception = catchThrowableOfType(
        CsInterimImportException.class,
        () -> csOrganisationResolver.resolve(nameByRegisteredNumber)
    );

    assertThat(exception.getErrors()).containsExactly(
        "No Energy Portal organisation has the registered number BR024852 "
            + "(Wintershall DEA Carbon Management Solutions B.V.)",
        "2 Energy Portal organisations have the registered number SC612627 (Pale Blue Dot Energy (Acorn) Limited): "
            + "Pale Blue Dot Energy (Acorn) Limited (102), Acorn Storage Limited (103)"
    );
  }
}
