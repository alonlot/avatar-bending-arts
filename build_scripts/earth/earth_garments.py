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
from earth_pixels import fill_rect, hline, put, ramp, shade, vline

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

# style name -> definition
GARMENTS = {
    'sandbender_hood': SANDBENDER_HOOD,
    'sandbender_robe': SANDBENDER_ROBE,
}

# (material, piece) -> garment style
GARMENT_FOR = {
    ('si_wong_sandbender', 'helmet'): 'sandbender_hood',
    ('si_wong_sandbender', 'chestplate'): 'sandbender_robe',
}
