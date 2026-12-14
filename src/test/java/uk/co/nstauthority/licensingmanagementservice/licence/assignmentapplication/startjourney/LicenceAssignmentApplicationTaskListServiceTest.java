package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationLicence;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationService;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.LicenceAssignmentApplicationQuestionCategory;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.LicenceAssignmentApplicationQuestionTask;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.AddPositionChangeType;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.tasklist.TaskListItem;
import uk.co.nstauthority.licensingmanagementservice.tasklist.TaskListLabel;
import uk.co.nstauthority.licensingmanagementservice.tasklist.TaskListSection;

@ExtendWith(MockitoExtension.class)
class LicenceAssignmentApplicationTaskListServiceTest {

  private static final LicenceType LICENCE_TYPE = LicenceType.SEAWARD_PRODUCTION;

  private final ServiceUserDetail user = ServiceUserDetailTestUtil.newBuilder().build();

  private final LicenceAssignmentApplicationDetail detail = new LicenceAssignmentApplicationDetail(UUID.randomUUID());

  private final Licence firstLicence = LicenceTestUtil.builder()
      .withId(1)
      .withLicenceType(LICENCE_TYPE)
      .withLicenceReference("P1")
      .build();

  private final Licence secondLicence = LicenceTestUtil.builder()
      .withId(2)
      .withLicenceType(LICENCE_TYPE)
      .withLicenceReference("P2")
      .build();

  private final LicenceAssignmentApplicationLicence firstApplicationLicence = applicationLicence(firstLicence);

  private final LicenceAssignmentApplicationLicence secondApplicationLicence = applicationLicence(secondLicence);

  @Mock
  private LicenceAssignmentApplicationService licenceAssignmentApplicationService;

  @Mock
  private LicenceAssignmentApplicationQuestionTask transactionBackgroundTask;

  @Mock
  private LicenceAssignmentApplicationQuestionTask supportingInformationTask;

  @Mock
  private LicenceAssignmentApplicationQuestionTask assignmentDetailsTask;

  @Mock
  private LicenceAssignmentApplicationQuestionTask workProgrammeTask;

  private LicenceAssignmentApplicationTaskListService licenceAssignmentApplicationTaskListService;

  @BeforeEach
  void setUp() {
    detail.setLicenceType(LICENCE_TYPE);
    when(transactionBackgroundTask.getCategory()).thenReturn(LicenceAssignmentApplicationQuestionCategory.TRANSACTION_BACKGROUND);
    when(supportingInformationTask.getCategory()).thenReturn(LicenceAssignmentApplicationQuestionCategory.SUPPORTING_INFORMATION);
    when(assignmentDetailsTask.getCategory()).thenReturn(LicenceAssignmentApplicationQuestionCategory.ASSIGNMENT_DETAILS);
    when(workProgrammeTask.getCategory()).thenReturn(LicenceAssignmentApplicationQuestionCategory.WORK_PROGRAMME_DETAILS);
    licenceAssignmentApplicationTaskListService = new LicenceAssignmentApplicationTaskListService(
        licenceAssignmentApplicationService,
        List.of(supportingInformationTask, workProgrammeTask, transactionBackgroundTask, assignmentDetailsTask)
    );
  }

