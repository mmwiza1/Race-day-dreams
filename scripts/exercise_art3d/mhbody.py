"""Load, shape and pose the CC0 MakeHuman base body with NumPy only.

Development tool for exercise illustrations. Never shipped in the app.
Assets come from the MakeHuman repository's CC0 asset tree, fetched by
fetch_assets.sh at a pinned commit (see ARTWORK_PRODUCTION_POC.md).

Coordinates: MakeHuman units (decimetres), +Y up, +Z towards the viewer's
front of the body, +X is the body's left.
"""
from __future__ import annotations

import json
import math
import os
from dataclasses import dataclass, field

import numpy as np

DATA = os.environ.get("MH_DATA", "")


def _p(*parts):
    return os.path.join(DATA, *parts)


# ---------------------------------------------------------------- loading

def load_obj(path):
    verts, faces, groups = [], [], {}
    current = None
    with open(path) as fh:
        for line in fh:
            if line.startswith("v "):
                verts.append([float(x) for x in line.split()[1:4]])
            elif line.startswith("g "):
                current = line.split()[1]
            elif line.startswith("f "):
                idx = [int(tok.split("/")[0]) - 1 for tok in line.split()[1:]]
                groups.setdefault(current, []).append(idx)
    return np.array(verts, dtype=np.float64), groups


def load_target(path):
    idx, d = [], []
    with open(path) as fh:
        for line in fh:
            if not line.strip() or line[0] == "#":
                continue
            a = line.split()
            idx.append(int(a[0]))
            d.append([float(a[1]), float(a[2]), float(a[3])])
    return np.array(idx, dtype=int), np.array(d, dtype=np.float64).reshape(-1, 3)


@dataclass
class BodyShape:
    """Blend weights for the macro targets (all CC0)."""
    muscle_max: float = 0.45      # share of the max-muscle target
    weight_min: float = 0.25      # share of the min-weight (leaner) target
    ideal_proportions: float = 0.8
    height_max: float = 0.2
    cup_min: float = 0.3


def shaped_vertices(shape: BodyShape):
    verts, groups = load_obj(_p("3dobjs", "base.obj"))
    out = verts.copy()
    mac = "targets/macrodetails"
    avg = 1.0 - shape.muscle_max - shape.weight_min
    i, d = load_target(_p(mac, "caucasian-female-young.target"))
    out[i] += d
    for name, w in [
        ("universal-female-young-averagemuscle-averageweight", avg),
        ("universal-female-young-maxmuscle-averageweight", shape.muscle_max),
        ("universal-female-young-averagemuscle-minweight", shape.weight_min),
    ]:
        i, d = load_target(_p(mac, name + ".target"))
        out[i] += w * d
    for rel, w in [
        ("macrodetails/proportions/female-young-averagemuscle-averageweight-idealproportions", shape.ideal_proportions),
        ("macrodetails/height/female-young-averagemuscle-averageweight-maxheight", shape.height_max),
        ("breast/female-young-averagemuscle-averageweight-mincup-averagefirmness", shape.cup_min),
    ]:
        if w:
            i, d = load_target(_p("targets", rel + ".target"))
            out[i] += w * d
    return out, groups


# ---------------------------------------------------------------- skeleton

def load_skeleton(verts):
    sk = json.load(open(_p("rigs", "default.mhskel")))
    joints = {k: verts[v].mean(axis=0) for k, v in sk["joints"].items()}
    bones = {}
    for name, b in sk["bones"].items():
        bones[name] = dict(head=joints[b["head"]], tail=joints[b["tail"]], parent=b["parent"])
    w = json.load(open(_p("rigs", "default_weights.mhw")))["weights"]
    return bones, w


def bone_order(bones):
    order, seen = [], set()

    def visit(n):
        if n in seen:
            return
        p = bones[n]["parent"]
        if p:
            visit(p)
        seen.add(n)
        order.append(n)

    for n in bones:
        visit(n)
    return order


# ---------------------------------------------------------------- rotations

def unit(v):
    v = np.asarray(v, dtype=np.float64)
    return v / np.linalg.norm(v)


def rot_between(a, b):
    a, b = unit(a), unit(b)
    v = np.cross(a, b)
    c = float(np.dot(a, b))
    if c < -0.999999:
        axis = unit(np.cross(a, [1, 0, 0] if abs(a[0]) < 0.9 else [0, 1, 0]))
        return axis_angle(axis, math.pi)
    vx = np.array([[0, -v[2], v[1]], [v[2], 0, -v[0]], [-v[1], v[0], 0]])
    return np.eye(3) + vx + vx @ vx * (1.0 / (1.0 + c))


