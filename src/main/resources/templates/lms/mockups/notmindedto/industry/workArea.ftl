<#-- Cut-down mockup copy of lms/workarea/workArea.ftl showing only the industry user's application, without the
     filters and tabs. While a response to the not minded to letter is outstanding, the application is tagged and
     links to its "Requests and notifications" tab. -->
<#include '../../../layout/layout.ftl'>
<#import '../../../search/search.ftl' as search>

<@defaultPage
  htmlTitle=pageTitle
  pageHeading=pageTitle
  pageSize=PageSize.FULL_COLUMN
  extendContainerWidth=true
>
  <@fdsInsetText.insetText>
    Mockup (${approachName}): the industry work area, cut down to the application that has been sent a not minded to
    letter.
  </@fdsInsetText.insetText>

  <@search.searchResultList searchResults=workAreaItems hasSearchBeenInvoked=true/>
</@defaultPage>
