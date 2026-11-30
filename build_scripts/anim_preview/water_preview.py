"""Contact strips for the waterbending clips: a 3D-projected box figure posed from the committed JSON.

    python3 build_scripts/anim_preview/water_preview.py                 # every water_*.json clip
    python3 build_scripts/anim_preview/water_preview.py water_bullet    # only clips whose name contains this
    python3 build_scripts/anim_preview/water_preview.py --sheets DIR    # also one stacked sheet per family in DIR

Writes docs/superpowers/evidence/water/anim/<clip>.jpg: 10 frames over the clip, seen from the front-left
three-quarter view (camera ahead of the player and to their left, slightly above), the strike frame framed in
yellow, hand paths traced in blue.

HONESTY: this is a projection of the vanilla classic player model's six boxes (head with a face mark, torso,
arms, legs) posed by sampling the JSON the way playerAnimator does (whole-tick keys, the leaving key's ease,
every Easing name the loader accepts, rotations as written except the body bone, body bone = whole-player
transform about 0.7 block). It is NOT a game render: no skin, no hands or fingers, no knees or elbows, no
lighting model, no fade-in/fade-out between clips.
"""
import glob
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

import water_rig as rig

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
CLIP_DIR = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending", "player_animation")
OUT_DIR = os.path.join(ROOT, "docs", "superpowers", "evidence", "water", "anim")

PARTS = [  # name, pivot (model px), box (x, y, z, w, h, d), colour
    ("head", (0, 0, 0), (-4, -8, -4, 8, 8, 8), (214, 178, 150)),
    ("torso", (0, 0, 0), (-4, 0, -2, 8, 12, 4), (60, 120, 190)),
    ("right_arm", (-5, 2, 0), (-3, -2, -2, 4, 12, 4), (236, 140, 60)),
    ("left_arm", (5, 2, 0), (-1, -2, -2, 4, 12, 4), (70, 200, 220)),
    ("right_leg", (-1.9, 12, 0), (-2, 0, -2, 4, 12, 4), (120, 190, 110)),
    ("left_leg", (1.9, 12, 0), (-2, 0, -2, 4, 12, 4), (150, 130, 210)),
]
HAND_END = {"right_arm": (-1, 10, 0), "left_arm": (1, 10, 0)}
FACES = [(0, 1, 3, 2), (4, 6, 7, 5), (0, 4, 5, 1), (2, 3, 7, 6), (0, 2, 6, 4), (1, 5, 7, 3)]
# corner index = i*4 + j*2 + k for x+i*w, y+j*h, z+k*d; the head's front face is z = min (k = 0): face (0,2,6,4)
HEAD_FRONT = 4

BG = (26, 28, 34)
GROUND = (70, 74, 86)
TEXT = (228, 228, 236)
DIM = (150, 152, 165)
STRIKE = (255, 210, 60)
TRAIL = (90, 160, 255)


# ------------------------------------------------------------------ sampling (what playerAnimator does)

class Channel:
    def __init__(self, raw):
        keys = []
        for k, kf in raw.items():
            keys.append((rig.json_tick(k), [float(c) for c in kf["vector"]], kf.get("easing", "linear")))
        keys.sort(key=lambda x: x[0])
        self.keys = keys

    def at(self, tick):
        ks = self.keys
        if tick <= ks[0][0]:
            return ks[0][1]
        if tick >= ks[-1][0]:
            return ks[-1][1]
        for (t0, v0, e0), (t1, v1, _) in zip(ks, ks[1:]):
            if t0 <= tick <= t1:
                f = rig.ease(e0, (tick - t0) / (t1 - t0))
                return [a + (b - a) * f for a, b in zip(v0, v1)]
        return ks[-1][1]


class Clip:
    def __init__(self, name, path):
        with open(path, encoding="utf-8") as f:
            a = json.load(f)["animations"][name]
        self.name, self.length, self.loop = name, float(a["animation_length"]), bool(a.get("loop", False))
        self.bones = {b: {c: Channel(raw) for c, raw in chans.items()} for b, chans in a["bones"].items()}

    def get(self, bone, channel, tick):
        ch = self.bones.get(bone, {}).get(channel)
        return ch.at(tick) if ch else [0.0, 0.0, 0.0]


def rot_zyx(rx, ry, rz):
    x, y, z = (math.radians(a) for a in (rx, ry, rz))
    cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
    mx = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    my = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    mz = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return mz @ my @ mx


def model_to_char(p):
    s = rig.S
    return np.array([-s * p[0], -s * p[2], s * (rig.ROOT_PX - p[1])])


