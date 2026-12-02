<#-- Mockup copy of lms/licence/scheduleWorkProgrammeApplication/scheduleWorkProgrammeApplicationOverview.ftl, shared
     by both not minded to approaches. The actions include "Send not minded to letter" until the draft final decision
     has been started. Approach 1 adds a "Letters" tab showing the generated not minded to letter, laid out like the
     letter tab on lms/licence/continuation/licenceContinuationApplicationOverview.ftl. The "Case events" tab lists
     events latest first, including the new not minded to letter sent and response received events. The links above
     the page are mockup only, to switch between application states and how far the not minded to process has got. -->
<#include '../../layout/layout.ftl'>
<#import '../../licence/scheduleWorkProgrammeApplication/_applicationContext.ftl' as applicationContextInfo>
<#import '../../component/actions/actionItems.ftl' as actionItems>
<#import '../../licence/scheduleWorkProgrammeApplication/scheduleApplicationSummary.ftl' as scheduleApplicationSummary>
<#import '../../summary/_summaryDetails.ftl' as summaryDetails>
<#import '../../macros/caseprocessingtabs/caseProccessingTabs.ftl' as caseProccessingTabs>

<@defaultPage
htmlTitle="Application overview"
pageHeading=""
pageSize=PageSize.FULL_COLUMN
extendContainerWidth=true
>
  <@fdsInsetText.insetText>
    <p class="govuk-body">
      Mockup (${approachName}): viewing as a case manager when the application status is
      <strong>${currentStatus}</strong> and the not minded to letter is <strong>${currentProgress?lower_case}</strong>.
    </p>
    <p class="govuk-body">
      Application status:
      <#list statusLinks as label, url>
        <#if label == currentStatus>
          ${label}<#else><a class="govuk-link" href="${springUrl(url)}">${label}</a></#if><#sep> | </#sep>
      </#list>
    </p>
    <p class="govuk-body govuk-!-margin-bottom-0">
      Not minded to letter:
      <#list progressLinks as label, url>
        <#if label == currentProgress>
          ${label}<#else><a class="govuk-link" href="${springUrl(url)}">${label}</a></#if><#sep> | </#sep>
      </#list>
    </p>
  </@fdsInsetText.insetText>

  <@applicationContextInfo.applicationContextInfo applicationContext=applicationContext/>

  <@caseProccessingTabs.caseProcessingTabsWithContent
  tabs=availableTabs
  selectedTab={"value": selectedTab}
  controllerUrl=controllerUrl>
    <#if selectedTab == "overview">
      <@actionItems.actionItems actionItems=applicationActions screenReaderText=applicationContext.reference()/>
      <@scheduleApplicationSummary.scheduleApplicationSummary accordionId=accordionId summarySections=summarySections/>
    </#if>

    <#if selectedTab == "letters">
      <#if sentLetter??>
        <@fdsAccordion.accordion accordionId="summaryaccordion-letters-${accordionId}">
          <@fdsAccordion.accordionSection sectionHeading=sentLetter.displayName() openSection=true>
            <@summaryDetails.summaryDetails summaryItem=sentLetter/>
          </@fdsAccordion.accordionSection>
        </@fdsAccordion.accordion>
      <#else>
        <@fdsInsetText.insetText>
          No letters have been issued for this application.
        </@fdsInsetText.insetText>
      </#if>
    </#if>

    <#if selectedTab == "case-events">
      <@summaryDetails.summaryCards cards=caseEventCards/>
    </#if>
  </@caseProccessingTabs.caseProcessingTabsWithContent>
</@defaultPage>
