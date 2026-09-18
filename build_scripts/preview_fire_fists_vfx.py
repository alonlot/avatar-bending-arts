"""Renders the Fire Fists particle trail + ribbon timeline to a PNG strip, without a client.

    python build_scripts/preview_fire_fists_vfx.py

This is a Python mirror of three Java classes:
  - FlameCurve.scaleAt / turbulenceAt   (src/main/java/com/avatarbending/primitive/FlameCurve.java)
  - ColorRamp's FIRE_RAMP stops         (src/main/java/com/avatarbending/client/vfx/FlameParticle.java)
  - Spline.widthAt                      (src/main/java/com/avatarbending/primitive/Spline.java)

Being a mirror it can drift from the Java; the constants below are copied by hand from those
three files and must be re-checked against them whenever either side changes. What this catches
in seconds, without a game launch: a trail that does not taper, particles that do not grow and
shrink, or a colour ramp that never fades out (which pops visibly under additive blending).

Drift-detection convention (matches build_scripts/gen_flame_sprites.py and the Hogwarts Magic
mod's preview_vault_door.py): every constant block below is preceded by a `--- mirrors X.java
---` comment naming the exact Java file and method/field it copies. A reader auditing for drift
diffs each such block against that file's current contents; there is no shared import to keep
them honest, only this comment convention, so if a Java constant changes, this file's matching
block must be edited by hand in the same review.

Writes `build/fire_fists_vfx_beats.png`.
"""

import math
import os

from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, 'build', 'fire_fists_vfx_beats.png')

# --- mirrors FlameCurve.java: scaleAt/turbulenceAt ---
def scale_at(life_fraction):
    t = max(0.0, min(1.0, life_fraction))
    hump = 4.0 * t * (1.0 - t)
    return 0.35 + 0.9 * hump


def turbulence_at(life_fraction):
    t = max(0.0, min(1.0, life_fraction))
    return 1.0 - (1.0 - min(1.0, t / 0.3)) ** 2


# --- mirrors FlameParticle.java's FIRE_RAMP stops ---
COLOR_STOPS = [
    (0.00, 1.00, 0.95, 0.55, 0.00),
    (0.10, 1.00, 0.85, 0.30, 0.95),
    (0.55, 0.98, 0.45, 0.08, 0.85),
    (1.00, 0.35, 0.10, 0.05, 0.00),
]


def color_ramp(t):
    t = max(0.0, min(1.0, t))
    for (t0, r0, g0, b0, a0), (t1, r1, g1, b1, a1) in zip(COLOR_STOPS, COLOR_STOPS[1:]):
        if t0 <= t <= t1:
            span = t1 - t0
            f = 0.0 if span <= 1e-6 else (t - t0) / span
            lerp = lambda a, b: a + (b - a) * f
            return lerp(r0, r1), lerp(g0, g1), lerp(b0, b1), lerp(a0, a1)
    return COLOR_STOPS[-1][1:]


# --- mirrors Spline.widthAt ---
def ribbon_width_at(t, max_width):
    t = max(0.0, min(1.0, t))
    return max_width * math.sin(math.pi * t)


# --- ability shape ---
TRAIL_LENGTH = 12          # number of particles along the punch's look vector
PARTICLE_LIFE_TICKS = 20
RIBBON_MAX_WIDTH = 0.35


def frame(beat_t, size=320):
    img = Image.new('RGBA', (size, size), (14, 12, 16, 255))
    draw = ImageDraw.Draw(img)
    ground_y = size - 30
    origin_x = 30

    # Ribbon: a straight punch trail, drawn as a tapered band using ribbon_width_at.
    steps = 40
    for i in range(steps):
        t0 = i / steps
        t1 = (i + 1) / steps
        x0 = origin_x + t0 * (size - 60)
        x1 = origin_x + t1 * (size - 60)
        w0 = ribbon_width_at(t0, RIBBON_MAX_WIDTH) * 60
        w1 = ribbon_width_at(t1, RIBBON_MAX_WIDTH) * 60
        fade = max(0.0, min(1.0, beat_t))
        draw.polygon(
            [(x0, ground_y - w0), (x1, ground_y - w1), (x1, ground_y + w1), (x0, ground_y + w0)],
            fill=(255, int(150 * fade + 60), int(40 * fade), int(180 * fade)))

    # Particles: TRAIL_LENGTH embers along the same line, each at its own life fraction.
    for i in range(TRAIL_LENGTH):
        spawn_t = i / float(TRAIL_LENGTH)
        life_fraction = max(0.0, min(1.0, beat_t - spawn_t))
        if life_fraction <= 0.0 or life_fraction >= 1.0:
            continue
        x = origin_x + spawn_t * (size - 60)
        turb = turbulence_at(life_fraction)
        wobble = math.sin(life_fraction * 12.0 + i) * turb * 10
        y = ground_y + wobble
        r, g, b, a = color_ramp(life_fraction)
        radius = 4 + scale_at(life_fraction) * 10
        draw.ellipse(
            [x - radius, y - radius, x + radius, y + radius],
            fill=(int(r * 255), int(g * 255), int(b * 255), int(a * 255)))

    draw.text((6, 6), 'beat=%.2f' % beat_t, fill=(210, 210, 220, 255))
    return img


def main():
    beats = [
        ('windup', 0.0),
        ('release', 0.15),
        ('mid-flight', 0.45),
        ('particles peak', 0.7),
        ('fade', 0.95),
        ('gone', 1.15),
    ]
    tiles = [(name, frame(t)) for name, t in beats]
    w = sum(im.width for _, im in tiles)
    strip = Image.new('RGBA', (w, tiles[0][1].height + 18), (10, 10, 13, 255))
    draw = ImageDraw.Draw(strip)
    x = 0
    for name, im in tiles:
        strip.paste(im, (x, 18))
        draw.text((x + 6, 4), name, fill=(210, 210, 220, 255))
        x += im.width
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    strip.save(OUT)
    print('->', OUT)


if __name__ == '__main__':
    main()
