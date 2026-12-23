<#include '../../layout/layout.ftl'>
<#import '../../summary/_summarySections.ftl' as sectionSummary>

<#assign pageTitle = "Check your answers before submitting your application" />

<@defaultPage
  htmlTitle=pageTitle
  pageHeading=pageTitle
  pageHeadingClass="govuk-heading-l"
  caption=pageCaption
  captionClass="govuk-caption-l"
  pageSize=PageSize.TWO_THIRDS_COLUMN
>
  <@sectionSummary.summarySections summarySections=summarySections accordionId="assignment-application"/>

  <@fdsAction.link linkText="Back to task list" linkUrl=springUrl(taskListUrl)/>
</@defaultPage>
