<#include '../../layout/layout.ftl'>
<#import '../../summary/_summaryDetails.ftl' as summaryDetails>
<#import 'summaryCardList/licenceContinuationWpaRequirementSummaryCard.ftl' as licenceContinuationWpaRequirementCard>
<#import '../../summary/diff/_summarySections.ftl' as diffSummarySections>

<#macro continuationApplicationSummary accordionId summarySections workProgrammeActivities=[] isReviewer=false>
  <@fdsAccordion.accordion accordionId="summaryaccordion-${accordionId}">
    <#list summarySections as summarySection>
      <#list summarySection.summaryItems() as summaryItem>
        <@fdsAccordion.accordionSection sectionHeading=summaryItem.displayName() openSection=(summarySection?index == 0 && summaryItem?index == 0)>
            <#if summaryItem.displayName() == "Work programme activities requirement">
                <#list workProgrammeActivities as workProgrammeActivity>
                    <@licenceContinuationWpaRequirementCard.workProgrammeActivities workProgrammeActivity=workProgrammeActivity isReviewer=isReviewer/>
                </#list>
            </#if>
          <@summaryDetails.summaryDetails summaryItem=summaryItem/>
        </@fdsAccordion.accordionSection>
      </#list>
    </#list>
  </@fdsAccordion.accordion>
</#macro>
<#-- Reference cards read live from the licence, shown above the item in the same place as the normal summary. Uses the page model's workProgrammeActivities and isReviewer. -->
<#macro workProgrammeActivitiesBeforeCards itemDiff>
  <#if itemDiff.displayName() == "Work programme activities requirement">
    <#list workProgrammeActivities![] as workProgrammeActivity>
      <@licenceContinuationWpaRequirementCard.workProgrammeActivities workProgrammeActivity=workProgrammeActivity isReviewer=isReviewer!false/>
    </#list>
  </#if>
</#macro>

<#macro continuationApplicationDiffSummary accordionId summarySectionDiffs>
  <@diffSummarySections.diffSummarySections summarySectionDiffs=summarySectionDiffs accordionId=accordionId beforeCards=workProgrammeActivitiesBeforeCards/>
</#macro>
