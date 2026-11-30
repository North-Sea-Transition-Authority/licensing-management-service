package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.changeorder;

import jakarta.annotation.Nullable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrection;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionStagedPayloadService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.PositionMove;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.PositionMoveDirection;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.PositionOrderingUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.PartialSurrenderOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.ChronologicalPositionService;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionNameService;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionService;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChange;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChangeService;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.util.LicencePositionChangeViewResolver;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.ChronologicalPosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.PositionChange;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadChangeType;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadService;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.AddChange;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.LicencePositionChangeType;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.UpdateChangeOperations;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.UpdateChangeOrder;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.LicencePositionPayload;

@Service
public class CorrectChangeOrderService {

  private final ChronologicalPositionService chronologicalPositionService;
  private final LicencePositionNameService licencePositionNameService;
  private final CorrectionStagedPayloadService correctionStagedPayloadService;
  private final LicencePositionStagedPayloadService licencePositionStagedPayloadService;
  private final LicencePositionService licencePositionService;
  private final LicencePositionChangeService licencePositionChangeService;

  public CorrectChangeOrderService(
      ChronologicalPositionService chronologicalPositionService,
      LicencePositionNameService licencePositionNameService,
      CorrectionStagedPayloadService correctionStagedPayloadService,
      LicencePositionStagedPayloadService licencePositionStagedPayloadService,
      LicencePositionService licencePositionService,
      LicencePositionChangeService licencePositionChangeService
  ) {
    this.chronologicalPositionService = chronologicalPositionService;
    this.licencePositionNameService = licencePositionNameService;
    this.correctionStagedPayloadService = correctionStagedPayloadService;
    this.licencePositionStagedPayloadService = licencePositionStagedPayloadService;
    this.licencePositionService = licencePositionService;
    this.licencePositionChangeService = licencePositionChangeService;
  }

  public List<OrderableChange> getOrderableChanges(LicenceCorrection licenceCorrection, UUID positionId) {
    var chronologicalPositions =
        chronologicalPositionService.getCorrectedChronologicalPositions(licenceCorrection, positionId);

    return LicencePositionChangeViewResolver.getOrderableChangeLabels(
            changesOn(chronologicalPositions, positionId),
            licencePositionNameService.resolveFeatures(chronologicalPositions)
        )
        .entrySet().stream()
        .map(entry -> new OrderableChange(entry.getKey(), entry.getValue()))
        .toList();
  }

  @Transactional
  public void correctChangeOrder(
      LicenceCorrection licenceCorrection,
      UUID licencePositionId,
      UUID movedChangeId,
      UUID targetChangeId,
      PositionMoveDirection direction
  ) {
    var changes = getOrderableChanges(licenceCorrection, licencePositionId);

    var moved = changes.stream()
        .filter(orderableChange -> orderableChange.id().equals(movedChangeId))
        .findFirst().orElseThrow(() -> new IllegalArgumentException(
            "Cannot move change %s as it is not on licence position %s".formatted(movedChangeId, licencePositionId)));

    var target = changes.stream()
        .filter(orderableChange -> orderableChange.id().equals(targetChangeId))
        .findFirst().orElseThrow(() -> new IllegalArgumentException(
            "Cannot move change %s relative to change %s as they are not on the same licence position %s"
                .formatted(movedChangeId, targetChangeId, licencePositionId)
        ));

    var newChangeOrders = newChangeOrders(
        PositionOrderingUtil.moveRelativeTo(changes, moved, target, direction)
    );

    correctionStagedPayloadService.findFirstAddedPositionStagedPayload(licenceCorrection, licencePositionId).ifPresentOrElse(
        addedPositionStagedPayload -> reorderAddedPositionChanges(addedPositionStagedPayload, newChangeOrders),
        () -> reorderExecutedPositionChanges(licenceCorrection, licencePositionId, newChangeOrders));
  }

  public boolean canMoveChangeToPosition(
      LicenceCorrection licenceCorrection,
      UUID sourcePositionId,
      UUID changeId,
      UUID targetPositionId
  ) {
    var isPartialSurrender = holdsPartialSurrender(
        getChangesOn(licenceCorrection, sourcePositionId).stream()
            .filter(change -> change.changeId().equals(changeId.toString()))
    );

    return !isPartialSurrender || !holdsPartialSurrender(
        getChangesOn(licenceCorrection, targetPositionId).stream()
            .filter(change -> !change.changeId().equals(changeId.toString()))
    );
  }

