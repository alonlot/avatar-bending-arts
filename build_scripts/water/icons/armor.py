"""Inventory icons for the five Water Tribe armor sets (Plan 2B Task 3; drift D-13).

Each icon is a 16x16 pixel map (one character per pixel, legend per icon), shaded by the fixed
top-left light, fur pixels streaked into strands, then given the 1 px dark outline of every water
icon. The worn 64x32 sheets and the 20 item models come from generate_water_armor_textures.py.
"""
from pixelart import *  # noqa: F401,F403

FUR_C = (234, 230, 218)
PARKA_C = (52, 100, 176)
PARKA_D = (30, 62, 126)
PARKA_L = (112, 162, 222)
NAVY_C = (26, 40, 86)
NAVY_DEEP_C = (16, 24, 56)
NORTH_C = (24, 38, 84)
RED_C = (206, 34, 30)
BLACK_C = (22, 22, 28)
WHITE_C = (242, 244, 248)
GRAY_C = (130, 136, 146)
TUNIC_C = (62, 104, 168)
SKIN_C = (206, 158, 116)
HAIR_C = (58, 38, 24)
LEATHER_C = (122, 84, 52)
SEAL_C = (104, 88, 74)
SOLE_C = (70, 46, 28)
BONE_C = (232, 224, 198)
WOLF_C = (110, 122, 144)
WOLF_D = (70, 78, 98)
AMBER_C = (242, 192, 40)
EAR_C = (190, 144, 144)
ARMOR_C = (38, 72, 144)
LEAF_C = (86, 150, 52)
LEAF_D = (46, 96, 30)
LEAF_L = (150, 204, 90)
WOOD_C = (132, 90, 52)
WOOD_D = (88, 58, 30)
WRAP_C = (190, 164, 114)
VINE_C = (62, 120, 44)
CLOTH_C = (112, 84, 54)


def _noise(x, y, seed):
    n = (x * 374761393 + y * 668265263 + seed * 2147483647) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 65535.0


def draw(rows, legend, fur_keys="F", seed=1, light=0.42):
    """Paint a 16-row map. legend: char -> rgb. Fur chars get strand streaks."""
    assert len(rows) == 16 and all(len(r) == 16 for r in rows), [len(r) for r in rows]
    ic = Icon()
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch == ".":
                continue
            rgb = legend[ch]
            k = light * (0.5 - (x + 1.3 * y) / 34.0)
            if ch in fur_keys:
                k += (0.22, 0.0, -0.28)[(y + int(_noise(x, 0, seed) * 3)) % 3]
            ic.put(x, y, shade(rgb, max(-1.0, min(1.0, k))), ch)
    ic.outline()
    return ic.image()


# ---------------------------------------------------------------- Water Tribe parka
def parka_helmet():
    return draw([
        "......BBBB......",
        "....BBBBBBBB....",
        "...BBBBBBBBBB...",
        "..BBBFFFFFFBBB..",
        "..BBFFFFFFFFBB..",
        ".BBFFhhhhhhFFBB.",
        ".BBFFssssssFFBB.",
        ".BBFFsessesFFBB.",
        ".BBFFssssssFFBB.",
        ".BBFFFsmmsFFFBB.",
        "..BBFFFFFFFFBB..",
        "..BBBFFFFFFBBB..",
        ".BBBBBBBBBBBBBB.",
        ".BWLLWLLWLLWLWB.",
        "................",
        "................",
    ], {"B": PARKA_C, "F": FUR_C, "h": HAIR_C, "s": SKIN_C, "e": BLACK_C, "m": (150, 86, 66),
        "W": WHITE_C, "L": PARKA_L}, seed=2, light=0.35)


def parka_chestplate():
    return draw([
        "................",
        "...FFFF..FFFF...",
        "..BFFFFFFFFFFB..",
        ".BBBBFFFFFFBBBB.",
        ".BBBBBFBBFBBBBB.",
        ".BBBBBFBBFBBBBB.",
        ".BBB.BFBBFB.BBB.",
        ".BBB.BBBBBB.BBB.",
        ".DDD.DDDDDD.DDD.",
        ".WLW.LWWLLW.WLW.",
        ".LLL.LLLLLL.LLL.",
        ".FFF.BBBBBB.FFF.",
        ".....FFFFFF.....",
        "................",
        "................",
        "................",
    ], {"B": PARKA_C, "F": FUR_C, "D": PARKA_D, "W": WHITE_C, "L": PARKA_L}, seed=3)


