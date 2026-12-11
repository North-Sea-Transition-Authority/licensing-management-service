<#include '../../layout/layout.ftl'>
<#assign pageTitle = form.transferringToNewOrganisation?then("Transfer equity to a new organisation", pageTitle)/>

<@defaultPage
  htmlTitle=pageTitle
  pageHeading=pageTitle
  caption=pageCaption
  backLinkUrl=springUrl(backLinkUrl)
>
    <@fdsForm.htmlForm>

        <@fdsSelect.select
        path="form.transferFrom"
        options=licenseeOptions
        labelText="Organisation equity is being transferred from"
        />

        <#if form.transferringToNewOrganisation>
            <@fdsSearchSelector.searchSelectorRest
            path="form.newOrganisationTransferTo"
            restUrl=springUrl(newOrganisationSearchUrl)
            preselectedItems=preselectedNewOrganisationTransferTo
            labelText="Organisation equity is being transferred to"
            />
        <#else>
            <@fdsSearchSelector.searchSelectorEnhanced
            path="form.transferTo"
            options=transferToOptions
            labelText="Organisation equity is being transferred to"
            />
            <p class="govuk-body">
                <@fdsAction.link linkText="Transfer to a new organisation" linkUrl=springUrl(transferToNewOrganisationUrl)/>
            </p>
        </#if>

        <@fdsTextInput.textInput
        path="form.equity.inputValue"
        labelText="Equity amount"
        suffix="%"
        inputClass="govuk-!-width-one-third"
        />

        <@fdsAction.submitButtons
        primaryButtonText="Add transfer"
        secondaryLinkText="Cancel"
        linkSecondaryAction=true
        linkSecondaryActionUrl=springUrl(backLinkUrl)
        />
    </@fdsForm.htmlForm>
</@defaultPage>