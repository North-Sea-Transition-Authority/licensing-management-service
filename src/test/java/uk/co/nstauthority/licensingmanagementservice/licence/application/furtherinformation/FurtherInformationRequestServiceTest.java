package uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Month;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventService;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventType;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.FurtherInformationRequestedPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.application.requestupdate.RequestUpdateEmailService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.requestupdate.RequestUpdateForm;
import uk.co.nstauthority.licensingmanagementservice.licence.application.requestupdate.UpdateRequestType;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailTestUtil;

@ExtendWith(MockitoExtension.class)
class FurtherInformationRequestServiceTest {

  private static final LocalDate DEADLINE = LocalDate.of(2024, Month.APRIL, 1);
  private static final String REASON = "More detail on the work programme is needed";
  private static final Instant NOW = Instant.parse("2024-03-01T10:15:30Z");

  @Mock
  private FurtherInformationRequestRepository repository;

  @Mock
  private CaseEventService caseEventService;

  @Mock
  private RequestUpdateEmailService requestUpdateEmailService;

  @Spy
  private Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

  @InjectMocks
  private FurtherInformationRequestService service;

  @Test
  void createRequest_savesOpenRequestRecordsCaseEventAndSendsEmail() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .build();
    applicationDetail.getScheduleWorkProgrammeApplication().setId(UUID.randomUUID());
    var form = new RequestUpdateForm();
    form.setRequestType(UpdateRequestType.FURTHER_INFORMATION_REQUEST);
    form.getUpdateDeadlineDate().setDate(DEADLINE);
    form.setUpdateReason(REASON);

    when(repository.save(any(FurtherInformationRequest.class))).thenAnswer(invocation -> invocation.getArgument(0));

    service.createRequest(applicationDetail, form);

    var captor = ArgumentCaptor.forClass(FurtherInformationRequest.class);
    verify(repository).save(captor.capture());

    var expected = new FurtherInformationRequest();
    expected.setApplicationId(applicationDetail.getScheduleWorkProgrammeApplication().getId());
    expected.setStatus(FurtherInformationRequestStatus.OPEN);
    expected.setRequestedInstant(NOW);
    expected.setDeadlineDate(DEADLINE);
    expected.setRequestReason(REASON);

    assertThat(captor.getValue()).usingRecursiveComparison().isEqualTo(expected);
    verify(caseEventService).recordCaseEvent(
        CaseEventType.FURTHER_INFORMATION_REQUESTED,
        applicationDetail.getScheduleWorkProgrammeApplication(),
        new FurtherInformationRequestedPayload(DEADLINE, REASON)
    );
    verify(requestUpdateEmailService).sendFurtherInformationRequestedEmails(applicationDetail, captor.getValue());
  }

  @Test
  void getOpenRequestsByApplicationId_returnsOpenRequestsKeyedByApplication() {
    var applicationId = UUID.randomUUID();
    var request = new FurtherInformationRequest();
    request.setApplicationId(applicationId);
    when(repository.findByApplicationIdInAndStatus(List.of(applicationId), FurtherInformationRequestStatus.OPEN))
        .thenReturn(List.of(request));

    var result = service.getOpenRequestsByApplicationId(List.of(applicationId));

    assertThat(result).containsExactly(Map.entry(applicationId, request));
  }

  @Test
  void getOpenRequestsByApplicationId_whenNoApplications_doesNotQuery() {
    var result = service.getOpenRequestsByApplicationId(List.of());

    assertThat(result).isEmpty();
    verifyNoInteractions(repository);
  }
}
