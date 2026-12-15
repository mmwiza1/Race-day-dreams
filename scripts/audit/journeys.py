"""Development-only generator for the nine interactive user-journey assessments.

Writes docs/post-0.26-interactive-product-review/user-journeys/*.md. All journey steps were
executed by hand-driven UI interaction on the API 28 emulator running the published
0.26.0-test1 APK (see EMULATOR_ENVIRONMENT.md). Nothing here ships in the application.
"""

import os

OUT = os.path.join(os.path.dirname(__file__), "..", "..", "docs",
                   "post-0.26-interactive-product-review", "user-journeys")

# Dimension weights (percent). Coaching suitability is N/A for the bouldering journeys,
# because the app offers no climbing coaching; its weight is then spread proportionally.
DIMS = [
    ("Task completion", 20), ("Discoverability", 10), ("Ease of use", 15),
    ("Functional correctness", 20), ("Coaching suitability", 10),
    ("Analytical usefulness", 10), ("Reliability", 10), ("Error recovery", 5),
]

DATA_NOTE = (
    "**Data origin.** Every record in this journey was entered through the application UI on the "
    "emulator on a single calendar day (emulator date Tuesday 15 December 2026), except where "
    "a step changes a session date through the app's own date control. The profiles are "
    "synthetic. This journey is **not** months of real use: multi-week behaviour (progression, "
    "missed weeks, long-term trends) is assessed from the plan the app generated and from the "
    "first technical audit's simulations (PR #72), and is labelled as such.")


def score(vals):
    total, weight = 0.0, 0
    for (name, w), v in zip(DIMS, vals):
        if v is None:
            continue
        total += v * w
        weight += w
    return round(total / weight)


J = {}

J["R1_BEGINNER_RUNNER"] = dict(
    title="R1 — Beginner runner (first 5K)", prev=80,
    profile="New user, no running history, wants a first 5K; two short runs a week; no gym.",
    profile_state="Fresh install state (app data cleared with `pm clear` before the journey).",
    steps=[
        ("First launch", "'Make today yours' offers four paths; chose Train for a race", "e4-r1-01-first-launch, e4-r1-02-goal"),
        ("Baseline", "Health Connect unavailable on the emulator, so 'Fill gaps or correct this baseline' was used: 4 km/week, 2 runs/week, longest 2 km. A mistyped value produced 'Check the number of runs per week' (good validation)", "e4-r1-03 to e4-r1-09"),
        ("Leave and return", "System Back on the baseline step closed the app; relaunch restarted onboarding and the entries were lost; baseline number fields open a text keyboard (UX26-034)", "e4-r1-10-relaunch, e4-r1-11-a"),
        ("Re-enter baseline", "Saved; values show as 'manual', confidence Low", "e4-r1-12-filled, e4-r1-13-saved"),
        ("Programme wizard", "5K preselected; runs per week defaulted to 3 although the baseline said 2; Tue/Thu/Sat; no gym days; review and create", "e4-r1-14 to e4-r1-17b"),
        ("Home", "'Today's run: Easy run 15 min · Light'; '3 runs planned'", "e4-r1-18-home"),
        ("Workout details", "Run/walk 5 + 5 + 5 min, 'Before you run' preparation available", "e4-r1-19 to e4-r1-21"),
        ("Start → GPS permission", "Location permission denied; the explanation appears below the fold (UX26-009)", "e4-r1-22 to e4-r1-27"),
        ("Treadmill fallback", "'Log an indoor treadmill run' is on the Live Coach screen below 'Recording and privacy' (not in Run now). Form states 'Saving will complete the selected planned workout'. Distance keypad numeric; 'Done' on the distance keypad closes the keyboard rather than moving to Duration", "e4-r1-28 to e4-r1-32"),
        ("Save", "Run detail: 1.8 km, 0:15:30, 8:37 /km (correct), 'Source: Manual entry'", "e4-r1-33-treadmill-saved"),
        ("Home / Progress", "Home shows 'DONE TODAY · Easy run'; Progress 4 weeks: 1.8 km, 1 run", "e4-r1-34-home-after, e4-r1-35-progress"),
    ],
    taps="Onboarding to first programme: about 30 taps plus 3 numeric entries once the baseline is filled. Treadmill run from Home: 7 taps and 2 entries.",
    findings=["UX26-034 (onboarding progress lost; text keyboard)", "UX26-009 (permission message below fold)", "UX26-003 (feasibility verdict only after creation)", "UX26-019 (performance wording to a new user)", "PA26-016 (backup discoverability, unchanged)"],
    strengths=["Honest run/walk structure for a beginner and an honest readiness message", "Input validation on the baseline", "Treadmill logging completes the planned session and computes pace correctly", "Home and Progress update immediately"],
    scores=[88, 66, 74, 86, 80, 80, 78, 62],
    diff="Slightly lower than the synthetic score (80): the interactive run surfaced the lost onboarding progress, the 3-runs default contradicting the baseline, and the treadmill option sitting below the fold. Production behaviour did not change between audits.",
)

