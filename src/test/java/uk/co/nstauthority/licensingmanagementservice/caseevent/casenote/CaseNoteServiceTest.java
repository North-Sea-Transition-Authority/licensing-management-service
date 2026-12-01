package uk.co.nstauthority.licensingmanagementservice.caseevent.casenote;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.fivium.fileuploadlibrary.fds.UploadedFileForm;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventService;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventTestUtil;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventType;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.CaseNotePayload;
import uk.co.nstauthority.licensingmanagementservice.file.ApplicationFileService;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplication;

@ExtendWith(MockitoExtension.class)
class CaseNoteServiceTest {

  private static final UUID CASE_EVENT_ID = UUID.randomUUID();

  @Mock
  private CaseEventService caseEventService;

  @Mock
  private ApplicationFileService applicationFileService;

  @InjectMocks
  private CaseNoteService caseNoteService;

  @Test
  void addCaseNote() {
    var application = new ScheduleWorkProgrammeApplication();
    application.setId(UUID.randomUUID());

    var uploadedFile = new UploadedFileForm();
    uploadedFile.setFileId(UUID.randomUUID());
    uploadedFile.setFileDescription("Map of the licence area");

    var form = new CaseNoteForm();
    form.setNoteText("Chased the operator for the missing map");
    form.setDocuments(List.of(uploadedFile));

    var caseEvent = CaseEventTestUtil.withId(CASE_EVENT_ID);
    when(caseEventService.recordCaseEvent(
        CaseEventType.CASE_NOTE_ADDED,
        application,
        new CaseNotePayload("Chased the operator for the missing map", List.of(uploadedFile.getFileId()))
    )).thenReturn(caseEvent);

    var result = caseNoteService.addCaseNote(application, form);

    assertThat(result).isSameAs(caseEvent);
    verify(applicationFileService).saveDocuments(CaseNoteFileUsage.fromCaseEventId(CASE_EVENT_ID), List.of(uploadedFile));
  }
}
