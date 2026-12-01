"""Textures for the VFX meshes (orbs, ribbons, cones, shells, walls, crescents, bolts, decals).

    python build_scripts/vfx/gen_mesh_textures.py [preview.png]

Writes textures/vfx/*.png (+ .mcmeta: linear filtering; tiling textures repeat, decals clamp).
Greyscale value + alpha, tinted in game by the colour ramp; the shader whitens the top band.
Tileable textures are periodic so they can scroll forever. Original procedural art.

Axis conventions (match the Java mesh builders in primitive/vfx):
- strip_*: U along the ribbon (tiles), V across it (0 and 1 are the soft edges).
- noise_flame: tiles in U and V (cones and shells scroll it).
- curtain_flame: tiles in U and V; V = 0 is the TOP of a wall or ring (tongue tips).
- crescent: U along the arc, V = 0 inner edge, 1 outer (hot cutting) edge.
- shockwave: U around, V = 0 inner, 1 outer (bright leading edge).
"""

import math
import os
import sys

import numpy as np

import vfxart as va

OUT = va.VFX_DIR


def save(name, value, alpha, clamp=False):
    path = os.path.join(OUT, name + '.png')
    va.save_rgba(path, value, alpha)
    va.write_mcmeta(path, blur=True, clamp=clamp)
    return path


def noise_flame():
    """Streaky flowing fire, stretched along V (the flow axis of cones/shells), three cel bands."""
    w = h = 128
    n = va.periodic_noise(w, h, 6, 3, 21, octaves=4, persistence=0.55)
    n2 = va.periodic_noise(w, h, 12, 4, 22, octaves=3)
    v = 0.65 * n + 0.35 * n2
    v = (v - v.min()) / (v.max() - v.min())
    bands = va.posterize(v, 4, 0.12)
    # Patchy: about a third of the surface is open, so shells and cones read as licking fire with
    # gaps rather than a solid painted skin.
    alpha = va.smoothstep(0.3, 0.52, v)
    value = 0.5 + 0.5 * bands
    return save('noise_flame', value, alpha)


def strip_flame():
    """A ribbon of fire: a solid hot spine with flame licks reaching toward both edges."""
    w, h = 256, 64
    u = (np.arange(w) + 0.5) / w
    v = (np.arange(h) + 0.5) / h
    vv = np.abs(v[:, None] - 0.5) * 2  # 0 centre, 1 edge
    licks = va.periodic_noise(w, h, 8, 2, 31, octaves=3)
    licks2 = va.periodic_noise(w, h, 16, 2, 32, octaves=2)
    reach = 0.45 + 0.45 * (0.7 * licks + 0.3 * licks2)
    d = vv - reach
    alpha = va.smooth_band(d, 0.06) * va.smoothstep(1.0, 0.85, vv)
    mid = va.smooth_band(vv - reach * 0.62, 0.05)
    core = va.smooth_band(vv - 0.16 - 0.08 * licks, 0.05)
    value = 0.55 + 0.25 * mid + 0.20 * core
    del u
    return save('strip_flame', value, alpha)


def strip_bolt():
    """An electric strand: a razor white core and a short glow across V."""
    w, h = 64, 32
    v = (np.arange(h) + 0.5) / h
    vv = np.abs(v - 0.5) * 2
    glow = np.exp(-(vv / 0.35) ** 2)
    core = va.smooth_band(vv - 0.16, 0.06)
    alpha = np.clip(glow * 0.8 + core, 0, 1)
    value = 0.6 + 0.4 * core
    return save('strip_bolt', np.tile(value[:, None], (1, w)), np.tile(alpha[:, None], (1, w)))


def glow():
    """A soft round glow (bloom sprite, orb halo, core)."""
    x, y = va.grid(64)
    r = np.hypot(x, y)
    alpha = np.clip(np.exp(-(r / 0.45) ** 2) * 1.15 - 0.05, 0, 1) * va.smoothstep(1.0, 0.9, r)
    return save('glow', np.ones_like(r), alpha, clamp=True)


def orb_body():
    """A fireball seen head on: a round body ringed by short flame tongues, three bands."""
    size = 128
    x, y = va.grid(size)
    r = np.hypot(x, y)
    ang = np.arctan2(y, x)
    tongues = 0.10 * np.maximum(0, np.sin(ang * 7)) ** 2 + 0.06 * np.maximum(0, np.sin(ang * 11 + 1.3)) ** 3
    d = r - (0.55 + tongues)
    alpha = va.smooth_band(d, 3.0 / size)
    mid = va.smooth_band(r - 0.42 - tongues * 0.5, 3.0 / size)
    core = va.smooth_band(r - 0.24, 3.0 / size)
    value = 0.55 + 0.25 * mid + 0.20 * core
    return save('orb_body', value, alpha, clamp=True)