J["R2_HYBRID_RUNNER"] = dict(
    title="R2 — Hybrid runner (running + strength)", prev=62,
    profile="Intermediate runner with a half-marathon goal and two gym days.",
    profile_state="Hybrid profile built through onboarding and programme creation in E2 (same emulator).",
    steps=[
        ("Home", "'Log and adjust' card with Run now and 'Not feeling 100%?'", "e4-r2-01-home-log"),
        ("Run now", "Choices are Free run / planned options; no treadmill or manual option here", "e4-r2-02-runnow"),
        ("Accidental Free run", "One tap starts GPS recording", "e4-r2-03-freerun"),
        ("Finish", "Dialog offers only 'Save recorded run' or 'Keep recording'; no discard (UX26-030)", "e4-r2-04-finish-dialog, e4-r2-05-controls"),
        ("Saved 0.0 km run", "Permanent 0.0 km, 2:39 run; Progress 'Running this week: 2 runs'; Home 'Last run 0.0 km'; cannot be deleted (UX26-002)", "e4-r2-06 to e4-r2-08"),
        ("Not feeling 100%?", "Opens last week's coaching review ('Week of 7 December', 0.0 km, 0 of 0) with only Keep original plan / Report a training break (UX26-031)", "e4-r2-09-not-feeling, e4-r2-10-review-bottom"),
    ],
    taps="Accidental run to permanent record: 3 taps. No path back.",
    findings=["UX26-030 (no discard)", "UX26-002 (no delete or correction)", "UX26-031 (fatigue entry misrouted)", "UX26-004 (onboarding gym-day placeholders)", "PA26-008 (bouldering absent from Calendar)"],
    strengths=["Running and strength programmes coexist without overwriting each other", "Hybrid load guidance appears on Home"],
    scores=[72, 64, 66, 62, 62, 66, 72, 36],
    diff="Close to the previous synthetic score (62). Interaction confirmed that error recovery is the weakest dimension for hybrid users: an accidental recording becomes permanent training data.",
)

