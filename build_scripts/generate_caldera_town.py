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
STREET = [('minecraft:polished_blackstone_bricks', 9), ('minecraft:cracked_polished_blackstone_bricks', 1)]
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
# Round-2: red tile roof (red nether brick) with a gold ridge; no brown dark-oak pyramid.
ROOF = 'minecraft:red_nether_brick_stairs'
ROOF_SLAB = 'minecraft:red_nether_brick_slab'
EAVE_SLAB = 'minecraft:red_nether_brick_slab'      # the eave lip
EAVE_STAIR = 'minecraft:red_nether_brick_stairs'
EDGE_STAIR = 'minecraft:mangrove_stairs'              # brighter eave-edge row
EDGE_SLAB = 'minecraft:mangrove_slab'
RIDGE = 'minecraft:yellow_terracotta'              # gold ridge line
WINDOW = 'minecraft:glass_pane'

SIZE = 41
CENTER = (20, 0, 20)
FLOOR_HEIGHT = 4

# stair shapes for a hip roof's four corners, keyed by (north?, west?): the stair keeps the
# quarter of its top that points inward.  Rule: outer_right keeps facing + clockwise(facing).
CORNER = {
    (True, True): ('south', 'outer_left'),    # NW corner keeps SE
    (True, False): ('south', 'outer_right'),  # NE corner keeps SW
    (False, True): ('north', 'outer_right'),  # SW corner keeps NE
    (False, False): ('north', 'outer_left'),  # SE corner keeps NW
}


