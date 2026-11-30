"""Original 32x32 textures for Ran (red) and Shaw (blue), the Sun-Blessed Peak dragon masters.

Quadrants (16x16 each), as SunDragonRenderer maps them:
  (0,0) body scales   (16,0) belly plates   (0,16) face (eye + nostril)   (16,16) mane / horn / fin
"""
import os
import random
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
                   "src", "main", "resources", "assets", "avatarbending", "textures", "entity")

PALETTES = {
    "ran": {"scale": (178, 32, 24), "scale_hi": (226, 74, 38), "belly": (240, 186, 92), "mane": (255, 214, 120),
            "eye": (255, 240, 120), "dark": (70, 10, 8)},
    "shaw": {"scale": (28, 70, 170), "scale_hi": (60, 130, 220), "belly": (206, 226, 240), "mane": (190, 236, 255),
             "eye": (255, 240, 120), "dark": (10, 20, 60)},
}


def jitter(c, rnd, a=10):
    return tuple(max(0, min(255, v + rnd.randint(-a, a))) for v in c)


def make(name, p):
    rnd = random.Random(name)
    img = Image.new("RGBA", (32, 32))
    for y in range(16):
        for x in range(16):
            # scales: offset rows of arcs
            sx = (x + (y // 4 % 2) * 2) % 4
            edge = (y % 4 == 3) or sx == 0
            img.putpixel((x, y), jitter(p["dark"] if edge else (p["scale_hi"] if (y % 4) == 0 else p["scale"]), rnd) + (255,))
            # belly: horizontal plates
            img.putpixel((16 + x, y), jitter(p["belly"] if y % 4 else tuple(v * 3 // 4 for v in p["belly"]), rnd) + (255,))
            # face
            c = p["scale"]
            if 5 <= y <= 7 and (2 <= x <= 4 or 11 <= x <= 13):
                c = p["eye"] if y == 6 and x in (3, 12) else p["dark"]
            if y >= 12 and x in (6, 9):
                c = p["dark"]  # nostrils
            img.putpixel((x, 16 + y), jitter(c, rnd, 6) + (255,))
            # mane / horn: streaks
            c = p["mane"] if (x + y // 3) % 3 else tuple(v * 4 // 5 for v in p["mane"])
            img.putpixel((16 + x, 16 + y), jitter(c, rnd, 8) + (255,))
    img.save(os.path.join(OUT, "sun_dragon_%s.png" % name))


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    for n, p in PALETTES.items():
        make(n, p)
    print("wrote", sorted(f for f in os.listdir(OUT) if f.startswith("sun_dragon")))
