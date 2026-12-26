#!/usr/bin/env python3
"""Audit 20I only: the same scoring scale, applied to each platform from the 20I pictures.

20A-20H scored Android pages only; those scores stay in screen_reviews.py. Here '=' keeps the Android score, a list replaces
or adds one, and the reason is written beside every change. iPhone scores are new. Responsiveness stays unassessed: a
simulator or emulator is no guide to a phone. Writes data/screen-scores-20i.csv and SCREEN_SCORES_20I.md."""
import csv, json, os, sys
sys.path.insert(0, os.path.dirname(__file__))
from inventory import screens
from screen_reviews import R, WEIGHTS, CRITERIA
from screens_catalogue import overall
D = "docs/post-0.35-comprehensive-product-audit"
S = {}
def v(t): return None if t == "-" else [None if x == "-" else int(x) for x in t.split()] + [None]
def s(id, android, iphone, why): S[id] = (android if android == "=" else v(android), v(iphone), why)
# F U H A D V: function, usability, hierarchy, accessibility, data, visual
s("S001", "=", "78 82 88 80 84 86", "iPhone: the race choice leads to an empty Plan page (UX-08)")
s("S002", "=", "72 66 66 76 74 78", "iPhone has one baseline page and nothing leads a new user to it")
s("S003", "82 74 76 78 80 78", "-", "Five rows and a Continue; plain")
s("S004", "82 72 74 74 84 76", "-", "Start time typed as HH:MM")
s("S005", "=", "62 58 62 76 70 72", "iPhone: one long form set to General Fitness, no steps, no verdict (UX-08)")
s("S006", "=", "-", "iPhone has no such step"); s("S007", "=", "-", "iPhone has no such step"); s("S008", "=", "-", "iPhone has no such step"); s("S009", "=", "-", "iPhone was seen with Apple's own date picker only in other forms")
s("S010", "=", "82 80 84 78 78 88", "Both: five screens long. iPhone: some rows are nameless buttons (ACC-06)")
s("S011", "=", "86 84 82 80 86 84", "Wrapped choices touch (UI-08)")
s("S012", "=", "72 70 72 80 60 84", "Says 'still learning' after years of runs (UX-02)")
s("S014", "84 82 84 80 84 86", "84 82 84 80 84 86", "Says clearly that nothing changes until accepted")
s("S020", "=", "64 62 58 78 74 84", "iPhone: 14 links in the middle, finished gym workout opens blank (UI-09, NAV-05); both ignore the gym programme (NAV-06)")
s("S021", "84 78 80 80 84 86", "84 78 78 80 84 86", "Milestones clear; many 'Why?' rows")
s("S023", "=", "60 66 78 80 72 82", "iPhone: cannot move, skip or log by hand (FUNC-07)")
s("S024", "82 80 82 80 84 82", "-", "iPhone has no such page; its picture is the planned workout")
s("S030", "=", "74 62 62 80 70 84", "All gym workouts first, then runs; iPhone shows a third date style (NAV-07, UI-10)")
s("S031", "=", "82 80 86 82 84 86", "Recorded gym rows do not open (NAV-07)")
s("S032", "=", "86 82 86 82 82 86", "Key leaves out climbing")
s("S040", "=", "88 84 82 80 90 86", "Conflicts explained well on both")
s("S041", "=", "84 76 80 76 84 82", "Same form; choices touch")
s("S043", "88 86 86 82 88 86", "88 86 86 82 88 86", "Says what stays and offers cancelling instead")
s("S044", "82 78 80 80 82 84", "82 78 80 80 82 84", "Useful checklist; no pace estimate from training runs alone")
s("S045", "=", "86 80 84 78 88 86", ""); s("S046", "=", "86 82 84 80 84 88", ""); s("S047", "=", "88 82 84 80 88 88", ""); s("S048", "=", "86 78 80 78 86 86", "")
s("S049", "70 68 76 78 84 84", "42 48 74 76 80 80", "Android: first press is refused. iPhone: the workout never becomes usable (FUNC-04)")
s("S050", "=", "86 82 84 80 86 88", ""); s("S051", "=", "-", "Not opened in 20I: it needs a race in the past")
s("S060", "=", "80 70 66 78 80 78", "iPhone: a flat list, location first; Android groups the choices")
s("S061", "80 70 72 76 84 72", "80 70 72 76 84 72", "Many text buttons for each step")
s("S062", "=", "84 80 80 80 82 82", ""); s("S063", "=", "-", "The simulator did not show the refused state")
s("S064", "88 86 88 82 86 86", "86 84 86 80 84 86", "Clear large figures; 'Pace unavailable' breaks inside a word when paused")
s("S065", "88 84 86 82 88 84", "88 82 84 80 88 84", "Discard looks like Keep recording")
s("S066", "-", "86 84 84 80 86 84", "Under 100 m explained")
s("S067", "88 86 88 82 90 86", "88 86 88 80 90 86", "Unfinished run found again after the app was killed")
s("S068", "86 82 82 78 86 82", "84 82 82 78 86 84", "Android and iPhone name the boxes differently")
s("S069", "84 80 80 80 86 84", "82 76 76 80 86 82", "iPhone shows the long detail at once")
s("S070", "82 78 78 80 82 82", "76 72 72 78 78 78", "iPhone does not name the race")
s("S080", "=", "80 72 72 78 84 84", "Long; offers a route for a typed run; score rows without a score (UX-09)")
s("S081", "90 84 86 80 92 84", "90 84 86 80 92 84", "0 is refused with a reason; the original is kept")
s("S082", "88 86 86 82 90 84", "88 86 86 80 90 86", "")
s("S083", "86 82 82 80 86 82", "86 80 80 78 86 82", "Only found low on the run page")
s("S084", "82 76 78 80 84 84", "78 74 76 78 84 84", "iPhone shows less than its subtitle says")
s("S085", "78 66 70 78 74 80", "78 66 70 78 74 80", "Offers sessions days away from the run (UX-12)")
s("S086", "84 80 82 80 84 84", "-", "Android only; no climbing")
s("S090", "=", "80 78 82 74 76 88", "iPhone: nameless rows; Bouldering tab off the edge with larger text")
s("S091", "=", "84 76 76 78 86 84", ""); s("S092", "=", "86 82 84 80 86 86", "Decimals differ between platforms"); s("S093", "=", "-", "")
s("S094", "84 74 78 80 86 82", "84 76 78 78 86 82", "Hard to find: under Training on Android, Health on iPhone")
s("S100", "80 78 80 78 80 80", "80 76 78 76 82 82", "Android accepted-value and one-press delete concerns; iPhone has two ways to the page")
s("S101", "=", "78 72 72 78 76 82", ""); s("S102", "=", "84 80 84 78 88 88", "27 days of readings shown clearly")
s("S110", "=", "74 74 82 72 82 88", "iPhone: 'More detail' rows are read as plain text (ACC-06); no word of an unfinished workout (NAV-08)")
s("S111", "=", "82 66 62 76 80 80", "iPhone: five fixed links use the top (UI-07)")
s("S112", "=", "84 74 74 78 86 82", "Length falls short on both (COACH-05)")
s("S113", "88 84 86 82 88 88", "-", "Alternatives with reasons")
s("S114", "84 80 82 66 86 86", "84 72 70 78 86 82", "Android: boxes without names (ACC-05). iPhone: about 510 of 874 points left for the workout (UI-07)")
s("S115", "=", "86 76 76 78 88 82", ""); s("S116", "=", "-", "")
s("S117", "=", "-", "The iPhone page could not be reached from the practice list (FUNC-04)")
s("S118", "84 80 82 80 84 84", "82 72 74 78 80 78", "iPhone repeats each name and leaves out the muscle (UI-07)")
s("S121", "=", "86 76 76 78 88 82", "")
s("S119", "86 86 84 82 90 86", "-", "Says that only what was done is saved")
s("S133", "86 76 74 80 90 82", "-", "Every set with its effort; delete is behind 'Workout options' at the far end")
s("S123", "88 84 84 80 90 86", "88 84 84 80 90 86", "Target filled in; bar weight asked first")
s("S124", "=", "82 68 68 76 86 80", "")
s("S125", "=", "82 68 68 76 86 80", "")
s("S126", "84 78 80 78 86 84", "84 72 74 76 86 80", "")
s("S127", "=", "84 74 74 78 84 72", ""); s("S128", "86 82 82 80 86 84", "80 70 72 76 80 76", "iPhone repeats each name (UI-07)")
s("S130", "78 70 78 66 84 86", "82 76 80 78 86 86", "Android: an extra page first and boxes without names. iPhone opens at once and restores unsaved work")
s("S131", "82 78 78 78 86 84", "-", "Asks to save the exercise first"); s("S132", "88 86 86 82 90 86", "-", "iPhone keeps the draft and does not ask")
s("S134", "82 80 82 80 84 84", "-", "")
s("S140", "=", "56 58 62 78 72 72", "iPhone: the sessions are only listed under Gym now (FUNC-06)")
s("S141", "=", "74 66 72 76 70 78", "iPhone goes straight to the current form; both ignore history (UX-11)")
s("S142", "=", "70 66 64 76 72 78", "Shorter than asked with no reason (COACH-05)")
s("S143", "84 78 80 80 84 84", "84 78 80 78 84 84", "")
s("S144", "80 66 68 76 82 70", "78 62 66 74 80 68", "Four text buttons for each block and workout")
s("S145", "=", "88 84 86 80 86 86", ""); s("S146", "60 60 74 80 70 82", "82 74 76 78 84 78", "Android: from the calendar it opens an empty log form, not the session (NAV-05)")
s("S147", "86 78 76 78 86 80", "-", "No message after skipping; iPhone has no way in for runs (FUNC-07)"); s("S148", "84 76 78 78 88 82", "82 68 66 76 88 80", "Explains itself, in heavy wording; the iPhone text is much longer")
s("S150", "84 82 84 82 80 88", "84 82 84 76 80 88", ""); s("S151", "86 82 84 82 88 86", "86 82 84 78 88 86", "")
s("S152", "68 70 70 76 80 70", "82 74 76 76 84 78", "Android shows a programming message when the box is empty (UI-06)")
s("S153", "=", "86 82 84 78 82 84", ""); s("S154", "88 82 84 82 80 88", "88 82 84 80 80 88", "Data lowered: 'Effort: not recorded' although it was (DATA-02)")
s("S155", "=", "-", ""); s("S156", "90 88 88 82 90 86", "90 88 88 80 90 86", "")
s("S157", "80 76 78 80 78 84", "80 76 78 78 78 84", "'Keep my current programme' without a programme (UX-09)")
s("S160", "=", "86 82 84 78 84 88", ""); s("S161", "86 80 82 78 86 80", "86 80 82 76 86 82", "")
s("S162", "=", "86 78 82 78 86 88", "iPhone: two ways back, last tab cut off (UI-07)"); s("S163", "=", "88 82 84 80 86 90", "")
s("S164", "84 82 84 82 86 86", "84 78 80 78 86 84", ""); s("S165", "90 86 86 82 88 84", "90 86 86 80 88 86", "")
s("S166", "86 82 84 82 84 86", "86 82 84 80 84 86", ""); s("S167", "-", "86 84 86 80 84 88", "")
s("S170", "=", "84 82 86 80 84 88", ""); s("S171", "86 84 84 80 86 86", "86 82 80 78 86 80", "Heading breaks inside a word on the small iPhone")
s("S172", "82 80 86 82 78 88", "82 80 86 80 78 88", "Lowered: Save at once records a flash (UX-09)")
s("S173", "88 86 86 82 88 88", "88 86 86 80 88 88", ""); s("S174", "-", "86 82 84 80 88 86", ""); s("S175", "84 82 84 80 86 86", "84 82 84 78 86 86", "")
s("S176", "84 82 84 80 84 86", "84 82 84 78 84 86", ""); s("S177", "=", "84 82 84 78 82 88", ""); s("S178", "=", "84 82 84 78 82 88", "")
s("S179", "80 70 78 78 82 82", "80 70 78 76 82 82", "Only one day earlier or later at a time"); s("S180", "84 80 80 78 84 80", "84 80 80 76 84 80", "")
s("S190", "=", "84 80 84 72 84 84", "iPhone: Widgets and Training words have nameless buttons (ACC-06)")
s("S191", "84 76 78 80 82 80", "84 76 76 78 82 80", ""); s("S192", "82 76 78 80 82 80", "82 76 78 78 82 82", ""); s("S193", "78 68 74 76 80 76", "-", "Runs only; time typed. iPhone has no reminders")
s("S194", "88 84 84 82 88 84", "88 84 84 80 88 84", ""); s("S195", "88 84 84 82 88 84", "88 84 84 80 88 84", "")
s("S196", "=", "86 78 74 78 86 84", ""); s("S197", "=", "-", "Counts match what was in the file, also for five years. iPhone: only the file page was reached")
s("S198", "86 80 80 80 90 80", "86 80 80 78 90 80", ""); s("S199", "82 70 72 78 86 78", "-", "Hard words")
s("S200", "78 72 76 80 72 78", "-", "Message leaves things out, nothing said afterwards (PRIV-02). iPhone has none (PRIV-01)")
s("S201", "86 80 80 80 86 80", "62 74 76 80 70 80", "iPhone page named 'safety' has no safety advice (DOC-01)")
s("S202", "88 84 86 80 88 86", "20 14 10 20 60 10", "iPhone draws everything on top of everything (FUNC-05)")
s("S203", "88 82 84 78 88 88", "20 14 10 20 60 10", "Same cause (FUNC-05)")
s("S204", "84 82 84 80 84 84", "-", ""); s("S210", "84 - 84 80 86 88", "-", "Placed on a launcher and seen with real data")
s("S220", "82 74 74 80 86 72", "-", "Older look"); s("S221", "88 86 86 82 88 86", "-", "")
def table():
    names = {x["id"]: x["name"] for x in screens()}; out = []
    ev = json.load(open(f"{D}/data/evidence-20i.json"))
    for id, name in names.items():
        a, i, why = S.get(id, ("=", None, "")); first = R[id]["scores"] if id in R else None
        for p, w in (("Android", first if a == "=" else a), ("iPhone", i)):
            n = ev.get(id, {}).get(p.lower(), {}).get("pictures", 0)
            assert not w or p == "Android" and a == "=" or n, (id, p, "scored without a picture")
            o, c = overall(w or [None] * 7); fo = overall(first)[0] if first and p == "Android" else None
            out.append(dict(id=id, name=name, platform=p, original=fo if fo is not None else "", **dict(zip(CRITERIA, ["" if x is None else x for x in (w or [None] * 7)])),
                total=o if o is not None else "", weight_assessed=c, pictures_20i=n, changed="yes" if fo is not None and o != fo else "", reason=why))
    return out
