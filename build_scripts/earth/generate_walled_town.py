"""Walled Town -- the common Earth Kingdom settlement (earth spec 4, "Walled Town").

    python build_scripts/earth/generate_walled_town.py

Writes src/main/resources/data/avatarbending/structures/earth/walled_town.nbt (the jigsaw start
piece, 80 x 22 x 80) and earth/town_farm.nbt (one agrarian-belt strip, a terrain_matching jigsaw
child), plus review sections under build/earth_review/ for the sealed parts.

Canon carried into blocks:
  * a stone curtain wall, 16 blocks high (spec deviation "wall height": Ba Sing Se's 600 ft is
    unbuildable; the town wall ships at 16);
  * an EARTHBENT main gate -- a solid slab of avatarbending:earthbent_gate, no door block, no
    hinges (Ba Sing Se's gates are opened by earthbending) -- and a side postern with a real door
    for non-benders;
  * sentry quarters built INTO the wall (the Outer Wall's guard-tower complexes);
  * rank-coded districts: lower (dirt streets, black/brown/moss roofs), middle (stone-brick
    streets, oxidized-copper green roofs), upper (flagstone, bamboo 'yellow' roofs, gold ridge);
  * the Earth Kingdom emblem on the gatehouse, the militia hall and the granary;
  * a Master Yu-style academy: a ROOFLESS stone courtyard with an entrance in front and rocks of
    various sizes set out for practice, with the awakening stone (P-20) at its centre;
  * an agrarian belt of tilled farmland, no houses (Ba Sing Se's Agrarian Zone), attached as
    optional jigsaw children so it only appears where the jigsaw finds room.

Local y=0 is the ground layer (streets); the structure JSON projects it onto WORLD_SURFACE_WG.
Coordinates: x east, z south; the main gate is in the NORTH wall (z=0..4).
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from earth_nbt import (REVIEW, air, bed, chest, door, emblem, fill, fill_tex, jigsaw, lantern,
                       noise, put, section, slab, stair, tex, write_structure)
from ek_parts import RANKS, gable_roof, house, lantern_post, street

SIZE = 80
WALL_T = 5            # curtain wall thickness (outer face, 3 of quarters, inner face)
WALL_H = 16           # earth spec 4 deviation: 16 blocks
GATE_X0, GATE_X1 = 37, 41   # 5 wide
GATE_H = 6                  # 6 tall, 2 thick -> 60 gate blocks (<= FLOOD_CAP 96)
LOOT = 'avatarbending:chests/earth_town_novice'
GATE = 'avatarbending:earthbent_gate'

WALL = [('minecraft:stone_bricks', 6), ('minecraft:cracked_stone_bricks', 2),
        ('minecraft:mossy_stone_bricks', 1)]
GRASS = [('minecraft:grass_block', 6), ('minecraft:coarse_dirt', 1)]

# Conical straw hats on pegs (earth spec 4). The hat item is Plan 3D's (EarthItems); this plan
# ships no placeholder. 3D places an armor stand wearing its hat at each of these positions
# (structure-local, standing on the ground layer) -- see "Cross-plan requests".
HAT_PEGS = [(32, 1, 23), (32, 1, 31), (12, 1, 51), (22, 1, 51)]


def ground(b):
    fill_tex(b, 0, 0, 0, SIZE - 1, 0, SIZE - 1, GRASS, salt=1)
    air(b, WALL_T, 1, WALL_T, SIZE - 1 - WALL_T, 3, SIZE - 1 - WALL_T)  # clear grass/flowers


def curtain_wall(b):
    s = SIZE - 1
    for x in range(SIZE):
        for z in range(SIZE):
            if min(x, z, s - x, s - z) < WALL_T:
                fill_tex(b, x, 1, z, x, WALL_H, z, WALL, salt=2)
                put(b, (x, 0, z), 'minecraft:stone_bricks')
    # merlons on the outer edge, every other block
    for i in range(0, SIZE, 2):
        for (x, z) in ((i, 0), (i, s), (0, i), (s, i)):
            put(b, (x, WALL_H + 1, z), tex(WALL, x, WALL_H + 1, z, 3))
    # corner towers, 7x7, four blocks proud of the wall walk
    for (tx, tz) in ((0, 0), (s - 6, 0), (0, s - 6), (s - 6, s - 6)):
        fill_tex(b, tx, WALL_H + 1, tz, tx + 6, WALL_H + 4, tz + 6, WALL, salt=4)
        air(b, tx + 1, WALL_H + 1, tz + 1, tx + 5, WALL_H + 4, tz + 5)
        for i in range(0, 7, 2):
            for (x, z) in ((tx + i, tz), (tx + i, tz + 6), (tx, tz + i), (tx + 6, tz + i)):
                put(b, (x, WALL_H + 5, z), tex(WALL, x, WALL_H + 5, z, 5))
        lantern(b, (tx + 3, WALL_H + 1, tz + 3))
    # a stair run up the inner face of the south wall to the wall walk
    for k in range(WALL_H):
        x, y, z = 10 + k, 1 + k, s - WALL_T
        stair(b, (x, y, z), 'minecraft:stone_brick_stairs', 'east')
        fill(b, x, 1, z, x, y - 1, z, 'minecraft:stone_bricks')
        air(b, x, y + 1, z, x, y + 3, z)


def gatehouse(b):
    """North wall: towers either side, the earthbent gate slab in the middle of the wall's
    thickness, the emblem above it on the outer face."""
    fill_tex(b, GATE_X0 - 5, WALL_H + 1, 0, GATE_X1 + 5, WALL_H + 4, WALL_T - 1, WALL, salt=6)
    air(b, GATE_X0 - 4, WALL_H + 1, 1, GATE_X1 + 4, WALL_H + 3, WALL_T - 2)
    # the passage: open to the outside at z=0..1, the gate at z=2..3, open inside at z=4
    air(b, GATE_X0, 1, 0, GATE_X1, GATE_H, WALL_T - 1)
    fill(b, GATE_X0, 1, 2, GATE_X1, GATE_H, 3, GATE, {'open': 'false'})
    fill(b, GATE_X0, 0, 0, GATE_X1, 0, WALL_T - 1, 'minecraft:polished_andesite')
    # Earth Kingdom emblem, 7x7, over the gate on the outer face
    emblem(b, (GATE_X0 + GATE_X1) // 2, GATE_H + 5, 0, 'x', 3,
           'minecraft:chiseled_stone_bricks', 'minecraft:polished_deepslate')
    for x in (GATE_X0 - 2, GATE_X1 + 2):
        lantern(b, (x, GATE_H + 1, WALL_T), hanging=False)
        put(b, (x, GATE_H, WALL_T), 'minecraft:stone_bricks')


def postern(b):
    """Side postern in the east wall for non-benders: a one-wide passage with a real door."""
    s = SIZE - 1
    z = 60
    air(b, s - WALL_T + 1, 1, z, s, 2, z)
    door(b, s - 2, 1, z, 'west')
    fill(b, s - WALL_T + 1, 0, z, s, 0, z, 'minecraft:stone_bricks')


def sentry_quarters(b):
    """Rooms inside the north wall's thickness, either side of the gatehouse. Sealed from the
    outside except a one-block arrow slit: review with cut renders only."""
    for x0 in (7, 16, 25, 47, 56, 65):
        air(b, x0, 1, 1, x0 + 5, 3, 3)
        put(b, (x0 + 3, 2, 0), 'minecraft:air')                     # arrow slit
        door(b, x0 + 2, 1, WALL_T - 1, 'north')                     # door out onto the street
        bed(b, x0, 1, 1, 'east', 'green')
        put(b, (x0 + 5, 1, 1), 'minecraft:barrel', {'facing': 'up', 'open': 'false'})
        put(b, (x0 + 5, 1, 3), 'minecraft:crafting_table')
        lantern(b, (x0 + 3, 3, 2), hanging=True)


def streets(b):
    s = SIZE - 1
    # main north-south street from the gate: flagstone past the upper quarter, stone brick south
    street(b, GATE_X0, WALL_T, GATE_X1, 39, 'upper', salt=10)
    fill(b, GATE_X0 - 1, 0, WALL_T, GATE_X0 - 1, 0, 39, 'minecraft:chiseled_stone_bricks')
    fill(b, GATE_X1 + 1, 0, WALL_T, GATE_X1 + 1, 0, 39, 'minecraft:chiseled_stone_bricks')
    street(b, GATE_X0, 40, GATE_X1, s - WALL_T, 'middle', salt=11)
    # cross street
    street(b, WALL_T, 40, s - WALL_T, 42, 'middle', salt=12)
    # the lower district's muddy lanes (south-west)
    street(b, WALL_T, 52, 35, 55, 'lower', salt=13)
    street(b, 13, 43, 15, s - WALL_T, 'lower', salt=14)
    street(b, 23, 43, 24, s - WALL_T, 'lower', salt=15)
    # postern lane
    street(b, 61, 60, s - WALL_T, 60, 'middle', salt=16)
    for (x, z) in ((GATE_X0 - 2, 17), (GATE_X1 + 2, 17), (GATE_X0 - 2, 30), (GATE_X1 + 2, 30),
                   (GATE_X0 - 2, 50), (GATE_X1 + 2, 50), (GATE_X0 - 2, 66), (GATE_X1 + 2, 66)):
        lantern_post(b, x, 0, z)


def lower_district(b):
    for i, (x0, z0) in enumerate(((6, 45), (16, 45), (26, 45), (6, 57), (16, 57), (26, 57))):
        house(b, x0, z0, 6, 5, 'lower', 'north' if z0 == 57 else 'south', salt=20 + i)
    chest(b, (17, 1, 58), 'south', LOOT)


def middle_district(b):
    for i, (x0, z0) in enumerate(((45, 45), (54, 45), (45, 57), (54, 57))):
        house(b, x0, z0, 7, 6, 'middle', 'west' if x0 == 45 else 'east', salt=30 + i, floors=2)
    chest(b, (50, 1, 49), 'west', LOOT)
    granary(b, 64, 45)


def granary(b, x0, z0):
    """Granary: a tall middle-rank store with the emblem on its street face."""
    house(b, x0, z0, 9, 12, 'middle', 'north', salt=40, floors=2, furnish=False)
    for x in range(x0 + 1, x0 + 8):
        for z in range(z0 + 1, z0 + 11):
            if noise(x, 1, z, 41) < 0.35:
                put(b, (x, 1, z), 'minecraft:hay_block', {'axis': 'y'})
    lantern(b, (x0 + 4, 7, z0 + 6), hanging=True)
    emblem(b, x0, 5, z0 + 6, 'z', 3, 'minecraft:chiseled_stone_bricks', 'minecraft:polished_deepslate')


def upper_compound(b):
    """A full walled compound (spec table, Upper): polished andesite enclosure, bamboo roofs,
    gold ridge caps on the main hall."""
    x0, z0, x1, z1 = 45, 7, 73, 36
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if x in (x0, x1) or z in (z0, z1):
                fill(b, x, 1, z, x, 3, z, 'minecraft:polished_andesite')
                put(b, (x, 4, z), 'minecraft:polished_andesite_slab', {'type': 'bottom', 'waterlogged': 'false'})
    fill(b, x0 + 1, 0, z0 + 1, x1 - 1, 0, z1 - 1, 'minecraft:polished_andesite')
    fill(b, x0 + 1, 0, z0 + 1, x1 - 1, 0, z0 + 1, 'minecraft:chiseled_stone_bricks')
    air(b, x0, 1, 20, x0, 3, 22)                       # compound gate onto the main street
    house(b, 50, 12, 13, 9, 'upper', 'south', salt=50)  # main hall, odd depth -> gold ridge
    house(b, 64, 24, 7, 7, 'upper', 'west', salt=51)
    # a moss garden with a still pond
    fill(b, 50, 0, 26, 58, 0, 32, 'minecraft:moss_block')
    fill(b, 52, 0, 28, 56, 0, 30, 'minecraft:water')
    for (x, z) in ((50, 26), (58, 26), (50, 32), (58, 32)):
        put(b, (x, 1, z), 'minecraft:azalea')
    chest(b, (51, 1, 13), 'south', LOOT)


def militia_hall(b):
    x0, z0 = 24, 6
    house(b, x0, z0, 12, 9, 'middle', 'south', salt=60, floors=2)
    # the emblem on the street (east) face, inside the two-storey wall
    emblem(b, x0 + 11, 5, z0 + 4, 'z', 3, 'minecraft:chiseled_stone_bricks',
           'minecraft:polished_deepslate')


def academy(b):
    """Master Yu's-style academy: roofless stone courtyard, entrance in front (east, onto the
    main street), rocks of various sizes set out for practice, the awakening stone at the
    centre, a Novice scroll chest by the entrance."""
    x0, z0, x1, z1 = 6, 18, 30, 36
    fill_tex(b, x0, 0, z0, x1, 0, z1, [('minecraft:stone', 3), ('minecraft:andesite', 2),
                                       ('minecraft:gravel', 1)], salt=70)
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if x in (x0, x1) or z in (z0, z1):
                fill_tex(b, x, 1, z, x, 4, z, WALL, salt=71)
    air(b, x1, 1, 25, x1, 3, 29)                         # the entrance, in front
    for z in (24, 30):
        fill(b, x1, 1, z, x1, 5, z, 'minecraft:chiseled_stone_bricks')
        lantern(b, (x1, 6, z))
    cx, cz = (x0 + x1) // 2, (z0 + z1) // 2
    put(b, (cx, 0, cz), 'avatarbending:earth_awakening_stone')
    # practice rocks: one-block, two-block and three-block lumps (bendable stone, tag
    # avatarbending:bendable) set out in rows, jittered so they do not read as fence posts
    rocks = [(9, 21, 1), (12, 22, 2), (16, 21, 1), (20, 22, 3), (25, 21, 1),
             (9, 32, 2), (13, 33, 1), (21, 32, 1), (25, 32, 2), (10, 27, 1)]
    for (x, z, r) in rocks:
        for dx in range(r):
            for dz in range(r):
                h = 1 + (1 if r == 3 and dx == 1 and dz == 1 else 0)
                for y in range(1, h + 1):
                    put(b, (x + dx, y, z + dz), tex([('minecraft:stone', 3), ('minecraft:andesite', 2),
                                                     ('minecraft:cobblestone', 1)], x + dx, y, z + dz, 72))
    chest(b, (x1 - 1, 1, z0 + 1), 'west', LOOT)


def farm_jigsaws(b):
    """Agrarian belt connectors on the west, south and east walls (not the gate side). The
    connector sits in the wall foundation at y=0 and becomes stone bricks once placed."""
    s = SIZE - 1
    for (pos, orient) in (((0, 0, 40), 'west_up'), ((40, 0, s), 'south_up'), ((s, 0, 30), 'east_up')):
        jigsaw(b, pos, orient, 'avatarbending:town_wall', 'avatarbending:town_farm_back',
               'avatarbending:earth_town_farm', 'minecraft:stone_bricks')


def town_farm():
    """One agrarian-belt strip: 25 wide x 12 deep, rows of crops and water channels. Its
    connector faces back toward the town wall at local z=0."""
    b = {}
    crops = ['minecraft:wheat', 'minecraft:carrots', 'minecraft:potatoes']
    for x in range(25):
        put(b, (x, 0, 0), 'minecraft:dirt_path')
        for z in range(1, 12):
            if z in (4, 8):
                put(b, (x, 0, z), 'minecraft:water')
            else:
                put(b, (x, 0, z), 'minecraft:farmland', {'moisture': '7'})
                put(b, (x, 1, z), crops[(z // 4) % 3], {'age': str(4 + int(noise(x, 1, z, 80) * 4))})
    put(b, (0, 1, 0), 'minecraft:composter', {'level': '3'})
    put(b, (24, 1, 0), 'minecraft:hay_block', {'axis': 'x'})
    jigsaw(b, (12, 0, 0), 'north_up', 'avatarbending:town_farm_back', 'minecraft:empty',
           'minecraft:empty', 'minecraft:dirt_path')
    return b


def main():
    b = {}
    ground(b)
    streets(b)
    lower_district(b)
    middle_district(b)
    upper_compound(b)
    militia_hall(b)
    academy(b)
    curtain_wall(b)
    gatehouse(b)
    postern(b)
    sentry_quarters(b)
    farm_jigsaws(b)
    problems = write_structure('walled_town', b)
    problems += write_structure('town_farm', town_farm())
    # review sections: the sealed sentry quarters + gate (north wall), and the academy
    write_structure('walled_town_north_wall', section(b, None, 0, 0, 0, 79, 22, 3),
                    out_dir=REVIEW, check_gates=False)
    write_structure('walled_town_academy', section(b, None, 4, 0, 16, 32, 8, 38),
                    out_dir=REVIEW, check_gates=False)
    raise SystemExit(1 if problems else 0)


if __name__ == '__main__':
    main()
