package uk.co.nstauthority.licensingmanagementservice.summary.diffing.card;

import java.util.List;
import uk.co.nstauthority.licensingmanagementservice.summary.UploadedFileView;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.ItemDiff;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.value.SummaryKeyValueDiff;

/**
 * The diff of a card made of key/values, files, or both. A part the card does not have is an empty list.
 */
public record DetailsCardDiffBody(
    List<SummaryKeyValueDiff> keyValues,
    List<ItemDiff<UploadedFileView>> files
) implements CardDiffBody {

  @Override
  public CardDiffBodyType type() {
    return CardDiffBodyType.DETAILS;
  }

  @Override
  public boolean hasChanges() {
    return keyValues.stream().anyMatch(keyValue -> keyValue.diffResult().isChanged())
        || files.stream().anyMatch(file -> file.diffResult().isChanged());
  }
}
