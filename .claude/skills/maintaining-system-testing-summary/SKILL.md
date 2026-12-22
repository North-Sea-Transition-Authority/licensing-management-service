---
name: maintaining-system-testing-summary
description: >
  Fill in and maintain the system testing summary workbook,
  documentation/businessandtechnical/system-testing/lms-system-testing-summary.xlsx. Use when a
  developer or tester has added a new tab or feature section to it and wants the tests written
  ("fill in the new tab", "add tests for licence assignment to the testing summary"), when asked
  to update, extend or check the testing summary, and when a change alters behaviour its tests
  describe — who can do what, when an action is available, validation messages, email
  recipients, case events, work area tags, Event Tracker statuses or the seeded test accounts.
---

# Maintaining the system testing summary

`documentation/businessandtechnical/system-testing/lms-system-testing-summary.xlsx` is the
manual system test catalogue for LMS: what testers check in each area of the service, and the
accounts they test with. Testers work from it without reading the code, so every row has to be
true of the service as it is, and say plainly what to do and what should happen.

It grows by feature. A developer or tester adds a tab (or a section on an existing tab) naming
the feature, sometimes with a few rough rows; this skill turns that stub into a full set of
tests from the code. It also keeps existing rows true when behaviour changes.

## The workbook

| Tab | Holds |
|---|---|
| One tab per feature area (Schedule Tests, Work Programme Tests, Extension Tests, Continuation Tests, Contact Management, Decisions, Event Tracker, Carbon storage licences, …) | Tests, four columns: **ID \| Test \| Description \| Comment** |
| Users (always last) | **Role \| Account** — the test accounts seeded by `internalonly/DataBootstrapper.java` |

A test tab is a list of **sections**, each a light-blue band with a title (column A) and a
one-line purpose (column C), followed by its tests. Sections are usually licence types
(Carbon Storage, Seaward Production, Landward Production) when behaviour differs between them,
"All licence types" when it doesn't, and lifecycle stages (Application updates, Withdrawal)
when a stage has enough tests of its own.

IDs are `section-test`, numbered in order within each section (`02-003` is the third test of
the second section). They are generated, never typed.

There is no pass/fail column — results belong to a test run, not the catalogue — and nothing
in the workbook is specific to one phase of work. Keep both true.

## Always use the helper script

Formatting is applied by `workbook.py` in this folder, never by hand, so every tab stays in
the same style (Arial 10, dark header, frozen top row, section bands, wrapped text, flagged
comments in red). It needs Python 3 and `openpyxl` (`pip install openpyxl`; on Windows run it
with `py -3`).

```bash
SCRIPT=.claude/skills/maintaining-system-testing-summary/workbook.py
BOOK=documentation/businessandtechnical/system-testing/lms-system-testing-summary.xlsx

python $SCRIPT dump   $BOOK                          # every tab, stubs and open items
python $SCRIPT export $BOOK "Extension Tests" x.json # a tab as JSON
python $SCRIPT render $BOOK "Extension Tests" x.json # write it back, numbered and styled
```

Edit tabs by exporting to JSON, changing the JSON, and rendering. `render` creates a tab that
doesn't exist yet (before Users) and replaces the whole content of one that does, so always
start from an export — never hand-write a tab you haven't exported, or you will drop rows.
Write the JSON to a scratch location, not the repository. If `render` says the file can't be
saved, it is open in Excel: ask the user to close it.

## Step 1 — find the stub

Run `dump`. It marks `STUB:` on a tab with no tests and on a section with no tests, and lists
rows a tester typed without IDs as ordinary tests. Whatever the tester wrote is the brief:
the tab and section names say which feature, and any rough rows say what they already care
about. Keep their intent — reword for clarity, never silently drop a row.

If the stub is too vague to tell which feature it means, ask. Otherwise go straight on.

## Step 2 — work out what the feature does, from committed code

Read the code, not the working tree alone: this checkout is often shared with uncommitted work
in progress. Check every claim against `HEAD` (`git grep <x> HEAD -- src/main`, `git show
HEAD:<path>`). Something that exists only half-built — a link to `#`, a status nothing sets —
gets a test marked **Not built yet**, not a passing expectation.

Where the answers live:

