"""Sculpted Earth Kingdom garments (earth spec 5): extra 3D geometry for armor pieces beyond the
vanilla boxes - hoods, goggles, shoulder shawls, robe skirts, pauldrons, flared sleeves.

Used by generate_earth_armor_textures.py, which writes every style into
``assets/avatarbending/headgear/earth_headgear.json`` (read by ``client.earth.EarthHeadgear``) and
paints one texture per (style, material).

A style: ``{'slot': 'helmet'|'chestplate'|'leggings'|'boots', 'texture': (w, h), 'boxes': [...]}``.
A box: ``(name, part, origin, size, inflate, mirror, painter)``. ``part`` is the humanoid part the
box hangs on (head, body, right_arm, left_arm, right_leg, left_leg) and the coordinates are that
part's local ones, exactly as vanilla's HumanoidModel boxes: head -4..4 x -8..0 x -4..4 (the face
looks to -z), body -4..4 x 0..12 x -2..2, right arm -3..1 x -2..10 x -2..2, left arm -1..3,
legs -2..2 x 0..12 x -2..2. ``painter(img, faces, p)`` paints the box's UV net (faces: name ->
(x, y, w, h)) with the material palette ``p``.
"""
from earth_pixels import fill_rect, hash01, hline, put, ramp, shade, vline

CLEAR = (0, 0, 0, 0)


def rgb(c):
    return tuple(c[:3])


# ------------------------------------------------------------------------------------------
# Face painters
# ------------------------------------------------------------------------------------------
def folds(img, x, y, w, h, base, salt=0, spacing=3, depth=22):
    """Soft cloth: a vertical light ramp with long fold shadows and a lit crest beside each fold."""
    ramp(img, x, y, x + w, y + h, shade(base, 16), shade(base, -10), salt=salt, grain=6)
    for i, fx in enumerate(range(x + 1 + salt % 2, x + w - 1, spacing)):
        top = y + (i * 2 + salt) % 3
        for fy in range(top, y + h):
            put(img, fx, fy, shade(base, -depth))
            if fx + 1 < x + w:
                put(img, fx + 1, fy, shade(base, 10))


def fringe(img, x, y, w, base, every=2):
    """A frayed hem: the last row alternates thread ends and gaps (alpha), the row above is dark."""
    hline(img, x, x + w, y - 1, shade(base, -30))
    for xx in range(x, x + w):
        put(img, xx, y, shade(base, -12) if (xx - x) % every == 0 else CLEAR)


def wrap_bands(img, x, y, w, h, light, mid, dark, salt=0):
    """Diagonal wrapping, 3px bands climbing one pixel every four across."""
    for yy in range(y, y + h):
        for xx in range(x, x + w):
            band = (yy * 4 + (xx - x) + salt * 4) // 4 % 3
            put(img, xx, yy, light if band == 0 else mid if band == 1 else dark)


def all_faces(fn):
    """Apply fn(img, x, y, w, h, face_name, p) to every face."""
    def painter(img, faces, p):
        for name, (x, y, w, h) in faces.items():
            fn(img, x, y, w, h, name, p)
    return painter


# ------------------------------------------------------------------------------------------
# Si Wong sandbender (earth spec 5: head wraps and goggles; tan and brown, some green)
# ------------------------------------------------------------------------------------------
def sw_face_cloth(img, faces, p):
    """The skull layer under the hood: a wrap band across the brow, the face cloth over nose and
    mouth, and nothing over the eyes (the goggles sit there)."""
    for name, (x, y, w, h) in faces.items():
        if name == 'front':
            wrap_bands(img, x, y, w, 2, p['W'], p['B'], p['w'], salt=1)
            for yy in range(y + 5, y + h):                       # the face cloth, pulled taut
                for xx in range(x, x + w):
                    put(img, xx, yy, shade(p['L'], -8 if (xx + yy) % 4 == 0 else 0))
            hline(img, x, x + w, y + 5, p['D'])
            hline(img, x, x + w, y + h - 1, shade(p['L'], -18))     # the cloth's hem under the chin
        elif name in ('right', 'left', 'back'):
            wrap_bands(img, x, y, w, h, p['W'], p['B'], p['w'], salt=2)
        elif name == 'top':
            wrap_bands(img, x, y, w, h, p['W'], p['B'], p['w'], salt=3)


