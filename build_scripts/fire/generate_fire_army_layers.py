"""Worn-armour layer sheets (64x32) for the Fire Army light set and the Yuyan Archer set.

    python build_scripts/fire/generate_fire_army_layers.py

Writes src/main/resources/assets/avatarbending/textures/models/armor/{fire_army_light,yuyan_archer}_layer_{1,2}.png.
layer_1 = chest, sleeves, boots (the head area is kept from the existing sheet: the helmets are sculpted
models, see generate_fire_headgear.py); layer_2 = waist and leg pieces. Plates, shadows and trims are
painted per face, so the armour is shaded rather than flat.
"""
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
DIR = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending', 'textures', 'models', 'armor')


def c(r, g, b):
    return (r, g, b, 255)


def sh(col, d):
    return tuple(max(0, min(255, v + d)) for v in col[:3]) + (255,)


CLEAR = (0, 0, 0, 0)
CRIM = c(128, 24, 28)
CRIM_HI = c(168, 44, 40)
CRIM_SH = c(78, 12, 18)
CLOTH = c(26, 20, 20)
CLOTH_HI = c(48, 38, 36)
BRONZE = c(196, 146, 54)
BRONZE_SH = c(122, 84, 30)
LEATHER = c(58, 38, 28)
MAROON = c(108, 26, 32)
STRAP = c(30, 22, 20)
TAN = c(150, 104, 56)

# face rectangles (x, y, w, h) in the 64x32 humanoid layout
BODY = {'front': (20, 20, 8, 12), 'back': (32, 20, 8, 12), 'right': (16, 20, 4, 12), 'left': (28, 20, 4, 12),
        'top': (20, 16, 8, 4), 'bottom': (28, 16, 8, 4)}
ARM = {'front': (44, 20, 4, 12), 'back': (52, 20, 4, 12), 'right': (40, 20, 4, 12), 'left': (48, 20, 4, 12),
       'top': (44, 16, 4, 4), 'bottom': (48, 16, 4, 4)}
LEG = {'front': (4, 20, 4, 12), 'back': (12, 20, 4, 12), 'right': (0, 20, 4, 12), 'left': (8, 20, 4, 12),
       'top': (4, 16, 4, 4), 'bottom': (8, 16, 4, 4)}


def put(img, x, y, col):
    img.putpixel((x, y), col)


def fill(img, x, y, w, h, col):
    for yy in range(y, y + h):
        for xx in range(x, x + w):
            put(img, xx, yy, col)


def jitter(x, y):
    return ((x * 7 + y * 11 + x * y) % 5 - 2)


def plate(img, x, y, w, h, base):
    """A bevelled plate: lit top and left edge, shadowed bottom and right edge, a little grain."""
    for j in range(h):
        for i in range(w):
            col = sh(base, jitter(x + i, y + j))
            if j == 0:
                col = sh(base, 34)
            elif j == h - 1:
                col = sh(base, -40)
            elif i == 0:
                col = sh(base, 16)
            elif i == w - 1:
                col = sh(base, -24)
            put(img, x + i, y + j, col)


# ---------------------------------------------------------------- Fire Army light
def light_body_face(img, face, rect):
    x, y, w, h = rect
    if face == 'bottom':
        return
    if face == 'top':
        plate(img, x, y, w, h, CRIM)
        return
    fill(img, x, y, w, h, CLOTH)
    for j in range(h):                                   # black under-cloth, faint weave
        for i in range(w):
            if (i + j) % 2 == 0 and jitter(i, j) > 1:
                put(img, x + i, y + j, CLOTH_HI)
    for seg in (0, 4, 8):                                # three plate bands, black gap rows between
        plate(img, x, y + seg, w, 3, CRIM)
        if w >= 4:
            put(img, x + 1, y + seg + 1, CRIM_SH)        # rivets, dark so they do not read as stripes
            put(img, x + w - 2, y + seg + 1, CRIM_SH)
        fill(img, x, y + seg + 2, w, 1, CRIM_SH)         # dark-crimson shadow row under each band
        fill(img, x, y + seg + 3, w, 1, c(8, 6, 6))      # black gap between bands
    fill(img, x, y + 11, w, 1, BRONZE_SH)                # bronze hem line
    if face == 'front':
        for j in range(0, 11):
            put(img, x + 3, y + j, BRONZE if j % 4 != 3 else CLOTH)           # centre seam, the only gold on the chest
            put(img, x + 4, y + j, CRIM_SH if j % 4 != 3 else CLOTH)
    if face == 'back':
        for j in range(1, 11):
            put(img, x + 3, y + j, CRIM_SH)
            put(img, x + 4, y + j, CRIM_SH)


