#!/usr/bin/env python3
"""Lays the previews from `gradlew testDebugUnitTest` out as labelled sheets. Development only."""
import sys
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

SRC, OUT = Path(sys.argv[1]), Path(sys.argv[2])
WHAT = sys.argv[3] if len(sys.argv) > 3 else "dynamic"
OUT.mkdir(parents=True, exist_ok=True)
FONT = "/usr/share/fonts/truetype/dejavu/DejaVuSans%s.ttf"
f = lambda n, b=False: ImageFont.truetype(FONT % ("-Bold" if b else ""), n)
NOTE = "Design previews: Android's own views drawn off-device from RemoteViews, with invented data. Not screenshots of a finished widget."
DAYS = ["easy-run", "intervals", "strength", "timed-long-name", "hybrid", "three", "partial", "done", "eased", "rest", "empty"]
REST = ["race", "race-long-name", "week-run", "week-gym", "climb"]
ALL = DAYS + REST

def sheet(name, title, groups, cols, dark, scale=1.0):
    bg, ink = ("#0B0C16", "#E8E8F4") if dark else ("#C9D3DF", "#1D1D33")
    pad, cap, rows, y = 36, 40, [], 150
    for files in groups:
        ims = [(l, Image.open(p).convert("RGBA")) for l, p in files if p.exists()]
        for i in range(0, len(ims), cols):
            row = ims[i:i + cols]
            rows.append((y, row)); y += max(im.height for _, im in row) + cap + pad
    width = max(sum(im.width + pad for _, im in r) + pad for _, r in rows)
    width = max(width, 1500)
    c = Image.new("RGB", (width, y), bg); d = ImageDraw.Draw(c)
    d.text((pad, 30), title, ink, f(38, True)); d.text((pad, 92), NOTE, ink, f(20))
    for y, row in rows:
        x = pad
        for label, im in row:
            d.text((x + 6, y), label, ink, f(22)); c.paste(im, (x, y + cap - 6), im); x += im.width + pad
    if scale != 1: c = c.resize((int(c.width * scale), int(c.height * scale)), Image.LANCZOS)
    c.quantize(256, dither=0).save(OUT / name, optimize=True); print(OUT / name, c.size)

def approved():
    def p(d, s, size, theme="light", text="100"): return (s.replace("-", " "), SRC / "static" / d / f"{s}--{size}--{theme}--{text}.png")
    names = {"1-clear": "1 Clear", "2-stride": "2 Stride", "3-agenda": "3 Agenda"}
    for d, n in names.items():
        for theme in ("light", "dark"):
            t = theme == "dark"
            sheet(f"{d}-{theme}-small.png", f"{n} · small (158 × 180 dp) · {theme}", [[p(d, s, "small", theme) for s in ALL]], 6, t)
            sheet(f"{d}-{theme}-medium.png", f"{n} · medium (330 × 180 dp) and large week plan (330 × 380 dp) · {theme}",
                  [[p(d, s, "medium", theme) for s in ALL + ["week-plan"]], [p(d, "week-plan", "large", theme)]], 3, t)
        sheet(f"{d}-large-text.png", f"{n} · 200% text · light", [[p(d, s, "small", text="200") for s in ALL], [p(d, s, "medium", text="200") for s in ALL + ["week-plan"]], [p(d, "week-plan", "large", text="200")]], 4, False)
        sheet(f"{d}-other-sizes.png", f"{n} · smallest Android cells (110 and 250 × 110 dp) and iPhone sizes",
              [[p(d, s, "min-small") for s in ALL], [p(d, s, "min-medium") for s in ALL + ["week-plan"]], [p(d, s, "ios-small") for s in ALL], [p(d, s, "ios-medium") for s in ALL + ["week-plan"]], [p(d, "week-plan", "ios-large")]], 6, False)
    pick = ["intervals", "strength", "hybrid", "race", "week-run", "rest"]
    sheet("compare-small.png", "Three directions · small", [[(f"{n}: {s}", SRC / "static" / d / f"{s}--small--light--100.png") for s in pick] for d, n in names.items()], 6, False)
    sheet("compare-medium.png", "Three directions · medium", [[(f"{n}: {s}", SRC / "static" / d / f"{s}--medium--light--100.png") for s in ("hybrid", "partial", "race", "week-run")] for d, n in names.items()], 4, False)

def dyn(d, s, size, theme="light", text="100", more=""):
    return SRC / "dynamic" / d / f"{s}--{size}--{theme}--{text}{more}.png"

def dynamic():
    names = {"1-clear": "Clear", "2-stride": "Stride", "3-agenda": "Agenda"}
    small = ["intervals", "strength", "week-run", "race", "climb", "rest"]
    medium = ["three", "intervals", "strength", "week-run", "week-gym", "race", "climb", "week-plan", "rest"]
    for theme in ("light", "dark"):
        t = theme == "dark"
        for d, n in names.items():
            sheet(f"dynamic-{d}-{theme}.png", f"{n} · one widget, different pages · {theme}",
                  [[(s.replace("-", " "), dyn(d, s, "small", theme)) for s in small],
                   [(s.replace("-", " "), dyn(d, s, "medium", theme)) for s in medium], [("week plan, large", dyn(d, "week-plan", "large", theme))]], 3, t)
    sheet("styles.png", "The same widget in each style", [[(f"{n}", dyn(d, s, z)) for s, z in (("race", "small"), ("partial", "medium"), ("week-run", "medium"))] for d, n in names.items()], 3, False)
    d = "2-stride"
    sheet("mode-fixed.png", "Fixed · always the content you chose", [[(l, SRC / "static" / d / f"{s}--{z}--light--100.png") for l, s, z in (("08:00", "race", "small"), ("13:00", "race", "small"), ("20:00", "race", "small"))]], 3, False)
    sheet("mode-rotating.png", "Rotating · your list, in your order, every hour (times are approximate)",
          [[(l, dyn(d, s, "medium")) for l, s in (("08:00 · 1 of 6", "intervals"), ("09:00 · 2 of 6", "strength"), ("10:00 · 3 of 6", "week-run"), ("11:00 · 4 of 6", "week-gym"), ("12:00 · 5 of 6", "race"), ("13:00 · 6 of 6, then back to the first", "climb"))]], 3, False)
    sheet("mode-smart.png", "Smart · chosen by today's training, with the reason",
          [[(l, dyn(d, s, "medium")) for l, s in (("Morning: two sessions to do", "hybrid"), ("Run finished: one left", "partial"), ("All done: this week", "week-gym-done"),
            ("All done, main race in 9 days", "race-soon"), ("Rest day", "rest"), ("Session eased after a check-in", "eased"))]], 3, False)
    sheet("dynamic-large-text.png", "Stride · 200% text, with controls", [[(s.replace("-", " "), dyn(d, s, "small", text="200")) for s in small + ["timed-long-name"]], [(s.replace("-", " "), dyn(d, s, "medium", text="200")) for s in medium + ["timed-long-name"]]], 4, False)
    sheet("dynamic-other-sizes.png", "Stride · smallest Android cells and iPhone sizes, with controls", [[(s.replace("-", " "), dyn(d, s, z)) for s in l] for z, l in (("min-small", small), ("min-medium", medium), ("ios-small", small), ("ios-medium", medium))], 5, False)
    sheet("options.png", "Detail and controls", [[("Detailed, arrows on", dyn(d, s, z)), ("Simple", dyn(d, s, z, more="--simple")), ("Arrows off", SRC / "static" / d / f"{s}--{z}--light--100.png")] for s, z in (("intervals", "small"), ("strength", "medium"))], 3, False)

approved() if WHAT == "approved" else dynamic()
