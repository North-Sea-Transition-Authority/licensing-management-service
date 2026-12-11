<#--
  Lists organisations with their registered numbers in a column of their own. The column headings are only read out to
  screen readers. Content nested in the macro is shown in a further column, given the organisation of each row.
-->
<#macro organisationTable organisations caption extraColumnHeading="">
  <table class="govuk-table lms-organisation-table">
    <caption class="govuk-table__caption govuk-visually-hidden">${caption}</caption>
    <thead class="govuk-table__head govuk-visually-hidden">
      <tr class="govuk-table__row">
        <th scope="col" class="govuk-table__header">Organisation</th>
        <th scope="col" class="govuk-table__header">Registered number</th>
        <#if extraColumnHeading?has_content>
          <th scope="col" class="govuk-table__header">${extraColumnHeading}</th>
        </#if>
      </tr>
    </thead>
    <tbody class="govuk-table__body">
      <#list organisations as organisation>
        <tr class="govuk-table__row">
          <td class="govuk-table__cell">${organisation.organisationName()}</td>
          <td class="govuk-table__cell lms-organisation-table__registered-number">${organisation.registeredNumber()!"-"}</td>
          <#if extraColumnHeading?has_content>
            <td class="govuk-table__cell lms-organisation-table__extra"><#nested organisation></td>
          </#if>
        </tr>
      </#list>
    </tbody>
  </table>
</#macro>
