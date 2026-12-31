#!/usr/bin/env python3
"""Reproduce the London 2026 line, drawn in the retained historical London frame.

Sharing the frame lets the new line reuse the bundled offline London map unchanged.
"""
import json
import math
import sys
from pathlib import Path

data = json.loads(Path('docs/dream-route-data/london-2026.json').read_text())
frame = json.loads(Path('docs/dream-route-data/london-historical.json').read_text())
points = data['geometry']
if data['edition'] != 2026 or data['licence'] != 'ODbL-1.0' or data['drawnInFrameOf'] != frame['id']:
    raise SystemExit('Unexpected London 2026 source')
if any(not (51.4 < lat < 51.6 and -.2 < lon < .1) for lat, lon in points):
    raise SystemExit('London coordinates outside researched bounds')
base = frame['geometry']
cosine = math.cos(math.radians(sum(p[0] for p in base) / len(base)))
xs = [lon * cosine for lat, lon in base]
ys = [-lat for lat, lon in base]
scale = 9 / max(max(xs) - min(xs), max(ys) - min(ys))
xoff = (10 - (max(xs) - min(xs)) * scale) / 2
yoff = (10 - (max(ys) - min(ys)) * scale) / 2
vertices = [((lon * cosine - min(xs)) * scale + xoff, (-lat - min(ys)) * scale + yoff) for lat, lon in points]
from dream_kotlin import geometry_source, SHARED
source = geometry_source('London2026Geometry', 'london-2026-geo-v1', 'London', vertices, '''/** Geographic DATA: ODbL-1.0, (c) OpenStreetMap contributors, Overture Maps Foundation.
 * London Marathon 2026 street order, routed along OpenStreetMap roads. Wrapper: MIT.
 * Sources, method and limitations: docs/dream-route-data/london-2026.json.
 * Approximate road line, not the certified racing line or navigation.
 */''')
target = SHARED / 'London2026Geometry.kt'
if '--check' in sys.argv:
    if target.read_text() != source:
        raise SystemExit('London 2026 projection differs from retained geographic source positions')
    print(f'London 2026 geometry matches {len(points)} retained source positions')
else:
    target.write_text(source)
