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


def _outline(img, colour):
    px = img.load()
    out = img.copy()
    po = out.load()
    for y in range(16):
        for x in range(16):
            if px[x, y][3] == 0 and any(0 <= x + a < 16 and 0 <= y + b < 16 and px[x + a, y + b][3] > 0
                                        for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                po[x, y] = colour
    return out


def _claw_shape(px, ox, oy, scale=1.0):
    """A curved ivory claw: a thick root at the bottom-left sweeping up into a point at the top-right."""
    for k in range(int(13 * scale)):
        t = k / (13 * scale)
        cx = ox + 2 + 9 * scale * t
        cy = oy + 13 * scale - 11 * scale * math.sin(t * math.pi / 2)
        r = (2.6 * (1 - t) + 0.5) * scale
        for y in range(16):
            for x in range(16):
                if (x + 0.5 - cx) ** 2 + (y + 0.5 - cy) ** 2 <= r * r:
                    light = 0.75 + 0.25 * t
                    base = (236, 226, 198) if y + 0.5 < cy else (196, 180, 146)
                    px[x, y] = tuple(int(v * light) for v in base) + (255,)


def badgermole_claw():
    """One huge digging claw with a tuft of brown fur at its root."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    _claw_shape(px, 0, 0)
    for (x, y) in ((1, 12), (2, 13), (1, 14), (3, 14), (2, 15), (0, 13), (3, 12)):
        px[x, y] = (110, 76, 48, 255)
    save("badgermole_claw", _outline(img, (84, 66, 46, 255)))


def badgermole_claw_pick():
    """A stick haft with three badgermole claws lashed at its head like a broad scoop."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for i in range(10):  # haft, bottom-left to the middle
        x, y = 1 + i, 14 - i
        px[x, y] = (122, 88, 52, 255)
        if x + 1 < 16:
            px[x + 1, y] = (92, 64, 36, 255)
    for (dx, dy) in ((0, 0), (2, -1), (-1, 2)):
        for k in range(6):
            x, y = 9 + dx + k // 2, 6 + dy - k
            if 0 <= x < 16 and 0 <= y < 16:
                px[x, y] = (236, 226, 198, 255) if k > 1 else (200, 184, 150, 255)
    for (x, y) in ((8, 7), (9, 7), (8, 8), (10, 8), (9, 9)):  # leather lashing
        px[x, y] = (90, 52, 30, 255)
    save("badgermole_claw_pick", _outline(img, (60, 46, 34, 255)))


if __name__ == "__main__":
    bison_fur()
    badgermole_claw()
    badgermole_claw_pick()
