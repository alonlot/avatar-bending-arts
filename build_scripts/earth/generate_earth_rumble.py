"""Earth Rumble arena -- the rare underground tournament cavern (earth spec 4, "Earth Rumble
Arena"), with its Gaoling-style marketplace on the surface above.

    python build_scripts/earth/generate_earth_rumble.py

Writes src/main/resources/data/avatarbending/structures/earth/earth_rumble.nbt (one rigid
jigsaw start piece, 50 x 47 x 50) and review sections under build/earth_review/.

Canon carried into blocks (wiki *Earth Rumble*, *Gaoling*):
  * an enormous cavern hollowed out of deepslate and tuff, reached by a stair shaft from a
    Gaoling-style marketplace above -- ornately decorated shopfronts, an estate on the outskirts;
  * a raised rectangular ring of polished andesite and smooth stone, encircled by a recessed pit
    two blocks down;
  * concentric tiers of stone brick stairs and slabs cut back into the cavern wall, the innermost
    row deliberately built cracked and broken (the front rows are regularly destroyed by rocks
    flying out of the ring);
  * verdant froglights hung from the ceiling on chains (the closest vanilla read for glowing
    green crystals), glow lichen and amethyst clusters massed around them;
  * a back passage large enough for a badgermole -- how the ring gets cleared between bouts.

ENTIRELY INTERIOR: review only with cut renders and the sections this script writes.
Local y=GROUND is the marketplace ground layer; the structure JSON sets start_height -GROUND.
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from earth_nbt import (REVIEW, air, chain, chest, emblem, fill, fill_tex, lantern, noise, put,
                       section, slab, stair, tex, write_structure)
from ek_parts import RANKS, house, lantern_post, street

N = 50                 # footprint 50 x 50
C = 25                 # cavern centre
FLOOR = 3              # cavern floor block y (walk level FLOOR+1)
CEIL = 20              # highest air y of the cavern dome at its centre
GROUND = 36            # marketplace ground block y
TOP = GROUND + 10
RING = 7               # ring half-width: x/z C-7..C+7 (15 x 15)
PIT = 10               # pit outer half-width (a 3-wide pit band round the ring)
LOOT = 'avatarbending:chests/earth_rumble_adept'

CAVE = [('minecraft:deepslate', 4), ('minecraft:tuff', 3), ('minecraft:cobbled_deepslate', 1)]
FLOOR_MIX = [('minecraft:tuff', 3), ('minecraft:deepslate', 2), ('minecraft:gravel', 1)]
SEAT = 'minecraft:stone_brick_stairs'
SEAT_BROKEN = [('minecraft:cracked_stone_bricks', 3), ('minecraft:cobblestone', 2),
               ('minecraft:stone_brick_slab', 2), ('minecraft:air', 2)]


def norm(dx, dz):
    """Superellipse (p=4): a rounded-rectangle cavern that follows the rectangular seating."""
    return (dx ** 4 + dz ** 4) ** 0.25


def cavern(b):
    fill_tex(b, 0, 0, 0, N - 1, CEIL + 3, N - 1, CAVE, salt=1)
    for x in range(N):
        for z in range(N):
            r = norm(x - C, z - C)
            if r <= 23.0:
                put(b, (x, FLOOR, z), tex(FLOOR_MIX, x, FLOOR, z, 2))
                dome = CEIL - int(4 * (r / 23.0) ** 2)
                air(b, x, FLOOR + 1, z, x, dome, z)


def ring_and_pit(b):
    for x in range(C - PIT, C + PIT + 1):
        for z in range(C - PIT, C + PIT + 1):
            cheb = max(abs(x - C), abs(z - C))
            if cheb <= RING:
                fill(b, x, 1, z, x, FLOOR, z, 'minecraft:polished_andesite')
                top = 'minecraft:smooth_stone' if (x + z) % 2 == 0 else 'minecraft:polished_andesite'
                put(b, (x, FLOOR + 1, z), top)                                  # raised ring
                if cheb == RING:
                    put(b, (x, FLOOR + 1, z), 'minecraft:polished_andesite')
            else:                                                               # recessed pit
                put(b, (x, FLOOR - 2, z), tex(FLOOR_MIX, x, FLOOR - 2, z, 3))
                air(b, x, FLOOR - 1, z, x, FLOOR, z)
                if noise(x, 0, z, 4) < 0.12:
                    put(b, (x, FLOOR - 1, z), tex(SEAT_BROKEN[:2], x, FLOOR - 1, z, 5))  # debris


def seating(b):
    """Four tiers, rectangular, facing the ring on all four sides. Tier 0 is broken."""
    for x in range(N):
        for z in range(N):
            dx, dz = x - C, z - C
            cheb = max(abs(dx), abs(dz))
            if norm(dx, dz) > 23.0:
                continue
            for tier in range(4):
                seat_d, back_d = 12 + 2 * tier, 13 + 2 * tier
                y = FLOOR + 1 + tier
                if cheb not in (seat_d, back_d):
                    continue
                fill(b, x, FLOOR + 1, z, x, y - 1, z, 'minecraft:stone_bricks')
                if abs(dx) >= abs(dz):
                    outward = 'east' if dx > 0 else 'west'
                else:
                    outward = 'south' if dz > 0 else 'north'
                if cheb == seat_d:
                    stair(b, (x, y, z), SEAT, outward)          # the back of the seat is outward
                else:
                    slab(b, (x, y, z), 'minecraft:stone_brick_slab', 'top')
                if tier == 0 and noise(x, y, z, 6) < 0.45:
                    block = tex(SEAT_BROKEN, x, y, z, 7)
                    if block == 'minecraft:stone_brick_slab':
                        slab(b, (x, y, z), block, 'bottom')
                    else:
                        put(b, (x, y, z), block)
            # solid rock behind the top tier, cut back into the cavern wall
            if cheb > 19:
                fill(b, x, FLOOR + 1, z, x, FLOOR + 4, z, tex(CAVE, x, 0, z, 8))


def lights(b):
    """Verdant froglights on chains from the dome, glow lichen and amethyst massed around them."""
    spots = [(C, C), (C - 9, C - 9), (C + 9, C - 9), (C - 9, C + 9), (C + 9, C + 9),
             (C, C - 15), (C, C + 15), (C - 15, C), (C + 15, C)]
    for i, (x, z) in enumerate(spots):
        r = norm(x - C, z - C)
        dome = CEIL - int(4 * (r / 23.0) ** 2)
        drop = 3 + (i * 5) % 4                                  # varied heights, not fence posts
        chain(b, x, dome - drop + 1, dome, z)
        put(b, (x, dome - drop, z), 'minecraft:verdant_froglight', {'axis': 'y'})
        for (ox, oz) in ((1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (-1, -1), (2, 0), (0, -2)):
            cx, cz = x + ox, z + oz
            cr = norm(cx - C, cz - C)
            cdome = CEIL - int(4 * (cr / 23.0) ** 2)
            if noise(cx, cdome, cz, 9) < 0.55:
                put(b, (cx, cdome, cz), 'minecraft:glow_lichen',
                    {'up': 'true', 'down': 'false', 'north': 'false', 'south': 'false',
                     'east': 'false', 'west': 'false', 'waterlogged': 'false'})
            elif noise(cx, cdome, cz, 10) < 0.5:
                put(b, (cx, cdome, cz), 'minecraft:amethyst_cluster',
                    {'facing': 'down', 'waterlogged': 'false'})
    # amethyst clusters on the rock behind the top tier
    for x in range(N):
        for z in range(N):
            if 20 <= max(abs(x - C), abs(z - C)) <= 21 and norm(x - C, z - C) <= 23.0 \
                    and noise(x, 5, z, 11) < 0.12:
                put(b, (x, FLOOR + 5, z), 'minecraft:amethyst_cluster',
                    {'facing': 'up', 'waterlogged': 'false'})


def badgermole_passage(b):
    """A 5 wide x 5 tall tunnel from the south wall of the cavern out to the template edge."""
    for z in range(C + 18, N):
        air(b, C - 2, FLOOR + 1, z, C + 2, FLOOR + 5, z)
        fill_tex(b, C - 2, FLOOR, z, C + 2, FLOOR, z, FLOOR_MIX, salt=12)
        for x in (C - 2, C + 2):
            if noise(x, FLOOR + 5, z, 13) < 0.5:
                put(b, (x, FLOOR + 5, z), tex(CAVE, x, FLOOR + 5, z, 14))   # rough edges


def announcer_booth(b):
    """The host's booth at the top of the north tiers, with the Adept scroll chest."""
    x0, z0 = C - 3, C - 21
    fill(b, x0, FLOOR + 4, z0, x0 + 6, FLOOR + 4, z0 + 2, 'minecraft:polished_andesite')
    air(b, x0, FLOOR + 5, z0, x0 + 6, FLOOR + 8, z0 + 2)
    for x in range(x0, x0 + 7):
        put(b, (x, FLOOR + 5, z0 + 2), 'minecraft:stone_brick_wall')
    emblem(b, C, FLOOR + 9, z0 - 1, 'x', 3, 'minecraft:chiseled_stone_bricks', 'minecraft:gold_block')
    chest(b, (x0 + 1, FLOOR + 5, z0), 'south', LOOT)
    lantern(b, (x0 + 5, FLOOR + 5, z0))


