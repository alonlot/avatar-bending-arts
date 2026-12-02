"""Summit Air Temple (air spec section 5): the common Air Nomad settlement on a mountain peak.

A composite of the Southern and Northern temples (spec 5). One template carries its own peak:
the temple is "part of its natural surroundings" (spec 5), so the rock massif, the retaining
walls and every building are generated together and read as one mountain top.

Layout (x = east, z = south, y = up; template 120 x 120, GRADE = 12 is the terrain line):

    S  summit plateau   L60  sanctuary (tall circular chamber, Avatar helix), two great towers,
                             cloisters with dormitory cells, the Avatar's quarters, the wind
                             hallway (open-ended, the movement spine), plaza with the insignia
    N  two pinnacles    L60  meditation platforms on rock needles, rope bridges, wind chimes
    E  training plateau L44  airbending gates, bamboo pole field, Bagua Circle, obstacle course,
                             straw-bundle exercise, meditation terrace
    W  west plateau     L38  sky bison stables, airball arena, crematorium, glider landing deck
    F  leaf terrace     L53  leaf-shaped courtyard, five lobes, a flying bison statue on each
    G  garden bands     L47..L23  the Floating Garden: maze path switchbacks, koi ponds under
                             walkways, raked gravel, moon peach orchard, shrines, sky-blue torii

Ruling R-AW-ONEPIECE (lane air-world): the summit is ONE template, not the plan's three jigsaw
pieces: the plateaus, cliffs and towers only read as a mountain top when the rock is generated in
one piece; jigsaw children on real mountain terrain would split the massif. Cost if wrong: one
template to split later.

Ruling R-AW-BLUE: Southern spires use light_blue_concrete with lapis bands and gold trim. A swatch
render showed light_blue_terracotta reads grey-lavender, not the show's blue. Halls take orange
acacia roofs (the user's "blue/orange roofs"). Cost if wrong: palette constants.

Deterministic (no RNG; air_nbt.noise only).

    python build_scripts/air/generate_summit_temple.py [--previews]
"""
import argparse
import json
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from air_nbt import (PALE, ROCK, PATH, BEAM, FLOOR_WOOD, COLUMN, COLUMN_CAP, ROOT, noise, tex,
                     put, fill, fill_tex, stair, slab, chest, disc, cylinder_shell,
                     clear_cylinder, cone, helix, crop, cut_near_half, write, write_preview, hull, write_tiles,
                     assert_reachable)

W, D = 120, 120          # the layout's own frame; the written template is padded by PAD
PAD = 14                 # rock apron that slopes the massif down to grade on every side
PADN = 26                # deeper on the north: the meditation needles stand out there
GRADE = 12
AIR = ('minecraft:air', None, None)
LOOT = 'avatarbending:chests/summit_temple_novice'
TERRACE = [('minecraft:polished_diorite', 3), ('minecraft:calcite', 2), ('minecraft:diorite', 1)]
MASONRY = [('minecraft:calcite', 3), ('minecraft:polished_diorite', 2), ('minecraft:diorite', 1)]
SPIRE = 'minecraft:light_blue_concrete'          # R-AW-BLUE
SPIRE_BAND = 'minecraft:lapis_block'
TRIM = 'minecraft:gold_block'
ROOF = 'minecraft:acacia_stairs'                 # orange hall roofs
ROOF_SLAB = 'minecraft:acacia_slab'
ROOF_FULL = 'minecraft:acacia_planks'
HEDGE = ('minecraft:azalea_leaves', {'persistent': 'true', 'distance': '1', 'waterlogged': 'false'}, None)
FLOWERING = ('minecraft:flowering_azalea_leaves', {'persistent': 'true', 'distance': '1',
                                                   'waterlogged': 'false'}, None)
ROBES = ['minecraft:orange_terracotta', 'minecraft:blue_terracotta',   # Avatar Cycle order:
         'minecraft:green_terracotta', 'minecraft:red_terracotta']      # air, water, earth, fire
SNOW_LINE = 54

# ---- plateaus -------------------------------------------------------------------------------
# (name, kind, params, level, cliff steepness)


def _superellipse(cx, cz, rx, rz, n=4.0):
    def dout(x, z):
        u = abs(x - cx) / rx
        v = abs(z - cz) / rz
        s = (u ** n + v ** n) ** (1.0 / n)
        return (s - 1.0) * min(rx, rz)
    return dout


def _rect(x0, z0, x1, z1, bend=0.0):
    """A rectangle; `bend` curves it around the mountain (its ends pulled north by up to bend)."""
    def dout(x, z):
        if bend:
            z = z + bend * ((x - (x0 + x1) / 2.0) / ((x1 - x0) / 2.0)) ** 2
        dx = max(x0 - x, 0, x - x1)
        dz = max(z0 - z, 0, z - z1)
        return math.hypot(dx, dz) if (dx or dz) else -min(x - x0, x1 - x, z - z0, z1 - z) - 0.5
    return dout


def _disc(cx, cz, r):
    return lambda x, z: math.hypot(x - cx, z - cz) - r


BANDS = [(90, 95, 47), (96, 101, 41), (102, 107, 35), (108, 113, 29), (114, 122, 23)]
BEND = 5.0


def bend(x):
    """How far north a garden band is pulled at x (bands curve around the mountain)."""
    return int(round(BEND * ((x - (GX0 + GX1) / 2.0) / ((GX1 - GX0) / 2.0)) ** 2))
GX0, GX1 = 36, 84            # garden bands' x extent

PLATEAUS = [
    ('S', _superellipse(60, 44, 27, 24), 60, 2.4),
    ('N1', _disc(38, -6, 5), 60, 3.4),
    ('N2', _disc(82, -8, 4.5), 60, 3.6),
    ('E', _superellipse(105, 57, 14.5, 48, 3.0), 44, 1.8),
    ('W', _superellipse(15, 61, 14.5, 44, 3.0), 38, 1.8),
    ('F', _superellipse(60, 78, 27, 13, 3.0), 53, 1.9),
] + [('G%d' % i, _rect(GX0, z0, GX1, z1, BEND), y, 2.4) for i, (z0, z1, y) in enumerate(BANDS)]
LEVEL = {name: lv for name, _, lv, _ in PLATEAUS}

# bare crags for the silhouette (no plateau on top)
# steep needle pinnacles (x, z, height above grade, drop per block): narrow spikes with clefts
# between them, so the temple stands on sharp peaks rather than a mound
CRAGS = [(8, 106, 48, 6.5), (112, 108, 46, 6.5), (4, -12, 52, 6.5), (114, -14, 50, 6.5),
         (-3, 30, 50, 6.0), (124, 30, 54, 6.5), (60, -16, 44, 6.5),
         (-3, 78, 54, 6.0), (125, 76, 50, 6.0), (100, 124, 42, 6.5), (22, 124, 44, 6.5),
         (-4, 104, 40, 6.0), (127, 104, 44, 6.5),
         (16, 121, 56, 6.0), (104, 121, 56, 6.0), (27, 122, 48, 6.0), (93, 122, 48, 6.0), (28, -8, 40, 7.0), (92, -8, 40, 7.0)]
SKIRT = 1.9              # plateau cliff faces fall this much faster below the temple
ENVELOPE = 4.2           # max rock rise per block in from the padded template edge


CLEFT_C = (60, 48)
CLEFTS = [math.radians(a) for a in (20, 52, 118, 150, 196, 232, 296, 330)]


