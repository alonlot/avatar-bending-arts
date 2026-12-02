#!/usr/bin/env python3
"""Sound coverage audit (phase 1: find the gaps, do not fill them).

Stdlib only (ffprobe is used through subprocess when it is installed). No network, no audio
generation. Run from anywhere:

    python3 build_scripts/audit_sounds.py

Writes docs/superpowers/sdd/sound-audit/report.md and gaps.json.

What it checks
  1. Every registered ability id (lang keys "ability.avatarbending.<id>", each variant is its own id
     whose family root is the longest other id it extends) and the cues it plays.
       fire  : core/sound/FireCueTable.java (cue "<ability>.<beat>", variants inherit the root's beats)
       water : family cues water.<root>.<phase> + shared palette cues, found by scanning the ability
               source and the classes it names for WaterSoundCues / WaterSoundPlayer calls
       earth : family cues earth.<root>.<phase> (+ extras, hero cues), same source scan
       air   : core/sound/AirCueTable.java rows (variants inherit the root's beats; a beat with no
               row plays a vanilla fallback, so air is never silent but is "vanilla" then)
  2. Every cue: sounds.json event, registration, reference from main code, .ogg present, mono 44.1 kHz,
     manifest entry; orphans in every direction.
  3. Creatures, NPC barks (incl. master Ostrin Kell), lava abilities, the seven missing-items items.

Coverage vocabulary
  custom   a generated (manifest) cue plays on that beat
  vanilla  only vanilla layers / the element's vanilla fallback play on that beat
  none     nothing found
  unclear  the static scan cannot tell (shared class, helper delegation, dynamic family)
"""
import json
import re
import subprocess
import sys
from collections import defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
JAVA = ROOT / "src/main/java/com/avatarbending"
RES = ROOT / "src/main/resources/assets/avatarbending"
SOUNDS_JSON = RES / "sounds.json"
LANG = RES / "lang/en_us.json"
OUT_DIR = ROOT / "docs/superpowers/sdd/sound-audit"
BS = ROOT / "build_scripts"
SDK = "avatarbending:"

CAST_BEATS = {"cast", "charged_cast", "charge", "jab", "loop", "windup", "release", "start", "spiral", "pulse"}
IMPACT_BEATS = {"impact", "absorb", "reflect"}
FAMILY_PHASES = ["windup", "release", "impact", "loop"]
EARTH_EXTRA_PHASES = {"cool", "ping", "cable_zip", "cable_crack"}


# --------------------------------------------------------------------------- helpers
def strip_comments(src):
    """Remove // and /* */ comments (respecting string literals) so doc text never counts as a reference."""
    out, i, n = [], 0, len(src)
    while i < n:
        c = src[i]
        if c == '"':
            j = i + 1
            while j < n and src[j] != '"':
                j += 2 if src[j] == "\\" else 1
            out.append(src[i:j + 1])
            i = j + 1
        elif src.startswith("//", i):
            j = src.find("\n", i)
            i = n if j < 0 else j
        elif src.startswith("/*", i):
            j = src.find("*/", i + 2)
            i = n if j < 0 else j + 2
        else:
            out.append(c)
            i += 1
    return "".join(out)


def camel(ident):
    return "".join(p.capitalize() for p in ident.split("_"))


def load_json(p):
    return json.loads(Path(p).read_text(encoding="utf-8"))


MAIN = {}  # relative path -> comment-stripped source
for p in sorted(JAVA.rglob("*.java")):
    MAIN[str(p.relative_to(JAVA))] = strip_comments(p.read_text(encoding="utf-8"))

DEFINITION_FILES = {
    "registry/FireSounds.java", "registry/WaterSounds.java", "registry/EarthSounds.java",
    "registry/AirSounds.java", "registry/CreatureSounds.java", "core/water/WaterSoundCatalog.java",
    "core/earth/EarthSoundNames.java", "core/creatures/CreatureSoundCatalog.java",
    "core/sound/FireCueTable.java", "core/sound/AirCueTable.java", "npc/NpcBarkCatalog.java",
}
USE_FILES = {k: v for k, v in MAIN.items() if k not in DEFINITION_FILES}

# --------------------------------------------------------------------------- 1. abilities
lang = load_json(LANG)
IDS = sorted(k[len("ability.avatarbending."):] for k in lang
             if k.startswith("ability.avatarbending.") and not k.endswith(".desc"))


def family_root(i):
    best = None
    for o in IDS:
        if o != i and i.startswith(o + "_") and (best is None or len(o) < len(best)):
            best = o
    return best or i


ROOTS = sorted({family_root(i) for i in IDS})

# fire cue table ------------------------------------------------------------------
fire_src = MAIN["core/sound/FireCueTable.java"]
FIRE_CUES = {}      # cue name -> {"custom": [event...], "vanilla": n, "loop": bool, "world": bool}
FIRE_VARIANT = {}   # variant id -> family root id
calls = [(m.start(), m.group(1), m.group(2)) for m in
         re.finditer(r'\b(loopCue|cue|worldCue)\("([a-z0-9_.]+)"', fire_src)]
for idx, (pos, kind, name) in enumerate(calls):
    end = calls[idx + 1][0] if idx + 1 < len(calls) else len(fire_src)
    block = fire_src[pos:end]
    customs = ["fire." + x for x in re.findall(r'fx\("([a-z0-9_]+)"\)', block)]
    vanilla = len(re.findall(r'\bl\((?!fx\()', block))
    FIRE_CUES[name] = {"custom": customs, "vanilla": vanilla, "loop": kind == "loopCue", "world": kind == "worldCue"}
for m in re.finditer(r'\bvariant\("([a-z0-9_]+)",\s*"([a-z0-9_]+)"\)', fire_src):
    FIRE_VARIANT[m.group(1)] = m.group(2)
FIRE_IDS = set()
for name, c in FIRE_CUES.items():
    if not c["world"]:
        FIRE_IDS.add(name.split(".")[0])
FIRE_IDS |= set(FIRE_VARIANT)
fx_m = re.search(r'static String fx\(String \w+\)\s*\{\s*return ([^;]+);', fire_src)

# earth / water family lists -------------------------------------------------------
earth_names_src = MAIN["core/earth/EarthSoundNames.java"]
EARTH_FAMILIES = re.findall(r'"([a-z_]+)"', re.search(r"FAMILIES\s*=\s*List\.of\(([^)]*)\)", earth_names_src).group(1))
water_cat_src = MAIN["core/water/WaterSoundCatalog.java"]
WATER_FAMILIES = re.findall(r'"([a-z_]+)"', re.search(r"FAMILIES\s*=\s*List\.of\(([^)]*)\)", water_cat_src).group(1))


def element_of(i):
    r = family_root(i)
    if r in EARTH_FAMILIES:
        return "earth"
    if r in WATER_FAMILIES:
        return "water"
    if i in FIRE_IDS or r in FIRE_IDS:
        return "fire"
    return "air"


ELEMENT = {i: element_of(i) for i in IDS}
EL_DIR = {"fire": "ability/fire/", "water": "ability/water/", "earth": "ability/earth/", "air": "ability/air/"}


