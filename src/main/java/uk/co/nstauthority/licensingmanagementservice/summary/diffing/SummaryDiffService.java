package uk.co.nstauthority.licensingmanagementservice.summary.diffing;

import jakarta.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import org.springframework.stereotype.Service;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCard;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryItem;
import uk.co.nstauthority.licensingmanagementservice.summary.SummarySection;
import uk.co.nstauthority.licensingmanagementservice.summary.SummarySectionDisplay;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.card.SummaryCardListDiffService;

@Service
public class SummaryDiffService {

  private final SummaryCardListDiffService summaryCardListDiffService;

  public SummaryDiffService(SummaryCardListDiffService summaryCardListDiffService) {
    this.summaryCardListDiffService = summaryCardListDiffService;
  }

  /**
   * Items are matched across sections by display name. They are grouped back into sections using the newer
   * version's section ordering, or the older version's for removed items.
   */
  public List<SummarySectionDiff> diff(List<SummarySection> oldSections, List<SummarySection> newSections) {
    var itemDiffs = ItemDiffer.diff(
        flatten(oldSections),
        flatten(newSections),
        sectionItem -> sectionItem.item().displayName()
    );

    var itemsBySection = new LinkedHashMap<SectionKey, List<SummaryItemDiff>>();
    for (var itemDiff : itemDiffs) {
      var displayed = itemDiff.displayValue();
      var sectionKey = new SectionKey(displayed.section().displayOrder(), displayed.section().display());
      itemsBySection.computeIfAbsent(sectionKey, key -> new ArrayList<>()).add(toItemDiff(itemDiff));
    }

    return itemsBySection.entrySet().stream()
        .map(entry -> new SummarySectionDiff(entry.getKey().displayOrder(), entry.getKey().display(), entry.getValue()))
        .sorted(Comparator.comparingInt(SummarySectionDiff::displayOrder))
        .toList();
  }

  public boolean hasChanges(List<SummarySectionDiff> sectionDiffs) {
    return sectionDiffs.stream()
        .flatMap(section -> section.items().stream())
        .anyMatch(item -> item.diffResult().isChanged());
  }

  private SummaryItemDiff toItemDiff(ItemDiff<SectionItem> itemDiff) {
    var displayedItem = itemDiff.displayValue().item();
    var cardDiffs = summaryCardListDiffService.diff(
        cardsOf(itemDiff.oldValue()),
        cardsOf(itemDiff.newValue())
    );

    var diffResult = DiffResult.resolve(
        itemDiff.diffResult(),
        cardDiffs.stream().anyMatch(card -> card.diffResult().isChanged())
    );

    return new SummaryItemDiff(
        displayedItem.displayName(),
        diffResult,
        cardDiffs,
        displayedItem.summaryRows(),
        displayedItem.tags()
    );
  }

  private List<SummaryCard> cardsOf(@Nullable SectionItem sectionItem) {
    return sectionItem == null ? List.of() : sectionItem.item().summaryCards();
  }

  private List<SectionItem> flatten(List<SummarySection> sections) {
    return sections.stream()
        .flatMap(section -> section.summaryItems().stream().map(item -> new SectionItem(section, item)))
        .toList();
  }

  private record SectionItem(SummarySection section, SummaryItem item) {
  }

  private record SectionKey(int displayOrder, SummarySectionDisplay display) {
  }
}