def pose(clip, t):
    """{part: (corners[8] char px, hand end or None)} at t seconds."""
    tick = t * 20.0
    brot = clip.get("body", "rotation", tick)
    bpos = clip.get("body", "position", tick)
    Rb = rig.body_matrix(brot[0], brot[2], brot[1])
    P = np.array([0.0, 0.0, rig.BODY_PIVOT_UP])
    T = np.array([-bpos[0], -bpos[2], bpos[1]])
    out = {}
    for name, pivot, box, _ in PARTS:
        rot = clip.get(name, "rotation", tick)
        pos = clip.get(name, "position", tick) if name in ("right_arm", "left_arm", "head") else [0, 0, 0]
        origin = np.array(pivot, float) + np.array([pos[0], -pos[1], pos[2]])
        R = rot_zyx(*rot)
        x, y, z, w, h, d = box
        corners = []
        for i in (0, 1):
            for j in (0, 1):
                for k in (0, 1):
                    m = origin + R @ np.array([x + i * w, y + j * h, z + k * d], float)
                    corners.append(Rb @ (model_to_char(m) - P) + P + T)
        hand = None
        if name in HAND_END:
            hand = Rb @ (model_to_char(origin + R @ np.array(HAND_END[name], float)) - P) + P + T
        sole = None
        if name.endswith("_leg"):
            sole = Rb @ (model_to_char(origin + R @ np.array([0, 12, 0], float)) - P) + P + T
        out[name] = (np.array(corners), hand, sole)
    return out


# ------------------------------------------------------------------ drawing

def camera(az_deg, el_deg):
    """Camera unit vector (target -> camera) in char frame plus screen right/up. az 0 = in front of the
    player, positive az = toward the player's LEFT."""
    az, el = math.radians(az_deg), math.radians(el_deg)
    cam = np.array([-math.sin(az) * math.cos(el), math.cos(az) * math.cos(el), math.sin(el)])
    fwd = -cam
    sr = np.cross(fwd, [0, 0, 1.0])
    sr /= np.linalg.norm(sr)
    return cam, sr, np.cross(sr, fwd)


VIEWS = [("front-left 3/4", camera(40, 12)), ("right side", camera(-90, 6))]

CELL_W, CELL_H, PPX, GROUND_Y = 150, 200, 5.0, 172
SS = 2


def proj(p, ox, oy, view):
    _, sr, su = view
    return ((ox + CELL_W / 2 + float(p @ sr) * PPX) * SS, (oy + GROUND_Y - float(p @ su) * PPX) * SS)


def draw_cell(d, sk, trails, ox, oy, highlight, view):
    CAM = view[0]
    # ground grid (the plane up = 0)
    for gx in range(-12, 13, 6):
        a, b = np.array([gx, -14.0, 0]), np.array([gx, 14.0, 0])
        d.line([proj(a, ox, oy, view), proj(b, ox, oy, view)], fill=GROUND, width=SS)
    for gy in range(-12, 13, 6):
        a, b = np.array([-14.0, gy, 0]), np.array([14.0, gy, 0])
        d.line([proj(a, ox, oy, view), proj(b, ox, oy, view)], fill=GROUND, width=SS)
    for path in trails:
        if len(path) > 1:
            d.line([proj(p, ox, oy, view) for p in path], fill=TRAIL, width=SS)
    polys = []
    for name, _, _, colour in PARTS:
        corners = sk[name][0]
        for fi, face in enumerate(FACES):
            pts = corners[list(face)]
            n = np.cross(pts[1] - pts[0], pts[3] - pts[0])
            nn = np.linalg.norm(n)
            if nn < 1e-9:
                continue
            n /= nn
            centre = pts.mean(axis=0)
            # outward normal: away from the box centre
            if np.dot(n, centre - corners.mean(axis=0)) < 0:
                n = -n
            if np.dot(n, CAM) <= 0:
                continue
            light = CAM + np.array([0.0, 0.0, 0.9]) + 0.5 * view[1]
            light /= np.linalg.norm(light)
            shade = 0.45 + 0.55 * max(0.0, float(np.dot(n, light)))
            col = tuple(int(c * shade) for c in colour)
            if name == "head" and fi == HEAD_FRONT:
                col = (int(colour[0] * shade * 0.75), int(colour[1] * shade * 0.6), int(colour[2] * shade * 0.6))
            polys.append((float(centre @ CAM), [proj(p, ox, oy, view) for p in pts], col, name == "head" and fi == HEAD_FRONT, pts))
    polys.sort(key=lambda q: q[0])
    for _, pts2, col, is_face, pts3 in polys:
        d.polygon(pts2, fill=col, outline=(20, 20, 24))
        if is_face:  # eyes: two dark squares on the upper half of the front face
            c0, c1, c2, c3 = pts3  # x/y/z corners of the front face
            for u in (0.28, 0.72):
                e = c0 + (c3 - c0) * u + (c1 - c0) * 0.45
                ex, ey = proj(e, ox, oy, view)
                r = 1.3 * SS
                d.rectangle([ex - r, ey - r, ex + r, ey + r], fill=(30, 20, 20))
    if highlight:
        d.rectangle([(ox + 1) * SS, (oy + 1) * SS, (ox + CELL_W - 2) * SS, (oy + CELL_H - 2) * SS],
                    outline=STRIKE, width=2 * SS)