def class_ids(element):
    """class name -> longest ability id of that element whose CamelCase prefixes the class name."""
    ids = [i for i in IDS if ELEMENT[i] == element]
    out = {}
    for rel in MAIN:
        if not rel.startswith(EL_DIR[element]):
            continue
        cls = Path(rel).stem
        best = None
        for i in ids:
            if cls.startswith(camel(i)) and (best is None or len(i) > len(best)):
                best = i
        if best:
            out[rel] = best
    return out


CLASS_IDS = {el: class_ids(el) for el in EL_DIR}
ALL_CLASSES = {Path(rel).stem: rel for rel in MAIN}


def own_files(i):
    el = ELEMENT[i]
    return [rel for rel, a in CLASS_IDS[el].items() if a == i]


def reachable(files, element):
    """The files plus (one level) the same-element classes they name."""
    out = set(files)
    for rel in list(files):
        for ident in set(re.findall(r"\b[A-Z][A-Za-z0-9]+\b", MAIN[rel])):
            r2 = ALL_CLASSES.get(ident)
            if r2 and r2 not in out and ("/" + element + "/") in ("/" + r2):
                if r2 not in DEFINITION_FILES and not r2.startswith("gametest/"):
                    out.add(r2)
    return out


def file_family_const(rel):
    m = re.search(r'\bFAMILY\s*=\s*"([a-z_]+)"', MAIN[rel])
    return m.group(1) if m else None


WATER_CUE_ENUM = {}
for m in re.finditer(r'\b([A-Z_]+)\("(water\.[a-z_]+)"', MAIN["ability/water/WaterSoundCues.java"]):
    WATER_CUE_ENUM[m.group(1)] = m.group(2)
WATER_CONST = {}
for m in re.finditer(r'public static final String ([A-Z_]+) = "(water\.[a-z_.]+)"', water_cat_src):
    WATER_CONST[m.group(1)] = m.group(2)


def statement(text, start):
    """The text from `start` up to the call's closing ');' (good enough for these call sites)."""
    j = text.find(");", start)
    return text[start:j + 2] if j >= 0 else text[start:start + 300]


def scan_sound_calls(rel, element, ability_family):
    """Sound calls in one file: list of dicts {family, phases, cues, vanilla}."""
    text = MAIN[rel]
    found = []
    const = file_family_const(rel)
    if element == "water":
        for m in re.finditer(r"playFamily\(", text):
            st = statement(text, m.start())
            lits = re.findall(r'"([a-z_]+)"', st)
            phases = {x for x in lits if x in FAMILY_PHASES}
            fam_lits = [x for x in lits if x in WATER_FAMILIES]
            fam = fam_lits[0] if fam_lits else (const if "FAMILY" in st else None)
            found.append({"family": fam, "phases": phases, "cues": set(), "vanilla": False, "dyn": fam is None})
        for m in re.finditer(r"WaterSoundPlayer\.(?:play|playFamily)\(", text):
            st = statement(text, m.start())
            lits = re.findall(r'"([a-z_]+)"', st)
            phases = {x for x in lits if x in FAMILY_PHASES}
            fam_lits = [x for x in lits if x in WATER_FAMILIES]
            fc = re.search(r"familyCue\(([^;]*)\)", st)
            fam = fam_lits[0] if fam_lits else (const if "FAMILY" in st else None)
            found.append({"family": fam, "phases": phases, "cues": set(), "vanilla": False, "dyn": fam is None})
        cues = set()
        for c in re.findall(r"Cue\.([A-Z_]+)", text):
            if c in WATER_CUE_ENUM:
                cues.add(WATER_CUE_ENUM[c])
        for c in re.findall(r"WaterSoundCatalog\.([A-Z_]+)", text):
            if c in WATER_CONST:
                cues.add(WATER_CONST[c])
        if cues:
            found.append({"family": None, "phases": set(), "cues": cues, "vanilla": False, "dyn": False, "palette": True})
    elif element == "earth":
        cls_fam = ability_family
        for m in re.finditer(r"EarthSoundCues\.play\(", text):
            st = statement(text, m.start())
            lits = re.findall(r'"([a-z_]+)"', st)
            phases = {x for x in lits if x in FAMILY_PHASES or x in EARTH_EXTRA_PHASES}
            fam_lits = [x for x in lits if x in EARTH_FAMILIES]
            if fam_lits:
                fam = fam_lits[0]
            elif "familyPath()" in st:
                fam = cls_fam
            elif "FAMILY" in st:
                mm = re.search(r"(\w+)\.FAMILY", st)
                src_rel = ALL_CLASSES.get(mm.group(1)) if mm else rel
                fam = file_family_const(src_rel) if src_rel else const
            else:
                fam = None
            found.append({"family": fam, "phases": phases, "cues": set(), "vanilla": False, "dyn": fam is None})
        heroes = set()
        for m in re.finditer(r'EarthSoundCues\.hero\([^;]*?"([a-z_]+)"', text):
            heroes.add("earth.hero." + m.group(1))
        if heroes:
            found.append({"family": None, "phases": set(), "cues": heroes, "vanilla": False, "dyn": False, "palette": True})
        for m in re.finditer(r"EarthSounds\.([A-Z_]+)", text):
            pass
    if re.search(r"\bplaySound\(|\bSoundEvents\.", text):
        found.append({"family": None, "phases": set(), "cues": set(), "vanilla": True, "dyn": False, "palette": True})
    return found


NEEDS_IMPACT = re.compile(r"\.hurt\(|DamageSource|damageSources\(|\.knockback\(|applyKnockback|HitResult|getEntitiesOfClass|getEntities\(")


def source_text(i):
    return "\n".join(MAIN[r] for r in own_files(i))


# --------------------------------------------------------------------------- 2. cue universe
sounds_json = load_json(SOUNDS_JSON)
OGG_ROOT = RES / "sounds"
ALL_OGG = sorted(str(p.relative_to(OGG_ROOT).with_suffix("")) for p in OGG_ROOT.rglob("*.ogg"))


def event_files(ev):
    """ogg stems an event points at (aliases `type: event` resolved separately)."""
    files, aliases = [], []
    for s in sounds_json[ev].get("sounds", []):
        name = s["name"] if isinstance(s, dict) else s
        typ = s.get("type") if isinstance(s, dict) else None
        name = name.split(":", 1)[-1]
        (aliases if typ == "event" else files).append(name)
    return files, aliases


def ogg_info(stem):
    p = OGG_ROOT / (stem + ".ogg")
    if not p.is_file():
        return None
    b = p.read_bytes()
    info = {"channels": None, "rate": None, "seconds": None}
    try:
        pos = 27 + (b[26] & 0xFF)
        info["channels"] = b[pos + 11]
        info["rate"] = int.from_bytes(b[pos + 12:pos + 16], "little")
    except Exception:
        pass
    try:
        out = subprocess.run(["ffprobe", "-v", "error", "-show_entries", "stream=channels,sample_rate",
                              "-of", "json", str(p)], capture_output=True, text=True, timeout=20)
        st = json.loads(out.stdout)["streams"][0]
        info["channels"], info["rate"] = int(st["channels"]), int(st["sample_rate"])
        info["probe"] = "ffprobe"
    except Exception:
        info["probe"] = "header"
    return info


