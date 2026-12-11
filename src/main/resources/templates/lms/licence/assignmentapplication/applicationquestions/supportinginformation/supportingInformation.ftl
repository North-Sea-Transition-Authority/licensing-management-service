<#include '../../../../layout/layout.ftl'>

<@defaultPage
  htmlTitle="Supporting information"
  pageHeadingClass="govuk-heading-l"
  caption=pageCaption
  captionClass="govuk-caption-l"
  backLinkUrl=springUrl(backUrl)
>
  <@fdsWarning.warning>
    Once you submit this application, your answers and uploaded documents will be visible to all licensees on the
    licences in this application.
  </@fdsWarning.warning>

  <#if hasOperatorChange>
    <@fdsInsetText.insetText>
      This application includes an operator change. Provide information on the technical competence of the proposed
      operator.
    </@fdsInsetText.insetText>
  </#if>

  <@fdsForm.htmlForm>
    <@fdsRadio.radioGroup
      path="form.hasSupportingDocuments"
      labelText="Do you have any supporting documents to provide with this application?"
      hiddenContent=true
    >
      <@fdsRadio.radioYes path="form.hasSupportingDocuments">
        <@fdsFieldset.fieldset
          legendHeading="Provide supporting documents"
          legendHeadingClass="govuk-fieldset__legend--s"
          legendHeadingSize="h2"
        >
          <@fdsFileUpload.fileUpload
            path=fileUploadAttributes.path()
            allowedExtensions=fileUploadAttributes.allowedExtensions()
            showAllowedExtensions=true
            uploadUrl=fileUploadAttributes.uploadUrl()
            downloadUrl=fileUploadAttributes.downloadUrl()
            deleteUrl=fileUploadAttributes.deleteUrl()
            existingFiles=fileUploadAttributes.existingFiles()
            maxAllowedSize=fileUploadAttributes.maxAllowedSize()
          />
        </@fdsFieldset.fieldset>
      </@fdsRadio.radioYes>
      <@fdsRadio.radioNo path="form.hasSupportingDocuments"/>
    </@fdsRadio.radioGroup>

    <@fdsTextarea.textarea
      path="form.additionalInformation.inputValue"
      labelText="Provide additional information you think relevant to this application and which NSTA should know"
      optionalLabel=true
    />

    <@fdsAction.submitButtons
      primaryButtonText="Continue"
      secondaryLinkText="Back"
      linkSecondaryAction=true
      linkSecondaryActionUrl=springUrl(backUrl)
    />
  </@fdsForm.htmlForm>
</@defaultPage>
