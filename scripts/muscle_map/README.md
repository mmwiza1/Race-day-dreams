# Muscle map geometry (build-time only)

The exercise guide muscle map (`sharedUi/src/commonMain/kotlin/org/racedaydreams/coach/anatomy/`)
draws one front and one back figure from a single generated geometry file. Nothing in this folder
ships in the apps; only the generated Kotlin does.

## Source and licence

- **Upstream:** Body Muscles 1.0.0 by Ivan Vulović, https://github.com/vulovix/body-muscles,
  commit `15c8085ee97cb94c51f92c75224416b15f955b5c` (16 Apr 2026). The npm 1.0.0 tarball does not
  contain the path data, so the repository commit is the asset source.
- **Licence:** Apache License 2.0. `body-muscles-LICENSE.txt` and `body-muscles-NOTICE.txt` are
  byte-identical copies of the upstream files. The app's `THIRD_PARTY.md` (and its bundled copy
  `app/src/main/assets/third_party.md`, shown in Settings → About on Android and iOS) carries the
  attribution, NOTICE text and list of modifications. `apache-2.0.txt` is already bundled.
- `body-muscles-geometry.json` holds the unmodified upstream paths (verified equal to the
  upstream TypeScript sources for both views).

## Modifications

Every upstream label is ignored; `build_master_geometry.py` assigns each path to one of the 23
`MuscleRegion` values (or to no region for head, hands, feet, joints and spine) after visual
checking, because several upstream labels did not match the drawn anatomy. The front shoulder
shape is split into lateral and anterior deltoid, and the front forearm into flexors (medial)
and extensors/brachioradialis (lateral). The full mapping table and its reasoning are in
`docs/strength-mobility-0.24/STAGE_I1_IMPLEMENTATION.md`.

## Rebuild

```bash
python3 scripts/muscle_map/build_master_geometry.py   # -> muscle-map-geometry.json
python3 scripts/muscle_map/generate_kotlin.py         # -> MuscleMapGeometry.kt
python3 scripts/format-code.py --apply                # the generated file is formatted like the rest
```

Then run `:sharedUi:testDebugUnitTest` (MuscleMapGeometryTest checks that every region is drawn,
on both sides, from parseable paths) and `:sharedDomain:jvmTest`.

## Adding or changing a region

1. Add the value to `MuscleRegion` (sharedDomain `MuscleTargets.kt`) with its label and the
   existing broad `BodyArea` it belongs to.
2. Assign paths to it in `build_master_geometry.py` and regenerate.
3. Never draw a deep muscle by colouring an unrelated surface shape; describe it in the
   exercise's `deepNote` instead.
