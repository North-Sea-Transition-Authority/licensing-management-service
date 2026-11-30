<#include '../../../layout/layout.ftl'>

<@defaultPage
htmlTitle=pageTitle
pageHeading=pageTitle
>
  <@fdsForm.htmlForm>
    <@fdsSummaryList.summaryList>
      <#if withdrawingExplorationOperatorName?has_content>
        <@fdsSummaryList.summaryListRowNoAction keyText="Withdrawing exploration operator">
          ${withdrawingExplorationOperatorName}
        </@fdsSummaryList.summaryListRowNoAction>
      </#if>
      <#if joiningExplorationOperatorName?has_content>
        <@fdsSummaryList.summaryListRowNoAction keyText="Joining exploration operator">
          ${joiningExplorationOperatorName}
        </@fdsSummaryList.summaryListRowNoAction>
      </#if>
    </@fdsSummaryList.summaryList>

    <@fdsAction.submitButtons
      primaryButtonText=primaryButton.buttonText()
      primaryButtonClass=primaryButton.buttonClass()
      secondaryLinkText="Cancel"
      linkSecondaryAction=true
      linkSecondaryActionUrl=springUrl(cancelUrl)
    />
  </@fdsForm.htmlForm>
</@defaultPage>
