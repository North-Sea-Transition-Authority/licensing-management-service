package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import jakarta.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationLicence;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationService;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.LicenceAssignmentApplicationQuestionTask;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.AddPositionChangeType;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.tasklist.TaskListItem;
import uk.co.nstauthority.licensingmanagementservice.tasklist.TaskListLabel;
import uk.co.nstauthority.licensingmanagementservice.tasklist.TaskListSection;
import uk.co.nstauthority.licensingmanagementservice.tasklist.TaskListSectionService;

@Service
class LicenceAssignmentApplicationTaskListService
    implements TaskListSectionService<LicenceAssignmentApplicationTaskListService.TaskListSectionRequest> {

  static final String TAILOR_YOUR_APPLICATION = "Tailor your application";
  static final String LICENCES_ON_THIS_APPLICATION = "Licences on this application";
  static final String SELECT_CHANGES_FIRST = "Select the changes you are making to this licence first";
  static final String APPLICATION_QUESTIONS = "Application questions";
  static final String SUBMIT = "Submit";
  static final String REVIEW_AND_SUBMIT = "Review and submit";

  private final LicenceAssignmentApplicationService licenceAssignmentApplicationService;
  private final List<LicenceAssignmentApplicationQuestionTask> questionTasks;

  LicenceAssignmentApplicationTaskListService(
      LicenceAssignmentApplicationService licenceAssignmentApplicationService,
      List<LicenceAssignmentApplicationQuestionTask> questionTasks
  ) {
    this.licenceAssignmentApplicationService = licenceAssignmentApplicationService;
    this.questionTasks = questionTasks.stream()
        .sorted(Comparator.comparing(LicenceAssignmentApplicationQuestionTask::getCategory))
        .toList();
  }

  List<TaskListSection> getSections(LicenceAssignmentApplicationDetail detail, ServiceUserDetail user) {
    var applicationLicences = licenceAssignmentApplicationService.getLicences(detail);
    var licences = applicationLicences.stream().map(LicenceAssignmentApplicationLicence::getLicence).toList();
    var changeTypesByLicenceId = applicationLicences.stream()
        .collect(Collectors.toMap(
            applicationLicence -> applicationLicence.getLicence().getId(),
            applicationLicence -> getChangeTypes(detail, applicationLicence)
        ));
    var state = new TaskListState(detail, licences, changeTypesByLicenceId);

    var sectionRequests = new ArrayList<TaskListSectionRequest>();
    sectionRequests.add(new TaskListSectionRequest(SectionType.TAILOR_YOUR_APPLICATION, state, null));
    licences.forEach(licence -> sectionRequests.add(new TaskListSectionRequest(SectionType.LICENCE, state, licence)));
    sectionRequests.add(new TaskListSectionRequest(SectionType.APPLICATION_QUESTIONS, state, null));
    sectionRequests.add(new TaskListSectionRequest(SectionType.SUBMIT, state, null));

    return sectionRequests.stream()
        .map(sectionRequest -> getSection(sectionRequest, user))
        .flatMap(Optional::stream)
        .toList();
  }

  @Override
  public Optional<TaskListSection> getSection(TaskListSectionRequest section, ServiceUserDetail user) {
    var state = section.state();
    return Optional.of(switch (section.type()) {
      case TAILOR_YOUR_APPLICATION -> getTailorSection(state);
      case LICENCE -> getLicenceSection(state, section.licence());
      case APPLICATION_QUESTIONS -> getApplicationQuestionsSection(state);
      case SUBMIT -> new TaskListSection(
          SUBMIT,
          SectionType.SUBMIT.displayOrder,
          List.of(getNotAvailableItem(state, REVIEW_AND_SUBMIT))
      );
    });
  }

  private List<AddPositionChangeType> getChangeTypes(
      LicenceAssignmentApplicationDetail detail,
      LicenceAssignmentApplicationLicence applicationLicence
  ) {
    return licenceAssignmentApplicationService.getChangeTypes(applicationLicence).stream()
        .filter(changeType -> changeType.isAvailableForAssignment(detail.getLicenceType()))
        .sorted(Comparator.comparing(AddPositionChangeType::getDisplayOrder))
        .toList();
  }

  private TaskListSection getTailorSection(TaskListState state) {
    var items = new ArrayList<TaskListItem>();
    items.add(new TaskListItem(
        LICENCES_ON_THIS_APPLICATION,
        TaskListLabel.notStartedOrComplete(!state.licences().isEmpty()),
        ReverseRouter.route(on(LicenceAssignmentApplicationLicencesController.class).render(state.detail()))
    ));
    state.licences().forEach(licence -> items.add(new TaskListItem(
        "Changes to " + licence.getLicenceReference(),
        TaskListLabel.notStartedOrComplete(!state.changeTypesFor(licence).isEmpty()),
        ReverseRouter.route(on(LicenceAssignmentApplicationChangesController.class)
            .renderSelectChanges(state.detail(), licence))
    )));
    return new TaskListSection(TAILOR_YOUR_APPLICATION, SectionType.TAILOR_YOUR_APPLICATION.displayOrder, items);
  }

  private TaskListSection getLicenceSection(TaskListState state, Licence licence) {
    var changeTypes = state.changeTypesFor(licence);
    var items = changeTypes.isEmpty()
        ? List.of(new TaskListItem(SELECT_CHANGES_FIRST, TaskListLabel.CANNOT_START_YET, null))
        : changeTypes.stream()
            .map(changeType -> getNotAvailableItem(state, changeType.getDisplayName()))
            .toList();
    return new TaskListSection(licence.getLicenceReference(), SectionType.LICENCE.displayOrder, items);
  }

  private TaskListSection getApplicationQuestionsSection(TaskListState taskListState) {
    var changeTypes = taskListState.allChangeTypes();
    var items = questionTasks.stream()
        .filter(questionTask -> questionTask.getCategory().isApplicable(changeTypes))
        .map(questionTask -> getQuestionItem(taskListState.detail(), questionTask))
        .toList();
    return new TaskListSection(APPLICATION_QUESTIONS, SectionType.APPLICATION_QUESTIONS.displayOrder, items);
  }

  private TaskListItem getQuestionItem(
      LicenceAssignmentApplicationDetail detail,
      LicenceAssignmentApplicationQuestionTask questionTask
  ) {
    return new TaskListItem(
        questionTask.getCategory().getDisplayName(),
        TaskListLabel.notStartedOrComplete(questionTask.isComplete(detail)),
        questionTask.getUrl(detail)
    );
  }

  private TaskListItem getNotAvailableItem(TaskListState state, String text) {
    return new TaskListItem(
        text,
        TaskListLabel.NOT_COMPLETE,
        ReverseRouter.route(on(LicenceAssignmentApplicationTaskListController.class)
            .renderNotAvailable(state.detail(), text))
    );
  }

  enum SectionType {
    TAILOR_YOUR_APPLICATION(10),
    LICENCE(20),
    APPLICATION_QUESTIONS(30),
    SUBMIT(40);

    private final int displayOrder;

    SectionType(int displayOrder) {
      this.displayOrder = displayOrder;
    }
  }

  record TaskListSectionRequest(SectionType type, TaskListState state, @Nullable Licence licence) {
  }

  record TaskListState(
      LicenceAssignmentApplicationDetail detail,
      List<Licence> licences,
      Map<Integer, List<AddPositionChangeType>> changeTypesByLicenceId
  ) {

    List<AddPositionChangeType> changeTypesFor(Licence licence) {
      return changeTypesByLicenceId.getOrDefault(licence.getId(), List.of());
    }

    Set<AddPositionChangeType> allChangeTypes() {
      return changeTypesByLicenceId.values().stream()
          .flatMap(List::stream)
          .collect(Collectors.toSet());
    }
  }
}
