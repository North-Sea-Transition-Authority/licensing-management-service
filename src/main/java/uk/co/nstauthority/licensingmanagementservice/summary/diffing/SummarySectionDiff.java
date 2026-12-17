package uk.co.nstauthority.licensingmanagementservice.summary.diffing;

import java.util.List;
import uk.co.nstauthority.licensingmanagementservice.summary.SummarySectionDisplay;

public record SummarySectionDiff(
    int displayOrder,
    SummarySectionDisplay display,
    List<SummaryItemDiff> items
) {
}
