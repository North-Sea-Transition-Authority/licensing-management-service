package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareatransferequity;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.correction.CorrectionHasStatus;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.correction.CorrectionLicenceIsType;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.correction.InvokingUserCanViewCorrection;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.correction.LicencePositionIsNotRemovedInCorrection;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrectionStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionPosition;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.LicencePositionAddChangeController;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.SubareaOption;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.transferequity.LicencePositionTransferEquityForm;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.transferequity.TransferEquityCorrectionService;
import uk.co.nstauthority.licensingmanagementservice.licence.position.spatial.LicencePositionSpatialService;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@Controller
@RequestMapping("/licence-corrections/{correctionId}")
@InvokingUserCanViewCorrection
@CorrectionHasStatus(LicenceCorrectionStatus.IN_PROGRESS)
@CorrectionLicenceIsType({LicenceType.SEAWARD_PRODUCTION, LicenceType.LANDWARD_PRODUCTION})
public class LicencePositionSubareaTransferEquityController {

  private final LicencePositionSpatialService licencePositionSpatialService;
  private final TransferEquityCorrectionService transferEquityCorrectionService;

  LicencePositionSubareaTransferEquityController(
      LicencePositionSpatialService licencePositionSpatialService,
      TransferEquityCorrectionService transferEquityCorrectionService
  ) {
    this.licencePositionSpatialService = licencePositionSpatialService;
    this.transferEquityCorrectionService = transferEquityCorrectionService;
  }

  @GetMapping("/position/{licencePositionId}/subarea-transfer-equity/{subareaKey}")
  @LicencePositionIsNotRemovedInCorrection
  public ModelAndView renderForPosition(
      CorrectionPosition correctionPosition,
      SubareaOption subareaOption
  ) {
    var correction = correctionPosition.correction();
    var positionState = licencePositionSpatialService.getStateGoingIntoChange(
        correction,
        correctionPosition.positionId(),
        null
    );
    var equityHoldings = positionState.subareaEquityOf(subareaOption.feature().getId(), subareaOption.subarea());

    return new ModelAndView("lms/licence/correction/transferEquity")
        .addObject("pageTitle", "Add equity transfer")
        .addObject(
            "pageCaption",
            "%s - %s".formatted(correction.getLicence().getLicenceReference(), subareaOption.label())
        )
        .addObject("form", new LicencePositionTransferEquityForm())
        .addObject("licenseeOptions", transferEquityCorrectionService.getLicenseeOptions(equityHoldings))
        .addObject("transferToOptions", transferEquityCorrectionService.getTransferToOptions(equityHoldings))
        .addObject(
            "backLinkUrl",
            ReverseRouter.route(on(LicencePositionAddChangeController.class).renderForPosition(correctionPosition))
        );
  }
}
