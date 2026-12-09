package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.InvokingUserCanStartApplication;
import uk.co.nstauthority.licensingmanagementservice.fds.searchselector.SearchSelectorService;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationLicence;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationService;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@Controller
@RequestMapping("licence-assignment-application/{licenceAssignmentApplicationDetailId}/licences")
@InvokingUserCanStartApplication
public class LicenceAssignmentApplicationLicencesController {

  private final LicenceAssignmentApplicationStartJourneyService licenceAssignmentApplicationStartJourneyService;
  private final LicenceAssignmentApplicationService licenceAssignmentApplicationService;
  private final LicenceAssignmentApplicationLicencesFormValidator formValidator;

  LicenceAssignmentApplicationLicencesController(
      LicenceAssignmentApplicationStartJourneyService licenceAssignmentApplicationStartJourneyService,
      LicenceAssignmentApplicationService licenceAssignmentApplicationService,
      LicenceAssignmentApplicationLicencesFormValidator formValidator
  ) {
    this.licenceAssignmentApplicationStartJourneyService = licenceAssignmentApplicationStartJourneyService;
    this.licenceAssignmentApplicationService = licenceAssignmentApplicationService;
    this.formValidator = formValidator;
  }

  @GetMapping
  public ModelAndView render(LicenceAssignmentApplicationDetail detail) {
    licenceAssignmentApplicationStartJourneyService.verifyDraftCanBeEditedOrThrow(detail);

    var licences = licenceAssignmentApplicationService.getLicences(detail).stream()
        .map(LicenceAssignmentApplicationLicence::getLicence)
        .toList();
    var form = new LicenceAssignmentApplicationLicencesForm();
    form.setLicenceIds(licences.stream().map(Licence::getId).collect(Collectors.toCollection(ArrayList::new)));

    return getModelAndView(detail, form, licences);
  }

  @PostMapping
  ModelAndView submit(
      LicenceAssignmentApplicationDetail detail,
      @ModelAttribute("form") LicenceAssignmentApplicationLicencesForm form,
      BindingResult bindingResult
  ) {
    licenceAssignmentApplicationStartJourneyService.verifyDraftCanBeEditedOrThrow(detail);
    var selectedLicences = licenceAssignmentApplicationStartJourneyService.getSelectableLicences(
        form.getLicenceIds(),
        detail
    );
    if (!formValidator.isValid(bindingResult, selectedLicences)) {
      return getModelAndView(detail, form, selectedLicences);
    }

    licenceAssignmentApplicationService.setLicences(detail, selectedLicences);

    return ReverseRouter.redirect(on(LicenceAssignmentApplicationTaskListController.class).render(detail, null));
  }

  private ModelAndView getModelAndView(LicenceAssignmentApplicationDetail detail,
                                       LicenceAssignmentApplicationLicencesForm form,
                                       List<Licence> selectedLicences) {
    var licenceType = detail.getLicenceType();
    return new ModelAndView("lms/licence/assignmentapplication/selectLicences")
        .addObject("pageCaption", licenceType.getDisplayName())
        .addObject("form", form)
        .addObject("addedLicences", selectedLicences.stream().map(AddedLicence::from).toList())
        .addObject(
            "licenceSearchUrl",
            SearchSelectorService.route(on(LicenceAssignmentApplicationLicencesRestController.class)
                .searchLicences(detail, null))
        )
        .addObject(
            "backUrl",
            ReverseRouter.route(on(LicenceAssignmentApplicationTaskListController.class).render(detail, null))
        );
  }

}
