"""Side-view and front-view athlete templates for programmatic exercise illustrations."""

from __future__ import annotations

import math
from dataclasses import dataclass, field

from figure import (chain, HAIR, LEG, LEG_FAR, SHOE, SHOE_BLUE, SKIN, SKIN_FAR, TANK, TANK_FAR, Body, Svg, add, blob,
                    limb, local, smooth_d, vec)


# ============================================================ side view (athlete faces +x)
@dataclass
class SidePose:
    """Absolute segment directions (0 down, 90 forward, 180 up)."""

    torso: float = 180  # hip -> shoulder
    head: float = 180
    near_thigh: float = 0
    near_shin: float = 0
    near_foot: float = 90  # heel -> toe
    far_thigh: float = 0
    far_shin: float = 0
    far_foot: float = 90
    near_upper: float = 0
    near_fore: float = 0
    far_upper: float = 0
    far_fore: float = 0
    hip: tuple = (600, 400)
    toes_tucked: tuple = ()  # "near"/"far": draw the foot standing on its toes behind a kneeling shin
    hand_items: dict = field(default_factory=dict)  # "near"/"far" -> callable(svg, hand_point)


class SideAthlete:
    def __init__(self, pose: SidePose, body: Body | None = None):
        self.p = pose
        self.b = body or Body()

    # ---- kinematics
    def leg(self, side):
        p, b = self.p, self.b
        th = p.near_thigh if side == "near" else p.far_thigh
        sh = p.near_shin if side == "near" else p.far_shin
        hip_off = (3, 0) if side == "near" else (-3, 0)
        hip = add(p.hip, hip_off)
        knee = add(hip, vec(th, b.s(b.thigh)))
        ankle = add(knee, vec(sh, b.s(b.shin)))
        return hip, knee, ankle

    def shoulder(self):
        return add(self.p.hip, vec(self.p.torso, self.b.s(self.b.torso * 0.92)))

    def arm(self, side):
        p, b = self.p, self.b
        sh = self.shoulder()
        sh = add(sh, vec(p.torso - 90, b.s(-6 if side == "near" else -10)))
        up = p.near_upper if side == "near" else p.far_upper
        fo = p.near_fore if side == "near" else p.far_fore
        elbow = add(sh, vec(up, b.s(b.upper_arm)))
        wrist = add(elbow, vec(fo, b.s(b.forearm)))
        hand = add(wrist, vec(fo, b.s(16)))
        return sh, elbow, wrist, hand

    @staticmethod
    def solve_hip_from_ankle(ankle, thigh_angle, shin_angle, body: Body):
        knee = add(ankle, vec(shin_angle + 180, body.s(body.shin)))
        return add(knee, vec(thigh_angle + 180, body.s(body.thigh)))

    # ---- drawing
    def draw(self, svg: Svg):
        self._arm(svg, "far")
        self._leg(svg, "far")
        self._torso(svg)
        self._leg(svg, "near")
        self._head(svg)
        self._arm(svg, "near")

    def _leg(self, svg, side):
        b = self.b
        hip, knee, ankle = self.leg(side)
        pal = LEG if side == "near" else LEG_FAR
        skin = SKIN if side == "near" else SKIN_FAR
        foot_a = self.p.near_foot if side == "near" else self.p.far_foot
        # shin (leggings end just above the ankle, as in the benchmark)
        cuff = add(knee, vec(self._ang(knee, ankle), b.s(b.shin * 0.86)))
        limb(svg, cuff, ankle, (b.s(12.5), b.s(11.5), b.s(10.5)), skin)
        bend = abs(((self._ang(hip, knee) - self._ang(knee, ankle)) + 180) % 360 - 180)
        shin_seg = (knee, cuff, (b.s(21), b.s(25), b.s(13), 0.3))
        thigh_seg = (hip, knee, (b.s(31), b.s(30), b.s(22), 0.3))
        if bend < 70:
            chain(svg, [shin_seg, thigh_seg], pal)
        else:  # a folded knee keeps the thigh contour visible over the calf
            limb(svg, *shin_seg, pal)
            limb(svg, *thigh_seg, pal)
        self._shoe(svg, ankle, foot_a, side, tucked=side in self.p.toes_tucked)

    @staticmethod
    def _ang(p0, p1):
        return math.degrees(math.atan2(p1[0] - p0[0], p1[1] - p0[1]))

    def _shoe(self, svg, ankle, foot_a, side, tucked=False):
        b = self.b
        s = b.s
        # shoe outline in a frame whose "forward" is the foot direction and "up" points to the ankle
        up_a = foot_a + 90
        o = add(ankle, vec(up_a, s(-14)))  # origin roughly at sole level under the ankle
        prof = [(-s(26), s(2)), (-s(27), s(26)), (-s(16), s(40)), (s(2), s(38)), (s(14), s(31)), (s(40), s(26)), (s(64), s(19)),
                (s(82), s(11)), (s(88), s(1)), (s(82), s(-7)), (s(20), s(-8)), (-s(20), s(-7))]
        pts = local(o, up_a, prof)
        blob(svg, pts, SHOE, add(o, vec(up_a, s(30))), o)
        sole = local(o, up_a, [(-s(26), s(0)), (s(86), s(0)), (s(88), s(0)), (s(82), s(-7)), (s(20), s(-8)), (-s(20), s(-7))])
        svg.add(f'<path d="{smooth_d(sole)}" fill="#e3e8f3" stroke="{SHOE[3]}" stroke-width="1.6"/>')
        stripe = local(o, up_a, [(-s(24), s(4)), (s(30), s(3)), (s(78), s(6))])
        svg.add(f'<path d="{smooth_d(stripe, close=False)}" fill="none" stroke="{SHOE_BLUE}" stroke-width="{s(3.2):.1f}" stroke-linecap="round"/>')
        swoosh = local(o, up_a, [(-s(6), s(16)), (s(20), s(10)), (s(48), s(18))])
        svg.add(f'<path d="{smooth_d(swoosh, close=False)}" fill="none" stroke="{SHOE_BLUE}" stroke-width="{s(3):.1f}" stroke-linecap="round"/>')
        lace = local(o, up_a, [(s(16), s(30)), (s(30), s(26)), (s(46), s(22))])
        svg.add(f'<path d="{smooth_d(lace, close=False)}" fill="none" stroke="#b8c2d6" stroke-width="2" stroke-linecap="round"/>')

    def _torso(self, svg):
        b = self.b
        s = b.s
        t = self.p.torso
        hip = self.p.hip
        L = b.torso
        # (forward, up) profile; up from hip joint to shoulder top
        back = [(-40, -6), (-42, 18), (-34, 48), (-27, 78), (-30, 112), (-34, 148), (-30, 176), (-18, 196)]
        front = [(12, 198), (26, 182), (36, 158), (40, 136), (33, 118), (26, 100), (28, 70), (33, 40), (34, 12), (24, -12), (-10, -20), (-30, -18)]
        prof = [(s(f), s(u * L / 190)) for f, u in back + front]
        pts = local(hip, t, prof)
        blob(svg, pts, TANK, add(hip, vec(t - 90, s(40))), add(hip, vec(t - 90, s(-40))))
        # leggings region (high waist), drawn over the lower torso
        low_back = [(-40, -6), (-42, 18), (-34, 48), (-29, 70)]
        low_front = [(28, 70), (33, 40), (34, 12), (24, -12), (-10, -20), (-30, -18)]
        lp = [(s(f), s(u * L / 190)) for f, u in low_back + [(-29, 72), (0, 74), (28, 72)] + low_front]
        blob(svg, local(hip, t, lp), LEG, add(hip, vec(t - 90, s(40))), add(hip, vec(t - 90, s(-40))))
        wb = local(hip, t, [(s(-29), s(66)), (s(0), s(67)), (s(28), s(66))])
        svg.add(f'<path d="{smooth_d(wb, close=False)}" fill="none" stroke="#3b5689" stroke-width="2"/>')
        # shoulder cap and arm opening (skin) on the near side
        sh = self.shoulder()
        svg.add(f'<ellipse cx="{sh[0]:.1f}" cy="{sh[1]:.1f}" rx="{s(17):.1f}" ry="{s(15):.1f}" fill="{SKIN[1]}" stroke="{SKIN[3]}" stroke-width="2"/>')
        strap = local(hip, t, [(s(14), s(L * 0.97)), (s(2), s(L * 0.86)), (s(-12), s(L * 0.97))])
        svg.add(f'<path d="{smooth_d(strap, close=False)}" fill="none" stroke="{TANK[2]}" stroke-width="{s(9):.1f}" stroke-linecap="round"/>')

    def _head(self, svg):
        b = self.b
        s = b.s
        t = self.p.torso
        neck0 = add(self.p.hip, vec(t, s(b.torso * 0.98)))
        neck0 = add(neck0, vec(t - 90, s(6)))
        h = self.p.head
        c = add(neck0, vec(h, s(b.neck + b.head_r * 0.9)))
        limb(svg, neck0, add(neck0, vec(h, s(b.neck + 12))), (s(15), s(14), s(14)), SKIN)
        head_side(svg, c, h, s)

    def _arm(self, svg, side):
        b = self.b
        s = b.s
        sh, el, wr, hand = self.arm(side)
        pal = SKIN if side == "near" else SKIN_FAR
        light = 1
        item = self.p.hand_items.get(side)
        if item:
            item(svg, hand, side)
        fa = self._ang(el, wr)
        chain(svg, [(sh, el, (s(19), s(15.5), s(11), 0.22)), (el, wr, (s(11), s(12.5), s(8.5), 0.3)),
                    (wr, add(wr, vec(fa, s(22))), (s(10), s(12.5), s(10), 0.5))], pal, light)
        for k in (-1, 0, 1):
            a = add(wr, vec(fa, s(10)))
            q = add(a, vec(fa + 90, s(k * 5.5)))
            e = add(q, vec(fa, s(14)))
            svg.add(f'<path d="M {q[0]:.1f} {q[1]:.1f} L {e[0]:.1f} {e[1]:.1f}" stroke="{pal[2]}" stroke-width="1.4" stroke-linecap="round" opacity="0.8"/>')


