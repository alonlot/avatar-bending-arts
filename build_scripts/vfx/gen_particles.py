"""Particle sheets for every element: smoke, embers, sparks, flash, spray, mist, dust, debris, wind.

    python build_scripts/vfx/gen_particles.py [preview_dir]

Each sheet is a set of frames (textures/particle/<name>_NN.png) plus particles/<name>.json; the
particle picks a frame by age (life story) or at random (variety), see VfxParticle. Greyscale
value + alpha, tinted in game by a colour ramp. Clean shapes, flat value bands, crisp edges - the
show's hand-drawn look, not photographic noise. Original procedural art.
"""

import math
import os
import sys

import numpy as np

import vfxart as va


def px(size):
    return 2.0 / size


def smoke(t, seed, size=64):
    """A puffy cartoon cloud: a few big overlapping lobes, a lit top-left band and a shaded
    underside, flat cel values. Swells and breaks apart over its life."""
    x, y = va.grid(size)
    rng = np.random.default_rng(seed)
    lobes = [(0.0, 0.05, 0.34)]
    base_ang = rng.random() * 2 * math.pi
    for i in range(6):
        ang = base_ang + i * math.pi / 3 + (rng.random() - 0.5) * 0.5
        dist = 0.30 + rng.random() * 0.10
        lobes.append((math.cos(ang) * dist, math.sin(ang) * dist * 0.85, 0.17 + rng.random() * 0.08))
    grow = 0.78 + 0.3 * t
    fade = 1.0 - 0.5 * t * t

    def sdf(ox, oy):
        d = np.full(x.shape, 1e9)
        for cx, cy, r in lobes:
            d = va.smin(d, va.circle_sdf(x + ox, y + oy, cx * grow, cy * grow, r * grow * fade), 0.025)
        return d

    d = sdf(0, 0)
    alpha = va.smooth_band(d, 1.5 * px(size))
    if t > 0.55:
        # Thinning out: the cloud turns see-through from the middle as it dies.
        alpha = alpha * (1.0 - 0.55 * ((t - 0.55) / 0.45) * va.smooth_band(np.hypot(x, y) - 0.35, 0.3))
    lit = va.smooth_band(sdf(0.07, 0.09) + 0.03, 1.5 * px(size))
    shadow = 1.0 - va.smooth_band(sdf(-0.06, -0.08) + 0.02, 1.5 * px(size))
    value = 0.62 + 0.22 * lit - 0.16 * shadow * (1 - lit)
    return value, alpha


def ember(seed, size=16):
    x, y = va.grid(size)
    rng = np.random.default_rng(seed)
    # A small diamond/teardrop with a bright heart.
    sx = 0.55 + rng.random() * 0.2
    d = np.abs(x) / sx + np.abs(y + 0.1 * rng.random()) / 0.85 - 1.0
    alpha = va.smooth_band(d * 0.6, 1.2 * px(size))
    core = va.smooth_band(d * 0.6 + 0.22, 1.2 * px(size))
    return 0.7 + 0.3 * core, alpha


def spark(seed, size=32):
    """A horizontal streak along U: thin, tapered, white-hot centre line."""
    x, y = va.grid(size)
    taper = np.clip(1.0 - np.abs(x) ** 1.6, 0, 1)
    width = 0.20 * taper + 0.01
    d = np.abs(y) - width
    alpha = va.smooth_band(d, 1.5 * px(size)) * np.clip(1.25 - np.abs(x), 0, 1)
    core = va.smooth_band(np.abs(y) - width * 0.4, 1.2 * px(size))
    return 0.75 + 0.25 * core, alpha


def flash(seed, size=64):
    """A starburst: a round core and sharp rays of uneven length."""
    x, y = va.grid(size)
    rng = np.random.default_rng(seed)
    r = np.hypot(x, y)
    ang = np.arctan2(y, x)
    rays = 7 + seed % 3
    phase = rng.random() * 2 * math.pi
    lengths = 0.6 + 0.35 * rng.random(rays)
    k = ((ang + phase) % (2 * math.pi)) / (2 * math.pi) * rays
    idx = np.floor(k).astype(int) % rays
    frac = k - np.floor(k)
    spike = np.abs(frac - 0.5) * 2  # 0 on a ray's axis, 1 between rays
    ray_r = lengths[idx] * (1.0 - spike) ** 3.0
    d_rays = r - np.maximum(ray_r, 0.0)
    d_core = r - 0.30
    d = np.minimum(d_rays, d_core)
    alpha = va.smooth_band(d, 1.5 * px(size))
    core = va.smooth_band(r - 0.2, 1.5 * px(size))
    return 0.75 + 0.25 * core, alpha


def spray(seed, size=32):
    """A loose cluster of droplets, each with a highlight."""
    x, y = va.grid(size)
    rng = np.random.default_rng(seed)
    d = np.full(x.shape, 1e9)
    hi = np.full(x.shape, 1e9)
    for _ in range(5 + seed % 3):
        cx, cy = (rng.random() - 0.5) * 1.3, (rng.random() - 0.5) * 1.3
        r = 0.10 + rng.random() * 0.16
        d = np.minimum(d, va.circle_sdf(x, y, cx, cy, r))
        hi = np.minimum(hi, va.circle_sdf(x, y, cx - r * 0.35, cy - r * 0.35, r * 0.3))
    alpha = va.smooth_band(d, 1.3 * px(size))
    value = 0.7 + 0.3 * va.smooth_band(hi, 1.3 * px(size))
    return value, alpha


