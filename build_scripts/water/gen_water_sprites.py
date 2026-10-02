"""Generates the water_drop particle sheet: a greyscale soft droplet that diffuses into mist.

    python build_scripts/water/gen_water_sprites.py

Writes src/main/resources/assets/avatarbending/textures/particle/water_drop_sheet.png (8 frames,
32x32, vertical strip, animated by the .mcmeta) and its .mcmeta. Pixels are WHITE with alpha
carrying the shape only: all colour comes from the emitter ramp at runtime (1B Amendment C;
ramps live in src/main/java/com/avatarbending/primitive/water/WaterRamps.java - water, ice,
vapor, healing, blood).
"""
import json
import math
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending',
                   'textures', 'particle', 'water_drop_sheet.png')
FRAME = 32
FRAMES = 8
FRAME_TIME_TICKS = 2


def frame_alpha(i, x, y):
    """Frame 0 is a tight droplet with a highlight; the last frame is a wide, faint mist puff."""
    t = i / float(FRAMES - 1)
    cx, cy = FRAME / 2.0, FRAME / 2.0 + 1.5 * (1.0 - t)
    spread = 0.28 + 0.20 * t                      # droplet grows into mist
    stretch = 1.25 - 0.25 * t                     # droplets are slightly taller than wide
    dx = (x + 0.5 - cx) / (FRAME * spread)
    dy = (y + 0.5 - cy) / (FRAME * spread * stretch)
    r = math.sqrt(dx * dx + dy * dy)
    body = math.exp(-(r * r) * (3.2 - 1.6 * t))
    wobble = 0.08 * t * math.sin(6.0 * math.atan2(dy, dx) + i)   # mist edges break up
    body = max(0.0, body - wobble)
    alpha = body * (1.0 - 0.55 * t)
    hx, hy = cx - FRAME * 0.08, cy - FRAME * 0.10  # specular glint, fades as it becomes mist
    glint = math.exp(-(((x + 0.5 - hx) ** 2 + (y + 0.5 - hy) ** 2) / (FRAME * 0.05) ** 2))
    alpha = min(1.0, alpha + 0.35 * glint * (1.0 - t))
    return int(round(255 * max(0.0, min(1.0, alpha))))


def main():
    sheet = Image.new('RGBA', (FRAME, FRAME * FRAMES), (0, 0, 0, 0))
    px = sheet.load()
    for i in range(FRAMES):
        for y in range(FRAME):
            for x in range(FRAME):
                a = frame_alpha(i, x, y)
                if a > 2:
                    px[x, i * FRAME + y] = (255, 255, 255, a)
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    sheet.save(OUT)
    with open(OUT + '.mcmeta', 'w', encoding='utf-8') as f:
        json.dump({'animation': {'frametime': FRAME_TIME_TICKS, 'frames': list(range(FRAMES))}}, f, indent=2)
    print('wrote', OUT)


if __name__ == '__main__':
    main()
