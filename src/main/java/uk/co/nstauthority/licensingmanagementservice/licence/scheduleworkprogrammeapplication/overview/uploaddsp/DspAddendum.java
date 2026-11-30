package uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.uploaddsp;

import java.util.List;
import java.util.UUID;
import uk.co.fivium.fileuploadlibrary.core.UploadedFile;

// The files from one upload. Its id is the first file's, which is stable while the addendum is current.
public record DspAddendum(List<UploadedFile> files) {

  public UUID id() {
    return files.getFirst().getId();
  }
}
