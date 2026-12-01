"""Spirit Oasis spring block art (Plan 2B Task 9): a small sacred pool, a pale stone basin rim with
moss and a glowing spirit-water surface (animated, 4 frames), plus its block model, blockstate and
item model. Original art, deterministic.

    python3 build_scripts/water/generate_spirit_spring_assets.py
"""
import json
import os
import random

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
RES = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending")
TEX = os.path.join(RES, "textures", "block")

STONE = [(150, 158, 166), (138, 147, 156), (124, 133, 144), (164, 172, 178)]
STONE_DARK = (88, 98, 112)
MORTAR = (96, 108, 120)
MOSS = [(70, 128, 72), (88, 150, 84), (52, 104, 62)]
MOSS_LIGHT = (128, 188, 112)
WATER = [(176, 226, 248), (160, 214, 246), (200, 240, 254), (142, 200, 240)]
WATER_GLOW = (240, 250, 255)
WATER_DEEP = (96, 156, 220)


def stone_tile(rng, moss_top=False, moss_bottom=0.0):
    """Cut stone bricks (2 courses of 8 px), each brick speckled; moss creeping over the top/bottom."""
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            course = y // 8
            off = 4 if course else 0
            seam_v = (x + off) % 8 == 0
            seam_h = y % 8 == 0
            if seam_h or seam_v:
                c = MORTAR
            else:
                c = rng.choice(STONE)
                if y % 8 == 1 or (x + off) % 8 == 1:   # top/left bevel catches the light
                    c = STONE[3]
                if y % 8 == 7 or (x + off) % 8 == 7:   # bottom/right bevel in shade
                    c = STONE[2]
            im.putpixel((x, y), c + (255,))
    # moss draping from the top edge, and growing from the bottom
    for x in range(16):
        depth = rng.choice([1, 2, 2, 3, 4]) if moss_top else 0
        for y in range(depth):
            im.putpixel((x, y), rng.choice(MOSS) + (255,))
        if moss_top and rng.random() < 0.35:
            im.putpixel((x, 0), MOSS_LIGHT + (255,))
        if moss_bottom:
            d = int(rng.random() * 16 * moss_bottom)
            for y in range(16 - d, 16):
                im.putpixel((x, y), rng.choice(MOSS) + (255,))
    for _ in range(5):   # a few chips
        x, y = rng.randrange(16), rng.randrange(16)
        im.putpixel((x, y), STONE_DARK + (255,))
    return im


def rim_top(rng):
    """Top of the basin rim: weathered slab with moss patches."""
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            c = rng.choice(STONE)
            im.putpixel((x, y), c + (255,))
    for _ in range(7):   # moss patches
        cx, cy = rng.randrange(16), rng.randrange(16)
        for dx in range(-2, 3):
            for dy in range(-1, 2):
                if abs(dx) + abs(dy) <= 2 and rng.random() < 0.8:
                    im.putpixel(((cx + dx) % 16, (cy + dy) % 16), rng.choice(MOSS) + (255,))
    for _ in range(10):
        im.putpixel((rng.randrange(16), rng.randrange(16)), MOSS_LIGHT + (255,))
    return im


def water_frames(rng, n=4):
    """Pale glowing water, rippling rings and drifting sparkles, as a vertical strip of n frames."""
    strip = Image.new("RGBA", (16, 16 * n))
    for f in range(n):
        for y in range(16):
            for x in range(16):
                import math
                v = math.sin((x + f * 4) * 0.7) + math.sin((y - f * 3) * 0.6 + x * 0.25)
                k = int((v + 2) / 4 * 3.99)
                strip.putpixel((x, f * 16 + y), WATER[k % 4] + (255,))
        # a bright rippling ring that drifts per frame, and a few sparkles
        cx, cy = 5 + f * 2, 10 - f
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - cx, (y - cy) * 1.3)
                if abs(d - (2 + f)) < 0.55:
                    strip.putpixel((x, f * 16 + y), WATER_GLOW + (255,))
        for i in range(4):
            sx, sy = (rng.randrange(16), rng.randrange(16))
            strip.putpixel((sx, f * 16 + sy), WATER_GLOW + (255,))
            if (sx + sy) % 2 == 0:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    px, py = sx + dx, sy + dy
                    if 0 <= px < 16 and 0 <= py < 16:
                        strip.putpixel((px, f * 16 + py), (214, 238, 252, 255))
    return strip


def write_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as fh:
        json.dump(obj, fh, indent=2)
        fh.write("\n")


def main():
    rng = random.Random(1337)
    os.makedirs(TEX, exist_ok=True)
    stone_tile(rng, moss_top=True, moss_bottom=0.0).save(os.path.join(TEX, "water_spirit_spring_side.png"))
    stone_tile(rng, moss_top=False, moss_bottom=0.35).save(os.path.join(TEX, "water_spirit_spring_base.png"))
    rim_top(rng).save(os.path.join(TEX, "water_spirit_spring_rim.png"))
    water_frames(rng).save(os.path.join(TEX, "water_spirit_spring_water.png"))
    write_json(os.path.join(TEX, "water_spirit_spring_water.png.mcmeta"), {"animation": {"frametime": 10, "interpolate": True}})

    def face(tex, uv=None):
        d = {"texture": "#" + tex}
        if uv:
            d["uv"] = uv
        return d

    def box(frm, to, side="side", up="rim"):
        sides = {k: face(side) for k in ("north", "south", "east", "west")}
        sides["up"] = face(up)
        sides["down"] = face("base")
        return {"from": frm, "to": to, "faces": sides}

    water = {"from": [2, 10, 2], "to": [14, 13, 14],
             "faces": {"up": face("water"), "north": face("water"), "south": face("water"),
                       "east": face("water"), "west": face("water")}}
    model = {
        "textures": {"particle": "avatarbending:block/water_spirit_spring_side",
                     "side": "avatarbending:block/water_spirit_spring_side",
                     "base": "avatarbending:block/water_spirit_spring_base",
                     "rim": "avatarbending:block/water_spirit_spring_rim",
                     "water": "avatarbending:block/water_spirit_spring_water"},
        "elements": [
            box([0, 0, 0], [16, 10, 16], side="base", up="base"),
            box([0, 10, 0], [16, 14, 2]),
            box([0, 10, 14], [16, 14, 16]),
            box([0, 10, 2], [2, 14, 14]),
            box([14, 10, 2], [16, 14, 14]),
            water,
        ],
    }
    write_json(os.path.join(RES, "models", "block", "spirit_oasis_spring.json"), model)
    write_json(os.path.join(RES, "blockstates", "spirit_oasis_spring.json"),
               {"variants": {"": {"model": "avatarbending:block/spirit_oasis_spring"}}})
    write_json(os.path.join(RES, "models", "item", "spirit_oasis_spring.json"),
               {"parent": "avatarbending:block/spirit_oasis_spring"})
    write_json(os.path.join(RES, "models", "item", "spirit_oasis_vial.json"),
               {"parent": "minecraft:item/generated", "textures": {"layer0": "avatarbending:item/spirit_oasis_vial"}})
    print("wrote spirit oasis spring assets")


if __name__ == "__main__":
    main()
