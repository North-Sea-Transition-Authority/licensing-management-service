package uk.co.nstauthority.licensingmanagementservice.caseevent.payload;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import uk.co.nstauthority.licensingmanagementservice.formatting.DateFormatUtil;

public record FurtherInformationRequestedPayload(
    LocalDate requestDeadlineDate,
    String requestReason
) implements CommonCaseEventPayload {

  public static final String REQUEST_DEADLINE_KEY = "Request deadline";
  public static final String REQUEST_REASON_KEY = "Request reason";

  @Override
  public Map<String, String> details(CaseEventDisplayContext context) {
    var details = new LinkedHashMap<String, String>();
    details.put(REQUEST_DEADLINE_KEY, DateFormatUtil.convertToDisplayText(requestDeadlineDate));
    details.put(REQUEST_REASON_KEY, requestReason);
    return details;
  }
}
