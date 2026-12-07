package uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.sendback;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventService;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailRepository;

@Service
public class SendBackService {

  private final ScheduleWorkProgrammeApplicationDetailRepository detailRepository;
  private final CaseEventService caseEventService;

  public SendBackService(
      ScheduleWorkProgrammeApplicationDetailRepository detailRepository,
      CaseEventService caseEventService
  ) {
    this.detailRepository = detailRepository;
    this.caseEventService = caseEventService;
  }

  @Transactional
  public void sendBackToRecordDecision(ScheduleWorkProgrammeApplicationDetail applicationDetail) {
    applicationDetail.setStatus(ApplicationStatus.DSP_UPLOADED);
    detailRepository.save(applicationDetail);
    caseEventService.recordCaseEvent(
        CaseEventType.DECISION_SENT_BACK_TO_RECORD,
        applicationDetail.getScheduleWorkProgrammeApplication(),
        null
    );
  }
}
