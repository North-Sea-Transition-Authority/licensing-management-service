package uk.co.nstauthority.licensingmanagementservice.caseevent.payload;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record FurtherInformationSubmittedPayload(String responseText, List<UUID> fileIds)
    implements CommonCaseEventPayload {

  public static final String RESPONSE_DETAILS_KEY = "Response details";
  public static final String SUPPORTING_DOCUMENTS_KEY = "Supporting documents";

  public FurtherInformationSubmittedPayload {
    fileIds = fileIds == null ? List.of() : fileIds;
  }

  @Override
  public Map<String, String> details(CaseEventDisplayContext context) {
    var details = new LinkedHashMap<String, String>();
    details.put(RESPONSE_DETAILS_KEY, responseText);
    return details;
  }

  @Override
  public Map<String, List<UUID>> fileIdsByLabel() {
    var fileIdsByLabel = new LinkedHashMap<String, List<UUID>>();
    fileIdsByLabel.put(SUPPORTING_DOCUMENTS_KEY, fileIds);
    return fileIdsByLabel;
  }
}
