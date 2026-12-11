package uk.co.nstauthority.licensingmanagementservice.licence.operation;

import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.LicencePositionState;
import uk.co.nstauthority.licensingmanagementservice.licence.position.feature.FeatureSummary;

public interface SubareaEquityOperation extends VisibleLicenceOperation, GeospatialLicenceOperation {

  UUID blockFeatureId();

  SubareaDetails subarea();

  @Override
  default Set<UUID> featureIds() {
    return Set.of(blockFeatureId());
  }

  @Override
  default boolean doInputsMatchPreviousStateOutputs(LicencePositionState licencePositionState) {
    return licencePositionState.hasFeatures(Collections.singleton(blockFeatureId()), Collections.singleton(subarea()));
  }

  default String subareaKey() {
    return subarea().keyForBlockFeatureId(blockFeatureId());
  }

  default String subareaLabel(Map<UUID, FeatureSummary> featuresById) {
    return subarea().labelForBlockName(
        Optional.ofNullable(featuresById.get(blockFeatureId())).map(FeatureSummary::name).orElse(null));
  }

  default String shortSubareaLabel(Map<UUID, FeatureSummary> featuresById) {
    return subarea().shortLabelForBlockName(
        Optional.ofNullable(featuresById.get(blockFeatureId())).map(FeatureSummary::name).orElse(null));
  }
}
