"""Blender (bpy) scene builder for exercise illustrations.

Run with a Python that has the `bpy` wheel installed (development only):
    MH_DATA=... python scene3d.py OUT.png SCENE
"""
from __future__ import annotations

import math
import os
import sys

import bpy
import numpy as np
from mathutils import Matrix, Vector

sys.path.insert(0, os.path.dirname(__file__))
import mhbody as mh  # noqa: E402

SKIN = (0.93, 0.66, 0.49)
TANK = (0.52, 0.76, 0.96)
LEGGING = (0.12, 0.17, 0.33)
SHOE = (0.95, 0.96, 0.97)
SHOE_TRIM = (0.20, 0.45, 0.85)
HAIR = (0.42, 0.25, 0.13)
BG = (231 / 255, 246 / 255, 254 / 255)


def srgb_to_lin(c):
    return tuple(((x + 0.055) / 1.055) ** 2.4 if x > 0.04045 else x / 12.92 for x in c)


# ------------------------------------------------------------------ materials

def principled(name, color, rough=0.6, sss=0.0, sheen=0.0, coat=0.0):
    m = bpy.data.materials.new(name)
    m.use_nodes = True
    b = m.node_tree.nodes["Principled BSDF"]
    b.inputs["Base Color"].default_value = (*srgb_to_lin(color), 1)
    b.inputs["Roughness"].default_value = rough
    if sss:
        b.inputs["Subsurface Weight"].default_value = sss
        b.inputs["Subsurface Radius"].default_value = (1.0, 0.35, 0.2)
        b.inputs["Subsurface Scale"].default_value = 0.05
    if sheen:
        b.inputs["Sheen Weight"].default_value = sheen
    if coat:
        b.inputs["Coat Weight"].default_value = coat
    return m


def _ramp(nt, fac, stops, interp="LINEAR"):
    r = nt.nodes.new("ShaderNodeValToRGB")
    r.color_ramp.interpolation = interp
    els = r.color_ramp.elements
    for i, (pos, col) in enumerate(stops):
        e = els[i] if i < len(els) else els.new(pos)
        e.position = pos
        e.color = (*srgb_to_lin(col), 1) if len(col) == 3 else col
    nt.links.new(fac, r.inputs["Fac"])
    return r


