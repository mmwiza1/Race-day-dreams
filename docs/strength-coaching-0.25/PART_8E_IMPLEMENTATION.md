# Part 8E.3 exercise integration

Draft PR #67 continues from `70e22e175b3e39cc501173c87107af41124a7f2c`.
Approved preparation source is `a5e82f6fe20935e7ca27760680c39670363bd9de`
in draft PR #68. Part 8E.3 is staged for owner visual review. App version, main, and the published
0.24 build are unchanged. [Primary draft](https://github.com/mmwiza1/Race-day-dreams/pull/67) ·
[Preparation draft](https://github.com/mmwiza1/Race-day-dreams/pull/68)

## Catalogue, artwork and eligibility

| Addition | New IDs | Illustrations | Generation |
| --- | ---: | ---: | --- |
| F24-30 mobility | 49 | 49 | All manual. No strength PB, volume, working-set or recovery credit. |
| Q-Rope | 8 | 8 | All manual. Targets depend on anchor and resistance setting. |
| Gym | 7 | 11 | Five pass the role, equipment and experience gates. Overhead March and the jumping combination stay manual. |
| Total | 64 | 68 | 375 built-ins, up from 311. |

Guide and anatomical classifications are indexed for every new ID. Static stretches use the
existing striped map role. Text-only guidance covers tissues the map cannot draw. The exact
registered ID list lives in the reproducible [catalogue audit](catalogue-coaching-audit.csv).
Annual coaching simulation and eligibility reports were rerun. The original scenario snapshot
and the 69 exercise IDs selected across the existing matrix are unchanged. The eligible pool
gained the two hip-extension variations, the medicine-ball dead bug and the two staggered rows.
[Generation evidence](generation-eligibility.txt) · [Coaching baseline](coaching-simulation-baseline.txt)

The Q-Rope squat and squat-hold row use moderate recovery demand. The former repeats bilateral
extension and the latter sustains a loaded squat. The seated row, tall-kneeling pull, half-kneeling
diagonal pull, split-stance chest press, hammer curl and pressdown use low demand. An authored
exercise cannot bypass equipment, measurement or experience checks in the substitution engine.
The jumping combination uses a moderate recovery classification and a rep is one complete
three-landing cycle. It has no weight or estimated maximum.

The app gains 3,086,176 bytes of WebPs. The estimated APK increase from artwork alone is about
3.09 MB, plus catalogue/UI code and archive overhead. This is neither a signed APK size
measurement nor an installed-size estimate. The 68 WebPs were transferred byte-for-byte.
Production Bird Dog is unchanged, and the source library and native masters remain on PR #68.
The card and full-size sheets under docs add about 5.2 MiB to development review assets.
[Artwork and approval package](8e-artwork-review/README.md)

## Equipment, logging and history

- **F25-30:** `Q_ROPE` is an explicit specialist capability. Q-Rope can use standing and seated
  vertical pulls, standing inclined and horizontal pulls, and timed standing and seated pulls.
  Seated incline and side-on pulls retain their generic requirement pending equivalent
  setup evidence. Generic endless rope does not unlock specialist exercises. Neither broad
  equipment selection implies either specialist apparatus. The eight existing IDs are preserved.
  Setting labels remain separate from load. New specialist rope entries retain set history and
  training exposure, with no PB comparisons across uncalibrated resistance settings.
- **F25-29:** Shared configuration definitions drive the picker, the selected guide and artwork,
  load qualifiers, and the existing optional per-set configuration field. Shared live logging
  includes Gym Now and planned sessions. Android historical logging and saved-set editing retain
  the configuration in their draft codec. The iOS shared historical form supports choosing and
  editing a configured set during a session. Durable iOS historical drafts and the iOS manual
  historical PB screen remain Part 8G.
- Overhead March has one identity with five configurations. A lift and return of one knee is one
  rep, entered per side. Single implements use their own weight. Matched pairs use the weight per
  implement. The plate uses total weight. Like-for-like records remain separated by configuration.
  Weighted volume and e1RM are excluded because the weight stays overhead during the march.
  The loaded arm within a single-implement configuration is not tracked.
- Each staggered single-arm row rep moves one dumbbell and is logged per arm. Two 27 kg
  implements moved at once count 54 kg on the bilateral row. Ten reps per side and ten paired
  reps both produce 540 kg of completed work under those distinct conventions. Optional added
  resistance on the hip thrust and bridge uses total external load, with reps per side.
- Existing optional configuration JSON is unchanged. An unidentified configuration remains
  visible as “Configuration not recorded” and stays out of comparable PBs and known-load
  volume. Android self-reported PBs have no field for a configuration. New configured PB
  evidence belongs in a logged past workout. Existing manual evidence remains editable without
  assigning a configuration. No schema, historic records or backups are rewritten.

Keep the deferred opposing hand-to-knee dead bug, moving-arm dead bug and Q-Rope alternating
overhead triceps extension in preparation. All three lack sufficient movement verification.
[Gym preparation evidence](https://github.com/mmwiza1/Race-day-dreams/blob/a5e82f6fe20935e7ca27760680c39670363bd9de/docs/exercise-preparation-0.25/GYM_CONFIGURATION_REVIEW.md) ·
[Q-Rope preparation evidence](https://github.com/mmwiza1/Race-day-dreams/blob/a5e82f6fe20935e7ca27760680c39670363bd9de/docs/exercise-preparation-0.25/Q_ROPE_RESEARCH.md)

## Verification and next action

- Shared JVM domain **821 passed**, shared JVM storage **708 passed**, and shared Android UI
  unit **55 passed**, with zero failures. The existing backup and restore suites passed.
  New storage tests round-trip all five March configurations alongside an unconfigured set.
- All retained Java domain suites passed, including the production coaching simulations and
  the six-month replay. Guidance audit resolves 375/375 exercise guides and 14/14 routines,
  including the five configured artwork associations. The deterministic coaching scenario report
  is byte-identical to the pre-integration report.
- Android debug and instrumented test sources compiled, and both APKs assembled. The debug
  APK contains all 68 new 1200 × 800 images at 3,086,176 compressed bytes before archive
  overhead. Each image matches the preparation SHA-256. No development review assets were
  present in the APK. The 49 mobility IDs match the staged F24-30 source exactly.
- Two focused Android instrumentation tests passed on an API 28 software emulator at
  360 dp width. The production picker switched the artwork and text for all five configurations.
  I inspected the light and dark 200% text renders at 360 × 728 pixels, with 328 × 219 artwork.
  These captures use the production picker in the Compose test host.
  [Light plate](8e-artwork-review/overhead-march-plate-light.png) ·
  [Dark 200% kettlebell pair](8e-artwork-review/overhead-march-pair-dark-200.png)
- Pinned Kotlin and Java formatting, provenance verification and `git diff --check` passed.

Apple compilation, simulator validation and physical-device accessibility require separate
platform evidence and remain open. Keep the other 8F, 8G and 8H workstreams
parked pending the owner's approval. The owner supplies final visual acceptance before artwork
findings may be closed.
