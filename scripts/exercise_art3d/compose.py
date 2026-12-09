"""Compose a rendered figure layer into the house-style guide image.

    python compose.py OUT_DIR SCENE   -> OUT_DIR/SCENE.webp (1200 x 800, WebP q84)

Matches guide_bulgarian_split_squat.webp: soft vertical blue gradient, soft
elliptical floor shadows, and a short curved gradient arrow.
"""
from __future__ import annotations

import hashlib
import json
import math
import os
import sys

from PIL import Image, ImageDraw, ImageFilter

W, H = 1200, 800
TOP = (238, 248, 255)
BOTTOM = (221, 236, 249)
ARROW_LIGHT = (150, 205, 245)
ARROW = (40, 140, 228)


def background():
    bg = Image.new("RGB", (W, H))
    px = bg.load()
    for y in range(H):
        t = y / (H - 1)
        c = tuple(int(TOP[i] + (BOTTOM[i] - TOP[i]) * t) for i in range(3))
        for x in range(W):
            px[x, y] = c
    return bg


def shadows(img, figs):
    layer = Image.new("L", (W, H), 0)
    d = ImageDraw.Draw(layer)
    for f in figs:
        s = f["shadow"]
        x0, x1, y = s["x0"] * W, s["x1"] * W, s["y"] * H
        pad = (x1 - x0) * 0.12 + 18
        d.ellipse((x0 - pad, y - 9, x1 + pad, y + 13), fill=70)
    layer = layer.filter(ImageFilter.GaussianBlur(11))
    dark = Image.new("RGB", (W, H), (150, 175, 200))
    return Image.composite(dark, img, layer)


def _bezier(p0, p1, p2, t):
    return tuple((1 - t) ** 2 * p0[i] + 2 * (1 - t) * t * p1[i] + t * t * p2[i] for i in range(2))


def arrow(img, frm, to, bend=0.35, width=15, scale=4):
    """Curved arrow that thickens and darkens towards a triangular head."""
    big = Image.new("RGBA", (W * scale, H * scale), (0, 0, 0, 0))
    d = ImageDraw.Draw(big)
    p0 = (frm[0] * W * scale, frm[1] * H * scale)
    p2 = (to[0] * W * scale, to[1] * H * scale)
    mx, my = (p0[0] + p2[0]) / 2, (p0[1] + p2[1]) / 2
    dx, dy = p2[0] - p0[0], p2[1] - p0[1]
    p1 = (mx + dy * bend, my - dx * bend)
    n = 80
    head = 0.30
    pts = [_bezier(p0, p1, p2, i / n) for i in range(n + 1)]
    cut = int(n * (1 - head))
    for i in range(cut):
        t = i / cut
        col = tuple(int(ARROW_LIGHT[k] + (ARROW[k] - ARROW_LIGHT[k]) * t) for k in range(3))
        r = (2.5 + width * 0.5 * t ** 0.8) * scale / 2
        x, y = pts[i]
        d.ellipse((x - r, y - r, x + r, y + r), fill=col + (int(110 + 145 * t),))
    tip = pts[-1]
    base = pts[cut]
    ang = math.atan2(tip[1] - base[1], tip[0] - base[0])
    hw = width * 1.25 * scale
    left = (base[0] + math.cos(ang + math.pi / 2) * hw, base[1] + math.sin(ang + math.pi / 2) * hw)
    right = (base[0] + math.cos(ang - math.pi / 2) * hw, base[1] + math.sin(ang - math.pi / 2) * hw)
    d.polygon([tip, left, right], fill=ARROW + (255,))
    small = big.resize((W, H), Image.LANCZOS)
    img.paste(small, (0, 0), small)


def rotate_arrow(img, centre, r=34, scale=4):
    """Three-quarter circular arrow showing forearm rotation."""
    big = Image.new("RGBA", (W * scale, H * scale), (0, 0, 0, 0))
    d = ImageDraw.Draw(big)
    cx, cy = centre[0] * W * scale, centre[1] * H * scale
    R = r * scale
    a0, a1 = 200, 470
    steps = 90
    pts = []
    for i in range(steps + 1):
        a = math.radians(a0 + (a1 - a0) * i / steps)
        pts.append((cx + R * math.cos(a), cy + R * 0.55 * math.sin(a)))
    for i in range(steps - 12):
        t = i / (steps - 12)
        col = tuple(int(ARROW_LIGHT[k] + (ARROW[k] - ARROW_LIGHT[k]) * t) for k in range(3))
        rr = (2 + 5 * t) * scale / 2
        x, y = pts[i]
        d.ellipse((x - rr, y - rr, x + rr, y + rr), fill=col + (int(120 + 135 * t),))
    tip, base = pts[-1], pts[-13]
    ang = math.atan2(tip[1] - base[1], tip[0] - base[0])
    hw = 10 * scale
    d.polygon([tip, (base[0] + math.cos(ang + math.pi / 2) * hw, base[1] + math.sin(ang + math.pi / 2) * hw),
               (base[0] + math.cos(ang - math.pi / 2) * hw, base[1] + math.sin(ang - math.pi / 2) * hw)],
              fill=ARROW + (255,))
    small = big.resize((W, H), Image.LANCZOS)
    img.paste(small, (0, 0), small)


def compose(out_dir, scene):
    lay = json.load(open(os.path.join(out_dir, scene + ".layout.json")))
    fig = Image.open(os.path.join(out_dir, scene + ".figures.png")).convert("RGBA").resize((W, H), Image.LANCZOS)
    img = shadows(background(), lay["figures"])
    for a in lay["arrows"]:
        if a["kind"] == "curve":
            arrow(img, a["frm"], a["to"], bend=-0.35 if a.get("up") else 0.35)
    img.paste(fig, (0, 0), fig)
    for a in lay["arrows"]:
        if a["kind"] == "rotate":
            hands = lay["figures"][a["phase"]]["hands"]
            h = max(hands, key=lambda q: q[0])   # the hand furthest right in the frame
            rotate_arrow(img, (h[0] + 0.012, h[1] - 0.005), r=30)
    path = os.path.join(out_dir, scene + ".webp")
    img.save(path, "WEBP", quality=84, method=6)
    digest = hashlib.sha256(open(path, "rb").read()).hexdigest()
    print(path, os.path.getsize(path), digest)


if __name__ == "__main__":
    compose(sys.argv[1], sys.argv[2])
