<#-- Mockup copy of lms/licence/scheduleWorkProgrammeApplication/reviewAndSubmit.ftl with a "Bespoke milestone
     amendments" section on the application summary. The submission checks and banners are left out. -->
<#include '../../layout/layout.ftl'>
<#import '../../licence/scheduleWorkProgrammeApplication/scheduleApplicationSummary.ftl' as scheduleApplicationSummary>

<#assign pageTitle = "Review your application before submitting"/>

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
        linkSecondaryActionUrl="${springUrl(cancelUrl)}"
        />
    </@fdsForm.htmlForm>

</@defaultPage>
