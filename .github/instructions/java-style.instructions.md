---
applyTo: "**/*.java"
---

# Java house style

Checkstyle doesn't catch these, so flag them on new and changed lines.

## Visibility

* Use the minimum visibility: package-private classes, constructors and controller POST methods where possible.
* Injected fields are `private final`.
* No constructors or setters that exist only for tests.

## Naming

* A single-result `find…` returns `Optional`, and `get…OrThrow` unwraps it and throws when it's missing.
  Collection-valued `find…` methods return the collection.
* A method returning IDs ends in `Ids`.
* Name things as they appear on screen, in British spelling: licence, programme, authorised.
* No abbreviations such as `Repo` or `Svc`. Names must match what the code does.

## Types and nulls

* Use `var` for local variables, except for complex stream or collector results and maps, where an explicit type is
  clearer.
* No `Optional` parameters.
* Use null-safe helpers: `StringUtils.isBlank`, `CollectionUtils.isEmpty`, `Objects.equals`, `ENUM_VALUE.equals(x)`.
* Every `@Nullable` gets a one-line Javadoc saying when it is null.

## Structure

* Wrapped method declarations and calls put one parameter per line, with the closing `)` on its own line.
* Inline single-use private methods and wrappers that add nothing.
* Put behaviour on the record, entity, enum or sealed type it belongs to rather than in a static `*Util` class.
* An exhaustive switch expression or pattern switch over a sealed type or enum has no `default` arm, so a new case
  fails to compile. An ordinary enum switch statement isn't checked for exhaustiveness, so keep its fail-fast
  `default`.
* Prefer flat streams to nested streams or chains of `findFirst`. Move a complex lambda into a named private method.
* No needless `List.copyOf`/`Set.copyOf` or `Linked*` collections when order doesn't matter.
* Guard clauses return early, and the happy path comes last.

## Comments and dead code

* Every TODO carries a Jira key.
* Remove commented-out code, comments that restate the code, and unused classes, parameters or methods.
* Revert changes to files that have nothing to do with the PR.
