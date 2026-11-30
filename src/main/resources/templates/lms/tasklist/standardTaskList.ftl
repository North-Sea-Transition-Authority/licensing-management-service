<#include '../layout/layout.ftl'>

<#macro standardTaskList taskListSections>
  <@fdsTaskList.taskList>
    <#list taskListSections as section>
        <@fdsTaskList.taskListSection
          sectionNumber="${section?index + 1}"
          sectionHeadingText=section.displayName()>
          <#list section.items() as item>
            <@fdsTaskList.taskListItem
              itemText=item.displayName()
              itemUrl=item.actionUrl()?has_content?then(springUrl(item.actionUrl()), "")
              showTag=item.label()?has_content
              completed=item.label()?has_content && item.label().name() == 'COMPLETE'
              cannotStart=item.label()?has_content && item.label().name() == 'CANNOT_START_YET'
              useNotCompletedLabels=true />
          </#list>
        </@fdsTaskList.taskListSection>
    </#list>
  </@fdsTaskList.taskList>
</#macro>