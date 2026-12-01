package uk.co.nstauthority.licensingmanagementservice.caseevent.payload;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record CaseNotePayload(String noteText, List<UUID> fileIds) implements CommonCaseEventPayload {

  public static final String CASE_NOTE_KEY = "Case note";
  public static final String CASE_NOTE_FILES_KEY = "Files";

  public CaseNotePayload {
    fileIds = fileIds == null ? List.of() : fileIds;
  }

  @Override
  public Map<String, String> details(CaseEventDisplayContext context) {
    var details = new LinkedHashMap<String, String>();
    details.put(CASE_NOTE_KEY, noteText);
    return details;
  }

  @Override
  public Map<String, List<UUID>> fileIdsByLabel() {
    var fileIdsByLabel = new LinkedHashMap<String, List<UUID>>();
    fileIdsByLabel.put(CASE_NOTE_FILES_KEY, fileIds);
    return fileIdsByLabel;
  }
}
