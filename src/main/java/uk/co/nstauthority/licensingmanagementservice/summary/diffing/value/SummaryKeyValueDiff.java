package uk.co.nstauthority.licensingmanagementservice.summary.diffing.value;

import java.util.List;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryValueType;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.DiffResult;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.ItemDiff;

public record SummaryKeyValueDiff(
    DiffResult diffResult,
    String key,
    SummaryValueType summaryValueType,
    List<ItemDiff<Object>> valueItemDiffs
) {
}
