"""Wind textures for air's meshes and ribbons (AirLook on the VFX toolkit).

    python build_scripts/vfx/gen_wind_textures.py [preview.png]

Writes textures/vfx/wind_*.png (+ .mcmeta). Greyscale value + alpha like every toolkit texture; the
game tints it pale white-blue. Air is not light: the shader draws these with the WIND style (mostly
alpha-blended, almost no bloom), so the VALUE matters - a white core inside a darker blue-grey
feather is what lets a wind band read both against a bright sky and against a pale stone floor
(the dark feather outlines it, like the show's drawn wind lines). Original procedural art.

Axis conventions (match WindPainter / the Java mesh builders in primitive/vfx):
- wind_band: tiles in U and V. Long, broken streaks running mostly along U (the way round a shell
  or cone) with a slight tilt, so a spinning shell reads as swirling bands, never a solid skin.
- wind_flow: wind_band turned a quarter (streaks along V): cones, whose V runs along the length.
- wind_strip: U along a ribbon (tiles), V across it (soft edges at 0 and 1): a few parallel wind
  lines with gaps, not a sheet.
- wind_crescent: U along the arc, V = 0 inner, 1 outer: a crisp bright cutting edge on the outside
  and thinner streaks trailing inward.
- wind_ring: U around, V = 0 inner, 1 outer: a bright leading edge with broken streaks behind it.
- wind_swirl: a clamped billboard: three curling arms spiralling into a soft eye (a ball's core, a
  puff of air).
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


def streak_profile(dist, core_w, feather_w):
    """Across one wind line: (alpha, value). A crisp white core inside a darker, softer feather."""
    core = np.clip(0.5 - (dist - core_w) / (0.6 * np.asarray(core_w) + 1e-6), 0.0, 1.0)
    feather = np.exp(-(dist / feather_w) ** 2)
    alpha = np.clip(core * 0.95 + feather * 0.55, 0, 1)
    value = 0.30 + 0.70 * core
    return alpha, value


def wind_band():
    """Tileable swirling bands: broken streaks mostly along U, gently tilted and warped."""
    w = h = 128
    x = (np.arange(w) + 0.5) / w
    y = (np.arange(h) + 0.5) / h
    xx, yy = np.meshgrid(x, y)
    warp = va.periodic_noise(w, h, 3, 3, 71, octaves=3)
    breaks = va.periodic_noise(w, h, 6, 4, 72, octaves=3, persistence=0.6)
    alpha = np.zeros((h, w))
    value = np.zeros((h, w))
    # Three families of lines (different spacing and tilt) so the pattern never looks ruled.
    for k, (lines, tilt, wid, seed) in enumerate([(4, 1, 0.022, 73), (3, 1, 0.016, 74), (5, 0, 0.012, 75)]):
        phase = (yy * lines + tilt * xx + 0.35 * warp + 0.17 * k) % 1.0
        dist = np.abs(phase - 0.5) / lines  # in V units
        a, v = streak_profile(dist, wid, wid * 2.6)
        # Broken into long dashes: each line fades in and out along U.
        dash = va.periodic_noise(w, h, 4 + k, lines, seed, octaves=2)
        keep = va.smoothstep(0.38, 0.62, 0.6 * dash + 0.4 * breaks)
        a = a * keep
        take = a > alpha
        value = np.where(take, v, value)
        alpha = np.maximum(alpha, a)
    save('wind_flow', value.T.copy(), alpha.T.copy())
    return save('wind_band', value, alpha)


def wind_strip():
    """A ribbon of wind: four thin parallel lines with gaps, soft at both edges."""
    w, h = 256, 64
    x = (np.arange(w) + 0.5) / w
    v = (np.arange(h) + 0.5) / h
    xx, vv = np.meshgrid(x, v)
    alpha = np.zeros((h, w))
    value = np.zeros((h, w))
    for k, (centre, wid, seed) in enumerate([(0.5, 0.05, 81), (0.3, 0.03, 82), (0.7, 0.035, 83), (0.15, 0.02, 84),
                                             (0.86, 0.02, 85)]):
        wob = 0.04 * (va.periodic_noise(w, h, 3, 1, seed, octaves=2) - 0.5)
        dist = np.abs(vv - centre - wob)
        a, val = streak_profile(dist, wid, wid * 2.4)
        dash = va.periodic_noise(w, h, 5 + k, 1, seed + 10, octaves=2)
        keep = va.smoothstep(0.30, 0.55, dash) if k else va.smoothstep(0.2, 0.4, dash)
        a = a * keep
        take = a > alpha
        value = np.where(take, val, value)
        alpha = np.maximum(alpha, a)
    alpha *= va.smoothstep(0.0, 0.1, vv) * va.smoothstep(1.0, 0.9, vv)
    return save('wind_strip', value, alpha)


def wind_crescent():
    """A wind blade: a crisp white outer edge, thinner broken streaks trailing toward the inside."""
    w, h = 256, 64
    x = (np.arange(w) + 0.5) / w
    v = (np.arange(h) + 0.5) / h
    xx, vv = np.meshgrid(x, v)
    edge_a, edge_v = streak_profile(np.abs(vv - 0.84), 0.06, 0.12)
    alpha = edge_a.copy()
    value = edge_v.copy()
    for k, (centre, wid, seed) in enumerate([(0.62, 0.03, 91), (0.42, 0.025, 92), (0.24, 0.02, 93)]):
        dist = np.abs(vv - centre)
        a, val = streak_profile(dist, wid, wid * 2.5)
        dash = va.periodic_noise(w, h, 4 + 2 * k, 1, seed, octaves=2)
        a = a * va.smoothstep(0.3 + 0.08 * k, 0.55 + 0.08 * k, dash) * (0.9 - 0.15 * k)
        take = a > alpha
        value = np.where(take, val, value)
        alpha = np.maximum(alpha, a)
    alpha *= va.smoothstep(1.0, 0.95, vv)
    return save('wind_crescent', value, alpha)


def wind_ring():
    """A compressed shock ring: a bright leading edge (outer) and broken streaks behind it."""
    w, h = 256, 32
    x = (np.arange(w) + 0.5) / w
    v = (np.arange(h) + 0.5) / h
    xx, vv = np.meshgrid(x, v)
    edge_a, edge_v = streak_profile(np.abs(vv - 0.82), 0.05, 0.1)
    alpha, value = edge_a.copy(), edge_v.copy()
    for k, (centre, wid, seed) in enumerate([(0.55, 0.035, 101), (0.3, 0.03, 102)]):
        a, val = streak_profile(np.abs(vv - centre), wid, wid * 2.5)
        dash = va.periodic_noise(w, h, 10 + 4 * k, 1, seed, octaves=2)
        a = a * va.smoothstep(0.35, 0.6, dash) * (0.85 - 0.2 * k)
        take = a > alpha
        value = np.where(take, val, value)
        alpha = np.maximum(alpha, a)
    alpha *= va.smoothstep(1.0, 0.94, vv)
    return save('wind_ring', value, alpha)


def wind_swirl():
    """Three curling arms spiralling into a soft eye (clamped billboard)."""
    n = 128
    px, py = va.grid(n)
    r = np.hypot(px, py)
    th = np.arctan2(py, px)
    alpha = np.zeros((n, n))
    value = np.zeros((n, n))
    arms = 3
    for k in range(arms):
        # log spiral: theta = a * ln(r) + offset; distance measured in angle, converted to arc length
        target = (th - 2.2 * np.log(np.maximum(r, 1e-3)) - k * 2 * math.pi / arms) % (2 * math.pi)
        dang = np.minimum(target, 2 * math.pi - target)
        dist = dang * np.maximum(r, 0.05) * 0.5
        wid = 0.02 + 0.05 * r * (1 - r)
        a, val = streak_profile(dist, wid, wid * 2.4)
        a *= va.smoothstep(0.98, 0.75, r) * va.smoothstep(0.05, 0.25, r)
        take = a > alpha
        value = np.where(take, val, value)
        alpha = np.maximum(alpha, a)
    eye = np.exp(-(r / 0.22) ** 2) * 0.35
    value = np.where(eye > alpha, 0.85, value)
    alpha = np.maximum(alpha, eye)
    return save('wind_swirl', value, alpha, clamp=True)


def preview(paths, out_path, scale=3):
    """Each texture tinted white-blue and composited like the WIND style (premultiplied, opacity 0.65)
    over a sky and over a stone grey, upscaled. Not shipped."""
    tint = np.array([0.88, 0.94, 1.0])
    rows = []
    for p in paths:
        im = Image.open(p).convert('RGBA')
        if im.width > 256:
            im = im.crop((0, 0, 256, im.height))
        a = np.asarray(im).astype(np.float64) / 255
        val, al = a[..., 0], a[..., 3]
        tiles = []
        for bg in ([0.62, 0.74, 0.98], [0.55, 0.55, 0.55], [0.35, 0.5, 0.25]):
            bgc = np.ones(val.shape + (3,)) * np.array(bg)
            src = tint[None, None, :] * val[..., None] * al[..., None]
            out = src + bgc * (1 - 0.65 * al[..., None])
            tiles.append(np.clip(out, 0, 1))
        row = np.concatenate(tiles, axis=1)
        rows.append(Image.fromarray((row * 255).astype(np.uint8)).resize((row.shape[1] * scale, row.shape[0] * scale),
                                                                         Image.NEAREST))
    W = max(r.width for r in rows)
    H = sum(r.height + 6 for r in rows)
    sheet = Image.new('RGB', (W, H), (20, 20, 24))
    y = 0
    for r in rows:
        sheet.paste(r, (0, y))
        y += r.height + 6
    sheet.save(out_path)


def main():
    os.makedirs(OUT, exist_ok=True)
    paths = [wind_band(), wind_strip(), wind_crescent(), wind_ring(), wind_swirl()]
    if len(sys.argv) > 1:
        preview(paths, sys.argv[1])
    print('wrote %d wind textures' % len(paths))


if __name__ == '__main__':
    main()
