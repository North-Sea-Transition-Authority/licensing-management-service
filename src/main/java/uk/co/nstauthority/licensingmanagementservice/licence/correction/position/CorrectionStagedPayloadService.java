package uk.co.nstauthority.licensingmanagementservice.licence.correction.position;

import jakarta.annotation.Nullable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uk.co.nstauthority.licensingmanagementservice.exception.LmsEntityNotFoundException;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrection;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenceOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionService;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChange;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChangeService;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.util.LicencePositionChangeOperationUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.util.LicencePositionChangeUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.PositionChange;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadChangeType;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadRepository;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadService;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.LicencePositionChangeType;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.CreateLicencePositionPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.LicencePositionPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.UpdateLicencePositionPayload;

/**
 * Licence position staged payload operations scoped to a licence correction. Operations on a staged payload that do
 * not depend on the correction are on {@link LicencePositionStagedPayloadService}.
 */
@Service
public class CorrectionStagedPayloadService {

  private final LicencePositionStagedPayloadRepository licencePositionStagedPayloadRepository;
  private final LicencePositionStagedPayloadService licencePositionStagedPayloadService;
  private final LicencePositionChangeService licencePositionChangeService;
  private final LicencePositionService licencePositionService;

  public CorrectionStagedPayloadService(
      LicencePositionStagedPayloadRepository licencePositionStagedPayloadRepository,
      LicencePositionStagedPayloadService licencePositionStagedPayloadService,
      LicencePositionChangeService licencePositionChangeService,
      LicencePositionService licencePositionService
  ) {
    this.licencePositionStagedPayloadRepository = licencePositionStagedPayloadRepository;
    this.licencePositionStagedPayloadService = licencePositionStagedPayloadService;
    this.licencePositionChangeService = licencePositionChangeService;
    this.licencePositionService = licencePositionService;
  }

  public Optional<LicencePositionStagedPayload> findUpdatePositionStagedPayload(
      LicenceCorrection licenceCorrection,
      LicencePosition licencePosition
  ) {
    return licencePositionStagedPayloadRepository.findByLicenceCorrectionAndTargetLicencePositionAndChangeType(
        licenceCorrection, licencePosition, LicencePositionStagedPayloadChangeType.UPDATE_POSITION);
  }

  @Transactional
  public UUID addNewPosition(
      LicenceCorrection licenceCorrection,
      LocalDate positionDate,
      String correctionReference
  ) {
    return saveNewPosition(licenceCorrection, positionDate, correctionReference, UUID.randomUUID());
  }

  @Transactional
  public UUID addNewPosition(
      LicenceCorrection licenceCorrection,
      LocalDate positionDate,
      String correctionReference,
      UUID licenceTransactionId
  ) {
    return saveNewPosition(licenceCorrection, positionDate, correctionReference, licenceTransactionId);
  }

  private UUID saveNewPosition(
      LicenceCorrection licenceCorrection,
      LocalDate positionDate,
      String correctionReference,
      UUID licenceTransactionId
  ) {
    var newLicencePositionId = UUID.randomUUID().toString();
    var effectiveDateOrder = determineEffectiveDateOrder(licenceCorrection, positionDate);

    var payload = LicencePositionPayload.newCreateLicencePositionPayload()
        .withLicencePositionId(newLicencePositionId)
        .withLicenceTransactionId(licenceTransactionId.toString())
        .withEffectiveDate(positionDate)
        .withEffectiveDateOrder(effectiveDateOrder)
        .withCorrectionReference(correctionReference)
        .withChanges(List.of())
        .build();

    var positionStagedPayload = new LicencePositionStagedPayload();
    positionStagedPayload.setLicenceCorrection(licenceCorrection);
    positionStagedPayload.setChangeType(LicencePositionStagedPayloadChangeType.ADD_POSITION);
    positionStagedPayload.setTargetLicencePosition(null);
    positionStagedPayload.setPayload(payload);

    licencePositionStagedPayloadRepository.save(positionStagedPayload);

    return UUID.fromString(newLicencePositionId);
  }