def body_material():
    """Skin, tank, leggings and trainers on one mesh, split by smooth vertex
    fields so the garment edges stay crisp at any subdivision level."""
    m = bpy.data.materials.new("body")
    m.use_nodes = True
    nt = m.node_tree
    out = nt.nodes["Material Output"]
    nt.nodes.remove(nt.nodes["Principled BSDF"])

    def attr(name):
        a = nt.nodes.new("ShaderNodeAttribute")
        a.attribute_name = name
        return a.outputs["Fac"]

    def bsdf(color, rough, sss=0.0, sheen=0.0, coat=0.0):
        b = nt.nodes.new("ShaderNodeBsdfPrincipled")
        if isinstance(color, tuple):
            b.inputs["Base Color"].default_value = (*srgb_to_lin(color), 1)
        else:
            nt.links.new(color, b.inputs["Base Color"])
        b.inputs["Roughness"].default_value = rough
        if sss:
            b.inputs["Subsurface Weight"].default_value = sss
            b.inputs["Subsurface Radius"].default_value = (1.0, 0.4, 0.25)
            b.inputs["Subsurface Scale"].default_value = 0.06
        b.inputs["Sheen Weight"].default_value = sheen
        b.inputs["Coat Weight"].default_value = coat
        return b.outputs[0]

    def mix(fac, a, b):
        mx = nt.nodes.new("ShaderNodeMixShader")
        nt.links.new(fac, mx.inputs[0])
        nt.links.new(a, mx.inputs[1])
        nt.links.new(b, mx.inputs[2])
        return mx.outputs[0]

    def math(op, a, b=None):
        mn = nt.nodes.new("ShaderNodeMath")
        mn.operation = op
        for k, x in enumerate((a, b)):
            if x is None:
                continue
            if isinstance(x, (int, float)):
                mn.inputs[k].default_value = x
            else:
                nt.links.new(x, mn.inputs[k])
        return mn.outputs[0]

    paint = attr("paint_dark")   # scalp under the hair
    lips = attr("paint_lips")
    skin_col = _ramp(nt, lips, [(0.0, SKIN), (1.0, (0.78, 0.45, 0.42))]).outputs["Color"]
    mixc = nt.nodes.new("ShaderNodeMix")
    mixc.data_type = "RGBA"
    nt.links.new(paint, mixc.inputs["Factor"])
    nt.links.new(skin_col, mixc.inputs[6])
    mixc.inputs[7].default_value = (*srgb_to_lin((0.30, 0.18, 0.10)), 1)
    bu, bv = attr("brow_u"), attr("brow_v")
    half = math("SUBTRACT", 0.034, math("MULTIPLY", math("POWER", math("MAXIMUM", bu, 0.0), 1.5), 0.021))
    inside = math("SUBTRACT", half, math("ABSOLUTE", bv))
    edge = math("MINIMUM", math("MULTIPLY", inside, 120.0), 1.0)
    span = math("MULTIPLY", math("GREATER_THAN", bu, 0.0), math("LESS_THAN", bu, 1.0))
    brow_fac = math("MULTIPLY", math("MAXIMUM", edge, 0.0), math("MULTIPLY", span, 0.85))
    mixb = nt.nodes.new("ShaderNodeMix")
    mixb.data_type = "RGBA"
    nt.links.new(brow_fac, mixb.inputs["Factor"])
    nt.links.new(mixc.outputs[2], mixb.inputs[6])
    mixb.inputs[7].default_value = (*srgb_to_lin((0.25, 0.15, 0.09)), 1)
    skin = bsdf(mixb.outputs[2], 0.5, sss=0.2)
    # tank: binding stripe along every edge
    tank_col = _ramp(nt, attr("f_tank"), [(0.0, (0.30, 0.55, 0.85)), (0.06, (0.30, 0.55, 0.85)),
                                          (0.075, TANK), (1.0, TANK)], "CONSTANT").outputs["Color"]
    tank = bsdf(tank_col, 0.8, sheen=0.4)
    legs_col = _ramp(nt, attr("f_legs"), [(0.0, (0.09, 0.13, 0.27)), (0.30, (0.09, 0.13, 0.27)),
                                          (0.32, (0.07, 0.10, 0.22)), (0.34, LEGGING), (1.0, LEGGING)],
                     "CONSTANT").outputs["Color"]
    legs = bsdf(legs_col, 0.55, sheen=0.25)
    shoe_col = _ramp(nt, attr("f_shoe"), [(0.0, SHOE_TRIM), (0.06, SHOE_TRIM), (0.07, SHOE), (1.0, SHOE)],
                     "CONSTANT").outputs["Color"]
    su, sh_, sw = attr("shoe_u"), attr("shoe_h"), attr("shoe_w")

    def mixcol(fac, a, b):
        mx = nt.nodes.new("ShaderNodeMix")
        mx.data_type = "RGBA"
        nt.links.new(fac, mx.inputs["Factor"])
        if isinstance(a, tuple):
            mx.inputs[6].default_value = (*srgb_to_lin(a), 1)
        else:
            nt.links.new(a, mx.inputs[6])
        if isinstance(b, tuple):
            mx.inputs[7].default_value = (*srgb_to_lin(b), 1)
        else:
            nt.links.new(b, mx.inputs[7])
        return mx.outputs[2]

    def step(x, edge, soft=60.0):
        return math("MINIMUM", math("MAXIMUM", math("MULTIPLY", math("SUBTRACT", x, edge), soft), 0.0), 1.0)

    # midsole: lower 22 % of the trainer, with a thin grey line on top
    sole = math("SUBTRACT", 1.0, step(sh_, 0.20))
    sole_line = math("MULTIPLY", step(sh_, 0.20), math("SUBTRACT", 1.0, step(sh_, 0.24)))
    # side accent: a swept stripe rising towards the heel
    accent_c = math("ADD", 0.34, math("MULTIPLY", math("SUBTRACT", 1.0, su), 0.22))
    accent = math("MULTIPLY", math("SUBTRACT", 1.0, step(math("ABSOLUTE", math("SUBTRACT", sh_, accent_c)), 0.045)),
                  math("MULTIPLY", math("MULTIPLY", step(su, 0.18), math("SUBTRACT", 1.0, step(su, 0.70))),
                       step(sw, 0.30, 25.0)))
    # laces: across the instep, near the centre line
    lace_zone = math("MULTIPLY", math("MULTIPLY", step(su, 0.42), math("SUBTRACT", 1.0, step(su, 0.80))),
                     math("SUBTRACT", 1.0, step(sw, 0.20)))
    lace_wave = math("GREATER_THAN", math("SINE", math("MULTIPLY", su, 70.0)), 0.35)
    laces = math("MULTIPLY", math("MULTIPLY", lace_zone, lace_wave), step(sh_, 0.45))
    col = mixcol(accent, shoe_col, SHOE_TRIM)
    col = mixcol(laces, col, (0.80, 0.82, 0.86))
    col = mixcol(sole, col, (0.97, 0.97, 0.97))
    col = mixcol(sole_line, col, (0.62, 0.66, 0.72))
    shoe = bsdf(col, 0.55)

    def gate(name, soft=0.004):
        r = _ramp(nt, attr(name), [(0.0, (0, 0, 0, 1)), (soft, (1, 1, 1, 1))])
        return r.outputs["Color"]

    shader = mix(gate("f_tank"), skin, tank)
    shader = mix(gate("f_legs"), shader, legs)
    shader = mix(gate("f_shoe"), shader, shoe)
    nt.links.new(shader, out.inputs["Surface"])
    return m


def hair_material():
    m = principled("hair", HAIR, rough=0.45)
    nt = m.node_tree
    b = nt.nodes["Principled BSDF"]
    wave = nt.nodes.new("ShaderNodeTexWave")
    wave.wave_type = "BANDS"
    wave.bands_direction = "Z"
    wave.inputs["Scale"].default_value = 7.0
    wave.inputs["Distortion"].default_value = 3.0
    wave.inputs["Detail"].default_value = 6.0
    ramp = nt.nodes.new("ShaderNodeValToRGB")
    ramp.color_ramp.elements[0].color = (*srgb_to_lin([c * 0.6 for c in HAIR]), 1)
    ramp.color_ramp.elements[1].color = (*srgb_to_lin([min(1, c * 1.9) for c in HAIR]), 1)
    nt.links.new(wave.outputs["Fac"], ramp.inputs["Fac"])
    nt.links.new(ramp.outputs["Color"], b.inputs["Base Color"])
    return m


# ------------------------------------------------------------------ geometry

def make_mesh(name, verts, faces, mats=None, face_mat=None, smooth=True, subdiv=1):
    me = bpy.data.meshes.new(name)
    me.from_pydata([tuple(v) for v in verts], [], [tuple(f) for f in faces])
    me.update()
    ob = bpy.data.objects.new(name, me)
    bpy.context.collection.objects.link(ob)
    for m in mats or []:
        me.materials.append(m)
    if face_mat is not None:
        me.polygons.foreach_set("material_index", face_mat)
    me.polygons.foreach_set("use_smooth", [smooth] * len(me.polygons))
    if subdiv:
        mod = ob.modifiers.new("sub", "SUBSURF")
        mod.levels = subdiv
        mod.render_levels = subdiv
    return ob


