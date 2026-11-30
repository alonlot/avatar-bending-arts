"""Item models for the betrothal necklace and armband (Plan 2B Task 10). Writes ONLY the six
models/item/betrothal_{necklace,armband}[_full_moon|_ocean_wave].json files:

    python3 build_scripts/water/generate_betrothal_models.py

The base model (insignia carving) carries the overrides that swap to the moon or wave texture by the
avatarbending:motif item property (0 insignia, 1 full moon, 2 ocean wave), registered in
client/water/WaterClientSetup from the stack's Motif NBT (BetrothalRules.motifIndex).
Task 13's model generator must never write these files.
"""
import json
import os

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
MODELS = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending", "models", "item")
VARIANTS = ("full_moon", "ocean_wave")   # motif index 1 and 2; index 0 is the base model


def write(name, doc):
    with open(os.path.join(MODELS, name + ".json"), "w", encoding="utf-8", newline="\n") as fh:
        json.dump(doc, fh, indent=2)
        fh.write("\n")


def main():
    os.makedirs(MODELS, exist_ok=True)
    for base in ("betrothal_necklace", "betrothal_armband"):
        write(base, {
            "parent": "minecraft:item/generated",
            "textures": {"layer0": "avatarbending:item/" + base},
            "overrides": [
                {"predicate": {"avatarbending:motif": i + 1}, "model": "avatarbending:item/%s_%s" % (base, v)}
                for i, v in enumerate(VARIANTS)],
        })
        for v in VARIANTS:
            write("%s_%s" % (base, v), {
                "parent": "minecraft:item/generated",
                "textures": {"layer0": "avatarbending:item/%s_%s" % (base, v)},
            })
    print("wrote 6 betrothal models")


if __name__ == "__main__":
    main()
