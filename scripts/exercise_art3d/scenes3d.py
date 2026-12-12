"""Exercise scenes for the 3D illustration pipeline (development tool).

Each scene lists athlete phases (pose + placement + props), a camera and the
movement arrows. render3d.py renders the figures in Blender and writes the
projected shadow and arrow anchors to JSON; compose.py paints the final
1200 x 800 image in the house style.
"""
from __future__ import annotations

import math

import numpy as np

import mhbody as mh
import poses3d as P

NEAR, FAR = P.NEAR, P.FAR


def cam_orbit(azimuth_deg, height, target, dist=60.0, elevation_deg=0.0):
    """azimuth 0 = pure side view from the body's right; 90 = from the front."""
    a = math.radians(azimuth_deg)
    e = math.radians(elevation_deg)
    tx, ty, tz = target
    loc = (tx - dist * math.cos(a) * math.cos(e), height + dist * math.sin(e), tz + dist * math.sin(a) * math.cos(e))
    return loc, (tx, ty, tz)


def along(azimuth_deg, offset, depth=0.0):
    """World position `offset` units along the camera's horizontal axis, so
    phases line up across the frame instead of stepping into depth."""
    a = math.radians(azimuth_deg)
    return (offset * math.sin(a) - depth * math.cos(a), 0.0, offset * math.cos(a) + depth * math.sin(a))


# ---------------------------------------------------------------- pistol squat

def pistol_squat():
    top, bottom = P.pistol_top(), P.pistol_bottom()
    loc, tgt = cam_orbit(28, 8.4, (0, 8.4, -1.2), elevation_deg=4)
    return dict(
        phases=[dict(pose=top, origin=along(28, -8.8)), dict(pose=bottom, origin=along(28, 5.6))],
        camera=dict(loc=loc, target=tgt, ortho=29.5),
        arrows=[dict(kind="curve", frm=(0.47, 0.30), to=(0.55, 0.42))],
        alt="Unsupported pistol squat in two phases. Left: standing tall on one leg with the other leg "
            "lifted slightly in front and both arms reaching forward. Right: at full depth on the standing "
            "leg with the heel down and the knee travelling forward over the toes, the free leg held straight "
            "out in front just off the floor, the chest leaning forward and the arms reaching forward for balance. "
            "No support is used.",
    )


# ---------------------------------------------------------------- Zottman curl

def _zottman(phase, bones):
    p = mh.Pose()
    P.spine(p, 2, head=-6, yaw=-14)
    P.leg(p, NEAR, 0, 0, 62, thigh_phi=4)
    P.leg(p, FAR, 0, 0, 62, thigh_phi=-4)
    for side, s in (("L", 1), ("R", -1)):
        if phase == 0:     # arms long at the sides, palms forward
            P.arm(p, side, 0, 2, 2, upper_phi=7 * s, fore_phi=9 * s, hand_phi=9 * s,
                  twist_fore=90 * s, bones=bones)
        elif phase == 1:   # top of the curl, palms up
            P.arm(p, side, 6, 112, 112, upper_phi=5 * s, fore_phi=6 * s, hand_phi=6 * s,
                  twist_fore=90 * s, bones=bones)
        else:              # still at the top, forearms rotated so the palms face down
            P.arm(p, side, 6, 112, 112, upper_phi=5 * s, fore_phi=6 * s, hand_phi=6 * s,
                  twist_fore=-90 * s, bones=bones)
        mh.grip(p, bones, side)
    return p


def zottman_curl(bones):
    loc, tgt = cam_orbit(32, 8.4, (0, 7.8, 0), elevation_deg=30)
    phases = [dict(pose=_zottman(i, bones), origin=(x, 0, z), dumbbells=True)
              for i, (x, _, z) in enumerate(along(32, k * 10.2) for k in (-1, 0, 1))]
    return dict(
        phases=phases,
        camera=dict(loc=loc, target=tgt, ortho=35.0),
        arrows=[dict(kind="curve", frm=(0.30, 0.34), to=(0.37, 0.44)),
                dict(kind="curve", frm=(0.63, 0.34), to=(0.70, 0.44)),
                dict(kind="rotate", phase=2, anchor="hands")],
        alt="Zottman curl in three phases with a dumbbell in each hand. Left: standing tall with the arms long "
            "at the sides and the palms facing forward. Centre: elbows stay by the sides as the dumbbells are "
            "curled up, palms facing up. Right: at the top the forearms rotate so the palms face down, ready "
            "for a slow lowering with the palms down. The rotation happens at the top, never at the bottom.",
    )


# ---------------------------------------------------------------- tall-kneeling press

def _kneel(phase, bones):
    p = mh.Pose()
    P.spine(p, 0, head=-4, yaw=-12)
    for side, s in (("L", 1), ("R", -1)):
        # knees down, shins angled up to the ankle, toes tucked under (ball of the foot on the floor)
        P.leg(p, side, 0, -106, -8, thigh_phi=3 * s)
        for t in range(1, 6):
            p.aim["toe%d-1.%s" % (t, side)] = (mh.direction(80), 0)
        if phase == 0:  # dumbbells at the shoulders, palms forward, elbows under the wrists
            P.arm(p, side, 18, 172, 172, upper_phi=62 * s, fore_phi=6 * s, hand_phi=6 * s,
                  twist_fore=90 * s, bones=bones)
        else:           # arms locked overhead, biceps by the ears
            P.arm(p, side, 176, 178, 178, upper_phi=14 * s, fore_phi=6 * s, hand_phi=6 * s,
                  twist_fore=90 * s, bones=bones)
        mh.grip(p, bones, side)
    return p


def tall_kneeling_overhead_press(bones):
    loc, tgt = cam_orbit(40, 7.6, (0, 7.6, 0), elevation_deg=6)
    phases = [dict(pose=_kneel(i, bones), origin=(x, 0, z), dumbbells=True, kneeling_pad=True)
              for i, (x, _, z) in enumerate(along(40, k) for k in (-8.4, 8.4))]
    return dict(
        phases=phases,
        camera=dict(loc=loc, target=tgt, ortho=31.0),
        arrows=[dict(kind="curve", frm=(0.46, 0.42), to=(0.54, 0.32), up=True)],
        alt="Tall-kneeling dumbbell overhead press in two phases, viewed from the front at an angle. Left: "
            "kneeling upright on a pad on both knees, hip-width apart, hips fully extended, toes tucked, with a "
            "dumbbell held at each shoulder. Right: both arms pressed straight overhead with the ribs down and "
            "the hips still extended, no backward lean.",
    )


SCENES = {
    "guide_pistol_squat": lambda bones: pistol_squat(),
    "guide_zottman_curl": zottman_curl,
    "guide_tall_kneeling_overhead_press": tall_kneeling_overhead_press,
}
