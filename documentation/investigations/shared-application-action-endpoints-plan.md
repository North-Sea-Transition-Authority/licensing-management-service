# Plan: endpoints shared across application types

Branch: `feature/LMS1-533/add-case-notes`

## Problem

`AddCaseNoteController` is the first action endpoint shared by every application type, at
`/application/{applicationType}/{applicationDetailId}/case-note`. The branch protects it with
`ApplicationActionEndPointInterceptorRule`, whose nested `ActionEndPoint` annotation has one attribute per
application type:

```java
@ApplicationActionEndPointInterceptorRule.ActionEndPoint(
    continuation = LicenceContinuationActionItem.ADD_CASE_NOTE,
    scheduleAmendment = ScheduleWorkProgrammeApplicationActionItem.ADD_CASE_NOTE
)
```

This works for two types but grows with every new type and every new shared endpoint. Adding one application
type currently means editing:

| Place | Change per new type |
|---|---|
| `ActionEndPoint` annotation | New attribute for the type's action enum |
| `ApplicationActionEndPointInterceptorRule` | Two more injected services, a `switch` case, a third copy of the check |
| `ApplicationService.getApplicationDetail` | New `switch` case |
| `AddCaseNoteController.getOverviewRoute` (and every future shared controller) | New `switch` case |
| Every shared endpoint's annotation | New attribute value |

There is also duplication that exists today:

