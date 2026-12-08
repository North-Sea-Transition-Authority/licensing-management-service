package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import java.util.Arrays;
import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.correction.CorrectionHasStatus;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.correction.InvokingUserCanViewCorrection;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.correction.LicencePositionIsNotRemovedInCorrection;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrection;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrectionStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionPosition;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionStagedPayloadService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.LicencePositionStagedPayloadRouteUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.form.ChangeFormController;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.partialsurrender.LicencePositionPartialSurrenderController;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.partialsurrender.PartialSurrenderCorrectionService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.partialsurrender.SingleBlockSurrender;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.partialsurrender.definearea.PartialSurrenderDefineAreaController;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.setequity.LicencePositionSetEquityController;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subarea.LicencePositionSubareaChangeStartController;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareaend.LicencePositionSubareaEndController;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareaend.SubareaEndCorrectionService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareaequity.LicencePositionSubareaSetEquityController;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareaequity.SubareaEquityOptionsService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareatransferequity.LicencePositionSubareaTransferEquityController;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.transferequity.LicencePositionTransferEquityController;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.util.enumutil.DisplayableEnumOptionUtil;

@Controller
@RequestMapping("/licence-corrections/{correctionId}")
@CorrectionHasStatus(LicenceCorrectionStatus.IN_PROGRESS)
@InvokingUserCanViewCorrection
public class LicencePositionAddChangeController {

  private static final String PAGE_TITLE = "Add change";

  private final AddPositionChangeFormValidator addPositionChangeFormValidator;
  private final CorrectionStagedPayloadService correctionStagedPayloadService;
  private final PartialSurrenderCorrectionService partialSurrenderCorrectionService;
  private final SubareaEquityOptionsService subareaEquityOptionsService;
  private final SubareaEndCorrectionService subareaEndCorrectionService;

  public LicencePositionAddChangeController(
      AddPositionChangeFormValidator addPositionChangeFormValidator,
      CorrectionStagedPayloadService correctionStagedPayloadService,
      PartialSurrenderCorrectionService partialSurrenderCorrectionService,
      SubareaEquityOptionsService subareaEquityOptionsService,
      SubareaEndCorrectionService subareaEndCorrectionService
  ) {
    this.addPositionChangeFormValidator = addPositionChangeFormValidator;
    this.correctionStagedPayloadService = correctionStagedPayloadService;
    this.partialSurrenderCorrectionService = partialSurrenderCorrectionService;
    this.subareaEquityOptionsService = subareaEquityOptionsService;
    this.subareaEndCorrectionService = subareaEndCorrectionService;
  }

  @GetMapping("/position/{licencePositionId}/add-change")
  @LicencePositionIsNotRemovedInCorrection
  public ModelAndView renderForPosition(CorrectionPosition correctionPosition) {
    return addChangeModelAndView(
        correctionPosition.correction(),
        new AddPositionChangeForm(),
        subareaEquityOptionsService.getSubareaOptions(correctionPosition),
        subareaEndCorrectionService.hasRelinquishedSubareas(correctionPosition),
        LicencePositionStagedPayloadRouteUtil.getPositionPageUrl(correctionPosition)
    );
  }

