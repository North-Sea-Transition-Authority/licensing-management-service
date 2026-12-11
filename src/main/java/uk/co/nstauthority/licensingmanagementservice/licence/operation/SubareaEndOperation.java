package uk.co.nstauthority.licensingmanagementservice.licence.operation;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;
import static uk.co.nstauthority.licensingmanagementservice.licence.position.change.util.LicencePositionChangeUtil.UNKNOWN_BLOCK;

import jakarta.annotation.Nullable;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.SubareaOption;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.action.ChangeActionHandler;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareaend.LicencePositionSubareaEndController;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareaend.SubareaEndChangeActionHandler;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.validation.PositionValidationContext;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.validation.PositionValidationError;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChangeViewContext;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.LicencePositionState;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.PositionChange;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.ChangeViewUrls;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.LicencePositionChangeView;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.SubareaEndChangeView;
import uk.co.nstauthority.licensingmanagementservice.licence.position.feature.FeatureSummary;
import uk.co.nstauthority.licensingmanagementservice.licence.transaction.TransactionValidationScope;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

/**
 * A subarea leaving a block the licence keeps.
 *
 * @param blockFeatureId the block the subarea sat on
 * @param endedSubarea   the subarea ended
 */
public record SubareaEndOperation(
    UUID id,
    UUID blockFeatureId,
    SubareaDetails endedSubarea
) implements VisibleLicenceOperation, GeospatialLicenceOperation {

  public SubareaEndOperation {
    Objects.requireNonNull(id, "id must not be null");
    Objects.requireNonNull(blockFeatureId, "blockFeatureId must not be null");
    Objects.requireNonNull(endedSubarea, "endedSubarea must not be null");
  }

  public SubareaEndOperation(UUID blockFeatureId, SubareaDetails endedSubarea) {
    this(UUID.randomUUID(), blockFeatureId, endedSubarea);
  }

  public static SubareaEndOperation subareaEndOperation(SubareaOption option) {
    return LicenceOperation.newSubareaEndOperation()
        .withBlockFeatureId(option.feature().getId())
        .withEndedSubarea(option.subarea())
        .build();
  }

  @Override
  public String type() {
    return SUBAREA_END;
  }

  @Override
  public String displayName() {
    return "Subarea end change";
  }

  @Nullable
  @Override
  public Class<? extends ChangeActionHandler> changeActionHandlerType() {
    return SubareaEndChangeActionHandler.class;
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
  public LicencePositionChangeView getChangeView(
      PositionChange change,
      LicencePositionState previousState,
      @Nullable LocalDate currentPositionDate,
      LicencePositionChangeViewContext context,
      ChangeViewUrls urls
  ) {
    return new SubareaEndChangeView(
        Optional.ofNullable(context.featuresById().get(blockFeatureId))
            .map(FeatureSummary::name)
            .orElse(UNKNOWN_BLOCK),
        endedSubarea.featureAndAttributeName(),
        change.changeType(),
        urls
    );
  }

  @Override
  public OperationRoutes getOperationUrls() {
    return target -> switch (target.state()) {
      case ADDED -> ReverseRouter.route(on(LicencePositionSubareaEndController.class)
          .renderCorrectAddedChange(target.correctionPosition(), target.changeId()));
      case LIVE, OPERATIONS_UPDATED, ORDER_UPDATED ->
          target.addedPosition() ? null : ReverseRouter.route(on(LicencePositionSubareaEndController.class)
              .renderCorrectLiveChange(target.correction(), target.licencePosition(), target.changeEntity()));
      case REMOVED -> null;
    };
  }

  @Override
  public TransactionValidationScope transactionValidationScope() {
    return TransactionValidationScope.PER_SUBAREA;
  }

  @Override
  public Set<UUID> featureIds() {
    return Stream.concat(Stream.of(blockFeatureId), SubareaDetails.featureIds(List.of(endedSubarea)).stream())
        .collect(Collectors.toSet());
  }

  @Override
  public boolean doInputsMatchPreviousStateOutputs(LicencePositionState licencePositionState) {
    return licencePositionState.hasSubareaOnBlock(blockFeatureId, endedSubarea)
        || (endedSubarea.featureId() != null && licencePositionState.hasSubarea(endedSubarea));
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
