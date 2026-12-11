package uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation;

import jakarta.transaction.Transactional;
import java.time.Clock;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventService;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventType;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.FurtherInformationRequestedPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.application.requestupdate.RequestUpdateEmailService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.requestupdate.RequestUpdateForm;

@Service
public class FurtherInformationRequestService {

  private final FurtherInformationRequestRepository furtherInformationRequestRepository;
  private final CaseEventService caseEventService;
  private final RequestUpdateEmailService requestUpdateEmailService;
  private final Clock clock;

  FurtherInformationRequestService(
      FurtherInformationRequestRepository furtherInformationRequestRepository,
      CaseEventService caseEventService,
      RequestUpdateEmailService requestUpdateEmailService,
      Clock clock
  ) {
    this.furtherInformationRequestRepository = furtherInformationRequestRepository;
    this.caseEventService = caseEventService;
    this.requestUpdateEmailService = requestUpdateEmailService;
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

  public boolean hasOpenRequest(UUID applicationId) {
    return furtherInformationRequestRepository.existsByApplicationIdAndStatus(
        applicationId,
        FurtherInformationRequestStatus.OPEN
    );
  }
}