# manifests -> {event: {...}} ----------------------------------------------------
MANIFESTS = {}   # event -> {"manifest": name, "file": stem or None, "abilities": [...]}


def add_manifest(event, manifest, stem, abilities=None):
    MANIFESTS[event] = {"manifest": manifest, "file": stem, "abilities": abilities or []}


def stem_of(f):
    return re.sub(r"\.ogg$", "", re.sub(r"^(src/main/resources/assets/avatarbending/)?sounds/", "", f))


m = load_json(BS / "fire_sounds_manifest.json")
for c in m["cues"]:
    add_manifest("fire." + c["name"], "fire_sounds_manifest", "fire/" + c["name"], c.get("abilities"))
m = load_json(BS / "fire_shouts_manifest.json")
for c in m["shouts"]:
    add_manifest("fire_shout." + c["name"], "fire_shouts_manifest", stem_of(c["file"]), [c["ability"]])
m = load_json(BS / "water_sounds_manifest.json")
for c in m["cues"]:
    add_manifest(c["cue"], "water_sounds_manifest", stem_of(c["file"]))
for c in load_json(BS / "earth/earth_sounds_manifest.json")["cues"]:
    add_manifest(c["name"], "earth_sounds_manifest", stem_of(c["file"]), c.get("abilities"))
for c in load_json(BS / "air/air_sounds_manifest.json")["cues"]:
    add_manifest("air." + c["name"], "air_sounds_manifest", stem_of(c["file"]), c.get("abilities"))
for c in load_json(BS / "creatures/creature_sounds_manifest.json")["cues"]:
    add_manifest(c["name"], "creature_sounds_manifest", stem_of(c["file"]))
npc_manifest = load_json(BS / "npc/npc_barks_manifest.json")
NPC_EVENT_FILES = defaultdict(list)
for l in npc_manifest["lines"]:
    ev = "npc.%s.%s.%s" % (l["nation"], l["voice"] if False else None, l["situation"])
NPC_LINES = npc_manifest["lines"]
# the npc manifest names lines by (nation, role, situation); events are npc.<nation>.<voice>.<situation>
for l in NPC_LINES:
    stem = stem_of(l["file"])
    for ev, v in sounds_json.items():
        pass
npc_stems = {stem_of(l["file"]) for l in NPC_LINES}
for ev in sounds_json:
    if ev.startswith("npc."):
        files, _ = event_files(ev)
        ok = bool(files) and all(f in npc_stems for f in files)
        if ok:
            add_manifest(ev, "npc_barks_manifest", files[0])

# registered ------------------------------------------------------------------------
REGISTERED = {}  # event -> catalog name
fire_reg = MAIN["registry/FireSounds.java"]
for blk, prefix in (("CUE_NAMES", "fire."), ("SHOUT_NAMES", "fire_shout.")):
    mm = re.search(blk + r"\s*=\s*\{([^}]*)\}", fire_reg, re.S)
    for n in re.findall(r'"([a-z0-9_]+)"', mm.group(1)):
        REGISTERED[prefix + n] = "FireSounds"
for lit in re.findall(r'"(water\.[a-z0-9_.]*[a-z0-9_])"', water_cat_src):
    REGISTERED[lit] = "WaterSounds"
for r in WATER_FAMILIES:
    for ph in FAMILY_PHASES:
        REGISTERED["water.%s.%s" % (r, ph)] = "WaterSounds"
for f in EARTH_FAMILIES:
    for ph in FAMILY_PHASES:
        REGISTERED["earth.%s.%s" % (f, ph)] = "EarthSounds"
for lit in re.findall(r'"(earth\.[a-z0-9_.]*[a-z0-9_])"', earth_names_src):
    REGISTERED[lit] = "EarthSounds"
mm = re.search(r"HERO\s*=\s*List\.of\(([^)]*)\)", earth_names_src)
for h in re.findall(r'"([a-z_]+)"', mm.group(1)):
    REGISTERED["earth.hero." + h] = "EarthSounds"
air_src = MAIN["core/sound/AirCueTable.java"]
AIR_ROWS = []  # (name, beat, [abilities])
for m2 in re.finditer(r'\brow\("([a-z0-9_]+)",\s*([A-Z]+),\s*([^)]*)\)', air_src):
    AIR_ROWS.append((m2.group(1), m2.group(2), re.findall(r'"([A-Za-z_0-9]+)"', m2.group(3))))
for n, b, a in AIR_ROWS:
    REGISTERED["air." + n] = "AirSounds"
for lit in re.findall(r'"(creature\.[a-z0-9_.]*[a-z0-9_])"', MAIN["core/creatures/CreatureSoundCatalog.java"]):
    REGISTERED[lit] = "CreatureSounds"
for m2 in re.finditer(r'voice\("([a-z]+)",\s*"([a-z]+)",\s*([^;]*)\);', MAIN["npc/NpcBarkCatalog.java"]):
    for s in re.findall(r'"([a-z]+)"', m2.group(3)):
        REGISTERED["npc.%s.%s.%s" % (m2.group(1), m2.group(2), s)] = "NpcBarks"

# referenced from main code --------------------------------------------------------
ALL_USE = "\n".join(USE_FILES.values())
AIR_CUE_USES = {n: [] for n, _, _ in AIR_ROWS}
SPECIAL_REF = {}   # event -> why it counts as referenced


def mark(ev, why):
    SPECIAL_REF.setdefault(ev, why)


# fire: a custom file is "referenced" when a FireCueTable cue uses it (FireCues plays the table)
for name, c in FIRE_CUES.items():
    for ev in c["customs"] if "customs" in c else c["custom"]:
        mark(ev, "FireCueTable cue " + name)
# fire shouts: referenced via FireShouts.java
for ev in [e for e in REGISTERED if e.startswith("fire_shout.")]:
    if re.search(r"fire_shout\.|SHOUT_NAMES|FireShouts", MAIN.get("sound/FireShouts.java", "")):
        mark(ev, "sound/FireShouts")
# air: table rows are reached through AirLinks/AirCues for every row whose beat is played; the
# glider and world rows are named in code. Row reference is decided in the air section below.
# water / earth catalog constants and handles
for k, v in WATER_CONST.items():
    if re.search(r"WaterSoundCatalog\." + k + r"\b", ALL_USE) or re.search(r"\bWaterSounds\." + k + r"\b", ALL_USE):
        mark(v, "constant " + k)
for k, v in WATER_CUE_ENUM.items():
    if re.search(r"Cue\." + k + r"\b", ALL_USE):
        mark(v, "WaterSoundCues.Cue." + k)
for m2 in re.finditer(r'RegistryObject<SoundEvent>\s+([A-Z_]+)\s*=\s*(?:get|hero)\("([a-z0-9_.]+)"\)', MAIN["registry/EarthSounds.java"]):
    nm, ev = m2.group(1), m2.group(2)
    if "." not in ev:
        ev = "earth.hero." + ev
    if re.search(r"EarthSounds\." + nm + r"\b", ALL_USE):
        mark(ev, "EarthSounds." + nm)
