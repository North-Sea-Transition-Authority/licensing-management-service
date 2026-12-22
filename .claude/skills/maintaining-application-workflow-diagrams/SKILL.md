---
name: maintaining-application-workflow-diagrams
description: >
  Keeps the application workflow diagrams true — the swim lane SVGs in
  documentation/businessandtechnical/application-workflows/, one per application type, showing what
  each team does and at which status. Use whenever a change alters an application's workflow: adding
  or removing an ApplicationType or ApplicationStatus; an *ActionItem or *ActionService (who can do an
  action, at which status, or when it is hidden); what submitting, resubmitting, withdrawing, sending
  back, deciding, issuing or completing does; update and further information requests; external
  contributors; or who an application email goes to. Also use when building a new application type or
  adding a step to one that is part-built, and when asked to draw, update or check a workflow diagram.
---

# Maintaining the application workflow diagrams

`documentation/businessandtechnical/application-workflows/` holds one swim lane diagram per
application type. Analysts, testers and the client read them without reading the code, so each one
has to show what LMS does today, not what is planned. When a change alters a journey, updating its
diagram is part of the change and goes in the same branch.

The SVGs are generated. Never edit them by hand: change the journey in `diagrams.py` in this folder
and rebuild. It needs Python 3 and no packages (on Windows, run it with `py -3`).

```bash
SCRIPT=.claude/skills/maintaining-application-workflow-diagrams/diagrams.py

python $SCRIPT check   # what the code has that the diagrams don't, and the reverse
python $SCRIPT build   # redraw every SVG, then check
```

## Step 1 — find what changed

Run `check`. It reads the working tree and reports:

- an application type with no diagram, or a diagram for a type that has gone
- an action on an application's overview page that its diagram doesn't have, or has and shouldn't
- a status that no diagram shows
- an SVG that doesn't match the script

**A clean check doesn't mean the diagrams are right.** It compares names only. It can't see a
different role, status condition, recipient or order of steps, so read the branch's changes too
(`git diff origin/develop...HEAD -- src/main` and anything uncommitted) and compare each one with
the diagram, using the places below.

| On the diagram | Look at |
|---|---|
| Lanes and roles | `teams/TeamType` and `teams/Role` display names. `CaseManagerRoles`, `StewardRoles`, `DecisionIssuerRoles` and `ContinuationReviewerRoles` pick the role for the licence type |
| Who can take an action, and at which status | the type's `*ActionService`: `requiresAnyRoleFrom`, `orGrantedToUser` (the allocated steward), `requiresAnyStatusFrom`, `onlyWhen`, `allowWhenDraftUpdateOpen` |
| Which status a step leads to | every `setStatus(ApplicationStatus.…)` for the type, usually in its `*Service` |
| Who can submit, edit and respond | `userCanSubmitApplication`, `ApplicationAccessService` |
| Who is emailed | the `*EmailService` or `*NotificationService` the step calls. Follow it to the recipients: similar steps on two types often email different people |
| Letters | `licence/application/letter` and the type's own document actions controller. Issuing is not an overview action, so `check` never sees it |
| Licence types and release phase | the select licence page for the type, `ApplicationType` and `ReleaseFeature` |

`licence-applications-data-model.md` and `application-decisions-data-model.md` describe the same
journeys and are a good map, but confirm against the code.

If nothing on a diagram changes, say so and stop. Refactors, new form questions, validation and
wording changes don't belong on these diagrams.

## Step 2 — update the journey

Each journey is one function in `diagrams.py`. Statuses are bands of rows, teams are lanes, and
each `d.step(lane, row, …)` is a box holding what happens, who does it if the lane doesn't say,
and who is emailed. Give the box its `actions=[…]`, the enum constants it stands for. If only a
note covers an action, list it in the diagram's `actions_in_notes`. Don't add an action to either
just to quiet `check`: the diagram has to say something true about it.

What to show:

- **Only steps that move the application on**, or hand it to another team. Something available
  throughout, such as case notes, goes in a note.
- **Names from the screen**: role, status and button names, never enum or class names.
- **One lane per role that acts.** Offshore, Onshore and Carbon storage licensing share lanes,
  because the licence type only decides which team it is. A role that is told but can't act, or can
  only add case notes, gets one tall `info` box.
- **A step that isn't built** is `kind="todo"` with a dashed arrow, and a note saying where the
  journey stops, with the ticket if the code's TODO gives one. When it is built, make it a normal
  step and remove the note.
- **Notes** hold the conditions that would clutter a box. Remove a note when it stops being true.

### A new application type

1. Find how far it is built: which statuses are ever set, whether it can be submitted, whether a
   regulator can do anything. Draw what exists, then one `todo` box for the missing part.
2. Add a function modelled on the closest existing journey, and add it to `JOURNEYS`.
3. Set `application_type` to the `ApplicationType` constant, and `action_enum` to its action item
   enum, or `None` until it has one.
4. Name the file after the type, e.g. `licence-assignment-application.svg`. While the type can't be
   submitted, put "(in development)" in the title and its release phase in the notes.

## Step 3 — build and look at it

Run `build`. It fails if a box has too much text: shorten it, or move detail to a note.

Then look at every diagram you changed, because nothing else catches a bad layout. Take a screenshot
with a headless browser at the size in the SVG's `width` and `height`, and read the image. Save it
outside the repository, and use full paths:

```bash
chrome --headless --hide-scrollbars --user-data-dir=<scratch>/profile \
  --window-size=<width>,<height> --screenshot=<scratch>/diagram.png file:///<path to the svg>
```

Check that:

- no arrow passes through a box, and no label hides a corner, an arrowhead or other text
- every box can be reached, and every decision's ways out are labelled
- each box sits in the band for the status the application has while that step is done
- loops back (updates, send backs) return to the right place

Adding a row moves everything below it: renumber the later rows and the bands together.

## Step 4 — report

Tell the user which diagrams changed and what is different, in terms of the journey. List anything
the code does that looks unintended, such as an email to a role that can't act, rather than drawing
it without comment. The same change often affects the system testing summary
(`maintaining-system-testing-summary`) and the data model documents
(`changing-documented-licence-areas`), so say if they need updating too.

Don't commit unless asked.
