"""Tile screenshots into one evidence JPEG (width <= 1600, quality 80).

    python3 build_scripts/water/photo_sheet.py OUT.jpg a.png b.png ...
"""
import sys

from PIL import Image

out, paths = sys.argv[1], sys.argv[2:]
ims = [Image.open(p).convert("RGB") for p in paths]
cols = 2 if len(ims) > 1 else 1
w = 1600 // cols
tiles = [im.resize((w, int(im.height * w / im.width))) for im in ims]
h = max(t.height for t in tiles)
rows = (len(tiles) + cols - 1) // cols
sheet = Image.new("RGB", (w * cols, h * rows), (0, 0, 0))
for i, t in enumerate(tiles):
    sheet.paste(t, ((i % cols) * w, (i // cols) * h))
sheet.save(out, quality=80)