J["R3_MARATHON_RUNNER"] = dict(
    title="R3 — Marathon runner (goal change)", prev=72,
    profile="Runner on the hybrid profile who changes goal from a half marathon to a marathon.",
    profile_state="Hybrid profile from R2.",
    steps=[
        ("Plan", "Long run card '15 min · Warm-up 5 min · Cool-down 6 min'; the detail shows warm-up 5 + run/walk 5 + cool-down 5 (6 vs 5 min mismatch)", "e4-r3-01 to e4-r3-06"),
        ("Phases", "Programme details include 'Peak 1–3 April' (a three-day peak)", "e4-r3-07-programme-details, e4-r3-08-details-open"),
        ("Edit goal", "Plan → Programme details → 'Edit goal and routine' (also 'Rebuild remaining programme…')", "e4-r3-09-edit-goal-entry, e4-r3-10-edit-goal"),
        ("Name mismatch", "Choosing Marathon while the race is named 'Spring Half' triggers a clear warning, repeated on review", "e4-r3-11-name-mismatch"),
        ("Review and create", "No feasibility verdict before 'Create my programme' (UX26-003)", "e4-r3-12 to e4-r3-14"),
        ("After creation", "Plan: 'Your plan can't prepare you to run a Marathon by race day … run/walk of up to 36 minutes'", "e4-r3-15-after-create, e4-r3-16-marathon-plan"),
        ("Strength preserved", "Strength programme untouched (next Full body 1 on 23 December)", "e4-r3-17-strength-after"),
    ],
    taps="Goal change: 4 wizard steps, about 12 taps.",
    findings=["UX26-003 (verdict after creation)", "PA26-026 (race-specific phase loss, source evidence)", "PA26-007 (single race goal)", "Long run 15 min labelled 'Long run' and 6/5 min cool-down mismatch recorded under UX26-016's area as an observation"],
    strengths=["Goal-name mismatch warning", "Honest infeasibility message", "Goal change preserves the strength programme"],
    scores=[80, 70, 70, 72, 64, 74, 80, 70],
    diff="Essentially unchanged from 72. Interaction confirmed the honest verdict but also that it appears only after the plan is rebuilt.",
)

J["S1_HOME_BEGINNER"] = dict(
    title="S1 — Home beginner (dumbbells)", prev=66,
    profile="Beginner with bodyweight and a pair of dumbbells, 30 minutes, general fitness.",
    profile_state="Fresh profile from R1 (no strength programme).",
    steps=[
        ("Strength", "Clear empty state: Gym now, Log workout, Gym programme, 'Create programme'", "e4-s1-01-strength-fresh"),
        ("Gym Now", "'Train your way' hub; Design a workout for me", "e4-s1-02-gymnow"),
        ("Design", "30 min preselected; equipment chips (Bodyweight + Dumbbells); Full body; General fitness; Beginner; 'Review suggested workout' (three screens of options)", "e4-s1-03 to e4-s1-06"),
        ("Suggestion", "Goblet Squat, Dumbbell Floor Press (no bench, correct), Standing Single-Arm Staggered-Stance Dumbbell Row, Plank; 2 × 6–10; 'about 30 min'", "e4-s1-07, e4-s1-08"),
        ("Replace", "Row: 'No compatible alternative fits the chosen equipment and target' although other dumbbell rows exist (PA26-028 reproduced)", "e4-s1-09-replace"),
        ("Start", "Live workout; target shows 'RPE 5–8/10' to a beginner; no Preparation section (UX26-001, fifth occurrence)", "e4-s1-10-started, e4-s1-11-warmup, e4-s1-15-optional-warmup"),
        ("Log set", "10 × 8 in 4 inputs; saved row reads '10 each' for a one-dumbbell exercise (UX26-033); analytics use 10 kg (volume 80 kg)", "e4-s1-12, e4-s1-13"),
        ("Finish early", "Clear 'Finish this workout early?' dialog; summary 'Best 10 kg each × 8 reps', optional mobility routine", "e4-s1-16-finish, e4-s1-17-saved"),
        ("Done", "Returns to the finished workout's preview; three Back taps to Strength (UX26-014)", "e4-b1-01 to e4-b1-04"),
    ],
    taps="Strength → first saved set: 13 taps and 2 entries (including 7 option taps on the design screen).",
    findings=["UX26-001 (no strength preparation)", "PA26-028 (no alternatives)", "UX26-033 ('each' on single-implement exercises)", "UX26-014 (Done returns to preview)", "PA26-001/002 (duration wording)"],
    strengths=["Equipment-aware selection (floor press when no bench)", "Balanced squat/push/pull/core session", "Clear early-finish dialog and saved summary", "Correct single-implement volume"],
    scores=[84, 74, 72, 68, 62, 80, 76, 68],
    diff="Higher than 66 because interaction showed a coherent, equipment-correct first session; deductions remain for missing preparation and alternatives.",
)

