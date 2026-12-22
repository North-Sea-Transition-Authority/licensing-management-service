"""Draws the application workflow diagrams, and checks them against the code.

    python diagrams.py build    write one SVG per application type to the documentation
    python diagrams.py check    list what the code has that the diagrams don't, and the reverse

It needs Python 3 and nothing else. Lanes are columns, numbered from 0 on the left, and steps sit
on rows, numbered from 0 at the top. A step is placed with diagram.step(lane, row, ...) and joined
to others with diagram.connect([points], ...).
"""
import html
import re
import sys
import textwrap
from pathlib import Path

REPOSITORY = Path(__file__).resolve().parents[3]
OUTPUT_FOLDER = REPOSITORY / "documentation/businessandtechnical/application-workflows"
LICENCE_PACKAGE = REPOSITORY / "src/main/java/uk/co/nstauthority/licensingmanagementservice/licence"

STATUS_WIDTH = 116
LANE_WIDTH = 206
ROW_HEIGHT = 118
BOX_WIDTH = 180
BOX_HEIGHT = 88
GATE_HALF_WIDTH = LANE_WIDTH / 2 - 6
GATE_HALF_HEIGHT = 52
TITLE_HEIGHT = 74
TEAM_HEADER_HEIGHT = 50
ROLE_HEADER_HEIGHT = 46

INK = "#14202e"
MUTED = "#51606f"
EMAIL = "#1f4e78"
LINE = "#33475b"
GRID = "#c9d2db"
TEAM_FILL = "#1f4e78"
ROLE_FILL = "#ddebf7"

# kind: (fill, outline, outline dashes, name in the key)
KINDS = {
    "step": ("#ffffff", "#1f4e78", "", "Step"),
    "gate": ("#fff6dc", "#a86f00", "", "Decision"),
    "end": ("#e3f3e6", "#2c7a3f", "", "Completed"),
    "stop": ("#fbe6e4", "#b03a2e", "", "Ended early"),
    "todo": ("#f3f4f6", "#7b8794", "6 4", "Not built yet"),
    "info": ("#f5f8fb", "#8a9bad", "3 3", "No step in the flow"),
}


def text(x, y, content, size=13, weight=400, colour=INK, anchor="middle", extra=""):
    return (
        f'<text x="{x:.0f}" y="{y:.0f}" font-size="{size}" font-weight="{weight}" '
        f'fill="{colour}" text-anchor="{anchor}" {extra}>{html.escape(content)}</text>'
    )


def centred_lines(x, y, lines, line_height, *style):
    """Lines of text centred on y."""
    middle = (len(lines) - 1) / 2
    return [text(x, y + (i - middle) * line_height, line, *style) for i, line in enumerate(lines)]


