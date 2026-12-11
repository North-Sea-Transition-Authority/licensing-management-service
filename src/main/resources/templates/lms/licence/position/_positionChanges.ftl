<#include '../../layout/layout.ftl'>

<#macro changeHeading change headingText correction="">
  <#local marker = change.marker()!''>
  <#if correction?has_content>
    <#local marker = correction.marker()!''>
  </#if>

  <div style="display: flex; gap: 1rem">
    ${headingText}
    <#if marker?has_content>
      <@fdsTag.tag tagClass=marker.tagClass>${marker.label}</@fdsTag.tag>
    </#if>
  </div>
</#macro>

<#macro changeCardActions screenReaderText urls>
  <#local correctUrl = urls.correct()!''>
  <#local removeUrl = urls.remove()!''>
  <#local undoUrl = urls.undo()!''>
  <#local reinstateUrl = urls.reinstate()!''>
  <#local correctChangeOrderUrl = urls.correctChangeOrder()!''>
  <#local correctPositionUrl = urls.correctPosition()!''>

  <@fdsSummaryList.summaryListCardActionList>
    <#if correctPositionUrl?has_content>
      <@fdsSummaryList.summaryListCardActionItem
        itemUrl=springUrl(correctPositionUrl)
        itemText="Change execution date"
        itemScreenReaderText=screenReaderText
      />
    </#if>
    <#if correctUrl?has_content>
      <@fdsSummaryList.summaryListCardActionItem
        itemUrl=springUrl(correctUrl)
        itemText="Correct"
        itemScreenReaderText=screenReaderText
      />
    </#if>
    <#if removeUrl?has_content>
      <@fdsSummaryList.summaryListCardActionItem
        itemUrl=springUrl(removeUrl)
        itemText="Remove"
        itemScreenReaderText=screenReaderText
      />
    </#if>
    <#if undoUrl?has_content>
      <@fdsSummaryList.summaryListCardActionItem
        itemUrl=springUrl(undoUrl)
        itemText="Undo"
        itemScreenReaderText=screenReaderText
      />
    </#if>
    <#if reinstateUrl?has_content>
      <@fdsSummaryList.summaryListCardActionItem
        itemUrl=springUrl(reinstateUrl)
        itemText="Reinstate"
        itemScreenReaderText=screenReaderText
      />
    </#if>
    <#if correctChangeOrderUrl?has_content>
      <@fdsSummaryList.summaryListCardActionItem
        itemUrl=springUrl(correctChangeOrderUrl)
        itemText="Change order"
        itemScreenReaderText="of ${screenReaderText}"
      />
    </#if>
  </@fdsSummaryList.summaryListCardActionList>
</#macro>

<#macro organisationRows change>
  <#local removed>
    <@fdsTag.tag tagClass="govuk-tag--red">Withdrawing</@fdsTag.tag>
  </#local>

  <#local added>
    <@fdsTag.tag tagClass="govuk-tag--green">Joining</@fdsTag.tag>
  </#local>

  <#if change.withdrawingOrganisationName()??>
    <@fdsSummaryList.summaryListRowNoAction keyText=removed>
      ${change.withdrawingOrganisationName()}
    </@fdsSummaryList.summaryListRowNoAction>
  </#if>
  <#if change.joiningOrganisationName()??>
    <@fdsSummaryList.summaryListRowNoAction keyText=added>
      ${change.joiningOrganisationName()}
    </@fdsSummaryList.summaryListRowNoAction>
  </#if>
</#macro>

<#macro administratorChange change summaryListId="licence-administrator" correction="">
  <#assign headingText>
    <@changeHeading change=change headingText="Licence administrator change" correction=correction/>
  </#assign>

  <#assign cardActions>
    <@changeCardActions screenReaderText="licence administrator change" urls=change.urls()/>
  </#assign>

  <@fdsSummaryList.summaryListCard
    headingText=headingText
    summaryListId=summaryListId
    cardActionsContent=cardActions
  >
    <@correctionRows correction=correction/>
    <@organisationRows change=change/>
  </@fdsSummaryList.summaryListCard>
</#macro>

