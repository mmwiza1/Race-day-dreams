#!/usr/bin/env python3
"""Audit only, campaign 001: the numbers that depend on every other file, written once at the end.
Usage: final_001.py WALKS_FOLDER. Writes SCORECARD.md, SUMMARY.md, RESOURCES.md, the run table of BASELINE.md, the page counts of 25A and 25C, and the selected pictures."""
import collections as C, csv, glob, json, os, re, subprocess, sys
from PIL import Image
W = sys.argv[1]; D = "docs/assurance/campaign-001"
def rows(n): return list(csv.DictReader(open(f"{D}/data/{n}"), delimiter="\t" if n.endswith("tsv") else ","))
def put(name, text): open(f"{D}/{name}", "w").write(text.rstrip() + "\n")
def block(name, tag, text):
    p = f"{D}/{name}"; s = open(p).read(); a, b = f"<!-- {tag} -->", f"<!-- /{tag} -->"
    s = s.replace(f"@@{tag}@@", f"{a}\n{b}"); i, j = s.index(a) + len(a), s.index(b); open(p, "w").write(s[:i] + "\n" + text.strip() + "\n" + s[j:])
cov, pics, F, runs, scores = rows("coverage.csv"), rows("pictures.csv"), json.load(open(f"{D}/data/findings.json")), rows("runs.csv"), rows("screen-scores.csv")
OP, EN, PA, TE, SO, NO, NV = "Opened in this campaign", "Walked to the end", "Walked in part", "Covered by automated tests only", "Read in the source only", "Not on this platform", "Not verified"
kind = lambda r: {"feature": "Features", "journey": "Journeys", "question": "Questions found new"}.get(r["type"], "Pages")
n = C.Counter((kind(r), r["platform"], r["disposition"]) for r in cov); tot = lambda k: len({r["id"] for r in cov if kind(r) == k})
g = lambda k, p, d: n[k, p, d]
# 25A
t = ["| | Android | iPhone |", "| --- | --- | --- |"]
for k in ("Features", "Pages", "Questions found new", "Journeys"):
    t.append(f"| {k}: {tot(k)} | " + " | ".join("; ".join(f"{d.lower()} {n[k, p, d]}" for d in (OP, EN, PA, TE, SO, NO, NV) if n[k, p, d]) for p in ("Android", "iPhone")) + " |")
