package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationService;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.LicenceAssignmentApplicationQuestionTask;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.LicenceAssignmentApplicationQuestionTaskService;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCard;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCardAction;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryItem;
import uk.co.nstauthority.licensingmanagementservice.summary.SummarySection;
import uk.co.nstauthority.licensingmanagementservice.summary.SummarySectionDisplay;
import uk.co.nstauthority.licensingmanagementservice.summary.SummarySectionService;

@Service
class LicenceAssignmentApplicationQuestionsSummarySectionService
    implements SummarySectionService<LicenceAssignmentApplicationDetail> {

  private final LicenceAssignmentApplicationService licenceAssignmentApplicationService;
  private final LicenceAssignmentApplicationQuestionTaskService licenceAssignmentApplicationQuestionTaskService;

  LicenceAssignmentApplicationQuestionsSummarySectionService(
      LicenceAssignmentApplicationService licenceAssignmentApplicationService,
      LicenceAssignmentApplicationQuestionTaskService licenceAssignmentApplicationQuestionTaskService
  ) {
    this.licenceAssignmentApplicationService = licenceAssignmentApplicationService;
    this.licenceAssignmentApplicationQuestionTaskService = licenceAssignmentApplicationQuestionTaskService;
  }

  @Override
  public Optional<SummarySection> getSummarySection(LicenceAssignmentApplicationDetail detail, ServiceUserDetail user) {
    var changeTypes = licenceAssignmentApplicationService.getChangeTypesForApplication(detail);
    var cards = licenceAssignmentApplicationQuestionTaskService.getApplicableTasks(changeTypes).stream()
        .map(questionTask -> getCard(detail, questionTask))
        .toList();

    var item = SummaryItem.withCards(LicenceAssignmentApplicationTaskListService.APPLICATION_QUESTIONS, cards);
    return Optional.of(new SummarySection(30, List.of(item), SummarySectionDisplay.INLINE));
  }

  private SummaryCard getCard(
      LicenceAssignmentApplicationDetail detail,
      LicenceAssignmentApplicationQuestionTask questionTask
  ) {
    return SummaryCard.simpleSummaryCardWithHeading(
            questionTask.getCategory().getDisplayName(),
            questionTask.getSummaryData(detail)
        )
        .withAction(new SummaryCardAction(
            LicenceAssignmentApplicationLicencesSummarySectionService.CHANGE,
            questionTask.getUrl(detail)
        ));
  }
}