for m2 in re.finditer(r'RegistryObject<SoundEvent>\s+([A-Z_]+)\s*=\s*BY_CUE\.get\(WaterSoundCatalog\.([A-Z_]+)\)', MAIN["registry/WaterSounds.java"]):
    nm, const = m2.group(1), m2.group(2)
    if re.search(r"WaterSounds\." + nm + r"\b", ALL_USE) and const in WATER_CONST:
        mark(WATER_CONST[const], "WaterSounds." + nm)
# literal cue strings anywhere in non-definition main code
LITERALS = set(re.findall(r'"([a-z_]+\.[a-z0-9_.]+)"', ALL_USE))
for ev in REGISTERED:
    if ev in LITERALS:
        mark(ev, "string literal in main code")
# itemised gear cues: "water.item.x" built by GearSounds etc.
for ev in REGISTERED:
    if ev.startswith(("water.item.", "water.ice_dodging.")):
        short = ev.split(".", 2)[-1]
        if re.search(r'"%s"' % re.escape(short), ALL_USE) or re.search(r"\b%s\b" % re.escape(short.upper()), ALL_USE):
            mark(ev, "gear sound short name")
# creature dynamic: CreatureMount builds "creature.<species>.<beat>"
for ev in REGISTERED:
    if ev.startswith("creature."):
        _, species, beat = ev.split(".")
        if re.search(r'"%s"' % beat, MAIN.get("entity/creatures/CreatureMount.java", "")) and beat in ("ambient", "hurt", "death", "angry"):
            mark(ev, "CreatureMount beat '%s'" % beat)
for r_, t_ in MAIN.items():
    if r_.startswith("entity/creatures/"):
        for sp in {e.split(".")[1] for e in REGISTERED if e.startswith("creature.")}:
            if camel(sp) in Path(r_).stem:
                for b_ in re.findall(r'\bcue\("([a-z_]+)"\)', t_):
                    mark("creature.%s.%s" % (sp, b_), "%s cue(\"%s\")" % (Path(r_).stem, b_))
# npc: situations are played through NpcBarks.soundFor via bark(Situation.X)
BARK_SITUATIONS_USED = set(re.findall(r"NpcBarks\.Situation\.([A-Z]+)", ALL_USE)) | set(re.findall(r"Situation\.([A-Z]+)", MAIN.get("npc/NpcBenderEntity.java", "")))
for ev in REGISTERED:
    if ev.startswith("npc.") and ev.rsplit(".", 1)[1].upper() in BARK_SITUATIONS_USED:
        mark(ev, "NpcBenderEntity.bark(Situation.%s)" % ev.rsplit(".", 1)[1].upper())
if re.search(r"avatarStateShout", ALL_USE):
    mark("npc.avatar.state.shout", "AvatarState.avatarStateShout")

# --------------------------------------------------------------------------- ability coverage
ABILITIES = []   # rows
DYN_PLAY = defaultdict(lambda: defaultdict(set))
FAMILY_PLAY = defaultdict(lambda: defaultdict(set))   # (element, family) -> phase -> {files}
PALETTE_PLAY = defaultdict(set)                       # cue -> files (shared palette / hero)


def sounds_event_exists(ev):
    return ev in sounds_json


def custom_event_for(element, family, phase):
    ev = "%s.%s.%s" % (element, family, phase)
    return ev if ev in sounds_json and ev in MANIFESTS or (ev in sounds_json and element == "water") else None


# ---- fire
def fire_beats(i):
    """beat -> (cue, custom?) for ability i with root inheritance, mirrors FireCueTable.beatCue."""
    own, root = i, FIRE_VARIANT.get(i)
    res = {}
    for owner in (root, own):          # own overrides the inherited one
        if not owner:
            continue
        for name, c in FIRE_CUES.items():
            if c["world"]:
                continue
            ab, _, beat = name.partition(".")
            if ab == owner:
                res[beat] = (name, bool(c["custom"]), "own" if owner == own else "inherited from " + owner)
    return res


def classify_beats(beats):
    cast = [(b, v) for b, v in beats.items() if b in CAST_BEATS]
    imp = [(b, v) for b, v in beats.items() if b in IMPACT_BEATS]

    def level(lst):
        if not lst:
            return "none"
        return "custom" if any(v[1] for _, v in lst) else "vanilla"

    return level(cast), level(imp), cast, imp


