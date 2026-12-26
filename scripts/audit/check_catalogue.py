#!/usr/bin/env python3
"""Audit only: structural checks on exercise-catalogue.tsv (made by AuditCatalogue035Test)."""
import collections, csv, sys
r = list(csv.DictReader(open(sys.argv[1]), delimiter="\t", quoting=csv.QUOTE_NONE))
C = collections.Counter
print("definitions", len(r), "| selectable", C(x["selectable"] for x in r), "| automatic", C(x["automatic"] for x in r))
s = [x for x in r if x["selectable"] == "true"]
print("no artwork", sum(not x["artwork"] for x in s), "| unique artwork", len({x["artwork"] for x in r if x["artwork"]}))
d = C(x["artwork"] for x in s if x["artwork"])
print("shared artwork", [(k, [y["name"] for y in s if y["artwork"] == k]) for k, v in d.items() if v > 1])
print("no guide", [x["id"] for x in s if x["guide_words"] == "0"])
print("contradictions", [(x["id"], x["contradictions"]) for x in s if x["contradictions"]])
print("substitutes", sorted(C(min(int(x["substitutes_full_gym"]), 5) for x in s).items()))
print("no substitute", [x["name"] for x in s if x["substitutes_full_gym"] == "0"])
print("duplicate names", [k for k, v in C(x["name"].lower() for x in s).items() if v > 1])
for c in ("category", "suitability", "profile", "role"):
    print(c, dict(C(x[c] for x in s)))
al = collections.defaultdict(set)
for x in s:
    for a in x["aliases"].split("; "):
        if a: al[a.lower()].add(x["name"])
print("alias used twice", {k: sorted(v) for k, v in al.items() if len(v) > 1})
print("without a picture:", "; ".join(x["name"] for x in s if not x["artwork"]))
