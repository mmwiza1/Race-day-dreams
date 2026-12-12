# Asset-based artwork experiments (development only)

Builds candidate guide images by editing copies of the existing original illustrations in
`app/src/main/res/drawable-nodpi/` (read only; never written). Nothing here ships in the app.

Setup (development venv, free PyPI packages):

    python3 -m venv /tmp/ivenv && /tmp/ivenv/bin/pip install numpy scipy pillow opencv-python-headless

Run from the repository root (WORK is any scratch directory):

    /tmp/ivenv/bin/python scripts/exercise_art_assets/pistol_poc.py WORK
    /tmp/ivenv/bin/python scripts/exercise_art_assets/zottman_poc.py WORK
    /tmp/ivenv/bin/python scripts/exercise_art_assets/kneeling_press_poc.py WORK
    /tmp/ivenv/bin/python scripts/exercise_art_assets/compose_poc.py WORK OUT_DIR

`artlib.py` holds the reusable helpers (figure masks, background model, object removal, part
placement, house background, shadows and arrows). Findings: 
`docs/strength-mobility-0.24/ARTWORK_PRODUCTION_POC.md` §11–§15.

## Reference-library validation

`kit_validation.py OUT_DIR [zottman|kneeling|bird]` builds candidates from
`docs/exercise-artwork/reference-library/` only; `library_comparison.py OUT_DIR` writes the review
sheets. See `docs/strength-mobility-0.24/LIBRARY_VALIDATION.md`.