| Question | Look at |
|---|---|
| Which licence types get the feature | `licence/rules/LicenceTypeFeature`, `TermType`, `PhaseType` |
| Who can do each action, and when | the `*ActionService` for the application type: each `registerAction` gives the statuses, roles (`CaseManagerRoles`, `StewardRoles`, `DecisionIssuerRoles` resolve per licence type), `onlyWhen` conditions and `allowWhenDraftUpdateOpen` |
| Who can reach a page | controller access annotations (`@HasAnyRole`, `@…HasStatus`, `@InvokingUserCanAccessApplication`) |
| Role and team names | `teams/Role` and `teams/TeamType` display names |
| Validation messages | the form's `*Validator` — quote messages exactly |
| Labels, buttons, banners | the Freemarker template and any `NotificationBanner` text in the controller |
| Who is emailed | the `*EmailService` the flow calls — recipients often differ between similar flows |
| Case events | `caseevent/CaseEventType` display names, and where `recordCaseEvent` is called |
| Work area tags and deadlines | the `workarea` services |
| Event Tracker status and filters | `ApplicationStatus` (`regulatorOnly`), `EventTrackerApplicationStatus`, and `licence-event-cache-data-model.md` |
| Test accounts | `internalonly/DataBootstrapper.java` |

The data model documents in `documentation/businessandtechnical/data-models/` describe much of this
behaviour in prose; use them as a map, but confirm against the code.

## Step 3 — write the tests

Cover each of these that applies; most features need most of them:

- **The happy path per role** — each role that can act, in each section where it differs.
- **Who can't** — the other team's equivalent role, the role one step away (editor vs
  submitter, decision issuer vs case manager), another organisation (the seeded Ithaca
  accounts), viewer-only users, and a user in no team.
- **Validation** — one test per validator rule, with the message in the Comment.
- **When it's available** — the statuses an action needs, what hides it (an open update,
  an open further information request, a decision already recorded).
- **Side effects** — emails (and who gets them), case events, work area tags, Event Tracker,
  versions and references.
- **Lifecycle** — what happens after: updates requested, withdrawal, deletion, completion.

Wording:

- **Test** is a short name. **Description** is one sentence, `Ensure <who> can / cannot <what>`,
  using the names on screen: role display names (`Case Manager (Offshore production)`),
  status names (`Submitted`, `DSP uploaded`), button and page text — never enum or class
  names (`PHASE_C`, `CONTINUATION_REVIEWER_ROLES`).
- **Comment** holds what a tester needs and wouldn't guess: when the action appears, how to
  set up the data, which account to use, the exact message. Leave it empty rather than
  restate the description.
- Three prefixes mark open items, shown in red and listed by `dump`:
  - `To confirm:` — the code does something that may not be intended; state what it does now.
  - `Known defect:` — confirmed wrong; add `(bug raised)` once a ticket exists.
  - `Not built yet:` — the feature isn't finished, so the test can't pass yet.
- If a test needs an account that isn't seeded, say `No test account is seeded for this role`.
  If `DataBootstrapper` seeds one that the Users tab lacks, add it there.

Order:

- A tester works down a section in one pass, so put its tests in the order they can be run on
  the same data. Follow the feature's lifecycle (create, fill in, submit, review, decide,
  complete) and check each test still has what it needs when its turn comes: an action that is
  only offered at one status goes before the step that moves the application past it (steward
  allocation and Updates and FIRs before the DSP upload; checks on who can respond before the
  response is sent).
- Within a step, put the checks that leave nothing behind before the one that changes
  something: who can't, then validation, then the happy path.
- A scenario that needs its own data (deleting a draft, cancelling, withdrawing during an
  update) goes at the end of its section, where it doesn't break the main run.
- Licence type sections go Carbon Storage, Seaward Production, Landward Production. Put other
  new sections after them, at the end of the tab, and keep existing sections in their order.

Reordering or moving tests renumbers them: search the other tabs' comments for references to
the old IDs (`dump` output, e.g. `Continuation Tests 03-003`) and fix them.

## Step 4 — keep existing rows true

When a change on the branch alters something a row describes — a role, a status condition, a
message, a recipient, an account — find the rows that mention it (`dump | grep -i <name>`) and
update them in the same branch as the code. Add tests for new behaviour, remove tests for
behaviour that no longer exists, and resolve open items the change settles (drop the prefix,
or turn `Not built yet` into a normal expectation).

## Step 5 — check and report

Run `dump` again and read the tab you changed end to end, as a tester would run it: each test
should be possible at the point it appears. Then tell the user:

- which tab and sections you filled in or changed, with the number of tests;
- every new `To confirm` / `Known defect` / `Not built yet` item, one line each, since those
  need a person to decide;
- anything you couldn't confirm from the code.

The workbook is a binary file, so reviewers can't read a diff of it: the report is the review.
Don't commit unless asked.
