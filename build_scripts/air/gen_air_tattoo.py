"""Pillow overlays on the 64x64 player skin layout: the Air Nomad arrow tattoos, wide and slim
arms (Air spec lines 219-224, ruling R-TATTOO; ruling R-HEAD: light blue only, never a skin colour).

    python build_scripts/air/gen_air_tattoo.py

Five arrows. The primary one starts at the base of the spine, runs up the back, up the back of
the head and over the crown, and its arrowhead lies on the crown and forehead with the tip
between the eyebrows. One runs over each shoulder and down the outside of each arm to an
arrowhead on the back of the hand (arms hang palm-in, so the back of the hand is the outer
face). One runs down the outside of each leg to an arrowhead wrapping over the top of the foot.

Box UV (u, v, w, h, d): the four side faces sit side by side from (u, v+d) in the order
right | front | left | back (a ring: the back face's last column touches the right face's first),
"right" being the player's right. Top face at (u+d, v), w x d: its LAST row touches the front
face, its first row the back face, and its first column is the player's right side.
"""
import os
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending', 'textures', 'entity', 'air')

BLUE = (104, 186, 238, 255)       # the light-blue arrows

HEAD = (0, 0, 8, 8, 8)
BODY = (16, 16, 8, 12, 4)
R_LEG = (0, 16, 4, 12, 4)
L_LEG = (16, 48, 4, 12, 4)


def arm_boxes(slim):
    w = 3 if slim else 4
    return (40, 16, w, 12, 4), (32, 48, w, 12, 4)


class Box:
    def __init__(self, img, box):
        self.img = img
        self.u, self.v, self.w, self.h, self.d = box

    @property
    def ring(self):
        return 2 * (self.w + self.d)

    def side(self, ring_x, row):
        """Paint one pixel of the side ring (wraps around the box)."""
        x = self.u + ring_x % self.ring
        self.img.putpixel((x, self.v + self.d + row), BLUE)

    def span(self, centre2, row, width):
        """Paint `width` pixels of a side-ring row centred on the seam left of ring column centre2."""
        start = centre2 - width // 2
        for i in range(width):
            self.side(start + i, row)

    def top(self, col, row):
        self.img.putpixel((self.u + self.d + col, self.v + row), BLUE)

    def top_span(self, row, first, last):
        for col in range(first, last + 1):
            self.top(col, row)

    # Ring column where each side face starts.
    def right(self):
        return 0

    def front(self):
        return self.d

    def left(self):
        return self.d + self.w

    def back(self):
        return 2 * self.d + self.w


# Limb arrowhead row widths from its base to its tip, centred on the outer face. A 4-wide face can
# only show "4 then 2", so the base wraps two pixels, then one, onto the front and back faces:
# from the side it reads as a pointed tip, from any three-quarter view as a triangle wrapping
# round the hand or foot. (Centred on the leg FRONT instead, the two feet's arrowheads touch and
# read as one band across both ankles.)
LIMB_HEAD = (8, 6, 4, 2)
# The primary arrowhead's rows on the face, from the hairline down to the tip between the brows.
FOREHEAD_POINT = (6, 4, 4, 2)


def primary_arrow(img):
    body = Box(img, BODY)
    head = Box(img, HEAD)
    spine = body.back() + body.w // 2
    for row in range(body.h):                 # base of the spine to the nape
        body.span(spine, row, 2)
    nape = head.back() + head.w // 2
    for row in range(head.h):                 # up the back of the head
        head.span(nape, row, 2)
    # Over the crown: shaft from the back edge, then the arrowhead's wide base on the crown.
    for row in range(0, 6):
        head.top_span(row, 3, 4)
    for row in (6, 7):
        head.top_span(row, 1, 6)
    # The point comes down the forehead and ends between the eyebrows (row 3 of the face).
    brow = head.front() + head.w // 2
    for row, width in enumerate(FOREHEAD_POINT):
        head.span(brow, row, width)


def limb_arrow(img, box, outer, shoulder=False):
    """Down the limb's outer side face ('right' or 'left'), arrowhead at the hand / foot end."""
    limb = Box(img, box)
    centre = (limb.right() if outer == 'right' else limb.left()) + limb.d // 2
    shaft_rows = limb.h - len(LIMB_HEAD)
    for row in range(shaft_rows):
        limb.span(centre, row, 2)
    # The tip is the last row: it reaches the knuckles / the toes.
    for i, width in enumerate(LIMB_HEAD):
        limb.span(centre, shaft_rows + i, width)
    if shoulder:
        # Over the top of the shoulder from the neck side to the outer edge, on the middle rows.
        for row in (1, 2):
            limb.top_span(row, 0, limb.w - 1)


def tattoo(slim):
    img = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    primary_arrow(img)
    right_arm, left_arm = arm_boxes(slim)
    limb_arrow(img, right_arm, 'right', shoulder=True)
    limb_arrow(img, left_arm, 'left', shoulder=True)
    limb_arrow(img, R_LEG, 'right')
    limb_arrow(img, L_LEG, 'left')
    return img


def main():
    os.makedirs(OUT, exist_ok=True)
    tattoo(False).save(os.path.join(OUT, 'arrow_tattoo_wide.png'))
    tattoo(True).save(os.path.join(OUT, 'arrow_tattoo_slim.png'))
    print('wrote 2 overlays to', OUT)


if __name__ == '__main__':
    main()