block("25A-INVENTORY.md", "COUNTS", "\n".join(t))
nv = lambda p: [r for r in cov if kind(r) == "Pages" and r["platform"] == p and r["disposition"] == NV]
s = open(f"{D}/25A-INVENTORY.md").read()
old = {(r["id"], p): r[p.lower() + "_last_evidence"] for r in csv.DictReader(open("docs/assurance/coverage.csv")) for p in ("Android", "iPhone")}
s = s.replace("@@G31@@", f"{len(nv('Android'))} on Android and {len(nv('iPhone'))} on iPhone are still not verified; the other rows are opened, or rest on tests")
s = s.replace("@@G102@@", "Opened again on Android except the pages named in [25B](25B-ANDROID.md); on iPhone except those in [25C](25C-IPHONE.md)")
s = s.replace("@@G14@@", f"To the end: {g('Journeys', 'Android', EN)} of 28 on Android and {g('Journeys', 'iPhone', EN)} on iPhone. In part: {g('Journeys', 'Android', PA)} and {g('Journeys', 'iPhone', PA)}. By tests only: {g('Journeys', 'Android', TE)} and {g('Journeys', 'iPhone', TE)}. Not verified: {g('Journeys', 'Android', NV)} and {g('Journeys', 'iPhone', NV)}")
open(f"{D}/25A-INVENTORY.md", "w").write(s)
# 25C
ip = [r for r in pics if r["platform"] == "iPhone"]
block("25C-IPHONE.md", "IPAGES", f"**{g('Pages', 'iPhone', OP)} of {tot('Pages')} pages, dialogs and other surfaces were opened**, and {g('Features', 'iPhone', OP)} of 51 features. {len(ip):,} pictures were taken and looked at; {sum(r['theme'] == 'Dark' for r in ip)} are dark and {sum(r['text'] == 'Largest' for r in ip)} use the largest text. Of the 28 newly found questions, {g('Questions found new', 'iPhone', OP)} were opened. The other pages:")
s = open(f"{D}/25C-IPHONE.md").read(); a = s.index("| Page | Why not |"); b = s.index("\n\n", a)
rest = [r for r in cov if kind(r) == "Pages" and r["platform"] == "iPhone" and r["disposition"] != OP]
s = s[:a] + "| Page | Why not |\n| --- | --- |\n" + "\n".join(f"| {r['name']} ({r['id']}) | " + ({NV: "**Not verified.** ", TE: "Tests only. ", NO: "Not on iPhone. "}.get(r["disposition"], "") + (r["evidence"] or "").split(" | ")[0]).strip() + " |" for r in rest) + s[b:]
open(f"{D}/25C-IPHONE.md", "w").write(s)
# machine runs
R = subprocess.run(["python3", "scripts/audit/runs_001.py"], capture_output=True, text=True).stdout.strip(); runs = rows("runs.csv")
m = C.Counter(); by = C.OrderedDict()
for r in runs: m[r["machine"]] += float(r["minutes"]); by.setdefault(r["run"], []).append(r)
never = sum(r["result"] == "never got a machine" for r in runs)
s = open(f"{D}/BASELINE.md").read(); a = s.index("| Run | What | Result |")
short = lambda x: re.sub(r"^(android|ios) \(([^,)]*).*", r"\1 \2", x)
s = s[:a] + "| Run | What | Result |\n| --- | --- | --- |\n" + "\n".join(f"| {k} | {', '.join(short(x['job']) for x in v)[:150]} | " + ", ".join(f"{c} {w}" for w, c in C.Counter(x["result"] for x in v).items()) + " |" for k, v in by.items()) + "\n\n`success` means the machine finished. Whether each walk passed was read in its own log: [pictures.csv](data/pictures.csv), column `walk_finished`. Minutes: [runs.csv](data/runs.csv).\n"
open(f"{D}/BASELINE.md", "w").write(s)
# scorecard
card = subprocess.run(["python3", "scripts/audit/scorecard_001.py"], capture_output=True, text=True); o, w = [float(x) for x in re.search(r"OLD ([\d.]+) NEW ([\d.]+)", card.stderr).groups()]
sc = {r["area"]: int(r["score_0_39"]) for r in rows("scorecard.csv")}; mean = lambda p, k: [float(x[k]) for x in scores if x["platform"] == p and x["total"] and (k == "total" or x["before"])]
avg = lambda L: f"{sum(L) / len(L):.0f}"
put("SCORECARD.md", f"""# Scores

**{w:.0f} of 100. The 0.35 audit gave {o:.0f}**, with the same areas and the same weights. Both figures are one reviewer's judgement, to about three points either way. The rise is real but modest: most of it is faults corrected, not new quality.

The score says how good the app is. **Confidence says how well that is known.** A part nobody could try on a phone does not get a higher score for that, only a lower confidence.

{card.stdout.strip()}

## The nineteen areas the brief names

| Area | Score | Taken from |
| --- | ---: | --- |
| Overall | **{w:.0f}** | All areas, weighted |
| Running · strength · conditioning · bouldering · HYROX | {sc['Running']} · {sc['Strength']} · {sc['Conditioning']} · {sc['Bouldering']} · {sc['HYROX']} | Table above |
| Hybrid coaching · health integration · analytics | {sc['Hybrid coaching']} · {sc['Health intelligence']} · {sc['Analytics']} | Table above |
| Usability · accessibility · visual design | {(sc['User experience'] * 7 + sc['Navigation'] * 5) // 12} · {sc['Accessibility']} · {sc['Visual consistency']} | Usability is user experience and navigation together |
| Data integrity · security · architecture · performance | {sc['Data integrity']} · {sc['Security']} · {sc['Architecture']} · {sc['Performance']} | Table above |
| Reliability | {(sc['Data integrity'] + sc['Android maturity'] + sc['iOS maturity']) // 3} | Data integrity with both platforms' maturity; no weight of its own, as in 0.35 |
| Platform parity | {min(sc['Android maturity'], sc['iOS maturity'])} | The weaker platform |
| Testing and release maturity | {sc['Release engineering']} | Table above |

## Pages and features

| | Android | iPhone |
| --- | ---: | ---: |
| Pages scored | {len(mean('Android', 'total'))} | {len(mean('iPhone', 'total'))} |
| Mean, all scored pages | {avg(mean('Android', 'total'))} | {avg(mean('iPhone', 'total'))} |

Each page: [SCREEN_SCORES.md](SCREEN_SCORES.md). A feature's score is that of its area above; its pages show where it is weak.
""")
# summary
sev = C.Counter(f["severity"] for f in F); kinds = C.Counter(f["kind"] for f in F); L = lambda c: ", ".join(f"{v} {k.lower()}" for k, v in c.most_common())
und = len({(r["screens"], r["state"], r["theme"], r["text"], r["size"], r["platform"]) for r in pics if r["screens"]})
med = "\n".join(f"| {f['id']} | {f['severity']} | {f['title']} | {f['platforms']} | {f['release']} |" for f in F if f["severity"] in ("High", "Medium"))
rl = open(f"{W}/../restore.txt").read().strip() if os.path.exists(f"{W}/../restore.txt") else "restoring a file on the iPhone screen"
put("SUMMARY.md", f"""# Summary

**The published 0.39.0 is a sound app: {w:.0f} of 100, against {o:.0f} for 0.35 on the same scale.** No fault was found that loses saved training, leaks data or endangers an athlete. One finding is high: the iPhone app can close while something reads its screen aloud (C1-34). The weakest part is not a fault: **once a plan reaches its ceiling, it hardly develops for months.**

**This is not complete coverage.** No real phone was used. {len(nv('Android'))} pages on Android and {len(nv('iPhone'))} on iPhone were not verified, and the iPhone app was tried only in a simulator, built from the released source. A full history was not restored there through Apple's file window; a small one was.

## What to know

| | |
| --- | --- |
| **Best** | Saved data. 25 older versions of the storage, 200 refused writes, 24 stops in the middle of a restore and a completely full phone: nothing saved was lost. 33 older versions update to 0.39 |
| **Weakest** | Plans repeat. An experienced runner's long run stops at 16 km; a strength plan shows nearly the same sets in week 12 as in week 3 |
| **Correct first** | C1-31: on Android a past workout you are typing in, or a workout you are building, is lost if you swipe the app away. iPhone keeps it |
| **Largest gap in knowledge** | Phones: GPS, battery, health data, widgets, sound, TalkBack and VoiceOver |

## The findings of high and medium weight

| | Weight | Finding | Where | Planned for |
| --- | --- | --- | --- | --- |
{med}

There are {sev['Critical']} critical, {sev['High']} high, {sev['Medium']} medium and {sev['Low']} low ones. C1-34 was medium when the report was first given; it was raised after the owner's review. Scores were not changed: the accessibility score already counted it.

## The count

| | |
| --- | --- |
| Features found and assessed | 51 of 51 |
| Pages, dialogs and other surfaces found | {tot('Pages')} and {tot('Questions found new')} questions the old list had missed; {und:,} different combinations of page, state, theme, text size and platform were pictured |
| Opened and used, Android | {g('Pages', 'Android', OP)} pages, {g('Questions found new', 'Android', OP)} questions |
| Opened and used, iPhone | {g('Pages', 'iPhone', OP)} pages, {g('Questions found new', 'iPhone', OP)} questions |
| Known from tests or source only | Android {g('Pages', 'Android', TE) + g('Pages', 'Android', SO)} pages, {g('Questions found new', 'Android', TE)} questions. iPhone {g('Pages', 'iPhone', TE)} pages, {g('Questions found new', 'iPhone', TE)} questions |
| Not on that platform | Android {g('Pages', 'Android', NO)}, iPhone {g('Pages', 'iPhone', NO)} |
| **Not verified** | Android {len(nv('Android'))}, iPhone {len(nv('iPhone'))} |
| Journeys, Android | {g('Journeys', 'Android', EN)} to the end, {g('Journeys', 'Android', PA)} in part, {g('Journeys', 'Android', TE)} by tests only, {g('Journeys', 'Android', NV)} not verified |
| Journeys, iPhone | {g('Journeys', 'iPhone', EN)} to the end, {g('Journeys', 'iPhone', PA)} in part, {g('Journeys', 'iPhone', TE)} by tests only, {g('Journeys', 'iPhone', NV)} not verified |
| Journeys that failed or were blocked | None failed because of the app. A journey "in part" was blocked by something a simulator lacks, or rests partly on tests |
| Illustrations looked at | 541 of 541 |
| Coaching | 20 athletes over 4 to 52 weeks, 618 gym sessions, 56 planned programmes, 2,268 single workouts |
| Real storage | 25 migrations, 80 tables through a backup, 9 kinds of refused write (200 in all), 24 stops, 8 linked changes |
| Updates | 33 older versions updated in place to 0.39.0, back to 0.15.1; 0.14.0 and older cannot be updated |
| Findings | {len(F)}: {', '.join(f'{sev[k]} {k.lower()}' for k in ('Critical', 'High', 'Medium', 'Low'))}. By kind: {L(kinds)} |
| Findings of the 0.35 audit, checked again | 65: 60 corrected, 1 partly, 2 wait for a phone, 2 planned for later |
| Machines | {m['Linux']:,.0f} Linux and {m['Mac']:,.0f} Mac minutes: [what was reused](RESOURCES.md) |

## How sure is this

High for data, coaching rules, Android pages and the release. Medium for iPhone, accessibility and security. Low for health data and speed, which need phones.

## What remains a risk

- **Phones.** The [checklist](DEVICE_CHECKLIST.md) says what to try and what to write down.
- **iPhone may close while something reads the screen** (C1-34). VoiceOver users would be the ones affected, so it now counts as high. Nobody has confirmed it with VoiceOver.
- **The iPhone's failure to settle after returning to a recording** did not come back in 320 tries, but its cause was never found (REL-03).

## What to do next

A release of corrections first (0.40), then coaching that develops (0.41): [ROADMAP](ROADMAP.md). Another campaign is not needed soon. The next assessment comes after five more published versions, or earlier if storage or coaching changes a lot. 0.41 does that, so a **small campaign for those two parts** is advised after it.
""")
# resources
okm = lambda k: sum(float(r["minutes"]) for r in runs if r["machine"] == k and r["result"] == "success")
put("RESOURCES.md", f"""# Machines, and evidence used again

## Used

| | Linux | Mac |
| --- | ---: | ---: |
| Jobs that ran | {sum(r['machine'] == 'Linux' and float(r['minutes']) > 0 for r in runs)} | {sum(r['machine'] == 'Mac' and float(r['minutes']) > 0 for r in runs)} |
| Minutes | {m['Linux']:,.0f} | {m['Mac']:,.0f} |
| of these, in jobs that finished | {okm('Linux'):,.0f} | {okm('Mac'):,.0f} |

{never} further requests **never got a machine** (GitHub had no Mac free). They cost no minutes, count as no evidence, and were asked for again. Every job, once: [runs.csv](data/runs.csv). Pushes used `[skip ci]`; no release check ran for this campaign.

For comparison, the checks of the last three releases: 0.37 292 Linux and 181 Mac minutes, 0.38 470 and 326, 0.39 461 and 287.

**Waste.** One long iPhone job was lost after 49 minutes when GitHub lost its machine. Several walks were repeated because the script, not the app, was wrong: an older button name, or a keyboard over a button. Shorter jobs, used at the end, limit both.

## Used again instead of run again

| Evidence | From | Why it still counts |
| --- | --- | --- |
| All automated suites, Android 9, 15 and 16, both iPhone jobs | Run 52511149099 | Same commit as the published version |
| The published Android file | Release 0.39.0-test1 | The very file; checksum compared before each walk |
| The iPhone simulator app | Run 52511149099 | Built from the same commit. No walk built the app again |
| Signed update 56 to 57 | Run 52527016406 | Same files |
| Android walk `r39` | Run 52524451265 | Same file |

An iPhone walk of an earlier commit (52491834087) was **not** counted.

## Kept, and not kept

The report, the lists and a small choice of pictures are in the repository. All {len(pics):,} pictures are listed in [pictures.csv](data/pictures.csv) with their run; GitHub keeps the files for 90 days. The chosen ones: [screenshots.csv](data/screenshots.csv).
""")
# pictures: those a finding names, and the first page of each tab
want = C.OrderedDict()
for f in F:
    for w_ in re.findall(r"[a-z][a-z0-9]*(?:-[a-z0-9]+)+", f["evidence"]):
        for p in ("Android", "iPhone"):
            hit = [r for r in pics if r["platform"] == p and (r["picture"] == w_ or re.fullmatch(re.escape(w_) + r"-1", r["picture"]))]
            if hit: want.setdefault((p, hit[-1]["picture"], hit[-1]["run"], hit[-1]["job"]), [hit[-1], []])[1].append(f["id"])
