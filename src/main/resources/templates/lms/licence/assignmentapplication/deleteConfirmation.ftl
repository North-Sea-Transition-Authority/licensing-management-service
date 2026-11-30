<#include '../../layout/layout.ftl'>

<@defaultPage htmlTitle="Are you sure you want to delete this application?" breadcrumbs=breadcrumbs>
  <@fdsForm.htmlForm actionUrl=springUrl(actionUrl)>
    <@fdsAction.submitButtons
      primaryButtonText="Delete"
      secondaryLinkText="Cancel"
      linkSecondaryAction=true
      linkSecondaryActionUrl=springUrl(cancelUrl)
      primaryButtonClass="govuk-button govuk-button--warning"
    />
  </@fdsForm.htmlForm>
</@defaultPage>
