"""Tier 1 / Tier 2 sound definitions for the Water element (master spec 10.1, water spec 7).

    python build_scripts/water/generate_water_sounds_json.py

Writes every `water.*` entry of assets/avatarbending/sounds.json and every
`subtitles.avatarbending.water.*` key of assets/avatarbending/lang/en_us.json. Entries owned
by other elements are preserved untouched (merge safety, ruling P-10): the script loads both
files, replaces only keys that start with "water." / "subtitles.avatarbending.water.", and
writes them back with the same 2-space JSON formatting the repository already uses.

Every cue is a `"type": "event"` composite of retuned vanilla events (Tier 1 = one retuned
event, Tier 2 = several weighted alternatives, plus code-side layering in
WaterSoundCatalog.LAYERS). The eight Tier-3 hero cues (ruling P-9) stay Tier 2 until their
OGG exists under assets/avatarbending/sounds/water/<file>.ogg (Task 14); from then on this
script points the hero entry at the generated file automatically, so re-running it after
generation is the whole swap.

Vanilla event ids were checked against the SoundEvents constants of the 1.20.1 jar; the
WaterSoundGameTests re-check every `minecraft:` name against the live registry.
"""
import json
import os
import sys
from collections import OrderedDict

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending")
SOUNDS_JSON = os.path.join(ASSETS, "sounds.json")
LANG_JSON = os.path.join(ASSETS, "lang", "en_us.json")
HERO_DIR = os.path.join(ASSETS, "sounds", "water")


def mc(event, volume, pitch):
    return ("minecraft:" + event, volume, pitch)


def own(cue, volume, pitch):
    return ("avatarbending:" + cue, volume, pitch)


# ---------------------------------------------------------------------------------------
# Tier-3 hero cues (ruling P-9). Tier-2 stand-ins until Task 14 generates the files.
# cue -> (file name under sounds/water/, tier-2 alternatives, subtitle)
# ---------------------------------------------------------------------------------------
HERO = OrderedDict([
    ("water.release", ("release", [mc("entity.player.splash.high_speed", 0.9, 0.8),
                                   mc("item.bucket.empty", 1.0, 0.6)],
                       "Water surges")),
    ("water.ice_freeze", ("ice_freeze", [mc("block.glass.place", 1.0, 1.6),
                                         mc("block.amethyst_block.resonate", 0.8, 1.4)],
                          "Water freezes solid")),
    ("water.whip", ("whip", [mc("entity.player.attack.sweep", 1.0, 1.4),
                             mc("entity.fishing_bobber.throw", 0.9, 0.7)],
                    "Water whip cracks")),
    ("water.ice_breath", ("ice_breath", [mc("entity.player.breath", 1.0, 0.7),
                                         mc("block.powder_snow.break", 0.8, 0.6)],
                          "Frost breath exhales")),
    ("water.spout_loop", ("spout_loop", [mc("block.bubble_column.whirlpool_inside", 1.0, 0.7),
                                         mc("ambient.underwater.loop", 0.8, 0.8)],
                          "Water spout churns")),
    ("water.healing", ("healing", [mc("block.amethyst_block.chime", 0.9, 1.2),
                                   mc("block.beacon.ambient", 0.5, 1.6)],
                       "Healing water shimmers")),
    ("water.bloodbending", ("bloodbending", [mc("entity.warden.heartbeat", 1.0, 0.8)],
                            "A wet pulse throbs")),
    ("water.full_moon", ("full_moon", [mc("block.conduit.activate", 0.8, 0.7),
                                       mc("block.amethyst_block.resonate", 0.9, 0.6)],
                         "The full moon rises")),
])

