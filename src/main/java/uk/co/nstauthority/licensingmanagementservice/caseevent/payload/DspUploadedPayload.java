package uk.co.nstauthority.licensingmanagementservice.caseevent.payload;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record DspUploadedPayload(List<UUID> fileIds) implements ScheduleWorkProgrammeCaseEventPayload {

  public static final String DSP_KEY = "DSP";

  public DspUploadedPayload {
    fileIds = fileIds == null ? List.of() : fileIds;
  }

  @Override
  public Map<String, List<UUID>> fileIdsByLabel() {
    var fileIdsByLabel = new LinkedHashMap<String, List<UUID>>();
    fileIdsByLabel.put(DSP_KEY, fileIds);
    return fileIdsByLabel;
  }
}