def parka_leggings():
    return draw([
        "................",
        "...NNNNNNNNNN...",
        "...bbbbbbbbbb...",
        "...NNNNNNNNNN...",
        "...NNNNNNNNNN...",
        "...NNNN..NNNN...",
        "...NNNN..NNNN...",
        "...NNNN..NNNN...",
        "...NNNN..NNNN...",
        "...NNNN..NNNN...",
        "...NNNN..NNNN...",
        "...FFFF..FFFF...",
        "..FFFFF..FFFFF..",
        "................",
        "................",
        "................",
    ], {"N": NAVY_C, "b": LEATHER_C, "F": FUR_C}, seed=4, light=0.6)


def parka_boots():
    return draw([
        "................",
        "................",
        "................",
        "...FFFF...FFFF..",
        "...FFFF...FFFF..",
        "...SSSS...SSSS..",
        "...SsSS...SsSS..",
        "...SSSS...SSSS..",
        "..SSSSS..SSSSS..",
        ".SSSsSS.SSSsSS..",
        ".dddddd.dddddd..",
        "................",
        "................",
        "................",
        "................",
        "................",
    ], {"F": FUR_C, "S": SEAL_C, "s": shade(SEAL_C, 0.45), "d": SOLE_C}, seed=5)


# ---------------------------------------------------------------- Southern warrior
def southern_helmet():
    return draw([
        "................",
        "......hhhh......",
        "....hhhhhhhh....",
        "...hhhhhhhhhh...",
        "...hWWWKKWWWh...",
        "...KKKKKKKKKK...",
        "...KeeKKKKeeK...",
        "...WKKssssKKW...",
        "...WWssssssWW...",
        "...sWssmmssWs...",
        "...ssssssssss...",
        "....ssssssss....",
        ".....ssssss.....",
        "................",
        "................",
        "................",
    ], {"h": HAIR_C, "W": WHITE_C, "K": BLACK_C, "e": (236, 236, 236), "s": SKIN_C, "m": (150, 86, 66)},
        seed=6, light=0.3)


def southern_chestplate():
    return draw([
        "................",
        "...TTTT..TTTT...",
        "..TTTTNNNNTTTT..",
        ".TTTTTTNNTTTTTT.",
        ".TTTTTTTTTTTTTT.",
        ".TTT.TTTTTT.TTT.",
        ".TTT.TTTTTT.TTT.",
        ".GGG.bboobb.GGG.",
        ".GWG.TTTTTT.GWG.",
        ".GGG.TTTTTT.GGG.",
        ".GGG.NNNNNN.GGG.",
        "................",
        "................",
        "................",
        "................",
        "................",
    ], {"T": TUNIC_C, "N": NAVY_C, "G": GRAY_C, "W": WHITE_C, "b": LEATHER_C, "o": BONE_C}, seed=7)


def southern_leggings():
    return draw([
        "................",
        "...TTTTTTTTTT...",
        "...NNNNNNNNNN...",
        "...NNNNNNNNNN...",
        "...NNNN..NNNN...",
        "...NNNN..NNNN...",
        "...NNNN..NNNN...",
        "...NNNN..NNNN...",
        "...NNNN..NNNN...",
        "...NNNN..NNNN...",
        "...NNNN..NNNN...",
        "...NNNN..NNNN...",
        "................",
        "................",
        "................",
        "................",
    ], {"T": TUNIC_C, "N": NAVY_C}, seed=8, light=0.6)


def southern_boots():
    return draw([
        "................",
        "................",
        "...GGGG...GGGG..",
        "...GGGG...GGGG..",
        "...GWWG...GWWG..",
        "...GWWG...GWWG..",
        "...GGGG...GGGG..",
        "...GGGG...GGGG..",
        "..ddddd..ddddd..",
        ".dddddd.dddddd..",
        ".ssssss.ssssss..",
        "................",
        "................",
        "................",
        "................",
        "................",
    ], {"G": GRAY_C, "W": WHITE_C, "d": LEATHER_C, "s": SOLE_C}, seed=9)


