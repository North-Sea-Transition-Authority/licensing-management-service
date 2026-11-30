package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.ModelAndView;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.InvokingUserCanStartApplication;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.SelectApplicationTypeService;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentChangeType;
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
  public ModelAndView renderSelectChanges(LicenceType licenceType, Licence licence) {
    verifyChangesCanBeSelected(licenceType, licence);

    return getModelAndView(licenceType, licence, new LicenceAssignmentApplicationChangesForm());
  }

  @PostMapping
  ModelAndView selectChanges(
      LicenceType licenceType,
      Licence licence,
      @ModelAttribute("form") LicenceAssignmentApplicationChangesForm form,
      BindingResult bindingResult
  ) {
    verifyChangesCanBeSelected(licenceType, licence);
    if (!formValidator.isValid(form, bindingResult, licenceType)) {
      return getModelAndView(licenceType, licence, form);
    }

    return ReverseRouter.redirect(
        on(LicenceAssignmentApplicationChangesController.class).renderSelectChanges(licenceType, licence)
    );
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
                                       LicenceAssignmentApplicationChangesForm form) {
    return new ModelAndView("lms/licence/assignmentapplication/selectChanges")
        .addObject("pageCaption", licenceType.getDisplayName())
        .addObject("licenceReference", licence.getLicenceReference())
        .addObject("form", form)
        .addObject("changeTypeOptions", LicenceAssignmentChangeType.getOptions(licenceType))
        .addObject(
            "backUrl",
            ReverseRouter.route(on(LicenceAssignmentApplicationLicencesController.class).render(licenceType))
        );
  }

}
