#!/usr/bin/env python3
"""Copies whole weeks out of the season files SeasonAssurance037Test writes; nothing is edited.

Usage: season_examples.py <folder of 0.36 files> <folder of 0.37 files> <out folder>
"""
import re
import sys
from pathlib import Path

WEEKS = [
    ("An ordinary hybrid week", "Three-halves-balanced-60-min", 7),
    ("Demanding running development", "Experienced-runner-marathon", 19),
    ("Strength first, outside race protection", "Three-halves-strength-first-60-min", 10),
    ("The week before the main half marathon", "Three-halves-balanced-60-min", 18),
    ("Between two half marathons a week apart", "Three-halves-balanced-60-min", 19),
    ("The week after the third half marathon", "Three-halves-balanced-60-min", 22),
    ("HYROX development", "HYROX-first", 11),
    ("The first week back after a week of illness", "Three-halves-interrupted-60-min", 11),
]


def week(folder, name, number):
    text = (Path(folder) / f"{name}.md").read_text(encoding="utf-8")
    found = re.search(rf"^## Week {number}, from (\S+)\n(.*?)(?=^## Week |\Z)", text, re.M | re.S)
    if not found:
        raise SystemExit(f"{name} has no week {number}")
    return found.group(1), found.group(2).strip()


def main():
    old, new, out = sys.argv[1:4]
    lines = [
        "# Eight generated weeks",
        "",
        "Exactly what the 0.37 planners made for invented athletes, with the notes the app would show. Race dates are assumptions, not bookings.",
        "The app shows a few notes at a time. Training like this does not promise any race time or lift.",
    ]
    pairs = ["# The same weeks in 0.36 and 0.37", "", "Unedited planner output for the same invented athletes."]
    for title, name, number in WEEKS:
        start, body = week(new, name, number)
        lines += ["", f"## {title}", "", f"{name.replace('-', ' ')}, week {number}, from {start}.", "", body]
    for title, name, number in WEEKS:
        before, after = week(old, name, number)[1], week(new, name, number)[1]
        table = lambda text: "\n".join(l for l in text.splitlines() if l.startswith("|"))
        pairs += ["", f"## {title}", "", f"{name.replace('-', ' ')}, week {number}."]
        if table(before) == table(after):
            pairs += ["", "The same in both versions.", "", table(after)]
        else:
            pairs += ["", "**0.36**", "", table(before), "", "**0.37**", "", table(after)]
    Path(out, "EXAMPLE-WEEKS.md").write_text("\n".join(lines) + "\n", encoding="utf-8")
    Path(out, "WEEKS-BEFORE-AND-AFTER.md").write_text("\n".join(pairs) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