def flash_tex():
    size = 128
    x, y = va.grid(size)
    r = np.hypot(x, y)
    ang = np.arctan2(y, x)
    rays = 0.25 + 0.65 * np.abs(np.cos(ang * 4)) ** 24 + 0.35 * np.abs(np.cos(ang * 4 + math.pi / 4)) ** 30
    d = r - rays
    alpha = va.smooth_band(d, 3.0 / size) * va.smoothstep(1.0, 0.7, r)
    halo = np.exp(-(r / 0.6) ** 2) * 0.5
    alpha = np.clip(np.maximum(alpha, halo), 0, 1)
    value = 0.7 + 0.3 * va.smooth_band(r - 0.22, 3.0 / size)
    return save('flash', value, alpha, clamp=True)


def crescent():
    """A blade arc: a white-hot cutting edge on the outside, flame licks trailing inward."""
    w, h = 256, 64
    v = (np.arange(h) + 0.5) / h  # 0 inner, 1 outer
    vv = np.tile(v[:, None], (1, w))
    licks = va.periodic_noise(w, h, 10, 2, 41, octaves=3)
    reach = 0.15 + 0.55 * licks  # how far in from the outer edge the flame reaches
    d = (1.0 - vv) - (0.25 + reach)
    alpha = va.smooth_band(d, 0.05)
    edge = va.smooth_band((1.0 - vv) - 0.22, 0.04)
    mid = va.smooth_band((1.0 - vv) - (0.25 + reach * 0.55), 0.04)
    value = 0.55 + 0.2 * mid + 0.25 * edge
    alpha = alpha * va.smoothstep(1.0, 0.94, vv) + edge * 0.0
    return save('crescent', value, alpha)


def curtain_flame():
    """Upright flame tongues for walls and rings; tiles in U and V (it scrolls upward)."""
    w = h = 128
    x = (np.arange(w) + 0.5) / w
    y = (np.arange(h) + 0.5) / h
    xx, yy = np.meshgrid(x, y)
    n = va.periodic_noise(w, h, 6, 2, 51, octaves=4, persistence=0.5)
    # Columns of tongues: a periodic tooth profile in U, warped by noise, read against V.
    teeth = 0.5 + 0.5 * np.cos(2 * math.pi * (xx * 5 + 0.35 * n))
    field = 0.55 * teeth + 0.45 * n
    # Tongue body thins toward the top of each V period (V = 0 is the top).
    height = (1.0 - ((yy * 2) % 1.0))
    d = height - (0.25 + 0.75 * field)
    alpha = va.smooth_band(d, 0.05)
    mid = va.smooth_band(d + 0.18, 0.05)
    core = va.smooth_band(d + 0.36, 0.05)
    value = 0.55 + 0.25 * mid + 0.2 * core
    return save('curtain_flame', value, alpha)


def tongue():
    """One flame tongue lying along U (u = 0 base, u = 1 tip), V across: for camera-facing cards
    that give walls and rings volume from every angle (an edge-on curtain is just stripes)."""
    w, h = 128, 64
    x, y = va.grid(w, h)  # x: -1 base .. 1 tip, y: -1 .. 1 across
    t = (x + 1) / 2
    sway = 0.12 * np.sin(t * 5.0)
    half = 0.85 * (1 - t) ** 0.8 * np.clip(t * 6, 0, 1) ** 0.5 + 0.02
    d = np.abs(y - sway * t) - half
    alpha = va.smooth_band(d, 0.06)
    mid = va.smooth_band(d + 0.25 * half + 0.04, 0.05)
    core_half = half * 0.45 * np.clip(1 - t / 0.75, 0, 1) ** 0.7
    core = va.smooth_band(np.abs(y - sway * t) - core_half, 0.05)
    value = 0.55 + 0.25 * mid + 0.2 * core
    return save('tongue', value, alpha, clamp=True)


def shockwave():
    w, h = 256, 32
    v = (np.arange(h) + 0.5) / h
    vv = np.tile(v[:, None], (1, w))
    n = va.periodic_noise(w, h, 12, 1, 61, octaves=2)
    edge = va.smooth_band(np.abs(vv - 0.86) - 0.06, 0.04)
    trail = va.smoothstep(0.1, 0.86, vv) * (0.35 + 0.3 * n) * (vv < 0.86)
    alpha = np.clip(edge + trail, 0, 1) * va.smoothstep(1.0, 0.95, vv)
    value = 0.6 + 0.4 * edge
    return save('shockwave', value, alpha)


