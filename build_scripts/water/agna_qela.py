"""Agna Qel'a, the Northern Water Tribe's ice city (water spec section 3; Task 8; AM-20, AM-21).

Canon: huge, multi-tiered, built into and out of giant ice cliffs, "built almost completely using
ice", structural supports of whale bone, carvings on the facades, high walls of ice with an ice
gate, an offshore field of engineered iceberg spikes, a canal network with a lock passable only by
waterbending, the Royal Palace on the highest tier and the Spirit Oasis behind it.

ONE template, 112 x 92 x 112 (WW-S1: <= 112 x 112 horizontally). Template-local, x east, z south,
y up; structure JSON start_height -5, so template y 5 (the bay's surface) sits at terrain level.
Front (south) to back (north):

    z 97..111  the bay: water y 4..5 over a floor at y 3, lit by invisible waterlogged light blocks
               (C-5), an offshore field of blue-ice spikes leaning outward, a clear lane to the gate
    z 90..96   the curtain wall, top y 33 (28 above the water): buttresses, recessed pointed arches,
               a crenellated walk; the gatehouse (x 41..71, to y 46) carries the Water Tribe emblem
               (crescent moon over three waves) on its seaward face above the blue-ice water gate;
               the canal lock IS the gate passage: stone (54, 6, 93) facing west, the bay (surface
               5) -> the main canal (surface 8)
    tiers      four stepped tiers, 8 apart, their fronts curving out toward the sea:
               T1 top y 9, T2 17, T3 25, T4 33. Each of T1..T3 has a canal at the foot of the next
               tier's wall (surface = top - 1), joined by waterfalls through spill channels and from
               whale-bone pipes; the grand staircase climbs the axis from the T1 gate plaza to the
               palace plaza in one run of 16 steps on arches over the canals
    T4         the palace plateau x 28..84, z 17..60 (pieces/agna_qela_palace)
    z 0..16    the Spirit Oasis cove at the foot of the north ice cliff (pieces/spirit_oasis); its
               moon gate opens onto the palace's rear terrace (AM-18)
    flanks     ice-cliff masses x <= ~7 and x >= ~104, rising to y ~56 and falling to headlands
               round the bay; cliff waterfalls feed the canals and the bay
    T3 west    the armory and its training yard (pieces/agna_qela_armory)
    T3 east    Pakku's school (pieces/pakku_school) and two domed healing huts (pieces/healing_hut)

Everything else is generated: varied domed houses, slender spired towers and barrel-vaulted halls,
each with arched doors and windows, light-blue trim bands, whale-bone ribs in the large spans and
one carved-ice block over its door.

    python build_scripts/water/agna_qela.py
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import water_nbt as W
import agna_qela_style as A
from canal_lock import build_lock
import agna_qela_palace as PAL
import agna_qela_school as SCH
import spirit_oasis as OAS

SIZE = (112, 92, 112)
TOP = {1: 9, 2: 17, 3: 25, 4: 33}
BAY_FLOOR, BAY_SURFACE = 3, 5
WALL_Z0, WALL_Z1, WALL_TOP = 90, 96, 33
FACE_Z, FRONT_Z = WALL_Z1, WALL_Z1 + 2     # curtain face; the gatehouse's protruding face
GATEHOUSE = (41, 71, 48)                 # x0, x1, top
LOCK_STONE = (54, 6, 93)                 # facing west; chamber x 55..57, z 90..96
AXIS = 56
CANAL_W = 4                              # the tier canals and the main canal, 4 wide
HOUSE_CHESTS = 4                         # the GameTest pins 5 novice chests: these + the school's
BASE_Y = 3                               # lowest layer the city writes on land

PALACE_AT = (28, 31, 17)
OASIS_AT = (32, 31, 0)
SCHOOL_AT = (85, 25, 14)
HUTS_AT = [(85, 25, 2), (95, 25, 2)]
ARMORY_AT = (8, 25, 3)

# (module, function, (x, y, z) offset): the buildings composed into the city
LOTS = [
    ('agna_qela_palace', 'palace_piece', PALACE_AT),
    ('agna_qela_palace', 'armory_piece', ARMORY_AT),
    ('spirit_oasis', 'piece', OASIS_AT),
    ('agna_qela_school', 'school_piece', SCHOOL_AT),
    ('agna_qela_school', 'healing_hut_piece', HUTS_AT[0]),
    ('agna_qela_school', 'healing_hut_piece', HUTS_AT[1]),
]

NOVICE_LOOT = A.NOVICE_LOOT
AIR, WATER = 'minecraft:air', 'minecraft:water'


# --- the plan of the city (columns) ------------------------------------------------------------

def edge3(x):
    return 70 - (x - AXIS) ** 2 / 250.0


def edge2(x):
    return 79 - (x - AXIS) ** 2 / 250.0


def slope_factor(x, c):
    s = 2 * (x - AXIS) / c
    return math.sqrt(1 + s * s)


def cliff_west(z):
    w = 4 + int(round(1.5 + 1.5 * math.sin(z / 6.3 + 1)))
    if z >= 97:
        w += int((z - 97) * 0.5)
    return w


def cliff_east(z):
    e = 107 - int(round(1.5 + 1.5 * math.sin(z / 5.7)))
    if z >= 97:
        e -= int((z - 97) * 0.5)
    return e


def zone(x, z):
    """'cliff', 'bay', 'wall', or a tier number 1..4."""
    if x <= cliff_west(z) or x >= cliff_east(z) or z <= 1:
        return 'cliff'
    if z <= 16 and (28 <= x <= 31 or 81 <= x <= 84):
        return 'cliff'
    if z > WALL_Z1:
        return 'bay'
    if z >= WALL_Z0:
        return 'wall'
    if 28 <= x <= 84 and z <= 60:
        return 4
    if z <= edge3(x):
        return 3
    if z <= edge2(x):
        return 2
    return 1


def cliff_height(x, z):
    h = 52 + 5 * math.sin(z / 9.0 + x / 6.0) + 2 * math.sin(z / 5.3 + x * 0.21)
    if z <= 1:
        h = 62 + 4 * math.sin(x / 6.0)
    if z <= 16 and (28 <= x <= 31 or 81 <= x <= 84):
        h = 58 + 4 * math.sin(x * 0.9 + z / 4.0)
    if z > 72:
        h -= (z - 72) * 0.95
    # the cliff steps down toward the city: a ledge on its inner edge
    inner = min(abs(x - cliff_west(z)), abs(cliff_east(z) - x)) if 0 < x < 111 else 9
    if z > 1 and inner <= 1 and not (z <= 16 and 28 <= x <= 84):
        h -= 6
    return max(int(h), 9)


TAPER_FLOOR = 4


def taper_cap(x, z):
    """Height cap that eases the outer cliffs (west, east, north) down to the template floor in
    irregular packed-ice and snow steps instead of a sheer cut face. Only flank and north-rim
    columns; the sea (south) side and the oasis cove's back (x 28..84 at the north) are left."""
    if z > 96:
        return None
    d = min(x, 111 - x, z)
    if 28 <= x <= 84 and z <= 16:
        return None
    if d > 7:
        return None
    n = W.noise(x, 3, z, 94) + 0.6 * math.sin(z / 3.1 + x * 0.7)
    return int(round(5 + d * 5.4 + 2.6 * n + 2.0 * math.sin(z / 7.0 + d)))


