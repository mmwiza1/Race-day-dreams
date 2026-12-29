#!/usr/bin/env python3
"""Audit only, campaign 001: which page each walk picture shows, the picture index, the kept pictures and the coverage list.

Usage: campaign_001.py WALKS [--keep]     WALKS/RUN/walk-PLATFORM-PART/{log.txt,shots/}
Only a picture that exists counts. A page counts as opened on a platform when at least one usable picture shows it."""
import collections, csv, glob, os, re, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from evidence_20i import MAP
ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "../..")); OUT = f"{ROOT}/docs/assurance/campaign-001"
NEW = {
 "S002": "setup-resume", "S005": "u-goal-kind u-goal-race-missing u-goal-huge u-goal-dark v-goal", "S006": "u-goal-approach u-goal-huge-approach", "S007": "u-goal-week", "S008": "u-goal-review r-setup-problem r-setup-back",
 "S230": "u-body-900-saved z-weight-ask", "S231": "z-rested z-rest-undone s-checkin-rested", "S232": "z-races-options", "S148": "z-extra-ask", "S222": "z-rest-notification", "S066": "z-run-discard g-run-discard g-run-kept", "S010": "g-run-gone q-older-home s-home s-checkin-home s-empty-home s-huge-home s-small-home home-skipped q-active-home u-home six-home proof-home h-full-home h-full-start h-killed-home h-zone-before h-zone-open h-zone-auckland h-zone-honolulu setup-relaunch setup-made v-note-first v-note-again v-note-quiet v-note-kept",
 "S011": "s-checkin s-checkin-suggest s-checkin-rested checkin u-checkin", "S020": "setup-plan setup-plan-next plan-skipped q-older-plan q-active-plan h-zone-plan-auckland h-zone-plan-honolulu nav-plan-gym nav-plan-run r-planned-skipped-plan s-plan",
 "S022": "c-rebuild", "S023": "r-planned r-planned-options r-planned-skip r-planned-move-same planned-skip", "S013": "plan-change",
 "S030": "u-calendar", "S031": "s-calendar s-calendar-next s-checkin-calendar s-empty-calendar s-huge-calendar s-small-calendar q-active-calendar u-calendar-huge years-calendar",
 "S040": "s-races u-races-huge hx-races u-season race-added", "S041": "s-race-add s-race-edit race-edit u-race-form u-race-error u-race-huge u-small-race", "S042": "season-rebuild-ask season-rebuilt race-rebuild-ask",
 "S045": "r-hyrox-review r-hyrox-race q-hyrox-race hx-review", "S049": "r-practice-first", "S117": "r-practice-live hx-live hx-part", "S060": "u-run-now v-run", "S061": "run-step run-lookback", "S064": "years-run-live",
 "S068": "treadmill-filled treadmill-saved done-treadmill-filled done-treadmill-saved", "S080": "run-manage", "S086": "s-history r-list r-list-strength r-huge-list u-history u-history-filters", "S082": "again-delete-open again-delete-closed again-delete-kept r-delete r-delete-cancelled r-delete-kept deleted-restart",
 "S090": "s-progress s-progress-running s-empty-progress u-progress u-progress-huge progress-after-gym v-charts-run", "S093": "dream", "S100": "g-weight-list g-weight-delete done-weight-wrong done-weight-saved done-weight-kept c-weight-invalid", "S101": "u-body u-body-900-saved body-invalid body-typed", "S102": "health",
 "S110": "q-older-strength q-active-strength s-strength u-strength h-full-strength", "S111": "g-gymnow q-gymnow q-active-gymnow q-huge-gymnow q-huge-choices v-gym-now v-gym-choices", "S112": "q-gen q-huge-gen length gymlength cond-review", "S113": "q-swap r39-swap",
 "S114": "r39-live r39-paused r39-recover q-live q-live-waiting v-live v-live-empty small s-set-live six-live r39-draft-live h-full-set h-full-after-room h-full-live", "S115": "six-block six-round six2-block six-after-restart six-recovered", "S119": "r39-finish-ask finish-early h-full-finish", "S120": "r39-discard-ask discard-ask discard-kept live-discard",
 "S121": "r39-summary proof-pb-message", "S123": "r39-plates", "S124": "v-build builder-newdraft r39-draft c-draft-new c-draft-replace c-draft-discard", "S125": "g-block g-block-remove r39-structures r39-blocks r39-block-kinds v-blocks v-block v-block-invalid block-saved", "S127": "r39-favourite six-favourites",
 "S130": "v-log v-log-invalid log-exercise log-after-restart c-log-copy c-log-copied", "S131": "log-block-invalid", "S132": "c-log-leave", "S133": "gym-detail six-detail six-edit six-edit-block done-delete-ask gym-delete-kept six-large six-large-block", "S134": "six-list done-delete-after done-delete-restart",
 "S140": "g-programme g-change q-older-programme q-started prog-page prog-changes q-race-gym", "S141": "q-create q-choices q-race-made u-programme-make u-programme-choices s-make-run", "S142": "q-preview s-make-preview s-made", "S143": "own-preview", "S144": "r-own r-own-draft q-own q-own-blank prog-builder", "S145": "q-start-ask", "S146": "q-gym-start q-gym-create", "S147": "gym-move-options gym-move-preview",
 "S150": "six-progress v-charts-gym", "S155": "proof-goal s-goal", "S160": "r-library r-library-back v-filter-strength v-filter-squat", "S162": "r-exercise u-exercise u-exercise-huge r-huge-exercise", "S163": "v-guide v-guide-huge", "S166": "mobility",
 "S152": "g-pb-form", "S180": "g-scale g-scale-invalid", "S198": "g-diagnostics-clear",
 "S170": "u-climb", "S171": "c-climb-discard", "S172": "c-climb-problem", "S174": "c-climb-detail c-climb-delete", "S176": "c-projects", "S177": "c-project c-project-open c-project-delete",
 "S190": "u-settings r-set-dark r-set-huge r-set-kept s-set s-set-huge", "S191": "done-settings-training", "S193": "r-set-reminders", "S194": "r-set-dark-open r-set-dark-updates r-set-huge-updates set-updates", "S195": "r-set-words r-set-words-back", "S196": "u-storage h-full-export s-set-open picker", "S197": "q-older-restore restore-ask restore-done",
 "S201": "c-licences proof-safety", "S202": "r-set-widgets s-widgets c-widgets", "S203": "widget-configure c-widget-standard", "S204": "x-links", "S233": "v-note-opened v-note-asked s-note-kept s-note-after", "S234": "v-delete-ask v-delete-kept",
}
if True:  # c001-owner, c001-owner2, c001-gaps4 and names found while reading
    for s, n in {"S128": "k-choose-light k-choose-light-open k-choose-light-keyboard k-choose-dark k-choose-dark-open k-choose-dark-keyboard k-choose-large k-choose-large-open k-choose-large-keyboard k-choose-small k-choose-small-open k-choose-small-keyboard k-search-none k-weighted-pullup k-weight-keyboard o-choose-small o-choose-small-open o-choose-small-keyboard",
  "S130": "k-log-light k-log-dark k-log-large k-log-small k-log-after-close k-set-added k-exercise-saved k-reps-keyboard o-chosen o-weight-keyboard o-reps-keyboard o-set-two o-exercise-saved o-after-close-form o-after-close-draft o-date-picker", "S132": "o-remove-ask", "S155": "o-goal-form k-goal-form",
  "S111": "k-gymnow k-gymnow-equipment k-gymnow-more", "S190": "k-settings", "S160": "k-library m-library-active", "S112": "length-90 ", "S030": "s-list", "S100": "health-measure u-body-900", "S010": "o-after-close-home", "S143": "prog-exercise",
  "S166": "routines", "S167": "routine", "S211": "widget-clear", "S212": "widget-agenda", "S050": "m-hyrox-raceday", "S051": "hx-result", "S103": "reading-heart reading-sleep", "S191": "m-settings-training", "S121": "extra-summary", "S148": "extra-ask", "S222": "rest-notification",
  "S041": "m-race-edit", "S043": "race-remove-ask", "S125": "m-structure", "S144": "m-own-active m-own-blank m-own-refused", "S140": "m-change-future"}.items(): NEW[s] = NEW.get(s, "") + " " + n
