<#-- Mockup copy of lms/licence/scheduleWorkProgrammeApplication/taskList.ftl. "Bespoke milestone amendment details" is
     shown after "Work programme amendment details" because "Amend bespoke milestones" was chosen on "What are you
     requesting to do?". -->
<#include '../../layout/layout.ftl'>
<#import '../../tasklist/standardTaskList.ftl' as taskList>

<@defaultPage
htmlTitle="Application"
pageHeading=pageTitle
caption=pageCaption
pageSize=PageSize.TWO_THIRDS_COLUMN>
    <@fdsAction.link
    linkText="Delete draft application"
    linkUrl=springUrl(deleteApplicationUrl)
    linkClass="govuk-button govuk-button--secondary"
    role=true/>

    <@taskList.standardTaskList taskListSections=taskListSections />

</@defaultPage>
