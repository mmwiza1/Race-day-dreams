#!/usr/bin/env python3
"""Audit only: the report of campaign 001 from its own documents, so that nothing is written twice.
Writes REPORT.md, REPORT.docx, REPORT.pdf and CAMPAIGN_WORKBOOK.xlsx. Needs pandoc, python-docx, openpyxl and Playwright's Chromium."""
import csv, json, os, re, subprocess, tempfile
D = "docs/assurance/campaign-001"; T = tempfile.mkdtemp()
PARTS = [("SUMMARY.md", "Summary"), ("SCORECARD.md", "Scores"), ("25B-ANDROID.md", "Android"), ("25C-IPHONE.md", "iPhone and parity"), ("25D-JOURNEYS.md", "Journeys and links"), ("25E-COACHING.md", "Coaching over months"),
         ("25F-REFERENCE_WORKOUTS.md", "Six real workouts"), ("25K-STRENGTH-REQUIREMENTS.md", "The owner's strength requirements"), ("25G-DATA.md", "Data and updates"), ("25H-TECHNICAL.md", "Architecture, reliability, security, performance"),
         ("25I-PRODUCT.md", "Product, words, artwork, accessibility"), ("COMPETITORS.md", "Competitors"), ("ROADMAP.md", "Roadmap"), ("DEVICE_CHECKLIST.md", "Checks on a phone"), ("RESOURCES.md", "Machines and reused evidence")]
def body(name, title):
    s = open(f"{D}/{name}").read().strip(); s = re.sub(r"^# .*\n", "", s, count=1)
    out, code = [], False
    for l in s.split("\n"):
        if l.startswith("```"): code = not code
        out.append("#" + l if l.startswith("#") and not code else l)
    return f"# {title}\n\n" + "\n".join(out).strip()
def widths(m):
    rows = [[re.sub(r"[*`]|\]\(.*?\)", "", c) for c in l.strip().strip("|").split("|")] for l in m[0].strip().split("\n")]
    if len(rows[0]) > 10:  # Too wide for a page: two tables, each with the first column.
        cells = [[c.strip() for c in l.strip().strip("|").split("|")] for l in m[0].strip().split("\n")]; half = (len(cells[0]) + 1) // 2
        two = ["\n".join("| " + " | ".join(c[:1] + part(c)) + " |" for c in cells) for part in (lambda c: c[1:half], lambda c: c[half:])]
        return "\n\n".join(widths([t]) for t in two) + "\n"
    cap = 36 if len(rows[0]) > 5 else 48
    size = [round(min(cap, max(8, 1.7 * max([len(w) for r in rows if len(r) > i and not set(r[i].strip()) <= set("-: ") for w in r[i].split()] or [1]) + 3, max(len(r[i]) for r in rows if len(r) > i)))) for i in range(len(rows[0]))]
    L = m[0].split("\n"); a = [c.strip() for c in L[1].strip().strip("|").split("|")]
    L[1] = "|" + "|".join("-" * k + (":" if x.endswith(":") else "") for k, x in zip(size, a)) + "|"; return "\n".join(L)
