package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.application.version.SummarySectionsProvider;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.summary.SummarySection;
import uk.co.nstauthority.licensingmanagementservice.summary.SummarySectionService;

@Service
class LicenceAssignmentApplicationSummarySectionService
    implements SummarySectionsProvider<LicenceAssignmentApplicationDetail> {

  private final List<SummarySectionService<LicenceAssignmentApplicationDetail>> summarySectionServices;

  LicenceAssignmentApplicationSummarySectionService(
      List<SummarySectionService<LicenceAssignmentApplicationDetail>> summarySectionServices
  ) {
    this.summarySectionServices = summarySectionServices;
  }

  @Override
  public List<SummarySection> getSummarySections(LicenceAssignmentApplicationDetail detail, ServiceUserDetail user) {
    return summarySectionServices.stream()
        .map(summarySectionService -> summarySectionService.getSummarySection(detail, user))
        .flatMap(Optional::stream)
        .sorted(Comparator.comparing(SummarySection::displayOrder))
        .toList();
  }
}
