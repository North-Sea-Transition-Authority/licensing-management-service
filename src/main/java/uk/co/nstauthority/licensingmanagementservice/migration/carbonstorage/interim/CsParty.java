package uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim;

import jakarta.annotation.Nullable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * One licensee, exploration operator or storage operator named in a row of the interim CS spreadsheet. A row names
 * everyone who has ever held the role, past holders included, so the start and end dates are what say whether the
 * organisation held it at the row's change.
 *
 * @param registeredNumber   the Companies House number, which is how the organisation is found in the Energy Portal
 * @param beneficialInterest the percentage held, only given for licensees
 */
record CsParty(
    String name,
    String registeredNumber,
    @Nullable BigDecimal beneficialInterest,
    @Nullable LocalDate startDate,
    @Nullable LocalDate endDate
) {

  /**
   * Whether the organisation held the role on the given date. A blank start date has held it from the start, and a
   * blank end date still holds it. The end date is the first day it no longer holds the role.
   */
  boolean heldOn(LocalDate date) {
    var started = startDate == null || !startDate.isAfter(date);
    var notEnded = endDate == null || endDate.isAfter(date);
    return started && notEnded;
  }
}
