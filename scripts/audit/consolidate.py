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
# area, weight, score now, score after 20A-20H, score in 0.26, confidence, evidence, held back by, why it changed
SC = [("Running", 8, 76, 78, 70, "High", "Plans, GPS runs, corrections and links used on both platforms; simulations", "iPhone cannot move or skip a planned run (FUNC-07); long plans plateau (COACH-02, COACH-03)", "FUNC-07 found on iPhone"),
("Strength", 8, 72, 74, 69, "High", "Programme made, live workout recorded and recovered on both; 36 generated programmes measured", "Two builders; workouts far shorter than asked (FUNC-02, COACH-05); forms ignore history (UX-11)", "Same person, same answers: the two builders differ widely"),
("Conditioning", 4, 78, 78, None, "High", "Timed blocks and circuits used live; real-storage journeys", "Two places to log during a circuit", ""),
("Bouldering", 3, 76, 74, 70, "High", "First session, project, plan and history used on both", "Tracks well, coaches little", "Every step worked on both platforms"),
("HYROX", 5, 70, 78, None, "High", "All pages opened on both; practice tried four times on iPhone", "Practice workout never starts on iPhone, and is refused once on Android (FUNC-04); not a first goal (FUNC-01)", "FUNC-04"),
("Health intelligence", 4, 68, 68, None, "Low", "Pages seen with 27 days of made-up readings", "Never proven on a phone (REL-01)", ""),
("Hybrid coaching", 7, 74, 74, 62, "High", "Whole-season simulation", "No word about rest days (COACH-01)", ""),
("Analytics", 5, 82, 84, 84, "High", "145 tests; pages with 26 weeks and with five years", "Effort shown as missing when it was recorded (DATA-02)", "DATA-02"),
("User experience", 7, 73, 76, 70, "High", "Most screens used on both", "iPhone race start (UX-08); Programme pages (UX-03); hard words (UX-10)", "First full look at the iPhone app"),
("Navigation", 5, 61, 66, None, "High", "Walked from every entry on both", "Wrong or blank pages from Calendar and Plan (NAV-01, NAV-05); Plan ignores gym programmes (NAV-06)", "NAV-05 also on iPhone; NAV-06 and NAV-07"),
("Accessibility", 5, 68, 74, 66, "Medium", "Apple's own audit on 569 pictures; Android page trees; large text on both", "Boxes and rows without names (ACC-05, ACC-06); form errors (ACC-02); no screen reader used", "ACC-05 and ACC-06"),
("Visual consistency", 3, 75, 80, 78, "High", "All pictures viewed", "iPhone widget pages unreadable (FUNC-05); older goal set-up (ARCH-01)", "FUNC-05, UI-07"),
("Data integrity", 8, 90, 90, 84, "High", "Restores checked by count on Android, five years included; signed update", "Nothing serious found", ""),
("Architecture", 4, 73, 74, 70, "High", "Whole tree measured", "Duplicate builders and storage rules (ARCH-02, ARCH-03); iPhone has its own copies of pages", "Several iPhone faults come from separate page code"),
("Performance", 3, 82, 82, 80, "Low", "Storage timed with five years of data on a computer", "No phone timings", ""),
("Security", 4, 86, 86, 80, "Medium", "Permissions, network, signing and libraries checked", "One low-rated library notice (SEC-01)", ""),
("Privacy", 4, 85, 90, 80, "High", "No account, analytics or ads; data stays on the device", "iPhone cannot erase its data from inside the app (PRIV-01)", "PRIV-01, PRIV-02"),
("Android maturity", 5, 76, 74, 78, "High", "131 of 144 surfaces used or seen in the published app", "Links to wrong pages; phone checks open", "Many more journeys completed without a fault"),
("iOS maturity", 3, 55, 62, 64, "High", "104 of 141 surfaces used or seen in the published app, on a simulator", "Three serious faults (FUNC-04, FUNC-05, UX-08) and missing pages; unsigned; never on a phone", "First time the iPhone app was used in this audit"),
("Release engineering", 5, 85, 86, 78, "High", "Published, verified and promoted files", "Three unstable tests (REL-03); one test hides FUNC-04", "CriticalJourneysTest refreshes first, so it cannot see FUNC-04")]
assert sum(x[1] for x in SC) == 100
total = sum(x[1] * x[2] for x in SC) / 100; before = sum(x[1] * x[3] for x in SC) / 100
# release, title, objective, findings, dependencies, effort, benefit, risk, validation, acceptance
RM = [("0.35.1", "Functional reliability and platform parity", "Every link opens what it names, nothing the app offers is unusable, and iPhone has the daily actions Android has.",
 "FUNC-04 FUNC-05 UX-08 NAV-01 NAV-05 NAV-04 NAV-06 FUNC-02 FUNC-01 DOC-01 ACC-05 DATA-02 UI-06 UX-01 UX-06 UX-07 FUNC-07 FUNC-06 PRIV-01 PRIV-02 NAV-07 NAV-08 ACC-06 UI-07 UI-09 UI-10", "None", "L",
 "HYROX practice, widgets and race set-up work on iPhone; plans can be followed from Calendar and Plan; iPhone athletes can move, skip and log a run, see their programme and erase their data", "Medium: routes and page frames; erasing data must be complete and must ask first",
 "A test that opens the practice builder without refreshing first; route tests on both platforms with each kind of programme; an erase test on real storage; the affected audit walks and the parity table repeated",
 "Start this workout can be pressed on the first try from HYROX practice on both platforms; no overlapping text on the two iPhone widget pages, at normal and largest text; choosing a race first leads to a form set to a race; each entry in ENTRY_POINTS.md opens the page it names; no page opens empty; every row marked Missing on iPhone in PARITY.md is done or accepted in writing; erase leaves no athlete data and says so"),
("0.36", "Unified programme intelligence", "One way to make a programme, with workouts of the length asked for.", "ARCH-02 COACH-05 UX-05 UX-03 UX-04 UI-05 COACH-06 UX-11", "0.35.1", "L", "The strength side becomes simple and trustworthy", "High: existing older programmes must keep working",
 "Upgrade and backup with old programmes; duration table repeated; real-storage journeys; full release checks", "No new older-type programmes; planned time within 15% of the time asked, or a stated reason; old programmes still open and finish"),
("0.37", "Hybrid coaching and recovery", "Better long seasons.", "COACH-01 COACH-02 COACH-03 COACH-04 DATA-01 UX-02 NAV-03", "None; best after 0.36", "M", "Safer, more useful plans for several races", "Medium: changes training advice",
 "Research first; the audit's season and horizon simulations repeated", "Weeks without a rest day are pointed out; no peak in the last two weeks before a race; long plans build in waves"),
("0.38", "Application-wide usability and accessibility", "Same fields everywhere, with errors a screen reader can find.", "ACC-02 ARCH-01 ACC-01 ACC-04 UI-04 NAV-02 ACC-03 UI-01 UI-02 UI-03 UI-08 UX-09 UX-10 UX-12 DATA-03", "None", "M", "Easier set-up and real accessibility", "Medium: onboarding changes",
 "Answers survive closing; large text; TalkBack on a phone", "Every field marks its error; no Java goal page; page names in the bar"),
("0.39", "Technical consolidation", "Less duplicated code.", "ARCH-03 ARCH-04 ARCH-05 SEC-01 REL-03", "0.36", "L", "Faster, safer later releases", "Medium: storage code",
 "Upgrade fixture from every published version; backup round trip", "One implementation of each storage rule; no known library notices"),
("0.40", "Consolidated product acceptance and regression review", "Show that the remediation holds together.", "", "0.35.1 to 0.39 and the phone checks", "M", "Confidence in the whole app", "Low: review, not features",
 "The affected audit walks, coaching simulations and phone checklist repeated", "Every finding has a final status; no confirmed defect is open without the owner's decision"),
("Later", "Owner decisions", "Choose what is worth adding.", "INT-01 FUNC-03", "Phone checks", "L", "Depends on the choice", "Not assessed", "Its own plan", "A written decision for each")]
DEV = [k for k in F if k.startswith("REL-0") and k != "REL-03"]
planned = [i for r in RM for i in r[3].split()]
assert len(planned) == len(set(planned)); assert set(planned) | set(DEV) == set(F), set(F) ^ (set(planned) | set(DEV))
REL = {i: r[0] for r in RM for i in r[3].split()}
KIND = {"NAV": "Navigation", "FUNC": "Function", "COACH": "Coaching", "UX": "User experience", "UI": "User experience", "ACC": "Accessibility", "ARCH": "Architecture", "DATA": "Data", "SEC": "Security", "REL": "Reliability", "INT": "Longer term", "PRIV": "Privacy", "DOC": "Wording"}
SEV = {"High": 0, "Medium": 1, "Low": 2, "Informational": 3}; EFF = {"S": 0, "M": 1, "L": 2}
order = sorted(F, key=lambda i: (SEV[F[i]["severity"]], [r[0] for r in RM].index(REL[i]) if i in REL else -1, EFF[F[i]["effort"]], i))
BL = [dict(rank=n, id=i, title=F[i]["title"], kind="Phone check" if i in DEV else KIND[i.split("-")[0]], severity=F[i]["severity"], effort=F[i]["effort"], release=REL.get(i, "Phone check by the owner"), depends_on=F[i]["dependencies"], athlete_impact=F[i]["impact"], change=F[i]["remediation"]) for n, i in enumerate(order, 1)]
if __name__ == "__main__":
    dump("backlog", BL); dump("scorecard", [dict(area=a, weight=w, score=s, score_20h=b, score_026=o, confidence=c, evidence=e, held_back_by=h, why_changed=y) for a, w, s, b, o, c, e, h, y in SC])
    dump("roadmap", [dict(zip("release title objective findings dependencies effort benefit risk validation acceptance".split(), r)) for r in RM])
    o = [f"""# Product scorecard

One reviewer's judgement, to about five points either way. **Weighted total: {round(total)} of 100 (Good).** After 20A to 20H it was {round(before)}; the weights are the same. Weights were set before scoring; coaching, strength, running and data count most.

90–100 excellent · 80–89 very good · 70–79 good · 60–69 adequate · 40–59 weak. \"0.26\" is the earlier audit's figure where the area is comparable; running and strength there are
the mean of function and coaching. The earlier total was 74 with other areas and weights, so the totals are not a trend. A dash means no fair comparison.

| Area | Weight | Score | After 20H | 0.26 | Confidence | Evidence | Held back by | Why it changed |
|---|---|---|---|---|---|---|---|---|
"""] + [f"| {a} | {w} | **{s}** | {b} | {p or '–'} | {c} | {e} | {h} | {y or 'Unchanged'} |\n" for a, w, s, b, p, c, e, h, y in SC]
    o.append("""
The app did not get worse between the two columns: it is the same published file. The lower figures come from using the iPhone app for the first time. The iPhone figure rests on a
simulator, so Bluetooth, real GPS, Apple Health and widgets on a Home Screen are still unproven.

Coaching maturity by discipline is in [COACHING.md](COACHING.md).
""")
    open(f"{D}/SCORECARD.md", "w").write("".join(o).replace('\\"', '"'))
    b = ["# Backlog\n\nEvery finding, most important first: severity, then proposed release, then size. S is small, M medium, L large. Sizes are relative, not dates.\n\n| # | Finding | Kind | Severity | Size | Release | Change |\n|---|---|---|---|---|---|---|\n"]
    b += [f"| {x['rank']} | **{x['id']}** {x['title']} | {x['kind']} | {x['severity']} | {x['effort']} | {x['release']} | {x['change']} |\n" for x in BL]
    open(f"{D}/BACKLOG.md", "w").write("".join(b))
    m = ["# Remediation roadmap\n\n**Approved by the owner on 26 December 2026.** Each release starts only when the owner says so. [FINDINGS.md](FINDINGS.md) is the authoritative list of what to fix; [BACKLOG.md](BACKLOG.md) gives every finding its release.\nThe phone checks (" + ", ".join(sorted(DEV)) + ") can start now, beside any release.\n"]
    for r in RM: m.append(f"""
## {r[0]} {r[1]}

- **Aim:** {r[2]}
- **Findings ({len(r[3].split())}):** {', '.join(r[3].split()) or 'none of its own'}
- **Needs first:** {r[4]}. **Size:** {r[5]}. **Risk:** {r[7]}.
- **Athletes gain:** {r[6]}.
- **Checks:** {r[8]}.
- **Done when:** {r[9]}.
""")
    m.append(f"\n## Every finding has a place\n\n| Where | Findings |\n|---|---:|\n" + "".join(f"| {r[0]} {r[1]} | {len(r[3].split())} |\n" for r in RM) + f"| Phone checks by the owner ({', '.join(sorted(DEV))}) | {len(DEV)} |\n| **Total** | **{len(F)}** |\n")
    open(f"{D}/ROADMAP.md", "w").write("".join(m)); print(round(total, 1), len(BL), "backlog rows")
