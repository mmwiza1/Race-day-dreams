"""Generates SCREEN_SCORECARDS.md (development-only). Scores: visual, hierarchy, navigation,
usability, accessibility (accessibility-tree proxy; no screen reader) -> overall = mean."""
import os
OUT = os.path.join(os.path.dirname(__file__), "..", "..", "docs", "post-0.26-interactive-product-review", "SCREEN_SCORECARDS.md")
S = [
# name, purpose, vis, hier, nav, use, a11y, good, bad, improve, shots
("Starting path (onboarding 1)", "Choose running, strength or both", 86, 86, 85, 82, 80, "Four clear cards; privacy statement", "No climbing path", "Add a climbing option (PA26-009)", "e1-hyb-01"),
("Onboarding baseline step", "Explain the starting level", 80, 70, 85, 74, 80, "Labels heuristics honestly", "'Performance-focused' heading for a new runner", "Reword the heading (UX26-019)", "e1-hyb-02"),
("Onboarding review", "Confirm choices", 86, 88, 86, 84, 80, "Plain-language summary", "No feasibility warning before Create", "Show the readiness verdict here (UX26-003)", "e1-hyb-09"),
("Home (Today)", "Next action", 88, 88, 86, 82, 82, "One clear next action, countdown, shortcuts", "Gym days missing from 7-day strip; interrupted sessions hidden", "UX26-004/005", "e1-hyb-10..14, e3-dark-home"),
("Plan", "Programme overview and readiness", 84, 84, 74, 76, 80, "Honest verdict card with options", "Week-by-week arrows only; placeholders for gym days", "Week picker; real strength content (UX26-004)", "e2-plan-01..05"),
("Plan 'Why and your options'", "Explain infeasibility", 84, 90, 84, 86, 80, "Five concrete options", "Only reachable from Plan", "Link from Home", "e2-plan-02"),
("Planned run detail", "Session, preparation, start", 86, 86, 84, 84, 80, "Collapsed preparation, clear Start", "—", "Keep as is", "e2-run-01"),
("Running preparation sheet", "Quick/Standard/Extended/Skip", 88, 86, 86, 80, 80, "Linked guides, transparent accounting", "Identical modes look meaningless for beginners", "One option with reason (UX26-016)", "e2-run-02/03"),
("Live Coach entry", "Ready to record", 84, 84, 84, 84, 80, "Battery and permission explained", "—", "—", "e2-run-06/07"),
("Live run recorder", "Record a run", 82, 82, 84, 80, 78, "Large metrics, clear pause state", "Stale permission message; '282 sec remaining'", "UX26-008/010", "e2-run-11..16"),
("Interrupted-run recovery", "Recover a killed recording", 84, 90, 76, 84, 80, "Exact counts and a clear choice", "Only visible after opening Live Coach", "Surface on Home (UX26-005)", "e2-run-18..21"),
("Run detail", "Review a run", 80, 60, 70, 62, 78, "Accurate route with gaps; Dream Route", "About 20 screens; elapsed pace headline; no delete", "Progressive disclosure; delete/edit (UX26-002/006/007)", "e2-run-22..31"),
("Calendar list", "Recorded history", 82, 78, 84, 78, 80, "Runs and strength together", "No climbing; 'Recorded runs' header above strength", "Include bouldering (PA26-008)", "e2-cal-01/02"),
("Progress overview", "Cross-discipline summary", 86, 86, 86, 84, 78, "All three disciplines; period chips", "Mid-word breaks in tiles", "UX26-028", "e2-prog-01, e3-compact-progress"),
("Progress running", "Running trends", 86, 84, 84, 82, 80, "Honest comparisons", "Thin with little history", "—", "e2-prog-02"),
("Strength dashboard", "Strength hub", 86, 82, 76, 78, 80, "Gym now prominent; history; next session", "Library and bouldering buried in More detail; button text breaks at compact width", "Top-level Exercises and Bouldering entries (UX26-026, PA26-009)", "e1-hyb-15, e3-compact-strength"),
("Gym Now hub", "Start a workout", 82, 80, 80, 80, 74, "Four clear starts; unfinished workout card", "'Start planned workout' with no programme; small Quick workout target", "UX26-029", "e2-gym-01"),
("Gym Now designer", "Generate a workout", 84, 82, 82, 82, 80, "Transparent choices; 20 equipment chips", "Chip casing and state", "UX26-024", "e2-gym-02/03"),
("Generated workout preview", "Review before starting", 82, 80, 80, 72, 80, "Clear exercises and alternatives", "Duration equals request; Q-Rope ignored", "PA26-001/003", "e2-gym-05/06/19"),
("Live strength workout", "Log sets", 84, 84, 80, 84, 72, "5 actions first set, 2 per repeat, drop-set chip", "No preparation; silent invalid input; generic icon", "UX26-001/011/015", "e2-gym-08..14, e2-str-09..20"),
("Finish-early dialog", "Partial save", 84, 90, 86, 88, 80, "Safe, clear options", "—", "Keep", "e2-gym-15"),
("Workout summary", "Result", 84, 84, 72, 80, 80, "Clear totals and bests; mobility shortcut", "Done returns to preview; set count differs from history", "UX26-012/014", "e2-gym-16, e2-str-25/26"),
("Unfinished workout card", "Resume after interruption", 76, 88, 84, 86, 80, "One-tap continue or discard", "Error colour for reassurance", "UX26-023", "e2-str-17/23"),
("Mobility routine player", "Guided steps", 88, 86, 84, 84, 80, "Illustration, step count, tip", "'Runner mobility' title after gym", "UX26-023", "e2-str-27"),
("Exercise library", "Find exercises", 84, 82, 70, 72, 78, "Aliases, chips, starting points", "Hard to reach; keyboard covers results; no typo tolerance", "UX26-018/026", "e2-lib-01, guides/*"),
("Exercise guide (How to do it)", "Technique", 92, 88, 80, 84, 80, "Consistent art, phases, muscle map, steps", "Art not on Overview; 'Strength exercise' label for drills", "UX26-017", "guides/g01–g52"),
("Bouldering home", "Climbing hub", 84, 82, 60, 80, 80, "Summary and distribution", "Three scrolls and a tap deep", "PA26-009", "e2-boulder-01"),
("Bouldering live session", "Log problems", 86, 86, 84, 86, 80, "Big counters, Add problem", "—", "—", "e2-boulder-02"),
("Add problem sheet", "Grade and attempts", 86, 84, 84, 84, 78, "Grade grid and toggles", "Default Sent at 1 attempt", "UX26-025", "e2-boulder-03"),
("Bouldering review", "Save a session", 84, 86, 84, 86, 80, "Clear confirmation", "—", "—", "e2-boulder-07/08"),
("Settings", "Configuration", 86, 86, 84, 82, 82, "Grouped, explained", "Complete backup elsewhere", "PA26-016", "e3-settings-04"),
("Backup and restore", "Portability", 80, 80, 72, 74, 80, "Clear replace warning", "No lasting confirmation after restore", "UX26-022", "e3-settings-05..10"),
]
L = ["# Screen scorecards", "",
     "Each screen was used in the published app. Dimensions: visual design, information hierarchy, navigation, usability and accessibility (from the accessibility tree and large-text/dark/compact checks; **no screen reader was driven**). Overall is the unweighted mean. Rubric: 90–100 Excellent, 80–89 Very good, 70–79 Good, 60–69 Adequate, 40–59 Weak.", "",
     "| Screen | Purpose | Visual | Hierarchy | Navigation | Usability | Accessibility* | Overall |", "|---|---|---|---|---|---|---|---|"]
