#!/usr/bin/env python3
"""Contact sheet of the generated NPC skins.

For each skin: flattened front view, back view, right-side view and the head
top, with overlay layers composited over the base layer.

Run:  python3 build_scripts/npc/preview_npc_skins.py
Writes docs/superpowers/evidence/npc/skins_contact.jpg
"""
import os
import sys

from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
SKIN_DIR = os.path.join(ROOT, "src/main/resources/assets/avatarbending/textures/entity/npc")
OUT = os.path.join(ROOT, "docs/superpowers/evidence/npc/skins_contact.jpg")

PARTS = {
    "head": ((0, 0), (32, 0), (8, 8, 8)),
    "body": ((16, 16), (16, 32), (8, 12, 4)),
    "rarm": ((40, 16), (40, 32), (4, 12, 4)),
    "larm": ((32, 48), (48, 48), (4, 12, 4)),
    "rleg": ((0, 16), (0, 32), (4, 12, 4)),
    "lleg": ((16, 48), (0, 48), (4, 12, 4)),
}


def face_rect(u, v, w, h, d, face):
    return {
        "top": (u + d, v, w, d),
        "bottom": (u + d + w, v, w, d),
        "right": (u, v + d, d, h),
        "front": (u + d, v + d, w, h),
        "left": (u + d + w, v + d, d, h),
        "back": (u + 2 * d + w, v + d, w, h),
    }[face]


def face_img(skin, part, face):
    (bu, bv), (ou, ov), (w, h, d) = PARTS[part]
    out = None
    for (u, v) in ((bu, bv), (ou, ov)):
        x, y, fw, fh = face_rect(u, v, w, h, d, face)
        crop = skin.crop((x, y, x + fw, y + fh))
        if out is None:
            out = Image.new("RGBA", crop.size, (0, 0, 0, 0))
        out = Image.alpha_composite(out, crop)
    return out


def figure(skin, view):
    """16x32 (front/back) or 8x32 (side) flattened figure."""
    if view == "side":
        img = Image.new("RGBA", (8, 32), (0, 0, 0, 0))
        img.alpha_composite(face_img(skin, "head", "right"), (0, 0))
        img.alpha_composite(face_img(skin, "rleg", "right"), (2, 20))
        img.alpha_composite(face_img(skin, "body", "right"), (2, 8))
        img.alpha_composite(face_img(skin, "rarm", "right"), (2, 8))
        return img
    img = Image.new("RGBA", (16, 32), (0, 0, 0, 0))
    f = view
    left_arm, right_arm = ("rarm", "larm") if view == "front" else ("larm", "rarm")
    left_leg, right_leg = ("rleg", "lleg") if view == "front" else ("lleg", "rleg")
    img.alpha_composite(face_img(skin, "head", f), (4, 0))
    img.alpha_composite(face_img(skin, "body", f), (4, 8))
    img.alpha_composite(face_img(skin, left_arm, f), (0, 8))
    img.alpha_composite(face_img(skin, right_arm, f), (12, 8))
    img.alpha_composite(face_img(skin, left_leg, f), (4, 20))
    img.alpha_composite(face_img(skin, right_leg, f), (8, 20))
    return img


def font(size):
    try:
        return ImageFont.load_default(size=size)
    except TypeError:
        return ImageFont.load_default()


def main():
    names = sorted(n[:-4] for n in os.listdir(SKIN_DIR) if n.endswith(".png"))
    if len(sys.argv) > 1:
        names = [n for n in names if any(a in n for a in sys.argv[1:])]
    S = 8
    cell_w = (16 + 16 + 8 + 8) * S + 4 * 10  # front, back, side, head-top
    cell_h = 32 * S + 34
    cols = max(1, min(len(names), 1600 // cell_w))
    rows = (len(names) + cols - 1) // cols
    sheet = Image.new("RGB", (cols * cell_w, rows * cell_h), (58, 62, 70))
    draw = ImageDraw.Draw(sheet)
    fnt = font(18)
    small = font(12)
    for i, name in enumerate(names):
        skin = Image.open(os.path.join(SKIN_DIR, name + ".png")).convert("RGBA")
        cx, cy = (i % cols) * cell_w, (i // cols) * cell_h
        draw.rectangle([cx + 2, cy + 2, cx + cell_w - 3, cy + cell_h - 3], fill=(72, 78, 88))
        draw.text((cx + 10, cy + 6), name, fill=(240, 240, 240), font=fnt)
        x = cx + 10
        y = cy + 30
        for view in ("front", "back", "side"):
            fig = figure(skin, view)
            fig = fig.resize((fig.width * S, fig.height * S), Image.NEAREST)
            sheet.paste(fig, (x, y), fig)
            draw.text((x, y + 32 * S - 14), view, fill=(200, 200, 200), font=small)
            x += fig.width + 10
        top = face_img(skin, "head", "top")
        top = top.resize((8 * S, 8 * S), Image.NEAREST)
        sheet.paste(top, (x, y), top)
        draw.text((x, y + 8 * S + 2), "head top", fill=(200, 200, 200), font=small)
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    out = OUT if len(sys.argv) == 1 else os.environ.get("PREVIEW_OUT", OUT)
    if sheet.width > 1600:
        sheet = sheet.resize((1600, int(sheet.height * 1600 / sheet.width)), Image.LANCZOS)
    sheet.save(out, quality=80)
    print("wrote", out, sheet.size)


if __name__ == "__main__":
    main()