def head_side(svg: Svg, c, h, s):
    """Head in profile facing +x. h is the head direction (180 = upright)."""
    up = h
    # ponytail
    pony = local(c, up, [(s(-30), s(26)), (s(-56), s(14)), (s(-66), s(-22)), (s(-60), s(-62)), (s(-50), s(-80)),
                         (s(-44), s(-56)), (s(-46), s(-20)), (s(-36), s(6))])
    blob(svg, pony, HAIR, local(c, up, [(s(-40), s(20))])[0], local(c, up, [(s(-60), s(-60))])[0])
    tie = local(c, up, [(s(-40), s(14))])[0]
    svg.add(f'<circle cx="{tie[0]:.1f}" cy="{tie[1]:.1f}" r="{s(6):.1f}" fill="{HAIR[2]}"/>')
    face = local(c, up, [(s(-34), s(28)), (s(-38), s(-4)), (s(-26), s(-34)), (s(4), s(-50)), (s(24), s(-46)),
                         (s(34), s(-34)), (s(38), s(-24)), (s(41), s(-16)), (s(39), s(-12)), (s(42), s(-6)),
                         (s(48), s(2)), (s(42), s(10)), (s(42), s(24)), (s(36), s(40)), (s(10), s(52)), (s(-20), s(46))])
    blob(svg, face, SKIN, local(c, up, [(s(30), s(30))])[0], local(c, up, [(s(-20), s(-30))])[0])
    hair = local(c, up, [(s(-36), s(30)), (s(-40), s(-2)), (s(-30), s(-24)), (s(-14), s(-18)), (s(-6), s(6)),
                         (s(6), s(26)), (s(28), s(34)), (s(40), s(30)), (s(34), s(46)), (s(8), s(56)), (s(-22), s(50))])
    blob(svg, hair, HAIR, local(c, up, [(s(0), s(56))])[0], local(c, up, [(s(-30), s(-10))])[0])
    ear = local(c, up, [(s(-4), s(2))])[0]
    svg.add(f'<ellipse cx="{ear[0]:.1f}" cy="{ear[1]:.1f}" rx="{s(7):.1f}" ry="{s(10):.1f}" fill="{SKIN[2]}" stroke="{SKIN[3]}" stroke-width="1.5" transform="rotate({180-up:.1f} {ear[0]:.1f} {ear[1]:.1f})"/>')
    eye = local(c, up, [(s(29), s(10))])[0]
    svg.add(f'<ellipse cx="{eye[0]:.1f}" cy="{eye[1]:.1f}" rx="{s(3.4):.1f}" ry="{s(4.2):.1f}" fill="#3a2a22"/>')
    brow = local(c, up, [(s(22), s(20)), (s(30), s(22)), (s(37), s(19))])
    svg.add(f'<path d="{smooth_d(brow, close=False)}" fill="none" stroke="{HAIR[2]}" stroke-width="{s(2.6):.1f}" stroke-linecap="round"/>')
    mouth = local(c, up, [(s(33), s(-21)), (s(39), s(-20))])
    svg.add(f'<path d="{smooth_d(mouth, close=False)}" fill="none" stroke="#b5645a" stroke-width="{s(2.4):.1f}" stroke-linecap="round"/>')


