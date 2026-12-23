package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryItem;
import uk.co.nstauthority.licensingmanagementservice.summary.SummarySection;
import uk.co.nstauthority.licensingmanagementservice.summary.SummarySectionService;

@ExtendWith(MockitoExtension.class)
class LicenceAssignmentApplicationSummarySectionServiceTest {

  private final LicenceAssignmentApplicationDetail detail = new LicenceAssignmentApplicationDetail(UUID.randomUUID());

  private final ServiceUserDetail user = ServiceUserDetailTestUtil.newBuilder().build();

  @Mock
  private SummarySectionService<LicenceAssignmentApplicationDetail> firstSummarySectionService;

  @Mock
  private SummarySectionService<LicenceAssignmentApplicationDetail> secondSummarySectionService;

  @Mock
  private SummarySectionService<LicenceAssignmentApplicationDetail> emptySummarySectionService;

  @Test
  void getSummarySections() {
    var laterSection = new SummarySection(20, List.of(SummaryItem.withCards("Later", Collections.emptyList())));
    var earlierSection = new SummarySection(10, List.of(SummaryItem.withCards("Earlier", Collections.emptyList())));
    when(firstSummarySectionService.getSummarySection(detail, user)).thenReturn(Optional.of(laterSection));
    when(secondSummarySectionService.getSummarySection(detail, user)).thenReturn(Optional.of(earlierSection));
    when(emptySummarySectionService.getSummarySection(detail, user)).thenReturn(Optional.empty());
    var licenceAssignmentApplicationSummarySectionService = new LicenceAssignmentApplicationSummarySectionService(
        List.of(firstSummarySectionService, secondSummarySectionService, emptySummarySectionService)
    );

    var result = licenceAssignmentApplicationSummarySectionService.getSummarySections(detail, user);

    assertThat(result).containsExactly(earlierSection, laterSection);
  }
}