def cylinder(name, a, b, r, mat, verts=32, cap_bevel=0.0):
    a, b = Vector(a), Vector(b)
    d = b - a
    bpy.ops.mesh.primitive_cylinder_add(vertices=verts, radius=r, depth=d.length, location=(a + b) / 2)
    ob = bpy.context.active_object
    ob.name = name
    ob.rotation_mode = "QUATERNION"
    ob.rotation_quaternion = Vector((0, 0, 1)).rotation_difference(d.normalized())
    ob.data.materials.append(mat)
    bpy.ops.object.shade_smooth()
    if cap_bevel:
        mod = ob.modifiers.new("bev", "BEVEL")
        mod.width = cap_bevel
        mod.segments = 3
        mod.harden_normals = True
    return ob


def dumbbell(name, centre, axis, mats, handle=1.15, head_r=0.36, head_len=0.42):
    """Hex-free round dumbbell: rubber heads + steel handle. axis = unit vector."""
    c = np.array(centre)
    ax = mh.unit(axis)
    half = handle / 2
    cylinder(name + "_h", c - ax * (half + 0.05), c + ax * (half + 0.05), 0.11, mats["steel"])
    for s in (-1, 1):
        p0 = c + ax * s * half
        p1 = c + ax * s * (half + head_len)
        cylinder(name + "_w%d" % s, p0, p1, head_r, mats["rubber"], cap_bevel=0.05)
        cylinder(name + "_c%d" % s, p0 - ax * s * 0.04, p0 + ax * s * 0.02, head_r * 0.72, mats["steel"])


# ------------------------------------------------------------------ athlete

class Athlete:
    def __init__(self, shape=None):
        self.rest, groups = mh.shaped_vertices(shape or mh.BodyShape())
        self.bones, self.weights = mh.load_skeleton(self.rest)
        self.faces = groups["body"]
        self._classify()

    def dominant(self):
        n = len(self.rest)
        best = np.zeros(n)
        name = np.array([""] * n, dtype=object)
        for b, pairs in self.weights.items():
            a = np.array(pairs)
            idx = a[:, 0].astype(int)
            w = a[:, 1]
            upd = w > best[idx]
            best[idx[upd]] = w[upd]
            name[idx[upd]] = b
        return name

    def _classify(self):
        v = self.rest
        B = self.bones
        dom = self.dom = self.dominant()
        waist_y = B["spine04"]["head"][1] - 0.15 if "spine04" in B else 2.9
        ankle_y = B["foot.L"]["head"][1] + 0.55
        neck_y = B["neck01"]["head"][1]
        arm_bones = ("upperarm", "lowerarm", "wrist", "finger", "metacarpal")
        mats = []
        for f in self.faces:
            c = v[f].mean(axis=0)
            d = [dom[i] for i in f]
            is_arm = sum(any(k in x for k in arm_bones) for x in d) >= 2
            is_head = sum(any(k in x for k in ("head", "neck", "jaw", "eye", "oris", "oculi", "levator",
                                                    "orbic", "temporalis", "risorius", "tongue", "special"))
                          for x in d) >= 2
            ax = abs(c[0])
            if is_arm or is_head:
                mats.append(0)
            elif c[1] < ankle_y:
                mats.append(3)  # shoe
            elif c[1] < waist_y:
                mats.append(2)  # leggings
            else:
                # tank: racer-back cut, scooped neckline at the front, narrow straps
                front = c[2] > 0.2
                neckline = neck_y - (0.95 if front else 0.55) + 0.55 * min(ax, 1.3) ** 2 * (1 if front else 0.0)
                strap_x = 1.05 + (0.0 if front else -0.35)
                top_ok = c[1] < neckline or (ax < strap_x and ax > strap_x - 0.45 and c[1] < neck_y - 0.15)
                armhole = ax > 1.55 and c[1] > B["spine01"]["head"][1] - 0.25
                mats.append(1 if (top_ok and not armhole) else 0)
        self.face_mat = [0] * len(self.faces)
        self.garment_fields()

    def garment_fields(self):
        """Continuous per-vertex fields; the shader thresholds them at 0 so
        garment edges are smooth curves instead of polygon staircases."""
        v = self.rest
        B = self.bones
        n = len(v)
        wsum = {}
        for b, pairs in self.weights.items():
            a = np.array(pairs)
            idx = a[:, 0].astype(int)
            for key, keys in (("arm", ("upperarm", "lowerarm", "wrist", "finger", "metacarpal")),
                              ("head", ("head", "neck", "jaw", "eye", "oris", "oculi", "levator", "orbic",
                                        "temporalis", "risorius", "tongue", "special")),
                              ("foot", ("foot", "toe"))):
                if b.startswith(keys):
                    wsum.setdefault(key, np.zeros(n))
                    np.add.at(wsum[key], idx, a[:, 1])
        x, y, z = np.abs(v[:, 0]), v[:, 1], v[:, 2]
        neck_y = B["neck01"]["head"][1]
        waist_y = B["spine04"]["head"][1] - 0.05
        ankle_y = B["foot.L"]["head"][1] + 0.62
        sh = np.abs(B["upperarm01.L"]["head"])
        front = np.clip((z - 0.05) * 3, 0, 1)
        neckline = (neck_y - 0.55 - 0.55 * front) + 0.42 * front * np.minimum(x, 1.2) ** 2
        neck_term = neckline - y
        # racer-back straps: narrow band rising over the trapezius
        strap = 0.24 - np.abs(x - (0.80 - 0.28 * (1 - front)))
        neck_term = np.maximum(neck_term, np.minimum(strap, neck_y - 0.12 - y))
        arm_term = 0.22 - wsum.get("arm", 0)
        hole = np.sqrt((x - sh[0] - 0.1) ** 2 * 1.4 + (y - (sh[1] - 0.25)) ** 2 * 0.55) - 0.78
        self.f_tank = np.minimum.reduce([neck_term, arm_term * 3, hole, 0.6 - wsum.get("head", 0)])
        not_limb = 0.25 - wsum.get("arm", 0) - wsum.get("head", 0)
        self.f_legs = np.minimum(waist_y - y, not_limb)
        self.f_waistband = (waist_y - y)  # band = 0..0.35 below the edge
        self.f_shoe = np.minimum(ankle_y - y, not_limb)
        # trainer coordinates in the rest pose: length along the foot, height
        # above the sole and lateral offset from the foot's centre line
        fh = B["foot.L"]["head"]
        ft = B["foot.L"]["tail"]
        ground = v[:, 1].min()
        self.shoe_h = (y - ground) / max(1e-6, (ankle_y - ground))
        heel_z = v[(y < ground + 0.3) & (x > 0.5), 2].min()
        toe_z = v[(y < ground + 0.6) & (x > 0.5), 2].max()
        self.shoe_u = (z - heel_z) / (toe_z - heel_z)
        self.shoe_w = (x - abs(fh[0])) * np.sign(v[:, 0]) * np.sign(fh[0])
        self.f_foot = wsum.get("foot", np.zeros(n))
        # face paint: brows, upper lash line, lips
        dark = np.zeros(n)
        for side in ("L", "R"):
            e = B["eye." + side]["head"]
            dx = (v[:, 0] - e[0]) * np.sign(e[0])  # + towards the temple
            # brow: arched band above the orbit, thicker medially, tapered laterally
            arch = e[1] + 0.36 + 0.06 * np.cos(np.clip(dx / 0.42, -1.5, 1.5)) - 0.08 * np.clip(dx / 0.4, 0, 1) ** 2
            band = 0.055 * (1 - 0.6 * np.clip(dx / 0.42, 0, 1))
            brow = (np.abs(y - arch) < band) & (dx > -0.30) & (dx < 0.46) & (z > e[2] + 0.05)
            dark = np.maximum(dark, brow * 0.85)
            # upper lid lash line
            r = np.sqrt((v[:, 0] - e[0]) ** 2 + (y - e[1]) ** 2)
            lash = (r > 0.10) & (r < 0.19) & (y > e[1] + 0.01) & (z > e[2] + 0.08) & (np.abs(dx) < 0.22)
            dark = np.maximum(dark, lash * 0.95)
        self.paint_dark = np.clip((hairline_field(self, v) + 0.02) / 0.06, 0, 1) * (wsum.get("head", 0) > 0.5)
        # smooth coordinates for the brows; the shader does the thin thresholding
        bu = np.full(n, -5.0)
        bv = np.full(n, 5.0)
        for side in ("L", "R"):
            e = B["eye." + side]["head"]
            mine = (np.sign(v[:, 0]) == np.sign(e[0])) & (z > e[2] - 0.05)
            dx = (v[:, 0] - e[0]) * np.sign(e[0])
            t = (dx + 0.24) / 0.66
            tc = np.clip(t, 0, 1)
            arch = e[1] + 0.30 + 0.085 * np.sin(tc * np.pi * 0.85) - 0.03 * tc
            bu[mine] = t[mine]
            bv[mine] = (v[mine, 1] - arch[mine])
        self.brow_u, self.brow_v = bu, bv
        mouth = B["jaw"]["head"] if "jaw" in B else B["head"]["head"]
        oris = np.zeros(n)
        for b, pairs in self.weights.items():
            if b.startswith("oris"):
                a = np.array(pairs)
                np.add.at(oris, a[:, 0].astype(int), a[:, 1])
        self.paint_lips = np.clip((oris - 0.55) * 4, 0, 1) * (z > mouth[2])

    def posed(self, pose):
        R, P = mh.pose_skeleton(self.bones, pose)
        self.R, self.P = R, P
        return mh.skin(self.rest, self.bones, self.weights, R, P)

    def joint(self, name, at="head"):
        return mh.joint(self.bones, self.R, self.P, name, at)


