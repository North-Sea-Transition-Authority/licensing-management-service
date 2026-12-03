package uk.co.nstauthority.licensingmanagementservice.licence.application.requestupdate;

import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventService;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventType;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.CaseUpdateRequestPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeHandler;
import uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation.FurtherInformationRequestService;

@Service
public class RequestUpdateService {

  private final CaseEventService caseEventService;
  private final RequestUpdateEmailService updateRequestedEmailService;
  private final FurtherInformationRequestService furtherInformationRequestService;

  public RequestUpdateService(
      CaseEventService caseEventService,
      RequestUpdateEmailService updateRequestedEmailService,
      FurtherInformationRequestService furtherInformationRequestService
  ) {
    this.caseEventService = caseEventService;
    this.updateRequestedEmailService = updateRequestedEmailService;
    this.furtherInformationRequestService = furtherInformationRequestService;
  }

  @Transactional
  public void requestUpdate(
      ApplicationTypeHandler handler,
      ApplicationDetail applicationDetail,
      RequestUpdateForm form,
      ServiceUserDetail user
  ) {
    if (form.getRequestType() == UpdateRequestType.FURTHER_INFORMATION_REQUEST) {
      furtherInformationRequestService.createRequest(applicationDetail, form);
      return;
    }

    var newDetail = handler.createUpdateVersion(
        applicationDetail,
        user,
        form.getUpdateDeadlineDate().getAsLocalDate().orElse(null),
        form.getUpdateReason()
    );

    caseEventService.recordCaseEvent(
        CaseEventType.APPLICATION_UPDATE_REQUESTED,
        applicationDetail.getApplication(),
        new CaseUpdateRequestPayload(newDetail.getUpdateDeadlineDate(), newDetail.getUpdateReason())
    );

    updateRequestedEmailService.sendUpdateRequestedEmails(newDetail);
  }
}
