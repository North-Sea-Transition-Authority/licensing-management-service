<#include '../../layout/layout.ftl'>
<#import '_positionChanges.ftl' as positionChanges>
<#import '../../summary/summaryValue/_mapSummaryValue.ftl' as mapSummaryValue>
<#import '../../macros/_organisationTable.ftl' as organisationTable>

<#macro details licencePositionChanges licencePositionState actions={} canEdit=false isCarbonStorage=false>
    <#if canEdit>
        <@fdsAction.buttonGroup>
            <#if actions.addChangeUrl()??>
                <@fdsAction.link linkText="Add change" linkUrl=springUrl(actions.addChangeUrl()) linkClass="govuk-button"/>
            </#if>
        </@fdsAction.buttonGroup>
    </#if>
    <#if licencePositionState.licenseeStateView().licensees()?size != 0>
      <h3 class="govuk-heading-s govuk-!-margin-bottom-2">Licensees</h3>
      <div class="govuk-!-margin-bottom-4">
        <@organisationTable.organisationTable
          organisations=licencePositionState.licenseeStateView().licensees()
          caption="Licensees"
          extraColumnHeading="Beneficial interest"
          ; licensee
        >
          <@organisationMarkerTag organisation=licensee/>
        </@organisationTable.organisationTable>
      </div>
    </#if>
    <#if isCarbonStorage>
      <#if licencePositionState.explorationOperatorName()?has_content>
          <@fdsDataItems.dataItem>
            <@fdsDataItems.dataValues key="Exploration operator" value=licencePositionState.explorationOperatorName()/>
          </@fdsDataItems.dataItem>
      </#if>
      <#if licencePositionState.storageOperatorName()?has_content>
        <@fdsDataItems.dataItem>
          <@fdsDataItems.dataValues key="Storage operator" value=licencePositionState.storageOperatorName()/>
        </@fdsDataItems.dataItem>
      </#if>
    <#else>
      <#assign adminName>
        <#if licencePositionState.administratorStateView().organisationName()?has_content>
          ${licencePositionState.administratorStateView().organisationName()}
        <#else>
          None
        </#if>
      </#assign>
      <@fdsDataItems.dataItem>
          <@fdsDataItems.dataValues key="Licence administrator" value=adminName/>
      </@fdsDataItems.dataItem>
    </#if>
  <#if licencePositionState.beneficialInterests()?has_content>
    <@fdsSummaryList.summaryListCard headingText="Beneficial interests" summaryListId="beneficial-interests">
      <#list licencePositionState.beneficialInterests() as beneficialInterest>
        <@beneficialInterestRow beneficialInterest=beneficialInterest/>
      </#list>
    </@fdsSummaryList.summaryListCard>
  </#if>
  <#if licencePositionState.organisationNameHistories()?has_content>
    <@fdsDetails.summaryDetails summaryTitle="Organisation name history">
      <#list licencePositionState.organisationNameHistories() as organisationNameHistory>
        <h3 class="govuk-heading-s govuk-!-margin-bottom-2">
          ${organisationNameHistory.organisationName()}
          <#if organisationNameHistory.registeredNumber()?has_content>
            <span class="govuk-!-font-weight-regular govuk-!-margin-left-2">${organisationNameHistory.registeredNumber()}</span>
          </#if>
        </h3>
        <#if organisationNameHistory.previousNames()?has_content>
          <p class="govuk-body govuk-!-margin-bottom-2">Previously known as</p>
          <@nameHistoryTable names=organisationNameHistory.previousNames() caption="Previously known as"
          />
        </#if>
        <#if organisationNameHistory.laterNames()?has_content>
          <p class="govuk-body govuk-!-margin-bottom-2">Later known as</p>
          <@nameHistoryTable names=organisationNameHistory.laterNames() caption="Later known as"/>
        </#if>
      </#list>
    </@fdsDetails.summaryDetails>
  </#if>
  <#if licencePositionState.blockStateViews()?has_content>
    <@fdsAccordion.accordion accordionId="licence-blocks" rememberExpanded=false>
      <#list licencePositionState.blockStateViews() as block>
        <@fdsAccordion.accordionSection sectionHeading=block.blockName() summaryText=block.area()>
          <div class="govuk-!-margin-bottom-4">
            <@mapSummaryValue.mapValueDisplay mapValues=[block.blocksMap()]/>
          </div>
          <#list block.subareaStateViews() as subarea>
            <#assign subareaHeadingText>
              ${subarea.subareaName()}
              <#if subarea.relinquished()>
                <@fdsTag.tag tagClass="govuk-tag--red govuk-!-margin-left-2">Relinquished</@fdsTag.tag>
              </#if>
            </#assign>
            <@fdsSummaryList.summaryListCard
              headingText=subareaHeadingText
              headingSize="h3"
              summaryListId="block-${block?index}-subarea-${subarea?index}"
            >
              <#if subarea.area()??>
                <@fdsSummaryList.summaryListRowNoAction keyText="Area">
                  ${subarea.area()}
                </@fdsSummaryList.summaryListRowNoAction>
              </#if>
              <#list subarea.beneficialInterestViews() as beneficialInterest>
                <@beneficialInterestRow beneficialInterest=beneficialInterest/>
              </#list>
              <#if subarea.subareasMap()??>
                <@fdsSummaryList.summaryListRowNoAction keyText="Map">
                  <@mapSummaryValue.mapValueDisplay mapValues=[subarea.subareasMap()] layout="vertical"/>
                </@fdsSummaryList.summaryListRowNoAction>
              </#if>
            </@fdsSummaryList.summaryListCard>
          </#list>
        </@fdsAccordion.accordionSection>
      </#list>
    </@fdsAccordion.accordion>
  </#if>
  <#list licencePositionChanges?reverse as change>
    <@positionChanges.changeCard
      change=change
      summaryListId="${change.type()}-${change?index}"
      isCarbonStorage=isCarbonStorage
    />
  </#list>
</#macro>

<#macro beneficialInterestRow beneficialInterest>
  <@fdsSummaryList.summaryListRowNoAction
    keyText=beneficialInterest.organisationName()
    rowClass="lms-summary-list__row--value-with-tag"
  >
    <div class="lms-value-with-tag">
      ${percentage.format(beneficialInterest.equity())}
      <@organisationMarkerTag organisation=beneficialInterest/>
    </div>
  </@fdsSummaryList.summaryListRowNoAction>
</#macro>

<#macro nameHistoryTable names caption>
  <table class="govuk-table lms-organisation-table govuk-!-margin-bottom-4">
    <caption class="govuk-table__caption govuk-visually-hidden">${caption}</caption>
    <thead class="govuk-table__head govuk-visually-hidden">
      <tr class="govuk-table__row">
        <th scope="col" class="govuk-table__header">Organisation</th>
        <th scope="col" class="govuk-table__header">Known by this name</th>
      </tr>
    </thead>
    <tbody class="govuk-table__body">
      <#list names as name>
        <tr class="govuk-table__row">
          <td class="govuk-table__cell">${name.name()}</td>
          <td class="govuk-table__cell lms-organisation-table__extra govuk-hint">${name.dateText()}</td>
        </tr>
      </#list>
    </tbody>
  </table>
</#macro>

<#macro organisationMarkerTag organisation>
  <#if organisation.marker()??>
    <@fdsTag.tag tagClass="${organisation.marker().tagClass} lms-tag--single-line">${organisation.marker().label}</@fdsTag.tag>
  </#if>
</#macro>
