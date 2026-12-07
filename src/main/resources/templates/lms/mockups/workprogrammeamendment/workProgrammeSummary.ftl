<#include '../../layout/layout.ftl'>

<@defaultPage
htmlTitle=pageTitle
pageHeading=pageTitle
pageSize=PageSize.TWO_THIRDS_COLUMN>
    <@fdsForm.htmlForm>

        <#list workProgrammeAmendments as workProgrammeAmendment>
            <#assign newActivityTag>
                <ul class="govuk-summary-card__actions">
                    <li class="govuk-summary-card__action">
                        <strong class="govuk-tag govuk-tag--blue">New WP Activity</strong>
                    </li>
                </ul>
            </#assign>
            <@fdsSummaryList.summaryListCard
                headingText=workProgrammeAmendment.description()
                headingSize="h2"
                cardActionsContent=(workProgrammeAmendment.decision() == "New work programme activity")?then(newActivityTag, "")
                summaryListId="work-programme-amendment-${workProgrammeAmendment?index}">

                <@fdsSummaryList.summaryListRowNoAction keyText="Decision">
                    ${workProgrammeAmendment.decision()}
                </@fdsSummaryList.summaryListRowNoAction>

                <#if workProgrammeAmendment.dueDate()?has_content>
                <@fdsSummaryList.summaryListRowNoAction keyText="Due date">
                    ${workProgrammeAmendment.dueDate()}
                </@fdsSummaryList.summaryListRowNoAction>
                </#if>

                <#if workProgrammeAmendment.category()?has_content>
                    <@fdsSummaryList.summaryListRowNoAction keyText="Category">
                        ${workProgrammeAmendment.category()}
                    </@fdsSummaryList.summaryListRowNoAction>
                </#if>

                <#if workProgrammeAmendment.commitment()?has_content>
                    <@fdsSummaryList.summaryListRowNoAction keyText="Commitment">
                        ${workProgrammeAmendment.commitment()}
                    </@fdsSummaryList.summaryListRowNoAction>
                </#if>

                <#if workProgrammeAmendment.comments()?has_content>
                    <@fdsSummaryList.summaryListRowNoAction keyText="Comments">
                        ${workProgrammeAmendment.comments()}
                    </@fdsSummaryList.summaryListRowNoAction>
                </#if>

                <#if workProgrammeAmendment.amendedDuration()?has_content>
                    <@fdsSummaryList.summaryListRowNoAction keyText="Amended duration">
                        ${workProgrammeAmendment.amendedDuration()}
                    </@fdsSummaryList.summaryListRowNoAction>
                </#if>

                <#if workProgrammeAmendment.amendedText()?has_content>
                    <@fdsSummaryList.summaryListRowNoAction keyText="Amended text">
                        ${workProgrammeAmendment.amendedText()}
                    </@fdsSummaryList.summaryListRowNoAction>
                </#if>

            </@fdsSummaryList.summaryListCard>
        </#list>

        <@fdsRadio.radioGroup
            path="form.recordWorkProgrammeAmendmentSummaryOptions"
            labelText="Do you want to add another work programme activity to the scope of this decision?"
            fieldsetHeadingSize="h2"
            fieldsetHeadingClass="govuk-fieldset__legend--m">
            <#assign isFirstOption=true/>
            <#list summaryOptions as optionKey, optionValue>
                <@fdsRadio.radioItem
                    path="form.recordWorkProgrammeAmendmentSummaryOptions"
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