# ---------------------------------------------------------------------------------------
# Shared palette (water spec 7): water swells; ice is the separate signature palette.
# ---------------------------------------------------------------------------------------
PALETTE = OrderedDict([
    ("water.draw", ([mc("item.bucket.fill", 0.8, 0.7),
                     mc("block.bubble_column.upwards_inside", 0.7, 1.2)], "Water is drawn up")),
    ("water.hold_slosh", ([mc("entity.player.swim", 0.5, 0.6),
                           mc("entity.generic.swim", 0.5, 0.7)], "Held water sloshes")),
    ("water.impact", ([mc("entity.generic.splash", 1.0, 1.1),
                            mc("entity.player.splash", 0.9, 1.3)], "Water slaps")),
    ("water.stream_loop", ([mc("block.water.ambient", 0.9, 1.1),
                            mc("block.bubble_column.upwards_ambient", 0.8, 0.9)], "Water streams")),
    ("water.ice_shatter", ([mc("block.glass.break", 1.0, 1.2),
                            mc("block.amethyst_cluster.break", 0.9, 1.1)], "Ice shatters")),
    ("water.ice_groan", ([mc("block.basalt.place", 0.8, 0.5),
                          mc("block.amethyst_block.hit", 0.7, 0.5)], "Ice groans")),
    ("water.creeping_ice", ([mc("block.powder_snow.step", 1.0, 1.6),
                          mc("block.amethyst_cluster.step", 0.8, 1.5)], "Ice creeps")),
    ("water.sled", ([mc("block.honey_block.slide", 0.7, 1.6),
                                mc("item.brush.brushing.sand", 0.8, 1.4)], "Ice scrapes")),
    ("water.steam", ([mc("block.fire.extinguish", 0.9, 0.8),
                           mc("block.lava.extinguish", 0.7, 1.0)], "Steam hisses")),
    ("water.plant", ([mc("block.azalea_leaves.break", 0.9, 0.8),
                             mc("block.mangrove_roots.step", 0.9, 0.7)], "Plants writhe")),
    ("water.plant_wither", ([mc("block.chorus_flower.death", 0.8, 1.2)], "Plants wither")),
    ("water.frost_spread", ([mc("block.powder_snow.break", 0.8, 1.4),
                             mc("block.glass.step", 0.6, 1.8)], "Frost spreads")),
])

# ---------------------------------------------------------------------------------------
# The 16 ability families (architecture contract) x windup / release / impact / loop.
# Canon family names drive the subtitles.
# ---------------------------------------------------------------------------------------
FAMILY_NAMES = OrderedDict([
    ("stream_the_water", "Stream the Water"),
    ("water_bullet", "Water Bullet"),
    ("water_whip", "Water Whip"),
    ("water_shield", "Water Shield"),
    ("ice_claws", "Ice Claws"),
    ("water_cloak", "Water Cloak"),
    ("ice_spear", "Ice Spear"),
    ("ice_prison", "Ice Prison"),
    ("ice_sled", "Ice Sled"),
    ("ice_breath", "Ice Breath"),
    ("water_spout", "Water Spout"),
    ("water_rings", "Water Rings"),
    ("phase_change", "Phase Change"),
    ("healing", "Healing"),
    ("plantbending", "Plantbending"),
    ("bloodbending", "Bloodbending"),
])

PHASE_VERBS = OrderedDict([
    ("windup", "gathers"),
    ("release", "is released"),
    ("impact", "strikes"),
    ("loop", "flows"),
])

