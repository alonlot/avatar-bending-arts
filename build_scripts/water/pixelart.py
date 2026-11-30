"""Shared pixel-art helpers for the Water Tribes icon modules (original art, drawn from shapes)."""
import math

from PIL import Image

# --- palette -------------------------------------------------------------------------------
NAVY = (28, 52, 110)
SEA = (52, 104, 178)
ICE = (150, 205, 240)
WHITE = (236, 242, 248)
LEATHER = (150, 104, 62)
LEATHER_DARK = (104, 68, 38)
CORD = (70, 46, 28)
CORK = (176, 140, 92)
WATER = (70, 140, 220)

LIGHT = (-0.6, -0.75)  # light comes from the top left (screen y grows downwards)


def clamp(v):
    return max(0, min(255, int(round(v))))


def shade(rgb, k):
    """k > 0 brightens toward a warm highlight, k < 0 darkens toward a cool shadow."""
    if k >= 0:
        return tuple(clamp(c + (255 - c) * k * 0.55) for c in rgb)
    return tuple(clamp(c * (1 + k * 0.6)) for c in rgb)


class Icon:
    def __init__(self):
        self.px = {}      # (x, y) -> rgb
        self.layer = {}   # (x, y) -> shape id, for outlining between shapes

    def ellipse(self, cx, cy, rx, ry, rgb, sid, rot=0.0, shade_strength=0.55):
        cos, sin = math.cos(rot), math.sin(rot)
        for y in range(16):
            for x in range(16):
                dx, dy = x + 0.5 - cx, y + 0.5 - cy
                u = (dx * cos + dy * sin) / rx
                v = (-dx * sin + dy * cos) / ry
                d = u * u + v * v
                if d <= 1.0:
                    # sphere-ish normal in screen space
                    nz = math.sqrt(max(0.0, 1 - d))
                    nx, ny = dx / max(rx, ry), dy / max(rx, ry)
                    lam = -(nx * LIGHT[0] + ny * LIGHT[1]) + 0.35 * nz - 0.35
                    self.put(x, y, shade(rgb, lam * shade_strength), sid)

    def rect(self, x0, y0, x1, y1, rgb, sid, vertical_shade=False):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                if vertical_shade:
                    t = (x - x0) / max(1, x1 - x0)
                    self.put(x, y, shade(rgb, 0.35 - 0.8 * t), sid)
                else:
                    self.put(x, y, rgb, sid)

    def put(self, x, y, rgb, sid):
        if 0 <= x < 16 and 0 <= y < 16:
            self.px[(x, y)] = rgb
            self.layer[(x, y)] = sid

    def line(self, pts, rgb, sid):
        for (x, y) in pts:
            self.put(x, y, rgb, sid)

    def outline(self, rgb=(30, 22, 18), inner=True):
        out = {}
        for (x, y) in list(self.px):
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                q = (x + dx, y + dy)
                if q not in self.px and 0 <= q[0] < 16 and 0 <= q[1] < 16:
                    out[q] = rgb
        for q, c in out.items():
            self.px[q] = c
            self.layer[q] = "outline"

    def image(self):
        im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        for (x, y), c in self.px.items():
            im.putpixel((x, y), c + (255,))
        return im


