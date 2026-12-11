package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.partialsurrender;

import jakarta.annotation.Nullable;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.validation.Errors;
import uk.co.fivium.gisframework.feature.Feature;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.validation.PartialSurrenderOperationRule;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.PartialSurrenderOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.LicencePositionState;
import uk.co.nstauthority.licensingmanagementservice.licence.transaction.LicenceTransactionService;

@Service
public class PartialSurrenderDetailsFormValidator {

  private static final String FEATURE_IDS_FIELD = "featureIds";
  private final LicenceTransactionService licenceTransactionService;

  public PartialSurrenderDetailsFormValidator(LicenceTransactionService licenceTransactionService) {
    this.licenceTransactionService = licenceTransactionService;
  }

  /**
   * Checks for errors in a partial surrender selection.
   *
   * @param positionId       id of the position a partial surrender takes place,
   *                         nullable when the validator is not checking a position as in
   *                         {@link PartialSurrenderValidator#validateForms(PartialSurrenderOperation, LicencePositionState)}
   * @param excludedChangeId id of the current live operation being corrected. Passed into the transaction level
   *                         validation to ensure a correction does not trigger itself. Nullable when not correcting
   */
  public boolean hasErrors(
      PartialSurrenderDetailsForm form,
      Errors errors,
      Collection<Feature> surrenderableBlockFeatures,
      @Nullable UUID positionId,
      @Nullable UUID excludedChangeId
  ) {
    if (CollectionUtils.isEmpty(form.getFeatureIds())) {
      errors.rejectValue(
          FEATURE_IDS_FIELD,
          "featureIds.required",
          PartialSurrenderOperationRule.BLOCKS_REQUIRED.getMessage()
      );
    } else if (!surrenderableFeatureIds(surrenderableBlockFeatures).containsAll(form.getFeatureIds())) {
      errors.rejectValue(
          FEATURE_IDS_FIELD,
          "featureIds.invalid",
          PartialSurrenderOperationRule.BLOCKS_REQUIRED.getMessage()
      );
    } else if (positionId != null && licenceTransactionService.changeExistsOnBlockOnTransaction(
        positionId,
        form.getFeatureIds(),
        PartialSurrenderOperation.class,
        excludedChangeId
    )) {
      errors.rejectValue(
          FEATURE_IDS_FIELD,
          "featureIds.alreadyOperated",
          PartialSurrenderOperationRule.BLOCKS_ALREADY_CHANGED.getMessage()
      );
    }

    return errors.hasErrors();
  }

  private Set<UUID> surrenderableFeatureIds(Collection<Feature> blockFeatures) {
    return blockFeatures.stream()
        .map(Feature::getId)
        .collect(Collectors.toSet());
  }
}