# root -> phase -> list of (event, volume, pitch)
FAMILIES = OrderedDict([
    ("stream_the_water", {"windup": [own("water.draw", 1.0, 1.0)],
                          "release": [own("water.release", 0.7, 1.2)],
                          "impact": [own("water.impact", 0.8, 1.0)],
                          "loop": [own("water.stream_loop", 1.0, 1.0)]}),
    ("water_bullet", {"windup": [own("water.draw", 1.0, 1.1)],
                      "release": [own("water.release", 1.0, 1.0)],
                      "impact": [own("water.impact", 1.0, 0.9)],
                      "loop": [own("water.hold_slosh", 0.8, 1.0)]}),
    ("water_whip", {"windup": [own("water.draw", 1.0, 1.2)],
                    "release": [own("water.whip", 1.0, 1.0)],
                    "impact": [own("water.impact", 1.0, 1.3)],
                    "loop": [own("water.stream_loop", 0.8, 1.3)]}),
    ("water_shield", {"windup": [own("water.draw", 1.0, 0.9)],
                      "release": [own("water.release", 0.8, 0.7)],
                      "impact": [own("water.impact", 1.0, 0.7), mc("item.shield.block", 0.6, 0.8)],
                      "loop": [own("water.hold_slosh", 1.0, 0.8)]}),
    ("ice_claws", {"windup": [own("water.frost_spread", 0.8, 1.3)],
                   "release": [own("water.ice_freeze", 0.8, 1.5)],
                   "impact": [own("water.ice_shatter", 0.9, 1.4)],
                   "loop": [own("water.creeping_ice", 0.4, 1.8)]}),
    ("water_cloak", {"windup": [own("water.draw", 1.0, 0.8)],
                     "release": [own("water.release", 1.0, 0.8)],
                     "impact": [own("water.impact", 1.0, 0.8)],
                     "loop": [own("water.hold_slosh", 1.0, 0.7)]}),
    ("ice_spear", {"windup": [own("water.draw", 1.0, 1.0)],
                   "release": [own("water.ice_freeze", 1.0, 1.2)],
                   "impact": [own("water.ice_shatter", 1.0, 1.0)],
                   "loop": [own("water.frost_spread", 0.5, 1.2)]}),
    ("ice_prison", {"windup": [own("water.frost_spread", 1.0, 0.9)],
                    "release": [own("water.ice_freeze", 1.0, 0.9)],
                    "impact": [own("water.ice_groan", 1.0, 0.9)],
                    "loop": [own("water.creeping_ice", 1.0, 1.0)]}),
    ("ice_sled", {"windup": [own("water.frost_spread", 0.8, 1.0)],
                  "release": [own("water.ice_freeze", 0.8, 1.1)],
                  "impact": [own("water.ice_shatter", 0.8, 0.8)],
                  "loop": [own("water.sled", 1.0, 1.0)]}),
    ("ice_breath", {"windup": [own("water.ice_breath", 1.0, 1.0)],
                    "release": [own("water.frost_spread", 1.0, 1.0)],
                    "impact": [own("water.ice_freeze", 0.7, 1.3)],
                    "loop": [own("water.frost_spread", 0.6, 0.9)]}),
    ("water_spout", {"windup": [own("water.draw", 1.0, 0.7)],
                     "release": [own("water.release", 1.0, 0.7)],
                     "impact": [own("water.impact", 1.0, 0.6)],
                     "loop": [own("water.spout_loop", 1.0, 1.0)]}),
    ("water_rings", {"windup": [own("water.draw", 1.0, 1.1)],
                     "release": [own("water.release", 0.8, 1.3)],
                     "impact": [own("water.impact", 0.8, 1.2)],
                     "loop": [own("water.stream_loop", 0.7, 1.2)]}),
    ("phase_change", {"windup": [own("water.frost_spread", 0.8, 0.8)],
                      "release": [own("water.ice_freeze", 1.0, 0.8)],
                      "impact": [own("water.steam", 0.8, 1.2)],
                      "loop": [own("water.hold_slosh", 0.8, 0.9)]}),
    ("healing", {"windup": [own("water.draw", 0.6, 1.4)],
                 "release": [own("water.healing", 1.0, 1.0)],
                 "impact": [mc("block.amethyst_block.chime", 0.8, 1.5)],
                 "loop": [own("water.healing", 0.6, 1.1)]}),
    ("plantbending", {"windup": [own("water.plant", 1.0, 1.0)],
                      "release": [own("water.plant", 1.0, 0.7)],
                      "impact": [own("water.plant_wither", 1.0, 1.0)],
                      "loop": [own("water.plant", 0.6, 1.2)]}),
    ("bloodbending", {"windup": [own("water.bloodbending", 0.6, 0.9)],
                      "release": [own("water.bloodbending", 1.0, 1.0)],
                      "impact": [mc("entity.player.hurt", 0.6, 0.6)],
                      "loop": [own("water.bloodbending", 0.8, 1.0)]}),
])

