package uk.co.nstauthority.licensingmanagementservice.licence.schedule.timeline;

import java.util.List;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationNameView;

public record TimelineSummaryCardView(
    String licenceStartDate,
    String licenceExpiryDate,
    boolean showRoundIssuedOn,
    String roundIssuedOn,
    String status,
    String licenceEndedDate,
    String finalTermEndDate,
    List<OrganisationNameView> licensees
) {
}