J["S2_INTERMEDIATE_GYM"] = dict(
    title="S2 — Intermediate gym user (programme workout)", prev=84,
    profile="Intermediate lifter with a gym programme (barbell, rack, bench).",
    profile_state="Hybrid profile with a strength programme created in E2.",
    steps=[
        ("Planned workout", "Gym Now → Start planned workout → Full body 2 (started early, with a confirmation dialog)", "e4-s2-01 to e4-s2-05"),
        ("Live workout", "No Preparation section (UX26-001)", "e4-s2-06, e4-s2-07"),
        ("Set 1", "5 inputs: kg field, digits, reps, digit, check", "e4-s2-08, e4-s2-09"),
        ("Sets 2–3", "2 taps each with the 'Repeat · 60 × 5' chip", "e4-s2-10 to e4-s2-13"),
        ("After target", "No auto-advance; a 4th empty row appears (UX26-015); rest timer is manual", "e4-s2-13-set3-done"),
        ("Correct a set", "Tapping a saved set does nothing (UX26-032)", "e4-s2-14-edit-set"),
        ("Finish", "'Finish this workout early?' then 'Workout saved': 1 exercise, 3 sets, 0:07:01, 'Best 60 kg total × 5 reps'", "e4-s2-15 to e4-s2-17"),
    ],
    taps="Three sets of one exercise: 9 taps/entries. A five-exercise session at this rate is about 45 inputs plus exercise changes.",
    findings=["UX26-001", "UX26-032 (no live correction)", "UX26-015 (no auto-advance)", "UX26-012 (set count mismatch)"],
    strengths=["Repeat chip makes repeated sets fast", "Clear early-finish and summary", "'You can edit this workout later from your history'"],
    scores=[86, 76, 74, 72, 66, 82, 82, 60],
    diff="Lower than 84: the synthetic journey could not see that saved sets are uncorrectable mid-workout or that preparation never renders.",
)

J["S3_ADVANCED_LIFTER"] = dict(
    title="S3 — Advanced lifter (history correction and analytics)", prev=78,
    profile="Experienced lifter correcting a logged set and checking exercise analytics.",
    profile_state="Hybrid profile with the S2 workout.",
    steps=[
        ("Recent workouts", "Strength → Recent workouts → session detail → 'Edit strength workout'", "e4-s3-01 to e4-s3-06"),
        ("Set menu", "⋮ offers only 'Remove set N'; tapping a value makes it editable", "e4-s3-07, e4-s3-08"),
        ("Edit", "Set 2: 60 → 62.5; 'Save exercise' then 'Finish workout' (two-level save)", "e4-s3-09 to e4-s3-13"),
        ("Propagation", "Exercise analytics: best set 62.5 × 5, e1RM ~72.9 kg 'Estimate, not a lift', volume 912 kg; record log 6 entries", "e4-s3-14 to e4-s3-17"),
        ("Dashboard", "4-week tiles: Workouts 3, Working sets 9 'Plus 1 drop stage', Volume 2,010 kg, New PBs 0", "e4-s3-02-strength-4wk"),
        ("Inconsistency", "Strength card reads 'Full body 2 · 21 December · Upper body'", "e4-s3-18-where"),
    ],
    taps="Correct one historical set: 8 taps and 1 entry.",
    findings=["UX26-032 (correction only after finishing)", "UX26-012", "Manual PB entry not exercised (partially verified)"],
    strengths=["Edits propagate to e1RM, volume, record log and dashboard", "Honest e1RM labelling", "Drop stages counted separately"],
    scores=[82, 70, 68, 86, 66, 86, 82, 78],
    diff="Close to 78; interaction confirmed analytics correctness after edits.",
)

