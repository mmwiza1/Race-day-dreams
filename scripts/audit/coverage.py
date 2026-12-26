#!/usr/bin/env python3
"""Audit only: writes the inventories and the coverage matrix from inventory.py and evidence.json."""
import collections, csv, json, os, sys
sys.path.insert(0, os.path.dirname(__file__))
from inventory import FEATURES, JOURNEYS, screens
D = "docs/post-0.35-comprehensive-product-audit"
EV = json.load(open(f"{D}/data/evidence.json")) if os.path.exists(f"{D}/data/evidence.json") else {}
IOS = "Prior evidence (simulator run or shared code)"

def rows(items, kind):
    for x in items:
        e = EV.get(x["id"], {})
        x["android_evidence"] = e.get("android", "Not verified") if "Android" in x.get("platforms", "Android") else "Not applicable"
        x["iphone_evidence"] = e.get("iphone", "Source only") if "iPhone" in x.get("platforms", "Android and iPhone") else "Not applicable"
        x["shots"] = " ".join(e.get("shots", [])); x["note"] = e.get("note", ""); x["type"] = kind
        yield x

def write(name, data):
    data = list(data)
    with open(f"{D}/data/{name}.csv", "w", newline="") as f:
        w = csv.DictWriter(f, data[0].keys(), lineterminator="\n"); w.writeheader(); w.writerows(data)
    json.dump(data, open(f"{D}/data/{name}.json", "w"), indent=1, ensure_ascii=False)
    return data

s = write("screens", rows(screens(), "screen"))
name = {x["id"]: x["name"] for x in s}
f = write("features", rows([dict(id=a, name=b, purpose=c, screens=d, architecture=e, platforms="Android and iPhone") for a, b, c, d, e in FEATURES], "feature"))
j = write("journeys", rows([dict(id=a, name=b, platforms="Android and iPhone") for a, b in JOURNEYS], "journey"))
write("coverage-matrix", [{k: x[k] for k in ("type", "id", "name", "platforms", "android_evidence", "iphone_evidence", "shots", "note")} for x in f + s + j])
out = ["""# Coverage

Made by `scripts/audit/coverage.py`. Reading source is never counted as interactive.

## Final result, after checkpoint 20I

"""]
AUTO = "Automated native UI interaction with visual evidence"
if os.path.exists(f"{D}/data/completion-20i.json"):
    C = json.load(open(f"{D}/data/completion-20i.json")); Q = json.load(open(f"{D}/data/journeys-20i.json"))
    kinds = [k for k in (AUTO, "Partial verification", "Applicable earlier automated evidence", "Source inspection only", "Blocked")]
    out.append("| Screens and surfaces | Android | iPhone |\n| --- | ---: | ---: |\n")
    n = lambda k, p: sum(r["type"] == "screen" and r["platform"] == p and (k is None or r["evidence_20i"] in ((k, "Not needed") if k == AUTO else (k,))) for r in C)
    out += [f"| {k} | {n(k, 'Android')} | {n(k, 'iPhone')} |\n" for k in kinds if n(k, "Android") + n(k, "iPhone")]
    out.append(f"| **In scope** | **{n(None, 'Android')}** | **{n(None, 'iPhone')}** |\n")
    out.append("\nAn automatic walker did this with the published files on an emulator and simulators. No phone was used.\n\n| Journeys J01 to J28 | Android | iPhone |\n| --- | ---: | ---: |\n")
    g = lambda ks, p: sum(x[p] in ks and x["id"][0] == "J" for x in Q)
    for label, ks in (("**Finished**", ("Finished", "Finished, with a fault")), ("of those, with a fault on the way", ("Finished, with a fault",)), ("**Tried, not finished** because of the app", ("Could not be finished",)), ("**Partly walked**", ("Partly walked",)), ("**Not walked**, earlier tests only", ("Earlier evidence only",)), ("**Not possible here**", ("Not possible here",))):
        out.append(f"| {label} | {g(ks, 'android')} | {g(ks, 'iphone')} |\n")
    out.append("\nA journey that was tried is not a journey that works: each one is in [JOURNEYS_20I.md](JOURNEYS_20I.md). Screens still to verify, with reasons, are in\n[COMPLETION_20I.md](COMPLETION_20I.md); phone checks are in [DEVICE_CHECKLIST.md](DEVICE_CHECKLIST.md). Features were not counted again in 20I.\n")
out.append("\n## Original result of 20A to 20H, kept for comparison\n")
for label, d in (("Features", f), ("Screens and surfaces", s), ("Journeys", j)):
    for p in ("android", "iphone"):
        use = [x for x in d if x[p + "_evidence"] != "Not applicable"]
        c = collections.Counter(x[p + "_evidence"] for x in use)
        out.append(f"\n**{label}, {'Android' if p == 'android' else 'iPhone'}** (of {len(use)}): " + "; ".join(f"{k} {v} ({100*v/len(use):.0f}%)" for k, v in c.most_common()) + ".\n")
open(f"{D}/COVERAGE.md", "w").write("".join(out))
inv = ["# Features and screens\n\nMade by `scripts/audit/coverage.py` from `scripts/audit/inventory.py`. The same rows are in `data/` as CSV and JSON.\n\n## Features\n\n| ID | Feature | Purpose | Screens | Main code |\n| --- | --- | --- | --- | --- |\n"]
inv += [f"| {x['id']} | {x['name']} | {x['purpose']} | {x['screens']} | {x['architecture']} |\n" for x in f]
inv.append("\n## Screens and surfaces\n\n| ID | Surface | Kind | Reach | Android opens it by | iPhone route | Needs |\n| --- | --- | --- | --- | --- | --- | --- |\n")
inv += [f"| {x['id']} | {x['name']} | {x['kind']} | {x['reach']} | `{x['android']}` | `{x['iphone']}` | {x['needs']} |\n" for x in s]
open(f"{D}/INVENTORY.md", "w").write("".join(inv))
print(open(f"{D}/COVERAGE.md").read())
