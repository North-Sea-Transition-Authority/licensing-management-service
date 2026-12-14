<#include '../../../../layout/layout.ftl'>

<@defaultPage
  htmlTitle="Assignment details"
  pageHeadingClass="govuk-heading-l"
  caption=pageCaption
  captionClass="govuk-caption-l"
  backLinkUrl=springUrl(backUrl)
>
  <@fdsForm.htmlForm>
    <@fdsTextarea.textarea
      path="form.retainedInterest.inputValue"
      labelText="Retained interest"
    />

    <@fdsRadio.radioGroup
      path="form.masterDeedUsed"
      labelText="Has a master deed been used?"
      hiddenContent=true
    >
      <@fdsRadio.radioYes path="form.masterDeedUsed"/>
      <@fdsRadio.radioNo path="form.masterDeedUsed">
        <#if counterpartyDeedApplies>
          <@fdsRadio.radioGroup
            path="form.counterpartyDeed"
            labelText="Has a counterparty deed been used?"
            nestingPath="form.masterDeedUsed"
          >
            <@fdsRadio.radioYes path="form.counterpartyDeed"/>
            <@fdsRadio.radioNo path="form.counterpartyDeed"/>
          </@fdsRadio.radioGroup>
        </#if>
      </@fdsRadio.radioNo>
    </@fdsRadio.radioGroup>

    <@fdsTextarea.textarea
      path="form.controllingInterestVotingArrangements.inputValue"
      labelText="Controlling interest voting arrangements"
    />

    <@fdsTextarea.textarea
      path="form.bareBeneficiaries.inputValue"
      labelText="Bare beneficiaries"
    />

    <@fdsAction.submitButtons
      primaryButtonText="Save and continue"
      secondaryLinkText="Cancel"
      linkSecondaryAction=true
      linkSecondaryActionUrl=springUrl(backUrl)
    />
  </@fdsForm.htmlForm>
</@defaultPage>
