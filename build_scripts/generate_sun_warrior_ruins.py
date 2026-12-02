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

LAYOUT (template-local; x east, z south, y up; size 96 x 27 x 61, asserted below)
  y = 8  (GROUND_Y)  the courtyard / plaza paving layer = ground level; you walk on it at y = 9.
  y = 0..7           solid foundation (stone), so the box terrain adaptation (beard_box, see
                     below) never leaves a void under the ruins; the sunstone chamber and its corridor are carved out of
                     it. Chamber floor layer y=0 (you stand at y=1), ceiling y=6.
  Ziggurat           north of the courtyard, 3 tiers (half-widths 14/10/6, 4 high each); a
                     stair up its south face reaches the summit shrine (Eternal Flame chamber).
  Courtyard          south of the ziggurat, centred (24, 46): red gem plinth + ground calendar.
                     The sunstone chamber lies directly beneath it.
  Descent            a 3-wide stairwell in the plaza east of the courtyard (gate arch at its
                     head) leads down to a corridor holding the glue-geyser trap, and on to the
                     chamber's east door.
  Sun-Blessed Peak   two terracotta crags east of the plaza joined by a stone bridge; each has a
                     dragon cave at ground level facing the gap, and a platform on top.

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

SIZE = (96, 27, 61)          # asserted against the built template; mirrored by FireWorldGameTests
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
# badlands strata, by layer: structural bands (not a per-block scatter)
STRATA = ['minecraft:terracotta', 'minecraft:terracotta', 'minecraft:orange_terracotta',
          'minecraft:terracotta', 'minecraft:red_terracotta', 'minecraft:orange_terracotta']

# --- footprint -------------------------------------------------------------------------------
PLAZA_RECTS = [(0, 0, 49, 60), (50, 14, 95, 50)]   # (x0, z0, x1, z1) paved + foundation

CX = 24
ZIG_CZ = 17
TIERS = [(14, 6), (10, 3), (6, 3)]        # (half-width, height); the 6-high base tier carries the mural
ZIG_TOP = GROUND_Y + sum(h for _, h in TIERS)          # y of the summit's top layer (20)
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


def ziggurat(b):
    y = GROUND_Y + 1
    for i, (half, h) in enumerate(TIERS):
        fill_tex(b, CX - half, y, ZIG_CZ - half, CX + half, y + h - 1, ZIG_CZ + half, STONE,
                 salt=100 + i, ground=y)
        y += h
    # a chiseled course round the top layer of each tier gives the terraces an edge (kept clear of
    # the stair notch and of the mural on the lowest tier's front face)
    y = GROUND_Y
    for i, (half, h) in enumerate(TIERS):
        y += h
        for x in range(CX - half, CX + half + 1):
            for z in range(ZIG_CZ - half, ZIG_CZ + half + 1):
                if max(abs(x - CX), abs(z - ZIG_CZ)) != half:
                    continue
                if z == ZIG_CZ + half and (abs(x - CX) <= 2 or i == 0):
                    continue
                put(b, (x, y, z), 'minecraft:chiseled_stone_bricks')
    # summit parapet (not across the stair)
    half = TIERS[-1][0]
    rim = []
    for x in range(CX - half, CX + half + 1):
        for z in range(ZIG_CZ - half, ZIG_CZ + half + 1):
            if max(abs(x - CX), abs(z - ZIG_CZ)) == half:
                if z == ZIG_CZ + half and abs(x - CX) <= 2:
                    continue
                rim.append((x, ZIG_TOP + 1, z))
    place_walls(b, 'minecraft:stone_brick_wall', rim)
    # the central stair, up the south (courtyard-facing) face: 12 steps, 5 wide
    front = ZIG_CZ + TIERS[0][0]
    ascend(b, (CX, GROUND_Y + 1, front + 1), (0, -1), 12, 5)


def dragon_grid():
    """One dragon on a 10 wide x 6 tall panel, tail on the left (col 0), head on the right.
    R red_terracotta, Y yellow_terracotta, . field. Returns {(col,row): char}, row 0 = bottom."""
    c = [2, 2, 3, 3, 2, 1, 1]                      # wave: lower row of the 2-thick band, cols 0..6
    g = {}
    for col, r in enumerate(c):
        g[(col, r)] = 'R'
        if col:                                    # the tail tip (col 0) is 1 thick
            g[(col, r + 1)] = 'R'
    for col in (1, 3, 5):                          # yellow spines on the top edge only
        g[(col, c[col] + 2)] = 'Y'
    for r in range(6):                             # neck / jaw hinge
        g[(7, r)] = 'R'
    for col in (8, 9):
        g[(col, 5)] = 'R'                          # upper jaw
        g[(col, 4)] = 'R'
        g[(col, 1)] = 'R'                          # lower jaw; rows 2-3 of cols 8-9 are the open mouth
        g[(col, 0)] = 'R'
    g[(8, 4)] = 'Y'                                # eye
    g[(6, 4)] = 'Y'                                # horn
    g[(6, 5)] = 'Y'
    return g