for i in IDS:
    el = ELEMENT[i]
    root = family_root(i)
    row = {"id": i, "element": el, "family": root, "variant": i != root, "cues": [], "notes": [],
           "files": own_files(i)}
    src = source_text(i)
    needs_impact = bool(NEEDS_IMPACT.search(src))
    if el == "fire":
        beats = fire_beats(i)
        cl, il, cast, imp = classify_beats(beats)
        row["cast"], row["impact"] = cl, il
        row["cues"] = ["%s [%s%s]" % (v[0], b, "" if v[1] else ", vanilla layers") for b, v in sorted(beats.items())]
        if il == "none" and re.search(r"FireProjectile|Projectile", src):
            row["impact"] = "vanilla"
            row["notes"].append("impact: generic fire_projectile.impact fallback (vanilla burn)")
        row["basis"] = "FireCueTable"
    elif el == "air":
        fam_beats = defaultdict(list)
        for n, b, abs_ in AIR_ROWS:
            if i in abs_:
                fam_beats[b].append(n)
        inherited = False
        if root != i:
            for n, b, abs_ in AIR_ROWS:
                if root in abs_ and b not in fam_beats:
                    fam_beats[b].append(n)
                    inherited = True
        got = {b for b in fam_beats}
        cast_b = got & {"WINDUP", "RELEASE", "LOOP", "PULSE", "NAMED"}
        row["cast"] = "custom" if cast_b else "vanilla"
        row["impact"] = "custom" if "IMPACT" in got else "vanilla"
        row["cues"] = ["air.%s [%s]" % (n, b.lower()) for b, ns in sorted(fam_beats.items()) for n in ns]
        if not cast_b:
            row["notes"].append("no air cue row: plays AirCueTable.fallback (vanilla phantom/dragon flap)")
        if inherited:
            row["notes"].append("some beats inherited from family root")
        row["basis"] = "AirCueTable"
        for b, ns in fam_beats.items():
            for n in ns:
                AIR_CUE_USES[n].append(i)
    else:
        files = own_files(i)
        shared_class = False
        if el == "water":
            files = own_files(root)         # variants live in the family class
            shared_class = root != i
        elif not files:
            files = own_files(root)
        reach = reachable(files, el)
        phases = defaultdict(set)
        palette = set()
        vanilla_seen = False
        dyn_own = defaultdict(set)
        dyn_other = defaultdict(set)
        via_root = defaultdict(set)
        for rel in sorted(reach):
            owner = CLASS_IDS[el].get(rel)
            is_own = rel in files
            if not is_own and owner is not None and owner not in (i, root):
                continue                    # another ability's class: not this ability's sound
            from_root_only = (not is_own) and owner is not None
            for call in scan_sound_calls(rel, el, root):
                if call.get("vanilla"):
                    if is_own:
                        vanilla_seen = True
                    continue
                if call.get("palette"):
                    if from_root_only:
                        continue
                    palette |= call["cues"]
                    for c in call["cues"]:
                        PALETTE_PLAY[c].add(rel)
                    continue
                fam = call["family"]
                if fam == root:
                    for ph in call["phases"]:
                        (via_root if from_root_only else phases)[ph].add(rel)
                elif fam is None:
                    for ph in call["phases"]:
                        (dyn_own if is_own else dyn_other)[ph].add(rel)
        for ph, fs in dyn_own.items():
            phases[ph] |= fs
        for ph, fs in via_root.items():
            if ph not in phases:
                row["notes"].append("phase '%s' only in root class %s" % (ph, ", ".join(sorted(Path(x).stem for x in fs))))
        unclear_phase = set()
        for ph, fs in dyn_other.items():
            if ph not in phases:
                unclear_phase.add(ph)
                row["notes"].append("phase '%s' only via a dynamic-family call in %s (cannot tell which family)" % (ph, ", ".join(sorted(Path(x).stem for x in fs))))
        for ph, fs in phases.items():
            for f in fs:
                FAMILY_PLAY[(el, root)][ph].add(f)
        for ph, fs in dyn_other.items():
            for f in fs:
                DYN_PLAY[(el, root)][ph].add(f)
        cast_ph = phases.keys() & ({"windup", "release", "loop"} | EARTH_EXTRA_PHASES)
        impact_ph = "impact" in phases
        def cue_state(ph):
            ev = "%s.%s.%s" % (el, root, ph)
            if el == "earth" and ph in ("cool", "ping"):
                ev = "earth.%s.%s" % (root, ph)
            return "custom" if ev in MANIFESTS else ("vanilla" if ev in sounds_json or el == "water" else "none")
        shared_pal = {c for c in palette if c in MANIFESTS or c in sounds_json}  # palette and hero cues are generated (hero cues redirect to a generated file)
        cast_level = "none"
        if cast_ph:
            cast_level = "custom" if any(cue_state(p) == "custom" for p in cast_ph) else "vanilla"
        elif palette:
            cast_level = "custom" if shared_pal else "vanilla"
            if shared_class is False and not cast_ph:
                row["notes"].append("only shared/palette cues found: %s" % ", ".join(sorted(palette)))
        elif vanilla_seen:
            cast_level = "vanilla"
        if cast_level == "none" and (reach - set(files) or via_root or unclear_phase):
            cast_level = "unclear"
        elif cast_level == "none":
            cast_level = "none"
        impact_level = "none"
        if impact_ph:
            impact_level = "custom" if cue_state("impact") == "custom" else "vanilla"
        elif palette & {"water.impact", "water.ice_shatter", "earth.hero.earthquake_thud"}:
            impact_level = "custom"
        elif "impact" in unclear_phase or "impact" in via_root:
            impact_level = "unclear"
        if shared_class:
            row["notes"].append("variant shares the %s family class: coverage is family-level, variant branches not separable" % root)
            if cast_level == "custom":
                row["confidence"] = "family-level"
        row["cast"], row["impact"] = cast_level, impact_level
        row["cues"] = ["%s.%s.%s" % (el, root, p) for p in FAMILY_PHASES + sorted(EARTH_EXTRA_PHASES) if p in phases] + sorted(palette)
        row["basis"] = "source scan of " + ", ".join(sorted(Path(f).stem for f in files)[:6])
        if not files:
            row["notes"].append("no source file named after this ability or its family")
    row["needs_impact_guess"] = needs_impact
    ABILITIES.append(row)

# air rows referenced? a row is referenced when some ability uses its beat (or a named world/glider row)
NAMED_REF = {"glider_flight_loop", "glider_snap_open", "glider_snap_close"}
for n, b, abs_ in AIR_ROWS:
    ev = "air." + n
    if n in NAMED_REF or b == "NAMED" or n.startswith("world_"):
        if re.search(r"\b(%s)\b" % "|".join(["AirTempleHooks", "TempleSfx", "AirCueTable", "GliderController"]), ALL_USE):
            mark(ev, "named row via TempleSfx/GliderController/AirCueTable")
    elif AIR_CUE_USES.get(n):
        mark(ev, "AirLinks beat for " + ", ".join(AIR_CUE_USES[n][:3]) + ("..." if len(AIR_CUE_USES[n]) > 3 else ""))

# fire/water/earth family cue references from the scan
for (el, fam), phs in FAMILY_PLAY.items():
    for ph, fs in phs.items():
        mark("%s.%s.%s" % (el, fam, ph), "played from " + ", ".join(sorted(Path(x).stem for x in fs)[:3]))
for (el, fam), phs in DYN_PLAY.items():
    for ph, fs in phs.items():
        mark("%s.%s.%s" % (el, fam, ph), "dynamic-family call in " + ", ".join(sorted(Path(x).stem for x in fs)[:3]))
# every other main file (world, entity, items...): resolved family calls and hero cues
for rel in USE_FILES:
    for el_ in ("water", "earth"):
        if el_ == "water" and "playFamily(" not in MAIN[rel] and "WaterSoundPlayer" not in MAIN[rel]:
            continue
        if el_ == "earth" and "EarthSoundCues" not in MAIN[rel]:
            continue
        for call in scan_sound_calls(rel, el_, file_family_const(rel)):
            if call.get("family"):
                for ph in call["phases"]:
                    mark("%s.%s.%s" % (el_, call["family"], ph), "played from " + Path(rel).stem)
            for c in call["cues"]:
                if c.startswith(("water.", "earth.")):
                    mark(c, "played from " + Path(rel).stem)
for cue, fs in PALETTE_PLAY.items():
    mark(cue, "played from " + ", ".join(sorted(Path(x).stem for x in fs)[:3]))
# water layers and hero references count as played through the player
for lay in re.findall(r'List\.of\((ICE_GROAN|STEAM)\)', water_cat_src):
    mark("water." + lay.lower(), "WaterSoundCatalog.LAYERS")
for k in re.findall(r'refs\.put\("([a-z_.]+)"', water_cat_src):
    mark(k, "HERO_REFERENCES alias")
# fire cues reached by name from the table are marked above; fire cast cues played by literal in code
# earth hero cues alias a family cue file (sounds.json redirect) and are played by EarthSoundCues.hero

# --------------------------------------------------------------------------- cue cross-check
cross = []     # per cue rows
orph = {"ogg_without_event": [], "event_without_ogg": [], "manifest_without_ogg": [], "registered_without_event": [],
        "event_without_manifest": [], "event_not_registered": [], "registered_not_referenced": [],
        "bad_format": [], "manifest_without_event": []}