  @Transactional
  public void removeExecutedPosition(LicenceCorrection licenceCorrection, LicencePosition licencePosition) {
    if (licencePosition.getStatus() != LicencePositionStatus.EXECUTED) {
      throw new IllegalStateException(
          "Cannot remove licence position %s as it is not executed"
              .formatted(licencePosition.getId()));
    }

    if (!canRemovePosition(licenceCorrection, licencePosition)) {
      throw new IllegalStateException(
          "Cannot remove licence position %s as it is already marked for removal in correction %s"
              .formatted(licencePosition.getId(), licenceCorrection.getId()));
    }

    licencePositionStagedPayloadRepository
        .findByLicenceCorrectionAndTargetLicencePositionAndChangeType(
            licenceCorrection,
            licencePosition,
            LicencePositionStagedPayloadChangeType.UPDATE_POSITION
        )
        .ifPresent(licencePositionStagedPayloadRepository::delete);

    var licencePositionStagedPayload = new LicencePositionStagedPayload();
    licencePositionStagedPayload.setLicenceCorrection(licenceCorrection);
    licencePositionStagedPayload.setChangeType(LicencePositionStagedPayloadChangeType.REMOVE_POSITION);
    licencePositionStagedPayload.setTargetLicencePosition(licencePosition);
    licencePositionStagedPayloadRepository.save(licencePositionStagedPayload);
  }

  public boolean canRemovePosition(LicenceCorrection licenceCorrection, LicencePosition licencePosition) {
    return licencePosition.getStatus() == LicencePositionStatus.EXECUTED
        && !isPositionRemovedInCorrection(licenceCorrection, licencePosition);
  }

  public boolean isPositionRemovedInCorrection(LicenceCorrection licenceCorrection, LicencePosition licencePosition) {
    return licencePositionStagedPayloadRepository
        .existsByLicenceCorrectionAndTargetLicencePositionAndChangeType(
            licenceCorrection,
            licencePosition,
            LicencePositionStagedPayloadChangeType.REMOVE_POSITION
        );
  }

  @Transactional
  public void reinstateDeletedPositionStagedPayload(LicenceCorrection licenceCorrection, LicencePosition licencePosition) {
    if (!canReinstateDeletedPositionStagedPayload(licenceCorrection, licencePosition)) {
      throw new IllegalStateException(
          "Cannot reinstate licence position %s as it is not marked for removal in correction %s"
              .formatted(licencePosition.getId(), licenceCorrection.getId()));
    }

    var removePositionStagedPayload = licencePositionStagedPayloadRepository
        .findByLicenceCorrectionAndTargetLicencePositionAndChangeType(
            licenceCorrection,
            licencePosition,
            LicencePositionStagedPayloadChangeType.REMOVE_POSITION
        )
        .orElseThrow(() -> new IllegalStateException(
            "No REMOVE_POSITION staged payload found for licence position %s in correction %s"
                .formatted(licencePosition.getId(), licenceCorrection.getId())));

    licencePositionStagedPayloadRepository.delete(removePositionStagedPayload);
  }

  public boolean canReinstateDeletedPositionStagedPayload(
      LicenceCorrection licenceCorrection,
      LicencePosition licencePosition
  ) {
    return isPositionRemovedInCorrection(licenceCorrection, licencePosition);
  }

  public List<LicencePositionStagedPayload> getPositionStagedPayloads(LicenceCorrection licenceCorrection) {
    return licencePositionStagedPayloadRepository.findByLicenceCorrection(licenceCorrection);
  }

  public List<LicencePositionStagedPayload> getAddedLicencePositionStagedPayloads(LicenceCorrection licenceCorrection) {
    return licencePositionStagedPayloadRepository
        .findByLicenceCorrectionAndChangeType(licenceCorrection, LicencePositionStagedPayloadChangeType.ADD_POSITION);
  }

  public Optional<LicencePositionStagedPayload> findFirstAddedPositionStagedPayload(
      LicenceCorrection licenceCorrection,
      UUID licencePositionId
  ) {
    return getAddedLicencePositionStagedPayloads(licenceCorrection)
        .stream()
        .filter(positionStagedPayload -> ((CreateLicencePositionPayload) positionStagedPayload.getPayload())
            .licencePositionId().equals(licencePositionId.toString()))
        .findFirst();
  }

  public boolean isCorrectionReferenceInUse(LicenceCorrection licenceCorrection, String correctionReference) {
    return getAddedLicencePositionStagedPayloads(licenceCorrection)
        .stream()
        .map(LicencePositionStagedPayload::getPayload)
        .filter(CreateLicencePositionPayload.class::isInstance)
        .map(CreateLicencePositionPayload.class::cast)
        .map(CreateLicencePositionPayload::correctionReference)
        .anyMatch(existingReference -> existingReference.equalsIgnoreCase(correctionReference));
  }

