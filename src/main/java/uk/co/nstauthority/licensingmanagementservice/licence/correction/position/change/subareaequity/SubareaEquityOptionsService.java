package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareaequity;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrection;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionPosition;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.SubareaOption;
import uk.co.nstauthority.licensingmanagementservice.licence.position.spatial.LicencePositionSpatialService;

@Service
public class SubareaEquityOptionsService {

  private final LicencePositionSpatialService licencePositionSpatialService;

  public SubareaEquityOptionsService(LicencePositionSpatialService licencePositionSpatialService) {
    this.licencePositionSpatialService = licencePositionSpatialService;
  }

  public Map<String, String> getSubareaOptions(CorrectionPosition correctionPosition) {
    return SubareaOption.toOptionMap(getOptions(correctionPosition.correction(), correctionPosition.positionId()));
  }

  public SubareaOption getSubareaOptionOrThrow(CorrectionPosition correctionPosition, String subareaKey) {
    return SubareaOption.findOrThrow(getOptions(correctionPosition.correction(), correctionPosition.positionId()), subareaKey);
  }

  private List<SubareaOption> getOptions(LicenceCorrection correction, UUID licencePositionId) {
    return licencePositionSpatialService.getBlockSubareasGoingIntoChange(correction, licencePositionId, null)
        .stream()
        .flatMap(blockSubareas -> blockSubareas.subareas()
            .stream()
            .map(subarea -> new SubareaOption(blockSubareas.block(), subarea)))
        .toList();
  }
}