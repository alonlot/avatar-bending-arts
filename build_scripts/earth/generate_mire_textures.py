"""Writes Mire's (earth spec #7) block textures: churning quicksand (soil and sand looks) and thick mud.

    python build_scripts/earth/generate_mire_textures.py

Output (all original, deterministic: no RNG, grain from earth_pixels.hash01):
  textures/block/quicksand_soil.png + .mcmeta   8-frame wet mud: dark, slow ripple, gloss band, popping bubbles
  textures/block/quicksand_sand.png + .mcmeta   8-frame animated slurry, pale (made from sand)
  textures/block/thick_mud.png + .mcmeta        8-frame slow sheen, dark, glossy, streaked

The quicksand pattern is a tileable flow field (every term has a period that divides 16 px), so a
5x5 patch reads as one sheet of slow churning slurry, not 25 separate swirls; the animation loops
seamlessly (phase period = 8 frames) and is interpolated by the game.
"""
import math
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from earth_pixels import TEX_BLOCK, hash01, mix  # noqa: E402

FRAMES = 8
N = 16


def vnoise(x, y, cells, salt):
    """Tileable smooth value noise on a cells x cells lattice wrapped to N px."""
    fx, fy = x * cells / N, y * cells / N
    x0, y0 = int(math.floor(fx)), int(math.floor(fy))
    tx, ty = fx - x0, fy - y0
    tx, ty = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty)

    def h(i, j):
        return hash01(i % cells, j % cells, salt) * 2 - 1
    a = h(x0, y0) + (h(x0 + 1, y0) - h(x0, y0)) * tx
    b = h(x0, y0 + 1) + (h(x0 + 1, y0 + 1) - h(x0, y0 + 1)) * tx
    return a + (b - a) * ty


def field(x, y, salt):
    return 0.7 * vnoise(x, y, 4, salt) + 0.3 * vnoise(x, y, 8, salt + 11)


def flow(x, y, t, salt=1):
    """A slow boil: two independent tileable fields mixed by a rotating phase (periodic in t)."""
    a = 2 * math.pi * t
    return max(-1.0, min(1.0, 1.5 * (field(x, y, salt) * math.cos(a) + field(x, y, salt + 29) * math.sin(a))))


BUBBLES = 0


def wet_highlight(x, y, t):
    """A slow glossy band that drifts across the tile (periodic in x + y and in t): the sheen of wet mud."""
    ph = (x * 1.0 + y * 2.0) / N - t
    band = 0.5 + 0.5 * math.cos(2 * math.pi * ph)
    return band ** 6


def ripple(x, y, t):
    """Irregular ripples (tileable): three travelling waves of different direction, each bent by a noise
    field, so the surface heaves in uneven swells with no repeating ring or dot at the block centre."""
    w = 0.0
    for k, (kx, ky, salt) in enumerate(((1, 2, 61), (2, -1, 67), (3, 1, 71))):
        warp = 0.9 * field(x, y, salt)
        w += math.sin(2 * math.pi * ((kx * x + ky * y) / N - t * (1 if k != 1 else -1)) + 2.2 * warp) / (1.0 + 0.4 * k)
    return max(-1.0, min(1.0, w / 1.6))


def sheen(x, y, t):
    """Long glossy ribbons that drift across the surface and bend with the flow (tileable, continuous
    from block to block): the sheen of wet mud, never a dot."""
    ph = (x + y) / N - t + 0.75 * field(x, y, 83)
    band = 0.5 + 0.5 * math.cos(2 * math.pi * ph)
    return band ** 9


def bubble_at(x, y, f, salt):
    """Light rim of a bubble that swells over a few frames and is gone (popped) after: 0..1."""
    amount = 0.0
    for k in range(BUBBLES):
        start = int(hash01(k, 3, salt) * FRAMES)
        age = (f - start) % FRAMES
        if age >= 4:
            continue
        cx = 2 + int(hash01(k, 5, salt) * (N - 4))
        cy = 2 + int(hash01(k, 7, salt) * (N - 4))
        rad = 0.8 + age * 0.55
        d = math.hypot(x - cx, y - cy)
        if abs(d - rad) < 0.7:
            amount = max(amount, 1.0 - age * 0.18)
    return amount


def slurry(dark, mid, light, salt, wet=1.0):
    """Wet churning slurry: dark body, slow ripples, a drifting gloss band and bubbles that swell and pop."""
    img = Image.new("RGBA", (N, N * FRAMES))
    for f in range(FRAMES):
        t = f / FRAMES
        for y in range(N):
            for x in range(N):
                v = flow(x, y, t, salt)
                g = hash01(x, y, salt) - 0.5
                rp = ripple(x, y, t)
                body = max(0.0, min(1.0, 0.45 + 0.3 * v + 0.2 * rp))
                c = mix(dark, mid, body)
                gloss = sheen(x, y, t) * (0.6 + 0.4 * max(0.0, rp + 0.5)) * wet
                c = mix(c, light, min(1.0, gloss * 0.9))
                bub = bubble_at(x, y, f, salt)
                if bub > 0:
                    c = mix(c, light, 0.2 + 0.3 * bub)
                c = tuple(max(0, min(255, int(ch + g * 10))) for ch in c[:3]) + (255,)
                img.putpixel((x, f * N + y), c)
    return img


def thick_mud():
    """Dark glossy mud: slow-moving sheen and stretched streaks (the strands the block pulls at feet)."""
    dark, mid, gloss = (38, 28, 20), (68, 50, 36), (150, 126, 100)
    img = Image.new("RGBA", (N, N * FRAMES))
    for f in range(FRAMES):
        t = f / FRAMES
        for y in range(N):
            for x in range(N):
                v = flow(x, y, 0.15 + 0.1 * math.sin(2 * math.pi * t), 41)
                g = hash01(x, y, 7)
                c = mix(dark, mid, (v + 1.0) / 2.0)
                streak = 0.5 + 0.5 * math.cos(2 * math.pi * (x / N * 2 + 0.3 * math.sin(2 * math.pi * (y / N + t))))
                if streak > 0.86:
                    c = mix(c, mid, 0.55)
                sheen = wet_highlight(x, y, t)
                if sheen > 0.35 and v > -0.2:
                    c = mix(c, gloss, min(0.85, sheen * 0.9))
                c = tuple(max(0, min(255, int(ch + (g - 0.5) * 8))) for ch in c[:3]) + (255,)
                img.putpixel((x, f * N + y), c)
    return img


def save(img, name, animated, frametime=4):
    os.makedirs(TEX_BLOCK, exist_ok=True)
    path = os.path.join(TEX_BLOCK, name + ".png")
    img.save(path)
    print("wrote", path)
    if animated:
        with open(path + ".mcmeta", "w", encoding="utf-8", newline="\n") as f:
            f.write('{\n  "animation": {\n    "frametime": %d,\n    "interpolate": true\n  }\n}\n' % frametime)


def main():
    save(slurry((30, 20, 14), (58, 40, 28), (170, 140, 108), 3), "quicksand_soil", True)
    save(slurry((120, 100, 66), (168, 146, 100), (236, 224, 188), 5, 0.8), "quicksand_sand", True)
    save(thick_mud(), "thick_mud", True, 6)


if __name__ == "__main__":
    main()
