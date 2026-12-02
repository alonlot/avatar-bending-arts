"""3D item models for Hakoda's tangle mine (Plan 2B Task 7). Writes ONLY:

    models/item/tangle_mine.json      flat icon in the GUI, the 3D bundle everywhere else
    models/item/tangle_mine_3d.json   the bundle: tan skin core (two boxes, one turned 45 deg so it
                                      reads round) in a bright bamboo frame (hoop, four upright ribs,
                                      crossed ribs top and bottom), a tied cord, a small seaweed accent

    python3 build_scripts/water/generate_device_models.py

The texture layout (one texel per model pixel) comes from icons/devices.py REGIONS. The flying /
floating entity draws tangle_mine_3d with ItemDisplayContext.NONE (client/water/TangleMineRenderer):
the bundle is modelled centred on (8, 8, 8), so it sits centred on the entity.
The pump's block model is written by generate_water_block_textures.py (blocks/portable_water_pump.py).
"""
import json
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
sys.path.insert(0, os.path.join(HERE, "icons"))
import devices as D  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(HERE))
MODELS = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending", "models", "item")
NS = "avatarbending:item/"
K = 16.0 / D.ATLAS     # UV units per texel


def uv(region, flip_v=False):
    x, y, w, h = D.REGIONS[region]
    u0, v0, u1, v1 = x * K, y * K, (x + w) * K, (y + h) * K
    return [u0, v1, u1, v0] if flip_v else [u0, v0, u1, v1]


def faces(side, top, ends=None):
    f = {d: {"uv": uv(side), "texture": "#t"} for d in ("north", "south", "east", "west")}
    f["up"] = {"uv": uv(top), "texture": "#t"}
    f["down"] = {"uv": uv(top), "texture": "#t"}
    if ends:
        for d in ends:
            f[d] = {"uv": uv("bamboo_end"), "texture": "#t"}
    return f


def plane_x(x, y0, y1, z0, z1, region, rot=None):
    """A double-sided cut-out plane at x (east/west faces)."""
    e = {"from": [x, y0, z0], "to": [x, y1, z1],
         "faces": {"east": {"uv": uv(region), "texture": "#t"}, "west": {"uv": uv(region), "texture": "#t"}}}
    if rot:
        e["rotation"] = rot
    return e


def plane_z(z, y0, y1, x0, x1, region, rot=None):
    e = {"from": [x0, y0, z], "to": [x1, y1, z],
         "faces": {"north": {"uv": uv(region), "texture": "#t"}, "south": {"uv": uv(region), "texture": "#t"}}}
    if rot:
        e["rotation"] = rot
    return e


