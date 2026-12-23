package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.Month;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationUnitQueryService;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCard;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryDataView;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryItem;
import uk.co.nstauthority.licensingmanagementservice.summary.SummarySection;
import uk.co.nstauthority.licensingmanagementservice.summary.SummarySectionDisplay;

@ExtendWith(MockitoExtension.class)
class LicenceAssignmentApplicationDetailsSummarySectionServiceTest {

  @Mock
  private OrganisationUnitQueryService organisationUnitQueryService;

  @InjectMocks
  private LicenceAssignmentApplicationDetailsSummarySectionService licenceAssignmentApplicationDetailsSummarySectionService;

  @Test
  void getSummarySection() {
    var plannedDate = LocalDate.of(2027, Month.MARCH, 1);
    var detail = new LicenceAssignmentApplicationDetail(UUID.randomUUID());
    detail.setLicenceType(LicenceType.SEAWARD_PRODUCTION);
    detail.setApplicantReference("MY-REF");
    detail.setPlannedDate(plannedDate);
    detail.setResponsibleOrganisationUnitId(1);
    when(organisationUnitQueryService.getOrganisationUnitNameById(1)).thenReturn(Optional.of("Test Organisation"));

    var result = licenceAssignmentApplicationDetailsSummarySectionService.getSummarySection(detail, null);

    var summaryData = SummaryDataView.newBuilder()
        .addStringValue("Organisation", "Test Organisation")
        .addStringValue("Your reference", "MY-REF")
        .addStringValue("Regulator reference", "Not yet assigned")
        .addStringValue("Licence type", "Seaward production")
        .addStringValue("Planned completion date", plannedDate)
        .build();
    assertThat(result).isEqualTo(Optional.of(new SummarySection(
        10,
        List.of(SummaryItem.withCard("Application details", SummaryCard.simpleSummaryCard(summaryData))),
        SummarySectionDisplay.INLINE
    )));
  }
}
