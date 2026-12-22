# Licence Event Cache — Data Model and Refresh Behaviour

How the Licensing Management Service (LMS) stores the flattened copy of schedule events that
backs the cross licence event tracker, when it is rebuilt, and which of its columns are
actually populated.

This document describes the *database* behaviour only. It assumes no access to the LMS
codebase. All table and column names below are the live PostgreSQL names.

The schedule this table is derived from is described in `licence-schedules-data-model.md`, and
the vocabulary here (schedule event, schedule version, `original_event_id`) is that document's.

---

## 1. What this is

The cross licence event tracker is a screen that lists upcoming schedule events across many
licences at once, with filtering and sorting. Assembling that from the schedule tables would
mean joining the event supertype, six child tables and the term and phase hierarchy on every
page load.

`licence_event_cache` is a **flat, denormalised copy** of the events that screen shows, written
when a schedule is applied or migrated from PEARS, or a work programme is migrated onto it (§4.1) — and, for a narrower set of columns, when an extension and
amendment or continuation application is submitted (§4.5) — then read directly afterwards.

**It is a read model, not a source of truth.** Nothing in the service treats it as
authoritative, and it is never the right table to answer a question about what a licence
schedule says. If it disagrees with the schedule tables, the schedule tables are right.

---

## 2. How it fits together

```
licences (id INTEGER)
        │  licence_id (FK)
        ▼
licence_event_cache
        one row per logical schedule event, identified by original_event_id
```

There is **one foreign key only** — to `licences`. `original_event_id` is a plain `UUID`
column with no constraint behind it, even though its values come from
`schedule_events.original_event_id` (or are null, for area event rows — §4.6). Nothing in the
database ties a cache row to the event it was derived from, and nothing removes a cache row when
that event disappears.

### 2.1 Entity relationship diagram

Read top to bottom: each layer is keyed on the layer above it.

```mermaid
flowchart TB
    LIC["<b>licences</b><br/>id · type · licence_reference"]
    LS["<b>licence_schedules</b><br/>id · licence_id"]
    LSD["<b>licence_schedule_details</b><br/>id · status<br/><i>only the ACTIVE version is ever cached</i>"]
    SE["<b>schedule_events</b><br/>id · event_type · original_event_id<br/><i>see the schedules data model</i>"]
    AE["<b>licence_schedule_area_events</b><br/>id · licence_schedule_detail_id · event_date<br/><i>not a schedule event — no original_event_id</i>"]
    APP["<b>applications</b><br/>id · application_type · application_reference<br/><i>see the applications data model — both types</i>"]
    SWPA["<b>schedule_work_programme_applications</b><br/>id · steward_wua_id<br/><i>same id as the application; extension and amendment only, once a steward is allocated</i>"]
    CACHE["<b>licence_event_cache</b><br/>id · licence_id · licence_reference · original_event_id<br/>event_type · current_term_phase · next_term_phase<br/>activity_type · event_date<br/>application_id · application_type · steward_wua_id<br/><i>one row per logical event per application — rebuilt on apply and on PEARS schedule and work programme migration, application columns refreshed on submission</i>"]

    LIC -- "1 : 1" --> LS
    LS -- "1 : many" --> LSD
    LS -- "1 : many" --> SE
    LSD -- "1 : many" --> AE
    LIC -- "1 : many" --> CACHE
    SE -. "original_event_id — no foreign key" .-> CACHE
    AE -. "no key — the licence's area rows are replaced on every refresh (§4.6)" .-> CACHE
    APP -- "1 : 0..1" --> SWPA
    APP -. "application_id + application_type — no foreign key<br/>(set on submission, §4.5)" .-> CACHE
    SWPA -. "steward_wua_id copied on submission (§4.5)" .-> CACHE
```

The dotted edges are the ones that matter: they are value correspondences, not constraints.

---

## 3. `licence_event_cache`

```
id                 UUID PK
licence_id         INTEGER NOT NULL → licences.id
licence_reference  TEXT             ← copied from licences at refresh time
original_event_id  UUID             ← the logical schedule event (no FK); null for area events (§4.6)
event_type         TEXT             ← §5.1
current_term_phase TEXT             ← display text, not an enum value
next_term_phase    TEXT             ← display text, not an enum value
activity_type      TEXT             ← display text, not an enum value; an area summary for area events
event_date         DATE
quad_block         TEXT             ← never populated (§4.3)
steward_wua_id     BIGINT           ← §4.5 — extension and amendment applications only
application_id     UUID             ← §4.5
application_type   TEXT             ← §4.5
```