  @Transactional
  public void moveChangeToPosition(
      LicenceCorrection licenceCorrection,
      UUID sourcePositionId,
      UUID changeId,
      UUID targetPositionId
  ) {
    if (sourcePositionId.equals(targetPositionId)) {
      throw new IllegalArgumentException(
          "Cannot move change %s to licence position %s as it is already on it".formatted(changeId, targetPositionId)
      );
    }

    if (getOrderableChanges(licenceCorrection, sourcePositionId).stream()
        .noneMatch(orderableChange -> orderableChange.id().equals(changeId))) {
      throw new IllegalArgumentException(
          "Cannot move change %s as it is not on licence position %s".formatted(changeId, sourcePositionId)
      );
    }

    var sourcePositionStagedPayload =
        correctionStagedPayloadService.getOrBuildPositionStagedPayload(licenceCorrection, sourcePositionId);
    var stagedChange = licencePositionStagedPayloadService
        .findStagedChange(sourcePositionStagedPayload, changeId.toString()).orElse(null);

    licencePositionStagedPayloadService.dropStagedChangeAndOrder(sourcePositionStagedPayload, changeId.toString());

    if (stagedChange instanceof AddChange addChange) {
      correctionStagedPayloadService.stageChangesOnPosition(
          licenceCorrection,
          targetPositionId,
          List.of(
              new AddChange(
                  addChange.changeId(),
                  nextChangeOrderOn(licenceCorrection, targetPositionId, changeId),
                  addChange.operations()
              )
          )
      );
    } else {
      moveLiveChange(licenceCorrection, changeId, stagedChange, targetPositionId);
    }
  }

  @Transactional
  public MoveChangeToDateResult moveChangeToDate(
      LicenceCorrection licenceCorrection,
      UUID sourcePositionId,
      UUID changeId,
      LocalDate positionDate,
      @Nullable PositionMove placement
  ) {
    var sameTransactionPosition = correctionStagedPayloadService.findSameTransactionPositionOnDate(
        licenceCorrection,
        sourcePositionId,
        positionDate
    );
    var matchingPositionId = sameTransactionPosition.matchingPositionId();

    if (matchingPositionId != null) {
      moveChangeToPosition(licenceCorrection, sourcePositionId, changeId, matchingPositionId);
      return new MoveChangeToDateResult(MoveChangeToDateResult.Outcome.MOVED_TO_EXISTING_POSITION, matchingPositionId);
    }

    if (placement == null
        && !correctionStagedPayloadService.getOrderablePositionsOnDate(licenceCorrection, positionDate).isEmpty()) {
      return new MoveChangeToDateResult(MoveChangeToDateResult.Outcome.NEEDS_POSITION_ORDER, null);
    }

    var sourcePosition = correctionStagedPayloadService.getOrderableDatePosition(licenceCorrection, sourcePositionId);

    var newPositionId = positionDate.equals(sourcePosition.effectiveDate())
        ? correctionStagedPayloadService.addNewPosition(licenceCorrection, positionDate, sourcePosition.reference())
        : correctionStagedPayloadService.addNewPosition(
            licenceCorrection,
            positionDate,
            sourcePosition.reference(),
            sameTransactionPosition.transactionId()
        );

    if (placement != null) {
      correctionStagedPayloadService.correctPositionOrder(
          licenceCorrection,
          newPositionId,
          placement.targetId(),
          placement.direction()
      );
    }

    moveChangeToPosition(licenceCorrection, sourcePositionId, changeId, newPositionId);

    return new MoveChangeToDateResult(MoveChangeToDateResult.Outcome.MOVED_TO_NEW_POSITION, newPositionId);
  }

  private void moveLiveChange(
      LicenceCorrection licenceCorrection,
      UUID changeId,
      @Nullable LicencePositionChangeType stagedChange,
      UUID targetPositionId
  ) {
    var liveChange = licencePositionChangeService.getByIdOrThrow(changeId);
    var movedChange = stagedChange instanceof UpdateChangeOperations stagedEdits
        ? stagedEdits
        : UpdateChangeOperations.buildUpdateChange(
            changeId.toString(),
            LicencePositionChange.operationsOf(liveChange)
        );

    var isTargetPositionLive = liveChange.getLicencePosition().getId().equals(targetPositionId);
    var changeOrder = nextChangeOrderOn(licenceCorrection, targetPositionId, changeId);
    var changesToStage = new ArrayList<LicencePositionChangeType>();

    if (!isTargetPositionLive
        || !LicencePositionChangeType.operationsOf(movedChange).equals(LicencePositionChange.operationsOf(liveChange))) {
      changesToStage.add(movedChange);
    }

    if (!isTargetPositionLive || changeOrder != liveChange.getChangeOrder()) {
      changesToStage.add(LicencePositionChangeType.updateChangeOrder()
          .withChangeId(movedChange.changeId())
          .withChangeOrder(changeOrder)
          .build());
    }

    if (!changesToStage.isEmpty()) {
      correctionStagedPayloadService.stageChangesOnPosition(licenceCorrection, targetPositionId, changesToStage);
    }
  }

