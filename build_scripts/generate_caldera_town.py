"""Caldera Town: the common Fire Nation settlement.

Canon (Fire spec section 3): builds vertically, not horizontally, because volcanic islands
have little flat land; wood and stone; tatami interiors; pagoda roofs with sweeping eaves
painted red, gold also common; poorer towns lay out in wedges radiating from a central
square like spokes of a wheel (Fire Fountain City). Central square with a large red pillar
and braziers; buildings 2-3 stories, red and white with gold trim; a firebending academy
(the awakening trial site); Fire Nation insignia on important buildings; a Fire Lord
portrait kept indoors in a prominent place; Novice scroll loot.

    python build_scripts/generate_caldera_town.py [--crops DIR]

--crops also writes academy-only and house-only sub-templates to DIR, so the textured
renderer (which always frames a template's own centre) can look into each interior up close.

Round-3 (strict review verdict WEAK): the town now sits in a caldera. A ragged basalt rim ring
(smooth-noise crest ~42 behind the palace, ~16 at the south gate, concave inward slope) encloses a
bowl whose floor climbs in four terraces (y 1 / 4 / 7 / 11) from the south gate to the palace.
Retaining walls are polished blackstone bricks with a red nether brick kerb, flights of stairs climb
the main street. Roofs are red hip roofs with a straight gold ridge line and one upturned gold tip
at each eave corner; hips are red stairs (an assert refuses any gold cube that is not ridge/tip).
The academy (novice chest, awakening brazier, Fire Lord portrait, flame mural) is the palace's great
hall; the pagoda tower and the central square (red-and-gold pillar, braziers) are kept.

Deviation (explicit, per master spec section 4): canon does not give exact building
dimensions. The footprints below are this mod's own reasonable filling-in.

Deviations from the Plan 1E Task 6 brief's script (each found in the textured render or by
reading the blockstate rules; see task-6-report.md):
  * output goes to data/avatarbending/structures/ (plural) -- Ruling R2, 1.20.1 path.
  * every storey has a solid plank floor with the tatami carpet ON it; the brief laid carpet
    straight onto the air of the storey below, where it cannot survive.
  * the roof steps inward with stairs facing inward (the brief's faced outward, an inverted
    roof), closes to a ridge instead of a flat slab cap, and starts from a flat red lip one
    block further out -- "sweeping eaves painted red" read as a flare, not a box lid.
  * a ceiling course closes the top storey; the brief left a one-block gap under the roof.
  * doors face the street toward the square (the brief put every door on the south face,
    turning the two southern houses' backs to the square), each with a short walk to its spoke.
  * ladders connect the storeys; windows break up the walls.
  * the central pillar is 3x3 on a stepped plinth ("large red pillar"); the brief's 1x1 read as
    a post. The braziers are lit campfires on raised stone kerbs at the square's four corners.
  * the item frame's Facing is 3 (south); 1.20.1 Direction 3D data values are
    down0 up1 north2 south3 west4 east5, so the brief's 2 would have faced the wall.
  * WALL keeps the brief's three blocks but not as a per-block random mix: white terracotta
    (luma 186) against red (84/66) is a 100+ luma jump and the textured render of the brief's
    scatter was a candy-stripe chessboard; even red_concrete flecked into red_terracotta read
    as stains (different chroma). So each block has a structural job instead: red_terracotta
    is the wall field, red_concrete the ground storey's skirting course, white terracotta the
    plaster band under each upper floor -- "red and white with gold trim".
"""
import argparse
import math
import os

from nbt_writer import build_template, write_nbt, fill, fill_tex, put, stair, slab, chest, noise

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'data', 'avatarbending', 'structures',
                   'caldera_town.nbt')

NOVICE_LOOT = 'avatarbending:chests/caldera_town_novice'

# Brief weights were 3/2/2. Basalt's top (luma 82) sits well above the near-black concrete:
# at 2/7 it speckled the ash field grey in the render, so it is now a sparse fleck.
# Black *concrete*, not concrete_powder: powder is a gravity block, and the template's slab edge
# overhangs air on badlands slopes (terrain_adaptation beard_thin), so ~400 powder cells would
# fall at placement and strew the slope. No gravity block (sand, gravel, *_concrete_powder)
# may appear anywhere in the template palettes.
# Round-2 (render review): the ground was black concrete / basalt / blackstone at one-block
# frequency -- a chessboard. One hue family now: blackstone with polished_blackstone laid in 3x3
# patches (see ground_block), streets in polished_blackstone_bricks. No concrete, no gravity block.
GROUND_A = 'minecraft:blackstone'
GROUND_B = 'minecraft:polished_blackstone'
STREET = [('minecraft:polished_blackstone_bricks', 1)]
PATH = STREET
# the brief's WALL palette, kept for the record: its three blocks are assigned structurally below
WALL = [('minecraft:red_terracotta', 3), ('minecraft:white_terracotta', 2), ('minecraft:red_concrete', 1)]
WALL_RED = 'minecraft:red_terracotta'      # the wall field
WALL_BASE = 'minecraft:red_concrete'       # the ground storey's skirting course
WALL_WHITE = 'minecraft:white_terracotta'  # the plaster band under each upper floor
# Deviation: the brief's TRIM was gold_block. The census counted 474 of them -- every town would
# be a free ~4,300-ingot gold mine. Yellow concrete is the painted-gold trim (render-compared
# against yellow terracotta and honeycomb: it is the one that still reads as gilt).
TRIM = 'minecraft:yellow_concrete'
TATAMI = [('minecraft:green_carpet', 3), ('minecraft:brown_carpet', 1)]
FLOOR = 'minecraft:spruce_planks'
POST = 'minecraft:stripped_dark_oak_log'
TIMBER = 'minecraft:dark_oak_planks'     # the dark timber beams at each floor line
# Round-2: red tile roof (red nether brick) with a gold ridge; no brown dark-oak pyramid.
ROOF = 'minecraft:red_nether_brick_stairs'
ROOF_SLAB = 'minecraft:red_nether_brick_slab'
EAVE_SLAB = 'minecraft:red_nether_brick_slab'      # the eave lip
EAVE_STAIR = 'minecraft:red_nether_brick_stairs'
EDGE_STAIR = 'minecraft:mangrove_stairs'              # brighter eave-edge row
EDGE_SLAB = 'minecraft:mangrove_slab'
RIDGE = 'minecraft:yellow_terracotta'              # gold ridge line
WINDOW = 'minecraft:glass_pane'

