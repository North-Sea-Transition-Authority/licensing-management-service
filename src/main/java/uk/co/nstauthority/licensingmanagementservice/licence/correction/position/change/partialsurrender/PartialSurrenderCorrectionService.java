package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.partialsurrender;

import static uk.co.nstauthority.licensingmanagementservice.licence.position.change.util.LicencePositionChangeUtil.positionDateAndOrderUnchanged;
import static uk.co.nstauthority.licensingmanagementservice.licence.position.feature.LicenceBlockFeatureUtil.BLOCK_ORDER;

import jakarta.annotation.Nullable;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uk.co.fivium.gisframework.command.CommandJourneyService;
import uk.co.fivium.gisframework.feature.Feature;
import uk.co.fivium.gisframework.feature.FeatureService;
import uk.co.fivium.gisframework.operator.merge.MergeOperatorService;
import uk.co.nstauthority.licensingmanagementservice.exception.LmsEntityNotFoundException;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrection;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.ownedgisartefact.CorrectionOwnedGisArtefactService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionPosition;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionStagedPayloadService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.partialsurrender.blocksurrendertype.BlockSurrenderType;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenceOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.PartialSurrenderOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.PartialSurrenderOperation.SurrenderDetails;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChangeService;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.util.LicencePositionChangeOperationUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.PartialSurrenderChangeView;
import uk.co.nstauthority.licensingmanagementservice.licence.position.feature.FeatureSummary;
import uk.co.nstauthority.licensingmanagementservice.licence.position.spatial.LicencePositionSpatialService;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadService;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.AddChange;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.LicencePositionChangeType;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.RemoveChange;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.UpdateChangeOperations;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.UpdateChangeOrder;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.LicencePositionPayload;

@Service
public class PartialSurrenderCorrectionService {

  private static final String NOT_A_PARTIAL_SURRENDER = "Change with id %s is not a partial surrender change";

  private final CorrectionStagedPayloadService correctionStagedPayloadService;
  private final LicencePositionStagedPayloadService licencePositionStagedPayloadService;
  private final LicencePositionSpatialService licencePositionSpatialService;
  private final LicencePositionChangeService licencePositionChangeService;
  private final FeatureService featureService;
  private final CommandJourneyService commandJourneyService;
  private final PartialSurrenderSubareaService partialSurrenderSubareaService;
  private final MergeOperatorService mergeOperatorService;
  private final CorrectionOwnedGisArtefactService correctionOwnedGisArtefactService;

  PartialSurrenderCorrectionService(
      CorrectionStagedPayloadService correctionStagedPayloadService,
      LicencePositionStagedPayloadService licencePositionStagedPayloadService,
      LicencePositionSpatialService licencePositionSpatialService,
      LicencePositionChangeService licencePositionChangeService,
      FeatureService featureService,
      CommandJourneyService commandJourneyService,
      PartialSurrenderSubareaService partialSurrenderSubareaService,
      MergeOperatorService mergeOperatorService,
      CorrectionOwnedGisArtefactService correctionOwnedGisArtefactService
  ) {
    this.correctionStagedPayloadService = correctionStagedPayloadService;
    this.licencePositionStagedPayloadService = licencePositionStagedPayloadService;
    this.licencePositionSpatialService = licencePositionSpatialService;
    this.licencePositionChangeService = licencePositionChangeService;
    this.featureService = featureService;
    this.commandJourneyService = commandJourneyService;
    this.partialSurrenderSubareaService = partialSurrenderSubareaService;
    this.mergeOperatorService = mergeOperatorService;
    this.correctionOwnedGisArtefactService = correctionOwnedGisArtefactService;
  }

  public Optional<PartialSurrenderOperation> getCommittedPartialSurrender(
      @Nullable LicencePositionStagedPayload licencePositionStagedPayload
  ) {
    return licencePositionStagedPayloadService.getCommittedChangeOfType(
        licencePositionStagedPayload,
        PartialSurrenderOperation.class
    );
  }

  public Optional<String> getCommittedPartialSurrenderChangeId(
      @Nullable LicencePositionStagedPayload licencePositionStagedPayload
  ) {
    if (licencePositionStagedPayload == null) {
      return Optional.empty();
    }
    return findStagedPartialSurrenderChangeId(licencePositionStagedPayload);
  }

  private static Optional<String> findStagedPartialSurrenderChangeId(
      LicencePositionStagedPayload licencePositionStagedPayload
  ) {
    return LicencePositionChangeOperationUtil
        .findChange(licencePositionStagedPayload.getPayload().changes(), PartialSurrenderOperation.class)
        .map(LicencePositionChangeType::changeId);
  }

  public PartialSurrenderOperation getCommittedPartialSurrenderOrThrow(
      LicencePositionStagedPayload licencePositionStagedPayload
  ) {
    return getCommittedPartialSurrender(licencePositionStagedPayload)
        .orElseThrow(() -> new LmsEntityNotFoundException(
            "No partial surrender staged on licence position staged payload %s"
                .formatted(licencePositionStagedPayload.getId())));
  }

  public PartialSurrenderOperation getLiveSurrenderOrThrow(String liveChangeId) {
    var liveChange = licencePositionChangeService.getByIdOrThrow(UUID.fromString(liveChangeId));

    return LicencePositionChangeOperationUtil.findOperation(liveChange, PartialSurrenderOperation.class)
        .orElseThrow(() -> new IllegalStateException(NOT_A_PARTIAL_SURRENDER.formatted(liveChangeId)));
  }

