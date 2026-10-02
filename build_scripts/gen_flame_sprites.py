"""Generates the flame particle sprite sheet: a soft radial-falloff flame, animated over 8 frames.

    python build_scripts/gen_flame_sprites.py

Writes `src/main/resources/assets/avatarbending/textures/particle/flame_sheet.png` - an 8-frame
vertical strip, each frame 32x32, for FlameParticleProvider's SpriteSet to step through.

GREYSCALE ON PURPOSE (Plan 1D task F3, Plan 1B amendment C): each frame carries only a
luminance/alpha shape - a bright core fading to a dimmer edge - and no hue. All colour comes from
the VfxRamp the particle samples at runtime (src/main/java/com/avatarbending/primitive/VfxRamp.java),
which multiplies this sprite. The sheet used to bake orange in, so the ramp multiplied orange by
orange and a blue ramp could never render blue.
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

# Luminance from the hot core (life_t 0) to the cool edge (life_t 1). White at the core so a ramp
# colour passes through unchanged there; the edge keeps ~55% so the flame body reads as a gradient
# rather than a flat disc once the ramp tints it.
CORE_LUMINANCE = 1.00
EDGE_LUMINANCE = 0.55


def lerp(a, b, f):
    return a + (b - a) * f


def luminance_at(t):
    t = max(0.0, min(1.0, t))
    return lerp(CORE_LUMINANCE, EDGE_LUMINANCE, t)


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
            lum = int(min(255, luminance_at(life_t) * 255))
            alpha = falloff
            px[x, y] = (lum, lum, lum, int(min(255, alpha * 255)))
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
