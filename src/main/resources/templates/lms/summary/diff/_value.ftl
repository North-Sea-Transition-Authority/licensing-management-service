<#include '../../layout/layout.ftl'>
<#import '../summaryValue/_fileSummaryValue.ftl' as fileSummaryValue>
<#import '../summaryValue/_externalUrlSummaryValue.ftl' as externalUrlSummaryValue>
<#import '../summaryValue/_mapSummaryValue.ftl' as mapSummaryValue>

<#-- @ftlvariable name="itemDiff" type="uk.co.nstauthority.licensingmanagementservice.summary.diffing.ItemDiff" -->

<#-- Wraps content in the marker for a diff result: a coloured tag for added and updated, a struck-through red tag for
removed. Unchanged content is output as it is. Each marker has a visually hidden prefix for screen readers. -->
<#macro diffMarker diffResult>
  <#if diffResult.isChanged()>
    <@fdsTag.tag tagClass="${diffResult.tagClass()} lms-diff-tag">
      <span class="govuk-visually-hidden">${diffResult.label()}: </span>
      <#if diffResult == "REMOVED"><del><#nested></del><#else><#nested></#if>
    </@fdsTag.tag>
  <#else>
    <#nested>
  </#if>
</#macro>

<#macro renderItemDiff summaryValueType itemDiff>
  <#local value = itemDiff.displayValue()!"">
  <#if value?has_content>
    <@diffMarker itemDiff.diffResult()>
      <@renderValue summaryValueType value/>
    </@diffMarker>
  </#if>
</#macro>

<#macro renderValue summaryValueType value>
  <#if summaryValueType == "STRING_VALUE">
    <@multiLineText.multiLineText contentText=value/>
  <#elseif summaryValueType == "FILE_VALUE">
    <@fileSummaryValue.fileDisplay value/>
  <#elseif summaryValueType == "EXTERNAL_URL_VALUE">
    <@externalUrlSummaryValue.externalUrlValueDisplay [value]/>
  <#elseif summaryValueType == "MAP_VALUE">
    <@mapSummaryValue.mapValueDisplay [value]/>
  </#if>
</#macro>
