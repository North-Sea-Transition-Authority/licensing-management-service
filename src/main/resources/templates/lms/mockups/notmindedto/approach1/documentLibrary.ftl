<#-- Mockup copy of lms/document/documentTemplateSearchPage.ftl with an "Application processing" tab holding the
     "Not Minded To Letter" template. -->
<#include '../../../layout/layout.ftl'>
<#import '../../../search/searchDataItem.ftl' as searchDataItem>
<#import '../../../document/_documentFilters.ftl' as dataItemFilter>
<#import '../../../macros/caseprocessingtabs/caseProccessingTabs.ftl' as caseProcessingTabs>
<#import '../../../macros/search/noMatchingResults.ftl' as searchMacros>

<#assign pageTitle = "Document library" />

<@defaultPage
  htmlTitle=pageTitle
  pageHeading=pageTitle
  pageSize=PageSize.FULL_COLUMN
  extendContainerWidth=true
>
  <@fdsSearch.searchPage>
    <@fdsSearch.searchFilter oneThirdWidth=true>
      <@fdsSearch.searchFilterList
        filterButtonClass="govuk-button govuk-button--secondary"
        clearFilterText="Clear filters"
        clearFilterUrl=springUrl(clearFilterUrl)>
          <@dataItemFilter.documentTitleFilter form=form/>
          <@dataItemFilter.licenceTypeFilter form=form licenceTypes=licenceTypes/>
      </@fdsSearch.searchFilterList>
    </@fdsSearch.searchFilter>

    <@fdsSearch.searchPageContent twoThirdsWidth=true>
      <@caseProcessingTabs.caseProcessingTabsWithContent
        tabs=tabs
        selectedTab=selectedTab
        controllerUrl=controllerUrl
      >
        <#list searchItemsByTab as searchTabItem>
          <#if searchTabItem.searchResultsForTab().pageContent?has_content && selectedTab=searchTabItem.tabView().name()>
            <@fdsResultList.resultList resultCount=searchTabItem.searchResultsForTab().totalElements>
              <#list searchTabItem.searchResultsForTab().pageContent as searchResult>
                <@searchDataItem.resultListItem dataView=searchResult/>
              </#list>
            </@fdsResultList.resultList>
          <#elseif selectedTab=searchTabItem.tabView().name()>
            <@searchMacros.noMatchingResults/>
          </#if>
        </#list>
      </@caseProcessingTabs.caseProcessingTabsWithContent>
    </@fdsSearch.searchPageContent>
  </@fdsSearch.searchPage>
</@defaultPage>
