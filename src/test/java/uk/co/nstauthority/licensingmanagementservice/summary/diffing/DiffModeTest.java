package uk.co.nstauthority.licensingmanagementservice.summary.diffing;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class DiffModeTest {

  private final DiffMode.StringToEnumConverter converter = new DiffMode.StringToEnumConverter();

  @ParameterizedTest
  @EnumSource(DiffMode.class)
  void convert_whenAnchor_thenReturnsDiffMode(DiffMode diffMode) {
    assertThat(converter.convert(diffMode.getAnchor())).isEqualTo(diffMode);
  }

  @ParameterizedTest
  @EnumSource(DiffMode.class)
  void convert_whenName_thenReturnsDiffMode(DiffMode diffMode) {
    assertThat(converter.convert(diffMode.name())).isEqualTo(diffMode);
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {"not a mode", "   "})
  void convert_whenUnknown_thenReturnsNoDiff(String source) {
    assertThat(converter.convert(source)).isEqualTo(DiffMode.NO_DIFF);
  }

  @Test
  void of_whenCompareWithPrevious_thenDiffWithPrevious() {
    assertThat(DiffMode.of(true)).isEqualTo(DiffMode.DIFF_WITH_PREVIOUS);
  }

  @Test
  void of_whenNotCompareWithPrevious_thenNoDiff() {
    assertThat(DiffMode.of(false)).isEqualTo(DiffMode.NO_DIFF);
  }
}
