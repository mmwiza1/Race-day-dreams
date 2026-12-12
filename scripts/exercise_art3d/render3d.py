"""Render an exercise scene with Blender (bpy) and write layout metadata.

    MH_DATA=<makehuman data dir> python render3d.py OUT_DIR SCENE [--samples N] [--scale S]

Writes OUT_DIR/SCENE.figures.png (transparent) and OUT_DIR/SCENE.layout.json.
"""
from __future__ import annotations

import argparse
import json
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
import bpy  # noqa: E402
import numpy as np  # noqa: E402
from bpy_extras.object_utils import world_to_camera_view  # noqa: E402
from mathutils import Vector  # noqa: E402

import mhbody as mh  # noqa: E402
import scene3d as s3  # noqa: E402
import scenes3d  # noqa: E402


def kneeling_pad(ath, mats):
    kn = [ath.joint("lowerleg01." + sd) for sd in "LR"]
    c = np.mean(kn, axis=0)
    toes = [ath.joint("toe3-1." + sd) for sd in "LR"]
    back = min(t[2] for t in toes) - 0.6
    front = c[2] + 1.0
    bpy.ops.mesh.primitive_cube_add(size=1, location=(c[0], 0.12, (back + front) / 2))
    pad = bpy.context.active_object
    pad.scale = (abs(kn[0][0] - kn[1][0]) + 2.6, 0.24, front - back)
    bev = pad.modifiers.new("bev", "BEVEL")
    bev.width = 0.1
    bev.segments = 4
    pad.data.materials.append(mats["pad"])
    bpy.ops.object.shade_smooth()
    return pad


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("out")
    ap.add_argument("scene")
    ap.add_argument("--samples", type=int, default=96)
    ap.add_argument("--scale", type=float, default=2.0, help="supersampling factor")
    a = ap.parse_args()
    os.makedirs(a.out, exist_ok=True)
    s3.reset()
    mats = s3.materials()
    eye = s3.eye_material()
    probe = s3.Athlete()
    spec = scenes3d.SCENES[a.scene](probe.bones)
    figs = []
    for ph in spec["phases"]:
        ath = s3.Athlete()
        floor = 0.24 if ph.get("kneeling_pad") else 0.0
        ob, vp = s3.build_athlete(ath, ph["pose"], mats, origin=ph["origin"], floor=floor)
        s3.add_eyes(ath, eye)
        s3.add_hair(ath, vp, mats)
        if ph.get("dumbbells"):
            for sd in "LR":
                c, ax = mh.grip_centre(ath.bones, ath.R, ath.P, sd)
                s3.dumbbell("db_%s_%d" % (sd, len(figs)), c, ax, mats)
        if ph.get("kneeling_pad"):
            kneeling_pad(ath, mats)
        lo = vp[np.unique(np.array([i for f in ath.faces for i in f]))]
        figs.append(dict(ath=ath, verts=lo))
    w, h = int(1200 * a.scale), int(800 * a.scale)
    cam = spec["camera"]
    s3.setup_render(os.path.join(a.out, a.scene + ".figures.png"), width=w, height=h,
                    samples=a.samples, ortho_scale=cam["ortho"], cam_loc=cam["loc"], cam_target=cam["target"])
    s3.light("key", (-16, 22, 18), (0, 6, 0), 4200, size=12)
    s3.light("fill", (-6, 8, 30), (0, 6, 0), 1500, size=18)
    s3.light("rim", (18, 14, -12), (0, 8, 0), 1700, size=8)
    sc = bpy.context.scene
    bpy.context.view_layer.update()
    camobj = sc.camera
    layout = dict(scene=a.scene, alt=spec["alt"], arrows=spec["arrows"], figures=[])
    for f in figs:
        v = f["verts"]
        ground = v[v[:, 1] < v[:, 1].min() + 0.6]
        pts = [world_to_camera_view(sc, camobj, Vector(p)) for p in ground[::7]]
        xs = [p.x for p in pts]
        ys = [p.y for p in pts]
        hands = []
        for sd in "LR":
            q = world_to_camera_view(sc, camobj, Vector(f["ath"].joint("wrist." + sd)))
            hands.append((q.x, 1 - q.y))
        bb = [world_to_camera_view(sc, camobj, Vector(p)) for p in v[::23]]
        layout["figures"].append(dict(
            shadow=dict(x0=min(xs), x1=max(xs), y=1 - float(np.mean(ys))),
            hands=hands,
            bbox=(min(p.x for p in bb), 1 - max(p.y for p in bb), max(p.x for p in bb), 1 - min(p.y for p in bb)),
        ))
    s3.render()
    with open(os.path.join(a.out, a.scene + ".layout.json"), "w") as fh:
        json.dump(layout, fh, indent=1)


if __name__ == "__main__":
    main()
