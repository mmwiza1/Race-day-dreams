#!/usr/bin/env python3
"""Audit 20I only: what happened when each journey was walked in the published app, by platform.
Writes JOURNEYS_20I.md and data/journeys-20i.csv/json. evidence_20i.py reads J and STATES from here."""
import csv, json, os
D = "docs/post-0.35-comprehensive-product-audit"
DONE, FAULT, PART, FAIL, PRIOR, BLOCK = "Finished", "Finished, with a fault", "Partly walked", "Could not be finished", "Earlier evidence only", "Not possible here"
J = []
def j(id, name, path, android, iphone, presses, kept, wrong, back, rest="", findings=""):
    J.append(dict(id=id, name=name, path=path, android=android, iphone=iphone, presses=presses, kept_after_restart=kept, failure_states=wrong, back=back, remaining=rest, findings=findings))
j("J01", "New runner sets up and gets a plan", "S001 S002 S003 S005 S006 S007 S008 S010", DONE, FAULT, "Android 7 with defaults, iPhone 5 and a long form", "Plan on Home after a restart on both", "A day conflict is explained; a race needs a date", "Set-up steps go back one at a time (Android)", "", "UX-08 UX-07")
j("J02", "New strength athlete starts without running questions", "S001 S010 S110 S111", DONE, FAULT, "2 to Gym now", "Yes", "None special", "Works", "iPhone Plan tab still talks about running", "NAV-06")
j("J03", "New climber records a first session", "S001 S170 S171 S172 S173 S174", DONE, DONE, "6", "Session in history", "An empty session says what to add", "Works", "", "UX-09")
j("J04", "Hybrid athlete restores a history and builds a plan", "S196 S197 S010 S020", DONE, PART, "8 with the file page", "Yes; 102 runs, 78 workouts, 13 climbs", "A file that is not a backup is refused (tests)", "Works", "iPhone: data was put in place directly, because Apple's file page cannot be driven here", "UX-02")
j("J05", "Record a GPS run and review it", "S060 S062 S063 S064 S065 S067 S069 S080 S081", DONE, DONE, "Android 8, iPhone 8", "A run cut short was offered again", "Under 100 m, 0 km and a refused location (Android) all explained", "Back keeps the recording", "Simulated positions; long runs and a locked screen need a phone", "REL-02")
j("J06", "Log a treadmill run", "S060 S068 S069 S080", PART, PART, "3 to the form", "By tests", "Impossible values refused (tests)", "Works", "Form opened and read on both, not saved: the walker looked for a label that is worded differently", "")
j("J07", "Gym Now: design, start, finish, see it in Progress", "S110 S111 S112 S114 S121 S090", DONE, DONE, "5 to a started workout, 2 for each set", "Workout, sets and best kept", "Finish is off until a set is saved, without saying why", "Page offers to resume", "", "COACH-05 UI-07 ACC-05")
j("J08", "Build a timed workout, do it, reuse it", "S124 S125 S126 S115 S116 S127", DONE, PART, "8 to a started block", "Favourite kept (Android)", "Missing numbers explained beside Save", "Leaving keeps the draft", "iPhone: live block and favourite seen, end of the block not", "UX-09")
j("J09", "Log a past workout, edit it, delete it", "S130 S131 S132 S133", PART, PART, "4 to a saved exercise", "Draft kept on iPhone, asked about on Android", "A set is needed; explained", "Differs by platform", "Logging walked on both; opening a workout and the delete question on Android. The change itself rests on the storage tests of 20C", "NAV-05 NAV-07 UX-03")
j("J10", "Create a strength programme and activate it", "S140 S141 S142 S143 S145 S146", FAULT, FAULT, "8", "Yes, on Home, Strength and Calendar", "Nothing starts until accepted", "Works", "", "FUNC-02 NAV-01 NAV-06 FUNC-06 COACH-05 UX-11")
j("J11", "Set a strength goal and see it change the programme", "S153 S154 S155 S156 S142", DONE, PART, "3 to the form", "Goal paused, resumed and archived", "Unlikely dates explained (tests)", "Works", "iPhone: goal page used, form not opened", "DATA-02")
j("J12", "Enter three half marathons and a HYROX", "S040 S041 S043 S020", DONE, DONE, "4 a race, plus typing", "Yes", "No date is refused; races too close are explained", "Works", "", "UX-06 UI-08")
j("J13", "HYROX preparation from set-up to pacing", "S045 S046 S047 S048 S049 S050 S117", FAULT, FAIL, "6", "Answers kept", "First press refused on Android", "Works", "iPhone: the practice workout can never be started", "FUNC-04 FUNC-01 COACH-04")
j("J14", "HYROX result", "S051 S047", PRIOR, PRIOR, "None", "By tests", "Contradictory times refused (tests)", "Not walked", "Needs a race in the past, which the made-up athlete does not have; real-storage journey test rerun in 20C", "")
j("J15", "Check in when tired and accept a change", "S010 S011 S014", DONE, DONE, "4", "Answer counts for three days", "Unwell or in pain: rest and care (tests)", "Works", "", "UX-09")
j("J16", "Weekly review", "S012 S013", FAULT, FAULT, "2", "Not needed", "None", "Works", "Says 'still learning' after years of runs", "UX-02")
j("J17", "Find an exercise and learn it", "S160 S161 S162 S163 S164 S165", DONE, DONE, "3", "Exclusion and custom exercise kept", "A name is needed; explained", "iPhone has two ways back", "", "UI-07")
j("J18", "Bouldering session with a project", "S170 S176 S177 S178 S171", DONE, DONE, "6", "Yes", "None special", "Works", "Project saved; attempts over several days rest on tests", "")
j("J19", "Move and skip sessions", "S023 S032 S147", DONE, FAIL, "4", "Yes", "Clashes are pointed out", "Works", "iPhone has no way to do it for runs", "FUNC-07")
j("J20", "Interrupted workout is recovered", "S067 S114 S010", DONE, DONE, "2", "Set and time kept after the app was closed", "Discard asks first", "Works", "", "NAV-08")
j("J21", "Back up, erase, restore", "S196 S197 S200", DONE, BLOCK, "4 and the file page", "Counts match, five years included", "Cancel changes nothing", "Works", "iPhone: Apple's file page cannot be driven, and there is no erase", "PRIV-01 PRIV-02")
j("J22", "Widget is set up and matches the app", "S202 S203 S204 S210", DONE, FAIL, "10", "Style kept", "Placeholder when empty (tests)", "Works", "iPhone settings pages unreadable; placing one needs a signed build", "FUNC-05")
j("J23", "Update from the previous version", "S010", PRIOR, PRIOR, "None", "257 rows and all settings", "Not applicable", "Not applicable", "Android: signed update in run 51860018931. iPhone: storage tests", "")
j("J24", "Health data connected, denied and revoked", "S192 S220 S102 S103", PART, PART, "3", "Readings kept", "Works without any data", "Works", "Made-up readings shown. Real Health Connect and Apple Health need a phone", "REL-01")
j("J25", "Returning after a break", "S010 S012 S020", PRIOR, PRIOR, "None", "By tests", "By tests", "Not walked", "Simulated in 20E; not walked", "")
j("J26", "Large text and small screen", "S010 S020 S030 S090 S110 S190", DONE, DONE, "None", "Not applicable", "No lost action found", "Works", "Screen readers need a phone", "ACC-01 ACC-05 ACC-06 UI-08")
j("J27", "Diagnostics exported and reviewed", "S196 S198", PART, PART, "4", "Not needed", "Review comes first", "Works", "Review opened; the file was not sent anywhere", "")
j("J28", "Season of several years stays usable", "S010 S030 S090", DONE, DONE, "None", "1,038 runs, 780 workouts, 130 climbs", "None seen", "Works", "Speed needs a phone", "UX-02")
# Workflows the first list left out.
j("N01", "Remove a race and see the season change", "S040 S043", DONE, DONE, "5", "Yes", "Offers cancelling instead", "Works", "", "")
j("N02", "Correct a run", "S080 S081", DONE, DONE, "5", "Both figures kept", "0 is refused", "Works", "", "")
j("N03", "Give a run its shoes and link it to the plan", "S083 S085", DONE, DONE, "4 each", "Yes", "Offers sessions days away", "Works", "", "UX-12")
j("N04", "Write my own programme", "S144 S143", PART, PART, "9 to the first exercise", "Draft kept", "Missing parts listed", "Works", "Not activated", "UX-10")
j("N05", "Leave out an exercise", "S165", DONE, DONE, "6", "Yes", "Asks why", "Works", "", "")
j("N06", "Move an extra workout out of the programme", "S146 S148 S121", DONE, DONE, "9", "Yes", "Explains what counts", "Works", "", "")
STATES = {"Empty": (1, 1, ""), "Sparse history": (1, 1, "One plan or one session after set-up"), "Populated": (1, 1, ""), "Extensive history": (1, 1, ""),
 "Loading": (0, 0, "Too short to photograph; iPhone shows one that never ends (FUNC-04)"), "Error": (0, 0, "Refused files and failed writes rest on tests; no fault could be caused without changing the app"),
 "Invalid input": (1, 1, ""), "Missing permission": (1, 0, "The simulator did not show the refused state"), "Active workout": (1, 1, ""), "Interrupted workout": (1, 1, ""), "Partial workout": (1, 1, ""),
 "Completed workout": (1, 1, ""), "Several goals": (0, 0, "One strength goal beside several races; two strength goals rest on tests"), "Archived goals": (1, 1, ""), "Fatigue adjustment": (1, 1, ""),
 "Light": (1, 1, ""), "Dark": (1, 1, "Main pages"), "Large text": (1, 1, "Main pages"), "Small screen": (1, 1, "First-start, gym and climbing pages")}
