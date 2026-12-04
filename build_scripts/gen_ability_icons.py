#!/usr/bin/env python3
"""Generate 32x32 ability icons (one per ability family) plus contact sheets.

Every icon is drawn at 128x128 from flat shapes and downsampled with LANCZOS.
Run from the repo root:  python3 build_scripts/gen_ability_icons.py
"""
import math
import os
import sys
from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src/main/resources/assets/avatarbending/textures/gui/abilities")
EVID = os.path.join(ROOT, "docs/superpowers/evidence/ability-ui")
S = 128
C = 64

WHITE = (255, 255, 255)

# element: (disc, rim, glyph, glyph2, accent_dark)
THEME = {
    "fire": dict(disc=(0xE0, 0x56, 0x20), rim=(0xA8, 0x30, 0x10), fg=WHITE, fg2=(0xFF, 0xDC, 0x55), dk=(0x8A, 0x25, 0x0C)),
    "water": dict(disc=(0x1F, 0x6F, 0xC9), rim=(0x15, 0x4C, 0x90), fg=WHITE, fg2=(0xBF, 0xE8, 0xFF), dk=(0x0E, 0x3A, 0x78)),
    "earth": dict(disc=(0x5E, 0x7A, 0x2E), rim=(0x3F, 0x54, 0x1E), fg=WHITE, fg2=(0xE8, 0xD3, 0x9A), dk=(0x3A, 0x2A, 0x14)),
    "air": dict(disc=(0xE8, 0xC6, 0x5A), rim=(0xB8, 0x94, 0x2C), fg=(0x45, 0x33, 0x12), fg2=(0xFF, 0xF6, 0xD8), dk=(0x45, 0x33, 0x12)),
}
LAVA = dict(disc=(0x2B, 0x1D, 0x16), rim=(0x7A, 0x3A, 0x12), fg=(0xFF, 0x8A, 0x1E), fg2=(0xFF, 0xD2, 0x4A), dk=(0x2B, 0x1D, 0x16))


class Cv:
    def __init__(self, th):
        self.th = th
        self.im = Image.new("RGBA", (S, S), (0, 0, 0, 0))
        self.d = ImageDraw.Draw(self.im)
        self.d.ellipse((0, 0, S - 1, S - 1), fill=th["rim"])
        self.d.ellipse((4, 4, S - 5, S - 5), fill=th["disc"])

    # primitives -------------------------------------------------
    def poly(self, pts, col):
        self.d.polygon(pts, fill=col)

    def circ(self, x, y, r, col):
        self.d.ellipse((x - r, y - r, x + r, y + r), fill=col)

    def ring(self, x, y, r, w, col):
        self.d.ellipse((x - r, y - r, x + r, y + r), outline=col, width=w)

    def line(self, pts, w, col, round_=True):
        self.d.line(pts, fill=col, width=w, joint="curve")
        if round_:
            for p in (pts[0], pts[-1]):
                self.circ(p[0], p[1], w / 2 - 0.5, col)

    def rect(self, x0, y0, x1, y1, col, r=0):
        if r:
            self.d.rounded_rectangle((x0, y0, x1, y1), radius=r, fill=col)
        else:
            self.d.rectangle((x0, y0, x1, y1), fill=col)

    def arc(self, x, y, r, a0, a1, w, col):
        pts = [(x + r * math.cos(math.radians(a)), y + r * math.sin(math.radians(a)))
               for a in frange(a0, a1, 4)]
        self.line(pts, w, col)

    def drop(self, x, y, r, ang, col, L=2.4):
        """Teardrop: circle at (x,y), tip pointing at angle ang (degrees, 0=right, -90=up)."""
        Ld = r * L
        a = math.acos(r / Ld)
        t = math.radians(ang)
        tip = (x + Ld * math.cos(t), y + Ld * math.sin(t))
        p1 = (x + r * math.cos(t + a), y + r * math.sin(t + a))
        p2 = (x + r * math.cos(t - a), y + r * math.sin(t - a))
        self.circ(x, y, r, col)
        self.poly([tip, p1, p2], col)

    def cut(self, fn, *a):
        """Erase with disc colour (only valid on the flat disc)."""
        fn(*a, self.th["disc"])

    def blit(self, other, keep):
        m = Image.new("L", (S, S), 0)
        ImageDraw.Draw(m).rectangle(keep, fill=255)
        self.im.paste(other, (0, 0), Image.composite(other.split()[3], Image.new("L", (S, S), 0), m))

    def layer(self):
        l = Image.new("RGBA", (S, S), (0, 0, 0, 0))
        return l, ImageDraw.Draw(l)

    def final(self):
        # keep glyphs inside the disc
        mask = Image.new("L", (S, S), 0)
        ImageDraw.Draw(mask).ellipse((0, 0, S - 1, S - 1), fill=255)
        out = Image.new("RGBA", (S, S), (0, 0, 0, 0))
        out.paste(self.im, (0, 0), mask)
        return out.resize((32, 32), Image.LANCZOS)


