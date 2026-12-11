package uk.co.nstauthority.licensingmanagementservice.licence.staged;

import static java.util.function.Predicate.not;

import jakarta.annotation.Nullable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.GeospatialLicenceOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenceOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChange;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChangeService;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.util.LicencePositionChangeOperationUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.util.LicencePositionChangeUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.PositionChange;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changeoperation.LicencePositionAddOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changeoperation.LicencePositionChangeOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.AddChange;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.LicencePositionChangeType;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.RemoveChange;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.CreateLicencePositionPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.LicencePositionPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.UpdateLicencePositionPayload;

/**
 * Operations on a licence position staged payload that do not depend on what the payload is staged for. Lookups and
 * changes scoped to a licence correction live in the correction's own staged payload service.
 */
@Service
public class LicencePositionStagedPayloadService {

  private final LicencePositionStagedPayloadRepository licencePositionStagedPayloadRepository;
  private final LicencePositionChangeService licencePositionChangeService;

  public LicencePositionStagedPayloadService(
      LicencePositionStagedPayloadRepository licencePositionStagedPayloadRepository,
      LicencePositionChangeService licencePositionChangeService
  ) {
    this.licencePositionStagedPayloadRepository = licencePositionStagedPayloadRepository;
    this.licencePositionChangeService = licencePositionChangeService;
  }

  public Optional<LicencePositionStagedPayload> findById(UUID licencePositionStagedPayloadId) {
    return licencePositionStagedPayloadRepository.findById(licencePositionStagedPayloadId);
  }

  public List<LicencePositionStagedPayload> findByTargetLicencePositions(List<LicencePosition> targetLicencePositions) {
    return licencePositionStagedPayloadRepository.findByTargetLicencePositionIn(targetLicencePositions);
  }

  @Transactional
  public LicencePositionStagedPayload save(LicencePositionStagedPayload positionStagedPayload) {
    return licencePositionStagedPayloadRepository.save(positionStagedPayload);
  }

  @Transactional
  public void delete(LicencePositionStagedPayload positionStagedPayload) {
    licencePositionStagedPayloadRepository.delete(positionStagedPayload);
  }

  public static Set<UUID> getRemovedPositionIds(List<LicencePositionStagedPayload> positionStagedPayloads) {
    return positionStagedPayloads.stream()
        .filter(positionStagedPayload ->
            LicencePositionStagedPayloadChangeType.REMOVE_POSITION.equals(positionStagedPayload.getChangeType()))
        .map(positionStagedPayload -> positionStagedPayload.getTargetLicencePosition().getId())
        .collect(Collectors.toSet());
  }

  public static List<LicencePositionStagedPayload> stagedPayloadsOfType(
      List<LicencePositionStagedPayload> positionStagedPayloads,
      LicencePositionStagedPayloadChangeType changeType
  ) {
    return positionStagedPayloads.stream()
        .filter(positionStagedPayload -> positionStagedPayload.getChangeType() == changeType)
        .toList();
  }

  public static Map<UUID, UpdateLicencePositionPayload> updatedPositionPayloadsByTargetId(
      List<LicencePositionStagedPayload> updatedStagedPayloads
  ) {
    return updatedStagedPayloads.stream()
        .collect(Collectors.toMap(
            positionStagedPayload -> positionStagedPayload.getTargetLicencePosition().getId(),
            positionStagedPayload -> (UpdateLicencePositionPayload) positionStagedPayload.getPayload()
        ));
  }

  /**
   * The date a change staged against this position staged payload takes effect. A partial surrender does
   * not record its own date on a staged payload - it takes the position date, so correcting that date
   * later moves the surrender with it.
   */
  public LocalDate resolveEffectiveDate(LicencePositionStagedPayload licencePositionStagedPayload) {
    return switch (licencePositionStagedPayload.getPayload()) {
      case CreateLicencePositionPayload create -> create.effectiveDate();
      case UpdateLicencePositionPayload update -> update.effectiveDate() != null
          ? update.effectiveDate()
          : targetPositionDate(licencePositionStagedPayload);
    };
  }

