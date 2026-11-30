"""Generate every Avatar: Bending Arts waterbending sound cue through the ElevenLabs SFX API, and
write the water entries of sounds.json and the water subtitle block of en_us.json.

Water spec section 7 (sound palette): water cues SWELL (gathering draw, sloshing held mass, low
pressurized surge, wet slap, rolling loop); ice is a separate crystalline palette (the freeze is a
fast rising crystalline crackle that stops, then a low structural groan; dry shatter; travelling
tick of creeping ice; scraping sled hiss). Palette ids follow the shared id table
docs/superpowers/sdd/water-gear/sound-ids.md (water.impact, water.creeping_ice, water.sled,
water.steam, water.plant are the ids WaterSoundCues.Cue already plays). Lane rule: every cue is a real generation, no vanilla
composites. The cue ids are WaterSoundCatalog's (core/water/WaterSoundCatalog.java); this script's
CUES table must name exactly the same ids (WaterSoundCatalogTest and WaterSoundAssetsTest check it).

Credit discipline (same as build_scripts/generate_fire_sounds.py):
  * every cue is generated EXACTLY ONCE: a raw MP3 already in the cache directory is reused, never
    re-requested, and a cue whose OGG and manifest entry exist is skipped;
  * only a request that FAILED is retried (rate limits / 5xx wait and retry that one request);
  * a quota or credit error stops the whole run at once, keeping everything already generated.

Key: the ElevenLabs key comes only from the ELEVENLABS_API_KEY environment variable and is never
printed or stored. In a cloud session whose network proxy injects the key header for
api.elevenlabs.io, set ELEVENLABS_KEY_VIA_PROXY=1 instead: a placeholder is sent and replaced.

    python build_scripts/water/generate_water_sounds.py               # generate every missing cue
    python build_scripts/water/generate_water_sounds.py <file> ...    # only these cues (file stems)
    python build_scripts/water/generate_water_sounds.py --json-only   # no requests: rewrite JSON only

Outputs: src/main/resources/assets/avatarbending/sounds/water/<file>.ogg (mono 44.1 kHz Vorbis,
verified with ffprobe), build_scripts/water_sounds_manifest.json (provenance record and the
WaterSoundAssetsTest oracle; entries are merged by name, never dropped), the water.* entries of
assets/avatarbending/sounds.json (other elements untouched) and the contiguous
subtitles.avatarbending.water.* block of en_us.json (no other line is touched).
"""

import json
import os
import subprocess
import sys
import threading
import time
import urllib.error
import urllib.request
from collections import OrderedDict
from concurrent.futures import ThreadPoolExecutor

KEY_ENV = "ELEVENLABS_API_KEY"
PROXY_ENV = "ELEVENLABS_KEY_VIA_PROXY"
API = "https://api.elevenlabs.io/v1/sound-generation"
HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending")
OUT_DIR = os.path.join(ASSETS, "sounds", "water")
SOUNDS_JSON = os.path.join(ASSETS, "sounds.json")
LANG_JSON = os.path.join(ASSETS, "lang", "en_us.json")
MANIFEST = os.path.join(ROOT, "build_scripts", "water_sounds_manifest.json")
# Outside the worktree on purpose: paid-for raw MP3s survive worktree changes.
CACHE_DIR = os.environ.get("WATER_SFX_CACHE", "/home/user/water_sfx_cache")
WORKERS = 3
MAX_ATTEMPTS = 5

WATER = (" Avatar: The Last Airbender waterbending sound effect: water that swells and surges rather "
         "than strikes, clean and close, controlled by a bender, no voice, no music.")
ICE = (" Avatar: The Last Airbender waterbending sound effect, ice palette: crisp crystalline glassy "
       "ice, close and dry, no voice, no music.")
SPIRIT = (" Avatar: The Last Airbender waterbending sound effect: soft, luminous and calm, "
          "non-percussive, no melody, no voice, no music.")
BLOOD = (" Avatar: The Last Airbender bloodbending sound effect: dark, close, organic and deeply "
         "unsettling, unlike any water sound, no voice, no screams, no music.")
PLANT = (" Avatar: The Last Airbender Foggy Swamp plantbending sound effect: wet living vines, "
         "leaves and roots moved by waterbending, no voice, no music.")
TRIBE = (" Avatar: The Last Airbender Water Tribe sound effect, polar setting, natural materials, "
         "no voice, no music.")


def cue(cue_id, kind, beat, prompt, seconds, loop=False, influence=0.6, ref=None):
    return dict(cue=cue_id, kind=kind, beat=beat, prompt=prompt, seconds=seconds, loop=loop,
                influence=influence, ref=ref)


def file_name(cue_id):
    """water.water_whip.release -> water_whip_release; water.item.boomerang_throw -> item_boomerang_throw."""
    assert cue_id.startswith("water."), cue_id
    return cue_id[len("water."):].replace(".", "_")