# ---------------------------------------------------------------------------------------
# Item and culture cues (water spec 5 and 6).
# ---------------------------------------------------------------------------------------
ITEMS = OrderedDict([
    ("water.item.water_skin_fill", ([mc("item.bottle.fill", 1.0, 0.8), mc("item.bucket.fill", 0.6, 1.2)],
                                    "Water skin fills")),
    ("water.item.spring_draw", ([mc("item.bottle.fill", 1.0, 1.2), mc("block.amethyst_block.chime", 0.6, 1.6)],
                                "Spirit water is drawn")),
    ("water.item.vial_revive", ([mc("item.totem.use", 0.7, 1.3), own("water.healing", 1.0, 1.0)],
                                "Spirit water revives")),
    ("water.item.battle_club_disarm", ([mc("entity.player.attack.knockback", 1.0, 0.8),
                                        mc("block.bone_block.hit", 1.0, 0.7)], "Club hooks a weapon away")),
    ("water.item.jaw_blade_sense", ([mc("block.sculk_sensor.clicking", 0.8, 0.9)], "Jaw blade hums")),
    ("water.item.boomerang_throw", ([mc("item.trident.throw", 0.8, 1.4)], "Boomerang thrown")),
    ("water.item.boomerang_catch", ([mc("item.trident.return", 0.8, 1.5)], "Boomerang returns")),
    ("water.item.flower_star_throw", ([mc("entity.snowball.throw", 1.0, 1.3)], "Flower star flies")),
    ("water.item.flower_star_shatter", ([mc("block.glass.break", 0.6, 1.8), mc("block.azalea_leaves.break", 0.8, 1.4)],
                                        "Flower star shatters")),
    ("water.item.tangle_mine_arm", ([mc("block.bamboo.place", 1.0, 0.9)], "Tangle mine set")),
    ("water.item.tangle_mine_burst", ([mc("entity.generic.explode", 0.6, 1.4), mc("entity.puffer_fish.blow_out", 1.0, 0.7)],
                                      "Tangle mine bursts")),
    ("water.item.pump_spray", ([mc("block.fire.extinguish", 1.0, 1.2), mc("entity.generic.splash", 0.8, 1.0)],
                               "Water pump sprays")),
    ("water.item.wolf_shield_thrust", ([mc("entity.player.attack.strong", 1.0, 1.1), mc("item.trident.hit", 0.8, 1.2)],
                                       "Spear thrusts through the shield notch")),
    ("water.item.betrothal_carve", ([mc("item.axe.scrape", 0.8, 1.6)], "Pendant carved")),
    ("water.item.betrothal_bond", ([mc("block.amethyst_block.chime", 1.0, 0.9), mc("entity.player.levelup", 0.5, 1.3)],
                                   "Betrothal sealed")),
    ("water.item.betrothal_partner_fell", ([mc("entity.wolf.howl", 0.6, 0.9)], "Your betrothed has fallen")),
    ("water.item.skiff_paddle", ([mc("entity.boat.paddle_water", 1.0, 0.8)], "Skiff poles through water")),
    ("water.ice_dodging.start", ([mc("entity.boat.paddle_water", 1.0, 0.7), mc("block.note_block.didgeridoo", 0.8, 0.8)],
                                 "Ice dodging begins")),
    ("water.ice_dodging.collision", ([mc("block.glass.hit", 1.0, 0.6)], "Boat grazes ice")),
    ("water.ice_dodging.finish", ([mc("ui.toast.challenge_complete", 0.8, 1.0)], "Ice dodging complete")),
    ("water.ice_dodging.mark", ([mc("item.brush.brushing.generic", 1.0, 1.2), mc("entity.player.levelup", 0.6, 0.8)],
                                "A mark is painted")),
])


