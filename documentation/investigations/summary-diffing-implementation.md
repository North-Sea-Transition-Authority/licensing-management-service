# Summary diffing: implementation steps

Ticket: LMS1-802 (spike branch `feature/LMS1-802/application-diffing-spike`)

Ported from the environmental-service `summary/diffing` package, redesigned to be reusable across application types and summary card types.

## 1. Goal and scope

Let a user viewing an application overview page tick "Show differences from previous version" and see the viewed version compared with the previous submitted version, with additions, removals and updates marked.

In scope:

- Diffing of `SIMPLE_SUMMARY` (key/values), `FILES_SUMMARY`, `TABLE_SUMMARY` and `FILES_AND_DETAILS_SUMMARY` cards, plus files inside simple cards (`FILE_VALUE`).
- On-page diff only. No audit event listing the changed sections (environmental has one; we do not port it).
- Wired into the two overview pages that already have the version dropdown: licence continuation and schedule/work programme.

Out of scope for v1 (shown unchanged, with no diff markers): `MAP_VALUE` and `SummaryRow` comparison rows.

## 2. Facts about this repo that drive the design

| Fact | Consequence |
|---|---|
| `ApplicationVersionOptions.getOptions` (used by both overview controllers via `ApplicationDetailQueryService.getVersionOptions`) already lists submitted, viewable versions newest first. | "Previous version" = next lower version in that same list. Reuse its filter. |
| `ApplicationFileService.duplicateFiles` calls `fileService.copy`, so **every version gets new file IDs**. | Files cannot be matched by `UploadedFileView.fileId`. Match by file name, compare description and size. |
| `SummarySection` has no name, only `displayOrder`. `SummaryItem.displayName` is the accordion heading. | Match items by `displayName` across both versions. |
| `SummaryCard` has `actions`, `SummaryItem` has `tags` and `summaryRows`. | Not diffed. Cards drop actions in diff mode. Rows pass through from the newer version. |
| `SummaryValueType` has four values: `STRING_VALUE`, `FILE_VALUE`, `EXTERNAL_URL_VALUE`, `MAP_VALUE`. `SummaryCardType` has five. | Switch expressions over the enums, so a new enum value cannot silently go undiffed (it fails to compile). |
| `commons-collections4` is already a dependency. | Not needed. The generic list differ replaces `CollectionUtils.removeAll`. |
| The existing summary section services (`ContinuationSummarySectionService`, `LicenceScheduleSummarySectionService`) already expose `getSummarySections(detail, user)`. | Both implement one small interface, so the diff service needs no per-type logic. |

## 3. Design

All new code is in `uk.co.nstauthority.licensingmanagementservice.summary.diffing` unless stated, split into subpackages. Three layers, each usable without the one above it.

```
Layer 3  ApplicationVersionSummaryDiffService<D>   previous-version lookup, per application type (10-line subclasses)
Layer 2  SummaryDiffService                         sections -> items -> cards -> key/values, per card type and value type
Layer 1  ItemDiffer / ItemDiff<T> / DiffResult generic ordered-list diff, no summary knowledge
```

Package layout:

| Package | Contents |
|---|---|
| `diffing` | `SummaryDiffService`, `SummaryItemDiff`, `SummarySectionDiff`, and the generic list diff: `DiffResult`, `ItemDiff`, `ItemDiffer` |
| `diffing.card` | `SummaryCardListDiffService`, `SummaryCardDiff`, and `CardDiffBody` with its three records |
| `diffing.value` | `SummaryKeyValueDiffService`, `SummaryKeyValueDiff`, `UploadedFileDiff` |

Per-type behaviour is a `switch` expression with no `default`, over `SummaryValueType` in `SummaryKeyValueDiffService` and over `SummaryCardType` in `SummaryCardListDiffService`. There are no strategy beans: most of them would have been a single line, and a switch over an enum must cover every constant, so adding a new `SummaryValueType` or `SummaryCardType` fails to compile instead of failing at startup.

Adding a new card or value type means adding one `case`, and for a card type one body record and one template macro. Nothing else changes.

## 4. Steps

Do them in order. Each step compiles and is tested on its own. Follow the `writing-tests` skill for every test. Do not run `checkstyleTest`; run `./gradlew checkstyleMain` after each step.

Status: steps 1 to 5 and the diff templates (step 9, `templates/lms/summary/diff/`) are done and unused. Steps 6, 7, 8 and the version select and overview template edits in step 9 are not started; they wire the diff into the application versions.

### Step 1: Layer 1, generic list diff (done)

In `diffing`:

- `DiffResult`: enum `SAME, ADDED, REMOVED, UPDATED`, with a static `resolve(matchResult, contentChanged)`: an added or removed entry keeps its result, an entry on both sides is `UPDATED` only if its content changed. Items, cards and key/values all use it.
- `ItemDiff<T>`: record `(DiffResult diffResult, @Nullable T oldValue, @Nullable T newValue)`.
  - Factories `same(old, new)`, `added(new)`, `removed(old)`, `updated(old, new)`.
  - `T displayValue()` returns `newValue` unless `REMOVED`, then `oldValue`.
  - `asObjectDiff()` widens to `ItemDiff<Object>`.
- `ItemDiffer`: final utility class.
  - `diff(old, new, matchKey, isSame)`.
  - `diff(old, new, matchKey)`: every matched pair is `SAME`; the caller decides `UPDATED` from children.
  - `diff(old, new)`: the item itself as key and `Objects::equals`.

`ItemDiffer.diff` algorithm (ported from `SummaryKeyValueDiff.diffItems`, extended with keys):

1. Copy `newItems` into a mutable pool.
2. For each old item, in order, find the first pool item with an equal `matchKey`.
   - Found: remove it from the pool. `SAME` if `isSame(old, new)`, otherwise `UPDATED`.
   - Not found: `REMOVED`.
3. Every item left in the pool is `ADDED`, appended in order.

Matching one-for-one means duplicate values are matched by occurrence, not just by presence.

Tests (`ItemDifferTest`, `ItemDiffTest`): identical lists, added, removed, updated, duplicate values on one side, empty old, empty new, order preserved, display value.

### Step 2: Value diff (done)

In `diffing.value`, `SummaryKeyValueDiffService.diffValues` switches on `SummaryValueType`:

- `STRING_VALUE`, `EXTERNAL_URL_VALUE`: `ItemDiffer.diff` with the default key and equality. `ExternalUrlView` is a record, so equality works. A change is a removal plus an addition.
- `FILE_VALUE`: `UploadedFileDiff`.
- `MAP_VALUE`: every value from the newer collection becomes `ItemDiff.same`. Map features may be copied with new IDs on duplication, so equality is not trustworthy yet (see open items).

File matching rules, in the helper `UploadedFileDiff` that `FILE_VALUE`, `FILES_SUMMARY` and `FILES_AND_DETAILS_SUMMARY` all call:

- `matchKey`: `fileName` (case-sensitive).
- `isSame`: `fileDescription` and `fileSize` both equal (null-safe).
- Ignore `fileId`, `fileUploadedTime` and `downloadUrl`.
- Same name, different description or size: `UPDATED`.
- Same name twice in one version: matched by occurrence, handled by `ItemDiffer`.
- `flatten(List<SummaryFileView>)` flattens file views into one list (`fileKey` is only a grouping label).

Tests are in `SummaryKeyValueDiffServiceTest`: one per value type, and for files renamed, same name with new description, same name with new size, new file ID but otherwise identical (expect `SAME`), and null descriptions.

### Step 3: Key/value diff and card bodies (done)

Result model:

- `SummaryKeyValueDiff` (`diffing.value`): record `(DiffResult diffResult, String key, SummaryValueType summaryValueType, List<ItemDiff<Object>> valueItemDiffs)`.
  - Key only in old: `REMOVED` with all items removed. Key only in new: `ADDED`.
  - Key in both: `UPDATED` if any item is not `SAME`, else `SAME`.
- `CardDiffBody` (`diffing.card`): sealed interface, `permits DetailsCardDiffBody, TableCardDiffBody, UnchangedCardDiffBody`.
  - `CardDiffBodyType type()` (enum) for templates. Values: `DETAILS`, `TABLE`, `UNCHANGED`.
  - `boolean hasChanges()`.
- `DetailsCardDiffBody(List<SummaryKeyValueDiff> keyValues, List<ItemDiff<UploadedFileView>> files)`: for cards made of key/values, files, or both. A part the card does not have is an empty list.
- `TableCardDiffBody(@Nullable SummaryTableRow heading, List<ItemDiff<SummaryTableRow>> rows)`
- `UnchangedCardDiffBody(SummaryCard card)`: carries the original card so the template can render it normally.
- `SummaryCardDiff` (`diffing.card`): record `(@Nullable String displayName, DiffResult diffResult, CardDiffBody body)`.

`SummaryKeyValueDiffService.diff(List<SummaryKeyValue> old, List<SummaryKeyValue> new)` matches by `key` using `ItemDiffer`, then diffs the values for that value type with `diffValues` (step 2). It preserves old order and appends added keys. Ported from `SummaryDiffService.compare(SummaryDataView, SummaryDataView)`.

