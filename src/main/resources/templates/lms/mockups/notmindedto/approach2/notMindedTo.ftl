<#-- "Not minded to" screen, reached from the "Send not minded to letter" action on the application overview. Laid out
     like the first upload on lms/licence/scheduleWorkProgrammeApplication/uploadDsp.ftl: a mandatory deadline date and
     a mandatory upload of the not minded to letter. -->
<#include '../../../layout/layout.ftl'>

<@defaultPage
htmlTitle=pageTitle
pageHeading=pageTitle
caption=caption
pageSize=PageSize.TWO_THIRDS_COLUMN
errorSummaryItems=errorSummaryItems
backLinkUrl=springUrl(backUrl)>

    <@fdsForm.htmlForm>

        <@fdsDateInput.dateInput
            dayPath="form.deadlineDate.dayInput.inputValue"
            monthPath="form.deadlineDate.monthInput.inputValue"
            yearPath="form.deadlineDate.yearInput.inputValue"
            labelText="Deadline date"
            formId="form-deadline-date"
        />

        <@fdsFieldset.fieldset
        legendHeading="Upload Not Minded To letter"
        legendHeadingClass="govuk-heading-m">
            <@fdsFileUpload.fileUpload
            path=fileUploadAttributes.path()
            allowedExtensions=fileUploadAttributes.allowedExtensions()
            uploadUrl=fileUploadAttributes.uploadUrl()
            downloadUrl=fileUploadAttributes.downloadUrl()
            deleteUrl=fileUploadAttributes.deleteUrl()
            existingFiles=fileUploadAttributes.existingFiles()
            maxAllowedSize=fileUploadAttributes.maxAllowedSize()/>
        </@fdsFieldset.fieldset>

        <@fdsAction.submitButtons primaryButtonText="Send letter" secondaryLinkText="Cancel" linkSecondaryAction=true linkSecondaryActionUrl=springUrl(backUrl)/>

    </@fdsForm.htmlForm>
</@defaultPage>