def dragon_ascii():
    g = dragon_grid()
    return '\n'.join(''.join(g.get((c, r), '.') for c in range(10)) for r in range(5, -1, -1))


def mural(b):
    """Two 2-colour dragons (Ran and Shaw) on the base tier's south face flanking the stair,
    heads toward it: a continuous 2-thick sinuous red_terracotta body with yellow spines on the
    top edge, a tail tapering to one block and a head with an open jaw, yellow eye and horn, on a
    pale field framed by polished pilasters. A deliberate figure, not a scatter."""
    z = ZIG_CZ + TIERS[0][0]
    H = TIERS[0][1]
    block = {'R': 'minecraft:red_terracotta', 'Y': 'minecraft:yellow_terracotta'}
    figure = dragon_grid()
    for side in (-1, +1):
        x_first = CX - 13 if side < 0 else CX + 13     # left panel x 11..20, right panel x 37..28
        step = 1 if side < 0 else -1
        y_lo = GROUND_Y + 1
        for c in range(10):
            x = x_first + step * c
            for r in range(H):
                put(b, (x, y_lo + r, z), tex(MURAL_FIELD, x, y_lo + r, z, 200))
        for (c, r), ch in figure.items():
            put(b, (x_first + step * c, y_lo + r, z), block[ch])
        for fx in (x_first - step, x_first + step * 10):
            fill(b, fx, GROUND_Y + 1, z, fx, GROUND_Y + H, z, 'minecraft:polished_andesite')


def shrine(b):
    """The Eternal Flame chamber atop the pyramid: a 7x7 shrine with a stepped roof, a lit
    campfire on a blackstone altar, and the chest against the north wall."""
    top = ZIG_TOP
    x0, x1, z0, z1 = CX - 3, CX + 3, ZIG_CZ - 3, ZIG_CZ + 3
    fill_tex(b, x0, top + 1, z0, x1, top + 4, z1, STONE, salt=300)
    carve(b, x0 + 1, top + 1, z0 + 1, x1 - 1, top + 3, z1 - 1)
    carve(b, CX - 1, top + 1, z1, CX + 1, top + 3, z1)                       # south door, 3 wide
    # lintel course and stepped roof
    fill_tex(b, x0 - 1, top + 4, z0 - 1, x1 + 1, top + 4, z1 + 1, STONE, salt=301)
    fill_tex(b, CX - 2, top + 5, ZIG_CZ - 2, CX + 2, top + 5, ZIG_CZ + 2, STONE, salt=302)
    fill_tex(b, CX - 1, top + 6, ZIG_CZ - 1, CX + 1, top + 6, ZIG_CZ + 1, STONE, salt=303)
    # altar + flame
    fill(b, CX, top + 1, ZIG_CZ, CX, top + 1, ZIG_CZ, 'minecraft:polished_blackstone_bricks')
    b[(CX, top + 2, ZIG_CZ)] = ('minecraft:campfire', {'lit': 'true', 'facing': 'north',
                                                     'signal_fire': 'false', 'waterlogged': 'false'}, None)
    for dx, dz in ((-2, -2), (2, -2), (-2, 2), (2, 2)):
        b[(CX + dx, top + 1, ZIG_CZ + dz)] = ('minecraft:lantern', {'hanging': 'false', 'waterlogged': 'false'}, None)
    # the Eternal Flame's chest against the north wall, facing the door, air above it
    chest(b, (CX, top + 1, z0 + 1), 'south', FLAME_LOOT)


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


def tower(b, cx, cz, inner, index):
    """One crag of the Sun-Blessed Peak: 3 stepped stages in badlands strata, a paved platform,
    and a dragon cave at ground level on the face toward the other crag."""
    stages = [(6, GROUND_Y + 1, GROUND_Y + 4), (5, GROUND_Y + 5, GROUND_Y + 8), (4, GROUND_Y + 9, GROUND_Y + 12)]
    for half, y0, y1 in stages:
        for y in range(y0, y1 + 1):
            fill(b, cx - half, y, cz - half, cx + half, y, cz + half, STRATA[y % len(STRATA)])
    top = GROUND_Y + 12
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
    # cave frame and furnishing: a lit campfire on a dais at the back, a lantern
    back_x = far_x
    put(b, (back_x, GROUND_Y + 1, cz), 'minecraft:polished_blackstone_bricks')
    b[(back_x, GROUND_Y + 2, cz)] = ('minecraft:campfire', {'lit': 'true', 'facing': 'north',
                                                          'signal_fire': 'false', 'waterlogged': 'false'}, None)
    b[(back_x + inner, GROUND_Y + 3, cz)] = ('minecraft:lantern', {'hanging': 'true', 'waterlogged': 'false'}, None)
    return rim