used_stems = set()
for ev in sorted(sounds_json):
    files, aliases = event_files(ev)
    for f in files:
        used_stems.add(f)
    info_list = [(f, ogg_info(f)) for f in files]
    missing = [f for f, inf in info_list if inf is None]
    bad = ["%s: %sch %sHz" % (f, inf["channels"], inf["rate"]) for f, inf in info_list
           if inf and (inf["channels"] != 1 or inf["rate"] != 44100)]
    alias_ok = all(a in sounds_json for a in aliases)
    cross.append({"event": ev, "ogg_ok": not missing and alias_ok and bool(files or aliases), "missing_files": missing,
                  "format_ok": not bad, "format": bad, "registered": ev in REGISTERED,
                  "referenced": ev in SPECIAL_REF, "ref": SPECIAL_REF.get(ev, ""), "manifest": ev in MANIFESTS,
                  "alias": bool(aliases) and not files})
    if missing:
        orph["event_without_ogg"].append(ev + " -> " + ", ".join(missing))
    if bad:
        orph["bad_format"].append(ev + ": " + "; ".join(bad))
    if ev not in REGISTERED:
        orph["event_not_registered"].append(ev)
    if ev not in MANIFESTS and not (aliases and not files):
        orph["event_without_manifest"].append(ev)
for stem in ALL_OGG:
    if stem not in used_stems:
        orph["ogg_without_event"].append(stem)
for ev, m3 in sorted(MANIFESTS.items()):
    if m3["file"] and not (OGG_ROOT / (m3["file"] + ".ogg")).is_file():
        orph["manifest_without_ogg"].append(ev + " -> " + m3["file"])
    if ev not in sounds_json:
        orph["manifest_without_event"].append(ev)
for ev in sorted(REGISTERED):
    if ev not in sounds_json:
        orph["registered_without_event"].append(ev)
    if ev in sounds_json and ev not in SPECIAL_REF:
        orph["registered_not_referenced"].append(ev)

# --------------------------------------------------------------------------- non-ability groups
groups = []   # {name, rows:[...]}

# creatures (spec 2026-11-30-creatures-design.md section 3, sound lists)
CREATURE_SPEC = {
    "flying_bison": ["ambient", "calf_ambient", "hurt", "death", "takeoff", "tail_slam"],
    "winged_lemur": ["ambient", "happy", "hurt", "death"],
    "ostrich_horse": ["ambient", "hurt", "death", "footfalls"],
    "polar_bear_dog": ["ambient(bark)", "angry(growl)", "happy whine", "hurt", "death"],
    "eel_hound": ["ambient", "leap", "hurt", "death"],
    "komodo_rhino": ["ambient(snort)", "angry(bellow)", "charge", "hurt", "death"],
    "armadillo_lion": ["roar", "growl", "roll", "hurt", "death"],
    "turtle_duck": ["ambient", "peep", "hurt", "death"],
    "cat_owl": ["hoot", "screech", "flap", "hurt", "death"],
    "koi": [],
    "hog_monkey": [],
}
creature_rows = []
have = defaultdict(set)
for ev in REGISTERED:
    if ev.startswith("creature."):
        _, sp, beat = ev.split(".")
        have[sp].add(beat)
for sp, spec in CREATURE_SPEC.items():
    ent = [r for r in MAIN if r.startswith("entity/creatures/") and camel(sp) in Path(r).stem]
    ent_txt = "\n".join(MAIN[r] for r in ent)
    played = sorted(b for b in have[sp] if ("creature.%s.%s" % (sp, b)) in LITERALS or ("creature.%s.%s" % (sp, b)) in SPECIAL_REF)
    unreferenced = sorted(b for b in have[sp] if ("creature.%s.%s" % (sp, b)) not in SPECIAL_REF)
    spec_missing = []
    for s in spec:
        key = re.sub(r"\(.*\)", "", s)
        alt = re.search(r"\((.*)\)", s)
        if key not in have[sp] and key.replace(" ", "_") not in have[sp]:
            spec_missing.append(s)
    creature_rows.append({"creature": sp, "spec_sounds": spec, "catalog_cues": sorted(have[sp]),
                          "spec_without_cue": spec_missing, "cues_not_referenced": unreferenced,
                          "entity_files": sorted(Path(r).stem for r in ent),
                          "plays_vanilla_only": bool(ent) and not have[sp]})
groups.append(("creatures", creature_rows))

# npc barks
npc_rows = []
VOICES = defaultdict(set)
for ev in REGISTERED:
    if ev.startswith("npc."):
        _, nation, voice, sit = ev.split(".")
        VOICES[(nation, voice)].add(sit)
ALL_SIT = ["spot", "attack", "hurt", "flee", "victory", "greet", "teach", "refuse"]
USED_SIT = {s.lower() for s in BARK_SITUATIONS_USED}
for (nation, voice), sits in sorted(VOICES.items()):
    npc_rows.append({"voice": "%s.%s" % (nation, voice), "has": sorted(sits),
                     "lacks": [s for s in ALL_SIT if s not in sits and nation != "avatar"],
                     "has_but_never_triggered": sorted(s for s in sits if s not in USED_SIT and nation != "avatar")})
groups.append(("npc_barks", npc_rows))

# lava abilities and Ostrin Kell
lava = [r for r in ABILITIES if r["family"] == "lavabending"]
ostrin = {"npc": "Master Ostrin Kell (npc.avatarbending.name.master_ostrin_kell)",
          "voice": "earth.master (nation EARTH_KINGDOM, rank MASTER)",
          "voice_situations": sorted(VOICES.get(("earth", "master"), [])),
          "situations_missing": [s for s in ALL_SIT if s not in VOICES.get(("earth", "master"), set())],
          "note": "no dedicated lines; he plays the generic earth master voice, and the spec gives him no sound"}

# items (7 missing-items) and other item cues
SEVEN = {
    "poison_knife": "PoisonKnifeItem", "pearl_handled_dagger": "PearlHandledDaggerItem",
    "kabuki_mask": "KabukiMaskItem", "paper_dragon": "PaperDragonItem",
    "fire_flakes": "SpicyFoodItem", "chili": "SpicyFoodItem", "pai_sho_tile_set": "AirLoreItem",
}
item_rows = []
for nm, cls in SEVEN.items():
    rel = ALL_CLASSES.get(cls)
    txt = MAIN.get(rel, "")
    vanilla = sorted(set(re.findall(r"SoundEvents\.([A-Z_0-9]+)", txt)))
    custom = sorted(set(re.findall(r'"((?:fire|water|earth|air)\.[a-z0-9_.]+)"', txt)))
    item_rows.append({"item": nm, "class": cls, "file": rel, "spec_gives_sound": False,
                      "vanilla_sounds": vanilla, "custom_cues": custom,
                      "status": "custom" if custom else ("vanilla" if vanilla else "silent")})
groups.append(("items_seven", item_rows))

# --------------------------------------------------------------------------- gap list
GAPS = []
STYLE = {
    "fire": ("fire_sounds_manifest", "FireCueTable + registry/FireSounds (generate_fire_sounds.py)", "<ability_path>_<beat>"),
    "water": ("water_sounds_manifest", "WaterSoundCatalog + registry/WaterSounds (water/generate_water_sounds.py)", "water.<family>.<phase>"),
    "earth": ("earth_sounds_manifest", "EarthSoundNames + registry/EarthSounds (earth/generate_earth_sounds.py)", "earth.<family>.<phase>"),
    "air": ("air_sounds_manifest", "AirCueTable + registry/AirSounds (air/generate_air_sounds.py)", "air_<ability>_<beat>"),
}