F = json.load(open(f"{D}/data/findings.json"))
R = "---\ntitle: \"Race Day Dreams: product assurance campaign 001\"\nsubtitle: \"Published version 0.39.0-test1, build 57. December 2026\"\n---\n\n"
R += "\n\n".join(body(n, t) for n, t in PARTS[:-4]) + "\n\n# Findings\n\nEach finding with steps, cause, advice and test: [FINDINGS.md](FINDINGS.md).\n\n| | Finding | Kind | Severity | Where | Release |\n| --- | --- | --- | --- | --- | --- |\n"
R += "".join(f"| {f['id']} | {f['title']} | {f['kind']} | {f['severity']} | {f['platforms']} | {f['release']} |\n" for f in sorted(F, key=lambda f: ("Critical High Medium Low".split().index(f["severity"]), f["id"])))
R += "\n" + "\n\n".join(body(n, t) for n, t in PARTS[-4:]) + "\n"
assert "@@" not in R, re.findall(r"@@\w+@@", R)
R = re.sub(r"(?:^\|.*(?:\n|$))+", widths, R, flags=re.M); open(f"{D}/REPORT.md", "w").write(R)
os.chdir(D)
subprocess.run(["pandoc", "REPORT.md", "-o", "REPORT.docx", "--toc", "--toc-depth=1"], check=True)
css = "@page{size:A4}body{font:10pt/1.5 Arial,Helvetica,sans-serif;color:#191919;max-width:none;margin:0;padding:0}h1{font-size:18pt;margin-top:0;border-bottom:1px solid #ddd;break-before:page;break-after:avoid}h1.title{break-before:auto;border:0;font-size:26pt;margin-top:60mm}h2{font-size:13pt;break-after:avoid}h3{font-size:11pt;break-after:avoid}table{border-collapse:collapse;width:100%;font-size:8.5pt;margin:8px 0;display:table}td,th{border-bottom:1px solid #ddd;padding:4px 6px;vertical-align:top;text-align:left;overflow-wrap:anywhere}th{background:#eef0f7}tr{break-inside:avoid}img{max-width:100%;max-height:150mm}a{color:#2f4b8f;text-decoration:none}code{font-size:8.5pt;overflow-wrap:anywhere}pre{white-space:pre-wrap}#TOC{break-before:page}"
open(f"{T}/c.css", "w").write(css)
h = subprocess.run(["pandoc", "REPORT.md", "-t", "html5", "-s", "--toc", "--toc-depth=1", "--embed-resources", "-c", f"{T}/c.css"], check=True, capture_output=True, text=True).stdout
open(f"{T}/r.html", "w").write(h)
open(f"{T}/r.js", "w").write("""const {chromium}=require('playwright');(async()=>{const b=await chromium.launch();const p=await b.newPage();await p.goto('file://'+process.argv[2]);
await p.pdf({path:process.argv[3],format:'A4',printBackground:true,margin:{top:'16mm',bottom:'16mm',left:'16mm',right:'16mm'},displayHeaderFooter:true,headerTemplate:'<span></span>',footerTemplate:'<div style="font:8px Arial;width:100%;text-align:center;color:#666">Race Day Dreams, campaign 001 &middot; <span class="pageNumber"></span> / <span class="totalPages"></span></div>'});await b.close()})()""")
subprocess.run(["node", f"{T}/r.js", f"{T}/r.html", os.path.abspath("REPORT.pdf")], check=True)
from docx import Document
from docx.shared import Pt, Mm
from docx.oxml.ns import qn
from docx.oxml import OxmlElement
d = Document("REPORT.docx")
for s in d.sections: s.page_width, s.page_height, s.left_margin, s.right_margin = Mm(210), Mm(297), Mm(18), Mm(18)
for t in d.tables:
    lens = [min(60, max(8, max(len(c.text) for c in col.cells))) for col in t.columns]; W = 174; low = min(16, W / len(lens)); t.autofit = False
    w = [max(low, W * x / sum(lens)) for x in lens]; w = [x * W / sum(w) for x in w]
    words = [max([len(x) for c in col.cells for x in c.text.split()] or [1]) for col in t.columns]; full = [max(len(c.text) for c in col.cells) for col in t.columns]
    z = [min(36 if len(full) > 5 else 48, max(8, 1.7 * a + 3, b)) for a, b in zip(words, full)]; w = [174 * x / sum(z) for x in z]
    for i, col in enumerate(t.columns):
        col.width = Mm(w[i])
        for c in col.cells: c.width = Mm(w[i])
    for ri, row in enumerate(t.rows):
        for c in row.cells:
            for p in c.paragraphs:
                p.paragraph_format.space_after = Pt(2)
                for r in p.runs: r.font.size = Pt(8.5); r.font.bold = r.font.bold or ri == 0
            b = OxmlElement("w:tcBorders"); e = OxmlElement("w:bottom"); [e.set(qn("w:" + k), v) for k, v in (("val", "single"), ("sz", "4"), ("color", "CCCCCC"))]; b.append(e); c._tc.get_or_add_tcPr().append(b)
for sh in d.inline_shapes: k = min(1, Mm(174) / sh.width, Mm(150) / sh.height); sh.width, sh.height = int(sh.width * k), int(sh.height * k)
d.save("REPORT.docx")
from openpyxl import Workbook
from openpyxl.styles import Alignment, Font, PatternFill
from openpyxl.utils import get_column_letter
wb = Workbook(); wb.remove(wb.active)
def sheet(name, rows):
    if not rows: return
    w = wb.create_sheet(name); cols = list(rows[0]); w.append([c.replace("_", " ").capitalize() if c.islower() else c for c in cols])
    for r in rows: w.append([int(v) if isinstance(v, str) and re.fullmatch(r"\d{1,9}", v) else v for v in r.values()])
    for c in w[1]: c.font = Font(bold=True); c.fill = PatternFill("solid", fgColor="E1E2EC")
    for i in range(1, len(cols) + 1): w.column_dimensions[get_column_letter(i)].width = min(60, max(10, max(len(str(x.value or "")) for x in w[get_column_letter(i)][:60]) + 2))
    for row in w.iter_rows(min_row=2):
        for c in row: c.alignment = Alignment(wrap_text=True, vertical="top")
    w.freeze_panes = "C2"; w.auto_filter.ref = w.dimensions
def data(n): return list(csv.DictReader(open(f"data/{n}"), delimiter="\t" if n.endswith("tsv") else ","))
for name, f in (("Scorecard", "scorecard.csv"), ("Findings", "findings.csv"), ("Coverage", "coverage.csv"), ("Page scores", "screen-scores.csv"), ("Parity", "parity.csv"), ("Pictures", "pictures.csv"), ("Linked answers", "linked-answers.tsv"), ("Migrations", "migrations.tsv"), ("Deliberate faults", "deliberate-faults.tsv"), ("Illustrations", "illustration-review.csv")):
    sheet(name, data(f))
wb.save("CAMPAIGN_WORKBOOK.xlsx"); print("report built:", len(R.split()), "words")