  private LocalDate targetPositionDate(LicencePositionStagedPayload licencePositionStagedPayload) {
    var targetLicencePosition = licencePositionStagedPayload.getTargetLicencePosition();

    if (targetLicencePosition == null) {
      throw new IllegalStateException(
          "Cannot resolve the effective date of licence position staged payload %s as it updates a position but has no target"
              .formatted(licencePositionStagedPayload.getId()));
    }

    return targetLicencePosition.getPositionDate();
  }

  public Optional<LicencePositionChangeType> findStagedChange(
      LicencePositionStagedPayload positionStagedPayload,
      String changeId
  ) {
    return positionStagedPayload.getPayload().changes().stream()
        .filter(not(LicencePositionChangeType::isUpdateChangeOrder))
        .filter(change -> changeId.equals(change.changeId()))
        .findFirst();
  }

  public LicencePositionChangeType getStagedChangeOrThrow(
      LicencePositionStagedPayload positionStagedPayload,
      String changeId
  ) {
    return findStagedChange(positionStagedPayload, changeId)
        .orElseThrow(() -> new IllegalStateException(
            "No change with id %s found in position staged payload %s"
                .formatted(changeId, positionStagedPayload.getId())));
  }

  public List<LicenceOperation> resolveStagedChangeOperations(LicencePositionChangeType change) {
    if (change instanceof RemoveChange(String liveChangeId)) {
      return LicencePositionChange.operationsOf(
          licencePositionChangeService.getByIdOrThrow(UUID.fromString(liveChangeId)));
    }

    return LicencePositionChangeType.operationsOf(change);
  }

  public <T extends LicenceOperation> Optional<T> findStagedChangeOperation(
      LicencePositionChangeType change,
      Class<T> operationType
  ) {
    return resolveStagedChangeOperations(change).stream()
        .filter(operationType::isInstance)
        .map(operationType::cast)
        .findFirst();
  }

  @Transactional
  public void dropStagedChange(LicencePositionStagedPayload positionStagedPayload, String changeId) {
    var changes = positionStagedPayload.getPayload().changes();
    var remainingChanges = isLiveChangeMovedOnto(positionStagedPayload, changeId)
        ? LicencePositionChangeType.removeAllChangesById(changes, changeId)
        : LicencePositionChangeType.removeChangesById(changes, changeId);

    saveOrDiscardRemainingChanges(positionStagedPayload, remainingChanges);
  }

  @Transactional
  public void dropStagedChangeAndOrder(LicencePositionStagedPayload positionStagedPayload, String changeId) {
    saveOrDiscardRemainingChanges(
        positionStagedPayload,
        LicencePositionChangeType.removeAllChangesById(positionStagedPayload.getPayload().changes(), changeId)
    );
  }

  @Transactional
  public void saveOrDiscard(
      LicencePositionStagedPayload positionStagedPayload,
      List<LicencePositionChangeType> remainingChanges
  ) {
    saveOrDiscardRemainingChanges(positionStagedPayload, remainingChanges);
  }

  public int nextChangeOrder(List<LicencePositionChangeType> changes) {
    return changes.stream()
        .filter(AddChange.class::isInstance)
        .map(AddChange.class::cast)
        .map(AddChange::changeOrder)
        .filter(Objects::nonNull)
        .max(Integer::compareTo)
        .orElse(0) + 1;
  }

  @Transactional
  public LicencePositionStagedPayload replaceAddChangeFor(
      LicencePositionStagedPayload licencePositionStagedPayload,
      Class<? extends LicenceOperation> operationType,
      List<? extends LicenceOperation> operations
  ) {
    return replaceAddChange(
        licencePositionStagedPayload,
        operationType,
        operation -> true,
        operations,
        this::nextChangeOrder
    );
  }

  @Transactional
  public <T extends LicenceOperation> LicencePositionStagedPayload replaceAddChangeFor(
      LicencePositionStagedPayload licencePositionStagedPayload,
      Class<T> operationType,
      Predicate<T> operationToReplace,
      List<? extends LicenceOperation> operations
  ) {
    return replaceAddChange(
        licencePositionStagedPayload,
        operationType,
        operationToReplace,
        operations,
        this::nextChangeOrder
    );
  }