def suggest(row, kind):
    el, i = row["element"], row["id"]
    desc = {
        ("cast",): "the release beat of %s" % i.replace("_", " "),
        ("impact",): "%s connecting with a target or surface" % i.replace("_", " "),
    }[(kind,)]
    if el == "fire":
        name = "%s_%s" % (i, "cast" if kind == "cast" else "impact")
        sfx = "fire." + name
    elif el == "air":
        name = "air_%s_%s" % (i.replace("air_", ""), "release" if kind == "cast" else "impact")
        sfx = "air." + name
    else:
        sfx = "%s.%s.%s" % (el, row["family"], "release" if kind == "cast" else "impact")
        if row["variant"] and el == "earth":
            sfx = "earth.%s.%s" % (i, "release" if kind == "cast" else "impact")
    return sfx, desc


for r in ABILITIES:
    el = r["element"]
    cat = STYLE[el]
    if r["cast"] in ("none", "unclear", "vanilla"):
        sev = {"none": "GAP", "unclear": "UNCLEAR", "vanilla": "vanilla-only"}[r["cast"]]
        sfx, desc = suggest(r, "cast")
        GAPS.append({"what": r["id"], "kind": "ability cast", "severity": sev, "owner": el + " / " + cat[1],
                     "missing": "cast/release beat: " + r["cast"], "suggested_cue": sfx, "description": desc + (
                         " (hands-on whoosh, element palette)"), "detail": "; ".join(r["notes"])})
    if r["impact"] in ("none", "unclear", "vanilla") and r["needs_impact_guess"]:
        sfx, desc = suggest(r, "impact")
        GAPS.append({"what": r["id"], "kind": "ability impact", "severity": "vanilla-only" if r["impact"] == "vanilla" else "UNCLEAR",
                     "owner": el + " / " + cat[1], "missing": "impact beat: %s (ability source has hit/damage code)" % r["impact"],
                     "suggested_cue": sfx, "description": desc, "detail": "heuristic: source matches hit/damage regex"})

for ev in orph["registered_without_event"]:
    GAPS.append({"what": ev, "kind": "registered without sounds.json", "severity": "GAP", "owner": REGISTERED[ev],
                 "missing": "sounds.json entry + ogg", "suggested_cue": ev, "description": "add to sounds.json", "detail": ""})
for ev in orph["registered_not_referenced"]:
    GAPS.append({"what": ev, "kind": "cue never referenced from main code", "severity": "UNCLEAR",
                 "owner": REGISTERED.get(ev, "?"), "missing": "no caller found (static scan; dynamic names may hide one)",
                 "suggested_cue": ev, "description": "wire it or remove it", "detail": ""})
for row in creature_rows:
    for s in row["spec_without_cue"]:
        GAPS.append({"what": "creature %s: %s" % (row["creature"], s), "kind": "spec sound without cue", "severity": "GAP",
                     "owner": "creature / CreatureSoundCatalog + registry/CreatureSounds (creatures/generate_creature_sounds.py)",
                     "missing": "cue not in catalog",
                     "suggested_cue": "creature.%s.%s" % (row["creature"], re.sub(r"[^a-z]+", "_", re.sub(r"\(.*\)", "", s)).strip("_")),
                     "description": "%s: %s (spec 3.x sound list)" % (row["creature"].replace("_", " "), s), "detail": ""})
for row in npc_rows:
    if row["has_but_never_triggered"]:
        GAPS.append({"what": "npc voice " + row["voice"], "kind": "bark lines never triggered", "severity": "UNCLEAR",
                     "owner": "npc / NpcBarkCatalog (npc/generate_npc_barks.py)",
                     "missing": "situations with lines but no bark() caller: " + ", ".join(row["has_but_never_triggered"]),
                     "suggested_cue": "(wire bark call)", "description": "no new audio, wire the situation", "detail": ""})
    if row["lacks"] and row["voice"] != "avatar.state":
        GAPS.append({"what": "npc voice " + row["voice"], "kind": "bark situation without lines", "severity": "optional",
                     "owner": "npc / NpcBarkCatalog (npc/generate_npc_barks.py)",
                     "missing": "no lines for: " + ", ".join(row["lacks"]) + " (spec lists 8 situations; not every voice needs all)",
                     "suggested_cue": "npc.%s.%s" % (row["voice"], row["lacks"][0]),
                     "description": "short in-voice line for the situation", "detail": ""})
for it in item_rows:
    if it["status"] != "custom":
        GAPS.append({"what": "item " + it["item"], "kind": "item without sound", "severity": "optional",
                     "owner": "fire/air gear lane (add INTO the element catalog)",
                     "missing": "the spec gives this item no sound; current: " + it["status"] + (
                         " (%s)" % ", ".join(it["vanilla_sounds"]) if it["vanilla_sounds"] else ""),
                     "suggested_cue": ("fire.item." if it["item"] != "pai_sho_tile_set" else "air.item.") + it["item"] + "_use",
                     "description": "short item-use foley for " + it["item"].replace("_", " "), "detail": "not required by the spec"})
for f in orph["event_without_ogg"] + orph["ogg_without_event"] + orph["manifest_without_ogg"] + orph["bad_format"]:
    GAPS.append({"what": f, "kind": "asset integrity", "severity": "GAP", "owner": "catalog", "missing": "see orphan lists",
                 "suggested_cue": "", "description": "", "detail": ""})

# --------------------------------------------------------------------------- output
def count(pred):
    return sum(1 for r in ABILITIES if pred(r))


summary = {
    "abilities": len(ABILITIES),
    "by_element": {el: count(lambda r, el=el: r["element"] == el) for el in EL_DIR},
    "cast": {k: count(lambda r, k=k: r["cast"] == k) for k in ("custom", "vanilla", "unclear", "none")},
    "impact": {k: count(lambda r, k=k: r["impact"] == k) for k in ("custom", "vanilla", "unclear", "none")},
    "sounds_json_events": len(sounds_json), "ogg_files": len(ALL_OGG), "registered_cues": len(REGISTERED),
    "manifest_entries": len(MANIFESTS), "orphans": {k: len(v) for k, v in orph.items()},
    "gaps": defaultdict(int),
}
for g in GAPS:
    summary["gaps"][g["severity"]] += 1
summary["gaps"] = dict(summary["gaps"])

OUT_DIR.mkdir(parents=True, exist_ok=True)
(OUT_DIR / "gaps.json").write_text(json.dumps({
    "summary": summary, "gaps": GAPS,
    "abilities": [{k: v for k, v in r.items() if k in ("id", "element", "family", "variant", "cast", "impact", "cues", "notes", "needs_impact_guess")} for r in ABILITIES],
    "orphans": orph, "known_uncovered_abilities": sorted(r["id"] for r in ABILITIES if r["cast"] in ("none",)),
}, indent=2) + "\n", encoding="utf-8")


def esc(s):
    return str(s).replace("|", "\\|").replace("\n", " ")


L = []
L.append("# Sound coverage audit\n")
L.append("Generated by `build_scripts/audit_sounds.py` (phase 1: find gaps; filling them is phase 2). "
         "Static scan of source, manifests and sounds.json; no audio was generated. Where the scan cannot tell, the cell says `unclear`.\n")
