"""Exercise poses expressed as world directions for the MakeHuman rig.

direction(theta, phi): theta 0 = down, 90 = forward, 180 = up; phi leans
towards the body's left (+X). The camera for side views sits at -X, so the
body's right side (.R bones) is nearest the viewer.
"""
from mhbody import Pose, axis_angle, direction as d
import math


NEAR, FAR = "L", "R"   # the side-view camera sits at -X; verified by render


def X(deg):
    return axis_angle([1, 0, 0], math.radians(deg))


def leg(p, side, thigh, shin, foot, thigh_phi=0.0, shin_phi=0.0):
    p.aim["upperleg01." + side] = (d(thigh, thigh_phi), 0)
    p.aim["lowerleg01." + side] = (d(shin, shin_phi), 0)
    p.aim["foot." + side] = (d(foot), 0)


def arm(p, side, upper, fore, hand=None, upper_phi=0.0, fore_phi=0.0, hand_phi=0.0,
        twist_upper=0.0, twist_fore=0.0, bones=None):
    """Forearm rotation (pronation/supination) is split 30/70 between the
    proximal and distal forearm bones so the elbow does not candy-wrap."""
    p.aim["upperarm01." + side] = (d(upper, upper_phi), twist_upper)
    p.aim["lowerarm01." + side] = (d(fore, fore_phi), twist_fore * 0.3)
    if bones is not None and twist_fore:
        b = bones["lowerarm02." + side]
        p.curl["lowerarm02." + side] = (b["tail"] - b["head"], twist_fore * 0.7)
    elif twist_fore:
        p.aim["lowerarm01." + side] = (d(fore, fore_phi), twist_fore)
    if hand is not None:
        p.aim["wrist." + side] = (d(hand, hand_phi), 0)


def spine(p, lean, head=None, pelvis=0.0, yaw=0.0):
    """lean: degrees the trunk tilts forward from vertical; yaw turns the head
    towards the viewer (positive = towards the body's left)."""
    p.root_rot = X(pelvis)
    if yaw:
        p.rot["neck02"] = axis_angle([0, 1, 0], math.radians(yaw * 0.45))
        p.rot["head"] = axis_angle([0, 1, 0], math.radians(yaw * 0.55))
    for i, b in enumerate(("spine05", "spine04", "spine03", "spine02", "spine01")):
        p.aim[b] = (d(180 - lean), 0)
    p.aim["neck01"] = (d(180 - lean * 0.6), 0)
    p.aim["head"] = (d(180 - (lean * 0.25 if head is None else head)), 0)


def pistol_top():
    p = Pose()
    spine(p, 6, head=0)
    leg(p, NEAR, 2, -1, 62)
    leg(p, FAR, 42, 34, 86)
    arm(p, "R", 88, 90, 90, upper_phi=-6)
    arm(p, "L", 88, 90, 90, upper_phi=6)
    return p


def pistol_bottom():
    p = Pose()
    spine(p, 40, head=12, pelvis=8)
    leg(p, NEAR, 102, -40, 64)
    leg(p, FAR, 94, 96, 150)
    arm(p, "R", 92, 92, 92, upper_phi=-6)
    arm(p, "L", 92, 92, 92, upper_phi=6)
    return p
