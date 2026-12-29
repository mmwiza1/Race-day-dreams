# 0.39 checkpoint 25C: SEC-01

**Result: resolved.** The app no longer contains the affected version, on Android or iPhone. This closes one known notice. It is not a claim that the app has no weaknesses.

## What was changed

| Part | 0.38 | 0.39 | Why |
| --- | --- | --- | --- |
| kotlinx.serialization | 1.7.3 | **1.13.0** | The fix is in 1.12.0. 1.13.0 also stops at 400 levels of nesting by itself |
| Kotlin | 2.1.21 | **2.4.21** | 1.13.0 is built with Kotlin 2.4, which 2.1 cannot read |
| R8, the Android shrinker | 8.9 | **9.1.57** | The old one cannot read Kotlin 2.4 and warned about it |
| Android lint | with plugin 8.9.2 | **9.5.3** | The old one cannot read Kotlin 2.4; see below |
| Android Gradle Plugin, Gradle, Compose | 8.9.2, 8.11.1, 1.8.2 | unchanged | Not needed for this fix |

There is no smaller supported remedy: no fixed version of the library exists for Kotlin 2.1. The app's own source needed no change. One Android test needed a type written out.

## Lint would have gone partly blind

The build passed with the old lint, but it printed 46 "cannot read this version of Kotlin" warnings. I ran all three combinations on the same rules:

| | Findings | Difference |
| --- | --- | --- |
| 0.38 as published | 92 | Baseline |
| 0.39, old lint | 107 | **Lost** both `SetTextI18n` findings. **Invented** 27 |
| 0.39, lint 9.5.3 | 83 | Same kinds as 0.38, both `SetTextI18n` found, 10 fewer `UseKtx` hints, one note about a library's own lint rules |

No finding is an error in any of them.

## The new shrinker broke the optimised test app

In the second full run (52501147169, Android 15) the optimised **test** version stopped as soon as it opened: `IllegalAccessError … CollectionsKt__IterablesKt`.

- **Cause, confirmed and reproduced here with the same build fingerprint.** R8 9 moves renamed classes to another package. The rules for this version keep the classes that tests name, but not the private class between two of them. Those two no longer shared a package.
- **The release file does not have the fault.** Every class, method and field use in it was read (557,680): none would be refused. The test version had exactly one.
- **Corrected** where the test rules are generated, for every such class and not only this one. Now none is refused, with the tests' own code included. The release build never sees these rules and is unchanged.

This check needs an emulator, so it could not be found earlier on this computer.

## The notices one by one

| Notice | In 0.38 | In 0.39 |
| --- | --- | --- |
| CVE-2026-135271, serialization, low (3.7): deeply nested JSON stops the app | **Confirmed in the app.** Backups and most readers already had a limit of 32 or 64 levels | **Fixed** |
| CVE-2026-53914, Kotlin build cache | Build machine only, not in the app | **Fixed** (2.4.20) |
| CVE-2026-135284, Kotlin Multiplatform dependency data | Build machine only. Needs a malicious library in the build | **Open.** Fixed in Kotlin 2.5.0 |
| CVE-2026-135282, KAPT; -135285, Kotlin for JavaScript | Not applicable: neither is used | Not applicable |

I did not go to Kotlin 2.5 for the open one. It never reaches a phone, and Compose, lint and R8 would have to move as well. It belongs with the next planned toolchain update.

A scan of the 124 libraries in the Android release found no notice in OSV on 29 December 2026. OSV does not list the serialization notice, so an empty scan is weak evidence.

Sources: [CVE-2026-135271](https://app.opencve.io/cve/CVE-2026-135271), [CVE-2026-53914](https://nvd.nist.gov/vuln/detail/CVE-2026-53914),
[CVE-2026-135284](https://stack.watch/vuln/CVE-2026-135284/), [CVE-2026-135282](https://stack.watch/vuln/CVE-2026-135282/),
[serialization changelog](https://raw.githubusercontent.com/Kotlin/kotlinx.serialization/master/CHANGELOG.md), [Android and Kotlin versions](https://developer.android.com/build/kotlin-support).

## Checks

| Check | Result |
| --- | --- |
| New test `theLibraryItselfRefusesDeepNestingWhereverTextIsRead` | Passes. **Fails with 1.7.3**, so it would notice a step back |
| Shared, storage, health and screen tests on this computer | All pass |
| Android database, backup and recording tests, simulated Android | 460 run, 445 pass. The same 15 that cannot work in a simulated Android fail on 0.38 too |
| Optimised Android build, unsigned | 37,558,767 bytes, against 37,755,386 for 0.38 built the same way |
| All shared code and tests compiled for iPhone on Linux | Pass |
| Signed update, real emulators and Macs | In the release run; recorded in 25G |
