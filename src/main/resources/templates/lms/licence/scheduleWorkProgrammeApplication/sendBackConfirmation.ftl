<#include '../../layout/layout.ftl'>

<@defaultPage htmlTitle=pageTitle pageHeading=pageTitle caption=caption pageSize=PageSize.TWO_THIRDS_COLUMN>
    <@fdsForm.htmlForm>
        <@fdsAction.submitButtons primaryButtonText="Confirm" secondaryLinkText="Cancel" linkSecondaryAction=true linkSecondaryActionUrl=springUrl(cancelUrl)/>
    </@fdsForm.htmlForm>
</@defaultPage>
