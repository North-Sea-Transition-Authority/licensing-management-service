package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.AddPositionChangeType;

@ExtendWith(MockitoExtension.class)
class LicenceAssignmentApplicationQuestionTaskServiceTest {

  private LicenceAssignmentApplicationQuestionTask transactionBackgroundTask;
  private LicenceAssignmentApplicationQuestionTask assignmentDetailsTask;
  private LicenceAssignmentApplicationQuestionTask workProgrammeDetailsTask;
  private LicenceAssignmentApplicationQuestionTask supportingInformationTask;

  private LicenceAssignmentApplicationQuestionTaskService licenceAssignmentApplicationQuestionTaskService;

  @BeforeEach
  void setUp() {
    transactionBackgroundTask = questionTask(LicenceAssignmentApplicationQuestionCategory.TRANSACTION_BACKGROUND);
    assignmentDetailsTask = questionTask(LicenceAssignmentApplicationQuestionCategory.ASSIGNMENT_DETAILS);
    workProgrammeDetailsTask = questionTask(LicenceAssignmentApplicationQuestionCategory.WORK_PROGRAMME_DETAILS);
    supportingInformationTask = questionTask(LicenceAssignmentApplicationQuestionCategory.SUPPORTING_INFORMATION);

    licenceAssignmentApplicationQuestionTaskService = new LicenceAssignmentApplicationQuestionTaskService(
        List.of(supportingInformationTask, workProgrammeDetailsTask, assignmentDetailsTask, transactionBackgroundTask)
    );
  }

  @Test
  void getApplicableTasks_whenNoChangesSelected_thenOnlySupportingInformation() {
    var result = licenceAssignmentApplicationQuestionTaskService.getApplicableTasks(Collections.emptyList());

    assertThat(result).containsExactly(supportingInformationTask);
  }

  @Test
  void getApplicableTasks_whenChangeSelected_thenAllTasksInCategoryOrder() {
    var result = licenceAssignmentApplicationQuestionTaskService.getApplicableTasks(
        List.of(AddPositionChangeType.LICENSEE)
    );

    assertThat(result).containsExactly(
        transactionBackgroundTask,
        assignmentDetailsTask,
        workProgrammeDetailsTask,
        supportingInformationTask
    );
  }

  private static LicenceAssignmentApplicationQuestionTask questionTask(
      LicenceAssignmentApplicationQuestionCategory category
  ) {
    var questionTask = mock(LicenceAssignmentApplicationQuestionTask.class);
    when(questionTask.getCategory()).thenReturn(category);
    return questionTask;
  }
}
