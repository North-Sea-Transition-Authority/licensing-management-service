<#include '../../layout/layout.ftl'>
<#import '../_summaryDetails.ftl' as summaryDetails>
<#import '_detailsSummary.ftl' as diffDetailsSummary>
<#import '_tableSummary.ftl' as diffTableSummary>

<#-- @ftlvariable name="summaryItemDiff" type="uk.co.nstauthority.licensingmanagementservice.summary.diffing.SummaryItemDiff" -->
<#-- @ftlvariable name="cardDiff" type="uk.co.nstauthority.licensingmanagementservice.summary.diffing.card.SummaryCardDiff" -->

<#macro diffSummaryDetails summaryItemDiff>
  <@diffSummaryCards cardDiffs=summaryItemDiff.cards()/>
  <@summaryDetails.summaryRows rows=summaryItemDiff.summaryRows()/>
</#macro>

<#macro diffSummaryCards cardDiffs>
  <#list cardDiffs as cardDiff>
    <#local body = cardDiff.body()>
    <#if body.type() == "DETAILS">
      <@diffDetailsSummary.diffDetailsSummary body=body heading=cardDiff.displayName()!""/>
    <#elseif body.type() == "TABLE">
      <@diffTableSummary.diffTableSummary body=body summaryHeading=cardDiff.displayName()!""/>
    <#elseif body.type() == "UNCHANGED">
      <@summaryDetails.summaryCards cards=[body.card()]/>
    </#if>
  </#list>
</#macro>
