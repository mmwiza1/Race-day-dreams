#!/usr/bin/env python3
"""Audit 20I only: Android and iPhone side by side. Writes PARITY.md, data/parity-20i.csv and side-by-side pictures."""
import csv, json, os, sys
from PIL import Image, ImageDraw, ImageFont
D = "docs/post-0.35-comprehensive-product-audit"
SAME, DIFF, BREAK, MISS_I, MISS_A, OK = "Same", "Differs", "Broken on one", "Missing on iPhone", "Missing on Android", "Platform's own way"
P = []
def p(area, what, state, android, iphone, screens, findings="", advice=""): P.append(dict(area=area, capability=what, state=state, android=android, iphone=iphone, screens=screens, findings=findings, advice=advice))
p("Start", "First choice of training", SAME, "Six choices", "Six choices", "S001")
p("Start", "Race set-up", DIFF, "Running history, then four steps with a verdict", "Empty Plan page, then one long form set to General Fitness", "S002 S005 S008", "UX-08", "Use the guided steps on both")
p("Start", "Strength-only start", DIFF, "Plan tab shows gym programmes", "Plan tab still shows running", "S020", "NAV-06", "One rule for both")
p("Start", "Climbing start", SAME, "First session saved", "First session saved", "S170 S171 S172 S173")
p("Home", "Today, week, races, unfinished workout", SAME, "Works", "Works", "S010 S067")
p("Home", "Check-in and weekly review", SAME, "Works", "Works", "S011 S012", "UX-02")
p("Plan", "Week and milestones", DIFF, "One card for movement routines", "14 links between the week and the details", "S020 S021", "UI-09", "Use the card")
p("Plan", "Planned run: move, skip, log by hand, choose a recording", MISS_I, "All present", "Start only", "S023 S024 S147", "FUNC-07", "Use the shared page")
p("Plan", "Finished gym workout opened from Plan", BREAK, "Empty log form", "Blank page", "S133", "NAV-05", "Open the workout")
p("Races", "Season, race form, conflicts, removal, race day", SAME, "Works", "Works", "S040 S041 S043 S044")
p("Races", "Start of a race recording", DIFF, "Names the race", "General heading", "S070", "", "Name the race")
p("HYROX", "Overview, stations, pacing, race day", SAME, "Works", "Works", "S046 S047 S048 S050")
p("HYROX", "Practice workout", BREAK, "Refused once, then starts", "Never starts", "S049 S124 S117", "FUNC-04", "Load before opening")
p("Running", "Record page", DIFF, "Choices in groups", "Flat list, location first", "S060 S062", "", "Use the groups")
p("Running", "GPS run: pace, pause, finish, discard, recovery", SAME, "Works", "Works", "S064 S065 S066 S067")
p("Running", "Start of recording", DIFF, "Free run records at once", "Asks to press Start recording", "S060 S064", "", "Decide on one")
p("Running", "Treadmill form", SAME, "\"Actual duration\"", "\"Duration\"", "S068", "", "Same label")
p("Running", "Correct, delete, link, shoe", SAME, "Works", "Works", "S081 S082 S083 S085", "UX-12")
p("Running", "Compare and look back", DIFF, "Shows the Dream Route here", "Names it but shows only the comparison", "S084", "", "Check the condition for showing it")
p("Running", "Recording notification", OK, "Silent, with Pause", "System location sign", "S221")
p("Calendar", "List, week, month", SAME, "Gym first, then runs", "Gym first, then runs", "S030 S031 S032", "NAV-07")
p("Calendar", "Planned gym day", BREAK, "Opens a log form", "Opens the session", "S033 S146", "NAV-01", "Follow iPhone")
p("Calendar", "Combined workout and run history", MISS_I, "One list with filters", "Calendar list only", "S086", "", "Accept, or share the page")
p("Strength", "Live workout, rest, pause, recovery", SAME, "Works", "Works", "S114 S120", "NAV-08")
p("Strength", "Room on the live page", DIFF, "Whole page", "Five fixed links on top", "S114 S124", "UI-07", "Remove them while training")
p("Strength", "Log a past workout", DIFF, "Extra page first; asks before leaving", "Opens at once; keeps unsaved entries", "S130 S132", "", "Follow iPhone")
p("Strength", "Exercise picker", DIFF, "Name and muscle", "Name twice", "S118 S128", "UI-07", "Pass the full text")
p("Strength", "New programme form, preview, activation", SAME, "Works, after an extra page", "Works, opens at once", "S141 S142 S145", "COACH-05 UX-11")
p("Strength", "Older programme form", DIFF, "Still offered first in several places", "Not offered", "S140 S141", "FUNC-02 ARCH-02", "Remove its entries")
p("Strength", "Sessions of the active programme", DIFF, "On the programme page, with blocks and weeks", "Only under Gym now, Planned workouts", "S140", "FUNC-06", "Share the page")
p("Strength", "Goals, bests, trends, recovery", SAME, "Works", "Works", "S150 S151 S153 S154 S157", "DATA-02")
p("Strength", "Earlier best saved with an empty box", BREAK, "Programming message", "\"Choose an exercise.\"", "S152", "UI-06", "Follow iPhone")
p("Strength", "Library, guide, custom, exclude, routines", SAME, "Works", "Works; two ways back", "S160 S161 S162 S163 S165 S166", "UI-07")
p("Bouldering", "Session, projects, plan a day, gym grades", SAME, "Works", "Works", "S170 S176 S179 S180")
p("Progress", "Overview, running, strength, bouldering", SAME, "Works", "Works", "S090")
p("Progress", "Body weight", DIFF, "Row in Progress", "From Home or Health", "S100", "", "Add the row")
p("Health", "Sleep and other readings", SAME, "Works with made-up readings", "Works with made-up readings", "S102", "REL-01")
p("Settings", "Widgets pages", BREAK, "Clear, with preview", "Everything drawn on top of everything", "S202 S203", "FUNC-05", "Put them in a page")
p("Settings", "Reminders", MISS_I, "Runs only", "None", "S193", "", "Decide")
p("Settings", "Safety advice", MISS_I, "Shown", "Title only", "S201", "DOC-01", "Show it")
p("Settings", "Erase all data", MISS_I, "Works; message leaves things out", "\"Unavailable\"", "S200", "PRIV-01 PRIV-02", "Add it")
p("Settings", "Recording storage", DIFF, "A page of its own", "A part of Settings", "S199")
p("Settings", "Backup and restore", OK, "Restored with exact counts", "File page opened; restore proven by the release tests only", "S196 S197")
p("Whole app", "Page name in the top bar", DIFF, "Always the app's name", "The page's name", "S010", "NAV-02", "Follow iPhone")
p("Whole app", "Names for screen readers", DIFF, "Set boxes without a name", "Many rows without a name", "S114 S190", "ACC-05 ACC-06", "Fix each")
p("Whole app", "Dates", DIFF, "One style", "Three or more styles", "S010 S030 S130", "UI-10", "One style")
p("Whole app", "Dark and larger text", SAME, "Readable", "Readable", "S010 S020 S030 S090 S110")
p("Whole app", "Settings page", OK, "Full page", "Sheet closed by a tick", "S190")
R = os.environ.get("WALKS", "")
SIDE = {"race-start": ("After choosing to train for a race", "51940010307/walk-android-start/setup-goal-1", "51942294257/walk-ios-a/i-race-landing"),
 "widgets": ("Settings, Widgets", "51940010307/walk-android-other/widgets-1", "51936890193/walk-ios-a/widgets-1"),
 "practice": ("HYROX practice, review this workout", "51948764204/walk-android-last6/hx-review2-1", "51948764204/walk-ios-m/hx-review2-1"),
 "finished-gym": ("A finished gym workout opened from Plan", "51948764204/walk-android-last6/gym-detail-1", "51948764204/walk-ios-m/gym-detail-1"),
 "planned-run": ("Today's planned run", "51951362213/walk-android-close8/run-move-same", "51945668528/walk-ios-j/choose-run-1"),
 "live-set": ("Recording a set", "51948764204/walk-android-last6/live-set-saved-1", "51948764204/walk-ios-m/live-set-saved-1")}
