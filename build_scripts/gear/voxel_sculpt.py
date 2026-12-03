"""Procedural voxel sculpting for armour models.

A shape is an implicit function over an (N, 3) array of model-space points (x right, y DOWN, z back; the face looks
toward -z). Shapes are built from signed-distance primitives and boolean ops, sampled on a grid (default 0.5 px),
coloured per voxel by a palette-key function, then merged into as few axis-aligned boxes as practical (greedy runs
along x, then rows along z, then slabs along y). Each box gets a UV on a solid swatch of its palette colour in a
generated texture, so the geometry JSON and the paint cannot drift apart.

Typical use (see generate_fire_headgear.py / gen_air_garments.py):

    vox = voxelize(shape, color_fn, (xmin, xmax), (ymin, ymax), (zmin, zmax))   # {(i, j, k): key}
    boxes = merge_boxes(vox)                                                    # [(key, origin, size)]
    json_boxes, image = pack_boxes({'head': boxes_for_head}, palette, name_prefix='s')
"""
import math

import numpy as np
from PIL import Image

RES = 0.5


# ---------------------------------------------------------------- primitives (all take P of shape (N, 3))
def ellipsoid(c, r):
    c = np.array(c, float)
    r = np.array(r, float)

    def f(P):
        q = (P - c) / r
        k0 = np.linalg.norm(q, axis=1)
        k1 = np.linalg.norm(q / r, axis=1)
        return np.where(k1 > 1e-9, k0 * (k0 - 1.0) / np.maximum(k1, 1e-9), -r.min())
    return f


def box(c, half):
    c = np.array(c, float)
    h = np.array(half, float)

    def f(P):
        q = np.abs(P - c) - h
        return np.linalg.norm(np.maximum(q, 0), axis=1) + np.minimum(q.max(axis=1), 0)
    return f


def plane(n, d):
    """Half space n.p <= d is solid (n need not be unit)."""
    n = np.array(n, float)
    n = n / np.linalg.norm(n)
    return lambda P: P @ n - d


def capsule(a, b, ra, rb):
    """Tapered capsule from a (radius ra) to b (radius rb); the cone/point primitive."""
    a = np.array(a, float)
    b = np.array(b, float)
    ab = b - a

    def f(P):
        t = np.clip(((P - a) @ ab) / (ab @ ab), 0, 1)
        return np.linalg.norm(P - (a + t[:, None] * ab), axis=1) - (ra + (rb - ra) * t)
    return f


def union(*fs):
    return lambda P: np.minimum.reduce([g(P) for g in fs])


def intersect(*fs):
    return lambda P: np.maximum.reduce([g(P) for g in fs])


def subtract(a, *bs):
    return lambda P: np.maximum(a(P), -np.minimum.reduce([g(P) for g in bs]))


def offset(f, d):
    """Grow (d > 0) or shrink the shape."""
    return lambda P: f(P) - d


def implicit(g, eps=0.05):
    """Turn a scalar field g(P) <= 0 (solid) into an approximate distance by dividing by its gradient length."""
    def f(P):
        v = g(P)
        grad = np.stack([(g(P + e) - g(P - e)) / (2 * eps) for e in np.eye(3) * eps], axis=1)
        return v / np.maximum(np.linalg.norm(grad, axis=1), 1e-3)
    return f


def normals(f, P, eps=0.2):
    g = np.stack([(f(P + e) - f(P - e)) for e in np.eye(3) * eps], axis=1)
    return g / np.maximum(np.linalg.norm(g, axis=1, keepdims=True), 1e-9)


def smoothstep(t):
    t = np.clip(t, 0, 1)
    return t * t * (3 - 2 * t)


# ---------------------------------------------------------------- voxelise and merge
def voxelize(solid, color, xr, yr, zr, res=RES, carve=None):
    """Sample solid(P) <= 0 at voxel centres inside the bounds. color(P) returns an object array / list of palette
    keys (None drops the voxel). carve(P, h) -> bool array of voxel centres to remove (h = half the voxel size, so a
    carve can reject any voxel whose box touches a region). Returns {(i, j, k): key} where voxel
    (i, j, k) spans [i*res, (i+1)*res) in x, y and z."""
    i0, i1 = int(math.floor(xr[0] / res)), int(math.ceil(xr[1] / res))
    j0, j1 = int(math.floor(yr[0] / res)), int(math.ceil(yr[1] / res))
    k0, k1 = int(math.floor(zr[0] / res)), int(math.ceil(zr[1] / res))
    I, J, K = np.meshgrid(np.arange(i0, i1), np.arange(j0, j1), np.arange(k0, k1), indexing='ij')
    idx = np.stack([I.ravel(), J.ravel(), K.ravel()], axis=1)
    P = (idx + 0.5) * res
    keep = solid(P) <= 0
    if carve is not None:
        keep &= ~carve(P, res / 2)
    idx, P = idx[keep], P[keep]
    keys = color(P)
    return {tuple(int(v) for v in t): k for t, k in zip(idx, keys) if k is not None}


