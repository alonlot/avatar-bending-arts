"""The Southern Water Tribe village, raided and rebuilt (water spec section 3; AM-22).

Canon: after the Southern Raiders most residents slept in tents of sealskin -- animal pelts over
bamboo floors, a sleeping tent at one end, ceremonial headdresses, spears and skins on the walls,
a square fire pit in the centre bordered by a single line of bricks with mats on all four sides,
a stew pot hung from the ceiling over the fire. Post-war the capital was rebuilt in ice and snow
like its sister tribe, lower and squarer: a gated compound with watchtowers, an obstacle course,
sub-level pens, a plaza and the dock.

Raided (common, 64 x 24 x 64): a poor snowfield camp -- conical and A-frame hide tents with their
poles poking out of the top, snow igloos with entrance tunnels, the elder's big tent with the
canon interior, drying racks, canoes pulled up on the shore, a lookout, a hasty gapped snow wall,
the dock and the ice-dodging lane on the sea side (east).

Rebuilt (rarer, 80 x 28 x 80): a gated ice-and-snow compound with corner watchtowers, domed
houses on square bases, a plaza with a totem pole and the tribe's emblem, an obstacle course,
sunken pens, a sea gate, the dock and the lane.

Both carry the ice-dodging lane (section 6, ruling C-7) with Plan B's start/finish markers named by
id (AM-11/AM-12: they read as air until Plan B registers them): three at each end across the lane
(dock, mid-lane buoy, far floe wall), because a marker counts a boat within 2 blocks. The lane and
the harbour water are lit from the bed with sea lanterns so they never freeze (C-5).

Vertical datum (both variants): y 0..2 below grade, y 3 is the ground block, feet stand at y 4.
The structure JSON uses start_height -4 so y 3 replaces the natural top block. Sea bed y 0, water
y 1..2.

    python build_scripts/water/southern_village.py     # writes southern_village_raided.nbt
                                                        #    and southern_village_rebuilt.nbt
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import water_nbt as W
import village_kit as K

RAIDED_SIZE = (64, 24, 64)
REBUILT_SIZE = (80, 28, 80)
LOOT = 'avatarbending:chests/water/southern_village'
G = 3          # ground block layer
F = 4          # foot level
SNOW = 'minecraft:snow_block'
GROUND = [(SNOW, 9), ('minecraft:white_concrete_powder', 1)]
HEADDRESS = {'display': ('compound', {
    'color': ('int', 0xE8E4D8),
    'Name': ('string', '{"text":"Ceremonial Headdress","italic":false}')})}
SPEAR = 'avatarbending:bone_spear'          # Plan B item: an empty frame until B lands (AM-11)
TRIM = 'minecraft:light_blue_concrete'


class Village:
    """One variant's geometry: where the land ends, where the lane runs."""

    def __init__(self, size, shore_x, lane_x0):
        self.size = size
        self.shore_x = shore_x
        self.lane_x0, self.lane_x1 = lane_x0, lane_x0 + 6          # 7 wide
        self.dock_x = lane_x0 - 1
        self.wall_x = self.lane_x1 + 1
        self.start_z, self.finish_z = size[2] - 8, 7
        self.marker_x = (self.dock_x, (self.lane_x0 + self.lane_x1) // 2, self.wall_x)
        self.b, self.entities, self.npcs = {}, [], []
        self.footprints = {}

    def shore(self, z):
        return int(round(self.shore_x + 2.2 * math.sin(z * 0.16) + 1.5 * math.sin(z * 0.41 + 1.3)))


# --- terrain, shore, lane --------------------------------------------------------------------

def terrain(v):
    b = v.b
    sx, sy, sz = v.size
    for z in range(sz):
        s = v.shore(z)
        for x in range(sx):
            if x < s:                                   # snowfield
                W.fill(b, x, 0, z, x, G - 1, z, SNOW)
                W.put(b, (x, G, z), W.tex(GROUND, x, G, z, 61))
            elif x < s + 3:                             # beach: one step down, gravel and snow
                W.fill(b, x, 0, z, x, G - 2, z, SNOW)
                beach = [('minecraft:snow_block', 3), ('minecraft:gravel', 1)] if x == s else \
                    [('minecraft:gravel', 3), ('minecraft:snow_block', 1)]
                W.put(b, (x, G - 1, z), W.tex(beach, x, 2, z, 62))
                W.fill(b, x, G, z, x, G + 3, z, K.AIR)
            else:                                       # sea: bed y0, water y1..2
                bed = 'minecraft:sea_lantern' if (x + 5 * z) % 13 == 0 else \
                    W.tex([('minecraft:gravel', 2), ('minecraft:packed_ice', 1)], x, 0, z, 63)
                W.put(b, (x, 0, z), bed)
                W.water(b, (x, 1, z))
                W.water(b, (x, 2, z))
                W.fill(b, x, G, z, x, G + 3, z, K.AIR)


def ice_dodging_lane(v):
    """The lane: a plank dock on its west side, a broken chain of packed-ice floes on its east,
    floes to steer between inside it, and three markers across each end."""
    b = v.b
    sz = v.size[2]
    for z in range(3, sz - 3):
        # the dock: spruce deck at ground height on log posts
        W.put(b, (v.dock_x, G, z), 'minecraft:spruce_planks')
        if z % 4 == 1:
            W.log(b, (v.dock_x, 0, z), 'minecraft:spruce_log')
            W.log(b, (v.dock_x, 1, z), 'minecraft:spruce_log')
            W.log(b, (v.dock_x, 2, z), 'minecraft:spruce_log')
            W.put(b, (v.dock_x, F, z), 'minecraft:spruce_fence')       # mooring post
        # the far floe wall: packed ice, a gap now and then for the swell
        if W.noise(z, 0, 0, 64) > 0.15:
            W.put(b, (v.wall_x, 2, z), 'minecraft:packed_ice')
            W.put(b, (v.wall_x, 1, z), 'minecraft:packed_ice')
            if W.noise(z, 1, 0, 65) < 0.55:
                W.put(b, (v.wall_x, G, z), 'minecraft:packed_ice')
                if W.noise(z, 2, 0, 66) < 0.4:
                    W.put(b, (v.wall_x, F, z), SNOW)
    # the dock meets the shore with a wide landing
    for z in range(v.start_z - 2, v.start_z + 3):
        for x in range(v.shore(z), v.dock_x):
            W.put(b, (x, G, z), 'minecraft:spruce_planks')
            if (x + z) % 3 == 0:
                W.fill(b, x, 0, z, x, 2, z, 'minecraft:spruce_log', {'axis': 'y'})
    # floes in the lane, staggered left and right, some two blocks long
    for z in range(v.finish_z + 3, v.start_z - 2, 4):
        x = v.lane_x0 + 1 + int(W.noise(z, 0, 0, 67) * 5)
        W.put(b, (x, 2, z), 'minecraft:packed_ice')
        if W.noise(z, 1, 0, 68) < 0.5:
            W.put(b, (min(v.lane_x1, x + 1), 2, z), 'minecraft:packed_ice')
        if W.noise(z, 2, 0, 69) < 0.35:
            W.put(b, (x, G, z), 'minecraft:packed_ice')
    # icebergs out to sea beyond the floe wall
    for i, (bz, br, bh) in enumerate(((12, 2.2, 4), (27, 1.6, 3), (44, 2.5, 5))):
        bx = v.wall_x + 2 + (i % 2)
        if bx + 1 >= v.size[0]:
            continue
        for x, z in K.disc(bx, bz * v.size[2] // 64, br):
            if v.wall_x < x < v.size[0]:
                top = G + int(bh * (1 - math.hypot(x - bx, z - bz * v.size[2] // 64) / (br + 1.0)))
                for y in range(1, top + 1):
                    W.put(b, (x, y, z), 'minecraft:packed_ice')
                W.put(b, (x, top + 1, z), SNOW)
    for x in v.marker_x:
        y = G if x == v.dock_x else 2
        W.put(b, (x, y, v.start_z), 'avatarbending:ice_dodging_start')
        W.put(b, (x, y, v.finish_z), 'avatarbending:ice_dodging_finish')
    # two canoes waiting at the start (vanilla spruce boats: the lane is run in a boat)
    for k, z in enumerate((v.start_z + 2, v.start_z - 2)):
        v.entities.append(W.entity(v.lane_x0 + 2 + 2 * k + 0.5, 2.1, z + 0.5, {
            'id': 'minecraft:boat', 'Type': 'spruce',
            'Rotation': ('list', 'float', [('float', 180.0), ('float', 0.0)])}))


# --- hide tents --------------------------------------------------------------------------------

SKINS = [
    [('minecraft:mushroom_stem', 6), ('minecraft:white_wool', 2)],            # pale sealskin
    [('minecraft:packed_mud', 6), ('minecraft:brown_wool', 1)],               # tanned
    [('minecraft:brown_wool', 6), ('minecraft:brown_terracotta', 2)],         # dark hide
    [('minecraft:mushroom_stem', 5), ('minecraft:light_gray_wool', 2)],       # weathered pale hide
]
BANDS = ('minecraft:blue_wool', 'minecraft:light_blue_wool', None, 'minecraft:blue_wool')


def skin(kind, salt):
    pal = SKINS[kind]

    def material(x, y, z):
        # patches, not speckle: the hides are sewn in pieces two or three blocks across
        return W.tex(pal, x // 2, y // 2, z // 3, salt)
    return material


def poles_out(b, cx, top, cz, n, salt, wood='minecraft:spruce_fence'):
    """Tent poles bundled at the smoke hole, fanning out above the apex."""
    for k in range(n):
        a = 2 * math.pi * (k + W.noise(cx, k, cz, salt) * 0.5) / n
        for i in range(0, 4):
            x = cx + int(round(i * 0.55 * math.cos(a)))
            z = cz + int(round(i * 0.55 * math.sin(a)))
            W.put(b, (x, top + i, z), wood)


def cone_tent(v, cx, cz, radius, height, kind, salt, door='east', loot=False, pelts=True, band=None):
    """A conical hide tent: skins over a ring of poles that poke out of the smoke hole."""
    b = v.b
    mat = skin(kind, salt)
    if band:
        base = mat
        mat = lambda x, y, z: band if y == F + 1 else base(x, y, z)
    K.cone_shell(b, cx, cz, F, radius, height, mat)
    apex = F + height
    # the smoke hole: the top two layers open, the poles fanning out of it
    for y in (apex - 1, apex):
        for x, z in K.disc(cx, cz, 0.6):
            W.put(b, (x, y, z), K.AIR)
    poles_out(b, cx, apex - 1, cz, 5, salt)
    # floor: bamboo under pelts
    for x, z in K.disc(cx, cz, radius - 1.2):
        W.put(b, (x, G, z), 'minecraft:bamboo_planks')
        if pelts and W.noise(x // 2, 0, z // 2, salt + 1) < 0.6:
            W.put(b, (x, F, z), W.tex([('minecraft:brown_carpet', 3), ('minecraft:white_carpet', 2),
                                       ('minecraft:light_gray_carpet', 1)], x // 2, 1, z // 2, salt + 2))
    # the door: a gap two high with a pole either side
    dx, dz = {'east': (1, 0), 'west': (-1, 0), 'south': (0, 1), 'north': (0, -1)}[door]
    r = int(round(radius))
    for k in range(r - 2, r + 2):
        for y in (F, F + 1):
            p = (cx + dx * k, y, cz + dz * k)
            if b.get(p, (K.AIR,))[0] != K.AIR:
                W.put(b, p, K.AIR)
    ox, oz = cx + dx * r, cz + dz * r
    for side in (-1, 1):
        px, pz = ox + dz * side, oz + dx * side
        for y in (F, F + 1, F + 2):
            W.put(b, (px, y, pz), 'minecraft:spruce_fence')
    if loot:
        W.chest(b, (cx - dx * (r - 2), F, cz - dz * (r - 2)), door, LOOT)
    return (ox + dx, F, oz + dz)


def a_frame_tent(v, x0, z0, length, half, kind, salt, axis='x', door_at_start=True, loot=False, band=None):
    """A ridge tent: hides over an A of poles, the poles crossing above both ends of the ridge."""
    b = v.b
    mat = skin(kind, salt)
    height = half + 1

    def at(u, w, y):          # u along the ridge, w across it
        return (x0 + u, y, z0 + w) if axis == 'x' else (x0 + w, y, z0 + u)
    for u in range(length):
        end = u in (0, length - 1)
        for h in range(height + 1):
            wmax = half - h
            for w in range(-half, half + 1):
                if abs(w) > max(wmax, 0):
                    continue
                p = at(u, w, F + h)
                door_u = 0 if door_at_start else length - 1
                if abs(w) >= wmax or h == height or (end and u != door_u):
                    W.put(b, p, band if band and h == 1 and abs(w) >= wmax else mat(*p))
                else:
                    W.put(b, p, K.AIR)
        for w in range(-half + 1, half):
            p = at(u, w, G)
            W.put(b, p, 'minecraft:bamboo_planks')
            if W.noise(u // 2, 0, w, salt) < 0.55:
                W.put(b, at(u, w, F), 'minecraft:brown_carpet' if (u // 2 + w) % 3 else 'minecraft:white_carpet')
    ridge = F + height
    for u in range(-1, length + 1):
        W.put(b, at(u, 0, ridge + 1), 'minecraft:spruce_fence')
    for u in (-1, length):           # crossed poles above both ends
        for s in (-1, 1):
            W.put(b, at(u, s, ridge + 2), 'minecraft:spruce_fence')
            W.put(b, at(u, 2 * s, ridge + 3), 'minecraft:spruce_fence')
    du = 0 if door_at_start else length - 1
    for h in range(0, 2):
        W.put(b, at(du, 0, F + h), K.AIR)
    for w in (-1, 1):
        W.put(b, at(du, w, F), K.AIR)
    if loot:
        lu = length - 2 if door_at_start else 1
        W.chest(b, at(lu, half - 1, F), 'north' if axis == 'x' else 'west', LOOT)
    return at(-1 if door_at_start else length, 0, F)


def igloo(v, cx, cz, r, salt, door='south'):
    """A snow-block igloo with a short arched entrance tunnel."""
    b = v.b
    # snow bricks laid in courses: alternate rows of snow block and the slightly greyer
    # concrete, so the dome shows its spiral of cut blocks instead of a white blur
    mat = lambda x, y, z: SNOW if (y + (x + z) // 3) % 2 else 'minecraft:white_concrete'
    K.dome(b, cx, F, cz, r + 0.5, r + 0.6, r + 0.5, mat)
    for x, z in K.disc(cx, cz, r - 0.5):
        if W.noise(x, 0, z, salt) < 0.5:
            W.put(b, (x, F, z), 'minecraft:white_carpet' if (x + z) % 2 else 'minecraft:light_gray_carpet')
    dx, dz = {'east': (1, 0), 'west': (-1, 0), 'south': (0, 1), 'north': (0, -1)}[door]
    rr = int(r + 0.5)
    for k in range(rr - 1, rr + 3):
        for w in (-1, 0, 1):
            for h in (0, 1, 2):
                p = (cx + dx * k + dz * w, F + h, cz + dz * k + dx * w)
                corner = abs(w) == 1 and h == 2
                if w == 0 and h < 2:
                    W.put(b, p, K.AIR)
                elif not corner:
                    W.put(b, p, mat(*p))
    return (cx + dx * (rr + 3), F, cz + dz * (rr + 3))


def drying_rack(v, x, z, length, axis, salt):
    """Two posts and a pole, hides and fish hung from it."""
    b = v.b
    for u in (0, length - 1):
        p = (x + u, z) if axis == 'x' else (x, z + u)
        for y in (F, F + 1):
            W.put(b, (p[0], y, p[1]), 'minecraft:spruce_fence')
    for u in range(length):
        p = (x + u, z) if axis == 'x' else (x, z + u)
        W.log(b, (p[0], F + 2, p[1]), 'minecraft:stripped_spruce_log', axis)
    hides = ['minecraft:brown_wall_banner', 'minecraft:white_wall_banner', 'minecraft:light_gray_wall_banner']
    for u in range(1, length - 1):
        p = (x + u, z) if axis == 'x' else (x, z + u)
        face = 'south' if axis == 'x' else 'east'
        q = (p[0], F + 2, p[1] + 1) if axis == 'x' else (p[0] + 1, F + 2, p[1])
        if W.noise(u, 0, x + z, salt) < 0.7:
            W.put(b, q, hides[int(W.noise(u, 1, x, salt) * 3)], {'facing': face}, {'id': 'minecraft:banner'})
        frame_dir = 'north' if axis == 'x' else 'west'
        fq = (p[0], F + 2, p[1] - 1) if axis == 'x' else (p[0] - 1, F + 2, p[1])
        v.entities.append(W.item_frame(fq[0], fq[1], fq[2], frame_dir,
                                       'minecraft:cod' if u % 2 else 'minecraft:salmon'))


def canoe(v, x, z, length, axis):
    """A dark wooden canoe pulled up on the shore, prow and stern raised."""
    b = v.b
    for u in range(length):
        p = (x + u, F, z) if axis == 'x' else (x, F, z + u)
        ground = b.get((p[0], G, p[2]))
        if not ground or ground[0] == K.AIR:          # on the beach step
            p = (p[0], G, p[2])
        if u == 0:
            W.stair(b, p, 'minecraft:dark_oak_stairs', 'west' if axis == 'x' else 'north')
        elif u == length - 1:
            W.stair(b, p, 'minecraft:dark_oak_stairs', 'east' if axis == 'x' else 'south')
        else:
            W.slab(b, p, 'minecraft:dark_oak_slab')


# --- the elder's tent -----------------------------------------------------------------------

def frame_on_wall(v, cx, cz, y, direction, item, tag=None):
    """Walk from the centre toward `direction` until the next cell is the tent skin, hang a
    frame there facing back into the room."""
    b = v.b
    dx, dz = {'east': (1, 0), 'west': (-1, 0), 'south': (0, 1), 'north': (0, -1)}[direction]
    back = {'east': 'west', 'west': 'east', 'south': 'north', 'north': 'south'}[direction]
    x, z = cx, cz
    for _ in range(20):
        n = b.get((x + dx, y, z + dz))
        if n and n[0] != K.AIR and K.standable(n[0]):
            v.entities.append(W.item_frame(x, y, z, back, item, tag))
            return (x, y, z)
        x, z = x + dx, z + dz
    raise AssertionError('no wall for a frame from %s toward %s' % ((cx, y, cz), direction))


def elder_tent(v, cx, cz):
    """The elder's tent (Gran-Gran's in the show): pelts over a bamboo floor, the square fire pit
    with one course of bricks, mats on four sides, the stew pot hung on a chain from a cross-pole,
    headdresses, spears and skins on the walls, a sleeping tent at the far end."""
    b = v.b
    radius, height = 7.4, 12
    door = cone_tent(v, cx, cz, radius, height, 1, 301, door='east', pelts=True, band='minecraft:blue_wool')
    # clear the floor ring round the pit of pelts, then build the pit
    for x in range(cx - 3, cx + 4):
        for z in range(cz - 3, cz + 4):
            W.put(b, (x, F, z), K.AIR)
            W.put(b, (x, G, z), 'minecraft:bamboo_planks')
    for x in range(cx - 1, cx + 2):
        for z in range(cz - 1, cz + 2):
            W.put(b, (x, G, z), 'minecraft:coarse_dirt')
            W.put(b, (x, F, z), K.AIR)
    W.put(b, (cx, F, cz), 'minecraft:campfire', {'lit': 'true', 'signal_fire': 'false',
                                                 'facing': 'east', 'waterlogged': 'false'})
    for x in range(cx - 2, cx + 3):                   # the single course of bricks
        for z in range(cz - 2, cz + 3):
            if x in (cx - 2, cx + 2) or z in (cz - 2, cz + 2):
                W.put(b, (x, F, z), 'minecraft:brick_slab', {'type': 'bottom', 'waterlogged': 'false'})
    for k in (-1, 0, 1):                              # woven mats on all four sides
        for x, z in ((cx + k, cz - 3), (cx + k, cz + 3), (cx - 3, cz + k), (cx + 3, cz + k)):
            W.put(b, (x, F, z), 'minecraft:yellow_carpet')
            W.put(b, (x, G, z), 'minecraft:bamboo_mosaic')
    # the stew pot: a cauldron hung on a chain from a cross-pole lashed across the upper tent
    pole_y = F + 8
    for x in range(cx - 3, cx + 4):
        if b.get((x, pole_y, cz), (K.AIR,))[0] == K.AIR:
            W.log(b, (x, pole_y, cz), 'minecraft:stripped_spruce_log', 'x')
    for y in range(F + 3, pole_y):
        W.put(b, (cx, y, cz), 'minecraft:chain', {'axis': 'y', 'waterlogged': 'false'})
    W.put(b, (cx, F + 2, cz), 'minecraft:cauldron')
    # the sleeping tent at the far (west) end: a low white hide shelter over furs
    sx = cx - 5
    for z in range(cz - 2, cz + 3):
        W.put(b, (sx, F, z), 'minecraft:white_carpet')
        W.put(b, (sx + 1, F, z), 'minecraft:white_carpet')
        if b.get((sx, F + 2, z), (K.AIR,))[0] == K.AIR:
            W.put(b, (sx, F + 2, z), 'minecraft:white_wool')
        W.put(b, (sx + 1, F + 2, z), 'minecraft:white_wool')
        W.put(b, (sx + 2, F + 1, z), 'minecraft:white_wool' if z in (cz - 2, cz + 2) else K.AIR)
    W.put(b, (sx + 2, F + 1, cz - 1), 'minecraft:white_wool')
    W.put(b, (sx + 2, F + 1, cz + 1), 'minecraft:white_wool')
    W.chest(b, (cx - 3, F, cz + 4), 'north', LOOT)
    W.put(b, (cx + 3, F, cz - 4), 'minecraft:barrel', {'facing': 'up', 'open': 'false'})
    # headdresses, spears and skins on the walls
    frame_on_wall(v, cx, cz - 1, F + 2, 'north', 'minecraft:leather_helmet', ('compound', HEADDRESS))
    frame_on_wall(v, cx + 1, cz - 1, F + 2, 'north', SPEAR)
    frame_on_wall(v, cx - 1, cz - 1, F + 2, 'north', 'minecraft:rabbit_hide')
    frame_on_wall(v, cx, cz + 1, F + 2, 'south', 'minecraft:leather_helmet', ('compound', HEADDRESS))
    frame_on_wall(v, cx + 1, cz + 1, F + 2, 'south', SPEAR)
    frame_on_wall(v, cx - 1, cz + 1, F + 2, 'south', 'minecraft:leather')
    frame_on_wall(v, cx + 2, cz - 2, F + 1, 'north', 'minecraft:bone')
    frame_on_wall(v, cx + 2, cz + 2, F + 1, 'south', 'minecraft:rabbit_hide')
    # skins pinned to the hide walls
    for (x, z, face) in ((cx - 2, cz - 5, 'south'), (cx - 2, cz + 5, 'north')):
        while b.get((x, F + 1, z), (K.AIR,))[0] != K.AIR:
            z += 1 if face == 'south' else -1
        W.put(b, (x, F + 1, z), 'minecraft:brown_wall_banner', {'facing': face}, {'id': 'minecraft:banner'})
    W.npc_point(v.npcs, cx + 2, F, cz + 3, 'southern_elder', 'north')
    W.npc_point(v.npcs, cx + 4, F, cz, 'child', 'west')
    return door


# --- raided ----------------------------------------------------------------------------------

def track(v, label, fn, *args, **kw):
    """Run one feature and record the columns it builds on above ground; a later feature that
    builds on the same columns is a layout bug (tents through tents)."""
    before = {p: v.b[p] for p in v.b if p[1] >= F}
    out = fn(*args, **kw)
    cols = {(p[0], p[2]) for p, val in v.b.items()
            if p[1] >= F and val[0] != K.AIR and before.get(p) != val}
    for other, ocols in v.footprints.items():
        clash = cols & ocols
        if clash:
            raise AssertionError('%s overlaps %s at %d columns, e.g. %s' % (label, other, len(clash), sorted(clash)[:4]))
    v.footprints[label] = cols
    return out


WALL_C, WALL_R = (50.0, 32.0), (48.0, 37.0)


def wall_e(x, z):
    return math.hypot((x - WALL_C[0]) / WALL_R[0], (z - WALL_C[1]) / WALL_R[1])


def snow_wall_raided(v):
    """The hasty wall: an arc of packed snow round the landward side, three high and two thick,
    sharpened stakes along its crest, breached and slumped to drifts where the raiders broke
    through; the gate is a gap between two lashed posts."""
    b = v.b
    for x in range(0, v.size[0]):
        for z in range(0, v.size[2]):
            e = wall_e(x, z)
            if not (0.965 <= e <= 1.012) or x >= v.shore(z) - 2:
                continue
            if abs(z - 33) <= 1 and x < 12:                   # the gate
                continue
            n = W.noise(x // 3, 0, z // 3, 70)
            if n < 0.2:                                      # a breach: a slumped drift
                W.put(b, (x, F, z), SNOW)
                W.put(b, (x, F + 1, z), 'minecraft:snow', {'layers': str(2 + int(W.noise(x, 1, z, 71) * 5))})
                continue
            h = 3 if W.noise(x // 2, 1, z // 2, 72) < 0.6 else 2
            for y in range(F, F + h):
                W.put(b, (x, y, z), SNOW)
            if e < 0.985 and W.noise(x, 2, z, 73) < 0.3:     # stakes on the inner crest
                W.put(b, (x, F + h, z), 'minecraft:spruce_fence')
                W.put(b, (x, F + h + 1, z), 'minecraft:spruce_fence')
            elif W.noise(x, 4, z, 73) < 0.25:
                W.put(b, (x, F + h, z), 'minecraft:snow', {'layers': '3'})
    for z in (31, 35):                                      # lashed gate posts
        x = next(x for x in range(0, 20) if wall_e(x, z) >= 0.965)
        for y in range(F, F + 5):
            W.log(b, (x, y, z), 'minecraft:spruce_log')
        W.put(b, (x, F + 5, z), 'minecraft:spruce_fence')


def lookout(v, x, z):
    """A spruce-pole lookout: four legs, cross-braces, a railed platform under a hide roof,
    the ladder lashed against one leg."""
    b = v.b
    top = F + 10
    for dx, dz in ((0, 0), (3, 0), (0, 3), (3, 3)):
        for y in range(F, top):
            W.log(b, (x + dx, y, z + dz), 'minecraft:spruce_log')
    for y in (F + 3, F + 7):
        for k in (1, 2):
            W.put(b, (x + k, y, z), 'minecraft:spruce_fence')
            W.put(b, (x + k, y, z + 3), 'minecraft:spruce_fence')
            W.put(b, (x, y, z + k), 'minecraft:spruce_fence')
            W.put(b, (x + 3, y, z + k), 'minecraft:spruce_fence')
    for dx in range(-1, 5):
        for dz in range(-1, 5):
            W.put(b, (x + dx, top, z + dz), 'minecraft:spruce_planks')
            if dx in (-1, 4) or dz in (-1, 4):
                W.put(b, (x + dx, top + 1, z + dz), 'minecraft:spruce_fence')
    for y in range(F, top + 1):                         # ladder on the inner face of the
        W.put(b, (x + 1, y, z), 'minecraft:ladder', {'facing': 'east', 'waterlogged': 'false'})
    W.put(b, (x + 1, top, z), 'minecraft:ladder', {'facing': 'east', 'waterlogged': 'false'})
    # hide roof
    K.cone_shell(b, x + 1.5, z + 1.5, top + 3, 3.6, 4, skin(2, 401), interior=None)
    for dx, dz in ((-1, -1), (4, -1), (-1, 4), (4, 4)):
        W.put(b, (x + dx, top + 2, z + dz), 'minecraft:spruce_fence')
    poles_out(b, x + 2, top + 6, z + 2, 4, 402)
    W.npc_point(v.npcs, x + 2, top + 1, z + 2, 'warrior', 'east')


TENT_HUB = (32, 33)


def facing_hub(x, z, hub):
    dx, dz = hub[0] - x, hub[1] - z
    if abs(dx) >= abs(dz):
        return 'east' if dx > 0 else 'west'
    return 'south' if dz > 0 else 'north'


DIRS = {'east': (1, 0), 'west': (-1, 0), 'south': (0, 1), 'north': (0, -1)}


def free_door(x, z, r, hub, others):
    """The doorway direction nearest the hub whose threshold is clear of every other feature,
    or None."""
    order = sorted(DIRS, key=lambda d: -(DIRS[d][0] * (hub[0] - x) + DIRS[d][1] * (hub[1] - z)))
    for d in order:
        px, pz = x + DIRS[d][0] * (r + 3), z + DIRS[d][1] * (r + 3)
        if all(math.hypot(px - ox, pz - oz) > orr + 1.5 for ox, oz, orr in others) and \
                wall_e(px, pz) < 0.96:
            return d
    return None


def scatter(v, specs, taken, salt):
    """Place features (radius r) inside the wall on dry land, clear of each other and of each
    other's doorways; deterministic candidate walk over the noise field."""
    placed, doors, thresholds = [], [], []
    for i, r in enumerate(specs):
        best = None
        for k in range(1500):
            x = 4 + int(W.noise(i, k, 0, salt) * 42)
            z = 3 + int(W.noise(i, k, 1, salt) * 58)
            if any(wall_e(x + dx, z + dz) > 0.965 for dx, dz in ((r, 0), (-r, 0), (0, r), (0, -r))):
                continue
            if x + r + 2 >= v.shore(z) or z - r < 1 or z + r > v.size[2] - 2:
                continue
            if any(math.hypot(x - px, z - pz) < r + pr + 1.8 for px, pz, pr in taken + placed):
                continue
            if any(math.hypot(x - px, z - pz) < r + pr for px, pz, pr in thresholds):
                continue
            door = free_door(x, z, r, TENT_HUB, taken + placed + thresholds)
            if door is None:
                continue
            score = math.hypot(x - TENT_HUB[0], z - TENT_HUB[1]) + 14 * W.noise(i, k, 2, salt)
            if best is None or score < best[0]:
                best = (score, x, z, door)
        if best is None:
            raise AssertionError('no room for feature %d (r=%s)' % (i, r))
        placed.append((best[1], best[2], r))
        doors.append(best[3])
        d = DIRS[best[3]]
        thresholds.append((best[1] + d[0] * (r + 3), best[2] + d[1] * (r + 3), 1.2))
    return list(zip(placed, doors))


def trodden_paths(v, doors, hub):
    """Packed paths of trodden snow from every door to the hub by the cook fire."""
    b = v.b
    for d in doors:
        for (x, z) in K.line(d[0], d[2], hub[0], hub[1]):
            for (px, pz) in ((x, z), (x + 1, z)):
                cell = b.get((px, G, pz))
                above = b.get((px, F, pz))
                if cell and cell[0] in (SNOW, 'minecraft:white_concrete_powder') and \
                        (above is None or above[0] in (K.AIR, 'minecraft:snow')):
                    W.put(b, (px, G, pz), W.tex([('minecraft:white_concrete', 3), (SNOW, 1)], px, 0, pz, 76))
                    if above:
                        del b[(px, F, pz)]


def _free(b, x0, z0, x1, z1, y=F):
    for x in range(x0 - 1, x1 + 2):
        for z in range(z0 - 1, z1 + 2):
            g = b.get((x, G, z))
            if not g or g[0] not in (SNOW, 'minecraft:white_concrete_powder'):
                return False
            for yy in range(y, y + 4):
                c = b.get((x, yy, z))
                if c and c[0] != K.AIR:
                    return False
    return True


def camp_props(v):
    """The clutter of a poor camp in the gaps: hides stretched on frames, woodpiles, stores of
    dried kelp and barrels, sleds, snow mounds."""
    b = v.b
    placed = 0
    for k in range(3000):
        if placed >= 22:
            break
        x = 3 + int(W.noise(k, 0, 0, 390) * 44)
        z = 2 + int(W.noise(k, 1, 0, 390) * 60)
        if wall_e(x, z) > 0.93 or x > v.shore(z) - 3:
            continue
        kind = int(W.noise(k, 2, 0, 390) * 5)
        along_x = W.noise(k, 3, 0, 390) < 0.5
        if kind == 0:                                   # a hide stretched on a frame
            x1, z1 = (x + 2, z) if along_x else (x, z + 2)
            if not _free(b, x, z, x1, z1):
                continue
            for u in range(3):
                px, pz = (x + u, z) if along_x else (x, z + u)
                for y in (F, F + 1, F + 2):
                    if u in (0, 2) or y == F + 2:
                        W.put(b, (px, y, pz), 'minecraft:spruce_fence')
                if u == 1:
                    W.put(b, (px, F + 1, pz), W.tex([('minecraft:brown_wool', 1), ('minecraft:mushroom_stem', 1),
                                                     ('minecraft:light_gray_wool', 1)], k, 0, 0, 391))
        elif kind == 1:                                 # a woodpile
            x1, z1 = (x + 2, z + 1) if along_x else (x + 1, z + 2)
            if not _free(b, x, z, x1, z1):
                continue
            for px in range(x, x1 + 1):
                for pz in range(z, z1 + 1):
                    W.log(b, (px, F, pz), 'minecraft:spruce_log', 'x' if along_x else 'z')
                    if W.noise(px, 1, pz, 392) < 0.5:
                        W.log(b, (px, F + 1, pz), 'minecraft:spruce_log', 'x' if along_x else 'z')
        elif kind == 2:                                 # stores
            if not _free(b, x, z, x + 1, z + 1):
                continue
            W.put(b, (x, F, z), 'minecraft:barrel', {'facing': 'up', 'open': 'false'})
            W.put(b, (x + 1, F, z), 'minecraft:dried_kelp_block')
            W.put(b, (x, F, z + 1), 'minecraft:dried_kelp_block')
            if W.noise(k, 4, 0, 393) < 0.5:
                W.put(b, (x, F + 1, z), 'minecraft:dried_kelp_block')
        elif kind == 3:                                 # a sled
            x1, z1 = (x + 2, z) if along_x else (x, z + 2)
            if not _free(b, x, z, x1, z1):
                continue
            for u in range(3):
                px, pz = (x + u, z) if along_x else (x, z + u)
                W.put(b, (px, F, pz), 'minecraft:spruce_trapdoor', {
                    'facing': 'north', 'half': 'bottom', 'open': 'false', 'powered': 'false',
                    'waterlogged': 'false'})
            px, pz = (x + 2, z) if along_x else (x, z + 2)
            W.put(b, (px, F + 1, pz), 'minecraft:spruce_fence')
        else:                                           # a drift mound
            if not _free(b, x - 1, z - 1, x + 1, z + 1):
                continue
            for px, pz in K.disc(x, z, 1.8):
                W.put(b, (px, F, pz), SNOW if (px, pz) == (x, z) else 'minecraft:snow',
                      None if (px, pz) == (x, z) else {'layers': str(3 + int(W.noise(px, 0, pz, 394) * 4))})
            W.put(b, (x, F + 1, z), 'minecraft:snow', {'layers': '3'})
        placed += 1


def raided():
    v = Village(RAIDED_SIZE, shore_x=47, lane_x0=55)
    b = v.b
    terrain(v)
    snow_wall_raided(v)
    doors = []
    elder = (22, 33, 8.0)
    lookout_c = (44, 9, 4.0)
    fire_c = (40, 31, 3.0)
    doors.append(track(v, 'elder', elder_tent, v, elder[0], elder[1]))
    taken = [elder, lookout_c, fire_c, (31, 33, 2.0), (44, 20, 3.0), (44, 42, 2.5), (43, 53, 3.0)]
    taken += [(v.shore(z) - 1, z, 2.6) for z in (25, 34, 46, 57)]
    taken += [(v.shore(z) - 3, z, 2.5) for z in range(v.start_z - 3, v.start_z + 4, 2)]
    cone_specs = [4.8, 3.4, 4.2, 4.4, 3.6]
    aframe_specs = [4.2, 3.6]
    igloo_specs = [4.0, 3.8, 3.4]
    kinds = [('igloo', r) for r in igloo_specs] + [('cone', r) for r in cone_specs] + \
        [('aframe', r) for r in aframe_specs]
    spots = scatter(v, [r for _, r in kinds], taken, 380)
    count = {'igloo': 0, 'cone': 0, 'aframe': 0}
    for (kind_name, _), ((x, z, r), door) in zip(kinds, spots):
        j = count[kind_name]
        count[kind_name] += 1
        if kind_name == 'cone':
            kind = (2, 1, 3, 2, 1, 3, 2)[j]
            h = int(round(r * (1.5 + 0.9 * W.noise(j, 0, 0, 381))))
            doors.append(track(v, 'tent%d' % j, cone_tent, v, x, z, r - 0.4, h, kind, 310 + j,
                               door=door, loot=(j == 3), band=BANDS[j % 4]))
        elif kind_name == 'aframe':
            axis = 'x' if door in ('east', 'west') else 'z'
            length, half = (7, 3) if j == 0 else (6, 2)
            x0 = x - length // 2 if axis == 'x' else x
            z0 = z if axis == 'x' else z - length // 2
            doors.append(track(v, 'aframe%d' % j, a_frame_tent, v, x0, z0, length, half, (2, 1, 3)[j],
                               330 + j, axis=axis, door_at_start=door in ('west', 'north'),
                               band=BANDS[j]))
        else:
            doors.append(track(v, 'igloo%d' % j, igloo, v, x, z, r - 0.7, 340 + j, door))
    for i, (x, z, n, axis) in enumerate(((44, 18, 5, 'z'), (44, 40, 4, 'z'), (43, 51, 5, 'z'))):
        track(v, 'rack%d' % i, drying_rack, v, x, z, n, axis, 350 + i)
    for i, z in enumerate((25, 34, 46, 57)):
        x = v.shore(z) - 3 + i % 2
        track(v, 'canoe%d' % i, canoe, v, x, z, 5, 'x')
    track(v, 'lookout', lookout, v, lookout_c[0] - 2, lookout_c[1] - 2)
    ice_dodging_lane(v)
    # the outdoor cook fire by the shore: a stone ring, logs to sit on
    fx, fz = fire_c[0], fire_c[1]
    for x in range(fx - 1, fx + 2):
        for z in range(fz - 1, fz + 2):
            if (x, z) != (fx, fz):
                W.put(b, (x, F, z), 'minecraft:cobblestone_slab', {'type': 'bottom', 'waterlogged': 'false'})
    W.put(b, (fx, F, fz), 'minecraft:campfire', {'lit': 'true', 'signal_fire': 'false',
                                                 'facing': 'north', 'waterlogged': 'false'})
    for z in range(fz - 1, fz + 2):
        W.log(b, (fx - 3, F, z), 'minecraft:spruce_log', 'z')
    for x in range(fx - 1, fx + 2):
        W.log(b, (x, F, fz + 3), 'minecraft:spruce_log', 'x')
    camp_props(v)
    trodden_paths(v, doors, (fx - 1, fz - 2))
    trodden_paths(v, [(v.shore(v.start_z) - 4, F, v.start_z)], (fx - 1, fz - 2))
    # drifts banked against the tents and the wall (accents, not a blanket); none near a fire
    fires = [p for p, val in b.items() if W._emission(val[0], val[1]) > 10]
    for (x, y, z), val in list(b.items()):
        if y != G or val[0] not in (SNOW, 'minecraft:white_concrete_powder') or (x, F, z) in b:
            continue
        if any(abs(x - p[0]) + abs(F - p[1]) + abs(z - p[2]) < 6 for p in fires):
            continue
        near = sum(1 for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))
                   if any(t in b.get((x + dx, F, z + dz), (K.AIR,))[0]
                          for t in ('snow_block', 'wool', 'terracotta', 'mud', 'stem')))
        mound = W.noise(x // 6, 7, z // 6, 77) > 0.8 and W.noise(x, 8, z, 78) < 0.6
        if (near and W.noise(x, 5, z, 74) < 0.5) or mound:
            W.put(b, (x, F, z), 'minecraft:snow', {'layers': str(1 + int(W.noise(x, 6, z, 75) * (4 if near else 2)))})
    for i, d in enumerate(doors):
        if i in (1, 3, 5, 9, 12, 15):
            W.npc_point(v.npcs, d[0], d[1], d[2], 'villager', 'north')
    W.npc_point(v.npcs, fx + 2, F, fz, 'villager', 'west')
    W.npc_point(v.npcs, fx - 2, F, fz - 2, 'villager', 'east')
    W.npc_point(v.npcs, 30, F, 38, 'child', 'south')
    W.npc_point(v.npcs, 28, F, 28, 'child', 'east')
    W.npc_point(v.npcs, 9, F, 33, 'warrior', 'west')
    # creature points (lane-creatures): polar bear dogs lying by the tent doors
    for i, d in enumerate(doors[1:]):
        if i % 3 == 0 and len([p for p in v.npcs if p['role'].startswith('creature:')]) < 4:
            W.npc_point(v.npcs, d[0], d[1], d[2] + (1 if d[2] < 60 else -1), 'creature:polar_bear_dog', 'south')
    W.npc_point(v.npcs, v.dock_x, F, v.start_z - 4 if (v.start_z - 4) % 4 != 1 else v.start_z - 5, 'warrior', 'south')
    return v, doors


# --- rebuilt ---------------------------------------------------------------------------------

ICE_WALL = [('minecraft:packed_ice', 3), (SNOW, 5)]


def ice_wall(x, y, z, corner=False, plinth=F + 1):
    """Masonry, not speckle: a packed-ice plinth and corners, snow-block courses above."""
    if y <= plinth or corner:
        return 'minecraft:packed_ice'
    return SNOW


def rounded_rect(x0, z0, x1, z1, r):
    """Cells on the outline of a rounded rectangle, plus an inside test."""
    def inside(x, z):
        cx = min(max(x, x0 + r), x1 - r)
        cz = min(max(z, z0 + r), z1 - r)
        return math.hypot(x - cx, z - cz) <= r + 0.3
    return inside


def compound_wall(v, x0, z0, x1, z1, gates):
    """The compound wall: snow and packed ice, 7 high and 2 thick, a light-blue trim course, a
    walk along the top behind crenels, rounded corners."""
    b = v.b
    inside = rounded_rect(x0, z0, x1, z1, 9)
    inner = rounded_rect(x0 + 2, z0 + 2, x1 - 2, z1 - 2, 7)
    top = F + 6
    walls = []
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if inside(x, z) and not inner(x, z):
                walls.append((x, z))
                for y in range(F, top + 1):
                    blk = TRIM if y == F + 4 else ice_wall(x, y, z, corner=(x + 2 * z) % 9 == 0)
                    W.put(b, (x, y, z), blk)
                outer = not rounded_rect(x0 + 1, z0 + 1, x1 - 1, z1 - 1, 8)(x, z)
                if outer and (x + z) % 3 != 0:
                    W.put(b, (x, top + 1, z), SNOW)
                elif outer:
                    W.slab(b, (x, top + 1, z), 'minecraft:smooth_quartz_slab')
    for (gx, gz, axis, w) in gates:
        for k in range(-w, w + 1):
            for t in range(-2, 3):
                x, z = (gx + t, gz + k) if axis == 'x' else (gx + k, gz + t)
                h = F + 3 + (1 if abs(k) < w else 0) + (1 if abs(k) < w - 1 else 0)
                for y in range(F, h + 1):
                    if (x, z) in set(walls):
                        W.put(b, (x, y, z), K.AIR)
                if abs(k) == w:
                    pass
    return walls


def gatehouse(v, gx, gz, axis, w):
    """Packed-ice towers either side of the gate, a blue-ice arch, fence-gate leaves open."""
    b = v.b
    for side in (-1, 1):
        cx, cz = (gx, gz + side * (w + 3)) if axis == 'x' else (gx + side * (w + 3), gz)
        square_tower(v, cx, cz, 2, 11, 500 + side, lantern=False)
    for k in range(-w - 1, w + 2):
        for t in (-2, -1, 0, 1, 2):
            x, z = (gx + t, gz + k) if axis == 'x' else (gx + k, gz + t)
            arch = F + 4 + (2 if abs(k) <= w - 1 else 1 if abs(k) == w else 0)
            W.put(b, (x, arch + 1, z), 'minecraft:blue_ice' if t == -2 or t == 2 else 'minecraft:packed_ice')
            W.put(b, (x, arch + 2, z), SNOW)
            for y in range(arch + 3, arch + 4):
                if t in (-2, 2) and k % 2 == 0:
                    W.put(b, (x, y, z), SNOW)
    for k in range(-w + 1, w):
        x, z = (gx + 2, gz + k) if axis == 'x' else (gx + k, gz + 2)
        W.put(b, (x, F, z), 'minecraft:spruce_fence_gate',
              {'facing': 'east' if axis == 'x' else 'south', 'open': 'true', 'powered': 'false', 'in_wall': 'false'})
    face = 'west' if axis == 'x' and gx < v.size[0] // 2 else 'east' if axis == 'x' else 'south'
    cx, cz = (gx - 2, gz) if axis == 'x' else (gx, gz + 2)
    W.facing(b, (cx, F + 8, cz), 'avatarbending:carved_ice_wave', face)


def square_tower(v, cx, cz, half, height, salt, lantern=True):
    """A watchtower: square, battered at the foot, a light-blue band, a stepped pyramid cap,
    arrow-slit windows, soul lanterns in the top room."""
    b = v.b
    top = F + height
    for y in range(F, top + 1):
        hh = half + (1 if y < F + 2 else 0)
        for x in range(cx - hh, cx + hh + 1):
            for z in range(cz - hh, cz + hh + 1):
                edge = abs(x - cx) == hh or abs(z - cz) == hh
                if hh > half and max(abs(x - cx), abs(z - cz)) == half:
                    edge = True
                if edge:
                    blk = TRIM if y in (F + 4, top - 1) else ice_wall(x, y, z, corner=abs(x - cx) == abs(z - cz))
                    W.put(b, (x, y, z), blk)
                else:
                    W.put(b, (x, y, z), K.AIR)
    for y in (F + 7, top - 3):
        for (x, z) in ((cx, cz - half), (cx, cz + half), (cx - half, cz), (cx + half, cz)):
            W.put(b, (x, y, z), 'minecraft:light_blue_stained_glass')
            W.put(b, (x, y + 1, z), 'minecraft:light_blue_stained_glass')
    W.fill(b, cx - half + 1, top - 4, cz - half + 1, cx + half - 1, top - 4, cz + half - 1, 'minecraft:spruce_planks')
    # cap: crenels, then a stepped snow pyramid with a blue-ice point
    for x in range(cx - half - 1, cx + half + 2):
        for z in range(cz - half - 1, cz + half + 2):
            if abs(x - cx) == half + 1 or abs(z - cz) == half + 1:
                W.put(b, (x, top, z), 'minecraft:packed_ice')
                if (x + z) % 2 == 0:
                    W.put(b, (x, top + 1, z), SNOW)
    for k in range(half + 1):
        for x in range(cx - half + k, cx + half - k + 1):
            for z in range(cz - half + k, cz + half - k + 1):
                W.put(b, (x, top + 1 + k, z), SNOW if k < half else 'minecraft:packed_ice')
    W.put(b, (cx, top + 2 + half, cz), 'minecraft:blue_ice')
    if lantern:
        W.lantern(b, (cx, top - 3, cz))
    # ladder inside against the wall
    for y in range(F, top - 3):
        W.put(b, (cx - half + 1, y, cz), 'minecraft:ladder', {'facing': 'east', 'waterlogged': 'false'})
    W.put(b, (cx - half + 1, top - 4, cz), 'minecraft:ladder', {'facing': 'east', 'waterlogged': 'false'})
    W.npc_point(v.npcs, cx + 1, top - 3, cz, 'warrior', 'east')


def dome_house(v, cx, cz, half_x, half_z, wall_h, salt, door='south', loot=False, elder=False):
    """A rebuilt house: a square snow-and-ice base with a trim course, a shallow snow dome on top,
    an arched door under one carved-ice block, round windows, furs inside."""
    b = v.b
    x0, x1, z0, z1 = cx - half_x, cx + half_x, cz - half_z, cz + half_z
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            edge = x in (x0, x1) or z in (z0, z1)
            W.put(b, (x, G, z), 'minecraft:spruce_planks')
            for y in range(F, F + wall_h):
                if edge:
                    blk = TRIM if y == F + wall_h - 1 else ice_wall(x, y, z, corner=x in (x0, x1) and z in (z0, z1), plinth=F)
                    W.put(b, (x, y, z), blk)
                else:
                    W.put(b, (x, y, z), K.AIR)
    top = F + wall_h
    ry = max(3.0, min(half_x, half_z) * 1.0)
    K.dome(b, cx, top, cz, half_x + 0.6, ry + 0.8, half_z + 0.6,
           lambda x, y, z: SNOW, thickness=1.3)
    tip = max(y for (x, y, z) in b if (x, z) == (cx, cz) and b[(x, y, z)][0] == SNOW)
    W.put(b, (cx, tip + 1, cz), 'minecraft:blue_ice')
    # bone ribs across the ceiling
    for x in range(x0 + 1, x1):
        if b.get((x, top, cz), (K.AIR,))[0] == K.AIR:
            W.bone(b, (x, top, cz), 'x')
    dx, dz = {'east': (1, 0), 'west': (-1, 0), 'south': (0, 1), 'north': (0, -1)}[door]
    ex, ez = (x1 if dx > 0 else x0 if dx < 0 else cx), (z1 if dz > 0 else z0 if dz < 0 else cz)
    for h in range(3):
        W.put(b, (ex, F + h, ez), K.AIR)
    W.facing(b, (ex, F + 3, ez), 'avatarbending:carved_ice_wave', door)
    for (wx, wz) in ((x0, cz), (x1, cz), (cx, z0), (cx, z1)):
        if (wx, wz) != (ex, ez) and wall_h >= 3:
            W.put(b, (wx, F + 1, wz), 'minecraft:light_blue_stained_glass')
    for x in range(x0 + 1, x1):
        for z in range(z0 + 1, z1):
            if W.noise(x // 2, 0, z // 2, salt + 2) < 0.6:
                W.put(b, (x, F, z), 'minecraft:white_carpet' if (x // 2 + z // 2) % 3 else 'minecraft:light_blue_carpet')
    W.lantern(b, (cx, top, cz) if b.get((cx, top, cz), (K.AIR,))[0] == K.AIR else (cx, F + wall_h - 1, cz),
              hanging=False, soul=True)
    if (cx, top, cz) in b and b[(cx, top, cz)][0] == 'minecraft:soul_lantern':
        W.put(b, (cx, top, cz), 'minecraft:soul_lantern', {'hanging': 'true', 'waterlogged': 'false'})
    if loot:
        W.chest(b, (x0 + 1, F, z0 + 1) if door != 'north' else (x0 + 1, F, z1 - 1),
                'south' if door != 'north' else 'north', LOOT)
    if elder:
        # the elder keeps the old tent's hearth: the square pit, the bricks, the mats, the pot
        W.fill(b, cx - 1, G, cz - 1, cx + 1, G, cz + 1, 'minecraft:coarse_dirt')
        for x in range(cx - 1, cx + 2):
            for z in range(cz - 1, cz + 2):
                W.put(b, (x, F, z), 'minecraft:brick_slab' if (x, z) != (cx, cz) else K.AIR,
                      {'type': 'bottom', 'waterlogged': 'false'} if (x, z) != (cx, cz) else None)
        W.put(b, (cx, F, cz), 'minecraft:campfire', {'lit': 'true', 'signal_fire': 'false',
                                                     'facing': 'north', 'waterlogged': 'false'})
        for y in range(F + 3, top):
            W.put(b, (cx, y, cz), 'minecraft:chain', {'axis': 'y', 'waterlogged': 'false'})
        W.put(b, (cx, F + 2, cz), 'minecraft:cauldron')
        if b.get((cx, top, cz), (K.AIR,))[0] in ('minecraft:soul_lantern', K.AIR):
            W.bone(b, (cx, top, cz), 'x')
        for k in (-1, 0, 1):
            for x, z in ((cx + k, cz - 2), (cx + k, cz + 2), (cx - 2, cz + k), (cx + 2, cz + k)):
                W.put(b, (x, F, z), 'minecraft:yellow_carpet')
        W.npc_point(v.npcs, cx + 2, F, cz + 3, 'southern_elder', 'north')
    return (ex + dx, F, ez + dz)


def plaza(v, cx, cz, r):
    """The plaza: a round floor of snow and packed ice, the tribe's emblem inlaid in blue (a
    crescent moon over three wave crests), a totem pole at its head."""
    b = v.b
    for x, z in K.disc(cx, cz, r):
        d = math.hypot(x - cx, z - cz)
        W.put(b, (x, G, z), 'minecraft:packed_ice' if r - 1.5 < d else SNOW)
        W.put(b, (x, F, z), K.AIR)
    # emblem: crescent
    for x, z in K.disc(cx, cz - 2, 3.6):
        if math.hypot(x - (cx + 1.6), z - (cz - 2.8)) > 3.0:
            W.put(b, (x, G, z), 'minecraft:light_blue_concrete')
    for k in range(3):                       # three wave crests
        for t in range(-5, 6):
            z = cz + 3 + int(round(0.9 * math.sin((t + 1.5 * k) * 0.9))) + (k - 1) * 0
            x = cx + t
            if abs(t) <= 5 - k:
                W.put(b, (x, G, z + k * 2 - 1), 'minecraft:blue_concrete' if k == 1 else 'minecraft:light_blue_concrete')
    # totem pole at the north edge
    tx, tz = cx, cz - r + 2
    for i, sec in enumerate(('base', 'middle', 'middle', 'top')):
        W.put(b, (tx, F + i, tz), 'avatarbending:totem_pole', {'facing': 'south', 'section': sec})
    for x, z in ((tx - 1, tz), (tx + 1, tz)):
        W.log(b, (x, F, z), 'minecraft:stripped_spruce_log')
        W.put(b, (x, F + 1, z), 'minecraft:lantern', {'hanging': 'false', 'waterlogged': 'false'})
    for k in range(-2, 3):
        W.slab(b, (cx + k, F, cz + r - 1), 'minecraft:spruce_slab')     # benches
        W.slab(b, (cx - r + 1, F, cz + k), 'minecraft:spruce_slab')
        W.slab(b, (cx + r - 1, F, cz + k), 'minecraft:spruce_slab')
    W.npc_point(v.npcs, cx - 3, F, cz + 1, 'villager', 'east')
    W.npc_point(v.npcs, cx + 3, F, cz - 1, 'villager', 'west')
    W.npc_point(v.npcs, cx, F, cz + 4, 'child', 'north')
    W.npc_point(v.npcs, cx + 1, F, cz + 5, 'child', 'north')


def obstacle_course(v, x0, z0):
    """The warriors' course: hurdles, stepping posts, a balance beam over a pit, a climbing wall,
    a chain swing between two posts."""
    b = v.b
    for i, z in enumerate(range(z0, z0 + 12, 3)):           # hurdles
        for x in range(x0, x0 + 4):
            W.put(b, (x, F, z), 'minecraft:spruce_fence')
            if i % 2:
                W.put(b, (x, F + 1, z), 'minecraft:spruce_fence')
    for i in range(6):                                     # stepping posts, rising
        x, z = x0 + 6 + (i % 2), z0 + 1 + 2 * i
        for y in range(F, F + 1 + i // 2):
            W.log(b, (x, y, z), 'minecraft:stripped_spruce_log')
    px0, pz0 = x0 + 10, z0
    for x in range(px0, px0 + 5):                          # the pit and its beam
        for z in range(pz0, pz0 + 12):
            W.put(b, (x, G, z), K.AIR)
            W.put(b, (x, G - 1, z), SNOW)
            W.put(b, (x, F, z), K.AIR)
    for z in range(pz0 - 1, pz0 + 13):
        W.log(b, (px0 + 2, F, z), 'minecraft:stripped_spruce_log', 'z')
    for z in (pz0, pz0 + 11):
        W.log(b, (px0 + 2, G, z), 'minecraft:spruce_log')
        W.log(b, (px0 + 2, G - 1, z), 'minecraft:spruce_log')
    cx = x0 + 17                                           # the climbing wall
    for z in range(z0 + 2, z0 + 9):
        for y in range(F, F + 5):
            W.put(b, (cx, y, z), ice_wall(cx, y, z))
    for y in range(F, F + 5):
        W.put(b, (cx - 1, y, z0 + 5), 'minecraft:ladder', {'facing': 'west', 'waterlogged': 'false'})
    for z in range(z0 + 2, z0 + 9):
        W.slab(b, (cx, F + 5, z), 'minecraft:spruce_slab')
    for (sx, sz) in ((x0 + 20, z0 + 1), (x0 + 20, z0 + 10)):  # the chain swing
        for y in range(F, F + 6):
            W.log(b, (sx, y, sz), 'minecraft:spruce_log')
    for z in range(z0 + 1, z0 + 11):
        W.log(b, (x0 + 20, F + 6, z), 'minecraft:stripped_spruce_log', 'z')
    for z in (z0 + 4, z0 + 7):
        for y in range(F + 3, F + 6):
            W.put(b, (x0 + 20, y, z), 'minecraft:chain', {'axis': 'y', 'waterlogged': 'false'})
    v.entities.append(W.armor_stand(x0 + 2, F, z0 - 2, 180.0, [
        W.dyed('minecraft:leather_boots', 0x3B5DA8), W.dyed('minecraft:leather_leggings', 0x3B5DA8),
        W.dyed('minecraft:leather_chestplate', 0x2B4A8A), None]))
    W.npc_point(v.npcs, x0 + 1, F, z0 - 1, 'warrior', 'south')
    W.npc_point(v.npcs, x0 + 8, F, z0 + 6, 'warrior', 'east')


def sunken_pens(v, x0, z0, n):
    """Sub-level pens: three yards dug two blocks below the street, ice-walled, ramped, hay on
    the floor, a fence kerb round the top."""
    b = v.b
    for i in range(n):
        px = x0 + i * 8
        for x in range(px, px + 7):
            for z in range(z0, z0 + 9):
                edge = x in (px, px + 6) or z in (z0, z0 + 8)
                if edge:
                    for y in range(1, G + 1):
                        W.put(b, (x, y, z), 'minecraft:packed_ice')
                    W.put(b, (x, F, z), 'minecraft:spruce_fence')
                else:
                    W.put(b, (x, 0, z), 'minecraft:coarse_dirt')
                    W.put(b, (x, 1, z), 'minecraft:hay_block' if W.noise(x, 0, z, 91) < 0.15 else K.AIR,
                          {'axis': 'y'} if W.noise(x, 0, z, 91) < 0.15 else None)
                    for y in range(2, F + 1):
                        W.put(b, (x, y, z), K.AIR)
        for k in range(2):            # a ramp down at the south side
            W.stair(b, (px + 3, 2 - k + 0, z0 + 8 - 1 - k), 'minecraft:spruce_stairs', 'south')
        W.put(b, (px + 3, F, z0 + 8), 'minecraft:spruce_fence_gate',
              {'facing': 'south', 'open': 'false', 'powered': 'false', 'in_wall': 'false'})
        W.put(b, (px + 3, G, z0 + 8), 'minecraft:spruce_planks')
        W.put(b, (px + 1, 1, z0 + 1), 'minecraft:cauldron')
        W.put(b, (px + 5, 1, z0 + 1), 'minecraft:hay_block', {'axis': 'y'})
        W.npc_point(v.npcs, px + 3, 1, z0 + 4, 'creature:polar_bear_dog', 'south')
        W.npc_point(v.npcs, px + 2, 1, z0 + 6, 'creature:polar_bear_dog', 'east')


def rebuilt():
    v = Village(REBUILT_SIZE, shore_x=60, lane_x0=69)
    b = v.b
    terrain(v)
    X0, Z0, X1, Z1 = 5, 5, 56, 74
    gates = [(X0, 40, 'x', 2), (X1 - 1, 40, 'x', 2)]
    compound_wall(v, X0, Z0, X1, Z1, gates)
    for (gx, gz, axis, w) in gates:
        gatehouse(v, gx + (0 if gx < 20 else 1), gz, axis, w)
    for (tx, tz) in ((X0 + 4, Z0 + 4), (X1 - 4, Z0 + 4), (X0 + 4, Z1 - 4), (X1 - 4, Z1 - 4)):
        square_tower(v, tx, tz, 3, 15, 510 + tx + tz)
    doors = []
    plaza(v, 30, 40, 9)
    houses = [  # cx, cz, half_x, half_z, wall_h, door
        (18, 17, 5, 4, 4, 'south'), (31, 15, 4, 4, 3, 'south'), (44, 18, 4, 5, 4, 'west'),
        (16, 31, 4, 3, 3, 'east'), (45, 32, 3, 3, 3, 'west'), (17, 52, 5, 5, 4, 'east'),
        (45, 51, 4, 4, 3, 'west'), (31, 61, 6, 4, 4, 'north')]
    for i, (cx, cz, hx, hz, wh, door) in enumerate(houses):
        doors.append(dome_house(v, cx, cz, hx, hz, wh, 520 + i, door=door, loot=i in (2, 5),
                                elder=(i == 7)))
    # the old ways kept: two hide tents among the ice houses, racks and canoes by the water
    doors.append(cone_tent(v, 25, 25, 3.2, 7, 2, 560, door='south', band='minecraft:blue_wool'))
    doors.append(cone_tent(v, 37, 25, 2.8, 6, 1, 561, door='south', band='minecraft:light_blue_wool'))
    drying_rack(v, 49, 42, 4, 'z', 562)
    drying_rack(v, 13, 40, 4, 'z', 563)
    for z in (24, 30, 50, 56):
        canoe(v, v.shore(z) - 3, z, 5, 'x')
    # paved streets of packed snow from both gates to the plaza
    for z in range(39, 42):
        for x in list(range(X0 + 3, 22)) + list(range(39, X1 - 2)):
            cell = b.get((x, G, z))
            above = b.get((x, F, z))
            if cell and cell[0] == SNOW and (above is None or above[0] == K.AIR):
                W.put(b, (x, G, z), 'minecraft:white_concrete' if z != 40 else 'minecraft:packed_ice')
    obstacle_course(v, 10, 59 - 0)
    sunken_pens(v, 37, 61 - 0, 2)
    W.npc_point(v.npcs, 33, F, 47, 'creature:polar_bear_dog', 'west')    # loose on the plaza
    ice_dodging_lane(v)
    # the street from the sea gate to the dock landing
    for z in range(37, 44):
        for x in range(X1 + 1, v.shore(z)):
            W.put(b, (x, G, z), 'minecraft:spruce_planks' if x > X1 + 2 else SNOW)
    for z in range(v.start_z - 2, 44):
        for x in range(v.shore(z) - 2, v.shore(z) + 1):
            if b.get((x, G, z), (None,))[0] not in ('minecraft:water',):
                W.put(b, (x, G, z), 'minecraft:spruce_planks')
                W.fill(b, x, 0, z, x, G - 1, z, 'minecraft:spruce_log', {'axis': 'y'})
                W.put(b, (x, F, z), K.AIR)
    for i, d in enumerate(doors):
        if i % 2 == 0:
            W.npc_point(v.npcs, d[0], d[1], d[2], 'villager', 'north')
    W.npc_point(v.npcs, v.dock_x, F, v.start_z - 4 if (v.start_z - 4) % 4 != 1 else v.start_z - 5, 'warrior', 'south')
    return v, doors


# --- checks and main ---------------------------------------------------------------------------

def check(v, name, doors):
    b = v.b
    extra = K.light_dark_water(b, v.size, 0, 0, v.size[0] - 1, v.size[2] - 1)
    print('%s: %d extra bed lanterns for dark water' % (name, extra))
    K.assert_ladders_backed(b, name)
    K.assert_hangers_supported(b, name)
    K.assert_frames_backed(b, v.entities, name)
    W.assert_no_melting(b, name)
    W.assert_surfaces_lit(b, v.size, v.lane_x0, v.finish_z, v.lane_x1, v.start_z, name + ' lane',
                          minimum=10, water_only=True)
    W.assert_surfaces_lit(b, v.size, v.shore_x + 6, 0, v.size[0] - 1, v.size[2] - 1,
                          name + ' harbour', minimum=10, water_only=True)
    for x in v.marker_x:
        y = G if x == v.dock_x else 2
        assert b[(x, y, v.start_z)][0] == 'avatarbending:ice_dodging_start', (x, y)
        assert b[(x, y, v.finish_z)][0] == 'avatarbending:ice_dodging_finish', (x, y)
    starts = sum(1 for val in b.values() if val[0] == 'avatarbending:ice_dodging_start')
    finishes = sum(1 for val in b.values() if val[0] == 'avatarbending:ice_dodging_finish')
    assert starts == 3 and finishes == 3, (starts, finishes)
    K.assert_npc_points(b, v.npcs, name)
    chests = K.chest_ids(b)
    assert chests and all(t == LOOT for _, t in chests), chests
    sx, sy, sz = v.size
    assert sx <= 112 and sz <= 112, v.size
    # every door is reachable on foot from the dock landing
    reach = K.walk_graph_reach(b, [(v.dock_x - 1, F, v.start_z), (v.shore(v.start_z) - 3, F, v.start_z)])
    lost = [d for d in doors if d not in reach]
    assert not lost, '%s: doors not reachable on foot from the dock: %s' % (name, lost)
    print('%s: %d chests, %d door(s) reachable, Plan B pending: %s' % (
        name, len(chests), len(doors), W.pending_plan_b(b)))


def main():
    for name, fn in (('southern_village_raided', raided), ('southern_village_rebuilt', rebuilt)):
        v, doors = fn()
        W.auto_connect(v.b)
        check(v, name, doors)
        W.print_census(v.b, name, top=30)
        W.save(os.path.join(W.STRUCTURES, name + '.nbt'), v.b, v.size, v.entities)
        W.write_npc_points(name, v.npcs)


if __name__ == '__main__':
    main()
