<#include '../../layout/layout.ftl'>

<@defaultPage
htmlTitle="Withdrawal page"
pageHeading="Should ${organisationName} retain a beneficial interest in ${beneficialInterestSubject!'the licence'} despite holding no equity?"
backLinkUrl=springUrl(backLinkUrl)
>
    <@fdsForm.htmlForm actionUrl=springUrl(submitUrl)>

        <@fdsRadio.radioGroup
          path="form.retainBeneficialInterest"
          labelText=""
          fieldsetHeadingSize="h1"
        >
          <@fdsRadio.radioYes path="form.retainBeneficialInterest"/>
          <@fdsRadio.radioNo path="form.retainBeneficialInterest"/>
        </@fdsRadio.radioGroup>

        <@fdsAction.submitButtons
        primaryButtonText="Continue"
        secondaryLinkText="Cancel"
        linkSecondaryAction=true
        linkSecondaryActionUrl=springUrl(backLinkUrl)
        />
    </@fdsForm.htmlForm>
</@defaultPage>