SHAFT = (1, 1)          # outer 7x7 of the stair shaft: x 1..7, z 1..7 (north-west corner)


def _shaft_ring():
    """The 16 cells round the shaft's 3x3 core, walked clockwise, and each step's heading."""
    x0, z0 = SHAFT
    ring = ([(x0 + 1 + i, z0 + 1) for i in range(4)] + [(x0 + 5, z0 + 1 + i) for i in range(4)]
            + [(x0 + 5 - i, z0 + 5) for i in range(4)] + [(x0 + 1, z0 + 5 - i) for i in range(4)])
    heading = ['east'] * 4 + ['south'] * 4 + ['west'] * 4 + ['north'] * 4
    return ring, heading


def stair_shaft(b):
    """A 7x7 shaft from the cavern's back concourse (walk level FLOOR+5, behind the top tier) up
    to the marketplace: a spiral stair round a solid 3x3 core lit with froglights, entered from
    the cavern through a short tunnel on the shaft's east side."""
    x0, z0 = SHAFT
    base = FLOOR + 4                                   # shaft floor block = concourse floor
    fill(b, x0, base, z0, x0 + 6, GROUND, z0 + 6, 'minecraft:stone_bricks')
    air(b, x0 + 1, base + 1, z0 + 1, x0 + 5, GROUND + 3, z0 + 5)
    fill(b, x0 + 2, base + 1, z0 + 2, x0 + 4, GROUND - 1, z0 + 4, 'minecraft:stone_bricks')
    for y in range(base + 3, GROUND - 1, 6):
        put(b, (x0 + 3, y, z0 + 2), 'minecraft:verdant_froglight', {'axis': 'y'})
        put(b, (x0 + 3, y, z0 + 4), 'minecraft:verdant_froglight', {'axis': 'y'})
    ring, heading = _shaft_ring()
    k, y = 5, base + 1
    while y <= GROUND:
        (x, z) = ring[k % 16]
        stair(b, (x, y, z), 'minecraft:stone_brick_stairs', heading[k % 16])
        y += 1
        k += 1
    # the tunnel from the east wall of the shaft to the cavern concourse
    air(b, x0 + 6, base + 1, z0 + 1, x0 + 12, base + 3, z0 + 2)
    fill(b, x0 + 6, base, z0 + 1, x0 + 12, base, z0 + 2, 'minecraft:stone_bricks')


