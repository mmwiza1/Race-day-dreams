# 0.32 checkpoint 16A — what health data the app can really use

Checked on 24 December 2026. Baseline: published 0.31.1-test1 / 47 (`91bb10a61`, evidence `6eeda7c9a`), schema 21, backup format
15, APK 36,944,345 bytes, standard IPA 61,401,533 bytes, widget IPA 62,094,581 bytes.

**API availability is not data availability.** "Supported" below means the platform documents the type. Whether the owner's
Galaxy Watch 7 and S24 supply it is a separate question, answered in "The owner's devices".

## Decision classes

1. Supported and in 0.32
2. Supported, but needs a check on a real device
3. Manufacturer-specific or restricted
4. Deferred
5. Not available to other apps

## Capability matrix

Health Connect needs Android 9 or later and is part of the system from Android 14. The app uses `connect-client` 1.1.0, the
current stable release. Reading beyond 30 days needs the separate history permission. "iOS" is the first version with the type;
the app's own minimum is higher. Every iPhone type is read with its own HealthKit read permission.

| Measurement | Health Connect record (`android.permission.health.`) | HealthKit type (iOS) | Unit | What it is and its limits | Import and duplicates | Dashboard | Coaching | Class |
|---|---|---|---|---|---|---|---|---|
| Resting heart rate | `RestingHeartRateRecord` (`READ_RESTING_HEART_RATE`) | `restingHeartRate` (11) | bpm | An estimate. Apple replaces today's and yesterday's value as the day goes on | Record ID; replacement and deletion followed | Value, baseline, trend | Yes, sustained change only | 1 (Apple), 2 (Samsung) |
| Heart rate variability, RMSSD | `HeartRateVariabilityRmssdRecord` (`READ_HEART_RATE_VARIABILITY`) | None | ms | Beat-to-beat change | Record ID; median of the day | Own series | Yes, sustained change only | 1, 2 (Samsung) |
| Heart rate variability, SDNN | None | `heartRateVariabilitySDNN` (11) | ms | A **different** calculation from RMSSD. Never compared or combined with it | UUID; median of the day | Own series | Yes, sustained change only | 1 |
| Sleep and stages | `SleepSessionRecord` (`READ_SLEEP`) | `sleepAnalysis` (8; core, deep and REM from 16) | minutes | Stages are estimated by the wearable | One source per night; overlaps merged, never added | Last night, average, timing, stages | Duration only | 1 |
| Sleep score | None | None | – | Shown by the maker's app only | – | No | No | 5 |
| VO₂ max | `Vo2MaxRecord` (`READ_VO2_MAX`) | `vo2Max` (11) | ml/kg/min | A watch estimate from outdoor exercise, not a laboratory test | Record ID; latest of the day | Value and trend | No | 1 |
| Steps | `StepsRecord` (`READ_STEPS`), daily aggregate | `stepCount` (8), daily statistics | count | Phone and watch overlap | Platform's own daily total, which removes overlap | Daily average | Context only | 1 |
| Active energy | `ActiveCaloriesBurnedRecord` (`READ_ACTIVE_CALORIES_BURNED`), daily aggregate | `activeEnergyBurned` (8), daily statistics | kcal | An estimate; not food advice | Platform's daily total | Daily average, marked as estimate | No | 1 |
| Exercise time | None | `appleExerciseTime` (9.3), daily statistics | minutes | Minutes at brisk-walk effort or more | Platform's daily total | Daily average (iPhone) | No | 1 |
| Body weight | `WeightRecord` (`READ_WEIGHT`) | `bodyMass` (8) | kg | Already imported | Existing body measurements, not stored twice | 7-day and long-term trend | No | 1 |
| Body fat | `BodyFatRecord` (`READ_BODY_FAT`) | `bodyFatPercentage` (8) | % | Scale or watch estimate, changes with hydration | Record ID; latest of the day | Trend | No | 1 |
| Lean body mass | `LeanBodyMassRecord` (`READ_LEAN_BODY_MASS`) | `leanBodyMass` (8) | kg | As body fat | Record ID; latest of the day | Trend | No | 1 |
| Exercise heart rate | `HeartRateRecord` (already used for runs) | Workout statistics | bpm | Known per run | Comes with the run, not imported again | Average of recorded runs | Existing run rules | 1 |
| Heart rate recovery | None | `heartRateRecoveryOneMinute` (16) | bpm | Apple Watch only | – | No | No | 4: one platform, small value |
| Walking heart rate | None | `walkingHeartRateAverage` (11) | bpm | Apple Watch only | – | No | No | 4: follows resting rate, one platform |
| All-day heart rate | `HeartRateRecord` | `heartRate` (8) | bpm | Very many samples | – | No | No | 4: storage and battery cost without a use |
| Breathing rate | `RespiratoryRateRecord` | `respiratoryRate` (8) | per minute | Overnight | – | No | No | 4: would invite illness guesses |
| Blood oxygen | `OxygenSaturationRecord` | `oxygenSaturation` (8) | % | Wrist estimate | – | No | No | 4: medical reading, no training use |
| Skin temperature | `SkinTemperatureRecord`, only where the phone offers it | `appleSleepingWristTemperature` (16) | °C | Relative change | – | No | No | 4 |
| Resting energy | `BasalMetabolicRateRecord` | `basalEnergyBurned` (8) | kcal | Formula-based | – | No | No | 4 |
| All-day distance | `DistanceRecord` | `distanceWalkingRunning` (8) | m | Would be confused with running distance | – | No | No | 4 |
| Sleep breathing | None | `appleSleepingBreathingDisturbances` (18) | count | Medical screening | – | No | No | 4: not appropriate |
| Samsung Energy score, sleep apnoea sign | None | None | – | In the Samsung Health Data SDK only | – | No | No | 3 |
| Heart Health Score, Daily Cardio Load, Fitness Index | None | None | – | Shown by Samsung Health 7.0 with One UI 9 Watch; not found in any interface for other apps | – | No | No | 5 |
| Antioxidant index, vascular load | None | None | – | As above | – | No | No | 5 |

