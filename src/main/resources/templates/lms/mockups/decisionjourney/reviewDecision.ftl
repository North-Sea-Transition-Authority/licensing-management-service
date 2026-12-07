<#include '../../layout/layout.ftl'>
<#import '../../summary/_summaryMissingInformationNotificationBanner.ftl' as banner>

<@defaultPage
htmlTitle=pageTitle
caption=pageCaption
pageHeading=pageTitle
pageHeadingClass="govuk-heading-xl"
pageSize=PageSize.FULL_COLUMN
extendContainerWidth=true>

    <#if !isSubmittable>
        <@banner.summaryMissingInformationNotificationBanner/>
    </#if>

    <@fdsForm.htmlForm>

        <h2 class="govuk-heading-l">What is the decision?</h2>
        <@fdsSummaryList.summaryListCard summaryListId="review-decision">
            <@fdsSummaryList.summaryListRowNoAction keyText="Is there a change to a phase/term duration?">
                ${(decisionOptions[state.extensionDecision!""])!"Not answered"}
            </@fdsSummaryList.summaryListRowNoAction>
            <@fdsSummaryList.summaryListRowNoAction keyText="Is there a change to a work programme activity?">
                ${(decisionOptions[state.workProgrammeDecision!""])!"Not answered"}
            </@fdsSummaryList.summaryListRowNoAction>
        </@fdsSummaryList.summaryListCard>

        <#if state.extensionGranted>
            <h2 class="govuk-heading-l">Term and phase durations</h2>
            <@fdsSummaryList.summaryListCard summaryListId="review-extensions" headingText="Term and phase extensions" headingSize="h3">
                <#list state.durationChanges?filter(row -> row.changeType() == "EXTEND") as row>
                    <@fdsSummaryList.summaryListRowNoAction keyText="${row.displayName()} extension duration">
                        ${row.changeDuration()}
                    </@fdsSummaryList.summaryListRowNoAction>
                </#list>
            </@fdsSummaryList.summaryListCard>
            <@fdsSummaryList.summaryListCard summaryListId="review-reductions" headingText="Term and phase reductions" headingSize="h3">
                <#list state.durationChanges?filter(row -> row.changeType() == "REDUCE") as row>
                    <@fdsSummaryList.summaryListRowNoAction keyText="${row.displayName()} reduction duration">
                        ${row.changeDuration()}
                    </@fdsSummaryList.summaryListRowNoAction>
                </#list>
            </@fdsSummaryList.summaryListCard>
        </#if>

        <#if state.workProgrammeGranted>
            <h2 class="govuk-heading-l">Work programme amendment details</h2>
            <#list state.amendments as amendment>
                <@fdsSummaryList.summaryListCard
                    summaryListId="review-amendment-${amendment?index}"
                    headingText=amendment.description()
                    headingSize="h3">
                    <@fdsSummaryList.summaryListRowNoAction keyText="Decision">
                        ${amendment.decision()}
                    </@fdsSummaryList.summaryListRowNoAction>
                    <#if amendment.amendedDuration()?has_content>
                        <@fdsSummaryList.summaryListRowNoAction keyText="Amended duration">
                            ${amendment.amendedDuration()}
                        </@fdsSummaryList.summaryListRowNoAction>
                    </#if>
                    <#if amendment.amendedText()?has_content>
                        <@fdsSummaryList.summaryListRowNoAction keyText="Amended text">
                            ${amendment.amendedText()}
                        </@fdsSummaryList.summaryListRowNoAction>
                    </#if>
                    <#if amendment.licences()?has_content>
                        <@fdsSummaryList.summaryListRowNoAction keyText="Licences">
                            ${amendment.licences()}
                        </@fdsSummaryList.summaryListRowNoAction>
                    </#if>
                </@fdsSummaryList.summaryListCard>
            </#list>
        </#if>

        <#if isSubmittable>
            <@fdsAction.submitButtons
                primaryButtonText="Submit"
                secondaryLinkText="Back to task list"
                linkSecondaryAction=true
                linkSecondaryActionUrl=springUrl("/mockups/decision-journey")/>
        <#else>
            <@fdsAction.link linkText="Back to task list" linkUrl=springUrl("/mockups/decision-journey")/>
        </#if>
    </@fdsForm.htmlForm>

</@defaultPage>
