"""Generates FEATURE_INVENTORY.md, FEATURE_SCORECARDS.md/.csv and feature-assessment.xlsx
for the post-0.26 interactive product review.

Inputs:
  docs/post-0.26-interactive-product-review/evidence/feature-inventory.tsv  (interactive status)
  SCORES below (auditor judgement from the interactive evidence; see AUDIT_METHODOLOGY.md)

Weights (section 32 of the audit brief): correctness 25, ease 20, reliability 15,
completeness 10, value 10, discoverability 10, visual 5, accessibility 5.
A dimension without evidence is N/A; the overall score is re-normalised over the scored
dimensions and the evidence coverage (share of weight actually scored) is reported next to it,
so unverified dimensions are never silently dropped.
Development-only: not packaged into the application.
"""
import csv
import os

ROOT = os.path.join(os.path.dirname(__file__), "..", "..")
OUT = os.path.join(ROOT, "docs", "post-0.26-interactive-product-review")
DIMS = ["Correctness", "Ease of use", "Reliability", "Completeness", "Value", "Discoverability", "Visual", "Accessibility"]
WEIGHTS = [25, 20, 15, 10, 10, 10, 5, 5]

# id: (scores per DIMS, None = N/A), competitive standing, benchmark, strongest point, main deduction
N = None
SCORES = {
    "F-025": ([88, 70, 86, 78, 85, 58, 80, 72], "Adequate", "Strava, Garmin manual entry", "Completes the planned run; correct pace", "Treadmill entry is below the fold on Live Coach, not in Run now"),
    "F-056": ([86, 66, 84, 78, 82, 70, 80, 70], "Competitive", "Hevy, Strong history edit", "Edits propagate to e1RM, volume and record log", "Two-level save; no in-place correction during live workouts"),
    "F-067": ([84, 74, 84, 70, 80, 72, 82, None], "Adequate", "Strong, Hevy records", "Record log with honest e1RM labelling", "Manual PB entry not exercised (partial evidence)"),
    "F-069": ([88, 76, 86, 80, 84, 66, 84, None], "Competitive", "Hevy exercise analytics", "Best set, e1RM, volume and record log per exercise", "Reached via the guide; no direct link from a saved workout"),
    "F-083": ([88, 80, 88, 82, 80, 70, 82, 72], "Competitive", "Crimpd, KAYA logbook", "Correct and Delete with confirmation", "No undo after delete"),
    "F-084": ([86, 76, 86, 62, 74, 52, 82, 72], "Behind established competitors", "KAYA, Crimpd, TopLogger", "Correct grade distribution and period stats", "No project tracking; not in Calendar; hard to find"),
    "F-001": ([90, 88, 92, 85, 85, 88, 85, 75], "Competitive", "All competitors", "Five stable tabs; state kept across tabs", "Bouldering has no top-level entry"),
    "F-003": ([85, 82, 90, 70, 80, 75, 82, 72], "Adequate", "Runna, Fitbod onboarding", "Plain-language review of every choice", "No climbing path; no feasibility warning before Create"),
    "F-010": ([78, 80, 88, 72, 82, 85, 84, 72], "Competitive", "Runna Today, Garmin Coach", "One clear next action with countdown", "Gym days missing from 7-day strip; interrupted sessions not surfaced"),
    "F-013": ([82, 72, 90, 78, 85, 80, 80, 72], "Competitive", "Runna plan view", "Honest race-readiness verdict with options", "Gym-day placeholders; week-by-week arrows only"),
    "F-014": ([90, 84, 90, 85, 85, 80, 84, 75], "Leading", "Runna, Garmin workout detail", "Preparation with transparent mileage accounting", "Identical mode durations for beginners"),
    "F-018": ([75, 80, 90, 65, 72, 85, 80, 75], "Adequate", "TrainingPeaks calendar", "Runs and strength in one list", "Bouldering absent; partial workout shown as Completed"),
    "F-019": ([92, 70, 92, 80, 90, 55, 80, 75], "Leading", "Runna readiness", "Explains why the plan cannot reach the goal and what to change", "Only visible on Plan, after creation"),
    "F-021": ([90, 82, 88, 82, 88, 85, 80, 72], "Competitive", "Strava, NRC recording", "Correct synthetic distance and pace, honest permission copy", "Stale permission message; seconds-only countdown; physical GPS unverified"),
    "F-022": ([94, 85, 92, 85, 85, 85, 82, 72], "Competitive", "Strava auto-pause", "Paused movement correctly excluded", "Screen lock not simulated"),
    "F-023": ([95, 72, 95, 88, 92, 55, 80, 72], "Leading", "Strava crash recovery", "Recovered portion kept with gaps and counts", "Not surfaced on Home"),
    "F-026": ([86, 60, 90, 88, 75, 70, 76, 70], "Adequate", "Strava, Garmin activity", "Accurate route with pause gaps; Dream Route progress", "About 20 screens of text; elapsed pace headline"),
    "F-027": ([40, 30, 90, 30, 60, 30, N, N], "Significant feature gap", "Strava, Garmin, NRC", "Duplicate copies can be removed", "Recorded runs cannot be deleted or corrected"),
    "F-033": ([90, 82, 90, 85, 85, 82, 85, 75], "Leading", "Runna warm-ups, NRC", "Workout-specific, honest accounting, linked guides", "Beginner modes look identical"),
    "F-036": ([86, 80, 90, 78, 80, 80, 80, 75], "Competitive", "Strava training log", "Combined list with clear cards", "Elapsed pace in headline"),
    "F-038": ([88, 80, 90, 78, 82, 80, 84, 72], "Competitive", "Garmin, Strava trends", "Honest 'no earlier period' comparison", "Limited with little history"),
    "F-039": ([92, 85, 92, 80, 80, 75, 90, 70], "Leading", "Unique to Race Day Dreams", "Offline virtual city routes with landmarks", "Hidden at the bottom of a long run detail"),
    "F-050": ([78, 80, 88, 80, 82, 80, 82, 72], "Competitive", "Hevy, Strong home", "History, volume and programme in one hub", "Working-set count inconsistency; unfinished workouts not shown"),
    "F-051": ([60, 82, 85, 70, 78, 85, 82, 72], "Behind established competitors", "Fitbod generator", "Fast, transparent designer with 20 equipment chips", "Durations overstated; Q-Rope ignored; narrow alternatives"),
    "F-052": ([82, 72, 90, 80, 82, 75, 80, 72], "Adequate", "Fitbod, StrengthLog programmes", "Six-week block with clear sessions", "Preview below the fold"),
    "F-054": ([55, 60, 85, 50, 60, 70, 75, 72], "Behind established competitors", "TrainingPeaks scheduled workouts", "Gym days appear in Plan", "Placeholder opens a blank log with Back Squat"),
    "F-055": ([88, 84, 92, 85, 90, 85, 82, 70], "Competitive", "Hevy, Strong logging", "5 actions first set, 2 per repeat, drop set +1", "Silent invalid input; no auto-advance"),
    "F-057": ([96, 80, 96, 90, 92, 70, 78, 72], "Leading", "Hevy, Strong", "Survived back-out and power loss with all sets", "Not surfaced on Strength dashboard"),
    "F-058": ([85, 70, 90, 85, 82, 55, 82, 72], "Adequate", "Hevy, Strong exercise lists", "Aliases (RDL, rower) work", "Four steps deep; no typo tolerance; keyboard covers results"),
    "F-059": ([92, 82, 95, 92, 92, 72, 92, 75], "Leading", "Fitbod, Hevy guides", "Consistent illustrations, sequenced steps, muscle maps", "Art hidden behind the second tab"),
    "F-060": ([60, 80, 85, 55, 70, 80, 80, 72], "Behind established competitors", "Fitbod swap", "Honest explanation of transfer", "Empty or single alternatives"),
    "F-061": ([62, 78, 88, 80, 80, 80, 78, 70], "Adequate", "Fitbod equipment profiles", "Broad equipment list incl. Q-Rope and rower", "Selected specialist equipment not used"),
    "F-062": ([86, 85, 92, 88, 85, 82, 82, 72], "Competitive", "Hevy set types", "Labelled drop sets", "Drop set counted as working set on one screen only"),
    "F-063": ([20, N, 30, 20, 40, 40, N, N], "Significant feature gap", "Runna (running) / none in strength apps", "Engine exists and running side works", "Never rendered in 3/3 strength workouts"),
    "F-065": ([90, 82, 94, 85, 85, 82, 82, 72], "Competitive", "Hevy, Strong", "Safe partial save with retained prescription", "Done returns to the preview"),
    "F-066": ([75, 80, 90, 78, 80, 80, 80, 72], "Competitive", "Strong history", "Volume and sets per exercise", "Working-set count disagrees with summary"),
    "F-068": ([86, 78, 90, 82, 85, 78, 84, 72], "Competitive", "Hevy, StrengthLog analytics", "Reporting periods and honest comparisons", "Thin with short history"),
    "F-073": ([88, 85, 90, 75, 82, 80, 86, 72], "Competitive", "NRC/Hevy mobility", "Guided step player with illustrations", "'Runner mobility' after a gym session"),
    "F-080": ([86, 75, 90, 70, 75, 40, 82, 72], "Adequate", "KAYA, Vertical-Life", "Clear summary and distribution", "Three scrolls and a tap deep"),
    "F-081": ([88, 85, 92, 72, 80, 70, 84, 72], "Competitive", "KAYA logbook, Crimpd", "3-tap problem logging, grade toggle", "Default Sent at one attempt"),
    "F-082": ([92, 85, 92, 78, 80, 80, 82, 72], "Competitive", "KAYA", "Clear review and confirmation", "No gym/wall linking"),
    "F-085": ([90, 85, 92, 75, 78, 80, 82, 72], "Competitive", "Vertical-Life grades", "V-scale and Font", "No gym-specific colour grades"),
    "F-090": ([88, 82, 90, 85, 88, 85, 86, 72], "Competitive", "Garmin Connect, Strava", "All three disciplines with periods", "—"),
    "F-100": ([90, 82, 92, 85, 82, 80, 84, 75], "Competitive", "All competitors", "Grouped, explained settings", "Complete backup not here"),
    "F-101": ([90, 68, 92, 78, 90, 55, 78, 72], "Leading", "Strong CSV, Hevy export", "Validated replace with clear warning; offline file", "Complete backup hidden; no lasting restore confirmation"),
    "F-120": ([92, 85, 92, 85, 85, 85, 82, 75], "Competitive", "Strava permission onboarding", "Honest battery-optimisation explanation", "—"),
    "F-121": ([88, 65, 92, 80, 80, 55, 78, 70], "Adequate", "Strava, NRC", "Treadmill alternative offered", "Denial message below the fold"),
    "F-122": ([62, 85, 88, 78, 80, 85, 82, 72], "Behind established competitors", "Fitbod generator", "Transparent choices", "See F-051"),
    "F-124": ([95, 82, 95, 88, 90, 72, 72, 72], "Leading", "Hevy resume", "One-tap continue or discard", "Error colour for a reassuring message"),
    "F-125": ([95, 70, 95, 85, 88, 45, 80, 72], "Competitive", "KAYA", "Draft intact after process kill", "Only visible on the Bouldering screen"),
    "F-126": ([96, 72, 95, 90, 92, 55, 80, 72], "Leading", "Strava", "Clear counts and choice", "Only shown after opening Live Coach"),
    "F-128": ([92, 80, 92, 85, 90, 60, 80, 75], "Leading", "Runna", "Five concrete options", "Hidden behind Plan"),
    "F-129": ([90, 72, 95, 90, 88, 60, 90, 75], "Competitive", "Fitbod exercise detail", "History and Progress per exercise", "Overview has no art"),
}

