package uk.co.nstauthority.licensingmanagementservice.caseevent.casenote;

import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;
import uk.co.fivium.fileuploadlibrary.fds.UploadedFileForm;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEvent;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventService;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventType;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.CaseNotePayload;
import uk.co.nstauthority.licensingmanagementservice.file.ApplicationFileService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.Application;

@Service
public class CaseNoteService {

  private final CaseEventService caseEventService;
  private final ApplicationFileService applicationFileService;

  public CaseNoteService(
      CaseEventService caseEventService,
      ApplicationFileService applicationFileService
  ) {
    this.caseEventService = caseEventService;
    this.applicationFileService = applicationFileService;
  }

  @Transactional
  public CaseEvent addCaseNote(Application application, CaseNoteForm form) {
    var fileIds = form.getDocuments().stream()
        .map(UploadedFileForm::getFileId)
        .toList();

    var caseEvent = caseEventService.recordCaseEvent(
        CaseEventType.CASE_NOTE_ADDED,
        application,
        new CaseNotePayload(form.getNoteText(), fileIds)
    );

    applicationFileService.saveDocuments(CaseNoteFileUsage.fromCaseEventId(caseEvent.getId()), form.getDocuments());
    return caseEvent;
  }
}
