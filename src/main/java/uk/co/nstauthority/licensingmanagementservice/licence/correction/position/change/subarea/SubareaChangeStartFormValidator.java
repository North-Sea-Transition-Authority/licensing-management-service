package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subarea;

import jakarta.annotation.Nullable;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.validation.Errors;
import uk.co.fivium.gisframework.feature.Feature;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.transaction.LicenceTransactionService;

@Service
public class SubareaChangeStartFormValidator {

  private static final String FEATURE_ID_FIELD = "featureId";
  private static final String FEATURE_ID_ERROR = "Select the licence block to change";
  private final LicenceTransactionService licenceTransactionService;

  public SubareaChangeStartFormValidator(
      LicenceTransactionService licenceTransactionService
  ) {
    this.licenceTransactionService = licenceTransactionService;
  }

  /**
   * Checks for errors for the subarea change start form.
   * @param positionId id of the position being corrected for validation.
   *                   Nullable when the position is staged and has no id
   */
  public boolean hasErrors(
      @Nullable UUID positionId,
      SubareaChangeStartForm form,
      Errors errors,
      List<Feature> blockFeatures
  ) {
    if (StringUtils.isBlank(form.getFeatureId())) {
      errors.rejectValue(FEATURE_ID_FIELD, "featureId.required", FEATURE_ID_ERROR);
    } else if (!blockFeatureIds(blockFeatures).contains(form.getFeatureId())) {
      errors.rejectValue(FEATURE_ID_FIELD, "featureId.invalid", FEATURE_ID_ERROR);
    } else if (positionId != null && licenceTransactionService.changeExistsOnBlockOnTransaction(
        positionId,
        Set.of(UUID.fromString(form.getFeatureId())),
        SubareaOperation.class)
    ) {
      errors.rejectValue(
          FEATURE_ID_FIELD, "featureId.exists",
          "Select a licence block that does not already have a subarea change on this transaction");
    }
    return errors.hasErrors();
  }

  private Set<String> blockFeatureIds(List<Feature> blockFeatures) {
    return blockFeatures.stream()
        .map(Feature::getId)
        .map(UUID::toString)
        .collect(Collectors.toSet());
  }
}
