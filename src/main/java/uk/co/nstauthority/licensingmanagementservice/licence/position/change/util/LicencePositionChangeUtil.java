package uk.co.nstauthority.licensingmanagementservice.licence.position.change.util;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChange;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.LicencePositionChangeType;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.UpdateChangeOperations;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.UpdateLicencePositionPayload;

public final class LicencePositionChangeUtil {

  public static final String NOT_AVAILABLE = "Not available";
  public static final String UNKNOWN_BLOCK = "Unknown block";

  private LicencePositionChangeUtil() {
    throw new IllegalStateException("Utility class should not be instantiated.");
  }

  public static List<LicencePositionChangeType> removeChangeById(
      List<LicencePositionChangeType> changes,
      String changeId
  ) {
    return changes.stream()
        .filter(change -> !changeId.equals(change.changeId()))
        .toList();
  }

  public static boolean positionDateAndOrderUnchanged(LicencePositionStagedPayload positionStagedPayload) {
    var payload = (UpdateLicencePositionPayload) positionStagedPayload.getPayload();
    var licencePosition = positionStagedPayload.getTargetLicencePosition();
    var dateUnchanged = payload.effectiveDate() == null
        || payload.effectiveDate().equals(licencePosition.getPositionDate());
    var orderUnchanged = payload.effectiveDateOrder() == null
        || Objects.equals(payload.effectiveDateOrder(), licencePosition.getPositionDateOrder());
    return dateUnchanged && orderUnchanged;
  }

  public static Map<String, UUID> getUpdatedChangePositionIds(
      Collection<LicencePositionStagedPayload> positionStagedPayloads
  ) {
    var positionIdsByChangeId = new HashMap<String, UUID>();

    positionStagedPayloads.stream()
        .filter(positionStagedPayload -> positionStagedPayload.getPayload() != null)
        .forEach(positionStagedPayload -> positionStagedPayload.getPayload()
            .changesOfType(UpdateChangeOperations.class)
            .forEach(change -> positionIdsByChangeId.put(change.changeId(), positionStagedPayload.getPositionId())));

    return positionIdsByChangeId;
  }

  public static List<LicencePositionChange> withoutMovedAwayChanges(
      List<LicencePositionChange> liveChanges,
      UUID licencePositionId,
      Map<String, UUID> updatedChangePositionIds
  ) {
    return liveChanges.stream()
        .filter(liveChange -> !isMovedAway(liveChange.getId().toString(), licencePositionId, updatedChangePositionIds))
        .toList();
  }

  public static boolean isMovedAway(
      String changeId,
      UUID licencePositionId,
      Map<String, UUID> updatedChangePositionIds
  ) {
    var stagedOnPositionId = updatedChangePositionIds.get(changeId);
    return stagedOnPositionId != null && !stagedOnPositionId.equals(licencePositionId);
  }

  public static BigDecimal withoutTrailingZeros(BigDecimal equity) {
    // via the plain string, as stripTrailingZeros alone turns 100 into 1E+2
    return new BigDecimal(equity.stripTrailingZeros().toPlainString());
  }

}
