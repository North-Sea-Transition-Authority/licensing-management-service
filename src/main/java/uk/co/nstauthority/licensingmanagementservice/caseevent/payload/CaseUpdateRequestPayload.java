package uk.co.nstauthority.licensingmanagementservice.caseevent.payload;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import uk.co.nstauthority.licensingmanagementservice.formatting.DateFormatUtil;

public record CaseUpdateRequestPayload(
    LocalDate updateDeadlineDate,
    String updateReason
) implements CommonCaseEventPayload {

  public static final String UPDATE_DEADLINE_KEY = "Update deadline";
  public static final String UPDATE_REASON_KEY = "Update reason";

  @Override
  public Map<String, String> details(CaseEventDisplayContext context) {
    var details = new LinkedHashMap<String, String>();
    details.put(UPDATE_DEADLINE_KEY, DateFormatUtil.convertToDisplayText(updateDeadlineDate));
    details.put(UPDATE_REASON_KEY, updateReason);
    return details;
  }
}