def cleft_limit(x, z, best):
    """Narrow vertical clefts cut down through the rock skirt, splitting it into spurs and
    needles. Never within 3 blocks of a plateau, so every floor and its footing stays."""
    if best <= GRADE:
        return best
    if 26 <= x <= 94 and z >= 62:                         # the garden's own links and stairs
        return best
    if min(dout(x, z) for _, dout, _, _ in PLATEAUS) < 3.0:
        return best
    dx, dz = x - CLEFT_C[0], z - CLEFT_C[1]
    for a in CLEFTS:
        t = dx * math.cos(a) + dz * math.sin(a)
        if t < 14:
            continue
        pdist = abs(-dx * math.sin(a) + dz * math.cos(a))
        w = 1.6 + 0.09 * (t - 14) + 1.2 * noise(int(t) // 3, 3, int(a * 100), 41)
        if pdist < w:
            best = min(best, GRADE - 3 + 14.0 * (pdist / w) ** 2)
    return best


def massif():
    """Height of the rock at every column and which plateau (if any) owns the top."""
    h, owner = {}, {}
    for x in range(-PAD, W + PAD):
        for z in range(-PADN, D + PAD):
            best, who = GRADE - 3 + noise(x, 0, z, 3) * 3, None
            for name, dout, lv, k in PLATEAUS:
                d = dout(x, z)
                if d > 0:       # ragged cliff outline: noise pulls the face in and out
                    d = max(0.01, d - 2.2 * noise(x // 3, lv, z // 3, 77) + 0.6)
                if d <= 0:
                    v = lv
                else:
                    jag = 0.75 + 0.5 * noise(x // 2, lv, z // 2, 5)
                    kk = k * (SKIRT if name in ('S', 'E', 'N1', 'N2') else 1.0)
                    v = lv - kk * d * jag - (1.5 if d > 1.4 else 0)
                if v > best + 1e-6 or (d <= 0 and v >= best):
                    best, who = v, (name if d <= 0 else None)
            for cx, cz, top, k in CRAGS:
                d = math.hypot(x - cx, z - cz)
                v = GRADE + top - k * d * (0.8 + 0.4 * noise(x, 7, z, 9))
                if v > best:
                    best, who = v, None
            if who is None:
                best = min(best, cleft_limit(x, z, best))
            edge = min(x + PAD, W + PAD - 1 - x, z + PADN, D + PAD - 1 - z)
            cap = GRADE - 2 + ENVELOPE * edge + 4 * noise(x // 2, 1, z // 2, 13)
            if best > cap:
                best, who = cap, None
            h[(x, z)] = int(math.floor(best))
            owner[(x, z)] = who
    return h, owner


def rim(h, owner):
    """Cells just outside a plateau become a pale retaining wall up to the plateau's level."""
    walls = {}
    for (x, z), who in owner.items():
        if who is not None:
            continue
        for name, dout, lv, _ in PLATEAUS:
            d = dout(x, z)
            if 0 < d <= 1.35 and lv - h[(x, z)] >= 3:
                if walls.get((x, z), (None, -1))[1] < lv:
                    walls[(x, z)] = (name, lv)
    return walls


def build_rock(b, h, owner, walls):
    for x in range(-PAD, W + PAD):
        for z in range(-PADN, D + PAD):
            top = h[(x, z)]
            if (x, z) in walls:
                top = walls[(x, z)][1]
            nmin = min(h.get((x + dx, z + dz), GRADE - 4) for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            lo = max(0, min(nmin - 2, top - 5))
            if min(x + PAD, W + PAD - 1 - x, z + PADN, D + PAD - 1 - z) == 0:
                lo = 0                                       # the apron's outer skin reaches the base
            for y in range(lo, top + 1):
                if (x, z) in walls and y >= walls[(x, z)][1] - 3:
                    b[(x, y, z)] = (tex(MASONRY, x, y, z, 17), None, None)
                elif owner[(x, z)] is not None and y == top:
                    b[(x, y, z)] = (tex(TERRACE, x, y, z, 21), None, None)
                else:
                    b[(x, y, z)] = (tex(ROCK, x, y, z, 12), None, None)
            if owner[(x, z)] is None and (x, z) not in walls:
                n = noise(x, top, z, 31)
                if top >= SNOW_LINE and nmin >= top - 1:
                    b[(x, top, z)] = ('minecraft:snow_block', None, None) if n < 0.55 else \
                        (tex(ROCK, x, top, z, 12), None, None)
                    if n < 0.35:
                        b[(x, top + 1, z)] = ('minecraft:snow', {'layers': '2'}, None)
                elif top < 30 and n < 0.5:
                    b[(x, top, z)] = ('minecraft:grass_block', {'snowy': 'false'}, None)
                    if n < 0.06:
                        b[(x, top + 1, z)] = ('minecraft:fern', None, None)
                elif n < 0.12:
                    b[(x, top, z)] = ('minecraft:gravel', None, None)
            if (x, z) in walls:                            # a parapet course on the rim
                _, lv = walls[(x, z)]
                b[(x, lv + 1, z)] = ('minecraft:calcite', None, None) if (x + z) % 7 else \
                    ('minecraft:orange_terracotta', None, None)


def clear_above(b, h, owner, height=7):
    """Template air over every plateau floor so real terrain never pokes through the courts."""
    for (x, z), who in owner.items():
        if who is None:
            continue
        lv = LEVEL[who]
        for y in range(lv + 1, lv + 1 + height):
            b.setdefault((x, y, z), AIR)


def open_rim(b, cells):
    """Remove parapet blocks where a stair or bridge crosses the rim."""
    for (x, y, z) in cells:
        if (x, y, z) in b and b[(x, y, z)][0] in ('minecraft:calcite', 'minecraft:orange_terracotta'):
            b[(x, y, z)] = AIR


# ---- architecture ---------------------------------------------------------------------------

def column(b, x, z, y0, y1):
    """An orange column (y0..y1-1) with a yellow capital at y1 (spec 5 palette)."""
    for y in range(y0, y1):
        put(b, (x, y, z), COLUMN)
    put(b, (x, y1, z), COLUMN_CAP)


def foundation(b, h, cells, top, palette=MASONRY):
    """Pale masonry piers from `top` down into the rock, under every given (x, z)."""
    for (x, z) in cells:
        ground = h.get((x, z), GRADE)
        for y in range(min(ground, top), top + 1):
            b[(x, y, z)] = (tex(palette, x, y, z, 23), None, None)


def spire(b, cx, cz, base, height, r0):
    """Southern spire (spec 5 'blue, elaborately decorated'): a gold-trimmed eave ring, then a
    slender, steep needle (base about half the eave radius, about 2x the old height), two dark
    lapis bands, a thin column tip, a gold finial and end rods."""
    cylinder_shell(b, cx, cz, base, base, r0 - 0.5, TRIM)
    disc(b, cx, base, cz, r0 - 1, 'minecraft:dark_oak_planks')
    rb = 0.58 * r0 + 0.5                                 # narrow base
    hh = int(round(height * 1.8))                        # much taller
    disc(b, cx, base + 1, cz, rb + 0.9, SPIRE)           # a low shoulder under the needle
    prof = []
    for i in range(hh):                                  # continuous taper down to radius 1
        r = rb * (1.0 - i / float(hh)) ** 1.3
        if r < 1.0:
            break
        prof.append(r)
    bands = (int(len(prof) * 0.32), int(len(prof) * 0.6))   # at most two dark bands
    for i, r in enumerate(prof):
        disc(b, cx, base + 2 + i, cz, r, SPIRE_BAND if i in bands else SPIRE, salt=31)
    last = len(prof)
    for k in range(3):                                   # a 1-wide tip of at most 3 blocks
        put(b, (cx, base + 2 + last + k, cz), SPIRE)
    last += 2
    y = base + 3 + last
    put(b, (cx, y, cz), TRIM)
    for k in range(1, 4):
        put(b, (cx, y + k, cz), 'minecraft:end_rod', {'facing': 'up'})
    put(b, (cx, y + 4, cz), 'minecraft:lightning_rod',
        {'facing': 'up', 'powered': 'false', 'waterlogged': 'false'})


def tower(b, h, cx, cz, floor, top, r, spire_h, doors=(), windows=True, hollow=True, chimes=True):
    """A round white tower (spec 5 pale stucco) with orange pilasters, a yellow frieze, and a
    blue spire. `doors` are (dx, dz) unit directions for ground-floor openings."""
    ri = int(math.ceil(r)) + 1
    foundation(b, h, [(x, z) for x in range(cx - ri, cx + ri + 1) for z in range(cz - ri, cz + ri + 1)
                      if math.hypot(x - cx, z - cz) < r + 0.5], floor)
    disc(b, cx, floor, cz, r - 0.5, FLOOR_WOOD)
    cylinder_shell(b, cx, cz, floor + 1, top, r, MASONRY, salt=33)
    if hollow:
        clear_cylinder(b, cx, cz, floor + 1, top, r)
    n = max(8, int(2 * math.pi * r / 3))
    for k in range(n):                                   # pilasters
        a = 2 * math.pi * k / n
        x, z = cx + round(r * math.cos(a)), cz + round(r * math.sin(a))
        if k % 2 == 0:
            for y in range(floor + 1, top - 1):
                put(b, (x, y, z), COLUMN)
    cylinder_shell(b, cx, cz, top - 1, top - 1, r, COLUMN_CAP)     # frieze
    cylinder_shell(b, cx, cz, top, top, r, 'minecraft:stripped_dark_oak_wood')
    if windows:
        for y in range(floor + 6, top - 3, 7):
            for k in range(n):
                if k % 2:
                    a = 2 * math.pi * k / n
                    x, z = cx + round(r * math.cos(a)), cz + round(r * math.sin(a))
                    for yy in (y, y + 1, y + 2):
                        b[(x, yy, z)] = AIR
    for (dx, dz) in doors:
        for s in (-1, 0, 1):
            x = cx + dx * int(round(r)) + (s if dz else 0)
            z = cz + dz * int(round(r)) + (s if dx else 0)
            for y in range(floor + 1, floor + 4):
                b[(x, y, z)] = AIR
            put(b, (x, floor, z), 'minecraft:polished_diorite')
        if chimes:
            put(b, (cx + dx * (int(round(r)) + 1), floor + 4, cz + dz * (int(round(r)) + 1)),
                'avatarbending:wind_chimes')
    if hollow:
        put(b, (cx, floor + 1, cz), 'minecraft:lantern', {'hanging': 'false', 'waterlogged': 'false'})
    spire(b, cx, cz, top + 1, spire_h, r + 2.2)


def hip_roof(b, x0, z0, x1, z1, y, overhang=2, ridge='x'):
    """Orange hip roof in acacia: stairs stepping in one course per block, slabs on the ridge."""
    ex0, ez0, ex1, ez1 = x0 - overhang, z0 - overhang, x1 + overhang, z1 + overhang
    level = 0
    while ex0 <= ex1 and ez0 <= ez1:
        yy = y + level
        if ex1 - ex0 < 1 or ez1 - ez0 < 1:
            for x in range(ex0, ex1 + 1):
                for z in range(ez0, ez1 + 1):
                    slab(b, (x, yy, z), ROOF_SLAB)
            break
        for x in range(ex0, ex1 + 1):
            stair(b, (x, yy, ez0), ROOF, 'south')
            stair(b, (x, yy, ez1), ROOF, 'north')
        for z in range(ez0 + 1, ez1):
            stair(b, (ex0, yy, z), ROOF, 'east')
            stair(b, (ex1, yy, z), ROOF, 'west')
        stair(b, (ex0, yy, ez0), ROOF, 'south', shape='outer_left')
        stair(b, (ex1, yy, ez0), ROOF, 'south', shape='outer_right')
        stair(b, (ex0, yy, ez1), ROOF, 'north', shape='outer_right')
        stair(b, (ex1, yy, ez1), ROOF, 'north', shape='outer_left')
        for x in range(ex0 + 1, ex1):                    # fill under the next course
            for z in range(ez0 + 1, ez1):
                if level > 0 or (x0 <= x <= x1 and z0 <= z <= z1):
                    b.setdefault((x, yy, z), (ROOF_FULL, None, None))
        ex0 += 1
        ez0 += 1
        ex1 -= 1
        ez1 -= 1
        level += 1
        if level > 1 and ridge == 'x' and ez1 - ez0 <= 1:
            for x in range(ex0, ex1 + 1):
                for z in range(ez0, ez1 + 1):
                    slab(b, (x, y + level, z), ROOF_SLAB)
            break
        if level > 1 and ridge == 'z' and ex1 - ex0 <= 1:
            for x in range(ex0, ex1 + 1):
                for z in range(ez0, ez1 + 1):
                    slab(b, (x, y + level, z), ROOF_SLAB)
            break
    return y + level


def hall_walls(b, x0, z0, x1, z1, floor, height, palette=MASONRY, salt=41):
    """Pale walls with dark timber corner posts and a timber lintel course."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            b[(x, floor, z)] = (tex(FLOOR_WOOD, x, floor, z, salt), None, None)
            edge = x in (x0, x1) or z in (z0, z1)
            for y in range(floor + 1, floor + height + 1):
                if not edge:
                    b[(x, y, z)] = AIR
                elif x in (x0, x1) and z in (z0, z1):
                    b[(x, y, z)] = (BEAM, {'axis': 'y'}, None)
                elif y == floor + height:
                    b[(x, y, z)] = (BEAM, {'axis': 'x' if z in (z0, z1) else 'z'}, None)
                else:
                    b[(x, y, z)] = (tex(palette, x, y, z, salt + 1), None, None)
            b[(x, floor + height + 1, z)] = ('minecraft:dark_oak_planks', None, None)


def doorway(b, cells, floor, height=3):
    for (x, z) in cells:
        for y in range(floor + 1, floor + 1 + height):
            b[(x, y, z)] = AIR


def window_row(b, x0, z0, x1, z1, y, every=3, tall=2):
    """Unglazed window slits along a straight wall (air flows through the building, spec 5)."""
    if z0 == z1:
        for x in range(x0 + 2, x1 - 1, every):
            for yy in range(y, y + tall):
                b[(x, yy, z0)] = AIR
    else:
        for z in range(z0 + 2, z1 - 1, every):
            for yy in range(y, y + tall):
                b[(x0, yy, z)] = AIR


def spiral_stair_tower(b, h, cx, cz, low, high, top, door_low, door_high, spire_h=12):
    """A stair tower (r 3) from plateau `low` up to `high`: a stone newel and a stair ring.
    door_low / door_high are (dx, dz) unit directions."""
    tower(b, h, cx, cz, low, top, 3, spire_h, doors=(), windows=True, chimes=False)
    ring = [(1, -1), (1, 0), (1, 1), (0, 1), (-1, 1), (-1, 0), (-1, -1), (0, -1)]   # clockwise
    tangent = {(1, -1): 'south', (1, 0): 'south', (1, 1): 'west', (0, 1): 'west',
               (-1, 1): 'north', (-1, 0): 'north', (-1, -1): 'east', (0, -1): 'east'}
    for y in range(low + 1, top):
        put(b, (cx, y, cz), 'minecraft:polished_andesite')
    # Find a start index whose step leads out of the lower door direction.
    y = low
    i = 0
    while y < high:
        dx, dz = ring[i % 8]
        y += 1
        x, z = cx + dx, cz + dz
        for yy in range(low + 1, y):
            if (x, yy, z) not in b or b[(x, yy, z)] == AIR:
                b[(x, yy, z)] = ('minecraft:polished_andesite', None, None)
        stair(b, (x, y, z), 'minecraft:polished_andesite_stairs', tangent[(dx, dz)])
        for yy in (y + 1, y + 2, y + 3):
            b[(x, yy, z)] = AIR
        i += 1
    disc(b, cx, high, cz, 2.4, FLOOR_WOOD)              # the landing at the top
    b[(cx, high, cz)] = ('minecraft:polished_andesite', None, None)
    for yy in range(high + 1, high + 4):
        b.pop((cx, yy, cz), None)
        b[(cx, yy, cz)] = AIR
    put(b, (cx, high + 3, cz), 'minecraft:lantern', {'hanging': 'false', 'waterlogged': 'false'})
    # the last step must not block the landing: re-open cells at landing height
    for (dx, dz) in ring:
        for yy in range(high + 1, high + 4):
            if b.get((cx + dx, yy, cz + dz), AIR)[0] == 'minecraft:polished_andesite_stairs':
                b[(cx + dx, yy, cz + dz)] = AIR
    for (dx, dz), fl in ((door_low, low), (door_high, high)):
        for s in (-1, 0, 1):
            x = cx + dx * 3 + (s if dz else 0)
            z = cz + dz * 3 + (s if dx else 0)
            for yy in range(fl + 1, fl + 4):
                b[(x, yy, z)] = AIR
            put(b, (x, fl, z), 'minecraft:polished_diorite')
        x, z = cx + dx * 2, cz + dz * 2                  # keep the doorway's inner cell clear
        for yy in range(fl + 1, fl + 4):
            if b.get((x, yy, z), AIR)[0] != 'minecraft:polished_andesite_stairs':
                b[(x, yy, z)] = AIR


def rope_bridge(b, x, z0, z1, y):
    """One-and-a-half wide plank bridge with rope (fence) rails and chain posts."""
    for z in range(min(z0, z1), max(z0, z1) + 1):
        for dx in (-1, 0, 1):
            slab(b, (x + dx, y, z), 'minecraft:spruce_slab', 'top')
            for yy in (y + 1, y + 2, y + 3):
                b[(x + dx, yy, z)] = AIR
        for dx in (-2, 2):
            put(b, (x + dx, y, z), 'minecraft:stripped_spruce_log', {'axis': 'z'})
            put(b, (x + dx, y + 1, z), 'minecraft:spruce_fence',
                {'north': 'true', 'south': 'true', 'east': 'false', 'west': 'false',
                 'waterlogged': 'false'})
        if z % 4 == 0:
            for dx in (-2, 2):
                put(b, (x + dx, y + 2, z), 'minecraft:spruce_fence',
                    {'north': 'false', 'south': 'false', 'east': 'false', 'west': 'false',
                     'waterlogged': 'false'})
                put(b, (x + dx, y + 3, z), 'minecraft:lantern', {'hanging': 'false', 'waterlogged': 'false'})


def bison_statue(b, x, y, z, fx, fz, k=1.0):
    """A flying-bison statue (spec 5 Northern temple; spec 7 bison look): a big rounded body,
    six stubby legs, a wide low head with two horns, a flat beaver tail, and the brown arrow over
    the back that ends in an arrowhead on the forehead. 15 long, 9 wide, 8 tall incl. plinth."""
    rx, rz = -fz, fx

    def at(i, j):
        return x + fx * i + rx * j, z + fz * i + rz * j

    fur = [('minecraft:white_wool', 5), ('minecraft:white_concrete_powder', 1)]
    PI, PJ = int(round(7 * k)), int(round(4 * k))
    for i in range(-PI, PI + 1):                         # plinth
        for j in range(-PJ, PJ + 1):
            px, pz = at(i, j)
            put(b, (px, y, pz), 'minecraft:polished_andesite' if abs(j) == PJ or abs(i) == PI
                else 'minecraft:stone_bricks')
    for i in (-3, 0, 3) if k >= 0.9 else (-2, 0, 2):     # six stubby legs, two tall
        for j in (-2, 2):
            px, pz = at(i, j)
            for dy in (1, 2):
                put(b, (px, y + dy, pz), 'minecraft:light_gray_wool' if dy == 1 else tex(fur, px, dy, pz, 40))
    for i in range(-6, 7):                               # body: an ellipsoid
        for j in range(-4, 5):
            for dy in range(2, 8):
                e = (i / (5.6 * k)) ** 2 + (j / (3.6 * k)) ** 2 + ((dy - 4.6) / (2.7 * k)) ** 2
                if e <= 1.0:
                    px, pz = at(i, j)
                    put(b, (px, y + dy, pz), 'minecraft:light_gray_wool' if dy == 2 else
                        tex(fur, px, y + dy, pz, 41))
    hc = 6.5 * k
    for i in range(int(4 * k), int(9 * k) + 1):          # head: wide and low, in front
        for j in range(-3, 4):
            for dy in range(2, 6):
                e = ((i - hc) / (1.9 * k)) ** 2 + (j / (3.1 * k)) ** 2 + ((dy - 3.6) / (1.8 * k)) ** 2
                if e <= 1.0:
                    px, pz = at(i, j)
                    put(b, (px, y + dy, pz), tex(fur, px, y + dy, pz, 42))
    # round the silhouette: the top course of every body / head column becomes a stair (one
    # solid neighbour) or a slab (none), so the ellipsoid stops reading as a stack of cubes
    cells = {pos for pos, v in b.items() if v[0] in ('minecraft:white_wool', 'minecraft:white_concrete_powder')
             and y + 3 <= pos[1] <= y + 8 and abs(pos[0] - x) <= 10 and abs(pos[2] - z) <= 10}
    dirs = {(1, 0): 'east', (-1, 0): 'west', (0, 1): 'south', (0, -1): 'north'}
    for (px, py, pz) in sorted(cells):
        if (px, py + 1, pz) in cells:
            continue
        near = [d for d in dirs if (px + d[0], py, pz + d[1]) in cells]
        if len(near) == 0:
            slab(b, (px, py, pz), 'minecraft:smooth_quartz_slab', 'bottom')
        elif len(near) == 1:
            stair(b, (px, py, pz), 'minecraft:smooth_quartz_stairs', dirs[near[0]])
        elif len(near) == 2 and near[0][0] != -near[1][0] and near[0][1] != -near[1][1]:
            # an outer corner: stair with the matching corner shape
            f = dirs[near[0]] if near[0][0] != 0 else dirs[near[1]]
            other = near[1] if near[0][0] != 0 else near[0]
            stair(b, (px, py, pz), 'minecraft:smooth_quartz_stairs', f,
                  shape='outer_right' if False else 'straight')
    fi = int(round(8 * k))
    for j in (-1, 0, 1):                                 # muzzle
        px, pz = at(fi, j)
        put(b, (px, y + 3, pz), 'minecraft:calcite')
    for j in (-1, 1):                                    # eyes
        px, pz = at(fi, j * 2) if k >= 0.9 else at(fi - 1, j * 2)
        put(b, (px, y + 4, pz), 'minecraft:black_concrete')
    for s_ in (-1, 1):                                   # horns: out, then up
        hi = int(round(6 * k))
        px, pz = at(hi, 3 * s_)
        put(b, (px, y + 5, pz), 'minecraft:bone_block', {'axis': 'y'})
        px, pz = at(hi, 4 * s_)
        put(b, (px, y + 6, pz), 'minecraft:bone_block', {'axis': 'y'})
    ti = int(round(6.5 * k))
    for i in (-ti, -ti - 1):                             # flat beaver tail
        for j in range(-2, 3):
            px, pz = at(i, j)
            slab(b, (px, y + 3, pz), 'minecraft:smooth_quartz_slab', 'bottom')
    ai = int(round(5 * k))
    for i in range(-ai, ai + 1):                         # the arrow down the back
        px, pz = at(i, 0)
        tops = [dy for dy in range(2, 9) if b.get((px, y + dy, pz), AIR)[0] not in
                ('minecraft:air', 'minecraft:light_gray_wool')]
        if tops:
            put(b, (px, y + max(tops), pz), 'minecraft:brown_wool')
    for (i, j) in ((ai, 0), (ai + 1, 0), (ai + 2, 0), (ai, -1), (ai, 1), (ai + 1, -1), (ai + 1, 1),
                   (ai - 1, -2), (ai - 1, 2)):          # arrowhead
        px, pz = at(i, j)
        tops = [dy for dy in range(2, 9) if b.get((px, y + dy, pz), AIR)[0] != 'minecraft:air']
        if tops:
            put(b, (px, y + max(tops), pz), 'minecraft:brown_wool')


def avatar_statue(b, x, y, z, a, sash):
    """An Avatar statue for the sanctuary helix (spec 5): grey stone like the show's statues, 7
    tall, 5 wide at the hem, a nation-colour sash for the Avatar Cycle order, hands joined in
    front, facing the room centre. Stands on a level plinth on the spiral ledge (y - 1)."""
    ox, oz = round(math.cos(a)), round(math.sin(a))      # outward (towards the wall)
    if abs(ox) >= abs(oz):                               # snap to an axis so the figure is square
        ox, oz = (1 if ox > 0 else -1), 0
    else:
        ox, oz = 0, (1 if oz > 0 else -1)
    tx, tz = -oz, ox                                     # tangent
    stone = [('minecraft:polished_andesite', 3), ('minecraft:andesite', 1)]
    wall = {'up': 'true', 'north': 'none', 'south': 'none', 'east': 'none', 'west': 'none',
            'waterlogged': 'false'}

    def at(u, v):                                        # u along the tangent, v outward
        return x + u * tx + v * ox, z + u * tz + v * oz

    for u in (-2, -1, 0, 1, 2):                          # level plinth (v inward .. outward)
        for v in (-1, 0, 1):
            px, pz = at(u, v)
            for yy in (y - 2, y - 1):
                put(b, (px, yy, pz), 'minecraft:stone_bricks' if abs(u) == 2 or v == -1 else
                    'minecraft:polished_andesite')
    for u in (-2, -1, 0, 1, 2):                          # robe hem, flared
        for v in (0, 1):
            px, pz = at(u, v)
            put(b, (px, y, pz), tex(stone, px, y, pz, 57))
    for u in (-1, 0, 1):
        for v in (0, 1):
            px, pz = at(u, v)
            put(b, (px, y + 1, pz), tex(stone, px, y + 1, pz, 58))
    for u in (-2, 2):                                    # the flare rounded with stairs
        px, pz = at(u, 0)
        stair(b, (px, y + 1, pz), 'minecraft:polished_andesite_stairs',
              {(1, 0): 'west', (-1, 0): 'east', (0, 1): 'north', (0, -1): 'south'}[(round(-u * tx / 2), round(-u * tz / 2))])
    for u in (-1, 0, 1):                                 # torso with the sash
        px, pz = at(u, 0)
        put(b, (px, y + 2, pz), sash if u == 0 else tex(stone, px, y + 2, pz, 59))
        put(b, (px, y + 3, pz), 'minecraft:polished_andesite')
    px, pz = at(0, 1)
    put(b, (px, y + 2, pz), 'minecraft:polished_andesite')
    put(b, (px, y + 3, pz), 'minecraft:polished_andesite')
    px, pz = at(0, -1)                                   # hands joined in front
    put(b, (px, y + 2, pz), 'minecraft:andesite_wall', wall)
    for u in (-2, 2):                                    # arms hanging at the sides
        px, pz = at(u, 0)
        put(b, (px, y + 2, pz), 'minecraft:andesite_wall', wall)
        put(b, (px, y + 3, pz), 'minecraft:andesite_wall', wall)
        put(b, (px, y + 4, pz), 'minecraft:polished_andesite_slab',
            {'type': 'bottom', 'waterlogged': 'false'})
    for u in (-1, 0, 1):                                 # shoulders
        px, pz = at(u, 0)
        put(b, (px, y + 4, pz), 'minecraft:polished_andesite' if u == 0 else
            'minecraft:polished_andesite_slab', None if u == 0 else
            {'type': 'top', 'waterlogged': 'false'})
    for v in (0, 1):                                     # head (2 deep) and a stone cap
        px, pz = at(0, v)
        put(b, (px, y + 5, pz), 'minecraft:smooth_stone')
        put(b, (px, y + 6, pz), 'minecraft:smooth_stone_slab', {'type': 'bottom', 'waterlogged': 'false'})
    px, pz = at(0, 0)
    put(b, (px, y + 6, pz), 'minecraft:smooth_stone')    # the head stands 7 tall at the front
    px, pz = at(0, -1)
    put(b, (px, y + 5, pz), 'minecraft:light_blue_concrete')   # the arrow tattoo on the brow


def insignia_mosaic(b, cx, y, cz, r, ink='minecraft:light_blue_concrete', ground=None):
    """The Air Nomad insignia laid in the floor: three spiralling arms around a centre whorl."""
    ri = int(math.ceil(r))
    for x in range(cx - ri, cx + ri + 1):
        for z in range(cz - ri, cz + ri + 1):
            d = math.hypot(x - cx, z - cz)
            if d > r:
                continue
            a = math.atan2(z - cz, x - cx)
            phase = (a - d * 0.55) % (2 * math.pi / 3)
            arm = phase < 0.75 and d > 1.2
            if d < 1.0 or arm:
                put(b, (x, y, z), ink)
            elif ground is not None:
                put(b, (x, y, z), tex(ground, x, y, z, 99) if not isinstance(ground, str) else ground)
            if r - 0.9 < d <= r:
                put(b, (x, y, z), 'minecraft:orange_terracotta')


# ---- summit ---------------------------------------------------------------------------------
S = LEVEL['S']
SANCT = (60, 34, 9)
TURNS = 3.5              # the Avatar helix: 3.5 turns, one statue every ~7 blocks of ledge


def sanctuary(b, h):
    """Spec 5 'The sanctuary': a tall circular chamber where a statue of every past Avatar
    spirals around the room in a large swirl (the insignia), in Avatar Cycle order; a large,
    thick wooden door that opens only to a master's airbending; group meditation."""
    cx, cz, R = SANCT
    top = S + 38
    tower(b, h, cx, cz, S, top, R, 26, doors=(), windows=False, chimes=False)
    disc(b, cx, S, cz, R - 0.5, PATH, salt=81)
    insignia_mosaic(b, cx, S, cz, 6.5, ink='minecraft:light_blue_glazed_terracotta' and
                    'minecraft:light_blue_concrete', ground='minecraft:polished_deepslate')
    put(b, (cx, S, cz), 'avatarbending:air_insignia')
    disc(b, cx, top, cz, R - 0.5, 'minecraft:dark_oak_planks')                     # sealed ceiling
    for y in range(S + 12, top - 4, 16):                  # two lapis rings inside and out
        cylinder_shell(b, cx, cz, y, y, R, SPIRE_BAND)
    for k in range(6):                                   # group meditation ring
        a = k * math.pi / 3
        put(b, (cx + round(3.5 * math.cos(a)), S + 1, cz + round(3.5 * math.sin(a))),
            'avatarbending:meditation_mat', {'zephyr': 'false'})
    y0, y1 = S + 3, top - 10
    for i in range(1100):                                # the swirl: a continuous spiral ledge
        t = i / 1099.0
        ang = math.pi / 2 + 2 * math.pi * TURNS * t
        y = int(round(y0 + (y1 - y0) * t)) - 1
        for rr in (R - 1, R - 2, R - 3, R - 4):
            x, z = cx + int(round(rr * math.cos(ang))), cz + int(round(rr * math.sin(ang)))
            if (x, y, z) not in b or b[(x, y, z)][0] == 'minecraft:air':
                put(b, (x, y, z), 'minecraft:smooth_stone_slab', {'type': 'top', 'waterlogged': 'false'})
        x, z = cx + int(round((R - 4) * math.cos(ang))), cz + int(round((R - 4) * math.sin(ang)))
        if i % 55 == 27:
            put(b, (x, y + 1, z), 'minecraft:candle', {'candles': '3', 'lit': 'true', 'waterlogged': 'false'})
    for i, (x, y, z, a) in enumerate(helix(cx, cz, R - 2, y0, y1, 20, TURNS, phase=math.pi / 2)):
        avatar_statue(b, x, y, z, a, ROBES[i % 4])
    for k in range(8):                                   # high clerestory slits for light
        a = 2 * math.pi * (k + 0.5) / 8
        x, z = cx + round(R * math.cos(a)), cz + round(R * math.sin(a))
        for y in range(top - 6, top - 2):
            b[(x, y, z)] = ('minecraft:light_blue_stained_glass', None, None)
    put(b, (cx, top - 1, cz), 'minecraft:lantern', {'hanging': 'true', 'waterlogged': 'false'})
    put(b, (cx, top - 2, cz), 'minecraft:chain', {'axis': 'y', 'waterlogged': 'false'}) if False else None
    z = cz + R                                           # master-only door, south face
    for x in (cx - 1, cx, cx + 1):
        for y in range(S + 1, S + 5):
            put(b, (x, y, z), 'avatarbending:air_door', {'facing': 'south', 'open': 'false'})
        put(b, (x, S, z), 'minecraft:polished_diorite')
    put(b, (cx, S + 5, z), 'avatarbending:air_door_lock', {'facing': 'south', 'master_only': 'true'})
    for x in (cx - 3, cx + 3):                           # the mechanist's bellows (R-DOORS)
        for y in (S + 1, S + 2):
            put(b, (x, y, z), 'avatarbending:air_door_bellows', {'facing': 'south'})
    return top


def forecourt(b):
    """Between the sanctuary door and the wind hallway: incense and banners (spec 7)."""
    cx = SANCT[0]
    for x in range(cx - 7, cx + 8):
        for z in range(44, 52):
            b[(x, S, z)] = (tex(PATH, x, S, z, 85), None, None)
    for x in (cx - 5, cx + 5):
        put(b, (x, S + 1, 47), 'minecraft:polished_andesite')
        put(b, (x, S + 2, 47), 'avatarbending:incense_burner', {'lit': 'true'})
    for x in (cx - 7, cx + 7):
        column(b, x, 50, S + 1, S + 6)


def wind_hallway(b, h):
    """Spec 5: 'long, tall, open-ended corridors that visibly channel air' -- the movement
    spine. Arcaded walls between orange columns, open at both ends onto the stair towers."""
    x0, x1, z0, z1 = 25, 95, 52, 58
    floor = S
    top = floor + 10
    cells = [(x, z) for x in range(x0, x1 + 1) for z in range(z0, z1 + 1)]
    for (x, z) in cells:                                 # piers under the parts over the cliff
        if (x % 5 == 0 and z in (z0, z1)) or h[(x, z)] >= floor - 1:
            foundation(b, h, [(x, z)], floor - 1)
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            b[(x, floor, z)] = (tex(FLOOR_WOOD, x, floor, z, 51), None, None)
            edge = z in (z0, z1)
            for y in range(floor + 1, top):
                if not edge:
                    b[(x, y, z)] = AIR
                elif x % 5 == 0:
                    b[(x, y, z)] = (COLUMN if y < top - 2 else COLUMN_CAP, None, None)
                elif y <= floor + 6 and x % 5 in (2, 3):
                    b[(x, y, z)] = AIR                    # the arcade: air flows through
                elif y <= floor + 7 and x % 5 in (1, 4) and y >= floor + 6:
                    b[(x, y, z)] = ('minecraft:calcite', None, None)
                else:
                    b[(x, y, z)] = (tex(MASONRY, x, y, z, 52), None, None)
            b[(x, top, z)] = (BEAM, {'axis': 'x'}, None) if z in (z0, z1) else \
                ('minecraft:dark_oak_planks', None, None)
        for z in (z0 + 1, z1 - 1):                       # rafters
            if x % 5 == 0:
                put(b, (x, top - 1, z), BEAM, {'axis': 'z'})
    for x in range(x0 + 2, x1 - 1, 10):                  # wind made visible: ambience emitters
        put(b, (x, floor + 7, (z0 + z1) // 2), 'avatarbending:air_ambience', {'ambience': 'wind_hallway'})
        put(b, (x, top - 1, z0 + 1), 'avatarbending:wind_chimes')
    hip_roof(b, x0, z0, x1, z1, top + 1, overhang=2, ridge='x')
    for x in (57, 58, 59, 60, 61, 62, 63):               # doors north (forecourt) and south (plaza)
        for z in (z0, z1):
            for y in range(floor + 1, floor + 6):
                b[(x, y, z)] = AIR
    return (x0, x1, z0, z1)


def cloisters(b):
    """Spec 5: 'cloisters housing dormitory cells for airbenders-in-training', around a simple
    open garden. Cells along the west and north, covered walks with orange columns."""
    x0, z0, x1, z1 = 34, 38, 51, 51
    floor = S
    cell = 4
    for x in range(x0, x1 + 1):                          # garden ground
        for z in range(z0, z1 + 1):
            b[(x, floor, z)] = (tex(TERRACE, x, floor, z, 50), None, None)
    for k in range(4):                                   # north row: 4 cells, doors south
        cx0 = x0 + 4 + k * cell
        hall_walls(b, cx0, z0, cx0 + cell, z0 + 4, floor, 4, salt=55 + k)
        doorway(b, [(cx0 + 2, z0 + 4)], floor, 2)
        put(b, (cx0 + 1, floor + 1, z0 + 1), 'minecraft:white_carpet')
        put(b, (cx0 + 1, floor + 1, z0 + 2), 'minecraft:white_carpet')
        put(b, (cx0 + 3, floor + 1, z0 + 1), 'minecraft:lantern', {'hanging': 'false', 'waterlogged': 'false'})
        b[(cx0 + 2, floor + 3, z0)] = AIR                # window
        if k == 1:
            chest(b, (cx0 + 3, floor + 1, z0 + 3), 'west', LOOT)
    for k in range(3):                                   # west row: 3 cells, doors east
        cz0 = z0 + 4 + k * cell
        hall_walls(b, x0, cz0, x0 + 4, cz0 + cell, floor, 4, salt=61 + k)
        doorway(b, [(x0 + 4, cz0 + 2)], floor, 2)
        put(b, (x0 + 1, floor + 1, cz0 + 1), 'minecraft:white_carpet')
        put(b, (x0 + 2, floor + 1, cz0 + 1), 'minecraft:white_carpet')
        put(b, (x0 + 1, floor + 1, cz0 + 3), 'minecraft:lantern', {'hanging': 'false', 'waterlogged': 'false'})
    hip_roof(b, x0 + 4, z0, x1, z0 + 4, floor + 6, overhang=1, ridge='x')
    hip_roof(b, x0, z0 + 4, x0 + 4, z1, floor + 6, overhang=1, ridge='z')
    for x in range(x0 + 6, x1 + 1, 3):                   # covered walk columns
        column(b, x, z0 + 6, floor + 1, floor + 3)
        for z in (z0 + 5, z0 + 6):
            slab(b, (x, floor + 4, z), 'minecraft:dark_oak_slab', 'top')
    for z in range(z0 + 8, z1 + 1, 3):
        column(b, x0 + 6, z, floor + 1, floor + 3)
    for x in range(x0 + 8, x1):                          # the open, simple garden
        for z in range(z0 + 8, z1):
            put(b, (x, floor, z), 'minecraft:grass_block', {'snowy': 'false'})
            n = noise(x, floor, z, 53)
            if n < 0.07:
                put(b, (x, floor + 1, z), 'minecraft:azalea')
            elif n < 0.11:
                put(b, (x, floor + 1, z), 'minecraft:mossy_cobblestone')
    put(b, (x0 + 12, floor + 1, z0 + 10), 'minecraft:stone_bricks')
    put(b, (x0 + 12, floor + 2, z0 + 10), 'minecraft:lantern', {'hanging': 'false', 'waterlogged': 'false'})


def avatar_quarters(b):
    """Spec 5: dark wood floor carpeted with bison wool woven into Air Nomad whorls, orange
    columns, a reflective pool, a blank stone surface surrounded by vials of coloured sand.
    Its door answers to any airbender; the bellows are the mechanist's route (R-DOORS)."""
    x0, z0, x1, z1 = 70, 37, 86, 51
    floor = S
    hall_walls(b, x0, z0, x1, z1, floor, 6, salt=66)
    window_row(b, x0, z0, x1, z0, floor + 3, every=3, tall=2)
    window_row(b, x1, z0, x1, z1, floor + 3, every=3, tall=2)
    cx, cz = 79, 44
    for x in range(cx - 5, cx + 6):                       # the whorl carpet: three spiral arms
        for z in range(cz - 5, cz + 6):
            r = math.hypot(x - cx, z - cz)
            if r > 5.2:
                continue
            a = math.atan2(z - cz, x - cx)
            arm = (a + r * 0.9) % (2 * math.pi / 3) < math.pi / 3
            put(b, (x, floor + 1, z), 'minecraft:brown_carpet' if r < 1 else
                ('minecraft:white_carpet' if arm else 'minecraft:light_gray_carpet'))
    for (x, z) in ((73, 40), (85, 40), (73, 48), (85, 48)):
        column(b, x, z, floor + 1, floor + 5)
    for x in range(72, 76):                                # reflective pool, sunk
        for z in range(45, 50):
            put(b, (x, floor - 1, z), 'minecraft:black_concrete')
            put(b, (x, floor, z), 'minecraft:water', {'level': '0'})
    for (x, z) in ((83, 41), (84, 41), (83, 42), (84, 42)):  # the painting surface
        put(b, (x, floor + 1, z), 'avatarbending:sand_painting')
    for i, colour in enumerate(['red', 'yellow', 'blue', 'green', 'orange', 'purple']):
        put(b, (79 + i, floor + 1, 38), 'minecraft:stripped_dark_oak_log', {'axis': 'x'})
        put(b, (79 + i, floor + 2, 38), 'minecraft:%s_candle' % colour,   # R-VIALS
            {'candles': '1', 'lit': 'false', 'waterlogged': 'false'})
    chest(b, (85, floor + 1, 50), 'north', LOOT)
    for z in (43, 44, 45):                                 # the airbending door, west face
        for y in range(floor + 1, floor + 4):
            put(b, (x0, y, z), 'avatarbending:air_door', {'facing': 'west', 'open': 'false'})
    put(b, (x0, floor + 4, 44), 'avatarbending:air_door_lock', {'facing': 'west', 'master_only': 'false'})
    for z in (41, 47):
        for y in (floor + 1, floor + 2):
            put(b, (x0, y, z), 'avatarbending:air_door_bellows', {'facing': 'west'})
    roof_top = hip_roof(b, x0, z0, x1, z1, floor + 8, overhang=2, ridge='x')
    spire(b, cx, cz, roof_top, 9, 3.2)


def plaza(b):
    """South of the hallway: the plaza at the head of the great stair, the insignia in the floor,
    two flanking towers framing the stair down to the leaf terrace."""
    for x in range(44, 77):
        for z in range(59, 69):
            if b.get((x, S, z), (None,))[0] in TERRACE_NAMES or (x, S, z) not in b:
                b[(x, S, z)] = (tex(PATH, x, S, z, 87), None, None)
    insignia_mosaic(b, 60, S, 63, 4.6, ground=None)


TERRACE_NAMES = {n for n, _ in TERRACE}


def great_stair(b, x0, x1, z_top, y_top, y_bottom, facing='south'):
    """A broad stone stair descending south from (z_top, y_top) to y_bottom, with railings."""
    n = y_top - y_bottom
    for k in range(n):
        z = z_top + 1 + k
        y = y_top - k - 1
        for x in range(x0, x1 + 1):
            stair(b, (x, y + 1, z), 'minecraft:polished_diorite_stairs', 'north')
            for yy in range(y + 2, y + 5):
                b[(x, yy, z)] = AIR
            for yy in range(min(y, y_bottom) - 2, y + 1):
                b[(x, yy, z)] = (tex(MASONRY, x, yy, z, 88), None, None)
        for x in (x0 - 1, x1 + 1):
            for yy in range(y_bottom - 2, y + 2):
                b[(x, yy, z)] = (tex(MASONRY, x, yy, z, 89), None, None)
            put(b, (x, y + 2, z), 'minecraft:polished_diorite_slab', {'type': 'bottom', 'waterlogged': 'false'})
    return z_top + n


def build_summit(b, h):
    top = sanctuary(b, h)
    forecourt(b)
    tower(b, h, 40, 29, S, S + 22, 5, 17, doors=((1, 0), (0, 1)))
    tower(b, h, 80, 29, S, S + 22, 5, 17, doors=((-1, 0), (0, 1)))
    cloisters(b)
    avatar_quarters(b)
    wind_hallway(b, h)
    plaza(b)
    tower(b, h, 49, 64, S, S + 13, 3, 11, doors=((1, 0),))
    tower(b, h, 71, 64, S, S + 13, 3, 11, doors=((-1, 0),))
    zb = great_stair(b, 57, 63, 68, S, LEVEL['F'])
    open_rim(b, [(x, S + 1, z) for x in range(56, 65) for z in range(66, 72)])
    return top


# ---- the north pinnacles --------------------------------------------------------------------

def pinnacles(b, h):
    """Meditation platforms on rock needles north of the summit, reached by rope bridges, with
    wind chimes (spec 5 isolated, part of the landscape; spec 8 meditation)."""
    rope_bridge(b, 38, -2, 23, S)
    rope_bridge(b, 82, -4, 23, S)
    open_rim(b, [(x, S + 1, z) for x in range(35, 42) for z in range(-4, 25)])
    open_rim(b, [(x, S + 1, z) for x in range(79, 86) for z in range(-6, 25)])
    # N1: an open pavilion with a little blue spire
    cx, cz = 38, -6
    disc(b, cx, S, cz, 4.4, 'minecraft:smooth_stone')
    for (dx, dz) in ((-3, -3), (3, -3), (-3, 3), (3, 3)):
        column(b, cx + dx, cz + dz, S + 1, S + 4)
    for x in range(cx - 4, cx + 5):
        for z in range(cz - 4, cz + 5):
            if max(abs(x - cx), abs(z - cz)) <= 4:
                slab(b, (x, S + 5, z), 'minecraft:dark_oak_slab')
    spire(b, cx, cz, S + 5, 8, 4.2)
    put(b, (cx, S + 4, cz), 'avatarbending:wind_chimes')
    for k in range(4):
        a = k * math.pi / 2 + math.pi / 4
        put(b, (cx + round(2 * math.cos(a)), S + 1, cz + round(2 * math.sin(a))),
            'avatarbending:meditation_mat', {'zephyr': 'false'})
    # N2: open to the sky, a stone lantern and a chime pole
    cx, cz = 82, -8
    disc(b, cx, S, cz, 4.0, 'minecraft:smooth_stone')
    insignia_mosaic(b, cx, S, cz, 3.6, ground=None)
    fill(b, cx + 3, S + 1, cz, cx + 3, S + 4, cz, BEAM, {'axis': 'y'})
    put(b, (cx + 2, S + 4, cz), BEAM, {'axis': 'x'})
    put(b, (cx + 2, S + 3, cz), 'avatarbending:wind_chimes')
    put(b, (cx - 3, S + 1, cz), 'minecraft:stone_bricks')
    put(b, (cx - 3, S + 2, cz), 'minecraft:lantern', {'hanging': 'false', 'waterlogged': 'false'})
    for (dx, dz) in ((-1, -2), (1, -2), (0, 2)):
        put(b, (cx + dx, S + 1, cz + dz), 'avatarbending:meditation_mat', {'zephyr': 'false'})


# ---- east: training grounds -----------------------------------------------------------------
E = LEVEL['E']


def gates_course(b, ox, oz):
    """Spec 4 stage 1: the airbending gates. 5 x 5 panels on a 3-block grid (GateSweep); a
    spruce court fenced on two sides, start and finish mats on the axis."""
    fill(b, ox, E, oz, ox + 19, E, oz + 16, 'minecraft:spruce_planks')
    for x in range(ox + 3, ox + 16, 3):
        for z in range(oz + 2, oz + 15, 3):
            put(b, (x, E + 1, z), 'avatarbending:gate_panel')
    for x in range(ox - 1, ox + 21):
        for z in (oz - 1, oz + 17):
            put(b, (x, E + 1, z), 'minecraft:dark_oak_fence',
                {'east': 'true', 'west': 'true', 'north': 'false', 'south': 'false', 'waterlogged': 'false'})
    for x in (ox - 1, ox + 20):                           # gate arches at both ends
        for z in (oz + 5, oz + 11):
            column(b, x, z, E + 1, E + 5)
        for z in range(oz + 5, oz + 12):
            put(b, (x, E + 6, z), BEAM, {'axis': 'z'})
    put(b, (ox, E + 1, oz + 8), 'avatarbending:trial_mat', {'kind': 'gates', 'role': 'start'})
    put(b, (ox + 18, E + 1, oz + 8), 'avatarbending:trial_mat', {'kind': 'gates', 'role': 'finish'})


def pole_field(b, ox, oz):
    """Spec 4: the bamboo pole field, 'the heaven-to-earth connection'. The floor is a hazard;
    16 caps are marked (R-POLE); neighbouring heights differ by at most one block so every hop
    is jumpable. Entered from a raised platform on the north side."""
    for x in range(ox, ox + 15):
        for z in range(oz, oz + 15):
            put(b, (x, E, z), 'avatarbending:trial_hazard', {'hazard': 'pole_ground'})
    index = 0
    heights = {}
    for zi, z in enumerate(range(oz + 1, oz + 14, 2)):
        xs = list(range(ox + 1, ox + 14, 2))
        if zi % 2:
            xs.reverse()
        for x in xs:
            hgt = max(2, min(4, 3 + round(0.9 * math.sin(x * 0.35) + 0.6 * math.cos(z * 0.4))))
            heights[(x, z)] = hgt
            for y in range(E + 1, E + hgt):
                put(b, (x, y, z), 'minecraft:bamboo_block', {'axis': 'y'})
            if index < 16:
                put(b, (x, E + hgt, z), 'avatarbending:trial_checkpoint',
                    {'marker': 'pole_cap', 'index': str(index)})
                index += 1
            else:
                put(b, (x, E + hgt, z), 'minecraft:stripped_bamboo_block', {'axis': 'y'})
    for (x, z), hgt in heights.items():
        for (dx, dz) in ((2, 0), (0, 2)):
            if (x + dx, z + dz) in heights:
                assert abs(heights[(x + dx, z + dz)] - hgt) <= 1, 'unjumpable pole step at %s' % ((x, z),)
    fill(b, ox + 6, E + 1, oz - 3, ox + 8, E + 3, oz - 1, 'minecraft:spruce_planks')
    for i, x in enumerate((ox + 3, ox + 4, ox + 5)):
        stair(b, (x, E + 1 + i, oz - 2), 'minecraft:spruce_stairs', 'east')
    put(b, (ox + 7, E + 4, oz - 2), 'avatarbending:trial_mat', {'kind': 'pole_field', 'role': 'start'})
    return index


def bagua_circle(b, cx, cz):
    """Spec 4: the Bagua Circle courtyard (Northern temple): an octagonal walking ring, the eight
    trigrams around it, the centre stone; the place Baguazhang is taught."""
    disc(b, cx, E, cz, 7.5, TERRACE, salt=91)
    for x in range(cx - 6, cx + 7):
        for z in range(cz - 6, cz + 7):
            r = max(abs(x - cx), abs(z - cz)) * 0.9 + min(abs(x - cx), abs(z - cz)) * 0.4
            if 3.0 <= r <= 5.0:
                b[(x, E, z)] = (tex(PATH, x, E, z, 92), None, None)
    for k in range(8):
        a = k * math.pi / 4
        for j in range(3):
            x = cx + round((6.2 + 0.6 * j) * math.cos(a))
            z = cz + round((6.2 + 0.6 * j) * math.sin(a))
            put(b, (x, E, z), 'minecraft:polished_blackstone' if (k >> (j % 3)) & 1 else 'minecraft:calcite')
    for k in range(8):                                    # eight low posts with lanterns
        a = k * math.pi / 4 + math.pi / 8
        x, z = cx + round(8.6 * math.cos(a)), cz + round(8.6 * math.sin(a))
        put(b, (x, E + 1, z), 'minecraft:stone_bricks')
        put(b, (x, E + 2, z), 'minecraft:lantern', {'hanging': 'false', 'waterlogged': 'false'})
    put(b, (cx, E + 1, cz), 'avatarbending:bagua_centre')


def obstacle_course(b, ox, oz):
    """Spec 4: 'suspended sand bags to avoid, a rope to cross, balancing posts to navigate,
    and a large rock wall to climb'. (Plan layout, offset.)"""
    def P(x, z):
        return ox + x - 8, oz + z - 26
    x0, z0 = P(8, 26)
    x1, z1 = P(14, 52)
    fill(b, x0, E, z0, x1, E, z1, 'minecraft:spruce_planks')
    put(b, (*P(11, 27)[:1], E + 1, P(11, 27)[1]), 'avatarbending:trial_mat', {'kind': 'obstacle', 'role': 'start'})
    for z, xs in ((30, (9, 11, 13)), (32, (10, 12)), (34, (9, 11, 13))):
        for x in range(8, 15):
            px, pz = P(x, z)
            put(b, (px, E + 4, pz), BEAM, {'axis': 'x'})
        for x in (8, 14):
            px, pz = P(x, z)
            fill(b, px, E + 1, pz, px, E + 3, pz, BEAM, {'axis': 'y'})
        for x in xs:
            px, pz = P(x, z)
            put(b, (px, E + 3, pz), 'minecraft:chain', {'axis': 'y', 'waterlogged': 'false'})
            put(b, (px, E + 2, pz), 'avatarbending:trial_hazard', {'hazard': 'sandbag'})
    for x in range(8, 15):
        for z in range(37, 48):
            px, pz = P(x, z)
            for y in range(E - 3, E + 1):
                b[(px, y, pz)] = AIR
            put(b, (px, E - 4, pz), 'minecraft:hay_block', {'axis': 'y'})
    for z in range(37, 42):
        px, pz = P(11, z)
        put(b, (px, E, pz), 'minecraft:chain', {'axis': 'z', 'waterlogged': 'false'})
    for y in range(E - 3, E + 1):
        px, pz = P(9, 37)
        put(b, (px, y, pz), 'minecraft:ladder', {'facing': 'south', 'waterlogged': 'false'})
    for (x, z) in ((10, 43), (12, 44), (10, 45), (12, 46), (11, 47)):
        px, pz = P(x, z)
        fill(b, px, E - 3, pz, px, E, pz, 'minecraft:stripped_spruce_log', {'axis': 'y'})
    px0, pz0 = P(8, 50)
    px1, pz1 = P(14, 52)
    fill_tex(b, px0, E + 1, pz0, px1, E + 5, pz1, ROCK, salt=93)
    for x in range(8, 15):
        px, pz = P(x, 49)
        for y in range(E + 1, E + 6):
            put(b, (px, y, pz), 'minecraft:vine', {'south': 'true', 'north': 'false', 'east': 'false',
                                                   'west': 'false', 'up': 'false'})
    px, pz = P(11, 51)
    put(b, (px, E + 6, pz), 'avatarbending:trial_mat', {'kind': 'obstacle', 'role': 'finish'})
    for i in range(5):
        px, pz = P(15 + i, 51)
        stair(b, (px, E + 5 - i, pz), 'minecraft:cobblestone_stairs', 'west')
        for y in range(E + 1, E + 5 - i):
            put(b, (px, y, pz), 'minecraft:cobblestone')


def straw_exercise(b, cx, cz):
    """Spec 4: a fire ringed by tall narrow bundles of straw."""
    disc(b, cx, E, cz, 4.5, 'minecraft:gravel')
    put(b, (cx, E + 1, cz), 'avatarbending:straw_burner', {'lit': 'true'})
    for k in range(8):
        a = k * math.pi / 4
        x, z = cx + round(3 * math.cos(a)), cz + round(3 * math.sin(a))
        put(b, (x, E + 1, z), 'avatarbending:straw_bundle', {'burning': 'false'})
        put(b, (x, E + 2, z), 'avatarbending:straw_bundle', {'burning': 'false'})


def meditation_terrace(b, x0, z0):
    """A roofed meditation pavilion on the north point of the training plateau, chimes and
    incense (spec 8 meditation; spec 7 incense and wind chimes)."""
    x1, z1 = x0 + 8, z0 + 8
    fill(b, x0, E + 1, z0, x1, E + 1, z1, 'minecraft:smooth_stone')
    for (x, z) in ((x0 + 2, z0 + 3), (x0 + 4, z0 + 3), (x0 + 6, z0 + 3), (x0 + 2, z0 + 6),
                   (x0 + 4, z0 + 6), (x0 + 6, z0 + 6)):
        put(b, (x, E + 2, z), 'avatarbending:meditation_mat', {'zephyr': 'false'})
    for (x, z) in ((x0, z0), (x1, z0), (x0, z1), (x1, z1)):
        column(b, x, z, E + 2, E + 5)
    top = hip_roof(b, x0, z0, x1, z1, E + 6, overhang=1, ridge='x')
    spire(b, x0 + 4, z0 + 4, top, 7, 2.6)
    put(b, (x0 + 4, E + 5, z0 + 4), 'avatarbending:wind_chimes')
    put(b, (x0 + 4, E + 2, z0 + 1), 'avatarbending:incense_burner', {'lit': 'true'})
    chest(b, (x0 + 1, E + 2, z0 + 4), 'east', LOOT)


def build_east(b, h):
    meditation_terrace(b, 100, 11)
    gates_course(b, 96, 22)
    marked = pole_field(b, 104, 41)
    bagua_circle(b, 104, 69)
    obstacle_course(b, 96, 78)
    straw_exercise(b, 113, 86)
    assert marked == 16, 'the pole field needs 16 marked caps'
    # a training-ground tower at the plateau's south-east corner
    tower(b, h, 114, 100, E, E + 16, 3, 12, doors=((-1, 0),))


# ---- west: stables, airball, crematorium, glider deck ---------------------------------------
Wl = LEVEL['W']


def bison_stables(b, h):
    """Spec 5 'bison pen and stables': a tall hall with great open arches on the east (a ten-ton
    flying bison walks in), stalls of hay, water troughs. Empty: the bison is deferred (R-BISON)."""
    x0, z0, x1, z1 = 3, 22, 25, 42
    floor = Wl
    hall_walls(b, x0, z0, x1, z1, floor, 11, salt=71)
    for x in range(x0 + 1, x1):
        for z in range(z0 + 1, z1):
            b[(x, floor, z)] = ('minecraft:coarse_dirt', None, None) if noise(x, 0, z, 72) < 0.5 \
                else ('minecraft:rooted_dirt', None, None)
    for (za, zb) in ((z0 + 2, z0 + 8), (z0 + 12, z0 + 18)):  # two great arches, east face
        for z in range(za, zb + 1):
            for y in range(floor + 1, floor + 9):
                if y < floor + 8 or (za < z < zb):
                    b[(x1, y, z)] = AIR
    for z in range(z0 + 3, z1 - 2, 3):                     # stall partitions
        for x in range(x0 + 1, x0 + 7):
            put(b, (x, floor + 1, z), 'minecraft:spruce_fence',
                {'east': 'true', 'west': 'true', 'north': 'false', 'south': 'false', 'waterlogged': 'false'})
        for (dx, dz) in ((1, 1), (2, 1), (1, 2)):
            put(b, (x0 + dx, floor + 1, z + dz), 'minecraft:hay_block', {'axis': 'y'})
        put(b, (x0 + 1, floor + 2, z + 1), 'minecraft:hay_block', {'axis': 'x'})
    for z in range(z0 + 2, z1 - 1):                        # a long water trough
        put(b, (x0 + 9, floor + 1, z), 'minecraft:water_cauldron', {'level': '3'})
    window_row(b, x0, z0, x1, z0, floor + 6, every=3, tall=3)
    window_row(b, x0, z1, x1, z1, floor + 6, every=3, tall=3)
    for z in range(z0 + 4, z1 - 2, 6):
        put(b, (x0 + 12, floor + 10, z), 'minecraft:lantern', {'hanging': 'true', 'waterlogged': 'false'})
    top = hip_roof(b, x0, z0, x1, z1, floor + 13, overhang=2, ridge='z')
    for (cx, cz) in ((x0, z0), (x1, z0), (x0, z1), (x1, z1)):
        put(b, (cx, floor + 12, cz), 'avatarbending:air_nomad_banner', {'facing': 'east'}) if False else None
    put(b, (x1 + 1, floor + 9, z0 + 10), 'avatarbending:air_nomad_banner', {'facing': 'east'})
    spire(b, 14, 32, top, 9, 3.2)


def airball_arena(b, x0, z0):
    """Spec 8: a court of 120+ unevenly spaced wooden poles 15-25 ft tall and ~2 ft wide, and a
    goal (a wooden square with an embedded circle) that spins when struck. Goal at the east end,
    facing west: the ball's home is goal + 10 west + 2 up (AirballGoalBlock.homeOf)."""
    x1, z1 = x0 + 24, z0 + 14
    floor = Wl
    fill(b, x0, floor, z0, x1, floor, z1, 'minecraft:dark_oak_planks')
    goal = (x1, floor + 5, z0 + 7)
    home = (goal[0] - 10, goal[1] + 2, goal[2])
    poles = 0
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if abs(x - home[0]) <= 1 and abs(z - home[2]) <= 1:
                continue
            if abs(x - goal[0]) <= 2 and abs(z - goal[2]) <= 2:
                continue
            if noise(x, 0, z, 101) < 0.34:
                hgt = 5 + int(noise(x, 1, z, 102) * 4)
                fill(b, x, floor + 1, z, x, floor + hgt, z, 'minecraft:stripped_spruce_log', {'axis': 'y'})
                poles += 1
    fill(b, goal[0], floor + 1, goal[2], goal[0], goal[1] - 1, goal[2], 'minecraft:stripped_dark_oak_log', {'axis': 'y'})
    put(b, goal, 'avatarbending:airball_goal', {'facing': 'west'})
    for x in range(x0, x1 + 1):
        stair(b, (x, floor + 1, z0 - 1), 'minecraft:spruce_stairs', 'south')
    return poles, home


def crematorium(b, x0, z0):
    """Spec 5: the crematorium, the canon Air Nomad funerary practice (Southern temple): a
    raised stone dais with a bier and a pyre basin under an open roof, a tall chimney."""
    floor = Wl
    fill(b, x0, floor + 1, z0, x0 + 12, floor + 1, z0 + 8, 'minecraft:polished_andesite')
    for x in range(x0 + 4, x0 + 9):
        slab(b, (x, floor + 2, z0 + 3), 'minecraft:polished_andesite_slab')
    put(b, (x0 + 6, floor + 2, z0 + 5), 'minecraft:soul_campfire',
        {'lit': 'false', 'facing': 'north', 'signal_fire': 'false', 'waterlogged': 'false'})
    for (x, z) in ((x0, z0), (x0 + 12, z0), (x0, z0 + 8), (x0 + 12, z0 + 8)):
        column(b, x, z, floor + 2, floor + 6)
    hip_roof(b, x0, z0, x0 + 12, z0 + 8, floor + 7, overhang=1, ridge='x')
    fill(b, x0 + 10, floor + 2, z0 + 6, x0 + 11, floor + 16, z0 + 7, 'minecraft:stone_bricks')


def glider_platform(b, h):
    """Spec 5: 'a glider landing platform on the outer edge' -- a deck cantilevered off the north
    end of the west plateau over the drop, braced by struts, banners as wind socks."""
    floor = Wl
    for x in range(4, 18):
        for z in range(5, 18):
            put(b, (x, floor, z), 'minecraft:spruce_planks')
            for y in range(floor + 1, floor + 5):
                b.setdefault((x, y, z), AIR)
    for x in range(4, 18):
        put(b, (x, floor, 5), 'minecraft:stripped_dark_oak_log', {'axis': 'x'})
    for z in range(5, 18):
        put(b, (4, floor, z), 'minecraft:stripped_dark_oak_log', {'axis': 'z'})
        put(b, (17, floor, z), 'minecraft:stripped_dark_oak_log', {'axis': 'z'})
    for (x, z) in ((4, 5), (17, 5), (4, 11), (17, 11)):    # struts down to the rock
        for y in range(h[(x, z)], floor):
            put(b, (x, y, z), BEAM, {'axis': 'y'})
    insignia_mosaic(b, 11, floor, 11, 4.5, ground=None)
    for x in (5, 11, 16):
        put(b, (x, floor + 1, 5), 'avatarbending:air_nomad_banner', {'facing': 'north'})


def build_west(b, h):
    glider_platform(b, h)
    bison_stables(b, h)
    poles, home = airball_arena(b, 3, 62)
    crematorium(b, 7, 88)
    assert poles >= 100, 'spec 8: the court is a forest of poles (%d)' % poles
    return home


# ---- leaf terrace and garden ----------------------------------------------------------------
F = LEVEL['F']


def leaf_courtyard(b, cx=60, cz=78):
    """Spec 5 (Northern temple): 'a leaf-shaped courtyard with five protuberances, each ending
    in a flying bison statue -- where benders relaxed after training'. A palmate leaf fanned
    south, away from the temple, its stem the great stair."""
    lobes = [math.radians(a) for a in (0, 50, 90, 130, 180)]

    def radius(a):
        best = 0.0
        for t in lobes:
            d = math.atan2(math.sin(a - t), math.cos(a - t))
            best = max(best, max(0.0, math.cos(d * 4.5)) ** 3)
        return 6.0 + 11.0 * best

    inside_f = dict((n, d) for n, d, _, _ in PLATEAUS)['F']
    for x in range(cx - 24, cx + 25):
        for z in range(cz - 10, cz + 12):
            if inside_f(x, z) > -0.5:
                continue
            d = math.hypot((x - cx) / 1.6, z - cz)
            a = math.atan2(z - cz, (x - cx) / 1.6)
            r = radius(a) * 0.62 if 0 <= a <= math.pi else 6.0
            if d <= r:
                edge = d > r - 1.0
                b[(x, F, z)] = (tex(PATH, x, F, z, 71) if edge else 'minecraft:polished_diorite', None, None)
    for x in range(cx - 1, cx + 2):                        # the midrib
        for z in range(cz - 6, cz + 9):
            b[(x, F, z)] = ('minecraft:smooth_stone', None, None)
    for t in lobes:                                        # a bison at each lobe's tip, facing out
        sx, sz = cx + round(22.0 * math.cos(t)), cz + round(9.5 * math.sin(t))
        fx, fz = (1 if math.cos(t) >= -1e-6 else -1), 0      # facing out along the leaf's long axis
        bison_statue(b, sx, F + 1, sz, fx, fz, k=0.8)
    for (x, z, f) in ((cx - 4, cz + 2, 'east'), (cx + 4, cz + 2, 'west'),
                      (cx - 4, cz + 6, 'east'), (cx + 4, cz + 6, 'west')):
        stair(b, (x, F + 1, z), 'minecraft:spruce_stairs', f)


def garden(b, h):
    """The Floating Garden (spec 5): built vertically along the mountainside, branching footpaths
    switching back between terraced bands (a meditation maze), shrines, benches, raked gravel
    with arranged stones, koi ponds under the walkways, the moon peach orchard, and a sky-blue
    torii at the entrance."""
    levels = [F] + [y for _, _, y in BANDS]
    starts = [(87 - 1)] + [z0 for z0, _, _ in BANDS]
    paths = []
    for i, (z0, z1, y) in enumerate(BANDS):
        pz = {}
        for x in range(GX0 + 1, GX1):
            zc = z0 + 2 + (1 if math.sin(x / 3.5 + i * 1.7) > 0.35 else 0) - bend(x)
            pz[x] = zc
            for w in (0, 1):
                b[(x, y, zc + w)] = (tex(PATH, x, y, zc + w, 131), None, None)
                for yy in (y + 1, y + 2, y + 3):
                    b[(x, yy, zc + w)] = AIR
            if x % 6 != 3:                                 # hedges with gaps: the maze
                b[(x, y + 1, zc - 1)] = FLOWERING if noise(x, y, zc, 9) < 0.25 else HEDGE
                b[(x, y + 1, zc + 2)] = FLOWERING if noise(x, y, zc, 8) < 0.25 else HEDGE
        paths.append(pz)
    # flights between levels, alternating ends, cut into the retaining wall along x
    for i in range(len(BANDS)):
        y_up = levels[i]
        z0, z1, y = BANDS[i]
        drop = y_up - y
        east = (i % 2 == 0)
        sx = GX1 - 1 if east else GX0 + 1
        if i == 0:
            sx = 74                                         # inside the leaf terrace's rounded edge
        step = -1 if east else 1
        zb = z0 - max(bend(sx + step * k) for k in range(drop + 1))   # one straight row
        for k in range(drop):
            x = sx + step * k
            yy = y_up - 1 - k
            for fy in range(y - 2, yy):
                b[(x, fy, zb)] = ('minecraft:stone_bricks', None, None)
            stair(b, (x, yy, zb), 'minecraft:stone_brick_stairs', 'east' if east else 'west')
            for a in (1, 2, 3):
                b[(x, yy + a, zb)] = AIR
        zt = zb - 1
        b[(sx, y_up, zt)] = (tex(PATH, sx, y_up, zt, 135), None, None)
        for a in (1, 2, 3):
            b[(sx, y_up + a, zt)] = AIR
        b[(sx - step, y_up, zt)] = (tex(PATH, sx, y_up, zt, 135), None, None)
        z_from = paths[i - 1][sx] if i > 0 else zt - 3       # the upper path -> the flight's head
        for z in range(min(z_from, zt), zt + 1):
            b[(sx, y_up, z)] = (tex(PATH, sx, y_up, z, 137), None, None)
            for a in (1, 2, 3):
                b[(sx, y_up + a, z)] = AIR
        # walk from the flight's foot to the path
        fx = sx + step * drop
        for z in range(zb, paths[i][max(GX0 + 1, min(GX1 - 1, fx))] + 1):
            b[(fx, y, z)] = (tex(PATH, fx, y, z, 136), None, None)
            for a in (1, 2, 3):
                b[(fx, y + a, z)] = AIR
    # features in the front rows of each band
    for i, (z0, z1, y) in enumerate(BANDS):
        kind = ['pond', 'gravel', 'orchard', 'shrines', 'pond'][i]
        if kind == 'pond':
            for x in range(GX0 + 6, GX1 - 6):
                fz = z0 + 4 - bend(x)
                for z in (fz, fz + 1):
                    put(b, (x, y - 2, z), 'minecraft:clay')
                    put(b, (x, y - 1, z), 'minecraft:water', {'level': '0'})
                    put(b, (x, y, z), 'minecraft:water', {'level': '0'})
                    if noise(x, y, z, 141) < 0.14:
                        put(b, (x, y + 1, z), 'minecraft:lily_pad')
            for x in range(GX0 + 9, GX1 - 6, 8):           # walkways over the koi
                fz = z0 + 4 - bend(x)
                for z in (fz, fz + 1):
                    slab(b, (x, y + 1, z), 'minecraft:spruce_slab', 'bottom')
                    slab(b, (x + 1, y + 1, z), 'minecraft:spruce_slab', 'bottom')
        elif kind == 'gravel':
            for x in range(GX0 + 4, GX1 - 4):
                fz = z0 + 4 - bend(x)
                for z in (fz, fz + 1):
                    put(b, (x, y, z), 'minecraft:gravel' if (x % 2 == 0) else 'minecraft:light_gray_concrete_powder')
            for x in range(GX0 + 7, GX1 - 4, 9):
                fz = z0 + 4 - bend(x)
                put(b, (x, y + 1, fz), 'minecraft:mossy_cobblestone')
                put(b, (x + 1, y + 1, fz + 1), 'minecraft:andesite')
        elif kind == 'orchard':
            for x in range(GX0 + 4, GX1 - 4):
                fz = z0 + 4 - bend(x)
                put(b, (x, y - 1, fz), 'minecraft:dirt')
                put(b, (x, y, fz), 'minecraft:farmland', {'moisture': '7'})
                put(b, (x, y + 1, fz), 'avatarbending:moon_peach_crop', {'age': '7'})
                put(b, (x, y, fz + 1), 'minecraft:water', {'level': '0'})
        elif kind == 'shrines':
            for x0 in range(GX0 + 6, GX1 - 8, 14):
                shrine(b, x0, y, z0 + 3 - bend(x0 + 2))
        for x in range(GX0 + 3, GX1 - 3, 7):              # benches facing the drop
            stair(b, (x, y + 1, z1 - bend(x)), 'minecraft:spruce_stairs', 'north')
    # the entrance: torii at the bottom of the garden, steps down to grade
    z0, z1, y = BANDS[-1]
    tx = 60
    for z in range(z1 - 3, D):
        for x in range(tx - 2, tx + 3):
            b[(x, y if z <= z1 else y, z)] = (tex(PATH, x, y, z, 160), None, None)
            for a in (1, 2, 3, 4, 5, 6, 7, 8):
                b[(x, y + a, z)] = AIR
    for x in range(tx - 2, tx + 3):                        # connect the bottom path to the gate
        for z in range(z0 + 2, z1 - 2):
            b[(x, y, z)] = (tex(PATH, x, y, z, 161), None, None)
            for a in (1, 2, 3):
                b[(x, y + a, z)] = AIR
    torii(b, tx, y, z1 - 1)
    zz = BANDS[-1][1] + 1                                   # steps down the apron to grade
    yy = y
    while yy > GRADE + 1:
        for x in range(tx - 2, tx + 3):
            stair(b, (x, yy, zz), 'minecraft:stone_brick_stairs', 'north')
            for fy in range(max(0, yy - 6), yy):
                b[(x, fy, zz)] = ('minecraft:stone_bricks', None, None)
            for a in (1, 2, 3, 4):
                b[(x, yy + a, zz)] = AIR
        for x in (tx - 3, tx + 3):
            for fy in range(max(0, yy - 6), yy + 2):
                b[(x, fy, zz)] = ('minecraft:stone_bricks', None, None)
        zz += 1
        yy -= 1


def shrine(b, x, y, z):
    """A small shrine pavilion (5 x 3) with a monk statue and a lantern (spec 5 'shrines')."""
    for (dx, dz) in ((0, 0), (4, 0), (0, 2), (4, 2)):
        column(b, x + dx, z + dz, y + 1, y + 3)
    hip_roof(b, x, z, x + 4, z + 2, y + 4, overhang=1, ridge='x')
    put(b, (x + 2, y + 1, z + 1), 'minecraft:orange_terracotta')
    put(b, (x + 2, y + 2, z + 1), 'minecraft:yellow_terracotta')
    put(b, (x + 2, y + 3, z + 1), 'minecraft:calcite')
    put(b, (x + 1, y + 1, z + 1), 'minecraft:lantern', {'hanging': 'false', 'waterlogged': 'false'})


def torii(b, x, y, z):
    """Spec 5: 'a sky-blue torii gate at one entrance' (spanning x, path runs along z)."""
    for px in (x - 3, x + 3):
        fill(b, px, y + 1, z, px, y + 6, z, 'minecraft:light_blue_concrete')
        put(b, (px, y, z), 'minecraft:polished_andesite')
    fill(b, x - 3, y + 5, z, x + 3, y + 5, z, 'minecraft:light_blue_concrete')          # nuki
    fill(b, x - 4, y + 7, z, x + 4, y + 7, z, 'minecraft:light_blue_concrete')          # kasagi
    put(b, (x, y + 6, z), 'minecraft:light_blue_concrete')
    stair(b, (x - 5, y + 7, z), 'minecraft:oxidized_cut_copper_stairs', 'east', 'top')
    stair(b, (x + 5, y + 7, z), 'minecraft:oxidized_cut_copper_stairs', 'west', 'top')
    put(b, (x, y + 4, z), 'avatarbending:wind_chimes')


# ---- NPC spawn points (handed to lane-npc-avatar) --------------------------------------------

def npc_spawns(home):
    """Template-relative standing positions (feet) for the NPC lane. role -> list of [x, y, z]."""
    cx, cz, _ = SANCT
    return {
        'monk_elder_sanctuary': [[cx, S + 1, cz + 3]],
        'monk_cloister_cells': [[40, S + 1, 40], [44, S + 1, 40], [48, S + 1, 40], [36, S + 1, 47]],
        'monk_wind_hallway': [[40, S + 1, 55], [80, S + 1, 55]],
        'monk_plaza': [[60, S + 1, 61]],
        'avatar_quarters_keeper': [[77, S + 1, 47]],
        'trainer_gates': [[95, E + 1, 30]],
        'trainer_pole_field': [[111, E + 1, 37]],
        'trainer_bagua': [[104, E + 1, 62]],
        'trainer_obstacle': [[100, E + 1, 76]],
        'trainer_straw': [[108, E + 1, 86]],
        'monk_meditation_terrace': [[104, E + 2, 16]],
        'bison_keeper_stables': [[15, Wl + 1, 32]],
        'airball_players': [[home[0], Wl + 1, home[2] - 3], [home[0] - 6, Wl + 1, home[2] + 3]],
        'glider_platform_watch': [[11, Wl + 1, 14]],
        'pilgrims_leaf_courtyard': [[60, F + 1, 80]],
        'garden_monks': [[50, BANDS[0][2] + 1, BANDS[0][0] + 2], [70, BANDS[2][2] + 1, BANDS[2][0] + 2]],
        'gatekeeper_torii': [[58, BANDS[-1][2] + 1, BANDS[-1][1] - 2]],
        'meditation_pinnacles': [[38, S + 1, -5], [82, S + 1, -10]],
    }


def creature_spawns(b):
    """Template-relative spawn markers for the CREATURES lane (flying bison, winged lemurs, koi;
    entity ids avatarbending:<species>). Feet positions on open floor; koi positions are water
    cells. Wired to its CreatureSpawns helper once that is on dev."""
    p0, p2, p4 = BANDS[0], BANDS[2], BANDS[4]

    def name(q):
        return b.get(tuple(q), AIR)[0]

    def open_floor(q):
        return name(q) == 'minecraft:air' and name((q[0], q[1] + 1, q[2])) == 'minecraft:air' \
            and name((q[0], q[1] - 1, q[2])) not in ('minecraft:air', 'minecraft:water')

    lemurs = [q for q in ([x, p2[2] + 1, p2[0] + 2 - bend(x) + dz] for x in range(44, 80, 3) for dz in (0, 1))
              if open_floor(q)]
    koi = [q for q in ([x, p[2], p[0] + 4 - bend(x)] for p in (p0, p4) for x in range(46, 76, 4))
           if name(q) == 'minecraft:water' and name((q[0], q[1] - 1, q[2])) == 'minecraft:water']
    out = {
        'flying_bison_adult': [[16, Wl + 1, 32]],                     # stables, by the trough
        'flying_bison_calf': [[19, Wl + 1, 26], [21, Wl + 1, 33], [19, Wl + 1, 39]],
        'winged_lemur': lemurs[::max(1, len(lemurs) // 4)][:4],       # on the orchard path
        'koi': koi[::max(1, len(koi) // 6)][:6],                        # in the koi ponds
    }
    for k in ('flying_bison_adult', 'flying_bison_calf'):
        assert all(open_floor(q) for q in out[k]), k
    assert len(out['winged_lemur']) >= 2 and len(out['koi']) >= 4, out
    return out


# ---- assembly --------------------------------------------------------------------------------

def free_above(b, x, y, z):
    return b.get((x, y + 1, z), AIR)[0] == 'minecraft:air' and b.get((x, y + 2, z), AIR)[0] == 'minecraft:air'


def build():
    b = {}
    h, owner = massif()
    walls = rim(h, owner)
    build_rock(b, h, owner, walls)
    clear_above(b, h, owner)
    build_summit(b, h)
    pinnacles(b, h)
    # hallway stair towers: W plateau (L38) and E plateau (L44) up to the hallway floor (L60)
    spiral_stair_tower(b, h, 21, 55, Wl, S, S + 12, door_low=(0, 1), door_high=(1, 0))
    spiral_stair_tower(b, h, 99, 55, E, S, S + 12, door_low=(0, 1), door_high=(-1, 0))
    open_rim(b, [(x, Wl + 1, z) for x in range(17, 30) for z in range(50, 62)])
    open_rim(b, [(x, E + 1, z) for x in range(90, 104) for z in range(50, 62)])
    build_east(b, h)
    home = build_west(b, h)
    leaf_courtyard(b)
    garden(b, h)
    b = {p: v for p, v in b.items() if -PAD <= p[0] < W + PAD and -PADN <= p[2] < D + PAD and p[1] >= 0}
    return b, h, home


def walk_checks(b, home):
    start = (60, BANDS[-1][2] + 1, BANDS[-1][1] - 1)
    targets = [
        ('torii', (60, BANDS[-1][2] + 1, BANDS[-1][1] - 2)),
        ('leaf courtyard', (52, F + 1, 76)),
        ('summit plaza', (60, S + 1, 60)),
        ('sanctuary door', (SANCT[0], S + 1, SANCT[1] + SANCT[2] + 2)),
        ('wind hallway west end', (27, S + 1, 55)),
        ('wind hallway east end', (93, S + 1, 55)),
        ('training plateau', (100, E + 1, 62)),
        ('gates start', (95, E + 1, 30)),
        ('west plateau', (20, Wl + 1, 60)),
        ('glider deck', (11, Wl + 1, 9)),
        ('stables', (15, Wl + 1, 32)),
        ('pinnacle N1', (38, S + 1, -4)),
        ('pinnacle N2', (82, S + 1, -5)),
        ('cloister garden', (46, S + 1, 47)),
    ]
    assert_reachable(b, start, targets, label='summit_temple')


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--previews', action='store_true', help='also write cutaway previews to build/air_preview')
    ap.add_argument('--no-walk', action='store_true')
    args = ap.parse_args()
    b, h, home = build()
    if not args.no_walk:
        walk_checks(b, home)
    b_layout = b
    b = {(x + PAD, y, z + PADN): v for (x, y, z), v in b.items()}
    write('summit_temple', b)
    spawns = {k: [[p[0] + PAD, p[1], p[2] + PADN] for p in v] for k, v in npc_spawns(home).items()}
    out = os.path.join(ROOT, 'src', 'main', 'resources', 'data', 'avatarbending', 'air_npc_spawns',
                       'summit_temple.json')
    os.makedirs(os.path.dirname(out), exist_ok=True)
    with open(out, 'w', encoding='utf-8', newline='\n') as fh:
        json.dump({'template': 'avatarbending:air/summit_temple', 'grade_y': GRADE,
                   'note': 'template-relative feet positions; see docs/superpowers/sdd/air-world/progress.md',
                   'spawns': spawns,
                   'creatures': {k: [[q[0] + PAD, q[1], q[2] + PADN] for q in v]
                                 for k, v in creature_spawns(b_layout).items()}}, fh, indent=2)
        fh.write('\n')
    if args.previews:
        full = hull(b)
        write_tiles('summit_full', full, 3, 3)
        write_preview('summit_cut_z', hull(cut_near_half(b, 'z')))
        write_preview('summit_cut_x', hull(cut_near_half(b, 'x')))
        cx, cz, R = SANCT
        cx, cz = cx + PAD, cz + PADN
        sanct = crop(b, cx - R - 1, S - 1, cz - R - 1, cx + R + 1, S + 60, cz + R + 1)
        write_preview('summit_sanctuary_cut', cut_near_half(sanct, 'z'))
        write_preview('summit_east', hull(crop(b, 88 + PAD, E - 6, 6 + PADN, 119 + PAD, E + 22, 108 + PADN)))
        write_preview('summit_west', hull(crop(b, 0 + PAD, Wl - 6, 0 + PADN, 30 + PAD, Wl + 26, 108 + PADN)))
        write_preview('summit_garden', hull(crop(b, 30 + PAD, 14, 66 + PADN, 90 + PAD, 70, 132 + PADN)))
        write_preview('summit_leaf', hull(crop(b, 34 + PAD, F - 3, 62 + PADN, 86 + PAD, F + 10, 92 + PADN)))
        write_preview('summit_core', hull(crop(b, 30 + PAD, S - 4, 14 + PADN, 90 + PAD, S + 60, 72 + PADN)))


if __name__ == '__main__':
    main()