# Round-3 layout (see the module docstring): a 65 x H x 65 template. A rounded-rectangle caldera
# bowl (interior x 11..53, z 13..57) ringed by a ragged basalt rim; the bowl floor climbs in four
# terraces from the south gate (z 57, y 1) to the palace on the north terrace (z 13..27, y 11).
SIZE = 65
CX = 32                      # main street / palace axis
CENTER = (32, 0, 32)
FLOOR_HEIGHT = 4
RIM_X0, RIM_X1, RIM_Z0, RIM_Z1, RIM_R = 11, 53, 13, 57, 7   # the bowl's rounded rectangle
GATE_HALF = 4                # the south rim is open for |x - CX| <= 4
BASE = 1                     # y=0..1 is solid everywhere (foundation); the lowest terrace's surface is y=1
# terrace plateaus: (z0, z1, surface y). z1 is the front (south) kerb row of the plateau.
TERRACES = [(13, 27, 11), (28, 38, 7), (39, 48, 4), (49, 57, 1)]
STREET_ROWS = {25, 26, 36, 37, 47, 56, 57}   # cross streets in front of each terrace's houses
KERB = 'minecraft:red_nether_bricks'
TIP = 'minecraft:bamboo_mosaic_stairs'      # gold-yellow stair: the upturned flicks at eave tips / ridge ends
# outward-keeping outer-corner stairs for an eave tip, keyed (north?, west?): a small gold nub that
# curls up and out of the corner
TIP_CORNER = {
    (True, True): ('north', 'outer_left'),    # NW keeps NW
    (True, False): ('north', 'outer_right'),  # NE keeps NE
    (False, True): ('south', 'outer_right'),  # SW keeps SW
    (False, False): ('south', 'outer_left'),  # SE keeps SE
}
BRICKS = 'minecraft:polished_blackstone_bricks'
BRICK_STAIR = 'minecraft:polished_blackstone_brick_stairs'

# stair shapes for a hip roof's four corners, keyed by (north?, west?): the stair keeps the
# quarter of its top that points inward.  Rule: outer_right keeps facing + clockwise(facing).
CORNER = {
    (True, True): ('south', 'outer_left'),    # NW corner keeps SE
    (True, False): ('south', 'outer_right'),  # NE corner keeps SW
    (False, True): ('north', 'outer_right'),  # SW corner keeps NE
    (False, False): ('north', 'outer_left'),  # SE corner keeps NW
}


def terrace_y(z):
    """Surface y of the bowl floor at row z (rows beyond the bowl take the nearest terrace)."""
    zc = min(max(z, RIM_Z0), RIM_Z1)
    for z0, z1, y in TERRACES:
        if z0 <= zc <= z1:
            return y
    raise AssertionError(z)


