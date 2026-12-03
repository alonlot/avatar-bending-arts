"""Generates textures/vfx/wind_fill.png: a SOLID soft band for air ribbons (no line gaps).

    python build_scripts/air/gen_wind_fill.py

256 x 64, u along the ribbon, v across it. Alpha is a soft cosine profile across the width (1 in the middle, 0 at the
edges) with a slow lumpiness along the length; luminance falls toward the edges so a band reads as a cel-shaded body
(lighter core, darker rim). Used by RibbonRenderer for the broad AIR_BILLOW / AIR_GREY ribbons (the air blast stream,
the tornado's spiral bands).
"""
import json
import os

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending', 'textures', 'vfx')
W, H = 256, 64

u = np.arange(W)[None, :] / W
v = (np.arange(H)[:, None] + 0.5) / H * 2 - 1           # -1..1 across
prof = np.clip(np.cos(v * np.pi / 2), 0, 1) ** 0.55    # fat soft profile
lump = 0.9 + 0.1 * np.sin(u * 2 * np.pi * 3 + 1.0 * np.cos(u * 2 * np.pi * 2))   # tiles along u
alpha = np.clip(prof * lump, 0, 1)
luma = 1.0 - 0.28 * np.abs(v) ** 1.5 - 0.06 * (v > 0)   # darker at the rim, a touch darker on one side
rgba = np.zeros((H, W, 4))
rgba[..., 0] = rgba[..., 1] = rgba[..., 2] = luma
rgba[..., 3] = alpha
Image.fromarray(np.round(rgba * 255).astype(np.uint8), 'RGBA').save(os.path.join(OUT, 'wind_fill.png'))
with open(os.path.join(OUT, 'wind_fill.png.mcmeta'), 'w', newline='\n') as f:
    json.dump({'texture': {'blur': True, 'clamp': False}}, f, indent=2)
    f.write('\n')
print('wrote wind_fill')