def pictures():
    font = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 26); os.makedirs(f"{D}/report-assets", exist_ok=True)
    for k, (t, a, i) in SIDE.items():
        ims = []
        for x in (a, i):
            r, j, n = x.split("/"); im = Image.open(f"{R}/{r}/{j}/shots/{n}.png").convert("RGB"); ims.append(im.resize((round(im.width * 1100 / im.height), 1100)))
        w = sum(m.width for m in ims) + 40; out = Image.new("RGB", (w, 1150), "white"); d = ImageDraw.Draw(out); x = 0
        for m, n in zip(ims, ("Android", "iPhone")): d.text((x + 4, 8), n, font=font, fill="#191919"); out.paste(m, (x, 50)); x += m.width + 40
        out.save(f"{D}/report-assets/parity-{k}.jpg", quality=86)
if __name__ == "__main__":
    F = {x["id"] for x in json.load(open(f"{D}/data/findings.json"))}
    for x in P: assert set(x["findings"].split()) <= F, x
    with open(f"{D}/data/parity-20i.csv", "w", newline="") as f:
        w = csv.DictWriter(f, P[0].keys(), lineterminator="\n"); w.writeheader(); w.writerows(P)
    json.dump(P, open(f"{D}/data/parity-20i.json", "w"), indent=1, ensure_ascii=False)
    if R: pictures()
    n = {s: sum(x["state"] == s for x in P) for s in (SAME, DIFF, BREAK, MISS_I, MISS_A, OK)}
    o = [f"""# Android and iPhone compared (checkpoint 20I)

Made by `scripts/audit/parity_20i.py` from the published app on both platforms: an Android 15 emulator and iPhone 17 and iPhone SE simulators. {len(P)} capabilities compared: """ + ", ".join(f"{c} {s.lower()}" for s, c in n.items() if c) + """.

**In short:** the shared parts match closely: plans, coaching, live workouts, bests and climbing behave the same. The faults sit in the frames each platform builds for itself.
Most missing iPhone actions already exist as shared pages that only Android opens.

"Same" means the same outcome was seen on both, not that every state was tried. Widgets on a Home Screen, Apple Health and Bluetooth could not be compared.

| Area | What | Result | Android | iPhone | Findings | Advice |
| --- | --- | --- | --- | --- | --- | --- |
"""]
    o += [f"| {x['area']} | {x['capability']} | {x['state']} | {x['android']} | {x['iphone']} | {x['findings'] or '–'} | {x['advice'] or '–'} |\n" for x in P]
    o.append("\n## Side by side\n")
    o += [f"\n### {t}\n\n![{t}: Android left, iPhone right](report-assets/parity-{k}.jpg)\n" for k, (t, _, _) in SIDE.items()]
    open(f"{D}/PARITY.md", "w").write("".join(o)); print(len(P), n)
