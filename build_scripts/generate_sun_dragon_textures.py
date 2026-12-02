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
            "mane_ramp": [(60, 6, 6), (170, 22, 14), (240, 80, 24), (255, 160, 40), (255, 236, 150)],
            "eye": (255, 250, 165), "dark": (70, 10, 8)},
    "shaw": {"scale": (28, 70, 170), "scale_hi": (60, 130, 220), "belly": (206, 226, 240), "mane": (255, 196, 84),
             "mane_ramp": [(70, 28, 4), (150, 80, 8), (230, 150, 20), (255, 206, 60), (255, 246, 190)],
             "eye": (255, 250, 165), "dark": (10, 20, 60)},
}


def jitter(c, rnd, a=10):
    return tuple(max(0, min(255, v + rnd.randint(-a, a))) for v in c)


def mane_px(x, y, p, rnd):
    ramp = p["mane_ramp"]
    f = x / 15.0
    # strands: a few distinct stripes whose brightness wobbles along the blade
    strand = (y * 7 + (x // 4) * 3) % 5
    wob = [0.0, 0.18, -0.12, 0.28, -0.22][strand]
    g = max(0.0, min(1.0, f * 1.05 + wob * (0.4 + 0.6 * f)))
    pos = g * (len(ramp) - 1)
    i = min(int(pos), len(ramp) - 2)
    t = pos - i
    c = tuple(int(a + (b - a) * t) for a, b in zip(ramp[i], ramp[i + 1]))
    if y in (0, 15) or (y in (1, 14) and f < 0.7):
        c = tuple(int(v * 0.35) for v in ramp[min(1 + int(f * 2), 2)])  # dark edge reads against the sky
    if y in (4, 8, 11) :
        c = tuple(int(v * 0.55) for v in c)  # dark gap between strands
    return jitter(c, rnd, 5)


def make(name, p):
    rnd = random.Random(name)
    img = Image.new("RGBA", (32, 32))
    for y in range(16):
        for x in range(16):
            # head scales: small fish-scale plates (4 px), dark rim, lit centre
            row = y // 4
            cx, cy = (x + (row % 2) * 2) % 4, y % 4
            dist = ((cx - 1.5) ** 2 + (cy + 0.5) ** 2) ** 0.5
            if abs(dist - 2.6) < 0.45:
                c = p["dark"]
            else:
                lit = max(0.0, 1.0 - dist / 3.2)
                c = tuple(int(s + (h - s) * lit) for s, h in zip(p["scale"], p["scale_hi"]))
            img.putpixel((x, y), jitter(c, rnd, 6) + (255,))
            # belly: horizontal plates
            img.putpixel((16 + x, y), jitter(p["belly"] if y % 4 else tuple(v * 3 // 4 for v in p["belly"]), rnd) + (255,))
            # face
            c = p["scale"]
            if 5 <= y <= 7 and (2 <= x <= 4 or 11 <= x <= 13):
                c = p["eye"] if y == 6 and x in (3, 12) else p["dark"]
            if y >= 12 and x in (6, 9):
                c = p["dark"]  # nostrils
            img.putpixel((x, 16 + y), jitter(c, rnd, 6) + (255,))
            # mane blade / whisker / claw: x runs root -> tip (dark roots to bright tips), y runs across the
            # blade as flame-hair strands (alternating light/dark stripes), dark outline on both edges
            img.putpixel((16 + x, 16 + y), mane_px(x, y, p, rnd) + (255,))
    img.save(os.path.join(OUT, "sun_dragon_%s.png" % name))


def make_body(name, p):
    """64x32 body wrap: x = angle round the body (x 0 = the side, 16 = the top, 48 = the belly),
    y = along the body (tiles). Overlapping scale plates with a dark rim and a lit upper edge,
    shading darker toward the belly band; the belly is a gradient of horizontal plates."""
    rnd = random.Random(name + "_body")
    img = Image.new("RGBA", (64, 32))
    for y in range(32):
        for x in range(64):
            d_belly = min(abs(x - 48), 64 - abs(x - 48))  # 0 at the belly line
            if d_belly <= 7:
                t = d_belly / 7.0
                base = tuple(int(b * (1 - 0.25 * t) + s * 0.25 * t) for b, s in zip(p["belly"], p["scale"]))
                if y % 6 == 0:
                    base = tuple(v * 4 // 5 for v in base)
                img.putpixel((x, y), jitter(base, rnd, 5) + (255,))
                continue
            # fish-scale plates: rows of 8 px, every other row offset by half a plate; each plate is a
            # disc hanging from the row above, with a dark rim, lit at its centre-top
            row = y // 8
            cx = (x + (row % 2) * 4) % 8
            cy = y % 8
            dist = ((cx - 3.5) ** 2 + (cy + 1.0) ** 2) ** 0.5
            top = max(0.0, 1.0 - abs(x - 16) / 32.0)  # the back is brighter than the flanks
            if abs(dist - 5.2) < 0.75:
                c = p["dark"]
            else:
                lit = max(0.0, 1.0 - dist / 6.0) if dist < 5.2 else max(0.0, 1.0 - (dist - 5.2) / 3.0) * 0.6
                c = tuple(int(s + (h - s) * lit * (0.6 + 0.4 * top)) for s, h in zip(p["scale"], p["scale_hi"]))
            if d_belly <= 9:
                c = tuple(int(v * 0.8) for v in c)
            img.putpixel((x, y), jitter(c, rnd, 6) + (255,))
    img.save(os.path.join(OUT, "sun_dragon_%s_body.png" % name))


def make_glow():
    """A soft round glow sprite; tinted per dragon in the renderer. The falloff is in the RGB (black
    edges), because the additive render type the renderer uses ignores alpha."""
    img = Image.new("RGBA", (32, 32))
    for y in range(32):
        for x in range(32):
            d = (((x - 15.5) ** 2 + (y - 15.5) ** 2) ** 0.5) / 15.5
            a = max(0.0, 1.0 - d) ** 2
            v = int(255 * a)
            img.putpixel((x, y), (v, v, v, 255))
    img.save(os.path.join(OUT, "sun_dragon_glow.png"))


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    for n, p in PALETTES.items():
        make(n, p)
        make_body(n, p)
    make_glow()
    print("wrote", sorted(f for f in os.listdir(OUT) if f.startswith("sun_dragon")))
