# Part 1A-R — Independent verification and technical design challenge

Reviewer: Claude (independent of the Part 1A author). Date: 1 December 2026.
Branch `feature/0.19-running-reliability`. Reviewed checkpoint `e48bcb43176c345786ab54cf9e7597feb1b20ddd`.
Baseline `59c71874d92765ad922c49c3c8121490e22606d8` (0.18.0-test1 / 31).

This review does not replace or edit Codex's Part 1A documents. It checks them against source and
official documentation and challenges their conclusions. It does not change production code.

## 1. Executive summary

**Decision: HOLD FOR EXPERIMENTAL EVIDENCE** for the Android provider architecture and the
provider-restart design. A defined set of provider-independent changes (section 9) is technically
justified now and may proceed when you approve it.

- **Research quality.** The Part 1A research is careful and mostly accurate. Every upstream claim that
  bears on the architecture decision held up at the pinned revisions. Two claims are materially
  incomplete:
  - GPSLogger does more than "offer guidance". It declares `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` and
    launches the direct exemption dialog.
  - The design treats Google Play policy as a constraint. Race Day Dreams is distributed today as a
    signed APK on GitHub, not through Play.
- **What the evidence shows on 30 November.** It shows that location did not reach the app for most of
  the run. It does not show why. Nothing in Option A's provider hardening (rebind on silence, generation
  fencing, late-evidence acceptance) is shown to recover deliveries that Android never makes.
  - The Battery Saver location modes documented for Android disable GPS, or all providers, while the
    screen is off, whatever the foreground service is doing.
  - Under those modes, no app-side rebind can help.
  - Under the throttling mode, or a Samsung-specific restriction, the provider choice might matter.
    That is exactly what has not been measured.
- **Choosing Option A is premature, not wrong.** The choice is mainly justified by lower complexity and
  by fixing the late-batch defect, which did not cause the 30 November loss. The decision should wait
  for one inexpensive experiment.
  - The experiment compares `GPS_PROVIDER` with the platform `LocationManager.FUSED_PROVIDER` (API 31+).
  - On Google-services phones it is typically backed by Google's fused location (an implementation detail to confirm on the S24), with **no new dependency**.
  - The comparison runs on the Galaxy S24 under the Battery Saver and battery-optimisation matrix.
- **The evidence needed may already exist.** The 30 November diagnostic export holds timestamped
  `gps_lost` and status events and about 15-second checkpoints written by the app's one-second ticker.
  Their spacing during the 38-minute gap separates:
  - **Android withholding location from an awake app:** checkpoints continue throughout the gap.
  - **The app itself being asleep or suspended:** checkpoints stop during the gap.

  Obtain that file before any new build.

  > **Correction (Part 1B, 1 December 2026).** This claim is wrong. Checking `RecordingDiagnostics`
  > and `RunRecordingService.checkpointDiagnostics` showed that the 15-second checkpoints overwrite a
  > single file per recording attempt: only the newest snapshot survives. They add nothing to the
  > event timeline, which keeps the first 32 and the last 224 events: status changes, sampled
  > callbacks and service events. The 30 November export therefore cannot show whether the app was
  > awake during the gap, unless sampled events happen to fall inside it. Part 1B adds a bounded
  > heartbeat (every minute, the whole run, at most 180 samples) with the screen, Battery Saver,
  > location power-save, Doze, wake-lock and exemption state, so future exports can answer this.
- **Thresholds.** Several of Codex's thresholds are engineering judgement presented with more
  confidence than the evidence supports:
  - the 120-second late window;
  - rebind after 60 seconds of silence, with a 120-second cooldown and two attempts;
  - the 95%, 90% and 60-second coverage classes.

  Section 6 recommends simplifications. In particular, replace the 120-second age window with
  ordering-based admission, and defer silence-triggered rebind until an experiment shows that it helps.
