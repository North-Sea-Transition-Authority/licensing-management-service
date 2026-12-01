package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareaend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.servlet.ModelAndView;
import uk.co.fivium.gisframework.feature.FeatureService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrection;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrectionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.action.ChangeAction;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaDetails;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaEndOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChangeTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.feature.FeatureTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadService;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.LicencePositionChangeType;

@ExtendWith(MockitoExtension.class)
class SubareaEndChangeActionHandlerTest {

  private static final String TEMPLATE_NAME = "lms/licence/correction/change/subareaend/removeSubareaEndChange";
  private static final String CHANGE_ID = UUID.randomUUID().toString();
  private static final UUID BLOCK_FEATURE_ID = UUID.randomUUID();
  private static final LicenceCorrection CORRECTION = LicenceCorrectionTestUtil.newBuilder().build();
  private static final LicencePositionStagedPayload POSITION_STAGED_PAYLOAD =
      LicencePositionStagedPayloadTestUtil.newBuilder().build();
  private static final SubareaEndOperation SUBAREA_END_OPERATION = new SubareaEndOperation(
      BLOCK_FEATURE_ID,
      new SubareaDetails(UUID.randomUUID(), "Subarea A", "A")
  );
  private static final ModelAndView EXPECTED_CONFIRMATION = new ModelAndView(TEMPLATE_NAME)
      .addObject("blockName", "30/1")
      .addObject("subareaName", "Subarea A (A)");

  @Mock
  private LicencePositionStagedPayloadService licencePositionStagedPayloadService;

  @Mock
  private FeatureService featureService;

  @InjectMocks
  private SubareaEndChangeActionHandler subareaEndChangeActionHandler;

  @Test
  void executedChangeConfirmation_whenSubareaEndChange_thenSummarisesEndedSubarea() {
    var liveChange = LicencePositionChangeTestUtil.newBuilder()
        .withOperations(List.of(SUBAREA_END_OPERATION))
        .build();
    givenBlockNamed();

    var result = subareaEndChangeActionHandler.executedChangeConfirmation(
        CORRECTION,
        LicencePositionTestUtil.newBuilder().build(),
        liveChange
    );

    assertThat(result).usingRecursiveComparison().isEqualTo(EXPECTED_CONFIRMATION);
  }

  @Test
  void executedChangeConfirmation_whenNotASubareaEndChange_thenThrows() {
    var liveChange = LicencePositionChangeTestUtil.newBuilder()
        .withId(UUID.randomUUID())
        .build();
    var licencePosition = LicencePositionTestUtil.newBuilder().build();

    assertThatThrownBy(() -> subareaEndChangeActionHandler.executedChangeConfirmation(CORRECTION, licencePosition, liveChange))
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("Change with id %s is not a subarea end change".formatted(liveChange.getId()));
  }

  @Test
  void stagedChangeConfirmation_whenSubareaEndChange_thenSummarisesEndedSubarea() {
    var stagedChange = LicencePositionChangeType.removeChange().withChangeId(CHANGE_ID).build();
    when(licencePositionStagedPayloadService.getStagedChangeOrThrow(POSITION_STAGED_PAYLOAD, CHANGE_ID))
        .thenReturn(stagedChange);
    when(licencePositionStagedPayloadService.findStagedChangeOperation(stagedChange, SubareaEndOperation.class))
        .thenReturn(Optional.of(SUBAREA_END_OPERATION));
    givenBlockNamed();

    var result = subareaEndChangeActionHandler.stagedChangeConfirmation(
        CORRECTION,
        POSITION_STAGED_PAYLOAD,
        CHANGE_ID,
        ChangeAction.REINSTATE
    );

    assertThat(result).usingRecursiveComparison().isEqualTo(EXPECTED_CONFIRMATION);
  }

  @Test
  void stagedChangeConfirmation_whenNotASubareaEndChange_thenThrows() {
    var stagedChange = LicencePositionChangeType.removeChange().withChangeId(CHANGE_ID).build();
    when(licencePositionStagedPayloadService.getStagedChangeOrThrow(POSITION_STAGED_PAYLOAD, CHANGE_ID))
        .thenReturn(stagedChange);
    when(licencePositionStagedPayloadService.findStagedChangeOperation(stagedChange, SubareaEndOperation.class))
        .thenReturn(Optional.empty());

    assertThatThrownBy(() -> subareaEndChangeActionHandler.stagedChangeConfirmation(
        CORRECTION,
        POSITION_STAGED_PAYLOAD,
        CHANGE_ID,
        ChangeAction.UNDO
    ))
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("Change with id %s is not a subarea end change".formatted(CHANGE_ID));
  }

  private void givenBlockNamed() {
    when(featureService.getFeatureOrThrow(BLOCK_FEATURE_ID))
        .thenReturn(FeatureTestUtil.builder().withId(BLOCK_FEATURE_ID).withFeatureName("30/1").build());
  }
}
