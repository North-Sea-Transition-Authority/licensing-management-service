<#include '../../layout/layout.ftl'>
<#include '_mockupNav.ftl'>
<#include '_upload.ftl'>

<@defaultPage
  htmlTitle=pageTitle
  pageHeading=pageTitle
  caption=caption
  pageSize=PageSize.TWO_THIRDS_COLUMN
  breadcrumbs=breadcrumbs>
  <@mockupNavigation/>

  <@fdsSummaryList.summaryList>
    <@fdsSummaryList.summaryListRowNoAction keyText="Licensee">
      ${licenseeName}
    </@fdsSummaryList.summaryListRowNoAction>
    <@fdsSummaryList.summaryListRowNoAction keyText="Signed deed">
      <a class="govuk-link" href="#">signed-deed.pdf</a>
    </@fdsSummaryList.summaryListRowNoAction>
  </@fdsSummaryList.summaryList>

  <@fdsForm.htmlForm>
    <@fdsRadio.radioGroup
      path="form.outcome"
      labelText="Is the signed deed correct?"
      hiddenContent=true
      fieldsetHeadingSize="h2"
      fieldsetHeadingClass="govuk-fieldset__legend--m">
      <@fdsRadio.radioItem path="form.outcome" itemMap={"ACCEPT": "Yes, accept it"} isFirstItem=true />
      <@fdsRadio.radioItem path="form.outcome" itemMap={"ACCEPT_WITH_ERRORS": "There are clerical errors, but accept it"}>
        <p class="govuk-hint">Use this when time is short and the error is small, such as a missing date. Provide proof of the errors and of the agreement to accept it.</p>
        <@dspFileUpload attributes=evidenceUpload legend="Upload the evidence" nestingPath="form.outcome"/>
        <p class="govuk-hint">For example screenshots or email threads showing the discussion with the licensee.</p>
      </@fdsRadio.radioItem>
      <@fdsRadio.radioItem path="form.outcome" itemMap={"SEND_BACK": "No, send it back to the licensee"}>
        <@fdsTextarea.textarea
          path="form.reason"
          labelText="What does the licensee need to put right?"
          labelHeadingClass="govuk-label--s"
          nestingPath="form.outcome"/>
      </@fdsRadio.radioItem>
    </@fdsRadio.radioGroup>

    <@fdsAction.submitButtons primaryButtonText="Save" secondaryLinkText="Cancel" linkSecondaryAction=true linkSecondaryActionUrl=springUrl(backUrl)/>
  </@fdsForm.htmlForm>
</@defaultPage>
