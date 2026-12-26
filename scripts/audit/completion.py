#!/usr/bin/env python3
"""Audit 20I only: the completion matrix. One row per surface, state, journey and platform.

data/coverage-original-20h.json is the frozen result of 20A-20H. data/evidence-20i.json holds only what
20I itself did, so the two can always be told apart."""
import collections, csv, json, os
D = "docs/post-0.35-comprehensive-product-audit"
CLASSES = ["Direct interactive traversal", "Automated native UI interaction with visual evidence",
           "Automated assertions without visual inspection", "Applicable earlier interactive evidence",
           "Applicable earlier automated evidence", "Source inspection only", "Partial verification", "Unverified", "Blocked"]
STATES = ["Empty", "Sparse history", "Populated", "Extensive history", "Loading", "Error", "Invalid input", "Missing permission",
          "Active workout", "Interrupted workout", "Partial workout", "Completed workout", "Several goals", "Archived goals",
          "Fatigue adjustment", "Light", "Dark", "Large text", "Small screen"]
old = json.load(open(f"{D}/data/coverage-original-20h.json"))
path = f"{D}/data/evidence-20i.json"
new = json.load(open(path)) if os.path.exists(path) else {}
rows = []
for x in old:
    if x["type"] == "feature": continue
    for p in ("android", "iphone"):
        was = x[p + "_evidence"]
        if was == "Not applicable": continue
        need = {"Interactively verified": "Keep; score if unscored", "Source inspected only": "Open, use and look at it"}.get(was, "Check the earlier evidence still applies; open where practical")
        e = new.get(x["id"], {}).get(p, {})
        assert not e or e["class"] in CLASSES, (x["id"], e)
        done = "Not needed" if was == "Interactively verified" and not e else e.get("class", "Outstanding")
        rows.append(dict(type=x["type"], id=x["id"], name=x["name"], platform="Android" if p == "android" else "iPhone", original_evidence=was,
                         needed=need, evidence_20i=done, walks=" ".join(e.get("walks", [])), states="; ".join(e.get("states", [])), remaining=e.get("remaining", "")))
for n, s in enumerate(STATES, 1):
    for p in ("android", "iphone"):
        e = new.get("STATE:" + s, {}).get(p, {})
        rows.append(dict(type="state", id=f"T{n:02}", name=s, platform="Android" if p == "android" else "iPhone", original_evidence="See SYNTHETIC_ATHLETES.md",
                         needed="Shown on the screens it matters to", evidence_20i=e.get("class", "Outstanding"), walks=" ".join(e.get("walks", [])), states="", remaining=e.get("remaining", "")))
with open(f"{D}/data/completion-20i.csv", "w", newline="") as f:
    w = csv.DictWriter(f, rows[0].keys(), lineterminator="\n"); w.writeheader(); w.writerows(rows)
json.dump(rows, open(f"{D}/data/completion-20i.json", "w"), indent=1, ensure_ascii=False)
o = ["# Checkpoint 20I: completion matrix\n\nMade by `scripts/audit/completion.py`. Every row is in [data/completion-20i.csv](data/completion-20i.csv). The result of 20A to 20H is kept unchanged in [data/coverage-original-20h.json](data/coverage-original-20h.json).\n"]
for kind, label in (("screen", "Screens and surfaces"), ("journey", "Journeys"), ("state", "App states")):
    o.append(f"\n## {label}\n\n| | Android | iPhone |\n| --- | ---: | ---: |\n")
    n = {p: [r for r in rows if r["type"] == kind and r["platform"] == p] for p in ("Android", "iPhone")}
    o.append(f"| In scope | {len(n['Android'])} | {len(n['iPhone'])} |\n")
    if kind != "state":
        for k in sorted({r["original_evidence"] for r in rows if r["type"] == kind}):
            o.append(f"| Before 20I: {k.lower()} | " + " | ".join(str(sum(r["original_evidence"] == k for r in n[p])) for p in n) + " |\n")
    for k in ["Not needed"] + CLASSES + ["Outstanding"]:
        c = [sum(r["evidence_20i"] == k for r in n[p]) for p in n]
        if any(c): o.append(f"| 20I: {'already used by hand before 20I' if k == 'Not needed' else k.lower()} | {c[0]} | {c[1]} |\n")
for p in ("Android", "iPhone"):
    left = [r for r in rows if r["platform"] == p and (r["evidence_20i"] in ("Outstanding", "Source inspection only", "Partial verification", "Unverified", "Blocked", "Applicable earlier automated evidence"))]
    o.append(f"\n## Not used or not finished in 20I, {p} ({len(left)})\n\n| ID | What | 20I | Why |\n| --- | --- | --- | --- |\n")
    o += [f"| {r['id']} | {r['name']} | {r['evidence_20i']} | {r['remaining'] or 'NOT EXPLAINED'} |\n" for r in left]
open(f"{D}/COMPLETION_20I.md", "w").write("".join(o))
print("".join(o)[:2300])