def frange(a, b, st):
    v = a
    out = []
    while v < b:
        out.append(v)
        v += st
    out.append(b)
    return out


def pol(x, y, r, ang):
    t = math.radians(ang)
    return (x + r * math.cos(t), y + r * math.sin(t))


def snowflake(c, x, y, r, w, col, n=3, tips=True):
    for k in range(n):
        a = k * 180 / n
        c.line([pol(x, y, r, a), pol(x, y, r, a + 180)], w, col)
    if tips:
        for k in range(n * 2):
            a = k * 180 / n
            bx, by = pol(x, y, r * 0.62, a)
            c.line([(bx, by), pol(bx, by, r * 0.36, a + 55)], max(w - 2, 4), col)
            c.line([(bx, by), pol(bx, by, r * 0.36, a - 55)], max(w - 2, 4), col)


def taper_arc(c, cx, cy, r, a0, a1, wmax, col, wmin=1):
    outer, inner = [], []
    n = 30
    for i in range(n + 1):
        t = i / n
        a = a0 + (a1 - a0) * t
        w = wmin + (wmax - wmin) * math.sin(math.pi * t)
        outer.append(pol(cx, cy, r + w / 2, a))
        inner.append(pol(cx, cy, r - w / 2, a))
    c.poly(outer + inner[::-1], col)


def dagger(c, tip, end, bw, blade, handle):
    tx, ty = tip
    ex, ey = end
    dx, dy = ex - tx, ey - ty
    L = math.hypot(dx, dy)
    ux, uy = dx / L, dy / L
    nx, ny = -uy, ux
    bl = 0.58
    bx, by = tx + dx * bl, ty + dy * bl
    c.poly([tip, (bx + nx * bw / 2, by + ny * bw / 2), (bx - nx * bw / 2, by - ny * bw / 2)], blade)
    c.line([(bx - nx * bw * 0.8, by - ny * bw * 0.8), (bx + nx * bw * 0.8, by + ny * bw * 0.8)], 9, blade)
    c.line([(bx, by), end], 10, handle)


def spiral(cx, cy, r0, r1, turns, a0, pts=60):
    out = []
    for i in range(pts + 1):
        t = i / pts
        r = r0 + (r1 - r0) * t
        out.append(pol(cx, cy, r, a0 + 360 * turns * t))
    return out


# ================= FIRE =================
def fist(c, body, dk, ox=0):
    X = lambda x: x + ox
    c.rect(X(22), 60, X(50), 86, body, 6)
    c.rect(X(38), 42, X(92), 96, body, 18)
    for y in (52, 64, 76, 88):
        c.circ(X(90), y, 8, body)
    for y in (60, 72, 84):
        c.line([(X(56), y), (X(84), y)], 6, dk, False)
    c.line([(X(50), 100), (X(80), 100)], 1, dk, False) if False else None


def fire_fists(c, t):
    f2 = t["fg2"]
    c.drop(26, 73, 9, 180, f2, 3.0)
    c.drop(30, 48, 7, 195, f2, 3.0)
    c.drop(30, 98, 7, 165, f2, 3.0)
    fist(c, t["fg"], t["dk"], 6)


def fire_stream(c, t):
    f, f2 = t["fg"], t["fg2"]
    c.drop(38, 64, 20, 0, f, 3.6)
    c.drop(38, 64, 9, 0, f2, 3.0)
    c.drop(96, 40, 6, -20, f, 2.2)
    c.drop(100, 90, 6, 20, f, 2.2)


def fire_blade(c, t):
    f, f2, dk = t["fg"], t["fg2"], t["dk"]
    taper_arc(c, 106, 106, 58, 182, 272, 44, f, 6)
    taper_arc(c, 106, 106, 58, 190, 262, 20, f2, 2)
    for a in (200, 225, 250):
        x, y = pol(106, 106, 76, a)
        c.drop(x, y, 9, a, f, 2.2)
    c.line([(48, 106), (48, 122)], 11, dk)
    c.line([(30, 104), (66, 104)], 10, dk)


def fireball_barrage(c, t):
    f, f2 = t["fg"], t["fg2"]
    for x, y, r in ((36, 84, 13), (82, 80, 13), (60, 38, 14)):
        c.drop(x, y, r, 135, f, 2.4)
        c.circ(x, y, r * 0.5, f2)

