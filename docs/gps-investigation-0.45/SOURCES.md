# Sources

Read on 1 January 2027.

## Android source, tag `android-17.0.0_r1` (frameworks/base)

| File | What it shows |
| --- | --- |
| `services/core/java/com/android/server/location/provider/LocationProviderManager.java`, `isActive(Registration)` | Mode 1 stops requests to the GPS provider while the screen is not interactive; modes 2 and 4 stop every provider; mode 3 checks only for foreground. Only system "bypass" requests are excepted |
| `.../location/injector/AppForegroundHelper.java` | A foreground service counts as foreground |
| `.../location/injector/SystemScreenInteractiveHelper.java` | Screen state follows the screen on and off broadcasts |
| `packages/FusedLocation/.../FusedLocationProvider.java` | The standard fused provider asks the same GPS provider with an ordinary request, so mode 1 stops its GPS as well |
| `.../power/batterysaver/BatterySaverPolicy.java`, `core/res/res/values/config.xml` | Default location mode 3 |
| `.../power/batterysaver/BatterySaverStateMachine.java` | When Battery Saver returns by itself |
| `core/java/android/os/PowerManager.java` | Meaning of the modes; mode 0 is reported when Battery Saver is off |

Android 11 (`android-11`), `GnssLocationProvider.java`: GPS disabled in modes 1 and 2 through the power manager. Samsung's changes to Android are not public.

## Android documentation

[PowerManager](https://developer.android.com/reference/android/os/PowerManager) ·
[Android 17, all apps](https://developer.android.com/about/versions/17/behavior-changes-all) ·
[Android 17, apps that target it](https://developer.android.com/about/versions/17/behavior-changes-17) ·
[Doze](https://developer.android.com/training/monitoring-device-state/doze-standby) ·
[Starting foreground services](https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start) ·
[Location and battery](https://developer.android.com/develop/sensors-and-location/location/battery)

The PowerManager page says of mode 1: "the GPS based location provider should be disabled when battery saver is on and the device is non-interactive."

## Open-source trackers

Searched for Battery Saver handling, providers, wake locks and requests. No code was copied.

| App | Version read |
| --- | --- |
| [OpenTracks](https://github.com/OpenTracksApp/OpenTracks) (archived copy) | `3c23a9f54` |
| [RunnerUp](https://github.com/jonasoreland/runnerup) | `062a654ea` |
| [GPSLogger](https://github.com/mendhak/gpslogger) | `8cfa52378` |
| [OsmAnd](https://github.com/osmandapp/OsmAnd), location files only | `db400469a` |

FitoTrack and the current OpenTracks could not be read: their host refused the connection.

[OpenTracks issue 1902](https://github.com/OpenTracksApp/OpenTracks/issues/1902): Galaxy S10, recorded only with the screen on; "Disableing the engerie save mode fixed it." One user's report.

Help pages of Strava, Runkeeper, Decathlon, Wikiloc and Samsung's community were seen only as search summaries.

## This repository

[Issue #54](https://github.com/mmwiza1/Race-day-dreams/issues/54) · [0.10.1](../GPS_DIAGNOSIS_0_10_1.md) · [25 November](../GPS_ISSUE_54_INVESTIGATION.md) · [0.19 research](../reliability-0.19/PART_1A_GPS_RESEARCH.md) · [0.19 implementation](../reliability-0.19/PART_1B_IMPLEMENTATION.md) · [battery audit](../BATTERY_EFFICIENCY_AUDIT.md)

Code: `LocationSource.kt`, `RunRecordingService.kt`, `RecordingReadiness.kt`, `RecordingScreen.kt`, `CoachAudio.kt`, `RunMetricsEngine.kt`, `RecordingCueCoordinator.kt`, `RecordingQuality.kt`, `RunTroubleshooting.kt`, `AppleRecordingLocation.kt`. Nothing was run on a phone or emulator.
