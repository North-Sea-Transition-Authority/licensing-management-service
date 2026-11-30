package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import java.util.ArrayList;
import java.util.stream.Collectors;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.InvokingUserCanStartApplication;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.AddPositionChangeType;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@Controller
@RequestMapping("licence-assignment-application/{licenceAssignmentApplicationDetailId}/licences/{licenceId}/changes")
@InvokingUserCanStartApplication
public class LicenceAssignmentApplicationChangesController {

  private final LicenceAssignmentApplicationStartJourneyService licenceAssignmentApplicationStartJourneyService;
  private final LicenceAssignmentApplicationService licenceAssignmentApplicationService;
  private final LicenceAssignmentApplicationChangesFormValidator formValidator;

  LicenceAssignmentApplicationChangesController(
      LicenceAssignmentApplicationStartJourneyService licenceAssignmentApplicationStartJourneyService,
      LicenceAssignmentApplicationService licenceAssignmentApplicationService,
      LicenceAssignmentApplicationChangesFormValidator formValidator
  ) {
    this.licenceAssignmentApplicationStartJourneyService = licenceAssignmentApplicationStartJourneyService;
    this.licenceAssignmentApplicationService = licenceAssignmentApplicationService;
    this.formValidator = formValidator;
  }

  @GetMapping
  public ModelAndView renderSelectChanges(LicenceAssignmentApplicationDetail detail, Licence licence) {
    licenceAssignmentApplicationStartJourneyService.verifyDraftCanBeEditedOrThrow(detail);
    var applicationLicence = licenceAssignmentApplicationStartJourneyService.getApplicationLicence(detail, licence);

    var form = new LicenceAssignmentApplicationChangesForm();
    form.setChangeTypes(licenceAssignmentApplicationService.getChangeTypes(applicationLicence).stream()
        .map(AddPositionChangeType::name)
        .collect(Collectors.toCollection(ArrayList::new)));

    return getModelAndView(detail, licence, form);
  }

  @PostMapping
  ModelAndView selectChanges(
      LicenceAssignmentApplicationDetail detail,
      Licence licence,
      @ModelAttribute("form") LicenceAssignmentApplicationChangesForm form,
      BindingResult bindingResult
  ) {
    licenceAssignmentApplicationStartJourneyService.verifyDraftCanBeEditedOrThrow(detail);
    var applicationLicence = licenceAssignmentApplicationStartJourneyService.getApplicationLicence(detail, licence);
    if (!formValidator.isValid(form, bindingResult, detail.getLicenceType())) {
      return getModelAndView(detail, licence, form);
    }

    licenceAssignmentApplicationService.setChangeTypes(
        applicationLicence,
        form.getChangeTypes().stream().map(AddPositionChangeType::valueOf).toList()
    );

    return ReverseRouter.redirect(on(LicenceAssignmentApplicationTaskListController.class).render(detail, null));
  }

  private ModelAndView getModelAndView(LicenceAssignmentApplicationDetail detail,
                                       Licence licence,
                                       LicenceAssignmentApplicationChangesForm form) {
    return new ModelAndView("lms/licence/assignmentapplication/selectChanges")
        .addObject("pageCaption", detail.getLicenceType().getDisplayName())
        .addObject("licenceReference", licence.getLicenceReference())
        .addObject("form", form)
        .addObject("changeTypeOptions", AddPositionChangeType.getAssignmentOptions(detail.getLicenceType()))
        .addObject(
            "backUrl",
            ReverseRouter.route(on(LicenceAssignmentApplicationTaskListController.class).render(detail, null))
        );
  }

}