Rows are identified within a licence by `original_event_id` — that is the key the schedule
refresh matches on — but **no unique index enforces it**, and since §4.5 it is no longer just a
theoretical gap: a term, phase or activity with more than one application currently targeting
it will legitimately have more than one row sharing an `original_event_id`, one per
application. The schedule refresh treats all of them as the same event and updates every one
(§4.2). Area event rows (`event_type` `AREA`) are the exception to identification by
`original_event_id` altogether: theirs is always null, and they are replaced rather than matched
(§4.6).

### 3.1 The text columns hold display strings

`current_term_phase`, `next_term_phase` and `activity_type` are **not** enum values. They hold
the text LMS shows on screen:

| Column | Example contents | Derived from |
|---|---|---|
| `current_term_phase` | `Initial Term`, `Phase A` | the term type's or phase type's display name |
| `next_term_phase` | `Second Term`, `Phase B` | the next phase in the same term, or the next term if there is none |
| `activity_type` | `Drill well`, or a user-entered name | the activity category's display name — or, for `OTHER_ACTIVITY`, the free-text `other_category_name` |
| `activity_type` (area event rows) | `Area one (A1v2) - Retention area - Expiry`, `Pre-producing area` | a summary of the area event (§4.6) — not an activity at all |

Two consequences:

- **Do not join or group these against the schedule tables' enum columns.** `Initial Term` is
  not `INITIAL`, and the term type's display text is shared between `INITIAL` and `INITIAL_CS`,
  which belong to different licence families.
- `next_term_phase` is the **empty string**, not null, for the last term in a sequence.
  Filtering on `IS NULL` will not find those rows.

---

## 4. When and how it is refreshed

### 4.1 The triggers

The cache rows themselves — one per term, phase, work programme activity and area event — are rebuilt for
one licence at the moment a **schedule version is applied**, the step that moves a draft to
`ACTIVE` and the previous version to `REPLACED`. There is no scheduled rebuild and no rebuild
on licence import.

