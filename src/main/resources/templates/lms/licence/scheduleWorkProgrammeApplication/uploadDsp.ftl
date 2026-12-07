<#include '../../layout/layout.ftl'>

<#-- fileUpload rebinds spring status to its own path, so restore the parent radio's binding afterwards -->
<#macro dspFileUpload attributes legend nestingPath>
    <@fdsFieldset.fieldset legendHeading=legend legendHeadingClass="govuk-fieldset__legend--s">
        <@fdsFileUpload.fileUpload
            path=attributes.path()
            allowedExtensions=attributes.allowedExtensions()
            uploadUrl=attributes.uploadUrl()
            downloadUrl=attributes.downloadUrl()
            deleteUrl=attributes.deleteUrl()
            existingFiles=attributes.existingFiles()
            maxAllowedSize=attributes.maxAllowedSize()/>
    </@fdsFieldset.fieldset>
    <@spring.bind nestingPath/>
</#macro>

<@defaultPage
htmlTitle=pageTitle
pageHeading=pageTitle
caption=caption
pageSize=PageSize.TWO_THIRDS_COLUMN
errorSummaryItems=errorSummaryItems
backLinkUrl=springUrl(backUrl)>
    <#if decisionInProgress>
        <@fdsWarning.warning>
            A decision is already being recorded for this application. Changes you make to the DSP will need to be reflected in that decision.
        </@fdsWarning.warning>
    </#if>

    <#if currentDsp??>
        <h2 class="govuk-heading-m">Current DSP</h2>
        <@fdsSummaryList.summaryList>
            <@fdsSummaryList.summaryListRowNoAction keyText="Decision date">
                ${currentDsp.decisionDate()}
            </@fdsSummaryList.summaryListRowNoAction>
            <@fdsSummaryList.summaryListRowNoAction keyText="Final Decision Support Paper">
                <#list currentDsp.files() as file>
                    <div class="govuk-!-margin-bottom-2">
                        <div><a class="govuk-link" href="${springUrl(file.downloadUrl())}">${file.name()}</a></div>
                        <#if file.description()?has_content>
                            <div class="govuk-body-s govuk-!-margin-bottom-0">${file.description()}</div>
                        </#if>
                    </div>
                </#list>
            </@fdsSummaryList.summaryListRowNoAction>
            <@fdsSummaryList.summaryListRowNoAction keyText="Uploaded by">
                ${currentDsp.uploadedBy()!""}
            </@fdsSummaryList.summaryListRowNoAction>
            <#if currentDsp.addendums()?has_content>
                <@fdsSummaryList.summaryListRowNoAction keyText="DSP addendums">
                    <#list currentDsp.addendums() as addendum>
                        <div class="govuk-!-margin-bottom-2">
                            <#list addendum.files() as file>
                                <div><a class="govuk-link" href="${springUrl(file.downloadUrl())}">${file.name()}</a></div>
                                <#if file.description()?has_content>
                                    <div class="govuk-body-s govuk-!-margin-bottom-0">${file.description()}</div>
                                </#if>
                            </#list>
                            <div class="govuk-body-s govuk-!-margin-bottom-0">${addendum.uploadedBy()}</div>
                            <div class="govuk-body-s govuk-!-margin-bottom-0">${addendum.uploadedAt()}</div>
                        </div>
                    </#list>
                </@fdsSummaryList.summaryListRowNoAction>
            </#if>
        </@fdsSummaryList.summaryList>

        <@fdsForm.htmlForm>
            <@fdsRadio.radioGroup
                path="form.dspAction"
                labelText="What do you want to do?"
                hiddenContent=true
                fieldsetHeadingSize="h2"
                fieldsetHeadingClass="govuk-fieldset__legend--m">
                <#assign firstItem=true/>
                <#list dspActionOptions as key, value>
                    <#list value as displayName, hintText>
                        <@fdsRadio.radioItem
                            path="form.dspAction"
                            itemMap={key : displayName}
                            itemHintText=hintText
                            isFirstItem=firstItem>
                            <#if key == "CORRECT" && currentDsp.addendums()?has_content>
                                <@fdsRadio.radioGroup
                                    path="form.replaceTarget"
                                    labelText="Which document do you want to replace?"
                                    hiddenContent=true
                                    nestingPath="form.dspAction"
                                    fieldsetHeadingSize="h3"
                                    fieldsetHeadingClass="govuk-fieldset__legend--s">
                                    <@fdsRadio.radioItem
                                        path="form.replaceTarget"
                                        itemMap={"FINAL_DSP": "Final DSP"}
                                        itemHintText=currentDsp.files()[0].name()
                                        isFirstItem=true>
                                        <@dspFileUpload attributes=fileUploadAttributes legend="Upload the corrected DSP" nestingPath="form.replaceTarget"/>
                                    </@fdsRadio.radioItem>
                                    <#list currentDsp.addendums() as addendum>
                                        <@fdsRadio.radioItem
                                            path="form.replaceTarget"
                                            itemMap={"${addendum.id()}": "DSP addendum " + (addendum?index + 1)}
                                            itemHintText=addendum.fileNames()>
                                            <@dspFileUpload attributes=correctedAddendumUploads[addendum?index] legend="Upload the corrected DSP addendum" nestingPath="form.replaceTarget"/>
                                        </@fdsRadio.radioItem>
                                    </#list>
                                </@fdsRadio.radioGroup>
                                <@spring.bind "form.dspAction"/>
                            <#elseif key == "CORRECT">
                                <@dspFileUpload attributes=fileUploadAttributes legend="Upload the corrected DSP" nestingPath="form.dspAction"/>
                            <#else>
                                <@dspFileUpload attributes=addendumUploadAttributes legend="Upload the DSP addendum" nestingPath="form.dspAction"/>
                            </#if>
                            <#assign firstItem=false/>
                        </@fdsRadio.radioItem>
                    </#list>
                </#list>
            </@fdsRadio.radioGroup>

            <@fdsAction.submitButtons primaryButtonText="Save and continue" secondaryLinkText="Cancel" linkSecondaryAction=true linkSecondaryActionUrl=springUrl(backUrl)/>
        </@fdsForm.htmlForm>
    <#else>
    <@fdsForm.htmlForm>

        <@fdsDateInput.dateInput
            dayPath="form.decisionDate.dayInput.inputValue"
            monthPath="form.decisionDate.monthInput.inputValue"
            yearPath="form.decisionDate.yearInput.inputValue"
            labelText="Decision date"
            formId="form-decision-date"
        />

        <@fdsFieldset.fieldset
        legendHeading="Upload Final Decision Support Paper"
        legendHeadingClass="govuk-heading-m">
            <@fdsFileUpload.fileUpload
            path=fileUploadAttributes.path()
            allowedExtensions=fileUploadAttributes.allowedExtensions()
            uploadUrl=fileUploadAttributes.uploadUrl()
            downloadUrl=fileUploadAttributes.downloadUrl()
            deleteUrl=fileUploadAttributes.deleteUrl()
            existingFiles=fileUploadAttributes.existingFiles()
            maxAllowedSize=fileUploadAttributes.maxAllowedSize()/>
        </@fdsFieldset.fieldset>

        <@fdsAction.submitButtons primaryButtonText="Save and continue" secondaryLinkText="Cancel" linkSecondaryAction=true linkSecondaryActionUrl=springUrl(backUrl)/>

    </@fdsForm.htmlForm>
    </#if>
</@defaultPage>
