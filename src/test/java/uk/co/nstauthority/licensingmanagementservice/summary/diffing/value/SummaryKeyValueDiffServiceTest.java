package uk.co.nstauthority.licensingmanagementservice.summary.diffing.value;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import uk.co.nstauthority.licensingmanagementservice.summary.ExternalUrlView;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryKeyValue;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryValueType;
import uk.co.nstauthority.licensingmanagementservice.summary.UploadedFileView;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.DiffResult;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.ItemDiff;

class SummaryKeyValueDiffServiceTest {

  private final SummaryKeyValueDiffService service = new SummaryKeyValueDiffService();

  @Test
  void diff_whenUnchanged_thenSame() {
    var result = service.diff(List.of(string("k", "v")), List.of(string("k", "v")));

    assertThat(result).containsExactly(new SummaryKeyValueDiff(
        DiffResult.SAME, "k", SummaryValueType.STRING_VALUE, List.of(ItemDiff.same("v", "v"))
    ));
  }

  @Test
  void diff_whenKeyAdded_thenAddedAfterExistingKeys() {
    var result = service.diff(List.of(string("a", "1")), List.of(string("b", "2"), string("a", "1")));

    assertThat(result).containsExactly(
        new SummaryKeyValueDiff(DiffResult.SAME, "a", SummaryValueType.STRING_VALUE, List.of(ItemDiff.same("1", "1"))),
        new SummaryKeyValueDiff(DiffResult.ADDED, "b", SummaryValueType.STRING_VALUE, List.of(ItemDiff.added("2")))
    );
  }

  @Test
  void diff_whenKeyRemoved_thenRemoved() {
    var result = service.diff(List.of(string("a", "1")), List.of());

    assertThat(result).containsExactly(
        new SummaryKeyValueDiff(DiffResult.REMOVED, "a", SummaryValueType.STRING_VALUE, List.of(ItemDiff.removed("1")))
    );
  }

  @Test
  void diff_whenValueChanged_thenUpdated() {
    var result = service.diff(List.of(string("a", "1")), List.of(string("a", "2")));

    assertThat(result).containsExactly(new SummaryKeyValueDiff(
        DiffResult.UPDATED, "a", SummaryValueType.STRING_VALUE, List.of(ItemDiff.removed("1"), ItemDiff.added("2"))
    ));
  }

  @Test
  void diff_whenMultipleValuesWithPartialChange_thenUpdatedWithPerItemResults() {
    var result = service.diff(List.of(string("a", "1", "2")), List.of(string("a", "2", "3")));

    assertThat(result).containsExactly(new SummaryKeyValueDiff(
        DiffResult.UPDATED,
        "a",
        SummaryValueType.STRING_VALUE,
        List.of(ItemDiff.removed("1"), ItemDiff.same("2", "2"), ItemDiff.added("3"))
    ));
  }

  @Test
  void diff_whenExternalUrlHasSameLinkTextButDifferentUrl_thenRemovedAndAdded() {
    var oldUrl = new ExternalUrlView("link", "https://old");
    var newUrl = new ExternalUrlView("link", "https://new");

    var result = service.diff(
        List.of(new SummaryKeyValue("a", SummaryValueType.EXTERNAL_URL_VALUE, List.of(oldUrl))),
        List.of(new SummaryKeyValue("a", SummaryValueType.EXTERNAL_URL_VALUE, List.of(newUrl)))
    );

    assertThat(result).containsExactly(new SummaryKeyValueDiff(
        DiffResult.UPDATED,
        "a",
        SummaryValueType.EXTERNAL_URL_VALUE,
        List.of(ItemDiff.removed(oldUrl), ItemDiff.added(newUrl))
    ));
  }

  @Test
  void diff_whenMapValuesDiffer_thenNewValuesShownAsSame() {
    var result = service.diff(
        List.of(new SummaryKeyValue("a", SummaryValueType.MAP_VALUE, List.of("old"))),
        List.of(new SummaryKeyValue("a", SummaryValueType.MAP_VALUE, List.of("new")))
    );

    assertThat(result).containsExactly(new SummaryKeyValueDiff(
        DiffResult.SAME, "a", SummaryValueType.MAP_VALUE, List.of(ItemDiff.same("new", "new"))
    ));
  }

  @Test
  void diff_whenFileHasNewIdButOtherwiseIdentical_thenSame() {
    var oldFile = file("1", "a.pdf", "1 KB", "desc");
    var newFile = file("2", "a.pdf", "1 KB", "desc");

    var result = service.diff(files(oldFile), files(newFile));

    assertThat(result).containsExactly(fileDiff(DiffResult.SAME, ItemDiff.same(oldFile, newFile)));
  }

  @Test
  void diff_whenFileRenamed_thenRemovedAndAdded() {
    var oldFile = file("1", "a.pdf", "1 KB", "desc");
    var newFile = file("2", "b.pdf", "1 KB", "desc");

    var result = service.diff(files(oldFile), files(newFile));

    assertThat(result).containsExactly(
        fileDiff(DiffResult.UPDATED, ItemDiff.removed(oldFile), ItemDiff.added(newFile))
    );
  }

  @Test
  void diff_whenFileDescriptionChanged_thenUpdated() {
    var oldFile = file("1", "a.pdf", "1 KB", "old desc");
    var newFile = file("2", "a.pdf", "1 KB", "new desc");

    var result = service.diff(files(oldFile), files(newFile));

    assertThat(result).containsExactly(fileDiff(DiffResult.UPDATED, ItemDiff.updated(oldFile, newFile)));
  }

  @Test
  void diff_whenFileSizeChanged_thenUpdated() {
    var oldFile = file("1", "a.pdf", "1 KB", "desc");
    var newFile = file("2", "a.pdf", "2 KB", "desc");

    var result = service.diff(files(oldFile), files(newFile));

    assertThat(result).containsExactly(fileDiff(DiffResult.UPDATED, ItemDiff.updated(oldFile, newFile)));
  }

  @Test
  void diff_whenFileDescriptionsAreNullOnBothSides_thenSame() {
    var oldFile = file("1", "a.pdf", "1 KB", null);
    var newFile = file("2", "a.pdf", "1 KB", null);

    var result = service.diff(files(oldFile), files(newFile));

    assertThat(result).containsExactly(fileDiff(DiffResult.SAME, ItemDiff.same(oldFile, newFile)));
  }

  private static SummaryKeyValue string(String key, String... values) {
    return new SummaryKeyValue(key, SummaryValueType.STRING_VALUE, List.of(values));
  }

  private static List<SummaryKeyValue> files(UploadedFileView file) {
    return List.of(new SummaryKeyValue("files", SummaryValueType.FILE_VALUE, List.of(file)));
  }

  @SafeVarargs
  private static SummaryKeyValueDiff fileDiff(DiffResult diffResult, ItemDiff<UploadedFileView>... itemDiffs) {
    return new SummaryKeyValueDiff(
        diffResult,
        "files",
        SummaryValueType.FILE_VALUE,
        java.util.Arrays.stream(itemDiffs).map(ItemDiff::asObjectDiff).toList()
    );
  }

  private static UploadedFileView file(String id, String name, String size, String description) {
    return new UploadedFileView(id, name, size, description, Instant.parse("2025-01-01T00:00:00Z"), "/download/" + id);
  }
}