# ---------------------------------------------------------------- wolf armor
def wolf_helmet():
    return draw([
        "................",
        "..DD........DD..",
        "..DPD......DPD..",
        "..DPFFFFFFFFPD..",
        "..FFFFFFFFFFFF..",
        ".FFDEFFFFFFEDFF.",
        ".FFFFFFMMFFFFFF.",
        ".FFFFFMNNMFFFFF.",
        ".BBFFMMMMMMFFBB.",
        ".BBBFMWMMWMFBBB.",
        ".BBBdddddddddBB.",
        ".BBBd.......dBB.",
        ".OOOd.......dOO.",
        "..OO.........O..",
        "................",
        "................",
    ], {"F": WOLF_C, "D": WOLF_D, "P": EAR_C, "E": AMBER_C, "M": WHITE_C, "N": BLACK_C,
        "B": ARMOR_C, "d": NAVY_DEEP_C, "O": BONE_C, "W": WHITE_C}, seed=10)


def wolf_chestplate():
    return draw([
        "................",
        "...FFFF..FFFF...",
        "..AAFFFFFFFFAA..",
        ".AAANOOOOOONAAA.",
        ".OOONOAAAAONOOO.",
        ".NNN.OAAAAO.NNN.",
        ".NNN.OAAAAO.NNN.",
        ".AAA.NOAAON.AAA.",
        ".OAO.NNOONN.OAO.",
        ".AAA.bbOObb.AAA.",
        ".OOO.NNNNNN.OOO.",
        "................",
        "................",
        "................",
        "................",
        "................",
    ], {"A": ARMOR_C, "O": BONE_C, "N": NAVY_C, "F": WOLF_C, "b": SOLE_C}, seed=11)


def wolf_leggings():
    return draw([
        "................",
        "...NNNNNNNNNN...",
        "...AAAAAAAAAA...",
        "...AAAAAAAAAA...",
        "...OOOO..OOOO...",
        "...NNNN..NNNN...",
        "...NNNN..NNNN...",
        "...NNNN..NNNN...",
        "...NNNN..NNNN...",
        "...NNNN..NNNN...",
        "...NNNN..NNNN...",
        "...NNNN..NNNN...",
        "................",
        "................",
        "................",
        "................",
    ], {"N": NAVY_C, "A": ARMOR_C, "O": BONE_C}, seed=12, light=0.6)


def wolf_boots():
    return draw([
        "................",
        "................",
        "...OOOO...OOOO..",
        "...AaAA...AaAA..",
        "...AaAA...AaAA..",
        "...AaAA...AaAA..",
        "...AaAA...AaAA..",
        "..dddddd.ddddd..",
        ".dddddd.dddddd..",
        ".ssssss.ssssss..",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
    ], {"O": BONE_C, "A": ARMOR_C, "a": shade(ARMOR_C, 0.5), "d": LEATHER_C, "s": SOLE_C}, seed=13)


# ---------------------------------------------------------------- Northern Water Warrior
def northern_helmet():
    return draw([
        "................",
        ".....HHHHHH.....",
        "....HHHHHHHH....",
        "...HHHHHHHHHH...",
        "..HHHKRKRKRKHHH.",
        "..HHHKRKRKRKHHH.",
        "..HHHWWWWWWWHHH.",
        "..HHHWeWWWeWHHH.",
        "..HHHSSSSSSSHHH.",
        "..HHHMMbMbMMHHH.",
        "..HHHMMMMMMMHHH.",
        "...HHHMMMMMHHH..",
        "....HHHHHHHHH...",
        "................",
        "................",
        "................",
    ], {"H": NORTH_C, "W": WHITE_C, "R": RED_C, "K": BLACK_C,
        "M": shade(NORTH_C, 0.3), "m": NAVY_DEEP_C, "e": (20, 20, 24),
        "S": (176, 186, 200), "b": (214, 204, 176)}, seed=14, light=0.3)


