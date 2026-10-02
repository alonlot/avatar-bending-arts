"""Pillow textures + item models for the five Fire Nation armor sets and the two regalia
headpieces (Plan 1E Task 9; Fire spec sections 4 and 5).

    python build_scripts/generate_fire_armor_textures.py

Writes, under src/main/resources/assets/avatarbending/:
  textures/item/<set>_<piece>.png              16x16 inventory icon (22)
  textures/models/armor/<material>_layer_1.png 64x32 humanoid layer 1: helmet, chestplate, boots
  textures/models/armor/<material>_layer_2.png 64x32 humanoid layer 2: leggings (the 5 sets only)
  models/item/<set>_<piece>.json               minecraft:item/generated models (22)

The armor sheets are painted on the real vanilla box-UV layout (verified against vanilla's
iron_layer_1 / iron_layer_2): head box at (0,0), hat shell at (32,0), body at (16,16), arms at
(40,16), legs at (0,16). Boots paint only the sole and leg rows 26..31, leggings only the leg
rows 20..28 and body rows 27..31 (vanilla's own coverage), so every piece renders at the right
height. The hat shell is 0.5 px larger than the head, so decals painted there (crown prongs,
imperial spikes, sage cap) stand proud of the head.

DEVIATIONS from canon, stated here and in Task 9's report:
  * Surface decals only. A true skull faceplate, three real helmet spikes, five real crown prongs
    and the tall sage headpiece need sculpted 3D models; here they are painted on the armor skin
    (the hat shell gives a small relief). The sculpted pass is follow-up modelling work.
  * Fire Army heavy ships ONLY the skull-faceplate helmet. Canon says officers wear it without
    the faceplate; that variant is not added (no invented items).
  * Fire Sage ships ONLY the red robes. Canon: white at funerals; that recolour is not added.
Item names, canon notes and palette follow the Fire spec; palette = red, black, gold, white, gray.
"""
import json
import os

from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending')
TEX_ITEM = os.path.join(ASSETS, 'textures', 'item')
TEX_ARMOR = os.path.join(ASSETS, 'textures', 'models', 'armor')
MODELS = os.path.join(ASSETS, 'models', 'item')

PIECES = ('helmet', 'chestplate', 'leggings', 'boots')
OUTLINE = (24, 14, 12, 255)


def rgb(r, g, b):
    return (r, g, b, 255)


# One clear colour family per set. base = main cloth, dark/light = shading, trim = edging,
# accent = gold detail. Sets are told apart by hue AND trim: light = russet leather, heavy =
# dark crimson with black and steel, imperial = bright red with black and gold, yuyan = amber
# with a red headband, sage = crimson with white.
PAL = {
    'fire_army_light': dict(base=rgb(122, 54, 40), dark=rgb(78, 34, 26), light=rgb(154, 78, 54),
                            trim=rgb(46, 26, 20), accent=rgb(205, 172, 62)),
    'fire_army_heavy': dict(base=rgb(126, 24, 22), dark=rgb(84, 16, 16), light=rgb(164, 42, 34),
                            trim=rgb(30, 30, 32), accent=rgb(222, 184, 66), steel=rgb(116, 116, 122),
                            bone=rgb(214, 206, 186), flame=rgb(238, 112, 32)),
    'imperial_firebender': dict(base=rgb(192, 28, 24), dark=rgb(132, 18, 18), light=rgb(228, 58, 42),
                                trim=rgb(22, 20, 20), accent=rgb(244, 200, 60)),
    'yuyan_archer': dict(base=rgb(152, 106, 48), dark=rgb(100, 68, 30), light=rgb(186, 136, 68),
                         trim=rgb(62, 42, 22), accent=rgb(210, 164, 56), band=rgb(178, 44, 32)),
    'fire_sage': dict(base=rgb(172, 34, 46), dark=rgb(122, 22, 34), light=rgb(206, 62, 66),
                      trim=rgb(244, 240, 230), accent=rgb(232, 190, 60)),
}
GOLD = rgb(238, 196, 58)
GOLD_DARK = rgb(170, 128, 22)
VELVET = rgb(70, 22, 26)

# ------------------------------------------------------------------ box-UV faces

def box_faces(ox, oy, w, h, d):
    """Minecraft box UV net: top/bottom above, left/front/right/back below."""
    return {'top': (ox + d, oy, w, d), 'bottom': (ox + d + w, oy, w, d),
            'left': (ox, oy + d, d, h), 'front': (ox + d, oy + d, w, h),
            'right': (ox + d + w, oy + d, d, h), 'back': (ox + 2 * d + w, oy + d, w, h)}


HEAD = box_faces(0, 0, 8, 8, 8)
HAT = box_faces(32, 0, 8, 8, 8)
BODY = box_faces(16, 16, 8, 12, 4)
ARM = box_faces(40, 16, 4, 12, 4)
LEG = box_faces(0, 16, 4, 12, 4)
SIDES = ('left', 'front', 'right', 'back')


