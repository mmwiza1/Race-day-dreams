# Continue: post-0.26 interactive product review

Branch `audit/post-0.26-interactive-product-review` (from main `17f1f880`; production baseline `3ac6a252`, 0.26.0-test1 / 39). One draft PR. Audit only: no production changes, no CI, no merge, no version change, no release. Previous technical audit: PR #72 (`619465d6`) — preserved, not modified.

## Checkpoints

| # | Scope | Status |
|---|---|---|
| E0 | Emulator setup and mandatory interactive gate | **Done** — gate passed (see docs/post-0.26-interactive-product-review/EMULATOR_ENVIRONMENT.md) |
| E1 | Interactive feature inventory and previous finding reproduction | Next |
| E2 | Running, strength, bouldering, hybrid | – |
| E3 | Visual design, usability, accessibility, supporting functionality | – |
| E4 | Nine interactive journeys | – |
| E5 | Competitive research (sources register drafted early) | In progress |
| E6 | Scoring, findings, recommendations | – |
| E7 | Reports (PDF, DOCX, MD, registers) and final evidence review | – |

## Emulator state and how to resume

- AVD `rdd28` (API 28 x86_64). Start: `ANDROID_I_WANT_MY_TCG=yes emulator -avd rdd28 -no-window -gpu swiftshader_indirect -no-snapshot -noaudio -no-boot-anim -accel off -memory 3072 -cores 4 -wipe-data`. Needs ≥ 7.4 GB free disk. Boot takes ~3–5 min. Disable animations afterwards.
- Install the published APK (`releases/download/development/Race-Day-Dreams-0.26.0-test1.apk`, verify SHA-256 `49c4213d…077b`).
- Drive with `scripts/audit/ui.py` (env `AUDIT_SHOTS`, `AUDIT_LOG`); the screen lags behind input, so re-dump after every action. Convert screenshots with `scripts/audit/pack_screens.py` before committing.
- Reset a profile with `adb shell pm clear org.racedaydreams`.

## Findings so far

(none yet beyond the E0 environment limitations)

## Next actions

E1: walk every screen reachable from the starting path, Home, Plan, Calendar, Progress, Strength and Settings; build FEATURE_INVENTORY with interactive status; reproduce PA26-025/026/027/001/002/028/003/007/008/009/016/029 and F26-27/28 through the UI.
