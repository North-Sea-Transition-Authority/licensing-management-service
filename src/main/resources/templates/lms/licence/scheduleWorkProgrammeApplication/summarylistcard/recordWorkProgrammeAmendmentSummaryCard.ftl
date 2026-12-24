<#include '../../../layout/layout.ftl'>

<#macro recordWorkProgrammeAmendmentCard workProgrammeAmendment summaryListId showActions=true>
  <#if showActions>
    <#assign cardActions>
      <@fdsSummaryList.summaryListCardActionList>
        <@fdsSummaryList.summaryListCardActionItem
          itemUrl=springUrl(workProgrammeAmendment.changeUrl())
          itemText="Change"
          itemScreenReaderText=workProgrammeAmendment.workProgrammeDescription()/>
        <@fdsSummaryList.summaryListCardActionItem
          itemUrl=springUrl(workProgrammeAmendment.removeUrl())
          itemText="Remove"
          itemScreenReaderText=workProgrammeAmendment.workProgrammeDescription()/>
      </@fdsSummaryList.summaryListCardActionList>
    </#assign>
  <#else>
    <#assign cardActions = ""/>
  </#if>
  <#assign headingText>
    ${workProgrammeAmendment.workProgrammeDescription()}
    <#if workProgrammeAmendment.newActivity()>
      <@fdsTag.tag tagClass="govuk-tag--blue govuk-!-margin-left-2">New activity</@fdsTag.tag>
    </#if>
  </#assign>
  <@fdsSummaryList.summaryListCard
    headingText=headingText
    headingSize="h2"
    summaryListId=summaryListId
    cardActionsContent=cardActions>

    <@fdsSummaryList.summaryListRowNoAction keyText="Due date">
      ${workProgrammeAmendment.dueDate()}
    </@fdsSummaryList.summaryListRowNoAction>

    <#if workProgrammeAmendment.decision()?has_content>
      <@fdsSummaryList.summaryListRowNoAction keyText="Decision">
        ${workProgrammeAmendment.decision()}
      </@fdsSummaryList.summaryListRowNoAction>
    </#if>

    <#if workProgrammeAmendment.category()?has_content>
      <@fdsSummaryList.summaryListRowNoAction keyText="Category">
        ${workProgrammeAmendment.category()}
      </@fdsSummaryList.summaryListRowNoAction>
    </#if>

    <#if workProgrammeAmendment.commitment()?has_content>
      <@fdsSummaryList.summaryListRowNoAction keyText="Commitment">
        ${workProgrammeAmendment.commitment()}
      </@fdsSummaryList.summaryListRowNoAction>
    </#if>

    <#if workProgrammeAmendment.comments()?has_content>
      <@fdsSummaryList.summaryListRowNoAction keyText="Comments">
        ${workProgrammeAmendment.comments()}
      </@fdsSummaryList.summaryListRowNoAction>
    </#if>

    <#if workProgrammeAmendment.amendedDuration()?has_content>
      <@fdsSummaryList.summaryListRowNoAction keyText="Amended duration">
        ${workProgrammeAmendment.amendedDuration()}
      </@fdsSummaryList.summaryListRowNoAction>
    </#if>

    <#if workProgrammeAmendment.amendedText()?has_content>
      <@fdsSummaryList.summaryListRowNoAction keyText="Amended text">
        ${workProgrammeAmendment.amendedText()}
      </@fdsSummaryList.summaryListRowNoAction>
    </#if>

  </@fdsSummaryList.summaryListCard>
</#macro>
