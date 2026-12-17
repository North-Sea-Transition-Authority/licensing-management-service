package uk.co.nstauthority.licensingmanagementservice.summary.diffing;

import java.util.List;
import uk.co.nstauthority.licensingmanagementservice.fds.tag.Tag;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryRow;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.card.SummaryCardDiff;

public record SummaryItemDiff(
    String displayName,
    DiffResult diffResult,
    List<SummaryCardDiff> cards,
    List<SummaryRow> summaryRows,
    List<Tag> tags
) {
}
