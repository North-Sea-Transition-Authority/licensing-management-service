package uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim;

import java.util.List;

class CsInterimUploadTestUtil {

  private CsInterimUploadTestUtil() {
  }

  static Builder newBuilder() {
    return new Builder();
  }

  static final class Builder {

    private List<CsChangeRow> changes = List.of();
    private List<CsCase> cases = List.of();

    private Builder() {
    }

    Builder changes(CsChangeRow... changes) {
      this.changes = List.of(changes);
      return this;
    }

    Builder changes(List<CsChangeRow> changes) {
      this.changes = changes;
      return this;
    }

    Builder cases(CsCase... cases) {
      this.cases = List.of(cases);
      return this;
    }

    Builder cases(List<CsCase> cases) {
      this.cases = cases;
      return this;
    }

    CsInterimUpload build() {
      return new CsInterimUpload(changes, cases);
    }
  }
}
