package uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation;

import jakarta.transaction.Transactional;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import uk.co.fivium.fileuploadlibrary.fds.UploadedFileForm;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventService;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventType;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.FurtherInformationRequestedPayload;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.FurtherInformationSubmittedPayload;
import uk.co.nstauthority.licensingmanagementservice.file.ApplicationFileService;
import uk.co.nstauthority.licensingmanagementservice.formatting.DateFormatUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationSubmissionEmailService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.requestupdate.RequestUpdateEmailService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.requestupdate.RequestUpdateForm;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCard;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryDataView;

@Service
public class FurtherInformationRequestService {

  private final FurtherInformationRequestRepository furtherInformationRequestRepository;
  private final CaseEventService caseEventService;
  private final RequestUpdateEmailService requestUpdateEmailService;
  private final ApplicationFileService applicationFileService;
  private final ApplicationSubmissionEmailService applicationSubmissionEmailService;
  private final Clock clock;

  FurtherInformationRequestService(
      FurtherInformationRequestRepository furtherInformationRequestRepository,
      CaseEventService caseEventService,
      RequestUpdateEmailService requestUpdateEmailService,
      ApplicationFileService applicationFileService,
      ApplicationSubmissionEmailService applicationSubmissionEmailService,
      Clock clock
  ) {
    this.furtherInformationRequestRepository = furtherInformationRequestRepository;
    this.caseEventService = caseEventService;
    this.requestUpdateEmailService = requestUpdateEmailService;
    this.applicationFileService = applicationFileService;
    this.applicationSubmissionEmailService = applicationSubmissionEmailService;
    this.clock = clock;
  }

  @Transactional
  public FurtherInformationRequest createRequest(ApplicationDetail applicationDetail, RequestUpdateForm form) {
    var application = applicationDetail.getApplication();

    var request = new FurtherInformationRequest();
    request.setApplicationId(application.getId());
    request.setStatus(FurtherInformationRequestStatus.OPEN);
    request.setRequestedInstant(clock.instant());
    form.getUpdateDeadlineDate().getAsLocalDate().ifPresent(request::setDeadlineDate);
    request.setRequestReason(form.getUpdateReason());

    var savedRequest = furtherInformationRequestRepository.save(request);

    caseEventService.recordCaseEvent(
        CaseEventType.FURTHER_INFORMATION_REQUESTED,
        application,
        new FurtherInformationRequestedPayload(savedRequest.getDeadlineDate(), savedRequest.getRequestReason())
    );

    requestUpdateEmailService.sendFurtherInformationRequestedEmails(applicationDetail, savedRequest);

    return savedRequest;
  }

  public Map<UUID, FurtherInformationRequest> getOpenRequestsByApplicationId(Collection<UUID> applicationIds) {
    if (applicationIds.isEmpty()) {
      return Map.of();
    }

    return furtherInformationRequestRepository
        .findByApplicationIdInAndStatus(applicationIds, FurtherInformationRequestStatus.OPEN)
        .stream()
        .collect(Collectors.toMap(
            FurtherInformationRequest::getApplicationId,
            Function.identity(),
            (first, second) -> first
        ));
  }

  public Optional<FurtherInformationRequest> findRequestOnApplication(UUID furtherInformationRequestId, UUID applicationId) {
    return furtherInformationRequestRepository.findById(furtherInformationRequestId)
        .filter(request -> request.getApplicationId().equals(applicationId));
  }

  @Transactional
  public void saveResponse(
      ApplicationDetail applicationDetail,
      FurtherInformationRequest request,
      FurtherInformationResponseForm form,
      ServiceUserDetail user
  ) {
    request.setStatus(FurtherInformationRequestStatus.RESPONDED);
    request.setResponse(form.getResponseText());
    request.setResponseDate(LocalDate.now(clock));
    request.setResponseWuaId(user.wuaId());

    furtherInformationRequestRepository.save(request);

    applicationFileService.saveDocuments(
        FurtherInformationResponseFileUsage.fromRequestId(request.getId()),
        form.getDocuments(),
        user
    );

    var fileIds = form.getDocuments().stream()
        .map(UploadedFileForm::getFileId)
        .toList();

    caseEventService.recordCaseEvent(
        CaseEventType.FURTHER_INFORMATION_SUBMITTED,
        applicationDetail.getApplication(),
        new FurtherInformationSubmittedPayload(request.getResponse(), fileIds)
    );

    applicationSubmissionEmailService.sendFurtherInformationRespondedEmails(applicationDetail);
  }

  public SummaryCard getRequestDetailsSummaryCard(FurtherInformationRequest request) {
    return SummaryCard.simpleSummaryCardWithHeading(
        "Further information request",
        SummaryDataView.newBuilder()
            .addStringValue("Response deadline", DateFormatUtil.convertToDisplayText(request.getDeadlineDate()))
            .addStringValue("Reason for request", request.getRequestReason())
            .build()
    );
  }

  public boolean hasOpenRequest(UUID applicationId) {
    return furtherInformationRequestRepository.existsByApplicationIdAndStatus(
        applicationId,
        FurtherInformationRequestStatus.OPEN
    );
  }
}