  @Test
  void getSections() {
    when(licenceAssignmentApplicationService.getLicences(detail))
        .thenReturn(List.of(firstApplicationLicence, secondApplicationLicence));
    when(licenceAssignmentApplicationService.getChangeTypes(firstApplicationLicence))
        .thenReturn(List.of(AddPositionChangeType.LICENSEE, AddPositionChangeType.ADMINISTRATOR));
    when(licenceAssignmentApplicationService.getChangeTypes(secondApplicationLicence)).thenReturn(List.of());
    when(transactionBackgroundTask.isComplete(detail)).thenReturn(true);
    when(transactionBackgroundTask.getUrl(detail)).thenReturn("/transaction-background");
    when(supportingInformationTask.isComplete(detail)).thenReturn(true);
    when(supportingInformationTask.getUrl(detail)).thenReturn("/supporting-information");
    when(assignmentDetailsTask.isComplete(detail)).thenReturn(false);
    when(assignmentDetailsTask.getUrl(detail)).thenReturn("/assignment-details");
    when(workProgrammeTask.isComplete(detail)).thenReturn(true);
    when(workProgrammeTask.getUrl(detail)).thenReturn("/work-programme");

    var result = licenceAssignmentApplicationTaskListService.getSections(detail, user);

    assertThat(result).containsExactly(
        new TaskListSection("Tailor your application", 10, List.of(
            new TaskListItem(
                "Licences on this application",
                TaskListLabel.COMPLETE,
                ReverseRouter.route(on(LicenceAssignmentApplicationLicencesController.class).render(detail))
            ),
            new TaskListItem("Changes to P1", TaskListLabel.COMPLETE, changesUrl(firstLicence)),
            new TaskListItem("Changes to P2", TaskListLabel.NOT_COMPLETE, changesUrl(secondLicence))
        )),
        new TaskListSection("P1", 20, List.of(
            notAvailableItem("Licence administrator"),
            notAvailableItem("Licensee")
        )),
        new TaskListSection("P2", 20, List.of(
            new TaskListItem(
                "Select the changes you are making to this licence first",
                TaskListLabel.CANNOT_START_YET,
                null
            )
        )),
        new TaskListSection("Application questions", 30, List.of(
            new TaskListItem(
                "Transaction background and legal arrangements",
                TaskListLabel.COMPLETE,
                "/transaction-background"
            ),
            new TaskListItem(
                "Assignment details",
                TaskListLabel.NOT_COMPLETE,
                "/assignment-details"
            ),
            new TaskListItem("Work programme details", TaskListLabel.COMPLETE, "/work-programme"),
            new TaskListItem("Supporting information", TaskListLabel.COMPLETE, "/supporting-information")
        )),
        new TaskListSection("Submit", 40, List.of(
            notAvailableItem("Review and submit")
        ))
    );
  }

  @Test
  void getSections_whenSavedChangeTypeNotOfferedForLicenceType_thenIgnored() {
    when(licenceAssignmentApplicationService.getLicences(detail)).thenReturn(List.of(firstApplicationLicence));
    when(licenceAssignmentApplicationService.getChangeTypes(firstApplicationLicence))
        .thenReturn(List.of(AddPositionChangeType.STORAGE_OPERATOR, AddPositionChangeType.LICENSEE));

    var result = licenceAssignmentApplicationTaskListService.getSections(detail, user);

    assertThat(result.get(1)).isEqualTo(new TaskListSection("P1", 20, List.of(notAvailableItem("Licensee"))));
  }

  @Test
  void getSections_whenNoChangesSelected_thenOnlySupportingInformationQuestion() {
    when(licenceAssignmentApplicationService.getLicences(detail)).thenReturn(List.of(firstApplicationLicence));
    when(licenceAssignmentApplicationService.getChangeTypes(firstApplicationLicence)).thenReturn(List.of());
    when(supportingInformationTask.isComplete(detail)).thenReturn(false);
    when(supportingInformationTask.getUrl(detail)).thenReturn("/supporting-information");

    var result = licenceAssignmentApplicationTaskListService.getSections(detail, user);

    assertThat(result.get(2)).isEqualTo(
        new TaskListSection("Application questions", 30, List.of(
            new TaskListItem("Supporting information", TaskListLabel.NOT_COMPLETE, "/supporting-information")
        ))
    );
  }

  @Test
  void getSections_whenNoLicences_thenLicencesNotComplete() {
    when(licenceAssignmentApplicationService.getLicences(detail)).thenReturn(List.of());

    var result = licenceAssignmentApplicationTaskListService.getSections(detail, user);

    assertThat(result.getFirst()).isEqualTo(
        new TaskListSection("Tailor your application", 10, List.of(
            new TaskListItem(
                "Licences on this application",
                TaskListLabel.NOT_COMPLETE,
                ReverseRouter.route(on(LicenceAssignmentApplicationLicencesController.class).render(detail))
            )
        ))
    );
  }

  private String changesUrl(Licence licence) {
    return ReverseRouter.route(on(LicenceAssignmentApplicationChangesController.class).renderSelectChanges(detail, licence));
  }

  private TaskListItem notAvailableItem(String text) {
    return new TaskListItem(
        text,
        TaskListLabel.NOT_COMPLETE,
        ReverseRouter.route(on(LicenceAssignmentApplicationTaskListController.class).renderNotAvailable(detail, text))
    );
  }

  private static LicenceAssignmentApplicationLicence applicationLicence(Licence licence) {
    var applicationLicence = new LicenceAssignmentApplicationLicence();
    applicationLicence.setLicence(licence);
    return applicationLicence;
  }
}
