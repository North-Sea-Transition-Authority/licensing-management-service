package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.transactionbackground;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.BeanPropertyBindingResult;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationService;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.LicenceAssignmentApplicationQuestionCategory;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.LicenceAssignmentApplicationQuestionTask;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryDataView;

@Service
public class LicenceAssignmentApplicationTransactionBackgroundService implements LicenceAssignmentApplicationQuestionTask {

  private final LicenceAssignmentApplicationService licenceAssignmentApplicationService;
  private final LicenceAssignmentApplicationTransactionBackgroundFormValidator formValidator;

  LicenceAssignmentApplicationTransactionBackgroundService(
      LicenceAssignmentApplicationService licenceAssignmentApplicationService,
      LicenceAssignmentApplicationTransactionBackgroundFormValidator formValidator
  ) {
    this.licenceAssignmentApplicationService = licenceAssignmentApplicationService;
    this.formValidator = formValidator;
  }

  LicenceAssignmentApplicationTransactionBackgroundForm getForm(LicenceAssignmentApplicationDetail detail) {
    var form = new LicenceAssignmentApplicationTransactionBackgroundForm();
    if (detail.getContractualEffectiveDate() != null) {
      form.getContractualEffectiveDate().setDate(detail.getContractualEffectiveDate());
    }
    form.getAssignmentDescription().setInputValue(detail.getAssignmentDescription());
    form.getRationale().setInputValue(detail.getRationale());
    return form;
  }

  @Transactional
    public void save(LicenceAssignmentApplicationDetail detail, LicenceAssignmentApplicationTransactionBackgroundForm form) {
    detail.setContractualEffectiveDate(form.getContractualEffectiveDate().getAsLocalDate().orElseThrow());
    detail.setAssignmentDescription(form.getAssignmentDescription().getInputValue());
    detail.setRationale(form.getRationale().getInputValue());
    licenceAssignmentApplicationService.saveDetail(detail);
  }

  @Override
  public LicenceAssignmentApplicationQuestionCategory getCategory() {
    return LicenceAssignmentApplicationQuestionCategory.TRANSACTION_BACKGROUND;
  }

  @Override
  public boolean isComplete(LicenceAssignmentApplicationDetail detail) {
    var form = getForm(detail);
    return formValidator.isValid(form, new BeanPropertyBindingResult(form, "form"));
  }

  @Override
  public String getUrl(LicenceAssignmentApplicationDetail detail) {
    return ReverseRouter.route(on(LicenceAssignmentApplicationTransactionBackgroundController.class).render(detail));
  }

  @Override
  public SummaryDataView getSummaryData(LicenceAssignmentApplicationDetail detail) {
    return SummaryDataView.newBuilder()
        .addStringValue("Contractual effective date", detail.getContractualEffectiveDate())
        .addStringValue("Description of assignment", detail.getAssignmentDescription())
        .addStringValue("Rationale", detail.getRationale())
        .build();
  }

}
