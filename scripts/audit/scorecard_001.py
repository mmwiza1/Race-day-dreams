#!/usr/bin/env python3
"""Audit only, campaign 001: the product scorecard. Areas and weights are those of the 0.35 audit, unchanged. Writes data/scorecard.csv and prints the table and totals for SCORECARD.md."""
import csv, pathlib, sys
OUT = pathlib.Path(__file__).resolve().parents[2] / "docs/assurance/campaign-001"
# area | weight | 0.35 | now | confidence | why it moved | held back by
ROWS = [r.split("|") for r in """Running|8|76|79|High|iPhone can move and skip runs; one goal form; unusual values are questioned|The long run stops growing (C1-02); nothing planned after the last race (C1-04); 24-minute sessions for a first 5K (C1-05)
Strength|8|72|78|High|One programme maker; lengths kept or explained; six real gym sessions work|The plan hardly changes for months (C1-01); weighted bodyweight and bands never planned (C1-15, C1-16)
Conditioning|4|78|80|High|Exact block lengths; a workout never contains equipment the athlete lacks|Same sessions in turn (C1-07); 70 minutes gives less than 65 (C1-18)
Bouldering|3|76|76|High|Nothing changed the judgement|A good log, still no training plan
HYROX|5|70|80|High|Practice starts; HYROX can be a first goal; running before it no longer starts again|At most 3.2 km of running inside one session
Health intelligence|4|68|68|Low|Not proven on a phone, so the score cannot rise|REL-01
Hybrid coaching|7|74|79|High|Seasons with several races hold together; one note at a time; rest days explained|"Strength first" adds clashes, not strength (C1-03)
Analytics|5|82|83|High|One change moves exactly the right answers, also after reopening and restoring|Empty charts on Monday (C1-23)
User experience|7|73|79|High|Shared forms, plain errors, Settings in order|Changing a programme is hidden (C1-25); two presses to log (C1-26); crooked list (C1-13)
Navigation|5|61|77|High|Calendar and Plan open the right page; every page has a name|C1-25; the library is not in Settings
Accessibility|5|68|77|Medium|Names, errors and large text corrected and walked|No screen reader heard by anyone
Visual consistency|3|75|79|High|One design in both themes|C1-13, C1-21, C1-22
Data integrity|8|90|93|High|25 older schemas, 200 refused writes, 24 kills, a full disk: nothing lost|No backup above 32 MB (C1-20)
Architecture|4|73|80|High|Rules and storage exist once|Very large screen functions (C1-08)
Performance|3|82|82|Low|No slowdown with five years, on an emulator|No phone timings
Security|4|86|87|Medium|No known notice in the app's libraries|A movable step inside the publishing job (C1-10)
Privacy|4|85|89|High|iPhone can erase everything; no server|Backup is readable text; Android says so only under Privacy (C1-11)
Android maturity|5|76|82|High|Published file walked on three Android versions without a crash|Phone checks open
iOS maturity|3|55|72|Medium|The serious faults of 0.35 are corrected|Unsigned, simulator only
Release engineering|5|85|88|High|Eleven of eleven planted faults stopped; files promoted, not rebuilt|Five rules can break unseen by unit tests (C1-24); no protection of main""".splitlines()]
def main():
    fields = ["area", "weight", "score_0_35", "score_0_39", "confidence", "why_changed", "held_back_by"]
    with open(OUT / "data/scorecard.csv", "w", newline="") as f: w = csv.writer(f, lineterminator="\n"); w.writerow(fields); w.writerows(ROWS)
    print("| Area | Weight | 0.35 | **0.39** | Confidence | Why it changed | Held back by |\n| --- | ---: | ---: | ---: | --- | --- | --- |")
    for a, w, o, n, c, y, h in ROWS: print(f"| {a} | {w} | {o} | **{n}** | {c} | {y} | {h} |")
    total = lambda k: sum(int(r[1]) * int(r[k]) for r in ROWS) / sum(int(r[1]) for r in ROWS)
    print(f"\nWEIGHTS {sum(int(r[1]) for r in ROWS)} OLD {total(2):.1f} NEW {total(3):.1f}", file=sys.stderr)
main()
