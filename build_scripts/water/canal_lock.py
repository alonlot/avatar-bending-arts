"""The Agna Qel'a canal lock (water spec section 3; ruling P-8).

"A sealed chamber with a lower and upper gate. A boat enters, the gate closes, and the water
level rises -- no redstone. Opening it is a bending-only interaction." The chamber geometry is
defined ONCE in Java (core/water/CanalLockGeometry) and mirrored here; the constants below must
match it, and the GameTest on pieces/canal_lock.nbt fails if they drift.

Lock-local frame, identical to CanalLockStoneBlock.cellPos():
    facing  = the way the stone's carved face looks (toward the bender's walkway)
    inward  = facing.getOpposite()      w: 0 = the stone's wall, 1..3 chamber, 4 far wall
    along   = facing.getClockWise()     a: chamber -3..3, lower gate -4, upper gate +4
    dy      = height above the stone    floor -4, low surface -1, high surface +2

    python build_scripts/water/canal_lock.py     # writes pieces/canal_lock.nbt
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import water_nbt as W

# --- mirrored from core/water/CanalLockGeometry.java ---
HALF_LENGTH = 3
WIDTH = 3
GATE_OFFSET = 4
LAYERS = 3
FLOOR_DY = -4
LOW_SURFACE_DY = -1
HIGH_SURFACE_DY = 2
# -------------------------------------------------------

DIRS = {'north': (0, -1), 'east': (1, 0), 'south': (0, 1), 'west': (-1, 0)}
CLOCKWISE = {'north': 'east', 'east': 'south', 'south': 'west', 'west': 'north'}
OPPOSITE = {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east'}

WALL = [('minecraft:packed_ice', 6), ('minecraft:blue_ice', 1)]
GATE_BLOCK = 'avatarbending:canal_lock_gate'

PIECE_SIZE = (15, 9, 6)
PIECE_STONE = (7, 5, 1)      # facing north: x = 7 + a, z = 1 + w, y = 5 + dy


def cell(stone, facing, a, w, dy):
    ix, iz = DIRS[OPPOSITE[facing]]
    ax, az = DIRS[CLOCKWISE[facing]]
    return (stone[0] + ix * w + ax * a, stone[1] + dy, stone[2] + iz * w + az * a)


def build_lock(b, stone, facing, lower_len=2, upper_len=2, lower_open=False, upper_open=False):
    """Writes the chamber, both gates, short canal stubs and the bender's walkway into b.
    Starts in the LOW stage: lower gate open (air above the low water), upper gate closed."""
    a_min = -(GATE_OFFSET + lower_len + (0 if lower_open else 1))
    a_max = GATE_OFFSET + upper_len + (0 if upper_open else 1)
    for a in range(a_min, a_max + 1):
        for w in range(-1, WIDTH + 2):
            put = lambda dy, name, props=None: W.put(b, cell(stone, facing, a, w, dy), name, props)
            put(FLOOR_DY - 1, 'minecraft:packed_ice')                       # foundation
            if w == -1:                                                     # the walkway
                for dy in range(FLOOR_DY, LOW_SURFACE_DY + 1):
                    put(dy, W.tex(WALL, a, dy, w, 3))
                if -HALF_LENGTH <= a <= HALF_LENGTH:
                    for dy in range(0, 4):
                        put(dy, 'minecraft:air')
                continue
            if w in (0, WIDTH + 1):                                         # side walls
                for dy in range(FLOOR_DY, 4):
                    rib = a in (-HALF_LENGTH, HALF_LENGTH)                 # whale-bone ribs
                    put(dy, 'minecraft:bone_block' if rib else W.tex(WALL, a, dy, w, 1),
                        {'axis': 'y'} if rib else None)
                continue
            end = (a == a_min and not lower_open) or (a == a_max and not upper_open)
            if end:
                for dy in range(FLOOR_DY, 4):
                    put(dy, W.tex(WALL, a, dy, w, 2))
                continue
            put(FLOOR_DY, 'minecraft:packed_ice')
            upper_side = a > GATE_OFFSET
            top_water = HIGH_SURFACE_DY if upper_side else LOW_SURFACE_DY
            for dy in range(FLOOR_DY + 1, 4):
                if dy <= top_water:
                    W.water(b, cell(stone, facing, a, w, dy))
                elif a == GATE_OFFSET and dy < LAYERS:                      # upper gate: shut
                    put(dy, GATE_BLOCK)
                else:
                    put(dy, 'minecraft:air')
    # light: canals must not freeze in a snowy biome (block light >= 10 at every surface)
    for a in range(a_min + 1, a_max):
        if a % 3 == 0 and cell(stone, facing, a, 2, FLOOR_DY) in b:
            if b[cell(stone, facing, a, 2, FLOOR_DY)][0] == 'minecraft:packed_ice':
                W.put(b, cell(stone, facing, a, 2, FLOOR_DY), 'minecraft:sea_lantern')
    for a in (-6, -2, 2, 6):
        for w in (0, WIDTH + 1):
            if a_min < a < a_max:
                W.put(b, cell(stone, facing, a, w, 1), 'minecraft:sea_lantern')
    W.put(b, stone, 'avatarbending:canal_lock_stone',
          {'facing': facing, 'stage': 'low', 'level': '0'})


def piece():
    b = {}
    build_lock(b, PIECE_STONE, 'north', lower_len=2, upper_len=2)
    return b


def main():
    b = piece()
    W.assert_no_melting(b, 'canal_lock')
    W.assert_at_least(b, 'canal_lock', 'minecraft:bone_block', 8)
    W.assert_at_least(b, 'canal_lock', GATE_BLOCK, 9)
    # the high surface (dy +2) must stay liquid once the stone raises it
    high = dict(b)
    for w in range(1, WIDTH + 1):
        for dy in range(0, LAYERS):
            for a in range(-HALF_LENGTH, GATE_OFFSET + 1):
                W.water(high, cell(PIECE_STONE, 'north', a, w, dy))
            W.put(high, cell(PIECE_STONE, 'north', -GATE_OFFSET, w, dy), GATE_BLOCK)
    W.assert_surfaces_lit(high, PIECE_SIZE, 1, 2, 13, 4, 'canal_lock (high)', minimum=10,
                           water_only=True)
    W.assert_surfaces_lit(b, PIECE_SIZE, 1, 2, 13, 4, 'canal_lock (low)', minimum=10,
                           water_only=True)
    W.print_census(b, 'canal_lock')
    W.save(os.path.join(W.PIECES, 'canal_lock.nbt'), b, PIECE_SIZE)


if __name__ == '__main__':
    main()