def merge_boxes(vox, res=RES, max_len=None):
    """Greedy 3D merge: x runs of equal key, then rows of equal runs along z, then slabs along y.
    Returns [(key, origin, size)] in model units."""
    used = set()
    out = []
    for (i, j, k) in sorted(vox, key=lambda t: (t[1], t[2], t[0])):
        if (i, j, k) in used:
            continue
        key = vox[(i, j, k)]
        ni = 1
        while vox.get((i + ni, j, k)) == key and (i + ni, j, k) not in used and (max_len is None or ni < max_len):
            ni += 1
        nk = 1
        while all(vox.get((i + a, j, k + nk)) == key and (i + a, j, k + nk) not in used for a in range(ni)):
            nk += 1
        nj = 1
        while all(vox.get((i + a, j + nj, k + b)) == key and (i + a, j + nj, k + b) not in used
                  for a in range(ni) for b in range(nk)):
            nj += 1
        for a in range(ni):
            for b in range(nk):
                for c in range(nj):
                    used.add((i + a, j + c, k + b))
        out.append((key, (i * res, j * res, k * res), (ni * res, nj * res, nk * res)))
    return out


def merge_layers(layers):
    """Overlay voxel dicts: later layers override earlier ones."""
    out = {}
    for d in layers:
        out.update(d)
    return out


# ---------------------------------------------------------------- UV swatches and texture
def _fmt(v):
    return round(float(v), 3)


def pack_boxes(parts, palette, sizes=(64, 128, 256, 512), name_prefix='v', mirror=False, with_part=True):
    """parts: {part_name: [(key, origin, size)]}. palette: {key: (r, g, b)}. Every box lands on a solid swatch of its
    key's colour: one swatch per key, sized for the largest box footprint (2d + 2w by d + h, plus a 1 px border).
    Returns (json_boxes, PIL image, texture_size)."""
    foot = {}
    for part, bl in parts.items():
        for key, _o, (w, h, d) in bl:
            fw, fh = math.ceil(2 * d + 2 * w) + 1, math.ceil(d + h) + 1
            a, b = foot.get(key, (0, 0))
            foot[key] = (max(a, fw), max(b, fh))
    order = sorted(foot, key=lambda k: -foot[k][1])
    for ts in sizes:
        pos, x, y, row, ok = {}, 0, 0, 0, True
        for key in order:
            fw, fh = foot[key]
            if fw > ts:
                ok = False
                break
            if x + fw > ts:
                x, y, row = 0, y + row, 0
            if y + fh > ts:
                ok = False
                break
            pos[key] = (x, y)
            x += fw
            row = max(row, fh)
        if ok:
            break
    else:
        raise ValueError('swatches do not fit in %d px' % sizes[-1])
    img = Image.new('RGBA', (ts, ts), (0, 0, 0, 0))
    for key, (x0, y0) in pos.items():
        fw, fh = foot[key]
        col = tuple(palette[key][:3]) + (255,)
        img.paste(col, (x0, y0, x0 + fw, y0 + fh))
    out = []
    n = 0
    for part, bl in parts.items():
        for key, o, s in bl:
            d = {'name': '%s%03d_%s' % (name_prefix, n, key)}
            n += 1
            if with_part:
                d['part'] = part
            d.update({'uv': list(pos[key]), 'origin': [_fmt(v) for v in o], 'size': [_fmt(v) for v in s],
                      'inflate': 0.0})
            if with_part:
                d['mirror'] = False
            out.append(d)
    return out, img, ts


def sculpt_boxes(solid, color, xr, yr, zr, fine=None, carve=None, overlay=None):
    """One shape to merged boxes at mixed resolution: 0.5 px voxels where fine(P) is true (None: everywhere), 1.0 px
    voxels elsewhere. overlay=(solid2, color2) is painted over the fine voxels (same grid, so nothing overlaps); it
    must lie inside the fine zone. Returns [(key, origin, size)]."""
    if fine is None:
        fine = lambda P: np.ones(len(P), bool)
    zone = fine
    fine = lambda P: zone(np.floor(P) + 0.5)    # decide per 1 px cell, so fine and coarse voxels tile exactly
    fine_c = voxelize(solid, color, xr, yr, zr, 0.5,
                      (lambda P, h: ~fine(P) | (carve(P, h) if carve else False)))
    if overlay is not None:
        fine_c.update(voxelize(overlay[0], overlay[1], xr, yr, zr, 0.5, carve))
    coarse_c = voxelize(solid, color, xr, yr, zr, 1.0,
                        (lambda P, h: fine(P) | (carve(P, h) if carve else False)))
    return merge_boxes(fine_c, 0.5) + merge_boxes(coarse_c, 1.0)
