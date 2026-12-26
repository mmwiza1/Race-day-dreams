#!/usr/bin/env python3
"""Audit 20I only: keeps one full-size picture for each screen and platform, plus those that prove a finding.
Usage: pictures_20i.py WALK_FOLDER. Writes screenshots/20i/, data/screenshot-index-20i.csv and SCREENSHOTS_20I.md."""
import csv, glob, json, os, re, sys
from PIL import Image
sys.path.insert(0, os.path.dirname(__file__))
from evidence_20i import MAP
D = "docs/post-0.35-comprehensive-product-audit"; R = sys.argv[1]; OUT = f"{D}/screenshots/20i"; os.makedirs(OUT, exist_ok=True)
I = list(csv.DictReader(open(f"{D}/data/screenshots-20i.csv"))); names = {r["id"]: r["name"] for r in csv.DictReader(open(f"{D}/data/screens.csv"))}
stem = lambda f: re.sub(r"-\d+$", "", f[:-4]); page = lambda f: int((re.search(r"-(\d+)\.png$", f) or [0, 1])[1])
SE = "51948764204/walk-ios-n"
# Pictures that prove a finding: finding ids, run/job/picture.
PROOF = [("FUNC-04", "51948764204/walk-ios-m/hx-review2-1"), ("FUNC-04", "51948764204/walk-ios-m/hx-review2-5"), ("FUNC-05", "51936890193/walk-ios-a/widgets-1"), ("FUNC-05", "51936890193/walk-ios-a/widget-setup-1"),
 ("NAV-05", "51948764204/walk-ios-m/gym-detail-1"), ("NAV-05", "51948764204/walk-android-last6/gym-detail-1"), ("ACC-05", "51948764204/walk-android-last6/live-empty-tap"), ("UI-06", "51944172522/walk-android-fix5/pb-form-invalid"),
 ("NAV-08", "51948764204/walk-ios-m/recover-strength-1"), ("NAV-06", "51942294257/walk-ios-d/plan-active-1")]
pick = {}
for s, stems in MAP.items():
    for p in ("android", "iphone"):
        c = [r for r in I if r["platform"] == p and s in r["screens"].split() and f"{r['run']}/{r['job']}" != SE]
        c = c or [r for r in I if r["platform"] == p and s in r["screens"].split()]
        order = {n: k for k, n in enumerate(stems.split())}; key = lambda r: order.get(r["picture"][:-4], order.get(stem(r["picture"]), 99))
        if c:
            b = min(c, key=lambda r: (key(r), page(r["picture"]), -int(r["run"]))); pick.setdefault((b["run"], b["job"], b["picture"]), set())
for s in ("S010", "S020", "S090", "S110", "S190"):   # the main pages also in the dark and with large text
    for p in ("android", "iphone"):
        for t in ("dark", "large", "huge"):
            c = sorted((r for r in I if r["platform"] == p and s in r["screens"].split() and r["picture"].startswith(t)), key=lambda r: (page(r["picture"]), -int(r["run"])))
            if c and not (t == "huge" and any(x["picture"].startswith("large") and s in x["screens"].split() and x["platform"] == p for x in I)): pick.setdefault((c[0]["run"], c[0]["job"], c[0]["picture"]), set())
se = [r for r in I if f"{r['run']}/{r['job']}" == SE and r["picture"] in ("live-1.png", "climb-live-empty-1.png", "home-new-1.png", "gymnow-1.png", "start-choice.png")]
for r in se: pick.setdefault((r["run"], r["job"], r["picture"]), set())
for f, x in PROOF:
    a, b, c = x.split("/"); m = glob.glob(f"{R}/{a}/{b}/shots/{c}.png") or glob.glob(f"{R}/*/walk-{b.split('-')[1]}-*/shots/{c}.png"); assert m, x
    q = m[0].split("/"); pick.setdefault((q[-4], q[-3], q[-1]), set()).add(f)