# --------------------------------------------------------------------------------------------------
# Hero cues (the eight of ruling P-9), then the shared palette.
# --------------------------------------------------------------------------------------------------
HERO = [
    cue("water.release", "hero", "the element's signature release: low pressurized surge",
        "A heavy held mass of water driven forward in one low pressurized surge: a deep swelling "
        "rush that builds from a soft slosh into a powerful forward push and ends in a soft wet "
        "slap. Deep and controlled, never an explosion." + WATER, 1.6),
    cue("water.ice_freeze", "hero", "every R press: water freezes solid",
        "Water freezing solid in an instant: a fast rising crystalline crackle of ice forming that "
        "suddenly stops dead, a beat of silence, then a low deep structural groan of fresh ice "
        "taking its own weight." + ICE, 2.2, influence=0.7),
    cue("water.whip", "hero", "Water Whip release: rising draw into a sharp liquid crack",
        "A whip made of water: a quick rising draw of water pulled up out of a pool and swung, "
        "ending in a sharp liquid crack like a wet bullwhip snapping, with a fine spray of droplets "
        "after. Unmistakably water, not fire and not leather." + WATER, 1.3, influence=0.7),
    cue("water.ice_breath", "hero", "Ice Breath: inhale, held silence, hissing exhale, frost spreads",
        "A long slow inhale with real breath noise, a short held silence, then a soft steady hissing "
        "exhale of freezing vapor that turns into a thin crackle of frost spreading outward across "
        "a surface. Intimate and quiet, breath only, no words." + ICE, 4.5, influence=0.55),
    cue("water.spout_loop", "hero", "Water Spout: rotating column, seamless loop",
        "A deep rotating rumble of a spinning column of water with a hollow core, like a whirlpool "
        "standing upright and churning steadily under a rider, continuous rushing water circling "
        "around. Even and constant, no swell at the start, no fade at the end, seamless loop."
        + WATER, 3.0, loop=True, influence=0.5),
    cue("water.healing", "hero", "Healing: soft sustained chime with a watery shimmer",
        "A soft sustained crystal chime with a gentle watery shimmer, like silvery-blue light "
        "moving through clear water held over a wound, slowly glowing and fading." + SPIRIT, 3.0,
        influence=0.55),
    cue("water.bloodbending", "hero", "Bloodbending: low wet pulse at heartbeat tempo, loop",
        "A low wet thick pulse at slow heartbeat tempo, two beats per second pair like a heartbeat, "
        "fleshy and muffled, with a faint creaking tension of a body held against its will under "
        "it. Steady tempo, seamless loop." + BLOOD, 3.0, loop=True, influence=0.6),
    cue("water.full_moon", "hero", "the full moon rises (ambient cue)",
        "An ambient swell for a full moon rising over a frozen sea at night: a slow deep tone like "
        "cold wind over still water, with a faint high glassy shimmer of ice that rises, glows and "
        "resolves softly. Vast, calm and reverent." + SPIRIT, 4.5, influence=0.45),
]

PALETTE = [
    cue("water.draw", "palette", "palette: water pulled up out of a source",
        "Water being drawn up out of a pool by a bender: a gathering rising gurgle and swell, water "
        "lifting and pulling away from the surface, getting louder as it rises." + WATER, 1.3),
    cue("water.hold_slosh", "palette", "palette: held mass of water, loop",
        "A heavy floating mass of water held in the air and sloshing slowly, deep liquid weight "
        "rolling and swirling in place, gentle and continuous, seamless loop." + WATER, 3.0, loop=True),
    cue("water.impact", "palette", "palette: wet slap on impact",
        "A thick body of water hitting a target hard: a heavy wet slap and splash with droplets "
        "spattering down, short and punchy." + WATER, 0.8),
    cue("water.stream_loop", "palette", "palette: rolling stream of bent water, loop",
        "A rolling stream of water flowing through the air, a steady rushing burble and swirl, like "
        "a river with no banks, continuous, seamless loop." + WATER, 3.0, loop=True),
    cue("water.ice_shatter", "palette", "palette: dry ice shatter",
        "A block of ice shattering: a dry hard crack and burst with a spray of small ice fragments "
        "tinkling and skittering away." + ICE, 1.0),
    cue("water.ice_groan", "palette", "palette: low structural groan of ice",
        "A low deep structural groan of a large mass of ice settling under its own weight, a slow "
        "creaking moan like a frozen lake shifting, with a faint high crackle." + ICE, 1.6),
    cue("water.creeping_ice", "palette", "palette: creeping ice racing along the ground",
        "Creeping ice racing away across the ground: a fast travelling series of crisp ticking "
        "crackles that moves away from the listener and gets quieter as it goes." + ICE, 1.2),
    cue("water.sled", "palette", "palette: ice sled scraping hiss, loop",
        "A sled of ice gliding fast over an ice surface: a continuous scraping hiss with a smooth "
        "gritty rush, steady speed, seamless loop." + ICE, 3.0, loop=True),
    cue("water.steam", "palette", "palette: water flashing into steam",
        "Water flashing into steam: a sudden rising hiss and soft billowing whoosh of hot vapor "
        "puffing out and spreading, fading to a gentle hiss." + WATER, 1.3),
    cue("water.plant", "palette", "palette: vines and leaves seized and moved",
        "Wet vines, leaves and roots seized and whipped into motion: a thick rustling creak of "
        "living plants writhing and stretching, wet fibrous snapping." + PLANT, 1.3),
    cue("water.plant_wither", "palette", "palette: plants drained dry",
        "Plants drained of their water: a soft dry crackling wither of leaves curling up and "
        "crumbling, with a faint trickle of water being pulled out of them." + PLANT, 1.4),
    cue("water.frost_spread", "palette", "palette: frost spreading across a surface",
        "Frost spreading quickly across a surface: a delicate rising crystalline crackle like ice "
        "ferns growing on glass, fine and sparkling, then still." + ICE, 1.2),
]

# --------------------------------------------------------------------------------------------------
# The 16 ability families x windup / release / impact / loop. A family beat that IS a hero sound
# references the hero event in sounds.json instead of a second generation (ref=...).
# --------------------------------------------------------------------------------------------------
FAMILY_NAMES = OrderedDict([
    ("stream_the_water", "Stream the Water"), ("water_bullet", "Water Bullet"),
    ("water_whip", "Water Whip"), ("water_shield", "Water Shield"), ("ice_claws", "Ice Claws"),
    ("water_cloak", "Water Cloak"), ("ice_spear", "Ice Spear"), ("ice_prison", "Ice Prison"),
    ("ice_sled", "Ice Sled"), ("ice_breath", "Ice Breath"), ("water_spout", "Water Spout"),
    ("water_rings", "Water Rings"), ("phase_change", "Phase Change"), ("healing", "Healing"),
    ("plantbending", "Plantbending"), ("bloodbending", "Bloodbending"),
])
PHASES = ["windup", "release", "impact", "loop"]
PHASE_VERBS = {"windup": "gathers", "release": "is released", "impact": "strikes", "loop": "flows"}


