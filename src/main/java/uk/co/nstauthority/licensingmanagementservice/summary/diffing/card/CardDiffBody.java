package uk.co.nstauthority.licensingmanagementservice.summary.diffing.card;

public sealed interface CardDiffBody permits DetailsCardDiffBody, TableCardDiffBody, UnchangedCardDiffBody {

  CardDiffBodyType type();

  boolean hasChanges();
}