## The owner's devices (Galaxy Watch 7, Galaxy S24)

- Samsung states that Samsung Health shares steps, sleep with stages, heart rate, weight, body fat, height, blood oxygen, basal
  metabolic rate and exercise (with VO₂ max attached to exercise) with Health Connect.
- **Resting heart rate, heart rate variability, active calories and lean mass are not on Samsung's list** (it shares total calories,
  from exercise). The list is from February 2025 and can change with the app version. Expect "nothing recorded" for these on
  this phone, even with permission. That is correct behaviour, not a failed import. Another app may supply them.
- Sync runs both ways: Samsung Health also takes in what other apps add to Health Connect, so workouts this app adds may appear
  there. Whether Samsung then writes them back as its own is not documented; the phone checklist covers it.
- One UI 9 Watch brings Heart Health Score, Daily Cardio Load and Fitness Index to the Watch 7. They stay inside Samsung Health.
- The Samsung Health Data SDK lists Energy score, but a released app needs Samsung's partner approval; developer mode is only for
  testing. It would add an Android-only dependency. **Decision: not used.**
- None of this has been checked on the owner's devices. It is on the physical checklist.

## Rules that shape the design

| Rule | What the app does |
|---|---|
| Unused Health Connect change tokens expire after 30 days; Google recommends one token per type | One token per category; when it expires, that category alone is read again for a limited period |
| A deletion names only the record ID | IDs are kept with each reading |
| Without the history permission only 30 days can be read | Stated on screen; no error |
| Reading in the background needs another permission | Not requested. Imports run when the app is open |
| HealthKit never tells an app that reading was refused, and people may allow only recent data | The app says "no data found or not allowed", never "refused" |
| HealthKit is locked while the iPhone is locked | Reported as "try again when unlocked" |
| Apple forbids storing health information in iCloud and writing false data (guideline 5.1.3) | Imported readings are left out of backups; only recorded values are written back |
| Apple requires separate wording for writing (`NSHealthUpdateUsageDescription`) | Added in 16E |
| HealthKit works with every Apple account type, including a free one, in Apple's capability table | Personal signing can work, but the signing tool must include the HealthKit entitlement |

## The existing integration, as found

| Area | Android | iPhone |
|---|---|---|
| Runs | Full and incremental import, change token, checkpoint, isolated failures, exclusions | Reads the window again each time; one bad record is skipped |
| Height and weight | Yes | Yes |
| Sleep, resting heart rate, variability, steps | Manual refresh of 27–34 days, no change token | None |
| Write-back | One run at a time, when asked; correction and deletion not followed | None |
| Diagnostics | Detailed for runs, none for health signals | Last attempt |
| Backup | Health readings are not included | – |

