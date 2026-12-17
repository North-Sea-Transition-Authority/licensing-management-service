package uk.co.nstauthority.licensingmanagementservice.summary.diffing.card;

import jakarta.annotation.Nullable;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCard;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCardType;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryDataView;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryFileAndDetailsView;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryFileView;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryKeyValue;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryTableRow;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryTableView;
import uk.co.nstauthority.licensingmanagementservice.summary.UploadedFileView;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.DiffResult;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.ItemDiff;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.ItemDiffer;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.value.SummaryKeyValueDiffService;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.value.UploadedFileDiff;

@Service
public class SummaryCardListDiffService {

  private final SummaryKeyValueDiffService summaryKeyValueDiffService;

  public SummaryCardListDiffService(SummaryKeyValueDiffService summaryKeyValueDiffService) {
    this.summaryKeyValueDiffService = summaryKeyValueDiffService;
  }

  /**
   * A card type with exactly one card on each side is paired regardless of heading, as headings can be dynamic. All
   * other cards are paired by type and heading.
   */
  public List<SummaryCardDiff> diff(List<SummaryCard> oldCards, List<SummaryCard> newCards) {
    if (oldCards.isEmpty() && newCards.isEmpty()) {
      return List.of();
    }

    var newCardCounts = countByType(newCards);
    var singleCardTypes = countByType(oldCards).entrySet().stream()
        .filter(entry -> entry.getValue() == 1 && newCardCounts.getOrDefault(entry.getKey(), 0L) == 1)
        .map(Map.Entry::getKey)
        .collect(Collectors.toSet());

    return ItemDiffer.diff(
            oldCards,
            newCards,
            card -> new CardKey(
                card.summaryCardType(),
                singleCardTypes.contains(card.summaryCardType()) ? null : card.displayName()
            )
        )
        .stream()
        .map(this::toCardDiff)
        .toList();
  }

  private Map<SummaryCardType, Long> countByType(Collection<SummaryCard> cards) {
    return cards.stream().collect(Collectors.groupingBy(SummaryCard::summaryCardType, Collectors.counting()));
  }

  private SummaryCardDiff toCardDiff(ItemDiff<SummaryCard> cardDiff) {
    var displayed = cardDiff.displayValue();
    var body = diffBody(displayed, cardDiff.oldValue(), cardDiff.newValue());
    var diffResult = DiffResult.resolve(cardDiff.diffResult(), body.hasChanges());

    return new SummaryCardDiff(displayed.displayName(), diffResult, body);
  }

  /**
   * Either card is null when the card was added or removed; the null side is treated as empty. The displayed card is
   * the newer card, or the older one if the card was removed.
   */
  private CardDiffBody diffBody(
      SummaryCard displayedCard,
      @Nullable SummaryCard oldCard,
      @Nullable SummaryCard newCard
  ) {
    return switch (displayedCard.summaryCardType()) {
      case SIMPLE_SUMMARY, FILES_SUMMARY, FILES_AND_DETAILS_SUMMARY -> new DetailsCardDiffBody(
          summaryKeyValueDiffService.diff(keyValuesOf(oldCard), keyValuesOf(newCard)),
          UploadedFileDiff.diff(filesOf(oldCard), filesOf(newCard))
      );
      case TABLE_SUMMARY -> tableBody(displayedCard, oldCard, newCard);
      case EMPTY_SUMMARY -> new UnchangedCardDiffBody(displayedCard);
    };
  }

  /**
   * The first row of a table is its heading. The newer heading is kept and the remaining rows are compared as whole
   * rows, so a changed row is a removal plus an addition.
   */
  private TableCardDiffBody tableBody(
      SummaryCard displayedCard,
      @Nullable SummaryCard oldCard,
      @Nullable SummaryCard newCard
  ) {
    var displayedRows = tableRows(displayedCard);
    var heading = displayedRows.isEmpty() ? null : displayedRows.getFirst();
    return new TableCardDiffBody(heading, ItemDiffer.diff(bodyRows(oldCard), bodyRows(newCard)));
  }

  private List<SummaryTableRow> bodyRows(@Nullable SummaryCard card) {
    var rows = tableRows(card);
    return rows.isEmpty() ? rows : rows.subList(1, rows.size());
  }

  private List<SummaryTableRow> tableRows(@Nullable SummaryCard card) {
    return card == null ? List.of() : ((SummaryTableView) card.summaryData()).tableRows();
  }

  private List<SummaryKeyValue> keyValuesOf(@Nullable SummaryCard card) {
    if (card == null) {
      return List.of();
    }
    return switch (card.summaryCardType()) {
      case SIMPLE_SUMMARY -> ((SummaryDataView) card.summaryData()).keyValues();
      case FILES_AND_DETAILS_SUMMARY -> ((SummaryFileAndDetailsView) card.summaryData()).summaryData().keyValues();
      case FILES_SUMMARY, TABLE_SUMMARY, EMPTY_SUMMARY -> List.of();
    };
  }

  @SuppressWarnings("unchecked")
  private List<UploadedFileView> filesOf(@Nullable SummaryCard card) {
    if (card == null) {
      return List.of();
    }
    return switch (card.summaryCardType()) {
      case FILES_SUMMARY -> UploadedFileDiff.flatten((List<SummaryFileView>) card.summaryData());
      case FILES_AND_DETAILS_SUMMARY ->
          UploadedFileDiff.flatten(((SummaryFileAndDetailsView) card.summaryData()).fileViews());
      case SIMPLE_SUMMARY, TABLE_SUMMARY, EMPTY_SUMMARY -> List.of();
    };
  }

  private record CardKey(SummaryCardType type, @Nullable String displayName) {
  }
}