  @Transactional
  public LicencePositionStagedPayload correctPositionDate(
      LicenceCorrection licenceCorrection,
      LicencePosition licencePosition,
      LocalDate correctPositionDate
  ) {
    var existingPositionStagedPayload = licencePositionStagedPayloadRepository
        .findByLicenceCorrectionAndTargetLicencePositionAndChangeType(
            licenceCorrection, licencePosition, LicencePositionStagedPayloadChangeType.UPDATE_POSITION
        );

    var effectiveDateOrder = determineEffectiveDateOrder(licenceCorrection, correctPositionDate, licencePosition.getId());

    LicencePositionStagedPayload positionStagedPayload;
    UpdateLicencePositionPayload payload;

    if (existingPositionStagedPayload.isPresent()) {
      positionStagedPayload = existingPositionStagedPayload.get();
      var existingPayload = (UpdateLicencePositionPayload) positionStagedPayload.getPayload();

      payload = LicencePositionPayload.newUpdateLicencePositionPayload()
          .withEffectiveDate(correctPositionDate)
          .withEffectiveDateOrder(effectiveDateOrder)
          .withCorrectionReference(existingPayload.correctionReference())
          .withChanges(existingPayload.changes())
          .build();
    } else {
      positionStagedPayload = new LicencePositionStagedPayload();
      positionStagedPayload.setLicenceCorrection(licenceCorrection);
      positionStagedPayload.setTargetLicencePosition(licencePosition);
      positionStagedPayload.setChangeType(LicencePositionStagedPayloadChangeType.UPDATE_POSITION);

      payload = LicencePositionPayload.newUpdateLicencePositionPayload()
          .withEffectiveDate(correctPositionDate)
          .withEffectiveDateOrder(effectiveDateOrder)
          .withCorrectionReference(licenceCorrection.getCorrectionReference())
          .withChanges(List.of())
          .build();
    }

    positionStagedPayload.setPayload(payload);

    return licencePositionStagedPayloadRepository.save(positionStagedPayload);
  }

  public LicencePositionStagedPayload getOrBuildUpdatePositionStagedPayload(
      LicenceCorrection licenceCorrection,
      LicencePosition licencePosition
  ) {
    return findUpdatePositionStagedPayload(licenceCorrection, licencePosition)
        .orElseGet(() -> newUpdatePositionStagedPayload(licenceCorrection, licencePosition));
  }

  /**
   * The position staged payload that changes to the position are staged on, if there is one yet: the staged position's own
   * ADD_POSITION staged payload, or the executed position's UPDATE_POSITION staged payload once the correction has
   * changed it.
   */
  public Optional<LicencePositionStagedPayload> findPositionStagedPayload(CorrectionPosition correctionPosition) {
    return switch (correctionPosition) {
      case CorrectionPosition.Executed(var licenceCorrection, var licencePosition) ->
          findUpdatePositionStagedPayload(licenceCorrection, licencePosition);
      case CorrectionPosition.Staged(var licencePositionStagedPayload) -> Optional.of(licencePositionStagedPayload);
    };
  }

  /**
   * The position staged payload that changes to the position are staged on: the staged position's own ADD_POSITION staged
   * payload, or the executed position's UPDATE_POSITION staged payload, built but not saved if the correction has not
   * changed it yet.
   */
  public LicencePositionStagedPayload getOrBuildPositionStagedPayload(CorrectionPosition correctionPosition) {
    return switch (correctionPosition) {
      case CorrectionPosition.Executed(var licenceCorrection, var licencePosition) ->
          getOrBuildUpdatePositionStagedPayload(licenceCorrection, licencePosition);
      case CorrectionPosition.Staged(var licencePositionStagedPayload) -> licencePositionStagedPayload;
    };
  }

  public LicencePositionStagedPayload getOrBuildPositionStagedPayload(
      LicenceCorrection licenceCorrection,
      UUID licencePositionId
  ) {
    return findFirstAddedPositionStagedPayload(licenceCorrection, licencePositionId)
        .orElseGet(() -> getOrBuildUpdatePositionStagedPayload(
            licenceCorrection,
            licencePositionService.getPositionForLicence(licenceCorrection.getLicence(), licencePositionId)
        ));
  }

