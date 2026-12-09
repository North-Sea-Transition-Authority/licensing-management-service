package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareatransferequity;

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
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadService;

@Service
class SubareaTransferEquityCorrectionService {

  private final CorrectionStagedPayloadService correctionStagedPayloadService;
  private final LicencePositionStagedPayloadService licencePositionStagedPayloadService;

  SubareaTransferEquityCorrectionService(
      CorrectionStagedPayloadService correctionStagedPayloadService,
      LicencePositionStagedPayloadService licencePositionStagedPayloadService
  ) {
    this.correctionStagedPayloadService = correctionStagedPayloadService;
    this.licencePositionStagedPayloadService = licencePositionStagedPayloadService;
  }

  List<SubareaTransferEquityOperation> getCommittedSubareaTransferEquityOperations(
      CorrectionPosition correctionPosition,
      SubareaOption subareaOption
  ) {
    return switch (correctionPosition) {
      case CorrectionPosition.Executed(LicenceCorrection correction, LicencePosition licencePosition) ->
          correctionStagedPayloadService.findUpdatePositionStagedPayload(correction, licencePosition)
              .map(positionStagedPayload -> getCommittedSubareaTransferEquityOperations(positionStagedPayload, subareaOption))
              .orElse(Collections.emptyList());
      case CorrectionPosition.Staged(LicencePositionStagedPayload licencePositionStagedPayload) ->
          getCommittedSubareaTransferEquityOperations(licencePositionStagedPayload, subareaOption);
    };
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

  private List<SubareaTransferEquityOperation> getCommittedSubareaTransferEquityOperations(
      LicencePositionStagedPayload licencePositionStagedPayload,
      SubareaOption subareaOption
  ) {
    return licencePositionStagedPayloadService
        .getAddOperationsOfType(licencePositionStagedPayload.getPayload().changes(), SubareaTransferEquityOperation.class)
        .stream()
        .filter(isForSubarea(subareaOption.key()))
        .toList();
  }

  private static Predicate<SubareaTransferEquityOperation> isForSubarea(String subareaKey) {
    return operation -> operation.subareaKey().equals(subareaKey);
  }
}
