"""Unsupported pistol squat proof of concept built from existing original artwork (development only).

Hybrid of two existing guides, with no limb rotation:
- lower body (standing leg, raised free leg, shoes) from guide_pistol_squat, with the rack
  upright removed;
- upper body (blue tank, arms reaching forward) from guide_bodyweight_squat, standing and
  bottom positions, scaled and seated on the pistol figure's waistband.
"""
import sys
sys.path.insert(0, "scripts/exercise_art_assets")
from artlib import *  # noqa

OUT = sys.argv[1]
pis = load("pistol_squat")
bws = load("bodyweight_squat")
p_fg = figure_mask(pis)
b_fg = figure_mask(bws)

# ---- pistol lower bodies, rack removed (shoes in front of the rack are protected) ------
rack = np.zeros(pis.shape[:2], np.float32)
for poly in ([(450, 0), (512, 0), (512, 700), (450, 700)], [(350, 655), (595, 655), (595, 748), (350, 748)],
             [(1026, 0), (1088, 0), (1088, 700), (1026, 700)], [(945, 655), (1172, 655), (1172, 748), (945, 748)],
             [(450, 590), (545, 590), (545, 705), (450, 705)], [(1026, 590), (1115, 590), (1115, 705), (1026, 705)]):
    rack = np.maximum(rack, poly_mask(pis.shape, poly, 0))
shoes = np.maximum(
    poly_mask(pis.shape, [(400, 535), (420, 500), (427, 495), (457, 500), (475, 496), (497, 483), (505, 478),
                          (512, 476), (519, 490), (512, 522), (500, 535), (480, 552), (462, 565), (445, 577), (432, 578),
                          (420, 565), (405, 540)], 0.6),
    poly_mask(pis.shape, [(1020, 565), (1027, 552), (1045, 546), (1060, 538), (1078, 523), (1090, 512), (1107, 505), (1120, 517),
                          (1121, 545), (1092, 595), (1067, 625), (1050, 625), (1040, 612), (1025, 590),
                          (1020, 587)], 0.6))
lower = p_fg * (1 - rack * (1 - shoes))
# keep only what is below each waistband; drop the start-position hanging hand
keep1 = poly_mask(pis.shape, [(126, 296), (560, 296), (560, 800), (126, 800)], 0)
keep2 = poly_mask(pis.shape, [(640, 486), (683, 483), (800, 487), (1180, 487), (1180, 800), (640, 800)], 0)
lower = lower * np.clip(keep1 + keep2, 0, 1)
Hp = hsv(pis)
floor_zone = np.zeros(pis.shape[:2], bool); floor_zone[690:] = True
lower = lower * ~(floor_zone & (Hp[..., 0] > 95) & (Hp[..., 0] < 115) & (Hp[..., 2] > 175) & (Hp[..., 1] > 25))
n, lab, st, _ = cv2.connectedComponentsWithStats((lower > 0.5).astype(np.uint8), 8)
for i in range(1, n):
    if st[i, cv2.CC_STAT_AREA] < 600:
        lower[lab == i] = 0

# ---- bodyweight-squat upper bodies, hem seated on the waistband ------------------------
up1 = b_fg * poly_mask(bws.shape, [(150, 0), (650, 0), (650, 340), (150, 340)], 0.8)
up2 = b_fg * poly_mask(bws.shape, [(600, 0), (1200, 0), (1200, 440), (880, 440), (848, 488), (720, 460),
                                   (600, 460)], 0.8)


def seat(rgb, a, hem_src, hem_dst, angle, scale):
    M = cv2.getRotationMatrix2D(hem_src, angle, scale)
    M[:, 2] += np.array(hem_dst) - np.array(hem_src)
    return (cv2.warpAffine(rgb, M, (1200, 800), flags=cv2.INTER_CUBIC),
            cv2.warpAffine(a, M, (1200, 800), flags=cv2.INTER_LINEAR))


r1, a1 = seat(bws, up1, (318.0, 333.0), (194.0, 300.0), 0.0, 0.90)
r2, a2 = seat(bws, up2, (781.0, 466.0), (737.0, 490.0), 9.0, 0.90)

canvas = house_background()
canvas = floor_shadow(canvas, 222, 722, 80, 11)
canvas = floor_shadow(canvas, 826, 722, 80, 11)
canvas = over(canvas, pis, lower)
canvas = over(canvas, r1, a1)
canvas = over(canvas, r2, a2)
alpha = np.clip(np.maximum(lower, np.maximum(a1, a2)), 0, 1)
np.save(OUT + "/p_rgb.npy", canvas); np.save(OUT + "/p_alpha.npy", alpha)
save(canvas, OUT + "/p_check.png")