`SummaryCardListDiffService.diffBody` (step 4) switches on `SummaryCardType`:

- `SIMPLE_SUMMARY`: `DetailsCardDiffBody` with key/values through `SummaryKeyValueDiffService` and no files.
- `FILES_SUMMARY`: `DetailsCardDiffBody` with no key/values; flatten each `SummaryFileView.uploadedFileViews()`, then `UploadedFileDiff`.
- `TABLE_SUMMARY`: the first row is the heading (`SummaryTableView.newWithHeading`); keep the newer heading, diff the remaining rows with the default `ItemDiffer` (whole-row equality).
- `FILES_AND_DETAILS_SUMMARY`: `DetailsCardDiffBody` with key/values through `SummaryKeyValueDiffService` plus files through `UploadedFileDiff` (step 5).
- `EMPTY_SUMMARY`: `UnchangedCardDiffBody` wrapping the newer card (or the older one if removed).

Either card is null when a card was added or removed; the null side is treated as empty.

### Step 4: Layer 2, card list, item and section diff (done)

- `SummaryCardListDiffService`: `List<SummaryCardDiff> diff(List<SummaryCard> old, List<SummaryCard> new)`. Matching:
  1. A card type with exactly one card on each side is paired even if the headings differ (dynamic headings).
  2. Other cards are paired by `(summaryCardType, displayName)`.
  3. Old-only cards become `REMOVED`, new-only cards `ADDED`, with the null side treated as empty.
  Card `diffResult` is `DiffResult.resolve(match result, body.hasChanges())`.
- `SummaryItemDiff`: record `(String displayName, DiffResult diffResult, List<SummaryCardDiff> cards, List<SummaryRow> summaryRows, List<Tag> tags)`.
- `SummarySectionDiff`: record `(int displayOrder, SummarySectionDisplay display, List<SummaryItemDiff> items)`.
- `SummaryDiffService`: `List<SummarySectionDiff> diff(List<SummarySection> old, List<SummarySection> new)`.
  1. Flatten each version's sections into `(section, item)` pairs.
  2. Match items by `SummaryItem.displayName` using `ItemDiffer`.
  3. For matched items call `SummaryCardListDiffService`. For items only in the old version, diff against an empty card list (all `REMOVED`). For items only in the new version, the opposite.
  4. `summaryRows` and `tags` come from the newer item, or the older one if removed.
  5. Group back into sections using the newer section's `displayOrder` and `display` (older section's if removed), sorted by `displayOrder`.
  6. Item `diffResult`: `DiffResult.resolve(match result, any card not SAME)`.
- `SummaryDiffService#hasChanges(List<SummarySectionDiff>)` helper (used by the UI to say "No differences from the previous version").

Tests: `SummaryCardListDiffServiceTest` (one per card type, including added and removed cards) and `SummaryDiffServiceTest` (section reordering, added item, removed item, item whose only change is a file, empty card lists, single-card pairing with a changed heading, pairing by heading, rows and tags passed through).

### Step 5: `FILES_AND_DETAILS_SUMMARY` (done)

`SummaryFileAndDetailsView` is a `SummaryDataView` of key/values plus a list of `SummaryFileView`, so it uses `DetailsCardDiffBody`, composed from `SummaryKeyValueDiffService` and `UploadedFileDiff`. Simple and files cards use the same body with one part empty, so they share one template macro.

### Step 6: Layer 3, application versions

Add a static method to `licence/application/version/ApplicationVersionOptions`:

```java
public static Optional<ApplicationDetail> getPreviousDetail(
    List<ApplicationDetail> allDetails,
    ApplicationDetail currentDetail,
    Set<ApplicationStatus> viewableStatuses)
```

Use the same filter as `getOptions` (`hasBeenSubmitted()` and status in `viewableStatuses`), keep versions with a lower `versionNumber` than `currentDetail`, return the one with the highest. Test: first version (empty), gap in version numbers, draft and deleted versions skipped.

Add to `ApplicationDetailQueryService`:

```java
public Optional<ApplicationDetail> getPreviousVersion(ApplicationDetail currentDetail, Set<ApplicationStatus> viewableStatuses)
```

Create `licence/application/version/SummarySectionsProvider<D extends ApplicationDetail>` (or put it in `summary/` if no licence dependency is wanted):

```java
List<SummarySection> getSummarySections(D detail, ServiceUserDetail user);
```