L.append("## Summary\n")
L.append("- Abilities (lang ids, every variant its own id): **%d** (%s)" % (summary["abilities"], ", ".join("%s %d" % kv for kv in summary["by_element"].items())))
L.append("- Cast/release: custom %(custom)d, vanilla-only %(vanilla)d, unclear %(unclear)d, none %(none)d" % summary["cast"])
L.append("- Impact: custom %(custom)d, vanilla %(vanilla)d, none/not found %(none)d (impact is only expected where the source has hit/damage code; see GAP list)" % summary["impact"])
L.append("- sounds.json events %d; .ogg files %d; registered cues %d; manifest entries %d" % (
    summary["sounds_json_events"], summary["ogg_files"], summary["registered_cues"], summary["manifest_entries"]))
L.append("- Orphans/mismatches: " + ", ".join("%s %d" % kv for kv in summary["orphans"].items()))
L.append("- Gap list rows by severity: " + ", ".join("%s %d" % kv for kv in sorted(summary["gaps"].items())))
L.append("")
L.append("Severity: `GAP` = nothing plays / asset missing; `vanilla-only` = plays only vanilla layers or the element fallback (a custom cue is possible but not required); "
         "`UNCLEAR` = the scan cannot prove it (check by hand or in game); `optional` = the spec gives it no sound.\n")
L.append("## Invariant check (what SoundCatalogAuditTest enforces)\n")
inv = [("event without .ogg", orph["event_without_ogg"]), ("ogg without sounds.json entry", orph["ogg_without_event"]),
       ("sounds.json event without manifest entry", orph["event_without_manifest"]),
       ("manifest entry without ogg", orph["manifest_without_ogg"]),
       ("manifest entry without sounds.json event", orph["manifest_without_event"]),
       ("sounds.json event not registered by a catalog", orph["event_not_registered"]),
       ("registered cue without sounds.json event", orph["registered_without_event"]),
       ("not mono 44.1 kHz", orph["bad_format"])]
for name, lst in inv:
    L.append("- %s: **%d**%s" % (name, len(lst), "" if not lst else " - " + "; ".join(lst[:8]) + (" ..." if len(lst) > 8 else "")))
L.append("- registered cue with no caller found in main code: **%d**" % len(orph["registered_not_referenced"]))
L.append("")

L.append("## GAP LIST\n")
order = {"GAP": 0, "UNCLEAR": 1, "vanilla-only": 2, "optional": 3}
L.append("| Severity | What | Kind | Owner (element / catalog) | Missing piece | Suggested cue | Sound description |")
L.append("|---|---|---|---|---|---|---|")
for g in sorted(GAPS, key=lambda g: (order.get(g["severity"], 9), g["kind"], g["what"])):
    L.append("| %s | %s | %s | %s | %s | %s | %s |" % tuple(esc(g[k]) for k in ("severity", "what", "kind", "owner", "missing", "suggested_cue", "description")))
L.append("")

L.append("## Per-ability coverage\n")
L.append("`cast`/`impact`: custom = generated cue, vanilla = vanilla layers or element fallback only, none = nothing found, unclear = scan cannot tell. "
         "Water variants share their family class, so they show family-level coverage.\n")
L.append("| Ability | Element | Family | Cast | Impact | Cues found | Notes |")
L.append("|---|---|---|---|---|---|---|")
for r in ABILITIES:
    L.append("| %s | %s | %s | %s | %s | %s | %s |" % (r["id"], r["element"], r["family"] if r["variant"] else "(root)", r["cast"], r["impact"],
                                                    esc(", ".join(r["cues"][:8]) + (" ..." if len(r["cues"]) > 8 else "")), esc("; ".join(r["notes"]))))
L.append("")

L.append("## Lavabending (earth) and Master Ostrin Kell\n")
for r in lava:
    L.append("- `%s`: cast %s, impact %s; cues: %s" % (r["id"], r["cast"], r["impact"], ", ".join(r["cues"]) or "none"))
L.append("- Catalog cues: earth.lavabending.{windup,release,impact,loop,cool}; the earth spec section 8 also asks for a furnace roar for streams and a sizzle on contact (the loop/impact cues).")
L.append("- %s: voice %s has lines for %s; missing %s. %s." % (ostrin["npc"], ostrin["voice"], ", ".join(ostrin["voice_situations"]),
                                                          ", ".join(ostrin["situations_missing"]), ostrin["note"]))
L.append("")
L.append("## The seven missing-items items\n")
L.append("None of the seven has a sound in its spec (fire spec section 5 item table, air spec section 8 table).\n")
L.append("| Item | Class | Vanilla sounds | Custom cues | Status |")
L.append("|---|---|---|---|---|")
for it in item_rows:
    L.append("| %s | %s | %s | %s | %s |" % (it["item"], it["class"], ", ".join(it["vanilla_sounds"]) or "-", ", ".join(it["custom_cues"]) or "-", it["status"]))
L.append("")
L.append("## Creatures (spec: 2026-11-30-creatures-design.md section 3)\n")
L.append("| Creature | Catalog cues | Spec sound without a cue | Cues with no caller found |")
L.append("|---|---|---|---|")
for c in creature_rows:
    L.append("| %s | %s | %s | %s |" % (c["creature"], ", ".join(c["catalog_cues"]) or "-", ", ".join(c["spec_without_cue"]) or "-", ", ".join(c["cues_not_referenced"]) or "-"))
L.append("")
L.append("## NPC barks\n")
L.append("Situations the code triggers: %s.\n" % ", ".join(sorted(USED_SIT)))
L.append("| Voice | Lines for | No lines for | Lines but never triggered |")
L.append("|---|---|---|---|")
for n in npc_rows:
    L.append("| %s | %s | %s | %s |" % (n["voice"], ", ".join(n["has"]), ", ".join(n["lacks"]) or "-", ", ".join(n["has_but_never_triggered"]) or "-"))
L.append("")
L.append("## Orphan lists\n")
for k, v in orph.items():
    L.append("### %s (%d)\n" % (k, len(v)))
    for x in v[:200]:
        L.append("- " + x)
    L.append("")
L.append("## Method notes and limits\n")
L.append("- Fire coverage comes from `FireCueTable` (the table the game plays from); air from `AirCueTable` rows (every air beat without a row plays a vanilla fallback, so air is never silent).")
L.append("- Water and earth coverage comes from scanning the ability class, and the same-element classes it names, for `playFamily` / `EarthSoundCues.play` / `Cue.X` calls; "
         "`familyPath()` resolves to the ability's family root. Dynamic family arguments are credited to every family that reaches that class and flagged in the notes.")
L.append("- `needs impact` is a regex guess (damage, knockback, hit-result or entity-query code in the ability source), so impact rows are UNCLEAR, never GAP.")
L.append("- A cue counts as referenced when a family/phase call, a catalog constant, a handle, a string literal or a documented dynamic pattern reaches it from non-test main code.")
(OUT_DIR / "report.md").write_text("\n".join(L) + "\n", encoding="utf-8")
print(json.dumps(summary, indent=2))
