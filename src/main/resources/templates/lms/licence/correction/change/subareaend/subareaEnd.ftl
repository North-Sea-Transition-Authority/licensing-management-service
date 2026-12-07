<#include '../../../../layout/layout.ftl'>

<#assign pageTitle = "Which subarea do you want to end?">

<@defaultPage
  htmlTitle=pageTitle
  pageHeading=subareaOptions?has_content?then("", pageTitle)
  caption=pageCaption
  backLinkUrl=springUrl(backLinkUrl)
>
  <@fdsForm.htmlForm>
    <#if subareaOptions?has_content>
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
    <#else>
      <@fdsInsetText.insetText>
        There are no relinquished subareas at this point in the timeline that can be ended.
      </@fdsInsetText.insetText>

      <@fdsAction.link linkText="Cancel" linkUrl=springUrl(backLinkUrl) />
    </#if>
  </@fdsForm.htmlForm>
</@defaultPage>
