package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareaend;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.correction.CorrectionHasStatus;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.correction.CorrectionLicenceIsType;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.correction.InvokingUserCanViewCorrection;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.correction.LicencePositionIsNotRemovedInCorrection;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.correction.change.LicencePositionChangeBelongsToPosition;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.correction.change.LicencePositionChangeIsOfType;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.position.LicencePositionBelongsToCorrectionLicence;
import uk.co.nstauthority.licensingmanagementservice.exception.LmsEntityNotFoundException;
import uk.co.nstauthority.licensingmanagementservice.fds.notificationbanner.NotificationBanner;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrection;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrectionStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionPosition;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.LicencePositionStagedPayloadRouteUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.LicencePositionAddChangeController;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.SubareaOption;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaEndOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChange;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@Controller
@RequestMapping("/licence-corrections/{correctionId}")
@InvokingUserCanViewCorrection
@CorrectionHasStatus(LicenceCorrectionStatus.IN_PROGRESS)
@CorrectionLicenceIsType({LicenceType.SEAWARD_PRODUCTION, LicenceType.LANDWARD_PRODUCTION})
public class LicencePositionSubareaEndController {

  private final SubareaEndCorrectionService subareaEndCorrectionService;
  private final SubareaEndFormValidator subareaEndFormValidator;

  LicencePositionSubareaEndController(
      SubareaEndCorrectionService subareaEndCorrectionService,
      SubareaEndFormValidator subareaEndFormValidator
  ) {
    this.subareaEndCorrectionService = subareaEndCorrectionService;
    this.subareaEndFormValidator = subareaEndFormValidator;
  }

  @GetMapping("/position/{licencePositionId}/subarea-end")
  @LicencePositionIsNotRemovedInCorrection
  public ModelAndView renderForPosition(CorrectionPosition correctionPosition) {
    var subareaOptions = SubareaOption.toOptionMap(subareaEndCorrectionService.getRelinquishedSubareas(correctionPosition));

    if (subareaOptions.isEmpty()) {
      throw new LmsEntityNotFoundException(
          "No relinquished subareas to end on position %s".formatted(correctionPosition.positionId())
      );
    }

    return subareaEndModelAndView(correctionPosition, new SubareaEndForm(), subareaOptions, addChangeUrl(correctionPosition));
  }

  @PostMapping("/position/{licencePositionId}/subarea-end")
  @LicencePositionIsNotRemovedInCorrection
  ModelAndView submitForPosition(
      CorrectionPosition correctionPosition,
      @ModelAttribute("form") SubareaEndForm form,
      BindingResult bindingResult,
      RedirectAttributes redirectAttributes
  ) {
    var relinquishedSubareas = subareaEndCorrectionService.getRelinquishedSubareas(correctionPosition);
    var subareaOptions = SubareaOption.toOptionMap(relinquishedSubareas);

    if (subareaEndFormValidator.hasErrors(form, bindingResult, subareaOptions.keySet(), correctionPosition, null)) {
      return subareaEndModelAndView(correctionPosition, form, subareaOptions, addChangeUrl(correctionPosition));
    }

    subareaEndCorrectionService.commitSubareaEnd(
        correctionPosition,
        SubareaOption.findOrThrow(relinquishedSubareas, form.getSubarea())
    );

    NotificationBanner.newSuccessBannerWithHeader("Subarea end change added", redirectAttributes);
    return LicencePositionStagedPayloadRouteUtil.redirectToPositionPage(correctionPosition);
  }

  @GetMapping("/position/{licencePositionId}/subarea-end/{changeId}")
  @LicencePositionIsNotRemovedInCorrection
  public ModelAndView renderCorrectAddedChange(
      CorrectionPosition correctionPosition,
      @PathVariable String changeId
  ) {
    var addedSubareaEnd = subareaEndCorrectionService.getAddedSubareaEnd(correctionPosition, changeId);
    var subareaOptions = SubareaOption.toOptionMap(
        subareaEndCorrectionService.getRelinquishedSubareasWithoutChange(correctionPosition, changeId)
    );

    return subareaEndModelAndView(
        correctionPosition,
        SubareaEndForm.from(addedSubareaEnd),
        subareaOptions,
        LicencePositionStagedPayloadRouteUtil.getPositionPageUrl(correctionPosition)
    );
  }

