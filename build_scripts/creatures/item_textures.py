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


if __name__ == "__main__":
    bison_fur()
