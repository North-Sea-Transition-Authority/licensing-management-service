package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.entry;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import uk.co.fivium.gisframework.feature.Feature;
import uk.co.nstauthority.licensingmanagementservice.exception.LmsEntityNotFoundException;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaDetails;
import uk.co.nstauthority.licensingmanagementservice.licence.position.feature.FeatureTestUtil;

class SubareaOptionTest {

  private static final Feature BLOCK_30_1 = FeatureTestUtil.builder().withFeatureName("30/1").build();
  private static final Feature BLOCK_30_2 = FeatureTestUtil.builder().withFeatureName("30/2").build();
  private static final SubareaDetails SUBAREA_A = new SubareaDetails(UUID.randomUUID(), "Subarea A", "A");
  private static final SubareaDetails SUBAREA_B = new SubareaDetails(UUID.randomUUID(), "Subarea B", "B");

  @Test
  void toOptionMap_whenOptionsOutOfOrder_thenKeyedByOptionKeyAndSortedByLabel() {
    var options = List.of(
        new SubareaOption(BLOCK_30_2, SUBAREA_A),
        new SubareaOption(BLOCK_30_1, SUBAREA_B),
        new SubareaOption(BLOCK_30_1, SUBAREA_A)
    );

    var result = SubareaOption.toOptionMap(options);

    assertThat(result).containsExactly(
        entry("%s:%s".formatted(BLOCK_30_1.getId(), SUBAREA_A.featureId()), "Block 30/1 - Subarea A"),
        entry("%s:%s".formatted(BLOCK_30_1.getId(), SUBAREA_B.featureId()), "Block 30/1 - Subarea B"),
        entry("%s:%s".formatted(BLOCK_30_2.getId(), SUBAREA_A.featureId()), "Block 30/2 - Subarea A")
    );
  }

  @Test
  void toOptionMap_whenTwoOptionsShareKey_thenFirstByLabelKept() {
    var renamedSubareaA = new SubareaDetails(SUBAREA_A.featureId(), "Subarea A renamed", "A");
    var options = List.of(
        new SubareaOption(BLOCK_30_1, renamedSubareaA),
        new SubareaOption(BLOCK_30_1, SUBAREA_A)
    );

    var result = SubareaOption.toOptionMap(options);

    assertThat(result).containsExactly(
        entry("%s:%s".formatted(BLOCK_30_1.getId(), SUBAREA_A.featureId()), "Block 30/1 - Subarea A")
    );
  }

  @Test
  void findOrThrow_whenKeyMatchesAnOption_thenReturnsThatOption() {
    var matchingOption = new SubareaOption(BLOCK_30_2, SUBAREA_A);
    var options = List.of(
        new SubareaOption(BLOCK_30_1, SUBAREA_A),
        matchingOption
    );

    var result = SubareaOption.findOrThrow(options, matchingOption.key());

    assertThat(result).isEqualTo(matchingOption);
  }

  @Test
  void findOrThrow_whenNoOptionMatchesKey_thenThrowsNotFound() {
    var options = List.of(new SubareaOption(BLOCK_30_1, SUBAREA_A));
    var unknownKey = "%s:%s".formatted(BLOCK_30_1.getId(), SUBAREA_B.featureId());

    assertThatThrownBy(() -> SubareaOption.findOrThrow(options, unknownKey))
        .isInstanceOf(LmsEntityNotFoundException.class)
        .hasMessage("Could not find subarea with id: %s".formatted(unknownKey));
  }
}
