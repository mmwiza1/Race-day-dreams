#!/usr/bin/env python3
"""Audit only: REPORT.md, .pdf, .docx, the workbook and pictures of diagrams, all from the audit documents.
Needs pandoc, Playwright's Chromium and MERMAID=path to mermaid.min.js."""
import csv, html, json, os, re, subprocess, sys
from PIL import Image
from openpyxl import Workbook
from openpyxl.styles import Alignment, Font, PatternFill
from openpyxl.utils import get_column_letter
D = "docs/post-0.35-comprehensive-product-audit"; A = f"{D}/report-assets"; os.makedirs(A, exist_ok=True)
read = lambda n: open(f"{D}/{n}").read()
load = lambda n: json.load(open(f"{D}/data/{n}.json"))
F, SC, BL, RM, SS, FE, J, SH = (load(n) for n in ("findings", "scorecard", "backlog", "roadmap", "screen-scores", "features", "journeys", "screens"))
def part(name, start, end=None):
    s = read(name); i = s.index(start); i = s.index("\n", i) + 1; j = s.index(end, i) if end else len(s); return s[i:j].strip()
def render(jobs):
    js = """const {chromium}=require('playwright');const fs=require('fs');(async()=>{const b=await chromium.launch();const jobs=JSON.parse(fs.readFileSync(process.argv[2]));
    for(const j of jobs){const p=await b.newPage({deviceScaleFactor:2,viewport:{width:j.w||1100,height:900}});await p.setContent(j.html,{waitUntil:'load'});
    if(j.mermaid){await p.addScriptTag({path:process.env.MERMAID});await p.evaluate(async()=>{mermaid.initialize({startOnLoad:false,theme:'neutral',flowchart:{useMaxWidth:false}});await mermaid.run()})}
    if(j.pdf)await p.pdf({path:j.out,format:'A4',printBackground:true,margin:{top:'18mm',bottom:'18mm',left:'16mm',right:'16mm'},displayHeaderFooter:true,headerTemplate:'<span></span>',footerTemplate:'<div style="font-size:8px;width:100%;text-align:center;color:#666">Race Day Dreams product audit, 0.35.0-test1 &middot; page <span class="pageNumber"></span> of <span class="totalPages"></span></div>'});
    else await (await p.$(j.sel)).screenshot({path:j.out});await p.close()}await b.close()})()"""
    open("/tmp/_r.js", "w").write(js); json.dump(jobs, open("/tmp/_j.json", "w")); subprocess.run(["node", "/tmp/_r.js", "/tmp/_j.json"], check=True)
mer = lambda s: re.findall(r"```mermaid\n(.*?)```", s, re.S)
nav, arch, fut = mer(read("NAVIGATION.md")), mer(read("ARCHITECTURE.md")), mer(read("JOURNEYS.md"))
dia = {"map-overall": nav[0], "map-architecture": arch[0]}
# A "Now" and "Proposed" pair is drawn as two left-to-right diagrams, one above the other.
pair = {k: [(n, "flowchart LR\n" + b) for n, b in re.findall(r"subgraph (\w+)\n(.*?)\n  end", v, re.S)] for k, v in (("journey-programme", fut[0]), ("journey-session", fut[1]))}
wrap = lambda b: f"<html><body style='margin:0;background:#fff;font-family:Arial'>{b}</body></html>"
bars = "".join(f"<tr><td style='padding:3px 10px 3px 0;text-align:right'>{x['area']}</td><td style='width:560px'><div style='display:flex;align-items:center'><div style='height:14px;border-radius:0 4px 4px 0;background:#2a78d6;width:{x['score']*5}px'></div><span style='margin-left:6px'>{x['score']}</span></div></td></tr>" for x in sorted(SC, key=lambda x: -x["score"]))
render([dict(html=wrap(f"<div id=x style='display:inline-block;padding:8px'><pre class=mermaid>{html.escape(v)}</pre></div>"), mermaid=1, sel="#x", out=f"{A}/{k}.png", w=1500) for k, v in dia.items()]
    + [dict(html=wrap("<div id=x style='display:inline-block;padding:8px'>" + "".join(f"<b style='font-size:20px'>{'Now' if n == 'Now' else 'Proposed, not built'}</b><pre class=mermaid>{html.escape(b)}</pre>" for n, b in v) + "</div>"), mermaid=1, sel="#x", out=f"{A}/{k}.png", w=1700) for k, v in pair.items()]
    + [dict(html=wrap(f"<div id=x style='display:inline-block;padding:10px;color:#191919;font-size:14px'><table cellspacing=0>{bars}</table></div>"), sel="#x", out=f"{A}/scores.png", w=900)])