def fam(root, phase, prompt, seconds=None, influence=0.6, ref=None):
    default = {"windup": 1.3, "release": 1.2, "impact": 0.9, "loop": 3.0}[phase]
    return cue("water.%s.%s" % (root, phase), "family", "%s %s" % (FAMILY_NAMES[root], phase), prompt,
               seconds or default, loop=(phase == "loop"), influence=influence, ref=ref)


FAMILY = [
    # 1 Stream the Water
    fam("stream_the_water", "windup",
        "Water lifted out of a pool as both palms rise slowly: a soft swelling gurgle and trickle as "
        "a mass of water peels off the surface and rises into the air." + WATER),
    fam("stream_the_water", "release",
        "A held stream of water sent flowing outward in a long smooth arc: a swelling rush of "
        "flowing water that pours away from the listener." + WATER),
    fam("stream_the_water", "impact",
        "A stream of water splashing down onto stone: a soft wet splatter and spreading splash, "
        "gentle, then dripping." + WATER, 0.9),
    fam("stream_the_water", "loop",
        "A small mass of water orbiting a bender's hand in the air: a light continuous swirling "
        "burble and slosh circling round and round, seamless loop." + WATER),
    # 2 Water Bullet
    fam("water_bullet", "windup",
        "A held mass of water compressed between two palms: a swelling squeeze of water tightening "
        "into a dense ball, a rising pressurized gurgle." + WATER, 1.1),
    fam("water_bullet", "release",
        "A dense ball of compressed water fired forward from a two-palm push: a short powerful "
        "pressurized whoosh of water shooting away fast." + WATER, 0.9),
    fam("water_bullet", "impact",
        "A fast water bullet hitting a body: a hard heavy wet smack that bursts into a splash and "
        "spray." + WATER, 0.8),
    fam("water_bullet", "loop",
        "A compact ball of pressurized water held and spinning tightly in the air, a dense "
        "churning swirl with a faint pressure hum, seamless loop." + WATER),
    # 3 Water Whip
    fam("water_whip", "windup",
        "A tendril of water being drawn up and coiled back behind a turning bender: a rising "
        "flowing swoosh of water stretching out, building tension before a strike." + WATER, 1.0),
    fam("water_whip", "release", "references the hero whip", ref="water.whip"),
    fam("water_whip", "impact",
        "The tip of a water whip lashing across a target: a stinging wet slap with a short spatter "
        "of droplets." + WATER, 0.7),
    fam("water_whip", "loop",
        "A long tendril of water trailing and swaying through the air, a continuous flowing ripple "
        "and swish of water, seamless loop." + WATER),
    # 4 Water Shield
    fam("water_shield", "windup",
        "Water swept up into a circle in front of a bender: a rising circular swirl of water "
        "gathering and flattening into a spinning disc." + WATER),
    fam("water_shield", "release",
        "A compressed disc of water snapping into place as a shield: a firm swelling whoosh of "
        "water spreading wide and locking tight with a dense liquid thrum." + WATER),
    fam("water_shield", "impact",
        "A projectile striking a thick wall of compressed water and being turned aside: a deep "
        "muffled wet thud with a heavy splash and swirl." + WATER),
    fam("water_shield", "loop",
        "A shield of compressed water spinning steadily in place, a low continuous churning swirl "
        "of water, dense and protective, seamless loop." + WATER),
    # 5 Ice Claws
    fam("ice_claws", "windup",
        "Water spiralling around each finger of a hand and condensing out of the air: a fine "
        "swirling trickle that quickly freezes with tiny crystalline crackles." + ICE),
    fam("ice_claws", "release",
        "Ice claws locking onto the fingers with a sharp snap: a quick bright crystalline crackle "
        "ending in a hard icy click as the claws set." + ICE, 0.8),
    fam("ice_claws", "impact",
        "Sharp ice claws raking across a target: a quick scraping slash of ice with a brittle "
        "chip and tinkle of small fragments." + ICE, 0.7),
    fam("ice_claws", "loop",
        "Ice claws held ready on a hand, a faint continuous creaking of cold ice with tiny "
        "intermittent crystalline ticks, very quiet, seamless loop." + ICE),
    # 6 Water Cloak
    fam("water_cloak", "windup",
        "Water climbing up a bender's back and spreading across the shoulders: a swelling rising "
        "rush and slosh of a large body of water wrapping around a person." + WATER, 1.5),
    fam("water_cloak", "release",
        "Several water tentacles lashing out at once from a cloak of water: overlapping heavy "
        "liquid whooshes of thick water arms shooting outward." + WATER, 1.2),
    fam("water_cloak", "impact",
        "A thick tentacle of water grabbing and squeezing a target: a heavy wet wrapping slap and "
        "a tightening squelch of water." + WATER, 0.9),
    fam("water_cloak", "loop",
        "A cloak of water with six tentacle arms writhing around a bender, a continuous heavy "
        "sloshing and undulating swirl of water, seamless loop." + WATER),
    # 7 Ice Spear
    fam("ice_spear", "windup",
        "A stream of water pulled into a line and freezing into a spike: a rising flow of water "
        "that tightens into a sharp crystalline crackle as it hardens." + ICE),
    fam("ice_spear", "release",
        "A spear of ice fired forward: a sharp whistling whoosh of a solid ice spike cutting "
        "through the air, fast and clean." + ICE, 0.9),
    fam("ice_spear", "impact",
        "An ice spear driving into a target: a hard piercing crack and thunk of ice striking, with "
        "a splintering burst of shards." + ICE, 0.9),
    fam("ice_spear", "loop",
        "A cold solid ice spike hanging in the air, a faint continuous creaking and icy hum with "
        "occasional tiny crackles, seamless loop." + ICE),
    # 8 Ice Prison
    fam("ice_prison", "windup",
        "Water rushing in to envelop a target before it is sealed: a swelling surge of water "
        "rising and wrapping around a body, building to a crest." + WATER, 1.3),
    fam("ice_prison", "release",
        "A dome of water around a target sealing into solid ice: a rapid rising crystalline "
        "crackle racing all around that locks shut with a hard icy snap." + ICE, 1.4),
    fam("ice_prison", "impact",
        "A trapped figure striking the inside of an ice prison: a dull heavy thump against thick "
        "ice with a faint cracking creak." + ICE, 0.9),
    fam("ice_prison", "loop",
        "A thick shell of ice holding a captive, slow continuous creaks and strained ice "
        "groaning softly under pressure, seamless loop." + ICE),
    # 9 Ice Sled
    fam("ice_sled", "windup",
        "A bender crouching low and sweeping a hand over the ground to lay a sheet of ice: a fast "
        "spreading crackle of water freezing flat underfoot." + ICE, 1.2),
    fam("ice_sled", "release",
        "Pushing off on a sled of ice: a quick scraping launch that accelerates into a rushing "
        "glide over ice." + ICE, 1.1),
    fam("ice_sled", "impact",
        "An ice sled slamming into an obstacle and breaking apart: a hard crunch of ice with "
        "chunks scattering and skidding away." + ICE, 0.9),
    fam("ice_sled", "loop",
        "Riding fast on a surfboard of ice over water and snow, a continuous high scraping hiss "
        "with a rushing slush underneath, steady, seamless loop." + ICE),
    # 10 Ice Breath
    fam("ice_breath", "windup",
        "A deep slow diaphragmatic inhale through the mouth, real breath noise, ending in a held "
        "beat of silence. Breath only, no words." + ICE, 1.6, influence=0.55),
    fam("ice_breath", "release",
        "A long steady exhale of freezing breath: a soft cold hissing blow of vapor that crackles "
        "faintly as frost forms in the air. Breath only, no words." + ICE, 1.6, influence=0.55),
    fam("ice_breath", "impact",
        "Freezing mist reaching a target and freezing it in place: a quick spreading crackle of "
        "frost glazing over a surface with a brittle tight creak." + ICE, 1.0),
    fam("ice_breath", "loop",
        "A drifting cloud of freezing mist, a faint continuous cold airy hiss with tiny "
        "sparkling ice crystal ticks, seamless loop." + ICE),
    # 11 Water Spout
    fam("water_spout", "windup",
        "A column of water beginning to coil up from the sea beneath a bender: a deep swelling "
        "churn and rising rush of water spiralling upward." + WATER, 1.6),
    fam("water_spout", "release",
        "A spinning drill of water shot forward like a horizontal tornado: a powerful roaring "
        "rotating rush of water boring ahead." + WATER, 1.3),
    fam("water_spout", "impact",
        "A spinning column of water grinding into stone: a heavy drilling churn and spray of "
        "water against rock with a gritty crunch." + WATER, 1.1),
    fam("water_spout", "loop", "references the hero spout loop", ref="water.spout_loop"),
    # 12 Water Rings
    fam("water_rings", "windup",
        "Water pulled into horizontal rings around a bender's body: rising circular swooshes of "
        "water whirling into place at three heights." + WATER, 1.3),
    fam("water_rings", "release",
        "A ring of water sharpening into a spinning razor and flung outward: a fast whirring "
        "hiss of thin spinning water with a slicing edge." + WATER, 1.0),
    fam("water_rings", "impact",
        "A thin razor ring of water cutting into a target: a sharp slicing wet swish and splash." + WATER,
        0.7),
    fam("water_rings", "loop",
        "Rings of water orbiting a person continuously, a smooth circular whooshing flow passing "
        "around and around, rhythmic and calm, seamless loop." + WATER),
    # 13 Phase Change
    fam("phase_change", "windup",
        "A master waterbender seizing control of moving water mid-flight: a sudden deep swelling "
        "pull, water slowing and bending to a new will, a rising tense hum." + WATER, 1.2),
    fam("phase_change", "release",
        "Moving water flipped into ice in an instant: a sharp sudden crystalline flash freeze that "
        "locks with a hard crack, as a stream becomes a solid sheet." + ICE, 1.1),
    fam("phase_change", "impact",
        "Ice suddenly melting back into water: a quick soft cracking slump into a gushing wet "
        "splash." + WATER, 0.9),
    fam("phase_change", "loop",
        "A sheet of ice under a sliding bender, a smooth continuous gliding swish over ice with a "
        "faint wet slush, seamless loop." + ICE),
    # 14 Healing
    fam("healing", "windup",
        "Hands lifting water that clings to the palms: a gentle rising trickle and soft liquid "
        "shimmer as water coats the hands and begins to glow." + SPIRIT, 1.4),
    fam("healing", "release", "references the hero healing chime", ref="water.healing"),
    fam("healing", "impact",
        "A wound closing under glowing water: a delicate rising crystal ring and soft watery "
        "sparkle that settles into calm." + SPIRIT, 1.2),
    fam("healing", "loop",
        "Glowing healing water moving slowly along a limb, a soft sustained shimmering hum with "
        "gentle liquid swirls, warm and calm, seamless loop." + SPIRIT, influence=0.5),
    # 15 Plantbending
    fam("plantbending", "windup",
        "Roots and vines stirring and rising from swamp ground: a creaking wet rustle of plants "
        "pulling free of mud and lifting." + PLANT, 1.3),
    fam("plantbending", "release",
        "A mass of vines lashing out toward a target: a heavy whipping rush of wet vines and "
        "leaves surging forward." + PLANT, 1.1),
    fam("plantbending", "impact",
        "Vines wrapping and binding a target: a tight creaking squeeze and wet fibrous snap of "
        "plants cinching around a body." + PLANT, 1.0),
    fam("plantbending", "loop",
        "A huge vine creature built of swamp plants breathing and shifting, continuous slow "
        "creaking of wood and leaves with dripping water, seamless loop." + PLANT),
    # 16 Bloodbending
    fam("bloodbending", "windup",
        "The blood inside a body being seized: a low rising wet throb, tightening tendons "
        "creaking, a slow sinister swell building to a grip." + BLOOD, 1.4),
    fam("bloodbending", "release",
        "A body jerked like a marionette: a sudden abrupt wet lurch, a sharp creak of strained "
        "joints and a thick muffled pulse." + BLOOD, 1.0),
    fam("bloodbending", "impact",
        "A held body slammed against the ground by an unseen force: a heavy dull thud with a "
        "low wet throb after it." + BLOOD, 0.9),
    fam("bloodbending", "loop", "references the hero heartbeat pulse", ref="water.bloodbending"),
]

