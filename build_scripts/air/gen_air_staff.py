"""Pillow textures + item models for the airbender staff, the mechanist's glider (closed and open)
and the metal fans (Air spec section 3 "Construction", line 160, line 389).

    python build_scripts/air/gen_air_staff.py

Airbender staff: pale, hollow light-wood shaft; two diamond-shaped pieces at the quarters holding
brass rods (the only metal, and it reads as metal); four wax-surfaced fabric wings (orange into
yellow) each on four bold dark-red spars: two large central lift wings and two small base
stabilisers. Closed, the wings fold flush along the shaft as banded orange bundles.
Mechanist's glider: rounded grey-steel shaft, blue rectangular wings, handle bars.
Metal fans: a pair of dark steel war fans, blades spread, pivot rivets and wrapped grips.

All art is drawn pixel by pixel from the palettes below (dark outline + 3-4 shade ramps), in the
same outlined style as the fire weapons. Open-glider textures are 32x32 so the wing spars read.
"""
import json
import math
import os
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending')
TEX_ITEM = os.path.join(ASSETS, 'textures', 'item')
MODEL_ITEM = os.path.join(ASSETS, 'models', 'item')

CLEAR = (0, 0, 0, 0)
OUTLINE = (38, 24, 20, 255)
# pale monk-carved wood
WOOD_HI = (244, 228, 188, 255)
WOOD = (222, 196, 146, 255)
WOOD_SH = (184, 148, 100, 255)
WOOD_DK = (130, 94, 58, 255)
# wax-surfaced wing fabric, orange into yellow, on dark red-brown spars
FAB_HI = (255, 222, 104, 255)
FAB = (248, 172, 54, 255)
FAB_SH = (226, 112, 38, 255)
FAB_DK = (186, 70, 30, 255)
RIB = (120, 34, 24, 255)
RIB_HI = (156, 52, 32, 255)
# brass hinge rods
BRASS_HI = (255, 236, 150, 255)
BRASS = (224, 176, 62, 255)
BRASS_SH = (160, 112, 32, 255)
# mechanist's glider
MSTEEL_HI = (190, 196, 200, 255)
MSTEEL = (140, 146, 152, 255)
MSTEEL_SH = (96, 100, 108, 255)
MBLUE_HI = (120, 170, 236, 255)
MBLUE = (64, 116, 204, 255)
MBLUE_SH = (40, 76, 150, 255)
MBLUE_DK = (26, 46, 96, 255)
# dark war-fan steel
STEEL_GLINT = (214, 222, 232, 255)
STEEL_HI = (146, 156, 172, 255)
STEEL = (106, 114, 130, 255)
STEEL_SH = (78, 84, 100, 255)
STEEL_DK = (40, 44, 56, 255)
GRIP = (110, 34, 30, 255)
GRIP_HI = (156, 56, 44, 255)


def canvas(size=16):
    return Image.new('RGBA', (size, size), CLEAR)


def outline(img, color=OUTLINE):
    """Give every opaque region a 1px outline (4-neighbourhood), drawn on transparent pixels."""
    src = img.copy()
    w, h = img.size
    for y in range(h):
        for x in range(w):
            if src.getpixel((x, y))[3]:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if 0 <= nx < w and 0 <= ny < h and src.getpixel((nx, ny))[3] and src.getpixel((nx, ny)) != color:
                    img.putpixel((x, y), color)
                    break
    return img


# ---------------------------------------------------------------------------------------------
# Closed airbender staff (16x16): diagonal, butt at the lower left, lift wings folded at the top.
# t runs along the staff (x - y), w across it (x + y - 15); the shaft is w in {0, 1}.
# ---------------------------------------------------------------------------------------------
def diag_staff(zone_of, t_min=-12, t_max=12):
    img = canvas()
    for y in range(16):
        for x in range(16):
            t, w = x - y, x + y - 15
            if t < t_min or t > t_max:
                continue
            c = zone_of(t, w)
            if c:
                img.putpixel((x, y), c)
    return outline(img)


