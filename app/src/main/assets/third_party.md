# Third-party software and engineering references

Original Race Day Dreams code is MIT. Dependency licences remain their own
licences; this inventory does not relicense them. No GPL source or commercial
training schedules are incorporated.

## Incorporated runtime/build/test dependencies

Direct dependencies are pinned below. Transitive versions are the actual versions
resolved by CI for this build, whose runtime graph is printed in the job logs.
AndroidX transitive modules are maintained by the same upstream project under
Apache-2.0. Review that graph and this inventory when versions change.

| Project / artifact | Version | Licence | Purpose / source / notices |
| --- | --- | --- | --- |
| Kotlin / Multiplatform, JVM, Android and Compose compiler plugins, standard library | 2.4.21 | Apache-2.0 | Android integration language; [source](https://github.com/JetBrains/kotlin/tree/v2.4.21). Licence retained in assets. |
| Compose Multiplatform | 1.8.2 | Apache-2.0 | Shared existing Compose UI for Android/iOS; [source](https://github.com/JetBrains/compose-multiplatform/tree/v1.8.2). Apache terms retained in assets; platform libraries keep their own notices. |
| Skiko and Skia graphics engine (iOS app only) | Resolved by Compose Multiplatform 1.8.2 | Apache-2.0 (Skiko) / BSD-3-Clause (Skia) | Statically linked rendering engine in the iOS Compose framework; [Skiko](https://github.com/JetBrains/skiko), [Skia](https://skia.org/). Skiko 0.9.4.2 bundles Skia m132 (a00c390e98). Skia BSD notice bundled in the iOS app as `skia-LICENSE.txt`; Android uses the platform renderer. Skia's bundled components — Adobe DNG SDK, Expat (MIT), HarfBuzz (Old MIT), ICU (Unicode V3), libjpeg-turbo (IJG/BSD-3/zlib), libpng, libwebp (BSD-3 + patents), piex (Apache-2.0) and zlib — were inventoried from the static libraries in the Maven-verified Skiko klib; their exact pinned licence texts ship in the iOS app as `ios-native-NOTICES.txt` (source `iosApp/licences/`). |
| kotlinx.coroutines Multiplatform/core/Android/test | 1.9.0 | Apache-2.0 | Off-main IO, structured concurrency and StateFlow; [source](https://github.com/Kotlin/kotlinx.coroutines/tree/1.9.0). Licence retained in assets. |
| kotlinx-datetime | 0.6.2 | Apache-2.0 | Shared exact timestamps and JVM Instant adapters for optional health observations; [source](https://github.com/Kotlin/kotlinx-datetime/tree/v0.6.2). Apache terms retained in assets. |
| kotlinx-serialization JSON/core | 1.13.0 | Apache-2.0 | Portable explicit DOM codecs for existing local JSON formats; [source](https://github.com/Kotlin/kotlinx.serialization/tree/v1.13.0). Full upstream licence retained in assets. |
| SQLite (Apple system library) | OS-provided | Public domain | Native persistence uses the existing SQLite schema; [upstream dedication](https://sqlite.org/copyright.html). No separate SQLite distribution or provider service. |
| SQLite JDBC | 3.46.1.3 | Apache-2.0 / bundled SQLite public domain | JVM storage contract tests ONLY, excluded from app runtime; [source](https://github.com/xerial/sqlite-jdbc/tree/3.46.1.3). |
| AndroidX Compose BOM | 2025.07.00 | Apache-2.0 | Pins UI/runtime/foundation 1.8.3 and Material 3 1.3.2; [AndroidX](https://android.googlesource.com/platform/frameworks/support/). |
| Compose UI, Foundation, Material 3, previews/tooling | BOM-managed | Apache-2.0 | Accessible declarative UI; AndroidX copyright/licence notices below. Tooling is debug-only. |
| AndroidX Activity Compose | 1.9.3 | Apache-2.0 | Activity and result/permission integration; AndroidX. |
| AndroidX Navigation Compose | 2.8.5 | Apache-2.0 | Local navigation; AndroidX. |
| AndroidX Lifecycle runtime/viewmodel Compose and process | 2.8.7 | Apache-2.0 | Lifecycle-aware presentation and foreground activity checks. [AndroidX](https://developer.android.com/jetpack/androidx/releases/lifecycle) |
| AndroidX Health Connect client | 1.1.0 | Apache-2.0 | Optional local health-provider reads; [source](https://android.googlesource.com/platform/frameworks/support/+/androidx-main/health/connect/). |
| AndroidX transitive Core, Collection, SavedState, Annotation, ProfileInstaller and related modules | Resolved by pinned graph | Apache-2.0 | Support libraries from AndroidX; no analytics or network service. |
| Protocol Buffers code used by Health Connect client | Resolved/relocated upstream component | BSD-3-Clause | Serialization in AndroidX Health Connect. [Source](https://github.com/protocolbuffers/protobuf); BSD licence retained in assets. |
| Guava (`com.google.guava:guava`) | 33.7.2-android | Apache-2.0 | Health Connect / AndroidX async interoperability. Pinned by an app build constraint over the 31.1-android requested by Health Connect (0.22 Part 5D, advisory remediation); [source and licence](https://github.com/google/guava/tree/v33.7.2). Attribution in `transitive-NOTICES.txt`; Apache terms bundled. |
| Guava failureaccess (`com.google.guava:failureaccess`) | 1.0.3 | Apache-2.0 | Internal future interoperability; [component](https://github.com/google/guava/blob/v33.7.2/futures/failureaccess/pom.xml). Guava notice and Apache terms bundled. |
| Guava listenablefuture (`com.google.guava:listenablefuture`) | 9999.0-empty-to-avoid-conflict-with-guava | Apache-2.0 | [Empty conflict-avoidance artifact](https://github.com/google/guava/blob/v33.7.2/futures/listenablefuture9999/pom.xml); implementation comes from Guava. Apache terms bundled. |
| Error Prone annotations (`com.google.errorprone:error_prone_annotations`) | 2.50.0 | Apache-2.0 | Static-analysis annotations; [component declaration](https://github.com/google/error-prone/blob/v2.50.0/annotations/pom.xml). Author notice and Apache terms bundled. |
| J2ObjC annotations (`com.google.j2objc:j2objc-annotations`) | 3.1 | Apache-2.0 | Guava's cross-platform annotations; [source](https://github.com/google/j2objc/tree/master/annotations), [licence](https://github.com/google/j2objc/blob/master/LICENSE). Author notice and Apache terms bundled; no Objective-C runtime incorporated. |
| JSpecify annotations (`org.jspecify:jspecify`) | 1.0.1 | Apache-2.0 | Nullness annotations used by Guava and AndroidX; [source and licence](https://github.com/jspecify/jspecify). Apache terms bundled. |
| JetBrains annotations (`org.jetbrains:annotations`) | 23.0.0 | Apache-2.0 | Kotlin/JVM nullability and contract annotations; [exact licence](https://github.com/JetBrains/java-annotations/blob/23.0.0/LICENSE.txt). JetBrains notice and Apache terms bundled. |
| Gradle wrapper/distribution | 8.11.1 | Apache-2.0 plus included-component notices | Build only; [upstream notices](third_party/gradle-LICENSE.txt). |
| Android Gradle Plugin | 8.9.2 | Apache-2.0 | Build only; Android Open Source Project. |
| Android SDK/build tools | Platform 36 / tools 35.0.0 | Package-specific SDK terms | Developer toolchain; not application code. |
| AndroidX Test runner/core/ext JUnit | 1.6.2 / 1.6.1 / 1.2.1 | Apache-2.0 | Instrumentation tests only; [source](https://github.com/android/android-test). |
| AndroidX Espresso core | 3.6.1 | Apache-2.0 | Native View interoperability tests during incremental Compose migration; AndroidX Test. |
| Compose UI test JUnit4/test manifest | BOM-managed | Apache-2.0 | Instrumentation/debug support only. |
| JUnit 4 and Hamcrest (test transitive) | Resolved by AndroidX Test | EPL-1.0 / BSD-3-Clause | Test APK only; [JUnit](https://github.com/junit-team/junit4), [Hamcrest](https://github.com/hamcrest/JavaHamcrest). Gradle notices retain corresponding test-component notices. |

Apache-2.0 terms and upstream Kotlin/coroutines notices, the protobuf BSD notice,
and `transitive-NOTICES.txt` are
bundled under app assets and accessible from Settings offline. AndroidX works are
Copyright The Android Open Source Project / The Android Open Source Project
authors and are licensed under Apache License 2.0. No AndroidX, Kotlin or
Health Connect source files were copied into this project's MIT source.
Dependencies are linked through their published artifacts.

## CI-only actions

These actions execute in GitHub Actions and are not bundled in the application.
Their licence files were checked at the configured major-version refs.

| Action / source | Ref | Licence | Purpose |
| --- | --- | --- | --- |
| [actions/checkout](https://github.com/actions/checkout) | v5 | MIT | Repository checkout |
| [actions/setup-java](https://github.com/actions/setup-java) | v5 | MIT | CI JDK |
| [android-actions/setup-android](https://github.com/android-actions/setup-android) | v3 | MIT | Android SDK setup |
| [gradle/actions](https://github.com/gradle/actions) | v4 | MIT | Gradle setup/cache |
| [reactivecircus/android-emulator-runner](https://github.com/ReactiveCircus/android-emulator-runner) | v2 | Apache-2.0 | Emulator device tests |
| [actions/upload-artifact](https://github.com/actions/upload-artifact) | v4 | MIT | APK/test-report artifacts |

## Engineering references, no incorporated source

| Reference | Review / decision |
| --- | --- |
| [Google Now in Android](https://github.com/android/nowinandroid) | Architecture Learning Journey consulted for unidirectional data flow; its complexity and source are not copied. Apache-2.0. |
| [Google Android Health Samples](https://github.com/android/health-samples) | Health Connect manager and manifest API patterns consulted. Original adapter implementation; no copied sample code/assets. Apache-2.0. |
| [OpenTracks](https://github.com/OpenTracksApp/OpenTracks) | Approved engineering direction for future offline recording; no recorder source incorporated. Apache-2.0. |
| [android-gpx-parser](https://github.com/ticofab/android-gpx-parser) | Apache-2.0; README recommends 2.3.1/JitPack, declares unmaintained status and a Joda-Time Android dependency. Runtime adoption deferred pending compatibility/maintenance review. |
| [JPX](https://github.com/jenetics/jpx) | Apache-2.0; current branch requires a newer Java toolchain than this app. An older Java-17 release still needs Android XML/API verification. No dependency included. |
| [Vico](https://github.com/patrykandpatrick/vico) | Apache-2.0 candidate evaluated against current small chart scope. Accessible native bars/text meet this increment; no Vico dependency included. |
| [MapLibre](https://github.com/maplibre/maplibre-native) | Future optional open map stack; not included. Verify exact component/version licence before adoption. |
| TrainingPlanKit, TLR, Zoned, Tempo | Approved conceptual references for future testing/analytics/portability/shoe UX. No source or assets incorporated; exact selected versions/notices require review before reuse. |
| RunnerUp, FitoTrack, C2K | GPL reference/ideas only. No source incorporated. |

The NHS published Couch to 5K schedule has not been copied or implemented here.
Its current schedule and applicable reuse terms must be verified before that
programme is added. No NHS app source, audio, UI, branding or proprietary assets
are used, and no NHS endorsement is implied.

## 0.3.0-test1 additions

No new runtime, build or test dependency was incorporated. Scheduling, strength
analytics and scoring are original MIT application code. Android's existing
`UiAutomation.takeScreenshot()` and the existing AndroidX Compose instrumentation
tools capture actual screens; no image-generation or screenshot-library runtime
is shipped. Capture fixtures are in the test APK only.

Choco (BSD-3-Clause) and Timefold (Apache-2.0) hard/soft constraint concepts were
considered; neither library, source nor prescription data is incorporated. For a
seven-day search space, original bounded enumeration avoids Android compatibility,
APK size, Java-runtime and maintenance costs. No TrainingPlanKit, TLR, Open-Coach,
Long Run Hybrid Coach or other reference-project source/schedule data was copied.
Scientific/formula references are documented in TRAINING_ENGINE.md; arithmetic
and product heuristics are not presented as independently validated coaching.


## 0.4 increment

No runtime, build or screenshot dependencies added. Charts, scheduling, review,
durability, reconciliation and mass conversions are original project code.
No proprietary provider SDK is incorporated. Direct-provider scaffolding is removed
in 0.5; Health Connect remains supported. No new runtime dependencies were added.

## Original 0.5 assets and engineering

The exercise catalogue, technique copy and schematic Compose drawings are original
Race Day Dreams work licensed with this MIT repository. No exercise photography,
commercial schedules or GPL/AGPL source/assets were incorporated. Scientific papers
are references, not copied programme tables: see docs/STRENGTH_PROGRAMMING.md.

## Native run increment — engineering references

OpenTracksApp/OpenTracks (Apache-2.0), services/TrackRecordingService.java and recording
manager separation, reviewed 23 October 2026: foreground ownership, sensor lifecycle,
notification and bounded recording context informed the original RDD implementation.
No OpenTracks source/assets were copied or materially adapted. Existing platform Android
LocationManager, Bluetooth SIG Heart Rate profile and Android XmlPullParser are used;
no parser/sensor runtime dependency added. Official AndroidX Health Connect API source
(Metadata/Device, Apache-2.0) was consulted for record identifiers/write metadata.
No GPL/AGPL source, Garmin FIT SDK, proprietary provider SDK or map library was added.

## Prompt 2 original content

No runtime dependency, external route dataset, official marathon graphic, GPL code or
photograph is added. The 14 supportive movement descriptions/line figures, 13 routines,
execution/cue/prediction rules and five city-inspired Dream Route schematics are original
Race Day Dreams work under this repository's MIT licence. The drawings are not actual
or official surveyed marathon courses. No source geometry was copied. Platform Android
TextToSpeech/AudioFocusRequest/VibrationEffect are used directly; no OpenTracks audio
source was adapted. Existing Apache-compatible engineering references remain references.

## 0.8 original assets and research

No runtime/build dependency added. Semantic surfaces, technique figures, offline route
rendering, landmarks and v2 Dream drawing anchors are original MIT project work.
No organiser map, GPX, screenshot, logo, typography or map tiles were incorporated.
Factual course research/reuse assessment is recorded in docs/DREAM_ROUTES.md. A public
GPX download is not treated as a redistribution licence.

## 0.8.1 artwork checkpoint

The catalogue-wide exercise and routine WebPs are original generated
illustrations created for this project from original movement descriptions. They
are bundled offline and contributed under the project MIT licence. No third-party
exercise photographs/assets or organiser graphics were copied. Owner references
are development acceptance documents, separate from production assets. Coverage
and review are tracked in docs/exercise-artwork/README.md; all174 canonical exercises
and14 routine movements have illustrated guidance. Actual-build design acceptance
is a separate release gate and is not implied by the completeness test.

The Berlin2014 geographic dataset in docs/dream-route-data derives
only coordinates from alexdjulin/running-events-map's participant GPX, under MIT
(copyright2023 Alexandre Donciu-Julin). The original licence/source blob and
transformations are retained there. New Berlin assignments use its separately versioned
`berlin-2014-geo-v1` projection; historical assignments keep their old geometry.
The full source MIT notice is bundled in assets/licences/berlin-2014-MIT.txt
and readable in Settings. No provider metadata or health samples are included.

## Tokyo2026 position dataset (0.8.1 checkpoint)

Approximate participant coordinates adapted from kekomat/marathon-gpx-dataset,
explicitly dedicated under CC0-1.0. Source https://github.com/kekomat/marathon-gpx-dataset
at commit5bff087d82353ec64df84873bbc1a246f8a25aae. Only simplified original positions
are bundled; no biometric data, timestamps or identity. Not certified/official course
geometry. See docs/dream-route-data/tokyo-2026.json and TOKYO_SOURCE_LICENCE.txt.
Full CC0 text is bundled in assets/licences/tokyo-2026-CC0.txt and readable in Settings.
No source implementation, Garmin SDK, remote tiles or runtime download was added.

## London historical coordinate line (0.8.1 checkpoint)

The London historical route line adapts164positions from Georgios Karamanis'
MIT-licensed `gkaramanis/tidytuesday` GeoJSON, frozen at
f56d74b9e21891c67a9f616b2ccfc7bbcba74a74. No R source, map image or organiser artwork
is copied. Source publication2023 is not a claimed event edition; survey accuracy
is unspecified. Full original notice ships in
assets/licences/london-historical-MIT.txt and is readable in Settings. Complete
source/blob/transform/limitations are in docs/dream-route-data/london-historical.json.

## London 2026 course line (0.44, ODbL-1.0)

New London runs and journeys use `london-2026-geo-v1`: 742 positions along the streets that
the organiser publishes, taken from road centre lines of the Overture Maps transportation
theme, release 2026-12-16.0. © OpenStreetMap contributors, Overture Maps Foundation. The road
data and this line stay under ODbL-1.0, separate from the application's MIT code. No organiser
map, logo or GPX was copied. Segment identities, street order and limitations are in
docs/dream-route-data/london-2026.json. Runs shown on the earlier line keep it.

## New York2026 geographic course data (ODbL-1.0)

New assignments use `new-york-2026-geo-v1`,371 retained XY positions from
MARATHON TRIP's explicitly offered ODbL course-line data. © OpenStreetMap
contributors; course-line preparation by MARATHON TRIP. The documented source
EPSG:26918 frame/anchor is preserved; uniform north-up scaling adds no invented
coordinates. The approximate42.67km retained centreline is separate from the
42.195km equivalent-progress axis. Not official/certified geometry or navigation.

The source, SHA256, transformation and complete retained coordinate database are
in `docs/dream-route-data/new-york-2026.json`. That data and its generated coordinate
array remain ODbL-1.0; original application code remains MIT. Source attribution and
full ODbL text are bundled and readable in Settings. No third-party application
code, tiles, buildings, films, photographs, elevation or marketing art are copied.
Old geometry IDs/preferences/assignments remain unchanged. The source's2026 context
is documented without claiming survey accuracy or verification of every start variant.

## Annual Marathon de Paris2026 geographic data (ODbL-1.0)

New Paris assignments use the annual **Schneider Electric Marathon de Paris2026**,
not the Olympic event. RDD reconstructs the statutory street itinerary from actual
OpenStreetMap nodes, via Geofabrik's22October2026 Île-de-France extract. Police
order2026-00388 articles16,18–20,22 establish the annual route; the ASO2026 guide
corroborates start/finish junctions. No organiser artwork/stroke is copied.

All1960selected positions and550source way IDs/versions, node order, factual sources,
SHA256s and transformations are offered in `docs/dream-route-data/paris-2026.json`
and `paris-2026-osm-evidence.json`. This coordinate database and its derived drawing
remain ODbL-1.0, separately from MIT app code. Full licence/notice is bundled.
Approximate road/pedestrian and junction-lane choices are not a certified racing
line:43.22km source geometry is separate from42.195km equivalent progress.
No source software, proprietary tiles, organiser logos/branding or elevation copied.

The prior `paris-2024-olympic-geo-v1` remains immutable ONLY for existing saved
assignments, with its Thomas Krakow/Running-tomy Commons ODbL notice retained.
It is no longer eligible for new Paris assignments and is never relabelled annual.

## Original city context (0.8.1)

Landmark anchors use twelve verified Wikidata P625 positions (CC0-1.0), plus three
New York anchors from the explicitly ODbL-offered MARATHON TRIP course data. Thames
and Seine centrelines retain original Natural Earth10m source positions (public
domain). These are symbolic-width centrelines, not surveyed river banks/street maps.
Exact sources, statement IDs, frozen Natural Earth commit/hash, licences, retained
coordinates and limitations: docs/dream-route-data/city-context.json. Reproduce all
projections offline with scripts/generate-dream-context.py --check. The NYC anchor
database retains ODbL; app wrapper and original Canvas illustrations remain MIT.

Miniature landmark illustrations are original RDD Canvas work. No building images,
organiser maps, remote tiles or source application code copied. Source links:
https://www.wikidata.org/wiki/Wikidata:Licensing
https://www.naturalearthdata.com/about/terms-of-use/

## Offline geographic context data (0.8.1)

All five geographic Dream Routes now use original RDD styling of a bounded ODbL
extract from OpenFreeMap's frozen `planet/20261018_080001_pt` OpenMapTiles-schema
OpenStreetMap data. Visible credit: **OpenFreeMap © OpenMapTiles · © OpenStreetMap
contributors · ODbL**. The database remains ODbL; original reader/projection/renderer
code remains MIT. No third-party code, images, map styles, icons, fonts, SDK or
runtime network client is incorporated. No runtime dependency/permission added.

The provider explicitly permits bounded offline downloads at
https://openfreemap.org/tos/ . Development used67tiles/10,342,383bytes/3parallel
requests with an identifying User-Agent, below its3000tile/50MB/4request limits.
The OSMF vector service's different no-offline policy was reviewed and respected;
its research tile is excluded from all retained data. No proprietary tiles used.

Machine-readable retained coordinates, exact frozen URLs/SHA256s, bounds and
simplification notes: `docs/dream-route-data/basemap-*.json`. These derived
geographic databases and the projected `assets/dream-basemaps/*.rddmap` are offered
under ODbL. Full licence and attribution notice are bundled/readable in Settings.
The app ships compact data only, not source tile archives. Original lightweight
MVT wire/geometry decoder is a development tool, not copied software or a new app
dependency. Context is decorative/approximate, never used as run distance evidence.

## 0.8.2 original Dream Routes artwork

Five city heroes and fifteen landmark-poster WebPs are original generated illustrations
created for Race Day Dreams from original architectural descriptions, contributed under
the project MIT licence. No tourism photograph, organiser artwork, logo, sponsor identity
or third-party illustration was copied. Decorative hero compositions do not represent
geographic landmark positions. Exact source-plate hashes, processing/crops and asset
hashes are recorded in docs/dream-artwork-0.8.2.json. Existing geographic datasets, ODbL
notices and source licences are unchanged; maps remain coordinate/vector rendered.
No runtime/build dependency or permission was added.

## Build-only source formatting tools

The 0.9 architecture surfaces are checked by ktfmt 0.54
(https://github.com/facebook/ktfmt) and google-java-format 1.24.0
(https://github.com/google/google-java-format), both Apache-2.0. These are pinned
developer/CI executables, downloaded from Maven Central with pinned SHA-256
validation; no formatter source or JAR ships in the Android APK. No third-party
implementation is adapted into app/domain code. See docs/FORMATTING.md.

## GPS engineering comparison (0.10.1)

OpenTracks (Apache-2.0), RunnerUp (GPL-3.0-or-later in reviewed tracker files) and
GPSTest (Apache-2.0) were inspected as engineering references only. No source was
copied or incorporated, no runtime dependency was added and this does not relicense
Race Day Dreams. Pinned revisions, file paths, decisions and the inaccessible current
Codeberg limitation are recorded in [the review](docs/GPS_ENGINE_REVIEW_0_10_1.md).

### General protein guidance references (0.11)

Original calculations/wording draw on Thomas/Erdman/Burke2016 (ACSM joint position statement,
DOI10.1249/MSS.0000000000000852) and Jäger et al.2017 (ISSN protein/exercise position stand,
DOI10.1186/s12970-017-0177-8). These factual references do not introduce bundled third-party
content, an app dependency, runtime download or a licence change. See docs/BODY_GUIDANCE_0_11.md.

## 0.11 original catalogue additions

The additional instructional WebPs and movement copy are original project contributions,
generated from original movement specifications and individually reviewed for framing,
equipment, limb placement and resistance direction. No stock image, scraped exercise art or
commercial guide was used. Artwork is contributed under MIT; exact file hashes, sizes and
review provenance are maintained in docs/exercise-artwork/asset-provenance.json. Bundled
illustrations are general instruction, not individual form assessment. No runtime service,
image download or new library is required.

## Body Muscles anatomical drawing (0.24)

The muscle map on exercise guides is drawn from vector paths derived from Body Muscles
1.0.0 by Ivan Vulović (https://github.com/vulovix/body-muscles, commit
15c8085ee97cb94c51f92c75224416b15f955b5c), licensed under the Apache License, Version 2.0
(bundled as apache-2.0.txt). Upstream NOTICE: "Body Muscles / Copyright 2024 Ivan Vulović /
This product includes software developed by Ivan Vulović.
https://github.com/vulovix/body-muscles".

Modifications by Race Day Dreams: the paths were extracted into
sharedUi/.../anatomy/MuscleMapGeometry.kt, every path was reassigned to the app's own muscle
regions (several upstream labels did not match the drawn anatomy), and the front shoulder and
forearm shapes were split into separate regions. Upstream identifiers, styling and code are
not used. The copied LICENSE and NOTICE and the build scripts are in scripts/muscle_map/. No
runtime library or download is added.