def peak(b):
    walls = []
    for i, (cx, cz, inner) in enumerate(TOWERS):
        walls += tower(b, cx, cz, inner, i)
    (wx, wz, _), (ex, _, _) = TOWERS
    top = GROUND_Y + 12
    # the west crag's stair: from the plaza, cut into the crag's west face up to the platform
    ascend(b, (wx - 10, GROUND_Y + 1, wz), (1, 0), 12, 3)
    # the bridge: a stone span, 5 wide, 2 thick, with railings, and a central pier
    x_from, x_to = wx + 5, ex - 5
    fill_tex(b, x_from, top - 1, wz - 2, x_to, top, wz + 2, STONE, salt=650)
    rails = [(x, top + 1, wz + dz) for x in range(x_from - 1, x_to + 2) for dz in (-2, 2)]
    # one call for parapets and rails together so their joins connect
    place_walls(b, 'minecraft:stone_brick_wall', sorted(set(walls + rails)))
    mid = (x_from + x_to) // 2
    fill_tex(b, mid - 1, GROUND_Y + 1, wz - 1, mid + 1, top - 2, wz + 1, STONE, salt=651)
    # lane-fire: the dragon altar at the bridge's centre, between the two caves (the Ran and Shaw
    # rite). FACING east = toward the east crag's cave, which is Ran's; DragonOfferingAltarBlock and
    # RanShawChoreography (CAVE_ALONG, CAVE_DOWN) depend on this placement.
    b[(mid, top + 1, wz)] = ('avatarbending:dragon_offering_altar', {'facing': 'east'}, None)


LEAF = ('minecraft:jungle_leaves', {'persistent': 'true', 'distance': '1', 'waterlogged': 'false'}, None)
GRASS, MOSS, MOSS_CARPET = 'minecraft:grass_block', 'minecraft:moss_block', 'minecraft:moss_carpet'
STONE_NAMES = {n for n, _ in STONE} | {n for n, _ in PAVE}


def keep_clear(x, z):
    """Plaza cells that stay paved: the courtyard, the road to the ziggurat stair, the descent,
    the peak stair and the bridge approaches (the walkability self-check proves they connect)."""
    cx, cz = COURT
    if math.hypot(x - cx, z - cz) <= 14.5:
        return True
    if 8 <= x <= 64 and 28 <= z <= 42:
        return True
    if 36 <= x <= 64 and 40 <= z <= 52:
        return True
    if 50 <= x <= 95 and 26 <= z <= 40:
        return True
    return False


