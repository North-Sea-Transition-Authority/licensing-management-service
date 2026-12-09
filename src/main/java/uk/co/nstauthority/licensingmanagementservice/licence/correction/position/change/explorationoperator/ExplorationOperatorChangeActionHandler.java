package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.explorationoperator;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.ModelAndView;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrection;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.OrganisationChangeService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.action.ChangeAction;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.action.ChangeActionHandler;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.ExplorationOperatorOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChange;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayload;

@Component
public class ExplorationOperatorChangeActionHandler implements ChangeActionHandler {

  private static final String TEMPLATE_NAME = "lms/licence/correction/change/removeExplorationOperatorChange";

  private final OrganisationChangeService organisationChangeService;

  public ExplorationOperatorChangeActionHandler(OrganisationChangeService organisationChangeService) {
    this.organisationChangeService = organisationChangeService;
  }

  @Override
  public ModelAndView executedChangeConfirmation(
      LicenceCorrection licenceCorrection, LicencePosition licencePosition,
      LicencePositionChange liveChange
  ) {
    var explorationOperatorChangeContext = organisationChangeService
        .getOrganisationChangeContext(licenceCorrection, licencePosition.getId(), ExplorationOperatorOperation.class);

    return new ModelAndView(TEMPLATE_NAME)
        .addObject("withdrawingExplorationOperatorName", explorationOperatorChangeContext.previousName())
        .addObject("joiningExplorationOperatorName", explorationOperatorChangeContext.currentName());
  }

  @Override
  public ModelAndView stagedChangeConfirmation(
      LicenceCorrection licenceCorrection,
      LicencePositionStagedPayload stagedPayload,
      String changeId,
      ChangeAction action
  ) {
    var explorationOperatorChangeContext = organisationChangeService.getOrganisationChangeContext(
        licenceCorrection,
        stagedPayload.getPositionId(),
        ExplorationOperatorOperation.class
    );

    var joiningExplorationOperatorName = action == ChangeAction.REINSTATE
        ? organisationChangeService.getJoiningOrganisationForReinstating(
            licenceCorrection,
            stagedPayload,
            ExplorationOperatorOperation.class
        )
        : explorationOperatorChangeContext.currentName();

    return new ModelAndView(TEMPLATE_NAME)
        .addObject("withdrawingExplorationOperatorName", explorationOperatorChangeContext.previousName())
        .addObject("joiningExplorationOperatorName", joiningExplorationOperatorName);
  }
}
