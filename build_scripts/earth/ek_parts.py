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


# =============================================================================================
# Show-style parts (walled town rebuild). Everything below is ADDED; the functions above keep
# their names and signatures because Omashu and the Earth Rumble generators import them.
#
# The read of an Earth Kingdom building is carried by its roof: a hip roof whose bottom course
# overhangs and flattens out (a slab ring under the first stair ring gives the concave sweep) and
# whose four corners LIFT (a full block at the corner plus an outward-pointing corner stair one
# block higher, with the two eave cells beside it stepping up toward it). Multi-tier halls stack
# a skirt roof, an inset upper storey and a second roof.
# =============================================================================================

ROOFS = {
    'black': {'stairs': 'minecraft:deepslate_tile_stairs', 'slab': 'minecraft:deepslate_tile_slab',
              'block': 'minecraft:deepslate_tiles', 'eave': 'minecraft:deepslate_tile_slab'},
    'brown': {'stairs': 'minecraft:spruce_stairs', 'slab': 'minecraft:spruce_slab',
              'block': 'minecraft:spruce_planks', 'eave': 'minecraft:spruce_slab'},
    'dark': {'stairs': 'minecraft:dark_oak_stairs', 'slab': 'minecraft:dark_oak_slab',
             'block': 'minecraft:dark_oak_planks', 'eave': 'minecraft:dark_oak_slab'},
    'mud': {'stairs': 'minecraft:mud_brick_stairs', 'slab': 'minecraft:mud_brick_slab',
            'block': 'minecraft:mud_bricks', 'eave': 'minecraft:spruce_slab'},
    'green': {'stairs': 'minecraft:oxidized_cut_copper_stairs',
              'slab': 'minecraft:oxidized_cut_copper_slab',
              'block': 'minecraft:oxidized_cut_copper',
              'eave': 'minecraft:waxed_weathered_cut_copper_slab'},
    'gold': {'stairs': 'minecraft:bamboo_mosaic_stairs', 'slab': 'minecraft:bamboo_mosaic_slab',
             'block': 'minecraft:bamboo_mosaic', 'eave': 'minecraft:bamboo_mosaic_slab'},
}

STYLES = {
    # earth spec 4 "Lower": mud brick, packed mud and cobble walls on spruce posts
    'lower': {'base': [('minecraft:cobblestone', 3), ('minecraft:mossy_cobblestone', 1)],
              'wall': [('minecraft:mud_bricks', 4), ('minecraft:packed_mud', 3)],
              'post': 'minecraft:spruce_log', 'beam': 'minecraft:stripped_spruce_log',
              'floor': 'minecraft:spruce_planks', 'ceiling': 'minecraft:spruce_planks',
              'podium': [('minecraft:cobblestone', 3), ('minecraft:stone', 2)],
              'podium_stair': 'minecraft:cobblestone_stairs',
              'window': 'minecraft:spruce_trapdoor', 'door': 'minecraft:spruce_door'},
    # "Middle": stone brick lower walls, timber frame, light plaster panels
    'middle': {'base': [('minecraft:stone_bricks', 4), ('minecraft:cracked_stone_bricks', 1)],
               'wall': [('minecraft:smooth_sandstone', 1)],
               'post': 'minecraft:dark_oak_log', 'beam': 'minecraft:stripped_dark_oak_log',
               'floor': 'minecraft:spruce_planks', 'ceiling': 'minecraft:dark_oak_planks',
               'podium': [('minecraft:stone_bricks', 3), ('minecraft:andesite', 1)],
               'podium_stair': 'minecraft:stone_brick_stairs',
               'window': 'minecraft:dark_oak_trapdoor', 'door': 'minecraft:dark_oak_door'},
    # "Upper": polished andesite and smooth stone, white plaster, chiselled detailing
    'upper': {'base': [('minecraft:polished_andesite', 1)],
              'wall': [('minecraft:calcite', 1)],
              'post': 'minecraft:dark_oak_log', 'beam': 'minecraft:stripped_dark_oak_log',
              'floor': 'minecraft:dark_oak_planks', 'ceiling': 'minecraft:dark_oak_planks',
              'podium': [('minecraft:smooth_stone', 1)],
              'podium_stair': 'minecraft:polished_andesite_stairs',
              'window': 'minecraft:birch_trapdoor', 'door': 'minecraft:dark_oak_door'},
    # military / civic stone (militia hall, granary, gate pavilions)
    'civic': {'base': [('minecraft:stone_bricks', 4), ('minecraft:cracked_stone_bricks', 1)],
              'wall': [('minecraft:stone_bricks', 3), ('minecraft:smooth_sandstone', 2)],
              'post': 'minecraft:dark_oak_log', 'beam': 'minecraft:stripped_dark_oak_log',
              'floor': 'minecraft:spruce_planks', 'ceiling': 'minecraft:dark_oak_planks',
              'podium': [('minecraft:stone_bricks', 3), ('minecraft:andesite', 1)],
              'podium_stair': 'minecraft:stone_brick_stairs',
              'window': 'minecraft:dark_oak_trapdoor', 'door': 'minecraft:dark_oak_door'},
}