# Item and culture cues (water spec sections 5 and 6) belong to the gear lane, which appends its own
# ids to WaterSoundCatalog's extension point and generates them with its own script. Never generate a
# cue here that the gear lane owns, and never one under two names.

# Item and culture cues (water spec sections 5 and 6), owned by lane-water-gear: appended to
# WaterSoundCatalog.ITEM_AND_CULTURE and generated ONCE by the gear lane with these prompts (its
# 2026-11-30 run: one proof cue, then 20; 168 credits). They live in this one table, manifest and
# sounds.json writer so there is a single water catalog; a re-run skips them (manifest + OGG present).
ITEM = [
    cue('water.item.water_skin_fill', "item", 'Water skin fills',
        'Filling a soft leather water skin from a cold pool: a gulping glug of water pouring into a pouch, the leather swelling and creaking, a final small slosh as a cork stopper is pushed in. Sound effect for an Avatar: The Last Airbender style Water Tribe game, polar coast, natural materials (bone, whale tooth, seal leather, ice, wood), clean and close, no voice, no music.', 1.6, influence=0.55),
    cue('water.item.spring_draw', "item", 'Spirit water is drawn',
        'Drawing glowing spirit water from a sacred pond into a small glass vial: a delicate trickle, a soft bright shimmer like tiny bells under water, calm and reverent. Sound effect for an Avatar: The Last Airbender style Water Tribe game, polar coast, natural materials (bone, whale tooth, seal leather, ice, wood), clean and close, no voice, no music.', 2.0, influence=0.55),
    cue('water.item.vial_revive', "item", 'Spirit water revives',
        'Mystical spirit water bringing a fallen warrior back to life: a deep soft inhale of light, a rising watery shimmer with chime overtones swelling into a warm glowing bloom, then calm. Sound effect for an Avatar: The Last Airbender style Water Tribe game, polar coast, natural materials (bone, whale tooth, seal leather, ice, wood), clean and close, no voice, no music.', 2.5, influence=0.55),
    cue('water.item.battle_club_disarm', "item", 'Club hooks a weapon away',
        'A heavy bone war club hooks an enemy weapon and wrenches it away: a hard wooden-bone clack, a scraping twist, and a weapon clattering away. Sound effect for an Avatar: The Last Airbender style Water Tribe game, polar coast, natural materials (bone, whale tooth, seal leather, ice, wood), clean and close, no voice, no music.', 1.0, influence=0.55),
    cue('water.item.jaw_blade_sense', "item", 'Jaw blade hums',
        'A blade carved from a shark jaw quietly hums as it senses footsteps through the ice: a low dry resonant buzz with faint ticking vibrations, eerie and subtle. Sound effect for an Avatar: The Last Airbender style Water Tribe game, polar coast, natural materials (bone, whale tooth, seal leather, ice, wood), clean and close, no voice, no music.', 1.2, influence=0.55),
    cue('water.item.boomerang_throw', "item", 'Boomerang thrown',
        'A wooden boomerang thrown hard: a sharp release snap then a fast spinning whirr whooshing away into the distance with doppler. Sound effect for an Avatar: The Last Airbender style Water Tribe game, polar coast, natural materials (bone, whale tooth, seal leather, ice, wood), clean and close, no voice, no music.', 1.0, influence=0.55),
    cue('water.item.boomerang_catch', "item", 'Boomerang returns',
        'A spinning wooden boomerang whirring back and caught in a gloved hand: rising whirr, then a solid leather slap of the catch. Sound effect for an Avatar: The Last Airbender style Water Tribe game, polar coast, natural materials (bone, whale tooth, seal leather, ice, wood), clean and close, no voice, no music.', 1.0, influence=0.55),
    cue('water.item.flower_star_throw', "item", 'Flower star flies',
        'A small frozen flower-shaped throwing star flicked from the fingers: a crisp tiny whip of air with a faint icy crystalline tinkle. Sound effect for an Avatar: The Last Airbender style Water Tribe game, polar coast, natural materials (bone, whale tooth, seal leather, ice, wood), clean and close, no voice, no music.', 0.6, influence=0.55),
    cue('water.item.flower_star_shatter', "item", 'Flower star shatters',
        'A small ice throwing star striking stone and shattering: a bright crisp crack and a sprinkle of tiny ice shards tinkling on the ground. Sound effect for an Avatar: The Last Airbender style Water Tribe game, polar coast, natural materials (bone, whale tooth, seal leather, ice, wood), clean and close, no voice, no music.', 0.8, influence=0.55),
    cue('water.item.tangle_mine_arm', "item", 'Tangle mine set',
        'Setting a floating bamboo and seaweed contact mine on water: a wooden knock, a rope cinched tight, a small splash as it settles and bobs. Sound effect for an Avatar: The Last Airbender style Water Tribe game, polar coast, natural materials (bone, whale tooth, seal leather, ice, wood), clean and close, no voice, no music.', 1.0, influence=0.55),
    cue('water.item.tangle_mine_burst', "item", 'Tangle mine bursts',
        'A tangle mine bursting on contact: a muffled underwater thump, a big splash, and wet seaweed ropes whipping out and snaring, no fire, no metal debris. Sound effect for an Avatar: The Last Airbender style Water Tribe game, polar coast, natural materials (bone, whale tooth, seal leather, ice, wood), clean and close, no voice, no music.', 1.4, influence=0.55),
    cue('water.item.pump_spray', "item", 'Water pump sprays',
        'A hand-cranked wooden water pump dousing a fire: rhythmic wooden creak, a pressurised water spray hissing on flames and steam rising. Sound effect for an Avatar: The Last Airbender style Water Tribe game, polar coast, natural materials (bone, whale tooth, seal leather, ice, wood), clean and close, no voice, no music.', 1.8, influence=0.55),
    cue('water.item.wolf_shield_thrust', "item", 'Spear thrusts through the shield notch',
        'A bone-tipped spear thrust through the notch of a round wooden wolf-head shield after a block: a dull wooden shield thud immediately followed by a fast stabbing whoosh and a hit. Sound effect for an Avatar: The Last Airbender style Water Tribe game, polar coast, natural materials (bone, whale tooth, seal leather, ice, wood), clean and close, no voice, no music.', 0.9, influence=0.55),
    cue('water.item.betrothal_carve', "item", 'Pendant carved',
        'Carving a small stone betrothal pendant with a knife: careful scraping and light chipping of a soft stone, a gentle brush of dust blown off. Sound effect for an Avatar: The Last Airbender style Water Tribe game, polar coast, natural materials (bone, whale tooth, seal leather, ice, wood), clean and close, no voice, no music.', 1.6, influence=0.55),
    cue('water.item.betrothal_bond', "item", 'Betrothal sealed',
        'A betrothal necklace fastened and a promise sealed: a soft ribbon tie, a warm gentle chime that blooms and fades, tender and hopeful. Sound effect for an Avatar: The Last Airbender style Water Tribe game, polar coast, natural materials (bone, whale tooth, seal leather, ice, wood), clean and close, no voice, no music.', 1.8, influence=0.55),
    cue('water.item.betrothal_partner_fell', "item", 'Your betrothed has fallen',
        'A sorrowful distant omen that a loved one has fallen: a low cold wind gust and a single long mournful bone-flute tone fading out. Sound effect for an Avatar: The Last Airbender style Water Tribe game, polar coast, natural materials (bone, whale tooth, seal leather, ice, wood), clean and close, no voice, no music.', 2.2, influence=0.55),
    cue('water.item.skiff_paddle', "item", 'Skiff poles through water',
        "A flat-bottomed swamp skiff propelled through murky water by a bender's rigid stroke: a rhythmic deep water push and gurgle against a wooden hull. Sound effect for an Avatar: The Last Airbender style Water Tribe game, polar coast, natural materials (bone, whale tooth, seal leather, ice, wood), clean and close, no voice, no music.", 1.4, influence=0.55),
    cue('water.ice_dodging.start', "item", 'Ice dodging begins',
        'The start of a rite of passage boat run between icebergs: a low Water Tribe horn call over open polar sea, a canoe paddle dipping in. Sound effect for an Avatar: The Last Airbender style Water Tribe game, polar coast, natural materials (bone, whale tooth, seal leather, ice, wood), clean and close, no voice, no music.', 2.2, influence=0.55),
    cue('water.ice_dodging.collision', "item", 'Boat grazes ice',
        'A small wooden sailboat grazing an iceberg: a hollow wooden knock and a long grinding scrape of hull against ice. Sound effect for an Avatar: The Last Airbender style Water Tribe game, polar coast, natural materials (bone, whale tooth, seal leather, ice, wood), clean and close, no voice, no music.', 1.0, influence=0.55),
    cue('water.ice_dodging.finish', "item", 'Ice dodging complete',
        'A boat run through the ice field completed: water rushing out into calm open sea and a short proud rising horn flourish. Sound effect for an Avatar: The Last Airbender style Water Tribe game, polar coast, natural materials (bone, whale tooth, seal leather, ice, wood), clean and close, no voice, no music.', 2.0, influence=0.55),
    cue('water.ice_dodging.mark', "item", 'A mark is painted',
        'A ceremonial mark painted on a forehead with a brush dipped in blue pigment: a soft wet brush stroke, then a deep warm resonant drum hit of honor. Sound effect for an Avatar: The Last Airbender style Water Tribe game, polar coast, natural materials (bone, whale tooth, seal leather, ice, wood), clean and close, no voice, no music.', 1.8, influence=0.55),
]

