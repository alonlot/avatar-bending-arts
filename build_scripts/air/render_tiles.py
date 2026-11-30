"""Composite a tiled textured render (see air_nbt.write_tiles) into one image.

Every tile is cropped to its own bounds and rendered with the viewer's `centre` parameter set\nto the whole build's middle in tile-local coordinates, so all tiles share one camera. Tiles
are vertical columns on a grid, so drawing them far-to-near (painter's order by view depth of the
tile centre) is exact. The viewer's clear colour (14, 14, 18) is keyed out as transparency.

    python build_scripts/air/render_tiles.py summit_full --out DIR --yaw 0.7 --pitch 0.45 \
        [--w 1600 --h 1000 --dist N --suffix _a]

Needs the tiles exported first (export_assets.py build/air_preview/<name>__t*.nbt ...).
"""
import argparse
import json
import math
import os
import subprocess
import sys

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
PREVIEW_DIR = os.path.join(ROOT, 'build', 'air_preview')
BG = (14, 14, 18)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('name')
    ap.add_argument('--out', required=True)
    ap.add_argument('--yaw', type=float, default=0.7)
    ap.add_argument('--pitch', type=float, default=0.45)
    ap.add_argument('--dist', type=float)
    ap.add_argument('--w', type=int, default=1600)
    ap.add_argument('--h', type=int, default=1000)
    ap.add_argument('--suffix', default='')
    args = ap.parse_args()
    meta = json.load(open(os.path.join(PREVIEW_DIR, args.name + '__tiles.json')))
    sx, sy, sz = meta['size']
    tmp = os.path.join(PREVIEW_DIR, 'tile_renders')
    os.makedirs(tmp, exist_ok=True)
    dist = args.dist or max(sx, sy, sz) * 0.85
    for t in meta['tiles']:
        ox, oy, oz = t['origin']
        centre = '%g,%g,%g' % (sx / 2.0 - ox, sy / 2.0 - oy, sz / 2.0 - oz)
        cmd = [sys.executable, os.path.join(ROOT, 'build_scripts', 'render_textured.py'),
               t['name'] + '.nbt', '--out', tmp, '--yaw', str(args.yaw), '--pitch', str(args.pitch),
               '--w', str(args.w), '--h', str(args.h), '--dist', str(dist), '--centre=' + centre]
        r = subprocess.run(cmd, capture_output=True, text=True)
        print((r.stdout.strip().splitlines() or ['?'])[-1][:120])

    def depth(t):
        x, y, z = (t['centre'][0] - sx / 2.0, t['centre'][1] - sy / 2.0, t['centre'][2] - sz / 2.0)
        a, p = args.yaw, args.pitch
        zr = -x * math.sin(a) + z * math.cos(a)
        return y * math.sin(p) + zr * math.cos(p)   # view-space z: more negative is farther

    out = Image.new('RGBA', (args.w, args.h), BG + (255,))
    for t in sorted(meta['tiles'], key=depth):
        path = os.path.join(tmp, t['name'] + '.png')
        if not os.path.exists(path):
            print('missing tile render', path)
            continue
        im = Image.open(path).convert('RGBA')
        a = np.asarray(im).copy()
        bg = (np.abs(a[..., 0].astype(int) - BG[0]) <= 2) & (np.abs(a[..., 1].astype(int) - BG[1]) <= 2) \
            & (np.abs(a[..., 2].astype(int) - BG[2]) <= 2)
        a[bg, 3] = 0
        im = Image.fromarray(a, 'RGBA')
        out.alpha_composite(im)
    os.makedirs(args.out, exist_ok=True)
    dest = os.path.join(args.out, args.name + args.suffix + '.png')
    out.convert('RGB').save(dest)
    print('composite ->', dest)


if __name__ == '__main__':
    main()