  public Optional<String> findCorrectedLiveChangeId(LicencePositionStagedPayload licencePositionStagedPayload) {
    return LicencePositionChangeOperationUtil
        .findChange(licencePositionStagedPayload.getPayload().changes(), PartialSurrenderOperation.class)
        .filter(UpdateChangeOperations.class::isInstance)
        .map(LicencePositionChangeType::changeId);
  }

  public PartialSurrenderOperation getSurrenderUnderCorrectionOrThrow(
      LicenceCorrection licenceCorrection,
      LicencePosition licencePosition,
      String liveChangeId
  ) {
    return getCommittedPartialSurrender(
        correctionStagedPayloadService.findUpdatePositionStagedPayload(licenceCorrection, licencePosition)
            .orElse(null))
        .orElseGet(() -> getLiveSurrenderOrThrow(liveChangeId));
  }

  @Transactional
  public LicencePositionStagedPayload commitPartialSurrender(
      LicencePositionStagedPayload licencePositionStagedPayload,
      PartialSurrenderOperation operation
  ) {
    return applyPartialSurrender(licencePositionStagedPayload, operation);
  }

  /**
   * Stages the partial surrender, returning the position staged payload it is staged on.
   */
  @Transactional
  public LicencePositionStagedPayload commitPartialSurrender(
      CorrectionPosition correctionPosition,
      PartialSurrenderOperation operation
  ) {
    return switch (correctionPosition) {
      case CorrectionPosition.Executed(LicenceCorrection correction, LicencePosition licencePosition) ->
          commitPartialSurrenderForExecutedPosition(correction, licencePosition, operation);
      case CorrectionPosition.Staged(LicencePositionStagedPayload licencePositionStagedPayload) ->
          applyPartialSurrender(licencePositionStagedPayload, operation);
    };
  }

  private LicencePositionStagedPayload commitPartialSurrenderForExecutedPosition(
      LicenceCorrection licenceCorrection,
      LicencePosition licencePosition,
      PartialSurrenderOperation operation
  ) {
    var positionStagedPayload = correctionStagedPayloadService
        .getOrBuildUpdatePositionStagedPayload(licenceCorrection, licencePosition);

    return applyPartialSurrender(positionStagedPayload, operation);
  }

  /**
   * Stages a partial surrender of the position's only block not already operated on, if it has exactly one.
   */
  @Transactional
  public Optional<SingleBlockSurrender> stageSingleBlockSurrender(CorrectionPosition correctionPosition) {
    return switch (correctionPosition) {
      case CorrectionPosition.Executed(LicenceCorrection correction, LicencePosition licencePosition) ->
          stageSingleBlockSurrenderForExecutedPosition(correction, licencePosition);
      case CorrectionPosition.Staged(LicencePositionStagedPayload licencePositionStagedPayload) ->
          stageSingleBlockSurrenderForAddedPosition(licencePositionStagedPayload);
    };
  }

  private Optional<SingleBlockSurrender> stageSingleBlockSurrenderForExecutedPosition(
      LicenceCorrection licenceCorrection,
      LicencePosition licencePosition
  ) {
    var positionStagedPayload = correctionStagedPayloadService
        .findUpdatePositionStagedPayload(licenceCorrection, licencePosition)
        .orElse(null);

    return findSingleBlockNotOperatedOn(
        licenceCorrection,
        licencePosition,
        positionStagedPayload,
        getCommittedPartialSurrenderChangeId(positionStagedPayload).orElse(null)
    ).map(block -> {
      var operation = partialSurrenderOfOnly(getCommittedPartialSurrender(positionStagedPayload).orElse(null), block);
      var committedPositionStagedPayload = applyPartialSurrender(
          correctionStagedPayloadService.getOrBuildUpdatePositionStagedPayload(licenceCorrection, licencePosition),
          operation
      );
      return new SingleBlockSurrender(committedPositionStagedPayload, block);
    });
  }

  private Optional<SingleBlockSurrender> stageSingleBlockSurrenderForAddedPosition(
      LicencePositionStagedPayload licencePositionStagedPayload
  ) {
    return findSingleBlockNotOperatedOn(licencePositionStagedPayload).map(block -> {
      var operation = partialSurrenderOfOnly(
          getCommittedPartialSurrender(licencePositionStagedPayload).orElse(null), block);
      var committedPositionStagedPayload = applyPartialSurrender(licencePositionStagedPayload, operation);
      return new SingleBlockSurrender(committedPositionStagedPayload, block);
    });
  }

  private PartialSurrenderOperation partialSurrenderOfOnly(
      @Nullable PartialSurrenderOperation stagedSurrender,
      Feature block
  ) {
    var existing = stagedSurrender == null ? null : stagedSurrender.featureIdToSurrenderDetails().get(block.getId());
    var operation = LicenceOperation.newPartialSurrenderOperation()
        .withSurrenderedFeatureIds(List.of(block.getId()))
        .build();

    return withSurrenderDetails(
        operation,
        block.getId(),
        resolveSurrenderDetails(operation, block.getId(), existing, BlockSurrenderType.PARTIAL_SURRENDER)
    );
  }

