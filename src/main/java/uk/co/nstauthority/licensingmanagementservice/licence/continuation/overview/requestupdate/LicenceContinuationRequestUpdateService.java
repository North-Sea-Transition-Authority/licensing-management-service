package uk.co.nstauthority.licensingmanagementservice.licence.continuation.overview.requestupdate;

import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventService;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventType;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.CaseUpdateRequestPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation.FurtherInformationRequestService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.requestupdate.RequestUpdateEmailService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.requestupdate.RequestUpdateForm;
import uk.co.nstauthority.licensingmanagementservice.licence.application.requestupdate.UpdateRequestType;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.LicenceContinuationApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.LicenceContinuationApplicationDetailDuplicationService;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.LicenceContinuationApplicationDetailRepository;

@Service
public class LicenceContinuationRequestUpdateService {

  private final LicenceContinuationApplicationDetailRepository detailRepository;
  private final LicenceContinuationApplicationDetailDuplicationService duplicationService;
  private final CaseEventService caseEventService;
  private final RequestUpdateEmailService updateRequestedEmailService;
  private final FurtherInformationRequestService furtherInformationRequestService;

  public LicenceContinuationRequestUpdateService(
      LicenceContinuationApplicationDetailRepository detailRepository,
      LicenceContinuationApplicationDetailDuplicationService duplicationService,
      CaseEventService caseEventService,
      RequestUpdateEmailService updateRequestedEmailService,
      FurtherInformationRequestService furtherInformationRequestService
  ) {
    this.detailRepository = detailRepository;
    this.duplicationService = duplicationService;
    this.caseEventService = caseEventService;
    this.updateRequestedEmailService = updateRequestedEmailService;
    this.furtherInformationRequestService = furtherInformationRequestService;
  }

  @Transactional
  public void requestUpdate(
      LicenceContinuationApplicationDetail applicationDetail,
      RequestUpdateForm form,
      ServiceUserDetail user
  ) {
    if (form.getRequestType() == UpdateRequestType.FURTHER_INFORMATION_REQUEST) {
      furtherInformationRequestService.createRequest(applicationDetail, form);
      return;
    }

    var newDetail = duplicationService
        .createNewDraftLicenceContinuationApplicationDetailVersion(applicationDetail, user);
    form.getUpdateDeadlineDate().getAsLocalDate().ifPresent(newDetail::setUpdateDeadlineDate);
    newDetail.setUpdateReason(form.getUpdateReason());
    detailRepository.save(newDetail);

    caseEventService.recordCaseEvent(
        CaseEventType.APPLICATION_UPDATE_REQUESTED,
        applicationDetail.getLicenceContinuationApplication(),
        new CaseUpdateRequestPayload(newDetail.getUpdateDeadlineDate(), newDetail.getUpdateReason())
    );

    updateRequestedEmailService.sendUpdateRequestedEmails(newDetail);
  }
}
