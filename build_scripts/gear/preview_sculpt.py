"""Quick orthographic preview of a sculpted armour style (flat shading, numpy + PIL).

    python build_scripts/gear/preview_sculpt.py <style> [out.png]

Renders front, side, back and 3/4 views of the style's boxes (colour sampled from the box's UV swatch) with grey
head, body and arms for scale. Only a self-check: the game's own renderer is the judge.
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending')
SOURCES = [  # (geometry json, texture path template)
    ('headgear/fire_headgear.json', 'textures/models/armor/headgear/{style}_fire_army_light.png'),
    ('headgear/air_garments.json', 'textures/models/armor/garments/{style}.png'),
]
PART_SHIFT = {'head': (0, 0, 0), 'hat': (0, 0, 0), 'body': (0, 0, 0)}
S = 21  # px per model unit


def rot_zyx(deg):
    x, y, z = (math.radians(v) for v in deg)
    cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
    rx = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    ry = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    rz = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return rz @ ry @ rx


def box_faces(o, s, infl, rot=None, pivot=None):
    """Six faces as (corners 4x3, outward normal)."""
    o = np.array(o, float) - infl
    s = np.array(s, float) + 2 * infl
    x0, y0, z0 = o
    x1, y1, z1 = o + s
    faces = [
        ([(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0)], (0, 0, -1)),
        ([(x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)], (0, 0, 1)),
        ([(x0, y0, z0), (x0, y1, z0), (x0, y1, z1), (x0, y0, z1)], (-1, 0, 0)),
        ([(x1, y0, z0), (x1, y1, z0), (x1, y1, z1), (x1, y0, z1)], (1, 0, 0)),
        ([(x0, y0, z0), (x1, y0, z0), (x1, y0, z1), (x0, y0, z1)], (0, -1, 0)),
        ([(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)], (0, 1, 0)),
    ]
    out = []
    for c, n in faces:
        c = np.array(c, float)
        n = np.array(n, float)
        if rot is not None:
            R = rot_zyx(rot)
            pv = np.array(pivot if pivot is not None else (0, 0, 0), float)
            c = (c - pv) @ R.T + pv
            n = R @ n
        out.append((c, n))
    return out


def splat(buf, depth, quad, n, color, yaw, cx, cy):
    ca, sa = math.cos(math.radians(yaw)), math.sin(math.radians(yaw))
    Ry = np.array([[ca, 0, sa], [0, 1, 0], [-sa, 0, ca]])
    q = quad @ Ry.T
    nn = Ry @ n
    if nn[2] > 0.2:      # facing away from the camera (camera looks toward +z)
        light = 0.55 + 0.0
        shade = 0.66 + 0.1 * abs(nn[1])
    else:
        L = np.array([-0.35, -0.75, -0.55])
        L = L / np.linalg.norm(L)
        shade = 0.7 + 0.4 * max(0.0, float(-(nn @ L)))
    a, b, c, d = q
    st = 0.8 / S
    nu = max(2, int(np.linalg.norm(b - a) / st) + 1)
    nv = max(2, int(np.linalg.norm(d - a) / st) + 1)
    u = np.linspace(0, 1, nu)[:, None, None]
    v = np.linspace(0, 1, nv)[None, :, None]
    pts = a + u * (b - a) + v * (d - a)
    pts = pts.reshape(-1, 3)
    px = np.round(cx + pts[:, 0] * S).astype(int)
    py = np.round(cy + pts[:, 1] * S).astype(int)
    z = pts[:, 2]
    H, W = depth.shape
    ok = (px >= 0) & (px < W) & (py >= 0) & (py < H)
    px, py, z = px[ok], py[ok], z[ok]
    buf.append((py * W + px, z, np.tile(np.array(color) * shade, (len(z), 1))))


def render(boxes, tex, yaw, w=460, h=480):
    buf = []
    depth = np.full((h, w), 1e9)
    cx, cy = w / 2, 250
    grey = [((-4, -8, -4), (8, 8, 8), (150, 150, 156)), ((-4, 0, -2), (8, 12, 4), (126, 126, 136)),
            ((-8, 0, -2), (4, 12, 4), (118, 118, 128)), ((4, 0, -2), (4, 12, 4), (118, 118, 128)),
            ]
    for o, s, col in grey:
        for quad, n in box_faces(o, s, 0):
            splat(buf, depth, quad, n, col, yaw, cx, cy)
    # face marks (eyes) so the front is obvious
    for ex in (-2.6, 1.2):
        for quad, n in box_faces((ex, -4.4, -4.05), (1.4, 0.9, 0.05), 0):
            splat(buf, depth, quad, n, (40, 40, 60), yaw, cx, cy)
    for b in boxes:
        u, v = b['uv']
        col = tex[min(v + 1, tex.shape[0] - 1), min(u + 1, tex.shape[1] - 1), :3]
        for quad, n in box_faces(b['origin'], b['size'], b.get('inflate', 0.0), b.get('rotation'), b.get('pivot')):
            splat(buf, depth, quad, n, col, yaw, cx, cy)
    pix = np.concatenate([b[0] for b in buf])
    zz = np.concatenate([b[1] for b in buf])
    cc = np.concatenate([b[2] for b in buf])
    order = np.lexsort((zz, pix))
    pix, zz, cc = pix[order], zz[order], cc[order]
    first = np.concatenate([[True], pix[1:] != pix[:-1]])
    img = np.full((h * w, 3), 236.0)
    img[pix[first]] = cc[first]
    return Image.fromarray(np.clip(img.reshape(h, w, 3), 0, 255).astype(np.uint8))


def main():
    style = sys.argv[1]
    out = sys.argv[2] if len(sys.argv) > 2 else 'preview_%s.png' % style
    boxes = tex = None
    for js, tp in SOURCES:
        with open(os.path.join(ASSETS, js), encoding='utf-8') as f:
            st = json.load(f)['styles']
        if style in st:
            boxes = st[style]['boxes'] if isinstance(st[style], dict) else st[style]
            for cand in (tp.format(style=style),):
                p = os.path.join(ASSETS, cand)
                if os.path.exists(p):
                    tex = np.array(Image.open(p).convert('RGBA'))
            break
    if boxes is None or tex is None:
        sys.exit('style or texture not found: ' + style)
    views = [('front', 0), ('side', 90), ('back', 180), ('3/4', 35)]
    W, H = 460, 480
    sheet = Image.new('RGB', (W * 2, H * 2), (236, 236, 236))
    for i, (name, yaw) in enumerate(views):
        im = render(boxes, tex, yaw, W, H)
        ImageDraw.Draw(im).text((8, 6), '%s  (%d boxes)' % (name, len(boxes)), fill=(0, 0, 0))
        sheet.paste(im, ((i % 2) * W, (i // 2) * H))
    sheet.save(out)
    print('wrote', out)


if __name__ == '__main__':
    main()
