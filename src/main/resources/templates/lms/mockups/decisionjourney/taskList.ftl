<#include '../../layout/layout.ftl'>
<#import '../../summary/_summaryDetails.ftl' as summaryDetails>

<@defaultPage htmlTitle=pageTitle pageHeading="" pageSize=PageSize.TWO_THIRDS_COLUMN>

    <h1 class="govuk-heading-xl govuk-!-margin-0">SWP/2026/0042</h1>
    <span class="govuk-caption-l">Schedule work programme application</span>
    <@fdsResultList.resultListDataItem>
        <@fdsDataItems.dataValues key="Submitted by" value="Jane Smith"/>
        <@fdsDataItems.dataValues key="Submission date" value="12 October 2026"/>
        <@fdsDataItems.dataValues key="Steward" value="Alex Jones"/>
    </@fdsResultList.resultListDataItem>

    <p class="govuk-body">
        <@fdsAction.link
            linkText="View the full application (opens in a new tab)"
            linkUrl="#"
            openInNewTab=true/>
    </p>

    <@summaryDetails.summaryDetails summaryItem=summaryItem/>

    <@fdsTaskList.taskList>
        <@fdsTaskList.taskListSection
        sectionNumber="1"
        sectionHeadingText="Record of decision">
            <@fdsTaskList.taskListItem
                itemText="What is the decision?"
                itemUrl=springUrl("/mockups/decision-journey/record-decision")
                completed=state.decisionAnswered
                useNotCompletedLabels=true />
            <#if state.extensionGranted>
                <@fdsTaskList.taskListItem
                    itemText="Term and phase durations"
                    itemUrl=springUrl("/mockups/duration-changes")
                    completed=state.durationChangesComplete
                    useNotCompletedLabels=true />
            </#if>
            <#if state.workProgrammeGranted>
                <@fdsTaskList.taskListItem
                    itemText="Work programme amendment details"
                    itemUrl=springUrl("/mockups/work-programme-amendment")
                    completed=state.amendmentsComplete
                    useNotCompletedLabels=true />
            </#if>
        </@fdsTaskList.taskListSection>
        <@fdsTaskList.taskListSection
        sectionNumber="2"
        sectionHeadingText="Review">
            <@fdsTaskList.taskListItem
                itemText="Review record of decision"
                itemUrl=springUrl("/mockups/decision-journey/review")
                showTag=false />
        </@fdsTaskList.taskListSection>
    </@fdsTaskList.taskList>

    <p class="govuk-body">
        <@fdsAction.link linkText="Restart mockup" linkUrl=springUrl("/mockups/decision-journey/start")/>
    </p>

</@defaultPage>