class Diagram:
    """One application type's journey.

    application_type is the ApplicationType constant, and action_enum the enum listing the actions
    on its overview page (None until it has one). teams is [(team type, [role, ...])] and statuses
    is [(status, number of rows)]. actions_in_notes are the actions only the notes describe.
    """

    def __init__(self, file_name, application_type, action_enum, title, subtitle, teams, statuses, notes,
                 actions_in_notes=()):
        self.file_name = file_name
        self.application_type = application_type
        self.action_enum = action_enum
        self.actions = set(actions_in_notes)
        self.title = title
        self.subtitle = subtitle
        self.teams = teams
        self.statuses = statuses
        self.notes = notes
        self.lane_count = sum(len(roles) for _, roles in teams)
        self.row_count = sum(rows for _, rows in statuses)
        self.width = max(STATUS_WIDTH + self.lane_count * LANE_WIDTH + 16, 900)
        self.top = TITLE_HEIGHT + TEAM_HEADER_HEIGHT + ROLE_HEADER_HEIGHT
        self.bottom = self.top + self.row_count * ROW_HEIGHT
        self.boxes = []
        self.lines = []

    # Positions

    def x(self, lane):
        return STATUS_WIDTH + lane * LANE_WIDTH + LANE_WIDTH / 2

    def y(self, row):
        return self.top + row * ROW_HEIGHT + ROW_HEIGHT / 2

    def left(self, lane, row, gate=False):
        return self.x(lane) - (GATE_HALF_WIDTH if gate else BOX_WIDTH / 2), self.y(row)

    def right(self, lane, row, gate=False):
        return self.x(lane) + (GATE_HALF_WIDTH if gate else BOX_WIDTH / 2), self.y(row)

    def above(self, lane, row, gate=False):
        return self.x(lane), self.y(row) - (GATE_HALF_HEIGHT if gate else BOX_HEIGHT / 2)

    def below(self, lane, row, gate=False):
        return self.x(lane), self.y(row) + (GATE_HALF_HEIGHT if gate else BOX_HEIGHT / 2)

    # Drawing

    def step(self, lane, row, title, detail="", email="", kind="step", rows=1, actions=()):
        """A box: what happens, then who or how, then who is emailed.

        actions are the action_enum constants the box stands for, which is what check compares.
        """
        self.actions.update(actions)
        fill, outline, dashes, _ = KINDS[kind]
        x = self.x(lane)
        height = BOX_HEIGHT + (rows - 1) * ROW_HEIGHT
        centre = self.y(row) + (rows - 1) * ROW_HEIGHT / 2

        if kind == "gate":
            corners = [
                (x - GATE_HALF_WIDTH, centre), (x, centre - GATE_HALF_HEIGHT),
                (x + GATE_HALF_WIDTH, centre), (x, centre + GATE_HALF_HEIGHT),
            ]
            points = " ".join(f"{a},{b}" for a, b in corners)
            self.boxes.append(
                f'<polygon points="{points}" fill="{fill}" stroke="{outline}" stroke-width="1.6"/>')
        else:
            radius = 26 if kind in ("end", "stop") else 6
            dash = f' stroke-dasharray="{dashes}"' if dashes else ""
            self.boxes.append(
                f'<rect x="{x - BOX_WIDTH / 2}" y="{centre - height / 2}" width="{BOX_WIDTH}" '
                f'height="{height}" rx="{radius}" fill="{fill}" stroke="{outline}" '
                f'stroke-width="1.6"{dash}/>')

        # (text, size, weight, colour, line height)
        lines = [(line, 13, 600, INK, 16) for line in textwrap.wrap(title, 17 if kind == "gate" else 25)]
        lines += [(line, 11, 400, MUTED, 13.5) for line in textwrap.wrap(detail, 31)]
        lines += [(line, 11, 400, EMAIL, 13.5) for line in textwrap.wrap(email, 31)]
        text_height = sum(line[4] for line in lines)
        if kind != "gate" and text_height > height - 4:
            raise ValueError(f"Too much text for the box '{title}' on '{self.title}'")

        y = centre - text_height / 2
        for content, size, weight, colour, line_height in lines:
            y += line_height
            self.boxes.append(text(x, y - 3.5, content, size, weight, colour))

    def connect(self, points, label=None, label_at=None, dashed=False, both_ways=False):
        path = " ".join(f"{x:.0f},{y:.0f}" for x, y in points)
        dash = ' stroke-dasharray="5 4"' if dashed else ""
        start = ' marker-start="url(#arrow-start)"' if both_ways else ""
        self.lines.append(
            f'<polyline points="{path}" fill="none" stroke="{LINE}" stroke-width="1.7"{dash}{start} '
            f'marker-end="url(#arrow-end)"/>')
        if label:
            x, y = label_at
            width = len(label) * 6.3 + 10
            self.boxes.append(
                f'<rect x="{x - width / 2:.0f}" y="{y - 9:.0f}" width="{width:.0f}" height="18" rx="3" '
                f'fill="#fff" stroke="{GRID}"/>')
            self.boxes.append(text(x, y + 4, label, 11, 600, LINE))

    def draw_statuses(self):
        out = [text((STATUS_WIDTH + 10) / 2, self.top - 14, "Status", 12, 700, MUTED)]
        lanes_right = STATUS_WIDTH + self.lane_count * LANE_WIDTH
        y = self.top
        for i, (status, rows) in enumerate(self.statuses):
            height = rows * ROW_HEIGHT
            if i % 2 == 0:
                out.append(f'<rect x="{STATUS_WIDTH}" y="{y}" width="{lanes_right - STATUS_WIDTH}" '
                           f'height="{height}" fill="#f7f9fb"/>')
            out.append(f'<rect x="10" y="{y}" width="{STATUS_WIDTH - 10}" height="{height}" '
                       f'fill="#eef2f6" stroke="{GRID}"/>')
            out += centred_lines((STATUS_WIDTH + 10) / 2, y + height / 2 + 5,
                                 textwrap.wrap(status, 13), 17, 13, 700)
            y += height
            out.append(f'<line x1="{STATUS_WIDTH}" x2="{lanes_right}" y1="{y}" y2="{y}" stroke="{GRID}"/>')
        return out

    def draw_lanes(self):
        out = []
        x = STATUS_WIDTH
        for team, roles in self.teams:
            width = len(roles) * LANE_WIDTH
            out.append(f'<rect x="{x}" y="{TITLE_HEIGHT}" width="{width}" height="{TEAM_HEADER_HEIGHT}" '
                       f'fill="{TEAM_FILL}" stroke="#fff"/>')
            out += centred_lines(x + width / 2, TITLE_HEIGHT + 30,
                                 textwrap.wrap(team, int(width / 7.6)), 17, 13, 700, "#fff")
            for i, role in enumerate(roles):
                role_top = TITLE_HEIGHT + TEAM_HEADER_HEIGHT
                out.append(f'<rect x="{x}" y="{role_top}" width="{LANE_WIDTH}" '
                           f'height="{ROLE_HEADER_HEIGHT}" fill="{ROLE_FILL}" stroke="#fff"/>')
                out += centred_lines(x + LANE_WIDTH / 2, role_top + 27, textwrap.wrap(role, 27), 15, 12, 600)
                # Solid between team types, dashed between roles in the same team
                style = 'stroke-width="2"' if i == 0 else 'stroke-width="1" stroke-dasharray="4 4"'
                out.append(f'<line x1="{x}" x2="{x}" y1="{self.top}" y2="{self.bottom}" '
                           f'stroke="{GRID}" {style}/>')
                x += LANE_WIDTH
        out.append(f'<line x1="{x}" x2="{x}" y1="{self.top}" y2="{self.bottom}" '
                   f'stroke="{GRID}" stroke-width="2"/>')
        return out

    def draw_key(self, y):
        out = []
        x = 16
        for fill, outline, dashes, name in KINDS.values():
            out.append(f'<rect x="{x}" y="{y - 11}" width="22" height="14" rx="3" fill="{fill}" '
                       f'stroke="{outline}" stroke-width="1.5" stroke-dasharray="{dashes or "none"}"/>')
            out.append(text(x + 29, y + 1, name, 12, 400, MUTED, "start"))
            x += 52 + len(name) * 7
        return out

    def svg(self):
        note_lines = []
        for note in self.notes:
            wrapped = textwrap.wrap(note, int((self.width - 40) / 6.4))
            note_lines += [("• " if i == 0 else "  ") + line for i, line in enumerate(wrapped)]

        key_y = self.bottom + 30
        height = key_y + 34 + len(note_lines) * 18 + 14
        title = html.escape(self.title)
        out = [
            f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {self.width} {height}" '
            f'width="{self.width}" height="{height}" font-family="Arial, Helvetica, sans-serif" '
            f'role="img" aria-label="{title}">',
            f"<title>{title}</title>",
            "<defs>",
            '<marker id="arrow-end" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="8" '
            f'markerHeight="8" orient="auto"><path d="M0,0L10,5L0,10z" fill="{LINE}"/></marker>',
            '<marker id="arrow-start" viewBox="0 0 10 10" refX="1" refY="5" markerWidth="8" '
            f'markerHeight="8" orient="auto"><path d="M10,0L0,5L10,10z" fill="{LINE}"/></marker>',
            "</defs>",
            f'<rect width="{self.width}" height="{height}" fill="#fff"/>',
            text(16, 30, self.title, 20, 700, anchor="start"),
            text(16, 53, self.subtitle, 13, 400, MUTED, "start"),
        ]
        out += self.draw_statuses() + self.draw_lanes() + self.lines + self.boxes + self.draw_key(key_y)
        out += [text(16, key_y + 30 + i * 18, line, 12, anchor="start", extra='xml:space="preserve"')
                for i, line in enumerate(note_lines)]
        return "\n".join(out) + "\n</svg>\n"


