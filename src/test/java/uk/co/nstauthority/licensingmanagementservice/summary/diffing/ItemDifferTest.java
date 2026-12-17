package uk.co.nstauthority.licensingmanagementservice.summary.diffing;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class ItemDifferTest {

  @Test
  void diff_whenIdenticalLists_thenAllSame() {
    var result = ItemDiffer.diff(List.of("a", "b"), List.of("a", "b"));

    assertThat(result).containsExactly(ItemDiff.same("a", "a"), ItemDiff.same("b", "b"));
  }

  @Test
  void diff_whenItemOnlyInNew_thenAddedAtEnd() {
    var result = ItemDiffer.diff(List.of("a"), List.of("b", "a"));

    assertThat(result).containsExactly(ItemDiff.same("a", "a"), ItemDiff.added("b"));
  }

  @Test
  void diff_whenItemOnlyInOld_thenRemoved() {
    var result = ItemDiffer.diff(List.of("a", "b"), List.of("b"));

    assertThat(result).containsExactly(ItemDiff.removed("a"), ItemDiff.same("b", "b"));
  }

  @Test
  void diff_whenSameKeyButNotSame_thenUpdated() {
    var result = ItemDiffer.<String>diff(
        List.of("a1"),
        List.of("a2"),
        item -> item.charAt(0),
        (oldItem, newItem) -> oldItem.equals(newItem)
    );

    assertThat(result).containsExactly(ItemDiff.updated("a1", "a2"));
  }

  @Test
  void diff_whenDuplicateInOldOnly_thenMatchedByOccurrence() {
    var result = ItemDiffer.diff(List.of("a", "a"), List.of("a"));

    assertThat(result).containsExactly(ItemDiff.same("a", "a"), ItemDiff.removed("a"));
  }

  @Test
  void diff_whenDuplicateInNewOnly_thenExtraAdded() {
    var result = ItemDiffer.diff(List.of("a"), List.of("a", "a"));

    assertThat(result).containsExactly(ItemDiff.same("a", "a"), ItemDiff.added("a"));
  }

  @Test
  void diff_whenOldEmpty_thenAllAdded() {
    assertThat(ItemDiffer.diff(List.<String>of(), List.of("a", "b")))
        .containsExactly(ItemDiff.added("a"), ItemDiff.added("b"));
  }

  @Test
  void diff_whenNewEmpty_thenAllRemoved() {
    assertThat(ItemDiffer.diff(List.of("a", "b"), List.<String>of()))
        .containsExactly(ItemDiff.removed("a"), ItemDiff.removed("b"));
  }
}
