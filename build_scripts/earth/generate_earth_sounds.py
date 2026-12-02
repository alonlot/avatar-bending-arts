# Earth ability sound effects (earth spec 8), ElevenLabs sound generation.
# Credit discipline (LANE_RULES "Sound"): every cue is generated EXACTLY ONCE. Raw MP3s are cached in
# TMP_DIR and reused; only a FAILED request is retried. Run one cue first to prove the pipeline.
# Key: env ELEVENLABS_API_KEY, or ELEVENLABS_KEY_VIA_PROXY=1 where the cloud proxy injects it.
# The manifest (build_scripts/earth/earth_sounds_manifest.json) is the test oracle for EarthSoundAssetsTest.
"""Generate the earth-ability sound effects. Usage: python generate_earth_sounds.py [cue ...]"""

import json
import os
import subprocess
import sys
import threading
import time
import urllib.error
import urllib.request
from concurrent.futures import ThreadPoolExecutor

KEY_ENV = "ELEVENLABS_API_KEY"
PROXY_ENV = "ELEVENLABS_KEY_VIA_PROXY"
API = "https://api.elevenlabs.io/v1/sound-generation"
HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
OUT_DIR = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending", "sounds", "earth")
TMP_DIR = os.environ.get("EARTH_SFX_CACHE", os.path.join(ROOT, "build", "earth_sfx_raw"))
MANIFEST = os.path.join(HERE, "earth_sounds_manifest.json")
WORKERS = 4
MAX_ATTEMPTS = 6

STYLE = (" Earthbending sound effect for a fantasy martial-arts game: heavy real stone and earth, "
         "deep and dry, no magic shimmer, no voice, no music.")
SAND = (" Sandbending sound effect for a fantasy martial-arts game: dry fine desert sand, airy and "
        "hissing, no voice, no music.")
METAL = (" Metalbending sound effect for a fantasy martial-arts game: stressed steel and iron, "
         "no voice, no music.")
LAVA = (" Lavabending sound effect for a fantasy martial-arts game: molten rock and hot stone, hissing and "
        "roaring heat, no magic shimmer, no voice, no music.")
QUIET = " Very soft and subtle, no voice, no music."


def cue(abilities, beat, prompt, seconds, loop=False, influence=0.6):
    return dict(abilities=abilities, beat=beat, prompt=prompt, seconds=seconds, loop=loop,
                influence=influence)


def fam(f, windup, release, impact, loop, style=STYLE, ws=1.2, rs=1.0, isec=1.2, ls=3.0):
    return {
        "earth.%s.windup" % f: cue([f], "windup", windup + style, ws),
        "earth.%s.release" % f: cue([f], "release", release + style, rs),
        "earth.%s.impact" % f: cue([f], "impact", impact + style, isec),
        "earth.%s.loop" % f: cue([f], "loop (charge hold / sustained)", loop + " Seamless loop." + style, ls,
                                 loop=True),
    }


CUES = {}
CUES.update(fam("earth_fists",
    "A chunk of rock tearing loose from the ground and lifting, low stone grinding and a crumble of gravel.",
    "A rock punched hard through the air, a deep heavy whoosh of a flying boulder.",
    "A thrown rock smashing into a target and shattering, a dry hard crack with skittering pebbles.",
    "Several small stones grinding and compressing together into one dense rock, a tense creaking stone squeeze."))
CUES.update(fam("rock_column",
    "A deep rumble under the ground as rock gathers, building low tremor.",
    "A stone pillar erupting fast out of the ground, a violent grinding crack and burst of earth.",
    "A stone column slamming into something from below, a heavy blunt thud and falling grit.",
    "A running line of small rock spikes racing along the ground, rapid crunching grinds and rumble."))
CUES.update(fam("earth_wall",
    "Ground shifting as a slab prepares to rise, a slow heavy stone grind.",
    "A wide wall of earth thrusting up from the ground, a loud deep grinding roar ending in a solid thump.",
    "Something hitting a thick stone wall, a heavy dull thud and a spray of dust.",
    "A large stone slab hovering and held in the air, a low steady grinding hum of rock.", ws=1.0, rs=1.6))
CUES.update(fam("earth_gauntlet",
    "Gravel and rock fragments crawling up and clamping around a fist, crunching stone clicks.",
    "A short stone-gloved punch, a dense heavy whump.",
    "A rock gauntlet punch landing on a body, a deep crunching thud.",
    "Fine stone scraping as a finger etches lines into rock, a thin steady grinding scratch.", ws=1.0, rs=0.6, isec=0.8))
