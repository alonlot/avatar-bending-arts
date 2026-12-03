"""Sun Warrior Ruins: the rare, ancient Fire Nation site.

Canon (Fire spec section 3): a stone metropolis overgrown with vines, modelled on Mesopotamian
ziggurats and Mayan/Aztec ruins -- deliberately unlike the modern nation. Contains the primary
ziggurat with a dragon mural, a courtyard with a red gem and a ground calendar, the sunstone
chamber (the Dancing Dragon trial: 20 statues, 20 pressure foot-pads, a rising pedestal), the
Eternal Flame chamber atop the pyramid, and the Sun-Blessed Peak (two facing platforms with
dragon caves, joined by a bridge).

    python build_scripts/generate_sun_warrior_ruins.py [--crops DIR]

--crops also writes chamber-only / ziggurat-only / peak-only sub-templates to DIR, so the
textured renderer (which always frames a template's own centre and cuts at its middle) can look
into each interior up close. They are for renders and are never committed.

LAYOUT (template-local; x east, z south, y up; size 96 x 43 x 61, asserted below)
  y = 8  (GROUND_Y)  the courtyard / plaza paving layer = ground level; you walk on it at y = 9.
  y = 0..7           solid foundation (stone), so the box terrain adaptation (beard_box, see
                     below) never leaves a void under the ruins; the sunstone chamber and its corridor are carved out of
                     it. Chamber floor layer y=0 (you stand at y=1), ceiling y=6.
  Ziggurat           north of the courtyard: a broad stepped pyramid of weathered stone, six 2-high tiers
                     (half-widths 22/19/16/13/10/7: 3 back per side, 2 at the front), each ledge edged by a
                     dark blackstone capstone line, a 9-wide straight stair of stair blocks up the whole south
                     face with parapet-and-ramp balustrades, a flat-roofed temple house on the summit (y=20)
                     round the Eternal Flame chest. The two dragon murals (Ran red, Shaw gold) are freestanding
                     relief walls at the far west and east sides of the plaza (x=6 / x=42), facing the stair axis.
  Courtyard          south of the ziggurat, centred (24, 46): red gem plinth + ground calendar.
                     The sunstone chamber lies directly beneath it.
  Descent            a 3-wide stairwell in the plaza east of the courtyard (gate arch at its
                     head) leads down to a corridor holding the glue-geyser trap, and on to the
                     chamber's east door.
  Jungle valley      everything that is not paved way (the courtyard, the plaza in front of the stair,
                     the processional ways, the lanes to the caves), pool or building is rolling jungle
                     ground at varied height with dense canopy (2x2-trunk giants, leaf mounds, ferns,
                     vines); four small stepped temple mounds sit half-buried in it.
  Sun-Blessed Peak   two dark volcanic mountains (basalt, blackstone, tuff, deepslate; a few terracotta
                     strata at the base) behind the lagoons, rising to the top of the template; in front
                     of them two plinths with paved platforms joined by a stone bridge; each plinth has a
                     dragon cave at ground level facing the gap.

start_height LEDGER (verified against the decompiled Minecraft source, not recalled; the same
numbers are re-checked against the real 1.20.1 classes by the GameTest
FireWorldGameTests#sunWarriorRuinsCourtyardLandsAtGrade, which runs JigsawStructure ->
JigsawPlacement against the test world's chunk generator):
  JigsawStructure#findGenerationPoint
      startPos = (chunk min x, start_height.absolute = -8, chunk min z)
  JigsawPlacement#addPieces (no start jigsaw name, so the piece origin = startPos)
      piece.minY            = -8                   (template y=0)
      H                     = getFirstFreeHeight(centre, WORLD_SURFACE_WG) = topSolidY + 1
      k                     = startPos.y + H       = -8 + topSolidY + 1
      l                     = piece.minY + piece.getGroundLevelDelta()      (delta = 1, the
                               vanilla village convention, Ruling R20)    = -7
      piece.move(0, k - l, 0)  =>  piece.minY' = -8 + (k - l) = k - 1       = topSolidY - 8
  So template y=0 lands at topSolidY - 8 and template y=8 (the courtyard paving layer) lands on
  topSolidY: flush with the top block of the sampled surface, with the walking surface (y=9) level
  with the first free block. That is the +1 ground-level-delta already accounted for: with
  absolute 0 a template's y=0 would be the surface block (this is why Caldera Town, whose y=0 is
  its ground slab, uses 0 and sits flush; it is NOT 1 block high). Absolute -8 therefore stands.
  Also verified: JigsawStructure's codec rejects max_distance_from_center + 12 > 128 for every
  terrain adaptation except none (the check is a switch: NONE adds 0, BURY / BEARD_THIN /
  BEARD_BOX add 12, read from the 1.20.1 bytecode), so the brief's 120 would have failed to
  load; the JSON uses 112 (112 + 12 = 124). The jigsaw bounding box the start reports is
  inflated by 12; the piece's own box is the template footprint.

TERRAIN ADAPTATION: beard_box (Ruling R25; it was beard_thin). The Beardifier only edits terrain
  around a piece's solid part, and beard_thin's ground line is the piece's ground-level delta,
  i.e. template y=1 (the bottom of the foundation), not the courtyard at y=8. So at courtyard
  level it did nothing: on uneven badlands a hill rising above the courtyard simply entombed the
  plaza and the ruins read as a plinth in a slope. beard_box excavates the terrain across the
  whole footprint down to the piece's box, so hills are cut away to the courtyard grade (and
  the foundation fills any dip). Cost: a sheer cut edge where a hill meets the footprint; the
  flat GameTest world cannot show either effect. Only the JSON changed: the nbt content is
  untouched by this decision.
  The sampled surface is the template box centre (48, 30) -- one point; on uneven badlands the
  ruins sit level at that height and the 8-deep foundation fills any shortfall below.

Deviations from the Plan 1E Task 7 brief's script (each found by reading the blockstate rules or
in the textured render; see task-7-report.md):
  * OUT is data/avatarbending/structures/ (plural, Ruling R2); loot is loot_tables/chests/.
  * The draft's corridor/stairs were geometrically broken (stairs outside the carved volume,
    floor/ceiling arithmetic off, tripwire not on the corridor path). Every ascent here comes
    from one helper, ascend(), that carves 3 blocks of headroom above each stair and places the
    stair facing UP the slope; a BFS self-check (walkable()) proves the courtyard connects to the
    sunstone chamber, the Eternal Flame chest, both peak platforms and both caves.
  * Pads and pedestal stand ON the chamber floor (floor y=0, pads/pedestal at y=1), never
    written over it (a pad at floor level would be a pit). 20 pads, step 0..19 once each,
    numbered clockwise from north at radius 6; statue i stands directly outward of pad i.
  * The draft's tripwire had a 'facing' property (tripwire has none) and its hooks were
    unattached: real properties are used (hooks facing each other with attached=true, wire
    attached=true / disarmed=false / north+south connected), the dispenser touches a hook
    (weak power 15 reaches it; TripWireHookBlock#getSignal), its Items are a lingering potion of
    slowness. One trap only (the brief's stated deviation); the dispenser holds 4 potions.
  * Vines: accents only (clusters of 1-3 hanging cells on ~2% of wall faces), each attached
    to a full block in the direction of its property; no solid green skin.
  * The Eternal Flame shrine burns a campfire (orange flame), not the draft's soul campfire.
  * Gravity blocks (sand, gravel, *_concrete_powder) appear in no palette.
  * The sunstone chamber's statue poses are this mod's own filling-in: canon gives no pose list,
    only "twenty statues each showing one step of the form" (master spec section 4 deviation).
  * Peak platforms/caves/bridge, plus the dragon altar at the bridge centre (lane-fire: the Ran/Shaw rite).
"""
import argparse
import math
import os
from collections import deque

from nbt_writer import build_template, write_nbt, fill, fill_tex, put, stair, slab, chest, noise, tex

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'data', 'avatarbending', 'structures',
                   'sun_warrior_ruins.nbt')

SIZE = (96, 43, 61)          # asserted against the built template; mirrored by FireWorldGameTests
GROUND_Y = 8                 # courtyard paving layer; the structure JSON's start_height puts it at grade
STAND_Y = GROUND_Y + 1

FLAME_LOOT = 'avatarbending:chests/eternal_flame_chamber'
ADEPT_LOOT = 'avatarbending:chests/sun_warrior_adept'   # file arrives with Task 8; empty until then

# Production constants the self-check mirrors (the GameTest reads the real ones):
# DancingDragonTrial.SEARCH_RADIUS = 12 (x, z), SEARCH_RADIUS_Y = 4.
TRIAL_RADIUS_XZ = 12
TRIAL_RADIUS_Y = 4

AIR = 'minecraft:air'

# Palettes. All within roughly a 40 luma spread of one hue family; none contains a gravity block.
STONE = [('minecraft:stone_bricks', 4), ('minecraft:mossy_stone_bricks', 3),
         ('minecraft:cracked_stone_bricks', 2), ('minecraft:cobblestone', 1)]
PAVE = [('minecraft:stone_bricks', 4), ('minecraft:mossy_stone_bricks', 2),
        ('minecraft:cracked_stone_bricks', 2)]
MURAL_FIELD = [('minecraft:cracked_stone_bricks', 5), ('minecraft:stone_bricks', 1)]
MURAL_FIGURE = [('minecraft:deepslate_bricks', 4), ('minecraft:cracked_deepslate_bricks', 1)]
# the pyramid: weathered stone, mossy low down, a little andesite; no orange
PYR = [('minecraft:stone_bricks', 5), ('minecraft:mossy_stone_bricks', 4), ('minecraft:cracked_stone_bricks', 3),
       ('minecraft:andesite', 1)]

# --- footprint -------------------------------------------------------------------------------
PLAZA_RECTS = [(0, 0, 49, 60), (50, 14, 95, 50)]   # (x0, z0, x1, z1) paved + foundation

CX = 24
ZIG_CZ = 17
N_TIERS, TIER_H = 6, 2                    # six 2-high tiers: the summit stays at y=20 (the flame chest cannot move)
# the pyramid grows by WIDTH: a 45-wide base whose tiers step in 3 per side (half-widths 22, 19, 16, 13, 10, 7), 2 at the
# front (so the 1:1 central stair meets every ledge corner) and 1 at the back; every ledge edge carries a dark capstone.
TIERS = [(22 - 3 * k, TIER_H) for k in range(N_TIERS)]   # (half-width in x, height)
FRONT0 = 16                                # the base tier's front (south) face is ZIG_CZ + 16, then 2 less per tier
ZIG_TOP = GROUND_Y + N_TIERS * TIER_H                  # y of the summit's top layer (20)
COURT = (24, 46)                          # courtyard / chamber centre (x, z)
CH_HALF = 11                              # chamber interior half-width (walls at 12)
PAD_R, STATUE_R = 6, 10
CORR_X0, CORR_X1 = 37, 44                 # flat corridor
STAIR_X0, STAIR_N = 45, 8                 # descent stair: x = 45..52, y = 1..8
TRAP_X = 40
CORR_Z = COURT[1]                         # corridor axis z=46, interior z 45..47
TOWERS = [(62, 32, +1), (86, 32, -1)]     # (cx, cz, inner face direction)


