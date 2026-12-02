<#-- "Not minded to" screen for approach 1 where the reasons are written into a copy of the letter. Shows the letter
     generated from the template using the same section macros and actions as the continuation letter edit page
     (lms/licence/application/letter/editLetterOverview.ftl), without the approve and issue step, then asks for the
     deadline date. The letter sits outside the form, as on the continuation page, because the "Add section" dropdown
     button would otherwise submit it. Filled mail merge fields are shown in green and the reasons placeholder in red,
     as the service shows them on a letter. -->
<#include '../../../layout/layout.ftl'>
<#import '../../../document/sections/_documentSections.ftl' as documentSections>

<@defaultPage
htmlTitle=pageTitle
pageHeading=pageTitle
caption=caption
pageSize=PageSize.TWO_THIRDS_COLUMN
errorSummaryItems=errorList
backLinkUrl=springUrl(backUrl)>

    <@fdsInsetText.insetText>
        <#if reasonsAdded>
            Mockup: the reasons have been written into the letter.
        <#else>
            Mockup: the letter has just been generated from the template. Use "Edit" to write the reasons in place of
            the text in red.
        </#if>
        The deadline date is filled into the letter when it is sent.
    </@fdsInsetText.insetText>

    <h2 class="govuk-heading-m">Not minded to letter</h2>

    <@fdsAction.buttonGroup>
        <@fdsAction.link
            linkText="Preview letter"
            linkUrl=springUrl(previewUrl)
            linkClass="govuk-button govuk-button--secondary"
            role=true
            openInNewTab=true
        />
        <@fdsAction.link
            linkText="Reload letter"
            linkUrl=springUrl(reloadUrl)
            linkClass="govuk-button govuk-button--secondary"
        />
    </@fdsAction.buttonGroup>

    <@documentSections.documentSections
        topLevelDocumentSectionSummaryViews=sections
        accordionId=accordionId
        includeRemove=false
        isTemplate=false
        errorList=errorList
        userHasValidPermission=true
    />

    <@fdsForm.htmlForm actionUrl=springUrl(sendUrl)>

        <@fdsDateInput.dateInput
            dayPath="form.deadlineDate.dayInput.inputValue"
            monthPath="form.deadlineDate.monthInput.inputValue"
            yearPath="form.deadlineDate.yearInput.inputValue"
            labelText="Deadline date"
            formId="form-deadline-date"
        />

        <@fdsAction.submitButtons primaryButtonText="Send letter" secondaryLinkText="Cancel" linkSecondaryAction=true linkSecondaryActionUrl=springUrl(backUrl)/>

    </@fdsForm.htmlForm>
</@defaultPage>
