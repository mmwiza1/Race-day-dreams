# Part 1B · GPS reliability implementation (candidate, not physically verified)

Branch `feature/0.19-running-reliability`, from checkpoint `c7b2e9cca7bcdff71baa28fd6f1c305638e52c37`.
Commits: `3f3bab6c` (recording engine) and `360d6106` (Android recording, readiness, diagnostics and
safeguards), followed by this documentation commit.

**Status:** implemented and tested in code only. GPS reliability is **not** shown to be fixed: that
needs the physical runs in [section 9](#9-physical-acceptance-plan). No version bump, merge to main or
release. Stop for owner review before Part 1C.

## 1. Summary

| Area | Change | Informed by |
|---|---|---|
| Late evidence | Fixes are judged by observation time. An ordered fix observed inside the session is route evidence however late it arrives (no 10 s or 120 s limit); it is flagged late and never drives live status, auto-pause or pace cues | Defect analysis (25 Nov mechanism). None of the four reference apps replays late batches; this goes beyond them |
| Silence | The one-second ticker reports "GPS temporarily lost" but no longer moves the evidence barrier to receipt time | Same |
| Gaps | The 15 s no-bridging rule is unchanged. A gap is dated where evidence ended (`GPS_LOST` at the last fix), not when silence was noticed | OsmAnd segments on gaps (180 s); we keep the stricter 15 s |
| Pauses | A late fix observed before a pause stays in its segment; fixes observed while paused are only queued, as before. The pause and resume boundaries are unchanged | Existing semantics (audit A-B2/A-B3) |
| Provider | Satellite GPS by default. The platform fused provider (API 31+, no library) is a hidden testing choice with GPS fallback. High-accuracy request with `maxUpdateDelay` 0 | OpenTracks (`GpsInternal`), FitoTrack, GPSLogger (`FUSED_PROVIDER`, API 31+) |
| Fence | Each registration has its own listener; callbacks from an earlier registration or finished recording are ignored | OpenTracks handler-scoped listener; our own generation fence |
| Provider events | Enable and disable are recorded and explained; registration survives the toggle, so nothing is re-registered | GPSLogger forwards provider changes; AOSP keeps registrations across toggles |
| Wake lock | Non-reference-counted, 30 min timeout, renewed every 10 min, released on every terminal path (D1) | OpenTracks (untimed, released on stop); FitoTrack (4 h timeout) |
| Battery readiness | Optional one-time exemption request with explanation and "Not now"; a decline is remembered. Battery Saver warning with its location mode (D4). Samsung guidance | GPSLogger `GpsMainActivity` (direct `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`) |
| Diagnostics | Device-state events and a bounded heartbeat for the whole run; process-exit reasons in the export (D2) | Part 1A-R recommendation |
| Duplicate finish | A second Finish after save no longer replaces "Run saved" with an error | Code review |
| Safeguards | Partial runs (derived from samples): no average pace, an explanation, no whole-run pace or distance scoring, not used for comparisons. Slower than 30 min/km is never shown (D3) | Part 1A-R quality model |

Reference revisions (verified in Part 1A-R): OpenTracks `fa46ac6f…` (Apache-2.0), FitoTrack
`b60eb9d5…` (GPLv3), OsmAnd `5bfbc737…` (GPLv3 with exceptions), GPSLogger `cac8114a…` (GPLv2).

## 2. Licensing

- No source was copied from any project. The request settings (high accuracy, no batching delay)
  and the exemption flow are platform API usage patterns, written independently against the
  Android SDK.
- OpenTracks (Apache-2.0) could have been reused with its notice, but its recorder depends on its
  own service, track and settings model; adapting it would cost more than the small platform calls
  needed here. No Apache notice is therefore required.
- FitoTrack, OsmAnd and GPSLogger (GPL) were used only for behaviour and design, never code.
- No dependency was added. `LocationManagerCompat` (androidx.core) was not used: on API 31+ the
  platform `LocationRequest.Builder` gives the same request directly, and API 28–30 keep the
  existing `requestLocationUpdates(provider, 1000, 0, …)`.

## 3. Provider decision

- **Default: `GPS_PROVIDER`.** This is what OpenTracks, FitoTrack and GPSLogger default to. It works
  on API 28 and on phones without Google Play services, and it isolates the engine fixes from a
  provider change, so physical results can be attributed.
- **Testing choice: platform `FUSED_PROVIDER` (API 31+).** Settings › Diagnostics › Find recording
  troubleshooting reports › "Use Android fused provider next run". It needs no library; on Google
  phones it is usually backed by Google's fused location. If it is missing or registration fails,
  the recorder falls back to GPS and records why.
- **Not assumed:** that fused location overrides Battery Saver or OEM restrictions. Battery Saver
  location modes restrict both. The physical plan compares the two providers under the same
  conditions before any default change.
- **No Google Play services dependency.** A GMS `FusedLocationProviderClient` would need owner
  approval and a justification that the platform provider does not provide; there is none yet.

## 4. Defects resolved (code level)

| Id | Defect | Resolution | Evidence |
|---|---|---|---|
| Late batch | `missingFix` raised the barrier to receipt time and receipts over 10 s old were rejected, so a batch released after the screen was off was discarded (25 Nov) | Observation-time barrier; ordered late admission; late flag for live decisions | `LateEvidenceReplayTest` (8 tests), updated contract and Java suites |
| D1 | Wake lock renewed only after expiring | Renewed every 10 min, non-reference-counted, released on all paths | Code review; device check in the physical plan |
| D2 | No process-exit diagnostics | `ApplicationExitInfo` (API 30+) in the export | Export review on device |
| D3 | 459:15/km average pace | Pace hidden for partial runs and above 30 min/km | `RecordingCoverageTest`; shared summary |
| D4 | Location power-save mode not recorded | In heartbeat, events and export; warning on Record | Heartbeat test; device check |
| Provider disabled | Empty `onProviderDisabled` | Event plus explanation to the runner | Device check |
| Stale callback | A queued callback could reach a later recording | Per-registration fence (the engine also rejects pre-session fixes) | Replay `fixesObservedBeforeTheSessionStartedAreRejected` |
| Duplicate finish | Second Finish replaced "Run saved" with an error | Returns when nothing is left to finish | Code review |

**Not resolved:** the 30 November loss itself. That was callback starvation: no fixes were delivered
for 38 minutes. The engine cannot recover evidence that was never delivered. The changes make such a
run honest (partial, no pace, the gap dated correctly) and make its cause diagnosable.

## 5. Remaining hypotheses (30 November)

1. Battery Saver's location mode stopped GNSS with the screen off (most consistent: Battery Saver was
   on, the exemption was not granted, and delivery stopped almost completely).
