package uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim;

import jakarta.annotation.Nullable;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * One row of the Changes_CS_Licences export: what one licence looked like once one change to it was finalised.
 *
 * @param rowNumber     the row in the spreadsheet, the header being row 1, so problems can be found in it
 * @param changeId      the case reference, for example {@code CS/2024/1/1}. One change can touch several licences.
 * @param dateFinalised blank while the change is pending
 */
record CsChangeRow(
    int rowNumber,
    String changeId,
    String licenceReference,
    String transactionType,
    String transactionStatus,
    String licenceStatus,
    @Nullable LocalDate dateFinalised,
    List<CsParty> licensees,
    List<CsParty> explorationOperators,
    List<CsParty> storageOperators
) {

  static final String PENDING = "Pending";

  boolean isPending() {
    return PENDING.equalsIgnoreCase(transactionStatus);
  }

  /**
   * The file that holds this change as pending, if either does. A pending change is never imported.
   *
   * @param csCase the Case Tracker's case for this change, if it has one
   */
  Optional<String> pendingIn(@Nullable CsCase csCase) {
    if (isPending()) {
      return Optional.of("the Changes file");
    }
    if (csCase != null && csCase.isPending()) {
      return Optional.of("the Case Tracker");
    }
    return Optional.empty();
  }

  /**
   * Matches this change to its case in the Case Tracker.
   */
  String changeKey() {
    return CsCase.changeKey(licenceReference, changeId);
  }

  String describe() {
    return "%s %s (Changes row %d)".formatted(licenceReference, changeId, rowNumber);
  }
}
