"""Badgermole assets for GeckoLib 4 (earth spec 3, 6, 7; ruling P-7). Original art.

    python3 build_scripts/earth/generate_badgermole_assets.py

Writes:
- the Bedrock-format geo model (1 px = 1/16 block, Y up, the animal faces -Z): a low, broad trunk,
  heaviest at the shoulders (a hump) and sloping to the rump, with a shaggy fur skirt along the
  flanks; a wedge head that tapers in three steps (skull, muzzle, long blunt snout) to a big dark
  nose; short thick legs; huge pale digging claws on the forepaws; a stubby tail. About 2.8
  blocks from nose to rump, 1.75 wide and 1.5 tall at the hump;
- four animations: idle (breathing, slow blind head sweep, snout sniffing), walk (diagonal-pair
  gait with body bob), stamp (rear up and slam the forepaws, claws raking; play-once, the attack)
  and calm (pacified by music: lies down sphinx-like, forepaws out, head low, slow breathing);
- a 256x128 texture painted procedurally: brown fur in short strands, darker belly and legs, ONE
  white stripe between TWO black ones from the forehead over the hump down the back to the tail,
  white mask-like face patches, no visible eyes (blind: a dark band where they would be), a dark
  nose pad and big pale claws;
- the spawn egg item model.

Deterministic (no RNG: grain from earth_pixels.hash01), so a re-run without a design change is
byte-identical. UVs are packed automatically from the cube list, so the geometry and the paint
can never drift apart.
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from earth_pixels import ASSETS, MODELS_ITEM, TEX_ENTITY, hash01, mix, new, save, write_json  # noqa: E402

TEX_W, TEX_H = 256, 128

# --- palette ---------------------------------------------------------------------------------
FUR = (116, 80, 49)
FUR_LIGHT = (152, 112, 72)
FUR_DARK = (80, 54, 33)
BELLY = (54, 38, 26)
WHITE = (238, 233, 220)
WHITE_SHADE = (206, 199, 184)
BLACK = (30, 26, 24)
BLACK_SHEEN = (54, 47, 43)
CLAW = (234, 225, 200)
CLAW_BASE = (178, 162, 130)
NOSE = (44, 32, 31)
NOSE_SHINE = (96, 74, 70)
PAD = (40, 30, 26)
MUZZLE = (214, 200, 178)
CREAM = (236, 222, 190)
CREAM_SHADE = (208, 192, 160)

# The back stripe: one 4 px white stripe between two 3 px black ones, centred on every face.
STRIPE_W, BLACK_W = 4, 3


def cube(name, origin, size, kind):
    return dict(name=name, origin=list(origin), size=list(size), kind=kind)


def mirror_x(c, name):
    (x, y, z), (w, h, d) = c['origin'], c['size']
    return dict(c, name=name, origin=[-(x + w), y, z])


def claws(side, xs, y, z, length, tip):
    """Pale claws reaching forward (-Z) from a paw: a slab and a hooked tip curling down."""
    out = []
    for i, x in enumerate(xs):
        x0 = x if side == 'left' else -(x + 2)
        out.append(cube('claw_%s_%d' % (side, i), (x0, y + 1, z - length), (2, 2, length), 'claw'))
        if tip:
            out.append(cube('claw_tip_%s_%d' % (side, i), (x0, y, z - length - 1), (2, 2, 1), 'claw_tip'))
    return out


def bones():
    """[(name, parent, pivot, rotation, cubes)]."""
    body = [
        cube('chest', (-13, 6, -12), (26, 15, 12), 'coat'),
        cube('hump', (-11, 21, -11), (22, 3, 10), 'coat'),
        cube('hind', (-12, 6, 0), (24, 13, 11), 'coat'),
        cube('rump', (-10, 7, 11), (20, 10, 3), 'coat'),
        cube('skirt', (-14, 3, -11), (28, 6, 24), 'skirt'),
        cube('belly', (-11, 4, -10), (22, 2, 20), 'belly'),
        cube('bib', (-8, 4, -13), (16, 8, 1), 'bib'),                  # the pale cream chest
    ]
    # A huge rounded head (18 px, about 70 % of the trunk's width) built in steps: the skull, a brow
    # shelf, a crown and a chin, then a broad pale cream muzzle in front and the blunt snout.
    head = [
        cube('skull', (-9, 8, -21), (18, 10, 9), 'skull'),
        cube('brow', (-8, 17, -22), (16, 3, 2), 'crown'),
        cube('crown', (-7, 18, -20), (14, 3, 7), 'crown'),
        cube('chin', (-7, 7, -20), (14, 1, 7), 'chin'),
        cube('muzzle', (-6, 8, -26), (12, 8, 5), 'muzzle'),
    ]
    snout = [
        cube('snout', (-4, 9, -32), (8, 6, 6), 'snout'),
        cube('nose', (-4, 9, -33), (8, 6, 1), 'nose'),
    ]
    fl_upper = cube('arm_front_left', (5, 4, -10), (9, 8, 8), 'leg')
    fl_paw = [cube('forearm_front_left', (6, 0, -10), (7, 5, 7), 'leg')] + claws('left', (6, 8.5, 11), 0, -10, 7, True)
    fr_upper = mirror_x(fl_upper, 'arm_front_right')
    fr_paw = [mirror_x(fl_paw[0], 'forearm_front_right')] + claws('right', (6, 8.5, 11), 0, -10, 7, True)
    bl = [cube('leg_back_left', (5, 0, 3), (7, 8, 7), 'leg')] + claws('left', (5.5, 9), -1, 3, 2, False)
    br = [mirror_x(bl[0], 'leg_back_right')] + claws('right', (5.5, 9), -1, 3, 2, False)
    tail = [cube('tail', (-2, 12, 13), (4, 4, 5), 'tail')]
    return [
        ('root', None, [0, 0, 0], None, []),
        ('body', 'root', [0, 12, 0], None, body),
        ('head', 'body', [0, 15, -12], None, head),
        ('snout', 'head', [0, 12, -24], None, snout),
        ('leg_front_left', 'body', [9.5, 11, -6], None, [fl_upper]),
        ('paw_front_left', 'leg_front_left', [9.5, 4, -6], None, fl_paw),
        ('leg_front_right', 'body', [-9.5, 11, -6], None, [fr_upper]),
        ('paw_front_right', 'leg_front_right', [-9.5, 4, -6], None, fr_paw),
        ('leg_back_left', 'body', [8.5, 8, 6.5], None, bl),
        ('leg_back_right', 'body', [-8.5, 8, 6.5], None, br),
        ('tail', 'body', [0, 16, 13], [-30, 0, 0], tail),
    ]


def pack(all_cubes):
    """Shelf-pack every cube's box-UV net into the texture; sets c['uv']."""
    x = y = shelf = 0
    for c in sorted(all_cubes, key=lambda c: (-(c['size'][2] + c['size'][1]), c['name'])):
        w, h, d = (int(math.ceil(v)) for v in c['size'])
        nw, nh = 2 * (w + d), d + h
        if x + nw > TEX_W:
            x, y, shelf = 0, y + shelf + 1, 0
        if y + nh > TEX_H:
            raise SystemExit('badgermole texture too small for the cube nets')
        c['uv'] = [x, y]
        x += nw + 1
        shelf = max(shelf, nh)


