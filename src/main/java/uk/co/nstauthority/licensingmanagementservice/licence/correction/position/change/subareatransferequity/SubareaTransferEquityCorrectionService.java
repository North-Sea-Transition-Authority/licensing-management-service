package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareatransferequity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrection;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionPosition;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionStagedPayloadService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.SubareaOption;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaTransferEquityOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.spatial.LicencePositionSpatialService;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadService;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.LicencePositionChangeType;

@Service
class SubareaTransferEquityCorrectionService {

  private final CorrectionStagedPayloadService correctionStagedPayloadService;
  private final LicencePositionStagedPayloadService licencePositionStagedPayloadService;
  private final LicencePositionSpatialService licencePositionSpatialService;

  SubareaTransferEquityCorrectionService(
      CorrectionStagedPayloadService correctionStagedPayloadService,
      LicencePositionStagedPayloadService licencePositionStagedPayloadService,
      LicencePositionSpatialService licencePositionSpatialService
  ) {
    this.correctionStagedPayloadService = correctionStagedPayloadService;
    this.licencePositionStagedPayloadService = licencePositionStagedPayloadService;
    this.licencePositionSpatialService = licencePositionSpatialService;
  }

  List<SubareaTransferEquityOperation> getCommittedSubareaTransferEquityOperations(
      CorrectionPosition correctionPosition,
      SubareaOption subareaOption
  ) {
    return correctionStagedPayloadService.findPositionStagedPayload(correctionPosition)
        .map(positionStagedPayload -> getSubareaTransferEquityOperations(
            positionStagedPayload.getPayload().changes(),
            subareaOption
        ))
        .orElse(Collections.emptyList());
  }

  @Transactional
  void commitSubareaTransferEquity(
      CorrectionPosition correctionPosition,
      SubareaOption subareaOption,
      List<SubareaTransferEquityOperation> operations
  ) {
    var operationsWithCurrentSubarea = operations.stream()
        .map(operation -> operation.withSubarea(subareaOption.subarea()))
        .toList();

    switch (correctionPosition) {
      case CorrectionPosition.Executed(LicenceCorrection correction, LicencePosition licencePosition) ->
          correctionStagedPayloadService.replaceAddChangeForExecutedPosition(
              correctionStagedPayloadService.getOrBuildUpdatePositionStagedPayload(correction, licencePosition),
              SubareaTransferEquityOperation.class,
              isForSubarea(subareaOption.key()),
              operationsWithCurrentSubarea
          );
      case CorrectionPosition.Staged(LicencePositionStagedPayload licencePositionStagedPayload) ->
          licencePositionStagedPayloadService.replaceAddChangeFor(
              licencePositionStagedPayload,
              SubareaTransferEquityOperation.class,
              isForSubarea(subareaOption.key()),
              operationsWithCurrentSubarea
          );
    }
  }

  List<Boolean> getWithdrawApplicable(CorrectionPosition correctionPosition, SubareaOption subareaOption) {
    var transferChange = correctionStagedPayloadService.findPositionStagedPayload(correctionPosition).stream()
        .flatMap(positionStagedPayload -> positionStagedPayload.getPayload().changes().stream())
        .filter(change -> !getSubareaTransferEquityOperations(List.of(change), subareaOption).isEmpty())
        .findFirst();

    if (transferChange.isEmpty()) {
      return Collections.emptyList();
    }

    var state = licencePositionSpatialService.getStateGoingIntoChange(
        correctionPosition.correction(),
        correctionPosition.positionId(),
        transferChange.get().changeId()
    );
    var withdrawApplicable = new ArrayList<Boolean>();
    for (var operation : getSubareaTransferEquityOperations(List.of(transferChange.get()), subareaOption)) {
      withdrawApplicable.add(operation.transfersAllEquity(state));
      state = operation.applyState(state);
    }
    return withdrawApplicable;
  }

  private List<SubareaTransferEquityOperation> getSubareaTransferEquityOperations(
      List<LicencePositionChangeType> changes,
      SubareaOption subareaOption
  ) {
    return licencePositionStagedPayloadService
        .getAddOperationsOfType(changes, SubareaTransferEquityOperation.class)
        .stream()
        .filter(isForSubarea(subareaOption.key()))
        .toList();
  }

  private static Predicate<SubareaTransferEquityOperation> isForSubarea(String subareaKey) {
    return operation -> operation.subareaKey().equals(subareaKey);
  }
}