### Defects and gaps to fix

| ID | Finding | Checkpoint |
|---|---|---|
| H32-01 | All Android health signals fail together: one bad record or refused type loses the whole refresh | 16B |
| H32-02 | Every refresh reads the whole window; changes are never followed, and older readings cannot be corrected | 16B |
| H32-03 | Sleep counts awake time as sleep | 16B |
| H32-04 | The trend uses averages, so one odd reading can move seven days past the limit | 16D |
| H32-05 | iPhone has no health signals at all, though the coaching rules are shared | 16B |
| H32-06 | "Permission refused", "nothing recorded" and "failed" look the same | 16B |
| H32-07 | A written run keeps its first version for ever: a corrected or deleted run stays wrong in Health Connect | 16E |
| H32-08 | An app signed again under a new identifier would see its own earlier Apple Health workouts as somebody else's | 16E |

**USER-BUG-001 stays open.** Nothing here is evidence from the owner's phone.

## Sources

Android pages carry their own update date; Apple's pages do not show one. Samsung's developer pages were read directly
on 24 December 2026, after access was allowed; that corrected the active calories, lean mass and two-way sync notes above.

| Source | Page date |
|---|---|
| [Health Connect data types](https://developer.android.com/health-and-fitness/health-connect/data-types) | 21 Oct 2026 |
| [Read data](https://developer.android.com/health-and-fitness/health-connect/read-data), [aggregate](https://developer.android.com/health-and-fitness/health-connect/aggregate-data), [synchronise](https://developer.android.com/health-and-fitness/health-connect/sync-data), [write](https://developer.android.com/health-and-fitness/health-connect/write-data), [get started](https://developer.android.com/health-and-fitness/health-connect/get-started) | 23 Dec 2026 |
| [Publishing rules](https://developer.android.com/health-and-fitness/health-connect/publish) | 10 Mar 2026 |
| [Client releases: 1.1.0 stable, 1.2.0-alpha06](https://developer.android.com/jetpack/androidx/releases/health-connect) | 26 Aug 2026 |
| [HealthKit types](https://developer.apple.com/documentation/healthkit/data-types), [SDNN](https://developer.apple.com/documentation/healthkit/hkquantitytypeidentifier/heartratevariabilitysdnn), [resting heart rate](https://developer.apple.com/documentation/healthkit/hkquantitytypeidentifier/restingheartrate), [sleep values](https://developer.apple.com/documentation/healthkit/hkcategoryvaluesleepanalysis) | Not shown |
| [Asking for access](https://developer.apple.com/documentation/healthkit/authorizing-access-to-health-data), [privacy](https://developer.apple.com/documentation/healthkit/protecting-user-privacy), [sync identifier](https://developer.apple.com/documentation/healthkit/hkmetadatakeysyncidentifier), [workout builder, iOS 12](https://developer.apple.com/documentation/healthkit/hkworkoutbuilder) | Not shown |
| [App Review guidelines 2.5.1 and 5.1.3](https://developer.apple.com/app-store/review/guidelines/), [capabilities by account type](https://developer.apple.com/help/account/reference/supported-capabilities-ios) | Not shown |
| [Samsung Health and Health Connect](https://developer.samsung.com/health/blog/en/accessing-samsung-health-data-through-health-connect), [FAQ](https://developer.samsung.com/health/health-connect-faq.html) | 18 Feb 2025; FAQ not dated |
| [Samsung Health Data SDK](https://developer.samsung.com/health/data/overview.html), [data types](https://developer.samsung.com/health/data/guide/features/data-types.html), [process](https://developer.samsung.com/health/data/process.html) | Not shown |
| [One UI 9 Watch health features](https://news.samsung.com/uk/samsung-expands-advanced-health-features-to-galaxy-watch8-series-with-one-ui-9-watch) | 2026 |
| Research on training by heart rate variability: [2021 meta-analysis](https://www.ncbi.nlm.nih.gov/pmc/articles/PMC8507742/), [2020 meta-analysis](https://www.ncbi.nlm.nih.gov/pmc/articles/PMC7663087/) | 2020–2021 |

The research supports personal baselines, and finds only small gains in performance. It does not settle the best baseline method.
So these signals may prompt a review of a session. They never decide one.
