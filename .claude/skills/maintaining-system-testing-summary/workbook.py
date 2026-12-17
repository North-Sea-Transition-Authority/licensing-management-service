"""Read and write the LMS system testing summary workbook in its house style.

The workbook is documentation/businessandtechnical/system-testing/lms-system-testing-summary.xlsx.
Every test tab has four columns (ID | Test | Description | Comment) and is a list of sections, each a
blue band with a title and description, followed by its tests. The Users tab is Role | Account.

Commands (run from the repository root with Python 3 and openpyxl):

  python workbook.py dump   <xlsx>                      print every tab, flag stubs and open items
  python workbook.py export <xlsx> <tab> [<json>]       write a tab as JSON (stdout if no file)
  python workbook.py render <xlsx> <tab> <json>         replace a tab's content from JSON, in house style

A tab that does not exist yet is created by render, before the Users tab.

JSON for a test tab:
  {"sections": [{"title": "...", "description": "...", "comment": null,
                 "tests": [{"name": "...", "description": "...", "comment": null}]}]}
JSON for the Users tab:
  {"accounts": [{"role": "...", "account": "..."}]}

IDs are not stored in the JSON: render numbers them section-test (01-001) from the order given.
"""
import json
import re
import sys

import openpyxl
from openpyxl.formatting.formatting import ConditionalFormattingList
from openpyxl.styles import Alignment, Border, Font, PatternFill, Side
from openpyxl.worksheet.properties import PageSetupProperties

ID_RE = re.compile(r"^\d{2}-\d{3}$")
HEADER_A1 = {"id", "application types"}
FLAG_RE = re.compile(r"^(To confirm|Known defect|Not built yet)", re.I)

FONT = "Arial"
TEXT = "FF262626"
TITLE = "FF1F4E78"
FLAG = "FFC00000"
HEADER_FILL = PatternFill("solid", fgColor="FF1F4E78")
SECTION_FILL = PatternFill("solid", fgColor="FFDDEBF7")
RULE = Side(style="thin", color="FFD9D9D9")
SECTION_RULE = Side(style="thin", color="FF9BC2E6")
TOP_WRAP = Alignment(wrap_text=True, vertical="top")
TEST_WIDTHS = {"A": 9, "B": 40, "C": 80, "D": 55}
USER_WIDTHS = {"A": 56, "B": 60}


def clean(value):
    if isinstance(value, str):
        value = value.strip()
        return value or None
    return value


def is_users(name):
    return name.strip().lower() == "users"


def has_header(ws):
    a1, b1 = clean(ws["A1"].value), clean(ws["B1"].value)
    return (isinstance(a1, str) and a1.lower() in HEADER_A1) or (isinstance(b1, str) and b1.lower() == "test")


# ---------------------------------------------------------------------------------------------------------------
# Reading
# ---------------------------------------------------------------------------------------------------------------
def read_tests(ws):
    """Sections and tests from a test tab. Tolerates hand-added rows:

    - a row whose ID cell holds a section-test ID, or is empty but has a test name or description, is a test;
    - any other row with text in column A is a section (title in A, description in C);
    - tests before any section go into an untitled section, so a bare list a tester typed is kept.
    """
    sections = []
    for row in ws.iter_rows(min_row=2 if has_header(ws) else 1, max_col=4):
        a, b, c, d = (clean(cell.value) for cell in row) if len(row) == 4 else (None,) * 4
        if a is None and b is None and c is None and d is None:
            continue
        if (a is not None and ID_RE.match(str(a))) or (a is None and (b is not None or c is not None)):
            if not sections:
                sections.append({"title": None, "description": None, "comment": None, "tests": []})
            sections[-1]["tests"].append({"name": b, "description": c, "comment": d})
        else:
            sections.append({"title": a, "description": c if c is not None else b, "comment": d, "tests": []})
    return {"sections": sections}


def read_users(ws):
    accounts = []
    for row in ws.iter_rows(min_row=2 if clean(ws["A1"].value) == "Role" else 1, max_col=2):
        role, account = (clean(cell.value) for cell in row)
        if role is None and account is None:
            continue
        accounts.append({"role": role, "account": account})
    return {"accounts": accounts}


def read(ws):
    return read_users(ws) if is_users(ws.title) else read_tests(ws)


# ---------------------------------------------------------------------------------------------------------------
# Writing
# ---------------------------------------------------------------------------------------------------------------
def reset(ws):
    for rng in list(ws.merged_cells.ranges):
        ws.unmerge_cells(str(rng))
    if ws.max_row:
        ws.delete_rows(1, ws.max_row)
    if ws.max_column > 4:
        ws.delete_cols(5, ws.max_column)
    ws.conditional_formatting = ConditionalFormattingList()
    ws.data_validations.dataValidation = []
    ws.auto_filter.ref = None
    for key in list(ws.row_dimensions):
        ws.row_dimensions[key].height = None
    for key in list(ws.column_dimensions):
        del ws.column_dimensions[key]


def header(ws, titles):
    for col, title in enumerate(titles, start=1):
        cell = ws.cell(row=1, column=col, value=title)
        cell.font = Font(name=FONT, size=10, bold=True, color="FFFFFFFF")
        cell.fill = HEADER_FILL
        cell.alignment = Alignment(vertical="center")
    ws.row_dimensions[1].height = 22
    ws.freeze_panes = "A2"
    ws.print_title_rows = "1:1"
    ws.page_setup.orientation = "landscape"
    ws.page_setup.fitToWidth = 1
    ws.page_setup.fitToHeight = 0
    ws.sheet_properties.pageSetUpPr = PageSetupProperties(fitToPage=True)
    ws.sheet_view.showGridLines = False


