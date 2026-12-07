package uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.sendback;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventService;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailRepository;

@Service
public class SendBackDecisionService {

  private final ScheduleWorkProgrammeApplicationDetailRepository detailRepository;
  private final CaseEventService caseEventService;

  public SendBackDecisionService(
      ScheduleWorkProgrammeApplicationDetailRepository detailRepository,
      CaseEventService caseEventService
  ) {
    this.detailRepository = detailRepository;
    this.caseEventService = caseEventService;
  }

  @Transactional
  public void sendBackToRecordDecision(ScheduleWorkProgrammeApplicationDetail applicationDetail) {
    changeStatus(applicationDetail, ApplicationStatus.DSP_UPLOADED, CaseEventType.DECISION_SENT_BACK_TO_RECORD);
  }

  @Transactional
  public void sendBackToIssueDecision(ScheduleWorkProgrammeApplicationDetail applicationDetail) {
    changeStatus(applicationDetail, ApplicationStatus.ISSUE_DECISION, CaseEventType.DECISION_SENT_BACK_TO_ISSUE);
  }

  private void changeStatus(
      ScheduleWorkProgrammeApplicationDetail applicationDetail,
      ApplicationStatus newStatus,
      CaseEventType eventType
  ) {
    applicationDetail.setStatus(newStatus);
    detailRepository.save(applicationDetail);
    caseEventService.recordCaseEvent(eventType, applicationDetail.getScheduleWorkProgrammeApplication(), null);
  }
}
