package uk.co.nstauthority.licensingmanagementservice.summary.diffing.card;

import jakarta.annotation.Nullable;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.DiffResult;

public record SummaryCardDiff(
    @Nullable String displayName,
    DiffResult diffResult,
    CardDiffBody body
) {
}
