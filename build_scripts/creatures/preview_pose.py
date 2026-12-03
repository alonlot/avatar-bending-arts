"""Offline pose preview for the winged lemur: orthographic views of an animation pose.

Run: python3 build_scripts/creatures/preview_pose.py [animation] [t]   (default: glide 0)
Writes /tmp/claude-0/lemur_<anim>_{below,above,side,front}.png

Uses the generator's own bones and boxes and the same conventions as the game's ModelPart:
translate to the pivot (+ position keyframes, y negated), rotate with matrix Rz*Ry*Rx (angles added to
the bone's rest rotation), scale about the pivot; model space has +y DOWN and the lemur faces -z.
The arm and leg limbs carry the same scale channels the game applies, and the fold/spread
visibility mirrors WingedLemurModel.foldWings.
"""

import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import winged_lemur as W  # noqa: E402
from creature_model import _rot_x, _rot_y, _rot_z  # noqa: E402

M = W.M
OUT = "/tmp/claude-0"
COLORS = {
    "fur": (225, 220, 210), "chest": (250, 250, 245), "muzzle": (40, 35, 40), "eye": (150, 214, 63),
    "ear": (230, 190, 190), "arm": (200, 195, 185), "hand": (90, 80, 84), "leg": (200, 195, 185),
    "foot": (90, 80, 84), "wing": (230, 200, 120), "membrane": (150, 105, 70), "tail": (60, 55, 60),
}
ALPHA = {"membrane": 150, "wing": 200}


def sample(frames, t):
    """Linear sample of [(t, (x, y, z), interp)] keyframes."""
    if t <= frames[0][0]:
        return np.array(frames[0][1], float)
    for (t0, v0, _), (t1, v1, _) in zip(frames, frames[1:]):
        if t <= t1:
            k = (t - t0) / (t1 - t0) if t1 > t0 else 0.0
            return np.array(v0, float) + (np.array(v1, float) - np.array(v0, float)) * k
    return np.array(frames[-1][1], float)


def pose_for(anim, t):
    """{bone: (rot_add_deg, pos_add, scale_mul)} sampled from the animation (looped)."""
    out = {}
    if anim is None:
        return out
    length, looping, channels = M.animations[anim]
    tt = t % length if looping else min(t, length)
    for bone, chans in channels.items():
        rot = sample(chans["rotation"], tt) if "rotation" in chans else np.zeros(3)
        pos = sample(chans["position"], tt) if "position" in chans else np.zeros(3)
        sc = sample(chans["scale"], tt) if "scale" in chans else np.ones(3)
        out[bone] = (rot, pos * np.array([1, -1, 1]), sc)
    return out


def matrices(anim, t, spread):
    pose = pose_for(anim, t)
    mats = {}
    for name in M.order:
        b = M.bones[name]
        rot_add, pos_add, sc = pose.get(name, (np.zeros(3), np.zeros(3), np.ones(3)))
        if name.startswith("wing_"):  # WingedLemurModel.foldWings sets these absolutely
            sc = np.array([1.0, 1.0 if spread else 0.45, 1.0 if spread else 0.3])
        rx, ry, rz = (math.radians(a) for a in (np.array(b.rot) + rot_add))
        loc = np.eye(4)
        loc[:3, 3] = np.array(b.pivot) + pos_add
        loc[:3, :3] = _rot_z(rz) @ _rot_y(ry) @ _rot_x(rx) @ np.diag(sc)
        mats[name] = loc if b.parent is None else mats[b.parent] @ loc
    return mats


def hidden(bone, spread):
    if bone.startswith("wing_"):
        return spread
    if bone.startswith("membrane_"):
        return not spread
    return False