  /**
   * As {@link #replaceAddChangeFor(LicencePositionStagedPayload, Class, Predicate, List)}, but the new change takes its
   * order from the given function, applied to the changes that remain once the replaced change is dropped.
   */
  @Transactional
  public <T extends LicenceOperation> LicencePositionStagedPayload replaceAddChangeFor(
      LicencePositionStagedPayload licencePositionStagedPayload,
      Class<T> operationType,
      Predicate<T> operationToReplace,
      List<? extends LicenceOperation> operations,
      ToIntFunction<List<LicencePositionChangeType>> nextChangeOrderFor
  ) {
    return replaceAddChange(
        licencePositionStagedPayload,
        operationType,
        operationToReplace,
        operations,
        nextChangeOrderFor
    );
  }

  private <T extends LicenceOperation> LicencePositionStagedPayload replaceAddChange(
      LicencePositionStagedPayload licencePositionStagedPayload,
      Class<T> operationType,
      Predicate<T> operationToReplace,
      List<? extends LicenceOperation> operations,
      ToIntFunction<List<LicencePositionChangeType>> nextChangeOrderFor
  ) {
    var remainingChanges = licencePositionStagedPayload.getPayload().changes().stream()
        .filter(change -> getAddOperationsOfType(List.of(change), operationType).stream().noneMatch(operationToReplace))
        .toList();

    return appendAddChanges(
        licencePositionStagedPayload,
        remainingChanges,
        Collections.singletonList(operations),
        nextChangeOrderFor
    );
  }

  /**
   * Stages an add change for each list of operations, each ordered after the last, saving the position staged payload once.
   */
  @Transactional
  public LicencePositionStagedPayload addChanges(
      LicencePositionStagedPayload licencePositionStagedPayload,
      List<? extends List<? extends LicenceOperation>> operationsPerChange
  ) {
    return appendAddChanges(
        licencePositionStagedPayload,
        licencePositionStagedPayload.getPayload().changes(),
        operationsPerChange,
        this::nextChangeOrder
    );
  }

  /**
   * As {@link #addChanges(LicencePositionStagedPayload, List)}, but each new change takes its order from the given
   * function, applied to the changes staged so far.
   */
  @Transactional
  public LicencePositionStagedPayload addChanges(
      LicencePositionStagedPayload licencePositionStagedPayload,
      List<? extends List<? extends LicenceOperation>> operationsPerChange,
      ToIntFunction<List<LicencePositionChangeType>> nextChangeOrderFor
  ) {
    return appendAddChanges(
        licencePositionStagedPayload,
        licencePositionStagedPayload.getPayload().changes(),
        operationsPerChange,
        nextChangeOrderFor
    );
  }

  private LicencePositionStagedPayload appendAddChanges(
      LicencePositionStagedPayload licencePositionStagedPayload,
      List<LicencePositionChangeType> existingChanges,
      List<? extends List<? extends LicenceOperation>> operationsPerChange,
      ToIntFunction<List<LicencePositionChangeType>> nextChangeOrderFor
  ) {
    var changes = new ArrayList<>(existingChanges);

    for (var operations : operationsPerChange) {
      if (!CollectionUtils.isEmpty(operations)) {
        changes.add(AddChange.buildOperationsChange(operations, nextChangeOrderFor.applyAsInt(changes)));
      }
    }

    var payload = licencePositionStagedPayload.getPayload();
    licencePositionStagedPayload.setPayload(LicencePositionPayload.withChanges(payload, changes));
    return licencePositionStagedPayloadRepository.save(licencePositionStagedPayload);
  }

  public <T extends LicenceOperation> List<T> getAddOperationsOfType(
      List<LicencePositionChangeType> changes,
      Class<T> operationType
  ) {
    return changes.stream()
        .filter(AddChange.class::isInstance)
        .map(AddChange.class::cast)
        .flatMap(change -> change.operations().stream())
        .filter(LicencePositionAddOperation.class::isInstance)
        .map(LicencePositionAddOperation.class::cast)
        .map(LicencePositionAddOperation::operation)
        .filter(operationType::isInstance)
        .map(operationType::cast)
        .toList();
  }

