package uk.co.nstauthority.licensingmanagementservice.summary.diffing.value;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryFileView;
import uk.co.nstauthority.licensingmanagementservice.summary.UploadedFileView;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.ItemDiff;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.ItemDiffer;

/**
 * Every application version has its own copies of the files, so files are matched by name rather than id.
 */
public final class UploadedFileDiff {

  private UploadedFileDiff() {
    throw new AssertionError();
  }

  public static List<UploadedFileView> flatten(List<SummaryFileView> fileViews) {
    return fileViews.stream()
        .flatMap(fileView -> fileView.uploadedFileViews().stream())
        .toList();
  }

  public static List<ItemDiff<UploadedFileView>> diff(
      Collection<UploadedFileView> oldFiles,
      Collection<UploadedFileView> newFiles
  ) {
    return ItemDiffer.diff(
        oldFiles,
        newFiles,
        UploadedFileView::fileName,
        (oldFile, newFile) -> Objects.equals(oldFile.fileDescription(), newFile.fileDescription())
            && Objects.equals(oldFile.fileSize(), newFile.fileSize())
    );
  }
}