CUES.update(fam("earthquake_stomp",
    "A foot raised and the ground beginning to tremble, a deep building rumble.",
    "A huge stomp into the ground, a massive sub-bass thud with a long rolling tail.",
    "The ground cracking open in a long fissure, a dry tearing rock crack running away.",
    "A sustained earthquake tremor, deep rolling rumble with rattling stones.", rs=2.0, isec=1.6))
CUES.update(fam("slab_shackles",
    "Two stone slabs tearing out of the ground, a fast grinding scrape.",
    "Stone cuffs snapping shut around ankles, a sharp clacking rock clap.",
    "Two heavy stone slabs clapping together on a target, a hard double crack.",
    "A body slowly being pulled down into the ground, a low sucking grind of earth closing.", ws=0.8, rs=0.6, isec=0.8))
CUES.update(fam("mire",
    "Solid ground loosening into wet mud, a thick churning squelch.",
    "A patch of earth turning into quicksand, a deep wet gloop and bubbling slurp.",
    "A heavy ball of mud splattering on a target, a thick wet splat.",
    "Thick mud churning and bubbling slowly, wet sucking squelches.", ws=1.0, isec=0.8))
CUES.update(fam("earth_wave",
    "A swell of earth gathering under the feet, a rising heavy grind.",
    "A wave of earth surging forward, a roaring rush of tumbling rock and soil.",
    "A wave of earth crashing into a target, a heavy collapsing rumble of rocks.",
    "Riding a rolling wave of earth, a continuous grinding rumble of rock and soil in motion.", rs=1.4, isec=1.4))
CUES.update(fam("rock_gloves",
    "Stone plates sliding over the hands, a quiet tight scrape of rock.",
    "Stone hands launched through the air, a fast whistling stony whoosh.",
    "Stone hands clamping onto a target, a sharp gripping rock clack.",
    "Feet sliding fast over stone, a smooth continuous scraping glide.", ws=0.8, rs=0.8, isec=0.6))
CUES.update(fam("dust_cloud",
    "Quick stamping feet shaking the ground, rattling dirt.",
    "A big billowing dust cloud bursting up, a dry whooshing puff of dirt and grit.",
    "Abrasive grit swirling and scouring against armour, a hissing sandblast.",
    "A swirling storm of dust and grit circling, a dry howling whir with pattering grains."))
CUES.update(fam("sand_spout",
    "Sand starting to swirl and rise, a dry rising hiss.",
    "A whirling column of sand shooting up, a strong airy rushing hiss.",
    "A hard packed ball of sand striking, a dry thump bursting into grains.",
    "A spinning spout of sand, a continuous whirling hiss of streaming grains.", style=SAND))
CUES.update(fam("seismic_sense",
    "A bare foot tapping on stone, one soft low knock.",
    "A soft low pulse spreading through the ground, a deep muffled heartbeat-like thump.",
    "A faint deep ping returning from far underground, soft and short.",
    "A very quiet low drone of listening to the earth, distant breathing hum.", style=QUIET, ws=0.6, rs=1.4, isec=0.6))
CUES.update(fam("metalbending",
    "A slow squeeze on steel, a stressed structural metal creak and groan.",
    "Metal hurled through the air, a bright tensile ping and ringing whoosh.",
    "Metal shards hitting a target, sharp clinking metallic impacts.",
    "A sheet of metal rippling and warping, a continuous bending steel groan.", style=METAL))
CUES.update(fam("earth_armor",
    "Pebbles and stones rising and gathering around a body, a rattling stony swirl.",
    "Stone armour plates clapping onto a body, a heavy layered rock clank.",
    "A heavy body landing from height into rock, a crushing deep slam with shattering stone.",
    "Swimming through solid ground, a muffled continuous rumble of parting earth.", rs=1.2, isec=1.6))
CUES.update(fam("lavabending",
    "Three small stones grinding together, then softening into a bubbling molten crackle.",
    "A fast spinning whirr flicked away with a hot hiss.",
    "A sharp sizzle and spatter of molten rock hitting stone and wood.",
    "A low furnace roar of molten rock churning.", style=LAVA, ws=1.2, rs=1.0, isec=1.2))
