<#-- Mockup copy of lms/licence/scheduleWorkProgrammeApplication/recordWorkProgrammeAmendmentSummary.ftl and its
     summary card macro, worded for bespoke milestones. -->
<#include '../../../layout/layout.ftl'>

<@defaultPage
htmlTitle=pageTitle
pageHeading=pageTitle
pageSize=PageSize.TWO_THIRDS_COLUMN
errorSummaryItems=errorSummaryItems>
    <@fdsForm.htmlForm>

        <#list decisions as decision>
            <#assign cardActions>
                <@fdsSummaryList.summaryListCardActionList>
                    <@fdsSummaryList.summaryListCardActionItem
                        itemUrl=springUrl(changeUrlPrefix + decision.milestone().id())
                        itemText="Change"
                        itemScreenReaderText=decision.milestone().description()/>
                    <@fdsSummaryList.summaryListCardActionItem
                        itemUrl=springUrl(removeUrl)
                        itemText="Remove"
                        itemScreenReaderText=decision.milestone().description()/>
                </@fdsSummaryList.summaryListCardActionList>
            </#assign>
            <@fdsSummaryList.summaryListCard
                headingText=decision.milestone().description()
                headingSize="h2"
                summaryListId="bespoke-milestone-decision-${decision?index}"
                cardActionsContent=cardActions>

                <@fdsSummaryList.summaryListRowNoAction keyText="Due date">
                    ${decision.milestone().dueDate()}
                </@fdsSummaryList.summaryListRowNoAction>

                <#if decision.hasExtendedDuration()>
                    <@fdsSummaryList.summaryListRowNoAction keyText="Extended by">
                        ${decision.extendedDuration()}
                    </@fdsSummaryList.summaryListRowNoAction>
                </#if>

                <#if decision.hasAmendedDescription()>
                    <@fdsSummaryList.summaryListRowNoAction keyText="Amended milestone description">
                        ${decision.amendedDescription()}
                    </@fdsSummaryList.summaryListRowNoAction>
                </#if>

            </@fdsSummaryList.summaryListCard>
        </#list>

        <@fdsRadio.radioGroup
            path="form.addAnotherOption"
            labelText="Do you want to add another bespoke milestone to the scope of this decision?"
            fieldsetHeadingSize="h2"
            fieldsetHeadingClass="govuk-fieldset__legend--m">
            <#assign isFirstOption=true/>
            <#list summaryOptions as optionKey, optionValue>
                <@fdsRadio.radioItem
                    path="form.addAnotherOption"
                    itemMap={optionKey : optionValue}
                    isFirstItem=isFirstOption/>
                <#assign isFirstOption=false/>
            </#list>
        </@fdsRadio.radioGroup>

        <@fdsAction.submitButtons
            primaryButtonText="Save and continue"
            secondaryLinkText="Cancel"
            linkSecondaryAction=true
            linkSecondaryActionUrl=springUrl(cancelUrl)/>

    </@fdsForm.htmlForm>
</@defaultPage>