def shaft_mouth(b):
    """Open the plaza above the last two steps for headroom, and rail the opening. Runs after
    marketplace(), whose plaza layer would otherwise seal the shaft."""
    x0, z0 = SHAFT
    ring, heading = _shaft_ring()
    k_last = 5 + (GROUND - (FLOOR + 5))
    (x, z) = ring[k_last % 16]
    stair(b, (x, GROUND, z), 'minecraft:stone_brick_stairs', heading[k_last % 16])
    for kk in (k_last - 2, k_last - 1):
        hx, hz = ring[kk % 16]
        put(b, (hx, GROUND, hz), 'minecraft:air')
        for (nx, nz) in ((hx + 1, hz), (hx - 1, hz), (hx, hz + 1), (hx, hz - 1)):
            if (nx, nz) not in [ring[(k_last - 2) % 16], ring[(k_last - 1) % 16], (x, z)]:
                put(b, (nx, GROUND + 1, nz), 'minecraft:stone_brick_wall')


def marketplace(b):
    """Gaoling-style marketplace: flagstone plaza, ornate shopfronts (upper-rank bamboo roofs,
    gold ridges), stalls, a pavilion over the shaft, and a walled estate on the outskirts."""
    g = GROUND
    fill_tex(b, 0, g, 0, N - 1, g, N - 1, RANKS['upper']['street'] + [('minecraft:stone_bricks', 1)], salt=20)
    air(b, 0, g + 1, 0, N - 1, TOP, N - 1)
    fill(b, 0, g, 24, N - 1, g, 26, 'minecraft:chiseled_stone_bricks')        # a bordered avenue
    # pavilion over the shaft: posts, a bamboo hip cap, open sides
    for (x, z) in ((0, 0), (8, 0), (0, 8), (8, 8)):
        fill(b, x, g + 1, z, x, g + 4, z, 'minecraft:stripped_spruce_log', {'axis': 'y'})
    for x in range(0, 9):
        for z in range(0, 9):
            if x in (0, 8) or z in (0, 8):
                slab(b, (x, g + 5, z), 'minecraft:bamboo_slab', 'bottom')
            else:
                put(b, (x, g + 5, z), 'minecraft:bamboo_planks')
    put(b, (4, g + 6, 4), 'minecraft:gold_block')
    lantern(b, (4, g + 4, 4), hanging=True)
    # ornate shopfronts along the north and south edges
    for i, x0 in enumerate((12, 21, 30, 39)):
        house(b, x0, 1, 7, 7, 'upper', 'south', salt=21 + i, y0=g)
        air(b, x0 + 2, g + 1, 7, x0 + 4, g + 2, 7)                            # open counter
        for x in range(x0 - 1, x0 + 8):
            slab(b, (x, g + 4, 8), 'minecraft:bamboo_slab', 'top')             # awning
        put(b, (x0 + 1, g + 1, 5), 'minecraft:barrel', {'facing': 'up', 'open': 'false'})
    for i, x0 in enumerate((12, 21)):
        house(b, x0, 32, 7, 7, 'middle', 'north', salt=31 + i, y0=g)
    chest(b, (13, g + 1, 2), 'south', LOOT)
    # market stalls down the avenue
    for x in (14, 24, 34):
        for (sx, sz) in ((x, 20), (x + 3, 20), (x, 22), (x + 3, 22)):
            fill(b, sx, g + 1, sz, sx, g + 2, sz, 'minecraft:spruce_fence')
        for sx in range(x, x + 4):
            for sz in range(20, 23):
                put(b, (sx, g + 3, sz), 'minecraft:green_wool' if (sx + sz) % 2 else 'minecraft:yellow_wool')
        put(b, (x + 1, g + 1, 21), 'minecraft:barrel', {'facing': 'up', 'open': 'false'})
        put(b, (x + 2, g + 1, 21), 'minecraft:composter', {'level': '0'})
    # the estate on the outskirts: a walled compound with one grand upper-rank house
    ex0, ez0, ex1, ez1 = 33, 31, 49, 49
    for x in range(ex0, ex1 + 1):
        for z in range(ez0, ez1 + 1):
            if x in (ex0, ex1) or z in (ez0, ez1):
                fill(b, x, g + 1, z, x, g + 3, z, 'minecraft:polished_andesite')
    air(b, ex0, g + 1, 38, ex0, g + 3, 40)
    house(b, 37, 35, 9, 9, 'upper', 'west', salt=40, y0=g)
    for (x, z) in ((4, 12), (4, 30), (44, 12)):
        lantern_post(b, x, g, z)


def main():
    b = {}
    cavern(b)
    ring_and_pit(b)
    seating(b)
    lights(b)
    badgermole_passage(b)
    announcer_booth(b)
    stair_shaft(b)
    marketplace(b)
    shaft_mouth(b)
    problems = write_structure('earth_rumble', b)
    write_structure('earth_rumble_cavern', section(b, None, 0, 0, 0, N - 1, CEIL + 3, N - 1),
                    out_dir=REVIEW, check_gates=False)
    write_structure('earth_rumble_shaft', section(b, None, 0, 0, 0, 10, TOP, 10),
                    out_dir=REVIEW, check_gates=False)
    raise SystemExit(1 if problems else 0)


if __name__ == '__main__':
    main()
