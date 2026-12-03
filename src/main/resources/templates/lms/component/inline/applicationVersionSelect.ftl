<#include '../../layout/layout.ftl'>
<#import 'inlineInputAction.ftl' as inlineInputAction>

<#macro applicationVersionSelect versionOptions viewVersionUrl currentDetailId>
  <#if versionOptions?size gt 1 || (versionOptions?size == 1 && !versionOptions?keys?seq_contains(currentDetailId))>
    <@fdsForm.htmlForm actionUrl=springUrl(viewVersionUrl)>
      <@inlineInputAction.inlineInputAction>
        <@fdsSelect.select path="versionForm.applicationDetailId" options=versionOptions labelText="Application version"/>
        <@fdsAction.button buttonText="Show version" buttonClass="govuk-button govuk-button--secondary"/>
      </@inlineInputAction.inlineInputAction>
    </@fdsForm.htmlForm>
  </#if>
</#macro>
