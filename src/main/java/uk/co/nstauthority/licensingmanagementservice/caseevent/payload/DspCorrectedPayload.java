package uk.co.nstauthority.licensingmanagementservice.caseevent.payload;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record DspCorrectedPayload(
    List<UUID> replacedFileIds,
    List<UUID> correctedFileIds
) implements ScheduleWorkProgrammeCaseEventPayload {

  public static final String REPLACED_DSP_KEY = "Replaced DSP";
  public static final String CORRECTED_DSP_KEY = "Corrected DSP";

  public DspCorrectedPayload {
    replacedFileIds = replacedFileIds == null ? List.of() : replacedFileIds;
    correctedFileIds = correctedFileIds == null ? List.of() : correctedFileIds;
  }

  @Override
  public Map<String, List<UUID>> fileIdsByLabel() {
    var fileIdsByLabel = new LinkedHashMap<String, List<UUID>>();
    fileIdsByLabel.put(REPLACED_DSP_KEY, replacedFileIds);
    fileIdsByLabel.put(CORRECTED_DSP_KEY, correctedFileIds);
    return fileIdsByLabel;
  }
}