def axis_angle(axis, ang):
    x, y, z = unit(axis)
    c, s, t = math.cos(ang), math.sin(ang), 1 - math.cos(ang)
    return np.array([
        [t * x * x + c, t * x * y - s * z, t * x * z + s * y],
        [t * x * y + s * z, t * y * y + c, t * y * z - s * x],
        [t * x * z - s * y, t * y * z + s * x, t * z * z + c],
    ])


def direction(theta_deg, phi_deg=0.0):
    """Sagittal-plane helper: 0 = straight down, 90 = forward (+Z), 180 = up.
    phi tilts towards the body's left (+X)."""
    t, p = math.radians(theta_deg), math.radians(phi_deg)
    return unit([math.sin(p), -math.cos(t) * math.cos(p), math.sin(t) * math.cos(p)])


# ---------------------------------------------------------------- posing

@dataclass
class Pose:
    """Per-bone targets. `aim[bone] = (direction, twist_deg)` points the
    bone along a world direction (minimal rotation from the parent's frame)
    then twists it about its own axis. `rot[bone]` applies a raw world
    rotation on top of the parent. Unlisted bones follow their parent."""
    aim: dict = field(default_factory=dict)
    rot: dict = field(default_factory=dict)
    curl: dict = field(default_factory=dict)   # bone -> (rest-space axis, degrees)
    root_rot: np.ndarray = field(default_factory=lambda: np.eye(3))


def pose_skeleton(bones, pose: Pose):
    order = bone_order(bones)
    R, P = {}, {}
    for n in order:
        b = bones[n]
        par = b["parent"]
        if par is None:
            Rp, base = pose.root_rot, b["head"]
            pos = b["head"]
        else:
            Rp = R[par]
            ph = bones[par]["head"]
            pos = P[par] + Rp @ (b["head"] - ph)
        r = Rp
        if n in pose.rot:
            r = pose.rot[n] @ r
        if n in pose.curl:
            ax, deg = pose.curl[n]
            r = axis_angle(Rp @ np.asarray(ax, dtype=float), math.radians(deg)) @ r
        if n in pose.aim:
            d, tw = pose.aim[n]
            cur = r @ (b["tail"] - b["head"])
            r = rot_between(cur, d) @ r
            if tw:
                r = axis_angle(d, math.radians(tw)) @ r
        R[n], P[n] = r, pos
    return R, P


def skin(verts, bones, weights, R, P):
    out = np.zeros_like(verts)
    total = np.zeros(len(verts))
    for n, pairs in weights.items():
        if n not in R:
            continue
        a = np.array(pairs)
        idx = a[:, 0].astype(int)
        w = a[:, 1]
        local = verts[idx] - bones[n]["head"]
        out[idx] += w[:, None] * (local @ R[n].T + P[n])
        total[idx] += w
    miss = total < 1e-6
    out[~miss] /= total[~miss, None]
    out[miss] = verts[miss]
    return out


def joint(bones, R, P, name, at="head"):
    b = bones[name]
    if at == "head":
        return P[name]
    return P[name] + R[name] @ (b["tail"] - b["head"])


THUMB_SIGN = float(os.environ.get("THUMB_SIGN", "-1"))


def knuckle_axis(bones, side):
    a = bones["finger2-1." + side]["head"]
    b = bones["finger5-1." + side]["head"]
    return unit(b - a)


def grip(pose, bones, side, amount=1.0, thumb=1.0):
    """Close the hand around a handle: fingers 2-5 flex about the knuckle line."""
    ax = knuckle_axis(bones, side)
    sgn = 1.0 if side == "L" else -1.0
    for f in (2, 3, 4, 5):
        for seg, deg in ((1, 62), (2, 78), (3, 50)):
            pose.curl["finger%d-%d.%s" % (f, seg, side)] = (ax * sgn, deg * amount)
    tax = unit(np.cross(bones["finger1-1." + side]["tail"] - bones["finger1-1." + side]["head"], ax))
    for seg, deg in ((1, 30), (2, 35), (3, 30)):
        pose.curl["finger1-%d.%s" % (seg, side)] = (tax * THUMB_SIGN * sgn, deg * thumb)


def grip_centre(bones, R, P, side):
    pts = []
    for f in (2, 3, 4, 5):
        for seg in (1, 2, 3):
            pts.append(joint(bones, R, P, "finger%d-%d.%s" % (f, seg, side)))
        pts.append(joint(bones, R, P, "finger%d-3.%s" % (f, side), at="tail"))
    c = np.mean(pts, axis=0)
    a = joint(bones, R, P, "finger2-1." + side)
    b = joint(bones, R, P, "finger5-1." + side)
    return c, unit(b - a)
