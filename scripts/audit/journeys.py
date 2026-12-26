#!/usr/bin/env python3
"""Audit only: journey records, the brief's journey list mapped to them, and evidence.json. Writes JOURNEYS.md."""
import json, os, sys
sys.path.insert(0, os.path.dirname(__file__))
from inventory import JOURNEYS, screens, FEATURES
from screen_reviews import R
D = "docs/post-0.35-comprehensive-product-audit"
I, A, C, P, S, H, B, X = ("Interactively verified", "Automatically verified against production architecture", "Automatically verified using isolated components",
    "Verified using applicable prior evidence", "Source inspected only", "Partially verified", "Blocked by environment or device limitations", "Not verified")
NAMES = dict(JOURNEYS); J = {}
def j(id, status, goal, pre, entry, path, choices, ok, fail, data, taps, waste, shots, proof, findings=""):
    J[id] = dict(status=status, goal=goal, pre=pre, entry=entry, path=path, choices=choices, ok=ok, fail=fail, data=data, taps=taps, waste=waste, shots=shots.split(), proof=proof, findings=findings.split())
j("J01", I, "Get a first plan", "Fresh install", "First start", "S001 → S002 → S005 → S009 → S006 → S007 → S008 → S010", "Goal, race date, approach, running and gym days", "A plan and today's run on Home", "An unrealistic race is explained and can still be saved; answers survive closing the app", "Goal, routine, plan", "About 14 with defaults and a race date", "The baseline page offers nothing to a new runner", "onb-01 onb-05 onb-09 onb-10 onb-13 onb-15 empty-home-1", "Walked in the published app", "FUNC-01 ARCH-01 UX-07 ACC-01")
j("J02", P, "Start with strength only", "Fresh install", "First start, \"Focus on strength\"", "S001 → S110 → S111 or S141", "Programme, one-off or logging only", "Strength tab without running questions", "None special", "Focus setting", "1", "None", "onb-01 empty-strength-1", "0.29 pictures and instrumented tests; the choice page was seen here", "FUNC-02")
j("J03", P, "Record a first climb", "Fresh install", "First start, Home, calendar, widget", "S001 → S170 → S171 → S172 → S173", "Scale, grade, attempts, outcome", "Saved session in history and Progress", "Unfinished session is offered again on Home", "Climbing session", "3 a climb", "None", "p:hybrid-coaching-0.30/12-flash-by-default", "Instrumented and contract tests; 8 climbing contract tests rerun")
j("J04", I, "Bring in a history and plan a season", "A backup of 26 weeks", "Settings, then Plan", "S196 → S197 → S010 → S040 → S041 → S020", "Races and importance", "104 runs, 78 workouts and 13 climbs restored; plan of 27 weeks", "A damaged file is refused and nothing changes (iPhone test)", "Everything replaced", "Not counted", "Home does not offer to make a plan afterwards", "restore-confirm restore-result-2 home-1 plan-1", "Walked in the published app", "UX-01 UX-02 DATA-01")
j("J05", P, "Record an outdoor run", "Location allowed", "Home, planned run, Run now, widget", "S023 or S060 → S062 → S064 → S065 → S069 → S080", "Target, coaching, pause, finish or discard", "Run with route, splits and feeling", "Permission off gives an indoor choice; a cut-off recording is offered again", "Run, samples, plan link", "3 to start a planned run", "None", "planned-1 p:user-experience-0.29/14-location-off p:user-experience-0.29/20-gps-run-detail", "Android run 51845454344 and iPhone run 51845454330; no phone", "REL-02 REL-03")
j("J06", P, "Enter an indoor run", "None", "Run now, planned run, history", "S060 → S068 → S080", "Time, distance, feeling", "Run without a route; planned run done", "Impossible values refused", "Run", "2 to the form", "None", "runnow-1", "TreadmillEntryTest; entry page seen here", "ACC-02")
j("J07", H, "Train now without a plan", "None", "Home, Strength, widget", "S110 → S111 → S112 → S114 → S121", "Kind, time, equipment, swaps", "Workout saved, bests recognised", "Unfinished workout kept until finished or discarded", "Workout and sets", "3 to a suggestion", "Six ways to begin", "gymnow-1 p:conditioning-0.34/32-suggestion p:conditioning-0.34/15-summary", "Choices walked; start to finish proven on real storage by CriticalJourneysTest", "UX-04 COACH-06")
j("J08", A, "Build a timed workout and reuse it", "None", "Gym now, Build a workout", "S124 → S125 → S126 → S115 → S121 → S127", "Blocks, times, targets", "Saved template; a better result is recognised", "Over-long plans are flagged; time running out never adds work", "Template, workout, block results", "Not counted", "Many small buttons in a block", "p:conditioning-0.34/02-time p:conditioning-0.34/54-time-up p:conditioning-0.34/07-saved", "CriticalJourneysTest and 10 conditioning tests rerun", "UI-05")
j("J09", H, "Record, correct and delete a past workout", "None", "Strength, calendar, Home", "S130 → S131 → S133", "Date, exercises, sets, blocks", "History and bests follow the change", "Leaving with changes asks first", "Workout, bests", "2 to the form", "Form starts with an exercise not chosen", "nav01-result plan-2", "Form opened here; correction and deletion proven by the storage audit test", "NAV-01 NAV-05 UX-03")
j("J10", I, "Follow a strength programme", "None", "Strength, Plan, Home, calendar", "S110 → S140 → S141 → S142 → S145 → S146 → S114", "Goal, days, time, equipment, HYROX, conditioning", "Dated workouts to start", "Nothing starts until accepted", "Programme, sessions", "5 to the current form; 1 to the older one", "Two builders; programme page between the tab and the session", "wiz-1 bld-1 gen-1 pref-1 pref-4 gprev-1 act-1 sess-1 cal-day nav01-result", "Made and activated in the published app; the session itself was not started here", "FUNC-02 ARCH-02 NAV-01 NAV-04 COACH-05 UX-05")
j("J11", A, "Work towards a lift", "Some recorded sets", "Strength, Your goals", "S153 → S155 → S154 → S142", "Type, target, date, pause", "State, next step and effect on training", "Unlikely dates are explained", "Goal, programme choices", "2 to the form", "Missing equipment removes the lift quietly", "str-3 p:strength-goals-0.33/form-new p:strength-goals-0.33/02-experienced-1", "13 goal tests and two critical journeys rerun", "UX-05")
j("J12", I, "Plan three half marathons and a HYROX", "26 weeks of history", "Plan, Your races", "S040 → S041 → S042 → S020", "Date, importance, goal", "One plan with recovery between races", "Races too close are explained with options", "Races, plan", "4 a race, plus typing", "Different date fields", "races-1 races-2 races-3 plan-1", "Walked, and simulated for the whole season", "COACH-01 COACH-02 COACH-03 UX-06 UI-04")
j("J13", A, "Prepare for HYROX", "A HYROX race", "Races, Strength, Progress", "S045 → S046 → S047 → S049 → S142 → S117 → S048 → S050", "Division, experience, practice, accept workouts", "Station work in the programme and a pacing plan", "Changes can be refused", "Programme, station bests", "Not counted", "Three entries with different names", "p:hyrox-0.35/01-overview p:hyrox-0.35/20-programme-offer p:hyrox-0.35/31-live-run p:hyrox-0.35/03-pacing", "Five critical journeys and 43 HYROX tests rerun", "FUNC-01 COACH-04 INT-01")
j("J14", A, "Keep and correct a HYROX result", "Race day passed", "Race page", "S051 → S047", "Finished or not, splits", "Splits compared; unknown parts stay unknown", "Contradictory times refused", "Result, station bests", "2 plus typing", "None", "p:hyrox-0.35/08-result-form p:hyrox-0.35/09-result", "CriticalJourneysTest rerun", "ACC-02")
j("J15", P, "Say I am tired and ease off", "A planned session", "Home", "S010 → S011 → S014", "How I feel, which change", "Accepted change shown on Home, can be undone", "Unwell and pain advise rest and care", "Adjustment", "4", "None", "p:hybrid-coaching-0.30/03-check-in p:hybrid-coaching-0.30/04-check-in-suggestions", "HybridCoaching030Test in run 51845454344")
j("J16", I, "Look back on a week", "History", "Home, Progress", "S012 → S013", "Accept or keep the plan", "Evidence, then advice", "None", "None unless accepted", "2", "Shows nothing useful without a plan", "weekly-1 weekly-2 weekly-3", "Walked in the published app", "UX-02 DATA-01")
j("J17", H, "Learn an exercise", "None", "Strength, Exercises; any workout", "S160 → S162 → S163 → S164", "Search, filter, exclude", "Picture, steps, muscles, progress", "No result offers a custom exercise", "Favourite or exclusion", "3", "None", "lib-1 p:user-experience-0.29/10-mobility-guide-overview", "Library opened; all pictures reviewed; catalogue checked", "UI-01 UI-02 UI-03 COACH-06")
j("J18", P, "Climb a project over several days", "None", "Home, bouldering", "S170 → S176 → S178 → S171 → S172 → S177", "Project, attempts, sent", "Attempts add up over sessions", "Unsaved session kept", "Session, project", "3 a climb", "None", "p:hybrid-coaching-0.30/10-new-project p:hybrid-coaching-0.30/14-project-history", "Contract tests rerun; screens from 0.30")
j("J19", H, "Move or skip a session", "A plan or programme", "Calendar, session, planned run", "S032 → S033 → S147", "New day, skip", "Calendar, Home and widget agree", "Clashes are warned about", "Session date or state", "4", "On Android the calendar opens the wrong page", "cal-month cal-day", "Calendar walked; moving is covered by instrumented tests", "NAV-01 NAV-03")
j("J20", P, "Carry on after an interruption", "A workout or run cut short", "Home", "S010 → S067 or S114", "Resume, save or discard", "Nothing lost", "Same", "Draft", "1", "None", "p:user-experience-0.29/02-home-unfinished-session", "Instrumented tests; no phone", "REL-02")
j("J21", I, "Keep my data safe", "Any data", "Settings, Data and storage", "S196 → S197", "Kind of backup, file", "Counts of what came back", "Checked before anything is replaced", "Everything", "4 and the system file page", "Long text first", "settings-data settings-data-2 restore-confirm restore-result restore-result-2", "Restore walked; four histories went through real storage and back", "ACC-03 ARCH-03")
j("J22", P, "See my plan on the home screen", "A launcher", "Launcher, Settings", "S204 → S203 → S210 to S212", "Style, content", "Widget agrees with the app", "Placeholder when empty", "Widget settings", "Not counted", "None", "p:hyrox-0.35/40-widget-hyrox", "Widget tests; not placed in this audit", "REL-02")
j("J23", P, "Update without losing anything", "Version 51", "Phone's installer", "System → S010", "None", "257 rows and all settings kept", "Not applicable", "Storage upgrade", "Not counted", "None", "", "Signed update in run 51860018931")
j("J24", B, "Use health data", "Health Connect or Apple Health", "Settings, Progress", "S192 → S220 → S102 → S103", "Which kinds, deny, remove", "Own trends only", "Works without any", "Readings", "Not counted", "None", "health-1 p:health-intelligence-0.32/health-overview-light", "Stand-in providers only; not available on the emulator", "REL-01")
j("J25", A, "Come back after a break", "Weeks without training", "Home, weekly review", "S010 → S012 → S020", "Report a break, rebuild", "Lower restart", "None", "Plan", "Not counted", "None", "weekly-3", "Policy simulations rerun; page seen, not completed")
j("J26", H, "Use the app with large text", "Largest text size", "All", "Five tabs and key pages", "None", "Pages reflow without lost actions", "Not applicable", "None", "Not applicable", "Longer scrolling", "p:hyrox-0.35/06-overview-large p:conditioning-0.34/14-large-dark", "Main tabs at 200% and dark here where captured; other pages from earlier releases; no screen reader", "ACC-01 ACC-02")
j("J27", P, "Send diagnostics", "None", "Settings", "S196 → S198", "Review, share", "A file without personal routes", "Nothing leaves without sharing it", "None", "4", "None", "settings-data-2", "0.31 tests")
j("J28", A, "Use the app for years", "Five years of data", "All", "Storage reads", "None", "Reads of 16 to 34 ms, backup 1.3 s on this computer", "Not applicable", "None", "Not applicable", "None", "", "Generated history through real storage; not a phone", "")
assert list(J) == list(NAMES)
BRIEF = [("Onboarding", [("New athlete setup; training interests; availability; initial goal; first recommendation", "J01 J02 J03"), ("Configuring equipment", "J07 J10"), ("Returning to incomplete onboarding", "J01")]),
 ("Running", [("Planned, unplanned and GPS runs", "J05"), ("Treadmill and historical entry", "J06"), ("Importing a run", "J24"), ("Correcting or deleting a run", "J05"), ("One or several race goals; reviewing and adapting the plan; post-race recovery", "J12"), ("Reviewing progress", "J16"), ("Completing a race", "J05 J14")]),
 ("Strength", [("Goal: create, pause, resume", "J11"), ("Programme: create, activate, start a planned session", "J10"), ("Gym now; sets, one-sided and drop sets; changing an exercise", "J07"), ("Correcting results; bests; progression", "J09"), ("Returning after a break", "J25")]),
 ("Conditioning", [("Timed session, reusable structure, template, rounds, partial rounds, early finish, correction, repeat, review", "J08"), ("Automatic session", "J07")]),
 ("Bouldering", [("First session, attempts, sends, gym colours, history", "J03"), ("Projects", "J18")]),
 ("HYROX", [("Goal, category, assessment, programme changes, station and mixed sessions, simulation, pacing, race day", "J13"), ("Result, correction, recovery", "J14")]),
 ("Health and recovery", [("Connect, partial permission, import, trends, export, correct and delete an export", "J24"), ("Recovery guidance, fatigue questions, accept and undo", "J15")]),
 ("Data and settings", [("Backup, restore, invalid backup", "J21"), ("Update", "J23"), ("Widgets", "J22"), ("Diagnostics, permissions", "J27 J24"), ("Recover an interrupted workout", "J20"), ("Large text", "J26"), ("Years of data", "J28")])]