def taper_exposed(c, x, y, z):
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        n = (x + dx, z + dz)
        if n in c.top and c.zone[n] == 'cliff' and c.top[n] < y:
            return True
        if n not in c.top:
            return True
    return False


class City:
    def __init__(self):
        self.b = {}
        self.entities = []
        self.zone = {}
        self.top = {}
        self.canal = {}          # (x, z) -> surface y
        self.reserved = set()    # columns houses must not use
        self.npcs = []
        self.chests = 0
        for x in range(SIZE[0]):
            for z in range(SIZE[2]):
                zn = zone(x, z)
                self.zone[(x, z)] = zn
                if zn == 'cliff':
                    h = cliff_height(x, z)
                    cap = taper_cap(x, z)
                    self.top[(x, z)] = h if cap is None else max(TAPER_FLOOR + 2, min(h, cap))
                elif zn == 'bay':
                    self.top[(x, z)] = BAY_FLOOR
                elif zn == 'wall':
                    self.top[(x, z)] = WALL_TOP
                else:
                    self.top[(x, z)] = TOP[zn]

    def put(self, pos, name, props=None, be=None):
        W.put(self.b, pos, name, props, be)

    def get(self, pos):
        v = self.b.get(pos)
        return v[0] if v else None


# --- terrain --------------------------------------------------------------------------------

