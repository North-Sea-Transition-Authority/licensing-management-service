package uk.co.fivium.gisframework.migration;

import java.util.ArrayList;
import java.util.List;

final class MigrationBatchUtil {

  static final int BATCH_SIZE = 100;

  private MigrationBatchUtil() {
  }

  static <T> List<List<T>> partition(List<T> items, int batchSize) {
    var batches = new ArrayList<List<T>>();
    for (int start = 0; start < items.size(); start += batchSize) {
      batches.add(items.subList(start, Math.min(start + batchSize, items.size())));
    }
    return batches;
  }
}
