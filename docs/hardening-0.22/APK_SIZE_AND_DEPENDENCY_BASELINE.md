# Published APK size and dependency baseline

## Verified artifact

Signed universal 0.21.0-test1 / 34, package `org.racedaydreams`, minSdk 28, target SDK 35. **50,395,827 bytes = 50.395827 MB = 48.061206 MiB**. ApkSigner v3 verifies with the single committed pin `e7af758a8ff6732ee5fd2e19ab34a85bad1d283ec8b277d83813d7c66afd929d`. APK SHA-256 `a0c8c8dc3c730014d6520ce436345ca06b2513a1749fb58574faa9f92de0ded9` matches the published checksum and manifest. `aapt` confirmed identity and no debuggable flag. Release metadata ties it to `28a75779f7be9ee67a305a52d5e372171216d79a`. [APK](https://github.com/mmwiza1/Race-day-dreams/releases/download/development/Race-Day-Dreams-0.21.0-test1.apk) · [Manifest](https://github.com/mmwiza1/Race-day-dreams/releases/download/development/Race-Day-Dreams-latest-update.json)

The independently downloaded, checksum- and signer-verified 0.20.0-test1 / 33 APK measured **50,313,907 bytes / 50.313907 MB / 47.983081 MiB**. The increase was 81,920 bytes (+0.163%). DEX grew by 86,204 bytes. The Android resource and native entry totals were unchanged. [0.20 APK](https://github.com/mmwiza1/Race-day-dreams/releases/download/development/Race-Day-Dreams-0.20.0-test1.apk)

## Ranked contents

Python ZIP central-directory accounting of all 478 file entries. Stored/deflated payload excludes the signing block, ZIP metadata and alignment padding. Uncompressed sum is the declared uncompressed entry size. These are download/container properties. Installed ART output, user data and runtime cache require independent measurement.

| Rank | Mutually exclusive entry group | Entries | ZIP payload bytes | Uncompressed bytes |
| --- | --- | ---: | ---: | ---: |
| 1 | DEX, all stored | 4 | 33,765,608 | 33,765,608 |
| 2 | Android `res/` and `resources.arsc` | 350 | 13,085,317 | 13,101,287 |
| 3 | Bundled assets | 43 | 3,336,529 | 6,326,197 |
| 4 | Manifest and other metadata | 77 | 69,942 | 181,480 |
| 5 | ABI-specific native libraries, all stored | 4 | 37,392 | 37,392 |
| | File entries total | 478 | 50,294,788 | 53,411,964 |
| | Container overhead | | 101,039 | |

- DEX is about **67%** of the APK. `classes.dex` 14,088,548 bytes, `classes2.dex` 560, `classes3.dex` 8,791,284, `classes4.dex` 10,885,216. This includes first-party/shared Kotlin, retained Java, bundled exercise catalogue and metadata compiled as code, and transitives. `ExerciseCatalog` and `ExerciseMetadataCatalog` are source-backed with no standalone catalogue data asset, so archive-entry accounting cannot isolate their DEX contribution.
- Images total **14,031,953** bytes across 334 APK entries, already counted above. Resource WebP contributes 12,000,072 bytes and PNG 559,155. Most illustrated exercise assets are generated/mapped into Android drawable resources. No packaged standalone TTF/OTF/TTC/WOFF entries were found. Fonts may be supplied by the platform and the framework.
- Offline Dream Routes maps total **1,811,873 compressed / 4,727,986 expanded bytes** across six maps. Dream art totals **1,472,726 bytes** across 20 WebP entries. Other assets total 51,930 compressed bytes including attribution, notices and ART profiles. Maps and illustrated guides are shipping functionality.
- The only native library is AndroidX graphics `libandroidx.graphics.path.so`. `arm64-v8a` 10,096 bytes, `armeabi-v7a` 7,252, `x86` 9,284 and `x86_64` 10,760. This APK does not contain JVM SQLite native binaries or Apple's Skiko binaries.
- SHA-256 grouping of nonempty asset entries found no byte-identical duplicate asset payloads. Normal repeated licence notices have compliance value.

### Reproduce

Download versioned APK and checksum, run `sha256sum -c`, `apksigner verify --verbose --print-certs` and `aapt dump badging`. Count `ZipFile.infolist()` entries excluding directories and sum `compress_size` and `file_size` by `classes*.dex`, `res/` + `resources.arsc`, `assets/`, `lib/` and remainder. Check `file size - sum(compress_size)` for the container overhead. Use byte counts for artifact comparison and keep any platform-installed size measurement separate. [Android APK Analyzer](https://developer.android.com/studio/debug/apk-analyzer)

## Resolved dependency graph

Ran cached Gradle offline `:app:dependencies --configuration releaseRuntimeClasspath` and `:sharedUi:dependencies --configuration iosArm64CompileKlibraries` at the pinned source. Both dependency reports resolved. APK `META-INF/*.version` and DEX entries cross-check selected Android components. The Apple graph is dependency evidence from Linux, without recompiling the shipped Native binary.

| Area | Components and resolution | Interpretation |
| --- | --- | --- |
| Android UI/navigation | Compose BOM 2025.07.00 resolves Compose UI/foundation/runtime 1.8.3, Material3 1.3.2 and preview tooling 1.8.3. Activity Compose 1.9.3, navigation-compose 2.8.5, Lifecycle 2.8.7, core/core-ktx 1.13.1. | Requested alternate versions converge. Two dependency paths do not mean duplicate payloads. Running/Strength/Settings depend on this stack. |
| Health Connect | `connect-client` and `connect-client-external-protobuf` 1.1.0, Guava 31.1-android, failureaccess 1.0.1, empty placeholder listenablefuture 9999.0. | Pin and scope a Guava experiment only. Keep the SDK and relocated Protobuf transport. No ordinary full Protobuf coordinate was resolved. The 1.1.0 external-artifact version is not an upstream Protobuf version. Establish upstream identity before applying a Protobuf CVE. |
| Shared Kotlin/storage | Kotlin stdlib/compiler 2.1.21, coroutines 1.9.0, kotlinx-datetime 0.6.2, kotlinx-serialization 1.7.3. Android system SQLite; Xerial SQLite JDBC 3.46.1.3 only in `jvmTest`. | Keep documented backup and portability behaviour. Xerial's 14.1 MB cached jar is test infrastructure and cannot save bytes from the APK. |
| iOS | Compose Multiplatform 1.8.2, Skiko 0.9.4.2, AtomicFU 0.25.0, common coroutine/date/serialization code. Static framework links system SQLite via cinterop, Apple HealthKit and Core Location via platform APIs. | Compose on each platform resolves a platform-specific stack. This inventory does not establish a performance reason to migrate them. |
| Preview/test packaging | Android release contains `ui-tooling-preview-android` version metadata; no production `@Preview` or preview import found. Its cached input AAR weighs 21,903 bytes. Full tooling and Compose test manifest are debug-only. Test libraries referenced in the test manifest are absent from the shipped manifest. | Preview is the clearest unused direct release declaration. Verify dependency insight after moving/removing it and measure delta. Tens of KB at most is a planning estimate, not the AAR's APK contribution. No other dev-only runtime payload established. |

## Security applicability

The shipped DEX contains the Guava classes. The review matched direct resolved coordinates against public advisories and searched app/shared source for the vulnerable API names and DEX disassembly for direct references. This is a scoped triage. It does not certify third-party transitive reachability, reflection, OS components or the entire supply chain.

| Advisory | Exact dependency and evidence | Disposition |
| --- | --- | --- |
| CVE-2023-2976 and CVE-2020-8908 | Guava **31.1-android** precedes the Android fix in 32.0.0. `FileBackedOutputStream` is packaged; inspected DEX invocations were internal to that class family. No production `Files.createTempDir` or `FileBackedOutputStream` call found. Backup, Health Connect and update staging use existing platform/private mechanisms. Affected library code is present, app exposure unconfirmed. | Evaluate a compatible newer patched Android Guava release once in 5D. Keep Health Connect future interop, old Android support and attribution. [CVE-2023-2976](https://github.com/advisories/GHSA-7g45-4rm6-3mm3) · [CVE-2020-8908](https://github.com/advisories/GHSA-5mg8-w23w-74h3) |
| CVE-2026-102554 | Public advisory lists Guava Android/JRE deserialization of `CompactHashMap`, `CompactHashSet` and `MapMakerInternalMap` and patched **33.7.2-android**. The packaged dependency is 31.1-android. No app entry point was found feeding untrusted input into Java `ObjectInputStream`. Backups/imports use versioned JSON/ZIP/XML and provider APIs. Earlier branch-specific behaviour was not dynamically tested. | If testing the Guava upgrade, choose a supported patched release covering all three, confirm resolution/minSdk and Health Connect legacy/new transports. Keep current input formats. [CVE-2026-102554](https://github.com/advisories/GHSA-xxph-c9ww-hj94) |
| Signing workflow scope | Current workflow requires the pinned signer and uses repository secrets through its existing release jobs. Historical secret-scope assumptions depend on service configuration. No workflow bypass or credential exposure reproduced. | Leave signing unchanged. Owner can inspect ruleset/environment settings separately if desired. |

## Size opportunities and cost

| Candidate | Estimate / evidence | Risk and decision |
| --- | --- | --- |
| R8 code shrinking and resource shrinking | 33.77 MB DEX is the addressable code pool. A 10% or 25% DEX reduction would save ~3.38 or ~8.44 MB before resource and alignment effects. These are sensitivity scenarios, not measured R8 savings. Resource pool 13.09 MB is predominantly runtime artwork, so its saving cannot be extrapolated. | **MEDIUM.** Best 5D experiment. Build a disposable release-equivalent candidate and record actual APK, mapping, usage and kept resources. Test the optimized artifact itself including dynamic artwork lookup, SQLite, keep rules, permissions, backup, recording, signed upgrade and API 28/35/36. Current CI deliberately tests equivalent unminified code. Preserve baseline variant until coverage is comparable. [Android R8 guidance](https://developer.android.com/topic/performance/app-optimization/enable-app-optimization) |
| Preview declaration | Input AAR 21.9 KB. APK effect probably small and may be zero with shrinking. | **SMALL.** Move out of release only if dependency resolution and APK diff demonstrate value or clearer ownership. Rerun lint and builds. |
| Native split | At most 37,392 bytes total native payload. An arm64-only APK drops 27,296 bytes before ZIP effects, about 0.054% of the full package. | Poor return for reduced compatibility and extra release/update paths. Keep the universal APK. |
| Image and archive work | Lossless tested PNG re-encoding with decoded RGBA equality saved only 1,025 bytes across eligible entries, ignoring alignment. It excluded compiled nine-patch chunks and does not prove metadata equivalence. No duplicate assets to deduplicate. | No broad resampling or repacking. Preserve readability, provenance, useful maps, guides and licences. |
| Dropping Guava/relocated Protobuf wholesale | Cached inputs ~2.79 MB and ~1.05 MB respectively, not APK DEX sizes. Health Connect requires the dependency paths. | Do not remove required transport. Use actual shrinking and narrowly targeted compatibility verification for security. |

No production build/proguard/resource/permission changes, new tooling dependencies, or architecture-specific release proposal were made in Part 5A.

## Part 5D outcome

The R8 and resource-shrinking candidate and the Guava remediation were measured and retained in Part 5D. The optimised release APK is **22,865,325 bytes** against 50,359,252 for the matched unoptimised build of the same source. DEX is 6,450,148 bytes, and Guava is 33.7.2-android. `ui-tooling-preview` is debug-only. The figures in this document describe the published 0.21 artifact and stay as the baseline. See [APK optimisation results](APK_OPTIMISATION_RESULTS.md).
