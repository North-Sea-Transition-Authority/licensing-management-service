package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.AddPositionChangeType;

class DeclaredChangeTest {

  @Test
  void fromParams_whenValid_thenParsed() {
    var result = DeclaredChange.fromParams(List.of("1:LICENSEE", "2:FIELD_OPERATOR"));

    assertThat(result).containsExactly(
        new DeclaredChange(1, AddPositionChangeType.LICENSEE),
        new DeclaredChange(2, AddPositionChangeType.FIELD_OPERATOR)
    );
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "1", "1:", ":LICENSEE", "a:LICENSEE", "1:UNKNOWN", "1:LICENSEE:2", "2147483648:LICENSEE"})
  void fromParams_whenMalformed_thenDropped(String param) {
    var result = DeclaredChange.fromParams(List.of(param, "1:LICENSEE"));

    assertThat(result).containsExactly(new DeclaredChange(1, AddPositionChangeType.LICENSEE));
  }

  @Test
  void toParam() {
    var declaredChange = new DeclaredChange(1, AddPositionChangeType.ADMINISTRATOR);

    var result = declaredChange.toParam();

    assertThat(result).isEqualTo("1:ADMINISTRATOR");
    assertThat(DeclaredChange.fromParams(List.of(result))).containsExactly(declaredChange);
  }
}
