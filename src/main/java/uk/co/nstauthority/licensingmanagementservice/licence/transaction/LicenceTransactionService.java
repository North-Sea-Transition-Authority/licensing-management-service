package uk.co.nstauthority.licensingmanagementservice.licence.transaction;

import jakarta.annotation.Nullable;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uk.co.nstauthority.licensingmanagementservice.exception.LmsEntityNotFoundException;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenceOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.PartialSurrenderOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaDetails;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaSetEquityOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaTransferEquityOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionService;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChange;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChangeService;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadService;

@Service
public class LicenceTransactionService {

  private final LicenceTransactionRepository licenceTransactionRepository;
  private final EntityManager entityManager;
  private final LicencePositionChangeService licencePositionChangeService;
  private final LicencePositionStagedPayloadService licencePositionStagedPayloadService;
  private final LicencePositionService licencePositionService;

  public LicenceTransactionService(
      LicenceTransactionRepository licenceTransactionRepository,
      EntityManager entityManager,
      LicencePositionChangeService licencePositionChangeService,
      LicencePositionStagedPayloadService licencePositionStagedPayloadService,
      LicencePositionService licencePositionService
  ) {
    this.licenceTransactionRepository = licenceTransactionRepository;
    this.entityManager = entityManager;
    this.licencePositionChangeService = licencePositionChangeService;
    this.licencePositionStagedPayloadService = licencePositionStagedPayloadService;
    this.licencePositionService = licencePositionService;
  }

  @Transactional
  public LicenceTransaction createLicenceTransaction(String regulatorReference) {
    var licenceTransaction = new LicenceTransaction();
    licenceTransaction.setRegulatorReference(regulatorReference);

    return licenceTransactionRepository.save(licenceTransaction);
  }

  @Transactional
  public LicenceTransaction createLicenceTransaction(UUID licenceTransactionId, String regulatorReference) {
    var licenceTransaction = new LicenceTransaction(licenceTransactionId);
    licenceTransaction.setRegulatorReference(regulatorReference);

    entityManager.persist(licenceTransaction);

    return licenceTransaction;
  }

  public boolean changeExistsOnTransaction(
      LicenceTransaction transaction,
      Class<? extends LicenceOperation> operationType
  ) {
    var positionsOnTransaction = licencePositionService.findByLicenceTransaction(transaction);
    var positionChangesOnTransaction = licencePositionChangeService.findByLicencePositionIn(positionsOnTransaction);
    var positionStagedPayloadsOnTransaction =
        licencePositionStagedPayloadService.findByTargetLicencePositions(positionsOnTransaction);

    var operations = getAllOperationsInTransaction(positionChangesOnTransaction, positionStagedPayloadsOnTransaction);

    return operations.stream().anyMatch(operationType::isInstance);
  }

  public boolean changeExistsOnSubareaOnTransaction(
      String currentSubarea,
      LicenceTransaction transaction,
      Class<? extends LicenceOperation> operationType
  ) {
    var positionsOnTransaction = licencePositionService.findByLicenceTransaction(transaction);
    var positionChangesOnTransaction = licencePositionChangeService.findByLicencePositionIn(positionsOnTransaction);
    var positionStagedPayloadsOnTransaction =
        licencePositionStagedPayloadService.findByTargetLicencePositions(positionsOnTransaction);

    var currentFeatureId = SubareaDetails.referenceFromKey(currentSubarea);
    var operations = getAllOperationsInTransaction(positionChangesOnTransaction, positionStagedPayloadsOnTransaction);

    if (operationType.equals(SubareaSetEquityOperation.class)) {
      return operations.stream()
          .filter(SubareaSetEquityOperation.class::isInstance)
          .map(SubareaSetEquityOperation.class::cast)
          .map(operation -> String.valueOf(operation.subarea().featureId()))
          .anyMatch(currentFeatureId::equals);
    } else if (operationType.equals(SubareaTransferEquityOperation.class)) {
      return operations.stream()
          .filter(SubareaTransferEquityOperation.class::isInstance)
          .map(SubareaTransferEquityOperation.class::cast)
          .map(operation -> String.valueOf(operation.subarea().featureId()))
          .anyMatch(currentFeatureId::equals);
    }
    return false;
  }

  //TODO LMS2-587 Ensure operations validate when change is on added position
  public boolean changeExistsOnBlockOnTransaction(
      UUID positionId,
      Set<UUID> blockFeatureIds,
      Class<? extends LicenceOperation> operationType
  ) {
    return changeExistsOnBlockOnTransaction(positionId, blockFeatureIds, operationType, null);
  }

  /**
   * Transaction level validation per block.
   * @param excludedChangeId id of the live operation being corrected, nullable when not correcting a live operation
   */
  public boolean changeExistsOnBlockOnTransaction(
      UUID positionId,
      Set<UUID> blockFeatureIds,
      Class<? extends LicenceOperation> operationType,
      @Nullable UUID excludedChangeId
  ) {
    var position = licencePositionService.findById(positionId).orElseThrow(() ->
        new LmsEntityNotFoundException("Could not find position with id %s".formatted(positionId)));
    var transaction = position.getLicenceTransaction();
    var positionsOnTransaction = licencePositionService.findByLicenceTransaction(transaction);
    var positionChangesOnTransaction = licencePositionChangeService.findByLicencePositionIn(positionsOnTransaction)
        .stream()
        .filter(change -> !change.getId().equals(excludedChangeId))
        .toList();
    var positionStagedPayloadsOnTransaction = licencePositionStagedPayloadService
        .findByTargetLicencePositions(positionsOnTransaction)
        .stream()
        .filter(payload -> !payload.getTargetLicencePosition().getId().equals(positionId))
        .toList();
    var operations = getAllOperationsInTransaction(positionChangesOnTransaction, positionStagedPayloadsOnTransaction);
    if (SubareaOperation.class.equals(operationType)) {
      return operations.stream()
          .filter(SubareaOperation.class::isInstance)
          .map(SubareaOperation.class::cast)
          .anyMatch(operation -> blockFeatureIds.contains(operation.blockFeatureId()));
    } else if (PartialSurrenderOperation.class.equals(operationType)) {
      return operations.stream()
          .filter(PartialSurrenderOperation.class::isInstance)
          .map(PartialSurrenderOperation.class::cast)
          .anyMatch(operation -> !Collections.disjoint(blockFeatureIds, operation.surrenderedFeatureIds()));
    }
    return false;
  }

  private List<LicenceOperation> getAllOperationsInTransaction(
      Collection<LicencePositionChange> positionChanges,
      Collection<LicencePositionStagedPayload> positionStagedPayloads
  ) {
    List<LicenceOperation> operations = new ArrayList<>();
    operations.addAll(LicencePositionChangeService.getAllOperationsFromChanges(positionChanges));
    operations.addAll(LicencePositionStagedPayloadService.getAllOperationsFromStagedPayloads(positionStagedPayloads));
    return operations;
  }
}
