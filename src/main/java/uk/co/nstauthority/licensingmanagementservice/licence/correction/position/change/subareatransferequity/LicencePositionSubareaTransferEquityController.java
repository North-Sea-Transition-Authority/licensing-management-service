package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareatransferequity;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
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
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationUnitQueryService;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationUnitRestController;
import uk.co.nstauthority.licensingmanagementservice.fds.notificationbanner.NotificationBanner;
import uk.co.nstauthority.licensingmanagementservice.fds.searchselector.SearchSelectorService;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrectionStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionPosition;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.LicencePositionStagedPayloadRouteUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.LicencePositionAddChangeController;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.SubareaOption;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.transferequity.LicencePositionTransferEquityForm;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.transferequity.LicencePositionTransferEquityFormValidator;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.transferequity.TransferEquityCorrectionService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.transferequity.TransferEquitySummaryRow;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.transferequity.TransferEquityWithdrawForm;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.transferequity.TransferEquityWithdrawFormValidator;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenceOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaTransferEquityOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.LicencePositionState;
import uk.co.nstauthority.licensingmanagementservice.licence.position.spatial.LicencePositionSpatialService;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@Controller
@RequestMapping("/licence-corrections/{correctionId}")
@InvokingUserCanViewCorrection
@CorrectionHasStatus(LicenceCorrectionStatus.IN_PROGRESS)
@CorrectionLicenceIsType({LicenceType.SEAWARD_PRODUCTION, LicenceType.LANDWARD_PRODUCTION})
public class LicencePositionSubareaTransferEquityController {

  private static final String PAGE_CAPTION = "pageCaption";
  private static final String BACK_LINK_URL = "backLinkUrl";

  private final LicencePositionSpatialService licencePositionSpatialService;
  private final TransferEquityCorrectionService transferEquityCorrectionService;
  private final SubareaTransferEquityCorrectionService subareaTransferEquityCorrectionService;
  private final LicencePositionTransferEquityFormValidator licencePositionTransferEquityFormValidator;
  private final TransferEquityWithdrawFormValidator transferEquityWithdrawFormValidator;
  private final OrganisationUnitQueryService organisationUnitQueryService;

  LicencePositionSubareaTransferEquityController(
      LicencePositionSpatialService licencePositionSpatialService,
      TransferEquityCorrectionService transferEquityCorrectionService,
      SubareaTransferEquityCorrectionService subareaTransferEquityCorrectionService,
      LicencePositionTransferEquityFormValidator licencePositionTransferEquityFormValidator,
      TransferEquityWithdrawFormValidator transferEquityWithdrawFormValidator,
      OrganisationUnitQueryService organisationUnitQueryService
  ) {
    this.licencePositionSpatialService = licencePositionSpatialService;
    this.transferEquityCorrectionService = transferEquityCorrectionService;
    this.subareaTransferEquityCorrectionService = subareaTransferEquityCorrectionService;
    this.licencePositionTransferEquityFormValidator = licencePositionTransferEquityFormValidator;
    this.transferEquityWithdrawFormValidator = transferEquityWithdrawFormValidator;
    this.organisationUnitQueryService = organisationUnitQueryService;
  }

  @GetMapping("/position/{licencePositionId}/subarea-transfer-equity/{subareaKey}")
  @LicencePositionIsNotRemovedInCorrection
  public ModelAndView renderForPosition(
      CorrectionPosition correctionPosition,
      SubareaOption subareaOption
  ) {
    return transferEquityModelAndView(
        correctionPosition,
        subareaOption,
        new LicencePositionTransferEquityForm(),
        getPositionState(correctionPosition)
    );
  }

  @GetMapping("/position/{licencePositionId}/subarea-transfer-equity/{subareaKey}/new-organisation")
  @LicencePositionIsNotRemovedInCorrection
  public ModelAndView renderNewOrganisationForPosition(
      CorrectionPosition correctionPosition,
      SubareaOption subareaOption
  ) {
    var form = new LicencePositionTransferEquityForm();
    form.setTransferToNewOrganisation(true);
    return transferEquityModelAndView(
        correctionPosition,
        subareaOption,
        form,
        getPositionState(correctionPosition)
    );
  }

