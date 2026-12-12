"""Original programmatic exercise illustrations (development tool, never shipped at runtime).

A parametric athlete is posed with forward kinematics and drawn as layered SVG shapes in the
house style of the approved benchmark `guide_bulgarian_split_squat.webp`: pale blue panel, light
blue tank top, navy leggings, white trainers with blue accents, dark grey equipment.

Angles are absolute screen directions in degrees: 0 points down, 90 points the way the athlete
faces (+x in side view), 180 points up, -90 points backwards.
"""

from __future__ import annotations

import math
from dataclasses import dataclass, field

# ---------------------------------------------------------------- palette (sampled from benchmark)
SKIN = ("#f7bf93", "#f2ae80", "#d88d62", "#9a6142")  # light, base, shade, outline
SKIN_FAR = ("#eaa97d", "#df9c70", "#c27a52", "#8a563a")
TANK = ("#86c4f8", "#5aa9ec", "#3d8bd6", "#2a68a6")
TANK_FAR = ("#6fb2ec", "#4b98de", "#3279c2", "#245c94")
LEG = ("#3a5584", "#26395b", "#172741", "#0e182b")
LEG_FAR = ("#2c4369", "#1d2e4b", "#121f35", "#0b1424")
HAIR = ("#8b604a", "#6a4637", "#4b2f24", "#38221a")
SHOE = ("#ffffff", "#f3f6fd", "#d9e0ee", "#9aa6bd")
SHOE_BLUE = "#2f72d8"
IRON = ("#5b5f66", "#34373c", "#222428", "#141518")
PAD = ("#6b6f76", "#4a4e55", "#34373c", "#1f2124")
BG_TOP, BG_BOTTOM = "#e6f4fe", "#ecf7fd"
ARROW = "#2e92e7"


def vec(angle_deg: float, length: float) -> tuple[float, float]:
    a = math.radians(angle_deg)
    return (math.sin(a) * length, math.cos(a) * length)


def add(p, q):
    return (p[0] + q[0], p[1] + q[1])


def sub(p, q):
    return (p[0] - q[0], p[1] - q[1])


def mirror_angle(a: float) -> float:
    return -a


class Svg:
    def __init__(self, w=1200, h=800):
        self.w, self.h = w, h
        self.defs: list[str] = []
        self.body: list[str] = []
        self._gid = 0

    def gradient(self, p0, p1, stops) -> str:
        self._gid += 1
        gid = f"g{self._gid}"
        s = "".join(f'<stop offset="{o}" stop-color="{c}"/>' for o, c in stops)
        self.defs.append(
            f'<linearGradient id="{gid}" gradientUnits="userSpaceOnUse" '
            f'x1="{p0[0]:.1f}" y1="{p0[1]:.1f}" x2="{p1[0]:.1f}" y2="{p1[1]:.1f}">{s}</linearGradient>'
        )
        return f"url(#{gid})"

    def add(self, s: str):
        self.body.append(s)

    def render(self) -> str:
        return (
            f'<svg xmlns="http://www.w3.org/2000/svg" width="{self.w}" height="{self.h}" '
            f'viewBox="0 0 {self.w} {self.h}"><defs>{"".join(self.defs)}</defs>'
            + "".join(self.body)
            + "</svg>"
        )


def path_d(points, close=True) -> str:
    d = "M " + " L ".join(f"{x:.1f} {y:.1f}" for x, y in points)
    return d + (" Z" if close else "")


def smooth_d(points, close=True) -> str:
    """Catmull-Rom spline through points, as cubic Beziers."""
    n = len(points)
    pts = points
    d = f"M {pts[0][0]:.1f} {pts[0][1]:.1f}"
    rng = range(n) if close else range(n - 1)
    for i in rng:
        p0 = pts[(i - 1) % n] if close or i > 0 else pts[i]
        p1 = pts[i]
        p2 = pts[(i + 1) % n]
        p3 = pts[(i + 2) % n] if close or i + 2 < n else p2
        c1 = (p1[0] + (p2[0] - p0[0]) / 6, p1[1] + (p2[1] - p0[1]) / 6)
        c2 = (p2[0] - (p3[0] - p1[0]) / 6, p2[1] - (p3[1] - p1[1]) / 6)
        d += f" C {c1[0]:.1f} {c1[1]:.1f} {c2[0]:.1f} {c2[1]:.1f} {p2[0]:.1f} {p2[1]:.1f}"
    return d + (" Z" if close else "")