def build_athlete(ath, pose, mats, origin=(0, 0, 0), floor=None):
    vp = ath.posed(pose)
    if floor is not None:
        origin = np.array(origin, dtype=float)
        origin[1] += floor - vp[np.unique(np.array([i for f in ath.faces for i in f])), 1].min()
        ath.P = {k: p + origin for k, p in ath.P.items()}
        vp = vp + origin
        origin = np.zeros(3)
    used = np.unique(np.array([i for f in ath.faces for i in f]))
    remap = -np.ones(len(vp), dtype=int)
    remap[used] = np.arange(len(used))
    faces = [[int(remap[i]) for i in f] for f in ath.faces]
    if np.any(origin):
        ath.P = {k: p + np.array(origin) for k, p in ath.P.items()}
        vp = vp + np.array(origin)
        origin = np.zeros(3)
    verts = vp[used]
    ob = make_mesh("athlete", verts, faces, [mats["body"]], subdiv=2)
    for side in ("L", "R"):
        trainer(ath, side, mats, origin)
    fields = dict(f_tank=ath.f_tank, f_legs=ath.f_legs, f_shoe=ath.f_shoe,
                  paint_dark=ath.paint_dark, paint_lips=ath.paint_lips,
                  brow_u=ath.brow_u, brow_v=ath.brow_v,
                  shoe_u=ath.shoe_u, shoe_h=ath.shoe_h, shoe_w=np.abs(ath.shoe_w))
    for name, vals in fields.items():
        at = ob.data.attributes.new(name, "FLOAT", "POINT")
        at.data.foreach_set("value", [float(x) for x in vals[used]])
    return ob, vp


# ------------------------------------------------------------------ scene

def reset():
    bpy.ops.wm.read_factory_settings(use_empty=True)


def materials():
    return dict(
        skin=principled("skin", SKIN, rough=0.55, sss=0.15),
        tank=principled("tank", TANK, rough=0.75, sheen=0.3),
        leggings=principled("leggings", LEGGING, rough=0.6, sheen=0.2),
        shoe=principled("shoe", SHOE, rough=0.7),
        hair=hair_material(),
        steel=principled("steel", (0.55, 0.57, 0.6), rough=0.3),
        rubber=principled("rubber", (0.12, 0.13, 0.15), rough=0.7),
        pad=principled("pad", (0.35, 0.37, 0.40), rough=0.8),
        tie=principled("tie", (0.10, 0.18, 0.40), rough=0.5),
        body=body_material(),
        hair_base=principled("hair_base", (0.20, 0.11, 0.06), rough=0.7),
        hair_strands=hair_bsdf_material(),
        brow=principled("brow", (0.16, 0.09, 0.05), rough=0.6),
    )


