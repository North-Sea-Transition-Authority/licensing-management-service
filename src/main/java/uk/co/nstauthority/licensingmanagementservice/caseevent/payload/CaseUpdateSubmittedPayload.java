package uk.co.nstauthority.licensingmanagementservice.caseevent.payload;

import java.util.LinkedHashMap;
import java.util.Map;

public record CaseUpdateSubmittedPayload(Integer versionNumber) implements CommonCaseEventPayload {

  public static final String VERSION_KEY = "Version";

  @Override
  public Map<String, String> details(CaseEventDisplayContext context) {
    var details = new LinkedHashMap<String, String>();
    details.put(VERSION_KEY, String.valueOf(versionNumber));
    return details;
  }
}
