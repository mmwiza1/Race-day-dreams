#!/usr/bin/env python3
"""Draws one simulated season, before and after 0.37, from the tables of SeasonAssurance037Test.

Usage: season_charts.py <before weeks.tsv> <after weeks.tsv> "<season>" <out.svg>
Each measure has its own row and its own axis; different units are never combined.
"""
import csv
import html
import sys

MEASURES = [
    ("run km", "Running, km"),
    ("long run km", "Longest run, km"),
    ("hard leg sets", "Demanding leg sets"),
    ("other sets", "Upper-body and core sets"),
    ("goal lift sets", "Squat goal sets"),
    ("single-leg sets", "Single-leg sets"),
    ("in-workout run m", "Running inside HYROX workouts, m"),
    ("easy running days", "Easy running days"),
    ("complete rest days", "Full rest days"),
    ("demanding leg days in a row", "Demanding leg days in a row"),
]
BEFORE, AFTER = "#f47230", "#257de0"
INK, SOFT, GRID, AXIS = "#191919", "#666666", "#e7e7e7", "#c2c2c2"
LEFT, WIDTH, ROW, PLOT, TOP = 56, 980, 96, 58, 92


def rows(path, season):
    with open(path, encoding="utf-8") as source:
        return [r for r in csv.DictReader(source, delimiter="\t") if r["season"] == season]


def main():
    before, after = rows(sys.argv[1], sys.argv[3]), rows(sys.argv[2], sys.argv[3])
    if not before or len(before) != len(after):
        raise SystemExit("The two tables do not hold the same season.")
    weeks = len(after)
    step = (WIDTH - LEFT - 16) / weeks
    height = TOP + ROW * len(MEASURES) + 30
    out = [
        f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {WIDTH} {height}" '
        f'font-family="system-ui, sans-serif" font-size="12" role="img" '
        f'aria-label="{html.escape(sys.argv[3])}, week by week, before and after 0.37">',
        f'<rect width="{WIDTH}" height="{height}" fill="#ffffff"/>',
        f'<text x="16" y="26" font-size="17" font-weight="600" fill="{INK}">'
        f"{html.escape(sys.argv[3])}: week by week</text>",
        f'<rect x="16" y="38" width="10" height="10" rx="2" fill="{BEFORE}"/>'
        f'<text x="31" y="47" fill="{SOFT}">0.36</text>'
        f'<rect x="76" y="38" width="10" height="10" rx="2" fill="{AFTER}"/>'
        f'<text x="91" y="47" fill="{SOFT}">0.37</text>'
        f'<text x="140" y="47" fill="{SOFT}">Invented athlete and dates. Shaded weeks hold a race.</text>',
    ]
    bottom = TOP + ROW * len(MEASURES) - 14
    for index, row in enumerate(after):
        if row["race"]:
            x = LEFT + index * step
            out.append(
                f'<rect x="{x:.1f}" y="{TOP - 12}" width="{step:.1f}" height="{bottom - TOP + 12}" fill="#f1f1f1"/>'
            )
            letter = row["race"].rsplit("(", 1)[-1].rstrip(")")
            out.append(
                f'<text x="{x + step / 2:.1f}" y="{TOP - 18}" text-anchor="middle" fill="{INK}">{letter}</text>'
            )
    out.append(f'<text x="{LEFT}" y="{TOP - 18}" fill="{SOFT}">Race priority</text>')
    for place, (column, label) in enumerate(MEASURES):
        base = TOP + ROW * place + ROW - 24
        old = [float(r[column]) for r in before]
        new = [float(r[column]) for r in after]
        top = max(old + new + [1])
        out.append(f'<text x="{LEFT}" y="{base - PLOT - 5}" font-weight="600" fill="{INK}">{label}</text>')
        for share in (0, 1):
            y = base - PLOT * share
            out.append(
                f'<line x1="{LEFT}" x2="{WIDTH - 16}" y1="{y}" y2="{y}" stroke="{AXIS if share == 0 else GRID}"/>'
                f'<text x="{LEFT - 6}" y="{y + 4}" text-anchor="end" fill="{SOFT}">{top * share:g}</text>'
            )
        bar = step * 0.36
        for index in range(weeks):
            x = LEFT + index * step + step * 0.12
            for offset, value, colour, name in (
                (0, old[index], BEFORE, "0.36"),
                (bar + 2, new[index], AFTER, "0.37"),
            ):
                if value <= 0:
                    continue
                tall = max(1.5, PLOT * value / top)
                out.append(
                    f'<rect x="{x + offset:.1f}" y="{base - tall:.1f}" width="{bar:.1f}" height="{tall:.1f}" '
                    f'rx="1.5" fill="{colour}"><title>Week {index + 1}, {name}: {value:g}</title></rect>'
                )
    for index in range(weeks):
        out.append(
            f'<text x="{LEFT + (index + .5) * step:.1f}" y="{bottom + 14}" text-anchor="middle" fill="{SOFT}">{index + 1}</text>'
        )
    out.append(f'<text x="16" y="{bottom + 14}" fill="{SOFT}">Week</text></svg>')
    with open(sys.argv[4], "w", encoding="utf-8") as target:
        target.write("\n".join(out) + "\n")


if __name__ == "__main__":
    main()