Make `ContinuationSummarySectionService` and `LicenceScheduleSummarySectionService` implement it. Check each one's existing method signature first, including the parameter types.

Create the generic service in `licence/application/version/`:

```java
public abstract class ApplicationVersionSummaryDiffService<D extends ApplicationDetail> {
  protected ApplicationVersionSummaryDiffService(Class<D> detailClass,
      SummaryDiffService summaryDiffService,
      SummarySectionsProvider<D> sectionsProvider,
      ApplicationDetailQueryService applicationDetailQueryService,
      Set<ApplicationStatus> viewableStatuses) { ... }

  public Optional<List<SummarySectionDiff>> diffWithPrevious(D currentDetail, ServiceUserDetail user)
  public boolean hasPreviousVersion(D currentDetail)
  public List<SummarySectionDiff> diff(D oldDetail, D newDetail, ServiceUserDetail user)
}
```

- Cast the previous detail with `detailClass.cast(Hibernate.unproxy(previous))`. The repository query returns `ApplicationDetail`, which may be a proxy.
- `diffWithPrevious` returns empty when there is no previous version.

Create the two thin subclasses (about 10 lines each, constructor only):

- `licence/continuation/overview/ContinuationApplicationSummaryDiffService` (passes `LicenceContinuationApplicationOverviewService.VIEWABLE_STATUSES`).
- `licence/scheduleworkprogrammeapplication/overview/ScheduleWorkProgrammeApplicationSummaryDiffService` (passes that overview's viewable statuses).

Tests: `ApplicationVersionSummaryDiffServiceTest` with mocks for the provider and query service: no previous version, one previous version, the previous version is passed through as the old side.

### Step 7: Request mode and form

In `summary/diffing`:

- `DiffMode` enum: `NO_DIFF("no-diffing")`, `DIFF_WITH_PREVIOUS("diff-with-previous")`, with `getAnchor()`.
- `DiffModeStringToEnumConverter` and `DiffModeEnumToStringConverter` as `@Component` converters (copy from environmental-service). The enum-to-string one is what lets `ReverseRouter` build `?diffMode=...` URLs. Unknown strings default to `NO_DIFF`.

Add a `compareWithPrevious` boolean to `ApplicationVersionForm` (getter and setter). `ApplicationVersionOptions.getForm(currentDetail)` takes a `DiffMode` and presets it.

### Step 8: Controllers

Before editing, load the `changing-documented-licence-areas` skill: these controllers are in the licence packages.

For `LicenceContinuationApplicationOverviewController` and `ScheduleWorkProgrammeApplicationOverviewController`:

1. Add `@RequestParam(name = "diffMode", defaultValue = "no-diffing") DiffMode diffMode` as the last parameter of `renderOverview`. Update every `ReverseRouter` caller of `renderOverview` (grep the repo; most pass `null`s) and the test classes that call it.
2. In `renderOverview`, when `diffMode == DIFF_WITH_PREVIOUS`, call `diffWithPrevious(applicationDetail, user)`:
   - Present: add `summarySectionDiffs` to the model and leave `summarySections` out of it.
   - Empty (first version): fall back to normal mode.
   - Always add `canDiffWithPrevious` (boolean) and `diffMode`.
3. In `viewVersion` (the POST), redirect to `renderOverview(selectedDetailId, ..., form.isCompareWithPrevious() ? DIFF_WITH_PREVIOUS : NO_DIFF)` so the selected version and the checkbox travel together.
4. Keep the `@HasAnyRole` and status annotations as they are; the diff is another view of the same data, so the same access applies.

Tests: extend the controller tests for both modes, for a first version with the diff mode requested (falls back), and for the redirect preserving the mode.

### Step 9: Templates (diff templates done; version select and overview edits not started)

Done, under `src/main/resources/templates/lms/summary/diff/` (not yet used by any page):

- `_summarySections.ftl`, macro `diffSummarySections summarySectionDiffs accordionId`. Mirrors `_summarySections.ftl`: an accordion section per `SummaryItemDiff`, heading `displayName()`, first item open, and a green "Added", red "Removed" or blue "Updated" tag in the summary text. Unchanged items get no tag.
- `_summaryDetails.ftl`: loops the cards, dispatching on `body.type()` to the macros below. Renders `summaryRows` through `summaryDetails.summaryRows` and the `UNCHANGED` body through `summaryDetails.summaryCards cards=[body.card()]`.
- `_detailsSummary.ftl` (key/value and file rows for `DETAILS` bodies) and `_tableSummary.ftl`: each body type's macro, using `fdsSummaryList.summaryListCard` and `summaryListRowNoAction`. File rows show the file name as the key and the size and description as the value; the normal files card's Download action is not shown.
- `_value.ftl`: shared `diffMarker` and `renderItemDiff` macros. `ADDED` uses `govuk-tag--green`, `REMOVED` uses `govuk-tag--red` with `<del>`, `UPDATED` uses `govuk-tag--blue`, each with a `govuk-visually-hidden` "Added: " / "Removed: " / "Updated: " prefix for screen readers. Values reuse `summaryValue/_fileSummaryValue.ftl`, `_externalUrlSummaryValue.ftl` and `_mapSummaryValue.ftl`.
- `.lms-diff-tag` in `scss/lms/components/tag/_lms-tag.scss`, so the tags wrap instead of being capped at the GOV.UK tag width.

Still to do, once the controllers pass the diff:

Extend `lms/component/inline/applicationVersionSelect.ftl`:

- New parameters `canDiffWithPrevious` and a checkbox bound to `versionForm.compareWithPrevious`, labelled "Show differences from previous version".
- The form must render when `canDiffWithPrevious` is true even if the dropdown has a single option (the dropdown is hidden today in that case).
- Hide the checkbox when `canDiffWithPrevious` is false (first version).

Edit the two overview templates:

- `licenceContinuationApplicationOverview.ftl`: pass `canDiffWithPrevious` to the select macro; if `summarySectionDiffs??`, render `diffSummarySections` instead of `continuationApplicationSummary`. Note the continuation summary renders the licence's current work programme activity cards above the "Work programme activities requirement" item. These are not application data, so the diff view must render them in the same place, unmarked (see open item 3 in section 6).
- `scheduleWorkProgrammeApplicationOverview.ftl`: same.

### Step 10: Verification

1. `./gradlew test` and `./gradlew checkstyleMain` (0 warnings).
2. Add an ArchUnit check only if the existing rules already cover package dependencies; otherwise do nothing.
3. Run the app and check, on a continuation and a schedule/work programme application with at least two submitted versions:
   - Checkbox hidden on version 1, shown on later versions.
   - Selecting version 2 with the checkbox ticked shows markers; unticked shows the normal page.
   - Change a text value, add a file, remove a file, rename a file and change a file description between versions; each is marked as expected.
   - A file that was copied unchanged to the new version is **not** marked (this proves matching by name, not ID).
   - Draft and deleted versions are never offered as the previous version.
4. Update `../businessandtechnical` if the `changing-documented-licence-areas` skill says the overview behaviour is documented there.
5. Optionally add `documentation/adr/0013-summary-diffing.md` from `adr-template.md` recording the three-layer design and the matching rules.

## 5. Matching rules, in one place

| Level | Matched by | Changed when |
|---|---|---|
| Item | `SummaryItem.displayName` | any card changed |
| Card | one-to-one if each side has a single card of the same type, else `(type, displayName)` | any body change |
| Key/value | `key` | any value item not `SAME` |
| String / URL value | the value itself | never `UPDATED`; a change is a removal plus an addition |
| File | `fileName` | `fileDescription` or `fileSize` differs |
| Table row | the whole row | never `UPDATED`; a change is a removal plus an addition |

## 6. Open items to confirm during implementation

1. **Maps.** Does `ScheduleWorkProgrammeApplicationDetailDuplicationService` and the continuation equivalent keep GIS feature IDs on duplication? If yes, move `MAP_VALUE` in `SummaryKeyValueDiffService.diffValues` from the unchanged case to the default equality case with `STRING_VALUE` and `EXTERNAL_URL_VALUE`.
2. **`FILES_AND_DETAILS_SUMMARY`.** Resolved in step 5: it is diffed.
3. **Continuation reference cards.** Diffs cover every summary item on the continuation application. The one thing not diffed is on the "Work programme activities requirement" item: the normal view also lists the licence's *current* work programme activities (read live from the licence schedule, not saved as application answers) above that item's answers. These are reference context rather than application data, and they are the same for both versions, so there is nothing to compare. They already appear in the normal summary, so diff mode shows them in the same place, unmarked, above the diffed item. The diff template needs the same `workProgrammeActivities` and `isReviewer` model attributes the normal view uses, which the controller already provides.
4. **Comparison rows.** `SummaryRow` side-by-side rows are shown from the newer version only, with no diff markers.
5. **Arbitrary version pairs.** v1 compares with the previous version only. A "compare with version N" dropdown can reuse `ApplicationVersionSummaryDiffService.diff(old, new, user)` unchanged.
