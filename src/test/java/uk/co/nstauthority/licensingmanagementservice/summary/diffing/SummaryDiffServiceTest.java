package uk.co.nstauthority.licensingmanagementservice.summary.diffing;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import uk.co.nstauthority.licensingmanagementservice.fds.tag.Tag;
import uk.co.nstauthority.licensingmanagementservice.fds.tag.TagColour;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCard;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryDataView;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryFileView;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryItem;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryRow;
import uk.co.nstauthority.licensingmanagementservice.summary.SummarySection;
import uk.co.nstauthority.licensingmanagementservice.summary.SummarySectionDisplay;
import uk.co.nstauthority.licensingmanagementservice.summary.UploadedFileView;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.card.DetailsCardDiffBody;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.card.SummaryCardDiff;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.card.SummaryCardListDiffService;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.value.SummaryKeyValueDiffService;

class SummaryDiffServiceTest {

  private static final SummaryCardListDiffService CARD_SERVICE =
      new SummaryCardListDiffService(new SummaryKeyValueDiffService());

  private final SummaryDiffService service = new SummaryDiffService(CARD_SERVICE);

  @Test
  void diff_whenItemsUnchanged_thenSameAndNoChanges() {
    var sections = List.of(section(1, item("Item", simple("Card", "k", "v"))));

    var result = service.diff(sections, sections);

    assertThat(result).hasSize(1);
    assertThat(result.getFirst().items().getFirst().diffResult()).isEqualTo(DiffResult.SAME);
    assertThat(service.hasChanges(result)).isFalse();
  }

  @Test
  void diff_whenItemAdded_thenAddedWithAllCardsAdded() {
    var newCard = simple("Card", "k", "v");

    var result = service.diff(List.of(), List.of(section(1, item("Item", newCard))));

    assertThat(result).containsExactly(new SummarySectionDiff(1, SummarySectionDisplay.ACCORDION, List.of(
        new SummaryItemDiff("Item", DiffResult.ADDED, List.of(new SummaryCardDiff(
            "Card",
            DiffResult.ADDED,
            CARD_SERVICE.diff(List.of(), List.of(newCard)).getFirst().body()
        )), List.of(), List.of())
    )));
    assertThat(service.hasChanges(result)).isTrue();
  }

  @Test
  void diff_whenItemRemoved_thenRemovedInOldSection() {
    var oldCard = simple("Card", "k", "v");

    var result = service.diff(List.of(section(2, item("Item", oldCard))), List.of());

    assertThat(result).hasSize(1);
    assertThat(result.getFirst().displayOrder()).isEqualTo(2);
    assertThat(result.getFirst().items().getFirst().diffResult()).isEqualTo(DiffResult.REMOVED);
    assertThat(result.getFirst().items().getFirst().cards().getFirst().diffResult()).isEqualTo(DiffResult.REMOVED);
  }

  @Test
  void diff_whenSectionsReordered_thenSortedByNewDisplayOrder() {
    var oldSections = List.of(
        section(1, item("A", simple("c", "k", "v"))),
        section(2, item("B", simple("c", "k", "v")))
    );
    var newSections = List.of(
        section(1, item("B", simple("c", "k", "v"))),
        section(2, item("A", simple("c", "k", "v")))
    );

    var result = service.diff(oldSections, newSections);

    assertThat(result).extracting(SummarySectionDiff::displayOrder).containsExactly(1, 2);
    assertThat(result.get(0).items()).extracting(SummaryItemDiff::displayName).containsExactly("B");
    assertThat(result.get(1).items()).extracting(SummaryItemDiff::displayName).containsExactly("A");
  }

  @Test
  void diff_whenOnlyChangeIsAFile_thenItemUpdated() {
    var oldFile = file("1", "a.pdf", "desc");
    var newFile = file("2", "a.pdf", "changed");
    var oldSections = List.of(section(1, item("Item", files(oldFile))));
    var newSections = List.of(section(1, item("Item", files(newFile))));

    var result = service.diff(oldSections, newSections);

    var itemDiff = result.getFirst().items().getFirst();
    assertThat(itemDiff.diffResult()).isEqualTo(DiffResult.UPDATED);
    assertThat(itemDiff.cards().getFirst().body())
        .isEqualTo(new DetailsCardDiffBody(List.of(), List.of(ItemDiff.updated(oldFile, newFile))));
  }

  @Test
  void diff_whenItemHasNoCards_thenSame() {
    var emptyItem = new SummaryItem("Item", List.of());

    var result = service.diff(List.of(section(1, emptyItem)), List.of(section(1, emptyItem)));

    assertThat(result.getFirst().items().getFirst())
        .isEqualTo(new SummaryItemDiff("Item", DiffResult.SAME, List.of(), List.of(), List.of()));
  }

  @Test
  void diff_whenSingleCardEachSideWithDifferentHeading_thenPairedAndShowsNewHeading() {
    var oldSections = List.of(section(1, item("Item", simple("Old heading", "k", "v"))));
    var newSections = List.of(section(1, item("Item", simple("New heading", "k", "v2"))));

    var cards = service.diff(oldSections, newSections).getFirst().items().getFirst().cards();

    assertThat(cards).hasSize(1);
    assertThat(cards.getFirst().displayName()).isEqualTo("New heading");
    assertThat(cards.getFirst().diffResult()).isEqualTo(DiffResult.UPDATED);
  }

  @Test
  void diff_whenMultipleCards_thenPairedByHeading() {
    var oldSections = List.of(section(1, new SummaryItem("Item", List.of(
        simple("One", "k", "v"), simple("Two", "k", "v")
    ))));
    var newSections = List.of(section(1, new SummaryItem("Item", List.of(
        simple("Two", "k", "changed"), simple("One", "k", "v")
    ))));

    var cards = service.diff(oldSections, newSections).getFirst().items().getFirst().cards();

    assertThat(cards).extracting(SummaryCardDiff::displayName, SummaryCardDiff::diffResult)
        .containsExactly(
            org.assertj.core.groups.Tuple.tuple("One", DiffResult.SAME),
            org.assertj.core.groups.Tuple.tuple("Two", DiffResult.UPDATED)
        );
  }

  @Test
  void diff_passesRowsAndTagsThroughFromNewerItem() {
    var row = new SummaryRow(List.of());
    var tag = new Tag("Tag", TagColour.BLUE);
    var oldItem = new SummaryItem("Item", List.of(), List.of(), List.of());
    var newItem = new SummaryItem("Item", List.of(), List.of(row), List.of(tag));

    var result = service.diff(List.of(section(1, oldItem)), List.of(section(1, newItem)));

    assertThat(result.getFirst().items().getFirst())
        .isEqualTo(new SummaryItemDiff("Item", DiffResult.SAME, List.of(), List.of(row), List.of(tag)));
  }

  private static SummarySection section(int order, SummaryItem... items) {
    return new SummarySection(order, List.of(items));
  }

  private static SummaryItem item(String name, SummaryCard card) {
    return new SummaryItem(name, List.of(card));
  }

  private static SummaryCard simple(String heading, String key, String value) {
    return SummaryCard.simpleSummaryCardWithHeading(heading, SummaryDataView.newStringKeyValue(key, value));
  }

  private static SummaryCard files(UploadedFileView file) {
    return SummaryCard.filesSummaryCardWithHeading("Files", List.of(new SummaryFileView("key", List.of(file))));
  }

  private static UploadedFileView file(String id, String name, String description) {
    return new UploadedFileView(id, name, "1 KB", description, Instant.parse("2025-01-01T00:00:00Z"), "/d/" + id);
  }
}
