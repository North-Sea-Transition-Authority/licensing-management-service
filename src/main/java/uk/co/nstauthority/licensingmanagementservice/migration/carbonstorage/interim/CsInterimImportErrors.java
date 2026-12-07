package uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim;

import java.util.List;

/**
 * Why an upload of the interim CS spreadsheet was rejected. Nothing was written.
 */
public record CsInterimImportErrors(List<String> errors) {
}