def limb(svg: Svg, p0, p1, radii, palette, light_side=1, stroke=2.2, mode="normal"):
    """A tapered, muscle-shaped segment from p0 to p1 with radii (start, middle, end[, bulge_pos])."""
    r0, rm, r1 = radii[:3]
    bulge = radii[3] if len(radii) > 3 else 0.4
    dx, dy = p1[0] - p0[0], p1[1] - p0[1]
    L = math.hypot(dx, dy) or 1e-6
    ux, uy = dx / L, dy / L
    nx, ny = -uy, ux
    left, right = [], []
    steps = 18
    for i in range(steps + 1):
        t = i / steps
        if t <= bulge:
            k = t / bulge
            r = r0 + (rm - r0) * math.sin(k * math.pi / 2)
        else:
            k = (t - bulge) / (1 - bulge)
            r = rm + (r1 - rm) * (1 - math.cos(k * math.pi / 2))
        cx, cy = p0[0] + dx * t, p0[1] + dy * t
        left.append((cx + nx * r, cy + ny * r))
        right.append((cx - nx * r, cy - ny * r))
    cap1 = [(p1[0] + (nx * math.cos(a) + ux * math.sin(a)) * r1, p1[1] + (ny * math.cos(a) + uy * math.sin(a)) * r1)
            for a in [math.pi * k / 8 for k in range(1, 8)]]
    cap0 = [(p0[0] + (-nx * math.cos(a) - ux * math.sin(a)) * r0, p0[1] + (-ny * math.cos(a) - uy * math.sin(a)) * r0)
            for a in [math.pi * k / 8 for k in range(1, 8)]]
    pts = left + cap1 + right[::-1] + cap0
    mid = ((p0[0] + p1[0]) / 2, (p0[1] + p1[1]) / 2)
    side = (nx * light_side, ny * light_side)
    g = svg.gradient(
        (mid[0] + side[0] * rm, mid[1] + side[1] * rm),
        (mid[0] - side[0] * rm, mid[1] - side[1] * rm),
        [(0, palette[0]), (0.45, palette[1]), (1, palette[2])],
    )
    if mode == "outline":
        svg.add(f'<path d="{smooth_d(pts)}" fill="{palette[3]}" stroke="{palette[3]}" stroke-width="{stroke*2}" stroke-linejoin="round"/>')
    elif mode == "fill":
        svg.add(f'<path d="{smooth_d(pts)}" fill="{g}"/>')
    else:
        svg.add(f'<path d="{smooth_d(pts)}" fill="{g}" stroke="{palette[3]}" stroke-width="{stroke}" stroke-linejoin="round"/>')


def chain(svg: Svg, segments, palette, light_side=1, stroke=2.2):
    """Draw connected segments as one seamless shape: a shared outline pass, then the fills."""
    for p0, p1, radii in segments:
        limb(svg, p0, p1, radii, palette, light_side, stroke, mode="outline")
    for p0, p1, radii in segments:
        limb(svg, p0, p1, radii, palette, light_side, stroke, mode="fill")


def blob(svg: Svg, pts, palette, p0, p1, stroke=2.2, smooth=True):
    g = svg.gradient(p0, p1, [(0, palette[0]), (0.5, palette[1]), (1, palette[2])])
    d = smooth_d(pts) if smooth else path_d(pts)
    svg.add(f'<path d="{d}" fill="{g}" stroke="{palette[3]}" stroke-width="{stroke}" stroke-linejoin="round"/>')


def local(origin, angle_deg, pts, flip=1):
    """Map points given as (forward, up) in a frame whose 'up' axis points along angle_deg."""
    up = vec(angle_deg, 1)
    fwd = vec(angle_deg - 90 * flip, 1)  # perpendicular, towards facing side
    return [(origin[0] + fwd[0] * f + up[0] * u, origin[1] + fwd[1] * f + up[1] * u) for f, u in pts]


# ---------------------------------------------------------------- proportions (pixels at scale 1)
@dataclass
class Body:
    scale: float = 1.0
    torso: float = 190
    neck: float = 26
    head_r: float = 44
    upper_arm: float = 128
    forearm: float = 112
    thigh: float = 182
    shin: float = 176
    foot: float = 86
    heel: float = 22

    def s(self, v):
        return v * self.scale


# ---------------------------------------------------------------- equipment
def dumbbell_end(svg: Svg, c, r=26, rot=0.0):
    """Hex dumbbell seen end-on."""
    pts = [(c[0] + r * math.cos(math.radians(rot + 60 * k)), c[1] + r * math.sin(math.radians(rot + 60 * k))) for k in range(6)]
    blob(svg, pts, IRON, (c[0] - r, c[1] - r), (c[0] + r, c[1] + r), smooth=False)
    svg.add(f'<circle cx="{c[0]:.1f}" cy="{c[1]:.1f}" r="{r*0.42:.1f}" fill="{IRON[2]}" stroke="{IRON[3]}" stroke-width="1.5"/>')
    svg.add(f'<path d="M {c[0]-r*0.55:.1f} {c[1]-r*0.55:.1f} L {c[0]-r*0.15:.1f} {c[1]-r*0.8:.1f}" stroke="#80858d" stroke-width="2" stroke-linecap="round"/>')