AUTO = "Automated native UI interaction with visual evidence"
CLASS = {DONE: AUTO, FAULT: AUTO, FAIL: AUTO, PART: "Partial verification", PRIOR: "Applicable earlier automated evidence", BLOCK: "Blocked"}
def evidence():
    out = {}
    for x in J:
        out[x["id"]] = {p: {"class": CLASS[x[p]], "walks": [], "states": [], "pictures": 0, "remaining": x[p] + ". " + x["remaining"] if x[p] in (PART, FAIL, PRIOR, BLOCK) else ""} for p in ("android", "iphone")}
    for s, (a, i, why) in STATES.items():
        out["STATE:" + s] = {p: {"class": AUTO if v else "Partial verification", "walks": [], "states": [], "pictures": 0, "remaining": "" if v else why} for p, v in (("android", a), ("iphone", i))}
    return out
if __name__ == "__main__":
    F = {x["id"] for x in json.load(open(f"{D}/data/findings.json"))}; S = {r["id"] for r in csv.DictReader(open(f"{D}/data/screens.csv"))}
    for x in J: assert set(x["findings"].split()) <= F and set(x["path"].split()) <= S, x
    json.dump(J, open(f"{D}/data/journeys-20i.json", "w"), indent=1, ensure_ascii=False)
    with open(f"{D}/data/journeys-20i.csv", "w", newline="") as f:
        w = csv.DictWriter(f, J[0].keys(), lineterminator="\n"); w.writeheader(); w.writerows(J)
    n = lambda p, k, first: sum(x[p] == k and (x["id"][0] == "J") == first for x in J)
    o = [f"""# Journeys walked in checkpoint 20I

Made by `scripts/audit/journeys_20i.py`. An automatic walker pressed the published app on an Android 15 emulator and an iPhone 17 simulator, and every picture was looked at. Goals, starting points and choices
of J01 to J28 are in [JOURNEYS.md](JOURNEYS.md). N01 to N06 are six workflows the first list left out. "Presses" leaves out scrolling and typing.

| Result | Android, J01–J28 | iPhone, J01–J28 | Android, new | iPhone, new |
| --- | ---: | ---: | ---: | ---: |
"""]
    o += [f"| {k} | {n('android', k, True)} | {n('iphone', k, True)} | {n('android', k, False)} | {n('iphone', k, False)} |\n" for k in (DONE, FAULT, PART, FAIL, PRIOR, BLOCK)]
    o.append("\n| Journey | Screens | Android | iPhone | Presses | Kept after a restart | When something is wrong | Back | Still missing | Findings |\n| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |\n")
    o += [f"| **{x['id']}** {x['name']} | {x['path'].replace(' ', ' → ')} | {x['android']} | {x['iphone']} | {x['presses']} | {x['kept_after_restart']} | {x['failure_states']} | {x['back']} | {x['remaining'] or '–'} | {x['findings'] or '–'} |\n" for x in J]
    open(f"{D}/JOURNEYS_20I.md", "w").write("".join(o)); print("".join(o)[600:1500])