def light_arm_face(img, face, rect):
    x, y, w, h = rect
    if face == 'top':
        plate(img, x, y, w, h, CRIM)
        return
    if face == 'bottom':
        return
    plate(img, x, y, w, 3, CRIM)                         # shoulder plate (sleeveless: skin shows below)
    fill(img, x, y + 3, w, 1, CRIM_SH)
    fill(img, x, y + 4, w, 1, BRONZE)                    # gold edge
    fill(img, x, y + 5, w, 1, BRONZE_SH)


def light_boot_face(img, face, rect):
    x, y, w, h = rect
    if face == 'top':
        return
    if face == 'bottom':
        fill(img, x, y, w, h, CLOTH)
        return
    fill(img, x, y + 6, w, 1, BRONZE)                    # gold cuff line
    plate(img, x, y + 7, w, 2, CRIM)                     # red cuff plate
    for j in range(9, 12):
        for i in range(w):
            put(img, x + i, y + j, sh(LEATHER, jitter(x + i, y + j) + (10 if i == 0 else 0)))
    fill(img, x, y + 11, w, 1, c(20, 14, 12))            # sole


def light_legs_face(img, face, rect):
    x, y, w, h = rect
    if face == 'bottom':
        return
    if face == 'top':
        fill(img, x, y, w, h, CLOTH)
        return
    h = 9                                                # rows 9..11 are the ankles: the boots (layer 1) own them
    for j in range(h):
        for i in range(w):
            put(img, x + i, y + j, CLOTH_HI if ((i + j) % 2 == 0 and jitter(i, j) > 0) else CLOTH)
    plate(img, x, y, w, 3, CRIM)                         # skirt tasset: two overlapping plates
    fill(img, x, y + 3, w, 1, CLOTH)
    plate(img, x, y + 4, w, 3, sh(CRIM, -6))
    fill(img, x, y + 7, w, 1, BRONZE)                    # gold trim along the lower edge
    fill(img, x, y + 8, w, 1, BRONZE_SH)


def light_waist_face(img, face, rect):
    x, y, w, h = rect
    if face == 'bottom':
        return
    if face == 'top':
        return
    y += 7                                               # leggings paint only the lowest body rows
    fill(img, x, y, w, 2, STRAP)                         # black belt with a bronze buckle
    fill(img, x, y, w, 1, sh(STRAP, 14))
    if face == 'front':
        fill(img, x + 3, y, 2, 2, BRONZE)
        put(img, x + 3, y + 1, BRONZE_SH)
        put(img, x + 4, y + 1, BRONZE_SH)
    plate(img, x, y + 2, w, 3, CRIM)                     # top of the skirt panels
    fill(img, x, y + 4, w, 1, BRONZE_SH)


