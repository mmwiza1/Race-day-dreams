"""Final 1200x800 layout of the three asset-based proof-of-concept images (development only)."""
import sys
sys.path.insert(0, "scripts/exercise_art_assets")
from artlib import *  # noqa

WORK, OUT = sys.argv[1], sys.argv[2]


def ld(n):
    return np.load(f"{WORK}/{n}_rgb.npy").astype(np.float32), np.load(f"{WORK}/{n}_alpha.npy").astype(np.float32)


def finish(img, name):
    path = f"{OUT}/{name}.webp"
    save(img, path, 84)
    import hashlib, os
    print(name, os.path.getsize(path), hashlib.sha256(open(path, "rb").read()).hexdigest())


# ---- pistol: figures already in place --------------------------------------------------
rgb, a = ld("p")
img = house_background()
img = floor_shadow(img, 222, 724, 84, 11)
img = floor_shadow(img, 826, 724, 84, 11)
img = over(img, rgb, a)
img = arrow(img, (560, 250), (650, 330), bend=-0.35)
finish(img, "guide_pistol_squat")

# ---- zottman: three phases -------------------------------------------------------------
curl = load("dumbbell_curl")
a1 = np.pad(figure_mask(curl[14:786, 14:592]), ((14, 14), (14, 608)))
a2 = np.pad(figure_mask(curl[14:786, 610:1188]), ((14, 14), (610, 12)))
z3, za = ld("z3")
s = 0.82
img = house_background()
feet = [(268, 745), (868, 745), (268, 745)]              # source foot centre of each phase
xs = [185, 560, 925]
for (rgbx, ax), (fx, fy), x in zip([(curl, a1), (curl, a2), (z3, za)], feet, xs):
    img = floor_shadow(img, x, 760, 92, 10)
    img = place(img, rgbx, ax, (fx, fy), (x, 762), s)
img = arrow(img, (305, 330), (395, 270), bend=-0.30)
img = arrow(img, (720, 300), (800, 370), bend=-0.30)
img = rotate_arrow(img, (668, 318), r=30)
finish(img, "guide_zottman_curl")

# ---- tall-kneeling press: scale the composite up a little ----------------------------
rgb, a = ld("k")
img = house_background()
img = place(img, rgb, a, (600, 690), (600, 735), 1.12)
img = arrow(img, (545, 380), (640, 300), bend=-0.30)
finish(img, "guide_tall_kneeling_overhead_press")
