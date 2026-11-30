package uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.uploaddsp;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public record CurrentDspView(
    String decisionDate,
    List<DspFileView> files,
    List<DspAddendumView> addendums,
    String uploadedBy
) {

  public record DspFileView(String name, String downloadUrl, String description) {
  }

  public record DspAddendumView(UUID id, List<DspFileView> files, String uploadedBy, String uploadedAt) {

    public String fileNames() {
      return files.stream().map(DspFileView::name).collect(Collectors.joining(", "));
    }
  }
}
