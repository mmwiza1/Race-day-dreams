#!/usr/bin/env python3
"""Audit only: records the visual review of every production illustration, one row per file.

Every picture was viewed by the reviewer on contact sheets (16 to a sheet, 34 sheets); only the ones in NOTES were
looked at again at full size. The review covers the position shown, equipment, obvious body errors and drawing faults.
It is not a certification by a coach or clinician.
"""
import csv, pathlib, collections
ROOT = pathlib.Path(__file__).resolve().parents[2]
OUT = ROOT / "docs/post-0.35-comprehensive-product-audit/data"
ART = ROOT / "app/src/main/res/drawable-nodpi"
NOTES = {
    "guide_machine_row": ("Fault", "Shoes carry a mark that closely resembles a real sportswear logo"),
    "guide_decline_bench_press": ("Fault", "Shoes carry a mark that closely resembles a real sportswear logo"),
    "guide_banded_glute_bridge": ("Fault", "Shoes carry a mark that closely resembles a real sportswear logo"),
    "guide_banded_row": ("Fault", "Shoes carry a mark that closely resembles a real sportswear logo"),
    "guide_machine_chest_press": ("Check", "Shoe stripes resemble a real brand's pattern"),
    "guide_split_jerk": ("Check", "Shoe mark resembles a real brand's letter"),
    "guide_lying_windshield_wipers": ("Fault", "Stray white corner brackets are drawn round both feet in both positions"),
    "guide_landmine_press": ("Minor", "The bar and its floor pivot are cut off in the second position"),
    "guide_high_knees": ("Minor", "Both positions raise the same leg, so the alternation is not shown"),
    "guide_pop_squat": ("Minor", "The jump between the two positions is not shown"),
}
def main():
    exercise = collections.defaultdict(list)
    with open(OUT / "exercise-catalogue.tsv") as f:
        for row in csv.DictReader(f, delimiter="\t", quoting=csv.QUOTE_NONE): exercise[row["artwork"]].append(row["name"])
    files = sorted(p.stem for p in ART.glob("*.webp"))
    missing = set(NOTES) - set(files)
    assert not missing, missing
    with open(OUT / "illustration-review.csv", "w", newline="") as f:
        w = csv.writer(f); w.writerow(["file", "exercises", "use", "viewed", "result", "note"])
        for name in files:
            result, note = NOTES.get(name, ("No fault seen", ""))
            w.writerow([name, "; ".join(exercise[name]), "exercise" if exercise[name] else "variation or running guide", "yes", result, note])
    print(len(files), collections.Counter(NOTES.get(n, ("No fault seen",))[0] for n in files))
if __name__ == "__main__": main()
