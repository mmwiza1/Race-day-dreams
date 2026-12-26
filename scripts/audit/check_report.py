#!/usr/bin/env python3
"""Audit only: checks the finished audit. Fails on a broken id, link, count, score, picture or private detail."""
import csv, glob, json, os, re, sys, zipfile
D = "docs/post-0.35-comprehensive-product-audit"; bad = []; load = lambda n: json.load(open(f"{D}/data/{n}.json"))
F = {x["id"]: x for x in load("findings")}; S = {x["id"] for x in load("screens")}; J = {x["id"] for x in load("journeys")}; FE = {x["id"] for x in load("features")}
pics = {r["picture"]: r for r in csv.DictReader(open(f"{D}/data/screenshots.csv"))}
def need(ok, what): bad.append(what) if not ok else None
texts = {f: open(f).read() for f in glob.glob(f"{D}/*.md")}
for f, t in texts.items():
    for i in re.findall(r"\b(?:FUNC|INT|UX|UI|NAV|ACC|COACH|DATA|ARCH|PERF|SEC|PRIV|REL|DOC)-\d\d\b", t): need(i in F, f"{f}: {i}")
    for i in re.findall(r"\bS\d{3}\b", t): need(i in S, f"{f}: {i}")
    for i in re.findall(r"\bJ\d\d\b", t): need(i in J, f"{f}: {i}")
    for l in re.findall(r"\]\((?!http|#|mailto)([^)]+)\)", t): need(os.path.exists(os.path.join(D, l.split("#")[0])), f"{f}: link {l}")
    need("LARGETEXT" not in t and "To verify" not in t, f"{f}: placeholder")
for i, x in F.items():
    need(all(x[k] for k in ("evidence", "source", "remediation", "steps", "impact")), f"{i}: empty field")
    for n in re.findall(r"S\d{3}", x["screens"]): need(n in S, f"{i}: {n}")
    for n in re.findall(r"\b[a-z]+(?:-[a-z]+)*-?\d*(?:-\d+)?\b", x["evidence"]):
        if re.match(r"(onb|home|plan|cal|str|str-prog|sess|gprev|pref|gen|bld|wiz|tmpl|prog|races|weekly|big-\w+|empty-\w+|planned|gymnow)-(\d+|a|b|day|month|why)$", n): need(n in pics, f"{i}: picture {n}")
B = load("backlog"); need({b["id"] for b in B} == set(F), "backlog and findings differ")
need(sum(x["weight"] for x in load("scorecard")) == 100, "weights")
W = (25, 20, 15, 15, 10, 10, 5)
for x in load("screen-scores"):
    s = [x[k] for k in ("Functional correctness", "Usability", "Information hierarchy", "Accessibility", "Data", "Visual consistency", "Responsiveness")]; w = sum(a for a, b in zip(W, s) if b is not None)
    if x["overall"] is not None: need(w >= 75 and x["overall"] == round(sum(a * b for a, b in zip(W, s) if b is not None) / w), f"{x['id']}: score")
for r in pics.values(): need(os.path.exists(r["path"]), r["path"])
for n in ("features", "screens", "journeys"):
    for p in ("android_evidence", "iphone_evidence"):
        t = texts[f"{D}/COVERAGE.md"]; rows = [x for x in load(n) if x[p] != "Not applicable"]; need(f"(of {len(rows)})" in t, f"coverage {n} {p}")
need(texts[f"{D}/COMPETITORS.md"].count("http") > 10, "competitor sources"); need(texts[f"{D}/COACHING.md"].count("http") >= 3 and texts[f"{D}/COACHING.md"].count("RESEARCH-AND") == 3, "coaching sources")
C = load("completion-20i"); A = sum(r["type"] == "screen" and r["platform"] == "Android" and r["evidence_20i"].startswith("Automated native") for r in C); I = sum(r["type"] == "screen" and r["platform"] == "iPhone" and r["evidence_20i"].startswith("Automated native") for r in C)
need(f"| {A} | {I} |" in texts[f"{D}/COVERAGE.md"] and f"| {A} | {I} |" in texts[f"{D}/REPORT.md"], "20I coverage differs between documents")
total = round(sum(x["weight"] * x["score"] for x in load("scorecard")) / 100)
for f in ("EXECUTIVE_SUMMARY.md", "SCORECARD.md", "REPORT.md"): need(re.search(rf"\b{total} of 100", texts[f"{D}/{f}"]), f"{f}: total is not {total}")
need(f"{len(F)} findings:" in texts[f"{D}/REPORT.md"], "REPORT.md: number of findings")
al = [i for r in load("roadmap") for i in r["findings"].split()] + ["REL-01", "REL-02"]; need(sorted(al) == sorted(F), "a finding has no place, or two")
book = zipfile.ZipFile(f"{D}/AUDIT_WORKBOOK.xlsx"); word = zipfile.ZipFile(f"{D}/REPORT.docx").read("word/document.xml").decode(); need(f"{total} of 100" in re.sub("<[^>]+>", "", word), "REPORT.docx total")
import openpyxl; wb = openpyxl.load_workbook(f"{D}/AUDIT_WORKBOOK.xlsx", read_only=True); need(sum(1 for _ in wb["Findings"].iter_rows()) - 1 == len(F), "workbook findings")
import subprocess; pdf = subprocess.run(["pdftotext", f"{D}/REPORT.pdf", "-"], capture_output=True, text=True).stdout; need(f"{total} of 100" in pdf and f"{len(F)} findings:" in " ".join(pdf.split()), "REPORT.pdf figures")
need("0.35.2" not in "".join(t for f, t in texts.items()), "0.35.2 is still mentioned")
ix = texts[f"{D}/README.md"]
for f in os.listdir(D):
    if f != "README.md": need(f in ix, f"not in index: {f}")
priv = re.compile(r"[\w.+-]+@[\w-]+\.\w+|AIza[\w-]{30}|gh[pousr]_\w{30}|BEGIN [A-Z ]*PRIVATE KEY")
for root, _, fs in os.walk(D):
    for f in fs:
        p = os.path.join(root, f); t = open(p, errors="ignore").read() if f.rsplit(".")[-1] in ("md", "csv", "json", "tsv", "txt") else "".join(zipfile.ZipFile(p).read(n).decode("utf8", "ignore") for n in zipfile.ZipFile(p).namelist() if n.endswith(".xml")) if f.endswith(("docx", "xlsx")) else ""
        for m in priv.findall(t): need("noreply" in m or "example" in m, f"{p}: private {m[:6]}…")
print("\n".join(sorted(set(bad))) or f"All checks pass: {len(F)} findings, {len(S)} surfaces, {len(J)} journeys, {len(FE)} features, {len(pics)} pictures"); sys.exit(bool(bad))
