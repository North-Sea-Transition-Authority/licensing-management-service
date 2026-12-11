package uk.co.nstauthority.licensingmanagementservice.licence.operation;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import uk.co.nstauthority.licensingmanagementservice.licence.position.feature.FeatureTestUtil;

class SubareaDetailsTest {

  @Test
  void from() {
    var feature = FeatureTestUtil.subareaFeature(UUID.randomUUID(), "A");

    var result = SubareaDetails.from(feature);

    assertThat(result).isEqualTo(new SubareaDetails(feature.getId(), "SHAPE A", "A"));
  }

  @ParameterizedTest
  @MethodSource("displayNames")
  void displayName(String name, String expected) {
    var subareaDetails = new SubareaDetails(UUID.randomUUID(), name, "A");

    var result = subareaDetails.displayName();

    assertThat(result).isEqualTo(expected);
  }

  @ParameterizedTest
  @MethodSource("shortNames")
  void hasDuplicateShortNames(List<String> shortNames, boolean expected) {
    var result = SubareaDetails.hasDuplicateShortNames(withShortNames(shortNames));

    assertThat(result).isEqualTo(expected);
  }

  @Test
  void referenceFromKey() {
    var uuid1 = UUID.randomUUID();
    var uuid2 = UUID.randomUUID();
    var key = uuid1 + ":" + uuid2;
    assertThat(SubareaDetails.referenceFromKey(key)).isEqualTo(uuid2.toString());
  }

  @Test
  void hasDuplicateNames_whenMapDisplayNamesRepeat_thenTrue() {
    var subareas = List.of(
        new SubareaDetails(UUID.randomUUID(), "Subarea A", "A"),
        new SubareaDetails(UUID.randomUUID(), " SUBAREA A ", "B")
    );

    var result = SubareaDetails.hasDuplicateNames(subareas);

    assertThat(result).isTrue();
  }

  @Test
  void hasDuplicateNames_whenMapDisplayNamesUnique_thenFalse() {
    var subareas = List.of(
        new SubareaDetails(UUID.randomUUID(), "Subarea A1", "A"),
        new SubareaDetails(UUID.randomUUID(), "Subarea A2", "A")
    );

    var result = SubareaDetails.hasDuplicateNames(subareas);

    assertThat(result).isFalse();
  }

  private static Stream<Arguments> shortNames() {
    return Stream.of(
        Arguments.of(List.of("A", "B"), false),
        Arguments.of(List.of("A", " a "), true),
        Arguments.of(List.of("A", "B", "B"), true),
        Arguments.of(List.of(" ", " ", "A"), false)
    );
  }

  private static List<SubareaDetails> withShortNames(List<String> shortNames) {
    return shortNames.stream()
        .map(shortName -> new SubareaDetails(UUID.randomUUID(), "Subarea " + UUID.randomUUID(), shortName))
        .toList();
  }

  private static Stream<Arguments> displayNames() {
    return Stream.of(
        Arguments.of(null, "Subarea A"),
        Arguments.of("", "Subarea A"),
        Arguments.of("   ", "Subarea A"),
        Arguments.of("SUBAREA A", "SUBAREA A"),
        Arguments.of("Subarea A", "Subarea A"),
        Arguments.of("subarea a", "subarea a"),
        Arguments.of("SHAPE A", "Subarea SHAPE A")
    );
  }

  @ParameterizedTest
  @MethodSource("featureAndAttributeNames")
  void featureAndAttributeName(String name, String expected) {
    var subareaDetails = new SubareaDetails(UUID.randomUUID(), name, "A");

    var result = subareaDetails.featureAndAttributeName();

    assertThat(result).isEqualTo(expected);
  }

  @ParameterizedTest
  @MethodSource("shortLabels")
  void shortLabelForBlockName(String blockName, String name, String expected) {
    var subareaDetails = new SubareaDetails(UUID.randomUUID(), name, "A");

    var result = subareaDetails.shortLabelForBlockName(blockName);

    assertThat(result).isEqualTo(expected);
  }

  private static Stream<Arguments> shortLabels() {
    return Stream.of(
        Arguments.of("22/5b", null, "Block 22/5b - A"),
        Arguments.of("22/5b", "Subarea North", "Block 22/5b - North"),
        Arguments.of("22/5b", "SHAPE A", "Block 22/5b - SHAPE A"),
        Arguments.of(null, "Subarea North", "Unknown block - North")
    );
  }

  private static Stream<Arguments> featureAndAttributeNames() {
    return Stream.of(
        Arguments.of(null, "A"),
        Arguments.of("", "A"),
        Arguments.of("   ", "A"),
        Arguments.of("SHAPE A", "SHAPE A (A)")
    );
  }
}