CUES = OrderedDict((file_name(c["cue"]), c) for c in HERO + PALETTE + FAMILY + ITEM)

# Subtitles (en_us). Family subtitles are derived from FAMILY_NAMES and PHASE_VERBS.
SUBTITLES = {
    "water.release": "Water surges", "water.ice_freeze": "Water freezes solid",
    "water.whip": "Water whip cracks", "water.ice_breath": "Frost breath exhales",
    "water.spout_loop": "Water spout churns", "water.healing": "Healing water shimmers",
    "water.bloodbending": "A wet pulse throbs", "water.full_moon": "The full moon rises",
    "water.draw": "Water is drawn up", "water.hold_slosh": "Held water sloshes",
    "water.impact": "Water slaps", "water.stream_loop": "Water streams",
    "water.ice_shatter": "Ice shatters", "water.ice_groan": "Ice groans",
    "water.creeping_ice": "Ice creeps", "water.sled": "Ice scrapes",
    "water.steam": "Steam hisses", "water.plant": "Plants writhe",
    "water.plant_wither": "Plants wither", "water.frost_spread": "Frost spreads",
}

def subtitle(c):
    cid = c["cue"]
    if c["kind"] == "family":
        _, root, phase = cid.split(".")
        return FAMILY_NAMES[root] + " " + PHASE_VERBS[phase]
    if c["kind"] == "item":
        return c["beat"]
    return SUBTITLES[cid]