  @Transactional
  public LicencePositionStagedPayload stageChangesOnPosition(
      LicenceCorrection licenceCorrection,
      UUID licencePositionId,
      List<LicencePositionChangeType> changesToStage
  ) {
    var positionStagedPayload = getOrBuildPositionStagedPayload(licenceCorrection, licencePositionId);
    var payload = positionStagedPayload.getPayload();

    var changes = new ArrayList<>(payload.changes());
    changes.addAll(changesToStage);

    positionStagedPayload.setPayload(LicencePositionPayload.withChanges(payload, changes));
    return licencePositionStagedPayloadRepository.save(positionStagedPayload);
  }

  /**
   * Stages the removal of an executed change, replacing any correction this licence correction had already
   * staged against that same change. A staged change order for the removed change is left in place.
   */
  @Transactional
  public void stageRemovalOfExecutedChange(
      LicenceCorrection licenceCorrection,
      LicencePosition licencePosition,
      String changeId
  ) {
    var positionStagedPayload = getOrBuildUpdatePositionStagedPayload(licenceCorrection, licencePosition);
    var payload = positionStagedPayload.getPayload();

    var changes = new ArrayList<>(LicencePositionChangeType.removeChangesById(payload.changes(), changeId));
    changes.add(LicencePositionChangeType.removeChange().withChangeId(changeId).build());

    positionStagedPayload.setPayload(LicencePositionPayload.withChanges(payload, changes));
    licencePositionStagedPayloadRepository.save(positionStagedPayload);
  }

  /**
   * Drops every change this licence correction has staged against an executed position that carries the operation
   * type, for operations a position holds at most one of.
   */
  @Transactional
  public void dropStagedChangesOf(
      LicenceCorrection licenceCorrection,
      LicencePosition licencePosition,
      Class<? extends LicenceOperation> operationType
  ) {
    findUpdatePositionStagedPayload(licenceCorrection, licencePosition).ifPresent(positionStagedPayload -> {
      var payload = positionStagedPayload.getPayload();
      var changes = LicencePositionChangeOperationUtil.removeChangesOf(payload.changes(), operationType);

      positionStagedPayload.setPayload(LicencePositionPayload.withChanges(payload, changes));
      licencePositionStagedPayloadRepository.save(positionStagedPayload);
    });
  }

  public LocalDate getEffectivePositionDate(CorrectionPosition correctionPosition) {
    return switch (correctionPosition) {
      case CorrectionPosition.Executed(var licenceCorrection, var licencePosition) ->
          getEffectivePositionDate(licenceCorrection, licencePosition);
      case CorrectionPosition.Staged(var licencePositionStagedPayload) ->
          licencePositionStagedPayloadService.resolveEffectiveDate(licencePositionStagedPayload);
    };
  }

  public LocalDate getEffectivePositionDate(
      LicenceCorrection licenceCorrection,
      LicencePosition licencePosition
  ) {
    return findUpdatePositionStagedPayload(licenceCorrection, licencePosition)
        .map(licencePositionStagedPayloadService::resolveEffectiveDate)
        .orElseGet(licencePosition::getPositionDate);
  }

  public LicencePositionStagedPayload newUpdatePositionStagedPayload(
      LicenceCorrection licenceCorrection,
      LicencePosition licencePosition
  ) {
    var positionStagedPayload = new LicencePositionStagedPayload();
    positionStagedPayload.setLicenceCorrection(licenceCorrection);
    positionStagedPayload.setChangeType(LicencePositionStagedPayloadChangeType.UPDATE_POSITION);
    positionStagedPayload.setTargetLicencePosition(licencePosition);
    positionStagedPayload.setPayload(LicencePositionPayload.newUpdateLicencePositionPayload()
        .withCorrectionReference(licenceCorrection.getCorrectionReference())
        .withChanges(List.of())
        .build());
    return positionStagedPayload;
  }

  public LicencePositionStagedPayload getPositionStagedPayloadContainingChange(
      LicenceCorrection licenceCorrection,
      String changeId
  ) {
    return licencePositionStagedPayloadRepository.findByLicenceCorrection(licenceCorrection)
        .stream()
        .filter(positionStagedPayload -> containsChange(positionStagedPayload, changeId))
        .findFirst()
        .orElseThrow(() -> new LmsEntityNotFoundException(
            "No position staged payload containing change with id %s found for licence correction %s"
                .formatted(changeId, licenceCorrection.getId())));
  }

