<#include '../../layout/layout.ftl'>

<@defaultPage
htmlTitle=pageTitle
pageHeading=""
pageSize=PageSize.TWO_THIRDS_COLUMN>
    <@fdsForm.htmlForm>

        <#if !workProgrammeActivityViews?has_content>
            <@fdsInsetText.insetText>
                A decision has been recorded against every work programme activity on this licence schedule.
            </@fdsInsetText.insetText>
        </#if>

        <@fdsRadio.radioGroup
            path="form.workProgrammeActivityId"
            labelText=pageTitle
            fieldsetHeadingSize="h1"
            fieldsetHeadingClass="govuk-fieldset__legend--l">
            <#assign isFirstActivity=true/>
            <#list workProgrammeActivityViews as view>
                <@fdsRadio.radioItem
                    path="form.workProgrammeActivityId"
                    itemMap={view.id() : view.description()}
                    itemHintText=view.category()
                    isFirstItem=isFirstActivity/>
                <#assign isFirstActivity=false/>
            </#list>

            <@fdsRadio.radioItem
                path="form.workProgrammeActivityId"
                itemMap={"NEW" : "Add a new work programme activity"}
                isFirstItem=isFirstActivity/>
        </@fdsRadio.radioGroup>

        <@fdsAction.submitButtons
            primaryButtonText="Save and continue"
            secondaryLinkText="Cancel"
            linkSecondaryAction=true
            linkSecondaryActionUrl=springUrl(cancelUrl)/>

    </@fdsForm.htmlForm>
</@defaultPage>