def fire_whip(c, t):
    f, f2 = t["fg"], t["fg2"]
    pts = []
    for i in range(41):
        u = i / 40
        pts.append((26 + 70 * u, 64 - 22 * math.sin(u * 2 * math.pi) - 8 * (u - 0.5)))
    c.line(pts, 11, f)
    c.drop(100, 44, 10, -60, f2, 2.3)


def fire_breathing(c, t):
    f, f2, dk = t["fg"], t["fg2"], t["dk"]
    c.circ(40, 60, 22, f)
    c.rect(36, 70, 62, 94, f, 6)
    c.poly([(56, 56), (66, 62), (56, 68)], t["disc"])
    c.circ(36, 54, 4, dk)
    c.drop(78, 66, 12, 0, f2, 3.0)
    c.drop(96, 50, 7, -20, f2, 2.3)
    c.drop(96, 84, 7, 20, f2, 2.3)


def blazing_ring(c, t):
    f, f2 = t["fg"], t["fg2"]
    c.ring(64, 64, 25, 11, f)
    for k in range(6):
        a = k * 60 - 90
        x, y = pol(64, 64, 34, a)
        c.drop(x, y, 7, a, f2, 2.4)


def flame_charge(c, t):
    f, f2 = t["fg"], t["fg2"]
    c.poly([(104, 64), (68, 34), (68, 94)], f)
    c.rect(44, 53, 74, 75, f)
    c.drop(40, 64, 12, 180, f2, 3.0)
    c.drop(26, 44, 6, 180, f2, 2.4)
    c.drop(26, 84, 6, 180, f2, 2.4)


def flame_knives(c, t):
    f, f2 = t["fg"], t["fg2"]
    dagger(c, (98, 28), (34, 96), 20, f, f2)
    dagger(c, (30, 28), (94, 96), 20, f, f2)


def flame_shield(c, t):
    f, f2 = t["fg"], t["fg2"]
    c.poly([(30, 28), (98, 28), (98, 62), (86, 86), (64, 104), (42, 86), (30, 62)], f)
    c.drop(64, 68, 14, -90, f2, 2.3)
    c.circ(64, 72, 6, f)


def jet_propulsion(c, t):
    f, f2 = t["fg"], t["fg2"]
    c.poly([(64, 20), (36, 54), (92, 54)], f)
    c.rect(54, 50, 74, 76, f)
    c.drop(46, 86, 8, 90, f2, 3.0)
    c.drop(82, 86, 8, 90, f2, 3.0)
    c.drop(64, 88, 9, 90, f2, 3.2)


def leg_forms(c, t):
    f, f2 = t["fg"], t["fg2"]
    c.line([(46, 46), (30, 76), (46, 104)], 15, f)
    c.rect(40, 98, 66, 110, f, 5)
    c.line([(46, 46), (92, 24)], 15, f)
    c.poly([(86, 12), (106, 14), (112, 30), (98, 38), (88, 30)], f)
    taper_arc(c, 46, 46, 64, -12, 32, 14, f2, 2)


def lightning(c, t):
    f = t["fg"]
    c.poly([(78, 14), (38, 70), (60, 70), (48, 114), (92, 54), (68, 54), (88, 14)], t["fg2"])


# ================= WATER =================
def stream_the_water(c, t):
    f, f2 = t["fg"], t["fg2"]
    for y, col in ((50, f), (78, f2)):
        pts = [(24 + 80 * i / 40, y + 12 * math.sin(i / 40 * 2.2 * math.pi * 1.0 + 0.4)) for i in range(41)]
        c.line(pts, 11, col)


def water_bullet(c, t):
    f, f2 = t["fg"], t["fg2"]
    c.drop(80, 64, 20, 0, f, 2.2)
    c.drop(76, 70, 8, 0, f2, 2.0)
    for y, x0 in ((46, 34), (64, 24), (82, 34)):
        c.line([(x0, y), (x0 + 22, y)], 8, f2)


def water_whip(c, t):
    f, f2 = t["fg"], t["fg2"]
    pts = [pol(60, 70, 32, a) for a in frange(150, 360, 6)]
    pts += [(92 + 6 * math.sin(i / 8 * 3), 70 - 8 * i) for i in range(1, 6)]
    c.line([pol(60, 70, 32, a) for a in frange(150, 350, 6)], 11, f)
    c.drop(92, 36, 11, -80, f2, 2.4)
    c.line([pol(60, 70, 32, 150), (34, 94)], 11, f)


