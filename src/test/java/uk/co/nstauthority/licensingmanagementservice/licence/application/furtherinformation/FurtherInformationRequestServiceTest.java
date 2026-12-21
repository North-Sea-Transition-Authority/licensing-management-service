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
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.fivium.fileuploadlibrary.fds.UploadedFileForm;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventService;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventType;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.FurtherInformationRequestedPayload;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.FurtherInformationSubmittedPayload;
import uk.co.nstauthority.licensingmanagementservice.file.ApplicationFileService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationSubmissionEmailService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.requestupdate.RequestUpdateEmailService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.requestupdate.RequestUpdateForm;
import uk.co.nstauthority.licensingmanagementservice.licence.application.requestupdate.UpdateRequestType;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCard;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryDataView;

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

  @Mock
  private ApplicationFileService applicationFileService;

  @Mock
  private ApplicationSubmissionEmailService applicationSubmissionEmailService;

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

  @Test
  void saveResponse_marksRequestRespondedSavesItLinksDocumentsRecordsCaseEventAndSendsEmails() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder().withId(UUID.randomUUID()).build();
    var request = new FurtherInformationRequest();
    request.setId(UUID.randomUUID());
    request.setStatus(FurtherInformationRequestStatus.OPEN);
    request.setDeadlineDate(DEADLINE);
    request.setRequestReason(REASON);
    var user = ServiceUserDetailTestUtil.newBuilder().withWuaId(42L).build();
    var document = new UploadedFileForm();
    document.setFileId(UUID.randomUUID());
    document.setFileDescription("Revised work programme");
    var form = new FurtherInformationResponseForm();
    form.setResponseText("Here is the detail");
    form.setDocuments(List.of(document));

    service.saveResponse(applicationDetail, request, form, user);

    var expected = new FurtherInformationRequest();
    expected.setId(request.getId());
    expected.setStatus(FurtherInformationRequestStatus.RESPONDED);
    expected.setDeadlineDate(DEADLINE);
    expected.setRequestReason(REASON);
    expected.setResponse("Here is the detail");
    expected.setResponseDate(LocalDate.of(2024, Month.MARCH, 1));
    expected.setResponseWuaId(42L);
    var captor = ArgumentCaptor.forClass(FurtherInformationRequest.class);
    verify(repository).save(captor.capture());
    assertThat(captor.getValue()).usingRecursiveComparison().isEqualTo(expected);
    verify(applicationFileService).saveDocuments(
        FurtherInformationResponseFileUsage.fromRequestId(request.getId()),
        form.getDocuments(),
        user
    );
    verify(caseEventService).recordCaseEvent(
        CaseEventType.FURTHER_INFORMATION_SUBMITTED,
        applicationDetail.getScheduleWorkProgrammeApplication(),
        new FurtherInformationSubmittedPayload("Here is the detail", List.of(document.getFileId()))
    );
    verify(applicationSubmissionEmailService).sendFurtherInformationRespondedEmails(applicationDetail);
  }

  @Test
  void getRequestDetailsSummaryCard_showsDeadlineAndReasonOnly() {
    var request = new FurtherInformationRequest();
    request.setDeadlineDate(DEADLINE);
    request.setRequestReason(REASON);

    var result = service.getRequestDetailsSummaryCard(request);

    var expected = SummaryCard.simpleSummaryCardWithHeading("Further information request", SummaryDataView.newBuilder()
        .addStringValue("Response deadline", "1 April 2024")
        .addStringValue("Reason for request", REASON)
        .build());
    assertThat(result).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void findRequestOnApplication_whenRequestBelongsToApplication_thenReturnsIt() {
    var applicationId = UUID.randomUUID();
    var request = new FurtherInformationRequest();
    request.setId(UUID.randomUUID());
    request.setApplicationId(applicationId);
    when(repository.findById(request.getId())).thenReturn(Optional.of(request));

    var result = service.findRequestOnApplication(request.getId(), applicationId);

    assertThat(result).contains(request);
  }

  @Test
  void findRequestOnApplication_whenRequestBelongsToAnotherApplication_thenEmpty() {
    var request = new FurtherInformationRequest();
    request.setId(UUID.randomUUID());
    request.setApplicationId(UUID.randomUUID());
    when(repository.findById(request.getId())).thenReturn(Optional.of(request));

    var result = service.findRequestOnApplication(request.getId(), UUID.randomUUID());

    assertThat(result).isEmpty();
  }
}
