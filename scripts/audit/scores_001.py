#!/usr/bin/env python3
"""Audit only: the page scores of campaign 001, on the scale and weights of the 0.35 audit.

Each page begins with its 0.35 score. A page is scored only when this campaign has a picture of it on that platform. A new score is
written beside its reason; a page that shows nothing new keeps its old one. Writes data/screen-scores.csv and SCREEN_SCORES.md."""
import csv, os
from screen_reviews import WEIGHTS, CRITERIA
D = "docs/assurance/campaign-001"; P = "docs/post-0.35-comprehensive-product-audit/data"
# id: (function usability hierarchy accessibility data visual, reason)
A = {
"S005": ("88 84 84 82 84 86", "The shared form replaced the old one (ARCH-01, ACC-01, FUNC-01)"), "S006": ("86 82 82 80 80 84", "Shared form"), "S007": ("86 82 80 82 82 84", "Shared form"), "S008": ("88 82 84 82 88 84", "Shared form"),
"S009": ("86 84 86 84 - 84", "One date field everywhere (UI-04)"), "S010": ("86 84 86 82 82 88", "Finished work and unfinished work are shown (NAV-08)"), "S012": ("84 80 80 80 82 84", "Knows the history (UX-02)"),
"S020": ("86 82 84 82 84 88", "Runs and gym together; links open the right page (NAV-05, NAV-06)"), "S022": ("86 82 84 82 86 84", "First time scored: says what is replaced and what stays"), "S023": ("86 80 80 80 84 86", "Move and skip work; one sentence is not plain (C1-29)"),
"S030": ("86 82 82 82 84 84", "One order by day (NAV-07)"), "S031": ("88 84 86 84 84 86", "Gym rows open"), "S033": ("86 82 82 82 84 84", "Opens the right session (NAV-01)"), "S041": ("86 80 82 82 84 84", "Shared fields"), "S042": ("86 82 82 80 86 84", "First time scored"),
"S049": ("86 78 80 80 84 84", "The practice starts at the first press (FUNC-04)"), "S064": ("88 86 88 82 86 82", "A word still breaks when paused (C1-21)"), "S066": ("86 84 84 82 86 84", "First time scored on Android"), "S080": ("86 78 76 80 88 84", "No route offered for a typed run (UX-09)"),
"S085": ("86 82 80 80 84 82", "Nearest days first (UX-12)"), "S086": ("86 84 84 82 84 84", "Filters"), "S090": ("82 78 80 82 78 88", "Empty frame early in the week (C1-23)"), "S100": ("86 80 80 80 84 82", "Checks unusual values and asks before deleting"),
"S110": ("84 82 84 82 84 88", "Unfinished work is shown (NAV-08)"), "S111": ("84 76 76 80 80 86", "Clearer groups"), "S112": ("88 78 78 80 88 88", "Length now fits; long page (C1-27)"), "S114": ("86 82 82 80 86 86", "Boxes keep their names (ACC-05)"), "S120": ("88 84 86 80 88 84", "First time scored"),
"S124": ("84 76 78 80 86 84", "1 exercises (C1-22)"), "S130": ("84 70 74 80 86 76", "Extra page, crooked list (C1-26, C1-13); boxes now have names"), "S140": ("82 74 78 80 82 82", "One kind of programme; changing it is hidden (C1-25)"), "S141": ("84 80 80 80 84 84", "Filled in from history (UX-11)"),
"S142": ("84 78 78 80 86 84", "Fits the time asked for (COACH-05)"), "S144": ("82 68 68 78 82 72", "Many text links (C1-28)"), "S146": ("84 80 80 80 84 84", "Opens the session (NAV-05)"), "S147": ("86 80 78 80 86 82", "Says what happened"), "S152": ("82 78 78 80 84 80", "Plain message (UI-06)"),
"S154": ("88 82 84 82 86 88", "Effort is shown (DATA-02)"), "S155": ("84 78 82 80 84 82", "The chooser has the crooked list (C1-13)"), "S157": ("82 76 78 80 80 84", "One sentence is not plain (C1-29)"), "S172": ("82 80 86 82 78 88", "Flash is still chosen beforehand (C1-12)"),
"S190": ("88 84 86 84 - 86", "Nine groups in one style"), "S193": ("84 80 80 80 84 82", "Gym too; time is chosen, not typed"), "S200": ("88 86 86 82 88 84", "Names what goes and what stays (PRIV-02)"),
"S230": ("86 84 84 80 88 84", "New page"), "S231": ("86 84 84 80 86 84", "New page"), "S232": ("86 82 82 80 86 84", "New page"), "S233": ("86 82 82 80 84 84", "New page"), "S234": ("88 86 86 82 88 84", "New page"),
}
# iPhone: every page was looked at in its own pictures. The page is the same shared one, so the parts start equal; accessibility is two
# points lower throughout, because the app can close while something reads the screen (C1-34). Real differences are written out.
J = {
"S010": ("86 84 86 78 82 84", "Finished and unfinished work are shown (NAV-08); day number cut with the largest text (C1-37)"),
"S020": ("86 80 82 80 84 86", "Runs and gym together; warm-up without minutes"),
"S064": ("88 86 88 80 86 86", "Settles after coming back: 320 of 320"),
"S130": ("84 80 80 78 86 78", "Form opens at once; crooked list (C1-13)"),
}
def lower(c): v = c.split(); v[3] = str(int(v[3]) - 2); return " ".join(v)
I = {k: J.get(k, (lower(c), why)) for k, (c, why) in A.items()}
def total(c):
    got = [(w, v) for w, v in zip(WEIGHTS, c) if v is not None]; return round(sum(w * v for w, v in got) / sum(w for w, _ in got)) if got else None