- **The recording-quality model is directionally right.** It is too elaborate for 0.19. Section 7
  proposes three durable states plus the legacy state, with "reconciled" kept as a separate relation.
  Downstream eligibility rules apply only to the partial state. Short-run and acquisition-time
  false positives must be designed out.

## 2. Verification of the checkpoint and scope

| Check | Result | Method |
|---|---|---|
| Branch head equals Codex checkpoint | Verified, `e48bcb43` | `git fetch`; `git rev-parse origin/feature/0.19-running-reliability` |
| Parent is the published baseline | Verified, `59c71874` | `git log`; merge-base |
| Documentation-only | Verified: `CONTINUE_CODEX.md` plus four files under `docs/reliability-0.19/` (265 insertions, 1 deletion) | `git diff --stat 59c71874 e48bcb43` |
| No PR and no CI exposure | Verified: no PR for the branch; workflows run on PRs and pushes to `main` or tags only | GitHub REST; `.github/workflows/*.yml` triggers |
| 0.18 recorder equals 0.17 recorder | Verified independently: no diff in `app/.../recording`, `sharedDomain/.../recording` or the iOS recorder between `ce2efe68` and `59c71874` | `git diff --stat` |

## 3. Independent findings matrix

Severity is the impact on the 0.19 decision if the claim were wrong.

