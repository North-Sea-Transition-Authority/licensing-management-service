<#-- Mockup copy of lms/licence/scheduleWorkProgrammeApplication/recordOfDecisionTaskList.ftl. "Bespoke milestone
     amendment details" is shown because "Is there a change to a bespoke milestone?" was answered yes. -->
<#include '../../../layout/layout.ftl'>
<#import '../../../tasklist/standardTaskList.ftl' as taskList>
<#import '../../../licence/scheduleWorkProgrammeApplication/_applicationContext.ftl' as applicationContextInfo>

<@defaultPage
htmlTitle=pageTitle
pageHeading=""
pageSize=PageSize.TWO_THIRDS_COLUMN>

    <@applicationContextInfo.applicationContextInfo applicationContext=applicationContext/>

    <p class="govuk-body">
        <@fdsAction.link
            linkText="View the full application (opens in a new tab)"
            linkUrl=springUrl(viewApplicationUrl)
            openInNewTab=true/>
    </p>

    <@taskList.standardTaskList taskListSections=taskListSections />

</@defaultPage>
