package uk.co.nstauthority.licensingmanagementservice.summary.diffing.card;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCard;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryDataView;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryFileAndDetailsView;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryFileView;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryTableRow;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryTableView;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryValueType;
import uk.co.nstauthority.licensingmanagementservice.summary.UploadedFileView;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.DiffResult;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.ItemDiff;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.value.SummaryKeyValueDiff;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.value.SummaryKeyValueDiffService;

class SummaryCardListDiffServiceTest {

  private final SummaryCardListDiffService service = new SummaryCardListDiffService(new SummaryKeyValueDiffService());

  @Test
  void diff_whenSimpleCardValueChanged_thenKeyValueBodyWithUpdatedCard() {
    var oldCard = SummaryCard.simpleSummaryCard(SummaryDataView.newStringKeyValue("k", "old"));
    var newCard = SummaryCard.simpleSummaryCard(SummaryDataView.newStringKeyValue("k", "new"));

    var result = service.diff(List.of(oldCard), List.of(newCard));

    assertThat(result).containsExactly(new SummaryCardDiff(
        null,
        DiffResult.UPDATED,
        new DetailsCardDiffBody(List.of(new SummaryKeyValueDiff(
            DiffResult.UPDATED,
            "k",
            SummaryValueType.STRING_VALUE,
            List.of(ItemDiff.removed("old"), ItemDiff.added("new"))
        )), List.of())
    ));
  }

  @Test
  void diff_whenSimpleCardAdded_thenAllKeyValuesAdded() {
    var newCard = SummaryCard.simpleSummaryCard(SummaryDataView.newStringKeyValue("k", "v"));

    var result = service.diff(List.of(), List.of(newCard));

    assertThat(result).containsExactly(new SummaryCardDiff(
        null,
        DiffResult.ADDED,
        new DetailsCardDiffBody(List.of(new SummaryKeyValueDiff(
            DiffResult.ADDED, "k", SummaryValueType.STRING_VALUE, List.of(ItemDiff.added("v"))
        )), List.of())
    ));
  }

  @Test
  void diff_whenFilesCardHasFilesInDifferentFileViews_thenFlattenedAndMatchedByName() {
    var oldFile = file("1", "a.pdf");
    var newFile = file("2", "a.pdf");
    var addedFile = file("3", "b.pdf");
    var oldCard = SummaryCard.filesSummaryCardWithHeading("h", List.of(new SummaryFileView("key1", List.of(oldFile))));
    var newCard = SummaryCard.filesSummaryCardWithHeading(
        "h",
        List.of(new SummaryFileView("key2", List.of(newFile)), new SummaryFileView("key3", List.of(addedFile)))
    );

    var result = service.diff(List.of(oldCard), List.of(newCard));

    assertThat(result).containsExactly(new SummaryCardDiff(
        "h",
        DiffResult.UPDATED,
        new DetailsCardDiffBody(List.of(), List.of(ItemDiff.same(oldFile, newFile), ItemDiff.added(addedFile)))
    ));
  }

  @Test
  void diff_whenTableRowsChanged_thenNewHeadingKeptAndWholeRowsDiffed() {
    var oldCard = SummaryCard.tableSummaryCard(
        SummaryTableView.newWithHeading("Old heading").addRow("a").addRow("b")
    );
    var newCard = SummaryCard.tableSummaryCard(
        SummaryTableView.newWithHeading("New heading").addRow("b").addRow("c")
    );

    var result = service.diff(List.of(oldCard), List.of(newCard));

    assertThat(result).containsExactly(new SummaryCardDiff(
        null,
        DiffResult.UPDATED,
        new TableCardDiffBody(
            new SummaryTableRow(List.of("New heading")),
            List.of(
                ItemDiff.removed(new SummaryTableRow(List.of("a"))),
                ItemDiff.same(new SummaryTableRow(List.of("b")), new SummaryTableRow(List.of("b"))),
                ItemDiff.added(new SummaryTableRow(List.of("c")))
            )
        )
    ));
  }

  @Test
  void diff_whenTableCardRemoved_thenAllRowsRemovedWithOldHeading() {
    var oldCard = SummaryCard.tableSummaryCard(SummaryTableView.newWithHeading("Heading").addRow("a"));

    var result = service.diff(List.of(oldCard), List.of());

    assertThat(result).containsExactly(new SummaryCardDiff(
        null,
        DiffResult.REMOVED,
        new TableCardDiffBody(
            new SummaryTableRow(List.of("Heading")),
            List.of(ItemDiff.removed(new SummaryTableRow(List.of("a"))))
        )
    ));
  }

  @Test
  void diff_whenFilesAndDetailsCardUnchangedExceptFileId_thenSame() {
    var oldFile = file("1", "a.pdf");
    var newFile = file("2", "a.pdf");
    var oldCard = SummaryCard.filesAndDetailsSummaryCard("h", new SummaryFileAndDetailsView(
        SummaryDataView.newStringKeyValue("k", "v"), List.of(new SummaryFileView("f", List.of(oldFile)))
    ));
    var newCard = SummaryCard.filesAndDetailsSummaryCard("h", new SummaryFileAndDetailsView(
        SummaryDataView.newStringKeyValue("k", "v"), List.of(new SummaryFileView("f", List.of(newFile)))
    ));

    var result = service.diff(List.of(oldCard), List.of(newCard));

    assertThat(result).containsExactly(new SummaryCardDiff(
        "h",
        DiffResult.SAME,
        new DetailsCardDiffBody(
            List.of(new SummaryKeyValueDiff(
                DiffResult.SAME, "k", SummaryValueType.STRING_VALUE, List.of(ItemDiff.same("v", "v"))
            )),
            List.of(ItemDiff.same(oldFile, newFile))
        )
    ));
  }

  @Test
  void diff_whenEmptyCardRemoved_thenBodyWrapsOldCard() {
    var oldCard = SummaryCard.emptySummaryCard();

    var result = service.diff(List.of(oldCard), List.of());

    assertThat(result).containsExactly(new SummaryCardDiff(
        null,
        DiffResult.REMOVED,
        new UnchangedCardDiffBody(oldCard)
    ));
  }

  private static UploadedFileView file(String id, String name) {
    return new UploadedFileView(id, name, "1 KB", "desc", Instant.parse("2025-01-01T00:00:00Z"), "/download/" + id);
  }
}
