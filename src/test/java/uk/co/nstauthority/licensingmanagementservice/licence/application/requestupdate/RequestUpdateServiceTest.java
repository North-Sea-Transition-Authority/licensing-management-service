package uk.co.nstauthority.licensingmanagementservice.licence.application.requestupdate;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.Month;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventService;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventType;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.CaseUpdateRequestPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeHandler;
import uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation.FurtherInformationRequestService;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailTestUtil;

@ExtendWith(MockitoExtension.class)
class RequestUpdateServiceTest {

  private static final LocalDate DEADLINE = LocalDate.of(2024, Month.APRIL, 1);
  private static final String REASON = "Further information is needed";

  @Mock
  private CaseEventService caseEventService;

  @Mock
  private RequestUpdateEmailService updateRequestedEmailService;

  @Mock
  private FurtherInformationRequestService furtherInformationRequestService;

  @Mock
  private ApplicationTypeHandler handler;

  @InjectMocks
  private RequestUpdateService service;

  @Test
  void requestUpdate_whenUpdateRequested_thenCreatesUpdateVersionRecordsEventAndSendsEmails() {
    var user = ServiceUserDetailTestUtil.newBuilder().withWuaId(5L).build();
    var oldDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .build();
    var newDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .build();
    newDetail.setUpdateDeadlineDate(DEADLINE);
    newDetail.setUpdateReason(REASON);
    var form = new RequestUpdateForm();
    form.getUpdateDeadlineDate().setDate(DEADLINE);
    form.setUpdateReason(REASON);

    when(handler.createUpdateVersion(oldDetail, user, DEADLINE, REASON)).thenReturn(newDetail);

    service.requestUpdate(handler, oldDetail, form, user);

    verify(caseEventService).recordCaseEvent(
        CaseEventType.APPLICATION_UPDATE_REQUESTED,
        oldDetail.getApplication(),
        new CaseUpdateRequestPayload(DEADLINE, REASON)
    );
    verify(updateRequestedEmailService).sendUpdateRequestedEmails(newDetail);
  }

  @Test
  void requestUpdate_whenFurtherInformationRequest_thenCreatesRequestInsteadOfNewDetail() {
    var user = ServiceUserDetailTestUtil.newBuilder().withWuaId(5L).build();
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .build();
    var form = new RequestUpdateForm();
    form.setRequestType(UpdateRequestType.FURTHER_INFORMATION_REQUEST);
    form.getUpdateDeadlineDate().setDate(DEADLINE);
    form.setUpdateReason(REASON);

    service.requestUpdate(handler, applicationDetail, form, user);

    verify(furtherInformationRequestService).createRequest(applicationDetail, form);
    verifyNoInteractions(handler, caseEventService, updateRequestedEmailService);
  }
}
