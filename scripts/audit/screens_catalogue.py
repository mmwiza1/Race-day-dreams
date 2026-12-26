#!/usr/bin/env python3
"""Audit only: scores and catalogue from screen_reviews.py. Writes SCREENS.md and data/screen-scores.csv/json."""
import csv, json, os, sys
sys.path.insert(0, os.path.dirname(__file__))
from inventory import screens
from screen_reviews import R, WEIGHTS, CRITERIA
D = "docs/post-0.35-comprehensive-product-audit"
def overall(s):
    known = [(w, x) for w, x in zip(WEIGHTS, s) if x is not None]; cover = sum(w for w, _ in known)
    # A total needs function and usability, and at least 75% of the weight.
    return (round(sum(w * x for w, x in known) / cover) if cover >= 75 and s[0] is not None and s[1] is not None else None), cover
def table():
    out = []
    for x in screens():
        v = R.get(x["id"]); s = v["scores"] if v else [None] * 7; o, c = overall(s)
        out.append(dict(id=x["id"], name=x["name"], platform=x["platforms"], reach=x["reach"], entry=x["android"], **dict(zip(CRITERIA, s)), overall=o, weight_assessed=c,
            states=v["states"] if v else "", shots=v["shots"] if v else [], strengths=v["good"] if v else "", weaknesses=v["bad"] if v else "", improvement=v["improve"] if v else "", findings=v["findings"] if v else []))
    return out
if __name__ == "__main__":
    T = table(); assert set(R) <= {t["id"] for t in T}
    with open(f"{D}/data/screen-scores.csv", "w", newline="") as f:
        w = csv.DictWriter(f, T[0].keys(), lineterminator="\n"); w.writeheader(); w.writerows({k: " ".join(v) if isinstance(v, list) else ("" if v is None else v) for k, v in t.items()} for t in T)
    json.dump(T, open(f"{D}/data/screen-scores.json", "w"), indent=1, ensure_ascii=False)
    S = sorted([t for t in T if t["overall"] is not None], key=lambda t: (-t["overall"], t["id"]))
    o = [f"""# Screens reviewed and scored (checkpoint 20D)

**Android only, kept as first scored.** Checkpoint 20I scored both platforms: [SCREEN_SCORES_20I.md](SCREEN_SCORES_20I.md).

{len(S)} of {len(T)} surfaces have a total. The others are **unassessed**, not passed or failed: most are dialogs or states that were not opened again.
Scores are one reviewer's judgement on Android pages, from this audit's pictures or, where marked, earlier pictures of pages that have not changed.

**Scale, fixed before scoring.** 90–100: no weakness found and proven in several states. 80–89: works well, small issues. 70–79: works, with friction most athletes would notice.
60–69: works, but confuses or hides something important. 40–59: often fails what the athlete came to do. 0–39: broken.

**Weights:** """ + ", ".join(f"{c.lower()} {w}%" for c, w in zip(CRITERIA, WEIGHTS)) + """. Responsiveness is unassessed everywhere, because a software emulator is no guide to a phone;
totals are the weighted mean of what was assessed. Accessibility rests on names, touch sizes, contrast and large text. **No screen reader was used.**

## Highest

| Screen | Score | Why |
|---|---|---|
"""]
    o += [f"| {t['id']} {t['name']} | {t['overall']} | {t['strengths']} |\n" for t in S[:10]]
    o.append("\n## Lowest\n\n| Screen | Score | Why | Findings |\n|---|---|---|---|\n")
    o += [f"| {t['id']} {t['name']} | {t['overall']} | {t['weaknesses']} | {' '.join(t['findings'])} |\n" for t in S[::-1][:10]]
    o.append("""
**Needs redesign:** the programme pages (S140, S141, S142) and goal set-up (S005 to S008), because of two builders and an older look, not taste.
**Needs a fix, not a redesign:** calendar day (S033), Plan (S020), Strength tab (S110). **Leave alone:** the highest group above.

## All scored screens

F function, U usability, H hierarchy, A accessibility, D data, V visual.

| Screen | F | U | H | A | D | V | Total | States seen |
|---|---|---|---|---|---|---|---|---|
""")
    o += [f"| {t['id']} {t['name']} | " + " | ".join("–" if t[c] is None else str(t[c]) for c in CRITERIA[:6]) + f" | **{t['overall']}** | {t['states']} |\n" for t in sorted(S, key=lambda t: t["id"])]
    o.append("\n## Unassessed\n\n" + "; ".join(f"{t['id']} {t['name']}" for t in T if t["overall"] is None) + ".\n")
    open(f"{D}/SCREENS.md", "w").write("".join(o))
    print(len(S), "scored of", len(T), "mean", round(sum(t["overall"] for t in S) / len(S), 1)); print([(t["id"], t["overall"]) for t in S[:5] + S[-8:]])
