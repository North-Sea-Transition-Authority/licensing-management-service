<#include '../../layout/layout.ftl'>
<#import '_summaryDetails.ftl' as diffSummaryDetails>

<#-- @ftlvariable name="summarySectionDiffs" type="java.util.List<uk.co.nstauthority.licensingmanagementservice.summary.diffing.SummarySectionDiff>" -->

<#-- beforeCards: optional macro taking itemDiff, rendered before an accordion item's cards -->
<#macro diffSummarySections summarySectionDiffs accordionId beforeCards="">
  <#list summarySectionDiffs?filter(sectionDiff -> sectionDiff.display() == "INLINE") as sectionDiff>
    <#list sectionDiff.items() as itemDiff>
      <#if itemDiff.displayName()?has_content>
        <h2 class="govuk-heading-l">${itemDiff.displayName()}</h2>
      </#if>
      <@diffSummaryDetails.diffSummaryDetails summaryItemDiff=itemDiff/>
    </#list>
  </#list>

  <@fdsAccordion.accordion accordionId="summaryaccordion-${accordionId}">
    <#list summarySectionDiffs?filter(sectionDiff -> sectionDiff.display() == "ACCORDION") as sectionDiff>
      <#list sectionDiff.items() as itemDiff>
        <#assign summaryText>
          <#if itemDiff.diffResult().isChanged()>
            <@fdsTag.tag tagClass=itemDiff.diffResult().tagClass()>${itemDiff.diffResult().label()}</@fdsTag.tag>
          </#if>
          <#list itemDiff.tags() as tag>
            <@fdsTag.tag tagClass=tag.tagClass()>${tag.tagText()}</@fdsTag.tag>
          </#list>
        </#assign>
        <@fdsAccordion.accordionSection
          sectionHeading=itemDiff.displayName()
          summaryText=summaryText
          openSection=(sectionDiff?index == 0 && itemDiff?index == 0)
        >
          <#if beforeCards?is_directive>
            <@beforeCards itemDiff=itemDiff/>
          </#if>
          <@diffSummaryDetails.diffSummaryDetails summaryItemDiff=itemDiff/>
        </@fdsAccordion.accordionSection>
      </#list>
    </#list>
  </@fdsAccordion.accordion>
</#macro>