  public List<OrderablePosition> getOrderableSameDatePositions(
      LicenceCorrection licenceCorrection,
      UUID positionId
  ) {
    var allOrderablePositions = OrderablePositionUtil.toOrderablePositions(loadCorrectionPositions(licenceCorrection));
    return OrderablePositionUtil.sameDatePositions(allOrderablePositions, positionId);
  }

  public List<OrderablePosition> getOrderablePositionsOnDate(
      LicenceCorrection licenceCorrection,
      LocalDate positionDate
  ) {
    return positionsOnDate(
        OrderablePositionUtil.toOrderablePositions(loadCorrectionPositions(licenceCorrection)),
        positionDate
    );
  }

  public SameTransactionPositionLookup findSameTransactionPositionOnDate(
      LicenceCorrection licenceCorrection,
      UUID sourcePositionId,
      LocalDate positionDate
  ) {
    var correctionPositions = loadCorrectionPositions(licenceCorrection);
    var transactionIdsByPositionId = transactionIdsByPositionId(correctionPositions);

    var transactionId = Optional.ofNullable(transactionIdsByPositionId.get(sourcePositionId))
        .orElseThrow(() -> new LmsEntityNotFoundException("licencePosition", sourcePositionId));

    var matchingPositionId = positionsOnDate(OrderablePositionUtil.toOrderablePositions(correctionPositions), positionDate)
        .stream()
        .map(OrderablePosition::id)
        .filter(positionId -> !positionId.equals(sourcePositionId))
        .filter(positionId -> transactionId.equals(transactionIdsByPositionId.get(positionId)))
        .findFirst()
        .orElse(null);

    return new SameTransactionPositionLookup(transactionId, matchingPositionId);
  }

  public List<OrderablePosition> getOrderableDatePositions(
      LicenceCorrection licenceCorrection
  ) {
    return OrderablePositionUtil.toOrderablePositions(loadCorrectionPositions(licenceCorrection))
        .stream()
        .sorted(Comparator.comparing(OrderablePosition::effectiveDate)
            .thenComparingInt(OrderablePosition::effectiveDateOrder))
        .toList();
  }

  public OrderablePosition getOrderableDatePosition(
      LicenceCorrection licenceCorrection,
      UUID positionId
  ) {
    return getOrderableDatePositions(licenceCorrection)
        .stream()
        .filter(position -> position.id().equals(positionId))
        .findFirst()
        .orElseThrow(() -> new LmsEntityNotFoundException("licencePosition", positionId));
  }

  @Transactional
  public void correctPositionOrder(
      LicenceCorrection licenceCorrection,
      UUID movedPositionId,
      UUID targetPositionId,
      PositionMoveDirection direction
  ) {
    var correctionPositions = loadCorrectionPositions(licenceCorrection);

    var positionIds = OrderablePositionUtil.sameDatePositions(
            OrderablePositionUtil.toOrderablePositions(correctionPositions), movedPositionId)
        .stream().map(OrderablePosition::id).toList();

    if (!positionIds.contains(movedPositionId)) {
      throw new IllegalArgumentException(
          "Cannot move position %s as it is not orderable on the same date".formatted(movedPositionId));
    }
    if (movedPositionId.equals(targetPositionId) || !positionIds.contains(targetPositionId)) {
      throw new IllegalArgumentException(
          "Cannot move position %s relative to position %s as they are not orderable on the same date"
              .formatted(movedPositionId, targetPositionId));
    }

    var reorderedIds = PositionOrderingUtil.moveRelativeTo(positionIds, movedPositionId, targetPositionId, direction);

    var executedPositionsById = correctionPositions.executedPositions()
        .stream()
        .collect(Collectors.toMap(LicencePosition::getId, Function.identity()));
    var addedStagedPayloadsByPositionId = correctionPositions.addStagedPayloads()
        .stream()
        .collect(Collectors.toMap(
            positionStagedPayload -> UUID.fromString(
                ((CreateLicencePositionPayload) positionStagedPayload.getPayload()).licencePositionId()),
            Function.identity()));
    var updateStagedPayloadsByPositionId = correctionPositions.updateStagedPayloads()
        .stream()
        .collect(Collectors.toMap(
            positionStagedPayload -> positionStagedPayload.getTargetLicencePosition().getId(),
            Function.identity()));

    for (var index = 0; index < reorderedIds.size(); index++) {
      var positionId = reorderedIds.get(index);
      var newOrder = index + 1;
      var executedPosition = executedPositionsById.get(positionId);
      if (executedPosition != null) {
        upsertPositionOrder(
            licenceCorrection, executedPosition, updateStagedPayloadsByPositionId.get(positionId), newOrder);
      } else {
        updateAddedPositionOrder(addedStagedPayloadsByPositionId.get(positionId), newOrder);
      }
    }
  }

