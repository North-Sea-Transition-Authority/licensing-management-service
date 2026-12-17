package uk.co.nstauthority.licensingmanagementservice.summary.diffing.card;

import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCard;

public record UnchangedCardDiffBody(SummaryCard card) implements CardDiffBody {

  @Override
  public CardDiffBodyType type() {
    return CardDiffBodyType.UNCHANGED;
  }

  @Override
  public boolean hasChanges() {
    return false;
  }
}