def sw_hood(img, faces, p):
    """The hood: loose cloth over top, sides and back, open in front (only a rolled rim shows)."""
    for name, (x, y, w, h) in faces.items():
        if name == 'front':
            hline(img, x, x + w, y, shade(p['L'], 8))               # rolled rim over the brow
            hline(img, x, x + w, y + 1, p['D'])
            vline(img, x, y, y + h, p['L'])
            vline(img, x + w - 1, y, y + h, p['B'])
        elif name == 'bottom':
            continue
        elif name == 'top':
            ramp(img, x, y, x + w, y + h, shade(p['L'], 10), p['B'], salt=5, grain=6)
            vline(img, x + w // 2, y, y + h, shade(p['B'], -16))     # the seam over the crown
        else:
            folds(img, x, y, w, h, p['B'] if name != 'back' else shade(p['B'], -8), salt=len(name))


RUST = (150, 88, 52)          # a darker rust-brown second cloth for contrast with the tan robe


def sw_drape(img, faces, p):
    """The hood's long tail falling down the back of the neck, rust-brown, fringed."""
    for name, (x, y, w, h) in faces.items():
        if name in ('top', 'bottom'):
            fill_rect(img, x, y, x + w, y + h, rgb(shade(RUST, -30)), salt=7, grain=6)
            continue
        folds(img, x, y, w, h, RUST, salt=3, spacing=2)
        fringe(img, x, y + h - 1, w, RUST)


def sw_strap(img, faces, p):
    """The goggle strap: worn leather with a brass rivet at each temple."""
    leather, dark = (104, 70, 40), (70, 46, 26)
    for name, (x, y, w, h) in faces.items():
        if name in ('top', 'bottom'):
            fill_rect(img, x, y, x + w, y + h, dark, salt=9, grain=6)
            continue
        if name == 'front':
            for yy in range(y, y + h):                               # no strap over the lenses
                for xx in range(x, x + w):
                    put(img, xx, yy, CLEAR)
            continue
        fill_rect(img, x, y, x + w, y + h, leather, salt=9, grain=10)
        hline(img, x, x + w, y + h - 1, dark)
        if name in ('right', 'left'):
            put(img, x + w // 2, y, p['S'])


def sw_lens(img, faces, p):
    """A big round goggle: brass rim, dark smoked glass with a sky glint."""
    brass, brass_d = p['S'], rgb(shade(p['S'], -45))
    glass, glint = (34, 40, 48), (170, 210, 222)
    for name, (x, y, w, h) in faces.items():
        if name == 'front':
            fill_rect(img, x, y, x + w, y + h, glass, salt=11, grain=6)
            for xx in range(x, x + w):
                put(img, xx, y, brass)
                put(img, xx, y + h - 1, brass_d)
            for yy in range(y, y + h):
                put(img, x, yy, brass)
                put(img, x + w - 1, yy, brass_d)
            put(img, x + 1, y + 1, glint)                            # the glint, top-left
            if w > 3:
                put(img, x + 2, y + 1, rgb(shade(glint, -50)))
        else:
            fill_rect(img, x, y, x + w, y + h, brass if name == 'top' else brass_d, salt=13, grain=8)


def sw_bridge(img, faces, p):
    for name, (x, y, w, h) in faces.items():
        fill_rect(img, x, y, x + w, y + h, rgb(shade(p['S'], -20)), salt=15, grain=6)


def sw_robe_torso(img, faces, p):
    """The robe over the chest: crossed collar, long folds, a darker underlayer at the collar."""
    for name, (x, y, w, h) in faces.items():
        if name in ('top', 'bottom'):
            fill_rect(img, x, y, x + w, y + h, p['B'], salt=17, grain=6)
            continue
        folds(img, x, y, w, h, p['B'], salt=len(name) + 1)
        if name == 'front':
            for i in range(6):                                       # crossed collar, right over left
                put(img, x + i, y + i, p['T'])
                put(img, x + w - 1 - i, y + i, p['T'])
                if i < 5:
                    put(img, x + w - 1 - i, y + i + 1, p['t'])
            for i in range(1, 4):                                    # the dark underlayer in the V
                for j in range(i, w - i):
                    if y + i < y + h and x + j < x + w - i:
                        pass
            put(img, x + 3, y + 1, p['D'])
            put(img, x + 4, y + 1, p['D'])


def sw_shawl(img, faces, p):
    """A heavy shawl over both shoulders, wrapped, its front edge fringed."""
    for name, (x, y, w, h) in faces.items():
        if name == 'bottom':
            fill_rect(img, x, y, x + w, y + h, p['D'], salt=19, grain=6)
            continue
        light, mid, dark = rgb(shade(RUST, 22)), RUST, rgb(shade(RUST, -26))
        if name == 'top':
            wrap_bands(img, x, y, w, h, light, mid, dark, salt=4)
            continue
        wrap_bands(img, x, y, w, h, light, mid, dark, salt=5)
        if name != 'front':                                        # a fringe under the chin reads as teeth
            fringe(img, x, y + h - 1, w, light)
        else:
            hline(img, x, x + w, y + h - 1, dark)


def sw_sash(img, faces, p):
    """The green sash at the waist, knotted on the left with a hanging end (on the front face)."""
    for name, (x, y, w, h) in faces.items():
        fill_rect(img, x, y, x + w, y + h, p['A'], salt=21, grain=10)
        hline(img, x, x + w, y + h - 1, p['a'])
        if name == 'front':
            put(img, x + 2, y, rgb(shade(p['A'], 24)))
            put(img, x + 2, y + 1, p['a'])


def sw_skirt(img, faces, p):
    """The robe's lower half, loose over the thighs, darker toward a fringed hem."""
    for name, (x, y, w, h) in faces.items():
        if name == 'top':
            fill_rect(img, x, y, x + w, y + h, p['D'], salt=23, grain=6)
            continue
        if name == 'bottom':
            for yy in range(y, y + h):
                for xx in range(x, x + w):
                    put(img, xx, yy, CLEAR)                          # open: the legs show below
            continue
        folds(img, x, y, w, h, shade(p['B'], -6), salt=len(name) + 3, spacing=2, depth=26)
        fringe(img, x, y + h - 1, w, p['B'])
        if name == 'front':
            vline(img, x + w // 2, y, y + h - 1, p['D'])             # the robe parts in front


def sw_sleeve(img, faces, p):
    """A sleeve: loose cloth, forearm wrapped from the elbow down."""
    for name, (x, y, w, h) in faces.items():
        if name in ('top', 'bottom'):
            fill_rect(img, x, y, x + w, y + h, p['B'] if name == 'top' else p['D'], salt=25, grain=6)
            continue
        folds(img, x, y, w, 6, p['B'], salt=len(name), spacing=2)
        wrap_bands(img, x, y + 6, w, h - 6, p['W'], p['B'], p['w'], salt=6)


def sw_cuff(img, faces, p):
    """The loose end of the sleeve, flared above the wraps."""
    for name, (x, y, w, h) in faces.items():
        if name in ('top', 'bottom'):
            for yy in range(y, y + h):
                for xx in range(x, x + w):
                    put(img, xx, yy, CLEAR if name == 'bottom' else p['D'])
            continue
        folds(img, x, y, w, h, p['L'], salt=2, spacing=2)
        fringe(img, x, y + h - 1, w, p['L'])


SANDBENDER_HOOD = {
    'slot': 'helmet', 'texture': (64, 64),
    'boxes': [
        ('face_cloth', 'head', (-4, -8, -4), (8, 8, 8), 0.6, False, sw_face_cloth),
        ('hood', 'head', (-4, -8, -4), (8, 8, 8), 1.4, False, sw_hood),
        ('drape', 'head', (-4, -2, 4), (8, 6, 1), 0.3, False, sw_drape),
        ('strap', 'head', (-4, -5, -4), (8, 2, 8), 1.0, False, sw_strap),
        ('lens_r', 'head', (-3.8, -5.6, -6.2), (3, 3, 1), 0.15, False, sw_lens),
        ('lens_l', 'head', (0.8, -5.6, -6.2), (3, 3, 1), 0.15, False, sw_lens),
        ('bridge', 'head', (-0.8, -4.6, -5.8), (2, 1, 1), 0.0, False, sw_bridge),
    ],
}

SANDBENDER_ROBE = {
    'slot': 'chestplate', 'texture': (64, 64),
    'boxes': [
        ('torso', 'body', (-4, 0, -2), (8, 12, 4), 1.0, False, sw_robe_torso),
        ('shawl', 'body', (-8, -0.6, -3), (16, 3, 6), 0.3, False, sw_shawl),
        ('sash', 'body', (-4, 8, -2), (8, 2, 4), 1.3, False, sw_sash),
        ('skirt', 'body', (-4, 11, -2), (8, 6, 4), 1.2, False, sw_skirt),
        ('sleeve_r', 'right_arm', (-3, -2, -2), (4, 12, 4), 1.0, False, sw_sleeve),
        ('sleeve_l', 'left_arm', (-1, -2, -2), (4, 12, 4), 1.0, True, sw_sleeve),
    ],
}

# ------------------------------------------------------------------------------------------
# Shared shading for the ten polished sets (M6b). Light comes from the top-left of a viewer facing
# the wearer: the top faces are brightest, the wearer's right side (-x, ``right``) catches light,
# the left side and back fall into shade. Grain stays small (no 1px noise, no checkers).
# ------------------------------------------------------------------------------------------
FACE_LIGHT = {'top': 16, 'front': 0, 'right': 4, 'left': -10, 'back': -7, 'bottom': -30}


def lit(name):
    return FACE_LIGHT.get(name, 0)


def soft(img, x, y, w, h, base, name, salt=0, top=10, bottom=-12, grain=4):
    """A softly lit face: light falls off downward and slightly toward the right edge."""
    light = lit(name)
    for yy in range(h):
        t = yy / max(1, h - 1)
        for xx in range(w):
            s = (1 - t) * top + t * bottom + light + 2 - 4 * xx / max(1, w - 1)
            s += (hash01(x + xx, y + yy, salt) - 0.5) * grain
            put(img, x + xx, y + yy, shade(base, s))


def cloth(img, x, y, w, h, base, name, salt=0, spacing=4, depth=16, top=10, bottom=-14):
    """Cloth: soft light plus a few long fold shadows of uneven length, each with a lit crest."""
    soft(img, x, y, w, h, base, name, salt, top, bottom)
    if name in ('top', 'bottom') or w < 3:
        return
    light = lit(name)
    for i, fx in enumerate(range(x + 1 + salt % 2, x + w - 1, spacing)):
        start = y + (i * 3 + salt) % 3
        end = y + h - (i * 5 + salt) % 3
        for fy in range(start, end):
            t = (fy - y) / max(1, h - 1)
            put(img, fx, fy, shade(base, -depth + light - 6 * t))
            if fx + 1 < x + w:
                put(img, fx + 1, fy, shade(base, 7 + light - 10 * t))


def clear_face(img, x, y, w, h):
    for yy in range(y, y + h):
        for xx in range(x, x + w):
            put(img, xx, yy, CLEAR)


def lamellar_rows(img, x, y, w, h, p, name, salt=0, row_h=3, plate_w=3, hem=None):
    """Lamellar: rows of small plates. Each row has a lit top edge, a body with a leather lace
    between plates, and a dark seam under it; rows are offset like brickwork. ``hem`` paints the
    last row in that colour (a trim band)."""
    plate, dark = p['P'], p['p']
    light = lit(name)
    for yy in range(h):
        r, k = divmod(yy, row_h)
        for xx in range(w):
            gap = (xx + r * (plate_w // 2 + 1) + salt) % plate_w == plate_w - 1
            depth_shade = light - r * 3
            if k == 0:
                c = shade(plate, 16 + depth_shade - (12 if gap else 0))
            elif k == row_h - 1:
                c = shade(dark, -6 + depth_shade)
            else:
                c = shade(plate, depth_shade - 22) if gap else shade(plate, depth_shade - 4 * k)
            put(img, x + xx, y + yy, shade(c, (hash01(x + xx, y + yy, salt) - 0.5) * 3))
    if hem is not None:
        hline(img, x, x + w, y + h - 1, shade(hem, light - 8))
        if h > 1:
            hline(img, x, x + w, y + h - 2, shade(hem, light + 14))


def plate_face(img, x, y, w, h, base, name, salt=0, bevel=True):
    """Smooth forged plate: bright top edge and left edge, darker bottom and right edge."""
    light = lit(name)
    soft(img, x, y, w, h, base, name, salt, top=14, bottom=-14, grain=3)
    if not bevel or name in ('bottom',):
        return
    hline(img, x, x + w, y, shade(base, 30 + light))
    if h > 2:
        hline(img, x, x + w, y + h - 1, shade(base, -30 + light))
    if w > 2 and h > 2:
        vline(img, x, y + 1, y + h - 1, shade(base, 16 + light))
        vline(img, x + w - 1, y + 1, y + h - 1, shade(base, -20 + light))


def mirror_box(box):
    """The left-side twin of a right arm / right leg box (part-local x mirrored about 0). Its
    inflate grows by 0.03 so two leg boxes that overlap at the crotch never z-fight."""
    name, part, (ox, oy, oz), (w, h, d), infl, _, painter = box
    side = {'right_arm': 'left_arm', 'right_leg': 'left_leg'}[part]
    return (name[:-2] + '_l' if name.endswith('_r') else name + '_l', side, (-(ox + w), oy, oz), (w, h, d),
            round(infl + 0.03, 3), True, painter)


def paired(*boxes):
    out = []
    for b in boxes:
        out += [b, mirror_box(b)]
    return out


def each_face(fn):
    def painter(img, faces, p):
        for name, (x, y, w, h) in faces.items():
            fn(img, x, y, w, h, name, p)
    return painter


# ------------------------------------------------------------------------------------------
# Earth Army lamellar (bender, nonbender, officer, Omashu, Ba Sing Se, Royal Guard). The colour
# coding comes from the palette; ``p.get('royal')`` adds the Royal Guard's heavy gold.
# ------------------------------------------------------------------------------------------
def gold_heavy(p):
    return bool(p.get('royal'))


def army_tunic(img, faces, p):
    """The cloth tunic under the cuirass (shows below the belt and at the collar)."""
    for name, (x, y, w, h) in faces.items():
        if name == 'bottom':
            fill_rect(img, x, y, x + w, y + h, rgb(shade(p['B'], -30)), salt=3, grain=4)
            continue
        cloth(img, x, y, w, h, p['B'], name, salt=len(name) + 1)


def army_cuirass(img, faces, p):
    """The lamellar cuirass: three clear scale rows front and back, a crossed tunic collar in a
    gold-trimmed V at the neck, darker edges that turn the box into a rounded torso."""
    royal = gold_heavy(p)
    for name, (x, y, w, h) in faces.items():
        if name == 'bottom':
            fill_rect(img, x, y, x + w, y + h, rgb(shade(p['p'], -20)), salt=5, grain=4)
            continue
        if name == 'top':
            lamellar_rows(img, x, y, w, h, p, name, salt=2, row_h=3)
            for yy in range(y + 1, y + h - 1):                      # the neck opening
                hline(img, x + 3, x + w - 3, yy, rgb(shade(p['B'], -24)))
            continue
        lamellar_rows(img, x, y, w, h, p, name, salt=len(name), row_h=3)
        if name in ('front', 'back'):                                # rounded: shaded outer columns
            for yy in range(y, y + h):
                put(img, x, yy, shade(get_px(img, x, yy), -12))
                put(img, x + w - 1, yy, shade(get_px(img, x + w - 1, yy), -18))
        if royal:
            hline(img, x, x + w, y, shade(p['T'], lit(name) + 18))
            hline(img, x, x + w, y + 1, shade(p['T'], lit(name) - 26))
            if name in ('front', 'back'):
                vline(img, x, y, y + h, shade(p['T'], lit(name) - 6))
                vline(img, x + w - 1, y, y + h, shade(p['T'], lit(name) - 30))
        if name == 'front':
            cx = x + w // 2
            for i in range(3):                                       # the tunic V at the neck
                hline(img, cx - 2 + i, cx + 2 - i, y + i, shade(p['B'], -6 - 6 * i))
                put(img, cx - 3 + i, y + i, p['T'])
                put(img, cx + 2 - i, y + i, shade(p['T'], -36))
            put(img, cx - 1, y, shade(p['B'], 14))                   # right lapel over left


def get_px(img, x, y):
    return img.load()[x, y]


def army_medallion(img, faces, p):
    """The Earth Kingdom emblem on a raised chest plate: a gold ring and centre on dark green."""
    ground, gold = rgb(shade(p['B'], -34)), p['T']
    for name, (x, y, w, h) in faces.items():
        if name != 'front':
            fill_rect(img, x, y, x + w, y + h, rgb(shade(gold, -40 + lit(name))), salt=7, grain=4)
            continue
        fill_rect(img, x, y, x + w, y + h, ground, salt=7, grain=3)
        for dy, row in enumerate(('.###.', '#...#', '#.#.#', '#...#', '.###.')):
            for dx, ch in enumerate(row):
                if ch == '#':
                    put(img, x + dx, y + dy, shade(gold, 16 - 6 * dy - (8 if dx > 2 else 0)))
        put(img, x + 1, y + 1, shade(gold, -30))                    # the ring's inner shadow


def army_belt(img, faces, p):
    """A leather belt with a brass buckle (the Royal Guard: gold studs as well)."""
    leather = p['K']
    for name, (x, y, w, h) in faces.items():
        if name in ('top', 'bottom'):
            fill_rect(img, x, y, x + w, y + h, rgb(shade(leather, -26 + lit(name) // 2)), salt=9, grain=4)
            continue
        hline(img, x, x + w, y, shade(leather, 14 + lit(name)))
        hline(img, x, x + w, y + 1, shade(leather, -14 + lit(name)))
        if gold_heavy(p):
            for xx in range(x + 1, x + w, 3):
                put(img, xx, y, shade(p['T'], lit(name) + 10))
        if name == 'front':
            cx = x + w // 2
            fill_rect(img, cx - 1, y, cx + 1, y + 2, rgb(p['S']), salt=11, grain=4)
            put(img, cx - 1, y, shade(p['S'], 40))
            put(img, cx, y + 1, shade(p['S'], -50))


def army_sleeve(img, faces, p):
    p = dict(p, B=p['SL']) if 'SL' in p else p                       # Ba Sing Se: brown sleeves
    for name, (x, y, w, h) in faces.items():
        if name in ('top', 'bottom'):
            fill_rect(img, x, y, x + w, y + h, rgb(shade(p['B'], lit(name))), salt=13, grain=4)
            continue
        cloth(img, x, y, w, h, p['B'], name, salt=13, spacing=3)
        hline(img, x, x + w, y + h - 2, shade(p['B'], 12 + lit(name)))  # the cuff turned back
        hline(img, x, x + w, y + h - 1, shade(p['B'], -26 + lit(name)))


def army_bracer(img, faces, p):
    """Forearm guard: a lamellar plate bound with two laces, gold-edged."""
    for name, (x, y, w, h) in faces.items():
        if name in ('top', 'bottom'):
            fill_rect(img, x, y, x + w, y + h, rgb(shade(p['p'], -16)), salt=15, grain=4)
            continue
        plate_face(img, x, y, w, h, p['P'], name, salt=15)
        hline(img, x, x + w, y, shade(p['T'], lit(name) + 10))
        hline(img, x, x + w, y + h - 1, shade(p['T'], lit(name) - 30))
        hline(img, x, x + w, y + 2, shade(p['P'], lit(name) - 16))   # the seam between two plates


def army_pauldron(hem_row=True):
    """One tier of the rounded shoulder guard: a row of plates over a trim edge; the top is a
    domed ledge lit in the middle."""
    def painter(img, faces, p):
        trim = p['T']
        for name, (x, y, w, h) in faces.items():
            if name == 'bottom':
                fill_rect(img, x, y, x + w, y + h, rgb(shade(p['p'], -26)), salt=17, grain=4)
                continue
            if name == 'top':
                for yy in range(h):
                    for xx in range(w):
                        dx = abs(xx - (w - 1) / 2) / max(1, w / 2)
                        dy = abs(yy - (h - 1) / 2) / max(1, h / 2)
                        put(img, x + xx, y + yy, shade(p['P'], 26 - 34 * max(dx, dy)))
                continue
            lamellar_rows(img, x, y, w, h, p, name, salt=len(name) + 3, row_h=max(2, h),
                          hem=trim if (hem_row or gold_heavy(p)) else None)
    return painter


def army_cap(img, faces, p):
    """The domed cap on top of the shoulder guard."""
    for name, (x, y, w, h) in faces.items():
        if name == 'top':
            for yy in range(h):
                for xx in range(w):
                    d = ((xx - (w - 1) / 2 + 0.8) ** 2 + (yy - (h - 1) / 2 + 0.8) ** 2) ** 0.5
                    put(img, x + xx, y + yy, shade(p['P'], 30 - 14 * d))
            if gold_heavy(p):
                put(img, x + w // 2, y + h // 2, p['T'])
            continue
        fill_rect(img, x, y, x + w, y + h, rgb(shade(p['P'], 6 + lit(name))), salt=19, grain=3)
        if gold_heavy(p):
            hline(img, x, x + w, y + h - 1, shade(p['T'], lit(name)))


def army_cuirass_style(heavy):
    """The chest garment of the six army sets. Body-local coordinates (x -4..4, y 0..12, z -2..2)."""
    boxes = [
        ('tunic', 'body', (-4.5, 0, -2.5), (9, 12, 5), 0.25, False, army_tunic),
        ('cuirass', 'body', (-5, 0.2, -3), (10, 9, 6), 0.05, False, army_cuirass),
        ('medallion', 'body', (-2.5, 2.2, -3.6), (5, 5, 1), 0.0, False, army_medallion),
        ('belt', 'body', (-5, 8.6, -3), (10, 2, 6), 0.3, False, army_belt),
    ]
    boxes += paired(
        ('sleeve_r', 'right_arm', (-3, -2, -2), (4, 12, 4), 0.55, False, army_sleeve),
        ('bracer_r', 'right_arm', (-3.5, 5.5, -2.5), (5, 4, 5), 0.25, False, army_bracer),
        ('cap_r', 'right_arm', (-3.4, -3.1, -2.5), (5, 1, 5), 0.05, False, army_cap),
        ('pauldron1_r', 'right_arm', (-3.9, -2.2, -3), (6, 2, 6), 0.1, False, army_pauldron(False)),
        ('pauldron2_r', 'right_arm', (-4.5, -0.5, -3.5), (6, 2, 7), 0.15, False, army_pauldron(not heavy)),
    )
    if heavy:
        boxes += paired(('pauldron3_r', 'right_arm', (-5.0, 1.1, -3.5), (6, 2, 7), 0.25, False,
                         army_pauldron(True)))
    return {'slot': 'chestplate', 'texture': (128, 64), 'boxes': boxes}


def omashu_sash(img, faces, p):
    """A brown leather sash over the right shoulder and across the chest to the left hip, with a
    darker edge and a stitched centre line; the back carries the other diagonal. Everything else
    stays clear so the lamellar cuirass shows."""
    brown = p['SA']
    for name, (x, y, w, h) in faces.items():
        if name in ('top', 'bottom'):
            if name == 'top':                                        # over the shoulder (right side)
                fill_rect(img, x + 1, y, x + 4, y + h, rgb(shade(brown, 12)), salt=31, grain=3)
            continue
        if name in ('front', 'back'):
            for yy in range(h):
                # front: from the wearer's right shoulder (screen left) down to the left hip
                c0 = (yy * (w - 4)) // max(1, h - 1) if name == 'front' else (w - 4) - (yy * (w - 4)) // max(1, h - 1)
                for k in range(4):
                    xx = c0 + k
                    t = (-10 if k == 3 else (14 if k == 0 else 0)) + lit(name)
                    put(img, x + xx, y + yy, shade(brown, t + (hash01(xx, yy, 33) - 0.5) * 4))
                put(img, x + c0 + 1, y + yy, shade(brown, -22 + lit(name)) if yy % 2 else shade(brown, 8 + lit(name)))
            continue
        # the sides: where the sash climbs over the shoulder (top) and wraps the hip (bottom)
        fill_rect(img, x, y, x + w, y + 2, rgb(shade(brown, lit(name))), salt=35, grain=3)
        fill_rect(img, x, y + h - 3, x + w, y + h, rgb(shade(brown, lit(name) - 6)), salt=37, grain=3)


def omashu_cuirass_style():
    """The light army cuirass plus the Omashu brown sash."""
    g = army_cuirass_style(heavy=False)
    boxes = list(g['boxes'])
    boxes.insert(3, ('sash', 'body', (-4.5, -0.2, -3), (9, 10, 6), 0.3, False, omashu_sash))
    g['boxes'] = boxes
    return g


def army_waist(img, faces, p):
    for name, (x, y, w, h) in faces.items():
        if name in ('top', 'bottom'):
            fill_rect(img, x, y, x + w, y + h, rgb(shade(p['B'], -30)), salt=21, grain=4)
            continue
        cloth(img, x, y, w, h, rgb(shade(p['B'], -10)), name, salt=21)
        hline(img, x, x + w, y, shade(p['K'], lit(name)))


def army_trousers(barefoot):
    """Trousers; the bending troops roll them up to the calf (bare feet on the earth)."""
    def painter(img, faces, p):
        base = rgb(shade(p.get('TB', p['B']), -8))                   # Ba Sing Se: brown trousers
        for name, (x, y, w, h) in faces.items():
            if name == 'top':
                fill_rect(img, x, y, x + w, y + h, rgb(shade(base, -20)), salt=23, grain=4)
                continue
            if name == 'bottom':
                if barefoot:
                    clear_face(img, x, y, w, h)
                else:
                    fill_rect(img, x, y, x + w, y + h, rgb(shade(base, -30)), salt=23, grain=4)
                continue
            cloth(img, x, y, w, h, base, name, salt=23 + len(name), spacing=3)
            if barefoot:
                hline(img, x, x + w, y + 6, shade(base, 18 + lit(name)))   # rolled to the calf
                hline(img, x, x + w, y + 7, shade(base, 4 + lit(name)))
                hline(img, x, x + w, y + 8, shade(base, -30 + lit(name)))
                clear_face(img, x, y + 9, w, h - 9)
    return painter


def army_tasset(img, faces, p):
    """A lamellar flap over the thigh, hanging from the belt: two plate rows and a trim hem.
    The flaps are split at the front (the inner column is a dark seam)."""
    if 'TP' in p:                                                    # Ba Sing Se: brown leather flaps
        p = dict(p, P=p['TP'], p=rgb(shade(p['TP'], -34)))
    for name, (x, y, w, h) in faces.items():
        if name == 'bottom':
            clear_face(img, x, y, w, h)
            continue
        if name == 'top':
            fill_rect(img, x, y, x + w, y + h, rgb(shade(p['p'], -24)), salt=25, grain=4)
            continue
        lamellar_rows(img, x, y, w, h, p, name, salt=len(name) + 7, row_h=2, plate_w=3, hem=p['T'])
        if name in ('front', 'back'):
            inner = x + w - 1 if name == 'front' else x
            vline(img, inner, y, y + h, shade(p['p'], -36))


def army_tassets_style(barefoot, heavy):
    th = 7 if heavy else 6
    boxes = [('waist', 'body', (-4, 7, -2), (8, 5, 4), 0.45, False, army_waist)]
    boxes += paired(
        ('trousers_r', 'right_leg', (-2, 0, -2), (4, 12, 4), 0.45, False, army_trousers(barefoot)),
        ('tasset_r', 'right_leg', (-3.6, -1, -3), (5, th, 6), 0.1, False, army_tasset),
    )
    return {'slot': 'leggings', 'texture': (64, 64), 'boxes': boxes}


def army_boot(img, faces, p):
    """A heavy leather boot: lit at the top, a dark sole edge, cloth wrap at the top."""
    for name, (x, y, w, h) in faces.items():
        if name in ('top', 'bottom'):
            fill_rect(img, x, y, x + w, y + h, rgb(shade(p['k'], -10)), salt=27, grain=4)
            continue
        soft(img, x, y, w, h, p['K'], name, salt=27, top=6, bottom=-18)
        hline(img, x, x + w, y, shade(p['W'], lit(name)))
        hline(img, x, x + w, y + 1, shade(p['w'], lit(name)))
        hline(img, x, x + w, y + h - 1, shade(p['k'], -20 + lit(name)))
        if name == 'front':
            put(img, x + 1, y + h - 3, shade(p['K'], 20))


def army_shin(img, faces, p):
    for name, (x, y, w, h) in faces.items():
        if name == 'front':
            plate_face(img, x, y, w, h, p['P'], name, salt=29)
            hline(img, x, x + w, y, shade(p['T'], 12))
            put(img, x + w // 2 - 1, y + 2, p['T'])
            continue
        fill_rect(img, x, y, x + w, y + h, rgb(shade(p['p'], lit(name))), salt=29, grain=3)


def royal_tabard(img, faces, p):
    """The Royal Guard tabard: a deep green cloth panel with a gold border, a gold Earth Kingdom
    ring on the chest and a gold fringed hem. The same painter serves front and back."""
    gold = p['T']
    for name, (x, y, w, h) in faces.items():
        if name in ('top', 'bottom', 'left', 'right'):
            fill_rect(img, x, y, x + w, y + h, rgb(shade(gold, -34 + lit(name))), salt=41, grain=3)
            continue
        cloth(img, x, y, w, h, shade(p['B'], 6), name, salt=41, spacing=3, depth=10)
        vline(img, x, y, y + h, shade(gold, lit(name) - 4))
        vline(img, x + w - 1, y, y + h, shade(gold, lit(name) - 26))
        hline(img, x, x + w, y, shade(gold, lit(name) + 14))
        hline(img, x + 1, x + w - 1, y + 1, shade(gold, lit(name) - 22))
        hline(img, x, x + w, y + h - 3, shade(gold, lit(name) + 6))          # the hem band
        hline(img, x, x + w, y + h - 2, shade(gold, lit(name) - 20))
        for xx in range(x, x + w, 2):                                         # fringe
            put(img, xx, y + h - 1, shade(gold, lit(name) - 8))
        if name == 'front':
            cx = x + w // 2
            for dy, row in enumerate(('.###.', '#...#', '#.#.#', '#...#', '.###.')):
                for dx, ch in enumerate(row):
                    if ch == '#':
                        put(img, cx - 2 + dx, y + 4 + dy, shade(gold, 16 - 6 * dy - (8 if dx > 2 else 0)))
            for yy in range(y + 11, y + h - 4, 2):                            # a gold stitched line
                put(img, cx, yy, shade(gold, -10))
        else:
            for yy in range(y + 4, y + h - 4, 3):
                put(img, x + w // 2, yy, shade(gold, -14))


def army_cuirass_royal_style():
    """The heavy cuirass plus a gold-trimmed tabard hanging in front and behind."""
    g = army_cuirass_style(heavy=True)
    boxes = list(g['boxes'])
    boxes.insert(4, ('tabard_f', 'body', (-3, 0.6, -4.3), (6, 16, 1), 0.0, False, royal_tabard))
    boxes.insert(5, ('tabard_b', 'body', (-3, 0.6, 3.3), (6, 16, 1), 0.0, False, royal_tabard))
    g['boxes'] = boxes
    return g


# Royal Guard helmet: the conical army helmet made taller and grander - a very wide gold-edged brim,
# a thin front-to-back gold crest fin that towers over the cone, and hanging cheek guards at the
# sides. The face is open.
def rg_cap(img, faces, p):
    """A close skullcap: brow band only at the front, the sides and back to the ears."""
    for name, (x, y, w, h) in faces.items():
        if name == 'bottom':
            continue
        if name == 'top':
            fill_rect(img, x, y, x + w, y + h, rgb(shade(p['H'], 8)), salt=45, grain=4)
            continue
        rows = 1 if name == 'front' else 4
        ramp(img, x, y, x + w, y + rows, shade(p['H'], 6 + lit(name)), shade(p['h'], lit(name)), salt=45, grain=4)
        hline(img, x, x + w, y + rows, shade(p['T'], lit(name)))


def rg_brim(img, faces, p):
    for name, (x, y, w, h) in faces.items():
        if name == 'bottom':
            fill_rect(img, x, y, x + w, y + h, rgb(shade(p['h'], -20)), salt=47, grain=4)
            continue
        if name == 'top':
            for yy in range(h):
                for xx in range(w):
                    edge = min(xx, yy, w - 1 - xx, h - 1 - yy)
                    c = shade(p['H'], 14 - 2 * min(edge, 4) + ((xx + yy) % 3 - 1) * 2)
                    put(img, x + xx, y + yy, c if edge > 1 else shade(p['T'], 12 - 18 * (edge == 0)))
            continue
        fill_rect(img, x, y, x + w, y + h, rgb(shade(p['T'], lit(name))), salt=47, grain=3)


def rg_cone(rows_h):
    def painter(img, faces, p):
        for name, (x, y, w, h) in faces.items():
            if name == 'bottom':
                fill_rect(img, x, y, x + w, y + h, rgb(shade(p['h'], -24)), salt=49, grain=3)
                continue
            if name == 'top':
                fill_rect(img, x, y, x + w, y + h, rgb(shade(p['H'], 14)), salt=49, grain=4)
                continue
            ramp(img, x, y, x + w, y + h, shade(p['H'], 12 + lit(name)), shade(p['h'], lit(name)), salt=49, grain=4)
            hline(img, x, x + w, y + h - 1, shade(p['T'], lit(name) - 10))
            if name == 'front' and rows_h >= 3:
                put(img, x + w // 2, y + 1, shade(p['T'], 20))
    return painter


def rg_crest(img, faces, p):
    """The tall crest fin: gold edge, deep green centre with a gold line."""
    gold, dark = p['T'], p['B']
    for name, (x, y, w, h) in faces.items():
        if name in ('top', 'front', 'back'):
            fill_rect(img, x, y, x + w, y + h, rgb(shade(gold, 10 + lit(name))), salt=51, grain=3)
            continue
        if name == 'bottom':
            fill_rect(img, x, y, x + w, y + h, rgb(shade(gold, -40)), salt=51, grain=3)
            continue
        soft(img, x, y, w, h, shade(dark, 6), name, salt=51, top=14, bottom=-8, grain=3)
        hline(img, x, x + w, y, shade(gold, lit(name) + 12))
        hline(img, x, x + w, y + h - 1, shade(gold, lit(name) - 20))
        vline(img, x, y, y + h, shade(gold, lit(name) - 6))
        vline(img, x + w - 1, y, y + h, shade(gold, lit(name) - 24))
        for yy in range(y + 2, y + h - 2, 3):                                  # gold rivets down the fin
            put(img, x + w // 2, yy, shade(gold, lit(name) + 8))


def rg_cheek(img, faces, p):
    for name, (x, y, w, h) in faces.items():
        if name in ('top', 'bottom'):
            fill_rect(img, x, y, x + w, y + h, rgb(shade(p['h'], -8)), salt=53, grain=3)
            continue
        plate_face(img, x, y, w, h, p['H'], name, salt=53)
        hline(img, x, x + w, y + h - 1, shade(p['T'], lit(name) - 12))


ROYAL_GUARD_HELM = {
    'slot': 'helmet', 'texture': (128, 64),
    'boxes': [
        ('cap', 'head', (-4, -8, -4), (8, 8, 8), 0.6, False, rg_cap),
        ('brim', 'head', (-9, -10, -9), (18, 1, 18), 0.0, False, rg_brim),
        ('cone1', 'head', (-4.5, -13, -4.5), (9, 3, 9), 0.0, False, rg_cone(3)),
        ('cone2', 'head', (-3, -16, -3), (6, 3, 6), 0.0, False, rg_cone(3)),
        ('cone3', 'head', (-1.5, -18, -1.5), (3, 2, 3), 0.0, False, rg_cone(2)),
        ('crest', 'head', (-0.5, -23, -7), (1, 12, 14), 0.0, False, rg_crest),
        ('cheek_r', 'head', (-5, -6, -2.5), (1, 4, 5), 0.1, False, rg_cheek),
        ('cheek_l', 'head', (4, -6, -2.5), (1, 4, 5), 0.1, True, rg_cheek),
    ],
}


ARMY_BOOTS = {
    'slot': 'boots', 'texture': (64, 32),
    'boxes': paired(
        ('boot_r', 'right_leg', (-2, 6, -2), (4, 6, 4), 0.55, False, army_boot),
        ('shin_r', 'right_leg', (-2, 6.6, -3.2), (4, 4, 1), 0.05, False, army_shin),
    ),
}


# ------------------------------------------------------------------------------------------
# Dai Li court robe: long to the shins, wide sleeves flaring over the hands (rock gloves hide in
# them), the mandarin square with the emblem front and back, a near-black sash.
# ------------------------------------------------------------------------------------------
SASH_BLACK = (22, 24, 22)


def dl_robe(img, faces, p):
    for name, (x, y, w, h) in faces.items():
        if name in ('top', 'bottom'):
            fill_rect(img, x, y, x + w, y + h, rgb(shade(p['B'], lit(name))), salt=31, grain=4)
            continue
        cloth(img, x, y, w, h, p['B'], name, salt=31 + len(name), spacing=4, depth=12)
        if name == 'front':                                          # crossed collar, right over left
            for i in range(5):
                put(img, x + 1 + i, y + i, shade(p['L'], 18))
                put(img, x + 2 + i, y + i, shade(p['L'], -4))
                put(img, x + w - 2 - i, y + i, shade(p['L'], 4))
            for i in range(1, 4):
                hline(img, x + 2 + i, x + w - 2 - i, y + i - 1, rgb(shade(p['D'], -6)))


def dl_skirt(img, faces, p):
    """The robe below the sash, to the shins: long folds, darker toward a gold-edged hem, the
    front parting in the middle."""
    for name, (x, y, w, h) in faces.items():
        if name == 'top':
            fill_rect(img, x, y, x + w, y + h, rgb(p['D']), salt=33, grain=4)
            continue
        if name == 'bottom':
            clear_face(img, x, y, w, h)
            continue
        cloth(img, x, y, w, h, p['B'], name, salt=33 + len(name), spacing=3, depth=14, top=4, bottom=-16)
        hline(img, x, x + w, y + h - 2, shade(p['D'], lit(name)))
        hline(img, x, x + w, y + h - 1, shade(p['T'], lit(name) - 16))
        if name == 'front':
            cx = x + w // 2
            vline(img, cx - 1, y, y + h - 1, shade(p['D'], -10))
            vline(img, cx, y, y + h - 1, shade(p['L'], -6))


def dl_sash(img, faces, p):
    for name, (x, y, w, h) in faces.items():
        fill_rect(img, x, y, x + w, y + h, rgb(shade(SASH_BLACK, lit(name) // 2)), salt=35, grain=3)
        if name not in ('top', 'bottom'):
            hline(img, x, x + w, y, shade(SASH_BLACK, 22 + lit(name) // 2))


def dl_sash_tail(img, faces, p):
    for name, (x, y, w, h) in faces.items():
        soft(img, x, y, w, h, SASH_BLACK, name, salt=37, top=16, bottom=-4, grain=2)
        if name == 'front':
            hline(img, x, x + w, y + h - 1, shade(p['A'], -10))     # a red tassel tip


def dl_square(img, faces, p):
    """The mandarin square (rank badge): tan silk, gold border, the emblem in dark green."""
    for name, (x, y, w, h) in faces.items():
        if name not in ('front', 'back'):
            fill_rect(img, x, y, x + w, y + h, rgb(shade(p['T'], -30 + lit(name))), salt=39, grain=3)
            continue
        soft(img, x, y, w, h, p['P'], 'front', salt=39, top=10, bottom=-10, grain=3)
        hline(img, x, x + w, y, shade(p['T'], 20))
        hline(img, x, x + w, y + h - 1, shade(p['T'], -30))
        vline(img, x, y, y + h, shade(p['T'], 6))
        vline(img, x + w - 1, y, y + h, shade(p['T'], -24))
        for dy, row in enumerate(('.###.', '#...#', '#.#.#', '#...#', '.###.')):
            for dx, ch in enumerate(row):
                if ch == '#':
                    put(img, x + 1 + dx, y + 1 + dy, shade(p['D'], 8 - 4 * dy))


def dl_upper_sleeve(img, faces, p):
    for name, (x, y, w, h) in faces.items():
        if name in ('top', 'bottom'):
            fill_rect(img, x, y, x + w, y + h, rgb(shade(p['B'], lit(name))), salt=41, grain=4)
            continue
        cloth(img, x, y, w, h, p['B'], name, salt=41, spacing=3, depth=12)


def dl_flare(img, faces, p):
    """The wide sleeve over the hand: long folds, a pale lined cuff, a dark opening below."""
    for name, (x, y, w, h) in faces.items():
        if name == 'top':
            fill_rect(img, x, y, x + w, y + h, rgb(shade(p['B'], 6)), salt=43, grain=4)
            continue
        if name == 'bottom':
            fill_rect(img, x, y, x + w, y + h, (10, 12, 10), salt=43, grain=2)
            for xx in range(x, x + w):
                put(img, xx, y, shade(p['L'], -10))
                put(img, xx, y + h - 1, shade(p['L'], -20))
            vline(img, x, y, y + h, shade(p['L'], -14))
            vline(img, x + w - 1, y, y + h, shade(p['L'], -24))
            continue
        cloth(img, x, y, w, h, p['B'], name, salt=43 + len(name), spacing=3, depth=14, top=2, bottom=-14)
        hline(img, x, x + w, y + h - 2, shade(p['L'], 14 + lit(name)))
        hline(img, x, x + w, y + h - 1, shade(p['L'], -8 + lit(name)))


DAI_LI_ROBE = {
    'slot': 'chestplate', 'texture': (128, 64),
    'boxes': [
        ('robe', 'body', (-4.5, 0, -2.5), (9, 12, 5), 0.3, False, dl_robe),
        ('skirt', 'body', (-5, 11, -3), (10, 9, 6), 0.1, False, dl_skirt),
        ('sash', 'body', (-5, 8, -3), (10, 2, 6), 0.35, False, dl_sash),
        ('sash_tail', 'body', (1, 10, -3.7), (2, 5, 1), 0.0, False, dl_sash_tail),
        ('square_front', 'body', (-3.5, 1.5, -3.35), (7, 7, 1), 0.0, False, dl_square),
        ('square_back', 'body', (-3.5, 1.5, 2.35), (7, 7, 1), 0.0, False, dl_square),
    ] + paired(
        ('upper_r', 'right_arm', (-3, -2, -2), (4, 7, 4), 0.5, False, dl_upper_sleeve),
        ('flare_r', 'right_arm', (-4, 4, -3), (6, 7, 6), 0.05, False, dl_flare),
    ),
}


# ------------------------------------------------------------------------------------------
# Kyoshi Warrior: armoured green kimono, gold breastplate segments and shoulder plates, a dark
# obi with a red cord, a two-tier armoured skirt.
# ------------------------------------------------------------------------------------------
CREAM = (232, 222, 190)


def ky_kimono(img, faces, p):
    for name, (x, y, w, h) in faces.items():
        if name in ('top', 'bottom'):
            fill_rect(img, x, y, x + w, y + h, rgb(shade(p['B'], lit(name))), salt=51, grain=4)
            continue
        cloth(img, x, y, w, h, p['B'], name, salt=51 + len(name), spacing=4, depth=14)
        if name == 'front':                                          # cream under-collar in the V
            cx = x + w // 2
            for i in range(3):
                hline(img, cx - 2 + i, cx + 3 - i, y + i, shade(CREAM, -8 * i))
            put(img, cx - 3, y, shade(p['T'], 0))
            put(img, cx + 3, y, shade(p['T'], -30))


def ky_breast(img, faces, p):
    """A gold breastplate segment: lit top edge, a dark lower lip, darker ends (it wraps)."""
    for name, (x, y, w, h) in faces.items():
        if name != 'front':
            fill_rect(img, x, y, x + w, y + h, rgb(shade(p['p'], lit(name))), salt=53, grain=3)
            continue
        plate_face(img, x, y, w, h, p['P'], name, salt=53)
        vline(img, x, y, y + h, shade(p['P'], -24))
        vline(img, x + w - 1, y, y + h, shade(p['P'], -34))
        put(img, x + 1, y + 1, shade(p['a'], 10))                    # red studs at the ends
        put(img, x + w - 2, y + 1, shade(p['a'], -10))


def ky_back_plate(img, faces, p):
    for name, (x, y, w, h) in faces.items():
        if name != 'back':
            fill_rect(img, x, y, x + w, y + h, rgb(shade(p['p'], lit(name))), salt=55, grain=3)
            continue
        plate_face(img, x, y, w, 3, p['P'], 'back', salt=55)
        plate_face(img, x, y + 3, w, h - 3, rgb(shade(p['P'], -8)), 'back', salt=56)


def ky_obi(img, faces, p):
    """The dark obi with a red cord along its middle."""
    for name, (x, y, w, h) in faces.items():
        if name in ('top', 'bottom'):
            fill_rect(img, x, y, x + w, y + h, rgb(shade(p['k'], lit(name) // 2)), salt=57, grain=3)
            continue
        soft(img, x, y, w, h, p['K'], name, salt=57, top=10, bottom=-10, grain=3)
        hline(img, x, x + w, y + 1, shade(p['A'], lit(name)))
        if name == 'front':
            for xx in range(x, x + w, 2):
                put(img, xx, y + 1, shade(p['A'], 18))               # the cord's twist catches light


def ky_knot(img, faces, p):
    for name, (x, y, w, h) in faces.items():
        soft(img, x, y, w, h, p['A'], name, salt=59, top=16, bottom=-16, grain=2)


def ky_skirt(img, faces, p):
    """An armoured skirt tier: green panels edged in gold, split at the front, open below."""
    for name, (x, y, w, h) in faces.items():
        if name == 'bottom':
            clear_face(img, x, y, w, h)
            continue
        if name == 'top':
            fill_rect(img, x, y, x + w, y + h, rgb(shade(p['B'], -30)), salt=61, grain=3)
            for xx in range(x, x + w):                               # the ledge's gold rim
                put(img, xx, y, shade(p['T'], 10))
                put(img, xx, y + h - 1, shade(p['T'], -10))
            continue
        base = rgb(shade(p['B'], -10))
        soft(img, x, y, w, h, base, name, salt=61, top=10, bottom=-12, grain=3)
        for px in range(x + 2 + (len(name) % 2), x + w - 1, 3):        # the panels' seams
            vline(img, px, y + 1, y + h - 1, shade(base, -24 + lit(name)))
            vline(img, px + 1, y + 1, y + h - 1, shade(base, 10 + lit(name)))
        hline(img, x, x + w, y, shade(base, 20 + lit(name)))
        hline(img, x, x + w, y + h - 1, shade(p['T'], lit(name) - 4))
        if name == 'front':
            cx = x + w // 2
            vline(img, cx, y, y + h, shade(p['k'], -10))


def ky_upper_sleeve(img, faces, p):
    for name, (x, y, w, h) in faces.items():
        if name in ('top', 'bottom'):
            fill_rect(img, x, y, x + w, y + h, rgb(shade(p['B'], lit(name))), salt=63, grain=4)
            continue
        cloth(img, x, y, w, h, p['B'], name, salt=63, spacing=3, depth=12)


def ky_gauntlet(img, faces, p):
    """Dark green arm guard with gold edges and a gold stripe down the outside."""
    base = rgb(shade(p['B'], -42))
    for name, (x, y, w, h) in faces.items():
        if name in ('top', 'bottom'):
            fill_rect(img, x, y, x + w, y + h, rgb(shade(base, -10)), salt=65, grain=3)
            continue
        plate_face(img, x, y, w, h, base, name, salt=65)
        hline(img, x, x + w, y, shade(p['T'], lit(name) + 6))
        hline(img, x, x + w, y + h - 1, shade(p['T'], lit(name) - 28))
        if name == 'right':
            vline(img, x + w // 2, y + 1, y + h - 1, shade(p['T'], -10))


def ky_shoulder(img, faces, p):
    """A gold shoulder plate: lit dome top, a lacing row in red, a dark lower lip."""
    for name, (x, y, w, h) in faces.items():
        if name == 'bottom':
            fill_rect(img, x, y, x + w, y + h, rgb(shade(p['p'], -30)), salt=67, grain=3)
            continue
        if name == 'top':
            for yy in range(h):
                for xx in range(w):
                    dx = abs(xx - (w - 1) / 2) / max(1, w / 2)
                    dy = abs(yy - (h - 1) / 2) / max(1, h / 2)
                    put(img, x + xx, y + yy, shade(p['P'], 28 - 36 * max(dx, dy)))
            continue
        plate_face(img, x, y, w, h, p['P'], name, salt=67)
        hline(img, x, x + w, y + h - 1, shade(p['a'], lit(name)))


KYOSHI_ARMOR = {
    'slot': 'chestplate', 'texture': (128, 64),
    'boxes': [
        ('kimono', 'body', (-4.5, 0, -2.5), (9, 12, 5), 0.25, False, ky_kimono),
        ('breast_upper', 'body', (-4, 1.6, -3.2), (8, 3, 1), 0.02, False, ky_breast),
        ('breast_lower', 'body', (-4.5, 4.2, -3.45), (9, 3, 1), 0.02, False, ky_breast),
        ('back_plate', 'body', (-4, 1.6, 2.2), (8, 6, 1), 0.02, False, ky_back_plate),
        ('obi', 'body', (-5, 7.4, -3), (10, 3, 6), 0.2, False, ky_obi),
        ('knot', 'body', (-1, 8.1, -3.75), (2, 2, 1), 0.0, False, ky_knot),
        ('skirt1', 'body', (-5, 10.4, -3), (10, 4, 6), 0.1, False, ky_skirt),
        ('skirt2', 'body', (-5.5, 13.2, -3.5), (11, 4, 7), 0.05, False, ky_skirt),
    ] + paired(
        ('upper_r', 'right_arm', (-3, -2, -2), (4, 8, 4), 0.5, False, ky_upper_sleeve),
        ('gauntlet_r', 'right_arm', (-3.5, 5.5, -2.5), (5, 5, 5), 0.15, False, ky_gauntlet),
        ('shoulder1_r', 'right_arm', (-3.9, -2.8, -3), (6, 2, 6), 0.08, False, ky_shoulder),
        ('shoulder2_r', 'right_arm', (-4.5, -1.0, -3.5), (6, 2, 7), 0.12, False, ky_shoulder),
    ),
}


# ------------------------------------------------------------------------------------------
# Farmer / refugee: a patched tunic to mid-thigh with a rope belt, sleeves rolled to the elbow,
# trousers rolled below the knee, straw sandals. Humble: plain cloth, a few patches.
# ------------------------------------------------------------------------------------------
def patch(img, x, y, w, h, base, thread):
    fill_rect(img, x, y, x + w, y + h, rgb(base), salt=x + y, grain=2)
    hline(img, x, x + w, y + h - 1, shade(base, -14))
    vline(img, x + w - 1, y, y + h, shade(base, -14))
    put(img, x, y, shade(base, 12))


def fm_tunic(img, faces, p):
    for name, (x, y, w, h) in faces.items():
        if name in ('top', 'bottom'):
            fill_rect(img, x, y, x + w, y + h, rgb(shade(p['B'], lit(name))), salt=71, grain=4)
            continue
        cloth(img, x, y, w, h, p['B'], name, salt=71 + len(name), spacing=4, depth=14)
        if name == 'front':
            cx = x + w // 2
            for i in range(3):                                       # the open neck, tied
                put(img, cx - 1 + (i > 1), y + i, shade(p['D'], -16))
            put(img, cx, y + 2, p['T'])
            patch(img, x + 1, y + 5, 3, 3, shade(p['B'], -18), shade(p['T'], -20))
        if name == 'back':
            patch(img, x + 5, y + 2, 3, 2, shade(p['B'], 14), shade(p['T'], -30))


def fm_hem(img, faces, p):
    """The tunic's lower half to mid-thigh, side slits, a worn hem."""
    for name, (x, y, w, h) in faces.items():
        if name == 'bottom':
            clear_face(img, x, y, w, h)
            continue
        if name == 'top':
            fill_rect(img, x, y, x + w, y + h, rgb(p['D']), salt=73, grain=4)
            continue
        cloth(img, x, y, w, h, rgb(shade(p['B'], -6)), name, salt=73 + len(name), spacing=4, depth=14,
              top=0, bottom=-16)
        for xx in range(x, x + w):                                   # worn, uneven hem
            if (xx * 7 + len(name)) % 5 == 0:
                put(img, xx, y + h - 1, CLEAR)
            else:
                put(img, xx, y + h - 1, shade(p['D'], -10 + lit(name)))
        if name in ('right', 'left'):
            vline(img, x + w // 2, y + 2, y + h, CLEAR)                 # side slit
            vline(img, x + w // 2 - 1, y + 2, y + h - 1, shade(p['D'], -14))
        if name == 'front':
            patch(img, x + 6, y + 1, 2, 2, shade(p['P'], -10), shade(p['T'], -24))


def fm_rope(img, faces, p):
    """A twisted straw rope: 2px lit strands, 1px shadow between them, laid on the diagonal."""
    for name, (x, y, w, h) in faces.items():
        for yy in range(y, y + h):
            for xx in range(x, x + w):
                k = (xx + yy) % 3
                put(img, xx, yy, shade(p['T'], (14 if k == 0 else 0 if k == 1 else -34) + lit(name) // 2))


def fm_rope_end(img, faces, p):
    for name, (x, y, w, h) in faces.items():
        for yy in range(y, y + h):
            for xx in range(x, x + w):
                put(img, xx, yy, shade(p['T'], (6 if (yy % 2) else -20) + lit(name) // 2))


def fm_sleeve(img, faces, p):
    for name, (x, y, w, h) in faces.items():
        if name in ('top', 'bottom'):
            fill_rect(img, x, y, x + w, y + h, rgb(shade(p['B'], lit(name))), salt=75, grain=4)
            continue
        cloth(img, x, y, w, h, p['B'], name, salt=75, spacing=3, depth=12)


def fm_roll(base_key):
    """A rolled cuff: a lit roll over a shadow."""
    def painter(img, faces, p):
        base = p[base_key]
        for name, (x, y, w, h) in faces.items():
            if name in ('top', 'bottom'):
                fill_rect(img, x, y, x + w, y + h, rgb(shade(base, -18 + lit(name) // 2)), salt=77, grain=3)
                continue
            for xx in range(x, x + w):
                put(img, xx, y, shade(base, 16 + lit(name) - (xx - x)))
    return painter


def fm_trousers(img, faces, p):
    base = p['P']
    for name, (x, y, w, h) in faces.items():
        if name in ('top', 'bottom'):
            fill_rect(img, x, y, x + w, y + h, rgb(shade(base, -26)), salt=79, grain=4)
            continue
        cloth(img, x, y, w, h, base, name, salt=79 + len(name), spacing=3, depth=14)
        if name == 'front':
            patch(img, x + 1, y + 5, 2, 2, shade(base, -22), shade(p['T'], -30))   # the knee patch


def fm_waist(img, faces, p):
    for name, (x, y, w, h) in faces.items():
        if name in ('top', 'bottom'):
            fill_rect(img, x, y, x + w, y + h, rgb(shade(p['P'], -26)), salt=81, grain=4)
            continue
        cloth(img, x, y, w, h, p['P'], name, salt=81)
        hline(img, x, x + w, y, shade(p['T'], -30 + lit(name)))


def fm_sole(img, faces, p):
    """A woven straw sole."""
    for name, (x, y, w, h) in faces.items():
        for yy in range(y, y + h):
            for xx in range(x, x + w):
                k = (xx + 2 * yy) % 4 if name == 'top' else xx % 2
                put(img, xx, yy, shade(p['K'], (12 if k == 0 else -6) + lit(name)))


def fm_ties(img, faces, p):
    """Straw cords tying the sandal to the shin; everything else is bare leg (clear)."""
    cord, cord_d = p['T'], rgb(shade(p['T'], -40))
    for name, (x, y, w, h) in faces.items():
        clear_face(img, x, y, w, h)
        if name in ('top', 'bottom'):
            continue
        if name == 'front':
            for i in range(h):                                       # the cross-ties
                put(img, x + i % w, y + i, shade(cord, lit(name)))
                put(img, x + w - 1 - i % w, y + i, shade(cord_d, 10))
        else:
            for yy in (y + 1, y + h - 2):
                hline(img, x, x + w, yy, shade(cord, lit(name)))


FARMER_TUNIC = {
    'slot': 'chestplate', 'texture': (128, 64),
    'boxes': [
        ('tunic', 'body', (-4.5, 0, -2.5), (9, 12, 5), 0.25, False, fm_tunic),
        ('hem', 'body', (-5, 11, -3), (10, 5, 6), 0.05, False, fm_hem),
        ('rope', 'body', (-5, 8.5, -3), (10, 1, 6), 0.15, False, fm_rope),
        ('rope_end', 'body', (1, 9.2, -3.4), (1, 3, 1), 0.0, False, fm_rope_end),
    ] + paired(
        ('sleeve_r', 'right_arm', (-3, -2, -2), (4, 6, 4), 0.4, False, fm_sleeve),
        ('roll_r', 'right_arm', (-3.5, 3.6, -2.5), (5, 1, 5), 0.1, False, fm_roll('B')),
    ),
}

FARMER_TROUSERS = {
    'slot': 'leggings', 'texture': (64, 32),
    'boxes': [('waist', 'body', (-4, 7, -2), (8, 5, 4), 0.4, False, fm_waist)] + paired(
        ('trousers_r', 'right_leg', (-2, 0, -2), (4, 9, 4), 0.4, False, fm_trousers),
        ('roll_r', 'right_leg', (-2.5, 8.4, -2.5), (5, 1, 5), 0.1, False, fm_roll('P')),
    ),
}

STRAW_SANDALS = {
    'slot': 'boots', 'texture': (64, 32),
    'boxes': paired(
        ('sole_r', 'right_leg', (-2, 11.2, -3), (4, 1, 5), 0.0, False, fm_sole),
        ('ties_r', 'right_leg', (-2, 7, -2), (4, 5, 4), 0.25, False, fm_ties),
    ),
}


# ------------------------------------------------------------------------------------------
# Metal Clan (Zaofu): sleek grey plates with clean lines over a black suit with a green front
# panel, shoulder plates, metal bracelets, a high collar.
# ------------------------------------------------------------------------------------------
def mc_suit(img, faces, p):
    black = p['K']
    for name, (x, y, w, h) in faces.items():
        if name in ('top', 'bottom'):
            fill_rect(img, x, y, x + w, y + h, rgb(shade(black, lit(name) // 2)), salt=91, grain=3)
            continue
        soft(img, x, y, w, h, black, name, salt=91, top=10, bottom=-6, grain=3)
        if name == 'front':                                          # the green panel, grey piping
            soft(img, x + 2, y, w - 4, h, p['B'], name, salt=92, top=10, bottom=-12, grain=3)
            vline(img, x + 1, y, y + h, shade(p['P'], -10))
            vline(img, x + w - 2, y, y + h, shade(p['P'], -30))


def mc_plate(img, faces, p):
    """The cuirass: two clean pectoral plates over an abdominal plate, bevelled, a centre seam."""
    for name, (x, y, w, h) in faces.items():
        if name == 'bottom':
            fill_rect(img, x, y, x + w, y + h, rgb(p['p']), salt=93, grain=3)
            continue
        if name == 'top':
            plate_face(img, x, y, w, h, p['P'], name, salt=93, bevel=False)
            for yy in range(y + 1, y + h - 1):
                hline(img, x + 3, x + w - 3, yy, rgb(shade(p['K'], 10)))
            continue
        plate_face(img, x, y, w, 4, p['P'], name, salt=93)
        if name == 'front':
            soft(img, x, y + 4, w, h - 4, p['B'], name, salt=94, top=6, bottom=-12, grain=2)
            vline(img, x, y + 4, y + h, shade(p['P'], -20))
            vline(img, x + w - 1, y + 4, y + h, shade(p['P'], -40))
            hline(img, x, x + w, y + h - 1, shade(p['P'], -30))
        else:
            plate_face(img, x, y + 4, w, h - 4, rgb(shade(p['P'], -10)), name, salt=94)
        if name in ('front', 'back'):
            cx = x + w // 2
            vline(img, cx - 1, y + 1, y + 4, shade(p['p'], -16))
            vline(img, cx, y + 1, y + 4, shade(p['T'], 10))
        if name == 'front':
            put(img, x + 2, y + 1, shade(p['T'], 30))                 # a polished glint


def mc_belt(img, faces, p):
    for name, (x, y, w, h) in faces.items():
        fill_rect(img, x, y, x + w, y + h, rgb(shade(p['K'], -6 + lit(name) // 2)), salt=95, grain=3)
        if name not in ('top', 'bottom'):
            hline(img, x, x + w, y, shade(p['P'], -30 + lit(name)))
        if name == 'front':
            cx = x + w // 2
            fill_rect(img, cx - 1, y, cx + 1, y + 2, rgb(p['T']), salt=96, grain=2)
            put(img, cx, y + 1, shade(p['p'], -10))


def mc_collar(img, faces, p):
    """The high standing collar: black, a grey metal rim on top."""
    for name, (x, y, w, h) in faces.items():
        if name == 'top':
            fill_rect(img, x, y, x + w, y + h, rgb(p['K']), salt=97, grain=3)
            hline(img, x, x + w, y, rgb(p['T']))
            hline(img, x, x + w, y + h - 1, rgb(p['p']))
            vline(img, x, y, y + h, rgb(p['T']))
            vline(img, x + w - 1, y, y + h, rgb(p['p']))
            continue
        if name == 'bottom':
            fill_rect(img, x, y, x + w, y + h, rgb(p['k']), salt=97, grain=3)
            continue
        soft(img, x, y, w, h, p['K'], name, salt=97, top=8, bottom=-6, grain=2)
        hline(img, x, x + w, y, shade(p['T'], lit(name)))


def mc_sleeve(img, faces, p):
    for name, (x, y, w, h) in faces.items():
        if name in ('top', 'bottom'):
            fill_rect(img, x, y, x + w, y + h, rgb(shade(p['K'], lit(name) // 2)), salt=99, grain=3)
            continue
        soft(img, x, y, w, h, p['K'], name, salt=99, top=10, bottom=-6, grain=3)
        if name == 'right':                                           # a green stripe down the arm
            vline(img, x + w // 2, y, y + h, shade(p['B'], lit(name)))


def mc_shoulder(img, faces, p):
    for name, (x, y, w, h) in faces.items():
        if name == 'top':
            for yy in range(h):
                for xx in range(w):
                    dx = abs(xx - (w - 1) / 2) / max(1, w / 2)
                    put(img, x + xx, y + yy, shade(p['P'], 26 - 30 * dx - 3 * yy))
            continue
        if name == 'bottom':
            fill_rect(img, x, y, x + w, y + h, rgb(p['p']), salt=101, grain=3)
            continue
        plate_face(img, x, y, w, h, p['P'], name, salt=101)


def mc_bracelet(img, faces, p):
    for name, (x, y, w, h) in faces.items():
        c = shade(p['T'], lit(name) + 6)
        fill_rect(img, x, y, x + w, y + h, rgb(c), salt=103, grain=2)
        if name == 'front':
            put(img, x + 1, y, shade(p['T'], 40))


def mc_cap(img, faces, p):
    """A close-fitting grey skullcap: brow band at the front, sides and back down to the ears; the
    face below is open. Faces are lit and bevelled like the other Zaofu plates."""
    for name, (x, y, w, h) in faces.items():
        if name == 'bottom':
            continue
        if name == 'top':
            plate_face(img, x, y, w, h, p['P'], name, salt=105, bevel=False)
            return_line = shade(p['p'], -10)
            vline(img, x + 3, y, y + h, return_line)
            vline(img, x + 4, y, y + h, return_line)
            continue
        rows = 2 if name == 'front' else (4 if name == 'back' else 3)
        plate_face(img, x, y, w, rows, p['P'], name, salt=105)
        hline(img, x, x + w, y + rows - 1, shade(p['p'], lit(name) - 6))
        if name == 'front':
            vline(img, x + 3, y, y + rows, rgb(p['B']))
            vline(img, x + 4, y, y + rows, rgb(shade(p['B'], -24)))


def mc_crest(img, faces, p):
    """The green crest stripe along the top of the cap, grey edged."""
    green = p['B']
    for name, (x, y, w, h) in faces.items():
        if name == 'bottom':
            fill_rect(img, x, y, x + w, y + h, rgb(shade(green, -50)), salt=107, grain=2)
            continue
        if name == 'top':
            for yy in range(h):
                c = shade(green, 30 - 20 * yy / max(1, h - 1) + (hash01(x, y + yy, 107) - 0.5) * 3)
                for xx in range(w):
                    put(img, x + xx, y + yy, c)
            continue
        fill_rect(img, x, y, x + w, y + h, rgb(shade(green, 4 + lit(name))), salt=107, grain=3)
        hline(img, x, x + w, y, shade(p['T'], lit(name)))


def mc_ear(img, faces, p):
    for name, (x, y, w, h) in faces.items():
        if name in ('top', 'bottom'):
            fill_rect(img, x, y, x + w, y + h, rgb(shade(p['p'], lit(name) // 2)), salt=109, grain=3)
            continue
        plate_face(img, x, y, w, h, p['P'], name, salt=109)
        if name in ('right', 'left'):
            put(img, x + w // 2, y + h // 2, rgb(shade(p['B'], 20)))   # a green stud


METAL_CLAN_CAP = {
    'slot': 'helmet', 'texture': (64, 32),
    'boxes': [
        ('cap', 'head', (-4, -8, -4), (8, 8, 8), 0.4, False, mc_cap),
        ('crest', 'head', (-1, -9.8, -4.2), (2, 1, 9), 0.0, False, mc_crest),
        ('ear_r', 'head', (-5.3, -5, -1.5), (1, 3, 3), 0.0, False, mc_ear),
        ('ear_l', 'head', (4.3, -5, -1.5), (1, 3, 3), 0.0, True, mc_ear),
    ],
}


def mc_trousers(img, faces, p):
    """Black suit trousers with a thin grey seam and a green stripe down the outside."""
    for name, (x, y, w, h) in faces.items():
        if name in ('top', 'bottom'):
            fill_rect(img, x, y, x + w, y + h, rgb(shade(p['K'], lit(name) // 2)), salt=111, grain=3)
            continue
        soft(img, x, y, w, h, p['K'], name, salt=111, top=10, bottom=-8, grain=3)
        if name == 'right':
            vline(img, x + w // 2, y, y + h, shade(p['B'], lit(name)))
        hline(img, x, x + w, y, shade(p['P'], lit(name) - 20))


def mc_waist(img, faces, p):
    for name, (x, y, w, h) in faces.items():
        fill_rect(img, x, y, x + w, y + h, rgb(shade(p['K'], -4 + lit(name) // 2)), salt=113, grain=3)
        if name not in ('top', 'bottom'):
            hline(img, x, x + w, y + h - 1, shade(p['P'], -26 + lit(name)))


def mc_flange(img, faces, p):
    """One flange of the cable spool: a grey disc with a dark hub."""
    for name, (x, y, w, h) in faces.items():
        if name in ('right', 'left'):                                 # the disc faces
            plate_face(img, x, y, w, h, p['P'], name, salt=115)
            cx, cy = x + w // 2, y + h // 2
            put(img, cx, cy, rgb(shade(p['k'], 10)))
            put(img, cx - 1, cy, rgb(shade(p['K'], 8)))
            put(img, cx, cy - 1, rgb(shade(p['K'], 8)))
            put(img, cx - 2, cy - 2, shade(p['T'], 30))
            continue
        fill_rect(img, x, y, x + w, y + h, rgb(shade(p['p'], lit(name))), salt=115, grain=3)


def mc_cable(img, faces, p):
    """The wound cable: dark turns side by side, each a lit crest over a shadow."""
    cable = (46, 48, 54)
    for name, (x, y, w, h) in faces.items():
        for xx in range(w):
            for yy in range(h):
                turn = xx % 2
                put(img, x + xx, y + yy, shade(cable, (14 if turn == 0 else -12) + lit(name) + (yy % 3 - 1)))


METAL_CLAN_GREAVES = {
    'slot': 'leggings', 'texture': (64, 64),
    'boxes': [('waist', 'body', (-4, 7, -2), (8, 5, 4), 0.4, False, mc_waist)] + paired(
        ('trousers_r', 'right_leg', (-2, 0, -2), (4, 12, 4), 0.3, False, mc_trousers),
    ) + [
        # the cable spool on the outside of the right thigh: two grey flanges, dark wound cable between
        ('spool_in', 'right_leg', (-3.5, 0.8, -2.5), (1, 5, 5), 0.0, False, mc_flange),
        ('spool_core', 'right_leg', (-5.5, 1.3, -2), (2, 4, 4), 0.0, False, mc_cable),
        ('spool_out', 'right_leg', (-6.5, 0.8, -2.5), (1, 5, 5), 0.0, False, mc_flange),
    ],
}


METAL_CLAN_PLATE = {
    'slot': 'chestplate', 'texture': (128, 64),
    'boxes': [
        ('suit', 'body', (-4.5, 0, -2.5), (9, 12, 5), 0.2, False, mc_suit),
        ('plate', 'body', (-5, 0.4, -3), (10, 7, 6), 0.05, False, mc_plate),
        ('belt', 'body', (-5, 8.6, -3), (10, 2, 6), 0.2, False, mc_belt),
        ('collar', 'body', (-4.5, -1.6, -4.5), (9, 2, 9), 0.05, False, mc_collar),
    ] + paired(
        ('sleeve_r', 'right_arm', (-3, -2, -2), (4, 12, 4), 0.45, False, mc_sleeve),
        ('shoulder1_r', 'right_arm', (-3.9, -2.6, -3), (6, 2, 6), 0.08, False, mc_shoulder),
        ('shoulder2_r', 'right_arm', (-4.4, -0.8, -3.5), (5, 2, 7), 0.12, False, mc_shoulder),
        ('bracelet1_r', 'right_arm', (-3.5, 6.4, -2.5), (5, 1, 5), 0.15, False, mc_bracelet),
        ('bracelet2_r', 'right_arm', (-3.5, 8.2, -2.5), (5, 1, 5), 0.15, False, mc_bracelet),
    ),
}

ARMY_CUIRASS = army_cuirass_style(heavy=False)
ARMY_CUIRASS_HEAVY = army_cuirass_style(heavy=True)
ARMY_CUIRASS_OMASHU = omashu_cuirass_style()
ARMY_CUIRASS_ROYAL = army_cuirass_royal_style()
ARMY_TASSETS = army_tassets_style(barefoot=True, heavy=False)
ARMY_TASSETS_HEAVY = army_tassets_style(barefoot=False, heavy=True)

# style name -> definition
GARMENTS = {
    'sandbender_hood': SANDBENDER_HOOD,
    'sandbender_robe': SANDBENDER_ROBE,
    'army_cuirass': ARMY_CUIRASS,
    'army_cuirass_heavy': ARMY_CUIRASS_HEAVY,
    'army_cuirass_omashu': ARMY_CUIRASS_OMASHU,
    'army_cuirass_royal': ARMY_CUIRASS_ROYAL,
    'royal_guard_helm': ROYAL_GUARD_HELM,
    'army_tassets': ARMY_TASSETS,
    'army_tassets_heavy': ARMY_TASSETS_HEAVY,
    'army_boots': ARMY_BOOTS,
    'dai_li_robe': DAI_LI_ROBE,
    'kyoshi_armor': KYOSHI_ARMOR,
    'farmer_tunic': FARMER_TUNIC,
    'farmer_trousers': FARMER_TROUSERS,
    'straw_sandals': STRAW_SANDALS,
    'metal_clan_plate': METAL_CLAN_PLATE,
    'metal_clan_cap': METAL_CLAN_CAP,
    'metal_clan_greaves': METAL_CLAN_GREAVES,
}

# (material, piece) -> garment style
GARMENT_FOR = {
    ('si_wong_sandbender', 'helmet'): 'sandbender_hood',
    ('si_wong_sandbender', 'chestplate'): 'sandbender_robe',
    # the army: light cuirass and rolled trousers for the bending troops (barefoot), the heavy
    # cuirass (three-tier pauldrons), full trousers and boots for nonbenders and officers; the
    # Royal Guard are benders in the heavy cuirass
    ('earth_army_bender', 'chestplate'): 'army_cuirass',
    ('earth_army_bender', 'leggings'): 'army_tassets',
    ('omashu_leaf_green', 'chestplate'): 'army_cuirass_omashu',
    ('omashu_leaf_green', 'leggings'): 'army_tassets',
    ('ba_sing_se_mixed', 'chestplate'): 'army_cuirass',
    ('ba_sing_se_mixed', 'leggings'): 'army_tassets',
    ('royal_earthbender_guard', 'helmet'): 'royal_guard_helm',
    ('royal_earthbender_guard', 'chestplate'): 'army_cuirass_royal',
    ('royal_earthbender_guard', 'leggings'): 'army_tassets',
    ('earth_army_nonbender', 'chestplate'): 'army_cuirass_heavy',
    ('earth_army_nonbender', 'leggings'): 'army_tassets_heavy',
    ('earth_army_nonbender', 'boots'): 'army_boots',
    ('earth_officer', 'chestplate'): 'army_cuirass_heavy',
    ('earth_officer', 'leggings'): 'army_tassets_heavy',
    ('earth_officer', 'boots'): 'army_boots',
    ('dai_li', 'chestplate'): 'dai_li_robe',
    ('kyoshi_warrior', 'chestplate'): 'kyoshi_armor',
    ('earth_farmer', 'chestplate'): 'farmer_tunic',
    ('earth_farmer', 'leggings'): 'farmer_trousers',
    ('earth_farmer', 'boots'): 'straw_sandals',
    ('metal_clan', 'helmet'): 'metal_clan_cap',
    ('metal_clan', 'chestplate'): 'metal_clan_plate',
    ('metal_clan', 'leggings'): 'metal_clan_greaves',
}
