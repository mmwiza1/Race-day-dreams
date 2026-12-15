# Strength — interactive product review

Published 0.26.0-test1 APK, Android API 28 emulator, HYB profile created through the UI.

## What was executed

| Area | Status | Evidence |
|---|---|---|
| Strength dashboard, history cards, More detail | Executed | e1-hyb-15, e2-str-21, e2-str-28 |
| Gym Now hub (open, planned, design, quick, build, favourites, repeat) | Executed (designer, planned) | e2-gym-01, e2-str-22 |
| Design a workout for me: time, 20 equipment chips, focus, goal | Executed | e2-gym-02…06, e2-gym-19 |
| Alternatives / swap | Executed | e2-gym-07, e2-gym-20 |
| Programme wizard → 12 sessions → accept | Executed | e2-prog-create-01…09 |
| Live workout: kg/reps entry, Repeat, drop set, invalid input, back-out and resume | Executed | e2-str-09…20 |
| Recovery after device power-off | Executed (cold boot) | e2-str-21…23 |
| Finish early → summary → mobility shortcut | Executed | e2-str-25…27, e2-gym-15/16 |
| Strength preparation (0.26) | **Executed: does not render** (UX26-001) | e2-gym-21/24/26, e2-str-07/08/20 |
| Exercise library search and filters | Executed | e2-lib-01, e2-lib-search-* |
| Exercise guides (52 interactive) | Executed | screens/guides/, evidence/guide-review.md |
| Historical edit, manual PB, exercise analytics, Q-Rope/rower logging | See journeys S2/S3 | user-journeys/ |

## Logging efficiency (actions, not seconds)

| Task | Actions | Screen transitions | Mandatory fields | Notes |
|---|---|---|---|---|
| First set of an exercise (kg + reps) | 5 (tap kg, type, tap reps, type, ✓) | 0 | 2 | For bodyweight, 3 (reps only) |
| Repeat the previous set | 2 (Repeat, ✓) | 0 | 0 | Pre-filled; one tap fewer would match Strong/Hevy "tick to repeat" |
| Drop set | +1 (toggle) on the next set | 0 | 0 | Clearly labelled on the row and the summary |
| Correct an entered weight before saving | Clear field + retype | 0 | — | Invalid input rejected silently (UX26-011) |
| Move to next exercise | 1 (chip) | 0 | — | No auto-advance after target sets (UX26-015) |
| Finish early | 2 (Finish, Finish early and save) | 1 | 0 | Safe partial save, prescription retained |
| Resume after leaving | 1 (Continue workout) | 1 | 0 | Data preserved |
| Recover after power loss | 3 (Strength → Gym now → Review) | 2 | 0 | Not surfaced on Home/Strength (UX26-005) |
| Whole 3-set + 1 drop-set exercise | ≈ 13 actions | 0 | — | Comparable to established loggers |

Entered information was preserved in every interruption tested: back navigation, process death, and a device cold boot.

## What works well

- **Robust logging.** No data was lost through back navigation, a process kill or a full power-off. The recovered workout clearly excluded the interruption time.
- **Clear semantics.** Warm-up sets are explicitly excluded from working sets, PBs, volume and progression. Drop sets are labelled. Finishing early keeps the original prescription.
- **Programme wizard.** Sensible defaults and a readable preview (Back Squat, Bench, DB Row, Hip Thrust, 3×4–6 at RPE 6–8, 2.5-minute rest). Versioned programmes with dates.
- **Catalogue and guides.** Search handles aliases ("RDL"), the new equipment (Q-Rope ×14, rower) and preparation drills. The guides combine phase illustrations, a two-view muscle map, equipment, start position, numbered steps and cues (see the guide review).

## What does not work well

- **UX26-001 (High):** the 0.26 strength preparation, including progressive warm-up sets, never appears, although the preview promises it.
- **Equipment-aware generation gaps reproduced:** Q-Rope-only produces bodyweight work and "no pulling exercise fits" (PA26-003). Dumbbell arms finds no alternative to Hammer Curl (PA26-028). Preview time equals the requested time (PA26-001).
- **Analytics consistency:** the working-set count differs between the summary (4) and history (3) for one session (UX26-012).
- **Navigation friction:** Done returns to the generated preview (UX26-014); the exercise library is buried (UX26-026); the guide's Overview tab has no illustration (UX26-017).

## Assessment

The core logging loop is solid, safe and competitive with dedicated loggers on data integrity. Its 5-action first set and 2-action repeat are close to Strong/Hevy. The product's differentiators, equipment-aware generation and intelligent preparation, are where the interactive defects concentrate.
