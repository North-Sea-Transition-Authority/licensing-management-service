package uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim;

import java.util.List;

/**
 * What the import will write, worked out from the upload before anything is written.
 *
 * @param skipped  the changes left out, and why
 * @param warnings things in the spreadsheet worth checking, which did not stop the import
 */
record CsImportPlan(List<CsMappedLicence> licences, List<String> skipped, List<String> warnings) {
}
