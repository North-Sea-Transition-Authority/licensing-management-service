package uk.co.nstauthority.licensingmanagementservice.caseevent.payload;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

public record CaseAllocationPayload(Long allocatedToWuaId) implements CommonCaseEventPayload {

  public static final String ALLOCATED_TO_KEY = "Allocated to";

  @Override
  public Map<String, String> details(CaseEventDisplayContext context) {
    var details = new LinkedHashMap<String, String>();
    details.put(ALLOCATED_TO_KEY, context.userDisplayText(allocatedToWuaId));
    return details;
  }

  @Override
  public List<Long> referencedWuaIds() {
    return Stream.ofNullable(allocatedToWuaId).toList();
  }
}