def body(ws, row, col, value, bold=False, color=TEXT, fill=None, rule=RULE):
    cell = ws.cell(row=row, column=col, value=value)
    cell.font = Font(name=FONT, size=10, bold=bold, color=color)
    cell.alignment = TOP_WRAP
    cell.border = Border(bottom=rule)
    cell.fill = fill or PatternFill()
    return cell


def render_tests(ws, data):
    reset(ws)
    header(ws, ["ID", "Test", "Description", "Comment"])
    r = 2
    for s_no, section in enumerate(data["sections"], start=1):
        values = [section.get("title"), None, section.get("description"), section.get("comment")]
        for col, value in enumerate(values, start=1):
            body(ws, r, col, value, bold=col == 1, color=TITLE if col == 1 else TEXT,
                 fill=SECTION_FILL, rule=SECTION_RULE)
        ws.merge_cells(start_row=r, start_column=1, end_row=r, end_column=2)
        r += 1
        for t_no, test in enumerate(section.get("tests", []), start=1):
            comment = test.get("comment")
            flagged = isinstance(comment, str) and FLAG_RE.match(comment)
            body(ws, r, 1, f"{s_no:02d}-{t_no:03d}")
            body(ws, r, 2, test.get("name"))
            body(ws, r, 3, test.get("description"))
            body(ws, r, 4, comment, color=FLAG if flagged else TEXT)
            r += 1
    for col, width in TEST_WIDTHS.items():
        ws.column_dimensions[col].width = width


def render_users(ws, data):
    reset(ws)
    header(ws, ["Role", "Account"])
    for r, account in enumerate(data["accounts"], start=2):
        body(ws, r, 1, account.get("role"), bold=account.get("role") is not None)
        body(ws, r, 2, account.get("account"))
    for col, width in USER_WIDTHS.items():
        ws.column_dimensions[col].width = width


def get_or_create(wb, name):
    if name in wb.sheetnames:
        return wb[name]
    users = next((i for i, n in enumerate(wb.sheetnames) if is_users(n)), len(wb.sheetnames))
    return wb.create_sheet(name, users)


def validate(data, users):
    if users:
        assert isinstance(data.get("accounts"), list), "Users JSON needs an 'accounts' list"
        return
    assert isinstance(data.get("sections"), list), "test tab JSON needs a 'sections' list"
    for s in data["sections"]:
        assert s.get("title"), f"every section needs a title: {s}"
        for t in s.get("tests", []):
            assert t.get("name") and t.get("description"), f"every test needs a name and description: {t}"


# ---------------------------------------------------------------------------------------------------------------
# Commands
# ---------------------------------------------------------------------------------------------------------------
def dump(path):
    wb = openpyxl.load_workbook(path)
    open_items = []
    for ws in wb.worksheets:
        data = read(ws)
        print(f"=== {ws.title}")
        if is_users(ws.title):
            for a in data["accounts"]:
                print(f"  {a['role'] or '':<45} {a['account'] or ''}")
            continue
        if not data["sections"]:
            print("  STUB: tab has no sections or tests")
        for s_no, s in enumerate(data["sections"], start=1):
            print(f"  [{s_no:02d}] {s['title'] or '(no section title)'} -- {s['description'] or ''}"
                  + (f"  || {s['comment']}" if s["comment"] else ""))
            if not s["tests"]:
                print("       STUB: section has no tests")
            for t_no, t in enumerate(s["tests"], start=1):
                tid = f"{s_no:02d}-{t_no:03d}"
                print(f"       {tid} {t['name'] or '(no name)'} | {t['description'] or '(no description)'}"
                      + (f" || {t['comment']}" if t["comment"] else ""))
                if isinstance(t["comment"], str) and FLAG_RE.match(t["comment"]):
                    open_items.append(f"{ws.title} {tid}: {t['comment']}")
    if open_items:
        print("\n=== Open items (To confirm / Known defect / Not built yet)")
        for item in open_items:
            print(f"  {item}")


def export(path, tab, out=None):
    wb = openpyxl.load_workbook(path)
    if tab not in wb.sheetnames:
        sys.exit(f"No tab named {tab!r}. Tabs: {wb.sheetnames}")
    text = json.dumps(read(wb[tab]), indent=2, ensure_ascii=False)
    if out:
        with open(out, "w", encoding="utf-8") as f:
            f.write(text + "\n")
    else:
        print(text)


def render(path, tab, spec):
    with open(spec, encoding="utf-8") as f:
        data = json.load(f)
    validate(data, is_users(tab))
    wb = openpyxl.load_workbook(path)
    ws = get_or_create(wb, tab)
    (render_users if is_users(tab) else render_tests)(ws, data)
    try:
        wb.save(path)
    except PermissionError:
        sys.exit(f"Could not save {path}: it is probably open in Excel. Close it and run render again.")
    count = len(data["accounts"]) if is_users(tab) else sum(len(s.get("tests", [])) for s in data["sections"])
    print(f"Rendered {tab!r}: {count} {'accounts' if is_users(tab) else 'tests'}")


if __name__ == "__main__":
    args = sys.argv[1:]
    if len(args) == 2 and args[0] == "dump":
        dump(args[1])
    elif len(args) in (3, 4) and args[0] == "export":
        export(*args[1:])
    elif len(args) == 4 and args[0] == "render":
        render(*args[1:])
    else:
        sys.exit(__doc__)
