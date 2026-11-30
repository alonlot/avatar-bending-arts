"""3D item models for the Water Tribe weapons (Plan 2B Task 4). Writes ONLY:

    models/item/wolf_shield.json, wolf_shield_blocking.json   hexagonal plate with two side notches
    models/item/bone_spear.json, bone_spear_in_hand.json        long spear in hand, flat icon in GUI

    python3 build_scripts/water/generate_weapon_models.py

Geometry and texture layout come from icons/weapons.py, so the painted rim follows the modelled
outline. Coordinate frames:
- Shield: the vanilla shield's (ShieldModel plate addBox(-6,-11,-2, 12,22,1), handle
  addBox(-1,-3,-1, 2,6,6), drawn after scale(1,-1,-1)), so a JSON point (x, -y, -z) sits where the
  vanilla part does and vanilla shield.json / shield_blocking.json display transforms apply
  unchanged: plate z 1..2 (front faces south), handle z -5..1.
- Spear: the vanilla trident's (TridentModel pole y 2..27, tips at -4, same flip), so the
  trident_in_hand display transforms hold it like a spear: head up, haft down through the fist.
"""
import json
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
sys.path.insert(0, os.path.join(HERE, "icons"))
import weapons as W  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(HERE))
MODELS = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending", "models", "item")
NS = "avatarbending:item/"


def r(v):
    v = round(v, 4)
    return int(v) if v == int(v) else v


def face(uv, tex="#t"):
    return {"uv": [r(u) for u in uv], "texture": tex}


# --- shield --------------------------------------------------------------------------------------
def shield_elements():
    k = W.SHIELD_TEX / 16.0                      # texels per UV unit
    d = W.SHIELD_DENSITY
    fu, fv = W.FRONT_ORIGIN
    bu, bv = W.BACK_ORIGIN
    rim = [c / k for c in W.RIM_SWATCH]
    els = []
    for (y0, y1, hw) in W.SHIELD_ROWS:
        x0, x1 = -hw, hw
        # front (south): u grows with x, v grows downward from the top point
        front = [(fu + (x0 + 6) * d) / k, (fv + (11 - y1) * d) / k,
                 (fu + (x1 + 6) * d) / k, (fv + (11 - y0) * d) / k]
        # back (north) is seen from behind: mirror u so the boards read the right way round
        back = [(bu + (6 - x1) * d) / k, (bv + (11 - y1) * d) / k,
                (bu + (6 - x0) * d) / k, (bv + (11 - y0) * d) / k]
        els.append({
            "from": [r(x0), r(y0), 1], "to": [r(x1), r(y1), 2],
            "faces": {"south": face(front), "north": face(back),
                      "east": face(rim), "west": face(rim), "up": face(rim), "down": face(rim)},
        })
    # the grip, in the vanilla handle's place: wood wrapped in a seal-leather thong
    gx0, gy0, gx1, gy1 = [c / k for c in W.GRIP_SWATCH]
    wide, narrow = [gx0, gy0, gx1, gy1], [gx0, gy0, gx0 + 1, gy1]
    els.append({
        "from": [-1, -3, -5], "to": [1, 3, 1],
        "faces": {"north": face(narrow), "east": face(wide), "west": face(wide),
                  "up": face(narrow), "down": face(narrow)},
    })
    return els


SHIELD_DISPLAY = {
    "thirdperson_righthand": {"rotation": [0, 90, 0], "translation": [10, 6, -4], "scale": [1, 1, 1]},
    "thirdperson_lefthand": {"rotation": [0, 90, 0], "translation": [10, 6, 12], "scale": [1, 1, 1]},
    "firstperson_righthand": {"rotation": [0, 180, 5], "translation": [-10, 2, -10], "scale": [1.25, 1.25, 1.25]},
    "firstperson_lefthand": {"rotation": [0, 180, 5], "translation": [10, 0, -10], "scale": [1.25, 1.25, 1.25]},
    "gui": {"rotation": [15, -25, -5], "translation": [2, 3, 0], "scale": [0.65, 0.65, 0.65]},
    "fixed": {"rotation": [0, 180, 0], "translation": [-4.5, 4.5, -5], "scale": [0.55, 0.55, 0.55]},
    "ground": {"rotation": [0, 0, 0], "translation": [2, 4, 2], "scale": [0.25, 0.25, 0.25]},
}
SHIELD_BLOCKING_DISPLAY = {
    "thirdperson_righthand": {"rotation": [45, 135, 0], "translation": [3.51, 11, -2], "scale": [1, 1, 1]},
    "thirdperson_lefthand": {"rotation": [45, 135, 0], "translation": [13.51, 3, 5], "scale": [1, 1, 1]},
    "firstperson_righthand": {"rotation": [0, 180, -5], "translation": [-15, 5, -11], "scale": [1.25, 1.25, 1.25]},
    "firstperson_lefthand": {"rotation": [0, 180, -5], "translation": [5, 5, -11], "scale": [1.25, 1.25, 1.25]},
    "gui": {"rotation": [15, -25, -5], "translation": [2, 3, 0], "scale": [0.65, 0.65, 0.65]},
}


def wolf_shield():
    return {
        "gui_light": "front",
        "textures": {"t": NS + "wolf_shield_model", "particle": NS + "wolf_shield_model"},
        "elements": shield_elements(),
        "display": SHIELD_DISPLAY,
        "overrides": [{"predicate": {"minecraft:blocking": 1}, "model": NS + "wolf_shield_blocking"}],
    }


def wolf_shield_blocking():
    return {"parent": NS + "wolf_shield", "gui_light": "front", "display": SHIELD_BLOCKING_DISPLAY}


