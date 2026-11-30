"""Shared helpers for the VFX texture generators (all art here is original and procedural).

Style target: the 2D hand-animated look of the show - clean shapes, strong silhouettes, a few
flat value bands with crisp anti-aliased edges, not photographic noise. Every texture is GREYSCALE
(value + alpha); the game tints it with the ability's colour ramp and a shader whitens the
brightest band into a hot core. So "warm gradients" come from the ramp, and blue fire works with
the same sheets.

Conventions:
- numpy arrays are [y, x]; images are saved as RGBA PNG with R = G = B = value.
- `smooth_band(d, w)` turns a signed distance (negative inside) into 0..1 coverage with a
  `w`-pixel anti-aliased edge: the crisp cel edge.
"""

import math
import os

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending')
PARTICLE_DIR = os.path.join(ASSETS, 'textures', 'particle')
VFX_DIR = os.path.join(ASSETS, 'textures', 'vfx')
PARTICLE_JSON_DIR = os.path.join(ASSETS, 'particles')


def grid(w, h=None):
    """Pixel-centre coordinates normalised to [-1, 1] (x right, y DOWN as in the image)."""
    h = h or w
    ys, xs = np.mgrid[0:h, 0:w].astype(np.float64)
    return (xs + 0.5) / w * 2 - 1, (ys + 0.5) / h * 2 - 1


def smooth_band(d, w):
    """Coverage of a signed distance field: 1 inside, 0 outside, a w-wide smooth edge."""
    return np.clip(0.5 - d / max(w, 1e-6), 0.0, 1.0)


def smoothstep(e0, e1, x):
    t = np.clip((x - e0) / (e1 - e0), 0.0, 1.0)
    return t * t * (3 - 2 * t)


def seg_dist(px, py, ax, ay, bx, by):
    """Distance from points to segment ab, plus the 0..1 parameter of the closest point."""
    dx, dy = bx - ax, by - ay
    l2 = dx * dx + dy * dy
    t = np.clip(((px - ax) * dx + (py - ay) * dy) / (l2 if l2 > 1e-12 else 1.0), 0.0, 1.0)
    cx, cy = ax + t * dx, ay + t * dy
    return np.hypot(px - cx, py - cy), t


def tongue_sdf(px, py, base, tip, ctrl, r0, r1=0.0, samples=24):
    """Signed distance to a tapered tongue swept along a quadratic Bezier base -> ctrl -> tip,
    radius r0 at the base easing to r1 at the tip. Negative inside."""
    d = np.full(px.shape, 1e9)
    prev = None
    for i in range(samples + 1):
        t = i / samples
        x = (1 - t) ** 2 * base[0] + 2 * (1 - t) * t * ctrl[0] + t * t * tip[0]
        y = (1 - t) ** 2 * base[1] + 2 * (1 - t) * t * ctrl[1] + t * t * tip[1]
        if prev is not None:
            seg, s = seg_dist(px, py, prev[0], prev[1], x, y)
            tt = (i - 1 + s) / samples
            # Teardrop taper: full at the base, a pointed tip.
            r = r1 + (r0 - r1) * (1 - tt) ** 1.15
            d = np.minimum(d, seg - r)
        prev = (x, y)
    return d


def circle_sdf(px, py, cx, cy, r):
    return np.hypot(px - cx, py - cy) - r


def smin(a, b, k):
    """Smooth union of two distance fields (k = blend radius)."""
    h = np.clip(0.5 + 0.5 * (b - a) / k, 0.0, 1.0)
    return b * (1 - h) + a * h - k * h * (1 - h)


def periodic_noise(w, h, cells_x, cells_y, seed, octaves=4, persistence=0.5):
    """Tileable value-noise fbm in [0, 1], periodic in both axes."""
    rng = np.random.default_rng(seed)
    out = np.zeros((h, w))
    amp, total = 1.0, 0.0
    cx, cy = cells_x, cells_y
    for _ in range(octaves):
        lattice = rng.random((cy, cx))
        ys = (np.arange(h) + 0.5) / h * cy
        xs = (np.arange(w) + 0.5) / w * cx
        y0 = np.floor(ys).astype(int)
        x0 = np.floor(xs).astype(int)
        fy = ys - y0
        fx = xs - x0
        fy = fy * fy * (3 - 2 * fy)
        fx = fx * fx * (3 - 2 * fx)
        y1 = (y0 + 1) % cy
        x1 = (x0 + 1) % cx
        y0 %= cy
        x0 %= cx
        a = lattice[np.ix_(y0, x0)]
        b = lattice[np.ix_(y0, x1)]
        c = lattice[np.ix_(y1, x0)]
        d = lattice[np.ix_(y1, x1)]
        top = a + (b - a) * fx[None, :]
        bot = c + (d - c) * fx[None, :]
        out += amp * (top + (bot - top) * fy[:, None])
        total += amp
        amp *= persistence
        cx *= 2
        cy *= 2
    return out / total


def posterize(v, levels, softness=0.08):
    """Flat cel bands: snaps 0..1 to `levels` steps with slightly softened steps."""
    v = np.clip(v, 0, 1) * (levels - 1)
    base = np.floor(v)
    frac = v - base
    step = smoothstep(0.5 - softness, 0.5 + softness, frac)
    return np.clip((base + step) / (levels - 1), 0, 1)


def save_rgba(path, value, alpha):
    """Saves value (0..1) as grey RGB and alpha (0..1); transparent pixels get value 0."""
    os.makedirs(os.path.dirname(path), exist_ok=True)
    value = np.clip(value, 0, 1)
    alpha = np.clip(alpha, 0, 1)
    v8 = (value * 255 + 0.5).astype(np.uint8)
    a8 = (alpha * 255 + 0.5).astype(np.uint8)
    v8[a8 == 0] = 0
    img = np.dstack([v8, v8, v8, a8])
    Image.fromarray(img, 'RGBA').save(path, optimize=True)


def write_mcmeta(path, blur=True, clamp=False):
    with open(path + '.mcmeta', 'w', encoding='utf-8', newline='\n') as f:
        f.write('{\n  "texture": {\n    "blur": %s,\n    "clamp": %s\n  }\n}\n'
                % ('true' if blur else 'false', 'true' if clamp else 'false'))


def write_particle_json(name, sprite_names):
    os.makedirs(PARTICLE_JSON_DIR, exist_ok=True)
    path = os.path.join(PARTICLE_JSON_DIR, name + '.json')
    body = ',\n'.join('    "avatarbending:%s"' % s for s in sprite_names)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        f.write('{\n  "textures": [\n%s\n  ]\n}\n' % body)


def contact_sheet(paths, out_path, cell=96, cols=8, bg=(40, 40, 48)):
    """A preview of greyscale sprites tinted orange on a dark background (not shipped)."""
    imgs = [Image.open(p).convert('RGBA') for p in paths]
    rows = int(math.ceil(len(imgs) / cols))
    sheet = Image.new('RGB', (cols * cell, rows * cell), bg)
    for i, im in enumerate(imgs):
        im = im.resize((cell, int(cell * im.height / im.width)), Image.LANCZOS)
        a = np.asarray(im).astype(np.float64) / 255
        tint = np.array([1.0, 0.55, 0.15])
        v = a[..., 0:1]
        hot = smoothstep(0.82, 1.0, v)
        rgb = v * tint + hot * (1 - v * tint) * 0.8
        layer = Image.fromarray((np.dstack([rgb, a[..., 3:4]]) * 255).astype(np.uint8), 'RGBA')
        sheet.paste(layer, ((i % cols) * cell, (i // cols) * cell), layer)
    sheet.save(out_path)