def geo(bone_list):
    out = []
    for name, parent, pivot, rotation, cubes in bone_list:
        bone = {'name': name, 'pivot': pivot}
        if parent:
            bone['parent'] = parent
        if rotation:
            bone['rotation'] = rotation
        if cubes:
            bone['cubes'] = [{'origin': c['origin'], 'size': c['size'], 'uv': c['uv']} for c in cubes]
        out.append(bone)
    return {'format_version': '1.12.0', 'minecraft:geometry': [{
        'description': {'identifier': 'geometry.badgermole', 'texture_width': TEX_W, 'texture_height': TEX_H,
                        'visible_bounds_width': 5, 'visible_bounds_height': 3, 'visible_bounds_offset': [0, 1, 0]},
        'bones': out}]}


# --- animations ------------------------------------------------------------------------------
# GeckoLib (checked in game): a negative X rotation swings a leg's foot forward (-Z) and up, and
# lifts the front of the body; a positive X rotation of the head tips the nose down.
def kf(*pairs):
    return {'%.2f' % t: list(v) for t, v in pairs}


def hold(v, length):
    return kf((0.0, v), (length, v))


def animations():
    walk_len = 1.0
    half = walk_len / 2

    def swing(a):
        return kf((0.0, (-a, 0, 0)), (half, (a, 0, 0)), (walk_len, (-a, 0, 0)))

    def paw_flex(a):
        # the forepaw trails and flicks its claws as the leg swings back
        return kf((0.0, (0, 0, 0)), (half * 0.8, (a, 0, 0)), (half, (0, 0, 0)), (walk_len, (0, 0, 0)))

    calm_len = 6.0
    return {'format_version': '1.8.0', 'animations': {
        'animation.badgermole.idle': {'loop': True, 'animation_length': 4.0, 'bones': {
            'body': {'scale': kf((0.0, (1, 1, 1)), (2.0, (1.02, 1.035, 1.0)), (4.0, (1, 1, 1)))},
            # A slow blind sweep of the head, nose low, feeling the air.
            'head': {'rotation': kf((0.0, (0, 0, 0)), (1.2, (5, 14, 0)), (2.0, (8, 0, 0)),
                                    (3.0, (4, -14, 0)), (4.0, (0, 0, 0)))},
            # Sniffing: quick twitches of the snout.
            'snout': {'rotation': kf((0.0, (0, 0, 0)), (0.15, (-7, 0, 0)), (0.3, (0, 0, 0)), (0.45, (-7, 0, 0)),
                                     (0.6, (0, 0, 0)), (2.2, (0, 0, 0)), (2.35, (-7, 3, 0)), (2.5, (0, 0, 0)),
                                     (2.65, (-7, -3, 0)), (2.8, (0, 0, 0)), (4.0, (0, 0, 0)))},
            'tail': {'rotation': kf((0.0, (0, -8, 0)), (2.0, (0, 8, 0)), (4.0, (0, -8, 0)))}}},
        'animation.badgermole.walk': {'loop': True, 'animation_length': walk_len, 'bones': {
            'leg_front_left': {'rotation': swing(24.0)},
            'leg_back_right': {'rotation': swing(22.0)},
            'leg_front_right': {'rotation': swing(-24.0)},
            'leg_back_left': {'rotation': swing(-22.0)},
            'paw_front_left': {'rotation': paw_flex(18.0)},
            'body': {'rotation': kf((0.0, (0, 0, 2.5)), (half, (0, 0, -2.5)), (walk_len, (0, 0, 2.5))),
                     'position': kf((0.0, (0, 0, 0)), (0.25, (0, -0.6, 0)), (half, (0, 0, 0)), (0.75, (0, -0.6, 0)),
                                    (walk_len, (0, 0, 0)))},
            'head': {'rotation': kf((0.0, (5, 0, 0)), (0.25, (-2, 0, 0)), (half, (5, 0, 0)), (0.75, (-2, 0, 0)),
                                    (walk_len, (5, 0, 0)))},
            'tail': {'rotation': kf((0.0, (0, 10, 0)), (half, (0, -10, 0)), (walk_len, (0, 10, 0)))}}},
        # The attack and the trial's pad stamp: rear up on the hind legs, forepaws high with the
        # claws spread, then slam down; the head ducks and the snout tucks.
        'animation.badgermole.stamp': {'loop': False, 'animation_length': 1.1, 'bones': {
            'body': {'rotation': kf((0.0, (0, 0, 0)), (0.35, (-24, 0, 0)), (0.55, (5, 0, 0)), (0.7, (0, 0, 0)),
                                    (1.1, (0, 0, 0))),
                     'position': kf((0.0, (0, 0, 0)), (0.35, (0, 3, 2)), (0.55, (0, -1.5, 0)), (0.75, (0, 0, 0)),
                                    (1.1, (0, 0, 0)))},
            'leg_front_left': {'rotation': kf((0.0, (0, 0, 0)), (0.35, (-70, 0, -12)), (0.55, (12, 0, 0)),
                                              (0.75, (0, 0, 0)), (1.1, (0, 0, 0)))},
            'leg_front_right': {'rotation': kf((0.0, (0, 0, 0)), (0.38, (-76, 0, 12)), (0.57, (14, 0, 0)),
                                               (0.77, (0, 0, 0)), (1.1, (0, 0, 0)))},
            'paw_front_left': {'rotation': kf((0.0, (0, 0, 0)), (0.35, (35, 0, 0)), (0.55, (-10, 0, 0)), (0.8, (0, 0, 0)),
                                              (1.1, (0, 0, 0)))},
            'paw_front_right': {'rotation': kf((0.0, (0, 0, 0)), (0.38, (35, 0, 0)), (0.57, (-10, 0, 0)), (0.8, (0, 0, 0)),
                                               (1.1, (0, 0, 0)))},
            'leg_back_left': {'rotation': kf((0.0, (0, 0, 0)), (0.35, (22, 0, 0)), (0.55, (0, 0, 0)), (1.1, (0, 0, 0)))},
            'leg_back_right': {'rotation': kf((0.0, (0, 0, 0)), (0.35, (22, 0, 0)), (0.55, (0, 0, 0)), (1.1, (0, 0, 0)))},
            'head': {'rotation': kf((0.0, (0, 0, 0)), (0.35, (16, 0, 0)), (0.55, (-10, 0, 0)), (0.8, (0, 0, 0)),
                                    (1.1, (0, 0, 0)))},
            'snout': {'rotation': kf((0.0, (0, 0, 0)), (0.35, (-14, 0, 0)), (0.6, (6, 0, 0)), (1.1, (0, 0, 0)))}}},
        # Pacified by music: lies down like a sphinx, forepaws stretched out in front with the claws
        # flat on the ground, hind legs tucked, head low; slow breathing; every so often the snout
        # lifts toward the sound.
        'animation.badgermole.calm': {'loop': True, 'animation_length': calm_len, 'bones': {
            'body': {'position': hold((0, -5, 0), calm_len),
                     'scale': kf((0.0, (1, 1, 1)), (3.0, (1.025, 1.04, 1.0)), (calm_len, (1, 1, 1)))},
            'leg_front_left': {'rotation': hold((-80, 0, 0), calm_len)},
            'leg_front_right': {'rotation': hold((-80, 0, 0), calm_len)},
            'paw_front_left': {'rotation': hold((80, 0, 0), calm_len)},
            'paw_front_right': {'rotation': hold((80, 0, 0), calm_len)},
            'leg_back_left': {'rotation': hold((75, 0, 0), calm_len)},
            'leg_back_right': {'rotation': hold((75, 0, 0), calm_len)},
            'head': {'rotation': kf((0.0, (14, 0, 0)), (2.5, (14, 0, 0)), (3.2, (0, 8, 0)), (4.4, (0, 8, 0)),
                                    (5.2, (14, 0, 0)), (calm_len, (14, 0, 0)))},
            'snout': {'rotation': kf((0.0, (0, 0, 0)), (3.3, (0, 0, 0)), (3.45, (-7, 0, 0)), (3.6, (0, 0, 0)),
                                     (3.75, (-7, 0, 0)), (3.9, (0, 0, 0)), (calm_len, (0, 0, 0)))},
            'tail': {'rotation': hold((25, 0, 0), calm_len)}}},
    }}


