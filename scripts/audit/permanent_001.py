#!/usr/bin/env python3
"""Audit only, campaign 001: bring its results into the permanent list, docs/assurance/coverage.csv, and its page INVENTORY.md. May run again."""
import collections, csv, re, subprocess, sys
sys.path.insert(0, "scripts/audit"); import coverage as K
P = "docs/assurance/coverage.csv"; D = "docs/assurance/campaign-001/data/coverage.csv"; V = "0.39.0"
R = csv.DictReader(subprocess.run(["git", "show", "78957e4ee:docs/assurance/coverage.csv"], capture_output=True, text=True, check=True).stdout.splitlines(True)); base = [r for r in R if not re.fullmatch(r"D\d\d", r["id"])]; F = R.fieldnames
now = {(r["id"], r["platform"]): r for r in csv.DictReader(open(D))}
WORD = {"Walked to the end": "Finished", "Walked in part": "Partly walked", "Covered by automated tests only": "Tests only", "Not verified": "Not verified"}
for r in base:
    pair = [(p, k, now[r["id"], p]) for p, k in (("Android", "android"), ("iPhone", "iphone"))]
    if r["type"] == "journey":
        for p, k, n in pair: r[f"{k}_last_evidence"] = WORD[n["disposition"]]
        r["evidence_version"] = V; done = all(n["disposition"] == "Walked to the end" for _, _, n in pair)
        r["status_for_next_campaign"] = "Walk again" if done else "Not yet finished on both platforms"
        r["gap_or_reason"] = "" if done else "; ".join(f"{p}: {n['evidence']}" for p, _, n in pair if n["disposition"] != "Walked to the end")
    elif r["type"] == "feature":
        for p, k, n in pair:
            if n["disposition"] == "Opened in this campaign": r[f"{k}_last_evidence"] = "Verified"
        r["evidence_version"], r["changed_since"] = V, ""
    else:
        for p, k, n in pair:
            if n["disposition"] == "Opened in this campaign": r[f"{k}_later_walk"] = V
        r["gap_or_reason"] = "; ".join(f"{p}: {n['evidence'].split(' | ')[0] or n['disposition']}" for p, _, n in pair if n["disposition"] in ("Not verified", "Covered by automated tests only", "Read in the source only"))
for i in sorted({i for i, _ in now if re.fullmatch(r"D\d\d", i)}):
    pair = [(p, k, now[i, p]) for p, k in (("Android", "android"), ("iPhone", "iphone"))]; q = dict.fromkeys(F, "")
    q.update(type="screen", id=i, name=pair[0][2]["name"], kind="question", platforms="Android and iPhone", parent_features=pair[0][2]["feature"], evidence_version=V, changed_since="0.39", states_to_cover="open; confirm; cancel")
    for p, k, n in pair:
        o = n["disposition"] == "Opened in this campaign"; q[f"{k}_last_evidence"] = K.WALKED if o else "Tests only"; q[f"{k}_later_walk"] = V if o else ""
    q["gap_or_reason"] = "; ".join(f"{p}: tests only" for p, _, n in pair if n["disposition"] != "Opened in this campaign"); base.append(q)
base.sort(key=lambda r: ("feature", "screen", "journey").index(r["type"]))
with open(P, "w", newline="") as f: w = csv.DictWriter(f, F, lineterminator="\n"); w.writeheader(); w.writerows(base)
print(subprocess.run([sys.executable, "scripts/audit/coverage.py", "--write"], capture_output=True, text=True, check=True).stdout)
rows = list(csv.DictReader(open(P))); pg = [r for r in rows if r["type"] == "screen"]; js = [r for r in rows if r["type"] == "journey"]; st = lambda f: sum(f(r["status_for_next_campaign"]) for r in pg)
never = [r for r in pg if "first time" in r["status_for_next_campaign"]]; open_ = [r for r in js if r["status_for_next_campaign"].startswith("Not yet")]
s = open("docs/assurance/INVENTORY.md").read(); a, b = s.index("## State after "), s.index("## Features that need a phone")
s = s[:a] + f"""## State after campaign 001, on 0.39.0

| | Count |
| --- | ---: |
| Features | {sum(r['type'] == 'feature' for r in rows)} |
| — changed since 0.39.0 | {sum(r['type'] == 'feature' and bool(r['changed_since']) for r in rows)} |
| Pages, dialogs and other surfaces | {len(pg)} |
| — never walked on at least one platform | {st(lambda x: 'first time' in x)} |
| — walked, but their feature has changed since that walk | {st(lambda x: 'Walk again' in x)} |
| — evidence may still count, if unchanged code is proved | {st(lambda x: x == K.REUSE)} |
| Journeys | {len(js)} |
| — not yet finished on both platforms | {len(open_)} |

`python3 scripts/audit/coverage.py` prints these figures and refuses a wrong list. After editing a row, run it with `--write`.

`android_later_walk` and `iphone_later_walk` name the last version in which the page was really opened; a walk does not mean every state was seen. Pictures and runs of 0.39.0:
[pictures.csv](campaign-001/data/pictures.csv). Rows D01 to D28 are questions the campaign found in the source. Most of the pages "never walked" are such questions on iPhone, known from tests only.

## Pages never walked on at least one platform

| Page | Platform | Reason recorded |
| --- | --- | --- |
""" + "\n".join(f"| {r['id']} {r['name']} | {r['status_for_next_campaign'].split(': ')[1]} | {r['gap_or_reason']} |" for r in never) + """

## Journeys not finished on both platforms

| Journey | Android | iPhone | What is missing |
| --- | --- | --- | --- |
""" + "\n".join(f"| {r['id']} {r['name']} | {r['android_last_evidence']} | {r['iphone_last_evidence']} | {r['gap_or_reason']} |" for r in open_) + "\n\n" + s[b:]
a, b = s.index("## Areas that are not pages"), s.index("## Keeping it true")
s = s[:a] + """## Areas that are not pages

| Area | Module | Last evidence | Gap |
| --- | --- | --- | --- |
| Android 9, 15, 16 | M1 | 0.39.0, suites and walks | – |
| iPhone 17 simulator | M2 | 0.39.0 | iPad and sideways not covered |
| Linked features | M4 | 0.39.0, change, reopen and undo | – |
| Data | M5 | 0.39.0, 25 old forms, damage, stops, full phone | Phone to phone, both ways |
| Updates | M6 | 0.39.0 from 33 older versions, back to 0.15.1 | iPhone: no signed app |
| Interruption | M7 | 0.39.0, stops and restarts | Low memory on a phone |
| Coaching | M9 | 0.39.0, 20 athletes to 52 weeks | Real athletes |
| Accessibility tools | M10 | 0.39.0 | – |
| TalkBack, VoiceOver, keyboard | M10 | **None** | Needs a person |
| Speed | M12 | 0.39.0, emulator | Phone; battery |
| Library vulnerabilities | M14 | 0.39.0 | Kotlin build tool notice, until 2.5 |
| Do the tests work? | M16 | 16 faults and 11 release faults | Five gaps: C1-24 |
| Real phone | M17 | **No results in the documents since 0.26.1** | The checklist |

""" + s[b:].replace("The assessment made with this state is [ASSESSMENT_0_39.md](ASSESSMENT_0_39.md).", "The campaign behind this state: [campaign 001](campaign-001/README.md).")
open("docs/assurance/INVENTORY.md", "w").write(s)
