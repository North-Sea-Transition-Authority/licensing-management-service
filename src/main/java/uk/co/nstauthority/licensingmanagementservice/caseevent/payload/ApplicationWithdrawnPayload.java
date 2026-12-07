package uk.co.nstauthority.licensingmanagementservice.caseevent.payload;

import java.util.LinkedHashMap;
import java.util.Map;

public record ApplicationWithdrawnPayload(String withdrawalReason) implements CommonCaseEventPayload {

  public static final String WITHDRAWAL_REASON_KEY = "Withdrawal reason";

  @Override
  public Map<String, String> details(CaseEventDisplayContext context) {
    var details = new LinkedHashMap<String, String>();
    details.put(WITHDRAWAL_REASON_KEY, withdrawalReason);
    return details;
  }
}