| # | Codex claim | Verdict | Evidence | Severity | Recommendation | Acceptance requirement |
|---|---|---|---|---|---|---|
| 1 | 30 Nov shows starvation at the recorder boundary; cause open | **Verified** | Aggregates in the brief; `LocationSource.kt` registers `GPS_PROVIDER` on the main looper; zero late or batched callbacks recorded | High | Retain | Time-aligned events (section 8) |
| 2 | Battery Saver and exemption values are export-time only | **Verified** | `DiagnosticReport.kt` reads `isPowerSaveMode` and `isIgnoringBatteryOptimizations` once, at export | Medium | Retain | Record at start, on each change, and at finish |
| 3 | Provider enabled/disabled callbacks are empty | **Verified** | `LocationSource.kt` `onProviderDisabled(...) {}` | Medium | Retain; log both as events | Event present in a fake-provider test |
| 4 | Receipt gate (>10 s) and receipt-time loss barrier discard valid late contiguous fixes | **Verified (code); reproduced synthetically (#54)** | `RunMetricsEngine.qualifyDelivery`, `missingFix`, `lost()` | High for 25 Nov; **not the cause of 30 Nov** (zero late callbacks) | Retain the fix, re-scoped (section 6) | Replay of the #54 shapes |
| 5 | Two accepted points let a severely partial run save as a normal activity | **Verified** | `RecordingStore.finish` and `SqliteRecordingFinalisation` both `require(points.size >= 2)`; no completeness field | High (data integrity) | Retain; minimal durable flag (section 7) | 30 Nov reconstruction excluded from distance and pace consumers |
| 6 | The 30-minute timed wake lock is retried by the ticker; a suspended ticker can defeat it | **Verified, understated** | `RunRecordingService.kt`: `acquire(30 min)`; ticker re-acquires only `if (wake?.isHeld == false)`, i.e. **after** expiry. Codex mentions this only in passing | Medium | Amend: renew before expiry; record a lock-state event | Renewal unit test; physical run longer than 30 min |
| 7 | OpenTracks: native GPS, high accuracy, no batching, untimed lock, sticky resume | **Verified** | `GpsInternal.java` lines 64/101–103 (`LocationRequestCompat`, `QUALITY_HIGH_ACCURACY`, `setMaxUpdateDelayMillis(0)`, `handler::post`); `SystemUtils.java:92` untimed `acquire()`; `TrackRecordingService` `START_STICKY` + `resumeTrack` (lines 156–159), FGS location + connected device | — | Retain | — |
| 8 | FitoTrack: native GPS 1 s/0 m, last-known within 10 s, 4-hour lock | **Verified** | `GpsComponent.kt:44` `MAX_LAST_KNOWN_LOCATION_AGE_MS = 10_000L`; `RecorderService.kt:274` `acquire(4 h)` | — | Retain | — |
| 9 | OsmAnd: selectable native or GMS helper; GMS high accuracy keeps the newest location; a 180 s gap starts a new segment; `START_REDELIVER_INTENT` | **Verified** | `GmsLocationServiceHelper.java:52–62`; `SavingTrackHelper.java:602`; `NavigationService.java:146,193` | — | Retain | — |
| 10 | GPSLogger: GPS, network, passive and platform `FUSED_PROVIDER` (API 31+); re-registers on provider change; no continuous lock; "checks the allowlist and offers guidance" | **Partially verified** | `GpsLoggingService.java:808,816`; no `newWakeLock` in the app sources. **But** the manifest declares `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` and `ACCESS_BACKGROUND_LOCATION`, and `GpsMainActivity.java:501–504` launches `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Medium (the exemption decision) | Amend the research | — |
| 11 | No reviewed recorder replays late batches | **Verified, and more significant than stated** | None of the four accepts fixes older than a freshness bound; OsmAnd's GMS path keeps only `getLastLocation()` | Medium | Amend: the late-window design is **novel**; justify it by measurement, not upstream practice | Measured batch shapes on the S24 |
| 12 | Licensing: Apache code reusable with notices; GPL code not | **Verified** | OpenTracks `LICENSE` Apache 2.0; FitoTrack `LICENSE.txt` GPLv3; OsmAnd GPLv3 with exceptions; GPSLogger GPLv2 (`LICENSE.md`); Race Day Dreams MIT | High if wrong | Retain | — |
| 13 | Battery Saver modes include GPS off or all off when the screen is off; foreground-only spares FGS | **Verified (official)** | `PowerManager` reference: `LOCATION_MODE_GPS_DISABLED_WHEN_SCREEN_OFF` (1), `ALL_DISABLED_WHEN_SCREEN_OFF` (2), `FOREGROUND_ONLY` (3), `THROTTLE_REQUESTS_WHEN_SCREEN_OFF` (4, API 29) | High | Retain; record `getLocationPowerSaveMode()` | Mode recorded on the S24 |
| 14 | No general API 37 rule explains the incident | **Verified, with omission** | Android 17 all-apps changes introduce RAM-based **app memory limits** that can kill apps, identifiable through `ApplicationExitInfo` ("MemoryLimiter:AnonSwap") | Medium | Amend: add `ApplicationExitInfo` to diagnostics | Exit reasons recorded per recording |
| 15 | Play limits direct exemption requests, so the design offers a settings link only | **Owner decision required** | Race Day Dreams is distributed as a signed GitHub APK, not through Play today. GPSLogger (F-Droid and Play) uses the direct request. Play's exemption policy applies only if Play distribution is planned | Medium | Owner decision (section 10) | Distribution plan stated |
| 16 | Option A: harden native LocationManager | **Unsupported as a final choice; supported as the default until measured** | Sections 4–5 | High | Hold (section 5) | Provider experiment E2 |
| 17 | Provider rebind after 60 s silence, 120 s cooldown, two attempts | **Unsupported by evidence** | No upstream rebinds on silence (GPSLogger re-registers on provider enable/disable only). Under modes 1 and 2, rebind cannot work. Restarting GNSS repeatedly may cost a fresh fix acquisition | Medium | Defer; re-register on provider-enabled, interactive-state and power-mode events instead | Experiment showing silence recovered by re-registration |
| 18 | 120 s archived late-evidence window | **Engineering judgement; replace** | Section 6 | Medium | Amend to ordering-based admission | Replay suite |
| 19 | Coverage classes 95%, 90% and 60 s | **Engineering judgement; false-positive risk** | Section 7 | Medium | Amend (simplify; exclude acquisition) | Boundary fixtures for short runs |
| 20 | Durable quality metadata plus a backup format change | **Partially supported** | Raw points can be pruned (`SqliteDetailRetentionRepository`), so derived quality is not always recomputable; the full field list is disproportionate | Medium | Amend: minimal typed fields, additive migration | Upgrade and old-backup round-trip tests |
| 21 | Implementation order 1B provider, then 1C quality, then 1D physical | **Partially supported** | Physical evidence comes last, after the expensive provider work | High | Amend (section 9): diagnostics and experiments first | — |

### Additional defects or omissions found in this review

- **D1 · Wake-lock renewal happens only after expiry** (confirmed code, impact unknown). The window
  between expiry and the next tick depends on the CPU staying awake. Renew at about 25 minutes, or use a
  non-expiring lock released on every terminal path, as OpenTracks does.
- **D2 · No process-exit diagnostics.** `ActivityManager.getHistoricalProcessExitReasons` (API 30+) is
  not recorded. On Android 17 the new memory limiter is a fresh way for apps to be killed.
- **D3 · Average pace has no plausibility guard.** `sharedRecordedElapsedPace` divides elapsed time by
  any positive distance, which is how 459:15/km appeared. Codex's design covers this under "hide
  average", but it is a standalone, low-risk fix.
- **D4 · The diagnostic report does not record the location power-save mode**, the one value that
  directly answers "did Battery Saver disable GPS with the screen off".
- **D5 · Distribution context.** Statements about Play policy should be conditional; the app is not on
  Play.

## 4. Independent assessment of the two incidents

| Category | 25 November (0.16.0-test1) | 30 November (0.17.0-test1) |
|---|---|---|
| **Confirmed application defects** | Receipt-time barrier and >10 s freshness gate reject ordered late fixes (code). The two-point finish saves partial runs as normal activities | Same finish defect (D3 pace display). Wake lock renewed only after expiry (D1). Power state and provider changes not recorded (D4, finding 3) |
| **Confirmed diagnostic observations** | None (ordinary backup only: 1,511.6 m, 32:57; moving time equals elapsed, so no pauses) | 32 callbacks in 4,227 s; 25 accepted; 7 jump rejections; longest callback gap 2,285 s; zero late or batched callbacks; zero staging failures; Battery Saver on and no exemption **at export** |
| **Reproducible synthetic mechanisms** | Late 30 s batches reproduce about 26% recovery (#54 replay) | None reproduces it. Late batching is ruled out because no late or batched callbacks were seen |
| **Probable root cause** | Undetermined: late batching, or no delivery as on 30 Nov | **Delivery suppressed while the screen was off**: most consistent with Battery Saver modes 1, 2 or 4, or a Samsung restriction on an "Optimised" app. Not proven |
| **Alternative explanations** | No callbacks; weak signal; jump rejections | (a) CPU suspended through the wake-lock expiry window with the provider idle; (b) a main-looper stall, but this would produce **late** callbacks, and none were seen, so unlikely; (c) process death and restart, unlikely because the run finished normally without a recovery prompt; (d) a provider-internal fault on API 37; (e) environment, unlikely over 38 minutes with Samsung Health recording 11 km on the same phone |
| **Evidence still required** | The run's GPX or raw archive, if still on the phone | (1) The **full** diagnostic event list from the 30 Nov export: timing of `gps_lost`, `gps_weak` and checkpoints during the gap. (2) `getLocationPowerSaveMode()` on that phone. (3) Screen interactive and lock timeline. (4) `ApplicationExitInfo` history |

**Could the app have starved its own callbacks?** Each candidate was checked against the evidence:

- **Main looper.** A blocked main thread queues the platform's deliveries and releases them late, so
  they would carry old observation times. The diagnostics count late fixes (age over 10 s) and found
  none. A 38-minute block would also very likely end in an ANR or a watchdog kill. Unlikely.
- **Service lifecycle.** A killed or restarted service would leave an "interrupted recording" for
  explicit recovery, not a normally finished activity. Unlikely, but `ApplicationExitInfo` would settle
  it.
- **Provider registration.** It was registered once and never removed until finish. A registration lost
  silently is not shown by any evidence, but it can't be excluded until provider callbacks are logged.
- **Wake lock.** On its own this does not stop GNSS delivery, because `system_server` delivers the
  locations and wakes the app. It could matter only together with a provider that is not producing
  fixes. Investigate with the checkpoint cadence (corrected in Part 1B: the old exports keep no
  checkpoint cadence; the new heartbeat records it).

## 5. Architecture: Options A–D

| Effect | A · Harden native | B · GMS FLP preferred, native fallback | C · External recorder | D · Controlled provider comparison first |
|---|---|---|---|---|
| **Directly prevents missing deliveries** | Only if the cause is app-side (lock, registration). Cannot defeat power-save modes 1 and 2 | Possibly, if Samsung or the throttle mode treats Google Play services' fused provider differently from a third-party `GPS_PROVIDER` client. Unproven | No reviewed recorder shows this | **Identifies which of A or B can prevent it, before committing** |
| **Recovers delayed evidence** | Yes (late admission) | The same engine work is needed; FLP batches and may reorder | Varies; none replays late fixes | Neutral |
| **Detects and reports failures** | Yes (events, readiness) | Yes | Varies | Yes; the diagnostics are the experiment |
| **Protects downstream data** | Yes (quality gate) | The same gate is needed | Large migration risk | Neutral |
| **Cannot fix the observed incident** | Rebind and fencing when the OS disables providers | FLP when all providers are disabled with the screen off (mode 2) | All | — |

**Is A supported?** It is supported as the default code path, because it is the existing behaviour on
API 28 and on devices without Google services. It is **not** supported as the final answer to the
30 November failure. Codex's comparison weighs complexity and dependencies credibly, but the
reliability column for B rests on assumptions on both sides.

**Recommended path: D, scoped narrowly, then A with an optional fused provider if D shows a benefit.**

- **E2 (provider comparison).** A test-only build adds a hidden developer setting that chooses
  `GPS_PROVIDER` or the platform `LocationManager.FUSED_PROVIDER` (API 31+; on Google-services phones
  the platform fused provider is typically backed by Google Play services).
  - No Google Play services dependency is added, and API 28 is untouched (native only).
  - Only one provider is active per run. Running providers concurrently would change GNSS behaviour.
- **If E2 shows a repeatable improvement under Battery Saver or Optimised settings:** ship the platform
  fused provider as preferred on API 31+ Google-services devices, with native as the fallback and on
  API 28–30.
- **The GMS `FusedLocationProviderClient` library (true Option B)** stays out of scope unless platform
  fused proves inadequate. It would add a dependency, needs an explicit owner decision, and must be
  re-verified for API 28.
- **Reject Option C.** There are licence barriers (GPL), coupling, and no evidence that it would fix
  the failure.

## 6. Threshold assessment

| Threshold | Origin | Appropriate? | Failure modes | Alternative | Calibration and tests |
|---|---|---|---|---|---|
| About 1 Hz request (1 s, 0 m) | Existing code; FitoTrack and GPSLogger 1 s; OpenTracks user-set | Yes | Battery on long runs (acceptable for running) | Keep. Set `maxUpdateDelay` to 0 on API 31+ (as OpenTracks does) to discourage batching | Battery A/B on the S24 |
| 10 s live freshness | Existing `GPS_FIX_STALE`; FitoTrack 10 s last-known | Yes, **for live use only** (pace, cues, auto-pause) | Slightly late but valid fixes drop out of live pace (acceptable) | Keep | Existing `receiptQuality` tests, moved to live-only |
| 120 s archived late window | Engineering judgement (covers 16–60 s synthetic batches) | **No (arbitrary)**. A 2–5-minute OEM batch would still be lost; staleness doesn't matter for archived evidence that is ordered and inside the session | Batches longer than 120 s; clock skew | **Admit by order, not age:** accept any fix with `elapsedRealtimeNanos` after session start and the last hard boundary (pause, resume, epoch), newer than the committed watermark, before the seal, and passing accuracy and speed checks. Keep a sanity cap only for impossible ages (for example older than the session) | Replays: 12/16/20/30/60/180/300 s batches; cached pre-start fix; post-pause fix |
| 15 s observation-gap segmentation | Existing code (`RunMetricsEngine`) | Yes. Conservative and consistent with "never fabricate" (a 15 s gap at 6 min/km is about 42 m unbridged) | Urban canyons fragment runs, losing tens of metres per gap | Keep 15 s. **Do not** adopt OsmAnd's 180 s, which is a display segment rather than a no-bridge rule | Tunnel and canyon replay; measure total loss over 3% on real urban runs |
| Rebind after 60 s silence; 120 s cooldown; at most 2 attempts | Engineering judgement | **Not justified yet.** Ineffective under power-save modes 1 and 2; may reset GNSS acquisition; adds race conditions with pause and finish | Pointless churn in long tunnels; restart cost; generation bugs | Re-register on `onProviderEnabled`, on the screen becoming interactive, and on power-save mode changes. Log silence only. Add silence rebind only if an experiment shows a re-registration restoring delivery | E2/E3 variant: one manual re-register during silence, compared |

The no-fabrication principle is kept by all of the above. Late fixes must not:
- replay coaching cues, because cues are driven by receipt-fresh fixes only;
- advance structured steps, because the live cursor uses live distance only and late distance changes
  the archive only;
- cross pause boundaries, because admission requires the fix to come after the last hard boundary.

Codex's invariants 3–5 already state this. They are sound and should be kept as written.

## 7. Recording-quality model

**Codex's six states are too many for 0.19.** "Minor interruptions" and "Complete" lead to the same
downstream treatment in every consumer row of Codex's own table, so the distinction belongs in display,
not eligibility. "Reconciled" is a relationship between records, not a quality level; Codex's contract
already models it separately.

Recommended durable states:

| State | Definition (initial) | Downstream |
|---|---|---|
| **Measured** | Uncovered moving time is at most `max(120 s, 10% of moving time)`, and no single uncovered span exceeds 5 minutes | Normal |
| **Partial** | Anything worse, but with at least 2 usable points | Kept and shown with a coverage banner and observed distance. **Excluded** from automatic PBs, pace baselines and adaptive pace inputs, and from distance achievements. Shoe mileage and weekly volume: owner decision (section 10) |
| **Time only** | Fewer than 2 usable points, or explicitly chosen by the athlete | Duration only; no distance or pace |
| **Legacy** | Recorded before 0.19 | Current behaviour unchanged |

Why these definitions avoid false positives:
- **Acquisition time is excluded.** Time before the first qualified fix is not "uncovered" when the
  athlete started before GPS was ready. Show it as "waiting for GPS", which removes the short-run false
  positive that Codex's "acquisition counts as uncovered" rule would create.
- **Short runs.** A 5-minute run under Codex's 95% rule fails with 16 s of acquisition. The absolute
  120-second floor fixes this.
- **Urban environments and tunnels.** Gaps under 15 s are not uncovered. A 2-minute tunnel in a 40-minute
  run remains "Measured", because the distance is honestly lower by the unrecorded tunnel only.
- **Pauses.** Manual pauses and positively detected auto-pauses are excluded from moving time.
  Unsupported time never becomes a pause (Codex's rule, kept).
- **Walking and intervals.** Fixes keep arriving while standing still, so coverage is unaffected.
- **Delayed callbacks.** These are covered by ordering-based admission, so they count as covered.
- **Process interruption.** The recovered prefix is classified by the same rules over its observed span.
  The unknown tail is noted, not counted as moving time.
- **Imported activities.** No quality is assigned; keep provider semantics.

**Persistence.** A durable field is needed, because raw points can be removed by the retention cleanup
and backups must carry the decision. It should be proportionate:
- one nullable enum column plus covered and uncovered seconds, in an additive migration;
- an optional field in the backup.

On downgrade, an older version ignores the field and counts partial runs as before. For a test-channel
app that is an acceptable rollback; the design's "fail safely in older versions" contract is
over-specified here.

- **Upgrade:** legacy rows are NULL, so behaviour is unchanged.
- **Rollback:** the field is ignored and the data is kept.
- **Restore of a new backup into an old app:** the extra field is ignored, as long as old readers are
  tolerant of unknown keys. **Verify the current backup reader rejects nothing.**

Codex's downstream table is otherwise sound:
- reconciliation must be reversible and keep both source records;
- no automatic Health Connect or HealthKit write-back for partial runs;
- partial native records must not win the duplicate review by priority alone.

## 8. User experience

- **Readiness before Start.** Show a non-blocking line in the existing Record card style ("Battery Saver
  may stop GPS while your phone is locked"), with an optional settings action and Start always
  available. This matches the 0.18 design standards (one prominent action; secondary actions as rows).
- **Live interruption.** Use one debounced state change in the notification and on screen per episode
  ("No location updates for 2 min · time still recording"). Name the observed fact, never the assumed
  cause, unless the power-save mode or provider state was actually recorded.
- **Incomplete results.** Show the banner and observed distance, hide the average pace, and lead with
  "Compare with an imported run". Codex's proposal is appropriate; keep it within the existing Material 3
  components (Panel, ActionRow, PrimaryAction).
- **Battery exemption.** Officially, `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` needs the
  `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` permission. Play restricts it to accepted use cases, but Race
  Day Dreams is not on Play.
  - **Recommendation:** start with a settings link (no permission change), as Codex proposes.
  - **Your decision:** whether to add the direct request, which GPSLogger uses, if E1 shows that the
    exemption matters.
  - Users keep control in all cases.

## 9. Revised sequence (smallest effective solution)

| Step | Content | Why first | Risk |
|---|---|---|---|
| **E0 (no build)** | Obtain the **full** 30 Nov diagnostic JSON (first 32 and last 224 events, checkpoints). On the S24, read the Battery Saver location mode in the location settings, or with `adb shell dumpsys power` if USB is available | May settle whether the app was awake during the gap | None |
| **E1 (0.18 as is)** | S24 matrix B then A (Battery Saver off/on, Optimised), 15–20 min locked-pocket walks, 2 repeats each. Run C and D only if A starves. Export diagnostics each time | Tests whether Battery Saver reproduces starvation using the published build | None to users |
| **1B-0 diagnostics build (small, test channel)** | Record the power-save mode, `isPowerSaveMode`, the exemption, interactive state, provider enabled/disabled, wake-lock events, `ApplicationExitInfo`, and checkpoint heartbeat, at start, on change and at finish. Plus the **E2 developer switch** (`GPS_PROVIDER` or platform `FUSED_PROVIDER`) | Turns every later run into evidence; the provider choice decided by data | Low: no change to recording semantics |
| **1B-1 (parallel, provider-independent)** | Pace plausibility guard (D3); wake-lock renewal before expiry (D1); ordering-based late admission in `RunMetricsEngine` with live-only freshness; minimal quality states and eligibility gate | Confirmed defects; architecture-neutral | Medium (engine); mitigated by replay tests |
| **1B-2 (after E1/E2 results)** | Provider policy: native only, or fused preferred plus native fallback; event-driven re-registration | Decided by evidence | Medium |
| **1C** | Readiness, live and incomplete UX; reconciliation | Builds on 1B-0 states | Medium |
| **1D** | Physical acceptance (section 11) | — | — |

Changes that must ship together:
- late admission with the live-only freshness split;
- the quality state with the eligibility gate;
- the diagnostics schema with its export.

Reuse:
- the `RunTroubleshooting` event ring;
- `PhysicalRunSessions` duplicate review;
- the existing interrupted-recording recovery;
- the 0.18 Panel, ActionRow and PrimaryAction components.

Avoid:
- a callback queue and reorder subsystem beyond sorting each delivered list and a watermark;
- generation fencing until re-registration exists;
- separate "soft" and "hard" discontinuity tables. One event type with a reason is enough.

## 10. Outstanding owner decisions

1. Approve the E0/E1 experiments with the published 0.18 build, and a test-channel 1B-0 diagnostics
   build including the hidden provider switch.
2. Whether a direct battery-exemption request (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` permission) is
   acceptable while distribution is GitHub-only.