def strip(name, shots):
    ims = []
    for s in shots:
        im = Image.open(f"{D}/screenshots/{s}.webp").convert("RGB").crop((0, 66, 1080, 1794)); ims.append(im.resize((540, 864)))
    out = Image.new("RGB", (len(ims) * 560 - 20, 864), "white")
    for i, im in enumerate(ims): out.paste(im, (i * 560, 0))
    out.save(f"{A}/{name}.jpg", quality=86)
strip("fig-calendar", ["cal-day", "nav01-result", "sess-2"]); strip("fig-builders", ["wiz-1", "pref-1", "gprev-3"]); strip("fig-good", ["home-plan-1", "races-1", "cal-month-2"]); strip("fig-large", ["big-home-1", "big-prog-1", "big-cal-1"])
high = [f for f in F if f["severity"] == "High"]
cnt = lambda k, v, L=F: sum(1 for x in L if x[k] == v)
scored = [x for x in SS if x["overall"] is not None]; top = sorted(scored, key=lambda x: (-x["overall"], x["id"]))
total = round(sum(x["weight"] * x["score"] for x in SC) / 100)
def cov(L, p): return ", ".join(f"{sum(1 for x in L if x[p] == s)} {w}" for s, w in (("Interactively verified", "by hand"), ("Automatically verified against production architecture", "by tests on real storage"), ("Partially verified", "partly"), ("Verified using applicable prior evidence", "by earlier evidence"), ("Source inspected only", "source only"), ("Blocked by environment or device limitations", "blocked")) if any(x[p] == s for x in L))
C20 = load("completion-20i"); P20 = load("parity-20i"); J20 = load("journeys-20i"); S20 = list(csv.DictReader(open(f"{D}/data/screen-scores-20i.csv")))
def c20(kind, plat, cl): return sum(r["type"] == kind and r["platform"] == plat and r["evidence_20i"] in cl for r in C20)
rowsof = (("Used in the real app, with pictures", ("Automated native UI interaction with visual evidence", "Not needed")), ("Partly", ("Partial verification",)), ("Earlier tests only", ("Applicable earlier automated evidence",)), ("Source only", ("Source inspection only",)), ("Not possible here", ("Blocked",)))
cov20 = "| | Android screens | iPhone screens | Android journeys | iPhone journeys |\n|---|---|---|---|---|\n" + "".join(f"| {n} | " + " | ".join(str(c20(k, p, c)) for k in ("screen", "journey") for p in ("Android", "iPhone")) + " |\n" for n, c in rowsof) + "| **In scope** | " + " | ".join(f"**{sum(r['type'] == k and r['platform'] == p for r in C20)}**" for k in ("screen", "journey") for p in ("Android", "iPhone")) + " |"
tot = {p: [int(x["total"]) for x in S20 if x["platform"] == p and x["total"]] for p in ("Android", "iPhone")}
sc20 = f"Scored by platform in 20I: {len(tot['Android'])} Android pages with a mean of {sum(tot['Android'])/len(tot['Android']):.0f}, and {len(tot['iPhone'])} iPhone pages with a mean of {sum(tot['iPhone'])/len(tot['iPhone']):.0f}. The iPhone widget pages are the lowest, at 20."
diff = [x for x in P20 if x["state"].startswith(("Broken", "Missing"))]
par20 = f"{len(P20)} capabilities were compared; {sum(x['state'] == 'Same' for x in P20)} gave the same result. Faults and gaps:\n\n| What | Android | iPhone | Finding |\n|---|---|---|---|\n" + "".join(f"| {x['capability']} | {x['android']} | {x['iphone']} | {x['findings'] or '–'} |\n" for x in diff) + "\n![HYROX practice: Android ready to start, iPhone waiting for ever](report-assets/parity-practice.jpg)\n\n![Widget settings on Android and iPhone](report-assets/parity-widgets.jpg)\n\nAll rows: [PARITY.md](PARITY.md)."
R = f"""---
title: "Race Day Dreams: product audit after 0.35"
subtitle: "0.35.0-test1, version code 52. December 2026"
---

# Executive summary

{read('EXECUTIVE_SUMMARY.md').split(chr(10), 2)[2].strip().replace('## ', '### ')}

![Scores by area. One reviewer's judgement, to about five points either way.](report-assets/scores.png)

# Scope, method and baseline

The audit covers the published 0.35.0-test1 and the source it was built from: features, journeys, screens, coaching, data, architecture, performance, security,
accessibility and competitors. No app code was changed and nothing was fixed. All data was invented.

20A to 20H used the published Android app by hand on an Android 9 emulator with 26 weeks of synthetic training. Checkpoint 20I then sent an automatic walker through the published Android app
(Android 15 emulator) and, for the first time, the published iPhone app (iPhone 17 and iPhone SE simulators, iOS 26.5). It pressed, typed, saved and restarted; every picture was looked at. Tests used the
app's own database code. Coaching was simulated over whole seasons. **No phone, watch or screen reader was used.**

Built and tested commit `a080a7e6a`, release commit `b52f5b550`. Details: [BASELINE_AND_HISTORY.md](BASELINE_AND_HISTORY.md).

# How much was checked

| What | Count | Android | iPhone |
|---|---|---|---|
| Features | {len(FE)} | {cov(FE,'android_evidence')} | {cov(FE,'iphone_evidence')} |
| Screens and surfaces | {len(SH)} | {cov(SH,'android_evidence')} | {cov(SH,'iphone_evidence')} |
| Journeys | {len(J)} | {cov(J,'android_evidence')} | {cov(J,'iphone_evidence')} |

The table is the result of 20A to 20H, kept as it was. Surfaces include dialogs, widgets and system pages.

**After checkpoint 20I:**

{cov20}

Used is not the same as finished: 21 journeys were finished on Android and 14 on iPhone. Three more were tried on iPhone and could not be finished because of the app: HYROX practice, moving a run and\nwidget settings. Automatic use with pictures is not the same as a person using a phone. Every screen that was not opened is listed with its reason in [COMPLETION_20I.md](COMPLETION_20I.md).

# Key findings

{len(F)} findings: {cnt('severity','Critical')} critical, {cnt('severity','High')} high, {cnt('severity','Medium')} medium, {cnt('severity','Low')} low, {cnt('severity','Informational')} for information. Of these, {cnt('classification','Confirmed defect')} are confirmed defects.
The rest are coaching, usability, accessibility and structural issues, missing features and phone checks. No closed finding was confirmed as broken again.
{len(F)-41} are new in 20I; every changed severity or text is in `data/findings-changes-20i.csv`.

| Finding | What happens | What to do |
|---|---|---|
""" + "".join(f"| **{f['id']}** {f['title']} | {f['impact']} | {f['remediation']} |\n" for f in high) + f"""
![Left: Monday's planned gym day in Calendar. Middle: what opens on Android. Right: the session list that should have been used.](report-assets/fig-calendar.jpg)

All findings with steps, evidence and source lines: [FINDINGS.md](FINDINGS.md).

# Product maturity

Weighted total **{total} of 100**. Weights were fixed before scoring.

| Area | Score | 0.26 | Confidence | Held back by |
|---|---|---|---|---|
""" + "".join(f"| {x['area']} | {x['score']} | {x['score_026'] or '–'} | {x['confidence']} | {x['held_back_by']} |\n" for x in SC) + f"""
Notes on comparing with 0.26 are in [SCORECARD.md](SCORECARD.md).

# Features and function

{part('FUNCTIONAL.md','## Joins between features','## Time')}

Bests, corrections, deletions and timed work behaved correctly in {145} tests and ten real-storage journeys. The catalogue has 516 exercises, 511 of them selectable, and every
production picture was viewed. More in [FUNCTIONAL.md](FUNCTIONAL.md).

# Navigation and journeys

![The app's main map](report-assets/map-overall.png)

{len(J)} journeys were mapped. The ways to start training are not too many: each suits where the athlete already is, and they lead to one recorder, one live workout and one climbing
session. The trouble is naming, and links that open something else.

**Today and proposed: making a programme.** The lower part of each diagram is a proposal, not the app.

![Making a programme, now and proposed](report-assets/journey-programme.png)

**Today and proposed: opening a gym day.**

![Opening a gym day, now and proposed](report-assets/journey-session.png)

More: [JOURNEYS.md](JOURNEYS.md), [NAVIGATION.md](NAVIGATION.md), [ENTRY_POINTS.md](ENTRY_POINTS.md).

# Android and iPhone compared

{par20}

# Screens

{sc20}

The highest and lowest pages of the first review, on Android:

| Highest | Score | Lowest | Score |
|---|---|---|---|
""" + "".join(f"| {a['name']} | {a['overall']} | {b['name']} | {b['overall']} |\n" for a, b in zip(top[:7], top[::-1][:7])) + f"""
![Pages worth keeping as they are: Today, Races, month calendar](report-assets/fig-good.jpg)

![The older programme form, the current one, and its preview with a 14-minute workout for a 45-minute request](report-assets/fig-builders.jpg)

All scores: [SCREENS.md](SCREENS.md) and, by platform, [SCREEN_SCORES_20I.md](SCREEN_SCORES_20I.md). Dashboards, design and forms: [DESIGN.md](DESIGN.md).

# Coaching

## A season with three half marathons and a HYROX

{part('COACHING.md','## A season with three half','## Is strength progression')}

## Workout length

{part('COACHING.md','## Does a workout fill','## By discipline')}

{part('COACHING.md','### The two programme builders','### Research')}

## Maturity by discipline

{part('COACHING.md','## Coaching maturity','Highest-value')}

Simulated athletes show how the rules behave, not that people would improve. Research and sources: [COACHING.md](COACHING.md).

# Architecture

![Parts of the app](report-assets/map-architecture.png)

## Two programme builders

{part('ARCHITECTURE.md','## Programme builder investigation','## Data integrity')}

# Data, performance, security and privacy

## Data integrity

{part('ARCHITECTURE.md','## Data integrity','## Performance')}

## Performance

{part('ARCHITECTURE.md','## Performance','## Security and privacy')}

## Security and privacy

{part('ARCHITECTURE.md','## Security and privacy','## Release engineering')}

# Accessibility

{part('DESIGN.md','## Accessibility','Guidance used')}

{part('DESIGN.md','## Accessibility and design, checked again','**Proposals')}

![Largest text with the dark theme](report-assets/fig-large.jpg)

# Competitors

{part('COMPETITORS.md','## Where Race Day Dreams stands','## ') if '## ' in part('COMPETITORS.md','## Where Race Day Dreams stands') else part('COMPETITORS.md','## Where Race Day Dreams stands')}

No competitor was used by hand. Table, prices and sources: [COMPETITORS.md](COMPETITORS.md).

# Recommendations and releases

The owner approved this order on 26 December 2026. Each release waits for its own start. Sizes: S small, M medium, L large.

| Release | Aim | Findings | Size | Risk |
|---|---|---|---|---|
""" + "".join(f"| **{r['release']}** {r['title']} | {r['objective']} | {', '.join(r['findings'].split()) or '–'} | {r['effort']} | {r['risk']} |\n" for r in RM) + """
Checks and finish lines for each: [ROADMAP.md](ROADMAP.md). Every finding in order: [BACKLOG.md](BACKLOG.md).

# Limits of this audit

- No phone, watch or real health data. Speed, battery, GPS and screen readers are unknown.
- An emulator and simulators only. The iPhone file is unsigned, so Apple Health and widgets on a Home Screen could not be tried.
- 13 Android and 37 iPhone surfaces were not opened or not finished; each has a written reason.
- Scores are one reviewer's judgement.
- One linked paper of 28 could not be read again.
- Competitor facts come from their pages, stores and reviews.

# Conclusion

The base is sound: data is safe, the coaching is explained and honest, and one engine serves both phones. What stands between this app and a very good one is not another
feature. It is an iPhone app where everything works, links that open the right page, one clear way to make a strength programme, workouts of the length asked for, and proof on a real phone.
"""
def widths(m):
    rows = [[re.sub(r"[*`]|\]\(.*?\)", "", c) for c in l.strip("|").split("|")] for l in m[0].strip().split("\n")]
    size = [min(60, max(max(len(w) for r in rows if len(r) > i for w in r[i].split() or [""]) + 3, max(len(r[i]) for r in rows if len(r) > i))) for i in range(len(rows[0]))]
    L = m[0].split("\n"); L[1] = "|" + "|".join("-" * n for n in size) + "|"; return "\n".join(L)
