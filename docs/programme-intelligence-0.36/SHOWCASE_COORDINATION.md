# GitHub Showcase Coordination — Codex PR #114

For Codex, after 0.36. PR #114 was read at `9ef44b6cf` and not changed. It touches no file that 0.36 touches.

| | |
| --- | --- |
| Final version | 0.36.0-test1, version code 54 |
| Verified release commit | `9c591a84239e60c3f5d48321846bc2f999ee5db5` (PR #113), app files built from `6262e8af7da2d0d92548edd988e25629158f1288` |
| Exercise count | 516, unchanged |
| Install, update, downloads | Unchanged: same links, same signing key, Android 9 or newer |
| Privacy and permissions | Unchanged |

## What is new

- **Workouts fit the time you ask for.** Ask for 45 or 60 minutes and the app plans for it. If a workout is shorter, it says why. Never plan over the time.
- **One way to make a programme.** Goal, level, days, time and equipment are on one page, on Android and iPhone. The older six-week block is gone; a running block becomes the current programme and keeps its dates and sessions.
- **Suggested choices.** Level, equipment and length come from recorded workouts. The athlete can change them.
- **More balanced workouts.** More pulling, more exercises for longer sessions, fewer hard leg days before hard runs.
- **Gym Now** uses the same rules, and shows the estimated time next to the time asked for.

**Worth highlighting:** the first and third points. A 30-minute and a 90-minute workout side by side show the first one well.

## Out of date in PR #114

| Where | Now |
| --- | --- |
| `SHOWCASE.md`, Strength: "built for your goal, equipment and time" | Still true. Add "Workouts fit the time you ask for.", as in `README.md` |
| `docs/github-showcase/ROADMAP.md`, "In review": programme planning improvements | Released. Move it to "Available in the Android test build" |
| `ROADMAP.md`: "reflects the 0.35.1 documentation" | 0.36.0 |
| `HANDOVER.md`: "#113 … active release" | Merged |
| `GALLERY.md` and `SHOWCASE.md`, wherever `strength-home.png` is described as a full-body workout | The retaken picture shows a test workout with one exercise. Use `03-gym-now-90-minutes.png` or `05-live-workout.png` from the table below |
| Other pictures from `docs/screenshots` | Same names, retaken for 0.36 |

## Pictures

Real Android 15 emulator screens with synthetic records, 1080 × 1920, from the 0.36 walk (GitHub run 52117461824, commit `ad9d06c53`). Only wording on other pages changed after it.

| File in `docs/programme-intelligence-0.36/screenshots/` | Shows |
| --- | --- |
| **`01-programme-choices.png`** | Goal, level, days and time for a programme |
| `02-gym-now-choices.png` | Suggested choices for a workout today |
| **`03-gym-now-90-minutes.png`**, **`04-gym-now-30-minutes.png`** | The same workout for two lengths |
| `05-live-workout.png` | A live workout with the last result |
| `06-gym-now.png` | Ways to start |
| `07-plan-week.png`, `08-calendar-month.png` | Runs and strength together |

Bold: recommended. For the programme preview, exercise alternatives and progression, use `docs/screenshots/strength-generated-preview.png`,
`strength-programme-alternatives.png` and `strength-programme-progression-controls.png`.
Home, Progress, HYROX, bouldering and health pages did not change in a way that needs new pictures.

## Limits to state publicly

- Checked on emulators and simulators only. GPS, heart-rate straps, health readings and battery use still need real phones.
- iPhone files are unsigned. Widgets on iPhone are experimental. Apple Health is not checked on a real iPhone.
- The Samsung Health Connect import problem is still being investigated.
- Workout times are estimates. With little equipment, long workouts can be shorter than asked, and say so.
- Race coaching for several sports in one season is planned, not released.

## Keep when promoting `SHOWCASE.md`

- The time-fitting sentence from `README.md`, and the current download links, which `scripts` and the release workflow check.
- The honest limits for iPhone and health.
- Every file in `docs/screenshots`: the release checks need them.

## Compatibility

Tested in a temporary copy with `SHOWCASE.md` in place of `README.md`: every rule about the page passes, 8 of 9 tests.
One test fails because of the new order, not the content. `test_feature_group_without_screenshots_is_rejected` in `scripts/test-showcase.py`
expects "One plan for everything" after "Bouldering"; the new page has it first. When promoting the page, end that test's section at the
next `### ` heading. Do not remove the test. Before merging, update #114 from `main` and run `python3 scripts/test-showcase.py` again.
