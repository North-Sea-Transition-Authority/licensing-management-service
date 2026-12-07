package uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim;

import java.time.LocalDate;
import java.util.List;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenceOperation;

/**
 * A position a licence is to be given, for one change in the interim CS spreadsheet.
 *
 * @param changeId the case reference, which becomes the regulator reference of the position's transaction
 * @param changes  the operations of each change to save on the position, in order. Empty when the change touched
 *                 nothing this import carries across, such as a work programme amendment.
 */
record CsMappedPosition(String changeId, LocalDate positionDate, List<List<LicenceOperation>> changes) {
}