CUES.update({
    "earth.lavabending.cool": cue(["lavabending"], "lava cools to stone",
        "A wet crackle and steam hiss as lava hardens into stone, ending in a dry stony crack." + LAVA, 1.6),
    "earth.metalbending.cable_zip": cue(["metalbending"], "cable zip",
        "A steel cable shooting out and zipping fast along a line, a bright metallic zip." + METAL, 0.8),
    "earth.metalbending.cable_crack": cue(["metalbending"], "cable whip crack",
        "A taut steel cable snapping tight like a whip, a sharp metallic crack." + METAL, 0.6),
    "earth.seismic_sense.ping": cue(["seismic_sense"], "per-entity ping",
        "One barely audible soft low tap, like a distant heartbeat through stone." + QUIET, 0.5),
})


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
        cost = resp.headers.get("character-cost")
        return resp.read(), cost


stats_lock = threading.Lock()
stats = {"requests": 0, "retries_of_failures": 0, "credits": 0}


def generate(key, name, spec):
    """Returns (mp3_path, info). Generated at most once: an existing MP3 is reused."""
    mp3 = os.path.join(TMP_DIR, name + ".mp3")
    if os.path.exists(mp3) and os.path.getsize(mp3) > 0:
        return mp3, {"reused_existing_mp3": True}
    with_loop = spec["loop"]
    last_err = None
    for attempt in range(1, MAX_ATTEMPTS + 1):
        with stats_lock:
            stats["requests"] += 1
            if attempt > 1:
                stats["retries_of_failures"] += 1
        try:
            data, cost = request_mp3(key, spec, with_loop)
            with open(mp3, "wb") as fh:
                fh.write(data)
            if cost and cost.isdigit():
                with stats_lock:
                    stats["credits"] += int(cost)
            return mp3, {"attempts": attempt, "character_cost": cost, "loop_flag_sent": with_loop}
        except urllib.error.HTTPError as e:
            body = e.read().decode("utf-8", "replace")[:300]
            last_err = "HTTP %d %s" % (e.code, body)
            if e.code == 429 or e.code >= 500:
                time.sleep(5 * attempt)
                continue
            if e.code in (400, 422) and with_loop and "loop" in body.lower():
                with_loop = False  # model rejected the loop flag; the failed request cost nothing
                continue
            break
        except Exception as e:  # network error: nothing was generated
            last_err = repr(e)[:300]
            time.sleep(3 * attempt)
    raise RuntimeError(last_err)


def to_ogg(mp3, name):
    ogg = os.path.join(OUT_DIR, name + ".ogg")
    subprocess.run(["ffmpeg", "-y", "-i", mp3, "-ac", "1", "-ar", "44100", "-c:a", "libvorbis",
                    "-q:a", "5", ogg], check=True, capture_output=True)
    return ogg


def probe(ogg):
    r = subprocess.run(["ffprobe", "-v", "error", "-show_entries",
                        "stream=codec_name,channels,sample_rate:format=duration", "-of", "json", ogg],
                       capture_output=True, text=True)
    j = json.loads(r.stdout)
    s = j["streams"][0]
    return {"codec": s["codec_name"], "channels": s["channels"], "sample_rate": s["sample_rate"],
            "actual_seconds": round(float(j["format"]["duration"]), 2)}


def run_one(key, name, spec):
    entry = {"name": name, "abilities": spec["abilities"], "beat": spec["beat"],
             "prompt": spec["prompt"], "duration": spec["seconds"], "loop": spec["loop"],
             "file": "sounds/earth/%s.ogg" % name}
    try:
        mp3, info = generate(key, name, spec)
        entry.update(info)
        ogg = to_ogg(mp3, name)
        entry["bytes"] = os.path.getsize(ogg)
        entry["probe"] = probe(ogg)
        ok = (entry["bytes"] > 0 and abs(entry["probe"]["actual_seconds"] - spec["seconds"])
              <= max(0.6, spec["seconds"] * 0.35)
              and entry["probe"]["codec"] == "vorbis" and entry["probe"]["channels"] == 1)
        entry["success"] = bool(ok)
        entry["check"] = "ok" if ok else "length/format outside tolerance (kept, not redone)"
    except Exception as e:
        entry["success"] = False
        entry["error"] = str(e)[:300]
        print("FAILED", name, entry["error"], flush=True)
        return entry
    print("done", name, entry["probe"]["actual_seconds"], "s", flush=True)
    return entry

