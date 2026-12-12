> **Stage I-1 update:** the geometry, licence copies and build script moved to
> [`scripts/muscle_map/`](../../../scripts/muscle_map/README.md), which is now the single source.
> The renders in this folder predate the Stage I-1 forearm split (flexors vs extensors) and are
> kept only as audit-checkpoint evidence. The production component is
> `sharedUi/.../coach/anatomy/MuscleMap.kt`.

# Muscle map proof of concept (development only, not packaged)

The design, decisions and limitations are in
[`../INSTRUCTION_AND_MUSCLE_MAP_AUDIT.md`](../INSTRUCTION_AND_MUSCLE_MAP_AUDIT.md).

## Licence and attribution

`body-muscles-geometry.json` is the SVG path data from **body-muscles 1.0.0**
(https://github.com/vulovix/body-muscles, commit `15c8085e`). It is licensed under
**Apache-2.0**, copyright 2024 Ivan Vulović. The licence and NOTICE are kept beside it:
[`body-muscles-LICENSE.txt`](../../../scripts/muscle_map/body-muscles-LICENSE.txt) and
[`body-muscles-NOTICE.txt`](../../../scripts/muscle_map/body-muscles-NOTICE.txt).

`muscle-map-geometry.json` is a **modified** derivative. The modifications are listed in the
header of `build_master_geometry.py`:
- regions are reassigned to our canonical IDs;
- the front shoulder cap is split into lateral and anterior deltoid.

If the master is shipped, the app must include the Apache-2.0 licence text and the NOTICE
attribution, for example in Settings → About → Open-source licences.

## Rebuild

```
python3 ../../../scripts/muscle_map/build_master_geometry.py   # upstream -> muscle-map-geometry.json
python3 render_muscle_map_poc.py      # writes HTML pages to /tmp/muscle-map-poc-pages
NODE_PATH=$(npm root -g) node render_pages.js /tmp/muscle-map-poc-pages/jobs.json
python3 -c "from PIL import Image;import glob,os;[(Image.open(f).save(f[:-4]+'.webp','WEBP',quality=88,method=6),os.remove(f)) for f in glob.glob('*.png')]"
```

Every WebP image here is the same master geometry. Only the region→role map in `CONFIGS` changes.

**Never use the upstream region IDs directly.** Several don't match their shapes (see the audit
§4.1). Canonical IDs come only from `build_master_geometry.py`.
