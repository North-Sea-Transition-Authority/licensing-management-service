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

    <@fdsRadio.radioGroup
      path="form.preEmptionAgreements"
      labelText="Is this application pursuant to pre-emption agreements?"
      hiddenContent=true
    >
      <@fdsRadio.radioYes path="form.preEmptionAgreements">
        <@fdsRadio.radioGroup
          path="form.preEmptionRightsInvokable"
          labelText="Could any party still invoke pre-emption rights?"
          nestingPath="form.preEmptionAgreements"
          hiddenContent=true
        >
          <@fdsRadio.radioYes path="form.preEmptionRightsInvokable">
            <@fdsDateInput.dateInput
              dayPath="form.preEmptionLatestDate.dayInput.inputValue"
              monthPath="form.preEmptionLatestDate.monthInput.inputValue"
              yearPath="form.preEmptionLatestDate.yearInput.inputValue"
              labelText="What is the latest date at which this application could be pre-empted?"
              formId="form-pre-emption-latest-date"
              nestingPath="form.preEmptionRightsInvokable"
            />
          </@fdsRadio.radioYes>
          <@fdsRadio.radioNo path="form.preEmptionRightsInvokable"/>
        </@fdsRadio.radioGroup>
      </@fdsRadio.radioYes>
      <@fdsRadio.radioNo path="form.preEmptionAgreements"/>
    </@fdsRadio.radioGroup>

    <@fdsRadio.radioGroup
      path="form.hasSuspendedWells"
      labelText="Are there any suspended wells on the assignment acreage?"
      hiddenContent=true
    >
      <@fdsRadio.radioYes path="form.hasSuspendedWells">
        <@fdsTextarea.textarea
          path="form.suspendedWells.inputValue"
          labelText="Add all suspended wells"
          nestingPath="form.hasSuspendedWells"
        />
      </@fdsRadio.radioYes>
      <@fdsRadio.radioNo path="form.hasSuspendedWells"/>
    </@fdsRadio.radioGroup>

    <@fdsRadio.radioGroup
      path="form.hasPipelineChanges"
      labelText="Are there any changes to pipelines covered by a Pipeline Works Authorisation (PWA)?"
      hiddenContent=true
    >
      <@fdsRadio.radioYes path="form.hasPipelineChanges">
        <@fdsTextarea.textarea
          path="form.pipelineReferences.inputValue"
          labelText="Provide the relevant PWA references"
          nestingPath="form.hasPipelineChanges"
        />
      </@fdsRadio.radioYes>
      <@fdsRadio.radioNo path="form.hasPipelineChanges"/>
    </@fdsRadio.radioGroup>

    <@fdsRadio.radioGroup
      path="form.thirdPartyApprovalsObtained"
      labelText="Have all third-party approvals been obtained?"
      hiddenContent=true
    >
      <@fdsRadio.radioYes path="form.thirdPartyApprovalsObtained"/>
      <@fdsRadio.radioNo path="form.thirdPartyApprovalsObtained">
        <@fdsTextarea.textarea
          path="form.outstandingApprovals.inputValue"
          labelText="Provide the parties and approvals which are outstanding"
          nestingPath="form.thirdPartyApprovalsObtained"
        />
      </@fdsRadio.radioNo>
    </@fdsRadio.radioGroup>

    <@fdsAction.submitButtons
      primaryButtonText="Save and continue"
      secondaryLinkText="Cancel"
      linkSecondaryAction=true
      linkSecondaryActionUrl=springUrl(backUrl)
    />
  </@fdsForm.htmlForm>
</@defaultPage>
