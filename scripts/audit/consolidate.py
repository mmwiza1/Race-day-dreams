#!/usr/bin/env python3
"""Audit only: product scorecard, backlog and roadmap as data. Writes SCORECARD.md, BACKLOG.md, ROADMAP.md and data/*.csv|json."""
import csv, json
D = "docs/post-0.35-comprehensive-product-audit"
F = {x["id"]: x for x in json.load(open(f"{D}/data/findings.json"))}
def dump(name, rows):
    with open(f"{D}/data/{name}.csv", "w", newline="") as f:
        w = csv.DictWriter(f, rows[0].keys(), lineterminator="\n"); w.writeheader(); w.writerows({k: " ".join(v) if isinstance(v, list) else v for k, v in r.items()} for r in rows)
    json.dump(rows, open(f"{D}/data/{name}.json", "w"), indent=1, ensure_ascii=False)
# area, weight, score, 0.26 score (None = not comparable), confidence, evidence, what holds it back
SC = [("Running", 8, 78, 70, "High", "Walked plan and season; simulations; release tests", "Long preparations plateau; last weeks of a long season (COACH-02, COACH-03)"),
("Strength", 8, 74, 69, "High", "Programme made in the app; 36 generated programmes measured", "Two builders; workouts far shorter than asked (FUNC-02, COACH-05)"),
("Conditioning", 4, 78, None, "Medium", "Real-storage journeys and tests; earlier pictures", "Not repeated by hand here"),
("Bouldering", 3, 74, 70, "Medium", "Contract tests; earlier pictures", "Tracks well, coaches little"),
("HYROX", 5, 78, None, "Medium", "Five real-storage journeys; 43 tests; sources checked", "Not a first goal; short runs in workouts (FUNC-01, COACH-04)"),
("Health intelligence", 4, 68, None, "Low", "Stand-in data only", "Never proven on a phone (REL-01)"),
("Hybrid coaching", 7, 74, 62, "High", "Whole-season simulation", "No word about rest days (COACH-01)"),
("Analytics", 5, 84, 84, "High", "145 tests; pages with 26 weeks of data", "Pre-plan runs counted (DATA-01)"),
("User experience", 7, 76, 70, "Medium", "65 surfaces scored", "Programme pages; names (UX-03)"),
("Navigation", 5, 66, None, "High", "Walked", "Wrong pages from Calendar, Plan and Strength (NAV-01, NAV-04, NAV-05)"),
("Accessibility", 5, 74, 66, "Medium", "Contrast, touch sizes, names, large text", "Form errors; no screen reader used (ACC-02)"),
("Visual consistency", 3, 80, 78, "High", "All captured pages viewed", "Older goal set-up; strength headers (ARCH-01, UI-05)"),
("Data integrity", 8, 90, 84, "High", "Four histories through real storage and back; signed update", "Nothing serious found"),
("Architecture", 4, 74, 70, "High", "Whole tree measured", "Duplicate builders and storage rules (ARCH-02, ARCH-03)"),
("Performance", 3, 82, 80, "Low", "Storage timed with five years of data on a computer", "No phone timings"),
("Security", 4, 86, 80, "Medium", "Permissions, network, signing and libraries checked", "One low-rated library notice (SEC-01)"),
("Privacy", 4, 90, 80, "High", "No account, analytics or ads; data stays on the device", "Nothing serious found"),
("Android maturity", 5, 74, 78, "Medium", "Published app walked; release tests", "Routes that differ from iPhone; phone checks open"),
("iOS maturity", 3, 62, 64, "Low", "36 simulator tests; source", "Unsigned; never on a phone"),
("Release engineering", 5, 86, 78, "High", "Published, verified and promoted files", "Three unstable tests (REL-03)")]
assert sum(x[1] for x in SC) == 100
total = sum(x[1] * x[2] for x in SC) / 100
# release, title, objective, findings, dependencies, effort, benefit, risk, validation, acceptance
RM = [("0.35.1", "Open the right page", "Every link to a gym session or workout opens that session or workout.", "NAV-01 NAV-05 NAV-04 FUNC-02 UX-06 UX-07 UX-01 FUNC-01", "None", "S", "Plans can be followed from Calendar, Plan and Strength", "Low: routes and wording",
 "New route tests on both platforms with each kind of programme; one Android and one iPhone run", "Each entry in ENTRY_POINTS.md opens the page it names; Create programme opens the current form"),
("0.36", "One programme builder", "One way to make a programme, with workouts of the length asked for.", "ARCH-02 COACH-05 UX-05 UX-03 UX-04 UI-05 COACH-06", "0.35.1", "L", "The strength side becomes simple and trustworthy", "High: existing older programmes must keep working",
 "Upgrade and backup with old programmes; duration table repeated; real-storage journeys; full release checks", "No new older-type programmes; planned time within 15% of the time asked, or a stated reason; old programmes still open and finish"),
("0.37", "Season coaching", "Better long seasons.", "COACH-01 COACH-02 COACH-03 COACH-04 DATA-01 UX-02 NAV-03", "None; best after 0.36", "M", "Safer, more useful plans for several races", "Medium: changes training advice",
 "Research first; the audit's season and horizon simulations repeated", "Weeks without a rest day are pointed out; no peak in the last two weeks before a race; long plans build in waves"),
("0.38", "One set of forms", "Same fields everywhere, with errors a screen reader can find.", "ACC-02 ARCH-01 ACC-01 ACC-04 UI-04 NAV-02 ACC-03 UI-01 UI-02 UI-03", "None", "M", "Easier set-up and real accessibility", "Medium: onboarding changes",
 "Answers survive closing; large text; TalkBack on a phone", "Every field marks its error; no Java goal page; page names in the bar"),
("0.39", "Tidy foundations", "Less duplicated code.", "ARCH-03 ARCH-04 ARCH-05 SEC-01 REL-03", "0.36", "L", "Faster, safer later releases", "Medium: storage code",
 "Upgrade fixture from every published version; backup round trip", "One implementation of each storage rule; no known library notices"),
("Later", "Owner decisions", "Choose what is worth adding.", "INT-01 FUNC-03", "Phone checks", "L", "Depends on the choice", "Not assessed", "Its own plan", "A written decision for each")]
DEV = [k for k in F if k.startswith("REL-0") and k != "REL-03"]
planned = [i for r in RM for i in r[3].split()]
assert len(planned) == len(set(planned)); assert set(planned) | set(DEV) == set(F), set(F) ^ (set(planned) | set(DEV))
REL = {i: r[0] for r in RM for i in r[3].split()}
KIND = {"NAV": "Navigation", "FUNC": "Function", "COACH": "Coaching", "UX": "User experience", "UI": "User experience", "ACC": "Accessibility", "ARCH": "Architecture", "DATA": "Data", "SEC": "Security", "REL": "Reliability", "INT": "Longer term"}
SEV = {"High": 0, "Medium": 1, "Low": 2, "Informational": 3}; EFF = {"S": 0, "M": 1, "L": 2}
order = sorted(F, key=lambda i: (SEV[F[i]["severity"]], [r[0] for r in RM].index(REL[i]) if i in REL else -1, EFF[F[i]["effort"]], i))
BL = [dict(rank=n, id=i, title=F[i]["title"], kind="Phone check" if i in DEV else KIND[i.split("-")[0]], severity=F[i]["severity"], effort=F[i]["effort"], release=REL.get(i, "Owner, any time"), depends_on=F[i]["dependencies"], athlete_impact=F[i]["impact"], change=F[i]["remediation"]) for n, i in enumerate(order, 1)]
if __name__ == "__main__":
    dump("backlog", BL); dump("scorecard", [dict(area=a, weight=w, score=s, score_026=o, confidence=c, evidence=e, held_back_by=h) for a, w, s, o, c, e, h in SC])
    dump("roadmap", [dict(zip("release title objective findings dependencies effort benefit risk validation acceptance".split(), r)) for r in RM])
    o = [f"""# Product scorecard

One reviewer's judgement, to about five points either way. **Weighted total: {round(total)} of 100 (Good).** Weights were set before scoring; coaching, strength, running and data count most.

90–100 excellent · 80–89 very good · 70–79 good · 60–69 adequate · 40–59 weak. \"0.26\" is the earlier audit's figure where the area is comparable; running and strength there are
the mean of function and coaching. The earlier total was 74 with other areas and weights, so the totals are not a trend. A dash means no fair comparison.

| Area | Weight | Score | 0.26 | Confidence | Evidence | Held back by |
|---|---|---|---|---|---|---|
"""] + [f"| {a} | {w} | **{s}** | {p or '–'} | {c} | {e} | {h} |\n" for a, w, s, p, c, e, h in SC]
    o.append("""
Android is lower than in 0.26 because this audit found links there that open the wrong page. iPhone is lower because more of the app now depends on parts never tried on an
iPhone. Neither means the older version was better.

Coaching maturity by discipline is in [COACHING.md](COACHING.md).
""")
    open(f"{D}/SCORECARD.md", "w").write("".join(o).replace('\\"', '"'))
    b = ["# Backlog\n\nEvery finding, most important first: severity, then proposed release, then size. S is small, M medium, L large. Sizes are relative, not dates.\n\n| # | Finding | Kind | Severity | Size | Release | Change |\n|---|---|---|---|---|---|---|\n"]
    b += [f"| {x['rank']} | **{x['id']}** {x['title']} | {x['kind']} | {x['severity']} | {x['effort']} | {x['release']} | {x['change']} |\n" for x in BL]
    open(f"{D}/BACKLOG.md", "w").write("".join(b))
    m = ["# Proposed releases\n\n**A proposal. Nothing has been started, and the version numbers are suggestions.** Each release is one theme, so it can be tested and undone on its own.\nThe phone checks (" + ", ".join(sorted(DEV)) + ") can start now, beside any release.\n"]
    for r in RM: m.append(f"""
## {r[0]} {r[1]}

- **Aim:** {r[2]}
- **Findings:** {', '.join(r[3].split())}
- **Needs first:** {r[4]}. **Size:** {r[5]}. **Risk:** {r[7]}.
- **Athletes gain:** {r[6]}.
- **Checks:** {r[8]}.
- **Done when:** {r[9]}.
""")
    open(f"{D}/ROADMAP.md", "w").write("".join(m)); print(round(total, 1), len(BL), "backlog rows")