SKIP = re.compile(r"^(fail-|raw|c-raw|picker)")
stem = lambda n: re.sub(r"-\d+$", "", n)
PAGE = collections.defaultdict(set)
for source in (MAP, NEW):
    for s, names in source.items():
        for n in names.split(): PAGE[n].add(s)
PAGE["data-delete-ask"].add("S234"); PAGE["health-measure"] = {"S100"}  # the tile of body weight opens the weight page, not a health reading
def pages(n): return PAGE.get(n) or PAGE.get(stem(n)) or set()
def state(n):
    for w, t in (("invalid", "Invalid input"), ("wrong", "Invalid input"), ("error", "Invalid input"), ("missing", "Invalid input"), ("full", "Phone full"), ("empty", "Empty"), ("ask", "Question before a change"), ("discard", "Question before a change"), ("delete", "Question before a change"), ("saved", "Saved"), ("paused", "Paused"), ("recover", "Interrupted"), ("restart", "After a restart"), ("relaunch", "After a restart"), ("killed", "Interrupted"), ("live", "Active workout"), ("years", "Five years of data")):
        if w in n: return t
    return "Populated"
def profile(seed): return {"empty": "None, new athlete", "years": "Hybrid, five years", "six-sessions": "The six gym sessions"}.get(seed, "Hybrid, 26 weeks")
def read(walks):
    """One row for each picture of each walk job, with the settings of the walk that took it."""
    rows = []
    for log in sorted(glob.glob(f"{walks}/*/walk-*/log.txt")):
        run, job = log.split("/")[-3:-1]; platform = "iPhone" if "-ios-" in job else "Android"; made = {}
        heads = {m[1]: m[2] for m in re.finditer(r"^== (\S+)(.*?)(?: @\d+)?$", open(log, errors="replace").read(), re.M)}; failed = set(re.findall(r"^FAILED (\S+)", open(log, errors="replace").read(), re.M))
        for f in glob.glob(f"{ROOT}/scripts/audit/walks/*.txt"):
            w = None
            for l in open(f):
                l = re.sub(r"^[ai] ", "", l.strip())
                if l.startswith("== "): w = l.split()[1]
                elif l.startswith("shot:"): made[l[5:]] = w
                elif l.startswith("pages:"): made[l[6:].rsplit(":", 1)[0]] = w
        for p in sorted(glob.glob(os.path.dirname(log) + "/shots/*.png")):
            n = os.path.basename(p)[:-4]
            if SKIP.match(n): continue
            w = made.get(n) or made.get(stem(n)) or ""; o = dict(x.split("=", 1) for x in heads.get(w, "").split() if "=" in x)
            rows.append(dict(picture=n, platform=platform, screens=" ".join(sorted(pages(n))), walk=w, walk_finished="no" if w in failed else "yes", profile=profile(o.get("seed", "")), state=state(n), theme="Dark" if o.get("theme") == "dark" else "Light",
                             text={"huge": "200%" if platform == "Android" else "Largest", "big": "150%"}.get(o.get("text"), "Normal"), size=o.get("size", "Phone"), run=run, job=job, file=p))
    return rows
if __name__ == "__main__":
    rows = read(sys.argv[1]); unknown = sorted({stem(r["picture"]) for r in rows if not r["screens"]})
    print(len(rows), "pictures;", len({(s, r["platform"]) for r in rows for s in r["screens"].split()}), "page and platform pairs; without a page:", " ".join(unknown))
    with open(f"{OUT}/data/pictures.csv", "w", newline="") as f:
        w = csv.DictWriter(f, [k for k in rows[0] if k != "file"], lineterminator="\n", extrasaction="ignore"); w.writeheader(); w.writerows(rows)
    seen = collections.defaultdict(set)
    for r in rows: [seen[r["platform"]].add(s) for s in r["screens"].split()]
    cover = [r for r in csv.DictReader(open(f"{ROOT}/docs/assurance/coverage.csv")) if r["type"] not in ("feature", "journey") and r["id"][0] != "D"]
    for p in ("Android", "iPhone"):
        k = p.lower() + "_last_evidence"; print(p, "not opened yet:", " ".join(r["id"] for r in cover if r["id"] not in seen[p] and r[k] != "Not applicable"))