def water_shield(c, t):
    f, f2 = t["fg"], t["fg2"]
    c.poly([pol(64, 88, 42, a) for a in frange(180, 360, 6)], f)
    c.rect(22, 86, 106, 98, f, 4)
    c.arc(64, 88, 26, 195, 345, 8, t["disc"])
    c.circ(64, 88, 12, t["disc"])


def water_spout(c, t):
    f, f2 = t["fg"], t["fg2"]
    c.poly([(52, 44), (76, 44), (88, 96), (40, 96)], f)
    for x, y, r in ((50, 40, 14), (66, 32, 16), (82, 42, 13)):
        c.circ(x, y, r, f)
    c.line([(50, 64), (78, 64)], 6, t["dk"], False)
    c.line([(46, 80), (82, 80)], 6, t["dk"], False)
    c.ring(64, 100, 34, 8, f2) if False else c.line([(26, 104), (102, 104)], 9, f2)


def water_rings(c, t):
    f = t["fg"]
    c.circ(64, 64, 10, f)
    c.ring(64, 64, 27, 10, f)  # outline inside radius
    c.ring(64, 64, 45, 10, t["fg2"])


def ice_claws(c, t):
    f, f2 = t["fg"], t["fg2"]
    for xt, col in ((34, f2), (64, f), (94, f2)):
        c.poly([(xt - 11, 20), (xt + 11, 20), (xt - 22, 108)], col)

def shard(c, x, y, L, W, ang, col):
    t = math.radians(ang)
    ux, uy = math.cos(t), math.sin(t)
    nx, ny = -uy, ux
    c.poly([(x + ux * L / 2, y + uy * L / 2), (x + nx * W / 2, y + ny * W / 2),
            (x - ux * L / 2, y - uy * L / 2), (x - nx * W / 2, y - ny * W / 2)], col)


def ice_breath(c, t):
    f, f2, dk = t["fg"], t["fg2"], t["dk"]
    c.circ(90, 58, 22, f)
    c.rect(68, 68, 94, 94, f, 6)
    c.poly([(74, 54), (62, 61), (74, 68)], t["disc"])
    c.circ(92, 52, 4, dk)
    for a, d in ((180, 30), (150, 34), (210, 34)):
        x, y = pol(60, 62, d, a)
        shard(c, x, y, 42, 20, a, f2)


def water_cloak(c, t):
    f, f2, dk = t["fg"], t["fg2"], t["dk"]
    c.poly([(64, 20), (84, 30), (90, 56), (108, 104), (20, 104), (38, 56), (44, 30)], f)
    c.poly([(64, 38), (76, 48), (76, 66), (52, 66), (52, 48)], dk)
    c.line([(64, 72), (64, 100)], 6, f2, False)


def ice_spear(c, t):
    f, f2 = t["fg"], t["fg2"]
    c.line([(30, 98), (76, 52)], 11, f2)
    c.poly([(104, 24), (92, 56), (78, 66), (62, 52), (72, 38)], f)
    c.line([(92, 38), (72, 58)], 5, t["dk"], False)
    c.line([(26, 90), (40, 104)], 9, f)


def ice_prison(c, t):
    f, f2 = t["fg"], t["fg2"]
    c.rect(28, 28, 100, 42, f, 5)
    c.rect(28, 86, 100, 100, f, 5)
    for x in (34, 64, 94):
        c.rect(x - 7, 28, x + 7, 100, f2, 4)
    c.poly([(64, 14), (74, 28), (54, 28)], f)


def ice_sled(c, t):
    f, f2 = t["fg"], t["fg2"]
    c.rect(30, 62, 92, 76, f, 5)
    c.line([(40, 76), (40, 90)], 9, f)
    c.line([(82, 76), (82, 90)], 9, f)
    c.line([(14, 92), (92, 92), (108, 84), (110, 70)], 11, f)
    c.circ(52, 46, 9, f2)
    pts = [(24 + 80 * i / 20, 110 + 4 * math.sin(i)) for i in range(21)]
    c.line(pts, 6, f2)


def phase_change(c, t):
    f, f2, dk = t["fg"], t["fg2"], t["dk"]
    c.drop(64, 72, 32, -90, f, 2.1)
    snowflake(c, 64, 74, 20, 8, dk, tips=False)

def healing(c, t):
    f, f2 = t["fg"], t["fg2"]
    c.rect(50, 22, 78, 106, f, 6)
    c.rect(22, 50, 106, 78, f, 6)
    c.drop(100, 30, 8, -90, f2, 2.2)
    c.drop(28, 100, 8, -90, f2, 2.2)

