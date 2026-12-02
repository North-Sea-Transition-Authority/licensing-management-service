<#-- Mockup copy of lms/licence/application/documents/addOrEditLetterSection.ftl, for writing the reasons into the not
     minded to letter. -->
<#include '../../../layout/layout.ftl'>
<#import '../../../macros/document/_editDocumentSectionForm.ftl' as editDocumentSectionForm>

<@defaultPage
  htmlTitle=pageTitle
  pageHeading=pageTitle
  pageSize=PageSize.FULL_WIDTH
  errorSummaryItems=errorSummaryItems
  breadcrumbs=breadcrumbs
>
  <@fdsForm.htmlForm>
    <@editDocumentSectionForm.editDocumentSectionForm form=form mailMergeFieldViews=mailMergeFieldViews/>

    <@fdsAction.submitButtons
      primaryButtonText="Save"
      secondaryLinkText="Cancel"
      linkSecondaryAction=true
      linkSecondaryActionUrl=springUrl(cancelUrl)
    />
  </@fdsForm.htmlForm>
</@defaultPage>
