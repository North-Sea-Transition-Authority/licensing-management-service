package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareaend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaDetails;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaEndOperation;

class SubareaEndFormTest {

  @Test
  void from() {
    var blockFeatureId = UUID.randomUUID();
    var subareaFeatureId = UUID.randomUUID();
    var operation = new SubareaEndOperation(blockFeatureId, new SubareaDetails(subareaFeatureId, "Subarea A", "A"));

    var result = SubareaEndForm.from(operation);

    var expected = new SubareaEndForm();
    expected.setSubarea("%s:%s".formatted(blockFeatureId, subareaFeatureId));
    assertThat(result).usingRecursiveComparison().isEqualTo(expected);
  }
}
