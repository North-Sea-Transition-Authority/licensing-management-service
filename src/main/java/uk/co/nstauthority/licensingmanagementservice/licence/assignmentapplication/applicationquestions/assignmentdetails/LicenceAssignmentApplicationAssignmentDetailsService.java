package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.assignmentdetails;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.BeanPropertyBindingResult;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationService;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.LicenceAssignmentApplicationQuestionCategory;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.LicenceAssignmentApplicationQuestionTask;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.AddPositionChangeType;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryDataView;

@Service
public class LicenceAssignmentApplicationAssignmentDetailsService implements LicenceAssignmentApplicationQuestionTask {

  private final LicenceAssignmentApplicationService licenceAssignmentApplicationService;
  private final LicenceAssignmentApplicationAssignmentDetailsFormValidator formValidator;

  LicenceAssignmentApplicationAssignmentDetailsService(
      LicenceAssignmentApplicationService licenceAssignmentApplicationService,
      LicenceAssignmentApplicationAssignmentDetailsFormValidator formValidator
  ) {
    this.licenceAssignmentApplicationService = licenceAssignmentApplicationService;
    this.formValidator = formValidator;
  }

  @Transactional
  public void save(LicenceAssignmentApplicationDetail detail, LicenceAssignmentApplicationAssignmentDetailsForm form) {
    detail.setRetainedInterest(form.getRetainedInterest().getInputValue());
    detail.setMasterDeedUsed(form.getMasterDeedUsed());
    detail.setCounterpartyDeed(
        form.isCounterpartyDeedAsked(counterpartyDeedApplies(detail)) ? form.getCounterpartyDeed() : null
    );
    detail.setControllingInterestVotingArrangements(form.getControllingInterestVotingArrangements().getInputValue());
    detail.setBareBeneficiaries(form.getBareBeneficiaries().getInputValue());
    detail.setPreEmptionAgreements(form.getPreEmptionAgreements());
    detail.setPreEmptionRightsInvokable(form.isPreEmptionRightsInvokableAsked() ? form.getPreEmptionRightsInvokable() : null);
    detail.setPreEmptionLatestDate(
        form.isPreEmptionLatestDateAsked() ? form.getPreEmptionLatestDate().getAsLocalDate().orElseThrow() : null
    );
    detail.setHasSuspendedWells(form.getHasSuspendedWells());
    detail.setSuspendedWells(
        form.isSuspendedWellsAsked() ? form.getSuspendedWells().getInputValue() : null
    );
    detail.setHasPipelineChanges(form.getHasPipelineChanges());
    detail.setPipelineReferences(
        form.isPipelineReferencesAsked() ? form.getPipelineReferences().getInputValue() : null
    );
    detail.setThirdPartyApprovalsObtained(form.getThirdPartyApprovalsObtained());
    detail.setOutstandingApprovals(
        form.isOutstandingApprovalsAsked() ? form.getOutstandingApprovals().getInputValue() : null
    );

    licenceAssignmentApplicationService.saveDetail(detail);
  }

  @Override
  public LicenceAssignmentApplicationQuestionCategory getCategory() {
    return LicenceAssignmentApplicationQuestionCategory.ASSIGNMENT_DETAILS;
  }

  @Override
  public boolean isComplete(LicenceAssignmentApplicationDetail detail) {
    var form = LicenceAssignmentApplicationAssignmentDetailsForm.from(detail);
    return formValidator.isValid(form, new BeanPropertyBindingResult(form, "form"), counterpartyDeedApplies(detail));
  }

  @Override
  public String getUrl(LicenceAssignmentApplicationDetail detail) {
    return ReverseRouter.route(on(LicenceAssignmentApplicationAssignmentDetailsController.class).render(detail));
  }

  @Override
  public SummaryDataView getSummaryData(LicenceAssignmentApplicationDetail detail) {
    var form = LicenceAssignmentApplicationAssignmentDetailsForm.from(detail);
    var builder = SummaryDataView.newBuilder()
        .addStringValue("Retained interest", detail.getRetainedInterest())
        .addStringValue("Has a master deed been used?", detail.getMasterDeedUsed());
    if (form.isCounterpartyDeedAsked(counterpartyDeedApplies(detail))) {
      builder.addStringValue("Has a counterparty deed been used?", detail.getCounterpartyDeed());
    }
    builder
        .addStringValue("Controlling interest voting arrangements", detail.getControllingInterestVotingArrangements())
        .addStringValue("Bare beneficiaries", detail.getBareBeneficiaries())
        .addStringValue("Is this application pursuant to pre-emption agreements?", detail.getPreEmptionAgreements());
    if (form.isPreEmptionRightsInvokableAsked()) {
      builder.addStringValue("Could any party still invoke pre-emption rights?", detail.getPreEmptionRightsInvokable());
    }
    if (form.isPreEmptionLatestDateAsked()) {
      builder.addStringValue(
          "What is the latest date at which this application could be pre-empted?",
          detail.getPreEmptionLatestDate()
      );
    }
    builder.addStringValue("Are there any suspended wells on the assignment acreage?", detail.getHasSuspendedWells());
    if (form.isSuspendedWellsAsked()) {
      builder.addStringValue("Add all suspended wells", detail.getSuspendedWells());
    }
    builder.addStringValue(
        "Are there any changes to pipelines covered by a Pipeline Works Authorisation (PWA)?",
        detail.getHasPipelineChanges()
    );
    if (form.isPipelineReferencesAsked()) {
      builder.addStringValue("Provide the relevant PWA references", detail.getPipelineReferences());
    }
    builder.addStringValue("Have all third-party approvals been obtained?", detail.getThirdPartyApprovalsObtained());
    if (form.isOutstandingApprovalsAsked()) {
      builder.addStringValue("Provide the parties and approvals which are outstanding", detail.getOutstandingApprovals());
    }
    return builder.build();
  }

  boolean counterpartyDeedApplies(LicenceAssignmentApplicationDetail detail) {
    if (!detail.getLicenceType().isProduction()) {
      return false;
    }
    return licenceAssignmentApplicationService.getChangeTypesForApplication(detail).contains(AddPositionChangeType.LICENSEE);
  }

}
