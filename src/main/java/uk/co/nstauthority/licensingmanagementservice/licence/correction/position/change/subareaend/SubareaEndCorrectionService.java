package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareaend;

import static uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaEndOperation.subareaEndOperation;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uk.co.fivium.gisframework.feature.Feature;
import uk.co.fivium.gisframework.feature.FeatureService;
import uk.co.nstauthority.licensingmanagementservice.exception.LmsEntityNotFoundException;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrection;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionPosition;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionStagedPayloadService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.AddPositionChangeType;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.SubareaOption;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaEndOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChange;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.util.LicencePositionChangeOperationUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.LicencePositionState;
import uk.co.nstauthority.licensingmanagementservice.licence.position.spatial.LicencePositionSpatialService;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadService;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.LicencePositionPayload;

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
    List<List<SubareaEndOperation>> operationsPerChange = List.of(List.of(subareaEndOperation(option)));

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

  SubareaEndOperation getAddedSubareaEnd(
      CorrectionPosition correctionPosition,
      String changeId
  ) {
    var stagedChange = licencePositionStagedPayloadService
        .getStagedChangeOrThrow(getPositionStagedPayloadOrThrow(correctionPosition), changeId);

    return licencePositionStagedPayloadService.findStagedChangeOperation(stagedChange, SubareaEndOperation.class)
        .orElseThrow(() -> new LmsEntityNotFoundException("subarea end change", changeId));
  }

  @Transactional
  public void correctAddedSubareaEnd(
      CorrectionPosition correctionPosition,
      String changeId,
      SubareaOption option
  ) {
    var positionStagedPayload = getPositionStagedPayloadOrThrow(correctionPosition);
    var stagedChange = licencePositionStagedPayloadService.getStagedChangeOrThrow(positionStagedPayload, changeId);
    if (!LicencePositionChangeOperationUtil.containsOperation(stagedChange, SubareaEndOperation.class)) {
      throw new LmsEntityNotFoundException("subarea end change", changeId);
    }

    var payload = positionStagedPayload.getPayload();
    var changes = payload.changes().stream()
        .map(change -> stagedChange.equals(change)
            ? LicencePositionChangeOperationUtil.rebuildKeepingChangeId(change, subareaEndOperation(option))
            : change)
        .toList();

    positionStagedPayload.setPayload(LicencePositionPayload.withChanges(payload, changes));
    licencePositionStagedPayloadService.save(positionStagedPayload);
  }

  SubareaEndOperation getCorrectedSubareaEnd(
      LicenceCorrection correction,
      LicencePosition licencePosition,
      LicencePositionChange liveChange
  ) {
    var liveChangeId = liveChange.getId().toString();

    return correctionStagedPayloadService.findUpdatePositionStagedPayload(correction, licencePosition)
        .flatMap(positionStagedPayload -> licencePositionStagedPayloadService.findStagedChange(
            positionStagedPayload,
            liveChangeId
        ))
        .flatMap(stagedChange -> licencePositionStagedPayloadService.findStagedChangeOperation(
            stagedChange,
            SubareaEndOperation.class
        ))
        .or(() -> LicencePositionChangeOperationUtil.findOperation(liveChange, SubareaEndOperation.class))
        .orElseThrow(() -> new LmsEntityNotFoundException("subarea end change", liveChangeId));
  }

  @Transactional
  public void correctLiveSubareaEnd(
      LicenceCorrection correction,
      LicencePosition licencePosition,
      String liveChangeId,
      SubareaOption option
  ) {
    var positionStagedPayload = correctionStagedPayloadService.getOrBuildUpdatePositionStagedPayload(correction, licencePosition);
    var payload = positionStagedPayload.getPayload();
    var changes = LicencePositionChangeOperationUtil.upsertUpdateChangeById(
        payload.changes(),
        liveChangeId,
        subareaEndOperation(option)
    );

    positionStagedPayload.setPayload(LicencePositionPayload.withChanges(payload, changes));
    licencePositionStagedPayloadService.save(positionStagedPayload);
  }

  List<SubareaOption> getRelinquishedSubareas(CorrectionPosition correctionPosition) {
    return toSubareaOptions(licencePositionSpatialService.getStateGoingIntoChange(
        correctionPosition.correction(),
        correctionPosition.positionId(),
        null
    ));
  }

  List<SubareaOption> getRelinquishedSubareasWithoutChange(
      CorrectionPosition correctionPosition,
      String changeId
  ) {
    return toSubareaOptions(licencePositionSpatialService.getStateAtEndOfPositionWithoutChange(
        correctionPosition.correction(),
        correctionPosition.positionId(),
        changeId
    ));
  }

  private List<SubareaOption> toSubareaOptions(LicencePositionState state) {
    var blockFeatureIdToRelinquishedSubareas = state.blockFeatureIdToRelinquishedSubareas();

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

  private LicencePositionStagedPayload getPositionStagedPayloadOrThrow(CorrectionPosition correctionPosition) {
    return correctionStagedPayloadService.findPositionStagedPayload(correctionPosition)
        .orElseThrow(() -> new LmsEntityNotFoundException(
            "No position staged payload for position %s".formatted(correctionPosition.positionId())
        ));
  }
}