def generated_file(cue):
    """Shared layout rule: cue water.a.b is generated to sounds/water/a/b.ogg (sound name
    avatarbending:water/a/b). Returns that sound name when the OGG exists, else None."""
    rel = cue.split(".")
    if os.path.isfile(os.path.join(ASSETS, "sounds", *rel) + ".ogg"):
        return "avatarbending:" + "/".join(rel)
    return None


def entry(alternatives, subtitle_key):
    return OrderedDict([
        ("subtitle", subtitle_key),
        ("sounds", [OrderedDict([("name", name), ("volume", vol), ("pitch", pitch), ("type", "event")])
                    for (name, vol, pitch) in alternatives]),
    ])


def build():
    sounds = OrderedDict()
    subtitles = OrderedDict()

    def put(cue, alternatives, subtitle):
        key = "subtitles.avatarbending." + cue
        sounds[cue] = entry(alternatives, key)
        subtitles[key] = subtitle

    for cue, (file_name, alternatives, subtitle) in HERO.items():
        ogg = os.path.join(HERO_DIR, file_name + ".ogg")
        if os.path.isfile(ogg):
            key = "subtitles.avatarbending." + cue
            sounds[cue] = OrderedDict([
                ("subtitle", key),
                ("sounds", [OrderedDict([("name", "avatarbending:water/" + file_name), ("stream", False)])]),
            ])
            subtitles[key] = subtitle
        else:
            put(cue, alternatives, subtitle)
    for cue, (alternatives, subtitle) in PALETTE.items():
        put(cue, alternatives, subtitle)
    for root, phases in FAMILIES.items():
        for phase, verb in PHASE_VERBS.items():
            put("water." + root + "." + phase, phases[phase], FAMILY_NAMES[root] + " " + verb)
    for cue, (alternatives, subtitle) in ITEMS.items():
        generated = generated_file(cue)
        if generated:
            key = "subtitles.avatarbending." + cue
            sounds[cue] = OrderedDict([
                ("subtitle", key),
                ("sounds", [OrderedDict([("name", generated), ("stream", False)])]),
            ])
            subtitles[key] = subtitle
        else:
            put(cue, alternatives, subtitle)
    return sounds, subtitles


def load(path):
    if not os.path.isfile(path):
        return OrderedDict()
    with open(path, encoding="utf-8") as fh:
        return json.load(fh, object_pairs_hook=OrderedDict)


def dump(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as fh:
        json.dump(data, fh, indent=2, ensure_ascii=False)
        fh.write("\n")


def main():
    sounds, subtitles = build()
    if set(FAMILIES) != set(FAMILY_NAMES) or len(FAMILIES) != 16:
        sys.exit("FAMILIES must list exactly the 16 roots of the architecture contract")

    existing = load(SOUNDS_JSON)
    merged = OrderedDict((k, v) for k, v in existing.items() if not k.startswith("water."))
    merged.update(sounds)
    dump(SOUNDS_JSON, merged)

    lang = load(LANG_JSON)
    lang_merged = OrderedDict((k, v) for k, v in lang.items()
                              if not k.startswith("subtitles.avatarbending.water."))
    lang_merged.update(subtitles)
    dump(LANG_JSON, lang_merged)

    heroes_as_files = sum(1 for c in HERO if os.path.isfile(os.path.join(HERO_DIR, HERO[c][0] + ".ogg")))
    print("wrote %d water sound events (%d hero cues as generated files) and %d subtitles"
          % (len(sounds), heroes_as_files, len(subtitles)))


if __name__ == "__main__":
    main()