# Height note (not a bug): the town may look like it "sits 1 block high" against the surrounding
# terrain. That is JigsawPlacement applying StructurePoolElement#getGroundLevelDelta() (= 1), the
# vanilla village convention that lifts a template's y=0 slab to stand on the heightmap's top
# surface. data/avatarbending/worldgen/structure/caldera_town.json's start_height stays at 0.
def ground_block(x, z, salt=0):
    """Blackstone with polished_blackstone in 3x3 patches: same hue, no one-block chessboard."""
    return GROUND_B if noise(x // 3, 0, z // 3, salt) < 0.35 else GROUND_A


def ground_and_paths(b):
    cx, _, cz = CENTER
    for x in range(SIZE):
        for z in range(SIZE):
            put(b, (x, 0, z), ground_block(x, z))
    for r in range(0, 21):
        for w in (-1, 0, 1):
            for x, z in ((cx + r, cz + w), (cx - r, cz + w), (cx + w, cz + r), (cx + w, cz - r)):
                fill_tex(b, x, 0, z, x, 0, z, PATH, salt=1)
    fill_tex(b, cx - 5, 0, cz - 5, cx + 5, 0, cz + 5, PATH, salt=5)


def terrace(b, x0, z0, x1, z1, top, front_steps=None):
    """A raised platform (cells y=1..top) of blackstone with a polished_blackstone_bricks
    retaining edge. front_steps = (xa, xb): a stair flight down the south face (+z)."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            edge = x in (x0, x1) or z in (z0, z1)
            for y in range(1, top + 1):
                if edge:
                    put(b, (x, y, z), 'minecraft:polished_blackstone_bricks')
                elif y < top:
                    put(b, (x, y, z), 'minecraft:blackstone')
                else:
                    put(b, (x, y, z), ground_block(x, z, salt=3))
    if front_steps and top == 2:
        xa, xb = front_steps
        for x in range(xa, xb + 1):
            put(b, (x, 1, z1 + 1), 'minecraft:polished_blackstone_bricks')
            stair(b, (x, 2, z1 + 1), 'minecraft:polished_blackstone_brick_stairs', 'north')
            stair(b, (x, 1, z1 + 2), 'minecraft:polished_blackstone_brick_stairs', 'north')
            fill_tex(b, x, top, z1, x, top, z1, PATH, salt=8)


def walk(b, x, z0, z1):
    """A one-wide paved walk from a door to its street."""
    if z0 > z1:
        return
    fill_tex(b, x, 0, z0, x, 0, z1, PATH, salt=6)


def central_square(b):
    """The square's large red pillar on a stepped plinth, and four braziers on raised kerbs."""
    cx, _, cz = CENTER
    fill(b, cx - 2, 1, cz - 2, cx + 2, 1, cz + 2, 'minecraft:polished_blackstone_bricks')
    for x in range(cx - 3, cx + 4):
        for z in range(cz - 3, cz + 4):
            if max(abs(x - cx), abs(z - cz)) == 3:
                if abs(x - cx) == 3 and abs(z - cz) == 3:
                    slab(b, (x, 1, z), 'minecraft:polished_blackstone_brick_slab')
                elif abs(x - cx) == 3:
                    stair(b, (x, 1, z), 'minecraft:polished_blackstone_brick_stairs',
                          'west' if x > cx else 'east')
                else:
                    stair(b, (x, 1, z), 'minecraft:polished_blackstone_brick_stairs',
                          'north' if z > cz else 'south')
    # Deviation: red_concrete, not the brief's red_nether_bricks -- nether brick (luma 26)
    # rendered as a near-black maroon post; canon asks for a large *red* pillar.
    fill(b, cx - 1, 2, cz - 1, cx + 1, 11, cz + 1, 'minecraft:red_concrete')
    fill(b, cx - 1, 2, cz - 1, cx + 1, 2, cz + 1, 'minecraft:polished_blackstone')
    fill(b, cx - 1, 9, cz - 1, cx + 1, 9, cz + 1, TRIM)
    fill(b, cx - 1, 12, cz - 1, cx + 1, 12, cz + 1, TRIM)
    b[(cx, 13, cz)] = ('minecraft:campfire', {'lit': 'true', 'facing': 'north',
                                              'signal_fire': 'false', 'waterlogged': 'false'}, None)
    for dx in (-5, 5):
        for dz in (-5, 5):
            x, z = cx + dx, cz + dz
            put(b, (x, 1, z), 'minecraft:polished_blackstone_bricks')
            b[(x, 2, z)] = ('minecraft:campfire', {'lit': 'true', 'facing': 'north',
                                                   'signal_fire': 'false', 'waterlogged': 'false'}, None)


def _ring(x0, z0, x1, z1):
    for x in range(x0, x1 + 1):
        yield x, z0
        yield x, z1
    for z in range(z0 + 1, z1):
        yield x0, z
        yield x1, z


def eave(b, x0, z0, x1, z1, y, reach=2, skip=None):
    """The eave of a hip roof / skirt roof around the box x0..x1 x z0..z1: an optional flat lip
    `reach` out (reach 2), and a ring of inward-facing stairs one block out, both in the brighter
    brick red so the edge reads. Corner flicks: a top slab with a bottom slab stacked on it."""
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


def roof(b, x0, z0, x1, z1, y):
    """Pagoda hip roof: bright-brick eave, then red-nether-brick stair courses each one block
    in and one block up (45 degrees), gold hip lines down every corner, closing on a gold ridge."""
    eave(b, x0, z0, x1, z1, y, reach=2)
    k = 0
    while True:
        ex0, ez0, ex1, ez1 = x0 + k, z0 + k, x1 - k, z1 - k
        yy = y + k + 1
        if ex0 > ex1 or ez0 > ez1:
            break
        if ex0 == ex1 or ez0 == ez1:
            fill(b, ex0, yy, ez0, ex1, yy, ez1, RIDGE)
            break
        for x, z in _ring(ex0, ez0, ex1, ez1):
            if x in (ex0, ex1) and z in (ez0, ez1):
                put(b, (x, yy, z), RIDGE)          # the gold hip line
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


def assert_roofs_attached(b):
    """Every roof block must touch another block face-to-face (no floating eave pieces)."""
    roofish = {ROOF, ROOF_SLAB, EDGE_STAIR, EDGE_SLAB, RIDGE, 'minecraft:red_nether_bricks'}
    bad = []
    for (x, y, z), v in b.items():
        if v[0] not in roofish:
            continue
        if not any(b.get(n, ('minecraft:air',))[0] != 'minecraft:air' for n in
                   ((x + 1, y, z), (x - 1, y, z), (x, y + 1, z), (x, y - 1, z), (x, y, z + 1), (x, y, z - 1))):
            bad.append((x, y, z))
    assert not bad, 'floating roof blocks: %s' % sorted(bad)[:12]


def pane(b, pos, along_x):
    props = {'east': 'false', 'west': 'false', 'north': 'false', 'south': 'false', 'waterlogged': 'false'}
    if along_x:
        props['east'] = props['west'] = 'true'
    else:
        props['north'] = props['south'] = 'true'
    b[pos] = (WINDOW, props, None)


def pagoda_building(b, x0, z0, w, d, floors, salt, door='south', ladder=None):
    """A 2-3 storey building: plank floors under tatami, red walls on dark-oak corner posts, a
    white plaster band and gold trim course at each floor line, windows, and a pagoda roof."""
    x1, z1 = x0 + w - 1, z0 + d - 1
    top = floors * FLOOR_HEIGHT
    lx, lz = ladder or (x1 - 1, z0 + 1)

    for level in range(floors + 1):
        y0 = level * FLOOR_HEIGHT
        fill(b, x0 + 1, y0, z0 + 1, x1 - 1, y0, z1 - 1, FLOOR)
        for x, z in _ring(x0, z0, x1, z1):
            put(b, (x, y0, z), TRIM if level > 0 else 'minecraft:polished_blackstone_bricks')
        if level == floors:
            break
        for y in range(y0 + 1, y0 + FLOOR_HEIGHT):
            for x, z in _ring(x0, z0, x1, z1):
                if x in (x0, x1) and z in (z0, z1):
                    b[(x, y, z)] = (POST, {'axis': 'y'}, None)
                elif y == y0 + FLOOR_HEIGHT - 1 and level < floors - 1:
                    put(b, (x, y, z), WALL_WHITE)  # plaster band under the next floor
                elif level == 0 and y == 1:
                    put(b, (x, y, z), WALL_BASE)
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
                if not (level == 0 and ((door == 'south' and z == z1) or (door == 'north' and z == z0))):
                    pane(b, (x, wy, z), True)
        for z in (z0 + 2, z1 - 2):
            for x in (x0, x1):
                pane(b, (x, wy, z), False)

    # ladder up the inside of the back wall (the one it touches), through every upper floor
    lfacing = 'south' if lz == z0 + 1 else 'north'
    for y in range(1, top - FLOOR_HEIGHT + 2):
        b[(lx, y, lz)] = ('minecraft:ladder', {'facing': lfacing, 'waterlogged': 'false'}, None)

    roof(b, x0, z0, x1, z1, top + 1)

    door_x = (x0 + x1) // 2
    dz = z1 if door == 'south' else z0
    fill(b, door_x, 1, dz, door_x, 2, dz, 'minecraft:air')
    return door_x, dz


def academy(b, x0, z0, entities):
    """The larger academy building: the awakening trial site, plus a Novice scroll chest."""
    w, d, floors = 9, 11, 2
    x1, z1 = x0 + w - 1, z0 + d - 1
    pagoda_building(b, x0, z0, w, d, floors, salt=50, door='south', ladder=(x1 - 1, z0 + 1))
    cx, cz = x0 + w // 2, z0 + d // 2
    # the brazier stands on a raised blackstone dais so it reads as the room's focus
    for x in range(cx - 1, cx + 2):
        for z in range(cz - 1, cz + 2):
            slab(b, (x, 1, z), 'minecraft:polished_blackstone_brick_slab')
    put(b, (cx, 1, cz), 'avatarbending:awakening_brazier')
    chest(b, (x0 + 1, 1, z0 + 2), 'east', NOVICE_LOOT)
    # second roof tier: a skirt roof around the storey line, left open over the entrance so the
    # mural above the door stays visible
    eave(b, x0, z0, x1, z1, FLOOR_HEIGHT, reach=1,
         skip=lambda x, z: z > z1 and abs(x - cx) <= 3)
    flame_mural(b, cx, z1)
    # the Fire Lord portrait, framed on the north wall facing the door: the first thing you see
    entities.append(fire_lord_portrait_entity(cx, 2, z0 + 1, 3))  # Facing 3 = south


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


def pagoda_tower(b, cx, cz):
    """A slim four-tier pagoda: bodies 7/5/5/3 wide, three blocks per tier, a skirt eave with
    upturned corners on each of the lower tiers and a gold-ridged hip roof with a finial."""
    sizes = [7, 5, 5, 3]
    for t, s in enumerate(sizes):
        h = s // 2
        x0, x1, z0, z1 = cx - h, cx + h, cz - h, cz + h
        fy = 3 * t
        fill(b, x0, fy, z0, x1, fy, z1, FLOOR)
        for x, z in _ring(x0, z0, x1, z1):
            put(b, (x, fy, z), TRIM if t else 'minecraft:polished_blackstone_bricks')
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
            put(b, (x, fy + 3, z), TRIM)
        if t < len(sizes) - 1:
            eave(b, x0, z0, x1, z1, fy + 3, reach=1)
    fill(b, cx, 1, cz - 3, cx, 2, cz - 3, 'minecraft:air')  # door, north face
    roof(b, cx - 1, cz - 1, cx + 1, cz + 1, 13)
    put(b, (cx, 16, cz), TRIM)  # finial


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


ACADEMY = (15, 2)
HOUSES = [
    # (x0, z0, w, d, floors, salt, door)
    # four houses, one per quadrant off the central square (the brief's layout)
    (4, 3, 7, 7, 2, 10, 'south'),
    (30, 3, 7, 7, 2, 11, 'south'),
    (4, 31, 7, 7, 2, 12, 'north'),
    (30, 31, 7, 7, 2, 13, 'north'),
    # Deviation (render-driven): a narrow three-storey tower-house in each wedge, fronting the
    # east-west street. With only the brief's four houses the textured render read as an empty
    # ash field; canon says these towns build "vertically, not horizontally". The corner houses
    # sit two blocks further out than the brief's so the towers' eaves clear theirs.
    (8, 12, 5, 5, 3, 14, 'south'),
    (28, 12, 5, 5, 3, 15, 'south'),
    (28, 24, 5, 5, 3, 17, 'north'),
]


def _merge(b, part, claimed, what):
    """Merge one building into the town, refusing to let two buildings share an above-ground
    cell (overlapping eaves would silently overwrite each other)."""
    clash = sorted(p for p in part if p[1] > 0 and p in claimed)
    if clash:
        raise SystemExit('%s overlaps an earlier building at %s' % (what, clash[:5]))
    claimed.update(p for p in part if p[1] > 0)
    b.update(part)


PAGODA = (10, 25)  # centre; replaces the south-west tower-house


def shift(part, dy):
    return {(x, y + dy, z): v for (x, y, z), v in part.items()}


def shift_entity(e, dy):
    e['pos'][2][1] = ('double', e['pos'][2][1][1] + dy)
    e['blockPos'][2][1] = ('int', e['blockPos'][2][1][1] + dy)
    e['nbt'][1]['TileY'] = ('int', e['nbt'][1]['TileY'][1] + dy)


def build():
    b = {}
    entities = []
    claimed = set()
    ground_and_paths(b)
    # Round-2 terracing: the north houses stand one block up on wing terraces, the academy two
    # blocks up on its own platform with a stair flight down to the main street.
    terrace(b, 0, 0, 12, 11, 1)
    terrace(b, 28, 0, 40, 11, 1)
    terrace(b, 13, 0, 25, 14, 2, front_steps=(18, 22))
    square = {}
    central_square(square)
    _merge(b, square, claimed, 'central square')
    for x0, z0, w, d, floors, salt, door in HOUSES:
        part = {}
        door_x, dz = pagoda_building(part, x0, z0, w, d, floors, salt, door=door,
                                     ladder=(x0 + 1, z0 + 1) if door == 'south' else (x0 + 1, z0 + d - 2))
        dy = 1 if z0 < 12 else 0
        _merge(b, shift(part, dy), claimed, 'house at %d,%d' % (x0, z0))
        if door == 'south':
            for z in range(dz + 1, 12):
                put(b, (door_x, dy, z), STREET[0][0])
            if dy:
                stair(b, (door_x, 1, 12), 'minecraft:polished_blackstone_brick_stairs', 'north')
                walk(b, door_x, 13, CENTER[2] - 2)
            else:
                walk(b, door_x, dz + 1, CENTER[2] - 2)
        else:
            walk(b, door_x, CENTER[2] + 2, dz - 1)
    part = {}
    ents = []
    academy(part, ACADEMY[0], ACADEMY[1], ents)
    for e in ents:
        shift_entity(e, 2)
    entities += ents
    _merge(b, shift(part, 2), claimed, 'academy')
    part = {}
    pagoda_tower(part, *PAGODA)
    _merge(b, part, claimed, 'pagoda tower')
    assert_roofs_attached(b)
    assert max(p[1] for p in b) == 16 and max(p[0] for p in b) == 40 and max(p[2] for p in b) == 40
    return b, entities


def crop(b, entities, x0, z0, x1, z1):
    """Sub-template of one building (plus a margin), shifted to the origin, for close renders."""
    sub = {}
    for (x, y, z), v in b.items():
        if x0 <= x <= x1 and z0 <= z <= z1:
            sub[(x - x0, y, z - z0)] = v
    return sub


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--crops', help='also write academy/house sub-templates here (renders only)')
    args = ap.parse_args()
    b, entities = build()
    write_nbt(OUT, build_template(b, entities))
    print('wrote', OUT, '-', len(b), 'blocks,', len(entities), 'entities')
    if args.crops:
        os.makedirs(args.crops, exist_ok=True)
        ax, az = ACADEMY
        for name, box in (('caldera_academy', (ax - 3, az - 2, ax + 11, az + 14)),
                          ('caldera_house', (1, 28, 13, 40)),
                          ('caldera_tower', (5, 21, 15, 31))):
            path = os.path.join(args.crops, name + '.nbt')
            write_nbt(path, build_template(crop(b, entities, *box)))
            print('wrote', path)


if __name__ == '__main__':
    main()
