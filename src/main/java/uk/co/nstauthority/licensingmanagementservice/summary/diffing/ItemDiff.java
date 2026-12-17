package uk.co.nstauthority.licensingmanagementservice.summary.diffing;

import jakarta.annotation.Nullable;

public record ItemDiff<T>(DiffResult diffResult, @Nullable T oldValue, @Nullable T newValue) {

  public static <T> ItemDiff<T> same(T oldValue, T newValue) {
    return new ItemDiff<>(DiffResult.SAME, oldValue, newValue);
  }

  public static <T> ItemDiff<T> added(T newValue) {
    return new ItemDiff<>(DiffResult.ADDED, null, newValue);
  }

  public static <T> ItemDiff<T> removed(T oldValue) {
    return new ItemDiff<>(DiffResult.REMOVED, oldValue, null);
  }

  public static <T> ItemDiff<T> updated(T oldValue, T newValue) {
    return new ItemDiff<>(DiffResult.UPDATED, oldValue, newValue);
  }

  @Nullable
  public T displayValue() {
    return diffResult == DiffResult.REMOVED ? oldValue : newValue;
  }

  public ItemDiff<Object> asObjectDiff() {
    return new ItemDiff<>(diffResult, oldValue, newValue);
  }
}
