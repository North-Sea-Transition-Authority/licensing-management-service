package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareaend;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uk.co.fivium.gisframework.feature.Feature;
import uk.co.fivium.gisframework.feature.FeatureService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrection;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionPosition;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionStagedPayloadService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.AddPositionChangeType;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.SubareaOption;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenceOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaEndOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.spatial.LicencePositionSpatialService;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadService;

@Service
public class SubareaEndCorrectionService {

  private final LicencePositionSpatialService licencePositionSpatialService;
  private final CorrectionStagedPayloadService correctionStagedPayloadService;
  private final LicencePositionStagedPayloadService licencePositionStagedPayloadService;
  private final FeatureService featureService;

  SubareaEndCorrectionService(
      LicencePositionSpatialService licencePositionSpatialService,
      CorrectionStagedPayloadService correctionStagedPayloadService,
      LicencePositionStagedPayloadService licencePositionStagedPayloadService,
      FeatureService featureService
  ) {
    this.licencePositionSpatialService = licencePositionSpatialService;
    this.correctionStagedPayloadService = correctionStagedPayloadService;
    this.licencePositionStagedPayloadService = licencePositionStagedPayloadService;
    this.featureService = featureService;
  }

  public boolean hasRelinquishedSubareas(CorrectionPosition correctionPosition) {
    if (!AddPositionChangeType.SUBAREA_END.isAvailableForCorrection(correctionPosition.correction().getLicence().getType())) {
      return false;
    }
    return !getRelinquishedSubareas(correctionPosition).isEmpty();
  }

  /**
   * Stages a new subarea end change on the position, ending the relinquished subarea.
   */
  @Transactional
  public void commitSubareaEnd(
      CorrectionPosition correctionPosition,
      SubareaOption option
  ) {
    List<List<SubareaEndOperation>> operationsPerChange = List.of(List.of(
        LicenceOperation.newSubareaEndOperation()
            .withBlockFeatureId(option.feature().getId())
            .withEndedSubarea(option.subarea())
            .build()
    ));

    switch (correctionPosition) {
      case CorrectionPosition.Executed(LicenceCorrection correction, LicencePosition licencePosition) ->
          correctionStagedPayloadService.addChangesForExecutedPosition(
              correction,
              licencePosition,
              correctionStagedPayloadService.getOrBuildUpdatePositionStagedPayload(correction, licencePosition),
              operationsPerChange
          );
      case CorrectionPosition.Staged(LicencePositionStagedPayload licencePositionStagedPayload) ->
          licencePositionStagedPayloadService.addChanges(licencePositionStagedPayload, operationsPerChange);
    }
  }

  /**
   * The subareas relinquished by a partial surrender that are still not ended at the end of the position.
   */
  List<SubareaOption> getRelinquishedSubareas(CorrectionPosition correctionPosition) {
    var blockFeatureIdToRelinquishedSubareas = licencePositionSpatialService
        .getStateGoingIntoChange(correctionPosition.correction(), correctionPosition.positionId(), null)
        .blockFeatureIdToRelinquishedSubareas();

    if (blockFeatureIdToRelinquishedSubareas.isEmpty()) {
      return List.of();
    }

    var blockFeatureIdToFeature = featureService.getFeaturesByIds(blockFeatureIdToRelinquishedSubareas.keySet()).stream()
        .collect(Collectors.toMap(Feature::getId, Function.identity()));

    return blockFeatureIdToRelinquishedSubareas.entrySet().stream()
        .filter(blockAndSubareas -> blockFeatureIdToFeature.containsKey(blockAndSubareas.getKey()))
        .flatMap(blockAndSubareas -> blockAndSubareas.getValue().stream()
            .map(subarea -> new SubareaOption(blockFeatureIdToFeature.get(blockAndSubareas.getKey()), subarea)))
        .toList();
  }
}