def plantbending(c, t):
    g = (0xA6, 0xE3, 0x6E)
    f = t["fg"]
    pts1 = [pol(36, 90, 80, a) for a in frange(-72, -18, 3)]
    pts2 = [pol(94, 32, 80, a) for a in frange(108, 162, 3)]
    c.poly(pts1 + pts2[::-1] if False else pts1 + pts2, g)
    c.line([(36, 96), (92, 40)], 6, t["dk"], False)
    c.line([(28, 104), (40, 92)], 9, f)


def bloodbending(c, t):
    f, d = t["fg"], t["disc"]
    red = (0xC0, 0x1E, 0x3C)
    for x in (42, 60, 78):
        c.line([(x, 18), (x, 62)], 8, red)
        c.circ(x, 20, 7, red)
    c.rect(34, 70, 90, 108, f, 10)
    for x in (41, 55, 69, 83):
        c.rect(x - 6, 54, x + 6, 82, f, 6)
    c.rect(86, 76, 108, 94, f, 8)
    for x in (48, 62, 76):
        c.line([(x, 58), (x, 76)], 3, d, False)

# ================= EARTH =================
def earth_fists(c, t):
    f2 = t["fg2"]
    fist(c, t["fg"], t["dk"], -12)
    c.poly([(92, 36), (110, 40), (118, 58), (108, 74), (92, 66), (86, 50)], f2)
    c.line([(98, 46), (108, 58)], 4, t["dk"], False)
    c.poly([(86, 84), (96, 82), (98, 92), (88, 94)], f2)


def rock_column(c, t):
    f, f2 = t["fg"], t["fg2"]
    c.poly([(48, 102), (48, 28), (58, 14), (66, 26), (76, 16), (80, 102)], f)
    c.line([(48, 52), (80, 52)], 5, t["dk"], False)
    c.line([(48, 76), (80, 76)], 5, t["dk"], False)
    c.line([(12, 106), (116, 106)], 9, f2)
    c.poly([(24, 60), (36, 54), (40, 68), (28, 72)], f2)
    c.poly([(92, 38), (106, 34), (108, 48), (96, 52)], f2)


def earth_wall(c, t):
    f, f2 = t["fg"], t["fg2"]
    d = t["disc"]
    for row, y in enumerate((30, 54, 78)):
        c.rect(22, y, 106, y + 20, f if row != 1 else f2, 3)
    for x in (50, 78):
        c.rect(x - 2, 30, x + 2, 50, d)
        c.rect(x - 2, 78, x + 2, 98, d)
    for x in (36, 64, 92):
        c.rect(x - 2, 54, x + 2, 74, d)


def earth_gauntlet(c, t):
    f, f2, dk = t["fg"], t["fg2"], t["dk"]
    c.line([(26, 100), (62, 64)], 26, f2)
    c.line([(20, 94), (44, 118)], 6, dk, False)
    c.poly([pol(78, 50, 28, a) for a in (-90, -30, 30, 90, 150, 210)], f)
    c.line([(78, 28), (70, 52), (80, 74)], 5, dk, False)


def earthquake_stomp(c, t):
    f, f2 = t["fg"], t["fg2"]
    c.poly([(34, 22), (66, 22), (70, 46), (98, 58), (98, 72), (30, 72)], f)
    c.line([(64, 82), (50, 94), (60, 102), (40, 116)], 8, f2)
    c.line([(70, 82), (82, 92), (74, 102), (92, 114)], 8, f2)
    c.line([(26, 84), (16, 96)], 8, f2)
    c.line([(102, 84), (112, 96)], 8, f2)


def rrect(c, cx, cy, w, h, ang, col):
    a = math.radians(ang)
    pts = []
    for dx, dy in ((-w / 2, -h / 2), (w / 2, -h / 2), (w / 2, h / 2), (-w / 2, h / 2)):
        pts.append((cx + dx * math.cos(a) - dy * math.sin(a), cy + dx * math.sin(a) + dy * math.cos(a)))
    c.poly(pts, col)


def slab_shackles(c, t):
    f, f2, d = t["fg"], t["fg2"], t["disc"]
    c.line([(46, 52), (84, 80)], 10, f2)
    for x, y in ((36, 46), (92, 84)):
        rrect(c, x, y, 40, 48, -30, f)
        rrect(c, x, y, 18, 26, -30, d)


def mire(c, t):
    f, f2 = t["fg"], t["fg2"]
    c.d.ellipse((18, 74, 110, 106), fill=f2)
    for x, y, r in ((46, 58, 14), (72, 44, 10), (86, 62, 8)):
        c.ring(x, y, r, 7, f)


def earth_wave(c, t):
    f, f2 = t["fg"], t["fg2"]
    c.poly([(20, 104), (20, 84), (38, 64), (60, 46), (84, 40), (108, 52), (98, 64), (84, 60), (74, 72), (82, 104)], f)
    c.rect(86, 86, 108, 104, f2, 4)
    c.rect(54, 88, 70, 104, f2, 4)


