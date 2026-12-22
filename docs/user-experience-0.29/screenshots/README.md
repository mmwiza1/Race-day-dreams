# 0.29 screenshot index

**Provenance:** real rendering of the debug build on the Android API 28 emulator (`rdd28`, x86_64,
software CPU emulation, no dynamic colour), captured on 21 December 2026 by the instrumented tests
and pulled with adb. Data is synthetic. These are not physical-device or iOS renders.

- **Screen:** the whole device screen, from `UserExperience029Test` running the real app and database.
- **Component:** the shared composable at a set width and text size, from `UserExperience029LayoutTest`.
  The test frame does not scroll, so `16` stops at the frame's bottom edge; the app scrolls.

| File | Kind | Finding | Shows |
| --- | --- | --- | --- |
| `00-run-detail-0.28-baseline` | Screen | UX26-006, 007 | **Before:** the same run on the 0.28 source, elapsed time first |
| `01-starting-choices` | Screen | PA26-009 | Starting choices, including Go bouldering (the fifth is below the fold) |
| `02-home-unfinished-session` | Screen | UX26-005 | Home after a relaunch with an unfinished climb |
| `03-setup-draft-restored` | Screen | UX26-034 | Setup answers restored after a relaunch |
| `04-run-detail-short-run` | Screen | UX26-006, 007 | A paused 0.6 km run, summary first, moving pace |
| `05-run-now-treadmill` | Screen | Treadmill | Treadmill run under Indoors |
| `06-strength-library-shortcut` | Screen | UX26-026 | Exercises in the Strength header |
| `07-strength-hero-130-text` | Component | UX26-028 | Strength header at ×1.3 text |
| `08-library-similar-names` | Component | UX26-018 | "squatt" offering similar exercises |
| `09-backup-in-settings` | Screen | PA26-016 | Complete backup and restore in Settings |
| `10-` and `11-mobility-guide-overview` | Component | UX26-017 | Guide overview, light and dark |
| `12-` and `13-race-readiness` | Component | UX26-003 | Readiness card, and at ×2 text |
| `14-location-off` | Component | UX26-009 | Denied-location notice |
| `15-` and `16-beginner-warm-up` | Component | UX26-016 | One warm-up choice; ×1.6 text in dark |
| `19-gps-run-detail-0.28-baseline` | Screens, side by side | UX26-006, 007 | **Before:** a GPS run on the 0.28 source, top to bottom |
| `20-gps-run-detail` | Screens, side by side | UX26-006, 007 | The same run on 0.29 |
| `21-gps-run-detail-200-dark` | Screens, side by side | UX26-006 | The same run at ×2 text in dark |
| `17-` and `18-progress-week` | Component | UX26-028 | Weekly figures side by side, and stacked at 360 dp and ×1.3 |
