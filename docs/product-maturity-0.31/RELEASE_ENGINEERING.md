# Release engineering (14E)

## Making a release

1. `python3 scripts/app-version.py --set 0.32.0-test1 47`
2. Write `docs/RELEASE_0_32_0.md` with the sections What's new, Improvements, Fixes and Known limitations.
3. `python3 scripts/app-version.py --check`, then the tests listed in the `release-ready` job.
4. Merge with an explicit title and body that contain no CI-skip marker. `main` builds, checks and publishes.

## What changed

| Problem | Now |
| --- | --- |
| The version was written in eight artifact names (PA26-021) | It lives in `app/build.gradle`. The tool keeps `Info.plist` the same; workflows contain no version, and a test enforces it |
| A missing release-notes section stopped 0.30 after two hours | The `release-ready` job checks version, notes and publishing scripts first. No emulator or Mac starts until it passes |
| Downloads failed: Gradle timeout, HTTP 429 (PA26-022) | `scripts/retry.sh` tries the SDK and Gradle downloads three times. Gradle asks a busy repository five times. A test forbids using it for builds or tests |
| The page had no file sizes | The page is written after the files exist, with exact bytes and the change from the version replaced, then compared with what GitHub reports |
| The upgrade check failed on a slow emulator | "Slow" is no longer "failed". The window, process and crash checks still decide, and all must pass |
| Nothing was kept when an Apple UI test stalled | A screenshot and the app's log are saved. The result stays a failure |
| A merge repeated an iPhone suite that had just passed, and waited for a Mac | `ios-evidence` reuses the result when nothing the suite depends on changed ([policy](../DEVELOPMENT_WORKFLOW.md#reusing-test-evidence), [0.31 record](IOS_TEST_EVIDENCE.md)) |

## When CI fails

- **Outside cause** (no free Mac, download refused after retries, runner lost): run **only the failed jobs** again on
  the same commit. Finished work is kept.
- **A test failed:** read it. Rerun only to learn whether it repeats, and record it in `TEST_RELIABILITY_REGISTER.md`.

GitHub's supply of Macs cannot be fixed here.
