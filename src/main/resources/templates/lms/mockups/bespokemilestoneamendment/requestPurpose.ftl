<#-- Mockup copy of lms/licence/scheduleWorkProgrammeApplication/requestPurpose.ftl with an "Amend bespoke milestones"
     option. -->
<#include '../../layout/layout.ftl'>

<@defaultPage
htmlTitle=pageTitle
pageHeading=""
pageSize=PageSize.TWO_THIRDS_COLUMN
errorSummaryItems=errorSummaryItems>
    <@fdsForm.htmlForm>

        <@fdsCheckbox.checkboxes
            path="form.requestPurposes"
            checkboxes=pageOptionsMap
            showLabelOnly=true
            fieldsetHeadingText=pageTitle
            fieldsetHeadingSize="h1"
            fieldsetHeadingClass="govuk-fieldset__legend--xl"
            noFieldsetHeadingSize="--xl"
        />

        <br>

        <@fdsAction.submitButtons primaryButtonText="Continue" secondaryLinkText="Cancel" linkSecondaryAction=true linkSecondaryActionUrl=springUrl(cancelUrl)/>

    </@fdsForm.htmlForm>
</@defaultPage>
