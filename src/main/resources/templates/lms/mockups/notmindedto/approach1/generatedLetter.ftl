<#-- Stands in for the PDF generated from the "Not Minded To Letter" template when the letter is sent. Shows the
     template wording with the mail merge fields filled in from the application and the "Not minded to" screen. -->
<#include '../../../layout/layout.ftl'>

<@defaultPage
htmlTitle=pageTitle
pageHeading=pageTitle
caption=caption
pageSize=PageSize.TWO_THIRDS_COLUMN
backLinkUrl=springUrl(backUrl)>

    <@fdsInsetText.insetText>
        Mockup: in the service this is a PDF of ${letterDescription}.
    </@fdsInsetText.insetText>

    <div class="govuk-body govuk-!-padding-6" style="border: 1px solid #b1b4b6">
        ${letterContent?no_esc}
    </div>

</@defaultPage>
