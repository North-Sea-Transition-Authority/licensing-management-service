package uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim;

import java.util.List;

class CsImportPlanTestUtil {

  private CsImportPlanTestUtil() {
  }

  static Builder newBuilder() {
    return new Builder();
  }

  static final class Builder {

    private List<CsMappedLicence> licences = List.of();
    private List<String> skipped = List.of();
    private List<String> warnings = List.of();

    private Builder() {
    }

    Builder licences(CsMappedLicence... licences) {
      this.licences = List.of(licences);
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

    CsImportPlan build() {
      return new CsImportPlan(licences, skipped, warnings);
    }
  }
}
