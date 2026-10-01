# Phase 3C — Earth Kingdom World: walled town, Omashu, Earth Rumble arena, earthbent gates, scrolls and loot

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** The Earth Kingdom exists in the world. A non-bender walks into a walled town, stands barefoot and still on the academy's awakening stone and becomes an earthbender; finds Novice scrolls in the town; opens the town's earthbent main gate with bending (non-benders use the postern); travels to the rare Omashu mountain city — gorge, bridge, three 9-tall earthbent gates, a delivery chute ridden down by gravity and up by bending, a palace of earthbent doors — and to the rare underground Earth Rumble arena under a Gaoling marketplace, both with Adept scrolls. All 14 earth scrolls exist as items; Master scrolls are never looted.

**Architecture:** Three new blocks in `block/earth` registered by a new `registry/EarthBlocks` (block items and the 14 scrolls in a new `registry/EarthItems`), each gameplay block driven through Plan 3A's `EarthPulseReceiver` seam. Awakening and chute parking are Forge-bus tick handlers in `world/earth`, with the awakening rule itself as pure logic in `core/earth` (JUnit). Structures are Python build scripts under `build_scripts/earth/` that write vanilla structure-template `.nbt` files directly (earth's own `earth_nbt.py`, P-17), placed by vanilla's data-driven jigsaw system (`worldgen/{structure,structure_set,template_pool}` JSON + custom biome tags — there is no `forge:add_structures` biome modifier). Every structure is verified by headless textured renders (Plan 1E's `render_textured.py`, copied identically) that the implementer must look at, plus GameTests proving each template, worldgen entry, biome tag and loot table loads.

**Tech Stack:** Minecraft 1.20.1, Forge 47.4.23, Java 17, ForgeGradle 6, JUnit 5, Python 3.10 + Pillow 10.4 + Playwright (system Chrome, headless), ffmpeg 6.0.