def northern_chestplate():
    return draw([
        "................",
        "...FFFF..FFFF...",
        "..HFFFFFFFFFFH..",
        ".HHHHFFFFFFHHHH.",
        ".HHHHHHLHHHHHHH.",
        ".HHH.HHHLHH.HHH.",
        ".HHH.HHHHLH.HHH.",
        ".DDD.DDDDDD.DDD.",
        ".BBB.LWLLWL.BBB.",
        ".BBB.HHHHHH.BBB.",
        ".FFF.FFFFFF.FFF.",
        "................",
        "................",
        "................",
        "................",
        "................",
    ], {"H": NORTH_C, "F": FUR_C, "L": PARKA_L, "D": NAVY_DEEP_C, "W": WHITE_C, "B": PARKA_D}, seed=15)


def northern_leggings():
    return draw([
        "................",
        "...PPPPPPPPPP...",
        "...NNNNNNNNNN...",
        "...NNNNNNNNNN...",
        "...NNNN..NNNN...",
        "...NNNN..NNNN...",
        "...NNNN..NNNN...",
        "...NNNN..NNNN...",
        "...NNNN..NNNN...",
        "...NNNN..NNNN...",
        "...NNNN..NNNN...",
        "...NNNN..NNNN...",
        "................",
        "................",
        "................",
        "................",
    ], {"P": PARKA_D, "N": NAVY_DEEP_C}, seed=16, light=0.6)


def northern_boots():
    return draw([
        "................",
        "................",
        "................",
        "...FFFF...FFFF..",
        "...FFFF...FFFF..",
        "...SSSS...SSSS..",
        "...SSSS...SSSS..",
        "...SSSS...SSSS..",
        "..SSSSS..SSSSS..",
        ".SSSSSS.SSSSSS..",
        ".dddddd.dddddd..",
        "................",
        "................",
        "................",
        "................",
        "................",
    ], {"F": FUR_C, "S": (62, 56, 66), "d": SOLE_C}, seed=17)


# ---------------------------------------------------------------- Foggy Swamp
def swamp_helmet():
    return draw([
        "................",
        "................",
        ".......lLL......",
        ".....LLLvLLL....",
        "...LLLLLvLLLLL..",
        "..LLvLLLvLLvLLL.",
        ".LLLLvLLvLvLLLL.",
        ".LLLLLvLvvLLLLL.",
        ".vvvvvvvvvvvvvv.",
        ".LLLLLvLvvLLLLL.",
        "..LLLvLLvLvLLL..",
        "...LLLLLvLLLL...",
        ".....LLLvLL.....",
        "........w.......",
        "........w.......",
        "................",
    ], {"L": LEAF_C, "v": LEAF_D, "l": LEAF_L, "w": WOOD_C}, seed=18, light=0.5)


def swamp_chestplate():
    return draw([
        "................",
        "....V......V....",
        "....V......V....",
        "....WWWWWWWW....",
        "....WwwwwwwW....",
        "....WWWWWWWW....",
        ".WW.WwwVVwwW.WW.",
        ".ww.WWWWWWWW.ww.",
        ".VV.WwwwwwwW.VV.",
        ".WW.WWWWWWWW.WW.",
        ".ww..........ww.",
        "................",
        "................",
        "................",
        "................",
        "................",
    ], {"W": WOOD_C, "w": WOOD_D, "V": VINE_C}, seed=19)


def swamp_leggings():
    return draw([
        "................",
        "................",
        ".VVVVVVVVVVVVVV.",
        ".VvVVVVkkVVVVvV.",
        "..t...CCCC...t..",
        "..t..CCCCCC..t..",
        ".....CCcCCC.....",
        ".....CCCCCC.....",
        ".....CCcCCC.....",
        ".....CCCCCC.....",
        ".....CcCCcC.....",
        ".....C.CC.C.....",
        "................",
        "................",
        "................",
        "................",
    ], {"V": VINE_C, "v": shade(VINE_C, 0.4), "k": shade(VINE_C, -0.45), "t": LEAF_C,
        "C": CLOTH_C, "c": shade(CLOTH_C, -0.4)}, seed=20)


