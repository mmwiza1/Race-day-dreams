"""Exercise scenes. Each scene returns SVG text for one 1200x800 guide image."""

from __future__ import annotations

from athlete import FrontAthlete, FrontPose, SideAthlete, SidePose
from figure import Body, Svg, arrow, background, dumbbell_end, dumbbell_side, floor_shadow, kneeling_pad

FLOOR = 690


def _side(svg, pose, body=None):
    SideAthlete(pose, body).draw(svg)


def pistol_squat() -> str:
    svg = Svg()
    background(svg)
    b = Body()
    # Panel 1: standing tall on the near (working) leg, free leg slightly forward, arms forward.
    ankle1 = (320, FLOOR - 22)
    hip1 = SideAthlete.solve_hip_from_ankle(ankle1, 2, -1, b)
    floor_shadow(svg, 330, FLOOR, 95)
    _side(svg, SidePose(torso=178, head=180, hip=hip1, near_thigh=2, near_shin=-1, near_foot=90,
                        far_thigh=34, far_shin=26, far_foot=104,
                        near_upper=78, near_fore=86, far_upper=74, far_fore=84), b)
    # Panel 2: full depth on the working leg, heel down, knee over the toes, free leg straight
    # in front off the floor, trunk inclined forward and arms reaching forward for balance.
    ankle2 = (860, FLOOR - 22)
    hip2 = SideAthlete.solve_hip_from_ankle(ankle2, 96, -33, b)
    floor_shadow(svg, 900, FLOOR, 150)
    _side(svg, SidePose(torso=136, head=158, hip=hip2, near_thigh=96, near_shin=-33, near_foot=90,
                        far_thigh=84, far_shin=86, far_foot=150,
                        near_upper=88, near_fore=92, far_upper=84, far_fore=90), b)
    arrow(svg, (560, 250), (640, 360), bend=-40)
    return svg.render()


def _front_dumbbell(svg, hand, sg, pose):
    dumbbell_side(svg, hand, axis_deg=90, handle=30, head_w=20, head_h=44)


def zottman_curl() -> str:
    svg = Svg()
    background(svg)
    b = Body(scale=0.88)
    floor = 712
    panels = [
        # Start: arms long at the sides, palms forward (thumbs out).
        FrontPose(centre_x=200, floor=floor, upper=7, fore=9, grip="palm", thumb="out", hand_items=_front_dumbbell),
        # Top of the curl with palms up: the viewer sees the backs of the hands, thumbs still out.
        FrontPose(centre_x=600, floor=floor, upper=5, fore=168, fore_len=0.78, grip="back", thumb="out", hand_items=_front_dumbbell),
        # Turned at the top to palms down: palms face the viewer, thumbs now point inwards,
        # ready for the slow lowering.
        FrontPose(centre_x=1000, floor=floor, upper=5, fore=168, fore_len=0.78, grip="palm", thumb="in", hand_items=_front_dumbbell),
    ]
    for p in panels:
        floor_shadow(svg, p.centre_x, floor, 70)
        FrontAthlete(p, b).draw(svg)
    arrow(svg, (330, 470), (420, 380), bend=-35, width=8)
    arrow(svg, (735, 300), (845, 300), bend=-45, width=8)
    # slow lowering cue beside the final panel
    x = 1150
    svg.add(f'<path d="M {x} 270 L {x} 440" stroke="#2e92e7" stroke-width="7" stroke-linecap="round" stroke-dasharray="4 16"/>')
    svg.add(f'<path d="M {x-17} 430 L {x} 462 L {x+17} 430 Z" fill="#2e92e7" stroke="#2e92e7" stroke-width="3" stroke-linejoin="round"/>')
    return svg.render()


def _end_on(svg, hand, side):
    dumbbell_end(svg, (hand[0] + (4 if side == "near" else -6), hand[1] - (0 if side == "near" else 4)), r=25)


def tall_kneeling_overhead_press() -> str:
    svg = Svg()
    background(svg)
    b = Body()
    floor = 712

    def kneel(cx, upper, fore):
        knee = (cx, floor - 22 - 21)
        kneeling_pad(svg, cx - 100, cx + 40, floor)
        floor_shadow(svg, cx - 60, floor, 150)
        hip = (knee[0], knee[1] - b.thigh)
        _side(svg, SidePose(torso=180, head=180, hip=hip, near_thigh=0, near_shin=-101, near_foot=22,
                            far_thigh=0, far_shin=-101, far_foot=22,
                            near_upper=upper[0], near_fore=fore[0], far_upper=upper[1], far_fore=fore[1],
                            hand_items={"near": _end_on, "far": _end_on}), b)

    # Start: kneeling tall on both knees, hips extended, dumbbells at the shoulders.
    kneel(370, (24, 18), (176, 174))
    # Finish: both arms locked overhead, ribs down, hips still extended (no backward lean).
    kneel(930, (179, 177), (180, 179))
    arrow(svg, (590, 380), (680, 290), bend=40)
    return svg.render()


SCENES = {
    "pistol_squat": pistol_squat,
    "zottman_curl": zottman_curl,
    "tall_kneeling_overhead_press": tall_kneeling_overhead_press,
}