# --- texture ---------------------------------------------------------------------------------
def net(c):
    """Face rectangles (x0, y0, w, h) of a cube's box-UV net. Top/bottom/north/south faces run
    across X in u, so a stripe centred on u is centred on the animal's spine."""
    (u, v), (w, h, d) = c['uv'], (int(math.ceil(s)) for s in c['size'])
    return {
        'top': (u + d, v, w, d),
        'bottom': (u + d + w, v, w, d),
        'east': (u, v + d, d, h),
        'north': (u + d, v + d, w, h),
        'west': (u + d + w, v + d, d, h),
        'south': (u + 2 * d + w, v + d, w, h),
    }


class Canvas:
    def __init__(self):
        self.img = new(TEX_W, TEX_H)
        self.px = self.img.load()

    def set(self, x, y, rgb, alpha=255):
        if 0 <= x < TEX_W and 0 <= y < TEX_H:
            self.px[x, y] = tuple(int(max(0, min(255, c))) for c in rgb[:3]) + (alpha,)

    def get(self, x, y):
        return self.px[x, y][:3]

    def clear(self, x, y):
        if 0 <= x < TEX_W and 0 <= y < TEX_H:
            self.px[x, y] = (0, 0, 0, 0)


def fill(cv, rect, rgb, salt, grain=8):
    x0, y0, w, h = rect
    for y in range(h):
        for x in range(w):
            cv.set(x0 + x, y0 + y, tuple(v + (hash01(x0 + x, y0 + y, salt) - 0.5) * grain for v in rgb))