def terrain(c):
    for (x, z), zn in c.zone.items():
        top = c.top[(x, z)]
        if zn == 'bay':
            c.put((x, BAY_FLOOR, z), A.PACKED)
            for y in (4, 5):
                W.water(c.b, (x, y, z))
            for y in range(6, 10):
                c.put((x, y, z), AIR)
            continue
        if zn == 'cliff':
            top = c.top[(x, z)]
            for y in range(BASE_Y, top + 1):
                stratum = (y + int(round(2 * math.sin(x / 5.0 + z / 7.0)))) % 8 == 0
                blk = A.BLUE if stratum and 6 < y < top - 1 else A.PACKED
                if y > TAPER_FLOOR and taper_exposed(c, x, y, z):
                    r = W.noise(x // 2, y // 2, z // 2, 95)
                    blk = A.SNOW if r < 0.72 else (A.BLUE if r > 0.95 else A.PACKED)
                c.put((x, y, z), blk)
            c.put((x, top, z), A.SNOW)
            c.put((x, top - 1, z), A.SNOW)
            continue
        for y in range(BASE_Y, top):
            c.put((x, y, z), A.PACKED)
        c.put((x, top, z), A.SNOW)


def lower_neighbours(c, x, z):
    out = []
    for d, (dx, dz) in A.DIRS.items():
        n = (x + dx, z + dz)
        if n not in c.zone:
            continue
        zn = c.zone[n]
        if zn in (1, 2, 3, 4) and c.top[n] < c.top[(x, z)] and c.zone[(x, z)] in (2, 3, 4):
            out.append((d, c.top[n]))
    return out


def faces(c):
    """Tier fronts: white with a packed-ice base course, a light-blue trim band under a packed-ice
    coping, pointed blind arches (blue-ice backs) alternating with packed-ice pilasters, and a
    white slab parapet along the edge."""
    for (x, z), zn in list(c.zone.items()):
        if zn not in (2, 3, 4):
            continue
        lows = lower_neighbours(c, x, z)
        if not lows:
            continue
        top = c.top[(x, z)]
        low = min(t for _, t in lows)
        d = max(lows, key=lambda t: top - t[1])[0]
        along = x if d in ('north', 'south') else z
        k = along % 6
        for y in range(low + 1, top + 1):
            if y == top:
                blk = A.PACKED
            elif y == top - 1:
                blk = A.TRIM
            elif y == low + 1:
                blk = A.PACKED
            elif k == 0:
                blk = A.PACKED
            else:
                blk = A.SNOW
            c.put((x, y, z), blk)
        # blind arch: 3 wide, centred on k == 3, recessed one cell (blue-ice back)
        if k in (2, 3, 4) and top - low >= 7:
            fx, fz = A.DIRS[d]
            rows = top - low - 3
            for v in range(rows):
                y = low + 2 + v
                if k != 3 and v == rows - 1:
                    continue
                c.put((x, y, z), AIR)
                c.put((x - fx, y, z - fz), A.BLUE)
        c.put((x, top + 1, z), A.SLAB, {'type': 'bottom', 'waterlogged': 'false'})


# --- canals ---------------------------------------------------------------------------------

def make_canal(c, x, z, surface):
    c.canal[(x, z)] = surface
    c.put((x, surface - 2, z), A.PACKED)
    W.water(c.b, (x, surface - 1, z))
    W.water(c.b, (x, surface, z))
    for y in range(surface + 1, surface + 3):
        c.put((x, y, z), AIR)


def canals(c):
    for (x, z), zn in list(c.zone.items()):
        if zn == 1 and 0 < z - edge2(x) <= CANAL_W * slope_factor(x, 250):
            make_canal(c, x, z, TOP[1] - 1)
        elif zn == 2 and 0 < z - edge3(x) <= CANAL_W * slope_factor(x, 250):
            make_canal(c, x, z, TOP[2] - 1)
        elif zn == 3 and 29 <= x <= 83 and 61 <= z <= 60 + CANAL_W:
            make_canal(c, x, z, TOP[3] - 1)
    # the main canal from the lock's upper stub to the T1 canal, and two branch canals
    for z in range(70, WALL_Z0 - 3):
        for x in range(54, 54 + CANAL_W):
            if c.zone[(x, z)] == 1 and (x, z) not in c.canal:
                make_canal(c, x, z, TOP[1] - 1)
        for x in (21, 22, 23, 89, 90, 91):
            if c.zone[(x, z)] == 1 and (x, z) not in c.canal and z <= WALL_Z0 - 5:
                make_canal(c, x, z, TOP[1] - 1)
    # quays: the street cells along every canal are packed ice
    for (x, z) in list(c.canal):
        for dx, dz in A.DIRS.values():
            n = (x + dx, z + dz)
            if n in c.zone and n not in c.canal and c.zone[n] in (1, 2, 3):
                if c.top[n] == c.canal[(x, z)] + 1:
                    c.put((n[0], c.top[n], n[1]), A.PACKED)


def spill(c, x0, x1, upper, lower_surface):
    """A spill channel from a canal on tier `upper` straight south to the tier's front, and the
    waterfall it pours over the edge into the canal below."""
    surface = TOP[upper] - 1
    for x in range(x0, x1 + 1):
        zs = [z for z in range(SIZE[2]) if c.zone[(x, z)] == upper]
        zfront = max(zs)
        zc = min(z for z in range(SIZE[2]) if (x, z) in c.canal and c.canal[(x, z)] == surface)
        for z in range(zc, zfront + 1):
            if (x, z) not in c.canal:
                make_canal(c, x, z, surface)
            c.reserved.add((x, z))
        lip = (x, surface, zfront + 1)
        c.put(lip, WATER, {'level': '1'})
        for y in range(lower_surface + 1, surface):
            c.put((x, y, zfront + 1), WATER, {'level': '8'})
        assert c.canal.get((x, zfront + 1)) == lower_surface, ('spill misses the canal', x, zfront)
        # the channel's mouth framed in whale bone
        c.put((x, surface + 1, zfront), A.AIR)
    for x in (x0 - 1, x1 + 1):
        zf = max(z for z in range(SIZE[2]) if c.zone[(x, z)] == upper)
        for y in range(surface - 1, surface + 3):
            W.bone(c.b, (x, y, zf))
    for x in range(x0 - 1, x1 + 2):
        zf = max(z for z in range(SIZE[2]) if c.zone[(x0, z)] == upper)
        W.bone(c.b, (x, surface + 2, zf), 'x')


def pipe(c, x, z_face, y, lower_surface):
    """A whale-bone pipe through a tier wall, its source pouring into the canal below."""
    W.bone(c.b, (x, y + 1, z_face), 'z')
    W.bone(c.b, (x, y + 1, z_face + 1), 'z')
    W.water(c.b, (x, y, z_face + 1))
    c.put((x, y, z_face), A.BLUE)
    W.seal_cell(c.b, (x, y, z_face + 1), A.BLUE, below=False)    # a blue-ice cradle holds the source
    for yy in range(lower_surface + 1, y):
        c.put((x, yy, z_face + 1), WATER, {'level': '8'})
    assert c.canal.get((x, z_face + 1)) == lower_surface


def cliff_fall(c, x, z, toward, lower_surface, height):
    """A waterfall from a notch in the cliff face into the canal (or bay) at (x, z)."""
    fx, fz = A.DIRS[toward]
    src = (x - fx, height, z - fz)
    W.water(c.b, src)
    c.put((src[0], height + 1, src[2]), A.PACKED)
    for dy in (-1, 0, 1):
        for s in (-1, 1):
            p = (src[0] + s * abs(fz), height + dy, src[2] + s * abs(fx))
            c.put(p, A.BLUE)
    c.put((x, height, z), WATER, {'level': '1'})
    W.seal_cell(c.b, src, A.BLUE)                       # back and floor of the notch hold the source
    for y in range(lower_surface + 1, height):
        c.put((x, y, z), WATER, {'level': '8'})


# --- the curtain wall, the gate, the lock --------------------------------------------------

def emblem_cells():
    """The Water Tribe emblem, original pixel art: a light-blue ring round a white disc, a
    crescent moon above three curling wave crests. Returns {(u, v): block}, u -11..11, v 0..22."""
    out = {}
    cy, R = 11, 11.4
    for u in range(-12, 13):
        for v in range(0, 23):
            d = math.hypot(u, v - cy)
            if d <= R - 1.3:
                out[(u, v)] = A.WHITE
            elif d <= R:
                out[(u, v)] = A.TRIM
    # crescent moon, opening to the upper right
    for u in range(-12, 13):
        for v in range(0, 23):
            if math.hypot(u + 0.5, v - 15.5) <= 4.8 and math.hypot(u - 2.0, v - 17.0) > 4.3:
                out[(u, v)] = 'minecraft:blue_concrete'
    crest = ["..###..",
             ".#...#.",
             "#..#..#",
             "#..##..",
             "##.....",
             ".######"]
    for u0 in (-9, -3, 3):
        for row, line in enumerate(crest):
            v = 10 - row
            for i, ch in enumerate(line):
                if ch == '#':
                    out[(u0 + i - 1, v)] = 'minecraft:blue_concrete'
    for u in range(-9, 10):                                  # the sea line beneath the crests
        out[(u, 3)] = A.BLUE
    return out


def curtain_wall(c):
    gx0, gx1, gtop = GATEHOUSE
    for (x, z), zn in c.zone.items():
        if zn != 'wall':
            continue
        top = gtop if gx0 <= x <= gx1 else WALL_TOP
        for y in range(BASE_Y, top + 1):
            c.put((x, y, z), A.PACKED)
        c.top[(x, z)] = top
    xs = [x for x in range(SIZE[0]) if c.zone[(x, LOCK_STONE[2])] == 'wall']
    wx0, wx1 = min(xs), max(xs)
    # seaward face z 94: white above a packed-ice footing, trim band, crenellations
    for x in range(wx0, wx1 + 1):
        top = gtop if gx0 <= x <= gx1 else WALL_TOP
        for y in range(BASE_Y, top + 1):
            c.put((x, y, FACE_Z), A.PACKED if y <= 7 else (A.TRIM if y == top - 3 else A.SNOW))
        c.put((x, top + 1, FACE_Z), A.SLAB, {'type': 'bottom', 'waterlogged': 'false'})
        c.put((x, top + 1, WALL_Z0), A.SLAB, {'type': 'bottom', 'waterlogged': 'false'})
        for z in range(WALL_Z0 + 1, WALL_Z1):
            c.put((x, top, z), A.PACKED if WALL_Z0 + 1 < z < WALL_Z1 - 1 else A.SNOW)
    # gatehouse front protrudes to z 96
    for x in range(gx0, gx1 + 1):
        for z in (FACE_Z + 1, FRONT_Z):
            for y in range(BASE_Y, gtop + 1):
                c.put((x, y, z), A.PACKED if y <= 7 else (A.TRIM if y == gtop - 3 else A.SNOW))
            c.zone[(x, z)] = 'wall'
        c.put((x, gtop + 1, FRONT_Z), A.SLAB, {'type': 'bottom', 'waterlogged': 'false'})
        for z in (FACE_Z + 1, FRONT_Z):
            c.put((x, gtop, z), A.PACKED)
    # buttresses and recessed arches along the curtain (not the gatehouse)
    bx = [x for x in range(wx0 + 4, wx1 - 2, 8) if not gx0 - 2 <= x <= gx1 + 2]
    for x in bx:
        for dx in (-1, 0, 1):
            for z, ytop in ((FACE_Z + 1, 29), (FRONT_Z, 21)):
                for y in range(BASE_Y, ytop + 1):
                    c.put((x + dx, y, z), A.PACKED if y <= 7 else A.SNOW)
                c.zone[(x + dx, z)] = 'wall'
            c.put((x + dx, 21, FRONT_Z), A.TRIM)
            c.put((x + dx, 29, FACE_Z + 1), A.TRIM)
        c.put((x, 30, FACE_Z + 1), A.PACKED)
        c.put((x, 31, FACE_Z + 1), A.TRIM)
        c.put((x, 32, FACE_Z + 1), 'minecraft:end_rod', {'facing': 'up'})
    for i in range(len(bx) - 1):
        mid = (bx[i] + bx[i + 1]) // 2
        cells = A.arch_cells(5, 17)
        for u, v in cells:
            c.put((mid + u, 9 + v, FACE_Z), AIR)
            c.put((mid + u, 9 + v, FACE_Z - 1), A.BLUE)
        for u in (-3, 3):
            for v in range(0, 15):
                c.put((mid + u, 9 + v, FACE_Z), A.TRIM if v == 0 else A.SNOW)
    # the gatehouse's blind arcade either side of the emblem
    for xm in (gx0 + 5, gx1 - 5):
        for u, v in A.arch_cells(5, 15):
            c.put((xm + u, 26 + v, FRONT_Z), AIR)
            c.put((xm + u, 26 + v, FRONT_Z - 1), A.BLUE)
    # the emblem, large on the gatehouse face above the gate
    for (u, v), blk in emblem_cells().items():
        c.put((AXIS + u, 22 + v, FRONT_Z), blk)
    # the blue-ice water gate: a tall pointed arch recessed through the gatehouse front, voussoirs of blue ice
    arch = A.arch_cells(13, 18)
    aset = set(arch)
    for u, v in arch:
        for z in (FACE_Z + 1, FRONT_Z):
            y = 4 + v
            if y <= 5:
                W.water(c.b, (AXIS + u, y, z))
            else:
                c.put((AXIS + u, y, z), AIR)
    for u in range(-9, 10):
        for v in range(0, 21):
            if (u, v) in aset:
                continue
            near = any((u + du, v + dv) in aset for du in (-2, -1, 0, 1, 2) for dv in (-2, -1, 0, 1, 2))
            if near:
                c.put((AXIS + u, 4 + v, FRONT_Z), A.BLUE)
                c.put((AXIS + u, 4 + v, FACE_Z + 1), A.BLUE)
    # the inner face of the arch: back wall z 94 blue ice except the tunnel mouth
    for u, v in arch:
        if 6 <= 4 + v:
            c.put((AXIS + u, 4 + v, FACE_Z), A.PACKED)
    # towers: two gate towers and two end bastions, with spires
    for tx in (38, 74):
        A.tower(c.b, tx, BASE_Y, LOCK_STONE[2] + 1, 4, 52, 300 + tx, spire_h=17, base_course=A.PACKED)
        for dx, dz in A.disc(4):
            c.zone[(tx + dx, LOCK_STONE[2] + 1 + dz)] = 'wall'
    for tx in (wx0 + 3, wx1 - 3):
        A.tower(c.b, tx, BASE_Y, LOCK_STONE[2], 3, 36, 310 + tx, spire_h=13)
        for dx, dz in A.disc(3):
            c.zone[(tx + dx, LOCK_STONE[2] + dz)] = 'wall'
    return wx0, wx1


def gate_and_lock(c):
    sx, sy, sz = LOCK_STONE
    # the passage through the wall above the lock: air x 55..57 to y 17 with a pointed vault,
    # whale-bone ribs arching over it every other cell
    for z in range(WALL_Z0, WALL_Z1 + 1):
        for x in range(53, 60):
            for y in range(10, 20):
                u = x - AXIS
                if abs(u) <= 2 and y <= 16 - max(0, abs(u) - 1) * 2 + (1 if abs(u) <= 1 else 0):
                    c.put((x, y, z), AIR)
        if z % 2 == 1:
            for x, y in ((53, 10), (53, 11), (53, 12), (54, 13), (54, 14), (55, 15), (55, 16),
                         (56, 17), (57, 16), (57, 15), (58, 14), (58, 13), (59, 12), (59, 11),
                         (59, 10)):
                W.bone(c.b, (x, y, z), 'z' if y < 15 else 'x')
    build_lock(c.b, LOCK_STONE, 'west', lower_len=1, upper_len=2, lower_open=True, upper_open=True)
    # the bender's gallery beside the chamber (w = -1 is x 53) widened to x 51..53, lit
    for z in range(WALL_Z0, WALL_Z1 + 1):
        for x in (51, 52):
            c.put((x, 5, z), A.PACKED)
            for y in range(6, 10):
                c.put((x, y, z), AIR)
    W.lantern(c.b, (51, 6, WALL_Z0 + 1))
    W.lantern(c.b, (51, 6, WALL_Z1 - 1))
    W.facing(c.b, (50, 7, LOCK_STONE[2]), 'avatarbending:carved_ice_wave', 'east')
    # steps down into the gallery from the gate plaza (T1 walk 10 -> gallery walk 6)
    for k, z in enumerate((WALL_Z0 - 3, WALL_Z0 - 2, WALL_Z0 - 1)):
        for x in (51, 52, 53):
            for y in range(8 - k, 10):
                c.put((x, y, z), AIR)
            W.stair(c.b, (x, 8 - k, z), A.STEP, 'north')
            for y in range(BASE_Y, 8 - k):
                c.put((x, y, z), A.PACKED)
    for z in range(WALL_Z0 - 4, WALL_Z0):
        for x in (51, 52, 53):
            c.reserved.add((x, z))
    for z in range(WALL_Z0 - 4, WALL_Z1 + 2):
        c.reserved.update({(54, z), (55, z), (56, z), (57, z), (58, z)})


def wall_ramps(c, wx0, wx1):
    """Stair ramps up the inner face of the wall to the walk (T1 walk 10 -> wall walk 34)."""
    for side, x_start, step in (('west', wx0 + 9, 1), ('east', wx1 - 9, -1)):
        for k in range(24):
            x = x_start + step * k
            for z in (WALL_Z0 - 2, WALL_Z0 - 1):
                for y in range(BASE_Y, 10 + k):
                    c.put((x, y, z), A.SNOW if z == WALL_Z0 - 2 else A.PACKED)
                W.stair(c.b, (x, 10 + k, z), A.STEP, 'east' if step == 1 else 'west')
                c.reserved.add((x, z))
                c.reserved.add((x, WALL_Z0 - 3))
            if k % 4 == 2 and k > 4:          # arches through the ramp's base
                for y in range(10, 10 + min(k - 1, 5)):
                    c.put((x, y, WALL_Z0 - 2), AIR)
                    c.put((x, y, WALL_Z0 - 1), AIR)


# --- stairs and bridges -----------------------------------------------------------------------

def stair_run(c, x0, x1, z_start, y_start, steps, cheeks=True, totems=False):
    """Steps climbing north from (z_start, y_start), one up per cell. Over a canal the steps stand
    on an arch that leaves two clear layers above the water for a boat."""
    for i in range(steps):
        z, y = z_start - i, y_start + i
        for x in range(x0 - (1 if cheeks else 0), x1 + (2 if cheeks else 1)):
            cheek = cheeks and x in (x0 - 1, x1 + 1)
            col = (x, z)
            if col in c.canal:
                lo = c.canal[col] + 3
                W.stair(c.b, (x, lo - 1, z), A.STEP, 'south', half='top')
            else:
                lo = BASE_Y
            for yy in range(lo, y):
                c.put((x, yy, z), A.PACKED if not cheek or yy < y - 1 else A.WHITE)
            for yy in range(y + (2 if cheek else 1), y + 6):
                if c.get((x, yy, z)) and c.get((x, yy, z)) not in (WATER,):
                    c.put((x, yy, z), AIR)
            if cheek:
                c.put((x, y, z), A.WHITE)
                c.put((x, y + 1, z), A.SLAB, {'type': 'bottom', 'waterlogged': 'false'})
            else:
                W.stair(c.b, (x, y, z), A.STEP, 'north')
            c.reserved.add(col)
        if totems and i % 4 == 1:
            for x in (x0 - 1, x1 + 1):
                PAL.totem(c.b, x, y + 1, z, 'south', 3)
    for x in range(x0 - 1, x1 + 2):          # landings: keep the foot and head clear of houses
        for dz in range(1, 4):
            c.reserved.add((x, z_start + dz))
            c.reserved.add((x, z_start - steps + 1 - dz))


def bridge_x(c, x0, x1, z0, z1, surface):
    """A packed-ice arch bridge running east-west over a north-south canal: deck two above the
    street, quartz steps up at both ends, light-blue edges, bone ribs underneath."""
    deck = surface + 3
    for z in range(z0, z1 + 1):
        for x in range(x0, x1 + 1):
            edge = z in (z0, z1)
            c.put((x, deck, z), A.TRIM if edge else A.PACKED)
            c.put((x, deck + 1, z), AIR)
            if (x, z) in c.canal:
                wet = [xx for xx in range(x0, x1 + 1) if (xx, z) in c.canal]
                if x in (min(wet), max(wet)):          # the arch springs: upside-down steps
                    W.stair(c.b, (x, deck - 1, z), A.STEP, 'east' if x == min(wet) else 'west',
                            half='top')
                else:                                  # a whale-bone rib under the crown
                    W.bone(c.b, (x, deck - 1, z), 'x')
            c.reserved.add((x, z))
        W.stair(c.b, (x0 - 1, deck, z), A.STEP, 'east')
        W.stair(c.b, (x1 + 1, deck, z), A.STEP, 'west')
        c.reserved.update({(x0 - 1, z), (x1 + 1, z), (x0 - 2, z), (x1 + 2, z)})


def stairs_and_bridges(c):
    # the grand staircase on the axis: T2 (walk 18) -> T3 -> T4 plaza (walk 34), 16 steps
    stair_run(c, AXIS - 6, AXIS + 6, 76, TOP[2] + 1, 16, totems=True)
    # twin flights from the gate plaza (T1 walk 10) to T2 (walk 18)
    for x0 in (AXIS - 10, AXIS + 7):
        stair_run(c, x0, x0 + 3, 84, TOP[1] + 1, 8)
    # flank stairs: T1 -> T2 and T2 -> T3
    for x0 in (26, 84):
        zf = max(z for z in range(SIZE[2]) if c.zone[(x0 + 1, z)] == 2)
        stair_run(c, x0, x0 + 2, zf + 8, TOP[1] + 1, 8)
    for x0 in (14, 96):
        zf = max(z for z in range(SIZE[2]) if c.zone[(x0 + 1, z)] == 3)
        stair_run(c, x0, x0 + 2, zf + 8, TOP[2] + 1, 8)
    # bridges over the branch canals and the main canal
    for z0 in (78, 84):
        for xb in (21, 89):
            if all(c.zone[(xx, z0)] == 1 for xx in range(xb - 1, xb + 4)):
                bridge_x(c, xb - 1, xb + 3, z0, z0 + 2, TOP[1] - 1)
    for zb in (78, 84):                       # two arch bridges over the main canal
        bridge_x(c, 53, 58, zb, zb + 2, TOP[1] - 1)


# --- buildings --------------------------------------------------------------------------------

def free(c, x, z, tier):
    if (x, z) not in c.zone or c.zone[(x, z)] != tier:
        return False
    if (x, z) in c.reserved or (x, z) in c.canal:
        return False
    if c.get((x, c.top[(x, z)], z)) not in (A.SNOW, A.PACKED):
        return False
    if c.get((x, c.top[(x, z)] + 1, z)) not in (None, AIR):
        return False
    for dx, dz in A.DIRS.values():
        n = (x + dx, z + dz)
        if n in c.zone and c.zone[n] in (1, 2, 3) and c.top[n] < c.top[(x, z)]:
            return False
    return True


def fits(c, cx, cz, r, tier, margin=1):
    """The house's own disc must be free ground; the margin ring round it may be quay, but not
    canal, a reserved cell, another tier or a building."""
    core = set(A.disc(r))
    for dx, dz in core:
        if not free(c, cx + dx, cz + dz, tier):
            return False
    for dx, dz in A.disc(r + margin):
        if (dx, dz) in core:
            continue
        p = (cx + dx, cz + dz)
        if c.zone.get(p) != tier or p in c.reserved or p in c.canal:
            return False
        if c.get((p[0], c.top[p] + 1, p[1])) not in (None, AIR):
            return False
    return True


def door_dir(c, cx, cz, r, tier):
    for d in ('south', 'north', 'east', 'west'):
        fx, fz = A.DIRS[d]
        p = (cx + fx * (r + 1), cz + fz * (r + 1))
        q = (cx + fx * (r + 2), cz + fz * (r + 2))
        if p in c.zone and c.zone[p] == tier and p not in c.canal and (q in c.canal or q in c.zone):
            if c.get((p[0], c.top[p] + 1, p[1])) in (None, AIR):
                return d
    return 'south'


def occupy(c, cx, cz, r):
    for dx, dz in A.disc(r + 1):
        c.reserved.add((cx + dx, cz + dz))


def buildings(c):
    """Fill the free ground with varied houses: big ribbed domes, small domes, slender towers,
    domes with a tower, barrel-vaulted halls. Deterministic: candidates on a jittered grid,
    the biggest radius that fits wins."""
    count = {'dome': 0, 'tower': 0, 'hall': 0, 'dome_tower': 0}
    n = 0
    # landmark towers first, at chosen spots
    for (x, z) in ((44, 74), (68, 74), (19, 49), (93, 49), (34, 68), (78, 68), (12, 75), (100, 75),
                   (40, 84), (72, 84)):
        tier = c.zone.get((x, z))
        if tier in (1, 2, 3) and fits(c, x, z, 2, tier, margin=0):
            y0 = c.top[(x, z)] + 1
            h = 14 + int(W.noise(x, 0, z, 77) * 10)
            A.tower(c.b, x, y0, z, 2, h, 400 + n, door=door_dir(c, x, z, 2, tier), spire_h=11)
            occupy(c, x, z, 2)
            count['tower'] += 1
            n += 1
    cells = sorted(((x, z) for (x, z), zn in c.zone.items() if zn in (1, 2, 3)),
                   key=lambda p: W.noise(p[0], 9, p[1], 61))
    for radii in ((5, 4), (3,), (2,), ('3t',)):
        for (x, z) in cells:
            tier = c.zone[(x, z)]
            for r in radii:
                tight = r == '3t'
                r = 3 if tight else r
                if not (fits(c, x, z, r, tier, margin=0 if tight else 1)
                        or (r == 2 and fits(c, x, z, r, tier, margin=0))):
                    continue
                y0 = c.top[(x, z)] + 1
                d = door_dir(c, x, z, r, tier)
                roll = W.noise(x, 3, z, 63)
                if r == 2:
                    if roll < 0.55:
                        h = 9 + int(W.noise(x, 4, z, 64) * 9)
                        A.tower(c.b, x, y0, z, 2, h, 500 + n, door=d, spire_h=9)
                        count['tower'] += 1
                    else:
                        A.dome_house(c.b, x, y0, z, 2, 3, d, 500 + n, dome_h=3)
                        count['dome'] += 1
                elif r >= 4 and roll < 0.25 and fits(c, x, z, r, tier, margin=1):
                    # a barrel-vaulted hall across the plot
                    A.hall(c.b, x - r, y0, z - r + 1, x + r, z + r - 1, 4, 600 + n)
                    A.cut_arch(c.b, (x, y0, z + r - 1), 'south', 3, 3)
                    W.facing(c.b, (x, y0 + 3, z + r - 1), A.carving(n), 'south')
                    count['hall'] += 1
                else:
                    wall_h = 3 + int(W.noise(x, 5, z, 65) * 2) + (1 if r >= 4 else 0)
                    dome_h = int(r * (0.8 + 0.6 * W.noise(x, 6, z, 66)))
                    chest = (n % 3 == 0 or n > 9) and c.chests < HOUSE_CHESTS
                    A.dome_house(c.b, x, y0, z, r, wall_h, d, 500 + n, dome_h=max(2, dome_h),
                                 chest=chest)
                    if chest:
                        c.chests += 1
                    if roll > 0.7 and r >= 3:
                        # a slender tower rising from the house's back
                        fx, fz = A.DIRS[A.OPPOSITE[d]]
                        tx, tz = x + fx * (r - 1), z + fz * (r - 1)
                        A.tower(c.b, tx, y0, tz, 1, wall_h + dome_h + 6, 700 + n, spire_h=6,
                                balcony=False)
                        count['dome_tower'] += 1
                    count['dome'] += 1
                    c.npcs.append((x + A.DIRS[d][0] * (r + 1), y0, z + A.DIRS[d][1] * (r + 1),
                                   'villager', d))
                occupy(c, x, z, r)
                n += 1
                break
    # row houses: small vaulted halls that fit the narrow tier bands, along the band (east-west)
    for (x, z) in cells:
        tier = c.zone[(x, z)]
        for w, d in ((9, 5), (7, 5), (7, 4), (5, 4)):
            rect = [(x + i, z + j) for i in range(w) for j in range(d)]
            if not all(free(c, px, pz, tier) for px, pz in rect):
                continue
            front = [(x + i, z + d) for i in range(w)]
            back = [(x + i, z - 1) for i in range(w)]
            door = 'south' if all(c.zone.get(p) == tier and p not in c.reserved for p in front) else \
                'north' if all(c.zone.get(p) == tier and p not in c.reserved for p in back) else None
            if not door:
                continue
            y0 = c.top[(x, z)] + 1
            A.hall(c.b, x, y0, z, x + w - 1, z + d - 1, 3 + (n % 2), 800 + n, vault_h=2)
            dz = z + d - 1 if door == 'south' else z
            A.cut_arch(c.b, (x + w // 2, y0, dz), door, 1, 3, depth=1)
            W.facing(c.b, (x + w // 2, y0 + 3, dz), A.carving(n), door)
            for i in (1, w - 2):
                c.put((x + i, y0 + 1, dz), A.PANE)
            if (n % 3 == 0 or n > 9) and c.chests < HOUSE_CHESTS:
                W.chest(c.b, (x + 1, y0, z + 1 if door == 'south' else z + d - 2), 'east', NOVICE_LOOT)
                c.chests += 1
            W.lantern(c.b, (x + w - 2, y0, z + d // 2), soul=True)
            c.npcs.append((x + w // 2, y0, z + d if door == 'south' else z - 1, 'villager', door))
            for px, pz in rect:
                c.reserved.add((px, pz))
            count['hall'] += 1
            n += 1
            break
    # slender needle towers in the gaps that are left
    for (x, z) in cells:
        tier = c.zone[(x, z)]
        if W.noise(x, 11, z, 67) < 0.5:
            continue
        if fits(c, x, z, 1, tier, margin=1):
            h = 7 + int(W.noise(x, 12, z, 68) * 9)
            A.tower(c.b, x, c.top[(x, z)] + 1, z, 1, h, 900 + n, door=door_dir(c, x, z, 1, tier),
                    spire_h=7, balcony=h > 11)
            occupy(c, x, z, 1)
            count['tower'] += 1
            n += 1
    return count


# --- the bay ----------------------------------------------------------------------------------

def bay(c):
    """The offshore spike field: blue-ice spikes leaning outward (south, and away from the gate
    lane), heights varied widely, clustered; an irregular ice-floe rim keeps the water in."""
    spikes = 0
    for row, gz in enumerate((100, 104, 108)):
        for gx in range(4 + (row % 2) * 3, 110, 6):
            x = gx + int(W.noise(gx, 0, gz, 81) * 3) - 1
            z = gz + int(W.noise(gx, 1, gz, 82) * 3) - 1
            if not (0 <= x < 112 and 0 <= z < 112) or c.zone.get((x, z)) != 'bay':
                continue
            if abs(x - AXIS) <= 6:                     # the lane to the water gate
                continue
            h = 11 + int(W.noise(gx, 3, gz, 84) * 13) + row * 2
            r0 = 1.1 + h / 12.0
            lean_x = 1 if x > AXIS else -1
            for k in range(h):
                rr = r0 * (1 - k / float(h)) ** 0.9
                ox = x + lean_x * (k // 5)
                oz = min(111, z + k // 3)
                cellsk = A.disc(rr) if rr >= 0.9 else [(0, 0)]
                for dx, dz in cellsk:
                    p = (ox + dx, 4 + k, oz + dz)
                    if 0 <= p[0] < 112 and 0 <= p[2] < 112 and c.zone.get((p[0], p[2])) == 'bay':
                        c.put(p, A.BLUE)
            if W.noise(gx, 4, gz, 87) < 0.5:           # a smaller companion shard
                h2 = max(5, h // 2)
                cx2 = x + (2 if W.noise(gx, 5, gz, 88) < 0.5 else -2)
                for k in range(h2):
                    p = (cx2 + lean_x * (k // 4), 4 + k, min(111, z + 1 + k // 3))
                    if 0 <= p[0] < 112 and c.zone.get((p[0], p[2])) == 'bay':
                        c.put(p, A.BLUE)
            spikes += 1
    # the rim: an ice floe two or three thick along the open south edge
    for x in range(112):
        thick = 1 + int(W.noise(x, 7, 0, 85) * 2.5)
        for z in range(112 - thick, 112):
            if c.zone[(x, z)] == 'bay':
                c.put((x, 4, z), A.PACKED)
                c.put((x, 5, z), A.PACKED)
                c.put((x, 6, z), A.SNOW if W.noise(x, 8, z, 86) < 0.6 else A.PACKED)
    # invisible light under the surface so the bay never freezes (C-5)
    for (x, z), zn in c.zone.items():
        if zn == 'bay' and (x + 7 * z) % 25 == 0 and c.get((x, 4, z)) == WATER:
            c.put((x, 4, z), 'minecraft:light', {'level': '15', 'waterlogged': 'true'})
    return spikes


# --- lighting ---------------------------------------------------------------------------------

def light_canals(c):
    for (x, z), surface in c.canal.items():
        if (x + 2 * z) % 5 == 0:
            c.put((x, surface - 2, z), 'minecraft:sea_lantern')


def exposed_sources(c):
    out = []
    for (x, y, z), v in c.b.items():
        if v[0] == WATER and (v[1] or {}).get('level', '0') == '0':
            above = c.get((x, y + 1, z))
            if above in (None, AIR):
                out.append((x, y, z))
    return out


def patch_water_light(c, minimum=11):
    for _ in range(4):
        lit = W.light_map(c.b, SIZE)
        dark = [p for p in exposed_sources(c) if lit.get(p, 0) < minimum]
        if not dark:
            return []
        for (x, y, z) in dark:
            if c.zone.get((x, z)) == 'bay' or c.get((x, y - 1, z)) == WATER:
                c.put((x, y - 1, z), 'minecraft:light', {'level': '15', 'waterlogged': 'true'})
            else:
                c.put((x, y - 2, z), 'minecraft:sea_lantern') if c.get((x, y - 2, z)) == A.PACKED \
                    else c.put((x, y - 1, z), 'minecraft:sea_lantern')
    lit = W.light_map(c.b, SIZE)
    return [p for p in exposed_sources(c) if lit.get(p, 0) < minimum]


# --- composition ------------------------------------------------------------------------------

def compose(c):
    import importlib
    for module, function, (dx, dy, dz) in LOTS:
        blocks, ents = getattr(importlib.import_module(module), function)()
        W.blit(c.b, blocks, dx, dy, dz)
        c.entities.extend(W.shift_entities(ents, dx, dy, dz))
    # reserve the pieces' footprints and the palace plateau
    for x in range(SIZE[0]):
        for z in range(SIZE[2]):
            if c.zone[(x, z)] == 4:
                c.reserved.add((x, z))
    for (ox, _, oz), size in ((ARMORY_AT, PAL.ARMORY_SIZE), (SCHOOL_AT, SCH.SCHOOL_SIZE),
                               (HUTS_AT[0], SCH.HUT_SIZE), (HUTS_AT[1], SCH.HUT_SIZE)):
        for x in range(ox - 1, ox + size[0] + 1):
            for z in range(oz - 1, oz + size[2] + 2):
                c.reserved.add((x, z))


def npc_points(c, wx0, wx1):
    P = []
    lx, ly, lz = SCHOOL_AT
    npc_point = W.npc_point
    npc_point(P, lx + SCH.LECTERN[0], ly + 1, lz + SCH.LECTERN[2] + 2, 'pakku', 'south')
    for hx, hy, hz in HUTS_AT:
        npc_point(P, hx + 4, hy + 1, hz + 6, 'healer', 'north')
    px, py, pz = PALACE_AT
    npc_point(P, px + PAL.CX, py + 12, pz + 17, 'chief_arnook', 'south')
    npc_point(P, px + PAL.CX + 2, py + 11, pz + 25, 'princess_yue', 'south')
    ox, oy, oz = OASIS_AT
    npc_point(P, ox + OAS.GATE_X + 2, oy + 3, oz + OAS.GATE_Z - 2, 'princess_yue', 'north')
    # guards: wall walk, gate towers, the lock gallery, the palace stair
    for x in (wx0 + 12, 30, 48, 64, 82, wx1 - 12):
        top = GATEHOUSE[2] if GATEHOUSE[0] <= x <= GATEHOUSE[1] else WALL_TOP
        npc_point(P, x, top + 1, LOCK_STONE[2], 'guard', 'south')
    npc_point(P, 52, 6, LOCK_STONE[2] - 1, 'guard', 'east')
    npc_point(P, 50, TOP[1] + 1, WALL_Z0 - 4, 'guard', 'south')
    npc_point(P, 62, TOP[1] + 1, WALL_Z0 - 4, 'guard', 'south')
    npc_point(P, AXIS - 8, TOP[4] + 1, 58, 'guard', 'south')
    npc_point(P, AXIS + 8, TOP[4] + 1, 58, 'guard', 'south')
    # canoe benders on the canals (on the water surface)
    for (x, z) in ((56, 80), (30, 72), (82, 72), (22, 78), (90, 80), (40, 66), (70, 66), (56, 62)):
        if (x, z) in c.canal:
            npc_point(P, x, c.canal[(x, z)], z, 'canoe_bender', 'east' if x < AXIS else 'west')
    # villagers recorded at house doors (every fourth house)
    for (x, y, z, role, facing) in c.npcs[:8]:
        npc_point(P, x, y, z, role, facing)
    # creatures (lane-creatures): the koi pair's circling anchor, eel hounds on the quays
    npc_point(P, ox + OAS.POND_CENTER[0], oy + 2, oz + OAS.POND_CENTER[1],
              'creature:koi_anchor r=%d' % int(OAS.KOI_RADIUS), 'north')
    quays = []
    for (x, z), surface in sorted(c.canal.items()):
        if surface != TOP[1] - 1:
            continue
        for dx, dz in A.DIRS.values():
            q = (x + dx, z + dz)
            if c.zone.get(q) == 1 and q not in c.canal and c.get((q[0], c.top[q] + 1, q[1])) in (None, AIR) \
                    and c.get((q[0], c.top[q] + 2, q[1])) in (None, AIR) and q not in quays:
                quays.append(q)
    picks = [quays[i] for i in range(0, len(quays), max(1, len(quays) // 5))][:5]
    for qx, qz in picks:
        npc_point(P, qx, c.top[(qx, qz)] + 1, qz, 'creature:eel_hound', 'south')
    ax, ay, az = ARMORY_AT
    npc_point(P, ax + 10, ay + 1, az + 20, 'armory_warrior', 'north')
    for p in P:
        assert 0 <= p['x'] < SIZE[0] and 0 <= p['y'] < SIZE[1] and 0 <= p['z'] < SIZE[2], p
    return P


def build():
    c = City()
    terrain(c)
    faces(c)
    canals(c)
    wx0, wx1 = curtain_wall(c)
    gate_and_lock(c)
    compose(c)
    spill(c, 37, 38, 2, TOP[1] - 1)
    spill(c, 74, 75, 2, TOP[1] - 1)
    spill(c, 42, 43, 3, TOP[2] - 1)
    spill(c, 69, 70, 3, TOP[2] - 1)
    for x in (40, 46, 66, 72):
        pipe(c, x, 60, TOP[3] + 5, TOP[3] - 1)
    stairs_and_bridges(c)
    wall_ramps(c, wx0, wx1)
    counts = buildings(c)
    spikes = bay(c)
    # cliff waterfalls into the canal ends and the bay
    for tier, surface in ((1, TOP[1] - 1), (2, TOP[2] - 1)):
        for side in ('west', 'east'):
            cells = [(x, z) for (x, z), s in c.canal.items() if s == surface and c.zone[(x, z)] == tier]
            x, z = (min(cells) if side == 'west' else max(cells))
            cliff_fall(c, x, z, 'east' if side == 'west' else 'west', surface, surface + 14)
    for x, z in ((cliff_west(105) + 1, 105), (cliff_east(105) - 1, 105)):
        cliff_fall(c, x, z, 'east' if x < AXIS else 'west', BAY_SURFACE, 22)
    light_canals(c)
    W.auto_connect(c.b)
    return c, wx0, wx1, counts, spikes


def main():
    c, wx0, wx1, counts, spikes = build()
    b = c.b
    dark = patch_water_light(c)
    assert not dark, 'unlit water surfaces would freeze: %s' % dark[:8]
    W.assert_no_melting(b, 'agna_qela')
    W.assert_water_contained(b, SIZE, 'agna_qela')
    assert sum(1 for v in b.values() if v[0] == 'avatarbending:canal_lock_stone') == 1
    W.assert_at_least(b, 'agna_qela', 'minecraft:bone_block', 300)
    W.assert_at_least(b, 'agna_qela', 'minecraft:blue_ice', 200)
    assert spikes >= 20, 'spike field too sparse: %d' % spikes
    carved = sum(1 for v in b.values() if v[0].startswith('avatarbending:carved_ice_'))
    assert carved >= 30, 'expected a carving per facade, found %d' % carved
    assert sum(1 for v in b.values() if v[0] == 'avatarbending:training_target') == 8
    assert sum(1 for v in b.values() if v[0] == 'avatarbending:masters_lectern') == 1
    assert sum(1 for v in b.values() if v[0] == 'avatarbending:chi_path_mannequin') == 2
    assert sum(1 for v in b.values() if v[0] == 'avatarbending:chi_path_node') == 20
    assert sum(1 for v in b.values() if v[0] == 'avatarbending:moon_gate_threshold') == 1
    assert sum(1 for v in b.values() if v[0] == 'avatarbending:moon_gate_arc') == 4
    W.assert_at_least(b, 'agna_qela', 'avatarbending:totem_pole', 24)
    allowed = {NOVICE_LOOT, PAL.ADEPT_PALACE, PAL.ADEPT_ARMORY}
    loots = [v[2]['LootTable'] for v in b.values() if v[0] == 'minecraft:chest']
    assert loots and set(loots) <= allowed, set(loots)
    assert SIZE[0] <= 112 and SIZE[2] <= 112, 'WW-S1'
    for (x, y, z) in b:
        assert 0 <= x < SIZE[0] and 0 <= y < SIZE[1] and 0 <= z < SIZE[2]
    print('buildings:', counts, 'spikes:', spikes, 'carvings:', carved,
          'chests:', {l: loots.count(l) for l in sorted(set(loots))})
    W.print_census(b, 'agna_qela', top=30)
    print('Plan B ids placed (pending):', W.pending_plan_b(b))
    W.save(os.path.join(W.STRUCTURES, 'agna_qela.nbt'), b, SIZE, c.entities)
    W.write_npc_points('agna_qela', npc_points(c, wx0, wx1))


if __name__ == '__main__':
    main()
