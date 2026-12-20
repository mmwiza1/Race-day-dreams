# 0.27 screenshot index

**Provenance:** real Compose rendering on the Android API 28 emulator (`rdd28`, x86_64, software CPU
emulation, light theme, no dynamic colour). They were captured by
`app/src/androidTest/java/org/racedaydreams/coach/CoreCorrectness027ScreenshotTest.kt`
(`captureToImage`) on 20 December 2026 and pulled with adb. Fixtures are synthetic. Not physical-device
and not iOS rendering.

| File | Finding | Shows |
| --- | --- | --- |
| `ux26-002-correct-app-run.png` | UX26-002 | Correction form for an app-entered run |
| `ux26-002-delete-confirmation.png` | UX26-002 | Delete confirmation (no undo) |
| `ux26-002-imported-run-read-only.png` | UX26-002 | Imported run: read-only note, delete only |
| `ux26-030-discard-confirmation.png` | UX26-030 | Discard-run confirmation, under-100 m note |
| `ux26-020-warm-up-reason.png` | UX26-020 | Specific "no ramp-up sets" reason |
| `ux26-013-calendar-partially-completed.png` | UX26-013 | Calendar "Partially completed" |
| `pa26-017-implausible-imported-distance.png` | PA26-017 | Impossible imported distance not counted, explained |

Corrected strength preparation (UX26-001) is evidenced by the executed end-to-end coordinator test,
plus the existing `CoachingScreenshotTest` gallery in CI. The backup-refusal message text is in
REMEDIATION_REGISTER.md. It is shown by the platform restore flow, which was not captured here.
