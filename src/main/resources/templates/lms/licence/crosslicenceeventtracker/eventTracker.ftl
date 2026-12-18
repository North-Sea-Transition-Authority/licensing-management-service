<#include '../../layout/layout.ftl'>
<#import '../../search/search.ftl' as search>
<#import '../../macros/dataItems/filters.ftl' as dataItemFilter>

<@defaultPage
htmlTitle="Event tracker"
pageHeading="Event tracker"
pageSize=PageSize.FULL_COLUMN
extendContainerWidth=true
>
    <div class="lms-sticky-filters lms-collapsible-filters">
        <@fdsSearch.searchPage>
            <@fdsSearch.searchFilter>
                <@fdsSearch.searchFilterList
                clearFilterText="Clear filters"
                clearFilterUrl=springUrl(clearFilterUrl)>
                    <@dataItemFilter.licenceTypeFilter form=form licenceTypes=licenceTypes/>
                    <@dataItemFilter.roundFilter form=form/>
                    <#if isRegulatorUser>
                        <@dataItemFilter.licenseeGroupFilter
                        form=form
                        licenseeGroupOrgUnitUrl=licenseeGroupOrgUnitUrl
                        preSelectedLicenseeGroup=preSelectedLicenseeOrgGroup
                        />
                        <@dataItemFilter.licenseeOrgUnitFilter
                        form=form
                        licenseeOrgUnitUrl=licenseeOrgUnitUrl
                        preSelectedLicenseeOrgUnit=preSelectedLicenseeOrgUnit
                        />
                    </#if>
                    <@fdsSearch.searchFilterItem itemName="Event from" expanded=false>
                        <@fdsDatePicker.datePicker path="form.fromDate" labelText="Event from" hintText="For example, 31/08/2025" labelClass="govuk-visually-hidden"/>
                    </@fdsSearch.searchFilterItem>
                    <@fdsSearch.searchFilterItem itemName="Event to" expanded=false>
                        <@fdsDatePicker.datePicker path="form.toDate" labelText="Event to" hintText="For example, 31/08/2025" labelClass="govuk-visually-hidden"/>
                    </@fdsSearch.searchFilterItem>
                    <@fdsSearch.searchFilterItem itemName="Request type" expanded=false>
                        <@fdsSearch.searchCheckboxes path="form.requestTypes" checkboxes=requestTypes/>
                    </@fdsSearch.searchFilterItem>
                    <@fdsSearch.searchFilterItem itemName="Application status" expanded=false>
                        <@fdsSearch.searchCheckboxes path="form.eventStatuses" checkboxes=eventStatuses/>
                    </@fdsSearch.searchFilterItem>
                </@fdsSearch.searchFilterList>
            </@fdsSearch.searchFilter>

            <@fdsSearch.searchPageContent>
                <@fdsTable.sortableTable tableContents=eventTrackerTableJson tableId="event-tracker-table" tableCaption="Event tracker"/>
            </@fdsSearch.searchPageContent>
        </@fdsSearch.searchPage>
    </div>

    <script src="<@spring.url '/assets/javascript/collapsibleFilters.js'/>"></script>
</@defaultPage>