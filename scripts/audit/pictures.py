#!/usr/bin/env python3
"""Audit only: archives captured pages (lossless WebP, no repeats) and writes SCREENSHOTS.md and data/screenshots.csv.
Usage: pictures.py CAPTURE_DIR   (without it, only the index is rebuilt)"""
import csv, glob, hashlib, json, os, sys
from PIL import Image
D = "docs/post-0.35-comprehensive-product-audit"; OUT = f"{D}/screenshots"
ev = json.load(open(f"{D}/data/evidence.json")); used = {}
for k, v in ev.items():
    for s in v["shots"]: used.setdefault(s, []).append(k)
if len(sys.argv) > 1:
    os.makedirs(OUT, exist_ok=True); seen = {}
    for f in sorted(glob.glob(sys.argv[1] + "/*.png"), key=lambda f: (os.path.basename(f)[:-4] not in used, f)):
        n = os.path.basename(f)[:-4]
        if os.path.getsize(f) < 1000: continue
        im = Image.open(f).convert("RGB"); h = hashlib.sha256(im.crop((0, 70, *im.size)).tobytes()).hexdigest()
        if h in seen and n not in used: continue
        if n not in used: continue
        seen[h] = n; im.save(f"{OUT}/{n}.webp", lossless=True, method=6)
name = {r["id"]: r["name"] for r in csv.DictReader(open(f"{D}/data/screens.csv"))} | {r["id"]: r["name"] for r in csv.DictReader(open(f"{D}/data/journeys.csv"))}
rows = []
for s, ids in sorted(used.items()):
    old = s.startswith("p:"); path = None
    if old:
        d, b = s[2:].split("/", 1); base = f"docs/{d}/" + (b if "/" in b else "screenshots/" + b)
        path = next((base + e for e in (".png", ".webp") if os.path.exists(base + e)), None)
    elif os.path.exists(f"{OUT}/{s}.webp"): path = f"{OUT}/{s}.webp"
    assert path, s
    n = s.split("/")[-1]; rows.append(dict(picture=n, source="Earlier release, page unchanged" if old else "This audit, published 0.35.0-test1", theme="dark" if any(w in n for w in ("dark", "big-")) else "light",
        text="large" if any(w in n for w in ("large", "big-", "200")) else "normal", screens=" ".join(i for i in ids if i[0] == "S"), journeys=" ".join(i for i in ids if i[0] == "J"), path=path))
for f in glob.glob(f"{OUT}/*.webp"): assert os.path.basename(f)[:-5] in used, f
with open(f"{D}/data/screenshots.csv", "w", newline="") as f:
    w = csv.DictWriter(f, rows[0].keys(), lineterminator="\n"); w.writeheader(); w.writerows(rows)
new = [r for r in rows if r["source"].startswith("This")]
o = [f"# Screenshot index\n\n{len(new)} pictures from this audit, full size, in `screenshots/`: Android 9 emulator, published app, invented data. {len(rows)-len(new)} earlier pictures are linked, not copied.\nThese are from 20A to 20H. Pictures from 20I, with iPhone, are in [SCREENSHOTS_20I.md](SCREENSHOTS_20I.md). The same list is in `data/screenshots.csv`.\n\n| Picture | Screens | Journeys | Text, theme | From |\n|---|---|---|---|---|\n"]
o += [f"| [{r['picture']}]({os.path.relpath(r['path'], D)}) | {'; '.join(i + ' ' + name[i] for i in r['screens'].split()) or '–'} | {r['journeys'] or '–'} | {r['text']}, {r['theme']} | {'this audit' if r in new else 'earlier'} |\n" for r in rows]
open(f"{D}/SCREENSHOTS.md", "w").write("".join(o)); print(len(new), "new", len(rows) - len(new), "earlier")
