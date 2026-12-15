# Continue: post-0.26 interactive product review

Branch `audit/post-0.26-interactive-product-review` (from main `17f1f880`; production baseline `3ac6a252`, 0.26.0-test1 / 39). One draft PR. Audit only: no production changes, no CI, no merge, no version change, no release. Previous technical audit: PR #72 (`619465d6`) — preserved, not modified.

## Checkpoints

| # | Scope | Status |
|---|---|---|
| E0 | Emulator setup and mandatory interactive gate | **Done** — gate passed (see docs/post-0.26-interactive-product-review/EMULATOR_ENVIRONMENT.md) |
| E1 | Interactive feature inventory and previous finding reproduction | **Done** — PA26 reproduction table in FINDINGS_REGISTER.md |
| E2 | Running, strength, bouldering, hybrid | **Mostly done** — evidence/observations.md; guide sweep (52 exercises) running |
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

26 new findings, UX26-001…026, in docs/post-0.26-interactive-product-review/FINDINGS_REGISTER.md. They are generated from `scripts/audit/review_findings.py`: edit the data there and re-run it.
- **UX26-001 (High):** strength preparation never renders in live strength workouts (3/3). Root cause not established; see the source pointers in the register.
- **UX26-002 (Medium):** a recorded run cannot be deleted or have its distance/time edited. This corrects inventory F-027.
- UX26-003/004 (Medium): the race feasibility verdict appears only on Plan; onboarding gym days create empty "Strength routine" placeholders.
- UX26-006 (Medium): run detail is too long.
- Reproduced: PA26-001, 003, 007, 008 (narrowed), 009, 016, 028. Not UI-reproducible here: PA26-025/026/027/029. F26-27/28 are blocked by UX26-001.

## Emulator notes learned during E1–E2

- `adb shell input` launches a VM on the device and costs ~5–10 s per call under TCG. Batch key events: `input keyevent 123 67 67 …`.
- In shell loops, redirect `adb shell` stdin from /dev/null, otherwise it consumes the loop's input.
- A worker restart kills the emulator. Restart it without `-wipe-data` to keep the profile; the app data survived a cold boot.
- Tap the bottom navigation by coordinates (y 2082; x 99/320/541/760/981). `ui.py tap` matches substrings.
- Exercise library: Strength → scroll → "Exercises — Search, favourite and manage". A guide opens on Overview, which has no art; the "How to do it" tab is at (438,591).
- A backup of the HYB profile is on the device in Downloads (`race-day-dreams-backup.json`, 246,913 bytes). Use it to reseed after `pm clear`.

## Next actions

1. When the guide sweep finishes (`screens/guides/g01..g52`), review the contact sheets and record per-guide notes in evidence/guide-review.md.
2. E3: dark mode, font scale 1.3/2.0, narrow width on Home, Plan, Strength, Gym workout, guide and Progress; accessibility-tree review.
3. E4: fresh profiles through onboarding for R1 (beginner runner), S1 (home strength) and B1 (climbing-first). Use the HYB profile and restore for R2, S2 and B2. For R3, S3 and B3, rely on seeded/restored data and say so in the journey file.
4. E6/E7: scorecards, registers, report (MD → DOCX → PDF), final report.
