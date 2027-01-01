# GPS reliability investigation before 0.45

1 January 2027. Baseline 0.44.0-test1 / 62. Investigation only: no app code, workflow, release or issue was changed. [Issue #54](https://github.com/mmwiza1/Race-day-dreams/issues/54) stays open. Phone tests: [PHONE_TESTS.md](PHONE_TESTS.md). Sources: [SOURCES.md](SOURCES.md).

How sure each statement is:

- **Confirmed:** read in our code, in Android's source, or in a report from the phone.
- **Strong** or **weak hypothesis:** fits the evidence, not proven.
- **Unknown:** nothing decides it yet.

## 1. Executive summary

1. **Confirmed:** in Android 17, one of the Battery Saver location settings ("mode 1") switches the satellite GPS off for apps whenever the screen is off. A foreground service, a wake lock and the battery-optimisation exemption do not prevent it. The phone reported mode 1 after the run of 30 December.
2. **Strong hypothesis:** this caused incident C (30 December). It is not proven, because the setting was read ten minutes after the run.
3. **Incident B (30 November)** has the same pattern, but the owner turned Battery Saver off just before starting. That conflicts with this cause, so B stays open. **Incident A (25 November)** cannot be decided without its raw points.
4. **If mode 1 is active and the screen is off, no normal app can record the phone's GPS.** Better code cannot recover positions that were never delivered. The 2 % and 3 % targets are then out of reach with a locked phone.
5. **Confirmed app faults:** the app promises recording "even with the screen locked" when that may be impossible, and the "GPS interrupted" warning makes no sound or vibration with the default settings. So a runner with a locked phone finds out only at the end.
6. **The decisive file may already be on the phone.** Since 0.19 the app has kept a minute-by-minute report of the last 12 recordings. New recordings push old ones out, so it should be exported first.
7. **Recommended:** export that file, do four ten-minute walks with the published app, then make a targeted 0.45. No rewrite.

## 2. Incident timeline

| | A, 25 November 2026 | B, 30 November 2026 | C, 30 December 2026 |
| --- | --- | --- | --- |
| App | 0.16.0-test1 / 29 | 0.17.0-test1 | 0.40.0-test1 / 58 |
| Recorded | 1,511.6 m in 32:57 | About 153 m in 4,227 s | Five points, no distance, 31:01 |
| Compared with | Fitbit 5.1 km, 33:30 | Samsung Health 11.14 km | Samsung Health (watch) 5.07 km, 31:00 |
| Positions delivered | Unknown | 32: 25 accepted, 7 rejected as jumps | **Unknown.** Five is the number *kept* |
| Longest silence | Unknown | 2,285 s (38 min 5 s) | Unknown |
| Late or batched | Unknown | None | Unknown |
| Battery Saver | Unknown | On at export. **Owner: turned off just before the start** | On at export, mode 1. Unknown during the run |
| Battery exemption | Unknown | None at export | None at export |
| App or storage failure | Saved normally | No saving failures | Started and saved; no process exit reported |

- The brief gives A's comparison without naming its source; the original issue names a **Fitbit**.
- B is recorded in the 0.19 documents and not in issue #54.
- A watch may have its own GPS. Its distance shows that the run took place, not that the phone had a signal.

**Successful runs:** no outdoor recording from the phone with a matching report was found. This is the largest gap: we cannot say what differs when it works.

## 3. Evidence available and missing

**Available:** issue #54 and its comment, the investigations of 0.10.1, 0.18 and 0.19, the recording code and its release history, tests, and B's totals.

**Missing, most useful first:**

| Missing | What it decides |
| --- | --- |
| **C's troubleshooting report** (Settings, Diagnostics, "Find recording troubleshooting reports", the recording of 30 December) | Screen, Battery Saver, location mode and positions delivered, minute by minute. Close to conclusive |
| B's troubleshooting report or its full file | Whether positions came only when the screen was woken, and whether Battery Saver came back on. Made by 0.17, so it may hold less |
| Any report of a run that worked | The comparison we do not have |
| A's GPX export or raw recording backup | Regular short pieces mean batching; long holes mean no delivery |
| Battery settings on the phone: Power saving options, Background usage limits, app battery setting, Modes and Routines | Whether something turns Power saving on by itself |

The ordinary diagnostic file does not include the recording report. It has to be chosen separately, which explains why it was not in the files for C.

## 4. Current architecture

| Step | What happens | Where evidence can be lost |
| --- | --- | --- |
| 1. Start | The run page sends START to the service | **The clock starts without waiting for a position** |
| 2. Permissions | Precise location is checked | Low risk; granted in C |
| 3. Foreground service | Started while visible, declared as location | Correct |
| 4. Provider | Satellite GPS. Android's fused provider is a hidden test choice | **Mode 1 blocks the satellite provider** |
| 5. Request | Every second, high accuracy, no batching; registered once | Never asked again |
| 6. Delivery by Android | Android decides whether the request is active | **Main suspect** |
| 7. Reception | Main thread; every delivery is counted | A blocked main thread would delay, not remove |
| 8. Filters | Accuracy over 35 m, out of order, over 12 m/s | 7 of 32 in B; cannot explain the rest |
| 9. Times | Observation time; late positions accepted since 0.19 | Fixed in 0.19 |
| 10. Distance | Never joined over more than 15 s | Deliberate and honest |
| 11. Saving | In memory, written every 5 s | No failure reported in B |
| 12. Screen off | Wake lock held, renewed every ten minutes | The lock keeps the processor awake, not the GPS |
| 13. Recovery | Interrupted runs can be saved | Nothing acts on *missing delivery* |
| 14. Finish | Pending positions are asked for, for up to 3 s | Nothing to collect if the GPS was off |
| 15. Results | Measured, partial or time only | Works: C saved no distance |

**iPhone.** It shares the distance rules, late positions and honest saving. Its request is set for best accuracy, background use and no automatic pausing. Nothing suggests the same fault, and no iPhone change is proposed on this evidence. Low Power Mode is not recorded anywhere, and no real iPhone run exists. Adding that one value would help the planned phone tests.

## 5. Previous remediation

| Release | Change | Effect on these incidents |
| --- | --- | --- |
| First version (October) | Satellite GPS every second, wake lock of 30 minutes | Same basic request as today |
| 0.10.1 | Protection against jitter and old positions | Introduced the late-position rejection |
| 0.17 | Recording report | Gave us B's numbers |
| 0.19 | Late positions kept, no batching, wake lock renewed in time, exemption offer, Battery Saver note, partial runs marked | Fixed real faults and made failures visible. **Never claimed to fix missing delivery** |
| 0.20 to 0.44 | The location request was not changed | None |

**Did battery savings in our app reduce reliability?** No sign of it. The provider and the one-second request have been the same since the first version. The battery audit deliberately left both, and the wake lock, alone.

## 6. Confirmed findings

| No. | Finding | Importance |
| --- | --- | --- |
| G-01 | In mode 1 Android 17 stops satellite GPS requests while the screen is off. The check makes no exception for a foreground service. Android's public documentation describes the mode in the same way | High |
| G-02 | The phone reported mode 1 on 30 December. Standard Android uses mode 3, which still allows a foreground service like ours. So this phone is stricter than standard Android | High |
| G-03 | The run page says distance and route are recorded "even with the screen locked" and "Phone GPS stays active with the screen locked", also when mode 1 is active | High |
| G-04 | The Battery Saver note is below the Start button, and does not update if Battery Saver changes while the page is open | Medium |
| G-05 | The "GPS interrupted" cue has no vibration, and speech is off by default. Only the silent notification changes | High |
| G-06 | If no position ever arrives, the state stays "Waiting for GPS" and no cue is given at all | High |
| G-07 | The battery exemption offer is headed "Keep recording with the screen locked". It cannot do that in mode 1 | Medium |
| G-08 | The ordinary diagnostic file leaves out the recording report and does not say so | Medium |
| G-09 | The report cannot tell "GPS blocked" from "no satellites in view" | Medium |
| G-10 | Nothing reacts to a long silence while the screen is on or Battery Saver is off | Low until shown to matter |

## 7. Causes, ranked

| Rank | Cause | A | B | C |
| --- | --- | --- | --- | --- |
| 1 | Battery Saver mode 1 with the screen off | Unknown | Weak: fits the pattern, conflicts with the owner's account | **Strong** |
| 2 | Another Samsung limit, such as sleeping apps or a routine | Weak | Weak | Weak |
| 3 | No satellite signal, for example deep in a pocket | Weak | Weak | Weak |
| 4 | Late positions rejected by our own old rule | **Plausible**: 30-second batches give 1.34 of 5.03 km | Against: none were late | Against: fixed in 0.19 |
| 5 | GPS request lost and never renewed | Weak | Weak | Weak |
| 6 | Our filters too strict | Weak | Partly: 7 of 32 | Unknown |
| 7 | Service, wake lock, threads or storage | Weak | Weak | Weak |

**One cause or several?** Unknown. C and perhaps B may share one. A may be the old rule that 0.19 corrected.

## 8. Evidence for and against

**1. Mode 1 with the screen off**

- For: Android's own code; mode 1 on this phone; five points fit a phone locked soon after the start; B's few positions would fit short moments with the screen on.
- For: an [OpenTracks user with a Galaxy S10](https://github.com/OpenTracksApp/OpenTracks/issues/1902) saw recording only with the screen on. Exempting the app did not help; turning the energy saving mode off did. OpenTracks asks for GPS almost exactly as we do.
- Against or open: setting known only after the run; screen state unknown; B's Battery Saver was reportedly off; Samsung's own code is not public.

**2. Another Samsung limit**

- For: Samsung has extra app controls, and several tracking products give Samsung advice.
- Against: background restriction was not set in C, and the service ran to the end in B and C.

**3. No signal**

- For: seven jumps in B suggest poor positions at times.
- Against: a silence of 38 minutes outdoors would be unusual. Cannot be excluded (G-09).

**4. Late positions.** The batching idea is still possible for A only. It is not credible for B, which had no late or batched positions, and the fault is corrected in C's version.

**5. Lost request.** Android keeps a request and resumes it by itself when the screen comes on. Nothing seen shows that it was lost.

**7. Service, lock, threads, storage.** Both runs continued and saved normally. In 0.17 the wake lock could lapse for about a second every 30 minutes, far too short to matter here.

## 9. Android and Samsung restrictions

| Location mode under Battery Saver | Our recording, screen off | Basis |
| --- | --- | --- |
| 0, no change | Works | Source |
| **1, GPS off when the screen is off** | **No satellite GPS** | Source and documentation |
| 2, everything off when the screen is off | Nothing | Source and documentation |
| 3, foreground only (standard Android) | Works: our service counts as foreground | Source |
| 4, reduced | In Android 17's code, stopped as in mode 2 | Source |

- The same kind of rule was already in Android 11's GPS code, so it is not new in Android 17.
- Android 17's published behaviour changes list nothing new about location. They add memory limits for apps, which do not match these incidents.
- Doze can ignore wake locks. Its page does not mention location.
- **An app cannot turn Battery Saver off or exempt its GPS from mode 1.** Both are reserved for the system. It can open the setting for the runner.
- In standard Android, Battery Saver turned off by hand stays off until charging or a manual change. One turned on by hand before charging can return on unplugging. Samsung may differ.

## 10. How other trackers do it

| App | Provider | Screen-off protection | Battery Saver in its code |
| --- | --- | --- | --- |
| OpenTracks | Satellite GPS, no batching | Foreground service, wake lock | Nothing found |
| RunnerUp | Satellite GPS | Foreground service, wake lock | Only opens the battery exemption setting |
| GPSLogger | Satellite, network or fused, chosen by the user | Foreground service | Asks for the exemption only |
| OsmAnd | Satellite GPS in the version without Google services | Navigation service | Nothing found in the files read |

- Our request already matches good practice. **None of these has a technical way round mode 1.**
- Strava, Runkeeper, Decathlon, Wikiloc and others advise turning power saving off. Those pages could not be opened here; this comes from search summaries.
- How Strava, Garmin and Samsung Health work inside is not public, and nothing is claimed about it. Samsung's own apps may have rights that ours cannot get.

## 11. Shortcomings in diagnostics

Our report already holds: positions and batches delivered, accepted and rejected with reasons, longest silences, delay, screen and Battery Saver changes, location mode, wake lock, saving failures, and a line every minute.

| Add | Why |
| --- | --- |
| Number of satellites seen and used, once a minute, no positions | Blocked or no signal (G-09) |
| Count of silences by length, and seconds of silence with the screen on, off and under each mode | Gives the answer in one line |
| Location switched on or off, permission, app standby group, each minute | Other limits |
| How long the first position took | Starts without a signal |
| The latest recording summary inside the ordinary diagnostic file | The owner sends one file (G-08) |
| Low Power Mode on iPhone | Phone tests |

All of it is available to a normal app. It is written only during a recording, kept on the phone for 12 recordings, and holds no coordinates or health data.

**Are better diagnostics needed before a fix?** Not for the honest warnings (G-03 to G-08): those faults are confirmed. Yes for anything that changes how GPS is requested.

## 12. Options

| | Option | Addresses | Expected gain | Battery | Main risk | Verdict |
| --- | --- | --- | --- | --- | --- | --- |
| R1 | **Honest start.** When mode 1, 2 or 4 is active, the page says plainly that a locked phone will not record distance. Choices: open the Battery Saver setting, keep the screen on, or start anyway | G-03, G-04, G-07 | Most such runs avoided | None | One more step before a run | **Do** |
| R2 | **Warning during the run.** Vibration, and a clear notification, after 30 s without GPS or if Battery Saver comes on. Once per loss | G-05, G-06 | Loss noticed in the first minute | Very small | False alarms in tunnels | **Do** |
| R3 | **Better report** (section 11) | G-08, G-09 | The next failure explains itself | Very small | More data kept | **Do** |
| R4 | **Keep the screen on** as the runner's choice: dark page, touch lock | Cause 1 | Full recording in mode 1, if a phone test confirms it | Higher: the screen stays on | Pocket touches, battery, app must stay in front | **Do if test T3 passes** |
| R5 | Ask for GPS again after a long silence | Cause 5 | Unknown | Small | Hides the real cause | Only if a report shows a need |
| R6 | Use Android's fused provider | Cause 1 | In standard Android its GPS is blocked too; only coarse network positions remain | Similar | Poor distance that looks real | Not as a fix |
| R7 | Google Play location services | Cause 1 | Unproven | Similar | Breaks the rule against depending on Google | No |
| R8 | Proximity sensor trick to darken the screen | Cause 1 | Possible in theory | Medium | Fragile, differs by phone | No |
| R9 | Estimate distance from steps | None | A number, not a measurement | Small | Misleading | No |
| R10 | New recording engine | None shown | None shown | Unknown | Very large | No |

**When the phone was blocked but a watch recorded:** the watch's run can already be imported from Health Connect. 0.45 should check that the time-only run and the imported one count once, with the watch's distance. That is a check first, not a new feature.

## 13. Preferred approach

1. **Now, without a new build:** export the old reports and do tests T1 to T4.
2. **0.45:** R1, R2 and R3 in any case. R4 if T3 shows that it works on this phone.
3. **R5 only if** a report shows silence with Battery Saver off or the screen on.

If T2 contradicts mode 1 as the cause, the plan stops there and returns to the owner before changing anything about GPS.

**Suggested words before the start:** "Power saving is on. Your phone will switch GPS off when the screen locks, so this run would have no distance. Turn Power saving off, keep the screen on, or record time only."

**What the fix would not do:** make a locked phone record under mode 1. It would prevent the surprise, not remove the limit.

## 14. Complexity

| Part | Size | Where |
| --- | --- | --- |
| R1 | Small | Run page, readiness card, texts |
| R2 | Small to medium | Shared cue rules, recording service |
| R3 | Medium | Report, diagnostic file, iPhone equivalent |
| R4 | Medium | Run page, touch lock |
| R5 | Small, but needs care | Location source |

No database or backup change is expected. The distance engine stays as it is.

## 15. Battery and performance

- R1 to R3 add almost nothing; GPS and the wake lock already run all the time.
- R4 costs the most, which is awkward when the battery is low. The page must say so. Its real cost is unknown until measured.
- No change saves battery at the expense of distance.

## 16. Regression tests

1. Each mode with the screen on and off gives the right start message. None promises locked-screen recording in modes 1, 2 and 4.
2. Battery Saver changing while the page is open updates the message.
3. No first position, and a position then silence: one warning with vibration, with speech off.
4. Short losses give no warning. A second loss gives a second one.
5. Battery Saver coming on during a run.
6. Five points and then silence: time only. Mileage, personal bests, recovery, shoes, widgets, Health Connect and Dream Route receive no distance.
7. Partial runs never count as complete.
8. The report holds no coordinates, and its totals match its timeline.
9. A watch run and a time-only run of the same session count once.
10. An old backup restores unchanged.

One Android emulator check is worthwhile inside 0.45's normal test run: set mode 1, switch the screen off, and confirm that positions stop and the warning comes. It proves standard Android and our reaction, not Samsung.

## 17. Acceptance on real phones

Full plan and table: [PHONE_TESTS.md](PHONE_TESTS.md).

| Situation | Needed | Realistic? |
| --- | --- | --- |
| Normal, locked | Within 2 % | Yes, under open sky |
| At least 90 minutes, locked | Within 2 %, no unexplained gap | Yes; not yet shown |
| Battery Saver, GPS allowed when locked (modes 0 and 3) | 2 % target, 3 % at most | Probably |
| **Battery Saver, modes 1, 2 and 4, locked** | **No false distance, warning before the start and within a minute, run saved as time only or partial** | 2 or 3 % is **not** possible |
| Battery Saver, screen kept on | 2 % target, 3 % at most | Unknown until T3 |

The existing rule for public release (REL-04) asks for 3 % under power saving with a locked screen. **On this phone that can probably not be met by any app.** The owner would need to choose the honest-warning rule in the fourth row.

## 18. Proposed 0.45 checkpoints

| | Content | Stop |
| --- | --- | --- |
| A | Read the old reports and T1 to T4; confirm or reject mode 1 | Owner decides if the result contradicts it |
| B | Honest start, live warnings (R1, R2) | |
| C | Better report and single diagnostic file (R3) | |
| D | Keep the screen on (R4), only if T3 passed | |
| E | Check of counting, watch runs, Health Connect, Dream Route, backup | |
| F | One release check, publish a development build | |
| G | Acceptance runs on the phone | Campaign 002 stays deferred until they pass |

## 19. Codex's PR #141

- It redesigns the page of a finished run. Its changed files show no change to recording, filters, saving or the quality rules, so it has no file in common with the core of 0.45. Only shared documents are likely to clash.
- It respects the quality rules: limited runs get no pace colours, kilometre marks need a distance that counts, and gaps are not joined.
- Before it is merged, check its page with a C-like run: five points, no distance. Issue #54 reports an oversized heading and an empty route panel for that run.
- Colours and smoothing must never cover the words "partial" or "time only".
- It was read only, not changed.

## 20. Open questions

**Unknown:** whether the screen was locked and Battery Saver on during C; what happened in B; A's cause; how often recording succeeds; whether Samsung applies mode 1 exactly as Android does.

**For the owner:**

1. Can you export the recording reports of 30 December and 30 November, before recording anything new?
2. On 30 December, was Power saving on, was the screen locked for most of the run, and did you see a Battery Saver note before starting?
3. On 30 November, could Power saving have come back on, by a routine, a schedule or a low battery?
4. Do you have any run that recorded correctly?
5. Under modes 1, 2 and 4, do you accept an honest warning in place of the 3 % limit?
