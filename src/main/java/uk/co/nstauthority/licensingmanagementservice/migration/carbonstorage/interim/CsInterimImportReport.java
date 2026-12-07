package uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim;

import java.util.List;

/**
 * What an import of the interim CS spreadsheet wrote.
 *
 * @param licencesReplaced licences that already existed, whose positions were cleared and rebuilt
 * @param skipped          the changes left out, and why
 * @param warnings         things in the spreadsheet worth checking, which did not stop the import
 */
public record CsInterimImportReport(
    int licencesCreated,
    int licencesReplaced,
    int transactionsSaved,
    int positionsSaved,
    int changesSaved,
    List<String> skipped,
    List<String> warnings
) {
}