# corner -> (facing, shape) of a bottom stair whose raised quarter points INTO the roof
_INNER_CORNER = {'nw': ('south', 'outer_left'), 'ne': ('south', 'outer_right'),
                 'sw': ('north', 'outer_right'), 'se': ('north', 'outer_left')}
# corner -> (facing, shape) of a stair whose raised quarter points OUT of the roof (the lifted tip)
_OUTER_TIP = {'nw': ('north', 'outer_left'), 'ne': ('north', 'outer_right'),
              'sw': ('south', 'outer_right'), 'se': ('south', 'outer_left')}


# When True, every eave corner also gets a visible flick: the lifted tip is flanked by two raised
# stairs one block out along the eaves, so the corner curls up and out like a Ba Sing Se roof.
# Off by default; the walled town switches it on (the badgermole cavern shares this module).
FLICK = False
_FLICK_DIRS = {'nw': (-1, -1), 'ne': (1, -1), 'sw': (-1, 1), 'se': (1, 1)}


def _sl(b, pos, name, kind='bottom'):
    b[pos] = (name, {'type': kind, 'waterlogged': 'false'}, None)


def _st(b, pos, name, facing, half='bottom', shape='straight'):
    b[pos] = (name, {'facing': facing, 'half': half, 'shape': shape, 'waterlogged': 'false'}, None)


