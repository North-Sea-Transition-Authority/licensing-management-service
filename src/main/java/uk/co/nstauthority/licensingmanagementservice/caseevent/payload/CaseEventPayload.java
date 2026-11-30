package uk.co.nstauthority.licensingmanagementservice.caseevent.payload;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Payloads are stored as JSON, so methods here must not be named like getters (get/is prefix)
 * or Jackson will write their results into the stored payload.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
    @JsonSubTypes.Type(value = CommonCaseEventPayload.class),
    @JsonSubTypes.Type(value = ScheduleWorkProgrammeCaseEventPayload.class)
})
public sealed interface CaseEventPayload permits
    CommonCaseEventPayload,
    ScheduleWorkProgrammeCaseEventPayload {

  default Map<String, String> details(CaseEventDisplayContext context) {
    return new LinkedHashMap<>();
  }

  default Map<String, List<UUID>> fileIdsByLabel() {
    return new LinkedHashMap<>();
  }

  default List<Long> referencedWuaIds() {
    return List.of();
  }
}