class Sheet:
    """A 64x32 armor layer; every paint call is in a face's local coordinates and clipped to it,
    so a stray coordinate can never leak into a neighbouring face."""

    def __init__(self):
        self.img = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
        self.px = self.img.load()

    def put(self, face, lx, ly, lw, lh, color):
        fx, fy, fw, fh = face
        for j in range(ly, ly + lh):
            for i in range(lx, lx + lw):
                if 0 <= i < fw and 0 <= j < fh:
                    self.px[fx + i, fy + j] = color

    def dot(self, face, lx, ly, color):
        self.put(face, lx, ly, 1, 1, color)

    def clear(self, face, lx, ly, lw, lh):
        self.put(face, lx, ly, lw, lh, (0, 0, 0, 0))

    def rows(self, parts, y0, y1, color, parts_faces=None):
        for name in parts:
            f = parts_faces[name]
            self.put(f, 0, y0, f[2], y1 - y0 + 1, color)

    def save(self, name):
        self.img.save(os.path.join(TEX_ARMOR, name + '.png'))


def fill_faces(sh, box, names, y0, y1, color):
    for n in names:
        f = box[n]
        sh.put(f, 0, y0, f[2], y1 - y0 + 1, color)


# ------------------------------------------------------------------ layer 1: helmets

def helmet_sheet(sh, set_name, p):
    h = HEAD
    if set_name == 'fire_army_light':
        # canon: cone helmet with leather neck guard
        sh.put(h['top'], 0, 0, 8, 8, p['base'])
        sh.put(h['top'], 0, 0, 8, 8, p['base'])
        for (x, y, w, hh) in ((0, 0, 8, 1), (0, 7, 8, 1), (0, 0, 1, 8), (7, 0, 1, 8)):
            sh.put(h['top'], x, y, w, hh, p['trim'])
        sh.put(h['top'], 3, 3, 2, 2, p['accent'])           # cone apex
        for n in ('left', 'right'):
            sh.put(h[n], 0, 0, 8, 2, p['trim'])             # brim
            sh.put(h[n], 0, 2, 8, 4, p['base'])
            sh.put(h[n], 0, 6, 8, 1, p['dark'])
        sh.put(h['front'], 0, 0, 8, 2, p['trim'])
        sh.put(h['front'], 0, 2, 8, 1, p['dark'])           # open face below the brim
        sh.put(h['back'], 0, 0, 8, 2, p['trim'])
        sh.put(h['back'], 0, 2, 8, 6, p['base'])            # leather neck guard
        sh.put(h['back'], 0, 7, 8, 1, p['dark'])
        sh.put(h['back'], 3, 2, 2, 5, p['dark'])
    elif set_name == 'fire_army_heavy':
        # canon: neck guard, flame crest, abstract skull faceplate
        sh.put(h['top'], 0, 0, 8, 8, p['base'])
        sh.put(h['top'], 3, 0, 2, 8, p['flame'])            # flame crest, front to back
        sh.put(h['top'], 2, 0, 1, 8, p['accent'])
        sh.put(h['top'], 5, 0, 1, 8, p['accent'])
        for n in ('left', 'right'):
            sh.put(h[n], 0, 0, 8, 1, p['trim'])
            sh.put(h[n], 0, 1, 8, 6, p['base'])
            sh.dot(h[n], 3, 3, p['accent'])                 # rivet
            sh.put(h[n], 0, 7, 8, 1, p['dark'])
        f = h['front']
        sh.put(f, 0, 0, 8, 1, p['trim'])
        sh.put(f, 0, 1, 8, 1, p['dark'])
        sh.put(f, 0, 2, 8, 6, p['bone'])                    # faceplate
        sh.put(f, 1, 3, 2, 2, p['trim'])                    # eye sockets
        sh.put(f, 5, 3, 2, 2, p['trim'])
        sh.put(f, 3, 5, 2, 2, p['dark'])                    # nose cavity
        for x in (1, 3, 5):                                 # teeth
            sh.dot(f, x, 7, p['trim'])
        sh.put(h['back'], 0, 0, 8, 8, p['dark'])            # neck guard
        sh.put(h['back'], 0, 6, 8, 2, p['trim'])
        sh.put(h['back'], 3, 0, 2, 6, p['flame'])           # crest tail
    elif set_name == 'imperial_firebender':
        # canon: three-point helmet - three top spikes, three eye holes, shard-shaped mouth holes
        sh.put(h['top'], 0, 0, 8, 8, p['base'])
        for x, w in ((1, 1), (3, 2), (6, 1)):               # three spike roots seen from above
            sh.put(h['top'], x, 0, w, 8, p['accent'])
        for n in ('left', 'right'):
            sh.put(h[n], 0, 0, 8, 1, p['accent'])
            sh.put(h[n], 0, 1, 8, 6, p['base'])
            sh.put(h[n], 0, 7, 8, 1, p['trim'])
        f = h['front']
        sh.put(f, 0, 0, 8, 1, p['accent'])
        sh.put(f, 0, 1, 8, 7, p['base'])
        sh.put(f, 0, 1, 8, 1, p['trim'])
        sh.clear(f, 1, 4, 2, 1)                             # eye hole 1
        sh.clear(f, 5, 4, 2, 1)                             # eye hole 2
        sh.clear(f, 3, 2, 2, 1)                             # eye hole 3 (brow)
        sh.dot(f, 2, 6, p['trim'])                          # shard mouth holes (transparent)
        sh.clear(f, 2, 6, 1, 2)
        sh.clear(f, 3, 7, 1, 1)
        sh.clear(f, 5, 6, 1, 2)
        sh.clear(f, 4, 7, 1, 1)
        sh.put(h['back'], 0, 0, 8, 7, p['base'])
        sh.put(h['back'], 0, 7, 8, 1, p['trim'])
        # three spikes standing proud on the hat shell
        for pos in (5, 11, 17):
            hat_prong(sh, pos, 3, p['accent'], p['trim'], band_y=3)
        hat_band(sh, 3, p['trim'])
    elif set_name == 'yuyan_archer':
        # canon: headband with a small triangle (alchemical fire symbol)
        for n in SIDES:
            sh.put(h[n], 0, 1, 8, 2, p['band'])
        sh.put(h['front'], 3, 0, 2, 1, p['accent'])         # small triangle, point up
        sh.put(h['front'], 2, 1, 4, 2, p['accent'])
        sh.put(h['front'], 3, 1, 2, 1, p['band'])
        sh.put(h['left'], 0, 3, 8, 1, p['trim'])            # band shadow
        sh.put(h['right'], 0, 3, 8, 1, p['trim'])
        sh.put(h['back'], 0, 3, 8, 1, p['trim'])
        sh.put(h['back'], 3, 3, 2, 4, p['band'])            # knot tails
    elif set_name == 'fire_sage':
        # canon: tall ceremonial headpiece (painted as a cap on the hat shell; sculpt is follow-up)
        sh.put(h['top'], 0, 0, 8, 8, p['dark'])
        for n in SIDES:
            sh.put(h[n], 0, 0, 8, 3, p['base'])
            sh.put(h[n], 0, 3, 8, 1, p['trim'])
        t = HAT['top']
        sh.put(t, 0, 0, 8, 8, p['base'])
        sh.put(t, 1, 1, 6, 6, p['dark'])
        sh.put(t, 3, 3, 2, 2, p['accent'])
        for n in SIDES:
            f = HAT[n]
            sh.put(f, 0, 0, 8, 3, p['base'])
            sh.put(f, 0, 3, 8, 1, p['trim'])
        sh.put(HAT['front'], 3, 1, 2, 2, p['accent'])


