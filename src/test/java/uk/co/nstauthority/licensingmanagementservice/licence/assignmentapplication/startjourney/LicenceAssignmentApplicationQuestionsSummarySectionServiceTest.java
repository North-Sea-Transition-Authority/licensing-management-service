package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationService;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.LicenceAssignmentApplicationQuestionCategory;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.LicenceAssignmentApplicationQuestionTask;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.LicenceAssignmentApplicationQuestionTaskService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.AddPositionChangeType;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCard;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCardAction;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryDataView;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryItem;
import uk.co.nstauthority.licensingmanagementservice.summary.SummarySection;
import uk.co.nstauthority.licensingmanagementservice.summary.SummarySectionDisplay;

@ExtendWith(MockitoExtension.class)
class LicenceAssignmentApplicationQuestionsSummarySectionServiceTest {

  private final LicenceAssignmentApplicationDetail detail = new LicenceAssignmentApplicationDetail(UUID.randomUUID());

  @Mock
  private LicenceAssignmentApplicationService licenceAssignmentApplicationService;

  @Mock
  private LicenceAssignmentApplicationQuestionTaskService licenceAssignmentApplicationQuestionTaskService;

  @Mock
  private LicenceAssignmentApplicationQuestionTask workProgrammeDetailsTask;

  @Mock
  private LicenceAssignmentApplicationQuestionTask supportingInformationTask;

  @InjectMocks
  private LicenceAssignmentApplicationQuestionsSummarySectionService licenceAssignmentApplicationQuestionsSummarySectionService;

  @Test
  void getSummarySection() {
    var workProgrammeData = SummaryDataView.newBuilder().addStringValue("Work programme", "Answer").build();
    var supportingInformationData = SummaryDataView.newBuilder().addStringValue("Supporting", "Answer").build();
    var changeTypes = List.of(AddPositionChangeType.LICENSEE);
    when(licenceAssignmentApplicationService.getChangeTypesForApplication(detail)).thenReturn(changeTypes);
    when(licenceAssignmentApplicationQuestionTaskService.getApplicableTasks(changeTypes))
        .thenReturn(List.of(workProgrammeDetailsTask, supportingInformationTask));
    when(workProgrammeDetailsTask.getCategory())
        .thenReturn(LicenceAssignmentApplicationQuestionCategory.WORK_PROGRAMME_DETAILS);
    when(workProgrammeDetailsTask.getSummaryData(detail)).thenReturn(workProgrammeData);
    when(workProgrammeDetailsTask.getUrl(detail)).thenReturn("/work-programme");
    when(supportingInformationTask.getCategory())
        .thenReturn(LicenceAssignmentApplicationQuestionCategory.SUPPORTING_INFORMATION);
    when(supportingInformationTask.getSummaryData(detail)).thenReturn(supportingInformationData);
    when(supportingInformationTask.getUrl(detail)).thenReturn("/supporting-information");

    var result = licenceAssignmentApplicationQuestionsSummarySectionService.getSummarySection(detail, null);

    var item = SummaryItem.withCards("Application questions", List.of(
        SummaryCard.simpleSummaryCardWithHeading("Work programme details", workProgrammeData)
            .withAction(new SummaryCardAction("Change", "/work-programme")),
        SummaryCard.simpleSummaryCardWithHeading("Supporting information", supportingInformationData)
            .withAction(new SummaryCardAction("Change", "/supporting-information"))
    ));
    assertThat(result).usingRecursiveComparison()
        .isEqualTo(Optional.of(new SummarySection(30, List.of(item), SummarySectionDisplay.INLINE)));
  }
}