  @PostMapping("/position/{licencePositionId}/subarea-transfer-equity/{subareaKey}")
  @LicencePositionIsNotRemovedInCorrection
  ModelAndView submitForPosition(
      CorrectionPosition correctionPosition,
      SubareaOption subareaOption,
      @ModelAttribute("form") LicencePositionTransferEquityForm form,
      BindingResult bindingResult,
      RedirectAttributes redirectAttributes
  ) {
    form.setTransferToNewOrganisation(false);
    return submitTransfer(correctionPosition, subareaOption, form, bindingResult, redirectAttributes);
  }

  @PostMapping("/position/{licencePositionId}/subarea-transfer-equity/{subareaKey}/new-organisation")
  @LicencePositionIsNotRemovedInCorrection
  ModelAndView submitNewOrganisationForPosition(
      CorrectionPosition correctionPosition,
      SubareaOption subareaOption,
      @ModelAttribute("form") LicencePositionTransferEquityForm form,
      BindingResult bindingResult,
      RedirectAttributes redirectAttributes
  ) {
    form.setTransferToNewOrganisation(true);
    return submitTransfer(correctionPosition, subareaOption, form, bindingResult, redirectAttributes);
  }

  private ModelAndView submitTransfer(
      CorrectionPosition correctionPosition,
      SubareaOption subareaOption,
      LicencePositionTransferEquityForm form,
      BindingResult bindingResult,
      RedirectAttributes redirectAttributes
  ) {
    var positionState = getPositionState(correctionPosition);
    var equityHoldings = subareaEquityOf(positionState, subareaOption);

    if (licencePositionTransferEquityFormValidator.hasErrors(
        form,
        bindingResult,
        equityHoldings,
        positionState.licenseeIds()
    )) {
      return transferEquityModelAndView(correctionPosition, subareaOption, form, positionState);
    }

    var operations = new ArrayList<>(
        subareaTransferEquityCorrectionService.getCommittedSubareaTransferEquityOperations(correctionPosition, subareaOption)
    );
    operations.add(toOperation(subareaOption, form));
    subareaTransferEquityCorrectionService.commitSubareaTransferEquity(correctionPosition, subareaOption, operations);

    var withdrawApplicable = subareaTransferEquityCorrectionService.getWithdrawApplicable(correctionPosition, subareaOption);
    if (withdrawApplicable.getLast()) {
      var index = withdrawApplicable.size() - 1;
      return ReverseRouter.redirect(on(this.getClass()).renderWithdrawForPosition(correctionPosition, subareaOption, index));
    }

    NotificationBanner.newSuccessBannerWithHeader("Equity transfer updated", redirectAttributes);
    return ReverseRouter.redirect(on(this.getClass()).renderSummaryForPosition(correctionPosition, subareaOption));
  }

  @GetMapping("/position/{licencePositionId}/subarea-transfer-equity/{subareaKey}/withdraw/{index}")
  @LicencePositionIsNotRemovedInCorrection
  public ModelAndView renderWithdrawForPosition(
      CorrectionPosition correctionPosition,
      SubareaOption subareaOption,
      @PathVariable int index
  ) {
    var operations = subareaTransferEquityCorrectionService
        .getCommittedSubareaTransferEquityOperations(correctionPosition, subareaOption);

    if (isOutOfRange(operations, index)) {
      return ReverseRouter.redirect(on(this.getClass()).renderSummaryForPosition(correctionPosition, subareaOption));
    }

    var operation = operations.get(index);
    return withdrawModelAndView(correctionPosition, subareaOption, operation, TransferEquityWithdrawForm.from(operation), index);
  }

