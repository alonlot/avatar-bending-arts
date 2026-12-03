"""Generates the air particle frames (Plan 4B Task 4): wind wisps, wind streaks, vortex swirls, dust.

    python build_scripts/air/gen_air_sprites.py [--preview OUT.png]

Writes src/main/resources/assets/avatarbending/textures/particle/air_<kind>_<i>.png (32x32 each,
one file per frame; the particle picks its frame by age through setSpriteFromAge) and the matching
particles/air_<kind>.json. All art is procedural and original.

Pixels are greyscale: a bright core and a slightly darker rim (so pale air still reads against a
pale sky), alpha carrying the shape. All colour comes from the emitter's ramp at runtime
(src/main/java/com/avatarbending/primitive/air/AirRamps.java).

Frame orientation contract (AirParticle relies on it): STREAK and SWIRL are drawn ALONG the
texture's horizontal axis, because the particle rolls its quad so that axis follows its velocity.
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
TEX = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending', 'textures', 'particle')
PART = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending', 'particles')
SIZE = 32
SS = 4                      # supersampling factor
N = SIZE * SS
RIM_LUMA = 0.62             # luminance at the faint edges; the core is 1.0

# Frame counts: keep in sync with vfx/air/AirSprite.frames().
FRAMES = {'wisp': 8, 'streak': 6, 'swirl': 6, 'dust': 4, 'cloud': 4}


def grid():
    c = (np.arange(N) + 0.5) / N * 2.0 - 1.0     # -1..1
    return np.meshgrid(c, c)                      # x right, y down


def stroke(points, widths, strength):
    """Soft stroke through a polyline: max over segments of a gaussian of distance / width."""
    x, y = grid()
    acc = np.zeros_like(x)
    for i in range(len(points) - 1):
        (ax, ay), (bx, by) = points[i], points[i + 1]
        w = 0.5 * (widths[i] + widths[i + 1])
        s = 0.5 * (strength[i] + strength[i + 1])
        dx, dy = bx - ax, by - ay
        l2 = dx * dx + dy * dy + 1e-12
        t = np.clip(((x - ax) * dx + (y - ay) * dy) / l2, 0.0, 1.0)
        px, py = ax + t * dx, ay + t * dy
        d2 = (x - px) ** 2 + (y - py) ** 2
        acc = np.maximum(acc, s * np.exp(-d2 / (w * w)))
    return acc


def noise(seed, scale):
    """Smooth value noise in 0..1 (bilinear upsampled random grid)."""
    rng = np.random.default_rng(seed)
    cells = max(2, int(scale))
    g = rng.random((cells + 1, cells + 1))
    img = Image.fromarray((g * 255).astype(np.uint8)).resize((N, N), Image.BICUBIC)
    return np.asarray(img, dtype=np.float64) / 255.0


def finish(alpha, core):
    """alpha, core in 0..1 at N x N -> 32x32 RGBA greyscale image."""
    alpha = np.clip(alpha, 0, 1)
    luma = RIM_LUMA + (1.0 - RIM_LUMA) * np.clip(core, 0, 1)
    rgba = np.zeros((N, N, 4))
    rgba[..., 0] = rgba[..., 1] = rgba[..., 2] = luma * alpha   # premultiply for clean downsampling
    rgba[..., 3] = alpha
    small = rgba.reshape(SIZE, SS, SIZE, SS, 4).mean(axis=(1, 3))
    a = small[..., 3:4]
    rgb = np.where(a > 1e-6, small[..., :3] / np.maximum(a, 1e-6), 1.0)
    out = np.concatenate([rgb, a], axis=-1)
    return Image.fromarray(np.round(np.clip(out, 0, 1) * 255).astype(np.uint8), 'RGBA')


def wisp(i, n):
    """A curled wisp: a tapering stroke rolling into a spiral; later frames curl tighter, thin and dissolve."""
    t = i / (n - 1)
    pts, ws, ss = [], [], []
    turns = 1.05 + 0.35 * t
    steps = 60
    for k in range(steps + 1):
        u = k / steps                                  # 0 = tail, 1 = curl centre
        ang = u * turns * 2 * math.pi
        r = 0.78 * (1.0 - u) ** 1.25 + 0.04
        cx, cy = 0.10 - 0.08 * t, 0.06
        pts.append((cx + r * math.cos(ang + 2.6), cy + r * math.sin(ang + 2.6) * 0.82))
        ws.append(0.045 + 0.14 * math.sin(math.pi * min(1.0, u * 1.25)) ** 0.7 * (1 - 0.35 * t))
        ss.append(min(1.0, 0.25 + 1.4 * u) * (1.0 - 0.55 * u ** 3))
    body = stroke(pts, ws, ss)
    # a faint second strand beside the first, like torn vapour
    pts2 = [(x * 0.82 - 0.06, y * 0.82 + 0.10) for x, y in pts[:40]]
    body = np.maximum(body, 0.45 * stroke(pts2, [w * 0.6 for w in ws[:40]], ss[:40]))
    breakup = noise(11 + i, 6 + 4 * t)
    alpha = body * (1.0 - 0.75 * t * breakup) * (1.0 - 0.45 * t)
    core = body ** 2
    return finish(alpha * 0.95, core)


def streak(i, n):
    """A wind streak: a long, thin, slightly bowed line tapered at both ends, plus a faint companion."""
    t = i / (n - 1)
    length = 0.80 + 0.12 * t
    def line(offset, bow, width, strength, phase):
        pts, ws, ss = [], [], []
        for k in range(41):
            u = k / 40
            x = -length + 2 * length * u
            y = offset + bow * (1 - (2 * u - 1) ** 2) + 0.02 * math.sin(6 * u + phase)
            pts.append((x, y))
            taper = math.sin(math.pi * u) ** 0.8
            ws.append(width * (0.25 + 0.75 * taper))
            ss.append(strength * taper * (0.55 + 0.45 * u))       # brighter toward the head (+x)
        return stroke(pts, ws, ss)
    w = 0.075 * (1 - 0.40 * t)
    body = line(0.0, -0.06, w, 1.0, 0.0)
    body = np.maximum(body, line(0.16, -0.04, w * 0.6, 0.45 * (1 - 0.5 * t), 1.7))
    body = np.maximum(body, line(-0.15, -0.07, w * 0.5, 0.30 * (1 - 0.6 * t), 3.1))
    alpha = body * (1.0 - 0.6 * t)
    return finish(alpha, body ** 1.5)


def swirl(i, n):
    """A vortex arc: a crescent segment of a circle (concave side down), thick in the middle."""
    t = i / (n - 1)
    radius = 0.95
    span = math.radians(110 + 25 * t)
    cx, cy = 0.0, 0.62                                   # circle centre below the arc
    pts, ws, ss = [], [], []
    for k in range(49):
        u = k / 48
        a = -math.pi / 2 - span / 2 + span * u           # around the top of the circle
        pts.append((cx + radius * math.cos(a), cy + radius * math.sin(a)))
        taper = math.sin(math.pi * u) ** 0.9
        ws.append((0.04 + 0.12 * taper) * (1 - 0.35 * t))
        ss.append(taper * (0.5 + 0.5 * u))
    body = stroke(pts, ws, ss)
    inner = [(cx + (radius - 0.2) * math.cos(-math.pi / 2 - span * 0.3 + span * 0.6 * k / 30),
              cy + (radius - 0.2) * math.sin(-math.pi / 2 - span * 0.3 + span * 0.6 * k / 30)) for k in range(31)]
    body = np.maximum(body, 0.4 * stroke(inner, [0.03] * 31, [math.sin(math.pi * k / 30) for k in range(31)]))
    breakup = noise(31 + i, 5)
    alpha = body * (1.0 - 0.5 * t) * (1.0 - 0.5 * t * breakup)
    return finish(alpha, body ** 2)


def dust(i, n):
    """A loose cluster of grit: a few soft motes that spread and thin over the frames."""
    t = i / (n - 1)
    rng = np.random.default_rng(77)
    x, y = grid()
    alpha = np.zeros_like(x)
    for k in range(9):
        ang = rng.random() * 2 * math.pi
        dist = (0.1 + 0.45 * rng.random()) * (0.55 + 0.7 * t)
        mx, my = dist * math.cos(ang), dist * math.sin(ang)
        r = (0.05 + 0.10 * rng.random()) * (1 + 0.6 * t)
        alpha = np.maximum(alpha, (0.6 + 0.4 * rng.random()) * np.exp(-((x - mx) ** 2 + (y - my) ** 2) / (r * r)))
    haze = np.exp(-(x * x + y * y) / (0.45 + 0.4 * t) ** 2) * 0.35
    grain = noise(91 + i, 14)
    alpha = np.maximum(alpha, haze) * (0.7 + 0.3 * grain) * (1.0 - 0.6 * t)
    return finish(alpha, alpha)


def cloud(i, n):
    """A soft round lumpy billow puff: bright core, darker lower-right shade (cel-shade tone), alpha fading
    to 0 at the edge. Frames are four different lumpy silhouettes, nearly opaque in the middle."""
    rng = np.random.default_rng(500 + i)
    CS, CSS = 128, 3          # the cloud is drawn big on screen: 128 px, 3x supersampled, so its edge is soft
    CN = CS * CSS
    g = (np.arange(CN) + 0.5) / CN * 2.0 - 1.0
    x, y = np.meshgrid(g, g)
    field = np.zeros_like(x)
    lobes = [(0.0, 0.0, 0.40)]
    for k in range(7):
        ang = (k + rng.random() * 0.7) / 7 * 2 * math.pi
        d = 0.40 + 0.14 * rng.random()
        lobes.append((d * math.cos(ang), d * math.sin(ang), 0.20 + 0.10 * rng.random()))
    for cx, cy, r in lobes:
        field += np.exp(-((x - cx) ** 2 + (y - cy) ** 2) / (r * r))
    t = np.clip((field - 0.62) / 0.30, 0, 1)
    alpha = t * t * (3 - 2 * t)
    shade = np.clip(((x + y) / math.sqrt(2) + 0.15) / 0.9, 0, 1)      # grows toward the lower right
    light = np.clip(1.0 - np.hypot(x + 0.18, y + 0.2) / 0.9, 0, 1)    # a bright core up and left
    luma = np.clip(0.97 - 0.34 * shade ** 1.3 - 0.10 * (1 - light), 0.5, 1.0)
    rgba = np.zeros((CN, CN, 4))
    rgba[..., 0] = rgba[..., 1] = rgba[..., 2] = luma * alpha
    rgba[..., 3] = alpha
    small = rgba.reshape(CS, CSS, CS, CSS, 4).mean(axis=(1, 3))
    a = small[..., 3:4]
    rgb = np.where(a > 1e-6, small[..., :3] / np.maximum(a, 1e-6), 1.0)
    out = np.concatenate([rgb, a], axis=-1)
    return Image.fromarray(np.round(np.clip(out, 0, 1) * 255).astype(np.uint8), 'RGBA')


MAKERS = {'wisp': wisp, 'streak': streak, 'swirl': swirl, 'dust': dust, 'cloud': cloud}


def main():
    os.makedirs(TEX, exist_ok=True)
    os.makedirs(PART, exist_ok=True)
    frames = {}
    for kind, n in FRAMES.items():
        names = []
        for i in range(n):
            img = MAKERS[kind](i, n)
            name = 'air_%s_%d' % (kind, i)
            img.save(os.path.join(TEX, name + '.png'))
            names.append('avatarbending:' + name)
            frames.setdefault(kind, []).append(img)
        with open(os.path.join(PART, 'air_%s.json' % kind), 'w', encoding='utf-8') as f:
            json.dump({'textures': names}, f, indent=2)
            f.write('\n')
        print('wrote air_%s (%d frames)' % (kind, n))
    if len(sys.argv) > 2 and sys.argv[1] == '--preview':
        # Every frame, 8x, over a sky-blue and a dark background, tinted by a pale air colour.
        scale = 8
        rows = len(FRAMES)
        cols = max(FRAMES.values())
        sheet = Image.new('RGB', (cols * SIZE * scale, rows * SIZE * scale * 2), (0, 0, 0))
        for r, kind in enumerate(FRAMES):
            tint = (0.74, 0.66, 0.52) if kind == 'dust' else (0.84, 0.83, 0.78) if kind == 'cloud' else (0.86, 0.92, 1.0)
            for c, img in enumerate(frames[kind]):
                for b, bg in enumerate([(135, 175, 225), (30, 34, 40)]):
                    big = img.resize((SIZE * scale, SIZE * scale), Image.NEAREST)
                    a = np.asarray(big, dtype=np.float64) / 255.0
                    base = np.ones((SIZE * scale, SIZE * scale, 3)) * np.array(bg) / 255.0
                    col = a[..., :3] * np.array(tint)
                    out = base * (1 - a[..., 3:4]) + col * a[..., 3:4]
                    tile = Image.fromarray(np.round(out * 255).astype(np.uint8), 'RGB')
                    sheet.paste(tile, (c * SIZE * scale, (r * 2 + b) * SIZE * scale))
        sheet.save(sys.argv[2])
        print('preview', sys.argv[2])


if __name__ == '__main__':
    main()