# --------------------------------------------------------------------------------------------------
# Generation (modelled on build_scripts/generate_fire_sounds.py)
# --------------------------------------------------------------------------------------------------
class QuotaExhausted(Exception):
    pass


stop_event = threading.Event()
stats_lock = threading.Lock()
stats = {"requests": 0, "retries_of_failures": 0, "credits": 0}


def read_key():
    key = os.environ.get(KEY_ENV, "").strip()
    if key:
        return key
    if os.environ.get(PROXY_ENV) == "1":
        return "proxy-injected"
    sys.exit(f"{KEY_ENV} is not set (or set {PROXY_ENV}=1 where a proxy injects the key). Nothing was requested.")


def request_mp3(key, spec, with_loop):
    payload = {"text": spec["prompt"], "duration_seconds": spec["seconds"],
               "prompt_influence": spec["influence"]}
    if with_loop:
        payload["loop"] = True
        payload["model_id"] = "eleven_text_to_sound_v2"
    req = urllib.request.Request(
        API, data=json.dumps(payload).encode("utf-8"),
        headers={"xi-api-key": key, "Content-Type": "application/json"}, method="POST")
    with urllib.request.urlopen(req, timeout=180) as resp:
        return resp.read(), resp.headers.get("character-cost")


def is_quota_error(code, body):
    b = body.lower()
    return code == 402 or "quota" in b or "credit" in b or "insufficient" in b