J["B1_BEGINNER_BOULDERER"] = dict(
    title="B1 — Beginner boulderer (first session)", prev=70,
    profile="First-time climber, one session a week, unfamiliar with grades.",
    profile_state="Fresh profile from R1/S1.",
    steps=[
        ("Find bouldering", "No entry on Home, Plan or the Strength header; found under Strength → More detail → Train → Bouldering after about five screen heights (PA26-009)", "e4-b1-05 to e4-b1-11"),
        ("Empty state", "'Log grades, attempts and sends'; no explanation of grades or 'send' for a beginner", "e4-b1-12-bouldering-empty"),
        ("Live session", "Clear counters and 'Add problem'", "e4-b1-13-live"),
        ("Add problem", "Ungraded default, V-scale and Fontainebleau; Attempts stepper; Flash/Sent/Not sent; Flash disabled above 1 attempt with 'A flash is a send on the first attempt'", "e4-b1-14, e4-b1-16-v0-notsent"),
        ("Problems", "VB 1 attempt Sent → Flashes 0 (UX26-025); V0 3 attempts Not sent", "e4-b1-15-after-vb"),
        ("Finish and review", "Editable date/time, location, notes; 'Save session'", "e4-b1-17, e4-b1-18"),
        ("Saved", "Attempts 4, Sends 1, Flashes 0; 'Correct session'", "e4-b1-19-saved"),
    ],
    taps="From Strength to first saved problem: 6 scrolls/taps to find, then 4 taps per problem.",
    findings=["PA26-009 (discoverability)", "UX26-025 (flash default)", "PA26-008 (Calendar omits bouldering)", "Feature gap: no colour-circuit grades"],
    strengths=["Fast, clear live logging", "Ungraded default suits beginners", "In-context flash definition", "Correct session and delete available"],
    scores=[86, 46, 80, 80, None, 70, 82, 76],
    diff="Similar to 70: logging is easy, but discovery is the dominant weakness for a first-time climber.",
)

J["B2_RECREATIONAL_BOULDERER"] = dict(
    title="B2 — Recreational boulderer (past sessions with strength)", prev=68,
    profile="Climbs two or three times a week, plus two strength sessions.",
    profile_state="Hybrid profile (strength programme present).",
    steps=[
        ("Bouldering home", "Recent sessions and 'Your climbing' periods", "e4-b2-01-bouldering-home"),
        ("Log a past session", "Defaults to today, 1 h 0 min; V5 (6 attempts, Not sent) and V4 (2 attempts, Sent)", "e4-b3-01 to e4-b3-04"),
        ("Date", "'‹ Earlier day' ×3 to 12 December; saved", "e4-b3-05 to e4-b3-07"),
        ("Stats", "2 sessions, 1 h 5 min, 5 problems, 17 attempts, 3 sends, highest send V4, grade distribution correct", "e4-b3-09-climbing-stats"),
        ("Cross-discipline", "Calendar does not show bouldering; strength recovery guidance does not reference climbing (PA26-008)", "e2 evidence; e4-r3-17-strength-after"),
    ],
    taps="Past session with two problems: about 16 taps.",
    findings=["PA26-008 (not in Calendar or recovery)", "Persistent 'Bouldering session saved.' banner when the session is reopened (minor)"],
    strengths=["Correct aggregation and grade distribution", "Date control without a calendar picker is quick for recent days"],
    scores=[84, 56, 76, 84, 50, 72, 82, 80],
    diff="Slightly above 68: logging and statistics work correctly; integration with the rest of the app remains the gap.",
)

