package uk.co.nstauthority.licensingmanagementservice.licence.operation;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;
import static uk.co.nstauthority.licensingmanagementservice.licence.position.change.util.LicencePositionChangeUtil.NOT_AVAILABLE;
import static uk.co.nstauthority.licensingmanagementservice.licence.position.change.util.LicencePositionChangeUtil.UNKNOWN_BLOCK;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.annotation.Nullable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.apache.commons.collections.CollectionUtils;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.action.ChangeActionHandler;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.partialsurrender.PartialSurrenderChangeActionHandler;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.partialsurrender.blocksurrendertype.BlockSurrenderType;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.partialsurrender.reviewandsubmit.PartialSurrenderReviewAndSubmitController;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.partialsurrender.tasklist.PartialSurrenderTaskListController;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.validation.PositionValidationContext;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.validation.PositionValidationError;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChangeViewContext;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.util.ChangeUrlTarget;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.LicencePositionState;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.PositionChange;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.ChangeViewUrls;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.LicencePositionChangeView;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.PartialSurrenderChangeView;
import uk.co.nstauthority.licensingmanagementservice.licence.position.feature.FeatureSummary;
import uk.co.nstauthority.licensingmanagementservice.licence.position.feature.LicenceBlockFeatureUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.partialsurrender.PartialSurrenderSummaryController;
import uk.co.nstauthority.licensingmanagementservice.licence.transaction.TransactionValidationScope;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.util.DateUtil;

/**
 * Partial surrender operation.
 *
 * @param id The operation ID. A position only ever carries one partial surrender, so this is fixed, allowing a staged
 *     correction to be matched back to the live operation it corrects.
 * @param surrenderDate The date of the surrender. This is nullable, as on corrections it will be the same as a selected
 *                      position.
 * @param surrenderedFeatureIds The blocks selected to surrender. This is the selection step and may contain blocks that
 *                              have not yet had their surrender detail (type/journey) chosen.
 * @param featureIdToSurrenderDetails The per-block surrender detail, keyed by the original block feature id. A featureId present
 *                                    in {@code surrenderedFeatureIds} but absent here means "surrender type not yet
 *                                    chosen".
 */
