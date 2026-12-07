package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareaend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.Errors;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionPosition;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionStagedPayloadService;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaDetails;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaEndOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.LicencePositionState;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadService;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.AddChange;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.LicencePositionPayload;
import uk.co.nstauthority.licensingmanagementservice.validation.ValidatorTestingUtil;

@ExtendWith(MockitoExtension.class)
class SubareaEndValidatorTest {

  private static final UUID BLOCK_FEATURE_ID = UUID.randomUUID();
  private static final UUID OTHER_BLOCK_FEATURE_ID = UUID.randomUUID();
  private static final SubareaDetails CORRECTED_SUBAREA = new SubareaDetails(UUID.randomUUID(), "Subarea A", "A");
  private static final SubareaDetails OTHER_SUBAREA = new SubareaDetails(UUID.randomUUID(), "Subarea B", "B");
  private static final String CORRECTED_SUBAREA_KEY = CORRECTED_SUBAREA.keyForBlockFeatureId(BLOCK_FEATURE_ID);
  private static final String OTHER_SUBAREA_KEY = OTHER_SUBAREA.keyForBlockFeatureId(BLOCK_FEATURE_ID);
  private static final Set<String> SUBAREA_KEYS = Set.of(CORRECTED_SUBAREA_KEY, OTHER_SUBAREA_KEY);
  private static final CorrectionPosition CORRECTION_POSITION =
      new CorrectionPosition.Staged(LicencePositionStagedPayloadTestUtil.newBuilder().build());

  @Mock
  private CorrectionStagedPayloadService correctionStagedPayloadService;

  @Mock
  private LicencePositionStagedPayloadService licencePositionStagedPayloadService;

  @InjectMocks
  private SubareaEndValidator subareaEndValidator;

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
  void validate_whenSubareaNotARelinquishedSubarea_thenErrorWithoutCheckingOtherChanges(String subarea) {
    form.setSubarea(subarea);

    var result = subareaEndValidator.validate(form, errors, SUBAREA_KEYS, CORRECTION_POSITION, null);

    assertThat(result).isTrue();
    assertThat(ValidatorTestingUtil.getErrorsFieldsAndMessages(errors))
        .containsOnly(entry("subarea", Collections.singletonList("Select the subarea to end")));
    verifyNoInteractions(correctionStagedPayloadService, licencePositionStagedPayloadService);
  }

  @Test
  void validate_whenNewChangeAndPositionHasNoStagedPayload_thenNoErrors() {
    form.setSubarea(CORRECTED_SUBAREA_KEY);
    when(correctionStagedPayloadService.findPositionStagedPayload(CORRECTION_POSITION)).thenReturn(Optional.empty());

    var result = subareaEndValidator.validate(form, errors, SUBAREA_KEYS, CORRECTION_POSITION, null);

    assertThat(result).isFalse();
    assertThat(errors.hasErrors()).isFalse();
  }

  @Test
  void validate_whenSubareaAlreadyEndedByAnotherChange_thenErrorWithMessage() {
    var correctedChangeId = givenOtherChangeEnding(OTHER_SUBAREA);
    form.setSubarea(OTHER_SUBAREA_KEY);

    var result = subareaEndValidator.validate(form, errors, SUBAREA_KEYS, CORRECTION_POSITION, correctedChangeId);

    assertThat(result).isTrue();
    assertThat(ValidatorTestingUtil.getErrorsFieldsAndMessages(errors))
        .containsOnly(entry(
            "subarea",
            Collections.singletonList("Select a subarea that is not already ended by another change")
        ));
  }

  @Test
  void validate_whenSubareaOnlyEndedByTheCorrectedChange_thenNoErrors() {
    var correctedChangeId = givenOtherChangeEnding(OTHER_SUBAREA);
    form.setSubarea(CORRECTED_SUBAREA_KEY);

    var result = subareaEndValidator.validate(form, errors, SUBAREA_KEYS, CORRECTION_POSITION, correctedChangeId);

    assertThat(result).isFalse();
    assertThat(errors.hasErrors()).isFalse();
  }

