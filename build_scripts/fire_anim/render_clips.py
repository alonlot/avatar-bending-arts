"""Box-model contact sheets for playerAnimator clips (the player's 6 cuboids, flat shaded).

    python3 build_scripts/fire_anim/render_clips.py OUT.png clip_a clip_b ...   [--step 0.1] [--yaw 35]

Each clip is one row of frames sampled every --step seconds (the last frame is the clip's end),
seen from a camera --yaw degrees round from the front (0 = facing the player, 90 = the player's
left side). This is NOT the game's renderer; it re-implements the rig math the clip loader uses
(see build_scripts/fire_anim/rig.py and FireFistsAnimation's javadoc), so it shows the pose the
JSON asks for, at a glance, before a client run. Head keys are drawn as an offset on a level look.
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from rig import CLIP_DIR  # noqa: E402


# ---------------------------------------------------------------- easing (playerAnimator Ease)
def _bounce_out(x):
    n1, d1 = 7.5625, 2.75
    if x < 1 / d1:
        return n1 * x * x
    if x < 2 / d1:
        x -= 1.5 / d1
        return n1 * x * x + 0.75
    if x < 2.5 / d1:
        x -= 2.25 / d1
        return n1 * x * x + 0.9375
    x -= 2.625 / d1
    return n1 * x * x + 0.984375


def _in(f):
    return {
        "Sine": lambda x: 1 - math.cos(x * math.pi / 2),
        "Quad": lambda x: x * x,
        "Cubic": lambda x: x ** 3,
        "Quart": lambda x: x ** 4,
        "Quint": lambda x: x ** 5,
        "Expo": lambda x: 0 if x == 0 else 2 ** (10 * x - 10),
        "Circ": lambda x: 1 - math.sqrt(max(0.0, 1 - x * x)),
        "Back": lambda x: 2.70158 * x ** 3 - 1.70158 * x * x,
        "Elastic": lambda x: 0 if x in (0, 1) else -(2 ** (10 * x - 10)) * math.sin((x * 10 - 10.75) * (2 * math.pi / 3)),
        "Bounce": lambda x: 1 - _bounce_out(1 - x),
    }[f]


def ease(name, x):
    if not name or name == "linear":
        return x
    if name == "step":
        return 0.0
    body = name[4:] if name.lower().startswith("ease") else name
    for d in ("InOut", "In", "Out"):
        if body.startswith(d):
            f = _in(body[len(d):])
            if d == "In":
                return f(x)
            if d == "Out":
                return 1 - f(1 - x)
            return f(2 * x) / 2 if x < 0.5 else 1 - f(2 - 2 * x) / 2
    return x


# ---------------------------------------------------------------- clip sampling
class Track:
    def __init__(self, raw):
        self.keys = sorted(((float(t), np.array(k["vector"], float), k.get("easing")) for t, k in raw.items()),
                           key=lambda k: k[0])

    def at(self, t):
        ks = self.keys
        if t <= ks[0][0]:
            return ks[0][1]
        for (t0, v0, e0), (t1, v1, _) in zip(ks, ks[1:]):
            if t <= t1:
                return v0 + (v1 - v0) * ease(e0, (t - t0) / (t1 - t0))
        return ks[-1][1]


def load(name):
    with open(os.path.join(CLIP_DIR, name + ".json")) as f:
        a = json.load(f)["animations"][name]
    tracks = {(b, c): Track(raw) for b, chans in a["bones"].items() for c, raw in chans.items()}
    return a["animation_length"], tracks


def sample(tracks, bone, ch, t):
    tr = tracks.get((bone, ch))
    return np.zeros(3) if tr is None else tr.at(t)


# ---------------------------------------------------------------- model
def rot_zyx(deg):
    x, y, z = np.radians(deg)
    cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
    rx = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    ry = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    rz = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return rz @ ry @ rx


# name, default pivot (model px, +y down), box origin, size, colour
PARTS = [
    ("head", (0, 0, 0), (-4, -8, -4), (8, 8, 8), (226, 182, 140)),
    ("torso", (0, 0, 0), (-4, 0, -2), (8, 12, 4), (170, 40, 30)),
    ("right_arm", (-5, 2, 0), (-3, -2, -2), (4, 12, 4), (190, 60, 40)),
    ("left_arm", (5, 2, 0), (-1, -2, -2), (4, 12, 4), (190, 60, 40)),
    ("right_leg", (-1.9, 12, 0), (-2, 0, -2), (4, 12, 4), (60, 45, 40)),
    ("left_leg", (1.9, 12, 0), (-2, 0, -2), (4, 12, 4), (75, 55, 45)),
]
FACES = [(0, 1, 3, 2), (4, 6, 7, 5), (0, 4, 5, 1), (2, 3, 7, 6), (0, 2, 6, 4), (1, 5, 7, 3)]


def polys_at(tracks, t):
    """Faces in entity space (blocks, +y up, front = -z) as (points[4x3], colour, normal)."""
    out = []
    for name, pivot, origin, size, colour in PARTS:
        rot = sample(tracks, name, "rotation", t)
        pos = sample(tracks, name, "position", t)
        pv = np.array(pivot, float) + np.array([pos[0], -pos[1], pos[2]])
        corners = np.array([[origin[0] + dx * size[0], origin[1] + dy * size[1], origin[2] + dz * size[2]]
                            for dx in (0, 1) for dy in (0, 1) for dz in (0, 1)], float)
        world = (rot_zyx(rot) @ corners.T).T + pv
        # model px (+y down) -> entity blocks (+y up, x mirrored)
        ent = np.column_stack([-world[:, 0], 1.501 - world[:, 1] / 16 * 16 / 16, world[:, 2]])
        ent[:, 1] = 1.501 - world[:, 1] / 16.0
        ent[:, 0] = -world[:, 0] / 16.0
        ent[:, 2] = world[:, 2] / 16.0
        for f in FACES:
            out.append((ent[list(f)], colour))
    # whole-body bone: translate(x, y + 0.7, z), rotate Z, Y, X, translate(0, -0.7, 0); JSON X,Y negated
    bpos = sample(tracks, "body", "position", t)
    brot = sample(tracks, "body", "rotation", t)
    r = rot_zyx(np.array([-brot[0], -brot[1], brot[2]]))
    off = np.array([-bpos[0] / 16.0, bpos[1] / 16.0 + 0.7, bpos[2] / 16.0])
    res = []
    for pts, colour in out:
        p = (r @ (pts - np.array([0, 0.7, 0])).T).T + off
        res.append((p, colour))
    return res


def draw_frame(img, tracks, t, cx, cy, scale, yaw_deg):
    a = math.radians(yaw_deg)
    fwd = np.array([math.sin(a), 0.0, math.cos(a)])
    right = np.array([-math.cos(a), 0.0, math.sin(a)])
    up = np.array([0.0, 1.0, 0.0])
    light = np.array([0.4, 0.8, -0.45])
    light /= np.linalg.norm(light)
    d = ImageDraw.Draw(img)
    # ground line and shadow cross
    d.line([(cx - 1.1 * scale, cy), (cx + 1.1 * scale, cy)], fill=(150, 150, 150), width=1)
    faces = []
    for pts, colour in polys_at(tracks, t):
        n = np.cross(pts[1] - pts[0], pts[2] - pts[0])
        nn = np.linalg.norm(n)
        if nn < 1e-12:
            continue
        n /= nn
        centre = pts.mean(axis=0)
        # camera at -fwd * inf looking +fwd: a face is visible when its normal points at the camera
        if np.dot(n, fwd) > 0:
            n = -n
        shade = 0.45 + 0.55 * max(0.0, float(np.dot(n, light)))
        col = tuple(int(c * shade) for c in colour)
        faces.append((float(np.dot(centre, fwd)), [(cx + scale * float(np.dot(p, right)),
                                                     cy - scale * float(np.dot(p, up))) for p in pts], col))
    for _, poly, col in sorted(faces, key=lambda f: -f[0]):
        d.polygon(poly, fill=col, outline=(30, 20, 20))


def sheet(out, names, step=0.1, yaws=(35,), cell=150):
    font = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", 12)
    rows = []
    for n in names:
        length, tracks = load(n)
        times = [round(i * step, 4) for i in range(int(length / step + 1e-6) + 1)]
        if abs(times[-1] - length) > 1e-6:
            times.append(length)
        for yaw in yaws:
            rows.append((n, yaw, times, tracks, length))
    cols = max(len(r[2]) for r in rows)
    W, H = 170 + cols * cell, len(rows) * (cell + 22)
    img = Image.new("RGB", (W, H), (245, 242, 236))
    d = ImageDraw.Draw(img)
    for ri, (n, yaw, times, tracks, length) in enumerate(rows):
        y0 = ri * (cell + 22)
        d.text((6, y0 + 8), n, fill=(0, 0, 0), font=font)
        d.text((6, y0 + 24), "%.2f s  view %d" % (length, yaw), fill=(90, 90, 90), font=font)
        for ci, t in enumerate(times):
            x0 = 170 + ci * cell
            draw_frame(img, tracks, t, x0 + cell / 2, y0 + cell - 6, cell * 0.36, yaw)
            d.text((x0 + 4, y0 + cell + 4), "%.2f" % t, fill=(60, 60, 60), font=font)
    img.save(out, quality=82) if out.endswith(".jpg") else img.save(out)
    return out


if __name__ == "__main__":
    args = sys.argv[1:]
    step, yaws = 0.1, [35]
    if "--step" in args:
        i = args.index("--step")
        step = float(args[i + 1])
        del args[i:i + 2]
    if "--yaw" in args:
        i = args.index("--yaw")
        yaws = [float(v) for v in args[i + 1].split(",")]
        del args[i:i + 2]
    print(sheet(args[0], args[1:], step, yaws))
