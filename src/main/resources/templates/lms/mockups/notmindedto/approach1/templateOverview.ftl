<#-- Mockup copy of lms/document/templateOverview.ftl for the "Not Minded To Letter" template. The section actions are
     only shown to a document template administrator. The inset text is mockup only, to switch between the two views. -->
<#include '../../../layout/layout.ftl'>
<#import '../../../document/sections/_documentSections.ftl' as documentSections>

<@defaultPage
  htmlTitle=templateTitle
  pageHeading=templateTitle
  breadcrumbs=breadcrumbs
  pageSize=PageSize.FULL_WIDTH
  pageHeadingClass="govuk-heading-xl govuk-!-margin-bottom-2"
>
  <@fdsInsetText.insetText>
    Mockup: the wording below is a placeholder until it is confirmed by the NSTA.
    <#if userHasValidPermission>
      Viewing as a document template administrator.
      <a class="govuk-link" href="${springUrl(viewerUrl)}">View as another regulator user</a>
    <#else>
      Viewing as a regulator user who is not a document template administrator.
      <a class="govuk-link" href="${springUrl(administratorUrl)}">View as a document template administrator</a>
    </#if>
  </@fdsInsetText.insetText>

  <@fdsAction.link
    linkText="Preview document"
    linkUrl=springUrl(previewUrl)
    linkClass="govuk-button"
    role=true
    openInNewTab=true
  />

  <@documentSections.documentSections
    userHasValidPermission=userHasValidPermission
    topLevelDocumentSectionSummaryViews=sections
    accordionId=accordionId
    includeRemove=hasMoreThanOneSection
    isTemplate=true
  />
</@defaultPage>