def blob(seed, size=32):
    """One big solid water blob: a wobbly round body in three flat tones (body, lobe, bright edge)."""
    x, y = va.grid(size)
    rng = np.random.default_rng(seed)
    ang = np.arctan2(y, x)
    wob = 1.0 + 0.07 * np.sin(ang * 3 + rng.random() * 6.28) + 0.05 * np.sin(ang * 5 + rng.random() * 6.28)
    r = np.hypot(x, y)
    d = r - 0.82 * wob
    alpha = va.smooth_band(d, 1.0 * px(size))
    edge = va.smooth_band(d + 0.14, 1.0 * px(size))
    lobe = va.smooth_band(np.hypot(x + 0.22, y + 0.22) - 0.38, 1.0 * px(size))
    value = 0.62 + 0.20 * lobe + 0.18 * (1.0 - edge)
    return np.clip(value, 0, 1), alpha


def mist(seed, size=64):
    """A soft drifting wisp: two flat bands with a soft outer edge."""
    x, y = va.grid(size)
    rng = np.random.default_rng(seed)
    n = va.periodic_noise(size, size, 4, 4, seed, octaves=3)
    r = np.hypot(x * (1.0 + 0.3 * rng.random()), y * 1.3)
    d = r - 0.75 + (n - 0.5) * 0.5
    alpha = va.smooth_band(d, 10 * px(size)) * 0.85
    inner = va.smooth_band(d + 0.25, 6 * px(size))
    return 0.7 + 0.3 * inner, alpha


def dust(seed, size=32):
    """A small earthy puff with a speckled rim."""
    x, y = va.grid(size)
    rng = np.random.default_rng(seed)
    d = np.full(x.shape, 1e9)
    for _ in range(5):
        cx, cy = (rng.random() - 0.5) * 0.7, (rng.random() - 0.5) * 0.6
        d = va.smin(d, va.circle_sdf(x, y, cx, cy, 0.25 + rng.random() * 0.15), 0.08)
    grain = va.periodic_noise(size, size, 8, 8, seed + 7, octaves=2)
    d = d + (grain - 0.5) * 0.18
    alpha = va.smooth_band(d, 1.5 * px(size))
    value = 0.6 + 0.3 * va.smooth_band(d + 0.12 + 0.15 * (x + y), 2 * px(size))
    return value, alpha


def debris(seed, size=16):
    """An angular rock chip: a random convex polygon with a lit face and a shaded face."""
    x, y = va.grid(size)
    rng = np.random.default_rng(seed)
    n = 5 + seed % 3
    angs = np.sort(rng.random(n) * 2 * math.pi)
    rad = 0.55 + rng.random(n) * 0.35
    d = np.full(x.shape, -1e9)
    pts = [(math.cos(a) * r, math.sin(a) * r) for a, r in zip(angs, rad)]
    for i in range(n):
        ax, ay = pts[i]
        bx, by = pts[(i + 1) % n]
        nx, ny = by - ay, -(bx - ax)
        ln = math.hypot(nx, ny)
        d = np.maximum(d, ((x - ax) * nx + (y - ay) * ny) / ln)
    alpha = va.smooth_band(d, 1.2 * px(size))
    lit = (x + y) < 0.1
    value = np.where(lit, 0.85, 0.55)
    return value, alpha


def wind(seed, size=64):
    """A thin curved streak (an air current line), thick in the middle, tapered ends."""
    x, y = va.grid(size)
    rng = np.random.default_rng(seed)
    bend = 0.5 + rng.random() * 0.5
    curve = y - (bend * (x ** 2) - 0.3) * (1 if seed % 2 == 0 else -1)
    taper = np.clip(1.0 - np.abs(x) ** 2, 0, 1)
    d = np.abs(curve) - (0.07 * taper + 0.005)
    alpha = va.smooth_band(d, 1.3 * px(size)) * np.clip(1.2 - np.abs(x), 0, 1)
    return np.ones_like(x), alpha


def write_sheet(name, frames, preview_dir):
    names, paths = [], []
    for i, (value, alpha) in enumerate(frames):
        n = '%s_%02d' % (name, i)
        p = os.path.join(va.PARTICLE_DIR, n + '.png')
        va.save_rgba(p, value, alpha)
        names.append(n)
        paths.append(p)
    va.write_particle_json(name, names)
    if preview_dir:
        va.contact_sheet(paths, os.path.join(preview_dir, name + '.png'))
    return len(names)


def main():
    preview = sys.argv[1] if len(sys.argv) > 1 else None
    if preview:
        os.makedirs(preview, exist_ok=True)
    total = 0
    total += write_sheet('smoke', [smoke(i / 7, 300 + i) for i in range(8)], preview)
    total += write_sheet('ember', [ember(400 + i) for i in range(4)], preview)
    total += write_sheet('spark', [spark(500 + i) for i in range(2)], preview)
    total += write_sheet('flash', [flash(600 + i) for i in range(4)], preview)
    total += write_sheet('spray', [spray(700 + i) for i in range(4)], preview)
    total += write_sheet('blob', [blob(1200 + i) for i in range(4)], preview)
    total += write_sheet('mist', [mist(800 + i) for i in range(4)], preview)
    total += write_sheet('dust', [dust(900 + i) for i in range(4)], preview)
    total += write_sheet('debris', [debris(1000 + i) for i in range(6)], preview)
    total += write_sheet('wind', [wind(1100 + i) for i in range(4)], preview)
    print('wrote %d particle frames' % total)


if __name__ == '__main__':
    main()