  @Transactional
  public LicencePositionStagedPayload correctExistingPartialSurrender(
      LicenceCorrection licenceCorrection,
      LicencePosition licencePosition,
      String originalChangeId,
      PartialSurrenderOperation operation
  ) {
    var positionStagedPayload = correctionStagedPayloadService
        .getOrBuildUpdatePositionStagedPayload(licenceCorrection, licencePosition);

    deleteOrphanedCommandJourneys(positionStagedPayload, operation);

    var staged = getCommittedPartialSurrender(positionStagedPayload);
    var processedOperation = processPartialSurrender(
        licenceCorrection,
        licencePosition.getId(),
        originalChangeId,
        withRetainedFeatureIds(operation),
        () -> staged.or(() -> Optional.of(getLiveSurrenderOrThrow(originalChangeId)))
    );
    staged.ifPresent(stagedSurrender ->
        deleteCorrectionOwnedFeatures(stagedSurrender, processedOperation, originalChangeId));

    var payload = positionStagedPayload.getPayload();

    var changes = LicencePositionChangeOperationUtil.upsertUpdateChange(
        payload.changes(),
        PartialSurrenderOperation.class,
        originalChangeId,
        processedOperation
    );

    positionStagedPayload.setPayload(LicencePositionPayload.withChanges(payload, changes));
    return licencePositionStagedPayloadService.save(positionStagedPayload);
  }

  public PartialSurrenderOperation getOrCreatePartialSurrenderDetails(
      PartialSurrenderOperation operation,
      UUID featureId,
      BlockSurrenderType blockSurrenderType
  ) {
    var existing = operation.featureIdToSurrenderDetails().get(featureId);
    var surrenderDetails = reuseOrCreateJourneyWithType(operation, featureId, existing, blockSurrenderType);
    return withSurrenderDetails(operation, featureId, surrenderDetails);
  }

  private SurrenderDetails reuseOrCreateJourneyWithType(
      PartialSurrenderOperation operation,
      UUID featureId,
      @Nullable SurrenderDetails existing,
      BlockSurrenderType blockSurrenderType
  ) {
    var reusable = existing != null && existing.hasCommandJourney() ? existing : null;

    var commandJourneyId = reusable != null
        ? reusable.commandJourneyId()
        : commandJourneyService
            .createAndAssignCommandJourney(List.of(getSurrenderedBlockFeatureOrThrow(operation, featureId)))
            .getId();

    return new SurrenderDetails(
        blockSurrenderType,
        commandJourneyId,
        surrenderedFeatureIdsFor(reusable, featureId, blockSurrenderType)
    );
  }

  @Transactional
  public void revertPartialSurrenderCorrection(
      LicenceCorrection licenceCorrection,
      LicencePosition licencePosition,
      PartialSurrenderOperation discardedSurrender
  ) {
    var positionStagedPayload =
        correctionStagedPayloadService.findUpdatePositionStagedPayload(licenceCorrection, licencePosition);

    // the discarded surrender may carry a journey just created for it, which is staged nowhere
    var discardedCommandJourneyIds = new LinkedHashSet<>(commandJourneyIdsOf(discardedSurrender));

    positionStagedPayload.ifPresent(pc -> {
      getCommittedPartialSurrender(pc).ifPresent(staged -> {
        discardedCommandJourneyIds.addAll(commandJourneyIdsOf(staged));
        deleteCorrectionOwnedFeatures(staged, null, findCorrectedLiveChangeId(pc).orElse(null));
      });
      removeStagedPartialSurrender(pc);
    });

    discardedCommandJourneyIds.forEach(commandJourneyService::deleteCommandJourney);
  }

  /**
   * Deletes the command journeys and cropped subareas a staged partial surrender change created, ahead of the change
   * being dropped.
   */
  @Transactional
  public void deleteStagedSurrenderArtefacts(LicencePositionChangeType stagedChange) {
    var surrender = getPartialSurrenderForChangeOrThrow(stagedChange);

    switch (stagedChange) {
      case AddChange ignored -> deleteCorrectionOwnedJourneysAndFeatures(surrender, null);
      case UpdateChangeOperations updateChange -> deleteCorrectionOwnedJourneysAndFeatures(surrender, updateChange.changeId());
      case RemoveChange ignored -> {
        // a staged removal creates no command journeys or cropped subareas
      }
      case UpdateChangeOrder ignored -> {
        // a staged reorder creates no command journeys or cropped subareas
      }
    }
  }

  /**
   * The blocks a surrender gives up, whether invalid or not.
   */
  public List<Feature> getSurrenderedBlockFeatures(PartialSurrenderOperation surrender) {
    return featureService.getFeaturesByIds(surrender.surrenderedFeatureIds())
        .stream()
        .sorted(BLOCK_ORDER)
        .toList();
  }

  public List<PartialSurrenderChangeView.BlockRow> getBlockRows(PartialSurrenderOperation surrender) {
    var featureIds = new HashSet<>(surrender.surrenderedFeatureIds());
    featureIds.addAll(surrender.outputRetainedFeatureIds());

    var featuresById = featureService.getFeaturesByIds(featureIds).stream()
        .collect(Collectors.toMap(Feature::getId, FeatureSummary::from));

    return surrender.getBlockRows(featuresById);
  }

  public PartialSurrenderOperation getStagedPartialSurrenderOrThrow(
      LicencePositionStagedPayload positionStagedPayload,
      String changeId
  ) {
    return getPartialSurrenderForChangeOrThrow(
        licencePositionStagedPayloadService.getStagedChangeOrThrow(positionStagedPayload, changeId));
  }

  public boolean hasStagedPartialSurrender(LicencePositionStagedPayload licencePositionStagedPayload) {
    return getCommittedPartialSurrender(licencePositionStagedPayload).isPresent();
  }

