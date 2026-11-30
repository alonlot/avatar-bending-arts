"""Contact sheet of item icons for review: each icon at 8x on the inventory-slot grey plus 1x/2x.

    python3 build_scripts/water/preview_icons.py OUT.jpg name [name ...]
"""
import os
import sys

from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
TEX = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending", "textures", "item")


def main():
    out, names = sys.argv[1], sys.argv[2:]
    cols = min(6, len(names))
    rows = (len(names) + cols - 1) // cols
    cw, ch = 168, 196
    sheet = Image.new("RGB", (cols * cw, rows * ch), (139, 139, 139))
    d = ImageDraw.Draw(sheet)
    for i, n in enumerate(names):
        im = Image.open(os.path.join(TEX, n + ".png")).convert("RGBA")
        x, y = (i % cols) * cw, (i // cols) * ch
        sheet.paste(im.resize((128, 128), Image.NEAREST), (x + 4, y + 4), im.resize((128, 128), Image.NEAREST))
        sheet.paste(im, (x + 136, y + 8), im)
        im2 = im.resize((32, 32), Image.NEAREST)
        sheet.paste(im2, (x + 132, y + 30), im2)
        d.text((x + 4, y + 136), n, fill=(20, 20, 20))
    sheet.save(out, quality=85)


if __name__ == "__main__":
    main()
