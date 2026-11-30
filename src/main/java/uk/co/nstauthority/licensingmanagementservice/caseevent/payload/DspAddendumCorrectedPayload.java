package uk.co.nstauthority.licensingmanagementservice.caseevent.payload;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record DspAddendumCorrectedPayload(
    List<UUID> replacedFileIds,
    List<UUID> correctedFileIds
) implements ScheduleWorkProgrammeCaseEventPayload {

  public static final String REPLACED_DSP_ADDENDUM_KEY = "Replaced DSP addendum";
  public static final String CORRECTED_DSP_ADDENDUM_KEY = "Corrected DSP addendum";

  public DspAddendumCorrectedPayload {
    replacedFileIds = replacedFileIds == null ? List.of() : replacedFileIds;
    correctedFileIds = correctedFileIds == null ? List.of() : correctedFileIds;
  }

  @Override
  public Map<String, List<UUID>> fileIdsByLabel() {
    var fileIdsByLabel = new LinkedHashMap<String, List<UUID>>();
    fileIdsByLabel.put(REPLACED_DSP_ADDENDUM_KEY, replacedFileIds);
    fileIdsByLabel.put(CORRECTED_DSP_ADDENDUM_KEY, correctedFileIds);
    return fileIdsByLabel;
  }
}