def dumbbell_side(svg: Svg, c, axis_deg=90, handle=34, head_w=22, head_h=46):
    """Hex dumbbell seen from the side: handle along axis_deg with a head at each end."""
    a = vec(axis_deg, 1)
    n = (-a[1], a[0])
    for sgn in (-1, 1):
        hc = add(c, (a[0] * sgn * (handle / 2 + head_w / 2), a[1] * sgn * (handle / 2 + head_w / 2)))
        hw, hh = head_w / 2, head_h / 2
        corners = [(-hw, -hh * 0.75), (-hw * 0.6, -hh), (hw * 0.6, -hh), (hw, -hh * 0.75), (hw, hh * 0.75), (hw * 0.6, hh), (-hw * 0.6, hh), (-hw, hh * 0.75)]
        pts = [(hc[0] + a[0] * x + n[0] * y, hc[1] + a[1] * x + n[1] * y) for x, y in corners]
        blob(svg, pts, IRON, add(hc, (n[0] * -hh, n[1] * -hh)), add(hc, (n[0] * hh, n[1] * hh)), smooth=False)
    p0 = add(c, (a[0] * -handle / 2, a[1] * -handle / 2))
    p1 = add(c, (a[0] * handle / 2, a[1] * handle / 2))
    svg.add(f'<path d="M {p0[0]:.1f} {p0[1]:.1f} L {p1[0]:.1f} {p1[1]:.1f}" stroke="{IRON[2]}" stroke-width="9" stroke-linecap="round"/>')
    svg.add(f'<path d="M {p0[0]:.1f} {p0[1]:.1f} L {p1[0]:.1f} {p1[1]:.1f}" stroke="#7d828a" stroke-width="3" stroke-linecap="round"/>')


def kneeling_pad(svg: Svg, x0, x1, floor):
    pts = [(x0, floor), (x0 + 6, floor - 22), (x1 - 6, floor - 22), (x1, floor)]
    blob(svg, pts, PAD, (0, floor - 22), (0, floor), smooth=False)
    svg.add(f'<path d="M {x0+8} {floor-19} L {x1-8} {floor-19}" stroke="#8a8e95" stroke-width="2" stroke-linecap="round"/>')


def floor_shadow(svg: Svg, cx, floor, rx, ry=9, opacity=0.13):
    svg.add(f'<ellipse cx="{cx:.1f}" cy="{floor+2:.1f}" rx="{rx:.1f}" ry="{ry:.1f}" fill="#4a6a8a" opacity="{opacity}"/>')


def arrow(svg: Svg, p0, p1, bend=60, width=9):
    """Curved instructional arrow from p0 to p1."""
    mx, my = (p0[0] + p1[0]) / 2, (p0[1] + p1[1]) / 2
    dx, dy = p1[0] - p0[0], p1[1] - p0[1]
    L = math.hypot(dx, dy)
    c = (mx - dy / L * bend, my + dx / L * bend)
    t = 0.86
    q = ((1 - t) ** 2 * p0[0] + 2 * (1 - t) * t * c[0] + t * t * p1[0], (1 - t) ** 2 * p0[1] + 2 * (1 - t) * t * c[1] + t * t * p1[1])
    g = svg.gradient(p0, p1, [(0, "#9fd0f7"), (1, ARROW)])
    svg.add(f'<path d="M {p0[0]:.1f} {p0[1]:.1f} Q {c[0]:.1f} {c[1]:.1f} {q[0]:.1f} {q[1]:.1f}" fill="none" stroke="{g}" stroke-width="{width}" stroke-linecap="round"/>')
    ang = math.atan2(p1[1] - c[1], p1[0] - c[0])
    hl, hw = 30, 20
    tip = p1
    b = (tip[0] - math.cos(ang) * hl, tip[1] - math.sin(ang) * hl)
    l = (b[0] - math.sin(ang) * hw, b[1] + math.cos(ang) * hw)
    r = (b[0] + math.sin(ang) * hw, b[1] - math.cos(ang) * hw)
    svg.add(f'<path d="{path_d([tip, l, r])}" fill="{ARROW}" stroke="{ARROW}" stroke-width="3" stroke-linejoin="round"/>')


def background(svg: Svg):
    g = svg.gradient((0, 0), (0, svg.h), [(0, BG_TOP), (1, BG_BOTTOM)])
    svg.add(f'<rect width="{svg.w}" height="{svg.h}" fill="{g}"/>')
