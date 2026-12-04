"""Lava crust textures (original procedural art): plates of dark crust with glowing cracks between them.

    python build_scripts/vfx/gen_lava_textures.py [preview.png]

Writes textures/vfx/lava_crust.png (opaque plates, greyscale, tinted dark red-brown in game),
lava_crack.png (the wide glow of the cracks, alpha = crack mask) and lava_crack_core.png (the thin hot
centre line). All three share ONE Voronoi cell layout (periodic, so they tile and can scroll), which is
what lets the client lay the crack layers exactly over the plate edges: cells are the plates, cell
borders are the cracks. Value + alpha like every other vfx texture; the colour comes from the painter
(crust ~#5a1e10, cracks ~#ff7a10, core ~#ffb020).
"""

import os
import sys

import numpy as np

import vfxart as va

OUT = va.VFX_DIR
SIZE = 256
CELLS = 6


def voronoi(size=SIZE, cells=CELLS, seed=7):
    """Periodic Voronoi: (F2 - F1 border distance in cell units, per-cell random id) for every pixel."""
    rng = np.random.default_rng(seed)
    pts = (np.stack(np.meshgrid(np.arange(cells), np.arange(cells)), -1) + 0.2 + 0.6 * rng.random((cells, cells, 2)))
    ids = rng.random((cells, cells))
    ys, xs = np.mgrid[0:size, 0:size]
    px = (xs + 0.5) / size * cells
    py = (ys + 0.5) / size * cells
    best = np.full((size, size), 1e9)
    second = np.full((size, size), 1e9)
    bid = np.zeros((size, size))
    for cy in range(cells):
        for cx in range(cells):
            for oy in (-cells, 0, cells):
                for ox in (-cells, 0, cells):
                    qx, qy = pts[cy, cx, 0] + ox, pts[cy, cx, 1] + oy
                    d = np.hypot(px - qx, py - qy)
                    closer = d < best
                    second = np.where(closer, best, np.minimum(second, d))
                    bid = np.where(closer, ids[cy, cx], bid)
                    best = np.where(closer, d, best)
    return second - best, bid


def save(name, value, alpha):
    path = os.path.join(OUT, name + '.png')
    va.save_rgba(path, value, alpha)
    va.write_mcmeta(path, blur=True, clamp=False)
    return path


def textures():
    edge, bid = voronoi()
    wobble = va.periodic_noise(SIZE, SIZE, 8, 8, 91, octaves=3)
    # Crack width varies along its length and a few borders nearly close, so the network reads as torn
    # rock, not a clean grid.
    width = 0.05 + 0.10 * wobble
    crack = 1 - va.smoothstep(width * 0.55, width, edge)
    core = 1 - va.smoothstep(width * 0.12, width * 0.34, edge)
    # Plates: three cel steps of dark, slightly lighter towards the middle, darker at the cracks.
    grain = va.periodic_noise(SIZE, SIZE, 16, 16, 92, octaves=3)
    v = 0.66 + 0.2 * bid + 0.14 * grain
    v = v * (0.72 + 0.28 * va.smoothstep(0.04, 0.4, edge))
    v = va.posterize(np.clip((v - 0.5) / 0.5, 0, 1), 4, 0.15) * 0.4 + 0.6
    return v, crack, core


def main():
    os.makedirs(OUT, exist_ok=True)
    v, crack, core = textures()
    paths = [save('lava_crust', v, np.ones_like(v)),
             save('lava_crack', np.ones_like(crack), crack),
             save('lava_crack_core', np.ones_like(core), core)]
    if len(sys.argv) > 1:
        from PIL import Image
        base = np.stack([v * np.array([0.9])[0]] * 3, -1) * np.array([0.35, 0.12, 0.06]) / 0.35 * 0.35
        img = base.copy()
        for m, col in ((crack, (1.0, 0.48, 0.06)), (core, (1.0, 0.69, 0.13))):
            img = img * (1 - m[..., None]) + m[..., None] * np.array(col)
        Image.fromarray((np.clip(img, 0, 1) * 255).astype(np.uint8)).save(sys.argv[1])
    print('wrote %d lava textures' % len(paths))


if __name__ == '__main__':
    main()