  @PostMapping("/position/{licencePositionId}/subarea-transfer-equity/{subareaKey}/withdraw/{index}")
  @LicencePositionIsNotRemovedInCorrection
  ModelAndView submitWithdrawForPosition(
      CorrectionPosition correctionPosition,
      SubareaOption subareaOption,
      @PathVariable int index,
      @ModelAttribute("form") TransferEquityWithdrawForm form,
      BindingResult bindingResult,
      RedirectAttributes redirectAttributes
  ) {
    var operations = new ArrayList<>(
        subareaTransferEquityCorrectionService.getCommittedSubareaTransferEquityOperations(correctionPosition, subareaOption)
    );

    if (isOutOfRange(operations, index)) {
      return ReverseRouter.redirect(on(this.getClass()).renderSummaryForPosition(correctionPosition, subareaOption));
    }

    if (transferEquityWithdrawFormValidator.hasErrors(form, bindingResult)) {
      return withdrawModelAndView(correctionPosition, subareaOption, operations.get(index), form, index);
    }
    operations.set(index, operations.get(index).withRetainBeneficialInterest(form.getRetainBeneficialInterest()));
    subareaTransferEquityCorrectionService.commitSubareaTransferEquity(correctionPosition, subareaOption, operations);

    NotificationBanner.newSuccessBannerWithHeader("Equity transfer updated", redirectAttributes);
    return ReverseRouter.redirect(on(this.getClass()).renderSummaryForPosition(correctionPosition, subareaOption));
  }

  @GetMapping("/position/{licencePositionId}/subarea-transfer-equity/{subareaKey}/summary")
  @LicencePositionIsNotRemovedInCorrection
  public ModelAndView renderSummaryForPosition(
      CorrectionPosition correctionPosition,
      SubareaOption subareaOption
  ) {
    var operations = subareaTransferEquityCorrectionService
        .getCommittedSubareaTransferEquityOperations(correctionPosition, subareaOption);

    var views = transferEquityCorrectionService.getTransferEquityViews(operations);
    var withdrawApplicable = subareaTransferEquityCorrectionService.getWithdrawApplicable(correctionPosition, subareaOption);
    var rows = IntStream.range(0, operations.size())
        .mapToObj(index -> new TransferEquitySummaryRow(
            views.get(index),
            ReverseRouter.route(on(this.getClass()).removeForPosition(correctionPosition, subareaOption, index, null)),
            withdrawUrl(correctionPosition, subareaOption, index),
            withdrawApplicable.get(index)
        ))
        .toList();
    var positionUrl = LicencePositionStagedPayloadRouteUtil.getPositionPageUrl(correctionPosition);

    return new ModelAndView("lms/licence/correction/transferEquitySummary")
        .addObject("pageTitle", "Transfer equity")
        .addObject(PAGE_CAPTION, pageCaption(correctionPosition, subareaOption))
        .addObject("transferEquityRows", rows)
        .addObject(
            "addTransferUrl",
            ReverseRouter.route(on(this.getClass()).renderForPosition(correctionPosition, subareaOption))
        )
        .addObject(BACK_LINK_URL, positionUrl)
        .addObject("saveAndContinueUrl", positionUrl);
  }

  @PostMapping("/position/{licencePositionId}/subarea-transfer-equity/{subareaKey}/remove/{index}")
  @LicencePositionIsNotRemovedInCorrection
  ModelAndView removeForPosition(
      CorrectionPosition correctionPosition,
      SubareaOption subareaOption,
      @PathVariable int index,
      RedirectAttributes redirectAttributes
  ) {
    var operations = new ArrayList<>(
        subareaTransferEquityCorrectionService.getCommittedSubareaTransferEquityOperations(correctionPosition, subareaOption)
    );

    if (!isOutOfRange(operations, index)) {
      operations.remove(index);
      subareaTransferEquityCorrectionService.commitSubareaTransferEquity(correctionPosition, subareaOption, operations);
      NotificationBanner.newSuccessBannerWithHeader("Equity transfer removed", redirectAttributes);
    }

    return ReverseRouter.redirect(on(this.getClass()).renderSummaryForPosition(correctionPosition, subareaOption));
  }