def swamp_boots():
    return draw([
        "................",
        "................",
        "...TTTT...TTTT..",
        "...tTTT...tTTT..",
        "...GGGG...GGGG..",
        "...TTTt...TTTt..",
        "...tTTT...tTTT..",
        "...GGGG...GGGG..",
        "...TTTt...TTTt..",
        "...tTTT...tTTT..",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
    ], {"T": WRAP_C, "t": shade(WRAP_C, -0.35), "G": VINE_C}, seed=21)


ICONS = {
    "water_tribe_parka_helmet": parka_helmet,
    "water_tribe_parka_chestplate": parka_chestplate,
    "water_tribe_parka_leggings": parka_leggings,
    "water_tribe_parka_boots": parka_boots,
    "southern_warrior_helmet": southern_helmet,
    "southern_warrior_chestplate": southern_chestplate,
    "southern_warrior_leggings": southern_leggings,
    "southern_warrior_boots": southern_boots,
    "wolf_armor_helmet": wolf_helmet,
    "wolf_armor_chestplate": wolf_chestplate,
    "wolf_armor_leggings": wolf_leggings,
    "wolf_armor_boots": wolf_boots,
    "northern_water_warrior_helmet": northern_helmet,
    "northern_water_warrior_chestplate": northern_chestplate,
    "northern_water_warrior_leggings": northern_leggings,
    "northern_water_warrior_boots": northern_boots,
    "foggy_swamp_helmet": swamp_helmet,
    "foggy_swamp_chestplate": swamp_chestplate,
    "foggy_swamp_leggings": swamp_leggings,
    "foggy_swamp_boots": swamp_boots,
}


def check(images):
    def px(name, x, y):
        return images[name].getpixel((x, y))

    def red(c):
        return c[3] and c[0] > 160 and c[1] < 80 and c[2] < 80

    def amber(c):
        return c[3] and c[0] > 190 and c[1] > 130 and c[2] < 100

    def count(name, pred):
        im = images[name]
        return sum(1 for x in range(16) for y in range(16) if pred(im.getpixel((x, y))))

    for name in ICONS:
        assert count(name, lambda c: c[3] > 0) >= 40, name + " icon looks empty"
    # Northern helmet: three separate red forehead lines (cols 6, 8, 10 of rows 4-5).
    reds = sorted({x for x in range(16) for y in range(16) if red(px("northern_water_warrior_helmet", x, y))})
    assert reds == [6, 8, 10], "northern helmet needs three red forehead lines, got cols %s" % reds
    # Wolf helmet: two amber eyes and pointed ears.
    eyes = [(x, y) for x in range(16) for y in range(16) if amber(px("wolf_armor_helmet", x, y))]
    assert len(eyes) == 2, "wolf helmet needs two amber eyes, got %s" % eyes
    assert px("wolf_armor_helmet", 2, 1)[3] and px("wolf_armor_helmet", 13, 1)[3], "wolf helmet ears"
    # Parka: white fur ring around a dark open face; wave crest on the coat.
    assert min(px("water_tribe_parka_helmet", 4, 4)[:3]) > 150, "parka hood fur ring"
    face = px("water_tribe_parka_helmet", 7, 8)
    assert face[0] > face[1] > face[2], "parka hood is open: the wearer's face shows in the fur ring"
    assert min(px("water_tribe_parka_chestplate", 6, 9)[:3]) > 200, "parka wave crest"
    # Southern: white circle on the gray bracer and greave; black eye band of the paint.
    assert min(px("southern_warrior_chestplate", 2, 8)[:3]) > 220, "southern bracer white circle"
    assert min(px("southern_warrior_boots", 4, 4)[:3]) > 220, "southern greave white circle"
    assert max(px("southern_warrior_helmet", 8, 5)[:3]) < 60, "southern face paint black band"
    # Foggy Swamp: the leaf is green and wide; the boots leave the feet bare (no sole row).
    greens = count("foggy_swamp_helmet", lambda c: c[3] and c[1] > c[0] + 25)
    assert greens >= 100, "foggy swamp helmet must be a giant leaf (%d green px)" % greens
    assert all(px("foggy_swamp_boots", x, 11)[3] == 0 for x in range(16)), "swamp feet are bare"
