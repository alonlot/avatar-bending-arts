"""16x16 item textures for creature drops (creatures lane). Original pixel art, deterministic.

Run: python3 build_scripts/creatures/item_textures.py
"""
import math
import os

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "avatarbending", "textures", "item")


def save(name, img):
    os.makedirs(OUT, exist_ok=True)
    img.save(os.path.join(OUT, name + ".png"))


def bison_fur():
    """A soft curl of shed white fur: a crescent tuft with strand tips and a cool shadow."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y in range(16):
        for x in range(16):
            # tuft: an ellipse leaning right, hollowed at the bottom-left like a curl
            dx, dy = (x - 7.5) / 6.2, (y - 8.2) / 5.0
            r = dx * dx + dy * dy
            inner = ((x - 5.0) / 2.6) ** 2 + ((y - 10.5) / 2.0) ** 2
            if r <= 1.0 and inner > 1.0:
                strand = (x * 7 + y * 3) % 5 == 0
                shade = 0.82 + 0.18 * (1 - max(0.0, dy))
                base = (244, 239, 230) if not strand else (222, 216, 208)
                c = tuple(int(v * shade) for v in base)
                if r > 0.75:
                    c = (205, 200, 196)
                px[x, y] = c + (255,)
    # wispy tips above the tuft
    for (x, y) in ((4, 3), (6, 2), (9, 2), (11, 3), (13, 5), (2, 6)):
        px[x, y] = (236, 231, 222, 255)
    # outline for readability at inventory size
    out = img.copy()
    po = out.load()
    for y in range(16):
        for x in range(16):
            if px[x, y][3] == 0 and any(0 <= x + a < 16 and 0 <= y + b < 16 and px[x + a, y + b][3] > 0
                                        for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                po[x, y] = (120, 112, 104, 255)
    save("bison_fur", out)


def outline(img, colour):
    px = img.load()
    out = img.copy()
    po = out.load()
    for y in range(16):
        for x in range(16):
            if px[x, y][3] == 0 and any(0 <= x + a < 16 and 0 <= y + b < 16 and px[x + a, y + b][3] > 0
                                        for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                po[x, y] = colour
    return out


def polar_bear_dog_pelt():
    """A folded white pelt with a blue-grey shadow fold and a ragged fur edge."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y in range(3, 14):
        for x in range(2, 14):
            ragged = (y == 13 and x % 2 == 0) or (x == 2 and y % 3 == 0) or (x == 13 and y % 3 == 1)
            if ragged:
                continue
            fold = abs((x - 2) - (y - 3)) <= 1
            c = (248, 248, 244) if not fold else (204, 214, 222)
            if (x * 5 + y * 3) % 7 == 0:
                c = (232, 234, 236)
            px[x, y] = c + (255,)
    save("polar_bear_dog_pelt", outline(img, (116, 126, 138, 255)))


def rhino_horn():
    """A curved ivory horn, darkening to the base, with growth rings."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for i in range(12):
        t = i / 11.0
        cx = 4 + int(7 * t + 2 * math.sin(t * 2.4))
        cy = 13 - int(10 * t)
        r = max(0, int(2.8 * (1 - t) + 0.4))
        for dx in range(-r, r + 1):
            for dy in range(-1, 2):
                x, y = cx + dx, cy + dy
                if 0 <= x < 16 and 0 <= y < 16:
                    base = (236, 224, 196) if t > 0.35 else (190, 170, 132)
                    if i % 3 == 0:
                        base = tuple(int(v * 0.88) for v in base)
                    px[x, y] = base + (255,)
    save("rhino_horn", outline(img, (92, 74, 56, 255)))


def koi_bucket():
    """A vanilla-style iron bucket of water with a red-and-white koi in it (drawn from scratch)."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y in range(4, 15):
        half = 5 - (y - 4) // 4
        for x in range(8 - half - 1, 8 + half + 1):
            c = (168, 170, 176) if (x + y) % 5 else (140, 142, 150)
            if x in (8 - half - 1, 8 + half):
                c = (96, 98, 106)
            px[x, y] = c + (255,)
    for x in range(3, 13):
        px[x, 4] = (60, 92, 190, 255) if 4 <= x <= 11 else px[x, 4]
        px[x, 5] = (72, 108, 206, 255) if 4 <= x <= 11 else px[x, 5]
    for x, y, c in ((5, 4, (246, 242, 234)), (6, 4, (216, 64, 30)), (7, 4, (246, 242, 234)), (8, 4, (216, 64, 30)),
                    (9, 3, (246, 242, 234)), (10, 2, (216, 64, 30)), (10, 4, (246, 242, 234))):
        px[x, y] = c + (255,)
    for x in range(3, 13):
        px[x, 3] = (96, 98, 106, 255) if x in (3, 12) else px[x, 3]
    save("koi_bucket", img)


if __name__ == "__main__":
    bison_fur()
    koi_bucket()
    polar_bear_dog_pelt()
    rhino_horn()