UPDATE_NOTE = (
    "Update or further information: an update creates a new version, which only an Application submitter "
    "can resubmit. A further information request keeps the same version, and an External application "
    "editor can also respond to it."
)
WITHDRAW_NOTE = (
    "Withdraw: also possible while the applicant has an update open. It withdraws every version of the "
    "application."
)


def draft_note(prefix):
    return (
        "Draft: the applicant can delete a draft before its first submission. The application reference "
        f"LMS/{prefix}/{{year}}/{{n}}/{{version}} is given on submission."
    )


def extension_and_amendment():
    external, organisation, case_manager, steward, issuer, executor = range(6)
    d = Diagram(
        "extension-and-amendment-application.svg",
        "SCHEDULE_AMENDMENT_APPLICATION",
        "ScheduleWorkProgrammeApplicationActionItem",
        "Extension and amendment application",
        "Schedule and work programme extension and amendment. Carbon storage, seaward production and "
        "landward production licences.",
        teams=[
            ("External contributors", ["Contributors on this application"]),
            ("Organisations", ["Application editor or submitter"]),
            ("Licensing team for the licence type: Offshore production, Onshore production or Carbon storage",
             ["Case manager", "Steward", "Decision issuer"]),
            ("Regulations licensing", ["Decision executor"]),
        ],
        statuses=[
            ("Draft", 3),
            ("Submitted", 5),
            ("DSP uploaded, then Draft decision", 1),
            ("Issue decision", 3),
        ],
        notes=[
            draft_note("EAA"),
            WITHDRAW_NOTE,
            UPDATE_NOTE,
            "After a send back: the case manager corrects the decision record, or returns it to the decision "
            "issuer if the decision support paper (DSP) has not changed since the decision.",
            "Not built yet: the letter can be edited and previewed, but not approved and issued (LMS1-861), "
            "so an extension stops at Issue decision.",
            "Recording a decision does not change the licence schedule. A Schedule administrator (Licence "
            "management) updates it separately.",
            "Case notes: the case manager and steward for the licence type, any Decision issuer and the "
            "Decision executor can add one at any time after submission.",
        ],
        actions_in_notes=["SEND_BACK_TO_ISSUE_DECISION"],
    )

    # Draft
    d.step(organisation, 0, "Start the application", "Choose the licence and confirm the licensee details")
    d.step(organisation, 1, "Fill in the request and supporting information")
    d.step(external, 1, "Help fill in the application", "External application editor, if invited")
    d.step(organisation, 2, "Review and submit", "Application submitter only", "Emails the case managers")
    # Submitted
    d.step(case_manager, 3, "Allocate a steward", "Case manager or any steward", "Emails the steward",
           actions=["ALLOCATE_STEWARD"])
    d.step(steward, 4, "Ready for a decision?", kind="gate")
    d.step(steward, 5, "Request an update or further information", "Steward or case manager",
           "Emails submitters and licence contact", actions=["REQUEST_UPDATE"])
    d.step(organisation, 5, "Resubmit the update, or respond",
           email="Emails the case managers and allocated steward")
    d.step(external, 5, "Help with the update, or respond", "External application editor")
    d.step(case_manager, 6, "Withdraw with a reason", "Case manager or allocated steward",
           "Emails submitters and licence contact", kind="stop", actions=["WITHDRAW"])
    d.step(steward, 7, "Upload the decision support paper (DSP)", "Allocated steward or case manager",
           actions=["UPLOAD_DSP"])
    # DSP uploaded, then Draft decision
    d.step(case_manager, 8, "Record the decision, or correct it after a send back", "Can be saved as a draft",
           actions=["RECORD_DECISION", "RESUME_DRAFT_DECISION", "CORRECT_DECISION_RECORD"])
    # Issue decision
    d.step(issuer, 9, "Decision record correct?", kind="gate", actions=["SEND_BACK_TO_RECORD_DECISION"])
    d.step(issuer, 10, "Prepare the decision letter", "Edit and preview", actions=["PREPARE_DECISION_LETTER"])
    d.step(issuer, 11, "Approve and issue the letter", "Moves to Complete (LMS1-861)", kind="todo")
    d.step(executor, 3, "Can add case notes", "No other action in LMS on this application", kind="info", rows=9,
           actions=["ADD_CASE_NOTE"])

    d.connect([d.below(organisation, 0), d.above(organisation, 1)])
    d.connect([d.left(organisation, 1), d.right(external, 1)], dashed=True, both_ways=True)
    d.connect([d.below(organisation, 1), d.above(organisation, 2)])
    d.connect([d.right(organisation, 2), (d.x(case_manager), d.y(2)), d.above(case_manager, 3)])
    d.connect([d.right(case_manager, 3), (d.x(steward), d.y(3)), d.above(steward, 4, gate=True)])
    d.connect([d.below(steward, 4, gate=True), d.above(steward, 5)],
              "Needs more", (d.x(steward) + 44, d.y(4) + 63))
    d.connect([d.left(steward, 5), d.right(organisation, 5)])
    d.connect([d.left(organisation, 5), d.right(external, 5)], dashed=True, both_ways=True)
    d.connect([d.above(organisation, 5), (d.x(organisation), d.y(4)), d.left(steward, 4, gate=True)],
              "Resubmitted or responded", (d.x(case_manager) - 20, d.y(4)))
    outcome_x = d.x(steward) + LANE_WIDTH / 2 + 12
    d.connect([d.right(steward, 4, gate=True), (outcome_x, d.y(4)), (outcome_x, d.y(6)), d.right(case_manager, 6)],
              "Withdraw", (d.x(steward), d.y(6)))
    d.connect([(outcome_x, d.y(6)), (outcome_x, d.y(7)), d.right(steward, 7)],
              "Ready", (outcome_x + 2, d.y(6) + 48))
    d.connect([d.left(steward, 7), (d.x(case_manager), d.y(7)), d.above(case_manager, 8)])
    d.connect([d.right(case_manager, 8), (d.x(issuer), d.y(8)), d.above(issuer, 9, gate=True)])
    d.connect([d.left(issuer, 9, gate=True), (d.x(case_manager), d.y(9)), d.below(case_manager, 8)],
              "No: send back", (d.x(steward) - 10, d.y(9)))
    d.connect([d.below(issuer, 9, gate=True), d.above(issuer, 10)], "Yes", (d.x(issuer) + 24, d.y(9) + 63))
    d.connect([d.below(issuer, 10), d.above(issuer, 11)], dashed=True)
    return d