The one other time the rows are rebuilt is when a licence's schedule is **migrated from PEARS**
by the PEARS schedule migration. The migration creates the licence's whole
schedule history at once, then runs the same refresh as an apply for the migrated `ACTIVE`
version, in the licence's migration transaction. It happens once per licence: the migration skips
a licence that already has a schedule, and from then on the cache is rebuilt on apply as for any
other licence. A licence that is cleared down and migrated again (the migration's cleardown) gets
the same rows again.

The **PEARS work programme migration**, which runs after the schedule migration, rebuilds them
again. It adds the licence's work programme activities to the migrated `ACTIVE` version, with no new
version, then runs the same refresh, in its own transaction for the licence. So straight after the
schedule migration alone, a migrated licence's cache has its terms, phases and area events but no
work programme activities; they are added once its work programme is migrated. It too happens once per licence.

It is always rebuilt from the **`ACTIVE`** version. Draft content is never cached, and nor are the
`REPLACED` versions the migration creates.

A second, narrower trigger exists for the application-linked columns only
(`application_id`, `application_type`, `steward_wua_id`): **submitting an extension and
amendment or continuation application** (§4.5). That trigger never creates or updates a term,
phase or activity row's own data — it only stamps application details onto rows that already
exist, or forks a new row when one is already claimed by a different application. A licence
whose schedule was applied before an application referencing one of its events was submitted
will show that application's data without any schedule apply happening in between.

### 4.2 What the refresh writes

The refresh loads every existing cache row for the licence, groups all but the area event rows by
`original_event_id`, and then for each term, phase and activity in the applied schedule either
updates **every** row with that `original_event_id` or, when there is none, inserts a new one.
There is more than one matching row when the event has been forked for competing applications
(§4.5); the refresh keeps all of them and inserts nothing extra. Area events are handled
differently (§4.6).

A term, phase or activity row with a null `original_event_id` is left out of that grouping and
never matched, updated or deleted by the refresh. The service always writes `original_event_id`
on those rows, so such a row is anomalous rather than something the refresh produces. (Area
event rows always have a null `original_event_id`, but they are not grouped at all — §4.6.)

An update rewrites the schedule-derived columns — `licence_id`, `licence_reference`,
`event_type`, `current_term_phase`, `next_term_phase`, `event_date` and, for activities,
`activity_type` — from the applied schedule, as set out below. It never writes
`application_id`, `application_type` or `steward_wua_id`, so each forked row keeps the
application it belongs to while showing the newly applied schedule's position and date.

Four event types are written:

| Cached | Row written for | `event_date` |
|---|---|---|
| Terms | **only terms that have no phases** (§4.4) | the term's `end_date` |
| Phases | every phase | the phase's `end_date` |
| Work programme activities | every activity | the activity's effective due date — `due_date` for relative dates, otherwise the linked term's or phase's `end_date` |
| Area events | **only area events with an `event_date`** (§4.6) | the area event's `event_date` |

For work programme activities, `current_term_phase` and `next_term_phase` are populated **only
when the activity is tied to a term or phase**. An activity with a relative date does not
write either, because it is not anchored to a position in the sequence: both are null on a row
inserted for it, but a row that already held values — an activity once tied to a term or phase
and since changed to a relative date — keeps the values it had.

Rates, other schedule events and licence expiry are **never cached**, even though `event_type`
has values for them (§5.1).

### 4.3 `quad_block` is never populated

`quad_block` exists in the table and is never written by the service. Every row has it null.

It anticipates showing geographic context on the tracker, which is not built. Treat it as
reserved: a query filtering or grouping on it returns nothing useful today, and its being null
says nothing about the licence.

`steward_wua_id`, `application_id` and `application_type` are written, but only in the
circumstances described in §4.5 — do not assume they follow the same "always null" rule.

### 4.4 A term that gains phases loses its own row

Terms are cached only when they have no phases, because a term with phases is represented on
the tracker by those phases instead. If a schedule update adds phases to a term that
previously had none, the refresh **deletes** the term's cache rows — every `TERM` row with
that term's `original_event_id`, including any forked for competing applications (§4.5). The
application links on those rows go with them; the term's new phase rows are not linked to any
application until one that concerns them is submitted.

Apart from the replacement of area event rows (§4.6), this is the only delete the refresh
performs. In particular, removing a term, phase or activity from the schedule does not remove
its cache row (§6).

### 4.5 Application columns are refreshed separately, at submission

**Submitting** an application — either family, extension and amendment or continuation
(`licence-applications-data-model.md`) — triggers a second, narrower refresh, independent of
§4.1–§4.4. It does not touch every cache row for the licence, and it never creates or updates a
term, phase or activity row's own schedule data — it only stamps application details onto rows
that already exist, or forks a new row when one is already claimed by a different application.
A licence whose schedule was applied before an application referencing one of its events was
submitted will show that application's data without any schedule apply happening in between.

Which events an application concerns, and how a conflicting claim is handled, differs by family.

**Extension and amendment applications** work out their events from the application's own
extension and amendment requests — one row per term, phase or work programme activity the
applicant asked to change — plus, for a term or phase being extended, every work programme
activity whose due date derives from that term or phase, even one with no request of its own,
since extending the term or phase changes that activity's effective due date too. For every
cache row matching one of those `original_event_id`s:

- If the row is not yet linked to an application, or is already linked to *this* application,
  `application_id`, `application_type` and `steward_wua_id` are written onto it in place.
- If the row is already linked to a **different** application — two applications concurrently
  targeting the same term, phase or activity — the existing row is normally left untouched and
  a **new** row is inserted, copying that row's licence, event and schedule-position data and
  carrying the new application's id, type and steward instead. The one exception: a work
  programme activity whose amendment request did **not** change its duration (for example, only
  additional information was requested) never forks a competing row — the existing row is left
  exactly as it was, still under the other application. An activity reached only because its
  term or phase is being extended always forks, regardless of what its own request (if any)
  asked for.

This is what makes duplicate `original_event_id`s a real occurrence rather than a schema-only
possibility (§3).

A forked row survives later schedule applies. Each apply updates every row sharing the
`original_event_id` with the applied schedule's data and leaves each row's `application_id`,
`application_type` and `steward_wua_id` as they were (§4.2). So the rows for one event always
carry the same licence, position and date, and differ only in which application they belong to
— until the term-gains-phases case removes them all together (§4.4).

**Continuation applications** work out their event far more simply, and only ever touch **one**
row: the phase the application currently sits within, taken directly from the application, or —
when there is no current phase — the term itself. The next term or phase the continuation
grants is deliberately not cached against; that is the future position the decision results in,
not the position the decision is about. Continuation applications have no equivalent of a work
programme activity request, so they never populate a work programme activity cache row, and
there is no duration-based exception to forking: if that one row is already claimed by a
different application, it always forks a new one.

Several things a reader is likely to assume, and shouldn't:

- **`application_type` is `SCHEDULE_AMENDMENT_APPLICATION` or `CONTINUATION_APPLICATION`**
  (§5.2) — both application families reach this refresh.
- **`steward_wua_id` is only ever populated for extension and amendment applications.**
  Continuation applications have no steward concept, so a cache row linked to one always leaves
  `steward_wua_id` null, regardless of who is progressing it.
- **For extension and amendment applications, `steward_wua_id` is a submission-time snapshot,
  not the current steward.** It is copied from `schedule_work_programme_applications.steward_wua_id`
  at the moment of submission, and is null when that row doesn't exist yet, which is usual — a
  steward is normally allocated only after submission. Allocating or reassigning a steward afterwards does not trigger another
  refresh, so the cached value can be stale or simply absent even once a steward is assigned
  (§6).
- **An event that has never been through a schedule apply is not touched.** This refresh only
  updates or forks rows that already exist; it never inserts a row for a term, phase or activity
  that §4.1's schedule-apply trigger hasn't cached yet.
- Deleting, withdrawing or otherwise changing the status of the application afterwards does not
  clear or update what was written here (§6).

### 4.6 Area events are replaced, not matched

Retention, development and pre-producing area events (`licence_schedule_area_events`, see
[schedules §2.2](licence-schedules-data-model.md)) are not schedule events. They have no
`original_event_id` to match a cache row on, and their own `id` changes with every schedule
version they are copied into. So on every refresh (§4.1) the licence's existing area event rows
— those with `event_type` `AREA` — are **deleted**, and one row is inserted for each area event
in the version being applied. Each refresh therefore shows as deletes and inserts in the audit
history (§7), not updates, and an area row's `id` does not survive a refresh.

An area event row holds:

| Column | Contents |
|---|---|
| `event_type` | `AREA` |
| `event_date` | the area event's `event_date` |
| `activity_type` | a one-line summary: the area name and short name (with `v` and the version from version 2 on), then the kind of area where the name doesn't already say it, then what the event is where PEARS holds it, joined with ` - ` — e.g. `Area one (A1v2) - Retention area - Expiry`. A hand-entered event with no area is just `Pre-producing area` or `Retention or development area` |
| `original_event_id`, `current_term_phase`, `next_term_phase` | always null — an area event is not tied to a position in the term and phase sequence |
| `application_id`, `application_type`, `steward_wua_id` | always null — no application targets an area event, and the submission refresh (§4.5) only looks rows up by `original_event_id` |

Area events with no `event_date` are not cached. Only a schedule migrated from PEARS has area
events, so a licence whose schedule was created in LMS never has area event rows.

Area events were not always cached. Licences migrated before they were, and not applied since,
were given their area event rows by a one-off manual backfill
(`manualscripts/datafixes/backfill_area_events_into_licence_event_cache.sql`), run by hand in
each environment. It writes the same rows a refresh would, from the `ACTIVE` version, and skips
any licence that already has area event rows. Rows it wrote have **no audit history** (§7)
until the licence's next refresh replaces them.

---

## 5. Enumerated values

### 5.1 `event_type`

Persisted as the Java constant name in a `TEXT` column — no lookup table, no `CHECK`
constraint.

| Value | Display | Ever written to this table |
|---|---|---|
| `TERM` | Terms | yes — only for terms without phases |
| `PHASE` | Phases | yes |
| `WORK_PROGRAMME_ACTIVITY` | Work programme activities | yes |
| `AREA` | Retention, development and pre-producing areas | yes — only for area events with a date (§4.6) |
| `RATE` | Rates | **no** |
| `OTHER` | Other schedule events | **no** |
| `EXPIRY` | Expiry | **no** |

The last three are part of the shared event type vocabulary but are not cached. A row carrying
one of them is anomalous.

Note this is a different enum from `schedule_events.event_type` in the schedules data model,
despite overlapping values — that one uses `OTHER` for other schedule events too, but the two
lists are maintained separately and the display names differ.

### 5.2 `application_type`

Persisted as the Java constant name, the same convention as `event_type` (§5.1). Only written
by the application refresh described in §4.5.

| Value | Applies when |
|---|---|
| `SCHEDULE_AMENDMENT_APPLICATION` | a cache row is linked to a submitted extension and amendment application (§4.5) |
| `CONTINUATION_APPLICATION` | a cache row is linked to a submitted continuation application (§4.5) |

A row with `application_type` set but `application_id` null, or the reverse, would be
inconsistent with how the refresh writes them — the two are always set together.

---

## 6. Staleness — what the cache does not track

The refresh only ever writes rows for events present in the schedule being applied, and its
only deletes are the term-gains-phases case (§4.4) and the replacement of area event rows
(§4.6). Outside the refresh, only the PEARS migrations' cleardowns (outside production only)
delete rows, with their audit rows: the schedule cleardown those of a migrated schedule's events
and the licence's area event rows ([schedules §5.3a](licence-schedules-data-model.md)), and the
work programme cleardown those of the work programme activities it migrated. Nothing else
prunes it. So:

- **A term, phase or activity deleted from the schedule keeps its cache row**, holding the last
  values it had. The tracker will keep showing it. Area events cannot be deleted in LMS, and
  their rows are rebuilt from the applied version each time anyway.
- **A licence whose schedule has never been applied or migrated from PEARS since the cache was
  introduced has no rows at all**, and is simply absent from the tracker rather than showing as
  empty.
- **A change made anywhere other than an apply (or the PEARS schedule and work programme migrations) is invisible to the
  cache.** Correcting a licence reference, for example, does not update `licence_reference` here
  until the next time that licence's schedule is applied.
- **`application_id`, `application_type` and `steward_wua_id` are a submission-time snapshot
  (§4.5), not a live link.** Allocating or reassigning a steward, recording a decision,
  withdrawing or deleting the application — none of these trigger another refresh, so what is
  cached can silently drift from the application's current state. In particular, do not read a
  populated `steward_wua_id` as "the steward currently assigned"; it may be stale, and for a
  continuation application it is always null, since continuation applications have no steward
  concept (§4.5).

The cache is therefore a snapshot of each licence at the time of its last schedule apply (or, for
a migrated licence not applied since, its migration), plus,
where an application has been submitted since, a further snapshot of that application taken at
submission — and different licences, and different rows within the same licence, will be at
different ages.

---

## 7. Audit history (Hibernate Envers)

`licence_event_cache_aud` holds the same data columns plus:

- `rev` — revision number, FK to `audit_revisions.rev`
- `revtype` — `0` = insert, `1` = update, `2` = delete

Auditing a derived cache is of limited analytical value — the audit trail of the schedule
itself is the meaningful one — but it does give a reliable history of when each licence was
last refreshed, which the table has no column for. Revision metadata lives in the shared
`audit_revisions` table described in the schedules data model.

---

## 8. Caveats and known gotchas

1. **Never use this table to answer a question about a licence schedule.** It is a read model
   for one screen, rebuilt only on apply (and once when a licence's schedule is migrated from
   PEARS), with no referential integrity and known staleness
   (§6). Query the schedule tables instead.
2. **`quad_block` is always null** (§4.3). `application_id` and `application_type` are null far
   more often than not, but are not reliably null — they are written for submitted applications
   of either family (§4.5). `steward_wua_id` is written only for extension and amendment
   applications; a row linked to a continuation application always leaves it null.
3. **Three text columns hold display strings, not enum values** (§3.1). They cannot be joined
   to the schedule tables' enum columns, and `next_term_phase` uses an empty string rather
   than null for "none". On area event rows `activity_type` holds a summary of the area event,
   not an activity — filter on `event_type` before treating it as one (§4.6).
4. **`original_event_id` has no foreign key** and is not unique — and, since §4.5, it is
   expected to repeat when more than one application currently targets the same term, phase or
   activity. A schedule apply updates every repeated row alike and keeps each one's application
   columns (§4.2), so the repeats agree on everything but the application. Count distinct
   `original_event_id`s, not rows, to count terms, phases and activities. It is always null on
   area event rows (§4.6), so count those by row. A cache row can also outlive the event it
   describes.
5. **Rates, other schedule events and expiry dates are absent**, so the tracker is not a
   complete view of a schedule's dated items.
6. **Rows are not deleted when events are**, with the exception of a term that gains phases
   (§4.4) — which deletes all of that term's rows, forked ones included, and with them their
   application links. Area event rows are the other exception: they are deleted and reinserted
   on every refresh, so their `id`s are not stable (§4.6).
7. **`licence_reference` is a copy.** It is correct as of the licence's last schedule apply,
   not as of now.
8. **The application-linked columns are a submission-time snapshot, not a live link** (§4.5).
   `application_id` and `application_type` are populated for both extension and amendment and
   continuation applications; `steward_wua_id` only for extension and amendment, since
   continuation applications have no steward concept. Nothing refreshes any of them again after
   submission — not steward allocation, not a decision, not withdrawal or deletion.

---

## 9. Reference: current columns per table

**`licence_event_cache`**
`id`, `licence_id`, `licence_reference`, `original_event_id`, `event_type`,
`current_term_phase`, `next_term_phase`, `activity_type`, `event_date`, `quad_block`,
`steward_wua_id`, `application_id`, `application_type`

Indexes beyond the primary key: `licence_event_cache_licence_idx` on `licence_id`,
`licence_event_cache_event_date_idx` on `event_date`. There is no unique index.
