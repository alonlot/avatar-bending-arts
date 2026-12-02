"""Original 16x16 textures and item models for the Fire Days festival goods, the two daggers and the chili.

    python build_scripts/generate_fire_festival_textures.py
"""
import json
import os
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending')
OUT = os.path.join(ASSETS, 'textures', 'item')
MODELS = os.path.join(ASSETS, 'models', 'item')

# Same palette as generate_fire_item_textures.py
GOLD = (232, 185, 35, 255)
GOLD_DARK = (168, 128, 18, 255)
EMBER = (216, 68, 30, 255)
EMBER_DARK = (150, 40, 14, 255)
RED = (168, 32, 28, 255)
BLACK = (26, 22, 20, 255)
PARCHMENT = (216, 201, 163, 255)
STEEL = (178, 184, 190, 255)
STEEL_DARK = (96, 102, 110, 255)
DARK_BLADE = (62, 64, 72, 255)
POISON = (84, 140, 52, 255)
POISON_DARK = (48, 88, 30, 255)
PEARL = (244, 238, 224, 255)
PEARL_SHADE = (206, 196, 178, 255)
WHITE = (240, 236, 228, 255)
STEM = (70, 140, 50, 255)
STEM_DARK = (40, 92, 30, 255)
WOOD = (150, 104, 60, 255)


def canvas():
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    return img, ImageDraw.Draw(img)


def dagger(blade, blade_edge, grip, grip_dark, guard, pommel):
    """Diagonal dagger: grip bottom-left, point top-right (handheld model)."""
    img, d = canvas()
    # blade, (6,9) -> (13,2), two pixels wide with outline
    for i in range(8):
        x, y = 6 + i, 9 - i
        d.point((x, y), fill=blade)
        d.point((x + 1, y), fill=blade_edge)
        d.point((x, y - 1), fill=BLACK if i in (0, 7) else blade_edge)
    d.point((14, 1), fill=blade_edge)
    # guard, perpendicular at (5,10)
    d.line([(4, 9), (7, 12)], fill=guard, width=1)
    d.line([(4, 10), (7, 13)], fill=BLACK)
    # grip
    d.line([(3, 12), (5, 10)], fill=grip, width=1)
    d.line([(2, 13), (4, 11)], fill=grip_dark, width=1)
    d.point((2, 14), fill=pommel)
    d.point((1, 14), fill=BLACK)
    return img


def poison_knife():
    img = dagger(DARK_BLADE, STEEL_DARK, POISON, POISON_DARK, STEEL_DARK, POISON_DARK)
    d = ImageDraw.Draw(img)
    d.point((3, 12), fill=(150, 220, 90, 255))   # the compartment line
    d.point((4, 11), fill=BLACK)
    return img


def pearl_dagger():
    img = dagger(STEEL, WHITE, PEARL, PEARL_SHADE, GOLD, GOLD)
    d = ImageDraw.Draw(img)
    d.point((3, 12), fill=WHITE)
    d.point((4, 9), fill=GOLD_DARK)
    d.point((6, 12), fill=GOLD_DARK)
    return img


def kabuki_mask():
    img, d = canvas()
    d.ellipse([3, 1, 12, 14], fill=WHITE, outline=BLACK)
    d.line([(4, 5), (6, 4)], fill=RED)           # painted brows, angled up
    d.line([(9, 4), (11, 5)], fill=RED)
    d.rectangle([5, 6, 6, 6], fill=BLACK)         # eyes
    d.rectangle([9, 6, 10, 6], fill=BLACK)
    d.line([(7, 8), (8, 8)], fill=PEARL_SHADE)    # nose
    d.line([(6, 11), (9, 11)], fill=RED)          # mouth
    d.point((5, 10), fill=RED)
    d.point((10, 10), fill=RED)
    d.line([(3, 8), (3, 9)], fill=RED)            # cheek paint
    d.line([(12, 8), (12, 9)], fill=RED)
    return img


def paper_dragon():
    img, d = canvas()
    d.line([(2, 14), (7, 9)], fill=WOOD)          # stick
    d.line([(1, 15), (2, 14)], fill=BLACK)
    # head
    d.polygon([(7, 3), (12, 2), (14, 5), (12, 8), (8, 8)], fill=RED, outline=BLACK)
    d.point((11, 4), fill=GOLD)                   # eye
    d.line([(8, 2), (7, 0)], fill=GOLD)           # whiskers / horn
    d.line([(13, 6), (15, 7)], fill=GOLD)
    d.point((9, 6), fill=GOLD)
    # trailing body: wavy red-and-gold ribbon
    for i, (x, y) in enumerate([(6, 7), (5, 8), (4, 8), (3, 9)]):
        d.point((x, y), fill=GOLD if i % 2 else EMBER)
    d.line([(9, 9), (11, 11), (10, 13), (12, 15)], fill=EMBER)
    d.point((11, 12), fill=GOLD)
    return img


def fire_flakes():
    img, d = canvas()
    d.polygon([(2, 7), (13, 7), (8, 15)], fill=PARCHMENT, outline=BLACK)   # paper cone
    d.line([(5, 10), (10, 10)], fill=GOLD_DARK)
    for (x, y, c) in [(3, 5, EMBER), (5, 3, GOLD), (7, 5, RED), (9, 2, EMBER), (10, 5, GOLD),
                      (12, 4, EMBER), (6, 6, EMBER), (8, 3, RED), (11, 6, GOLD), (4, 6, GOLD)]:
        d.rectangle([x, y, x + 1, y], fill=c)
    return img


def chili():
    img, d = canvas()
    d.polygon([(4, 6), (11, 5), (13, 9), (8, 14), (3, 15), (5, 11)], fill=RED, outline=EMBER_DARK)
    d.line([(6, 8), (9, 7)], fill=EMBER)          # highlight
    d.line([(4, 6), (9, 3)], fill=STEM, width=2)  # green stem and cap
    d.point((10, 2), fill=STEM_DARK)
    d.point((11, 5), fill=STEM)
    return img


def save(name, img, handheld=False):
    img.save(os.path.join(OUT, name + '.png'))
    parent = 'minecraft:item/handheld' if handheld else 'minecraft:item/generated'
    with open(os.path.join(MODELS, name + '.json'), 'w', encoding='utf-8') as fh:
        json.dump({'parent': parent, 'textures': {'layer0': 'avatarbending:item/' + name}}, fh, indent=2)
        fh.write('\n')


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(MODELS, exist_ok=True)
    save('poison_knife', poison_knife(), True)
    save('pearl_handled_dagger', pearl_dagger(), True)
    save('kabuki_mask', kabuki_mask())
    save('paper_dragon', paper_dragon())
    save('fire_flakes', fire_flakes())
    save('chili', chili())
    print('wrote 6 festival textures/models')


if __name__ == '__main__':
    main()