def font(size, bold=False):
    for name in (("DejaVuSans-Bold.ttf" if bold else "DejaVuSans.ttf"),):
        try:
            return ImageFont.truetype(name, size)
        except OSError:
            pass
    return ImageFont.load_default()


def frame_times(clip, strike, n=10):
    ts = [clip.length * i / (n - 1) for i in range(n)]
    ts = [round(t * 20) / 20.0 for t in ts]
    if strike is not None:
        j = min(range(n), key=lambda i: abs(ts[i] - strike))
        ts[j] = strike
    return ts


def render(clip, strike, title, out_path):
    ts = frame_times(clip, strike)
    header = 40
    W, Hh = 8 + CELL_W * len(ts), header + CELL_H * len(VIEWS) + 6
    img = Image.new("RGB", (W * SS, Hh * SS), BG)
    d = ImageDraw.Draw(img)
    steps = max(2, int(clip.length * 20))
    samples = [pose(clip, clip.length * i / steps) for i in range(steps + 1)]
    trails = [[s[a][1] for s in samples] for a in ("right_arm", "left_arm")]
    soles = [s[leg][2][2] for s in samples for leg in ("right_leg", "left_leg")]
    for i, t in enumerate(ts):
        sk = pose(clip, t)
        for row, (_, view) in enumerate(VIEWS):
            draw_cell(d, sk, trails, 4 + i * CELL_W, header + row * CELL_H,
                      strike is not None and abs(t - strike) < 1e-9, view)
    img = img.resize((W, Hh), Image.LANCZOS)
    d = ImageDraw.Draw(img)
    d.text((8, 4), title, fill=TEXT, font=font(13, True))
    d.text((8, 22), "%s  %.2f s%s  |  top row front-left 3/4, bottom row right side; box projection of the JSON, not a game render  |  "
                    "orange = right arm, cyan = left arm, blue = hand paths%s"
           % (clip.name, clip.length, " LOOP" if clip.loop else "",
              ("  |  yellow = strike %.2f s" % strike) if strike is not None else ""), fill=DIM, font=font(10))
    for i, t in enumerate(ts):
        hl = strike is not None and abs(t - strike) < 1e-9
        d.text((4 + i * CELL_W + 6, header + 4), "%.2fs" % t, fill=STRIKE if hl else TEXT, font=font(11, hl))
    os.makedirs(os.path.dirname(out_path), exist_ok=True)
    img.save(out_path, quality=82, optimize=True)
    return min(soles), max(soles), img


def main(argv):
    sheets_dir = None
    if "--sheets" in argv:
        sheets_dir = argv[argv.index("--sheets") + 1]
        argv = [a for a in argv if a not in ("--sheets", sheets_dir)]
    filt = argv[0] if argv else ""
    import water_clips  # strike times and titles (the strike table is mirrored in WaterAnimations.java)
    strikes, titles = water_clips.STRIKES, water_clips.TITLES
    names = sorted(os.path.basename(p)[:-5] for p in glob.glob(os.path.join(CLIP_DIR, "water_*.json")))
    names = [n for n in names if filt in n]
    by_family = {}
    for n in names:
        clip = Clip(n, os.path.join(CLIP_DIR, n + ".json"))
        title = titles.get(n, n)
        lo, hi, img = render(clip, strikes.get(n), title, os.path.join(OUT_DIR, n + ".jpg"))
        size = os.path.getsize(os.path.join(OUT_DIR, n + ".jpg"))
        print("%-46s soles %+5.2f..%+5.2f px  %3d KB" % (n, lo, hi, size // 1024))
        fam = water_clips.FAMILY_OF[n]
        by_family.setdefault(fam, []).append(img)
    if sheets_dir:
        os.makedirs(sheets_dir, exist_ok=True)
        for fam, imgs in by_family.items():
            W = max(i.width for i in imgs)
            sheet = Image.new("RGB", (W, sum(i.height for i in imgs)), BG)
            y = 0
            for i in imgs:
                sheet.paste(i, (0, y))
                y += i.height
            sheet.save(os.path.join(sheets_dir, fam + ".jpg"), quality=85)
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