# Height note (not a bug): the town may look like it "sits 1 block high" against the surrounding
# terrain. That is JigsawPlacement applying StructurePoolElement#getGroundLevelDelta() (= 1), the
# vanilla village convention that lifts a template's y=0 slab to stand on the heightmap's top
# surface. data/avatarbending/worldgen/structure/caldera_town.json's start_height stays at 0.
def ground_block(x, z, salt=0):
    """Blackstone with polished_blackstone in 3x3 patches: same hue, no one-block chessboard."""
    return GROUND_B if noise(x // 3, 0, z // 3, salt) < 0.35 else GROUND_A


# ---------------------------------------------------------------- the crater

def _fade(t):
    return t * t * (3 - 2 * t)


def vnoise(x, z, salt=0):
    """Smooth value noise (bilinear, smoothstep-faded lattice hash): neighbouring columns differ
    by a block or so, not at random."""
    xi, zi = math.floor(x), math.floor(z)
    fx, fz = _fade(x - xi), _fade(z - zi)
    a, b_ = noise(xi, 0, zi, salt), noise(xi + 1, 0, zi, salt)
    c, d = noise(xi, 0, zi + 1, salt), noise(xi + 1, 0, zi + 1, salt)
    return (a * (1 - fx) + b_ * fx) * (1 - fz) + (c * (1 - fx) + d * fx) * fz


def bowl_distance(x, z):
    """Distance outside the rounded-rectangle bowl (<= 0 inside)."""
    cx, cz = (RIM_X0 + RIM_X1) / 2, (RIM_Z0 + RIM_Z1) / 2
    hx, hz = (RIM_X1 - RIM_X0) / 2, (RIM_Z1 - RIM_Z0) / 2
    qx, qz = abs(x - cx) - (hx - RIM_R), abs(z - cz) - (hz - RIM_R)
    return math.hypot(max(qx, 0), max(qz, 0)) + min(max(qx, qz), 0) - RIM_R


def in_gate(x, z):
    return abs(x - CX) <= GATE_HALF and z > RIM_Z1


def rim_top(x, z):
    """Crest height wanted at a column: ~44 behind the palace, ~16 at the south gate, with two
    octaves of smooth noise so the skyline is ragged but not speckled."""
    w = min(max((z - RIM_Z0) / (RIM_Z1 - RIM_Z0), 0.0), 1.0)
    top = 42 - 26 * w
    top += 2 * 3.0 * (vnoise(x / 7.0, z / 7.0, 5) - 0.5) + 2 * 1.8 * (vnoise(x / 3.3, z / 3.3, 9) - 0.5)
    return min(top, 43)


def rim_height(x, z, d):
    """Column height of the rim: starts at the bowl floor and climbs gently at the foot, then
    steeply (a concave inward slope, thick at the bottom), a crest, and a drop on the outside."""
    base = terrace_y(z)
    t = d / 11.0
    f = min(t / 0.62, 1.0) ** 1.25
    if t > 1.0:
        f *= 1 - 0.3 * _fade(min((t - 1.0) / 0.25, 1.0))
    return max(base + 1, int(round(base + (rim_top(x, z) - base) * f)))


def _seam(x, z, d):
    """Long thin magma seams running straight down the inner slope: radial lines about the bowl
    centre, some of them, each ending at its own height up the slope."""
    ang = math.atan2(z - 35.0, x - 32.0)
    phase = ang * 18 / (2 * math.pi) + 0.5 * (vnoise(d * 0.12, ang * 4, 61) - 0.5)
    idx = math.floor(phase)
    if phase - idx > 0.15 or noise(idx, 0, 0, 63) < 0.55:
        return False
    return 0.5 <= d <= 3.5 + 6.5 * noise(idx, 1, 0, 64)


def rim_block(x, y, z, h, d):
    """One hue family (dark volcanic rock) in coherent wavy strata: blackstone / basalt / polished
    blackstone bands, a few small patches, magma seams down the slope and a little magma at the foot."""
    if y >= h - 2 and _seam(x, z, d):
        return ('minecraft:magma_block', None)
    if y <= 6 and d <= 3 and noise(x, y, z, 77) > 0.965:
        return ('minecraft:magma_block', None)
    g = y * 0.19 + 2.6 * vnoise(x * 0.07, z * 0.07, 55)
    band = int(math.floor(g)) % 3
    if vnoise(x * 0.3 + y * 0.4, z * 0.3 - y * 0.25, 31) > 0.86:
        band = (band + 1) % 3                    # a few patches, not a chessboard
    if band == 0:
        return ('minecraft:blackstone', None)
    if band == 1:
        return ('minecraft:basalt', {'axis': 'z'})
    return ('minecraft:polished_blackstone', None)


def surface_block(x, z):
    if terrace_y(z) and z in {t[1] for t in TERRACES}:
        return KERB                      # the red kerb that crowns every retaining wall
    if abs(x - CX) <= 3 or z in STREET_ROWS:
        return BRICKS
    return ground_block(x, z, salt=3)


def crater(b):
    """The whole bowl: solid foundation, terraced floor, and the rim ring with the south gate."""
    for x in range(SIZE):
        for z in range(SIZE):
            d = bowl_distance(x, z)
            if in_gate(x, z):
                for y in range(0, BASE):
                    put(b, (x, y, z), GROUND_A)
                put(b, (x, BASE, z), BRICKS)
            elif d <= 0:
                h = terrace_y(z)
                for y in range(0, h):
                    put(b, (x, y, z), GROUND_A if y else GROUND_A)
                put(b, (x, h, z), surface_block(x, z))
            else:
                h = rim_height(x, z, d)
                for y in range(0, h + 1):
                    name, props = rim_block(x, y, z, h, d)
                    put(b, (x, y, z), name, props)


def terrace_walls(b):
    """Retaining walls of polished blackstone bricks under each terrace's front kerb, with a stair
    flight (street width) climbing to it. Flight rows run zf..zf+dh-1, one block of rise per row."""
    for (z0, z1, hi) in TERRACES[:-1]:
        lo = terrace_y(z1 + 1)
        dh = hi - lo
        wide = (CX - 5, CX + 5) if hi == 11 else (CX - 3, CX + 3)
        zf = z1
        for x in range(RIM_X0, RIM_X1 + 1):
            for y in range(1, hi):
                put(b, (x, y, zf), BRICKS)
            put(b, (x, hi, zf), KERB)
        for x in range(wide[0], wide[1] + 1):
            for i in range(dh):
                z = zf + i
                for y in range(lo + 1, hi - i):
                    put(b, (x, y, z), BRICKS)
                stair(b, (x, hi - i, z), BRICK_STAIR, 'north')
        for x in (wide[0] - 1, wide[1] + 1):
            for i in range(dh):
                for y in range(lo + 1, hi - i + 2):
                    put(b, (x, y, zf + i), BRICKS)


WALL_PROPS = {'east': 'none', 'north': 'none', 'south': 'none', 'west': 'none', 'up': 'true', 'waterlogged': 'false'}


def rim_path(b):
    """A stair path climbing from the middle terrace up the west rim toward the crest: a ledge cut
    into the slope (the rock above it is cleared; where the rock is lower it is built up)."""
    cells = [(10, 32, 'west'), (9, 32, 'west'), (8, 32, 'west')]
    cells += [(7, z, 'north') for z in range(32, 4, -1)]
    y = 8
    for i, (x, z, facing) in enumerate(cells):
        d = bowl_distance(x, z)
        top = max(rim_height(x, z, max(d, 1)), y)
        if i > 3 and y >= rim_height(x, z, max(d, 1)) + 1 and y >= 30:
            break                                    # reached the crest
        for off in (-1, 0, 1):
            px, pz = (x, z + off) if facing == 'west' else (x + off, z)
            for yy in range(y + 1, min(top + 4, 44)):
                put(b, (px, yy, pz), 'minecraft:air')
            for yy in range(1, y):
                if (px, yy, pz) not in b or b[(px, yy, pz)][0] == 'minecraft:air':
                    put(b, (px, yy, pz), 'minecraft:blackstone')
            stair(b, (px, y, pz), BRICK_STAIR, facing)
        if i % 6 == 5:
            lamp_post(b, x - 2 if facing == 'north' else x, y + 1, z if facing == 'north' else z - 2, height=1)
        y += 1


def lamp_post(b, x, y, z, height=2):
    """A short polished-blackstone-brick post with a lantern on top; y = first post block."""
    for i in range(height):
        put(b, (x, y + i, z), 'minecraft:polished_blackstone_brick_wall', WALL_PROPS)
    put(b, (x, y + height, z), 'minecraft:lantern', {'hanging': 'false', 'waterlogged': 'false'})


def brazier(b, x, y, z, height=2):
    """A lit campfire on a gold-capped blackstone-brick pedestal; y = first pedestal block."""
    for i in range(height):
        put(b, (x, y + i, z), BRICKS)
    put(b, (x, y + height - 1, z), TRIM)
    b[(x, y + height, z)] = ('minecraft:campfire', {'lit': 'true', 'facing': 'north',
                                                     'signal_fire': 'false', 'waterlogged': 'false'}, None)


def central_square(b, cx, cz):
    """The square's large red pillar on a stepped plinth, and four braziers on raised kerbs.
    Built with the ground at y=0 (the caller shifts it onto its terrace)."""
    fill(b, cx - 2, 1, cz - 2, cx + 2, 1, cz + 2, BRICKS)
    for x in range(cx - 3, cx + 4):
        for z in range(cz - 3, cz + 4):
            if max(abs(x - cx), abs(z - cz)) == 3:
                if abs(x - cx) == 3 and abs(z - cz) == 3:
                    slab(b, (x, 1, z), 'minecraft:polished_blackstone_brick_slab')
                elif abs(x - cx) == 3:
                    stair(b, (x, 1, z), BRICK_STAIR, 'west' if x > cx else 'east')
                else:
                    stair(b, (x, 1, z), BRICK_STAIR, 'north' if z > cz else 'south')
    # Deviation: red_concrete, not the brief's red_nether_bricks -- nether brick (luma 26)
    # rendered as a near-black maroon post; canon asks for a large *red* pillar.
    fill(b, cx - 1, 2, cz - 1, cx + 1, 11, cz + 1, 'minecraft:red_concrete')
    fill(b, cx - 1, 2, cz - 1, cx + 1, 2, cz + 1, 'minecraft:polished_blackstone')
    fill(b, cx - 1, 9, cz - 1, cx + 1, 9, cz + 1, TRIM)
    fill(b, cx - 1, 12, cz - 1, cx + 1, 12, cz + 1, TRIM)
    b[(cx, 13, cz)] = ('minecraft:campfire', {'lit': 'true', 'facing': 'north',
                                              'signal_fire': 'false', 'waterlogged': 'false'}, None)
    for x, z in ((cx - 5, cz - 3), (cx + 5, cz - 3), (cx - 5, cz + 3), (cx + 5, cz + 3)):
        put(b, (x, 1, z), BRICKS)
        b[(x, 2, z)] = ('minecraft:campfire', {'lit': 'true', 'facing': 'north',
                                               'signal_fire': 'false', 'waterlogged': 'false'}, None)


def _ring(x0, z0, x1, z1):
    for x in range(x0, x1 + 1):
        yield x, z0
        yield x, z1
    for z in range(z0 + 1, z1):
        yield x0, z
        yield x1, z


def eave(b, x0, z0, x1, z1, y, reach=2, skip=None, tips=False):
    """The eave of a hip roof / skirt roof around the box x0..x1 x z0..z1: an optional flat lip
    `reach` out (reach 2), and a ring of inward-facing stairs one block out, both in the brighter
    brick red so the edge reads. Corner flicks: a top slab, with (tips=True) a gold stair curling up
    and out on it, else a bottom slab stacked on it."""
    skip = skip or (lambda x, z: False)
    if reach == 2:
        xa, xb, za, zb = x0 - 2, x1 + 2, z0 - 2, z1 + 2
        for x, z in _ring(xa, za, xb, zb):
            if skip(x, z):
                continue
            corner = x in (xa, xb) and z in (za, zb)
            near = (x in (xa, xb) and z in (za + 1, zb - 1)) or (z in (za, zb) and x in (xa + 1, xb - 1))
            slab(b, (x, y, z), EDGE_SLAB, 'top' if (corner or near) else 'bottom')
            if corner:
                if tips:                               # the one gold flick at each eave tip
                    facing, shape = TIP_CORNER[(z == za, x == xa)]
                    stair(b, (x, y + 1, z), TIP, facing, shape=shape)
                else:
                    slab(b, (x, y + 1, z), EDGE_SLAB, 'bottom')
    ex0, ez0, ex1, ez1 = x0 - 1, z0 - 1, x1 + 1, z1 + 1
    for x, z in _ring(ex0, ez0, ex1, ez1):
        if skip(x, z):
            continue
        if x in (ex0, ex1) and z in (ez0, ez1):
            if reach == 1:
                slab(b, (x, y, z), EDGE_SLAB, 'top')
                slab(b, (x, y + 1, z), EDGE_SLAB, 'bottom')
            else:
                facing, shape = CORNER[(z == ez0, x == ex0)]
                stair(b, (x, y, z), EDGE_STAIR, facing, shape=shape)
        elif z == ez0:
            stair(b, (x, y, z), EDGE_STAIR, 'south')
        elif z == ez1:
            stair(b, (x, y, z), EDGE_STAIR, 'north')
        elif x == ex0:
            stair(b, (x, y, z), EDGE_STAIR, 'east')
        else:
            stair(b, (x, y, z), EDGE_STAIR, 'west')


def roof(b, x0, z0, x1, z1, y, truncate=None):
    """Rectangular pagoda hip roof: a bright-brick eave with an upturned gold tip at each of its
    4 corners, then red-nether-brick stair courses each one block in and one block up (45 degrees)
    with outer-corner stairs on the hips (red, never gold), closing on a straight gold ridge LINE
    along the long axis whose two ends curl up in gold stairs. The short side must be odd and >= 2 shorter than the long side, so the
    ridge is >= 3 blocks. truncate=n stops after n courses and leaves a flat red top (a skirt roof
    to build the next tier on); it then has no ridge, only the 4 tips."""
    w, d = x1 - x0 + 1, z1 - z0 + 1
    assert min(w, d) % 2 == 1 and abs(w - d) >= 2, 'roof %dx%d needs an odd short side and a >=3 ridge' % (w, d)
    eave(b, x0, z0, x1, z1, y, reach=2, tips=True)
    fill(b, x0, y, z0, x1, y, z1, 'minecraft:red_nether_bricks')   # the roof's base course
    k = 0
    while True:
        ex0, ez0, ex1, ez1 = x0 + k, z0 + k, x1 - k, z1 - k
        yy = y + k + 1
        if ex0 > ex1 or ez0 > ez1:
            break
        if ex0 == ex1 or ez0 == ez1:
            fill(b, ex0, yy, ez0, ex1, yy, ez1, RIDGE)             # the gold ridge line
            if ex0 == ex1:                                          # ridge ends curl up and out
                stair(b, (ex0, yy, ez0 - 1), TIP, 'north')
                stair(b, (ex0, yy, ez1 + 1), TIP, 'south')
            else:
                stair(b, (ex0 - 1, yy, ez0), TIP, 'west')
                stair(b, (ex1 + 1, yy, ez0), TIP, 'east')
            break
        for x, z in _ring(ex0, ez0, ex1, ez1):
            if x in (ex0, ex1) and z in (ez0, ez1):
                facing, shape = CORNER[(z == ez0, x == ex0)]
                stair(b, (x, yy, z), ROOF, facing, shape=shape)    # a red hip
            elif z == ez0:
                stair(b, (x, yy, z), ROOF, 'south')
            elif z == ez1:
                stair(b, (x, yy, z), ROOF, 'north')
            elif x == ex0:
                stair(b, (x, yy, z), ROOF, 'east')
            else:
                stair(b, (x, yy, z), ROOF, 'west')
        if ex1 - ex0 >= 2 and ez1 - ez0 >= 2:
            fill(b, ex0 + 1, yy, ez0 + 1, ex1 - 1, yy, ez1 - 1, 'minecraft:red_nether_bricks')
        k += 1
        if truncate and k == truncate:
            break


def assert_roofs_attached(b):
    """Every roof block must touch another block face-to-face (no floating eave pieces)."""
    roofish = {ROOF, ROOF_SLAB, EDGE_STAIR, EDGE_SLAB, RIDGE, TIP, 'minecraft:red_nether_bricks'}
    bad = []
    for (x, y, z), v in b.items():
        if v[0] not in roofish:
            continue
        if not any(b.get(n, ('minecraft:air',))[0] != 'minecraft:air' for n in
                   ((x + 1, y, z), (x - 1, y, z), (x, y + 1, z), (x, y - 1, z), (x, y, z + 1), (x, y, z - 1))):
            bad.append((x, y, z))
    assert not bad, 'floating roof blocks: %s' % sorted(bad)[:12]


def assert_gold_only_ridge_and_tips(b):
    """Gold cubes (RIDGE) may only be a straight ridge line (>= 3 cells, one axis); the only other
    gold is the TIP stairs (eave corners, ridge ends), each resting on a roof block. No gold cube
    may sit on a hip."""
    gold = {p for p, v in b.items() if v[0] == RIDGE}
    seen, ridges = set(), 0
    for p in sorted(gold):
        if p in seen:
            continue
        comp, stack = [], [p]
        seen.add(p)
        while stack:
            x, y, z = stack.pop()
            comp.append((x, y, z))
            for n in ((x + 1, y, z), (x - 1, y, z), (x, y, z + 1), (x, y, z - 1)):
                if n in gold and n not in seen:
                    seen.add(n)
                    stack.append(n)
        assert len(comp) >= 3 and (len({c[0] for c in comp}) == 1 or len({c[2] for c in comp}) == 1), \
            'gold cube(s) that are not a straight ridge line (a hip?): %s' % sorted(comp)[:6]
        ridges += 1
    tips = 0
    for (x, y, z), v in b.items():
        if v[0] == TIP:
            assert b.get((x, y - 1, z), ('minecraft:air',))[0] != 'minecraft:air', 'floating tip at %s' % ((x, y, z),)
            tips += 1
    return tips, ridges


def pane(b, pos, along_x):
    props = {'east': 'false', 'west': 'false', 'north': 'false', 'south': 'false', 'waterlogged': 'false'}
    if along_x:
        props['east'] = props['west'] = 'true'
    else:
        props['north'] = props['south'] = 'true'
    b[pos] = (WINDOW, props, None)


def pagoda_building(b, x0, z0, w, d, floors, salt, door='south', ladder=None,
                    base_block=BRICKS, truncate=None):
    """A 2-3 storey building: plank floors under tatami, red walls on dark-oak corner posts with a red pillar every 3 blocks, a
    dark timber beam at each floor line and a thin gold band under the eave, windows, and a pagoda roof."""
    x1, z1 = x0 + w - 1, z0 + d - 1
    top = floors * FLOOR_HEIGHT
    lx, lz = ladder or (x1 - 1, z0 + 1)

    for level in range(floors + 1):
        y0 = level * FLOOR_HEIGHT
        fill(b, x0 + 1, y0, z0 + 1, x1 - 1, y0, z1 - 1, FLOOR)
        for x, z in _ring(x0, z0, x1, z1):
            put(b, (x, y0, z), (TRIM if level == floors else TIMBER) if level > 0 else base_block)
        if level == floors:
            break
        for y in range(y0 + 1, y0 + FLOOR_HEIGHT):
            for x, z in _ring(x0, z0, x1, z1):
                if x in (x0, x1) and z in (z0, z1):
                    b[(x, y, z)] = (POST, {'axis': 'y'}, None)
                elif (x - x0) % 3 == 0 and z in (z0, z1) or (z - z0) % 3 == 0 and x in (x0, x1):
                    put(b, (x, y, z), WALL_BASE)       # a red pillar every 3 blocks between the posts
                elif level == 0 and y == 1:
                    put(b, (x, y, z), BRICKS)          # stone footing
                else:
                    put(b, (x, y, z), WALL_RED)
        fill(b, x0 + 1, y0 + 1, z0 + 1, x1 - 1, y0 + 3, z1 - 1, 'minecraft:air')
        # tatami: the field in the majority carpet, a border of the minority one along the
        # walls (mat edging), rather than a one-block scatter that reads as camouflage
        field, edge = TATAMI[0][0], TATAMI[1][0]
        for x in range(x0 + 1, x1):
            for z in range(z0 + 1, z1):
                border = x in (x0 + 1, x1 - 1) or z in (z0 + 1, z1 - 1)
                put(b, (x, y0 + 1, z), edge if border else field)
        # windows: a pair on every face at eye height (the ground floor's door face excepted)
        wy = y0 + 2
        for x in (x0 + 2, x1 - 2):
            for z in (z0, z1):
                if not (level == 0 and ((door == 'south' and z == z1) or (door == 'north' and z == z0))) \
                        and (x - x0) % 3:
                    pane(b, (x, wy, z), True)
        for z in (z0 + 2, z1 - 2):
            for x in (x0, x1):
                if (z - z0) % 3:
                    pane(b, (x, wy, z), False)

    # ladder up the inside of the back wall (the one it touches), through every upper floor
    lfacing = 'south' if lz == z0 + 1 else 'north'
    for y in range(1, top - FLOOR_HEIGHT + 2):
        b[(lx, y, lz)] = ('minecraft:ladder', {'facing': lfacing, 'waterlogged': 'false'}, None)

    roof(b, x0, z0, x1, z1, top + 1, truncate=truncate)

    if door is None:
        return None
    door_x = (x0 + x1) // 2
    dz = z1 if door == 'south' else z0
    fill(b, door_x, 1, dz, door_x, 2, dz, 'minecraft:air')
    return door_x, dz


FLAME = [  # 7 wide x 6 tall, top row first: R red, O orange, Y yellow, . panel
    '...Y...',
    '...O...',
    '.Y.R.Y.',
    '.O.R.O.',
    '.RRYRR.',
    '..RYR..',
]


def flame_mural(b, cx, zf):
    """The Fire Nation insignia: a three-tongued flame in red/orange/yellow concrete on a
    polished-blackstone panel, over the academy door on the south face (plane z = zf)."""
    colour = {'R': 'minecraft:red_concrete', 'O': 'minecraft:orange_concrete',
              'Y': 'minecraft:yellow_concrete', '.': 'minecraft:polished_blackstone'}
    for row, line in enumerate(FLAME):
        for col, ch in enumerate(line):
            put(b, (cx - 3 + col, 8 - row, zf), colour[ch])


def fire_lord_portrait_entity(x, y, z, facing_byte):
    # Expected and harmless: placing the template logs a vanilla ERROR "Hanging entity at invalid
    # position". The template-local TileX/Y/Z below are corrected by Entity#moveTo when
    # StructureTemplate places the entity into the world. Leave it.
    return {
        'pos': ('list', 'double', [('double', x + 0.5), ('double', y + 0.5), ('double', z + 0.5)]),
        'blockPos': ('list', 'int', [('int', x), ('int', y), ('int', z)]),
        'nbt': ('compound', {
            'id': ('string', 'minecraft:item_frame'),
            'Facing': ('byte', facing_byte),
            'TileX': ('int', x), 'TileY': ('int', y), 'TileZ': ('int', z),
            'Item': ('compound', {
                'id': ('string', 'avatarbending:fire_lord_portrait'),
                'Count': ('byte', 1),
            }),
            'ItemRotation': ('byte', 0),
            'ItemDropChance': ('float', 1.0),
        }),
    }


def pagoda_tower(b, cx, cz):
    """A slim four-tier pagoda: bodies 7/5/5/3x5, three blocks per tier, a skirt eave with
    upturned corners on each of the lower tiers and a gold-ridged hip roof on top."""
    sizes = [(3, 3), (2, 2), (2, 2), (1, 2)]    # half-widths (x, z)
    for t, (hx, hz) in enumerate(sizes):
        x0, x1, z0, z1 = cx - hx, cx + hx, cz - hz, cz + hz
        fy = 3 * t
        fill(b, x0, fy, z0, x1, fy, z1, FLOOR)
        for x, z in _ring(x0, z0, x1, z1):
            put(b, (x, fy, z), TIMBER if t else BRICKS)
            for y in (fy + 1, fy + 2):
                if x in (x0, x1) and z in (z0, z1):
                    b[(x, y, z)] = (POST, {'axis': 'y'}, None)
                else:
                    put(b, (x, y, z), WALL_BASE if (t == 0 and y == 1) else WALL_RED)
        fill(b, x0 + 1, fy + 1, z0 + 1, x1 - 1, fy + 2, z1 - 1, 'minecraft:air')
        for x, z, ax in ((cx, z0, True), (cx, z1, True), (x0, cz, False), (x1, cz, False)):
            if not (t == 0 and z == z0 and x == cx):
                pane(b, (x, fy + 2, z), ax)
        fill(b, x0, fy + 3, z0, x1, fy + 3, z1, FLOOR)
        for x, z in _ring(x0, z0, x1, z1):
            put(b, (x, fy + 3, z), TIMBER)
        if t < len(sizes) - 1:
            eave(b, x0, z0, x1, z1, fy + 3, reach=1)
    fill(b, cx, 1, cz - 3, cx, 2, cz - 3, 'minecraft:air')  # door, north face
    roof(b, cx - 1, cz - 2, cx + 1, cz + 2, 13)
    put(b, (cx, 16, cz), 'minecraft:lantern', {'hanging': 'false', 'waterlogged': 'false'})


def palace_keep(b, entities):
    """The palace: the academy (awakening trial site) is its great hall. Two storeys under a wide
    skirt roof with a porch of red pillars, a second tier on the flat top of that skirt with a
    gold-ridged hip roof, the flame mural over the grand door."""
    x0, z0, w, d = 24, 14, 17, 11
    x1, z1 = x0 + w - 1, z0 + d - 1
    pagoda_building(b, x0, z0, w, d, 2, salt=50, door='south', ladder=(x1 - 1, z0 + 1), truncate=2)
    cx, cz = x0 + w // 2, z0 + d // 2
    for x in range(cx - 1, cx + 2):                      # the brazier's raised dais
        for z in range(cz - 1, cz + 2):
            slab(b, (x, 1, z), 'minecraft:polished_blackstone_brick_slab')
    put(b, (cx, 1, cz), 'avatarbending:awakening_brazier')
    chest(b, (x0 + 1, 1, z0 + 2), 'east', NOVICE_LOOT)
    fill(b, cx - 1, 1, z1, cx + 1, 2, z1, 'minecraft:air')   # grand door, 3 wide
    eave(b, x0, z0, x1, z1, FLOOR_HEIGHT, reach=1,
         skip=lambda x, z: z > z1 and abs(x - cx) <= 3)      # skirt roof at the storey line
    flame_mural(b, cx, z1)
    entities.append(fire_lord_portrait_entity(cx, 2, z0 + 1, 3))  # Facing 3 = south
    # porch: red pillars under the front eave (the mural stays clear)
    for x in (x0 - 2, x0 + 1, x0 + 4, x1 - 4, x1 - 1, x1 + 2):
        put(b, (x, 1, z1 + 2), 'minecraft:polished_blackstone')
        fill(b, x, 2, z1 + 2, x, 7, z1 + 2, 'minecraft:red_concrete')
        put(b, (x, 8, z1 + 2), TRIM)
    for x in (cx - 5, cx + 5):
        b[(x, 8, z1 + 2)] = ('minecraft:lantern', {'hanging': 'true', 'waterlogged': 'false'}, None)
    # second tier: sits on the flat top of the skirt roof (y = 4 storeys*2 + 1 eave + 2 courses)
    top_y = 2 * FLOOR_HEIGHT + 1 + 2
    tier2 = {}
    pagoda_building(tier2, x0 + 2, z0 + 2, w - 4, d - 4, 1, salt=51, door=None,
                    base_block='minecraft:red_nether_bricks', ladder=(x0 + 3, z0 + 3))
    b.update(shift(tier2, top_y))
    return top_y + FLOOR_HEIGHT + 1 + 5      # y of the finished ridge (relative to the palace floor)


def shift(part, dy):
    return {(x, y + dy, z): v for (x, y, z), v in part.items()}


def shift_entity(e, dy):
    e['pos'][2][1] = ('double', e['pos'][2][1][1] + dy)
    e['blockPos'][2][1] = ('int', e['blockPos'][2][1][1] + dy)
    e['nbt'][1]['TileY'] = ('int', e['nbt'][1]['TileY'][1] + dy)


def _merge(b, part, claimed, what):
    """Merge one building into the town, refusing to let two buildings share an above-ground
    cell (overlapping eaves would silently overwrite each other)."""
    clash = sorted(p for p in part if p[1] > 0 and p in claimed)
    if clash:
        raise SystemExit('%s overlaps an earlier building at %s' % (what, clash[:5]))
    claimed.update(p for p in part if p[1] > 0)
    b.update(part)


# (x0, z0, w, d, floors, terrace surface y, door): every roof's short side is odd and the ridge >= 3
HOUSES = [
    (12, 29, 9, 7, 2, 7, 'south'),     # T2 west, two storeys
    (44, 29, 9, 7, 1, 7, 'south'),     # T2 east, one storey
    (44, 40, 9, 7, 1, 4, 'south'),     # T1 east, one storey
    (11, 49, 5, 7, 1, 1, 'south'),     # T0 west, one storey
    (49, 49, 5, 7, 1, 1, 'south'),     # T0 east, one storey
]
PAGODA = (22, 43, 4)                   # T1 west: centre x, z, terrace y
WINGS = [(12, 14, 7, 11), (46, 14, 7, 11)]   # palace wings x0, z0, w, d (floors 2, on the top terrace)
PLAZA = (CX, 54)                       # the central square, on the lowest terrace


def gate(b):
    """The south gate in the rim: two red-and-gold pillars and a lintel with a small tiled roof."""
    z0, z1 = RIM_Z1 + 2, RIM_Z1 + 3
    for xs in ((CX - GATE_HALF - 2, CX - GATE_HALF - 1), (CX + GATE_HALF + 1, CX + GATE_HALF + 2)):
        for x in xs:
            for z in (z0, z1):
                put(b, (x, 2, z), 'minecraft:polished_blackstone')
                fill(b, x, 3, z, x, 9, z, 'minecraft:red_concrete')
                put(b, (x, 6, z), TRIM)
                put(b, (x, 10, z), TRIM)
    for x in range(CX - GATE_HALF - 2, CX + GATE_HALF + 3):
        for z in (z0, z1):
            put(b, (x, 10, z), 'minecraft:red_concrete')
            put(b, (x, 9, z), 'minecraft:red_concrete')
    for x in range(CX - GATE_HALF - 3, CX + GATE_HALF + 4):
        for z in (z0, z1):
            slab(b, (x, 11, z), EDGE_SLAB, 'bottom')
    for x in (CX - 2, CX + 2):
        b[(x, 8, z0)] = ('minecraft:lantern', {'hanging': 'true', 'waterlogged': 'false'}, None)
    for sx in (-1, 1):                   # lit braziers just inside the gate
        brazier(b, CX + sx * (GATE_HALF + 2), 2, RIM_Z1 - 1, height=2)


def build():
    b = {}
    entities = []
    claimed = set()
    crater(b)
    terrace_walls(b)
    rim_path(b)
    square = {}
    central_square(square, *PLAZA)
    _merge(b, shift(square, BASE), claimed, 'central square')
    for x0, z0, w, d, floors, ty, door in HOUSES:
        part = {}
        pagoda_building(part, x0, z0, w, d, floors, 0, door=door,
                        ladder=(x0 + 1, z0 + 1) if door == 'south' else (x0 + 1, z0 + d - 2))
        _merge(b, shift(part, ty), claimed, 'house at %d,%d' % (x0, z0))
    for x0, z0, w, d in WINGS:
        part = {}
        pagoda_building(part, x0, z0, w, d, 2, 0, door='south', ladder=(x0 + 1, z0 + 1))
        _merge(b, shift(part, 11), claimed, 'wing at %d,%d' % (x0, z0))
    part, ents = {}, []
    ridge_rel = palace_keep(part, ents)
    for e in ents:
        shift_entity(e, 11)
    entities += ents
    _merge(b, shift(part, 11), claimed, 'palace')
    part = {}
    pagoda_tower(part, PAGODA[0], PAGODA[1])
    _merge(b, shift(part, PAGODA[2]), claimed, 'pagoda tower')
    gate(b)
    lights(b)
    palace_ridge = 11 + ridge_rel
    assert_roofs_attached(b)
    tips, ridges = assert_gold_only_ridge_and_tips(b)
    roofs = len(HOUSES) + len(WINGS) + 3          # +palace skirt roof, palace tier 2, tower top
    assert tips == 4 * roofs + 2 * (roofs - 1), (tips, roofs)   # 4 corner tips per roof + 2 ridge ends
    assert ridges == roofs - 1, (ridges, roofs)   # every roof but the truncated skirt has a ridge
    # the crater rim must stand well above the tallest roof at the back (north): per column x behind
    # the palace, the crest within z 0..8 is at least 6 above the palace ridge
    def col_top(x, z):
        return max(y for y in range(48) if (x, y, z) in b)
    crest_back = min(max(col_top(x, z) for z in range(0, 9)) for x in range(20, 45))
    assert crest_back >= palace_ridge + 6, 'rim at the back only %d vs roof %d' % (crest_back, palace_ridge)
    print('palace ridge y', palace_ridge, 'back rim crest min', crest_back, 'tips', tips, 'ridges', ridges)
    assert max(p[0] for p in b) == SIZE - 1 and max(p[2] for p in b) == SIZE - 1
    assert max(p[1] for p in b) <= 47
    return b, entities


def lights(b):
    """Lanterns and braziers: flight cheeks, lamp posts along the main street, palace braziers."""
    for (z0, z1, hi) in TERRACES[:-1]:
        lo = terrace_y(z1 + 1)
        if hi == 11:
            for x in (CX - 6, CX + 6):
                brazier(b, x, hi + 2, z1, height=2)
            continue
        for x in (CX - 4, CX + 4):
            lamp_post(b, x, hi + 2, z1, height=1)
    for x in (CX - 4, CX + 4):                  # along the street on each terrace
        for z in (33, 43, 21):
            y = terrace_y(z)
            lamp_post(b, x, y + 1, z)
    for x in (CX - 4, CX + 4):
        lamp_post(b, x, 12, 17)


def crop(b, entities, x0, z0, x1, z1):
    """Sub-template of one building (plus a margin), shifted to the origin, for close renders."""
    sub = {}
    for (x, y, z), v in b.items():
        if x0 <= x <= x1 and z0 <= z <= z1:
            sub[(x - x0, y, z - z0)] = v
    return sub


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--crops', help='also write palace/house sub-templates here (renders only)')
    args = ap.parse_args()
    b, entities = build()
    write_nbt(OUT, build_template(b, entities))
    size = [max(p[i] for p in b) + 1 for i in range(3)]
    print('wrote', OUT, '-', len(b), 'blocks,', len(entities), 'entities, size', size)
    if args.crops:
        os.makedirs(args.crops, exist_ok=True)
        for name, box in (('caldera_palace', (10, 8, 54, 34)),
                          ('caldera_house', (40, 26, 56, 50)),
                          ('caldera_tower', (16, 36, 28, 50))):
            path = os.path.join(args.crops, name + '.nbt')
            write_nbt(path, build_template(crop(b, entities, *box)))
            print('wrote', path)


if __name__ == '__main__':
    main()