def staff_closed():
    """Uniform 2px shaft (pale wood, lit on the upper-left), the folded wings showing as flush
    orange bands crossed by the bold dark-red spars, brass diamonds at the quarters."""
    def zone(t, w):
        if w in (-1, 2) and (-5 <= t <= -4 or 4 <= t <= 9):   # folded wing edges, flush-ish
            return FAB_HI if w == -1 else FAB_DK
        if w not in (0, 1):
            return None
        lit = w == 0
        if t <= -11:                                   # butt
            return WOOD if lit else WOOD_DK
        if t in (-7, 2):                               # diamond pieces + brass rods
            return BRASS_HI if lit else BRASS_SH
        if -6 <= t <= -3:                              # folded stabilisers
            if t in (-6, -3):
                return RIB_HI if lit else RIB
            return FAB_HI if lit else FAB_SH
        if 3 <= t <= 10:                               # folded lift wings
            if t in (3, 6, 10):
                return RIB_HI if lit else RIB
            return FAB_HI if lit else (FAB if t % 2 else FAB_SH)
        if t >= 12:                                    # top cap
            return WOOD if lit else WOOD_DK
        return WOOD_HI if lit else WOOD_SH
    img = diag_staff(zone)
    # the diamond pieces stand proud of the shaft: one brass pixel either side
    for t in (-7, 2):
        for w, c in ((-1, BRASS), (2, BRASS_SH)):
            x2, y2 = t + w + 15, w + 15 - t
            if x2 % 2 == 0 and y2 % 2 == 0:
                img.putpixel((x2 // 2, y2 // 2), c)
    return img


# ---------------------------------------------------------------------------------------------
# Open gliders (32x32, seen from below): vertical shaft, lift wings up top, stabilisers below.
# ---------------------------------------------------------------------------------------------
def fan_wing(img, hinge, side, length, spread_from, spread_to, spars=4, scallop=True,
             ramp=(FAB_HI, FAB, FAB_SH, FAB_DK), rib=RIB):
    """A fabric wing on `spars` thin spars radiating from `hinge`, the fabric sagging between
    them (scalloped trailing edge). Angles in degrees from straight up, mirrored by `side`."""
    hx, hy = hinge
    w, h = img.size
    a0, a1 = math.radians(spread_from), math.radians(spread_to)
    spar_angles = [a0 + (a1 - a0) * i / (spars - 1) for i in range(spars)]
    for y in range(h):
        for x in range(w):
            dx, dy = (x + 0.5 - hx) * side, (y + 0.5 - hy)
            r = math.hypot(dx, dy)
            if r < 0.5:
                continue
            ang = math.atan2(dx, -dy)  # 0 = up, +90 = outward
            if not (a0 - 0.02 <= ang <= a1 + 0.02):
                continue
            # distance to the nearest spar, as a fraction of the gap: scallop the edge
            gap = (a1 - a0) / (spars - 1)
            k = min(range(spars), key=lambda i: abs(ang - spar_angles[i]))
            frac = abs(ang - spar_angles[k]) / gap  # 0 on a spar, 0.5 mid-panel
            reach = length * (1 - (0.42 * frac * frac if scallop else 0))
            if r > reach:
                continue
            # bold spar: within ~0.6px of a spar line
            if abs(ang - spar_angles[k]) * r < 0.85 and r > 1.2:
                img.putpixel((x, y), rib if k else RIB_HI)
                continue
            # shading: lit near the leading spar / root, darker toward the trailing edge
            u = (ang - a0) / (a1 - a0)
            v = r / length
            s = 0.55 * u + 0.45 * v + 0.25 * frac
            c = ramp[0] if s < 0.38 else ramp[1] if s < 0.62 else ramp[2] if s < 0.82 else ramp[3]
            img.putpixel((x, y), c)


def vertical_shaft(img, x0, y0, y1, ramp=(WOOD_HI, WOOD, WOOD_SH), cap=WOOD_DK):
    for y in range(y0, y1 + 1):
        img.putpixel((x0, y), ramp[0])
        img.putpixel((x0 + 1, y), ramp[1])
        if y in (y0, y1):
            img.putpixel((x0, y), ramp[1])
            img.putpixel((x0 + 1, y), cap)
    return img


def brass_diamond(img, cx, cy):
    for (x, y, c) in ((cx, cy - 2, BRASS_HI), (cx + 1, cy - 2, BRASS),
                      (cx - 1, cy - 1, BRASS_HI), (cx, cy - 1, BRASS_HI), (cx + 1, cy - 1, BRASS), (cx + 2, cy - 1, BRASS_SH),
                      (cx - 1, cy, BRASS), (cx, cy, BRASS_HI), (cx + 1, cy, BRASS_SH), (cx + 2, cy, BRASS_SH),
                      (cx, cy + 1, BRASS), (cx + 1, cy + 1, BRASS_SH)):
        img.putpixel((x, y), c)


def staff_open():
    img = canvas(32)
    for side in (-1, 1):
        fan_wing(img, (16, 8.5), side, 15.0, 68, 142)     # lift wings
        fan_wing(img, (16, 24.5), side, 8.0, 76, 150)     # stabilisers
    vertical_shaft(img, 15, 0, 31)
    brass_diamond(img, 15, 9)
    brass_diamond(img, 15, 25)
    return outline(img)


def mechanist_closed():
    def zone(t, w):
        shaft = w in (0, 1)
        if 2 <= t <= 9 and w in (-1, 0, 1, 2):              # folded blue panels
            if t in (2, 9):
                return MBLUE_DK
            return {-1: MBLUE_HI, 0: MBLUE, 1: MBLUE_SH, 2: MBLUE_DK}[w]
        if t in (-3, -2) and w in (-2, -1, 2, 3):          # the handle bar
            return MSTEEL_HI if w < 0 else MSTEEL_SH
        if shaft:
            return MSTEEL_HI if w == 0 else MSTEEL
        return None
    return diag_staff(zone)


def rect_wing(img, x0, y0, x1, y1):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            edge = y in (y0, y1) or x in (x0, x1)
            c = MBLUE_DK if edge else (MBLUE_HI if y - y0 < 2 else MBLUE if (y - y0) < (y1 - y0) * 0.7 else MBLUE_SH)
            if not edge and (x - x0) % 4 == 0:
                c = MSTEEL_SH  # riveted ribs
            img.putpixel((x, y), c)


def mechanist_open():
    img = canvas(32)
    rect_wing(img, 2, 5, 14, 14)
    rect_wing(img, 17, 5, 29, 14)
    rect_wing(img, 8, 23, 14, 27)
    rect_wing(img, 17, 23, 23, 27)
    vertical_shaft(img, 15, 0, 31, ramp=(MSTEEL_HI, MSTEEL, MSTEEL_SH), cap=MSTEEL_SH)
    for x in range(11, 21):                                  # handle bars
        if x in (15, 16):
            continue
        img.putpixel((x, 18), MSTEEL_HI)
        img.putpixel((x, 19), MSTEEL_SH)
    return outline(img)


def war_fan(pivot, toward_deg, half_spread_deg, radius, blades, ramp, plate=1.8):
    """One spread war fan on its own outlined layer: a solid steel guard plate round the pivot,
    then broad blades alternating lit and unlit (the pleats), each ending in a point with a honed
    bright edge; a wrapped grip and a brass rivet at the pivot."""
    lit, unlit, edge, base = ramp
    img = canvas()
    px, py = pivot
    centre = math.radians(toward_deg)
    half = math.radians(half_spread_deg)
    step = 2 * half / blades
    for y in range(16):
        for x in range(16):
            dx, dy = x + 0.5 - px, y + 0.5 - py
            r = math.hypot(dx, dy)
            ang = math.atan2(dx, -dy) - centre
            ang = (ang + math.pi) % (2 * math.pi) - math.pi
            if abs(ang) > half + 0.08 or r > radius:
                continue
            pos = min(blades - 1e-6, max(0.0, (ang + half) / step))
            i, f = int(pos), pos - int(pos)
            if r > radius - 1.8 * abs(f - 0.5) * 2:              # notch between the blade points
                continue
            if r < plate:
                c = base
            elif r > radius - 1.4 and abs(f - 0.5) < 0.3:
                c = edge
            else:
                c = lit if i % 2 == 0 else unlit
            img.putpixel((x, y), c)
    # grip, running from the pivot away from the blades
    gx, gy = -math.sin(centre), math.cos(centre)
    for k in range(1, 4):
        x, y = int(math.floor(px + gx * k)), int(math.floor(py + gy * k))
        if 0 <= x < 16 and 0 <= y < 16:
            img.putpixel((x, y), GRIP_HI if k == 1 else GRIP)
    img.putpixel((int(math.floor(px)), int(math.floor(py))), BRASS_HI)   # pivot rivet
    return outline(img)


def metal_fans():
    back = war_fan((6.0, 12.0), -12, 60, 8.0, 6, (STEEL, STEEL_DK, STEEL_HI, STEEL_SH))       # behind
    front = war_fan((9.0, 13.5), 8, 60, 8.5, 6, (STEEL_HI, STEEL_SH, STEEL_GLINT, STEEL))     # in front
    back.alpha_composite(front)
    return back


def model(name, parent, extra=None):
    body = {'parent': parent, 'textures': {'layer0': 'avatarbending:item/' + name}}
    if extra:
        body.update(extra)
    with open(os.path.join(MODEL_ITEM, name + '.json'), 'w', encoding='utf-8', newline='\n') as fh:
        json.dump(body, fh, indent=2)
        fh.write('\n')


# Open gliders are held overhead in the hanging pose (Task 11): both arms straight up
# (xRot = pi, roll 0.2 rad outward, client/air GliderPoseRenderer and the air_glider_glide clip).
# Derived through ItemInHandLayer's hand transform so that the glider lies flat about 11 px above the
# shoulders, centred over the head, staff pointing forward, the lift wings above the fists. The left
# hand uses the same values: ItemTransform.apply mirrors them for the left hand itself.
_OPEN_HELD = {'rotation': [0, -11.5, 180], 'translation': [-3.2, 4, -4.2], 'scale': [2.0, 2.0, 2.0]}
OPEN_DISPLAY = {'display': {'thirdperson_righthand': _OPEN_HELD, 'thirdperson_lefthand': _OPEN_HELD}}


def main():
    os.makedirs(TEX_ITEM, exist_ok=True)
    os.makedirs(MODEL_ITEM, exist_ok=True)
    for name, img in (('airbender_staff', staff_closed()), ('airbender_staff_open', staff_open()),
                      ('mechanist_glider', mechanist_closed()), ('mechanist_glider_open', mechanist_open()),
                      ('metal_fans', metal_fans())):
        img.save(os.path.join(TEX_ITEM, name + '.png'))
    for base in ('airbender_staff', 'mechanist_glider'):
        model(base, 'minecraft:item/handheld', {'overrides': [
            {'predicate': {'avatarbending:open': 1}, 'model': 'avatarbending:item/' + base + '_open'}]})
        model(base + '_open', 'minecraft:item/handheld', OPEN_DISPLAY)
    model('metal_fans', 'minecraft:item/generated')
    print('wrote 5 textures and 5 models')


if __name__ == '__main__':
    main()
