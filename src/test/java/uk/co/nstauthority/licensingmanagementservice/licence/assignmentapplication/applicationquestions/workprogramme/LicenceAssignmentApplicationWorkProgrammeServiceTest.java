package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.workprogramme;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationService;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryDataView;

@ExtendWith(MockitoExtension.class)
class LicenceAssignmentApplicationWorkProgrammeServiceTest {

  private final LicenceAssignmentApplicationDetail detail = new LicenceAssignmentApplicationDetail(UUID.randomUUID());

  @Mock
  private LicenceAssignmentApplicationService licenceAssignmentApplicationService;

  private LicenceAssignmentApplicationWorkProgrammeService workProgrammeService;

  @BeforeEach
  void setUp() {
    workProgrammeService = new LicenceAssignmentApplicationWorkProgrammeService(
        licenceAssignmentApplicationService,
        new LicenceAssignmentApplicationWorkProgrammeFormValidator()
    );
  }

  @Test
  void getForm() {
    detail.setWorkProgrammeCompleted(false);
    detail.setRemainingObligations("Two wells still to drill");

    var form = workProgrammeService.getForm(detail);

    assertThat(form).usingRecursiveComparison().isEqualTo(form(false, "Two wells still to drill"));
  }

  @Test
  void save_whenNotCompleted_thenRemainingObligationsSaved() {
    workProgrammeService.save(detail, form(false, "Two wells still to drill"));

    verify(licenceAssignmentApplicationService).saveDetail(detail);
    assertThat(detail).usingRecursiveComparison().isEqualTo(expectedDetail(false, "Two wells still to drill"));
  }

  @Test
  void save_whenCompleted_thenRemainingObligationsCleared() {
    detail.setWorkProgrammeCompleted(false);
    detail.setRemainingObligations("Two wells still to drill");

    workProgrammeService.save(detail, form(true, "Two wells still to drill"));

    verify(licenceAssignmentApplicationService).saveDetail(detail);
    assertThat(detail).usingRecursiveComparison().isEqualTo(expectedDetail(true, null));
  }

  @Test
  void isComplete_whenAnswered_thenTrue() {
    detail.setWorkProgrammeCompleted(false);
    detail.setRemainingObligations("Two wells still to drill");

    var isComplete = workProgrammeService.isComplete(detail);

    assertThat(isComplete).isTrue();
  }

  @Test
  void isComplete_whenNotAnswered_thenFalse() {
    var isComplete = workProgrammeService.isComplete(detail);

    assertThat(isComplete).isFalse();
  }

  @Test
  void getSummaryData_whenNotCompleted_thenRemainingObligationsShown() {
    detail.setWorkProgrammeCompleted(false);
    detail.setRemainingObligations("Two wells still to drill");

    var result = workProgrammeService.getSummaryData(detail);

    assertThat(result).usingRecursiveComparison().isEqualTo(SummaryDataView.newBuilder()
        .addStringValue("Has the work programme been completed?", "No")
        .addStringValue("Remaining obligations", "Two wells still to drill")
        .build());
  }

  @Test
  void getSummaryData_whenCompleted_thenRemainingObligationsOmitted() {
    detail.setWorkProgrammeCompleted(true);
    detail.setRemainingObligations("Stale obligations");

    var result = workProgrammeService.getSummaryData(detail);

    assertThat(result).usingRecursiveComparison().isEqualTo(SummaryDataView.newBuilder()
        .addStringValue("Has the work programme been completed?", "Yes")
        .build());
  }

  private LicenceAssignmentApplicationDetail expectedDetail(Boolean workProgrammeCompleted, String remainingObligations) {
    var expected = new LicenceAssignmentApplicationDetail(detail.getId());
    expected.setWorkProgrammeCompleted(workProgrammeCompleted);
    expected.setRemainingObligations(remainingObligations);
    return expected;
  }

  private static LicenceAssignmentApplicationWorkProgrammeForm form(Boolean workProgrammeCompleted,
                                                                    String remainingObligations) {
    var form = new LicenceAssignmentApplicationWorkProgrammeForm();
    form.setWorkProgrammeCompleted(workProgrammeCompleted);
    form.getRemainingObligations().setInputValue(remainingObligations);
    return form;
  }
}
