<#-- Response form for a not minded to letter, reached from the "Respond" action on the "Requests and notifications"
     tab. Shows the not minded to details at the top, then asks for further information and optional supporting
     documents. -->
<#include '../../../layout/layout.ftl'>
<#import '../../../summary/_summaryDetails.ftl' as summaryDetails>

<@defaultPage
htmlTitle=pageTitle
pageHeading=pageTitle
caption=caption
pageSize=PageSize.TWO_THIRDS_COLUMN
errorSummaryItems=errorSummaryItems
backLinkUrl=springUrl(backUrl)>

    <@fdsInsetText.insetText>
        Mockup (${approachName}): guidance for this page is to be confirmed by the NSTA.
    </@fdsInsetText.insetText>

    <@summaryDetails.summaryCards cards=notificationCards cardHeadingSize="h2"/>

    <@fdsForm.htmlForm>

        <@fdsTextarea.textarea
            path="form.furtherInformation"
            labelText="Provide further information to support the application"
            labelClass="govuk-label--m"
            rows="8"
        />

        <@fdsFieldset.fieldset
            legendHeading="Supporting documents (optional)"
            legendHeadingClass="govuk-fieldset__legend--m">
            <@fdsFileUpload.fileUpload
                path=fileUploadAttributes.path()
                allowedExtensions=fileUploadAttributes.allowedExtensions()
                uploadUrl=fileUploadAttributes.uploadUrl()
                downloadUrl=fileUploadAttributes.downloadUrl()
                deleteUrl=fileUploadAttributes.deleteUrl()
                existingFiles=fileUploadAttributes.existingFiles()
                maxAllowedSize=fileUploadAttributes.maxAllowedSize()/>
        </@fdsFieldset.fieldset>

        <@fdsAction.submitButtons primaryButtonText="Submit response" secondaryLinkText="Cancel" linkSecondaryAction=true linkSecondaryActionUrl=springUrl(backUrl)/>

    </@fdsForm.htmlForm>
</@defaultPage>