FUTURE = """
## Proposed future journeys

These are **proposals**, not the app today. They remove detours, never a confirmation that protects data or choice.

**Strength programme (J10, J11).** Now and proposed:

```mermaid
flowchart LR
  subgraph Now
    A[Strength tab] -->|Create programme| B[Older six-week form]
    A --> C[Gym programme] --> D[Build or review programmes] --> E[Templates and generated] --> F[Generate from my preferences] --> G[Preview]
  end
  subgraph Proposed
    A2[Strength tab] -->|Create programme| F2[One form, filled from history and goals] --> G2[Preview with problems first] --> H2[Activate]
    A2 -->|Build my own| I2[Own programme]
  end
```

**Opening a session from Calendar or Plan (J10, J19).**

```mermaid
flowchart LR
  subgraph Now
    A[Planned gym day] --> B[Empty past-workout form]
    C[Recorded gym day] --> B
  end
  subgraph Proposed
    A2[Planned gym day] --> S[That session, with Start]
    C2[Recorded gym day] --> D[That workout's detail]
  end
```

**After restoring a history or adding a race (J04, J12).** Proposed: Home shows \"You have a race and a history. Make a plan?\" with one button, until the athlete dismisses it.

**First start for HYROX (J01, J13).** Proposed: \"Train for a race\" lists HYROX beside 5K to marathon, and leads to the existing HYROX set-up page.
"""
if __name__ == "__main__":
    ids = {x["id"] for x in screens()}
    o = ["# Journeys (checkpoint 20B)\n\nMade by `scripts/audit/journeys.py`. Taps are counted from the entry page, without typing. Pictures are listed in the screenshot index.\n\n## The brief's journeys and where they are covered\n\n| Area | Journey | Record |\n|---|---|---|\n"]
    for area, rows in BRIEF: o += [f"| {area} | {t} | {k} |\n" for t, k in rows]
    o.append("\nGaps: no journey was completed on a phone, no real health provider was available, and one-sided and drop sets were checked by tests only.\n\n## Records\n")
    for k, v in J.items():
        o.append(f"""
### {k} {NAMES[k]}

**{v['status']}.** {v['proof']}.

- Aim: {v['goal']}. Needs: {v['pre']}. Entry: {v['entry']}.
- Path today: {v['path']}
- Decisions: {v['choices']}. Data changed: {v['data']}. Taps: {v['taps']}.
- Success: {v['ok']}. Failure and recovery: {v['fail']}.
- Avoidable effort: {v['waste']}. Findings: {', '.join(v['findings']) or 'none'}.
""")
    open(f"{D}/JOURNEYS.md", "w").write("".join(o) + FUTURE)
    ev = {k: dict(android=v["status"], iphone="Verified using applicable prior evidence" if k in "J01 J05 J07 J09 J19 J21".split() else S, shots=v["shots"], note=v["proof"]) for k, v in J.items()}
    for k, v in R.items():
        new = [x for x in v["shots"] if not x.startswith("p:")]
        ev[k] = dict(android=I if new else P, iphone=S, shots=v["shots"], note=v["states"])
    # Surfaces without a review: production code read, nothing more.
    for x in screens(): ev.setdefault(x["id"], dict(android=S, iphone=S, shots=[], note="Not opened in this audit"))
    # Pages opened by the 36 iPhone simulator tests of the release build (run 51845454330).
    for k in "S005 S006 S007 S008 S009 S010 S020 S030 S031 S041 S051 S062 S064 S090 S092 S110 S111 S114 S124 S130 S133 S160 S190 S192 S195 S197".split(): ev[k]["iphone"] = P
    for f in FEATURES:
        st = [ev[s]["android"] for s in f[3].split() if s in ev]
        ev[f[0]] = dict(android=(I if st and all(x == I for x in st) else H if I in st else P if P in st else S), iphone=P if any(ev[s]["iphone"] == P for s in f[3].split() if s in ev) else S, shots=[], note="From its screens")
    json.dump(ev, open(f"{D}/data/evidence.json", "w"), indent=1, ensure_ascii=False)
