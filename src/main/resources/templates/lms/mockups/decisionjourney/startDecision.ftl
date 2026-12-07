<#include '../../layout/layout.ftl'>

<@defaultPage
htmlTitle=pageTitle
pageHeading=pageTitle
pageHeadingClass="govuk-heading-l"
caption=pageCaption
captionClass="govuk-caption-l"
pageSize=PageSize.TWO_THIRDS_COLUMN
backLinkUrl=springUrl(backUrl)>

    <@fdsStartPage.startPage startActionButton=true startActionUrl=startUrl startActionText="Start">
        <p class="govuk-body">Use this to record the decision on a schedule work programme application</p>

        <ul class="govuk-list govuk-list--bullet">
            <li>[GUIDANCE TEXT TBD]</li>
        </ul>
    </@fdsStartPage.startPage>

</@defaultPage>
