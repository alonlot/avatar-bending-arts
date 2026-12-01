"""An orbit flythrough of a big template rendered as tiles (see air_nbt.write_tiles, R-AW-TILES).

Each tile is meshed ONCE in its own page; every frame is then redrawn from the page's renderer with
that frame's camera (no re-mesh), saved, and the tiles of each frame are composited far-to-near.
Frames go to build/air_preview/orbit_<name>/, the MP4 to --out.

    python build_scripts/air/render_tiles_orbit.py hanging_full --out DIR --frames 48 \
        --yaw0 -0.2 --yaw1 1.6 --pitch -0.35 --dist 150 [--w 1280 --h 720 --fps 12]

Needs the tiles exported first (export_assets.py build/air_preview/<name>__t*.nbt ...).
"""
import argparse
import base64
import json
import math
import os
import subprocess
import sys
import time

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
PREVIEW_DIR = os.path.join(ROOT, 'build', 'air_preview')
TEXTURED = os.path.join(ROOT, '.claude', 'skills', 'rendering-minecraft-structures', 'textured')
BG = (14, 14, 18)
sys.path.insert(0, os.path.join(ROOT, 'build_scripts'))
import render_textured as rt  # noqa: E402  (CHROME, CHROME_ARGS, _free_port, _wait_for_server)

DRAW = """([yaw, pitch, dist, cx, cy, cz]) => {
  const gl = window.__gl, r = window.__renderer, mat4 = window.glMatrix.mat4;
  const m = mat4.create();
  mat4.translate(m, m, [0, 0, -dist]);
  mat4.rotateX(m, m, pitch);
  mat4.rotateY(m, m, yaw);
  mat4.translate(m, m, [-cx, -cy, -cz]);
  gl.viewport(0, 0, gl.canvas.width, gl.canvas.height);
  gl.clearColor(0.055, 0.055, 0.07, 1);
  gl.clear(gl.COLOR_BUFFER_BIT | gl.DEPTH_BUFFER_BIT);
  r.drawStructure(m);
  gl.finish();
  return gl.canvas.toDataURL('image/png');
}"""


def depth(centre, size, yaw, pitch):
    x, y, z = (centre[0] - size[0] / 2.0, centre[1] - size[1] / 2.0, centre[2] - size[2] / 2.0)
    zr = -x * math.sin(yaw) + z * math.cos(yaw)
    return y * math.sin(pitch) + zr * math.cos(pitch)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('name')
    ap.add_argument('--out', required=True)
    ap.add_argument('--frames', type=int, default=48)
    ap.add_argument('--yaw0', type=float, default=0.0)
    ap.add_argument('--yaw1', type=float, default=2 * math.pi)
    ap.add_argument('--pitch', type=float, default=-0.35)
    ap.add_argument('--dist', type=float)
    ap.add_argument('--w', type=int, default=1280)
    ap.add_argument('--h', type=int, default=720)
    ap.add_argument('--fps', type=int, default=12)
    args = ap.parse_args()
    from playwright.sync_api import sync_playwright

    meta = json.load(open(os.path.join(PREVIEW_DIR, args.name + '__tiles.json')))
    size = meta['size']
    dist = args.dist or max(size) * 0.85
    frames_dir = os.path.join(PREVIEW_DIR, 'orbit_' + args.name)
    os.makedirs(frames_dir, exist_ok=True)
    yaws = [args.yaw0 + (args.yaw1 - args.yaw0) * i / max(1, args.frames - 1) for i in range(args.frames)]

    port = rt._free_port(8761)
    server = subprocess.Popen([sys.executable, os.path.join(TEXTURED, 'serve.py'),
                               os.path.join(TEXTURED, 'build'), str(port)],
                              stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    try:
        rt._wait_for_server(port, server)
        with sync_playwright() as pw:
            launch = dict(headless=True, args=rt.CHROME_ARGS)
            if os.path.isfile(rt.CHROME):
                launch['executable_path'] = rt.CHROME
            browser = pw.chromium.launch(**launch)
            for t in meta['tiles']:
                ox, oy, oz = t['origin']
                c = (size[0] / 2.0 - ox, size[1] / 2.0 - oy, size[2] / 2.0 - oz)
                page = browser.new_page()
                page.goto('http://127.0.0.1:%d/?nbt=%s.nbt&w=%d&h=%d' % (port, t['name'], args.w, args.h))
                page.wait_for_function('window.__ready === "ok" || window.__ready === "error"', timeout=300000)
                page.evaluate('window.glMatrix = window.glMatrix || glMatrix')
                for i, yaw in enumerate(yaws):
                    data = page.evaluate(DRAW, [yaw, args.pitch, dist, c[0], c[1], c[2]])
                    with open(os.path.join(frames_dir, '%s_%04d.png' % (t['name'], i)), 'wb') as fh:
                        fh.write(base64.b64decode(data.split(',', 1)[1]))
                page.close()
                print('tile', t['name'], 'done', flush=True)
            browser.close()
    finally:
        server.terminate()
    for i, yaw in enumerate(yaws):
        out = Image.new('RGBA', (args.w, args.h), BG + (255,))
        for t in sorted(meta['tiles'], key=lambda t: depth(t['centre'], size, yaw, args.pitch)):
            im = Image.open(os.path.join(frames_dir, '%s_%04d.png' % (t['name'], i))).convert('RGBA')
            a = np.asarray(im).copy()
            bg = (np.abs(a[..., 0].astype(int) - BG[0]) <= 2) & (np.abs(a[..., 1].astype(int) - BG[1]) <= 2) \
                & (np.abs(a[..., 2].astype(int) - BG[2]) <= 2)
            a[bg, 3] = 0
            im = Image.fromarray(a, 'RGBA')
            out.alpha_composite(im)
        out.convert('RGB').save(os.path.join(frames_dir, 'frame_%04d.png' % i))
    os.makedirs(args.out, exist_ok=True)
    mp4 = os.path.join(args.out, args.name + '_orbit.mp4')
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-framerate', str(args.fps), '-i',
                    os.path.join(frames_dir, 'frame_%04d.png'), '-c:v', 'libx264', '-pix_fmt', 'yuv420p',
                    '-crf', '23', mp4], check=True)
    print('orbit ->', mp4)


if __name__ == '__main__':
    main()
