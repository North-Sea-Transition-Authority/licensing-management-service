package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareaend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;

import java.util.Collections;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.Errors;
import uk.co.nstauthority.licensingmanagementservice.validation.ValidatorTestingUtil;

class SubareaEndFormValidatorTest {

  private static final String SUBAREA_KEY = "block-id:subarea-id";

  private final SubareaEndFormValidator subareaEndFormValidator = new SubareaEndFormValidator();

  private SubareaEndForm form;
  private Errors errors;

  @BeforeEach
  void setUp() {
    form = new SubareaEndForm();
    errors = new BeanPropertyBindingResult(form, "form");
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {" ", "not-a-relinquished-subarea"})
  void hasErrors_whenSubareaNotARelinquishedSubarea_thenErrorWithMessage(String subarea) {
    form.setSubarea(subarea);

    var result = subareaEndFormValidator.hasErrors(form, errors, Set.of(SUBAREA_KEY));

    assertThat(result).isTrue();
    assertThat(ValidatorTestingUtil.getErrorsFieldsAndMessages(errors))
        .containsOnly(entry("subarea", Collections.singletonList("Select the subarea to end")));
  }

  @Test
  void hasErrors_whenRelinquishedSubareaSelected_thenNoErrors() {
    form.setSubarea(SUBAREA_KEY);

    var result = subareaEndFormValidator.hasErrors(form, errors, Set.of(SUBAREA_KEY));

    assertThat(result).isFalse();
    assertThat(errors.hasErrors()).isFalse();
  }
}