def setup_render(out, width=1200, height=800, samples=64, ortho_scale=24.0,
                 cam_loc=(40, 0.5, 0), cam_target=(0, 0.5, 0), lines=True):
    sc = bpy.context.scene
    if lines:
        # fine, soft contour like the painted benchmark (silhouettes + creases)
        sc.render.use_freestyle = True
        sc.render.line_thickness_mode = "ABSOLUTE"
        sc.render.line_thickness = 1.1 * width / 1200
        fs = bpy.context.view_layer.freestyle_settings
        fs.crease_angle = math.radians(120)
        ls = fs.linesets[0] if len(fs.linesets) else fs.linesets.new("lines")
        ls.select_silhouette = True
        ls.select_border = True
        ls.select_crease = False
        if ls.linestyle is None:
            ls.linestyle = bpy.data.linestyles.new("contour")
        ls.linestyle.color = (0.16, 0.12, 0.14)
        ls.linestyle.alpha = 0.55
        ls.linestyle.thickness = 1.0
    sc.render.engine = "CYCLES"
    sc.cycles.device = "CPU"
    sc.cycles.samples = samples
    sc.cycles.use_denoising = True
    sc.render.resolution_x = width
    sc.render.resolution_y = height
    sc.render.film_transparent = True
    sc.view_settings.view_transform = "Standard"
    sc.render.filepath = out
    cam_data = bpy.data.cameras.new("cam")
    cam_data.type = "ORTHO"
    cam_data.ortho_scale = ortho_scale
    cam = bpy.data.objects.new("cam", cam_data)
    sc.collection.objects.link(cam)
    cam.location = cam_loc
    cam.rotation_euler = look_at(cam_loc, cam_target).to_euler()
    sc.camera = cam
    world = bpy.data.worlds.new("w")
    sc.world = world
    world.use_nodes = True
    world.node_tree.nodes["Background"].inputs["Color"].default_value = (*srgb_to_lin(BG), 1)
    world.node_tree.nodes["Background"].inputs["Strength"].default_value = 0.9


def look_at(loc, target, up=(0, 1, 0)):
    f = (Vector(target) - Vector(loc)).normalized()
    x = f.cross(Vector(up)).normalized()
    y = x.cross(f)
    return Matrix((x, y, -f)).transposed()


def light(name, loc, target, energy, size=8.0, color=(1, 1, 1)):
    ld = bpy.data.lights.new(name, "AREA")
    ld.energy = energy
    ld.size = size
    ld.color = color
    ob = bpy.data.objects.new(name, ld)
    bpy.context.scene.collection.objects.link(ob)
    ob.location = loc
    ob.rotation_euler = look_at(loc, target).to_euler()
    return ob


def shadow_catcher(y):
    bpy.ops.mesh.primitive_plane_add(size=80, location=(0, y, 0))
    pl = bpy.context.active_object
    pl.rotation_euler = (math.radians(-90), 0, 0)
    pl.is_shadow_catcher = True
    return pl


def render():
    bpy.ops.render.render(write_still=True)


# ------------------------------------------------------------------ head details

def vertex_normals(verts, faces):
    n = np.zeros_like(verts)
    for f in faces:
        p = verts[f]
        fn = np.cross(p[1] - p[0], p[2] - p[0])
        if len(f) == 4:
            fn += np.cross(p[2] - p[0], p[3] - p[0])
        n[f] += fn
    ln = np.linalg.norm(n, axis=1)
    ln[ln == 0] = 1
    return n / ln[:, None]


def load_obj_uv(path):
    v, vt, faces, fuv = [], [], [], []
    for line in open(path):
        if line.startswith("v "):
            v.append([float(x) for x in line.split()[1:4]])
        elif line.startswith("vt "):
            vt.append([float(x) for x in line.split()[1:3]])
        elif line.startswith("f "):
            toks = [t.split("/") for t in line.split()[1:]]
            faces.append([int(t[0]) - 1 for t in toks])
            fuv.append([int(t[1]) - 1 for t in toks] if len(toks[0]) > 1 and toks[0][1] else None)
    return np.array(v), np.array(vt), faces, fuv


def eye_material():
    m = bpy.data.materials.new("eye")
    m.use_nodes = True
    nt = m.node_tree
    b = nt.nodes["Principled BSDF"]
    tex = nt.nodes.new("ShaderNodeTexImage")
    tex.image = bpy.data.images.load(os.path.join(mh.DATA, "eyes", "materials", "brown_eye.png"))
    nt.links.new(tex.outputs["Color"], b.inputs["Base Color"])
    b.inputs["Roughness"].default_value = 0.15
    b.inputs["Coat Weight"].default_value = 0.6
    return m


def add_eyes(ath, mat):
    """MakeHuman CC0 high-poly eyes, moved with the shaped head and the head bone."""
    base, _ = mh.load_obj(os.path.join(mh.DATA, "3dobjs", "base.obj"))
    v, vt, faces, fuv = load_obj_uv(os.path.join(mh.DATA, "eyes", "high-poly", "high-poly.obj"))
    out = v.copy()
    for side, sl in (("L", v[:, 0] > 0), ("R", v[:, 0] <= 0)):
        c = v[sl].mean(axis=0)
        name = "eye." + side
        # shaped-minus-base offset of the eye joint centre
        j = ath.bones[name]["head"]
        side_x = np.sign(c[0])
        if np.sign(j[0]) != side_x:
            name = "eye." + ("R" if side == "L" else "L")
            j = ath.bones[name]["head"]
        out[sl] = (v[sl] - c) * 0.96 + j
        ath.eye_radius = float((v[sl][:, 0].max() - v[sl][:, 0].min()) / 2 * 0.96)
        out[sl] = (out[sl] - ath.bones["head"]["head"]) @ ath.R["head"].T + ath.P["head"]
    me = bpy.data.meshes.new("eyes")
    me.from_pydata([tuple(p) for p in out], [], [tuple(f) for f in faces])
    uv = me.uv_layers.new(name="UV")
    k = 0
    for f, fu in zip(faces, fuv):
        for i in range(len(f)):
            if fu:
                uv.data[k].uv = vt[fu[i]]
            k += 1
    me.materials.append(mat)
    me.polygons.foreach_set("use_smooth", [True] * len(me.polygons))
    ob = bpy.data.objects.new("eyes", me)
    bpy.context.collection.objects.link(ob)
    return ob


