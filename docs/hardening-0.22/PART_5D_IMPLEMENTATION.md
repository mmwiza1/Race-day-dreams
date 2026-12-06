# 0.22 Part 5D — APK size and dependency optimisation

**Baseline:** the approved Part 5C checkpoint `c1d6952e` on `feature/0.22-hardening` (draft PR #62). Production main and the published signed 0.21.0-test1 / 34 are `28a75779f7be9ee67a305a52d5e372171216d79a`; both stay unchanged.

**Scope:** H22-11 (R8 and resource shrinking), H22-08 (Guava), preview-only packaging and release-equivalent verification.

**Unchanged:** versions, schema, signing, release channels, permissions, minSdk, ABIs and the universal APK. H22-07, H22-09, iOS navigation and notification routing, issue #61 and broad accessibility stay out of scope.

Measurements are in [APK optimisation results](APK_OPTIMISATION_RESULTS.md).

## H22-11 — R8 and resource shrinking: retained

**Why it was off.** The release build type was introduced to be non-debuggable while staying identical to the instrumented debug build. Its comment said R8 "stays off for now so behaviour is identical to the instrumented debug build". There was no known incompatibility. The cost was that no test ever ran optimised code.

**Change.**

- **Release build type:**
  - `minifyEnabled true` and `shrinkResources true`, with AGP 8.9.2's supported `proguard-android-optimize.txt`;
  - an empty, documented first-party `proguard-rules.pro`;
  - `res/raw/keep.xml` keeps `@drawable/guide_*`, because `GuidanceArtwork` resolves that artwork with `getIdentifier`.
- **No obsolete flags and no blanket keep rules.**
- **Mapping:** CI keeps `mapping.txt` as an artifact next to the release APK.

**Review of dynamic behaviour:**

| Area | Finding |
| --- | --- |
| Reflection, serialization, ServiceLoader, JNI | None in first-party Android or shared code. Shared JSON uses explicit codecs. Coroutines' `META-INF/services` entries are rewritten by R8 and covered by its consumer rules. |
| Manifest components | All 11 activities, services, receivers and providers are kept by AAPT rules and present in the candidate's manifest. |
| Dynamic resources and assets | The exercise and routine artwork is name-resolved, so it is kept explicitly. Dream Routes maps, art and notices are assets, which the shrinker never touches. |
| Health Connect, coroutines, Compose, Material3, navigation | Covered by their library consumer rules. Verified at runtime (below). |
| Removed resources | Unused Material3 strings, compat notification dimensions, `ic_call_*`, and four legacy navigation drawables referenced only by a test. |

**Saving.** 50,359,252 → 22,865,325 bytes, or −27,493,927 bytes (−54.60%), against the matched unoptimised release build. DEX is −80.9% and resources −1.2%. See the results document for the full breakdown.

## Optimised-APK test infrastructure

The instrumented suites cannot run against the release build type, because it carries no test signing, and the test APK borrows app and library classes that R8 removes.

- **`optimisedTest` build type:** it inherits release code, shrinking and rules with `initWith release`, but signs with the local debug key. It is selected only with `-PrddOptimisedTests` and never published.
- **Generated keep rules:** that variant's extra rules come from the compiled tests, so the optimised code under test differs from release only where the tests need it:
  - **Referenced members:** R8 `TraceReferences` keeps every app and library member the tests reference.
  - **Inherited members:** every app-side supertype of a test-side class keeps its methods. An ASM scan of the same jars finds them.
  - **Test-only reflection and R fields:** listed in `app/proguard-optimised-test.pro`.
  - **Compose test host:** the variant adds `ui-test-manifest`, as debug does.
- **CI:** a manual run of the shared checks takes `optimised_android` and `android_api` (28, 35 or 36) inputs. Gradle then runs the draft gate's focused classes with `connectedOptimisedTestAndroidTest`. That run uses its own concurrency group and skips the Apple job. Pull-request and release runs are unchanged, and `scripts/test-android-gate.py` covers the new branch.

**Failures that isolated the harness gaps:**

1. **Missing `androidx.tracing.Trace`:** the test APK used a class R8 had removed. Fixed by generating rules with `TraceReferences`.
2. **Missing `CoroutineContext.Element.getKey`:** R8 removed `InfiniteAnimationPolicy`'s default `getKey`, which Compose's test environment inherits. A test fake of the app's `HealthGateway` hit the same problem.
3. **Test-only reflection:** migration steps, `AggregateRequest` fields and a name-dispatched `HealthConnectClient` proxy.
4. **R fields and the Compose test host activity.**

None of these involved production code paths.

## Defect exposed by the optimised build

**Symptom.** The optimised runs reproduced the Part 5C crash class, "Navigation graph has not been set":

- **API 28:** the legacy-shaped update notification;
- **API 35:** a cold-start reminder.

**Cause.** The 5C fix ran these effects after the loading gate, but `NavHost` sets its graph when the shell's content is laid out. That can come after a just-launched effect starts. The optimised build's timing made the race visible; the debug build is also exposed in principle.

**Change.** Both effects now wait for the navigation graph's first back-stack entry (`currentBackStackEntryFlow.first()`). Only then do they clear their request, which restarts the effect, and navigate.

**Unchanged.**

- Requests are still honoured once and never replayed on recreation.
- A reminder still opens only its own workout, or Today with the note.
- Nothing is started, completed or written.

**Tests.** The routing tests' waits now also treat a momentarily absent Compose hierarchy (during recreation or an activity hand-over) as "not yet". The test framework reports that state by throwing.

## H22-08 — Guava

| | Before | After |
| --- | --- | --- |
| **Resolved** | `guava:31.1-android` (requested by `connect-client` 1.1.0, plus `31.0.1-jre` from `kotlinx-coroutines-guava` 1.9.0), `failureaccess` 1.0.1, `listenablefuture` 9999.0 | `guava:33.7.2-android` with `failureaccess` 1.0.3 and `listenablefuture` 9999.0 |
| **Annotations** | `jsr305` 3.0.2, `checker-qual` 3.12.0, Error Prone 2.11.0, J2ObjC 1.3, JSpecify 1.0.0 | Error Prone 2.50.0, J2ObjC 3.1, JSpecify 1.0.1. JSR305 and checker-qual are gone from the graph. |

**Ownership.** Guava enters only through Health Connect's ListenableFuture interoperability. No first-party code imports Guava.

**Advisories.** From the Part 5A record. The repository-scoped session could not query the GitHub or OSV advisory APIs in 5D, so the ranges were not re-fetched.

- **CVE-2020-8908 and CVE-2023-2976:** fixed in 32.0.0.
- **CVE-2026-102554:** patched in 33.7.2-android.

33.7.2-android is the first Android release that covers all three. 33.8.0-android exists but was not taken, because there is no newest-by-default upgrade.

**Change.** One `constraints` entry in `app/build.gradle` with a `because` reason. No exclusions, forced resolution or other upgrades. `releaseRuntimeClasspath` was re-resolved, and the diff is limited to the rows above.

**Compatibility.**

- Guava's Android variant targets Java 8 bytecode and the release builds at minSdk 28 with no desugaring warnings.
- On the optimised APK at API 28, 35 and 36, `HealthConnectGatewayTest` (17 tests) passes. That includes:
  - the unchanged refresh with zero provider and repository work;
  - the 1/10/50 aggregate counters;
  - hydration and windowed reads;
  - permission loss;
  - transaction failure.

  The shared Health coordinator and Apple Health gateway tests also pass.

**Size effect.** −286 bytes on its own: DEX +1,056 bytes, offset by profile and metadata changes.

**Attribution.** Updated in `THIRD_PARTY.md`, its asset copy and `transitive-NOTICES.txt`. JSpecify, which was already shipped but unlisted, is now listed. The JSR305 BSD and checker-qual MIT notices were removed because neither ships any more.

**Status.** The packaged Guava is now a version outside the three advisories' affected ranges. This is a dependency-version statement, not a claim that the earlier code was exploitable or that the app is free of vulnerabilities, and it is not a complete audit.

## Preview and dev-only packaging

- **`ui-tooling-preview`:** moved from `implementation` to `debugImplementation`. No production source uses `@Preview`. `releaseRuntimeClasspath` no longer contains it. R8 had already removed its classes, so only a 6-byte version marker left the APK.
- **Other debug and test dependencies:** `ui-tooling`, `ui-test-manifest` and the test libraries were already absent from release, and `assembleRelease` with `lintDebug` passes. No other dev-only release dependency was found.

## Verification

**Commits:**

| Commit | Change |
| --- | --- |
| `e3bc314c` | R8, shrinking and the optimised-test variant |
| `13c34b92` | Guava |
| `262545e3` | Preview dependency |
| `506aa0a8`, `c7c27961` | CI input and contract test |
| `c70af03f` | Harness keep rules |
| `34f7ead5` | Navigation-graph wait |
| `7d75725c`, `efd364a7` | Test-wait tolerance |

### Optimised build on CI emulators (KVM)

The focused draft-gate list (the classes named in `RDD_FOCUSED_CLASSES`) ran against `connectedOptimisedTestAndroidTest`.

| API | Run on `7d75725c` | Result |
| --- | --- | --- |
| 28 | [47671192157](https://github.com/mmwiza1/Race-day-dreams/actions/runs/47671192157) | 875 tests started, 0 failed, 1 skipped (as in the debug gate) |
| 35 | [47671201424](https://github.com/mmwiza1/Race-day-dreams/actions/runs/47671201424) | 875 tests started, 0 failed, 1 skipped (as in the debug gate) |
| 36 | [47671210293](https://github.com/mmwiza1/Race-day-dreams/actions/runs/47671210293) | 875 tests started, 0 failed, 1 skipped |

The suites cover:

- Today, Plan, Calendar, Progress and Strength navigation;
- running coaching and treadmill save protection;
- native recording coordination and stores;
- the Health Connect gateway and coordinators;
- Strength, Gym Now and the exercise library with its filtering, artwork and guidance;
- Dream Routes maps and art;
- reminders and update routing;
- backup, privacy notices, upgrade fingerprint stability and themes.

**Earlier rounds** (kept for the record; each is diagnosed above):

- `506aa0a8`: the contract test was stale.
- `c7c27961`: test-harness keep gaps.
- `c70af03f`: the navigation-graph race and the hierarchy wait.

No job was retried for infrastructure reasons.

### Exact release APK (local, API 28 software emulator)

- **Badging, permissions and components:** identical to the matched build, including minSdk 28, targetSdk 35, four ABIs and 11 components. The candidate is not debuggable.
- **Launch:** installed in place over seeded 0.21 data and launched. Today rendered with the seeded plan and all bottom destinations.
- **Logs:** no crash or missing-class, missing-method or missing-resource lines. The only exception is the pre-existing `TextInclusionStrategy` verifier note on API 28.

### Upgrade (test-signed, local API 28)

**Strict check:**

1. 0.21 source (`28a75779`) debug build 9000, signed with a throwaway key, seeded the `UpgradePathTest` fixture.
2. The exact release candidate (9001, re-signed with the same throwaway key) was installed in place.
3. The optimised-test build (9002) was installed in place.
4. `UpgradePathTest` verify passed: the data fingerprint over every table and the appearance preference was identical, read by optimised code.

**Launch check.** Launching the release candidate in place writes the same two rows as a matched debug control: that week's review evidence and the empty `reminders.scheduled.v1` setting. The table-by-table dump diffs are byte-identical between the two. SQLite `integrity_check` returned `ok` and `foreign_key_check` found 0 violations, across 69 tables.

**Limitation.** This is not the authentic signed upgrade. It cannot be done without the production key, which Part 5D must not use. The signed 0.21 → candidate in-place upgrade remains a 5E gate.

### Debug draft gate (pull request)

- **Passed:** on `c7c27961` and `c70af03f`.
- **`7d75725c`:** failed one test on the update routing test's absent-hierarchy wait, which `efd364a7` corrects.
- **`efd364a7`:** [run 47673776601](https://github.com/mmwiza1/Race-day-dreams/actions/runs/47673776601) passed. `android-shared` and `apple-shared` passed, and the formatting job passed in [run 47673776629](https://github.com/mmwiza1/Race-day-dreams/actions/runs/47673776629). Later commits are docs-only (`[skip ci]`).

### Local checks

- **Formatting:** `format-code.py --check` passed.
- **Lint:** `:app:lintDebug` passed.
- **Draft-gate contract:** `scripts/test-android-gate.py` passed 25 of 25.
- **Release-gate scripts:** the schema, shared-schema, release-notes, screenshot-source and guidance-audit scripts passed. `cmp THIRD_PARTY.md` passed.
- **API 28 software emulator:**
  - the routing suites and `NavigationBackStackTest` passed 12 of 12 on both debug and optimised builds;
  - the previously failing optimised classes passed 42 of 42.

## Performance

**Not measured:** startup, memory and battery. No improvement is claimed.

**Unchanged by 5D:**

- **0.21 performance invariants:** zero provider and repository work on an unchanged refresh, exact-window aggregates, and no repeated route hydration. They pass on the optimised build.
- **0.19 recording, 0.20 coaching and Strength, and 0.22 hardening:** treadmill protection, recorded offset, horizon wording, reminder navigation, the update-crash fix and rollback.

## CI proposal

Debug and release now differ meaningfully, because release code is R8-optimised. The smallest release-gate adjustment is for one job of the ready-PR and main matrix (API 35) to also run the focused classes against `connectedOptimisedTestAndroidTest -PrddOptimisedTests`. That is roughly 15 minutes.

This has **not** been applied, because it changes the release workflow and needs owner approval. Until then, the manual `optimised_android` dispatch provides the evidence on demand.

## Rollback

| To undo | Revert | Effect |
| --- | --- | --- |
| R8 | `e3bc314c`, `c70af03f` | Restores the previous packaging. The CI input can stay or be reverted. |
| Guava | `13c34b92` | Returns to 31.1-android. |
| Preview dependency | `262545e3` | |
| Navigation-graph wait | `34f7ead5` | Safe to keep even without R8. |

No data or schema change is involved.

## Physical limits

No physical device was used. Galaxy S24 and iPhone checks remain open, as listed in the [acceptance plan](ACCEPTANCE_TEST_PLAN.md#physical-checks-still-open). Installed size, startup, memory and battery on the optimised build are not measured.
