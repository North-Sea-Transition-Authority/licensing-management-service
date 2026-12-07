---
applyTo: "src/main/resources/templates/**"
---

# Freemarker template rules

* Use FDS macros (`fds/`) and the shared `lms/macros` and `lms/component` templates rather than hand-written HTML or
  raw GOV.UK classes.
* Pages extend `defaultPage` from `lms/layout/layout.ftl`.
* No string manipulation, and no branching on specific string values, in Freemarker. Work it out in Java, where it
  can be tested, and pass the result in the model.
* A page title that never changes can be hardcoded in the template.
* Indent with 2 spaces.
* Buttons are for actions and links are for navigation.
* Links whose text is ambiguous out of context, such as "Change" or "Remove", need `linkScreenReaderText`.
* No `<br/>` for spacing and no `<i>` for emphasis.
* Error messages follow GOV.UK style: specific, sentence case, built from the field's label, no question mark.
  For example "Select if you want to add another licence" or "Enter the start date".
