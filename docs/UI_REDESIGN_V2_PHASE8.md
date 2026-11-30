# UI redesign V2 · Phase 8 verification matrix (checkpoint G)

Every follow-up recorded for Phase 8 in checkpoints A–F, plus the owner's checkpoint G list.
Nothing recorded earlier is dropped: each row says how it was verified, its status and where
the evidence is.

Status values:
- **Verified**: checked with the evidence named.
- **Fixed**: a defect was found and corrected; the evidence shows the corrected state.
- **Deferred**: knowingly out of scope for this release, with the reason.
- **Unverified**: this environment cannot test it; the reason is stated.

Evidence locations: `docs/design-review/claude-g-integration/` (G captures and renders),
the earlier checkpoint review folders, CI runs on the integration pull request, and the named
tests.

| # | Item | From | How verified | Status | Evidence |
|---|---|---|---|---|---|
| 1 | Current-set and finish-workout accessibility in larger workouts (several exercises, 4+ sets) | A/B | PENDING | PENDING | PENDING |
| 2 | Historical draft vs permanently saved set states unmistakably distinct | A/B | PENDING | PENDING | PENDING |
| 3 | "Authored session" is fixture data, not athlete-facing developer terminology | A/B | PENDING | PENDING | PENDING |
| 4 | Exercise card and optional rest-timer density | A/B | PENDING | PENDING | PENDING |
| 5 | Genuine new-PB notifications in the Gym Now summary | A/B | Owner decision | Deferred | Deferred enhancement; no records are invented |
| 6 | Full GymNowScreenTest class | C | PENDING | PENDING | PENDING |
| 7 | Checkbox-row interaction and accessibility on every `CheckRow` screen | C | PENDING | PENDING | PENDING |
| 8 | Paused running metric contrast, light and dark | C | PENDING | PENDING | PENDING |
| 9 | Long-duration clocks, marathon distances, imperial units, compact devices | C | PENDING | PENDING | PENDING |
| 10 | Treadmill entry and recovery guidance consistent with redesigned running | C | PENDING | PENDING | PENDING |
| 11 | Physical-device GPS, background recording and native iOS | C | PENDING | PENDING | PENDING |
| 12 | Today density; meaningful rest-day actions stay prominent and accessible | C | PENDING | PENDING | PENDING |
| 13 | Larger climbing sessions: many problems, long names, both grade systems, long durations | D | PENDING | PENDING | PENDING |
| 14 | Strength dashboard Bouldering card in dark and at 200% | D | PENDING | PENDING | PENDING |
| 15 | Progress comparisons: partial periods, zero baselines, incomplete imports, insufficient history | E | PENDING | PENDING | PENDING |
| 16 | Running and Bouldering chart labels, legends and units | E | PENDING | PENDING | PENDING |
| 17 | Builder and programme card density (badge duplication, rest/effort, details, actions, Start) | F/G | PENDING | PENDING | PENDING |
| 18 | Equipment selector density | G | PENDING | PENDING | PENDING |
| 19 | Visual sweep: Calendar, training plans, history and details, Recovery, race day, Dream Routes, Diagnostics, treadmill, forms and dialogs | F/G | PENDING | PENDING | PENDING |
| 20 | Instrumentation `ArrayIndexOutOfBoundsException` and recurring emulator failures | F/G | PENDING | PENDING | PENDING |