  /**
   * As {@link LicencePositionStagedPayloadService#replaceAddChangeFor(LicencePositionStagedPayload, Class, Predicate,
   * List)}, but the new change is ordered after the executed position's live changes as well as its staged changes, so
   * it is applied after any live change its operations depend on.
   */
  @Transactional
  public <T extends LicenceOperation> LicencePositionStagedPayload replaceAddChangeForExecutedPosition(
      LicencePositionStagedPayload updateStagedPayload,
      Class<T> operationType,
      Predicate<T> operationToReplace,
      List<? extends LicenceOperation> operations
  ) {
    var liveChanges = getLiveChangesForExecutedPosition(
        updateStagedPayload.getLicenceCorrection(),
        updateStagedPayload.getTargetLicencePosition()
    );

    return licencePositionStagedPayloadService.replaceAddChangeFor(
        updateStagedPayload,
        operationType,
        operationToReplace,
        operations,
        remainingChanges -> nextChangeOrderAfter(PositionChange.foldChanges(liveChanges, remainingChanges))
    );
  }

  public static <T extends LicenceOperation> Predicate<T> replaceAllOperations() {
    return operation -> true;
  }

  /**
   * Stages an add change for each list of operations, each ordered after the last, but the new changes are ordered after the
   * executed position's live changes as well as its staged changes.
   */
  @Transactional
  public void addChangesForExecutedPosition(
      LicenceCorrection licenceCorrection,
      LicencePosition licencePosition,
      LicencePositionStagedPayload updateStagedPayload,
      List<? extends List<? extends LicenceOperation>> operationsPerChange
  ) {
    var liveChanges = getLiveChangesForExecutedPosition(licenceCorrection, licencePosition);

    licencePositionStagedPayloadService.addChanges(
        updateStagedPayload,
        operationsPerChange,
        changes -> nextChangeOrderAfter(PositionChange.foldChanges(liveChanges, changes))
    );
  }

  private static int nextChangeOrderAfter(List<PositionChange> changes) {
    return changes.stream()
        .map(PositionChange::changeOrder)
        .filter(Objects::nonNull)
        // a staged change with no live change to take its order from is folded with this placeholder
        .filter(changeOrder -> changeOrder != Integer.MAX_VALUE)
        .max(Integer::compareTo)
        .orElse(0) + 1;
  }

  //TODO - LMS2-202: There are occurrences in the codebase when all positions are fetched when the change
  // information for only one is needed. In the future, methods could be refactored to use these instead.
  public List<PositionChange> getChangesForExecutedPosition(
      LicenceCorrection licenceCorrection,
      LicencePosition licencePosition,
      @Nullable LicencePositionStagedPayload updateStagedPayload
  ) {
    var liveChanges = getLiveChangesForExecutedPosition(licenceCorrection, licencePosition);
    var stagedChanges = updateStagedPayload == null ? List.<LicencePositionChangeType>of()
        : updateStagedPayload.getPayload().changes();

    return PositionChange.foldChanges(liveChanges, stagedChanges);
  }

  private List<LicencePositionChange> getLiveChangesForExecutedPosition(
      LicenceCorrection licenceCorrection,
      LicencePosition licencePosition
  ) {
    return LicencePositionChangeUtil.withoutMovedAwayChanges(
        licencePositionChangeService.findByLicencePositionId(licencePosition.getId()),
        licencePosition.getId(),
        LicencePositionChangeUtil.getUpdatedChangePositionIds(
            licencePositionStagedPayloadRepository.findByLicenceCorrection(licenceCorrection))
    );
  }

  public boolean hasPendingChange(
      LicencePosition licencePosition,
      LicenceCorrection licenceCorrection,
      Class<? extends LicenceOperation> operationType
  ) {
    return findUpdatePositionStagedPayload(licenceCorrection, licencePosition)
        .map(positionStagedPayload ->
            LicencePositionChangeOperationUtil
                .changeExists(positionStagedPayload.getPayload().changes(), operationType))
        .orElse(false);
  }