J = {}
for r in csv.DictReader(open(f"{D}/data/journeys.csv")): J[r["id"]] = r
JP = json.load(open(f"{D}/data/journeys-20i.json")) if os.path.exists(f"{D}/data/journeys-20i.json") else []
def state(n):
    for w, t in (("invalid", "Invalid input"), ("empty", "Empty"), ("ask", "Question before a change"), ("saved", "Saved"), ("paused", "Paused"), ("live", "Active workout"), ("interrupted", "Interrupted"), ("recover", "Interrupted"), ("years", "Five years of data"), ("denied", "Permission refused")):
        if w in n: return t
    return "Populated"
rows = []; F = {x["id"]: x for x in json.load(open(f"{D}/data/findings.json"))}
for (run, job, pic), fs in sorted(pick.items(), key=lambda x: (x[0][1].split("-")[1], x[0][2], x[0][0])):
    p = "iphone" if "-ios-" in job else "android"; ids = [s for s, t in MAP.items() if pic[:-4] in t.split() or stem(pic) in t.split()]
    if (run, job) and any((run, job, pic) == (r["run"], r["job"], r["picture"]) for r in I) is False: ids = []
    n = f"{p}-{pic[:-4]}" + ("-se" if f"{run}/{job}" == SE else ""); 
    if any(r["picture"] == n for r in rows): n += "-" + run[-4:]
    if not os.path.exists(f"{OUT}/{n}.webp"): Image.open(f"{R}/{run}/{job}/shots/{pic}").convert("RGB").save(f"{OUT}/{n}.webp", lossless=True, method=6)
    seed = "None, new athlete" if re.match(r"(start|setup|baseline|home-new|gymnow-n|.*-empty|i-)", pic) else "Hybrid, five years" if pic.startswith("years") or "five" in pic else "Hybrid, 26 weeks"
    rows.append(dict(picture=n, screens=" ".join(ids), platform="iPhone" if p == "iphone" else "Android", device=("iPhone SE simulator, iOS 26.5" if n.endswith("-se") else "iPhone 17 simulator, iOS 26.5") if p == "iphone" else "Emulator, Android 15",
        app="0.35.0-test1 (52)", baseline="b52f5b550", profile=seed, state=state(pic), theme="Dark" if pic.startswith("dark") else "Light", text="200%" if pic.startswith(("huge", "large")) else "Normal",
        method="Automated native UI interaction with visual evidence", journeys=" ".join(sorted({j["id"] for j in JP if set(ids) & set(re.findall(r"S\d{3}", J.get(j["id"], {}).get("path", "") + j.get("path", "")))})),
        findings=" ".join(sorted(fs)), run=run, job=job, original=pic, path=f"screenshots/20i/{n}.webp"))
keep = {r["picture"] for r in rows}
for f in glob.glob(f"{OUT}/*.webp"):
    if os.path.basename(f)[:-5] not in keep: os.remove(f)
with open(f"{D}/data/screenshot-index-20i.csv", "w", newline="") as f:
    w = csv.DictWriter(f, rows[0].keys(), lineterminator="\n"); w.writeheader(); w.writerows(rows)
c = {p: sum(r["platform"] == p for r in rows) for p in ("Android", "iPhone")}
o = [f"""# Pictures from checkpoint 20I

{len(rows)} full-size pictures: {c['Android']} Android, {c['iPhone']} iPhone. One for each screen seen on each platform, the main pages in the dark and with large text, and those that prove a finding.
All {len(I)} usable pictures of the walks are listed in [data/screenshots-20i.csv](data/screenshots-20i.csv) with the run that holds them. Published app 0.35.0-test1 (52), release commit `b52f5b550`, invented data.
Made by an automatic walker pressing the real app; a person did not press the buttons. Every field, with device, profile and state, is in [data/screenshot-index-20i.csv](data/screenshot-index-20i.csv).

| Picture | Screens | State | Theme, text | Journeys | Finding |
| --- | --- | --- | --- | --- | --- |
"""]
o += [f"| [{r['picture']}]({r['path']}) | {'; '.join(i + ' ' + names[i] for i in r['screens'].split()) or '–'} | {r['state']} | {r['theme']}, {r['text'].lower()} | {r['journeys'] or '–'} | {r['findings'] or '–'} |\n" for r in rows]
open(f"{D}/SCREENSHOTS_20I.md", "w").write("".join(o)); print(c)