def hip_roof(b, x0, z0, x1, z1, y, roof, overhang=2, rings=None, ridge=None, finial=None,
             flare=True):
    """A hip roof with upturned eaves over the wall rectangle x0..x1 / z0..z1; y is one above
    the wall top. `roof` is a ROOFS key or dict. Every course is stairs: ring i (ring 0 is the
    eave course, `overhang` blocks out) sits at y + i - 1, one block further in per ring, until
    the roof closes in a ridge line (a continuous slab cap with one small lifted stair at each
    end) or an apex (pyramid, with a finial). The upturn is a smooth lift at the four eave
    corners only: the corner stair carries one more piece on top (FLARE_TIP), nothing along the
    edges. With `rings` it stops after that many rings: a skirt (pent) roof for a multi-tier
    hall, leaving the inner rectangle for the next storey. Returns the level the next storey
    starts at (skirt) or the ridge top (full roof)."""
    m = ROOFS[roof] if isinstance(roof, str) else roof
    ox0, oz0, ox1, oz1 = x0 - overhang, z0 - overhang, x1 + overhang, z1 + overhang
    i = 0
    top = y
    while True:
        if rings is not None and i >= rings:
            return y + i - 1
        rx0, rz0, rx1, rz1 = ox0 + i, oz0 + i, ox1 - i, oz1 - i
        if rx0 > rx1 or rz0 > rz1:
            break
        yy = y + i - 1
        if rx0 == rx1 or rz0 == rz1:  # ridge line or apex
            for x in range(rx0, rx1 + 1):
                for z in range(rz0, rz1 + 1):
                    put(b, (x, yy, z), m['block'])
            if rx0 == rx1 and rz0 == rz1:
                if finial:
                    put(b, (rx0, yy + 1, rz0), finial)
                else:
                    _sl(b, (rx0, yy + 1, rz0), m['slab'])
                top = yy + 2
            else:
                along_x = rx1 > rx0
                cells = [(x, rz0) for x in range(rx0, rx1 + 1)] if along_x else \
                        [(rx0, z) for z in range(rz0, rz1 + 1)]
                for k, (x, z) in enumerate(cells):
                    end = k == 0 or k == len(cells) - 1
                    if ridge and not end:
                        put(b, (x, yy + 1, z), ridge)
                    elif end:
                        f = ('west' if k == 0 else 'east') if along_x else \
                            ('north' if k == 0 else 'south')
                        _st(b, (x, yy + 1, z), m['stairs'], f)   # the one ridge-end ornament
                    else:
                        _sl(b, (x, yy + 1, z), m['slab'])
                top = yy + 2
            break
        corners = {(rx0, rz0): 'nw', (rx1, rz0): 'ne', (rx0, rz1): 'sw', (rx1, rz1): 'se'}
        for x in range(rx0, rx1 + 1):
            for z in range(rz0, rz1 + 1):
                if rx0 < x < rx1 and rz0 < z < rz1:
                    continue
                c = corners.get((x, z))
                if c:
                    f, s = _INNER_CORNER[c]
                    _st(b, (x, yy, z), m['stairs'], f, shape=s)
                    if i == 0 and flare:
                        f, s = _OUTER_TIP[c]
                        _st(b, (x, yy + 1, z), m['stairs'], f, shape=s)
                        if FLICK:
                            dx, dz = _FLICK_DIRS[c]
                            # outward along each eave, tall side outward (facing inward)
                            for (fx, fz, face) in (
                                    (x + dx, z, 'east' if dx < 0 else 'west'),
                                    (x, z + dz, 'south' if dz < 0 else 'north')):
                                cur = b.get((fx, yy + 1, fz))
                                if cur is None or cur[0] == 'minecraft:air':
                                    _st(b, (fx, yy + 1, fz), m['stairs'], face)
                            cur = b.get((x + dx, yy + 1, z + dz))
                            if cur is None or cur[0] == 'minecraft:air':
                                _sl(b, (x + dx, yy + 1, z + dz), m['slab'], 'top')
                elif z == rz0:
                    _st(b, (x, yy, z), m['stairs'], 'south')
                elif z == rz1:
                    _st(b, (x, yy, z), m['stairs'], 'north')
                elif x == rx0:
                    _st(b, (x, yy, z), m['stairs'], 'east')
                else:
                    _st(b, (x, yy, z), m['stairs'], 'west')
        # solid fill under the slope so the roof never reads as a hollow shell from below
        if i >= 2:
            for x in range(rx0 + 1, rx1):
                for z in range(rz0 + 1, rz1):
                    if (x, yy, z) not in b or b[(x, yy, z)][0] == 'minecraft:air':
                        put(b, (x, yy, z), m['block'])
        top = yy + 1
        i += 1
    return top


def _log(axis_name, axis):
    return axis_name, {'axis': axis}


