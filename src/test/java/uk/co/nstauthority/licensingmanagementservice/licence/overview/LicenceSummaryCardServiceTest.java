package uk.co.nstauthority.licensingmanagementservice.licence.overview;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationNameView;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceStatusType;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.licenceresponsibleorganisation.LicenceResponsibleOrganisationService;
import uk.co.nstauthority.licensingmanagementservice.licence.rules.LicenceTypeRulesResolver;
import uk.co.nstauthority.licensingmanagementservice.licence.status.LicenceStatusService;

@ExtendWith(MockitoExtension.class)
class LicenceSummaryCardServiceTest {

  @Mock
  private LicenceStatusService licenceStatusService;

  @Mock
  private LicenceResponsibleOrganisationService licenceResponsibleOrganisationService;

  @Mock
  private LicenceTypeRulesResolver licenceTypeRulesResolver;

  @InjectMocks
  private LicenceSummaryCardService licenceSummaryCardService;

  @Test
  void getLicenceSummaryCardView_assertFullView() {
    var licence = LicenceTestUtil.builder()
        .withLicenceType(LicenceType.CARBON_STORAGE)
        .withRoundIssuedOn("Round 1")
        .build();

    when(licenceStatusService.getCurrentStatus(licence)).thenReturn(LicenceStatusType.EXTANT);
    when(licenceResponsibleOrganisationService.getLicenseeNameViews(licence))
        .thenReturn(List.of(
            new OrganisationNameView("BP EXPLORATION (ALPHA) LIMITED", "00123456"),
            new OrganisationNameView("SHELL U.K. LIMITED", "00140141")
        ));
    when(licenceTypeRulesResolver.canShowLicenceRoundIssuedOn(LicenceType.CARBON_STORAGE)).thenReturn(true);

    var result = licenceSummaryCardService.getLicenceSummaryCardView(licence);

    assertThat(result).usingRecursiveComparison().isEqualTo(new LicenceSummaryCardView(
        LicenceStatusType.EXTANT.getDisplayName(),
        List.of(
            new OrganisationNameView("BP EXPLORATION (ALPHA) LIMITED", "00123456"),
            new OrganisationNameView("SHELL U.K. LIMITED", "00140141")
        ),
        true,
        "Round 1"
    ));
  }

  @Test
  void getLicenceSummaryCardView_whenNoStatusRecorded_assertNullStatus() {
    var licence = LicenceTestUtil.builder()
        .withLicenceType(LicenceType.GAS_STORAGE)
        .build();

    when(licenceStatusService.getCurrentStatus(licence)).thenReturn(null);
    when(licenceResponsibleOrganisationService.getLicenseeNameViews(licence))
        .thenReturn(List.of());
    when(licenceTypeRulesResolver.canShowLicenceRoundIssuedOn(LicenceType.GAS_STORAGE)).thenReturn(false);

    var result = licenceSummaryCardService.getLicenceSummaryCardView(licence);

    assertThat(result).usingRecursiveComparison().isEqualTo(new LicenceSummaryCardView(
        null,
        List.of(),
        false,
        null
    ));
  }
}