  private int nextChangeOrderOn(LicenceCorrection licenceCorrection, UUID licencePositionId, UUID movedChangeId) {
    var changeOrders = new HashMap<>(liveChangeOrdersByChangeId(licencePositionId));
    getChangesOn(licenceCorrection, licencePositionId)
        .forEach(change -> changeOrders.put(change.changeId(), change.changeOrder()));
    changeOrders.remove(movedChangeId.toString());

    return changeOrders.values().stream()
        .filter(Objects::nonNull)
        .max(Integer::compareTo)
        .orElse(0) + 1;
  }

  private List<PositionChange> getChangesOn(
      LicenceCorrection licenceCorrection,
      UUID licencePositionId
  ) {
    var positionStagedPayload =
        correctionStagedPayloadService.getOrBuildPositionStagedPayload(licenceCorrection, licencePositionId);

    return positionStagedPayload.getChangeType() == LicencePositionStagedPayloadChangeType.ADD_POSITION
        ? licencePositionStagedPayloadService.getChangesForAddedPosition(positionStagedPayload)
        : correctionStagedPayloadService.getChangesForExecutedPosition(
            licenceCorrection,
            positionStagedPayload.getTargetLicencePosition(),
            positionStagedPayload
        );
  }

  private static List<PositionChange> changesOn(List<ChronologicalPosition> chronologicalPositions, UUID positionId) {
    return chronologicalPositions.stream()
        .filter(chronologicalPosition -> chronologicalPosition.id().equals(positionId))
        .flatMap(chronologicalPosition -> chronologicalPosition.changes().stream())
        .toList();
  }

  private static boolean holdsPartialSurrender(Stream<PositionChange> changes) {
    return changes
        .flatMap(change -> change.operations().stream())
        .anyMatch(PartialSurrenderOperation.class::isInstance);
  }

  private static Map<String, Integer> newChangeOrders(List<OrderableChange> reorderedChanges) {
    var newChangeOrders = new LinkedHashMap<String, Integer>();
    for (var change : reorderedChanges) {
      newChangeOrders.put(change.id().toString(), newChangeOrders.size() + 1);
    }
    return newChangeOrders;
  }

  private void reorderExecutedPositionChanges(
      LicenceCorrection licenceCorrection,
      UUID licencePositionId,
      Map<String, Integer> newChangeOrders
  ) {
    var position = licencePositionService.getPositionForLicence(licenceCorrection.getLicence(), licencePositionId);
    var liveChangeOrders = liveChangeOrdersByChangeId(licencePositionId);
    var positionStagedPayload =
        correctionStagedPayloadService.getOrBuildUpdatePositionStagedPayload(licenceCorrection, position);

    var payload = positionStagedPayload.getPayload();
    var updatedChanges = new ArrayList<>(payload.changes());
    updatedChanges.removeIf(UpdateChangeOrder.class::isInstance);

    updatedChanges.replaceAll(change -> withNewOrder(change, newChangeOrders));

    var addedChangeIds = updatedChanges.stream()
        .filter(AddChange.class::isInstance)
        .map(LicencePositionChangeType::changeId)
        .collect(Collectors.toSet());

    newChangeOrders.forEach((changeId, newChangeOrder) -> {
      if (!addedChangeIds.contains(changeId) && !Objects.equals(newChangeOrder, liveChangeOrders.get(changeId))) {
        updatedChanges.add(LicencePositionChangeType.updateChangeOrder()
            .withChangeId(changeId)
            .withChangeOrder(newChangeOrder)
            .build());
      }
    });

    licencePositionStagedPayloadService.saveOrDiscard(positionStagedPayload, updatedChanges);
  }

  private void reorderAddedPositionChanges(
      LicencePositionStagedPayload addedPositionStagedPayload,
      Map<String, Integer> newChangeOrders
  ) {
    var payload = addedPositionStagedPayload.getPayload();
    var updatedChanges = new ArrayList<>(payload.changes());
    updatedChanges.replaceAll(change -> withNewOrder(change, newChangeOrders));

    addedPositionStagedPayload.setPayload(LicencePositionPayload.withChanges(payload, updatedChanges));
    licencePositionStagedPayloadService.save(addedPositionStagedPayload);
  }

  private Map<String, Integer> liveChangeOrdersByChangeId(UUID licencePositionId) {
    return licencePositionChangeService.findByLicencePositionId(licencePositionId)
        .stream()
        .collect(Collectors.toMap(
            change -> change.getId().toString(),
            LicencePositionChange::getChangeOrder));
  }

  private static LicencePositionChangeType withNewOrder(
      LicencePositionChangeType change,
      Map<String, Integer> newChangeOrders
  ) {
    if (!newChangeOrders.containsKey(change.changeId())) {
      return change;
    }
    var newChangeOrder = newChangeOrders.get(change.changeId());

    return switch (change) {
      case AddChange addChange -> new AddChange(addChange.changeId(), newChangeOrder, addChange.operations());
      case UpdateChangeOrder updateChangeOrder -> new UpdateChangeOrder(updateChangeOrder.changeId(), newChangeOrder);
      default -> change;
    };
  }
}