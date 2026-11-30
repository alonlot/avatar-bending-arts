"""Earth Kingdom building parts shared by the walled town, Omashu and the Gaoling marketplace.

Canon (earth spec 4, from the wiki's *Earth Kingdom* and *Architecture in the World of Avatar*):
buildings in developed areas are stone with wood supports and plaster, under tiled, sloping
roofs; roof tile colour encodes rank -- black or dark green and brown at the bottom, vibrant
green in the middle, yellow at the top; roads are flagstone in wealthy districts and muddy dirt
paths in poor ones. RANKS below is the spec's own vanilla-block table, verbatim.
"""

from earth_nbt import (air, door, fill, fill_tex, lantern, noise, put, slab, stair, tex)

RANKS = {
    # earth spec 4 table, row "Lower"
    'lower': {
        'roof': 'minecraft:deepslate_tile_stairs',       # black tile
        'roof_alt': 'minecraft:spruce_stairs',           # brown
        'roof_slab': 'minecraft:deepslate_tile_slab',
        'moss': 'minecraft:moss_carpet',                  # dark green patches
        'ridge': None,
        'walls': [('minecraft:cobblestone', 3), ('minecraft:mud_bricks', 3),
                  ('minecraft:packed_mud', 2)],
        'posts': 'minecraft:spruce_log',
        'floor': [('minecraft:packed_mud', 2), ('minecraft:coarse_dirt', 1)],
        'street': [('minecraft:coarse_dirt', 3), ('minecraft:packed_mud', 2),
                   ('minecraft:dirt_path', 2)],
        'window': 'minecraft:spruce_trapdoor',
    },
    # row "Middle"
    'middle': {
        'roof': 'minecraft:oxidized_cut_copper_stairs',  # the vibrant green roof
        'roof_alt': 'minecraft:waxed_weathered_cut_copper_stairs',  # eaves
        'roof_slab': 'minecraft:oxidized_cut_copper_slab',
        'moss': None,
        'ridge': None,
        'walls': [('minecraft:stone_bricks', 5), ('minecraft:white_terracotta', 3)],
        'posts': 'minecraft:stripped_spruce_log',
        'floor': [('minecraft:spruce_planks', 1)],
        'street': [('minecraft:stone_bricks', 3), ('minecraft:polished_andesite', 2)],
        'window': 'minecraft:white_stained_glass_pane',
    },
    # row "Upper"
    'upper': {
        'roof': 'minecraft:bamboo_stairs',                # pale gold, the vanilla read for yellow
        'roof_alt': 'minecraft:bamboo_stairs',
        'roof_slab': 'minecraft:bamboo_slab',
        'moss': None,
        'ridge': 'minecraft:gold_block',                  # ridge caps on the grandest compounds
        'walls': [('minecraft:polished_andesite', 3), ('minecraft:smooth_stone', 2)],
        'posts': 'minecraft:chiseled_stone_bricks',
        'floor': [('minecraft:polished_andesite', 1)],
        'street': [('minecraft:polished_andesite', 1)],
        'window': 'minecraft:white_stained_glass_pane',
    },
    # Omashu: "stone, unlike most of the Earth Kingdom, with green tiled roofs" (earth spec 4)
    'omashu': {
        'roof': 'minecraft:oxidized_cut_copper_stairs',
        'roof_alt': 'minecraft:oxidized_cut_copper_stairs',
        'roof_slab': 'minecraft:oxidized_cut_copper_slab',
        'moss': None,
        'ridge': None,
        'walls': [('minecraft:stone_bricks', 4), ('minecraft:andesite', 2),
                  ('minecraft:polished_andesite', 1)],
        'posts': 'minecraft:chiseled_stone_bricks',
        'floor': [('minecraft:polished_andesite', 2), ('minecraft:stone_bricks', 1)],
        'street': [('minecraft:stone_bricks', 3), ('minecraft:polished_andesite', 1)],
        'window': 'minecraft:white_stained_glass_pane',
    },
}


