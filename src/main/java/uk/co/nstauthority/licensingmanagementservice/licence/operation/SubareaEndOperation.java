package uk.co.nstauthority.licensingmanagementservice.licence.operation;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.validation.PositionValidationContext;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.validation.PositionValidationError;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.LicencePositionState;

/**
 * A subarea leaving a block the licence keeps.
 *
 * @param blockFeatureId the block the subarea sat on
 * @param endedSubarea the subarea ended
 */
public record SubareaEndOperation(
    UUID id,
    UUID blockFeatureId,
    SubareaDetails endedSubarea
) implements HiddenLicenceOperation, GeospatialLicenceOperation {

  public SubareaEndOperation {
    Objects.requireNonNull(id, "id must not be null");
    Objects.requireNonNull(blockFeatureId, "blockFeatureId must not be null");
    Objects.requireNonNull(endedSubarea, "endedSubarea must not be null");
  }

  public SubareaEndOperation(UUID blockFeatureId, SubareaDetails endedSubarea) {
    this(UUID.randomUUID(), blockFeatureId, endedSubarea);
  }

  @Override
  public String type() {
    return SUBAREA_END;
  }

  @Override
  public String displayName() {
    return "Subarea ended";
  }

  @Override
  public PositionValidationError validate(PositionValidationContext positionValidationContext) {
    return null;
  }

  @Override
  public LicencePositionState applyState(LicencePositionState licencePositionState) {
    return licencePositionState
        .withoutSubareas(blockFeatureId, List.of(endedSubarea))
        .withoutRelinquishedSubarea(blockFeatureId, endedSubarea);
  }

  @Override
  public Set<UUID> featureIds() {
    return Stream.concat(Stream.of(blockFeatureId), SubareaDetails.featureIds(List.of(endedSubarea)).stream())
        .collect(Collectors.toSet());
  }

  @Override
  public boolean doInputsMatchPreviousStateOutputs(LicencePositionState licencePositionState) {
    return licencePositionState.hasSubareaOnBlock(blockFeatureId, endedSubarea);
  }

  public static class Builder {

    private UUID blockFeatureId;
    private SubareaDetails endedSubarea;

    public Builder withBlockFeatureId(UUID blockFeatureId) {
      this.blockFeatureId = blockFeatureId;
      return this;
    }

    public Builder withEndedSubarea(SubareaDetails endedSubarea) {
      this.endedSubarea = endedSubarea;
      return this;
    }

    public SubareaEndOperation build() {
      return new SubareaEndOperation(blockFeatureId, endedSubarea);
    }
  }
}
