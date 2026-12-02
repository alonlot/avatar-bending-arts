"""Contact sheet: python contact_sheet.py OUT.jpg COLUMNS DIR name[:label] ...  (cells scaled to fit 1600 px wide)."""
import sys
from PIL import Image, ImageDraw

out, cols, d = sys.argv[1], int(sys.argv[2]), sys.argv[3]
cells = [a.split(':', 1) if ':' in a else [a, a] for a in sys.argv[4:]]
cw = 1600 // cols
imgs = []
for name, label in cells:
    im = Image.open('%s/%s.png' % (d, name)).convert('RGB')
    im = im.resize((cw, int(im.height * cw / im.width)), Image.LANCZOS)
    imgs.append((im, label))
ch = max(i.height for i, _ in imgs)
rows = (len(imgs) + cols - 1) // cols
sheet = Image.new('RGB', (cw * cols, (ch + 18) * rows), (24, 24, 24))
dr = ImageDraw.Draw(sheet)
for k, (im, label) in enumerate(imgs):
    x, y = (k % cols) * cw, (k // cols) * (ch + 18)
    sheet.paste(im, (x, y + 18))
    dr.text((x + 6, y + 3), label, fill=(235, 235, 235))
sheet.save(out, quality=80)
