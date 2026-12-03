"""The Southern Water Tribe village, raided and rebuilt (water spec section 3; AM-22).

Canon: after the Southern Raiders most residents slept in tents of sealskin -- animal pelts over
bamboo floors, a sleeping tent at one end, ceremonial headdresses, spears and skins on the walls,
a square fire pit in the centre bordered by a single line of bricks with mats on all four sides,
a stew pot hung from the ceiling over the fire. Post-war the capital was rebuilt in ice and snow
like its sister tribe, lower and squarer: a gated compound with watchtowers, an obstacle course,
sub-level pens, a plaza and the dock.

Raided (common, 104 x 34 x 64): a poor snowfield camp -- conical and A-frame hide tents with their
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
The structure JSON uses start_height -3 so y 3 replaces the natural top block. Sea bed y 0, water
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

RAIDED_SIZE = (104, 34, 64)
REBUILT_SIZE = (80, 28, 80)
LOOT = 'avatarbending:chests/water/southern_village'
G = 3          # ground block layer
F = 4          # foot level
SNOW = 'minecraft:snow_block'
GROUND = [(SNOW, 1)]
HEADDRESS = {'display': ('compound', {
    'color': ('int', 0xE8E4D8),
    'Name': ('string', '{"text":"Ceremonial Headdress","italic":false}')})}
SPEAR = 'avatarbending:bone_spear'          # Plan B item: an empty frame until B lands (AM-11)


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
                W.put(b, (x, G - 1, z), SNOW if x == s else 'minecraft:gravel')
                W.fill(b, x, G, z, x, G + 3, z, K.AIR)
            elif x == sx - 1 or z in (0, sz - 1):       # the sea's edge: a pack-ice rim holds the water
                for y in range(0, 3):
                    W.put(b, (x, y, z), W.tex([('minecraft:packed_ice', 3), ('minecraft:snow_block', 1)],
                                              x, y, z, 71))
                W.put(b, (x, G, z), 'minecraft:packed_ice')          # the rim stands level with the shore
                if W.noise(x, 3, z, 72) > 0.5:          # a floe edge heaved a block above the swell
                    W.put(b, (x, G + 1, z), 'minecraft:packed_ice')
                    if W.noise(x, 4, z, 73) > 0.6:
                        W.put(b, (x, G + 2, z), SNOW)
                elif W.noise(x, 5, z, 74) > 0.5:
                    W.put(b, (x, G + 1, z), 'minecraft:snow', {'layers': '3'})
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

# hide colours: (body palette, matching stairs that smooth the steps, stitched seam colour)
SKINS = [
    ([('minecraft:smooth_sandstone', 1)], 'minecraft:smooth_sandstone_stairs', 'minecraft:brown_terracotta'),   # tanned
    ([('minecraft:brown_wool', 4), ('minecraft:brown_terracotta', 1)], 'minecraft:spruce_stairs',
     'minecraft:white_wool'),                                                                                     # dark hide
    ([('minecraft:brown_terracotta', 1)], 'minecraft:dark_oak_stairs', 'minecraft:smooth_sandstone'),              # smoked hide
    ([('minecraft:packed_mud', 1)], 'minecraft:mud_brick_stairs', 'minecraft:white_wool'),                        # weathered hide
    ([('minecraft:white_wool', 1)], 'minecraft:smooth_quartz_stairs',
     'minecraft:light_gray_wool'),                                                                                # white wool
    ([('minecraft:light_gray_wool', 1)], 'minecraft:smooth_quartz_stairs',
     'minecraft:white_wool'),                                                                                      # grey wool
]
SKINS += [
    ([('minecraft:white_wool', 5), ('minecraft:light_gray_wool', 1)], 'minecraft:smooth_quartz_stairs',
     'minecraft:light_gray_wool'),                                                                            # bleached hide
    ([('minecraft:light_gray_wool', 5), ('minecraft:white_wool', 1)], 'minecraft:stone_stairs',
     'minecraft:white_wool'),                                                                                 # grey sealskin
]
SKINS.append(([('minecraft:smooth_sandstone', 3), ('minecraft:white_wool', 3), ('minecraft:brown_wool', 2),
               ('minecraft:light_gray_wool', 1)], 'minecraft:smooth_sandstone_stairs', 'minecraft:brown_wool'))   # pale tanned panels
RIB = {'minecraft:white_wool': 'minecraft:light_gray_wool', 'minecraft:light_gray_wool': 'minecraft:gray_wool',
       'minecraft:brown_terracotta': 'minecraft:terracotta'}
BANDS = ('minecraft:blue_wool', 'minecraft:light_blue_wool', None, 'minecraft:blue_wool')
DIRV = {'east': (1, 0), 'west': (-1, 0), 'south': (0, 1), 'north': (0, -1)}


def skin(kind, salt):
    pal = SKINS[kind][0]

    def material(x, y, z):
        # patches, not speckle: the hides are sewn in pieces two or three blocks across
        return W.tex(pal, x // 2, y // 2, z // 3, salt)
    return material


def toward(dx, dz):
    if abs(dx) >= abs(dz):
        return 'east' if dx > 0 else 'west'
    return 'south' if dz > 0 else 'north'


def smooth_steps(b, cells, cx, cz, y0, radius, height, stair):
    """Stairs on every outward step of a cone so its sides read smooth, not terraced."""
    shell = set(cells)
    for (x, y, z) in cells:
        above = (x, y + 1, z)
        if above in shell or (above in b and b[above][0] != K.AIR):
            continue
        ra = radius * (1.0 - (y + 1 - y0) / float(height))
        if math.hypot(x - cx, z - cz) < ra - 0.2:
            continue                                   # that cell is inside the tent
        face = toward(cx - x, cz - z)
        dx, dz = DIRV[face]
        if (x + dx, y + 1, z + dz) not in shell:
            continue
        W.stair(b, above, stair, face)


def poles_out(b, cx, top, cz, n, salt, wood='minecraft:spruce_fence'):
    """Tent poles crossing at the smoke hole: each pole comes up one side of the apex and leans
    out over the other, so the bundle reads as a crossed tripod/quadpod."""
    for k in range(n):
        a = 2 * math.pi * (k + 0.15 * W.noise(cx, k, cz, salt)) / n
        for i in range(0, 4):
            t = i - 1.2
            x = cx + int(round(t * 0.75 * math.cos(a)))
            z = cz + int(round(t * 0.75 * math.sin(a)))
            W.put(b, (x, top + i, z), wood)


def cone_tent(v, cx, cz, radius, height, kind, salt, door='east', loot=False, pelts=True, band=None, smooth=True):
    """A conical hide tent: steep smooth sides (stairs on every step), one hide colour with a
    blue skirt band and a stitched seam, an entrance with its flap folded back, poles crossing
    above the smoke hole."""
    b = v.b
    body, stair, seam_block = SKINS[kind]
    base = skin(kind, salt)
    seam = F + max(2, height // 2)

    def mat(x, y, z):
        if band and y == F + 1:
            return band
        if y == seam:
            return seam_block
        return base(x, y, z)
    cells = K.cone_shell(b, cx, cz, F, radius, height, mat)
    if smooth:
        smooth_steps(b, cells, cx, cz, F, radius, height, stair)
    apex = F + height
    for y in (apex - 1, apex, apex + 1):
        for x, z in K.disc(cx, cz, 0.6):
            if b.get((x, y, z), (K.AIR,))[0] != 'minecraft:spruce_fence':
                W.put(b, (x, y, z), K.AIR)
    poles_out(b, cx, apex - 2, cz, 3, salt)
    # floor: bamboo under pelts
    for x, z in K.disc(cx, cz, radius - 1.2):
        W.put(b, (x, G, z), 'minecraft:bamboo_planks')
        if pelts and W.noise(x // 2, 0, z // 2, salt + 1) < 0.6:
            W.put(b, (x, F, z), W.tex([('minecraft:brown_carpet', 3), ('minecraft:white_carpet', 2),
                                       ('minecraft:light_gray_carpet', 1)], x // 2, 1, z // 2, salt + 2))
    # the entrance: one wide, two high, cut through the shell and its stairs
    dx, dz = DIRV[door]
    r = int(round(radius))
    for k in range(r - 2, r + 2):
        for y in (F, F + 1):
            p = (cx + dx * k, y, cz + dz * k)
            if b.get(p, (K.AIR,))[0] != K.AIR:
                W.put(b, p, K.AIR)
        p = (cx + dx * k, F + 2, cz + dz * k)
        if b.get(p, ('',))[0].endswith('_stairs'):
            W.put(b, p, K.AIR)
    # the flap: a hide pinned back beside the doorway (a wall banner hung on the shell)
    for k in range(r + 2, r - 3, -1):
        shell = (cx + dx * k + dz, F + 1, cz + dz * k + dx)
        out = (shell[0] + dx, F + 1, shell[2] + dz)
        sb = b.get(shell, (K.AIR,))[0]
        if sb != K.AIR and not sb.endswith('_stairs') and b.get(out, (K.AIR,))[0] == K.AIR:
            colour = 'minecraft:brown_wall_banner' if kind in (0, 3) else 'minecraft:white_wall_banner'
            W.put(b, out, colour, {'facing': door}, {'id': 'minecraft:banner'})
            break
    ox, oz = cx + dx * r, cz + dz * r
    if loot:
        W.chest(b, (cx - dx * (r - 2), F, cz - dz * (r - 2)), door, LOOT)
    return (ox + dx, F, oz + dz)


def tipi_poles(b, cx, apex, cz, n, salt, reach=4, wood='minecraft:spruce_fence'):
    """Poles that cross at the apex and stick out above it: each is a straight run through the
    middle, leaning out over the far side, so the bundle reads as a crossed tripod/quadpod. A
    pole cell never sits beside another pole's cell at the same height (fences would link into
    rungs), so the poles cross on a diagonal and separate cleanly."""
    owner = {}

    def clear(x, y, z, k):
        return all(owner.get((x + dx, y, z + dz), k) == k for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)))
    for k in range(n):
        a = 2 * math.pi * (k + 0.2 * W.noise(cx, k, cz, salt)) / n + 0.3
        prev = None
        for i in range(-4, reach + 1):
            t = i * 0.34
            x = cx + int(round(t * math.cos(a)))
            z = cz + int(round(t * math.sin(a)))
            y = apex + i
            if prev is not None and (x, z) != prev and clear(x, y - 1, z, k) and (x, y - 1, z) not in owner:
                W.put(b, (x, y - 1, z), wood)
                owner[(x, y - 1, z)] = k
            if clear(x, y, z, k) and (x, y, z) not in owner:
                W.put(b, (x, y, z), wood)
                owner[(x, y, z)] = k
            prev = (x, z)


def hide_cone(v, cx, cz, radius, height, kind, salt, door='east', loot=False, pelts=True, band=None):
    """A steep, straight-sided hide tent of the show: a tall cone (stairs on every step so the
    edge reads as one line), stitched seam ribs, a low door with its flap pinned back, a skirt
    band, and poles crossing out of the apex."""
    b = v.b
    body, stair, seam_block = SKINS[kind]
    base = skin(kind, salt)
    dx, dz = DIRV[door]
    door_a = math.atan2(dz, dx)

    ribs = 6
    rib_block = RIB.get(seam_block, seam_block)

    def mat(x, y, z):
        if band and y == F + 1:
            return band
        if y > F + 1 and math.hypot(x - cx, z - cz) > 1.4:
            # one stitched seam per sewn panel, running straight from the skirt to the smoke hole
            a = (math.atan2(z - cz, x - cx) - door_a) % (2 * math.pi / ribs)
            if min(a, 2 * math.pi / ribs - a) < 0.21:
                return rib_block
        return base(x, y, z)
    cells = K.cone_shell(b, cx, cz, F, radius, height, mat)
    smooth_steps(b, cells, cx, cz, F, radius, height, stair)
    apex = F + height
    for y in (apex - 1, apex, apex + 1):
        for x, z in K.disc(cx, cz, 0.6):
            W.put(b, (x, y, z), K.AIR)
    tipi_poles(b, cx, apex - 2, cz, 4 if radius > 3.8 else 3, salt)
    for x, z in K.disc(cx, cz, radius - 1.2):
        W.put(b, (x, G, z), 'minecraft:bamboo_planks')
        if pelts and W.noise(x // 2, 0, z // 2, salt + 1) < 0.6:
            W.put(b, (x, F, z), W.tex([('minecraft:brown_carpet', 3), ('minecraft:white_carpet', 2),
                                       ('minecraft:light_gray_carpet', 1)], x // 2, 1, z // 2, salt + 2))
    r = int(round(radius))
    for k in range(r - 2, r + 2):                               # the doorway: one wide, two high
        for y in (F, F + 1):
            p = (cx + dx * k, y, cz + dz * k)
            if b.get(p, (K.AIR,))[0] != K.AIR:
                W.put(b, p, K.AIR)
        p = (cx + dx * k, F + 2, cz + dz * k)
        if b.get(p, ('',))[0].endswith('_stairs'):
            W.put(b, p, K.AIR)
    for k in range(r + 2, r - 3, -1):                           # the flap, pinned back beside it
        shell = (cx + dx * k + dz, F + 1, cz + dz * k + dx)
        out = (shell[0] + dx, F + 1, shell[2] + dz)
        sb = b.get(shell, (K.AIR,))[0]
        if sb != K.AIR and not sb.endswith('_stairs') and b.get(out, (K.AIR,))[0] == K.AIR:
            colour = 'minecraft:brown_wall_banner' if kind in (0, 3) else 'minecraft:white_wall_banner'
            W.put(b, out, colour, {'facing': door}, {'id': 'minecraft:banner'})
            break
    ox, oz = cx + dx * r, cz + dz * r
    if loot:
        W.chest(b, (cx - dx * (r - 2), F, cz - dz * (r - 2)), door, LOOT)
    return (ox + dx, F, oz + dz)


def burnt_cone(v, cx, cz, r, salt, door, height=None):
    """A hide tent the raiders burned: the full cone skeleton of charred poles still standing
    (crossing above the apex), a few scorched scraps of black and grey hide clinging to it, a ring
    of ash and soot on the ground, one pole snapped and fallen outward."""
    b = v.b
    height = height or int(round(r * 2.6))
    for x, z in K.disc(cx, cz, r + 1.2):                       # ash and soot ring
        g = b.get((x, G, z))
        if g and g[0] in (SNOW, 'minecraft:white_concrete_powder'):
            d = math.hypot(x - cx, z - cz)
            if d < r - 0.8:
                W.put(b, (x, G, z), W.tex(SOOT, x // 2, G, z // 2, salt))
            elif W.noise(x, 1, z, salt) < 0.8:
                W.put(b, (x, G, z), 'minecraft:gray_concrete_powder' if W.noise(x, 2, z, salt) < 0.7
                      else 'minecraft:light_gray_concrete_powder')
    dx, dz = DIRV[door]
    door_a = math.atan2(dz, dx)
    n = 7
    for k in range(n):
        a = door_a + (k + 0.5) * 2 * math.pi / n + 0.12 * (W.noise(k, 0, 0, salt) - 0.5)
        wood = 'minecraft:dark_oak_fence' if k % 3 != 1 else 'minecraft:nether_brick_fence'
        broken = (k == 3)
        px, pz = None, None
        for y in range(0, height + 4):
            t = y / float(height)
            rr = r * (1.0 - t) if t <= 1 else -(t - 1) * r * 0.8            # crosses past the apex
            x = cx + int(round(rr * math.cos(a)))
            z = cz + int(round(rr * math.sin(a)))
            if broken and y > height * 0.55:
                break
            if px is not None and (x, z) != (px, pz):
                W.put(b, (x, F + y - 1, z), wood)                           # keep the run 4-connected
            W.put(b, (x, F + y, z), wood)
            px, pz = x, z
    # scraps of scorched hide still hanging from the poles, low and on the far side from the door
    base = lambda x, y, z: W.tex([('minecraft:black_wool', 3), ('minecraft:gray_wool', 2),
                                  ('minecraft:black_concrete', 1)], x, y, z, salt + 7)
    tmp = {}
    K.cone_shell(tmp, cx, cz, F, r, height, base)
    for (x, y, z), val in tmp.items():
        if val[0] == K.AIR or y < F + 2:
            continue
        ang = math.atan2(z - cz, x - cx)
        near_door = abs(((ang - door_a) + math.pi) % (2 * math.pi) - math.pi) < 0.7
        # the far side keeps a torn lower skirt of charred hide, ragged at the top
        ragged = F + 2 + height * (0.30 + 0.30 * W.noise(x, 0, z, salt + 9))
        patch = W.noise(x // 2, y // 2, z // 2, salt + 9)
        if not near_door and ((y < ragged and patch < 0.8) or (patch < 0.12 and y < F + height * 0.75)) \
                and (x, y, z) not in b:
            W.put(b, (x, y, z), val[0])
    # the snapped pole lying outward from the base
    a = door_a + 3.5 * 2 * math.pi / n
    for i in range(0, 5):
        x = cx + int(round((r + 0.5 + i) * math.cos(a)))
        z = cz + int(round((r + 0.5 + i) * math.sin(a)))
        if b.get((x, F, z), (K.AIR,))[0] == K.AIR:
            W.log(b, (x, F, z), 'minecraft:dark_oak_log', 'x' if abs(math.cos(a)) >= abs(math.sin(a)) else 'z')
    W.put(b, (cx + 1, F, cz - 1), 'minecraft:coal_block')
    ri = int(round(r))
    for k in range(ri - 1, ri + 2):                              # keep the doorway line open
        for y in (F, F + 1):
            p = (cx + dx * k, y, cz + dz * k)
            if b.get(p, (K.AIR,))[0] in ('minecraft:dark_oak_fence', 'minecraft:nether_brick_fence',
                                          'minecraft:black_wool', 'minecraft:gray_wool',
                                          'minecraft:black_concrete'):
                W.put(b, p, K.AIR)
    return (cx + dx * (ri + 1), F, cz + dz * (ri + 1))


SHIP_LEN, SHIP_HALF = 42, 6                # hull length and half beam (beam 13)
SHIP_ZC = 24
SHIP_DECK = 12                             # deck plate y; the walking surface is 13, ten above the sea


def ship_tip(v):
    return v.shore(SHIP_ZC) - 1


def fire_navy_ship(v, zc=SHIP_ZC):
    """A Fire Navy warship (original design) lying perpendicular to the shore, its bow driven through
    the broken snow wall into the camp edge: a dark steel hull (concrete, polished blackstone and
    deepslate tiles, iron seams) with a red trim line under the deck edge, the hinged bow ramp
    lowered onto the snow, a stepped bridge tower with a dark window band and the tribe's
    flame emblem, and one raked smokestack with a red band and a sooty mouth. The hull is solid
    below the deck so the sea round it stays contained."""
    b = v.b
    tip = ship_tip(v)
    DK = SHIP_DECK
    side = [('minecraft:gray_concrete', 4), ('minecraft:black_concrete', 3), ('minecraft:polished_blackstone', 2),
            ('minecraft:deepslate_tiles', 3)]
    deck_m = [('minecraft:deepslate_tiles', 4), ('minecraft:polished_blackstone', 3),
              ('minecraft:cracked_deepslate_tiles', 1)]

    def hw(d):
        if d > SHIP_LEN - 3:
            return SHIP_HALF
        return min(SHIP_HALF, int(round(SHIP_HALF * math.sqrt(d / 20.0))))

    def keel(d):
        return {0: 8, 1: 8, 2: 7, 3: 6, 4: 5, 5: 4}.get(d, 1 if d > 5 else 8)

    stern = tip + SHIP_LEN - 1
    # clear whatever stood in the hull's footprint above ground (the bow smashed it)
    for d in range(-2, SHIP_LEN):
        x = tip + d
        w = hw(max(d, 0))
        for z in range(zc - w, zc + w + 1):
            for y in range(G + 1, 36):
                if (x, y, z) in b and not (b[(x, y, z)][0] == 'minecraft:water'):
                    del b[(x, y, z)]
    for d in range(SHIP_LEN):
        x = tip + d
        w = hw(d)
        k = keel(d)
        for z in range(zc - w, zc + w + 1):
            edge = abs(z - zc) == w
            for y in range(k, DK):
                if edge or d == 0 or d >= SHIP_LEN - 1:
                    m = W.tex(side, x, y, z, 701)
                    if y == DK - 1:
                        m = 'minecraft:red_concrete'                     # the red trim below the deck edge
                    elif d % 8 == 3 and y >= 5 and edge:
                        m = 'minecraft:iron_block'                       # plating seam
                    elif y == 6 and edge:
                        m = 'minecraft:polished_deepslate'
                    W.put(b, (x, y, z), m)
                else:
                    W.put(b, (x, y, z), 'minecraft:deepslate_bricks')
            W.put(b, (x, DK, z), W.tex(deck_m, x, DK, z, 702))
            if edge and d >= 1:                                          # bulwark and rail
                W.put(b, (x, DK + 1, z), 'minecraft:polished_blackstone_bricks')
                W.put(b, (x, DK + 2, z), 'minecraft:iron_bars')
            if d >= SHIP_LEN - 1:
                W.put(b, (x, DK + 1, z), 'minecraft:polished_blackstone_bricks')
                W.put(b, (x, DK + 2, z), 'minecraft:iron_bars')
        if d % 5 == 2 and w >= 3:                                         # deck hatches
            W.put(b, (x, DK, zc), 'minecraft:red_nether_bricks')
    # the raked stem
    for d, top in ((0, 20), (1, 18), (2, 16), (3, 15)):
        x = tip + d
        for z in range(zc - hw(d), zc + hw(d) + 1):
            if d == 0 or abs(z - zc) == hw(d):
                for y in range(DK + 1, top + 1):
                    W.put(b, (x, y, z), 'minecraft:polished_blackstone_bricks' if y < top - 1 else
                          'minecraft:red_nether_bricks')
    for y in range(21, 24):
        W.put(b, (tip, y, zc), 'minecraft:red_nether_brick_wall')
    # the hinged bow ramp, lowered onto the snow inside the breach
    for k in range(1, 10):
        x = tip - k
        y = DK + 1 - k
        for z in range(zc - 3, zc + 4):
            for yy in range(y + 1, y + 4):
                b.pop((x, yy, z), None)
            if abs(z - zc) == 3:
                W.stair(b, (x, y, z), 'minecraft:polished_blackstone_brick_stairs', 'east')
                W.put(b, (x, y + 1, z), 'minecraft:iron_bars')
                if k % 2 == 1:
                    W.put(b, (x, y + 2, z), 'minecraft:iron_bars')
            else:
                W.stair(b, (x, y, z), 'minecraft:deepslate_tile_stairs' if (k + z) % 2 else
                        'minecraft:polished_blackstone_brick_stairs', 'east')
        if k % 3 == 0 and y > F + 1:                                       # struts under the ramp
            for z in (zc - 3, zc + 3):
                for yy in range(F, y):
                    W.put(b, (x, yy, z), 'minecraft:polished_blackstone_wall')
        if k in (3, 6, 9):                                                 # the lowering chains
            for z in (zc - 3, zc + 3):
                pass
    for z in (zc - 2, zc + 2):                                             # chains from the stem head
        for y in range(DK + 6, DK + 3, -1):
            pass
    # the bridge tower: three steps, a dark window band on the two upper ones
    def block(d0, d1, w, y0, y1, mat, trim=None, window=None):
        for d in range(d0, d1 + 1):
            for z in range(zc - w, zc + w + 1):
                for y in range(y0, y1 + 1):
                    m = W.tex(mat, tip + d, y, z, 703)
                    if window and y in window and (d in (d0, d1) or abs(z - zc) == w) \
                            and not (d in (d0, d1) and abs(z - zc) == w):
                        m = 'minecraft:black_stained_glass'
                    W.put(b, (tip + d, y, z), m)
        if trim:
            for d in range(d0 - 1, d1 + 2):
                for z in range(zc - w - 1, zc + w + 2):
                    if d in (d0 - 1, d1 + 1) or abs(z - zc) == w + 1:
                        W.put(b, (tip + d, y1 + 1, z), trim)
    tower = [('minecraft:gray_concrete', 3), ('minecraft:black_concrete', 2), ('minecraft:deepslate_tiles', 3)]
    block(22, 36, 5, DK + 1, DK + 5, tower, window=(DK + 4,))
    block(25, 34, 4, DK + 6, DK + 9, tower, window=(DK + 8,))
    block(27, 33, 3, DK + 10, DK + 12, tower, window=(DK + 11,))
    # red trim ledges round each step and the bridge roof
    for (d0, d1, w, y) in ((22, 36, 5, DK + 5), (25, 34, 4, DK + 9)):
        for d in range(d0, d1 + 1):
            for z in range(zc - w, zc + w + 1):
                if d in (d0, d1) or abs(z - zc) == w:
                    W.put(b, (tip + d, y, z), 'minecraft:red_concrete')
    for d in range(26, 35):                                                # bridge roof with overhang
        for z in range(zc - 4, zc + 5):
            W.put(b, (tip + d, DK + 13, z), 'minecraft:polished_blackstone_slab' if
                  (d in (26, 34) or abs(z - zc) == 4) else 'minecraft:deepslate_tile_slab',
                  {'type': 'bottom', 'waterlogged': 'false'})
    for z in (zc - 1, zc, zc + 1):                                         # mast stub with a lamp
        pass
    for y in range(DK + 14, DK + 17):
        W.put(b, (tip + 30, y, zc), 'minecraft:iron_bars')
    W.put(b, (tip + 30, DK + 17, zc), 'minecraft:red_concrete')
    # the flame emblem on the west faces (toward the land): red field, orange and yellow flame
    ex = tip + 25 - 1
    for z in range(zc - 3, zc + 4):
        for y in range(DK + 6, DK + 10):
            pass
    for z in range(zc - 3, zc + 4):
        for y in range(DK + 7, DK + 10):
            W.put(b, (tip + 25, y, z), 'minecraft:red_wool')
    flame = {(0, DK + 7): 'o', (0, DK + 8): 'o', (0, DK + 9): 'y', (-1, DK + 7): 'o', (1, DK + 7): 'o',
             (-1, DK + 8): 'y', (1, DK + 8): 'o'}
    for (dz, y), c in flame.items():
        W.put(b, (tip + 25, y, zc + dz), 'minecraft:orange_concrete' if c == 'o' else 'minecraft:yellow_concrete')
    for z in range(zc - 4, zc + 5):                                        # long red banner down step 1
        for y in range(DK + 2, DK + 5):
            if abs(z - zc) in (3, 4):
                W.put(b, (tip + 22, y, z), 'minecraft:red_wool')
    # the smokestack: raked backwards, a red band, a sooty mouth
    for y in range(DK + 1, 33):
        off = (y - DK - 1) // 9
        cx = tip + 38 + off
        for x, z in K.disc(cx, zc, 2.2):
            if y == 32 and math.hypot(x - cx, z - zc) < 1.3:
                W.put(b, (x, y, z), 'minecraft:air')
                continue
            if y in (26, 27):
                m = 'minecraft:red_concrete'
            elif y >= 30:
                m = 'minecraft:coal_block' if y >= 31 else 'minecraft:black_concrete'
            else:
                m = W.tex([('minecraft:gray_concrete', 3), ('minecraft:black_concrete', 2)], x, y, z, 704)
            W.put(b, (x, y, z), m)
    # no thin snow within reach of the sea or the hull's sea lanterns; ash and burn marks round the bow
    for x in range(tip - 2, stern + 1):
        for z in range(zc - 8, zc + 9):
            for y in (G, G + 1, G + 2):
                if b.get((x, y, z), ('',))[0] == 'minecraft:snow' and x >= v.shore(z):
                    del b[(x, y, z)]
    for x in range(tip - 14, tip + 6):
        for z in range(zc - 10, zc + 11):
            if x >= v.shore(z) or (x, F, z) in b:
                continue
            g = b.get((x, G, z))
            if not g or g[0] not in (SNOW, 'minecraft:white_concrete_powder'):
                continue
            dist = math.hypot(x - (tip - 3), (z - zc) * 0.8)
            n = W.noise(x, 1, z, 710)
            if n < 0.85 - dist * 0.045:
                r = W.noise(x, 2, z, 711)
                W.put(b, (x, G, z), 'minecraft:black_concrete_powder' if r < 0.3 else
                      ('minecraft:gray_concrete_powder' if r < 0.75 else 'minecraft:light_gray_concrete_powder'))
                if W.noise(x, 3, z, 712) < 0.18 and abs(x - 40) + abs(z - 31) > 9:
                    W.put(b, (x, F, z), 'minecraft:snow', {'layers': '1'})
    return stern


def a_frame_tent(v, x0, z0, length, half, kind, salt, axis='x', door_at_start=True, loot=False, band=None):
    """A ridge tent: sloped stair sides of one hide over an A of poles, a ridge pole running past
    both ends, crossed poles above the ends, a skirt band, a closed back and an open front."""
    b = v.b
    body, stair, seam_block = SKINS[kind]
    mat = skin(kind, salt)
    height = half

    def at(u, w, y):          # u along the ridge, w across it
        return (x0 + u, y, z0 + w) if axis == 'x' else (x0 + w, y, z0 + u)

    def inward(w):
        if axis == 'x':
            return 'south' if w < 0 else 'north'
        return 'east' if w < 0 else 'west'
    door_u = 0 if door_at_start else length - 1
    for u in range(length):
        end = u in (0, length - 1)
        for h in range(height + 1):
            wmax = half - h
            for w in range(-wmax, wmax + 1):
                p = at(u, w, F + h)
                if abs(w) == wmax and h == 0:
                    W.put(b, p, band or seam_block)
                elif abs(w) == wmax and wmax > 0:
                    W.stair(b, p, stair, inward(w))
                elif wmax == 0:
                    W.put(b, p, mat(*p))
                elif end and u != door_u:
                    W.put(b, p, mat(*p))
                else:
                    W.put(b, p, K.AIR)
        for w in range(-half + 1, half):
            p = at(u, w, G)
            W.put(b, p, 'minecraft:bamboo_planks')
            if W.noise(u // 2, 0, w, salt) < 0.55:
                W.put(b, at(u, w, F), 'minecraft:brown_carpet' if (u // 2 + w) % 3 else 'minecraft:white_carpet')
    ridge = F + height
    for u in range(-1, length + 1):
        W.log(b, at(u, 0, ridge + 1), 'minecraft:stripped_spruce_log', axis)
    for u in (-1, length):           # crossed poles above both ends
        for s_ in (-1, 1):
            W.put(b, at(u, s_, ridge + 2), 'minecraft:spruce_fence')
    if loot:
        lu = length - 2 if door_at_start else 1
        W.chest(b, at(lu, half - 1, F), 'north' if axis == 'x' else 'west', LOOT)
    return at(-1 if door_at_start else length, 0, F)


def igloo(v, cx, cz, r, salt, door='south'):
    """A snow igloo: a white dome of snow blocks on a ring of packed ice, an arched entrance
    tunnel with a packed-ice lintel."""
    b = v.b
    mat = lambda x, y, z: 'minecraft:packed_ice' if y == F else SNOW
    K.dome(b, cx, F, cz, r + 0.5, r + 0.6, r + 0.5, mat)
    for x, z in K.disc(cx, cz, r - 0.5):
        if W.noise(x, 0, z, salt) < 0.5 and b.get((x, F, z), (K.AIR,))[0] == K.AIR:
            W.put(b, (x, F, z), 'minecraft:white_carpet' if (x + z) % 2 else 'minecraft:light_gray_carpet')
    dx, dz = DIRV[door]
    rr = int(r + 0.5)
    for k in range(rr - 1, rr + 3):
        for w in (-1, 0, 1):
            for h in (0, 1, 2):
                p = (cx + dx * k + dz * w, F + h, cz + dz * k + dx * w)
                corner = abs(w) == 1 and h == 2
                if w == 0 and h < 2:
                    W.put(b, p, K.AIR)
                elif w == 0 and k == rr + 2:
                    W.put(b, p, 'minecraft:packed_ice')
                elif not corner:
                    W.put(b, p, SNOW)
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
    radius, height = 6.8, 12
    door = hide_cone(v, cx, cz, radius, height, 8, 301, door='east', pelts=True, band="minecraft:blue_wool")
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
    pole_y = F + 5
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


CAMP_C, CAMP_H = (28.0, 31.5), (22.5, 26.5)       # the camp's inner extent, keeps features off the wall
BREACH_Z = (19, 30)                       # where the Fire Navy ship came in over the shore wall
BREACH_C = (44, 22)
LAND_GAPS = {'w': (31, 35), 'n': (22, 25), 's': (28, 31)}      # gates on the land side
SOOT = [('minecraft:black_concrete_powder', 5), ('minecraft:gray_concrete_powder', 3),
        ('minecraft:coal_block', 1)]


def wall_e(x, z):
    return max(abs(x - CAMP_C[0]) / CAMP_H[0], abs(z - CAMP_C[1]) / CAMP_H[1])


def wall_cells(v):
    """(x, z, base_y, breadth) for every cell of the defensive ring: west, north and south on the
    land side (two thick), and along the beach on the sea side."""
    cells = {}
    for z in range(4, 60):
        for x in (4, 5):
            if not (LAND_GAPS['w'][0] <= z <= LAND_GAPS['w'][1]):
                cells[(x, z)] = F
        s = v.shore(z)
        cells[(s + 2, z)] = G
        if W.noise(5, 0, z, 77) < 0.4:
            cells[(s + 1, z)] = G
    for x in range(4, 50):
        for z in (4, 5, 58, 59):
            if x >= v.shore(z) + 1:
                continue
            side = 'n' if z < 30 else 's'
            if LAND_GAPS[side][0] <= x <= LAND_GAPS[side][1]:
                continue
            cells[(x, z)] = F
    return cells


def snow_wall_raided(v):
    """Sokka's snow wall, a continuous ring of snow blocks two to three high round the land side
    (with three gates) and along the shore, wrecked on the sea side where the Fire Navy ship
    rammed in: a wide breach with the rubble thrown inward, and crumbled lengths either side."""
    b = v.b
    z0, z1 = BREACH_Z
    for (x, z), base in sorted(wall_cells(v).items()):
        sea = base == G
        if sea and (53 <= z <= 59):
            continue                                       # the dock landing
        if z0 <= z <= z1 and sea:
            continue                                       # the breach itself
        n = W.noise(x // 3, 0, z // 3, 70)
        h = 3 if sea else (3 if n < 0.6 else 2)
        if sea:
            h = 4 if n < 0.6 else 3                        # base sits a block below the camp
        crumble = W.noise(x // 4, 1, z // 4, 78) < 0.13 or (sea and (z0 - 3 <= z < z0 or z1 < z <= z1 + 3)
                                                              and W.noise(x, 2, z, 79) < 0.6)
        if crumble:
            h = 1
        for y in range(base, base + h):
            if (x, y, z) in b and b[(x, y, z)][0] != K.AIR:
                break
            W.put(b, (x, y, z), 'minecraft:packed_ice' if y == base and W.noise(x, y, z, 80) < 0.04 else SNOW)
        top = base + h
        if (x, top, z) not in b or b[(x, top, z)][0] == K.AIR:
            if crumble:
                W.put(b, (x, top, z), 'minecraft:snow', {'layers': str(2 + int(W.noise(x, 3, z, 81) * 4))})
            elif W.noise(x // 2, 4, z // 2, 73) < 0.35:
                W.put(b, (x, top, z), 'minecraft:snow', {'layers': str(3 + int(W.noise(x, 5, z, 82) * 3))})
    # the breach: a fan of rubble flung inland from the gap, then the keel's furrow
    gz = BREACH_C[1]
    for z in range(gz - 10, gz + 11):
        s = v.shore(z)
        for x in range(s - 9, s + 3):
            if (x, F, z) in b and b[(x, F, z)][0] != K.AIR:
                continue
            if abs(x - 40) + abs(z - 31) < 8:                  # keep snow well off the cook fire
                continue
            inland = s + 2 - x
            if abs(z - gz) > 3.0 + inland * 0.6:
                continue
            g = b.get((x, G, z))
            if x < s and not (g and g[0] in (SNOW, 'minecraft:white_concrete_powder')):
                continue
            by = F if x < s else G
            r = W.noise(x, 7, z, 83)
            if r > 0.8 * (1.0 - inland / 11.0):
                continue
            kind = W.noise(x // 2, 8, z // 2, 84) * 0.7 + W.noise(x, 8, z, 87) * 0.3
            if kind < 0.35:
                W.put(b, (x, by, z), SNOW)
                if W.noise(x, 9, z, 85) < 0.5:
                    W.put(b, (x, by + 1, z), 'minecraft:snow', {'layers': str(2 + int(W.noise(x, 9, z, 88) * 4))})
            elif kind < 0.5:
                W.put(b, (x, by, z), 'minecraft:packed_ice')
                if W.noise(x, 11, z, 89) < 0.45:
                    W.put(b, (x, by + 1, z), 'minecraft:packed_ice')
            else:
                W.put(b, (x, by, z), 'minecraft:snow', {'layers': str(2 + int(W.noise(x, 10, z, 86) * 5))})
    # the furrow: the ship's keel ploughed a groove one deep and three wide through the gap
    for x in range(v.shore(gz) + 2, v.shore(gz) - 10, -1):
        zc = gz + int(round(1.2 * math.sin(x * 0.5)))
        for z in (zc - 1, zc, zc + 1):
            if x >= v.shore(z):
                if (x, G, z) in b and b[(x, G, z)][0] == K.AIR:
                    W.put(b, (x, G - 1, z), 'minecraft:blue_ice' if W.noise(x, 12, z, 90) < 0.35 else 'minecraft:packed_ice')
                continue
            g = b.get((x, G, z))
            if not g or g[0] not in (SNOW, 'minecraft:white_concrete_powder'):
                continue
            if (x, F, z) in b and b[(x, F, z)][0] not in (K.AIR, 'minecraft:snow') :
                continue
            b.pop((x, F, z), None)
            W.put(b, (x, G, z), K.AIR)
            W.put(b, (x, G - 1, z), 'minecraft:blue_ice' if W.noise(x, 12, z, 90) < 0.35 else 'minecraft:packed_ice')


def lookout(v, x, z):
    """A small snow lookout like Sokka's watchtower: a five-wide tower of snow blocks with a
    packed-ice platform and low snow parapet at the top, a doorway at the foot, a ladder inside."""
    b = v.b
    top = F + 8                                          # the platform course
    for dx in range(5):
        for dz in range(5):
            edge = dx in (0, 4) or dz in (0, 4)
            for y in range(F, top):
                if edge:
                    band = y in (F + 2, F + 5)
                    W.put(b, (x + dx, y, z + dz), 'minecraft:packed_ice' if band and (dx + dz) % 2 == 0 else SNOW)
                else:
                    W.put(b, (x + dx, y, z + dz), K.AIR)
    for y in (F + 3, F + 6):                              # arrow slits
        for p in ((x + 2, z + 4), (x + 4, z + 2)):
            W.put(b, (p[0], y, p[1]), K.AIR)
    for y in (F, F + 1):                                  # the doorway, west
        W.put(b, (x, y, z + 2), K.AIR)
    W.put(b, (x, F + 2, z + 2), 'minecraft:packed_ice')
    for dx in range(-1, 6):                               # the platform, a block wider each side
        for dz in range(-1, 6):
            W.put(b, (x + dx, top, z + dz), 'minecraft:packed_ice')
            if dx in (-1, 5) or dz in (-1, 5):
                if (dx, dz) in ((-1, -1), (5, 5), (5, -1), (-1, 5)) or W.noise(dx, 0, dz, 403) < 0.8:
                    W.put(b, (x + dx, top + 1, z + dz), SNOW)
                else:
                    W.put(b, (x + dx, top + 1, z + dz), 'minecraft:snow', {'layers': '4'})
    for y in range(F, top + 2):                           # ladder up the north inner face
        W.put(b, (x + 2, y, z + 1), 'minecraft:ladder', {'facing': 'south', 'waterlogged': 'false'})
    W.put(b, (x + 2, top, z + 1), 'minecraft:ladder', {'facing': 'south', 'waterlogged': 'false'})
    W.put(b, (x + 2, top + 1, z), SNOW)
    W.put(b, (x + 2, top + 1, z + 1), K.AIR)
    W.npc_point(v.npcs, x + 2, top + 1, z + 3, 'warrior', 'east')


def burnt_tent(v, cx, cz, r, salt, door):
    """A tent the raiders burned, collapsed on its footprint: a ring of black and grey hide on the
    ground, charred poles fallen outward from the middle like spokes, one pole still standing."""
    b = v.b
    for x, z in K.disc(cx, cz, r):
        g = b.get((x, G, z))
        if g and g[0] in (SNOW, 'minecraft:white_concrete_powder'):
            W.put(b, (x, G, z), W.tex(SOOT, x // 2, G, z // 2, salt) if math.hypot(x - cx, z - cz) < r - 0.5
                  else 'minecraft:gray_concrete_powder')
    for x, z in K.disc(cx, cz, r - 0.4):                         # the fallen hide
        d = math.hypot(x - cx, z - cz)
        if d > r - 2.2 and W.noise(x, 2, z, salt) < 0.85:
            W.put(b, (x, F, z), 'minecraft:black_carpet' if W.noise(x // 2, 3, z // 2, salt) < 0.5
                  else 'minecraft:gray_carpet')
    spokes = 7
    for k in range(spokes):
        a = 2 * math.pi * (k + 0.4 * W.noise(k, 0, 0, salt)) / spokes
        length = r - 0.4 - W.noise(k, 1, 0, salt) * 1.2
        ca, sa = math.cos(a), math.sin(a)
        for i in range(1, int(length * 2)):
            t = i / 2.0
            x, z = cx + int(round(t * ca)), cz + int(round(t * sa))
            lean = 1 if t < 1.6 else 0                          # inner end propped up on the stub
            if k % 2 == 0:
                W.put(b, (x, F + lean, z), 'minecraft:dark_oak_fence')
                if lean:
                    W.put(b, (x, F, z), 'minecraft:dark_oak_fence')
            else:
                W.log(b, (x, F + lean, z), 'minecraft:dark_oak_log', 'x' if abs(ca) >= abs(sa) else 'z')
    for y in range(F, F + 5):                                    # the one pole still standing, charred
        W.log(b, (cx, y, cz), 'minecraft:dark_oak_log')
    W.put(b, (cx, F + 5, cz), 'minecraft:dark_oak_fence')
    W.put(b, (cx + 1, F, cz - 1), 'minecraft:coal_block')
    dx, dz = DIRV[door]
    ri = int(round(r))
    for k in range(ri - 1, ri + 2):                              # keep the doorway line open
        for y in (F, F + 1):
            p = (cx + dx * k, y, cz + dz * k)
            if b.get(p, (K.AIR,))[0] in ('minecraft:dark_oak_fence', 'minecraft:dark_oak_log'):
                W.put(b, p, K.AIR)
    return (cx + dx * (ri + 1), F, cz + dz * (ri + 1))


def smashed_igloo(v, cx, cz, r, salt, door):
    """An igloo half caved in by the ship: the side toward the breach is gone, its snow slumped."""
    out = igloo(v, cx, cz, r, salt, door)
    b = v.b
    ux, uz = BREACH_C[0] - cx, BREACH_C[1] - cz
    n = math.hypot(ux, uz) or 1.0
    ux, uz = ux / n, uz / n
    R = int(r) + 4
    for x in range(cx - R, cx + R + 1):
        for z in range(cz - R, cz + R + 1):
            dot = (x - cx) * ux + (z - cz) * uz
            if math.hypot(x - cx, z - cz) > r + 1.5 or dot < -0.5 + W.noise(x, 0, z, salt) * 1.6:
                continue
            for y in range(F + 1, F + 8):
                c = b.get((x, y, z))
                if c and c[0] in (SNOW, 'minecraft:packed_ice'):
                    del b[(x, y, z)]
            c = b.get((x, F, z))
            if W.noise(x, 1, z, salt) < 0.55 and (not c or c[0] in (K.AIR, 'minecraft:packed_ice', SNOW)):
                if W.noise(x, 2, z, salt) < 0.4:
                    W.put(b, (x, F, z), SNOW)
                else:
                    W.put(b, (x, F, z), 'minecraft:snow', {'layers': str(2 + int(W.noise(x, 3, z, salt) * 5))})
    return out


def soot_streak(v, breach, hub):
    """The scorched path from the breach into the camp: a contiguous streak four to seven wide,
    built from clumps (a coarse noise field), black core through grey to light-grey edges.
    Non-burning blocks only."""
    b = v.b
    n = 0
    pts = K.line(breach[0] + 5, breach[1], hub[0], hub[1])
    cells = {}
    for i, (px, pz) in enumerate(pts):
        wob = 1.6 * math.sin(i * 0.3)
        w = 2.6 + 0.8 * math.sin(i * 0.23 + 1.0)
        for d in range(-4, 5):
            x, z = px, int(round(pz + wob)) + d
            cn = W.noise(x // 3, 0, z // 3, 91) * 0.7 + W.noise(x // 2, 1, z // 2, 92) * 0.3
            q = abs(d) / w + (cn - 0.5) * 0.7 + 0.15 * (i / float(len(pts)))
            if q < 0.45:
                blk = 'minecraft:coal_block' if cn > 0.82 else 'minecraft:black_concrete_powder'
            elif q < 0.75:
                blk = 'minecraft:gray_concrete_powder'
            elif q < 1.0:
                blk = 'minecraft:light_gray_concrete_powder'
            else:
                continue
            cells[(x, z)] = blk
    for (x, z), blk in cells.items():
        g = b.get((x, G, z))
        if g and g[0] in (SNOW, 'minecraft:white_concrete_powder', 'minecraft:gravel',
                          'minecraft:snow'):
            W.put(b, (x, G, z), blk)
            f = b.get((x, F, z))
            if f and f[0] == 'minecraft:snow':
                del b[(x, F, z)]
            n += 1
    return n


def feather_edges(v):
    """No hard square edge: the last four cells of the snowfield step down in snow layers of
    varying height, with an irregular outline (and a few bites out of it)."""
    b = v.b
    sx, sy, sz = v.size
    for z in range(sz):
        s = v.shore(z)
        for x in range(0, min(5, s)):
            d = min(x, z, sz - 1 - z)
            if d >= 4 or (x, F, z) in b:
                continue
            g = b.get((x, G, z))
            if not g or g[0] not in (SNOW, 'minecraft:white_concrete_powder'):
                continue
            dd = d + (W.noise(x, 0, z, 95) - 0.5) * 2.2
            if dd < 0.0:
                W.put(b, (x, G, z), K.AIR)
            elif dd < 3.2:
                layers = max(1, min(7, int(1 + dd * 1.9 + W.noise(x, 1, z, 96) * 2.0)))
                W.put(b, (x, G, z), 'minecraft:snow', {'layers': str(layers)})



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
                    W.put(b, (px, G, pz), 'minecraft:white_concrete_powder')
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
        if placed >= 3:
            break
        x = 3 + int(W.noise(k, 0, 0, 390) * 44)
        z = 2 + int(W.noise(k, 1, 0, 390) * 60)
        if wall_e(x, z) > 0.93 or x > v.shore(z) - 3:
            continue
        kind = 3                                         # purposeful props only: sleds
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
    v = Village(RAIDED_SIZE, shore_x=47, lane_x0=89)
    b = v.b
    terrain(v)
    doors = []
    elder = (22, 33, 8.0)
    lookout_c = (44, 9, 4.0)
    fire_c = (40, 31, 3.0)
    doors.append(track(v, 'elder', elder_tent, v, elder[0], elder[1]))
    taken = [elder, lookout_c, fire_c, (31, 33, 2.0), (44, 20, 3.0), (44, 42, 2.5), (43, 53, 3.0)]
    taken += [(v.shore(z) - 1, z, 2.6) for z in (25, 34, 46, 57)]
    taken += [(v.shore(z) - 3, z, 2.5) for z in range(v.start_z - 3, v.start_z + 4, 2)]
    cone_specs = [4.6, 3.4, 4.0, 4.2, 3.4]
    aframe_specs = [3.8, 3.4]
    igloo_specs = [3.8, 3.6, 3.4]
    kinds = [('igloo', r) for r in igloo_specs] + [('cone', r) for r in cone_specs] + \
        [('cone', r) for r in aframe_specs]
    spots = scatter(v, [r for _, r in kinds], taken, 380)
    count = {'igloo': 0, 'cone': 0, 'aframe': 0}
    cone_spots = [(sp[0], sp[1]) for (sp, _), (kn, _) in zip(spots, kinds) if kn == 'cone']
    burnt = sorted(range(len(cone_spots)), key=lambda i: math.hypot(
        cone_spots[i][0] - BREACH_C[0], cone_spots[i][1] - BREACH_C[1]))
    smash_j = min((j for j, (sp, _) in enumerate([x for x, (kn, _) in zip(spots, kinds) if kn == 'igloo'])),
                  key=lambda j: math.hypot([x for x, (kn, _) in zip(spots, kinds) if kn == 'igloo'][j][0][0] - BREACH_C[0],
                                           [x for x, (kn, _) in zip(spots, kinds) if kn == 'igloo'][j][0][1] - BREACH_C[1]))
    burnt = {i for i in burnt if i != 3}                    # tent 3 keeps its chest
    burnt = set(sorted(burnt, key=lambda i: math.hypot(cone_spots[i][0] - BREACH_C[0],
                                                       cone_spots[i][1] - BREACH_C[1]))[:2])
    for (kind_name, _), ((x, z, r), door) in zip(kinds, spots):
        j = count[kind_name]
        count[kind_name] += 1
        if kind_name == 'cone' and j in burnt:
            doors.append(track(v, 'burnt%d' % j, burnt_cone, v, x, z, r - 0.4, 500 + j, door))
        elif kind_name == 'cone':
            kind = (0, 6, 1, 3, 2, 6, 7)[j]
            h = int(round(r * (2.5 + 0.2 * W.noise(j, 0, 0, 381))))
            doors.append(track(v, 'tent%d' % j, hide_cone, v, x, z, r - 0.4, h, kind, 310 + j,
                               door=door, loot=(j == 3), band=BANDS[j % 4]))
        elif kind_name == 'aframe':
            axis = 'x' if door in ('east', 'west') else 'z'
            length, half = (7, 3) if j == 0 else (6, 2)
            x0 = x - length // 2 if axis == 'x' else x
            z0 = z if axis == 'x' else z - length // 2
            doors.append(track(v, 'aframe%d' % j, a_frame_tent, v, x0, z0, length, half, (6, 1, 7)[j],
                               330 + j, axis=axis, door_at_start=door in ('west', 'north'),
                               band=BANDS[j]))
        elif j == smash_j:
            doors.append(track(v, 'igloo%d' % j, smashed_igloo, v, x, z, r - 0.7, 340 + j, door))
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
    snow_wall_raided(v)
    fire_navy_ship(v)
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
        mound = False
        if (near and W.noise(x, 5, z, 74) < 0.5) or mound:
            W.put(b, (x, F, z), 'minecraft:snow', {'layers': str(1 + int(W.noise(x, 6, z, 75) * (4 if near else 2)))})
    soot_streak(v, BREACH_C, (30, 33))
    feather_edges(v)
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

TRIM = 'minecraft:packed_ice'          # a thin pale-blue line, not a painted stripe
SPIRE = ['minecraft:packed_ice', SNOW]


def ice_wall(x, y, z, corner=False, plinth=F):
    """Masonry, not speckle: a packed-ice plinth and corners, snow-block courses above."""
    if y <= plinth or corner:
        return 'minecraft:packed_ice'
    return SNOW


SNOW_CAP = {'layers': '4'}             # half-block snow: the rounded shoulder of a wall top


def superellipse(cx, cz, a, c, n=2.3):
    def e(x, z):
        return (abs((x - cx) / a) ** n + abs((z - cz) / c) ** n) ** (1.0 / n)
    return e


def curved_wall(v, cx, cz, a, c, thick=3.0, height=7):
    """The compound wall: a curving ring of snow (a rounded-square superellipse), three thick, a
    packed-ice plinth and one thin packed-ice line, and a smooth rounded top -- the middle of the
    wall stands a block higher than its shoulders, which are capped with half-blocks of snow. No
    merlons. Returns the wall test function."""
    b = v.b
    e = superellipse(cx, cz, a, c)
    inner = 1.0 - thick / min(a, c)
    for x in range(int(cx - a) - 1, int(cx + a) + 2):
        for z in range(int(cz - c) - 1, int(cz + c) + 2):
            t = e(x, z)
            if not (inner < t <= 1.0):
                continue
            across = (t - inner) / (1.0 - inner)          # 0 inner face .. 1 outer face
            middle = 0.3 < across < 0.72
            top = F + height - 1 + (1 if middle else 0)
            for y in range(F, top + 1):
                W.put(b, (x, y, z), ice_wall(x, y, z))
            if not middle:
                W.put(b, (x, top + 1, z), 'minecraft:snow', SNOW_CAP)
    return e


def arch_gate(v, gx, gz, axis, e, half=2, rise=5):
    """A round-arched gate through the wall: the opening is a semicircle on two straight jambs,
    whale-bone ribs line the arch at both faces and every other step through the passage."""
    b = v.b
    for t in range(-6, 7):
        x, z = (gx + t, gz) if axis == 'x' else (gx, gz + t)
        for k in range(-half - 1, half + 2):
            px, pz = (x, z + k) if axis == 'x' else (x + k, z)
            ev = e(px, pz)
            if ev < 0.85 or ev > 1.0:
                continue
            if abs(k) <= half:
                top = F + rise - 2 + int(round(2 * (1 - (k / (half + 0.5)) ** 2) ** 0.5))
                for y in range(F, top + 1):
                    W.put(b, (px, y, pz), K.AIR)
                W.put(b, (px, G, pz), 'minecraft:packed_ice')
                rib = (t % 2 == 0)
                if rib:
                    W.bone(b, (px, top + 1, pz), axis)
            else:
                if (t % 2 == 0):
                    for y in range(F, F + rise - 1):
                        W.bone(b, (px, y, pz), 'y')
    face = 'west' if gx < 30 else 'east'
    W.facing(b, (gx + (-3 if gx < 30 else 3), F + rise + 1, gz), 'avatarbending:carved_ice_wave', face) \
        if axis == 'x' else None


def round_tower(v, cx, cz, r, height, salt, cap='spire', lantern=True, band=True):
    """A watchtower in the Water Tribe manner: round, a packed-ice foot, at most one thin
    packed-ice band, arched slit windows, a viewing room under a smooth snow dome topped with a
    short ice spike (cap='spire' keeps a slender pointed spire for the tall sea-gate lookout)."""
    b = v.b
    top = F + height
    for y in range(F, top + 1):
        rr = r + (0.6 if y == F else 0.0)
        for x, z in K.disc(cx, cz, rr + 0.6):
            d = math.hypot(x - cx, z - cz)
            if d > rr - 0.6 or (y == F and d > r - 0.6):
                W.put(b, (x, y, z), 'minecraft:packed_ice' if y == F or (band and y == top - 1) else SNOW)
            elif y > F:
                W.put(b, (x, y, z), K.AIR)
    for (dx, dz) in ((1, 0), (-1, 0), (0, 1), (0, -1)):          # arched windows
        px, pz = int(round(cx + dx * r)), int(round(cz + dz * r))
        for y in (top - 4, top - 3, top - 2):
            W.put(b, (px, y, pz), 'minecraft:light_blue_stained_glass')
    floor_y = top - 5
    for x, z in K.disc(cx, cz, r - 0.8):
        W.put(b, (x, floor_y, z), 'minecraft:spruce_planks')
    lx = int(round(cx - r)) + 1
    for y in range(F, floor_y + 1):
        W.put(b, (lx, y, cz), 'minecraft:ladder', {'facing': 'east', 'waterlogged': 'false'})
    if lantern:
        W.lantern(b, (cx + 1, floor_y + 1, cz), soul=True)
    if cap == 'spire':
        h = int(r * 2.4) + 2
        for i in range(h):
            rr = (r + 0.8) * (1 - i / float(h)) ** 1.3
            for x, z in K.disc(cx, cz, rr):
                W.put(b, (x, top + 1 + i, z), SNOW if rr > 1.2 else 'minecraft:packed_ice')
        W.put(b, (int(cx), top + 1 + h, int(cz)), 'minecraft:blue_ice')
    else:
        K.dome(b, cx, top + 1, cz, r + 0.9, r + 1.0, r + 0.9, lambda x, y, z: SNOW, interior=None)
        smooth_dome(b, cx, cz, r + 0.9)
        tip = max(y for (x, y, z) in b if (x, z) == (int(cx), int(cz)) and b[(x, y, z)][0] == SNOW)
        W.put(b, (int(cx), tip + 1, int(cz)), 'minecraft:packed_ice')
        W.put(b, (int(cx), tip + 2, int(cz)), 'minecraft:blue_ice')
    W.npc_point(v.npcs, cx + (1 if r > 2.4 else 0), floor_y + 1, cz + (1 if r > 2.4 else 0), 'warrior', 'east')


def arched_door(b, ex, ez, door, base_y=F, carved=True):
    """A two-wide-looking arched doorway: an opening two high, the arch head of packed ice, one
    carved-ice block above it on the facade."""
    dx, dz = DIRV[door]
    for h in range(3):
        W.put(b, (ex, base_y + h, ez), K.AIR)
    W.put(b, (ex, base_y + 3, ez), 'minecraft:packed_ice')
    for s_ in (-1, 1):
        W.put(b, (ex + dz * s_, base_y + 2, ez + dx * s_), 'minecraft:packed_ice')
    if carved:
        W.facing(b, (ex, base_y + 4, ez), 'avatarbending:carved_ice_wave', door)


def smooth_dome(b, cx, cz, rr):
    """Round off the stair-steps of a snow dome: wherever the outer surface steps up by one block
    toward the crown, the tread gets a half-block of snow, so the rise reads as a slope."""
    R = int(rr) + 2
    top = {}
    for x in range(int(cx) - R, int(cx) + R + 1):
        for z in range(int(cz) - R, int(cz) + R + 1):
            ys = [y for y in range(F + 1, F + 14) if b.get((x, y, z), (K.AIR,))[0] == SNOW]
            if ys:
                top[(x, z)] = max(ys)
    for (x, z), t in top.items():
        if b.get((x, t + 1, z), (K.AIR,))[0] != K.AIR:
            continue
        if any(top.get((x + dx, z + dz), 0) == t + 1 for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))):
            W.put(b, (x, t + 1, z), 'minecraft:snow', {'layers': '4'})


def snow_dome(v, cx, cz, r, salt, door, loot=False, elder=False):
    """A house as a snow dome: a big igloo on a packed-ice ring with an arched entrance porch,
    furs inside, a soul lantern hung from a whale-bone rib."""
    b = v.b
    ry = r + 0.8
    K.dome(b, cx, F, cz, r + 0.5, ry, r + 0.5,
           lambda x, y, z: 'minecraft:packed_ice' if y == F else SNOW, thickness=1.2)
    for x, z in K.disc(cx, cz, r - 0.2):
        W.put(b, (x, G, z), 'minecraft:spruce_planks')
    top = F + int(ry) - 1
    while b.get((cx, top, cz), (K.AIR,))[0] == K.AIR:
        top += 1
    for x in range(cx - int(r) + 1, cx + int(r)):
        if b.get((x, top - 1, cz), (K.AIR,))[0] == K.AIR:
            W.bone(b, (x, top - 1, cz), 'x')
    dx, dz = DIRV[door]
    rr = int(r + 0.5)
    # porch: a short arched vestibule
    for k in range(rr - 1, rr + 2):
        for w in (-1, 0, 1):
            for h in range(4):
                p = (cx + dx * k + dz * w, F + h, cz + dz * k + dx * w)
                if w == 0 and h < 3:
                    W.put(b, p, K.AIR)
                elif h < 3 or w == 0:
                    W.put(b, p, 'minecraft:packed_ice' if h == 3 else SNOW)
    ex, ez = cx + dx * (rr + 1), cz + dz * (rr + 1)
    W.facing(b, (ex, F + 4, ez), 'avatarbending:carved_ice_wave', door)
    smooth_dome(b, cx, cz, r + 0.5)
    for x, z in K.disc(cx, cz, r - 1.2):
        if W.noise(x // 2, 0, z // 2, salt) < 0.55:
            W.put(b, (x, F, z), 'minecraft:white_carpet' if (x // 2 + z // 2) % 3 else 'minecraft:light_blue_carpet')
    if not elder:
        W.put(b, (cx, top - 2, cz), 'minecraft:soul_lantern', {'hanging': 'true', 'waterlogged': 'false'})
        if b.get((cx, top - 1, cz), (K.AIR,))[0] == K.AIR:
            W.bone(b, (cx, top - 1, cz), 'x')
    if loot:
        W.chest(b, (cx - dx * (rr - 2) + dz, F, cz - dz * (rr - 2) + dx), door, LOOT)
    if elder:
        # the elder keeps the old tent's hearth: the square pit, the bricks, the mats, the pot
        for x in range(cx - 1, cx + 2):
            for z in range(cz - 1, cz + 2):
                W.put(b, (x, G, z), 'minecraft:coarse_dirt')
                W.put(b, (x, F, z), 'minecraft:brick_slab' if (x, z) != (cx, cz) else K.AIR,
                      {'type': 'bottom', 'waterlogged': 'false'} if (x, z) != (cx, cz) else None)
        W.put(b, (cx, F, cz), 'minecraft:campfire', {'lit': 'true', 'signal_fire': 'false',
                                                     'facing': 'north', 'waterlogged': 'false'})
        for y in range(F + 3, top - 1):
            W.put(b, (cx, y, cz), 'minecraft:chain', {'axis': 'y', 'waterlogged': 'false'})
        W.put(b, (cx, F + 2, cz), 'minecraft:cauldron')
        W.bone(b, (cx, top - 1, cz), 'x')
        for k in (-1, 0, 1):
            for x, z in ((cx + k, cz - 2), (cx + k, cz + 2), (cx - 2, cz + k), (cx + 2, cz + k)):
                W.put(b, (x, F, z), 'minecraft:yellow_carpet')
        W.npc_point(v.npcs, cx + 1, F, cz + 2, 'southern_elder', 'north')
    return (ex + dx, F, ez + dz)


def ice_hall(v, cx, cz, length, half, salt, axis, door, loot=False):
    """A rounded-roof ice hall: low snow walls on a packed-ice plinth, a barrel vault of snow over
    whale-bone ribs, arched doorways at the ends, light-blue glass lights along the sides."""
    b = v.b
    wall_h = 3

    def at(u, w, y):
        return (cx + u, y, cz + w) if axis == 'x' else (cx + w, y, cz + u)
    L = length // 2
    for u in range(-L, L + 1):
        end = abs(u) == L
        vu = (half + 2.2) * (0.6 + 0.4 * math.sqrt(max(0.0, 1.0 - (u / (L + 1.0)) ** 2)))
        vh = int(half + 3)
        for w in range(-half, half + 1):
            side = abs(w) == half
            W.put(b, at(u, w, G), 'minecraft:spruce_planks')
            for y in range(F, F + wall_h):
                p = at(u, w, y)
                if side or end:
                    blk = 'minecraft:packed_ice' if y == F else SNOW
                    if side and y == F + 1 and u % 3 == 0 and not end:
                        blk = 'minecraft:light_blue_stained_glass'
                    W.put(b, p, blk)
                else:
                    W.put(b, p, K.AIR)
            # the vault: a tall barrel vault, rounded off toward both ends like a long dome
            for y in range(F + wall_h, F + wall_h + vh + 2):
                dy = y - (F + wall_h - 1)
                outer = math.hypot(w / (half + 0.5), dy / vu)
                inner = math.hypot(w / max(0.5, half - 0.5), dy / max(0.5, vu - 1.0))
                p = at(u, w, y)
                if outer <= 1.0 and (inner > 1.0 or end):
                    W.put(b, p, SNOW)
                elif inner <= 1.0:
                    W.put(b, p, K.AIR)
        if not end and u % 2 == 0:                   # whale-bone ribs under the vault
            for w in range(-half + 1, half):
                for y in range(F + wall_h, F + wall_h + vh + 1):
                    dy = y - (F + wall_h - 1)
                    inner = math.hypot(w / max(0.5, half - 0.5), dy / max(0.5, vu - 1.0))
                    if 0.78 < inner <= 1.0:
                        W.bone(b, at(u, w, y), 'y')
    du = L if door in ('east', 'south') else -L
    dx, dz = DIRV[door]
    e = at(du, 0, F)
    arched_door(b, e[0], e[2], door)
    for w in range(-half + 1, half):
        if W.noise(w, 0, cx, salt) < 0.6:
            for u in range(-L + 1, L):
                if W.noise(u // 2, w, cz, salt) < 0.4:
                    p = at(u, w, F)
                    W.put(b, p, 'minecraft:white_carpet')
    W.put(b, at(0, half - 1, F + wall_h - 1), 'minecraft:soul_lantern', {'hanging': 'false', 'waterlogged': 'false'}) \
        if False else None
    ceil_y = next(y for y in range(F + wall_h, F + wall_h + half + 8) if at(0, 0, y) in b and b[at(0, 0, y)][0] == SNOW)
    lp = at(0, 0, ceil_y - 1)
    W.put(b, lp, 'minecraft:soul_lantern', {'hanging': 'true', 'waterlogged': 'false'})
    if loot:
        lu = -du + (1 if du < 0 else -1)
        W.chest(b, at(lu, half - 1, F), door, LOOT)
    return (e[0] + dx, F, e[2] + dz)


EMBLEM = [  # the Water Tribe emblem, 11 wide: a crescent moon over three wave crests
    "....XXXX...",
    "..XXX......",
    ".XX........",
    ".XX........",
    "..XXX......",
    "....XXXX...",
    "...........",
    ".XX..XX..XX",
    "XOOXXOOXXOO",
    "...........",
    ".XX..XX..XX",
    "XOOXXOOXXOO",
    "...........",
    ".XX..XX..XX",
    "XOOXXOOXXOO",
]


def plaza(v, cx, cz, r):
    """The plaza: a round floor of snow ringed with packed ice, the tribe's emblem inlaid large
    enough to read (a crescent moon over three wave crests, 11 wide), a totem pole at its head,
    benches round the rim."""
    b = v.b
    for x, z in K.disc(cx, cz, r):
        d = math.hypot(x - cx, z - cz)
        W.put(b, (x, G, z), 'minecraft:packed_ice' if r - 1.2 < d else SNOW)
        W.put(b, (x, F, z), K.AIR)
    h = len(EMBLEM)
    for j, row in enumerate(EMBLEM):
        for i, ch in enumerate(row):
            if ch == '.':
                continue
            x, z = cx - 5 + i, cz - h // 2 + j
            W.put(b, (x, G, z), 'minecraft:blue_concrete' if ch == 'X' else 'minecraft:light_blue_concrete')
    tx, tz = cx, cz - r + 1
    for i, sec in enumerate(('base', 'middle', 'middle', 'top')):
        W.put(b, (tx, F + i, tz), 'avatarbending:totem_pole', {'facing': 'south', 'section': sec})
    for x, z in ((tx - 2, tz), (tx + 2, tz)):
        W.log(b, (x, F, z), 'minecraft:stripped_spruce_log')
        W.put(b, (x, F + 1, z), 'minecraft:lantern', {'hanging': 'false', 'waterlogged': 'false'})
    for a in range(0, 360, 45):
        if a in (90, 270):
            continue
        x = cx + int(round((r - 1) * math.cos(math.radians(a))))
        z = cz + int(round((r - 1) * math.sin(math.radians(a))))
        if (x, z) != (tx, tz) and abs(z - tz) > 1:
            W.slab(b, (x, F, z), 'minecraft:spruce_slab')
    W.npc_point(v.npcs, cx - 7, F, cz + 1, 'villager', 'east')
    W.npc_point(v.npcs, cx + 7, F, cz - 1, 'villager', 'west')
    W.npc_point(v.npcs, cx - 2, F, cz + 8, 'child', 'north')
    W.npc_point(v.npcs, cx + 2, F, cz + 8, 'child', 'north')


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


RB_C = (30, 40)            # the compound's centre and the plaza
RB_A, RB_C2 = 26.5, 34.5   # superellipse half-axes of the wall


def rebuilt():
    v = Village(REBUILT_SIZE, shore_x=60, lane_x0=69)
    b = v.b
    terrain(v)
    cx, cz = RB_C
    e = curved_wall(v, cx, cz, RB_A, RB_C2)
    west_gate, east_gate = (int(cx - RB_A) + 1, cz), (int(cx + RB_A) - 1, cz)
    for gx, gz in (west_gate, east_gate):
        arch_gate(v, gx, gz, 'x', e)
        for side in (-1, 1):
            if (gx, side) == (east_gate[0], -1):          # the one tall, slim lookout, over the sea gate
                round_tower(v, gx, gz + side * 7, 1.8, 17, 500 + side, cap='dome', lantern=False)
            else:
                round_tower(v, gx, gz + side * 7, 2.6, 7, 500 + side, cap='dome', lantern=False, band=False)
    # corner watchtowers sit on the wall where the curve turns
    for sx in (-1, 1):
        for sz in (-1, 1):
            t = 0.985 / 2 ** (1 / 2.3)
            round_tower(v, int(round(cx + sx * RB_A * t)), int(round(cz + sz * RB_C2 * t)), 3.9, 8,
                        510 + sx * 3 + sz, cap='dome')       # a low round bastion
    plaza(v, cx, cz, 9)
    # streets: packed snow from both gates to the plaza
    for z in range(cz - 1, cz + 2):
        for x in list(range(west_gate[0] + 1, cx - 8)) + list(range(cx + 9, east_gate[0])):
            cell = b.get((x, G, z))
            above = b.get((x, F, z))
            if cell and cell[0] == SNOW and (above is None or above[0] == K.AIR):
                W.put(b, (x, G, z), 'minecraft:white_concrete_powder')
    obstacle_course(v, 10, 59)
    sunken_pens(v, 37, 61, 2)
    # the town: snow domes and rounded-roof halls, doors toward the plaza
    taken = [(cx, cz, 10.3), (20, 64, 8.8), (44, 65, 7.0), (cx - 17, cz, 3.0), (cx + 17, cz, 3.0)]
    taken += [(cx + sx * RB_A * 0.985 / 2 ** (1 / 2.3), cz + sz * RB_C2 * 0.985 / 2 ** (1 / 2.3), 5.5) for sx in (-1, 1) for sz in (-1, 1)]
    taken += [(gx, gz + s_ * 7, 4.0) for gx, gz in (west_gate, east_gate) for s_ in (-1, 1)]
    specs = [('elder', 4.6), ('hall', 5.0), ('hall', 4.6), ('dome', 4.0), ('dome', 3.8), ('dome', 4.0),
             ('hall', 4.6), ('dome', 3.4), ('dome', 3.6), ('dome', 3.2), ('tent', 3.0), ('dome', 3.4),
             ('dome', 3.0), ('tent', 2.8), ('dome', 3.2), ('dome', 3.0), ('dome', 3.0), ('tent', 2.8),
             ('dome', 3.0), ('dome', 2.8), ('hall', 4.2), ('dome', 2.8)]
    doors, placed = [], []
    for i, (kind, r) in enumerate(specs):
        best = None
        for k in range(4000):
            x = int(cx - RB_A + 4 + W.noise(i, k, 0, 570) * (2 * RB_A - 8))
            z = int(cz - RB_C2 + 4 + W.noise(i, k, 1, 570) * (2 * RB_C2 - 8))
            if e(x, z) > 0.885 - 0.9 * r / RB_A:
                continue
            if abs(z - cz) < r + 1.5 and abs(x - cx) > 8:
                continue                                   # keep the streets clear
            if any(math.hypot(x - px, z - pz) < r + pr + 1.1 for px, pz, pr in taken + placed):
                continue
            score = math.hypot(x - cx, z - cz) + 10 * W.noise(i, k, 2, 570)
            if best is None or score < best[0]:
                best = (score, x, z)
        if best is None:
            continue
        _, x, z = best
        placed.append((x, z, r))
        door = toward(cx - x, cz - z)
        if kind == 'elder':
            doors.append(snow_dome(v, x, z, r - 0.6, 580 + i, door, elder=True))
        elif kind == 'dome':
            doors.append(snow_dome(v, x, z, r - 0.8, 580 + i, door, loot=(i == 4)))
        elif kind == 'hall':
            axis = 'x' if door in ('east', 'west') else 'z'
            doors.append(ice_hall(v, x, z, int(2 * r) - 1, 2 + (r > 4.8), 580 + i, axis, door, loot=(i == 2)))
        else:
            doors.append(cone_tent(v, x, z, r - 0.6, int(r * 2.6), 1 + i % 2, 580 + i, door=door,
                                   band='minecraft:blue_wool'))
    v.placed_houses = len(placed)
    drying_rack(v, 49, 42, 4, 'z', 562) if (49, 42) not in b else None
    for z in (24, 30, 50, 56):
        canoe(v, v.shore(z) - 3, z, 5, 'x')
    W.npc_point(v.npcs, cx + 3, F, cz + 6, 'creature:polar_bear_dog', 'west')    # loose on the plaza
    ice_dodging_lane(v)
    # the street from the sea gate to the dock landing
    for z in range(cz - 3, cz + 4):
        for x in range(east_gate[0] + 2, v.shore(z)):
            W.put(b, (x, G, z), 'minecraft:spruce_planks' if x > east_gate[0] + 3 else SNOW)
            W.put(b, (x, F, z), K.AIR) if b.get((x, F, z), (K.AIR,))[0] == 'minecraft:snow' else None
    for z in range(v.start_z - 2, cz + 4):
        for x in range(v.shore(z) - 2, v.shore(z) + 1):
            if b.get((x, G, z), (None,))[0] not in ('minecraft:water',):
                W.put(b, (x, G, z), 'minecraft:spruce_planks')
                W.fill(b, x, 0, z, x, G - 1, z, 'minecraft:spruce_log', {'axis': 'y'})
                W.put(b, (x, F, z), K.AIR)
    for i, d in enumerate(doors):
        if i % 2 == 0 and b.get(d, (K.AIR,))[0] == K.AIR:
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
    W.assert_water_contained(b, v.size, name)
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
