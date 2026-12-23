package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.workprogramme;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import org.springframework.stereotype.Service;
import org.springframework.validation.BeanPropertyBindingResult;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationService;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.LicenceAssignmentApplicationQuestionCategory;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.LicenceAssignmentApplicationQuestionTask;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryDataView;

@Service
public class LicenceAssignmentApplicationWorkProgrammeService implements LicenceAssignmentApplicationQuestionTask {

  private final LicenceAssignmentApplicationService licenceAssignmentApplicationService;
  private final LicenceAssignmentApplicationWorkProgrammeFormValidator formValidator;

  LicenceAssignmentApplicationWorkProgrammeService(
      LicenceAssignmentApplicationService licenceAssignmentApplicationService,
      LicenceAssignmentApplicationWorkProgrammeFormValidator formValidator
  ) {
    this.licenceAssignmentApplicationService = licenceAssignmentApplicationService;
    this.formValidator = formValidator;
  }

  LicenceAssignmentApplicationWorkProgrammeForm getForm(LicenceAssignmentApplicationDetail detail) {
    var form = new LicenceAssignmentApplicationWorkProgrammeForm();
    form.setWorkProgrammeCompleted(detail.getWorkProgrammeCompleted());
    form.getRemainingObligations().setInputValue(detail.getRemainingObligations());
    return form;
  }

  void save(LicenceAssignmentApplicationDetail detail, LicenceAssignmentApplicationWorkProgrammeForm form) {
    detail.setWorkProgrammeCompleted(form.getWorkProgrammeCompleted());

    if (form.getWorkProgrammeCompleted()) {
      detail.setRemainingObligations(null);
    } else {
      detail.setRemainingObligations(form.getRemainingObligations().getInputValue());
    }

    licenceAssignmentApplicationService.saveDetail(detail);
  }

  @Override
  public LicenceAssignmentApplicationQuestionCategory getCategory() {
    return LicenceAssignmentApplicationQuestionCategory.WORK_PROGRAMME_DETAILS;
  }

  @Override
  public boolean isComplete(LicenceAssignmentApplicationDetail detail) {
    var form = getForm(detail);
    return formValidator.isValid(form, new BeanPropertyBindingResult(form, "form"));
  }

  @Override
  public String getUrl(LicenceAssignmentApplicationDetail detail) {
    return ReverseRouter.route(on(LicenceAssignmentApplicationWorkProgrammeController.class).render(detail));
  }

  @Override
  public SummaryDataView getSummaryData(LicenceAssignmentApplicationDetail detail) {
    var builder = SummaryDataView.newBuilder()
        .addStringValue("Has the work programme been completed?", detail.getWorkProgrammeCompleted());
    if (Boolean.FALSE.equals(detail.getWorkProgrammeCompleted())) {
      builder.addStringValue("Remaining obligations", detail.getRemainingObligations());
    }
    return builder.build();
  }

}