for p in ("Android", "iPhone"):
    for name in "s-home-1 s-calendar-1 s-progress-1 s-strength-1 plan-made-1 six-detail-1 six-round-1 s-dark-large race-form-1 hx-practice-1 length-45-1 climb-home-1 health-1 s-huge-home-1 setup-goal-1 b-restored-home tread-filled".split():
        hit = [r for r in pics if r["platform"] == p and r["picture"] == name]
        if hit: want.setdefault((p, hit[-1]["picture"], hit[-1]["run"], hit[-1]["job"]), [hit[-1], []])
os.makedirs(f"{D}/screenshots", exist_ok=True); [os.remove(x) for x in glob.glob(f"{D}/screenshots/*.webp")]; out = []
for (p, name, run, job), (r, ids) in want.items():
    src = next(iter(glob.glob(f"{W}/{run}/{job}/shots/{name}.png")), None)
    if not src: continue
    im = Image.open(src).convert("RGB"); im = im.resize((540, round(im.height * 540 / im.width))); fn = f"{p.lower()}-{name}.webp"; im.save(f"{D}/screenshots/{fn}", quality=78, method=6)
    out.append(dict(file=f"screenshots/{fn}", platform=p, screen=r["screens"], state=r["state"], theme=r["theme"], text=r["text"], size=r["size"], build="0.39.0-test1 / 57" + ("" if p == "Android" else ", simulator build of the same commit"), findings=" ".join(sorted(set(ids))), run=run, walk=r["walk"]))