2. Samsung app sleeping or background limits.
3. Android 17 app memory limits or another process event (the new process-exit reasons will show it).
4. A registration lost silently (now visible through provider and registration events).

The heartbeat, with `screen`, `saver`, `locationSaver`, `idle`, `wake` and `exempt` every minute,
separates "app awake but no location" from "app suspended".

## 6. Diagnostics added

- **Device-state events:** the full state at start; then `screen_on` and `screen_off`,
  `power_save_on` / `off` with the location mode, `device_idle_on` / `off`.
- **Recording events:** `wake_lock_acquired`, `wake_lock_expired`, `wake_lock_released`;
  `location_registered_gps` or `_fused`, `location_registration_failed_*`,
  `location_fused_unavailable`, `location_provider_enabled` / `disabled`.
- **Heartbeat (troubleshooting format version 2):**
  - one entry a minute for the whole run, at most 180;
  - when full, every second entry is dropped and the interval doubles;
  - each entry holds callbacks, accepted fixes, time since the last callback and the device state.
- **Export (diagnostic format version 3 on Android):** location power-save mode, exemption decline,
  provider preference, manufacturer, and the last five process-exit reasons (reason, status,
  importance, time and short system description).
- **Privacy:** everything stays local, has no coordinates and is reviewed before export. The
  existing 12-attempt retention and the 4 KB export allow-list test still apply.
- **Correction to Part 1A-R:** the 15-second checkpoints overwrite one file per attempt, so the old
  exports have no heartbeat timeline. The review was corrected in place.

## 7. Permissions and dependencies

- **Added:** `android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` (normal permission). It is
  only used when the runner taps "Allow" on the readiness card. `AppPrivacyTest` now requires it.
- **Unchanged:**
  - no background location permission;
  - no network location;
  - no Google Play services;
  - no new library.
- **Foreground service types are unchanged:** location, plus connected device when using a
  heart-rate monitor.
- **Not done:** no automatic restart and no alarms. These would bypass OS restrictions, and Part 1C
  must decide them separately.

## 8. Tests

Run locally:

