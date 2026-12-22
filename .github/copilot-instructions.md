# LMS review instructions

LMS is a Spring Boot 4 (Java 21) app for managing energy licences, with Freemarker views, PostgreSQL/Flyway and a
`gis-framework` subproject. `CLAUDE.md` describes the architecture. Path-specific rules are in `.github/instructions/`.

## What to report

* Bugs, missing access checks, data loss, N+1 queries, transaction misuse, new logic with no test, and breaches of
  the rules here.
* Name the rule broken or the input that goes wrong, and what happens. Comment on the line that has to change.
* Check claims about Spring, Hibernate, Mockito or the JDK against the versions in `build.gradle`.
* Before saying a check is missing, read the macros, interceptor rules and argument resolvers the code relies on.
* If something may have a reason the diff doesn't show, ask instead of asserting.

Don't report:

* Lines the PR didn't change, or code copied from a vendored source.
* Defensive null or existence checks for states the domain rules out. Code should throw on those, not handle them.
* Gaps the PR description, or a TODO with a Jira key, says a later PR covers.
* Race conditions in user-driven journeys. Concurrency in scheduled jobs does matter.
* Whitespace, imports or line length: checkstyle fails the build on these.
* ADRs in `documentation/adr/` not matching later changes: they are point-in-time records.

## Access control

* A new endpoint carries the same interceptor annotations (role, licence type, status) as the other endpoints in
  its journey. Assume users type any URL by hand. IDs posted in a form must be checked against the URL's entity.
* New rules implement `AccessInterceptorRule`. Prefer a generic, parameterised rule to a one-off.
* GET handlers never write to the database.

## Controllers, services and forms

* Controllers stay thin. Entities come from argument resolvers (`endpointvalidation`), not `@PathVariable` plus a
  lookup. In `ReverseRouter` calls, pass `null` for a resolved argument only when the current request already
  supplies its URL variable. Pass the entity when it supplies a different one, such as a newly created entity.
  Validation lives in the `*FormValidator`.
* Services call another domain's service, never its repository.
* Flag copy-pasted controllers, services or validators, and helpers that duplicate an existing utility such as
  `DateUtil`, `StreamUtil`, `DisplayableEnumOptionUtil`, `NotificationBanner` or `TaskListSection`.
* No silent failures, such as `Map.put` overwriting a key or `NumberUtils.toInt` returning 0 for bad input.

## Persistence

* Database, Energy Portal or gRPC calls inside a loop or stream are N+1s. Batch them.
* `@Transactional` goes on the public method that saves, updates or deletes.
* Entities use `@Enumerated(EnumType.STRING)` and `@ManyToOne` to the entity, not a raw ID. Never serialise an
  entity into a JSON payload.
* Inject `Clock`. Don't call `LocalDate.now()` or `Instant.now()`.

## Documentation

A change to the schema, a persisted enum, a status transition or behaviour in the licence packages listed in
`.claude/skills/changing-documented-licence-areas/SKILL.md` must update `documentation/businessandtechnical/data-models/`. Flag
the section that is now out of date.
