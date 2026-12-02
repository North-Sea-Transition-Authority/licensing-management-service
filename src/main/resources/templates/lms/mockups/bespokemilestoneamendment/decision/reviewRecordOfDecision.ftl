<#-- Mockup copy of lms/licence/scheduleWorkProgrammeApplication/reviewRecordOfDecision.ftl with a "Bespoke milestone
     amendment details" section on the record of decision summary. -->
<#include '../../../layout/layout.ftl'>
<#import '../../../licence/scheduleWorkProgrammeApplication/scheduleApplicationSummary.ftl' as scheduleApplicationSummary>

<@defaultPage
htmlTitle=pageTitle
caption=pageCaption
pageHeading=pageTitle
pageHeadingClass="govuk-heading-xl"
pageSize=PageSize.FULL_COLUMN
extendContainerWidth=true>

    <@fdsForm.htmlForm>
        <@scheduleApplicationSummary.scheduleApplicationSummary accordionId=accordionId summarySections=summarySections/>

        <@fdsAction.submitButtons
            primaryButtonText="Submit"
            secondaryLinkText="Back to task list"
            linkSecondaryAction=true
            linkSecondaryActionUrl="${springUrl(cancelUrl)}"/>
    </@fdsForm.htmlForm>

</@defaultPage>
