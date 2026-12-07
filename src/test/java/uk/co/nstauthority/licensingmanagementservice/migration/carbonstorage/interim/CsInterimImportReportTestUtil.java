package uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim;

import java.util.List;

class CsInterimImportReportTestUtil {

  private CsInterimImportReportTestUtil() {
  }

  static Builder newBuilder() {
    return new Builder();
  }

  static final class Builder {

    private int licencesCreated;
    private int licencesReplaced;
    private int transactionsSaved;
    private int positionsSaved;
    private int changesSaved;
    private List<String> skipped = List.of();
    private List<String> warnings = List.of();

    private Builder() {
    }

    Builder licencesCreated(int licencesCreated) {
      this.licencesCreated = licencesCreated;
      return this;
    }

    Builder licencesReplaced(int licencesReplaced) {
      this.licencesReplaced = licencesReplaced;
      return this;
    }

    Builder transactionsSaved(int transactionsSaved) {
      this.transactionsSaved = transactionsSaved;
      return this;
    }

    Builder positionsSaved(int positionsSaved) {
      this.positionsSaved = positionsSaved;
      return this;
    }

    Builder changesSaved(int changesSaved) {
      this.changesSaved = changesSaved;
      return this;
    }

    Builder skipped(String... skipped) {
      this.skipped = List.of(skipped);
      return this;
    }

    Builder warnings(String... warnings) {
      this.warnings = List.of(warnings);
      return this;
    }

    CsInterimImportReport build() {
      return new CsInterimImportReport(
          licencesCreated,
          licencesReplaced,
          transactionsSaved,
          positionsSaved,
          changesSaved,
          skipped,
          warnings
      );
    }
  }
}