R = re.sub(r"(?:^\|.*\n)+", widths, R, flags=re.M); open(f"{D}/REPORT.md", "w").write(R)
os.chdir(D)
subprocess.run(["pandoc", "REPORT.md", "-o", "REPORT.docx"], check=True)
css = "body{font:10.5pt/1.5 Arial,Helvetica,sans-serif;color:#191919}h1{font-size:18pt;margin-top:26px;border-bottom:1px solid #ddd;break-after:avoid}h2{font-size:13pt;break-after:avoid}h3{font-size:12pt;break-after:avoid}h1.title{font-size:26pt;border:0;margin-top:30mm}table{border-collapse:collapse;width:100%;font-size:8.8pt;margin:10px 0}th,td{border-bottom:1px solid #ddd;padding:4px 6px;text-align:left;vertical-align:top}th{background:#f2f3fa}tr{break-inside:avoid}figure{margin:12px 0;break-inside:avoid}img{max-width:100%;max-height:150mm;display:block;margin:auto}figcaption{font-size:8.8pt;color:#555;text-align:center;margin-top:4px}code{font-size:9pt}a{color:#005ac2;text-decoration:none}nav{break-after:page}"
open("/tmp/_c.css", "w").write(css)
h = subprocess.run(["pandoc", "REPORT.md", "-t", "html5", "-s", "--toc", "--toc-depth=1", "--embed-resources", "-c", "/tmp/_c.css"], check=True, capture_output=True, text=True).stdout
render([dict(html=h, pdf=1, out="REPORT.pdf")])
# Word: full-width tables, header fill, readable size.
from docx import Document
from docx.shared import Pt, Mm
from docx.oxml.ns import qn
from docx.oxml import OxmlElement
d = Document("REPORT.docx")
for s in d.sections: s.page_width, s.page_height, s.left_margin, s.right_margin = Mm(210), Mm(297), Mm(18), Mm(18)
for t in d.tables:
    n = len(t.columns); lens = [min(60, max(11, max(len(c.text) for c in col.cells))) for col in t.columns]; W = 174
    t.autofit = False
    for i, col in enumerate(t.columns):
        w = Mm(max(22, W * lens[i] / sum(lens))); col.width = w
        for c in col.cells: c.width = w
    for ri, row in enumerate(t.rows):
        for c in row.cells:
            for p in c.paragraphs:
                p.paragraph_format.space_after = Pt(2)
                for r in p.runs: r.font.size = Pt(8.5); r.font.bold = r.font.bold or ri == 0
            b = OxmlElement("w:tcBorders"); e = OxmlElement("w:bottom"); [e.set(qn("w:" + k), v) for k, v in (("val", "single"), ("sz", "4"), ("color", "CCCCCC"))]; b.append(e); c._tc.get_or_add_tcPr().append(b)
