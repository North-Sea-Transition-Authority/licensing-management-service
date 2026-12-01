package uk.co.nstauthority.licensingmanagementservice.caseevent.casenote;

import java.util.UUID;
import uk.co.nstauthority.licensingmanagementservice.file.ApplicationFileUsage;
import uk.co.nstauthority.licensingmanagementservice.file.FileUsageType;

public record CaseNoteFileUsage(
    String usageId,
    String usageType,
    String documentType
) implements ApplicationFileUsage {

  public static CaseNoteFileUsage fromCaseEventId(UUID caseEventId) {
    return new CaseNoteFileUsage(
        caseEventId.toString(),
        FileUsageType.CASE_NOTE_DOCUMENT.getUsageType(),
        "case-note-document"
    );
  }
}
