<#include '../../layout/layout.ftl'>

<#assign pageTitle = "Which changes are you making to licence ${licenceReference}?" />

<@defaultPage
  htmlTitle=pageTitle
  pageHeading=""
  caption=pageCaption
  captionClass="govuk-caption-l"
  pageSize=PageSize.TWO_THIRDS_COLUMN
  errorSummaryItems=errorSummaryItems![]
  backLinkUrl=springUrl(backUrl)
>
  <@fdsForm.htmlForm>
    <@fdsCheckbox.checkboxes
      path="form.changeTypes"
      checkboxes=changeTypeOptions
      fieldsetHeadingText=pageTitle
      fieldsetHeadingSize="h1"
      fieldsetHeadingClass="govuk-fieldset__legend--l"
      hintText="Select all that apply"
    />

    <@fdsAction.submitButtons
      primaryButtonText="Continue"
      secondaryLinkText="Back"
      linkSecondaryAction=true
      linkSecondaryActionUrl=springUrl(backUrl)
    />
  </@fdsForm.htmlForm>
</@defaultPage>