def continuation():
    external, organisation, reviewer, case_manager, issuer = range(5)
    d = Diagram(
        "continuation-application.svg",
        "CONTINUATION_APPLICATION",
        "LicenceContinuationActionItem",
        "Licence continuation application",
        "Continue into the next term or phase. Seaward production and landward production licences only.",
        teams=[
            ("External contributors", ["Contributors on this application"]),
            ("Organisations", ["Application editor or submitter"]),
            ("Licensing team for the licence type: Offshore or Onshore production",
             ["Continuation reviewer", "Case manager"]),
            ("Regulations licensing", ["Continuation issuer"]),
        ],
        statuses=[("Draft", 3), ("Submitted", 4), ("Issue decision", 2), ("Complete", 1)],
        notes=[
            draft_note("CA"),
            WITHDRAW_NOTE,
            UPDATE_NOTE,
            "Case managers are emailed about continuations but cannot act on them. Continuation reviewers are "
            "not emailed: they find new work in their work area. Whether that is intended is an open question "
            "in the system testing summary.",
            "There is no send back: once confirmed, a continuation can only be issued.",
            "Case notes: any Continuation reviewer or Decision issuer, the Continuation issuer and the "
            "Decision executor can add one at any time after submission.",
        ],
        actions_in_notes=["ADD_CASE_NOTE"],
    )

    # Draft
    d.step(organisation, 0, "Start the application", "Choose the licence and confirm the licensee details")
    d.step(organisation, 1, "Fill in the continuation requirements",
           "Work programme, operators, other requirements")
    d.step(external, 1, "Help fill in the application", "External application editor, if invited")
    d.step(organisation, 2, "Review and submit", "Application submitter only", "Emails the case managers")
    # Submitted
    d.step(reviewer, 3, "Ready to confirm?", kind="gate")
    d.step(reviewer, 4, "Request an update or further information", email="Emails submitters and licence contact",
           actions=["REQUEST_UPDATE"])
    d.step(organisation, 4, "Resubmit the update, or respond", email="Emails the case managers")
    d.step(external, 4, "Help with the update, or respond", "External application editor")
    d.step(reviewer, 5, "Withdraw with a reason", email="Emails submitters and licence contact", kind="stop",
           actions=["WITHDRAW_CONTINUATION"])
    d.step(reviewer, 6, "Confirm the continuation", actions=["CONFIRM_CONTINUATION"])
    d.step(case_manager, 3, "Emailed only",
           "Told about each submission, resubmission and response. Cannot act on a continuation",
           kind="info", rows=4)
    # Issue decision
    d.step(issuer, 7, "Prepare the continuation letter", "Edit and preview")
    d.step(issuer, 8, "Approve and issue the letter", email="Emails submitters")
    # Complete
    d.step(issuer, 9, "Continuation complete", kind="end")

    d.connect([d.below(organisation, 0), d.above(organisation, 1)])
    d.connect([d.left(organisation, 1), d.right(external, 1)], dashed=True, both_ways=True)
    d.connect([d.below(organisation, 1), d.above(organisation, 2)])
    d.connect([d.right(organisation, 2), (d.x(reviewer), d.y(2)), d.above(reviewer, 3, gate=True)])
    d.connect([d.below(reviewer, 3, gate=True), d.above(reviewer, 4)],
              "Needs more", (d.x(reviewer) + 44, d.y(3) + 63))
    d.connect([d.left(reviewer, 4), d.right(organisation, 4)])
    d.connect([d.left(organisation, 4), d.right(external, 4)], dashed=True, both_ways=True)
    d.connect([d.above(organisation, 4), (d.x(organisation), d.y(3)), d.left(reviewer, 3, gate=True)],
              "Resubmitted or responded", (d.x(organisation) - 2, d.y(3) - 16))
    outcome_x = d.x(reviewer) + LANE_WIDTH / 2 + 6
    d.connect([d.right(reviewer, 3, gate=True), (outcome_x, d.y(3)), (outcome_x, d.y(5)), d.right(reviewer, 5)],
              "Withdraw", (outcome_x - 26, d.y(5) - 56))
    d.connect([(outcome_x, d.y(5)), (outcome_x, d.y(6)), d.right(reviewer, 6)],
              "Ready", (outcome_x - 20, d.y(5) + 58))
    d.connect([d.below(reviewer, 6), (d.x(reviewer), d.y(7)), d.left(issuer, 7)])
    d.connect([d.below(issuer, 7), d.above(issuer, 8)])
    d.connect([d.below(issuer, 8), d.above(issuer, 9)])
    return d


