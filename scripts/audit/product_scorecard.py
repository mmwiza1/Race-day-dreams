"""Development-only generator for PRODUCT_QUALITY_SCORECARD.md and PREVIOUS_AUDIT_COMPARISON.md."""

import os

OUT = os.path.join(os.path.dirname(__file__), "..", "..", "docs", "post-0.26-interactive-product-review")

# area, weight, previous (PR #72), new, evidence coverage, confidence, strengths, weaknesses, improvement
AREAS = [
    ("Running functionality", 7, 76, 74, "High (E2 + R1–R3)", "Medium–High",
     "Accurate recording on clean input; survives process kill; treadmill log completes the plan",
     "No run delete/edit (UX26-002); no discard of a live recording (UX26-030)", "1.2, 1.7"),
    ("Running coaching", 6, 64, 66, "Medium (plans observed; multi-week from PR #72)", "Medium",
     "Honest readiness verdict; run/walk for beginners; goal-name mismatch warning",
     "Verdict only after creation (UX26-003); fatigue entry misrouted (UX26-031); PA26-025/026", "1.5, 2.1, 3.4"),
    ("Strength functionality", 7, 78, 72, "High (5 live workouts, history edit)", "High",
     "Fast logging loop; safe early finish; edits propagate",
     "Preparation never renders (UX26-001, High); no live set correction (UX26-032); empty alternatives (PA26-028)", "1.1, 1.3, 2.10"),
    ("Strength coaching", 6, 66, 66, "Medium", "Medium",
     "Equipment-correct, balanced sessions; transparent programme preview",
     "Alternatives and duration wording (PA26-001/002/028); light-dumbbell progression (PA26-027)", "1.3, 1.6"),
    ("Bouldering", 4, 66, 70, "High for logging; none for coaching (none exists)", "High",
     "Fast logging; Correct and Delete; correct statistics",
     "Hard to find (PA26-009); not in Calendar (PA26-008); no projects", "4.3, 5.2, 6.1"),
    ("Hybrid training", 5, 62, 62, "Medium", "Medium",
     "One Progress view; programmes coexist; planned vs spontaneous separation",
     "Climbing absent from load/recovery; gym-day placeholders (UX26-004)", "2.2, 4.3"),
    ("Analytics", 6, 86, 84, "High", "High",
     "Pace, volume, e1RM and grade stats verified after edits",
     "Working-set count mismatch (UX26-012); word breaks on tiles (UX26-028)", "1.4"),
    ("Data integrity", 8, 88, 84, "High (kill, cold boot, backup/restore)", "High",
     "No data lost through interruptions; validated restore",
     "Accidental runs become permanent and cannot be removed (UX26-030 + UX26-002)", "1.2, 1.7"),
    ("Visual design", 4, None, 82, "High (light, dark, large text, compact)", "Medium–High",
     "Consistent discipline colours; high-quality illustrated guides",
     "Run detail very long (UX26-006)", "5.1"),
    ("UI consistency", 4, 80, 78, "High", "Medium",
     "Shared components across disciplines",
     "Wording and label mismatches (UX26-017/023/024/033)", "5.4, 5.6"),
    ("Usability", 6, 72, 70, "High (nine journeys)", "Medium–High",
     "Clear primary actions; good dialogs",
     "Below-the-fold entry points; Done back stack (UX26-014); onboarding progress loss (UX26-034)", "2.x"),
    ("Accessibility", 5, 70, 66, "Medium (tree inspection, large text, dark; no screen reader)", "Low–Medium",
     "Labelled controls in most screens; large text mostly holds",
     "Mid-word breaks (UX26-028); small target (UX26-029); unlabelled set check marks", "5.5"),
    ("Performance", 4, 82, 80, "Low (TCG emulator, no KVM)", "Low",
     "No ANRs; analytics render off the UI thread",
     "Emulator timing is not device timing; physical S24 outstanding", "Owner acceptance"),
    ("Security and privacy", 5, 80, 80, "Medium (settings, backup, permissions observed)", "Medium",
     "No account; offline; local backup", "Not re-audited beyond E3 observations", "—"),
    ("Android", 5, 82, 78, "High (published APK, API 28)", "Medium",
     "Published build installs and runs every journey",
     "Only API 28 exercised interactively; UX26-001 observed on Android", "Owner acceptance"),
    ("iOS", 3, 64, 64, "None interactively (no simulator)", "Carried forward",
     "CI evidence only", "Not re-assessed; score carried forward from PR #72, not re-scored", "Owner acceptance"),
    ("Maintainability", 3, 70, 70, "Not re-assessed (interactive audit)", "Carried forward",
     "—", "Score carried forward from PR #72", "7"),
    ("Test coverage", 4, 80, 74, "Medium", "Medium",
     "Large unit and simulation suites",
     "No end-to-end test caught UX26-001 or UX26-030", "7"),
    ("Release infrastructure", 3, 78, 78, "Not re-assessed", "Carried forward",
     "Signed builds, checksums", "Score carried forward from PR #72", "—"),
    ("Competitive product value", 5, None, 74, "Desk research + interactive use", "Medium",
     "Free, offline, three disciplines in one app, high-quality guides",
     "Basic history hygiene behind every competitor; climbing behind specialists", "1.x, 6.x"),
]


