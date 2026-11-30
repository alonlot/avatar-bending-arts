"""Writes Mire's (earth spec #7) block textures: churning quicksand (soil and sand looks) and thick mud.

    python build_scripts/earth/generate_mire_textures.py

Output (all original, deterministic: no RNG, grain from earth_pixels.hash01):
  textures/block/quicksand_soil.png + .mcmeta   8-frame animated slurry, brown (made from dirt/grass)
  textures/block/quicksand_sand.png + .mcmeta   8-frame animated slurry, pale (made from sand)
  textures/block/thick_mud.png                  static, dark and glossy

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


def slurry(dark, mid, light, salt):
    img = Image.new("RGBA", (N, N * FRAMES))
    for f in range(FRAMES):
        t = f / FRAMES
        for y in range(N):
            for x in range(N):
                v = flow(x, y, t, salt)
                g = hash01(x, y, salt) - 0.5
                if v < -0.25:
                    c = mix(dark, mid, (v + 1.0) / 0.75)
                elif v < 0.55:
                    c = mix(mid, light, (v + 0.25) / 0.8 * 0.55)
                else:
                    c = mix(mid, light, 0.55 + (v - 0.55) / 0.45 * 0.45)
                c = tuple(max(0, min(255, int(ch + g * 14))) for ch in c[:3]) + (255,)
                img.putpixel((x, f * N + y), c)
    return img


def thick_mud():
    dark, mid, gloss = (62, 46, 34), (92, 70, 52), (140, 118, 96)
    img = Image.new("RGBA", (N, N))
    for y in range(N):
        for x in range(N):
            v = flow(x, y, 0.15, 41)
            g = hash01(x, y, 7)
            c = mix(dark, mid, (v + 1.0) / 2.0)
            if v > 0.45 and g > 0.8:  # sparse wet glints on the ridges
                c = mix(c, gloss, 0.7)
            c = tuple(max(0, min(255, int(ch + (g - 0.5) * 10))) for ch in c[:3]) + (255,)
            img.putpixel((x, y), c)
    return img


def save(img, name, animated):
    os.makedirs(TEX_BLOCK, exist_ok=True)
    path = os.path.join(TEX_BLOCK, name + ".png")
    img.save(path)
    print("wrote", path)
    if animated:
        with open(path + ".mcmeta", "w", encoding="utf-8", newline="\n") as f:
            f.write('{\n  "animation": {\n    "frametime": 4,\n    "interpolate": true\n  }\n}\n')


def main():
    save(slurry((58, 40, 27), (94, 68, 44), (146, 112, 78), 3), "quicksand_soil", True)
    save(slurry((150, 128, 86), (190, 168, 118), (226, 210, 164), 5), "quicksand_sand", True)
    save(thick_mud(), "thick_mud", False)


if __name__ == "__main__":
    main()