def rock_gloves(c, t):
    f, f2, dk = t["fg"], t["fg2"], t["dk"]
    c.poly([(30, 64), (68, 50), (98, 66), (94, 100), (52, 108), (26, 92)], f)
    c.poly([(30, 54), (36, 24), (58, 16), (64, 46)], f2)
    c.poly([(70, 44), (78, 18), (102, 24), (100, 56)], f2)
    c.line([(40, 72), (64, 66), (84, 80)], 5, dk, False)
    c.line([(60, 82), (70, 98)], 5, dk, False)


def dust_cloud(c, t):
    f, f2 = t["fg"], t["fg2"]
    c.circ(44, 70, 20, f)
    c.circ(66, 54, 24, f)
    c.circ(88, 70, 18, f)
    c.rect(30, 70, 98, 90, f, 10)
    for x, y in ((34, 100), (60, 106), (88, 102)):
        c.circ(x, y, 6, f2)


def sand_spout(c, t):
    f, f2 = t["fg"], t["fg2"]
    c.poly([(26, 28), (102, 28), (74, 96), (54, 96)], f2)
    c.line([(34, 46), (94, 46)], 7, t["dk"], False)
    c.line([(46, 66), (82, 66)], 7, t["dk"], False)
    c.d.ellipse((24, 94, 104, 112), fill=f)


def seismic_sense(c, t):
    f, f2 = t["fg"], t["fg2"]
    c.d.ellipse((46, 64, 82, 108), fill=f)
    for x, y, r in ((50, 52, 6), (62, 46, 6), (74, 48, 6), (84, 56, 5)):
        c.circ(x, y, r, f)
    c.arc(64, 70, 44, 150, 210, 9, f2)
    c.arc(64, 70, 44, -30, 30, 9, f2)


def metalbending(c, t):
    f, f2 = t["fg"], t["fg2"]
    steel = (0xDD, 0xE3, 0xE6)
    c.poly([pol(64, 64, 38, a) for a in range(0, 360, 60)], steel)
    c.circ(64, 64, 15, t["disc"])
    c.line([(24, 104), (44, 86)], 8, f2)


def earth_armor(c, t):
    f, f2, dk = t["fg"], t["fg2"], t["dk"]
    c.poly([(10, 46), (40, 22), (88, 22), (118, 46), (108, 62), (94, 108), (34, 108), (20, 62)], dk)
    c.poly([(14, 46), (40, 27), (54, 35), (46, 58), (22, 60)], f)
    c.poly([(114, 46), (88, 27), (74, 35), (82, 58), (106, 60)], f)
    c.poly([(60, 40), (68, 40), (82, 66), (46, 66)], f2)
    c.poly([(42, 72), (86, 72), (80, 103), (48, 103)], f)


def lavabending(c, t):
    f, f2 = t["fg"], t["fg2"]
    c.drop(64, 52, 24, -90, f, 1.9)
    c.circ(56, 56, 7, f2)
    c.d.ellipse((24, 88, 104, 108), fill=f)

# ================= AIR =================
def air_blast(c, t):
    f, f2 = t["fg"], t["fg2"]
    for k in range(4):
        pts = []
        for i in range(0, 15):
            r = 8 + 36 * i / 14
            pts.append(pol(64, 64, r, k * 90 + 100 * i / 14))
        c.line(pts, 11, f)
    c.circ(64, 64, 8, f)


def air_ball(c, t):
    f, f2 = t["fg"], t["fg2"]
    c.circ(64, 64, 44, f)
    c.line(spiral(64, 64, 4, 32, 2.2, 0, 70), 6, f2)


def air_shield(c, t):
    f, f2 = t["fg"], t["fg2"]
    c.arc(64, 92, 46, 180, 360, 11, f)
    c.line([(12, 94), (116, 94)], 9, f)
    c.line(spiral(64, 76, 3, 17, 1.4, 0, 40), 9, f)


def air_swipe(c, t):
    f, f2 = t["fg"], t["fg2"]
    taper_arc(c, 22, 104, 74, -90, -8, 30, f, 2)
    taper_arc(c, 22, 104, 46, -86, -14, 12, f, 2)

def air_pull(c, t):
    f, f2 = t["fg"], t["fg2"]
    for a in (-90, 0, 90, 180):
        tip = pol(64, 64, 18, a)
        b1 = pol(64, 64, 42, a + 20)
        b2 = pol(64, 64, 42, a - 20)
        c.poly([tip, b1, b2], f)
        c.line([pol(64, 64, 46, a), pol(64, 64, 58, a)], 9, f)
    c.circ(64, 64, 6, f)