  @Test
  void validate_whenSubareaRelinquishedOnBlock_thenNoErrors() {
    var subareaEnd = new SubareaEndOperation(BLOCK_FEATURE_ID, CORRECTED_SUBAREA);
    var state = LicencePositionState.EMPTY.withRelinquishedSubareas(BLOCK_FEATURE_ID, List.of(CORRECTED_SUBAREA));

    var result = subareaEndValidator.validate(subareaEnd, state);

    assertThat(result).isEmpty();
  }

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("subareaNotRelinquishedOnBlockStates")
  void validate_whenSubareaExistsButNotRelinquishedOnBlock_thenNotRelinquishedError(LicencePositionState state) {
    var subareaEnd = new SubareaEndOperation(BLOCK_FEATURE_ID, CORRECTED_SUBAREA);

    var result = subareaEndValidator.validate(subareaEnd, state);

    assertThat(result).containsExactly("Select a subarea that has been relinquished");
  }

  private static Stream<Arguments> subareaNotRelinquishedOnBlockStates() {
    return Stream.of(
        Arguments.argumentSet(
            "held on the block",
            LicencePositionState.EMPTY.withBlock(BLOCK_FEATURE_ID, List.of(CORRECTED_SUBAREA))
        ),
        Arguments.argumentSet(
            "held on another block",
            LicencePositionState.EMPTY.withBlock(OTHER_BLOCK_FEATURE_ID, List.of(CORRECTED_SUBAREA))
        ),
        Arguments.argumentSet(
            "relinquished from another block",
            LicencePositionState.EMPTY.withRelinquishedSubareas(OTHER_BLOCK_FEATURE_ID, List.of(CORRECTED_SUBAREA))
        )
    );
  }

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("subareaNotOnPositionStates")
  void validate_whenSubareaNotOnPosition_thenNoErrors(
      SubareaDetails subarea,
      LicencePositionState state
  ) {
    var subareaEnd = new SubareaEndOperation(BLOCK_FEATURE_ID, subarea);

    var result = subareaEndValidator.validate(subareaEnd, state);

    assertThat(result).isEmpty();
  }

  private static Stream<Arguments> subareaNotOnPositionStates() {
    var subareaWithoutFeature = new SubareaDetails(null, "Unscribed", "U");
    return Stream.of(
        Arguments.argumentSet(
            "not on the position",
            CORRECTED_SUBAREA,
            LicencePositionState.EMPTY.withBlock(BLOCK_FEATURE_ID, List.of())
        ),
        Arguments.argumentSet(
            "without a feature and held on another block",
            subareaWithoutFeature,
            LicencePositionState.EMPTY.withBlock(OTHER_BLOCK_FEATURE_ID, List.of(subareaWithoutFeature))
        )
    );
  }

  private String givenOtherChangeEnding(SubareaDetails endedSubarea) {
    var otherOperation = new SubareaEndOperation(BLOCK_FEATURE_ID, endedSubarea);
    var otherChange = AddChange.buildOperationsChange(List.of(otherOperation), 1);
    var correctedChange = AddChange.buildOperationsChange(
        List.of(new SubareaEndOperation(BLOCK_FEATURE_ID, CORRECTED_SUBAREA)),
        2
    );
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withPayload(LicencePositionPayload.newUpdateLicencePositionPayload()
            .withChanges(List.of(otherChange, correctedChange))
            .build())
        .build();
    when(correctionStagedPayloadService.findPositionStagedPayload(CORRECTION_POSITION))
        .thenReturn(Optional.of(positionStagedPayload));
    when(licencePositionStagedPayloadService.getAddOperationsOfType(List.of(otherChange), SubareaEndOperation.class))
        .thenReturn(List.of(otherOperation));
    return correctedChange.changeId();
  }
}
