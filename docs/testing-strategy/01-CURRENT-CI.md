# 1. How CI works today

Read from the workflow files on `main` at `f6f9db46b` (0.38.0-test1 / 56). Nothing was changed.

## Diagram

```mermaid
flowchart TD
  subgraph DRAFT["Draft pull request"]
    D1["android-shared: host tests + focused Android 15 tests"]
    D2["apple-shared: Mac, shared tests + app build<br/>on-screen tests only if native iPhone code changed"]
  end
  subgraph READY["Ready pull request: every push"]
    R0["release-ready: scripts, version"] --> R28["build (28): Android 9, full suite"]
    R0 --> R35["build (35): Android 15, host tests, full suite,<br/>upgrade rehearsal, optimised suite"]
    R0 --> R36["build (36): Android 16, full suite"]
    R1["formatting"]
    R2["guidance-completeness"]
    R35 --> R3["canonical-screenshots: commits pictures"]
    M1["apple-shared: Mac, 75 min"]
    M2["apple-device: Intel Mac, 51 min"]
  end
  subgraph MAIN["Push to main"]
    P0["release-ready + ios-evidence:<br/>look for proof from the pull request"] -->|proved| P2["publish: sign, signed upgrade,<br/>publish, download and check"]
    P0 -->|not proved| P1["run or build the missing part again"] --> P2
  end
  subgraph HAND["Started by hand"]
    H1["promotion-rehearsal"]
    H2["audit-walks: Android and iPhone walks"]
    H3["signing-identity: main only"]
  end
  DRAFT --> READY -->|merge| MAIN
```

## Workflows

| File | Starts on | Contains |
| --- | --- | --- |
| `android.yml` | push to `main`, `v*` tags, pull requests | Android tests, builds, pictures, publishing |
| `multiplatform.yml` | pull requests, by hand, called by `android.yml` on `main` | Draft Android gate, both Mac jobs, rehearsal, iPhone evidence |
| `audit-walks.yml` | by hand | Walks of the real app on an emulator and simulators. Blocks nothing |
| `signing-identity.yml` | by hand, `main` only | Checks the signing secrets without showing them |

A newer push to the same branch cancels the older run.

## Jobs on a ready pull request

| Job | Machine | Needs | Usual minutes |
| --- | --- | --- | ---: |
| `release-ready` | Linux | – | 1 |
| `build (28)` | Linux + emulator, Android 9 | `release-ready` | 40 |
| `build (35)` | Linux + emulator, Android 15 | `release-ready` | 70 |
| `build (36)` | Linux + emulator, Android 16 | `release-ready` | 43 |
| `formatting` | Linux | – | 1 |
| `guidance-completeness` | Linux | – | 3 |
| `canonical-screenshots` | Linux | `build` | 2 |
| `apple-shared` | `macos-26` (Apple silicon), Xcode 26.6 | – | 75 |
| `apple-device` | `macos-26-intel` | – | 51 |

`publish-test-release` runs only on `main` or a tag, needs all the others, takes about 3 minutes, and is the only job that receives the signing key.

**The two workflows do not wait for each other.** If `release-ready` fails after one minute, both Macs still start.

## What builds and tests what

| Android build | Made by | Used for |
| --- | --- | --- |
| Debug and its test APK | each of the three `build` jobs, separately | Full device suite |
| Optimised (R8) test build | `build (35)` | 1,011 tests of the optimised code |
| Release APK | `build (35)` | Promoted to `main`, signed there |

| iPhone build | Made by | Used for |
| --- | --- | --- |
| Shared framework and app for the simulator | `apple-shared` | Shared tests, 37 on-screen tests |
| Universal simulator app; unsigned device app | `apple-device` | Release files |

**The shared Kotlin, coaching, database and backup tests, the script tests, lint and the release build already run on Android 15 only.** Android 9 and 16 repeat
the debug compile (about 4 minutes) and the device suite.

## Reuse, promotion and retry

- `test-evidence.py` lets **`main`** accept a pull request's tests. The whole run must have passed, be under 14 days old, and nothing relevant may have changed.
- `release-artifacts.py` lets **`main`** promote files under stricter rules, including the same workflow file and matching checksums.
- **Neither is used between two pushes of a pull request.** A second push repeats everything.
- Nothing is retried automatically except downloads. "Re-run failed jobs" keeps passed jobs of the same commit only.
- Walk pictures are kept 90 days and walk builds 7. Other files use the repository's default period, which this session could not read.

## Mandatory, or our own habit?

GitHub itself requires nothing here ([section 5](05-GITHUB-REQUIREMENTS.md)).

| Check | Status |
| --- | --- |
| Android 9, 15 and 16, host tests, both Mac jobs, formatting, guidance, pictures | Enforced by our workflow: publishing needs them, or proof of them |
| Signing, signed upgrade, checksums, download check | Enforced by our workflow at every publication |
| No merge without the owner; no merge with a failed check | Our policy. Nothing technical stops it |
| Interactive walks, promotion rehearsal | Our policy. Not a gate |
| "iPhone tests only when iPhone behaviour changes" | **Written policy that the automation does not follow** on ready pull requests |

## Leftovers

- `bootstrap-verified-download-alias` belongs to the 0.12.3 release and never runs.
- `canonical-screenshots` prints every picture into the log as text, about one minute each time.
- Each release, its commit of pictures leaves two runs marked failed that contain no jobs.
- 31 "guard" tests run first, then again inside the full suite: 2 to 3 minutes on each Android version.
