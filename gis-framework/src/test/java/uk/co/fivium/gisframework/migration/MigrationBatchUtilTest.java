package uk.co.fivium.gisframework.migration;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class MigrationBatchUtilTest {

  @Test
  void partition_whenItemsDoNotFillLastBatch_thenLastBatchHoldsRemainder() {
    var items = List.of(1, 2, 3, 4, 5);

    var result = MigrationBatchUtil.partition(items, 2);

    assertThat(result).isEqualTo(List.of(List.of(1, 2), List.of(3, 4), List.of(5)));
  }

  @Test
  void partition_whenItemsFillBatchesExactly_thenNoEmptyBatch() {
    var items = List.of(1, 2, 3, 4);

    var result = MigrationBatchUtil.partition(items, 2);

    assertThat(result).isEqualTo(List.of(List.of(1, 2), List.of(3, 4)));
  }

  @Test
  void partition_whenNoItems_thenNoBatches() {
    var result = MigrationBatchUtil.partition(List.of(), 2);

    assertThat(result).isEmpty();
  }
}