# World cues owned by the earth world lane (EarthSoundNames.WORLD): gates, chute, awakening, and
# the badgermole cavern trial. Each is generated once, like the ability cues.
WORLD = " Sound effect for a fantasy martial-arts game: real heavy stone and earth, no voice, no music."
CUES.update({
    "earth.world.gate_open": cue(["world"], "earthbent gate sinks open",
        "A massive solid stone slab sinking straight down into the ground, a deep grinding rumble that"
        " ends in a heavy settling thud." + WORLD, 2.2),
    "earth.world.gate_close": cue(["world"], "earthbent gate rises shut",
        "A massive solid stone slab rising up out of the ground and sealing shut, a deep grinding rumble"
        " ending in a hard stone clap." + WORLD, 2.0),
    "earth.world.chute_launch": cue(["world"], "chute lift pad launches a cart",
        "A stone pad heaving up with a heavy thump that shoves a wooden cart up a rail, rumble and a"
        " rattling clack of iron wheels on rails." + WORLD, 1.4),
    "earth.world.awakening": cue(["world"], "the earth answers a new earthbender",
        "A slow deep swell of the ground rumbling awake beneath bare feet, a single resonant low"
        " boom of stone, then a soft settling of pebbles." + WORLD, 2.5),
    "earth.gate.torch_snuff": cue(["badgermole_trial"], "light dies at the threshold",
        "A small torch flame snuffed out by a cold draft in a deep stone cave, a soft puff and hiss,"
        " then silence." + QUIET, 0.8),
    "earth.gate.trial_begin": cue(["badgermole_trial"], "something enormous stirs",
        "In a pitch dark cave, distant enormous claws scraping through earth and a low animal snuffle,"
        " heavy and slow." + WORLD, 2.5),
    "earth.gate.jing_full": cue(["badgermole_trial"], "neutral jing reached",
        "A long low exhale of the earth, one deep soft resonant hum swelling and settling, calm." + QUIET, 2.0),
    "earth.gate.match": cue(["badgermole_trial"], "matched tremor",
        "A single soft deep thump of a foot on packed earth answered by a faint matching thump"
        " from below." + QUIET, 0.8),
    "earth.gate.trial_fail": cue(["badgermole_trial"], "the maze shifts",
        "Tunnels grinding and collapsing in the dark, rock walls sliding and reshaping, a long rolling"
        " rumble of moving earth." + WORLD, 2.5),
    "earth.gate.trial_complete": cue(["badgermole_trial"], "the badgermoles accept you",
        "A huge gentle animal purring rumble through stone, deep and warm, then a soft rising"
        " rumble of the earth opening." + WORLD, 3.0),
})

# Gear cues owned by the earth equipment lane (Plan 3D, EarthSoundNames.MOMENTS, ruling G-4):
# items, the metalbending coin lesson and the badgermole. Each is generated once.
GEAR = " Sound effect for a fantasy martial-arts game, realistic foley, no voice, no music."
CREATURE = (" Creature sound effect for a fantasy game: a giant blind burrowing mammal the size of an"
            " elephant, part badger part mole, no human voice, no music.")