STANDINGS = ["Leading", "Competitive", "Adequate", "Behind established competitors", "Significant feature gap", "Insufficient comparative evidence"]


def weighted(scores):
    pairs = [(s, w) for s, w in zip(scores, WEIGHTS) if s is not None]
    total_w = sum(w for _, w in pairs)
    return round(sum(s * w for s, w in pairs) / total_w), total_w


def band(v):
    return ("Excellent" if v >= 90 else "Very good" if v >= 80 else "Good" if v >= 70 else
            "Adequate" if v >= 60 else "Weak" if v >= 40 else "Poor")


def load_inventory():
    with open(os.path.join(OUT, "evidence", "feature-inventory.tsv")) as f:
        return [r for r in csv.reader(f, delimiter="\t") if r and not r[0].startswith("#")]


def main():
    inv = load_inventory()
    names = {r[0]: r for r in inv}
    rows = []
    for fid, (sc, standing, bench, good, bad) in SCORES.items():
        assert standing in STANDINGS, standing
        v, cov = weighted(sc)
        rows.append([fid, names[fid][1], names[fid][2], *["N/A" if s is None else s for s in sc], v, band(v), f"{cov}%",
                     standing, bench, good, bad, names[fid][4]])
    head = ["ID", "Feature", "Discipline", *DIMS, "Overall", "Band", "Evidence coverage", "Competitive standing",
            "Benchmark", "Strongest point", "Main deduction", "Interactive status"]
    with open(os.path.join(OUT, "FEATURE_SCORECARDS.csv"), "w", newline="") as f:
        csv.writer(f).writerows([head] + rows)

    # Inventory
    status_counts = {}
    for r in inv:
        status_counts[r[4]] = status_counts.get(r[4], 0) + 1
    L = ["# Feature and screen inventory — interactive review", "",
         "Starts from the previous audit's 89 features (F-001…F-114) and adds 11 features found only by "
         "navigating the published app (F-120…F-130). Every feature has an interactive status; "
         "*Prior evidence* means the previous audit's CI or domain evidence still stands but nothing new was executed here. "
         "The machine-readable source is `evidence/feature-inventory.tsv`; `feature-assessment.xlsx` combines it with the scores.", "",
         "| Interactive status | Features |", "|---|---|"]
    for k in sorted(status_counts):
        L.append(f"| {k} | {status_counts[k]} |")
    L += [f"| **Total** | **{len(inv)}** |", "",
          "| ID | Feature | Discipline | What was done | Interactive status | Result | Screenshots | Findings |",
          "|---|---|---|---|---|---|---|---|"]
    for r in inv:
        L.append("| " + " | ".join(r) + " |")
    open(os.path.join(OUT, "FEATURE_INVENTORY.md"), "w").write("\n".join(L) + "\n")

    # Scorecards markdown
    L = ["# Feature scorecards", "",
         "Scores apply the rubric in AUDIT_METHODOLOGY.md: 90–100 Excellent, 80–89 Very good, 70–79 Good, "
         "60–69 Adequate, 40–59 Weak, 0–39 Poor. Weights: " +
         ", ".join(f"{d} {w}%" for d, w in zip(DIMS, WEIGHTS)) + ".", "",
         "**N/A** means there was no evidence for that dimension (for example, accessibility values without a "
         "screen reader are a proxy from the accessibility tree; see UI review). The overall is re-normalised over the "
         "scored dimensions and the *coverage* column shows how much of the weight was actually scored.", "",
         f"{len(rows)} features are scored. Features with only prior or no evidence are not scored; they are listed "
         "at the end so that they are not mistaken for passing.", "",
         "Competitive standing compares workflow and capability against the named benchmark from desk research "
         "(COMPETITIVE_MARKET_REVIEW.md); no competitor app was used hands-on.", "",
         "| ID | Feature | " + " | ".join(DIMS) + " | Overall | Coverage | Standing |",
         "|---|---|" + "---|" * len(DIMS) + "---|---|---|"]
    for r in sorted(rows, key=lambda r: -r[11]):
        L.append(f"| {r[0]} | {r[1]} | " + " | ".join(str(x) for x in r[3:11]) + f" | **{r[11]}** {r[12]} | {r[13]} | {r[14]} |")
    L += ["", "## Notes per feature", ""]
    for r in rows:
        L.append(f"- **{r[0]} {r[1]}** — strongest: {r[16]}. Deduction: {r[17]}. Benchmark: {r[15]}.")
    unscored = [r for r in inv if r[0] not in SCORES]
    L += ["", "## Not scored (insufficient interactive evidence)", "", "| ID | Feature | Status | Reason |", "|---|---|---|---|"]
    for r in unscored:
        L.append(f"| {r[0]} | {r[1]} | {r[4]} | {r[3]} |")
    open(os.path.join(OUT, "FEATURE_SCORECARDS.md"), "w").write("\n".join(L) + "\n")

    # XLSX
    try:
        from openpyxl import Workbook
        from openpyxl.styles import Font, PatternFill
        wb = Workbook()
        ws = wb.active
        ws.title = "Scorecards"
        ws.append(head)
        for r in rows:
            ws.append(r)
        ws2 = wb.create_sheet("Inventory")
        ws2.append(["ID", "Feature", "Discipline", "What was done", "Interactive status", "Result", "Screenshots", "Findings"])
        for r in inv:
            ws2.append(r)
        for sheet in (ws, ws2):
            for c in sheet[1]:
                c.font = Font(bold=True, color="FFFFFF")
                c.fill = PatternFill("solid", fgColor="4B3A8C")
            sheet.freeze_panes = "C2"
            for col in sheet.columns:
                width = min(60, max(len(str(c.value or "")) for c in col) + 2)
                sheet.column_dimensions[col[0].column_letter].width = width
        wb.save(os.path.join(OUT, "feature-assessment.xlsx"))
    except ImportError:
        pass


if __name__ == "__main__":
    main()
