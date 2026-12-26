#!/usr/bin/env python3
"""Audit only: links every screen to the 20I walk pictures that show it.

Usage: evidence_20i.py WALK_FOLDER  (RUN/walk-PLATFORM-NAME/shots/*.png)
Writes data/evidence-20i.json and data/screenshots-20i.csv. A picture counts only when it was looked at;
INVALID holds pictures that show some other page because the walker pressed the wrong thing.
"""
import collections, csv, json, os, re, sys
D = "docs/post-0.35-comprehensive-product-audit"
AUTO = "Automated native UI interaction with visual evidence"
# Screen: picture names without their page number.
MAP = {
 "S001": "start-choice", "S002": "setup-baseline baseline-summary", "S003": "baseline-fill", "S004": "baseline-assess",
 "S005": "setup-goal i-goalform i-goalform-edit", "S006": "setup-approach", "S007": "setup-week", "S008": "setup-verdict", "S009": "date-picker",
 "S010": "home-new restored-home home-active home-planned home-strengthonly years-home dark-home large-home home-strength-day home-skipped huge-home start-climb start-hybrid setup-made", "S011": "checkin-1 checkin-2 checkin-3", "S012": "weekly", "S013": "plan-change", "S014": "checkin-3",
 "S020": "plan-made plan-active dark-plan large-plan plan-empty plan-seed plan-skipped huge-plan plan-gym-only", "S021": "plan-details", "S022": "rebuild-dialog", "S023": "workout", "S024": "choose-run",
 "S030": "cal-default cal-list years-list dark-calendar large-calendar calendar-empty huge-calendar nav-plan-done", "S031": "cal-week", "S032": "cal-month years-month", "S033": "cal-day cal-day-gym",
 "S040": "races race-added race-removed season", "S041": "race-form race-edit race-form-invalid", "S042": "season-rebuild-ask season-rebuilt", "S043": "race-remove-ask", "S044": "raceday",
 "S045": "hyrox-race", "S046": "hyrox-overview", "S047": "hyrox-stations", "S048": "hyrox-pacing", "S049": "hyrox-practice hx-practice hx-first-press", "S050": "hyrox-raceday", "S051": "hx-result hx-races",
 "S060": "run-now runnow", "S061": "run-step run-builder", "S062": "start-record run-now", "S063": "run-denied run-permission", "S064": "run-live run-paused run-live-route run-live-back", "S065": "run-finish", "S066": "run-discard", "S067": "interrupted-home recover-home",
 "S068": "treadmill-form treadmill-filled treadmill-saved record-run", "S069": "run-saved run-finish", "S070": "race-run",
 "S080": "run-detail run-saved", "S081": "run-correct run-correct-invalid run-corrected", "S082": "run-delete-ask run-delete-kept", "S083": "shoe-assign", "S084": "run-compare", "S085": "run-link", "S086": "run-history",
 "S090": "progress progress-running progress-empty years-progress dark-progress large-progress huge-progress progress-after-gym", "S091": "running-pbs", "S092": "trends", "S093": "milestones-page milestones", "S094": "shoes",
 "S100": "body body-add body-invalid body-typed", "S101": "protein", "S102": "health-sleep", "S103": "health-measure",
 "S110": "strength strength-active strength-empty dark-strength large-strength recover-strength huge-strength huge-gym", "S111": "gymnow design start-gym recover-live start-gym", "S112": "design-review length-20 length-30 length-45 length-60 length-75 gymlength-45 gymlength-60 gymlength-75", "S113": "replace",
 "S114": "live open-live live-set-empty live-set-saved recover-live live-paused live-empty-tap live-typed live-rest builder-live", "S115": "cond-live cond-block", "S116": "cond-end", "S117": "hx-live hx-part hx-live2", "S118": "add-exercise", "S119": "finish-early finish-early-ask", "S120": "discard-ask discard-kept live-discard live-discard-ask",
 "S121": "gym-summary extra-summary", "S123": "plates", "S124": "build cond-form hx-review2", "S125": "blocks block-kind block-saved blocks-entry", "S126": "builder-exercise build-one", "S127": "block-saved builder-favourite favourites", "S128": "choose-exercise",
 "S130": "log log-invalid log-exercise log-form log-saved log-after-restart", "S131": "log-block log-block-invalid", "S132": "log-guard log-leave", "S133": "gym-detail gym-delete-ask gym-detail-open", "S134": "gym-history",
 "S140": "prog-home prog-build prog-active prog-current", "S141": "prog-wizard gen-form old-form", "S142": "prog-preview old-preview", "S143": "prog-exercise prog-changes", "S144": "prog-own own-pick own-preview own-block own-workout", "S145": "prog-activate", "S146": "nav-cal-gym nav-plan-gym planned-gym",
 "S150": "strength-progress progress-strength", "S151": "pbs", "S152": "pbs-old pb-form pb-form-invalid", "S153": "goals", "S154": "goal goal-paused goal-archived", "S155": "goalform-kind goalform", "S156": "goal-delete-ask", "S157": "gym-recovery",
 "S160": "library", "S161": "custom custom-invalid", "S162": "ex-overview", "S163": "ex-howto", "S164": "ex-history ex-progress", "S165": "exclude-ask exclude-done", "S166": "routines", "S167": "routine mobility",
 "S170": "climb-home", "S171": "climb-live climb-live-empty", "S172": "climb-problem", "S173": "climb-review climb-saved", "S174": "climb-detail", "S175": "climb-all climb-history", "S176": "projects", "S177": "project", "S178": "project-form", "S179": "climb-plan", "S180": "gym-grades",
 "S190": "settings dark-settings large-settings", "S191": "set-training-new set-session", "S192": "set-health", "S193": "set-reminders", "S194": "set-look", "S195": "set-words set-training", "S196": "set-data", "S197": "restore-ask restore-done restore-ask-five restore-done-five restore-picker picker restored-home-five",
 "S198": "set-diag", "S199": "storage", "S200": "delete-ask deleted data-delete-ask data-delete-kept", "S201": "set-privacy", "S202": "widgets", "S203": "widget-setup widget-clear widget-agenda widget-saved", "S204": "widget-configure widget-pin-ask",
 "S147": "run-move-open run-move-same run-skipped gym-move-options gym-move-preview",
 "S148": "extra-ask",
 "S210": "widget-launcher",
 "S220": "health-rationale", "S221": "run-notification",
}
# RUN/JOB: picture names that do not show what they are named after.
INVALID = {
 "51936890193/walk-ios-c": "design ex-progress", "51936890193/walk-ios-a": "milestones health body",
 "51940010307/walk-android-other": "health widget-setup set-training",
 "51942294257/walk-ios-a": "health body milestones", "51942294257/walk-ios-b": "run-denied",
 "51942294257/walk-ios-c": "design goals gym-history gym-detail", "51942294257/walk-ios-d": "length-20 length-30 length-45 length-60 length-75", "51942294257/walk-ios-e": "years-month",
 "51945096031/walk-android-extra4": "widget-configure hx-live hx-review", "51945096031/walk-ios-f": "storage dream hx-live hx-review",
 "51945668528/walk-ios-i": "hx-review hx-live storage dream race-edit", "51945668528/walk-android-fix5": "race-edit", "51945668528/walk-ios-j": "run-denied years-month",
 "51948764204/walk-android-last6": "gym-detail log-after-restart", "51948764204/walk-ios-m": "gym-detail log-after-restart log-guard hx-review2",
}
NOTE = {}  # (screen, platform): what is still missing, added after review.
def main(root):
    find = collections.defaultdict(lambda: collections.defaultdict(list)); index = []
    owner = collections.defaultdict(list)
    for s, names in MAP.items():
        for n in names.split(): owner[n].append(s)
    for run in sorted(os.listdir(root)):
        for job in sorted(os.listdir(f"{root}/{run}")):
            p = "iphone" if "-ios-" in job else "android"; bad = INVALID.get(f"{run}/{job}", "").split()
            for f in sorted(x for x in os.listdir(f"{root}/{run}/{job}/shots") if x.endswith(".png") and not x.startswith("fail-")):
                stem = re.sub(r"-\d+$", "", f[:-4]); ids = owner.get(f[:-4]) or owner.get(stem) or []
                if stem in bad: continue
                index.append(dict(run=run, job=job, platform=p, picture=f, screens=" ".join(ids)))
                for s in ids: find[s][p].append(f"{run}/{job}/{f}")
    out = {s: {p: {"class": AUTO, "walks": sorted({x.rsplit("/", 1)[0] for x in v}), "states": [], "pictures": len(v), "remaining": NOTE.get((s, p), "")} for p, v in ps.items()} for s, ps in sorted(find.items())}
    json.dump(out, open(f"{D}/data/evidence-20i.json", "w"), indent=1)
    with open(f"{D}/data/screenshots-20i.csv", "w", newline="") as f:
        w = csv.DictWriter(f, index[0].keys(), lineterminator="\n"); w.writeheader(); w.writerows(index)
    print(len(index), "pictures;", {p: sum(p in v for v in out.values()) for p in ("android", "iphone")}, "screens")
    print("unmapped names:", sorted({re.sub(r"-\d+$", "", r["picture"][:-4]) for r in index if not r["screens"]}))
if __name__ == "__main__": main(sys.argv[1])
