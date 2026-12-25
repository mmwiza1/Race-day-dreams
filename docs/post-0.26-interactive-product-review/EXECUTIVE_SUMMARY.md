# Executive summary

**Race Day Dreams 0.26.0-test1 / 39: interactive product assessment and competitive market review**

## What was done

- The **published 0.26 APK** was installed on an Android API 28 emulator (1080 × 2280, 440 dpi, software rendering, no KVM) and used through its UI for every accessible feature. All nine user journeys (R1–R3, S1–S3, B1–B3) were run by hand. See [EMULATOR_ENVIRONMENT.md](EMULATOR_ENVIRONMENT.md).
- **Coverage:** 100 production features inventoried. 65 were executed interactively, 3 of them with injected synthetic GPS. 13 were partially verified, 12 rely on prior CI evidence and 10 are unverified.
- **Evidence:** 32 screens scored and 362 screenshots captured.
- **Guides:** 52 exercise guides reviewed in the app. All 382 were checked automatically for structure and illustrations.
- **Competitors:** 13 assessed by desk research only. None was installed or used.
- **Not covered:**
  - iOS was not executed, because no simulator is available.
  - No screen reader was driven. Accessibility was inspected through the accessibility tree, large text, dark mode and compact width.
  - GPS was synthetic. Physical Galaxy S24 and iPhone acceptance remains outstanding.
  - All data was entered on a single emulator day. This is not months of real use.

## Headline assessment

Race Day Dreams is a **good, trustworthy multi-sport app** (weighted product score **73.8 / 100**). Its strengths are:

- data integrity under interruption;
- correct analytics;
- high-quality exercise guides;
- an honest coaching voice;
- a free, offline, account-free privacy position that no benchmarked competitor matches.

Its weaknesses are concentrated in a small number of **fixable gaps in existing features**. It does not need broad new capability.

1. **UX26-001 (High).** Strength preparation, the 0.26 headline feature, did not appear in any of the five live strength workouts started. The engine works in tests, but the screen never receives a plan.
2. **No way to remove bad running data.**
   - A live recording cannot be discarded (UX26-030).
   - A saved run cannot be deleted or corrected (UX26-002).
   - One accidental tap produced a permanent 0.0 km run that changed weekly counts.
3. **Correcting a strength set mid-workout is impossible** (UX26-032).
4. **Gym Now credibility gaps.**
   - "No compatible alternative" for common dumbbell exercises (PA26-028; 2 of 2 attempts).
   - Requested duration shown as the estimate (PA26-001).
   - Q-Rope/rower selections ignored (PA26-003).
5. **Climbing is hard to find** (PA26-009) and absent from Calendar and load (PA26-008).

## Findings

- **New interactive findings: 34 UX26.**
  - 1 High, 7 Medium, 26 Low.
  - By type: 5 confirmed functional defects, 21 usability friction, 6 visual inconsistencies, 2 discoverability.
  - No Critical findings and no new security issues.
- **Previous findings:** 7 PA26 reproduced and 1 partially reproduced. Time-dependent coaching findings could not be reproduced on a fixed emulator date and remain open from PR #72.

## Scores

| | Previous (synthetic) | Interactive |
|---|---|---|
| Product (18 common areas, weighted) | 75.3 | 73.5 |
| Product (all 20 areas) | — | 73.8 |
| Journeys, mean of 9 | 71.3 | 74.1 |

The build is identical in both columns. The differences reflect method, not product change.

## Ten highest-value recommendations

See [PRIORITISED_RECOMMENDATIONS.md](PRIORITISED_RECOMMENDATIONS.md).

1. Fix strength preparation rendering and add an end-to-end test (1.1).
2. Discard for live recordings (1.7).
3. Run delete and guarded edit (1.2).
4. Equipment-aware alternatives and honest duration estimates (1.3).
5. Edit or remove saved sets during a live workout (2.10).
6. Show the race feasibility verdict before plan creation (2.1).
7. Climbing entry on Home or onboarding, and climbing in Calendar (5.2, 4.3).
8. Consistent working-set counts (1.4).
9. "Not feeling 100%?" offers a short fatigue adjustment (3.4).
10. Persist the onboarding draft; add a treadmill/manual log to Run now (2.11, 2.12).

**Do not implement:** social feeds, subscriptions, advertising or cloud accounts merely because competitors have them. Do not soften the honest readiness verdict.

## Where to look

- Full report: `Race_Day_Dreams_Interactive_Product_Assessment.pdf` / `.docx` / `.md` (this directory).
- Registers: [FINDINGS_REGISTER.md](FINDINGS_REGISTER.md), [FEATURE_SCORECARDS.md](FEATURE_SCORECARDS.md), [SCREEN_SCORECARDS.md](SCREEN_SCORECARDS.md), [STRENGTHS_REGISTER.md](STRENGTHS_REGISTER.md).
- Journeys: [user-journeys/](user-journeys/JOURNEY_COMPARISON.md).
- Outstanding owner and device acceptance: [OUTSTANDING_OWNER_ACCEPTANCE.md](OUTSTANDING_OWNER_ACCEPTANCE.md).
