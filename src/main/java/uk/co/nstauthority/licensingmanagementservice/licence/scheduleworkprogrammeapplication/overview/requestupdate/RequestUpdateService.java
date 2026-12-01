package uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.requestupdate;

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
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailDuplicationService;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailRepository;

@Service
public class RequestUpdateService {

  private final ScheduleWorkProgrammeApplicationDetailRepository detailRepository;
  private final ScheduleWorkProgrammeApplicationDetailDuplicationService duplicationService;
  private final CaseEventService caseEventService;
  private final RequestUpdateEmailService updateRequestedEmailService;
  private final FurtherInformationRequestService furtherInformationRequestService;

  public RequestUpdateService(
      ScheduleWorkProgrammeApplicationDetailRepository detailRepository,
      ScheduleWorkProgrammeApplicationDetailDuplicationService duplicationService,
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
      ScheduleWorkProgrammeApplicationDetail applicationDetail,
      RequestUpdateForm form,
      ServiceUserDetail user
  ) {
    if (form.getRequestType() == UpdateRequestType.FURTHER_INFORMATION_REQUEST) {
      furtherInformationRequestService.createRequest(applicationDetail, form);
      return;
    }

    var newDetail = duplicationService
        .createNewDraftScheduleWorkProgrammeApplicationDetailVersion(applicationDetail, user);
    form.getUpdateDeadlineDate().getAsLocalDate().ifPresent(newDetail::setUpdateDeadlineDate);
    newDetail.setUpdateReason(form.getUpdateReason());
    detailRepository.save(newDetail);

    caseEventService.recordCaseEvent(
        CaseEventType.APPLICATION_UPDATE_REQUESTED,
        applicationDetail.getScheduleWorkProgrammeApplication(),
        new CaseUpdateRequestPayload(newDetail.getUpdateDeadlineDate(), newDetail.getUpdateReason())
    );

    updateRequestedEmailService.sendUpdateRequestedEmails(newDetail);
  }
}
