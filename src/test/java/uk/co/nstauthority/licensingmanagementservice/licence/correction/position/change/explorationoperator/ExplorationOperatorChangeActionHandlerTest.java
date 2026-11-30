package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.explorationoperator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.servlet.ModelAndView;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrection;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrectionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.OrganisationChangeService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.action.ChangeAction;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.ExplorationOperatorOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.AdministratorChangeContext;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChangeTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadChangeType;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.UpdateLicencePositionPayloadTestUtil;

@ExtendWith(MockitoExtension.class)
class ExplorationOperatorChangeActionHandlerTest {

  @Mock
  private OrganisationChangeService organisationChangeService;

  @InjectMocks
  private ExplorationOperatorChangeActionHandler explorationOperatorChangeActionHandler;

  private static final String TEMPLATE_NAME = "lms/licence/correction/change/removeExplorationOperatorChange";
  private static final String CHANGE_ID = UUID.randomUUID().toString();
  private static final LicenceCorrection CORRECTION = LicenceCorrectionTestUtil.newBuilder().build();
  private static final LicencePosition POSITION = LicencePositionTestUtil.newBuilder().withId(UUID.randomUUID()).build();
  private static final LicencePositionStagedPayload POSITION_CORRECTION = LicencePositionStagedPayloadTestUtil.newBuilder()
      .withChangeType(LicencePositionStagedPayloadChangeType.UPDATE_POSITION)
      .withTargetLicencePosition(POSITION)
      .withPayload(UpdateLicencePositionPayloadTestUtil.newBuilder().build())
      .build();
  private static final AdministratorChangeContext CONTEXT =
      new AdministratorChangeContext(2, 1, "Joining exploration operator", "Withdrawing exploration operator");

  @Test
  void executedChangeConfirmation() {
    when(organisationChangeService.getOrganisationChangeContext(CORRECTION, POSITION.getId(), ExplorationOperatorOperation.class))
        .thenReturn(CONTEXT);

    var result = explorationOperatorChangeActionHandler.executedChangeConfirmation(
        CORRECTION,
        POSITION,
        LicencePositionChangeTestUtil.newBuilder().build()
    );

    assertThat(result).usingRecursiveComparison().isEqualTo(expectedConfirmation("Joining exploration operator"));
  }

  @Test
  void stagedChangeConfirmation() {
    var result = explorationOperatorChangeActionHandler.stagedChangeConfirmation(
        CORRECTION,
        POSITION_CORRECTION,
        CHANGE_ID,
        ChangeAction.UNDO
    );

    assertThat(result).isNull();
  }

  private static ModelAndView expectedConfirmation(String joiningExplorationOperatorName) {
    return new ModelAndView(TEMPLATE_NAME)
        .addObject("withdrawingExplorationOperatorName", "Withdrawing exploration operator")
        .addObject("joiningExplorationOperatorName", joiningExplorationOperatorName);
  }
}