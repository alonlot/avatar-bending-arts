#!/usr/bin/env python3
"""Texture for the stepped conical agent hat model (client layer DaiLiHatLayer), 128x64.

Regions (box w,h,d at texOffs): brim 16x1x16 (0,0); lower cone 12x1x12 (0,18);
mid cone 8x1x8 (0,32); upper cone 4x1x4 (0,42); tip 2x1x2 (0,48).
Run: python3 build_scripts/npc/generate_dai_li_hat.py
"""
import os
import random
from PIL import Image

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
OUT = os.path.join(ROOT, "src/main/resources/assets/avatarbending/textures/entity/npc/dai_li_hat.png")
DARK = (24, 34, 30)
DARK_L = (38, 54, 46)
BAND = (86, 112, 78)
BAND_D = (64, 88, 60)
EDGE = (14, 20, 18)

rng = random.Random("dai-li-hat")
img = Image.new("RGBA", (128, 64), (0, 0, 0, 0))
px = img.load()


def box(u, v, w, h, d, side_color):
    # top (u+d,v) w x d ; bottom (u+d+w,v) w x d ; sides at v+d, height h
    def fill(x0, y0, ww, hh, fn):
        for y in range(hh):
            for x in range(ww):
                c = fn(x, y)
                j = rng.uniform(0.94, 1.06)
                px[x0 + x, y0 + y] = tuple(min(255, int(ch * j)) for ch in c) + (255,)
    fill(u + d, v, w, d, lambda x, y: DARK_L if (x + y) % 5 else DARK)       # top
    fill(u + d + w, v, w, d, lambda x, y: EDGE)                               # underside
    for sx, sw in ((u, d), (u + d, w), (u + d + w, d), (u + 2 * d + w, w)):
        fill(sx, v + d, sw, h, side_color)


box(0, 0, 16, 1, 16, lambda x, y: EDGE)                      # brim rim
box(0, 18, 12, 1, 12, lambda x, y: BAND if x % 4 else BAND_D)  # lighter band round the cone's foot
box(0, 32, 8, 1, 8, lambda x, y: DARK_L)
box(0, 42, 4, 1, 4, lambda x, y: DARK)
box(0, 48, 2, 1, 2, lambda x, y: DARK_L)
img.save(OUT)
print("wrote", OUT)
