"""Tall-kneeling dumbbell overhead press proof of concept from existing artwork (development only).

- upper body and both dumbbells: guide_dumbbell_shoulder_press (bench removed);
- hips and thighs: guide_dumbbell_curl top position (same outfit, same three-quarter view);
- knees, tucked shins and trainers: guide_cable_crunch start position, placed once per leg.
No limb is rotated; parts are scaled and joined at the tank hem and above the knee.
"""
import sys
sys.path.insert(0, "scripts/exercise_art_assets")
from artlib import *  # noqa

OUT = sys.argv[1]
press = load("dumbbell_shoulder_press")
curl = load("dumbbell_curl")
cc = load("cable_crunch")
W, Hh = 1200, 800
DROP = 96                                            # kneeling figure sits lower than the seated one


def hem(img, x0, x1, y0, y1):
    H = hsv(img[y0:y1, x0:x1])
    tank = (H[..., 0] > 95) & (H[..., 0] < 118) & (H[..., 1] > 70) & (H[..., 2] > 170)
    rows = np.where(tank.sum(1) > 20)[0]
    yb = y0 + rows.max()
    cols = np.where(tank[rows.max() - 3])[0]
    return (x0 + (cols.min() + cols.max()) / 2.0, float(yb)), cols.max() - cols.min()


def warp(img, a, M, size=(W, Hh)):
    return (cv2.warpAffine(img, M, size, flags=cv2.INTER_CUBIC),
            cv2.warpAffine(a, M, size, flags=cv2.INTER_LINEAR))


def M_place(src_pt, dst_pt, scale):
    M = cv2.getRotationMatrix2D(src_pt, 0, scale)
    M[:, 2] += np.array(dst_pt) - np.array(src_pt)
    return M


p_fg = figure_mask(press)


def clean(a, k=5):
    """Drop thin leftovers (bench edges, specks) but keep the figure's own soft edges."""
    b = (a > 0.5).astype(np.uint8)
    core = cv2.morphologyEx(b, cv2.MORPH_OPEN, np.ones((k, k), np.uint8))
    n, lab, st, _ = cv2.connectedComponentsWithStats(core, 8)
    big = np.zeros_like(core)
    for i in range(1, n):
        if st[i, cv2.CC_STAT_AREA] > 2500:
            big[lab == i] = 1
    return a * cv2.dilate(big, np.ones((k + 2, k + 2), np.uint8))

Hp = hsv(press)
dbs = np.zeros(press.shape[:2], np.float32)
for poly in ([(165, 230), (276, 230), (276, 285), (165, 285)], [(350, 230), (460, 230), (460, 290), (350, 290)],
             [(745, 75), (855, 75), (855, 135), (745, 135)], [(880, 85), (985, 85), (985, 140), (880, 140)]):
    dbs = np.maximum(dbs, poly_mask(press.shape, poly, 0))
# backrest region (geometric); inside it keep only figure classes in front of the bench
backrest = np.maximum(poly_mask(press.shape, [(212, 186), (282, 186), (292, 424), (218, 424)], 0),
                      poly_mask(press.shape, [(762, 214), (838, 214), (848, 470), (770, 470)], 0))
h_, s_, v_ = Hp[..., 0], Hp[..., 1], Hp[..., 2]
skin = (h_ < 25) & (s_ > 45) & (v_ > 110)
tank = (h_ > 95) & (h_ < 120) & (s_ > 60) & (v_ > 150)
hair = (h_ < 28) & (s_ > 60) & (v_ > 28)
front = skin | tank | hair | (dbs > 0.5)
front = cv2.medianBlur(front.astype(np.uint8), 5) > 0
bench = ((backrest > 0.5) & ~front).astype(np.float32)
bench = cv2.GaussianBlur(bench, (0, 0), 0.7)