# ============================================================ front view (athlete faces the viewer)
@dataclass
class FrontPose:
    centre_x: float = 600
    floor: float = 690
    # arm angles in the picture plane, per side: absolute directions where 0 is down and positive
    # values swing the hand away from the body (outwards). Forearm length factor shows
    # foreshortening when the forearm comes towards the viewer.
    upper: float = 6
    fore: float = 8
    fore_len: float = 1.0
    grip: str = "palm"  # what the viewer sees of the hand: "palm" or "back"
    thumb: str = "out"  # thumb points "out" (laterally) or "in" (medially)
    hand_items: object = None  # callable(svg, hand, side_sign, pose)


class FrontAthlete:
    def __init__(self, pose: FrontPose, body: Body | None = None):
        self.p = pose
        self.b = body or Body()

    def geometry(self):
        b, p = self.b, self.p
        s = b.s
        foot_y = p.floor - s(14)
        knee_y = foot_y - s(b.shin)
        hip_y = knee_y - s(b.thigh)
        shoulder_y = hip_y - s(b.torso * 0.9)
        return foot_y, knee_y, hip_y, shoulder_y

    def draw(self, svg: Svg):
        b, p = self.b, self.p
        s = b.s
        cx = p.centre_x
        foot_y, knee_y, hip_y, sh_y = self.geometry()
        def T(x, y):
            return (cx + s(x), hip_y - s(y))
        # tank top (its lower edge is tucked under the high-waisted leggings)
        prof = [(-50, 40), (-48, 80), (-52, 110), (-60, 140), (-66, 160), (-60, 172), (-22, 180),
                (-14, 190), (14, 190), (22, 180), (60, 172), (66, 160), (60, 140), (52, 110), (48, 80), (50, 40)]
        blob(svg, [T(x, y) for x, y in prof], TANK, T(-60, 100), T(60, 100))
        # legs
        legs = []
        for sg in (-1, 1):
            hip = (cx + sg * s(30), hip_y + s(10))
            knee = (cx + sg * s(27), knee_y)
            ankle = (cx + sg * s(25), foot_y)
            cuff = (ankle[0] + (knee[0] - ankle[0]) * 0.14, ankle[1] + (knee[1] - ankle[1]) * 0.14)
            limb(svg, cuff, ankle, (s(11), s(10.5), s(10)), SKIN, -sg)
            self._shoe(svg, ankle, sg)
            legs.append((sg, [(knee, cuff, (s(20), s(22), s(12), 0.3)), (hip, knee, (s(31), s(28), s(20), 0.25))]))
        for sg, segs in legs:  # one outline pass for both legs, then the fills: no seams at the hips
            for seg in segs:
                limb(svg, *seg, LEG, -sg, mode="outline")
        for sg, segs in legs:
            for seg in segs:
                limb(svg, *seg, LEG, -sg, mode="fill")
        # pelvis: filled over the tops of the thighs so no seam shows, outlined only at the sides
        low = [(-58, -14), (-60, 16), (-54, 40), (-49, 62), (0, 64), (49, 62), (54, 40), (60, 16), (58, -14), (0, -14)]
        g = svg.gradient(T(-60, 30), T(60, 30), [(0, LEG[0]), (0.5, LEG[1]), (1, LEG[2])])
        svg._gid += 1
        mid = f"m{svg._gid}"
        top, bot = T(0, -2), T(0, -16)
        svg.defs.append(f'<linearGradient id="{mid}g" gradientUnits="userSpaceOnUse" x1="0" y1="{top[1]:.1f}" x2="0" y2="{bot[1]:.1f}">'
                        f'<stop offset="0" stop-color="white"/><stop offset="1" stop-color="black"/></linearGradient>'
                        f'<mask id="{mid}"><rect width="{svg.w}" height="{svg.h}" fill="white" y="0"/>'
                        f'<rect x="0" y="{top[1]:.1f}" width="{svg.w}" height="{svg.h}" fill="url(#{mid}g)"/></mask>')
        svg.add(f'<path d="{smooth_d([T(x, y) for x, y in low])}" fill="{g}" mask="url(#{mid})"/>')
        for sg in (-1, 1):
            side = [T(sg * x, y) for x, y in [(49, 62), (54, 40), (60, 16), (58, -10)]]
            svg.add(f'<path d="{smooth_d(side, close=False)}" fill="none" stroke="{LEG[3]}" stroke-width="2.2"/>')
        svg.add(f'<path d="M {T(-49,62)[0]:.1f} {T(-49,62)[1]:.1f} Q {T(0,66)[0]:.1f} {T(0,66)[1]:.1f} {T(49,62)[0]:.1f} {T(49,62)[1]:.1f}" fill="none" stroke="{LEG[3]}" stroke-width="2.2"/>')
        svg.add(f'<path d="M {T(-49,56)[0]:.1f} {T(-49,56)[1]:.1f} Q {T(0,59)[0]:.1f} {T(0,59)[1]:.1f} {T(49,56)[0]:.1f} {T(49,56)[1]:.1f}" fill="none" stroke="#3b5689" stroke-width="2"/>')
        svg.add(f'<path d="M {T(0,30)[0]:.1f} {T(0,30)[1]:.1f} L {T(0,-60)[0]:.1f} {T(0,-60)[1]:.1f}" stroke="{LEG[3]}" stroke-width="1.6" opacity="0.6"/>')
        # neckline (skin) and straps
        neck = [T(-22, 182), T(-14, 160), T(0, 150), T(14, 160), T(22, 182), T(14, 192), T(-14, 192)]
        svg.add(f'<path d="{smooth_d(neck)}" fill="{SKIN[1]}" stroke="{SKIN[3]}" stroke-width="1.8"/>')
        for sg in (-1, 1):
            svg.add(f'<path d="M {T(sg*48,174)[0]:.1f} {T(sg*48,174)[1]:.1f} Q {T(sg*40,150)[0]:.1f} {T(sg*40,150)[1]:.1f} {T(sg*56,132)[0]:.1f} {T(sg*56,132)[1]:.1f}" fill="none" stroke="{TANK[2]}" stroke-width="2"/>')
        svg.add(f'<path d="M {T(-20,124)[0]:.1f} {T(-20,124)[1]:.1f} Q {T(0,116)[0]:.1f} {T(0,116)[1]:.1f} {T(20,124)[0]:.1f} {T(20,124)[1]:.1f}" fill="none" stroke="{TANK[2]}" stroke-width="1.6" opacity="0.7"/>')
        # neck and head
        limb(svg, T(0, 176), T(0, 214), (s(15), s(14), s(14)), SKIN)
        head_front(svg, T(0, 252), s)
        # arms
        for sg in (-1, 1):
            self._arm(svg, sg, T(sg * 62, 166))

    def _shoe(self, svg, ankle, sg):
        s = self.b.s
        x, y = ankle
        pts = [(x - s(15), y - s(8)), (x - s(21), y + s(10)), (x - s(24), y + s(26)), (x - s(20), y + s(34)), (x + sg * s(4), y + s(36)),
               (x + s(20), y + s(34)), (x + s(24), y + s(26)), (x + s(21), y + s(10)), (x + s(15), y - s(8))]
        blob(svg, pts, SHOE, (x, y - s(6)), (x, y + s(30)))
        svg.add(f'<path d="M {x-s(23):.1f} {y+s(28):.1f} Q {x:.1f} {y+s(37):.1f} {x+s(23):.1f} {y+s(28):.1f}" fill="none" stroke="{SHOE_BLUE}" stroke-width="{s(3.4):.1f}" stroke-linecap="round"/>')
        svg.add(f'<path d="M {x-s(7):.1f} {y+s(4):.1f} L {x+s(7):.1f} {y+s(4):.1f} M {x-s(7):.1f} {y+s(10):.1f} L {x+s(7):.1f} {y+s(10):.1f}" stroke="#b8c2d6" stroke-width="2" stroke-linecap="round"/>')

    def _arm(self, svg, sg, sh):
        b, p = self.b, self.p
        s = b.s
        up = sg * p.upper  # positive values point outwards on either side
        el = add(sh, vec(up, s(b.upper_arm)))
        fo = sg * p.fore
        wr = add(el, vec(fo, s(b.forearm * p.fore_len)))
        hand = add(wr, vec(fo, s(14)))
        chain(svg, [(sh, el, (s(19), s(15), s(11), 0.22)), (el, wr, (s(11), s(12), s(8.5), 0.3))], SKIN, -sg)
        if p.hand_items:
            p.hand_items(svg, hand, sg, p)
        hand_front(svg, hand, sg, p.grip, p.thumb, s, pointing=fo)


