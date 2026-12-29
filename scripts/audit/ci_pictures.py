#!/usr/bin/env python3
"""Index of the pictures the ordinary checks already make, so that they can be found and reused.

Usage: ci_pictures.py [IOS_NAMES]     IOS_NAMES: a text file with one iPhone picture name per line
A picture is valid for the code in this checkout only while `python3 scripts/screenshot-source.py` prints the source written beside it."""
import csv, glob, os, re, sys
ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "../.."))
OUT = f"{ROOT}/docs/assurance/campaign-001/data/ci-pictures.csv"
read = lambda f: open(f"{ROOT}/docs/screenshots/{f}").read().strip()
rows = []
for f in sorted(glob.glob(f"{ROOT}/docs/screenshots/*.png")):
    n = os.path.basename(f)[:-4]; w = n.split("-")
    text = "Largest" if re.search(r"large-font|huge", n) else "Normal"
    rows.append([n, re.sub(r"-(dark|light|large-font|huge)(?=-|$)", "", n), "Android 15", "Dark" if "dark" in w else "Light", text, f"docs/screenshots/{n}.png", read("source.sha256")[:12]])
for n in sorted(set(open(sys.argv[1]).read().split())) if len(sys.argv) > 1 else []:
    w = n.split("-"); rows.append([n, re.sub(r"-(dark|light|largest|standard)(?=-|$)", "", n), "iPhone", "Dark" if "dark" in w else "Light", "Largest" if "largest" in w else "Normal", "run 52511149099, ios-review-screenshots, until 2027-03-29", read("source.sha256")[:12]])
with open(OUT, "w", newline="") as o:
    c = csv.writer(o, lineterminator="\n"); c.writerow("picture scene platform theme text where source".split()); c.writerows(rows)
print(len(rows), "pictures,", len({(r[1], r[2]) for r in rows}), "scenes", {p: sum(r[2] == p for r in rows) for p in ("Android 15", "iPhone")})