def fur(cv, rect, top, bottom, salt, direction=(0.35, 1.0), density=0.8, grain=14):
    """Fur: a vertical light-to-dark ramp with per-pixel grain, then short strands of lighter and
    darker hair laid along `direction` (in face pixels), so the coat reads as fur, not noise."""
    x0, y0, w, h = rect
    for y in range(h):
        base = mix(top, bottom, y / max(1, h - 1))
        for x in range(w):
            g = (hash01(x0 + x, y0 + y, salt) - 0.5) * grain
            cv.set(x0 + x, y0 + y, tuple(c + g for c in base[:3]))
    dx, dy = direction
    n = math.hypot(dx, dy)
    dx, dy = dx / n, dy / n
    for sy in range(-2, h + 1, 2):
        for sx in range(-1, w + 1, 2):
            r = hash01(x0 + sx, y0 + sy, salt + 7)
            if r > density:
                continue
            length = 2 + int(hash01(x0 + sx, y0 + sy, salt + 9) * 3)
            light = hash01(x0 + sx, y0 + sy, salt + 11) > 0.45
            amount = (24 if light else -26) * (0.55 + 0.45 * hash01(sx, sy, salt + 3))
            jx = sx + (hash01(x0 + sx, y0 + sy, salt + 13) - 0.5) * 1.4
            jy = sy + (hash01(x0 + sx, y0 + sy, salt + 17) - 0.5) * 1.4
            for i in range(length):
                fx, fy = int(round(jx + dx * i)), int(round(jy + dy * i))
                if 0 <= fx < w and 0 <= fy < h:
                    c = cv.get(x0 + fx, y0 + fy)
                    fade = 1.0 - i / (length + 1) * 0.6
                    cv.set(x0 + fx, y0 + fy, tuple(v + amount * fade for v in c))


