package uk.co.nstauthority.licensingmanagementservice.licence.operation;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;
import static uk.co.nstauthority.licensingmanagementservice.licence.position.change.util.LicencePositionChangeUtil.NOT_AVAILABLE;
import static uk.co.nstauthority.licensingmanagementservice.licence.position.change.util.LicencePositionChangeUtil.withoutTrailingZeros;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.annotation.Nullable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.AddPositionChangeType;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.SubareaOptionArgumentResolver;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.action.ChangeActionHandler;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.equity.EquityChangeActionHandler;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareatransferequity.LicencePositionSubareaTransferEquityController;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.validation.PositionValidationContext;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.validation.PositionValidationError;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.validation.SubareaEquityPositionRule;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChangeViewContext;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.LicencePositionState;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.PositionChange;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.ChangeViewUrls;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.LicencePositionChangeView;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.SubareaTransferEquityChangeView;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.TransferEquityChangeHoldingView;
import uk.co.nstauthority.licensingmanagementservice.licence.transaction.TransactionValidationScope;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record SubareaTransferEquityOperation(
    UUID blockFeatureId,
    SubareaDetails subarea,
    Integer transferFrom,
    Integer transferTo,
    BigDecimal equity,
    Boolean retainBeneficialInterest
) implements SubareaEquityOperation, EquityTransferrerOperation {

  public SubareaTransferEquityOperation {
    Objects.requireNonNull(blockFeatureId, "blockFeatureId must not be null");
    Objects.requireNonNull(subarea, "subarea must not be null");
    Objects.requireNonNull(transferFrom, "transferFrom must not be null");
    Objects.requireNonNull(transferTo, "transferTo must not be null");
    Objects.requireNonNull(equity, "equity must not be null");
  }

  @Override
  public String type() {
    return SUBAREA_TRANSFER_EQUITY;
  }

  @Override
  public String displayName() {
    return "Subarea transfer equity";
  }

  @Override
  public Class<? extends ChangeActionHandler> changeActionHandlerType() {
    return EquityChangeActionHandler.class;
  }

  @Override
  public String changeName() {
    return "beneficial interest change";
  }

  @Override
  public UUID id() {
    return UUID.randomUUID();
  }

  @Override
  public Set<Integer> organisationUnitIds() {
    return Set.of(transferFrom, transferTo);
  }

  @Override
  public PositionValidationError validate(PositionValidationContext positionValidationContext) {
    if (!AddPositionChangeType.SUBAREA_TRANSFER_EQUITY.isAvailableForCorrection(positionValidationContext.licenceType())) {
      return PositionValidationError.forPosition(
          positionValidationContext,
          SubareaEquityPositionRule.PRODUCTION_LICENCE_ONLY
      );
    }
    return null;
  }

  @Override
  public LicencePositionState applyState(LicencePositionState licencePositionState) {
    if (equity.signum() <= 0) {
      return licencePositionState;
    }

    var equityByOrganisationId = new HashMap<>(licencePositionState.subareaEquityOf(blockFeatureId, subarea));
    var availableEquity = availableEquity(equityByOrganisationId);
    var transferEquity = equity.min(availableEquity);
    var remainingEquity = availableEquity.subtract(transferEquity);

    if (remainingEquity.signum() <= 0 && !Boolean.TRUE.equals(retainBeneficialInterest)) {
      equityByOrganisationId.remove(transferFrom);
    } else {
      equityByOrganisationId.put(transferFrom, withoutTrailingZeros(remainingEquity));
    }

    if (transferEquity.signum() > 0) {
      var receivedEquity = equityByOrganisationId.getOrDefault(transferTo, BigDecimal.ZERO).add(transferEquity);
      equityByOrganisationId.put(transferTo, withoutTrailingZeros(receivedEquity));
    }

    return licencePositionState.withSubareaEquity(blockFeatureId, subarea, equityByOrganisationId);
  }

  public SubareaTransferEquityOperation withSubarea(SubareaDetails subarea) {
    return new SubareaTransferEquityOperation(
        blockFeatureId,
        subarea,
        transferFrom,
        transferTo,
        equity,
        retainBeneficialInterest
    );
  }

  public SubareaTransferEquityOperation withRetainBeneficialInterest(Boolean retainBeneficialInterest) {
    return new SubareaTransferEquityOperation(
        blockFeatureId,
        subarea,
        transferFrom,
        transferTo,
        equity,
        retainBeneficialInterest
    );
  }

  @Override
  public LicencePositionChangeView getChangeView(
      PositionChange change,
      LicencePositionState previousState,
      @Nullable LocalDate currentPositionDate,
      LicencePositionChangeViewContext context,
      ChangeViewUrls urls
  ) {
    var organisationNames = context.organisationNames();
    var startingEquity = previousState.subareaEquityOf(blockFeatureId, subarea);
    var resultingEquity = applyState(previousState).subareaEquityOf(blockFeatureId, subarea);

    return new SubareaTransferEquityChangeView(
        shortSubareaLabel(context.featuresById()),
        List.of(new TransferEquityChangeHoldingView(
            organisationNames.getOrDefault(transferFrom, NOT_AVAILABLE),
            startingEquity.getOrDefault(transferFrom, BigDecimal.ZERO),
            resultingEquity.getOrDefault(transferFrom, BigDecimal.ZERO),
            organisationNames.getOrDefault(transferTo, NOT_AVAILABLE),
            startingEquity.getOrDefault(transferTo, BigDecimal.ZERO),
            resultingEquity.getOrDefault(transferTo, BigDecimal.ZERO),
            equity,
            retainBeneficialInterest
        )),
        change.changeType(),
        urls
    );
  }

  @Override
  public OperationRoutes getOperationUrls() {
    var subareaKey = subareaKey();
    return changeUrlTarget -> {
      if (!OperationRoutes.isStagedEquityChange(changeUrlTarget)) {
        return null;
      }

      return ReverseRouter.route(
          on(LicencePositionSubareaTransferEquityController.class)
              .renderSummaryForPosition(changeUrlTarget.correctionPosition(), null),
          Map.of(SubareaOptionArgumentResolver.SUBAREA_KEY, subareaKey)
      );
    };
  }

  @Override
  public TransactionValidationScope transactionValidationScope() {
    return TransactionValidationScope.PER_SUBAREA;
  }

  public boolean hasEnoughEquityToTransfer(LicencePositionState stateGoingIntoTransfer) {
    return equity.compareTo(availableEquity(stateGoingIntoTransfer.subareaEquityOf(blockFeatureId, subarea))) <= 0;
  }

  public boolean transfersAllEquity(LicencePositionState stateGoingIntoTransfer) {
    return equity.compareTo(availableEquity(stateGoingIntoTransfer.subareaEquityOf(blockFeatureId, subarea))) >= 0;
  }

  private BigDecimal availableEquity(Map<Integer, BigDecimal> equityByOrganisationId) {
    return equityByOrganisationId.getOrDefault(transferFrom, BigDecimal.ZERO).max(BigDecimal.ZERO);
  }

  public static class Builder {

    private UUID blockFeatureId;
    private SubareaDetails subarea;
    private Integer transferFrom;
    private Integer transferTo;
    private BigDecimal equity;
    private Boolean retainBeneficialInterest;

    public Builder withBlockFeatureId(UUID blockFeatureId) {
      this.blockFeatureId = blockFeatureId;
      return this;
    }

    public Builder withSubarea(SubareaDetails subarea) {
      this.subarea = subarea;
      return this;
    }

    public Builder withEquity(BigDecimal equity) {
      this.equity = equity;
      return this;
    }

    public Builder withTransferFrom(Integer transferFrom) {
      this.transferFrom = transferFrom;
      return this;
    }

    public Builder withTransferTo(Integer transferTo) {
      this.transferTo = transferTo;
      return this;
    }

    public Builder withRetainBeneficialInterest(Boolean retainBeneficialInterest) {
      this.retainBeneficialInterest = retainBeneficialInterest;
      return this;
    }

    public SubareaTransferEquityOperation build() {
      return new SubareaTransferEquityOperation(
          blockFeatureId,
          subarea,
          transferFrom,
          transferTo,
          equity,
          retainBeneficialInterest
      );
    }
  }
}