<#macro storageOperatorChange change summaryListId="storage-operator" correction="">
  <#assign headingText>
    <@changeHeading change=change headingText="Storage operator change" correction=correction/>
  </#assign>

  <#assign cardActions>
    <@changeCardActions screenReaderText="storage operator change" urls=change.urls()/>
  </#assign>

  <@fdsSummaryList.summaryListCard
    headingText=headingText
    summaryListId=summaryListId
    cardActionsContent=cardActions
  >
    <@correctionRows correction=correction/>
    <@organisationRows change=change/>
  </@fdsSummaryList.summaryListCard>
</#macro>

<#macro explorationOperatorChange change summaryListId="exploration-operator" correction="">
  <#assign headingText>
    <@changeHeading change=change headingText="Exploration operator change" correction=correction/>
  </#assign>

  <#assign cardActions>
    <@changeCardActions screenReaderText="exploration operator change" urls=change.urls()/>
  </#assign>

  <@fdsSummaryList.summaryListCard
  headingText=headingText
  summaryListId=summaryListId
  cardActionsContent=cardActions
  >
    <@correctionRows correction=correction/>
    <@organisationRows change=change/>
  </@fdsSummaryList.summaryListCard>
</#macro>

<#macro licenseeRows change>
  <#local removed>
    <@fdsTag.tag tagClass="govuk-tag--red">Withdrawing</@fdsTag.tag>
  </#local>

  <#local added>
    <@fdsTag.tag tagClass="govuk-tag--green">Joining</@fdsTag.tag>
  </#local>

  <#list change.withdrawingLicensees() as withdrawingLicensees>
    <@fdsSummaryList.summaryListRowNoAction keyText=removed>
      ${withdrawingLicensees}
    </@fdsSummaryList.summaryListRowNoAction>
  </#list>
  <#list change.joiningLicensees() as joiningLicensees>
    <@fdsSummaryList.summaryListRowNoAction keyText=added>
      ${joiningLicensees}
    </@fdsSummaryList.summaryListRowNoAction>
  </#list>
</#macro>

<#macro licenseeChange change summaryListId="licensee" correction="">
  <#assign headingText>
    <@changeHeading change=change headingText="Licensee change" correction=correction/>
  </#assign>

  <#assign cardActions>
    <@changeCardActions screenReaderText="licensee change" urls=change.urls()/>
  </#assign>

  <@fdsSummaryList.summaryListCard
    headingText=headingText
    summaryListId=summaryListId
    cardActionsContent=cardActions
  >
    <@licenseeRows change=change/>
  </@fdsSummaryList.summaryListCard>
</#macro>

<#macro setEquityRows change>
  <#list change.rows() as row>
    <@fdsSummaryList.summaryListRowNoAction keyText=row.organisationName()>
      ${percentage.format(row.equity())}
    </@fdsSummaryList.summaryListRowNoAction>
  </#list>
</#macro>

<#macro setEquityChange change summaryListId="set-equity" correction="">
  <#assign headingText>
    <@changeHeading change=change headingText="Set equity" correction=correction/>
  </#assign>

  <#assign cardActions>
    <@changeCardActions screenReaderText="set equity change" urls=change.urls()/>
  </#assign>

  <@fdsSummaryList.summaryListCard headingText=headingText summaryListId=summaryListId cardActionsContent=cardActions>
    <@correctionRows correction=correction/>
    <@setEquityRows change=change/>
  </@fdsSummaryList.summaryListCard>
</#macro>

<#macro subareaEquityRows change>
  <@fdsSummaryList.summaryListRowNoAction keyText="Subarea">
    ${change.subareaLabel()}
  </@fdsSummaryList.summaryListRowNoAction>
  <@setEquityRows change=change/>
</#macro>

<#macro subareaEquityChange change summaryListId="subarea-set-equity" correction="">
  <#assign headingText>
    <@changeHeading change=change headingText="Subarea set equity" correction=correction/>
  </#assign>

  <#assign cardActions>
    <@changeCardActions screenReaderText="subarea set equity change for ${change.subareaLabel()}" urls=change.urls()/>
  </#assign>

  <@fdsSummaryList.summaryListCard headingText=headingText summaryListId=summaryListId cardActionsContent=cardActions>
    <@correctionRows correction=correction/>
    <@subareaEquityRows change=change/>
  </@fdsSummaryList.summaryListCard>
