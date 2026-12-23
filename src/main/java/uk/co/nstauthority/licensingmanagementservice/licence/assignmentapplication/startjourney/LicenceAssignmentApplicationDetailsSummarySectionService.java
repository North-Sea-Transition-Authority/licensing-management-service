package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationUnitQueryService;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCard;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryDataView;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryItem;
import uk.co.nstauthority.licensingmanagementservice.summary.SummarySection;
import uk.co.nstauthority.licensingmanagementservice.summary.SummarySectionDisplay;
import uk.co.nstauthority.licensingmanagementservice.summary.SummarySectionService;

@Service
class LicenceAssignmentApplicationDetailsSummarySectionService
    implements SummarySectionService<LicenceAssignmentApplicationDetail> {

  private final OrganisationUnitQueryService organisationUnitQueryService;

  LicenceAssignmentApplicationDetailsSummarySectionService(OrganisationUnitQueryService organisationUnitQueryService) {
    this.organisationUnitQueryService = organisationUnitQueryService;
  }

  @Override
  public Optional<SummarySection> getSummarySection(LicenceAssignmentApplicationDetail detail, ServiceUserDetail user) {
    var organisationName = organisationUnitQueryService
        .getOrganisationUnitNameById(detail.getResponsibleOrganisationUnitId())
        .orElse("NOT_AVAILABLE");
    var summaryData = SummaryDataView.newBuilder()
        .addStringValue("Organisation", organisationName)
        .addStringValue("Your reference", detail.getApplicantReference())
        .addStringValue("Regulator reference", "Not yet assigned")
        .addStringValue("Licence type", detail.getLicenceType())
        .addStringValue("Planned completion date", detail.getPlannedDate())
        .build();
    var item = SummaryItem.withCard("Application details", SummaryCard.simpleSummaryCard(summaryData));
    return Optional.of(new SummarySection(10, List.of(item), SummarySectionDisplay.INLINE));
  }
}
