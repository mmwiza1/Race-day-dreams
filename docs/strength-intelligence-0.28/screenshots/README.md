# 0.28 screenshot index

**Provenance:** real Compose rendering on the Android API 28 emulator (`rdd28`, x86_64, software CPU
emulation, no dynamic colour), captured by
`app/src/androidTest/java/org/racedaydreams/coach/StrengthIntelligence028ScreenshotTest.kt`
(`captureToImage`) on 20 December 2026 and pulled with adb. Each control is rendered in isolation in
light, dark and enlarged text (font scale 1.6). Synthetic data. Not physical-device and not iOS
rendering.

| Files (`-light`, `-dark`, `-large-text`) | Finding | Shows |
| --- | --- | --- |
| `ux26-032-live-set-correction` | UX26-032 | Saved set 1 loaded for correction, "Remove set 2" action |
| `ux26-011-inline-validation` | UX26-011 | Invalid load named under the entry row; tick disabled |
| `ux26-033-single-weight` | UX26-033 | "20 each" for two dumbbells; plain "20" for a goblet squat |
| `ux26-024-equipment-chips` | UX26-024 | Shared labels; bodyweight stays selected after removing the only chip |

Not captured as images (covered by tests instead): the Gym Now estimate header (PA26-001,
simulation and `FocusedOneOffWorkoutTest`), the "Next:" chip and guide thumbnail (UX26-015, compile
only), the Done navigation (UX26-014, instrumented coordinator test) and the Android programme
preview scroll and move picker (UX26-021, `MoveDate028Test`). These need checking on a device.
