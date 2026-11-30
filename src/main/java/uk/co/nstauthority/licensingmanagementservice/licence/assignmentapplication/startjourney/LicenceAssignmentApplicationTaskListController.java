package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.InvokingUserCanStartApplication;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.SelectApplicationTypeService;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@Controller
@RequestMapping("licences/start-application/{licenceTypeSlug}/licence-assignment-application/task-list")
@InvokingUserCanStartApplication
public class LicenceAssignmentApplicationTaskListController {

  private final SelectApplicationTypeService selectApplicationTypeService;
  private final LicenceAssignmentApplicationTaskListService licenceAssignmentApplicationTaskListService;

  LicenceAssignmentApplicationTaskListController(
      SelectApplicationTypeService selectApplicationTypeService,
      LicenceAssignmentApplicationTaskListService licenceAssignmentApplicationTaskListService
  ) {
    this.selectApplicationTypeService = selectApplicationTypeService;
    this.licenceAssignmentApplicationTaskListService = licenceAssignmentApplicationTaskListService;
  }

  @GetMapping
  public ModelAndView render(
      LicenceType licenceType,
      @RequestParam(name = "licenceIds", defaultValue = "") List<Integer> licenceIds,
      @RequestParam(name = "changes", defaultValue = "") List<String> changes,
      ServiceUserDetail user
  ) {
    verifyLicenceAssignmentCanBeStarted(licenceType);

    var taskListSections = licenceAssignmentApplicationTaskListService.getSections(
        licenceType,
        licenceIds,
        DeclaredChange.fromParams(changes),
        user
    );

    return new ModelAndView("lms/licence/assignmentapplication/taskList")
        .addObject("pageCaption", licenceType.getDisplayName())
        .addObject("taskListSections", taskListSections);
  }

  @GetMapping("/not-available")
  public ModelAndView renderNotAvailable(
      LicenceType licenceType,
      @RequestParam("section") String section,
      @RequestParam(name = "licenceIds", defaultValue = "") List<Integer> licenceIds,
      @RequestParam(name = "changes", defaultValue = "") List<String> changes
  ) {
    verifyLicenceAssignmentCanBeStarted(licenceType);

    return new ModelAndView("lms/licence/assignmentapplication/notAvailable")
        .addObject("pageCaption", licenceType.getDisplayName())
        .addObject("section", section)
        .addObject(
            "backUrl",
            ReverseRouter.route(on(LicenceAssignmentApplicationTaskListController.class)
                .render(licenceType, licenceIds, changes, null))
        );
  }

  private void verifyLicenceAssignmentCanBeStarted(LicenceType licenceType) {
    selectApplicationTypeService.verifyApplicationTypeCanBeStarted(
        licenceType,
        ApplicationType.LICENCE_ASSIGNMENT_APPLICATION
    );
  }
}