def generate(key, name, spec):
    """Returns (mp3_path, info). Generated at most once: an existing cached MP3 is reused."""
    mp3 = os.path.join(CACHE_DIR, name + ".mp3")
    if os.path.exists(mp3) and os.path.getsize(mp3) > 0:
        return mp3, {"reused_cached_mp3": True}
    with_loop = spec["loop"]
    last_err = None
    for attempt in range(1, MAX_ATTEMPTS + 1):
        if stop_event.is_set():
            raise QuotaExhausted("stopped: quota exhausted earlier in this run")
        with stats_lock:
            stats["requests"] += 1
            if attempt > 1:
                stats["retries_of_failures"] += 1
        try:
            data, cost = request_mp3(key, spec, with_loop)
            if len(data) < 512:
                raise RuntimeError("response too small to be audio (%d bytes)" % len(data))
            tmp = mp3 + ".part"
            with open(tmp, "wb") as fh:
                fh.write(data)
            os.replace(tmp, mp3)
            if cost and cost.isdigit():
                with stats_lock:
                    stats["credits"] += int(cost)
            return mp3, {"attempts": attempt, "character_cost": cost, "loop_flag_sent": with_loop}
        except urllib.error.HTTPError as e:
            body = e.read().decode("utf-8", "replace")[:300]
            last_err = "HTTP %d %s" % (e.code, body)
            if is_quota_error(e.code, body):
                stop_event.set()
                raise QuotaExhausted(last_err)
            if e.code == 429 or e.code >= 500:
                time.sleep(5 * attempt)
                continue
            if e.code in (400, 422) and with_loop and "loop" in body.lower():
                with_loop = False  # model rejected the loop flag; the failed request cost nothing
                continue
            break
        except QuotaExhausted:
            raise
        except Exception as e:  # network error: nothing was generated
            last_err = repr(e)[:300]
            time.sleep(3 * attempt)
    raise RuntimeError(last_err)


def ogg_path(name):
    return os.path.join(OUT_DIR, name + ".ogg")


def to_ogg(mp3, name):
    ogg = ogg_path(name)
    subprocess.run(["ffmpeg", "-y", "-i", mp3, "-ac", "1", "-ar", "44100", "-c:a", "libvorbis",
                    "-q:a", "5", ogg], check=True, capture_output=True)
    return ogg


def probe(ogg):
    r = subprocess.run(["ffprobe", "-v", "error", "-show_entries",
                        "stream=codec_name,channels,sample_rate:format=duration", "-of", "json", ogg],
                       capture_output=True, text=True, check=True)
    j = json.loads(r.stdout)
    s = j["streams"][0]
    return {"codec": s["codec_name"], "channels": s["channels"], "sample_rate": s["sample_rate"],
            "actual_seconds": round(float(j["format"]["duration"]), 2)}


def base_entry(name, spec):
    return {"name": name, "cue": spec["cue"], "kind": spec["kind"], "beat": spec["beat"],
            "prompt": spec["prompt"], "duration": spec["seconds"], "loop": spec["loop"],
            "influence": spec["influence"], "file": "sounds/water/%s.ogg" % name}


def run_one(key, name, spec):
    entry = base_entry(name, spec)
    try:
        mp3, info = generate(key, name, spec)
        entry.update(info)
        ogg = to_ogg(mp3, name)
        entry["bytes"] = os.path.getsize(ogg)
        entry["probe"] = probe(ogg)
        ok = (entry["bytes"] > 0 and abs(entry["probe"]["actual_seconds"] - spec["seconds"])
              <= max(0.6, spec["seconds"] * 0.35)
              and entry["probe"]["codec"] == "vorbis" and entry["probe"]["channels"] == 1
              and entry["probe"]["sample_rate"] == "44100")
        entry["success"] = bool(ok)
        entry["check"] = "ok" if ok else "length/format outside tolerance (kept, not redone)"
    except Exception as e:
        entry["success"] = False
        entry["error"] = str(e)[:300]
        print("FAILED", name, entry["error"], flush=True)
        return entry
    print("done", name, entry["probe"]["actual_seconds"], "s", "cost", entry.get("character_cost"),
          flush=True)
    return entry


def load_manifest():
    if not os.path.isfile(MANIFEST):
        return OrderedDict(), []
    with open(MANIFEST, encoding="utf-8") as fh:
        m = json.load(fh)
    return OrderedDict((c["name"], c) for c in m.get("cues", [])), m.get("runs", [])


def write_manifest(by_name, runs):
    cues = [by_name[n] for n in CUES if n in by_name and by_name[n].get("success")]
    failed = [by_name[n] for n in CUES if n in by_name and not by_name[n].get("success")]
    references = [{"cue": c["cue"], "references": c["ref"]} for c in CUES.values() if c["ref"]]
    manifest = OrderedDict([
        ("note", "Generated water cues: one entry per OGG under sounds/water/. 'cues' is the "
                 "WaterSoundAssetsTest oracle. Credits = sum of character-cost response headers."),
        ("cues", cues),
        ("references", references),
        ("failed", failed),
        ("runs", runs),
    ])
    with open(MANIFEST, "w", encoding="utf-8", newline="\n") as fh:
        json.dump(manifest, fh, indent=2)
        fh.write("\n")