def head_frame(ath):
    """Return (origin, R) of the posed head bone and rest-space helpers."""
    return ath.P["head"], ath.R["head"], ath.bones["head"]["head"]


def add_hair(ath, posed, mats, pony_len=3.6, gravity=(0, -1, 0)):
    rest = ath.rest
    faces = ath.faces
    dom = ath.dom
    eye_y = ath.bones["eye.L"]["head"][1]
    head_c = ath.bones["head"]["head"]
    field = hairline_field(ath, rest)
    sel = [f for f in faces if max(field[i] for i in f) > -0.05
           and all(dom[i] == "head" or dom[i].startswith(("temporalis", "levator06", "oculi02", "neck03"))
                   for i in f)]
    used = np.unique(np.array([i for f in sel for i in f]))
    remap = {int(i): k for k, i in enumerate(used)}
    nrm = vertex_normals(posed, sel)
    verts = posed[used] + nrm[used] * 0.004
    shell_faces = [[remap[int(i)] for i in f] for f in sel]
    shell = None
    keep = field[used]
    # ponytail: tied at the back of the crown, falls with gravity
    O, R, h0 = head_frame(ath)
    anchor_rest = np.array([0.0, eye_y + 0.95, head_c[2] - 1.05])
    back_rest = np.array([0.0, 0.0, -1.0])
    anchor = O + R @ (anchor_rest - h0)
    back = mh.unit(R @ back_rest)
    g = mh.unit(gravity)
    pts, radii = [], []
    n = 14
    for i in range(n):
        t = i / (n - 1)
        p = anchor + back * (0.55 * math.sin(min(1, t * 2.2) * math.pi / 2)) + g * (pony_len * t ** 1.15)
        pts.append(p)
        radii.append(0.30 * (1 - t) ** 0.6 * (0.85 + 0.6 * math.sin(math.pi * min(1, t * 1.6))) + 0.03)
    tube("ponytail_core", pts, [r * 0.55 for r in radii], mats["hair_base"])
    tube("tie", [anchor - back * 0.02, anchor + back * 0.14], [0.2, 0.2], mats["tie"])
    add_brows_lashes(ath, posed, mats["brow"])
    add_hair_strands(ath, verts, shell_faces, mats["hair_strands"], anchor + back * 0.15, keep=keep,
                     pony=dict(pts=[anchor + back * 0.15] + pts[1:], radii=radii))
    return shell


def tube(name, pts, radii, mat, ring=20):
    verts, faces = [], []
    pts = [np.array(p) for p in pts]
    up = np.array([0.0, 0.0, 1.0])
    for i, p in enumerate(pts):
        t = mh.unit(pts[min(i + 1, len(pts) - 1)] - pts[max(i - 1, 0)])
        a = np.cross(t, up)
        if np.linalg.norm(a) < 1e-3:
            a = np.cross(t, [1, 0, 0])
        a = mh.unit(a)
        b = np.cross(t, a)
        for k in range(ring):
            ang = 2 * math.pi * k / ring
            verts.append(p + radii[i] * (math.cos(ang) * a + math.sin(ang) * b))
    for i in range(len(pts) - 1):
        for k in range(ring):
            faces.append([i * ring + k, i * ring + (k + 1) % ring, (i + 1) * ring + (k + 1) % ring, (i + 1) * ring + k])
    verts.append(pts[0])
    verts.append(pts[-1])
    s0, s1 = len(verts) - 2, len(verts) - 1
    for k in range(ring):
        faces.append([s0, (k + 1) % ring, k])
        faces.append([s1, (len(pts) - 1) * ring + k, (len(pts) - 1) * ring + (k + 1) % ring])
    return make_mesh(name, verts, faces, [mat], subdiv=1)


def hair_bsdf_material():
    m = bpy.data.materials.new("hair_strands")
    m.use_nodes = True
    nt = m.node_tree
    nt.nodes.remove(nt.nodes["Principled BSDF"])
    h = nt.nodes.new("ShaderNodeBsdfHairPrincipled")
    h.parametrization = "MELANIN"
    h.inputs["Melanin"].default_value = 0.62
    h.inputs["Melanin Redness"].default_value = 0.55
    h.inputs["Roughness"].default_value = 0.32
    h.inputs["Radial Roughness"].default_value = 0.4
    h.inputs["Random Color"].default_value = 0.15
    h.inputs["Random Roughness"].default_value = 0.2
    nt.links.new(h.outputs[0], nt.nodes["Material Output"].inputs["Surface"])
    return m


def _surface_radius(dirs, radii, q, sharp=400.0):
    out = np.empty(len(q))
    for i in range(0, len(q), 2000):
        dots = q[i:i + 2000] @ dirs.T
        w = np.exp((dots - dots.max(axis=1, keepdims=True)) * sharp)
        out[i:i + 2000] = (w * radii[None, :]).sum(axis=1) / w.sum(axis=1)
    return out


def hairline_field(ath, rest):
    """> 0 on the scalp. A smooth curve: forehead, temples, sideburns, over the
    ears and down to the nape (offsets relative to the eye centre height)."""
    eye_y = ath.bones["eye.L"]["head"][1]
    z = rest[:, 2]
    zs = [-0.6, -0.2, 0.10, 0.25, 0.55, 0.70, 0.95, 1.15, 2.0]
    hs = [-1.00, -0.95, -0.40, 0.18, 0.18, -0.02, 0.55, 0.80, 0.80]
    return rest[:, 1] - (eye_y + np.interp(z, zs, hs))