def licence_assignment():
    organisation, regulator = range(2)
    d = Diagram(
        "licence-assignment-application.svg",
        "LICENCE_ASSIGNMENT_APPLICATION",
        None,
        "Licence assignment application (in development)",
        "Change the licensees, equity, beneficial interests or operators on a licence. Part of LMS2.",
        teams=[
            ("Organisations", ["Application editor or submitter"]),
            ("Regulator teams", ["Not defined in LMS yet"]),
        ],
        statuses=[("Draft", 4), ("Not built yet", 1)],
        notes=[
            "Only the draft exists today. It can be started, filled in and deleted, but not submitted.",
            "One application can cover several licences, all of the same licence type: carbon storage, seaward "
            "or landward production.",
            "External contributors are not part of this journey yet.",
            "The application is only available where the LMS2 release features are enabled (enable-lms2).",
        ],
    )

    d.step(organisation, 0, "Start the application", "Choose the licences, give a reference and planned date")
    d.step(organisation, 1, "Select the changes being made to each licence")
    d.step(organisation, 2, "Answer the application questions", "The questions depend on the changes selected")
    d.step(organisation, 3, "Review and submit", "Shown on the task list as not available", kind="todo")
    d.step(regulator, 4, "Review and decision", "No roles, statuses or steps defined yet", kind="todo")

    d.connect([d.below(organisation, 0), d.above(organisation, 1)])
    d.connect([d.below(organisation, 1), d.above(organisation, 2)])
    d.connect([d.below(organisation, 2), d.above(organisation, 3)], dashed=True)
    d.connect([d.right(organisation, 3), (d.x(regulator), d.y(3)), d.above(regulator, 4)], dashed=True)
    return d