def gable_roof(b, x0, z0, x1, z1, y, rank, salt=0):
    """A tiled gable roof over the footprint x0..x1 / z0..z1, eaves overhanging one block,
    ridge running along the LONGER axis. Stairs face the ridge (their tall side is uphill)."""
    r = RANKS[rank]
    along_x = (x1 - x0) >= (z1 - z0)
    if along_x:
        lo, hi, a0, a1 = z0 - 1, z1 + 1, x0 - 1, x1 + 1
    else:
        lo, hi, a0, a1 = x0 - 1, x1 + 1, z0 - 1, z1 + 1
    layer = 0
    while lo <= hi:
        yy = y + layer
        for a in range(a0, a1 + 1):
            name = r['roof_alt'] if layer == 0 else r['roof']
            if lo == hi:
                pos = (a, yy, lo) if along_x else (lo, yy, a)
                if r['ridge']:
                    put(b, pos, r['ridge'])
                else:
                    slab(b, pos, r['roof_slab'], 'bottom')
                continue
            if along_x:
                stair(b, (a, yy, lo), name, 'south')
                stair(b, (a, yy, hi), name, 'north')
            else:
                stair(b, (lo, yy, a), name, 'east')
                stair(b, (hi, yy, a), name, 'west')
            if r['moss'] and noise(a, yy, lo, salt + 31) < 0.18:
                put(b, (a, yy + 1, lo) if along_x else (lo, yy + 1, a), r['moss'])
        # gable-end infill under this course
        if layer > 0:
            for c in range(lo, hi + 1):
                for end in (a0 + 1, a1 - 1):
                    pos = (end, yy, c) if along_x else (c, yy, end)
                    if pos not in b or b[pos][0] == 'minecraft:air':
                        put(b, pos, tex(r['walls'], pos[0], pos[1], pos[2], salt))
        lo += 1
        hi -= 1
        layer += 1
    return y + layer


def house(b, x0, z0, w, d, rank, door_side, salt, floors=1, y0=0, furnish=True):
    """A rank-coded Earth Kingdom house on floor level y0 (the floor blocks sit AT y0; the
    interior starts at y0+1). Stone/plaster walls with corner posts, a window per long wall,
    a spruce door on door_side, and a hanging lantern. Returns (door_x, door_z)."""
    r = RANKS[rank]
    x1, z1 = x0 + w - 1, z0 + d - 1
    height = 4 * floors
    top = y0 + height
    fill_tex(b, x0, y0, z0, x1, y0, z1, r['floor'], salt)
    for y in range(y0 + 1, top + 1):
        for x in range(x0, x1 + 1):
            for z in (z0, z1):
                put(b, (x, y, z), tex(r['walls'], x, y, z, salt))
        for z in range(z0, z1 + 1):
            for x in (x0, x1):
                put(b, (x, y, z), tex(r['walls'], x, y, z, salt))
    for (cx, cz) in ((x0, z0), (x0, z1), (x1, z0), (x1, z1)):
        fill(b, cx, y0 + 1, cz, cx, top, cz, r['posts'],
             {'axis': 'y'} if r['posts'].endswith('_log') else None)
    air(b, x0 + 1, y0 + 1, z0 + 1, x1 - 1, top, z1 - 1)
    fill(b, x0 + 1, top, z0 + 1, x1 - 1, top, z1 - 1, r['floor'][0][0])  # ceiling
    if floors > 1:
        for f in range(1, floors):
            fill_tex(b, x0 + 1, y0 + 4 * f, z0 + 1, x1 - 1, y0 + 4 * f, z1 - 1, r['floor'], salt + f)
            # a ladder against the west wall, running up through a hole in the upper floor
            for k in range(1, 5):
                put(b, (x0 + 1, y0 + 4 * (f - 1) + k, z0 + 1), 'minecraft:ladder',
                    {'facing': 'east', 'waterlogged': 'false'})
    # windows: one per floor on each long side, mid-wall
    for f in range(floors):
        wy = y0 + 2 + 4 * f
        if w >= d:
            for z in (z0, z1):
                wx = (x0 + x1) // 2 + (1 if door_side in ('north', 'south') else 0)
                _window(b, (wx, wy, z), r['window'], 'north' if z == z0 else 'south')
        else:
            for x in (x0, x1):
                wz = (z0 + z1) // 2 + (1 if door_side in ('east', 'west') else 0)
                _window(b, (x, wy, wz), r['window'], 'west' if x == x0 else 'east')
    # door
    if door_side == 'north':
        dx, dz, facing = (x0 + x1) // 2, z0, 'south'
    elif door_side == 'south':
        dx, dz, facing = (x0 + x1) // 2, z1, 'north'
    elif door_side == 'west':
        dx, dz, facing = x0, (z0 + z1) // 2, 'east'
    else:
        dx, dz, facing = x1, (z0 + z1) // 2, 'west'
    door(b, dx, y0 + 1, dz, facing)
    if furnish:
        lantern(b, ((x0 + x1) // 2, top - 1, (z0 + z1) // 2), hanging=True)
    gable_roof(b, x0, z0, x1, z1, top + 1, rank, salt)
    return dx, dz


def _window(b, pos, block, outward):
    if block.endswith('_trapdoor'):
        put(b, pos, block, {'facing': outward, 'half': 'top', 'open': 'true',
                            'powered': 'false', 'waterlogged': 'false'})
    else:
        put(b, pos, block)


def street(b, x0, z0, x1, z1, rank, y=0, salt=0):
    fill_tex(b, x0, y, z0, x1, y, z1, RANKS[rank]['street'], salt)


def lantern_post(b, x, y, z, post='minecraft:spruce_fence'):
    """A fence post with a lantern on top; y = the ground block's y."""
    fill(b, x, y + 1, z, x, y + 2, z, post)
    lantern(b, (x, y + 3, z))