# ===========================================================================================
# helpers
# ===========================================================================================
def cardinal_toward(dx, dz):
    """Dominant cardinal direction of a vector, as (dx, dz)."""
    if abs(dx) >= abs(dz):
        return (1 if dx > 0 else -1, 0)
    return (0, 1 if dz > 0 else -1)


FACING = {(0, -1): 'north', (0, 1): 'south', (1, 0): 'east', (-1, 0): 'west'}
OPPOSITE = {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east'}
DELTA = {v: k for k, v in FACING.items()}


def carve(b, x0, y0, z0, x1, y1, z1):
    fill(b, x0, y0, z0, x1, y1, z1, AIR)


def ascend(b, start, direction, steps, width, name='minecraft:stone_brick_stairs'):
    """A straight staircase that really climbs.

    Step m stands at start + m*direction, one block higher per step, `width` cells wide across
    the direction of travel. Every step first has 3 cells of headroom carved above it (so the
    stair works whether it runs over open ground or is cut into a solid mass), and the stair is
    placed facing the direction of ascent (Minecraft's `facing` is the way the high back points,
    i.e. up the slope; the textured render confirms).
    Returns the list of stair cells.
    """
    dx, dz = direction
    facing = FACING[direction]
    half = width // 2
    cells = []
    for m in range(steps):
        x, y, z = start[0] + dx * m, start[1] + m, start[2] + dz * m
        for o in range(-half, half + 1):
            cx_, cz_ = x + abs(dz) * o, z + abs(dx) * o
            cells.append((cx_, y, cz_))
    for (x, y, z) in cells:
        for k in (1, 2, 3):
            put(b, (x, y + k, z), AIR)
    for (x, y, z) in cells:
        stair(b, (x, y, z), name, facing)
    return cells


def place_walls(b, name, cells):
    """Stone-brick wall posts with their side connections set (a wall's sides are only
    computed on a neighbour update, which worldgen never runs)."""
    cellset = set(cells)
    for (x, y, z) in cells:
        props = {'up': 'true', 'waterlogged': 'false'}
        for facing, (dx, dz) in DELTA.items():
            props[facing] = 'low' if (x + dx, y, z + dz) in cellset else 'none'
        b[(x, y, z)] = (name, props, None)


def vine_state(attach):
    """attach: the direction FROM the vine cell TO the solid block it hangs on."""
    return ('minecraft:vine', {attach: 'true'}, None)


# ===========================================================================================
# the build
# ===========================================================================================
def foundation(b):
    """Solid stone from y=2 (y=0..1 only under the chamber/corridor) to y=7, paving at y=8.

    Beard_thin terrain adaptation carves air above the template's ground-level line wherever a
    cell is not listed, so every cell the ruins stand on is listed here rather than left to the
    terrain; the chamber and corridor are then carved out of it."""
    for (x0, z0, x1, z1) in PLAZA_RECTS:
        fill_tex(b, x0, 2, z0, x1, GROUND_Y - 1, z1, STONE, salt=11)
        fill_tex(b, x0, GROUND_Y, z0, x1, GROUND_Y, z1, PAVE, salt=12)
    ch = CH_HALF + 1
    fill_tex(b, COURT[0] - ch, 0, COURT[1] - ch, COURT[0] + ch, GROUND_Y - 1, COURT[1] + ch, STONE, salt=13)
    fill_tex(b, CORR_X0, 0, CORR_Z - 4, STAIR_X0 + STAIR_N + 1, GROUND_Y - 1, CORR_Z + 4, STONE, salt=14)


def courtyard(b):
    """The ground calendar: concentric rings and twelve month spokes in the paving, a red-gem
    plinth at the centre."""
    cx, cz = COURT
    for x in range(cx - 13, cx + 14):
        for z in range(cz - 13, cz + 14):
            dx, dz = x - cx, z - cz
            r = math.hypot(dx, dz)
            if r > 12.4:
                continue
            block = tex(PAVE, x, GROUND_Y, z, 12)
            ang = math.degrees(math.atan2(dz, dx)) % 360
            # distance from the nearest of 12 spokes, in blocks
            spoke = min(abs(((ang - k * 30 + 180) % 360) - 180) for k in range(12)) * math.pi / 180 * r
            if 11.4 <= r <= 12.4 or 4.0 <= r < 5.0:
                block = 'minecraft:polished_andesite'
            elif r >= 5.0 and spoke < 0.5 and r < 11.4:
                block = 'minecraft:andesite'
            elif 8.0 <= r < 8.8:
                block = 'minecraft:andesite'
            if (r > 6.5 and not (abs(dx) <= 3 and dz < 0) and vn(x, 3, z, 5.0, 690) > 0.47
                    and not (dz > 0 and abs(dx) <= 2 and r > 11)):      # grass and moss break the disc; the stair path stays
                block = GRASS if vn(x, 4, z, 3.5, 691) < 0.55 else MOSS
                if block == MOSS and noise(x, 5, z, 692) < 0.6:
                    b[(x, GROUND_Y + 1, z)] = (MOSS_CARPET, None, None)
                elif block == GRASS and noise(x, 6, z, 693) < 0.2:
                    b[(x, GROUND_Y + 1, z)] = ('minecraft:fern', None, None)
            put(b, (x, GROUND_Y, z), block)
    # red gem: a stepped plinth with a faceted red crystal
    fill(b, cx - 1, GROUND_Y + 1, cz - 1, cx + 1, GROUND_Y + 1, cz + 1, 'minecraft:polished_blackstone_bricks')
    put(b, (cx, GROUND_Y + 2, cz), 'minecraft:chiseled_stone_bricks')
    gem = 'minecraft:red_stained_glass'
    plus = [(0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)]
    square = [(dx, dz) for dx in (-1, 0, 1) for dz in (-1, 0, 1)]
    for dy, pts in ((3, [(0, 0)]), (4, plus), (5, square), (6, plus), (7, [(0, 0)])):   # an octahedron
        for dx, dz in pts:
            put(b, (cx + dx, GROUND_Y + dy, cz + dz), gem)
    for dx, dz in ((1, 1), (1, -1), (-1, 1), (-1, -1)):
        put(b, (cx + dx, GROUND_Y + 1 + 1, cz + dz), 'minecraft:chiseled_stone_bricks')


def tier_box(k):
    """x0, x1, z0, z1 of tier k (0 = base). The front (south, stair side) and the sides recede 2 per
    tier, the back only 1: a steeper rear and a long 1:1 stair up the front, like a Mesoamerican
    temple-pyramid."""
    half = TIERS[k][0]
    return CX - half, CX + half, ZIG_CZ - (11 - k), ZIG_CZ + FRONT0 - 2 * k


CAP = [('minecraft:deepslate_tiles', 4), ('minecraft:cracked_deepslate_tiles', 2), ('minecraft:cobbled_deepslate', 2),
       ('minecraft:mossy_cobblestone', 1)]      # weathered dark edges, darker than the tier faces but not black


def ziggurat(b):
    """A broad stepped pyramid of weathered stone: six 2-high tiers (y 9..20), a 45-wide base, every tier set
    back 3 blocks at the sides and 2 at the front, each ledge edged by a dark polished-blackstone capstone line
    so the tiers read from the plaza; one long 9-wide stair of stair blocks straight up the south face (1:1, so it
    climbs one block per row and meets every ledge corner) with a parapet-and-ramp balustrade down both flanks."""
    y = GROUND_Y + 1
    for k in range(N_TIERS):
        x0, x1, z0, z1 = tier_box(k)
        fill_tex(b, x0, y, z0, x1, y + TIER_H - 1, z1, PYR, salt=100 + k, ground=y if k < 2 else None)
        top = y + TIER_H - 1
        for x in range(x0, x1 + 1):                      # the dark capstone line on the ledge edge
            for z in (z0, z1):
                put(b, (x, top, z), tex(CAP, x, top, z, 101))
        for z in range(z0, z1 + 1):
            for x in (x0, x1):
                put(b, (x, top, z), tex(CAP, x, top, z, 101))
        for x in range(x0 + 2, x1 - 1, 5):               # a chiseled boss in the face below the capstone, every 5th
            put(b, (x, top - 1, z1), 'minecraft:chiseled_stone_bricks')
        y += TIER_H
    # summit parapet (not across the stair)
    half = TIERS[-1][0]
    front = ZIG_CZ + FRONT0 - 2 * (N_TIERS - 1)
    rim = []
    for x in range(CX - half, CX + half + 1):
        for z in range(ZIG_CZ - (11 - (N_TIERS - 1)), front + 1):
            if x in (CX - half, CX + half) or z in (ZIG_CZ - 6, front):
                if z == front and abs(x - CX) <= STAIR_HALF + 2:
                    continue
                rim.append((x, ZIG_TOP + 1, z))
    place_walls(b, 'minecraft:stone_brick_wall', rim)
    # the central stair, up the south face: 12 steps, 9 wide, from the plaza (z=34) to the summit edge (z=23)
    start_z = ZIG_CZ + FRONT0 + 1
    cells = ascend(b, (CX, GROUND_Y + 1, start_z), (0, -1), 2 * N_TIERS, 2 * STAIR_HALF + 1)
    for (x, y, z) in cells:                              # break the uniform grey sheet: mossy, rough and andesite treads
        n = noise(x, y, z, 125)
        name = ('minecraft:mossy_stone_brick_stairs' if n < 0.27 else 'minecraft:cobblestone_stairs' if n < 0.34
                else 'minecraft:andesite_stairs' if n < 0.40 else None)
        if name:
            stair(b, (x, y, z), name, 'north')
    # balustrades: per flank an inner parapet (one block above the tread, dark-capped) and an outer ramp of stair blocks
    for m in range(2 * N_TIERS):
        z, ys = start_z - m, GROUND_Y + 1 + m
        for side in (-1, +1):
            xi, xo = CX + side * (STAIR_HALF + 1), CX + side * (STAIR_HALF + 2)
            for yy in range(GROUND_Y + 1, ys + 1):
                put(b, (xi, yy, z), tex(PYR, xi, yy, z, 120))
            put(b, (xi, ys + 1, z), tex(CAP, xi, ys + 1, z, 121))
            if noise(xi, ys, z, 126) < 0.45:
                b[(xi, ys + 2, z)] = (MOSS_CARPET, None, None)
            for yy in range(GROUND_Y + 1, ys):
                put(b, (xo, yy, z), tex(PYR, xo, yy, z, 122))
            stair(b, (xo, ys, z), 'minecraft:mossy_stone_brick_stairs', 'north')
    # the foot of the stair: a dark threshold step across the plaza end
    for x in range(CX - STAIR_HALF - 2, CX + STAIR_HALF + 3):
        put(b, (x, GROUND_Y, start_z + 1), tex(CAP, x, GROUND_Y, start_z + 1, 123))


HOUSE = [('minecraft:stone_bricks', 5), ('minecraft:mossy_stone_bricks', 2), ('minecraft:cracked_stone_bricks', 3)]


def shrine(b):
    """The temple house on the summit: a flat-roofed rectangular stone house (9 wide x 8 deep, interior
    7 x 6), a chiseled frieze, corner pilasters, a dark 3-wide doorway in the south wall and an
    overhanging roof with a lit brazier. The Eternal Flame chamber inside is unchanged: the chest
    against the north wall, the blackstone altar and flame, four lanterns."""
    top = ZIG_TOP
    x0, x1, z0, z1 = CX - 4, CX + 4, ZIG_CZ - 3, ZIG_CZ + 4
    fill_tex(b, x0, top + 1, z0, x1, top + 3, z1, HOUSE, salt=300)
    carve(b, x0 + 1, top + 1, z0 + 1, x1 - 1, top + 3, z1 - 1)
    fill(b, x0, top + 3, z0, x1, top + 3, z1, 'minecraft:chiseled_stone_bricks')          # frieze band
    carve(b, x0 + 1, top + 3, z0 + 1, x1 - 1, top + 3, z1 - 1)
    for px in (x0, x1):                                                                    # corner pilasters
        for pz in (z0, z1):
            fill(b, px, top + 1, pz, px, top + 2, pz, 'minecraft:polished_andesite')
    carve(b, CX - 1, top + 1, z1, CX + 1, top + 2, z1)                                     # dark doorway
    for dx in (-2, 2):
        fill(b, CX + dx, top + 1, z1, CX + dx, top + 2, z1, 'minecraft:polished_blackstone_bricks')
    for dx, name in ((-2, 'yellow'), (-1, 'red'), (0, 'yellow'), (1, 'red'), (2, 'yellow')):    # red and gold lintel
        put(b, (CX + dx, top + 3, z1), 'minecraft:%s_terracotta' % name)
    # flat roof with a 1-block overhang, a slab lip and the roof brazier
    fill(b, x0 - 1, top + 4, z0 - 1, x1 + 1, top + 4, z1 + 1, 'minecraft:stone_bricks')
    for x in range(x0 - 1, x1 + 2):
        for z in range(z0 - 1, z1 + 2):
            if x in (x0 - 1, x1 + 1) or z in (z0 - 1, z1 + 1):
                slab(b, (x, top + 5, z), 'minecraft:stone_brick_slab')
    # a stepped roof line: a 5x5 setback of stairs rising inward round a 3x3 stone course, the brazier on top
    fill(b, CX - 1, top + 5, ZIG_CZ - 1, CX + 1, top + 5, ZIG_CZ + 1, 'minecraft:stone_bricks')
    for i in range(-2, 3):
        stair(b, (CX + i, top + 5, ZIG_CZ + 2), 'minecraft:stone_brick_stairs', 'north')
        stair(b, (CX + i, top + 5, ZIG_CZ - 2), 'minecraft:stone_brick_stairs', 'south')
    for j in (-1, 0, 1):
        stair(b, (CX + 2, top + 5, ZIG_CZ + j), 'minecraft:stone_brick_stairs', 'west')
        stair(b, (CX - 2, top + 5, ZIG_CZ + j), 'minecraft:stone_brick_stairs', 'east')
    put(b, (CX, top + 5, ZIG_CZ), 'minecraft:polished_blackstone_bricks')
    b[(CX, top + 6, ZIG_CZ)] = ('minecraft:campfire', {'lit': 'true', 'facing': 'north',
                                                     'signal_fire': 'false', 'waterlogged': 'false'}, None)
    # altar + flame, lanterns, the chest against the north wall (cannot move: (CX, top+1, ZIG_CZ-2))
    put(b, (CX, top + 1, ZIG_CZ), 'minecraft:polished_blackstone_bricks')
    b[(CX, top + 2, ZIG_CZ)] = ('minecraft:campfire', {'lit': 'true', 'facing': 'north',
                                                     'signal_fire': 'false', 'waterlogged': 'false'}, None)
    for dx, dz in ((-2, -2), (2, -2), (-2, 2), (2, 2)):
        b[(CX + dx, top + 1, ZIG_CZ + dz)] = ('minecraft:lantern', {'hanging': 'false', 'waterlogged': 'false'}, None)
    chest(b, (CX, top + 1, z0 + 1), 'south', FLAME_LOOT)



# Two dragons, one per panel, each a 16 wide x 11 tall pixel grid (row 0 = TOP) drawn facing EAST
# (head on the right); the east panel is the mirror image so both heads look at the central stair.
#   B body   L belly (lighter)   A mane / horn / whisker / flame   K eye   T fang / claw   . field
DRAGON = """
.......A.A.A.A..
......AABBBBBBA.
.....ABBBBBKBBBB
...AABBBBBBBT.T.
..BBBBBBBLL.....
.BBBB..BLLLLTLT.
.BBL.......A..A.
..BBLBBBBBBBAAA.
...T.T.LLLL..A..
""".strip().split('\n')
PANEL_W, PANEL_H = 16, 9
# Ran (red, west panel) and Shaw (gold, east panel): glyph -> terracotta
RAN = {'B': 'minecraft:red_terracotta', 'L': 'minecraft:orange_terracotta', 'A': 'minecraft:yellow_terracotta',
       'K': 'minecraft:black_terracotta', 'T': 'minecraft:white_terracotta'}
SHAW = {'B': 'minecraft:yellow_terracotta', 'L': 'minecraft:white_terracotta', 'A': 'minecraft:orange_terracotta',
        'K': 'minecraft:black_terracotta', 'T': 'minecraft:white_terracotta'}
MURAL_BG = 'minecraft:polished_deepslate'      # dark lacquer ground: red and gold read against it
STAIR_HALF = 4                                 # the central stair is 9 wide: x = CX-4 .. CX+4


def dragon_ascii():
    return '\n'.join(DRAGON)


WALLS = [(6, +1), (42, -1)]                    # (face x, +1: faces east / -1: faces west): the far west and east flanks
WALL_Z0, WALL_Z1 = 37, 54                      # pilaster to pilaster: 16 interior columns between


def on_wall(x, z):
    """True on a mural wall's body or in its front apron."""
    return WALL_Z0 - 1 <= z <= WALL_Z1 + 1 and (2 <= x <= 11 or 37 <= x <= 46)


def mural(b):
    """Two dragons, Ran (red) and Shaw (gold), as freestanding relief walls at the far sides of the plaza, each
    turned to face the stair axis and kept clear of the pyramid, so every tier of it stays in view.

    A wall is 4 deep, a framed 16 x 9 panel of smooth deepslate under a chiseled cornice with a stepped cap: a
    coiled dragon filling the panel with horns, whiskers, open jaw with fangs, a dark eye, a lighter belly, legs with
    claws and a flame at the tail tip. Pixel art: edit DRAGON above. Both heads point north, toward the pyramid."""
    y_lo = GROUND_Y + 1
    y_top = y_lo + PANEL_H                      # cornice row
    for xf, d in WALLS:
        xb = xf - 3 * d                         # the back of the body
        lo, hi = min(xf, xb), max(xf, xb)
        z0, z1 = WALL_Z0, WALL_Z1
        fill_tex(b, lo, y_lo, z0, hi, y_top, z1, STONE, salt=210 + d)
        fill_tex(b, min(xf - d, xb), y_top + 1, z0 + 1, max(xf - d, xb), y_top + 1, z1 - 1, STONE, salt=212 + d)
        for z in range(z0 + 1, z1):                                     # slab coping on the cap
            if z % 3:
                slab(b, (xf - d, y_top + 2, z), 'minecraft:stone_brick_slab')
        for fz in (z0, z1):                                            # pilasters with a dark cap
            fill(b, xf, y_lo, fz, xf, y_top, fz, 'minecraft:chiseled_stone_bricks')
            put(b, (xf, y_top + 1, fz), 'minecraft:polished_blackstone_bricks')
        fill(b, xf, y_top, z0, xf, y_top, z1, 'minecraft:chiseled_stone_bricks')    # cornice
        for z in range(z0 + 1, z1):
            for y in range(y_lo, y_lo + PANEL_H):
                put(b, (xf, y, z), MURAL_BG)
        palette = RAN if d > 0 else SHAW
        for row, line in enumerate(DRAGON):
            assert len(line) == PANEL_W
            for col, ch in enumerate(line):
                if ch == '.':
                    continue
                put(b, (xf, y_top - 1 - row, z1 - 1 - col), palette[ch])      # col 0 (the tail) at the south end


def sunstone_chamber(b):
    """Twenty statues on an outer ring, twenty foot-pads on an inner ring, one lowered pedestal
    at the centre. Step i is at angle -90 + 18*i degrees (north, then clockwise); statue i
    stands directly outward of pad i."""
    cx, cz = COURT
    carve(b, cx - CH_HALF, 1, cz - CH_HALF, cx + CH_HALF, 6, cz + CH_HALF)   # y=6: head room for the 6-tall statues
    # floor inlay: a pale sun disc round the pedestal, a polished ring under the pads
    for x in range(cx - CH_HALF, cx + CH_HALF + 1):
        for z in range(cz - CH_HALF, cz + CH_HALF + 1):
            r = math.hypot(x - cx, z - cz)
            if r < 3.6:
                put(b, (x, 0, z), 'minecraft:smooth_stone')
            elif 5.2 <= r <= 6.9:
                put(b, (x, 0, z), 'minecraft:polished_andesite')
    # pedestal and pads stand ON the floor layer (y=0): they live at y=1
    b[(cx, 1, cz)] = ('avatarbending:rising_pedestal', {'raised': 'false'}, None)
    pads, statues = [], []
    for i in range(20):
        a = math.radians(-90 + 18 * i)
        pad = (cx + round(PAD_R * math.cos(a)), 1, cz + round(PAD_R * math.sin(a)))
        spot = (cx + round(STATUE_R * math.cos(a)), 1, cz + round(STATUE_R * math.sin(a)))
        pads.append(pad)
        statues.append(spot)
        b[pad] = ('avatarbending:dragon_step_plate', {'step': str(i), 'powered': 'false'}, None)
    assert len(set(pads)) == 20, 'two pads collide on the ring'
    assert len(set(statues)) == 20, 'two statues collide on the ring'
    place_statues(b, statues, cx, cz)
    # four hanging lanterns near the centre
    for dx, dz in ((-3, -3), (3, -3), (-3, 3), (3, 3)):
        b[(cx + dx, 6, cz + dz)] = ('minecraft:lantern', {'hanging': 'true', 'waterlogged': 'false'}, None)
    # the Adept scroll chest (loot file arrives with Task 8): by the east door, air above
    chest(b, (cx + CH_HALF, 1, cz - 5), 'west', ADEPT_LOOT)
    return pads, statues


STATUE_BODY = 'minecraft:orange_terracotta'
HEADS = ['minecraft:red_terracotta', 'minecraft:yellow_terracotta']
# offsets are (tangent, inward, y); +tangent = the statue's left. Hip (0,0,2) is always there.
# (centre leg column present?, extra leg cells)
LEGS = [
    (True, []),                                                       # feet together
    (False, [(1, 0, 1), (1, 0, 2), (-1, 0, 1), (-1, 0, 2)]),          # wide stance
    (True, [(0, 1, 2), (0, 2, 2)]),                                   # kick forward
    (False, [(1, 0, 1), (1, 0, 2), (-1, 0, 2), (-2, 0, 2)]),          # side kick
]
ARMS = [
    [(1, 0, 4), (-1, 0, 4)],                                          # both out (a T)
    [(1, 0, 4), (1, 0, 5), (-1, 0, 4)],                               # left up, right out
    [(-1, 0, 4), (-1, 0, 5), (1, 0, 4)],                              # right up, left out
    [(1, 0, 4), (1, 0, 5), (-1, 0, 4), (-1, 0, 5)],                   # both up
    [(0, 1, 4), (0, 2, 4), (1, 0, 3)],                                # reach forward, hand on hip
    [(1, 0, 3), (-1, 0, 3)],                                          # hands on hips
    [(-1, 0, 4), (-1, 0, 5), (0, 1, 4)],                              # one up, one forward
]


def statue_cells(sx, sz, cx, cz, i):
    """(body cells, limb cells): a 6-tall dancer in orange terracotta with a distinct head on a
    1-wide neck, legs and arms in a pose that varies with i."""
    inward = cardinal_toward(cx - sx, cz - sz)
    tangent = (-inward[1], inward[0])

    def at(t, f, y):
        return (sx + tangent[0] * t + inward[0] * f, y, sz + tangent[1] * t + inward[1] * f)
    centre_leg, extra = LEGS[i % 4]
    body = {at(0, 0, 2): STATUE_BODY, at(0, 0, 3): STATUE_BODY, at(0, 0, 4): STATUE_BODY,
            at(0, 0, 5): STATUE_BODY,                       # neck, 1 wide
            at(0, 0, 6): HEADS[i % 2]}
    if centre_leg:
        body[at(0, 0, 1)] = STATUE_BODY
    limbs = {at(t, f, y): STATUE_BODY for t, f, y in extra + ARMS[(i * 3 + i // 4) % len(ARMS)]}
    return body, limbs, at(0, -1, 6)


def place_statues(b, spots, cx, cz):
    """Statues never touch: a limb cell is dropped if any cell of another statue lies within one
    block of it (horizontally, same or adjacent height), so there is always an air gap."""
    cells = [statue_cells(sx, sz, cx, cz, i) for i, (sx, _, sz) in enumerate(spots)]
    for i, (body, limbs, lamp) in enumerate(cells):
        others = [c for j, (bd, lb, _) in enumerate(cells) if j != i for c in list(bd) + list(lb)]
        for pos, block in body.items():
            put(b, pos, block)
        for pos, block in limbs.items():
            if any(abs(pos[0] - o[0]) <= 1 and abs(pos[2] - o[2]) <= 1 and abs(pos[1] - o[1]) <= 1
                   for o in others):
                continue
            put(b, pos, block)
        b[lamp] = ('minecraft:lantern', {'hanging': 'true', 'waterlogged': 'false'}, None)


def descent(b):
    """Door, corridor with the glue-geyser trap, and the stairwell up to the plaza, gated by a
    small arch. All of it is carved out of the solid foundation."""
    cx, cz = COURT
    door_x = cx + CH_HALF + 1                                 # east wall x=36
    # door through the east wall and the flat corridor (interior 3 wide, 3 high)
    carve(b, door_x, 1, CORR_Z - 1, CORR_X1, 3, CORR_Z + 1)
    # the stairwell: first stair at x=45 (y=1), last at x=52 (y=8 = ground layer)
    ascend(b, (STAIR_X0, 1, CORR_Z), (1, 0), STAIR_N, 3)
    # gate arch over the stairwell head: two pillars and a lintel (clear of the 3-wide trench)
    gx = STAIR_X0 + 6
    for z in (CORR_Z - 2, CORR_Z + 2):
        fill(b, gx, GROUND_Y + 1, z, gx, GROUND_Y + 4, z, 'minecraft:chiseled_stone_bricks')
    fill(b, gx, GROUND_Y + 5, CORR_Z - 2, gx, GROUND_Y + 5, CORR_Z + 2, 'minecraft:stone_bricks')
    # door jambs
    for z in (CORR_Z - 2, CORR_Z + 2):
        fill(b, door_x, 1, z, door_x, 3, z, 'minecraft:chiseled_stone_bricks')
    glue_geyser_trap(b)


def glue_geyser_trap(b):
    """The corridor's one representative trap (Plan 1E Task 7's stated scope deviation).

    Redstone logic, read from TripWireHookBlock / TripWireBlock / DispenserBlock:
      * a hook's `facing` points toward the string (it is mounted on the block behind it), so the
        two hooks face each other across the corridor;
      * the string is the tripwire between them (attached, not disarmed, connected along z);
      * crossing it powers both hooks (powered=true: getSignal = 15 to every neighbour), and a
        dispenser touching a hook reads that as an ordinary redstone signal and fires;
      * the dispenser sits directly above the north hook, facing into the corridor, and holds
        lingering potions of slowness: the glue geyser. Hooks are mounted on solid wall blocks.
    """
    x, y = TRAP_X, 1
    zn, zs = CORR_Z - 2, CORR_Z + 2            # hook cells (corridor walls); string between
    b[(x, y, zn)] = ('minecraft:tripwire_hook', {'facing': 'south', 'attached': 'true', 'powered': 'false'}, None)
    b[(x, y, zs)] = ('minecraft:tripwire_hook', {'facing': 'north', 'attached': 'true', 'powered': 'false'}, None)
    for z in range(zn + 1, zs):
        b[(x, y, z)] = ('minecraft:tripwire', {
            'north': 'true', 'south': 'true', 'east': 'false', 'west': 'false',
            'attached': 'true', 'powered': 'false', 'disarmed': 'false'}, None)
    b[(x, y + 1, zn)] = ('minecraft:dispenser', {'facing': 'south', 'triggered': 'false'}, {
        'id': 'minecraft:dispenser',
        'Items': ('list', 'compound', [('compound', {
            'Slot': ('byte', 0), 'Count': ('byte', 4),
            'id': ('string', 'minecraft:lingering_potion'),
            'tag': ('compound', {'Potion': ('string', 'minecraft:slowness')}),
        })]),
    })


def vn(x, y, z, scale, salt):
    """Smooth 3D value noise (0..1): trilinear blend of hashed lattice points."""
    fx, fy, fz = x / scale, y / scale, z / scale
    ix, iy, iz = math.floor(fx), math.floor(fy), math.floor(fz)
    tx, ty, tz = fx - ix, fy - iy, fz - iz
    tx, ty, tz = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty), tz * tz * (3 - 2 * tz)
    def lerp(a, b_, t):
        return a + (b_ - a) * t
    c = [[[noise(ix + i, iy + j, iz + k, salt) for k in (0, 1)] for j in (0, 1)] for i in (0, 1)]
    return lerp(lerp(lerp(c[0][0][0], c[1][0][0], tx), lerp(c[0][1][0], c[1][1][0], tx), ty),
                lerp(lerp(c[0][0][1], c[1][0][1], tx), lerp(c[0][1][1], c[1][1][1], tx), ty), tz)


def basin(b):
    """The water basin the crags stand in: a lagoon along the north half of the peaks' plaza, one
    block of water sunk into the paving (the foundation is solid below), a mossy kerb all round,
    lily pads. The cave porches and the lanes to them (z >= 29) stay on dry paving."""
    water = ('minecraft:water', {'level': '0'}, None)
    wet = set()
    for x in range(53, 94):
        for z in range(15, 28):
            pool = min(((x - cx) / 12.0) ** 2 + ((z - 21.0) / 6.4) ** 2 for cx in (62, 86))
            channel = 71 <= x <= 77 and 18 <= z <= 24
            if (pool + 0.25 * (vn(x, 0, z, 3.0, 664) - 0.5) <= 1.0) or channel:
                wet.add((x, z))
    for (x, z) in wet:
        b[(x, GROUND_Y, z)] = water
    for (x, z) in sorted({(x + dx, z + dz) for (x, z) in wet for dx in (-1, 0, 1) for dz in (-1, 0, 1)} - wet):
        if 50 <= x <= 95 and 14 <= z <= 50:
            put(b, (x, GROUND_Y, z), 'minecraft:mossy_cobblestone' if noise(x, 0, z, 661) < 0.6
                else 'minecraft:mossy_stone_bricks')
    for (x, z) in sorted(wet):
        if noise(x, 0, z, 660) < 0.07:
            put(b, (x, GROUND_Y + 1, z), 'minecraft:lily_pad')
    return wet

LEAF = ('minecraft:jungle_leaves', {'persistent': 'true', 'distance': '1', 'waterlogged': 'false'}, None)
GRASS, MOSS, MOSS_CARPET = 'minecraft:grass_block', 'minecraft:moss_block', 'minecraft:moss_carpet'
STONE_NAMES = {n for n, _ in STONE} | {n for n, _ in PAVE} | {n for n, _ in PYR}

WET = set()      # the pool cells, set by basin() and read by the mountains and the jungle


def volc_block(x, y, z, index=0):
    """Dark volcanic rock: tuff / blackstone / deepslate / basalt in coherent streaks (smooth noise), a
    little cobbled deepslate and stone for texture, and a few dark-red / orange terracotta strata only
    near the base."""
    if y in (GROUND_Y + 2, GROUND_Y + 3) and vn(x, 0, z, 5.0, 720 + index) > 0.42:
        return 'minecraft:red_terracotta' if y == GROUND_Y + 2 else 'minecraft:terracotta'
    if y == GROUND_Y + 5 and vn(x, 0, z, 4.0, 722) > 0.62:
        return 'minecraft:orange_terracotta'
    j = noise(x, y, z, 731)
    if j < 0.08:
        return 'minecraft:cobbled_deepslate'
    if j < 0.10:
        return 'minecraft:stone'
    c = vn(x, y * 1.5, z, 4.0, 730 + index)
    if c < 0.10:
        return 'minecraft:tuff'
    if c < 0.32:
        return 'minecraft:blackstone'
    if c < 0.72:
        return 'minecraft:deepslate'
    if c < 0.88:
        return 'minecraft:basalt'
    return 'minecraft:smooth_basalt'


# The twin volcanoes stand north of the lagoons, behind the platforms and the bridge:
# (px, pz, height, radius west, east, north, south). Heights are rock layers above y = GROUND_Y.
PEAKS = [
    (61, 8, 22, 15, 14, 12, 10),      # west volcano (tip y30)
    (48, 11, 15, 8, 9, 12, 7),        # its western shoulder
    (72, 9, 19, 7, 8, 11, 8),         # the saddle between the two
    (87, 8, 22, 14, 10, 10, 11),      # east volcano (tip y30; the template's top layer is held by a structure void)
    (78, 12, 20, 8, 8, 12, 8),        # its western shoulder
    (95, 17, 15, 7, 6, 12, 8),        # a spur toward the east edge
]
MAX_PEAK = SIZE[1] - 1 - GROUND_Y


def mountain_h(x, z):
    best = 0.0
    for i, (px, pz, h, rw, re, rn, rs) in enumerate(PEAKS):
        dx, dz = x - px, z - pz
        ang = math.atan2(dz, dx)
        rib = 1 + 0.10 * math.sin(4 * ang + i * 1.9) + 0.05 * math.sin(9 * ang + i)       # ribs, not a smooth cone
        r = math.hypot(dx / (rw if dx < 0 else re), dz / (rn if dz < 0 else rs)) / rib
        r = math.sqrt(r * r + 0.008) - 0.09                # a rounded top, not a needle
        if 0 <= r < 1:
            best = max(best, h * (1 - r) ** 1.1)
        elif r < 0:
            best = max(best, h)
    if best <= 0:
        return 0
    best += (4.0 * (vn(x, 0, z, 4.6, 901) - 0.5) * min(1.0, best / 8)
             + 1.6 * (vn(x, 0, z, 2.2, 902) - 0.5) * min(1.0, best / 6))
    return min(int(best + 0.5), MAX_PEAK)


def kerb_of(wet):
    return {(x + dx, z + dz) for (x, z) in wet for dx in (-1, 0, 1) for dz in (-1, 0, 1)} - wet


def mountains(b, wet):
    """Two steep, irregular volcanic cones of basalt, blackstone, tuff and deepslate behind the city,
    rising from the lagoons' north shore to the top of the template. Sparse moss and leaf scrub on the
    lowest slopes only; the pools (and their kerb) stay open."""
    excl = wet | kerb_of(wet)
    tops = {}
    for x in range(40, SIZE[0]):
        for z in range(0, 30):
            if (x, z) in excl:
                continue
            h = mountain_h(x, z)
            if h < 1:
                continue
            for y in range(GROUND_Y + 1, GROUND_Y + 1 + h):
                if (x, y, z) not in b:
                    put(b, (x, y, z), volc_block(x, y, z))
            tops[(x, z)] = GROUND_Y + h
    for (x, z), yt in sorted(tops.items()):
        n = noise(x, yt, z, 740)
        if yt <= GROUND_Y + 9 and n < 0.20:
            put(b, (x, yt, z), MOSS)
            if noise(x, yt, z, 741) < 0.4 and (x, yt + 1, z) not in b:
                b[(x, yt + 1, z)] = (MOSS_CARPET, None, None)
        elif yt <= GROUND_Y + 9 and n < 0.27 and (x, yt + 1, z) not in b:
            b[(x, yt + 1, z)] = LEAF
        elif yt <= GROUND_Y + 15 and n < 0.07:
            put(b, (x, yt, z), MOSS)
    return tops


def plinth_cells(cx, cz, inner, index):
    """The rock plinth under one platform (unchanged footprint): y = GROUND_Y+1 .. PLAT_TOP-1."""
    rock = set()
    for y in range(GROUND_Y + 1, PLAT_TOP):
        R = 7.4 - 0.13 * (y - GROUND_Y - 1)
        for x in range(cx - 9, cx + 10):
            for z in range(cz - 9, cz + 10):
                if (x - cx) * inner > 7:
                    continue
                r = R + 1.3 * (vn(x, y, z, 3.0, 675 + index) - 0.5)
                if (abs(x - cx) / r) ** 2.6 + (abs(z - cz) / r) ** 2.6 <= 1.0:
                    rock.add((x, y, z))
    return rock


PLAT_TOP = GROUND_Y + 12


def tower(b, cx, cz, inner, index):
    """One platform: a dark rock plinth, a paved platform on its top, and a dragon cave at ground level
    on the face toward the other platform."""
    rock = plinth_cells(cx, cz, inner, index)
    for (x, y, z) in rock:
        b[(x, y, z)] = (volc_block(x, y, z, index), None, None)
    # moss, carpet and jungle bushes on the exposed ledges
    for (x, y, z) in sorted(rock):
        if (x, y + 1, z) in b or y == GROUND_Y + 1:
            continue
        n = noise(x, y, z, 700 + index)
        if n < 0.20:
            put(b, (x, y, z), MOSS)
            if noise(x, y, z, 702) < 0.45:
                b[(x, y + 1, z)] = (MOSS_CARPET, None, None)
        if y < GROUND_Y + 30 and noise(x, y, z, 701 + index) < 0.05 and (x, y + 1, z) not in b:
            b[(x, y + 1, z)] = LEAF
            if noise(x, y, z, 703) < 0.45 and (x, y + 2, z) not in b:
                b[(x, y + 2, z)] = LEAF
    top = PLAT_TOP
    fill_tex(b, cx - 4, top, cz - 4, cx + 4, top, cz + 4, PAVE, salt=600 + index)
    # parapet round the platform, open at the stair / bridge approaches
    rim = []
    for x in range(cx - 4, cx + 5):
        for z in range(cz - 4, cz + 5):
            if max(abs(x - cx), abs(z - cz)) == 4:
                if abs(z - cz) <= 1 and abs(x - cx) == 4:
                    continue
                rim.append((x, top + 1, z))
    # braziers on the platform
    for dz in (-3, 3):
        fill(b, cx, top + 1, cz + dz, cx, top + 1, cz + dz, 'minecraft:polished_blackstone_bricks')
        b[(cx, top + 2, cz + dz)] = ('minecraft:campfire', {'lit': 'true', 'facing': 'north',
                                                          'signal_fire': 'false', 'waterlogged': 'false'}, None)
    # dragon cave: 5 wide, 3 high, 6 deep, opening on the inner face at ground level
    face_x = cx + inner * 6
    far_x = face_x - inner * 5
    carve(b, min(face_x, far_x), GROUND_Y + 1, cz - 2, max(face_x, far_x), GROUND_Y + 3, cz + 2)
    # keep the mouth open: two blocks of porch in front of it
    carve(b, min(face_x + inner, face_x + 2 * inner), GROUND_Y + 1, cz - 2,
          max(face_x + inner, face_x + 2 * inner), GROUND_Y + 3, cz + 2)
    # cave frame and furnishing: a lit campfire on a dais at the back, a lantern
    back_x = far_x
    put(b, (back_x, GROUND_Y + 1, cz), 'minecraft:polished_blackstone_bricks')
    b[(back_x, GROUND_Y + 2, cz)] = ('minecraft:campfire', {'lit': 'true', 'facing': 'north',
                                                          'signal_fire': 'false', 'waterlogged': 'false'}, None)
    b[(back_x + inner, GROUND_Y + 3, cz)] = ('minecraft:lantern', {'hanging': 'true', 'waterlogged': 'false'}, None)
    return rim


def peak(b):
    wet = basin(b)
    WET.clear()
    WET.update(wet)
    mountains(b, wet)
    walls = []
    for i, (cx, cz, inner) in enumerate(TOWERS):
        walls += tower(b, cx, cz, inner, i)
    (wx, wz, _), (ex, _, _) = TOWERS
    top = GROUND_Y + 12
    # the west platform's stair: from the plaza, cut into the plinth's west face up to the platform
    cells = ascend(b, (wx - 10, GROUND_Y + 1, wz), (1, 0), 12, 3)
    for (x, y, z) in cells:                       # solid rock under the steps
        for yy in range(GROUND_Y + 1, y):
            if x >= wx + 1 and yy <= GROUND_Y + 3:
                continue                          # the cave's own volume
            put(b, (x, yy, z), volc_block(x, yy, z, 0))
    # the bridge: a stone span, 5 wide, 2 thick, with railings, and a central pier
    x_from, x_to = wx + 5, ex - 5
    fill_tex(b, x_from, top - 1, wz - 2, x_to, top, wz + 2, STONE, salt=650)
    rails = [(x, top + 1, wz + dz) for x in range(x_from - 1, x_to + 2) for dz in (-2, 2)]
    # one call for parapets and rails together so their joins connect
    place_walls(b, 'minecraft:stone_brick_wall', sorted(set(walls + rails)))
    mid = (x_from + x_to) // 2
    fill_tex(b, mid - 1, GROUND_Y + 1, wz - 1, mid + 1, top - 2, wz + 1, STONE, salt=651)
    # lane-fire: the dragon altar at the bridge's centre, between the two caves (the Ran and Shaw
    # rite). FACING east = toward the east platform's cave, which is Ran's; DragonOfferingAltarBlock and
    # RanShawChoreography (CAVE_ALONG, CAVE_DOWN) depend on this placement.
    b[(mid, top + 1, wz)] = ('avatarbending:dragon_offering_altar', {'facing': 'east'}, None)


MOSSY2 = [('minecraft:mossy_stone_bricks', 4), ('minecraft:stone_bricks', 3), ('minecraft:cracked_stone_bricks', 2),
          ('minecraft:mossy_cobblestone', 2)]
STONE_NAMES |= {n for n, _ in MOSSY2}


def in_footprint(x, z):
    return any(x0 <= x <= x1 and z0 <= z <= z1 for x0, z0, x1, z1 in PLAZA_RECTS)


def keep_clear(x, z):
    """Cells that stay paved: the courtyard (ground calendar), the plaza in front of the temple, the
    processional ways east to the descent and the peaks, and the lanes to the caves and the platform
    stair. Everything else in the footprint turns to jungle (jungle(), below). The walkability self-check
    proves the paved ways connect."""
    cx, cz = COURT
    if math.hypot(x - cx, z - cz) <= 13.6:
        return True
    if 12 <= x <= 36 and 32 <= z <= 46:                     # the plaza in front of the stair
        return True
    if on_wall(x, z):                                       # the mural walls and the paving in front of them
        return True
    if 36 <= x <= 64 and (29 <= z <= 35 or 43 <= z <= 49):  # the processional ways
        return True
    if 50 <= x <= 56 and 29 <= z <= 49:
        return True
    if 50 <= x <= 79 and 39 <= z <= 42:
        return True
    if 69 <= x <= 79 and 28 <= z <= 50:
        return True
    return False


def column(b, x, y, z, h, broken=True):
    """A ruined column: stone-brick shaft from y+1, chiseled capital if it still has one."""
    for k in range(1, h + 1):
        put(b, (x, y + k, z), 'minecraft:cracked_stone_bricks' if noise(x, k, z, 73) < 0.25 else 'minecraft:stone_bricks')
    if broken:
        slab(b, (x, y + h + 1, z), 'minecraft:stone_brick_slab')
    else:
        put(b, (x, y + h, z), 'minecraft:chiseled_stone_bricks')


def on_path(x, z):
    """The processional ways and stair approaches that stay bare paving."""
    return ((20 <= x <= 28 and 31 <= z <= 44) or (38 <= x <= 64 and (31 <= z <= 33 or 45 <= z <= 47))
            or (50 <= x <= 56 and 31 <= z <= 47) or (50 <= x <= 79 and 40 <= z <= 41))


GREEN_THRESHOLD = 0.46


def repave(b):
    """The paved ways are not one slab: bands of stone-brick paving, andesite flags, cobble, mossy cobble,
    tuff and bare coarse dirt in the cracks, outside the courtyard disc (the ground calendar), with
    grass and moss breaking through in 4-8 block blobs."""
    for (x0, z0, x1, z1) in PLAZA_RECTS:
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                if math.hypot(x - COURT[0], z - COURT[1]) <= 13.0 or not keep_clear(x, z):
                    continue
                if (x, GROUND_Y, z) not in b:
                    continue
                p = noise(x // 3, 0, z // 3, 70)
                c = noise(x, 0, z, 74)
                if 38 <= x <= 64 and z in (32, 46):                # processional ways
                    block = 'minecraft:polished_andesite'
                elif p < 0.14:
                    block = 'minecraft:andesite' if c < 0.7 else 'minecraft:polished_andesite'
                elif p < 0.24:
                    block = 'minecraft:cobblestone' if c < 0.6 else 'minecraft:mossy_cobblestone'
                elif p < 0.31:
                    block = 'minecraft:tuff' if c < 0.7 else 'minecraft:andesite'
                elif p < 0.36 and c < 0.5:
                    block = 'minecraft:coarse_dirt'
                elif p < 0.46 and c < 0.6:
                    block = 'minecraft:mossy_stone_bricks'
                else:
                    block = tex(PAVE, x, GROUND_Y, z, 12)
                if not on_path(x, z) and vn(x, 0, z, 6.5, 680) > GREEN_THRESHOLD:     # a 4-8 block green blob
                    if vn(x, 1, z, 4.0, 681) < 0.55:
                        block = GRASS
                    else:
                        block = MOSS
                        if noise(x, 2, z, 682) < 0.6:
                            b[(x, GROUND_Y + 1, z)] = (MOSS_CARPET, None, None)
                put(b, (x, GROUND_Y, z), block)


def fallen(b, x, z, along):
    """A fallen column drum: three blocks lying on the paving."""
    for k in range(3):
        px, pz = (x + k, z) if along == 'x' else (x, z + k)
        if (px, GROUND_Y + 1, pz) not in b:
            slab(b, (px, GROUND_Y + 1, pz), 'minecraft:stone_brick_slab')


def forecourt(b):
    """Broken columns flanking the processional ways, fallen drums and rubble."""
    for (x, z, h) in ((14, 36, 4), (14, 41, 2), (34, 36, 3), (34, 41, 5), (58, 43, 3), (60, 48, 5),
                      (45, 33, 2), (62, 31, 4)):
        if (x, GROUND_Y + 1, z) not in b:
            column(b, x, GROUND_Y, z, h, broken=h < 5)
    for (x, z, along) in ((16, 38, 'x'), (29, 40, 'x'), (44, 31, 'x'), (60, 45, 'x')):
        fallen(b, x, z, along)
    for (x, z) in ((18, 35), (31, 36), (39, 35), (43, 47), (53, 36), (66, 40)):
        if (x, GROUND_Y + 1, z) not in b:
            put(b, (x, GROUND_Y + 1, z), 'minecraft:cracked_stone_bricks')


def ruins_dressing(b):
    """A broken colonnade along the courtyard."""
    cx, cz = COURT
    for px in (cx - 15, cx + 15):
        for pz in range(cz - 10, cz + 11, 4):
            if on_wall(px, pz):
                continue
            h = 2 + int(noise(px, 0, pz, 31) * 4)
            for y in range(GROUND_Y + 1, GROUND_Y + 1 + h):
                put(b, (px, y, pz), tex(STONE, px, y, pz, 32))
            if h >= 5:
                put(b, (px, GROUND_Y + h, pz), 'minecraft:chiseled_stone_bricks')
            else:
                slab(b, (px, GROUND_Y + 1 + h, pz), 'minecraft:stone_brick_slab')


# secondary temple mounds: (centre x, centre z, tiers [(half, height)], face = the side with the ruined stair)
MOUNDS = [
    (52, 56, [(4, 2), (3, 2), (2, 2), (1, 2)], (0, -1)),
    (89, 45, [(4, 2), (3, 2), (2, 2), (1, 2)], (-1, 0)),
]


def small_pyramids(b):
    """2-4 small stepped temple mounds in the jungle round the plaza: four 2-high tiers receding 1 per
    tier, mossy, with a half-fallen 3-wide stair on the side toward the paved ways."""
    for i, (cx, cz, tiers, (fx, fz)) in enumerate(MOUNDS):
        y = GROUND_Y + 1
        for k, (half, h) in enumerate(tiers):
            fill_tex(b, cx - half, y, cz - half, cx + half, y + h - 1, cz + half, MOSSY2, salt=950 + 10 * i + k,
                     ground=y)
            y += h
        half0 = tiers[0][0]
        ascend(b, (cx + fx * (half0 + 1), GROUND_Y + 1, cz + fz * (half0 + 1)), (-fx, -fz), 4, 3,
               'minecraft:mossy_stone_brick_stairs')


def pyramid_dist(x, z):
    x0, x1, z0, z1 = tier_box(0)
    return math.hypot(max(x0 - x, 0, x - x1), max(z0 - z, 0, z - z1))


def d_edge(x, z):
    return min(x, SIZE[0] - 1 - x, z, SIZE[2] - 1 - z)


def margin_width(x, z):
    return 11 + 4 * vn(x, 0, z, 9.0, 880)                  # 11..15 blocks, wandering


JUNGLE_TOP = [(GRASS, 5), (MOSS, 3), ('minecraft:podzol', 1), ('minecraft:coarse_dirt', 1)]
JUNGLE_FILL = [('minecraft:dirt', 6), ('minecraft:coarse_dirt', 1)]


def giant_tree(b, x, z, gy, H, R):
    """A jungle giant: a 2x2 trunk, buttress roots, two branches and a wide layered leaf crown."""
    for y in range(gy + 1, gy + H + 1):
        for dx in (0, 1):
            for dz in (0, 1):
                b[(x + dx, y, z + dz)] = ('minecraft:jungle_log', {'axis': 'y'}, None)
    for (dx, dz) in ((-1, 0), (2, 1), (0, 2), (1, -1)):
        if noise(x + dx, 0, z + dz, 955) < 0.7 and (x + dx, gy + 1, z + dz) not in b:
            b[(x + dx, gy + 1, z + dz)] = ('minecraft:jungle_log', {'axis': 'y'}, None)
    yt = gy + H
    cxf, czf = x + 0.5, z + 0.5
    for dy, rr in ((-3, 0.45 * R), (-2, 0.8 * R), (-1, 0.95 * R), (0, R), (1, R), (2, 0.8 * R), (3, 0.45 * R)):
        for xx in range(int(cxf - rr) - 1, int(cxf + rr) + 2):
            for zz in range(int(czf - rr) - 1, int(czf + rr) + 2):
                d = math.hypot(xx - cxf, zz - czf)
                if d <= rr * (0.80 + 0.35 * noise(xx, yt + dy, zz, 970)) and (xx, yt + dy, zz) not in b:
                    b[(xx, yt + dy, zz)] = LEAF
    for k in range(2):
        ang = noise(x, z, k, 956) * 6.2832
        dxs, dzs = round(math.cos(ang)), round(math.sin(ang))
        if dxs == 0 and dzs == 0:
            dxs = 1
        axis = 'x' if abs(dxs) >= abs(dzs) else 'z'
        sx, sz = (dxs, 0) if axis == 'x' else (0, dzs)
        by = yt - 4 - k
        for s in range(1, 4):
            c = (x + (1 if sx > 0 else 0) + sx * s, by, z + (1 if sz > 0 else 0) + sz * s)
            if c not in b:
                b[c] = ('minecraft:jungle_log', {'axis': axis}, None)
        ex, ez = x + (1 if sx > 0 else 0) + sx * 3, z + (1 if sz > 0 else 0) + sz * 3
        for dx in range(-2, 3):
            for dy in range(0, 3):
                for dz in range(-2, 3):
                    if dx * dx + dz * dz + (dy - 1) ** 2 * 2 <= 5 and (ex + dx, by + dy, ez + dz) not in b:
                        b[(ex + dx, by + dy, ez + dz)] = LEAF


def small_tree(b, x, gy, z, H):
    for y in range(gy + 1, gy + H + 1):
        b[(x, y, z)] = ('minecraft:jungle_log', {'axis': 'y'}, None)
    yt = gy + H
    for dy, rr in ((-1, 2.4), (0, 2.8), (1, 2.4), (2, 1.5)):
        for xx in range(x - 3, x + 4):
            for zz in range(z - 3, z + 4):
                if math.hypot(xx - x, zz - z) <= rr * (0.8 + 0.35 * noise(xx, yt + dy, zz, 971)) \
                        and (xx, yt + dy, zz) not in b:
                    b[(xx, yt + dy, zz)] = LEAF


def wall_zone(x, z):
    """No tree crowns in front of or over the mural walls."""
    return 32 <= z <= 59 and (x <= 15 or 34 <= x <= 49)


def jungle(b):
    """Break the rectangular slab into a jungle valley. Every column of the footprint (and of the void
    round it) that is not paved way, pool, kerb or already built on becomes rolling jungle ground: low at
    the template's edge, swelling to 3-6 blocks 5-8 blocks in, never steeper than 0.75 per block next to
    the paved ways (so the ways stay level). Dense jungle canopy on top: 2x2-trunk giants with wide crowns,
    smaller trees, leaf mounds, ferns."""
    W, D = SIZE[0], SIZE[2]
    kerb = kerb_of(WET)
    prot = set()
    for x in range(W):
        for z in range(D):
            if ((keep_clear(x, z) and in_footprint(x, z)) or (x, z) in WET or (x, z) in kerb
                    or (x, GROUND_Y + 1, z) in b):
                prot.add((x, z))
    dist = {c: 0 for c in prot}
    queue = deque(prot)
    while queue:
        x, z = queue.popleft()
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            n = (x + dx, z + dz)
            if 0 <= n[0] < W and 0 <= n[1] < D and n not in dist:
                dist[n] = dist[(x, z)] + 1
                queue.append(n)
    gh = {}                                                 # ground (top block) y of each jungle column
    for x in range(W):
        for z in range(D):
            if (x, z) in prot:
                continue
            de = d_edge(x, z)
            m = margin_width(x, z)
            bump = 4.8 * math.sin(math.pi * min(de / m, 1.0)) ** 1.3 if de < m else 0.0
            n = 2.6 * vn(x, 0, z, 6.5, 881) + 1.4 * vn(x, 1, z, 3.2, 882)
            h = int((bump + n - 1.0) * min(1.0, (de + 1) / 4))
            h = max(0, min(h, int(dist.get((x, z), 99) * 0.75)))
            if not in_footprint(x, z):
                h = max(h, 1)                               # no foundation under the void: keep two layers
            top = GROUND_Y + h
            for y in range(GROUND_Y, top):
                if (x, y, z) not in b or y == GROUND_Y:
                    b[(x, y, z)] = (tex(JUNGLE_FILL, x, y, z, 883), None, None)
            b[(x, top, z)] = (tex(JUNGLE_TOP, x, top, z, 884), None, None)
            gh[(x, z)] = top
    # canopy: 2x2 giants on a jittered 6-block grid, smaller trees on the offset grid
    n_giants = 0
    for gx in range(0, W, 6):
        for gz in range(0, D, 6):
            x = gx + int(noise(gx, 0, gz, 950) * 5) - 1
            z = gz + int(noise(gx, 1, gz, 951) * 5) - 1
            cells = [(x, z), (x + 1, z), (x, z + 1), (x + 1, z + 1)]
            if not all(c in gh and dist.get(c, 0) >= 2 for c in cells) or wall_zone(x, z):
                continue
            de = d_edge(x, z)
            p = 0.9 if de < margin_width(x, z) + 2 else 0.4
            if noise(gx, 2, gz, 952) > p:
                continue
            gy = max(gh[c] for c in cells)
            for c in cells:
                for y in range(gh[c] + 1, gy + 1):
                    b[(c[0], y, c[1])] = (tex(JUNGLE_FILL, c[0], y, c[1], 883), None, None)
            ymax = min(SIZE[1] - 2, 22 + pyramid_dist(x, z))
            if z >= 44:
                ymax = min(ymax, 19)                    # a lower fringe in front, so the plaza and the temple stay in view
            H = min(6 + int(noise(gx, 3, gz, 953) * 6), int(ymax) - 4 - gy)
            if H < 4:
                continue
            giant_tree(b, x, z, gy, H, 3.3 + 1.3 * noise(gx, 4, gz, 954))
            n_giants += 1
    for gx in range(3, W, 6):
        for gz in range(3, D, 6):
            x = gx + int(noise(gx, 0, gz, 957) * 3) - 1
            z = gz + int(noise(gx, 1, gz, 958) * 3) - 1
            if (x, z) not in gh or dist.get((x, z), 0) < 2 or noise(gx, 2, gz, 959) > 0.55 or wall_zone(x, z):
                continue
            if (x, gh[(x, z)] + 1, z) in b:
                continue
            ymax = min(SIZE[1] - 2, 21 + pyramid_dist(x, z))
            H = min(4 + int(noise(gx, 3, gz, 960) * 4), int(ymax) - 3 - gh[(x, z)])
            if H >= 3:
                small_tree(b, x, gh[(x, z)], z, H)
    # leaf mounds and understory
    for (x, z), gy in sorted(gh.items()):
        if (x, gy + 1, z) in b or dist.get((x, z), 0) < 1:
            continue
        n = noise(x, gy, z, 961)
        if n < 0.012 and dist.get((x, z), 0) >= 3:           # a leaf mound, 2-3 radius
            r = 2 + int(noise(x, gy, z, 962) * 2)
            for dx in range(-r, r + 1):
                for dz in range(-r, r + 1):
                    base = gh.get((x + dx, z + dz))
                    if base is None:
                        continue
                    cap = int(r * 1.15 * (1 - math.hypot(dx, dz) / (r + 0.8)) + 0.5)
                    for k in range(1, cap + 1):
                        if (x + dx, base + k, z + dz) not in b:
                            b[(x + dx, base + k, z + dz)] = LEAF
        elif n < 0.22:
            b[(x, gy + 1, z)] = ('minecraft:fern', None, None)
        elif n < 0.27 and (x, gy + 2, z) not in b:
            b[(x, gy + 1, z)] = ('minecraft:large_fern', {'half': 'lower'}, None)
            b[(x, gy + 2, z)] = ('minecraft:large_fern', {'half': 'upper'}, None)
        elif n < 0.31:
            b[(x, gy + 1, z)] = LEAF
            if noise(x, gy, z, 963) < 0.5 and (x, gy + 2, z) not in b:
                b[(x, gy + 2, z)] = LEAF
    return n_giants


def overgrow(b):
    """Grass, moss, moss carpet and jungle-leaf bushes on every exposed stone top, in patches."""
    tops = [p for p, v in b.items() if v[0] in STONE_NAMES and p[1] >= GROUND_Y
            and (p[0], p[1] + 1, p[2]) not in b]
    for (x, y, z) in sorted(tops):
        if y == GROUND_Y and keep_clear(x, z):
            continue
        if y >= ZIG_TOP and abs(x - CX) <= 7 and abs(z - ZIG_CZ) <= 7:
            continue                                      # the summit and the temple house stay as built
        if on_wall(x, z):
            continue                                      # the mural walls stay clean
        n = noise(x // 3, y, z // 3, 95)
        if n < 0.2:
            put(b, (x, y, z), GRASS)
            top = GRASS
        elif n < 0.55:
            put(b, (x, y, z), MOSS)
            top = MOSS
        else:
            continue
        m = noise(x, y, z, 96)
        on_way = y <= GROUND_Y + 1 and keep_clear(x, z)
        if top == MOSS and m < 0.5:
            b[(x, y + 1, z)] = (MOSS_CARPET, None, None)
        elif (top == GRASS and m < 0.22 and GROUND_Y < y < GROUND_Y + 11 and not on_way
              and not (abs(x - CX) <= STAIR_HALF + 3 and 23 <= z <= 35)):      # never over the stair
            for dy, dx, dz in ((1, 0, 0), (1, 1, 0), (1, 0, 1), (2, 0, 0)):
                if noise(x + dx, y + dy, z + dz, 97) < 0.75 and (x + dx, y + dy, z + dz) not in b:
                    b[(x + dx, y + dy, z + dz)] = LEAF


VINE_RATE = 0.34


def vines(b):
    """Hanging runs of 1-3 vines down the ruins (pyramids, pylons, columns) and a few from the tree trunks
    and crowns. Each is attached in the direction of its property to a full block, never inside a carved
    passage and never on the murals."""
    stone = ({n for n, _ in STONE} | STONE_NAMES | {'minecraft:chiseled_stone_bricks', 'minecraft:polished_andesite',
                                                     GRASS, MOSS, 'minecraft:andesite', 'minecraft:stone',
                                                     'minecraft:mossy_cobblestone', 'minecraft:tuff'})
    trees = {'minecraft:jungle_log': 0.30, 'minecraft:jungle_leaves': 0.07}
    solid = stone | set(trees)
    count = 0
    candidates = [p for p, v in b.items() if v[0] in solid and p[1] > GROUND_Y]
    for (x, y, z) in sorted(candidates):
        rate = trees.get(b[(x, y, z)][0], VINE_RATE)
        if noise(x, y, z, 77) > rate:
            continue
        if on_wall(x, z) and y > GROUND_Y:
            continue                           # keep the dragon mural walls clear
        for facing, (dx, dz) in sorted(DELTA.items()):
            cell = (x + dx, y, z + dz)
            if cell in b:                      # listed (air carved on purpose, or something placed)
                continue
            if not (0 <= cell[0] < SIZE[0] and 0 <= cell[2] < SIZE[2] and 0 <= x < SIZE[0] and 0 <= z < SIZE[2]):
                continue
            if noise(x, y, z, 78 + dx * 3 + dz) > 0.55:
                continue
            attach = OPPOSITE[facing]
            length = 1 + int(noise(x, y, z, 79) * 3)
            if b[(x, y, z)][0] == 'minecraft:jungle_leaves':
                length += 1
            for k in range(length):
                c = (cell[0], cell[1] - k, cell[2])
                back = (c[0] - dx, c[1], c[2] - dz)
                if c in b or c[1] <= GROUND_Y or b.get(back, ('',))[0] not in solid:
                    break
                b[c] = vine_state(attach)
                count += 1
            break
    return count


# ===========================================================================================
# self-checks (a geometry bug fails the generator loudly)
# ===========================================================================================
PASSABLE = {AIR, 'minecraft:water', 'minecraft:lily_pad', 'minecraft:tripwire', 'minecraft:tripwire_hook', 'minecraft:vine', 'minecraft:moss_carpet',
            'avatarbending:dragon_step_plate'}


def kind(b, p):
    """'pass', 'half' (stair / bottom slab / low pedestal) or 'solid'; unlisted cells are air."""
    v = b.get(p)
    if v is None:
        return 'pass'
    name, props, _ = v
    if name in PASSABLE:
        return 'pass'
    if name.endswith('_stairs') or name == 'avatarbending:rising_pedestal':
        return 'half'
    if name.endswith('_slab') and (props or {}).get('type', 'bottom') == 'bottom':
        return 'half'
    return 'solid'


def walkable(b, start):
    """BFS over player feet cells (1x2 clearance). Steps up by one block only onto/off a stair or
    half-slab (no full-block jumps), drops by at most one. Returns {cell: parent}."""
    def standable(p):
        x, y, z = p
        if not (0 <= x < SIZE[0] and 0 < y < SIZE[1] - 2 and 0 <= z < SIZE[2]):
            return False
        k = kind(b, p)
        if k == 'half':
            return kind(b, (x, y + 1, z)) == 'pass' and kind(b, (x, y + 2, z)) == 'pass'
        if k != 'pass':
            return False
        return kind(b, (x, y + 1, z)) == 'pass' and kind(b, (x, y - 1, z)) != 'pass'

    assert standable(start), 'start cell %s is not standable (%s over %s)' % (
        start, kind(b, start), kind(b, (start[0], start[1] - 1, start[2])))
    parent = {start: None}
    queue = deque([start])
    while queue:
        cur = queue.popleft()
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            for dy in (0, 1, -1):
                nxt = (cur[0] + dx, cur[1] + dy, cur[2] + dz)
                if nxt in parent or not standable(nxt):
                    continue
                if dy == 1 and kind(b, cur) != 'half' and kind(b, nxt) != 'half':
                    continue                      # would need a full-block jump
                if dy == 1 and kind(b, (cur[0], cur[1] + 2, cur[2])) != 'pass':
                    continue                      # no headroom to climb
                parent[nxt] = cur
                queue.append(nxt)
    return parent


def path_to(parent, p):
    out = []
    while p is not None:
        out.append(p)
        p = parent[p]
    return out[::-1]


def self_check(b, pads):
    cx, cz = COURT
    # --- size
    size = tuple(max(p[i] for p in b) + 1 for i in range(3))
    assert size == SIZE, 'template is %s, SIZE says %s (update SIZE and the GameTest constant)' % (size, SIZE)
    assert min(min(p) for p in b) >= 0

    # --- palette hygiene: no gravity blocks anywhere, nothing valuable in quantity
    names = {}
    for v in b.values():
        names[v[0]] = names.get(v[0], 0) + 1
    for n in names:
        assert not any(t in n for t in ('gravel', 'concrete_powder')), 'gravity block ' + n
        assert not (n.endswith('sand') or n == 'minecraft:sand'), 'gravity block ' + n
    for rich in ('gold', 'diamond', 'emerald', 'netherite', 'iron_block', 'lapis', 'copper', 'amethyst', 'beacon'):
        assert not any(rich in n for n in names), 'valuable block placed: ' + rich
    assert names.get('minecraft:chest') == 2

    # --- Dancing Dragon: 20 pads, steps once each, one lowered pedestal, on solid floor, in range
    pad_cells = {p: v for p, v in b.items() if v[0] == 'avatarbending:dragon_step_plate'}
    ped = [p for p, v in b.items() if v[0] == 'avatarbending:rising_pedestal']
    assert len(pad_cells) == 20 and len(ped) == 1
    ped = ped[0]
    assert b[ped][1] == {'raised': 'false'}
    assert sorted(int(v[1]['step']) for v in pad_cells.values()) == list(range(20))
    for p, v in pad_cells.items():
        assert v[1]['powered'] == 'false'
        assert abs(p[0] - ped[0]) <= TRIAL_RADIUS_XZ and abs(p[2] - ped[2]) <= TRIAL_RADIUS_XZ
        assert abs(p[1] - ped[1]) <= TRIAL_RADIUS_Y
        assert kind(b, (p[0], p[1] - 1, p[2])) == 'solid', 'pad %s has no floor' % (p,)
        assert kind(b, (p[0], p[1] + 1, p[2])) == 'pass'
    assert kind(b, (ped[0], ped[1] - 1, ped[2])) == 'solid'

    # --- trap logic
    hooks = {p: v for p, v in b.items() if v[0] == 'minecraft:tripwire_hook'}
    assert len(hooks) == 2
    (pa, va), (pb, vb) = sorted(hooks.items())
    fa, fb = va[1]['facing'], vb[1]['facing']
    assert OPPOSITE[fa] == fb
    da = DELTA[fa]
    cur = (pa[0] + da[0], pa[1], pa[2] + da[1])
    n = 0
    while cur != pb:
        assert b[cur][0] == 'minecraft:tripwire' and b[cur][1]['disarmed'] == 'false', cur
        cur = (cur[0] + da[0], cur[1], cur[2] + da[1])
        n += 1
        assert n < 9
    assert n >= 3
    for p, v in hooks.items():
        dx, dz = DELTA[v[1]['facing']]
        back = (p[0] - dx, p[1], p[2] - dz)
        assert kind(b, back) == 'solid', 'hook %s not on a solid block' % (p,)
    disp = [p for p, v in b.items() if v[0] == 'minecraft:dispenser']
    assert len(disp) == 1
    d = disp[0]
    assert any(abs(d[0] - h[0]) + abs(d[1] - h[1]) + abs(d[2] - h[2]) == 1 for h in hooks), 'dispenser touches no hook'
    fd = DELTA[b[d][1]['facing']]
    assert kind(b, (d[0] + fd[0], d[1], d[2] + fd[1])) == 'pass', 'dispenser fires into a wall'

    # --- chests: air above, an open face
    for p, v in b.items():
        if v[0] == 'minecraft:chest':
            assert kind(b, (p[0], p[1] + 1, p[2])) == 'pass', 'chest %s is buried' % (p,)
            fdx, fdz = DELTA[v[1]['facing']]
            assert kind(b, (p[0] + fdx, p[1], p[2] + fdz)) == 'pass'

    # --- vines attach to a full block in the direction of their property
    for p, v in b.items():
        if v[0] == 'minecraft:vine':
            (face,) = [k for k, val in v[1].items() if val == 'true']
            dx, dz = DELTA[face]
            assert kind(b, (p[0] + dx, p[1], p[2] + dz)) == 'solid', 'unsupported vine %s' % (p,)

    # --- walkability: courtyard surface -> chamber (through the tripwire), flame chest,
    #     both peak platforms (west by stair, east across the bridge) and both caves
    start = (cx, STAND_Y, cz - 6)
    reach = walkable(b, start)

    def must_reach(label, cell):
        assert cell in reach, '%s unreachable: %s' % (label, cell)

    must_reach('chamber, beside the pedestal', (cx, 1, cz - 3))
    must_reach('chamber chest', (cx + CH_HALF - 1, 1, cz - 5))
    for pad in pads:
        must_reach('pad ring %s' % (pad,), (pad[0], 1, pad[2]))
    route = path_to(reach, (cx, 1, cz - 3))
    assert any(b.get(c, ('',))[0] == 'minecraft:tripwire' for c in route), 'the route to the chamber must cross the tripwire'
    must_reach('Eternal Flame chest', (CX, ZIG_TOP + 1, ZIG_CZ - 1))
    must_reach('summit', (CX + 5, ZIG_TOP + 1, ZIG_CZ + 5))
    for i, (tx, tz, inner) in enumerate(TOWERS):
        must_reach('peak platform %d' % i, (tx + 2, GROUND_Y + 13, tz))
        must_reach('dragon cave %d' % i, (tx + inner * 2, STAND_Y, tz))
    # the east crag has no stair: it is only reachable over the bridge
    east = TOWERS[1]
    assert (east[0] - 4, GROUND_Y + 13, east[1]) in reach
    bridge_route = path_to(reach, (east[0], GROUND_Y + 13, east[1]))
    assert any(c[1] == GROUND_Y + 13 and TOWERS[0][0] + 5 < c[0] < east[0] - 5 for c in bridge_route), 'bridge unused'
    functional_check(b)
    return names


def functional_check(b):
    """The pinned functional geometry (the GameTests and the Ran/Shaw rite read it): the Eternal Flame
    chest, the altar and both cave volumes, the pyramid's stair and the dragon pair, no glowstone spires."""
    chest_pos = (CX, ZIG_TOP + 1, ZIG_CZ - 2)
    assert b[chest_pos][0] == 'minecraft:chest' and b[chest_pos][1] == {'facing': 'south'}, 'flame chest moved'
    (wx, wz, wi), (ex, ez, ei) = TOWERS
    mid = ((wx + 5) + (ex - 5)) // 2
    assert b[(mid, PLAT_TOP + 1, wz)][0] == 'avatarbending:dragon_offering_altar', 'altar moved'
    for (tx, tz, inner) in TOWERS:                                    # both cave volumes (and porches) stay open
        fx = tx + inner * 6
        for x in range(min(fx - inner * 5, fx + inner * 2), max(fx - inner * 5, fx + inner * 2) + 1):
            for y in range(GROUND_Y + 1, GROUND_Y + 4):
                for z in range(tz - 2, tz + 3):
                    if (x, y, z) == (fx - inner * 5, GROUND_Y + 2, tz) or (x, y, z) == (fx - inner * 5, GROUND_Y + 1, tz) \
                            or (x, y, z) == (fx - inner * 4, GROUND_Y + 3, tz):
                        continue                                      # the cave's campfire, its dais and its lantern
                    assert b.get((x, y, z), (AIR,))[0] == AIR, 'cave cell %s is not open' % ((x, y, z),)
    assert not any(v[0] == 'minecraft:glowstone' for v in b.values()), 'no glowstone spires'
    start_z = ZIG_CZ + FRONT0 + 1
    for m in range(2 * N_TIERS):                                      # the stair: 9 wide, 12 steps, plaza to summit
        for x in range(CX - STAIR_HALF, CX + STAIR_HALF + 1):
            assert b[(x, GROUND_Y + 1 + m, start_z - m)][0].endswith('_stairs'), 'stair gap at step %d' % m
    for k in range(N_TIERS):                                          # six tiers, each a flat ledge
        x0, x1, z0, z1 = tier_box(k)
        assert b[(x0, GROUND_Y + 1 + 2 * k, ZIG_CZ)][0] in {n for n, _ in PYR} | {'minecraft:chiseled_stone_bricks'}


def crop(b, x0, z0, x1, z1, y0=0):
    sub = {}
    for (x, y, z), v in b.items():
        if x0 <= x <= x1 and z0 <= z <= z1 and y >= y0:
            sub[(x - x0, y - y0, z - z0)] = v
    return sub


def build():
    b = {}
    foundation(b)
    repave(b)
    courtyard(b)
    ziggurat(b)
    mural(b)
    shrine(b)
    pads, statues = sunstone_chamber(b)
    descent(b)
    peak(b)
    small_pyramids(b)
    forecourt(b)
    ruins_dressing(b)
    jungle(b)
    overgrow(b)
    n_vines = vines(b)
    for pos, v in b.items():                    # explicit default properties (axis-state rock, snowy soil)
        if v[1] is None and v[0] in ('minecraft:deepslate', 'minecraft:basalt'):
            b[pos] = (v[0], {'axis': 'y'}, v[2])
        elif v[1] is None and v[0] in (GRASS, 'minecraft:podzol'):
            b[pos] = (v[0], {'snowy': 'false'}, v[2])
    b[(0, SIZE[1] - 1, 0)] = ('minecraft:structure_void', None, None)   # keeps the 43-high template box (never placed)
    for pos in [p for p in b if not (0 <= p[0] < SIZE[0] and 0 <= p[1] < SIZE[1] and 0 <= p[2] < SIZE[2])]:
        del b[pos]                              # crowns and mountain flanks that overhang the template box
    return b, pads, n_vines


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--crops', help='also write chamber/ziggurat/peak sub-templates here (renders only)')
    args = ap.parse_args()
    b, pads, n_vines = build()
    print(dragon_ascii())
    names = self_check(b, pads)
    write_nbt(OUT, build_template(b))
    print('wrote', OUT, '-', len(b), 'blocks,', n_vines, 'vines,', SIZE)
    top = sorted(names.items(), key=lambda kv: -kv[1])[:30]
    print('census:', ', '.join('%s %d' % (k.split(':')[1], v) for k, v in top))
    if args.crops:
        os.makedirs(args.crops, exist_ok=True)
        # boxes centred on the feature, because the viewer cuts at the template's own middle
        for name, box in (('sunstone_chamber', (0, 31, 48, 61)),
                          ('sunstone_corridor', (30, 38, 56, 54)),
                          ('ziggurat', (6, 0, 42, 34)),
                          ('flame_shrine', (14, 9, 34, 25, ZIG_TOP - 1)),
                          ('sun_blessed_peak', (50, 20, 95, 44))):
            path = os.path.join(args.crops, 'swr_' + name + '.nbt')
            write_nbt(path, build_template(crop(b, *box)))
            print('wrote', path)


if __name__ == '__main__':
    main()