| Suite | Result |
|---|---|
| `:sharedDomain:jvmTest` | 643 passed (includes `LateEvidenceReplayTest`, `RecordingCoverageTest` and the heartbeat test) |
| `:sharedStorage:jvmTest` | 688 passed |
| `:sharedUi:testDebugUnitTest` | 40 passed |
| `:domain:test` | all suites passed, including `GpsReliabilityTestSuite` 46,316 checks |
| `:app:compileDebugKotlin` and the androidTest compile | passed (API 36 SDK, minSdk 28) |
| `scripts/format-code.py --check` | passed |

Replay coverage:
- a ten-minute late batch;
- an entirely old batch, which stays not live and has no pace;
- the 30 November starvation shape (2,285 s);
- a gap inside a batch, which is not bridged;
- duplicate redelivery;
- pre-session fixes;
- the pause boundary with late and paused fixes;
- late fixes excluded from auto-pause;
- a heartbeat over a ten-hour run;
- coverage: continuous, starvation, 90 s versus 300 s gaps, pause, and no samples.

Assertions that encoded the receipt barrier were changed to assert the corrected behaviour. Each
still checks:
- no bridging across more than 15 s;
- discontinuity marking;
- no live pace from late evidence;
- recovery wording.

Rejection of pre-session fixes is now tested on its own.

Not run here:
- instrumented Android tests (no emulator run, to avoid unnecessary CI);
- iOS: Kotlin/Native compile is skipped on Linux, so iOS compiles only on macOS CI. iOS source is
  unchanged. It uses `qualifyDelivery`, `accept`, `missingFix` and the troubleshooting snapshot,
  whose signatures are unchanged. The snapshot's new heartbeat field has a default.

## 9. Physical acceptance plan

Install a test build from this branch on the Galaxy S24 (Android 17). For each run:
- carry Samsung Health on the same phone as the reference;
- keep the screen locked in a pocket, outdoors, for 30–45 minutes;
- export Race Day Dreams diagnostics afterwards.

| Order | Condition | Pass |
|---|---|---|
| 1 | Battery Saver **off**, exemption **allowed**, GPS provider | Distance within 3% of Samsung Health; no gap over 15 s; heartbeat shows continuous callbacks |
| 2 | Battery Saver **on**, exemption allowed, GPS provider | Either complete, or an honest partial run with the gap dated and the heartbeat showing why (`saver=on`, `locationSaver`) |
| 3 | Battery Saver off, exemption **declined**, GPS provider | As 1, or a diagnosable gap |
| 4 | Repeat 1 and 2 with the fused provider | Compare with 1 and 2; change the default only on a clear difference |
| 5 | A 2-hour run, Battery Saver off | Wake lock held throughout (no `wake_lock_expired`); battery use noted |
| 6 | Pause from the notification mid-run, then resume | Distance before the pause kept; no movement counted while paused |

Then, as Part 1A planned:
- another Android family (Pixel, then Xiaomi);
- a non-GMS phone where feasible;
- iPhone background with Low Power Mode;
- permission changes;
- interrupted-run recovery.

## 10. Part 1C requirements (not started)

- **Persisted quality state:** Measured / Partial / Time only / Legacy, with reconciliation as a
  separate relationship. Add the single-gap-over-5-minutes rule, which needs pause events. Exclude
  acquisition time.
- **Eligibility everywhere a run feeds:**
  - milestones, training load, Run Analysis splits, baselines and progression;
  - Health Connect export of partial runs.
- **"Time only" runs:** allow saving a run with fewer than two GPS points (today it cannot be
  saved; the store and finalisation both require two points).
- **Flush on finish:** request a location flush before Finish (API 31 `requestFlush`) so a pending
  batch is not lost.
- **Late fixes across pauses:** decide whether a fix observed before a pause but delivered after the
  resume should be admitted. It is still rejected.
- **iOS:** surface the coverage notice in the Apple history screen beyond the shared summary, and
  run an iOS physical pass.

## 11. Limitations and rollback

- **Live display after a late batch.** Distance jumps when a late batch arrives, and split cues
  ("N kilometres recorded") may follow immediately. Pace cues are not affected.
- **Partial detection.** It is derived and conservative. It cannot tell a long gap inside a long run
  from a pause unless moving time excludes the pause.
- **Readiness card.** It appears on Record for anyone not exempt who has not declined. UI tests and
  screenshots may shift below it.
- **Rollback:**
  - revert `360d6106` (Android and safeguards) and `3f3bab6c` (engine) independently;
  - no stored format changed except the troubleshooting file (version 2, read tolerantly) and the
    export (version 3), so reverting leaves user data valid;
  - a remembered decline lives in the `recording-readiness` preferences;
  - the provider choice lives in `run-sensors` › `location-provider`.