# curl thighs (top-position figure: nothing in front of the hips)
c_box = (610, 14, 1188, 786)
c_fg = np.pad(figure_mask(curl[14:786, 610:1188]), ((14, 14), (610, 12)))
(cw_x, cw_y), cw_w = (888.0, 318.0), 135
thigh = c_fg * poly_mask(curl.shape, [(790, 300), (990, 300), (990, 552), (790, 552)], 0)
thigh = thigh * poly_mask(curl.shape, [(790, 300), (990, 300), (990, 538), (790, 552)], 2.0)

# crunch knee + shins + shoes
cc_fg = figure_mask(cc[:, :600])
cc_fg = np.pad(cc_fg, ((0, 0), (0, 600)))
shin = cc_fg * poly_mask(cc.shape, [(30, 600), (205, 600), (205, 630), (285, 640), (285, 682), (30, 682)], 2.0)
Hc = hsv(cc)
shin = shin * ~((Hc[..., 1] < 40) & (Hc[..., 2] < 120) & (np.mgrid[0:800, 0:1200][0] > 670))  # mat edge

canvas = house_background(W, Hh)
alpha_all = np.zeros((Hh, W), np.float32)
layers = []
for phase, (x0, x1, y0, y1) in enumerate([(230, 420, 330, 440), (790, 960, 330, 440)]):
    (hx, hy), hw = hem(press, x0, x1, y0, y1)
    top = (hx, hy + DROP)
    s = 0.70
    upper = p_fg * (1 - bench) * poly_mask(press.shape, [(x0 - 120, 0), (x1 + 120, 0), (x1 + 120, hy + 1),
                                                          (x0 - 120, hy + 1)], 0.8)
    upper = clean(upper)
    Mu = M_place((hx, hy), top, 1.0)
    # thighs: waistband slightly above the hem so the tank overlaps it
    Mt = M_place((cw_x, cw_y), (top[0], top[1] - 10), s)
    # knees: crunch knee front (262, 640) under each thigh's knee
    knees = []
    for kx in (930.0, 837.0):                                    # far leg first, then near leg
        kxy = (top[0] + (kx - cw_x) * s, top[1] - 10 + (545 - cw_y) * s)
        knees.append(M_place((250.0, 628.0), (kxy[0] + 14, kxy[1] - 4), 0.62))
    layers.append((Mu, Mt, knees, upper))

mat_y = None
for Mu, Mt, knees, upper in layers:
    k_imgs = [warp(cc, shin, Mk) for Mk in knees]
    t_img = warp(curl, thigh, Mt)
    u_img = warp(press, upper, Mu)
    # mat and shadow under the knees and toes
    ys = [cv2.transform(np.array([[[250.0, 678.0]]]), Mk)[0, 0] for Mk in knees]
    xs = [cv2.transform(np.array([[[45.0, 678.0]]]), Mk)[0, 0] for Mk in knees]
    my = max(p[1] for p in ys) - 2
    left, right = min(p[0] for p in xs) - 26, max(p[0] for p in ys) + 40
    canvas = floor_shadow(canvas, (left + right) / 2, my + 14, (right - left) * 0.62, 12, 0.18)
    mat = poly_mask((Hh, W), [(left + 10, my - 10), (right + 14, my - 10), (right, my + 12), (left - 4, my + 12)], 1.2)
    t = np.clip((np.mgrid[0:Hh, 0:W][0] - (my - 10)) / 22.0, 0, 1)[..., None]
    mat_rgb = np.array([0.36, 0.38, 0.43]) * (1 - t) + np.array([0.24, 0.26, 0.30]) * t
    canvas = over(canvas, np.broadcast_to(mat_rgb, canvas.shape).astype(np.float32), mat)
    for i, (r, a) in enumerate(k_imgs):
        if i == 0:
            r = r * 0.9                                           # far leg slightly in shadow
        canvas = over(canvas, r, a)
    canvas = over(canvas, *t_img)
    canvas = over(canvas, *u_img)
    alpha_all = np.maximum.reduce([alpha_all, t_img[1], u_img[1], mat] + [a for _, a in k_imgs])

np.save(OUT + "/k_rgb.npy", canvas); np.save(OUT + "/k_alpha.npy", alpha_all)
save(canvas, OUT + "/k_check.png")
