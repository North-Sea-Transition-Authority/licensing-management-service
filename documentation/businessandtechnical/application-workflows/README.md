# Application workflows

Who does what, and in which order, on each type of application in LMS. There is one diagram per
application journey. Each lane is a team type, split by role where a team has more than one role
involved. The application's status runs down the left-hand side.

The Offshore production, Onshore production and Carbon storage licensing teams share one lane,
because the steps are the same for each: the licence type decides which team it is.

How the same journeys are stored is described in
[licence-applications-data-model.md](../licence-applications-data-model.md) and
[application-decisions-data-model.md](../application-decisions-data-model.md).

## Extension and amendment

![Extension and amendment application workflow](extension-and-amendment-application.svg)

## Continuation

![Licence continuation application workflow](continuation-application.svg)

## Licence assignment (in development)

![Licence assignment application workflow](licence-assignment-application.svg)

## Updating a diagram

The SVG files are generated, so don't edit them by hand. Change the journey in
[build_diagrams.py](build_diagrams.py) and run it. It needs Python 3 and no other packages:

```bash
python documentation/businessandtechnical/application-workflows/build_diagrams.py
```

Update the diagram when a change alters a status, who can take an action, or who is emailed.