def wind_run(c, t):
    f, f2 = t["fg"], t["fg2"]
    c.poly([(70, 34), (92, 34), (94, 62), (114, 72), (114, 92), (70, 92)], f)
    c.rect(70, 92, 114, 100, f2, 3)
    c.line([(12, 44), (56, 44)], 10, f)
    c.line([(24, 64), (60, 64)], 10, f)
    c.line([(12, 84), (56, 84)], 10, f)

def aircupressure(c, t):
    f, f2 = t["fg"], t["fg2"]
    c.circ(46, 46, 9, f)
    for a in range(0, 360, 60):
        c.line([pol(46, 46, 20, a), pol(46, 46, 32, a)], 8, f)
    c.line([(110, 112), (66, 68)], 28, f)
    c.line([(110, 112), (66, 68)], 12, f2)

def air_scooter(c, t):
    f, f2 = t["fg"], t["fg2"]
    c.circ(64, 82, 30, f2)
    c.ring(64, 82, 30, 9, f)
    c.line(spiral(64, 82, 4, 16, 1.4, 0, 30), 8, f)
    c.circ(64, 32, 12, f)
    c.line([(64, 40), (64, 56)], 10, f)


def air_spout(c, t):
    f, f2 = t["fg"], t["fg2"]
    c.circ(64, 28, 11, f)
    for y, w in ((50, 28), (70, 20), (90, 12)):
        c.d.ellipse((64 - w, y - 8, 64 + w, y + 8), outline=f, width=8)
    c.line([(64, 98), (64, 112)], 9, f)


def spiritual_projection(c, t):
    f, f2, dk = t["fg"], t["fg2"], t["rim"]
    c.ring(64, 62, 44, 8, dk)
    c.circ(64, 38, 12, f)
    c.poly([(50, 54), (78, 54), (86, 82), (42, 82)], f)
    c.d.ellipse((26, 78, 102, 100), fill=f)


def yangchen_suffocation(c, t):
    f, f2 = t["fg"], t["fg2"]
    c.circ(54, 52, 16, f)
    c.d.pieslice((22, 70, 86, 134), 180, 360, fill=f)
    c.line(spiral(54, 52, 42, 24, 1.3, 20, 60), 7, f)
    c.line([(94, 46), (110, 62)], 7, f)
    c.line([(110, 46), (94, 62)], 7, f)
    c.circ(98, 84, 5, f)


def air_bomb(c, t):
    f, f2 = t["fg"], t["fg2"]
    c.rect(44, 18, 84, 58, f, 10)
    for x in (56, 68, 80):
        c.line([(x - 6, 18), (x - 6, 32)], 4, f2, False)
    c.arc(64, 62, 34, 20, 160, 10, f)
    c.arc(64, 62, 52, 28, 152, 10, f)


def breath_of_wind(c, t):
    f, f2 = t["fg"], t["fg2"]
    c.d.ellipse((14, 50, 50, 78), fill=f)
    c.d.ellipse((24, 58, 40, 70), fill=t["disc"])
    for y, dy in ((36, -14), (64, 0), (92, 14)):
        pts = [(58 + 46 * i / 20, y + dy * i / 20 + 5 * math.sin(i / 20 * 6)) for i in range(21)]
        c.line(pts, 9, f)


def air_blades(c, t):
    f, f2 = t["fg"], t["fg2"]
    d = t["disc"]
    for cx, cy, ang in ((44, 44, 0), (84, 84, 180)):
        pass
    taper_arc(c, 56, 70, 36, 150, 330, 26, f, 2)
    taper_arc(c, 72, 58, 36, -30, 150, 26, f, 2)


def directed_funnel(c, t):
    f, f2 = t["fg"], t["fg2"]
    c.poly([(18, 56), (18, 72), (108, 98), (108, 30)], f)
    for x in (46, 70, 94):
        c.line([(x, 30), (x, 100)], 5, f2, False)
    c.line([(0, 0), (0, 0)], 1, f2, False)


def tornado(c, t):
    f, f2 = t["fg"], t["fg2"]
    ws = [(84, 0), (66, 10), (50, -6), (34, 8), (18, 0)]
    for i, (w, off) in enumerate(ws):
        y = 28 + i * 17
        c.rect(64 + off - w / 2, y, 64 + off + w / 2, y + 11, f, 5)
    c.circ(104, 30, 5, f2)
    c.circ(26, 98, 5, f2)


def concussive_wake(c, t):
    f, f2 = t["fg"], t["fg2"]
    c.circ(22, 64, 8, f)
    for r in (28, 50, 72):
        c.arc(22, 64, r, -42, 42, 10, f)