# Add each new application type's function here
JOURNEYS = [extension_and_amendment, continuation, licence_assignment]

# Statuses the diagrams show as something other than a band on the left
STATUSES_NOT_IN_BANDS = {
    "DELETED": "the draft note",
    "WITHDRAWN": "the withdraw step",
}


def enum_constants(source):
    """The constants of a Java enum, each with its first string argument if it has one."""
    source = re.sub(r"/\*.*?\*/", "", source, flags=re.DOTALL)
    source = re.sub(r"//[^\n]*", "", source)
    body = source[re.search(r"\benum\s+\w+[^{]*{", source).end():]
    constants = {}
    depth = 0
    current = None
    for token in re.findall(r'"(?:\\.|[^"\\])*"|\w+|[^\w\s]', body):
        if depth == 0 and token in ";}":
            break
        if token in "({":
            depth += 1
        elif token in ")}":
            depth -= 1
        elif depth == 0 and re.fullmatch(r"[A-Z][A-Z0-9_]*", token):
            current = token
            constants[current] = None
        elif depth == 1 and token.startswith('"') and current and constants[current] is None:
            constants[current] = token[1:-1]
    return constants


def find_problems(diagrams):
    problems = []

    types_in_code = set(enum_constants((LICENCE_PACKAGE / "application/ApplicationType.java").read_text("utf-8")))
    types_drawn = {diagram.application_type for diagram in diagrams}
    problems += [f"{name}: application type has no diagram" for name in sorted(types_in_code - types_drawn)]
    problems += [f"{name}: diagram is for an application type that no longer exists"
                 for name in sorted(types_drawn - types_in_code)]

    action_enums = {
        path.stem: set(enum_constants(source))
        for path in sorted(LICENCE_PACKAGE.rglob("*ActionItem.java"))
        if "CommonApplicationAction" in (source := path.read_text("utf-8"))
    }
    for name in sorted(set(action_enums) - {diagram.action_enum for diagram in diagrams}):
        problems.append(f"{name}: application actions that no diagram is linked to")
    for diagram in diagrams:
        if diagram.action_enum and diagram.action_enum not in action_enums:
            problems.append(f"{diagram.file_name}: {diagram.action_enum} not found")
            continue
        actions = action_enums.get(diagram.action_enum, set())
        problems += [f"{diagram.file_name}: action {action} is not on the diagram"
                     for action in sorted(actions - diagram.actions)]
        problems += [f"{diagram.file_name}: action {action} no longer exists"
                     for action in sorted(diagram.actions - actions)]

    bands = " | ".join(status for diagram in diagrams for status, _ in diagram.statuses).lower()
    statuses = enum_constants((LICENCE_PACKAGE / "application/ApplicationStatus.java").read_text("utf-8"))
    problems += [f"{name}: status '{display_name}' is not on any diagram"
                 for name, display_name in statuses.items()
                 if display_name.lower() not in bands and name not in STATUSES_NOT_IN_BANDS]

    for diagram in diagrams:
        path = OUTPUT_FOLDER / diagram.file_name
        if not path.exists() or path.read_text("utf-8") != diagram.svg():
            problems.append(f"{diagram.file_name}: out of date, run build")
    expected = {diagram.file_name for diagram in diagrams}
    problems += [f"{path.name}: not drawn by this script" for path in sorted(OUTPUT_FOLDER.glob("*.svg"))
                 if path.name not in expected]
    return problems


def main():
    command = sys.argv[1] if len(sys.argv) == 2 else None
    if command not in ("build", "check"):
        sys.exit(__doc__)

    diagrams = [journey() for journey in JOURNEYS]
    if command == "build":
        OUTPUT_FOLDER.mkdir(parents=True, exist_ok=True)
        for diagram in diagrams:
            (OUTPUT_FOLDER / diagram.file_name).write_text(diagram.svg(), encoding="utf-8", newline="\n")
            print(f"Wrote {diagram.file_name}")

    problems = find_problems(diagrams)
    for problem in problems:
        print(f"PROBLEM  {problem}")
    if problems:
        sys.exit(1)
    print("The diagrams have every application type, action and status in the code")


if __name__ == "__main__":
    main()
