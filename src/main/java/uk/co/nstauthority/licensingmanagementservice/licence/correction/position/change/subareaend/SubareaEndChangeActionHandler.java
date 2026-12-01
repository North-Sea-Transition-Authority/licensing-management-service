package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareaend;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.ModelAndView;
import uk.co.fivium.gisframework.feature.FeatureService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrection;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.action.ChangeAction;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.action.ChangeActionHandler;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaEndOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChange;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.util.LicencePositionChangeOperationUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadService;

@Component
public class SubareaEndChangeActionHandler implements ChangeActionHandler {

  private static final String TEMPLATE_NAME = "lms/licence/correction/change/subareaend/removeSubareaEndChange";

  private final LicencePositionStagedPayloadService licencePositionStagedPayloadService;
  private final FeatureService featureService;

  SubareaEndChangeActionHandler(
      LicencePositionStagedPayloadService licencePositionStagedPayloadService,
      FeatureService featureService
  ) {
    this.licencePositionStagedPayloadService = licencePositionStagedPayloadService;
    this.featureService = featureService;
  }

  @Override
  public ModelAndView executedChangeConfirmation(
      LicenceCorrection licenceCorrection,
      LicencePosition licencePosition,
      LicencePositionChange liveChange
  ) {
    var subareaEndOperation = LicencePositionChangeOperationUtil.findOperation(liveChange, SubareaEndOperation.class)
        .orElseThrow(() -> notASubareaEndChange(liveChange.getId().toString()));

    return confirmation(subareaEndOperation);
  }

  @Override
  public ModelAndView stagedChangeConfirmation(
      LicenceCorrection licenceCorrection,
      LicencePositionStagedPayload positionStagedPayload,
      String changeId,
      ChangeAction action
  ) {
    var stagedChange = licencePositionStagedPayloadService.getStagedChangeOrThrow(positionStagedPayload, changeId);
    var subareaEndOperation = licencePositionStagedPayloadService
        .findStagedChangeOperation(stagedChange, SubareaEndOperation.class)
        .orElseThrow(() -> notASubareaEndChange(changeId));

    return confirmation(subareaEndOperation);
  }

  private ModelAndView confirmation(SubareaEndOperation subareaEndOperation) {
    return new ModelAndView(TEMPLATE_NAME)
        .addObject("blockName", featureService.getFeatureOrThrow(subareaEndOperation.blockFeatureId()).getFeatureName())
        .addObject("subareaName", subareaEndOperation.endedSubarea().featureAndAttributeName());
  }

  private static IllegalStateException notASubareaEndChange(String changeId) {
    return new IllegalStateException("Change with id %s is not a subarea end change".formatted(changeId));
  }
}
