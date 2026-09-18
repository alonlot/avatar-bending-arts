"""Generates the flame particle sprite sheet: a soft radial-falloff flame, animated over 8 frames.

    python build_scripts/gen_flame_sprites.py

Writes `src/main/resources/assets/avatarbending/textures/particle/flame_sheet.png` - an 8-frame
vertical strip, each frame 32x32, for FlameParticleProvider's SpriteSet to step through.

The colour stops here are a hand-mirror of ColorRamp in
src/main/java/com/avatarbending/primitive/ColorRamp.java. Python cannot import Java, so if one
changes without the other, this comment is the tripwire: re-check both before committing either.
"""

import math
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(
    ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending',
    'textures', 'particle', 'flame_sheet.png')
MCMETA = OUT + '.mcmeta'

FRAME_SIZE = 32
FRAME_COUNT = 8
FRAME_TIME_TICKS = 2  # each frame holds for 2 game ticks -> full loop in 16 ticks (0.8s)

# Mirrors ColorRamp.java's FIRE ramp stops: (t, r, g, b, a), t in [0,1] of a frame's own life,
# used here as a static per-frame recolour rather than the particle's overall lifetime ramp
# (that ramp is applied by FlameParticle at render time; this is the sprite's own palette).
COLOR_STOPS = [
    (0.00, 1.00, 0.95, 0.55),
    (0.35, 1.00, 0.75, 0.25),
    (0.70, 0.95, 0.35, 0.08),
    (1.00, 0.55, 0.12, 0.05),
]


def lerp(a, b, f):
    return a + (b - a) * f


def color_at(t):
    t = max(0.0, min(1.0, t))
    for (t0, r0, g0, b0), (t1, r1, g1, b1) in zip(COLOR_STOPS, COLOR_STOPS[1:]):
        if t0 <= t <= t1:
            span = t1 - t0
            f = 0.0 if span <= 1e-6 else (t - t0) / span
            return lerp(r0, r1, f), lerp(g0, g1, f), lerp(b0, b1, f)
    r, g, b, _ = COLOR_STOPS[-1]
    return r, g, b


def render_frame(frame_index):
    img = Image.new('RGBA', (FRAME_SIZE, FRAME_SIZE), (0, 0, 0, 0))
    px = img.load()
    cx, cy = FRAME_SIZE / 2.0, FRAME_SIZE * 0.62  # base of the flame sits low in the frame
    phase = frame_index / float(FRAME_COUNT)

    for y in range(FRAME_SIZE):
        for x in range(FRAME_SIZE):
            dx = (x - cx) / (FRAME_SIZE * 0.42)
            # Flames are taller than wide and taper upward - narrow the falloff going up frame.
            up = 1.0 - (y / float(FRAME_SIZE))
            taper = 1.0 + up * 0.9
            dy = (y - cy) / (FRAME_SIZE * 0.62)

            # A gentle per-frame sinuous wobble so the 8 frames read as a flickering loop.
            wobble = 0.12 * math.sin(phase * 2.0 * math.pi + up * 3.0)
            radial = math.sqrt(((dx + wobble) * taper) ** 2 + dy ** 2)

            falloff = math.exp(-(radial * radial) * 3.2)
            if dy < 0:  # nothing above the flame's own base line
                falloff *= max(0.0, 1.0 - (-dy) * 0.15)

            if falloff < 0.02:
                continue

            life_t = min(1.0, radial * 0.9)  # hotter core (low t) to cooler edge (high t)
            r, g, b = color_at(life_t)
            alpha = falloff
            px[x, y] = (
                int(min(255, r * 255)),
                int(min(255, g * 255)),
                int(min(255, b * 255)),
                int(min(255, alpha * 255)),
            )
    return img


def main():
    sheet = Image.new('RGBA', (FRAME_SIZE, FRAME_SIZE * FRAME_COUNT), (0, 0, 0, 0))
    for i in range(FRAME_COUNT):
        sheet.paste(render_frame(i), (0, i * FRAME_SIZE))

    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    sheet.save(OUT)
    print('->', os.path.relpath(OUT, ROOT))

    mcmeta = (
        '{\n'
        '  "animation": {\n'
        '    "frametime": %d,\n'
        '    "frames": [%s]\n'
        '  }\n'
        '}\n'
    ) % (FRAME_TIME_TICKS, ', '.join(str(i) for i in range(FRAME_COUNT)))
    with open(MCMETA, 'w', encoding='utf-8') as f:
        f.write(mcmeta)
    print('->', os.path.relpath(MCMETA, ROOT))


if __name__ == '__main__':
    main()