3. Whether partial runs count toward **shoe mileage** and **weekly volume** as observed lower bounds, or
   are excluded.
4. Whether the GMS fused library is ever acceptable. The recommendation is no, unless the platform fused
   provider proves inadequate.
5. The quality model: three states plus legacy (recommended) or Codex's six.

## 11. Focused testing requirements

- **Shared replay (JVM):**
  - #54 batch shapes (12–300 s): recovered distance within 0.1% of the continuous reference.
  - Cached pre-start fix rejected.
  - Post-pause late fix rejected for the paused interval.
  - Post-finish fix rejected.
  - Live cues and the step cursor unchanged by late fixes.
  - 30 Nov shape classified Partial, with no pace or PB.
  - Boundary fixtures at the 120 s and 10% limits, and a 5-minute run with 16 s of acquisition.
- **Android focused instrumentation:** wake-lock renewal; provider enable/disable events; diagnostic
  fields present; quality round-trip through backup and restore and an old backup. **No new CI matrix
  jobs**; use the existing API 28/35/36 gate once at the release candidate.
- **Physical, mandatory for 0.19:** the S24 A/B matrix on the 0.19 candidate, 2 runs each, open sky,
  locked pocket:
  - Case B (Battery Saver off) within 3% of a measured route, with no unexplained gap over 30 s.
  - Case A: either the same result, or a pre-run warning plus a Partial classification, with no
    fabricated distance.
  - Battery within 15% of 0.18 per hour.