def agg(idx):
    num = sum(a[1] * a[idx] for a in AREAS if a[idx] is not None)
    den = sum(a[1] for a in AREAS if a[idx] is not None)
    return round(num / den, 1), den


def write():
    assert sum(a[1] for a in AREAS) == 100
    new, _ = agg(3)
    prev, prev_w = agg(2)
    common = [a for a in AREAS if a[2] is not None]
    cw = sum(a[1] for a in common)
    new_common = round(sum(a[1] * a[3] for a in common) / cw, 1)
    L = ["# Product quality scorecard", "",
         "Rubric: 90–100 Excellent, 80–89 Very good, 70–79 Good, 60–69 Adequate, 40–59 Weak, 0–39 Poor. "
         "Scores are auditor judgement from interactive evidence on the published 0.26.0-test1 APK, the feature and screen scorecards, "
         "the nine journeys and the findings register. **The same build was audited both times; differences reflect a different method "
         "(interactive versus synthetic/source), not product improvement or regression.**", "",
         "Areas that could not be re-assessed interactively (iOS, maintainability, release infrastructure) are **shown, not removed**: "
         "their previous score is carried forward and labelled, and they still count in the aggregate.", "",
         "| Area | Weight | Previous (PR #72) | Interactive | Evidence coverage | Confidence | Principal strengths | Principal weaknesses | Recommendation ref. |",
         "|---|---|---|---|---|---|---|---|---|"]
    for a in AREAS:
        L.append(f"| {a[0]} | {a[1]}% | {a[2] if a[2] is not None else '— (new area)'} | {a[3]} | {a[4]} | {a[5]} | {a[6]} | {a[7]} | {a[8]} |")
    L += ["", "## Aggregate", "",
          f"- **Weighted aggregate (all 20 areas): {new}** (Good).",
          f"- Like-for-like (the 18 areas scored in both audits, weight {cw}%): previous **{prev}**, interactive **{new_common}**.",
          "- The aggregate must be read with the findings: one **High** finding (UX26-001 — the 0.26 headline strength-preparation feature does not render) "
          "and seven **Medium** findings sit beneath it. A 'Good' aggregate does not mean those are acceptable.", "",
          "## Significant deductions", "",
          "- Strength functionality −6: UX26-001 (High) and UX26-032 were visible only through interaction.",
          "- Data integrity −4: interruption recovery is excellent, but accidental and incorrect runs cannot be removed (UX26-030, UX26-002).",
          "- Test coverage −6: two shipped defects (UX26-001, UX26-030) show there are no end-to-end UI paths in the suite.",
          "- Accessibility −4: mid-word breaks and an undersized target observed at large text; confidence is low without a screen reader.", "",
          "## Particularly strong", "",
          "- Analytics correctness and data integrity under interruption (ST-01, ST-19).",
          "- Exercise guides and visual design (ST-08).",
          "- Privacy and offline operation as a competitive position (ST-13).", ""]
    with open(os.path.join(OUT, "PRODUCT_QUALITY_SCORECARD.md"), "w") as f:
        f.write("\n".join(L))
    print("aggregate", new, "prev", prev, prev_w, "like-for-like", new_common)


if __name__ == "__main__":
    write()
