package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.AddPositionChangeType;

@Service
public class LicenceAssignmentApplicationQuestionTaskService {

  private final List<LicenceAssignmentApplicationQuestionTask> questionTasks;

  public LicenceAssignmentApplicationQuestionTaskService(List<LicenceAssignmentApplicationQuestionTask> questionTasks) {
    this.questionTasks = questionTasks.stream()
        .sorted(Comparator.comparing(LicenceAssignmentApplicationQuestionTask::getCategory))
        .toList();
  }

  public List<LicenceAssignmentApplicationQuestionTask> getApplicableTasks(Collection<AddPositionChangeType> changeTypes) {
    return questionTasks.stream()
        .filter(questionTask -> questionTask.getCategory().isApplicable(changeTypes))
        .toList();
  }
}