def mine_elements():
    els = []
    # the bundle: dried skin core, a second box turned 45 deg so the silhouette reads round
    els.append({"from": [4, 4.5, 4], "to": [12, 11.5, 12], "faces": faces("side", "top")})
    els.append({"from": [4.6, 5, 4.6], "to": [11.4, 11, 11.4], "faces": faces("side", "top"),
                "rotation": {"angle": 45, "axis": "y", "origin": [8, 8, 8]}})
    # a flattened top and bottom cap so it bulges like a sack
    els.append({"from": [5, 11.5, 5], "to": [11, 12.3, 11], "faces": faces("side", "top")})
    els.append({"from": [5, 3.7, 5], "to": [11, 4.5, 11], "faces": faces("side", "top")})
    # the bamboo frame, bright against the tan skin: a hoop round the middle (four rods) ...
    b = "bamboo"
    els.append({"from": [3.0, 7.4, 3.0], "to": [13.0, 8.6, 3.9], "faces": faces(b, b, ("east", "west"))})
    els.append({"from": [3.0, 7.4, 12.1], "to": [13.0, 8.6, 13.0], "faces": faces(b, b, ("east", "west"))})
    els.append({"from": [3.0, 7.4, 3.9], "to": [3.9, 8.6, 12.1], "faces": faces(b, b, ("north", "south"))})
    els.append({"from": [12.1, 7.4, 3.9], "to": [13.0, 8.6, 12.1], "faces": faces(b, b, ("north", "south"))})
    # ... four upright ribs standing on the four sides ...
    els.append({"from": [7.4, 3.8, 3.2], "to": [8.6, 12.2, 3.9], "faces": faces(b, b, ("up", "down"))})
    els.append({"from": [7.4, 3.8, 12.1], "to": [8.6, 12.2, 12.8], "faces": faces(b, b, ("up", "down"))})
    els.append({"from": [3.2, 3.8, 7.4], "to": [3.9, 12.2, 8.6], "faces": faces(b, b, ("up", "down"))})
    els.append({"from": [12.1, 3.8, 7.4], "to": [12.8, 12.2, 8.6], "faces": faces(b, b, ("up", "down"))})
    # ... and two ribs crossing over the top and under the bottom
    els.append({"from": [7.4, 12.3, 4.0], "to": [8.6, 13.0, 12.0], "faces": faces(b, b, ("north", "south"))})
    els.append({"from": [4.0, 12.3, 7.4], "to": [12.0, 13.0, 8.6], "faces": faces(b, b, ("east", "west"))})
    els.append({"from": [7.4, 3.0, 4.0], "to": [8.6, 3.7, 12.0], "faces": faces(b, b, ("north", "south"))})
    els.append({"from": [4.0, 3.0, 7.4], "to": [12.0, 3.7, 8.6], "faces": faces(b, b, ("east", "west"))})
    # the cord tying the frame shut: a knot on top with two tails
    els.append({"from": [7, 13.0, 7], "to": [9, 14.2, 9], "faces": faces("knot", "knot")})
    els.append({"from": [9, 13.0, 7.6], "to": [11.2, 13.5, 8.4], "faces": faces("knot", "knot")})
    els.append({"from": [4.8, 13.0, 7.6], "to": [7, 13.5, 8.4], "faces": faces("knot", "knot")})
    # seaweed is only an accent: one small frond poking out below, and a short tuft at the knot
    els.append(plane_x(8, 0.0, 4.5, 6.5, 12, "frond"))
    els.append(plane_z(8, 0.0, 4.5, 6.5, 12, "frond"))
    els.append(plane_x(8, 14.0, 15.6, 6.0, 10, "tuft"))
    els.append(plane_z(8, 14.0, 15.6, 6.0, 10, "tuft"))
    return els


DISPLAY = {
    "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.55, 0.55, 0.55]},
    "thirdperson_lefthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.55, 0.55, 0.55]},
    "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 0.5, 0], "scale": [0.34, 0.34, 0.34]},
    "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, 0.5, 0], "scale": [0.34, 0.34, 0.34]},
    "ground": {"translation": [0, 3, 0], "scale": [0.45, 0.45, 0.45]},
    "fixed": {"rotation": [0, 180, 0], "scale": [0.9, 0.9, 0.9]},
    "head": {"translation": [0, 6, 0], "scale": [1, 1, 1]},
}


def models():
    return {
        "tangle_mine_3d": {
            "textures": {"t": NS + "tangle_mine_model", "particle": NS + "tangle_mine"},
            "elements": mine_elements(),
            "display": DISPLAY,
        },
        "tangle_mine": {
            "loader": "forge:separate_transforms",
            "gui_light": "front",
            "base": {"parent": NS + "tangle_mine_3d"},
            "perspectives": {
                "gui": {"parent": "minecraft:item/generated", "textures": {"layer0": NS + "tangle_mine"}},
            },
        },
    }


def main():
    for name, model in models().items():
        with open(os.path.join(MODELS, name + ".json"), "w", encoding="utf-8", newline="\n") as fh:
            json.dump(model, fh, indent=2)
            fh.write("\n")
    print("wrote tangle_mine.json, tangle_mine_3d.json")


if __name__ == "__main__":
    main()
