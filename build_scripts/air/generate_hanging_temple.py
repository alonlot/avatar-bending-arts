"""The Hanging Temple (air spec section 5; the Western Air Temple, rare variant).

"Built on the underside of a cliff, so every building hangs upside down and the spires point
down. It is invisible to anyone passing above." The template carries its own cliff (ruling
R-HANGING): a rock wall with a great overhanging shelf, a meadow on top (the Meditation Circle
with its five finger columns), and three tiers of halls slung beneath the shelf, their green,
plain spires pointing at the canyon floor far below.

Layout (x = east, z = south / out from the cliff, y = up; GROUND = 6 is the canyon floor):

    shelf top   y96   meadow, Meditation Circle (five rock fingers, insignia at each tip)
    tier A      y80   Great Library, anointing hall (master seat, presiding master), Pai Sho hall
    tier B      y64   Zephyr Yard (+ racetrack loop), echo chamber, airball court
    tier C      y50   the landing gallery; the Mushroom Bridge to the basalt mushroom rock
    in the rock       Hall of Statues (15-tall Air Nun statues on 5-block daises), the sanctuary
                      (Avatar helix, master-only door), air ducts out to the east face
    cliff face        steps cut into the face connect the tiers

Ruling R-AW-ONEPIECE also applies here: one template, not the plan's two in a list_pool_element.
Deviation (labelled): the drop from the lowest hall to the canyon floor is ~45 blocks, not three
thousand feet; the flying-bison obstacle course is omitted (R-BISON).

    python build_scripts/air/generate_hanging_temple.py [--previews]
"""
import argparse
import json
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from air_nbt import (ROCK, PATH, BEAM, FLOOR_WOOD, COLUMN, COLUMN_CAP, GREEN_SPIRE, BASALT, ROOT,
                     noise, tex, put, fill, fill_tex, stair, slab, chest, disc, cylinder_shell,
                     clear_cylinder, helix, painting, crop, cut_near_half, write, write_preview,
                     hull, write_tiles, assert_reachable, reachable)
from generate_summit_temple import (MASONRY, AIR, column, hip_roof, avatar_statue,
                                    insignia_mosaic, ROBES)

W, D, H = 100, 80, 104
GROUND = 6
TOP = 96                      # the meadow on the shelf
LOOT = 'avatarbending:chests/hanging_temple_adept'
TA, TB, TC = 80, 64, 50       # tier floors
FACE = {(1, 0): 'east', (-1, 0): 'west', (0, 1): 'south', (0, -1): 'north'}
GREEN_TRIM = 'minecraft:green_glazed_terracotta'
SPIRE_G = 'minecraft:green_terracotta'          # spec 5: green and plain


