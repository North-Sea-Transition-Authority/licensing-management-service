package uk.co.nstauthority.licensingmanagementservice.summary.diffing.card;

import jakarta.annotation.Nullable;
import java.util.List;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryTableRow;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.ItemDiff;

public record TableCardDiffBody(
    @Nullable SummaryTableRow heading,
    List<ItemDiff<SummaryTableRow>> rows
) implements CardDiffBody {

  @Override
  public CardDiffBodyType type() {
    return CardDiffBodyType.TABLE;
  }

  @Override
  public boolean hasChanges() {
    return rows.stream().anyMatch(row -> row.diffResult().isChanged());
  }
}
