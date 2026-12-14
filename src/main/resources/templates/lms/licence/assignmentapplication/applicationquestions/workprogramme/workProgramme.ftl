<#include '../../../../layout/layout.ftl'>

<@defaultPage
  htmlTitle="Work programme details"
  pageHeadingClass="govuk-heading-l"
  caption=pageCaption
  captionClass="govuk-caption-l"
  backLinkUrl=springUrl(backUrl)
>
  <@fdsForm.htmlForm>
    <@fdsRadio.radioGroup
      path="form.workProgrammeCompleted"
      labelText="Has the work programme been completed?"
      hiddenContent=true
    >
      <@fdsRadio.radioYes path="form.workProgrammeCompleted"/>
      <@fdsRadio.radioNo path="form.workProgrammeCompleted">
        <@fdsTextarea.textarea
          path="form.remainingObligations.inputValue"
          labelText="Remaining obligations"
          nestingPath="form.workProgrammeCompleted"
        />
      </@fdsRadio.radioNo>
    </@fdsRadio.radioGroup>

    <@fdsAction.submitButtons
      primaryButtonText="Save and continue"
      secondaryLinkText="Cancel"
      linkSecondaryAction=true
      linkSecondaryActionUrl=springUrl(backUrl)
    />
  </@fdsForm.htmlForm>
</@defaultPage>