rows = []
for r in S:
    ov = round(sum(r[2:7]) / 5)
    rows.append((ov, r))
    L.append(f"| {r[0]} | {r[1]} | {r[2]} | {r[3]} | {r[4]} | {r[5]} | {r[6]} | **{ov}** |")
rows.sort(key=lambda x: -x[0])
L += ["", "\\* Proxy evidence only (labels, touch targets, reflow); see evidence/visual-accessibility.md.", "",
      "## Ten strongest screens", ""] + [f"{i+1}. **{r[0]}** ({ov}) — {r[7]}." for i, (ov, r) in enumerate(rows[:10])]
L += ["", "## Ten weakest screens", ""] + [f"{i+1}. **{r[0]}** ({ov}) — {r[8]}." for i, (ov, r) in enumerate(reversed(rows[-10:]))]
L += ["", "## Unnecessary complexity", "", "- **Run detail**: about 20 screens of methodology text for a short run; most users need summary, splits, route and notes first.",
      "- **Strength dashboard → More detail**: exercise library, bouldering, PBs and history sit in one secondary list.",
      "- **Running preparation for beginners**: four mode chips with identical content.", "",
      "## Particularly effective design", "", "- Exercise guides (consistent illustration system, phases, muscle map with stretch colour).",
      "- Finish-early dialog and unfinished-workout card (data safety made obvious).",
      "- Plan readiness verdict with concrete options.",
      "- Bouldering live session (big counters, three-tap logging).", "",
      "Strong screens should not be redesigned. Recommended changes are limited to the cited findings.", "",
      "## Per-screen notes", ""]
for r in S:
    L.append(f"- **{r[0]}** — works well: {r[7]}. Does not: {r[8]}. Improve: {r[9]}. Screens: {r[10]}.")
open(OUT, "w").write("\n".join(L) + "\n")