# --- spear ---------------------------------------------------------------------------------------
def box(x0, y0, z0, x1, y1, z1, side_uv, end_uv):
    return {"from": [r(x0), r(y0), r(z0)], "to": [r(x1), r(y1), r(z1)],
            "faces": {"north": face(side_uv[0]), "south": face(side_uv[1]), "east": face(side_uv[2]),
                      "west": face(side_uv[3]), "up": face(end_uv), "down": face(end_uv)}}


def spear_elements():
    bone = [W.SPEAR_BONE[0], W.SPEAR_BONE[1], W.SPEAR_BONE[0] + 1, W.SPEAR_BONE[1] + 1]
    gu = W.SPEAR_GRIP[0]
    bu = W.SPEAR_BIND[0]
    els = []
    # bone butt cap, lower haft, seal-leather grip, upper haft, blue-and-white binding
    els.append(box(-0.75, -27, -0.75, 0.75, -26, 0.75, [bone] * 4, bone))
    els.append(box(-0.5, -26, -0.5, 0.5, -12, 0.5, [[c, 0, c + 1, 14] for c in range(4)], [0, 0, 1, 1]))
    els.append(box(-0.75, -12, -0.75, 0.75, -7, 0.75, [[gu, 0, gu + 1.5, 5]] * 4, [gu, 0, gu + 1.5, 1.5]))
    els.append(box(-0.5, -7, -0.5, 0.5, 0, 0.5, [[c, 7, c + 1, 14] for c in range(4)], [0, 0, 1, 1]))
    els.append(box(-0.75, 0, -0.75, 0.75, 3, 0.75, [[bu, 0, bu + 1.5, 3]] * 4, bone))
    # carved bone head: leaf-shaped blade in the x-y plane, the trident prongs' plane
    for (y0, y1, hw) in W.SPEAR_BLADE_ROWS:
        u0, u1 = W.SPEAR_BLADE[0] + 1.5 - hw, W.SPEAR_BLADE[0] + 1.5 + hw
        v0, v1 = 10.5 - y1, 10.5 - y0
        blade = [u0, v0, u1, v1]
        els.append({"from": [r(-hw), r(y0), -0.5], "to": [r(hw), r(y1), 0.5],
                    "faces": {"north": face([u1, v0, u0, v1]), "south": face(blade),
                              "east": face(bone), "west": face(bone), "up": face(bone), "down": face(bone)}})
    return els


TRIDENT_IN_HAND = {
    "thirdperson_righthand": {"rotation": [0, 60, 0], "translation": [11, 17, -2], "scale": [1, 1, 1]},
    "thirdperson_lefthand": {"rotation": [0, 60, 0], "translation": [3, 17, 12], "scale": [1, 1, 1]},
    "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [-3, 17, 1], "scale": [1, 1, 1]},
    "firstperson_lefthand": {"rotation": [0, 90, -25], "translation": [13, 17, 1], "scale": [1, 1, 1]},
}
# JSON elements must stay inside -16..32, but the trident frame runs down to y=-27: the spear is
# modelled SPEAR_LIFT px higher and every display translation subtracts R * (0, SPEAR_LIFT, 0)
# (ItemTransform: translate, then rotate XYZ), so in hand it sits exactly where the trident does.
SPEAR_LIFT = 11.0


def _rotate_xyz(v, deg):
    import math
    x, y, z = v
    ax, ay, az = (math.radians(a) for a in deg)
    # q = rotationXYZ(ax, ay, az) applies Rz first, then Ry, then Rx
    x, y = x * math.cos(az) - y * math.sin(az), x * math.sin(az) + y * math.cos(az)
    x, z = x * math.cos(ay) + z * math.sin(ay), -x * math.sin(ay) + z * math.cos(ay)
    y, z = y * math.cos(ax) - z * math.sin(ax), y * math.sin(ax) + z * math.cos(ax)
    return x, y, z


def spear_display():
    out = {}
    for ctx, t in TRIDENT_IN_HAND.items():
        off = _rotate_xyz((0.0, SPEAR_LIFT, 0.0), t["rotation"])
        out[ctx] = {"rotation": t["rotation"],
                    "translation": [r(a - b) for a, b in zip(t["translation"], off)],
                    "scale": t["scale"]}
    return out


def bone_spear_in_hand():
    els = spear_elements()
    for el in els:
        el["from"][1] = r(el["from"][1] + SPEAR_LIFT)
        el["to"][1] = r(el["to"][1] + SPEAR_LIFT)
    return {
        "gui_light": "front",
        "textures": {"t": NS + "bone_spear_model", "particle": NS + "bone_spear_model"},
        "elements": els,
        "display": spear_display(),
    }


def bone_spear():
    icon = {"parent": "minecraft:item/generated", "textures": {"layer0": NS + "bone_spear"}}
    return {
        "loader": "forge:separate_transforms",
        "gui_light": "front",
        "base": {"parent": NS + "bone_spear_in_hand"},
        "perspectives": {"gui": icon, "fixed": icon, "ground": icon},
    }


def main():
    out = {
        "wolf_shield": wolf_shield(),
        "wolf_shield_blocking": wolf_shield_blocking(),
        "bone_spear": bone_spear(),
        "bone_spear_in_hand": bone_spear_in_hand(),
    }
    for name, model in out.items():
        for el in model.get("elements", []):
            for c in el["from"] + el["to"]:
                assert -16 <= c <= 32, (name, el)
        with open(os.path.join(MODELS, name + ".json"), "w", encoding="utf-8") as f:
            json.dump(model, f, indent=2)
            f.write("\n")
    print("wrote", ", ".join(n + ".json" for n in out))


if __name__ == "__main__":
    main()
