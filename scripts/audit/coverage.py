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
out = ["# Coverage\n\nMade by `scripts/audit/coverage.py`. Reading source is never counted as interactive.\n"]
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
