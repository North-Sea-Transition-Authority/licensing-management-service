<#include '../../../../layout/layout.ftl'>

<#assign pageTitle = "Which subarea do you want to end?">

<@defaultPage
  htmlTitle=pageTitle
  pageHeading=""
  caption=pageCaption
  backLinkUrl=springUrl(backLinkUrl)
>
  <@fdsForm.htmlForm>
    <@fdsRadio.radio
      path="form.subarea"
      radioItems=subareaOptions
      labelText=pageTitle
      fieldsetHeadingSize="h1"
      fieldsetHeadingClass="govuk-fieldset__legend--xl"
    />

    <@fdsAction.submitButtons
      primaryButtonText="Save and continue"
      secondaryLinkText="Cancel"
      linkSecondaryAction=true
      linkSecondaryActionUrl=springUrl(backLinkUrl)
    />
  </@fdsForm.htmlForm>
</@defaultPage>