def face_z(x, y):
    """z of the cliff face at (x, y): ~21, weathered in and out."""
    return 20 + int(noise(x // 2, y // 3, 7, 201) * 3.5)


def shelf_edge(x):
    """How far south the overhang reaches at x: a prow, rounded at the ends."""
    t = (x - 50) / 42.0
    return int(round(72 - 14 * t * t + 2 * noise(x // 3, 1, 1, 203)))


def shelf_under(x, z):
    """The underside of the shelf: ~86, rough, thinning towards the lip."""
    lip = max(0, z - (shelf_edge(x) - 8))
    return 85 + int(noise(x, 0, z, 202) * 3) + lip


def x_cap(x):
    """The cliff slopes down at the template's east and west ends (no box walls)."""
    edge = min(x, W - 1 - x)
    return GROUND + 4 + 12.0 * edge


# ---- rock ------------------------------------------------------------------------------------

def rock_cliff(b):
    """The cliff mass behind the face, the shelf, and the canyon floor."""
    for x in range(W):
        for z in range(D):
            put(b, (x, GROUND - 1, z), tex(ROCK, x, 0, z, 210))
            n = noise(x // 3, 1, z // 3, 211)
            put(b, (x, GROUND, z), 'minecraft:gravel' if n < 0.18 else tex(ROCK, x, 1, z, 212))
            if noise(x, 1, z, 212) > 0.97:
                put(b, (x, GROUND + 1, z), 'minecraft:fern')
            for y in range(0, GROUND - 1):
                if x in (0, W - 1) or z in (0, D - 1):
                    put(b, (x, y, z), tex(ROCK, x, y, z, 213))
    for x in range(W):
        cap = x_cap(x)
        for y in range(GROUND, TOP + 1):
            if y > cap:
                break
            fz = face_z(x, y)
            back = TOP - 2.6 * max(0, 12 - 0)          # the ridge behind: slopes to the north
            for z in range(0, fz + 1):
                ridge = ridge_y(z)
                if y > ridge:
                    continue
                skin = z >= fz - 4 or z <= 2 or y >= ridge - 3 or x <= 2 or x >= W - 3 \
                    or y <= GROUND + 2
                if skin:
                    put(b, (x, y, z), tex(ROCK, x, y, z, 214))
            if y >= ridge_top(x) - 1 and y <= cap:
                pass
    # the meadow on the ridge and the shelf
    for x in range(W):
        cap = x_cap(x)
        for z in range(0, D):
            se = shelf_edge(x)
            if z > face_z(x, TOP) and z > se:
                continue
            if z <= face_z(x, TOP):
                top = min(int(ridge_y(z)), int(cap))
            else:
                top = min(TOP - max(0, z - (se - 3)), int(cap))
                if top < shelf_under(x, z) + 2:
                    continue
                for y in range(shelf_under(x, z), top):
                    put(b, (x, y, z), tex(ROCK, x, y, z, 215))
                    if y == shelf_under(x, z) and noise(x, y, z, 216) < 0.12:
                        for k in range(1, 3 + int(noise(x, 2, z, 217) * 4)):   # drips
                            put(b, (x, y - k, z), 'minecraft:pointed_dripstone' if False else
                                tex(ROCK, x, y - k, z, 218))
            if top < GROUND + 2:
                continue
            for y in range(top - 3, top):
                b.setdefault((x, y, z), (tex(ROCK, x, y, z, 219), None, None))
            put(b, (x, top, z), 'minecraft:grass_block', {'snowy': 'false'})
            n = noise(x, top, z, 220)
            if n < 0.10:
                put(b, (x, top + 1, z), 'minecraft:short_grass' if False else 'minecraft:grass')
            elif n < 0.13:
                put(b, (x, top + 1, z), 'minecraft:cornflower')
            elif n < 0.15:
                put(b, (x, top + 1, z), 'minecraft:oxeye_daisy')


def ridge_y(z):
    """The meadow behind the face: level to z = 3, then a short fall to the template's back edge
    (the rooms carved into the rock reach z = 2; they must stay under the ridge)."""
    return TOP - 4.0 * max(0, 3 - z)


def ridge_top(x):
    return TOP


def carve(b, x0, y0, z0, x1, y1, z1):
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for y in range(min(y0, y1), max(y0, y1) + 1):
            for z in range(min(z0, z1), max(z0, z1) + 1):
                b[(x, y, z)] = AIR


def solid_rock(b, x0, y0, z0, x1, y1, z1, salt=230):
    """Make a block of rock solid (around rooms carved into the cliff)."""
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for y in range(min(y0, y1), max(y0, y1) + 1):
            for z in range(min(z0, z1), max(z0, z1) + 1):
                if (x, y, z) not in b and y < min(ridge_y(z), x_cap(x)):   # never above the ridge
                    b[(x, y, z)] = (tex(ROCK, x, y, z, salt), None, None)


# ---- inverted architecture ----------------------------------------------------------------

def down_spire(b, cx, cz, top, height, r0):
    """A green, plain spire hanging point-down (spec 5: the other temples' spires are green and
    plain; the Hanging Temple's point down)."""
    cylinder_shell(b, cx, cz, top, top, r0 - 0.5, GREEN_TRIM)
    for i in range(height):
        t = i / float(height)
        r = (r0 + 0.2) * (1.0 - t) ** 1.25
        disc(b, cx, top - 1 - i, cz, max(r, 0.45), SPIRE_G, salt=233)
    put(b, (cx, top - 1 - height, cz), 'minecraft:lightning_rod',
        {'facing': 'down', 'powered': 'false', 'waterlogged': 'false'})


def inverted_roof(b, x0, z0, x1, z1, y, overhang=3):
    """A pagoda roof flipped upside down under a hall's floor (spec 5: every building hangs upside
    down): tiers step IN going down, each tier a dark-timber eave ring (upside-down stairs) over a
    green course, so from below the roof reads as stacked eaves, not a tray. Returns the y below
    the last course."""
    ex0, ez0, ex1, ez1 = x0 - overhang, z0 - overhang, x1 + overhang, z1 + overhang
    level = 0
    while ex1 - ex0 >= 4 and ez1 - ez0 >= 4 and level < 6:
        yy = y - level
        eave = level % 2 == 0
        for x in range(ex0, ex1 + 1):
            for z in range(ez0, ez1 + 1):
                ring = x in (ex0, ex1) or z in (ez0, ez1)
                if ring and eave:
                    if z == ez0:
                        stair(b, (x, yy, z), 'minecraft:dark_oak_stairs', 'south', half='top')
                    elif z == ez1:
                        stair(b, (x, yy, z), 'minecraft:dark_oak_stairs', 'north', half='top')
                    elif x == ex0:
                        stair(b, (x, yy, z), 'minecraft:dark_oak_stairs', 'east', half='top')
                    else:
                        stair(b, (x, yy, z), 'minecraft:dark_oak_stairs', 'west', half='top')
                elif ring:
                    put(b, (x, yy, z), SPIRE_G)
                else:
                    b.setdefault((x, yy, z), (SPIRE_G, None, None))
        if not eave:                                      # each tier steps in after its green course
            ex0 += 2
            ez0 += 2
            ex1 -= 2
            ez1 -= 2
        level += 1
    return y - level


def hanging_hall(b, x0, z0, x1, z1, floor, height=6, spire=14, windows=True, anchor=True):
    """An upside-down hall: walkable floor at `floor`, pale walls with orange pilasters, a
    timber band; under the floor an inverted roof and a green spire pointing down; above, timber
    hangers to the shelf. Returns nothing; the caller opens doors."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            put(b, (x, floor, z), tex(FLOOR_WOOD, x, floor, z, 240))
            edge = x in (x0, x1) or z in (z0, z1)
            for y in range(floor + 1, floor + height + 1):
                if not edge:
                    b[(x, y, z)] = AIR
                elif (x in (x0, x1) and (z - z0) % 4 == 0) or (z in (z0, z1) and (x - x0) % 4 == 0):
                    b[(x, y, z)] = (COLUMN if y < floor + height else COLUMN_CAP, None, None)
                else:
                    b[(x, y, z)] = (tex(MASONRY, x, y, z, 241), None, None)
            b[(x, floor + height + 1, z)] = (BEAM, {'axis': 'x'}, None) if edge else \
                ('minecraft:dark_oak_planks', None, None)
    if windows:
        for x in range(x0 + 2, x1 - 1, 4):
            for z in (z0, z1):
                for y in (floor + 3, floor + 4):
                    b[(x, y, z)] = AIR
        for z in range(z0 + 2, z1 - 1, 4):
            for x in (x0, x1):
                for y in (floor + 3, floor + 4):
                    b[(x, y, z)] = AIR
    below = inverted_roof(b, x0, z0, x1, z1, floor - 1)
    down_spire(b, (x0 + x1) // 2, (z0 + z1) // 2, below, spire, min(x1 - x0, z1 - z0) / 2.0 - 0.5)
    if anchor:                                            # timber hangers up into the shelf
        for (x, z) in ((x0, z0), (x1, z0), (x0, z1), (x1, z1)):
            y = floor + height + 2
            while y < H and (x, y, z) not in b:
                put(b, (x, y, z), BEAM, {'axis': 'y'})
                y += 1


def opening(b, cells, floor, tall=3):
    for (x, z) in cells:
        for y in range(floor + 1, floor + 1 + tall):
            b[(x, y, z)] = AIR


def walkway(b, x0, z0, x1, z1, y, rails=True):
    """Plank walkway with fence rails along its long sides."""
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for z in range(min(z0, z1), max(z0, z1) + 1):
            put(b, (x, y, z), 'minecraft:spruce_planks')
            for a in (1, 2, 3):
                b[(x, y + a, z)] = AIR
    if rails:
        along_x = abs(x1 - x0) >= abs(z1 - z0)
        if along_x:
            for x in range(min(x0, x1), max(x0, x1) + 1):
                for z in (min(z0, z1) - 1, max(z0, z1) + 1):
                    put(b, (x, y, z), 'minecraft:spruce_planks')
                    put(b, (x, y + 1, z), 'minecraft:spruce_fence',
                        {'east': 'true', 'west': 'true', 'north': 'false', 'south': 'false', 'waterlogged': 'false'})
        else:
            for z in range(min(z0, z1), max(z0, z1) + 1):
                for x in (min(x0, x1) - 1, max(x0, x1) + 1):
                    put(b, (x, y, z), 'minecraft:spruce_planks')
                    put(b, (x, y + 1, z), 'minecraft:spruce_fence',
                        {'north': 'true', 'south': 'true', 'east': 'false', 'west': 'false', 'waterlogged': 'false'})


def chains_up(b, x, y0, z):
    y = y0
    while y < H and (x, y, z) not in b:
        put(b, (x, y, z), 'minecraft:chain', {'axis': 'y', 'waterlogged': 'false'})
        y += 1


# ---- tier A: library, anointing hall, Pai Sho hall -------------------------------------------

def great_library(b, ents):
    """Spec 5: 'centuries of Air Nomad teachings, some texts predating paper, carved into clay or
    inked on bamboo' -- clay tablets (terracotta), bamboo scrolls, bookshelves; Adept loot. Its
    door answers to any airbender (R-DOORS: the bridge/duct routes reach it from inside)."""
    x0, z0, x1, z1, f = 12, 25, 34, 43, TA
    hanging_hall(b, x0, z0, x1, z1, f, height=7, spire=18)
    for z in range(z0 + 2, z1 - 1, 3):                    # stacks: shelves, clay, bamboo
        for x in range(x0 + 3, x0 + 9):
            for y in range(f + 1, f + 4):
                kind = (x + z) % 3
                put(b, (x, y, z), 'minecraft:bookshelf' if kind == 0 else
                    ('minecraft:terracotta' if kind == 1 else 'minecraft:bamboo_block'),
                    {'axis': 'x'} if kind == 2 else None)
        for x in range(x1 - 8, x1 - 2):
            for y in range(f + 1, f + 4):
                kind = (x + z + 1) % 3
                put(b, (x, y, z), 'minecraft:bookshelf' if kind == 0 else
                    ('minecraft:terracotta' if kind == 1 else 'minecraft:bamboo_block'),
                    {'axis': 'x'} if kind == 2 else None)
    for z in range(z0 + 1, z1):                           # the central reading aisle
        put(b, ((x0 + x1) // 2, f + 1, z), 'minecraft:orange_carpet')
    for z in (z0 + 5, z1 - 5):
        put(b, ((x0 + x1) // 2 - 1, f + 1, z), 'minecraft:lectern', {'facing': 'east', 'has_book': 'false', 'powered': 'false'})
    chest(b, (x0 + 1, f + 1, z0 + 1), 'south', LOOT)
    chest(b, (x1 - 1, f + 1, z1 - 1), 'north', LOOT)
    chest(b, (x1 - 1, f + 1, z0 + 1), 'south', LOOT)
    for z in range(z0 + 3, z1, 6):
        put(b, ((x0 + x1) // 2, f + 6, z), 'minecraft:lantern', {'hanging': 'true', 'waterlogged': 'false'})
    ents.append(painting(x1 - 1, f + 4, z0 + 9, 'west', 'avatarbending:flying_bison'))
    ents.append(painting(x0 + 1, f + 4, z0 + 13, 'east', 'avatarbending:flying_bison'))
    # door from the cliff tunnel (north face), an airbending door with bellows
    xd = (x0 + x1) // 2
    for x in (xd - 1, xd, xd + 1):
        for y in range(f + 1, f + 4):
            put(b, (x, y, z0), 'avatarbending:air_door', {'facing': 'north', 'open': 'false'})
    put(b, (xd, f + 4, z0), 'avatarbending:air_door_lock', {'facing': 'north', 'master_only': 'false'})
    for x in (xd - 3, xd + 3):
        for y in (f + 1, f + 2):
            put(b, (x, y, z0), 'avatarbending:air_door_bellows', {'facing': 'north'})
    opening(b, [(x1, (z0 + z1) // 2), (x1, (z0 + z1) // 2 + 1)], f)   # east, to the anointing hall


def anointing_hall(b, ents):
    """Spec 4 stage 3: a hall hung with Air Nomad banners and filled with burning incense, wind
    chimes for the bent smoke to ring; the presiding master's dais and the master seat
    (R-SEATSITE: the Hanging Temple is the master trial site)."""
    x0, z0, x1, z1, f = 40, 25, 60, 43, TA
    hanging_hall(b, x0, z0, x1, z1, f, height=8, spire=22)
    zc = (z0 + z1) // 2
    for x in range(x0 + 1, x1 - 3):                       # the aisle
        put(b, (x, f + 1, zc), 'minecraft:yellow_carpet')
        put(b, (x, f + 1, zc + 1), 'minecraft:orange_carpet')
    fill(b, x1 - 4, f + 1, zc - 3, x1 - 1, f + 1, zc + 4, 'minecraft:smooth_stone')   # the dais
    put(b, (x1 - 2, f + 2, zc + 1), 'avatarbending:presiding_master', {'facing': 'west'})
    put(b, (x1 - 2, f + 2, zc - 2), 'avatarbending:master_seat', {'facing': 'west'})
    for x in (x0 + 3, x0 + 8, x0 + 13):
        put(b, (x, f + 1, z0 + 1), 'avatarbending:air_nomad_banner', {'facing': 'south'})
        put(b, (x, f + 1, z1 - 1), 'avatarbending:air_nomad_banner', {'facing': 'north'})
    for (x, z) in ((x0 + 3, zc - 4), (x0 + 3, zc + 5), (x0 + 10, zc - 4), (x0 + 10, zc + 5),
                   (x1 - 6, zc - 4), (x1 - 6, zc + 5)):
        put(b, (x, f + 1, z), 'avatarbending:incense_burner', {'lit': 'true'})
    for x in (x0 + 5, x0 + 10, x0 + 15):
        put(b, (x, f + 7, zc), 'avatarbending:wind_chimes')
    opening(b, [(x0, zc), (x0, zc + 1)], f)               # from the library
    opening(b, [(x1, zc), (x1, zc + 1)], f)               # to the Pai Sho hall
    ents.append(painting(x0 + 9, f + 5, z0 + 1, 'south', 'avatarbending:flying_bison'))
    walkway(b, 35, zc, 39, zc + 1, f, rails=True)


def pai_sho_hall(b):
    """Spec 5: 'giant Pai Sho table' -- a round board inlaid in the floor: red and white gardens
    split by the centre lines, a gold centre."""
    x0, z0, x1, z1, f = 66, 25, 86, 43, TA
    hanging_hall(b, x0, z0, x1, z1, f, height=6, spire=16)
    cx, cz = (x0 + x1) // 2, (z0 + z1) // 2
    for x in range(cx - 7, cx + 8):
        for z in range(cz - 7, cz + 8):
            if math.hypot(x - cx, z - cz) > 7.5:
                continue
            dx, dz = x - cx, z - cz
            if dx == 0 and dz == 0:
                name = 'minecraft:gold_block'
            elif dx == 0 or dz == 0:
                name = 'minecraft:black_wool'
            else:
                name = 'minecraft:red_wool' if dx * dz > 0 else 'minecraft:white_wool'
            put(b, (x, f, z), name)
    opening(b, [(x0, cz), (x0, cz + 1)], f)
    walkway(b, 61, cz, 65, cz + 1, f, rails=True)
    opening(b, [(cx, z1), (cx + 1, z1)], f)               # south: the stair down to tier B


# ---- tier B: Zephyr Yard, racetrack, echo chamber, airball court -----------------------------

def zephyr_yard(b):
    """Spec 5: 'a courtyard of airbending training contraptions under the cliffside, exposed to
    the currents ... a constant droning low hum' -- training and Spiritual-awareness recovery."""
    x0, z0, x1, z1, f = 30, 46, 52, 60, TB
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            put(b, (x, f, z), 'minecraft:spruce_planks')
            for a in range(1, 6):
                b[(x, f + a, z)] = AIR
    inverted_roof(b, x0, z0, x1, z1, f - 1, overhang=1)
    for (x, z) in ((x0, z0), (x1, z0), (x0, z1), (x1, z1)):
        chains_up(b, x, f + 1, z)
    for x in range(x0 + 3, x1 - 1, 4):                    # vanes on posts: the humming contraptions
        for z in range(z0 + 3, z1 - 1, 5):
            fill(b, x, f + 1, z, x, f + 2, z, 'minecraft:spruce_fence')
            put(b, (x, f + 3, z), 'minecraft:spruce_trapdoor',
                {'facing': 'north', 'half': 'top', 'open': 'true', 'powered': 'false', 'waterlogged': 'false'})
    for (x, z) in ((x0 + 6, z0 + 8), (x0 + 14, z0 + 8), (x0 + 10, z1 - 2)):
        put(b, (x, f + 2, z), 'avatarbending:air_ambience', {'ambience': 'zephyr_hum'})
    for x in (x0 + 4, x0 + 7, x0 + 10, x0 + 13):
        put(b, (x, f + 1, z0 + 1), 'avatarbending:meditation_mat', {'zephyr': 'true'})
    down_spire(b, (x0 + x1) // 2, (z0 + z1) // 2, f - 3, 16, 6.0)


def racetrack(b):
    """R-TIER9: the Western temple's racetrack, a two-wide loop one block above the Zephyr Yard.
    Start and finish on the west side; three gates passed in order."""
    y = TB + 2
    x0, z0, x1, z1 = 26, 42, 56, 64
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if x <= x0 + 1 or x >= x1 - 1 or z <= z0 + 1 or z >= z1 - 1:
                put(b, (x, y, z), 'minecraft:spruce_planks')
                for a in (1, 2, 3):
                    b[(x, y + a, z)] = AIR
    for (x, z) in [(x0, zz) for zz in range(z0, z1 + 1, 6)] + [(x1, zz) for zz in range(z0, z1 + 1, 6)]:
        chains_up(b, x, y + 1, z)
    put(b, (x0 + 1, y + 1, z0 + 9), 'avatarbending:trial_mat', {'kind': 'racetrack', 'role': 'start'})
    put(b, (x0 + 1, y + 1, z0 + 14), 'avatarbending:trial_mat', {'kind': 'racetrack', 'role': 'finish'})
    for i, (x, z) in enumerate(((x0 + 1, z0 + 1), (x1 - 1, z0 + 1), (x1 - 1, z1 - 1))):
        put(b, (x, y + 1, z), 'avatarbending:trial_checkpoint', {'marker': 'track_gate', 'index': str(i)})
    for k in range(2):                                    # two steps down into the yard
        stair(b, (x0 + 2 + k, y - 1 - k, z0 + 11), 'minecraft:spruce_stairs', 'west')


def echo_chamber(b, cx=40, cz=11, R=5):
    """Spec 5: 'an all-day echo chamber' -- a tall bare round shaft carved into the rock beside
    the Hall of Statues, its pale walls ringed with orange piers."""
    f = TB
    top = f + 20
    solid_rock(b, cx - R - 2, f - 2, cz - R - 2, cx + R + 2, top + 2, cz + R + 2, salt=260)
    disc(b, cx, f, cz, R, PATH, salt=261)
    cylinder_shell(b, cx, cz, f + 1, top, R, MASONRY, salt=262)
    clear_cylinder(b, cx, cz, f + 1, top - 1, R)
    disc(b, cx, top, cz, R, 'minecraft:dark_oak_planks')
    for k in range(6):
        a = k * math.pi / 3
        x, z = cx + round(R * math.cos(a)), cz + round(R * math.sin(a))
        for y in range(f + 1, top):
            put(b, (x, y, z), COLUMN)
    put(b, (cx, top - 1, cz), 'minecraft:lantern', {'hanging': 'true', 'waterlogged': 'false'})
    carve(b, cx + R, f + 1, cz, 51, f + 3, cz + 1)          # the tunnel into the Hall of Statues
    for x in range(cx + R, 52):
        for z in (cz, cz + 1):
            put(b, (x, f, z), 'minecraft:stone_bricks')


def airball_court(b):
    """Spec 8 at the Hanging Temple (the Eastern-Western airball rivalry). Goal at the east end
    facing west: the ball's home is goal + 10 west + 2 up (AirballGoalBlock.homeOf)."""
    x0, z0, x1, z1, f = 60, 46, 84, 60, TB
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            put(b, (x, f, z), 'minecraft:dark_oak_planks')
            for a in range(1, 9):
                b[(x, f + a, z)] = AIR
    inverted_roof(b, x0, z0, x1, z1, f - 1, overhang=1)
    down_spire(b, (x0 + x1) // 2, (z0 + z1) // 2, f - 3, 14, 5.5)
    goal = (x1, f + 5, (z0 + z1) // 2)
    home = (goal[0] - 10, goal[1] + 2, goal[2])
    poles = 0
    for x in range(x0 + 1, x1):
        for z in range(z0 + 1, z1):
            if abs(x - home[0]) <= 1 and abs(z - home[2]) <= 1:
                continue
            if abs(x - goal[0]) <= 2 and abs(z - goal[2]) <= 2:
                continue
            if noise(x, 0, z, 271) < 0.32:
                hgt = 5 + int(noise(x, 1, z, 272) * 3)
                fill(b, x, f + 1, z, x, f + hgt, z, 'minecraft:stripped_spruce_log', {'axis': 'y'})
                poles += 1
    fill(b, goal[0], f + 1, goal[2], goal[0], goal[1] - 1, goal[2], 'minecraft:stripped_dark_oak_log', {'axis': 'y'})
    put(b, goal, 'avatarbending:airball_goal', {'facing': 'west'})
    for (x, z) in ((x0, z0), (x1, z0), (x0, z1), (x1, z1)):
        chains_up(b, x, f + 1, z)
    for x in range(x0, x1 + 1):                            # rails
        for z in (z0 - 1, z1 + 1):
            put(b, (x, f, z), 'minecraft:dark_oak_planks')
            put(b, (x, f + 1, z), 'minecraft:spruce_fence',
                {'east': 'true', 'west': 'true', 'north': 'false', 'south': 'false', 'waterlogged': 'false'})
    walkway(b, 57, 52, 59, 53, f, rails=True)              # from the racetrack side
    return poles, home


# ---- tier C and the cliff ---------------------------------------------------------------------

def landing_gallery(b):
    """Tier C: a long gallery hung on the cliff face, where the Mushroom Bridge arrives and the
    cliff steps begin. Dormitory cells open off it into the rock."""
    x0, x1, z0, z1, f = 30, 88, 22, 28, TC
    hanging_hall(b, x0, z0, x1, z1, f, height=5, spire=12, windows=True, anchor=False)
    for x in range(x0 + 4, x1 - 2, 6):                     # cells cut into the rock behind
        carve(b, x - 1, f + 1, z0 - 4, x + 1, f + 3, z0)
        put(b, (x - 1, f + 1, z0 - 3), 'minecraft:white_carpet')
        put(b, (x, f + 1, z0 - 3), 'minecraft:white_carpet')
        put(b, (x + 1, f + 1, z0 - 4), 'minecraft:lantern', {'hanging': 'false', 'waterlogged': 'false'})
        for xx in (x - 1, x, x + 1):
            put(b, (xx, f, z0 - 4), 'minecraft:spruce_planks')
            for zz in range(z0 - 4, z0):
                put(b, (xx, f, zz), 'minecraft:spruce_planks')
    opening(b, [(x1, 25), (x1, 26)], f)                    # east: to the Mushroom Bridge
    for x in range(x0 + 3, x1 - 2, 8):
        put(b, (x, f + 5, z1 - 1), 'avatarbending:wind_chimes')


def mushroom_rock_and_bridge(b):
    """Spec 5: 'Mushroom Bridge -- a later makeshift bridge near a grey basalt rock with a dome on
    top that looks like a mushroom from a distance. One person wide. This is the canon
    non-airbender entrance.' A path spirals up the basalt stalk from the canyon floor; a one-wide
    plank bridge crosses from the cap to the landing gallery."""
    cx, cz = 92, 52
    for y in range(GROUND, TC - 6):                        # the stalk: slender, slightly waisted
        t = (y - GROUND) / float(TC - 6 - GROUND)
        r = 2.6 + 1.4 * (1 - t) ** 2 + 0.5 * noise(0, y // 4, 0, 281)
        disc(b, cx, y, cz, r, BASALT, salt=282)
    for k, r in enumerate((4.5, 7.5, 8.0, 7.5, 6.5, 5.0, 3.0)):   # the dome cap
        disc(b, cx, TC - 6 + k, cz, r, [('minecraft:smooth_basalt', 3), ('minecraft:tuff', 1)], salt=283)
    # the path up the stalk: basalt steps hugging it, one step per cell, a full turn per 16 rise
    ring = []
    for i in range(400):
        a = 2 * math.pi * i / 40.0
        cell = (cx + int(round(4.6 * math.cos(a))), cz + int(round(4.6 * math.sin(a))))
        if not ring or ring[-1] != cell:
            ring.append(cell)
    y = GROUND + 1
    for (x, z) in ring:
        if y > TC:
            break
        put(b, (x, y - 1, z), 'minecraft:polished_basalt', {'axis': 'y'})
        slab(b, (x, y, z), 'minecraft:polished_blackstone_slab', 'bottom')
        for a in (1, 2, 3):
            b[(x, y + a, z)] = AIR
        y += 1
    # landing on the cap's west side, bridge west to the gallery (one wide)
    yb = TC
    for x in range(86, 93):
        put(b, (x, yb, 26), 'minecraft:spruce_planks')
        for a in (1, 2, 3):
            b[(x, yb + a, 26)] = AIR
    for z in range(26, cz - 5):
        put(b, (86, yb, z), 'minecraft:spruce_planks')
        for a in (1, 2, 3):
            b[(86, yb + a, z)] = AIR
    for z in range(cz - 6, cz - 2):
        put(b, (86, yb, z), 'minecraft:spruce_planks')
    for x in range(86, cx - 2):
        put(b, (x, yb, cz - 3), 'minecraft:spruce_planks')
    for (x, z) in ((86, 30), (86, 36), (86, 42)):          # rope posts
        put(b, (x - 1, yb + 1, z), 'minecraft:spruce_fence',
            {'north': 'false', 'south': 'false', 'east': 'false', 'west': 'false', 'waterlogged': 'false'})
    # stair from the canyon floor: where the spiral meets the ground
    return (cx + 5, GROUND + 1, cz)


def cliff_steps(b):
    """Spec 5: 'steps cut into the cliff face connect the tiers' -- flights carved into the face,
    tier C -> tier B -> tier A, each switchback in its own notch."""
    def flight(x_start, z, y_from, y_to, step_x):
        x = x_start
        y = y_from
        while y < y_to:
            x += step_x
            y += 1
            stair(b, (x, y, z), 'minecraft:stone_brick_stairs', 'east' if step_x > 0 else 'west')
            for zz in (z, z + 1):
                if zz != z:
                    stair(b, (x, y, zz), 'minecraft:stone_brick_stairs', 'east' if step_x > 0 else 'west')
                for a in (1, 2, 3):
                    b[(x, y + a, zz)] = AIR
                for fy in range(y - 4, y):
                    b.setdefault((x, fy, zz), (tex(ROCK, x, fy, zz, 290), None, None))
            for fy in range(y + 4, y + 6):
                b.setdefault((x, fy, z - 1), (tex(ROCK, x, fy, z - 1, 291), None, None))
        return x
    # tier C gallery west end (x 30, z 22..28, y TC) -> up to tier B (y TB) going west
    walkway(b, 26, 24, 29, 25, TC, rails=False)
    xe = flight(26, 24, TC, TB, -1)                        # ends at x = 12
    walkway(b, 9, 24, xe, 25, TB, rails=False)
    walkway(b, xe - 2, 26, xe - 1, 44, TB, rails=True)    # out under the shelf
    walkway(b, xe - 2, 44, 27, 45, TB, rails=True)        # east to the racetrack's west side
    # tier B -> tier A: steps cut into the face, east from the statue gallery to the Pai Sho hall
    for x in range(64, 68):
        for z in range(21, 27):
            put(b, (x, TB, z), 'minecraft:stone_bricks')
            for a in (1, 2, 3):
                b[(x, TB + a, z)] = AIR
    x2 = flight(67, 21, TB, TA, 1)                         # ends at x = 83
    for x in range(x2, x2 + 2):
        for z in range(21, 25):
            put(b, (x, TA, z), 'minecraft:stone_bricks')
            for a in (1, 2, 3):
                b[(x, TA + a, z)] = AIR
    opening(b, [(x2, 25), (x2 + 1, 25)], TA)             # into the Pai Sho hall's north wall
    return xe, x2


def hall_of_statues(b, ents):
    """Spec 5: 'stone statues of Air Nuns (and some monks and Air Nomad Avatars), each about 15
    blocks tall on a 5-block dais, near the cliffside tunnels' -- a hall carved into the rock with
    a gallery open to the face at tier B."""
    x0, x1, z0, z1, f = 52, 76, 4, 19, TB
    carve(b, x0, f + 1, z0, x1, f + 26, z1)
    solid_rock(b, x0 - 2, f - 2, z0 - 2, x1 + 2, f + 28, z1 + 1)
    carve(b, x0, f + 1, z0, x1, f + 26, z1)
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            put(b, (x, f, z), tex(PATH, x, f, z, 300))
    for i, x in enumerate(range(x0 + 4, x1 - 2, 8)):       # three statues along the back wall
        z = z0 + 3
        fill(b, x - 2, f + 1, z - 2, x + 2, f + 5, z + 2, 'minecraft:stone_bricks')   # dais (5)
        fill(b, x - 2, f + 5, z - 2, x + 2, f + 5, z + 2, 'minecraft:chiseled_stone_bricks')
        nun_statue(b, x, f + 6, z)
    for x in range(x0 + 2, x1 - 1, 6):
        put(b, (x, f + 1, z1 - 1), 'minecraft:lantern', {'hanging': 'false', 'waterlogged': 'false'})
    # gallery opening to the face and a walkway out to tier B
    carve(b, 60, f + 1, z1, 66, f + 4, 26)
    for x in range(60, 67):
        for z in range(z1, 27):
            put(b, (x, f, z), 'minecraft:stone_bricks')
    walkway(b, 62, 27, 64, 41, f, rails=True)
    walkway(b, 57, 42, 64, 43, f, rails=False)              # west to the racetrack's NE corner
    ents.append(painting(x0, f + 8, z0 + 8, 'east', 'avatarbending:flying_bison'))


def nun_statue(b, x, y, z):
    """A 15-tall Air Nun statue facing south: robe flaring to the ground, hands together, a hood."""
    stone = [('minecraft:calcite', 3), ('minecraft:polished_diorite', 1)]   # pale against the grey rock
    for dy in range(0, 15):
        if dy < 6:
            r = 2                                          # robe skirt
        elif dy < 11:
            r = 1                                          # body
        elif dy < 14:
            r = 1                                          # head (3 tall)
        else:
            r = 0
        for dx in range(-r, r + 1):
            for dz in range(-r, r + 1):
                if r == 2 and abs(dx) == 2 and abs(dz) == 2:
                    continue
                put(b, (x + dx, y + dy, z + dz), tex(stone, x + dx, y + dy, z + dz, 310))
    for dx in (-2, 2):                                     # sleeves
        for dy in (7, 8):
            put(b, (x + dx, y + dy, z + 1), tex(stone, x, dy, z, 311))
    put(b, (x, y + 8, z + 2), 'minecraft:calcite')         # hands together
    put(b, (x, y + 12, z + 2), 'minecraft:smooth_stone')   # face
    put(b, (x, y + 10, z + 2), 'minecraft:stone_slab', {'type': 'top', 'waterlogged': 'false'})


def sanctuary(b):
    """Spec 5 'The sanctuary', present in both variants: a tall circular chamber carved into the
    rock, every past Avatar spiralling around the wall; master-only door; group meditation.
    Reached from the Great Library's cliff tunnel; the air ducts are the non-master route."""
    cx, cz, R = 22, 11, 7
    f, top = TA, TA + 14
    solid_rock(b, cx - R - 2, f - 2, cz - R - 2, cx + R + 2, top + 2, cz + R + 2, salt=320)
    disc(b, cx, f, cz, R, PATH, salt=321)
    insignia_mosaic(b, cx, f, cz, R - 1.5, ground='minecraft:polished_deepslate')
    put(b, (cx, f, cz), 'avatarbending:air_insignia')
    cylinder_shell(b, cx, cz, f + 1, top, R, MASONRY, salt=322)
    clear_cylinder(b, cx, cz, f + 1, top - 1, R)
    disc(b, cx, top, cz, R, 'minecraft:dark_oak_planks')
    for k in range(4):
        a = k * math.pi / 2 + math.pi / 4
        put(b, (cx + round(3 * math.cos(a)), f + 1, cz + round(3 * math.sin(a))),
            'avatarbending:meditation_mat', {'zephyr': 'false'})
    for i, (x, y, z, a) in enumerate(helix(cx, cz, R - 2, f + 2, top - 7, 12, 1.25, phase=math.pi / 2)):
        avatar_statue(b, x, y, z, a, ROBES[i % 4])
    # tunnel from the library door (x 23, z 25) north to the sanctuary door (z = cz + R)
    zd = cz + R
    carve(b, cx - 1, f + 1, zd + 1, cx + 1, f + 4, 24)
    for z in range(zd + 1, 25):
        for x in (cx - 1, cx, cx + 1):
            put(b, (x, f, z), tex(PATH, x, f, z, 323))
    for x in (cx - 1, cx, cx + 1):
        for y in range(f + 1, f + 4):
            put(b, (x, y, zd), 'avatarbending:air_door', {'facing': 'south', 'open': 'false'})
    put(b, (cx, f + 4, zd), 'avatarbending:air_door_lock', {'facing': 'south', 'master_only': 'true'})
    put(b, (cx, f + 3, zd + 3), 'minecraft:lantern', {'hanging': 'true', 'waterlogged': 'false'})
    return cx, cz, R


def air_ducts(b, sanct):
    """Spec 5: 'the sanctuary tunnels have poor airflow, so ducts were built to keep fresh air
    circulating ... They run to the cliffside and are a way in and out: a crawl-space route, and
    the non-obvious entrance.' A one-wide duct from the sanctuary's west wall to the cliff face,
    reached by rungs up the face from the tier-B walkway: the master-only door's alternative
    (R-DOORS)."""
    cx, cz, R = sanct
    y = TA + 1
    xm = 9

    def duct_cell(x, z):
        for yy in (y, y + 1):
            b[(x, yy, z)] = AIR
        put(b, (x, y - 1, z), 'minecraft:stone_bricks')
        put(b, (x, y + 2, z), 'minecraft:stone_bricks')

    for x in range(xm, cx - R + 1):                        # east-west leg into the sanctuary
        duct_cell(x, cz)
    for z in range(cz, 24):                                # north-south leg out to the face
        duct_cell(xm, z)
    for z in range(cz + 3, 24, 4):                         # vents: iron bars into the leg's side
        put(b, (xm + 1, y + 1, z), 'minecraft:iron_bars',
            {'north': 'true', 'south': 'true', 'east': 'false', 'west': 'false', 'waterlogged': 'false'})
    for yy in range(TB + 1, y + 2):                        # rungs up the face
        put(b, (xm, yy, 22), 'minecraft:stone_bricks')
        put(b, (xm, yy, 23), 'minecraft:ladder', {'facing': 'south', 'waterlogged': 'false'})
        put(b, (xm, yy, 24), 'minecraft:air') if yy > TB + 3 else None
    b[(xm, y, 22)] = AIR
    b[(xm, y + 1, 22)] = AIR
    b[(xm, y, 23)] = ('minecraft:ladder', {'facing': 'south', 'waterlogged': 'false'}, None)


def meditation_circle(b):
    """Spec 5: 'a stone slab floor laid level in a meadow at the cliff edge, with five rock
    columns like fingers and a thumb jutting up around it, unevenly spaced, each bearing the Air
    Nomad symbol at its tip'."""
    cx, cz = 50, 54
    y = TOP
    disc(b, cx, y, cz, 7.5, 'minecraft:smooth_stone')
    for x in range(cx - 8, cx + 9):
        for z in range(cz - 8, cz + 9):
            for a in (1, 2, 3):
                if math.hypot(x - cx, z - cz) <= 7.5:
                    b[(x, y + a, z)] = AIR
    for k, (ang, hgt) in enumerate(((200, 9), (235, 11), (265, 12), (300, 10), (345, 7))):
        a = math.radians(ang)
        x, z = cx + round(8.5 * math.cos(a)), cz + round(8.5 * math.sin(a))
        for dy in range(0, hgt):
            r = 1.4 if dy < hgt - 3 else 0.9
            disc(b, x, y + dy, z, r, ROCK, salt=330 + k)
        put(b, (x, y + hgt, z), 'avatarbending:air_insignia')


# ---- decoration: banners, chimes, prayer flags, lanterns ---------------------------------------
# Prayer flags (the one choice): a taut `minecraft:chain` line between two gate beams, with a
# coloured wool block hanging under every second link. Chain needs no support (its ends just touch
# the beams), wool is a quiet matt texture, and the cube reads as a pennant at this scale. Carpet
# needs a floor and banners are loud, so neither is used for the lines.
PLACED = {'banner': [], 'chime': [], 'lantern_up': [], 'lantern_down': [], 'flag': [], 'chain': []}
FLAG_COLOURS = ['orange', 'white', 'yellow', 'light_blue', 'white', 'red']
_NOT_SOLID = ('air', 'lantern', 'wind_chimes', 'banner', 'carpet', 'ladder', 'vine', 'grass', 'fern',
              'cornflower', 'daisy', 'chain', 'trapdoor', 'pane', 'torch', 'lightning_rod', 'bars',
              'air_ambience', 'candle', 'incense', 'meditation_mat', 'trial_')
LANTERN_UP = ('minecraft:lantern', {'hanging': 'true', 'waterlogged': 'false'})
LANTERN_DOWN = ('minecraft:lantern', {'hanging': 'false', 'waterlogged': 'false'})
NOFENCE = {'north': 'false', 'south': 'false', 'east': 'false', 'west': 'false', 'waterlogged': 'false'}


def _solid_face(v, face, allow_fence=False):
    """Does block v offer a solid `face` ('down' to hang from, 'up' to stand on)?"""
    if v is None:
        return False
    name, props = v[0], (v[1] or {})
    if any(k in name for k in _NOT_SOLID):
        return False
    if name.endswith('_fence'):
        return allow_fence
    if name.endswith('_stairs'):
        return props.get('half') == ('top' if face == 'down' else 'bottom')
    if name.endswith('_slab'):
        return props.get('type') in ('double', 'top' if face == 'down' else 'bottom')
    return True


def _empty(b, p):
    v = b.get(p)
    return v is None or v[0] == 'minecraft:air'


def _has_roof(b, x, y, z):
    return any(not _empty(b, (x, yy, z)) for yy in range(y + 1, H))


def _drop_below(b, x, z, ytop):
    """First free cell under the contiguous solid run that starts at (x, ytop, z), or None."""
    y = ytop
    if _empty(b, (x, y, z)):
        return None
    while not _empty(b, (x, y, z)):
        y -= 1
    return y


def _rim(x0, z0, x1, z1, o):
    ex0, ez0, ex1, ez1 = x0 - o, z0 - o, x1 + o, z1 + o
    return ([(x, ez1) for x in range(ex0, ex1 + 1)] + [(ex1, z) for z in range(ez1 - 1, ez0 - 1, -1)]
            + [(x, ez0) for x in range(ex1 - 1, ex0 - 1, -1)] + [(ex0, z) for z in range(ez0 + 1, ez1)])


def _eave_hang(b, hall, kinds, salt):
    """Hang chimes (C) and lanterns (L) from the rim of a hall's inverted roof, irregularly spaced."""
    x0, z0, x1, z1, floor, o = hall
    cells = _rim(x0, z0, x1, z1, o)
    step = len(cells) / float(len(kinds))
    for k, kind in enumerate(kinds):
        i = int((k + 0.5 + (noise(k, floor, salt, 401) - 0.5) * 0.7) * step) % len(cells)
        for j in range(8):                                # nudge along the rim until a slot is free
            x, z = cells[(i + j) % len(cells)]
            y = _drop_below(b, x, z, floor - 1)
            if y is not None and _empty(b, (x, y, z)) and _solid_face(b.get((x, y + 1, z)), 'down'):
                if kind == 'C':
                    put(b, (x, y, z), 'avatarbending:wind_chimes')
                    PLACED['chime'].append((x, y, z))
                else:
                    put(b, (x, y, z), *LANTERN_UP)
                    PLACED['lantern_up'].append((x, y, z))
                break


def _gate(b, axis, c, a0, a1, y, chime_at, lantern_end=None):
    """A timber gate over a walkway: fence posts at a0 and a1 (the rails), a stripped-log beam at
    y + 4 reaching one block past each post. axis = the beam's axis ('x': posts at x = a0, a1 on the
    line z = c; 'z': posts at z = a0, a1 on the line x = c). A chime hangs under the beam at
    `chime_at` (a coordinate along the beam) and a lantern under one overhanging end."""
    def cell(t, up):
        return (t, y + up, c) if axis == 'x' else (c, y + up, t)
    for t in (a0, a1):
        if _empty(b, cell(t, 1)):
            put(b, cell(t, 1), 'minecraft:spruce_fence', NOFENCE)
        for up in (2, 3):
            put(b, cell(t, up), 'minecraft:spruce_fence', NOFENCE)
    for t in range(a0 - 1, a1 + 2):
        put(b, cell(t, 4), BEAM, {'axis': axis})
    put(b, cell(chime_at, 3), 'avatarbending:wind_chimes')
    PLACED['chime'].append(cell(chime_at, 3))
    if lantern_end is not None:
        t = a0 - 1 if lantern_end == 0 else a1 + 1
        put(b, cell(t, 3), *LANTERN_UP)
        PLACED['lantern_up'].append(cell(t, 3))


def _flag_line(b, axis, c, t0, t1, y, k0):
    """A prayer-flag line: chain on y from t0 to t1 along `axis`, wool under every second link."""
    for t in range(t0, t1 + 1):
        p = (t, y, c) if axis == 'x' else (c, y, t)
        assert _empty(b, p), 'prayer line blocked at %s' % (p,)
        put(b, p, 'minecraft:chain', {'axis': axis, 'waterlogged': 'false'})
        PLACED['chain'].append(p)
        if (t - t0) % 2 == 1:
            q = (p[0], y - 1, p[2])
            if _empty(b, q):
                col = FLAG_COLOURS[(k0 + (t - t0) // 2) % len(FLAG_COLOURS)]
                put(b, q, 'minecraft:%s_wool' % col)
                PLACED['flag'].append(q)


def decorate(b):
    """Lived-in touches, deterministic. Everything sits under a roof or the shelf (nothing shows
    from straight above) and out of every doorway and walkway."""
    zc = (25 + 43) // 2
    _gate(b, 'z', 37, zc - 1, zc + 2, TA, zc, lantern_end=1)         # library -> anointing hall
    _gate(b, 'z', 63, zc - 1, zc + 2, TA, zc + 1, lantern_end=0)     # anointing -> Pai Sho hall
    for zg, ce in ((28, 0), (35, 1), (42, 0)):                       # tier B, out under the shelf
        _gate(b, 'x', zg, 9, 12, TB, 10 + ce, lantern_end=(zg // 7) % 2)
    _flag_line(b, 'z', 10, 29, 34, TB + 4, 0)
    _flag_line(b, 'z', 10, 36, 41, TB + 4, 3)
    _gate(b, 'x', 31, 61, 65, TB, 63, lantern_end=1)                 # statue hall -> tier B
    _gate(b, 'x', 39, 61, 65, TB, 62, lantern_end=0)
    _flag_line(b, 'z', 63, 32, 38, TB + 4, 1)
    for zg in (30, 42):                                              # the Mushroom Bridge
        for x in (85, 87):
            put(b, (x, TC, zg), 'minecraft:spruce_planks')
        _gate(b, 'x', zg, 85, 87, TC, 86, lantern_end=0 if zg == 30 else 1)
    _flag_line(b, 'z', 86, 31, 41, TC + 4, 4)
    # eaves: C = chime, L = lantern
    halls = [((12, 25, 34, 43, TA, 3), 'LCL', 1), ((40, 25, 60, 43, TA, 3), 'LCL', 2),
             ((66, 25, 86, 43, TA, 3), 'LLC', 3), ((30, 46, 52, 60, TB, 1), 'LCL', 4),
             ((60, 46, 84, 60, TB, 1), 'LCL', 5), ((30, 22, 88, 28, TC, 3), 'LCLCL', 6)]
    for hall, kinds, salt in halls:
        _eave_hang(b, hall, kinds, salt)
    # banners in the south-wall windows (a stacked pair fills the 2-high slot)
    for (x0, z0, x1, z1, f2), pick in (((12, 25, 34, 43, TA), 2), ((40, 25, 60, 43, TA), 2),
                                      ((66, 25, 86, 43, TA), 2), ((30, 22, 88, 28, TC), 3)):
        wins = list(range(x0 + 2, x1 - 1, 4))
        wins.sort(key=lambda x: noise(x, f2, z1, 410))
        for x in sorted(wins[:pick]):
            for y in (f2 + 3, f2 + 4):
                put(b, (x, y, z1), 'avatarbending:air_nomad_banner', {'facing': 'south'})
                PLACED['banner'].append((x, y, z1))
    # rails: banner pairs on a few posts, standing lanterns on others
    for (x, y, z), v in sorted(b.items()):
        if v[0] != 'minecraft:spruce_fence' or not _empty(b, (x, y + 1, z)) or not _empty(b, (x, y + 2, z)):
            continue
        if y not in (TA + 1, TB + 1, TC + 1) or not _has_roof(b, x, y, z):
            continue
        props = v[1] or {}
        r = noise(x, y, z, 420)

        def near(lst, d):
            return any(abs(x - q[0]) + abs(z - q[2]) < d and abs(y - q[1]) < 4 for q in lst)
        if r < 0.10 and not near(PLACED['banner'], 7) and not near(PLACED['lantern_down'], 2):
            face = 'east' if props.get('east') == 'true' else 'south'
            for dy in (1, 2):
                put(b, (x, y + dy, z), 'avatarbending:air_nomad_banner', {'facing': face})
                PLACED['banner'].append((x, y + dy, z))
        elif r < 0.30 and not near(PLACED['lantern_down'], 9) and not near(PLACED['banner'], 2):
            put(b, (x, y + 1, z), *LANTERN_DOWN)
            PLACED['lantern_down'].append((x, y + 1, z))


def check_decor(b):
    """Every chime and hanging lantern needs a solid block above; every standing lantern a solid
    block or a fence below; nothing may show from straight above."""
    for kind in ('chime', 'lantern_up'):
        for (x, y, z) in PLACED[kind]:
            assert b[(x, y, z)][0] in ('avatarbending:wind_chimes', 'minecraft:lantern'), (kind, x, y, z)
            assert _solid_face(b.get((x, y + 1, z)), 'down', allow_fence=(kind == 'lantern_up')), \
                '%s at %s has nothing solid above (%s)' % (kind, (x, y, z), b.get((x, y + 1, z)))
    for (x, y, z) in PLACED['lantern_down']:
        assert _solid_face(b.get((x, y - 1, z)), 'up', allow_fence=True), \
            'standing lantern at %s has no support (%s)' % ((x, y, z), b.get((x, y - 1, z)))
    for kind in ('chime', 'lantern_up', 'lantern_down', 'banner', 'flag', 'chain'):
        for p in PLACED[kind]:
            assert _has_roof(b, *p), '%s at %s is visible from above' % (kind, p)
    print('  decor:', ', '.join('%s %d' % (k, len(v)) for k, v in PLACED.items()))


# ---- assembly --------------------------------------------------------------------------------

def build():
    b, ents = {}, []
    rock_cliff(b)
    sanct = sanctuary(b)
    air_ducts(b, sanct)
    great_library(b, ents)
    anointing_hall(b, ents)
    pai_sho_hall(b)
    zephyr_yard(b)
    racetrack(b)
    echo_chamber(b)
    poles, home = airball_court(b)
    hall_of_statues(b, ents)
    landing_gallery(b)
    entry = mushroom_rock_and_bridge(b)
    cliff_steps(b)
    meditation_circle(b)
    decorate(b)
    assert poles >= 60, 'the court is a forest of poles (%d)' % poles
    b = {p: v for p, v in b.items() if 0 <= p[0] < W and 0 <= p[2] < D and 0 <= p[1] < H}
    return b, ents, entry, home, sanct


def checks(b, entry, sanct):
    """Walkability (doors open: the Java doors decide who passes) and invisibility from above."""
    cx, cz, R = sanct
    targets = [
        ('mushroom cap', (86, TC + 1, 30)),
        ('landing gallery', (60, TC + 1, 25)),
        ('zephyr yard', (33, TB + 1, 50)),
        ('airball court', (60, TB + 1, 50)),
        ('echo chamber', (40, TB + 1, 11)),
        ('hall of statues', (64, TB + 1, 15)),
        ('tier A face landing', (83, TA + 1, 22)),
        ('duct mouth', (9, TA + 1, 22)),
        ('anointing hall', (50, TA + 1, 34)),
        ('pai sho hall', (76, TA + 1, 30)),
        ('great library', (23, TA + 1, 34)),
        ('sanctuary', (cx, TA + 1, cz + 3)),
    ]
    check_decor(b)
    assert_reachable(b, entry, targets, doors_open=True, label='hanging_temple')
    natural = {'minecraft:stone', 'minecraft:andesite', 'minecraft:tuff', 'minecraft:cobblestone',
               'minecraft:gravel', 'minecraft:grass_block', 'minecraft:grass', 'minecraft:fern',
               'minecraft:cornflower', 'minecraft:oxeye_daisy', 'minecraft:smooth_basalt',
               'minecraft:basalt', 'minecraft:polished_basalt', 'minecraft:polished_blackstone_slab'}
    hidden = 0                       # built blocks below the meadow with open sky straight above
    for (x, y, z), v in b.items():
        if v[0] == 'minecraft:air' or v[0] in natural or y <= GROUND + 1 or y >= TOP - 1:
            continue
        if not any(b.get((x, yy, z), AIR)[0] != 'minecraft:air' for yy in range(y + 1, H)):
            hidden += 1
    print('  built blocks visible from straight above:', hidden)
    poke = [p for p, v in b.items() if p[2] <= 20 and p[1] > ridge_y(p[2]) + 1
            and v[0] not in natural | {'minecraft:air'}]
    assert not poke, 'rooms carved into the cliff must stay under the ridge: %s' % poke[:5]
    assert hidden == 0, 'spec 5: the Hanging Temple must be invisible from above'


def npc_spawns(home, sanct):
    cx, cz, R = sanct
    return {
        'monk_elder_anointing': [[56, TA + 2, 35]],
        'monk_librarian': [[23, TA + 1, 30], [23, TA + 1, 40]],
        'monk_pai_sho': [[72, TA + 1, 30], [80, TA + 1, 38]],
        'zephyr_yard_meditators': [[34, TB + 1, 48], [44, TB + 1, 56]],
        'airball_players': [[home[0], TB + 1, home[2] - 3], [home[0] - 6, TB + 1, home[2] + 3]],
        'echo_chamber_monk': [[40, TB + 1, 13]],
        'statue_hall_keeper': [[64, TB + 1, 15]],
        'gallery_monks': [[44, TC + 1, 25], [70, TC + 1, 25]],
        'bridge_watch': [[86, TC + 1, 32]],
        'sanctuary_guardian': [[cx, TA + 1, cz + 3]],
        'meditation_circle': [[50, TOP + 1, 54]],
    }


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--previews', action='store_true')
    ap.add_argument('--no-walk', action='store_true')
    args = ap.parse_args()
    b, ents, entry, home, sanct = build()
    if not args.no_walk:
        checks(b, entry, sanct)
    write('hanging_temple', b, ents)
    out = os.path.join(ROOT, 'src', 'main', 'resources', 'data', 'avatarbending', 'air_npc_spawns',
                       'hanging_temple.json')
    os.makedirs(os.path.dirname(out), exist_ok=True)
    with open(out, 'w', encoding='utf-8', newline='\n') as fh:
        json.dump({'template': 'avatarbending:air/hanging_temple', 'grade_y': GROUND,
                   'note': 'template-relative feet positions; see docs/superpowers/sdd/air-world/progress.md',
                   'spawns': npc_spawns(home, sanct)}, fh, indent=2)
        fh.write('\n')
    if args.previews:
        write_tiles('hanging_full', hull(b), 3, 2)
        write_tiles('hanging_cut', hull(cut_near_half(b, 'x')), 2, 2)
        nothing_above = {p: v for p, v in b.items() if p[1] < 90}
        write_tiles('hanging_under', hull(nothing_above), 3, 2)
        cx, cz, R = sanct
        write_preview('hanging_sanctuary_cut', cut_near_half(crop(b, cx - R - 1, TA - 1, cz - R - 1,
                                                                  cx + R + 1, TA + 16, cz + R + 1), 'z'))
        write_preview('hanging_tierA', hull(crop(b, 8, TA - 30, 20, 92, TA + 12, 50)))
        write_preview('hanging_decorA', crop(b, 8, TA - 20, 20, 92, TA + 10, 50))
        write_preview('hanging_decorBC', crop(b, 8, TC - 14, 20, 96, TB + 8, 62))
        write_preview('hanging_decorW', crop(b, 4, TB - 6, 18, 36, TB + 9, 50))
        write_preview('hanging_decorE', crop(b, 56, TC - 8, 18, 96, TB + 9, 56))
        write_preview('hanging_statues', cut_near_half(crop(b, 50, TB - 2, 2, 78, TB + 28, 22), 'z'))


if __name__ == '__main__':
    main()