def sheet(fn, names):  # Android above, iPhone below, for the report.
    H = 520; top = []
    for p in ("Android", "iPhone"):
        L = []
        for n_ in names:
            hit = [r for r in pics if r["platform"] == p and r["picture"] == n_ and r["theme"] == "Light" and r["text"] == "Normal" and r["size"] == "Phone"]; r = hit[-1]
            im = Image.open(f"{W}/{r['run']}/{r['job']}/shots/{n_}.png").convert("RGB"); im = im.resize((270, round(im.height * 270 / im.width))); L.append(im.crop((0, 0, 270, min(H, im.height))))
        top.append(L)
    o = Image.new("RGB", (len(names) * 284 - 14, sum(max(i.height for i in L) for L in top) + 14), "white"); y = 0
    for L in top:
        for k, i in enumerate(L): o.paste(i, (k * 284, y))
        y += max(i.height for i in L) + 14
    o.save(f"{D}/screenshots/{fn}", quality=85)
sheet("both-phones.jpg", ["s-home-1", "s-calendar-1", "s-progress-1", "s-strength-1", "length-45-1"])
with open(f"{D}/data/screenshots.csv", "w", newline="") as f: x = csv.DictWriter(f, list(out[0]), lineterminator="\n"); x.writeheader(); x.writerows(out)
print(len(out), "pictures", sum(os.path.getsize(x) for x in glob.glob(f"{D}/screenshots/*.webp")) // 1024, "KB;", R, f"; score {o} {w}")