for sh in d.inline_shapes:
    k = min(1, Mm(174) / sh.width, Mm(150) / sh.height); sh.width, sh.height = int(sh.width * k), int(sh.height * k)
d.save("REPORT.docx")
wb = Workbook(); wb.remove(wb.active)
def sheet(name, rows, cols):
    w = wb.create_sheet(name); w.append([c.replace("_", " ").capitalize() if c.islower() or "_" in c else c for c in cols])
    for r in rows: w.append([" ".join(v) if isinstance(v, list) else v for v in (r.get(c) for c in cols)])
    for c in w[1]: c.font = Font(bold=True); c.fill = PatternFill("solid", fgColor="E1E2EC")
    for i, c in enumerate(cols, 1):
        w.column_dimensions[get_column_letter(i)].width = min(60, max(10, max(len(str(x.value or "")) for x in w[get_column_letter(i)][:60]) + 2))
    for row in w.iter_rows(min_row=2):
        for c in row: c.alignment = Alignment(wrap_text=True, vertical="top")
    w.freeze_panes = "C2"; w.auto_filter.ref = w.dimensions; return w
w = sheet("Scorecard", SC, ["area", "weight", "score", "score_20h", "score_026", "confidence", "evidence", "held_back_by", "why_changed"]); n = len(SC) + 1
w.append([]); w.append(["Weighted total", f"=SUM(B2:B{n})", f"=SUMPRODUCT(B2:B{n},C2:C{n})/B{n+2}"]); w.cell(n + 2, 3).number_format = "0"; w.auto_filter.ref = f"A1:I{n}"
sheet("Backlog", BL, list(BL[0])); sheet("Findings", F, list(F[0])); sheet("Roadmap", RM, list(RM[0]))
sheet("Screen scores", SS, [c for c in SS[0]]); sheet("Features", FE, list(FE[0])); sheet("Journeys", J, list(J[0]))
sheet("20I completion", C20, list(C20[0])); sheet("20I platform scores", S20, list(S20[0])); sheet("20I parity", P20, list(P20[0])); sheet("20I journeys", J20, list(J20[0]))
with open("data/findings-changes-20i.csv") as fh: ch = list(csv.DictReader(fh))
sheet("20I finding changes", ch, list(ch[0])); wb.save("AUDIT_WORKBOOK.xlsx"); print("report built", len(R.split()), "words")
