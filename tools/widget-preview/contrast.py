#!/usr/bin/env python3
"""Text contrast of every colour pair the designs use. Fails under 4.5:1."""
import re, sys
from pathlib import Path
def lum(h):
    v = [int(h[i:i + 2], 16) / 255 for i in (1, 3, 5)]
    v = [x / 12.92 if x <= .04045 else ((x + .055) / 1.055) ** 2.4 for x in v]
    return .2126 * v[0] + .7152 * v[1] + .0722 * v[2]
def ratio(a, b):
    a, b = sorted((lum(a), lum(b)), reverse=True); return (a + .05) / (b + .05)
low = 99
for d in ("values", "values-night"):
    c = dict(re.findall(r'name="(\w+)">(#\w+)<', (Path(__file__).parent / "src/main/res" / d / "colors.xml").read_text()))
    pairs = [("ink", "surface"), ("muted", "surface"), ("ink", "surface2"), ("muted", "surface2")]
    for n in ("run", "gym", "climb", "prog", "idle"):
        pairs += [(n, "surface"), (n, n + "_c"), (n + "_i", n + "_c")] + [(t, n + f) for t in ("on_full", "on_full_dim") for f in ("_full", "_full2")]
    r = sorted((round(ratio(c[a], c[b]), 2), a, b) for a, b in pairs); low = min(low, r[0][0]); print(d, "lowest:", r[:3])
sys.exit(low < 4.5)
