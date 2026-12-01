package uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation;

import jakarta.transaction.Transactional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.application.requestupdate.RequestUpdateEmailService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.requestupdate.RequestUpdateForm;

@Service
public class FurtherInformationRequestService {

  private final FurtherInformationRequestRepository furtherInformationRequestRepository;
  private final RequestUpdateEmailService requestUpdateEmailService;

  FurtherInformationRequestService(
      FurtherInformationRequestRepository furtherInformationRequestRepository,
      RequestUpdateEmailService requestUpdateEmailService
  ) {
    this.furtherInformationRequestRepository = furtherInformationRequestRepository;
    this.requestUpdateEmailService = requestUpdateEmailService;
  }

  @Transactional
  public FurtherInformationRequest createRequest(ApplicationDetail applicationDetail, RequestUpdateForm form) {
    var request = new FurtherInformationRequest();
    request.setApplicationId(applicationDetail.getApplication().getId());
    request.setStatus(FurtherInformationRequestStatus.OPEN);
    form.getUpdateDeadlineDate().getAsLocalDate().ifPresent(request::setDeadlineDate);
    request.setRequestReason(form.getUpdateReason());

    var savedRequest = furtherInformationRequestRepository.save(request);

    requestUpdateEmailService.sendFurtherInformationRequestedEmails(applicationDetail, savedRequest);

    return savedRequest;
  }

  public boolean hasOpenRequest(UUID applicationId) {
    return furtherInformationRequestRepository.existsByApplicationIdAndStatus(
        applicationId,
        FurtherInformationRequestStatus.OPEN
    );
  }
}
