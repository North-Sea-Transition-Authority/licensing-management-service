package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.ModelAndView;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.InvokingUserCanStartApplication;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.SelectApplicationTypeService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.AddPositionChangeType;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@Controller
@RequestMapping("licences/start-application/{licenceTypeSlug}/licence-assignment-application/licences/{licenceId}/changes")
@InvokingUserCanStartApplication
public class LicenceAssignmentApplicationChangesController {

  private final SelectApplicationTypeService selectApplicationTypeService;
  private final LicenceAssignmentApplicationChangesFormValidator formValidator;

  LicenceAssignmentApplicationChangesController(
      SelectApplicationTypeService selectApplicationTypeService,
      LicenceAssignmentApplicationChangesFormValidator formValidator
  ) {
    this.selectApplicationTypeService = selectApplicationTypeService;
    this.formValidator = formValidator;
  }

  @GetMapping
  public ModelAndView renderSelectChanges(
      LicenceType licenceType,
      Licence licence,
      @RequestParam(name = "licenceIds", defaultValue = "") List<Integer> licenceIds,
      @RequestParam(name = "changes", defaultValue = "") List<String> changes
  ) {
    verifyChangesCanBeSelected(licenceType, licence);

    var form = new LicenceAssignmentApplicationChangesForm();
    form.setChangeTypes(DeclaredChange.fromParams(changes).stream()
        .filter(change -> change.licenceId() == licence.getId())
        .map(change -> change.changeType().name())
        .collect(Collectors.toCollection(ArrayList::new)));

    return getModelAndView(licenceType, licence, form, licenceIds, changes);
  }

  @PostMapping
  ModelAndView selectChanges(
      LicenceType licenceType,
      Licence licence,
      @RequestParam(name = "licenceIds", defaultValue = "") List<Integer> licenceIds,
      @RequestParam(name = "changes", defaultValue = "") List<String> changes,
      @ModelAttribute("form") LicenceAssignmentApplicationChangesForm form,
      BindingResult bindingResult
  ) {
    verifyChangesCanBeSelected(licenceType, licence);
    if (!formValidator.isValid(form, bindingResult, licenceType)) {
      return getModelAndView(licenceType, licence, form, licenceIds, changes);
    }

    var otherLicenceChanges = DeclaredChange.fromParams(changes).stream()
        .filter(change -> change.licenceId() != licence.getId());
    var selectedChanges = form.getChangeTypes().stream()
        .map(changeType -> new DeclaredChange(licence.getId(), AddPositionChangeType.valueOf(changeType)));
    var mergedChanges = Stream.concat(otherLicenceChanges, selectedChanges)
        .map(DeclaredChange::toParam)
        .toList();

    return ReverseRouter.redirect(on(LicenceAssignmentApplicationTaskListController.class)
        .render(licenceType, licenceIds, mergedChanges, null));
  }

  private void verifyChangesCanBeSelected(LicenceType licenceType, Licence licence) {
    selectApplicationTypeService.verifyApplicationTypeCanBeStarted(
        licenceType,
        ApplicationType.LICENCE_ASSIGNMENT_APPLICATION
    );
    if (licence.getType() != licenceType) {
      throw new ResponseStatusException(
          HttpStatus.NOT_FOUND,
          "Licence %d is not of type %s".formatted(licence.getId(), licenceType)
      );
    }
  }

  private ModelAndView getModelAndView(LicenceType licenceType,
                                       Licence licence,
                                       LicenceAssignmentApplicationChangesForm form,
                                       List<Integer> licenceIds,
                                       List<String> changes) {
    return new ModelAndView("lms/licence/assignmentapplication/selectChanges")
        .addObject("pageCaption", licenceType.getDisplayName())
        .addObject("licenceReference", licence.getLicenceReference())
        .addObject("form", form)
        .addObject("changeTypeOptions", AddPositionChangeType.getAssignmentOptions(licenceType))
        .addObject(
            "backUrl",
            ReverseRouter.route(on(LicenceAssignmentApplicationTaskListController.class)
                .render(licenceType, licenceIds, changes, null))
        );
  }

}