if __name__ == "__main__":
    T = table()
    with open(f"{D}/data/screen-scores-20i.csv", "w", newline="") as f:
        w = csv.DictWriter(f, T[0].keys(), lineterminator="\n"); w.writeheader(); w.writerows(T)
    by = {}
    for t in T: by.setdefault(t["id"], {})[t["platform"]] = t
    n = {p: [t for t in T if t["platform"] == p and t["total"] != ""] for p in ("Android", "iPhone")}; mean = {p: sum(t["total"] for t in n[p]) / len(n[p]) for p in n}
    both = [b for b in by.values() if b["Android"]["total"] != "" and b["iPhone"]["total"] != ""]
    g = lambda p: round(sum(b[p]["total"] for b in both) / len(both), 1)
    o = [f"""# Screen scores by platform (checkpoint 20I)

Made by `scripts/audit/scores_20i.py`. Same scale and weights as [SCREENS.md](SCREENS.md). One reviewer's judgement, from pictures of the published app on an Android emulator and an iPhone simulator.
Responsiveness is not scored, and no screen reader was used. **A gap means not assessed, not good or bad.**

| | Android | iPhone |
| --- | ---: | ---: |
| Screens with a score | {len(n['Android'])} | {len(n['iPhone'])} |
| Mean of those | {mean['Android']:.1f} | {mean['iPhone']:.1f} |
| Mean of the {len(both)} scored on both | {g('Android')} | {g('iPhone')} |

20A to 20H gave {sum(t['original'] != '' for t in T)} screens a total, on Android only. {sum(t['changed'] == 'yes' for t in T)} of those Android totals changed; the old total is shown beside the new one and the reason is in the last column.

## Largest differences between the platforms

| Screen | Android | iPhone | Why |
| --- | ---: | ---: | --- |
"""]
    o += [f"| {b['iPhone']['id']} {b['iPhone']['name']} | {b['Android']['total']} | {b['iPhone']['total']} | {b['iPhone']['reason']} |\n" for b in sorted(both, key=lambda b: -abs(b["Android"]["total"] - b["iPhone"]["total"]))[:14]]
    o.append("\n## All screens\n\nF function, U usability, H hierarchy, A accessibility, D data, V visual.\n\n| Screen | Android first | Android now | F U H A D V | iPhone | F U H A D V | Reason or note |\n| --- | ---: | ---: | --- | ---: | --- | --- |\n")
    vec = lambda t: " ".join(str(t[c]) if t[c] != "" else "–" for c in CRITERIA[:6])
    o += [f"| {i} {b['Android']['name']} | {b['Android']['original'] or '–'} | {b['Android']['total'] or '–'} | {vec(b['Android'])} | {b['iPhone']['total'] or '–'} | {vec(b['iPhone'])} | {b['iPhone']['reason']} |\n" for i, b in by.items()]
    open(f"{D}/SCREEN_SCORES_20I.md", "w").write("".join(o)); print("".join(o)[:3300])
