"""3D item models for the water skin (final polish). Writes ONLY:

    models/item/water_skin.json        slack pouch: 3D everywhere but the GUI slot (flat icon), with an
                                       avatarbending:fill override to the plump one
    models/item/water_skin_full.json   the plump pouch
    models/item/water_skin_3d.json     the slack pouch geometry
    models/item/water_skin_full_3d.json

    python3 build_scripts/water/generate_water_skin_models.py

A soft, rounded leather pouch, wider at the bottom (stacked boxes), a stitched seam on both sides, a
short neck cinched by a blue cord, a cork stopper and a strap running away from the neck. UVs come from
icons/travel.py SKIN_REGIONS (32x32 atlas, textures/item/water_skin_model.png). The pouch is modelled
centred on (8, 8, 8) so client/water/WornGearLayer can draw the same model small at the hip.
"""
import json
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
sys.path.insert(0, os.path.join(HERE, "icons"))
import travel as T  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(HERE))
MODELS = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending", "models", "item")
NS = "avatarbending:item/"
K = 16.0 / T.SKIN_ATLAS


def uv(region):
    x, y, w, h = T.SKIN_REGIONS[region]
    return [x * K, y * K, (x + w) * K, (y + h) * K]


def box(frm, to, ns="side", ew="seam", ud="top"):
    f = {"north": ns, "south": ns, "east": ew, "west": ew, "up": ud, "down": ud}
    return {"from": frm, "to": to, "faces": {d: {"uv": uv(r), "texture": "#t"} for d, r in f.items()}}


def pouch(full):
    g = 0.0 if not full else 0.55          # the plump pouch swells outward
    els = [
        box([5 - g, 1.0, 6 - g], [11 + g, 2.0, 10 + g]),                       # rounded bottom
        box([4 - g, 2.0, 5.2 - g], [12 + g, 8.0 + g, 10.8 + g]),               # belly, wide and soft
        box([5 - g * 0.5, 8.0 + g, 6 - g * 0.5], [11 + g * 0.5, 10.0 + g, 10 + g * 0.5]),  # sloping shoulder
        box([6.4, 10.0 + g, 6.9], [9.6, 11.0 + g, 9.1], ew="side"),            # gathered neck
        box([6.0, 11.0 + g, 6.6], [10.0, 11.9 + g, 9.4], "cord", "cord", "cord"),   # cord cinched round it
        box([6.4, 11.9 + g, 6.9], [9.6, 12.6 + g, 9.1], ew="side"),            # leather flaring above the cord
        box([7.0, 12.6 + g, 7.2], [9.0, 14.4 + g, 8.8], "cork", "cork", "cork"),   # stopper
        # hanging cord end
        box([9.9, 8.6 + g, 7.6], [10.5, 11.6 + g, 8.2], "cord", "cord", "cord"),
        # the strap: leaves the neck cord, rises to the right and drops behind the shoulder
        box([9.6, 11.4 + g, 7.6], [11.6, 12.0 + g, 8.4], "strap", "strap", "strap"),
        box([11.0, 12.0 + g, 7.6], [11.6, 14.0 + g, 8.4], "strap", "strap", "strap"),
        box([11.0, 13.4 + g, 7.6], [14.0, 14.0 + g, 8.4], "strap", "strap", "strap"),
    ]
    return els


DISPLAY = {
    "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 3, 1], "scale": [0.6, 0.6, 0.6]},
    "thirdperson_lefthand": {"rotation": [75, 45, 0], "translation": [0, 3, 1], "scale": [0.6, 0.6, 0.6]},
    "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [1, 2, 0], "scale": [0.45, 0.45, 0.45]},
    "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [1, 2, 0], "scale": [0.45, 0.45, 0.45]},
    "ground": {"translation": [0, 3, 0], "scale": [0.55, 0.55, 0.55]},
    "fixed": {"rotation": [0, 180, 0], "translation": [0, -1, 0], "scale": [1.0, 1.0, 1.0]},
    "head": {"translation": [0, 6, 0], "scale": [1, 1, 1]},
}


def geometry(full):
    return {"textures": {"t": NS + "water_skin_model", "particle": NS + "water_skin"},
            "elements": pouch(full), "display": DISPLAY}


def wrapper(full, overrides):
    doc = {
        "loader": "forge:separate_transforms",
        "gui_light": "front",
        "base": {"parent": NS + ("water_skin_full_3d" if full else "water_skin_3d")},
        "perspectives": {"gui": {"parent": "minecraft:item/generated",
                                 "textures": {"layer0": NS + ("water_skin_full" if full else "water_skin")}}},
    }
    if overrides:
        doc["overrides"] = [{"predicate": {"avatarbending:fill": 0.01}, "model": NS + "water_skin_full"}]
    return doc


def main():
    docs = {"water_skin_3d": geometry(False), "water_skin_full_3d": geometry(True),
            "water_skin": wrapper(False, True), "water_skin_full": wrapper(True, False)}
    for name, doc in docs.items():
        with open(os.path.join(MODELS, name + ".json"), "w", encoding="utf-8", newline="\n") as fh:
            json.dump(doc, fh, indent=2)
            fh.write("\n")
    print("wrote", ", ".join(n + ".json" for n in docs))


if __name__ == "__main__":
    main()
