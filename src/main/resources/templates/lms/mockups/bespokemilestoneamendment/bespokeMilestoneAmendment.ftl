<#-- Mockup copy of lms/licence/scheduleWorkProgrammeApplication/scheduleWorkProgrammeAmendment.ftl for a bespoke
     milestone. A milestone linked to a relative date asks about an extension and a content amendment; otherwise only the
     requested amendments are asked for. -->
<#include '../../layout/layout.ftl'>
<#import '../../component/duration/threeFieldDuration.ftl' as duration>

<@defaultPage htmlTitle=pageTitle pageHeading=pageTitle pageSize=PageSize.TWO_THIRDS_COLUMN errorSummaryItems=errorSummaryItems>

    <@fdsForm.htmlForm>

        <@fdsSummaryList.summaryListCard headingText=milestone.category() summaryListId="bespoke-milestone-amendment-detail">

            <@fdsSummaryList.summaryListRowNoAction keyText="Description">
                ${milestone.description()}
            </@fdsSummaryList.summaryListRowNoAction>

            <@fdsSummaryList.summaryListRowNoAction keyText="Due date">
                ${milestone.dueDate()}
            </@fdsSummaryList.summaryListRowNoAction>

        </@fdsSummaryList.summaryListCard>

        <#if isLinkedRelativeDate>
            <@fdsRadio.radioGroup
                path="form.durationExtensionRequired"
                labelText="Are you requesting an extension to the milestone completion date?"
                hiddenContent=true
            >
                <@fdsRadio.radioYes path="form.durationExtensionRequired">
                    <@duration.threeFieldDuration
                    dayPath="form.milestoneExtensionDuration.days"
                    monthPath="form.milestoneExtensionDuration.months"
                    yearPath="form.milestoneExtensionDuration.years"
                    fieldNamePath="form.milestoneExtensionDuration.fieldName"
                    fieldDisplayTextPath="form.milestoneExtensionDuration.fieldDisplayText"
                    nestingPath="form.durationExtensionRequired"
                    labelText="How long would you like to request the completion date to be extended by?"
                    formId="milestone-amendment-duration"/>
                </@fdsRadio.radioYes>

                <@fdsRadio.radioNo path="form.durationExtensionRequired"/>

            </@fdsRadio.radioGroup>
            <@fdsRadio.radioGroup
                path="form.additionalInfoRequired"
                labelText="Are you requesting an amendment to the milestone content?"
                hiddenContent=true
            >
                <@fdsRadio.radioYes path="form.additionalInfoRequired">
                    <@fdsTextarea.textarea
                        path="form.milestoneAmendmentInformation"
                        nestingPath="form.additionalInfoRequired"
                        labelText="What amendments would you like to request?"
                    />
                </@fdsRadio.radioYes>

                <@fdsRadio.radioNo path="form.additionalInfoRequired"/>
            </@fdsRadio.radioGroup>
        <#else>
            <@fdsTextarea.textarea
                path="form.milestoneAmendmentInformation"
                labelText="What amendments would you like to request?"
            />
        </#if>

      <br>

        <@fdsAction.submitButtons
        primaryButtonText="Save and complete"
        secondaryLinkText="Cancel"
        linkSecondaryAction=true
        linkSecondaryActionUrl=springUrl(cancelUrl)/>
    </@fdsForm.htmlForm>

</@defaultPage>
