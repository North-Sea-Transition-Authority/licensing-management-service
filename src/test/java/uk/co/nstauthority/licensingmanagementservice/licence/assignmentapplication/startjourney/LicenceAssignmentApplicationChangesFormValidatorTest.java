package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.validation.ValidatorTestingUtil;

class LicenceAssignmentApplicationChangesFormValidatorTest {

  private final LicenceAssignmentApplicationChangesFormValidator validator =
      new LicenceAssignmentApplicationChangesFormValidator();

  @Test
  void isValid_whenChangeTypesAvailableForLicenceType_thenNoErrors() {
    var form = new LicenceAssignmentApplicationChangesForm();
    form.setChangeTypes(List.of("LICENSEE", "FIELD_OPERATOR"));
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    var isValid = validator.isValid(form, bindingResult, LicenceType.SEAWARD_PRODUCTION);

    assertThat(isValid).isTrue();
    assertThat(bindingResult.hasErrors()).isFalse();
  }

  @ParameterizedTest
  @MethodSource("invalidChangeTypes")
  void isValid_whenChangeTypesInvalid_thenRequiredError(List<String> changeTypes) {
    var form = new LicenceAssignmentApplicationChangesForm();
    form.setChangeTypes(changeTypes);
    var bindingResult = ValidatorTestingUtil.getBindingResult(form);

    var isValid = validator.isValid(form, bindingResult, LicenceType.SEAWARD_PRODUCTION);

    assertThat(isValid).isFalse();
    assertThat(ValidatorTestingUtil.extractErrorMessages(bindingResult)).isEqualTo(Map.of(
        "changeTypes", Set.of("Select at least one change")
    ));
  }

  private static Stream<Arguments> invalidChangeTypes() {
    return Stream.of(
        Arguments.of(List.of()),
        Arguments.of(List.of("LICENSEE", "STORAGE_OPERATOR")),
        Arguments.of(List.of("NOT_A_CHANGE_TYPE"))
    );
  }
}