  public Set<UUID> blockFeatureIdsAlreadyOperatedOn(CorrectionPosition correctionPosition) {
    return blockFeatureIdsAlreadyOperatedOn(correctionPosition, null);
  }

  public Set<UUID> blockFeatureIdsAlreadyOperatedOn(
      CorrectionPosition correctionPosition,
      @Nullable String changeIdToExclude
  ) {
    return switch (correctionPosition) {
      case CorrectionPosition.Executed(var licenceCorrection, var licencePosition) ->
          blockFeatureIdsAlreadyOperatedOnForExecutedPosition(
              licenceCorrection,
              licencePosition,
              findUpdatePositionStagedPayload(licenceCorrection, licencePosition).orElse(null),
              changeIdToExclude
          );
      case CorrectionPosition.Staged(var licencePositionStagedPayload) ->
          licencePositionStagedPayloadService.blockFeatureIdsAlreadyOperatedOnForAddedPosition(
              licencePositionStagedPayload,
              changeIdToExclude
          );
    };
  }

  public Set<UUID> blockFeatureIdsAlreadyOperatedOnForExecutedPosition(
      LicenceCorrection licenceCorrection,
      LicencePosition licencePosition,
      @Nullable LicencePositionStagedPayload updateStagedPayload
  ) {
    return blockFeatureIdsAlreadyOperatedOnForExecutedPosition(
        licenceCorrection,
        licencePosition,
        updateStagedPayload,
        null
    );
  }

  public Set<UUID> blockFeatureIdsAlreadyOperatedOnForExecutedPosition(
      LicenceCorrection licenceCorrection,
      LicencePosition licencePosition,
      @Nullable LicencePositionStagedPayload updateStagedPayload,
      @Nullable String changeIdToExclude
  ) {
    return LicencePositionStagedPayloadService.blockFeatureIdsIn(
        getChangesForExecutedPosition(licenceCorrection, licencePosition, updateStagedPayload),
        changeIdToExclude
    );
  }

  private void updateAddedPositionOrder(LicencePositionStagedPayload addedStagedPayload, int newOrder) {
    var payload = (CreateLicencePositionPayload) addedStagedPayload.getPayload();
    if (payload.effectiveDateOrder() == newOrder) {
      return;
    }
    addedStagedPayload.setPayload(LicencePositionPayload.newCreateLicencePositionPayload()
        .withLicencePositionId(payload.licencePositionId())
        .withLicenceTransactionId(payload.licenceTransactionId())
        .withEffectiveDate(payload.effectiveDate())
        .withEffectiveDateOrder(newOrder)
        .withCorrectionReference(payload.correctionReference())
        .withChanges(payload.changes())
        .build());
    licencePositionStagedPayloadRepository.save(addedStagedPayload);
  }

  private void upsertPositionOrder(
      LicenceCorrection licenceCorrection,
      LicencePosition licencePosition,
      LicencePositionStagedPayload existingUpdateStagedPayload,
      int newOrder
  ) {
    var orderMatchesLive = newOrder == licencePosition.getPositionDateOrder();

    if (existingUpdateStagedPayload != null) {
      var existingPayload = (UpdateLicencePositionPayload) existingUpdateStagedPayload.getPayload();
      var effectiveDate = existingPayload.effectiveDate() != null
          ? existingPayload.effectiveDate() : licencePosition.getPositionDate();
      var dateMatchesLive = effectiveDate.equals(licencePosition.getPositionDate());
      var carriesOtherStagedChanges =
          existingPayload.correctionReference() != null || !existingPayload.changes().isEmpty();

      if (orderMatchesLive && dateMatchesLive && !carriesOtherStagedChanges) {
        licencePositionStagedPayloadRepository.delete(existingUpdateStagedPayload);
      } else {
        existingUpdateStagedPayload.setPayload(withUpdatedOrder(existingPayload, effectiveDate, newOrder));
        licencePositionStagedPayloadRepository.save(existingUpdateStagedPayload);
      }
    } else if (!orderMatchesLive) {
      var positionStagedPayload = new LicencePositionStagedPayload();
      positionStagedPayload.setLicenceCorrection(licenceCorrection);
      positionStagedPayload.setTargetLicencePosition(licencePosition);
      positionStagedPayload.setChangeType(LicencePositionStagedPayloadChangeType.UPDATE_POSITION);
      positionStagedPayload.setPayload(buildUpdatePayload(licencePosition.getPositionDate(), newOrder));
      licencePositionStagedPayloadRepository.save(positionStagedPayload);
    }
  }

