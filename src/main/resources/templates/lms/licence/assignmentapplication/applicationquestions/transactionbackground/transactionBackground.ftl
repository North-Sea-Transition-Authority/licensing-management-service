<#include '../../../../layout/layout.ftl'>

<@defaultPage
  htmlTitle="Transaction background and legal arrangements"
  pageHeadingClass="govuk-heading-l"
  caption=pageCaption
  captionClass="govuk-caption-l"
  backLinkUrl=springUrl(backUrl)
>
  <@fdsForm.htmlForm>
    <@fdsDateInput.dateInput
      dayPath="form.contractualEffectiveDate.dayInput.inputValue"
      monthPath="form.contractualEffectiveDate.monthInput.inputValue"
      yearPath="form.contractualEffectiveDate.yearInput.inputValue"
      labelText="Contractual effective date"
      hintText="Enter the proposed effective date of the application. Note that effective dates in the past can raise tax issues, so we advise consultation with the Oil Taxation Office in such cases."
      formId="form-contractual-effective-date"
    />

    <@fdsTextarea.textarea
      path="form.assignmentDescription.inputValue"
      labelText="Description of assignment"
    />

    <@fdsTextarea.textarea
      path="form.rationale.inputValue"
      labelText="Rationale"
    />

    <@fdsAction.submitButtons
      primaryButtonText="Save and continue"
      secondaryLinkText="Cancel"
      linkSecondaryAction=true
      linkSecondaryActionUrl=springUrl(backUrl)
    />
  </@fdsForm.htmlForm>
</@defaultPage>