# --- hat-shell decals. The hat box is 0.5 px bigger than the head, so these stand proud.
# The left/front/right hat faces are one continuous 24 px strip (wrap x 0..23, centre 11.5).

def wrap_to_face(wx):
    """wrap x (0..23 across left,front,right) -> (face, local x)."""
    return (('left', 'front', 'right')[wx // 8], wx % 8)


def hat_band(sh, y, color):
    for n in SIDES:
        sh.put(HAT[n], 0, y, 8, 1, color)


def hat_prong(sh, wx, height, color, edge, band_y=3):
    """A 2 px wide prong centred on wrap x `wx`/`wx+1`, rising from the band row."""
    for dx in (0, 1):
        n, lx = wrap_to_face(wx + dx - 1)
        top = band_y - height + 1
        sh.put(HAT[n], lx, top, 1, height, color)
        sh.put(HAT[n], lx, band_y, 1, 1, edge)


def regalia_sheet(sh, name):
    gold, dark = GOLD, GOLD_DARK
    # a gold band around the brow, on the head faces and the hat shell
    for n in SIDES:
        sh.put(HEAD[n], 0, 2, 8, 1, dark)
        sh.put(HEAD[n], 0, 3, 8, 1, gold)
        sh.put(HAT[n], 0, 3, 8, 1, gold)
    t = HAT['top']
    if name == 'fire_lord_headpiece':
        # canon: five-pronged golden flame crown worn THROUGH the top-knot: gold ring, knot hole
        sh.put(t, 2, 2, 4, 4, gold)
        sh.put(t, 3, 3, 2, 2, VELVET)
        # five 2 px prongs, period 4 across the wrap strip: [3,4] [7,8] [11,12] [15,16] [19,20]
        for wx, hgt in ((4, 2), (8, 3), (12, 3), (16, 3), (20, 2)):
            hat_prong(sh, wx, hgt, gold, dark, band_y=3)
    else:
        # canon: two prongs; the headpiece ENCIRCLES the top-knot: open gold ring
        sh.put(t, 1, 1, 6, 6, gold)
        sh.put(t, 2, 2, 4, 4, (0, 0, 0, 0))
        for wx, hgt in ((9, 3), (15, 3)):
            hat_prong(sh, wx, hgt, gold, dark, band_y=3)


# ------------------------------------------------------------------ layer 1: chestplates

def chest_sheet(sh, set_name, p):
    b, a = BODY, ARM
    if set_name == 'fire_army_light':
        # canon: sleeveless leather robe, shoulder pads with armored collar
        for n in SIDES:
            sh.put(b[n], 0, 0, b[n][2], 9, p['base'])
            sh.put(b[n], 0, 0, b[n][2], 1, p['trim'])        # collar
        f = b['front']
        for i in range(6):                                  # crossover robe seam
            sh.dot(f, 1 + i, 1 + i, p['trim'])
        sh.put(f, 0, 6, 8, 1, p['dark'])                    # belt
        sh.put(f, 3, 6, 2, 1, p['accent'])
        sh.put(b['back'], 0, 6, 8, 1, p['dark'])
        for n in SIDES:                                     # shoulder pads only: sleeveless
            sh.put(a[n], 0, 0, a[n][2], 2, p['dark'])
            sh.put(a[n], 0, 2, a[n][2], 1, p['trim'])
        sh.put(a['top'], 0, 0, 4, 4, p['dark'])
        sh.dot(a['top'], 1, 1, p['accent'])
    elif set_name == 'fire_army_heavy':
        # canon: cuirass, tassets, combined shoulder pads and armored collar, flame crest
        for n in SIDES:
            sh.put(b[n], 0, 0, b[n][2], 9, p['base'])
            sh.put(b[n], 0, 0, b[n][2], 1, p['dark'])        # armored collar
        f = b['front']
        sh.put(f, 1, 1, 6, 5, p['steel'])                   # cuirass plate
        sh.put(f, 1, 1, 6, 1, p['trim'])
        sh.put(f, 1, 5, 6, 1, p['trim'])
        sh.put(f, 3, 2, 2, 3, p['flame'])                   # flame crest emblem
        sh.dot(f, 3, 2, p['accent'])
        sh.dot(f, 4, 2, p['accent'])
        sh.put(f, 0, 6, 8, 1, p['trim'])                    # tasset belt
        for x in (0, 2, 4, 6):                              # tassets
            sh.put(f, x, 7, 1, 2, p['steel'])
            sh.put(f, x + 1, 7, 1, 2, p['dark'])
        sh.put(b['back'], 1, 1, 6, 5, p['dark'])
        sh.put(b['back'], 0, 6, 8, 1, p['trim'])
        for n in SIDES:                                     # combined shoulder pads
            sh.put(a[n], 0, 0, a[n][2], 3, p['steel'])
            sh.put(a[n], 0, 3, a[n][2], 1, p['trim'])
            sh.put(a[n], 0, 4, a[n][2], 2, p['base'])
        sh.put(a['top'], 0, 0, 4, 4, p['steel'])
        sh.dot(a['top'], 1, 1, p['accent'])
        sh.dot(a['top'], 2, 2, p['accent'])
    elif set_name == 'imperial_firebender':
        # canon: almost entirely red; mantle = round cloth over shoulders and upper chest
        for n in SIDES:
            sh.put(b[n], 0, 0, b[n][2], 9, p['base'])
            sh.put(b[n], 0, 0, b[n][2], 3, p['dark'])        # mantle
            sh.put(b[n], 0, 3, b[n][2], 1, p['accent'])      # mantle gold edge
        f = b['front']
        sh.put(f, 3, 4, 2, 5, p['accent'])                  # gold front stripe
        sh.put(f, 2, 4, 1, 5, p['trim'])
        sh.put(f, 5, 4, 1, 5, p['trim'])
        for x in (2, 4, 6):                                 # three-point flame crest on the mantle
            sh.dot(f, x - 1 if x > 2 else x, 1, p['accent'])
        sh.put(f, 3, 1, 2, 1, p['accent'])
        sh.put(b['back'], 3, 4, 2, 5, p['accent'])
        for n in SIDES:
            sh.put(a[n], 0, 0, a[n][2], 3, p['dark'])
            sh.put(a[n], 0, 3, a[n][2], 1, p['accent'])
            sh.put(a[n], 0, 4, a[n][2], 1, p['base'])
            sh.put(a[n], 0, 5, a[n][2], 1, p['trim'])
        sh.put(a['top'], 0, 0, 4, 4, p['dark'])
    elif set_name == 'yuyan_archer':
        # canon: short jacket (ends above the hip), sleeved
        for n in SIDES:
            sh.put(b[n], 0, 0, b[n][2], 7, p['base'])
            sh.put(b[n], 0, 0, b[n][2], 1, p['band'])        # collar
            sh.put(b[n], 0, 6, b[n][2], 1, p['trim'])        # hem
        f = b['front']
        sh.put(f, 3, 1, 1, 5, p['trim'])                    # front closure
        for y in (2, 4):
            sh.dot(f, 4, y, p['accent'])                    # buttons
        for n in SIDES:
            sh.put(a[n], 0, 0, a[n][2], 6, p['base'])
            sh.put(a[n], 0, 4, a[n][2], 1, p['trim'])
            sh.put(a[n], 0, 5, a[n][2], 1, p['band'])        # cuff
        sh.put(a['top'], 0, 0, 4, 4, p['base'])
    elif set_name == 'fire_sage':
        # canon: red robes (white at funerals - not provided), ceremonial
        for n in SIDES:
            sh.put(b[n], 0, 0, b[n][2], 9, p['base'])
        f = b['front']
        sh.put(f, 1, 0, 6, 1, p['trim'])                    # collar
        sh.put(f, 2, 1, 4, 1, p['trim'])
        sh.put(f, 3, 2, 2, 7, p['trim'])                    # white front panel
        sh.put(f, 0, 6, 8, 1, p['accent'])                  # sash
        sh.put(b['back'], 1, 0, 6, 1, p['trim'])
        sh.put(b['back'], 3, 1, 2, 8, p['trim'])
        sh.put(b['back'], 0, 6, 8, 1, p['accent'])
        for n in SIDES:                                     # wide sleeves
            sh.put(a[n], 0, 0, a[n][2], 6, p['base'])
            sh.put(a[n], 0, 4, a[n][2], 2, p['trim'])
        sh.put(a['top'], 0, 0, 4, 4, p['base'])
        sh.dot(a['top'], 1, 1, p['accent'])


# ------------------------------------------------------------------ layer 1: boots

def boots_sheet(sh, set_name, p):
    lg = LEG
    # layer 1 leg: sole (bottom face) + side rows 6..11 only (abs rows 26..31)
    cuff = {'fire_army_light': 'trim', 'fire_army_heavy': 'steel', 'imperial_firebender': 'accent',
            'yuyan_archer': 'band', 'fire_sage': 'trim'}[set_name]
    cuff = p[cuff]
    sole = p['accent'] if set_name == 'fire_sage' else p['trim']
    for n in SIDES:
        f = lg[n]
        sh.put(f, 0, 6, f[2], 6, p['base'])
        sh.put(f, 0, 6, f[2], 1, cuff)
        sh.put(f, 0, 11, f[2], 1, p['dark'])
    sh.put(lg['bottom'], 0, 0, 4, 4, sole)
    if set_name == 'fire_army_heavy':
        sh.put(lg['front'], 0, 9, 4, 2, p['steel'])           # toe plate
    elif set_name == 'imperial_firebender':
        sh.put(lg['front'], 0, 10, 4, 1, p['trim'])
    elif set_name == 'yuyan_archer':
        sh.put(lg['front'], 0, 7, 4, 1, p['trim'])
    elif set_name == 'fire_army_light':
        sh.put(lg['front'], 0, 9, 4, 1, p['dark'])


# ------------------------------------------------------------------ layer 2: leggings

def leggings_sheet(sh, set_name, p):
    lg, b = LEG, BODY
    # leg side rows 0..8 (abs 20..28), top face; body waist rows 7..11 (abs 27..31)
    for n in SIDES:
        sh.put(lg[n], 0, 0, lg[n][2], 9, p['base'])
    sh.put(lg['top'], 0, 0, 4, 4, p['dark'])
    for n in SIDES:
        sh.put(b[n], 0, 7, b[n][2], 5, p['base'])
    if set_name == 'fire_army_light':
        for n in SIDES:
            sh.put(lg[n], 0, 7, lg[n][2], 2, p['trim'])      # hem
            sh.put(b[n], 0, 7, b[n][2], 1, p['dark'])        # belt
        sh.put(b['front'], 3, 7, 2, 1, p['accent'])
        sh.put(lg['front'], 1, 2, 1, 4, p['light'])
    elif set_name == 'fire_army_heavy':
        for n in SIDES:
            sh.put(lg[n], 0, 0, lg[n][2], 4, p['steel'])      # cuisses
            sh.put(lg[n], 0, 4, lg[n][2], 1, p['trim'])
            sh.put(lg[n], 0, 8, lg[n][2], 1, p['trim'])
            sh.put(b[n], 0, 7, b[n][2], 2, p['trim'])         # belt
            for x in range(0, b[n][2], 2):                   # hanging tassets
                sh.put(b[n], x, 9, 1, 3, p['steel'])
                sh.put(b[n], x + 1, 9, 1, 3, p['dark'])
        sh.put(b['front'], 3, 7, 2, 2, p['accent'])
    elif set_name == 'imperial_firebender':
        for n in SIDES:
            sh.put(lg[n], 0, 7, lg[n][2], 1, p['accent'])
            sh.put(lg[n], 0, 8, lg[n][2], 1, p['trim'])
            sh.put(b[n], 0, 7, b[n][2], 1, p['trim'])
            sh.put(b[n], 0, 8, b[n][2], 1, p['accent'])
            sh.put(b[n], 0, 11, b[n][2], 1, p['accent'])
        sh.put(lg['front'], 1, 0, 2, 7, p['dark'])
    elif set_name == 'yuyan_archer':
        # poofy trousers: lighter gathered folds, tight band cuffs
        for n in SIDES:
            f = lg[n]
            for x in range(1, f[2], 2):
                sh.put(f, x, 0, 1, 7, p['light'])
            sh.put(f, 0, 7, f[2], 1, p['trim'])
            sh.put(f, 0, 8, f[2], 1, p['band'])
            sh.put(b[n], 0, 7, b[n][2], 2, p['band'])         # sash
        sh.put(b['front'], 3, 7, 2, 2, p['accent'])
    elif set_name == 'fire_sage':
        for n in SIDES:
            sh.put(lg[n], 0, 7, lg[n][2], 2, p['trim'])       # white hem
            sh.put(b[n], 0, 7, b[n][2], 1, p['accent'])       # sash
        sh.put(b['front'], 3, 8, 2, 4, p['trim'])
        sh.put(b['back'], 3, 8, 2, 4, p['trim'])


# ------------------------------------------------------------------ 16x16 item icons

def shade_mask(mask, base, light, dark):
    """mask: set of (x, y). Outline = pixels with a 4-neighbour outside; interior base with a
    light top-left edge and dark bottom-right edge. Returns a 16x16 RGBA image."""
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = img.load()
    for (x, y) in mask:
        edge = any((x + dx, y + dy) not in mask for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        if edge:
            px[x, y] = OUTLINE
        elif (x - 1, y) not in mask or (x, y - 1) not in mask or (x - 2, y) not in mask or (x, y - 2) not in mask:
            px[x, y] = light
        elif (x + 1, y + 1) not in mask or (x, y + 2) not in mask:
            px[x, y] = dark
        else:
            px[x, y] = base
    return img


def rects(*rs):
    out = set()
    for (x0, y0, x1, y1) in rs:
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                out.add((x, y))
    return out


def cut(mask, *rs):
    return mask - rects(*rs)


def px(img, pts, color):
    p = img.load()
    for (x, y) in pts:
        if 0 <= x < 16 and 0 <= y < 16:
            p[x, y] = color


def box(img, x0, y0, x1, y1, color):
    px(img, [(x, y) for y in range(y0, y1 + 1) for x in range(x0, x1 + 1)], color)


DOME = rects((6, 2, 9, 2), (5, 3, 10, 3), (4, 4, 11, 4), (3, 5, 12, 9))


def icon_helmet(set_name, p):
    if set_name == 'fire_army_light':       # cone helmet + leather neck guard
        m = rects((7, 1, 8, 1), (6, 2, 9, 3), (5, 4, 10, 5), (4, 6, 11, 7), (3, 8, 12, 9),
                  (3, 10, 4, 12), (11, 10, 12, 12), (5, 10, 10, 10))
        img = shade_mask(m, p['base'], p['light'], p['dark'])
        box(img, 4, 9, 11, 9, p['trim'])
        px(img, [(7, 4), (8, 4)], p['accent'])
        box(img, 4, 11, 4, 12, p['dark'])
        box(img, 11, 11, 11, 12, p['dark'])
    elif set_name == 'fire_army_heavy':     # dome + flame crest + skull faceplate
        m = DOME | rects((3, 10, 12, 12), (5, 13, 10, 13)) | rects((7, 0, 8, 1))
        img = shade_mask(m, p['base'], p['light'], p['dark'])
        box(img, 7, 0, 8, 1, p['flame'])
        px(img, [(7, 2), (8, 2)], p['flame'])
        box(img, 4, 9, 11, 9, p['trim'])
        box(img, 4, 10, 11, 12, p['bone'])
        box(img, 5, 13, 10, 13, p['bone'])
        box(img, 5, 10, 6, 11, p['trim'])
        box(img, 9, 10, 10, 11, p['trim'])
        px(img, [(7, 12), (8, 12)], p['dark'])
        px(img, [(6, 13), (8, 13), (10, 13)], p['trim'])
    elif set_name == 'imperial_firebender':     # three spikes, three eye holes
        m = DOME | rects((3, 10, 12, 12), (4, 13, 11, 13)) | rects((4, 1, 4, 3), (7, 0, 8, 3), (11, 1, 11, 3))
        img = shade_mask(m, p['base'], p['light'], p['dark'])
        px(img, [(4, 1), (4, 2), (7, 0), (8, 0), (7, 1), (8, 1), (11, 1), (11, 2)], p['accent'])
        box(img, 4, 9, 11, 9, p['trim'])
        px(img, [(5, 11), (6, 11), (9, 11), (10, 11), (7, 10), (8, 10)], p['trim'])
        px(img, [(6, 13), (7, 12), (9, 13), (8, 12)], p['trim'])
    elif set_name == 'yuyan_archer':        # headband with a small triangle
        m = rects((3, 6, 12, 9), (12, 9, 14, 11), (3, 10, 4, 10))
        img = shade_mask(m, p['band'], rgb(212, 72, 52), rgb(130, 30, 22))
        px(img, [(7, 7), (8, 7), (6, 8), (7, 8), (8, 8), (9, 8)], p['accent'])
        px(img, [(7, 8), (8, 8)], p['band'])
        px(img, [(13, 10), (13, 11)], p['trim'])
    elif set_name == 'fire_sage':           # tall ceremonial headpiece
        m = rects((6, 0, 9, 0), (5, 1, 10, 3), (4, 4, 11, 9), (3, 10, 12, 11))
        img = shade_mask(m, p['base'], p['light'], p['dark'])
        box(img, 4, 8, 11, 9, p['trim'])
        box(img, 4, 10, 11, 11, p['trim'])
        px(img, [(7, 3), (8, 3), (7, 4), (8, 4), (7, 5), (8, 5)], p['accent'])
        box(img, 5, 10, 10, 10, p['accent'])
    return img


def icon_chest(set_name, p):
    torso = rects((3, 2, 12, 14))
    torso = cut(torso, (6, 2, 9, 3))
    arms = rects((0, 3, 2, 10), (13, 3, 15, 10))
    shoulders = rects((0, 2, 4, 4), (11, 2, 15, 4))
    if set_name == 'fire_army_light':       # sleeveless: shoulder pads only
        m = torso | rects((1, 2, 4, 4), (11, 2, 14, 4))
    elif set_name == 'yuyan_archer':        # short jacket
        m = (cut(rects((3, 2, 12, 11)), (6, 2, 9, 3))) | arms
    else:
        m = torso | arms | shoulders
    img = shade_mask(m, p['base'], p['light'], p['dark'])
    if set_name == 'fire_army_light':
        px(img, [(5, 4), (6, 5), (7, 6), (8, 7), (9, 8)], p['trim'])
        box(img, 4, 10, 11, 10, p['dark'])
        px(img, [(7, 10), (8, 10)], p['accent'])
        box(img, 1, 3, 4, 3, p['trim'])
        box(img, 11, 3, 14, 3, p['trim'])
    elif set_name == 'fire_army_heavy':
        box(img, 4, 5, 11, 9, p['steel'])
        box(img, 4, 5, 11, 5, p['trim'])
        px(img, [(7, 6), (8, 6), (7, 7), (8, 7), (7, 8), (8, 8)], p['flame'])
        px(img, [(7, 6), (8, 6)], p['accent'])
        box(img, 4, 11, 11, 11, p['trim'])
        for x in (4, 6, 8, 10):
            box(img, x, 12, x, 13, p['steel'])
        box(img, 0, 2, 4, 4, p['steel'])
        box(img, 11, 2, 15, 4, p['steel'])
        box(img, 0, 4, 4, 4, p['trim'])
        box(img, 11, 4, 15, 4, p['trim'])
    elif set_name == 'imperial_firebender':
        box(img, 0, 2, 4, 5, p['dark'])
        box(img, 11, 2, 15, 5, p['dark'])
        box(img, 3, 5, 12, 5, p['accent'])
        box(img, 7, 6, 8, 14, p['accent'])
        px(img, [(6, 6), (9, 6)], p['trim'])
        box(img, 0, 5, 2, 5, p['accent'])
        box(img, 13, 5, 15, 5, p['accent'])
        box(img, 0, 10, 2, 10, p['trim'])
        box(img, 13, 10, 15, 10, p['trim'])
    elif set_name == 'yuyan_archer':
        box(img, 7, 4, 7, 11, p['trim'])
        px(img, [(8, 6), (8, 9)], p['accent'])
        box(img, 3, 11, 12, 11, p['trim'])
        box(img, 5, 2, 10, 2, p['band'])
        box(img, 0, 9, 2, 10, p['band'])
        box(img, 13, 9, 15, 10, p['band'])
    elif set_name == 'fire_sage':
        box(img, 7, 4, 8, 14, p['trim'])
        box(img, 5, 2, 10, 3, p['trim'])
        px(img, [(6, 2), (6, 3), (9, 2), (9, 3)], p['trim'])
        box(img, 3, 10, 12, 10, p['accent'])
        box(img, 0, 9, 2, 10, p['trim'])
        box(img, 13, 9, 15, 10, p['trim'])
    return img


def icon_leggings(set_name, p):
    m = rects((3, 1, 12, 5), (3, 6, 7, 14), (8, 6, 12, 14))
    m = cut(m, (7, 8, 8, 14))
    img = shade_mask(m, p['base'], p['light'], p['dark'])
    box(img, 4, 2, 11, 2, p['dark'] if set_name != 'fire_army_heavy' else p['trim'])
    if set_name == 'fire_army_light':
        box(img, 4, 13, 6, 13, p['trim'])
        box(img, 9, 13, 11, 13, p['trim'])
        px(img, [(7, 2), (8, 2)], p['accent'])
    elif set_name == 'fire_army_heavy':
        box(img, 4, 6, 6, 8, p['steel'])
        box(img, 9, 6, 11, 8, p['steel'])
        box(img, 4, 9, 6, 9, p['trim'])
        box(img, 9, 9, 11, 9, p['trim'])
        for x in (4, 6, 9, 11):
            px(img, [(x, 4)], p['steel'])
        px(img, [(7, 2), (8, 2)], p['accent'])
    elif set_name == 'imperial_firebender':
        box(img, 4, 3, 11, 3, p['accent'])
        box(img, 4, 13, 6, 13, p['accent'])
        box(img, 9, 13, 11, 13, p['accent'])
        box(img, 4, 14, 6, 14, p['trim'])
        box(img, 9, 14, 11, 14, p['trim'])
    elif set_name == 'yuyan_archer':
        box(img, 4, 2, 11, 3, p['band'])
        for y in (6, 8, 10):
            px(img, [(5, y), (10, y)], p['light'])
        box(img, 4, 12, 6, 12, p['trim'])
        box(img, 9, 12, 11, 12, p['trim'])
        box(img, 4, 13, 6, 13, p['band'])
        box(img, 9, 13, 11, 13, p['band'])
        px(img, [(7, 2), (8, 2)], p['accent'])
    elif set_name == 'fire_sage':
        box(img, 4, 2, 11, 2, p['accent'])
        box(img, 4, 12, 6, 14, p['trim'])
        box(img, 9, 12, 11, 14, p['trim'])
        box(img, 7, 3, 8, 7, p['trim'])
    return img


def icon_boots(set_name, p):
    # two separate boots with a gap between the feet
    m = rects((2, 5, 5, 10), (1, 10, 6, 12), (10, 5, 13, 10), (9, 10, 14, 12))
    img = shade_mask(m, p['base'], p['light'], p['dark'])
    cuff = p[{'fire_army_light': 'trim', 'fire_army_heavy': 'steel', 'imperial_firebender': 'accent',
              'yuyan_archer': 'band', 'fire_sage': 'trim'}[set_name]]
    box(img, 3, 5, 4, 5, cuff)
    box(img, 11, 5, 12, 5, cuff)
    if set_name == 'fire_army_heavy':
        box(img, 2, 11, 5, 11, p['steel'])
        box(img, 10, 11, 13, 11, p['steel'])
    elif set_name == 'imperial_firebender':
        box(img, 2, 11, 5, 11, p['trim'])
        box(img, 10, 11, 13, 11, p['trim'])
        px(img, [(3, 8), (12, 8)], p['accent'])
    elif set_name == 'yuyan_archer':
        box(img, 3, 6, 4, 6, p['trim'])
        box(img, 11, 6, 12, 6, p['trim'])
    elif set_name == 'fire_sage':
        box(img, 2, 11, 5, 11, p['accent'])
        box(img, 10, 11, 13, 11, p['accent'])
    else:
        box(img, 2, 11, 5, 11, p['dark'])
        box(img, 10, 11, 13, 11, p['dark'])
    return img


def icon_regalia(name):
    five = name == 'fire_lord_headpiece'
    band = rects((3, 9, 11, 12))
    if five:   # canon: five prongs, tallest in the middle
        prongs = set()
        for x, top in ((3, 6), (5, 4), (7, 2), (9, 4), (11, 6)):
            prongs |= rects((x, top, x, 8))
    else:      # canon: two prongs
        prongs = rects((4, 4, 5, 8)) | rects((9, 4, 10, 8))
    img = shade_mask(band | prongs, GOLD, rgb(255, 232, 130), GOLD_DARK)
    # prongs are thin: paint them solid gold (the auto outline would eat every pixel)
    px(img, [(x, y) for (x, y) in prongs if y < 9], GOLD)
    px(img, [(x, y) for (x, y) in prongs if y < 9 and y % 2 == 0 and five], rgb(255, 232, 130))
    box(img, 4, 11, 10, 11, GOLD_DARK)
    px(img, [(7, 10)], rgb(200, 40, 30) if five else VELVET)
    return img


# ------------------------------------------------------------------ models + driver

def write_model(name):
    with open(os.path.join(MODELS, name + '.json'), 'w', encoding='utf-8') as fh:
        json.dump({'parent': 'minecraft:item/generated',
                   'textures': {'layer0': 'avatarbending:item/' + name}}, fh, indent=2)
        fh.write('\n')


def main():
    for d in (TEX_ITEM, TEX_ARMOR, MODELS):
        os.makedirs(d, exist_ok=True)

    for set_name, p in PAL.items():
        l1, l2 = Sheet(), Sheet()
        helmet_sheet(l1, set_name, p)
        chest_sheet(l1, set_name, p)
        boots_sheet(l1, set_name, p)
        leggings_sheet(l2, set_name, p)
        l1.save(set_name + '_layer_1')
        l2.save(set_name + '_layer_2')
        icons = {'helmet': icon_helmet, 'chestplate': icon_chest,
                 'leggings': icon_leggings, 'boots': icon_boots}
        for piece in PIECES:
            item = f'{set_name}_{piece}'
            icons[piece](set_name, p).save(os.path.join(TEX_ITEM, item + '.png'))
            write_model(item)

    for name in ('fire_lord_headpiece', 'crown_prince_headpiece'):
        sh = Sheet()
        regalia_sheet(sh, name)
        sh.save(name + '_layer_1')
        icon_regalia(name).save(os.path.join(TEX_ITEM, name + '.png'))
        write_model(name)

    print('wrote textures and models for', len(PAL) * len(PIECES) + 2, 'armor pieces')


if __name__ == '__main__':
    main()
