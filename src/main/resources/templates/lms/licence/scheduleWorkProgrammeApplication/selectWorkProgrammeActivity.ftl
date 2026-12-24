<#include '../../layout/layout.ftl'>

<@defaultPage
htmlTitle=pageTitle
pageHeading=""
pageSize=PageSize.TWO_THIRDS_COLUMN
errorSummaryItems=errorSummaryItems
breadcrumbs=breadcrumbs>
    <@fdsForm.htmlForm>

        <#if !workProgrammeActivityViews?has_content>
            <@fdsInsetText.insetText>
                <#if allActivitiesActioned>
                    A decision has been recorded against every work programme activity on this licence schedule.
                <#else>
                    There are no work programme activities on this licence schedule to record a decision against.
                </#if>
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
                itemMap={newActivityOption : "Add a new work programme activity"}
                isFirstItem=isFirstActivity/>
        </@fdsRadio.radioGroup>

        <@fdsAction.submitButtons
            primaryButtonText="Save and continue"
            secondaryLinkText="Cancel"
            linkSecondaryAction=true
            linkSecondaryActionUrl=springUrl(cancelUrl)/>

    </@fdsForm.htmlForm>
</@defaultPage>