  private UpdateLicencePositionPayload buildUpdatePayload(LocalDate effectiveDate, int effectiveDateOrder) {
    return LicencePositionPayload.newUpdateLicencePositionPayload()
        .withEffectiveDate(effectiveDate)
        .withEffectiveDateOrder(effectiveDateOrder)
        .withChanges(List.of())
        .build();
  }

  private UpdateLicencePositionPayload withUpdatedOrder(
      UpdateLicencePositionPayload existingPayload,
      LocalDate effectiveDate,
      int effectiveDateOrder
  ) {
    return LicencePositionPayload.newUpdateLicencePositionPayload()
        .withEffectiveDate(effectiveDate)
        .withEffectiveDateOrder(effectiveDateOrder)
        .withCorrectionReference(existingPayload.correctionReference())
        .withChanges(existingPayload.changes())
        .build();
  }

  private int determineEffectiveDateOrder(LicenceCorrection licenceCorrection, LocalDate positionDate) {
    return determineEffectiveDateOrder(licenceCorrection, positionDate, null);
  }

  private int determineEffectiveDateOrder(
      LicenceCorrection licenceCorrection,
      LocalDate positionDate,
      @Nullable UUID excludePositionId
  ) {
    var maxOrder = OrderablePositionUtil.toOrderablePositions(loadCorrectionPositions(licenceCorrection)).stream()
        .filter(position -> !position.id().equals(excludePositionId))
        .filter(position -> positionDate.equals(position.effectiveDate()))
        .mapToInt(OrderablePosition::effectiveDateOrder)
        .max()
        .orElse(0);

    return maxOrder + 1;
  }

  private static List<OrderablePosition> positionsOnDate(
      List<OrderablePosition> orderablePositions,
      LocalDate positionDate
  ) {
    return orderablePositions.stream()
        .filter(position -> position.effectiveDate().equals(positionDate))
        .sorted(Comparator.comparingInt(OrderablePosition::effectiveDateOrder))
        .toList();
  }

  private static Map<UUID, UUID> transactionIdsByPositionId(CorrectionPositions correctionPositions) {
    var transactionIdsByPositionId = new HashMap<UUID, UUID>();

    correctionPositions.executedPositions().forEach(position ->
        transactionIdsByPositionId.put(position.getId(), position.getLicenceTransaction().getId()));

    correctionPositions.addStagedPayloads().stream()
        .map(positionStagedPayload -> (CreateLicencePositionPayload) positionStagedPayload.getPayload())
        .forEach(payload -> transactionIdsByPositionId.put(
            UUID.fromString(payload.licencePositionId()),
            UUID.fromString(payload.licenceTransactionId())
        ));

    return transactionIdsByPositionId;
  }

  private CorrectionPositions loadCorrectionPositions(LicenceCorrection licenceCorrection) {
    var changeTypeToPositionStagedPayloads = licencePositionStagedPayloadRepository.findByLicenceCorrection(licenceCorrection)
        .stream()
        .collect(Collectors.groupingBy(LicencePositionStagedPayload::getChangeType));

    var removedPositionIds = changeTypeToPositionStagedPayloads
        .getOrDefault(LicencePositionStagedPayloadChangeType.REMOVE_POSITION, List.of())
        .stream()
        .map(LicencePositionStagedPayload::getTargetLicencePosition)
        .map(LicencePosition::getId)
        .collect(Collectors.toSet());

    var executedPositions = licencePositionService.getExecutedChronologicalLicencePositions(licenceCorrection.getLicence());

    return new CorrectionPositions(
        executedPositions,
        changeTypeToPositionStagedPayloads.getOrDefault(LicencePositionStagedPayloadChangeType.ADD_POSITION, List.of()),
        changeTypeToPositionStagedPayloads.getOrDefault(LicencePositionStagedPayloadChangeType.UPDATE_POSITION, List.of()),
        removedPositionIds
    );
  }

  private boolean containsChange(LicencePositionStagedPayload licencePositionStagedPayload, String changeId) {
    var payload = licencePositionStagedPayload.getPayload();

    return payload != null
        && payload.changes().stream().anyMatch(change -> changeId.equals(change.changeId()));
  }
}