</#macro>

<#macro transferEquityRows change>
  <table class="govuk-table govuk-!-margin-top-2 govuk-!-margin-bottom-0">
    <thead class="govuk-table__head">
    <tr class="govuk-table__row">
      <th scope="col" class="govuk-table__header">Transfer from</th>
      <th scope="col" class="govuk-table__header">Transfer to</th>
      <th scope="col" class="govuk-table__header govuk-table__header--numeric">Amount</th>
    </tr>
    </thead>
    <tbody class="govuk-table__body">
    <#list change.holdings() as holding>
      <tr class="govuk-table__row">
        <td class="govuk-table__cell">
        <div>${holding.transferFromOrganisationName()}</div>
        <div class="govuk-hint govuk-!-margin-bottom-0">before this position they had ${percentage.format(holding.transferFromStartingEquity())}</div>
        </td>
        <td class="govuk-table__cell">
      <div>${holding.transferToOrganisationName()}</div>
      <div class="govuk-hint govuk-!-margin-bottom-0">before this position they had ${percentage.format(holding.transferToStartingEquity())}</div>
    </td>
      <td class="govuk-table__cell govuk-table__cell--numeric">${percentage.format(holding.equity())}</td>
    </tr>
  </#list>
    </tbody>
  </table>
</#macro>

<#macro transferEquityCard change summaryListId correction cardHeading screenReaderText>
  <#local headingText>
    <@changeHeading change=change headingText=cardHeading correction=correction/>
  </#local>

  <#local cardActions>
    <@changeCardActions screenReaderText=screenReaderText urls=change.urls()/>
  </#local>

  <@fdsSummaryList.summaryListCard
    headingText=headingText
    summaryListId=summaryListId
    cardActionsContent=cardActions
  >
    <#nested>
    <div>
      <#if correction?has_content && correction.movedFrom()??>
        <@transferEquityHoldingsHeading>Moved from</@transferEquityHoldingsHeading>
        <p class="govuk-body govuk-!-margin-top-2">${correction.movedFrom()}</p>
      </#if>
      <#if correction?has_content && correction.movedTo()??>
        <@transferEquityHoldingsHeading>Moved to</@transferEquityHoldingsHeading>
        <p class="govuk-body govuk-!-margin-top-2">${correction.movedTo()}</p>
      </#if>
      <#if correction?has_content && correction.previousChange()??>
        <@transferEquityHoldingsHeading>Before correction</@transferEquityHoldingsHeading>
        <@transferEquityRows change=correction.previousChange()/>
        <@transferEquityHoldingsHeading>After correction</@transferEquityHoldingsHeading>
      </#if>
      <@transferEquityRows change=change/>
    </div>
  </@fdsSummaryList.summaryListCard>
</#macro>

<#macro transferEquityChange change summaryListId="transfer-equity" correction="">
  <@transferEquityCard
    change=change
    summaryListId=summaryListId
    correction=correction
    cardHeading="Transfer equity"
    screenReaderText="equity transfer change"
  />
</#macro>

<#macro subareaTransferEquityChange change summaryListId="subarea-transfer-equity" correction="">
  <@transferEquityCard
    change=change
    summaryListId=summaryListId
    correction=correction
    cardHeading="Subarea transfer equity"
    screenReaderText="subarea transfer equity change for ${change.subareaLabel()}"
  >
    <@fdsSummaryList.summaryListRowNoAction keyText="Subarea">
      ${change.subareaLabel()}
    </@fdsSummaryList.summaryListRowNoAction>
  </@transferEquityCard>
</#macro>

<#macro transferEquityHoldingsHeading>
  <h3 class="govuk-heading-s govuk-!-margin-top-4 govuk-!-margin-bottom-0"><#nested></h3>
</#macro>

