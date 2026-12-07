package uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim;

import java.util.List;

/**
 * The upload cannot be imported as it stands. Thrown before anything is written, carrying every problem found rather
 * than the first, so the spreadsheet can be fixed in one pass.
 */
class CsInterimImportException extends RuntimeException {

  private final transient List<String> errors;

  CsInterimImportException(List<String> errors) {
    super("The carbon storage upload cannot be imported: " + String.join("; ", errors));
    this.errors = List.copyOf(errors);
  }

  List<String> getErrors() {
    return errors;
  }
}
