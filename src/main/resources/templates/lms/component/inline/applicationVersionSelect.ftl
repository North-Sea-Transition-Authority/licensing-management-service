<#include '../../layout/layout.ftl'>
<#import 'inlineInputAction.ftl' as inlineInputAction>

<#macro applicationVersionSelect versionOptions viewVersionUrl currentDetailId canDiffWithPrevious=false>
  <#local showVersionSelect = versionOptions?size gt 1 || (versionOptions?size == 1 && !versionOptions?keys?seq_contains(currentDetailId))>
  <#if showVersionSelect || canDiffWithPrevious>
    <@fdsForm.htmlForm actionUrl=springUrl(viewVersionUrl)>
      <@inlineInputAction.inlineInputAction>
        <#if showVersionSelect>
          <@fdsSelect.select path="versionForm.applicationDetailId" options=versionOptions labelText="Application version"/>
        </#if>

        <@fdsAction.button buttonText="Show version" buttonClass="govuk-button govuk-button--secondary"/>
      </@inlineInputAction.inlineInputAction>
      <#if canDiffWithPrevious>
        <@fdsCheckbox.checkbox path="versionForm.compareWithPrevious" labelText="Show differences from previous version" smallCheckboxes=true/>
      </#if>
    </@fdsForm.htmlForm>
  </#if>
</#macro>