def stripe_bands(w, white_w=STRIPE_W, black_w=BLACK_W):
    c = w // 2
    wh = range(c - white_w // 2, c - white_w // 2 + white_w)
    return range(wh.start - black_w, wh.start), wh, range(wh.stop, wh.stop + black_w)


def stripe(cv, rect, salt, white_w=STRIPE_W, black_w=BLACK_W, rows=None):
    """The back stripe on a face whose u axis runs across the spine: white between black, with
    a few fur pixels breaking the edges so it reads as a pattern in the coat, not paint."""
    x0, y0, w, h = rect
    b1, wh, b2 = stripe_bands(w, white_w, black_w)
    for x in range(w):
        if x in wh:
            col, alt = WHITE, WHITE_SHADE
        elif x in b1 or x in b2:
            col, alt = BLACK, BLACK_SHEEN
        else:
            continue
        outer = x in (b1.start, b2.stop - 1) if black_w else False
        for y in (rows if rows is not None else range(h)):
            g = hash01(x0 + x, y0 + y, salt)
            if outer and g < 0.18:
                continue  # ragged outer edge: the brown shows through
            base = alt if g > 0.72 else col
            cv.set(x0 + x, y0 + y, tuple(v + (g - 0.5) * 10 for v in base))


def jag(cv, rect, salt, depth=2):
    """Cut a ragged hem into the bottom rows of a side face (rendered cutout: fur fringe)."""
    x0, y0, w, h = rect
    for x in range(w):
        k = int(hash01(x0 + x, y0, salt) * (depth + 1))
        if x % 3 == 1:
            k = max(k, 1)
        for y in range(h - k, h):
            cv.clear(x0 + x, y0 + y)


def paint(cv, c, salt):
    f = net(c)
    kind, name = c['kind'], c['name']
    side = ('east', 'west')
    if kind == 'coat':
        tall = name in ('chest', 'hind')
        fur(cv, f['top'], FUR_LIGHT, FUR, salt, direction=(0.1, 1.0))
        fill(cv, f['bottom'], BELLY, salt + 1)
        for s in side:
            fur(cv, f[s], FUR_LIGHT, FUR_DARK if tall else FUR, salt + 2, direction=(0.5, 1.0))
        for s in ('north', 'south'):
            fur(cv, f[s], FUR_LIGHT, FUR_DARK, salt + 3, direction=(0.15, 1.0))
        stripe(cv, f['top'], salt + 20)
        if name == 'hump':
            stripe(cv, f['north'], salt + 21)   # over the shoulders toward the head
            stripe(cv, f['south'], salt + 22)   # and down the step onto the back
        if name == 'rump':
            stripe(cv, f['south'], salt + 23)   # down the rump to the tail
        if name == 'chest':
            stripe(cv, f['north'], salt + 24, rows=range(0, 3))
    elif kind == 'skirt':
        # Long guard hairs hanging over the flanks: dark, vertical strands, ragged hem.
        for s in side + ('north', 'south'):
            fur(cv, f[s], FUR, FUR_DARK, salt + 4, direction=(0.0, 1.0), density=0.95)
            jag(cv, f[s], salt + 5)
        for s in ('top', 'bottom'):
            x0, y0, w, h = f[s]
            for y in range(h):
                for x in range(w):
                    cv.clear(x0 + x, y0 + y)
    elif kind == 'belly':
        for s, rect in f.items():
            fur(cv, rect, FUR_DARK, BELLY, salt + 6, direction=(0.0, 1.0))
    elif kind == 'leg':
        for s in side + ('north', 'south', 'top'):
            fur(cv, f[s], FUR, BELLY, salt + 7, direction=(0.0, 1.0))
        fill(cv, f['bottom'], PAD, salt + 8)
    elif kind == 'skull':
        fur(cv, f['top'], FUR_LIGHT, FUR, salt + 9, direction=(0.0, 1.0))
        stripe(cv, f['top'], salt + 25, black_w=2)
        fill(cv, f['bottom'], CREAM_SHADE, salt + 10)
        for s in side:
            skull_side(cv, f[s], salt + 11)
        skull_front(cv, f['north'], salt + 12)
        fur(cv, f['south'], FUR, FUR_DARK, salt + 13)
    elif kind == 'muzzle':
        # a broad pale cream muzzle: short cream fur, a faint darker line for the mouth
        for s_, rect in f.items():
            fur(cv, rect, CREAM, CREAM_SHADE, salt + 14, direction=(1.0, 0.2), density=0.45, grain=8)
        x0, y0, w, h = f['north']
        for x in range(w):
            cv.set(x0 + x, y0 + h - 2, (150, 124, 98))
    elif kind == 'crown':
        fur(cv, f['top'], FUR_LIGHT, FUR, salt + 40, direction=(0.0, 1.0))
        stripe(cv, f['top'], salt + 41, black_w=2)
        for s_ in side + ('north', 'south', 'bottom'):
            fur(cv, f[s_], FUR_LIGHT, FUR, salt + 42, direction=(0.2, 1.0))
        stripe(cv, f['north'], salt + 43, black_w=2)
    elif kind == 'chin':
        for s_, rect in f.items():
            fur(cv, rect, CREAM, CREAM_SHADE, salt + 44, direction=(0.0, 1.0), density=0.5, grain=8)
    elif kind == 'bib':
        for s_, rect in f.items():
            fur(cv, rect, CREAM, CREAM_SHADE, salt + 45, direction=(0.0, 1.0), density=0.7, grain=10)
    elif kind == 'snout':
        # Long blunt snout: pale, short-haired, a thin white blaze along the top.
        for s in side + ('top', 'south'):
            fur(cv, f[s], CREAM, mix(CREAM, FUR_DARK, 0.3), salt + 19, direction=(1.0, 0.15), density=0.5, grain=8)
        pass
        fill(cv, f['bottom'], mix(CREAM, FUR_DARK, 0.35), salt + 30)
        x0, y0, w, h = f['north']
        fill(cv, f['north'], CREAM, salt + 31)
        for s in side:  # the mouth line along the lower side
            x0, y0, w, h = f[s]
            for x in range(w):
                cv.set(x0 + x, y0 + h - 2, (70, 50, 44))
    elif kind == 'nose':
        for s, rect in f.items():
            fill(cv, rect, NOSE, salt + 32)
        x0, y0, w, h = f['north']
        for x in range(1, w - 1):
            cv.set(x0 + x, y0, NOSE_SHINE)
        cv.set(x0 + 1, y0 + 2, (14, 10, 10))
        cv.set(x0 + w - 2, y0 + 2, (14, 10, 10))
        for x in range(2, w - 2):  # the split under the nose
            cv.set(x0 + x, y0 + h - 1, (24, 16, 16))
    elif kind in ('claw', 'claw_tip'):
        for s, (x0, y0, w, h) in f.items():
            for y in range(h):
                for x in range(w):
                    if kind == 'claw_tip':
                        t = 0.0
                    elif s in side:
                        t = x / max(1, w - 1)   # base (toward the paw) darker
                    elif s in ('top', 'bottom'):
                        t = y / max(1, h - 1)
                    else:
                        t = 0.5
                    col = mix(CLAW, CLAW_BASE, 0.85 * t)
                    cv.set(x0 + x, y0 + y, tuple(v + (hash01(x0 + x, y0 + y, salt) - 0.5) * 10 for v in col))
    elif kind == 'tail':
        for s, rect in f.items():
            fur(cv, rect, FUR, FUR_DARK, salt + 33, direction=(0.0, 1.0))
        stripe(cv, f['top'], salt + 34, white_w=2, black_w=1)
        stripe(cv, f['south'], salt + 35, white_w=2, black_w=1)


def skull_front(cv, rect, salt):
    """Skull front (14 x 10). Only its rim shows around the muzzle: the white stripe and black
    bands come down the forehead, a dark band crosses where eyes would be (blind; two closed
    slits), and white mask patches cover the cheeks below it."""
    x0, y0, w, h = rect
    fur(cv, rect, FUR_LIGHT, FUR, salt, direction=(0.0, 1.0))
    b1, wh, b2 = stripe_bands(w, 4, 2)
    for y in range(h):
        for x in range(w):
            g = (hash01(x0 + x, y0 + y, salt + 1) - 0.5) * 10
            col = None
            if y >= 4:
                col = CREAM if hash01(x0 + x, y0 + y, salt + 2) > 0.12 else CREAM_SHADE
            elif y >= 2 and (x <= 4 or x >= w - 5):
                col = BLACK
            if col is None and (x in b1 or x in b2):
                col = BLACK
            if x in wh and y < 4:
                col = WHITE
            if col is not None:
                cv.set(x0 + x, y0 + y, tuple(v + g for v in col))
    for x in (2, 3, w - 4, w - 3):
        cv.set(x0 + x, y0 + 3, (12, 10, 10))


def skull_side(cv, rect, salt):
    """Skull side (7 x 10): brown above, the dark eye band, the white mask below."""
    x0, y0, w, h = rect
    fur(cv, rect, FUR_LIGHT, FUR, salt, direction=(0.6, 1.0))
    for y in range(h):
        for x in range(w):
            g = (hash01(x0 + x, y0 + y, salt + 1) - 0.5) * 10
            if y in (2, 3):
                cv.set(x0 + x, y0 + y, tuple(v + g for v in BLACK))
            elif y >= 4 + (1 if hash01(x0 + x, y0, salt) > 0.7 else 0):
                cv.set(x0 + x, y0 + y, tuple(v + g for v in (CREAM if y < h - 1 else CREAM_SHADE)))


def muzzle_side(cv, rect, salt):
    """Muzzle side (5 x 7): the mask continues: black band top, white below."""
    x0, y0, w, h = rect
    for y in range(h):
        for x in range(w):
            g = (hash01(x0 + x, y0 + y, salt) - 0.5) * 10
            col = FUR if y == 0 else BLACK if y in (1, 2) else WHITE if y < h - 1 else WHITE_SHADE
            cv.set(x0 + x, y0 + y, tuple(v + g for v in col))


def muzzle_front(cv, rect, salt):
    """Muzzle front (10 x 7) around the snout: white cheeks, the forehead stripe ending above."""
    x0, y0, w, h = rect
    for y in range(h):
        for x in range(w):
            g = (hash01(x0 + x, y0 + y, salt) - 0.5) * 10
            col = WHITE if y >= 2 else (BLACK if x in (2, 3, w - 4, w - 3) else WHITE if 4 <= x < w - 4 else FUR)
            cv.set(x0 + x, y0 + y, tuple(v + g for v in col))


def texture(bone_list):
    cv = Canvas()
    salt = 1
    for _, _, _, _, cubes in bone_list:
        for c in cubes:
            paint(cv, c, salt)
            salt += 3
    return cv.img


def main():
    bone_list = bones()
    pack([c for b in bone_list for c in b[4]])
    write_json(geo(bone_list), ASSETS, 'geo', 'entity', 'badgermole.geo.json')
    write_json(animations(), ASSETS, 'animations', 'entity', 'badgermole.animation.json')
    save(texture(bone_list), TEX_ENTITY, 'badgermole.png')
    write_json({'parent': 'minecraft:item/template_spawn_egg'}, MODELS_ITEM, 'badgermole_spawn_egg.json')
    print('wrote badgermole geo, animations, texture and spawn egg model')


if __name__ == '__main__':
    main()