def main():
    old = {(r["id"], r["platform"]): r for r in csv.DictReader(open(f"{P}/screen-scores-20i.csv"))}
    seen = {(s, r["platform"]) for r in csv.DictReader(open(f"{D}/data/pictures.csv")) for s in r["screens"].split()}
    num = lambda x: int(x) if x not in ("", "-", None) else None
    out = []
    for r in csv.DictReader(open("docs/assurance/coverage.csv")):
        if r["type"] != "screen" or r["id"][0] == "D": continue
        for p, new in (("Android", A), ("iPhone", I)):
            if r[p.lower() + "_last_evidence"] == "Not applicable": continue
            o = old.get((r["id"], p), {}); before = num(o.get("total")); why = ""; got = (r["id"], p) in seen
            c = [num(o.get(k)) for k in CRITERIA[:6]]
            if got and r["id"] in new: c = [num(x) for x in new[r["id"]][0].split()]; why = new[r["id"]][1]
            elif got and before is not None: why = "No difference that changes the score"
            elif got: why = "Seen; not scored before, no fault noticed"; c = [None] * 6
            else: why = "No picture in this campaign"; c = [None] * 6
            out.append(dict(id=r["id"], name=r["name"], platform=p, before=before if before is not None else "", **{k: v if v is not None else "" for k, v in zip(CRITERIA, c)}, total=total(c) or "", reason=why))
    with open(f"{D}/data/screen-scores.csv", "w", newline="") as f: w = csv.DictWriter(f, list(out[0]), lineterminator="\n"); w.writeheader(); w.writerows(out)
    T = ["# Page scores", "", "Same scale and weights as the 0.35 audit. One reviewer's judgement, to about five points either way. A page is scored only when this campaign has a picture of it on that platform. All parts of each score: [screen-scores.csv](data/screen-scores.csv).", "",
         "| | Pages scored | Mean | Pages also scored in 0.35 | Their mean now | Their mean in 0.35 |", "| --- | ---: | ---: | ---: | ---: | ---: |"]
    for p in ("Android", "iPhone"):
        L = [x for x in out if x["platform"] == p and x["total"]]; B = [x for x in L if x["before"] != ""]
        if L: T.append(f"| {p} | {len(L)} | {sum(x['total'] for x in L) / len(L):.0f} | {len(B)} | {sum(x['total'] for x in B) / len(B):.1f} | {sum(x['before'] for x in B) / len(B):.1f} |"); print(T[-1])
    T += ["", "A dash means: no score. On iPhone accessibility is two points lower on newly scored pages, because the app can close while something reads the screen (C1-34).", "", "| Page | Android 0.35 | Android now | iPhone 0.35 | iPhone now | Why |", "| --- | ---: | ---: | ---: | ---: | --- |"]
    by = {}
    for x in out: by.setdefault(x["id"], {})[x["platform"]] = x
    for k, v in by.items():
        n = next(iter(v.values()))["name"]; g = lambda p, f: v.get(p, {}).get(f) or "–"
        w = "; ".join(f"{p}: {v[p]['reason']}" for p in v if not v[p]["reason"].startswith("No difference")); w = w if w else "No difference that changes the score"
        T.append(f"| {k} {n} | {g('Android', 'before')} | {g('Android', 'total')} | {g('iPhone', 'before')} | {g('iPhone', 'total')} | {w} |")
    open(f"{D}/SCREEN_SCORES.md", "w").write("\n".join(T) + "\n")
if __name__ == "__main__": main()
