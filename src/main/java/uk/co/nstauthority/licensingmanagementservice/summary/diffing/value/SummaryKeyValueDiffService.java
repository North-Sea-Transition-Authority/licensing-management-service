package uk.co.nstauthority.licensingmanagementservice.summary.diffing.value;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import org.springframework.stereotype.Service;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryKeyValue;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryValueType;
import uk.co.nstauthority.licensingmanagementservice.summary.UploadedFileView;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.DiffResult;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.ItemDiff;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.ItemDiffer;

@Service
public class SummaryKeyValueDiffService {

  public List<SummaryKeyValueDiff> diff(List<SummaryKeyValue> oldKeyValues, List<SummaryKeyValue> newKeyValues) {
    var keyDiffs = ItemDiffer.diff(oldKeyValues, newKeyValues, SummaryKeyValue::key);
    var result = new ArrayList<SummaryKeyValueDiff>();

    for (var keyDiff : keyDiffs) {
      var oldKeyValue = keyDiff.oldValue();
      var newKeyValue = keyDiff.newValue();
      var displayed = keyDiff.displayValue();

      var itemDiffs = diffValues(
          displayed.summaryValueType(),
          oldKeyValue != null ? oldKeyValue.summaryValueData() : List.of(),
          newKeyValue != null ? newKeyValue.summaryValueData() : List.of()
      );

      var diffResult = DiffResult.resolve(
          keyDiff.diffResult(),
          itemDiffs.stream().anyMatch(item -> item.diffResult().isChanged())
      );

      result.add(new SummaryKeyValueDiff(diffResult, displayed.key(), displayed.summaryValueType(), itemDiffs));
    }
    return result;
  }

  private List<ItemDiff<Object>> diffValues(
      SummaryValueType valueType,
      Collection<?> oldValues,
      Collection<?> newValues
  ) {
    return switch (valueType) {
      case STRING_VALUE, EXTERNAL_URL_VALUE -> ItemDiffer.diff(oldValues, newValues);
      case FILE_VALUE -> UploadedFileDiff.diff(toFiles(oldValues), toFiles(newValues)).stream()
          .map(ItemDiff::asObjectDiff)
          .toList();
      // Map features may be copied with new ids when an application is duplicated, so equality cannot be trusted.
      // Maps are shown as the newer version's values with no diff markers.
      case MAP_VALUE -> newValues.stream()
          .map(value -> ItemDiff.<Object>same(value, value))
          .toList();
    };
  }

  private List<UploadedFileView> toFiles(Collection<?> values) {
    return values.stream().map(UploadedFileView.class::cast).toList();
  }
}
