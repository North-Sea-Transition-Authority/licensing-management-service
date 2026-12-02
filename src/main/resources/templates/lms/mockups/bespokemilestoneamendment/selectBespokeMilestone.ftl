<#-- Mockup copy of lms/licence/scheduleWorkProgrammeApplication/selectScheduleWorkProgrammeToAmend.ftl listing the
     bespoke milestones on the schedule instead of work programme activities. -->
<#include '../../layout/layout.ftl'>

<@defaultPage htmlTitle=pageTitle pageHeading="" pageSize=PageSize.TWO_THIRDS_COLUMN errorSummaryItems=errorSummaryItems>

    <@fdsForm.htmlForm>
        <@fdsRadio.radioGroup path="form.selectedBespokeMilestoneId" labelText=pageTitle hiddenContent=false fieldsetHeadingSize="h1"
        fieldsetHeadingClass="govuk-fieldset__legend--l"
        noFieldsetHeadingSize="--l">
            <#assign firstItem=true/>
            <#list bespokeMilestones as milestone>
                <@fdsRadio.radioItem
                path="form.selectedBespokeMilestoneId"
                itemMap={milestone.id() : milestone.categoryWithDueDate()}
                itemHintText=milestone.description()
                isFirstItem=firstItem>
                </@fdsRadio.radioItem>
                <#assign firstItem=false/>
            </#list>
        </@fdsRadio.radioGroup>
      <br>
        <@fdsAction.submitButtons primaryButtonText="Save and continue" secondaryLinkText="Cancel" linkSecondaryAction=true linkSecondaryActionUrl=springUrl(cancelUrl)/>
    </@fdsForm.htmlForm>

</@defaultPage>