- **Physical, desirable:** Pixel, Xiaomi, a device without Google services, and iPhone Low Power Mode.

## 12. Residual uncertainties

- The cause of the 30 Nov starvation is not proven. Every conclusion above about provider choice is
  conditional on E0–E2.
- Whether Samsung treats `FUSED_PROVIDER` differently from `GPS_PROVIDER` under Battery Saver is
  unknown; no public source settles it.
- Whether the 25 Nov run was late batching or starvation is unknown, and may never be known without its
  raw archive.
- Energy cost of the platform fused provider at high accuracy on the S24: unmeasured.
- Official documentation was checked for `PowerManager` and the Android 17 behaviour changes only.
  Other Codex links (Play policy pages, Apple documentation) were not re-fetched in this review.

## 13. Method and limitations of this review

- **Source inspection:**
  - this repository at `e48bcb43` and `59c71874`;
  - OsmAnd at `5bfbc7375d90f224c4f87099ba6bb23ad0286208` and GPSLogger at
    `cac8114a1f2e23063daea39d847f7187190cfc85` (git fetch of the exact commits);
  - OpenTracks at `fa46ac6f3fc530e2155d0b8192a4ae8e70d81a3e` and FitoTrack at
    `b60eb9d56ca5c4570130f1b86891659b4a75f504` (Codeberg raw files at the exact commits).
- **Official documentation fetched:** the `PowerManager` reference and the Android 17 "behavior changes:
  all apps" page.
- **No app builds, emulator runs, physical runs or CI** were performed for this review. No production
  code, permissions, dependencies, workflows or version were changed.