# --------------------------------------------------------------------------------------------------
# sounds.json and en_us.json (merge-safe)
# --------------------------------------------------------------------------------------------------
def all_events():
    """(cue id, sound entry, subtitle) for every catalog cue, in catalog order."""
    out = []
    for name, c in CUES.items():
        if c["ref"]:
            if not os.path.isfile(ogg_path(file_name(c["ref"]))):
                continue  # the hero it plays is not generated yet
            sound = OrderedDict([("name", "avatarbending:" + c["ref"]), ("type", "event")])
        elif os.path.isfile(ogg_path(name)):
            sound = OrderedDict([("name", "avatarbending:water/" + name)])
        else:
            continue  # not generated: no entry, the code falls back (WaterSoundCues)
        out.append((c["cue"], sound, subtitle(c)))
    return out


def write_sounds_json(events):
    with open(SOUNDS_JSON, encoding="utf-8") as fh:
        existing = json.load(fh, object_pairs_hook=OrderedDict)
    merged = OrderedDict((k, v) for k, v in existing.items() if not k.startswith("water."))
    for cid, sound, _ in events:
        merged[cid] = OrderedDict([("subtitle", "subtitles.avatarbending." + cid), ("sounds", [sound])])
    with open(SOUNDS_JSON, "w", encoding="utf-8", newline="\n") as fh:
        json.dump(merged, fh, indent=2, ensure_ascii=False)
        fh.write("\n")


def write_lang(events):
    """Replace (or append) ONE contiguous block of subtitles.avatarbending.water.* lines; every
    other line of the shared file is left byte-for-byte as it was."""
    with open(LANG_JSON, encoding="utf-8") as fh:
        lines = fh.read().split("\n")
    prefix = '  "subtitles.avatarbending.water.'
    block = ['  %s: %s' % (json.dumps("subtitles.avatarbending." + cid), json.dumps(sub, ensure_ascii=False))
             for cid, _, sub in events]
    idx = [i for i, l in enumerate(lines) if l.startswith(prefix)]
    if idx:
        if idx != list(range(idx[0], idx[-1] + 1)):
            sys.exit("en_us.json water subtitle keys are not contiguous; fix by hand first")
        start, end = idx[0], idx[-1]
        last_had_comma = lines[end].rstrip().endswith(",")
        new = [l + "," for l in block[:-1]] + [block[-1] + ("," if last_had_comma else "")]
        lines[start:end + 1] = new
    else:
        close = max(i for i, l in enumerate(lines) if l.strip() == "}")
        last = max(i for i in range(close) if lines[i].strip())
        if not lines[last].rstrip().endswith(","):
            lines[last] = lines[last].rstrip() + ","
        lines[last + 1:last + 1] = [l + "," for l in block[:-1]] + [block[-1]]
    text = "\n".join(lines)
    json.loads(text)  # still valid JSON
    with open(LANG_JSON, "w", encoding="utf-8", newline="\n") as fh:
        fh.write(text)


def write_json():
    events = all_events()
    write_sounds_json(events)
    write_lang(events)
    missing = [n for n, c in CUES.items() if not c["ref"] and not os.path.isfile(ogg_path(n))]
    print("wrote %d water sound events and subtitles; %d cues have no generated file%s"
          % (len(events), len(missing), (": " + ", ".join(missing)) if missing else ""))
    return missing


def check_table():
    ids = [c["cue"] for c in CUES.values()]
    assert len(ids) == len(set(ids)) == 84 + len(ITEM), "8 hero + 12 palette + 64 family + the gear lane's item cues"
    assert all(c["cue"].startswith(("water.item.", "water.ice_dodging.")) for c in ITEM)
    for c in CUES.values():
        if c["ref"]:
            assert c["ref"] in ids and not CUES[file_name(c["ref"])]["ref"], c
        else:
            assert "no voice" in c["prompt"] and "no music" in c["prompt"], c["cue"]
            assert 0.5 <= c["seconds"] <= 5.0, c["cue"]


def main():
    check_table()
    args = sys.argv[1:]
    if args == ["--json-only"]:
        write_json()
        return
    unknown = [a for a in args if a not in CUES or CUES[a]["ref"]]
    if unknown:
        sys.exit("unknown or reference-only cues: %s" % unknown)
    os.makedirs(CACHE_DIR, exist_ok=True)
    os.makedirs(OUT_DIR, exist_ok=True)
    by_name, runs = load_manifest()
    names = [n for n, c in CUES.items() if not c["ref"] and (not args or n in args)]
    todo = []
    for n in names:
        done = n in by_name and by_name[n].get("success") and os.path.isfile(ogg_path(n))
        if done:
            continue
        todo.append(n)
    print("cues to produce:", len(todo), "requested seconds:",
          round(sum(CUES[n]["seconds"] for n in todo), 1), flush=True)
    if todo:
        key = read_key()
        with ThreadPoolExecutor(max_workers=WORKERS) as pool:
            entries = list(pool.map(lambda n: run_one(key, n, CUES[n]), todo))
        for e in entries:
            prev = by_name.get(e["name"])
            if prev and prev.get("success") and not e.get("success"):
                continue
            by_name[e["name"]] = e
        runs.append(dict(stats, cues=len(todo), ok=sum(1 for e in entries if e["success"])))
        write_manifest(by_name, runs)
        print(json.dumps(stats), "ok:", sum(e["success"] for e in entries), "/", len(entries))
    missing = write_json()
    if stop_event.is_set():
        print("STOPPED: quota/credit error. Missing cues:", ", ".join(missing))
        sys.exit(2)


if __name__ == "__main__":
    main()