public record PartialSurrenderOperation(
    UUID id,
    @Nullable LocalDate surrenderDate,
    // aliased so partial surrenders persisted before the rename still deserialize
    @JsonAlias("featureIds") List<UUID> surrenderedFeatureIds,
    Map<UUID, SurrenderDetails> featureIdToSurrenderDetails
) implements VisibleLicenceOperation, GeospatialLicenceOperation {

  // Fixed, as a position only ever carries one partial surrender.
  public static final UUID PARTIAL_SURRENDER_OPERATION_ID = new UUID(0L, 1L);

  public PartialSurrenderOperation {
    Objects.requireNonNull(id, "id must not be null");
    if (CollectionUtils.isEmpty(surrenderedFeatureIds)) {
      throw new IllegalArgumentException("surrenderedFeatureIds must not be null or empty");
    }
    featureIdToSurrenderDetails = featureIdToSurrenderDetails == null ? Map.of() : Map.copyOf(featureIdToSurrenderDetails);
  }

  public PartialSurrenderOperation(
      @Nullable LocalDate surrenderDate,
      List<UUID> surrenderedFeatureIds,
      @Nullable Map<UUID, SurrenderDetails> featureIdToSurrenderDetails
  ) {
    this(PARTIAL_SURRENDER_OPERATION_ID, surrenderDate, surrenderedFeatureIds, featureIdToSurrenderDetails);
  }

  /**
   * Per-block surrender detail. A command journey belongs to a correction while it is being made; once a change has
   * been executed its shape is recorded outright in {@code surrenderedFeatureIds} and {@code retainedFeatureIds} and it
   * carries no journey at all.
   *
   * @param type The surrender type for the block.
   * @param commandJourneyId The journey holding the block's split edits while a correction is in progress, and null on
   *                         an executed change.
   * @param surrenderedFeatureIds The active feature ids being surrendered. For a full surrender this is the whole block
   *                              (the input feature); for a partial surrender it is the chosen split parts, and is empty
   *                              until those parts have been selected. Always empty for a surrender carried across from
   *                              PEARS, which records the ground a licence kept and nothing at all for the ground it
   *                              gave up.
   * @param retainedFeatureIds The features the licence kept, recorded outright rather than derived from a journey.
   *                           A correction in progress records the parts of its journey left once the areas to
   *                           surrender are selected, and is empty until then. A surrender carried across from PEARS
   *                           arrives with these already set, the successor blocks it left behind being the one thing
   *                           PEARS records about a surrender's shape.
   * @param retainedFeatureIdToSubareas What the surrender did to each of the block's subareas, keyed by the retained
   *                                    feature it is relative to. A full surrender keeps no part, so relinquishes
   *                                    every subarea against the block itself.
   * @param mergedRetainedFeatureId The single feature the retained parts were merged into when more than one part is
   *                                kept. Null when one part or none is kept, and on an executed change.
   */
  public record SurrenderDetails(
      BlockSurrenderType type,
      @Nullable UUID commandJourneyId,
      List<UUID> surrenderedFeatureIds,
      List<UUID> retainedFeatureIds,
      Map<UUID, List<SubareaSurrenderOutcome>> retainedFeatureIdToSubareas,
      @Nullable UUID mergedRetainedFeatureId
  ) {
    public SurrenderDetails {
      surrenderedFeatureIds = surrenderedFeatureIds == null ? List.of() : surrenderedFeatureIds;
      // details persisted before retained features existed have no such field, so absent reads as "none recorded"
      retainedFeatureIds = retainedFeatureIds == null ? List.of() : List.copyOf(retainedFeatureIds);
      retainedFeatureIdToSubareas = retainedFeatureIdToSubareas == null
          ? Map.of()
          : retainedFeatureIdToSubareas.entrySet().stream()
              .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, entry -> List.copyOf(entry.getValue())));
    }

    public SurrenderDetails(
        BlockSurrenderType type,
        @Nullable UUID commandJourneyId,
        List<UUID> surrenderedFeatureIds,
        List<UUID> retainedFeatureIds
    ) {
      this(type, commandJourneyId, surrenderedFeatureIds, retainedFeatureIds, Map.of(), null);
    }

    public SurrenderDetails(BlockSurrenderType type, @Nullable UUID commandJourneyId, List<UUID> surrenderedFeatureIds) {
      this(type, commandJourneyId, surrenderedFeatureIds, List.of());
    }

    public SurrenderDetails withSubareas(Map<UUID, List<SubareaSurrenderOutcome>> retainedFeatureIdToSubareas) {
      return new SurrenderDetails(
          type,
          commandJourneyId,
          surrenderedFeatureIds,
          retainedFeatureIds,
          retainedFeatureIdToSubareas,
          mergedRetainedFeatureId
      );
    }

    public SurrenderDetails withRetainedFeatureIds(List<UUID> retainedFeatureIds) {
      return new SurrenderDetails(
          type,
          commandJourneyId,
          surrenderedFeatureIds,
          retainedFeatureIds,
          retainedFeatureIdToSubareas,
          mergedRetainedFeatureId
      );
    }

    public SurrenderDetails withMergedRetainedFeatureId(@Nullable UUID mergedRetainedFeatureId) {
      return new SurrenderDetails(
          type,
          commandJourneyId,
          surrenderedFeatureIds,
          retainedFeatureIds,
          retainedFeatureIdToSubareas,
          mergedRetainedFeatureId
      );
    }

    /**
     * The features the licence keeps of the block: the merged feature when the retained parts were merged, otherwise
     * the retained parts themselves. Empty when full surrender, or in progress.
     */
    @JsonIgnore
    public List<UUID> outputRetainedFeatureIds() {
      return mergedRetainedFeatureId != null ? List.of(mergedRetainedFeatureId) : retainedFeatureIds;
    }

    @JsonIgnore
    public List<UUID> subareaFeatureIds() {
      return allSubareaOutcomes()
          .flatMap(outcome -> Stream.of(outcome.subarea(), outcome.croppedSubarea()))
          .filter(Objects::nonNull)
          .map(SubareaDetails::featureId)
          .filter(Objects::nonNull)
          .distinct()
          .toList();
    }

    @JsonIgnore
    public List<UUID> croppedSubareaFeatureIds() {
      return allSubareaOutcomes()
          .map(SubareaSurrenderOutcome::croppedSubarea)
          .filter(Objects::nonNull)
          .map(SubareaDetails::featureId)
          .filter(Objects::nonNull)
          .toList();
    }

    private Stream<SubareaSurrenderOutcome> allSubareaOutcomes() {
      return retainedFeatureIdToSubareas.values().stream().flatMap(List::stream);
    }

    @JsonIgnore
    public boolean isSelectionUpToDate(Collection<UUID> areaIds) {
      var selectedAreaIds = new HashSet<>(surrenderedFeatureIds);
      selectedAreaIds.addAll(retainedFeatureIds);
      return selectedAreaIds.equals(Set.copyOf(areaIds));
    }

    @JsonIgnore
    public boolean hasCommandJourney() {
      return commandJourneyId != null;
    }

    @JsonIgnore
    public UUID commandJourneyIdOrThrow() {
      if (commandJourneyId == null) {
        throw new IllegalStateException("No split journey started for block surrender");
      }
      return commandJourneyId;
    }

    @JsonIgnore
    public boolean isComplete() {
      return type == BlockSurrenderType.FULL_SURRENDER || !retainedFeatureIds.isEmpty();
    }

    @JsonIgnore
    public boolean isPartialSurrender() {
      return type == BlockSurrenderType.PARTIAL_SURRENDER;
    }

    /**
     * A block's surrender takes effect once it is complete, or once its shape is recorded outright rather than held
     * on a journey.
     */
    @JsonIgnore
    public boolean takesEffect() {
      return isComplete() || !hasCommandJourney();
    }
  }

  /**
   * A surrender takes effect on the licence only once every block it surrenders does, until then it leaves the licence
   * as it was.
   */
  @JsonIgnore
  public boolean takesEffect() {
    return !surrenderedFeatureIds.isEmpty() && surrenderedFeatureIds.stream()
        .map(featureIdToSurrenderDetails::get)
        .allMatch(surrenderDetails -> surrenderDetails != null && surrenderDetails.takesEffect());
  }

  @JsonIgnore
  public boolean hasPartialSurrender() {
    return featureIdToSurrenderDetails.values().stream()
        .anyMatch(SurrenderDetails::isPartialSurrender);
  }

  public boolean hasUpdateOccurred(PartialSurrenderOperation liveSurrender) {
    return !Set.copyOf(liveSurrender.surrenderedFeatureIds()).equals(Set.copyOf(surrenderedFeatureIds))
        || !surrenderStateByFeatureId().equals(liveSurrender.surrenderStateByFeatureId());
  }

  public Map<UUID, SurrenderState> surrenderStateByFeatureId() {
    return featureIdToSurrenderDetails.entrySet().stream()
        .collect(Collectors.toMap(
            Map.Entry::getKey,
            entry -> new SurrenderState(entry.getValue().type(), Set.copyOf(entry.getValue().surrenderedFeatureIds()))));
  }

  public record SurrenderState(BlockSurrenderType type, Set<UUID> surrenderedFeatureIds) {
  }

  @Override
  public String type() {
    return PARTIAL_SURRENDER;
  }

  @Override
  public String displayName() {
    return "Partial surrender";
  }

  @Override
  public Class<? extends ChangeActionHandler> changeActionHandlerType() {
    return PartialSurrenderChangeActionHandler.class;
  }

  @Override
  public PositionValidationError validate(PositionValidationContext positionValidationContext) {
    //TODO EPGF-205: identify when a partial surrender results in an invalid licence position
    return null;
  }

  /**
   * A surrender that has not taken effect leaves the licence as it was. Once it has, the licence gives up the blocks
   * surrendered and holds each part kept of them instead, with the subareas left on that part. The subareas outside
   * every part kept are relinquished, and stay on the position with their beneficial interests until a subarea end ends
   * them. A fully surrendered block ends along with all its subareas.
   */
  @Override
  public LicencePositionState applyState(LicencePositionState licencePositionState) {
    if (!takesEffect()) {
      return licencePositionState;
    }

    var updatedState = licencePositionState.withoutBlocks(surrenderedFeatureIds);
    for (var entry : featureIdToSurrenderDetails.entrySet()) {
      var surrenderedBlockId = entry.getKey();
      var surrenderDetails = entry.getValue();

      if (!surrenderDetails.isPartialSurrender()) {
        updatedState = updatedState.withoutBlocksAndSubareas(List.of(surrenderedBlockId));
        continue;
      }

      for (var retainedFeatureId : surrenderDetails.outputRetainedFeatureIds()) {
        var outcomes = surrenderDetails.retainedFeatureIdToSubareas().getOrDefault(retainedFeatureId, List.of());
        updatedState = updatedState.withBlock(retainedFeatureId, outputSubareasOf(outcomes));

        for (var outcome : outcomes) {
          var outputSubarea = outcome.outputSubarea();
          if (outputSubarea != null) {
            updatedState = updatedState.withSubareaEquity(
                retainedFeatureId,
                outputSubarea,
                licencePositionState.subareaEquityOf(surrenderedBlockId, outcome.subarea())
            );
          }
        }
      }
      var relinquishedBlockFeatureId = relinquishedSubareasBlockFeatureId(surrenderedBlockId, surrenderDetails);
      var relinquishedSubareas = relinquishedSubareasOf(surrenderDetails);
      updatedState = updatedState.withRelinquishedSubareas(relinquishedBlockFeatureId, relinquishedSubareas);
      for (var relinquishedSubarea : relinquishedSubareas) {
        updatedState = updatedState.withSubareaEquity(
            relinquishedBlockFeatureId,
            relinquishedSubarea,
            licencePositionState.subareaEquityOf(surrenderedBlockId, relinquishedSubarea)
        );
      }
    }
    return updatedState;
  }

  /**
   * The block relinquished subareas are shown under: the first part kept of the block, or the block itself when none
   * of it is kept.
   */
  private static UUID relinquishedSubareasBlockFeatureId(
      UUID surrenderedFeatureId,
      SurrenderDetails surrenderDetails
  ) {
    return surrenderDetails.outputRetainedFeatureIds().stream()
        .findFirst()
        .orElse(surrenderedFeatureId);
  }

  private static List<SubareaDetails> relinquishedSubareasOf(SurrenderDetails surrenderDetails) {
    var subareaToOutcomes = surrenderDetails.retainedFeatureIdToSubareas().values().stream()
        .flatMap(List::stream)
        .collect(Collectors.groupingBy(
            SubareaSurrenderOutcome::subarea,
            LinkedHashMap::new,
            Collectors.toList()
        ));

    return subareaToOutcomes.entrySet().stream()
        .filter(entry -> entry.getValue().stream().allMatch(outcome -> outcome.outputSubarea() == null))
        .map(Map.Entry::getKey)
        .toList();
  }

  private static List<SubareaDetails> outputSubareasOf(List<SubareaSurrenderOutcome> outcomes) {
    return outcomes.stream()
        .map(SubareaSurrenderOutcome::outputSubarea)
        .filter(Objects::nonNull)
        .toList();
  }

  @Override
  public LicencePositionChangeView getChangeView(
      PositionChange change,
      LicencePositionState previousState,
      @Nullable LocalDate currentPositionDate,
      LicencePositionChangeViewContext context,
      ChangeViewUrls urls
  ) {
    var surrenderDate = this.surrenderDate() != null ? this.surrenderDate() : currentPositionDate;

    var featuresById = context.featuresById();
    return new PartialSurrenderChangeView(
        surrenderDate == null ? null : DateUtil.formatLongDate(surrenderDate),
        getBlockRows(featuresById),
        takesEffect() ? getLicenceAreaRows(previousState, featuresById) : null,
        change.changeType(),
        urls
    );
  }

  public List<PartialSurrenderChangeView.BlockRow> getBlockRows(Map<UUID, FeatureSummary> featuresById) {
    return surrenderedFeatureIds.stream()
        .map(blockFeatureId -> getBlockRow(blockFeatureId, featuresById))
        .toList();
  }

  private PartialSurrenderChangeView.BlockRow getBlockRow(UUID blockFeatureId, Map<UUID, FeatureSummary> featuresById) {
    var blockLabel = getFeatureLabel(blockFeatureId, featuresById, "");
    var surrenderDetails = featureIdToSurrenderDetails.get(blockFeatureId);

    if (surrenderDetails == null) {
      return new PartialSurrenderChangeView.BlockRow(blockLabel, List.of(NOT_AVAILABLE));
    }

    var retainedFeatureIds = surrenderDetails.outputRetainedFeatureIds();
    if (!surrenderDetails.isPartialSurrender() || retainedFeatureIds.isEmpty()) {
      return new PartialSurrenderChangeView.BlockRow(blockLabel, List.of(surrenderDetails.type().getDisplayName()));
    }

    var outcomes = new ArrayList<String>();
    retainedFeatureIds.forEach(retainedFeatureId ->
        outcomes.add(getFeatureLabel(retainedFeatureId, featuresById, " retained"))
    );

    var blockArea = Optional.ofNullable(featuresById.get(blockFeatureId)).map(FeatureSummary::area).orElse(null);
    var retainedArea = getTotalArea(retainedFeatureIds, featuresById);
    if (blockArea != null && retainedArea != null) {
      outcomes.add("%s surrendered".formatted(LicenceBlockFeatureUtil.formatArea(blockArea.subtract(retainedArea))));
    }

    return new PartialSurrenderChangeView.BlockRow(blockLabel, outcomes);
  }

  private PartialSurrenderChangeView.LicenceAreaRows getLicenceAreaRows(
      LicencePositionState previousState,
      Map<UUID, FeatureSummary> featuresById
  ) {
    var areaBefore = getTotalArea(previousState.blockFeatureIds(), featuresById);
    var areaAfter = getTotalArea(applyState(previousState).blockFeatureIds(), featuresById);

    if (areaBefore == null || areaAfter == null || areaBefore.signum() == 0) {
      return null;
    }

    var areaSurrendered = areaBefore.subtract(areaAfter);
    var percentageSurrendered = areaSurrendered.multiply(BigDecimal.valueOf(100))
        .divide(areaBefore, 0, RoundingMode.HALF_UP);

    return new PartialSurrenderChangeView.LicenceAreaRows(
        LicenceBlockFeatureUtil.formatArea(areaBefore),
        "%s (%s%%)".formatted(LicenceBlockFeatureUtil.formatArea(areaSurrendered), percentageSurrendered),
        LicenceBlockFeatureUtil.formatArea(areaAfter)
    );
  }

  private static String getFeatureLabel(UUID featureId, Map<UUID, FeatureSummary> featuresById, String nameSuffix) {
    var feature = featuresById.get(featureId);
    if (feature == null) {
      return UNKNOWN_BLOCK + nameSuffix;
    }
    var label = "Block %s%s".formatted(feature.name(), nameSuffix);
    return feature.area() == null
        ? label
        : "%s (%s)".formatted(label, LicenceBlockFeatureUtil.formatArea(feature.area()));
  }

  private static BigDecimal getTotalArea(Collection<UUID> featureIds, Map<UUID, FeatureSummary> featuresById) {
    var areas = featureIds.stream()
        .map(featureId -> Optional.ofNullable(featuresById.get(featureId)).map(FeatureSummary::area).orElse(null))
        .toList();
    return areas.contains(null) ? null : areas.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
  }

  @Override
  public OperationRoutes getOperationUrls() {
    return new OperationRoutes() {
      @Override
      public String correct(ChangeUrlTarget target) {
        if (target.addedPosition()) {
          return OperationRoutes.stagedPartialSurrenderTaskList(target);
        }
        return switch (target.state()) {
          case ADDED, OPERATIONS_UPDATED -> OperationRoutes.stagedPartialSurrenderTaskList(target);
          case LIVE, ORDER_UPDATED -> ReverseRouter.route(on(PartialSurrenderTaskListController.class)
              .renderForCorrectingChange(target.correction(), target.licencePosition(), target.changeEntity(), null));
          case REMOVED -> null;
        };
      }

      @Override
      public String view(ChangeUrlTarget target) {
        if (!target.inCorrection()) {
          var licencePosition = target.licencePosition();
          return ReverseRouter.route(on(PartialSurrenderSummaryController.class).renderPartialSurrenderSummary(
              licencePosition.getLicence(), licencePosition, target.changeEntity(), null));
        }
        if (target.addedPosition()) {
          return stagedReviewAndSubmit(target);
        }
        return switch (target.state()) {
          case ADDED, OPERATIONS_UPDATED -> stagedReviewAndSubmit(target);
          case LIVE, ORDER_UPDATED -> ReverseRouter.route(on(PartialSurrenderReviewAndSubmitController.class)
              .renderReviewAndSubmitForCorrectingChange(
                  target.correction(), target.licencePosition(), target.changeEntity(), null));
          case REMOVED -> null;
        };
      }

      private static String stagedReviewAndSubmit(ChangeUrlTarget target) {
        return ReverseRouter.route(on(PartialSurrenderReviewAndSubmitController.class)
            .renderReviewAndSubmit(target.correction(), target.positionStagedPayload(), null));
      }
    };
  }

  @Override
  public TransactionValidationScope transactionValidationScope() {
    return TransactionValidationScope.PER_BLOCK;
  }

  @Override
  public Set<UUID> featureIds() {
    return Stream.concat(
            surrenderedFeatureIds.stream(),
            featureIdToSurrenderDetails.values().stream()
                .flatMap(surrenderDetails -> surrenderDetails.subareaFeatureIds().stream()))
        .collect(Collectors.toSet());
  }

  @Override
  public boolean doInputsMatchPreviousStateOutputs(LicencePositionState licencePositionState) {
    var inputSubareas = featureIdToSurrenderDetails.values().stream()
        .flatMap(SurrenderDetails::allSubareaOutcomes)
        .map(SubareaSurrenderOutcome::subarea)
        .toList();

    return licencePositionState.hasFeatures(surrenderedFeatureIds, inputSubareas);
  }

  @JsonIgnore
  public Set<UUID> createdFeatureIds() {
    var createdFeatureIds = new HashSet<>(givenUpFeatureIds());
    createdFeatureIds.addAll(keptFeatureIds());
    createdFeatureIds.removeAll(inputFeatureIds());
    return createdFeatureIds;
  }

  @JsonIgnore
  public Set<UUID> endedFeatureIds() {
    var endedFeatureIds = new HashSet<>(inputFeatureIds());
    endedFeatureIds.addAll(givenUpFeatureIds());
    endedFeatureIds.removeAll(keptFeatureIds());
    return endedFeatureIds;
  }

  @JsonIgnore
  public Set<UUID> mergedRetainedSourceFeatureIds() {
    return featureIdToSurrenderDetails().values().stream()
        .filter(details -> details.mergedRetainedFeatureId() != null)
        .flatMap(details -> details.retainedFeatureIds().stream())
        .collect(Collectors.toSet());
  }

  @JsonIgnore
  public Set<UUID> outputRetainedFeatureIds() {
    return featureIdToSurrenderDetails.values().stream()
        .flatMap(surrenderDetails -> surrenderDetails.outputRetainedFeatureIds().stream())
        .collect(Collectors.toSet());
  }

  private Set<UUID> inputFeatureIds() {
    return Stream.concat(
        surrenderedFeatureIds.stream(),
        featureIdToSurrenderDetails.values().stream()
            .flatMap(SurrenderDetails::allSubareaOutcomes)
            .map(outcome -> outcome.subarea().featureId())
    )
        .filter(Objects::nonNull)
        .collect(Collectors.toSet());
  }

  private Set<UUID> givenUpFeatureIds() {
    return featureIdToSurrenderDetails.values().stream()
        .flatMap(surrenderDetails -> surrenderDetails.surrenderedFeatureIds().stream())
        .collect(Collectors.toSet());
  }

  private Set<UUID> keptFeatureIds() {
    return featureIdToSurrenderDetails.values().stream()
        .flatMap(surrenderDetails -> Stream.concat(
            surrenderDetails.outputRetainedFeatureIds().stream(),
            surrenderDetails.allSubareaOutcomes()
                .map(SubareaSurrenderOutcome::outputSubarea)
                .filter(Objects::nonNull)
                .map(SubareaDetails::featureId)
        ))
        .filter(Objects::nonNull)
        .collect(Collectors.toSet());
  }

  public static class Builder {

    private LocalDate surrenderDate;
    private Collection<UUID> surrenderedFeatureIds;
    private Map<UUID, SurrenderDetails> featureIdToSurrenderDetails;

    public Builder withSurrenderDate(@Nullable LocalDate surrenderDate) {
      this.surrenderDate = surrenderDate;
      return this;
    }

    public Builder withSurrenderedFeatureIds(Collection<UUID> surrenderedFeatureIds) {
      this.surrenderedFeatureIds = surrenderedFeatureIds;
      return this;
    }

    public Builder withSurrenderDetails(Map<UUID, SurrenderDetails> featureIdToSurrenderDetails) {
      this.featureIdToSurrenderDetails = featureIdToSurrenderDetails;
      return this;
    }

    public PartialSurrenderOperation build() {
      return new PartialSurrenderOperation(
          PARTIAL_SURRENDER_OPERATION_ID,
          surrenderDate,
          surrenderedFeatureIds == null ? List.of() : surrenderedFeatureIds.stream().distinct().toList(),
          featureIdToSurrenderDetails == null ? Map.of() : featureIdToSurrenderDetails
      );
    }
  }
}
