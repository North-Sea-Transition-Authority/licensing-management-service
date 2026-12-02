<#-- Mockup copy of lms/licence/scheduleWorkProgrammeApplication/selectWorkProgrammeActivity.ftl listing the bespoke
     milestones on the schedule instead of work programme activities. -->
<#include '../../../layout/layout.ftl'>

<@defaultPage
htmlTitle=pageTitle
pageHeading=""
pageSize=PageSize.TWO_THIRDS_COLUMN
errorSummaryItems=errorSummaryItems>
    <@fdsForm.htmlForm>

        <@fdsRadio.radioGroup
            path="form.selectedBespokeMilestoneId"
            labelText=pageTitle
            fieldsetHeadingSize="h1"
            fieldsetHeadingClass="govuk-fieldset__legend--l">
            <#assign isFirstMilestone=true/>
            <#list bespokeMilestones as milestone>
                <@fdsRadio.radioItem
                    path="form.selectedBespokeMilestoneId"
                    itemMap={milestone.id() : milestone.description()}
                    itemHintText=milestone.category()
                    isFirstItem=isFirstMilestone/>
                <#assign isFirstMilestone=false/>
            </#list>
        </@fdsRadio.radioGroup>

        <@fdsAction.submitButtons
            primaryButtonText="Save and continue"
            secondaryLinkText="Cancel"
            linkSecondaryAction=true
            linkSecondaryActionUrl=springUrl(cancelUrl)/>

    </@fdsForm.htmlForm>
</@defaultPage>