  @PostMapping("/position/{licencePositionId}/add-change")
  @LicencePositionIsNotRemovedInCorrection
  public ModelAndView submitForPosition(
      CorrectionPosition correctionPosition,
      @ModelAttribute("form") AddPositionChangeForm form,
      BindingResult bindingResult
  ) {
    var correction = correctionPosition.correction();
    var positionStagedPayload = correctionStagedPayloadService.getOrBuildPositionStagedPayload(correctionPosition);
    var subareaOptions = subareaEquityOptionsService.getSubareaOptions(correctionPosition);
    var hasRelinquishedSubareas = subareaEndCorrectionService.hasRelinquishedSubareas(correctionPosition);

    if (addPositionChangeFormValidator.hasErrors(
        form,
        bindingResult,
        correction,
        positionStagedPayload,
        subareaOptions.keySet(),
        hasRelinquishedSubareas
    )) {
      return addChangeModelAndView(
          correction,
          form,
          subareaOptions,
          hasRelinquishedSubareas,
          LicencePositionStagedPayloadRouteUtil.getPositionPageUrl(correctionPosition)
      );
    }

    var changeType = AddPositionChangeType.valueOf(form.getChangeType());

    return switch (changeType) {
      case ADMINISTRATOR, LICENSEE, STORAGE_OPERATOR, EXPLORATION_OPERATOR ->
          ReverseRouter.redirect(on(ChangeFormController.class)
              .addToPosition(correctionPosition, changeType, null, null, null));
      case SET_EQUITY -> ReverseRouter.redirect(on(LicencePositionSetEquityController.class)
          .renderForPosition(correctionPosition));
      case TRANSFER_EQUITY -> ReverseRouter.redirect(on(LicencePositionTransferEquityController.class)
          .renderForPosition(correctionPosition));
      case PARTIAL_SURRENDER -> partialSurrenderCorrectionService
          .stageSingleBlockSurrender(correctionPosition)
          .map(singleBlockSurrender -> redirectToDefineArea(correction, singleBlockSurrender))
          .orElseGet(() -> ReverseRouter.redirect(on(LicencePositionPartialSurrenderController.class)
              .renderForPosition(correctionPosition)));
      case SUBAREA -> ReverseRouter.redirect(on(LicencePositionSubareaChangeStartController.class)
          .renderForPosition(correctionPosition));
      case SUBAREA_SET_EQUITY -> ReverseRouter.redirect(on(LicencePositionSubareaSetEquityController.class)
          .renderForPosition(correctionPosition, form.getSubarea()));
      case SUBAREA_TRANSFER_EQUITY -> ReverseRouter.redirect(
          on(LicencePositionSubareaTransferEquityController.class).renderForPosition(correctionPosition, null),
          Map.of(SubareaOptionArgumentResolver.SUBAREA_KEY, form.getTransferEquitySubarea())
      );
      case SUBAREA_END -> ReverseRouter.redirect(on(LicencePositionSubareaEndController.class)
          .renderForPosition(correctionPosition));
      case SUBAREA_OPERATOR, SUBAREA_BENEFICIAL_INTEREST, FIELD_OPERATOR, FIELD_BENEFICIAL_INTEREST, BLOCK_SUBAREA,
           PRODUCING_AND_PRE_PRODUCING_AREA ->
          throw new IllegalStateException("%s cannot be added in a correction".formatted(changeType));
    };
  }

  private ModelAndView addChangeModelAndView(
      LicenceCorrection correction,
      AddPositionChangeForm form,
      Map<String, String> subareaOptions,
      boolean hasRelinquishedSubareas,
      String backLinkUrl
  ) {
    return new ModelAndView("lms/licence/correction/change/addChange")
        .addObject("pageTitle", PAGE_TITLE)
        .addObject("pageCaption", correction.getLicence().getLicenceReference())
        .addObject("form", form)
        .addObject("changeTypeOptions", availableChangeTypeOptions(correction, hasRelinquishedSubareas))
        .addObject("subareaSetEquityChangeType", AddPositionChangeType.SUBAREA_SET_EQUITY.name())
        .addObject("subareaTransferEquityChangeType", AddPositionChangeType.SUBAREA_TRANSFER_EQUITY.name())
        .addObject("subareaOptions", subareaOptions)
        .addObject("backLinkUrl", backLinkUrl);
  }

  private ModelAndView redirectToDefineArea(LicenceCorrection correction, SingleBlockSurrender singleBlockSurrender) {
    return ReverseRouter.redirect(on(PartialSurrenderDefineAreaController.class).renderDefineArea(
        correction,
        singleBlockSurrender.licencePositionStagedPayload(),
        singleBlockSurrender.block().getId()
    ));
  }

  private Map<String, String> availableChangeTypeOptions(
      LicenceCorrection correction,
      boolean hasRelinquishedSubareas
  ) {
    var availableChangeTypes = Arrays.stream(AddPositionChangeType.values())
        .filter(changeType -> changeType.isAvailableForCorrection(correction.getLicence().getType()))
        .filter(changeType -> AddPositionChangeType.SUBAREA_END != changeType || hasRelinquishedSubareas)
        .toList();

    return DisplayableEnumOptionUtil.getDisplayableOptions(availableChangeTypes);
  }
}