<#macro partialSurrenderBlockRows blockRows>
  <#list blockRows as blockRow>
    <@fdsSummaryList.summaryListRowNoAction keyText=blockRow.blockLabel()>
      <#list blockRow.outcomes() as outcome>
        <div>${outcome}</div>
      </#list>
    </@fdsSummaryList.summaryListRowNoAction>
  </#list>
</#macro>

<#macro partialSurrenderRows change>
  <#local viewUrl = change.urls().view()!''>

  <#if change.surrenderDate()??>
    <@fdsSummaryList.summaryListRowNoAction keyText="Date of surrender">
      ${change.surrenderDate()}
    </@fdsSummaryList.summaryListRowNoAction>
  </#if>
  <@partialSurrenderBlockRows blockRows=change.blockRows()/>
  <#if change.licenceAreaRows()??>
    <@fdsSummaryList.summaryListRowNoAction keyText="Licence area before">
      ${change.licenceAreaRows().before()}
    </@fdsSummaryList.summaryListRowNoAction>
    <@fdsSummaryList.summaryListRowNoAction keyText="Area surrendered">
      ${change.licenceAreaRows().surrendered()}
    </@fdsSummaryList.summaryListRowNoAction>
    <@fdsSummaryList.summaryListRowNoAction keyText="Licence area after">
      ${change.licenceAreaRows().after()}
    </@fdsSummaryList.summaryListRowNoAction>
  </#if>
  <#if viewUrl?has_content>
    <@fdsSummaryList.summaryListRowNoAction keyText="">
      <a class="govuk-link" href="${springUrl(viewUrl)}">View full partial surrender details</a>
    </@fdsSummaryList.summaryListRowNoAction>
  </#if>
</#macro>

<#macro partialSurrenderChange change summaryListId="partial-surrender" correction="">
  <#assign headingText>
    <@changeHeading change=change headingText="Partial surrender" correction=correction/>
  </#assign>

  <#assign cardActions>
    <@changeCardActions screenReaderText="partial surrender" urls=change.urls()/>
  </#assign>

  <@fdsSummaryList.summaryListCard
    headingText=headingText
    summaryListId=summaryListId
    cardActionsContent=cardActions
  >
    <@correctionRows correction=correction/>
    <@partialSurrenderRows change=change/>
  </@fdsSummaryList.summaryListCard>
</#macro>

<#macro subareaRows change>
  <@fdsSummaryList.summaryListRowNoAction keyText="Licence block">
    ${change.blockName()}
  </@fdsSummaryList.summaryListRowNoAction>
  <#list change.subareaRows() as subareaRow>
    <@fdsSummaryList.summaryListRowNoAction keyText=subareaRow.inputSubarea()>
        <@fdsTag.tag tagClass=subareaRow.tag().tagClass()>${subareaRow.tag().tagText()}</@fdsTag.tag>
        ${subareaRow.outputSubareas()}
    </@fdsSummaryList.summaryListRowNoAction>
  </#list>
</#macro>

<#macro subAreaChange change summaryListId="subarea" correction="">
  <#local viewUrl = change.urls().view()!''>

  <#assign headingText>
    <@changeHeading change=change headingText="Subarea change" correction=correction/>
  </#assign>

  <#assign cardActions>
    <@changeCardActions screenReaderText="subarea change" urls=change.urls()/>
  </#assign>

  <@fdsSummaryList.summaryListCard
    headingText=headingText
    summaryListId=summaryListId
    cardActionsContent=cardActions
  >
    <@correctionRows correction=correction/>
    <@subareaRows change=change/>
    <#if viewUrl?has_content>
        <@fdsSummaryList.summaryListRowNoAction keyText="">
          <a class="govuk-link" href="${springUrl(viewUrl)}">View full subarea change details</a>
        </@fdsSummaryList.summaryListRowNoAction>
    </#if>
  </@fdsSummaryList.summaryListCard>
</#macro>

<#macro subareaEndRows change>
  <@fdsSummaryList.summaryListRowNoAction keyText="Licence block">
    ${change.blockName()}
  </@fdsSummaryList.summaryListRowNoAction>
  <@fdsSummaryList.summaryListRowNoAction keyText="Subarea ended">
    ${change.subareaName()}
  </@fdsSummaryList.summaryListRowNoAction>