  @Transactional
  public void adjustPartialSurrenderBlocks(LicencePositionStagedPayload licencePositionStagedPayload) {
    var committedPartialSurrender = getCommittedPartialSurrender(licencePositionStagedPayload);
    if (committedPartialSurrender.isEmpty()) {
      return;
    }

    var surrenderableIds = licencePositionSpatialService
        .getBlockFeaturesGoingIntoChange(
            licencePositionStagedPayload,
            findStagedPartialSurrenderChangeId(licencePositionStagedPayload).orElse(null))
        .stream()
        .map(Feature::getId)
        .collect(Collectors.toSet());

    var retainedIds = committedPartialSurrender.get().surrenderedFeatureIds().stream()
        .filter(surrenderableIds::contains)
        .toList();

    if (retainedIds.size() == committedPartialSurrender.get().surrenderedFeatureIds().size()) {
      return;
    }

    deleteCommandJourneysForRemovedBlocks(
        committedPartialSurrender.get().featureIdToSurrenderDetails(),
        surrenderableIds::contains
    );
    var retainedSurrenderDetails = committedPartialSurrender.get().featureIdToSurrenderDetails().entrySet().stream()
        .filter(entry -> surrenderableIds.contains(entry.getKey()))
        .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));

    var retainedOperation = retainedIds.isEmpty()
        ? null
        : LicenceOperation.newPartialSurrenderOperation()
            .withSurrenderDate(committedPartialSurrender.get().surrenderDate())
            .withSurrenderedFeatureIds(retainedIds)
            .withSurrenderDetails(retainedSurrenderDetails)
            .build();

    deleteCorrectionOwnedFeatures(
        committedPartialSurrender.get(),
        retainedOperation,
        findCorrectedLiveChangeId(licencePositionStagedPayload).orElse(null));

    if (retainedOperation == null) {
      unstageSurrender(licencePositionStagedPayload);
      return;
    }

    restageSurrender(licencePositionStagedPayload, retainedOperation);
  }

  public Feature getSurrenderedBlockFeatureOrThrow(
      LicencePositionStagedPayload licencePositionStagedPayload,
      UUID featureId
  ) {
    return getSurrenderedBlockFeatureOrThrow(
        getCommittedPartialSurrenderOrThrow(licencePositionStagedPayload), featureId);
  }

  public Feature getSurrenderedBlockFeatureOrThrow(PartialSurrenderOperation operation, UUID featureId) {
    if (!operation.surrenderedFeatureIds().contains(featureId)) {
      throw new LmsEntityNotFoundException(
          "Block %s is not surrendered by partial surrender %s".formatted(featureId, operation.id())
      );
    }

    return featureService.getFeatureOrThrow(featureId);
  }

  public SurrenderDetails getSurrenderDetailsOrThrow(
      LicencePositionStagedPayload licencePositionStagedPayload,
      UUID featureId
  ) {
    var surrenderDetails = getCommittedPartialSurrenderOrThrow(licencePositionStagedPayload)
        .featureIdToSurrenderDetails()
        .get(featureId);

    if (surrenderDetails == null) {
      throw new LmsEntityNotFoundException(
          "No surrender detail staged for block %s on position staged payload %s"
              .formatted(featureId, licencePositionStagedPayload.getId()));
    }

    return surrenderDetails;
  }

  @Transactional
  public void setBlockSurrenderType(
      LicencePositionStagedPayload licencePositionStagedPayload,
      UUID featureId,
      BlockSurrenderType blockSurrenderType
  ) {
    var operation = getCommittedPartialSurrenderOrThrow(licencePositionStagedPayload);
    var existing = operation.featureIdToSurrenderDetails().get(featureId);

    var surrenderDetails = resolveSurrenderDetails(operation, featureId, existing, blockSurrenderType);

    applyPartialSurrender(licencePositionStagedPayload, withSurrenderDetails(operation, featureId, surrenderDetails));
  }

  @Transactional
  public void setSurrenderedFeatureIds(
      LicencePositionStagedPayload licencePositionStagedPayload,
      UUID featureId,
      Collection<UUID> surrenderedFeatureIds
  ) {
    var partialSurrenderOperation = getCommittedPartialSurrenderOrThrow(licencePositionStagedPayload);
    var existing = getSurrenderDetailsOrThrow(licencePositionStagedPayload, featureId);

    var updated = new SurrenderDetails(
        existing.type(),
        existing.commandJourneyId(),
        surrenderedFeatureIds.stream().toList()
    );

    applyPartialSurrender(licencePositionStagedPayload, withSurrenderDetails(partialSurrenderOperation, featureId, updated));
  }

  @Transactional
  public void clearSurrenderedIds(
      LicencePositionStagedPayload licencePositionStagedPayload,
      UUID featureId,
      Collection<UUID> activeFeatureIds
  ) {
    var partialSurrenderOperation = getCommittedPartialSurrenderOrThrow(licencePositionStagedPayload);
    var existing = partialSurrenderOperation.featureIdToSurrenderDetails().get(featureId);
    if (existing == null
        || existing.surrenderedFeatureIds().isEmpty()
        || existing.isSelectionUpToDate(activeFeatureIds)
    ) {
      return;
    }
    var cleared = new SurrenderDetails(existing.type(), existing.commandJourneyId(), List.of());
    applyPartialSurrender(licencePositionStagedPayload, withSurrenderDetails(partialSurrenderOperation, featureId, cleared));
  }

  public Optional<Feature> findSingleBlockNotOperatedOn(
      LicenceCorrection licenceCorrection,
      LicencePosition licencePosition,
      @Nullable LicencePositionStagedPayload licencePositionStagedPayload,
      @Nullable String changeId
  ) {
    return singleBlock(
        licencePositionSpatialService.getBlockFeaturesGoingIntoChange(licenceCorrection, licencePosition, changeId),
        correctionStagedPayloadService.blockFeatureIdsAlreadyOperatedOnForExecutedPosition(
            licenceCorrection,
            licencePosition,
            licencePositionStagedPayload,
            changeId
        )
    );
  }

  public Optional<Feature> findSingleBlockNotOperatedOn(LicencePositionStagedPayload licencePositionStagedPayload) {
    return switch (licencePositionStagedPayload.getChangeType()) {
      case UPDATE_POSITION -> findSingleBlockNotOperatedOn(
          licencePositionStagedPayload.getLicenceCorrection(),
          licencePositionStagedPayload.getTargetLicencePosition(),
          licencePositionStagedPayload,
          findStagedPartialSurrenderChangeId(licencePositionStagedPayload).orElse(null)
      );
      case ADD_POSITION -> {
        var stagedChangeId = findStagedPartialSurrenderChangeId(licencePositionStagedPayload).orElse(null);
        yield singleBlock(
            licencePositionSpatialService.getBlockFeaturesGoingIntoChange(licencePositionStagedPayload, stagedChangeId),
            licencePositionStagedPayloadService.blockFeatureIdsAlreadyOperatedOnForAddedPosition(
                licencePositionStagedPayload,
                stagedChangeId
            )
        );
      }
      case REMOVE_POSITION -> throw new IllegalStateException(
          "Licence position staged payload %s removes a position so cannot carry a partial surrender"
              .formatted(licencePositionStagedPayload.getId()));
    };
  }

  @Transactional
  public Optional<SingleBlockSurrender> stageSingleBlockCorrectionOfLiveChange(
      LicenceCorrection licenceCorrection,
      LicencePosition licencePosition,
      String liveChangeId
  ) {
    var positionStagedPayload = correctionStagedPayloadService
        .findUpdatePositionStagedPayload(licenceCorrection, licencePosition)
        .orElse(null);

    return findSingleBlockNotOperatedOn(licenceCorrection, licencePosition, positionStagedPayload, liveChangeId)
        .map(block -> {
          var operation = getCommittedPartialSurrender(positionStagedPayload)
              .map(staged -> partialSurrenderOfOnly(staged, block))
              .orElseGet(() -> partialSurrenderOfOnly(null, block));
          var committed = correctExistingPartialSurrender(
              licenceCorrection, licencePosition, liveChangeId, operation);
          return new SingleBlockSurrender(committed, block);
        });
  }

  private static Optional<Feature> singleBlock(List<Feature> blockFeatures, Set<UUID> featureIdsAlreadyOperatedOn) {
    if (blockFeatures.size() != 1 || featureIdsAlreadyOperatedOn.contains(blockFeatures.getFirst().getId())) {
      return Optional.empty();
    }
    return Optional.of(blockFeatures.getFirst());
  }

  private SurrenderDetails resolveSurrenderDetails(
      PartialSurrenderOperation operation,
      UUID featureId,
      @Nullable SurrenderDetails existing,
      BlockSurrenderType blockSurrenderType
  ) {
    // A migrated block re-confirmed as the type it already has still needs a journey making, so having one is part
    // of what counts as unchanged.
    var unchangedType = existing != null && existing.type() == blockSurrenderType && existing.hasCommandJourney();

    var commandJourneyId = unchangedType
        ? existing.commandJourneyId()
        : commandJourneyService
            .createAndAssignCommandJourney(List.of(getSurrenderedBlockFeatureOrThrow(operation, featureId)))
            .getId();

    return new SurrenderDetails(
        blockSurrenderType,
        commandJourneyId,
        surrenderedFeatureIdsFor(existing, featureId, blockSurrenderType)
    );
  }

  private static List<UUID> surrenderedFeatureIdsFor(
      @Nullable SurrenderDetails existing,
      UUID featureId,
      BlockSurrenderType blockSurrenderType
  ) {
    if (blockSurrenderType == BlockSurrenderType.FULL_SURRENDER) {
      return List.of(featureId);
    }
    return existing != null && existing.type() == blockSurrenderType ? existing.surrenderedFeatureIds() : List.of();
  }

  private PartialSurrenderOperation withSurrenderDetails(
      PartialSurrenderOperation operation,
      UUID featureId,
      SurrenderDetails surrenderDetails
  ) {
    var featureIdToSurrenderDetails = new HashMap<>(operation.featureIdToSurrenderDetails());
    featureIdToSurrenderDetails.put(featureId, surrenderDetails);

    return LicenceOperation.newPartialSurrenderOperation()
        .withSurrenderDate(operation.surrenderDate())
        .withSurrenderedFeatureIds(operation.surrenderedFeatureIds())
        .withSurrenderDetails(featureIdToSurrenderDetails)
        .build();
  }

  private PartialSurrenderOperation withRetainedFeatureIds(PartialSurrenderOperation operation) {
    var featureIdToSurrenderDetails = operation.featureIdToSurrenderDetails().entrySet().stream()
        .collect(Collectors.toMap(
            Map.Entry::getKey,
            entry -> entry.getValue().withRetainedFeatureIds(getRetainedFeatureIds(entry.getValue()))
        ));

    return LicenceOperation.newPartialSurrenderOperation()
        .withSurrenderDate(operation.surrenderDate())
        .withSurrenderedFeatureIds(operation.surrenderedFeatureIds())
        .withSurrenderDetails(featureIdToSurrenderDetails)
        .build();
  }

  private PartialSurrenderOperation getPartialSurrenderForChangeOrThrow(LicencePositionChangeType change) {
    return licencePositionStagedPayloadService.findStagedChangeOperation(change, PartialSurrenderOperation.class)
        .orElseThrow(() -> new IllegalStateException(NOT_A_PARTIAL_SURRENDER.formatted(change.changeId())));
  }

  private void removeStagedPartialSurrender(LicencePositionStagedPayload licencePositionStagedPayload) {
    var payload = licencePositionStagedPayload.getPayload();
    var remainingChanges = LicencePositionChangeOperationUtil.removeChangesOf(
        payload.changes(), PartialSurrenderOperation.class);

    if (remainingChanges.isEmpty() && positionDateAndOrderUnchanged(licencePositionStagedPayload)) {
      licencePositionStagedPayloadService.delete(licencePositionStagedPayload);
      return;
    }

    licencePositionStagedPayload.setPayload(LicencePositionPayload.withChanges(payload, remainingChanges));
    licencePositionStagedPayloadService.save(licencePositionStagedPayload);
  }

  private LicencePositionStagedPayload applyPartialSurrender(
      LicencePositionStagedPayload licencePositionStagedPayload,
      PartialSurrenderOperation operation
  ) {
    deleteOrphanedCommandJourneys(licencePositionStagedPayload, operation);

    var staged = getCommittedPartialSurrender(licencePositionStagedPayload);
    var correctedLiveChangeId = findCorrectedLiveChangeId(licencePositionStagedPayload);
    var processedOperation = processPartialSurrender(
        licencePositionStagedPayload.getLicenceCorrection(),
        licencePositionStagedPayload.getPositionId(),
        findStagedPartialSurrenderChangeId(licencePositionStagedPayload).orElse(null),
        withRetainedFeatureIds(operation),
        () -> staged
    );
    staged.ifPresent(stagedSurrender -> deleteCorrectionOwnedFeatures(
        stagedSurrender,
        processedOperation,
        correctedLiveChangeId.orElse(null))
    );

    if (correctedLiveChangeId.isPresent()) {
      var payload = licencePositionStagedPayload.getPayload();
      var changes = LicencePositionChangeOperationUtil.replaceOperation(
          payload.changes(),
          PartialSurrenderOperation.class,
          processedOperation
      );
      licencePositionStagedPayload.setPayload(LicencePositionPayload.withChanges(payload, changes));
      return licencePositionStagedPayloadService.save(licencePositionStagedPayload);
    }

    return replaceStagedSurrender(licencePositionStagedPayload, List.of(processedOperation));
  }

  private void restageSurrender(
      LicencePositionStagedPayload licencePositionStagedPayload,
      PartialSurrenderOperation retainedSurrender
  ) {
    var payload = licencePositionStagedPayload.getPayload();
    var stagedSurrender = LicencePositionChangeOperationUtil.findChange(
        payload.changes(),
        PartialSurrenderOperation.class
    );

    if (stagedSurrender.orElse(null) instanceof UpdateChangeOperations) {
      licencePositionStagedPayload.setPayload(
          LicencePositionPayload.withChanges(
              payload,
              LicencePositionChangeOperationUtil.replaceOperation(
                  payload.changes(),
                  PartialSurrenderOperation.class,
                  retainedSurrender
              )
          )
      );
      licencePositionStagedPayloadService.save(licencePositionStagedPayload);
      return;
    }

    replaceStagedSurrender(licencePositionStagedPayload, List.of(retainedSurrender));
  }

  private LicencePositionStagedPayload replaceStagedSurrender(
      LicencePositionStagedPayload licencePositionStagedPayload,
      List<PartialSurrenderOperation> operations
  ) {
    if (licencePositionStagedPayload.getTargetLicencePosition() != null) {
      return correctionStagedPayloadService.replaceAddChangeForExecutedPosition(
          licencePositionStagedPayload,
          PartialSurrenderOperation.class,
          CorrectionStagedPayloadService.replaceAllOperations(),
          operations
      );
    }

    return licencePositionStagedPayloadService.replaceAddChangeFor(
        licencePositionStagedPayload,
        PartialSurrenderOperation.class,
        operations
    );
  }

  private void unstageSurrender(LicencePositionStagedPayload licencePositionStagedPayload) {
    var stagedSurrender = LicencePositionChangeOperationUtil.findChange(
        licencePositionStagedPayload.getPayload().changes(),
        PartialSurrenderOperation.class
    );

    if (stagedSurrender.orElse(null) instanceof UpdateChangeOperations updateChange) {
      var liveChange = licencePositionChangeService.getByIdOrThrow(UUID.fromString(updateChange.changeId()));

      licencePositionStagedPayloadService.dropStagedChange(licencePositionStagedPayload, updateChange.changeId());
      correctionStagedPayloadService.stageChangesOnPosition(
          licencePositionStagedPayload.getLicenceCorrection(),
          liveChange.getLicencePosition().getId(),
          List.of(LicencePositionChangeType.removeChange().withChangeId(updateChange.changeId()).build())
      );
      return;
    }

    licencePositionStagedPayloadService.replaceAddChangeFor(
        licencePositionStagedPayload,
        PartialSurrenderOperation.class,
        List.of()
    );
  }

  /**
   * Works out what surrendering each block does to its subareas and the retained area.
   * @param changeId null when surrender not yet staged
   */
  private PartialSurrenderOperation processPartialSurrender(
      LicenceCorrection licenceCorrection,
      UUID licencePositionId,
      @Nullable String changeId,
      PartialSurrenderOperation operation,
      Supplier<Optional<PartialSurrenderOperation>> previousSurrender
  ) {
    var previous = previousSurrender.get();
    var previousStates = previous.map(PartialSurrenderOperation::surrenderStateByFeatureId).orElse(Map.of());
    var states = operation.surrenderStateByFeatureId();

    var blockIdToProcessedSurrenderDetails = operation
        .featureIdToSurrenderDetails()
        .entrySet()
        .stream()
        .collect(Collectors.toMap(Map.Entry::getKey, entry -> {
          var blockFeatureId = entry.getKey();

          var previousDetails = Objects.equals(previousStates.get(blockFeatureId), states.get(blockFeatureId))
              ? previous.orElseThrow().featureIdToSurrenderDetails().get(blockFeatureId)
              : null;

          var retainedFeatureIds = entry.getValue().retainedFeatureIds();
          UUID mergedRetainedFeatureId;
          if (!entry.getValue().hasCommandJourney() || retainedFeatureIds.size() < 2) {
            mergedRetainedFeatureId = null;
          } else if (previousDetails != null
              && previousDetails.mergedRetainedFeatureId() != null
              && Set.copyOf(retainedFeatureIds).equals(Set.copyOf(previousDetails.retainedFeatureIds()))
          ) {
            mergedRetainedFeatureId = previousDetails.mergedRetainedFeatureId();
          } else {
            //TODO (LMS2-266 & LMS2-170): ensure feature name has correct suffix (currently: mergeResult_XXXX)
            mergedRetainedFeatureId = mergeOperatorService
                .mergePolygons(featureService.getFeaturesByIds(retainedFeatureIds))
                .getId();
          }
          var surrenderDetails = entry.getValue().withMergedRetainedFeatureId(mergedRetainedFeatureId);

          if (!licenceCorrection.getLicence().getType().isProduction()) {
            return surrenderDetails;
          }

          return partialSurrenderSubareaService.processSubareas(
              licenceCorrection,
              licencePositionId,
              changeId,
              blockFeatureId,
              surrenderDetails,
              surrenderDetails.outputRetainedFeatureIds(),
              previousDetails
          );
        }));

    var processedOperation = LicenceOperation.newPartialSurrenderOperation()
        .withSurrenderDate(operation.surrenderDate())
        .withSurrenderedFeatureIds(operation.surrenderedFeatureIds())
        .withSurrenderDetails(blockIdToProcessedSurrenderDetails)
        .build();

    recordCreatedGisArtefacts(licenceCorrection, processedOperation, previous.orElse(null));
    return processedOperation;
  }

  /**
   * Records the journeys and features (split parts, merged retained features and output subareas) the correction
   * created, so they can be cleaned up on apply or cancel.
   * @param previousSurrender null when there is no previous surrender
   */
  private void recordCreatedGisArtefacts(
      LicenceCorrection licenceCorrection,
      PartialSurrenderOperation processedSurrender,
      @Nullable PartialSurrenderOperation previousSurrender
  ) {
    correctionOwnedGisArtefactService.recordCommandJourneys(licenceCorrection, commandJourneyIdsOf(processedSurrender));

    var createdFeatureIds = new HashSet<>(processedSurrender.createdFeatureIds());

    if (previousSurrender != null) {
      createdFeatureIds.removeAll(previousSurrender.createdFeatureIds());
    }

    correctionOwnedGisArtefactService.recordFeatures(licenceCorrection, createdFeatureIds);
  }

  /**
   * Deletes features owned by the correction.
   * @param replacementSurrender null when the staged surrender is discarded outright
   * @param liveChangeId null when the staged change is a new add
   */
  private void deleteCorrectionOwnedFeatures(
      PartialSurrenderOperation stagedSurrender,
      @Nullable PartialSurrenderOperation replacementSurrender,
      @Nullable String liveChangeId
  ) {
    var orphanedFeatureIds = new HashSet<>(croppedSubareaFeatureIdsOf(stagedSurrender));
    orphanedFeatureIds.addAll(mergedRetainedFeatureIdsOf(stagedSurrender));

    if (orphanedFeatureIds.isEmpty()) {
      return;
    }

    if (replacementSurrender != null) {
      orphanedFeatureIds.removeAll(croppedSubareaFeatureIdsOf(replacementSurrender));
      orphanedFeatureIds.removeAll(mergedRetainedFeatureIdsOf(replacementSurrender));
    }
    if (liveChangeId != null) {
      orphanedFeatureIds.removeAll(croppedSubareaFeatureIdsOf(getLiveSurrenderOrThrow(liveChangeId)));
    }

    deleteFeatures(orphanedFeatureIds);
  }

  private void deleteFeatures(Set<UUID> featureIds) {
    if (!featureIds.isEmpty()) {
      commandJourneyService.deleteFeaturesNotHeldByAJourney(featureService.getFeaturesByIds(featureIds));
    }
  }

  private void deleteOrphanedCommandJourneys(
      LicencePositionStagedPayload licencePositionStagedPayload,
      PartialSurrenderOperation newOperation
  ) {
    getCommittedPartialSurrender(licencePositionStagedPayload).ifPresent(staged -> {
      var retainedCommandJourneyIds = commandJourneyIdsOf(newOperation);
      commandJourneyIdsOf(staged).stream()
          .filter(commandJourneyId -> !retainedCommandJourneyIds.contains(commandJourneyId))
          .forEach(commandJourneyService::deleteCommandJourney);
    });
  }

  private void deleteCommandJourneysForRemovedBlocks(
      Map<UUID, SurrenderDetails> featureIdToSurrenderDetails,
      Predicate<UUID> retainFeatureId
  ) {
    featureIdToSurrenderDetails.entrySet().stream()
        .filter(entry -> !retainFeatureId.test(entry.getKey()))
        .filter(entry -> entry.getValue().hasCommandJourney())
        .map(entry -> entry.getValue().commandJourneyId())
        .forEach(commandJourneyService::deleteCommandJourney);
  }

  private void deleteCorrectionOwnedJourneysAndFeatures(
      PartialSurrenderOperation stagedSurrender,
      @Nullable String liveChangeId
  ) {
    commandJourneyIdsOf(stagedSurrender).forEach(commandJourneyService::deleteCommandJourney);
    deleteCorrectionOwnedFeatures(stagedSurrender, null, liveChangeId);
  }

  public List<UUID> getRetainedFeatureIds(SurrenderDetails surrenderDetails) {
    if (surrenderDetails.type() == BlockSurrenderType.FULL_SURRENDER) {
      return List.of();
    }

    if (!surrenderDetails.hasCommandJourney()) {
      return surrenderDetails.retainedFeatureIds();
    }

    if (surrenderDetails.surrenderedFeatureIds().isEmpty()) {
      return List.of();
    }

    var surrenderedFeatureIds = Set.copyOf(surrenderDetails.surrenderedFeatureIds());
    return commandJourneyService.getActiveFeatures(surrenderDetails.commandJourneyId()).stream()
        .filter(feature -> !surrenderedFeatureIds.contains(feature.getId()))
        .sorted(Comparator.comparing(Feature::getFeatureName))
        .map(Feature::getId)
        .toList();
  }

  public PartialSurrenderOperation toExecutedSurrender(PartialSurrenderOperation stagedSurrender) {
    var executedSurrenderDetails = stagedSurrender.featureIdToSurrenderDetails().entrySet().stream()
        .collect(Collectors.toMap(
            Map.Entry::getKey,
            entry -> {
              var surrenderDetails = entry.getValue();
              return new SurrenderDetails(
                  surrenderDetails.type(),
                  null,
                  surrenderDetails.surrenderedFeatureIds(),
                  surrenderDetails.outputRetainedFeatureIds(),
                  surrenderDetails.retainedFeatureIdToSubareas(),
                  null
              );
            })
        );

    return LicenceOperation.newPartialSurrenderOperation()
        .withSurrenderDate(stagedSurrender.surrenderDate())
        .withSurrenderedFeatureIds(stagedSurrender.surrenderedFeatureIds())
        .withSurrenderDetails(executedSurrenderDetails)
        .build();
  }

  @Transactional
  public void setFeatureDates(
      PartialSurrenderOperation surrender,
      LocalDate positionDate
  ) {
    var createdFeatureIds = surrender.createdFeatureIds();
    var endedFeatureIds = surrender.endedFeatureIds();
    var featureIds = new HashSet<>(createdFeatureIds);
    featureIds.addAll(endedFeatureIds);

    featureService.getFeaturesByIds(featureIds).forEach(feature -> {
      if (createdFeatureIds.contains(feature.getId())) {
        feature.setStartDate(positionDate);
      }
      if (endedFeatureIds.contains(feature.getId())) {
        feature.setEndDate(positionDate);
      }
      featureService.saveFeature(feature);
    });
  }

  @Transactional
  public void revertFeatures(
      PartialSurrenderOperation surrender,
      Set<UUID> stillCreatedFeatureIds
  ) {
    var noLongerCreatedFeatureIds = new HashSet<>(surrender.createdFeatureIds());
    noLongerCreatedFeatureIds.removeAll(stillCreatedFeatureIds);
    var reopenedFeatureIds = new HashSet<>(surrender.endedFeatureIds());
    reopenedFeatureIds.removeAll(noLongerCreatedFeatureIds);

    if (!noLongerCreatedFeatureIds.isEmpty()) {
      featureService.deleteAll(featureService.getFeaturesByIds(noLongerCreatedFeatureIds));
    }

    featureService.getFeaturesByIds(reopenedFeatureIds).forEach(feature -> {
      feature.setEndDate(null);
      featureService.saveFeature(feature);
    });
  }

  public static Set<UUID> commandJourneyIdsOf(PartialSurrenderOperation surrender) {
    return surrender.featureIdToSurrenderDetails().values().stream()
        .filter(SurrenderDetails::hasCommandJourney)
        .map(SurrenderDetails::commandJourneyId)
        .collect(Collectors.toCollection(LinkedHashSet::new));
  }

  private static Set<UUID> croppedSubareaFeatureIdsOf(PartialSurrenderOperation surrender) {
    return surrender.featureIdToSurrenderDetails().values().stream()
        .flatMap(details -> details.croppedSubareaFeatureIds().stream())
        .collect(Collectors.toCollection(LinkedHashSet::new));
  }

  private static Set<UUID> mergedRetainedFeatureIdsOf(PartialSurrenderOperation surrender) {
    return surrender.featureIdToSurrenderDetails().values().stream()
        .map(SurrenderDetails::mergedRetainedFeatureId)
        .filter(Objects::nonNull)
        .collect(Collectors.toCollection(LinkedHashSet::new));
  }
}
