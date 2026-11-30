"""Flame particle sheet v2: 16 frames x 64 px, a flame's whole life (birth -> lick -> break up).

    python build_scripts/vfx/gen_flame.py [preview.png]

Writes textures/particle/flame_00.png .. flame_15.png and particles/flame_ember.json. The particle
picks its frame from its age, so a flame is born as a compact bulb, stretches into licking tongues
and breaks into rising wisps as it dies - the shape tells the life story, the colour ramp tints it.

Three value bands (outer body, mid, hot core) with crisp anti-aliased edges give the flat,
hand-drawn look; the shader turns the top band white-hot. Original procedural art.
"""

import math
import os
import sys

import numpy as np

import vfxart as va

SIZE = 64
FRAMES = 16
PX = 2.0 / SIZE  # one pixel in normalised units


def frame(t, seed):
    x, y = va.grid(SIZE)
    rng = np.random.default_rng(seed)
    sway = 0.13 * math.sin(2 * math.pi * (t * 1.3 + 0.1))
    # Overall licking height: grows quickly, then falls back as the flame dies.
    grow = math.sin(math.pi * min(1.0, 0.12 + t * 0.95))
    base_y = 0.55 - 0.12 * t
    base_r = 0.33 * (1.0 - 0.45 * t)

    d = va.circle_sdf(x, y, 0.0, base_y, base_r)
    tongues = [
        # (base x, tip x, height, base radius, phase)
        (0.00, 0.02, 1.35, 0.29, 0.0),
        (-0.17, -0.30, 0.85, 0.17, 1.7),
        (0.18, 0.30, 0.78, 0.16, 3.1),
        (-0.05, -0.12, 0.60, 0.13, 4.4),
    ]
    for bx, tx, height, r0, ph in tongues:
        h = height * (0.35 + 0.65 * grow) * (1.0 - 0.35 * t)
        s = sway * (1.0 + 0.6 * math.sin(ph + t * 5.0))
        base = (bx * (1 - 0.3 * t), base_y - 0.05)
        tip = (bx + (tx - bx + s) * h / height, base_y - h)
        ctrl = (bx - s * 0.8, base_y - h * 0.55)
        d = va.smin(d, va.tongue_sdf(x, y, base, tip, ctrl, r0 * (1.0 - 0.4 * t)), 0.10)

    # Dying flames shed wisps that drift up and away from the body.
    if t > 0.45:
        k = (t - 0.45) / 0.55
        for i, (wx, size) in enumerate(((0.05, 0.13), (-0.25, 0.09), (0.28, 0.08))):
            cy = base_y - 0.85 - k * 0.55 - i * 0.12
            cx = wx + sway * 0.5 + 0.08 * math.sin(i * 2.1 + t * 6)
            r = size * (1.0 - 0.5 * k)
            wisp = va.tongue_sdf(x, y, (cx, cy + r * 1.2), (cx + sway * 0.3, cy - r * 2.2),
                                 (cx - 0.05, cy - r * 0.6), r)
            d = np.minimum(d, wisp)
        # The body thins out and splits at its waist.
        d = np.maximum(d, -(va.circle_sdf(x, y, 0.0, base_y - 0.55, 0.12 * k)))

    # A faint ripple on the silhouette so no two frames have the same edge.
    ripple = 0.025 * np.sin(x * 9.0 + t * 11.0 + rng.random() * 6) * np.cos(y * 7.0 - t * 9.0)
    d = d + ripple

    alpha = va.smooth_band(d, 1.6 * PX)
    mid = va.smooth_band(d + 0.12, 1.4 * PX)
    # The hot core hugs the base of the flame, like the show's yellow heart.
    core_tongue = va.tongue_sdf(x, y, (0.0, base_y + 0.02), (sway * 0.6, base_y - 0.15 - 0.55 * grow),
                                (-sway * 0.4, base_y - 0.2), base_r * 0.62)
    core_d = np.maximum(core_tongue, d + 0.16)
    core = va.smooth_band(core_d, 1.4 * PX) * (1.0 - 0.6 * t)
    value = 0.55 + 0.25 * mid + 0.20 * core
    # A touch of vertical shading inside each band: brighter low, darker at the tips.
    value *= 1.0 - 0.10 * np.clip(-(y - base_y), 0, 1.5)
    return value, alpha


def main():
    paths = []
    names = []
    for f in range(FRAMES):
        t = f / (FRAMES - 1)
        value, alpha = frame(t, 1000 + f)
        name = 'flame_%02d' % f
        path = os.path.join(va.PARTICLE_DIR, name + '.png')
        va.save_rgba(path, value, alpha)
        paths.append(path)
        names.append(name)
    va.write_particle_json('flame_ember', names)
    if len(sys.argv) > 1:
        va.contact_sheet(paths, sys.argv[1])
    print('wrote %d flame frames' % FRAMES)


if __name__ == '__main__':
    main()