def add_hair_strands(ath, shell_verts, shell_faces, mat, anchor, pony, keep=None, rng_seed=7,
                     count=22000, scalp_pts=12, pony_pts=16, lift=0.10):
    """Groom: scalp roots -> over the skull surface -> tie -> ponytail."""
    rng = np.random.default_rng(rng_seed)
    sv = np.asarray(shell_verts)
    tri = []
    for f in shell_faces:
        tri.append((f[0], f[1], f[2]))
        if len(f) == 4:
            tri.append((f[0], f[2], f[3]))
    tri = np.array(tri)
    a, b, c = sv[tri[:, 0]], sv[tri[:, 1]], sv[tri[:, 2]]
    area = np.linalg.norm(np.cross(b - a, c - a), axis=1)
    pick = rng.choice(len(tri), size=count, p=area / area.sum())
    u, v = rng.random(count), rng.random(count)
    flip = u + v > 1
    u[flip], v[flip] = 1 - u[flip], 1 - v[flip]
    roots = a[pick] + (b[pick] - a[pick]) * u[:, None] + (c[pick] - a[pick]) * v[:, None]
    if keep is not None:
        k = np.asarray(keep)
        kv = k[tri[pick, 0]] + (k[tri[pick, 1]] - k[tri[pick, 0]]) * u + (k[tri[pick, 2]] - k[tri[pick, 0]]) * v
        ok = kv > rng.random(count) * 0.05  # slightly feathered hairline
        roots = roots[ok]
        count = len(roots)
    centre = sv.mean(axis=0) - (anchor - sv.mean(axis=0)) * 0.05
    centre = centre - np.array([0, 0.35, 0])
    dirs = sv - centre
    radii = np.linalg.norm(dirs, axis=1)
    dirs /= radii[:, None]
    A = np.asarray(anchor)
    a_dir = mh.unit(A - centre)
    a_r = np.linalg.norm(A - centre)
    paths = []
    r0 = np.linalg.norm(roots - centre, axis=1)
    d0 = (roots - centre) / r0[:, None]
    for k in range(scalp_pts):
        t = k / (scalp_pts - 1)
        # slerp root direction -> anchor direction
        dot = np.clip(d0 @ a_dir, -1, 1)
        om = np.arccos(dot)[:, None]
        so = np.sin(om)
        so[so < 1e-5] = 1e-5
        dirk = (np.sin((1 - t) * om) * d0 + np.sin(t * om) * a_dir) / so
        surf = _surface_radius(dirs, radii, dirk)
        r = np.maximum((1 - t) * r0 + t * a_r, surf + 0.005 + lift * math.sin(math.pi * min(1.0, t * 1.4)))
        paths.append(centre + dirk * r[:, None])
    pony = [np.asarray(p) for p in pony["pts"]], pony["radii"]
    cps, crad = pony
    # each strand keeps a random offset inside the ponytail cross-section
    ang = rng.random(count) * 2 * math.pi
    rad = np.sqrt(rng.random(count))
    length = 0.7 + 0.3 * rng.random(count)
    up = np.array([0.0, 0.0, 1.0])
    for k in range(1, pony_pts):
        t = k / (pony_pts - 1)
        tt = t * length
        idx = tt * (len(cps) - 1)
        i0 = np.minimum(idx.astype(int), len(cps) - 2)
        fr = (idx - i0)[:, None]
        P0 = np.array(cps)[i0]
        P1 = np.array(cps)[i0 + 1]
        cen = P0 * (1 - fr) + P1 * fr
        tan = P1 - P0
        tan /= np.linalg.norm(tan, axis=1)[:, None]
        e1 = np.cross(tan, up)
        e1 /= np.linalg.norm(e1, axis=1)[:, None]
        e2 = np.cross(tan, e1)
        rr = np.interp(tt, np.linspace(0, 1, len(crad)), crad) * rad
        wav = 0.04 * np.sin(tt * 9 + ang * 3)
        off = (np.cos(ang) * (rr + wav))[:, None] * e1 + (np.sin(ang) * (rr + wav))[:, None] * e2
        paths.append(cen + off)
    P = np.stack(paths, axis=1)  # (count, pts, 3)
    npts = P.shape[1]
    crv = bpy.data.hair_curves.new("hair")
    crv.add_curves([npts] * count)
    crv.position_data.foreach_set("vector", P.reshape(-1).astype(np.float32))
    rad_attr = crv.attributes.get("radius") or crv.attributes.new("radius", "FLOAT", "POINT")
    taper = np.concatenate([np.full(scalp_pts, 0.010), np.linspace(0.010, 0.004, npts - scalp_pts)])
    rad_attr.data.foreach_set("value", np.tile(taper, count).astype(np.float32))
    crv.materials.append(mat)
    ob = bpy.data.objects.new("hair_strands", crv)
    bpy.context.collection.objects.link(ob)
    return ob


def boundary_loops(faces):
    from collections import Counter
    cnt = Counter()
    for f in faces:
        for i in range(len(f)):
            e = tuple(sorted((f[i], f[(i + 1) % len(f)])))
            cnt[e] += 1
    return [e for e, c in cnt.items() if c == 1]