def terraces(b):
    """Break the flat plaza into ruined, overgrown terraces: stepped mounds of stone one to
    three blocks high (5x5 patches, so they read as terraces and not noise) capped with grass,
    on the outskirts of the plaza only (never over the courtyard, roads, descent or crags)."""
    for (x0, z0, x1, z1) in PLAZA_RECTS:
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                if keep_clear(x, z):
                    continue
                if x <= 9 and z <= 22:                   # the ruined house shells
                    continue
                if 40 <= x <= 49 and z <= 31:
                    continue
                h = noise(x // 5, 0, z // 5, 91)
                t = 0 if h < 0.3 else 1 if h < 0.55 else 2 if h < 0.8 else 3
                for y in range(GROUND_Y + 1, GROUND_Y + t):
                    put(b, (x, y, z), tex(STONE, x, y, z, 92))
                if t:
                    put(b, (x, GROUND_Y + t, z), MOSS if noise(x // 3, 0, z // 3, 93) < 0.5 else GRASS)


def overgrow(b):
    """Grass, moss, moss carpet and jungle-leaf bushes on every exposed stone top, in patches."""
    cx, cz = COURT
    tops = [p for p, v in b.items() if v[0] in STONE_NAMES and p[1] >= GROUND_Y
            and (p[0], p[1] + 1, p[2]) not in b]
    for (x, y, z) in sorted(tops):
        if y == GROUND_Y and keep_clear(x, z):
            continue
        if y >= ZIG_TOP and abs(x - CX) <= 7 and abs(z - ZIG_CZ) <= 7:
            continue                                      # the summit and shrine stay as built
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
        on_path = y <= GROUND_Y + 1 and keep_clear(x, z)
        if top == MOSS and m < 0.5:
            b[(x, y + 1, z)] = (MOSS_CARPET, None, None)
        elif top == GRASS and m < 0.22 and GROUND_Y < y < GROUND_Y + 11 and not on_path:
            for dy, dx, dz in ((1, 0, 0), (1, 1, 0), (1, 0, 1), (2, 0, 0)):
                if noise(x + dx, y + dy, z + dz, 97) < 0.75 and (x + dx, y + dy, z + dz) not in b:
                    b[(x + dx, y + dy, z + dz)] = LEAF


def ruins_dressing(b):
    """Broken colonnade along the courtyard and a few roofless house shells: 'stone metropolis'."""
    cx, cz = COURT
    for px in (cx - 15, cx + 15):
        for pz in range(cz - 10, cz + 11, 4):
            h = 2 + int(noise(px, 0, pz, 31) * 4)
            for y in range(GROUND_Y + 1, GROUND_Y + 1 + h):
                put(b, (px, y, pz), tex(STONE, px, y, pz, 32))
            if h >= 5:
                put(b, (px, GROUND_Y + h, pz), 'minecraft:chiseled_stone_bricks')
            else:
                slab(b, (px, GROUND_Y + 1 + h, pz), 'minecraft:stone_brick_slab')
    for (x0, z0, w, d, salt) in ((1, 4, 7, 6, 41), (1, 15, 7, 6, 42), (41, 4, 7, 6, 43),
                                 (41, 15, 7, 6, 44), (41, 26, 7, 5, 45)):
        shell(b, x0, z0, w, d, salt)


def shell(b, x0, z0, w, d, salt):
    """A roofless ruined house: uneven wall stubs with a doorway toward the plaza."""
    x1, z1 = x0 + w - 1, z0 + d - 1
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if not (x in (x0, x1) or z in (z0, z1)):
                continue
            if z == z1 and abs(x - (x0 + x1) // 2) <= 0:
                continue                                   # doorway on the south wall
            n = noise(x, 1, z, salt)
            if n > 0.82:
                continue                                   # collapsed section
            h = 1 + int(n * 3.2)
            for y in range(GROUND_Y + 1, GROUND_Y + 1 + h):
                put(b, (x, y, z), tex(STONE, x, y, z, salt))


VINE_RATE = 0.2


def vines(b):
    """Accents only: hanging runs of 1-3 vines on ~2% of exposed stone faces. Each is attached
    in the direction of its property to a full stone block, never inside a carved passage."""
    solid = ({n for n, _ in STONE} | {'minecraft:chiseled_stone_bricks', 'minecraft:polished_andesite',
                                        GRASS, MOSS} | set(STRATA))
    count = 0
    candidates = [p for p, v in b.items() if v[0] in solid and p[1] > GROUND_Y]
    for (x, y, z) in sorted(candidates):
        if noise(x, y, z, 77) > VINE_RATE:
            continue
        if z == ZIG_CZ + TIERS[0][0] and GROUND_Y < y <= GROUND_Y + TIERS[0][1]:
            continue                           # keep the dragon mural face clear
        for facing, (dx, dz) in sorted(DELTA.items()):
            cell = (x + dx, y, z + dz)
            if cell in b:                      # listed (air carved on purpose, or something placed)
                continue
            if not (0 <= cell[0] < SIZE[0] and 0 <= cell[2] < SIZE[2]):
                continue
            if noise(x, y, z, 78 + dx * 3 + dz) > 0.55:
                continue
            attach = OPPOSITE[facing]
            length = 1 + int(noise(x, y, z, 79) * 3)
            for k in range(length):
                c = (cell[0], cell[1] - k, cell[2])
                back = (c[0] - dx, c[1], c[2] - dz)
                if c in b or b.get(back, ('',))[0] not in solid:
                    break
                b[c] = vine_state(attach)
                count += 1
            break
    return count


# ===========================================================================================
# self-checks (a geometry bug fails the generator loudly)
# ===========================================================================================
PASSABLE = {AIR, 'minecraft:tripwire', 'minecraft:tripwire_hook', 'minecraft:vine', 'minecraft:moss_carpet',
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
    return names


def crop(b, x0, z0, x1, z1, y0=0):
    sub = {}
    for (x, y, z), v in b.items():
        if x0 <= x <= x1 and z0 <= z <= z1 and y >= y0:
            sub[(x - x0, y - y0, z - z0)] = v
    return sub


def build():
    b = {}
    foundation(b)
    courtyard(b)
    ziggurat(b)
    mural(b)
    shrine(b)
    pads, statues = sunstone_chamber(b)
    descent(b)
    peak(b)
    terraces(b)
    ruins_dressing(b)
    overgrow(b)
    n_vines = vines(b)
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
