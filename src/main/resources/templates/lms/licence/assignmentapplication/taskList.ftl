<#include '../../layout/layout.ftl'>
<#import '../../tasklist/standardTaskList.ftl' as taskList>

<#assign pageTitle = "Licence assignment application" />

<@defaultPage
  htmlTitle=pageTitle
  pageHeading=pageTitle
  pageHeadingClass="govuk-heading-l"
  caption=pageCaption
  captionClass="govuk-caption-l"
  pageSize=PageSize.TWO_THIRDS_COLUMN
>
  <@fdsAction.link
    linkText="Delete draft application"
    linkUrl=springUrl(deleteApplicationUrl)
    linkClass="govuk-button govuk-button--secondary"
    role=true
  />

  <@taskList.standardTaskList taskListSections=taskListSections />
</@defaultPage>
