#!/usr/bin/env python3
"""Protection and recovery figures from the days.tsv of SeasonAssurance037Test, for both versions.

Usage: season_metrics.py <before days.tsv> <after days.tsv>
A race is counted from the day it is run. "Demanding" leg work and all leg work are kept apart.
"""
import csv
import sys
from collections import defaultdict
from datetime import date

NAMES = (
    "demanding leg sets, 3 days before a race",
    "all leg sets, 3 days before a race",
    "hard runs, 3 days before a race",
    "all leg sets, 3 days after a race",
    "hard or long runs, 7 days after a race",
    "demanding days in a row, longest",
    "days with no hard leg work or hard run",
)


def seasons(path):
    found = defaultdict(list)
    with open(path, encoding="utf-8") as source:
        for row in csv.DictReader(source, delimiter="\t"):
            found[row["season"]].append(row)
    return found


def figures(rows):
    races = sorted({date.fromisoformat(r["date"]) for r in rows if r["kind of day"] == "race"})
    out = [0] * len(NAMES)
    demanding = defaultdict(bool)
    for row in rows:
        day, kind = date.fromisoformat(row["date"]), row["kind of day"]
        hard, every = int(row["hard leg sets"]), int(row["all leg sets"])
        before = any(1 <= (race - day).days <= 3 for race in races)
        after = [(day - race).days for race in races if day > race]
        run = kind in ("hard run", "long run")
        out[0] += hard if before else 0
        out[1] += every if before else 0
        out[2] += 1 if before and run else 0
        out[3] += every if after and min(after) <= 3 else 0
        out[4] += 1 if after and min(after) <= 7 and run else 0
        demanding[day] |= run or kind == "race" or "demanding" in kind
    row = 0
    for day in sorted(demanding):
        row = row + 1 if demanding[day] else 0
        out[5] = max(out[5], row)
        out[6] += 0 if demanding[day] else 1
    return out


def main():
    before, after = seasons(sys.argv[1]), seasons(sys.argv[2])
    print("| Season | " + " | ".join(NAMES) + " |")
    print("|---" * (len(NAMES) + 1) + "|")
    for season, rows in after.items():
        old, new = figures(before[season]), figures(rows)
        cells = [str(b) if a == b else f"{a} → **{b}**" for a, b in zip(old, new)]
        print(f"| {season} | " + " | ".join(cells) + " |")


if __name__ == "__main__":
    main()
