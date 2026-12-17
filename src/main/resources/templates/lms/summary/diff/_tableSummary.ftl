<#include '../../layout/layout.ftl'>
<#import '_value.ftl' as diffValue>

<#-- @ftlvariable name="body" type="uk.co.nstauthority.licensingmanagementservice.summary.diffing.card.TableCardDiffBody" -->

<#macro diffTableSummary body summaryHeading>
  <@fdsSummaryList.summaryListCard
    headingText=summaryHeading
    headingSize="h3"
    summaryListId="table-summary-card-list">
    <table class="govuk-table">
      <#if body.heading()??>
        <thead class="govuk-table__head">
          <tr class="govuk-table__row">
            <#list body.heading().rowValues() as rowValue>
              <th class="govuk-table__header">${rowValue!""}</th>
            </#list>
          </tr>
        </thead>
      </#if>
      <tbody class="govuk-table__body">
        <#list body.rows() as rowDiff>
          <tr class="govuk-table__row">
            <#list rowDiff.displayValue().rowValues() as rowValue>
              <#if rowValue?index == 0>
                <th scope="row" class="govuk-table__header">
                  <@diffValue.diffMarker rowDiff.diffResult()>
                    <@multiLineText.multiLineText contentText=rowValue!""/>
                  </@diffValue.diffMarker>
                </th>
              <#else>
                <td class="govuk-table__cell">
                  <#if rowDiff.diffResult() == "REMOVED">
                    <del><@multiLineText.multiLineText contentText=rowValue!""/></del>
                  <#else>
                    <@multiLineText.multiLineText contentText=rowValue!""/>
                  </#if>
                </td>
              </#if>
            </#list>
          </tr>
        </#list>
      </tbody>
    </table>
  </@fdsSummaryList.summaryListCard>
</#macro>
