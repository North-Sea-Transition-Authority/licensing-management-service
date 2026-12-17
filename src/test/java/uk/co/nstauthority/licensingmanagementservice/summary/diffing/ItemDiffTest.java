package uk.co.nstauthority.licensingmanagementservice.summary.diffing;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ItemDiffTest {

  @Test
  void displayValue_whenRemoved_thenOldValue() {
    assertThat(ItemDiff.removed("old").displayValue()).isEqualTo("old");
  }

  @Test
  void displayValue_whenNotRemoved_thenNewValue() {
    assertThat(ItemDiff.updated("old", "new").displayValue()).isEqualTo("new");
  }
}
