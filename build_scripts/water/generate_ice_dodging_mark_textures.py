"""The three ice-dodging forehead marks (water spec 5 and 6): Mark of the Brave, Mark of the
Wise, Mark of the Trusted, painted in blue pigment on the forehead like the Water Tribe
coming-of-age marks.

    python3 build_scripts/water/generate_ice_dodging_mark_textures.py            # write textures
    python3 build_scripts/water/generate_ice_dodging_mark_textures.py --check    # asserts only
    python3 build_scripts/water/generate_ice_dodging_mark_textures.py --preview OUT.png   # 3 faces, x24

Each output is a 64x64 player-skin-layout texture that is transparent everywhere except the
forehead rows of the HAT layer's front face (u 40..47, v 8..15; the eyes sit on face rows 4-5, so
the paint uses rows 1..3 and leaves the hairline row bare). The client IceDodgingMarkLayer renders the player model's `hat` part
with this texture, so the paint sits on the slightly inflated hat shell and never z-fights the
skin's own face.

Three distinct symbols, two blues (deep pigment D, lighter wet highlight L):
  brave    a bold upward chevron with a tail   (an arrowhead: courage, pressing forward)
  wise     a lozenge with a bright heart        (a clear gem: insight and decisiveness)
  trusted  a T, a beam on its pillar            (a steady post: steadiness, bearing weight)
"""
import os
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending", "textures",
                   "entity", "water")
FACE_U, FACE_V = 40, 8      # the hat layer's front face

D = (30, 74, 186, 255)      # deep blue pigment
L = (110, 168, 240, 255)    # lighter wet highlight

# Face-relative rows (y 0..3, x 0..7). 'D' deep, 'L' light, '.' bare skin.
MARKS = {
    "brave": [
        "........",
        "...DD...",
        "..DLLD..",
        ".DD..DD.",
    ],
    "wise": [
        "........",
        "...DD...",
        "..DLLD..",
        "...DD...",
    ],
    "trusted": [
        "........",
        ".DDDDDD.",
        "...DD...",
        "...DD...",
    ],
}
PALETTE = {"D": D, "L": L}


def texture(mark):
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    for y, row in enumerate(MARKS[mark]):
        for x, ch in enumerate(row):
            if ch in PALETTE:
                img.putpixel((FACE_U + x, FACE_V + y), PALETTE[ch])
    return img


def check():
    shapes = [tuple(MARKS[m]) for m in MARKS]
    if len(set(shapes)) != 3:
        sys.exit("the three marks must be distinct")
    for m, rows in MARKS.items():
        if len(rows) != 4 or any(len(r) != 8 for r in rows):
            sys.exit("mark %s must be 8x4" % m)
        if sum(r.count("D") + r.count("L") for r in rows) < 8:
            sys.exit("mark %s is too faint to read" % m)
        img = texture(m)
        # nothing outside the hat front face may be painted
        for y in range(64):
            for x in range(64):
                if img.getpixel((x, y))[3] and not (FACE_U <= x < FACE_U + 8 and FACE_V <= y < FACE_V + 4):
                    sys.exit("mark %s paints outside the forehead at %d,%d" % (m, x, y))
    # pairwise differ in at least a third of the cells (readable apart at 8x4)
    names = list(MARKS)
    for i in range(3):
        for j in range(i + 1, 3):
            diff = sum(1 for a, b in zip("".join(MARKS[names[i]]), "".join(MARKS[names[j]])) if a != b)
            if diff < 6:
                sys.exit("%s and %s look too alike (%d cells differ)" % (names[i], names[j], diff))
    print("ice-dodging mark checks passed")


def preview(path):
    scale = 24
    skin = (226, 178, 134)
    hair = (62, 40, 28)
    w = 3 * 8 * scale + 4 * scale
    sheet = Image.new("RGB", (w, 8 * scale + 2 * scale), (24, 30, 44))
    for i, mark in enumerate(MARKS):
        face = Image.new("RGB", (8, 8), skin)
        for x in range(8):
            face.putpixel((x, 0), hair)
        for x in (1, 2, 5, 6):
            face.putpixel((x, 4), (255, 255, 255))
        for x in (2, 5):
            face.putpixel((x, 4), (60, 90, 160))
        for x in range(3, 5):
            face.putpixel((x, 5), (190, 130, 100))
        for x in range(2, 6):
            face.putpixel((x, 6), (150, 80, 70))
        tex = texture(mark)
        for y in range(4):
            for x in range(8):
                px = tex.getpixel((FACE_U + x, FACE_V + y))
                if px[3]:
                    face.putpixel((x, y), px[:3])
        sheet.paste(face.resize((8 * scale, 8 * scale), Image.NEAREST), (scale + i * (8 * scale + scale), scale))
    sheet.save(path)


def main():
    check()
    if "--check" in sys.argv:
        return
    if "--preview" in sys.argv:
        preview(sys.argv[sys.argv.index("--preview") + 1])
        return
    os.makedirs(OUT, exist_ok=True)
    for mark in MARKS:
        texture(mark).save(os.path.join(OUT, "ice_dodging_mark_%s.png" % mark))
    print("wrote %d ice-dodging mark textures" % len(MARKS))


if __name__ == "__main__":
    main()
