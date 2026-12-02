<#-- Mockup copy of lms/licence/scheduleWorkProgrammeApplication/recordWorkProgrammeAmendmentDetails.ftl for a bespoke
     milestone. Extending the duration and amending the description are separate checkboxes, so either or both can be
     chosen, each revealing its own mandatory input. -->
<#include '../../../layout/layout.ftl'>
<#import '../../../component/duration/threeFieldDuration.ftl' as duration>

<@defaultPage
htmlTitle=pageTitle
pageHeading=pageTitle
pageSize=PageSize.TWO_THIRDS_COLUMN
errorSummaryItems=errorSummaryItems>
    <@fdsForm.htmlForm>

        <@fdsSummaryList.summaryListCard
            summaryListId="bespoke-milestone-decision-detail"
            headingText=milestone.category()>

            <@fdsSummaryList.summaryListRowNoAction keyText="Description">
                ${milestone.description()}
            </@fdsSummaryList.summaryListRowNoAction>

            <@fdsSummaryList.summaryListRowNoAction keyText="Due date">
                ${milestone.dueDate()}
            </@fdsSummaryList.summaryListRowNoAction>

        </@fdsSummaryList.summaryListCard>

        <@fdsCheckbox.checkboxGroup
            path="form.extendDuration"
            fieldsetHeadingText="What is the decision in relation to this milestone?"
            fieldsetHeadingSize="h2"
            fieldsetHeadingClass="govuk-fieldset__legend--m"
            hintText="Select all that apply"
            hiddenContent=true>

            <@fdsCheckbox.checkboxItem
                path="form.extendDuration"
                labelText="Extend duration">
                <@duration.threeFieldDuration
                    dayPath="form.extendedDuration.days"
                    monthPath="form.extendedDuration.months"
                    yearPath="form.extendedDuration.years"
                    fieldNamePath="form.extendedDuration.fieldName"
                    fieldDisplayTextPath="form.extendedDuration.fieldDisplayText"
                    nestingPath="form.extendDuration"
                    labelText="How long is the milestone to be extended by?"
                    formId="extended-duration"/>
            </@fdsCheckbox.checkboxItem>

            <@fdsCheckbox.checkboxItem
                path="form.amendText"
                labelText="Amend text">
                <@fdsTextarea.textarea
                    path="form.amendedDescription"
                    labelText="Amended milestone description"
                    nestingPath="form.amendText"/>
            </@fdsCheckbox.checkboxItem>

        </@fdsCheckbox.checkboxGroup>

        <@fdsAction.submitButtons
            primaryButtonText="Save and continue"
            secondaryLinkText="Cancel"
            linkSecondaryAction=true
            linkSecondaryActionUrl=springUrl(cancelUrl)/>

    </@fdsForm.htmlForm>
</@defaultPage>
