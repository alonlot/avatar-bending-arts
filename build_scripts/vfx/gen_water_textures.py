"""Textures for water's look on the VFX engine (ribbons and decals).

    python build_scripts/vfx/gen_water_textures.py [preview.png]

Writes textures/vfx/{strip_water,strip_foam,decal_wet}.png (+ .mcmeta). Greyscale value + alpha like
every other mesh texture (the game tints them with the colour ramp); all art is original and
procedural. Axis conventions as in gen_mesh_textures.py: strip_*: U along the ribbon (tiles, scrolls),
V across it (0 and 1 are the soft edges).

- strip_water: flowing water seen from the side - a body with lengthwise current lines, darker
  troughs, bright wave crests and a few bubbles; soft edges. Tinted blue it is the stream, the
  whip, the lash; scrolled along U it reads as moving water.
- strip_foam: only the lacy foam on the very edge and sparse flecks inside; white in game.
- decal_wet: a blobby dark wet patch left on a block where water struck (clamped, transparent edge).
"""

import math
import os
import sys

import numpy as np
from PIL import Image

import vfxart as va

OUT = va.VFX_DIR


def save(name, value, alpha, clamp=False):
    path = os.path.join(OUT, name + '.png')
    va.save_rgba(path, value, alpha)
    va.write_mcmeta(path, blur=True, clamp=clamp)
    return path


def strip_water():
    w, h = 256, 64
    v = (np.arange(h) + 0.5) / h
    vv = np.abs(v[:, None] - 0.5) * 2  # 0 centre, 1 edge
    vv = np.tile(vv, (1, w))
    vcoord = np.tile(((np.arange(h) + 0.5) / h)[:, None], (1, w))
    ucoord = np.tile(((np.arange(w) + 0.5) / w)[None, :], (h, 1))
    # Current lines: long streaks along U, warped by noise.
    n1 = va.periodic_noise(w, h, 4, 10, 301, octaves=3, persistence=0.5)
    n2 = va.periodic_noise(w, h, 8, 5, 302, octaves=2)
    lines = 0.5 + 0.5 * np.sin(2 * math.pi * (vcoord * 5.0 + 0.9 * n1))
    crest = va.smoothstep(0.78, 0.97, 0.6 * lines + 0.4 * n2)
    trough = va.smoothstep(0.35, 0.05, 0.7 * lines + 0.3 * n1)
    # A travelling swell: a soft diagonal band that brightens the body.
    swell = 0.5 + 0.5 * np.sin(2 * math.pi * (ucoord * 3.0 + vcoord * 0.6))
    value = 0.62 + 0.30 * crest - 0.22 * trough + 0.08 * swell
    # Bubbles: small bright rings.
    rng = np.random.default_rng(303)
    for _ in range(26):
        cx, cy = rng.random(), 0.2 + 0.6 * rng.random()
        r = 0.008 + 0.012 * rng.random()
        dx = np.minimum(np.abs(ucoord - cx), 1 - np.abs(ucoord - cx)) * (w / h)
        d = np.hypot(dx, vcoord - cy) - r * (w / h) * 0.6
        value = np.maximum(value, 0.95 * va.smooth_band(np.abs(d) - 0.004, 0.006))
    edge_wobble = 0.06 * (va.periodic_noise(w, h, 10, 1, 304, octaves=2)[0:1, :] - 0.5)
    alpha = va.smoothstep(1.0, 0.72, vv + edge_wobble)
    return save('strip_water', value, alpha)


def strip_foam():
    w, h = 256, 64
    v = (np.arange(h) + 0.5) / h
    vv = np.abs(v[:, None] - 0.5) * 2
    vv = np.tile(vv, (1, w))
    n = va.periodic_noise(w, h, 32, 10, 311, octaves=3, persistence=0.55)
    n2 = va.periodic_noise(w, h, 64, 20, 312, octaves=2)
    # Lacy band hugging the edge, broken up by noise; flecks scattered inside.
    band = va.smoothstep(0.55, 0.8, vv) * va.smoothstep(1.02, 0.92, vv)
    lace = va.smoothstep(0.42, 0.6, 0.65 * n + 0.35 * n2)
    fleck = va.smoothstep(0.72, 0.8, n2) * va.smoothstep(0.9, 0.2, vv) * 0.7
    alpha = np.clip(band * lace + fleck, 0, 1)
    value = 0.88 + 0.12 * n
    return save('strip_foam', value, alpha)


def decal_wet():
    size = 128
    x, y = va.grid(size)
    r = np.hypot(x, y)
    ang = np.arctan2(y, x)
    n = va.periodic_noise(size, size, 5, 5, 321, octaves=4)
    rim = 0.55 + 0.14 * np.sin(ang * 5 + 1) * np.sin(ang * 3) + 0.22 * (n - 0.5)
    d = r - rim
    alpha = va.smooth_band(d, 10.0 / size) * 0.55
    rng = np.random.default_rng(322)
    for _ in range(18):
        a = rng.random() * 2 * math.pi
        rr = 0.62 + rng.random() * 0.3
        dot = va.circle_sdf(x, y, math.cos(a) * rr, math.sin(a) * rr, 0.02 + rng.random() * 0.05)
        alpha = np.maximum(alpha, va.smooth_band(dot, 4.0 / size) * 0.5)
    alpha = alpha * va.smoothstep(1.0, 0.9, np.maximum(np.abs(x), np.abs(y)))
    value = 0.55 + 0.25 * (1 - r) + 0.1 * n
    return save('decal_wet', value, alpha, clamp=True)


def main():
    os.makedirs(OUT, exist_ok=True)
    paths = [strip_water(), strip_foam(), decal_wet()]
    if len(sys.argv) > 1:
        sheet = Image.new('RGB', (512, 3 * 140), (28, 60, 120))
        for i, p in enumerate(paths):
            im = Image.open(p).convert('RGBA').resize((512, 128))
            tint = Image.new('RGBA', im.size, (60, 130, 255, 255)) if i == 0 else Image.new('RGBA', im.size, (255, 255, 255, 255))
            arr = np.asarray(im).astype(np.float64) / 255
            col = np.asarray(tint).astype(np.float64) / 255
            rgb = arr[..., 0:1] * col[..., :3]
            layer = Image.fromarray((np.dstack([rgb, arr[..., 3:4]]) * 255).astype(np.uint8), 'RGBA')
            sheet.paste(layer, (0, i * 140 + 6), layer)
        sheet.save(sys.argv[1])
    print('wrote %d water textures' % len(paths))


if __name__ == '__main__':
    main()
