<#-- Mockup copy of lms/licence/scheduleWorkProgrammeApplication/scheduleWorkProgrammeAmendmentSummary.ftl and its
     summary card macro, worded for bespoke milestones. -->
<#include '../../layout/layout.ftl'>

<@defaultPage htmlTitle=pageTitle pageHeading=pageTitle pageSize=PageSize.TWO_THIRDS_COLUMN errorSummaryItems=errorSummaryItems>

    <@fdsForm.htmlForm>
        <#list amendments as amendment>
            <#assign cardActions>
                <@fdsSummaryList.summaryListCardActionList>
                    <@fdsSummaryList.summaryListCardActionItem itemUrl=springUrl(changeUrlPrefix + amendment.milestone().id()) itemText="Change" itemScreenReaderText="Change bespoke milestone amendment"/>
                    <@fdsSummaryList.summaryListCardActionItem itemUrl=springUrl(removeUrl) itemText="Remove" itemScreenReaderText="Remove bespoke milestone amendment"/>
                </@fdsSummaryList.summaryListCardActionList>
            </#assign>
            <@fdsSummaryList.summaryListCard
                headingText=amendment.milestone().category()
                summaryListId="bespoke-milestone-amendment-${amendment.milestone().id()}"
                cardActionsContent=cardActions>
                <#if amendment.milestone().linkedToRelativeDate()>
                    <@fdsSummaryList.summaryListRowNoAction keyText="Completion date change requested">
                        ${amendment.completionDateChangeRequestedDisplay()}
                    </@fdsSummaryList.summaryListRowNoAction>
                    <#if amendment.hasRequestedExtension()>
                        <@fdsSummaryList.summaryListRowNoAction keyText="Requested extension to completion date">
                            ${amendment.requestedExtension()}
                        </@fdsSummaryList.summaryListRowNoAction>
                    </#if>
                    <@fdsSummaryList.summaryListRowNoAction keyText="Milestone content change requested">
                        ${amendment.contentChangeRequestedDisplay()}
                    </@fdsSummaryList.summaryListRowNoAction>
                </#if>
                <#if amendment.hasRequestedChangeToContent()>
                    <@fdsSummaryList.summaryListRowNoAction keyText="Requested change to content">
                        ${amendment.requestedChangeToContent()}
                    </@fdsSummaryList.summaryListRowNoAction>
                </#if>
            </@fdsSummaryList.summaryListCard>
        </#list>

        <@fdsRadio.radioGroup
        path="form.addAnotherOption"
        fieldsetHeadingClass="govuk-fieldset__legend--l"
        labelText="Do you want to add another bespoke milestone amendment to this application?"
        hiddenContent=true>
            <#assign firstItem=true/>
            <#list addAnotherOptions as key, value>
                <@fdsRadio.radioItem path="form.addAnotherOption" itemMap={key : value} isFirstItem=firstItem/>
                <#assign firstItem=false/>
            </#list>
        </@fdsRadio.radioGroup>

        <@fdsAction.button buttonText="Save and continue"/>
    </@fdsForm.htmlForm>
</@defaultPage>