J["B3_ADVANCED_BOULDERER"] = dict(
    title="B3 — Experienced performance climber (projects, corrections)", prev=62,
    profile="Climbs three or four times a week; project-focused; corrects and deletes sessions.",
    profile_state="Hybrid profile with B2 sessions.",
    steps=[
        ("Project", "V5 logged as Not sent with 6 attempts; there is no project concept linking attempts across sessions", "e4-b3-03-v5-project"),
        ("Correct", "'Correct session' edits problems and details", "e4-b3-08-correct"),
        ("Delete", "Confirmation 'removes the session and its problems from this device'; stats update; 'Session deleted.'; no undo", "e4-b3-10, e4-b3-11"),
    ],
    taps="Delete a session: 3 taps.",
    findings=["Feature gap: cross-session project tracking", "PA26-008", "No undo after delete (acceptable with confirmation)"],
    strengths=["Correction and deletion are both available (unlike runs)", "Grade statistics stay correct after deletion"],
    scores=[66, 56, 72, 84, None, 56, 82, 74],
    diff="Above 62 because correction and delete work well; the specialist gap (projects, board training) remains.",
)


def write():
    os.makedirs(OUT, exist_ok=True)
    rows = []
    for key, j in J.items():
        total = score(j["scores"])
        rows.append((key, j["title"], j["prev"], total))
        lines = [f"# {j['title']}", "", "Interactive journey on the published 0.26.0-test1 APK, Android API 28 emulator.", "",
                 f"**Profile.** {j['profile']}", "", f"**Starting state.** {j['profile_state']}", "", DATA_NOTE, "",
                 "## Steps executed", "", "| # | Step | What happened | Screenshots (screens/) |", "|---|---|---|---|"]
        for i, (a, b, c) in enumerate(j["steps"], 1):
            lines.append(f"| {i} | {a} | {b} | {c} |")
        lines += ["", f"**Interaction cost.** {j['taps']} Tap counts are from the emulator run; emulator automation speed is not human task time.", "",
                  "## Findings encountered", ""] + [f"- {f}" for f in j["findings"]] + ["", "## What worked well", ""] + [f"- {s}" for s in j["strengths"]]
        lines += ["", "## Scores", "", "| Dimension | Weight | Score |", "|---|---|---|"]
        for (name, w), v in zip(DIMS, j["scores"]):
            lines.append(f"| {name} | {w}% | {'N/A — no climbing coaching exists to assess' if v is None else v} |")
        lines += [f"| **Weighted total** | | **{total}** |", "", f"Previous (synthetic, PR #72): **{j['prev']}**. {j['diff']}", ""]
        with open(os.path.join(OUT, key + ".md"), "w") as f:
            f.write("\n".join(lines))
    comp = ["# Journey comparison", "",
            "Weights: " + ", ".join(f"{n} {w}%" for n, w in DIMS) + ". Where a dimension is N/A its weight is spread proportionally across the others.", "",
            "Score changes reflect a different audit method (interactive UI versus synthetic domain simulation), **not** a change in production behaviour: the same 0.26.0-test1 build was assessed both times.", "",
            "| Journey | Previous (synthetic) | Interactive | Change |", "|---|---|---|---|"]
    for key, title, prev, total in rows:
        comp.append(f"| [{title}]({key}.md) | {prev} | {total} | {total - prev:+d} |")
    mean_prev = round(sum(r[2] for r in rows) / len(rows), 1)
    mean_new = round(sum(r[3] for r in rows) / len(rows), 1)
    comp += [f"| **Mean** | **{mean_prev}** | **{mean_new}** | **{mean_new - mean_prev:+.1f}** |", "",
             "## Cross-journey themes", "",
             "- **Error recovery is the weakest dimension** in running (UX26-030, UX26-002) and live strength logging (UX26-032); bouldering, which has Correct and Delete, scores best on it.",
             "- **Strength preparation never rendered** in any of the five strength workouts started (UX26-001).",
             "- **Discoverability** limits bouldering (PA26-009) and secondary running entry points (treadmill log, permission message).",
             "- **Correctness of recorded data and analytics was good** in every journey: pace, volume, e1RM, grade statistics and edits all propagated correctly.", ""]
    with open(os.path.join(OUT, "JOURNEY_COMPARISON.md"), "w") as f:
        f.write("\n".join(comp))
    for r in rows:
        print(r)


if __name__ == "__main__":
    write()
