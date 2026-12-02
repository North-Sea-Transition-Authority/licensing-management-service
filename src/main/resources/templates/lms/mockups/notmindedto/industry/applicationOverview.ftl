<#-- Mockup of a submitted schedule and work programme application as an application submitter or external editor
     sees it, with a new "Requests and notifications" tab. The tab lists the not minded to details with a "Respond"
     action and, once responded to, the response details. -->
<#include '../../../layout/layout.ftl'>
<#import '../../../licence/scheduleWorkProgrammeApplication/_applicationContext.ftl' as applicationContextInfo>
<#import '../../../licence/scheduleWorkProgrammeApplication/scheduleApplicationSummary.ftl' as scheduleApplicationSummary>
<#import '../../../summary/_summaryDetails.ftl' as summaryDetails>
<#import '../../../macros/caseprocessingtabs/caseProccessingTabs.ftl' as caseProccessingTabs>

<@defaultPage
htmlTitle="Application overview"
pageHeading=""
pageSize=PageSize.FULL_COLUMN
extendContainerWidth=true
backLinkUrl=springUrl(workAreaUrl)
>
  <@fdsInsetText.insetText>
    Mockup (${approachName}): viewing as an application submitter
    <#if responded>after responding to<#else>before responding to</#if> the not minded to letter.
  </@fdsInsetText.insetText>

  <@applicationContextInfo.applicationContextInfo applicationContext=applicationContext/>

  <@caseProccessingTabs.caseProcessingTabsWithContent
  tabs=availableTabs
  selectedTab={"value": selectedTab}
  controllerUrl=controllerUrl>
    <#if selectedTab == "overview">
      <@scheduleApplicationSummary.scheduleApplicationSummary accordionId=accordionId summarySections=summarySections/>
    </#if>

    <#if selectedTab == "requests-and-notifications">
      <@summaryDetails.summaryCards cards=eventCards cardHeadingSize="h2"/>
    </#if>
  </@caseProccessingTabs.caseProcessingTabsWithContent>
</@defaultPage>
