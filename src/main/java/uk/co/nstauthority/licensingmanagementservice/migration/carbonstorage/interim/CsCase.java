package uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim;

import jakarta.annotation.Nullable;
import java.time.LocalDate;

/**
 * One row of the Case_Tracker export: a case the licensing team has opened against a licence.
 *
 * @param executionDate blank while the case is pending
 */
record CsCase(
    int rowNumber,
    String changeId,
    String licenceReference,
    String status,
    @Nullable LocalDate executionDate
) {

  boolean isPending() {
    return CsChangeRow.PENDING.equalsIgnoreCase(status);
  }

  /**
   * Matches this case to its change in the Changes file.
   */
  String changeKey() {
    return changeKey(licenceReference, changeId);
  }

  static String changeKey(String licenceReference, String changeId) {
    return licenceReference + "|" + changeId;
  }

  String describe() {
    return "%s %s (Case Tracker row %d)".formatted(licenceReference, changeId, rowNumber);
  }
}
