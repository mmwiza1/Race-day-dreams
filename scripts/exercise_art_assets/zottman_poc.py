"""Zottman curl proof of concept built from existing original artwork (development only).

Phase 1 and 2 reuse guide_dumbbell_curl unchanged. Phase 3 (lowering with an overhand grip)
is a composite: the start-position figure with the forearms removed below the elbow, plus
overhand forearm/fist/dumbbell segments cut from guide_front_raise.
"""
import sys
sys.path.insert(0, "scripts/exercise_art_assets")
from artlib import *  # noqa

OUT = sys.argv[1]
src = load("dumbbell_curl")
P1 = (14, 14, 592, 786)
P2 = (610, 14, 1188, 786)


def crop(a, box):
    x0, y0, x1, y1 = box
    return a[y0:y1, x0:x1]


def navy(img):
    H = hsv(img)
    return (H[..., 0] > 100) & (H[..., 0] < 130) & (H[..., 2] < 150) & (H[..., 1] > 70)


# ---- remove the hanging forearms below the elbow; restore the hips/legs from phase 2 ----
# Phase 2 (top of the curl) has the same stance with nothing in front of the hips, so its
# legging pixels replace the area the hanging forearms and dumbbells covered in phase 1.
leg_src = src[470:780, 760:1040]
res = cv2.matchTemplate((src[400:800, 100:500] * 255).astype(np.uint8),
                        (leg_src * 255).astype(np.uint8), cv2.TM_CCOEFF_NORMED)
_, score, _, (mx, my) = cv2.minMaxLoc(res)
dx, dy = 100 + mx - 760, 400 + my - 470            # phase-2 -> phase-1 offset
print("leg alignment", dx, dy, round(score, 3))
M = np.float32([[1, 0, dx], [0, 1, dy]])
p2_alpha = np.pad(figure_mask(crop(src, P2)), ((P2[1], 800 - P2[3]), (P2[0], 1200 - P2[2])))
p2_rgb_s = cv2.warpAffine(src, M, (1200, 800))
p2_a_s = cv2.warpAffine(p2_alpha, M, (1200, 800))
hips = poly_mask(src.shape, [(140, 318), (460, 318), (460, 800), (140, 800)], 3)   # below the tank hem
alpha1 = np.pad(figure_mask(crop(src, P1)), ((P1[1], 800 - P1[3]), (P1[0], 1200 - P1[2])))
base = over(src, p2_rgb_s, hips)
alpha = alpha1 * (1 - hips) + p2_a_s * hips
# remove what is left of the hanging forearms just above the hem line
cut = np.maximum(poly_mask(src.shape, [(195, 296), (244, 296), (244, 322), (195, 322)], 0),
                 poly_mask(src.shape, [(358, 296), (404, 296), (404, 322), (358, 322)], 0))
tank = ~((hsv(src)[..., 0] > 95) & (hsv(src)[..., 0] < 125) & (hsv(src)[..., 1] > 60))
alpha = alpha * (1 - cut * tank)
alpha = cv2.GaussianBlur(alpha, (0, 0), 0.6)

# ---- overhand forearm + fist + dumbbell from guide_front_raise (top position) ----------
fr = load("front_raise")
cx, cy, r = 846, 153, 15                              # rounded elbow end of the segment
arc = [(cx + r * np.cos(t), cy + r * np.sin(t)) for t in np.linspace(np.pi / 2, 3 * np.pi / 2, 16)]
seg = [(cx, cy - r), (878, 136), (878, 131), (974, 132), (974, 176), (945, 174), (920, 170), (878, 174), (860, 168), (cx, cy + r)]
seg = [(cx, cy + r)] + arc + seg[:-1]
seg_a = poly_mask(fr.shape, seg, 1.0) * np.pad(figure_mask(fr[:, 600:]), ((0, 0), (600, 0)))
box = (826, 124, 984, 184)
f_rgb, f_a = crop(fr, box).copy(), crop(seg_a, box).copy()
# small exposure match of the skin to the curl figure's forearm
ref = src[260:300, 205:235].reshape(-1, 3).mean(0)
own = fr[142:162, 850:872].reshape(-1, 3).mean(0)
skin = (hsv(f_rgb)[..., 1] > 35) & (hsv(f_rgb)[..., 2] > 100) & (hsv(f_rgb)[..., 0] < 30)
f_rgb[skin] = np.clip(f_rgb[skin] + (ref - own) * 0.8, 0, 1)

fig = base.copy()


def put(x_elbow, y_elbow, scale):
    global fig, alpha
    rgb = cv2.resize(f_rgb, None, fx=scale, fy=scale, interpolation=cv2.INTER_AREA)
    a = cv2.resize(f_a, None, fx=scale, fy=scale, interpolation=cv2.INTER_LINEAR)
    ex, ey = int(x_elbow - (cx - r - box[0]) * scale), int(y_elbow - (cy - box[1]) * scale)
    h, w = a.shape
    canvas, la = np.zeros_like(fig), np.zeros_like(alpha)
    canvas[ey:ey + h, ex:ex + w], la[ey:ey + h, ex:ex + w] = rgb, a
    fig = over(fig, canvas, la)
    alpha = np.maximum(alpha, la)


put(372, 300, 1.05)   # far arm (figure's left), drawn first
put(196, 304, 1.12)    # near arm in front
np.save(OUT + "/z3_rgb.npy", fig); np.save(OUT + "/z3_alpha.npy", alpha)
save(np.concatenate([crop(fig, (100, 150, 560, 500)), crop(overlay(fig, alpha), (100, 150, 560, 500))], 1),
     OUT + "/z3_check.png")