def decal_scorch():
    """A charred blotch: a dark centre, ragged splatter rim, radial cracks; transparent border."""
    size = 128
    x, y = va.grid(size)
    r = np.hypot(x, y)
    ang = np.arctan2(y, x)
    n = va.periodic_noise(size, size, 6, 6, 71, octaves=4)
    rim = 0.62 + 0.16 * np.sin(ang * 9 + 2) * np.sin(ang * 4) + 0.18 * (n - 0.5)
    d = r - rim
    alpha = va.smooth_band(d, 3.0 / size) * 0.88
    # Splatter dots beyond the rim.
    rng = np.random.default_rng(72)
    for _ in range(14):
        a = rng.random() * 2 * math.pi
        rr = 0.7 + rng.random() * 0.2
        dot = va.circle_sdf(x, y, math.cos(a) * rr, math.sin(a) * rr, 0.02 + rng.random() * 0.04)
        alpha = np.maximum(alpha, va.smooth_band(dot, 3.0 / size) * 0.8)
    inner = va.smooth_band(r - rim * 0.55, 6.0 / size)
    value = 0.22 - 0.12 * inner + 0.05 * n
    alpha = alpha * va.smoothstep(1.0, 0.92, np.maximum(np.abs(x), np.abs(y)))
    p = save('decal_scorch', value, alpha, clamp=True)
    # The ember glow: hot cracks running out from the centre, drawn additively while it cools.
    crack = np.zeros_like(r)
    for k in range(7):
        a0 = k * 2 * math.pi / 7 + rng.random() * 0.5
        wob = a0 + 0.25 * np.sin(r * 9 + k)
        dist = np.abs(np.sin(ang - wob)) * r
        crack = np.maximum(crack, va.smooth_band(dist - 0.018 * (1 - r), 2.0 / size) * (r < rim * 0.9))
    centre = np.exp(-(r / 0.35) ** 2)
    galpha = np.clip(crack * 0.9 + centre * 0.6, 0, 1) * (r < 0.95)
    save('decal_scorch_glow', np.ones_like(r), galpha, clamp=True)
    return p


def decal_char():
    """Fire char: an irregular, soft-edged dark blot (no outline, no petals); a faint ember rim as its glow."""
    size = 128
    x, y = va.grid(size)
    r = np.hypot(x, y)
    n = va.periodic_noise(size, size, 4, 4, 81, octaves=3)
    n2 = va.periodic_noise(size, size, 9, 9, 82, octaves=3)
    rim = 0.56 + 0.34 * (n - 0.5) + 0.08 * (n2 - 0.5)
    d = r - rim
    alpha = va.smoothstep(0.16, -0.10, d) * (0.82 + 0.18 * n2)
    alpha = alpha * va.smoothstep(1.0, 0.9, np.maximum(np.abs(x), np.abs(y)))
    value = 0.05 + 0.08 * va.smoothstep(-0.30, 0.1, d) + 0.04 * n2
    p = save('decal_char', value, alpha, clamp=True)
    edge = np.exp(-((d + 0.02) / 0.09) ** 2) * (0.35 + 0.65 * n2)
    galpha = np.clip(edge * 0.55, 0, 1) * (r < 0.95)
    save('decal_char_glow', np.ones_like(r), galpha, clamp=True)
    return p


def decal_heat():
    """A heated spot on a block face: a soft round halo and a small hot core (the renderer tints both)."""
    size = 128
    x, y = va.grid(size)
    r = np.hypot(x, y)
    n = va.periodic_noise(size, size, 5, 5, 91, octaves=3)
    halo = va.smoothstep(0.95, 0.15, r * (1.0 + 0.25 * (n - 0.5))) ** 1.4
    save('decal_heat', np.ones_like(r), halo, clamp=True)
    mid = va.smoothstep(0.72, 0.30, r * (1.0 + 0.2 * (n - 0.5)))
    save('decal_heat_mid', np.ones_like(r), mid, clamp=True)
    core = np.exp(-(r / 0.3) ** 2) * (0.85 + 0.15 * n)
    return save('decal_heat_core', np.ones_like(r), np.clip(core, 0, 1), clamp=True)


def decal_frost():
    """Frost: six-fold crystal branches on a pale glaze; transparent border."""
    size = 128
    x, y = va.grid(size)
    r = np.hypot(x, y)
    ang = np.arctan2(y, x)
    glaze = va.smooth_band(r - 0.7, 8.0 / size) * 0.35
    branch = np.zeros_like(r)
    for k in range(6):
        a = k * math.pi / 3
        along = x * math.cos(a) + y * math.sin(a)
        across = np.abs(-x * math.sin(a) + y * math.cos(a))
        main = va.smooth_band(across - 0.02 * (1 - along), 2.0 / size) * (along > 0) * (along < 0.85)
        branch = np.maximum(branch, main)
        for s in (0.3, 0.5, 0.68):
            for sgn in (-1, 1):
                b = a + sgn * math.pi / 4
                ox, oy = math.cos(a) * s, math.sin(a) * s
                al = (x - ox) * math.cos(b) + (y - oy) * math.sin(b)
                ac = np.abs(-(x - ox) * math.sin(b) + (y - oy) * math.cos(b))
                twig = va.smooth_band(ac - 0.012, 2.0 / size) * (al > 0) * (al < 0.22 * (1 - s))
                branch = np.maximum(branch, twig)
    alpha = np.clip(glaze + branch * 0.9, 0, 1)
    value = 0.8 + 0.2 * branch
    del ang
    return save('decal_frost', value, alpha, clamp=True)


def main():
    os.makedirs(OUT, exist_ok=True)
    paths = [noise_flame(), strip_flame(), strip_bolt(), glow(), orb_body(), flash_tex(), crescent(),
             curtain_flame(), tongue(), shockwave(), decal_scorch(), decal_char(), decal_heat(), decal_frost()]
    if len(sys.argv) > 1:
        va.contact_sheet(paths, sys.argv[1], cell=160, cols=4)
    print('wrote %d mesh textures' % len(paths))


if __name__ == '__main__':
    main()