def hand_front(svg, c, sg, grip, thumb, s, pointing=0):
    """A fist around a horizontal handle seen from the front, with a clearly placed thumb."""
    x, y = c
    svg.add(f'<ellipse cx="{x:.1f}" cy="{y:.1f}" rx="{s(15):.1f}" ry="{s(17):.1f}" fill="{SKIN[1]}" stroke="{SKIN[3]}" stroke-width="2"/>')
    if grip == "palm":  # finger pads wrapped over the handle, facing the viewer
        for k in (-6, 0, 6):
            svg.add(f'<path d="M {x-s(9):.1f} {y+s(k):.1f} Q {x:.1f} {y+s(k+3):.1f} {x+s(9):.1f} {y+s(k):.1f}" fill="none" stroke="{SKIN[3]}" stroke-width="1.5"/>')
    else:  # back of the hand with knuckles
        svg.add(f'<path d="M {x-s(10):.1f} {y-s(8):.1f} q {s(5):.1f} {s(-4):.1f} {s(10):.1f} 0 q {s(5):.1f} {s(-4):.1f} {s(10):.1f} 0" fill="none" stroke="{SKIN[3]}" stroke-width="1.6"/>')
    tx = sg * (1 if thumb == "out" else -1)
    tip = (x + tx * s(24), y - s(10))
    svg.add(f'<path d="M {x+tx*s(6):.1f} {y-s(2):.1f} Q {x+tx*s(14):.1f} {y-s(12):.1f} {tip[0]:.1f} {tip[1]:.1f}" fill="none" stroke="{SKIN[3]}" stroke-width="{s(13):.1f}" stroke-linecap="round"/>')
    svg.add(f'<path d="M {x+tx*s(6):.1f} {y-s(2):.1f} Q {x+tx*s(14):.1f} {y-s(12):.1f} {tip[0]:.1f} {tip[1]:.1f}" fill="none" stroke="{SKIN[1]}" stroke-width="{s(9.5):.1f}" stroke-linecap="round"/>')