# ================= registry =================
FAMILIES = [
    ("fire", [("fire_fists", fire_fists), ("fire_stream", fire_stream), ("fire_blade", fire_blade),
              ("fireball_barrage", fireball_barrage), ("fire_whip", fire_whip), ("fire_breathing", fire_breathing),
              ("blazing_ring", blazing_ring), ("flame_charge", flame_charge), ("flame_knives", flame_knives),
              ("flame_shield", flame_shield), ("jet_propulsion", jet_propulsion), ("leg_forms", leg_forms),
              ("lightning", lightning)]),
    ("water", [("stream_the_water", stream_the_water), ("water_bullet", water_bullet), ("water_whip", water_whip),
               ("water_shield", water_shield), ("water_spout", water_spout), ("water_rings", water_rings),
               ("ice_claws", ice_claws), ("ice_breath", ice_breath), ("water_cloak", water_cloak),
               ("ice_spear", ice_spear), ("ice_prison", ice_prison), ("ice_sled", ice_sled),
               ("phase_change", phase_change), ("healing", healing), ("plantbending", plantbending),
               ("bloodbending", bloodbending)]),
    ("earth", [("earth_fists", earth_fists), ("rock_column", rock_column), ("earth_wall", earth_wall),
               ("earth_gauntlet", earth_gauntlet), ("earthquake_stomp", earthquake_stomp),
               ("slab_shackles", slab_shackles), ("mire", mire), ("earth_wave", earth_wave),
               ("rock_gloves", rock_gloves), ("dust_cloud", dust_cloud), ("sand_spout", sand_spout),
               ("seismic_sense", seismic_sense), ("metalbending", metalbending), ("earth_armor", earth_armor),
               ("lavabending", lavabending)]),
    ("air", [("air_blast", air_blast), ("air_ball", air_ball), ("air_shield", air_shield),
             ("air_swipe", air_swipe), ("air_pull", air_pull), ("wind_run", wind_run),
             ("aircupressure", aircupressure), ("air_scooter", air_scooter), ("air_spout", air_spout),
             ("air_blades", air_blades), ("spiritual_projection", spiritual_projection),
             ("yangchen_suffocation", yangchen_suffocation), ("air_bomb", air_bomb),
             ("breath_of_wind", breath_of_wind), ("directed_funnel", directed_funnel),
             ("tornado", tornado), ("concussive_wake", concussive_wake)]),
]


def render(el, fn, name):
    th = LAVA if name == "lavabending" else THEME[el]
    c = Cv(th)
    fn(c, th)
    return c.final()


def sheet(icons, scale_px, path, cols=9):
    """icons: list of (element, [(id, img32)]). scale_px: displayed icon size."""
    font = ImageFont.load_default()
    cw, ch = max(scale_px + 24, 132), scale_px + 22
    panels = []
    for bg in ((128, 128, 128), (24, 24, 28)):
        rows = sum(math.ceil(len(v) / cols) for _, v in icons)
        im = Image.new("RGB", (cols * cw, rows * ch + 6), bg)
        d = ImageDraw.Draw(im)
        txt = (255, 255, 255) if bg[0] < 100 else (0, 0, 0)
        r = 0
        for el, items in icons:
            for i, (nm, img) in enumerate(items):
                x = (i % cols) * cw + (cw - scale_px) // 2
                y = (r + i // cols) * ch + 3
                small = img if scale_px == 96 else img.resize((16, 16), Image.LANCZOS)
                big = small.resize((scale_px, scale_px), Image.NEAREST)
                im.paste(big, (x, y), big)
                tw = d.textlength(nm, font=font)
                d.text(((i % cols) * cw + (cw - tw) / 2, y + scale_px + 4), nm, fill=txt, font=font)
            r += math.ceil(len(items) / cols)
        panels.append(im)
    out = Image.new("RGB", (panels[0].width, panels[0].height * 2))
    out.paste(panels[0], (0, 0))
    out.paste(panels[1], (0, panels[0].height))
    out.save(path)


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(EVID, exist_ok=True)
    groups = []
    n = 0
    for el, items in FAMILIES:
        lst = []
        for name, fn in items:
            img = render(el, fn, name)
            img.save(os.path.join(OUT, name + ".png"))
            lst.append((name, img))
            n += 1
        groups.append((el, lst))
    sheet(groups, 96, os.path.join(EVID, "icons_32.png"))
    sheet(groups, 64, os.path.join(EVID, "icons_16.png"))
    print("wrote", n, "icons")


if __name__ == "__main__":
    sys.exit(main())
