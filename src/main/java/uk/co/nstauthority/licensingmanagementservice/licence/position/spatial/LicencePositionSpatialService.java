package uk.co.nstauthority.licensingmanagementservice.licence.position.spatial;

import static uk.co.nstauthority.licensingmanagementservice.licence.position.feature.LicenceBlockFeatureUtil.BLOCK_ORDER;

import jakarta.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import uk.co.fivium.gisframework.feature.Feature;
import uk.co.fivium.gisframework.feature.FeatureService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrection;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaDetails;
import uk.co.nstauthority.licensingmanagementservice.licence.position.ChronologicalPositionService;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.util.LicencePositionStateResolver;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.ChronologicalPosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.LicencePositionState;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.PositionChange;
import uk.co.nstauthority.licensingmanagementservice.licence.position.feature.LicenceBlockFeatureUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayload;

@Service
public class LicencePositionSpatialService {

  private final ChronologicalPositionService chronologicalPositionService;
  private final FeatureService featureService;

  public LicencePositionSpatialService(
      ChronologicalPositionService chronologicalPositionService,
      FeatureService featureService
  ) {
    this.chronologicalPositionService = chronologicalPositionService;
    this.featureService = featureService;
  }

  public List<Feature> getBlockFeaturesGoingIntoChange(
      LicenceCorrection licenceCorrection,
      LicencePosition licencePosition,
      @Nullable String changeId
  ) {
    return getBlockFeaturesGoingIntoChange(licenceCorrection, licencePosition.getId(), changeId);
  }

  public List<Feature> getBlockFeaturesGoingIntoChange(
      LicencePositionStagedPayload licencePositionStagedPayload,
      @Nullable String changeId
  ) {
    return getBlockFeaturesGoingIntoChange(
        licencePositionStagedPayload.getLicenceCorrection(),
        licencePositionStagedPayload.getPositionId(),
        changeId
    );
  }

  public List<Feature> getBlockFeaturesGoingIntoChange(
      LicenceCorrection licenceCorrection,
      UUID licencePositionId,
      @Nullable String changeId
  ) {
    return toBlockFeatures(
        getStateGoingIntoChange(licenceCorrection, licencePositionId, changeId).blockFeatureIds()
    );
  }

  public List<SubareaDetails> getSubareasGoingIntoChange(
      LicencePositionStagedPayload licencePositionStagedPayload,
      UUID blockFeatureId,
      @Nullable String changeId
  ) {
    return getSubareasGoingIntoChange(
        licencePositionStagedPayload.getLicenceCorrection(),
        licencePositionStagedPayload.getPositionId(),
        blockFeatureId,
        changeId
    );
  }

  /**
   * The subareas dividing up a block going into a change. A block kept in part by a partial surrender hands its
   * subareas on to the features it was cut back to, each taking the subareas that lie on it.
   */
  public List<SubareaDetails> getSubareasGoingIntoChange(
      LicenceCorrection licenceCorrection,
      UUID licencePositionId,
      UUID blockFeatureId,
      @Nullable String changeId
  ) {
    return getStateGoingIntoChange(licenceCorrection, licencePositionId, changeId).subareasOf(blockFeatureId);
  }

  public List<BlockSubareas> getBlockSubareasGoingIntoChange(
      LicenceCorrection licenceCorrection,
      UUID licencePositionId,
      @Nullable String changeId
  ) {
    var state = getStateGoingIntoChange(licenceCorrection, licencePositionId, changeId);

    return toBlockFeatures(state.blockFeatureIds())
        .stream()
        .map(block -> new BlockSubareas(block, state.subareasOf(block.getId())))
        .toList();
  }

  public LicencePositionState getStateGoingIntoChange(
      LicencePositionStagedPayload licencePositionStagedPayload,
      @Nullable String changeId
  ) {
    return getStateGoingIntoChange(
        licencePositionStagedPayload.getLicenceCorrection(),
        licencePositionStagedPayload.getPositionId(),
        changeId
    );
  }

  public LicencePositionState getStateGoingIntoChange(
      LicenceCorrection licenceCorrection,
      UUID licencePositionId,
      @Nullable String changeId
  ) {
    return applyChanges(getChangesGoingIntoChange(
        chronologicalPositionService.getCorrectedChronologicalPositions(licenceCorrection, licencePositionId),
        licencePositionId,
        changeId
    ));
  }

  public LicencePositionState getExecutedStateGoingIntoChange(LicencePosition licencePosition, String changeId) {
    return applyChanges(getChangesGoingIntoChange(
        chronologicalPositionService.getLiveChronologicalPositions(licencePosition.getLicence()),
        licencePosition.getId(),
        changeId
    ));
  }

  private static LicencePositionState applyChanges(List<PositionChange> changes) {
    var state = LicencePositionState.EMPTY;
    for (var change : changes) {
      state = LicencePositionStateResolver.applyChange(state, change);
    }
    return state;
  }

  /**
   * The state at the end of the position as if the given change had never been made, in either its live or staged form.
   */
  public LicencePositionState getStateAtEndOfPositionWithoutChange(
      LicencePositionStagedPayload licencePositionStagedPayload,
      String changeId
  ) {
    return getStateAtEndOfPositionWithoutChange(
        licencePositionStagedPayload.getLicenceCorrection(),
        licencePositionStagedPayload.getPositionId(),
        changeId
    );
  }

  public LicencePositionState getStateAtEndOfPositionWithoutChange(
      LicenceCorrection licenceCorrection,
      UUID licencePositionId,
      String changeId
  ) {
    var state = LicencePositionState.EMPTY;

    var changes = getChangesGoingIntoChange(
        chronologicalPositionService.getCorrectedChronologicalPositions(licenceCorrection, licencePositionId),
        licencePositionId,
        null
    );
    for (var change : changes) {
      if (!changeId.equals(change.changeId())) {
        state = LicencePositionStateResolver.applyChange(state, change);
      }
    }

    return state;
  }

  private List<Feature> toBlockFeatures(Set<UUID> featureIds) {
    if (featureIds.isEmpty()) {
      return List.of();
    }

    return featureService.getFeaturesByIds(featureIds)
        .stream()
        .filter(LicenceBlockFeatureUtil::isLicenceBlock)
        .sorted(BLOCK_ORDER)
        .toList();
  }

  private static List<PositionChange> getChangesGoingIntoChange(
      List<ChronologicalPosition> chronologicalPositions,
      UUID positionId,
      @Nullable String changeId
  ) {
    var changes = new ArrayList<PositionChange>();

    for (var chronologicalPosition : chronologicalPositions) {
      if (chronologicalPosition.id().equals(positionId)) {
        changes.addAll(getChangesBefore(chronologicalPosition.changes(), changeId));
        return changes;
      }

      changes.addAll(getChangesBefore(chronologicalPosition.changes(), null));
    }

    return changes;
  }

  private static List<PositionChange> getChangesBefore(
      List<PositionChange> changes,
      @Nullable String stopBeforeChangeId
  ) {
    return changes.stream()
        .takeWhile(change -> !Objects.equals(change.changeId(), stopBeforeChangeId))
        .toList();
  }
}