  private ModelAndView transferEquityModelAndView(
      CorrectionPosition correctionPosition,
      SubareaOption subareaOption,
      LicencePositionTransferEquityForm form,
      LicencePositionState positionState
  ) {
    var equityHoldings = subareaEquityOf(positionState, subareaOption);

    return new ModelAndView("lms/licence/correction/transferEquity")
        .addObject("pageTitle", "Add equity transfer")
        .addObject(PAGE_CAPTION, pageCaption(correctionPosition, subareaOption))
        .addObject("form", form)
        .addObject("licenseeOptions", transferEquityCorrectionService.getLicenseeOptions(equityHoldings))
        .addObject("transferToOptions", transferEquityCorrectionService.getTransferToOptions(equityHoldings))
        .addObject("transferToNewOrganisationUrl",
            ReverseRouter.route(on(this.getClass()).renderNewOrganisationForPosition(correctionPosition, subareaOption)))
        .addObject("newOrganisationSearchUrl",
            SearchSelectorService.route(on(OrganisationUnitRestController.class).searchOrganisationUnits(null)))
        .addObject("preselectedNewOrganisationTransferTo",
            organisationUnitQueryService.getOrganisationUnitSelectOption(form.getNewOrganisationTransferTo()))
        .addObject(BACK_LINK_URL, addTransferBackLinkUrl(correctionPosition, subareaOption));
  }

  private ModelAndView withdrawModelAndView(
      CorrectionPosition correctionPosition,
      SubareaOption subareaOption,
      SubareaTransferEquityOperation operation,
      TransferEquityWithdrawForm form,
      int index
  ) {
    var fromOrganisationName = transferEquityCorrectionService.getTransferEquityViews(List.of(operation))
        .getFirst()
        .transferFromOrganisationName();

    return new ModelAndView("lms/licence/correction/transferEquityWithdraw")
        .addObject(PAGE_CAPTION, pageCaption(correctionPosition, subareaOption))
        .addObject("form", form)
        .addObject("organisationName", fromOrganisationName)
        .addObject("beneficialInterestSubject", subareaOption.label())
        .addObject("submitUrl", withdrawUrl(correctionPosition, subareaOption, index))
        .addObject(BACK_LINK_URL, ReverseRouter.route(on(this.getClass())
            .renderSummaryForPosition(correctionPosition, subareaOption)));
  }

  private String withdrawUrl(CorrectionPosition correctionPosition, SubareaOption subareaOption, int index) {
    return ReverseRouter.route(on(this.getClass()).renderWithdrawForPosition(correctionPosition, subareaOption, index));
  }

  private boolean isOutOfRange(List<SubareaTransferEquityOperation> operations, int index) {
    return index < 0 || index >= operations.size();
  }

  private String addTransferBackLinkUrl(CorrectionPosition correctionPosition, SubareaOption subareaOption) {
    var hasExistingTransfers = !subareaTransferEquityCorrectionService
        .getCommittedSubareaTransferEquityOperations(correctionPosition, subareaOption)
        .isEmpty();
    return hasExistingTransfers
        ? ReverseRouter.route(on(this.getClass()).renderSummaryForPosition(correctionPosition, subareaOption))
        : ReverseRouter.route(on(LicencePositionAddChangeController.class).renderForPosition(correctionPosition));
  }

  private LicencePositionState getPositionState(CorrectionPosition correctionPosition) {
    return licencePositionSpatialService.getStateGoingIntoChange(
        correctionPosition.correction(),
        correctionPosition.positionId(),
        null
    );
  }

  private Map<Integer, BigDecimal> subareaEquityOf(
      LicencePositionState positionState,
      SubareaOption subareaOption
  ) {
    return positionState.subareaEquityOf(subareaOption.feature().getId(), subareaOption.subarea());
  }

  private SubareaTransferEquityOperation toOperation(SubareaOption subareaOption, LicencePositionTransferEquityForm form) {
    return LicenceOperation.newSubareaTransferEquityOperation()
        .withBlockFeatureId(subareaOption.feature().getId())
        .withSubarea(subareaOption.subarea())
        .withTransferFrom(Integer.parseInt(form.getTransferFrom()))
        .withTransferTo(Integer.parseInt(form.selectedTransferTo()))
        .withEquity(form.getEquity().getAsBigDecimal().orElseThrow())
        .build();
  }

  private String pageCaption(CorrectionPosition correctionPosition, SubareaOption subareaOption) {
    return "%s - %s".formatted(
        correctionPosition.correction().getLicence().getLicenceReference(),
        subareaOption.label()
    );
  }
}