  public <T extends LicenceOperation> Optional<T> getCommittedChangeOfType(
      @Nullable LicencePositionStagedPayload licencePositionStagedPayload,
      Class<T> operationType
  ) {
    if (licencePositionStagedPayload == null) {
      return Optional.empty();
    }

    return LicencePositionChangeOperationUtil.findOperations(
            licencePositionStagedPayload.getPayload().changes(), operationType)
        .stream()
        .findFirst();
  }

  public List<PositionChange> getChangesForAddedPosition(LicencePositionStagedPayload addedStagedPayload) {
    return PositionChange.fromPayload(addedStagedPayload.getPayload());
  }

  public Set<UUID> blockFeatureIdsAlreadyOperatedOnForAddedPosition(
      LicencePositionStagedPayload addedStagedPayload
  ) {
    return blockFeatureIdsAlreadyOperatedOnForAddedPosition(addedStagedPayload, null);
  }

  public Set<UUID> blockFeatureIdsAlreadyOperatedOnForAddedPosition(
      LicencePositionStagedPayload addedStagedPayload,
      @Nullable String changeIdToExclude
  ) {
    return blockFeatureIdsIn(getChangesForAddedPosition(addedStagedPayload), changeIdToExclude);
  }

  /**
   * The block feature ids the geospatial operations of the given changes act on, ignoring removed changes and the
   * change being edited, if any.
   */
  public static Set<UUID> blockFeatureIdsIn(List<PositionChange> changes, @Nullable String changeIdToExclude) {
    return changes.stream()
        .filter(positionChange -> !LicencePositionChangeType.REMOVE_CHANGE.equals(positionChange.changeType()))
        .filter(positionChange -> !positionChange.changeId().equals(changeIdToExclude))
        .flatMap(positionChange -> positionChange.operations().stream())
        .filter(GeospatialLicenceOperation.class::isInstance)
        .map(GeospatialLicenceOperation.class::cast)
        .flatMap(geospatialLicenceOperation -> geospatialLicenceOperation.featureIds().stream())
        .collect(Collectors.toSet());
  }

  public static List<LicenceOperation> getAllOperationsFromStagedPayloads(
      Collection<LicencePositionStagedPayload> positionStagedPayloads
  ) {
    return positionStagedPayloads.stream()
        .map(LicencePositionStagedPayload::getPayload)
        .filter(Objects::nonNull)
        .map(LicencePositionPayload::changes)
        .flatMap(Collection::stream)
        .filter(change -> !LicencePositionChangeType.REMOVE_CHANGE.equals(change.type()))
        .map(LicencePositionChangeType::operations)
        .flatMap(Collection::stream)
        .map(LicencePositionChangeOperation::operation)
        .toList();
  }

  private void saveOrDiscardRemainingChanges(
      LicencePositionStagedPayload positionStagedPayload,
      List<LicencePositionChangeType> remainingChanges
  ) {
    if (positionStagedPayload.getChangeType() == LicencePositionStagedPayloadChangeType.UPDATE_POSITION
        && remainingChanges.isEmpty()
        && LicencePositionChangeUtil.positionDateAndOrderUnchanged(positionStagedPayload)) {
      if (positionStagedPayload.getId() != null) {
        licencePositionStagedPayloadRepository.delete(positionStagedPayload);
      }
      return;
    }

    positionStagedPayload.setPayload(
        LicencePositionPayload.withChanges(positionStagedPayload.getPayload(), remainingChanges)
    );
    licencePositionStagedPayloadRepository.save(positionStagedPayload);
  }

  private boolean isLiveChangeMovedOnto(LicencePositionStagedPayload positionStagedPayload, String changeId) {
    return licencePositionChangeService.findById(UUID.fromString(changeId))
        .filter(liveChange -> !liveChange.getLicencePosition().getId().equals(positionStagedPayload.getPositionId()))
        .isPresent();
  }
}
