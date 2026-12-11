package uk.co.nstauthority.licensingmanagementservice.licence.overview;

import java.util.List;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationNameView;

public record LicenceSummaryCardView(
    String status,
    List<OrganisationNameView> licensees,
    boolean showRoundIssuedOn,
    String roundIssuedOn
) {
}