  @PostMapping("/position/{licencePositionId}/subarea-end/{changeId}")
  @LicencePositionIsNotRemovedInCorrection
  ModelAndView submitCorrectAddedChange(
      CorrectionPosition correctionPosition,
      @PathVariable String changeId,
      @ModelAttribute("form") SubareaEndForm form,
      BindingResult bindingResult,
      RedirectAttributes redirectAttributes
  ) {
    var relinquishedSubareas = subareaEndCorrectionService.getRelinquishedSubareasWithoutChange(correctionPosition, changeId);
    var subareaOptions = SubareaOption.toOptionMap(relinquishedSubareas);

    if (subareaEndFormValidator.hasErrors(form, bindingResult, subareaOptions.keySet(), correctionPosition, changeId)) {
      return subareaEndModelAndView(
          correctionPosition,
          form,
          subareaOptions,
          LicencePositionStagedPayloadRouteUtil.getPositionPageUrl(correctionPosition)
      );
    }

    subareaEndCorrectionService.correctAddedSubareaEnd(
        correctionPosition,
        changeId,
        SubareaOption.findOrThrow(relinquishedSubareas, form.getSubarea())
    );

    NotificationBanner.newSuccessBannerWithHeader("Subarea end change corrected", redirectAttributes);
    return LicencePositionStagedPayloadRouteUtil.redirectToPositionPage(correctionPosition);
  }

  @GetMapping("/position/{licencePositionId}/change/{changeId}/subarea-end")
  @LicencePositionIsNotRemovedInCorrection
  @LicencePositionChangeBelongsToPosition
  @LicencePositionBelongsToCorrectionLicence
  @LicencePositionChangeIsOfType(SubareaEndOperation.class)
  public ModelAndView renderCorrectLiveChange(
      LicenceCorrection correction,
      LicencePosition licencePosition,
      LicencePositionChange change
  ) {
    var correctionPosition = new CorrectionPosition.Executed(correction, licencePosition);
    var correctedSubareaEnd = subareaEndCorrectionService.getCorrectedSubareaEnd(correction, licencePosition, change);
    var subareaOptions = SubareaOption.toOptionMap(
        subareaEndCorrectionService.getRelinquishedSubareasWithoutChange(correctionPosition, change.getId().toString())
    );

    return subareaEndModelAndView(
        correctionPosition,
        SubareaEndForm.from(correctedSubareaEnd),
        subareaOptions,
        LicencePositionStagedPayloadRouteUtil.getPositionPageUrl(correctionPosition)
    );
  }

  @PostMapping("/position/{licencePositionId}/change/{changeId}/subarea-end")
  @LicencePositionIsNotRemovedInCorrection
  @LicencePositionChangeBelongsToPosition
  @LicencePositionBelongsToCorrectionLicence
  @LicencePositionChangeIsOfType(SubareaEndOperation.class)
  ModelAndView submitCorrectLiveChange(
      LicenceCorrection correction,
      LicencePosition licencePosition,
      LicencePositionChange change,
      @ModelAttribute("form") SubareaEndForm form,
      BindingResult bindingResult,
      RedirectAttributes redirectAttributes
  ) {
    var correctionPosition = new CorrectionPosition.Executed(correction, licencePosition);
    var liveChangeId = change.getId().toString();
    var relinquishedSubareas = subareaEndCorrectionService.getRelinquishedSubareasWithoutChange(correctionPosition, liveChangeId);
    var subareaOptions = SubareaOption.toOptionMap(relinquishedSubareas);

    if (subareaEndFormValidator.hasErrors(form, bindingResult, subareaOptions.keySet(), correctionPosition, liveChangeId)) {
      return subareaEndModelAndView(
          correctionPosition,
          form,
          subareaOptions,
          LicencePositionStagedPayloadRouteUtil.getPositionPageUrl(correctionPosition)
      );
    }

    subareaEndCorrectionService.correctLiveSubareaEnd(
        correction,
        licencePosition,
        liveChangeId,
        SubareaOption.findOrThrow(relinquishedSubareas, form.getSubarea())
    );

    NotificationBanner.newSuccessBannerWithHeader("Subarea end change corrected", redirectAttributes);
    return LicencePositionStagedPayloadRouteUtil.redirectToPositionPage(correctionPosition);
  }

  private ModelAndView subareaEndModelAndView(
      CorrectionPosition correctionPosition,
      SubareaEndForm form,
      Map<String, String> subareaOptions,
      String backLinkUrl
  ) {
    return new ModelAndView("lms/licence/correction/change/subareaend/subareaEnd")
        .addObject("pageCaption", correctionPosition.correction().getLicence().getLicenceReference())
        .addObject("form", form)
        .addObject("subareaOptions", subareaOptions)
        .addObject("backLinkUrl", backLinkUrl);
  }

  private static String addChangeUrl(CorrectionPosition correctionPosition) {
    return ReverseRouter.route(on(LicencePositionAddChangeController.class).renderForPosition(correctionPosition));
  }
}
