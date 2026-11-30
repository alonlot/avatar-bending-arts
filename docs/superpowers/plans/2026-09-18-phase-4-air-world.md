# Phase 4C — Air Nomads World: Temples, Gates, Thirty-Six Tiers, Anointing, Airball, Sound

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** The Air Nomads exist in the world. A non-bender can climb to a Summit Air Temple, pass
the airbending gates without touching a panel and awaken as an airbender; an airbender can climb
the thirty-six-tier ladder (nine canon trial kinds at four escalating levels), learn Novice
scrolls at the summit and Adept scrolls in the rare Hanging Temple's Great Library, be taught
Master techniques one bracket at a time by the master seat, and be anointed a master in the
incense-filled hall when the smoke rings the wind chimes. Temple doors answer only to
airbending, each with its canon alternative route. Sound is built free-first, with exactly eight
paid hero cues.

**Architecture:** Every rule that can be pure is pure: the ladder, the trial state machine, the
gate-panel sweep geometry, the master brackets, the anointing and door rules, the sand-painting
grid and the sound-cue table live in `core/air/temple` and `core/air/sound` with no Minecraft
imports and are JUnit-tested. A thin Minecraft shell (`world/air`) owns the per-player trial
tracker, the one adapter onto Plan 4A's `AirData`, the world-scoped `SavedData`, the temple sound
router and the hook facade Plan 4B calls. Blocks in `block/air` report events to the tracker and
never decide outcomes themselves. Structures are Python build scripts writing vanilla structure
templates, placed by data-driven jigsaw JSON — the summit as three jigsaw pieces, the hanging
temple as two templates sharing one frame (`list_pool_element`).

**Tech Stack:** Minecraft 1.20.1, Forge 47.4.23, Java 17, ForgeGradle 6, JUnit 5, GameTest
(`runGameTestServer`), Python 3.10 + Pillow 10.4, Playwright + system Chrome (headless renders),
ffmpeg 6.0, ElevenLabs sound-generation API.

**Spec:**
- `docs/superpowers/specs/2026-09-17-air-nomads-design.md` — **the authority**; sections 4, 5, 7,
  8, 9, 10 are implemented here (sections 2, 3, 6 belong to Plans 4A/4B)
- `docs/superpowers/specs/2026-09-17-avatar-bending-arts-design.md` (master — sections 5.4, 8, 9,
  10.1, 11 binding)
- `docs/superpowers/plans/2026-09-17-phase-1a-foundation.md` (format template; `BenderState`,
  `ScrollItem`, `Abilities.REGISTRY` consumed as they exist in `src/`)
- `docs/superpowers/plans/2026-09-17-phase-1e-fire-world.md` (sibling plan — this plan mirrors
  its pipeline and corrects three of its latent errors, see Rulings R-STRUCTDIR, R-LAYERING,
  R-EXPORTNS)
- `C:\Users\alonl\.avatar-tools\CONTROLLER_RULES.md` and
  `.superpowers/sdd/phase-4/progress.md` rulings — binding

## Global Constraints

- Minecraft **1.20.1**, Forge **47.4.23**, Java **17**. mod_id `avatarbending`, package
  `com.avatarbending`. Never change versions, `build.gradle` dependencies, the mixin refmap run
  properties, the playerAnimator patch/JarJar machinery, `CREDITS.txt` or the SHA-256 pin.
- Worktree: `C:\Users\alonl\avatar_wt\phase-4-air` (branch `phase-4-air`, base `5727180`). Work
  only there. Every path below is relative to that root.
- **Every Gradle command** runs from the worktree root as
  `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew <args>`. Written below as
  `HEAVY <args>` for brevity — always expand it. Never kill or bypass the lock. If a build fails
  with a dependency suddenly missing or a zero-length jar, re-run it; do not touch `build.gradle`.
- **No GUI.** In-game verification is GameTests (`HEAVY runGameTestServer`) and headless
  Playwright renders. Never script mouse/keyboard.
- **Plan 4A runs first** and provides `AirData`, `AirItems`, `AirBlocks` (see Interfaces). This
  plan touches 4A's names **only** through `world/air/AirAccess.java`; if 4A's names differ,
  that one file changes and nothing else.
- **Plan 4B runs after 1D lands.** Scrolls and bracket teaching for air ability ids that are not
  yet registered fail safe (`ScrollItem.use()` returns `fail` when `Abilities.REGISTRY.get(id)` is
  empty; the master seat skips unregistered ids and grants them on a later visit). Expected, not
  a bug.
- **Merge safety.** Air registrations go in `AirBlocks`, `AirItems` (4A's, appended),
  `AirBlockEntities`, `AirEntities`, `AirSounds`, `AirPaintings` (this plan's). Shared files —
  `AvatarBending.java`, `en_us.json`, `sounds.json` — get small append-only hooks; lang and
  sound entries go in one contiguous air block each.
- **Purity.** `core/air/temple/*` and `core/air/sound/*` import nothing from `net.minecraft` or
  `net.minecraftforge`. `ClientBoundaryTest` must keep passing.
- **Server authority.** Trials, doors, the seat and the ceremony decide everything on the server.
  Blocks only report (`AirTrialTracker.on*`); nothing is awarded on the client.
- **No invented content.** Every block, trial and room below cites its spec section in a comment.
  Deviations are labelled `Deviation:` inline and listed in the Rulings table.
- **Structures are never committed unseen.** Every structure task renders textured stills
  (including a cutaway of every sealed room) and the hanging temple is also rendered **from
  below**, before its commit step. Reviewers look at the PNGs.
- **Sound costs money.** Tier 1/2 for every cue first (Task 13); exactly eight Tier-3 cues, each
  generated once, by a script that refuses to overwrite (Task 14).
- **Tests must be able to fail.** Every GameTest/JUnit guarding a behaviour has a named
  "break it" step: make the stated one-line change, watch the named test go red, restore it,
  watch it go green, and record both runs in the task report.
- **Master moves.** Before Task 1 and before the final task's review run
  `git -C C:/Users/alonl/avatar_wt/phase-4-air log --oneline 5727180..master`; if master moved,
  `git merge master`, resolve, re-run `HEAVY build`, and ledger it.
- Commits add **specific paths** (never `git add -A`; never `build/`, `.gradle/`, `run/`,
  `.superpowers/`) and end with the trailer
  `Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>`. If git complains about identity use
  `git -c user.email=david.bolotnikoff@gmail.com -c user.name=alonl commit ...`.

## Rulings made by this plan

Controller rulings in `progress.md` (R-SPLIT … R-TOOLS) are binding and not repeated. New ones:

| Id | Ruling — why — cost if wrong |
|---|---|
| R-STRUCTDIR | Templates live in `data/avatarbending/structures/air/*.nbt` — verified: 1.20.1's `StructureTemplateManager` uses the prefix `"structures"` (javap constant); 1E's `structure/` is the 1.21 layout and would never load — cost if wrong: none, a GameTest proves every template loads |
| R-LAYERING | A `sounds.json` event's `sounds` list is a *weighted random pick*, not a layer. Tier-1 retunes are `"type":"event"` entries (volume/pitch multiply — verified `MultipliedFloats` in `SoundManager$Preparations$1`); Tier-2 layering is done in code by `AirSounds.play` over `AirCueTable` layers — cost if wrong: none |
| R-EXPORTNS | `export_assets.py` defaults `--mod-namespace hogwartsmagic`; every call here passes `--mod-namespace avatarbending` or modded blocks render as missing — cost: none |
| R-ADEPT | Air's only route to `MasteryTier.ADEPT` is the ladder: 6 cleared tiers promote NOVICE→ADEPT (`TierLadder.ADEPT_THRESHOLD`); MASTER is set only by the anointing — spec 4 gives no Adept rite — cost: one constant |
| R-BRACKET-TIER | Master techniques are taught one per 6 tiers (air_scooter 6, air_spout 12, tornado 18, air_blades 24, concussive_wake 30, spiritual_projection 36) through the normal `BenderState.learn`. **Plan 4B must declare these six with `requiredTier() == ADEPT`** so a bracket-taught technique is castable before anointing (and the air scooter can be performed for the invention path); `yangchen_suffocation` declares MASTER and is taught only to the anointed — cost if 4B declares MASTER: brackets report "tier too low" until anointing (fail-safe) |
| R-TIER9 | The ninth trial kind is the Western temple's **racetrack** (spec 5, Hanging Temple list): an ordered-checkpoint timed loop at the hanging temple — cost: swap one enum constant |
| R-POLE | Pole-field levels count *distinct* marked caps, not an order (the order would be invisible to the player) — cost: constant |
| R-GATEGEOM | Gate panels are block-entity boards spun about a vertical hub, rendered by a BER; contact is an analytic segment sweep (`GateSweep`), not a collision box. Idle boards still push people off (no attempt fails) — cost: renderer polish |
| R-MANUALDOOR | Deviation: until 4B's sustained Air Blast exists, an airbender may right-click the pipe ring to drive it (8 chi per push, 3 pushes). It stays afterwards as the slower path — cost: delete one branch |
| R-SEATSITE | The master seat and the anointing hall are at the Hanging Temple (spec 5: "Master trial site"); the summit is the awakening site and holds eight of nine trial kinds — cost: master content is rarer |
| R-PRESIDING | After the robe is removed, if no other airbender rings the chimes within 80 ticks, the presiding-master block bends the smoke itself (R-NPC stand-in for "the other airbenders present") — cost: none |
| R-AWAKENTIER | A non-bender's clean gate run awakens them **and** records GATES level 1 as their first tier — cost: one line |
| R-VIALS | Deviation: the sand vials beside the Avatar's-quarters painting surface are shown as coloured candles in the template (4A's vials are items, not blocks); real vials paint on the `sand_painting` block — cost: cosmetic |
| R-MANIFEST | Generators write `data/avatarbending/air_worldgen_manifest.json` (every template id + every `avatarbending:` block id they place); a GameTest asserts each template loads and each block id is registered — catches 4A id drift in templates — cost: one small data file |
| R-COMPOSE | Summit = jigsaw (core start + training and garden children); hanging temple = `list_pool_element` of two templates sharing one frame (crag + halls) — both verified codec names — cost: none |
| R-CUTPREVIEW | Headless stills cannot pass `cut=` through `render_flythrough.py`, so generators also write cutaway previews (near half removed) to `build/air_preview/`; those are what the stills render — cost: none |

## Interfaces assumed from Plan 4A (reconcile in `AirAccess` only)

```java
// com.avatarbending.core.air.AirData  (capability holder, like BenderData)
public static LazyOptional<AirData> of(Player player);
public AirState state();
public static void sync(ServerPlayer player);       // self sync + R-TATTOO broadcast

// com.avatarbending.core.air.AirState  (pure)
boolean clearTier(int index);        // index 0..35; returns true if newly cleared
boolean isTierCleared(int index);
int clearedTierCount();              // 0..36
boolean isTattooed();   void setTattooed(boolean v);
boolean isTempleBarred(); void setTempleBarred(boolean v);
void reduceAttachment(float amount); // units are 4A's attachment units
boolean isGliding();    void setGliding(boolean v);   // setter used by GameTests only

// com.avatarbending.registry.AirItems
public static final DeferredRegister<Item> ITEMS;          // already registered on the mod bus
public static final RegistryObject<Item> ANOINTING_ROBE;   // chest-slot ArmorItem (R-ARMOR)
// com.avatarbending.item.air.SandVialItem  — public DyeColor color()
// com.avatarbending.registry.AirBlocks
public static final DeferredRegister<Block> BLOCKS;        // already registered on the mod bus
// block id "avatarbending:moon_peach" — the temple crop (placed in its default state)
```

## Interfaces this plan provides to Plan 4B (the hook contract)

All server-side, all called **after** 4B's own chi/cooldown/LOS validation. Each returns
`true` when a temple mechanism consumed the hit.

```java
// com.avatarbending.world.air.AirTempleHooks
enum AirHit { GUST, SUSTAINED, SPIRAL }
static boolean onAirHitsBlock(ServerLevel level, BlockPos pos, ServerPlayer bender,
                              float power, AirHit kind, Vec3 direction);
static boolean onAirHitsEntity(Entity target, Vec3 impulse, ServerPlayer bender);
static boolean onAirScooterActive(ServerPlayer rider);        // call every 10 ticks while riding

// the direct hooks the facade dispatches to (also public):
GatePanelBlock.spinByAirbending(ServerLevel, BlockPos, ServerPlayer, float power)
AirDoorLockBlockEntity.receiveAirbending(ServerLevel, BlockPos, ServerPlayer, float power) // SUSTAINED only
WindChimesBlock.ringByAir(ServerLevel, BlockPos, @Nullable ServerPlayer)
IncenseBurnerBlock.bendSmoke(ServerLevel, BlockPos, ServerPlayer)
StrawBurnerBlock.onAirGust(ServerLevel, BlockPos, ServerPlayer, Vec3 direction, boolean spiral)
SandPaintingBlock.blowAway(ServerLevel, BlockPos)
AirballEntity.pushByAir(Vec3 impulse, @Nullable ServerPlayer by)
MasterSeatBlock.witnessAirScooter(ServerLevel, ServerPlayer)   // the invention path
// sound: com.avatarbending.registry.AirSounds.play(Level, double x, double y, double z,
//        AirCueTable.AirCue cue, SoundSource source) — one AirCue per ability windup/release/impact/loop
```

Which techniques count as SPIRAL for the straw exercise is 4B's call; this plan's GameTests
drive the hooks directly.

---

## File Structure

| File | Responsibility |
|---|---|
| `.claude/skills/rendering-minecraft-structures/**` | copied verbatim (R-TOOLS) |
| `.claude/launch.json` | `structure-viewer` preview config |
| `build_scripts/render_flythrough.py` | copied verbatim — headless stills + MP4 |
| `build_scripts/air/air_nbt.py` | NBT writer, geometry helpers, palettes, manifest, previews |
| `build_scripts/air/generate_air_textures.py` | Pillow: every air block/item/painting texture |
| `build_scripts/air/generate_summit_temple.py` | summit core + training + garden templates |
| `build_scripts/air/generate_hanging_temple.py` | crag + halls templates |
| `build_scripts/air/shots_*.json` | named still-camera lists for `render_flythrough.py --stills` |
| `build_scripts/air/generate_air_sounds.py` | the eight Tier-3 cues, generate-once |
| `core/air/temple/TrialKind, TrialParams, TierLadder, TrialAttempt, GateSweep, MasterBrackets, AnointingRules, DoorRules, SandPaintingGrid` | pure rules |
| `core/air/sound/AirCueTable` | pure cue → layer table |
| `world/air/AirAccess` | the only 4A adapter |
| `world/air/AirTrialTracker` | per-player attempts, pass/fail, tier recording, awakening |
| `world/air/AirTempleData` | `SavedData`: invention-path witnesses |
| `world/air/GateCourse` | spins every panel of one course |
| `world/air/AnointingSite` | counts lit incense / banners around the dais |
| `world/air/TempleSfx` | every temple sound moment, one place |
| `world/air/AirTempleHooks` | 4B facade |
| `block/air/*` | 20 blocks (+ `CourseKind`) |
| `block/air/entity/*` | 5 block entities + `SpinningBoard` |
| `entity/air/AirballEntity` | the hollow slotted ball |
| `client/air/AirClientSetup, SpinningBoardRenderer, SandPaintingRenderer, AirQuads` | client only |
| `registry/AirBlockEntities, AirEntities, AirSounds, AirPaintings` | new DeferredRegisters |
| `gametest/air/*` | GameTests (excluded from the shipped jar by the existing `gametest/**` pattern) |
| `data/avatarbending/structures/air/*.nbt` | 5 templates |
| `data/avatarbending/worldgen/{structure,structure_set,template_pool}/air/**` | placement |
| `data/avatarbending/tags/worldgen/biome/has_structure/{summit,hanging}_air_temple.json` | biomes |
| `data/avatarbending/loot_tables/chests/{summit_temple_novice,hanging_temple_adept}.json` | scroll loot |

---
### Task 1: Rendering tooling and the air NBT library

Nothing structural may be committed unseen, so the renderers and the writer come first.

**Files:**
- Create: `.claude/skills/rendering-minecraft-structures/` (verbatim copy: `SKILL.md`,
  `render_structure.py`, `block_census.py`, `textured/export_assets.py`, `textured/serve.py`,
  `textured/viewer.html`, `textured/vendor/**`)
- Create: `.claude/launch.json`
- Create: `build_scripts/render_flythrough.py` (verbatim copy)
- Create: `build_scripts/air/air_nbt.py`
- Create (deleted in Step 7): `build_scripts/air/_smoke_air.py`

**Interfaces:**
- Consumes: nothing
- Produces (`build_scripts/air/air_nbt.py`, imported by Tasks 11-12):
  `write_nbt(path, root)`, `build_template(blocks, entities=None)`, `noise(x,y,z,salt)`,
  `tex(palette,x,y,z,salt)`, `put(b,pos,name,props=None)`, `fill(...)`, `fill_tex(...)`,
  `stair(b,pos,name,facing,half='bottom',shape='straight')`, `slab(b,pos,name,kind='bottom')`,
  `chest(b,pos,facing,loot)`, `disc(b,cx,y,cz,r,palette,salt=0)`,
  `cylinder_shell(b,cx,cz,y0,y1,r,palette,salt=0)`, `cone(b,cx,cz,y0,height,r0,palette,salt=0,down=False,tip=None)`,
  `helix(cx,cz,r,y0,y1,count,turns,phase=0.0)`, `jigsaw(b,pos,orientation,name,target,pool)`,
  `painting(x,y,z,facing,variant)`, `crop(b,x0,y0,z0,x1,y1,z1)`, `cut_near_half(b,axis)`,
  `shift(b,dx,dy,dz)`, `merge(dst,src,dx=0,dy=0,dz=0)`, `write(name,b,entities=None)`,
  `write_preview(name,b,entities=None)`, `reachable(b,start,doors_open=False)`,
  `assert_reachable(b,start,targets,doors_open=False,label='')`; palettes `PALE, ROCK, PATH, BEAM, FLOOR_WOOD, COLUMN,
  COLUMN_CAP, BLUE_SPIRE, GREEN_SPIRE, BASALT`; constants `STRUCT_DIR, PREVIEW_DIR, MANIFEST`.

- [ ] **Step 1: Copy the skill and the flythrough script verbatim**

```bash
cd C:/Users/alonl/avatar_wt/phase-4-air
HP="C:/Users/alonl/OneDrive/Desktop/harry potter mod"
mkdir -p .claude/skills build_scripts/air
cp -r "$HP/.claude/skills/rendering-minecraft-structures" .claude/skills/rendering-minecraft-structures
rm -rf .claude/skills/rendering-minecraft-structures/__pycache__ \
       .claude/skills/rendering-minecraft-structures/textured/build \
       .claude/skills/rendering-minecraft-structures/textured/__pycache__
cp "$HP/build_scripts/render_flythrough.py" build_scripts/render_flythrough.py
diff -r "$HP/.claude/skills/rendering-minecraft-structures/SKILL.md" .claude/skills/rendering-minecraft-structures/SKILL.md && echo SAME
```

Expected: `SAME`. `textured/build/` is the Hogwarts project's exported atlas and must not come
along (it is regenerated per structure). Do **not** edit any copied file — R-TOOLS requires a
byte-identical copy so the add/add merge with Plan 1E resolves trivially.

- [ ] **Step 2: Write `.claude/launch.json`**

```json
{
  "version": "0.0.1",
  "configurations": [
    {
      "name": "structure-viewer",
      "runtimeExecutable": "python",
      "runtimeArgs": [
        ".claude/skills/rendering-minecraft-structures/textured/serve.py",
        ".claude/skills/rendering-minecraft-structures/textured/build",
        "8731"
      ],
      "port": 8731
    }
  ]
}
```

- [ ] **Step 3: Write `build_scripts/air/air_nbt.py`**

The writer is 1E's proven one (gzipped unnamed root, `DataVersion 3465`, `mtime=0`) plus the
geometry this element needs: cylinders, cones (spires up **and** down), a helix (the sanctuary),
jigsaw blocks (summit pieces), painting entities (bison paintings), crops/shifts/merges for
previews, and a manifest that a GameTest reads back (R-MANIFEST).

```python
"""Air Nomad structure authoring library (Plan 4C).

Structure templates are gzipped NBT; every air structure is described in Python and compiled to
.nbt. A build is a dict (x, y, z) -> (block_id, props_or_None, block_entity_dict_or_None).
Only listed cells are written, coordinates are template-local and must be >= 0.

Templates are written to src/main/resources/data/avatarbending/structures/air/ -- 1.20.1's
StructureTemplateManager reads the "structures" (plural) directory (ruling R-STRUCTDIR).
"""
import gzip
import io
import json
import math
import os
import struct

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
STRUCT_DIR = os.path.join(ROOT, 'src', 'main', 'resources', 'data', 'avatarbending',
                          'structures', 'air')
PREVIEW_DIR = os.path.join(ROOT, 'build', 'air_preview')
MANIFEST = os.path.join(ROOT, 'src', 'main', 'resources', 'data', 'avatarbending',
                        'air_worldgen_manifest.json')

# --- minimal NBT writer (1E's, unchanged) -------------------------------------------------
TAG_END, TAG_BYTE, TAG_SHORT, TAG_INT = 0, 1, 2, 3
TAG_FLOAT, TAG_DOUBLE, TAG_STRING, TAG_LIST, TAG_COMPOUND = 5, 6, 8, 9, 10
TYPE_IDS = {'byte': TAG_BYTE, 'short': TAG_SHORT, 'int': TAG_INT, 'float': TAG_FLOAT,
            'double': TAG_DOUBLE, 'string': TAG_STRING, 'list': TAG_LIST,
            'compound': TAG_COMPOUND}


def _write_payload(out, value):
    kind = value[0]
    if kind == 'byte':
        out.write(struct.pack('>b', value[1]))
    elif kind == 'short':
        out.write(struct.pack('>h', value[1]))
    elif kind == 'int':
        out.write(struct.pack('>i', value[1]))
    elif kind == 'float':
        out.write(struct.pack('>f', value[1]))
    elif kind == 'double':
        out.write(struct.pack('>d', value[1]))
    elif kind == 'string':
        data = value[1].encode('utf-8')
        out.write(struct.pack('>H', len(data)))
        out.write(data)
    elif kind == 'list':
        elem_kind, items = value[1], value[2]
        out.write(struct.pack('>b', TYPE_IDS[elem_kind] if items else TAG_END))
        out.write(struct.pack('>i', len(items)))
        for item in items:
            _write_payload(out, item)
    elif kind == 'compound':
        for name, child in value[1].items():
            out.write(struct.pack('>b', TYPE_IDS[child[0]]))
            raw = name.encode('utf-8')
            out.write(struct.pack('>H', len(raw)))
            out.write(raw)
            _write_payload(out, child)
        out.write(struct.pack('>b', TAG_END))
    else:
        raise ValueError('unknown tag kind ' + kind)


def write_nbt(path, root):
    buf = io.BytesIO()
    buf.write(struct.pack('>b', TAG_COMPOUND))
    buf.write(struct.pack('>H', 0))
    _write_payload(buf, root)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'wb') as raw:
        with gzip.GzipFile(filename='', mode='wb', fileobj=raw, mtime=0) as fh:
            fh.write(buf.getvalue())


DATA_VERSION = 3465  # 1.20.1


def build_template(blocks, entities=None):
    if not blocks:
        raise ValueError('empty build')
    lo = [min(p[i] for p in blocks) for i in range(3)]
    if min(lo) < 0:
        raise ValueError('negative template coordinate %s -- shift the build first' % (lo,))
    size = [max(p[i] for p in blocks) + 1 for i in range(3)]
    palette, palette_index, block_tags = [], {}, []
    for pos in sorted(blocks):
        name, props, be = blocks[pos]
        key = (name, tuple(sorted((props or {}).items())))
        if key not in palette_index:
            palette_index[key] = len(palette)
            entry = {'Name': ('string', name)}
            if props:
                entry['Properties'] = ('compound', {k: ('string', v) for k, v in props.items()})
            palette.append(('compound', entry))
        tag = {'pos': ('list', 'int', [('int', c) for c in pos]),
               'state': ('int', palette_index[key])}
        if be:
            tag['nbt'] = ('compound', {k: (v if isinstance(v, tuple) else ('string', v))
                                       for k, v in be.items()})
        block_tags.append(('compound', tag))
    return ('compound', {
        'DataVersion': ('int', DATA_VERSION),
        'size': ('list', 'int', [('int', c) for c in size]),
        'palette': ('list', 'compound', palette),
        'blocks': ('list', 'compound', block_tags),
        'entities': ('list', 'compound', [('compound', e) for e in (entities or [])]),
    })


# --- palettes (each kept inside ~40 luma and one hue family -- skill "palette contrast") ----
PALE = [('minecraft:calcite', 4), ('minecraft:polished_diorite', 2), ('minecraft:diorite', 1)]
ROCK = [('minecraft:stone', 4), ('minecraft:andesite', 3), ('minecraft:tuff', 1),
        ('minecraft:cobblestone', 1)]
PATH = [('minecraft:deepslate_tiles', 3), ('minecraft:polished_deepslate', 1),
        ('minecraft:cracked_deepslate_tiles', 1)]
BEAM = 'minecraft:stripped_dark_oak_log'
FLOOR_WOOD = [('minecraft:dark_oak_planks', 5), ('minecraft:spruce_planks', 1)]
COLUMN = 'minecraft:orange_terracotta'
COLUMN_CAP = 'minecraft:yellow_terracotta'
# Southern temple: blue, elaborately decorated (spec 5 "Spire colour, corrected")
BLUE_SPIRE = [('minecraft:light_blue_terracotta', 3), ('minecraft:cyan_terracotta', 1)]
BLUE_BAND = 'minecraft:light_blue_glazed_terracotta'
BLUE_TRIM = 'minecraft:gold_block'
# the other three temples: green, plain
GREEN_SPIRE = [('minecraft:green_terracotta', 4), ('minecraft:green_glazed_terracotta', 1)]
BASALT = [('minecraft:smooth_basalt', 3), ('minecraft:basalt', 2), ('minecraft:tuff', 1)]


# --- geometry ------------------------------------------------------------------------------
def noise(x, y, z, salt=0):
    """Deterministic 0..1 hash; no RNG anywhere so every run writes identical templates."""
    h = (x * 73856093) ^ (y * 19349663) ^ (z * 83492791) ^ (salt * 2654435761)
    h &= 0x7FFFFFFF
    h = (h ^ (h >> 13)) * 1274126177 & 0x7FFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0


def tex(palette, x, y, z, salt=0):
    if isinstance(palette, str):
        return palette
    total = sum(w for _, w in palette)
    roll = noise(x, y, z, salt) * total
    for block, weight in palette:
        roll -= weight
        if roll < 0:
            return block
    return palette[-1][0]


def put(b, pos, name, props=None, be=None):
    b[tuple(pos)] = (name, props, be)


def fill(b, x0, y0, z0, x1, y1, z1, name, props=None):
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for y in range(min(y0, y1), max(y0, y1) + 1):
            for z in range(min(z0, z1), max(z0, z1) + 1):
                b[(x, y, z)] = (name, props, None)


def fill_tex(b, x0, y0, z0, x1, y1, z1, palette, salt=0):
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for y in range(min(y0, y1), max(y0, y1) + 1):
            for z in range(min(z0, z1), max(z0, z1) + 1):
                b[(x, y, z)] = (tex(palette, x, y, z, salt), None, None)


def stair(b, pos, name, facing, half='bottom', shape='straight'):
    b[tuple(pos)] = (name, {'facing': facing, 'half': half, 'shape': shape,
                            'waterlogged': 'false'}, None)


def slab(b, pos, name, kind='bottom'):
    b[tuple(pos)] = (name, {'type': kind, 'waterlogged': 'false'}, None)


def chest(b, pos, facing, loot):
    b[tuple(pos)] = ('minecraft:chest', {'facing': facing, 'type': 'single',
                                         'waterlogged': 'false'},
                     {'id': 'minecraft:chest', 'LootTable': loot})


def disc(b, cx, y, cz, r, palette, salt=0):
    ri = int(math.ceil(r))
    for x in range(cx - ri, cx + ri + 1):
        for z in range(cz - ri, cz + ri + 1):
            if (x - cx) ** 2 + (z - cz) ** 2 <= r * r:
                b[(x, y, z)] = (tex(palette, x, y, z, salt), None, None)


def cylinder_shell(b, cx, cz, y0, y1, r, palette, salt=0):
    """A one-block-thick round wall of radius r (cells whose centre lies within 0.5 of r)."""
    ri = int(math.ceil(r)) + 1
    for x in range(cx - ri, cx + ri + 1):
        for z in range(cz - ri, cz + ri + 1):
            d = math.hypot(x - cx, z - cz)
            if r - 0.5 <= d < r + 0.5:
                for y in range(y0, y1 + 1):
                    b[(x, y, z)] = (tex(palette, x, y, z, salt), None, None)


def clear_cylinder(b, cx, cz, y0, y1, r):
    ri = int(math.ceil(r))
    for x in range(cx - ri, cx + ri + 1):
        for z in range(cz - ri, cz + ri + 1):
            if math.hypot(x - cx, z - cz) < r - 0.5:
                for y in range(y0, y1 + 1):
                    b[(x, y, z)] = ('minecraft:air', None, None)


def cone(b, cx, cz, y0, height, r0, palette, salt=0, down=False, tip=None, band=None,
         band_every=0):
    """A solid tapering spire. down=False grows upward from y0; down=True hangs downward from
    y0 (the Hanging Temple's inverted spires, spec 5). `band` replaces every band_every-th layer
    (the Southern temple's decorated bands). `tip` is a single block past the last layer."""
    for i in range(height):
        r = r0 * (1.0 - i / float(height))
        y = y0 - i if down else y0 + i
        layer_palette = band if (band and band_every and i % band_every == band_every - 1) \
            else palette
        disc(b, cx, y, cz, max(r, 0.45), layer_palette, salt)
    if tip:
        y = y0 - height if down else y0 + height
        props = {'facing': 'down' if down else 'up', 'powered': 'false',
                 'waterlogged': 'false'} if tip == 'minecraft:lightning_rod' else None
        b[(cx, y, cz)] = (tip, props, None)


def helix(cx, cz, r, y0, y1, count, turns, phase=0.0):
    """count points spiralling up a cylinder of radius r: [(x, y, z, angle), ...].
    The sanctuary's statues follow this curve (spec 5: 'spirals around the room in a large
    swirl, corresponding to the Air Nomad insignia')."""
    out = []
    for i in range(count):
        t = i / float(max(1, count - 1))
        a = phase + 2.0 * math.pi * turns * t
        out.append((cx + int(round(r * math.cos(a))), int(round(y0 + (y1 - y0) * t)),
                    cz + int(round(r * math.sin(a))), a))
    return out


def jigsaw(b, pos, orientation, name, target, pool, final_state='minecraft:air',
           joint='rigid'):
    """A jigsaw connector. NBT keys verified against 1.20.1 JigsawBlockEntity constants:
    name, target, pool, final_state, joint. orientation is a FrontAndTop serialized name,
    e.g. 'east_up'."""
    b[tuple(pos)] = ('minecraft:jigsaw', {'orientation': orientation},
                     {'id': 'minecraft:jigsaw', 'name': name, 'target': target, 'pool': pool,
                      'final_state': final_state, 'joint': joint})


FACING_2D = {'south': 0, 'west': 1, 'north': 2, 'east': 3}


def painting(x, y, z, facing, variant):
    """A painting entity for a template. 1.20.1 Painting saves 'variant' (string) and 'facing'
    (2D data value byte); HangingEntity saves TileX/Y/Z (verified javap constants)."""
    return {
        'pos': ('list', 'double', [('double', x + 0.5), ('double', y + 0.5),
                                    ('double', z + 0.5)]),
        'blockPos': ('list', 'int', [('int', x), ('int', y), ('int', z)]),
        'nbt': ('compound', {
            'id': ('string', 'minecraft:painting'),
            'variant': ('string', variant),
            'facing': ('byte', FACING_2D[facing]),
            'TileX': ('int', x), 'TileY': ('int', y), 'TileZ': ('int', z),
        }),
    }


def crop(b, x0, y0, z0, x1, y1, z1):
    """Cells inside the box, re-based to 0,0,0 -- for previews of one room."""
    out = {}
    for (x, y, z), v in b.items():
        if x0 <= x <= x1 and y0 <= y <= y1 and z0 <= z <= z1:
            out[(x - x0, y - y0, z - z0)] = v
    return out


def cut_near_half(b, axis='z'):
    """The viewer's cut=z done in Python, so headless stills can show interiors (R-CUTPREVIEW):
    drop every cell in the near (high) half along the axis."""
    i = 0 if axis == 'x' else 2
    mid = (min(p[i] for p in b) + max(p[i] for p in b)) / 2.0
    return {p: v for p, v in b.items() if p[i] <= mid}


def shift(b, dx, dy, dz):
    return {(x + dx, y + dy, z + dz): v for (x, y, z), v in b.items()}


def merge(dst, src, dx=0, dy=0, dz=0):
    for (x, y, z), v in src.items():
        dst[(x + dx, y + dy, z + dz)] = v


def _modded_ids(b):
    return sorted({v[0] for v in b.values() if v[0].startswith('avatarbending:')})


def _update_manifest(template_id, b):
    data = {'templates': [], 'blocks': []}
    if os.path.exists(MANIFEST):
        with open(MANIFEST, encoding='utf-8') as fh:
            data = json.load(fh)
    data['templates'] = sorted(set(data['templates']) | {template_id})
    data['blocks'] = sorted(set(data['blocks']) | set(_modded_ids(b)))
    with open(MANIFEST, 'w', encoding='utf-8', newline='\n') as fh:
        json.dump(data, fh, indent=2)
        fh.write('\n')


def write(name, b, entities=None):
    """Write data/avatarbending/structures/air/<name>.nbt and record it in the manifest."""
    path = os.path.join(STRUCT_DIR, name + '.nbt')
    write_nbt(path, build_template(b, entities))
    _update_manifest('avatarbending:air/' + name, b)
    print('wrote', os.path.relpath(path, ROOT), '-', len(b), 'cells,',
          len(entities or []), 'entities')
    return path


# --- walkability: reviewers cannot walk a template, so the generators walk it --------------
_THROUGH = {'minecraft:air', 'minecraft:ladder', 'minecraft:vine', 'minecraft:lantern', 'minecraft:chain',
            'minecraft:lily_pad', 'minecraft:jigsaw',
            'avatarbending:air_ambience', 'avatarbending:wind_chimes', 'avatarbending:trial_mat',
            'avatarbending:meditation_mat'}
_NO_SUPPORT = {'minecraft:air', 'minecraft:water', 'minecraft:lava', 'minecraft:vine', 'minecraft:ladder',
               'minecraft:jigsaw', 'avatarbending:air_ambience', 'avatarbending:wind_chimes'}


def _through(v, doors_open, head=False):
    if v is None:
        return True
    name, props = v[0], (v[1] or {})
    if name in _THROUGH or name.endswith('_carpet') or name.endswith('candle'):
        return True
    if name == 'avatarbending:air_door':
        return doors_open or props.get('open') == 'true'
    if name == 'avatarbending:trial_checkpoint':
        return props.get('marker') != 'pole_cap'
    if name == 'avatarbending:trial_hazard':
        return props.get('hazard') == 'sandbag'
    if head and name.endswith('_slab') and props.get('type') == 'top':
        return True                                   # 1.5 clearance: a sneaking crawl space
    return False


def _supports(v, doors_open):
    if v is None:
        return False
    name, props = v[0], (v[1] or {})
    if name in _NO_SUPPORT:
        return False
    if name == 'avatarbending:air_door':
        return not (doors_open or props.get('open') == 'true')
    if name == 'avatarbending:trial_checkpoint':
        return props.get('marker') == 'pole_cap'
    if name == 'avatarbending:trial_hazard':
        return props.get('hazard') != 'sandbag'
    return True


def reachable(b, start, doors_open=False, limit=800000):
    """Feet positions a player can reach from `start`: 4-way walking, one-block step-ups, drops
    of up to three, ladder climbing, sneaking under top slabs. Closed airbending doors are walls
    unless doors_open (the airbender's route). Cells missing from `b` are open air."""
    from collections import deque

    def name_at(p):
        v = b.get(p)
        return v[0] if v else None

    def standable(p):
        x, y, z = p
        if not (_through(b.get(p), doors_open) and _through(b.get((x, y + 1, z)), doors_open, head=True)):
            return False
        return _supports(b.get((x, y - 1, z)), doors_open) or name_at(p) == 'minecraft:ladder'

    seen = {tuple(start)}
    queue = deque([tuple(start)])
    while queue and len(seen) < limit:
        x, y, z = queue.popleft()
        steps = [((x + dx, y + dy, z + dz), dy) for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))
                 for dy in (1, 0, -1, -2, -3)]
        if 'minecraft:ladder' in (name_at((x, y, z)), name_at((x, y + 1, z)), name_at((x, y - 1, z))):
            steps += [((x, y + 1, z), 0), ((x, y - 1, z), 0)]
        for p, dy in steps:
            if p in seen:
                continue
            if dy < 0 and any(not _through(b.get((p[0], y - k, p[2])), doors_open) for k in range(0, -dy)):
                continue
            if dy == 1 and not _through(b.get((x, y + 2, z)), doors_open, head=True):
                continue
            if standable(p):
                seen.add(p)
                queue.append(p)
    return seen


def assert_reachable(b, start, targets, doors_open=False, label=''):
    """Fail the generator (loudly, naming each place) if any target cannot be walked to."""
    seen = reachable(b, start, doors_open)
    missing = [name for name, pos in targets if tuple(pos) not in seen]
    if missing:
        raise AssertionError('%s: cannot walk from %s to %s (doors_open=%s, %d cells reached)'
                             % (label, start, missing, doors_open, len(seen)))
    print('  walk check %s: %d targets reachable (%d cells, doors_open=%s)'
          % (label, len(targets), len(seen), doors_open))


def write_preview(name, b, entities=None):
    """A render-only template under build/ (never shipped, never in the manifest)."""
    path = os.path.join(PREVIEW_DIR, name + '.nbt')
    lo = [min(p[i] for p in b) for i in range(3)]
    b = shift(b, -min(lo[0], 0), -min(lo[1], 0), -min(lo[2], 0))
    write_nbt(path, build_template(b, entities))
    print('preview', os.path.relpath(path, ROOT), '-', len(b), 'cells')
    return path
```

- [ ] **Step 4: Throwaway smoke structure**

Create `build_scripts/air/_smoke_air.py`:

```python
"""Throwaway: proves writer + renderers before real content. Deleted at the end of Task 1."""
import os
import sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from air_nbt import (PALE, BLUE_SPIRE, BLUE_BAND, cone, cylinder_shell, disc, helix,
                     write_preview, cut_near_half, put)


def main():
    b = {}
    disc(b, 10, 0, 10, 9.5, PALE)
    cylinder_shell(b, 10, 10, 1, 14, 9, PALE)
    for (x, y, z, _a) in helix(10, 10, 7, 2, 12, 10, 1.25):
        put(b, (x, y, z), 'minecraft:orange_terracotta')
    cone(b, 10, 10, 15, 8, 10, BLUE_SPIRE, band=BLUE_BAND, band_every=3,
         tip='minecraft:lightning_rod')
    write_preview('smoke_air', b)
    write_preview('smoke_air_cut', cut_near_half(b, 'z'))


if __name__ == '__main__':
    main()
```

- [ ] **Step 5: Run it; flat render**

```bash
cd C:/Users/alonl/avatar_wt/phase-4-air
python build_scripts/air/_smoke_air.py
python .claude/skills/rendering-minecraft-structures/render_structure.py build/air_preview/smoke_air.nbt
```

Expected: two `preview build/air_preview/...` lines, then a PNG path. The flat render is layout
only (skill rule).

- [ ] **Step 6: Textured export and headless stills of the cutaway**

```bash
python .claude/skills/rendering-minecraft-structures/textured/export_assets.py \
  build/air_preview/smoke_air.nbt build/air_preview/smoke_air_cut.nbt \
  --jar ~/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar \
  --mod src/main/resources/assets/avatarbending --mod-namespace avatarbending
cat > build/air_preview/shots_smoke.json <<'EOF'
[["smoke_iso", 34, 30, 34, 10, 7, 10], ["smoke_in", 10, 20, 30, 10, 6, 10]]
EOF
python build_scripts/render_flythrough.py --nbt smoke_air_cut.nbt --stills build/air_preview/shots_smoke.json
```

Expected: `2 frames ... -> build/video/frames`. Open `build/video/frames/smoke_iso.png` and
`smoke_in.png` with the Read tool: the ring wall is cut in half, the orange helix points climb
the inside of the wall, and the blue banded cone with a rod tip sits on top. If the images are
black, Chrome's software WebGL was refused — `render_flythrough.py` already passes
`--enable-unsafe-swiftshader`; re-run once before debugging.

- [ ] **Step 7: Remove the throwaway**

```bash
rm build_scripts/air/_smoke_air.py
rm -rf build/air_preview build/video
```

- [ ] **Step 8: Commit**

```bash
git add .claude/skills/rendering-minecraft-structures .claude/launch.json \
        build_scripts/render_flythrough.py build_scripts/air/air_nbt.py
git commit -m "chore(air-world): copy structure rendering skill, add air NBT authoring library

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---
### Task 2: The pure rules — ladder, trial state machine, gate sweep, brackets, anointing, doors, sand

Everything that decides an outcome is here, with no Minecraft types, so it is testable in
milliseconds and the shell classes stay thin.

**Files:**
- Create: `src/main/java/com/avatarbending/core/air/temple/TrialKind.java`
- Create: `src/main/java/com/avatarbending/core/air/temple/TrialParams.java`
- Create: `src/main/java/com/avatarbending/core/air/temple/TierLadder.java`
- Create: `src/main/java/com/avatarbending/core/air/temple/TrialAttempt.java`
- Create: `src/main/java/com/avatarbending/core/air/temple/GateSweep.java`
- Create: `src/main/java/com/avatarbending/core/air/temple/MasterBrackets.java`
- Create: `src/main/java/com/avatarbending/core/air/temple/AnointingRules.java`
- Create: `src/main/java/com/avatarbending/core/air/temple/DoorRules.java`
- Create: `src/main/java/com/avatarbending/core/air/temple/SandPaintingGrid.java`
- Test: `src/test/java/com/avatarbending/core/air/temple/TierLadderTest.java`
- Test: `src/test/java/com/avatarbending/core/air/temple/TrialAttemptTest.java`
- Test: `src/test/java/com/avatarbending/core/air/temple/GateSweepTest.java`
- Test: `src/test/java/com/avatarbending/core/air/temple/MasterBracketsTest.java`
- Test: `src/test/java/com/avatarbending/core/air/temple/TempleRulesTest.java`

**Interfaces:**
- Consumes: `com.avatarbending.core.MasteryTier` (pure, exists)
- Produces:
  - `enum TrialKind { GATES, POLE_FIELD, OBSTACLE_COURSE, AIRBALL, STRAW_BUNDLE, MEDITATION, BAGUA_CIRCLE, WIND_HALLWAY_GLIDE, RACETRACK }` with `boolean ordered()`, `boolean finishOnMat()`, `String serializedName()`
  - `record TrialParams(long limitTicks, int required, float speed)`; `static TrialParams of(TrialKind, int level)`
  - `TierLadder.LEVELS=4, TOTAL=36, ADEPT_THRESHOLD=6, INVENTION_THRESHOLD=30`; `int index(TrialKind,int)`; `TrialKind kindOf(int)`; `int levelOf(int)`; `int nextLevel(TrialKind, IntPredicate cleared)`; `MasteryTier rankAfter(int clearedCount, MasteryTier current)`
  - `TrialAttempt(TrialKind, int level, long startTick)`; `enum Outcome {RUNNING, PASSED, FAILED_CONTACT, FAILED_TIMEOUT, FAILED_ORDER, FAILED_STRAYED, FAILED_MOVED, FAILED_IGNITED, ABANDONED}`; methods `tick(long)`, `contact()`, `checkpoint(int)`, `finish(long)`, `point()`, `ignited()`, `moved()`, `circle(double radius, double angle)`, `abandon()`, accessors `kind() level() params() startTick() progress() outcome() isRunning()`
  - `GateSweep.HALF_WIDTH=1.25, HALF_THICKNESS=0.0625, BOARD_HEIGHT=3.0`; `boolean hits(hx,hz,angle,px,pz,radius)`; `double phaseFor(int x,int z)`; `int directionFor(int x,int z)`
  - `MasterBrackets.ORDER` (6 ids), `YANGCHEN`, `BRACKET_SIZE=6`; `List<String> earned(int cleared, boolean anointed)`; `int nextThreshold(int cleared)`; `boolean inventionEligible(int cleared)`
  - `AnointingRules.Refusal`; `Refusal check(boolean airbender, boolean barred, boolean anointed, int cleared, boolean inventor, boolean wearingRobe, int litIncense, int banners, int chimes)`; `boolean ready(int cleared, boolean inventor)`
  - `DoorRules.Refusal`; `Refusal bend(boolean masterOnly, boolean airbender, MasteryTier tier, boolean barred)`; `Refusal mechanism(boolean masterOnly, boolean barred)`; `float charge(float current, float power)`; `float decay(float current)`; `boolean bellowsComplete(Map<Long,Long> pumps, long now)`; constants `OPEN_AT, OPEN_TICKS, BELLOWS_NEEDED, BELLOWS_WINDOW`
  - `SandPaintingGrid.SIZE=16, FADE_TICKS=24000`; `boolean paint(int u,int v,int dyeId,long now)`; `int colorAt(int u,int v)`; `boolean fade(long now)`; `boolean blowAway()`; `int paintedCells()`; `byte[] colors()`; `long[] paintedAt()`; `void load(byte[],long[])`

- [ ] **Step 1: Write the failing tests**

`src/test/java/com/avatarbending/core/air/temple/TierLadderTest.java`:

```java
package com.avatarbending.core.air.temple;

import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class TierLadderTest {
    @Test
    void nineKindsTimesFourLevelsIsThirtySix() {
        assertEquals(9, TrialKind.values().length, "ruling R-TIERS: 9 kinds");
        assertEquals(36, TierLadder.TOTAL);
        Set<Integer> seen = new HashSet<>();
        for (TrialKind k : TrialKind.values())
            for (int l = 0; l < TierLadder.LEVELS; l++) seen.add(TierLadder.index(k, l));
        assertEquals(36, seen.size(), "every (kind, level) must map to a distinct tier");
        assertEquals(0, TierLadder.index(TrialKind.GATES, 0));
        assertEquals(35, TierLadder.index(TrialKind.RACETRACK, 3));
    }

    @Test
    void indexRoundTrips() {
        for (int i = 0; i < 36; i++) {
            assertEquals(i, TierLadder.index(TierLadder.kindOf(i), TierLadder.levelOf(i)));
        }
    }

    @Test
    void levelsMustBeClearedInOrder() {
        Set<Integer> cleared = new HashSet<>();
        assertEquals(0, TierLadder.nextLevel(TrialKind.AIRBALL, cleared::contains));
        cleared.add(TierLadder.index(TrialKind.AIRBALL, 0));
        assertEquals(1, TierLadder.nextLevel(TrialKind.AIRBALL, cleared::contains));
        cleared.add(TierLadder.index(TrialKind.AIRBALL, 2)); // a gap does not skip level 1
        assertEquals(1, TierLadder.nextLevel(TrialKind.AIRBALL, cleared::contains));
        cleared.add(TierLadder.index(TrialKind.AIRBALL, 1));
        cleared.add(TierLadder.index(TrialKind.AIRBALL, 3));
        assertEquals(-1, TierLadder.nextLevel(TrialKind.AIRBALL, cleared::contains));
    }

    @Test
    void sixTiersMakeAnAdeptAndNothingMakesAMaster() {
        assertEquals(MasteryTier.NOVICE, TierLadder.rankAfter(5, MasteryTier.NOVICE));
        assertEquals(MasteryTier.ADEPT, TierLadder.rankAfter(6, MasteryTier.NOVICE));
        assertEquals(MasteryTier.ADEPT, TierLadder.rankAfter(36, MasteryTier.ADEPT),
                "the ladder never grants MASTER -- only the anointing does");
        assertEquals(MasteryTier.MASTER, TierLadder.rankAfter(0, MasteryTier.MASTER),
                "rank never goes down");
    }

    @Test
    void paramsExistForEveryTierAndEscalate() {
        for (TrialKind k : TrialKind.values()) {
            for (int l = 0; l < 4; l++) {
                TrialParams p = TrialParams.of(k, l);
                assertTrue(p.limitTicks() > 0, k + " level " + l);
            }
        }
        assertTrue(TrialParams.of(TrialKind.GATES, 3).speed() > TrialParams.of(TrialKind.GATES, 0).speed(),
                "gates at increasing speeds (spec 4 stage 2)");
        assertTrue(TrialParams.of(TrialKind.OBSTACLE_COURSE, 3).limitTicks()
                < TrialParams.of(TrialKind.OBSTACLE_COURSE, 0).limitTicks());
        assertTrue(TrialParams.of(TrialKind.MEDITATION, 3).required()
                > TrialParams.of(TrialKind.MEDITATION, 0).required());
        assertThrows(IllegalArgumentException.class, () -> TrialParams.of(TrialKind.GATES, 4));
    }
}
```

`src/test/java/com/avatarbending/core/air/temple/TrialAttemptTest.java`:

```java
package com.avatarbending.core.air.temple;

import org.junit.jupiter.api.Test;

import static com.avatarbending.core.air.temple.TrialAttempt.Outcome.*;
import static org.junit.jupiter.api.Assertions.*;

class TrialAttemptTest {
    @Test
    void anyContactEndsTheGateRun() {
        TrialAttempt a = new TrialAttempt(TrialKind.GATES, 0, 100);
        assertEquals(FAILED_CONTACT, a.contact());
        assertEquals(FAILED_CONTACT, a.finish(150), "a failed run cannot be finished afterwards");
    }

    @Test
    void finishingInTimePasses() {
        TrialAttempt a = new TrialAttempt(TrialKind.GATES, 0, 100);
        assertEquals(RUNNING, a.tick(500));
        assertEquals(PASSED, a.finish(600));
    }

    @Test
    void finishingLateTimesOut() {
        TrialAttempt a = new TrialAttempt(TrialKind.GATES, 0, 0);
        long limit = TrialParams.of(TrialKind.GATES, 0).limitTicks();
        assertEquals(FAILED_TIMEOUT, a.finish(limit + 1));
        TrialAttempt b = new TrialAttempt(TrialKind.OBSTACLE_COURSE, 0, 0);
        assertEquals(FAILED_TIMEOUT, b.tick(TrialParams.of(TrialKind.OBSTACLE_COURSE, 0).limitTicks() + 1));
    }

    @Test
    void poleFieldCountsDistinctCapsInAnyOrder() {
        TrialAttempt a = new TrialAttempt(TrialKind.POLE_FIELD, 0, 0); // needs 6
        for (int i : new int[]{5, 2, 2, 9, 0}) a.checkpoint(i);
        assertEquals(4, a.progress(), "stepping the same cap twice counts once");
        a.checkpoint(11);
        assertEquals(PASSED, a.checkpoint(3));
    }

    @Test
    void glideRingsMustBeInOrder() {
        TrialAttempt a = new TrialAttempt(TrialKind.WIND_HALLWAY_GLIDE, 0, 0); // needs 4
        a.checkpoint(0);
        assertEquals(RUNNING, a.checkpoint(0), "still inside the ring just counted");
        a.checkpoint(1);
        assertEquals(FAILED_ORDER, a.checkpoint(3));
    }

    @Test
    void racetrackNeedsItsCheckpointsBeforeTheFinishMatCounts() {
        TrialAttempt a = new TrialAttempt(TrialKind.RACETRACK, 0, 0); // needs 3
        assertEquals(RUNNING, a.finish(10), "a shortcut to the mat is not a lap");
        a.checkpoint(0); a.checkpoint(1); a.checkpoint(2);
        assertEquals(PASSED, a.finish(20));
    }

    @Test
    void airballScoresUntilRequired() {
        TrialAttempt a = new TrialAttempt(TrialKind.AIRBALL, 1, 0); // needs 2
        assertEquals(RUNNING, a.point());
        assertEquals(PASSED, a.point());
    }

    @Test
    void strawIgnitionFailsExtinguishingPasses() {
        TrialAttempt good = new TrialAttempt(TrialKind.STRAW_BUNDLE, 0, 0);
        assertEquals(PASSED, good.point());
        TrialAttempt bad = new TrialAttempt(TrialKind.STRAW_BUNDLE, 0, 0);
        assertEquals(FAILED_IGNITED, bad.ignited());
    }

    @Test
    void meditationPassesOnlyAfterItsDurationAndMovingFails() {
        long need = TrialParams.of(TrialKind.MEDITATION, 0).required();
        TrialAttempt a = new TrialAttempt(TrialKind.MEDITATION, 0, 1000);
        assertEquals(RUNNING, a.tick(1000 + need - 1));
        assertEquals(PASSED, a.tick(1000 + need));
        TrialAttempt b = new TrialAttempt(TrialKind.MEDITATION, 0, 0);
        assertEquals(FAILED_MOVED, b.moved());
    }

    @Test
    void baguaCountsNetLapsAndStrayingFails() {
        TrialAttempt a = new TrialAttempt(TrialKind.BAGUA_CIRCLE, 0, 0); // needs 3 laps
        double step = Math.PI / 8;
        TrialAttempt.Outcome o = RUNNING;
        for (int i = 0; i <= 16 * 3 && o == RUNNING; i++) o = a.circle(4.0, i * step);
        assertEquals(PASSED, o, "three full laps at radius 4 pass level 1");
        TrialAttempt b = new TrialAttempt(TrialKind.BAGUA_CIRCLE, 0, 0);
        b.circle(4.0, 0);
        assertEquals(FAILED_STRAYED, b.circle(8.0, 0.1), "leaving the ring fails");
        TrialAttempt c = new TrialAttempt(TrialKind.BAGUA_CIRCLE, 0, 0);
        for (int i = 0; i < 200; i++) c.circle(4.0, (i % 2 == 0) ? 0.0 : 0.3);
        assertEquals(RUNNING, c.outcome(), "shuffling back and forth is not circle walking");
        assertEquals(0, c.progress());
    }

    @Test
    void wrongKindEventsAreIgnored() {
        TrialAttempt a = new TrialAttempt(TrialKind.GATES, 0, 0);
        assertEquals(RUNNING, a.point());
        assertEquals(RUNNING, a.moved());
        assertEquals(RUNNING, a.circle(9, 0));
        assertEquals(RUNNING, a.ignited());
    }
}
```

`src/test/java/com/avatarbending/core/air/temple/GateSweepTest.java`:

```java
package com.avatarbending.core.air.temple;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GateSweepTest {
    private static final double PLAYER = 0.3;

    @Test
    void boardPointingAtThePlayerHitsThem() {
        assertTrue(GateSweep.hits(0, 0, 0.0, 1.5, 0, PLAYER),
                "board along +x reaches 1.25; a player centred 1.5 away has an edge at 1.2");
    }

    @Test
    void boardTurnedAwayMissesTheSamePlayer() {
        assertFalse(GateSweep.hits(0, 0, Math.PI / 2, 1.5, 0, PLAYER));
    }

    @Test
    void standingOnTheHubAlwaysHits() {
        for (int i = 0; i < 16; i++) assertTrue(GateSweep.hits(0, 0, i * Math.PI / 8, 0.2, 0.1, PLAYER));
    }

    @Test
    void theDiagonalPocketBetweenFourHubsIsSafeAtEveryAngle() {
        for (int i = 0; i < 64; i++) {
            double a = i * Math.PI / 32;
            assertFalse(GateSweep.hits(0, 0, a, 1.5, 1.5, PLAYER), "pocket must be safe at angle " + a);
        }
    }

    @Test
    void neighboursCounterRotate() {
        assertEquals(-GateSweep.directionFor(0, 0), GateSweep.directionFor(3, 0));
        assertEquals(-GateSweep.directionFor(0, 0), GateSweep.directionFor(0, 3));
        assertEquals(GateSweep.directionFor(0, 0), GateSweep.directionFor(3, 3));
    }
}
```

`src/test/java/com/avatarbending/core/air/temple/MasterBracketsTest.java`:

```java
package com.avatarbending.core.air.temple;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MasterBracketsTest {
    @Test
    void oneTechniquePerSixTiers() {
        assertTrue(MasterBrackets.earned(5, false).isEmpty());
        assertEquals(java.util.List.of("avatarbending:air_scooter"), MasterBrackets.earned(6, false));
        assertEquals(5, MasterBrackets.earned(35, false).size());
        assertEquals(6, MasterBrackets.earned(36, false).size());
        assertFalse(MasterBrackets.earned(36, false).contains(MasterBrackets.YANGCHEN),
                "Yangchen's technique is for the anointed only");
    }

    @Test
    void theAnointedHaveEverything() {
        var all = MasterBrackets.earned(30, true);
        assertTrue(all.containsAll(MasterBrackets.ORDER));
        assertTrue(all.contains(MasterBrackets.YANGCHEN));
    }

    @Test
    void airScooterComesFirstBecauseItIsTheInventionKey() {
        assertEquals("avatarbending:air_scooter", MasterBrackets.ORDER.get(0));
    }

    @Test
    void inventionPathOpensAtThirty() {
        assertFalse(MasterBrackets.inventionEligible(29));
        assertTrue(MasterBrackets.inventionEligible(30));
        assertEquals(12, MasterBrackets.nextThreshold(7));
        assertEquals(-1, MasterBrackets.nextThreshold(36));
    }
}
```

`src/test/java/com/avatarbending/core/air/temple/TempleRulesTest.java`:

```java
package com.avatarbending.core.air.temple;

import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TempleRulesTest {
    // ---- anointing ------------------------------------------------------------------------
    @Test
    void anointingNeedsThirtySixOrTheInvention() {
        assertEquals(AnointingRules.Refusal.NOT_READY,
                AnointingRules.check(true, false, false, 35, false, true, 2, 2, 1));
        assertEquals(AnointingRules.Refusal.NONE,
                AnointingRules.check(true, false, false, 36, false, true, 2, 2, 1));
        assertEquals(AnointingRules.Refusal.NONE,
                AnointingRules.check(true, false, false, 30, true, true, 2, 2, 1));
    }

    @Test
    void barredAndRobelessAndBareHallsAreRefused() {
        assertEquals(AnointingRules.Refusal.BARRED,
                AnointingRules.check(true, true, false, 36, false, true, 2, 2, 1));
        assertEquals(AnointingRules.Refusal.NO_ROBE,
                AnointingRules.check(true, false, false, 36, false, false, 2, 2, 1));
        assertEquals(AnointingRules.Refusal.NO_INCENSE,
                AnointingRules.check(true, false, false, 36, false, true, 0, 2, 1));
        assertEquals(AnointingRules.Refusal.NO_BANNER,
                AnointingRules.check(true, false, false, 36, false, true, 1, 0, 1));
        assertEquals(AnointingRules.Refusal.NO_CHIMES,
                AnointingRules.check(true, false, false, 36, false, true, 1, 1, 0));
        assertEquals(AnointingRules.Refusal.ALREADY_ANOINTED,
                AnointingRules.check(true, false, true, 36, false, true, 2, 2, 1));
        assertEquals(AnointingRules.Refusal.NOT_AIRBENDER,
                AnointingRules.check(false, false, false, 36, false, true, 2, 2, 1));
    }

    // ---- doors ----------------------------------------------------------------------------
    @Test
    void doorTiers() {
        assertEquals(DoorRules.Refusal.NONE, DoorRules.bend(false, true, MasteryTier.NOVICE, false));
        assertEquals(DoorRules.Refusal.NOT_AIRBENDER, DoorRules.bend(false, false, MasteryTier.MASTER, false));
        assertEquals(DoorRules.Refusal.NOT_MASTER, DoorRules.bend(true, true, MasteryTier.ADEPT, false));
        assertEquals(DoorRules.Refusal.NONE, DoorRules.bend(true, true, MasteryTier.MASTER, false));
        assertEquals(DoorRules.Refusal.BARRED, DoorRules.bend(true, true, MasteryTier.MASTER, true),
                "barred: sanctuary doors stay shut (spec 8)");
        assertEquals(DoorRules.Refusal.BARRED, DoorRules.mechanism(true, true));
        assertEquals(DoorRules.Refusal.NONE, DoorRules.mechanism(true, false));
    }

    @Test
    void sustainedBlastChargesThenDecays() {
        float c = 0f;
        c = DoorRules.charge(c, 1f);
        c = DoorRules.charge(c, 1f);
        assertTrue(c < DoorRules.OPEN_AT, "two full pushes are not enough");
        c = DoorRules.charge(c, 1f);
        assertTrue(c >= DoorRules.OPEN_AT, "three are");
        assertTrue(DoorRules.decay(0.5f) < 0.5f);
        assertEquals(0f, DoorRules.charge(0f, Float.NaN), "NaN power must not charge");
    }

    @Test
    void bellowsNeedFourDistinctPumpsInsideTheWindow() {
        Map<Long, Long> pumps = new HashMap<>();
        pumps.put(1L, 100L); pumps.put(2L, 120L); pumps.put(3L, 150L);
        assertFalse(DoorRules.bellowsComplete(pumps, 160));
        pumps.put(4L, 20L); // too old
        assertFalse(DoorRules.bellowsComplete(pumps, 160));
        pumps.put(4L, 159L);
        assertTrue(DoorRules.bellowsComplete(pumps, 160));
    }

    // ---- sand painting --------------------------------------------------------------------
    @Test
    void sandPaintingIsImpermanent() {
        SandPaintingGrid g = new SandPaintingGrid();
        assertTrue(g.paint(3, 3, 4, 0L));
        assertEquals(4, g.colorAt(3, 3));
        assertEquals(4, g.colorAt(4, 4), "2x2 brush");
        assertFalse(g.fade(SandPaintingGrid.FADE_TICKS - 1));
        assertTrue(g.fade(SandPaintingGrid.FADE_TICKS + 1), "a day later it has faded");
        assertEquals(0, g.paintedCells());
        g.paint(0, 0, 1, 0L);
        assertTrue(g.blowAway());
        assertEquals(-1, g.colorAt(0, 0));
        assertFalse(g.paint(99, 99, 1, 0L), "out-of-range brush is ignored");
        assertFalse(g.paint(1, 1, 16, 0L), "dye ids are 0..15");
    }
}
```

- [ ] **Step 2: Run them to make sure they fail**

Run: `HEAVY test --tests "com.avatarbending.core.air.temple.*" --console=plain`
Expected: FAIL — compilation errors, `cannot find symbol TrialKind` (and the rest).

- [ ] **Step 3: Implement `TrialKind`**

```java
package com.avatarbending.core.air.temple;

import java.util.Locale;

/**
 * The nine trial kinds of the thirty-six-tier ladder (ruling R-TIERS: 9 kinds x 4 levels; the
 * spec's own "8-10 distinct kinds with escalating parameters" note, section 10). Pure.
 * Order matters: it is the tier index order and is persisted through AirState's tier set.
 */
public enum TrialKind {
    /** "Be like the leaf" -- the airbending gates (spec 4 stage 1). Also the awakening trial. */
    GATES(false, true),
    /** Bamboo pole field, the "heaven-to-earth connection" (spec 4). Unordered caps (R-POLE). */
    POLE_FIELD(false, false),
    /** Obstacle course: sand bags, rope, balancing posts, rock wall (spec 4). */
    OBSTACLE_COURSE(false, true),
    /** Airball scores (spec 4 stage 2, spec 8). */
    AIRBALL(false, false),
    /** The straw-bundle exercise (spec 4): extinguish without igniting the straw. */
    STRAW_BUNDLE(false, false),
    /** Meditation durations (spec 4 stage 2). */
    MEDITATION(false, false),
    /** Bagua Circle courtyard circle-walking (spec 4, Northern Air Temple). */
    BAGUA_CIRCLE(false, false),
    /** A glider run down a wind hallway, the temple's movement spine (spec 5). */
    WIND_HALLWAY_GLIDE(true, false),
    /** The Western temple's racetrack (spec 5 Hanging Temple list; ruling R-TIER9). */
    RACETRACK(true, true);

    private final boolean ordered;
    private final boolean finishOnMat;

    TrialKind(boolean ordered, boolean finishOnMat) {
        this.ordered = ordered;
        this.finishOnMat = finishOnMat;
    }

    /** Checkpoints must be passed in index order. */
    public boolean ordered() { return ordered; }

    /** The attempt ends on a finish mat rather than on its last checkpoint/point. */
    public boolean finishOnMat() { return finishOnMat; }

    public String serializedName() { return name().toLowerCase(Locale.ROOT); }
}
```

- [ ] **Step 4: Implement `TrialParams`**

```java
package com.avatarbending.core.air.temple;

/**
 * Per-(kind, level) numbers. Deviation (labelled, master spec 4): canon names the trial kinds
 * and says they escalate ("gates at increasing speeds, pole-field timings, airball scores,
 * obstacle-course times ... meditation durations") but gives no numbers; these are the mod's.
 *
 * limitTicks: time allowed. required: checkpoints / goals / fires / laps, or for MEDITATION the
 * stillness ticks needed. speed: gate panel angular speed in radians per tick (GATES only).
 */
public record TrialParams(long limitTicks, int required, float speed) {
    // rows follow TrialKind's declaration order
    private static final long[][] LIMIT = {
            {600, 500, 420, 360},        // GATES
            {900, 800, 700, 600},        // POLE_FIELD
            {1400, 1150, 950, 800},      // OBSTACLE_COURSE
            {2400, 2400, 2000, 1600},    // AIRBALL
            {1200, 1600, 2000, 2400},    // STRAW_BUNDLE
            {1220, 2420, 3620, 6020},    // MEDITATION (1, 2, 3, 5 minutes + grace)
            {1200, 1500, 1800, 2100},    // BAGUA_CIRCLE
            {600, 560, 520, 480},        // WIND_HALLWAY_GLIDE
            {900, 780, 680, 600},        // RACETRACK
    };
    private static final int[][] REQUIRED = {
            {0, 0, 0, 0},
            {6, 9, 12, 16},
            {0, 0, 0, 0},
            {1, 2, 3, 5},
            {1, 2, 3, 4},
            {1200, 2400, 3600, 6000},
            {3, 5, 8, 12},
            {4, 6, 8, 10},
            {3, 3, 3, 3},
    };
    private static final float[] GATE_SPEED = {0.08f, 0.11f, 0.15f, 0.20f};

    public static TrialParams of(TrialKind kind, int level) {
        if (kind == null || level < 0 || level >= TierLadder.LEVELS) {
            throw new IllegalArgumentException("no tier for " + kind + " level " + level);
        }
        int row = kind.ordinal();
        float speed = kind == TrialKind.GATES ? GATE_SPEED[level] : 0f;
        return new TrialParams(LIMIT[row][level], REQUIRED[row][level], speed);
    }
}
```

- [ ] **Step 5: Implement `TierLadder`**

```java
package com.avatarbending.core.air.temple;

import com.avatarbending.core.MasteryTier;

import java.util.function.IntPredicate;

/**
 * The thirty-six tiers (spec 4 stage 2; canon: "passes thirty-six tiers"). Tier index =
 * kind.ordinal() * 4 + level. Levels of one kind are cleared in order. Pure.
 */
public final class TierLadder {
    public static final int LEVELS = 4;
    public static final int TOTAL = 36;
    /** Ruling R-ADEPT. */
    public static final int ADEPT_THRESHOLD = 6;
    /** Ruling R-TIERS: the invention path opens at 30 cleared tiers. */
    public static final int INVENTION_THRESHOLD = 30;

    static {
        if (TrialKind.values().length * LEVELS != TOTAL) {
            throw new IllegalStateException("R-TIERS: kinds x levels must equal 36");
        }
    }

    private TierLadder() {}

    public static int index(TrialKind kind, int level) {
        if (level < 0 || level >= LEVELS) throw new IllegalArgumentException("level " + level);
        return kind.ordinal() * LEVELS + level;
    }

    public static TrialKind kindOf(int index) { return TrialKind.values()[index / LEVELS]; }

    public static int levelOf(int index) { return index % LEVELS; }

    /** The lowest level of {@code kind} not yet cleared, or -1 when all four are. */
    public static int nextLevel(TrialKind kind, IntPredicate isCleared) {
        for (int level = 0; level < LEVELS; level++) {
            if (!isCleared.test(index(kind, level))) return level;
        }
        return -1;
    }

    /** Never lowers a rank and never grants MASTER (only the anointing does). */
    public static MasteryTier rankAfter(int clearedCount, MasteryTier current) {
        if (current == MasteryTier.NOVICE && clearedCount >= ADEPT_THRESHOLD) return MasteryTier.ADEPT;
        return current;
    }
}
```

- [ ] **Step 6: Implement `TrialAttempt`**

```java
package com.avatarbending.core.air.temple;

/**
 * One player's attempt at one tier. Every event method is idempotent once the attempt has an
 * outcome, and events of the wrong kind are ignored, so the Minecraft shell can forward
 * everything without pre-filtering. Pure.
 */
public final class TrialAttempt {
    public enum Outcome {
        RUNNING, PASSED, FAILED_CONTACT, FAILED_TIMEOUT, FAILED_ORDER, FAILED_STRAYED,
        FAILED_MOVED, FAILED_IGNITED, ABANDONED;

        public boolean terminal() { return this != RUNNING; }
    }

    /** Bagua Circle band, in blocks from the centre stone (the walked ring is 3..5). */
    public static final double BAGUA_INNER = 2.0;
    public static final double BAGUA_OUTER = 6.0;
    private static final double TWO_PI = Math.PI * 2.0;

    private final TrialKind kind;
    private final int level;
    private final TrialParams params;
    private final long startTick;
    private int progress;
    private long checkpointMask;
    private double baguaAccum;
    private double lastAngle = Double.NaN;
    private Outcome outcome = Outcome.RUNNING;

    public TrialAttempt(TrialKind kind, int level, long startTick) {
        this.kind = kind;
        this.level = level;
        this.params = TrialParams.of(kind, level);
        this.startTick = startTick;
    }

    public Outcome tick(long now) {
        if (!isRunning()) return outcome;
        long elapsed = now - startTick;
        if (kind == TrialKind.MEDITATION && elapsed >= params.required()) return end(Outcome.PASSED);
        if (elapsed > params.limitTicks()) return end(Outcome.FAILED_TIMEOUT);
        return outcome;
    }

    /** A panel, sand bag or the pole-field floor touched the player: the attempt is over. */
    public Outcome contact() {
        return isRunning() ? end(Outcome.FAILED_CONTACT) : outcome;
    }

    public Outcome checkpoint(int index) {
        if (!isRunning() || index < 0 || index >= 64) return outcome;
        if (kind != TrialKind.POLE_FIELD && kind != TrialKind.WIND_HALLWAY_GLIDE
                && kind != TrialKind.RACETRACK) return outcome;
        if (kind.ordered()) {
            if (index == progress - 1) return outcome;           // still inside the last ring
            if (index != progress) return end(Outcome.FAILED_ORDER);
            progress++;
        } else {
            long bit = 1L << index;
            if ((checkpointMask & bit) != 0) return outcome;     // same cap again
            checkpointMask |= bit;
            progress++;
        }
        if (!kind.finishOnMat() && progress >= params.required()) return end(Outcome.PASSED);
        return outcome;
    }

    public Outcome finish(long now) {
        if (!isRunning() || !kind.finishOnMat()) return outcome;
        if (now - startTick > params.limitTicks()) return end(Outcome.FAILED_TIMEOUT);
        if (progress < params.required()) return outcome;        // mat reached by a shortcut
        return end(Outcome.PASSED);
    }

    /** An airball goal, or a straw fire put out. */
    public Outcome point() {
        if (!isRunning() || (kind != TrialKind.AIRBALL && kind != TrialKind.STRAW_BUNDLE)) return outcome;
        progress++;
        return progress >= params.required() ? end(Outcome.PASSED) : outcome;
    }

    /** A straight gust pushed the fire into the straw (spec 4: "fail"). */
    public Outcome ignited() {
        return isRunning() && kind == TrialKind.STRAW_BUNDLE ? end(Outcome.FAILED_IGNITED) : outcome;
    }

    public Outcome moved() {
        return isRunning() && kind == TrialKind.MEDITATION ? end(Outcome.FAILED_MOVED) : outcome;
    }

    /** Polar position around the Bagua centre stone; laps are net angle / 2pi. */
    public Outcome circle(double radius, double angle) {
        if (!isRunning() || kind != TrialKind.BAGUA_CIRCLE) return outcome;
        if (!(radius >= BAGUA_INNER && radius <= BAGUA_OUTER)) return end(Outcome.FAILED_STRAYED);
        if (!Double.isNaN(lastAngle)) {
            double d = angle - lastAngle;
            while (d > Math.PI) d -= TWO_PI;
            while (d < -Math.PI) d += TWO_PI;
            baguaAccum += d;
        }
        lastAngle = angle;
        progress = (int) Math.floor(Math.abs(baguaAccum) / TWO_PI);
        return progress >= params.required() ? end(Outcome.PASSED) : outcome;
    }

    public Outcome abandon() { return isRunning() ? end(Outcome.ABANDONED) : outcome; }

    public TrialKind kind() { return kind; }
    public int level() { return level; }
    public TrialParams params() { return params; }
    public long startTick() { return startTick; }
    public int progress() { return progress; }
    public Outcome outcome() { return outcome; }
    public boolean isRunning() { return outcome == Outcome.RUNNING; }

    private Outcome end(Outcome o) {
        outcome = o;
        return o;
    }
}
```

- [ ] **Step 7: Implement `GateSweep`**

```java
package com.avatarbending.core.air.temple;

/**
 * Contact geometry for one spinning gate panel (spec 4 stage 1; ruling R-GATEGEOM): a flat board
 * of half-width HALF_WIDTH turning about its hub's vertical axis. A player is a vertical cylinder;
 * contact is the distance from the player's axis to the board segment. Pure.
 *
 * Hubs sit 3 blocks apart, so the board tips (1.25) leave a pocket at every diagonal centre
 * (distance 2.12) that is never swept, and the gap between two hubs is only open while both
 * boards are turned away -- which is the timing the trial tests.
 */
public final class GateSweep {
    public static final double HALF_WIDTH = 1.25;
    public static final double HALF_THICKNESS = 0.0625;
    public static final double BOARD_HEIGHT = 3.0;

    private GateSweep() {}

    public static boolean hits(double hx, double hz, double angle, double px, double pz, double radius) {
        double ux = Math.cos(angle), uz = Math.sin(angle);
        double dx = px - hx, dz = pz - hz;
        double t = Math.max(-HALF_WIDTH, Math.min(HALF_WIDTH, dx * ux + dz * uz));
        double nx = px - (hx + ux * t), nz = pz - (hz + uz * t);
        return Math.sqrt(nx * nx + nz * nz) < radius + HALF_THICKNESS;
    }

    /** Starting angle, one of eight, fixed by position so a course never starts aligned. */
    public static double phaseFor(int x, int z) {
        return Math.floorMod(x * 31 + z * 17, 8) * Math.PI / 4.0;
    }

    /** Neighbouring panels counter-rotate, as in the show. */
    public static int directionFor(int x, int z) {
        return Math.floorMod(Math.floorDiv(x, 3) + Math.floorDiv(z, 3), 2) == 0 ? 1 : -1;
    }
}
```

- [ ] **Step 8: Implement `MasterBrackets`**

```java
package com.avatarbending.core.air.temple;

import java.util.ArrayList;
import java.util.List;

/**
 * Spec 2 tier note: "the master NPC teaches Master abilities one at a time as the player clears
 * brackets of the thirty-six tiers". Ruling R-TIERS: one per 6 tiers. The air scooter comes first
 * because canon makes it the invention-path key (spec 4 stage 2). Ruling R-BRACKET-TIER covers
 * castability. Ruling R-SUFFOCATE: Yangchen's technique is taught only to the anointed. Pure.
 */
public final class MasterBrackets {
    public static final int BRACKET_SIZE = 6;
    public static final List<String> ORDER = List.of(
            "avatarbending:air_scooter",
            "avatarbending:air_spout",
            "avatarbending:tornado",
            "avatarbending:air_blades",
            "avatarbending:concussive_wake",
            "avatarbending:spiritual_projection");
    public static final String YANGCHEN = "avatarbending:yangchen_suffocation";

    private MasterBrackets() {}

    public static List<String> earned(int cleared, boolean anointed) {
        List<String> out = new ArrayList<>();
        int brackets = anointed ? ORDER.size() : Math.min(ORDER.size(), Math.max(0, cleared) / BRACKET_SIZE);
        for (int i = 0; i < brackets; i++) out.add(ORDER.get(i));
        if (anointed) out.add(YANGCHEN);
        return out;
    }

    /** The tier count at which the next technique is taught, or -1 when all six are earned. */
    public static int nextThreshold(int cleared) {
        int next = (Math.max(0, cleared) / BRACKET_SIZE + 1) * BRACKET_SIZE;
        return next > BRACKET_SIZE * ORDER.size() ? -1 : next;
    }

    public static boolean inventionEligible(int cleared) {
        return cleared >= TierLadder.INVENTION_THRESHOLD;
    }
}
```

- [ ] **Step 9: Implement `AnointingRules`**

```java
package com.avatarbending.core.air.temple;

/**
 * Spec 4 stage 3: the anointing. Checked in canon order -- only an airbender, never a barred one
 * (spec 8 exile), not twice, only a master by tiers or invention, wearing the yellow hooded robe,
 * in a hall with burning incense, Air Nomad banners and wind chimes for the smoke to ring. Pure.
 */
public final class AnointingRules {
    public enum Refusal { NONE, NOT_AIRBENDER, BARRED, ALREADY_ANOINTED, NOT_READY, NO_ROBE, NO_INCENSE, NO_BANNER, NO_CHIMES }

    private AnointingRules() {}

    public static boolean ready(int cleared, boolean inventor) {
        return cleared >= TierLadder.TOTAL || (inventor && cleared >= TierLadder.INVENTION_THRESHOLD);
    }

    public static Refusal check(boolean airbender, boolean barred, boolean anointed, int cleared,
                                boolean inventor, boolean wearingRobe, int litIncense, int banners, int chimes) {
        if (!airbender) return Refusal.NOT_AIRBENDER;
        if (barred) return Refusal.BARRED;
        if (anointed) return Refusal.ALREADY_ANOINTED;
        if (!ready(cleared, inventor)) return Refusal.NOT_READY;
        if (!wearingRobe) return Refusal.NO_ROBE;
        if (litIncense <= 0) return Refusal.NO_INCENSE;
        if (banners <= 0) return Refusal.NO_BANNER;
        if (chimes <= 0) return Refusal.NO_CHIMES;
        return Refusal.NONE;
    }
}
```

- [ ] **Step 10: Implement `DoorRules`**

```java
package com.avatarbending.core.air.temple;

import com.avatarbending.core.MasteryTier;

import java.util.Map;

/**
 * Spec 5 "Airbending-only doors as a real mechanic": a ring of horn-like pipes driven by a
 * sustained Air Blast; ANY_AIRBENDER and MASTER_ONLY tiers gated on masteryTier; the canon
 * mechanist's alternative is forced air by mechanism (four bellows). Spec 8: barred players find
 * sanctuary doors shut, by either route. Pure.
 */
public final class DoorRules {
    public enum Refusal { NONE, NOT_AIRBENDER, NOT_MASTER, BARRED }

    public static final float OPEN_AT = 1.0f;
    public static final float PER_PUSH = 0.34f;
    public static final float DECAY_PER_TICK = 0.005f;
    public static final int OPEN_TICKS = 200;
    public static final int BELLOWS_NEEDED = 4;
    public static final long BELLOWS_WINDOW = 100L;

    private DoorRules() {}

    public static Refusal bend(boolean masterOnly, boolean airbender, MasteryTier tier, boolean barred) {
        if (!airbender) return Refusal.NOT_AIRBENDER;
        if (masterOnly && barred) return Refusal.BARRED;
        if (masterOnly && tier != MasteryTier.MASTER) return Refusal.NOT_MASTER;
        return Refusal.NONE;
    }

    public static Refusal mechanism(boolean masterOnly, boolean barred) {
        return masterOnly && barred ? Refusal.BARRED : Refusal.NONE;
    }

    public static float charge(float current, float power) {
        if (!Float.isFinite(power)) return current;
        float p = Math.max(0f, Math.min(1f, power));
        return Math.min(1.5f, current + p * PER_PUSH);
    }

    public static float decay(float current) {
        return Math.max(0f, current - DECAY_PER_TICK);
    }

    /** pumps: bellows position (packed long) -> game tick it was last pumped. */
    public static boolean bellowsComplete(Map<Long, Long> pumps, long now) {
        int fresh = 0;
        for (long t : pumps.values()) if (now - t <= BELLOWS_WINDOW) fresh++;
        return fresh >= BELLOWS_NEEDED;
    }
}
```

- [ ] **Step 11: Implement `SandPaintingGrid`**

```java
package com.avatarbending.core.air.temple;

import java.util.Arrays;

/**
 * Spec 5/7: impermanent sand painting. A 16x16 grid of dye ids (stored +1, 0 = bare stone),
 * painted with a 2x2 brush, fading a day after each grain was laid, and blown away whole by air.
 * Pure.
 */
public final class SandPaintingGrid {
    public static final int SIZE = 16;
    public static final long FADE_TICKS = 24000L;

    private final byte[] colors = new byte[SIZE * SIZE];
    private final long[] paintedAt = new long[SIZE * SIZE];

    public boolean paint(int u, int v, int dyeId, long now) {
        if (u < 0 || v < 0 || u >= SIZE || v >= SIZE || dyeId < 0 || dyeId > 15) return false;
        boolean changed = false;
        for (int du = 0; du < 2; du++) {
            for (int dv = 0; dv < 2; dv++) {
                int cu = Math.min(SIZE - 1, u + du), cv = Math.min(SIZE - 1, v + dv);
                int i = cv * SIZE + cu;
                byte c = (byte) (dyeId + 1);
                if (colors[i] != c) changed = true;
                colors[i] = c;
                paintedAt[i] = now;
            }
        }
        return changed;
    }

    public int colorAt(int u, int v) {
        if (u < 0 || v < 0 || u >= SIZE || v >= SIZE) return -1;
        return colors[v * SIZE + u] - 1;
    }

    public boolean fade(long now) {
        boolean changed = false;
        for (int i = 0; i < colors.length; i++) {
            if (colors[i] != 0 && now - paintedAt[i] > FADE_TICKS) {
                colors[i] = 0;
                changed = true;
            }
        }
        return changed;
    }

    public boolean blowAway() {
        boolean any = paintedCells() > 0;
        Arrays.fill(colors, (byte) 0);
        return any;
    }

    public int paintedCells() {
        int n = 0;
        for (byte c : colors) if (c != 0) n++;
        return n;
    }

    public byte[] colors() { return colors.clone(); }
    public long[] paintedAt() { return paintedAt.clone(); }

    public void load(byte[] newColors, long[] newPaintedAt) {
        Arrays.fill(colors, (byte) 0);
        Arrays.fill(paintedAt, 0L);
        if (newColors == null || newPaintedAt == null) return;
        int n = Math.min(colors.length, Math.min(newColors.length, newPaintedAt.length));
        for (int i = 0; i < n; i++) {
            int c = newColors[i];
            colors[i] = (byte) ((c >= 0 && c <= 16) ? c : 0); // bounded: corrupt saves become bare stone
            paintedAt[i] = newPaintedAt[i];
        }
    }
}
```

- [ ] **Step 12: Run the tests**

Run: `HEAVY test --tests "com.avatarbending.core.air.temple.*" --console=plain`
Expected: PASS — 5 classes, 30 tests. Then `HEAVY test --tests "*ClientBoundaryTest*" --console=plain`
Expected: PASS (nothing under `core/air/temple` references Minecraft).

- [ ] **Step 13: Break it — prove the guards can fail**

One at a time, run the named test after each change, confirm red, restore, confirm green:
1. `TrialAttempt.contact()`: return `outcome` instead of `end(FAILED_CONTACT)` →
   `anyContactEndsTheGateRun` fails.
2. `TrialAttempt.checkpoint`: delete the `if ((checkpointMask & bit) != 0) return outcome;`
   line → `poleFieldCountsDistinctCapsInAnyOrder` fails.
3. `TierLadder.rankAfter`: change `>= ADEPT_THRESHOLD` to `> ADEPT_THRESHOLD` →
   `sixTiersMakeAnAdeptAndNothingMakesAMaster` fails.
4. `GateSweep.hits`: drop the clamp (`double t = dx * ux + dz * uz;`) →
   `theDiagonalPocketBetweenFourHubsIsSafeAtEveryAngle` fails.
5. `DoorRules.bend`: delete the `masterOnly && barred` line → `doorTiers` fails.
6. `TrialAttempt.circle`: replace `Math.abs(baguaAccum)` accumulation with a sum of `Math.abs(d)`
   → `baguaCountsNetLapsAndStrayingFails` fails on the shuffling case.

Record each red/green pair in the task report.

- [ ] **Step 14: Commit**

```bash
git add src/main/java/com/avatarbending/core/air/temple src/test/java/com/avatarbending/core/air/temple
git commit -m "feat(air-world): pure rules for the 36-tier ladder, trials, gates, brackets, doors, anointing, sand

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---
### Task 3: The 4A adapter, the trial tracker, and the course blocks

The Minecraft shell around Task 2's rules: one adapter onto 4A, one per-player tracker that
turns block events into outcomes and tiers, one sound router, and the four blocks every timed
course is built from (start/finish mats, hazards, ordered/unordered checkpoints, ambience).

**Files:**
- Create: `src/main/java/com/avatarbending/world/air/AirAccess.java`
- Create: `src/main/java/com/avatarbending/world/air/TempleSfx.java`
- Create: `src/main/java/com/avatarbending/world/air/AirTrialTracker.java`
- Create: `src/main/java/com/avatarbending/block/air/CourseKind.java`
- Create: `src/main/java/com/avatarbending/block/air/TrialMatBlock.java`
- Create: `src/main/java/com/avatarbending/block/air/TrialHazardBlock.java`
- Create: `src/main/java/com/avatarbending/block/air/TrialCheckpointBlock.java`
- Create: `src/main/java/com/avatarbending/block/air/AirAmbienceBlock.java`
- Modify: `src/main/java/com/avatarbending/registry/AirBlocks.java` (4A's; append a section)
- Create: `build_scripts/air/generate_air_textures.py`
- Create: `src/main/resources/assets/avatarbending/blockstates/{trial_mat,trial_hazard,trial_checkpoint,air_ambience}.json`
- Create: `src/main/resources/assets/avatarbending/models/block/{trial_mat_start,trial_mat_finish,sandbag,pole_ground,pole_cap,wind_ring,track_gate,air_ambience}.json`
- Create: `src/main/resources/assets/avatarbending/models/item/{trial_mat,trial_hazard,trial_checkpoint,air_ambience}.json`
- Modify: `src/main/resources/assets/avatarbending/lang/en_us.json` (air-world block)
- Create: `src/main/java/com/avatarbending/gametest/air/AirTestKit.java`
- Test: `src/main/java/com/avatarbending/gametest/air/AirCourseGameTests.java`

**Interfaces:**
- Consumes: 4A (`AirData`, `AirState`, `AirItems.ITEMS`, `AirItems.ANOINTING_ROBE`,
  `SandVialItem`, `AirBlocks.BLOCKS`) — only inside `AirAccess`; Task 2's pure rules;
  `BenderData`, `BenderState`, `BenderCapability.sync`, `Element`, `MasteryTier`.
- Produces:
  - `AirAccess`: `Optional<AirState> air(Player)`, `Optional<BenderState> bender(Player)`,
    `Element element(Player)`, `boolean isAirbender(Player)`, `MasteryTier tier(Player)`,
    `boolean isBarred(Player)`, `boolean isTierCleared(Player,int)`, `boolean clearTier(Player,int)`,
    `int clearedTierCount(Player)`, `boolean isTattooed(Player)`, `void setTattooed(Player,boolean)`,
    `void reduceAttachment(Player,float)`, `boolean isGliding(Player)`,
    `boolean wearsAnointingRobe(Player)`, `void removeAnointingRobe(Player)`,
    `int sandDyeId(ItemStack)`, `void sync(ServerPlayer)`; test-only `setBarred`, `setGliding`
  - `TempleSfx.play(Level, BlockPos, TempleSfx.Moment)`; `TempleSfx.ambient(Level, BlockPos, AirAmbienceBlock.Ambience, RandomSource)`;
    `enum Moment { AWAKENING, TIER_CLEARED, TRIAL_BEGUN, TRIAL_FAILED, GATE_SPIN, GATE_STRIKE,
    DOOR_CHARGE, DOOR_OPEN, DOOR_CLOSE, BELLOWS_PUMP, REFUSED, SEAT_TEACH, INVENTION, CHIMES,
    INCENSE_BEND, ANOINTING, AIRBALL_BOUNCE, AIRBALL_GOAL, STRAW_EXTINGUISH, STRAW_IGNITE,
    SAND_PAINT, SAND_SCATTER }`
  - `AirTrialTracker`: `enum BeginResult { STARTED, PRACTICE, BUSY, BARRED, NOT_AN_AIRBENDER, ALL_CLEARED }`;
    `begin(ServerPlayer, TrialKind, BlockPos anchor)`; `begin(ServerPlayer, TrialKind, BlockPos anchor, float relief)`;
    `onContact(ServerPlayer, TrialKind)`; `onCheckpoint(ServerPlayer, TrialKind, int)`;
    `onFinish(ServerPlayer, TrialKind)`; `onPoint(ServerPlayer, TrialKind)`; `onIgnited(ServerPlayer)`;
    `tick(ServerPlayer)`; `Optional<TrialAttempt> active(ServerPlayer)`;
    `Optional<TrialAttempt.Outcome> lastOutcome(ServerPlayer)`
  - Blocks: `AirBlocks.TRIAL_MAT` (`TrialMatBlock.KIND: CourseKind`, `ROLE: Role{START,FINISH}`),
    `AirBlocks.TRIAL_HAZARD` (`HAZARD: Hazard{SANDBAG,POLE_GROUND}`),
    `AirBlocks.TRIAL_CHECKPOINT` (`MARKER: Marker{POLE_CAP,WIND_RING,TRACK_GATE}`, `INDEX: 0..15`),
    `AirBlocks.AIR_AMBIENCE` (`AMBIENCE: Ambience{ZEPHYR_HUM,WIND_HALLWAY}`)
  - `CourseKind { GATES, OBSTACLE, RACETRACK, POLE_FIELD, GLIDE }` with `TrialKind trial()`
  - `AirBlocks.templeBlock(String, Supplier<Block>)` helper (registers the BlockItem in `AirItems.ITEMS`)
  - Test kit: `AirTestKit.floor/player/airbender/bender/clearTiers/use/inside/stepOn/hit`

- [ ] **Step 1: `AirAccess` — the one place 4A's names appear**

```java
package com.avatarbending.world.air;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.AirData;
import com.avatarbending.core.air.AirState;
import com.avatarbending.item.air.SandVialItem;
import com.avatarbending.registry.AirItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

/**
 * Plan 4C's only contact with Plan 4A. If 4A named anything differently, change it here and
 * nowhere else (see the plan's "Interfaces assumed from Plan 4A" block).
 */
public final class AirAccess {
    private AirAccess() {}

    public static Optional<AirState> air(Player p) {
        return AirData.of(p).resolve().map(AirData::state);
    }

    public static Optional<BenderState> bender(Player p) {
        return BenderData.of(p).resolve().map(BenderData::state);
    }

    public static Element element(Player p) {
        return bender(p).map(BenderState::getElement).orElse(Element.NONE);
    }

    public static boolean isAirbender(Player p) { return element(p) == Element.AIR; }

    public static MasteryTier tier(Player p) {
        return bender(p).map(BenderState::getTier).orElse(MasteryTier.NOVICE);
    }

    public static boolean isBarred(Player p) { return air(p).map(AirState::isTempleBarred).orElse(false); }

    public static boolean isTierCleared(Player p, int index) {
        return air(p).map(s -> s.isTierCleared(index)).orElse(false);
    }

    public static boolean clearTier(Player p, int index) {
        return air(p).map(s -> s.clearTier(index)).orElse(false);
    }

    public static int clearedTierCount(Player p) { return air(p).map(AirState::clearedTierCount).orElse(0); }

    public static boolean isTattooed(Player p) { return air(p).map(AirState::isTattooed).orElse(false); }

    public static void setTattooed(Player p, boolean v) { air(p).ifPresent(s -> s.setTattooed(v)); }

    public static void reduceAttachment(Player p, float amount) { air(p).ifPresent(s -> s.reduceAttachment(amount)); }

    public static boolean isGliding(Player p) { return air(p).map(AirState::isGliding).orElse(false); }

    /** Spec 4 stage 3: the candidate enters wearing the yellow hooded anointing robe. */
    public static boolean wearsAnointingRobe(Player p) {
        return p.getItemBySlot(EquipmentSlot.CHEST).is(AirItems.ANOINTING_ROBE.get());
    }

    /** "A presiding master removes the robe" -- the one-use robe is consumed (spec 6). */
    public static void removeAnointingRobe(Player p) {
        if (wearsAnointingRobe(p)) p.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
    }

    /** Dye id 0..15 of a coloured-sand vial, or -1 for anything else. */
    public static int sandDyeId(ItemStack stack) {
        return stack.getItem() instanceof SandVialItem vial ? vial.color().getId() : -1;
    }

    public static void sync(ServerPlayer p) { AirData.sync(p); }

    /** GameTests only: 4A's kill logic owns this flag in play. */
    public static void setBarred(Player p, boolean v) { air(p).ifPresent(s -> s.setTempleBarred(v)); }

    /** GameTests only: 4A's glider owns this flag in play. */
    public static void setGliding(Player p, boolean v) { air(p).ifPresent(s -> s.setGliding(v)); }
}
```

- [ ] **Step 2: `TempleSfx` — every temple sound moment in one file**

Vanilla sounds for now; Task 13 replaces the body of `play` with `AirSounds` cues without
touching any caller.

```java
package com.avatarbending.world.air;

import com.avatarbending.block.air.AirAmbienceBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

/** Every temple sound moment (spec 9). Callers name the moment; this class picks the sound. */
public final class TempleSfx {
    public enum Moment {
        AWAKENING, TIER_CLEARED, TRIAL_BEGUN, TRIAL_FAILED, GATE_SPIN, GATE_STRIKE, DOOR_CHARGE,
        DOOR_OPEN, DOOR_CLOSE, BELLOWS_PUMP, REFUSED, SEAT_TEACH, INVENTION, CHIMES, INCENSE_BEND,
        ANOINTING, AIRBALL_BOUNCE, AIRBALL_GOAL, STRAW_EXTINGUISH, STRAW_IGNITE, SAND_PAINT, SAND_SCATTER
    }

    private TempleSfx() {}

    /** Server side: heard by everyone nearby. No-op on the client. */
    public static void play(Level level, BlockPos pos, Moment moment) {
        if (level.isClientSide()) return;
        SoundEvent event;
        float volume = 1f, pitch = 1f;
        switch (moment) {
            case AWAKENING -> { event = SoundEvents.PLAYER_LEVELUP; pitch = 0.7f; }
            case TIER_CLEARED -> { event = SoundEvents.PLAYER_LEVELUP; volume = 0.7f; pitch = 1.3f; }
            case TRIAL_BEGUN -> { event = SoundEvents.NOTE_BLOCK_CHIME.value(); pitch = 1.2f; }
            case TRIAL_FAILED, REFUSED -> { event = SoundEvents.BAMBOO_HIT; pitch = 0.6f; }
            case GATE_SPIN -> { event = SoundEvents.ELYTRA_FLYING; volume = 0.4f; pitch = 1.6f; }
            case GATE_STRIKE -> { event = SoundEvents.WOOD_HIT; pitch = 0.8f; }
            case DOOR_CHARGE -> { event = SoundEvents.PLAYER_BREATH; pitch = 1.5f; }
            case DOOR_OPEN -> { event = SoundEvents.NOTE_BLOCK_FLUTE.value(); pitch = 0.7f; } // spec 9: a flute
            case DOOR_CLOSE -> { event = SoundEvents.WOODEN_DOOR_OPEN; pitch = 0.5f; }
            case BELLOWS_PUMP -> { event = SoundEvents.HORSE_BREATHE; pitch = 0.6f; }
            case SEAT_TEACH -> { event = SoundEvents.BELL_RESONATE; volume = 0.6f; pitch = 1.4f; }
            case INVENTION -> { event = SoundEvents.BEACON_ACTIVATE; pitch = 1.5f; }
            case CHIMES -> { event = SoundEvents.AMETHYST_BLOCK_CHIME; volume = 1.2f; pitch = 1.2f; }
            case INCENSE_BEND -> { event = SoundEvents.PHANTOM_FLAP; volume = 0.5f; pitch = 1.6f; }
            case ANOINTING -> { event = SoundEvents.BEACON_ACTIVATE; pitch = 0.8f; }
            case AIRBALL_BOUNCE -> { event = SoundEvents.BAMBOO_HIT; volume = 0.6f; pitch = 1.4f; }
            case AIRBALL_GOAL -> { event = SoundEvents.NOTE_BLOCK_CHIME.value(); pitch = 0.8f; }
            case STRAW_EXTINGUISH -> { event = SoundEvents.FIRE_EXTINGUISH; volume = 0.7f; }
            case STRAW_IGNITE -> { event = SoundEvents.FIRECHARGE_USE; volume = 0.7f; pitch = 1.3f; }
            case SAND_PAINT -> { event = SoundEvents.SAND_BREAK; volume = 0.4f; pitch = 1.5f; }
            case SAND_SCATTER -> { event = SoundEvents.SAND_BREAK; pitch = 0.7f; }
            default -> { return; }
        }
        level.playSound(null, pos, event, SoundSource.BLOCKS, volume, pitch);
    }

    /** Client side, from animateTick: the Zephyr Yard's hum and the wind hallways (spec 9). */
    public static void ambient(Level level, BlockPos pos, AirAmbienceBlock.Ambience kind, RandomSource random) {
        double x = pos.getX() + 0.5, y = pos.getY() + 0.5, z = pos.getZ() + 0.5;
        switch (kind) {
            case ZEPHYR_HUM -> {
                if (random.nextInt(40) == 0) {
                    level.playLocalSound(x, y, z, SoundEvents.AMBIENT_BASALT_DELTAS_LOOP.value(),
                            SoundSource.AMBIENT, 0.5f, 0.5f, false);
                }
            }
            case WIND_HALLWAY -> {
                if (random.nextInt(60) == 0) {
                    level.playLocalSound(x, y, z, SoundEvents.ELYTRA_FLYING, SoundSource.AMBIENT,
                            0.25f, 0.6f + random.nextFloat() * 0.2f, false);
                }
            }
        }
    }
}
```

- [ ] **Step 3: `AirTrialTracker`**

```java
package com.avatarbending.world.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.temple.TierLadder;
import com.avatarbending.core.air.temple.TrialAttempt;
import com.avatarbending.core.air.temple.TrialAttempt.Outcome;
import com.avatarbending.core.air.temple.TrialKind;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The server-side trial tracker for the thirty-six tiers (spec 4; ruling R-TIERS). Blocks
 * report events here; this class owns each player's one running {@link TrialAttempt}, records a
 * passed tier in 4A's AirState, promotes to Adept (R-ADEPT), and awakens a non-bender who passes
 * the gates (spec 4 stage 1, master spec 8). In-flight attempts are deliberately transient: a
 * restart or logout abandons them, which costs the player one retry and nothing else.
 *
 * Spec 8: a temple-barred player cannot start (or continue) a ladder trial -- "the tier ladder
 * pauses" -- but may still meditate, because meditation is canon's road back.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class AirTrialTracker {
    public enum BeginResult { STARTED, PRACTICE, BUSY, BARRED, NOT_AN_AIRBENDER, ALL_CLEARED }

    private record Active(TrialAttempt attempt, ResourceKey<Level> dimension, BlockPos anchor,
                          boolean practice, float relief) {}

    private static final Map<UUID, Active> ACTIVE = new ConcurrentHashMap<>();
    private static final Map<UUID, Outcome> LAST = new ConcurrentHashMap<>();
    private static final double MAX_DISTANCE_SQR = 64.0 * 64.0;
    private static final double MEDITATION_DRIFT = 0.8;
    public static final int RELIEF_INTERVAL = 100;
    /** Attachment removed per 100 still ticks (4A's units; Zephyr Yard mats double it). */
    public static final float RELIEF_PER_INTERVAL = 1.0f;

    private AirTrialTracker() {}

    public static BeginResult begin(ServerPlayer player, TrialKind kind, BlockPos anchor) {
        return begin(player, kind, anchor, 1f);
    }

    public static BeginResult begin(ServerPlayer player, TrialKind kind, BlockPos anchor, float relief) {
        UUID id = player.getUUID();
        if (ACTIVE.containsKey(id)) {
            say(player, "busy");
            return BeginResult.BUSY;
        }
        Element element = AirAccess.element(player);
        boolean practice = false;
        int level;
        if (element == Element.NONE) {
            if (kind != TrialKind.GATES) {
                say(player, "not_airbender");
                return BeginResult.NOT_AN_AIRBENDER;
            }
            level = 0; // the awakening run
        } else if (element != Element.AIR) {
            say(player, "not_airbender");
            return BeginResult.NOT_AN_AIRBENDER;
        } else {
            level = TierLadder.nextLevel(kind, i -> AirAccess.isTierCleared(player, i));
            boolean barred = AirAccess.isBarred(player);
            if (barred || level < 0) {
                if (kind != TrialKind.MEDITATION) {
                    say(player, barred ? "barred" : "all_cleared");
                    return barred ? BeginResult.BARRED : BeginResult.ALL_CLEARED;
                }
                practice = true;
                if (level < 0) level = TierLadder.LEVELS - 1;
            }
        }
        TrialAttempt attempt = new TrialAttempt(kind, level, player.level().getGameTime());
        ACTIVE.put(id, new Active(attempt, player.level().dimension(), anchor.immutable(), practice, relief));
        LAST.remove(id);
        player.displayClientMessage(Component.translatable(
                practice ? "message.avatarbending.air_trial.practice" : "message.avatarbending.air_trial.begin",
                Component.translatable("trial.avatarbending." + kind.serializedName()), level + 1,
                TierLadder.index(kind, level) + 1), true);
        TempleSfx.play(player.level(), anchor, TempleSfx.Moment.TRIAL_BEGUN);
        return practice ? BeginResult.PRACTICE : BeginResult.STARTED;
    }

    public static void onContact(ServerPlayer p, TrialKind kind) {
        Active a = matching(p, kind);
        if (a != null) settle(p, a, a.attempt().contact());
    }

    public static void onCheckpoint(ServerPlayer p, TrialKind kind, int index) {
        Active a = matching(p, kind);
        if (a == null) return;
        if (kind == TrialKind.WIND_HALLWAY_GLIDE && !AirAccess.isGliding(p)) {
            say(p, "not_gliding");
            settle(p, a, a.attempt().contact());
            return;
        }
        int before = a.attempt().progress();
        Outcome o = a.attempt().checkpoint(index);
        if (o == Outcome.RUNNING && a.attempt().progress() > before) progress(p, a);
        settle(p, a, o);
    }

    public static void onFinish(ServerPlayer p, TrialKind kind) {
        Active a = matching(p, kind);
        if (a == null) return;
        Outcome o = a.attempt().finish(p.level().getGameTime());
        if (o == Outcome.RUNNING) say(p, "missed_checkpoints");
        settle(p, a, o);
    }

    /** An airball goal or an extinguished straw fire. */
    public static void onPoint(ServerPlayer p, TrialKind kind) {
        Active a = matching(p, kind);
        if (a == null) return;
        Outcome o = a.attempt().point();
        if (o == Outcome.RUNNING) progress(p, a);
        settle(p, a, o);
    }

    public static void onIgnited(ServerPlayer p) {
        Active a = matching(p, TrialKind.STRAW_BUNDLE);
        if (a != null) settle(p, a, a.attempt().ignited());
    }

    /** Called every server tick per player; GameTests call it directly for detached players. */
    public static void tick(ServerPlayer p) {
        Active a = ACTIVE.get(p.getUUID());
        if (a == null) return;
        TrialAttempt t = a.attempt();
        long now = p.level().getGameTime();
        if (p.level().dimension() != a.dimension()
                || p.distanceToSqr(Vec3.atCenterOf(a.anchor())) > MAX_DISTANCE_SQR) {
            settle(p, a, t.abandon());
            return;
        }
        if (!a.practice() && AirAccess.isBarred(p)) {
            say(p, "paused");
            settle(p, a, t.abandon());
            return;
        }
        double dx = p.getX() - (a.anchor().getX() + 0.5);
        double dz = p.getZ() - (a.anchor().getZ() + 0.5);
        switch (t.kind()) {
            case BAGUA_CIRCLE -> {
                int before = t.progress();
                Outcome o = t.circle(Math.sqrt(dx * dx + dz * dz), Math.atan2(dz, dx));
                if (o == Outcome.RUNNING && t.progress() > before) progress(p, a);
                if (o.terminal()) {
                    settle(p, a, o);
                    return;
                }
            }
            case MEDITATION -> {
                double dy = p.getY() - a.anchor().getY();
                if (Math.sqrt(dx * dx + dz * dz) > MEDITATION_DRIFT || Math.abs(dy) > 0.6) {
                    settle(p, a, t.moved());
                    return;
                }
                long elapsed = now - t.startTick();
                if (elapsed > 0 && elapsed % RELIEF_INTERVAL == 0) {
                    AirAccess.reduceAttachment(p, RELIEF_PER_INTERVAL * a.relief()); // spec 2: cleared by meditating
                }
            }
            default -> { }
        }
        settle(p, a, t.tick(now));
    }

    public static Optional<TrialAttempt> active(ServerPlayer p) {
        Active a = ACTIVE.get(p.getUUID());
        return a == null ? Optional.empty() : Optional.of(a.attempt());
    }

    public static Optional<Outcome> lastOutcome(ServerPlayer p) {
        return Optional.ofNullable(LAST.get(p.getUUID()));
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer sp) tick(sp);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ACTIVE.remove(event.getEntity().getUUID());
    }

    // ------------------------------------------------------------------------------------------

    private static Active matching(ServerPlayer p, TrialKind kind) {
        Active a = ACTIVE.get(p.getUUID());
        return a != null && a.attempt().kind() == kind ? a : null;
    }

    private static void settle(ServerPlayer p, Active a, Outcome o) {
        if (!o.terminal()) return;
        if (!ACTIVE.remove(p.getUUID(), a)) return;
        LAST.put(p.getUUID(), o);
        if (o == Outcome.PASSED) {
            if (a.practice()) {
                say(p, "practice_done");
                TempleSfx.play(p.level(), p.blockPosition(), TempleSfx.Moment.TIER_CLEARED);
            } else {
                recordPass(p, a.attempt());
            }
            return;
        }
        say(p, o.name().toLowerCase(Locale.ROOT));
        TempleSfx.play(p.level(), p.blockPosition(), TempleSfx.Moment.TRIAL_FAILED);
    }

    private static void recordPass(ServerPlayer p, TrialAttempt attempt) {
        Optional<BenderState> maybe = AirAccess.bender(p);
        if (maybe.isEmpty()) return;
        BenderState state = maybe.get();
        boolean awakened = false;
        if (state.getElement() == Element.NONE && attempt.kind() == TrialKind.GATES) {
            // Master spec 8: completing the awakening trial awakens one element, permanently.
            awakened = state.awaken(Element.AIR);
            state.setTier(MasteryTier.NOVICE);
        }
        if (state.getElement() != Element.AIR) return;
        int index = TierLadder.index(attempt.kind(), attempt.level());
        AirAccess.clearTier(p, index);                     // R-AWAKENTIER: the awakening run counts
        MasteryTier before = state.getTier();
        state.setTier(TierLadder.rankAfter(AirAccess.clearedTierCount(p), before));
        BenderCapability.sync(p);
        AirAccess.sync(p);
        if (awakened) {
            p.displayClientMessage(Component.translatable("message.avatarbending.air_trial.awakened"), false);
            TempleSfx.play(p.level(), p.blockPosition(), TempleSfx.Moment.AWAKENING);
        } else {
            TempleSfx.play(p.level(), p.blockPosition(), TempleSfx.Moment.TIER_CLEARED);
        }
        p.displayClientMessage(Component.translatable("message.avatarbending.air_trial.tier_cleared",
                index + 1, AirAccess.clearedTierCount(p)), false);
        if (before == MasteryTier.NOVICE && state.getTier() == MasteryTier.ADEPT) {
            p.displayClientMessage(Component.translatable("message.avatarbending.air_trial.adept"), false);
        }
    }

    private static void progress(ServerPlayer p, Active a) {
        p.displayClientMessage(Component.translatable("message.avatarbending.air_trial.progress",
                a.attempt().progress(), a.attempt().params().required()), true);
    }

    private static void say(ServerPlayer p, String key) {
        p.displayClientMessage(Component.translatable("message.avatarbending.air_trial." + key), true);
    }
}
```

- [ ] **Step 4: The course blocks**

`block/air/CourseKind.java`:

```java
package com.avatarbending.block.air;

import com.avatarbending.core.air.temple.TrialKind;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/** The trial kinds that are run as a course between mats (block-state property values). */
public enum CourseKind implements StringRepresentable {
    GATES(TrialKind.GATES),
    OBSTACLE(TrialKind.OBSTACLE_COURSE),
    RACETRACK(TrialKind.RACETRACK),
    POLE_FIELD(TrialKind.POLE_FIELD),
    GLIDE(TrialKind.WIND_HALLWAY_GLIDE);

    private final TrialKind trial;

    CourseKind(TrialKind trial) { this.trial = trial; }

    public TrialKind trial() { return trial; }

    @Override
    public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
}
```

`block/air/TrialMatBlock.java`:

```java
package com.avatarbending.block.air;

import com.avatarbending.world.air.AirTrialTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Locale;

/**
 * A woven start or finish mat for a course trial (spec 4: gates, obstacle course, pole field;
 * spec 5: wind hallways, racetrack). Right-click the start mat to begin your next uncleared
 * level; stand on the finish mat to end it. The mat only reports -- AirTrialTracker decides.
 */
public class TrialMatBlock extends Block {
    public enum Role implements StringRepresentable {
        START, FINISH;

        @Override
        public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    public static final EnumProperty<CourseKind> KIND = EnumProperty.create("kind", CourseKind.class);
    public static final EnumProperty<Role> ROLE = EnumProperty.create("role", Role.class);
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 1, 16);

    public TrialMatBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(KIND, CourseKind.GATES).setValue(ROLE, Role.START));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(KIND, ROLE);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (state.getValue(ROLE) != Role.START || !(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
        AirTrialTracker.begin(sp, state.getValue(KIND).trial(), pos);
        // Task 5 adds: spin the gate course when a GATES attempt starts.
        return InteractionResult.CONSUME;
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide() || state.getValue(ROLE) != Role.FINISH) return;
        if (entity instanceof ServerPlayer sp) AirTrialTracker.onFinish(sp, state.getValue(KIND).trial());
    }
}
```

`block/air/TrialHazardBlock.java`:

```java
package com.avatarbending.block.air;

import com.avatarbending.core.air.temple.TrialKind;
import com.avatarbending.world.air.AirTrialTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Locale;

/**
 * Things a trial forbids touching (spec 4). SANDBAG: the obstacle course's "suspended sand bags
 * to avoid" -- no collision, a push and a failed attempt on contact. POLE_GROUND: the floor of
 * the bamboo pole field -- solid, but stepping on it ends a pole-field attempt.
 */
public class TrialHazardBlock extends Block {
    public enum Hazard implements StringRepresentable {
        SANDBAG, POLE_GROUND;

        @Override
        public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    public static final EnumProperty<Hazard> HAZARD = EnumProperty.create("hazard", Hazard.class);
    private static final VoxelShape BAG = Block.box(3, 0, 3, 13, 16, 13);

    public TrialHazardBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HAZARD, Hazard.SANDBAG));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HAZARD);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(HAZARD) == Hazard.SANDBAG ? BAG : Shapes.block();
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(HAZARD) == Hazard.SANDBAG ? Shapes.empty() : Shapes.block();
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide() || state.getValue(HAZARD) != Hazard.SANDBAG) return;
        if (!(entity instanceof LivingEntity living)) return;
        living.knockback(0.5, pos.getX() + 0.5 - living.getX(), pos.getZ() + 0.5 - living.getZ());
        living.hurtMarked = true; // send the new velocity to the client
        if (living instanceof ServerPlayer sp) AirTrialTracker.onContact(sp, TrialKind.OBSTACLE_COURSE);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!level.isClientSide() && state.getValue(HAZARD) == Hazard.POLE_GROUND
                && entity instanceof ServerPlayer sp) {
            AirTrialTracker.onContact(sp, TrialKind.POLE_FIELD);
        }
        super.stepOn(level, pos, state, entity);
    }
}
```

`block/air/TrialCheckpointBlock.java`:

```java
package com.avatarbending.block.air;

import com.avatarbending.core.air.temple.TrialKind;
import com.avatarbending.world.air.AirTrialTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Locale;

/**
 * A numbered trial marker. POLE_CAP tops a bamboo pole (stand on it; unordered, R-POLE);
 * WIND_RING hangs in a wind hallway (fly through it on a glider, in order); TRACK_GATE marks the
 * racetrack (run through it, in order). INDEX is baked in by the structure scripts.
 */
public class TrialCheckpointBlock extends Block {
    public enum Marker implements StringRepresentable {
        POLE_CAP, WIND_RING, TRACK_GATE;

        @Override
        public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    public static final EnumProperty<Marker> MARKER = EnumProperty.create("marker", Marker.class);
    public static final IntegerProperty INDEX = IntegerProperty.create("index", 0, 15);
    private static final VoxelShape FRAME = Block.box(0, 0, 7, 16, 16, 9);

    public TrialCheckpointBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(MARKER, Marker.POLE_CAP).setValue(INDEX, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(MARKER, INDEX);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(MARKER) == Marker.POLE_CAP ? Shapes.block() : FRAME;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(MARKER) == Marker.POLE_CAP ? Shapes.block() : Shapes.empty();
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!level.isClientSide() && state.getValue(MARKER) == Marker.POLE_CAP && entity instanceof ServerPlayer sp) {
            AirTrialTracker.onCheckpoint(sp, TrialKind.POLE_FIELD, state.getValue(INDEX));
        }
        super.stepOn(level, pos, state, entity);
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide() || !(entity instanceof ServerPlayer sp)) return;
        switch (state.getValue(MARKER)) {
            case WIND_RING -> AirTrialTracker.onCheckpoint(sp, TrialKind.WIND_HALLWAY_GLIDE, state.getValue(INDEX));
            case TRACK_GATE -> AirTrialTracker.onCheckpoint(sp, TrialKind.RACETRACK, state.getValue(INDEX));
            default -> { }
        }
    }
}
```

`block/air/AirAmbienceBlock.java`:

```java
package com.avatarbending.block.air;

import com.avatarbending.world.air.TempleSfx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Locale;

/**
 * An invisible marker the structure scripts place where spec 9's ambience lives: the Zephyr
 * Yard's "constant droning low-pitched hum" and the wind hallways. Client-side only effects.
 */
public class AirAmbienceBlock extends Block {
    public enum Ambience implements StringRepresentable {
        ZEPHYR_HUM, WIND_HALLWAY;

        @Override
        public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    public static final EnumProperty<Ambience> AMBIENCE = EnumProperty.create("ambience", Ambience.class);

    public AirAmbienceBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AMBIENCE, Ambience.WIND_HALLWAY));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AMBIENCE);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return Shapes.empty();
    }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        Ambience kind = state.getValue(AMBIENCE);
        TempleSfx.ambient(level, pos, kind, random);
        if (kind == Ambience.WIND_HALLWAY && random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.WHITE_ASH, pos.getX() + random.nextDouble(),
                    pos.getY() + random.nextDouble() * 3, pos.getZ() + random.nextDouble(),
                    (random.nextDouble() - 0.5) * 0.2, 0.0, (random.nextDouble() - 0.5) * 0.2);
        }
    }
}
```

- [ ] **Step 5: Register them (append to 4A's `AirBlocks`)**

Add these imports if absent: `com.avatarbending.block.air.*`, `java.util.function.Supplier`,
`net.minecraft.world.item.BlockItem`, `net.minecraft.world.item.Item`,
`net.minecraft.world.level.block.Block`, `net.minecraft.world.level.block.SoundType`,
`net.minecraft.world.level.block.state.BlockBehaviour`,
`net.minecraft.world.level.material.MapColor`, `net.minecraftforge.registries.RegistryObject`.
Append, just before the class's closing brace:

```java
    // ==== Plan 4C: temple blocks (append-only; every block also gets a BlockItem) ==========
    private static RegistryObject<Block> templeBlock(String name, Supplier<Block> factory) {
        RegistryObject<Block> block = BLOCKS.register(name, factory);
        AirItems.ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    public static final RegistryObject<Block> TRIAL_MAT = templeBlock("trial_mat",
            () -> new TrialMatBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW)
                    .strength(0.8f).sound(SoundType.WOOL).noOcclusion()));
    public static final RegistryObject<Block> TRIAL_HAZARD = templeBlock("trial_hazard",
            () -> new TrialHazardBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SAND)
                    .strength(0.8f).sound(SoundType.WOOL).noOcclusion()));
    public static final RegistryObject<Block> TRIAL_CHECKPOINT = templeBlock("trial_checkpoint",
            () -> new TrialCheckpointBlock(BlockBehaviour.Properties.of().mapColor(MapColor.PLANT)
                    .strength(1.0f).sound(SoundType.BAMBOO_WOOD).noOcclusion()));
    public static final RegistryObject<Block> AIR_AMBIENCE = templeBlock("air_ambience",
            () -> new AirAmbienceBlock(BlockBehaviour.Properties.of().mapColor(MapColor.NONE)
                    .strength(-1.0f, 3600000.0f).noCollission().noOcclusion().noLootTable()));
```

- [ ] **Step 6: Texture script (created here; later tasks insert functions above `main`)**

Create `build_scripts/air/generate_air_textures.py`:

```python
"""Pillow textures for the Air Nomad temple blocks, items and paintings (Plan 4C).

    python build_scripts/air/generate_air_textures.py

Palette: spec 5/6 -- pale stone, dark timber, ochre/orange, yellow cloth, sky blue for the
Southern temple. Later tasks INSERT new @texture functions above `def main()`.
"""
import math
import os
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending', 'textures')
TEXTURES = []

YELLOW = (232, 178, 48, 255)
YELLOW_DARK = (196, 140, 30, 255)
ORANGE = (214, 112, 34, 255)
ORANGE_DARK = (170, 82, 22, 255)
BROWN = (110, 74, 42, 255)
BROWN_DARK = (78, 52, 30, 255)
CREAM = (236, 226, 200, 255)
BURLAP = (176, 148, 102, 255)
BURLAP_DARK = (140, 114, 76, 255)
SKY = (142, 196, 230, 255)
SKY_DARK = (92, 150, 196, 255)
WOOD = (146, 104, 64, 255)
WOOD_DARK = (104, 72, 42, 255)
BAMBOO = (150, 170, 70, 255)
BAMBOO_DARK = (104, 124, 44, 255)
STONE = (196, 192, 184, 255)
STONE_DARK = (150, 146, 138, 255)
CLEAR = (0, 0, 0, 0)


def texture(rel):
    def deco(fn):
        TEXTURES.append((rel, fn))
        return fn
    return deco


def insignia(draw, cx, cy, r, color, width=1):
    """The Air Nomad insignia: a circle with three coiling wind lines (spec 7 banner)."""
    draw.ellipse([cx - r, cy - r, cx + r, cy + r], outline=color, width=width)
    for k in range(3):
        pts = []
        for i in range(12):
            t = i / 11.0
            a = k * 2 * math.pi / 3 + t * math.pi * 1.2
            rr = r * (0.15 + 0.8 * t)
            pts.append((cx + rr * math.cos(a), cy + rr * math.sin(a)))
        draw.line(pts, fill=color, width=width)


def woven(base, dark, step=2):
    img = Image.new('RGBA', (16, 16), base)
    px = img.load()
    for x in range(16):
        for y in range(16):
            if (x // step + y // step) % 2 == 0 and (x + y) % 3 == 0:
                px[x, y] = dark
    return img


@texture('block/trial_mat_start')
def trial_mat_start():
    img = woven(YELLOW, YELLOW_DARK)
    insignia(ImageDraw.Draw(img), 8, 8, 5, ORANGE_DARK)
    return img


@texture('block/trial_mat_finish')
def trial_mat_finish():
    img = woven(ORANGE, ORANGE_DARK)
    insignia(ImageDraw.Draw(img), 8, 8, 5, YELLOW)
    return img


@texture('block/sandbag')
def sandbag():
    img = woven(BURLAP, BURLAP_DARK, step=1)
    d = ImageDraw.Draw(img)
    d.line([(0, 2), (15, 2)], fill=BROWN_DARK)  # the tie
    return img


@texture('block/pole_ground')
def pole_ground():
    img = Image.new('RGBA', (16, 16), (200, 186, 150, 255))
    px = img.load()
    for x in range(16):
        for y in range(16):
            if y % 4 == 0 or (y % 4 == 1 and (x + y) % 5 == 0):  # raked lines
                px[x, y] = (168, 154, 118, 255)
    return img


@texture('block/pole_cap_top')
def pole_cap_top():
    img = Image.new('RGBA', (16, 16), BAMBOO)
    d = ImageDraw.Draw(img)
    d.ellipse([2, 2, 13, 13], outline=BAMBOO_DARK)
    d.ellipse([6, 6, 9, 9], fill=YELLOW)  # a marked cap
    return img


@texture('block/pole_cap_side')
def pole_cap_side():
    img = Image.new('RGBA', (16, 16), BAMBOO)
    d = ImageDraw.Draw(img)
    for y in (0, 7, 15):
        d.line([(0, y), (15, y)], fill=BAMBOO_DARK)
    d.line([(3, 0), (3, 15)], fill=(176, 196, 96, 255))
    return img


@texture('block/wind_ring')
def wind_ring():
    img = Image.new('RGBA', (16, 16), SKY)
    d = ImageDraw.Draw(img)
    for x in range(0, 16, 4):
        d.line([(x, 0), (x + 3, 15)], fill=SKY_DARK)
    return img


@texture('block/track_gate')
def track_gate():
    img = Image.new('RGBA', (16, 16), ORANGE)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 15, 15], outline=ORANGE_DARK)
    return img


def main():
    for rel, fn in TEXTURES:
        path = os.path.join(ASSETS, rel + '.png')
        os.makedirs(os.path.dirname(path), exist_ok=True)
        fn().save(path)
    print('wrote', len(TEXTURES), 'textures under', ASSETS)


if __name__ == '__main__':
    main()
```

Run: `python build_scripts/air/generate_air_textures.py` → `wrote 8 textures ...`

- [ ] **Step 7: Blockstates and models**

`blockstates/trial_mat.json`:
```json
{ "multipart": [
  { "when": { "role": "start" },  "apply": { "model": "avatarbending:block/trial_mat_start" } },
  { "when": { "role": "finish" }, "apply": { "model": "avatarbending:block/trial_mat_finish" } }
] }
```
`blockstates/trial_hazard.json`:
```json
{ "multipart": [
  { "when": { "hazard": "sandbag" },     "apply": { "model": "avatarbending:block/sandbag" } },
  { "when": { "hazard": "pole_ground" }, "apply": { "model": "avatarbending:block/pole_ground" } }
] }
```
`blockstates/trial_checkpoint.json`:
```json
{ "multipart": [
  { "when": { "marker": "pole_cap" },   "apply": { "model": "avatarbending:block/pole_cap" } },
  { "when": { "marker": "wind_ring" },  "apply": { "model": "avatarbending:block/wind_ring" } },
  { "when": { "marker": "track_gate" }, "apply": { "model": "avatarbending:block/track_gate" } }
] }
```
`blockstates/air_ambience.json`:
```json
{ "multipart": [ { "apply": { "model": "avatarbending:block/air_ambience" } } ] }
```
`models/block/trial_mat_start.json` (and `trial_mat_finish.json` with its own texture):
```json
{ "parent": "minecraft:block/carpet", "textures": { "wool": "avatarbending:block/trial_mat_start" } }
```
`models/block/pole_ground.json`:
```json
{ "parent": "minecraft:block/cube_all", "textures": { "all": "avatarbending:block/pole_ground" } }
```
`models/block/pole_cap.json`:
```json
{ "parent": "minecraft:block/cube_column",
  "textures": { "end": "avatarbending:block/pole_cap_top", "side": "avatarbending:block/pole_cap_side" } }
```
`models/block/sandbag.json`:
```json
{ "render_type": "minecraft:cutout",
  "textures": { "bag": "avatarbending:block/sandbag", "particle": "avatarbending:block/sandbag" },
  "elements": [
    { "from": [3, 0, 3], "to": [13, 13, 13], "faces": {
        "north": {"texture": "#bag"}, "south": {"texture": "#bag"}, "east": {"texture": "#bag"},
        "west": {"texture": "#bag"}, "up": {"texture": "#bag"}, "down": {"texture": "#bag"} } },
    { "from": [7.5, 13, 7.5], "to": [8.5, 16, 8.5], "faces": {
        "north": {"texture": "#bag"}, "south": {"texture": "#bag"}, "east": {"texture": "#bag"},
        "west": {"texture": "#bag"} } }
  ] }
```
`models/block/wind_ring.json` (a square hoop in the XY plane; `track_gate.json` is identical
with `"frame": "avatarbending:block/track_gate"`):
```json
{ "render_type": "minecraft:cutout",
  "textures": { "frame": "avatarbending:block/wind_ring", "particle": "avatarbending:block/wind_ring" },
  "elements": [
    { "from": [0, 0, 7],   "to": [2, 16, 9],  "faces": { "north": {"texture": "#frame"}, "south": {"texture": "#frame"}, "east": {"texture": "#frame"}, "west": {"texture": "#frame"}, "up": {"texture": "#frame"}, "down": {"texture": "#frame"} } },
    { "from": [14, 0, 7],  "to": [16, 16, 9], "faces": { "north": {"texture": "#frame"}, "south": {"texture": "#frame"}, "east": {"texture": "#frame"}, "west": {"texture": "#frame"}, "up": {"texture": "#frame"}, "down": {"texture": "#frame"} } },
    { "from": [2, 14, 7],  "to": [14, 16, 9], "faces": { "north": {"texture": "#frame"}, "south": {"texture": "#frame"}, "up": {"texture": "#frame"}, "down": {"texture": "#frame"} } },
    { "from": [2, 0, 7],   "to": [14, 2, 9],  "faces": { "north": {"texture": "#frame"}, "south": {"texture": "#frame"}, "up": {"texture": "#frame"}, "down": {"texture": "#frame"} } }
  ] }
```
`models/block/air_ambience.json`:
```json
{ "textures": { "particle": "minecraft:block/white_stained_glass" } }
```
Item models: `models/item/trial_mat.json` = `{ "parent": "avatarbending:block/trial_mat_start" }`,
`trial_hazard.json` → `block/sandbag`, `trial_checkpoint.json` → `block/pole_cap`,
`air_ambience.json` = `{ "parent": "minecraft:item/generated", "textures": { "layer0": "minecraft:item/structure_void" } }`.

- [ ] **Step 8: Lang (start the contiguous air-world block)**

Append inside `en_us.json` (after 4A's air block, before the closing `}`, adding the comma):

```json
"block.avatarbending.trial_mat": "Trial Mat",
"block.avatarbending.trial_hazard": "Training Hazard",
"block.avatarbending.trial_checkpoint": "Trial Marker",
"block.avatarbending.air_ambience": "Air Temple Ambience",
"trial.avatarbending.gates": "the airbending gates",
"trial.avatarbending.pole_field": "the bamboo pole field",
"trial.avatarbending.obstacle_course": "the obstacle course",
"trial.avatarbending.airball": "airball",
"trial.avatarbending.straw_bundle": "the straw-bundle exercise",
"trial.avatarbending.meditation": "meditation",
"trial.avatarbending.bagua_circle": "the Bagua Circle",
"trial.avatarbending.wind_hallway_glide": "the wind-hallway glide",
"trial.avatarbending.racetrack": "the racetrack",
"message.avatarbending.air_trial.begin": "%s, level %s (tier %s of 36). Begin.",
"message.avatarbending.air_trial.practice": "%s, level %s, as practice: no tier is recorded",
"message.avatarbending.air_trial.busy": "Finish the trial you have begun first",
"message.avatarbending.air_trial.not_airbender": "Only an airbender may attempt this",
"message.avatarbending.air_trial.barred": "The temple will not test one who has broken the vows. The ladder waits.",
"message.avatarbending.air_trial.all_cleared": "You have cleared every level of this trial",
"message.avatarbending.air_trial.paused": "The temple has barred you. Your trial is set aside.",
"message.avatarbending.air_trial.progress": "%s of %s",
"message.avatarbending.air_trial.tier_cleared": "Tier %s cleared: %s of 36",
"message.avatarbending.air_trial.adept": "You are now an Adept airbender",
"message.avatarbending.air_trial.awakened": "The wind answers you. You are an airbender.",
"message.avatarbending.air_trial.practice_done": "Well practised",
"message.avatarbending.air_trial.missed_checkpoints": "Not a full lap yet",
"message.avatarbending.air_trial.not_gliding": "The wind hallway is flown on a glider",
"message.avatarbending.air_trial.failed_contact": "You touched it. Be like the leaf.",
"message.avatarbending.air_trial.failed_timeout": "Too slow",
"message.avatarbending.air_trial.failed_order": "Out of order",
"message.avatarbending.air_trial.failed_strayed": "You left the circle",
"message.avatarbending.air_trial.failed_moved": "Your meditation was broken",
"message.avatarbending.air_trial.failed_ignited": "The straw caught fire",
"message.avatarbending.air_trial.abandoned": "Trial abandoned"
```

- [ ] **Step 9: The GameTest kit**

`src/main/java/com/avatarbending/gametest/air/AirTestKit.java`:

```java
package com.avatarbending.gametest.air;

import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.world.air.AirAccess;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * Shared GameTest setup for Plan 4C. Players are real ServerPlayers with a channel-less
 * Connection (the ScrollAndEquipGameTests technique) so displayClientMessage and every sync are
 * safe; they are never added to the level, so the PlayerTickEvent never fires for them and
 * tests call AirTrialTracker.tick(...) themselves. Block events are driven through the real
 * BlockState/Block entry points (use, entityInside, stepOn), never copied logic.
 */
public final class AirTestKit {
    public static final int WIDTH = 16;
    public static final int DEPTH = 12;

    private AirTestKit() {}

    public static void floor(GameTestHelper h) {
        for (int x = 0; x < WIDTH; x++) for (int z = 0; z < DEPTH; z++) h.setBlock(x, 0, z, Blocks.STONE);
    }

    public static ServerPlayer player(GameTestHelper h, double relX, double relY, double relZ) {
        ServerLevel level = h.getLevel();
        ServerPlayer p = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "air-test"));
        new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), p);
        Vec3 abs = h.absoluteVec(new Vec3(relX, relY, relZ));
        p.moveTo(abs.x, abs.y, abs.z, 0f, 0f);
        return p;
    }

    public static BenderState bender(ServerPlayer p) {
        return AirAccess.bender(p).orElseThrow(() -> new IllegalStateException("BenderData missing"));
    }

    public static ServerPlayer airbender(GameTestHelper h, double x, double y, double z, MasteryTier tier) {
        ServerPlayer p = player(h, x, y, z);
        BenderState s = bender(p);
        s.forceElement(Element.AIR);
        s.setTier(tier);
        return p;
    }

    /** Clears tier indices 0..count-1 directly (setup only, not the thing under test). */
    public static void clearTiers(ServerPlayer p, int count) {
        for (int i = 0; i < count; i++) AirAccess.clearTier(p, i);
    }

    public static BlockHitResult hit(GameTestHelper h, BlockPos rel) {
        BlockPos abs = h.absolutePos(rel);
        return new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false);
    }

    public static InteractionResult use(GameTestHelper h, BlockPos rel, ServerPlayer p) {
        BlockPos abs = h.absolutePos(rel);
        return h.getLevel().getBlockState(abs).use(h.getLevel(), p, InteractionHand.MAIN_HAND, hit(h, rel));
    }

    public static void inside(GameTestHelper h, BlockPos rel, Entity e) {
        BlockPos abs = h.absolutePos(rel);
        h.getLevel().getBlockState(abs).entityInside(h.getLevel(), abs, e);
    }

    public static void stepOn(GameTestHelper h, BlockPos rel, Entity e) {
        BlockPos abs = h.absolutePos(rel);
        BlockState s = h.getLevel().getBlockState(abs);
        s.getBlock().stepOn(h.getLevel(), abs, s, e);
    }
}
```

- [ ] **Step 10: Write the GameTests**

`src/main/java/com/avatarbending/gametest/air/AirCourseGameTests.java`:

```java
package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.air.CourseKind;
import com.avatarbending.block.air.TrialCheckpointBlock;
import com.avatarbending.block.air.TrialHazardBlock;
import com.avatarbending.block.air.TrialMatBlock;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.temple.TierLadder;
import com.avatarbending.core.air.temple.TrialAttempt.Outcome;
import com.avatarbending.core.air.temple.TrialKind;
import com.avatarbending.registry.AirBlocks;
import com.avatarbending.world.air.AirAccess;
import com.avatarbending.world.air.AirTrialTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirCourseGameTests {
    private static final BlockPos START = new BlockPos(1, 1, 1);
    private static final BlockPos FINISH = new BlockPos(12, 1, 1);

    private AirCourseGameTests() {}

    private static BlockState mat(CourseKind kind, TrialMatBlock.Role role) {
        return AirBlocks.TRIAL_MAT.get().defaultBlockState().setValue(TrialMatBlock.KIND, kind)
                .setValue(TrialMatBlock.ROLE, role);
    }

    private static BlockState marker(TrialCheckpointBlock.Marker m, int index) {
        return AirBlocks.TRIAL_CHECKPOINT.get().defaultBlockState()
                .setValue(TrialCheckpointBlock.MARKER, m).setValue(TrialCheckpointBlock.INDEX, index);
    }

    private static BlockState hazard(TrialHazardBlock.Hazard hz) {
        return AirBlocks.TRIAL_HAZARD.get().defaultBlockState().setValue(TrialHazardBlock.HAZARD, hz);
    }

    @GameTest(template = "empty")
    public static void sandbagContactEndsTheObstacleRun(GameTestHelper h) {
        AirTestKit.floor(h);
        h.setBlock(START, mat(CourseKind.OBSTACLE, TrialMatBlock.Role.START));
        h.setBlock(new BlockPos(5, 1, 1), hazard(TrialHazardBlock.Hazard.SANDBAG));
        ServerPlayer p = AirTestKit.airbender(h, 1.5, 1, 1.5, MasteryTier.NOVICE);

        AirTestKit.use(h, START, p);
        h.assertTrue(AirTrialTracker.active(p).isPresent(), "the start mat must begin an obstacle attempt");
        AirTestKit.inside(h, new BlockPos(5, 1, 1), p);

        h.assertTrue(AirTrialTracker.active(p).isEmpty(), "touching a sand bag must end the attempt");
        h.assertTrue(AirTrialTracker.lastOutcome(p).orElse(null) == Outcome.FAILED_CONTACT,
                "the outcome must be FAILED_CONTACT, got " + AirTrialTracker.lastOutcome(p));
        h.assertFalse(AirAccess.isTierCleared(p, TierLadder.index(TrialKind.OBSTACLE_COURSE, 0)),
                "a failed run clears nothing");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void reachingTheFinishMatClearsTheTier(GameTestHelper h) {
        AirTestKit.floor(h);
        h.setBlock(START, mat(CourseKind.OBSTACLE, TrialMatBlock.Role.START));
        h.setBlock(FINISH, mat(CourseKind.OBSTACLE, TrialMatBlock.Role.FINISH));
        ServerPlayer p = AirTestKit.airbender(h, 1.5, 1, 1.5, MasteryTier.NOVICE);

        AirTestKit.use(h, START, p);
        AirTestKit.inside(h, FINISH, p);

        h.assertTrue(AirTrialTracker.lastOutcome(p).orElse(null) == Outcome.PASSED, "finish in time must pass");
        h.assertTrue(AirAccess.isTierCleared(p, TierLadder.index(TrialKind.OBSTACLE_COURSE, 0)),
                "obstacle course level 1 must be recorded in AirData");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void sixClearedTiersMakeAnAdept(GameTestHelper h) {
        AirTestKit.floor(h);
        h.setBlock(START, mat(CourseKind.OBSTACLE, TrialMatBlock.Role.START));
        h.setBlock(FINISH, mat(CourseKind.OBSTACLE, TrialMatBlock.Role.FINISH));
        ServerPlayer p = AirTestKit.airbender(h, 1.5, 1, 1.5, MasteryTier.NOVICE);
        AirTestKit.clearTiers(p, 5); // gates 1-4, pole field 1

        AirTestKit.use(h, START, p);
        AirTestKit.inside(h, FINISH, p);

        h.assertTrue(AirAccess.clearedTierCount(p) == 6, "six tiers cleared");
        h.assertTrue(AirTestKit.bender(p).getTier() == MasteryTier.ADEPT, "R-ADEPT: 6 tiers promote to Adept");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void barredPlayersCannotBeginAndRunningTrialsPause(GameTestHelper h) {
        AirTestKit.floor(h);
        h.setBlock(START, mat(CourseKind.OBSTACLE, TrialMatBlock.Role.START));
        ServerPlayer barred = AirTestKit.airbender(h, 1.5, 1, 1.5, MasteryTier.NOVICE);
        AirAccess.setBarred(barred, true);
        AirTestKit.use(h, START, barred);
        h.assertTrue(AirTrialTracker.active(barred).isEmpty(), "spec 8: the ladder pauses for the barred");

        ServerPlayer later = AirTestKit.airbender(h, 1.5, 1, 1.5, MasteryTier.NOVICE);
        AirTestKit.use(h, START, later);
        h.assertTrue(AirTrialTracker.active(later).isPresent(), "setup: attempt running");
        AirAccess.setBarred(later, true);
        AirTrialTracker.tick(later);
        h.assertTrue(AirTrialTracker.lastOutcome(later).orElse(null) == Outcome.ABANDONED,
                "being barred mid-attempt sets the attempt aside");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void onlyAirbendersRunCourses(GameTestHelper h) {
        AirTestKit.floor(h);
        h.setBlock(START, mat(CourseKind.OBSTACLE, TrialMatBlock.Role.START));
        ServerPlayer fire = AirTestKit.player(h, 1.5, 1, 1.5);
        AirTestKit.bender(fire).forceElement(Element.FIRE);
        ServerPlayer none = AirTestKit.player(h, 1.5, 1, 1.5);
        AirTestKit.use(h, START, fire);
        AirTestKit.use(h, START, none);
        h.assertTrue(AirTrialTracker.active(fire).isEmpty(), "a firebender cannot run the obstacle course");
        h.assertTrue(AirTrialTracker.active(none).isEmpty(), "a non-bender may only attempt the gates");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void poleFieldCountsDistinctCapsAndTheGroundFails(GameTestHelper h) {
        AirTestKit.floor(h);
        h.setBlock(START, mat(CourseKind.POLE_FIELD, TrialMatBlock.Role.START));
        for (int i = 0; i < 6; i++) h.setBlock(new BlockPos(3 + i, 3, 3), marker(TrialCheckpointBlock.Marker.POLE_CAP, i));
        h.setBlock(new BlockPos(3, 1, 6), hazard(TrialHazardBlock.Hazard.POLE_GROUND));

        ServerPlayer p = AirTestKit.airbender(h, 1.5, 1, 1.5, MasteryTier.NOVICE);
        AirTestKit.use(h, START, p);
        AirTestKit.stepOn(h, new BlockPos(3, 3, 3), p);
        AirTestKit.stepOn(h, new BlockPos(3, 3, 3), p); // same cap twice
        h.assertTrue(AirTrialTracker.active(p).map(a -> a.progress()).orElse(-1) == 1, "the same cap counts once");
        for (int i = 1; i < 6; i++) AirTestKit.stepOn(h, new BlockPos(3 + i, 3, 3), p);
        h.assertTrue(AirTrialTracker.lastOutcome(p).orElse(null) == Outcome.PASSED, "six distinct caps pass level 1");

        ServerPlayer faller = AirTestKit.airbender(h, 1.5, 1, 1.5, MasteryTier.NOVICE);
        AirTestKit.use(h, START, faller);
        AirTestKit.stepOn(h, new BlockPos(3, 1, 6), faller);
        h.assertTrue(AirTrialTracker.lastOutcome(faller).orElse(null) == Outcome.FAILED_CONTACT,
                "touching the pole-field floor fails");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void windHallwayRingsNeedTheGlider(GameTestHelper h) {
        AirTestKit.floor(h);
        h.setBlock(START, mat(CourseKind.GLIDE, TrialMatBlock.Role.START));
        for (int i = 0; i < 4; i++) h.setBlock(new BlockPos(3 + 2 * i, 2, 5), marker(TrialCheckpointBlock.Marker.WIND_RING, i));

        ServerPlayer walker = AirTestKit.airbender(h, 1.5, 1, 1.5, MasteryTier.NOVICE);
        AirTestKit.use(h, START, walker);
        AirTestKit.inside(h, new BlockPos(3, 2, 5), walker);
        h.assertTrue(AirTrialTracker.lastOutcome(walker).orElse(null) == Outcome.FAILED_CONTACT,
                "running through the rings is not gliding them");

        ServerPlayer glider = AirTestKit.airbender(h, 1.5, 1, 1.5, MasteryTier.NOVICE);
        AirAccess.setGliding(glider, true);
        AirTestKit.use(h, START, glider);
        for (int i = 0; i < 4; i++) AirTestKit.inside(h, new BlockPos(3 + 2 * i, 2, 5), glider);
        h.assertTrue(AirTrialTracker.lastOutcome(glider).orElse(null) == Outcome.PASSED,
                "four rings in order on the glider pass level 1");
        h.assertTrue(AirAccess.isTierCleared(glider, TierLadder.index(TrialKind.WIND_HALLWAY_GLIDE, 0)), "tier recorded");
        h.succeed();
    }
}
```

- [ ] **Step 11: Build and run the GameTests**

Run: `HEAVY build --console=plain` → BUILD SUCCESSFUL (all JUnit tests pass).
Run: `HEAVY runGameTestServer --console=plain` → every test passes, including the 7 new
`AirCourseGameTests` and the existing Fire Fists / Scroll suites.

- [ ] **Step 12: Break it**

1. `TrialHazardBlock.entityInside`: comment out the `AirTrialTracker.onContact(...)` line →
   `sandbagContactEndsTheObstacleRun` fails.
2. `AirTrialTracker.recordPass`: delete the `state.setTier(TierLadder.rankAfter(...))` line →
   `sixClearedTiersMakeAnAdept` fails.
3. `AirTrialTracker.begin`: change `if (barred || level < 0)` to `if (level < 0)` →
   `barredPlayersCannotBeginAndRunningTrialsPause` fails.
4. `AirTrialTracker.onCheckpoint`: delete the gliding check → `windHallwayRingsNeedTheGlider`
   fails.

Restore each; re-run green. Record the four red/green pairs.

- [ ] **Step 13: Commit**

```bash
git add src/main/java/com/avatarbending/world/air src/main/java/com/avatarbending/block/air \
        src/main/java/com/avatarbending/registry/AirBlocks.java \
        src/main/java/com/avatarbending/gametest/air \
        build_scripts/air/generate_air_textures.py \
        src/main/resources/assets/avatarbending/blockstates/trial_mat.json \
        src/main/resources/assets/avatarbending/blockstates/trial_hazard.json \
        src/main/resources/assets/avatarbending/blockstates/trial_checkpoint.json \
        src/main/resources/assets/avatarbending/blockstates/air_ambience.json \
        src/main/resources/assets/avatarbending/models/block/trial_mat_start.json \
        src/main/resources/assets/avatarbending/models/block/trial_mat_finish.json \
        src/main/resources/assets/avatarbending/models/block/sandbag.json \
        src/main/resources/assets/avatarbending/models/block/pole_ground.json \
        src/main/resources/assets/avatarbending/models/block/pole_cap.json \
        src/main/resources/assets/avatarbending/models/block/wind_ring.json \
        src/main/resources/assets/avatarbending/models/block/track_gate.json \
        src/main/resources/assets/avatarbending/models/block/air_ambience.json \
        src/main/resources/assets/avatarbending/models/item/trial_mat.json \
        src/main/resources/assets/avatarbending/models/item/trial_hazard.json \
        src/main/resources/assets/avatarbending/models/item/trial_checkpoint.json \
        src/main/resources/assets/avatarbending/models/item/air_ambience.json \
        src/main/resources/assets/avatarbending/textures/block/trial_mat_start.png \
        src/main/resources/assets/avatarbending/textures/block/trial_mat_finish.png \
        src/main/resources/assets/avatarbending/textures/block/sandbag.png \
        src/main/resources/assets/avatarbending/textures/block/pole_ground.png \
        src/main/resources/assets/avatarbending/textures/block/pole_cap_top.png \
        src/main/resources/assets/avatarbending/textures/block/pole_cap_side.png \
        src/main/resources/assets/avatarbending/textures/block/wind_ring.png \
        src/main/resources/assets/avatarbending/textures/block/track_gate.png \
        src/main/resources/assets/avatarbending/lang/en_us.json
git commit -m "feat(air-world): trial tracker, 4A adapter and course blocks for the 36-tier ladder

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---
### Task 4: Meditation mats, the Bagua Circle, and the straw-bundle exercise

Three of the nine trial kinds that are not courses. Meditation is also the Spiritual-awareness
recovery path (spec 2 passives; spec 5 Zephyr Yard), so a barred player may still meditate.

**Files:**
- Create: `src/main/java/com/avatarbending/block/air/MeditationMatBlock.java`
- Create: `src/main/java/com/avatarbending/block/air/BaguaCentreBlock.java`
- Create: `src/main/java/com/avatarbending/block/air/StrawBurnerBlock.java`
- Create: `src/main/java/com/avatarbending/block/air/StrawBundleBlock.java`
- Modify: `src/main/java/com/avatarbending/registry/AirBlocks.java` (append 4 blocks)
- Modify: `build_scripts/air/generate_air_textures.py` (insert 6 functions above `main`)
- Create: blockstates `meditation_mat, bagua_centre, straw_burner, straw_bundle`; block models
  `meditation_mat, meditation_mat_zephyr, bagua_centre, straw_burner, straw_burner_lit,
  straw_bundle, straw_bundle_burning`; item models for the 4 blocks
- Modify: `en_us.json`
- Test: `src/main/java/com/avatarbending/gametest/air/AirPracticeGameTests.java`

**Interfaces:**
- Consumes: `AirTrialTracker.begin/onPoint/onIgnited/tick`, `TempleSfx`, `AirAccess`,
  `AirBlocks.templeBlock`
- Produces: `AirBlocks.MEDITATION_MAT` (`MeditationMatBlock.ZEPHYR: BooleanProperty`),
  `AirBlocks.BAGUA_CENTRE`, `AirBlocks.STRAW_BURNER` (`LIT`), `AirBlocks.STRAW_BUNDLE`
  (`StrawBundleBlock.BURNING`); **4B hook** `StrawBurnerBlock.onAirGust(ServerLevel, BlockPos,
  ServerPlayer, Vec3 direction, boolean spiral) : boolean`; `StrawBurnerBlock.RING_RADIUS = 4`

- [ ] **Step 1: `MeditationMatBlock`**

```java
package com.avatarbending.block.air;

import com.avatarbending.core.air.temple.TrialKind;
import com.avatarbending.world.air.AirTrialTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A meditation mat (spec 4 stage 2 "meditation durations"; spec 2 "cleared by meditating").
 * Right-click and stay still. ZEPHYR marks the mats of the Hanging Temple's Zephyr Yard, whose
 * constant hum "makes it a good meditation spot" (spec 5): attachment falls twice as fast there.
 */
public class MeditationMatBlock extends Block {
    public static final BooleanProperty ZEPHYR = BooleanProperty.create("zephyr");
    public static final float ZEPHYR_RELIEF = 2f;
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 1, 16);

    public MeditationMatBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(ZEPHYR, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ZEPHYR);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
        AirTrialTracker.begin(sp, TrialKind.MEDITATION, pos, state.getValue(ZEPHYR) ? ZEPHYR_RELIEF : 1f);
        return InteractionResult.CONSUME;
    }
}
```

- [ ] **Step 2: `BaguaCentreBlock`**

```java
package com.avatarbending.block.air;

import com.avatarbending.core.air.temple.TrialKind;
import com.avatarbending.world.air.AirTrialTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The centre stone of a Bagua Circle courtyard (spec 4: canon at the Northern Air Temple, "for
 * circle-walking practice"). Right-click, then walk the ring (2..6 blocks out) around it; laps are
 * counted by net angle, so reversing direction is allowed but shuffling is not circle walking.
 */
public class BaguaCentreBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 8, 16);

    public BaguaCentreBlock(Properties properties) { super(properties); }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
        AirTrialTracker.begin(sp, TrialKind.BAGUA_CIRCLE, pos);
        return InteractionResult.CONSUME;
    }
}
```

- [ ] **Step 3: `StrawBundleBlock` and `StrawBurnerBlock`**

```java
package com.avatarbending.block.air;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A tall narrow bundle of straw ringing the exercise fire (spec 4). BURNING is the exercise's
 * failure state; it never places fire blocks or spreads (air's world edits are limited by
 * ruling R-WORLD) and burns itself out after BURN_TICKS.
 */
public class StrawBundleBlock extends Block {
    public static final BooleanProperty BURNING = BooleanProperty.create("burning");
    public static final int BURN_TICKS = 100;
    private static final VoxelShape SHAPE = Block.box(5, 0, 5, 11, 16, 11);

    public StrawBundleBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BURNING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BURNING);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    public static void ignite(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state.setValue(BURNING, true), 3);
        level.scheduleTick(pos, state.getBlock(), BURN_TICKS);
        level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5,
                12, 0.15, 0.3, 0.15, 0.01);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(BURNING)) level.setBlock(pos, state.setValue(BURNING, false), 3);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(BURNING)) {
            level.addParticle(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 0, 0.02, 0);
            level.addParticle(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 0, 0.04, 0);
        }
    }
}
```

```java
package com.avatarbending.block.air;

import com.avatarbending.core.air.temple.TrialKind;
import com.avatarbending.world.air.AirTrialTracker;
import com.avatarbending.world.air.TempleSfx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The fire at the centre of the straw-bundle exercise (spec 4, canon: developed for Fire Nation
 * Avatars). "Forceful straight-line gusts push the fire into the bundles and fail; only spiral
 * adaptation to the shifting currents works." Right-click (an airbender) to begin; Plan 4B's air
 * techniques call {@link #onAirGust} and decide whether their gust is spiral.
 */
public class StrawBurnerBlock extends Block {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final int RING_RADIUS = 4;
    public static final int RELIGHT_TICKS = 60;

    public StrawBurnerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
        AirTrialTracker.begin(sp, TrialKind.STRAW_BUNDLE, pos);
        return InteractionResult.CONSUME;
    }

    /** 4B hook. Returns true when this burner consumed the gust. */
    public static boolean onAirGust(ServerLevel level, BlockPos pos, ServerPlayer bender, Vec3 direction, boolean spiral) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof StrawBurnerBlock) || !state.getValue(LIT)) return false;
        if (spiral) {
            level.setBlock(pos, state.setValue(LIT, false), 3);
            level.scheduleTick(pos, state.getBlock(), RELIGHT_TICKS);
            level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                    16, 0.4, 0.3, 0.4, 0.02);
            TempleSfx.play(level, pos, TempleSfx.Moment.STRAW_EXTINGUISH);
            AirTrialTracker.onPoint(bender, TrialKind.STRAW_BUNDLE);
            return true;
        }
        BlockPos bundle = bundleDownwind(level, pos, direction);
        if (bundle != null) StrawBundleBlock.ignite(level, bundle, level.getBlockState(bundle));
        TempleSfx.play(level, pos, TempleSfx.Moment.STRAW_IGNITE);
        AirTrialTracker.onIgnited(bender);
        return true;
    }

    /** The bundle best aligned with the gust's direction -- where a straight gust drives the fire. */
    private static BlockPos bundleDownwind(ServerLevel level, BlockPos burner, Vec3 direction) {
        Vec3 dir = direction.lengthSqr() < 1.0e-6 ? new Vec3(1, 0, 0) : direction.normalize();
        BlockPos best = null;
        double bestDot = -2;
        for (BlockPos p : BlockPos.betweenClosed(burner.offset(-RING_RADIUS, 0, -RING_RADIUS),
                burner.offset(RING_RADIUS, 1, RING_RADIUS))) {
            BlockState s = level.getBlockState(p);
            if (!(s.getBlock() instanceof StrawBundleBlock) || s.getValue(StrawBundleBlock.BURNING)) continue;
            Vec3 to = new Vec3(p.getX() - burner.getX(), 0, p.getZ() - burner.getZ());
            if (to.lengthSqr() < 1.0e-6) continue;
            double dot = to.normalize().dot(new Vec3(dir.x, 0, dir.z).normalize());
            if (dot > bestDot) { bestDot = dot; best = p.immutable(); }
        }
        return best;
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) level.setBlock(pos, state.setValue(LIT, true), 3); // the next fire
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIT)) {
            level.addParticle(ParticleTypes.FLAME, pos.getX() + 0.3 + random.nextDouble() * 0.4,
                    pos.getY() + 1.0, pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0, 0.03, 0);
        }
    }
}
```

`Vec3.dot`, `Vec3.lengthSqr`, `Vec3.normalize` are verified (API table).

- [ ] **Step 4: Register (append to `AirBlocks`)**

```java
    public static final RegistryObject<Block> MEDITATION_MAT = templeBlock("meditation_mat",
            () -> new MeditationMatBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE)
                    .strength(0.8f).sound(SoundType.WOOL).noOcclusion()));
    public static final RegistryObject<Block> BAGUA_CENTRE = templeBlock("bagua_centre",
            () -> new BaguaCentreBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                    .strength(2.0f, 6.0f).sound(SoundType.STONE)));
    public static final RegistryObject<Block> STRAW_BURNER = templeBlock("straw_burner",
            () -> new StrawBurnerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                    .strength(2.0f, 6.0f).sound(SoundType.STONE)
                    .lightLevel(s -> s.getValue(StrawBurnerBlock.LIT) ? 12 : 0)));
    public static final RegistryObject<Block> STRAW_BUNDLE = templeBlock("straw_bundle",
            () -> new StrawBundleBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW)
                    .strength(0.5f).sound(SoundType.GRASS).noOcclusion()
                    .lightLevel(s -> s.getValue(StrawBundleBlock.BURNING) ? 10 : 0)));
```

- [ ] **Step 5: Textures — insert above `def main()` in `generate_air_textures.py`**

```python
@texture('block/meditation_mat')
def meditation_mat():
    img = woven(ORANGE, ORANGE_DARK)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 15, 15], outline=YELLOW)
    return img


@texture('block/meditation_mat_zephyr')
def meditation_mat_zephyr():
    img = woven(SKY, SKY_DARK)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 15, 15], outline=YELLOW)
    return img


@texture('block/bagua_centre')
def bagua_centre():
    """The eight trigrams around a centre: three stacked bars on each of eight sides."""
    img = Image.new('RGBA', (16, 16), STONE)
    d = ImageDraw.Draw(img)
    for k in range(8):
        a = k * math.pi / 4
        for j in range(3):
            r = 5 + j * 1.2
            x, y = 8 + r * math.cos(a), 8 + r * math.sin(a)
            d.point((x, y), fill=STONE_DARK if (k + j) % 2 else BROWN_DARK)
    d.ellipse([6, 6, 9, 9], fill=BROWN_DARK)
    return img


@texture('block/straw_burner_side')
def straw_burner_side():
    img = Image.new('RGBA', (16, 16), STONE_DARK)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 15, 2], fill=STONE)
    return img


@texture('block/straw_burner_top_lit')
def straw_burner_top_lit():
    img = Image.new('RGBA', (16, 16), (60, 40, 30, 255))
    d = ImageDraw.Draw(img)
    d.ellipse([3, 3, 12, 12], fill=(240, 150, 40, 255))
    d.ellipse([6, 6, 9, 9], fill=(255, 230, 140, 255))
    return img


@texture('block/straw_burner_top')
def straw_burner_top():
    img = Image.new('RGBA', (16, 16), (60, 40, 30, 255))
    ImageDraw.Draw(img).ellipse([3, 3, 12, 12], fill=(40, 34, 30, 255))
    return img


@texture('block/straw_bundle')
def straw_bundle():
    img = Image.new('RGBA', (16, 16), (214, 186, 96, 255))
    px = img.load()
    for x in range(16):
        for y in range(16):
            if (x * 3 + y) % 5 == 0:
                px[x, y] = (178, 150, 70, 255)
    for x in range(16):
        px[x, 5] = BROWN_DARK  # binding
        px[x, 11] = BROWN_DARK
    return img


@texture('block/straw_bundle_burning')
def straw_bundle_burning():
    img = Image.new('RGBA', (16, 16), (70, 50, 34, 255))
    px = img.load()
    for x in range(16):
        for y in range(8):
            if (x + y) % 3 == 0:
                px[x, y] = (230, 120, 30, 255)
    return img
```

Run `python build_scripts/air/generate_air_textures.py` → `wrote 16 textures ...`.

- [ ] **Step 6: Blockstates and models**

`blockstates/meditation_mat.json`:
```json
{ "variants": {
  "zephyr=false": { "model": "avatarbending:block/meditation_mat" },
  "zephyr=true":  { "model": "avatarbending:block/meditation_mat_zephyr" } } }
```
`models/block/meditation_mat.json`: `{ "parent": "minecraft:block/carpet", "textures": { "wool": "avatarbending:block/meditation_mat" } }`
(and `meditation_mat_zephyr.json` with the zephyr texture).
`blockstates/bagua_centre.json`: `{ "variants": { "": { "model": "avatarbending:block/bagua_centre" } } }`
`models/block/bagua_centre.json`:
```json
{ "parent": "minecraft:block/slab",
  "textures": { "bottom": "minecraft:block/polished_andesite", "top": "avatarbending:block/bagua_centre",
                "side": "minecraft:block/polished_andesite" } }
```
`blockstates/straw_burner.json`:
```json
{ "variants": {
  "lit=false": { "model": "avatarbending:block/straw_burner" },
  "lit=true":  { "model": "avatarbending:block/straw_burner_lit" } } }
```
`models/block/straw_burner.json`:
```json
{ "parent": "minecraft:block/cube_bottom_top",
  "textures": { "top": "avatarbending:block/straw_burner_top", "bottom": "avatarbending:block/straw_burner_side",
                "side": "avatarbending:block/straw_burner_side" } }
```
(`straw_burner_lit.json` identical with `"top": "avatarbending:block/straw_burner_top_lit"`.)
`blockstates/straw_bundle.json`:
```json
{ "variants": {
  "burning=false": { "model": "avatarbending:block/straw_bundle" },
  "burning=true":  { "model": "avatarbending:block/straw_bundle_burning" } } }
```
`models/block/straw_bundle.json` (`straw_bundle_burning.json` identical with the burning texture):
```json
{ "render_type": "minecraft:cutout",
  "textures": { "s": "avatarbending:block/straw_bundle", "particle": "avatarbending:block/straw_bundle" },
  "elements": [ { "from": [5, 0, 5], "to": [11, 16, 11], "faces": {
      "north": {"texture": "#s"}, "south": {"texture": "#s"}, "east": {"texture": "#s"},
      "west": {"texture": "#s"}, "up": {"texture": "#s"}, "down": {"texture": "#s"} } } ] }
```
Item models: `meditation_mat`, `bagua_centre`, `straw_burner`, `straw_bundle` each
`{ "parent": "avatarbending:block/<same>" }`.

- [ ] **Step 7: Lang (append to the air-world block)**

```json
"block.avatarbending.meditation_mat": "Meditation Mat",
"block.avatarbending.bagua_centre": "Bagua Circle Centre Stone",
"block.avatarbending.straw_burner": "Straw-Bundle Exercise Fire",
"block.avatarbending.straw_bundle": "Straw Bundle"
```

- [ ] **Step 8: GameTests**

`src/main/java/com/avatarbending/gametest/air/AirPracticeGameTests.java`:

```java
package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.air.StrawBundleBlock;
import com.avatarbending.block.air.StrawBurnerBlock;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.temple.TierLadder;
import com.avatarbending.core.air.temple.TrialAttempt.Outcome;
import com.avatarbending.core.air.temple.TrialKind;
import com.avatarbending.registry.AirBlocks;
import com.avatarbending.world.air.AirAccess;
import com.avatarbending.world.air.AirTrialTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirPracticeGameTests {
    private static final BlockPos MAT = new BlockPos(3, 1, 3);
    private static final BlockPos CENTRE = new BlockPos(8, 1, 6);
    private static final BlockPos BURNER = new BlockPos(8, 1, 6);

    private AirPracticeGameTests() {}

    @GameTest(template = "empty", timeoutTicks = 1400)
    public static void stillMeditationPassesAfterItsDuration(GameTestHelper h) {
        AirTestKit.floor(h);
        h.setBlock(MAT, AirBlocks.MEDITATION_MAT.get());
        ServerPlayer p = AirTestKit.airbender(h, 3.5, 1.0625, 3.5, MasteryTier.NOVICE);
        AirTestKit.use(h, MAT, p);
        h.onEachTick(() -> AirTrialTracker.tick(p));
        h.runAtTickTime(1230, () -> {
            h.assertTrue(AirTrialTracker.lastOutcome(p).orElse(null) == Outcome.PASSED,
                    "sixty still seconds pass meditation level 1, got " + AirTrialTracker.lastOutcome(p));
            h.assertTrue(AirAccess.isTierCleared(p, TierLadder.index(TrialKind.MEDITATION, 0)), "tier recorded");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void movingBreaksMeditation(GameTestHelper h) {
        AirTestKit.floor(h);
        h.setBlock(MAT, AirBlocks.MEDITATION_MAT.get());
        ServerPlayer p = AirTestKit.airbender(h, 3.5, 1.0625, 3.5, MasteryTier.NOVICE);
        AirTestKit.use(h, MAT, p);
        var abs = h.absoluteVec(new Vec3(6.5, 1, 3.5));
        p.moveTo(abs.x, abs.y, abs.z, 0f, 0f);
        AirTrialTracker.tick(p);
        h.assertTrue(AirTrialTracker.lastOutcome(p).orElse(null) == Outcome.FAILED_MOVED, "standing up ends it");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void barredAirbendersMayStillMeditate(GameTestHelper h) {
        AirTestKit.floor(h);
        h.setBlock(MAT, AirBlocks.MEDITATION_MAT.get());
        ServerPlayer p = AirTestKit.airbender(h, 3.5, 1.0625, 3.5, MasteryTier.NOVICE);
        AirAccess.setBarred(p, true);
        AirTestKit.use(h, MAT, p);
        h.assertTrue(AirTrialTracker.active(p).isPresent(),
                "spec 8: restoration is canon-shaped -- meditation stays open to the barred");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void threeBaguaLapsPassAndStrayingFails(GameTestHelper h) {
        AirTestKit.floor(h);
        h.setBlock(CENTRE, AirBlocks.BAGUA_CENTRE.get());
        ServerPlayer walker = AirTestKit.airbender(h, 8.5, 1, 6.5, MasteryTier.NOVICE);
        AirTestKit.use(h, CENTRE, walker);
        for (int i = 0; i <= 48 && AirTrialTracker.active(walker).isPresent(); i++) {
            double a = i * Math.PI / 8;
            var abs = h.absoluteVec(new Vec3(8.5 + 4 * Math.cos(a), 1, 6.5 + 4 * Math.sin(a)));
            walker.moveTo(abs.x, abs.y, abs.z, 0f, 0f);
            AirTrialTracker.tick(walker);
        }
        h.assertTrue(AirTrialTracker.lastOutcome(walker).orElse(null) == Outcome.PASSED, "three laps pass level 1");

        ServerPlayer stray = AirTestKit.airbender(h, 8.5, 1, 6.5, MasteryTier.NOVICE);
        AirTestKit.use(h, CENTRE, stray);
        var far = h.absoluteVec(new Vec3(8.5 + 7.5, 1, 6.5));
        stray.moveTo(far.x, far.y, far.z, 0f, 0f);
        AirTrialTracker.tick(stray);
        h.assertTrue(AirTrialTracker.lastOutcome(stray).orElse(null) == Outcome.FAILED_STRAYED, "leaving the ring fails");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void spiralGustPutsOutTheFire(GameTestHelper h) {
        AirTestKit.floor(h);
        h.setBlock(BURNER, AirBlocks.STRAW_BURNER.get());
        h.setBlock(BURNER.east(3), AirBlocks.STRAW_BUNDLE.get());
        ServerPlayer p = AirTestKit.airbender(h, 3.5, 1, 6.5, MasteryTier.NOVICE);
        AirTestKit.use(h, BURNER, p);

        boolean consumed = StrawBurnerBlock.onAirGust(h.getLevel(), h.absolutePos(BURNER), p, new Vec3(1, 0, 0), true);

        h.assertTrue(consumed, "a lit burner consumes the gust");
        h.assertFalse(h.getBlockState(BURNER).getValue(StrawBurnerBlock.LIT), "the fire is out");
        h.assertFalse(h.getBlockState(BURNER.east(3)).getValue(StrawBundleBlock.BURNING), "and no straw caught");
        h.assertTrue(AirTrialTracker.lastOutcome(p).orElse(null) == Outcome.PASSED, "one fire passes level 1");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void straightGustDrivesTheFireIntoTheStraw(GameTestHelper h) {
        AirTestKit.floor(h);
        h.setBlock(BURNER, AirBlocks.STRAW_BURNER.get());
        h.setBlock(BURNER.east(3), AirBlocks.STRAW_BUNDLE.get());
        h.setBlock(BURNER.west(3), AirBlocks.STRAW_BUNDLE.get());
        ServerPlayer p = AirTestKit.airbender(h, 3.5, 1, 6.5, MasteryTier.NOVICE);
        AirTestKit.use(h, BURNER, p);

        StrawBurnerBlock.onAirGust(h.getLevel(), h.absolutePos(BURNER), p, new Vec3(1, 0, 0), false);

        h.assertTrue(h.getBlockState(BURNER.east(3)).getValue(StrawBundleBlock.BURNING),
                "a straight gust eastward ignites the eastern bundle");
        h.assertFalse(h.getBlockState(BURNER.west(3)).getValue(StrawBundleBlock.BURNING), "not the one upwind");
        h.assertTrue(AirTrialTracker.lastOutcome(p).orElse(null) == Outcome.FAILED_IGNITED, "the exercise fails");
        h.succeed();
    }
}
```

- [ ] **Step 9: Build and run**

`HEAVY build --console=plain` → BUILD SUCCESSFUL. `HEAVY runGameTestServer --console=plain` →
all pass (6 new).

- [ ] **Step 10: Break it**

1. `AirTrialTracker.tick`, MEDITATION branch: delete the drift check → `movingBreaksMeditation` fails.
2. `AirTrialTracker.begin`: change `if (kind != TrialKind.MEDITATION)` to `if (true)` →
   `barredAirbendersMayStillMeditate` fails.
3. `StrawBurnerBlock.onAirGust`: invert `if (spiral)` → both straw tests fail.
4. `TrialAttempt.circle` (Task 2 file): change `BAGUA_OUTER` to `100.0` → `threeBaguaLapsPassAndStrayingFails` fails.

Restore; green. Record.

- [ ] **Step 11: Commit**

```bash
git add src/main/java/com/avatarbending/block/air/MeditationMatBlock.java \
        src/main/java/com/avatarbending/block/air/BaguaCentreBlock.java \
        src/main/java/com/avatarbending/block/air/StrawBurnerBlock.java \
        src/main/java/com/avatarbending/block/air/StrawBundleBlock.java \
        src/main/java/com/avatarbending/registry/AirBlocks.java \
        src/main/java/com/avatarbending/gametest/air/AirPracticeGameTests.java \
        build_scripts/air/generate_air_textures.py \
        src/main/resources/assets/avatarbending/blockstates/meditation_mat.json \
        src/main/resources/assets/avatarbending/blockstates/bagua_centre.json \
        src/main/resources/assets/avatarbending/blockstates/straw_burner.json \
        src/main/resources/assets/avatarbending/blockstates/straw_bundle.json \
        src/main/resources/assets/avatarbending/models/block/meditation_mat.json \
        src/main/resources/assets/avatarbending/models/block/meditation_mat_zephyr.json \
        src/main/resources/assets/avatarbending/models/block/bagua_centre.json \
        src/main/resources/assets/avatarbending/models/block/straw_burner.json \
        src/main/resources/assets/avatarbending/models/block/straw_burner_lit.json \
        src/main/resources/assets/avatarbending/models/block/straw_bundle.json \
        src/main/resources/assets/avatarbending/models/block/straw_bundle_burning.json \
        src/main/resources/assets/avatarbending/models/item/meditation_mat.json \
        src/main/resources/assets/avatarbending/models/item/bagua_centre.json \
        src/main/resources/assets/avatarbending/models/item/straw_burner.json \
        src/main/resources/assets/avatarbending/models/item/straw_bundle.json \
        src/main/resources/assets/avatarbending/textures/block/meditation_mat.png \
        src/main/resources/assets/avatarbending/textures/block/meditation_mat_zephyr.png \
        src/main/resources/assets/avatarbending/textures/block/bagua_centre.png \
        src/main/resources/assets/avatarbending/textures/block/straw_burner_side.png \
        src/main/resources/assets/avatarbending/textures/block/straw_burner_top.png \
        src/main/resources/assets/avatarbending/textures/block/straw_burner_top_lit.png \
        src/main/resources/assets/avatarbending/textures/block/straw_bundle.png \
        src/main/resources/assets/avatarbending/textures/block/straw_bundle_burning.png \
        src/main/resources/assets/avatarbending/lang/en_us.json
git commit -m "feat(air-world): meditation mats, Bagua Circle and the straw-bundle exercise

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 5: The airbending gates — spinning panels and the awakening trial

Spec 4 stage 1, canon-exact: rotating wooden panels "set spinning *by airbending*, either by a
master or by a pupil who has already completed the exercise"; pass through "without touching
any panel"; "forcing a way through means the panels hit you". Any contact ends the attempt; a
clean pass is the awakening trial (master spec 8). Ruling R-NPC: the course's start mat stands in
for the master who spins the gates for a pupil.

**Files:**
- Create: `src/main/java/com/avatarbending/block/air/entity/SpinningBoard.java`
- Create: `src/main/java/com/avatarbending/block/air/entity/GatePanelBlockEntity.java`
- Create: `src/main/java/com/avatarbending/block/air/GatePanelBlock.java`
- Create: `src/main/java/com/avatarbending/world/air/GateCourse.java`
- Create: `src/main/java/com/avatarbending/registry/AirBlockEntities.java`
- Create: `src/main/java/com/avatarbending/client/air/AirQuads.java`
- Create: `src/main/java/com/avatarbending/client/air/SpinningBoardRenderer.java`
- Create: `src/main/java/com/avatarbending/client/air/AirClientSetup.java`
- Modify: `src/main/java/com/avatarbending/block/air/TrialMatBlock.java` (spin on a GATES start)
- Modify: `src/main/java/com/avatarbending/registry/AirBlocks.java` (append `GATE_PANEL`)
- Modify: `src/main/java/com/avatarbending/AvatarBending.java` (one register line)
- Modify: `build_scripts/air/generate_air_textures.py` (2 functions)
- Create: `blockstates/gate_panel.json`, `models/block/gate_panel_post.json`, `models/item/gate_panel.json`
- Modify: `en_us.json`
- Test: `src/main/java/com/avatarbending/gametest/air/AirGatesGameTests.java`

**Interfaces:**
- Consumes: `GateSweep`, `TrialParams`, `AirTrialTracker.onContact/active`, `AirAccess`,
  `TempleSfx`, `BenderState.chi()`
- Produces:
  - `SpinningBoard { float renderAngle(float partialTick); float boardHalfWidth(); float boardHeight(); float boardBaseY(); ResourceLocation boardTexture(); }`
  - `GatePanelBlockEntity`: `spin(float speed, int ticks)`, `isSpinning()`, `angle()`,
    `advance()`, `strikeAll(List<? extends LivingEntity>)`, `AABB sweepBox()`,
    `static serverTick(...)`, `static clientTick(...)`
  - **4B hook** `GatePanelBlock.spinByAirbending(ServerLevel, BlockPos, ServerPlayer, float power) : boolean`
  - `GateCourse.spinAround(ServerLevel, BlockPos centre, float speed, int ticks) : int`
  - `AirBlockEntities.BLOCK_ENTITIES`, `AirBlockEntities.GATE_PANEL`
  - `AirQuads.box(VertexConsumer, PoseStack.Pose, x0,y0,z0,x1,y1,z1, r,g,b,a, light, overlay)` (client)
  - `AirClientSetup` (client, MOD bus) — later tasks append renderer lines

- [ ] **Step 1: `SpinningBoard`**

```java
package com.avatarbending.block.air.entity;

import net.minecraft.resources.ResourceLocation;

/** A block entity whose flat board turns about the block's vertical axis (gate panels, the
 *  airball goal). Read by the client renderer; no client types here. */
public interface SpinningBoard {
    /** Radians, board direction (cos a, sin a) in world x/z, interpolated for rendering. */
    float renderAngle(float partialTick);

    float boardHalfWidth();

    float boardHeight();

    /** Height of the board's bottom edge above the block's origin. */
    float boardBaseY();

    ResourceLocation boardTexture();
}
```

- [ ] **Step 2: `GatePanelBlockEntity`**

```java
package com.avatarbending.block.air.entity;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.air.temple.GateSweep;
import com.avatarbending.core.air.temple.TrialKind;
import com.avatarbending.registry.AirBlockEntities;
import com.avatarbending.world.air.AirTrialTracker;
import com.avatarbending.world.air.TempleSfx;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * One gate panel: a 2.5-wide, 3-tall wooden board turning about the hub block (spec 4 stage 1;
 * ruling R-GATEGEOM). The angle advances identically on both sides once the spin parameters
 * are synced, so the client renders the same board the server sweeps. Contact is analytic
 * (GateSweep), checked server-side every tick against nearby living entities.
 */
public class GatePanelBlockEntity extends BlockEntity implements SpinningBoard {
    private static final ResourceLocation BOARD = new ResourceLocation(AvatarBending.MODID, "textures/block/gate_panel_board.png");
    private static final int STRIKE_COOLDOWN = 10;

    private float angle;
    private float prevAngle;
    private float speed;
    private int direction;
    private int spinTicks;
    private final Map<Integer, Long> lastStrike = new HashMap<>();

    public GatePanelBlockEntity(BlockPos pos, BlockState state) {
        super(AirBlockEntities.GATE_PANEL.get(), pos, state);
        this.angle = (float) GateSweep.phaseFor(pos.getX(), pos.getZ());
        this.prevAngle = angle;
        this.direction = GateSweep.directionFor(pos.getX(), pos.getZ());
    }

    public void spin(float newSpeed, int ticks) {
        speed = Float.isFinite(newSpeed) ? Math.max(0f, Math.min(0.5f, newSpeed)) : 0f;
        spinTicks = Math.max(0, Math.min(20 * 60 * 5, ticks));
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    public boolean isSpinning() { return spinTicks > 0 && speed > 0f; }

    public float angle() { return angle; }

    public void advance() {
        prevAngle = angle;
        if (spinTicks > 0) {
            angle += direction * speed;
            spinTicks--;
            if (angle > Math.PI * 2) { angle -= (float) (Math.PI * 2); prevAngle -= (float) (Math.PI * 2); }
            if (angle < 0) { angle += (float) (Math.PI * 2); prevAngle += (float) (Math.PI * 2); }
        }
    }

    public AABB sweepBox() {
        return new AABB(worldPosition).inflate(GateSweep.HALF_WIDTH + 0.5, 0, GateSweep.HALF_WIDTH + 0.5)
                .expandTowards(0, GateSweep.BOARD_HEIGHT - 1, 0);
    }

    /** "Forcing a way through means the panels hit you" -- idle boards push too (R-GATEGEOM). */
    public void strikeAll(List<? extends LivingEntity> candidates) {
        if (level == null || level.isClientSide()) return;
        double hx = worldPosition.getX() + 0.5, hz = worldPosition.getZ() + 0.5;
        double base = worldPosition.getY();
        long now = level.getGameTime();
        for (LivingEntity e : candidates) {
            if (e.getY() >= base + GateSweep.BOARD_HEIGHT || e.getY() + e.getBbHeight() <= base) continue;
            if (!GateSweep.hits(hx, hz, angle, e.getX(), e.getZ(), e.getBbWidth() / 2.0)) continue;
            Long last = lastStrike.get(e.getId());
            if (last != null && now - last < STRIKE_COOLDOWN) continue;
            lastStrike.put(e.getId(), now);
            e.knockback(0.6, hx - e.getX(), hz - e.getZ());
            e.hurtMarked = true;
            TempleSfx.play(level, worldPosition, TempleSfx.Moment.GATE_STRIKE);
            if (e instanceof ServerPlayer sp) AirTrialTracker.onContact(sp, TrialKind.GATES);
        }
        if (lastStrike.size() > 64) lastStrike.clear();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, GatePanelBlockEntity be) {
        be.advance();
        be.strikeAll(level.getEntitiesOfClass(LivingEntity.class, be.sweepBox()));
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, GatePanelBlockEntity be) {
        be.advance();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putFloat("Angle", angle);
        tag.putFloat("Speed", speed);
        tag.putInt("SpinTicks", spinTicks);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        float a = tag.getFloat("Angle");
        angle = Float.isFinite(a) ? a : 0f;
        prevAngle = angle;
        float s = tag.getFloat("Speed");
        speed = Float.isFinite(s) ? Math.max(0f, Math.min(0.5f, s)) : 0f;
        spinTicks = Math.max(0, Math.min(20 * 60 * 5, tag.getInt("SpinTicks")));
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).inflate(GateSweep.HALF_WIDTH, 0, GateSweep.HALF_WIDTH)
                .expandTowards(0, GateSweep.BOARD_HEIGHT, 0);
    }

    // ---- SpinningBoard ----
    @Override public float renderAngle(float partial) { return prevAngle + (angle - prevAngle) * partial; }
    @Override public float boardHalfWidth() { return (float) GateSweep.HALF_WIDTH; }
    @Override public float boardHeight() { return (float) GateSweep.BOARD_HEIGHT; }
    @Override public float boardBaseY() { return 0.05f; }
    @Override public ResourceLocation boardTexture() { return BOARD; }
}
```

Note: the client angle advances on the client block-entity ticker, i.e. at 20 Hz on the client
tick (CONTROLLER_RULES rendering lesson), and is only *interpolated* per frame.

- [ ] **Step 3: `GatePanelBlock`**

```java
package com.avatarbending.block.air;

import com.avatarbending.block.air.entity.GatePanelBlockEntity;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.temple.TierLadder;
import com.avatarbending.core.air.temple.TrialKind;
import com.avatarbending.core.air.temple.TrialParams;
import com.avatarbending.registry.AirBlockEntities;
import com.avatarbending.world.air.AirAccess;
import com.avatarbending.world.air.GateCourse;
import com.avatarbending.world.air.TempleSfx;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * The hub post of one airbending-gate panel (spec 4 stage 1). Only airbending spins the gates:
 * an airbender who has passed the gates (or is Adept+) may right-click to spin the whole course
 * at a real chi cost, or Plan 4B's techniques call {@link #spinByAirbending}. A pupil's attempt
 * is spun for them by the course's start mat (ruling R-NPC).
 */
public class GatePanelBlock extends BaseEntityBlock {
    public static final float SPIN_CHI = 10f;
    public static final int PRACTICE_TICKS = 200;
    private static final VoxelShape POST = Block.box(6, 0, 6, 10, 16, 10);

    public GatePanelBlock(Properties properties) { super(properties); }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) { return POST; }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new GatePanelBlockEntity(pos, state); }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return createTickerHelper(type, AirBlockEntities.GATE_PANEL.get(), GatePanelBlockEntity::clientTick);
        }
        return createTickerHelper(type, AirBlockEntities.GATE_PANEL.get(), GatePanelBlockEntity::serverTick);
    }

    /** "set spinning ... by a master or by a pupil who has already completed the exercise". */
    public static boolean maySpin(ServerPlayer p) {
        return AirAccess.isAirbender(p)
                && (AirAccess.isTierCleared(p, TierLadder.index(TrialKind.GATES, 0))
                    || AirAccess.tier(p).allows(MasteryTier.ADEPT));
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel sl)) return InteractionResult.PASS;
        if (!maySpin(sp)) {
            sp.displayClientMessage(Component.translatable("message.avatarbending.gates.cannot_spin"), true);
            TempleSfx.play(level, pos, TempleSfx.Moment.REFUSED);
            return InteractionResult.CONSUME;
        }
        boolean paid = AirAccess.bender(sp).map(s -> s.chi().spend(SPIN_CHI)).orElse(false);
        if (!paid) {
            sp.displayClientMessage(Component.translatable("message.avatarbending.gates.no_chi"), true);
            return InteractionResult.CONSUME;
        }
        GateCourse.spinAround(sl, pos, TrialParams.of(TrialKind.GATES, 0).speed(), PRACTICE_TICKS);
        return InteractionResult.CONSUME;
    }

    /** Plan 4B hook: any air technique striking a panel spins the course (chi already paid). */
    public static boolean spinByAirbending(ServerLevel level, BlockPos pos, ServerPlayer bender, float power) {
        if (!(level.getBlockState(pos).getBlock() instanceof GatePanelBlock) || !maySpin(bender)) return false;
        float p = Float.isFinite(power) ? Math.max(0f, Math.min(1f, power)) : 0f;
        float slow = TrialParams.of(TrialKind.GATES, 0).speed();
        float fast = TrialParams.of(TrialKind.GATES, 3).speed();
        return GateCourse.spinAround(level, pos, slow + (fast - slow) * p, PRACTICE_TICKS) > 0;
    }
}
```

- [ ] **Step 4: `GateCourse`**

```java
package com.avatarbending.world.air;

import com.avatarbending.block.air.entity.GatePanelBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Spins every gate panel of one course (all panels within RADIUS of a mat or a struck panel). */
public final class GateCourse {
    public static final int RADIUS = 24;

    private GateCourse() {}

    public static int spinAround(ServerLevel level, BlockPos centre, float speed, int ticks) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(centre.offset(-RADIUS, -3, -RADIUS), centre.offset(RADIUS, 3, RADIUS))) {
            if (level.getBlockEntity(p) instanceof GatePanelBlockEntity be) {
                be.spin(speed, ticks);
                n++;
            }
        }
        if (n > 0) TempleSfx.play(level, centre, TempleSfx.Moment.GATE_SPIN);
        return n;
    }
}
```

- [ ] **Step 5: Spin the course when a gates attempt starts (`TrialMatBlock.use`)**

Replace the body of `TrialMatBlock.use` with:

```java
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (state.getValue(ROLE) != Role.START || !(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
        CourseKind kind = state.getValue(KIND);
        AirTrialTracker.BeginResult r = AirTrialTracker.begin(sp, kind.trial(), pos);
        if (kind == CourseKind.GATES && r == AirTrialTracker.BeginResult.STARTED
                && level instanceof net.minecraft.server.level.ServerLevel sl) {
            // Ruling R-NPC: the mat is the master who sets the gates spinning for the pupil.
            AirTrialTracker.active(sp).ifPresent(a -> com.avatarbending.world.air.GateCourse.spinAround(
                    sl, pos, a.params().speed(), (int) a.params().limitTicks() + 40));
        }
        return InteractionResult.CONSUME;
```

- [ ] **Step 6: `AirBlockEntities`, registration, the hook line**

```java
package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.air.entity.GatePanelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Air temple block entities (ruling R-REGISTRIES). Later tasks append. */
public final class AirBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, AvatarBending.MODID);

    public static final RegistryObject<BlockEntityType<GatePanelBlockEntity>> GATE_PANEL =
            BLOCK_ENTITIES.register("gate_panel",
                    () -> BlockEntityType.Builder.of(GatePanelBlockEntity::new, AirBlocks.GATE_PANEL.get()).build(null));

    private AirBlockEntities() {}
}
```

Append to `AirBlocks`:

```java
    public static final RegistryObject<Block> GATE_PANEL = templeBlock("gate_panel",
            () -> new GatePanelBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
                    .strength(2.0f, 6.0f).sound(SoundType.WOOD).noOcclusion()));
```

In `AvatarBending`'s constructor, after the existing `ModParticles` line, append one line:

```java
        com.avatarbending.registry.AirBlockEntities.BLOCK_ENTITIES.register(modBus);
```

- [ ] **Step 7: Client — `AirQuads`, `SpinningBoardRenderer`, `AirClientSetup`**

```java
package com.avatarbending.client.air;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Textured axis-aligned box in the entity vertex format (position, colour, uv, overlay, light, normal). */
public final class AirQuads {
    private AirQuads() {}

    public static void box(VertexConsumer vc, PoseStack.Pose pose, float x0, float y0, float z0,
                           float x1, float y1, float z1, int r, int g, int b, int a, int light, int overlay) {
        Matrix4f m = pose.pose();
        Matrix3f n = pose.normal();
        quad(vc, m, n, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0, 0, 1, r, g, b, a, light, overlay);   // south
        quad(vc, m, n, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0, 0, -1, r, g, b, a, light, overlay);  // north
        quad(vc, m, n, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1, 0, 0, r, g, b, a, light, overlay);   // east
        quad(vc, m, n, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1, 0, 0, r, g, b, a, light, overlay);  // west
        quad(vc, m, n, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0, 1, 0, r, g, b, a, light, overlay);   // up
        quad(vc, m, n, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0, -1, 0, r, g, b, a, light, overlay);  // down
    }

    public static void quad(VertexConsumer vc, Matrix4f m, Matrix3f n,
                            float ax, float ay, float az, float bx, float by, float bz,
                            float cx, float cy, float cz, float dx, float dy, float dz,
                            float nx, float ny, float nz, int r, int g, int b, int a, int light, int overlay) {
        vc.vertex(m, ax, ay, az).color(r, g, b, a).uv(0f, 1f).overlayCoords(overlay).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, bx, by, bz).color(r, g, b, a).uv(1f, 1f).overlayCoords(overlay).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, cx, cy, cz).color(r, g, b, a).uv(1f, 0f).overlayCoords(overlay).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, dx, dy, dz).color(r, g, b, a).uv(0f, 0f).overlayCoords(overlay).uv2(light).normal(n, nx, ny, nz).endVertex();
    }
}
```

```java
package com.avatarbending.client.air;

import com.avatarbending.block.air.entity.SpinningBoard;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Draws a SpinningBoard: a thin textured box along local X, turned to the entity's angle. */
public class SpinningBoardRenderer<T extends BlockEntity & SpinningBoard> implements BlockEntityRenderer<T> {
    private static final float HALF_THICKNESS = 0.0625f;

    public SpinningBoardRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(T be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, be.boardBaseY(), 0.5);
        // local +X -> world (cos a, 0, sin a): rotating about +Y by -a does exactly that
        pose.mulPose(Axis.YP.rotation(-be.renderAngle(partialTick)));
        var vc = buffers.getBuffer(RenderType.entityCutoutNoCull(be.boardTexture()));
        float hw = be.boardHalfWidth();
        AirQuads.box(vc, pose.last(), -hw, 0f, -HALF_THICKNESS, hw, be.boardHeight(), HALF_THICKNESS,
                255, 255, 255, 255, light, overlay);
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(T be) { return true; }
}
```

```java
package com.avatarbending.client.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.registry.AirBlockEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Air temple client registrations (merge-safe: its own class, not ClientSetup). */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class AirClientSetup {
    private AirClientSetup() {}

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(AirBlockEntities.GATE_PANEL.get(), SpinningBoardRenderer::new);
    }
}
```

- [ ] **Step 8: Textures, models, lang**

Insert above `main()` in `generate_air_textures.py`:

```python
@texture('block/gate_panel_board')
def gate_panel_board():
    """A lacquered wooden panel with the insignia -- the airbending gates' boards."""
    img = Image.new('RGBA', (16, 16), WOOD)
    d = ImageDraw.Draw(img)
    for y in range(0, 16, 4):
        d.line([(0, y), (15, y)], fill=WOOD_DARK)
    d.rectangle([0, 0, 15, 15], outline=BROWN_DARK)
    insignia(d, 8, 8, 4, ORANGE)
    return img


@texture('block/gate_panel_post')
def gate_panel_post():
    img = Image.new('RGBA', (16, 16), BROWN)
    d = ImageDraw.Draw(img)
    d.line([(7, 0), (7, 15)], fill=BROWN_DARK)
    return img
```

`blockstates/gate_panel.json`: `{ "variants": { "": { "model": "avatarbending:block/gate_panel_post" } } }`
`models/block/gate_panel_post.json`:
```json
{ "textures": { "t": "avatarbending:block/gate_panel_post", "particle": "avatarbending:block/gate_panel_post" },
  "elements": [ { "from": [6, 0, 6], "to": [10, 16, 10], "faces": {
      "north": {"texture": "#t"}, "south": {"texture": "#t"}, "east": {"texture": "#t"},
      "west": {"texture": "#t"}, "up": {"texture": "#t"}, "down": {"texture": "#t"} } } ] }
```
`models/item/gate_panel.json`: `{ "parent": "avatarbending:block/gate_panel_post" }`
Lang:
```json
"block.avatarbending.gate_panel": "Airbending Gate Panel",
"message.avatarbending.gates.cannot_spin": "Only one who has passed the gates may set them spinning",
"message.avatarbending.gates.no_chi": "You lack the chi to set the gates spinning"
```

- [ ] **Step 9: GameTests**

`src/main/java/com/avatarbending/gametest/air/AirGatesGameTests.java`:

```java
package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.air.CourseKind;
import com.avatarbending.block.air.GatePanelBlock;
import com.avatarbending.block.air.TrialMatBlock;
import com.avatarbending.block.air.entity.GatePanelBlockEntity;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.temple.TierLadder;
import com.avatarbending.core.air.temple.TrialAttempt.Outcome;
import com.avatarbending.core.air.temple.TrialKind;
import com.avatarbending.registry.AirBlocks;
import com.avatarbending.world.air.AirAccess;
import com.avatarbending.world.air.AirTrialTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirGatesGameTests {
    private static final BlockPos START = new BlockPos(1, 1, 6);
    private static final BlockPos FINISH = new BlockPos(14, 1, 6);
    private static final BlockPos HUB = new BlockPos(7, 1, 6);

    private AirGatesGameTests() {}

    private static void course(GameTestHelper h) {
        AirTestKit.floor(h);
        h.setBlock(START, AirBlocks.TRIAL_MAT.get().defaultBlockState()
                .setValue(TrialMatBlock.KIND, CourseKind.GATES).setValue(TrialMatBlock.ROLE, TrialMatBlock.Role.START));
        h.setBlock(FINISH, AirBlocks.TRIAL_MAT.get().defaultBlockState()
                .setValue(TrialMatBlock.KIND, CourseKind.GATES).setValue(TrialMatBlock.ROLE, TrialMatBlock.Role.FINISH));
        h.setBlock(HUB, AirBlocks.GATE_PANEL.get());
    }

    private static GatePanelBlockEntity panel(GameTestHelper h) {
        return (GatePanelBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(HUB));
    }

    /** Stand the player on the board's own line, 1 block from the hub: a guaranteed hit. */
    private static void onTheBoard(GameTestHelper h, ServerPlayer p, GatePanelBlockEntity be) {
        Vec3 at = h.absoluteVec(new Vec3(HUB.getX() + 0.5 + Math.cos(be.angle()), 1, HUB.getZ() + 0.5 + Math.sin(be.angle())));
        p.moveTo(at.x, at.y, at.z, 0f, 0f);
    }

    @GameTest(template = "empty")
    public static void anyPanelContactEndsTheAttempt(GameTestHelper h) {
        course(h);
        ServerPlayer p = AirTestKit.airbender(h, 1.5, 1, 6.5, MasteryTier.NOVICE);
        AirTestKit.use(h, START, p);
        GatePanelBlockEntity be = panel(h);
        h.assertTrue(be.isSpinning(), "starting a gates attempt sets the course spinning (R-NPC)");

        onTheBoard(h, p, be);
        be.strikeAll(List.of(p));

        h.assertTrue(AirTrialTracker.lastOutcome(p).orElse(null) == Outcome.FAILED_CONTACT,
                "spec 4: any panel contact ends the attempt, got " + AirTrialTracker.lastOutcome(p));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aCleanPassAwakensANonBender(GameTestHelper h) {
        course(h);
        ServerPlayer p = AirTestKit.player(h, 1.5, 1, 6.5);
        h.assertTrue(AirTestKit.bender(p).getElement() == Element.NONE, "setup: a non-bender");
        AirTestKit.use(h, START, p);
        GatePanelBlockEntity be = panel(h);

        // the diagonal pocket between hubs is never swept (GateSweep), so passing it is clean
        Vec3 pocket = h.absoluteVec(new Vec3(HUB.getX() + 0.5 + 1.5, 1, HUB.getZ() + 0.5 + 1.5));
        p.moveTo(pocket.x, pocket.y, pocket.z, 0f, 0f);
        for (int i = 0; i < 40; i++) { be.advance(); be.strikeAll(List.of(p)); }
        h.assertTrue(AirTrialTracker.active(p).isPresent(), "no contact yet, the attempt is still running");

        AirTestKit.inside(h, FINISH, p);

        h.assertTrue(AirTestKit.bender(p).getElement() == Element.AIR, "master spec 8: the gates awaken an airbender");
        h.assertTrue(AirTestKit.bender(p).getTier() == MasteryTier.NOVICE, "as a Novice");
        h.assertTrue(AirAccess.isTierCleared(p, TierLadder.index(TrialKind.GATES, 0)), "R-AWAKENTIER");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void onlyAPupilWhoPassedMaySpinTheGates(GameTestHelper h) {
        course(h);
        ServerPlayer fresh = AirTestKit.airbender(h, 5.5, 1, 6.5, MasteryTier.NOVICE);
        AirTestKit.use(h, HUB, fresh);
        h.assertFalse(panel(h).isSpinning(), "an airbender who has not passed the gates cannot spin them");

        ServerPlayer pupil = AirTestKit.airbender(h, 5.5, 1, 6.5, MasteryTier.NOVICE);
        AirAccess.clearTier(pupil, TierLadder.index(TrialKind.GATES, 0));
        float chiBefore = AirTestKit.bender(pupil).chi().get();
        AirTestKit.use(h, HUB, pupil);
        h.assertTrue(panel(h).isSpinning(), "a pupil who passed may spin them");
        h.assertTrue(AirTestKit.bender(pupil).chi().get() < chiBefore, "and it costs chi");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theFourBHookSpinsForAnEligibleBender(GameTestHelper h) {
        course(h);
        ServerPlayer outsider = AirTestKit.player(h, 5.5, 1, 6.5);
        AirTestKit.bender(outsider).forceElement(Element.FIRE);
        h.assertFalse(GatePanelBlock.spinByAirbending(h.getLevel(), h.absolutePos(HUB), outsider, 1f),
                "a firebender cannot spin the gates");
        ServerPlayer adept = AirTestKit.airbender(h, 5.5, 1, 6.5, MasteryTier.ADEPT);
        h.assertTrue(GatePanelBlock.spinByAirbending(h.getLevel(), h.absolutePos(HUB), adept, 1f),
                "an Adept airbender's technique spins them");
        h.assertTrue(panel(h).isSpinning(), "the panel spins");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void idleBoardsPushButFailNothing(GameTestHelper h) {
        course(h);
        ServerPlayer p = AirTestKit.airbender(h, 5.5, 1, 6.5, MasteryTier.NOVICE);
        GatePanelBlockEntity be = panel(h);
        onTheBoard(h, p, be);
        be.strikeAll(List.of(p));
        h.assertTrue(p.getDeltaMovement().horizontalDistanceSqr() > 0, "the board pushes whoever walks into it");
        h.assertTrue(AirTrialTracker.lastOutcome(p).isEmpty(), "with no attempt running nothing fails");
        h.succeed();
    }
}
```

- [ ] **Step 10: Build and run**

`HEAVY build --console=plain`; `HEAVY runGameTestServer --console=plain` → all pass (5 new).
Then `HEAVY runClient` is **not** used (no GUI); the BER is exercised only by compile + the
reviewer's later structure stills (boards are BER-drawn and appear only in game — noted in
Task 11's render step).

- [ ] **Step 11: Break it**

1. `GatePanelBlockEntity.strikeAll`: delete `AirTrialTracker.onContact(...)` →
   `anyPanelContactEndsTheAttempt` fails.
2. `AirTrialTracker.recordPass`: delete `awakened = state.awaken(Element.AIR);` →
   `aCleanPassAwakensANonBender` fails.
3. `GatePanelBlock.use`: delete the `if (!maySpin(sp))` block → `onlyAPupilWhoPassedMaySpinTheGates` fails.
4. `TrialMatBlock.use`: delete the `GateCourse.spinAround` call → `anyPanelContactEndsTheAttempt`
   fails on its `isSpinning` assertion.

Restore; green; record.

- [ ] **Step 12: Commit**

```bash
git add src/main/java/com/avatarbending/block/air/entity/SpinningBoard.java \
        src/main/java/com/avatarbending/block/air/entity/GatePanelBlockEntity.java \
        src/main/java/com/avatarbending/block/air/GatePanelBlock.java \
        src/main/java/com/avatarbending/block/air/TrialMatBlock.java \
        src/main/java/com/avatarbending/world/air/GateCourse.java \
        src/main/java/com/avatarbending/registry/AirBlockEntities.java \
        src/main/java/com/avatarbending/registry/AirBlocks.java \
        src/main/java/com/avatarbending/AvatarBending.java \
        src/main/java/com/avatarbending/client/air \
        src/main/java/com/avatarbending/gametest/air/AirGatesGameTests.java \
        build_scripts/air/generate_air_textures.py \
        src/main/resources/assets/avatarbending/blockstates/gate_panel.json \
        src/main/resources/assets/avatarbending/models/block/gate_panel_post.json \
        src/main/resources/assets/avatarbending/models/item/gate_panel.json \
        src/main/resources/assets/avatarbending/textures/block/gate_panel_board.png \
        src/main/resources/assets/avatarbending/textures/block/gate_panel_post.png \
        src/main/resources/assets/avatarbending/lang/en_us.json
git commit -m "feat(air-world): airbending gates -- spinning panels, contact sweep, awakening trial

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---
### Task 6: Airball — the hollow slotted ball, the spinning goal, and the match

Spec 7 "Airball: hollow lightweight wood with slotted sides ... for minimum air resistance and
maximum elasticity"; spec 8 "players bend the hollow ball off the poles toward the goal: a
wooden square with an embedded circle that spins on a vertical axis when struck ... non-
airbenders find it nearly impossible ... it doubles as one of the thirty-six tiers".

**Deviation (labelled):** canon airball is minimum two participants, PvP or against NPCs. With
no nation NPCs yet (Phase 5), a tier is scored solo against the goal: `required` goals within
the time limit. Two players can still play each other on the court; only the one who last
bent the ball is credited.

**Files:**
- Create: `src/main/java/com/avatarbending/entity/air/AirballEntity.java`
- Create: `src/main/java/com/avatarbending/registry/AirEntities.java`
- Create: `src/main/java/com/avatarbending/block/air/entity/AirballGoalBlockEntity.java`
- Create: `src/main/java/com/avatarbending/block/air/AirballGoalBlock.java`
- Modify: `AirBlocks.java` (append `AIRBALL_GOAL`), `AirBlockEntities.java` (append `AIRBALL_GOAL`),
  `AirItems.java` (append `AIRBALL`), `AvatarBending.java` (one line), `client/air/AirClientSetup.java` (two lines)
- Modify: `generate_air_textures.py` (3 functions)
- Create: `blockstates/airball_goal.json`, `models/block/airball_goal.json`,
  `models/item/{airball_goal,airball}.json`
- Modify: `en_us.json`
- Test: `src/main/java/com/avatarbending/gametest/air/AirballGameTests.java`

**Interfaces:**
- Consumes: `SpinningBoard`, `SpinningBoardRenderer`, `AirTrialTracker.begin/onPoint`, `TempleSfx`, `AirAccess`
- Produces:
  - `AirEntities.ENTITIES`, `AirEntities.AIRBALL` (`EntityType<AirballEntity>`, 0.5 x 0.5)
  - **4B hook** `AirballEntity.pushByAir(Vec3 impulse, @Nullable ServerPlayer by) : boolean`
    (impulse clamped to `MAX_IMPULSE = 2.0`, NaN rejected); `Optional<ServerPlayer> lastPusher(ServerLevel)`
  - `AirballGoalBlock.FACING`; `AirballGoalBlock.HOME_DISTANCE = 10`; `static BlockPos homeOf(BlockPos goal, Direction facing)`;
    `static void scored(ServerLevel, BlockPos goal, AirballEntity)`; `static boolean spinByAir(ServerLevel, BlockPos)`
  - `AirBlocks.AIRBALL_GOAL`, `AirBlockEntities.AIRBALL_GOAL`, `AirItems.AIRBALL`

- [ ] **Step 1: `AirballEntity`**

```java
package com.avatarbending.entity.air;

import com.avatarbending.block.air.AirballGoalBlock;
import com.avatarbending.registry.AirItems;
import com.avatarbending.world.air.TempleSfx;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.Optional;
import java.util.UUID;

/**
 * The airball (spec 7/8): light, elastic, bounced off the court's poles by airbending. Physics
 * is plain: gravity, air drag, ground friction, and a restitution bounce off any block face.
 * Airbending moves it through {@link #pushByAir}; a fist barely does (canon: "non-airbenders
 * find it nearly impossible"). It scores by entering an {@link AirballGoalBlock}'s cell.
 */
public class AirballEntity extends Entity implements ItemSupplier {
    public static final double GRAVITY = 0.04;
    public static final double DRAG = 0.985;
    public static final double GROUND_FRICTION = 0.9;
    public static final double RESTITUTION = 0.75;
    public static final double MAX_IMPULSE = 2.0;
    public static final double PUNCH = 0.25;
    public static final int MAX_IDLE = 20 * 60 * 3;

    @Nullable private UUID lastPusher;
    private WeakReference<ServerPlayer> lastPusherRef = new WeakReference<>(null);
    private int idleTicks;

    public AirballEntity(EntityType<? extends AirballEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        lastPusher = tag.hasUUID("LastPusher") ? tag.getUUID("LastPusher") : null;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (lastPusher != null) tag.putUUID("LastPusher", lastPusher);
    }

    @Override
    public ItemStack getItem() { return new ItemStack(AirItems.AIRBALL.get()); }

    @Override
    public boolean isPickable() { return true; }

    @Override
    public boolean isAttackable() { return true; }

    /** Plan 4B hook: an air technique struck the ball. */
    public boolean pushByAir(Vec3 impulse, @Nullable ServerPlayer by) {
        if (impulse == null || !Double.isFinite(impulse.x) || !Double.isFinite(impulse.y) || !Double.isFinite(impulse.z)) {
            return false;
        }
        Vec3 i = impulse.length() > MAX_IMPULSE ? impulse.normalize().scale(MAX_IMPULSE) : impulse;
        setDeltaMovement(getDeltaMovement().add(i));
        hasImpulse = true;
        hurtMarked = true;
        idleTicks = 0;
        if (by != null) setPusher(by);
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide() || isInvulnerableTo(source)) return false;
        if (!(source.getEntity() instanceof Player p)) return false;
        Vec3 away = position().subtract(p.position());
        away = away.lengthSqr() < 1.0e-6 ? new Vec3(0, 0, 1) : away.normalize();
        setDeltaMovement(getDeltaMovement().add(away.x * PUNCH, 0.12, away.z * PUNCH));
        hurtMarked = true;
        idleTicks = 0;
        if (p instanceof ServerPlayer sp) setPusher(sp);
        return true;
    }

    public Optional<ServerPlayer> lastPusher(ServerLevel level) {
        ServerPlayer live = lastPusherRef.get();
        if (live != null && !live.isRemoved()) return Optional.of(live);
        return lastPusher == null ? Optional.empty()
                : Optional.ofNullable(level.getServer().getPlayerList().getPlayer(lastPusher));
    }

    public void resetTo(Vec3 home) {
        moveTo(home.x, home.y, home.z, 0f, 0f);
        setDeltaMovement(Vec3.ZERO);
        lastPusher = null;
        lastPusherRef = new WeakReference<>(null);
    }

    private void setPusher(ServerPlayer p) {
        lastPusher = p.getUUID();
        lastPusherRef = new WeakReference<>(p);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 v = getDeltaMovement();
        if (!isNoGravity()) v = v.add(0, -GRAVITY, 0);
        setDeltaMovement(v);
        move(MoverType.SELF, v);
        Vec3 after = getDeltaMovement(); // move() zeroes each component that collided
        double vx = after.x, vy = after.y, vz = after.z;
        boolean bounced = false;
        if (horizontalCollision) {
            if (after.x == 0 && Math.abs(v.x) > 1.0e-3) { vx = -v.x * RESTITUTION; bounced = true; }
            if (after.z == 0 && Math.abs(v.z) > 1.0e-3) { vz = -v.z * RESTITUTION; bounced = true; }
        }
        if (verticalCollision) {
            if (Math.abs(v.y) > 0.12) { vy = -v.y * RESTITUTION; bounced = true; } else { vy = 0; }
        }
        double h = onGround() ? GROUND_FRICTION : DRAG;
        setDeltaMovement(vx * h, vy * DRAG, vz * h);

        if (level() instanceof ServerLevel sl) {
            if (bounced && v.lengthSqr() > 0.04) TempleSfx.play(sl, blockPosition(), TempleSfx.Moment.AIRBALL_BOUNCE);
            BlockPos at = blockPosition();
            if (sl.getBlockState(at).getBlock() instanceof AirballGoalBlock) AirballGoalBlock.scored(sl, at, this);
            if (++idleTicks > MAX_IDLE) discard();
        }
    }
}
```

- [ ] **Step 2: The goal block and its block entity**

```java
package com.avatarbending.block.air.entity;

import com.avatarbending.AvatarBending;
import com.avatarbending.registry.AirBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** "A wooden square with an embedded circle that spins on a vertical axis when struck" (spec 8). */
public class AirballGoalBlockEntity extends BlockEntity implements SpinningBoard {
    private static final ResourceLocation BOARD = new ResourceLocation(AvatarBending.MODID, "textures/block/airball_goal_board.png");
    public static final float SPIN_SPEED = 0.45f;

    private float angle;
    private float prevAngle;
    private int spinTicks;
    @Nullable private UUID ball;

    public AirballGoalBlockEntity(BlockPos pos, BlockState state) {
        super(AirBlockEntities.AIRBALL_GOAL.get(), pos, state);
    }

    public void spin(int ticks) {
        spinTicks = Math.max(0, Math.min(400, ticks));
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    public boolean isSpinning() { return spinTicks > 0; }

    @Nullable public UUID ball() { return ball; }

    public void setBall(@Nullable UUID id) { ball = id; setChanged(); }

    public static void tick(Level level, BlockPos pos, BlockState state, AirballGoalBlockEntity be) {
        be.prevAngle = be.angle;
        if (be.spinTicks > 0) {
            be.angle += SPIN_SPEED * Math.min(1f, be.spinTicks / 20f); // spins down
            be.spinTicks--;
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("SpinTicks", spinTicks);
        if (ball != null) tag.putUUID("Ball", ball);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        spinTicks = Math.max(0, Math.min(400, tag.getInt("SpinTicks")));
        ball = tag.hasUUID("Ball") ? tag.getUUID("Ball") : null;
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    @Override
    public AABB getRenderBoundingBox() { return new AABB(worldPosition).inflate(1.0, 1.0, 1.0); }

    @Override public float renderAngle(float partial) { return prevAngle + (angle - prevAngle) * partial; }
    @Override public float boardHalfWidth() { return 0.9f; }
    @Override public float boardHeight() { return 1.8f; }
    @Override public float boardBaseY() { return -0.4f; }
    @Override public ResourceLocation boardTexture() { return BOARD; }
}
```

```java
package com.avatarbending.block.air;

import com.avatarbending.block.air.entity.AirballGoalBlockEntity;
import com.avatarbending.core.air.temple.TrialKind;
import com.avatarbending.entity.air.AirballEntity;
import com.avatarbending.registry.AirBlockEntities;
import com.avatarbending.registry.AirEntities;
import com.avatarbending.world.air.AirTrialTracker;
import com.avatarbending.world.air.TempleSfx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * The airball goal (spec 8). FACING points down the court: the ball's home (kick-off) point is
 * HOME_DISTANCE blocks that way and 2 up. An airbender right-clicks the goal to start a match
 * (an AIRBALL tier attempt) and a fresh ball appears at home. The cell has no collision so the
 * ball can pass into it; entering it scores for whoever bent the ball last.
 */
public class AirballGoalBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final int HOME_DISTANCE = 10;
    public static final int GOAL_SPIN_TICKS = 60;
    private static final VoxelShape OUTLINE = Block.box(1, 0, 1, 15, 16, 15);

    public AirballGoalBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.WEST));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) { return OUTLINE; }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return Shapes.empty();
    }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new AirballGoalBlockEntity(pos, state); }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, AirBlockEntities.AIRBALL_GOAL.get(), AirballGoalBlockEntity::tick);
    }

    public static BlockPos homeOf(BlockPos goal, Direction facing) {
        return goal.relative(facing, HOME_DISTANCE).above(2);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel sl)) return InteractionResult.PASS;
        AirTrialTracker.BeginResult r = AirTrialTracker.begin(sp, TrialKind.AIRBALL, pos);
        if (r == AirTrialTracker.BeginResult.STARTED && sl.getBlockEntity(pos) instanceof AirballGoalBlockEntity be) {
            if (be.ball() != null) {
                Entity old = sl.getEntity(be.ball());
                if (old != null) old.discard();
            }
            AirballEntity ball = AirEntities.AIRBALL.get().create(sl);
            if (ball != null) {
                ball.resetTo(Vec3.atCenterOf(homeOf(pos, state.getValue(FACING))));
                sl.addFreshEntity(ball);
                be.setBall(ball.getUUID());
            }
        }
        return InteractionResult.CONSUME;
    }

    /** The ball entered the goal: spin the board, credit the last bender, send the ball home. */
    public static void scored(ServerLevel level, BlockPos goal, AirballEntity ball) {
        BlockState state = level.getBlockState(goal);
        if (!(state.getBlock() instanceof AirballGoalBlock)) return;
        if (level.getBlockEntity(goal) instanceof AirballGoalBlockEntity be) be.spin(GOAL_SPIN_TICKS);
        TempleSfx.play(level, goal, TempleSfx.Moment.AIRBALL_GOAL);
        level.sendParticles(ParticleTypes.CLOUD, goal.getX() + 0.5, goal.getY() + 0.5, goal.getZ() + 0.5, 20, 0.4, 0.4, 0.4, 0.05);
        ball.lastPusher(level).ifPresent(p -> AirTrialTracker.onPoint(p, TrialKind.AIRBALL));
        ball.resetTo(Vec3.atCenterOf(homeOf(goal, state.getValue(FACING))));
    }

    /** Plan 4B hook: air striking the goal spins it (cosmetic; scoring needs the ball). */
    public static boolean spinByAir(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof AirballGoalBlockEntity be) {
            be.spin(GOAL_SPIN_TICKS / 2);
            return true;
        }
        return false;
    }
}
```

- [ ] **Step 3: Registries, hook lines, client renderers**

`registry/AirEntities.java`:

```java
package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.air.AirballEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Air entities (ruling R-REGISTRIES). The flying bison and winged lemur are deferred (R-BISON). */
public final class AirEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, AvatarBending.MODID);

    public static final RegistryObject<EntityType<AirballEntity>> AIRBALL = ENTITIES.register("airball",
            () -> EntityType.Builder.<AirballEntity>of(AirballEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).clientTrackingRange(8).updateInterval(2).build("airball"));

    private AirEntities() {}
}
```

Append to `AirBlockEntities`:

```java
    public static final RegistryObject<BlockEntityType<com.avatarbending.block.air.entity.AirballGoalBlockEntity>> AIRBALL_GOAL =
            BLOCK_ENTITIES.register("airball_goal", () -> BlockEntityType.Builder.of(
                    com.avatarbending.block.air.entity.AirballGoalBlockEntity::new, AirBlocks.AIRBALL_GOAL.get()).build(null));
```

Append to `AirBlocks`:

```java
    public static final RegistryObject<Block> AIRBALL_GOAL = templeBlock("airball_goal",
            () -> new AirballGoalBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
                    .strength(2.0f, 6.0f).sound(SoundType.WOOD).noOcclusion()));
```

Append to 4A's `AirItems` (the item the renderer draws; spec 7 "Airball"):

```java
    // ==== Plan 4C ====
    public static final RegistryObject<Item> AIRBALL = ITEMS.register("airball",
            () -> new Item(new Item.Properties().stacksTo(16)));
```

`AvatarBending` constructor, one more line after the `AirBlockEntities` line:

```java
        com.avatarbending.registry.AirEntities.ENTITIES.register(modBus);
```

`AirClientSetup.registerRenderers`, append:

```java
        event.registerBlockEntityRenderer(AirBlockEntities.AIRBALL_GOAL.get(), SpinningBoardRenderer::new);
        event.registerEntityRenderer(com.avatarbending.registry.AirEntities.AIRBALL.get(),
                ctx -> new net.minecraft.client.renderer.entity.ThrownItemRenderer<>(ctx, 2.0f, false));
```

- [ ] **Step 4: Textures, models, lang**

Insert above `main()`:

```python
@texture('item/airball')
def airball():
    """Hollow wood with slotted sides (spec 7)."""
    img = Image.new('RGBA', (16, 16), CLEAR)
    d = ImageDraw.Draw(img)
    d.ellipse([1, 1, 14, 14], fill=WOOD, outline=WOOD_DARK)
    for x in (4, 7, 10):
        d.line([(x, 3), (x + 1, 12)], fill=(40, 26, 14, 255), width=1)  # the slots
    d.arc([1, 1, 14, 14], 200, 300, fill=(190, 150, 100, 255))
    return img


@texture('block/airball_goal_board')
def airball_goal_board():
    """A wooden square with an embedded circle (spec 8)."""
    img = Image.new('RGBA', (16, 16), WOOD)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 15, 15], outline=WOOD_DARK)
    d.ellipse([3, 3, 12, 12], fill=CLEAR, outline=ORANGE)
    return img


@texture('block/airball_goal_post')
def airball_goal_post():
    img = Image.new('RGBA', (16, 16), BROWN)
    ImageDraw.Draw(img).line([(7, 0), (7, 15)], fill=BROWN_DARK)
    return img
```

`blockstates/airball_goal.json`: `{ "variants": { "": { "model": "avatarbending:block/airball_goal" } } }`
(the board is drawn by the renderer; the model is the short axle it turns on)
`models/block/airball_goal.json`:
```json
{ "textures": { "t": "avatarbending:block/airball_goal_post", "particle": "avatarbending:block/airball_goal_post" },
  "elements": [ { "from": [7, 0, 7], "to": [9, 4, 9], "faces": {
      "north": {"texture": "#t"}, "south": {"texture": "#t"}, "east": {"texture": "#t"},
      "west": {"texture": "#t"}, "up": {"texture": "#t"}, "down": {"texture": "#t"} } } ] }
```
`models/item/airball_goal.json`: `{ "parent": "minecraft:item/generated", "textures": { "layer0": "avatarbending:block/airball_goal_board" } }`
`models/item/airball.json`: `{ "parent": "minecraft:item/generated", "textures": { "layer0": "avatarbending:item/airball" } }`
Lang:
```json
"block.avatarbending.airball_goal": "Airball Goal",
"item.avatarbending.airball": "Airball",
"entity.avatarbending.airball": "Airball"
```

- [ ] **Step 5: GameTests**

`src/main/java/com/avatarbending/gametest/air/AirballGameTests.java`:

```java
package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.air.AirballGoalBlock;
import com.avatarbending.block.air.entity.AirballGoalBlockEntity;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.temple.TierLadder;
import com.avatarbending.core.air.temple.TrialAttempt.Outcome;
import com.avatarbending.core.air.temple.TrialKind;
import com.avatarbending.entity.air.AirballEntity;
import com.avatarbending.registry.AirBlocks;
import com.avatarbending.registry.AirEntities;
import com.avatarbending.world.air.AirAccess;
import com.avatarbending.world.air.AirTrialTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirballGameTests {
    private AirballGameTests() {}

    @GameTest(template = "empty")
    public static void airbendingPushesTheBall(GameTestHelper h) {
        AirTestKit.floor(h);
        ServerPlayer p = AirTestKit.airbender(h, 2.5, 1, 6.5, MasteryTier.NOVICE);
        AirballEntity ball = h.spawn(AirEntities.AIRBALL.get(), new BlockPos(3, 1, 6));
        double x0 = ball.getX();
        h.assertTrue(ball.pushByAir(new Vec3(1.0, 0.2, 0), p), "a finite push is accepted");
        h.assertFalse(ball.pushByAir(new Vec3(Double.NaN, 0, 0), p), "a NaN push is rejected");
        h.assertTrue(ball.lastPusher(h.getLevel()).map(sp -> sp == p).orElse(false), "the bender is credited");
        h.runAtTickTime(6, () -> {
            h.assertTrue(ball.getX() - x0 > 2.0, "the ball travels with the gust (moved " + (ball.getX() - x0) + ")");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void theBallBouncesOffAWall(GameTestHelper h) {
        AirTestKit.floor(h);
        for (int y = 1; y <= 3; y++) for (int z = 0; z < 12; z++) h.setBlock(10, y, z, Blocks.STONE);
        AirballEntity ball = h.spawn(AirEntities.AIRBALL.get(), new BlockPos(5, 1, 6));
        ball.setDeltaMovement(0.8, 0, 0);
        h.succeedWhen(() -> h.assertTrue(ball.getDeltaMovement().x < 0,
                "spec 7 'maximum elasticity': the ball must come back off the wall"));
    }

    @GameTest(template = "empty")
    public static void enteringTheGoalScoresForTheLastBender(GameTestHelper h) {
        AirTestKit.floor(h);
        BlockPos goal = new BlockPos(1, 1, 6);
        h.setBlock(goal, AirBlocks.AIRBALL_GOAL.get().defaultBlockState().setValue(AirballGoalBlock.FACING, Direction.EAST));
        ServerPlayer p = AirTestKit.airbender(h, 5.5, 1, 6.5, MasteryTier.NOVICE);
        AirTestKit.use(h, goal, p);
        h.assertTrue(AirTrialTracker.active(p).map(a -> a.kind() == TrialKind.AIRBALL).orElse(false),
                "right-clicking the goal starts an airball tier");
        AirballGoalBlockEntity be = (AirballGoalBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(goal));
        h.assertTrue(be.ball() != null, "a ball is put in play");
        AirballEntity ball = (AirballEntity) h.getLevel().getEntity(be.ball());

        ball.pushByAir(Vec3.ZERO, p);               // p bent it last
        Vec3 in = h.absoluteVec(new Vec3(1.5, 1.0, 6.5));
        ball.resetTo(in);                            // resting inside the goal's cell
        ball.pushByAir(Vec3.ZERO, p);

        h.succeedWhen(() -> {
            h.assertTrue(AirTrialTracker.lastOutcome(p).orElse(null) == Outcome.PASSED,
                    "one goal passes airball level 1");
            h.assertTrue(AirAccess.isTierCleared(p, TierLadder.index(TrialKind.AIRBALL, 0)), "tier recorded");
            h.assertTrue(be.isSpinning(), "the goal spins when struck (spec 8)");
            h.assertTrue(ball.getX() > in.x + 5, "the ball went home down the court");
        });
    }
}
```

- [ ] **Step 6: Build and run**

`HEAVY build --console=plain`; `HEAVY runGameTestServer --console=plain` → all pass (3 new).

- [ ] **Step 7: Break it**

1. `AirballEntity.pushByAir`: remove the `setDeltaMovement(...)` line → `airbendingPushesTheBall` fails.
2. `AirballEntity.tick`: set `vx = after.x` in the horizontal branch (no reflection) → `theBallBouncesOffAWall` times out red.
3. `AirballGoalBlock.scored`: delete the `lastPusher(...).ifPresent(... onPoint ...)` line →
   `enteringTheGoalScoresForTheLastBender` times out red.

Restore; green; record.

- [ ] **Step 8: Commit**

```bash
git add src/main/java/com/avatarbending/entity/air src/main/java/com/avatarbending/registry/AirEntities.java \
        src/main/java/com/avatarbending/block/air/entity/AirballGoalBlockEntity.java \
        src/main/java/com/avatarbending/block/air/AirballGoalBlock.java \
        src/main/java/com/avatarbending/registry/AirBlocks.java \
        src/main/java/com/avatarbending/registry/AirBlockEntities.java \
        src/main/java/com/avatarbending/registry/AirItems.java \
        src/main/java/com/avatarbending/AvatarBending.java \
        src/main/java/com/avatarbending/client/air/AirClientSetup.java \
        src/main/java/com/avatarbending/gametest/air/AirballGameTests.java \
        build_scripts/air/generate_air_textures.py \
        src/main/resources/assets/avatarbending/blockstates/airball_goal.json \
        src/main/resources/assets/avatarbending/models/block/airball_goal.json \
        src/main/resources/assets/avatarbending/models/item/airball_goal.json \
        src/main/resources/assets/avatarbending/models/item/airball.json \
        src/main/resources/assets/avatarbending/textures/item/airball.png \
        src/main/resources/assets/avatarbending/textures/block/airball_goal_board.png \
        src/main/resources/assets/avatarbending/textures/block/airball_goal_post.png \
        src/main/resources/assets/avatarbending/lang/en_us.json
git commit -m "feat(air-world): airball -- elastic slotted ball, spinning goal, airball tiers

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 7: Airbending-only doors — the pipe ring, two tiers, and the mechanist's bellows

Spec 5: "The lock is a ring of horn-like pipes in the door face. Firing a sustained Air Blast
into them drives the mechanism; the chi cost is real. Two door tiers: any airbender and master
airbender only (the sanctuary), gated on masteryTier." The canon alternative (R-DOORS) here is
the mechanist's physics: four hand bellows around the door that, pumped together, force air
through the pipes. The sanctuary's opening cue is a flute (spec 9).

**Deviation (labelled):** temple doors and pipe rings are unbreakable (`strength(-1)`) —
otherwise the lock is decoration. Canon: "large, thick wood".

**Files:**
- Create: `src/main/java/com/avatarbending/block/air/AirDoorBlock.java`
- Create: `src/main/java/com/avatarbending/block/air/AirDoorLockBlock.java`
- Create: `src/main/java/com/avatarbending/block/air/entity/AirDoorLockBlockEntity.java`
- Create: `src/main/java/com/avatarbending/block/air/AirDoorBellowsBlock.java`
- Modify: `AirBlocks.java` (append 3), `AirBlockEntities.java` (append `AIR_DOOR_LOCK`)
- Modify: `generate_air_textures.py` (4 functions)
- Create: blockstates `air_door, air_door_lock, air_door_bellows`; models `air_door,
  air_door_lock, air_door_bellows`; item models for the 3
- Modify: `en_us.json`
- Test: `src/main/java/com/avatarbending/gametest/air/AirDoorGameTests.java`

**Interfaces:**
- Consumes: `DoorRules`, `AirAccess`, `TempleSfx`
- Produces:
  - `AirDoorBlock.OPEN`, `AirDoorBlock.FACING`
  - `AirDoorLockBlock.MASTER_ONLY`, `AirDoorLockBlock.FACING`, `AirDoorLockBlock.MANUAL_CHI = 8`
  - **4B hook** `AirDoorLockBlockEntity.receiveAirbending(ServerLevel, BlockPos lock, ServerPlayer, float power) : boolean`
  - `AirDoorLockBlockEntity.receiveMechanical(ServerLevel, BlockPos lock, BlockPos bellows, ServerPlayer) : boolean`
  - `AirDoorLockBlockEntity.isOpen()`, `float charge()`; `AirDoorBellowsBlock.SEARCH = 8`

- [ ] **Step 1: `AirDoorBlock`**

```java
package com.avatarbending.block.air;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * One cell of a large, thick wooden temple door that opens only to airbending (spec 5). The
 * door has no behaviour of its own: its lock opens and closes every connected cell. Open cells
 * slide into the wall -- invisible and passable.
 */
public class AirDoorBlock extends Block {
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public AirDoorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(OPEN, false).setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(OPEN, FACING); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(OPEN) ? Shapes.empty() : Shapes.block();
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return state.getValue(OPEN) ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }
}
```

- [ ] **Step 2: `AirDoorLockBlockEntity`**

```java
package com.avatarbending.block.air.entity;

import com.avatarbending.block.air.AirDoorBlock;
import com.avatarbending.block.air.AirDoorLockBlock;
import com.avatarbending.core.air.temple.DoorRules;
import com.avatarbending.registry.AirBlockEntities;
import com.avatarbending.world.air.AirAccess;
import com.avatarbending.world.air.TempleSfx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The ring of horn-like pipes (spec 5). Holds the charge a sustained Air Blast builds, the
 * bellows pump times, and how long the door stays open. Opens every AirDoorBlock connected to
 * the lock (flood fill, capped), closes them after OPEN_TICKS unless someone stands in the way.
 */
public class AirDoorLockBlockEntity extends BlockEntity {
    private static final int MAX_CELLS = 48;
    private static final int MAX_REACH = 6;

    private float charge;
    private int openTicks;
    private final Map<Long, Long> pumps = new HashMap<>();

    public AirDoorLockBlockEntity(BlockPos pos, BlockState state) {
        super(AirBlockEntities.AIR_DOOR_LOCK.get(), pos, state);
    }

    public float charge() { return charge; }

    public boolean isOpen() { return openTicks > 0; }

    private boolean masterOnly() { return getBlockState().getValue(AirDoorLockBlock.MASTER_ONLY); }

    /** Plan 4B hook (sustained Air Blast into the pipes). Chi is 4B's to charge. */
    public static boolean receiveAirbending(ServerLevel level, BlockPos lock, ServerPlayer bender, float power) {
        if (!(level.getBlockEntity(lock) instanceof AirDoorLockBlockEntity be)) return false;
        DoorRules.Refusal r = DoorRules.bend(be.masterOnly(), AirAccess.isAirbender(bender),
                AirAccess.tier(bender), AirAccess.isBarred(bender));
        if (r != DoorRules.Refusal.NONE) {
            bender.displayClientMessage(Component.translatable("message.avatarbending.air_door." + r.name().toLowerCase(java.util.Locale.ROOT)), true);
            TempleSfx.play(level, lock, TempleSfx.Moment.REFUSED);
            return false;
        }
        if (be.isOpen()) return true;
        be.charge = DoorRules.charge(be.charge, power);
        be.setChanged();
        TempleSfx.play(level, lock, TempleSfx.Moment.DOOR_CHARGE);
        level.sendParticles(ParticleTypes.CLOUD, lock.getX() + 0.5, lock.getY() + 0.5, lock.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.02);
        if (be.charge >= DoorRules.OPEN_AT) be.open(level);
        return true;
    }

    /** The mechanist's route (R-DOORS): four bellows pumped within the window force the pipes. */
    public static boolean receiveMechanical(ServerLevel level, BlockPos lock, BlockPos bellows, ServerPlayer who) {
        if (!(level.getBlockEntity(lock) instanceof AirDoorLockBlockEntity be)) return false;
        if (DoorRules.mechanism(be.masterOnly(), AirAccess.isBarred(who)) != DoorRules.Refusal.NONE) {
            who.displayClientMessage(Component.translatable("message.avatarbending.air_door.barred"), true);
            TempleSfx.play(level, lock, TempleSfx.Moment.REFUSED);
            return false;
        }
        long now = level.getGameTime();
        be.pumps.put(bellows.asLong(), now);
        TempleSfx.play(level, bellows, TempleSfx.Moment.BELLOWS_PUMP);
        if (!be.isOpen() && DoorRules.bellowsComplete(be.pumps, now)) {
            be.pumps.clear();
            be.open(level);
        }
        return true;
    }

    private void open(ServerLevel level) {
        for (BlockPos p : doorCells(level)) {
            BlockState s = level.getBlockState(p);
            level.setBlock(p, s.setValue(AirDoorBlock.OPEN, true), 3);
        }
        charge = 0f;
        openTicks = DoorRules.OPEN_TICKS;
        setChanged();
        TempleSfx.play(level, worldPosition, TempleSfx.Moment.DOOR_OPEN); // spec 9: the flute
    }

    private void close(ServerLevel level) {
        List<BlockPos> cells = doorCells(level);
        for (BlockPos p : cells) {
            if (!level.getEntitiesOfClass(Entity.class, new AABB(p)).isEmpty()) {
                openTicks = 20; // someone is standing in the doorway: wait, never crush
                return;
            }
        }
        for (BlockPos p : cells) level.setBlock(p, level.getBlockState(p).setValue(AirDoorBlock.OPEN, false), 3);
        openTicks = 0;
        setChanged();
        TempleSfx.play(level, worldPosition, TempleSfx.Moment.DOOR_CLOSE);
    }

    private List<BlockPos> doorCells(Level level) {
        List<BlockPos> out = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        for (Direction d : Direction.values()) queue.add(worldPosition.relative(d));
        while (!queue.isEmpty() && out.size() < MAX_CELLS) {
            BlockPos p = queue.poll();
            if (!seen.add(p) || p.distManhattan(worldPosition) > MAX_REACH) continue;
            if (!(level.getBlockState(p).getBlock() instanceof AirDoorBlock)) continue;
            out.add(p);
            for (Direction d : Direction.values()) queue.add(p.relative(d));
        }
        return out;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, AirDoorLockBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        if (be.charge > 0f && !be.isOpen()) be.charge = DoorRules.decay(be.charge);
        if (be.openTicks > 0 && --be.openTicks == 0) be.close(sl);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putFloat("Charge", charge);
        tag.putInt("OpenTicks", openTicks);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        float c = tag.getFloat("Charge");
        charge = Float.isFinite(c) ? Math.max(0f, Math.min(1.5f, c)) : 0f;
        openTicks = Math.max(0, Math.min(DoorRules.OPEN_TICKS, tag.getInt("OpenTicks")));
    }
}
```

- [ ] **Step 3: `AirDoorLockBlock` and `AirDoorBellowsBlock`**

```java
package com.avatarbending.block.air;

import com.avatarbending.block.air.entity.AirDoorLockBlockEntity;
import com.avatarbending.registry.AirBlockEntities;
import com.avatarbending.world.air.AirAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * The pipe ring set in an airbending door's face (spec 5). MASTER_ONLY marks the sanctuary
 * door ("in the Northern temple only a master airbender could open the sanctum door").
 * Ruling R-MANUALDOOR: an airbender may also drive it by hand-bending into the pipes at a real
 * chi cost; Plan 4B's sustained Air Blast is the intended, faster route.
 */
public class AirDoorLockBlock extends BaseEntityBlock {
    public static final BooleanProperty MASTER_ONLY = BooleanProperty.create("master_only");
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final float MANUAL_CHI = 8f;

    public AirDoorLockBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(MASTER_ONLY, false).setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(MASTER_ONLY, FACING); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new AirDoorLockBlockEntity(pos, state); }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, AirBlockEntities.AIR_DOOR_LOCK.get(), AirDoorLockBlockEntity::serverTick);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel sl)) return InteractionResult.PASS;
        if (!AirAccess.isAirbender(sp)) {
            sp.displayClientMessage(Component.translatable("message.avatarbending.air_door.silent"), true);
            return InteractionResult.CONSUME;
        }
        boolean paid = AirAccess.bender(sp).map(s -> s.chi().spend(MANUAL_CHI)).orElse(false);
        if (!paid) {
            sp.displayClientMessage(Component.translatable("message.avatarbending.gates.no_chi"), true);
            return InteractionResult.CONSUME;
        }
        if (!AirDoorLockBlockEntity.receiveAirbending(sl, pos, sp, 1f)) {
            AirAccess.bender(sp).ifPresent(s -> s.chi().refund(MANUAL_CHI)); // refused: no charge for trying
        }
        return InteractionResult.CONSUME;
    }
}
```

```java
package com.avatarbending.block.air;

import com.avatarbending.block.air.entity.AirDoorLockBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A hand bellows wired to the nearest pipe ring: the mechanist's "physics and clever mechanics"
 * (spec 5, R-DOORS). Anyone may pump it; four bellows pumped within five seconds open the door.
 */
public class AirDoorBellowsBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final int SEARCH = 8;

    public AirDoorBellowsBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel sl)) return InteractionResult.PASS;
        BlockPos lock = nearestLock(sl, pos);
        if (lock == null) {
            sp.displayClientMessage(Component.translatable("message.avatarbending.air_door.no_lock"), true);
            return InteractionResult.CONSUME;
        }
        sl.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 4, 0.1, 0.1, 0.1, 0.01);
        AirDoorLockBlockEntity.receiveMechanical(sl, lock, pos, sp);
        return InteractionResult.CONSUME;
    }

    private static BlockPos nearestLock(ServerLevel level, BlockPos from) {
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(from.offset(-SEARCH, -SEARCH, -SEARCH), from.offset(SEARCH, SEARCH, SEARCH))) {
            if (level.getBlockEntity(p) instanceof AirDoorLockBlockEntity) {
                double d = p.distSqr(from);
                if (d < bestD) { bestD = d; best = p.immutable(); }
            }
        }
        return best;
    }
}
```

- [ ] **Step 4: Register**

Append to `AirBlocks`:

```java
    public static final RegistryObject<Block> AIR_DOOR = templeBlock("air_door",
            () -> new AirDoorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
                    .strength(-1.0f, 3600000.0f).sound(SoundType.WOOD).noLootTable()
                    .noOcclusion())); // an open (invisible) cell must not cull its neighbours' faces
    public static final RegistryObject<Block> AIR_DOOR_LOCK = templeBlock("air_door_lock",
            () -> new AirDoorLockBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
                    .strength(-1.0f, 3600000.0f).sound(SoundType.WOOD).noLootTable()));
    public static final RegistryObject<Block> AIR_DOOR_BELLOWS = templeBlock("air_door_bellows",
            () -> new AirDoorBellowsBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN)
                    .strength(-1.0f, 3600000.0f).sound(SoundType.WOOL).noLootTable()));
```

Append to `AirBlockEntities`:

```java
    public static final RegistryObject<BlockEntityType<com.avatarbending.block.air.entity.AirDoorLockBlockEntity>> AIR_DOOR_LOCK =
            BLOCK_ENTITIES.register("air_door_lock", () -> BlockEntityType.Builder.of(
                    com.avatarbending.block.air.entity.AirDoorLockBlockEntity::new, AirBlocks.AIR_DOOR_LOCK.get()).build(null));
```

- [ ] **Step 5: Textures, blockstates, models, lang**

Insert above `main()`:

```python
@texture('block/air_door')
def air_door():
    """Large thick dark wood with iron-less joinery and a carved swirl band."""
    img = Image.new('RGBA', (16, 16), (70, 48, 30, 255))
    d = ImageDraw.Draw(img)
    for x in (0, 5, 10, 15):
        d.line([(x, 0), (x, 15)], fill=(52, 34, 20, 255))
    d.line([(0, 7), (15, 7)], fill=ORANGE_DARK)
    return img


@texture('block/air_door_lock')
def air_door_lock():
    """The ring of horn-like pipes (spec 5): eight bell mouths around a hub."""
    img = Image.new('RGBA', (16, 16), (70, 48, 30, 255))
    d = ImageDraw.Draw(img)
    for k in range(8):
        a = k * math.pi / 4
        x, y = 8 + 5 * math.cos(a), 8 + 5 * math.sin(a)
        d.ellipse([x - 1.5, y - 1.5, x + 1.5, y + 1.5], fill=(196, 160, 84, 255), outline=(30, 20, 12, 255))
    d.ellipse([6, 6, 9, 9], fill=(30, 20, 12, 255))
    return img


@texture('block/air_door_bellows')
def air_door_bellows():
    img = Image.new('RGBA', (16, 16), (132, 92, 58, 255))
    d = ImageDraw.Draw(img)
    for y in range(2, 14, 3):
        d.line([(2, y), (13, y)], fill=(96, 64, 38, 255))  # leather folds
    d.rectangle([6, 13, 9, 15], fill=(196, 160, 84, 255))    # nozzle
    return img


@texture('block/air_door_side')
def air_door_side():
    return Image.new('RGBA', (16, 16), (52, 34, 20, 255))
```

`blockstates/air_door.json`:
```json
{ "variants": {
  "facing=north,open=false": { "model": "avatarbending:block/air_door" },
  "facing=south,open=false": { "model": "avatarbending:block/air_door", "y": 180 },
  "facing=west,open=false":  { "model": "avatarbending:block/air_door", "y": 270 },
  "facing=east,open=false":  { "model": "avatarbending:block/air_door", "y": 90 },
  "facing=north,open=true":  { "model": "avatarbending:block/air_door" },
  "facing=south,open=true":  { "model": "avatarbending:block/air_door" },
  "facing=west,open=true":   { "model": "avatarbending:block/air_door" },
  "facing=east,open=true":   { "model": "avatarbending:block/air_door" } } }
```
`models/block/air_door.json`:
```json
{ "parent": "minecraft:block/orientable",
  "textures": { "front": "avatarbending:block/air_door", "side": "avatarbending:block/air_door_side",
                "top": "avatarbending:block/air_door_side" } }
```
`blockstates/air_door_lock.json` — same 4-facing rotation, ignoring `master_only`:
```json
{ "variants": {
  "facing=north,master_only=false": { "model": "avatarbending:block/air_door_lock" },
  "facing=south,master_only=false": { "model": "avatarbending:block/air_door_lock", "y": 180 },
  "facing=west,master_only=false":  { "model": "avatarbending:block/air_door_lock", "y": 270 },
  "facing=east,master_only=false":  { "model": "avatarbending:block/air_door_lock", "y": 90 },
  "facing=north,master_only=true":  { "model": "avatarbending:block/air_door_lock" },
  "facing=south,master_only=true":  { "model": "avatarbending:block/air_door_lock", "y": 180 },
  "facing=west,master_only=true":   { "model": "avatarbending:block/air_door_lock", "y": 270 },
  "facing=east,master_only=true":   { "model": "avatarbending:block/air_door_lock", "y": 90 } } }
```
`models/block/air_door_lock.json`: same as `air_door.json` with `"front": "avatarbending:block/air_door_lock"`.
`blockstates/air_door_bellows.json`: facing north/south/west/east → `avatarbending:block/air_door_bellows` with y 0/180/270/90.
`models/block/air_door_bellows.json`: `orientable` with `"front": "avatarbending:block/air_door_bellows"`,
`side`/`top` = `avatarbending:block/air_door_side`.
Item models `air_door`, `air_door_lock`, `air_door_bellows`: `{ "parent": "avatarbending:block/<same>" }`.
Lang:
```json
"block.avatarbending.air_door": "Air Temple Door",
"block.avatarbending.air_door_lock": "Pipe Ring",
"block.avatarbending.air_door_bellows": "Temple Bellows",
"message.avatarbending.air_door.not_airbender": "The pipes answer only to airbending",
"message.avatarbending.air_door.not_master": "Only a master airbender can open this door",
"message.avatarbending.air_door.barred": "The sanctuary is shut to one who has broken the vows",
"message.avatarbending.air_door.silent": "The pipes are silent to you. Perhaps some mechanism could force the air through.",
"message.avatarbending.air_door.no_lock": "These bellows are not connected to anything"
```

- [ ] **Step 6: GameTests**

`src/main/java/com/avatarbending/gametest/air/AirDoorGameTests.java`:

```java
package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.air.AirDoorBlock;
import com.avatarbending.block.air.AirDoorLockBlock;
import com.avatarbending.block.air.entity.AirDoorLockBlockEntity;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.registry.AirBlocks;
import com.avatarbending.world.air.AirAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirDoorGameTests {
    private static final BlockPos LOCK = new BlockPos(6, 4, 6);
    private static final BlockPos[] DOOR = {
            new BlockPos(5, 1, 6), new BlockPos(6, 1, 6), new BlockPos(7, 1, 6),
            new BlockPos(5, 2, 6), new BlockPos(6, 2, 6), new BlockPos(7, 2, 6),
            new BlockPos(5, 3, 6), new BlockPos(6, 3, 6), new BlockPos(7, 3, 6)};
    private static final BlockPos[] BELLOWS = {
            new BlockPos(3, 1, 5), new BlockPos(3, 2, 5), new BlockPos(9, 1, 5), new BlockPos(9, 2, 5)};

    private AirDoorGameTests() {}

    private static void door(GameTestHelper h, boolean masterOnly) {
        AirTestKit.floor(h);
        for (BlockPos p : DOOR) h.setBlock(p, AirBlocks.AIR_DOOR.get());
        h.setBlock(LOCK, AirBlocks.AIR_DOOR_LOCK.get().defaultBlockState().setValue(AirDoorLockBlock.MASTER_ONLY, masterOnly));
        for (BlockPos b : BELLOWS) h.setBlock(b, AirBlocks.AIR_DOOR_BELLOWS.get());
    }

    private static boolean open(GameTestHelper h) {
        for (BlockPos p : DOOR) if (!h.getBlockState(p).getValue(AirDoorBlock.OPEN)) return false;
        return true;
    }

    private static boolean blast(GameTestHelper h, ServerPlayer p, int times) {
        boolean any = false;
        for (int i = 0; i < times; i++) any |= AirDoorLockBlockEntity.receiveAirbending(h.getLevel(), h.absolutePos(LOCK), p, 1f);
        return any;
    }

    @GameTest(template = "empty")
    public static void anAnyAirbenderDoorOpensForANoviceAfterASustainedBlast(GameTestHelper h) {
        door(h, false);
        ServerPlayer p = AirTestKit.airbender(h, 6.5, 1, 3.5, MasteryTier.NOVICE);
        blast(h, p, 2);
        h.assertFalse(open(h), "two pushes are not a sustained blast");
        blast(h, p, 1);
        h.assertTrue(open(h), "a sustained blast opens every connected door cell");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theSanctuaryDoorAnswersOnlyAMaster(GameTestHelper h) {
        door(h, true);
        ServerPlayer adept = AirTestKit.airbender(h, 6.5, 1, 3.5, MasteryTier.ADEPT);
        h.assertFalse(blast(h, adept, 3), "an Adept is refused");
        h.assertFalse(open(h), "and the door stays shut");
        ServerPlayer master = AirTestKit.airbender(h, 6.5, 1, 3.5, MasteryTier.MASTER);
        blast(h, master, 3);
        h.assertTrue(open(h), "a master opens the sanctuary");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aBarredMasterFindsTheSanctuaryShutByEitherRoute(GameTestHelper h) {
        door(h, true);
        ServerPlayer master = AirTestKit.airbender(h, 6.5, 1, 3.5, MasteryTier.MASTER);
        AirAccess.setBarred(master, true);
        blast(h, master, 3);
        for (BlockPos b : BELLOWS) AirTestKit.use(h, b, master);
        h.assertFalse(open(h), "spec 8: sanctuary doors stay shut to the barred");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aNonBenderCannotBendTheLockButTheBellowsWork(GameTestHelper h) {
        door(h, true);
        ServerPlayer pilgrim = AirTestKit.player(h, 6.5, 1, 3.5);
        h.assertFalse(blast(h, pilgrim, 3), "a non-bender cannot drive the pipes");
        for (int i = 0; i < 3; i++) AirTestKit.use(h, BELLOWS[i], pilgrim);
        h.assertFalse(open(h), "three bellows are not enough");
        AirTestKit.use(h, BELLOWS[3], pilgrim);
        h.assertTrue(open(h), "R-DOORS: four bellows together open even the sanctuary");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void handBendingThePipesCostsChi(GameTestHelper h) {
        door(h, false);
        ServerPlayer p = AirTestKit.airbender(h, 6.5, 1, 3.5, MasteryTier.NOVICE);
        float before = AirTestKit.bender(p).chi().get();
        for (int i = 0; i < 3; i++) AirTestKit.use(h, LOCK, p);
        h.assertTrue(open(h), "three manual pushes open an any-airbender door (R-MANUALDOOR)");
        h.assertTrue(before - AirTestKit.bender(p).chi().get() >= 3 * AirDoorLockBlock.MANUAL_CHI - 0.01f,
                "the chi cost is real");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void theDoorClosesItselfAgain(GameTestHelper h) {
        door(h, false);
        ServerPlayer p = AirTestKit.airbender(h, 6.5, 1, 3.5, MasteryTier.NOVICE);
        blast(h, p, 3);
        h.assertTrue(open(h), "setup: open");
        h.runAtTickTime(240, () -> {
            h.assertFalse(open(h), "after OPEN_TICKS the door closes");
            h.succeed();
        });
    }
}
```

- [ ] **Step 7: Build and run**

`HEAVY build --console=plain`; `HEAVY runGameTestServer --console=plain` → all pass (6 new).

- [ ] **Step 8: Break it**

1. `AirDoorLockBlockEntity.receiveAirbending`: replace the `DoorRules.bend(...)` call's first
   argument with `false` → `theSanctuaryDoorAnswersOnlyAMaster` fails.
2. `AirDoorLockBlockEntity.receiveMechanical`: delete the `DoorRules.mechanism` check →
   `aBarredMasterFindsTheSanctuaryShutByEitherRoute` fails.
3. `AirDoorLockBlock.use`: delete the chi `spend` (set `paid = true`) → `handBendingThePipesCostsChi` fails.
4. `AirDoorLockBlockEntity.serverTick`: delete the `close` call → `theDoorClosesItselfAgain` fails.

Restore; green; record.

- [ ] **Step 9: Commit**

```bash
git add src/main/java/com/avatarbending/block/air/AirDoorBlock.java \
        src/main/java/com/avatarbending/block/air/AirDoorLockBlock.java \
        src/main/java/com/avatarbending/block/air/AirDoorBellowsBlock.java \
        src/main/java/com/avatarbending/block/air/entity/AirDoorLockBlockEntity.java \
        src/main/java/com/avatarbending/registry/AirBlocks.java \
        src/main/java/com/avatarbending/registry/AirBlockEntities.java \
        src/main/java/com/avatarbending/gametest/air/AirDoorGameTests.java \
        build_scripts/air/generate_air_textures.py \
        src/main/resources/assets/avatarbending/blockstates/air_door.json \
        src/main/resources/assets/avatarbending/blockstates/air_door_lock.json \
        src/main/resources/assets/avatarbending/blockstates/air_door_bellows.json \
        src/main/resources/assets/avatarbending/models/block/air_door.json \
        src/main/resources/assets/avatarbending/models/block/air_door_lock.json \
        src/main/resources/assets/avatarbending/models/block/air_door_bellows.json \
        src/main/resources/assets/avatarbending/models/item/air_door.json \
        src/main/resources/assets/avatarbending/models/item/air_door_lock.json \
        src/main/resources/assets/avatarbending/models/item/air_door_bellows.json \
        src/main/resources/assets/avatarbending/textures/block/air_door.png \
        src/main/resources/assets/avatarbending/textures/block/air_door_lock.png \
        src/main/resources/assets/avatarbending/textures/block/air_door_bellows.png \
        src/main/resources/assets/avatarbending/textures/block/air_door_side.png \
        src/main/resources/assets/avatarbending/lang/en_us.json
git commit -m "feat(air-world): airbending-only doors -- pipe ring, master tier, mechanist's bellows

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---
### Task 8: The master seat — Master techniques by bracket, and the invention path

Ruling R-NPC: the master NPC is a temple block until Phase 5. Spec 2 tier note: Master
abilities are taught "one at a time as the player clears brackets of the thirty-six tiers".
Spec 4 stage 2: the invention path — "reach a high-but-short-of-36 tier count, then perform the
air scooter for the master NPC". Spec 8: a barred player finds that "the master NPC refuses to
teach".

**Files:**
- Create: `src/main/java/com/avatarbending/world/air/AirTempleData.java`
- Create: `src/main/java/com/avatarbending/block/air/MasterSeatBlock.java`
- Modify: `AirBlocks.java` (append `MASTER_SEAT`), `generate_air_textures.py` (2 functions)
- Create: `blockstates/master_seat.json`, `models/block/master_seat.json`, `models/item/master_seat.json`
- Modify: `en_us.json`
- Test: `src/main/java/com/avatarbending/gametest/air/MasterSeatGameTests.java`

**Interfaces:**
- Consumes: `MasterBrackets`, `TierLadder`, `AirAccess`, `Ability` (`id(), element(), requiredTier()`),
  `Abilities.REGISTRY.get(String) : Optional<Ability>`, `BenderState.learn/hasLearned`, `BenderCapability.sync`
- Produces:
  - `AirTempleData.get(MinecraftServer)`; `boolean isInventor(UUID)`; `boolean addInventor(UUID)`
  - `MasterSeatBlock.teach(ServerPlayer, Function<String, Optional<Ability>> lookup) : List<String>` (ids newly learned)
  - **4B hook** `MasterSeatBlock.witnessAirScooter(ServerLevel, ServerPlayer) : boolean`;
    `MasterSeatBlock.WITNESS_RADIUS = 6`
  - `AirBlocks.MASTER_SEAT`

- [ ] **Step 1: `AirTempleData`**

```java
package com.avatarbending.world.air;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * World-scoped air temple memory: who has performed an invented technique (the air scooter) for
 * a master seat (spec 4 stage 2). Stored once, in the overworld's data storage. 1.20.1 has no
 * SavedData.Factory; computeIfAbsent(load, create, name) is the verified API.
 */
public class AirTempleData extends SavedData {
    private static final String NAME = "avatarbending_air_temple";
    private static final int MAX_ENTRIES = 100_000;
    private final Set<UUID> inventors = new HashSet<>();

    public static AirTempleData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(AirTempleData::load, AirTempleData::new, NAME);
    }

    public boolean isInventor(UUID id) { return inventors.contains(id); }

    public boolean addInventor(UUID id) {
        boolean added = inventors.add(id);
        if (added) setDirty();
        return added;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (UUID id : inventors) list.add(NbtUtils.createUUID(id));
        tag.put("Inventors", list);
        return tag;
    }

    public static AirTempleData load(CompoundTag tag) {
        AirTempleData data = new AirTempleData();
        ListTag list = tag.getList("Inventors", Tag.TAG_INT_ARRAY);
        for (int i = 0; i < list.size() && i < MAX_ENTRIES; i++) {
            try {
                data.inventors.add(NbtUtils.loadUUID(list.get(i)));
            } catch (IllegalArgumentException ignored) {
                // a corrupt entry is skipped, never fatal
            }
        }
        return data;
    }
}
```

- [ ] **Step 2: `MasterSeatBlock`**

```java
package com.avatarbending.block.air;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.air.temple.MasterBrackets;
import com.avatarbending.world.air.AirAccess;
import com.avatarbending.world.air.AirTempleData;
import com.avatarbending.world.air.TempleSfx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * The master's seat (ruling R-NPC stand-in for the master NPC; R-SEATSITE: at the Hanging
 * Temple). Right-click to be taught every Master technique your cleared tiers have earned (one
 * per six, MasterBrackets; ruling R-BRACKET-TIER). Performing the air scooter beside it, with
 * at least thirty tiers, is the canon invention path (spec 4 stage 2).
 */
public class MasterSeatBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final int WITNESS_RADIUS = 6;
    public static final String AIR_SCOOTER = "avatarbending:air_scooter";
    private static final VoxelShape SEAT = Block.box(0, 0, 0, 16, 8, 16);

    public MasterSeatBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) { return SEAT; }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
        if (!AirAccess.isAirbender(sp)) {
            sp.displayClientMessage(Component.translatable("message.avatarbending.master_seat.not_airbender"), true);
            return InteractionResult.CONSUME;
        }
        if (AirAccess.isBarred(sp)) {
            sp.displayClientMessage(Component.translatable("message.avatarbending.master_seat.barred"), false);
            TempleSfx.play(level, pos, TempleSfx.Moment.REFUSED);
            return InteractionResult.CONSUME;
        }
        List<String> taught = teach(sp, Abilities.REGISTRY::get);
        if (taught.isEmpty()) {
            int next = MasterBrackets.nextThreshold(AirAccess.clearedTierCount(sp));
            sp.displayClientMessage(next < 0
                    ? Component.translatable("message.avatarbending.master_seat.nothing_more")
                    : Component.translatable("message.avatarbending.master_seat.next", next), false);
        }
        return InteractionResult.CONSUME;
    }

    /**
     * Teaches every earned, registered, not-yet-known Master technique through the normal
     * BenderState.learn rules. Unregistered ids (Plan 4B not yet merged) are skipped and taught
     * on a later visit. Barred players are refused by the caller, not here.
     */
    public static List<String> teach(ServerPlayer p, Function<String, Optional<Ability>> lookup) {
        List<String> learned = new ArrayList<>();
        Optional<BenderState> maybe = AirAccess.bender(p);
        if (maybe.isEmpty()) return learned;
        BenderState state = maybe.get();
        for (String id : MasterBrackets.earned(AirAccess.clearedTierCount(p), AirAccess.isTattooed(p))) {
            if (state.hasLearned(id)) continue;
            Optional<Ability> ability = lookup.apply(id);
            if (ability.isEmpty()) continue;
            BenderState.LearnResult r = state.learn(ability.get().id(), ability.get().element(), ability.get().requiredTier());
            if (r == BenderState.LearnResult.LEARNED) {
                learned.add(id);
                p.displayClientMessage(Component.translatable("message.avatarbending.master_seat.taught",
                        Component.translatable("ability.avatarbending." + ability.get().translationKey())), false);
            } else if (r == BenderState.LearnResult.TIER_TOO_LOW) {
                p.displayClientMessage(Component.translatable("message.avatarbending.tier_too_low"), true);
            }
        }
        if (!learned.isEmpty()) {
            BenderCapability.sync(p);
            TempleSfx.play(p.level(), p.blockPosition(), TempleSfx.Moment.SEAT_TEACH);
        }
        return learned;
    }

    /**
     * Plan 4B hook: the rider of an active air scooter. Canon: Aang passed thirty-five tiers and
     * invented the air scooter; performing it for the master is the invention path. Requires a
     * seat within WITNESS_RADIUS, at least 30 cleared tiers, the scooter actually known, and an
     * unbarred bender. Returns true when the witness is (or already was) recorded.
     */
    public static boolean witnessAirScooter(ServerLevel level, ServerPlayer rider) {
        if (!AirAccess.isAirbender(rider) || AirAccess.isBarred(rider)) return false;
        if (!AirAccess.bender(rider).map(s -> s.hasLearned(AIR_SCOOTER)).orElse(false)) return false;
        if (!MasterBrackets.inventionEligible(AirAccess.clearedTierCount(rider))) return false;
        BlockPos seat = seatNear(level, rider.blockPosition());
        if (seat == null) return false;
        if (AirTempleData.get(level.getServer()).addInventor(rider.getUUID())) {
            rider.displayClientMessage(Component.translatable("message.avatarbending.master_seat.invention"), false);
            TempleSfx.play(level, seat, TempleSfx.Moment.INVENTION);
        }
        return true;
    }

    private static BlockPos seatNear(ServerLevel level, BlockPos from) {
        int r = WITNESS_RADIUS;
        for (BlockPos p : BlockPos.betweenClosed(from.offset(-r, -3, -r), from.offset(r, 3, r))) {
            if (level.getBlockState(p).getBlock() instanceof MasterSeatBlock) return p.immutable();
        }
        return null;
    }
}
```

- [ ] **Step 3: Register, textures, models, lang**

Append to `AirBlocks`:

```java
    public static final RegistryObject<Block> MASTER_SEAT = templeBlock("master_seat",
            () -> new MasterSeatBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE)
                    .strength(-1.0f, 3600000.0f).sound(SoundType.WOOL).noOcclusion().noLootTable()));
```

Insert above `main()`:

```python
@texture('block/master_seat_top')
def master_seat_top():
    img = woven(ORANGE, ORANGE_DARK)
    insignia(ImageDraw.Draw(img), 8, 8, 6, YELLOW)
    return img


@texture('block/master_seat_side')
def master_seat_side():
    img = Image.new('RGBA', (16, 16), BROWN)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 15, 5], fill=ORANGE)
    d.line([(0, 6), (15, 6)], fill=YELLOW)
    return img
```

`blockstates/master_seat.json` (4 facings, y 0/90/180/270 like `air_door_bellows`) →
`avatarbending:block/master_seat`. `models/block/master_seat.json`:
```json
{ "parent": "minecraft:block/slab",
  "textures": { "bottom": "avatarbending:block/master_seat_side", "top": "avatarbending:block/master_seat_top",
                "side": "avatarbending:block/master_seat_side" } }
```
`models/item/master_seat.json`: `{ "parent": "avatarbending:block/master_seat" }`.
Lang:
```json
"block.avatarbending.master_seat": "Master's Seat",
"message.avatarbending.master_seat.not_airbender": "The master teaches only airbenders",
"message.avatarbending.master_seat.barred": "The master will not teach one who has broken the vows",
"message.avatarbending.master_seat.taught": "The master teaches you %s",
"message.avatarbending.master_seat.next": "Return when you have cleared %s tiers",
"message.avatarbending.master_seat.nothing_more": "There is nothing more the seat can teach you",
"message.avatarbending.master_seat.invention": "You have invented your own technique. The master names you ready for the anointing."
```

- [ ] **Step 4: GameTests**

`src/main/java/com/avatarbending/gametest/air/MasterSeatGameTests.java`:

```java
package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Ability;
import com.avatarbending.block.air.MasterSeatBlock;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.temple.MasterBrackets;
import com.avatarbending.registry.AirBlocks;
import com.avatarbending.world.air.AirAccess;
import com.avatarbending.world.air.AirTempleData;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * The seat's lookup is injected: Plan 4B's abilities may not exist yet, so the tests supply
 * stand-ins with the ids and tiers ruling R-BRACKET-TIER prescribes. MasterSeatBlock.teach is the
 * real production method; only the registry it reads from is the test's.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class MasterSeatGameTests {
    private static final BlockPos SEAT = new BlockPos(6, 1, 6);

    private record StandIn(String id, MasteryTier requiredTier) implements Ability {
        @Override public Element element() { return Element.AIR; }
        @Override public float chiCost() { return 0f; }
        @Override public int cooldownTicks() { return 0; }
    }

    private static final Function<String, Optional<Ability>> LOOKUP = id -> Optional.of(
            new StandIn(id, id.equals(MasterBrackets.YANGCHEN) ? MasteryTier.MASTER : MasteryTier.ADEPT));

    private MasterSeatGameTests() {}

    @GameTest(template = "empty")
    public static void oneTechniquePerSixTiers(GameTestHelper h) {
        AirTestKit.floor(h);
        ServerPlayer p = AirTestKit.airbender(h, 6.5, 1, 4.5, MasteryTier.ADEPT);
        AirTestKit.clearTiers(p, 12);
        List<String> taught = MasterSeatBlock.teach(p, LOOKUP);
        h.assertTrue(taught.equals(List.of("avatarbending:air_scooter", "avatarbending:air_spout")),
                "twelve tiers earn two brackets, got " + taught);
        h.assertFalse(AirTestKit.bender(p).hasLearned("avatarbending:tornado"), "not the third");
        h.assertTrue(MasterSeatBlock.teach(p, LOOKUP).isEmpty(), "a second visit teaches nothing new");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void yangchensTechniqueIsForTheAnointedOnly(GameTestHelper h) {
        AirTestKit.floor(h);
        ServerPlayer adept = AirTestKit.airbender(h, 6.5, 1, 4.5, MasteryTier.ADEPT);
        AirTestKit.clearTiers(adept, 36);
        MasterSeatBlock.teach(adept, LOOKUP);
        h.assertFalse(AirTestKit.bender(adept).hasLearned(MasterBrackets.YANGCHEN), "R-SUFFOCATE: not before anointing");

        ServerPlayer master = AirTestKit.airbender(h, 6.5, 1, 4.5, MasteryTier.MASTER);
        AirAccess.setTattooed(master, true);
        MasterSeatBlock.teach(master, LOOKUP);
        h.assertTrue(AirTestKit.bender(master).hasLearned(MasterBrackets.YANGCHEN), "the anointed learn it");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theSeatRefusesTheBarred(GameTestHelper h) {
        AirTestKit.floor(h);
        h.setBlock(SEAT, AirBlocks.MASTER_SEAT.get());
        ServerPlayer p = AirTestKit.airbender(h, 6.5, 1, 4.5, MasteryTier.ADEPT);
        AirTestKit.clearTiers(p, 36);
        AirAccess.setBarred(p, true);
        AirTestKit.use(h, SEAT, p);
        for (String id : MasterBrackets.ORDER) {
            h.assertFalse(AirTestKit.bender(p).hasLearned(id), "spec 8: the master refuses to teach the barred");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theInventionPathNeedsThirtyTiersTheScooterAndTheSeat(GameTestHelper h) {
        AirTestKit.floor(h);
        h.setBlock(SEAT, AirBlocks.MASTER_SEAT.get());
        ServerPlayer p = AirTestKit.airbender(h, 6.5, 1, 4.5, MasteryTier.ADEPT);
        AirTestKit.clearTiers(p, 29);
        AirTestKit.bender(p).restoreLearned(Set.of(MasterSeatBlock.AIR_SCOOTER)); // setup: 4B may not exist yet
        h.assertFalse(MasterSeatBlock.witnessAirScooter(h.getLevel(), p), "29 tiers are not enough");

        AirAccess.clearTier(p, 29);
        ServerPlayer noScooter = AirTestKit.airbender(h, 6.5, 1, 4.5, MasteryTier.ADEPT);
        AirTestKit.clearTiers(noScooter, 30);
        h.assertFalse(MasterSeatBlock.witnessAirScooter(h.getLevel(), noScooter), "the scooter must actually be known");

        ServerPlayer far = AirTestKit.airbender(h, 15.5, 1, 11.5, MasteryTier.ADEPT);
        AirTestKit.clearTiers(far, 30);
        AirTestKit.bender(far).restoreLearned(Set.of(MasterSeatBlock.AIR_SCOOTER));
        h.assertFalse(MasterSeatBlock.witnessAirScooter(h.getLevel(), far), "it must be performed for the master");

        h.assertTrue(MasterSeatBlock.witnessAirScooter(h.getLevel(), p), "30 tiers + scooter + seat");
        h.assertTrue(AirTempleData.get(h.getLevel().getServer()).isInventor(p.getUUID()), "and it is remembered");
        h.succeed();
    }
}
```

Note `far` stands 9+ blocks from the seat in x and 5 in z — outside `WITNESS_RADIUS = 6`.

- [ ] **Step 5: Build and run**

`HEAVY build --console=plain`; `HEAVY runGameTestServer --console=plain` → all pass (4 new).

- [ ] **Step 6: Break it**

1. `MasterBrackets.earned` (Task 2): return `ORDER` for any count → `oneTechniquePerSixTiers` fails.
2. `MasterSeatBlock.use`: delete the barred block → `theSeatRefusesTheBarred` fails.
3. `MasterSeatBlock.witnessAirScooter`: delete the `hasLearned(AIR_SCOOTER)` line → invention test fails.
4. `MasterSeatBlock.witnessAirScooter`: delete the `seatNear` null check (`if (seat == null) return false;`
   → replace `seat` with `rider.blockPosition()`) → invention test fails on `far`.

Restore; green; record.

- [ ] **Step 7: Commit**

```bash
git add src/main/java/com/avatarbending/world/air/AirTempleData.java \
        src/main/java/com/avatarbending/block/air/MasterSeatBlock.java \
        src/main/java/com/avatarbending/registry/AirBlocks.java \
        src/main/java/com/avatarbending/gametest/air/MasterSeatGameTests.java \
        build_scripts/air/generate_air_textures.py \
        src/main/resources/assets/avatarbending/blockstates/master_seat.json \
        src/main/resources/assets/avatarbending/models/block/master_seat.json \
        src/main/resources/assets/avatarbending/models/item/master_seat.json \
        src/main/resources/assets/avatarbending/textures/block/master_seat_top.png \
        src/main/resources/assets/avatarbending/textures/block/master_seat_side.png \
        src/main/resources/assets/avatarbending/lang/en_us.json
git commit -m "feat(air-world): master seat -- bracketed Master techniques and the invention path

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 9: The anointing ceremony, the sand painting, and the 4B hook facade

Spec 4 stage 3, canon-exact: a hall hung with Air Nomad banners and filled with burning
incense; the candidate enters in the yellow hooded robe; a presiding master removes the robe;
"the other airbenders present bend the scented smoke through the room to ring the wind chimes
— the sound cue that ends the ceremony." Reward: the arrow tattoos (R-TATTOO: 4A renders them
from `AirState.isTattooed`) and Master rank. Spec 5/7: the impermanent sand painting.

**Files:**
- Create: `src/main/java/com/avatarbending/block/air/IncenseBurnerBlock.java`
- Create: `src/main/java/com/avatarbending/block/air/WindChimesBlock.java`
- Create: `src/main/java/com/avatarbending/block/air/AirNomadBannerBlock.java`
- Create: `src/main/java/com/avatarbending/block/air/PresidingMasterBlock.java`
- Create: `src/main/java/com/avatarbending/block/air/entity/PresidingMasterBlockEntity.java`
- Create: `src/main/java/com/avatarbending/block/air/SandPaintingBlock.java`
- Create: `src/main/java/com/avatarbending/block/air/entity/SandPaintingBlockEntity.java`
- Create: `src/main/java/com/avatarbending/client/air/SandPaintingRenderer.java`
- Create: `src/main/java/com/avatarbending/world/air/AnointingSite.java`
- Create: `src/main/java/com/avatarbending/world/air/AirTempleHooks.java`
- Modify: `AirBlocks.java` (append 6), `AirBlockEntities.java` (append 2), `AirClientSetup.java` (1 line),
  `generate_air_textures.py` (7 functions)
- Create: blockstates/models/item models for `incense_burner, wind_chimes, air_nomad_banner,
  presiding_master, sand_painting, air_insignia`
- Modify: `en_us.json`
- Test: `src/main/java/com/avatarbending/gametest/air/AnointingGameTests.java`
- Test: `src/main/java/com/avatarbending/gametest/air/AirTempleHooksGameTests.java`

**Interfaces:**
- Consumes: `AnointingRules`, `SandPaintingGrid`, `MasterSeatBlock.teach`, `AirTempleData`,
  `AirAccess` (incl. `wearsAnointingRobe`, `removeAnointingRobe`, `sandDyeId`, `setTattooed`, `sync`),
  every earlier block's hook
- Produces:
  - `AirBlocks.INCENSE_BURNER (LIT)`, `WIND_CHIMES`, `AIR_NOMAD_BANNER (FACING)`, `PRESIDING_MASTER (FACING)`,
    `SAND_PAINTING`, `AIR_INSIGNIA`; `AirBlockEntities.PRESIDING_MASTER`, `SAND_PAINTING`
  - **4B hooks** `IncenseBurnerBlock.bendSmoke(ServerLevel, BlockPos, @Nullable ServerPlayer) : boolean`;
    `WindChimesBlock.ringByAir(ServerLevel, BlockPos, @Nullable ServerPlayer) : boolean`;
    `SandPaintingBlock.blowAway(ServerLevel, BlockPos) : boolean`
  - `PresidingMasterBlockEntity.AUTO_RING_TICKS = 80`, `hasCandidate()`
  - `AnointingSite.scan(Level, BlockPos) : Scan(int litIncense, int banners, int chimes)`, `RADIUS = 10`
  - `AirTempleHooks.AirHit {GUST, SUSTAINED, SPIRAL}`; `onAirHitsBlock(...)`, `onAirHitsEntity(...)`, `onAirScooterActive(...)`

- [ ] **Step 1: Incense, chimes, banner, insignia**

```java
package com.avatarbending.block.air;

import com.avatarbending.world.air.TempleSfx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * An incense burner (spec 4 stage 3: "filled with burning incense"; spec 7: "smoke is
 * bendable"). Right-click lights or snuffs it. Bending its smoke carries it to every wind chime
 * within CHIME_RADIUS and rings them.
 */
public class IncenseBurnerBlock extends Block {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final int CHIME_RADIUS = 10;
    private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 10, 12);

    public IncenseBurnerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(LIT); }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) { return SHAPE; }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide()) level.setBlock(pos, state.cycle(LIT), 3);
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Plan 4B hook (any air technique through the smoke); also used by the presiding master. */
    public static boolean bendSmoke(ServerLevel level, BlockPos burner, @Nullable ServerPlayer bender) {
        BlockState state = level.getBlockState(burner);
        if (!(state.getBlock() instanceof IncenseBurnerBlock) || !state.getValue(LIT)) return false;
        int rung = 0;
        int r = CHIME_RADIUS;
        for (BlockPos p : BlockPos.betweenClosed(burner.offset(-r, -2, -r), burner.offset(r, 6, r))) {
            if (!(level.getBlockState(p).getBlock() instanceof WindChimesBlock)) continue;
            Vec3 from = Vec3.atCenterOf(burner).add(0, 0.6, 0);
            Vec3 to = Vec3.atCenterOf(p);
            for (int i = 0; i <= 12; i++) {                               // the smoke trail
                Vec3 at = from.add(to.subtract(from).scale(i / 12.0));
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y, at.z, 1, 0.05, 0.05, 0.05, 0.0);
            }
            WindChimesBlock.ringByAir(level, p.immutable(), bender);
            rung++;
        }
        if (rung > 0) TempleSfx.play(level, burner, TempleSfx.Moment.INCENSE_BEND);
        return rung > 0;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIT) && random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.getX() + 0.5, pos.getY() + 0.7,
                    pos.getZ() + 0.5, 0, 0.015, 0);
        }
    }
}
```

```java
package com.avatarbending.block.air;

import com.avatarbending.block.air.entity.PresidingMasterBlockEntity;
import com.avatarbending.world.air.TempleSfx;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Wind chimes (spec 7: "chimes are ringable by any air ability"; spec 9: "wind chimes
 * throughout the temples"). Ringing them is the sound that ends an anointing, so every ring is
 * reported to presiding masters within NOTIFY_RADIUS.
 */
public class WindChimesBlock extends Block {
    public static final int NOTIFY_RADIUS = 12;
    private static final VoxelShape SHAPE = Block.box(5, 2, 5, 11, 16, 11);

    public WindChimesBlock(Properties properties) { super(properties); }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) { return SHAPE; }

    /** Plan 4B hook. The ringer may be null (the presiding master, or the wind). */
    public static boolean ringByAir(ServerLevel level, BlockPos pos, @Nullable ServerPlayer ringer) {
        if (!(level.getBlockState(pos).getBlock() instanceof WindChimesBlock)) return false;
        TempleSfx.play(level, pos, TempleSfx.Moment.CHIMES);
        int r = NOTIFY_RADIUS;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-r, -6, -r), pos.offset(r, 6, r))) {
            if (level.getBlockEntity(p) instanceof PresidingMasterBlockEntity be) be.onChimesRung(level);
        }
        return true;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(300) == 0) { // the wind rings them now and then (ambience, client only)
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.AMBIENT, 0.3f, 1.2f + random.nextFloat() * 0.4f, false);
        }
    }
}
```

```java
package com.avatarbending.block.air;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * "Yellow banner held between two wooden poles, emblazoned with the insignia (a stylised swirling
 * orb with coiling wind lines)" (spec 7). A freestanding 1-block-wide, 2-tall-looking hanging;
 * the anointing hall must have at least one (AnointingRules).
 */
public class AirNomadBannerBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape NS = Block.box(0, 0, 7, 16, 16, 9);
    private static final VoxelShape EW = Block.box(7, 0, 0, 9, 16, 16);

    public AirNomadBannerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? NS : EW;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return Shapes.empty();
    }
}
```

`AIR_INSIGNIA` is a plain `Block` (calcite carved with the insignia; the Meditation Circle's
finger-column tips and the sanctuary floor, spec 5) — no class needed.

- [ ] **Step 2: `AnointingSite` and the presiding master**

```java
package com.avatarbending.world.air;

import com.avatarbending.block.air.AirNomadBannerBlock;
import com.avatarbending.block.air.IncenseBurnerBlock;
import com.avatarbending.block.air.WindChimesBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Counts what an anointing hall holds around its presiding-master dais (spec 4 stage 3). */
public final class AnointingSite {
    public static final int RADIUS = 10;

    public record Scan(int litIncense, int banners, int chimes) {}

    private AnointingSite() {}

    public static Scan scan(Level level, BlockPos centre) {
        int incense = 0, banners = 0, chimes = 0;
        for (BlockPos p : BlockPos.betweenClosed(centre.offset(-RADIUS, -3, -RADIUS), centre.offset(RADIUS, 6, RADIUS))) {
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof IncenseBurnerBlock && s.getValue(IncenseBurnerBlock.LIT)) incense++;
            else if (s.getBlock() instanceof AirNomadBannerBlock) banners++;
            else if (s.getBlock() instanceof WindChimesBlock) chimes++;
        }
        return new Scan(incense, banners, chimes);
    }
}
```

```java
package com.avatarbending.block.air.entity;

import com.avatarbending.ability.Abilities;
import com.avatarbending.block.air.IncenseBurnerBlock;
import com.avatarbending.block.air.MasterSeatBlock;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.registry.AirBlockEntities;
import com.avatarbending.world.air.AirAccess;
import com.avatarbending.world.air.AnointingSite;
import com.avatarbending.world.air.TempleSfx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.UUID;

/**
 * The presiding master's dais: holds the one candidate whose robe has been removed until the
 * chimes ring. R-PRESIDING: if nobody else bends the smoke within AUTO_RING_TICKS, the presiding
 * master does. A ceremony nobody completes lapses after EXPIRE_TICKS (the robe is already spent,
 * as canon's ceremony is one-time; the player may bring a new robe).
 */
public class PresidingMasterBlockEntity extends BlockEntity {
    public static final int AUTO_RING_TICKS = 80;
    public static final int EXPIRE_TICKS = 400;
    public static final double CANDIDATE_RANGE_SQR = 16.0 * 16.0;

    @Nullable private UUID candidate;
    private WeakReference<ServerPlayer> candidateRef = new WeakReference<>(null);
    private long startedAt;
    private boolean selfRung;

    public PresidingMasterBlockEntity(BlockPos pos, BlockState state) {
        super(AirBlockEntities.PRESIDING_MASTER.get(), pos, state);
    }

    public boolean hasCandidate() { return candidate != null; }

    public void begin(ServerPlayer p, long now) {
        candidate = p.getUUID();
        candidateRef = new WeakReference<>(p);
        startedAt = now;
        selfRung = false;
        setChanged();
    }

    /** Called by every chime ring within range: the sound that ends the ceremony. */
    public void onChimesRung(ServerLevel level) {
        if (candidate == null) return;
        ServerPlayer p = candidateRef.get();
        if (p == null || p.isRemoved()) p = level.getServer().getPlayerList().getPlayer(candidate);
        candidate = null;
        setChanged();
        if (p == null || p.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY(), worldPosition.getZ() + 0.5) > CANDIDATE_RANGE_SQR) {
            return; // the candidate left the hall
        }
        anoint(level, p);
    }

    private void anoint(ServerLevel level, ServerPlayer p) {
        AirAccess.setTattooed(p, true);                                   // R-TATTOO: 4A renders the arrows
        AirAccess.bender(p).ifPresent(s -> s.setTier(MasteryTier.MASTER));
        MasterSeatBlock.teach(p, Abilities.REGISTRY::get);                // every bracket + Yangchen's
        BenderCapability.sync(p);
        AirAccess.sync(p);
        TempleSfx.play(level, worldPosition, TempleSfx.Moment.ANOINTING);
        level.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1.0, p.getZ(), 30, 0.4, 0.8, 0.4, 0.02);
        p.displayClientMessage(Component.translatable("message.avatarbending.anointing.complete"), false);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PresidingMasterBlockEntity be) {
        if (be.candidate == null || !(level instanceof ServerLevel sl)) return;
        long elapsed = level.getGameTime() - be.startedAt;
        if (!be.selfRung && elapsed >= AUTO_RING_TICKS) {
            be.selfRung = true;
            int r = AnointingSite.RADIUS;
            for (BlockPos p : BlockPos.betweenClosed(pos.offset(-r, -3, -r), pos.offset(r, 6, r))) {
                if (sl.getBlockState(p).getBlock() instanceof IncenseBurnerBlock
                        && IncenseBurnerBlock.bendSmoke(sl, p.immutable(), null)) break; // the presiding master bends
                if (be.candidate == null) break;
            }
        }
        if (be.candidate != null && elapsed >= EXPIRE_TICKS) {
            be.candidate = null;
            be.setChanged();
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (candidate != null) tag.putUUID("Candidate", candidate);
        tag.putLong("StartedAt", startedAt);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        candidate = tag.hasUUID("Candidate") ? tag.getUUID("Candidate") : null;
        startedAt = tag.getLong("StartedAt");
    }
}
```

```java
package com.avatarbending.block.air;

import com.avatarbending.block.air.entity.PresidingMasterBlockEntity;
import com.avatarbending.core.air.temple.AnointingRules;
import com.avatarbending.registry.AirBlockEntities;
import com.avatarbending.world.air.AirAccess;
import com.avatarbending.world.air.AirTempleData;
import com.avatarbending.world.air.AnointingSite;
import com.avatarbending.world.air.TempleSfx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * The presiding master's dais (R-NPC). The candidate, wearing the anointing robe, right-clicks
 * it; if AnointingRules allow, the presiding master removes the robe and the ceremony waits for
 * the chimes.
 */
public class PresidingMasterBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape DAIS = Block.box(1, 0, 1, 15, 12, 15);

    public PresidingMasterBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) { return DAIS; }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new PresidingMasterBlockEntity(pos, state); }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, AirBlockEntities.PRESIDING_MASTER.get(), PresidingMasterBlockEntity::serverTick);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel sl)) return InteractionResult.PASS;
        if (!(sl.getBlockEntity(pos) instanceof PresidingMasterBlockEntity be)) return InteractionResult.PASS;
        if (be.hasCandidate()) {
            sp.displayClientMessage(Component.translatable("message.avatarbending.anointing.under_way"), true);
            return InteractionResult.CONSUME;
        }
        AnointingSite.Scan hall = AnointingSite.scan(sl, pos);
        AnointingRules.Refusal r = AnointingRules.check(AirAccess.isAirbender(sp), AirAccess.isBarred(sp),
                AirAccess.isTattooed(sp), AirAccess.clearedTierCount(sp),
                AirTempleData.get(sl.getServer()).isInventor(sp.getUUID()), AirAccess.wearsAnointingRobe(sp),
                hall.litIncense(), hall.banners(), hall.chimes());
        if (r != AnointingRules.Refusal.NONE) {
            sp.displayClientMessage(Component.translatable("message.avatarbending.anointing."
                    + r.name().toLowerCase(Locale.ROOT)), false);
            TempleSfx.play(sl, pos, TempleSfx.Moment.REFUSED);
            return InteractionResult.CONSUME;
        }
        AirAccess.removeAnointingRobe(sp);                                // "a presiding master removes the robe"
        be.begin(sp, sl.getGameTime());
        sp.displayClientMessage(Component.translatable("message.avatarbending.anointing.robe_removed"), false);
        return InteractionResult.CONSUME;
    }
}
```

- [ ] **Step 3: The sand painting**

```java
package com.avatarbending.block.air.entity;

import com.avatarbending.core.air.temple.SandPaintingGrid;
import com.avatarbending.registry.AirBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Holds one SandPaintingGrid; fades it every FADE_CHECK ticks; syncs every change. */
public class SandPaintingBlockEntity extends BlockEntity {
    public static final int FADE_CHECK = 200;
    private final SandPaintingGrid grid = new SandPaintingGrid();

    public SandPaintingBlockEntity(BlockPos pos, BlockState state) {
        super(AirBlockEntities.SAND_PAINTING.get(), pos, state);
    }

    public SandPaintingGrid grid() { return grid; }

    public void changed() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SandPaintingBlockEntity be) {
        if (level.getGameTime() % FADE_CHECK == 0 && be.grid.fade(level.getGameTime())) be.changed();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putByteArray("Sand", grid.colors());
        tag.putLongArray("Laid", grid.paintedAt());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        grid.load(tag.getByteArray("Sand"), tag.getLongArray("Laid"));
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
```

```java
package com.avatarbending.block.air;

import com.avatarbending.block.air.entity.SandPaintingBlockEntity;
import com.avatarbending.core.air.temple.SandPaintingGrid;
import com.avatarbending.registry.AirBlockEntities;
import com.avatarbending.world.air.AirAccess;
import com.avatarbending.world.air.TempleSfx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * A blank stone surface for impermanent sand painting (spec 5: Avatar's quarters, "a blank stone
 * surface surrounded by vials of coloured sand"; spec 7). Right-click its top with a coloured-sand
 * vial to lay a 2x2 grain where you point; paintings fade after a day and any air blows them away.
 */
public class SandPaintingBlock extends BaseEntityBlock {
    public SandPaintingBlock(Properties properties) { super(properties); }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new SandPaintingBlockEntity(pos, state); }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, AirBlockEntities.SAND_PAINTING.get(), SandPaintingBlockEntity::serverTick);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        int dye = AirAccess.sandDyeId(player.getItemInHand(hand));
        if (dye < 0 || hit.getDirection() != Direction.UP) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof SandPaintingBlockEntity be)) return InteractionResult.PASS;
        int u = (int) Math.floor((hit.getLocation().x - pos.getX()) * SandPaintingGrid.SIZE);
        int v = (int) Math.floor((hit.getLocation().z - pos.getZ()) * SandPaintingGrid.SIZE);
        u = Math.max(0, Math.min(SandPaintingGrid.SIZE - 1, u));
        v = Math.max(0, Math.min(SandPaintingGrid.SIZE - 1, v));
        if (be.grid().paint(u, v, dye, level.getGameTime())) {
            be.changed();
            TempleSfx.play(level, pos, TempleSfx.Moment.SAND_PAINT);
        }
        return InteractionResult.CONSUME;
    }

    /** Plan 4B hook: any gust across the surface scatters the painting (canon impermanence). */
    public static boolean blowAway(ServerLevel level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof SandPaintingBlockEntity be)) return false;
        if (!be.grid().blowAway()) return false;
        be.changed();
        level.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 20, 0.4, 0.05, 0.4, 0.02);
        TempleSfx.play(level, pos, TempleSfx.Moment.SAND_SCATTER);
        return true;
    }
}
```

`client/air/SandPaintingRenderer.java`:

```java
package com.avatarbending.client.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.air.entity.SandPaintingBlockEntity;
import com.avatarbending.core.air.temple.SandPaintingGrid;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;

/** Coloured grains as flat squares a hair above the stone's top face. */
public class SandPaintingRenderer implements BlockEntityRenderer<SandPaintingBlockEntity> {
    private static final ResourceLocation GRAIN = new ResourceLocation(AvatarBending.MODID, "textures/block/sand_grain.png");
    private static final float LIFT = 1.002f;

    public SandPaintingRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(SandPaintingBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        SandPaintingGrid grid = be.grid();
        if (grid.paintedCells() == 0) return;
        var vc = buffers.getBuffer(RenderType.entityCutoutNoCull(GRAIN));
        var last = pose.last();
        float s = 1f / SandPaintingGrid.SIZE;
        for (int v = 0; v < SandPaintingGrid.SIZE; v++) {
            for (int u = 0; u < SandPaintingGrid.SIZE; u++) {
                int c = grid.colorAt(u, v);
                if (c < 0) continue;
                float[] rgb = DyeColor.byId(c).getTextureDiffuseColors();
                int r = (int) (rgb[0] * 255), g = (int) (rgb[1] * 255), b = (int) (rgb[2] * 255);
                float x0 = u * s, z0 = v * s, x1 = x0 + s, z1 = z0 + s;
                AirQuads.quad(vc, last.pose(), last.normal(), x0, LIFT, z1, x1, LIFT, z1, x1, LIFT, z0, x0, LIFT, z0,
                        0, 1, 0, r, g, b, 255, light, overlay);
            }
        }
    }
}
```

Add to `AirClientSetup.registerRenderers`:

```java
        event.registerBlockEntityRenderer(AirBlockEntities.SAND_PAINTING.get(), SandPaintingRenderer::new);
```

- [ ] **Step 4: The 4B facade `AirTempleHooks`**

```java
package com.avatarbending.world.air;

import com.avatarbending.block.air.AirDoorLockBlock;
import com.avatarbending.block.air.AirballGoalBlock;
import com.avatarbending.block.air.GatePanelBlock;
import com.avatarbending.block.air.IncenseBurnerBlock;
import com.avatarbending.block.air.MasterSeatBlock;
import com.avatarbending.block.air.SandPaintingBlock;
import com.avatarbending.block.air.StrawBurnerBlock;
import com.avatarbending.block.air.WindChimesBlock;
import com.avatarbending.block.air.entity.AirDoorLockBlockEntity;
import com.avatarbending.entity.air.AirballEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

/**
 * The single entry point Plan 4B's air techniques call after their own validation (chi,
 * cooldown, range, line of sight -- CONTROLLER_RULES "server authority"). Dispatches a hit to the
 * temple mechanism at that position. Returns true when a mechanism consumed it.
 */
public final class AirTempleHooks {
    public enum AirHit { GUST, SUSTAINED, SPIRAL }

    private AirTempleHooks() {}

    public static boolean onAirHitsBlock(ServerLevel level, BlockPos pos, ServerPlayer bender, float power,
                                         AirHit kind, Vec3 direction) {
        Block block = level.getBlockState(pos).getBlock();
        if (block instanceof GatePanelBlock) return GatePanelBlock.spinByAirbending(level, pos, bender, power);
        if (block instanceof AirDoorLockBlock) {
            // spec 5: the pipes are driven by a *sustained* Air Blast, not a passing gust
            return kind == AirHit.SUSTAINED && AirDoorLockBlockEntity.receiveAirbending(level, pos, bender, power);
        }
        if (block instanceof WindChimesBlock) return WindChimesBlock.ringByAir(level, pos, bender);
        if (block instanceof IncenseBurnerBlock) return IncenseBurnerBlock.bendSmoke(level, pos, bender);
        if (block instanceof StrawBurnerBlock) return StrawBurnerBlock.onAirGust(level, pos, bender, direction, kind == AirHit.SPIRAL);
        if (block instanceof SandPaintingBlock) return SandPaintingBlock.blowAway(level, pos);
        if (block instanceof AirballGoalBlock) return AirballGoalBlock.spinByAir(level, pos);
        return false;
    }

    public static boolean onAirHitsEntity(Entity target, Vec3 impulse, ServerPlayer bender) {
        return target instanceof AirballEntity ball && ball.pushByAir(impulse, bender);
    }

    /** Call every ~10 ticks while the air scooter is active (the invention path, spec 4). */
    public static boolean onAirScooterActive(ServerPlayer rider) {
        return MasterSeatBlock.witnessAirScooter(rider.serverLevel(), rider);
    }
}
```

- [ ] **Step 5: Register**

Append to `AirBlocks`:

```java
    public static final RegistryObject<Block> INCENSE_BURNER = templeBlock("incense_burner",
            () -> new IncenseBurnerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN)
                    .strength(1.5f, 6.0f).sound(SoundType.METAL).noOcclusion()
                    .lightLevel(s -> s.getValue(IncenseBurnerBlock.LIT) ? 6 : 0)));
    public static final RegistryObject<Block> WIND_CHIMES = templeBlock("wind_chimes",
            () -> new WindChimesBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW)
                    .strength(0.5f).sound(SoundType.AMETHYST).noCollission().noOcclusion()));
    public static final RegistryObject<Block> AIR_NOMAD_BANNER = templeBlock("air_nomad_banner",
            () -> new AirNomadBannerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW)
                    .strength(1.0f).sound(SoundType.WOOL).noOcclusion()));
    public static final RegistryObject<Block> PRESIDING_MASTER = templeBlock("presiding_master",
            () -> new PresidingMasterBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE)
                    .strength(-1.0f, 3600000.0f).sound(SoundType.WOOD).noOcclusion().noLootTable()));
    public static final RegistryObject<Block> SAND_PAINTING = templeBlock("sand_painting",
            () -> new SandPaintingBlock(BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ)
                    .strength(2.0f, 6.0f).sound(SoundType.STONE)));
    public static final RegistryObject<Block> AIR_INSIGNIA = templeBlock("air_insignia",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ)
                    .strength(1.5f, 6.0f).sound(SoundType.CALCITE)));
```

Append to `AirBlockEntities`:

```java
    public static final RegistryObject<BlockEntityType<com.avatarbending.block.air.entity.PresidingMasterBlockEntity>> PRESIDING_MASTER =
            BLOCK_ENTITIES.register("presiding_master", () -> BlockEntityType.Builder.of(
                    com.avatarbending.block.air.entity.PresidingMasterBlockEntity::new, AirBlocks.PRESIDING_MASTER.get()).build(null));
    public static final RegistryObject<BlockEntityType<com.avatarbending.block.air.entity.SandPaintingBlockEntity>> SAND_PAINTING =
            BLOCK_ENTITIES.register("sand_painting", () -> BlockEntityType.Builder.of(
                    com.avatarbending.block.air.entity.SandPaintingBlockEntity::new, AirBlocks.SAND_PAINTING.get()).build(null));
```

- [ ] **Step 6: Textures, blockstates, models, lang**

Insert above `main()`:

```python
@texture('block/incense_burner')
def incense_burner():
    img = Image.new('RGBA', (16, 16), (150, 110, 60, 255))  # bronze
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 15, 2], fill=(190, 150, 90, 255))
    for x in range(1, 15, 3):
        d.point((x, 8), fill=(90, 60, 30, 255))
    return img


@texture('block/wind_chimes')
def wind_chimes():
    img = Image.new('RGBA', (16, 16), CLEAR)
    d = ImageDraw.Draw(img)
    d.line([(2, 1), (13, 1)], fill=BROWN_DARK, width=2)
    for x, ln in ((3, 9), (6, 12), (9, 10), (12, 13)):
        d.line([(x, 2), (x, 2 + ln)], fill=(214, 190, 120, 255), width=1)
    return img


@texture('block/air_nomad_banner')
def air_nomad_banner():
    """Yellow cloth between two wooden poles, the insignia in orange (spec 7)."""
    img = Image.new('RGBA', (16, 16), CLEAR)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 1, 15], fill=WOOD_DARK)
    d.rectangle([14, 0, 15, 15], fill=WOOD_DARK)
    d.rectangle([2, 1, 13, 14], fill=YELLOW)
    insignia(d, 8, 7, 4, ORANGE)
    return img


@texture('block/presiding_master_top')
def presiding_master_top():
    img = woven(YELLOW, YELLOW_DARK)
    insignia(ImageDraw.Draw(img), 8, 8, 6, ORANGE_DARK)
    return img


@texture('block/presiding_master_side')
def presiding_master_side():
    img = Image.new('RGBA', (16, 16), (70, 48, 30, 255))
    ImageDraw.Draw(img).rectangle([0, 0, 15, 3], fill=ORANGE)
    return img


@texture('block/sand_painting')
def sand_painting():
    img = Image.new('RGBA', (16, 16), (214, 208, 196, 255))
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 15, 15], outline=(170, 164, 152, 255))
    return img


@texture('block/sand_grain')
def sand_grain():
    img = Image.new('RGBA', (16, 16), (255, 255, 255, 255))
    px = img.load()
    for x in range(16):
        for y in range(16):
            if (x * 7 + y * 13) % 5 == 0:
                px[x, y] = (226, 226, 226, 255)
    return img


@texture('block/air_insignia')
def air_insignia():
    img = Image.new('RGBA', (16, 16), (226, 222, 214, 255))  # calcite
    insignia(ImageDraw.Draw(img), 8, 8, 6, SKY_DARK)
    return img
```

Blockstates (all `variants`):
- `incense_burner.json`: `lit=false` and `lit=true` both → `avatarbending:block/incense_burner`
- `wind_chimes.json`: `""` → `avatarbending:block/wind_chimes`
- `air_nomad_banner.json`: `facing=north|south|west|east` → `avatarbending:block/air_nomad_banner`
  with `y` 0/180/270/90
- `presiding_master.json`: 4 facings → `avatarbending:block/presiding_master`, y 0/180/270/90
- `sand_painting.json`, `air_insignia.json`: `""` → their own model

Models:
- `incense_burner.json`:
```json
{ "textures": { "t": "avatarbending:block/incense_burner", "particle": "avatarbending:block/incense_burner" },
  "elements": [ { "from": [4, 0, 4], "to": [12, 8, 12], "faces": {
      "north": {"texture": "#t"}, "south": {"texture": "#t"}, "east": {"texture": "#t"},
      "west": {"texture": "#t"}, "up": {"texture": "#t"}, "down": {"texture": "#t"} } },
    { "from": [7.5, 8, 7.5], "to": [8.5, 10, 8.5], "faces": {
      "north": {"texture": "#t"}, "south": {"texture": "#t"}, "east": {"texture": "#t"}, "west": {"texture": "#t"} } } ] }
```
- `wind_chimes.json`: `{ "parent": "minecraft:block/cross", "render_type": "minecraft:cutout", "textures": { "cross": "avatarbending:block/wind_chimes" } }`
- `air_nomad_banner.json`:
```json
{ "render_type": "minecraft:cutout",
  "textures": { "b": "avatarbending:block/air_nomad_banner", "particle": "avatarbending:block/air_nomad_banner" },
  "elements": [ { "from": [0, 0, 7.5], "to": [16, 16, 8.5], "faces": {
      "north": {"texture": "#b"}, "south": {"texture": "#b"} } } ] }
```
- `presiding_master.json`: `{ "parent": "minecraft:block/cube_bottom_top", "textures": { "top": "avatarbending:block/presiding_master_top", "bottom": "avatarbending:block/presiding_master_side", "side": "avatarbending:block/presiding_master_side" } }`
- `sand_painting.json`: `{ "parent": "minecraft:block/cube_bottom_top", "textures": { "top": "avatarbending:block/sand_painting", "bottom": "minecraft:block/smooth_stone", "side": "minecraft:block/smooth_stone_slab_side" } }`
- `air_insignia.json`: `{ "parent": "minecraft:block/cube_column", "textures": { "end": "avatarbending:block/air_insignia", "side": "minecraft:block/calcite" } }`

Item models: `incense_burner`, `presiding_master`, `sand_painting`, `air_insignia` →
`{ "parent": "avatarbending:block/<same>" }`; `wind_chimes` and `air_nomad_banner` →
`{ "parent": "minecraft:item/generated", "textures": { "layer0": "avatarbending:block/<same>" } }`.

Lang:
```json
"block.avatarbending.incense_burner": "Incense Burner",
"block.avatarbending.wind_chimes": "Wind Chimes",
"block.avatarbending.air_nomad_banner": "Air Nomad Banner",
"block.avatarbending.presiding_master": "Presiding Master's Dais",
"block.avatarbending.sand_painting": "Sand-Painting Stone",
"block.avatarbending.air_insignia": "Air Nomad Insignia Stone",
"message.avatarbending.anointing.not_airbender": "Only an airbender is anointed here",
"message.avatarbending.anointing.barred": "The temple will not anoint one who has broken the vows",
"message.avatarbending.anointing.already_anointed": "You already bear the arrows",
"message.avatarbending.anointing.not_ready": "Pass all thirty-six tiers, or invent your own technique, before you are anointed",
"message.avatarbending.anointing.no_robe": "Enter the hall in the yellow anointing robe",
"message.avatarbending.anointing.no_incense": "The hall must be filled with burning incense",
"message.avatarbending.anointing.no_banner": "The hall must be hung with Air Nomad banners",
"message.avatarbending.anointing.no_chimes": "There are no wind chimes here for the smoke to ring",
"message.avatarbending.anointing.under_way": "An anointing is already under way",
"message.avatarbending.anointing.robe_removed": "The presiding master removes your robe. The smoke begins to move.",
"message.avatarbending.anointing.complete": "The chimes ring. You are a master airbender, and the arrows are yours."
```

- [ ] **Step 7: GameTests**

`src/main/java/com/avatarbending/gametest/air/AnointingGameTests.java`:

```java
package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.air.WindChimesBlock;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.registry.AirBlocks;
import com.avatarbending.registry.AirItems;
import com.avatarbending.world.air.AirAccess;
import com.avatarbending.world.air.AirTempleData;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AnointingGameTests {
    private static final BlockPos DAIS = new BlockPos(7, 1, 9);
    private static final BlockPos INCENSE = new BlockPos(4, 1, 7);
    private static final BlockPos BANNER = new BlockPos(11, 1, 9);
    private static final BlockPos CHIMES = new BlockPos(7, 4, 5);

    private AnointingGameTests() {}

    private static void hall(GameTestHelper h, boolean incense) {
        AirTestKit.floor(h);
        h.setBlock(DAIS, AirBlocks.PRESIDING_MASTER.get());
        if (incense) h.setBlock(INCENSE, AirBlocks.INCENSE_BURNER.get());
        h.setBlock(BANNER, AirBlocks.AIR_NOMAD_BANNER.get());
        h.setBlock(CHIMES, AirBlocks.WIND_CHIMES.get());
    }

    private static ServerPlayer candidate(GameTestHelper h, int tiers) {
        ServerPlayer p = AirTestKit.airbender(h, 7.5, 1, 7.5, MasteryTier.ADEPT);
        AirTestKit.clearTiers(p, tiers);
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(AirItems.ANOINTING_ROBE.get()));
        return p;
    }

    @GameTest(template = "empty")
    public static void chimesRungByBentSmokeEndTheCeremony(GameTestHelper h) {
        hall(h, true);
        ServerPlayer p = candidate(h, 36);
        AirTestKit.use(h, DAIS, p);
        h.assertTrue(p.getItemBySlot(EquipmentSlot.CHEST).isEmpty(), "the presiding master removes the robe");
        h.assertFalse(AirAccess.isTattooed(p), "not yet -- the chimes end the ceremony");

        ServerPlayer friend = AirTestKit.airbender(h, 5.5, 1, 7.5, MasteryTier.MASTER);
        WindChimesBlock.ringByAir(h.getLevel(), h.absolutePos(CHIMES), friend); // "the other airbenders present"

        h.assertTrue(AirAccess.isTattooed(p), "R-TATTOO: the arrows");
        h.assertTrue(AirTestKit.bender(p).getTier() == MasteryTier.MASTER, "and Master rank");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void thePresidingMasterBendsTheSmokeIfNoOneElseDoes(GameTestHelper h) {
        hall(h, true);
        ServerPlayer p = candidate(h, 36);
        AirTestKit.use(h, DAIS, p);
        h.runAtTickTime(120, () -> {
            h.assertTrue(AirAccess.isTattooed(p), "R-PRESIDING: rung within AUTO_RING_TICKS");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void thirtyFiveTiersWithoutAnInventionAreRefused(GameTestHelper h) {
        hall(h, true);
        ServerPlayer p = candidate(h, 35);
        AirTestKit.use(h, DAIS, p);
        h.assertFalse(p.getItemBySlot(EquipmentSlot.CHEST).isEmpty(), "a refused candidate keeps the robe");
        WindChimesBlock.ringByAir(h.getLevel(), h.absolutePos(CHIMES), null);
        h.assertFalse(AirAccess.isTattooed(p), "and is not anointed");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theInventionPathQualifiesAtThirty(GameTestHelper h) {
        hall(h, true);
        ServerPlayer p = candidate(h, 30);
        AirTempleData.get(h.getLevel().getServer()).addInventor(p.getUUID());
        AirTestKit.use(h, DAIS, p);
        WindChimesBlock.ringByAir(h.getLevel(), h.absolutePos(CHIMES), null);
        h.assertTrue(AirAccess.isTattooed(p), "Aang's path: tiers short of 36 plus an invention");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theBarredAreNotAnointed(GameTestHelper h) {
        hall(h, true);
        ServerPlayer barred = candidate(h, 36);
        AirAccess.setBarred(barred, true);
        AirTestKit.use(h, DAIS, barred);
        h.assertFalse(barred.getItemBySlot(EquipmentSlot.CHEST).isEmpty(), "spec 8: the barred are not anointed");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aHallWithoutIncenseIsRefused(GameTestHelper h) {
        hall(h, false);
        ServerPlayer p = candidate(h, 36);
        AirTestKit.use(h, DAIS, p);
        h.assertFalse(p.getItemBySlot(EquipmentSlot.CHEST).isEmpty(), "spec 4: the hall is filled with burning incense");
        h.succeed();
    }
}
```

`src/main/java/com/avatarbending/gametest/air/AirTempleHooksGameTests.java`:

```java
package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.air.AirDoorBlock;
import com.avatarbending.block.air.AirDoorLockBlock;
import com.avatarbending.block.air.StrawBurnerBlock;
import com.avatarbending.block.air.entity.SandPaintingBlockEntity;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.air.AirballEntity;
import com.avatarbending.item.air.SandVialItem;
import com.avatarbending.registry.AirBlocks;
import com.avatarbending.registry.AirEntities;
import com.avatarbending.world.air.AirTempleHooks;
import com.avatarbending.world.air.AirTempleHooks.AirHit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirTempleHooksGameTests {
    private AirTempleHooksGameTests() {}

    @GameTest(template = "empty")
    public static void onlyASustainedBlastDrivesThePipes(GameTestHelper h) {
        AirTestKit.floor(h);
        BlockPos lock = new BlockPos(6, 3, 6), door = new BlockPos(6, 2, 6);
        h.setBlock(door, AirBlocks.AIR_DOOR.get());
        h.setBlock(lock, AirBlocks.AIR_DOOR_LOCK.get().defaultBlockState().setValue(AirDoorLockBlock.MASTER_ONLY, false));
        ServerPlayer p = AirTestKit.airbender(h, 6.5, 1, 3.5, MasteryTier.NOVICE);
        for (int i = 0; i < 3; i++) AirTempleHooks.onAirHitsBlock(h.getLevel(), h.absolutePos(lock), p, 1f, AirHit.GUST, new Vec3(0, 0, 1));
        h.assertFalse(h.getBlockState(door).getValue(AirDoorBlock.OPEN), "a passing gust does not drive the pipes");
        for (int i = 0; i < 3; i++) AirTempleHooks.onAirHitsBlock(h.getLevel(), h.absolutePos(lock), p, 1f, AirHit.SUSTAINED, new Vec3(0, 0, 1));
        h.assertTrue(h.getBlockState(door).getValue(AirDoorBlock.OPEN), "a sustained Air Blast does (spec 5)");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theFacadeRoutesStrawAndBall(GameTestHelper h) {
        AirTestKit.floor(h);
        BlockPos burner = new BlockPos(8, 1, 6);
        h.setBlock(burner, AirBlocks.STRAW_BURNER.get());
        ServerPlayer p = AirTestKit.airbender(h, 3.5, 1, 6.5, MasteryTier.NOVICE);
        AirTempleHooks.onAirHitsBlock(h.getLevel(), h.absolutePos(burner), p, 1f, AirHit.SPIRAL, new Vec3(1, 0, 0));
        h.assertFalse(h.getBlockState(burner).getValue(StrawBurnerBlock.LIT), "a SPIRAL hit puts the fire out");

        AirballEntity ball = h.spawn(AirEntities.AIRBALL.get(), new BlockPos(3, 1, 3));
        h.assertTrue(AirTempleHooks.onAirHitsEntity(ball, new Vec3(0.5, 0, 0), p), "the ball takes the push");
        h.assertTrue(ball.getDeltaMovement().x > 0.4, "in the push's direction");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aVialPaintsAndAGustScattersThePainting(GameTestHelper h) {
        AirTestKit.floor(h);
        BlockPos stone = new BlockPos(5, 1, 5);
        h.setBlock(stone, AirBlocks.SAND_PAINTING.get());
        Item vial = ForgeRegistries.ITEMS.getValues().stream()
                .filter(i -> i instanceof SandVialItem).findFirst()
                .orElseThrow(() -> new IllegalStateException("Plan 4A registers at least one SandVialItem"));
        ServerPlayer p = AirTestKit.airbender(h, 5.5, 2, 3.5, MasteryTier.NOVICE);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(vial));
        BlockPos abs = h.absolutePos(stone);
        BlockHitResult hit = new BlockHitResult(new Vec3(abs.getX() + 0.25, abs.getY() + 1.0, abs.getZ() + 0.75), Direction.UP, abs, false);
        h.getLevel().getBlockState(abs).use(h.getLevel(), p, InteractionHand.MAIN_HAND, hit);

        SandPaintingBlockEntity be = (SandPaintingBlockEntity) h.getLevel().getBlockEntity(abs);
        h.assertTrue(be.grid().colorAt(4, 12) >= 0, "the grain lands where the vial pointed (u=4, v=12)");
        AirTempleHooks.onAirHitsBlock(h.getLevel(), abs, p, 0.5f, AirHit.GUST, new Vec3(1, 0, 0));
        h.assertTrue(be.grid().paintedCells() == 0, "impermanent: any air scatters it");
        h.succeed();
    }
}
```

- [ ] **Step 8: Build and run**

`HEAVY build --console=plain`; `HEAVY runGameTestServer --console=plain` → all pass (9 new).

- [ ] **Step 9: Break it**

1. `PresidingMasterBlockEntity.onChimesRung`: delete the `anoint(level, p)` call →
   `chimesRungByBentSmokeEndTheCeremony` fails.
2. `PresidingMasterBlockEntity.serverTick`: delete the self-ring loop → `thePresidingMasterBendsTheSmokeIfNoOneElseDoes` fails.
3. `AnointingRules.check` (Task 2): make `ready` return `cleared >= 30` → `thirtyFiveTiersWithoutAnInventionAreRefused` fails.
4. `AirTempleHooks.onAirHitsBlock`: drop the `kind == AirHit.SUSTAINED &&` guard → `onlyASustainedBlastDrivesThePipes` fails.
5. `SandPaintingBlock.use`: swap `u`/`v` → `aVialPaintsAndAGustScattersThePainting` fails.

Restore; green; record.

- [ ] **Step 10: Commit**

```bash
git add src/main/java/com/avatarbending/block/air/IncenseBurnerBlock.java \
        src/main/java/com/avatarbending/block/air/WindChimesBlock.java \
        src/main/java/com/avatarbending/block/air/AirNomadBannerBlock.java \
        src/main/java/com/avatarbending/block/air/PresidingMasterBlock.java \
        src/main/java/com/avatarbending/block/air/SandPaintingBlock.java \
        src/main/java/com/avatarbending/block/air/entity/PresidingMasterBlockEntity.java \
        src/main/java/com/avatarbending/block/air/entity/SandPaintingBlockEntity.java \
        src/main/java/com/avatarbending/client/air/SandPaintingRenderer.java \
        src/main/java/com/avatarbending/client/air/AirClientSetup.java \
        src/main/java/com/avatarbending/world/air/AnointingSite.java \
        src/main/java/com/avatarbending/world/air/AirTempleHooks.java \
        src/main/java/com/avatarbending/registry/AirBlocks.java \
        src/main/java/com/avatarbending/registry/AirBlockEntities.java \
        src/main/java/com/avatarbending/gametest/air/AnointingGameTests.java \
        src/main/java/com/avatarbending/gametest/air/AirTempleHooksGameTests.java \
        build_scripts/air/generate_air_textures.py \
        src/main/resources/assets/avatarbending/blockstates/incense_burner.json \
        src/main/resources/assets/avatarbending/blockstates/wind_chimes.json \
        src/main/resources/assets/avatarbending/blockstates/air_nomad_banner.json \
        src/main/resources/assets/avatarbending/blockstates/presiding_master.json \
        src/main/resources/assets/avatarbending/blockstates/sand_painting.json \
        src/main/resources/assets/avatarbending/blockstates/air_insignia.json \
        src/main/resources/assets/avatarbending/models/block/incense_burner.json \
        src/main/resources/assets/avatarbending/models/block/wind_chimes.json \
        src/main/resources/assets/avatarbending/models/block/air_nomad_banner.json \
        src/main/resources/assets/avatarbending/models/block/presiding_master.json \
        src/main/resources/assets/avatarbending/models/block/sand_painting.json \
        src/main/resources/assets/avatarbending/models/block/air_insignia.json \
        src/main/resources/assets/avatarbending/models/item/incense_burner.json \
        src/main/resources/assets/avatarbending/models/item/wind_chimes.json \
        src/main/resources/assets/avatarbending/models/item/air_nomad_banner.json \
        src/main/resources/assets/avatarbending/models/item/presiding_master.json \
        src/main/resources/assets/avatarbending/models/item/sand_painting.json \
        src/main/resources/assets/avatarbending/models/item/air_insignia.json \
        src/main/resources/assets/avatarbending/textures/block/incense_burner.png \
        src/main/resources/assets/avatarbending/textures/block/wind_chimes.png \
        src/main/resources/assets/avatarbending/textures/block/air_nomad_banner.png \
        src/main/resources/assets/avatarbending/textures/block/presiding_master_top.png \
        src/main/resources/assets/avatarbending/textures/block/presiding_master_side.png \
        src/main/resources/assets/avatarbending/textures/block/sand_painting.png \
        src/main/resources/assets/avatarbending/textures/block/sand_grain.png \
        src/main/resources/assets/avatarbending/textures/block/air_insignia.png \
        src/main/resources/assets/avatarbending/lang/en_us.json
git commit -m "feat(air-world): anointing ceremony, sand painting, and the 4B temple hook facade

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---
### Task 10: Scrolls for all sixteen techniques, and the temple loot tables

Master spec 8: Novice scrolls from common settlement loot, Adept scrolls from rarer structures,
Master techniques "taught only by that nation's master NPC". Following 1E's resolution, all
sixteen scroll items are registered (so `/give` works for admin testing and the data is
complete), but **only Novice (#1-5) and Adept (#6-10) scrolls appear in any loot table**; the
six Master scrolls are never looted — the master seat (Task 8) is the only way in play.

**Files:**
- Modify: `src/main/java/com/avatarbending/registry/AirItems.java` (append 16 scrolls)
- Modify: `build_scripts/air/generate_air_textures.py` (scroll textures)
- Create: `src/main/resources/assets/avatarbending/models/item/scroll_<16 names>.json`
- Create: `src/main/resources/data/avatarbending/loot_tables/chests/summit_temple_novice.json`
- Create: `src/main/resources/data/avatarbending/loot_tables/chests/hanging_temple_adept.json`
- Modify: `en_us.json`
- Test: `src/main/java/com/avatarbending/gametest/air/AirWorldDataGameTests.java` (created here; Tasks 11-12 extend it)

**Interfaces:**
- Consumes: `ScrollItem(Item.Properties, String abilityId)`, `AirItems.ITEMS`
- Produces: `AirItems.SCROLL_<NAME>` for the 16 ids; `AirItems.NOVICE_SCROLLS`, `ADEPT_SCROLLS`,
  `MASTER_SCROLLS` (`List<RegistryObject<Item>>`); loot tables
  `avatarbending:chests/summit_temple_novice`, `avatarbending:chests/hanging_temple_adept`
  (Tasks 11-12 place chests with these ids)

- [ ] **Step 1: Register the scrolls (append to `AirItems`)**

```java
    // ==== Plan 4C: scrolls (spec 2 tiers; Master scrolls are never looted -- master spec 8) ====
    private static RegistryObject<Item> airScroll(String name) {
        return ITEMS.register("scroll_" + name, () -> new com.avatarbending.item.ScrollItem(
                new Item.Properties().stacksTo(1), "avatarbending:" + name));
    }

    // Novice -- common scrolls (summit temple)
    public static final RegistryObject<Item> SCROLL_AIR_BLAST = airScroll("air_blast");
    public static final RegistryObject<Item> SCROLL_AIR_BALL = airScroll("air_ball");
    public static final RegistryObject<Item> SCROLL_AIR_SHIELD = airScroll("air_shield");
    public static final RegistryObject<Item> SCROLL_AIR_SWIPE = airScroll("air_swipe");
    public static final RegistryObject<Item> SCROLL_AIR_PULL = airScroll("air_pull");
    // Adept -- rare scrolls (the Hanging Temple's Great Library)
    public static final RegistryObject<Item> SCROLL_WIND_RUN = airScroll("wind_run");
    public static final RegistryObject<Item> SCROLL_AIR_BOMB = airScroll("air_bomb");
    public static final RegistryObject<Item> SCROLL_BREATH_OF_WIND = airScroll("breath_of_wind");
    public static final RegistryObject<Item> SCROLL_DIRECTED_FUNNEL = airScroll("directed_funnel");
    public static final RegistryObject<Item> SCROLL_AIRCUPRESSURE = airScroll("aircupressure");
    // Master -- registered for completeness only; taught by the master seat
    public static final RegistryObject<Item> SCROLL_AIR_SCOOTER = airScroll("air_scooter");
    public static final RegistryObject<Item> SCROLL_AIR_SPOUT = airScroll("air_spout");
    public static final RegistryObject<Item> SCROLL_TORNADO = airScroll("tornado");
    public static final RegistryObject<Item> SCROLL_AIR_BLADES = airScroll("air_blades");
    public static final RegistryObject<Item> SCROLL_CONCUSSIVE_WAKE = airScroll("concussive_wake");
    public static final RegistryObject<Item> SCROLL_SPIRITUAL_PROJECTION = airScroll("spiritual_projection");

    public static final java.util.List<RegistryObject<Item>> NOVICE_SCROLLS = java.util.List.of(
            SCROLL_AIR_BLAST, SCROLL_AIR_BALL, SCROLL_AIR_SHIELD, SCROLL_AIR_SWIPE, SCROLL_AIR_PULL);
    public static final java.util.List<RegistryObject<Item>> ADEPT_SCROLLS = java.util.List.of(
            SCROLL_WIND_RUN, SCROLL_AIR_BOMB, SCROLL_BREATH_OF_WIND, SCROLL_DIRECTED_FUNNEL, SCROLL_AIRCUPRESSURE);
    public static final java.util.List<RegistryObject<Item>> MASTER_SCROLLS = java.util.List.of(
            SCROLL_AIR_SCOOTER, SCROLL_AIR_SPOUT, SCROLL_TORNADO, SCROLL_AIR_BLADES,
            SCROLL_CONCUSSIVE_WAKE, SCROLL_SPIRITUAL_PROJECTION);
```

`airScroll` is a static method, so field initialisers may call it regardless of textual order.

- [ ] **Step 2: Scroll textures (insert above `main()`)**

The tier is the band colour, this mod's own convention (canon gives no scroll look): Novice
orange, Adept yellow, Master sky blue — the Air Nomad palette of spec 6.

```python
AIR_SCROLLS = {
    'air_blast': 'novice', 'air_ball': 'novice', 'air_shield': 'novice', 'air_swipe': 'novice',
    'air_pull': 'novice',
    'wind_run': 'adept', 'air_bomb': 'adept', 'breath_of_wind': 'adept', 'directed_funnel': 'adept',
    'aircupressure': 'adept',
    'air_scooter': 'master', 'air_spout': 'master', 'tornado': 'master', 'air_blades': 'master',
    'concussive_wake': 'master', 'spiritual_projection': 'master',
}
SCROLL_BAND = {'novice': ORANGE, 'adept': YELLOW, 'master': SKY_DARK}


def scroll_texture(tier):
    img = Image.new('RGBA', (16, 16), CLEAR)
    d = ImageDraw.Draw(img)
    d.rectangle([2, 1, 13, 14], fill=CREAM)             # the bamboo-paper sheet
    d.rectangle([1, 0, 14, 1], fill=WOOD_DARK)          # rollers
    d.rectangle([1, 14, 14, 15], fill=WOOD_DARK)
    d.rectangle([2, 6, 13, 9], fill=SCROLL_BAND[tier])  # tier band
    insignia(d, 8, 7, 2, BROWN_DARK)
    return img


for _name, _tier in AIR_SCROLLS.items():
    TEXTURES.append(('item/scroll_' + _name, (lambda t=_tier: scroll_texture(t))))
```

Run: `python build_scripts/air/generate_air_textures.py` (writes 16 scroll PNGs among the rest).

- [ ] **Step 3: Item models (16 files)**

```bash
cd C:/Users/alonl/avatar_wt/phase-4-air
for n in air_blast air_ball air_shield air_swipe air_pull wind_run air_bomb breath_of_wind \
         directed_funnel aircupressure air_scooter air_spout tornado air_blades concussive_wake \
         spiritual_projection; do
  printf '{ "parent": "minecraft:item/generated", "textures": { "layer0": "avatarbending:item/scroll_%s" } }\n' "$n" \
    > "src/main/resources/assets/avatarbending/models/item/scroll_$n.json"
done
ls src/main/resources/assets/avatarbending/models/item/scroll_*.json | grep -v fire_fists | wc -l
```

Expected: `16`.

- [ ] **Step 4: Loot tables**

`data/avatarbending/loot_tables/chests/summit_temple_novice.json` — scrolls plus the modest,
vegetarian stores of a monastery (spec 8 vegetarianism; no meat, no weapons, no wealth):

```json
{
  "type": "minecraft:chest",
  "pools": [
    {
      "rolls": { "type": "minecraft:uniform", "min": 1, "max": 2 },
      "entries": [
        { "type": "minecraft:item", "name": "avatarbending:scroll_air_blast", "weight": 1 },
        { "type": "minecraft:item", "name": "avatarbending:scroll_air_ball", "weight": 1 },
        { "type": "minecraft:item", "name": "avatarbending:scroll_air_shield", "weight": 1 },
        { "type": "minecraft:item", "name": "avatarbending:scroll_air_swipe", "weight": 1 },
        { "type": "minecraft:item", "name": "avatarbending:scroll_air_pull", "weight": 1 }
      ]
    },
    {
      "rolls": { "type": "minecraft:uniform", "min": 2, "max": 4 },
      "entries": [
        { "type": "minecraft:item", "name": "minecraft:apple", "weight": 3,
          "functions": [ { "function": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 1, "max": 3 } } ] },
        { "type": "minecraft:item", "name": "minecraft:sweet_berries", "weight": 3,
          "functions": [ { "function": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 2, "max": 6 } } ] },
        { "type": "minecraft:item", "name": "minecraft:paper", "weight": 2 },
        { "type": "minecraft:item", "name": "minecraft:candle", "weight": 1 },
        { "type": "minecraft:item", "name": "minecraft:string", "weight": 1 }
      ]
    }
  ]
}
```

`data/avatarbending/loot_tables/chests/hanging_temple_adept.json` — the Great Library (spec 5:
"texts ... carved into clay or inked on bamboo"):

```json
{
  "type": "minecraft:chest",
  "pools": [
    {
      "rolls": { "type": "minecraft:uniform", "min": 1, "max": 2 },
      "entries": [
        { "type": "minecraft:item", "name": "avatarbending:scroll_wind_run", "weight": 1 },
        { "type": "minecraft:item", "name": "avatarbending:scroll_air_bomb", "weight": 1 },
        { "type": "minecraft:item", "name": "avatarbending:scroll_breath_of_wind", "weight": 1 },
        { "type": "minecraft:item", "name": "avatarbending:scroll_directed_funnel", "weight": 1 },
        { "type": "minecraft:item", "name": "avatarbending:scroll_aircupressure", "weight": 1 }
      ]
    },
    {
      "rolls": { "type": "minecraft:uniform", "min": 1, "max": 3 },
      "entries": [
        { "type": "minecraft:item", "name": "minecraft:clay_ball", "weight": 2,
          "functions": [ { "function": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 1, "max": 4 } } ] },
        { "type": "minecraft:item", "name": "minecraft:bamboo", "weight": 2,
          "functions": [ { "function": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 2, "max": 6 } } ] },
        { "type": "minecraft:item", "name": "minecraft:paper", "weight": 2 },
        { "type": "minecraft:item", "name": "minecraft:book", "weight": 1 }
      ]
    }
  ]
}
```

- [ ] **Step 5: Lang (append)**

```json
"item.avatarbending.scroll_air_blast": "Scroll: Air Blast",
"item.avatarbending.scroll_air_ball": "Scroll: Air Ball",
"item.avatarbending.scroll_air_shield": "Scroll: Air Shield",
"item.avatarbending.scroll_air_swipe": "Scroll: Air Swipe",
"item.avatarbending.scroll_air_pull": "Scroll: Air Pull",
"item.avatarbending.scroll_wind_run": "Scroll: Wind Run",
"item.avatarbending.scroll_air_bomb": "Scroll: Air Bomb",
"item.avatarbending.scroll_breath_of_wind": "Scroll: Breath of Wind",
"item.avatarbending.scroll_directed_funnel": "Scroll: Directed Funnel",
"item.avatarbending.scroll_aircupressure": "Scroll: Aircupressure",
"item.avatarbending.scroll_air_scooter": "Scroll: Air Scooter",
"item.avatarbending.scroll_air_spout": "Scroll: Air Spout",
"item.avatarbending.scroll_tornado": "Scroll: Tornado",
"item.avatarbending.scroll_air_blades": "Scroll: Air Blades",
"item.avatarbending.scroll_concussive_wake": "Scroll: Concussive Wake",
"item.avatarbending.scroll_spiritual_projection": "Scroll: Spiritual Projection"
```

(`ability.avatarbending.<id>` names belong to Plan 4B, which registers the abilities.)

- [ ] **Step 6: GameTests — loot data is real and tiered**

`src/main/java/com/avatarbending/gametest/air/AirWorldDataGameTests.java`:

```java
package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.item.ScrollItem;
import com.avatarbending.registry.AirItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.loot.LootDataType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.RegistryObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

/** The air-world data files are loaded by the real server: loot tables, and (Tasks 11-12) templates and worldgen. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirWorldDataGameTests {
    static final ResourceLocation NOVICE = new ResourceLocation(AvatarBending.MODID, "chests/summit_temple_novice");
    static final ResourceLocation ADEPT = new ResourceLocation(AvatarBending.MODID, "chests/hanging_temple_adept");

    private AirWorldDataGameTests() {}

    static String read(MinecraftServer server, ResourceLocation file) {
        try (BufferedReader r = server.getResourceManager().getResource(file)
                .orElseThrow(() -> new IllegalStateException("missing resource " + file)).openAsReader()) {
            return r.lines().collect(Collectors.joining("\n"));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String id(RegistryObject<Item> item) { return item.getId().toString(); }

    @GameTest(template = "empty")
    public static void bothTempleLootTablesLoad(GameTestHelper h) {
        var keys = h.getLevel().getServer().getLootData().getKeys(LootDataType.TABLE);
        h.assertTrue(keys.contains(NOVICE), "summit novice table must parse and load");
        h.assertTrue(keys.contains(ADEPT), "hanging adept table must parse and load");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void lootIsTieredAndNoMasterScrollIsEverLooted(GameTestHelper h) {
        MinecraftServer s = h.getLevel().getServer();
        String novice = read(s, new ResourceLocation(AvatarBending.MODID, "loot_tables/chests/summit_temple_novice.json"));
        String adept = read(s, new ResourceLocation(AvatarBending.MODID, "loot_tables/chests/hanging_temple_adept.json"));
        for (RegistryObject<Item> n : AirItems.NOVICE_SCROLLS) {
            h.assertTrue(novice.contains("\"" + id(n) + "\""), id(n) + " is summit loot");
            h.assertFalse(adept.contains("\"" + id(n) + "\""), id(n) + " is not library loot");
        }
        for (RegistryObject<Item> a : AirItems.ADEPT_SCROLLS) {
            h.assertTrue(adept.contains("\"" + id(a) + "\""), id(a) + " is library loot");
            h.assertFalse(novice.contains("\"" + id(a) + "\""), id(a) + " is not summit loot");
        }
        for (RegistryObject<Item> m : AirItems.MASTER_SCROLLS) {
            h.assertFalse(novice.contains(id(m)) || adept.contains(id(m)),
                    "master spec 8: " + id(m) + " must never be looted");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void everyScrollTeachesItsOwnTechnique(GameTestHelper h) {
        List<RegistryObject<Item>> all = new java.util.ArrayList<>(AirItems.NOVICE_SCROLLS);
        all.addAll(AirItems.ADEPT_SCROLLS);
        all.addAll(AirItems.MASTER_SCROLLS);
        h.assertTrue(all.size() == 16, "sixteen techniques, sixteen scrolls");
        for (RegistryObject<Item> ro : all) {
            ScrollItem scroll = (ScrollItem) ro.get();
            String expected = "avatarbending:" + ro.getId().getPath().substring("scroll_".length());
            h.assertTrue(scroll.abilityId().equals(expected), ro.getId() + " must teach " + expected);
        }
        h.succeed();
    }
}
```

- [ ] **Step 7: Build and run**

`HEAVY build --console=plain`; `HEAVY runGameTestServer --console=plain` → all pass (3 new).

- [ ] **Step 8: Break it**

1. Add `{ "type": "minecraft:item", "name": "avatarbending:scroll_tornado" }` to the adept table →
   `lootIsTieredAndNoMasterScrollIsEverLooted` fails.
2. Introduce a JSON syntax error (delete a closing brace) in the novice table →
   `bothTempleLootTablesLoad` fails (and the server logs the parse error at error level).
3. In `airScroll`, pass `"avatarbending:air_" + name` → `everyScrollTeachesItsOwnTechnique` fails.

Restore; green; record.

- [ ] **Step 9: Commit**

```bash
git add src/main/java/com/avatarbending/registry/AirItems.java \
        src/main/java/com/avatarbending/gametest/air/AirWorldDataGameTests.java \
        build_scripts/air/generate_air_textures.py \
        src/main/resources/assets/avatarbending/models/item/scroll_air_blast.json \
        src/main/resources/assets/avatarbending/models/item/scroll_air_ball.json \
        src/main/resources/assets/avatarbending/models/item/scroll_air_shield.json \
        src/main/resources/assets/avatarbending/models/item/scroll_air_swipe.json \
        src/main/resources/assets/avatarbending/models/item/scroll_air_pull.json \
        src/main/resources/assets/avatarbending/models/item/scroll_wind_run.json \
        src/main/resources/assets/avatarbending/models/item/scroll_air_bomb.json \
        src/main/resources/assets/avatarbending/models/item/scroll_breath_of_wind.json \
        src/main/resources/assets/avatarbending/models/item/scroll_directed_funnel.json \
        src/main/resources/assets/avatarbending/models/item/scroll_aircupressure.json \
        src/main/resources/assets/avatarbending/models/item/scroll_air_scooter.json \
        src/main/resources/assets/avatarbending/models/item/scroll_air_spout.json \
        src/main/resources/assets/avatarbending/models/item/scroll_tornado.json \
        src/main/resources/assets/avatarbending/models/item/scroll_air_blades.json \
        src/main/resources/assets/avatarbending/models/item/scroll_concussive_wake.json \
        src/main/resources/assets/avatarbending/models/item/scroll_spiritual_projection.json \
        src/main/resources/assets/avatarbending/textures/item/scroll_air_*.png \
        src/main/resources/assets/avatarbending/textures/item/scroll_wind_run.png \
        src/main/resources/assets/avatarbending/textures/item/scroll_breath_of_wind.png \
        src/main/resources/assets/avatarbending/textures/item/scroll_directed_funnel.png \
        src/main/resources/assets/avatarbending/textures/item/scroll_aircupressure.png \
        src/main/resources/assets/avatarbending/textures/item/scroll_tornado.png \
        src/main/resources/assets/avatarbending/textures/item/scroll_concussive_wake.png \
        src/main/resources/assets/avatarbending/textures/item/scroll_spiritual_projection.png \
        src/main/resources/data/avatarbending/loot_tables/chests/summit_temple_novice.json \
        src/main/resources/data/avatarbending/loot_tables/chests/hanging_temple_adept.json \
        src/main/resources/assets/avatarbending/lang/en_us.json
git commit -m "feat(air-world): scrolls for all 16 air techniques; tiered temple loot, no Master loot

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---
### Task 11: The Summit Air Temple — three jigsaw pieces, rendered, placed

Spec 5 "Summit Air Temple (common settlement)", a composite of the Southern and Northern
temples on a mountain peak. Every listed feature has a function below, named after it. The
southern, **blue, elaborately decorated** spires are used (spec 5 "Spire colour, corrected").

**Scale (labelled deviation — canon gives no dimensions):** core 80 x 80, training wing
68 x 56, garden 56 x 79 (seven terraced bands descending 34 blocks), joined by jigsaw (R-COMPOSE). The airball court
is 25 x 15 (canon ≈ 70 x 40 ft, 120+ poles 15-25 ft tall, ~2 ft wide → 5-8 blocks tall, 1 wide).
The sanctuary is a 19-wide, 30-tall cylinder with 20 Avatar statues on a 1.25-turn helix.

**Files:**
- Create: `build_scripts/air/generate_summit_temple.py`
- Create: `build_scripts/air/shots_summit.json`
- Create (generated): `src/main/resources/data/avatarbending/structures/air/{summit_core,summit_training,summit_garden}.nbt`
- Create (generated): `src/main/resources/data/avatarbending/air_worldgen_manifest.json`
- Create: `src/main/resources/data/avatarbending/worldgen/structure/summit_air_temple.json`
- Create: `src/main/resources/data/avatarbending/worldgen/structure_set/summit_air_temple.json`
- Create: `src/main/resources/data/avatarbending/worldgen/template_pool/air/{summit_core,summit_training,summit_garden}.json`
- Create: `src/main/resources/data/avatarbending/tags/worldgen/biome/has_structure/summit_air_temple.json`
- Modify: `src/main/java/com/avatarbending/gametest/air/AirWorldDataGameTests.java` (manifest + worldgen tests)

**Interfaces:**
- Consumes: `air_nbt` (Task 1); every temple block id and property from Tasks 3-9
  (`trial_mat[kind,role]`, `trial_hazard[hazard]`, `trial_checkpoint[marker,index]`,
  `air_ambience[ambience]`, `meditation_mat[zephyr]`, `bagua_centre`, `straw_burner[lit]`,
  `straw_bundle[burning]`, `gate_panel`, `airball_goal[facing]`, `air_door[facing,open]`,
  `air_door_lock[facing,master_only]`, `air_door_bellows[facing]`, `incense_burner[lit]`,
  `wind_chimes`, `air_nomad_banner[facing]`, `sand_painting`, `air_insignia`); loot id
  `avatarbending:chests/summit_temple_novice`; 4A's `avatarbending:moon_peach` (default state)
- Produces: templates `avatarbending:air/summit_core|summit_training|summit_garden`; structure
  `avatarbending:summit_air_temple`; the manifest (R-MANIFEST)

- [ ] **Step 1: Write `build_scripts/air/generate_summit_temple.py`**

```python
"""Summit Air Temple (spec 5), three jigsaw pieces (ruling R-COMPOSE).

    summit_core      START: two crossing wind hallways (the movement spine), cloisters with
                     dormitory cells, the Avatar's quarters, the crematorium, the leaf-shaped
                     courtyard with five flying-bison statues, the sanctuary, blue spires
    summit_training  EAST child: airbending gates, bamboo pole field, Bagua Circle, obstacle
                     course, straw-bundle exercise, meditation terrace, airball arena, bison pen,
                     glider landing platform
    summit_garden    SOUTH child: the Floating Garden on the mountainside and the long
                     meditation-maze path that climbs to the temple's earthbound entrance

x = east, z = south, y = up. FLOOR = 8 is the terrace in core and training; the structure JSON
sinks the start piece by 8 so the terrace sits at grade and the rock skirt below reads as the
peak. Deterministic: no RNG, only air_nbt.noise.

    python build_scripts/air/generate_summit_temple.py
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from air_nbt import (PALE, ROCK, PATH, BEAM, FLOOR_WOOD, COLUMN, COLUMN_CAP, BLUE_SPIRE, BLUE_BAND,
                     BLUE_TRIM, noise, tex, put, fill, fill_tex, stair, slab, chest, disc,
                     cylinder_shell, clear_cylinder, cone, helix, jigsaw, crop, cut_near_half, merge,
                     write, write_preview, assert_reachable)

FLOOR = 8
AIR = ('minecraft:air', None, None)
LOOT = 'avatarbending:chests/summit_temple_novice'
TERRACE = [('minecraft:polished_diorite', 3), ('minecraft:calcite', 2), ('minecraft:diorite', 1)]
HEDGE = ('minecraft:azalea_leaves', {'persistent': 'true', 'distance': '1', 'waterlogged': 'false'})
ROBES = ['minecraft:orange_terracotta', 'minecraft:blue_terracotta',   # Avatar Cycle order:
         'minecraft:green_terracotta', 'minecraft:red_terracotta']      # air, water, earth, fire


# ---- shared pieces ----------------------------------------------------------------------------

def skirt(b, x0, z0, x1, z1, depth=FLOOR):
    """Tapered rock under a rectangular terrace: full at the top, pulled in with depth, so the
    temple sits on a peak rather than a plinth (spec 5 'part of their natural surroundings')."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            inset = min(x - x0, x1 - x, z - z0, z1 - z)
            for y in range(0, depth):
                if inset >= (depth - 1 - y) * 1.3 - noise(x, y, z, 11) * 2.5:
                    b[(x, y, z)] = (tex(ROCK, x, y, z, 12), None, None)


def terrace(b, x0, z0, x1, z1):
    fill_tex(b, x0, FLOOR, z0, x1, FLOOR, z1, TERRACE, salt=21)
    for x in range(x0, x1 + 1):                      # a low slab parapet around the edge
        for z in (z0, z1):
            slab(b, (x, FLOOR + 1, z), 'minecraft:polished_diorite_slab')
    for z in range(z0, z1 + 1):
        for x in (x0, x1):
            slab(b, (x, FLOOR + 1, z), 'minecraft:polished_diorite_slab')


def column(b, x, z, y0, y1):
    """An ochre/orange column (y0..y1-1) with a yellow capital at y1 (spec 5 palette)."""
    for y in range(y0, y1):
        put(b, (x, y, z), COLUMN)
    put(b, (x, y1, z), COLUMN_CAP)


def doorway(b, x0, z0, x1, z1, height=3):
    """Cut a walkable opening through a wall (floor level +1 .. +height)."""
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for z in range(min(z0, z1), max(z0, z1) + 1):
            for y in range(FLOOR + 1, FLOOR + 1 + height):
                b[(x, y, z)] = AIR


def pagoda_roof(b, x0, z0, x1, z1, y, stairs='minecraft:dark_oak_stairs', cap='minecraft:dark_oak_slab'):
    """Two sweeping eave courses stepping in, then a slab cap (1E's proven roof)."""
    for i, (ex0, ez0, ex1, ez1) in enumerate([(x0 - 1, z0 - 1, x1 + 1, z1 + 1), (x0, z0, x1, z1)]):
        yy = y + i
        for x in range(ex0, ex1 + 1):
            stair(b, (x, yy, ez0), stairs, 'south')
            stair(b, (x, yy, ez1), stairs, 'north')
        for z in range(ez0 + 1, ez1):
            stair(b, (ex0, yy, z), stairs, 'east')
            stair(b, (ex1, yy, z), stairs, 'west')
    for x in range(x0 + 1, x1):
        for z in range(z0 + 1, z1):
            slab(b, (x, y + 1, z), cap)


def blue_spire(b, cx, cz, base, height=12, r0=4.0):
    """Southern temple spire: blue terracotta, glazed decorative bands every third course, a
    gilded ring at the base and a rod finial -- 'blue, elaborately decorated' (spec 5)."""
    cylinder_shell(b, cx, cz, base, base, r0 + 0.5, BLUE_TRIM)
    cone(b, cx, cz, base + 1, height, r0, BLUE_SPIRE, salt=31, band=BLUE_BAND, band_every=3,
         tip='minecraft:lightning_rod')


def spire_tower(b, cx, cz, top, r=3):
    fill(b, cx - r, FLOOR, cz - r, cx + r, FLOOR, cz + r, 'minecraft:polished_diorite')
    cylinder_shell(b, cx, cz, FLOOR + 1, top, r, PALE, salt=33)
    clear_cylinder(b, cx, cz, FLOOR + 1, top, r)
    for y in range(FLOOR + 1, top, 6):               # a ring of window slits every six blocks
        for dx, dz in ((r, 0), (-r, 0), (0, r), (0, -r)):
            b[(cx + dx, y + 2, cz + dz)] = AIR
    put(b, (cx, FLOOR + 1, cz), 'minecraft:lantern')
    disc(b, cx, top, cz, r, 'minecraft:dark_oak_planks')
    blue_spire(b, cx, cz, top + 1, height=12, r0=r + 1.0)


def bison_statue(b, x, y, z, fx, fz):
    """A flying-bison statue (spec 5 Northern temple; spec 7 bison look): six legs, broad white
    body, flat tail, head with two horns, the brown arrow from tail to forehead."""
    rx, rz = -fz, fx                                  # right-hand vector

    def at(i, j):
        return x + fx * i + rx * j, z + fz * i + rz * j

    for i in range(-3, 4):                            # pedestal
        for j in range(-2, 3):
            px, pz = at(i, j)
            put(b, (px, y, pz), 'minecraft:stone_bricks')
    for i in (-2, 0, 2):                              # six legs, three per side
        for j in (-1, 1):
            px, pz = at(i, j)
            put(b, (px, y + 1, pz), 'minecraft:calcite')
    for i in range(-2, 3):                            # body 5 long x 3 wide x 2 tall
        for j in range(-1, 2):
            for dy in (2, 3):
                px, pz = at(i, j)
                put(b, (px, y + dy, pz), tex([('minecraft:white_wool', 3), ('minecraft:calcite', 1)],
                                             px, y + dy, pz, 41))
    for j in range(-1, 2):                            # head
        px, pz = at(3, j)
        put(b, (px, y + 2, pz), 'minecraft:calcite')
        put(b, (px, y + 3, pz), 'minecraft:white_wool')
    for j in (-1, 1):                                 # two horns
        px, pz = at(3, j)
        put(b, (px, y + 4, pz), 'minecraft:bone_block')
    px, pz = at(-3, 0)                                # flat, manatee-like tail
    slab(b, (px, y + 2, pz), 'minecraft:polished_diorite_slab', 'top')
    for i in range(-2, 4):                            # the brown arrow, tail to forehead
        px, pz = at(i, 0)
        put(b, (px, y + 3, pz), 'minecraft:brown_terracotta')


# ---- core (start piece) -------------------------------------------------------------------------

def wind_hallway(b, axis, centre, lo, hi, cross=None):
    """Spec 5: 'long, tall, open-ended corridors that visibly channel air' -- the movement spine.
    5 wide x 10 tall inside, window arches every 6, slatted roof beams, open at both ends.
    `cross` = (t0, t1): where the other hallway's interior crosses, no side wall is built."""
    for t in range(lo, hi + 1):
        crossing = cross is not None and cross[0] <= t <= cross[1]
        for s in range(-3, 4):
            x, z = (centre + s, t) if axis == 'z' else (t, centre + s)
            b[(x, FLOOR, z)] = (tex(PATH, x, FLOOR, z, 5), None, None)
            for y in range(FLOOR + 1, FLOOR + 12):
                if abs(s) == 3 and not crossing:
                    if t % 6 in (2, 3) and FLOOR + 3 <= y <= FLOOR + 7:
                        b[(x, y, z)] = AIR                       # arched window: the wind's way in
                    elif t % 6 == 0:
                        b[(x, y, z)] = (COLUMN if y < FLOOR + 10 else COLUMN_CAP, None, None)
                    else:
                        b[(x, y, z)] = (tex(PALE, x, y, z, 6), None, None)
                else:
                    b[(x, y, z)] = AIR
            if t % 2 == 0:
                b[(x, FLOOR + 11, z)] = (BEAM, {'axis': 'x' if axis == 'z' else 'z'}, None)
        if t % 10 == 5 and not crossing:
            cx, cz = (centre, t) if axis == 'z' else (t, centre)
            put(b, (cx, FLOOR + 5, cz), 'avatarbending:air_ambience', {'ambience': 'wind_hallway'})


def crossing_pavilion(b):
    """Where the hallways cross: a square hall open on four sides under the tallest spire."""
    for (x, z) in ((35, 35), (35, 45), (45, 35), (45, 45)):
        column(b, x, z, FLOOR + 1, FLOOR + 11)
    fill(b, 35, FLOOR + 12, 35, 45, FLOOR + 12, 45, 'minecraft:dark_oak_planks')
    pagoda_roof(b, 35, 35, 45, 45, FLOOR + 13)
    blue_spire(b, 40, 40, FLOOR + 15, height=16, r0=5.0)


def glide_run(b):
    """WIND_HALLWAY_GLIDE (R-TIERS): a launch balcony at the north mouth of the N-S hallway and
    ten numbered wind rings down its length, flown on the glider (spec 3, 5)."""
    fill(b, 38, FLOOR + 8, 1, 42, FLOOR + 8, 3, 'minecraft:dark_oak_planks')
    for y in range(FLOOR + 1, FLOOR + 9):             # on the west wall's inner face
        put(b, (38, y, 4), 'minecraft:ladder', {'facing': 'east', 'waterlogged': 'false'})
    put(b, (40, FLOOR + 9, 2), 'avatarbending:trial_mat', {'kind': 'glide', 'role': 'start'})
    for i in range(10):
        put(b, (40, FLOOR + 7 - i // 4, 8 + 6 * i), 'avatarbending:trial_checkpoint',
            {'marker': 'wind_ring', 'index': str(i)})


def cloisters(b):
    """Spec 5: 'cloisters housing dormitory cells for airbenders-in-training', around an
    open-spaced, simple garden. Cells line the north and west; the walk has orange columns."""
    x0, z0, x1, z1 = 6, 6, 34, 34
    for x in range(x0, x0 + 26):                      # north row: 5 cells, walls every 5
        for z in range(z0, z0 + 5):
            wall = z in (z0, z0 + 4) or (x - x0) % 5 == 0
            for y in range(FLOOR + 1, FLOOR + 5):
                b[(x, y, z)] = (tex(PALE, x, y, z, 51), None, None) if wall else AIR
            slab(b, (x, FLOOR + 5, z), 'minecraft:dark_oak_slab')
    for z in range(z0 + 4, z0 + 30):                  # west row: 5 cells
        for x in range(x0, x0 + 5):
            wall = x in (x0, x0 + 4) or (z - z0 - 4) % 5 == 0
            for y in range(FLOOR + 1, FLOOR + 5):
                b[(x, y, z)] = (tex(PALE, x, y, z, 52), None, None) if wall else AIR
            slab(b, (x, FLOOR + 5, z), 'minecraft:dark_oak_slab')
    for k in range(5):
        cx, cz = x0 + 2 + 5 * k, z0 + 2              # north cell, door to the south
        doorway(b, cx, cz + 2, cx, cz + 2, height=2)
        put(b, (cx, FLOOR + 1, cz), 'minecraft:white_carpet')          # bedroll
        put(b, (cx - 1, FLOOR + 1, cz), 'minecraft:white_carpet')
        put(b, (cx + 1, FLOOR + 1, cz), 'minecraft:lantern')
        if k == 2:
            chest(b, (cx + 1, FLOOR + 1, cz - 1), 'south', LOOT)
        wx, wz = x0 + 2, z0 + 6 + 5 * k              # west cell, door to the east
        doorway(b, wx + 2, wz, wx + 2, wz, height=2)
        put(b, (wx, FLOOR + 1, wz), 'minecraft:white_carpet')
        put(b, (wx, FLOOR + 1, wz - 1), 'minecraft:white_carpet')
        put(b, (wx, FLOOR + 1, wz + 1), 'minecraft:lantern')
        if k == 3:
            chest(b, (wx - 1, FLOOR + 1, wz + 1), 'east', LOOT)
    for x in range(x0 + 5, x1 + 1):                   # covered walks
        for z in range(z0 + 5, z0 + 8):
            slab(b, (x, FLOOR + 4, z), 'minecraft:dark_oak_slab', 'top')
        if x % 3 == 0:
            column(b, x, z0 + 7, FLOOR + 1, FLOOR + 3)
    for z in range(z0 + 8, z1 + 1):
        for x in range(x0 + 5, x0 + 8):
            slab(b, (x, FLOOR + 4, z), 'minecraft:dark_oak_slab', 'top')
        if z % 3 == 0:
            column(b, x0 + 7, z, FLOOR + 1, FLOOR + 3)
    for x in range(x0 + 8, x1):                       # the open, simple garden
        for z in range(z0 + 8, z1):
            put(b, (x, FLOOR, z), 'minecraft:grass_block')
            n = noise(x, FLOOR, z, 53)
            if n < 0.04:
                put(b, (x, FLOOR + 1, z), 'minecraft:azalea')
            elif n < 0.06:
                put(b, (x, FLOOR + 1, z), tex([('minecraft:andesite', 1), ('minecraft:cobblestone', 1)], x, 1, z, 54))
    put(b, (24, FLOOR + 1, 24), 'minecraft:stone_bricks')
    put(b, (24, FLOOR + 2, 24), 'minecraft:lantern')


def avatar_quarters(b):
    """Spec 5: dark wood floor carpeted with bison wool woven into Air Nomad whorls, orange
    columns, a reflective pool, and a blank stone surface surrounded by vials of coloured sand.
    Its door answers to any airbender; the bellows are the mechanist's route (R-DOORS)."""
    x0, z0, x1, z1 = 48, 8, 68, 26
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            b[(x, FLOOR, z)] = (tex(FLOOR_WOOD, x, FLOOR, z, 61), None, None)
            edge = x in (x0, x1) or z in (z0, z1)
            for y in range(FLOOR + 1, FLOOR + 7):
                if not edge:
                    b[(x, y, z)] = AIR
                elif x in (x0, x1) and z in (z0, z1):
                    b[(x, y, z)] = (BEAM, None, None)                                  # corner posts
                elif y == FLOOR + 6:
                    b[(x, y, z)] = (BEAM, {'axis': 'x' if z in (z0, z1) else 'z'}, None)  # lintels
                else:
                    b[(x, y, z)] = (tex(PALE, x, y, z, 62), None, None)
            b[(x, FLOOR + 7, z)] = ('minecraft:dark_oak_planks', None, None)
    cx, cz = 58, 17                                     # the whorl carpet: three spiral arms
    for x in range(cx - 6, cx + 7):
        for z in range(cz - 6, cz + 7):
            r = math.hypot(x - cx, z - cz)
            if r > 6:
                continue
            a = math.atan2(z - cz, x - cx)
            arm = (a + r * 0.9) % (2 * math.pi / 3) < math.pi / 3
            put(b, (x, FLOOR + 1, z), 'minecraft:brown_carpet' if r < 1 else
                ('minecraft:white_carpet' if arm else 'minecraft:light_gray_carpet'))
    for (x, z) in ((52, 11), (64, 11), (52, 23), (64, 23)):
        column(b, x, z, FLOOR + 1, FLOOR + 5)
    for x in range(50, 55):                             # reflective pool, sunk one block
        for z in range(20, 25):
            put(b, (x, FLOOR - 1, z), 'minecraft:black_concrete')
            put(b, (x, FLOOR, z), 'minecraft:water')
    for (x, z) in ((63, 13), (64, 13), (63, 14), (64, 14)):  # the painting surface
        put(b, (x, FLOOR + 1, z), 'avatarbending:sand_painting')
    for i, colour in enumerate(['red', 'yellow', 'blue', 'green', 'orange', 'purple']):
        put(b, (60 + i, FLOOR + 1, 9), 'minecraft:stripped_dark_oak_log', {'axis': 'x'})
        put(b, (60 + i, FLOOR + 2, 9), 'minecraft:%s_candle' % colour,   # R-VIALS
            {'candles': '1', 'lit': 'false', 'waterlogged': 'false'})
    chest(b, (66, FLOOR + 1, 24), 'north', LOOT)
    for z in (16, 17):                                  # the airbending door, west face
        for y in range(FLOOR + 1, FLOOR + 4):
            put(b, (x0, y, z), 'avatarbending:air_door', {'facing': 'west', 'open': 'false'})
    put(b, (x0, FLOOR + 4, 16), 'avatarbending:air_door_lock', {'facing': 'west', 'master_only': 'false'})
    for z in (14, 19):
        for y in (FLOOR + 1, FLOOR + 2):
            put(b, (x0, y, z), 'avatarbending:air_door_bellows', {'facing': 'west'})
    for x in range(44, x0):                             # approach from the N-S hallway
        for z in (16, 17):
            b[(x, FLOOR, z)] = (tex(PATH, x, FLOOR, z, 63), None, None)
    pagoda_roof(b, x0, z0, x1, z1, FLOOR + 8)
    blue_spire(b, cx, cz, FLOOR + 10, height=10, r0=3.0)


def crematorium(b):
    """Spec 5: the crematorium, the canon Air Nomad funerary practice (Southern temple)."""
    fill(b, 60, FLOOR + 1, 29, 72, FLOOR + 1, 35, 'minecraft:polished_andesite')
    for x in (65, 66, 67):
        slab(b, (x, FLOOR + 2, 31), 'minecraft:polished_andesite_slab')          # the bier
    put(b, (66, FLOOR + 2, 33), 'minecraft:soul_campfire',
        {'lit': 'false', 'facing': 'north', 'signal_fire': 'false', 'waterlogged': 'false'})
    for (x, z) in ((60, 29), (72, 29), (60, 35), (72, 35)):
        fill(b, x, FLOOR + 2, z, x, FLOOR + 3, z, 'minecraft:stone_bricks')
        put(b, (x, FLOOR + 4, z), 'minecraft:lantern')
    fill(b, 70, FLOOR + 2, 33, 71, FLOOR + 9, 34, 'minecraft:stone_bricks')        # chimney


def leaf_courtyard(b):
    """Spec 5 (Northern temple): 'a leaf-shaped courtyard with five protuberances, each ending
    in a flying bison statue -- where benders relaxed after training'. A palmate leaf: five
    lobes fanned away from the temple, a stem path back to the E-W hallway."""
    cx, cz = 20, 60
    theta0 = math.radians(135)                          # away from the temple centre
    lobes = [theta0 + math.radians(40) * (k - 2) for k in range(5)]

    def radius(a):
        best = 0.0
        for t in lobes:
            d = math.atan2(math.sin(a - t), math.cos(a - t))
            best = max(best, max(0.0, math.cos(d * 4.5)) ** 3)
        return 6.0 + 7.0 * best

    for x in range(cx - 14, cx + 15):
        for z in range(cz - 14, cz + 15):
            d = math.hypot(x - cx, z - cz)
            r = radius(math.atan2(z - cz, x - cx))
            if d <= r:
                edge = d > r - 1.2
                b[(x, FLOOR, z)] = (tex(PATH, x, FLOOR, z, 71) if edge else tex(PALE, x, FLOOR, z, 72), None, None)
                if edge:
                    slab(b, (x, FLOOR + 1, z), 'minecraft:polished_diorite_slab')
    for t in lobes:                                     # a bison at each tip, facing out
        sx, sz = cx + round(10.5 * math.cos(t)), cz + round(10.5 * math.sin(t))
        if abs(math.cos(t)) >= abs(math.sin(t)):
            fx, fz = (1 if math.cos(t) > 0 else -1), 0
        else:
            fx, fz = 0, (1 if math.sin(t) > 0 else -1)
        bison_statue(b, sx, FLOOR + 1, sz, fx, fz)
    for z in range(44, cz - 5):                         # the stem: north to the E-W hallway
        for w in (-1, 0, 1):
            b[(cx + w, FLOOR, z)] = (tex(PATH, cx + w, FLOOR, z, 73), None, None)
            b.pop((cx + w, FLOOR + 1, z), None)
    doorway(b, cx - 1, 43, cx + 1, 43)
    for (x, z, f) in ((cx - 3, cz, 'east'), (cx + 3, cz, 'west')):
        stair(b, (x, FLOOR + 1, z), 'minecraft:spruce_stairs', f)                 # benches


def sanctuary(b, cx=60, cz=60, R=9):
    """Spec 5 'The sanctuary': a tall circular chamber where a statue of every past Avatar
    spirals around the room in a large swirl (the insignia), in Avatar Cycle order; the door is
    large, thick wood, and opens only to a master's airbending; used for group meditation."""
    top = FLOOR + 30
    disc(b, cx, FLOOR, cz, R, PATH, salt=81)
    put(b, (cx, FLOOR, cz), 'avatarbending:air_insignia')
    cylinder_shell(b, cx, cz, FLOOR + 1, top, R, PALE, salt=82)
    for y in range(FLOOR + 6, top, 6):
        cylinder_shell(b, cx, cz, y, y, R, BLUE_BAND)
    clear_cylinder(b, cx, cz, FLOOR + 1, top, R)
    disc(b, cx, top + 1, cz, R + 0.5, 'minecraft:dark_oak_planks')                # sealed ceiling
    blue_spire(b, cx, cz, top + 2, height=13, r0=R + 1.0)
    for k in range(6):                                  # group meditation ring
        a = k * math.pi / 3
        put(b, (cx + round(3 * math.cos(a)), FLOOR + 1, cz + round(3 * math.sin(a))),
            'avatarbending:meditation_mat', {'zephyr': 'false'})
    for i, (x, y, z, a) in enumerate(helix(cx, cz, R - 2, FLOOR + 2, top - 6, 20, 1.25, phase=math.pi)):
        ox, oz = round(math.cos(a)), round(math.sin(a))  # ledge back to the wall
        put(b, (x, y - 1, z), 'minecraft:smooth_stone')
        put(b, (x + ox, y - 1, z + oz), 'minecraft:smooth_stone')
        robe = ROBES[i % 4]
        put(b, (x, y, z), robe)
        put(b, (x, y + 1, z), robe)
        put(b, (x, y + 2, z), 'minecraft:calcite')     # head
        put(b, (x + ox, y, z + oz), 'minecraft:candle', {'candles': '1', 'lit': 'true', 'waterlogged': 'false'})
    x = cx - R                                          # the master-only door, west face
    for z in (cz - 1, cz, cz + 1):
        for y in range(FLOOR + 1, FLOOR + 5):
            put(b, (x, y, z), 'avatarbending:air_door', {'facing': 'west', 'open': 'false'})
    put(b, (x, FLOOR + 5, cz), 'avatarbending:air_door_lock', {'facing': 'west', 'master_only': 'true'})
    for z in (cz - 3, cz + 3):                          # the mechanist's bellows (R-DOORS)
        for y in (FLOOR + 1, FLOOR + 2):
            put(b, (x, y, z), 'avatarbending:air_door_bellows', {'facing': 'west'})
    for xx in range(44, x):
        for z in (cz - 1, cz, cz + 1):
            b[(xx, FLOOR, z)] = (tex(PATH, xx, FLOOR, z, 83), None, None)
    return top


def build_core():
    b = {}
    skirt(b, 0, 0, 79, 79)
    terrace(b, 0, 0, 79, 79)
    wind_hallway(b, 'z', 40, 0, 79)
    wind_hallway(b, 'x', 40, 0, 79, cross=(37, 43))    # its walls stop where the N-S hallway runs
    for x in (37, 43):                                  # and the N-S walls open where it crosses
        for z in range(38, 43):
            for y in range(FLOOR + 1, FLOOR + 11):
                b[(x, y, z)] = AIR
    crossing_pavilion(b)
    glide_run(b)
    cloisters(b)
    avatar_quarters(b)
    crematorium(b)
    leaf_courtyard(b)
    top = sanctuary(b)
    doorway(b, 37, 19, 37, 20)                          # hallway -> cloister garden
    doorway(b, 43, 16, 43, 17)                          # hallway -> Avatar's quarters approach
    doorway(b, 43, 59, 43, 61)                          # hallway -> sanctuary approach
    doorway(b, 43, 31, 43, 32)                          # hallway -> crematorium
    for (x, z) in ((3, 3), (76, 3), (3, 76), (76, 76)):
        spire_tower(b, x, z, FLOOR + 14)
    jigsaw(b, (79, FLOOR + 1, 40), 'east_up', 'avatarbending:summit_core_east',
           'avatarbending:summit_training_west', 'avatarbending:air/summit_training')
    jigsaw(b, (40, FLOOR + 1, 79), 'south_up', 'avatarbending:summit_core_south',
           'avatarbending:summit_garden_north', 'avatarbending:air/summit_garden')
    return b, top


# ---- training wing (east child) ----------------------------------------------------------------

def gates_course(b):
    """Spec 4 stage 1: the airbending gates. 5 x 5 panels on a 3-block grid (GateSweep)."""
    fill(b, 8, FLOOR, 4, 27, FLOOR, 20, 'minecraft:spruce_planks')
    for x in range(11, 24, 3):
        for z in range(6, 19, 3):
            put(b, (x, FLOOR + 1, z), 'avatarbending:gate_panel')
    for x in range(7, 29):
        for z in (3, 21):
            put(b, (x, FLOOR + 1, z), 'minecraft:dark_oak_fence')
    put(b, (8, FLOOR + 1, 12), 'avatarbending:trial_mat', {'kind': 'gates', 'role': 'start'})
    put(b, (26, FLOOR + 1, 12), 'avatarbending:trial_mat', {'kind': 'gates', 'role': 'finish'})


def pole_field(b):
    """Spec 4: the bamboo pole field, 'the heaven-to-earth connection'. The floor is a hazard;
    16 caps are marked (R-POLE); neighbouring heights differ by at most one block so every hop
    is jumpable. Entered from a raised platform on the north side."""
    for x in range(30, 45):
        for z in range(4, 19):
            put(b, (x, FLOOR, z), 'avatarbending:trial_hazard', {'hazard': 'pole_ground'})
    index = 0
    heights = {}
    for zi, z in enumerate(range(5, 18, 2)):
        xs = list(range(31, 44, 2))
        if zi % 2:
            xs.reverse()                                 # serpentine numbering
        for x in xs:
            h = max(2, min(4, 3 + round(0.9 * math.sin(x * 0.35) + 0.6 * math.cos(z * 0.4))))
            heights[(x, z)] = h
            for y in range(FLOOR + 1, FLOOR + h):
                put(b, (x, y, z), 'minecraft:bamboo_block', {'axis': 'y'})
            if index < 16:
                put(b, (x, FLOOR + h, z), 'avatarbending:trial_checkpoint', {'marker': 'pole_cap', 'index': str(index)})
                index += 1
            else:
                put(b, (x, FLOOR + h, z), 'minecraft:stripped_bamboo_block', {'axis': 'y'})
    for (x, z), h in heights.items():                   # jumpability guard
        for (dx, dz) in ((2, 0), (0, 2)):
            if (x + dx, z + dz) in heights:
                assert abs(heights[(x + dx, z + dz)] - h) <= 1, 'unjumpable pole step at %s' % ((x, z),)
    fill(b, 36, FLOOR + 1, 1, 38, FLOOR + 3, 3, 'minecraft:spruce_planks')        # start platform
    for i, x in enumerate((33, 34, 35)):
        stair(b, (x, FLOOR + 1 + i, 2), 'minecraft:spruce_stairs', 'east')
    put(b, (37, FLOOR + 4, 2), 'avatarbending:trial_mat', {'kind': 'pole_field', 'role': 'start'})
    return index


def bagua_circle(b, cx=52, cz=12):
    """Spec 4: the Bagua Circle courtyard (Northern temple) for circle-walking: an octagonal
    walking ring 3..5 out, the eight trigrams marked around it, the centre stone."""
    disc(b, cx, FLOOR, cz, 7.5, TERRACE, salt=91)
    for x in range(cx - 6, cx + 7):
        for z in range(cz - 6, cz + 7):
            r = max(abs(x - cx), abs(z - cz)) * 0.9 + min(abs(x - cx), abs(z - cz)) * 0.4
            if 3.0 <= r <= 5.0:
                b[(x, FLOOR, z)] = (tex(PATH, x, FLOOR, z, 92), None, None)
    for k in range(8):                                   # the eight trigrams: three marks each
        a = k * math.pi / 4
        for j in range(3):
            x = cx + round((5.8 + 0.6 * j) * math.cos(a))
            z = cz + round((5.8 + 0.6 * j) * math.sin(a))
            put(b, (x, FLOOR, z), 'minecraft:polished_blackstone' if (k >> (j % 3)) & 1 else 'minecraft:calcite')
    put(b, (cx, FLOOR + 1, cz), 'avatarbending:bagua_centre')


def obstacle_course(b):
    """Spec 4: 'suspended sand bags to avoid, a rope to cross, balancing posts to navigate,
    and a large rock wall to climb'."""
    fill(b, 8, FLOOR, 26, 14, FLOOR, 52, 'minecraft:spruce_planks')
    put(b, (11, FLOOR + 1, 27), 'avatarbending:trial_mat', {'kind': 'obstacle', 'role': 'start'})
    for z, xs in ((30, (9, 11, 13)), (32, (10, 12)), (34, (9, 11, 13))):          # sand bags
        for x in range(8, 15):
            put(b, (x, FLOOR + 4, z), BEAM, {'axis': 'x'})
        for x in (8, 14):
            fill(b, x, FLOOR + 1, z, x, FLOOR + 3, z, BEAM)
        for x in xs:
            put(b, (x, FLOOR + 3, z), 'minecraft:chain', {'axis': 'y', 'waterlogged': 'false'})
            put(b, (x, FLOOR + 2, z), 'avatarbending:trial_hazard', {'hazard': 'sandbag'})
    for x in range(8, 15):                               # the pit under rope and posts
        for z in range(37, 48):
            for y in range(FLOOR - 3, FLOOR + 1):
                b[(x, y, z)] = AIR
            put(b, (x, FLOOR - 4, z), 'minecraft:hay_block', {'axis': 'y'})
    for z in range(37, 42):                              # the rope
        put(b, (11, FLOOR, z), 'minecraft:chain', {'axis': 'z', 'waterlogged': 'false'})
    for y in range(FLOOR - 3, FLOOR + 1):                # climb back out if you fall
        put(b, (9, y, 37), 'minecraft:ladder', {'facing': 'south', 'waterlogged': 'false'})
    for (x, z) in ((10, 43), (12, 44), (10, 45), (12, 46), (11, 47)):              # balancing posts
        fill(b, x, FLOOR - 3, z, x, FLOOR, z, 'minecraft:stripped_spruce_log', {'axis': 'y'})
    fill(b, 8, FLOOR + 1, 50, 14, FLOOR + 5, 52, 'minecraft:cobblestone')          # rock wall
    for x in range(8, 15):
        for y in range(FLOOR + 1, FLOOR + 6):
            put(b, (x, y, 49), 'minecraft:vine', {'south': 'true'})
    put(b, (11, FLOOR + 6, 51), 'avatarbending:trial_mat', {'kind': 'obstacle', 'role': 'finish'})
    for i in range(5):                                   # the way back down
        stair(b, (15 + i, FLOOR + 5 - i, 51), 'minecraft:cobblestone_stairs', 'west')


def straw_exercise(b, cx=36, cz=30):
    """Spec 4: a fire ringed by tall narrow bundles of straw."""
    disc(b, cx, FLOOR, cz, 4.5, 'minecraft:gravel')
    put(b, (cx, FLOOR + 1, cz), 'avatarbending:straw_burner', {'lit': 'true'})
    for k in range(8):
        a = k * math.pi / 4
        x, z = cx + round(3 * math.cos(a)), cz + round(3 * math.sin(a))
        put(b, (x, FLOOR + 1, z), 'avatarbending:straw_bundle', {'burning': 'false'})
        put(b, (x, FLOOR + 2, z), 'avatarbending:straw_bundle', {'burning': 'false'})


def meditation_terrace(b):
    fill(b, 44, FLOOR + 1, 26, 50, FLOOR + 1, 32, 'minecraft:smooth_stone')
    for (x, z) in ((45, 28), (47, 28), (49, 28), (45, 31), (47, 31), (49, 31)):
        put(b, (x, FLOOR + 2, z), 'avatarbending:meditation_mat', {'zephyr': 'false'})
    for (x, z) in ((44, 26), (50, 26), (44, 32), (50, 32)):
        column(b, x, z, FLOOR + 2, FLOOR + 5)
    pagoda_roof(b, 44, 26, 50, 32, FLOOR + 6)
    put(b, (47, FLOOR + 5, 29), 'avatarbending:wind_chimes')
    put(b, (47, FLOOR + 2, 27), 'avatarbending:incense_burner', {'lit': 'true'})
    chest(b, (44, FLOOR + 2, 29), 'east', LOOT)


def airball_arena(b):
    """Spec 8: a court of 120+ unevenly spaced wooden poles 15-25 ft tall and ~2 ft wide, and a
    goal -- a wooden square with an embedded circle -- that spins when struck."""
    x0, z0, x1, z1 = 32, 38, 56, 52
    fill(b, x0, FLOOR, z0, x1, FLOOR, z1, 'minecraft:dark_oak_planks')
    goal = (56, FLOOR + 5, 45)
    home = (goal[0] - 10, goal[1] + 2, goal[2])           # AirballGoalBlock.homeOf(goal, WEST)
    poles = 0
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if abs(x - home[0]) <= 1 and abs(z - home[2]) <= 1:
                continue
            if abs(x - goal[0]) <= 2 and abs(z - goal[2]) <= 2:
                continue
            if noise(x, 0, z, 101) < 0.34:
                h = 5 + int(noise(x, 1, z, 102) * 4)       # 5..8 blocks = 15..25 ft
                fill(b, x, FLOOR + 1, z, x, FLOOR + h, z, 'minecraft:stripped_spruce_log', {'axis': 'y'})
                poles += 1
    fill(b, goal[0], FLOOR + 1, goal[2], goal[0], goal[1] - 1, goal[2], 'minecraft:stripped_dark_oak_log', {'axis': 'y'})
    put(b, goal, 'avatarbending:airball_goal', {'facing': 'west'})
    for x in range(x0, x1 + 1):                          # spectator steps on the north side
        stair(b, (x, FLOOR + 1, z0 - 1), 'minecraft:spruce_stairs', 'south')
    return poles


def bison_pen(b):
    """Spec 5 'bison pen and stables' -- empty: the flying bison is deferred (R-BISON)."""
    for x in range(52, 63):
        for z in (22, 34):
            put(b, (x, FLOOR + 1, z), 'minecraft:spruce_fence')
    for z in range(22, 35):
        for x in (52, 62):
            put(b, (x, FLOOR + 1, z), 'minecraft:spruce_fence')
    for x in range(53, 62):
        for z in range(23, 34):
            put(b, (x, FLOOR, z), 'minecraft:grass_block')
    for (x, z) in ((54, 24), (55, 24), (54, 25)):
        put(b, (x, FLOOR + 1, z), 'minecraft:hay_block', {'axis': 'y'})
    put(b, (60, FLOOR + 1, 32), 'minecraft:water_cauldron', {'level': '3'})
    for (x, z) in ((58, 23), (61, 23), (58, 33), (61, 33)):
        fill(b, x, FLOOR + 1, z, x, FLOOR + 5, z, BEAM)
    for x in range(57, 63):
        for z in range(22, 35):
            slab(b, (x, FLOOR + 6, z), 'minecraft:dark_oak_slab')


def glider_platform(b):
    """Spec 5: 'a glider landing platform on the outer edge' -- cantilevered past the rock."""
    for x in range(60, 68):
        for z in range(4, 17):
            put(b, (x, FLOOR, z), 'minecraft:spruce_planks')
    for x in (64, 67):                                   # legs under the cantilever
        for z in (5, 15):
            fill(b, x, FLOOR - 4, z, x, FLOOR - 1, z, BEAM)
    for z in (4, 10, 16):
        put(b, (67, FLOOR + 1, z), 'avatarbending:air_nomad_banner', {'facing': 'east'})


def build_training():
    b = {}
    skirt(b, 0, 0, 63, 55)
    terrace(b, 0, 0, 63, 55)
    fill_tex(b, 0, FLOOR, 0, 5, FLOOR, 55, PATH, salt=111)          # entry plaza from the hallway
    for z in range(0, 56):
        b.pop((0, FLOOR + 1, z), None)                    # no parapet across the entrance
    gates_course(b)
    marked = pole_field(b)
    bagua_circle(b)
    obstacle_course(b)
    straw_exercise(b)
    meditation_terrace(b)
    poles = airball_arena(b)
    bison_pen(b)
    glider_platform(b)
    jigsaw(b, (0, FLOOR + 1, 28), 'west_up', 'avatarbending:summit_training_west', 'minecraft:empty', 'minecraft:empty')
    print('  pole-field marked caps:', marked, ' airball poles:', poles)
    assert marked == 16, 'the pole field needs 16 marked caps (POLE_FIELD level 4 requires 16)'
    assert poles >= 100, 'spec 8: the court is a forest of poles'
    return b


# ---- garden and approach (south child) ----------------------------------------------------------
# Seven terraced bands, 11 deep, each 6 lower than the last. In every band rows z0+1..z0+3 hold
# the garden feature and rows z0+5..z0+10 hold the maze path; x 4..7 and 48..51 are kept clear
# for the switchback stairs.
BANDS = [(0, 10, 40), (11, 21, 34), (22, 32, 28), (33, 43, 22), (44, 54, 16), (55, 65, 10), (66, 78, 6)]
GX, GZ = 56, 79


def mountainside(b):
    """The slope the Floating Garden is 'built vertically along' (spec 5): terraced bands of
    rock with stone-brick retaining walls, grass on top."""
    for (z0, z1, y) in BANDS:
        for x in range(0, GX):
            for z in range(z0, z1 + 1):
                for yy in range(0, y):
                    b[(x, yy, z)] = (tex(ROCK, x, yy, z, 121), None, None)
                b[(x, y, z)] = ('minecraft:grass_block', None, None)
    for i in range(1, len(BANDS)):                        # retaining wall on each lower band's back
        z0, _, y = BANDS[i]
        up = BANDS[i - 1][2]
        for x in range(0, GX):
            for yy in range(y + 1, up + 1):
                b[(x, yy, z0)] = (tex([('minecraft:stone_bricks', 3), ('minecraft:mossy_stone_bricks', 1)], x, yy, z0, 122), None, None)


def maze_path(b):
    """Spec 5: 'long paths that twist and turn like meditation mazes climbing the slope'. In each
    band the path snakes east-west between low hedges; stone flights switch back between bands,
    alternating ends, so the climb zig-zags up the mountainside."""
    paths = []
    for i, (z0, z1, y) in enumerate(BANDS):
        pz = {}
        for x in range(4, 52):
            zc = z0 + 7 + round(math.sin(x / 4.0 + i))   # z0+6 .. z0+8
            pz[x] = zc
            for w in (0, 1):
                b[(x, y, zc + w)] = (tex(PATH, x, y, zc + w, 131), None, None)
                b[(x, y + 1, zc + w)] = AIR
            for side in (-1, 2):                         # hedges, with a gap every 7
                if x % 7 != 3:
                    b[(x, y + 1, zc + side)] = (HEDGE[0], HEDGE[1], None)
        paths.append(pz)
    for i in range(len(BANDS) - 1):
        z0, z1, y = BANDS[i]
        nz0, _, ny = BANDS[i + 1]
        sx = 5 if i % 2 == 0 else 50
        drop = y - ny
        for z in range(paths[i][sx], z1 + 1):            # upper path -> front edge
            b[(sx, y, z)] = (tex(PATH, sx, y, z, 132), None, None)
            b[(sx, y + 1, z)] = AIR
            b[(sx, y + 2, z)] = AIR
        for k in range(drop):                            # the flight, cut through the wall
            z, h = nz0 + k, y - k
            stair(b, (sx, h, z), 'minecraft:stone_brick_stairs', 'north')
            for yy in range(ny + 1, h):
                b[(sx, yy, z)] = ('minecraft:stone_bricks', None, None)
            b[(sx, h + 1, z)] = AIR
            b[(sx, h + 2, z)] = AIR
        lo, hi = sorted((nz0 + drop, paths[i + 1][sx]))
        for z in range(lo, hi + 1):                      # flight foot -> lower path
            b[(sx, ny, z)] = (tex(PATH, sx, ny, z, 133), None, None)
            b[(sx, ny + 1, z)] = AIR


def shrine(b, x, y, z):
    """A small shrine pavilion (5 x 3) with a monk statue and a lantern (spec 5 'shrines')."""
    for (dx, dz) in ((0, 0), (4, 0), (0, 2), (4, 2)):
        column(b, x + dx, z + dz, y + 1, y + 4)
    pagoda_roof(b, x, z, x + 4, z + 2, y + 5)
    put(b, (x + 2, y + 1, z + 1), 'minecraft:orange_terracotta')
    put(b, (x + 2, y + 2, z + 1), 'minecraft:yellow_terracotta')
    put(b, (x + 2, y + 3, z + 1), 'minecraft:calcite')
    put(b, (x + 1, y + 1, z + 1), 'minecraft:lantern')


def koi_pond(b, z0, y):
    """'koi ponds under the walkways' -- a pond two deep, lily pads, a plank walkway over it."""
    for x in range(10, 31):
        for z in range(z0 + 1, z0 + 4):
            put(b, (x, y - 2, z), 'minecraft:clay')
            put(b, (x, y - 1, z), 'minecraft:water')
            put(b, (x, y, z), 'minecraft:water')
            if noise(x, y, z, 141) < 0.12:
                put(b, (x, y + 1, z), 'minecraft:lily_pad')
    for z in range(z0 + 1, z0 + 6):
        for x in (20, 21):
            put(b, (x, y + 1, z), 'minecraft:spruce_planks')


def raked_gravel(b, z0, y):
    """'arranged stones on raked gravel'."""
    for x in range(8, 45):
        for z in range(z0 + 1, z0 + 4):
            put(b, (x, y, z), 'minecraft:gravel' if (z % 2 == 0 or x % 9 == 0) else 'minecraft:light_gray_concrete_powder')
    for (x, dz) in ((14, 1), (15, 1), (14, 2), (27, 3), (36, 1), (37, 1), (37, 2)):
        put(b, (x, y + 1, z0 + dz), tex([('minecraft:andesite', 2), ('minecraft:cobblestone', 1)], x, y, dz, 151))


def orchard(b, z0, y):
    """Temple crops (spec 7): Plan 4A's moon peach, the special breeds the monks cultivated."""
    for x in range(8, 41):
        put(b, (x, y, z0 + 2), 'minecraft:water')
        for z in (z0 + 1, z0 + 3):
            put(b, (x, y, z), 'minecraft:farmland', {'moisture': '7'})
            put(b, (x, y + 1, z), 'avatarbending:moon_peach')


def benches(b, z, y, x0=12):
    for x in range(x0, 46, 6):
        stair(b, (x, y + 1, z), 'minecraft:spruce_stairs', 'north')
        stair(b, (x + 1, y + 1, z), 'minecraft:spruce_stairs', 'north')


def torii_across_z(b, x, y, zc):
    """Spec 5: 'a sky-blue torii gate at one entrance' -- straddling the path's west end."""
    for z in (zc - 2, zc + 3):                        # the path (zc, zc+1) runs between them
        fill(b, x, y + 1, z, x, y + 6, z, 'minecraft:light_blue_concrete')
    fill(b, x, y + 5, zc - 2, x, y + 5, zc + 3, 'minecraft:light_blue_concrete')          # nuki
    fill(b, x, y + 7, zc - 3, x, y + 7, zc + 4, 'minecraft:light_blue_terracotta')        # kasagi
    stair(b, (x, y + 7, zc - 4), 'minecraft:cut_copper_stairs', 'south', 'top')           # upturned ends
    stair(b, (x, y + 7, zc + 5), 'minecraft:cut_copper_stairs', 'north', 'top')


def build_garden():
    b = {}
    mountainside(b)
    fill_tex(b, 20, 40, 0, 36, 40, 4, TERRACE, salt=161)          # the landing below the core
    maze_path(b)
    benches(b, 3, 40)
    shrine(b, 40, 34, 12)
    koi_pond(b, 22, 28)
    raked_gravel(b, 33, 22)
    orchard(b, 44, 16)
    shrine(b, 12, 10, 56)
    benches(b, 58, 10, x0=20)
    last_z0, _, last_y = BANDS[-1]
    zc = last_z0 + 7 + round(math.sin(6 / 4.0 + len(BANDS) - 1))   # the path's z at x = 6
    torii_across_z(b, 6, last_y, zc)
    jigsaw(b, (28, 41, 0), 'north_up', 'avatarbending:summit_garden_north', 'minecraft:empty', 'minecraft:empty')
    return b


def free_spot(b, x0, x1, z0, z1, y):
    """First cell in the box a player could stand in (open feet and head, something beneath)."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if (x, y, z) not in b and (x, y + 1, z) not in b and (x, y - 1, z) in b:
                return (x, y, z)
    raise AssertionError('no free standing spot in %s' % ((x0, x1, z0, z1, y),))


def walk_checks(whole):
    """Every place spec 5 lists must be walkable from the hallway mouth, in the assembled temple
    (core at 0, training at +80/+12, garden at +12/-32/+80). Doors closed for the public route."""
    start = (40, FLOOR + 1, 1)                                   # N-S hallway, north mouth
    zc = BANDS[-1][0] + 7 + round(math.sin(6 / 4.0 + len(BANDS) - 1))
    public = [
        ('cloister garden', free_spot(whole, 16, 30, 16, 30, FLOOR + 1)),
        ('leaf courtyard', free_spot(whole, 16, 24, 56, 64, FLOOR + 1)),
        ("Avatar's quarters door", (46, FLOOR + 1, 16)),
        ('sanctuary door', (49, FLOOR + 1, 60)),
        ('crematorium', (62, FLOOR + 2, 30)),
        ('glide balcony', (40, FLOOR + 9, 2)),
        ('gates start mat', (80 + 8, FLOOR + 1, 12 + 12)),
        ('obstacle start mat', (80 + 11, FLOOR + 1, 12 + 27)),
        ('pole field start mat', (80 + 37, FLOOR + 4, 12 + 2)),
        ('Bagua Circle', (80 + 55, FLOOR + 1, 12 + 12)),
        ('meditation terrace', (80 + 46, FLOOR + 2, 12 + 29)),
        ('airball court', (80 + 46, FLOOR + 1, 12 + 45)),
        ('garden torii', (12 + 6, 6 + 1 - 32, 80 + zc)),
    ]
    assert_reachable(whole, start, public, doors_open=False, label='summit, public')
    inside = [("Avatar's quarters whorl", (58, FLOOR + 1, 17)), ('sanctuary floor', (60, FLOOR + 1, 57))]
    assert_reachable(whole, start, inside, doors_open=True, label='summit, through the air doors')


def main():
    core, top = build_core()
    training = build_training()
    garden = build_garden()

    whole = dict(core)
    merge(whole, training, 80, 0, 12)      # training jigsaw (0,9,28) meets core (79,9,40) + east
    merge(whole, garden, 12, -32, 80)      # garden jigsaw (28,41,0) meets core (40,9,79) + south
    walk_checks(whole)                     # before anything is written: a broken route fails here

    write('summit_core', core)
    write('summit_training', training)
    write('summit_garden', garden)

    # previews (build/air_preview, never shipped): the assembled temple, and cutaways
    write_preview('summit_preview', whole)
    write_preview('summit_core_cut', cut_near_half(core, 'z'))
    write_preview('summit_sanctuary_cut', cut_near_half(crop(core, 50, FLOOR - 1, 50, 70, top + 16, 70), 'z'))
    write_preview('summit_quarters_cut', cut_near_half(crop(core, 47, FLOOR - 1, 7, 69, FLOOR + 22, 27), 'z'))
    write_preview('summit_training_view', training)
    write_preview('summit_garden_view', garden)


if __name__ == '__main__':
    main()
```

`walk_checks` is this structure's automated guard: it walks the assembled temple from the north
hallway mouth to every place spec 5 lists (doors shut), and through the airbending doors into the
Avatar's quarters and the sanctuary (doors open), and aborts the generator naming anything that
cannot be reached. Geometry notes the reviewer should check against the stills: the E-W hallway is built with
`cross=(37, 43)` so its side walls stop where the N-S hallway runs, and the N-S walls are then
opened for z 38..42 — without both, each hallway would wall the other off at the crossing.
Quadrants are reached through the four cut `doorway`s and the open hallway mouths. The pole
field's `assert` guarantees every hop between neighbouring poles is at most one block up.

- [ ] **Step 2: Run it**

```bash
cd C:/Users/alonl/avatar_wt/phase-4-air
python build_scripts/air/generate_summit_temple.py
```

Expected: the pole/cap counts (`16`, `>= 100`), two `walk check summit ...: N targets
reachable` lines, three `wrote src/main/resources/data/avatarbending/structures/air/...` lines,
and six `preview build/air_preview/...` lines. If a walk check fails it names the unreachable
places — fix the geometry (a missing doorway, a flight that does not meet its path) and re-run;
never weaken the check. The manifest
`data/avatarbending/air_worldgen_manifest.json` now lists the three templates and every
`avatarbending:` block id used.

- [ ] **Step 3: Flat renders (layout only)**

```bash
S=.claude/skills/rendering-minecraft-structures
python $S/render_structure.py build/air_preview/summit_preview.nbt
python $S/render_structure.py build/air_preview/summit_core_cut.nbt --section x=60
python $S/block_census.py src/main/resources/data/avatarbending/structures/air/summit_core.nbt
```

Check: two hallways cross at the centre; the cloister square, quarters, leaf and sanctuary sit
in the four quadrants; the training wing attaches east and the garden descends south; the
census shows 20 statue heads' worth of `calcite` in the sanctuary region and a sane lantern count.

- [ ] **Step 4: Textured stills, including every cutaway (mandatory)**

```bash
python $S/textured/export_assets.py build/air_preview/summit_*.nbt \
  src/main/resources/data/avatarbending/structures/air/summit_*.nbt \
  --jar ~/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar \
  --mod src/main/resources/assets/avatarbending --mod-namespace avatarbending
```

Create `build_scripts/air/shots_summit.json` (`[name, eyeX, eyeY, eyeZ, atX, atY, atZ]`):

```json
[
  ["summit_whole_iso",   170, 110, 190,  74, 20, 70],
  ["summit_whole_south",  60,  60, 230,  60, 20, 60],
  ["summit_core_cut",     40,  60, 110,  40, 12, 30],
  ["sanctuary_cut_low",   10,  14,  40,  10, 16,  5],
  ["sanctuary_cut_high",  10,  46,  38,  10, 22,  5],
  ["quarters_cut",        11,  24,  36,  11,  9,  6],
  ["training_iso",        90,  60,  90,  34,  8, 28],
  ["garden_iso",          90,  70, 100,  28, 20, 28]
]
```

Render each group against its own template (the stills file is shared; frames for the wrong
template are simply ignored), copying frames out after each run because the script clears
`build/video/frames`:

```bash
for n in summit_preview summit_core_cut summit_sanctuary_cut summit_quarters_cut summit_training_view summit_garden_view; do
  python build_scripts/render_flythrough.py --nbt $n.nbt --stills build_scripts/air/shots_summit.json
  mkdir -p build/air_renders/$n && cp build/video/frames/*.png build/air_renders/$n/
done
```

Open with the Read tool, at minimum: `summit_preview/summit_whole_iso.png`,
`summit_preview/summit_whole_south.png`, `summit_sanctuary_cut/sanctuary_cut_low.png`,
`summit_sanctuary_cut/sanctuary_cut_high.png`, `summit_quarters_cut/quarters_cut.png`,
`summit_training_view/training_iso.png`, `summit_garden_view/garden_iso.png`. Check, specifically:
- **the sanctuary helix** reads as one continuous swirl of statues up the wall, lowest to
  highest, not a scatter; the four robe colours cycle; candles light every ledge; the door and
  its pipe ring are on the west face with a bellows pair either side
- **the spires** are blue with visible glazed bands and a gold ring — decorated, not plain
- **the wind hallways** read as tall open channels (windows, slatted roof), not tunnels
- **the leaf courtyard** reads as a leaf with five lobes and a bison on each tip; the bison
  silhouettes show six legs, horns and the brown back arrow
- **the Avatar's quarters**: the whorl carpet is a three-armed spiral, the pool is dark, the
  painting stone sits beside six coloured candles
- **the airball court** is a forest of poles of varied height with the goal on a post at the
  east end, and the kick-off point above the poles is clear
- **density** judged in the textured view only (skill rule): azalea leaves and lily pads read
  as accents, not a green skin; the terrace palette is a blend, not a chessboard
- gate panels and the airball goal board are block-entity-rendered and show only as posts in
  the renderer — expected; they are covered by GameTests

If any check fails, fix the generator and re-run Steps 2-4. Do not commit until the stills pass.
Report the PNG paths in the task report for the reviewer.

- [ ] **Step 5: Worldgen JSON**

`data/avatarbending/worldgen/template_pool/air/summit_core.json`:
```json
{ "fallback": "minecraft:empty",
  "elements": [ { "weight": 1, "element": { "element_type": "minecraft:single_pool_element",
      "location": "avatarbending:air/summit_core", "processors": "minecraft:empty", "projection": "rigid" } } ] }
```
`template_pool/air/summit_training.json` and `template_pool/air/summit_garden.json`: identical
with `"location": "avatarbending:air/summit_training"` / `"avatarbending:air/summit_garden"`.

`data/avatarbending/worldgen/structure/summit_air_temple.json`:
```json
{
  "type": "minecraft:jigsaw",
  "biomes": "#avatarbending:has_structure/summit_air_temple",
  "step": "surface_structures",
  "spawn_overrides": {},
  "terrain_adaptation": "beard_thin",
  "start_pool": "avatarbending:air/summit_core",
  "size": 2,
  "start_height": { "absolute": -8 },
  "project_start_to_heightmap": "WORLD_SURFACE_WG",
  "max_distance_from_center": 128,
  "use_expansion_hack": false
}
```
`data/avatarbending/worldgen/structure_set/summit_air_temple.json`:
```json
{ "structures": [ { "structure": "avatarbending:summit_air_temple", "weight": 1 } ],
  "placement": { "type": "minecraft:random_spread", "spacing": 48, "separation": 20, "salt": 741230401 } }
```
`data/avatarbending/tags/worldgen/biome/has_structure/summit_air_temple.json` (master spec 9:
"mountain peaks, high altitude"):
```json
{ "values": [ "minecraft:jagged_peaks", "minecraft:frozen_peaks", "minecraft:stony_peaks", "minecraft:snowy_slopes" ] }
```

All codec field names verified against 1.20.1 (`JigsawStructure`: size, start_height,
start_pool, project_start_to_heightmap, max_distance_from_center ≤ 128, use_expansion_hack;
`StructureSettings`: biomes, spawn_overrides, step, terrain_adaptation; `RandomSpread`: spacing,
separation, salt). No biome modifier (none exists for structures in Forge 47).

- [ ] **Step 6: GameTests — the templates, the manifest and the worldgen entries load**

Append to `AirWorldDataGameTests` (imports: `com.google.gson.JsonObject`,
`com.google.gson.JsonParser`, `net.minecraft.core.registries.Registries`,
`net.minecraftforge.registries.ForgeRegistries`):

```java
    static final ResourceLocation MANIFEST = new ResourceLocation(AvatarBending.MODID, "air_worldgen_manifest.json");

    @GameTest(template = "empty")
    public static void everyManifestTemplateLoadsAndEveryBlockIdIsRegistered(GameTestHelper h) {
        MinecraftServer s = h.getLevel().getServer();
        JsonObject m = JsonParser.parseString(read(s, MANIFEST)).getAsJsonObject();
        for (var t : m.getAsJsonArray("templates")) {
            ResourceLocation id = new ResourceLocation(t.getAsString());
            var template = h.getLevel().getStructureManager().get(id);
            h.assertTrue(template.isPresent(), "R-STRUCTDIR: template " + id + " must load from data/*/structures/");
            h.assertTrue(template.get().getSize().getX() > 16, id + " must not be empty");
        }
        for (var b : m.getAsJsonArray("blocks")) {
            ResourceLocation id = new ResourceLocation(b.getAsString());
            h.assertTrue(ForgeRegistries.BLOCKS.containsKey(id),
                    "R-MANIFEST: templates place " + id + " -- it must be registered (4A/4C name drift?)");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theSummitTempleIsRegisteredWorldgen(GameTestHelper h) {
        var access = h.getLevel().registryAccess();
        ResourceLocation id = new ResourceLocation(AvatarBending.MODID, "summit_air_temple");
        h.assertTrue(access.registryOrThrow(Registries.STRUCTURE).containsKey(id), "structure registered");
        h.assertTrue(access.registryOrThrow(Registries.STRUCTURE_SET).containsKey(id), "structure set registered");
        for (String pool : new String[]{"air/summit_core", "air/summit_training", "air/summit_garden"}) {
            h.assertTrue(access.registryOrThrow(Registries.TEMPLATE_POOL)
                    .containsKey(new ResourceLocation(AvatarBending.MODID, pool)), "pool " + pool);
        }
        h.succeed();
    }
```

- [ ] **Step 7: Build and run**

`HEAVY build --console=plain`; `HEAVY runGameTestServer --console=plain` → all pass (2 new). A
malformed worldgen JSON makes the whole server refuse to load the datapack — that would fail
every GameTest, loudly.

- [ ] **Step 8: Break it**

0. In `maze_path`, comment out the whole `for k in range(drop):` flight loop and re-run
   the generator → it aborts with `summit, public: cannot walk ... ['garden torii']` (a six-block
   retaining wall is not walkable). Restore; re-run clean.
1. Rename `summit_training.nbt` to `summit_training_x.nbt` →
   `everyManifestTemplateLoadsAndEveryBlockIdIsRegistered` fails. Restore.
2. Edit the manifest by hand to add `"avatarbending:no_such_block"` →
   the same test fails naming it. Restore by re-running the generator.
3. Change the pool file name `template_pool/air/summit_garden.json` →
   `theSummitTempleIsRegisteredWorldgen` fails. Restore.

- [ ] **Step 9: Commit**

```bash
git add build_scripts/air/generate_summit_temple.py build_scripts/air/shots_summit.json \
        src/main/resources/data/avatarbending/structures/air/summit_core.nbt \
        src/main/resources/data/avatarbending/structures/air/summit_training.nbt \
        src/main/resources/data/avatarbending/structures/air/summit_garden.nbt \
        src/main/resources/data/avatarbending/air_worldgen_manifest.json \
        src/main/resources/data/avatarbending/worldgen/structure/summit_air_temple.json \
        src/main/resources/data/avatarbending/worldgen/structure_set/summit_air_temple.json \
        src/main/resources/data/avatarbending/worldgen/template_pool/air/summit_core.json \
        src/main/resources/data/avatarbending/worldgen/template_pool/air/summit_training.json \
        src/main/resources/data/avatarbending/worldgen/template_pool/air/summit_garden.json \
        src/main/resources/data/avatarbending/tags/worldgen/biome/has_structure/summit_air_temple.json \
        src/main/java/com/avatarbending/gametest/air/AirWorldDataGameTests.java
git commit -m "feat(air-world): Summit Air Temple -- core, training wing, Floating Garden; jigsaw placement

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---
### Task 12: The Hanging Temple — its own cliff, every building upside down, rendered from below

Spec 5 "Hanging Temple (rare, Western-style variant)" — "structurally the most interesting build
in the mod". Ruling R-HANGING: the template **carries its own overhanging rock shelf** (a crag
with a meadow on top and the temple slung beneath), so placement needs only a mountain biome.
**Green, plain** spires, pointing **down**. Invisible from above: the generator asserts that no
temple block lies outside the shelf's footprint.

**Deviations (labelled):** the drop below the lowest hall is the crag's own height (~32 blocks),
not three thousand feet; the flying-bison obstacle course is omitted (it needs the bison, R-BISON).
Scale: 80 x 70 x 72, two templates in one frame (R-COMPOSE: `list_pool_element`).

**Files:**
- Create: `build_scripts/air/generate_hanging_temple.py`
- Create: `build_scripts/air/shots_hanging.json`
- Create (generated): `src/main/resources/data/avatarbending/structures/air/{hanging_crag,hanging_halls}.nbt`
- Modify (generated): `src/main/resources/data/avatarbending/air_worldgen_manifest.json`
- Create: `src/main/java/com/avatarbending/registry/AirPaintings.java`
- Modify: `src/main/java/com/avatarbending/AvatarBending.java` (one line)
- Modify: `build_scripts/air/generate_air_textures.py` (the bison painting)
- Create: `src/main/resources/data/avatarbending/worldgen/structure/hanging_air_temple.json`
- Create: `src/main/resources/data/avatarbending/worldgen/structure_set/hanging_air_temple.json`
- Create: `src/main/resources/data/avatarbending/worldgen/template_pool/air/hanging_temple.json`
- Create: `src/main/resources/data/avatarbending/tags/worldgen/biome/has_structure/hanging_air_temple.json`
- Modify: `en_us.json`; `AirWorldDataGameTests.java` (2 tests)

**Interfaces:**
- Consumes: `air_nbt` incl. `assert_reachable`/`reachable`; every temple block id (Tasks 3-9);
  loot id `avatarbending:chests/hanging_temple_adept`
- Produces: templates `avatarbending:air/hanging_crag`, `avatarbending:air/hanging_halls`;
  structure `avatarbending:hanging_air_temple`; painting variant `avatarbending:flying_bison`
  (`AirPaintings.PAINTINGS`, `AirPaintings.FLYING_BISON`, 64 x 32 px = 4 x 2 blocks)

- [ ] **Step 1: The bison painting variant**

`registry/AirPaintings.java`:

```java
package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import net.minecraft.world.entity.decoration.PaintingVariant;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Spec 5 Hanging Temple: "flying bison paintings on the walls, in good condition". */
public final class AirPaintings {
    public static final DeferredRegister<PaintingVariant> PAINTINGS =
            DeferredRegister.create(ForgeRegistries.PAINTING_VARIANTS, AvatarBending.MODID);

    public static final RegistryObject<PaintingVariant> FLYING_BISON =
            PAINTINGS.register("flying_bison", () -> new PaintingVariant(64, 32));

    private AirPaintings() {}
}
```

`AvatarBending` constructor, one line after the `AirEntities` line:

```java
        com.avatarbending.registry.AirPaintings.PAINTINGS.register(modBus);
```

Insert above `main()` in `generate_air_textures.py`:

```python
@texture('painting/flying_bison')
def flying_bison_painting():
    """A flying bison in flight over clouds: white fur, six legs, flat tail, two horns and the
    brown arrow from tail to forehead (spec 7)."""
    img = Image.new('RGBA', (64, 32), (150, 196, 226, 255))
    d = ImageDraw.Draw(img)
    for cx, cy, r in ((8, 26, 7), (20, 28, 8), (52, 27, 9), (40, 30, 6)):
        d.ellipse([cx - r, cy - r // 2, cx + r, cy + r // 2], fill=(240, 244, 248, 255))   # clouds
    d.ellipse([16, 9, 46, 21], fill=(236, 232, 222, 255), outline=(170, 160, 146, 255))   # body
    d.ellipse([42, 10, 54, 20], fill=(236, 232, 222, 255), outline=(170, 160, 146, 255))  # head
    d.polygon([(10, 13), (18, 11), (18, 17)], fill=(236, 232, 222, 255))                  # flat tail
    for x in (21, 28, 35):                                                                 # six legs
        d.line([(x, 20), (x - 1, 24)], fill=(170, 160, 146, 255), width=2)
        d.line([(x + 3, 20), (x + 2, 24)], fill=(150, 140, 126, 255), width=1)
    d.line([(12, 14), (50, 12)], fill=(122, 82, 44, 255), width=2)                        # arrow
    d.polygon([(48, 10), (54, 12), (48, 14)], fill=(122, 82, 44, 255))
    d.line([(49, 10), (47, 6)], fill=(214, 206, 188, 255), width=1)                       # horns
    d.line([(52, 10), (54, 6)], fill=(214, 206, 188, 255), width=1)
    d.rectangle([0, 0, 63, 31], outline=(110, 74, 42, 255))                               # frame
    return img
```

Lang:
```json
"painting.avatarbending.flying_bison.title": "Flying Bison",
"painting.avatarbending.flying_bison.author": "Air Nomads of the Western Temple"
```

- [ ] **Step 2: Write `build_scripts/air/generate_hanging_temple.py`**

```python
"""The Hanging Temple (spec 5; the Western Air Temple). Two templates in one frame, placed
together by a list_pool_element (ruling R-COMPOSE):

    hanging_crag   the cliff: a crag rising from the ground, an overhanging rock shelf with a
                   meadow on top (the Meditation Circle with its five finger columns), the stair
                   shaft and the steps cut into the cliff face, the air ducts, the Hall of Statues
                   and the sanctuary, both carved into the rock
    hanging_halls  everything slung beneath the shelf, upside down, spires pointing down: the
                   Great Library, the anointing hall with the master seat, the giant Pai Sho
                   table, the echo chamber, the Zephyr Yard, the racetrack, the airball court,
                   the walkways, the Mushroom Bridge and its basalt mushroom rock

x = east, z = south (out from the cliff), y = up; y = 0 is the ground the crag stands on.
    python build_scripts/air/generate_hanging_temple.py
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from air_nbt import (PALE, ROCK, PATH, BEAM, FLOOR_WOOD, COLUMN, COLUMN_CAP, GREEN_SPIRE, BASALT,
                     noise, tex, put, fill, fill_tex, stair, slab, chest, disc, cylinder_shell,
                     clear_cylinder, cone, helix, painting, crop, cut_near_half, merge, write,
                     write_preview, assert_reachable, reachable, PREVIEW_DIR)

AIR = ('minecraft:air', None, None)
LOOT = 'avatarbending:chests/hanging_temple_adept'
W, D = 80, 70
SHELF_EDGE = 66
CRAG_TOP = 58
ROBES = ['minecraft:orange_terracotta', 'minecraft:blue_terracotta',
         'minecraft:green_terracotta', 'minecraft:red_terracotta']
FACE = {(1, 0): 'east', (-1, 0): 'west', (0, 1): 'south', (0, -1): 'north'}


def crag_face(x, y):
    """z of the cliff face at (x, y): 19..22, weathered."""
    return 19 + int(noise(x, y // 3, 7, 201) * 4)


def shelf_bottom(x, z):
    return CRAG_TOP + int(noise(x, 0, z, 202) * 3)


def shelf_top(z):
    return 67 if z <= 62 else 67 - (z - 62)            # the lip rounds off over the edge


def square_ring(cx, cz, h):
    """Perimeter cells of the (2h+1)^2 square around (cx, cz), clockwise, every move cardinal."""
    cells = [(x, cz - h) for x in range(cx - h, cx + h)]
    cells += [(cx + h, z) for z in range(cz - h, cz + h)]
    cells += [(x, cz + h) for x in range(cx + h, cx - h, -1)]
    cells += [(cx - h, z) for z in range(cz + h, cz - h, -1)]
    return cells


def spiral_stair(b, cx, cz, h, y_low, y_high, start, stairs='minecraft:spruce_stairs'):
    """One stair per cell around a square ring, climbing one block per step, headroom carved."""
    ring = square_ring(cx, cz, h)
    for k in range(y_high - y_low + 1):
        x, z = ring[(start + k) % len(ring)]
        nx, nz = ring[(start + k + 1) % len(ring)]
        y = y_low + k
        stair(b, (x, y, z), stairs, FACE[(nx - x, nz - z)])
        for dy in (1, 2, 3):
            b[(x, y + dy, z)] = AIR
    return ring


# ---- the crag ------------------------------------------------------------------------------------

def crag(b):
    for x in range(W):
        for y in range(0, CRAG_TOP):
            for z in range(0, crag_face(x, y) + 1):
                b[(x, y, z)] = (tex(ROCK, x, y, z, 211), None, None)


def shelf(b):
    """The overhanging rock shelf: the temple's roof, its meadow on top (R-HANGING)."""
    for x in range(W):
        for z in range(0, SHELF_EDGE + 1):
            bottom, top = shelf_bottom(x, z), shelf_top(z)
            if z > 24 and noise(x, 1, z, 204) < 0.05:
                bottom -= 1 + int(noise(x, 2, z, 205) * 3)        # stalactite drips
            for y in range(bottom, top):
                b[(x, y, z)] = (tex(ROCK, x, y, z, 212), None, None)
            b[(x, top, z)] = ('minecraft:grass_block', None, None)
            if noise(x, top, z, 206) < 0.06:
                put(b, (x, top + 1, z), 'minecraft:grass')


def meditation_circle(b, cx=40, cz=56):
    """Spec 5: 'a stone slab floor laid level in a meadow at the cliff edge, with five rock
    columns like fingers and a thumb jutting up around it, unevenly spaced, each bearing the Air
    Nomad symbol at its tip'."""
    disc(b, cx, 68, cz, 4.5, 'minecraft:smooth_stone_slab')
    for (deg, r, h) in ((-150, 6.0, 6), (-112, 6.5, 8), (-74, 6.5, 7), (-38, 6.0, 5), (60, 5.5, 4)):
        a = math.radians(deg)
        x, z = cx + round(r * math.cos(a)), cz + round(r * math.sin(a))
        base = shelf_top(z) + 1
        for y in range(base, base + h):
            for (dx, dz) in ((0, 0), (1, 0), (0, 1), (1, 1)):
                if y < base + h - 2 or (dx, dz) == (0, 0):          # taper to a fingertip
                    b[(x + dx, y, z + dz)] = (tex(ROCK, x + dx, y, z + dz, 221), None, None)
        put(b, (x, base + h, z), 'avatarbending:air_insignia')


def stair_shaft_and_cliff_steps(b):
    """From the meadow, a stair cut down through the rock; then 'steps cut into the cliff face'
    (spec 5) to the entrance landing before the Great Library's airbending door."""
    for k in range(10):                                   # down through the shelf and crag top
        stair(b, (3, 67 - k, 10 + k), 'minecraft:stone_brick_stairs', 'north')
        for dy in (1, 2, 3):
            b[(3, 67 - k + dy, 10 + k)] = AIR
    for z in (20, 21):
        put(b, (3, 57, z), 'minecraft:stone_bricks')
        for dy in (1, 2, 3):
            b[(3, 57 + dy, z)] = AIR
    for k in range(9):                                    # along the face, descending east
        x, y = 4 + k, 57 - k
        stair(b, (x, y, 21), 'minecraft:stone_brick_stairs', 'west')
        for dy in (1, 2, 3):
            b[(x, y + dy, 21)] = AIR
        for yy in range(y - 3, y):
            b[(x, yy, 21)] = (tex(ROCK, x, yy, 21, 231), None, None)
        for yy in range(y - 3, y + 4):                    # the rock the steps are cut into
            b[(x, yy, 20)] = (tex(ROCK, x, yy, 20, 232), None, None)
    fill(b, 10, 48, 22, 15, 48, 25, 'minecraft:stone_bricks')        # landing
    fill(b, 10, 49, 22, 15, 51, 25, 'minecraft:air')


def air_ducts(b):
    """Spec 5: 'the sanctuary tunnels have poor airflow, so ducts were built ... They run to the
    cliffside and are a way in and out: a crawl-space route' (R-DOORS). 1.5 blocks high (a top
    slab ceiling): sneak to pass. From the cliff face beside the Mushroom Bridge, north into the
    rock, down a ladder shaft, and west into the sanctuary."""
    for z in range(12, 23):                               # segment A, y 46
        put(b, (75, 45, z), 'minecraft:stone')
        b[(75, 46, z)] = AIR
        slab(b, (75, 47, z), 'minecraft:andesite_slab', 'top')
    for y in range(33, 47):                               # the shaft
        put(b, (75, y, 11), 'minecraft:ladder', {'facing': 'south', 'waterlogged': 'false'})
        put(b, (75, y, 10), 'minecraft:stone')
    slab(b, (75, 47, 11), 'minecraft:andesite_slab', 'top')   # crawl headroom at the shaft mouth
    for x in range(59, 75):                               # segment C, y 33
        put(b, (x, 32, 11), 'minecraft:stone')
        b[(x, 33, 11)] = AIR
        slab(b, (x, 34, 11), 'minecraft:andesite_slab', 'top')
    b[(58, 33, 11)] = AIR                                 # through the sanctuary wall
    b[(58, 34, 11)] = AIR


def sanctuary(b, cx=50, cz=11, R=8, floor=32, top=56):
    """The Western sanctuary (spec 5), carved into the crag: the helix of Avatars, the
    master-only door opening south onto the tunnel to the cliff face."""
    disc(b, cx, floor, cz, R, PATH, salt=241)
    put(b, (cx, floor, cz), 'avatarbending:air_insignia')
    cylinder_shell(b, cx, cz, floor + 1, top, R, PALE, salt=242)
    clear_cylinder(b, cx, cz, floor + 1, top, R)
    disc(b, cx, top + 1, cz, R + 0.5, PALE, salt=243)
    for k in range(6):
        a = k * math.pi / 3
        put(b, (cx + round(3 * math.cos(a)), floor + 1, cz + round(3 * math.sin(a))),
            'avatarbending:meditation_mat', {'zephyr': 'false'})
    for i, (x, y, z, a) in enumerate(helix(cx, cz, R - 2, floor + 2, top - 6, 16, 1.25, phase=0.0)):
        ox, oz = round(math.cos(a)), round(math.sin(a))
        put(b, (x, y - 1, z), 'minecraft:smooth_stone')
        put(b, (x + ox, y - 1, z + oz), 'minecraft:smooth_stone')
        put(b, (x, y, z), ROBES[i % 4])
        put(b, (x, y + 1, z), ROBES[i % 4])
        put(b, (x, y + 2, z), 'minecraft:calcite')
        put(b, (x + ox, y, z + oz), 'minecraft:candle', {'candles': '1', 'lit': 'true', 'waterlogged': 'false'})
    zd = cz + R
    for x in (cx - 1, cx, cx + 1):
        for y in range(floor + 1, floor + 5):
            put(b, (x, y, zd), 'avatarbending:air_door', {'facing': 'south', 'open': 'false'})
        for z in range(zd + 1, zd + 5):                   # tunnel to the cliff face
            put(b, (x, floor, z), 'minecraft:stone_bricks')
            for y in range(floor + 1, floor + 5):
                b[(x, y, z)] = AIR
    put(b, (cx, floor + 5, zd), 'avatarbending:air_door_lock', {'facing': 'south', 'master_only': 'true'})


def hall_of_statues(b, entities):
    """Spec 5: 'stone statues of Air Nuns (and some monks and Air Nomad Avatars), each about 15
    blocks tall on a 5-block dais, near the cliffside tunnels'."""
    fill(b, 8, 32, 3, 30, 32, 18, 'minecraft:stone_bricks')
    fill(b, 8, 33, 3, 30, 54, 18, 'minecraft:air')
    for sx in (12, 19, 26):
        fill(b, sx - 2, 33, 7, sx + 2, 34, 11, 'minecraft:stone_bricks')             # dais 5 x 5
        for y in range(35, 45):                                                      # robe
            for dx in (-1, 0, 1):
                for dz in (8, 9, 10):
                    put(b, (sx + dx, y, dz), 'minecraft:orange_terracotta' if dx == 0 else 'minecraft:yellow_terracotta')
        for dx in (-1, 0, 1):                                                        # shoulders
            for dz in (8, 9, 10):
                put(b, (sx + dx, 45, dz), 'minecraft:yellow_terracotta')
        for y in range(46, 49):                                                      # head
            for dx in (-1, 0, 1):
                for dz in (8, 9, 10):
                    put(b, (sx + dx, y, dz), 'minecraft:calcite')
        put(b, (sx, 49, 9), 'minecraft:calcite')
        for (lx, lz) in ((sx - 3, 12), (sx + 3, 12)):
            put(b, (lx, 33, lz), 'minecraft:lantern')
    for x in (18, 19, 20):                                # tunnel out to the cliff face
        for z in range(19, 24):
            put(b, (x, 32, z), 'minecraft:stone_bricks')
            for y in range(33, 37):
                b[(x, y, z)] = AIR
    entities.append(painting(19, 41, 3, 'south', 'avatarbending:flying_bison'))


def build_crag():
    b, ents = {}, []
    crag(b)
    shelf(b)
    meditation_circle(b)
    stair_shaft_and_cliff_steps(b)
    hall_of_statues(b, ents)
    sanctuary(b)
    air_ducts(b)
    return b, ents


# ---- the halls, upside down ------------------------------------------------------------------------

def inverted_roof_and_spire(b, x0, z0, x1, z1, floor_y, spire):
    """The roof is under the floor, the spire points down (spec 5): the pagoda eave courses with
    half=top, stepping in as they go down, a top-slab cap, and a plain green spire (spec 5
    'Spire colour, corrected': green, plain)."""
    for i, (ex0, ez0, ex1, ez1) in enumerate([(x0 - 1, z0 - 1, x1 + 1, z1 + 1), (x0, z0, x1, z1)]):
        y = floor_y - 1 - i
        for x in range(ex0, ex1 + 1):
            stair(b, (x, y, ez0), 'minecraft:dark_oak_stairs', 'south', 'top')
            stair(b, (x, y, ez1), 'minecraft:dark_oak_stairs', 'north', 'top')
        for z in range(ez0 + 1, ez1):
            stair(b, (ex0, y, z), 'minecraft:dark_oak_stairs', 'east', 'top')
            stair(b, (ex1, y, z), 'minecraft:dark_oak_stairs', 'west', 'top')
    for x in range(x0 + 1, x1):
        for z in range(z0 + 1, z1):
            slab(b, (x, floor_y - 3, z), 'minecraft:dark_oak_slab', 'top')
    r0 = min(x1 - x0, z1 - z0) / 4.0
    cone(b, (x0 + x1) // 2, (z0 + z1) // 2, floor_y - 4, spire, r0, GREEN_SPIRE, salt=251, down=True,
         tip='minecraft:lightning_rod')


def hanging_hall(b, x0, z0, x1, z1, floor_y, spire=10):
    """A hall hanging from the shelf: floor, walls, ceiling, a solid neck up into the rock."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            b[(x, floor_y, z)] = (tex(FLOOR_WOOD, x, floor_y, z, 252), None, None)
            edge = x in (x0, x1) or z in (z0, z1)
            for y in range(floor_y + 1, floor_y + 9):
                if not edge:
                    b[(x, y, z)] = AIR
                elif x in (x0, x1) and z in (z0, z1):
                    b[(x, y, z)] = (BEAM, None, None)
                else:
                    b[(x, y, z)] = (tex(PALE, x, y, z, 253), None, None)
            b[(x, floor_y + 9, z)] = ('minecraft:dark_oak_planks', None, None)
            for y in range(floor_y + 10, 61):
                b[(x, y, z)] = (tex(PALE, x, y, z, 254), None, None)
    inverted_roof_and_spire(b, x0, z0, x1, z1, floor_y, spire)


def opening(b, x0, z0, x1, z1, y0, y1):
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for z in range(min(z0, z1), max(z0, z1) + 1):
            for y in range(y0, y1 + 1):
                b[(x, y, z)] = AIR


def chains_up(b, x, y0, z):
    for y in range(y0, 61):
        if (x, y, z) not in b or b[(x, y, z)][0] == 'minecraft:air':
            put(b, (x, y, z), 'minecraft:chain', {'axis': 'y', 'waterlogged': 'false'})


def great_library(b, ents):
    """Spec 5: 'centuries of Air Nomad teachings, some texts predating paper, carved into clay or
    inked on bamboo'. Adept scroll loot. Its north door is the temple's airbending-only front door."""
    x0, z0, x1, z1, f = 4, 26, 22, 42, 48
    hanging_hall(b, x0, z0, x1, z1, f)
    for x in range(x0 + 1, x1):
        for z in (z0 + 1, z1 - 1):
            for y in (f + 1, f + 2, f + 3):
                put(b, (x, y, z), 'minecraft:bookshelf')
    for z in range(z0 + 2, z1 - 1):
        if z == 34:
            continue                                      # keep the east doorway's approach clear
        for x in (x0 + 1, x1 - 1):
            for y in (f + 1, f + 2, f + 3):
                put(b, (x, y, z), 'minecraft:bamboo_block' if z % 3 == 0 else 'minecraft:terracotta')
    for (x, z) in ((10, 31), (16, 31), (10, 37), (16, 37)):
        put(b, (x, f + 1, z), 'minecraft:lectern', {'facing': 'south', 'has_book': 'false', 'powered': 'false'})
    for x in range(8, 19, 5):                             # low shelves of clay tablets
        slab(b, (x, f + 1, 34), 'minecraft:bamboo_mosaic_slab')
        put(b, (x, f + 2, 34), 'minecraft:brown_terracotta')
    chest(b, (6, f + 1, 40), 'east', LOOT)
    chest(b, (20, f + 1, 28), 'west', LOOT)
    put(b, (13, f + 1, 40), 'minecraft:lantern')
    put(b, (13, f + 1, 28), 'minecraft:lantern')
    for z in range(z0 + 1, z1):                           # a clear aisle, door to door
        if z not in (28, 40):                             # (the two lanterns stay)
            b[(13, f + 1, z)] = AIR
        b[(13, f + 2, z)] = AIR
    for x in range(14, x1):                               # and across to the east doorway
        b[(x, f + 1, 34)] = AIR
        b[(x, f + 2, 34)] = AIR
    for x in (12, 13):                                    # the airbending front door, north wall
        for y in range(f + 1, f + 4):
            put(b, (x, y, z0), 'avatarbending:air_door', {'facing': 'north', 'open': 'false'})
    put(b, (12, f + 4, z0), 'avatarbending:air_door_lock', {'facing': 'north', 'master_only': 'false'})
    opening(b, x1, 34, x1, 34, f + 1, f + 2)             # east doorway to the anointing hall
    ents.append(painting(x1 - 1, f + 4, 31, 'west', 'avatarbending:flying_bison'))
    ents.append(painting(x0 + 1, f + 4, 36, 'east', 'avatarbending:flying_bison'))


def anointing_hall(b, ents):
    """Spec 4 stage 3: hung with Air Nomad banners, filled with burning incense, wind chimes for
    the bent smoke to ring; the presiding master's dais and the master seat (R-SEATSITE)."""
    x0, z0, x1, z1, f = 27, 26, 45, 42, 50
    hanging_hall(b, x0, z0, x1, z1, f)
    for x in range(x0 + 1, 43):                           # the aisle
        put(b, (x, f + 1, 34), 'minecraft:yellow_carpet')
        put(b, (x, f + 1, 33), 'minecraft:orange_carpet')
    put(b, (43, f + 1, 34), 'avatarbending:presiding_master', {'facing': 'west'})
    put(b, (43, f + 1, 30), 'avatarbending:master_seat', {'facing': 'west'})
    for x in (30, 36, 40):
        put(b, (x, f + 1, z0 + 1), 'avatarbending:air_nomad_banner', {'facing': 'south'})
        put(b, (x, f + 1, z1 - 1), 'avatarbending:air_nomad_banner', {'facing': 'north'})
    for (x, z) in ((29, 29), (29, 39), (41, 29), (41, 39)):
        put(b, (x, f + 1, z), 'avatarbending:incense_burner', {'lit': 'true'})
    for x in (32, 36, 40):
        put(b, (x, f + 6, 34), 'avatarbending:wind_chimes')
    opening(b, x0, 34, x0, 34, f + 1, f + 2)             # west doorway from the library
    opening(b, x1, 33, x1, 33, f + 1, f + 2)             # east doorway to the Pai Sho hall
    ents.append(painting(38, f + 4, z0 + 1, 'south', 'avatarbending:flying_bison'))


def pai_sho_hall(b):
    """Spec 5: 'giant Pai Sho table' -- a board inlaid in the floor: red and white gardens
    divided by the centre lines, a gold centre."""
    x0, z0, x1, z1, f = 50, 26, 64, 40, 46
    hanging_hall(b, x0, z0, x1, z1, f)
    cx, cz = 57, 33
    for x in range(cx - 6, cx + 7):
        for z in range(cz - 6, cz + 7):
            if math.hypot(x - cx, z - cz) > 6.5:
                continue
            dx, dz = x - cx, z - cz
            if dx == 0 and dz == 0:
                name = 'minecraft:gold_block'
            elif dx == 0 or dz == 0:
                name = 'minecraft:black_wool'
            else:
                name = 'minecraft:red_wool' if dx * dz > 0 else 'minecraft:white_wool'
            put(b, (x, f, z), name)
    opening(b, x0, 33, x0, 33, f + 1, f + 2)             # from the anointing hall
    opening(b, x1, 33, x1, 33, f + 1, f + 2)             # from the Mushroom Bridge
    opening(b, 57, z1, 57, z1, f + 1, f + 2)             # down to the airball court


def echo_chamber(b, cx=12, cz=53, R=6, f=42):
    """Spec 5: 'an all-day echo chamber' -- a tall bare cylinder."""
    disc(b, cx, f, cz, R, PATH, salt=261)
    cylinder_shell(b, cx, cz, f + 1, 60, R, PALE, salt=262)
    clear_cylinder(b, cx, cz, f + 1, 58, R)
    disc(b, cx, 59, cz, R + 0.5, 'minecraft:dark_oak_planks')
    cone(b, cx, cz, f - 1, 10, R - 1.0, GREEN_SPIRE, salt=263, down=True, tip='minecraft:lightning_rod')
    opening(b, cx + R, cz, cx + R, cz, f + 1, f + 2)
    put(b, (cx + R + 1, f, cz), 'minecraft:spruce_planks')             # to the racetrack


def zephyr_yard(b):
    """Spec 5: 'a courtyard of airbending training contraptions under the cliffside, exposed to
    the currents ... a constant droning low hum' -- a training area and a recovery site."""
    x0, z0, x1, z1, f = 24, 47, 44, 63, 40
    fill(b, x0, f, z0, x1, f, z1, 'minecraft:spruce_planks')
    for (x, z) in ((x0, z0), (x1, z0), (x0, z1), (x1, z1)):
        fill(b, x, f + 1, z, x, 60, z, BEAM)
    for x in range(27, 42, 4):                            # vanes on posts: the humming contraptions
        for z in range(50, 61, 5):
            fill(b, x, f + 1, z, x, f + 2, z, 'minecraft:spruce_fence')
            put(b, (x, f + 3, z), 'minecraft:spruce_trapdoor',
                {'facing': 'north', 'half': 'top', 'open': 'true', 'powered': 'false', 'waterlogged': 'false'})
    for (x, z) in ((30, 55), (38, 55), (34, 60)):
        put(b, (x, f + 2, z), 'avatarbending:air_ambience', {'ambience': 'zephyr_hum'})
    for x in (28, 31, 34, 37):
        put(b, (x, f + 1, 49), 'avatarbending:meditation_mat', {'zephyr': 'true'})
    stair(b, (23, f + 1, 55), 'minecraft:spruce_stairs', 'west')      # up to the racetrack
    stair(b, (22, f + 2, 55), 'minecraft:spruce_stairs', 'west')


def racetrack(b):
    """R-TIER9: the Western temple's racetrack, a two-wide loop at y 42 around the Zephyr Yard.
    Start on the west side, pass the three gates in order, finish on the west side again."""
    y = 42
    for x in range(20, 48):
        for z in range(44, 66):
            if x <= 21 or x >= 46 or z <= 45 or z >= 64:
                put(b, (x, y, z), 'minecraft:spruce_planks')
    for (x, z) in [(20, zz) for zz in range(44, 66, 6)] + [(47, zz) for zz in range(44, 66, 6)]:
        chains_up(b, x, y + 1, z)
    put(b, (21, y + 1, 52), 'avatarbending:trial_mat', {'kind': 'racetrack', 'role': 'start'})
    put(b, (21, y + 1, 57), 'avatarbending:trial_mat', {'kind': 'racetrack', 'role': 'finish'})
    for i, (x, z) in enumerate(((21, 45), (46, 45), (46, 64))):
        put(b, (x, y + 1, z), 'avatarbending:trial_checkpoint', {'marker': 'track_gate', 'index': str(i)})
    for k in range(10):                                   # the flight down to the court
        stair(b, (48, y - k, 45 + k), 'minecraft:spruce_stairs', 'north')
        for dy in (1, 2, 3):
            b[(48, y - k + dy, 45 + k)] = AIR
    put(b, (48, 32, 55), 'minecraft:spruce_planks')
    put(b, (49, 32, 55), 'minecraft:spruce_planks')


def airball_court(b):
    """Spec 8, at the Hanging Temple: canon's fierce Eastern-Western airball rivalry."""
    x0, z0, x1, z1, f = 50, 44, 70, 60, 32
    fill(b, x0, f, z0, x1, f, z1, 'minecraft:dark_oak_planks')
    goal = (69, f + 5, 52)
    home = (goal[0] - 10, goal[1] + 2, goal[2])
    poles = 0
    for x in range(x0 + 1, x1):
        for z in range(z0 + 1, z1):
            if abs(x - home[0]) <= 1 and abs(z - home[2]) <= 1:
                continue
            if abs(x - goal[0]) <= 2 and abs(z - goal[2]) <= 2:
                continue
            if noise(x, 0, z, 271) < 0.34:
                h = 5 + int(noise(x, 1, z, 272) * 3)
                fill(b, x, f + 1, z, x, f + h, z, 'minecraft:stripped_spruce_log', {'axis': 'y'})
                poles += 1
    fill(b, goal[0], f + 1, goal[2], goal[0], goal[1] - 1, goal[2], 'minecraft:stripped_dark_oak_log', {'axis': 'y'})
    put(b, goal, 'avatarbending:airball_goal', {'facing': 'west'})
    for (x, z) in ((x1, z0), (x0, z1), (x1, z1), (60, z1)):
        chains_up(b, x, f + 1, z)
    return poles


def walkways(b):
    """Stone walkways at y 32 from the cliff tunnels (Hall of Statues, sanctuary door) to the
    airball court, slung on chains from the shelf."""
    for x in range(18, 52):
        for z in (24, 25):
            put(b, (x, 32, z), 'minecraft:polished_andesite')
    for z in range(26, 45):
        for x in (49, 50, 51):
            put(b, (x, 32, z), 'minecraft:polished_andesite')
    for x in range(18, 52, 8):
        chains_up(b, x, 33, 25)


def bridges(b):
    """Library -> anointing hall (up two), anointing -> Pai Sho (down four), Pai Sho -> court
    (a spiral stair down fourteen)."""
    put(b, (23, 48, 34), 'minecraft:spruce_planks')
    put(b, (24, 48, 34), 'minecraft:spruce_planks')
    stair(b, (25, 49, 34), 'minecraft:spruce_stairs', 'east')
    put(b, (26, 50, 34), 'minecraft:spruce_planks')
    for i, x in enumerate((46, 47, 48)):
        stair(b, (x, 49 - i, 33), 'minecraft:spruce_stairs', 'west')
        for dy in (1, 2, 3):
            b[(x, 49 - i + dy, 33)] = AIR
    put(b, (49, 46, 33), 'minecraft:spruce_planks')
    fill(b, 57, 33, 42, 57, 46, 42, BEAM)                 # spiral core
    spiral_stair(b, 57, 42, 1, 33, 45, start=5)          # top step (57,45,41) under the door


def mushroom_rock_and_bridge(b):
    """Spec 5: 'a later makeshift bridge near a grey basalt rock with a dome on top that looks
    like a mushroom from a distance. One person wide. This is the canon non-airbender entrance.'
    A stair spirals up the stalk from the ground and through the dome; the bridge runs north
    from the dome to the Pai Sho hall, and on to the air duct at the cliff face."""
    cx, cz = 75, 50
    for y in range(0, 40):
        disc(b, cx, y, cz, 2.2, BASALT, salt=281)
    for y in range(39, 46):
        r = 4.5 * math.sqrt(max(0.0, 1.0 - ((y - 39) / 6.5) ** 2))
        disc(b, cx, y, cz, max(r, 1.0), BASALT, salt=282)
    spiral_stair(b, cx, cz, 3, 1, 45, start=7, stairs='minecraft:cobblestone_stairs')
    for z in range(23, 47):                               # the one-wide bridge, north
        put(b, (cx, 46, z), 'minecraft:spruce_planks')
        for dy in (1, 2, 3):
            b[(cx, 46 + dy, z)] = AIR
        if z % 4 == 0:
            chains_up(b, cx - 1, 46, z)
            chains_up(b, cx + 1, 46, z)
    for x in range(65, cx):                               # branch west to the Pai Sho hall
        put(b, (x, 46, 33), 'minecraft:spruce_planks')


def build_halls():
    b, ents = {}, []
    great_library(b, ents)
    anointing_hall(b, ents)
    pai_sho_hall(b)
    echo_chamber(b)
    zephyr_yard(b)
    racetrack(b)
    poles = airball_court(b)
    walkways(b)
    bridges(b)
    mushroom_rock_and_bridge(b)
    print('  court poles:', poles)
    assert poles >= 60, 'the hanging court is still a forest of poles'
    return b, ents


def checks(crag_b, halls_b):
    """R-HANGING guards: invisible from above, and every place walkable by its canon route."""
    for (x, y, z) in halls_b:
        assert z <= SHELF_EDGE - 1 and 0 <= x < W, 'hall cell %s sticks out from under the shelf' % ((x, y, z),)
    whole = dict(crag_b)
    merge(whole, halls_b)
    ring = square_ring(75, 50, 3)
    foot = (ring[7][0], 2, ring[7][1])                    # the bottom step of the mushroom stair
    places = [
        ('Pai Sho hall', (57, 47, 29)), ('anointing hall', (40, 51, 34)), ('Great Library', (13, 49, 34)),
        ('airball court', (59, 33, 52)), ('Zephyr Yard', (26, 41, 58)), ('echo chamber', (12, 43, 53)),
        ('racetrack start', (21, 43, 52)), ('Hall of Statues', (15, 33, 14)),
        ('sanctuary, by the air duct', (50, 33, 8)),
    ]
    assert_reachable(whole, foot, places, doors_open=False, label='hanging, Mushroom Bridge (non-bender)')
    meadow = (3, 68, 9)
    assert_reachable(whole, meadow, [('entrance landing', (12, 49, 23)), ('Great Library', (13, 49, 34)),
                                     ('sanctuary, by its door', (50, 33, 8))],
                     doors_open=True, label='hanging, cliff steps (airbender)')
    shut = reachable(whole, (12, 49, 23), doors_open=False)
    assert (13, 49, 34) not in shut, 'the library front door must actually be shut to non-benders'
    print('  front door holds: the landing reaches', len(shut), 'cells without the library')
    return whole


def main():
    crag_b, crag_e = build_crag()
    halls_b, halls_e = build_halls()
    whole = checks(crag_b, halls_b)
    write('hanging_crag', crag_b, crag_e)
    write('hanging_halls', halls_b, halls_e)
    write_preview('hanging_preview', whole, crag_e + halls_e)
    write_preview('hanging_sanctuary_cut', cut_near_half(crop(crag_b, 40, 30, 0, 60, 58, 21), 'z'))
    write_preview('hanging_statues_cut', cut_near_half(crop(crag_b, 6, 30, 0, 32, 56, 21), 'z'))
    write_preview('hanging_library_cut', cut_near_half(crop(halls_b, 2, 30, 24, 24, 60, 44), 'z'))
    write_preview('hanging_anointing_cut', cut_near_half(crop(halls_b, 25, 34, 24, 47, 60, 44), 'z'))
    # an orbit *below* the temple for the flythrough (spec 5 rendering note)
    import json
    frames = []
    for i in range(180):
        a = 2 * math.pi * i / 180.0
        frames.append(['f%05d' % i, 40 + 75 * math.cos(a), -20 + 8 * math.sin(2 * a), 35 + 75 * math.sin(a), 40, 45, 38])
    with open(os.path.join(PREVIEW_DIR, 'orbit_below.json'), 'w', encoding='utf-8') as fh:
        json.dump(frames, fh)


if __name__ == '__main__':
    main()
```

The library's aisle loops keep the two lanterns and clear column x = 13 and row z = 34 (feet and
head height), so `checks()` can walk from the north door and from the east doorway to the middle
of the room; the side shelves skip z = 34 for the same reason.

- [ ] **Step 3: Run it**

```bash
python build_scripts/air/generate_hanging_temple.py
```

Expected: `court poles: N` (N ≥ 60), two `walk check hanging ...` lines, `front door holds ...`,
two `wrote ...structures/air/hanging_*.nbt` lines and five previews. Any failed walk check names
the place that cannot be reached — fix the bridge/stair geometry and re-run; never weaken a check.

- [ ] **Step 4: Renders — from below, from above, and every sealed room cut away**

```bash
S=.claude/skills/rendering-minecraft-structures
python $S/render_structure.py build/air_preview/hanging_preview.nbt
python $S/textured/export_assets.py build/air_preview/hanging_*.nbt \
  src/main/resources/data/avatarbending/structures/air/hanging_*.nbt \
  --jar ~/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar \
  --mod src/main/resources/assets/avatarbending --mod-namespace avatarbending
```

`build_scripts/air/shots_hanging.json`:

```json
[
  ["below_front",   40, -30,  95,  40, 42, 40],
  ["below_east",   110,  -5,  30,  45, 42, 40],
  ["level_front",   40,  40, 150,  40, 42, 35],
  ["from_above",    40, 170,  45,  40, 67, 40],
  ["mushroom",     105,  22,  85,  75, 30, 45],
  ["sanctuary_cut", 10,  14,  40,  10, 14,  5],
  ["statues_cut",   13,  12,  40,  13, 13,  5],
  ["library_cut",   11,  24,  40,  11, 22,  8],
  ["anointing_cut", 11,  20,  40,  11, 18,  8]
]
```

```bash
for n in hanging_preview hanging_sanctuary_cut hanging_statues_cut hanging_library_cut hanging_anointing_cut; do
  python build_scripts/render_flythrough.py --nbt $n.nbt --stills build_scripts/air/shots_hanging.json
  mkdir -p build/air_renders/$n && cp build/video/frames/*.png build/air_renders/$n/
done
# the flythrough from below (spec 5 rendering note), encoded from the generated orbit
python build_scripts/render_flythrough.py --nbt hanging_preview.nbt --stills build/air_preview/orbit_below.json
ffmpeg -y -framerate 30 -i build/video/frames/f%05d.png -c:v libx264 -pix_fmt yuv420p -crf 18 \
       build/video/hanging_from_below.mp4
```

Open with the Read tool at least: `hanging_preview/below_front.png`, `below_east.png`,
`level_front.png`, `from_above.png`, `mushroom.png`, and each `*_cut` room still; sample three
frames of the orbit (`f00000`, `f00060`, `f00120`). Check, specifically:
- **from above** shows only the meadow, the slab circle and its five finger columns — no hall,
  spire or bridge (the spec's "invisible to anyone passing above"); the generator's assertion
  guarantees the footprint, the render confirms nothing peeks over the lip
- **from below** every hall reads inverted: eaves stepping in as they descend, green spires
  pointing down, necks fused into the rock; the shelf underside has drips, not a flat ceiling
- **the Mushroom Bridge** is one plank wide, from a grey basalt stalk with a dome that reads as a
  mushroom; the stair winds up the stalk and through the dome
- **the sanctuary cut** shows the 16-statue helix and the south door with its pipe ring; the
  duct mouth is visible low in the east wall
- **the Hall of Statues** shows three ~15-tall nuns on 5 x 5 daises; the painting on the back wall
- **the library cut**: shelves, bamboo and clay texts, lecterns, both chests, two paintings;
  **the anointing cut**: carpet aisle to the dais, banners both sides, four incense burners, three
  chimes overhead, the seat beside the dais
- **density**: chains read as thin hangers, not a curtain (skill rule, textured view)

- [ ] **Step 5: Worldgen JSON**

`data/avatarbending/worldgen/template_pool/air/hanging_temple.json`:
```json
{ "fallback": "minecraft:empty",
  "elements": [ { "weight": 1, "element": {
      "element_type": "minecraft:list_pool_element", "projection": "rigid",
      "elements": [
        { "element_type": "minecraft:single_pool_element", "location": "avatarbending:air/hanging_crag",
          "processors": "minecraft:empty", "projection": "rigid" },
        { "element_type": "minecraft:single_pool_element", "location": "avatarbending:air/hanging_halls",
          "processors": "minecraft:empty", "projection": "rigid" } ] } } ] }
```
`data/avatarbending/worldgen/structure/hanging_air_temple.json`:
```json
{
  "type": "minecraft:jigsaw",
  "biomes": "#avatarbending:has_structure/hanging_air_temple",
  "step": "surface_structures",
  "spawn_overrides": {},
  "terrain_adaptation": "none",
  "start_pool": "avatarbending:air/hanging_temple",
  "size": 1,
  "start_height": { "absolute": 0 },
  "project_start_to_heightmap": "WORLD_SURFACE_WG",
  "max_distance_from_center": 80,
  "use_expansion_hack": false
}
```
`data/avatarbending/worldgen/structure_set/hanging_air_temple.json` (rare: twice the summit's
spacing):
```json
{ "structures": [ { "structure": "avatarbending:hanging_air_temple", "weight": 1 } ],
  "placement": { "type": "minecraft:random_spread", "spacing": 96, "separation": 40, "salt": 741230402 } }
```
`data/avatarbending/tags/worldgen/biome/has_structure/hanging_air_temple.json` (R-HANGING:
mountain biomes only):
```json
{ "values": [ "minecraft:jagged_peaks", "minecraft:stony_peaks", "minecraft:windswept_hills",
              "minecraft:windswept_gravelly_hills" ] }
```
`terrain_adaptation: none` because the crag brings its own ground contact; `list_pool_element`
and its `elements` key are verified against 1.20.1's `ListPoolElement` codec.

- [ ] **Step 6: GameTests (append to `AirWorldDataGameTests`)**

```java
    @GameTest(template = "empty")
    public static void theHangingTempleIsRegisteredWorldgen(GameTestHelper h) {
        var access = h.getLevel().registryAccess();
        ResourceLocation id = new ResourceLocation(AvatarBending.MODID, "hanging_air_temple");
        h.assertTrue(access.registryOrThrow(Registries.STRUCTURE).containsKey(id), "structure registered");
        h.assertTrue(access.registryOrThrow(Registries.STRUCTURE_SET).containsKey(id), "structure set registered");
        h.assertTrue(access.registryOrThrow(Registries.TEMPLATE_POOL)
                .containsKey(new ResourceLocation(AvatarBending.MODID, "air/hanging_temple")), "list pool registered");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theFlyingBisonPaintingExists(GameTestHelper h) {
        h.assertTrue(ForgeRegistries.PAINTING_VARIANTS.containsKey(new ResourceLocation(AvatarBending.MODID, "flying_bison")),
                "the templates' paintings need their variant registered");
        h.succeed();
    }
```

(The manifest test from Task 11 now also loads `hanging_crag` and `hanging_halls` and checks
every block id they use.)

- [ ] **Step 7: Build and run**

`python build_scripts/air/generate_air_textures.py`; `HEAVY build --console=plain`;
`HEAVY runGameTestServer --console=plain` → all pass (2 new; the manifest test now covers 5 templates).

- [ ] **Step 8: Break it**

1. In `great_library`, replace the `air_door` put with `b[(x, y, z0)] = AIR` (an open doorway)
   → the generator aborts: `the library front door must actually be shut to non-benders`. Restore.
2. In `mushroom_rock_and_bridge`, stop the bridge at `range(30, 47)` → the generator aborts naming
   `sanctuary, by the air duct`. Restore.
3. In `racetrack`, extend the loop to `range(44, 70)` in z → the generator aborts: `sticks out
   from under the shelf`. Restore.
4. Comment out the `PAINTINGS.register` line in `AvatarBending` → `theFlyingBisonPaintingExists`
   fails. Restore.

- [ ] **Step 9: Commit**

```bash
git add build_scripts/air/generate_hanging_temple.py build_scripts/air/shots_hanging.json \
        build_scripts/air/generate_air_textures.py \
        src/main/resources/data/avatarbending/structures/air/hanging_crag.nbt \
        src/main/resources/data/avatarbending/structures/air/hanging_halls.nbt \
        src/main/resources/data/avatarbending/air_worldgen_manifest.json \
        src/main/java/com/avatarbending/registry/AirPaintings.java \
        src/main/java/com/avatarbending/AvatarBending.java \
        src/main/resources/assets/avatarbending/textures/painting/flying_bison.png \
        src/main/resources/data/avatarbending/worldgen/structure/hanging_air_temple.json \
        src/main/resources/data/avatarbending/worldgen/structure_set/hanging_air_temple.json \
        src/main/resources/data/avatarbending/worldgen/template_pool/air/hanging_temple.json \
        src/main/resources/data/avatarbending/tags/worldgen/biome/has_structure/hanging_air_temple.json \
        src/main/resources/assets/avatarbending/lang/en_us.json \
        src/main/java/com/avatarbending/gametest/air/AirWorldDataGameTests.java
git commit -m "feat(air-world): the Hanging Temple -- own overhang, inverted halls, Mushroom Bridge, ducts

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---
### Task 13: Sound pass, part 1 — Tier 1 retunes and Tier 2 layered composites for every cue

Master spec 10.1 and ruling R-SOUND: every cue exists free first. Spec 9's palette is the brief:
windup = an indrawn breath and a rising intake; release = a clean pressurised *whoomph* (packets)
or a long rushing exhale (streams); swipe/blades = a keen thin whistle, the blade with a metallic
top end; scooter = a low rotating burr that must not fatigue; tornado/spout = rushing loops with a
hollow core; concussive wake = one pulse per lap; spiritual projection = near-silence; bison
whistle = a faint puff and nothing else; the sanctuary door = a flute; ambience = the Zephyr hum,
the hallways, the chimes.

**How the tiers are built (ruling R-LAYERING).** A Tier-1 *layer* is one `sounds.json` event that
retunes one vanilla event (`"type": "event"` + volume/pitch, which multiply — verified). A Tier-2
*cue* is a list of layers that `AirSounds.play` fires together. The cue table is pure data in
`core/air/sound/AirCueTable`, so Plan 4B plays `AirSounds.play(level, x, y, z, AirCue.AIR_BLAST_RELEASE,
SoundSource.PLAYERS)` and never names a vanilla sound.

**Files:**
- Create: `src/main/java/com/avatarbending/core/air/sound/AirCueTable.java`
- Create: `src/main/java/com/avatarbending/registry/AirSounds.java`
- Create or modify: `src/main/resources/assets/avatarbending/sounds.json` (one contiguous air block)
- Modify: `src/main/java/com/avatarbending/world/air/TempleSfx.java` (route every moment through cues)
- Modify: `src/main/java/com/avatarbending/block/air/WindChimesBlock.java` (ambient ring via the cue)
- Modify: `src/main/java/com/avatarbending/AvatarBending.java` (one line)
- Modify: `en_us.json` (layer subtitles)
- Test: `src/test/java/com/avatarbending/core/air/sound/AirCueTableTest.java`
- Modify: `AirWorldDataGameTests.java` (layers registered)

**Interfaces:**
- Consumes: `TempleSfx.Moment` names (Task 3)
- Produces:
  - `AirCueTable.AirCue` (enum, below); `record Layer(String event, float volume, float pitch)`;
    `List<Layer> layers(AirCue)`; `List<AirCue> forAbility(String path)`;
    `List<String> LAYERS`; `List<String> HEROES` (empty until Task 14); `ABILITY_PATHS` (17)
  - `AirSounds.SOUNDS`; `AirSounds.play(Level, double, double, double, AirCue, SoundSource)`;
    `AirSounds.playLocal(Level, double, double, double, AirCue, SoundSource, float volumeScale)`

- [ ] **Step 1: Write the failing test**

`src/test/java/com/avatarbending/core/air/sound/AirCueTableTest.java`:

```java
package com.avatarbending.core.air.sound;

import com.avatarbending.core.air.sound.AirCueTable.AirCue;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class AirCueTableTest {
    private static final Path SOUNDS = Path.of("src/main/resources/assets/avatarbending/sounds.json");

    private static JsonObject soundsJson() throws IOException {
        return JsonParser.parseString(Files.readString(SOUNDS, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Test
    void everyTechniqueHasAWindupAndAPayoff() {
        assertEquals(17, AirCueTable.ABILITY_PATHS.size(), "16 techniques + Yangchen's");
        for (String path : AirCueTable.ABILITY_PATHS) {
            List<AirCue> cues = AirCueTable.forAbility(path);
            assertTrue(cues.size() >= 2, path + " needs at least two cues (spec 9: windup, release, impact, loop)");
            assertTrue(cues.stream().anyMatch(c -> c.name().endsWith("_RELEASE") || c.name().endsWith("_LOOP")
                    || c.name().endsWith("_IMPACT") || c.name().endsWith("_PULSE")), path + " needs a payoff cue");
            for (AirCue c : cues) assertFalse(AirCueTable.layers(c).isEmpty(), c + " has no sound");
        }
    }

    @Test
    void everyCueUsesOnlyDeclaredLayers() {
        Set<String> known = new HashSet<>(AirCueTable.LAYERS);
        known.addAll(AirCueTable.HEROES);
        for (AirCue c : AirCue.values()) {
            assertFalse(AirCueTable.layers(c).isEmpty(), c + " has no layers");
            for (AirCueTable.Layer l : AirCueTable.layers(c)) {
                assertTrue(known.contains(l.event()), c + " uses undeclared layer " + l.event());
                assertTrue(l.volume() > 0f && l.volume() <= 2f && l.pitch() >= 0.5f && l.pitch() <= 2f,
                        c + " volume/pitch out of Minecraft's playable range");
            }
        }
    }

    @Test
    void soundsJsonDeclaresEveryLayerAndHeroAsOneContiguousAirBlock() throws IOException {
        JsonObject json = soundsJson();
        List<String> keys = new ArrayList<>(json.keySet());
        for (String l : AirCueTable.LAYERS) assertTrue(json.has(l), "sounds.json lacks " + l);
        for (String h : AirCueTable.HEROES) assertTrue(json.has(h), "sounds.json lacks " + h);
        int first = -1, last = -1;
        for (int i = 0; i < keys.size(); i++) {
            if (keys.get(i).startsWith("air.")) {
                if (first < 0) first = i;
                last = i;
            }
        }
        for (int i = first; i <= last; i++) {
            assertTrue(keys.get(i).startsWith("air."), "R-REGISTRIES: air entries must be one contiguous block, found "
                    + keys.get(i) + " inside it");
        }
    }

    @Test
    void retunesAreVanillaEventsNotFilePaths() throws IOException {
        JsonObject json = soundsJson();
        for (String l : AirCueTable.LAYERS) {
            var s = json.getAsJsonObject(l).getAsJsonArray("sounds").get(0).getAsJsonObject();
            assertEquals("event", s.get("type").getAsString(), l + " must be a Tier-1 retune of a vanilla event");
            assertTrue(s.get("name").getAsString().startsWith("minecraft:"), l + " must retune a vanilla event");
        }
    }

    @Test
    void theHeroBudgetIsEight() {
        assertTrue(AirCueTable.HEROES.size() <= 8, "R-SOUND: at most eight paid hero cues for air");
    }

    @Test
    void everyTempleMomentHasACue() {
        for (com.avatarbending.world.air.TempleSfx.Moment m : com.avatarbending.world.air.TempleSfx.Moment.values()) {
            assertDoesNotThrow(() -> AirCue.valueOf(m.name()), "TempleSfx." + m + " has no AirCue");
        }
    }
}
```

Run: `HEAVY test --tests "com.avatarbending.core.air.sound.*" --console=plain` → FAIL (no `AirCueTable`).

- [ ] **Step 2: `AirCueTable` (pure)**

```java
package com.avatarbending.core.air.sound;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Every air sound cue (spec 9) as data: which Tier-1 layers (retuned vanilla events declared in
 * sounds.json) fire together, at what volume and pitch. Pure -- Plan 4B and the temple blocks name
 * a cue; AirSounds plays its layers (ruling R-LAYERING). Task 14 swaps eight cues to hero layers.
 */
public final class AirCueTable {
    public record Layer(String event, float volume, float pitch) {}

    public enum AirCue {
        AIR_BLAST_WINDUP, AIR_BLAST_RELEASE, AIR_BLAST_IMPACT,
        AIR_BALL_WINDUP, AIR_BALL_RELEASE, AIR_BALL_IMPACT,
        AIR_SHIELD_WINDUP, AIR_SHIELD_LOOP, AIR_SHIELD_IMPACT,
        AIR_SWIPE_WINDUP, AIR_SWIPE_RELEASE,
        AIR_PULL_WINDUP, AIR_PULL_RELEASE,
        WIND_RUN_LOOP, WIND_RUN_RELEASE,
        AIR_BOMB_WINDUP, AIR_BOMB_IMPACT,
        BREATH_OF_WIND_WINDUP, BREATH_OF_WIND_RELEASE,
        DIRECTED_FUNNEL_WINDUP, DIRECTED_FUNNEL_LOOP, DIRECTED_FUNNEL_RELEASE,
        AIRCUPRESSURE_WINDUP, AIRCUPRESSURE_RELEASE, AIRCUPRESSURE_IMPACT,
        AIR_SCOOTER_WINDUP, AIR_SCOOTER_LOOP,
        AIR_SPOUT_WINDUP, AIR_SPOUT_LOOP,
        TORNADO_WINDUP, TORNADO_LOOP,
        AIR_BLADES_WINDUP, AIR_BLADES_RELEASE, AIR_BLADES_IMPACT,
        CONCUSSIVE_WAKE_PULSE, CONCUSSIVE_WAKE_RELEASE,
        SPIRITUAL_PROJECTION_LOOP, SPIRITUAL_PROJECTION_RELEASE,
        YANGCHEN_SUFFOCATION_WINDUP, YANGCHEN_SUFFOCATION_RELEASE,
        // temple moments (TempleSfx.Moment names) and ambience
        AWAKENING, TIER_CLEARED, TRIAL_BEGUN, TRIAL_FAILED, GATE_SPIN, GATE_STRIKE, DOOR_CHARGE,
        DOOR_OPEN, DOOR_CLOSE, BELLOWS_PUMP, REFUSED, SEAT_TEACH, INVENTION, CHIMES, INCENSE_BEND,
        ANOINTING, AIRBALL_BOUNCE, AIRBALL_GOAL, STRAW_EXTINGUISH, STRAW_IGNITE, SAND_PAINT,
        SAND_SCATTER, ZEPHYR_HUM, WIND_HALLWAY, BISON_WHISTLE
    }

    public static final List<String> ABILITY_PATHS = List.of(
            "air_blast", "air_ball", "air_shield", "air_swipe", "air_pull", "wind_run", "air_bomb",
            "breath_of_wind", "directed_funnel", "aircupressure", "air_scooter", "air_spout", "tornado",
            "air_blades", "concussive_wake", "spiritual_projection", "yangchen_suffocation");

    /** Tier-1 layers: each one sounds.json event retuning one vanilla event. */
    public static final List<String> LAYERS = List.of(
            "air.layer.breath_in", "air.layer.gather", "air.layer.whoomph", "air.layer.puff",
            "air.layer.exhale", "air.layer.rush", "air.layer.whistle", "air.layer.edge",
            "air.layer.thump", "air.layer.burr", "air.layer.flap", "air.layer.hollow",
            "air.layer.room_tone", "air.layer.snap", "air.layer.pulse", "air.layer.flute",
            "air.layer.chime", "air.layer.bell", "air.layer.wood_knock", "air.layer.wood_strike",
            "air.layer.door_slide", "air.layer.levelup", "air.layer.beacon", "air.layer.fire_out",
            "air.layer.fire_catch", "air.layer.sand", "air.layer.drone", "air.layer.hallway",
            "air.layer.whistle_puff");

    /** Tier-3 hero layers (Task 14). Empty until the eight files exist. */
    public static final List<String> HEROES = List.of();

    private static final Map<AirCue, List<Layer>> TABLE = new EnumMap<>(AirCue.class);

    private static Layer l(String name, float volume, float pitch) {
        return new Layer("air.layer." + name, volume, pitch);
    }

    private static void cue(AirCue cue, Layer... layers) { TABLE.put(cue, List.of(layers)); }

    static {
        cue(AirCue.AIR_BLAST_WINDUP, l("breath_in", 0.7f, 1.2f));
        cue(AirCue.AIR_BLAST_RELEASE, l("whoomph", 1.0f, 1.0f), l("puff", 0.8f, 1.1f));
        cue(AirCue.AIR_BLAST_IMPACT, l("thump", 0.8f, 1.2f), l("rush", 0.4f, 1.4f));
        cue(AirCue.AIR_BALL_WINDUP, l("gather", 0.6f, 1.0f), l("breath_in", 0.5f, 1.0f));
        cue(AirCue.AIR_BALL_RELEASE, l("whoomph", 0.9f, 0.9f), l("flap", 0.5f, 1.0f));
        cue(AirCue.AIR_BALL_IMPACT, l("thump", 0.9f, 0.9f));
        cue(AirCue.AIR_SHIELD_WINDUP, l("breath_in", 0.6f, 1.3f));
        cue(AirCue.AIR_SHIELD_LOOP, l("rush", 0.5f, 1.2f));
        cue(AirCue.AIR_SHIELD_IMPACT, l("whoomph", 0.8f, 1.3f), l("snap", 0.4f, 1.2f));
        cue(AirCue.AIR_SWIPE_WINDUP, l("breath_in", 0.6f, 1.1f));
        cue(AirCue.AIR_SWIPE_RELEASE, l("whistle", 0.9f, 1.0f), l("rush", 0.5f, 1.3f));
        cue(AirCue.AIR_PULL_WINDUP, l("gather", 0.6f, 0.9f));
        cue(AirCue.AIR_PULL_RELEASE, l("rush", 0.7f, 0.8f), l("puff", 0.5f, 0.7f));
        cue(AirCue.WIND_RUN_LOOP, l("rush", 0.4f, 1.4f));
        cue(AirCue.WIND_RUN_RELEASE, l("whoomph", 0.8f, 0.8f), l("thump", 0.6f, 1.0f));
        cue(AirCue.AIR_BOMB_WINDUP, l("breath_in", 0.8f, 0.9f), l("gather", 0.5f, 0.8f));
        cue(AirCue.AIR_BOMB_IMPACT, l("thump", 1.0f, 0.7f), l("whoomph", 1.0f, 0.6f), l("rush", 0.6f, 0.9f));
        cue(AirCue.BREATH_OF_WIND_WINDUP, l("breath_in", 1.0f, 1.0f));
        cue(AirCue.BREATH_OF_WIND_RELEASE, l("exhale", 1.0f, 1.0f), l("rush", 0.5f, 0.9f));
        cue(AirCue.DIRECTED_FUNNEL_WINDUP, l("gather", 0.6f, 1.1f));
        cue(AirCue.DIRECTED_FUNNEL_LOOP, l("hollow", 0.5f, 1.2f), l("rush", 0.4f, 1.1f));
        cue(AirCue.DIRECTED_FUNNEL_RELEASE, l("whoomph", 0.9f, 1.1f), l("puff", 0.6f, 0.9f));
        cue(AirCue.AIRCUPRESSURE_WINDUP, l("whistle", 0.3f, 1.6f));
        cue(AirCue.AIRCUPRESSURE_RELEASE, l("puff", 0.9f, 1.4f), l("snap", 0.5f, 1.5f));
        cue(AirCue.AIRCUPRESSURE_IMPACT, l("thump", 0.5f, 1.5f));
        cue(AirCue.AIR_SCOOTER_WINDUP, l("gather", 0.7f, 1.2f), l("breath_in", 0.5f, 1.2f));
        cue(AirCue.AIR_SCOOTER_LOOP, l("burr", 1.0f, 1.0f), l("rush", 0.3f, 1.1f));
        cue(AirCue.AIR_SPOUT_WINDUP, l("breath_in", 0.7f, 0.9f));
        cue(AirCue.AIR_SPOUT_LOOP, l("hollow", 0.6f, 0.9f), l("rush", 0.5f, 0.8f));
        cue(AirCue.TORNADO_WINDUP, l("gather", 0.8f, 0.7f), l("flap", 0.6f, 0.8f));
        cue(AirCue.TORNADO_LOOP, l("hollow", 0.8f, 0.7f), l("rush", 0.8f, 0.7f), l("burr", 0.4f, 0.8f));
        cue(AirCue.AIR_BLADES_WINDUP, l("breath_in", 0.5f, 1.4f));
        cue(AirCue.AIR_BLADES_RELEASE, l("whistle", 1.0f, 1.2f), l("edge", 0.6f, 1.0f));
        cue(AirCue.AIR_BLADES_IMPACT, l("wood_strike", 0.8f, 1.2f), l("edge", 0.4f, 1.4f));
        cue(AirCue.CONCUSSIVE_WAKE_PULSE, l("pulse", 0.7f, 1.0f));
        cue(AirCue.CONCUSSIVE_WAKE_RELEASE, l("whoomph", 1.0f, 0.7f), l("thump", 0.9f, 0.8f), l("exhale", 0.6f, 0.8f));
        cue(AirCue.SPIRITUAL_PROJECTION_LOOP, l("room_tone", 1.0f, 1.0f));
        cue(AirCue.SPIRITUAL_PROJECTION_RELEASE, l("snap", 0.3f, 0.6f), l("breath_in", 0.4f, 0.8f));
        cue(AirCue.YANGCHEN_SUFFOCATION_WINDUP, l("breath_in", 0.5f, 0.6f));
        cue(AirCue.YANGCHEN_SUFFOCATION_RELEASE, l("room_tone", 0.8f, 1.3f), l("exhale", 0.4f, 1.5f));
        cue(AirCue.AWAKENING, l("levelup", 1.0f, 0.7f), l("rush", 0.5f, 1.4f));
        cue(AirCue.TIER_CLEARED, l("levelup", 0.7f, 1.3f));
        cue(AirCue.TRIAL_BEGUN, l("bell", 0.5f, 1.6f));
        cue(AirCue.TRIAL_FAILED, l("wood_knock", 1.0f, 0.6f));
        cue(AirCue.GATE_SPIN, l("gather", 0.5f, 1.6f), l("wood_strike", 0.3f, 0.6f));
        cue(AirCue.GATE_STRIKE, l("wood_strike", 1.0f, 0.8f));
        cue(AirCue.DOOR_CHARGE, l("breath_in", 0.8f, 1.5f), l("hollow", 0.4f, 1.4f));
        cue(AirCue.DOOR_OPEN, l("flute", 1.0f, 0.7f), l("door_slide", 0.6f, 0.6f));   // spec 9: the flute
        cue(AirCue.DOOR_CLOSE, l("door_slide", 0.8f, 0.5f));
        cue(AirCue.BELLOWS_PUMP, l("exhale", 0.7f, 0.6f));
        cue(AirCue.REFUSED, l("wood_knock", 0.8f, 0.5f));
        cue(AirCue.SEAT_TEACH, l("bell", 0.6f, 1.4f));
        cue(AirCue.INVENTION, l("beacon", 0.8f, 1.5f), l("chime", 0.6f, 1.0f));
        cue(AirCue.CHIMES, l("chime", 1.2f, 1.2f));
        cue(AirCue.INCENSE_BEND, l("flap", 0.5f, 1.6f), l("rush", 0.3f, 1.6f));
        cue(AirCue.ANOINTING, l("chime", 1.2f, 1.0f), l("beacon", 0.6f, 0.8f));
        cue(AirCue.AIRBALL_BOUNCE, l("wood_knock", 0.6f, 1.4f));
        cue(AirCue.AIRBALL_GOAL, l("bell", 0.8f, 1.0f), l("wood_strike", 0.6f, 1.2f));
        cue(AirCue.STRAW_EXTINGUISH, l("fire_out", 0.7f, 1.0f));
        cue(AirCue.STRAW_IGNITE, l("fire_catch", 0.7f, 1.3f));
        cue(AirCue.SAND_PAINT, l("sand", 0.4f, 1.5f));
        cue(AirCue.SAND_SCATTER, l("sand", 1.0f, 0.7f), l("puff", 0.4f, 1.0f));
        cue(AirCue.ZEPHYR_HUM, l("drone", 0.5f, 0.5f));
        cue(AirCue.WIND_HALLWAY, l("hallway", 1.0f, 1.0f));
        cue(AirCue.BISON_WHISTLE, l("whistle_puff", 1.0f, 1.0f));  // spec 9: resist making it audible
    }

    private AirCueTable() {}

    public static List<Layer> layers(AirCue cue) { return TABLE.getOrDefault(cue, List.of()); }

    /** The cues of one technique, by its id path, e.g. "air_blast" -> AIR_BLAST_*. */
    public static List<AirCue> forAbility(String path) {
        String prefix = path.toUpperCase(Locale.ROOT) + "_";
        List<AirCue> out = new ArrayList<>();
        for (AirCue c : AirCue.values()) {
            String rest = c.name().startsWith(prefix) ? c.name().substring(prefix.length()) : null;
            if (rest != null && !rest.contains("_")) out.add(c);   // AIR_BLAST_ never swallows AIR_BLADES_
        }
        return out;
    }
}
```

- [ ] **Step 3: `AirSounds`**

```java
package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.air.sound.AirCueTable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Air sound events (ruling R-REGISTRIES): one per Tier-1 layer and Tier-3 hero, and the player
 * that fires a cue's layers together (ruling R-LAYERING).
 */
public final class AirSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, AvatarBending.MODID);
    private static final Map<String, RegistryObject<SoundEvent>> BY_NAME = new LinkedHashMap<>();

    static {
        for (String name : AirCueTable.LAYERS) register(name);
        for (String name : AirCueTable.HEROES) register(name);
    }

    private static void register(String name) {
        BY_NAME.put(name, SOUNDS.register(name,
                () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(AvatarBending.MODID, name))));
    }

    private AirSounds() {}

    /** Server side: every nearby player hears the cue. */
    public static void play(Level level, double x, double y, double z, AirCueTable.AirCue cue, SoundSource source) {
        for (AirCueTable.Layer layer : AirCueTable.layers(cue)) {
            RegistryObject<SoundEvent> event = BY_NAME.get(layer.event());
            if (event != null) level.playSound(null, x, y, z, event.get(), source, layer.volume(), layer.pitch());
        }
    }

    /** Client side (animateTick ambience): only this client hears it. */
    public static void playLocal(Level level, double x, double y, double z, AirCueTable.AirCue cue,
                                 SoundSource source, float volumeScale) {
        for (AirCueTable.Layer layer : AirCueTable.layers(cue)) {
            RegistryObject<SoundEvent> event = BY_NAME.get(layer.event());
            if (event != null) {
                level.playLocalSound(x, y, z, event.get(), source, layer.volume() * volumeScale, layer.pitch(), false);
            }
        }
    }
}
```

`AvatarBending` constructor, one line after the `AirPaintings` line:

```java
        com.avatarbending.registry.AirSounds.SOUNDS.register(modBus);
```

- [ ] **Step 4: `sounds.json` — the contiguous air block**

If `assets/avatarbending/sounds.json` does not exist on this branch, create it with exactly this
object; if another plan's file exists after a merge, add these entries as one block after its
last entry. Every entry is a Tier-1 retune of a vanilla event verified in the 1.20.1 asset index
(`indexes/5.json` → `minecraft/sounds.json`).

```json
{
  "air.layer.breath_in":   { "subtitle": "subtitle.avatarbending.air.breath_in",   "sounds": [ { "name": "minecraft:entity.player.breath",      "type": "event", "volume": 0.9, "pitch": 1.5 } ] },
  "air.layer.gather":      { "subtitle": "subtitle.avatarbending.air.gather",      "sounds": [ { "name": "minecraft:item.elytra.flying",        "type": "event", "volume": 0.25, "pitch": 1.8 } ] },
  "air.layer.whoomph":     { "subtitle": "subtitle.avatarbending.air.whoomph",     "sounds": [ { "name": "minecraft:entity.phantom.flap",       "type": "event", "volume": 1.0, "pitch": 0.55 } ] },
  "air.layer.puff":        { "subtitle": "subtitle.avatarbending.air.puff",        "sounds": [ { "name": "minecraft:entity.llama.spit",         "type": "event", "volume": 0.8, "pitch": 0.6 } ] },
  "air.layer.exhale":      { "subtitle": "subtitle.avatarbending.air.exhale",      "sounds": [ { "name": "minecraft:entity.horse.breathe",      "type": "event", "volume": 1.0, "pitch": 0.55 } ] },
  "air.layer.rush":        { "subtitle": "subtitle.avatarbending.air.rush",        "sounds": [ { "name": "minecraft:item.elytra.flying",        "type": "event", "volume": 0.6, "pitch": 1.0 } ] },
  "air.layer.whistle":     { "subtitle": "subtitle.avatarbending.air.whistle",     "sounds": [ { "name": "minecraft:entity.player.attack.sweep", "type": "event", "volume": 0.8, "pitch": 1.9 } ] },
  "air.layer.edge":        { "subtitle": "subtitle.avatarbending.air.edge",        "sounds": [ { "name": "minecraft:item.trident.throw",        "type": "event", "volume": 0.5, "pitch": 1.7 } ] },
  "air.layer.thump":       { "subtitle": "subtitle.avatarbending.air.thump",       "sounds": [ { "name": "minecraft:entity.player.big_fall",    "type": "event", "volume": 0.8, "pitch": 0.7 } ] },
  "air.layer.burr":        { "subtitle": "subtitle.avatarbending.air.burr",        "sounds": [ { "name": "minecraft:entity.minecart.riding",    "type": "event", "volume": 0.45, "pitch": 0.6 } ] },
  "air.layer.flap":        { "subtitle": "subtitle.avatarbending.air.flap",        "sounds": [ { "name": "minecraft:entity.ender_dragon.flap",  "type": "event", "volume": 0.5, "pitch": 1.5 } ] },
  "air.layer.hollow":      { "subtitle": "subtitle.avatarbending.air.hollow",      "sounds": [ { "name": "minecraft:block.conduit.ambient",     "type": "event", "volume": 0.6, "pitch": 0.6 } ] },
  "air.layer.room_tone":   { "subtitle": "subtitle.avatarbending.air.room_tone",   "sounds": [ { "name": "minecraft:ambient.cave",              "type": "event", "volume": 0.15, "pitch": 0.5 } ] },
  "air.layer.snap":        { "subtitle": "subtitle.avatarbending.air.snap",        "sounds": [ { "name": "minecraft:entity.bat.takeoff",        "type": "event", "volume": 0.7, "pitch": 0.8 } ] },
  "air.layer.pulse":       { "subtitle": "subtitle.avatarbending.air.pulse",       "sounds": [ { "name": "minecraft:entity.phantom.flap",       "type": "event", "volume": 0.6, "pitch": 1.2 } ] },
  "air.layer.flute":       { "subtitle": "subtitle.avatarbending.air.flute",       "sounds": [ { "name": "minecraft:block.note_block.flute",    "type": "event", "volume": 1.0, "pitch": 0.7 } ] },
  "air.layer.chime":       { "subtitle": "subtitle.avatarbending.air.chime",       "sounds": [ { "name": "minecraft:block.amethyst_block.chime", "type": "event", "volume": 1.0, "pitch": 1.2 } ] },
  "air.layer.bell":        { "subtitle": "subtitle.avatarbending.air.bell",        "sounds": [ { "name": "minecraft:block.bell.resonate",       "type": "event", "volume": 0.6, "pitch": 1.4 } ] },
  "air.layer.wood_knock":  { "subtitle": "subtitle.avatarbending.air.wood_knock",  "sounds": [ { "name": "minecraft:block.bamboo.hit",          "type": "event", "volume": 1.0, "pitch": 0.8 } ] },
  "air.layer.wood_strike": { "subtitle": "subtitle.avatarbending.air.wood_strike", "sounds": [ { "name": "minecraft:block.wood.hit",            "type": "event", "volume": 1.0, "pitch": 0.8 } ] },
  "air.layer.door_slide":  { "subtitle": "subtitle.avatarbending.air.door_slide",  "sounds": [ { "name": "minecraft:block.wooden_door.open",    "type": "event", "volume": 1.0, "pitch": 0.6 } ] },
  "air.layer.levelup":     { "subtitle": "subtitle.avatarbending.air.levelup",     "sounds": [ { "name": "minecraft:entity.player.levelup",     "type": "event", "volume": 1.0, "pitch": 1.0 } ] },
  "air.layer.beacon":      { "subtitle": "subtitle.avatarbending.air.beacon",      "sounds": [ { "name": "minecraft:block.beacon.activate",     "type": "event", "volume": 1.0, "pitch": 1.0 } ] },
  "air.layer.fire_out":    { "subtitle": "subtitle.avatarbending.air.fire_out",    "sounds": [ { "name": "minecraft:block.fire.extinguish",     "type": "event", "volume": 1.0, "pitch": 1.0 } ] },
  "air.layer.fire_catch":  { "subtitle": "subtitle.avatarbending.air.fire_catch",  "sounds": [ { "name": "minecraft:item.firecharge.use",       "type": "event", "volume": 1.0, "pitch": 1.0 } ] },
  "air.layer.sand":        { "subtitle": "subtitle.avatarbending.air.sand",        "sounds": [ { "name": "minecraft:block.sand.break",          "type": "event", "volume": 1.0, "pitch": 1.0 } ] },
  "air.layer.drone":       { "subtitle": "subtitle.avatarbending.air.drone",       "sounds": [ { "name": "minecraft:ambient.basalt_deltas.loop", "type": "event", "volume": 1.0, "pitch": 0.5 } ] },
  "air.layer.hallway":     { "subtitle": "subtitle.avatarbending.air.hallway",     "sounds": [ { "name": "minecraft:item.elytra.flying",        "type": "event", "volume": 0.25, "pitch": 0.6 } ] },
  "air.layer.whistle_puff":{ "subtitle": "subtitle.avatarbending.air.whistle_puff", "sounds": [ { "name": "minecraft:entity.llama.spit",        "type": "event", "volume": 0.15, "pitch": 1.8 } ] }
}
```

- [ ] **Step 5: Route the temple through the cues**

Replace the body of `TempleSfx` (keep the `Moment` enum exactly as it is):

```java
    /** Server side: heard by everyone nearby. No-op on the client. */
    public static void play(Level level, BlockPos pos, Moment moment) {
        if (level.isClientSide()) return;
        AirSounds.play(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                AirCueTable.AirCue.valueOf(moment.name()), SoundSource.BLOCKS);
    }

    /** Client side, from animateTick: the Zephyr Yard's hum and the wind hallways (spec 9). */
    public static void ambient(Level level, BlockPos pos, AirAmbienceBlock.Ambience kind, RandomSource random) {
        double x = pos.getX() + 0.5, y = pos.getY() + 0.5, z = pos.getZ() + 0.5;
        switch (kind) {
            case ZEPHYR_HUM -> {
                if (random.nextInt(40) == 0) AirSounds.playLocal(level, x, y, z, AirCueTable.AirCue.ZEPHYR_HUM, SoundSource.AMBIENT, 1f);
            }
            case WIND_HALLWAY -> {
                if (random.nextInt(60) == 0) AirSounds.playLocal(level, x, y, z, AirCueTable.AirCue.WIND_HALLWAY, SoundSource.AMBIENT, 1f);
            }
        }
    }
```

(imports: `com.avatarbending.core.air.sound.AirCueTable`, `com.avatarbending.registry.AirSounds`;
remove the now-unused `SoundEvent`/`SoundEvents` imports). In `WindChimesBlock.animateTick`,
replace the `playLocalSound(... AMETHYST_BLOCK_CHIME ...)` call with
`AirSounds.playLocal(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, AirCueTable.AirCue.CHIMES, SoundSource.AMBIENT, 0.25f);`.

- [ ] **Step 6: Subtitles (append to the air lang block)**

```json
"subtitle.avatarbending.air.breath_in": "Air is drawn in",
"subtitle.avatarbending.air.gather": "Air gathers",
"subtitle.avatarbending.air.whoomph": "A gust is released",
"subtitle.avatarbending.air.puff": "Air puffs",
"subtitle.avatarbending.air.exhale": "A long breath of wind",
"subtitle.avatarbending.air.rush": "Wind rushes",
"subtitle.avatarbending.air.whistle": "Air whistles past",
"subtitle.avatarbending.air.edge": "An air blade rings",
"subtitle.avatarbending.air.thump": "Air strikes",
"subtitle.avatarbending.air.burr": "Air spins",
"subtitle.avatarbending.air.flap": "Wind beats",
"subtitle.avatarbending.air.hollow": "A hollow wind roars",
"subtitle.avatarbending.air.room_tone": "Stillness",
"subtitle.avatarbending.air.snap": "Air snaps",
"subtitle.avatarbending.air.pulse": "Wind pulses",
"subtitle.avatarbending.air.flute": "A flute-like tone",
"subtitle.avatarbending.air.chime": "Wind chimes ring",
"subtitle.avatarbending.air.bell": "A temple bell",
"subtitle.avatarbending.air.wood_knock": "Wood knocks",
"subtitle.avatarbending.air.wood_strike": "Wood strikes",
"subtitle.avatarbending.air.door_slide": "A heavy door slides",
"subtitle.avatarbending.air.levelup": "Mastery grows",
"subtitle.avatarbending.air.beacon": "Something awakens",
"subtitle.avatarbending.air.fire_out": "A fire goes out",
"subtitle.avatarbending.air.fire_catch": "Straw catches fire",
"subtitle.avatarbending.air.sand": "Sand trickles",
"subtitle.avatarbending.air.drone": "Wind hums over the yard",
"subtitle.avatarbending.air.hallway": "Wind moves through the hall",
"subtitle.avatarbending.air.whistle_puff": "A faint puff of air"
```

- [ ] **Step 7: GameTest — every layer is a registered sound event (append to `AirWorldDataGameTests`)**

```java
    @GameTest(template = "empty")
    public static void everyAirSoundLayerIsRegistered(GameTestHelper h) {
        java.util.List<String> all = new java.util.ArrayList<>(com.avatarbending.core.air.sound.AirCueTable.LAYERS);
        all.addAll(com.avatarbending.core.air.sound.AirCueTable.HEROES);
        for (String name : all) {
            h.assertTrue(ForgeRegistries.SOUND_EVENTS.containsKey(new ResourceLocation(AvatarBending.MODID, name)),
                    "sound event " + name + " must be registered");
        }
        h.succeed();
    }
```

- [ ] **Step 8: Build and run everything**

`HEAVY build --console=plain` → all JUnit (incl. 6 `AirCueTableTest`) pass.
`HEAVY runGameTestServer --console=plain` → all pass; the temple GameTests now play cues.

- [ ] **Step 9: Break it**

1. Delete the `air.layer.flute` entry from `sounds.json` →
   `soundsJsonDeclaresEveryLayerAndHeroAsOneContiguousAirBlock` fails.
2. Move `"air.layer.drone"` to after a non-air key (add a dummy `"zz.test"` between two air
   entries) → the contiguity assertion fails.
3. Delete the `cue(AirCue.AIR_PULL_RELEASE, ...)` line → `everyTechniqueHasAWindupAndAPayoff`
   fails ("AIR_PULL_RELEASE has no sound").
4. Delete `REFUSED` from `AirCue` (and its `cue(...)`) → `everyTempleMomentHasACue` fails.

Restore; green; record.

- [ ] **Step 10: Commit**

```bash
git add src/main/java/com/avatarbending/core/air/sound/AirCueTable.java \
        src/main/java/com/avatarbending/registry/AirSounds.java \
        src/main/java/com/avatarbending/world/air/TempleSfx.java \
        src/main/java/com/avatarbending/block/air/WindChimesBlock.java \
        src/main/java/com/avatarbending/AvatarBending.java \
        src/main/java/com/avatarbending/gametest/air/AirWorldDataGameTests.java \
        src/test/java/com/avatarbending/core/air/sound/AirCueTableTest.java \
        src/main/resources/assets/avatarbending/sounds.json \
        src/main/resources/assets/avatarbending/lang/en_us.json
git commit -m "feat(air-sound): Tier 1/2 cue table and layered vanilla composites for every air cue

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 14: Sound pass, part 2 — the eight hero cues (generated once), and final verification

Ruling R-SOUND: at most eight ElevenLabs cues for air, each generated **once**. The eight are the
cues spec 9 singles out and a vanilla retune cannot fake — the element's signature release, the
two long exhale/loop textures the player hears most, the one metallic edge, the Zephyr hum, and
the two master-spec moments (master gate, awakening). The sanctuary flute stays Tier 1 because
vanilla's own flute **is** a flute (spec 9 asks for exactly that).

| # | Hero cue (file / event) | Replaces cue | Why vanilla fails |
|---|---|---|---|
| 1 | `air_blast_release` / `air.hero.air_blast_release` | `AIR_BLAST_RELEASE` | the element's signature release (master spec 10.1: one per element) |
| 2 | `breath_of_wind_release` | `BREATH_OF_WIND_RELEASE` | a human, mouth-made gale — horse breath pitched down reads as an animal |
| 3 | `air_scooter_loop` | `AIR_SCOOTER_LOOP` | heard more than anything else; the minecart burr fatigues (spec 9) |
| 4 | `tornado_loop` | `TORNADO_LOOP` | a rushing loop with a hollow core; the layered conduit+elytra phases |
| 5 | `air_blades_release` | `AIR_BLADES_RELEASE` | the one air sound with a metallic top end (spec 9) |
| 6 | `zephyr_yard_hum` | `ZEPHYR_HUM` | "a constant droning low-pitched hum" — basalt deltas is volcanic, not wind |
| 7 | `anointing_chimes` | `ANOINTING` | the sound cue that ends the master gate (spec 4 stage 3; master spec 10.1) |
| 8 | `gates_awakening` | `AWAKENING` | the awakening moment (master spec 10.1) |

**Files:**
- Create: `build_scripts/air/generate_air_sounds.py`
- Create (generated, committed): `src/main/resources/assets/avatarbending/sounds/air/<8 names>.ogg`
- Modify: `AirCueTable.java` (`HEROES`, eight table entries), `sounds.json` (eight hero entries,
  inside the air block), `en_us.json` (eight subtitles), `AirCueTableTest.java` (one test)

**Interfaces:**
- Consumes: `C:\Users\alonl\eleven_key.txt` (never printed, never committed), ffmpeg on PATH
- Produces: `AirCueTable.HEROES` (8 ids `air.hero.<name>`); the eight OGG files

- [ ] **Step 1: The generate-once script**

`build_scripts/air/generate_air_sounds.py`:

```python
"""Generate Air's eight Tier-3 hero cues through the ElevenLabs SFX API -- ONCE each.

Ruling R-SOUND: at most eight paid cues for air, each generated once. This script REFUSES to
overwrite an OGG that already exists: a re-take costs credits and needs the user's explicit
approval, after which the file is deleted by hand and only that one name is re-run.

Brief (spec 9): "most airbending sound effects were made by processing recordings of the sound
designers simulating gusts of wind with their own mouths" -- organic, breathy, human-origin air,
not a synthetic whoosh.

Pattern: the Hogwarts mod's build_scripts/generate_dementor_sounds.py (key file, urllib POST to
the sound-generation endpoint, MP3 to a temp dir, ffmpeg to mono OGG Vorbis).

    python build_scripts/air/generate_air_sounds.py                 # every missing cue
    python build_scripts/air/generate_air_sounds.py tornado_loop    # one cue, only if missing
"""
import json
import os
import subprocess
import sys
import urllib.request

KEY_FILE = r"C:\Users\alonl\eleven_key.txt"
API = "https://api.elevenlabs.io/v1/sound-generation"
ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT_DIR = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending", "sounds", "air")
TMP_DIR = os.path.join(os.environ.get("TEMP", "."), "air_sfx")

BRIEF = ("Made by a sound designer gusting and blowing air with their own mouth close to a microphone, "
         "then processed: organic, breathy, human-origin wind, not a synthetic whoosh. ")

# name -> (prompt, seconds, prompt_influence)
SOUNDS = {
    "air_blast_release": (BRIEF + "One short pressurised whoomph of compressed air fired from a fist: a sharp "
                          "leading transient, a clean burst of released pressure, a quick breathy tail. "
                          "No voice, no words, no music, no impact thud.", 1.2, 0.6),
    "breath_of_wind_release": (BRIEF + "A long powerful rushing exhale that swells into a gale: breath forced "
                               "out through pursed lips, widening into a roaring stream of wind, then tapering "
                               "off. No words, no music.", 4.0, 0.55),
    "air_scooter_loop": (BRIEF + "A continuous low rotating burr of spinning air, a soft whirring ball of wind "
                         "with a slow gentle wobble in pitch, smooth and even so it can loop for minutes "
                         "without fatigue. No sharp transients, no music.", 5.0, 0.5),
    "tornado_loop": (BRIEF + "A layered rushing whirlwind loop with a hollow resonant core, like air roaring "
                     "round the inside of a huge pipe, steady and loopable. No thunder, no music, no voice.",
                     6.0, 0.55),
    "air_blades_release": (BRIEF + "A keen, thin, edge-on whistle of a blade of air slicing past, with a faint "
                           "metallic ring on the very top end, cut off sharply as the stroke stops. "
                           "No voice, no music.", 1.5, 0.6),
    "zephyr_yard_hum": (BRIEF + "A constant, droning, low-pitched hum of mountain wind blowing across wooden "
                        "vanes and posts in a high courtyard: deep, calm, meditative, perfectly steady for "
                        "looping. No melody, no birds, no voice.", 8.0, 0.5),
    "anointing_chimes": (BRIEF + "Scented smoke carried on a slow breath of air sets a cluster of wooden and "
                         "metal wind chimes ringing: a soft gust rises, the chimes swell into a bright reverent "
                         "shimmer, then settle into silence. No melody, no voice.", 5.0, 0.5),
    "gates_awakening": (BRIEF + "A gentle indrawn breath gathering into a soft rising swirl of wind that blooms "
                        "outward and resolves into calm -- the moment the air first answers someone. Hopeful and "
                        "light, not triumphant. No music, no voice.", 3.5, 0.5),
}
assert len(SOUNDS) <= 8, "R-SOUND: at most eight hero cues for air"


def read_key():
    with open(KEY_FILE, encoding="utf-8") as fh:
        return fh.read().strip()


def generate(key, name, prompt, seconds, influence):
    req = urllib.request.Request(
        API,
        data=json.dumps({"text": prompt, "duration_seconds": seconds, "prompt_influence": influence}).encode("utf-8"),
        headers={"xi-api-key": key, "Content-Type": "application/json"},
        method="POST",
    )
    with urllib.request.urlopen(req, timeout=180) as resp:
        data = resp.read()
    mp3 = os.path.join(TMP_DIR, name + ".mp3")
    with open(mp3, "wb") as fh:
        fh.write(data)
    return mp3


def to_ogg(mp3, ogg):
    subprocess.run(["ffmpeg", "-y", "-i", mp3, "-ac", "1", "-c:a", "libvorbis", "-q:a", "5", ogg],
                   check=True, capture_output=True)


def main():
    only = sys.argv[1:]
    unknown = [n for n in only if n not in SOUNDS]
    if unknown:
        sys.exit("unknown cue(s): %s" % unknown)
    todo = [n for n in SOUNDS if (not only or n in only)]
    os.makedirs(OUT_DIR, exist_ok=True)
    missing = []
    for name in todo:
        ogg = os.path.join(OUT_DIR, name + ".ogg")
        if os.path.exists(ogg):
            print("exists, refusing to regenerate (generate-once rule):", os.path.relpath(ogg, ROOT))
        else:
            missing.append(name)
    if not missing:
        print("nothing to generate")
        return
    key = read_key()                    # read only when a call is actually needed; never printed
    os.makedirs(TMP_DIR, exist_ok=True)
    for name in missing:
        prompt, seconds, influence = SOUNDS[name]
        print("generating", name, "...")
        mp3 = generate(key, name, prompt, seconds, influence)
        ogg = os.path.join(OUT_DIR, name + ".ogg")
        to_ogg(mp3, ogg)
        print("  wrote %s (%d bytes)" % (os.path.relpath(ogg, ROOT), os.path.getsize(ogg)))


if __name__ == "__main__":
    main()
```

- [ ] **Step 2: Generate — exactly once**

```bash
python build_scripts/air/generate_air_sounds.py
python build_scripts/air/generate_air_sounds.py      # second run: must refuse all eight
```

Expected: eight `wrote src/main/resources/assets/avatarbending/sounds/air/<name>.ogg` lines, then
eight `exists, refusing to regenerate` lines and `nothing to generate`. Record the byte sizes in
the task report. **Do not** re-run to "improve" a cue: a re-take needs the user's approval
(CONTROLLER_RULES "Sound"). Check each file is mono OGG: `ffprobe -v error -show_entries
stream=channels,codec_name -of csv=p=0 <file>` → `vorbis,1`.

- [ ] **Step 3: Wire the heroes**

In `AirCueTable`, replace `HEROES` and the eight table lines:

```java
    public static final List<String> HEROES = List.of(
            "air.hero.air_blast_release", "air.hero.breath_of_wind_release", "air.hero.air_scooter_loop",
            "air.hero.tornado_loop", "air.hero.air_blades_release", "air.hero.zephyr_yard_hum",
            "air.hero.anointing_chimes", "air.hero.gates_awakening");

    private static Layer hero(String name, float volume) { return new Layer("air.hero." + name, volume, 1.0f); }
```

```java
        cue(AirCue.AIR_BLAST_RELEASE, hero("air_blast_release", 1.0f));
        cue(AirCue.BREATH_OF_WIND_RELEASE, hero("breath_of_wind_release", 1.0f));
        cue(AirCue.AIR_SCOOTER_LOOP, hero("air_scooter_loop", 0.8f));
        cue(AirCue.TORNADO_LOOP, hero("tornado_loop", 1.0f));
        cue(AirCue.AIR_BLADES_RELEASE, hero("air_blades_release", 1.0f));
        cue(AirCue.ZEPHYR_HUM, hero("zephyr_yard_hum", 0.6f));
        cue(AirCue.ANOINTING, hero("anointing_chimes", 1.2f));
        cue(AirCue.AWAKENING, hero("gates_awakening", 1.0f));
```

(`hero(...)` is declared next to `l(...)`, before the static block.) Add to `sounds.json`,
**inside** the air block (after `air.layer.whistle_puff`):

```json
  "air.hero.air_blast_release":      { "subtitle": "subtitle.avatarbending.air.hero.air_blast_release",      "sounds": [ { "name": "avatarbending:air/air_blast_release" } ] },
  "air.hero.breath_of_wind_release": { "subtitle": "subtitle.avatarbending.air.hero.breath_of_wind_release", "sounds": [ { "name": "avatarbending:air/breath_of_wind_release" } ] },
  "air.hero.air_scooter_loop":       { "subtitle": "subtitle.avatarbending.air.hero.air_scooter_loop",       "sounds": [ { "name": "avatarbending:air/air_scooter_loop" } ] },
  "air.hero.tornado_loop":           { "subtitle": "subtitle.avatarbending.air.hero.tornado_loop",           "sounds": [ { "name": "avatarbending:air/tornado_loop" } ] },
  "air.hero.air_blades_release":     { "subtitle": "subtitle.avatarbending.air.hero.air_blades_release",     "sounds": [ { "name": "avatarbending:air/air_blades_release" } ] },
  "air.hero.zephyr_yard_hum":        { "subtitle": "subtitle.avatarbending.air.hero.zephyr_yard_hum",        "sounds": [ { "name": "avatarbending:air/zephyr_yard_hum", "stream": true } ] },
  "air.hero.anointing_chimes":       { "subtitle": "subtitle.avatarbending.air.hero.anointing_chimes",       "sounds": [ { "name": "avatarbending:air/anointing_chimes" } ] },
  "air.hero.gates_awakening":        { "subtitle": "subtitle.avatarbending.air.hero.gates_awakening",        "sounds": [ { "name": "avatarbending:air/gates_awakening" } ] }
```

Lang:
```json
"subtitle.avatarbending.air.hero.air_blast_release": "A gust is fired",
"subtitle.avatarbending.air.hero.breath_of_wind_release": "A gale of breath",
"subtitle.avatarbending.air.hero.air_scooter_loop": "An air scooter whirs",
"subtitle.avatarbending.air.hero.tornado_loop": "A tornado roars",
"subtitle.avatarbending.air.hero.air_blades_release": "An air blade slices",
"subtitle.avatarbending.air.hero.zephyr_yard_hum": "The wind hums",
"subtitle.avatarbending.air.hero.anointing_chimes": "The chimes ring for a master",
"subtitle.avatarbending.air.hero.gates_awakening": "The wind answers"
```

- [ ] **Step 4: Test — every hero has its file (append to `AirCueTableTest`)**

```java
    @Test
    void everyHeroCueHasItsGeneratedFile() {
        for (String hero : AirCueTable.HEROES) {
            String name = hero.substring("air.hero.".length());
            Path ogg = Path.of("src/main/resources/assets/avatarbending/sounds/air/" + name + ".ogg");
            assertTrue(Files.isRegularFile(ogg), hero + " is wired but " + ogg + " was never generated");
        }
        assertEquals(8, AirCueTable.HEROES.size(), "the eight named hero cues");
    }
```

- [ ] **Step 5: Build, run, break it**

`HEAVY build --console=plain` (7 `AirCueTableTest` tests); `HEAVY runGameTestServer --console=plain`.
Break it: rename `tornado_loop.ogg` to `tornado_loop.bak` → `everyHeroCueHasItsGeneratedFile` fails;
add a ninth name to `HEROES` → `theHeroBudgetIsEight` fails. Restore both (rename back — never
regenerate).

- [ ] **Step 6: Final verification of the whole plan**

1. `git -C C:/Users/alonl/avatar_wt/phase-4-air log --oneline 5727180..master` — if master moved,
   `git merge master`, resolve, re-run steps 2-3 below. Ledger it.
2. `HEAVY build --console=plain` → BUILD SUCCESSFUL; every JUnit test passes, including
   `ClientBoundaryTest` (nothing under `core/air/temple` or `core/air/sound` touches Minecraft).
3. `HEAVY runGameTestServer --console=plain` → every GameTest passes: Air course (7), practice (6),
   gates (5), airball (3), doors (6), master seat (4), anointing (6), hooks (3), world data (8),
   plus all pre-existing suites.
4. Regenerate both temples and confirm the templates are byte-identical (determinism):
   `python build_scripts/air/generate_summit_temple.py && python build_scripts/air/generate_hanging_temple.py && git status --short src/main/resources/data`
   → no modified `.nbt` files.
5. Whole-settlement flythrough of the summit:
   `python build_scripts/render_flythrough.py --nbt summit_preview.nbt --seconds 16`
   → `build/video/summit_preview.mp4`; sample three frames with the Read tool. Together with
   `build/video/hanging_from_below.mp4` (Task 12) these two videos and the Task 11-12 stills are
   what the final reviewer looks at.

- [ ] **Step 7: Commit**

```bash
git add build_scripts/air/generate_air_sounds.py \
        src/main/resources/assets/avatarbending/sounds/air/air_blast_release.ogg \
        src/main/resources/assets/avatarbending/sounds/air/breath_of_wind_release.ogg \
        src/main/resources/assets/avatarbending/sounds/air/air_scooter_loop.ogg \
        src/main/resources/assets/avatarbending/sounds/air/tornado_loop.ogg \
        src/main/resources/assets/avatarbending/sounds/air/air_blades_release.ogg \
        src/main/resources/assets/avatarbending/sounds/air/zephyr_yard_hum.ogg \
        src/main/resources/assets/avatarbending/sounds/air/anointing_chimes.ogg \
        src/main/resources/assets/avatarbending/sounds/air/gates_awakening.ogg \
        src/main/java/com/avatarbending/core/air/sound/AirCueTable.java \
        src/test/java/com/avatarbending/core/air/sound/AirCueTableTest.java \
        src/main/resources/assets/avatarbending/sounds.json \
        src/main/resources/assets/avatarbending/lang/en_us.json
git commit -m "feat(air-sound): the eight Tier-3 hero cues, generated once; final air-world verification

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---
## Self-Review

**1. Spec coverage (air spec sections 4, 5, 7, 8, 9, 10).**

| Spec item | Where |
|---|---|
| §4 stage 1 — the airbending gates, contact ends the attempt, awakening trial | Task 2 (`GateSweep`, `TrialAttempt.contact`), Task 5 |
| §4 obstacle course, bamboo pole field, Bagua Circle, straw-bundle exercise, airball as a tier | Tasks 3, 4, 6; built in Task 11 |
| §4 stage 2 — 36 tiers (R-TIERS 9 x 4), brackets, invention path via the air scooter | Tasks 2, 3, 8 |
| §4 stage 3 — anointing: banners, incense, robe removed, bent smoke rings chimes; tattoos + MASTER | Task 9 (tattoo render is 4A's R-TATTOO) |
| §5 Summit: maze path, gardens, glider platform, airball arena, bison pen (empty), crematorium, cloisters, leaf courtyard + 5 bison statues, training grounds, wind hallways, Avatar's quarters (whorl carpet, orange columns, pool, sand surface + vials), Floating Garden with sky-blue torii, sanctuary, blue spires | Task 11 |
| §5 Hanging: own shelf, inverted buildings, down spires, invisible from above, cliff steps, air ducts, Mushroom Bridge, Hall of Statues, Meditation Circle, Zephyr Yard + hum, Great Library (adept loot), Pai Sho table, echo chamber, airball court, bison paintings, green plain spires | Task 12 |
| §5 sanctuary helix, master-only door, group meditation; airbending-only doors with two tiers and one canon alternative each (R-DOORS) | Tasks 7, 11, 12 |
| §5 rendering note — cutaways of every sealed room, the hanging temple from below | Tasks 11-12 (stills + `hanging_from_below.mp4`) |
| §7 items — airball, Air Nomad banner, incense and wind chimes, sand painting, temple crops (4A's moon peach) | Tasks 6, 9, 11; scrolls Task 10 |
| §8 airball rules; barred players: master refuses, sanctuary doors shut, ladder pauses; meditation restores | Tasks 3, 4, 6, 7, 8, 9 |
| §9 sound palette, ambience, bison whistle near-silence, flute door; ~8 hero cues | Tasks 13-14 |
| §10 open items — tiers shape (R-TIERS), doors in multiplayer (R-DOORS), hanging worldgen (R-HANGING) | Rulings; Tasks 7, 11, 12 |

**Deliberately left out (with reason):** flying bison mount, Bonding Day, bison polo, the flying-
bison obstacle course and the bison-keyed whistle (R-BISON, Phase 5); Yangchen's Festival and the
seasonal calendar (spec: "if seasonal content is ever added"; R-SEASON is 4A's); the mechanist's
glider loot (it belongs to the Northern-temple *occupied* variant, not built here); the Pai Sho
tile-set item and egg custard tart (no mechanic; items would be decoration only); era-of-Raava
ruins (R-SURF); vegetarianism, fruit pies, clothing, whistle, glider and the tattoo renderer (4A);
all sixteen techniques (4B). Koi are water in the pond, not fish entities (decoration only).

**2. Placeholder scan.** No "TBD"/"TODO"/"similar to". Every labelled deviation is listed:
solo airball (Task 6), unbreakable temple doors (Task 7), manual pipe push (R-MANUALDOOR),
candle vials (R-VIALS), numbers in `TrialParams` (Task 2), structure scales (Tasks 11-12), the
~32-block drop (Task 12).

**3. Type consistency.** `TrialKind` ordinal = tier row everywhere (`TierLadder.index`,
`TrialParams` rows). `CourseKind.trial()` maps the five course kinds. `AirTrialTracker.onPoint`
is used by both airball (`AirballGoalBlock.scored`) and straw (`StrawBurnerBlock.onAirGust`).
`AnointingRules.check` has nine parameters in Task 2 and in `PresidingMasterBlock.use`.
`TempleSfx.Moment` names = `AirCueTable.AirCue` names (tested). Block ids and properties written
by the Python generators match the Java `EnumProperty`/`BooleanProperty` names and serialized
values (`kind`/`role`, `hazard`, `marker`/`index`, `ambience`, `zephyr`, `lit`, `burning`,
`facing`, `open`, `master_only`); the manifest GameTest proves every id is registered.
`AirballGoalBlock.homeOf` (goal + facing x 10 + 2 up) is mirrored in both court generators.

---

## API verification

Checked with `javap` against
`forge-1.20.1-47.4.23_mapped_official_1.20.1.jar`, with `javap -p -c -constants` for codec
field strings, and against the 1.20.1 asset index (`~/.gradle/caches/forge_gradle/assets/indexes/5.json`
→ `minecraft/sounds.json`) for vanilla sound-event names. Nothing below is from memory.

| API / name used | Verified form |
|---|---|
| Template directory | `StructureTemplateManager` string constant `"structures"` (→ R-STRUCTDIR; 1E's `structure/` is wrong for 1.20.1) |
| `JigsawBlockEntity` NBT | keys `name`, `target`, `pool`, `final_state`, `joint` |
| Jigsaw `orientation` | `BlockStateProperties.ORIENTATION : EnumProperty<FrontAndTop>`; values incl. `east_up`, `west_up`, `north_up`, `south_up` |
| `JigsawStructure` codec | `start_pool`, `size` (`intRange(0,7)`), `start_height`, `start_jigsaw_name`, `project_start_to_heightmap`, `max_distance_from_center` (≤128), `use_expansion_hack` |
| `Structure$StructureSettings` | `biomes`, `spawn_overrides`, `step`, `terrain_adaptation` (`none`, `beard_thin`, `beard_box`, `bury`) |
| `StructureSet` / `RandomSpreadStructurePlacement` | `structures`, `placement`; `spacing`, `separation`, `spread_type`; base `salt` |
| `StructureTemplatePool` / pool elements | `fallback`, `elements`, `weight`, `element`; `element_type`, `projection`; `SinglePoolElement.location/processors`; `ListPoolElement.elements`; type ids `single_pool_element`, `list_pool_element` |
| No structure biome modifier | confirmed (CONTROLLER_RULES known fact) — biome tags under `tags/worldgen/biome/has_structure/` |
| `Painting` / `HangingEntity` NBT | `variant` (string), `facing` (byte); `TileX`, `TileY`, `TileZ` |
| `PaintingVariant(int, int)`; `ForgeRegistries.PAINTING_VARIANTS` | present |
| `ForgeRegistries.BLOCK_ENTITY_TYPES`, `ENTITY_TYPES`, `SOUND_EVENTS`, `BLOCKS`, `ITEMS` | present |
| `BlockBehaviour.use(BlockState, Level, BlockPos, Player, InteractionHand, BlockHitResult) : InteractionResult` | present |
| `entityInside(BlockState, Level, BlockPos, Entity)`; `Block.stepOn(Level, BlockPos, BlockState, Entity)`; `animateTick(BlockState, Level, BlockPos, RandomSource)`; `tick(BlockState, ServerLevel, BlockPos, RandomSource)` | present |
| `getShape`/`getCollisionShape(BlockState, BlockGetter, BlockPos, CollisionContext)`; `getRenderShape` | present; `RenderShape.MODEL/INVISIBLE` |
| `BlockStateBase.use(Level, Player, InteractionHand, BlockHitResult)`, `.entityInside(Level, BlockPos, Entity)` | present (GameTests drive these) |
| `BlockBehaviour$Properties` | `of()`, `mapColor(MapColor)`, `strength(float[,float])`, `sound`, `noCollission`, `noOcclusion`, `noLootTable`, `lightLevel(ToIntFunction)` |
| `EnumProperty.create(String, Class)`, `IntegerProperty.create(String,int,int)`, `BlockStateProperties.LIT/OPEN/HORIZONTAL_FACING` | present |
| `StateHolder.cycle(Property)`; `InteractionResult.sidedSuccess(boolean)` | present |
| `Shapes.block()`, `Shapes.empty()`, `Block.box(...)` | present |
| `EntityBlock.newBlockEntity`, `getTicker`; `BaseEntityBlock.createTickerHelper`; `BlockEntityTicker.tick(Level, BlockPos, BlockState, T)` | present |
| `BlockEntity.saveAdditional(CompoundTag)`, `load(CompoundTag)`, `getUpdateTag()`, `getUpdatePacket()`, `setChanged()`; `ClientboundBlockEntityDataPacket.create(BlockEntity)` | present |
| `IForgeBlockEntity.getRenderBoundingBox()` | present (default method, overridden) |
| `BlockEntityType.Builder.of(BlockEntitySupplier, Block...)`, `.build(Type)` | present |
| `Entity(EntityType, Level)`; `defineSynchedData`, `readAdditionalSaveData`, `addAdditionalSaveData` (abstract); `getAddEntityPacket()` concrete | present |
| `Entity.move(MoverType, Vec3)`, `horizontalCollision`, `verticalCollision`, `onGround()`, `hurt(DamageSource,float)`, `isPickable`, `isAttackable`, `isInvulnerableTo`, `hasImpulse`, `hurtMarked`, `getBbWidth/Height`, `distanceToSqr(double,double,double)`, `distanceToSqr(Vec3)`, `moveTo(double,double,double,float,float)` | present |
| `EntityType.Builder.of(EntityFactory, MobCategory)`, `sized`, `clientTrackingRange`, `updateInterval`, `build(String)`; `EntityType.create(Level)` | present |
| `ItemSupplier.getItem()`; `ThrownItemRenderer(Context, float, boolean)` | present |
| `EntityRenderersEvent$RegisterRenderers.registerBlockEntityRenderer/registerEntityRenderer` | present |
| `BlockEntityRenderer.render(T, float, PoseStack, MultiBufferSource, int, int)`, `shouldRenderOffScreen` | present |
| `VertexConsumer.vertex(Matrix4f,float,float,float)`, `color(int,int,int,int)`, `uv(float,float)`, `overlayCoords(int)`, `uv2(int)`, `normal(Matrix3f,float,float,float)`, `endVertex()` | present |
| `PoseStack.pushPose/popPose/translate/mulPose/last`; `Pose.pose()/normal()`; `Axis.YP.rotation(float)`; `RenderType.entityCutoutNoCull(ResourceLocation)` | present |
| `LivingEntity.knockback(double,double,double)`; `getItemBySlot/setItemSlot(EquipmentSlot,…)`; `EquipmentSlot.CHEST` | present |
| `Player.displayClientMessage(Component, boolean)`; `ServerPlayer.serverLevel()`; `ServerPlayer(MinecraftServer, ServerLevel, GameProfile)` | present |
| `Level.playSound(Player, BlockPos|double×3, SoundEvent, SoundSource, float, float)`, `playLocalSound(double×3, SoundEvent, SoundSource, float, float, boolean)`, `addParticle`, `getGameTime`, `dimension()`, `getBlockEntity`, `sendBlockUpdated`, `registryAccess()` | present |
| `LevelAccessor.scheduleTick(BlockPos, Block, int)`; `EntityGetter.getEntitiesOfClass(Class, AABB)`; `ServerLevel.sendParticles(...)`, `getEntity(UUID)`, `getDataStorage()`, `getStructureManager()` | present |
| `DimensionDataStorage.computeIfAbsent(Function<CompoundTag,T>, Supplier<T>, String)`; `SavedData.save(CompoundTag)`, `setDirty()`; **no** `SavedData.Factory` | present / confirmed absent |
| `NbtUtils.createUUID/loadUUID`; `Tag.TAG_INT_ARRAY`; `CompoundTag.putUUID/getUUID/hasUUID/putByteArray/getByteArray/putLongArray/getLongArray/getList(String,int)` | present |
| `MinecraftServer.overworld()`, `getPlayerList().getPlayer(UUID)`, `getLootData()`; `LootDataManager.getKeys(LootDataType)`; `LootDataType.TABLE` | present |
| `StructureTemplateManager.get(ResourceLocation) : Optional`; `StructureTemplate.getSize()` | present |
| `Registries.STRUCTURE/STRUCTURE_SET/TEMPLATE_POOL`; `RegistryAccess.registryOrThrow`; `Registry.containsKey(ResourceLocation)` | present |
| `GameTestHelper`: `setBlock`, `getBlockState`, `absolutePos`, `absoluteVec`, `spawn`, `getLevel`, `assertTrue/assertFalse`, `succeed`, `succeedWhen`, `runAtTickTime`, `onEachTick`; `@GameTest(template, timeoutTicks)` | present |
| `BlockHitResult(Vec3, Direction, BlockPos, boolean)`; `Vec3.atCenterOf`, `dot`, `length`, `lengthSqr`, `normalize`, `scale`, `add`, `subtract`, `ZERO`, `horizontalDistanceSqr` | present |
| `DyeColor.byId(int)`, `getTextureDiffuseColors()`, `getId()` | present |
| `ParticleTypes.CLOUD/FLAME/SMOKE/POOF/WHITE_ASH/CAMPFIRE_COSY_SMOKE/END_ROD`; `MapColor.*`, `SoundType.*` used | present |
| `SoundEvents` used in Task 3 fallbacks | `PLAYER_LEVELUP`, `ELYTRA_FLYING`, `BAMBOO_HIT`, `WOOD_HIT`, `PLAYER_BREATH`, `WOODEN_DOOR_OPEN`, `HORSE_BREATHE`, `BELL_RESONATE`, `BEACON_ACTIVATE`, `AMETHYST_BLOCK_CHIME`, `PHANTOM_FLAP`, `FIRE_EXTINGUISH`, `FIRECHARGE_USE`, `SAND_BREAK` are `SoundEvent`; `NOTE_BLOCK_CHIME`, `NOTE_BLOCK_FLUTE`, `AMBIENT_BASALT_DELTAS_LOOP` are `Holder$Reference` (hence `.value()`) |
| `sounds.json` event references multiply volume/pitch | `SoundManager$Preparations$1` builds `MultipliedFloats` (R-LAYERING) |
| Vanilla sound-event names in `sounds.json` | all 25 distinct names present in the 1.20.1 asset index |
| `SoundEvent.createVariableRangeEvent(ResourceLocation)` | present (used as in 1E) |

**Unverifiable here, settled by the plan's own checks:** the exact in-world position of a
jigsaw child on sloped terrain (`beard_thin`), and whether a generated ElevenLabs clip suits its
cue — the first is judged from the stills/flythrough and any `runClient` log inspection the
controller chooses to do; the second is fixed by the generate-once rule (a re-take needs the
user).
