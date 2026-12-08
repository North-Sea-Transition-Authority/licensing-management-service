<#include '../../layout/layout.ftl'>
<#include '_mockupNav.ftl'>

<@defaultPage
  htmlTitle=pageTitle
  pageHeading=pageTitle
  caption=caption
  pageSize=PageSize.TWO_THIRDS_COLUMN
  breadcrumbs=breadcrumbs>
  <@mockupNavigation/>

  <p class="govuk-body">Each licensee uploads a scan and posts 2 signed hardcopies at the same time. Check each scan and record the hardcopies when they arrive.</p>

  <@fdsSummaryList.summaryList>
    <#list rows as row>
      <@fdsSummaryList.summaryListRowNoAction keyText=row.licensee()>
        <strong>Signed deed:</strong> ${row.scanStatus()}
        <#if row.scanActionUrl()??>
          <br/><a class="govuk-link" href="${springUrl(row.scanActionUrl())}">Check signed deed</a>
        </#if>
        <br/><strong>Hardcopies:</strong> ${row.hardcopyStatus()}
        <#if row.hardcopyActionUrl()??>
          <br/><a class="govuk-link" href="${springUrl(row.hardcopyActionUrl())}">Record hardcopies</a>
        </#if>
      </@fdsSummaryList.summaryListRowNoAction>
    </#list>
  </@fdsSummaryList.summaryList>

  <@fdsAction.link linkText="Back to the application" linkUrl=springUrl(backUrl)/>
</@defaultPage>