def add_brows_lashes(ath, posed, mat, seed=3):
    """Upper lashes as short strands on an arc in front of each eye; they move
    with the head bone. (Brows are painted in the body shader.)"""
    rng = np.random.default_rng(seed)
    rest = ath.rest
    edges = boundary_loops(ath.faces)
    O, R, h0 = ath.P["head"], ath.R["head"], ath.bones["head"]["head"]
    fwd = mh.unit(R @ np.array([0, 0, 1.0]))
    upv = mh.unit(R @ np.array([0, 1.0, 0]))
    curves, radii = [], []
    for side in ("L", "R"):
        e = ath.bones["eye." + side]["head"]
        sx = np.sign(e[0])
        re = getattr(ath, "eye_radius", 0.12)
        ec = O + R @ (e - h0)
        latv = mh.unit(R @ np.array([sx, 0, 0]))
        for k in range(70):
            a = math.radians(15 + 150 * rng.random())
            root = ec + fwd * re * 0.80 + latv * re * 0.95 * math.cos(a) + upv * re * (0.30 + 0.30 * math.sin(a))
            outer = max(0.0, math.cos(a))
            d0 = mh.unit(fwd * 0.8 + upv * 0.45 + latv * 0.35 * outer)
            L = 0.05 + 0.035 * outer + 0.01 * rng.random()
            pts = [root + d0 * L * q / 3 + upv * (L * 0.3) * (q / 3) ** 2 for q in range(4)]
            curves.append(pts)
            radii.append([0.004, 0.0035, 0.0025, 0.001])
    npts = 4
    P = np.array([c + [c[-1]] * (npts - len(c)) for c in curves])
    Rr = np.array([r + [r[-1]] * (npts - len(r)) for r in radii])
    crv = bpy.data.hair_curves.new("brows")
    crv.add_curves([npts] * len(P))
    crv.position_data.foreach_set("vector", P.reshape(-1).astype(np.float32))
    ra = crv.attributes.get("radius") or crv.attributes.new("radius", "FLOAT", "POINT")
    ra.data.foreach_set("value", Rr.reshape(-1).astype(np.float32))
    crv.materials.append(mat)
    ob = bpy.data.objects.new("brows", crv)
    bpy.context.collection.objects.link(ob)
    return ob


def trainer(ath, side, mats, origin=(0, 0, 0), sections=28, ring=28):
    """Parametric trainer built around the rest-pose foot: rounded cross
    sections that follow the foot's own width and height, a flat sole, and
    skinning to the foot and toe bones so the shoe bends at the ball."""
    rest, B = ath.rest, ath.bones
    sx = 1 if side == "L" else -1
    foot_b, toe_b = "foot." + side, "toe3-1." + side
    ankle_y = B[foot_b]["head"][1]
    dom = ath.dom
    sel = np.array([i for i in range(len(rest)) if (dom[i].startswith(("foot", "toe")) and dom[i].endswith(side))
                    and rest[i][1] < ankle_y + 0.25])
    V = rest[sel]
    ground = V[:, 1].min()
    z0, z1 = V[:, 2].min() - 0.10, V[:, 2].max() + 0.16
    zb = B[toe_b]["head"][2]
    verts, attrs = [], []
    for k in range(sections + 1):
        t = k / sections
        z = z0 + (z1 - z0) * t
        slab = V[np.abs(V[:, 2] - z) < 0.18]
        if len(slab) < 3:
            slab = V[np.argsort(np.abs(V[:, 2] - z))[:12]]
        xc = slab[:, 0].mean()
        hw = (slab[:, 0].max() - slab[:, 0].min()) / 2 + 0.10
        top = slab[:, 1].max() + 0.06
        if t < 0.35:   # heel counter rises to the ankle
            top = max(top, ankle_y - 0.05 + 0.15 * (0.35 - t))
        # rounded toe and heel
        end = min(t, 1 - t)
        shrink = math.sqrt(max(0.0, min(1.0, end / 0.09))) if end < 0.09 else 1.0
        hw *= 0.55 + 0.45 * shrink
        bot = ground - 0.02 + (0.10 * (1 - shrink) if t > 0.5 else 0.03 * (1 - shrink))
        h = (top - bot) * (0.6 + 0.4 * shrink)
        yc = bot + h / 2
        for r in range(ring):
            a = 2 * math.pi * r / ring
            c, s_ = math.cos(a), math.sin(a)
            # superellipse: flatter sole, rounder upper
            e = 2.6 if s_ < 0 else 2.0
            px = xc + hw * np.sign(c) * abs(c) ** (2 / e)
            py = yc + h / 2 * np.sign(s_) * abs(s_) ** (2 / e)
            verts.append([px, py, z])
            attrs.append((t, (py - ground) / max(1e-6, ankle_y + 0.3 - ground), abs(px - xc) / hw))
    faces = []
    for k in range(sections):
        for r in range(ring):
            faces.append([k * ring + r, k * ring + (r + 1) % ring, (k + 1) * ring + (r + 1) % ring, (k + 1) * ring + r])
    verts.append([V[:, 0].mean(), (ground + ankle_y) / 2, z0])
    verts.append([V[:, 0].mean(), ground + 0.25, z1])
    attrs += [(0.0, 0.5, 0.0), (1.0, 0.2, 0.0)]
    c0, c1 = len(verts) - 2, len(verts) - 1
    for r in range(ring):
        faces.append([c0, (r + 1) % ring, r])
        faces.append([c1, sections * ring + r, sections * ring + (r + 1) % ring])
    verts = np.array(verts)
    # skin: blend foot and toe transforms around the ball of the foot
    w = np.clip((verts[:, 2] - (zb - 0.25)) / 0.5, 0, 1)
    def xf(b, p):
        return (p - B[b]["head"]) @ ath.R[b].T + ath.P[b]
    posed = xf(foot_b, verts) * (1 - w)[:, None] + xf(toe_b, verts) * w[:, None]
    ob = make_mesh("trainer_" + side, posed, faces, [mats["body"]], subdiv=2)
    at = np.array(attrs)
    n = len(posed)
    for name, vals in dict(f_tank=np.full(n, -1.0), f_legs=np.full(n, -1.0), f_shoe=np.full(n, 1.0),
                           paint_dark=np.zeros(n), paint_lips=np.zeros(n), brow_u=np.full(n, -5.0),
                           brow_v=np.full(n, 5.0), shoe_u=at[:, 0], shoe_h=at[:, 1], shoe_w=at[:, 2]).items():
        a_ = ob.data.attributes.new(name, "FLOAT", "POINT")
        a_.data.foreach_set("value", [float(x) for x in vals])
    return ob
