# 0.22 Part 5D — APK optimisation results

The three APKs below are measured separately and never used interchangeably:

- the published signed 0.21.0-test1 / 34;
- a matched unoptimised release build of the current source;
- the optimised candidate.

All figures are **download/container bytes** from ZIP central-directory accounting (the [baseline method](APK_SIZE_AND_DEPENDENCY_BASELINE.md#reproduce)). Installed size, ART output, user data and memory were not measured and are not claimed. 1 MB = 1,000,000 bytes; 1 MiB = 1,048,576 bytes.

## Configuration

**Toolchain:** AGP 8.9.2, with R8 8.9.35 bundled in AGP, Gradle 8.11.1, Kotlin 2.1.21, compileSdk 36. minSdk 28 and targetSdk 35 are unchanged.

| Build | Source | Variant and configuration |
| --- | --- | --- |
| Published | `28a75779` | Signed `release`, R8 off, resource shrinking off. |
| Matched unoptimised | `c1d6952e` (the approved 5C checkpoint) | Unsigned `release`, R8 off, resource shrinking off. The same build type CI publishes. |
| Optimised candidate | Branch head after the 5D app commits | Unsigned `release` with `minifyEnabled true`, `shrinkResources true`, AGP's `proguard-android-optimize.txt`, an empty first-party `proguard-rules.pro` and one resource keep pattern. Guava resolves to 33.7.2-android, and `ui-tooling-preview` is debug-only. |

All three are universal APKs (arm64-v8a, armeabi-v7a, x86, x86_64) with the same package, versionCode 34, permissions and 11 manifest components. `aapt2 dump badging` is identical between the matched and candidate builds, and the candidate passes `scripts/assert-not-debuggable.sh`.

## Sizes

| | Published 0.21 | Matched unoptimised | Optimised candidate |
| --- | ---: | ---: | ---: |
| **APK bytes** | 50,395,827 | 50,359,252 | **22,865,325** |
| MB / MiB | 50.395827 / 48.061206 | 50.359252 / 48.026325 | 22.865325 / 21.806073 |
| DEX | 33,765,608 (4 files) | 33,779,012 (4 files) | 6,450,148 (1 file) |
| `res/` + `resources.arsc` (ZIP bytes) | 13,085,317 (350 entries) | 13,085,317 (350) | 12,926,740 (305) |
| Assets (ZIP / uncompressed) | 3,336,529 / 6,326,197 | 3,336,385 / 6,326,053 | 3,331,421 / 6,318,696 |
| Native libraries | 37,392 | 37,392 | 37,392 |
| Other metadata (ZIP) | 69,942 | 31,405 | 31,287 |
| Container overhead | 101,039 | 89,741 | 88,337 |

The published APK's extra metadata and overhead come from its signature files and signing block. The two unsigned builds differ only in their shrinking configuration, which is why the candidate is compared with the matched build.

**Savings against the matched build:**

| | Bytes | MB | MiB | Change |
| --- | ---: | ---: | ---: | ---: |
| **Total** | −27,493,927 | −27.493927 | −26.220252 | **−54.60%** |
| DEX | −27,328,864 | | | −80.9% |
| Resources | −158,577 | | | −1.2% |

Against the published APK the candidate is −27,530,502 bytes (−54.63%), which includes the signing block.

**How the saving breaks down:**

| Step | APK bytes | Notes |
| --- | ---: | --- |
| R8 and resource shrinking | −27,491,836 | |
| Guava 33.7.2-android | −286 | DEX +1,056 B; the ART profile and two metadata entries changed. |
| Preview to debug-only, plus updated attribution | −1,805 | R8 had already removed the preview classes, so only their 6-byte version marker left the APK. The rest is the shorter notices text: JSR305 and checker-qual left the graph. |

**Build time.** On the same 4-core Linux host, a full `:app:assembleRelease` took 188 s with R8 off and 162 s with R8 on. Gradle cache state differed between the runs, so the difference is not attributable to R8.

## What was removed

**DEX.** Unused code was removed across Kotlin, Compose, AndroidX, Health Connect, Guava, the coroutines libraries, and first-party shared and Android code. The four DEX files became one.

**Resources (45 entries):**

- two compat notification dimensions;
- six `ic_call_*` drawables;
- four legacy navigation drawables (`ic_nav_calendar`, `ic_nav_home`, `ic_nav_plan`, `ic_nav_strength`). Production draws the shared `CoachDestinationIcon` and referenced them only from `SharedCoachShellTest`;
- Material3 date-picker, time-picker, dropdown, tooltip and snackbar strings the app never shows.

**Kept and checked:**

- **Exercise and routine artwork:** all 247 `guide_*` drawables remain (274 → 264 drawables overall). `GuidanceArtwork` resolves them by name, so `res/raw/keep.xml` keeps `@drawable/guide_*`.
- **Assets:** Dream Routes maps, Dream art, notices and ART profiles are all present.
- **Navigation icons:** `ic_nav_progress` is still used by the recording notification and remains.
- **Other resources:** launcher icons, themes, notification and backup resources remain.
- **Fonts:** the app ships no font files.

## Largest remaining components

| Entry | ZIP bytes |
| --- | ---: |
| `classes.dex` | 6,450,148 |
| Android WebP drawables (illustrated exercises), total | 12,000,072 |
| `assets/dream-basemaps/new-york-2026-geo-v1.rddmap` | 721,331 |
| `resources.arsc` | 375,272 |
| `assets/dream-basemaps/paris-2024-olympic-geo-v1.rddmap` | 302,551 |
| Four other basemaps | 100,415–269,886 each |
| Dream art hero WebPs | about 131,000–142,000 each |

Illustrated exercise artwork is now the largest part of the APK, at 52% of the bytes. It is shipping functionality and was not touched.

## Keep rules

**Release:**

- **Library consumer rules** (Compose, AndroidX, Health Connect, coroutines, Kotlin) and AGP's optimize defaults.
- **First-party `proguard-rules.pro`:** no rules. First-party code uses no reflection, serialization, ServiceLoader or JNI. Manifest components are kept by AAPT's generated rules, and all 11 survive.
- **Resources:** one pattern, `tools:keep="@drawable/guide_*"`, for the name-resolved artwork.
- **Mapping:** R8 writes `app/build/outputs/mapping/release/mapping.txt`. The ready-PR and main Android job uploads it as `Race-Day-Dreams-<version>-release-mapping-api-35`, next to the release APK. The mapping is needed to read stack traces from the optimised build.

**Optimised-test variant only** (never applied to release):

- **Traced references:** R8 `TraceReferences` generates keep rules for every app and library member the compiled tests reference.
- **Inherited members:** every app-side supertype of a test-side class keeps its methods. This is computed with ASM over the same jars and covers members a test class inherits or overrides without referencing them.
- **`app/proguard-optimised-test.pro`:** lists the test-only reflection: migration steps, `AggregateRequest` fields, the name-dispatched `HealthConnectClient` proxy and the app R classes.
- **Test manifest:** the variant adds `ui-test-manifest` for `createComposeRule`'s host activity.

## Runtime verification

See [Part 5D implementation](PART_5D_IMPLEMENTATION.md#verification) for the runs and their results.

No startup, memory or battery improvement is claimed. Smaller DEX can change class loading and ART compilation, but none of that was measured.
