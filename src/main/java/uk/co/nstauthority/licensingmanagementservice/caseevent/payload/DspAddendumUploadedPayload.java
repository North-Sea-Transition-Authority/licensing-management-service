package uk.co.nstauthority.licensingmanagementservice.caseevent.payload;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record DspAddendumUploadedPayload(List<UUID> fileIds) implements ScheduleWorkProgrammeCaseEventPayload {

  public static final String DSP_ADDENDUM_KEY = "DSP addendum";

  public DspAddendumUploadedPayload {
    fileIds = fileIds == null ? List.of() : fileIds;
  }

  @Override
  public Map<String, List<UUID>> fileIdsByLabel() {
    var fileIdsByLabel = new LinkedHashMap<String, List<UUID>>();
    fileIdsByLabel.put(DSP_ADDENDUM_KEY, fileIds);
    return fileIdsByLabel;
  }
}
