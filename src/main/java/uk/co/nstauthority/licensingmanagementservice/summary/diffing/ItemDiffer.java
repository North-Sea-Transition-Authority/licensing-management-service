package uk.co.nstauthority.licensingmanagementservice.summary.diffing;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.Function;

public final class ItemDiffer {

  private ItemDiffer() {
    throw new AssertionError();
  }

  public static <T> List<ItemDiff<T>> diff(Collection<? extends T> oldItems, Collection<? extends T> newItems) {
    return diff(oldItems, newItems, item -> item, Objects::equals);
  }

  /**
   * Diffs by match key only: every matched pair is {@code SAME}, leaving any finer comparison to the caller.
   */
  public static <T> List<ItemDiff<T>> diff(
      Collection<? extends T> oldItems,
      Collection<? extends T> newItems,
      Function<T, Object> matchKey
  ) {
    return diff(oldItems, newItems, matchKey, (oldItem, newItem) -> true);
  }

  /**
   * Diffs two ordered collections. Each old item is matched one-for-one with the first unmatched new item with an
   * equal match key, so duplicates are matched by occurrence. Old order is preserved and unmatched new items are
   * appended in order.
   */
  public static <T> List<ItemDiff<T>> diff(
      Collection<? extends T> oldItems,
      Collection<? extends T> newItems,
      Function<T, Object> matchKey,
      BiPredicate<T, T> isSame
  ) {
    var pool = new ArrayList<T>(newItems);
    var result = new ArrayList<ItemDiff<T>>();

    for (T oldItem : oldItems) {
      var oldKey = matchKey.apply(oldItem);
      var matchIndex = indexOfKey(pool, oldKey, matchKey);
      if (matchIndex < 0) {
        result.add(ItemDiff.removed(oldItem));
      } else {
        var newItem = pool.remove(matchIndex);
        result.add(isSame.test(oldItem, newItem) ? ItemDiff.same(oldItem, newItem) : ItemDiff.updated(oldItem, newItem));
      }
    }

    pool.forEach(newItem -> result.add(ItemDiff.added(newItem)));
    return result;
  }

  private static <T> int indexOfKey(List<T> pool, Object key, Function<T, Object> matchKey) {
    for (var i = 0; i < pool.size(); i++) {
      if (Objects.equals(matchKey.apply(pool.get(i)), key)) {
        return i;
      }
    }
    return -1;
  }
}
