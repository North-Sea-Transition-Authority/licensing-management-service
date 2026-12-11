package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subarea;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.Errors;
import uk.co.fivium.gisframework.feature.Feature;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.feature.FeatureTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.transaction.LicenceTransactionService;
import uk.co.nstauthority.licensingmanagementservice.validation.ValidatorTestingUtil;

@ExtendWith(MockitoExtension.class)
class SubareaChangeStartFormValidatorTest {

  private static final Feature FIRST_BLOCK = FeatureTestUtil.blockFeature(UUID.randomUUID(), "30", 1);
  private static final Feature SECOND_BLOCK = FeatureTestUtil.blockFeature(UUID.randomUUID(), "30", 2);
  private static final List<Feature> BLOCK_FEATURES = List.of(FIRST_BLOCK, SECOND_BLOCK);
  private static final String SELECT_BLOCK = "Select the licence block to change";
  private static final String BLOCK_ALREADY_CHANGED =
      "Select a licence block that does not already have a subarea change on this transaction";

  @Mock
  private LicenceTransactionService licenceTransactionService;

  @InjectMocks
  private SubareaChangeStartFormValidator subareaChangeStartFormValidator;

  private SubareaChangeStartForm form;
  private Errors errors;

  private static final UUID POSITION_ID = UUID.randomUUID();

  @BeforeEach
  void setUp() {
    form = new SubareaChangeStartForm();
    errors = new BeanPropertyBindingResult(form, "form");
  }

  @Test
  void hasErrors_whenNoBlockSelected_thenErrorWithMessage() {
    var result = subareaChangeStartFormValidator.hasErrors(POSITION_ID, form, errors, BLOCK_FEATURES);

    assertThat(result).isTrue();
    assertThat(ValidatorTestingUtil.getErrorsFieldsAndMessages(errors))
        .containsOnly(entry("featureId", Collections.singletonList(SELECT_BLOCK)));
  }

  @Test
  void hasErrors_whenBlockNotOnPosition_thenErrorWithMessage() {
    form.setFeatureId(UUID.randomUUID().toString());

    var result = subareaChangeStartFormValidator.hasErrors(POSITION_ID, form, errors, BLOCK_FEATURES);

    assertThat(result).isTrue();
    assertThat(ValidatorTestingUtil.getErrorsFieldsAndMessages(errors))
        .containsOnly(entry("featureId", Collections.singletonList(SELECT_BLOCK)));
  }

  @Test
  void hasErrors_whenSelectedBlockAlreadyOperatedOn_thenErrorWithMessage() {
    form.setFeatureId(FIRST_BLOCK.getId().toString());

    when(licenceTransactionService.changeExistsOnBlockOnTransaction(
        POSITION_ID,
        Set.of(UUID.fromString(form.getFeatureId())),
        SubareaOperation.class
    )).thenReturn(true);
    var result = subareaChangeStartFormValidator.hasErrors(
        POSITION_ID, form, errors, BLOCK_FEATURES);

    assertThat(result).isTrue();
    assertThat(ValidatorTestingUtil.getErrorsFieldsAndMessages(errors))
        .containsOnly(entry("featureId", Collections.singletonList(BLOCK_ALREADY_CHANGED)));
  }

  @Test
  void hasErrors_whenSelectedBlockNotOperatedOn_thenNoErrors() {
    form.setFeatureId(FIRST_BLOCK.getId().toString());
    when(licenceTransactionService.changeExistsOnBlockOnTransaction(
        POSITION_ID,
        Set.of(UUID.fromString(form.getFeatureId())),
        SubareaOperation.class
    )).thenReturn(false);
    var result = subareaChangeStartFormValidator.hasErrors(POSITION_ID, form, errors, BLOCK_FEATURES);

    assertThat(result).isFalse();
    assertThat(errors.hasErrors()).isFalse();
  }
}
