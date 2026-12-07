package uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.sendback;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventService;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailRepository;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailTestUtil;

@ExtendWith(MockitoExtension.class)
class SendBackServiceTest {

  @Mock
  private ScheduleWorkProgrammeApplicationDetailRepository detailRepository;

  @Mock
  private CaseEventService caseEventService;

  @InjectMocks
  private SendBackService sendBackService;

  @Test
  void sendBackToRecordDecision() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withStatus(ApplicationStatus.ISSUE_DECISION)
        .build();

    sendBackService.sendBackToRecordDecision(applicationDetail);

    assertThat(applicationDetail.getStatus()).isEqualTo(ApplicationStatus.DSP_UPLOADED);
    verify(detailRepository).save(applicationDetail);
    verify(caseEventService).recordCaseEvent(
        CaseEventType.DECISION_SENT_BACK_TO_RECORD,
        applicationDetail.getScheduleWorkProgrammeApplication(),
        null
    );
  }
}