**Spec:**
- `docs/superpowers/specs/2026-09-17-earth-kingdom-design.md` — section 4 (Structures) is this plan's content; section 3 supplies the 14 scroll families and "Master — taught by the master NPC only"; section 1 (bare feet, neutral jing) grounds the awakening rule.
- `docs/superpowers/specs/2026-09-17-avatar-bending-arts-design.md` — sections 8 (progression: Earth awakening = academy courtyard), 9 (Earth biomes: plains, mountains, stone), 11 (structure verification rules).
- `.superpowers/sdd/phase-3/interfaces.md` ("3C produces") and `progress.md` Phase rulings P-1..P-20 (P-5, P-17, P-19, P-20 are this plan's).

## Global Constraints

- Worktree root: `C:\Users\alonl\avatar_wt\phase-3-earth` (branch `phase-3-earth`). Every path below is relative to it; every command runs from it (Git Bash).
- Minecraft **1.20.1**, Forge **47.4.23**, Java **17**, mod_id `avatarbending`. Never change versions or `build.gradle`.
- Every Gradle command: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew <args> --console=plain`. Never run `./gradlew` directly; waiting for the lock is normal.
- Unit tests: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --console=plain`. GameTests: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`.
- Execution order is 3A → **3C** → 3D → 3B. This plan consumes 3A's `EarthPulseReceiver`, `EarthPulseKind`, `EarthPulses`, `EarthBlockTags`, `EarthMatter` by their interfaces.md names; they exist before Task 2 starts.
- Earth family ids are FIXED (interfaces.md): novice `earth_fists, rock_column, earth_wall, earth_gauntlet, earthquake_stomp`; adept `slab_shackles, mire, earth_wave, rock_gloves, dust_cloud, sand_spout`; master `seismic_sense, metalbending, earth_armor`; all `avatarbending:`-namespaced.
- Master scrolls are registered but never appear in any loot table (P-5).
- Templates live in `src/main/resources/data/avatarbending/structures/earth/` (plural `structures` = 1.20.1; 1E ruling R2); template id `avatarbending:earth/<name>`.
- Earth's NBT helper is `build_scripts/earth/earth_nbt.py`; never import or edit `build_scripts/nbt_writer.py` (Plan 1E's, P-17).
- The rendering skill, `.claude/launch.json`, `build_scripts/render_flythrough.py` and `build_scripts/render_textured.py` are byte-identical copies of Plan 1E commit `54d9939`; never edit them here.
- No structure is committed unseen: every structure task ends with textured renders (sealed builds cut away or sectioned) saved to `.superpowers/sdd/phase-3/renders/`, and the implementer **Reads every image and writes down what it shows** before committing.
- Shared files get append-only hooks: `AvatarBending.java` (two lines, Task 2), `en_us.json` (keys appended), `.gitignore` (the same four lines 1E appended). 3A's tag files are NOT touched (see Task 2 Step 5). Report every touch.
- No GUI. No new sounds (vanilla `SoundEvents` only; 3D owns `EarthSounds`). No ElevenLabs.
- Commits: specific paths only, never `build/`, `.gradle/`, `run/`, `run-data/`, `.superpowers/`; trailer names the model that wrote the commit (CONTROLLER_RULES, 2026-10-02): `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>` for routine tasks, `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>` for a task escalated to opus; if identity is missing use `git -c user.email=david.bolotnikoff@gmail.com -c user.name=alonl commit ...`.
- Every test guarding key behaviour must be shown to fail: break the code as the step says, run, see red, restore, run, see green, and record it in the task report.

---

## File Structure

| File | Responsibility |
|---|---|
| `.claude/skills/rendering-minecraft-structures/**`, `.claude/launch.json` | identical copies of Plan 1E `54d9939` (flat renderer, textured deepslate viewer, census) |
| `build_scripts/render_textured.py`, `build_scripts/render_flythrough.py` | identical copies of Plan 1E `54d9939` (headless textured render; MP4 page driver) |
| `build_scripts/earth/earth_nbt.py` | earth's NBT writer, geometry helpers, jigsaw/emblem/door/bed helpers, wall/pane connection resolver, placement audits, gate flood-cap audit, review sections |
| `build_scripts/earth/ek_parts.py` | Earth Kingdom rank table (spec 4 verbatim) + gable roof, house, street, lantern post |
| `build_scripts/earth/generate_earth_world_block_textures.py` | Pillow: gate, chute pad top, awakening stone top/side |
| `build_scripts/earth/generate_earth_scroll_textures.py` | Pillow: 14 scroll textures, tier-coloured bands |
| `build_scripts/earth/generate_earth_block_swatch.py` | review-only swatch template of the three blocks |
| `build_scripts/earth/generate_walled_town.py` | `earth/walled_town.nbt` + `earth/town_farm.nbt` + review sections |
| `build_scripts/earth/generate_omashu.py` | `earth/omashu.nbt` + review sections |
| `build_scripts/earth/render_omashu_flythrough.py` | Omashu camera path fed to `render_flythrough._run` |
| `build_scripts/earth/generate_earth_rumble.py` | `earth/earth_rumble.nbt` + review sections |
| `src/main/java/com/avatarbending/registry/EarthBlocks.java` | `DeferredRegister<Block>`: `EARTHBENT_GATE`, `CHUTE_LIFT_PAD`, `EARTH_AWAKENING_STONE` |
| `src/main/java/com/avatarbending/registry/EarthItems.java` | `DeferredRegister<Item>`: the three block items + `SCROLLS` (14) |
| `src/main/java/com/avatarbending/block/earth/EarthbenderCheck.java` | package-private "is this player an earthbender" |
| `src/main/java/com/avatarbending/block/earth/EarthbentGateBlock.java` | P-19 gate: pulse flood-fill open, timed obstructed-aware close |
| `src/main/java/com/avatarbending/block/earth/ChuteLiftPadBlock.java` | P-19 chute loading point: pulse launches the cart above it uphill |
| `src/main/java/com/avatarbending/block/earth/EarthAwakeningStoneBlock.java` | P-20 marker block in the academy courtyard |
| `src/main/java/com/avatarbending/world/earth/ChuteLiftTracker.java` | parks a launched cart at the next loading point |
| `src/main/java/com/avatarbending/world/earth/EarthAwakening.java` | player-tick awakening trial |
| `src/main/java/com/avatarbending/core/earth/AwakeningVigil.java` | pure: barefoot + still + on stone for 200 ticks |
| `src/main/java/com/avatarbending/core/earth/EarthScrollFamilies.java` | pure: the 14 family ids by tier |
| `src/main/java/com/avatarbending/gametest/earth/EarthWorldTestSupport.java` | floor + channel-less networked test players |
| `src/main/java/com/avatarbending/gametest/earth/EarthbentGateGameTests.java` | gate GameTests |
| `src/main/java/com/avatarbending/gametest/earth/ChuteLiftPadGameTests.java` | chute GameTests |
| `src/main/java/com/avatarbending/gametest/earth/EarthAwakeningGameTests.java` | awakening GameTests |
| `src/main/java/com/avatarbending/gametest/earth/EarthWorldDataGameTests.java` | scrolls, loot tables, templates, worldgen, biome tags load |
| `src/test/java/com/avatarbending/core/earth/AwakeningVigilTest.java`, `EarthScrollFamiliesTest.java` | JUnit for the pure classes |
| `src/test/java/com/avatarbending/data/EarthLootTablesTest.java` | JUnit over the JSON/asset files: tier separation, no Master loot, every scroll has model/texture/lang |
| `src/main/resources/assets/avatarbending/{blockstates,models/block,models/item,textures/block,textures/item}/…` | block and item assets |
| `src/main/resources/data/avatarbending/loot_tables/blocks/chute_lift_pad.json` | the pad drops itself |
| `src/main/resources/data/avatarbending/loot_tables/chests/earth_{town_novice,omashu_adept,rumble_adept}.json` | scroll loot |
| `src/main/resources/data/avatarbending/worldgen/structure/earth_{walled_town,omashu,rumble}.json` | jigsaw structures |
| `src/main/resources/data/avatarbending/worldgen/structure_set/earth_{walled_town,omashu,rumble}.json` | spacing / salt / exclusion |
| `src/main/resources/data/avatarbending/worldgen/template_pool/earth_{walled_town,town_farm,omashu,rumble}.json` | pools |
| `src/main/resources/data/avatarbending/tags/worldgen/biome/has_structure/earth_{walled_town,omashu,rumble}.json` | biome membership |
| `src/main/resources/data/avatarbending/structures/earth/{walled_town,town_farm,omashu,earth_rumble}.nbt` | generated templates (committed) |

## Verified limits (the numbers every structure below is designed against)

All checked with `javap` against the 1.20.1 mapped Forge jar (`…/forge-1.20.1-47.4.23_mapped_official_1.20.1.jar`):

- `StructureBlockEntity.MAX_SIZE_PER_AXIS = 48` — the **structure block's UI** limit only. `StructureTemplateManager` loads a file template of any size, so single large templates are legal (Plan 1E and the Hogwarts mod do the same).
- `ChunkGenerator.createReferences` adds structure references for starts within **8 chunks** (`bipush 8`). A start piece is placed at its start chunk's corner and may be rotated, so every template here keeps x and z ≤ 128 (largest: Omashu, 102).
- `JigsawStructure` codec: `size` (max depth) `intRange(0, 7)`; `max_distance_from_center` `intRange(1, 128)`; `verifyRange` rejects `max_distance_from_center + 12 > 128` when `terrain_adaptation` is not `none`, so beard-adapted structures stay ≤ 116. `MAX_TOTAL_STRUCTURE_RANGE = 128`.
- `JigsawPlacement.addPieces`: with `project_start_to_heightmap`, start y = `start_height` + `ChunkGenerator.getFirstFreeHeight(...)` (`iadd` at bytecode 298), and the piece is moved by `y - (minY + groundLevelDelta)` with `groundLevelDelta = 1`, so local y=0 lands on the top surface block when `start_height` is 0 (as Plan 1E's caldera town assumes) and a negative `start_height` sinks the template by that many blocks. The generation stub (where the biome is checked) sits at that sunk y.
- `SinglePoolElement.getSettings` calls `setKnownShape(true)`: Minecraft does **not** recompute wall/fence/pane connections after placing a template — `earth_nbt.resolve_connections` authors them.
- `JigsawBlockEntity` NBT keys: `name`, `target`, `pool`, `joint`, `final_state`. `StructurePlacement` codec has `exclusion_zone {other_set, chunk_count 1..16}`.

Decision from those numbers: each settlement is **one rigid start template** (walled town 80×22×80, Omashu 102×59×102, Earth Rumble 50×47×50). Only the town uses jigsaw children — its agrarian-belt strips (`terrain_matching`, max depth 1) — because the belt is the one part that should follow the terrain and appear only where the jigsaw finds room.

---

### Task 1: Structure tooling — the rendering skill, earth's NBT helper, and a smoke render

Nothing in this plan may be committed unseen, so the verification tooling comes first.

**Files:**
- Create (identical copies of Plan 1E commit `54d9939`): `.claude/launch.json`, `.claude/skills/rendering-minecraft-structures/{SKILL.md,block_census.py,render_structure.py}`, `.claude/skills/rendering-minecraft-structures/textured/{export_assets.py,serve.py,viewer.html}`, `.claude/skills/rendering-minecraft-structures/textured/vendor/{deepslate.umd.cjs,gl-matrix.js}`, `build_scripts/render_flythrough.py`, `build_scripts/render_textured.py`
- Modify: `.gitignore` (append the same four lines 1E appended)
- Create: `build_scripts/earth/earth_nbt.py`
- Create then delete (never committed): `build/earth_review/earth_smoke.nbt`

**Interfaces:**
- Consumes: nothing.
- Produces (Python, `build_scripts/earth/earth_nbt.py`): `write_nbt(path, root)`, `build_template(blocks, entities=None)`, `entity(x, y, z, entity_id, tags=None)`, `noise`, `tex`, `put(b, pos, name, props=None, be=None)`, `fill`, `fill_tex`, `air`, `stair(b, pos, name, facing, half='bottom', shape='straight')`, `slab`, `chest(b, pos, facing, loot)`, `lantern(b, pos, hanging=False)`, `chain(b, x, y0, y1, z)`, `rail(b, pos, shape)`, `door(b, x, y, z, facing, name=..., hinge='left')`, `bed(b, x, y, z, facing, color='green')`, `jigsaw(b, pos, orientation, name, target, pool, final_state)`, `emblem(b, cx, cy, cz, plane, radius, ring, hole)`, `resolve_connections(b)`, `audit(blocks)`, `gate_groups(blocks)`, `audit_gates(blocks, cap=96)`, `section(blocks, entities, x0, y0, z0, x1, y1, z1)`, `write_structure(name, blocks, entities=None, out_dir=None, check_gates=True)`; constants `STRUCTURES`, `REVIEW`, `DATA_VERSION = 3465`.

- [ ] **Step 1: Copy the tooling byte-for-byte from Plan 1E's commit**

The files are in this repository's shared object store (every worktree shares it); `git show` reads them without touching the phase-1e worktree. First confirm 1E has not changed them since:

```bash
cd C:/Users/alonl/avatar_wt/phase-3-earth
git log --oneline 54d9939..phase-1e-fire-world -- .claude build_scripts/render_textured.py build_scripts/render_flythrough.py
```

Expected: no output. (If there is output, 1E fixed them later: use that branch head, `phase-1e-fire-world`, as `SRC` below instead of `54d9939`, so the copies stay identical to what will merge.)

```bash
SRC=54d9939
for f in .claude/launch.json \
         .claude/skills/rendering-minecraft-structures/SKILL.md \
         .claude/skills/rendering-minecraft-structures/block_census.py \
         .claude/skills/rendering-minecraft-structures/render_structure.py \
         .claude/skills/rendering-minecraft-structures/textured/export_assets.py \
         .claude/skills/rendering-minecraft-structures/textured/serve.py \
         .claude/skills/rendering-minecraft-structures/textured/viewer.html \
         .claude/skills/rendering-minecraft-structures/textured/vendor/deepslate.umd.cjs \
         .claude/skills/rendering-minecraft-structures/textured/vendor/gl-matrix.js \
         build_scripts/render_flythrough.py \
         build_scripts/render_textured.py; do
  mkdir -p "$(dirname "$f")"
  git show "$SRC:$f" > "$f"
  [ "$(git hash-object "$f")" = "$(git rev-parse "$SRC:$f")" ] && echo "identical $f" || echo "DIFFERENT $f"
done
```

Expected: eleven `identical` lines, no `DIFFERENT`. These copies carry 1E's two documented deepslate atlas patches (see the copied SKILL.md, "Trusting the vendored deepslate atlas as shipped") and 1E's headless renderer — that is why they are copied from 1E rather than from the Hogwarts repo: identical files merge cleanly (P-17).

- [ ] **Step 2: Append the same `.gitignore` lines 1E appended**

Append exactly these four lines (a blank line first) to the end of `.gitignore`:

```

# Structure viewer: regenerated asset cache and renders (export_assets.py output)
.claude/skills/rendering-minecraft-structures/textured/build/
__pycache__/
```

Check: `git diff 54d9939 -- .gitignore` prints nothing (the file now equals 1E's).

- [ ] **Step 3: Write `build_scripts/earth/earth_nbt.py`**

```python
"""NBT authoring library for the Earth Kingdom structure scripts (Plan 3C).

Minecraft structure templates have no text format -- they are gzipped NBT -- so every Earth
Kingdom structure is described as Python and compiled to .nbt. This is earth's own copy of the
pattern proven in the Hogwarts Magic mod's build_scripts/generate_biome_structures.py (Phase
ruling P-17: build_scripts/nbt_writer.py belongs to Plan 1E and is never imported from here).

A build is a dict  (x, y, z) -> (block_id, props_dict_or_None, block_entity_dict_or_None).
Only listed positions are written; anything unlisted keeps whatever the terrain already had, so
"air" must be placed explicitly wherever a build needs a hollow. Coordinates are
structure-local, all >= 0.

Jigsaw-placed templates are placed with StructurePlaceSettings.setKnownShape(true)
(SinglePoolElement.getSettings, verified with javap against 1.20.1), which means Minecraft does
NOT recompute wall / fence / pane connections after placement. resolve_connections() below
authors them, and write_structure() always runs it.
"""

import gzip
import io
import os
import struct

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
STRUCTURES = os.path.join(ROOT, 'src', 'main', 'resources', 'data', 'avatarbending',
                          'structures', 'earth')
REVIEW = os.path.join(ROOT, 'build', 'earth_review')

# --- minimal NBT writer -------------------------------------------------------------------
# Values are tagged tuples: ('int', v) ('string', s) ('list', elem_type, [values]) ('compound', {})

TAG_END, TAG_BYTE, TAG_SHORT, TAG_INT = 0, 1, 2, 3
TAG_FLOAT, TAG_DOUBLE, TAG_STRING, TAG_LIST, TAG_COMPOUND = 5, 6, 8, 9, 10

TYPE_IDS = {'byte': TAG_BYTE, 'short': TAG_SHORT, 'int': TAG_INT,
            'float': TAG_FLOAT, 'double': TAG_DOUBLE,
            'string': TAG_STRING, 'list': TAG_LIST, 'compound': TAG_COMPOUND}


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
    """Gzipped, unnamed root compound. mtime=0 so an unchanged build does not dirty git."""
    os.makedirs(os.path.dirname(path), exist_ok=True)
    buf = io.BytesIO()
    buf.write(struct.pack('>b', TAG_COMPOUND))
    buf.write(struct.pack('>H', 0))
    _write_payload(buf, root)
    with open(path, 'wb') as raw:
        with gzip.GzipFile(filename='', mode='wb', fileobj=raw, mtime=0) as fh:
            fh.write(buf.getvalue())


DATA_VERSION = 3465  # Minecraft 1.20.1


def build_template(blocks, entities=None):
    """blocks -> structure NBT root. Refuses negative coordinates instead of writing garbage."""
    if not blocks:
        raise ValueError('empty build')
    for pos in blocks:
        if min(pos) < 0:
            raise ValueError('negative coordinate %s -- shift the build' % (pos,))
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


def entity(x, y, z, entity_id, tags=None):
    """One baked-in entity; x/y/z structure-local and may be fractional."""
    nbt = {'id': ('string', entity_id),
           'Pos': ('list', 'double', [('double', x), ('double', y), ('double', z)])}
    nbt.update(tags or {})
    return {'pos': ('list', 'double', [('double', x), ('double', y), ('double', z)]),
            'blockPos': ('list', 'int', [('int', int(x)), ('int', int(y)), ('int', int(z))]),
            'nbt': ('compound', nbt)}


# --- geometry helpers ------------------------------------------------------------------------

def noise(x, y, z, salt=0):
    """Deterministic 0..1 hash. Structures must be identical every run, so no RNG anywhere."""
    h = (x * 73856093) ^ (y * 19349663) ^ (z * 83492791) ^ (salt * 2654435761)
    h &= 0x7FFFFFFF
    h = (h ^ (h >> 13)) * 1274126177 & 0x7FFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0


def tex(palette, x, y, z, salt=0):
    """Pick from [(block, weight), ...] by position hash, so a wall reads as textured."""
    total = sum(w for _, w in palette)
    roll = noise(x, y, z, salt) * total
    for block, weight in palette:
        roll -= weight
        if roll < 0:
            return block
    return palette[-1][0]


def put(b, pos, name, props=None, be=None):
    b[pos] = (name, props, be)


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


def air(b, x0, y0, z0, x1, y1, z1):
    fill(b, x0, y0, z0, x1, y1, z1, 'minecraft:air')


def stair(b, pos, name, facing, half='bottom', shape='straight'):
    """facing = the side the tall back of the step is on (the direction you walk UP toward)."""
    b[pos] = (name, {'facing': facing, 'half': half, 'shape': shape, 'waterlogged': 'false'}, None)


def slab(b, pos, name, kind='bottom'):
    b[pos] = (name, {'type': kind, 'waterlogged': 'false'}, None)


def chest(b, pos, facing, loot):
    b[pos] = ('minecraft:chest', {'facing': facing, 'type': 'single', 'waterlogged': 'false'},
              {'id': 'minecraft:chest', 'LootTable': loot})


def lantern(b, pos, hanging=False):
    b[pos] = ('minecraft:lantern', {'hanging': 'true' if hanging else 'false',
                                    'waterlogged': 'false'}, None)


def chain(b, x, y0, y1, z):
    for y in range(min(y0, y1), max(y0, y1) + 1):
        b[(x, y, z)] = ('minecraft:chain', {'axis': 'y', 'waterlogged': 'false'}, None)


def rail(b, pos, shape):
    b[pos] = ('minecraft:rail', {'shape': shape, 'waterlogged': 'false'}, None)


def door(b, x, y, z, facing, name='minecraft:spruce_door', hinge='left'):
    """A closed two-high door; facing = the direction a player walking IN looks."""
    base = {'facing': facing, 'hinge': hinge, 'open': 'false', 'powered': 'false'}
    b[(x, y, z)] = (name, dict(base, half='lower'), None)
    b[(x, y + 1, z)] = (name, dict(base, half='upper'), None)


STEP = {'north': (0, -1), 'south': (0, 1), 'west': (-1, 0), 'east': (1, 0)}
OPPOSITE = {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east'}


def bed(b, x, y, z, facing, color='green'):
    """Foot at (x,y,z), head one step toward `facing`."""
    dx, dz = STEP[facing]
    name = 'minecraft:%s_bed' % color
    b[(x, y, z)] = (name, {'facing': facing, 'part': 'foot', 'occupied': 'false'}, None)
    b[(x + dx, y, z + dz)] = (name, {'facing': facing, 'part': 'head', 'occupied': 'false'}, None)


def jigsaw(b, pos, orientation, name, target, pool, final_state):
    """A jigsaw connector. Keys verified against JigsawBlockEntity's 1.20.1 constants."""
    b[pos] = ('minecraft:jigsaw', {'orientation': orientation},
              {'id': 'minecraft:jigsaw', 'name': name, 'target': target, 'pool': pool,
               'joint': 'aligned', 'final_state': final_state})


def emblem(b, cx, cy, cz, plane, radius, ring, hole):
    """The Earth Kingdom emblem (earth spec 4): a square inscribed with a circle around a much
    smaller square -- like a Chinese coin or the Pai Sho 'Rock' tile. Drawn on a vertical
    plane: plane='x' spans x and y at fixed z=cz; plane='z' spans z and y at fixed x=cx.
    radius 3 -> 7x7, radius 4 -> 9x9. `ring` draws the outer square and the circle, `hole`
    the small centre square."""
    for u in range(-radius, radius + 1):
        for v in range(-radius, radius + 1):
            d = (u * u + v * v) ** 0.5
            cheb = max(abs(u), abs(v))
            if cheb == radius or abs(d - (radius - 1)) < 0.5:
                block = ring
            elif cheb <= (1 if radius >= 4 else 0):
                block = hole
            else:
                continue
            pos = (cx + u, cy + v, cz) if plane == 'x' else (cx, cy + v, cz + u)
            b[pos] = (block, None, None)


# --- connections (knownShape=true means Minecraft will not do this for us) --------------------

CONNECTABLE_SUFFIX = ('_wall', '_fence', '_pane')
NOT_SOLID = ('air', 'lantern', 'chain', 'rail', 'door', 'torch', 'carpet', 'slab', 'stairs',
             'trapdoor', 'ladder', 'lichen', 'cluster', 'bud', 'flower_pot', 'potted_', 'bed',
             'button', 'water', 'wheat', 'carrots', 'potatoes', 'banner', 'sign', 'jigsaw',
             'pressure_plate', 'minecraft:grass', 'fern', 'dandelion', 'poppy', 'azalea',
             )


def _connectable(name):
    return name.endswith(CONNECTABLE_SUFFIX) or name == 'minecraft:iron_bars'


def _solid(name):
    if name in ('minecraft:grass_block', 'minecraft:dirt_path'):
        return True
    return not any(k in name for k in NOT_SOLID)


def resolve_connections(b):
    for pos, (name, props, be) in list(b.items()):
        if not _connectable(name):
            continue
        x, y, z = pos
        links = {}
        for side, (dx, dz) in STEP.items():
            n = b.get((x + dx, y, z + dz))
            links[side] = n is not None and (_connectable(n[0]) or _solid(n[0]))
        if name.endswith('_wall'):
            straight = (links['north'] and links['south'] and not links['east'] and not links['west']) \
                or (links['east'] and links['west'] and not links['north'] and not links['south'])
            above = b.get((x, y + 1, z))
            p = {s: ('low' if links[s] else 'none') for s in STEP}
            p['up'] = 'false' if straight and not (above and _connectable(above[0])) else 'true'
            p['waterlogged'] = 'false'
        else:
            p = {s: ('true' if links[s] else 'false') for s in STEP}
            p['waterlogged'] = 'false'
        b[pos] = (name, p, be)


# --- audits (what a render cannot tell you) ---------------------------------------------------

def audit(blocks):
    """Placement legality a picture will not show. Returns a list of problem strings."""
    problems = []

    def at(p):
        v = blocks.get(p)
        return v[0] if v else None

    for pos, (name, props, _) in sorted(blocks.items()):
        x, y, z = pos
        props = props or {}
        below, above = at((x, y - 1, z)), at((x, y + 1, z))
        if name == 'minecraft:lantern':
            anchor = above if props.get('hanging') == 'true' else below
            if anchor is None or not (_solid(anchor) or anchor == 'minecraft:chain'
                                      or anchor.endswith(CONNECTABLE_SUFFIX)):
                problems.append('%s at %s has nothing to %s' % (name, pos,
                                'hang from' if props.get('hanging') == 'true' else 'stand on'))
        if name == 'minecraft:chain':
            if above is None or not (_solid(above) or above == 'minecraft:chain'):
                problems.append('chain at %s hangs from %s' % (pos, above or 'nothing'))
        if name == 'minecraft:rail':
            under = blocks.get((x, y - 1, z))
            top_slab = (under is not None and under[0].endswith('_slab')
                        and (under[1] or {}).get('type') in ('top', 'double'))
            if below is None or not (_solid(below) or top_slab):
                problems.append('rail at %s sits on %s' % (pos, below or 'nothing'))
        if name == 'minecraft:chest':
            dx, dz = STEP[props['facing']]
            front = at((x + dx, y, z + dz))
            if front is not None and _solid(front):
                problems.append('chest at %s faces %s into %s' % (pos, props['facing'], front))
        if name.endswith('_door') and props.get('half') == 'lower':
            if at((x, y + 1, z)) != name:
                problems.append('door at %s has no upper half' % (pos,))
        if name.endswith('_bed') and props.get('part') == 'foot':
            dx, dz = STEP[props['facing']]
            if at((x + dx, y, z + dz)) != name:
                problems.append('bed at %s has no head' % (pos,))
        if name in ('minecraft:wheat', 'minecraft:carrots', 'minecraft:potatoes') \
                and below != 'minecraft:farmland':
            problems.append('%s at %s is not on farmland' % (name, pos))
        if name in ('minecraft:lantern', 'minecraft:chest', 'minecraft:verdant_froglight'):
            if not any(at(n) is None or not _solid(at(n)) for n in
                       ((x + 1, y, z), (x - 1, y, z), (x, y + 1, z), (x, y - 1, z),
                        (x, y, z + 1), (x, y, z - 1))):
                problems.append('%s at %s is sealed inside solid blocks' % (name, pos))
    return problems


def gate_groups(blocks, gate='avatarbending:earthbent_gate'):
    """Connected groups of gate blocks (6-neighbour), as EarthbentGateBlock's flood fill sees them."""
    todo = {p for p, v in blocks.items() if v[0] == gate}
    groups = []
    while todo:
        seed = todo.pop()
        group, queue = {seed}, [seed]
        while queue:
            x, y, z = queue.pop()
            for d in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
                n = (x + d[0], y + d[1], z + d[2])
                if n in todo:
                    todo.discard(n)
                    group.add(n)
                    queue.append(n)
        groups.append(group)
    return groups


def audit_gates(blocks, cap=96):
    """Every gate must open as ONE piece: a group larger than EarthbentGateBlock.FLOOD_CAP would
    open only partially in game. Returns problems."""
    return ['gate group of %d blocks near %s exceeds the flood cap %d' % (len(g), min(g), cap)
            for g in gate_groups(blocks) if len(g) > cap]


def section(blocks, entities, x0, y0, z0, x1, y1, z1):
    """A sub-box of a build, shifted to the origin -- for review renders of sealed interiors
    (the viewer's cut=z only ever cuts at the whole template's midpoint)."""
    sub = {(x - x0, y - y0, z - z0): v for (x, y, z), v in blocks.items()
           if x0 <= x <= x1 and y0 <= y <= y1 and z0 <= z <= z1}
    return sub


def write_structure(name, blocks, entities=None, out_dir=None, check_gates=True):
    """Resolve connections, audit, write <out_dir>/<name>.nbt, print one stats line. Returns
    the problem list (the caller decides whether problems are fatal)."""
    resolve_connections(blocks)
    problems = audit(blocks) + (audit_gates(blocks) if check_gates else [])
    path = os.path.join(out_dir or STRUCTURES, name + '.nbt')
    write_nbt(path, build_template(blocks, entities))
    size = [max(p[i] for p in blocks) + 1 for i in range(3)]
    kinds = len({v[0] for v in blocks.values()})
    solid = sum(1 for v in blocks.values() if v[0] != 'minecraft:air')
    print('%-24s %3dx%3dx%3d  %7d cells  %6d non-air  %3d block types  %2d entities  %8d bytes  %s'
          % (name, size[0], size[1], size[2], len(blocks), solid, kinds, len(entities or []),
             os.path.getsize(path), 'ok' if not problems else '%d PROBLEMS' % len(problems)))
    for p in problems[:40]:
        print('    ' + p)
    return problems
```

- [ ] **Step 4: Write a throwaway smoke template and prove the audit can fail**

```bash
python - <<'EOF'
import sys; sys.path.insert(0, 'build_scripts/earth')
from earth_nbt import REVIEW, air, chest, fill, lantern, put, write_structure
b = {}
fill(b, 0, 0, 0, 6, 5, 6, 'minecraft:mud_bricks')          # a sealed box
air(b, 1, 1, 1, 5, 4, 5)
lantern(b, (3, 4, 3), hanging=True)                        # hangs from the roof: legal
chest(b, (3, 1, 1), 'south', 'minecraft:empty')
put(b, (3, 1, 3), 'minecraft:stone_brick_wall')            # a lone wall post
put(b, (5, 2, 5), 'minecraft:lantern', {'hanging': 'false', 'waterlogged': 'false'})  # on air: ILLEGAL
problems = write_structure('earth_smoke', b, out_dir=REVIEW, check_gates=False)
print('problems:', problems)
EOF
```

Expected: one stats line ending `1 PROBLEMS` and `lantern at (5, 2, 5) has nothing to stand on`. That is the audit failing on purpose. Now fix it and re-run to see `ok`:

```bash
python - <<'EOF'
import sys; sys.path.insert(0, 'build_scripts/earth')
from earth_nbt import REVIEW, air, chest, fill, lantern, put, write_structure
b = {}
fill(b, 0, 0, 0, 6, 5, 6, 'minecraft:mud_bricks')
air(b, 1, 1, 1, 5, 4, 5)
lantern(b, (3, 4, 3), hanging=True)
chest(b, (3, 1, 1), 'south', 'minecraft:empty')
put(b, (3, 1, 3), 'minecraft:stone_brick_wall')
lantern(b, (5, 1, 5))
assert not write_structure('earth_smoke', b, out_dir=REVIEW, check_gates=False)
EOF
```

Expected: `earth_smoke  7x  6x  7 ... ok`.

- [ ] **Step 5: Textured render with the mandatory cutaway, then look at it**

```bash
python .claude/skills/rendering-minecraft-structures/textured/export_assets.py build/earth_review/earth_smoke.nbt \
  --jar C:/Users/alonl/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar \
  --mod src/main/resources/assets/avatarbending
mkdir -p .superpowers/sdd/phase-3/renders
python build_scripts/render_textured.py earth_smoke.nbt --out .superpowers/sdd/phase-3/renders --cut z --dist 16 --suffix _cut
python build_scripts/render_textured.py earth_smoke.nbt --out .superpowers/sdd/phase-3/renders --dist 16 --suffix _closed
```

Expected: both print `(ok)`; exit code 0. Read `.superpowers/sdd/phase-3/renders/earth_smoke_cut.png` and `earth_smoke_closed.png` with the Read tool. Write in your report what you see: the closed render must be a plain mud-brick box; the cut render must show the chest against the north wall, the lantern hanging from the roof, the lantern on the floor and the wall post inside. If the cut shot looks like it was taken from nowhere sensible, `yaw`/`pitch` were given as degrees — they are radians.

- [ ] **Step 6: Delete the smoke template**

```bash
rm -f build/earth_review/earth_smoke.nbt .claude/skills/rendering-minecraft-structures/textured/build/earth_smoke.nbt
```

- [ ] **Step 7: Commit**

```bash
git add .claude/launch.json .claude/skills/rendering-minecraft-structures build_scripts/render_flythrough.py \
        build_scripts/render_textured.py build_scripts/earth/earth_nbt.py .gitignore
git status --short   # must show nothing under build/ or .superpowers/
git commit -m "chore(worldgen): copy structure rendering tooling from 1E, add earth NBT helper

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 2: Earth registries and the earthbent gate

Canon (earth spec 4): Ba Sing Se's gates "have no hinges or hardware and are opened by earthbending, so the gate is a solid slab with no door block at all"; Omashu's gates are "massive blocks of stone … openable only by skilled earthbenders"; the Omashu palace "consists entirely of earthbending-operated doors". P-19 fixes the mechanism: any earth pulse opens the connected gate (flood fill, cap 96) for 100 ticks, then it closes if unobstructed.

**Files:**
- Create: `src/main/java/com/avatarbending/registry/EarthBlocks.java`
- Create: `src/main/java/com/avatarbending/registry/EarthItems.java`
- Create: `src/main/java/com/avatarbending/block/earth/EarthbenderCheck.java`
- Create: `src/main/java/com/avatarbending/block/earth/EarthbentGateBlock.java`
- Modify: `src/main/java/com/avatarbending/AvatarBending.java` (two appended lines)
- Create: `build_scripts/earth/generate_earth_world_block_textures.py` → `src/main/resources/assets/avatarbending/textures/block/{earthbent_gate,chute_lift_pad_top,earth_awakening_stone_top,earth_awakening_stone_side}.png` (all four are written now; Tasks 3–4 use the other three)
- Create: `src/main/resources/assets/avatarbending/blockstates/earthbent_gate.json`, `models/block/earthbent_gate.json`, `models/item/earthbent_gate.json`
- Modify: `src/main/resources/assets/avatarbending/lang/en_us.json` (append keys)
- Create: `src/main/java/com/avatarbending/gametest/earth/EarthWorldTestSupport.java`
- Create: `src/main/java/com/avatarbending/gametest/earth/EarthbentGateGameTests.java`
- Create: `build_scripts/earth/generate_earth_block_swatch.py` (review only; writes to `build/earth_review/`)

**Interfaces:**
- Consumes (3A): `com.avatarbending.world.earth.EarthPulseReceiver` — `void onEarthPulse(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer bender, EarthPulseKind kind)`; `com.avatarbending.world.earth.EarthPulseKind { STRIKE, RAISE, WAVE, WALL }`; `com.avatarbending.world.earth.EarthPulses.deliver(ServerLevel, BlockPos, ServerPlayer, EarthPulseKind)` → `boolean`; `com.avatarbending.world.earth.EarthBlockTags.of(BlockGetter, BlockPos, BlockState)` → `com.avatarbending.core.earth.EarthMatter.Bendability`. Existing: `BenderData.of(Player)`, `BenderState`, `Element`.
- Produces: `EarthBlocks.BLOCKS` (`DeferredRegister<Block>`); `EarthBlocks.EARTHBENT_GATE` (`RegistryObject<EarthbentGateBlock>`, id `avatarbending:earthbent_gate`); `EarthItems.ITEMS` (`DeferredRegister<Item>`); `EarthItems.EARTHBENT_GATE_ITEM`; `EarthbentGateBlock.OPEN` (`BooleanProperty`), `FLOOD_CAP = 96`, `OPEN_TICKS = 100`, `RETRY_TICKS = 20`, `static List<BlockPos> connectedGate(BlockGetter, BlockPos)`; test helpers `EarthWorldTestSupport.floor/player/playerAt/data`.

- [ ] **Step 1: Write the failing GameTests first**

Create `src/main/java/com/avatarbending/gametest/earth/EarthWorldTestSupport.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.block.Block;

import java.util.UUID;

/**
 * Shared setup for Plan 3C's GameTests. Players are built the ScrollAndEquipGameTests way: a real
 * {@link ServerPlayer} with a channel-less {@link Connection}, never added to the level and never
 * routed through PlayerList#placeNewPlayer, so BenderCapability.sync and displayClientMessage
 * queue their packets instead of NPE-ing. See that class's javadoc for the full reasoning.
 */
public final class EarthWorldTestSupport {
    /** The shared "empty" template is 16 x 6 x 12 (build_scripts/generate_empty_gametest_structure.py). */
    public static final int WIDTH = 16;
    public static final int DEPTH = 12;

    private EarthWorldTestSupport() {}

    public static void floor(GameTestHelper helper, Block block) {
        for (int x = 0; x < WIDTH; x++) {
            for (int z = 0; z < DEPTH; z++) {
                helper.setBlock(x, 0, z, block);
            }
        }
    }

    public static ServerPlayer player(GameTestHelper helper, Element element) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level,
                new GameProfile(UUID.randomUUID(), "earth-test"));
        new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), player);
        data(player).state().forceElement(element);
        return player;
    }

    /** A test player standing on the centre of relative block column (x, z), feet at relative y. */
    public static ServerPlayer playerAt(GameTestHelper helper, Element element, int x, int y, int z) {
        ServerPlayer player = player(helper, element);
        BlockPos abs = helper.absolutePos(new BlockPos(x, y, z));
        player.moveTo(abs.getX() + 0.5D, abs.getY(), abs.getZ() + 0.5D, 0.0F, 0.0F);
        return player;
    }

    public static BenderData data(ServerPlayer player) {
        return BenderData.of(player).resolve()
                .orElseThrow(() -> new IllegalStateException("BenderData was not attached to the test player"));
    }
}
```

Create `src/main/java/com/avatarbending/gametest/earth/EarthbentGateGameTests.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.earth.EarthbentGateBlock;
import com.avatarbending.core.Element;
import com.avatarbending.core.earth.EarthMatter;
import com.avatarbending.registry.EarthBlocks;
import com.avatarbending.world.earth.EarthBlockTags;
import com.avatarbending.world.earth.EarthPulseKind;
import com.avatarbending.world.earth.EarthPulses;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * P-19 earthbent gates, driven through Plan 3A's real {@link EarthPulses#deliver} and the real
 * scheduled-tick close. Canon: earth spec 4 (Ba Sing Se and Omashu gates, the Omashu palace).
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthbentGateGameTests {

    private EarthbentGateGameTests() {}

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void earthPulseOpensTheWholeGateThenItRecloses(GameTestHelper helper) {
        EarthWorldTestSupport.floor(helper, Blocks.STONE);
        List<BlockPos> gate = buildGate(helper, 5, 1, 5, 3, 3, 1);
        ServerPlayer bender = EarthWorldTestSupport.player(helper, Element.EARTH);

        EarthPulses.deliver(helper.getLevel(), helper.absolutePos(new BlockPos(6, 2, 5)), bender,
                EarthPulseKind.WALL);

        for (BlockPos p : gate) {
            BlockState s = helper.getBlockState(p);
            helper.assertTrue(s.getValue(EarthbentGateBlock.OPEN),
                    "every block of the connected gate must open, not only the one hit: " + p);
            helper.assertTrue(s.getCollisionShape(helper.getLevel(), helper.absolutePos(p)).isEmpty(),
                    "an open gate block must have no collision: " + p);
        }
        helper.runAfterDelay(EarthbentGateBlock.OPEN_TICKS + 5, () -> {
            for (BlockPos p : gate) {
                helper.assertFalse(helper.getBlockState(p).getValue(EarthbentGateBlock.OPEN),
                        "an unobstructed gate must close again after OPEN_TICKS: " + p);
            }
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void gateStaysOpenWhileSomethingStandsInIt(GameTestHelper helper) {
        EarthWorldTestSupport.floor(helper, Blocks.STONE);
        List<BlockPos> gate = buildGate(helper, 5, 1, 5, 3, 3, 1);
        ServerPlayer bender = EarthWorldTestSupport.player(helper, Element.EARTH);
        EarthPulses.deliver(helper.getLevel(), helper.absolutePos(new BlockPos(5, 1, 5)), bender,
                EarthPulseKind.STRIKE);
        Mob inTheWay = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(6, 1, 5));

        helper.runAfterDelay(EarthbentGateBlock.OPEN_TICKS + 5, () -> {
            helper.assertTrue(helper.getBlockState(new BlockPos(6, 1, 5)).getValue(EarthbentGateBlock.OPEN),
                    "a gate must not close on an entity standing in it");
            inTheWay.discard();
        });
        helper.runAfterDelay(EarthbentGateBlock.OPEN_TICKS + EarthbentGateBlock.RETRY_TICKS + 15, () -> {
            for (BlockPos p : gate) {
                helper.assertFalse(helper.getBlockState(p).getValue(EarthbentGateBlock.OPEN),
                        "once clear, the gate must close on its retry tick: " + p);
            }
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void nonEarthbendersCannotOpenTheGate(GameTestHelper helper) {
        EarthWorldTestSupport.floor(helper, Blocks.STONE);
        List<BlockPos> gate = buildGate(helper, 5, 1, 5, 3, 3, 1);
        BlockPos hit = helper.absolutePos(new BlockPos(6, 2, 5));
        EarthPulses.deliver(helper.getLevel(), hit, EarthWorldTestSupport.player(helper, Element.FIRE),
                EarthPulseKind.WALL);
        EarthPulses.deliver(helper.getLevel(), hit, EarthWorldTestSupport.player(helper, Element.NONE),
                EarthPulseKind.WALL);
        for (BlockPos p : gate) {
            helper.assertFalse(helper.getBlockState(p).getValue(EarthbentGateBlock.OPEN),
                    "only an earthbender's pulse may open a gate: " + p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void floodFillStopsAtTheCap(GameTestHelper helper) {
        EarthWorldTestSupport.floor(helper, Blocks.STONE);
        List<BlockPos> wall = buildGate(helper, 0, 1, 4, 16, 5, 2);         // 160 connected blocks
        EarthPulses.deliver(helper.getLevel(), helper.absolutePos(new BlockPos(8, 3, 4)),
                EarthWorldTestSupport.player(helper, Element.EARTH), EarthPulseKind.WALL);
        int open = 0;
        for (BlockPos p : wall) {
            if (helper.getBlockState(p).getValue(EarthbentGateBlock.OPEN)) open++;
        }
        helper.assertTrue(open == EarthbentGateBlock.FLOOD_CAP,
                "the flood fill must open exactly FLOOD_CAP blocks of an oversized gate, opened " + open);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void gateIsUnbendableAndDropsNothing(GameTestHelper helper) {
        EarthWorldTestSupport.floor(helper, Blocks.STONE);
        BlockPos rel = new BlockPos(3, 1, 3);
        helper.setBlock(rel, EarthBlocks.EARTHBENT_GATE.get());
        BlockPos abs = helper.absolutePos(rel);
        helper.assertTrue(EarthBlockTags.of(helper.getLevel(), abs, helper.getBlockState(rel))
                        == EarthMatter.Bendability.NEVER,
                "the gate must classify NEVER -- earthbending opens it, never moves it");
        helper.getLevel().destroyBlock(abs, true);
        helper.assertTrue(helper.getEntities(EntityType.ITEM, rel, 3.0D).isEmpty(),
                "a destroyed gate must drop nothing");
        helper.succeed();
    }

    /** Fills a w x h x d box of closed gate blocks from relative (x0, y0, z0); returns its cells. */
    private static List<BlockPos> buildGate(GameTestHelper helper, int x0, int y0, int z0, int w, int h, int d) {
        List<BlockPos> cells = new ArrayList<>();
        BlockState closed = EarthBlocks.EARTHBENT_GATE.get().defaultBlockState();
        for (int x = x0; x < x0 + w; x++) {
            for (int y = y0; y < y0 + h; y++) {
                for (int z = z0; z < z0 + d; z++) {
                    BlockPos p = new BlockPos(x, y, z);
                    helper.setBlock(p, closed);
                    cells.add(p);
                }
            }
        }
        return cells;
    }
}
```

- [ ] **Step 2: Run the GameTests and see them fail to compile**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`
Expected: FAILED, `cannot find symbol` for `EarthbentGateBlock` / `EarthBlocks`.

- [ ] **Step 3: Implement the gate and the registries**

`src/main/java/com/avatarbending/block/earth/EarthbenderCheck.java`:

```java
package com.avatarbending.block.earth;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import net.minecraft.world.entity.player.Player;

/** Earth pulses only do anything for an earthbender; the receivers check it themselves too. */
final class EarthbenderCheck {
    private EarthbenderCheck() {}

    static boolean isEarthbender(Player player) {
        return BenderData.of(player).resolve()
                .map(data -> data.state().getElement() == Element.EARTH)
                .orElse(false);
    }
}
```

`src/main/java/com/avatarbending/block/earth/EarthbentGateBlock.java`:

```java
package com.avatarbending.block.earth;

import com.avatarbending.world.earth.EarthPulseKind;
import com.avatarbending.world.earth.EarthPulseReceiver;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * An earthbent gate (earth spec 4): Ba Sing Se's gates "have no hinges or hardware and are opened
 * by earthbending"; Omashu's three gates are "massive blocks of stone ... openable only by skilled
 * earthbenders"; the Omashu Royal Palace "consists entirely of earthbending-operated doors".
 *
 * <p>Phase ruling P-19: any earth ability that hits a gate block delivers an earth pulse (Plan 3A's
 * {@link EarthPulseReceiver}). The whole connected gate -- a 6-neighbour flood fill over gate
 * blocks, capped at {@link #FLOOD_CAP} -- sinks OPEN: no collision and not rendered, i.e. it has
 * gone down into the ground, with a burst of its own dust. After {@link #OPEN_TICKS} it rises
 * again unless an entity stands in it, in which case it retries every {@link #RETRY_TICKS}.
 * Pulses from anyone but an earthbender are ignored.
 *
 * <p>The block never drops (no loot table), cannot be mined in survival (strength -1, like
 * bedrock -- otherwise a pickaxe is the palace key), cannot be pushed, and is
 * outside {@code avatarbending:bendable}, so P-13 classifies it NEVER: earthbending opens it but
 * never moves it as terrain.
 * Opening is a mechanism, like a door, not a terrain edit: no edit journal entry and no Forge
 * place/break event (plan ruling; see "Deviations").
 */
@SuppressWarnings("deprecation")
public class EarthbentGateBlock extends Block implements EarthPulseReceiver {
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    /** Omashu's gates are 5 x 9 x 2 = 90 blocks; the cap bounds the fill on a malformed build. */
    public static final int FLOOD_CAP = 96;
    public static final int OPEN_TICKS = 100;
    public static final int RETRY_TICKS = 20;

    public EarthbentGateBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(OPEN, Boolean.FALSE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(OPEN);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(OPEN) ? Shapes.empty() : Shapes.block();
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                        CollisionContext context) {
        return state.getValue(OPEN) ? Shapes.empty() : Shapes.block();
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return state.getValue(OPEN) ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }

    @Override
    public void onEarthPulse(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer bender,
                             EarthPulseKind kind) {
        if (!EarthbenderCheck.isEarthbender(bender)) return;
        List<BlockPos> gate = connectedGate(level, pos);
        if (gate.isEmpty()) return;
        for (BlockPos p : gate) {
            BlockState s = level.getBlockState(p);
            if (!s.getValue(OPEN)) {
                level.setBlock(p, s.setValue(OPEN, Boolean.TRUE), Block.UPDATE_ALL);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s),
                        p.getX() + 0.5D, p.getY() + 0.5D, p.getZ() + 0.5D, 3, 0.3D, 0.3D, 0.3D, 0.05D);
            }
        }
        level.scheduleTick(pos, this, OPEN_TICKS);
        level.playSound(null, pos, SoundEvents.RAVAGER_STEP, SoundSource.BLOCKS, 1.2F, 0.5F);
        level.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.8F, 0.4F);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        List<BlockPos> gate = connectedGate(level, pos);
        if (obstructed(level, gate)) {
            level.scheduleTick(pos, this, RETRY_TICKS);
            return;
        }
        boolean closedAny = false;
        for (BlockPos p : gate) {
            BlockState s = level.getBlockState(p);
            if (s.getValue(OPEN)) {
                level.setBlock(p, s.setValue(OPEN, Boolean.FALSE), Block.UPDATE_ALL);
                closedAny = true;
            }
        }
        if (closedAny) {
            level.playSound(null, pos, SoundEvents.RAVAGER_STEP, SoundSource.BLOCKS, 1.2F, 0.6F);
            level.playSound(null, pos, SoundEvents.STONE_PLACE, SoundSource.BLOCKS, 1.0F, 0.5F);
        }
    }

    /**
     * The connected gate containing {@code origin}: breadth-first over the six neighbours, gate
     * blocks only (open or closed), at most {@link #FLOOD_CAP}. Deterministic order, so the close
     * tick finds exactly the set the pulse opened.
     */
    public static List<BlockPos> connectedGate(BlockGetter level, BlockPos origin) {
        List<BlockPos> found = new ArrayList<>();
        if (!(level.getBlockState(origin).getBlock() instanceof EarthbentGateBlock)) return found;
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        BlockPos start = origin.immutable();
        seen.add(start);
        queue.add(start);
        while (!queue.isEmpty() && found.size() < FLOOD_CAP) {
            BlockPos p = queue.poll();
            found.add(p);
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                if (seen.add(n) && level.getBlockState(n).getBlock() instanceof EarthbentGateBlock) {
                    queue.add(n);
                }
            }
        }
        return found;
    }

    static boolean obstructed(Level level, List<BlockPos> gate) {
        if (gate.isEmpty()) return false;
        AABB bounds = new AABB(gate.get(0));
        for (BlockPos p : gate) bounds = bounds.minmax(new AABB(p));
        List<Entity> near = level.getEntities((Entity) null, bounds, e -> e.isAlive() && !e.isSpectator());
        for (Entity e : near) {
            for (BlockPos p : gate) {
                if (e.getBoundingBox().intersects(new AABB(p))) return true;
            }
        }
        return false;
    }
}
```

`src/main/java/com/avatarbending/registry/EarthBlocks.java`:

```java
package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.earth.EarthbentGateBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Earth Kingdom world blocks (Plan 3C). Their block items are in {@link EarthItems}. */
public final class EarthBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, AvatarBending.MODID);

    /** Ba Sing Se / Omashu gates and the palace doors: opened by earthbending only (P-19). */
    public static final RegistryObject<EarthbentGateBlock> EARTHBENT_GATE = BLOCKS.register(
            "earthbent_gate", () -> new EarthbentGateBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .instrument(NoteBlockInstrument.BASEDRUM)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.STONE)
                    .noLootTable()
                    .pushReaction(PushReaction.BLOCK)));

    private EarthBlocks() {}
}
```

`src/main/java/com/avatarbending/registry/EarthItems.java`:

```java
package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Earth Kingdom items. Plan 3C: block items and the 14 scrolls; Plan 3D appends equipment. */
public final class EarthItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, AvatarBending.MODID);

    public static final RegistryObject<Item> EARTHBENT_GATE_ITEM = ITEMS.register("earthbent_gate",
            () -> new BlockItem(EarthBlocks.EARTHBENT_GATE.get(), new Item.Properties()));

    private EarthItems() {}
}
```

In `src/main/java/com/avatarbending/AvatarBending.java`, append these two lines at the end of the constructor's registration block (after the last existing `...register(modBus);` line, whatever other plans have added — append, never reorder):

```java
        com.avatarbending.registry.EarthBlocks.BLOCKS.register(modBus);
        com.avatarbending.registry.EarthItems.ITEMS.register(modBus);
```

- [ ] **Step 4: Textures, blockstate, models**

Create `build_scripts/earth/generate_earth_world_block_textures.py`:

```python
"""16x16 block textures for Plan 3C's Earth Kingdom world blocks.

    python build_scripts/earth/generate_earth_world_block_textures.py

Writes to src/main/resources/assets/avatarbending/textures/block/:
  earthbent_gate.png              -- the gate slab face (all six faces). Seamless: a 5x9 gate is
                                     one stone, so no mortar grid; faint vertical draw-marks from
                                     being pulled up out of the ground.
  chute_lift_pad_top.png          -- stone bricks with an Earth Kingdom green chevron pointing
                                     north (texture up); the blockstate rotates it to FACING.
  earth_awakening_stone_top.png   -- smooth stone carved with the Earth Kingdom emblem (a square
                                     inscribed with a circle around a much smaller square).
  earth_awakening_stone_side.png  -- smooth stone with a carved band.
Deterministic (hash noise, no RNG) so re-running never dirties git.
"""
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending', 'textures', 'block')

EK_GREEN = (0x4E, 0x8A, 0x3A, 255)
EK_GREEN_DARK = (0x2F, 0x5A, 0x24, 255)
GROOVE = (0x5C, 0x5A, 0x55, 255)


def noise(x, y, salt=0):
    h = (x * 73856093) ^ (y * 19349663) ^ (salt * 83492791)
    h &= 0x7FFFFFFF
    h = (h ^ (h >> 13)) * 1274126177 & 0x7FFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0


def grey(level, warm=0):
    level = max(0, min(255, level))
    return (level, max(0, level - warm), max(0, level - 2 * warm), 255)


def earthbent_gate():
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for x in range(16):
        for y in range(16):
            px[x, y] = grey(112 + int(noise(x, y, 1) * 26), warm=3)
    for x in (2, 7, 11):                          # draw-marks, broken so they do not read as seams
        for y in range(16):
            if noise(x, y, 2) < 0.65:
                r, g, b, a = px[x, y]
                px[x, y] = (r - 16, g - 16, b - 16, a)
    img.save(os.path.join(OUT, 'earthbent_gate.png'))


def chute_lift_pad_top():
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for x in range(16):
        for y in range(16):
            mortar = y in (0, 8) or (x == 0 and y < 8) or (x == 8 and y >= 8)
            px[x, y] = grey(88, 2) if mortar else grey(122 + int(noise(x, y, 3) * 16), 2)
    # chevron pointing to texture-up (north): the uphill direction
    for i in range(6):
        for t in range(2):
            y = 5 + i + t
            for x in (7 - i, 8 + i):
                if 0 <= x < 16 and y < 16:
                    px[x, y] = EK_GREEN if t == 0 else EK_GREEN_DARK
    img.save(os.path.join(OUT, 'chute_lift_pad_top.png'))


def earth_awakening_stone_top():
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for x in range(16):
        for y in range(16):
            px[x, y] = grey(160 + int(noise(x, y, 4) * 12), 1)
    for x in range(16):
        for y in range(16):
            u, v = x - 7.5, y - 7.5
            cheb = max(abs(u), abs(v))
            d = (u * u + v * v) ** 0.5
            if abs(cheb - 6.5) < 0.5 or abs(d - 5.0) < 0.55 or (abs(cheb - 1.5) < 0.5):
                px[x, y] = GROOVE
    img.save(os.path.join(OUT, 'earth_awakening_stone_top.png'))


def earth_awakening_stone_side():
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for x in range(16):
        for y in range(16):
            px[x, y] = grey(152 + int(noise(x, y, 5) * 12), 1)
            if y in (3, 12):
                px[x, y] = GROOVE
    img.save(os.path.join(OUT, 'earth_awakening_stone_side.png'))


def main():
    os.makedirs(OUT, exist_ok=True)
    earthbent_gate()
    chute_lift_pad_top()
    earth_awakening_stone_top()
    earth_awakening_stone_side()
    print('wrote 4 block textures to', OUT)


if __name__ == '__main__':
    main()
```

Run: `python build_scripts/earth/generate_earth_world_block_textures.py` → `wrote 4 block textures to ...`.

`src/main/resources/assets/avatarbending/blockstates/earthbent_gate.json` (both states use the model; an open gate has `RenderShape.INVISIBLE`, but every state still needs a variant or the model loader logs an error):

```json
{
  "variants": {
    "open=false": { "model": "avatarbending:block/earthbent_gate" },
    "open=true": { "model": "avatarbending:block/earthbent_gate" }
  }
}
```

`src/main/resources/assets/avatarbending/models/block/earthbent_gate.json`:

```json
{ "parent": "minecraft:block/cube_all", "textures": { "all": "avatarbending:block/earthbent_gate" } }
```

`src/main/resources/assets/avatarbending/models/item/earthbent_gate.json`:

```json
{ "parent": "avatarbending:block/earthbent_gate" }
```

- [ ] **Step 5: Bendability and lang**

**No tag edit.** P-13 classifies a block NEVER unless it is in `avatarbending:bendable`, and none of this plan's blocks is in it, so the gate, pad and stone are already unbendable. They are deliberately not appended to 3A's `unbendable.json`: 3A's `EarthTagDataTest.everyValueIsVanillaNamespaced` allows only `minecraft:` entries in its tag files (see Cross-plan request 5). The GameTest `gateIsUnbendableAndDropsNothing` pins the classification through 3A's real `EarthBlockTags.of`.

Append to `src/main/resources/assets/avatarbending/lang/en_us.json` (add a comma to the current last entry, insert before the closing `}`):

```json
  "block.avatarbending.earthbent_gate": "Earthbent Gate"
```

- [ ] **Step 6: Run the GameTests — green**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`
Expected: all GameTests pass, including the five `EarthbentGateGameTests` (the total is the baseline plus 3A's plus these five).

- [ ] **Step 7: Prove each gate test can fail**

One at a time — break, run `runGameTestServer`, see the named test red, restore, re-run green:
1. In `onEarthPulse`, change `for (BlockPos p : gate)` to `for (BlockPos p : List.of(pos))` (open only the block hit) → `earthPulseOpensTheWholeGateThenItRecloses` red.
2. Make `obstructed` return `false` unconditionally → `gateStaysOpenWhileSomethingStandsInIt` red.
3. Delete the `isEarthbender` guard → `nonEarthbendersCannotOpenTheGate` red.
4. Set `FLOOD_CAP = 200` → `floodFillStopsAtTheCap` red.
5. Temporarily add `"avatarbending:earthbent_gate"` to 3A's `bendable.json` → `gateIsUnbendableAndDropsNothing` red; remove it; then create a temporary `data/avatarbending/loot_tables/blocks/earthbent_gate.json` dropping the block and remove `.noLootTable()` → red; delete that file and restore.
Record all five in the report.

- [ ] **Step 8: Unit tests still green**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --console=plain`
Expected: BUILD SUCCESSFUL (ClientBoundaryTest included).

- [ ] **Step 9: Swatch render — look at the texture in place**

Create `build_scripts/earth/generate_earth_block_swatch.py` (review only — writes under `build/`, never shipped):

```python
"""Review-only swatch of Plan 3C's blocks: a 5 x 4 gate in a wall, and (as Tasks 3 and 4 add them
to SWATCH) a chute pad under a rail and the awakening stone set in paving.

    python build_scripts/earth/generate_earth_block_swatch.py
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from earth_nbt import REVIEW, fill, put, rail, write_structure

SWATCH = ['gate']          # Task 3 appends 'pad', Task 4 appends 'stone'


def main():
    b = {}
    fill(b, 0, 0, 0, 12, 0, 6, 'minecraft:polished_andesite')
    if 'gate' in SWATCH:
        fill(b, 0, 1, 1, 6, 5, 2, 'minecraft:stone_bricks')
        fill(b, 1, 1, 1, 5, 4, 2, 'avatarbending:earthbent_gate', {'open': 'false'})
    if 'pad' in SWATCH:
        for x in range(8, 12):
            put(b, (x, 0, 3), 'avatarbending:chute_lift_pad', {'facing': 'east'})
            rail(b, (x, 1, 3), 'east_west')
    if 'stone' in SWATCH:
        put(b, (9, 0, 5), 'avatarbending:earth_awakening_stone')
    write_structure('earth_blocks_swatch', b, out_dir=REVIEW)


if __name__ == '__main__':
    main()
```

```bash
python build_scripts/earth/generate_earth_block_swatch.py
python .claude/skills/rendering-minecraft-structures/textured/export_assets.py build/earth_review/earth_blocks_swatch.nbt \
  --jar C:/Users/alonl/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar \
  --mod src/main/resources/assets/avatarbending
python build_scripts/render_textured.py earth_blocks_swatch.nbt --out .superpowers/sdd/phase-3/renders --dist 24 --suffix _task2
```

Expected `(ok)` and no `MISSING TEXTURES`. Read `.superpowers/sdd/phase-3/renders/earth_blocks_swatch_task2.png` and write what you see: the 5x4 gate must read as one continuous stone slab (no brick grid, no visible tile seams) set into a stone-brick wall, distinctly not stone bricks. If it reads as a grid, soften the draw-marks in `earthbent_gate()` and regenerate.

- [ ] **Step 10: Commit**

```bash
git add src/main/java/com/avatarbending/registry/EarthBlocks.java src/main/java/com/avatarbending/registry/EarthItems.java \
        src/main/java/com/avatarbending/block/earth/EarthbenderCheck.java src/main/java/com/avatarbending/block/earth/EarthbentGateBlock.java \
        src/main/java/com/avatarbending/AvatarBending.java \
        src/main/java/com/avatarbending/gametest/earth/EarthWorldTestSupport.java src/main/java/com/avatarbending/gametest/earth/EarthbentGateGameTests.java \
        build_scripts/earth/generate_earth_world_block_textures.py build_scripts/earth/generate_earth_block_swatch.py \
        src/main/resources/assets/avatarbending/textures/block/earthbent_gate.png \
        src/main/resources/assets/avatarbending/textures/block/chute_lift_pad_top.png \
        src/main/resources/assets/avatarbending/textures/block/earth_awakening_stone_top.png \
        src/main/resources/assets/avatarbending/textures/block/earth_awakening_stone_side.png \
        src/main/resources/assets/avatarbending/blockstates/earthbent_gate.json \
        src/main/resources/assets/avatarbending/models/block/earthbent_gate.json \
        src/main/resources/assets/avatarbending/models/item/earthbent_gate.json \
        src/main/resources/assets/avatarbending/lang/en_us.json
git commit -m "feat(earth): add earthbent gates opened by earth pulses (P-19)

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 3: The chute lift pad and the lift tracker

Canon (earth spec 4, *Omashu delivery system*): slides and chutes carrying mail and parcels, "driven up by earthbending and down by gravity, with loading points that also operate by earthbending, and open carts that people have been known to ride"; "a Rock Column or Earth Wave at a marked loading pad drives the cart up a segment. Non-benders can only ride down." P-19: `ChuteLiftPadBlock` (an `EarthPulseReceiver`) under a rail launches a minecart uphill.

Design notes (verified, see API table):
- Earth abilities aim with `Targeting.lookBlock`, a `ClipContext.Block.COLLIDER` clip. Rails have no collision shape, so an ability aimed at the rail passes through it and strikes the pad beneath — the pad is exactly where the pulse lands.
- Only `RAISE` (Rock Column) and `WAVE` (Earth Wave) pulses lift, per the spec sentence above.
- A launched cart must stop at the **next** loading point, not roll back down: minecart physics alone cannot do that (a ridden cart keeps 99.7% of its speed per tick, `AbstractMinecart.applyNaturalSlowdown`), so `ChuteLiftTracker` remembers launched carts and parks one (zero velocity, snapped to the rail centre) the first time it is over a pad at least `MIN_AGE_TICKS` after launch. Carts nobody launched — gravity riders going down — are never touched.
- `LAUNCH_SPEED = 1.5`: rail movement is clamped to `getMaxSpeedWithRail()` (0.4 blocks/tick on plain rail), so the cart climbs at the rail cap while its stored speed bleeds off; 1.5 comfortably clears one Omashu leg (12 cells, 6 rise) ridden or empty.

**Files:**
- Create: `src/main/java/com/avatarbending/block/earth/ChuteLiftPadBlock.java`
- Create: `src/main/java/com/avatarbending/world/earth/ChuteLiftTracker.java`
- Modify: `src/main/java/com/avatarbending/registry/EarthBlocks.java`, `src/main/java/com/avatarbending/registry/EarthItems.java`
- Create: `src/main/resources/assets/avatarbending/blockstates/chute_lift_pad.json`, `models/block/chute_lift_pad.json`, `models/item/chute_lift_pad.json`
- Create: `src/main/resources/data/avatarbending/loot_tables/blocks/chute_lift_pad.json`
- Modify: `src/main/resources/assets/avatarbending/lang/en_us.json`, `build_scripts/earth/generate_earth_block_swatch.py`
- Create: `src/main/java/com/avatarbending/gametest/earth/ChuteLiftPadGameTests.java`

**Interfaces:**
- Consumes: 3A `EarthPulseReceiver`, `EarthPulseKind`, `EarthPulses.deliver`; Task 2 `EarthbenderCheck`, `EarthWorldTestSupport`; Forge `IForgeAbstractMinecart.getCurrentRailPosition()`.
- Produces: `EarthBlocks.CHUTE_LIFT_PAD` (`RegistryObject<ChuteLiftPadBlock>`, id `avatarbending:chute_lift_pad`); `EarthItems.CHUTE_LIFT_PAD_ITEM`; `ChuteLiftPadBlock.FACING` (`DirectionProperty`, horizontal, = the uphill direction), `LAUNCH_SPEED = 1.5D`; `ChuteLiftTracker.track(ServerLevel, AbstractMinecart)`, `ChuteLiftTracker.isTracked(AbstractMinecart)`, `MIN_AGE_TICKS = 4`, `MAX_AGE_TICKS = 600`.

- [ ] **Step 1: Write the failing GameTests**

Create `src/main/java/com/avatarbending/gametest/earth/ChuteLiftPadGameTests.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.earth.ChuteLiftPadBlock;
import com.avatarbending.core.Element;
import com.avatarbending.registry.EarthBlocks;
import com.avatarbending.world.earth.ChuteLiftTracker;
import com.avatarbending.world.earth.EarthPulseKind;
import com.avatarbending.world.earth.EarthPulses;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.Minecart;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The Omashu delivery chute's loading points (P-19), on a real ramp with a real minecart ticking
 * through vanilla rail physics, the real pad and the real tracker.
 *
 * <p>Ramp (relative, all at z=5): bottom pad at (1,1) under a flat rail at (1,2); ascending rails
 * at (2,2) and (4,3); flat rail at (3,3); upper pad at (5,3) under a flat rail at (5,4); five more
 * flat rails (6..10, 4); a stop block at (11,4). Without the tracker a launched cart would run on
 * past the upper pad to the stop block -- which is what makes "it parked on the pad" meaningful.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class ChuteLiftPadGameTests {

    private static final BlockPos LOWER_PAD = new BlockPos(1, 1, 5);
    private static final BlockPos LOWER_RAIL = new BlockPos(1, 2, 5);
    private static final BlockPos UPPER_RAIL = new BlockPos(5, 4, 5);

    private ChuteLiftPadGameTests() {}

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void raisePulseLiftsTheCartUphillAndItParksAtTheNextPad(GameTestHelper helper) {
        buildRamp(helper);
        Minecart cart = helper.spawn(EntityType.MINECART, new Vec3(1.5D, 2.0D, 5.5D));
        ServerPlayer bender = EarthWorldTestSupport.player(helper, Element.EARTH);
        helper.runAfterDelay(5, () -> EarthPulses.deliver(helper.getLevel(), helper.absolutePos(LOWER_PAD),
                bender, EarthPulseKind.RAISE));
        helper.runAfterDelay(85, () -> {
            BlockPos at = helper.relativePos(cart.blockPosition());
            helper.assertTrue(at.equals(UPPER_RAIL),
                    "the lifted cart must stop on the next loading point's rail " + UPPER_RAIL + ", is at " + at);
            helper.assertTrue(cart.getDeltaMovement().horizontalDistance() < 0.01D,
                    "the parked cart must be at rest, speed " + cart.getDeltaMovement().horizontalDistance());
            helper.assertFalse(ChuteLiftTracker.isTracked(cart), "a parked cart is no longer tracked");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void strikesAndNonEarthbendersDoNotLift(GameTestHelper helper) {
        buildRamp(helper);
        Minecart cart = helper.spawn(EntityType.MINECART, new Vec3(1.5D, 2.0D, 5.5D));
        ServerLevel level = helper.getLevel();
        BlockPos pad = helper.absolutePos(LOWER_PAD);
        helper.runAfterDelay(5, () -> {
            EarthPulses.deliver(level, pad, EarthWorldTestSupport.player(helper, Element.FIRE), EarthPulseKind.RAISE);
            EarthPulses.deliver(level, pad, EarthWorldTestSupport.player(helper, Element.NONE), EarthPulseKind.WAVE);
            EarthPulses.deliver(level, pad, EarthWorldTestSupport.player(helper, Element.EARTH), EarthPulseKind.STRIKE);
        });
        helper.runAfterDelay(45, () -> {
            helper.assertTrue(helper.relativePos(cart.blockPosition()).equals(LOWER_RAIL),
                    "only an earthbender's RAISE or WAVE pulse may lift a cart");
            helper.assertFalse(ChuteLiftTracker.isTracked(cart), "nothing was launched, nothing is tracked");
            helper.succeed();
        });
    }

    private static void buildRamp(GameTestHelper helper) {
        EarthWorldTestSupport.floor(helper, Blocks.STONE);
        ServerLevel level = helper.getLevel();
        BlockState padEast = EarthBlocks.CHUTE_LIFT_PAD.get().defaultBlockState()
                .setValue(ChuteLiftPadBlock.FACING, Direction.EAST);
        helper.setBlock(new BlockPos(0, 1, 5), Blocks.STONE);           // west stop
        helper.setBlock(new BlockPos(0, 2, 5), Blocks.STONE);
        helper.setBlock(LOWER_PAD, padEast);
        helper.setBlock(new BlockPos(2, 1, 5), Blocks.STONE);
        for (int y = 1; y <= 2; y++) {
            helper.setBlock(new BlockPos(3, y, 5), Blocks.STONE);
            helper.setBlock(new BlockPos(4, y, 5), Blocks.STONE);
            helper.setBlock(new BlockPos(5, y, 5), Blocks.STONE);
        }
        helper.setBlock(new BlockPos(5, 3, 5), padEast);                // upper pad
        for (int x = 6; x <= 10; x++) {
            for (int y = 1; y <= 3; y++) helper.setBlock(new BlockPos(x, y, 5), Blocks.STONE);
        }
        for (int y = 1; y <= 4; y++) helper.setBlock(new BlockPos(11, y, 5), Blocks.STONE);   // east stop

        Map<BlockPos, RailShape> rails = new LinkedHashMap<>();
        rails.put(LOWER_RAIL, RailShape.EAST_WEST);
        rails.put(new BlockPos(2, 2, 5), RailShape.ASCENDING_EAST);
        rails.put(new BlockPos(3, 3, 5), RailShape.EAST_WEST);
        rails.put(new BlockPos(4, 3, 5), RailShape.ASCENDING_EAST);
        for (int x = 5; x <= 10; x++) rails.put(new BlockPos(x, 4, 5), RailShape.EAST_WEST);
        // Two passes. Placing a rail over air runs BaseRailBlock.onPlace, which re-shapes it against
        // its neighbours; re-setting the same block skips that (onPlace returns early when the old
        // state is the same block -- verified with javap), so pass two pins the intended shapes.
        // Flag UPDATE_CLIENTS: no neighbour updates.
        for (int pass = 0; pass < 2; pass++) {
            for (Map.Entry<BlockPos, RailShape> e : rails.entrySet()) {
                level.setBlock(helper.absolutePos(e.getKey()),
                        Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, e.getValue()), Block.UPDATE_CLIENTS);
            }
        }
        for (Map.Entry<BlockPos, RailShape> e : rails.entrySet()) {
            helper.assertTrue(helper.getBlockState(e.getKey()).getValue(RailBlock.SHAPE) == e.getValue(),
                    "setup: rail at " + e.getKey() + " is not " + e.getValue());
        }
    }
}
```

- [ ] **Step 2: Run — red (compile)**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`
Expected: FAILED, `cannot find symbol` `ChuteLiftPadBlock` / `ChuteLiftTracker` / `EarthBlocks.CHUTE_LIFT_PAD`.

- [ ] **Step 3: Implement the pad and the tracker**

`src/main/java/com/avatarbending/block/earth/ChuteLiftPadBlock.java`:

```java
package com.avatarbending.block.earth;

import com.avatarbending.world.earth.ChuteLiftTracker;
import com.avatarbending.world.earth.EarthPulseKind;
import com.avatarbending.world.earth.EarthPulseReceiver;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * A loading point of the Omashu delivery chute (earth spec 4; wiki *Omashu delivery system*):
 * "driven up by earthbending and down by gravity, with loading points that also operate by
 * earthbending". It sits under a straight rail; {@link #FACING} is the uphill direction.
 *
 * <p>P-19: an earthbender's RAISE (Rock Column) or WAVE (Earth Wave) pulse on the pad launches
 * every minecart on the rail above it uphill at {@link #LAUNCH_SPEED}, and hands it to
 * {@link ChuteLiftTracker}, which parks it at the next loading point. Downhill needs nothing --
 * gravity on the ascending rails -- so non-benders can ride down but never up, as canon says.
 * Launching is a mechanism, not a terrain edit (no journal, no Forge place/break event).
 */
@SuppressWarnings("deprecation")
public class ChuteLiftPadBlock extends Block implements EarthPulseReceiver {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final double LAUNCH_SPEED = 1.5D;

    public ChuteLiftPadBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** Placed by hand, the pad points the way the player is looking: that way is uphill. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    /** Structure templates are rotated by the jigsaw placer; FACING must turn with them. */
    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public void onEarthPulse(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer bender,
                             EarthPulseKind kind) {
        if (!EarthbenderCheck.isEarthbender(bender)) return;
        if (kind != EarthPulseKind.RAISE && kind != EarthPulseKind.WAVE) return;
        BlockPos railPos = pos.above();
        if (!BaseRailBlock.isRail(level.getBlockState(railPos))) return;
        Direction uphill = state.getValue(FACING);
        List<AbstractMinecart> carts = level.getEntitiesOfClass(AbstractMinecart.class,
                new AABB(railPos).inflate(0.25D), Entity::isAlive);
        for (AbstractMinecart cart : carts) {
            cart.setDeltaMovement(uphill.getStepX() * LAUNCH_SPEED, 0.0D, uphill.getStepZ() * LAUNCH_SPEED);
            ChuteLiftTracker.track(level, cart);
        }
        if (!carts.isEmpty()) {
            level.playSound(null, pos, SoundEvents.RAVAGER_STEP, SoundSource.BLOCKS, 1.0F, 0.7F);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                    pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, 12, 0.4D, 0.1D, 0.4D, 0.08D);
        }
    }
}
```

`src/main/java/com/avatarbending/world/earth/ChuteLiftTracker.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.earth.ChuteLiftPadBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Carries a cart launched by a {@link ChuteLiftPadBlock} "up a segment" (earth spec 4) and no
 * further: the first time a launched cart is over any chute pad at least {@link #MIN_AGE_TICKS}
 * after its launch, it is stopped there and forgotten. That is the next loading point on the way
 * up -- or, if the pulse was too weak and the cart rolled back, the one it started from, which is
 * also safe. Carts never launched (gravity riders going down) are never touched. Entries expire
 * after {@link #MAX_AGE_TICKS} or when the cart is gone. Server-side only; nothing persists.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class ChuteLiftTracker {
    public static final int MIN_AGE_TICKS = 4;
    public static final int MAX_AGE_TICKS = 600;

    private record Launch(ResourceKey<Level> dimension, long launchTick) {}

    private static final Map<UUID, Launch> LAUNCHES = new HashMap<>();

    private ChuteLiftTracker() {}

    public static void track(ServerLevel level, AbstractMinecart cart) {
        LAUNCHES.put(cart.getUUID(), new Launch(level.dimension(), level.getGameTime()));
    }

    public static boolean isTracked(AbstractMinecart cart) {
        return LAUNCHES.containsKey(cart.getUUID());
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || LAUNCHES.isEmpty()) return;
        if (event.level instanceof ServerLevel level) tick(level);
    }

    static void tick(ServerLevel level) {
        Iterator<Map.Entry<UUID, Launch>> it = LAUNCHES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Launch> entry = it.next();
            Launch launch = entry.getValue();
            if (!launch.dimension().equals(level.dimension())) continue;
            long age = level.getGameTime() - launch.launchTick();
            Entity entity = level.getEntity(entry.getKey());
            if (!(entity instanceof AbstractMinecart cart) || !cart.isAlive() || age > MAX_AGE_TICKS) {
                it.remove();
                continue;
            }
            if (age < MIN_AGE_TICKS) continue;
            BlockPos rail = cart.getCurrentRailPosition();
            if (BaseRailBlock.isRail(level.getBlockState(rail))
                    && level.getBlockState(rail.below()).getBlock() instanceof ChuteLiftPadBlock) {
                cart.setDeltaMovement(Vec3.ZERO);
                cart.setPos(rail.getX() + 0.5D, cart.getY(), rail.getZ() + 0.5D);
                it.remove();
            }
        }
    }
}
```

Append to `EarthBlocks.java` (add `import com.avatarbending.block.earth.ChuteLiftPadBlock;`):

```java
    /** A loading point of the Omashu delivery chute (P-19). Breakable; drops itself. */
    public static final RegistryObject<ChuteLiftPadBlock> CHUTE_LIFT_PAD = BLOCKS.register(
            "chute_lift_pad", () -> new ChuteLiftPadBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .instrument(NoteBlockInstrument.BASEDRUM)
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.STONE)));
```

Append to `EarthItems.java`:

```java
    public static final RegistryObject<Item> CHUTE_LIFT_PAD_ITEM = ITEMS.register("chute_lift_pad",
            () -> new BlockItem(EarthBlocks.CHUTE_LIFT_PAD.get(), new Item.Properties()));
```

- [ ] **Step 4: Assets, loot, lang**

`assets/avatarbending/blockstates/chute_lift_pad.json` (texture-up of the chevron is north; `y` turns it to FACING):

```json
{
  "variants": {
    "facing=north": { "model": "avatarbending:block/chute_lift_pad" },
    "facing=east": { "model": "avatarbending:block/chute_lift_pad", "y": 90 },
    "facing=south": { "model": "avatarbending:block/chute_lift_pad", "y": 180 },
    "facing=west": { "model": "avatarbending:block/chute_lift_pad", "y": 270 }
  }
}
```

`assets/avatarbending/models/block/chute_lift_pad.json`:

```json
{
  "parent": "minecraft:block/cube_bottom_top",
  "textures": {
    "top": "avatarbending:block/chute_lift_pad_top",
    "side": "minecraft:block/stone_bricks",
    "bottom": "minecraft:block/stone_bricks"
  }
}
```

`assets/avatarbending/models/item/chute_lift_pad.json`:

```json
{ "parent": "avatarbending:block/chute_lift_pad" }
```

`data/avatarbending/loot_tables/blocks/chute_lift_pad.json`:

```json
{
  "type": "minecraft:block",
  "pools": [
    {
      "rolls": 1,
      "entries": [ { "type": "minecraft:item", "name": "avatarbending:chute_lift_pad" } ],
      "conditions": [ { "condition": "minecraft:survives_explosion" } ]
    }
  ]
}
```

Append to `en_us.json`: `"block.avatarbending.chute_lift_pad": "Chute Lift Pad"`.

In `build_scripts/earth/generate_earth_block_swatch.py` change `SWATCH = ['gate']` to `SWATCH = ['gate', 'pad']`.

- [ ] **Step 5: Run — green**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`
Expected: all GameTests pass, including both `ChuteLiftPadGameTests`.

- [ ] **Step 6: Prove the tests can fail**

1. In `ChuteLiftTracker.tick`, comment out the `cart.setDeltaMovement(Vec3.ZERO)` / `setPos` / `it.remove()` block → `raisePulseLiftsTheCartUphillAndItParksAtTheNextPad` red (the cart runs on to the stop block at x=10).
2. Set `LAUNCH_SPEED = 0.05D` → same test red (the cart never reaches the upper pad).
3. Remove the `kind` check → `strikesAndNonEarthbendersDoNotLift` red. Restore; remove the `isEarthbender` check → red.
Restore everything; re-run green. Record all four.

- [ ] **Step 7: Swatch render**

```bash
python build_scripts/earth/generate_earth_block_swatch.py
python .claude/skills/rendering-minecraft-structures/textured/export_assets.py build/earth_review/earth_blocks_swatch.nbt \
  --jar C:/Users/alonl/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar \
  --mod src/main/resources/assets/avatarbending
python build_scripts/render_textured.py earth_blocks_swatch.nbt --out .superpowers/sdd/phase-3/renders --dist 24 --pitch 0.9 --suffix _task3
```

Read `earth_blocks_swatch_task3.png`. Describe: four pads in a row under east-west rails; the green chevrons must all point **east, along the rail** (FACING east). If they point north/south, the texture's chevron is drawn on the wrong axis — rotate the drawing in `chute_lift_pad_top()` by 90° and regenerate.

- [ ] **Step 8: Commit**

```bash
git add src/main/java/com/avatarbending/block/earth/ChuteLiftPadBlock.java src/main/java/com/avatarbending/world/earth/ChuteLiftTracker.java \
        src/main/java/com/avatarbending/registry/EarthBlocks.java src/main/java/com/avatarbending/registry/EarthItems.java \
        src/main/java/com/avatarbending/gametest/earth/ChuteLiftPadGameTests.java \
        src/main/resources/assets/avatarbending/blockstates/chute_lift_pad.json \
        src/main/resources/assets/avatarbending/models/block/chute_lift_pad.json \
        src/main/resources/assets/avatarbending/models/item/chute_lift_pad.json \
        src/main/resources/data/avatarbending/loot_tables/blocks/chute_lift_pad.json \
        src/main/resources/assets/avatarbending/lang/en_us.json build_scripts/earth/generate_earth_block_swatch.py
git commit -m "feat(earth): add Omashu chute lift pads and the lift tracker (P-19)

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 4: The awakening stone — the earth awakening trial

Master spec 8: the Earth awakening trial is at "the earthbending academy courtyard". Canon names Master Yu's academy, not a ceremony (P-20, declared deviation — same shape as 1E's brazier). The rule is built from the earth spec's own canon: **bare feet** ("bending soldiers are often barefoot in order to fully utilise their earthbending") and **stillness** (neutral jing, "waiting and listening"): a non-bender who stands on the stone barefoot and still for 10 seconds (200 ticks) awakens as a Novice earthbender.

**Files:**
- Create: `src/main/java/com/avatarbending/core/earth/AwakeningVigil.java`
- Create: `src/test/java/com/avatarbending/core/earth/AwakeningVigilTest.java`
- Create: `src/main/java/com/avatarbending/block/earth/EarthAwakeningStoneBlock.java`
- Create: `src/main/java/com/avatarbending/world/earth/EarthAwakening.java`
- Modify: `EarthBlocks.java`, `EarthItems.java`, `en_us.json`, `build_scripts/earth/generate_earth_block_swatch.py`
- Create: `assets/avatarbending/blockstates/earth_awakening_stone.json`, `models/block/earth_awakening_stone.json`, `models/item/earth_awakening_stone.json`
- Create: `src/main/java/com/avatarbending/gametest/earth/EarthAwakeningGameTests.java`

**Interfaces:**
- Consumes: `BenderData`, `BenderState.awaken(Element)`, `BenderState.setTier(MasteryTier)`, `BenderCapability.sync(ServerPlayer)`, Task 2 `EarthWorldTestSupport`.
- Produces: `core.earth.AwakeningVigil` — `enum Outcome { IDLE, VIGIL, AWAKENED }`, `REQUIRED_TICKS = 200`, `Outcome tick(boolean nonBender, boolean onStone, boolean barefoot, boolean still)`, `int ticks()`, `float progress()`; `EarthBlocks.EARTH_AWAKENING_STONE` (`RegistryObject<EarthAwakeningStoneBlock>`, id `avatarbending:earth_awakening_stone`); `EarthItems.EARTH_AWAKENING_STONE_ITEM`; `world.earth.EarthAwakening.tickPlayer(ServerPlayer)` → `AwakeningVigil.Outcome`, `STILL_EPSILON_SQ = 1.0E-4`.

- [ ] **Step 1: Write the failing unit test**

`src/test/java/com/avatarbending/core/earth/AwakeningVigilTest.java`:

```java
package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AwakeningVigilTest {

    private static AwakeningVigil.Outcome run(AwakeningVigil v, int ticks) {
        AwakeningVigil.Outcome last = AwakeningVigil.Outcome.IDLE;
        for (int i = 0; i < ticks; i++) last = v.tick(true, true, true, true);
        return last;
    }

    @Test
    void awakensOnExactlyTheRequiredTick() {
        AwakeningVigil v = new AwakeningVigil();
        assertEquals(AwakeningVigil.Outcome.VIGIL, run(v, AwakeningVigil.REQUIRED_TICKS - 1));
        assertEquals(AwakeningVigil.REQUIRED_TICKS - 1, v.ticks());
        assertEquals(AwakeningVigil.Outcome.AWAKENED, v.tick(true, true, true, true));
        assertEquals(0, v.ticks(), "the vigil resets after it fires");
    }

    @Test
    void bootsResetTheVigil() {
        AwakeningVigil v = new AwakeningVigil();
        run(v, 150);
        assertEquals(AwakeningVigil.Outcome.IDLE, v.tick(true, true, false, true));
        assertEquals(0, v.ticks());
        assertEquals(AwakeningVigil.Outcome.VIGIL, run(v, AwakeningVigil.REQUIRED_TICKS - 1));
    }

    @Test
    void movingResetsTheVigil() {
        AwakeningVigil v = new AwakeningVigil();
        run(v, 150);
        assertEquals(AwakeningVigil.Outcome.IDLE, v.tick(true, true, true, false));
        assertEquals(0, v.ticks());
    }

    @Test
    void steppingOffTheStoneResetsTheVigil() {
        AwakeningVigil v = new AwakeningVigil();
        run(v, 150);
        assertEquals(AwakeningVigil.Outcome.IDLE, v.tick(true, false, true, true));
        assertEquals(0, v.ticks());
    }

    @Test
    void benderNeverStartsAVigil() {
        AwakeningVigil v = new AwakeningVigil();
        for (int i = 0; i < 1000; i++) {
            assertEquals(AwakeningVigil.Outcome.IDLE, v.tick(false, true, true, true));
        }
        assertEquals(0, v.ticks());
    }

    @Test
    void progressIsTheFractionOfTheVigil() {
        AwakeningVigil v = new AwakeningVigil();
        run(v, AwakeningVigil.REQUIRED_TICKS / 2);
        assertEquals(0.5F, v.progress(), 1.0E-6F);
    }
}
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --console=plain`
Expected: FAILED — `AwakeningVigil` does not exist.

- [ ] **Step 2: Implement `AwakeningVigil` (pure)**

`src/main/java/com/avatarbending/core/earth/AwakeningVigil.java`:

```java
package com.avatarbending.core.earth;

/**
 * The earth awakening rule, Minecraft-free (P-20). A non-bender standing on the academy's
 * awakening stone, barefoot and still, for {@link #REQUIRED_TICKS} consecutive ticks awakens.
 * Canon inputs (earth spec 1 and 3): bare feet let an earthbender feel the earth; neutral jing is
 * waiting and listening. Any broken condition restarts the count.
 */
public final class AwakeningVigil {
    public enum Outcome { IDLE, VIGIL, AWAKENED }

    /** Ten seconds at 20 ticks per second. */
    public static final int REQUIRED_TICKS = 200;

    private int ticks;

    public Outcome tick(boolean nonBender, boolean onStone, boolean barefoot, boolean still) {
        if (!(nonBender && onStone && barefoot && still)) {
            ticks = 0;
            return Outcome.IDLE;
        }
        ticks++;
        if (ticks >= REQUIRED_TICKS) {
            ticks = 0;
            return Outcome.AWAKENED;
        }
        return Outcome.VIGIL;
    }

    public int ticks() {
        return ticks;
    }

    public float progress() {
        return ticks / (float) REQUIRED_TICKS;
    }
}
```

Run unit tests. Expected: BUILD SUCCESSFUL. Prove it can fail: change `ticks >= REQUIRED_TICKS` to `ticks > REQUIRED_TICKS` → `awakensOnExactlyTheRequiredTick` red; restore → green.

- [ ] **Step 3: Write the failing GameTests**

`src/main/java/com/avatarbending/gametest/earth/EarthAwakeningGameTests.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.AwakeningVigil;
import com.avatarbending.registry.EarthBlocks;
import com.avatarbending.world.earth.EarthAwakening;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * The earth awakening trial (P-20) through the real {@link EarthAwakening#tickPlayer} -- the exact
 * method the PlayerTickEvent handler calls -- against a real ServerPlayer on a real stone. A
 * detached test player is not ticked by the server, so each call below is one server tick. The
 * first call only records the player's position (there is nothing to compare "still" against),
 * so awakening lands on call REQUIRED_TICKS + 1.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthAwakeningGameTests {

    private EarthAwakeningGameTests() {}

    @GameTest(template = "empty")
    public static void barefootStillNonBenderAwakensAfterTenSeconds(GameTestHelper helper) {
        ServerPlayer player = standOnStone(helper, Element.NONE);
        BenderState state = EarthWorldTestSupport.data(player).state();
        for (int i = 0; i < AwakeningVigil.REQUIRED_TICKS; i++) EarthAwakening.tickPlayer(player);
        helper.assertTrue(state.getElement() == Element.NONE,
                "must not awaken one tick early (the first tick only records the position)");
        AwakeningVigil.Outcome last = EarthAwakening.tickPlayer(player);
        helper.assertTrue(last == AwakeningVigil.Outcome.AWAKENED, "expected AWAKENED, got " + last);
        helper.assertTrue(state.getElement() == Element.EARTH, "the stone must awaken an earthbender");
        helper.assertTrue(state.getTier() == MasteryTier.NOVICE, "a new earthbender starts at Novice");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bootsPreventAwakening(GameTestHelper helper) {
        ServerPlayer player = standOnStone(helper, Element.NONE);
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
        for (int i = 0; i < 3 * AwakeningVigil.REQUIRED_TICKS; i++) EarthAwakening.tickPlayer(player);
        helper.assertTrue(EarthWorldTestSupport.data(player).state().getElement() == Element.NONE,
                "the earth must be felt barefoot: boots never awaken");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void movingRestartsTheVigil(GameTestHelper helper) {
        ServerPlayer player = standOnStone(helper, Element.NONE);
        BenderState state = EarthWorldTestSupport.data(player).state();
        for (int i = 0; i < 150; i++) EarthAwakening.tickPlayer(player);
        player.moveTo(player.getX() + 0.3D, player.getY(), player.getZ());      // still on the stone
        EarthAwakening.tickPlayer(player);                                       // this tick moved
        for (int i = 0; i < AwakeningVigil.REQUIRED_TICKS - 1; i++) EarthAwakening.tickPlayer(player);
        helper.assertTrue(state.getElement() == Element.NONE,
                "moving must restart the ten seconds (without the reset this would have awakened at 201)");
        EarthAwakening.tickPlayer(player);
        helper.assertTrue(state.getElement() == Element.EARTH, "a full still vigil after moving awakens");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void plainStoneDoesNothing(GameTestHelper helper) {
        EarthWorldTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer player = EarthWorldTestSupport.playerAt(helper, Element.NONE, 2, 1, 2);
        for (int i = 0; i < 3 * AwakeningVigil.REQUIRED_TICKS; i++) EarthAwakening.tickPlayer(player);
        helper.assertTrue(EarthWorldTestSupport.data(player).state().getElement() == Element.NONE,
                "only the awakening stone awakens");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void alreadyBentPlayersAreUntouched(GameTestHelper helper) {
        ServerPlayer player = standOnStone(helper, Element.FIRE);
        BenderState state = EarthWorldTestSupport.data(player).state();
        state.setTier(MasteryTier.ADEPT);
        for (int i = 0; i < 3 * AwakeningVigil.REQUIRED_TICKS; i++) {
            helper.assertTrue(EarthAwakening.tickPlayer(player) == AwakeningVigil.Outcome.IDLE,
                    "a bender never starts a vigil");
        }
        helper.assertTrue(state.getElement() == Element.FIRE && state.getTier() == MasteryTier.ADEPT,
                "an existing bender keeps element and tier");
        helper.succeed();
    }

    private static ServerPlayer standOnStone(GameTestHelper helper, Element element) {
        EarthWorldTestSupport.floor(helper, Blocks.STONE);
        helper.setBlock(new BlockPos(2, 0, 2), EarthBlocks.EARTH_AWAKENING_STONE.get());
        return EarthWorldTestSupport.playerAt(helper, element, 2, 1, 2);
    }
}
```

Run `runGameTestServer`. Expected: compile failure (`EarthAwakening`, `EARTH_AWAKENING_STONE` missing).

- [ ] **Step 4: Implement the stone and the trial**

`src/main/java/com/avatarbending/block/earth/EarthAwakeningStoneBlock.java`:

```java
package com.avatarbending.block.earth;

import net.minecraft.world.level.block.Block;

/**
 * The awakening stone set in the floor of the academy courtyard (master spec 8: the earth
 * awakening trial is "the earthbending academy courtyard"; earth spec 4: Master Yu's academy).
 * A marker: the rule lives in {@link com.avatarbending.world.earth.EarthAwakening} and
 * {@link com.avatarbending.core.earth.AwakeningVigil}. Unbreakable in survival, drops nothing,
 * unbendable (not in {@code avatarbending:bendable}) -- a town's one awakening site cannot be
 * carried off or bent away.
 */
public class EarthAwakeningStoneBlock extends Block {
    public EarthAwakeningStoneBlock(Properties properties) {
        super(properties);
    }
}
```

`src/main/java/com/avatarbending/world/earth/EarthAwakening.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.AwakeningVigil;
import com.avatarbending.registry.EarthBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The earth awakening trial (P-20; master spec 8). A non-bender standing on the academy's
 * {@link com.avatarbending.block.earth.EarthAwakeningStoneBlock} barefoot and still for
 * {@link AwakeningVigil#REQUIRED_TICKS} ticks awakens as a Novice earthbender. Declared
 * deviation: canon names the academy, not a ceremony; the ceremony is built from the earth spec's
 * canon on bare feet and neutral jing. Server-side; per-player state is transient (a relog restarts
 * the ten seconds, which is correct: the vigil is unbroken stillness).
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class EarthAwakening {
    /** A player moving less than 0.01 blocks in a tick counts as still. */
    public static final double STILL_EPSILON_SQ = 1.0E-4D;

    private static final Map<UUID, AwakeningVigil> VIGILS = new HashMap<>();
    private static final Map<UUID, Vec3> LAST_POSITION = new HashMap<>();

    private EarthAwakening() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (event.player instanceof ServerPlayer player) tickPlayer(player);
    }

    /** One server tick of the trial for {@code player}; public so GameTests drive the real path. */
    public static AwakeningVigil.Outcome tickPlayer(ServerPlayer player) {
        UUID id = player.getUUID();
        BenderData data = BenderData.of(player).resolve().orElse(null);
        BlockPos under = player.blockPosition().below();
        boolean nonBender = data != null && !data.state().getElement().isBender();
        boolean onStone = player.level().getBlockState(under).is(EarthBlocks.EARTH_AWAKENING_STONE.get());
        if (!nonBender || !onStone) {
            VIGILS.remove(id);
            LAST_POSITION.remove(id);
            return AwakeningVigil.Outcome.IDLE;
        }
        boolean barefoot = player.getItemBySlot(EquipmentSlot.FEET).isEmpty();
        Vec3 now = player.position();
        Vec3 before = LAST_POSITION.put(id, now);
        boolean still = before != null && before.distanceToSqr(now) < STILL_EPSILON_SQ;
        AwakeningVigil vigil = VIGILS.computeIfAbsent(id, k -> new AwakeningVigil());
        AwakeningVigil.Outcome outcome = vigil.tick(true, true, barefoot, still);
        switch (outcome) {
            case VIGIL -> {
                if (vigil.ticks() % 20 == 1) {
                    int secondsLeft = (AwakeningVigil.REQUIRED_TICKS - vigil.ticks()) / 20 + 1;
                    player.displayClientMessage(
                            Component.translatable("message.avatarbending.awakening_listen", secondsLeft), true);
                }
            }
            case AWAKENED -> awaken(player, data.state(), under);
            case IDLE -> {
                if (!barefoot && player.tickCount % 40 == 0) {
                    player.displayClientMessage(
                            Component.translatable("message.avatarbending.awakening_barefoot"), true);
                }
            }
        }
        return outcome;
    }

    private static void awaken(ServerPlayer player, BenderState state, BlockPos stone) {
        if (!state.awaken(Element.EARTH)) return;
        state.setTier(MasteryTier.NOVICE);
        BenderCapability.sync(player);
        VIGILS.remove(player.getUUID());
        LAST_POSITION.remove(player.getUUID());
        ServerLevel level = player.serverLevel();
        level.playSound(null, stone, SoundEvents.RAVAGER_STEP, SoundSource.PLAYERS, 1.0F, 0.5F);
        level.playSound(null, stone, SoundEvents.STONE_BREAK, SoundSource.PLAYERS, 1.0F, 0.6F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(stone)),
                player.getX(), player.getY(), player.getZ(), 40, 0.6D, 0.1D, 0.6D, 0.15D);
        player.displayClientMessage(Component.translatable("message.avatarbending.awakened_earth"), false);
    }
}
```

Append to `EarthBlocks.java` (add `import com.avatarbending.block.earth.EarthAwakeningStoneBlock;`):

```java
    /** The academy courtyard's awakening stone (P-20). */
    public static final RegistryObject<EarthAwakeningStoneBlock> EARTH_AWAKENING_STONE = BLOCKS.register(
            "earth_awakening_stone", () -> new EarthAwakeningStoneBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .instrument(NoteBlockInstrument.BASEDRUM)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.STONE)
                    .noLootTable()
                    .pushReaction(PushReaction.BLOCK)));
```

Append to `EarthItems.java`:

```java
    public static final RegistryObject<Item> EARTH_AWAKENING_STONE_ITEM = ITEMS.register("earth_awakening_stone",
            () -> new BlockItem(EarthBlocks.EARTH_AWAKENING_STONE.get(), new Item.Properties()));
```

- [ ] **Step 5: Assets and lang**

`assets/avatarbending/blockstates/earth_awakening_stone.json`:

```json
{ "variants": { "": { "model": "avatarbending:block/earth_awakening_stone" } } }
```

`assets/avatarbending/models/block/earth_awakening_stone.json`:

```json
{
  "parent": "minecraft:block/cube_bottom_top",
  "textures": {
    "top": "avatarbending:block/earth_awakening_stone_top",
    "side": "avatarbending:block/earth_awakening_stone_side",
    "bottom": "minecraft:block/smooth_stone"
  }
}
```

`assets/avatarbending/models/item/earth_awakening_stone.json`:

```json
{ "parent": "avatarbending:block/earth_awakening_stone" }
```

Append to `en_us.json`:

```json
  "block.avatarbending.earth_awakening_stone": "Earth Awakening Stone",
  "message.avatarbending.awakening_listen": "Stand still, barefoot. The earth is listening... %s",
  "message.avatarbending.awakening_barefoot": "Take off your boots. The earth must be felt.",
  "message.avatarbending.awakened_earth": "The earth answers. You are an earthbender."
```

In `generate_earth_block_swatch.py`: `SWATCH = ['gate', 'pad', 'stone']`.

- [ ] **Step 6: Run — green, then prove the GameTests can fail**

Run `runGameTestServer`: all pass, including the five `EarthAwakeningGameTests`. Then, one at a time: (1) in `tickPlayer` replace `barefoot` with `true` → `bootsPreventAwakening` red; (2) replace `still` with `before != null` → `movingRestartsTheVigil` red; (3) remove `!nonBender ||` from the guard → `alreadyBentPlayersAreUntouched` red (the vigil runs; `awaken` refuses, but the outcome is no longer IDLE); (4) replace `onStone` with `true` → `plainStoneDoesNothing` red. Restore each; re-run green. Also run `test` (ClientBoundaryTest must stay green: `AwakeningVigil` imports nothing from Minecraft).

- [ ] **Step 7: Swatch render**

Re-run the three swatch commands from Task 3 Step 7 with `--suffix _task4 --pitch 1.0`. Read the PNG; describe: the awakening stone's top must show a carved square, circle and small centre square (the emblem) readable at a glance next to the polished andesite.

- [ ] **Step 8: Commit**

```bash
git add src/main/java/com/avatarbending/core/earth/AwakeningVigil.java src/test/java/com/avatarbending/core/earth/AwakeningVigilTest.java \
        src/main/java/com/avatarbending/block/earth/EarthAwakeningStoneBlock.java src/main/java/com/avatarbending/world/earth/EarthAwakening.java \
        src/main/java/com/avatarbending/registry/EarthBlocks.java src/main/java/com/avatarbending/registry/EarthItems.java \
        src/main/java/com/avatarbending/gametest/earth/EarthAwakeningGameTests.java \
        src/main/resources/assets/avatarbending/blockstates/earth_awakening_stone.json \
        src/main/resources/assets/avatarbending/models/block/earth_awakening_stone.json \
        src/main/resources/assets/avatarbending/models/item/earth_awakening_stone.json \
        src/main/resources/assets/avatarbending/lang/en_us.json build_scripts/earth/generate_earth_block_swatch.py
git commit -m "feat(earth): add the academy awakening stone -- barefoot and still for ten seconds (P-20)

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 5: The 14 earth scrolls and the three loot tables

Earth spec 3: Novice abilities come from "common scrolls", Adept from "rare scrolls", Master abilities are "taught by the master NPC only" (P-5: the badgermoles are that master; Master scrolls are registered for creative / `/give` but never looted). Master spec 8: Novice scrolls from common settlement loot, Adept from rarer structures. So: town chests → Novice; Omashu and Earth Rumble chests → Adept; nothing → Master. Scrolls teach the **family** id (interfaces.md); before Plan 3B registers those abilities, `ScrollItem.use` fails safe (the scroll is not consumed) — expected, not a bug.

**Files:**
- Create: `src/main/java/com/avatarbending/core/earth/EarthScrollFamilies.java`, `src/test/java/com/avatarbending/core/earth/EarthScrollFamiliesTest.java`
- Modify: `src/main/java/com/avatarbending/registry/EarthItems.java`
- Create: `build_scripts/earth/generate_earth_scroll_textures.py` → `assets/avatarbending/textures/item/scroll_<family>.png` (14)
- Create: `assets/avatarbending/models/item/scroll_<family>.json` (14)
- Create: `data/avatarbending/loot_tables/chests/earth_town_novice.json`, `earth_omashu_adept.json`, `earth_rumble_adept.json`
- Create: `src/test/java/com/avatarbending/data/EarthLootTablesTest.java`
- Create: `src/main/java/com/avatarbending/gametest/earth/EarthWorldDataGameTests.java`
- Modify: `en_us.json`

**Interfaces:**
- Consumes: `item.ScrollItem(Item.Properties, String abilityId)`, `ScrollItem.abilityId()`.
- Produces: `core.earth.EarthScrollFamilies` — `List<String> NOVICE, ADEPT, MASTER`, `static List<String> all()`, `static String abilityId(String family)` (`"avatarbending:" + family`), `static String itemPath(String family)` (`"scroll_" + family`); `EarthItems.SCROLLS` — `Map<String, RegistryObject<Item>>` keyed by family, insertion-ordered; loot table ids `avatarbending:chests/earth_town_novice`, `avatarbending:chests/earth_omashu_adept`, `avatarbending:chests/earth_rumble_adept`.

- [ ] **Step 1: Failing unit test for the family list**

`src/test/java/com/avatarbending/core/earth/EarthScrollFamiliesTest.java`:

```java
package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EarthScrollFamiliesTest {

    @Test
    void theFamilyIdsAreExactlyTheFixedInterfaceIds() {
        assertEquals(List.of("earth_fists", "rock_column", "earth_wall", "earth_gauntlet", "earthquake_stomp"),
                EarthScrollFamilies.NOVICE);
        assertEquals(List.of("slab_shackles", "mire", "earth_wave", "rock_gloves", "dust_cloud", "sand_spout"),
                EarthScrollFamilies.ADEPT);
        assertEquals(List.of("seismic_sense", "metalbending", "earth_armor"), EarthScrollFamilies.MASTER);
    }

    @Test
    void fourteenDistinctFamiliesNoLava() {
        Set<String> all = new HashSet<>(EarthScrollFamilies.all());
        assertEquals(14, EarthScrollFamilies.all().size());
        assertEquals(14, all.size(), "tiers must not share a family");
        assertTrue(all.stream().noneMatch(f -> f.contains("lava")), "lavabending is deferred (P-2)");
    }

    @Test
    void idsAreNamespacedAndItemPathsArePrefixed() {
        assertEquals("avatarbending:mire", EarthScrollFamilies.abilityId("mire"));
        assertEquals("scroll_mire", EarthScrollFamilies.itemPath("mire"));
    }
}
```

Run `test` → FAILED (class missing).

- [ ] **Step 2: Implement `EarthScrollFamilies`**

`src/main/java/com/avatarbending/core/earth/EarthScrollFamilies.java`:

```java
package com.avatarbending.core.earth;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The 14 earthbending ability families, by tier (earth spec 3; ids FIXED by
 * .superpowers/sdd/phase-3/interfaces.md, abilities produced by Plan 3B). Lavabending is
 * deferred to Phase 5 (P-2) and has no scroll. Pure: shared by EarthItems and the loot tests.
 */
public final class EarthScrollFamilies {
    /** Common scrolls: Earth Fists, Rock Column, Earth Wall, Earth Gauntlet, Earthquake Stomp. */
    public static final List<String> NOVICE =
            List.of("earth_fists", "rock_column", "earth_wall", "earth_gauntlet", "earthquake_stomp");
    /** Rare scrolls: Slab Shackles, Mire, Earth Wave, Rock Gloves, Dust Cloud, Sand Spout. */
    public static final List<String> ADEPT =
            List.of("slab_shackles", "mire", "earth_wave", "rock_gloves", "dust_cloud", "sand_spout");
    /** Taught by the master only (P-5): registered, never looted. */
    public static final List<String> MASTER = List.of("seismic_sense", "metalbending", "earth_armor");

    private EarthScrollFamilies() {}

    public static List<String> all() {
        List<String> all = new ArrayList<>(NOVICE);
        all.addAll(ADEPT);
        all.addAll(MASTER);
        return Collections.unmodifiableList(all);
    }

    public static String abilityId(String family) {
        return "avatarbending:" + family;
    }

    public static String itemPath(String family) {
        return "scroll_" + family;
    }
}
```

Run `test` → green. Prove: swap `"mire"` and `"earth_wave"` in `ADEPT` → red; restore.

- [ ] **Step 3: Register the scrolls**

In `EarthItems.java` add imports `com.avatarbending.core.earth.EarthScrollFamilies`, `com.avatarbending.item.ScrollItem`, `java.util.Collections`, `java.util.LinkedHashMap`, `java.util.Map`, and append (after the block items):

```java
    /** The 14 earth scrolls, keyed by family id, each teaching {@code avatarbending:<family>}. */
    public static final Map<String, RegistryObject<Item>> SCROLLS = registerScrolls();

    private static Map<String, RegistryObject<Item>> registerScrolls() {
        Map<String, RegistryObject<Item>> scrolls = new LinkedHashMap<>();
        for (String family : EarthScrollFamilies.all()) {
            scrolls.put(family, ITEMS.register(EarthScrollFamilies.itemPath(family),
                    () -> new ScrollItem(new Item.Properties().stacksTo(1),
                            EarthScrollFamilies.abilityId(family))));
        }
        return Collections.unmodifiableMap(scrolls);
    }
```

(`ITEMS` is declared first in the class, so it is initialised before `SCROLLS`.)

- [ ] **Step 4: Textures, models, lang**

Create `build_scripts/earth/generate_earth_scroll_textures.py`:

```python
"""16x16 item textures for the 14 earthbending scrolls (Plan 3C).

    python build_scripts/earth/generate_earth_scroll_textures.py

Writes src/main/resources/assets/avatarbending/textures/item/scroll_<family>.png.

Same rolled-parchment silhouette as build_scripts/generate_scroll_fire_fists_texture.py (Plan 1A),
so every element's scrolls read as one family. The band colour encodes tier, and the colours are
the earth spec's own rank code for roof tiles (spec 4): dark green at the bottom (Novice),
vibrant green in the middle (Adept), yellow at the top (Master).
"""
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending', 'textures', 'item')

TRANSPARENT = (0, 0, 0, 0)
PARCHMENT = (0xD8, 0xC9, 0xA3, 255)
PARCHMENT_SHADE = (0xC4, 0xB3, 0x88, 255)
OUTLINE = (0x5A, 0x4A, 0x2E, 255)
BAND = {
    'novice': (0x3B, 0x55, 0x2A, 255),   # dark green
    'adept': (0x4E, 0xA0, 0x3C, 255),    # vibrant green
    'master': (0xE0, 0xB8, 0x3A, 255),   # yellow
}

# Family ids are FIXED by .superpowers/sdd/phase-3/interfaces.md (Plan 3B produces the abilities).
FAMILIES = {
    'earth_fists': 'novice', 'rock_column': 'novice', 'earth_wall': 'novice',
    'earth_gauntlet': 'novice', 'earthquake_stomp': 'novice',
    'slab_shackles': 'adept', 'mire': 'adept', 'earth_wave': 'adept', 'rock_gloves': 'adept',
    'dust_cloud': 'adept', 'sand_spout': 'adept',
    'seismic_sense': 'master', 'metalbending': 'master', 'earth_armor': 'master',
}


def scroll(band):
    img = Image.new('RGBA', (16, 16), TRANSPARENT)
    px = img.load()
    for y in range(16):
        for x in range(16):
            d = x - y
            if d < -2 or d > 2:
                continue
            if (x < 2 and y < 2) or (x > 13 and y > 13):
                continue
            if d in (-2, 2):
                color = OUTLINE
            else:
                color = PARCHMENT_SHADE if d == -1 else PARCHMENT
            if 13 <= x + y <= 16 and d not in (-2, 2):
                color = band
            px[x, y] = color
    return img


def main():
    os.makedirs(OUT, exist_ok=True)
    for family, tier in FAMILIES.items():
        scroll(BAND[tier]).save(os.path.join(OUT, 'scroll_%s.png' % family))
    print('wrote %d scroll textures to %s' % (len(FAMILIES), OUT))


if __name__ == '__main__':
    main()
```

Run: `python build_scripts/earth/generate_earth_scroll_textures.py` → `wrote 14 scroll textures to ...`.

Write the 14 item models (identical shape to Plan 1A's `scroll_fire_fists.json`):

```bash
for f in earth_fists rock_column earth_wall earth_gauntlet earthquake_stomp slab_shackles mire earth_wave \
         rock_gloves dust_cloud sand_spout seismic_sense metalbending earth_armor; do
  printf '{\n  "parent": "minecraft:item/generated",\n  "textures": {\n    "layer0": "avatarbending:item/scroll_%s"\n  }\n}\n' "$f" \
    > "src/main/resources/assets/avatarbending/models/item/scroll_$f.json"
done
```

Append to `en_us.json` (item names only — the `ability.avatarbending.<family>` names that `ScrollItem` shows on learning belong to Plan 3B, which registers the abilities; see Cross-plan requests):

```json
  "item.avatarbending.scroll_earth_fists": "Scroll: Earth Fists",
  "item.avatarbending.scroll_rock_column": "Scroll: Rock Column",
  "item.avatarbending.scroll_earth_wall": "Scroll: Earth Wall",
  "item.avatarbending.scroll_earth_gauntlet": "Scroll: Earth Gauntlet",
  "item.avatarbending.scroll_earthquake_stomp": "Scroll: Earthquake Stomp",
  "item.avatarbending.scroll_slab_shackles": "Scroll: Slab Shackles",
  "item.avatarbending.scroll_mire": "Scroll: Mire",
  "item.avatarbending.scroll_earth_wave": "Scroll: Earth Wave",
  "item.avatarbending.scroll_rock_gloves": "Scroll: Rock Gloves",
  "item.avatarbending.scroll_dust_cloud": "Scroll: Dust Cloud",
  "item.avatarbending.scroll_sand_spout": "Scroll: Sand Spout",
  "item.avatarbending.scroll_seismic_sense": "Scroll: Seismic Sense",
  "item.avatarbending.scroll_metalbending": "Scroll: Metalbending",
  "item.avatarbending.scroll_earth_armor": "Scroll: Earth Armor"
```

- [ ] **Step 5: Loot tables**

`src/main/resources/data/avatarbending/loot_tables/chests/earth_town_novice.json` (Novice scrolls; filler from the agrarian belt and the town's stores):

```json
{
  "type": "minecraft:chest",
  "pools": [
    {
      "rolls": { "type": "minecraft:uniform", "min": 1, "max": 2 },
      "entries": [
        { "type": "minecraft:item", "name": "avatarbending:scroll_earth_fists", "weight": 1 },
        { "type": "minecraft:item", "name": "avatarbending:scroll_rock_column", "weight": 1 },
        { "type": "minecraft:item", "name": "avatarbending:scroll_earth_wall", "weight": 1 },
        { "type": "minecraft:item", "name": "avatarbending:scroll_earth_gauntlet", "weight": 1 },
        { "type": "minecraft:item", "name": "avatarbending:scroll_earthquake_stomp", "weight": 1 }
      ]
    },
    {
      "rolls": { "type": "minecraft:uniform", "min": 2, "max": 5 },
      "entries": [
        { "type": "minecraft:item", "name": "minecraft:bread", "weight": 4,
          "functions": [ { "function": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 1, "max": 3 } } ] },
        { "type": "minecraft:item", "name": "minecraft:wheat", "weight": 4,
          "functions": [ { "function": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 2, "max": 6 } } ] },
        { "type": "minecraft:item", "name": "minecraft:potato", "weight": 3,
          "functions": [ { "function": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 1, "max": 4 } } ] },
        { "type": "minecraft:item", "name": "minecraft:iron_nugget", "weight": 2,
          "functions": [ { "function": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 1, "max": 5 } } ] }
      ]
    }
  ]
}
```

`.../chests/earth_omashu_adept.json` (Adept scrolls; filler from Omashu's pottery workshops):

```json
{
  "type": "minecraft:chest",
  "pools": [
    {
      "rolls": { "type": "minecraft:uniform", "min": 1, "max": 2 },
      "entries": [
        { "type": "minecraft:item", "name": "avatarbending:scroll_slab_shackles", "weight": 1 },
        { "type": "minecraft:item", "name": "avatarbending:scroll_mire", "weight": 1 },
        { "type": "minecraft:item", "name": "avatarbending:scroll_earth_wave", "weight": 1 },
        { "type": "minecraft:item", "name": "avatarbending:scroll_rock_gloves", "weight": 1 },
        { "type": "minecraft:item", "name": "avatarbending:scroll_dust_cloud", "weight": 1 },
        { "type": "minecraft:item", "name": "avatarbending:scroll_sand_spout", "weight": 1 }
      ]
    },
    {
      "rolls": { "type": "minecraft:uniform", "min": 2, "max": 4 },
      "entries": [
        { "type": "minecraft:item", "name": "minecraft:clay_ball", "weight": 4,
          "functions": [ { "function": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 2, "max": 8 } } ] },
        { "type": "minecraft:item", "name": "minecraft:brick", "weight": 3,
          "functions": [ { "function": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 1, "max": 4 } } ] },
        { "type": "minecraft:item", "name": "minecraft:flower_pot", "weight": 2 },
        { "type": "minecraft:item", "name": "minecraft:emerald", "weight": 1 }
      ]
    }
  ]
}
```

`.../chests/earth_rumble_adept.json` (Adept scrolls; filler is the tournament's prize money):

```json
{
  "type": "minecraft:chest",
  "pools": [
    {
      "rolls": { "type": "minecraft:uniform", "min": 1, "max": 2 },
      "entries": [
        { "type": "minecraft:item", "name": "avatarbending:scroll_slab_shackles", "weight": 1 },
        { "type": "minecraft:item", "name": "avatarbending:scroll_mire", "weight": 1 },
        { "type": "minecraft:item", "name": "avatarbending:scroll_earth_wave", "weight": 1 },
        { "type": "minecraft:item", "name": "avatarbending:scroll_rock_gloves", "weight": 1 },
        { "type": "minecraft:item", "name": "avatarbending:scroll_dust_cloud", "weight": 1 },
        { "type": "minecraft:item", "name": "avatarbending:scroll_sand_spout", "weight": 1 }
      ]
    },
    {
      "rolls": { "type": "minecraft:uniform", "min": 2, "max": 4 },
      "entries": [
        { "type": "minecraft:item", "name": "minecraft:gold_nugget", "weight": 4,
          "functions": [ { "function": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 3, "max": 12 } } ] },
        { "type": "minecraft:item", "name": "minecraft:gold_ingot", "weight": 1 },
        { "type": "minecraft:item", "name": "minecraft:emerald", "weight": 2 },
        { "type": "minecraft:item", "name": "minecraft:bread", "weight": 2 }
      ]
    }
  ]
}
```

- [ ] **Step 6: JUnit over the data files**

`src/test/java/com/avatarbending/data/EarthLootTablesTest.java`:

```java
package com.avatarbending.data;

import com.avatarbending.core.earth.EarthScrollFamilies;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Scroll loot follows the tier rules (earth spec 3; master spec 8; P-5): town chests carry exactly
 * the Novice scrolls, Omashu and Earth Rumble chests exactly the Adept scrolls, and no earth chest
 * ever carries a Master scroll. Also: every scroll has a model, a texture and a name. Reads the
 * shipped JSON as text (the test's working directory is the project root). Other plans may add
 * non-scroll entries to these tables (Plan 3D's Dai Li items); only scroll entries are checked.
 */
class EarthLootTablesTest {
    private static final Path RES = Paths.get("src", "main", "resources");
    private static final Path CHESTS = RES.resolve(Paths.get("data", "avatarbending", "loot_tables", "chests"));
    private static final Pattern SCROLL = Pattern.compile("\"avatarbending:scroll_([a-z_]+)\"");

    private static Set<String> scrollsIn(String table) throws IOException {
        String json = Files.readString(CHESTS.resolve(table + ".json"), StandardCharsets.UTF_8);
        Set<String> found = new HashSet<>();
        Matcher m = SCROLL.matcher(json);
        while (m.find()) found.add(m.group(1));
        return found;
    }

    @Test
    void townChestsCarryExactlyTheNoviceScrolls() throws IOException {
        assertEquals(new HashSet<>(EarthScrollFamilies.NOVICE), scrollsIn("earth_town_novice"));
    }

    @Test
    void omashuAndEarthRumbleCarryExactlyTheAdeptScrolls() throws IOException {
        assertEquals(new HashSet<>(EarthScrollFamilies.ADEPT), scrollsIn("earth_omashu_adept"));
        assertEquals(new HashSet<>(EarthScrollFamilies.ADEPT), scrollsIn("earth_rumble_adept"));
    }

    @Test
    void noEarthChestEverCarriesAMasterScroll() throws IOException {
        List<Path> tables;
        try (Stream<Path> s = Files.list(CHESTS)) {
            tables = s.filter(p -> p.getFileName().toString().startsWith("earth_")).toList();
        }
        assertTrue(tables.size() >= 3, "expected the three earth chest tables, found " + tables);
        for (Path p : tables) {
            String table = p.getFileName().toString().replace(".json", "");
            for (String master : EarthScrollFamilies.MASTER) {
                assertTrue(!scrollsIn(table).contains(master),
                        table + " must not loot the Master scroll " + master + " (P-5)");
            }
        }
    }

    @Test
    void everyScrollHasAModelATextureAndAName() throws IOException {
        String lang = Files.readString(RES.resolve(Paths.get("assets", "avatarbending", "lang", "en_us.json")),
                StandardCharsets.UTF_8);
        for (String family : EarthScrollFamilies.all()) {
            String item = EarthScrollFamilies.itemPath(family);
            assertTrue(Files.exists(RES.resolve(Paths.get("assets", "avatarbending", "models", "item", item + ".json"))),
                    "missing model for " + item);
            assertTrue(Files.exists(RES.resolve(Paths.get("assets", "avatarbending", "textures", "item", item + ".png"))),
                    "missing texture for " + item);
            assertTrue(lang.contains("\"item.avatarbending." + item + "\""), "missing lang for " + item);
        }
    }
}
```

Run `test` → green. Prove each can fail: (1) add `scroll_seismic_sense` as an entry in `earth_town_novice.json` → `townChestsCarryExactlyTheNoviceScrolls` and `noEarthChestEverCarriesAMasterScroll` red; (2) delete `scroll_mire` from `earth_rumble_adept.json` → the Adept test red; (3) rename `scroll_mire.png` → the assets test red. Restore each.

- [ ] **Step 7: GameTests — the scrolls map to their families, the tables load**

Create `src/main/java/com/avatarbending/gametest/earth/EarthWorldDataGameTests.java` (Tasks 6–8 add one method each and the shared helper below is used by them):

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.EarthScrollFamilies;
import com.avatarbending.item.ScrollItem;
import com.avatarbending.registry.EarthItems;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.storage.loot.LootDataManager;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Plan 3C's data actually loads in a running server: scroll items teach their family, the chest
 * loot tables parse (a table naming an unknown item fails to load and reads back as
 * {@link LootTable#EMPTY}), and every structure's templates, worldgen entries and biome tag exist.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthWorldDataGameTests {
    /** A start piece is placed at its chunk's corner and may be rotated; ChunkGenerator.createReferences
     *  reaches 8 chunks, so no template may exceed 128 blocks across (see the plan's verified limits). */
    private static final int MAX_HORIZONTAL = 128;
    private static final int MAX_VERTICAL = 96;

    private EarthWorldDataGameTests() {}

    @GameTest(template = "empty")
    public static void everyScrollTeachesItsFamily(GameTestHelper helper) {
        helper.assertTrue(EarthItems.SCROLLS.size() == 14, "expected 14 earth scrolls, got " + EarthItems.SCROLLS.size());
        for (Map.Entry<String, RegistryObject<Item>> e : EarthItems.SCROLLS.entrySet()) {
            Item item = e.getValue().get();
            helper.assertTrue(item instanceof ScrollItem, e.getKey() + " is not a ScrollItem");
            helper.assertTrue(((ScrollItem) item).abilityId().equals(EarthScrollFamilies.abilityId(e.getKey())),
                    "scroll_" + e.getKey() + " teaches " + ((ScrollItem) item).abilityId());
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void earthChestLootTablesLoad(GameTestHelper helper) {
        LootDataManager loot = helper.getLevel().getServer().getLootData();
        for (String table : List.of("earth_town_novice", "earth_omashu_adept", "earth_rumble_adept")) {
            LootTable loaded = loot.getLootTable(new ResourceLocation(AvatarBending.MODID, "chests/" + table));
            helper.assertTrue(loaded != LootTable.EMPTY, "loot table failed to load: chests/" + table);
        }
        helper.succeed();
    }

    /** Templates present and non-empty within the verified limits; structure, set and pool
     *  registered; biome tag non-empty. {@code name} is the shared worldgen id (earth_walled_town...). */
    static void assertStructureLoads(GameTestHelper helper, String name, String... templates) {
        for (String t : templates) {
            Optional<StructureTemplate> template = helper.getLevel().getStructureManager()
                    .get(new ResourceLocation(AvatarBending.MODID, t));
            helper.assertTrue(template.isPresent(), "structure template missing: " + t);
            Vec3i size = template.get().getSize();
            helper.assertTrue(size.getX() > 0 && size.getY() > 0 && size.getZ() > 0,
                    "structure template is empty: " + t + " " + size);
            helper.assertTrue(size.getX() <= MAX_HORIZONTAL && size.getZ() <= MAX_HORIZONTAL && size.getY() <= MAX_VERTICAL,
                    "structure template exceeds the verified limits: " + t + " " + size);
        }
        RegistryAccess access = helper.getLevel().registryAccess();
        ResourceLocation id = new ResourceLocation(AvatarBending.MODID, name);
        helper.assertTrue(access.registryOrThrow(Registries.STRUCTURE).containsKey(id), "worldgen/structure missing: " + id);
        helper.assertTrue(access.registryOrThrow(Registries.STRUCTURE_SET).containsKey(id), "worldgen/structure_set missing: " + id);
        helper.assertTrue(access.registryOrThrow(Registries.TEMPLATE_POOL).containsKey(id), "worldgen/template_pool missing: " + id);
        TagKey<Biome> tag = TagKey.create(Registries.BIOME, new ResourceLocation(AvatarBending.MODID, "has_structure/" + name));
        int biomes = access.registryOrThrow(Registries.BIOME).getTag(tag).map(HolderSet.Named::size).orElse(0);
        helper.assertTrue(biomes > 0, "biome tag is empty or missing: " + tag.location());
    }
}
```

Run `runGameTestServer` → all pass. Prove: temporarily change one filler entry in `earth_omashu_adept.json` to `"minecraft:not_an_item"` → `earthChestLootTablesLoad` red (the server log shows the loot table parse error); restore.

- [ ] **Step 8: Commit**

```bash
git add src/main/java/com/avatarbending/core/earth/EarthScrollFamilies.java src/test/java/com/avatarbending/core/earth/EarthScrollFamiliesTest.java \
        src/main/java/com/avatarbending/registry/EarthItems.java build_scripts/earth/generate_earth_scroll_textures.py \
        src/main/resources/assets/avatarbending/textures/item/scroll_*.png src/main/resources/assets/avatarbending/models/item/scroll_*.json \
        src/main/resources/data/avatarbending/loot_tables/chests/earth_town_novice.json \
        src/main/resources/data/avatarbending/loot_tables/chests/earth_omashu_adept.json \
        src/main/resources/data/avatarbending/loot_tables/chests/earth_rumble_adept.json \
        src/test/java/com/avatarbending/data/EarthLootTablesTest.java \
        src/main/java/com/avatarbending/gametest/earth/EarthWorldDataGameTests.java \
        src/main/resources/assets/avatarbending/lang/en_us.json
git status --short   # the scroll_*.png / scroll_*.json globs must match only the 14 earth files plus nothing of fire's
git commit -m "feat(earth): add the 14 earthbending scrolls and Novice/Adept chest loot (P-5)

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

(`scroll_fire_fists.*` is already tracked and unchanged, so the globs add only the earth files; confirm in `git status` before committing.)

---

### Task 6: The Walled Town

Earth spec 4, "Walled Town": stone buildings with wood supports and plaster under tiled sloping roofs; roof colour encodes rank (the spec's own vanilla-block table, carried verbatim into `ek_parts.RANKS`); flagstone streets in wealthy districts, muddy dirt paths in poor ones; a 16-block curtain wall (declared scale deviation) with an **earthbent main gate** of `earthbent_gate` blocks and no door block, a side **postern** for non-benders, **sentry quarters built into the wall**; the Earth Kingdom emblem on the gate, the militia hall and the granary; a **Master Yu-style academy** — a roofless stone courtyard, entrance in front, practice rocks of various sizes — holding the awakening stone; conical straw hats on pegs (3D's item — see Cross-plan requests); Novice scroll loot; an agrarian belt of farmland, no houses, where there is room outside the wall.

Placement: master spec 9 gives Earth "plains, mountains, stone"; the common town takes the plains family (`plains`, `sunflower_plains`, `meadow`), `beard_thin` so the ground is levelled under it, kept 5 chunks clear of vanilla villages (`exclusion_zone`). The agrarian belt is three optional `terrain_matching` jigsaw strips on the west, south and east walls (pool weight 3 : 1 empty), so it hugs the ground and only appears where the jigsaw finds room — the jigsaw's own stand-in for "if the town generates with room outside the wall" (see Deviations).

**Files:**
- Create: `build_scripts/earth/ek_parts.py`, `build_scripts/earth/generate_walled_town.py`
- Create (generated, committed): `src/main/resources/data/avatarbending/structures/earth/walled_town.nbt`, `.../earth/town_farm.nbt`
- Create: `data/avatarbending/worldgen/structure/earth_walled_town.json`, `worldgen/structure_set/earth_walled_town.json`, `worldgen/template_pool/earth_walled_town.json`, `worldgen/template_pool/earth_town_farm.json`, `tags/worldgen/biome/has_structure/earth_walled_town.json`
- Modify: `src/main/java/com/avatarbending/gametest/earth/EarthWorldDataGameTests.java`

**Interfaces:**
- Consumes: Task 1 `earth_nbt`; blocks `avatarbending:earthbent_gate[open=false]`, `avatarbending:earth_awakening_stone`; loot `avatarbending:chests/earth_town_novice`.
- Produces: `ek_parts.RANKS` (`lower`, `middle`, `upper`, `omashu`), `gable_roof(b, x0, z0, x1, z1, y, rank, salt=0)`, `house(b, x0, z0, w, d, rank, door_side, salt, floors=1, y0=0, furnish=True)` → door (x, z), `street(b, x0, z0, x1, z1, rank, y=0, salt=0)`, `lantern_post(b, x, y, z, post=...)`; template ids `avatarbending:earth/walled_town`, `avatarbending:earth/town_farm`; worldgen id `avatarbending:earth_walled_town`; pool `avatarbending:earth_town_farm`; jigsaw names `avatarbending:town_wall` → target `avatarbending:town_farm_back`; `generate_walled_town.HAT_PEGS` (structure-local peg positions for 3D).

- [ ] **Step 1: Write the shared EK parts**

Create `build_scripts/earth/ek_parts.py`:

```python
"""Earth Kingdom building parts shared by the walled town, Omashu and the Gaoling marketplace.

Canon (earth spec 4, from the wiki's *Earth Kingdom* and *Architecture in the World of Avatar*):
buildings in developed areas are stone with wood supports and plaster, under tiled, sloping
roofs; roof tile colour encodes rank -- black or dark green and brown at the bottom, vibrant
green in the middle, yellow at the top; roads are flagstone in wealthy districts and muddy dirt
paths in poor ones. RANKS below is the spec's own vanilla-block table, verbatim.
"""

from earth_nbt import (air, door, fill, fill_tex, lantern, noise, put, slab, stair, tex)

RANKS = {
    # earth spec 4 table, row "Lower"
    'lower': {
        'roof': 'minecraft:deepslate_tile_stairs',       # black tile
        'roof_alt': 'minecraft:spruce_stairs',           # brown
        'roof_slab': 'minecraft:deepslate_tile_slab',
        'moss': 'minecraft:moss_carpet',                  # dark green patches
        'ridge': None,
        'walls': [('minecraft:cobblestone', 3), ('minecraft:mud_bricks', 3),
                  ('minecraft:packed_mud', 2)],
        'posts': 'minecraft:spruce_log',
        'floor': [('minecraft:packed_mud', 2), ('minecraft:coarse_dirt', 1)],
        'street': [('minecraft:coarse_dirt', 3), ('minecraft:packed_mud', 2),
                   ('minecraft:dirt_path', 2)],
        'window': 'minecraft:spruce_trapdoor',
    },
    # row "Middle"
    'middle': {
        'roof': 'minecraft:oxidized_cut_copper_stairs',  # the vibrant green roof
        'roof_alt': 'minecraft:waxed_weathered_cut_copper_stairs',  # eaves
        'roof_slab': 'minecraft:oxidized_cut_copper_slab',
        'moss': None,
        'ridge': None,
        'walls': [('minecraft:stone_bricks', 5), ('minecraft:white_terracotta', 3)],
        'posts': 'minecraft:stripped_spruce_log',
        'floor': [('minecraft:spruce_planks', 1)],
        'street': [('minecraft:stone_bricks', 3), ('minecraft:polished_andesite', 2)],
        'window': 'minecraft:white_stained_glass_pane',
    },
    # row "Upper"
    'upper': {
        'roof': 'minecraft:bamboo_stairs',                # pale gold, the vanilla read for yellow
        'roof_alt': 'minecraft:bamboo_stairs',
        'roof_slab': 'minecraft:bamboo_slab',
        'moss': None,
        'ridge': 'minecraft:gold_block',                  # ridge caps on the grandest compounds
        'walls': [('minecraft:polished_andesite', 3), ('minecraft:smooth_stone', 2)],
        'posts': 'minecraft:chiseled_stone_bricks',
        'floor': [('minecraft:polished_andesite', 1)],
        'street': [('minecraft:polished_andesite', 1)],
        'window': 'minecraft:white_stained_glass_pane',
    },
    # Omashu: "stone, unlike most of the Earth Kingdom, with green tiled roofs" (earth spec 4)
    'omashu': {
        'roof': 'minecraft:oxidized_cut_copper_stairs',
        'roof_alt': 'minecraft:oxidized_cut_copper_stairs',
        'roof_slab': 'minecraft:oxidized_cut_copper_slab',
        'moss': None,
        'ridge': None,
        'walls': [('minecraft:stone_bricks', 4), ('minecraft:andesite', 2),
                  ('minecraft:polished_andesite', 1)],
        'posts': 'minecraft:chiseled_stone_bricks',
        'floor': [('minecraft:polished_andesite', 2), ('minecraft:stone_bricks', 1)],
        'street': [('minecraft:stone_bricks', 3), ('minecraft:polished_andesite', 1)],
        'window': 'minecraft:white_stained_glass_pane',
    },
}


def gable_roof(b, x0, z0, x1, z1, y, rank, salt=0):
    """A tiled gable roof over the footprint x0..x1 / z0..z1, eaves overhanging one block,
    ridge running along the LONGER axis. Stairs face the ridge (their tall side is uphill)."""
    r = RANKS[rank]
    along_x = (x1 - x0) >= (z1 - z0)
    if along_x:
        lo, hi, a0, a1 = z0 - 1, z1 + 1, x0 - 1, x1 + 1
    else:
        lo, hi, a0, a1 = x0 - 1, x1 + 1, z0 - 1, z1 + 1
    layer = 0
    while lo <= hi:
        yy = y + layer
        for a in range(a0, a1 + 1):
            name = r['roof_alt'] if layer == 0 else r['roof']
            if lo == hi:
                pos = (a, yy, lo) if along_x else (lo, yy, a)
                if r['ridge']:
                    put(b, pos, r['ridge'])
                else:
                    slab(b, pos, r['roof_slab'], 'bottom')
                continue
            if along_x:
                stair(b, (a, yy, lo), name, 'south')
                stair(b, (a, yy, hi), name, 'north')
            else:
                stair(b, (lo, yy, a), name, 'east')
                stair(b, (hi, yy, a), name, 'west')
            if r['moss'] and noise(a, yy, lo, salt + 31) < 0.18:
                put(b, (a, yy + 1, lo) if along_x else (lo, yy + 1, a), r['moss'])
        # gable-end infill under this course
        if layer > 0:
            for c in range(lo, hi + 1):
                for end in (a0 + 1, a1 - 1):
                    pos = (end, yy, c) if along_x else (c, yy, end)
                    if pos not in b or b[pos][0] == 'minecraft:air':
                        put(b, pos, tex(r['walls'], pos[0], pos[1], pos[2], salt))
        lo += 1
        hi -= 1
        layer += 1
    return y + layer


def house(b, x0, z0, w, d, rank, door_side, salt, floors=1, y0=0, furnish=True):
    """A rank-coded Earth Kingdom house on floor level y0 (the floor blocks sit AT y0; the
    interior starts at y0+1). Stone/plaster walls with corner posts, a window per long wall,
    a spruce door on door_side, and a hanging lantern. Returns (door_x, door_z)."""
    r = RANKS[rank]
    x1, z1 = x0 + w - 1, z0 + d - 1
    height = 4 * floors
    top = y0 + height
    fill_tex(b, x0, y0, z0, x1, y0, z1, r['floor'], salt)
    for y in range(y0 + 1, top + 1):
        for x in range(x0, x1 + 1):
            for z in (z0, z1):
                put(b, (x, y, z), tex(r['walls'], x, y, z, salt))
        for z in range(z0, z1 + 1):
            for x in (x0, x1):
                put(b, (x, y, z), tex(r['walls'], x, y, z, salt))
    for (cx, cz) in ((x0, z0), (x0, z1), (x1, z0), (x1, z1)):
        fill(b, cx, y0 + 1, cz, cx, top, cz, r['posts'],
             {'axis': 'y'} if r['posts'].endswith('_log') else None)
    air(b, x0 + 1, y0 + 1, z0 + 1, x1 - 1, top, z1 - 1)
    fill(b, x0 + 1, top, z0 + 1, x1 - 1, top, z1 - 1, r['floor'][0][0])  # ceiling
    if floors > 1:
        for f in range(1, floors):
            fill_tex(b, x0 + 1, y0 + 4 * f, z0 + 1, x1 - 1, y0 + 4 * f, z1 - 1, r['floor'], salt + f)
            # a ladder against the west wall, running up through a hole in the upper floor
            for k in range(1, 5):
                put(b, (x0 + 1, y0 + 4 * (f - 1) + k, z0 + 1), 'minecraft:ladder',
                    {'facing': 'east', 'waterlogged': 'false'})
    # windows: one per floor on each long side, mid-wall
    for f in range(floors):
        wy = y0 + 2 + 4 * f
        if w >= d:
            for z in (z0, z1):
                wx = (x0 + x1) // 2 + (1 if door_side in ('north', 'south') else 0)
                _window(b, (wx, wy, z), r['window'], 'north' if z == z0 else 'south')
        else:
            for x in (x0, x1):
                wz = (z0 + z1) // 2 + (1 if door_side in ('east', 'west') else 0)
                _window(b, (x, wy, wz), r['window'], 'west' if x == x0 else 'east')
    # door
    if door_side == 'north':
        dx, dz, facing = (x0 + x1) // 2, z0, 'south'
    elif door_side == 'south':
        dx, dz, facing = (x0 + x1) // 2, z1, 'north'
    elif door_side == 'west':
        dx, dz, facing = x0, (z0 + z1) // 2, 'east'
    else:
        dx, dz, facing = x1, (z0 + z1) // 2, 'west'
    door(b, dx, y0 + 1, dz, facing)
    if furnish:
        lantern(b, ((x0 + x1) // 2, top - 1, (z0 + z1) // 2), hanging=True)
    gable_roof(b, x0, z0, x1, z1, top + 1, rank, salt)
    return dx, dz


def _window(b, pos, block, outward):
    if block.endswith('_trapdoor'):
        put(b, pos, block, {'facing': outward, 'half': 'top', 'open': 'true',
                            'powered': 'false', 'waterlogged': 'false'})
    else:
        put(b, pos, block)


def street(b, x0, z0, x1, z1, rank, y=0, salt=0):
    fill_tex(b, x0, y, z0, x1, y, z1, RANKS[rank]['street'], salt)


def lantern_post(b, x, y, z, post='minecraft:spruce_fence'):
    """A fence post with a lantern on top; y = the ground block's y."""
    fill(b, x, y + 1, z, x, y + 2, z, post)
    lantern(b, (x, y + 3, z))
```

- [ ] **Step 2: Write the town generator**

Create `build_scripts/earth/generate_walled_town.py`:

```python
"""Walled Town -- the common Earth Kingdom settlement (earth spec 4, "Walled Town").

    python build_scripts/earth/generate_walled_town.py

Writes src/main/resources/data/avatarbending/structures/earth/walled_town.nbt (the jigsaw start
piece, 80 x 22 x 80) and earth/town_farm.nbt (one agrarian-belt strip, a terrain_matching jigsaw
child), plus review sections under build/earth_review/ for the sealed parts.

Canon carried into blocks:
  * a stone curtain wall, 16 blocks high (spec deviation "wall height": Ba Sing Se's 600 ft is
    unbuildable; the town wall ships at 16);
  * an EARTHBENT main gate -- a solid slab of avatarbending:earthbent_gate, no door block, no
    hinges (Ba Sing Se's gates are opened by earthbending) -- and a side postern with a real door
    for non-benders;
  * sentry quarters built INTO the wall (the Outer Wall's guard-tower complexes);
  * rank-coded districts: lower (dirt streets, black/brown/moss roofs), middle (stone-brick
    streets, oxidized-copper green roofs), upper (flagstone, bamboo 'yellow' roofs, gold ridge);
  * the Earth Kingdom emblem on the gatehouse, the militia hall and the granary;
  * a Master Yu-style academy: a ROOFLESS stone courtyard with an entrance in front and rocks of
    various sizes set out for practice, with the awakening stone (P-20) at its centre;
  * an agrarian belt of tilled farmland, no houses (Ba Sing Se's Agrarian Zone), attached as
    optional jigsaw children so it only appears where the jigsaw finds room.

Local y=0 is the ground layer (streets); the structure JSON projects it onto WORLD_SURFACE_WG.
Coordinates: x east, z south; the main gate is in the NORTH wall (z=0..4).
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from earth_nbt import (REVIEW, air, bed, chest, door, emblem, fill, fill_tex, jigsaw, lantern,
                       noise, put, section, slab, stair, tex, write_structure)
from ek_parts import RANKS, gable_roof, house, lantern_post, street

SIZE = 80
WALL_T = 5            # curtain wall thickness (outer face, 3 of quarters, inner face)
WALL_H = 16           # earth spec 4 deviation: 16 blocks
GATE_X0, GATE_X1 = 37, 41   # 5 wide
GATE_H = 6                  # 6 tall, 2 thick -> 60 gate blocks (<= FLOOD_CAP 96)
LOOT = 'avatarbending:chests/earth_town_novice'
GATE = 'avatarbending:earthbent_gate'

WALL = [('minecraft:stone_bricks', 6), ('minecraft:cracked_stone_bricks', 2),
        ('minecraft:mossy_stone_bricks', 1)]
GRASS = [('minecraft:grass_block', 6), ('minecraft:coarse_dirt', 1)]

# Conical straw hats on pegs (earth spec 4). The hat item is Plan 3D's (EarthItems); this plan
# ships no placeholder. 3D places an armor stand wearing its hat at each of these positions
# (structure-local, standing on the ground layer) -- see "Cross-plan requests".
HAT_PEGS = [(32, 1, 23), (32, 1, 31), (12, 1, 51), (22, 1, 51)]


def ground(b):
    fill_tex(b, 0, 0, 0, SIZE - 1, 0, SIZE - 1, GRASS, salt=1)
    air(b, WALL_T, 1, WALL_T, SIZE - 1 - WALL_T, 3, SIZE - 1 - WALL_T)  # clear grass/flowers


def curtain_wall(b):
    s = SIZE - 1
    for x in range(SIZE):
        for z in range(SIZE):
            if min(x, z, s - x, s - z) < WALL_T:
                fill_tex(b, x, 1, z, x, WALL_H, z, WALL, salt=2)
                put(b, (x, 0, z), 'minecraft:stone_bricks')
    # merlons on the outer edge, every other block
    for i in range(0, SIZE, 2):
        for (x, z) in ((i, 0), (i, s), (0, i), (s, i)):
            put(b, (x, WALL_H + 1, z), tex(WALL, x, WALL_H + 1, z, 3))
    # corner towers, 7x7, four blocks proud of the wall walk
    for (tx, tz) in ((0, 0), (s - 6, 0), (0, s - 6), (s - 6, s - 6)):
        fill_tex(b, tx, WALL_H + 1, tz, tx + 6, WALL_H + 4, tz + 6, WALL, salt=4)
        air(b, tx + 1, WALL_H + 1, tz + 1, tx + 5, WALL_H + 4, tz + 5)
        for i in range(0, 7, 2):
            for (x, z) in ((tx + i, tz), (tx + i, tz + 6), (tx, tz + i), (tx + 6, tz + i)):
                put(b, (x, WALL_H + 5, z), tex(WALL, x, WALL_H + 5, z, 5))
        lantern(b, (tx + 3, WALL_H + 1, tz + 3))
    # a stair run up the inner face of the south wall to the wall walk
    for k in range(WALL_H):
        x, y, z = 10 + k, 1 + k, s - WALL_T
        stair(b, (x, y, z), 'minecraft:stone_brick_stairs', 'east')
        fill(b, x, 1, z, x, y - 1, z, 'minecraft:stone_bricks')
        air(b, x, y + 1, z, x, y + 3, z)


def gatehouse(b):
    """North wall: towers either side, the earthbent gate slab in the middle of the wall's
    thickness, the emblem above it on the outer face."""
    fill_tex(b, GATE_X0 - 5, WALL_H + 1, 0, GATE_X1 + 5, WALL_H + 4, WALL_T - 1, WALL, salt=6)
    air(b, GATE_X0 - 4, WALL_H + 1, 1, GATE_X1 + 4, WALL_H + 3, WALL_T - 2)
    # the passage: open to the outside at z=0..1, the gate at z=2..3, open inside at z=4
    air(b, GATE_X0, 1, 0, GATE_X1, GATE_H, WALL_T - 1)
    fill(b, GATE_X0, 1, 2, GATE_X1, GATE_H, 3, GATE, {'open': 'false'})
    fill(b, GATE_X0, 0, 0, GATE_X1, 0, WALL_T - 1, 'minecraft:polished_andesite')
    # Earth Kingdom emblem, 7x7, over the gate on the outer face
    emblem(b, (GATE_X0 + GATE_X1) // 2, GATE_H + 5, 0, 'x', 3,
           'minecraft:chiseled_stone_bricks', 'minecraft:polished_deepslate')
    for x in (GATE_X0 - 2, GATE_X1 + 2):
        lantern(b, (x, GATE_H + 1, WALL_T), hanging=False)
        put(b, (x, GATE_H, WALL_T), 'minecraft:stone_bricks')


def postern(b):
    """Side postern in the east wall for non-benders: a one-wide passage with a real door."""
    s = SIZE - 1
    z = 60
    air(b, s - WALL_T + 1, 1, z, s, 2, z)
    door(b, s - 2, 1, z, 'west')
    fill(b, s - WALL_T + 1, 0, z, s, 0, z, 'minecraft:stone_bricks')


def sentry_quarters(b):
    """Rooms inside the north wall's thickness, either side of the gatehouse. Sealed from the
    outside except a one-block arrow slit: review with cut renders only."""
    for x0 in (7, 16, 25, 47, 56, 65):
        air(b, x0, 1, 1, x0 + 5, 3, 3)
        put(b, (x0 + 3, 2, 0), 'minecraft:air')                     # arrow slit
        door(b, x0 + 2, 1, WALL_T - 1, 'north')                     # door out onto the street
        bed(b, x0, 1, 1, 'east', 'green')
        put(b, (x0 + 5, 1, 1), 'minecraft:barrel', {'facing': 'up', 'open': 'false'})
        put(b, (x0 + 5, 1, 3), 'minecraft:crafting_table')
        lantern(b, (x0 + 3, 3, 2), hanging=True)


def streets(b):
    s = SIZE - 1
    # main north-south street from the gate: flagstone past the upper quarter, stone brick south
    street(b, GATE_X0, WALL_T, GATE_X1, 39, 'upper', salt=10)
    fill(b, GATE_X0 - 1, 0, WALL_T, GATE_X0 - 1, 0, 39, 'minecraft:chiseled_stone_bricks')
    fill(b, GATE_X1 + 1, 0, WALL_T, GATE_X1 + 1, 0, 39, 'minecraft:chiseled_stone_bricks')
    street(b, GATE_X0, 40, GATE_X1, s - WALL_T, 'middle', salt=11)
    # cross street
    street(b, WALL_T, 40, s - WALL_T, 42, 'middle', salt=12)
    # the lower district's muddy lanes (south-west)
    street(b, WALL_T, 52, 35, 55, 'lower', salt=13)
    street(b, 13, 43, 15, s - WALL_T, 'lower', salt=14)
    street(b, 23, 43, 24, s - WALL_T, 'lower', salt=15)
    # postern lane
    street(b, 61, 60, s - WALL_T, 60, 'middle', salt=16)
    for (x, z) in ((GATE_X0 - 2, 17), (GATE_X1 + 2, 17), (GATE_X0 - 2, 30), (GATE_X1 + 2, 30),
                   (GATE_X0 - 2, 50), (GATE_X1 + 2, 50), (GATE_X0 - 2, 66), (GATE_X1 + 2, 66)):
        lantern_post(b, x, 0, z)


def lower_district(b):
    for i, (x0, z0) in enumerate(((6, 45), (16, 45), (26, 45), (6, 57), (16, 57), (26, 57))):
        house(b, x0, z0, 6, 5, 'lower', 'north' if z0 == 57 else 'south', salt=20 + i)
    chest(b, (17, 1, 58), 'south', LOOT)


def middle_district(b):
    for i, (x0, z0) in enumerate(((45, 45), (54, 45), (45, 57), (54, 57))):
        house(b, x0, z0, 7, 6, 'middle', 'west' if x0 == 45 else 'east', salt=30 + i, floors=2)
    chest(b, (50, 1, 49), 'west', LOOT)
    granary(b, 64, 45)


def granary(b, x0, z0):
    """Granary: a tall middle-rank store with the emblem on its street face."""
    house(b, x0, z0, 9, 12, 'middle', 'north', salt=40, floors=2, furnish=False)
    for x in range(x0 + 1, x0 + 8):
        for z in range(z0 + 1, z0 + 11):
            if noise(x, 1, z, 41) < 0.35:
                put(b, (x, 1, z), 'minecraft:hay_block', {'axis': 'y'})
    lantern(b, (x0 + 4, 7, z0 + 6), hanging=True)
    emblem(b, x0, 5, z0 + 6, 'z', 3, 'minecraft:chiseled_stone_bricks', 'minecraft:polished_deepslate')


def upper_compound(b):
    """A full walled compound (spec table, Upper): polished andesite enclosure, bamboo roofs,
    gold ridge caps on the main hall."""
    x0, z0, x1, z1 = 45, 7, 73, 36
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if x in (x0, x1) or z in (z0, z1):
                fill(b, x, 1, z, x, 3, z, 'minecraft:polished_andesite')
                put(b, (x, 4, z), 'minecraft:polished_andesite_slab', {'type': 'bottom', 'waterlogged': 'false'})
    fill(b, x0 + 1, 0, z0 + 1, x1 - 1, 0, z1 - 1, 'minecraft:polished_andesite')
    fill(b, x0 + 1, 0, z0 + 1, x1 - 1, 0, z0 + 1, 'minecraft:chiseled_stone_bricks')
    air(b, x0, 1, 20, x0, 3, 22)                       # compound gate onto the main street
    house(b, 50, 12, 13, 9, 'upper', 'south', salt=50)  # main hall, odd depth -> gold ridge
    house(b, 64, 24, 7, 7, 'upper', 'west', salt=51)
    # a moss garden with a still pond
    fill(b, 50, 0, 26, 58, 0, 32, 'minecraft:moss_block')
    fill(b, 52, 0, 28, 56, 0, 30, 'minecraft:water')
    for (x, z) in ((50, 26), (58, 26), (50, 32), (58, 32)):
        put(b, (x, 1, z), 'minecraft:azalea')
    chest(b, (51, 1, 13), 'south', LOOT)


def militia_hall(b):
    x0, z0 = 24, 6
    house(b, x0, z0, 12, 9, 'middle', 'south', salt=60, floors=2)
    # the emblem on the street (east) face, inside the two-storey wall
    emblem(b, x0 + 11, 5, z0 + 4, 'z', 3, 'minecraft:chiseled_stone_bricks',
           'minecraft:polished_deepslate')


def academy(b):
    """Master Yu's-style academy: roofless stone courtyard, entrance in front (east, onto the
    main street), rocks of various sizes set out for practice, the awakening stone at the
    centre, a Novice scroll chest by the entrance."""
    x0, z0, x1, z1 = 6, 18, 30, 36
    fill_tex(b, x0, 0, z0, x1, 0, z1, [('minecraft:stone', 3), ('minecraft:andesite', 2),
                                       ('minecraft:gravel', 1)], salt=70)
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if x in (x0, x1) or z in (z0, z1):
                fill_tex(b, x, 1, z, x, 4, z, WALL, salt=71)
    air(b, x1, 1, 25, x1, 3, 29)                         # the entrance, in front
    for z in (24, 30):
        fill(b, x1, 1, z, x1, 5, z, 'minecraft:chiseled_stone_bricks')
        lantern(b, (x1, 6, z))
    cx, cz = (x0 + x1) // 2, (z0 + z1) // 2
    put(b, (cx, 0, cz), 'avatarbending:earth_awakening_stone')
    # practice rocks: one-block, two-block and three-block lumps (bendable stone, tag
    # avatarbending:bendable) set out in rows, jittered so they do not read as fence posts
    rocks = [(9, 21, 1), (12, 22, 2), (16, 21, 1), (20, 22, 3), (25, 21, 1),
             (9, 32, 2), (13, 33, 1), (21, 32, 1), (25, 32, 2), (10, 27, 1)]
    for (x, z, r) in rocks:
        for dx in range(r):
            for dz in range(r):
                h = 1 + (1 if r == 3 and dx == 1 and dz == 1 else 0)
                for y in range(1, h + 1):
                    put(b, (x + dx, y, z + dz), tex([('minecraft:stone', 3), ('minecraft:andesite', 2),
                                                     ('minecraft:cobblestone', 1)], x + dx, y, z + dz, 72))
    chest(b, (x1 - 1, 1, z0 + 1), 'west', LOOT)


def farm_jigsaws(b):
    """Agrarian belt connectors on the west, south and east walls (not the gate side). The
    connector sits in the wall foundation at y=0 and becomes stone bricks once placed."""
    s = SIZE - 1
    for (pos, orient) in (((0, 0, 40), 'west_up'), ((40, 0, s), 'south_up'), ((s, 0, 30), 'east_up')):
        jigsaw(b, pos, orient, 'avatarbending:town_wall', 'avatarbending:town_farm_back',
               'avatarbending:earth_town_farm', 'minecraft:stone_bricks')


def town_farm():
    """One agrarian-belt strip: 25 wide x 12 deep, rows of crops and water channels. Its
    connector faces back toward the town wall at local z=0."""
    b = {}
    crops = ['minecraft:wheat', 'minecraft:carrots', 'minecraft:potatoes']
    for x in range(25):
        put(b, (x, 0, 0), 'minecraft:dirt_path')
        for z in range(1, 12):
            if z in (4, 8):
                put(b, (x, 0, z), 'minecraft:water')
            else:
                put(b, (x, 0, z), 'minecraft:farmland', {'moisture': '7'})
                put(b, (x, 1, z), crops[(z // 4) % 3], {'age': str(4 + int(noise(x, 1, z, 80) * 4))})
    put(b, (0, 1, 0), 'minecraft:composter', {'level': '3'})
    put(b, (24, 1, 0), 'minecraft:hay_block', {'axis': 'x'})
    jigsaw(b, (12, 0, 0), 'north_up', 'avatarbending:town_farm_back', 'minecraft:empty',
           'minecraft:empty', 'minecraft:dirt_path')
    return b


def main():
    b = {}
    ground(b)
    streets(b)
    lower_district(b)
    middle_district(b)
    upper_compound(b)
    militia_hall(b)
    academy(b)
    curtain_wall(b)
    gatehouse(b)
    postern(b)
    sentry_quarters(b)
    farm_jigsaws(b)
    problems = write_structure('walled_town', b)
    problems += write_structure('town_farm', town_farm())
    # review sections: the sealed sentry quarters + gate (north wall), and the academy
    write_structure('walled_town_north_wall', section(b, None, 0, 0, 0, 79, 22, 3),
                    out_dir=REVIEW, check_gates=False)
    write_structure('walled_town_academy', section(b, None, 4, 0, 16, 32, 8, 38),
                    out_dir=REVIEW, check_gates=False)
    raise SystemExit(1 if problems else 0)


if __name__ == '__main__':
    main()
```

- [ ] **Step 3: Generate and read the audit**

```bash
python build_scripts/earth/generate_walled_town.py
```

Expected (numbers may differ by a few cells if you tune, the `ok`s may not):

```
walled_town               80x 22x 80    50369 cells   35793 non-air   49 block types   0 entities    146900 bytes  ok
town_farm                 25x  2x 12      527 cells     527 non-air    9 block types   0 entities      1966 bytes  ok
walled_town_north_wall    80x 22x  4 ...  ok
walled_town_academy       29x  9x 23 ...  ok
```

Exit code 0. Any `PROBLEMS` line is a real placement bug (a lantern on air, a door with no top half, a gate bigger than the flood cap): fix the build, never the audit. Prove the gate audit bites: temporarily set `GATE_H = 12` (5 x 12 x 2 = 120 > 96) → `gate group of 120 blocks ... exceeds the flood cap 96`, exit 1; restore.

- [ ] **Step 4: Worldgen JSON**

`src/main/resources/data/avatarbending/worldgen/structure/earth_walled_town.json`:

```json
{
  "type": "minecraft:jigsaw",
  "biomes": "#avatarbending:has_structure/earth_walled_town",
  "step": "surface_structures",
  "spawn_overrides": {},
  "terrain_adaptation": "beard_thin",
  "start_pool": "avatarbending:earth_walled_town",
  "size": 1,
  "start_height": { "absolute": 0 },
  "project_start_to_heightmap": "WORLD_SURFACE_WG",
  "max_distance_from_center": 80,
  "use_expansion_hack": false
}
```

(`size` 1 = the farm strips, one jigsaw generation deep; `max_distance_from_center` 80 covers the 80-wide town plus a 25-deep strip on any side from its centre, and 80 + 12 ≤ 128 as `beard_thin` requires.)

`.../worldgen/structure_set/earth_walled_town.json`:

```json
{
  "structures": [ { "structure": "avatarbending:earth_walled_town", "weight": 1 } ],
  "placement": {
    "type": "minecraft:random_spread",
    "spacing": 34,
    "separation": 12,
    "salt": 741230301,
    "exclusion_zone": { "other_set": "minecraft:villages", "chunk_count": 5 }
  }
}
```

`.../worldgen/template_pool/earth_walled_town.json`:

```json
{
  "fallback": "minecraft:empty",
  "elements": [
    {
      "weight": 1,
      "element": {
        "element_type": "minecraft:single_pool_element",
        "location": "avatarbending:earth/walled_town",
        "processors": "minecraft:empty",
        "projection": "rigid"
      }
    }
  ]
}
```

`.../worldgen/template_pool/earth_town_farm.json`:

```json
{
  "fallback": "minecraft:empty",
  "elements": [
    {
      "weight": 3,
      "element": {
        "element_type": "minecraft:single_pool_element",
        "location": "avatarbending:earth/town_farm",
        "processors": "minecraft:empty",
        "projection": "terrain_matching"
      }
    },
    { "weight": 1, "element": { "element_type": "minecraft:empty_pool_element" } }
  ]
}
```

`src/main/resources/data/avatarbending/tags/worldgen/biome/has_structure/earth_walled_town.json`:

```json
{ "replace": false, "values": [ "minecraft:plains", "minecraft:sunflower_plains", "minecraft:meadow" ] }
```

- [ ] **Step 5: GameTest — the town's data loads**

Append to `EarthWorldDataGameTests`:

```java
    @GameTest(template = "empty")
    public static void walledTownLoads(GameTestHelper helper) {
        assertStructureLoads(helper, "earth_walled_town", "earth/walled_town", "earth/town_farm");
        helper.assertTrue(helper.getLevel().registryAccess().registryOrThrow(Registries.TEMPLATE_POOL)
                        .containsKey(new ResourceLocation(AvatarBending.MODID, "earth_town_farm")),
                "worldgen/template_pool earth_town_farm missing");
        helper.succeed();
    }
```

Run `runGameTestServer` → green. Prove: rename `walled_town.nbt` to `walled_town_x.nbt` → red (`structure template missing`); restore. (A malformed worldgen JSON does not give a red test — it stops the server loading the datapack at all, which also fails the run; that is fine.)

- [ ] **Step 6: Textured renders — look before you commit**

```bash
python .claude/skills/rendering-minecraft-structures/textured/export_assets.py \
  src/main/resources/data/avatarbending/structures/earth/walled_town.nbt \
  src/main/resources/data/avatarbending/structures/earth/town_farm.nbt \
  build/earth_review/walled_town_north_wall.nbt build/earth_review/walled_town_academy.nbt \
  --jar C:/Users/alonl/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar \
  --mod src/main/resources/assets/avatarbending
R=.superpowers/sdd/phase-3/renders
python build_scripts/render_textured.py walled_town.nbt --out $R --suffix _overview
python build_scripts/render_textured.py walled_town.nbt --out $R --yaw 3.84 --suffix _gate_side
python build_scripts/render_textured.py walled_town.nbt --out $R --cut z --suffix _cut_z
python build_scripts/render_textured.py walled_town.nbt --out $R --maxy 12 --pitch 1.0 --suffix _plan
python build_scripts/render_textured.py walled_town_north_wall.nbt --out $R --cut z --dist 70 --suffix _sentry_cut
python build_scripts/render_textured.py walled_town_academy.nbt --out $R --pitch 0.8 --suffix _academy
python build_scripts/render_textured.py town_farm.nbt --out $R --dist 32 --suffix _farm
```

Every command must print `(ok)` (no `MISSING TEXTURES`). Read all seven PNGs with the Read tool. In your report, write one or two sentences per image saying what is actually there, and check each of these explicitly:
- `_overview` / `_plan`: three visibly different districts — black-and-brown roofs with moss patches over mud-brick/cobble houses on dirt lanes (lower, south-west); green copper roofs over stone-brick-and-white-plaster houses on stone-brick streets (middle, south-east); pale-gold bamboo roofs with a gold ridge inside a polished-andesite compound (upper, north-east). If the ranks do not read apart at a glance, the spec's whole point is lost — fix the palettes.
- `_gate_side` (from the north): the gate is one flat grey slab across the passage, no door; the 7x7 emblem (square, circle, small centre square) is legible above it.
- `_sentry_cut`: rooms inside the wall with a bed, barrel, crafting table and a hanging lantern each; the gate slab's 2-block thickness visible in section.
- `_academy`: an open-topped courtyard, entrance on the east, rocks of three sizes, the emblem-carved stone in the middle, a chest by the entrance.
- `_farm`: crop rows and water channels, no buildings.
- Density: lanterns and moss must read as accents, not a pattern. Judge only from these textured images, never from the flat renderer.

If something is wrong, change the generator, re-run Steps 3 and 6, and Read again. Do not commit on a render you have not looked at.

- [ ] **Step 7: Commit**

```bash
git add build_scripts/earth/ek_parts.py build_scripts/earth/generate_walled_town.py \
        src/main/resources/data/avatarbending/structures/earth/walled_town.nbt \
        src/main/resources/data/avatarbending/structures/earth/town_farm.nbt \
        src/main/resources/data/avatarbending/worldgen/structure/earth_walled_town.json \
        src/main/resources/data/avatarbending/worldgen/structure_set/earth_walled_town.json \
        src/main/resources/data/avatarbending/worldgen/template_pool/earth_walled_town.json \
        src/main/resources/data/avatarbending/worldgen/template_pool/earth_town_farm.json \
        src/main/resources/data/avatarbending/tags/worldgen/biome/has_structure/earth_walled_town.json \
        src/main/java/com/avatarbending/gametest/earth/EarthWorldDataGameTests.java
git commit -m "feat(worldgen): add the Earth Kingdom walled town with its academy and agrarian belt

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 7: Omashu, the mountain city

Earth spec 4, "Mountain City, Omashu variant (rare)": a stone spire ringed by a gorge, one long stone-brick bridge in; built on hills with the palace on the tallest, centred behind the others; stone bricks and andesite under oxidized-copper roofs, terraced, a dense representative district with pottery workshops and shopfronts; **three gates, 2 thick and 9 tall**, stone brick, no door block; the **delivery chute** — open troughs (stone brick slab floors, stone brick wall sides) spiralling down with rails, gravity down, bending up at loading pads; the **palace consists entirely of earthbent doors**, with a plain tall all-rock throne room and a carved stone throne, and a dueling arena made entirely of earth with overlooking balconies; Adept loot. Rendering note: the palace interior is the worst sealed case in the project (cut renders mandatory) and the city as a whole gets a flythrough.

Layout (all in `generate_omashu.py` constants): footprint 102 x 59 x 102 around centre (52, 52). Rim r 44–49.5 and gorge floor at y 0–1 (a stream in a groove); gorge explicit air r < 44 from y 2 up; spire x 28–76, z 26–78, solid rock to T1 = GRADE = 24; terraces T1 (24), T2 (30, x 34–70 z 38–76), T3 (36, x 38–66 z 50–74, the palace hill, set back south). Bridge x 51–53 from the rim (z 1) to gate 1 (z 26–27). Gates, all 5 wide on the avenue x 50–54, 9 tall, 2 thick (90 blocks, under `FLOOD_CAP` 96): gate 1 in the spire's north wall with a gatehouse and 9x9 emblem; gate 2 on the T2 wall above a grand stair; gate 3 the palace's front door. Palace x 40–64, z 52–72: throne room (north), dividing wall with two 2x3x2 earthbent doors, arena hall (south) with a gallery, a pit three deep lined with earth, balconies on three sides reached by a ladder. Chute: S3 on the palace hill → leg A down a viaduct at x 36 → S2 on T2 → leg B cut down through T2 → corner → S1 on the T1 south margin → legs C, D, E flat round the east edge → S0 inside gate 1; pads at S3, S2, S1, S0, each facing uphill; buffers at both ends; a minecart parked at S3 and at S0.

Placement: master spec 9 "mountains, stone" → `stony_peaks`, `windswept_hills`, `windswept_gravelly_hills` (not the snowy peaks). `start_height` −24 puts the rim/T1 layer (local y 24) on the sampled surface. `terrain_adaptation` `none`: the template carries its own terrain (rim, gorge air, spire, sky air over the spire to the roof line), and a beard would only carve or fill within 12 blocks of the gorge floor. Spacing 80 / separation 32 (rare).

**Files:**
- Create: `build_scripts/earth/generate_omashu.py`, `build_scripts/earth/render_omashu_flythrough.py`
- Create (generated, committed): `src/main/resources/data/avatarbending/structures/earth/omashu.nbt`
- Create: `data/avatarbending/worldgen/structure/earth_omashu.json`, `structure_set/earth_omashu.json`, `template_pool/earth_omashu.json`, `tags/worldgen/biome/has_structure/earth_omashu.json`
- Modify: `EarthWorldDataGameTests.java`

**Interfaces:**
- Consumes: Tasks 1, 6 (`earth_nbt`, `ek_parts`); blocks `avatarbending:earthbent_gate[open=false]`, `avatarbending:chute_lift_pad[facing=…]`; loot `avatarbending:chests/earth_omashu_adept`; `build_scripts/render_flythrough.py` (`VIEWER`, `_run(args, path, names)`).
- Produces: template `avatarbending:earth/omashu`; worldgen id `avatarbending:earth_omashu`.

- [ ] **Step 1: Write the generator**

Create `build_scripts/earth/generate_omashu.py`:

```python
"""Omashu -- the rare Earth Kingdom mountain city (earth spec 4, "Mountain City, Omashu variant").

    python build_scripts/earth/generate_omashu.py

Writes src/main/resources/data/avatarbending/structures/earth/omashu.nbt (one rigid jigsaw start
piece) and review sections under build/earth_review/ (palace, chute, gates).

Canon carried into blocks (wiki *Omashu*, *Omashu Royal Palace*, *Omashu delivery system*):
  * a stone spire ringed by a gorge, reachable only by one long narrow stone bridge;
  * built on a number of hills with the palace on the tallest, centred BEHIND the others --
    here three terraces, T1 (entry district), T2, and T3 (the palace hill) set back to the south;
  * stone buildings (stone bricks and andesite) with green tiled roofs (oxidized cut copper),
    pottery workshops and shopfronts in a dense representative district;
  * THREE GATES, massive stone slabs 2 thick and 9 tall (5 ft / 30 ft), no door block, opened
    by bending or not at all: gate 1 at the bridgehead, gate 2 on the T2 wall, gate 3 the
    palace's own front door;
  * the delivery chute: open troughs (stone brick slab floor, stone brick wall sides) with rails,
    spiralling down from the palace hill to the gate plaza; downhill by gravity; uphill only by
    bending a ChuteLiftPad at each loading point (P-19);
  * the palace consists entirely of earthbending-operated doors: a plain, tall, all-rock throne
    room with a simply carved stone throne, and a dueling arena made entirely of earth with
    overlooking balconies. SEALED: review only with the cut sections this script writes.

Deviation (declared in the plan): "thousands of homes" is not buildable -- a dense
representative district ships instead (spec's own wording). The gorge is GRADE (24) blocks deep
and the bridge ~25 long, a scale compromise like the town wall.

Local y=GRADE is the rim and T1 surface; the structure JSON sets start_height -GRADE so that
layer lands on the sampled surface (JigsawPlacement adds start_height to getFirstFreeHeight --
verified with javap). Coordinates: x east, z south; the bridge enters from the NORTH.
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from earth_nbt import (REVIEW, air, chain, chest, emblem, entity, fill, fill_tex, lantern,
                       noise, put, rail, section, slab, stair, tex, write_structure)
from ek_parts import RANKS, gable_roof, house, lantern_post, street

C = 52                     # centre of the footprint (x and z)
GRADE = 24                 # rim / T1 surface block y
T1, T2, T3 = GRADE, GRADE + 6, GRADE + 12   # terrace surface block y
TOP = T3 + 22              # highest y the template writes (roof cap)
RIM_IN, RIM_OUT = 44.0, 49.5
SPIRE = (28, 26, 76, 78)   # x0, z0, x1, z1 of the spire (T1)
T2BOX = (34, 38, 70, 76)
T3BOX = (38, 50, 66, 74)
PALACE = (40, 52, 64, 72)
AV_X0, AV_X1 = 50, 54      # the avenue / every gate is 5 wide on x 50..54
GATE = 'avatarbending:earthbent_gate'
PAD = 'avatarbending:chute_lift_pad'
LOOT = 'avatarbending:chests/earth_omashu_adept'

ROCK = [('minecraft:stone', 5), ('minecraft:andesite', 3), ('minecraft:tuff', 1),
        ('minecraft:cobblestone', 1)]
CITY_WALL = [('minecraft:stone_bricks', 5), ('minecraft:cracked_stone_bricks', 1),
             ('minecraft:andesite', 1)]
EARTH = [('minecraft:coarse_dirt', 3), ('minecraft:rooted_dirt', 2), ('minecraft:packed_mud', 2),
         ('minecraft:dirt', 2)]
PAVING = RANKS['omashu']['street']


def in_box(x, z, box):
    return box[0] <= x <= box[2] and box[1] <= z <= box[3]


def terrain(b):
    """Rim, gorge (explicit air down to the floor, a stream in a groove), and the solid spire."""
    for x in range(C - 50, C + 50):
        for z in range(C - 50, C + 50):
            r = math.hypot(x - C, z - C)
            if in_box(x, z, SPIRE):
                fill_tex(b, x, 0, z, x, T1, z, ROCK, salt=1)
            elif r < RIM_IN:
                fill_tex(b, x, 0, z, x, 1, z, ROCK, salt=2)
                if 36.0 <= r < 38.0:
                    put(b, (x, 1, z), 'minecraft:water')
                air(b, x, 2, z, x, T3 + 2, z)
            elif r < RIM_OUT:
                fill_tex(b, x, 0, z, x, GRADE, z, ROCK, salt=3)
                put(b, (x, GRADE, z), tex([('minecraft:coarse_dirt', 2), ('minecraft:stone', 3),
                                           ('minecraft:gravel', 1)], x, GRADE, z, 4))


def terraces(b):
    x0, z0, x1, z1 = SPIRE
    fill_tex(b, x0, T1, z0, x1, T1, z1, PAVING, salt=5)
    air(b, x0, T1 + 1, z0, x1, T1 + 6, z1)
    for box, top, salt in ((T2BOX, T2, 6), (T3BOX, T3, 7)):
        bx0, bz0, bx1, bz1 = box
        fill_tex(b, bx0, T1 + 1, bz0, bx1, top - 1, bz1, CITY_WALL, salt=salt)
        fill_tex(b, bx0, top, bz0, bx1, top, bz1, PAVING, salt=salt + 10)
        air(b, bx0, top + 1, bz0, bx1, top + 6, bz1)
    # parapet round the spire edge (the drop into the gorge)
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if (x in (x0, x1) or z in (z0, z1)) and not (z == z0):
                put(b, (x, T1 + 1, z), 'minecraft:stone_brick_wall')


def bridge(b):
    """One long, narrow stone bridge from the rim to gate 1, with a pier in the gorge."""
    z_end = SPIRE[1] - 1
    for z in range(C - 51, z_end + 1):
        fill(b, 51, GRADE - 1, z, 53, GRADE, z, 'minecraft:stone_bricks')
        air(b, 51, GRADE + 1, z, 53, GRADE + 4, z)
        put(b, (50, GRADE + 1, z), 'minecraft:stone_brick_wall')
        put(b, (54, GRADE + 1, z), 'minecraft:stone_brick_wall')
        put(b, (50, GRADE, z), 'minecraft:stone_bricks')
        put(b, (54, GRADE, z), 'minecraft:stone_bricks')
    fill(b, 51, 2, 12, 53, GRADE - 2, 14, 'minecraft:stone_bricks')     # pier in the gorge
    for z in (8, 20):
        lantern_post(b, 50, GRADE, z, post='minecraft:stone_brick_wall')
        lantern_post(b, 54, GRADE, z, post='minecraft:stone_brick_wall')


def gate_wall(b, z0, y_floor, x_from, x_to, salt):
    """A 2-thick city wall across x_from..x_to at z0..z0+1 standing on y_floor, 11 tall, with a
    5 x 9 x 2 earthbent gate slab (90 blocks, under the flood cap 96) on the avenue."""
    fill_tex(b, x_from, y_floor + 1, z0, x_to, y_floor + 11, z0 + 1, CITY_WALL, salt=salt)
    for x in range(x_from, x_to + 1, 2):
        put(b, (x, y_floor + 12, z0), tex(CITY_WALL, x, y_floor + 12, z0, salt + 1))
    fill(b, AV_X0, y_floor + 1, z0, AV_X1, y_floor + 9, z0 + 1, GATE, {'open': 'false'})


def gates(b):
    # Gate 1 at the bridgehead, in the spire's north wall, with a gatehouse and the emblem
    z0 = SPIRE[1]
    gate_wall(b, z0, T1, SPIRE[0], SPIRE[2], salt=20)
    fill_tex(b, AV_X0 - 3, T1 + 12, z0, AV_X1 + 3, T1 + 20, z0 + 1, CITY_WALL, salt=22)
    emblem(b, (AV_X0 + AV_X1) // 2, T1 + 15, z0, 'x', 4,
           'minecraft:chiseled_stone_bricks', 'minecraft:polished_deepslate')
    # Gate 2 on the T2 wall, reached by a grand stair from T1
    z2 = T2BOX[1]
    gate_wall(b, z2, T2, T2BOX[0], T2BOX[2], salt=24)
    for k in range(T2 - T1):
        for x in range(AV_X0, AV_X1 + 1):
            stair(b, (x, T1 + 1 + k, z2 - 6 + k), 'minecraft:stone_brick_stairs', 'south')
            fill(b, x, T1 + 1, z2 - 6 + k, x, T1 + k, z2 - 6 + k, 'minecraft:stone_bricks')
    # ... the gate-2 slab stands on the T2 surface; the stair's top step (T2) meets its foot


def districts(b):
    """Dense representative district on T1 (north strip, west strip) and T2 (north band)."""
    t1 = T1
    # T1 north strip, between the gate-1 wall and the T2 wall
    house(b, 30, 30, 7, 6, 'omashu', 'north', salt=30, y0=t1)
    pottery_workshop(b, 38, 30, t1, salt=31)
    # east of the avenue the chute (leg E) runs along z=28, so these open to the south
    pottery_workshop(b, 59, 30, t1, salt=32, door_side='south')
    house(b, 66, 30, 6, 6, 'omashu', 'south', salt=33, y0=t1)
    # T1 west strip: four narrow stone houses facing the lane at x=33
    for i, z0 in enumerate((40, 48, 56, 64)):
        house(b, 28, z0, 5, 6, 'omashu', 'east', salt=34 + i, y0=t1)
    # T2 north band, between the gate-2 wall and the palace hill
    t2 = T2
    shopfront(b, 36, 41, t2, salt=40)
    house(b, 42, 41, 7, 7, 'omashu', 'east', salt=41, y0=t2)
    pottery_workshop(b, 57, 41, t2, salt=42)
    house(b, 64, 41, 6, 7, 'omashu', 'west', salt=43, y0=t2)
    # stair from T2 up to the palace hill
    for k in range(T3 - T2):
        for x in range(AV_X0, AV_X1 + 1):
            stair(b, (x, T2 + 1 + k, T3BOX[1] - 6 + k), 'minecraft:stone_brick_stairs', 'south')
            fill(b, x, T2 + 1, T3BOX[1] - 6 + k, x, T2 + k, T3BOX[1] - 6 + k, 'minecraft:stone_bricks')
    for (x, y, z) in ((48, T1, 30), (56, T1, 30), (49, T2, 42), (55, T2, 42)):
        lantern_post(b, x, y, z, post='minecraft:stone_brick_wall')


def pottery_workshop(b, x0, z0, y0, salt, door_side='north'):
    """Omashu's pottery workshops: a kiln (furnace), clay, terracotta stock and finished pots."""
    house(b, x0, z0, 7, 6, 'omashu', door_side, salt=salt, y0=y0, furnish=True)
    y = y0 + 1
    put(b, (x0 + 1, y, z0 + 4), 'minecraft:furnace', {'facing': 'east', 'lit': 'false'})
    put(b, (x0 + 1, y + 1, z0 + 4), 'minecraft:furnace', {'facing': 'east', 'lit': 'false'})
    put(b, (x0 + 5, y, z0 + 4), 'minecraft:clay')
    put(b, (x0 + 5, y, z0 + 3), 'minecraft:terracotta')
    put(b, (x0 + 5, y, z0 + 2), 'minecraft:orange_terracotta')
    put(b, (x0 + 4, y, z0 + 4), 'minecraft:decorated_pot', {'facing': 'north', 'waterlogged': 'false'})
    put(b, (x0 + 2, y, z0 + 2), 'minecraft:flower_pot')
    put(b, (x0 + 4, y, z0 + 2), 'minecraft:flower_pot')


def shopfront(b, x0, z0, y0, salt):
    """An open shopfront: stone shell, the street side open under a green awning, barrels."""
    house(b, x0, z0, 5, 6, 'omashu', 'north', salt=salt, y0=y0, furnish=True)
    air(b, x0 + 1, y0 + 1, z0, x0 + 3, y0 + 2, z0)
    for x in range(x0, x0 + 5):
        slab(b, (x, y0 + 4, z0 - 1), 'minecraft:oxidized_cut_copper_slab', 'top')
    put(b, (x0 + 1, y0 + 1, z0 + 4), 'minecraft:barrel', {'facing': 'up', 'open': 'false'})
    put(b, (x0 + 3, y0 + 1, z0 + 4), 'minecraft:barrel', {'facing': 'up', 'open': 'false'})


# --- the delivery chute --------------------------------------------------------------------------

def trough_cell(b, x, y, z, shape, walls):
    """One trough cell: rail at y on a top-half stone brick slab floor at y-1, stone brick wall
    sides at y on the two cells in `walls`, headroom cleared above."""
    slab(b, (x, y - 1, z), 'minecraft:stone_brick_slab', 'top')
    rail(b, (x, y, z), shape)
    air(b, x, y + 1, z, x, y + 3, z)
    for (wx, wz) in walls:
        if (wx, y, wz) not in b or b[(wx, y, wz)][0] in ('minecraft:air',):
            put(b, (wx, y, wz), 'minecraft:stone_brick_wall')


def pad_cell(b, x, y, z, facing, walls):
    """A loading point: flat rail on a ChuteLiftPad (P-19). facing = the uphill direction."""
    put(b, (x, y - 1, z), PAD, {'facing': facing})
    rail(b, (x, y, z), 'north_south' if facing in ('north', 'south') else 'east_west')
    air(b, x, y + 1, z, x, y + 3, z)
    for (wx, wz) in walls:
        put(b, (wx, y, wz), 'minecraft:stone_brick_wall')


def chute(b):
    """S3 (palace hill) -> leg A down x=36 to S2 (T2) -> leg B down to S1 (T1 south) -> legs C, D,
    E flat round the T1 edge -> S0 at the gate plaza. Legs A/B descend 1 block per 2 (ascending
    rail, flat rail, ...); the cart is pulled downhill by gravity. Returns the pad positions."""
    x = 36
    side = [(35, 0), (37, 0)]

    def w(z):
        return [(35, z), (37, z)]

    # support the upper legs where they run above T2 (a viaduct of stone bricks)
    y = T3 + 1                                    # S3 rail level
    pads = []
    z = T3BOX[1] + 1                              # 51
    fill(b, x - 1, T2 + 1, z - 1, x + 1, y - 2, z + 12, 'minecraft:stone_bricks')
    put(b, (x, y, z - 1), 'minecraft:stone_bricks')             # buffer at the top end
    pad_cell(b, x, y, z, 'north', w(z))
    pads.append((x, y - 1, z))
    put(b, (37, y, z), 'minecraft:air')           # step in from the palace hill margin
    # leg A: 6 drops over 12 cells, T3+1 -> T2+1
    for k in range(T3 - T2):
        z += 1
        trough_cell(b, x, y - 1, z, 'ascending_north', w(z))
        y -= 1
        z += 1
        trough_cell(b, x, y, z, 'north_south', w(z))
    # S2 on T2
    z += 1
    pad_cell(b, x, y, z, 'north', w(z))
    pads.append((x, y - 1, z))
    # leg B: T2+1 -> T1+1, cut down through the T2 terrace (a cutting)
    for k in range(T2 - T1):
        z += 1
        air(b, x - 1, y - 1, z, x + 1, T2 + 2, z)
        trough_cell(b, x, y - 1, z, 'ascending_north', w(z))
        y -= 1
        z += 1
        air(b, x - 1, y, z, x + 1, T2 + 2, z)
        trough_cell(b, x, y, z, 'north_south', w(z))
    # the corner onto the T1 south margin, then S1 facing back (west) toward the corner
    z += 1
    trough_cell(b, x, y, z, 'north_east', [(35, z), (x, z + 1)])
    s1x = x + 1
    pad_cell(b, s1x, y, z, 'west', [(s1x, z - 1), (s1x, z + 1)])
    pads.append((s1x, y - 1, z))
    # leg C: flat east along the south margin
    east_end = SPIRE[2] - 2
    for xx in range(s1x + 1, east_end):
        trough_cell(b, xx, y, z, 'east_west', [(xx, z - 1), (xx, z + 1)])
    trough_cell(b, east_end, y, z, 'north_west', [(east_end + 1, z), (east_end, z + 1)])
    # leg D: flat north along the east strip
    north_end = SPIRE[1] + 2
    for zz in range(z - 1, north_end, -1):
        trough_cell(b, east_end, y, zz, 'north_south', [(east_end - 1, zz), (east_end + 1, zz)])
    trough_cell(b, east_end, y, north_end, 'south_west', [(east_end + 1, north_end), (east_end, north_end - 1)])
    # leg E: flat west along the inside of the gate-1 wall to S0 at the plaza
    s0x = AV_X1 + 4
    for xx in range(east_end - 1, s0x, -1):
        trough_cell(b, xx, y, north_end, 'east_west', [(xx, north_end - 1), (xx, north_end + 1)])
    pad_cell(b, s0x, y, north_end, 'east', [(s0x, north_end - 1), (s0x, north_end + 1)])
    pads.append((s0x, y - 1, north_end))
    put(b, (s0x - 1, y, north_end), 'minecraft:stone_bricks')   # buffer at the bottom end
    return pads


# --- the palace ------------------------------------------------------------------------------------

def palace(b):
    x0, z0, x1, z1 = PALACE
    f = T3                                   # floor block y; interior starts at f+1
    wall_top = f + 17
    fill_tex(b, x0, f + 1, z0, x1, wall_top, z1, CITY_WALL, salt=60)
    air(b, x0 + 2, f + 1, z0 + 2, x1 - 2, wall_top - 2, z1 - 2)
    # Gate 3: the palace's own front door, 5 x 9 x 2 on the avenue
    fill(b, AV_X0, f + 1, z0, AV_X1, f + 9, z0 + 1, GATE, {'open': 'false'})
    emblem(b, (AV_X0 + AV_X1) // 2, f + 13, z0, 'x', 3,
           'minecraft:chiseled_stone_bricks', 'minecraft:polished_deepslate')
    # dividing wall between throne room (north) and arena hall (south), two earthbent doors
    dz = z0 + 9
    fill_tex(b, x0 + 2, f + 1, dz, x1 - 2, wall_top - 2, dz + 1, CITY_WALL, salt=61)
    for dx0 in (x0 + 4, x1 - 5):
        fill(b, dx0, f + 1, dz, dx0 + 1, f + 3, dz + 1, GATE, {'open': 'false'})
    throne_room(b, f, dz, wall_top)
    arena(b, f, dz, wall_top)
    # roof: flat stone deck, then a green copper hip roof
    fill(b, x0, wall_top + 1, z0, x1, wall_top + 1, z1, 'minecraft:stone_bricks')
    for layer in range(4):
        y = wall_top + 2 + layer
        lx0, lz0, lx1, lz1 = x0 - 1 + layer, z0 - 1 + layer, x1 + 1 - layer, z1 + 1 - layer
        for x in range(lx0, lx1 + 1):
            stair(b, (x, y, lz0), 'minecraft:oxidized_cut_copper_stairs', 'south')
            stair(b, (x, y, lz1), 'minecraft:oxidized_cut_copper_stairs', 'north')
        for z in range(lz0 + 1, lz1):
            stair(b, (lx0, y, z), 'minecraft:oxidized_cut_copper_stairs', 'east')
            stair(b, (lx1, y, z), 'minecraft:oxidized_cut_copper_stairs', 'west')
        if layer == 3:
            fill(b, lx0 + 1, y, lz0 + 1, lx1 - 1, y, lz1 - 1, 'minecraft:oxidized_cut_copper')


def throne_room(b, f, dz, wall_top):
    """Plain, tall, all rock; a simply carved stone throne on a dais against the dividing wall."""
    x0, z0, x1, z1 = PALACE
    cx = (AV_X0 + AV_X1) // 2
    fill(b, x0 + 2, f, z0 + 2, x1 - 2, f, dz - 1, 'minecraft:polished_andesite')
    fill(b, cx - 3, f + 1, dz - 2, cx + 3, f + 1, dz - 1, 'minecraft:polished_andesite')   # dais
    for x in range(cx - 3, cx + 4):
        stair(b, (x, f + 1, dz - 3), 'minecraft:polished_andesite_stairs', 'south')
    stair(b, (cx, f + 2, dz - 1), 'minecraft:stone_brick_stairs', 'south')                 # seat
    fill(b, cx, f + 2, dz, cx, f + 5, dz, 'minecraft:chiseled_stone_bricks')             # back
    put(b, (cx - 1, f + 2, dz - 1), 'minecraft:andesite_wall')                           # arms
    put(b, (cx + 1, f + 2, dz - 1), 'minecraft:andesite_wall')
    for x in (x0 + 7, x1 - 7):
        chain(b, x, f + 10, wall_top - 2, (z0 + dz) // 2)
        lantern(b, (x, f + 9, (z0 + dz) // 2), hanging=True)
    chest(b, (x0 + 2, f + 1, z0 + 3), 'east', LOOT)


def arena(b, f, dz, wall_top):
    """A dueling arena made entirely of earth: a gallery at floor level behind the doors, a pit
    three blocks down lined with earth, balconies overlooking it on three sides."""
    x0, z0, x1, z1 = PALACE
    ix0, ix1, iz1 = x0 + 2, x1 - 2, z1 - 2
    gz0, gz1 = dz + 2, dz + 3                         # gallery
    pz0 = gz1 + 1                                     # pit starts
    fill_tex(b, ix0 - 1, f - 4, gz1, ix1 + 1, f, iz1 + 1, EARTH, salt=70)
    fill(b, ix0, f, gz0, ix1, f, gz1, 'minecraft:polished_andesite')
    air(b, ix0, f - 2, pz0, ix1, f, iz1)
    # earth lining up the arena walls to balcony height
    for x in range(ix0 - 1, ix1 + 2):
        for z in range(pz0 - 1, iz1 + 2):
            if x in (ix0 - 1, ix1 + 1) or z == iz1 + 1:
                fill_tex(b, x, f + 1, z, x, f + 4, z, EARTH, salt=71)
    # steps down from the gallery into the pit
    cx = (AV_X0 + AV_X1) // 2
    for x in range(cx - 1, cx + 2):
        stair(b, (x, f - 1, pz0), 'minecraft:mud_brick_stairs', 'north')
        stair(b, (x, f - 2, pz0 + 1), 'minecraft:mud_brick_stairs', 'north')
        put(b, (x, f - 2, pz0), 'minecraft:packed_mud')
    # balconies at f+4 along west, east and above the gallery, railed with stone brick walls
    by = f + 4
    for z in range(gz0, iz1 + 1):
        fill(b, ix0, by, z, ix0 + 1, by, z, 'minecraft:polished_andesite')
        fill(b, ix1 - 1, by, z, ix1, by, z, 'minecraft:polished_andesite')
        if z >= pz0:
            put(b, (ix0 + 2, by + 1, z), 'minecraft:stone_brick_wall')
            put(b, (ix1 - 2, by + 1, z), 'minecraft:stone_brick_wall')
    fill(b, ix0, by, gz0, ix1, by, gz1, 'minecraft:polished_andesite')
    for x in range(ix0 + 2, ix1 - 1):
        put(b, (x, by + 1, gz1), 'minecraft:stone_brick_wall')
    # a ladder from the gallery floor up the dividing wall, through a hole in the balcony
    lx = cx + 4
    for y in range(f + 1, by + 1):
        put(b, (lx, y, gz0), 'minecraft:ladder', {'facing': 'south', 'waterlogged': 'false'})
    for x in (ix0 + 6, ix1 - 6):
        chain(b, x, f + 10, wall_top - 2, (pz0 + iz1) // 2)
        lantern(b, (x, f + 9, (pz0 + iz1) // 2), hanging=True)
    chest(b, (ix1, f + 1, gz0), 'west', LOOT)


def sky(b):
    """Explicit air over the whole spire up to TOP wherever nothing is built, so a mountain
    slope rising above the sampled surface cannot bury the terraces."""
    x0, z0, x1, z1 = SPIRE
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            for y in range(T1 + 1, TOP + 1):
                if (x, y, z) not in b:
                    b[(x, y, z)] = ('minecraft:air', None, None)


def main():
    b = {}
    terrain(b)
    terraces(b)
    bridge(b)
    gates(b)
    districts(b)
    pads = chute(b)
    palace(b)
    sky(b)
    ents = [entity(p[0] + 0.5, p[1] + 1.0, p[2] + 0.5, 'minecraft:minecart') for p in (pads[0], pads[-1])]
    problems = write_structure('omashu', b, ents)
    x0, z0, x1, z1 = PALACE
    # Sealed interiors, sectioned so the open side faces the default camera (+z, -x):
    # the throne room without the dividing wall, the arena hall without the back wall, and the
    # west chute without the T2 terrace edge in front of it. Render with --maxy 20 to drop the roof.
    write_structure('omashu_palace_throne', section(b, None, x0, T3 - 5, z0, x1, TOP, z0 + 8),
                    out_dir=REVIEW, check_gates=False)
    write_structure('omashu_palace_arena', section(b, None, x0, T3 - 5, z0 + 11, x1, TOP, z1 - 2),
                    out_dir=REVIEW, check_gates=False)
    write_structure('omashu_chute_west', section(b, None, 35, T1 - 2, 48, 40, T3 + 5, 80),
                    out_dir=REVIEW, check_gates=False)
    print('chute pads at', pads)
    raise SystemExit(1 if problems else 0)


if __name__ == '__main__':
    main()
```

- [ ] **Step 2: Generate and read the audit**

```bash
python build_scripts/earth/generate_omashu.py
```

Expected:

```
omashu                   102x 59x102   329719 cells  136125 non-air   41 block types   2 entities    936980 bytes  ok
omashu_palace_throne      25x 28x  9 ...  ok
omashu_palace_arena       25x 28x  8 ...  ok
omashu_chute_west          6x 20x 33 ...  ok
chute pads at [(36, 36, 51), (36, 30, 64), (37, 24, 77), (58, 24, 28)]
```

Exit 0. The four pads must be printed: S3 (T3), S2 (T2), S1 and S0 (T1). The ~330k cells are mostly explicit air (the gorge and the sky over the spire); that is what keeps a mountainside from burying the city, and the file is under 1 MB.

- [ ] **Step 3: Worldgen JSON**

`.../worldgen/structure/earth_omashu.json`:

```json
{
  "type": "minecraft:jigsaw",
  "biomes": "#avatarbending:has_structure/earth_omashu",
  "step": "surface_structures",
  "spawn_overrides": {},
  "terrain_adaptation": "none",
  "start_pool": "avatarbending:earth_omashu",
  "size": 1,
  "start_height": { "absolute": -24 },
  "project_start_to_heightmap": "WORLD_SURFACE_WG",
  "max_distance_from_center": 116,
  "use_expansion_hack": false
}
```

`.../worldgen/structure_set/earth_omashu.json`:

```json
{
  "structures": [ { "structure": "avatarbending:earth_omashu", "weight": 1 } ],
  "placement": { "type": "minecraft:random_spread", "spacing": 80, "separation": 32, "salt": 741230302 }
}
```

`.../worldgen/template_pool/earth_omashu.json`:

```json
{
  "fallback": "minecraft:empty",
  "elements": [
    {
      "weight": 1,
      "element": {
        "element_type": "minecraft:single_pool_element",
        "location": "avatarbending:earth/omashu",
        "processors": "minecraft:empty",
        "projection": "rigid"
      }
    }
  ]
}
```

`.../tags/worldgen/biome/has_structure/earth_omashu.json`:

```json
{ "replace": false, "values": [ "minecraft:stony_peaks", "minecraft:windswept_hills", "minecraft:windswept_gravelly_hills" ] }
```

- [ ] **Step 4: GameTest**

Append to `EarthWorldDataGameTests`:

```java
    @GameTest(template = "empty")
    public static void omashuLoads(GameTestHelper helper) {
        assertStructureLoads(helper, "earth_omashu", "earth/omashu");
        helper.succeed();
    }
```

Run `runGameTestServer` → green.

- [ ] **Step 5: Textured renders, including the mandatory palace cuts**

```bash
python .claude/skills/rendering-minecraft-structures/textured/export_assets.py \
  src/main/resources/data/avatarbending/structures/earth/omashu.nbt \
  build/earth_review/omashu_palace_throne.nbt build/earth_review/omashu_palace_arena.nbt \
  build/earth_review/omashu_chute_west.nbt \
  --jar C:/Users/alonl/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar \
  --mod src/main/resources/assets/avatarbending
R=.superpowers/sdd/phase-3/renders
python build_scripts/render_textured.py omashu.nbt --out $R --hide water --timeout 300 --suffix _overview
python build_scripts/render_textured.py omashu.nbt --out $R --hide water --yaw 3.84 --pitch 0.35 --timeout 300 --suffix _bridge
python build_scripts/render_textured.py omashu.nbt --out $R --cut x --hide water --timeout 300 --suffix _cut_x
python build_scripts/render_textured.py omashu.nbt --out $R --cut z --hide water --timeout 300 --suffix _cut_z
python build_scripts/render_textured.py omashu_palace_throne.nbt --out $R --maxy 20 --suffix _cut
python build_scripts/render_textured.py omashu_palace_arena.nbt --out $R --maxy 20 --suffix _cut
python build_scripts/render_textured.py omashu_chute_west.nbt --out $R --yaw 1.9 --pitch 0.45 --suffix _side
```

All `(ok)`. Read all seven PNGs and write what each shows. Check explicitly:
- `_overview` / `_bridge`: a spire inside a gorge ring, a single narrow bridge to a gate in a tall wall, three terraces stepping up to a green-roofed palace at the back; roofs green throughout; the emblem legible over gate 1.
- `_cut_x` (cuts through x 51, i.e. down the avenue): the three gates in section, each a 2-thick slab 9 tall; the palace interior — throne room, dividing wall, arena pit — visible in the cut.
- `omashu_palace_throne_cut`: tall bare stone hall; a dais with a stair front; a stone-brick-stair seat with andesite-wall arms and a chiselled back; two hanging lanterns on chains; a chest; no door blocks anywhere, only the earthbent slabs.
- `omashu_palace_arena_cut`: a gallery floor, a pit three blocks down with earth floor and earth-lined walls, steps into the pit, balconies on both side walls and over the gallery with stone-brick-wall railings, a ladder up, lanterns on chains.
- `omashu_chute_west_side`: the trough stepping down one block every two (ascending rail, flat rail), slab floor, wall-block sides, pads under the flat rails at the stations with their chevrons pointing uphill (north), the viaduct under the upper leg and the cutting through T2 for the lower one.
- Nothing floating, nothing buried, no magenta.

- [ ] **Step 6: Flythrough (earth spec 4 rendering note)**

Create `build_scripts/earth/render_omashu_flythrough.py`:

```python
"""MP4 flythrough of Omashu (earth spec 4 rendering note: "Run render_flythrough.py on the mountain
city as a whole; a terraced hillside city is exactly the kind of build that audits clean building
by building and reads as chaos in motion").

    python build_scripts/earth/render_omashu_flythrough.py --probe      # 4 stills, check first
    python build_scripts/earth/render_omashu_flythrough.py --out .superpowers/sdd/phase-3/renders/omashu_flythrough.mp4

build_scripts/render_flythrough.py is the shared copy (identical to Plan 1E's, never edited here).
Its camera path is Diagon Alley's street dolly, which means nothing on a spire, so this script
supplies earth's own path and hands it to that file's page driver, render_flythrough._run(),
unchanged. The template must already be exported into the textured viewer's build dir
(export_assets.py) -- and checked for missing textures with build_scripts/render_textured.py,
because _run's own __missing check never fires (Sets serialise as {}; Plan 1E deferred finding).

Frames land in build/video/frames/f%05d.png; the MP4 goes to --out.
"""
import argparse
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.dirname(HERE))          # build_scripts/
import render_flythrough as rf                     # noqa: E402

# Keep in step with generate_omashu.py
C, GRADE, T3 = 52, 24, 36
GATE1_Z = 26


def smoothstep(a, b, t):
    t = max(0.0, min(1.0, t))
    return a + (b - a) * t * t * (3.0 - 2.0 * t)


def build_path(frames):
    """A: one full descending orbit of the whole city (establishing, gorge and rim included).
    B: drop in over the rim on the north side and come down the bridge to gate 1.
    C: rise over the gate and the terraces toward the palace on the tallest hill."""
    path = []
    a_end, b_end = int(frames * 0.5), int(frames * 0.78)
    for i in range(frames):
        if i < a_end:
            t = i / float(max(1, a_end - 1))
            ang = -math.pi / 2 + 2 * math.pi * t
            radius = smoothstep(95.0, 70.0, t)
            eye = (C + radius * math.cos(ang), smoothstep(80.0, 55.0, t), C + radius * math.sin(ang))
            pivot = (C, T3, C + 4)
        elif i < b_end:
            t = (i - a_end) / float(max(1, b_end - a_end - 1))
            eye = (C, smoothstep(55.0, GRADE + 4.0, t), smoothstep(-25.0, GATE1_Z - 14.0, t))
            pivot = (C, GRADE + 6.0, GATE1_Z)
        else:
            t = (i - b_end) / float(max(1, frames - b_end - 1))
            eye = (C, smoothstep(GRADE + 4.0, T3 + 26.0, t), smoothstep(GATE1_Z - 14.0, GATE1_Z + 2.0, t))
            pivot = (C, smoothstep(GRADE + 6.0, T3 + 8.0, t), smoothstep(GATE1_Z, 62.0, t))
        path.append((eye, pivot))
    return path


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('--nbt', default='omashu.nbt')
    ap.add_argument('--out')
    ap.add_argument('--width', type=int, default=1280)
    ap.add_argument('--height', type=int, default=720)
    ap.add_argument('--fps', type=int, default=24)
    ap.add_argument('--seconds', type=float, default=16.0)
    ap.add_argument('--port', type=int, default=8749)
    ap.add_argument('--probe', action='store_true', help='render 4 stills only')
    args = ap.parse_args()
    if not os.path.exists(os.path.join(rf.VIEWER, args.nbt)):
        sys.exit('export %s into %s first (export_assets.py)' % (args.nbt, rf.VIEWER))
    frames = int(args.seconds * args.fps)
    path = build_path(frames)
    if args.probe:
        path = [path[int(frames * f)] for f in (0.10, 0.40, 0.65, 0.95)]
    return rf._run(args, path, None)


if __name__ == '__main__':
    raise SystemExit(main())
```

```bash
python build_scripts/earth/render_omashu_flythrough.py --probe
```

Expected: `omashu.nbt is 102x59x102 ...`, `meshing... ready`, four frames in `build/video/frames/`, `probe only; ...`. Read the four PNGs in `build/video/frames/` — orbit, approach, bridge, rise toward the palace — and fix `build_path` if a shot is inside rock or pointed at sky. Then the full run:

```bash
python build_scripts/earth/render_omashu_flythrough.py --out .superpowers/sdd/phase-3/renders/omashu_flythrough.mp4
cp build/video/frames/f00060.png build/video/frames/f00180.png build/video/frames/f00250.png build/video/frames/f00330.png .superpowers/sdd/phase-3/renders/
```

Expected: `wrote .../omashu_flythrough.mp4`. Read the four copied frames and describe the city in motion terms: does the terraced hillside read as one city climbing to the palace, or as chaos (roofs colliding, streets that go nowhere, the chute crossing doors)? Fix and re-render if the latter.

- [ ] **Step 7: Commit**

```bash
git add build_scripts/earth/generate_omashu.py build_scripts/earth/render_omashu_flythrough.py \
        src/main/resources/data/avatarbending/structures/earth/omashu.nbt \
        src/main/resources/data/avatarbending/worldgen/structure/earth_omashu.json \
        src/main/resources/data/avatarbending/worldgen/structure_set/earth_omashu.json \
        src/main/resources/data/avatarbending/worldgen/template_pool/earth_omashu.json \
        src/main/resources/data/avatarbending/tags/worldgen/biome/has_structure/earth_omashu.json \
        src/main/java/com/avatarbending/gametest/earth/EarthWorldDataGameTests.java
git commit -m "feat(worldgen): add Omashu -- gorge, bridge, three earthbent gates, delivery chute, earthbent palace

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 8: The Earth Rumble arena, and whole-plan verification

Earth spec 4, "Earth Rumble Arena (rare, underground)": an enormous cavern hollowed out of deepslate and tuff, reached by a stair shaft from a Gaoling-style marketplace (ornately decorated shopfronts, expansive estates on the outskirts); a raised rectangular ring of polished andesite and smooth stone ringed by a recessed pit two blocks down; concentric tiers of stone brick stairs and slabs cut back into the cavern wall, the innermost row deliberately built cracked and broken; verdant froglights hung from the ceiling on chains with glow lichen and amethyst massed around them; a back passage large enough for a badgermole; Adept loot. Entirely interior: cut renders only.

Layout (constants in `generate_earth_rumble.py`): footprint 50 x 47 x 50. Cavern: a superellipse (p = 4, radius 23 — a rounded rectangle that follows the rectangular seating) from floor y 3 to a dome peaking at y 20, inside a solid deepslate/tuff shell 0–23. Ring 15 x 15 at the centre, one block proud; pit band 3 wide, 2 deep, with a little rubble; four seating tiers at Chebyshev distance 12–19, tier 0 broken; solid rock concourse behind the top tier; the host's booth with an emblem and the Adept chest at the top of the north tiers; the badgermole passage 5 x 5 out through the south wall to the template edge. Shaft: 7 x 7 in the north-west corner, a spiral stair round a froglight-lit core from the concourse (y 8) to the plaza (y 36), entered from the cavern by a short tunnel. Marketplace at y 36: flagstone plaza with a chiselled avenue, a bamboo-roofed pavilion over the shaft, four ornate upper-rank shopfronts (one with an Adept chest), two middle-rank houses, three market stalls, and a walled upper-rank estate on the outskirts.

Placement: `start_height` −36 puts the plaza (local y 36) on the surface; the biome is sampled at the sunk start position (verified), so the arena appears where the ground 36 below is plains-family (`plains`, `sunflower_plains`, `meadow` — Earth's plains per master spec 9; savanna is Fire's). `terrain_adaptation` `none` (the template is its own shell; a beard would carve natural rock around the cavern). `underground_structures` step; 5 chunks clear of villages, whose plains it shares; spacing 64 / separation 24.

**Files:**
- Create: `build_scripts/earth/generate_earth_rumble.py`
- Create (generated, committed): `src/main/resources/data/avatarbending/structures/earth/earth_rumble.nbt`
- Create: `data/avatarbending/worldgen/structure/earth_rumble.json`, `structure_set/earth_rumble.json`, `template_pool/earth_rumble.json`, `tags/worldgen/biome/has_structure/earth_rumble.json`
- Modify: `EarthWorldDataGameTests.java`

**Interfaces:**
- Consumes: Tasks 1, 6; loot `avatarbending:chests/earth_rumble_adept`.
- Produces: template `avatarbending:earth/earth_rumble`; worldgen id `avatarbending:earth_rumble`.

- [ ] **Step 1: Write the generator**

Create `build_scripts/earth/generate_earth_rumble.py`:

```python
"""Earth Rumble arena -- the rare underground tournament cavern (earth spec 4, "Earth Rumble
Arena"), with its Gaoling-style marketplace on the surface above.

    python build_scripts/earth/generate_earth_rumble.py

Writes src/main/resources/data/avatarbending/structures/earth/earth_rumble.nbt (one rigid
jigsaw start piece, 50 x 47 x 50) and review sections under build/earth_review/.

Canon carried into blocks (wiki *Earth Rumble*, *Gaoling*):
  * an enormous cavern hollowed out of deepslate and tuff, reached by a stair shaft from a
    Gaoling-style marketplace above -- ornately decorated shopfronts, an estate on the outskirts;
  * a raised rectangular ring of polished andesite and smooth stone, encircled by a recessed pit
    two blocks down;
  * concentric tiers of stone brick stairs and slabs cut back into the cavern wall, the innermost
    row deliberately built cracked and broken (the front rows are regularly destroyed by rocks
    flying out of the ring);
  * verdant froglights hung from the ceiling on chains (the closest vanilla read for glowing
    green crystals), glow lichen and amethyst clusters massed around them;
  * a back passage large enough for a badgermole -- how the ring gets cleared between bouts.

ENTIRELY INTERIOR: review only with cut renders and the sections this script writes.
Local y=GROUND is the marketplace ground layer; the structure JSON sets start_height -GROUND.
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from earth_nbt import (REVIEW, air, chain, chest, emblem, fill, fill_tex, lantern, noise, put,
                       section, slab, stair, tex, write_structure)
from ek_parts import RANKS, house, lantern_post, street

N = 50                 # footprint 50 x 50
C = 25                 # cavern centre
FLOOR = 3              # cavern floor block y (walk level FLOOR+1)
CEIL = 20              # highest air y of the cavern dome at its centre
GROUND = 36            # marketplace ground block y
TOP = GROUND + 10
RING = 7               # ring half-width: x/z C-7..C+7 (15 x 15)
PIT = 10               # pit outer half-width (a 3-wide pit band round the ring)
LOOT = 'avatarbending:chests/earth_rumble_adept'

CAVE = [('minecraft:deepslate', 4), ('minecraft:tuff', 3), ('minecraft:cobbled_deepslate', 1)]
FLOOR_MIX = [('minecraft:tuff', 3), ('minecraft:deepslate', 2), ('minecraft:gravel', 1)]
SEAT = 'minecraft:stone_brick_stairs'
SEAT_BROKEN = [('minecraft:cracked_stone_bricks', 3), ('minecraft:cobblestone', 2),
               ('minecraft:stone_brick_slab', 2), ('minecraft:air', 2)]


def norm(dx, dz):
    """Superellipse (p=4): a rounded-rectangle cavern that follows the rectangular seating."""
    return (dx ** 4 + dz ** 4) ** 0.25


def cavern(b):
    fill_tex(b, 0, 0, 0, N - 1, CEIL + 3, N - 1, CAVE, salt=1)
    for x in range(N):
        for z in range(N):
            r = norm(x - C, z - C)
            if r <= 23.0:
                put(b, (x, FLOOR, z), tex(FLOOR_MIX, x, FLOOR, z, 2))
                dome = CEIL - int(4 * (r / 23.0) ** 2)
                air(b, x, FLOOR + 1, z, x, dome, z)


def ring_and_pit(b):
    for x in range(C - PIT, C + PIT + 1):
        for z in range(C - PIT, C + PIT + 1):
            cheb = max(abs(x - C), abs(z - C))
            if cheb <= RING:
                fill(b, x, 1, z, x, FLOOR, z, 'minecraft:polished_andesite')
                top = 'minecraft:smooth_stone' if (x + z) % 2 == 0 else 'minecraft:polished_andesite'
                put(b, (x, FLOOR + 1, z), top)                                  # raised ring
                if cheb == RING:
                    put(b, (x, FLOOR + 1, z), 'minecraft:polished_andesite')
            else:                                                               # recessed pit
                put(b, (x, FLOOR - 2, z), tex(FLOOR_MIX, x, FLOOR - 2, z, 3))
                air(b, x, FLOOR - 1, z, x, FLOOR, z)
                if noise(x, 0, z, 4) < 0.12:
                    put(b, (x, FLOOR - 1, z), tex(SEAT_BROKEN[:2], x, FLOOR - 1, z, 5))  # debris


def seating(b):
    """Four tiers, rectangular, facing the ring on all four sides. Tier 0 is broken."""
    for x in range(N):
        for z in range(N):
            dx, dz = x - C, z - C
            cheb = max(abs(dx), abs(dz))
            if norm(dx, dz) > 23.0:
                continue
            for tier in range(4):
                seat_d, back_d = 12 + 2 * tier, 13 + 2 * tier
                y = FLOOR + 1 + tier
                if cheb not in (seat_d, back_d):
                    continue
                fill(b, x, FLOOR + 1, z, x, y - 1, z, 'minecraft:stone_bricks')
                if abs(dx) >= abs(dz):
                    outward = 'east' if dx > 0 else 'west'
                else:
                    outward = 'south' if dz > 0 else 'north'
                if cheb == seat_d:
                    stair(b, (x, y, z), SEAT, outward)          # the back of the seat is outward
                else:
                    slab(b, (x, y, z), 'minecraft:stone_brick_slab', 'top')
                if tier == 0 and noise(x, y, z, 6) < 0.45:
                    block = tex(SEAT_BROKEN, x, y, z, 7)
                    if block == 'minecraft:stone_brick_slab':
                        slab(b, (x, y, z), block, 'bottom')
                    else:
                        put(b, (x, y, z), block)
            # solid rock behind the top tier, cut back into the cavern wall
            if cheb > 19:
                fill(b, x, FLOOR + 1, z, x, FLOOR + 4, z, tex(CAVE, x, 0, z, 8))


def lights(b):
    """Verdant froglights on chains from the dome, glow lichen and amethyst massed around them."""
    spots = [(C, C), (C - 9, C - 9), (C + 9, C - 9), (C - 9, C + 9), (C + 9, C + 9),
             (C, C - 15), (C, C + 15), (C - 15, C), (C + 15, C)]
    for i, (x, z) in enumerate(spots):
        r = norm(x - C, z - C)
        dome = CEIL - int(4 * (r / 23.0) ** 2)
        drop = 3 + (i * 5) % 4                                  # varied heights, not fence posts
        chain(b, x, dome - drop + 1, dome, z)
        put(b, (x, dome - drop, z), 'minecraft:verdant_froglight', {'axis': 'y'})
        for (ox, oz) in ((1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (-1, -1), (2, 0), (0, -2)):
            cx, cz = x + ox, z + oz
            cr = norm(cx - C, cz - C)
            cdome = CEIL - int(4 * (cr / 23.0) ** 2)
            if noise(cx, cdome, cz, 9) < 0.55:
                put(b, (cx, cdome, cz), 'minecraft:glow_lichen',
                    {'up': 'true', 'down': 'false', 'north': 'false', 'south': 'false',
                     'east': 'false', 'west': 'false', 'waterlogged': 'false'})
            elif noise(cx, cdome, cz, 10) < 0.5:
                put(b, (cx, cdome, cz), 'minecraft:amethyst_cluster',
                    {'facing': 'down', 'waterlogged': 'false'})
    # amethyst clusters on the rock behind the top tier
    for x in range(N):
        for z in range(N):
            if 20 <= max(abs(x - C), abs(z - C)) <= 21 and norm(x - C, z - C) <= 23.0 \
                    and noise(x, 5, z, 11) < 0.12:
                put(b, (x, FLOOR + 5, z), 'minecraft:amethyst_cluster',
                    {'facing': 'up', 'waterlogged': 'false'})


def badgermole_passage(b):
    """A 5 wide x 5 tall tunnel from the south wall of the cavern out to the template edge."""
    for z in range(C + 18, N):
        air(b, C - 2, FLOOR + 1, z, C + 2, FLOOR + 5, z)
        fill_tex(b, C - 2, FLOOR, z, C + 2, FLOOR, z, FLOOR_MIX, salt=12)
        for x in (C - 2, C + 2):
            if noise(x, FLOOR + 5, z, 13) < 0.5:
                put(b, (x, FLOOR + 5, z), tex(CAVE, x, FLOOR + 5, z, 14))   # rough edges


def announcer_booth(b):
    """The host's booth at the top of the north tiers, with the Adept scroll chest."""
    x0, z0 = C - 3, C - 21
    fill(b, x0, FLOOR + 4, z0, x0 + 6, FLOOR + 4, z0 + 2, 'minecraft:polished_andesite')
    air(b, x0, FLOOR + 5, z0, x0 + 6, FLOOR + 8, z0 + 2)
    for x in range(x0, x0 + 7):
        put(b, (x, FLOOR + 5, z0 + 2), 'minecraft:stone_brick_wall')
    emblem(b, C, FLOOR + 9, z0 - 1, 'x', 3, 'minecraft:chiseled_stone_bricks', 'minecraft:gold_block')
    chest(b, (x0 + 1, FLOOR + 5, z0), 'south', LOOT)
    lantern(b, (x0 + 5, FLOOR + 5, z0))


SHAFT = (1, 1)          # outer 7x7 of the stair shaft: x 1..7, z 1..7 (north-west corner)


def _shaft_ring():
    """The 16 cells round the shaft's 3x3 core, walked clockwise, and each step's heading."""
    x0, z0 = SHAFT
    ring = ([(x0 + 1 + i, z0 + 1) for i in range(4)] + [(x0 + 5, z0 + 1 + i) for i in range(4)]
            + [(x0 + 5 - i, z0 + 5) for i in range(4)] + [(x0 + 1, z0 + 5 - i) for i in range(4)])
    heading = ['east'] * 4 + ['south'] * 4 + ['west'] * 4 + ['north'] * 4
    return ring, heading


def stair_shaft(b):
    """A 7x7 shaft from the cavern's back concourse (walk level FLOOR+5, behind the top tier) up
    to the marketplace: a spiral stair round a solid 3x3 core lit with froglights, entered from
    the cavern through a short tunnel on the shaft's east side."""
    x0, z0 = SHAFT
    base = FLOOR + 4                                   # shaft floor block = concourse floor
    fill(b, x0, base, z0, x0 + 6, GROUND, z0 + 6, 'minecraft:stone_bricks')
    air(b, x0 + 1, base + 1, z0 + 1, x0 + 5, GROUND + 3, z0 + 5)
    fill(b, x0 + 2, base + 1, z0 + 2, x0 + 4, GROUND - 1, z0 + 4, 'minecraft:stone_bricks')
    for y in range(base + 3, GROUND - 1, 6):
        put(b, (x0 + 3, y, z0 + 2), 'minecraft:verdant_froglight', {'axis': 'y'})
        put(b, (x0 + 3, y, z0 + 4), 'minecraft:verdant_froglight', {'axis': 'y'})
    ring, heading = _shaft_ring()
    k, y = 5, base + 1
    while y <= GROUND:
        (x, z) = ring[k % 16]
        stair(b, (x, y, z), 'minecraft:stone_brick_stairs', heading[k % 16])
        y += 1
        k += 1
    # the tunnel from the east wall of the shaft to the cavern concourse
    air(b, x0 + 6, base + 1, z0 + 1, x0 + 12, base + 3, z0 + 2)
    fill(b, x0 + 6, base, z0 + 1, x0 + 12, base, z0 + 2, 'minecraft:stone_bricks')


def shaft_mouth(b):
    """Open the plaza above the last two steps for headroom, and rail the opening. Runs after
    marketplace(), whose plaza layer would otherwise seal the shaft."""
    x0, z0 = SHAFT
    ring, heading = _shaft_ring()
    k_last = 5 + (GROUND - (FLOOR + 5))
    (x, z) = ring[k_last % 16]
    stair(b, (x, GROUND, z), 'minecraft:stone_brick_stairs', heading[k_last % 16])
    for kk in (k_last - 2, k_last - 1):
        hx, hz = ring[kk % 16]
        put(b, (hx, GROUND, hz), 'minecraft:air')
        for (nx, nz) in ((hx + 1, hz), (hx - 1, hz), (hx, hz + 1), (hx, hz - 1)):
            if (nx, nz) not in [ring[(k_last - 2) % 16], ring[(k_last - 1) % 16], (x, z)]:
                put(b, (nx, GROUND + 1, nz), 'minecraft:stone_brick_wall')


def marketplace(b):
    """Gaoling-style marketplace: flagstone plaza, ornate shopfronts (upper-rank bamboo roofs,
    gold ridges), stalls, a pavilion over the shaft, and a walled estate on the outskirts."""
    g = GROUND
    fill_tex(b, 0, g, 0, N - 1, g, N - 1, RANKS['upper']['street'] + [('minecraft:stone_bricks', 1)], salt=20)
    air(b, 0, g + 1, 0, N - 1, TOP, N - 1)
    fill(b, 0, g, 24, N - 1, g, 26, 'minecraft:chiseled_stone_bricks')        # a bordered avenue
    # pavilion over the shaft: posts, a bamboo hip cap, open sides
    for (x, z) in ((0, 0), (8, 0), (0, 8), (8, 8)):
        fill(b, x, g + 1, z, x, g + 4, z, 'minecraft:stripped_spruce_log', {'axis': 'y'})
    for x in range(0, 9):
        for z in range(0, 9):
            if x in (0, 8) or z in (0, 8):
                slab(b, (x, g + 5, z), 'minecraft:bamboo_slab', 'bottom')
            else:
                put(b, (x, g + 5, z), 'minecraft:bamboo_planks')
    put(b, (4, g + 6, 4), 'minecraft:gold_block')
    lantern(b, (4, g + 4, 4), hanging=True)
    # ornate shopfronts along the north and south edges
    for i, x0 in enumerate((12, 21, 30, 39)):
        house(b, x0, 1, 7, 7, 'upper', 'south', salt=21 + i, y0=g)
        air(b, x0 + 2, g + 1, 7, x0 + 4, g + 2, 7)                            # open counter
        for x in range(x0 - 1, x0 + 8):
            slab(b, (x, g + 4, 8), 'minecraft:bamboo_slab', 'top')             # awning
        put(b, (x0 + 1, g + 1, 5), 'minecraft:barrel', {'facing': 'up', 'open': 'false'})
    for i, x0 in enumerate((12, 21)):
        house(b, x0, 32, 7, 7, 'middle', 'north', salt=31 + i, y0=g)
    chest(b, (13, g + 1, 2), 'south', LOOT)
    # market stalls down the avenue
    for x in (14, 24, 34):
        for (sx, sz) in ((x, 20), (x + 3, 20), (x, 22), (x + 3, 22)):
            fill(b, sx, g + 1, sz, sx, g + 2, sz, 'minecraft:spruce_fence')
        for sx in range(x, x + 4):
            for sz in range(20, 23):
                put(b, (sx, g + 3, sz), 'minecraft:green_wool' if (sx + sz) % 2 else 'minecraft:yellow_wool')
        put(b, (x + 1, g + 1, 21), 'minecraft:barrel', {'facing': 'up', 'open': 'false'})
        put(b, (x + 2, g + 1, 21), 'minecraft:composter', {'level': '0'})
    # the estate on the outskirts: a walled compound with one grand upper-rank house
    ex0, ez0, ex1, ez1 = 33, 31, 49, 49
    for x in range(ex0, ex1 + 1):
        for z in range(ez0, ez1 + 1):
            if x in (ex0, ex1) or z in (ez0, ez1):
                fill(b, x, g + 1, z, x, g + 3, z, 'minecraft:polished_andesite')
    air(b, ex0, g + 1, 38, ex0, g + 3, 40)
    house(b, 37, 35, 9, 9, 'upper', 'west', salt=40, y0=g)
    for (x, z) in ((4, 12), (4, 30), (44, 12)):
        lantern_post(b, x, g, z)


def main():
    b = {}
    cavern(b)
    ring_and_pit(b)
    seating(b)
    lights(b)
    badgermole_passage(b)
    announcer_booth(b)
    stair_shaft(b)
    marketplace(b)
    shaft_mouth(b)
    problems = write_structure('earth_rumble', b)
    write_structure('earth_rumble_cavern', section(b, None, 0, 0, 0, N - 1, CEIL + 3, N - 1),
                    out_dir=REVIEW, check_gates=False)
    write_structure('earth_rumble_shaft', section(b, None, 0, 0, 0, 10, TOP, 10),
                    out_dir=REVIEW, check_gates=False)
    raise SystemExit(1 if problems else 0)


if __name__ == '__main__':
    main()
```

- [ ] **Step 2: Generate and read the audit**

```bash
python build_scripts/earth/generate_earth_rumble.py
```

Expected:

```
earth_rumble              50x 47x 50    88088 cells   38922 non-air   37 block types   0 entities    231251 bytes  ok
earth_rumble_cavern       50x 24x 50 ...  ok
earth_rumble_shaft        11x 47x 11 ...  ok
```

Exit 0.

- [ ] **Step 3: Worldgen JSON**

`.../worldgen/structure/earth_rumble.json`:

```json
{
  "type": "minecraft:jigsaw",
  "biomes": "#avatarbending:has_structure/earth_rumble",
  "step": "underground_structures",
  "spawn_overrides": {},
  "terrain_adaptation": "none",
  "start_pool": "avatarbending:earth_rumble",
  "size": 1,
  "start_height": { "absolute": -36 },
  "project_start_to_heightmap": "WORLD_SURFACE_WG",
  "max_distance_from_center": 80,
  "use_expansion_hack": false
}
```

`.../worldgen/structure_set/earth_rumble.json`:

```json
{
  "structures": [ { "structure": "avatarbending:earth_rumble", "weight": 1 } ],
  "placement": {
    "type": "minecraft:random_spread",
    "spacing": 64,
    "separation": 24,
    "salt": 741230303,
    "exclusion_zone": { "other_set": "minecraft:villages", "chunk_count": 5 }
  }
}
```

`.../worldgen/template_pool/earth_rumble.json`:

```json
{
  "fallback": "minecraft:empty",
  "elements": [
    {
      "weight": 1,
      "element": {
        "element_type": "minecraft:single_pool_element",
        "location": "avatarbending:earth/earth_rumble",
        "processors": "minecraft:empty",
        "projection": "rigid"
      }
    }
  ]
}
```

`.../tags/worldgen/biome/has_structure/earth_rumble.json`:

```json
{ "replace": false, "values": [ "minecraft:plains", "minecraft:sunflower_plains", "minecraft:meadow" ] }
```

- [ ] **Step 4: GameTest**

Append to `EarthWorldDataGameTests`:

```java
    @GameTest(template = "empty")
    public static void earthRumbleLoads(GameTestHelper helper) {
        assertStructureLoads(helper, "earth_rumble", "earth/earth_rumble");
        helper.succeed();
    }
```

Run `runGameTestServer` → green.

- [ ] **Step 5: Textured renders — cut only, it is all interior**

```bash
python .claude/skills/rendering-minecraft-structures/textured/export_assets.py \
  src/main/resources/data/avatarbending/structures/earth/earth_rumble.nbt \
  build/earth_review/earth_rumble_cavern.nbt build/earth_review/earth_rumble_shaft.nbt \
  --jar C:/Users/alonl/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar \
  --mod src/main/resources/assets/avatarbending
R=.superpowers/sdd/phase-3/renders
python build_scripts/render_textured.py earth_rumble.nbt --out $R --suffix _market
python build_scripts/render_textured.py earth_rumble_cavern.nbt --out $R --cut z --suffix _cut_z
python build_scripts/render_textured.py earth_rumble_cavern.nbt --out $R --cut x --yaw 2.3 --suffix _cut_x
python build_scripts/render_textured.py earth_rumble_cavern.nbt --out $R --maxy 12 --pitch 1.0 --suffix _plan
python build_scripts/render_textured.py earth_rumble_shaft.nbt --out $R --cut z --dist 40 --suffix _cut
```

All `(ok)`. Read all five PNGs; write what each shows. Check:
- `_market`: a flagstone plaza, ornate bamboo-roofed shopfronts with awnings, stalls with green/yellow canopies, the pavilion over the shaft, the walled estate. (The cavern is invisible from here — correct.)
- `_cut_z`, `_cut_x`: a domed cavern; the raised ring with a two-deep pit around it; four tiers rising to the walls; the innermost row visibly broken (gaps, cracked bricks, cobble, dropped slabs) and rubble in the pit; froglights on chains at varied heights with lichen and amethyst around them — **judge density here**: lichen and amethyst must read as clusters around the lights, not a carpet over the dome; the booth with its emblem; the badgermole passage opening in the south wall.
- `_plan`: the ring, pit and tiers as clean concentric rectangles from above.
- `earth_rumble_shaft_cut`: the stair winding round the lit core from the concourse tunnel up to the plaza, headroom all the way, the railed opening at the top.

- [ ] **Step 6: Whole-plan verification**

```bash
python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew build --console=plain
python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain
python build_scripts/earth/generate_walled_town.py && python build_scripts/earth/generate_omashu.py && python build_scripts/earth/generate_earth_rumble.py
git status --short src/main/resources/data/avatarbending/structures/earth/
```

Expected: BUILD SUCCESSFUL (unit tests include `AwakeningVigilTest`, `EarthScrollFamiliesTest`, `EarthLootTablesTest`, `ClientBoundaryTest`); every GameTest passes — this plan adds 5 gate + 2 chute + 5 awakening + 5 data = 17; the three generators all exit 0; and regenerating produces **no** diff in the committed `.nbt` files (deterministic builds, `mtime=0`). List in the report every shared-file touch: `AvatarBending.java` (+2 lines), `en_us.json` (+20 keys), `.gitignore` (+4 lines, identical to 1E).

- [ ] **Step 7: Commit**

```bash
git add build_scripts/earth/generate_earth_rumble.py \
        src/main/resources/data/avatarbending/structures/earth/earth_rumble.nbt \
        src/main/resources/data/avatarbending/worldgen/structure/earth_rumble.json \
        src/main/resources/data/avatarbending/worldgen/structure_set/earth_rumble.json \
        src/main/resources/data/avatarbending/worldgen/template_pool/earth_rumble.json \
        src/main/resources/data/avatarbending/tags/worldgen/biome/has_structure/earth_rumble.json \
        src/main/java/com/avatarbending/gametest/earth/EarthWorldDataGameTests.java
git commit -m "feat(worldgen): add the underground Earth Rumble arena under a Gaoling marketplace

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

## Deviations

Every gameplay or content departure from the earth spec, labelled:

1. **Deviation — the awakening ceremony (P-20).** Canon names Master Yu's academy as the place, not a ceremony. The trial (stand on the courtyard stone barefoot and still for 10 s) is this mod's own, built from the spec's canon on bare feet and neutral jing. Same shape as 1E's brazier.
2. **Deviation — town wall height** (spec's own): 16 blocks, not Ba Sing Se's ~180.
3. **Deviation — Omashu scale.** "Thousands of homes" → a dense representative district (spec's own wording); the gorge is 24 deep and the bridge ~25 long, not canyon-scale; the three gates stand in sequence on the approach (bridgehead, T2 wall, palace front) — canon gives their size, not their positions.
4. **Deviation — "sunk look" of an open gate.** The open gate is not rendered and has no collision (it has gone into the ground) with a dust burst, rather than a visible sunken stub: a stack of 9 open blocks cannot show a single sill without a neighbour-dependent state.
5. **Deviation — gates and the awakening stone are unbreakable in survival** (strength −1). Canon: openable "only by skilled earthbenders"; a pickaxe must not be the palace key. The walls around them are ordinary stone and can be mined — Minecraft cannot seal a building against a pickaxe, and this plan does not try.
6. **Deviation — gate and chute actions are not world edits.** Opening/closing gates and launching carts post no Forge place/break events and write no edit-journal entries (they are mechanisms, like vanilla doors and powered rails). Cost if wrong: a claim mod cannot veto a gate opening inside a claim.
7. **Deviation — chute stopping points.** Canon: bending drives the cart "up a segment". Minecart physics cannot stop a ridden cart at the top of a segment, so `ChuteLiftTracker` parks a launched cart at the next loading pad. Downhill riders are never parked.
8. **Deviation — agrarian belt condition.** "If the town generates on flat ground with room outside the wall" is approximated by optional (3:1) `terrain_matching` jigsaw strips that appear only where the jigsaw fits them and follow the terrain; flatness itself is not tested.
9. **Deviation — biomes.** Vanilla has no "stone" settlement biome; Omashu uses the non-snowy stony/windswept mountain biomes, the town and arena the plains family. The arena's biome is sampled 36 below the surface (verified), so a cave-biome pocket there suppresses that spawn attempt.
10. **Deviation — Earth Rumble lighting.** Verdant froglights stand in for "glowing crystals" (the spec's own choice).
11. **Deviation — emblem placement.** The emblem is on the gatehouse above each main gate, not on the gate slab itself: a non-gate block inside the slab would not open with it.

## Deferred

| Item | Why | Owner |
|---|---|---|
| Conical straw hats on pegs (town) | the hat is 3D's item; no placeholder shipped; peg positions exported as `generate_walled_town.HAT_PEGS` | Plan 3D (Cross-plan request 3) |
| Dai Li items and the Earth Rumble belt in Omashu / Earth Rumble loot (P-4) | 3D's items; a loot table naming an unregistered item fails to load | Plan 3D (Cross-plan request 2) |
| Earth Rumble bracket fighters, announcer, open challenge; Dai Li patrols; EK soldiers; lavabending master's circuit | NPCs are master-spec Phase 5 (P-4); lavabending deferred (P-2) | Phase 5 |
| Badgermoles clearing the ring | the passage ships; the animals are 3D's (P-7) | Plan 3D |
| Ba Sing Se-scale 48-high wall structure | spec: "if it is ever built" | none |
| Creative tab for earth items | no tab exists on this branch | merger / 3D |
| `ability.avatarbending.<family>` lang names | abilities are 3B's | Plan 3B (Cross-plan request 4) |
| Hero sound cues on gate / awakening | Tier-1 vanilla now; `EarthSounds` is 3D's | Plan 3D may swap |

## Cross-plan requests

1. **To Plan 3B (abilities):** every earth ability that strikes a block must call `EarthPulses.deliver(level, hit.getBlockPos(), caster, kind)` on the struck block **before and regardless of** the bendability check — `earthbent_gate` and `earth_awakening_stone` classify `NEVER`, yet the gate must open when an ability hits it. Use `EarthPulseKind.RAISE` for Rock Column and `WAVE` for Earth Wave, so chute pads respond to exactly the spec's two abilities. Aim with `Targeting.lookBlock` (COLLIDER): that is what makes a shot at a chute rail land on the pad beneath it.
2. **To Plan 3D (equipment):** append your Dai Li items (rock gloves, rock shoes, surveyors' chains) as a new pool to `data/avatarbending/loot_tables/chests/earth_omashu_adept.json` and `earth_rumble_adept.json`, and the Earth Rumble belt to `earth_rumble_adept.json` (P-4). Do not touch the scroll pools; `EarthLootTablesTest` checks them.
3. **To Plan 3D:** after registering the conical straw hat (your `EarthItems.CONICAL_STRAW_HAT`, `avatarbending:conical_straw_hat`), add one armor-stand entity wearing it at each `HAT_PEGS` position in `build_scripts/earth/generate_walled_town.py` (use `earth_nbt.entity(x + 0.5, y, z + 0.5, 'minecraft:armor_stand', {...ArmorItems...})`), regenerate `walled_town.nbt`, and re-render per Task 6 Step 6.
4. **To Plan 3B:** add the 14 `ability.avatarbending.<family>` lang keys with the ability registrations (this plan adds only `item.avatarbending.scroll_<family>`).
5. **To Plan 3A (information, no change needed):** this plan's three blocks rely on P-13's default (not in `avatarbending:bendable` => `NEVER`) and are deliberately NOT appended to `unbendable.json`, because 3A's `EarthTagDataTest.everyValueIsVanillaNamespaced` allows only `minecraft:` entries there. Keep `bendable` free of any tag that could include `avatarbending:` blocks; `EarthbentGateGameTests.gateIsUnbendableAndDropsNothing` guards it.
6. **To Plan 3D:** `EarthItems.java` is created by this plan (Task 2); append to it, do not recreate it.

## API verification

Everything used here that is not already used on this branch, checked against `build/createMcpToSrg/output.tsrg` (official names/descriptors), the Forge 47.4.23 sources jar, or `javap` on `forge-1.20.1-47.4.23_mapped_official_1.20.1.jar` (bytecode for constants and bodies). Vanilla data files checked in `versions/1.20.1/client.jar` / `client-extra.jar`.

| API / fact | Where verified | Verdict |
|---|---|---|
| `BlockBehaviour.Properties.of/mapColor(MapColor)/instrument/strength(F,F)/sound/noLootTable/pushReaction` | tsrg | ✅ |
| `MapColor.STONE`, `NoteBlockInstrument.BASEDRUM`, `SoundType.STONE`, `PushReaction.BLOCK` | tsrg | ✅ |
| `BlockBehaviour.getShape/getCollisionShape(BlockState,BlockGetter,BlockPos,CollisionContext)`, `getRenderShape(BlockState)`, `tick(BlockState,ServerLevel,BlockPos,RandomSource)`, `rotate(BlockState,Rotation)`, `mirror(BlockState,Mirror)` | tsrg | ✅ (deprecated-for-callers, overridable) |
| `Block.createBlockStateDefinition`, `registerDefaultState`, `getStateForPlacement(BlockPlaceContext)`, `UPDATE_ALL`, `UPDATE_CLIENTS` | tsrg | ✅ |
| `BlockStateProperties.OPEN`, `HORIZONTAL_FACING`; `BooleanProperty`, `DirectionProperty` | tsrg | ✅ |
| `Shapes.empty()/block()`, `VoxelShape.isEmpty()`, `RenderShape.INVISIBLE/MODEL` | tsrg | ✅ |
| `LevelAccessor.scheduleTick(BlockPos,Block,int)` | tsrg | ✅ |
| `Level.setBlock(BlockPos,BlockState,int)`, `getEntities(Entity,AABB,Predicate)`, `getEntitiesOfClass(Class,AABB,Predicate)`, `destroyBlock(BlockPos,boolean)`, `getGameTime()`, `dimension()`, `playSound(Player,BlockPos,SoundEvent,SoundSource,float,float)` | tsrg, javap | ✅ |
| `ServerLevel.getEntity(UUID)`, `sendParticles(ParticleOptions,DDDIDDDD)`, `getStructureManager()` → `StructureTemplateManager` | tsrg | ✅ |
| `AABB(BlockPos)`, `inflate(double)`, `minmax(AABB)`, `intersects(AABB)` | tsrg | ✅ |
| `Direction.getStepX/getStepZ`, `Rotation.rotate(Direction)`, `Mirror.getRotation(Direction)`, `BlockState.rotate(Rotation)` | tsrg | ✅ |
| `BlockPlaceContext.getHorizontalDirection()` | tsrg | ✅ |
| `BaseRailBlock.isRail(BlockState)`; `BaseRailBlock.onPlace` skips `updateState` when the old state is the same block | tsrg; javap bytecode (`is` / `ifne`) | ✅ |
| `RailBlock.SHAPE`, `RailShape.ASCENDING_EAST/EAST_WEST`, `Blocks.RAIL`, `EntityType.MINECART`, `Minecart` | tsrg | ✅ |
| `AbstractMinecart.setDeltaMovement/getDeltaMovement`, `applyNaturalSlowdown` (0.997 ridden / 0.96 empty), movement clamped by `getMaxSpeedWithRail` | tsrg; javap constants | ✅ |
| `IForgeAbstractMinecart.getCurrentRailPosition()` (rail pos or the block below if that is a rail) | Forge sources | ✅ |
| `TickEvent.LevelTickEvent` (`level`, `phase`), `TickEvent.PlayerTickEvent` | Forge sources | ✅ |
| `ForgeRegistries.BLOCKS/ITEMS`, `DeferredRegister`, `RegistryObject`, `BlockItem(Block, Item.Properties)` | Forge sources; tsrg | ✅ |
| `ServerPlayer.serverLevel()`, `displayClientMessage(Component,boolean)`; `LivingEntity.getItemBySlot/setItemSlot(EquipmentSlot,…)`; `EquipmentSlot.FEET`; `Items.LEATHER_BOOTS` | tsrg | ✅ |
| `Entity.blockPosition/position/getUUID/tickCount/isAlive/isSpectator/discard/moveTo/setPos/getBoundingBox` | tsrg | ✅ |
| `Vec3.ZERO`, `distanceToSqr(Vec3)`, `horizontalDistance()` | tsrg | ✅ |
| `BlockParticleOption(ParticleType,BlockState)`, `ParticleTypes.BLOCK` | tsrg | ✅ |
| `SoundEvents.RAVAGER_STEP/GRINDSTONE_USE/STONE_BREAK/STONE_PLACE` (type `SoundEvent`) | javap | ✅ |
| `Component.translatable(String, Object...)` | tsrg | ✅ |
| `GameTest.timeoutTicks`; `GameTestHelper.spawn(EntityType,Vec3)`, `spawnWithNoFreeWill`, `runAfterDelay`, `relativePos`, `getEntities(EntityType,BlockPos,double)`, `assertFalse(boolean,String)` | javap; tsrg | ✅ |
| `StructureTemplateManager.get(ResourceLocation)` → `Optional<StructureTemplate>`; `StructureTemplate.getSize()` → `Vec3i` | tsrg | ✅ |
| `MinecraftServer.getLootData()` → `LootDataManager`; `LootDataResolver.getLootTable(ResourceLocation)` (default method); `LootTable.EMPTY` | tsrg | ✅ |
| `Registries.STRUCTURE/STRUCTURE_SET/TEMPLATE_POOL/BIOME`, `RegistryAccess.registryOrThrow`, `Registry.containsKey(ResourceLocation)`, `Registry.getTag(TagKey)`, `TagKey.create`, `HolderSet.size()` | tsrg | ✅ |
| `StructureBlockEntity.MAX_SIZE_PER_AXIS = 48` (UI only) | javap -constants | ✅ |
| `ChunkGenerator.createReferences` radius 8 chunks | javap bytecode | ✅ |
| `JigsawStructure`: `size` 0..7, `max_distance_from_center` 1..128, `+12` rule for non-`none` adaptation, `MAX_TOTAL_STRUCTURE_RANGE = 128` | javap bytecode | ✅ |
| `JigsawPlacement.addPieces`: start y = `start_height` + `getFirstFreeHeight`; stub (biome check) at that y | javap bytecode; `Structure.isValidBiome` samples `stub.position()` | ✅ |
| `SinglePoolElement.getSettings` → `setKnownShape(true)` (no neighbour-shape pass on placed templates) | javap bytecode | ✅ |
| `JigsawBlockEntity` keys `name/target/pool/joint/final_state`; block state `orientation` | javap -constants; jigsaw blockstate JSON | ✅ |
| `StructurePlacement` `exclusion_zone {other_set, chunk_count 1..16}`; `minecraft:villages` set exists | javap; client.jar data | ✅ |
| Worldgen JSON shapes (`jigsaw` structure, `random_spread`, `single_pool_element`, `empty_pool_element`, `terrain_matching`) | vanilla `village_plains.json`, `villages.json`, `ancient_city.json`, plains `terminators.json` in client.jar | ✅ |
| Biome ids `plains, sunflower_plains, meadow, stony_peaks, windswept_hills, windswept_gravelly_hills` | client.jar data | ✅ |
| Every `minecraft:` block id in the Python generators exists in 1.20.1; property names (`hanging`, `axis`, `shape`, `moisture`, `facing`, `orientation`, `open`, `half`, `hinge`, `part`, `age`, `level`, glow-lichen faces, wall `north..west`/`up`) | cross-checked against the 1005 blockstate files in client-extra.jar | ✅ |
| 3A names `EarthPulseReceiver`, `EarthPulseKind`, `EarthPulses.deliver`, `EarthBlockTags.of`, `EarthMatter.Bendability` | interfaces.md (not yet on the branch) | ⚠️ contract only — Task 2 fails to compile if 3A renamed anything; stop and report |
| `EarthPulses.deliver` return value semantics | interfaces.md says "true if a receiver handled it" | ⚠️ not relied on by any test here |

## Self-Review

**Spec coverage (earth spec 4 and interfaces.md "3C produces").** `EarthBlocks` with `EARTHBENT_GATE` (OPEN), `CHUTE_LIFT_PAD` (FACING), `EARTH_AWAKENING_STONE`: Tasks 2–4. `EarthItems` with the 14 `scroll_<family>` via `ScrollItem`: Task 5. Walled Town: rank roofs table (verbatim `RANKS`), 16-block wall, earthbent main gate of gate blocks, postern, sentry quarters in the wall (section render), flagstone vs dirt streets, emblem on gate/militia hall/granary, roofless academy with practice rocks and the awakening stone, Novice loot, agrarian belt: Task 6; straw hats deferred to 3D without placeholders. Omashu: spire, gorge, long bridge, three 2x9 earthbent gates, terraced green-roofed districts with pottery workshops and shopfronts, chute troughs with rails and pads at loading points, palace of earthbent doors with throne room and earthen arena with balconies, Adept loot, cut renders, flythrough: Task 7. Earth Rumble: marketplace, shaft, deepslate/tuff cavern, raised ring and 2-deep pit, tiered seating with a broken innermost row, froglights on chains with lichen and amethyst, badgermole passage, Adept loot, cut renders: Task 8. Worldgen JSON, biome tags, loot tables and a load GameTest per structure: Tasks 5–8. P-5 (Master never looted): `EarthLootTablesTest`. P-17 (identical skill copies, own helper, plural path): Task 1. P-19 and P-20: Tasks 2–4.

**Placeholder scan.** No TBD/TODO; every file's content is given in full (the four Python generators, the NBT helper and the parts library were run end-to-end while writing this plan and produce the stats lines quoted, with clean audits). The only intentionally empty spot is `HAT_PEGS`, which is exported data for 3D, not a placeholder block.

**Type consistency.** `EarthbentGateBlock.OPEN/FLOOD_CAP/OPEN_TICKS/RETRY_TICKS` are used identically in the block, the GameTests and `earth_nbt.audit_gates(cap=96)`. Block ids and state strings written by the Python (`avatarbending:earthbent_gate` `{'open':'false'}`, `avatarbending:chute_lift_pad` `{'facing':…}`, `avatarbending:earth_awakening_stone`) match the registered names and properties. Loot ids in the generators (`chests/earth_town_novice`, `chests/earth_omashu_adept`, `chests/earth_rumble_adept`) match the Task 5 files and the GameTest. Worldgen ids (`earth_walled_town`, `earth_omashu`, `earth_rumble`) are shared by structure, structure_set, template_pool and biome tag, as `assertStructureLoads` requires; the farm pool id `earth_town_farm` matches the jigsaw `pool` in the town template. `AwakeningVigil.REQUIRED_TICKS` drives both the pure test and the GameTests' off-by-one boundary. `EarthScrollFamilies` feeds `EarthItems`, the texture script's `FAMILIES`, the model loop and the loot test.

**Test failure proofs.** Every GameTest and JUnit test guarding behaviour has a named break-it step (Tasks 2.7, 3.6, 4.2, 4.6, 5.2, 5.6, 5.7, 6.5); every generator has an audit that is shown failing (Task 1 Step 4, Task 6 Step 3).

**Ledger rulings the controller should record** (made while planning):
- Ruling: tooling copied from Plan 1E commit `54d9939`, not the Hogwarts repo — identical files merge cleanly and carry 1E's two atlas fixes and headless renderer — cost if wrong: none.
- Ruling: one rigid start template per settlement (only the town's farm strips are jigsaw children) — 48 is the structure-block UI limit, not a template limit; `createReferences` reaches 8 chunks — cost if wrong: a template near the 128 limit would lose chunks (largest is 102).
- Ruling: `ChuteLiftTracker` parks launched carts at the next pad — minecart physics cannot stop at the top of a segment — cost if wrong: a feel difference only.
- Ruling: no entries appended to 3A's `unbendable.json` — P-13's default already yields NEVER and 3A's tag test only allows `minecraft:` values — cost if wrong: a pack adding a broad tag to `bendable` could make gates bendable (the gate GameTest would catch it).
- Ruling: gates/awakening stone unbreakable and gate/pad actions not journalled or event-posted — mechanisms, not terrain — cost if wrong: claim mods cannot veto gate opening.
- Ruling: Omashu and Earth Rumble use `terrain_adaptation: none` and carry explicit air; the town uses `beard_thin` — cost if wrong: occasional floating/buried edges on rough terrain, visible only in game.