def head_front(svg: Svg, c, s):
    x, y = c
    # ponytail just visible behind the head
    svg.add(f'<path d="{smooth_d([(x+s(26),y-s(30)),(x+s(52),y-s(20)),(x+s(58),y+s(20)),(x+s(48),y+s(60)),(x+s(40),y+s(30)),(x+s(34),y-s(10))])}" fill="{HAIR[2]}" stroke="{HAIR[3]}" stroke-width="2"/>')
    hair_back = [(x - s(44), y + s(10)), (x - s(46), y - s(30)), (x - s(26), y - s(56)), (x, y - s(60)), (x + s(26), y - s(56)), (x + s(46), y - s(30)), (x + s(44), y + s(10)), (x + s(34), y + s(30)), (x - s(34), y + s(30))]
    blob(svg, hair_back, HAIR, (x, y - s(60)), (x, y + s(30)))
    for sg in (-1, 1):
        svg.add(f'<ellipse cx="{x+sg*s(38):.1f}" cy="{y+s(4):.1f}" rx="{s(6):.1f}" ry="{s(10):.1f}" fill="{SKIN[2]}" stroke="{SKIN[3]}" stroke-width="1.5"/>')
    face = [(x - s(36), y - s(14)), (x - s(36), y + s(14)), (x - s(28), y + s(36)), (x - s(12), y + s(50)), (x, y + s(53)),
            (x + s(12), y + s(50)), (x + s(28), y + s(36)), (x + s(36), y + s(14)), (x + s(36), y - s(14)), (x + s(26), y - s(36)), (x, y - s(42)), (x - s(26), y - s(36))]
    blob(svg, face, SKIN, (x - s(30), y - s(30)), (x + s(30), y + s(40)))
    fringe = [(x - s(38), y - s(6)), (x - s(34), y - s(34)), (x - s(10), y - s(52)), (x + s(18), y - s(50)), (x + s(38), y - s(30)), (x + s(38), y - s(6)), (x + s(26), y - s(26)), (x + s(4), y - s(34)), (x - s(20), y - s(30))]
    blob(svg, fringe, HAIR, (x, y - s(52)), (x, y - s(6)))
    for sg in (-1, 1):
        ex = x + sg * s(14)
        svg.add(f'<ellipse cx="{ex:.1f}" cy="{y+s(4):.1f}" rx="{s(4.2):.1f}" ry="{s(3.6):.1f}" fill="#3a2a22"/>')
        svg.add(f'<path d="M {ex-s(8):.1f} {y-s(7):.1f} Q {ex:.1f} {y-s(11):.1f} {ex+s(8):.1f} {y-s(7):.1f}" fill="none" stroke="{HAIR[2]}" stroke-width="{s(2.6):.1f}" stroke-linecap="round"/>')
    svg.add(f'<path d="M {x-s(1):.1f} {y+s(8):.1f} Q {x-s(4):.1f} {y+s(20):.1f} {x+s(2):.1f} {y+s(22):.1f}" fill="none" stroke="{SKIN[2]}" stroke-width="2" stroke-linecap="round"/>')
    svg.add(f'<path d="M {x-s(9):.1f} {y+s(32):.1f} Q {x:.1f} {y+s(37):.1f} {x+s(9):.1f} {y+s(32):.1f}" fill="none" stroke="#b5645a" stroke-width="{s(2.6):.1f}" stroke-linecap="round"/>')