# ---------------------------------------------------------------- Yuyan Archer
def yuyan_jacket_face(img, face, rect, sleeves=False):
    x, y, w, h = rect
    jh = 10                                              # short jacket: ends above the hip
    if face == 'bottom':
        return
    if face == 'top':
        fill(img, x, y, w, h, sh(MAROON, 18))
        return
    for j in range(jh):
        for i in range(w):
            fold = -14 if (i + (j // 4)) % 3 == 0 else 0
            put(img, x + i, y + j, sh(MAROON, fold + jitter(x + i, y + j) + (8 if j < 2 else 0)))
    fill(img, x, y + jh - 1, w, 1, sh(MAROON, -34))      # darker hem
    if sleeves:
        fill(img, x, y + 7, w, 3, STRAP)                 # leather bracer over the wrist
        fill(img, x, y + 7, w, 1, BRONZE_SH)
        put(img, x + 1, y + 8, BRONZE)
        return
    fill(img, x, y + 8, w, 2, STRAP)                     # black belt
    fill(img, x, y + 8, w, 1, sh(STRAP, 16))
    if face == 'front':
        fill(img, x + 3, y + 8, 2, 2, BRONZE)            # buckle
        put(img, x + 3, y + 9, BRONZE_SH)
        put(img, x + 4, y + 9, BRONZE_SH)
        for j in range(0, 8):                            # quiver strap: diagonal, shoulder to belt
            i = j * 7 // 8
            put(img, x + i, y + j, STRAP)
            put(img, x + min(w - 1, i + 1), y + j, sh(STRAP, 30))
        fill(img, x + 2, y, 4, 1, sh(BRONZE, -20))       # collar trim
    if face == 'back':
        for j in range(0, 8):                            # the strap crosses the back the other way
            i = 7 - j * 7 // 8
            put(img, x + i, y + j, STRAP)
            put(img, x + max(0, i - 1), y + j, sh(STRAP, 30))
        fill(img, x + 5, y, 2, 1, c(214, 200, 168))      # arrow fletching over the shoulder
        fill(img, x + 5, y + 1, 2, 1, CRIM_HI)


def yuyan_boot_face(img, face, rect):
    x, y, w, h = rect
    if face == 'top':
        return
    if face == 'bottom':
        fill(img, x, y, w, h, CLOTH)
        return
    for j in range(7, 12):
        for i in range(w):
            put(img, x + i, y + j, sh(c(70, 46, 32), jitter(x + i, y + j) + (10 if i == 0 else 0) - (j - 7) * 2))
    fill(img, x, y + 7, w, 1, sh(MAROON, -10))           # maroon wrap at the top of the boot
    fill(img, x, y + 11, w, 1, c(22, 16, 14))


def yuyan_legs_face(img, face, rect):
    x, y, w, h = rect
    if face == 'bottom':
        return
    if face == 'top':
        fill(img, x, y, w, h, sh(TAN, -20))
        return
    for j in range(9):                                   # poofy trousers: fold stripes; rows 9..11 belong to the boots
        for i in range(w):
            col = sh(TAN, (-22 if (i % 2 == 1 and j % 5 != 4) else 6) + jitter(x + i, y + j) - (14 if j == 8 else 0))
            put(img, x + i, y + j, col)
    fill(img, x, y + 8, w, 1, c(150, 28, 28))            # red cord gathering the ankle


def yuyan_waist_face(img, face, rect):
    x, y, w, h = rect
    if face in ('bottom', 'top'):
        return
    y += 7                                               # lowest body rows only
    fill(img, x, y, w, 1, sh(c(150, 28, 28), 10))        # red sash edge
    fill(img, x, y + 1, w, 4, sh(TAN, -14))
    fill(img, x, y + 4, w, 1, sh(TAN, -40))
    if face == 'front':
        put(img, x + 3, y + 2, BRONZE)
        put(img, x + 4, y + 2, BRONZE)


def sheet(name, keep_head):
    img = Image.new('RGBA', (64, 32), CLEAR)
    if keep_head:
        old = Image.open(os.path.join(DIR, name + '.png')).convert('RGBA')
        img.paste(old.crop((0, 0, 32, 16)), (0, 0))
    return img


def build():
    sets = {
        'fire_army_light': ([(BODY, light_body_face), (ARM, light_arm_face), (LEG, light_boot_face)],
                            [(BODY, light_waist_face), (LEG, light_legs_face)]),
        'yuyan_archer': ([(BODY, yuyan_jacket_face), (ARM, lambda i, f, r: yuyan_jacket_face(i, f, r, True)),
                          (LEG, yuyan_boot_face)],
                         [(BODY, yuyan_waist_face), (LEG, yuyan_legs_face)]),
    }
    for name, layers in sets.items():
        for n, painters in enumerate(layers, start=1):
            img = sheet('%s_layer_%d' % (name, n), n == 1)
            for faces, fn in painters:
                for face, rect in faces.items():
                    fn(img, face, rect)
            img.save(os.path.join(DIR, '%s_layer_%d.png' % (name, n)))


if __name__ == '__main__':
    build()
    print('ok')
