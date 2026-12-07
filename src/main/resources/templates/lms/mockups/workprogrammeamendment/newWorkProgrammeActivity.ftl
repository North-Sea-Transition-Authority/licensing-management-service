<#include '../../layout/layout.ftl'>
<#import '../../component/duration/threeFieldDuration.ftl' as duration>

<#assign pageTitle = "Work programme activity" />

<@defaultPage
htmlTitle=pageTitle
pageHeading=pageTitle
pageSize=PageSize.TWO_THIRDS_COLUMN
>
    <@fdsForm.htmlForm>

        <@fdsRadio.radioGroup
            path="form.workProgrammeActivityCategory"
            labelText="Category"
            hiddenContent=true
        >
            <#assign firstItem=true/>
            <#list categoryRadioOptions as key, value>
                <@fdsRadio.radioItem path="form.workProgrammeActivityCategory" itemMap={key : value} isFirstItem=firstItem>
                    <#if key = "OTHER_ACTIVITY">
                        <@fdsTextInput.textInput
                            path="form.otherCategoryName"
                            labelText="Other category"
                            nestingPath="form.workProgrammeActivityCategory"
                        />
                    </#if>
                </@fdsRadio.radioItem>
                <#assign firstItem=false/>
            </#list>
        </@fdsRadio.radioGroup>

        <@fdsTextarea.textarea
            path="form.description"
            labelText="Description"
        />

        <@fdsRadio.radio
            path="form.workProgrammeActivityCommitment"
            radioItems=commitmentRadioOptions
            labelText="Commitment"
        />

        <@fdsRadio.radioGroup path="form.workProgrammeActivityDateOption" labelText="By when must this work programme activity be completed?" hiddenContent=true>
            <#assign firstItem=true/>
            <#list activityDateRadioOptions as key, value>
                <@fdsRadio.radioItem path="form.workProgrammeActivityDateOption" itemMap={key : value} isFirstItem=firstItem>
                    <#if key = "WITHIN_A_TERM">
                        <@fdsSelect.select
                            path="form.licenceScheduleTermId"
                            options=termOptions
                            labelText="Term work programme activity must be completed within"
                            nestingPath="form.workProgrammeActivityDateOption"
                        />
                    </#if>

                    <#if key = "WITHIN_A_PHASE">
                        <@fdsSelect.select
                            path="form.licenceSchedulePhaseId"
                            options=phaseOptions
                            labelText="Phase work programme activity must be completed within"
                            nestingPath="form.workProgrammeActivityDateOption"
                        />
                    </#if>

                    <#if key = "RELATIVE_DATE">
                        <@fdsSelect.select
                            path="form.relativeEventId"
                            options=relativeOptions
                            labelText="What is the due date relative to?"
                            nestingPath="form.workProgrammeActivityDateOption"
                        />

                        <@duration.threeFieldDuration
                            dayPath="form.relativeDuration.days"
                            monthPath="form.relativeDuration.months"
                            yearPath="form.relativeDuration.years"
                            fieldNamePath="form.relativeDuration.fieldName"
                            fieldDisplayTextPath="form.relativeDuration.fieldDisplayText"
                            labelText="The relative period by which the activity must be completed"
                            formId="activity-relative-duration"
                            nestingPath="form.workProgrammeActivityDateOption"
                        />
                    </#if>
                </@fdsRadio.radioItem>
                <#assign firstItem=false/>
            </#list>
        </@fdsRadio.radioGroup>

        <@fdsTextarea.textarea
            path="form.comments"
            labelText="Comments"
            optionalLabel=true
        />

        <@fdsAction.submitButtons primaryButtonText="Save and complete" secondaryLinkText="Cancel" linkSecondaryAction=true linkSecondaryActionUrl=springUrl(cancelUrl)/>

    </@fdsForm.htmlForm>
</@defaultPage>