def ek_building(b, x0, z0, w, d, style, roof, y0=0, wall_h=4, door_side='south', tiers=1,
                overhang=2, podium=1, porch=False, salt=0, ridge=None, finial=None,
                furnish=True, door_kind='door', upper_h=3, windows=True, post_step=3,
                flare=True, interior=True):
    """An Earth Kingdom building: stone podium with steps, timber-post-and-plaster walls on a
    stone base course, lattice windows, a door (or a wide open doorway), optional front porch
    columns, and a hip roof with upturned eaves -- `tiers` 2 or 3 stacks skirt roofs and inset
    upper storeys into a pagoda. y0 is the street level the podium stands on. Returns a dict
    with 'door' (x, y, z) of the threshold cell outside the door, 'floor' (interior floor
    level), 'top' (roof top)."""
    st = STYLES[style]
    x1, z1 = x0 + w - 1, z0 + d - 1
    fy = y0 + podium              # floor block level (interior stands at fy + 1)
    top = fy + wall_h             # beam course / ceiling level
    # podium, one wider than the walls (two on the porch side)
    px0, pz0, px1, pz1 = x0 - 1, z0 - 1, x1 + 1, z1 + 1
    if porch:
        if door_side == 'south':
            pz1 += 1
        elif door_side == 'north':
            pz0 -= 1
        elif door_side == 'west':
            px0 -= 1
        else:
            px1 += 1
    if podium:
        fill_tex(b, px0, y0 + 1, pz0, px1, fy, pz1, st['podium'], salt)
        for x in range(px0, px1 + 1):
            for z in range(pz0, pz1 + 1):
                if x in (px0, px1) or z in (pz0, pz1):
                    put(b, (x, fy, z), 'minecraft:polished_andesite' if style != 'lower'
                        else 'minecraft:stone')
    fill(b, x0, fy, z0, x1, fy, z1, st['floor'])
    # walls
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if not (x in (x0, x1) or z in (z0, z1)):
                continue
            along = x - x0 if z in (z0, z1) else z - z0
            length = w if z in (z0, z1) else d
            corner = x in (x0, x1) and z in (z0, z1)
            is_post = corner or (along % post_step == 0 and 0 < along < length - 1
                                 and length - 1 - along >= 2)
            for y in range(fy + 1, top + 1):
                if is_post:
                    put(b, (x, y, z), st['post'], {'axis': 'y'})
                elif y == top:
                    put(b, (x, y, z), st['beam'], {'axis': 'x' if z in (z0, z1) else 'z'})
                elif y == fy + 1:
                    put(b, (x, y, z), tex(st['base'], x, y, z, salt))
                else:
                    put(b, (x, y, z), tex(st['wall'], x, y, z, salt + 1))
    if interior:
        air(b, x0 + 1, fy + 1, z0 + 1, x1 - 1, top - 1, z1 - 1)
        fill(b, x0 + 1, top, z0 + 1, x1 - 1, top, z1 - 1, st['ceiling'])
    # windows: lattice in every panel between posts that is at least 2 wide, at fy+2..
    if windows:
        wys = [fy + 2] + ([fy + 3] if wall_h >= 5 else [])
        for x in range(x0 + 1, x1):
            for z, out in ((z0, 'north'), (z1, 'south')):
                if b.get((x, fy + 2, z), ('',))[0] in [t for t, _ in st['wall']] \
                        and (x - x0) % post_step in (1, 2) and noise(x, 0, z, salt + 5) < 0.75:
                    for wy in wys:
                        _window(b, (x, wy, z), st['window'], out)
        for z in range(z0 + 1, z1):
            for x, out in ((x0, 'west'), (x1, 'east')):
                if b.get((x, fy + 2, z), ('',))[0] in [t for t, _ in st['wall']] \
                        and (z - z0) % post_step in (1, 2) and noise(x, 0, z, salt + 6) < 0.75:
                    for wy in wys:
                        _window(b, (x, wy, z), st['window'], out)
    # door
    if door_side in ('north', 'south'):
        dx = (x0 + x1) // 2
        dz = z0 if door_side == 'north' else z1
        out = (dx, dz - 1) if door_side == 'north' else (dx, dz + 1)
        facing = 'south' if door_side == 'north' else 'north'
        side_cells = [(dx - 1, dz), (dx + 1, dz)]
    else:
        dz = (z0 + z1) // 2
        dx = x0 if door_side == 'west' else x1
        out = (dx - 1, dz) if door_side == 'west' else (dx + 1, dz)
        facing = 'east' if door_side == 'west' else 'west'
        side_cells = [(dx, dz - 1), (dx, dz + 1)]
    if door_kind == 'open':
        cells = [(dx, dz)] + side_cells
        for (cx, cz) in cells:
            air(b, cx, fy + 1, cz, cx, top - 2, cz)
            put(b, (cx, top - 1, cz), st['beam'],
                {'axis': 'x' if door_side in ('north', 'south') else 'z'})
    else:
        for (cx, cz) in [(dx, dz)]:
            air(b, cx, fy + 1, cz, cx, fy + 3, cz)
        door(b, dx, fy + 1, dz, facing, st['door'])
        if fy + 3 < top:
            put(b, (dx, fy + 3, dz), st['beam'],
                {'axis': 'x' if door_side in ('north', 'south') else 'z'})
    # steps down from the podium in front of the door
    if podium:
        ox, oz = out
        ddx, ddz = ox - dx, oz - dz
        # walk out to the podium edge
        while px0 <= ox <= px1 and pz0 <= oz <= pz1:
            ox += ddx
            oz += ddz
        for k in range(podium):
            sy = fy - k
            for s in (-1, 0, 1):
                sx, sz = (ox + s, oz) if ddz else (ox, oz + s)
                _st(b, (sx + ddx * k, sy, sz + ddz * k), st['podium_stair'], facing)
    # porch columns along the door side, one out from the wall
    if porch:
        if door_side in ('north', 'south'):
            pz = z0 - 1 if door_side == 'north' else z1 + 1
            cols = [(x, pz) for x in range(x0, x1 + 1, 2)]
            if (x1, pz) not in cols:
                cols.append((x1, pz))
        else:
            px = x0 - 1 if door_side == 'west' else x1 + 1
            cols = [(px, z) for z in range(z0, z1 + 1, 2)]
            if (px, z1) not in cols:
                cols.append((px, z1))
        for (cx, cz) in cols:
            fill(b, cx, fy + 1, cz, cx, top, cz, st['post'], {'axis': 'y'})
        for (cx, cz) in cols[1:-1]:
            if abs(cx - dx) <= 1 and abs(cz - dz) <= 1:
                air(b, cx, fy + 1, cz, cx, top - 1, cz)  # keep the doorway clear
                put(b, (cx, top, cz), st['beam'],
                    {'axis': 'x' if door_side in ('north', 'south') else 'z'})
        if door_side in ('north', 'south'):
            fill(b, x0, top, pz, x1, top, pz, st['beam'], {'axis': 'x'})
        else:
            fill(b, px, top, z0, px, top, z1, st['beam'], {'axis': 'z'})
        for (cx, cz) in cols:
            put(b, (cx, top, cz), st['post'], {'axis': 'y'})
    # furniture
    if furnish and interior and w >= 5 and d >= 5:
        lantern(b, ((x0 + x1) // 2, top - 1, (z0 + z1) // 2 + (1 if door_side in ('north', 'south') else 0)),
                hanging=True)
        _furnish(b, x0, z0, x1, z1, fy + 1, (dx, dz), salt)
    # roof(s)
    ry = top + 1
    rx0, rz0, rx1, rz1 = x0, z0, x1, z1
    for t in range(tiers - 1):
        nxt = hip_roof(b, rx0, rz0, rx1, rz1, ry, roof, overhang=overhang, rings=overhang + 2,
                       flare=flare)
        rx0, rz0, rx1, rz1 = rx0 + 2, rz0 + 2, rx1 - 2, rz1 - 2
        # inset upper storey: posts at the corners, plaster and lattice between, beam on top
        for x in range(rx0, rx1 + 1):
            for z in range(rz0, rz1 + 1):
                if not (x in (rx0, rx1) or z in (rz0, rz1)):
                    put(b, (x, ry - 1, z), st['ceiling'])
                    continue
                corner = x in (rx0, rx1) and z in (rz0, rz1)
                for y in range(ry - 1, nxt + upper_h + 1):
                    if corner:
                        put(b, (x, y, z), st['post'], {'axis': 'y'})
                    elif y == nxt + upper_h:
                        put(b, (x, y, z), st['beam'], {'axis': 'x' if z in (rz0, rz1) else 'z'})
                    elif y > nxt and (x + z) % 2 == 0:
                        _window(b, (x, y, z), st['window'],
                                'north' if z == rz0 else 'south' if z == rz1 else
                                'west' if x == rx0 else 'east')
                    else:
                        put(b, (x, y, z), tex(st['wall'], x, y, z, salt + 2))
        air(b, rx0 + 1, ry, rz0 + 1, rx1 - 1, nxt + upper_h - 1, rz1 - 1)
        ry = nxt + upper_h + 1
    roof_top = hip_roof(b, rx0, rz0, rx1, rz1, ry, roof, overhang=overhang, ridge=ridge,
                        finial=finial, flare=flare)
    if porch and top - 1 >= fy + 3:
        above = b.get((out[0], top, out[1]))
        if above and not above[0].endswith(('_stairs', '_slab')):
            lantern(b, (out[0], top - 1, out[1]), hanging=True)
    return {'door': (out[0], fy + 1, out[1]), 'floor': fy, 'top': roof_top,
            'inside': (x0 + 1, z0 + 1, x1 - 1, z1 - 1)}


def _furnish(b, x0, z0, x1, z1, y, door_xz, salt):
    """A few pieces of furniture against the walls, never in front of the door."""
    pieces = ['minecraft:barrel', 'minecraft:crafting_table', 'bench', 'pot', 'barrel2',
              'table', 'loom']
    spots = []
    for x in range(x0 + 1, x1):
        spots += [(x, z0 + 1, 'south'), (x, z1 - 1, 'north')]
    for z in range(z0 + 2, z1 - 1):
        spots += [(x0 + 1, z, 'east'), (x1 - 1, z, 'west')]
    spots = [s for s in spots if abs(s[0] - door_xz[0]) + abs(s[1] - door_xz[1]) > 2]
    spots.sort(key=lambda s: noise(s[0], y, s[1], salt + 9))
    for k, (x, z, face) in enumerate(spots[:min(4, len(spots))]):
        kind = pieces[(k + int(noise(x, y, z, salt) * 7)) % len(pieces)]
        if kind in ('minecraft:barrel', 'barrel2'):
            put(b, (x, y, z), 'minecraft:barrel', {'facing': 'up', 'open': 'false'})
        elif kind == 'minecraft:crafting_table':
            put(b, (x, y, z), 'minecraft:crafting_table')
        elif kind == 'bench':
            _st(b, (x, y, z), 'minecraft:spruce_stairs', OPP[face])
        elif kind == 'pot':
            put(b, (x, y, z), 'minecraft:potted_bamboo')
        elif kind == 'table':
            put(b, (x, y, z), 'minecraft:spruce_fence')
            put(b, (x, y + 1, z), 'minecraft:spruce_pressure_plate', {'powered': 'false'})
        else:
            put(b, (x, y, z), 'minecraft:loom', {'facing': face})


OPP = {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east'}


def hanging_lantern_on_post(b, x, y, z, post='minecraft:dark_oak_fence', h=3):
    """A street lantern post: fence posts h high, a lantern standing on top."""
    fill(b, x, y + 1, z, x, y + h, z, post)
    lantern(b, (x, y + h + 1, z))


def stone_lantern(b, x, y, z):
    """A Japanese/Chinese-style stone garden lantern: andesite wall base, lantern, slab cap."""
    put(b, (x, y + 1, z), 'minecraft:polished_andesite')
    put(b, (x, y + 2, z), 'minecraft:andesite_wall')
    lantern(b, (x, y + 3, z))
    _sl(b, (x, y + 4, z), 'minecraft:smooth_stone_slab')