def polys(anim, t):
    spread = anim in ("glide", "flap")
    mats = matrices(anim, t, spread)
    faces = []
    for name in M.order:
        if hidden(name, spread):
            continue
        if name.startswith("membrane_"):
            # the painted outline (the texture cuts the plate to it), not the whole plate box
            sx = 1 if name.endswith("left") else -1
            pts = [np.array([sx * (px - W.MEM_X0), 0.0, pz, 1.0]) for px, pz in W.MEM_POLY]
            faces.append(([(mats[name] @ p)[:3] for p in pts], "membrane"))
            continue
        for b in M.bones[name].boxes:
            (x, y, z), (w, h, d) = b.origin, b.size
            c = [np.array([x + dx * w, y + dy * h, z + dz * d, 1.0]) for dx in (0, 1) for dy in (0, 1) for dz in (0, 1)]
            c = [(mats[name] @ p)[:3] for p in c]
            idx = {(0, 0, 0): 0, (0, 0, 1): 1, (0, 1, 0): 2, (0, 1, 1): 3, (1, 0, 0): 4, (1, 0, 1): 5, (1, 1, 0): 6, (1, 1, 1): 7}
            quads = [[(0, 0, 0), (0, 1, 0), (0, 1, 1), (0, 0, 1)], [(1, 0, 0), (1, 1, 0), (1, 1, 1), (1, 0, 1)],
                     [(0, 0, 0), (1, 0, 0), (1, 0, 1), (0, 0, 1)], [(0, 1, 0), (1, 1, 0), (1, 1, 1), (0, 1, 1)],
                     [(0, 0, 0), (1, 0, 0), (1, 1, 0), (0, 1, 0)], [(0, 0, 1), (1, 0, 1), (1, 1, 1), (0, 1, 1)]]
            for q in quads:
                faces.append(([c[idx[k]] for k in q], b.tag))
    return faces


# view: (screen right axis, screen up axis, toward-viewer axis) in model coordinates (y down, forward -z)
VIEWS = {
    "below": ((1, 0, 0), (0, 0, -1), (0, 1, 0)),    # looking up from beneath, nose at the top
    "above": ((-1, 0, 0), (0, 0, -1), (0, -1, 0)),  # looking down, nose at the top
    "side": ((0, 0, -1), (0, -1, 0), (1, 0, 0)),    # nose to the right, up is up
    "front": ((-1, 0, 0), (0, -1, 0), (0, 0, -1)),  # looking at the face
}


def render(faces, view, path, scale=14.0, size=(1100, 800)):
    r, u, n = (np.array(a, float) for a in VIEWS[view])
    allp = np.array([p for f, _ in faces for p in f])
    sx, sy = allp @ r, allp @ u
    cx, cy = (sx.min() + sx.max()) / 2, (sy.min() + sy.max()) / 2
    s = min(scale, 0.9 * size[0] / max(1e-6, sx.max() - sx.min()), 0.9 * size[1] / max(1e-6, sy.max() - sy.min()))
    img = Image.new("RGBA", size, (140, 180, 235, 255))
    dr = ImageDraw.Draw(img, "RGBA")
    order = sorted(faces, key=lambda ft: np.mean([p @ n for p in ft[0]]))
    for quad, tag in order:
        pts = [(size[0] / 2 + (p @ r - cx) * s, size[1] / 2 - (p @ u - cy) * s) for p in quad]
        e1, e2 = quad[1] - quad[0], quad[3] - quad[0]
        nn = np.cross(e1, e2)
        nn = nn / (np.linalg.norm(nn) + 1e-9)
        shade = 0.7 + 0.3 * abs(nn @ n)
        col = tuple(int(c * shade) for c in COLORS.get(tag, (255, 0, 255)))
        dr.polygon(pts, fill=col + (ALPHA.get(tag, 255),), outline=(20, 20, 20, 160))
    dr.text((8, 8), f"{view}  (1 px = {1 / s:.2f} model units)", fill=(0, 0, 0, 255))
    img.save(path)
    return s


def main():
    anim = sys.argv[1] if len(sys.argv) > 1 else "glide"
    t = float(sys.argv[2]) if len(sys.argv) > 2 else 0.0
    anim = None if anim == "rest" else anim
    faces = polys(anim, t)
    os.makedirs(OUT, exist_ok=True)
    allp = np.array([p for f, _ in faces for p in f])
    for v in VIEWS:
        path = f"{OUT}/lemur_{anim}_{v}.png"
        render(faces, v, path)
        print(path)
    print("span x (tip to tip):", round(float(np.ptp(allp[:, 0])), 1), " body width: 12")


if __name__ == "__main__":
    main()