CUES.update({
    "earth.item.large_coin_place": cue(["large_earth_coin"], "a ten-foot stone coin set down",
        "A huge heavy stone disc dropped upright onto packed earth, a deep solid thud with a short"
        " grinding settle and a few pebbles." + GEAR, 1.2),
    "earth.item.large_coin_hurl": cue(["large_earth_coin"], "a ten-foot stone coin hurled",
        "A massive stone wheel launched and spinning through the air, a deep low rushing whoosh with"
        " a rolling rumble." + GEAR, 1.2),
    "earth.item.large_coin_impact": cue(["large_earth_coin"], "a thrown stone coin crashes in",
        "A huge stone disc slamming into the ground and a wall, a booming crack and crunching"
        " rubble." + GEAR, 1.3),
    "earth.item.war_fan_throw": cue(["metal_war_fan"], "a steel war fan thrown",
        "A folding steel fan snapped open and thrown, a sharp metallic shing and a fast whirring"
        " spin through the air." + GEAR, 0.9),
    "earth.item.war_fan_catch": cue(["metal_war_fan"], "a returning war fan caught",
        "A spinning steel fan caught in a gloved hand and snapped shut, a crisp metal clack." + GEAR, 0.6),
    "earth.item.chains_throw": cue(["surveyors_chains"], "chains flung from a sleeve",
        "Iron chains with weights flung out of a wide silk sleeve, a rattling whip of links through"
        " the air." + GEAR, 0.9),
    "earth.item.chains_bind": cue(["surveyors_chains"], "chains wrap a target",
        "Heavy iron chains wrapping tight around a body and cinching, rattling links and a hard"
        " clank of the weights." + GEAR, 1.0),
    "earth.item.wrist_shield_lock": cue(["wrist_shield"], "a wrist shield snaps open",
        "A small round metal shield springing open from a bracer and locking, a quick sliding"
        " scrape and a firm metallic click." + GEAR, 0.6),
    "earth.item.bracelet_tremble": cue(["meteorite_bracelet"], "meteorite metal trembles",
        "A small dark metal bracelet faintly trembling and humming, a soft high resonant metallic"
        " vibration with a tiny rattle." + QUIET, 1.4),
    "earth.item.lockpick": cue(["meteorite_ingot"], "a metal lock bent open",
        "A lump of metal bending and squeezing into a keyhole, a short strained metallic creak then"
        " a lock clicking open." + GEAR, 1.0),
    "earth.item.jennamite_creep": cue(["jennamite"], "crystal creeping",
        "Glassy crystal slowly growing and crackling, faint brittle ticks and a soft glassy"
        " creak." + QUIET, 1.2),
    "earth.lesson.coin_lift": cue(["coin_lesson"], "a coin lifts on its own",
        "A small copper coin rising off the ground on its own, a faint metallic ting and a thin"
        " trembling ring." + QUIET, 0.8),
    "earth.lesson.coin_drop": cue(["coin_lesson"], "the coin falls",
        "A small copper coin falling onto hard ground, a bright clink and a short rolling"
        " rattle." + GEAR, 0.7),
    "earth.lesson.coin_mastered": cue(["coin_lesson"], "the metal answers",
        "A copper coin humming in the air then a clear resonant metallic chime that slowly fades,"
        " calm and satisfying." + QUIET, 1.6),
    "earth.badgermole.ambient": cue(["badgermole"], "badgermole snuffling",
        "Deep slow snuffling and a low rumbling breath, heavy claws shifting in soil." + CREATURE, 2.0),
    "earth.badgermole.hurt": cue(["badgermole"], "badgermole hurt",
        "A deep pained grunt and a short rumbling growl." + CREATURE, 0.8),
    "earth.badgermole.death": cue(["badgermole"], "badgermole dies",
        "A long deep groan fading to a heavy exhale and the thud of a huge body settling"
        " into dirt." + CREATURE, 2.0),
    "earth.badgermole.sniff": cue(["badgermole"], "badgermole sniffs",
        "Three quick wet sniffs from a huge snout pressed to the ground." + CREATURE, 0.8),
    "earth.badgermole.pacified": cue(["badgermole"], "badgermole calmed by music",
        "A deep contented rumbling purr and a long relaxed sigh." + CREATURE, 1.6),
    "earth.badgermole.stamp": cue(["badgermole"], "badgermole stamps",
        "A colossal clawed foot slamming down on packed earth, a deep ground-shaking thump with"
        " scattering gravel." + CREATURE, 1.0),
})

# Hero cue (ruling P-16, Task 14): the badgermole master gate answers a student who has held neutral jing.
CUES.update({
    "earth.hero.neutral_jing_gate": cue(["badgermole_trial"], "the gate answers neutral jing",
        "In a still dark stone cavern, a single deep resonant hum of a huge ancient stone gate waking, a"
        " slow low swell with a faint grinding of rock and a long calm fade." + WORLD, 2.5),
})


def main():
    key = read_key()
    os.makedirs(TMP_DIR, exist_ok=True)
    os.makedirs(OUT_DIR, exist_ok=True)
    only = sys.argv[1:]
    names = [n for n in CUES if not only or n in only]
    print("cues:", len(names), "requested seconds:", sum(CUES[n]["seconds"] for n in names), flush=True)
    with ThreadPoolExecutor(max_workers=WORKERS) as pool:
        entries = list(pool.map(lambda n: run_one(key, n, CUES[n]), names))
    merged = {}
    if os.path.exists(MANIFEST):
        with open(MANIFEST, encoding="utf-8") as fh:
            for e in json.load(fh).get("cues", []):
                merged[e["name"]] = e
    for e in entries:
        merged[e["name"]] = e  # a cue re-run only ever reuses its cached MP3
    manifest = {"cues": [merged[n] for n in CUES if n in merged], "stats_last_run": dict(stats),
                "note": "credits = sum of character-cost response headers of the last run"}
    with open(MANIFEST, "w", encoding="utf-8") as fh:
        json.dump(manifest, fh, indent=2)
    print(json.dumps(stats), "ok:", sum(e["success"] for e in entries), "/", len(entries))


if __name__ == "__main__":
    main()