- The check (build the expected `ActionItemView`, then compare `displayName`, `displayOrder` and `url` against
  the user's available buttons) is copied in `LicenceContinuationActionEndPointInterceptorRule`,
  `ScheduleWorkProgrammeApplicationActionEndPointInterceptorRule` and the new rule. Because it compares what is
  displayed, renaming or reordering a button silently changes who can use the endpoint.
- The rule's detail-loading `switch` repeats `ApplicationService.getApplicationDetail`.
- `ApplicationType.getByUrlSlug` repeats the lookup in `ApplicationTypeArgumentResolver`.
- Case event file downloads are copied per type. LMS1-675 (#1011) added
  `LicenceContinuationApplicationOverviewController.downloadCaseEventFile` (`/case-event-files/{fileId}`), a near
  copy of `ScheduleWorkProgrammeApplicationOverviewController.downloadFile` (`/files/{fileId}`). Both check
  `regulatorRoleService.isRegulator` and then `caseEventService.isFileOnApplicationEvent`. Each new type would
  need a third copy.
- "Updates and FIRs" (`REQUEST_UPDATE`) is a common action implemented twice.
  `LicenceContinuationRequestUpdateController` and the schedule amendment `RequestUpdateController` share the
  template, form, validator, email service and further information request service. Their services,
  `LicenceContinuationRequestUpdateService` and `RequestUpdateService`, are line-for-line copies except for
  which duplication service and repository create the new draft version. Each new type would need a third copy.

## Goal

Adding an application type should mean writing one class for that type and registering its actions. The shared
annotation, the shared rule and shared controllers should not change.

Out of scope: the per-type `ActionEndPoint` annotations stay. They protect type-specific URLs, take a single
`value()`, and are not affected by the number of types.

## Design

### Common actions

A cross-type enum of actions that every application type can offer, in `licence/application`:

```java
public enum CommonApplicationAction {
  ADD_CASE_NOTE,
  REQUEST_UPDATE
}
```

Shared endpoints are annotated with one value, regardless of how many types exist:

```java
@ApplicationActionEndPoint(CommonApplicationAction.ADD_CASE_NOTE)
```

### One handler per application type

An interface in `licence/application`, implemented once per type in that type's package:

```java
public interface ApplicationTypeHandler {

  ApplicationType supportedType();

  ApplicationDetail getDetail(UUID applicationDetailId);

  boolean userCanUseAction(ApplicationDetail detail, ServiceUserDetail user, CommonApplicationAction action);

  String getOverviewUrl(ApplicationDetail detail, OverviewTab tab);

  ApplicationDetail createUpdateVersion(
      ApplicationDetail detail,
      ServiceUserDetail user,
      @Nullable LocalDate updateDeadlineDate,
      String updateReason
  );
}
```

`createUpdateVersion` creates the new draft version for "Updates and FIRs" with the type's own duplication
service, sets the deadline and reason, saves it with the type's own repository, and returns it. See
[Shared "Updates and FIRs"](#shared-updates-and-firs).

Implementations:

- `LicenceContinuationApplicationTypeHandler` in `licence/continuation`
- `ScheduleWorkProgrammeApplicationTypeHandler` in `licence/scheduleworkprogrammeapplication`
- `LicenceAssignmentApplicationTypeHandler` in `licence/assignmentapplication`: refuses every action, and throws
  `ResponseStatusException(NOT_FOUND)` from `getDetail` until the type is built

Each handler maps shared actions to its own action items with an `EnumMap`, for example
`ADD_CASE_NOTE -> LicenceContinuationActionItem.ADD_CASE_NOTE`. A shared action the type hasn't mapped returns
`false`, so an endpoint is refused by default for a type that doesn't offer it. Roles and statuses stay
registered in the type's action service, exactly as they are now. The licence assignment handler's
`createUpdateVersion` throws `IllegalStateException`, since its actions are always refused first.

### Handler registry

`ApplicationTypeHandlerRegistry` (`@Component`, `licence/application`) takes `List<ApplicationTypeHandler>`
and builds an `EnumMap<ApplicationType, ApplicationTypeHandler>`. Its constructor throws
`IllegalStateException` if any `ApplicationType` has no handler or more than one. That startup check replaces
the compile-time exhaustiveness that the `switch` statements give today.

```java
public ApplicationTypeHandler getHandler(ApplicationType applicationType)
```

Decision: every type must have a handler (including a stub for licence assignment), rather than the registry
returning `Optional`. This keeps "you forgot to handle the new type" a startup failure instead of a runtime 404.

### Yes/no check on the action services

Both `LicenceContinuationActionService` and `ScheduleWorkProgrammeApplicationActionService`:

1. Extract the filtering in `getAvailableUserActionItems` into a private
   `Set<ActionItem> getAvailableActions(detail, user)` that returns enum values. Every filter has to move,
   including the one LMS1-713 (#1025) added that hides `REQUEST_UPDATE` while the application has an open
   further information request (`FurtherInformationRequestService.hasOpenRequest`). If it stayed behind in
   `getAvailableUserActionItems`, the endpoint check would let a user request an update that the overview page
   hides from them.
2. `getAvailableUserActionItems` maps that set to views, with no change in behaviour.
3. Add `public boolean userCanUseAnyAction(detail, user, Collection<ActionItem> actions)`, which returns whether
   the available set contains any of the given actions.

Access is then decided by enum value, not by display text, order or URL.

### Rules

- **New** `ApplicationActionEndPoint` annotation, as its own file in `authorisation/rules/application`
  (matching `ContinuationApplicationHasStatus.java`), with `CommonApplicationAction value()`.
- **`ApplicationActionEndPointInterceptorRule`** depends only on `UserDetailService` and
  `ApplicationTypeHandlerRegistry`:
  ```java
  var handler = registry.getHandler(applicationType);
  var detail = handler.getDetail(applicationDetailId);
  if (!handler.userCanUseAction(detail, user, annotation.value())) { return 403; }
  ```
  It reads the application type with the same lookup the argument resolver uses (see clean-up).
- **`LicenceContinuationActionEndPointInterceptorRule`** and
  **`ScheduleWorkProgrammeApplicationActionEndPointInterceptorRule`**: load the detail, call
  `userCanUseAnyAction(detail, user, List.of(annotation.value()))`, and delete `actionItemsMatch` and the
  view-building. The annotations and their call sites are unchanged, apart from the two request update
  controllers this plan deletes (16 call sites today, 14 afterwards).
- **New** `InvokingUserCanAccessApplication` annotation and rule in `authorisation/rules/application`. Its body
  is the same as `InvokingUserCanAccessContinuationApplicationInterceptorRule` and
  `InvokingUserCanAccessScheduleApplicationInterceptorRule` (including `viewOnly`), but it loads the detail
  through the handler. Both shared action controllers use it, so moving "Updates and FIRs" keeps the access
  check it has today. The two per-type access rules stay for the per-type URLs.

### Shared controllers and services

- `AddCaseNoteController`: get the detail and overview URL from the handler. Delete `getOverviewRoute`.
  Redirect with `ReverseRouter.redirectToUrl(handler.getOverviewUrl(detail, OverviewTab.CASE_EVENTS))`.
- `ApplicationService.getApplicationDetail`: delegate to the registry, or delete it if the controller no longer
  needs it.

### Shared case event file download

One endpoint replaces both per-type case event file downloads:

```java
@Controller
@RequestMapping("/application/{applicationType}/{applicationDetailId}/case-event-files")
@IsMemberOfRegulatorTeam
public class CaseEventFileController {

  @GetMapping("/{fileId}")
  public ResponseEntity<InputStreamResource> download(
      ApplicationType applicationType,
      @PathVariable UUID applicationDetailId,
      @PathVariable UUID fileId
  ) {
    var application = registry.getHandler(applicationType).getDetail(applicationDetailId).getApplication();
    return fileControllerHelperService.downloadIf(
        fileId,
        file -> caseEventService.isFileOnApplicationEvent(file.getId(), application)
    );
  }
}
```

- Package: `licence/application/caseevent`, next to `licence/application/casenote`.
- Access: `@IsMemberOfRegulatorTeam` replaces the inline `regulatorRoleService.isRegulator` check. Both call
  `teamQueryService.userIsInRegulatorTeam`, so who can download doesn't change. It is not an action, so it
  doesn't use `CommonApplicationAction` or `ApplicationActionEndPointInterceptorRule`.
- Both overview controllers pass a link builder for this endpoint to `caseEventService.getCaseEventViews`,
  instead of one for their own download method.
- Delete `LicenceContinuationApplicationOverviewController.downloadCaseEventFile` and
  `ScheduleWorkProgrammeApplicationOverviewController.downloadFile`, and their tests. Nothing else references
  them. Case event links are built when the page renders, not stored in case event payloads, so no saved link
  breaks when the old URLs go.
- The handler interface needs no new methods: `getDetail(...).getApplication()` is enough.

### Shared "Updates and FIRs"

One controller and one service replace the two per-type copies, in `licence/application/requestupdate`, next
to the form, validator and email service they already share.

```java
@Controller
@RequestMapping("/application/{applicationType}/{applicationDetailId}/request-update")
@InvokingUserCanAccessApplication
@ApplicationActionEndPoint(CommonApplicationAction.REQUEST_UPDATE)
public class RequestUpdateController { ... }
```

- **Controller**: the same GET and POST as today. It gets the detail and the overview URL from the handler, and
  shows the same page title, banner ("Update requested on {reference}") and redirect to the overview.
- **Service**: a shared `RequestUpdateService.requestUpdate(ApplicationDetail, RequestUpdateForm,
  ServiceUserDetail)` keeps today's logic:
  1. a further information request goes to `furtherInformationRequestService.createRequest(detail, form)`, which
     already takes `ApplicationDetail`, and stops there
  2. otherwise `handler.createUpdateVersion(detail, user, deadline, reason)` creates and saves the new draft
     version
  3. record `APPLICATION_UPDATE_REQUESTED` with a `CaseUpdateRequestPayload` against `detail.getApplication()`
  4. `requestUpdateEmailService.sendUpdateRequestedEmails(newDetail)`, which already takes `ApplicationDetail`
- **Access stays the same**:
  - the action check replaces the per-type `ActionEndPoint`, and still includes the "no open further
    information request" filter
  - `@InvokingUserCanAccessApplication` replaces `@InvokingUserCanAccessContinuationApplication` and
    `@InvokingUserCanAccessScheduleApplication`
  - `@ContinuationApplicationHasStatus(SUBMITTED)` and `@ScheduleAmendmentApplicationHasStatus(SUBMITTED)` are
    dropped, because both action services already register `REQUEST_UPDATE` for `SUBMITTED` only. The status
    rule now lives in one place, the action registration.
- **Action items**: both types' `REQUEST_UPDATE` items route to the shared controller with their own
  `ApplicationType`, as their `ADD_CASE_NOTE` items do.
- **Deleted**: `LicenceContinuationRequestUpdateController`, `LicenceContinuationRequestUpdateService`, the
  schedule amendment `RequestUpdateController` and `RequestUpdateService` in
  `scheduleworkprogrammeapplication/overview/requestupdate`, and their four test classes. The action items are
  the only other references to them.
- **URLs change** from `licence/continuation-application/{id}/request-update` and
  `licence/schedule-work-programme-application/{id}/request-update` to the shared URL. Nothing stores these URLs,
  so only bookmarks are affected.

### Clean-up

- `ApplicationTypeArgumentResolver` uses `ApplicationType.getByUrlSlug`.
- Give the URL-to-type lookup one home that both the resolver and the rule call, for example a static
  `ApplicationTypeArgumentResolver.getFromRequest(HttpServletRequest)`.

## Steps

Each step builds and passes tests on its own, so they can be separate commits.

1. **Action services**: add `getAvailableActions` and `userCanUseAnyAction` to both services. Existing
   `getAvailableUserActionItems` tests must pass unchanged. Add tests for `userCanUseAnyAction`: allowed, wrong
   role, wrong status, blocked while a draft update is open, `REQUEST_UPDATE` blocked while a further
   information request is open, and (schedule only) user granted by a predicate such as the allocated steward.
   Since LMS1-713 both services' constructors also take `FurtherInformationRequestService`, so the tests need
   that mock.
2. **Per-type rules**: switch both rules to `userCanUseAnyAction`. Update
   `LicenceContinuationActionEndPointInterceptorRuleTest` and
   `ScheduleWorkProgrammeApplicationActionEndPointInterceptorRuleTest` to stub the boolean method instead of
   lists of views.
3. **Handlers and registry**: add `CommonApplicationAction`, `ApplicationTypeHandler`, the three handlers and
   `ApplicationTypeHandlerRegistry`. Tests:
   - each handler: maps shared actions to its own action items, returns `false` for unmapped actions, and builds
     the right overview URL
   - registry: returns the handler for each type, and throws on a missing or duplicate handler
   - an integration test that the Spring context starts with a handler for every `ApplicationType`
4. **Shared rule and annotation**: replace the nested `ActionEndPoint` with `ApplicationActionEndPoint`, and
   rewrite the rule against the registry. Rewrite `ApplicationActionEndPointInterceptorRuleTest` to cover:
   allowed, refused (403), unknown type slug (404), and that it asks the handler for the right type.
5. **Controller**: update `AddCaseNoteController` and `AddCaseNoteControllerTest` to use the handler. Keep the
   existing end-to-end access tests (one allowed and one refused per type). Since LMS1-675, `save` no longer
   takes `ServiceUserDetail` and `CaseNoteService.addCaseNote(application, form)` returns the `CaseEvent`; neither
   affects this step.
6. **Clean-up**: resolver and slug lookup, and `ApplicationService.getApplicationDetail`.
7. **Shared case event file download**: add `CaseEventFileController`, point both overview controllers'
   case event links at it, and delete the two per-type download methods. Tests:
   - `CaseEventFileControllerTest`, per type: a regulator downloads a file on the application's case events;
     a regulator gets refused for a file on another application; a non-regulator gets 403
   - both overview controller tests: the case events tab builds file links to the shared endpoint
   - remove the per-type download tests from `LicenceContinuationApplicationOverviewControllerTest` and
     `ScheduleWorkProgrammeApplicationOverviewControllerTest`

   This step depends only on step 3 (the handlers and registry), so it can come straight after step 3 if that's
   more convenient.
8. **Shared "Updates and FIRs"**: add `InvokingUserCanAccessApplication` and its rule, add it to
   `AddCaseNoteController` too, implement `createUpdateVersion` in each handler, add the shared
   `RequestUpdateController` and `RequestUpdateService`, repoint both `REQUEST_UPDATE` action items, and delete
   the per-type controllers, services and tests. Tests:
   - `InvokingUserCanAccessApplicationInterceptorRuleTest`: access allowed, refused (403), `viewOnly` uses view
     access, and the detail comes from the right handler
   - each handler's `createUpdateVersion`: duplicates with the type's duplication service, sets the deadline and
     reason, and saves
   - `RequestUpdateServiceTest`: the further information request branch, and the update branch (new version,
     case event, emails). Move the cases from the two existing service tests rather than writing new ones
   - `RequestUpdateControllerTest`, per type: renders, saves and redirects to that type's overview, rejects an
     invalid form, and refuses when the user can't use the action or can't access the application

Before step 1, check whether the `changing-documented-licence-areas` skill applies. The action services live in
`licence/continuation` and `licence/scheduleworkprogrammeapplication`, but this plan doesn't change which roles
or statuses can use an action. Step 8 moves code that writes a new draft version and records a case event, but
doesn't change what gets written, and none of the documents in `documentation/businessandtechnical/data-models/` name the
classes it deletes.

## Adding an application type afterwards

1. Write its action item enum and action service, with `userCanUseAnyAction`.
2. Write its `ApplicationTypeHandler`, mapping whichever shared actions it offers and implementing
   `createUpdateVersion` with its duplication service.
3. On its overview page's case events tab, build file links to `CaseEventFileController`.

The application fails at startup if step 2 is skipped. No shared annotation, rule or controller changes, and
the type needs no case event file download, case note page or "Updates and FIRs" page of its own.

## Adding a shared endpoint afterwards

1. Add a value to `CommonApplicationAction`.
2. Add the action item to each type that offers it, register its roles and statuses, and map it in that type's
   handler.
3. Annotate the controller with `@ApplicationActionEndPoint(CommonApplicationAction.X)` and use the handler for
   the detail and the overview URL.

## Risks and open questions

- **Losing the `switch` exhaustiveness check.** Covered by the registry's startup check and its tests.
- **`getOverviewUrl` returns a `String`.** The type-specific overview controllers keep their method signatures,
  and only the handler calls `ReverseRouter.route(on(...))`. If shared controllers need other per-type routes
  later, they become further handler methods. Watch that the interface doesn't grow into a catch-all.
- **Existing shared letter controllers** in `licence/application/letter/` sit on `/application/{applicationType}/...`
  but use continuation-only annotations (`@ContinuationApplicationHasStatus`, `CONTINUATION_ISSUER`). They are
  natural users of this design once schedule amendments get letters, but moving them is not part of this plan.
- **Handler interface size.** With `createUpdateVersion` it has five methods. That's still one per thing that
  genuinely differs by type, but watch that it doesn't become a dumping ground.
- **Caption on the "Updates and FIRs" page differs today.** The continuation page shows the application
  reference; the schedule amendment page shows the licence type. The plan uses the application reference for
  both, matching the case note page. Confirm with design before step 8.