</#macro>

<#macro subareaEndChange change summaryListId="subarea-end" correction="">
  <#assign headingText>
    <@changeHeading change=change headingText="Subarea end change" correction=correction/>
  </#assign>

  <#assign cardActions>
    <@changeCardActions screenReaderText="subarea end change" urls=change.urls()/>
  </#assign>

  <@fdsSummaryList.summaryListCard
    headingText=headingText
    summaryListId=summaryListId
    cardActionsContent=cardActions
  >
    <@correctionRows correction=correction/>
    <@subareaEndRows change=change/>
  </@fdsSummaryList.summaryListCard>
</#macro>

<#macro changeRows change>
  <#if change.type() == "licence-administrator">
    <@organisationRows change=change/>
  <#elseif change.type() == "set-equity">
    <@setEquityRows change=change/>
  <#elseif change.type() == "transfer-equity">
    <@transferEquityRows change=change/>
  <#elseif change.type() == "partial-surrender">
    <@partialSurrenderRows change=change/>
  <#elseif change.type() == "subarea">
    <@subareaRows change=change/>
  <#elseif change.type() == "subarea-end">
    <@subareaEndRows change=change/>
  <#elseif change.type() == "subarea-set-equity">
    <@subareaEquityRows change=change/>
  </#if>
</#macro>

<#macro beforeCorrectionRow previousChange>
  <@fdsSummaryList.summaryListRowNoAction keyText="Before correction">
    <@fdsSummaryList.summaryList showBorder=false summaryListClass="govuk-!-margin-bottom-0">
      <@changeRows change=previousChange/>
    </@fdsSummaryList.summaryList>
  </@fdsSummaryList.summaryListRowNoAction>
</#macro>

<#macro movedRows correction>
  <#if correction?has_content && correction.movedFrom()??>
    <@fdsSummaryList.summaryListRowNoAction keyText="Moved from">
      ${correction.movedFrom()}
    </@fdsSummaryList.summaryListRowNoAction>
  </#if>
  <#if correction?has_content && correction.movedTo()??>
    <@fdsSummaryList.summaryListRowNoAction keyText="Moved to">
      ${correction.movedTo()}
    </@fdsSummaryList.summaryListRowNoAction>
  </#if>
</#macro>

<#macro correctionRows correction>
  <@movedRows correction=correction/>
  <#if correction?has_content && correction.previousChange()??>
    <@beforeCorrectionRow previousChange=correction.previousChange()/>
  </#if>
</#macro>

<#macro changeCard change summaryListId isCarbonStorage=false correction="">
  <#if change.type() == "licence-administrator" && !isCarbonStorage>
    <@administratorChange change=change summaryListId=summaryListId correction=correction/>
  <#elseif change.type() == "storage-operator">
    <@storageOperatorChange change=change summaryListId=summaryListId correction=correction/>
  <#elseif change.type() == "exploration-operator">
    <@explorationOperatorChange change=change summaryListId=summaryListId correction=correction/>
  <#elseif change.type() == "licensee">
    <@licenseeChange change=change summaryListId=summaryListId correction=correction/>
  <#elseif change.type() == "set-equity">
    <@setEquityChange change=change summaryListId=summaryListId correction=correction/>
  <#elseif change.type() == "transfer-equity">
    <@transferEquityChange change=change summaryListId=summaryListId correction=correction/>
  <#elseif change.type() == "partial-surrender">
    <@partialSurrenderChange change=change summaryListId=summaryListId correction=correction/>
  <#elseif change.type() == "subarea">
    <@subAreaChange change=change summaryListId=summaryListId correction=correction/>
  <#elseif change.type() == "subarea-end">
    <@subareaEndChange change=change summaryListId=summaryListId correction=correction/>
  <#elseif change.type() == "subarea-set-equity">
    <@subareaEquityChange change=change summaryListId=summaryListId correction=correction/>
  <#elseif change.type() == "subarea-transfer-equity">
    <@subareaTransferEquityChange change=change summaryListId=summaryListId correction=correction/>
  </#if>
</#macro>