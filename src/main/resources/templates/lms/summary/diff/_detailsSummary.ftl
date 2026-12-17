<#include '../../layout/layout.ftl'>
<#import '_value.ftl' as diffValue>

<#-- @ftlvariable name="keyValueDiffs" type="java.util.List<uk.co.nstauthority.licensingmanagementservice.summary.diffing.value.SummaryKeyValueDiff>" -->
<#-- @ftlvariable name="fileDiffs" type="java.util.List<uk.co.nstauthority.licensingmanagementservice.summary.diffing.ItemDiff>" -->

<#macro diffKeyValueRows keyValueDiffs>
  <#list keyValueDiffs as keyValueDiff>
    <@fdsSummaryList.summaryListRowNoAction keyText=keyValueDiff.key()>
      <#if keyValueDiff.valueItemDiffs()?size gt 1>
        <ol class="govuk-list">
          <#list keyValueDiff.valueItemDiffs() as itemDiff>
            <li>
              <@diffValue.renderItemDiff keyValueDiff.summaryValueType() itemDiff/>
            </li>
          </#list>
        </ol>
      <#elseif keyValueDiff.valueItemDiffs()?size == 1>
        <@diffValue.renderItemDiff keyValueDiff.summaryValueType() keyValueDiff.valueItemDiffs()[0]/>
      </#if>
    </@fdsSummaryList.summaryListRowNoAction>
  </#list>
</#macro>

<#macro diffFileRows fileDiffs>
  <#list fileDiffs as fileDiff>
    <#local file = fileDiff.displayValue()>
    <@fdsSummaryList.summaryListRowNoAction keyText=file.fileName()>
      <@diffValue.diffMarker fileDiff.diffResult()>
        <span>${file.fileSize()}</span>
        <#if file.fileDescription()?has_content>
          <p class="govuk-body govuk-body__preserve-whitespace govuk-!-margin-bottom-0">${file.fileDescription()}</p>
        </#if>
      </@diffValue.diffMarker>
    </@fdsSummaryList.summaryListRowNoAction>
  </#list>
</#macro>

<#macro diffDetailsSummary body heading>
  <@fdsSummaryList.summaryListCard
    headingText=heading
    headingSize="h3"
    summaryListId="details-summary-card-list">
    <@diffKeyValueRows body.keyValues()/>
    <@diffFileRows body.files()/>
  </@fdsSummaryList.summaryListCard>
</#macro>
