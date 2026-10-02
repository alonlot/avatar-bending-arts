# Phase 1E — Fire Nation World: Settlements, Master Trial, Armor, Items, Sound

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** The Fire Nation exists in the world. A player can walk into Caldera Town, find a
firebending academy and Novice scrolls, travel to the rare Sun Warrior ruins, find Adept
scrolls, perform the Dancing Dragon in the sunstone chamber to reach Master tier, and equip
armor and items drawn from the show. Sound is built free-first per the master spec's tiered
policy.

**Architecture:** Structures are authored as Python build scripts that write vanilla
structure-template `.nbt` files directly (gzipped NBT, no in-game structure block step),
reusing the pipeline proven in the user's Hogwarts Magic mod
(`build_scripts/generate_biome_structures.py`). They are placed with vanilla's own
**data-driven jigsaw structure system** — `data/avatarbending/worldgen/{structure,
structure_set, template_pool}` JSON plus a custom biome tag — not a hand-written Java
`Structure` subclass, because nothing here needs procedural placement logic beyond what
jigsaw already does. The one piece of real Java is the Dancing Dragon master-gate mechanic,
which is genuine server-authoritative game logic, not worldgen.

**Tech Stack:** Minecraft 1.20.1, **Forge 47.4.23**, Java 17, ForgeGradle 6, Python 3.10 +
Pillow 10.4, ffmpeg 6.0, ElevenLabs sound-generation API.

**Spec:**
- `docs/superpowers/specs/2026-09-17-avatar-bending-arts-design.md` (master — sections 2, 8,
  9, 10.1, 11 are binding)
- `docs/superpowers/specs/2026-09-17-fire-nation-design.md` (Fire content — sections 2-7)
- `docs/superpowers/plans/2026-09-17-phase-1a-foundation.md` (format template and interface
  source — `Ability`, `Abilities.REGISTRY`, `BenderState`, `ScrollItem`, `ModItems` are
  consumed here exactly as that plan defines them)

## Global Constraints

- Minecraft **1.20.1**, Forge **47.4.23**, Java **17**. Do not upgrade. (Forge was bumped
  from 47.3.0 to 47.4.23 after Plan 1A was written; `gradle.properties` already reflects
  47.4.23 in this repository.)
- mod_id is exactly `avatarbending`. Base package `com.avatarbending`.
- **This plan assumes Plans 1A-1D are complete**: the capability/ability/registry core
  (1A), the VFX engine (1B), the animation layer (1C) and the remaining 12 fire abilities
  (1D). If executed before 1D lands, scrolls for abilities other than `fire_fists` are
  registered but inert — `ScrollItem.use()` already fails safe when
  `Abilities.REGISTRY.get(id)` is empty, per 1A Task 9. This is expected, not a bug, and
  is not blocking: the items and loot exist and start working the moment 1D registers
  those ability ids.
- **Server is authoritative.** The Dancing Dragon trial validates state on the server only;
  a client stepping through packets cannot self-award Master tier.
- **No invented content.** Every structure feature, armor set and item traces to a named
  section of the Fire spec, which traces to the Avatar wiki. Where gameplay needs something
  the show doesn't specify precisely (e.g. exact chamber dimensions), that is a **deviation**
  and is called out inline, not left silent.
- **Structures are never committed unseen.** Every structure task ends with a textured
  render using `cut=z` (and `hide=water` where flooded) before the commit step — never the
  flat renderer alone, and never a render with the roof/canopy still on.
- **Sound budget is real money.** Every cue starts at Tier 1 (retuned vanilla) or Tier 2
  (layered vanilla composite played from CODE: a `sounds.json` `sounds` list is a weighted RANDOM
  choice and never layers, so a helper plays several `SoundEvent`s together from a per-cue table
  -- Ruling R19). Only the eight cues named in the
  Fire spec's section 7 are generated with ElevenLabs, and only in the dedicated sound task
  at the end, after the free versions exist and are named as insufficient.
- Every task ends with a commit. Tasks with Java changes also end with
  `./gradlew build --console=plain`; tasks that are pure data/asset changes end with the
  renderer or in-game verification specified in that task instead.

---

## File Structure

| File | Responsibility |
|---|---|
| `.claude/skills/rendering-minecraft-structures/**` | copied verbatim from the Hogwarts Magic repo — flat renderer, textured deepslate viewer, block census |
| `.claude/launch.json` | `structure-viewer` preview server config |
| `build_scripts/render_flythrough.py` | copied — MP4 flythrough of a whole settlement |
| `build_scripts/nbt_writer.py` | shared minimal NBT writer + `build_template`/geometry helpers, extracted from the Hogwarts pattern |
| `build_scripts/generate_caldera_town.py` | writes `caldera_town.nbt` + academy sub-piece |
| `build_scripts/generate_sun_warrior_ruins.py` | writes the ziggurat, sunstone chamber, eternal flame chamber, Sun-Blessed Peak |
| `build_scripts/generate_fire_block_textures.py` | Pillow: dragon step plate, rising pedestal, insignia banner pattern |
| `build_scripts/generate_fire_armor_textures.py` | Pillow: 5 armor sets |
| `build_scripts/generate_fire_item_textures.py` | Pillow: weapons, regalia, scrolls |
| `build_scripts/generate_fire_sounds.py` | ElevenLabs Tier-3 generation for the named 8 cues |
| `src/main/java/com/avatarbending/block/DragonStepPlateBlock.java` | one of 20 sunstone-chamber pressure pads |
| `src/main/java/com/avatarbending/block/RisingPedestalBlock.java` | the sunstone pedestal, lowered/raised |
| `src/main/java/com/avatarbending/registry/ModBlocks.java` | block `DeferredRegister` |
| `src/main/java/com/avatarbending/worldgen/fire/DancingDragonTrial.java` | server-side trial tracker, `SavedData`-backed |
| `src/main/java/com/avatarbending/worldgen/fire/DancingDragonTrialData.java` | the `SavedData` payload |
| `src/main/java/com/avatarbending/item/HeavyWeaponItem.java` | kanabo/dadao — `TieredItem` with custom attributes |
| `src/main/java/com/avatarbending/item/FlamingArrowItem.java` | Yuyan flaming arrow |
| `src/main/java/com/avatarbending/item/StilettoItem.java` | throwing stiletto |
| `src/main/java/com/avatarbending/entity/StilettoEntity.java` | thrown stiletto projectile |
| `src/main/java/com/avatarbending/item/EternalFlameItem.java` | carriable Eternal Flame, constant-temperature mechanic |
| `src/main/java/com/avatarbending/registry/ModItems.java` | item `DeferredRegister` (scrolls, weapons, regalia, armor) — extends 1A Task 9's file |
| `src/main/java/com/avatarbending/registry/ModArmorMaterials.java` | 5 `ArmorMaterial` implementations |
| `src/main/java/com/avatarbending/registry/ModSounds.java` | `SoundEvent` `DeferredRegister` |
| `src/main/java/com/avatarbending/registry/ModEntities.java` | `StilettoEntity` registration |
| `data/avatarbending/worldgen/{structure,structure_set,template_pool}/caldera_town.json` etc. | jigsaw placement |
| `data/avatarbending/tags/worldgen/biome/has_structure/{caldera_town,sun_warrior_ruins}.json` | biome membership |
| `data/avatarbending/loot_tables/chests/{caldera_town_novice,sun_warrior_adept}.json` | scroll loot |
| `assets/avatarbending/sounds.json` | Tier 1/2 event composites + Tier 3 registrations |

---

### Task 1: Copy the rendering skill and prove the structure pipeline

Nothing in this plan may be committed unseen, so the verification tooling comes first.

**Files:**
- Create: `.claude/skills/rendering-minecraft-structures/` (copied from the Hogwarts Magic
  repo: `SKILL.md`, `render_structure.py`, `block_census.py`, `textured/export_assets.py`,
  `textured/serve.py`, `textured/viewer.html`, `textured/vendor/**`)
- Create: `.claude/launch.json`
- Create: `build_scripts/render_flythrough.py` (copied)
- Create: `build_scripts/nbt_writer.py`
- Create (temporary, deleted at the end of this task): `build_scripts/_smoke_test_structure.py`

**Interfaces:**
- Consumes: nothing
- Produces: `nbt_writer.write_nbt(path, root)`; `nbt_writer.build_template(blocks, entities=None)`;
  `nbt_writer.put/fill/fill_tex/stair/slab/chest/tex/noise` — every later structure script
  in this plan imports these.

- [ ] **Step 1: Copy the skill and the flythrough script**

```bash
cd "C:/Users/alonl/OneDrive/Desktop/avatar_mod"
mkdir -p .claude/skills
cp -r "C:/Users/alonl/OneDrive/Desktop/harry potter mod/.claude/skills/rendering-minecraft-structures" \
      .claude/skills/rendering-minecraft-structures
rm -rf .claude/skills/rendering-minecraft-structures/__pycache__ \
       .claude/skills/rendering-minecraft-structures/textured/build
mkdir -p build_scripts
cp "C:/Users/alonl/OneDrive/Desktop/harry potter mod/build_scripts/render_flythrough.py" \
   build_scripts/render_flythrough.py
```

`textured/build/` is the previous project's exported atlas and per-structure `.nbt` cache —
it must not come along; Task 4 regenerates it for this project.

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

- [ ] **Step 3: Write the shared NBT authoring library**

This is the reusable pipeline every structure script in this plan imports. It mirrors the
writer and geometry helpers proven in the Hogwarts Magic mod's
`build_scripts/generate_biome_structures.py`, factored into its own module here because this
project has more than one structure script that needs it.

Create `build_scripts/nbt_writer.py`:

```python
"""Shared NBT authoring library for the Fire Nation structure scripts.

Minecraft structure templates have no text format -- they are gzipped NBT -- so every
structure in this mod is described here as Python and compiled to .nbt rather than
hand-placed and exported. Re-run the owning script after editing a build; it overwrites the
template in place.

A build is a dict of (x, y, z) -> (block_id, properties_dict_or_None, block_entity_dict_or_None).
Only listed positions are written. Coordinates are structure-local, y=0 at the build's own
floor; the structure JSON decides how that maps onto the world (heightmap-projected for a
surface settlement, an absolute offset for a below-ground chamber).
"""

import gzip
import io
import struct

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
    """Write a gzipped, unnamed root compound -- the shape Minecraft expects for a template.

    mtime=0 so re-running a script with no actual block changes does not still dirty the
    file in git every time.
    """
    buf = io.BytesIO()
    buf.write(struct.pack('>b', TAG_COMPOUND))
    buf.write(struct.pack('>H', 0))  # empty root name
    _write_payload(buf, root)
    with open(path, 'wb') as raw:
        with gzip.GzipFile(filename='', mode='wb', fileobj=raw, mtime=0) as fh:
            fh.write(buf.getvalue())


DATA_VERSION = 3465  # 1.20.1


def build_template(blocks, entities=None):
    """blocks: {(x,y,z): (name, props_dict_or_None, be_dict_or_None)} -> structure NBT root."""
    size = [max(p[i] for p in blocks) + 1 for i in range(3)]

    palette, palette_index = [], {}
    block_tags = []
    for pos in sorted(blocks):
        name, props, be = blocks[pos]
        key = (name, tuple(sorted((props or {}).items())))
        if key not in palette_index:
            palette_index[key] = len(palette)
            entry = {'Name': ('string', name)}
            if props:
                entry['Properties'] = ('compound', {k: ('string', v) for k, v in props.items()})
            palette.append(('compound', entry))
        tag = {
            'pos': ('list', 'int', [('int', c) for c in pos]),
            'state': ('int', palette_index[key]),
        }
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


# --- geometry helpers ------------------------------------------------------------------------

def noise(x, y, z, salt=0):
    """Deterministic 0..1 hash. Structures must be identical every run, so no RNG anywhere."""
    h = (x * 73856093) ^ (y * 19349663) ^ (z * 83492791) ^ (salt * 2654435761)
    h &= 0x7FFFFFFF
    h = (h ^ (h >> 13)) * 1274126177 & 0x7FFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0


def tex(palette, x, y, z, salt=0):
    """Pick from [(block, weight), ...] by position hash, so a wall reads as textured, not flat."""
    total = sum(w for _, w in palette)
    roll = noise(x, y, z, salt) * total
    for block, weight in palette:
        roll -= weight
        if roll < 0:
            return block
    return palette[-1][0]


def put(b, pos, name, props=None):
    b[pos] = (name, props, None)


def fill(b, x0, y0, z0, x1, y1, z1, name, props=None):
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for y in range(min(y0, y1), max(y0, y1) + 1):
            for z in range(min(z0, z1), max(z0, z1) + 1):
                b[(x, y, z)] = (name, props, None)


def fill_tex(b, x0, y0, z0, x1, y1, z1, palette, salt=0, ground=None):
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for y in range(min(y0, y1), max(y0, y1) + 1):
            for z in range(min(z0, z1), max(z0, z1) + 1):
                pal = palette
                if ground is not None and y - ground <= 1 and noise(x, y, z, salt + 7) < 0.55:
                    pal = ground_palette(palette)
                b[(x, y, z)] = (tex(pal, x, y, z, salt), None, None)


def ground_palette(palette):
    return [(bl, w * (4 if ('mossy' in bl or 'cracked' in bl) else 1)) for bl, w in palette]


def stair(b, pos, name, facing, half='bottom', shape='straight'):
    b[pos] = (name, {'facing': facing, 'half': half, 'shape': shape, 'waterlogged': 'false'}, None)


def slab(b, pos, name, kind='bottom'):
    b[pos] = (name, {'type': kind, 'waterlogged': 'false'}, None)


def chest(b, pos, facing, loot):
    b[pos] = ('minecraft:chest', {'facing': facing},
              {'id': 'minecraft:chest', 'LootTable': loot})
```

- [ ] **Step 4: Write a throwaway smoke-test structure**

Create `build_scripts/_smoke_test_structure.py`:

```python
"""Throwaway structure to prove the render pipeline before any real content depends on it.
Deleted at the end of Task 1 -- do not let this linger as fake shipped content.
"""
import os
from nbt_writer import build_template, write_nbt, fill, put, chest

OUT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
                    'smoke_test.nbt')


def main():
    b = {}
    fill(b, 0, 0, 0, 4, 0, 4, 'minecraft:red_terracotta')
    fill(b, 0, 1, 0, 4, 3, 4, 'minecraft:air')  # hollow interior, sealed on 5 sides
    fill(b, 0, 1, 0, 0, 3, 4, 'minecraft:red_terracotta')
    fill(b, 4, 1, 0, 4, 3, 4, 'minecraft:red_terracotta')
    fill(b, 0, 1, 0, 4, 3, 0, 'minecraft:red_terracotta')
    fill(b, 0, 1, 4, 4, 3, 4, 'minecraft:red_terracotta')
    fill(b, 0, 4, 0, 4, 4, 4, 'minecraft:gold_block')  # roof, deliberately opaque
    put(b, (2, 1, 2), 'minecraft:torch')
    chest(b, (2, 1, 1), 'south', 'minecraft:empty')
    write_nbt(OUT, build_template(b))
    print('wrote', OUT)


if __name__ == '__main__':
    main()
```

- [ ] **Step 5: Run it and check the flat renderer**

```bash
cd "C:/Users/alonl/OneDrive/Desktop/avatar_mod"
python build_scripts/_smoke_test_structure.py
python .claude/skills/rendering-minecraft-structures/render_structure.py smoke_test.nbt
```

Expected: a PNG is written showing a small red terracotta box with a gold roof. This proves
the flat renderer path only — per the skill's own hard-won rule, this is layout-only and
must never be used to judge density. It cannot be used to judge this box's opaque roof
either, which is exactly why Step 6 exists.

- [ ] **Step 6: Export textured assets and view with the mandatory cutaway**

```bash
python .claude/skills/rendering-minecraft-structures/textured/export_assets.py smoke_test.nbt \
  --jar ~/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar \
  --mod src/main/resources/assets/avatarbending
```

Start the `structure-viewer` preview server (`preview_start` with the `structure-viewer`
config from `.claude/launch.json`) and open
`http://localhost:8731/?nbt=smoke_test.nbt&cut=z&yaw=0.7&pitch=0.55`.

Expected: the roof and near wall are cut away and the torch and chest are visible inside.
Confirm `yaw`/`pitch` behave as radians (0.7 and 0.55 are the skill's own documented
defaults, not 0.7 and 0.55 degrees) by comparing against the flat render's implied angle —
if the textured shot looks like it's from nowhere sensible, the values were mistyped as
degrees.

- [ ] **Step 7: Remove the throwaway structure**

```bash
rm build_scripts/_smoke_test_structure.py smoke_test.nbt
rm -rf .claude/skills/rendering-minecraft-structures/textured/build/smoke_test.nbt
```

- [ ] **Step 8: Commit**

```bash
git add .claude build_scripts/nbt_writer.py build_scripts/render_flythrough.py
git commit -m "chore(worldgen): copy structure rendering skill, add shared NBT writer"
```

---

### Task 2: Dancing Dragon mechanic blocks

Canon reference (Fire spec section 3): the sunstone chamber holds "twenty statues, each
showing one step of the form, and pressure foot-pads that raise a pedestal." The statues
themselves are static decoration authored directly in Task 5's structure script. This task
is the two blocks that carry real behaviour: the pad a player steps on, and the pedestal
that rises.

**Files:**
- Create: `src/main/java/com/avatarbending/block/DragonStepPlateBlock.java`
- Create: `src/main/java/com/avatarbending/block/RisingPedestalBlock.java`
- Create: `src/main/java/com/avatarbending/registry/ModBlocks.java`
- Create: `build_scripts/generate_fire_block_textures.py`
- Create: `src/main/resources/assets/avatarbending/blockstates/dragon_step_plate.json`
- Create: `src/main/resources/assets/avatarbending/blockstates/rising_pedestal.json`
- Create: `src/main/resources/assets/avatarbending/models/block/dragon_step_plate.json`
- Create: `src/main/resources/assets/avatarbending/models/block/rising_pedestal_lowered.json`
- Create: `src/main/resources/assets/avatarbending/models/block/rising_pedestal_raised.json`
- Create: `src/main/resources/assets/avatarbending/models/item/{dragon_step_plate,rising_pedestal}.json`
- Modify: `src/main/resources/assets/avatarbending/lang/en_us.json`

**Interfaces:**
- Consumes: `ModItems.ITEMS` (1A Task 9's `DeferredRegister<Item>`)
- Produces:
  - `ModBlocks.BLOCKS` (`DeferredRegister<Block>`); `ModBlocks.DRAGON_STEP_PLATE`,
    `ModBlocks.RISING_PEDESTAL` (`RegistryObject<Block>`)
  - `DragonStepPlateBlock.STEP` (`IntegerProperty`, 0..19); `DragonStepPlateBlock.POWERED`
    (`BooleanProperty`)
  - `RisingPedestalBlock.RAISED` (`BooleanProperty`)

- [ ] **Step 1: Implement `DragonStepPlateBlock`**

Each of the 20 pads in a chamber is the same block with a different `STEP` value baked in
by the structure script (Task 5). Stepping on pad N reports "step N was performed" to
`DancingDragonTrial` (Task 3); the pad itself has no idea whether that was the right step —
sequencing is the trial's job, not the block's.

```java
package com.avatarbending.block;

import com.avatarbending.worldgen.fire.DancingDragonTrial;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;

public class DragonStepPlateBlock extends Block {
    public static final IntegerProperty STEP = IntegerProperty.create("step", 0, 19);
    public static final BooleanProperty POWERED = BooleanProperty.create("powered");

    private static final VoxelShape SHAPE = Shapes.box(0.0625, 0.0, 0.0625, 0.9375, 0.0625, 0.9375);
    private static final int RESET_TICKS = 10;

    public DragonStepPlateBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(STEP, 0).setValue(POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STEP, POWERED);
    }

    @Override
    public @NotNull VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level,
                                         BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide() || !(level instanceof ServerLevel serverLevel)) return;
        if (state.getValue(POWERED)) return;
        if (!(entity instanceof Player player)) return;

        level.setBlock(pos, state.setValue(POWERED, true), 3);
        level.scheduleTick(pos, this, RESET_TICKS);
        DancingDragonTrial.onStep(serverLevel, pos, player, state.getValue(STEP));
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(POWERED)) {
            level.setBlock(pos, state.setValue(POWERED, false), 3);
        }
    }

    @Override
    public boolean isPathfindable(BlockState state, net.minecraft.world.level.pathfinder.PathComputationType type) {
        return true;
    }
}
```

- [ ] **Step 2: Implement `RisingPedestalBlock`**

```java
package com.avatarbending.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;

/** Lowered until the Dancing Dragon trial succeeds; raised (and taller) afterward. */
public class RisingPedestalBlock extends Block {
    public static final BooleanProperty RAISED = BooleanProperty.create("raised");

    private static final VoxelShape LOWERED = Shapes.box(0.125, 0.0, 0.125, 0.875, 0.5, 0.875);
    private static final VoxelShape RAISED_SHAPE = Shapes.box(0.125, 0.0, 0.125, 0.875, 1.0, 0.875);

    public RisingPedestalBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(RAISED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(RAISED);
    }

    @Override
    public @NotNull VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level,
                                         BlockPos pos, CollisionContext context) {
        return state.getValue(RAISED) ? RAISED_SHAPE : LOWERED;
    }
}
```

- [ ] **Step 3: Implement `ModBlocks`**

```java
package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.DragonStepPlateBlock;
import com.avatarbending.block.RisingPedestalBlock;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, AvatarBending.MODID);

    public static final RegistryObject<Block> DRAGON_STEP_PLATE = BLOCKS.register(
            "dragon_step_plate",
            () -> new DragonStepPlateBlock(Block.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(3.0f, 6.0f)
                    .sound(SoundType.STONE)
                    .noOcclusion()));

    public static final RegistryObject<Block> RISING_PEDESTAL = BLOCKS.register(
            "rising_pedestal",
            () -> new RisingPedestalBlock(Block.Properties.of()
                    .mapColor(MapColor.SAND)
                    .strength(4.0f, 1200.0f) // survives the glue-geyser trap; not player-breakable in practice
                    .sound(SoundType.STONE)
                    .noOcclusion()));

    public static final RegistryObject<Item> DRAGON_STEP_PLATE_ITEM = ModItems.ITEMS.register(
            "dragon_step_plate", () -> new BlockItem(DRAGON_STEP_PLATE.get(), new Item.Properties()));

    public static final RegistryObject<Item> RISING_PEDESTAL_ITEM = ModItems.ITEMS.register(
            "rising_pedestal", () -> new BlockItem(RISING_PEDESTAL.get(), new Item.Properties()));

    private ModBlocks() {}
}
```

- [ ] **Step 4: Register `ModBlocks.BLOCKS` in the mod constructor**

In `AvatarBending`, alongside the existing `ModItems.ITEMS.register(modBus);` line from 1A
Task 9:

```java
com.avatarbending.registry.ModBlocks.BLOCKS.register(modBus);
```

- [ ] **Step 5: Generate the block textures**

Create `build_scripts/generate_fire_block_textures.py`:

```python
"""Pillow textures for the two Dancing Dragon mechanic blocks.

    python build_scripts/generate_fire_block_textures.py
"""
import os
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending', 'textures', 'block')

STONE = (91, 86, 80, 255)
STONE_DARK = (63, 59, 55, 255)
EMBER = (199, 58, 30, 255)
EMBER_DARK = (140, 36, 16, 255)
SAND = (201, 168, 105, 255)
SAND_DARK = (163, 132, 78, 255)
GOLD = (232, 185, 35, 255)
GOLD_BRIGHT = (255, 214, 92, 255)


def dragon_step_plate():
    img = Image.new('RGBA', (16, 16), STONE)
    px = img.load()
    for x in range(16):
        for y in range(16):
            if x in (0, 15) or y in (0, 15):
                px[x, y] = STONE_DARK
    for x in range(6, 10):
        for y in range(6, 10):
            px[x, y] = EMBER if (x + y) % 2 == 0 else EMBER_DARK
    img.save(os.path.join(OUT, 'dragon_step_plate.png'))


def rising_pedestal(name, glow):
    img = Image.new('RGBA', (16, 16), SAND)
    px = img.load()
    for x in range(16):
        px[x, 2] = GOLD_BRIGHT if glow else GOLD
        px[x, 13] = GOLD_BRIGHT if glow else GOLD
    for y in range(16):
        if y % 4 < 2:
            for x in range(16):
                if (x, y) not in ((x, 2), (x, 13)):
                    px[x, y] = SAND if (x + y) % 3 else SAND_DARK
    img.save(os.path.join(OUT, name + '.png'))


def main():
    os.makedirs(OUT, exist_ok=True)
    dragon_step_plate()
    rising_pedestal('rising_pedestal_lowered', glow=False)
    rising_pedestal('rising_pedestal_raised', glow=True)
    print('wrote 3 textures to', OUT)


if __name__ == '__main__':
    main()
```

Run: `python build_scripts/generate_fire_block_textures.py`

- [ ] **Step 6: Blockstates and models**

`assets/avatarbending/blockstates/dragon_step_plate.json` — a multipart with no `when`
clause applies to every value of `step`/`powered`, since the pad looks the same regardless
of its sequence position:

```json
{
  "multipart": [
    { "apply": { "model": "avatarbending:block/dragon_step_plate" } }
  ]
}
```

`assets/avatarbending/models/block/dragon_step_plate.json`:

```json
{
  "parent": "minecraft:block/pressure_plate_up",
  "textures": {
    "texture": "avatarbending:block/dragon_step_plate"
  }
}
```

`assets/avatarbending/blockstates/rising_pedestal.json`:

```json
{
  "variants": {
    "raised=false": { "model": "avatarbending:block/rising_pedestal_lowered" },
    "raised=true":  { "model": "avatarbending:block/rising_pedestal_raised" }
  }
}
```

`assets/avatarbending/models/block/rising_pedestal_lowered.json`:

```json
{
  "parent": "minecraft:block/cube_column",
  "textures": {
    "end": "avatarbending:block/rising_pedestal_lowered",
    "side": "avatarbending:block/rising_pedestal_lowered"
  }
}
```

`assets/avatarbending/models/block/rising_pedestal_raised.json`:

```json
{
  "parent": "minecraft:block/cube_column",
  "textures": {
    "end": "avatarbending:block/rising_pedestal_raised",
    "side": "avatarbending:block/rising_pedestal_raised"
  }
}
```

Item models (so `/give` and the creative inventory show something sane while testing):

`assets/avatarbending/models/item/dragon_step_plate.json`:

```json
{ "parent": "avatarbending:block/dragon_step_plate" }
```

`assets/avatarbending/models/item/rising_pedestal.json`:

```json
{ "parent": "avatarbending:block/rising_pedestal_lowered" }
```

- [ ] **Step 7: Lang entries**

Add to `assets/avatarbending/lang/en_us.json`:

```json
"block.avatarbending.dragon_step_plate": "Dragon Step Pad",
"block.avatarbending.rising_pedestal": "Sunstone Pedestal"
```

- [ ] **Step 8: Build**

Run: `./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL. `DancingDragonTrial` does not exist yet (Task 3) — this will
fail to compile until then, so do Steps 1-7 and Task 3 as one uninterrupted unit, or
temporarily stub `DancingDragonTrial.onStep(...)` as a no-op static method to get this task's
own build green first. The stub, if used, is deleted the moment Task 3 provides the real one.

- [ ] **Step 9: Commit**

```bash
git add -A
git commit -m "feat(worldgen): add Dancing Dragon step-pad and rising-pedestal blocks"
```

---

### Task 3: Quest items — Sunstone, Eternal Flame, Fire Lord portrait

These come before the trial logic (Task 4) because the trial hands the player a Sunstone
on success and needs the item to already exist.

Canon reference (Fire spec section 5): "Sunstone — gem raised by performing the Dancing
Dragon"; "Eternal Flame (carriable) — must be held at constant temperature; quest item";
structure section 3: "A Fire Lord portrait kept indoors in a prominent place."

**Files:**
- Create: `src/main/java/com/avatarbending/item/SunstoneItem.java`
- Create: `src/main/java/com/avatarbending/item/EternalFlameItem.java`
- Modify: `src/main/java/com/avatarbending/registry/ModItems.java`
- Create: `build_scripts/generate_fire_item_textures.py` (started here, extended in later
  tasks as more items are added)
- Create: `src/main/resources/assets/avatarbending/models/item/{sunstone,eternal_flame,fire_lord_portrait}.json`
- Modify: `src/main/resources/assets/avatarbending/lang/en_us.json`

**Interfaces:**
- Consumes: `ModItems.ITEMS`
- Produces: `ModItems.SUNSTONE`, `ModItems.ETERNAL_FLAME`, `ModItems.FIRE_LORD_PORTRAIT`
  (`RegistryObject<Item>`); `EternalFlameItem.TEMPERATURE` (NBT key, `float`, 0.0-1.0)

- [ ] **Step 1: Implement `SunstoneItem`**

A trophy/quest item, not a crafting ingredient — canon gives it no other use.

```java
package com.avatarbending.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

public class SunstoneItem extends Item {
    public SunstoneItem(Properties properties) {
        super(properties.stacksTo(1).rarity(Rarity.EPIC));
    }
}
```

- [ ] **Step 2: Implement `EternalFlameItem`**

Canon: "must be held at constant temperature; too small and it dies, too large and it
spirals out of control." Temperature is stored in the stack's NBT, decays passively, and is
topped up by right-clicking — deliberately easy to keep alive with normal use, punishing
only if spammed or ignored for a long time.

```java
package com.avatarbending.item;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Canon: "must be held at constant temperature ... too small and it dies, too large and it
 * spirals out of control." Deviation from canon (explicit, per master spec section 4): the
 * show does not specify numeric bounds, so 0.0-1.0 with a 0.35-0.85 safe band is this mod's
 * own choice, not a wiki fact.
 */
public class EternalFlameItem extends Item {
    public static final String TEMPERATURE = "Temperature";
    private static final float START_TEMP = 0.6f;
    private static final float DECAY_PER_TICK = 0.00025f;
    private static final float FEED_AMOUNT = 0.12f;
    private static final float SAFE_LOW = 0.35f;
    private static final float SAFE_HIGH = 0.85f;
    private static final float RESET_TEMP = 0.6f;

    public EternalFlameItem(Properties properties) {
        super(properties.stacksTo(1).rarity(Rarity.RARE).fireResistant());
    }

    private static float temperature(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(TEMPERATURE) ? tag.getFloat(TEMPERATURE) : START_TEMP;
    }

    private static void setTemperature(ItemStack stack, float value) {
        stack.getOrCreateTag().putFloat(TEMPERATURE, Math.max(0f, Math.min(1f, value)));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(stack);

        float temp = temperature(stack);
        setTemperature(stack, temp + FEED_AMOUNT);
        level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE,
                SoundSource.PLAYERS, 0.6f, 1.6f);
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(level instanceof ServerLevel serverLevel)) return;

        float temp = temperature(stack) - DECAY_PER_TICK;
        setTemperature(stack, temp);

        if (temp <= 0f) {
            stack.shrink(1);
            if (entity instanceof Player player) {
                player.displayClientMessage(
                        Component.translatable("message.avatarbending.eternal_flame_died"), true);
            }
            return;
        }

        if (temp > SAFE_HIGH && entity instanceof LivingEntity living) {
            // Spiraled out of control: a punishing but recoverable failure, not a hard game-over.
            living.setSecondsOnFire(3);
            serverLevel.sendParticles(ParticleTypes.LAVA,
                    living.getX(), living.getY() + 1, living.getZ(), 10, 0.3, 0.3, 0.3, 0.02);
            setTemperature(stack, RESET_TEMP);
            if (entity instanceof Player player) {
                player.displayClientMessage(
                        Component.translatable("message.avatarbending.eternal_flame_surged"), true);
            }
            return;
        }

        if (selected && entity.tickCount % 10 == 0) {
            int count = (int) (temp * 6) + 1;
            serverLevel.sendParticles(ParticleTypes.SMALL_FLAME,
                    entity.getX(), entity.getY() + 0.9, entity.getZ(), count, 0.1, 0.1, 0.1, 0.01);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        float temp = temperature(stack);
        String state = temp < SAFE_LOW ? "tooltip.avatarbending.eternal_flame.wavering"
                : temp > SAFE_HIGH ? "tooltip.avatarbending.eternal_flame.roaring"
                : "tooltip.avatarbending.eternal_flame.steady";
        tooltip.add(Component.translatable(state));
    }
}
```

- [ ] **Step 3: Register the three items**

Add to `ModItems.java` (created in 1A Task 9):

```java
public static final RegistryObject<Item> SUNSTONE = ITEMS.register(
        "sunstone", () -> new com.avatarbending.item.SunstoneItem(new Item.Properties()));

public static final RegistryObject<Item> ETERNAL_FLAME = ITEMS.register(
        "eternal_flame", () -> new com.avatarbending.item.EternalFlameItem(new Item.Properties()));

public static final RegistryObject<Item> FIRE_LORD_PORTRAIT = ITEMS.register(
        "fire_lord_portrait", () -> new Item(new Item.Properties().stacksTo(1)));
```

- [ ] **Step 4: Start the item texture script**

Create `build_scripts/generate_fire_item_textures.py`. This grows in Tasks 8 and 9; only the
three functions this task needs are written now.

```python
"""Pillow textures for Fire Nation items. Extended in later tasks as more items are added.

    python build_scripts/generate_fire_item_textures.py
"""
import os
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending', 'textures', 'item')

GOLD = (232, 185, 35, 255)
GOLD_DARK = (168, 128, 18, 255)
EMBER = (216, 68, 30, 255)
EMBER_DARK = (150, 40, 14, 255)
RED = (168, 32, 28, 255)
BLACK = (26, 22, 20, 255)
PARCHMENT = (216, 201, 163, 255)


def sunstone():
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.polygon([(8, 1), (14, 6), (11, 15), (5, 15), (2, 6)], fill=EMBER, outline=GOLD)
    d.polygon([(8, 4), (11, 7), (9, 12), (7, 12), (5, 7)], fill=GOLD)
    img.save(os.path.join(OUT, 'sunstone.png'))


def eternal_flame():
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.ellipse([4, 9, 12, 14], fill=GOLD_DARK)
    d.polygon([(8, 1), (12, 8), (10, 11), (6, 11), (4, 8)], fill=EMBER)
    d.polygon([(8, 4), (10, 8), (9, 10), (7, 10), (6, 8)], fill=(255, 210, 120, 255))
    img.save(os.path.join(OUT, 'eternal_flame.png'))


def fire_lord_portrait():
    img = Image.new('RGBA', (16, 16), PARCHMENT)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 15, 15], outline=GOLD, width=1)
    d.rectangle([3, 2, 12, 11], fill=(60, 30, 26, 255))  # silhouette bust
    d.polygon([(6, 2), (7, 0), (8, 2), (9, 0), (10, 2)], fill=GOLD)  # five-pronged crown hint
    img.save(os.path.join(OUT, 'fire_lord_portrait.png'))


def main():
    os.makedirs(OUT, exist_ok=True)
    sunstone()
    eternal_flame()
    fire_lord_portrait()
    print('wrote 3 item textures to', OUT)


if __name__ == '__main__':
    main()
```

Run: `python build_scripts/generate_fire_item_textures.py`

- [ ] **Step 5: Item models**

All three use the flat 2D generated-item parent:

```json
{ "parent": "minecraft:item/generated", "textures": { "layer0": "avatarbending:item/sunstone" } }
```

Save as `assets/avatarbending/models/item/sunstone.json`, and the equivalent for
`eternal_flame.json` and `fire_lord_portrait.json` with their own texture paths.

- [ ] **Step 6: Lang entries**

Add to `en_us.json`:

```json
"item.avatarbending.sunstone": "Sunstone",
"item.avatarbending.eternal_flame": "Eternal Flame",
"item.avatarbending.fire_lord_portrait": "Portrait of the Fire Lord",
"tooltip.avatarbending.eternal_flame.wavering": "The flame is wavering — feed it soon",
"tooltip.avatarbending.eternal_flame.steady": "The flame burns steady",
"tooltip.avatarbending.eternal_flame.roaring": "The flame is roaring out of control",
"message.avatarbending.eternal_flame_died": "The Eternal Flame has gone out",
"message.avatarbending.eternal_flame_surged": "The flame surges out of control!"
```

- [ ] **Step 7: Build and verify**

Run: `./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL.

In game: `/give @s avatarbending:eternal_flame`, hold it and wait — the tooltip moves from
"steady" toward "wavering" as it decays; right-click to feed it back to steady. Right-click
rapidly many times in a row to push it past 0.85 and confirm it ignites the holder once and
resets rather than climbing forever.

- [ ] **Step 8: Commit**

```bash
git add -A
git commit -m "feat(item): add Sunstone, Eternal Flame and Fire Lord portrait quest items"
```

---

### Task 4: The Dancing Dragon master gate

The progression centrepiece. Canon-exact per the Fire spec and master spec section 8:
performing the form correctly in the sunstone chamber unlocks Master tier. The 20 step-pads
are numbered 0-19 by the structure script in the same order as the 20 statues, so "perform
the form correctly" reduces to "step on the pads in ascending order without too long a pause
between two consecutive correct steps." Getting a step wrong or waiting too long resets
progress for that chamber — it does not brick the player.

**Files:**
- Create: `src/main/java/com/avatarbending/worldgen/fire/DancingDragonTrialData.java`
- Create: `src/main/java/com/avatarbending/worldgen/fire/DancingDragonTrial.java`
- Modify: `src/main/resources/assets/avatarbending/lang/en_us.json`
- Test: `src/test/java/com/avatarbending/worldgen/fire/DancingDragonSequenceTest.java`

**Interfaces:**
- Consumes: `RisingPedestalBlock`, `ModItems.SUNSTONE`, `BenderData`, `BenderState`,
  `BenderCapability`, `Element`, `MasteryTier`
- Produces:
  - `DancingDragonTrial.onStep(ServerLevel, BlockPos platePos, Player, int step)`
  - `DancingDragonTrial.TOTAL_STEPS` (`int`, 20)
  - `DancingDragonTrialData.get(ServerLevel)`; `Progress progressFor(BlockPos pedestal)`

The 20-step sequencing logic is pure enough to unit test directly: it is expressed as a
small standalone class with no Minecraft types, and `DancingDragonTrial` delegates to it.
This is the same pattern 1A uses for `BenderState` — Minecraft-aware code as a thin shell
around pure logic.

- [ ] **Step 1: Write the failing sequence test**

```java
package com.avatarbending.worldgen.fire;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DancingDragonSequenceTest {
    @Test
    void firstStepMustBeZero() {
        DragonSequence seq = new DragonSequence();
        assertFalse(seq.step(5, 0L));
        assertEquals(0, seq.progress());
        assertTrue(seq.step(0, 0L));
        assertEquals(1, seq.progress());
    }

    @Test
    void stepsMustArriveInOrder() {
        DragonSequence seq = new DragonSequence();
        seq.step(0, 0L);
        assertFalse(seq.step(2, 1L), "step 2 is not the expected next step (1)");
        assertEquals(0, seq.progress(), "a wrong step resets progress entirely");
    }

    @Test
    void completingAllTwentyStepsSignalsCompletion() {
        DragonSequence seq = new DragonSequence();
        boolean complete = false;
        for (int i = 0; i < DancingDragonTrial.TOTAL_STEPS; i++) {
            complete = seq.step(i, i * 10L);
        }
        assertTrue(complete, "the 20th correct step must report completion");
    }

    @Test
    void tooLongAPauseBetweenStepsResets() {
        DragonSequence seq = new DragonSequence();
        seq.step(0, 0L);
        seq.step(1, 10L);
        assertFalse(seq.step(2, 500L), "a huge gap must reset before checking the step");
        assertEquals(0, seq.progress());
    }

    @Test
    void repeatingStepZeroAfterAResetStartsCleanly() {
        DragonSequence seq = new DragonSequence();
        seq.step(0, 0L);
        seq.step(5, 1L); // wrong -> reset
        assertTrue(seq.step(0, 2L), "step 0 restarts the attempt after a reset");
        assertEquals(1, seq.progress());
    }
}
```

- [ ] **Step 2: Run it to make sure it fails**

Run: `./gradlew test --tests '*DancingDragonSequenceTest*' --console=plain`
Expected: FAIL — cannot find symbol `DragonSequence`.

- [ ] **Step 3: Implement `DragonSequence` (pure logic)**

Create `src/main/java/com/avatarbending/worldgen/fire/DragonSequence.java`:

```java
package com.avatarbending.worldgen.fire;

/**
 * The 20-step Dancing Dragon sequencing rule, with no Minecraft types so it is unit
 * testable without a game. {@code DancingDragonTrial} is the Minecraft-aware shell around
 * this: it resolves which pedestal a pad belongs to and persists the state; this class only
 * knows "is this the next correct step, arriving in time."
 */
public class DragonSequence {
    private static final long MAX_GAP_TICKS = 100L; // 5 seconds between correct steps

    private int progress = 0;
    private long lastStepTick = Long.MIN_VALUE;

    public int progress() { return progress; }

    /** @return true exactly when this step completes the full 20-step form. */
    public boolean step(int step, long gameTime) {
        boolean tooSlow = progress > 0 && (gameTime - lastStepTick) > MAX_GAP_TICKS;
        int expected = tooSlow ? 0 : progress;

        if (step != expected) {
            progress = (step == 0) ? 1 : 0;
            lastStepTick = gameTime;
            return false;
        }

        progress = expected + 1;
        lastStepTick = gameTime;
        if (progress >= DancingDragonTrial.TOTAL_STEPS) {
            progress = 0;
            return true;
        }
        return false;
    }
}
```

- [ ] **Step 4: Run the tests**

Run: `./gradlew test --tests '*DancingDragonSequenceTest*' --console=plain`
Expected: PASS, 5 tests.

- [ ] **Step 5: Implement `DancingDragonTrialData` (`SavedData`)**

**Note on an uncertain API:** `SavedData.Factory`'s exact constructor overload in Forge
47.4.23 / Minecraft 1.20.1 is not something this plan can verify without the decompiled
sources in hand. The two-argument form below
(`Factory(Supplier<T> constructor, Function<CompoundTag, T> deserializer, DataFixTypes)`)
is the pre-1.20.5 shape; if the compiler instead demands a
`BiFunction<CompoundTag, HolderLookup.Provider, T>` or `BiFunction<CompoundTag, RegistryAccess, T>`
deserializer, widen `load`'s signature to match and thread the extra parameter through
unused — the trial's own logic does not need a registry lookup.

```java
package com.avatarbending.worldgen.fire;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DimensionDataStorage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DancingDragonTrialData extends SavedData {
    private static final String NAME = "avatarbending_dancing_dragon";

    /** One chamber's in-progress attempt, keyed by that chamber's pedestal position. */
    public static final class Progress {
        public final DragonSequence sequence = new DragonSequence();
    }

    private final Map<BlockPos, Progress> byPedestal = new HashMap<>();

    public Progress progressFor(BlockPos pedestal) {
        return byPedestal.computeIfAbsent(pedestal.immutable(), p -> new Progress());
    }

    public static DancingDragonTrialData get(ServerLevel level) {
        DimensionDataStorage storage = level.getDataStorage();
        return storage.computeIfAbsent(
                new SavedData.Factory<>(DancingDragonTrialData::new, DancingDragonTrialData::load, null),
                NAME);
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        byPedestal.forEach((pos, progress) -> {
            CompoundTag entry = new CompoundTag();
            entry.putLong("pos", pos.asLong());
            entry.putInt("progress", progress.sequence.progress());
            list.add(entry);
        });
        tag.put("chambers", list);
        return tag;
    }

    /** Only in-flight progress is persisted; a partial attempt surviving a restart is a
     *  minor convenience, not a correctness requirement, so a fresh {@link DragonSequence}
     *  losing its exact timing on load is acceptable. */
    public static DancingDragonTrialData load(CompoundTag tag) {
        DancingDragonTrialData data = new DancingDragonTrialData();
        ListTag list = tag.getList("chambers", 10); // 10 = compound tag id
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            BlockPos pos = BlockPos.of(entry.getLong("pos"));
            data.byPedestal.put(pos, new Progress());
        }
        return data;
    }
}
```

- [ ] **Step 6: Implement `DancingDragonTrial`**

```java
package com.avatarbending.worldgen.fire;

import com.avatarbending.block.RisingPedestalBlock;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Canon-exact per the Fire spec: performing the Dancing Dragon in the sunstone chamber
 * unlocks Master tier. The 20 pads are numbered in the same order as the 20 statues by the
 * structure script (Task 6), so a correct performance is simply pressing them 0..19 in
 * order without too long a pause — see {@link DragonSequence}.
 */
public final class DancingDragonTrial {
    public static final int TOTAL_STEPS = 20;
    private static final int SEARCH_RADIUS = 12;

    /** Plate position -> resolved pedestal position. Pads never move once placed, so this
     *  cache never needs invalidating; it just spares repeated small-volume scans. */
    private static final Map<BlockPos, BlockPos> PEDESTAL_CACHE = new ConcurrentHashMap<>();

    private DancingDragonTrial() {}

    public static void onStep(ServerLevel level, BlockPos platePos, Player player, int step) {
        BlockPos pedestal = PEDESTAL_CACHE.computeIfAbsent(platePos.immutable(),
                p -> findNearestPedestal(level, p));
        if (pedestal == null) return;

        DancingDragonTrialData data = DancingDragonTrialData.get(level);
        DancingDragonTrialData.Progress progress = data.progressFor(pedestal);

        boolean complete = progress.sequence.step(step, level.getGameTime());
        data.setDirty();

        if (complete) {
            complete(level, pedestal, player);
        }
    }

    private static void complete(ServerLevel level, BlockPos pedestal, Player player) {
        BlockState current = level.getBlockState(pedestal);
        if (current.getBlock() instanceof RisingPedestalBlock) {
            level.setBlock(pedestal, current.setValue(RisingPedestalBlock.RAISED, true), 3);
        }
        level.playSound(null, pedestal, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0f, 0.8f);

        if (!(player instanceof ServerPlayer serverPlayer)) return;

        serverPlayer.getInventory().add(new ItemStack(ModItems.SUNSTONE.get()));

        BenderData.of(serverPlayer).ifPresent(data -> {
            BenderState state = data.state();
            if (state.getElement() == Element.FIRE) {
                state.setTier(MasteryTier.MASTER);
                BenderCapability.sync(serverPlayer);
            }
        });

        serverPlayer.displayClientMessage(
                Component.translatable("message.avatarbending.dancing_dragon_complete"), false);
    }

    private static BlockPos findNearestPedestal(ServerLevel level, BlockPos from) {
        BlockPos best = null;
        long bestDist = Long.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(
                from.offset(-SEARCH_RADIUS, -SEARCH_RADIUS, -SEARCH_RADIUS),
                from.offset(SEARCH_RADIUS, SEARCH_RADIUS, SEARCH_RADIUS))) {
            if (level.getBlockState(pos).getBlock() instanceof RisingPedestalBlock) {
                long d = pos.distSqr(from);
                if (d < bestDist) { bestDist = d; best = pos.immutable(); }
            }
        }
        return best;
    }
}
```

This is also the real implementation `Task 2`'s `DragonStepPlateBlock.entityInside` was
written against — if Task 2 used a temporary no-op stub to get its own build green, delete
that stub now.

- [ ] **Step 7: Lang entry**

Add to `en_us.json`:

```json
"message.avatarbending.dancing_dragon_complete": "You have performed the Dancing Dragon. You are a Master."
```

- [ ] **Step 8: Run the full suite and build**

Run: `./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL, all tests including the 5 new `DragonSequence` tests passing.

- [ ] **Step 9: Verify in game**

This needs at least 2 pads and a pedestal, which is enough to prove the logic without
waiting for the full chamber in Task 6:

```
/setblock ~ ~ ~ avatarbending:rising_pedestal
/setblock ~1 ~ ~ avatarbending:dragon_step_plate[step=0]
/setblock ~2 ~ ~ avatarbending:dragon_step_plate[step=1]
/bending awaken fire
```

Step on pad 0 then pad 1 — nothing visible yet (only 2 of 20). Confirm the reset rule instead:
step on pad 1 first (without pad 0) and verify no progress is silently made, then step 0,
wait more than 5 seconds, then step 1 — it must have reset. This is the same rule the unit
tests already proved; this step only confirms the block-to-trial wiring, not the sequencing
math again.

- [ ] **Step 10: Commit**

```bash
git add -A
git commit -m "feat(worldgen): implement the Dancing Dragon master-trial gate"
```

---

### Task 5: Caldera Town — the awakening trial and the settlement structure

Canon reference (Fire spec section 3, master spec section 8 and 9): the common Fire Nation
settlement, built vertically because volcanic islands have little flat land, laid out in
wedges radiating from a central square, containing the firebending academy where a
non-bender awakens as a firebender.

**Deviation, stated explicitly (master spec section 4 rule):** canon names the academy as
the awakening trial's location but does not describe the ceremony itself. The brazier
interaction below is this mod's own filling-in, not a wiki fact.

**Files:**
- Create: `src/main/java/com/avatarbending/block/AwakeningBrazierBlock.java`
- Modify: `src/main/java/com/avatarbending/registry/ModBlocks.java`
- Modify: `build_scripts/generate_fire_block_textures.py` (add the brazier texture)
- Create: `src/main/resources/assets/avatarbending/blockstates/awakening_brazier.json`
- Create: `src/main/resources/assets/avatarbending/models/block/awakening_brazier.json`
- Create: `src/main/resources/assets/avatarbending/models/item/awakening_brazier.json`
- Modify: `src/main/resources/assets/avatarbending/lang/en_us.json`

**Interfaces:**
- Consumes: `BenderData`, `BenderState.awaken`, `Element`, `MasteryTier`, `BenderCapability`
- Produces: `ModBlocks.AWAKENING_BRAZIER` (`RegistryObject<Block>`)

- [ ] **Step 1: Implement `AwakeningBrazierBlock`**

```java
package com.avatarbending.block;

import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;

public class AwakeningBrazierBlock extends Block {
    public AwakeningBrazierBlock(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull InteractionResult use(BlockState state, Level level, BlockPos pos,
                                           Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }

        BenderData.of(serverPlayer).ifPresent(data -> {
            var s = data.state();
            if (s.getElement() != Element.NONE) {
                serverPlayer.displayClientMessage(
                        Component.translatable("message.avatarbending.already_a_bender"), true);
                return;
            }
            s.awaken(Element.FIRE);
            s.setTier(MasteryTier.NOVICE);
            BenderCapability.sync(serverPlayer);
            level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1.0f, 0.7f);
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 1.0,
                        pos.getZ() + 0.5, 30, 0.4, 0.6, 0.4, 0.03);
            }
            serverPlayer.displayClientMessage(
                    Component.translatable("message.avatarbending.awakened_fire"), false);
        });
        return InteractionResult.CONSUME;
    }
}
```

- [ ] **Step 2: Register it**

Add to `ModBlocks.java`:

```java
public static final RegistryObject<Block> AWAKENING_BRAZIER = BLOCKS.register(
        "awakening_brazier",
        () -> new com.avatarbending.block.AwakeningBrazierBlock(Block.Properties.of()
                .mapColor(MapColor.FIRE)
                .strength(3.0f, 6.0f)
                .lightLevel(state -> 12)
                .sound(SoundType.NETHERITE_BLOCK)));

public static final RegistryObject<Item> AWAKENING_BRAZIER_ITEM = ModItems.ITEMS.register(
        "awakening_brazier", () -> new BlockItem(AWAKENING_BRAZIER.get(), new Item.Properties()));
```

- [ ] **Step 3: Add its texture**

Append to `build_scripts/generate_fire_block_textures.py`:

```python
def awakening_brazier():
    img = Image.new('RGBA', (16, 16), STONE_DARK)
    px = img.load()
    for x in range(2, 14):
        for y in range(2, 14):
            px[x, y] = EMBER if (x + y) % 2 == 0 else EMBER_DARK
    for x in range(6, 10):
        for y in range(5, 11):
            px[x, y] = (255, 210, 120, 255)
    img.save(os.path.join(OUT, 'awakening_brazier.png'))
```

Add `awakening_brazier()` to `main()`'s body, then re-run:
`python build_scripts/generate_fire_block_textures.py`

- [ ] **Step 4: Blockstate, models and lang**

`assets/avatarbending/blockstates/awakening_brazier.json`:

```json
{ "variants": { "": { "model": "avatarbending:block/awakening_brazier" } } }
```

`assets/avatarbending/models/block/awakening_brazier.json`:

```json
{ "parent": "minecraft:block/cube_all", "textures": { "all": "avatarbending:block/awakening_brazier" } }
```

`assets/avatarbending/models/item/awakening_brazier.json`:

```json
{ "parent": "avatarbending:block/awakening_brazier" }
```

Add to `en_us.json`:

```json
"block.avatarbending.awakening_brazier": "Awakening Brazier",
"message.avatarbending.already_a_bender": "The flame does not answer you again",
"message.avatarbending.awakened_fire": "The flame answers. You are a firebender."
```

- [ ] **Step 5: Build**

Run: `./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 6: Commit**

```bash
git add -A
git commit -m "feat(worldgen): add the firebending academy's awakening brazier"
```

---

### Task 6: Caldera Town — build the structure and place it in the world

**Files:**
- Create: `build_scripts/generate_caldera_town.py`
- Create: `src/main/resources/data/avatarbending/worldgen/structure/caldera_town.json`
- Create: `src/main/resources/data/avatarbending/worldgen/structure_set/caldera_town.json`
- Create: `src/main/resources/data/avatarbending/worldgen/template_pool/caldera_town.json`
- Create: `src/main/resources/data/avatarbending/tags/worldgen/biome/has_structure/caldera_town.json`

**Interfaces:**
- Consumes: `nbt_writer` (Task 1), `avatarbending:awakening_brazier` (Task 5)
- Produces: `data/avatarbending/structures/caldera_town.nbt`; the world places it as a
  vanilla jigsaw structure keyed to `avatarbending:caldera_town`

**Note on an uncertain API.** The master spec's critical context names "biome tags via
`BiomeModifier` JSON" as the placement mechanism. Having looked at how this actually works
in 1.20.1 (and in the Hogwarts Magic mod's own working structures, which use the same jigsaw
system): a structure's biome membership is a property of the **structure JSON's own
`"biomes"` field**, which accepts a `#namespace:tag` reference — there is no
`forge:add_structures` Biome Modifier type in Forge 47.x. Biome Modifiers add *features,
spawns, carvers and spawn costs* to an existing biome; they do not attach a structure. This
plan therefore uses the proven, simpler mechanism: a custom tag under
`tags/worldgen/biome/has_structure/` listing the target vanilla biomes, referenced directly
by the structure JSON's `"biomes"` field. If a genuine `add_structures` Biome Modifier does
turn out to exist in 47.4.23, switching to it is a one-file change and not required for
correctness.

**Second deviation.** The Fire spec places Caldera Town in "volcanic, badlands, savanna"
biomes. Vanilla 1.20.1 has no volcanic biome. This plan targets `minecraft:badlands`,
`minecraft:eroded_badlands`, `minecraft:wooded_badlands`, `minecraft:savanna` and
`minecraft:savanna_plateau` — the closest existing biomes to "hot, dry, little vegetation."
A true volcanic biome is out of scope for this plan and would be its own worldgen task.

- [ ] **Step 1: Write the structure build script**

Create `build_scripts/generate_caldera_town.py`:

```python
"""Caldera Town: the common Fire Nation settlement.

Canon (Fire spec section 3): builds vertically, not horizontally, because volcanic islands
have little flat land; wood and stone; tatami interiors; pagoda roofs with sweeping eaves
painted red, gold also common; poorer towns lay out in wedges radiating from a central
square like spokes of a wheel (Fire Fountain City).

    python build_scripts/generate_caldera_town.py

Deviation (explicit, per master spec section 4): canon does not give exact building
dimensions. The footprints below are this mod's own reasonable filling-in.
"""
import os
from nbt_writer import build_template, write_nbt, fill, fill_tex, put, stair

OUT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
                    'src', 'main', 'resources', 'data', 'avatarbending', 'structure',
                    'caldera_town.nbt')

GROUND = [('minecraft:black_concrete_powder', 3), ('minecraft:basalt', 2), ('minecraft:blackstone', 2)]
PATH = [('minecraft:polished_andesite', 3), ('minecraft:andesite', 1), ('minecraft:smooth_stone', 1)]
WALL = [('minecraft:red_terracotta', 3), ('minecraft:white_terracotta', 2), ('minecraft:red_concrete', 1)]
TRIM = 'minecraft:gold_block'
TATAMI = [('minecraft:green_carpet', 3), ('minecraft:brown_carpet', 1)]
ROOF = 'minecraft:dark_oak_stairs'
ROOF_SLAB = 'minecraft:dark_oak_slab'

CENTER = (20, 0, 20)


def ground_and_paths(b):
    cx, _, cz = CENTER
    fill_tex(b, 0, 0, 0, 40, 0, 40, GROUND, salt=0)
    for r in range(0, 19):
        for w in (-1, 0, 1):
            fill_tex(b, cx + r, 0, cz + w, cx + r, 0, cz + w, PATH, salt=1)
            fill_tex(b, cx - r, 0, cz + w, cx - r, 0, cz + w, PATH, salt=2)
            fill_tex(b, cx + w, 0, cz + r, cx + w, 0, cz + r, PATH, salt=3)
            fill_tex(b, cx + w, 0, cz - r, cx + w, 0, cz - r, PATH, salt=4)
    fill_tex(b, cx - 4, 0, cz - 4, cx + 4, 0, cz + 4, PATH, salt=5)


def central_pillar(b):
    cx, _, cz = CENTER
    fill(b, cx, 1, cz, cx, 6, cz, 'minecraft:red_nether_brick')
    put(b, (cx, 7, cz), 'minecraft:lantern')
    for dx, dz in ((-2, 0), (2, 0)):
        put(b, (cx + dx, 1, cz + dz), 'minecraft:campfire', )
        b[(cx + dx, 1, cz + dz)] = ('minecraft:campfire', {'lit': 'true'}, None)


def pagoda_building(b, x0, z0, w, d, floors, salt):
    """A 2-3 story building: tatami floors, red/white walls with a gold trim course, a
    sweeping-eave pagoda roof built from stairs stepping outward beyond the wall line."""
    x1, z1 = x0 + w - 1, z0 + d - 1
    floor_height = 4

    for level in range(floors):
        y0 = level * floor_height
        fill_tex(b, x0 + 1, y0, z0 + 1, x1 - 1, y0, z1 - 1, TATAMI, salt=salt + level)
        for x in range(x0, x1 + 1):
            for z in (z0, z1):
                fill_tex(b, x, y0 + 1, z, x, y0 + 3, z, WALL, salt=salt)
        for z in range(z0, z1 + 1):
            for x in (x0, x1):
                fill_tex(b, x, y0 + 1, z, x, y0 + 3, z, WALL, salt=salt)
        for x in range(x0, x1 + 1):
            put(b, (x, y0, z0), TRIM)
            put(b, (x, y0, z1), TRIM)
        for z in range(z0, z1 + 1):
            put(b, (x0, y0, z), TRIM)
            put(b, (x1, y0, z), TRIM)
        fill(b, x0 + 1, y0 + 1, z0 + 1, x1 - 1, y0 + 3, z1 - 1, 'minecraft:air')

    ry = floors * floor_height + 1
    for i, (ex0, ez0, ex1, ez1) in enumerate([
        (x0 - 1, z0 - 1, x1 + 1, z1 + 1),
        (x0, z0, x1, z1),
    ]):
        y = ry + i
        for x in range(ex0, ex1 + 1):
            stair(b, (x, y, ez0), ROOF, 'north')
            stair(b, (x, y, ez1), ROOF, 'south')
        for z in range(ez0, ez1 + 1):
            stair(b, (ex0, y, z), ROOF, 'west')
            stair(b, (ex1, y, z), ROOF, 'east')
    fill(b, x0, ry + 2, z0, x1, ry + 2, z1, ROOF_SLAB, {'type': 'bottom'})
    # door gap, ground floor, facing the central square
    door_x = (x0 + x1) // 2
    fill(b, door_x, 1, z1, door_x, 2, z1, 'minecraft:air')


def academy(b, x0, z0):
    """The larger academy building: the awakening trial site, plus a Novice scroll chest."""
    w, d, floors = 9, 11, 2
    pagoda_building(b, x0, z0, w, d, floors, salt=50)
    cx, cz = x0 + w // 2, z0 + d // 2
    put(b, (cx, 1, cz), 'avatarbending:awakening_brazier')
    b[(x0 + 2, 1, z0 + 2)] = ('minecraft:chest', {'facing': 'south'},
                              {'id': 'minecraft:chest', 'LootTable': 'avatarbending:chests/caldera_town_novice'})
    # a plain red banner at the entrance stands in for the Fire Nation insignia -- see
    # Task 6's plan note on why this isn't a custom multi-layer pattern
    b[(cx, 4, z0 + d - 1)] = ('minecraft:red_wall_banner', {'facing': 'south'}, None)
    # the Fire Lord portrait, framed, kept indoors in a prominent place
    b[(x0 + 2, 3, z0 + 1)] = ('minecraft:item_frame', None, None)  # placeholder cell, overwritten below


def fire_lord_portrait_entity(x, y, z, facing_byte):
    return {
        'pos': ('list', 'double', [('double', x + 0.5), ('double', y + 0.5), ('double', z + 0.5)]),
        'blockPos': ('list', 'int', [('int', x), ('int', y), ('int', z)]),
        'nbt': ('compound', {
            'id': ('string', 'minecraft:item_frame'),
            'Facing': ('byte', facing_byte),
            'TileX': ('int', x), 'TileY': ('int', y), 'TileZ': ('int', z),
            'Item': ('compound', {
                'id': ('string', 'avatarbending:fire_lord_portrait'),
                'Count': ('byte', 1),
            }),
        }),
    }


def main():
    b = {}
    entities = []
    ground_and_paths(b)
    central_pillar(b)

    # four houses, one per quadrant off the central square
    pagoda_building(b, 4, 4, 7, 7, 2, salt=10)
    pagoda_building(b, 30, 4, 7, 7, 2, salt=11)
    pagoda_building(b, 4, 30, 7, 7, 3, salt=12)
    pagoda_building(b, 30, 30, 7, 7, 2, salt=13)

    academy(b, 15, 2)
    del b[(15 + 2, 3, 2 + 1)]  # remove the placeholder cell; the frame is an entity, not a block
    entities.append(fire_lord_portrait_entity(15 + 2, 3, 2 + 1, 2))  # Facing 2 = south

    write_nbt(OUT, build_template(b, entities))
    print('wrote', OUT, '-', len(b), 'blocks,', len(entities), 'entities')


if __name__ == '__main__':
    main()
```

- [ ] **Step 2: Run it**

```bash
cd "C:/Users/alonl/OneDrive/Desktop/avatar_mod"
python build_scripts/generate_caldera_town.py
```

Expected: `wrote .../caldera_town.nbt - N blocks, 1 entities`.

- [ ] **Step 3: Render — flat first, then the mandatory textured cutaway**

```bash
python .claude/skills/rendering-minecraft-structures/render_structure.py \
  src/main/resources/data/avatarbending/structures/caldera_town.nbt
```

Check layout only: four houses around the square, the academy larger than the houses, paths
radiating in a cross. Then export and view textured, **cut**, because the buildings are
sealed boxes from outside per the master spec's own listed example:

```bash
python .claude/skills/rendering-minecraft-structures/textured/export_assets.py \
  src/main/resources/data/avatarbending/structures/caldera_town.nbt \
  --jar ~/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar \
  --mod src/main/resources/assets/avatarbending
```

Open `http://localhost:8731/?nbt=caldera_town.nbt&cut=z&hide=water&yaw=0.7&pitch=0.55`.

Look for, specifically:
- the tatami-carpet floors and gold trim course are visible and not lost under the roof
- the roof reads as a stepped, sweeping eave (two courses of stairs), not a flat cap
- the academy's brazier and chest are reachable, not buried in a wall
- **density**: confirm this by eye in the textured view, not the flat one — a wall built
  from three terracotta variants should read as textured stone, not a chessboard (if the
  three colors look like a chessboard rather than a blend, `WALL`'s palette weights need
  adjusting, per the skill's "palette contrast" common mistake)

- [ ] **Step 4: Register the jigsaw structure**

`data/avatarbending/worldgen/structure/caldera_town.json`:

```json
{
  "type": "minecraft:jigsaw",
  "biomes": "#avatarbending:has_structure/caldera_town",
  "step": "surface_structures",
  "spawn_overrides": {},
  "terrain_adaptation": "beard_thin",
  "start_pool": "avatarbending:caldera_town",
  "size": 1,
  "start_height": { "absolute": 0 },
  "max_distance_from_center": 80,
  "use_expansion_hack": false,
  "project_start_to_heightmap": "WORLD_SURFACE_WG"
}
```

`data/avatarbending/worldgen/structure_set/caldera_town.json`:

```json
{
  "structures": [ { "structure": "avatarbending:caldera_town", "weight": 1 } ],
  "placement": {
    "type": "minecraft:random_spread",
    "spacing": 24,
    "separation": 10,
    "salt": 741230101
  }
}
```

`data/avatarbending/worldgen/template_pool/caldera_town.json`:

```json
{
  "fallback": "minecraft:empty",
  "elements": [
    {
      "weight": 1,
      "element": {
        "element_type": "minecraft:single_pool_element",
        "location": "avatarbending:caldera_town",
        "processors": "minecraft:empty",
        "projection": "rigid"
      }
    }
  ]
}
```

`data/avatarbending/tags/worldgen/biome/has_structure/caldera_town.json`:

```json
{
  "values": [
    "minecraft:badlands",
    "minecraft:eroded_badlands",
    "minecraft:wooded_badlands",
    "minecraft:savanna",
    "minecraft:savanna_plateau"
  ]
}
```

- [ ] **Step 5: Verify placement in game**

Run: `./gradlew runClient`

```
/locate structure avatarbending:caldera_town
```

Teleport there. Confirm: the town is oriented sensibly against terrain (jigsaw's
`WORLD_SURFACE_WG` heightmap projection may leave a house's ground floor partly buried on
sloped terrain — if severe, note it for a future terrain-adaptation pass rather than fixing
blind here), the academy's brazier awakens a fresh character
(`/bending awaken` should be unnecessary — right-click the brazier as a non-bender instead),
and the chest is present (empty until Task 7 wires the loot table).

- [ ] **Step 6: Commit**

```bash
git add -A
git commit -m "feat(worldgen): add Caldera Town structure and jigsaw placement"
```

---

### Task 7: Sun Warrior Ruins — the ancient city and the sunstone chamber

Canon reference (Fire spec section 3): "a stone metropolis overgrown with vines, modelled
on Mesopotamian ziggurats and Mayan/Aztec ruins... deliberately unlike the modern nation."
Contains the primary ziggurat with a dragon mural, a courtyard with a red gem and ground
calendar, the sunstone chamber (built on the `DragonStepPlateBlock`/`RisingPedestalBlock`
mechanic from Tasks 2 and 4), the Eternal Flame chamber atop the pyramid, and the
Sun-Blessed Peak.

**Deviation, stated explicitly.** The Fire spec calls the ruins "heavily booby-trapped
throughout." This plan implements **one** representative trap — the glue-geyser guarding the
sunstone chamber's approach corridor — rather than saturating the whole structure. A fuller
trap pass is good scope for later polish, not a requirement this task silently drops.

**Second deviation.** The Ran and Shaw offering rite is explicitly flagged in the Fire
spec's own "Open items" section as possibly deferred past Phase 1, since it needs two dragon
entities with custom AI and animation. This plan builds the Sun-Blessed Peak's **geometry**
(the two facing platforms, the caves, the connecting bridge) so it exists in the world and
reads correctly, and ships the Eternal Flame item fully functional, but does **not** implement
dragon NPCs or a turn-in ritual — consistent with the spec's own stated uncertainty, not a
silent scope cut.

**Files:**
- Create: `build_scripts/generate_sun_warrior_ruins.py`
- Create: `src/main/resources/data/avatarbending/worldgen/structure/sun_warrior_ruins.json`
- Create: `src/main/resources/data/avatarbending/worldgen/structure_set/sun_warrior_ruins.json`
- Create: `src/main/resources/data/avatarbending/worldgen/template_pool/sun_warrior_ruins.json`
- Create: `src/main/resources/data/avatarbending/tags/worldgen/biome/has_structure/sun_warrior_ruins.json`

**Interfaces:**
- Consumes: `nbt_writer`, `avatarbending:dragon_step_plate`, `avatarbending:rising_pedestal`
- Produces: `data/avatarbending/structures/sun_warrior_ruins.nbt`, placed as
  `avatarbending:sun_warrior_ruins`

- [ ] **Step 1: Write the structure build script**

Create `build_scripts/generate_sun_warrior_ruins.py`:

```python
"""Sun Warrior Ruins: the rare, ancient Fire Nation site.

Canon (Fire spec section 3): a stone metropolis overgrown with vines, modelled on
Mesopotamian ziggurats and Mayan/Aztec ruins -- deliberately unlike the modern nation.

    python build_scripts/generate_sun_warrior_ruins.py

Local y=0 is the sunstone chamber floor, buried below the courtyard; y=8 is the courtyard
and ground level; the ziggurat and Sun-Blessed Peak rise from there. The structure JSON
offsets this template downward from the sampled terrain heightmap so the courtyard, not the
chamber floor, ends up at the surface -- see Task 7's structure JSON for the exact offset.
"""
import math
import os
from nbt_writer import build_template, write_nbt, fill, fill_tex, put, stair, slab

OUT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
                    'src', 'main', 'resources', 'data', 'avatarbending', 'structure',
                    'sun_warrior_ruins.nbt')

STONE = [('minecraft:stone_bricks', 3), ('minecraft:mossy_stone_bricks', 3),
         ('minecraft:cracked_stone_bricks', 1), ('minecraft:cobblestone', 1)]
MURAL = [('minecraft:chiseled_stone_bricks', 2), ('minecraft:cracked_stone_bricks', 2),
         ('minecraft:deepslate_bricks', 1)]
FLOOR_CALENDAR = [('minecraft:smooth_quartz', 2), ('minecraft:andesite', 2), ('minecraft:stone', 1)]
CAVE = [('minecraft:blackstone', 3), ('minecraft:polished_blackstone', 1), ('minecraft:basalt', 2)]
CHAMBER_FLOOR_Y = 0
COURTYARD_Y = 8


def vine_scatter(b, positions, salt):
    import sys
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    from nbt_writer import noise
    for pos in positions:
        if noise(pos[0], pos[1], pos[2], salt) < 0.35:
            put(b, pos, 'minecraft:vine', {'south': 'true'})


def ziggurat(b, cx, cz):
    """A 3-tier stepped pyramid with a cracked dragon-mural band on the front face."""
    tiers = [(19, 4), (13, 4), (7, 5)]  # (half-width, height) per tier, narrowing upward
    y = COURTYARD_Y
    exterior = []
    for half, height in tiers:
        x0, x1 = cx - half, cx + half
        z0, z1 = cz - half, cz + half
        fill_tex(b, x0, y, z0, x1, y + height - 1, z1, STONE, salt=100 + half, ground=y)
        fill(b, x0 + 1, y + 1, z0 + 1, x1 - 1, y + height - 1, z1 - 1, 'minecraft:air')
        for x in range(x0, x1 + 1):
            exterior.append((x, y, z0))
            exterior.append((x, y + height - 1, z0))
        y += height
    vine_scatter(b, exterior, salt=7)

    # dragon mural: a blended band on the lowest tier's south face, eroded/cracked palette
    half0 = tiers[0][0]
    fill_tex(b, cx - 6, COURTYARD_Y + 1, cz - half0, cx + 6, COURTYARD_Y + 3, cz - half0, MURAL, salt=200)

    # Eternal Flame chamber, atop the pyramid
    top_half = tiers[-1][0]
    top_y = y
    fill_tex(b, cx - 3, top_y, cz - 3, cx + 3, top_y + 3, cz + 3, STONE, salt=300)
    fill(b, cx - 2, top_y + 1, cz - 2, cx + 2, top_y + 2, cz + 2, 'minecraft:air')
    put(b, (cx, top_y + 1, cz), 'minecraft:soul_campfire', )
    b[(cx, top_y + 1, cz)] = ('minecraft:soul_campfire', {'lit': 'true'}, None)
    b[(cx + 1, top_y + 1, cz)] = ('minecraft:chest', {'facing': 'west'},
                                  {'id': 'minecraft:chest',
                                   'LootTable': 'avatarbending:chests/eternal_flame_chamber'})
    return top_y + 4


def courtyard(b, cx, cz, ziggurat_half):
    """Red-gem plinth and a ground calendar of concentric rings."""
    radius = 10
    for x in range(cx - radius, cx + radius + 1):
        for z in range(cz - radius, cz + radius + 1):
            d = math.hypot(x - cx, z - cz)
            if d <= radius:
                ring = int(d) % 3
                block = FLOOR_CALENDAR[ring % len(FLOOR_CALENDAR)][0]
                put(b, (x, COURTYARD_Y - 1, z), block)
    fill(b, cx, COURTYARD_Y, cz, cx, COURTYARD_Y + 1, cz, 'minecraft:polished_blackstone_bricks')
    put(b, (cx, COURTYARD_Y + 2, cz), 'minecraft:red_stained_glass')
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        put(b, (cx + dx, COURTYARD_Y + 2, cz + dz), 'minecraft:red_stained_glass')


def sunstone_chamber(b, cx, cz):
    """Twenty Dancing Dragon statues and pressure pads around a central rising pedestal,
    numbered 0..19 in the same order the statues are meant to be read in."""
    radius_pads = 5
    radius_statues = 8
    fill_tex(b, cx - 9, CHAMBER_FLOOR_Y, cz - 9, cx + 9, CHAMBER_FLOOR_Y + 5, cz + 9, STONE, salt=400,
             ground=CHAMBER_FLOOR_Y)
    fill(b, cx - 8, CHAMBER_FLOOR_Y + 1, cz - 8, cx + 8, CHAMBER_FLOOR_Y + 4, cz + 8, 'minecraft:air')

    put(b, (cx, CHAMBER_FLOOR_Y, cz), 'avatarbending:rising_pedestal')

    for i in range(20):
        angle = 2 * math.pi * i / 20
        px = cx + round(radius_pads * math.cos(angle))
        pz = cz + round(radius_pads * math.sin(angle))
        b[(px, CHAMBER_FLOOR_Y, pz)] = ('avatarbending:dragon_step_plate', {'step': str(i), 'powered': 'false'}, None)

        sx = cx + round(radius_statues * math.cos(angle))
        sz = cz + round(radius_statues * math.sin(angle))
        fill(b, sx, CHAMBER_FLOOR_Y + 1, sz, sx, CHAMBER_FLOOR_Y + 3, sz, 'minecraft:chiseled_stone_bricks')
        put(b, (sx, CHAMBER_FLOOR_Y + 4, sz), 'minecraft:lantern')

    # descent corridor from the courtyard down to the chamber, with the glue-geyser trap
    corridor_x = cx
    for y in range(CHAMBER_FLOOR_Y + 1, COURTYARD_Y):
        fill(b, corridor_x - 1, y, cz - 8, corridor_x + 1, y, cz - 8, 'minecraft:air')
        fill_tex(b, corridor_x - 1, y, cz - 9, corridor_x + 1, y, cz - 9, STONE, salt=500)
        stair(b, (corridor_x - 1, y, cz - 8 - (COURTYARD_Y - y)), 'minecraft:stone_brick_stairs', 'south')


def glue_geyser_trap(b, x, y, z):
    """A hidden dispenser fires a lingering slowness potion when the tripwire is crossed --
    the corridor's one representative trap (see Task 7's plan note on scope)."""
    put(b, (x - 1, y, z), 'minecraft:tripwire_hook', {'facing': 'east'})
    put(b, (x + 1, y, z), 'minecraft:tripwire_hook', {'facing': 'west'})
    put(b, (x, y, z), 'minecraft:tripwire', {'facing': 'north', 'attached': 'true'})
    b[(x - 1, y + 1, z)] = ('minecraft:dispenser', {'facing': 'east'},
                            {'id': 'minecraft:dispenser', 'Items': ('list', 'compound', [
                                ('compound', {
                                    'Slot': ('byte', 0), 'Count': ('byte', 1),
                                    'id': ('string', 'minecraft:lingering_potion'),
                                    'tag': ('compound', {'Potion': ('string', 'minecraft:slowness')}),
                                }),
                            ])})


def sun_blessed_peak(b, x0, cz):
    """Two facing platforms with dragon-cave alcoves, joined by a long bridge. Geometry only
    -- see Task 7's plan note on the deferred Ran/Shaw rite."""
    y = COURTYARD_Y + 6
    for side, cx in ((0, x0), (1, x0 + 26)):
        fill_tex(b, cx - 4, y - 6, cz - 4, cx + 4, y, cz + 4, CAVE, salt=600 + side)
        fill(b, cx - 3, y - 4, cz - 3, cx + 3, y - 1, cz + 3, 'minecraft:air')
        fill(b, cx - 2, y + 1, cz - 2, cx + 2, y + 1, cz + 2, 'minecraft:polished_blackstone')
    for x in range(x0 + 4, x0 + 23):
        put(b, (x, y + 1, cz), 'minecraft:polished_blackstone')
        put(b, (x, y + 2, cz - 1), 'minecraft:chain')
        put(b, (x, y + 2, cz + 1), 'minecraft:chain')


def main():
    b = {}
    cx, cz = 25, 20
    ziggurat(b, cx, cz + 14)
    courtyard(b, cx, cz)
    sunstone_chamber(b, cx, cz)
    glue_geyser_trap(b, cx, COURTYARD_Y - 3, cz - 8)
    b[(cx - 3, CHAMBER_FLOOR_Y + 1, cz + 3)] = (
        'minecraft:chest', {'facing': 'north'},
        {'id': 'minecraft:chest', 'LootTable': 'avatarbending:chests/sun_warrior_adept'})
    sun_blessed_peak(b, 55, cz)

    write_nbt(OUT, build_template(b))
    print('wrote', OUT, '-', len(b), 'blocks')


if __name__ == '__main__':
    main()
```

- [ ] **Step 2: Run it**

```bash
python build_scripts/generate_sun_warrior_ruins.py
```

- [ ] **Step 3: Render — flat layout check, then the mandatory textured cutaway**

```bash
python .claude/skills/rendering-minecraft-structures/render_structure.py \
  src/main/resources/data/avatarbending/structures/sun_warrior_ruins.nbt
```

Then export and view textured with the cutaway — this structure is opaque on every side
(ziggurat, chamber and both cave platforms are solid shells):

```bash
python .claude/skills/rendering-minecraft-structures/textured/export_assets.py \
  src/main/resources/data/avatarbending/structures/sun_warrior_ruins.nbt \
  --jar ~/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar \
  --mod src/main/resources/assets/avatarbending
```

Open `http://localhost:8731/?nbt=sun_warrior_ruins.nbt&cut=z&yaw=0.9&pitch=0.4&dist=60`, then
again with `cut=x` to see the sunstone chamber's cross-section specifically.

Check, specifically:
- the 20 pads and 20 statues actually form a readable circle around the pedestal, not a
  scattered mess (a wrong `math.cos`/`math.sin` sign is invisible in the flat renderer's
  top-down feel but obvious from an isometric textured angle)
- the pedestal is reachable from the pad ring, not enclosed by it
- the mural band on the ziggurat reads as a distinct eroded panel, not indistinguishable
  from the surrounding wall (if it blends in, `MURAL`'s palette needs more contrast against
  `STONE` — but see the skill's "palette contrast" note: more contrast than about 40 luma
  starts reading as a chessboard, so widen gradually)
- **do not** judge the vine density from the flat renderer — confirm in the textured view
  that vines read as accents, not a solid green skin, per the skill's own worst historical
  mistake

- [ ] **Step 4: Register the jigsaw structure**

`data/avatarbending/worldgen/structure/sun_warrior_ruins.json`. This is the rare structure,
so `max_distance_from_center` and the structure set's spacing are both far larger than
Caldera Town's. `start_height.absolute` is negative to sink the template's local y=0 (the
sunstone chamber floor) below the sampled surface, leaving local y=8 (the courtyard) at
grade — see this task's script docstring:

```json
{
  "type": "minecraft:jigsaw",
  "biomes": "#avatarbending:has_structure/sun_warrior_ruins",
  "step": "surface_structures",
  "spawn_overrides": {},
  "terrain_adaptation": "beard_thin",
  "start_pool": "avatarbending:sun_warrior_ruins",
  "size": 1,
  "start_height": { "absolute": -8 },
  "max_distance_from_center": 120,
  "use_expansion_hack": false,
  "project_start_to_heightmap": "WORLD_SURFACE_WG"
}
```

`data/avatarbending/worldgen/structure_set/sun_warrior_ruins.json`:

```json
{
  "structures": [ { "structure": "avatarbending:sun_warrior_ruins", "weight": 1 } ],
  "placement": {
    "type": "minecraft:random_spread",
    "spacing": 96,
    "separation": 40,
    "salt": 741230102
  }
}
```

`data/avatarbending/worldgen/template_pool/sun_warrior_ruins.json`:

```json
{
  "fallback": "minecraft:empty",
  "elements": [
    {
      "weight": 1,
      "element": {
        "element_type": "minecraft:single_pool_element",
        "location": "avatarbending:sun_warrior_ruins",
        "processors": "minecraft:empty",
        "projection": "rigid"
      }
    }
  ]
}
```

`data/avatarbending/tags/worldgen/biome/has_structure/sun_warrior_ruins.json` — the same
badlands/savanna family as Caldera Town, since canon does not distinguish their biomes
beyond "ancient" and "rare":

```json
{
  "values": [
    "minecraft:badlands",
    "minecraft:eroded_badlands",
    "minecraft:wooded_badlands"
  ]
}
```

- [ ] **Step 5: Verify placement in game**

Run: `./gradlew runClient`

```
/locate structure avatarbending:sun_warrior_ruins
```

Teleport there. Confirm: the courtyard sits at roughly the surrounding terrain height (if it
is buried or floating well above it, the `start_height.absolute` offset needs adjusting —
this is exactly the kind of thing that must be checked in game, not assumed from the JSON),
the sunstone chamber is reachable via the descent corridor, the trap fires once when the
tripwire is crossed, and the Eternal Flame chamber chest at the pyramid's apex yields the
Eternal Flame item.

- [ ] **Step 6: Add the Eternal Flame chamber's loot table**

`data/avatarbending/loot_tables/chests/eternal_flame_chamber.json`:

```json
{
  "type": "minecraft:chest",
  "pools": [
    {
      "rolls": 1,
      "entries": [ { "type": "minecraft:item", "name": "avatarbending:eternal_flame" } ]
    }
  ]
}
```

The Novice and Adept scroll tables referenced by the two chests already placed in Task 6 and
this task's Step 1 (`caldera_town_novice.json`, `sun_warrior_adept.json`) are written in
Task 8, once the scroll items themselves exist — an empty chest until then is expected, not
a bug.

- [ ] **Step 7: Commit**

```bash
git add -A
git commit -m "feat(worldgen): add Sun Warrior Ruins with the sunstone chamber and Sun-Blessed Peak"
```

---

### Task 8: Scrolls for all 13 fire abilities, and their loot tables

**Resolving a tension between this plan's instructions and the design spec, stated
explicitly rather than picked silently:** the Fire spec's section 2 header is unambiguous —
"Master — taught by the master NPC only" — and master spec section 8 point 5 repeats it:
"Master abilities are taught only by that nation's master NPC after a second trial." A
scroll that could teach Lightning or Fire Breathing would let a player bypass the master NPC
entirely. This task therefore **registers a scroll item for all 13 abilities** (satisfying
"scroll items for all 13 fire abilities" as data), but **places only the 10 Novice and Adept
scrolls in loot tables**. The 3 Master scrolls (`scroll_fire_breathing`,
`scroll_jet_propulsion`, `scroll_lightning`) exist as registered items — reachable by
`/give` for admin testing — and are deliberately absent from every loot table, so the
master-NPC-only rule is never actually bypassable in normal play.

**Files:**
- Modify: `src/main/java/com/avatarbending/registry/ModItems.java`
- Modify: `build_scripts/generate_fire_item_textures.py` (add scroll generation)
- Create: `src/main/resources/assets/avatarbending/models/item/scroll_*.json` (12 new, one
  per ability other than `fire_fists` which 1A Task 9 already created)
- Create: `src/main/resources/data/avatarbending/loot_tables/chests/caldera_town_novice.json`
- Create: `src/main/resources/data/avatarbending/loot_tables/chests/sun_warrior_adept.json`
- Modify: `src/main/resources/assets/avatarbending/lang/en_us.json`

**Interfaces:**
- Consumes: `ScrollItem(Properties, String abilityId)` (1A Task 9)
- Produces: `ModItems.SCROLL_<NAME>` for the 12 abilities beyond `fire_fists`

- [ ] **Step 1: Register the remaining 12 scrolls**

Add to `ModItems.java`, following the exact pattern `SCROLL_FIRE_FISTS` already uses:

```java
private static RegistryObject<Item> scroll(String name, String abilityId) {
    return ITEMS.register("scroll_" + name,
            () -> new com.avatarbending.item.ScrollItem(new Item.Properties().stacksTo(1),
                    "avatarbending:" + abilityId));
}

// Novice
public static final RegistryObject<Item> SCROLL_FIRE_STREAM = scroll("fire_stream", "fire_stream");
public static final RegistryObject<Item> SCROLL_FIREBALL_BARRAGE = scroll("fireball_barrage", "fireball_barrage");
public static final RegistryObject<Item> SCROLL_FLAME_KNIVES = scroll("flame_knives", "flame_knives");
public static final RegistryObject<Item> SCROLL_BLAZING_RING = scroll("blazing_ring", "blazing_ring");

// Adept
public static final RegistryObject<Item> SCROLL_FIRE_WHIP = scroll("fire_whip", "fire_whip");
public static final RegistryObject<Item> SCROLL_FIRE_BLADE = scroll("fire_blade", "fire_blade");
public static final RegistryObject<Item> SCROLL_FLAME_SHIELD = scroll("flame_shield", "flame_shield");
public static final RegistryObject<Item> SCROLL_LEG_FORMS = scroll("leg_forms", "leg_forms");
public static final RegistryObject<Item> SCROLL_FLAME_CHARGE = scroll("flame_charge", "flame_charge");

// Master -- registered for data completeness only; never loot-tabled (see this task's note)
public static final RegistryObject<Item> SCROLL_FIRE_BREATHING = scroll("fire_breathing", "fire_breathing");
public static final RegistryObject<Item> SCROLL_JET_PROPULSION = scroll("jet_propulsion", "jet_propulsion");
public static final RegistryObject<Item> SCROLL_LIGHTNING = scroll("lightning", "lightning");
```

`scroll()` must be declared before its first use in Java field-initialization order, or
placed as a private static method above the fields — Java resolves static method calls in
field initializers regardless of textual order, but keep it above for readability.

- [ ] **Step 2: Extend the texture script**

Append to `build_scripts/generate_fire_item_textures.py`. Tier is encoded as a color band so
a Master scroll is visibly different from a Novice one even before reading its tooltip —
canon gives no scroll appearance to follow, so this is this mod's own convention, applied
consistently:

```python
TIER_BAND = {
    'novice': (168, 32, 28, 255),   # RED, reused from the 1A placeholder
    'adept': (60, 24, 90, 255),     # deep violet
    'master': GOLD,
}

SCROLLS = {
    'fire_stream': 'novice', 'fireball_barrage': 'novice', 'flame_knives': 'novice',
    'blazing_ring': 'novice',
    'fire_whip': 'adept', 'fire_blade': 'adept', 'flame_shield': 'adept',
    'leg_forms': 'adept', 'flame_charge': 'adept',
    'fire_breathing': 'master', 'jet_propulsion': 'master', 'lightning': 'master',
}


def scroll(name, tier):
    img = Image.new('RGBA', (16, 16), PARCHMENT)
    d = ImageDraw.Draw(img)
    band = TIER_BAND[tier]
    d.rectangle([0, 6, 15, 9], fill=band)
    d.rectangle([1, 0, 14, 2], fill=GOLD_DARK)
    d.rectangle([1, 13, 14, 15], fill=GOLD_DARK)
    img.save(os.path.join(OUT, 'scroll_' + name + '.png'))


def main():
    os.makedirs(OUT, exist_ok=True)
    sunstone()
    eternal_flame()
    fire_lord_portrait()
    for name, tier in SCROLLS.items():
        scroll(name, tier)
    print('wrote', 3 + len(SCROLLS), 'item textures to', OUT)
```

(This replaces Task 3's `main()` — `sunstone()`, `eternal_flame()` and
`fire_lord_portrait()` calls stay, the scroll loop is new.)

Run: `python build_scripts/generate_fire_item_textures.py`

- [ ] **Step 3: Item models**

Each of the 12 scrolls needs a model file identical in shape to 1A Task 9's
`scroll_fire_fists.json`, only the texture path changes. For `fire_stream`:

```json
{ "parent": "minecraft:item/generated", "textures": { "layer0": "avatarbending:item/scroll_fire_stream" } }
```

Repeat for `fireball_barrage`, `flame_knives`, `blazing_ring`, `fire_whip`, `fire_blade`,
`flame_shield`, `leg_forms`, `flame_charge`, `fire_breathing`, `jet_propulsion`, `lightning`
— 11 more files, save as `assets/avatarbending/models/item/scroll_<name>.json`.

- [ ] **Step 4: Loot tables**

`data/avatarbending/loot_tables/chests/caldera_town_novice.json`:

```json
{
  "type": "minecraft:chest",
  "pools": [
    {
      "rolls": { "min": 1, "max": 2 },
      "entries": [
        { "type": "minecraft:item", "name": "avatarbending:scroll_fire_fists", "weight": 1 },
        { "type": "minecraft:item", "name": "avatarbending:scroll_fire_stream", "weight": 1 },
        { "type": "minecraft:item", "name": "avatarbending:scroll_fireball_barrage", "weight": 1 },
        { "type": "minecraft:item", "name": "avatarbending:scroll_flame_knives", "weight": 1 },
        { "type": "minecraft:item", "name": "avatarbending:scroll_blazing_ring", "weight": 1 }
      ]
    }
  ]
}
```

`data/avatarbending/loot_tables/chests/sun_warrior_adept.json`:

```json
{
  "type": "minecraft:chest",
  "pools": [
    {
      "rolls": { "min": 1, "max": 2 },
      "entries": [
        { "type": "minecraft:item", "name": "avatarbending:scroll_fire_whip", "weight": 1 },
        { "type": "minecraft:item", "name": "avatarbending:scroll_fire_blade", "weight": 1 },
        { "type": "minecraft:item", "name": "avatarbending:scroll_flame_shield", "weight": 1 },
        { "type": "minecraft:item", "name": "avatarbending:scroll_leg_forms", "weight": 1 },
        { "type": "minecraft:item", "name": "avatarbending:scroll_flame_charge", "weight": 1 }
      ]
    }
  ]
}
```

- [ ] **Step 5: Lang entries**

Add all 12 to `en_us.json`, following the existing `scroll_fire_fists` / `ability.avatarbending.fire_fists`
pattern:

```json
"item.avatarbending.scroll_fire_stream": "Scroll: Fire Stream",
"item.avatarbending.scroll_fireball_barrage": "Scroll: Fireball Barrage",
"item.avatarbending.scroll_flame_knives": "Scroll: Flame Knives",
"item.avatarbending.scroll_blazing_ring": "Scroll: Blazing Ring",
"item.avatarbending.scroll_fire_whip": "Scroll: Fire Whip",
"item.avatarbending.scroll_fire_blade": "Scroll: Fire Blade",
"item.avatarbending.scroll_flame_shield": "Scroll: Flame Shield",
"item.avatarbending.scroll_leg_forms": "Scroll: Leg Forms",
"item.avatarbending.scroll_flame_charge": "Scroll: Flame Charge",
"item.avatarbending.scroll_fire_breathing": "Scroll: Fire Breathing",
"item.avatarbending.scroll_jet_propulsion": "Scroll: Jet Propulsion",
"item.avatarbending.scroll_lightning": "Scroll: Lightning",
"ability.avatarbending.fire_stream": "Fire Stream",
"ability.avatarbending.fireball_barrage": "Fireball Barrage",
"ability.avatarbending.flame_knives": "Flame Knives",
"ability.avatarbending.blazing_ring": "Blazing Ring",
"ability.avatarbending.fire_whip": "Fire Whip",
"ability.avatarbending.fire_blade": "Fire Blade",
"ability.avatarbending.flame_shield": "Flame Shield",
"ability.avatarbending.leg_forms": "Leg Forms",
"ability.avatarbending.flame_charge": "Flame Charge",
"ability.avatarbending.fire_breathing": "Fire Breathing",
"ability.avatarbending.jet_propulsion": "Jet Propulsion",
"ability.avatarbending.lightning": "Lightning"
```

- [ ] **Step 6: Build and verify**

Run: `./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL.

In game: `/give @s avatarbending:scroll_fire_whip` and right-click as a Novice-tier
firebender — per `BenderState.learn`'s existing tier check (1A Task 5), this must refuse
with "not skilled enough" until tier is Adept, proving the loot-tabled Adept scrolls cannot
be used to skip ahead either. Then open a generated Caldera Town chest (Task 6) and a Sun
Warrior Ruins chest (Task 7) and confirm each yields scrolls only from its own tier list.

- [ ] **Step 7: Commit**

```bash
git add -A
git commit -m "feat(item): add scrolls for all 13 fire abilities, loot Novice and Adept tiers only"
```

---

### Task 9: Armor sets

Canon reference (Fire spec section 4, table): Fire Army light, Fire Army heavy (the
skull-faceplate helmet, worn without it by officers), Imperial Firebender (three-point
helmet theme), Yuyan Archer, Fire Sage robes. The Fire Lord and Crown Prince headpieces
(section 5) are folded into this task rather than Task 3, since they need the same
`ArmorMaterial` infrastructure as everything else here.

**Note on an uncertain API.** This plan writes `ArmorMaterial` as an **interface** each set
implements (via a `FireArmorMaterial` enum), with `getDefenseForType(ArmorItem.Type)` and
`ArmorItem.Type` having four values `HELMET, CHESTPLATE, LEGGINGS, BOOTS`. This is the
1.20.x-era shape most contemporary Forge armor tutorials use, but this plan cannot confirm
the exact method set or `ArmorItem.Type`'s ordinal order against Forge 47.4.23's decompiled
sources. If the compiler disagrees, adjust `FireArmorMaterial` to match the real interface —
the values chosen (durability, defense, toughness) do not depend on which shape is correct.
Likewise, the armor layer texture path convention below
(`textures/models/armor/<material_name>_layer_1.png`) is the standard vanilla convention,
not something this plan can verify against 47.4.23 specifically.

**Deviation, stated explicitly.** Per-body-part UV texturing (the Fire Army heavy helmet's
skull-shaped faceplate, the Imperial helmet's three spikes, the Fire Sage's tall headpiece
silhouette) needs true 3D modeling, not a Python-generated flat texture. This task generates
a *correct, complete, working* base-color texture pass for every piece — real files, no
placeholders left blank — and flags the sculpted-silhouette pass as follow-up modeling work,
the same honesty 1A applied to its own placeholder scroll texture.

**Files:**
- Create: `src/main/java/com/avatarbending/registry/ModArmorMaterials.java`
- Modify: `src/main/java/com/avatarbending/registry/ModItems.java`
- Create: `build_scripts/generate_fire_armor_textures.py`
- Modify: `src/main/resources/assets/avatarbending/lang/en_us.json`

**Interfaces:**
- Consumes: `ModItems.ITEMS`
- Produces: `ModArmorMaterials.{FIRE_ARMY_LIGHT, FIRE_ARMY_HEAVY, IMPERIAL_FIREBENDER,
  YUYAN_ARCHER, FIRE_SAGE, REGALIA}` (`ArmorMaterial`); 22 `RegistryObject<Item>` in
  `ModItems` (5 sets x 4 pieces + 2 headpieces)

- [ ] **Step 1: Implement `ModArmorMaterials`**

```java
package com.avatarbending.registry;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;

public enum ModArmorMaterials implements ArmorMaterial {
    // canon: "sleeveless leather robe" -- the common, lightly-armored set
    FIRE_ARMY_LIGHT("fire_army_light", 12, defense(1, 3, 2, 1), 9,
            SoundEvents.ARMOR_EQUIP_LEATHER, 0.0f, 0.0f, () -> Ingredient.of(Items.LEATHER)),
    // canon: "cuirass, tassets ... flame crest" -- the iconic heavier silhouette
    FIRE_ARMY_HEAVY("fire_army_heavy", 20, defense(2, 5, 4, 2), 12,
            SoundEvents.ARMOR_EQUIP_IRON, 1.0f, 0.05f, () -> Ingredient.of(Items.IRON_INGOT)),
    // canon: elite, "almost entirely red," bell-shaped by Azulon's reign
    IMPERIAL_FIREBENDER("imperial_firebender", 24, defense(3, 6, 5, 2), 18,
            SoundEvents.ARMOR_EQUIP_GOLD, 1.5f, 0.1f, () -> Ingredient.of(Items.GOLD_INGOT)),
    // canon: "short jacket, poofy trousers" -- ranged, light and mobile
    YUYAN_ARCHER("yuyan_archer", 13, defense(1, 3, 2, 2), 11,
            SoundEvents.ARMOR_EQUIP_LEATHER, 0.0f, 0.0f, () -> Ingredient.of(Items.LEATHER)),
    // canon: ceremonial robes, non-combat, temple access only
    FIRE_SAGE("fire_sage", 10, defense(1, 2, 2, 1), 9,
            SoundEvents.ARMOR_EQUIP_GENERIC, 0.0f, 0.0f, () -> Ingredient.of(Items.RED_WOOL)),
    // Fire Lord / Crown Prince headpieces -- ceremonial gold, helmet slot only
    REGALIA("regalia", 15, defense(2, 0, 0, 0), 20,
            SoundEvents.ARMOR_EQUIP_GOLD, 0.0f, 0.0f, () -> Ingredient.of(Items.GOLD_INGOT));

    /** Indexed by {@link ArmorItem.Type} ordinal: HELMET, CHESTPLATE, LEGGINGS, BOOTS. */
    private static Map<ArmorItem.Type, Integer> defense(int helmet, int chest, int legs, int boots) {
        Map<ArmorItem.Type, Integer> map = new EnumMap<>(ArmorItem.Type.class);
        map.put(ArmorItem.Type.HELMET, helmet);
        map.put(ArmorItem.Type.CHESTPLATE, chest);
        map.put(ArmorItem.Type.LEGGINGS, legs);
        map.put(ArmorItem.Type.BOOTS, boots);
        return map;
    }

    private final String name;
    private final int durabilityMultiplier;
    private final Map<ArmorItem.Type, Integer> defensePerType;
    private final int enchantmentValue;
    private final SoundEvent equipSound;
    private final float toughness;
    private final float knockbackResistance;
    private final Supplier<Ingredient> repairIngredient;

    ModArmorMaterials(String name, int durabilityMultiplier, Map<ArmorItem.Type, Integer> defensePerType,
                       int enchantmentValue, SoundEvent equipSound, float toughness,
                       float knockbackResistance, Supplier<Ingredient> repairIngredient) {
        this.name = name;
        this.durabilityMultiplier = durabilityMultiplier;
        this.defensePerType = defensePerType;
        this.enchantmentValue = enchantmentValue;
        this.equipSound = equipSound;
        this.toughness = toughness;
        this.knockbackResistance = knockbackResistance;
        this.repairIngredient = repairIngredient;
    }

    private static final int[] BASE_DURABILITY = {13, 15, 16, 11}; // helmet, chest, legs, boots

    @Override
    public int getDurabilityForType(ArmorItem.Type type) {
        return BASE_DURABILITY[type.ordinal()] * durabilityMultiplier;
    }

    @Override
    public int getDefenseForType(ArmorItem.Type type) {
        return defensePerType.getOrDefault(type, 0);
    }

    @Override
    public int getEnchantmentValue() { return enchantmentValue; }

    @Override
    public SoundEvent getEquipSound() { return equipSound; }

    @Override
    public Ingredient getRepairIngredient() { return repairIngredient.get(); }

    @Override
    public String getName() { return "avatarbending:" + name; }

    @Override
    public float getToughness() { return toughness; }

    @Override
    public float getKnockbackResistance() { return knockbackResistance; }
}
```

- [ ] **Step 2: Register the 22 armor items**

Add to `ModItems.java`:

```java
private static void armorSet(String setName, ArmorMaterial material) {
    ITEMS.register(setName + "_helmet",
            () -> new ArmorItem(material, ArmorItem.Type.HELMET, new Item.Properties()));
    ITEMS.register(setName + "_chestplate",
            () -> new ArmorItem(material, ArmorItem.Type.CHESTPLATE, new Item.Properties()));
    ITEMS.register(setName + "_leggings",
            () -> new ArmorItem(material, ArmorItem.Type.LEGGINGS, new Item.Properties()));
    ITEMS.register(setName + "_boots",
            () -> new ArmorItem(material, ArmorItem.Type.BOOTS, new Item.Properties()));
}

static {
    armorSet("fire_army_light", ModArmorMaterials.FIRE_ARMY_LIGHT);
    armorSet("fire_army_heavy", ModArmorMaterials.FIRE_ARMY_HEAVY);
    armorSet("imperial_firebender", ModArmorMaterials.IMPERIAL_FIREBENDER);
    armorSet("yuyan_archer", ModArmorMaterials.YUYAN_ARCHER);
    armorSet("fire_sage", ModArmorMaterials.FIRE_SAGE);
}

public static final RegistryObject<Item> FIRE_LORD_HEADPIECE = ITEMS.register(
        "fire_lord_headpiece",
        () -> new ArmorItem(ModArmorMaterials.REGALIA, ArmorItem.Type.HELMET,
                new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC)));

public static final RegistryObject<Item> CROWN_PRINCE_HEADPIECE = ITEMS.register(
        "crown_prince_headpiece",
        () -> new ArmorItem(ModArmorMaterials.REGALIA, ArmorItem.Type.HELMET,
                new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
```

A static initializer block is used for the five sets, rather than 20 individual named
`RegistryObject` fields, because nothing else in the mod needs to reference
`FIRE_ARMY_LIGHT_HELMET` by name — `DeferredRegister` tracks them internally regardless of
whether the caller keeps the returned handle.

- [ ] **Step 3: Generate the textures**

Create `build_scripts/generate_fire_armor_textures.py`. This produces both the inventory
icon (16x16) and the two-layer humanoid overlay (64x32) for each set, and — since all 22
item model JSONs are identical in shape apart from their texture path — writes those too, so
none of them have to be hand-typed 22 times.

```python
"""Pillow textures + item models for the five Fire Nation armor sets and the two regalia
headpieces.

    python build_scripts/generate_fire_armor_textures.py

Base-color pass only -- see Task 9's plan note on the deferred sculpted-silhouette pass
(skull faceplate, three-point helmet spikes, Fire Sage headpiece shape). These are real,
complete, working textures; they are just flat color, not yet a modeled 3D shape.
"""
import json
import os
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX_ITEM = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending', 'textures', 'item')
TEX_ARMOR = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending', 'textures', 'models', 'armor')
MODELS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending', 'models', 'item')

# name -> (base color, trim color, accent color)
SETS = {
    'fire_army_light':      ((90, 30, 26, 255), (40, 15, 12, 255), (200, 170, 60, 255)),
    'fire_army_heavy':      ((120, 24, 20, 255), (30, 30, 30, 255), (210, 180, 70, 255)),
    'imperial_firebender':  ((168, 24, 20, 255), (20, 20, 20, 255), (235, 195, 60, 255)),
    'yuyan_archer':         ((100, 60, 30, 255), (60, 40, 20, 255), (200, 170, 60, 255)),
    'fire_sage':            ((168, 32, 28, 255), (255, 255, 255, 255), (235, 195, 60, 255)),
}
PIECES = ('helmet', 'chestplate', 'leggings', 'boots')

REGALIA = {
    'fire_lord_headpiece': (5, (235, 195, 60, 255)),     # 5-pronged, per canon
    'crown_prince_headpiece': (2, (235, 195, 60, 255)),  # 2-pronged, per canon
}


def armor_layer_sheet(base, trim):
    """A 64x32 humanoid armor overlay sheet. Flat base color with a trim stripe across the
    whole canvas -- see this task's plan note on the deferred per-body-part UV pass."""
    img = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    px = img.load()
    for x in range(64):
        for y in range(32):
            px[x, y] = base
    for y in (8, 9, 22, 23):
        for x in range(64):
            px[x, y] = trim
    return img


def item_icon(base, trim, accent, piece):
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    if piece == 'helmet':
        d.rectangle([3, 2, 12, 9], fill=base, outline=trim)
        d.rectangle([3, 9, 12, 10], fill=accent)
    elif piece == 'chestplate':
        d.rectangle([2, 1, 13, 12], fill=base, outline=trim)
        d.rectangle([2, 6, 13, 7], fill=accent)
    elif piece == 'leggings':
        d.rectangle([3, 0, 12, 8], fill=base, outline=trim)
        d.rectangle([3, 8, 7, 15], fill=base)
        d.rectangle([8, 8, 12, 15], fill=base)
    else:  # boots
        d.rectangle([3, 8, 7, 15], fill=base, outline=trim)
        d.rectangle([8, 8, 12, 15], fill=base, outline=trim)
    return img


def write_model(name, texture_path):
    with open(os.path.join(MODELS, name + '.json'), 'w', encoding='utf-8') as fh:
        json.dump({'parent': 'minecraft:item/generated',
                   'textures': {'layer0': texture_path}}, fh, indent=2)


def main():
    os.makedirs(TEX_ITEM, exist_ok=True)
    os.makedirs(TEX_ARMOR, exist_ok=True)
    os.makedirs(MODELS, exist_ok=True)

    for set_name, (base, trim, accent) in SETS.items():
        armor_layer_sheet(base, trim).save(os.path.join(TEX_ARMOR, set_name + '_layer_1.png'))
        armor_layer_sheet(base, trim).save(os.path.join(TEX_ARMOR, set_name + '_layer_2.png'))
        for piece in PIECES:
            item_name = f'{set_name}_{piece}'
            item_icon(base, trim, accent, piece).save(os.path.join(TEX_ITEM, item_name + '.png'))
            write_model(item_name, f'avatarbending:item/{item_name}')

    for item_name, (prongs, gold) in REGALIA.items():
        img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
        d = ImageDraw.Draw(img)
        d.rectangle([3, 8, 12, 13], fill=(60, 30, 26, 255))  # band that sits at the brow
        spacing = 10 // max(prongs - 1, 1) if prongs > 1 else 0
        start_x = 4 if prongs > 1 else 7
        for i in range(prongs):
            x = start_x + i * spacing
            d.polygon([(x, 8), (x + 1, 2), (x + 2, 8)], fill=gold)
        img.save(os.path.join(TEX_ITEM, item_name + '.png'))
        armor_layer_sheet((60, 30, 26, 255), gold).save(
                os.path.join(TEX_ARMOR, item_name + '_layer_1.png'))
        write_model(item_name, f'avatarbending:item/{item_name}')

    print('wrote textures and models for', len(SETS) * len(PIECES) + len(REGALIA), 'armor pieces')


if __name__ == '__main__':
    main()
```

Run: `python build_scripts/generate_fire_armor_textures.py`

- [ ] **Step 4: Lang entries**

Add to `en_us.json` (pattern shown for one set; repeat for the other four plus the two
regalia headpieces):

```json
"item.avatarbending.fire_army_light_helmet": "Fire Army Helmet",
"item.avatarbending.fire_army_light_chestplate": "Fire Army Robe",
"item.avatarbending.fire_army_light_leggings": "Fire Army Leggings",
"item.avatarbending.fire_army_light_boots": "Fire Army Boots",
"item.avatarbending.fire_lord_headpiece": "Fire Lord's Crown",
"item.avatarbending.crown_prince_headpiece": "Crown Prince's Headpiece"
```

- [ ] **Step 5: Build and verify**

Run: `./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL.

In game: `/give @s avatarbending:imperial_firebender_helmet` and the other three pieces of
one set, equip them, and check third-person — this is armor, so the structure renderers do
not apply; the only real verification is looking at the equipped player model in
`./gradlew runClient`. Confirm defense values via the tooltip and that the four pieces of
each set share a visibly consistent color, not four unrelated textures.

- [ ] **Step 6: Commit**

```bash
git add -A
git commit -m "feat(item): add five Fire Nation armor sets and the two regalia headpieces"
```

---

### Task 10: Weapons — dao, dadao, spear, jii, kanabo, composite bow, throwing stiletto

Canon reference (Fire spec section 5). The dao (Zuko's dual broadswords) canonically channel
firebending down the blades, so they get a real mechanical hook; the rest are melee/ranged
weapons with no special mechanic beyond correct stats.

**Deviation, stated explicitly.** Canon's "reach" flavor for the spear and jii (long-hafted
weapons) has no equivalent in vanilla 1.20.1's attack-attribute set — a true reach attribute
was added in a later version. These are modeled as melee weapons with their own damage/speed
profile, not with actual extended range; a reach mechanic is a good candidate for a later
combat-pass plan.

**Files:**
- Create: `src/main/java/com/avatarbending/item/HeavyWeaponItem.java`
- Create: `src/main/java/com/avatarbending/item/FireDaoItem.java`
- Create: `src/main/java/com/avatarbending/item/FlamingArrowItem.java`
- Create: `src/main/java/com/avatarbending/item/StilettoItem.java`
- Create: `src/main/java/com/avatarbending/entity/StilettoEntity.java`
- Create: `src/main/java/com/avatarbending/registry/ModEntities.java`
- Modify: `src/main/java/com/avatarbending/registry/ModItems.java`
- Modify: `src/main/java/com/avatarbending/AvatarBending.java` (register `ModEntities.ENTITIES`)
- Modify: `build_scripts/generate_fire_item_textures.py`
- Modify: `src/main/resources/assets/avatarbending/lang/en_us.json`

**Interfaces:**
- Consumes: `BenderData`, `Element`
- Produces: `ModItems.{FIRE_DAO, DADAO, SPEAR, JII, KANABO, COMPOSITE_BOW, FLAMING_ARROW,
  STILETTO}`; `ModEntities.STILETTO` (`RegistryObject<EntityType<StilettoEntity>>`)

- [ ] **Step 1: Implement `HeavyWeaponItem`**

The dadao, spear, jii and kanabo share this: heavy or unusually-shaped melee weapons that
don't map cleanly onto vanilla's Sword/Axe damage formulas, so their attack attributes are
set directly rather than inherited.

```java
package com.avatarbending.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TieredItem;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public class HeavyWeaponItem extends TieredItem {
    private static final UUID DAMAGE_UUID = UUID.fromString("d8f3c2a0-1b2e-4a3d-9f6e-6a1e2b3c4d5f");
    private static final UUID SPEED_UUID = UUID.fromString("e9a4d3b1-2c3f-5b4e-a07f-7b2f3c4d5e60");

    private final Multimap<Attribute, AttributeModifier> attributes;

    public HeavyWeaponItem(Tier tier, float attackDamage, float attackSpeed, Properties properties) {
        super(tier, properties);
        this.attributes = ImmutableMultimap.<Attribute, AttributeModifier>builder()
                .put(Attributes.ATTACK_DAMAGE, new AttributeModifier(DAMAGE_UUID, "Weapon modifier",
                        attackDamage + tier.getAttackDamageBonus(), AttributeModifier.Operation.ADDITION))
                .put(Attributes.ATTACK_SPEED, new AttributeModifier(SPEED_UUID, "Weapon modifier",
                        attackSpeed, AttributeModifier.Operation.ADDITION))
                .build();
    }

    @Override
    public @NotNull Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND ? attributes : super.getDefaultAttributeModifiers(slot);
    }
}
```

- [ ] **Step 2: Implement `FireDaoItem`**

Canon: firebending is "channeled down the blades," so a Fire-element hit adds bonus damage
and a brief ignite — the one weapon in this task with a real mechanical hook.

```java
package com.avatarbending.item;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;

public class FireDaoItem extends SwordItem {
    private static final float BEND_BONUS_DAMAGE = 2.0f;

    public FireDaoItem(Tier tier, int attackDamageModifier, float attackSpeedModifier, Properties properties) {
        super(tier, attackDamageModifier, attackSpeedModifier, properties);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof ServerPlayer player) {
            BenderData.of(player).ifPresent(data -> {
                if (data.state().getElement() == Element.FIRE) {
                    target.hurt(target.level().damageSources().playerAttack(player), BEND_BONUS_DAMAGE);
                    target.setSecondsOnFire(2);
                }
            });
        }
        return super.hurtEnemy(stack, target, attacker);
    }
}
```

- [ ] **Step 3: Implement `FlamingArrowItem`**

```java
package com.avatarbending.item;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Yuyan Archer ammunition: any bow firing this arrow ignites on impact. */
public class FlamingArrowItem extends ArrowItem {
    private static final int BURN_SECONDS = 5;

    public FlamingArrowItem(Properties properties) {
        super(properties);
    }

    @Override
    public AbstractArrow createArrow(Level level, ItemStack stack, LivingEntity shooter) {
        Arrow arrow = new Arrow(level, shooter);
        arrow.setSecondsOnFire(BURN_SECONDS);
        return arrow;
    }
}
```

- [ ] **Step 4: Implement `StilettoEntity` and `StilettoItem`**

```java
package com.avatarbending.entity;

import com.avatarbending.registry.ModEntities;
import com.avatarbending.registry.ModItems;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public class StilettoEntity extends ThrowableItemProjectile {
    private static final float DAMAGE = 5.0f;

    public StilettoEntity(EntityType<? extends StilettoEntity> type, Level level) {
        super(type, level);
    }

    public StilettoEntity(Level level, LivingEntity owner) {
        super(ModEntities.STILETTO.get(), owner, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.STILETTO.get();
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (result instanceof EntityHitResult entityHit) {
            entityHit.getEntity().hurt(damageSources().thrown(this, getOwner()), DAMAGE);
        }
        if (!level().isClientSide) {
            discard();
        }
    }
}
```

```java
package com.avatarbending.item;

import com.avatarbending.entity.StilettoEntity;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class StilettoItem extends Item {
    public StilettoItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 0.7f, 1.2f);
        if (!level.isClientSide) {
            StilettoEntity entity = new StilettoEntity(level, player);
            entity.setItem(stack);
            entity.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, 2.0f, 1.0f);
            level.addFreshEntity(entity);
        }
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
```

- [ ] **Step 5: Implement `ModEntities`**

```java
package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.StilettoEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, AvatarBending.MODID);

    public static final RegistryObject<EntityType<StilettoEntity>> STILETTO = ENTITIES.register(
            "stiletto", () -> EntityType.Builder.<StilettoEntity>of(StilettoEntity::new, MobCategory.MISC)
                    .sized(0.35f, 0.35f)
                    .clientTrackingRange(4)
                    .updateInterval(10)
                    .build("avatarbending:stiletto"));

    private ModEntities() {}
}
```

Register it in the `AvatarBending` constructor alongside `ModBlocks.BLOCKS.register(modBus);`:

```java
com.avatarbending.registry.ModEntities.ENTITIES.register(modBus);
```

- [ ] **Step 6: Register the remaining plain weapons and all eight items**

Add to `ModItems.java`. The dadao, spear, jii and kanabo use `HeavyWeaponItem`; the composite
bow is a plain `BowItem` subclass so it has its own registry name and texture:

```java
public static final RegistryObject<Item> FIRE_DAO = ITEMS.register("fire_dao",
        () -> new com.avatarbending.item.FireDaoItem(Tiers.IRON, 2, -2.0f, new Item.Properties()));

public static final RegistryObject<Item> DADAO = ITEMS.register("dadao",
        () -> new com.avatarbending.item.HeavyWeaponItem(Tiers.IRON, 8.0f, -3.2f, new Item.Properties()));

public static final RegistryObject<Item> SPEAR = ITEMS.register("spear",
        () -> new com.avatarbending.item.HeavyWeaponItem(Tiers.IRON, 5.0f, -2.6f, new Item.Properties()));

public static final RegistryObject<Item> JII = ITEMS.register("jii",
        () -> new com.avatarbending.item.HeavyWeaponItem(Tiers.IRON, 6.0f, -2.8f, new Item.Properties()));

public static final RegistryObject<Item> KANABO = ITEMS.register("kanabo",
        () -> new com.avatarbending.item.HeavyWeaponItem(Tiers.IRON, 9.0f, -3.4f, new Item.Properties()));

public static final RegistryObject<Item> COMPOSITE_BOW = ITEMS.register("composite_bow",
        () -> new net.minecraft.world.item.BowItem(new Item.Properties().durability(400)));

public static final RegistryObject<Item> FLAMING_ARROW = ITEMS.register("flaming_arrow",
        () -> new com.avatarbending.item.FlamingArrowItem(new Item.Properties()));

public static final RegistryObject<Item> STILETTO = ITEMS.register("stiletto",
        () -> new com.avatarbending.item.StilettoItem(new Item.Properties().stacksTo(16)));
```

`Tiers` is `net.minecraft.world.item.Tiers` (the vanilla enum: `WOOD, STONE, IRON, DIAMOND,
NETHERITE`) — add that import alongside the others already in the file.

- [ ] **Step 7: Textures**

Append to `build_scripts/generate_fire_item_textures.py`:

```python
WEAPON_METAL = (196, 196, 204, 255)
WEAPON_METAL_DARK = (120, 120, 128, 255)
HAFT = (110, 74, 42, 255)
TUFT = (168, 32, 28, 255)


def blade(name, length_frac=0.75):
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    top = int(16 * (1 - length_frac))
    d.polygon([(7, top), (9, top), (10, 12), (6, 12)], fill=WEAPON_METAL, outline=WEAPON_METAL_DARK)
    d.rectangle([7, 12, 9, 15], fill=HAFT)
    img.save(os.path.join(OUT, name + '.png'))


def hafted_weapon(name, head_color):
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.line([(3, 15), (13, 1)], fill=HAFT, width=2)
    d.polygon([(11, 3), (14, 0), (15, 3), (12, 5)], fill=head_color, outline=WEAPON_METAL_DARK)
    if name == 'spear':
        d.rectangle([9, 5, 10, 7], fill=TUFT)  # the red tuft below the head
    img.save(os.path.join(OUT, name + '.png'))


def composite_bow():
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.arc([2, 0, 14, 15], start=260, end=100, fill=HAFT, width=2)
    d.line([(4, 2), (4, 13)], fill=(230, 230, 230, 255), width=1)
    img.save(os.path.join(OUT, 'composite_bow.png'))


def flaming_arrow():
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.line([(2, 14), (13, 3)], fill=HAFT, width=1)
    d.polygon([(12, 4), (15, 1), (13, 6)], fill=EMBER)
    d.polygon([(2, 14), (5, 12), (3, 15)], fill=(230, 230, 230, 255))
    img.save(os.path.join(OUT, 'flaming_arrow.png'))


def stiletto():
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.polygon([(8, 2), (10, 8), (8, 9), (6, 8)], fill=WEAPON_METAL, outline=WEAPON_METAL_DARK)
    d.rectangle([7, 9, 9, 13], fill=BLACK)
    img.save(os.path.join(OUT, 'stiletto.png'))
```

Add these calls to `main()`:

```python
blade('fire_dao', 0.7)
blade('dadao', 0.85)
hafted_weapon('spear', WEAPON_METAL)
hafted_weapon('jii', WEAPON_METAL)
composite_bow()
flaming_arrow()
stiletto()
# kanabo reuses the block-textures style: a studded club, not a blade
img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
d = ImageDraw.Draw(img)
d.rectangle([7, 1, 9, 10], fill=HAFT)
d.ellipse([5, 8, 11, 14], fill=WEAPON_METAL_DARK)
for sx, sy in ((5, 9), (10, 9), (6, 13), (10, 13)):
    d.point((sx, sy), fill=WEAPON_METAL)
img.save(os.path.join(OUT, 'kanabo.png'))
```

Run: `python build_scripts/generate_fire_item_textures.py`

- [ ] **Step 8: Item models**

Standard flat-icon models for all eight, e.g. `assets/avatarbending/models/item/fire_dao.json`:

```json
{ "parent": "minecraft:item/generated", "textures": { "layer0": "avatarbending:item/fire_dao" } }
```

Repeat for `dadao`, `spear`, `jii`, `kanabo`, `composite_bow` (parent
`minecraft:item/bow` is closer to correct for a genuine pulling animation, but
`minecraft:item/generated` is used here for consistency with every other flat icon in this
plan — a pulling-animation variant is cosmetic polish, not a correctness requirement),
`flaming_arrow`, `stiletto`.

- [ ] **Step 9: Lang entries**

```json
"item.avatarbending.fire_dao": "Dao",
"item.avatarbending.dadao": "Dadao",
"item.avatarbending.spear": "Spear",
"item.avatarbending.jii": "Jii",
"item.avatarbending.kanabo": "Kanabo",
"item.avatarbending.composite_bow": "Composite Bow",
"item.avatarbending.flaming_arrow": "Flaming Arrow",
"item.avatarbending.stiletto": "Throwing Stiletto",
"entity.avatarbending.stiletto": "Stiletto"
```

- [ ] **Step 10: Build and verify**

Run: `./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL.

In game: `/give @s avatarbending:fire_dao`, awaken as a firebender, and hit a mob — it must
take extra damage and catch fire beyond a normal iron sword's hit (compare against
`/give @s minecraft:iron_sword` on the same mob). `/give @s avatarbending:composite_bow` and
`avatarbending:flaming_arrow`, then fire — the arrow must ignite whatever it hits.
`/give @s avatarbending:stiletto` and throw it (right-click) — it must fly, stick a hit, and
deal damage.

- [ ] **Step 11: Commit**

```bash
git add -A
git commit -m "feat(item): add Fire Nation melee and ranged weapons"
```

---

### Task 11: Sound pass, part 1 — Tier 1 and Tier 2, free, for the whole roster

Per master spec section 10.1: **build every cue from Tier 1 or 2 first, play it in game,
and only escalate to Tier 3 when the free version demonstrably fails.** This task builds a
free cue for all 13 abilities and for the trial moments already implemented in this plan.
Task 12 escalates exactly the eight named cues afterward — this task is what makes that
escalation "replace a working free version," not "build from nothing."

**Already free, no work needed:** both structures place real `minecraft:campfire` /
`minecraft:soul_campfire` blocks (the central braziers in Caldera Town, the Eternal Flame),
which already emit vanilla's own crackle ambience per master spec 10.1's table. This is
called out explicitly so nobody re-implements it.

**Files:**
- Create: `src/main/java/com/avatarbending/registry/ModSounds.java`
- Create: `src/main/resources/assets/avatarbending/sounds.json`
- Modify: `src/main/java/com/avatarbending/block/AwakeningBrazierBlock.java`
- Modify: `src/main/java/com/avatarbending/worldgen/fire/DancingDragonTrial.java`
- Modify: `src/main/java/com/avatarbending/AvatarBending.java`

**Interfaces:**
- Produces: `ModSounds.{FIRE_STREAM, BLAZING_RING, FIRE_BLADE, FLAME_SHIELD, FLAME_CHARGE,
  JET_PROPULSION, FIRE_WHIP, FIRE_BREATHING, LIGHTNING_CHARGE, LIGHTNING_SNAP,
  DANCING_DRAGON_FORM, RAN_SHAW_ROAR, AWAKENING}` (`RegistryObject<SoundEvent>`)

- [ ] **Step 1: Implement `ModSounds`**

`fire_fists`, `fireball_barrage`, `flame_knives` and `leg_forms` stay pure Tier 1 — a
pitch/volume tweak on an existing `SoundEvents` constant, entirely in the ability code that
1D will write, with no registration needed at all. Everything below is Tier 2: a genuinely
new sound identity built by layering vanilla sounds, which is why each needs its own
registered `SoundEvent`.

```java
package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, AvatarBending.MODID);

    private static RegistryObject<SoundEvent> event(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(
                new ResourceLocation(AvatarBending.MODID, name)));
    }

    // Tier 2 -- layered vanilla composites, declared as data in sounds.json
    public static final RegistryObject<SoundEvent> FIRE_STREAM = event("ability.fire_stream");
    public static final RegistryObject<SoundEvent> BLAZING_RING = event("ability.blazing_ring");
    public static final RegistryObject<SoundEvent> FIRE_BLADE = event("ability.fire_blade");
    public static final RegistryObject<SoundEvent> FLAME_SHIELD = event("ability.flame_shield");
    public static final RegistryObject<SoundEvent> FLAME_CHARGE = event("ability.flame_charge");
    public static final RegistryObject<SoundEvent> JET_PROPULSION = event("ability.jet_propulsion");

    // Tier 2 for now -- these five are Task 12's named Tier 3 shortlist. Registering them
    // here first, as free composites, is what lets Task 12's escalation be a sounds.json
    // edit plus a generated file, not new Java.
    public static final RegistryObject<SoundEvent> FIRE_WHIP = event("ability.fire_whip");
    public static final RegistryObject<SoundEvent> FIRE_BREATHING = event("ability.fire_breathing");
    public static final RegistryObject<SoundEvent> LIGHTNING_CHARGE = event("ability.lightning_charge");
    public static final RegistryObject<SoundEvent> LIGHTNING_SNAP = event("ability.lightning_snap");
    public static final RegistryObject<SoundEvent> DANCING_DRAGON_FORM = event("dancing_dragon_form");
    public static final RegistryObject<SoundEvent> RAN_SHAW_ROAR = event("ran_shaw_roar");
    public static final RegistryObject<SoundEvent> AWAKENING = event("awakening");

    private ModSounds() {}
}
```

Register it in the `AvatarBending` constructor:

```java
com.avatarbending.registry.ModSounds.SOUNDS.register(modBus);
```

- [ ] **Step 2: Declare the Tier 2 composites in `sounds.json`**

Create `src/main/resources/assets/avatarbending/sounds.json`. Every `"type": "event"` entry
here layers two or three vanilla sound names with pitch offsets — this is data, costs
nothing, and is exactly master spec 10.1's Tier 2 mechanism.

```json
{
  "ability.fire_stream": {
    "subtitle": "subtitle.avatarbending.fire_stream",
    "sounds": [
      { "name": "minecraft:block/fire/ambient", "volume": 0.9, "pitch": 0.8, "stream": false },
      { "name": "minecraft:entity/ghast/shoot", "volume": 0.5, "pitch": 0.6 }
    ]
  },
  "ability.blazing_ring": {
    "subtitle": "subtitle.avatarbending.blazing_ring",
    "sounds": [
      { "name": "minecraft:entity/blaze/shoot", "volume": 1.0, "pitch": 0.7 },
      { "name": "minecraft:block/fire/ambient", "volume": 0.6, "pitch": 1.0 }
    ]
  },
  "ability.fire_blade": {
    "subtitle": "subtitle.avatarbending.fire_blade",
    "sounds": [
      { "name": "minecraft:item/trident/hit", "volume": 0.8, "pitch": 1.3 },
      { "name": "minecraft:block/fire/ambient", "volume": 0.4, "pitch": 1.4 }
    ]
  },
  "ability.flame_shield": {
    "subtitle": "subtitle.avatarbending.flame_shield",
    "sounds": [
      { "name": "minecraft:block/fire/extinguish", "volume": 0.8, "pitch": 0.8 },
      { "name": "minecraft:block/fire/ambient", "volume": 0.7, "pitch": 0.9 }
    ]
  },
  "ability.flame_charge": {
    "subtitle": "subtitle.avatarbending.flame_charge",
    "sounds": [
      { "name": "minecraft:entity/ghast/shoot", "volume": 0.7, "pitch": 0.5 },
      { "name": "minecraft:item/firecharge/use", "volume": 1.0, "pitch": 1.0 }
    ]
  },
  "ability.jet_propulsion": {
    "subtitle": "subtitle.avatarbending.jet_propulsion",
    "sounds": [
      { "name": "minecraft:item/elytra/flying", "volume": 0.6, "pitch": 1.1 },
      { "name": "minecraft:entity/blaze/shoot", "volume": 0.5, "pitch": 1.2 }
    ]
  },
  "ability.fire_whip": {
    "subtitle": "subtitle.avatarbending.fire_whip",
    "sounds": [
      { "name": "minecraft:entity/blaze/shoot", "volume": 0.8, "pitch": 1.4 },
      { "name": "minecraft:item/flintandsteel/use", "volume": 0.6, "pitch": 0.9 }
    ]
  },
  "ability.fire_breathing": {
    "subtitle": "subtitle.avatarbending.fire_breathing",
    "sounds": [
      { "name": "minecraft:block/fire/ambient", "volume": 1.0, "pitch": 0.6 },
      { "name": "minecraft:entity/ghast/shoot", "volume": 0.7, "pitch": 0.4 }
    ]
  },
  "ability.lightning_charge": {
    "subtitle": "subtitle.avatarbending.lightning_charge",
    "sounds": [
      { "name": "minecraft:block/beacon/activate", "volume": 0.8, "pitch": 0.5 }
    ]
  },
  "ability.lightning_snap": {
    "subtitle": "subtitle.avatarbending.lightning_snap",
    "sounds": [
      { "name": "minecraft:entity/lightning_bolt/thunder", "volume": 0.6, "pitch": 1.6 },
      { "name": "minecraft:block/anvil/land", "volume": 0.5, "pitch": 1.5 }
    ]
  },
  "dancing_dragon_form": {
    "subtitle": "subtitle.avatarbending.dancing_dragon_form",
    "sounds": [
      { "name": "minecraft:block/beacon/activate", "volume": 1.0, "pitch": 0.8 },
      { "name": "minecraft:block/conduit/activate", "volume": 0.6, "pitch": 0.7 }
    ]
  },
  "ran_shaw_roar": {
    "subtitle": "subtitle.avatarbending.ran_shaw_roar",
    "sounds": [
      { "name": "minecraft:entity/ender_dragon/growl", "volume": 1.0, "pitch": 0.8 },
      { "name": "minecraft:entity/ravager/roar", "volume": 0.7, "pitch": 0.9 }
    ]
  },
  "awakening": {
    "subtitle": "subtitle.avatarbending.awakening",
    "sounds": [
      { "name": "minecraft:entity/player/levelup", "volume": 1.0, "pitch": 0.9 },
      { "name": "minecraft:block/beacon/activate", "volume": 0.5, "pitch": 1.1 }
    ]
  }
}
```

- [ ] **Step 3: Wire the two moments that already exist in code**

Replace `AwakeningBrazierBlock`'s sound line:

```java
level.playSound(null, pos, com.avatarbending.registry.ModSounds.AWAKENING.get(),
        SoundSource.BLOCKS, 1.0f, 1.0f);
```

Replace `DancingDragonTrial.complete`'s sound line:

```java
level.playSound(null, pedestal, com.avatarbending.registry.ModSounds.DANCING_DRAGON_FORM.get(),
        SoundSource.BLOCKS, 1.0f, 1.0f);
```

These are the two moments in the whole mod, so far, that have a concrete place to play a
sound — everything else in `ModSounds` is registered and data-declared now so 1D's ability
code has a name to call, but has no caller yet. That is expected, not unfinished: 1D owns
wiring ability execution to these events, exactly as 1D owns the ability logic itself.

- [ ] **Step 4: Lang subtitles**

Add to `en_us.json` (subtitles are what deaf/hard-of-hearing players see, and Minecraft
requires an entry per sound or the subtitle silently shows the raw key):

```json
"subtitle.avatarbending.fire_stream": "Fire streams",
"subtitle.avatarbending.blazing_ring": "Flame sweeps",
"subtitle.avatarbending.fire_blade": "Blade ignites",
"subtitle.avatarbending.flame_shield": "Flame deflects",
"subtitle.avatarbending.flame_charge": "Flame launches",
"subtitle.avatarbending.jet_propulsion": "Jet flame bursts",
"subtitle.avatarbending.fire_whip": "Whip cracks",
"subtitle.avatarbending.fire_breathing": "Dragon breath roars",
"subtitle.avatarbending.lightning_charge": "Lightning gathers",
"subtitle.avatarbending.lightning_snap": "Lightning strikes",
"subtitle.avatarbending.dancing_dragon_form": "The Dancing Dragon is performed",
"subtitle.avatarbending.ran_shaw_roar": "A dragon roars",
"subtitle.avatarbending.awakening": "A flame awakens"
```

- [ ] **Step 5: Build and verify**

Run: `./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL.

In game: trigger the awakening brazier (Task 5) and the Dancing Dragon trial (Task 4) again
and confirm each now plays its new layered composite rather than the single vanilla sound it
used before — a clearly different, richer sound at both moments is this task's actual
acceptance test, not just a successful compile.

- [ ] **Step 6: Commit**

```bash
git add -A
git commit -m "feat(sound): register Tier 1/2 free sound composites for the fire ability roster"
```

---

### Task 12: Sound pass, part 2 — the eight Tier 3 hero cues, and final verification

Per the Fire spec section 7, the named Tier-3 shortlist for the whole element (8 clips, at
the low end of master spec 10.1's ~8-10 budget per element):

1. `release` — the signature fire release whoomph, the sound the element is remembered for
2. `lightning_charge` — rising electric whine
3. `lightning_snap` — dry crack, distinct from vanilla thunder
4. `fire_breathing` — the inhale and the roar
5. `fire_whip` — the crack
6. `dancing_dragon_form` — the form cue
7. `ran_shaw_roar` — the dragon roars
8. `awakening` — the awakening / master-trial moment

Every one of these already has a working Tier 2 composite from Task 11. This task replaces
those seven, and adds the eighth (`release`, which had no Task 11 composite because it isn't
tied to one specific ability), with ElevenLabs-generated audio — and only because the master
spec's rule requires the free version to exist and be judged first, which Task 11 already
did.

**Files:**
- Create: `build_scripts/generate_fire_sounds.py`
- Modify: `src/main/java/com/avatarbending/registry/ModSounds.java` (add `FIRE_RELEASE`)
- Modify: `src/main/resources/assets/avatarbending/sounds.json`
- Modify: `src/main/resources/assets/avatarbending/lang/en_us.json`

**Interfaces:**
- Produces: `ModSounds.FIRE_RELEASE` (`RegistryObject<SoundEvent>`); 8 `.ogg` files under
  `assets/avatarbending/sounds/fire/`

- [ ] **Step 1: Write the generation script**

This follows the shape of the Hogwarts Magic mod's
`build_scripts/generate_dementor_sounds.py` exactly: read the key, generate MP3s from
ElevenLabs, convert to mono OGG Vorbis with ffmpeg. Prompts are written as direction to a
sound designer, per master spec 10.1, drawing on the Fire spec's own stated palette: "the
low draw of gathering flame, the hard whoomph of ignition, the crack of a lash, the hiss of
contact, a guttering loop."

Create `build_scripts/generate_fire_sounds.py`:

```python
"""Generate the eight Tier-3 hero sound cues for the Fire element through the ElevenLabs
SFX API. This is the entire Tier-3 budget for Fire per master spec 10.1 -- do not add a
ninth without updating that spec's cap first.

Reads the API key from C:\\Users\\alonl\\eleven_key.txt (never committed), writes MP3s to a
scratch directory, then converts each to mono OGG Vorbis with ffmpeg and drops it into the
resource pack. Sound events are already registered in ModSounds (Task 11 for seven of them,
this task for `release`) and mapped in assets/avatarbending/sounds.json.

    python build_scripts/generate_fire_sounds.py            # all eight
    python build_scripts/generate_fire_sounds.py release    # just one, for a re-take
"""

import os
import subprocess
import sys
import urllib.request

KEY_FILE = r"C:\Users\alonl\eleven_key.txt"
API = "https://api.elevenlabs.io/v1/sound-generation"

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT_DIR = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending",
                       "sounds", "fire")
TMP_DIR = os.path.join(os.environ.get("TEMP", "."), "fire_sfx")

# name -> (prompt, seconds, prompt_influence)
SOUNDS = {
    "release": (
        "A short, hard whoomph of fire igniting and launching outward -- a sudden burst of "
        "combustion with a punchy low-end thump under a bright crackling flare. Aggressive "
        "and controlled, not a wild explosion. No music, no voice.",
        1.5,
        0.6,
    ),
    "lightning_charge": (
        "A rising electric whine building steadily in pitch and intensity, like current "
        "gathering and coiling tighter and tighter, with a faint crackling static texture "
        "underneath. No thunderclap yet, no music, no voice.",
        3.0,
        0.55,
    ),
    "lightning_snap": (
        "A single dry electric crack, sharp and immediate, distinct from a rolling thunder "
        "boom -- closer to a bullwhip snap crossed with a static discharge. Very short, no "
        "reverb tail, no music, no voice.",
        1.0,
        0.6,
    ),
    "fire_breathing": (
        "A deep, controlled inhale of air followed by an explosive sustained roar of fire "
        "pouring outward, like a furnace door thrown open. Powerful and guttural, human "
        "breath control audible underneath the flame. No music, no voice, no words.",
        4.0,
        0.55,
    ),
    "fire_whip": (
        "A whip-crack made of fire: a fast rising hiss as it lashes through the air ending "
        "in a sharp cracking pop, with a faint ember sizzle trailing off. No music, no voice.",
        1.5,
        0.6,
    ),
    "dancing_dragon_form": (
        "A slow, ceremonial rising tone like ancient stone machinery waking up combined with "
        "a warm building resonance, ending in a single deep resolving chime. Reverent and "
        "monumental, not urgent. No music, no voice, no words.",
        4.0,
        0.5,
    ),
    "ran_shaw_roar": (
        "Two overlapping massive dragon roars, one pitched slightly higher and brighter, one "
        "lower and heavier, both deep and resonant with a rumbling chest tone underneath. "
        "Ancient and powerful, not aggressive-monstrous. No music, no voice, no words.",
        4.0,
        0.6,
    ),
    "awakening": (
        "A single warm swelling tone like a flame catching for the first time, rising into a "
        "bright, resolved chord-like glow, with a very faint crackle at the peak. Hopeful, "
        "ceremonial, not triumphant-loud. No music, no voice, no words.",
        3.0,
        0.5,
    ),
}


def read_key():
    with open(KEY_FILE, encoding="utf-8") as fh:
        return fh.read().strip()


def generate(key, name, prompt, seconds, influence):
    import json as _json

    payload = {
        "text": prompt,
        "duration_seconds": seconds,
        "prompt_influence": influence,
    }
    req = urllib.request.Request(
        API,
        data=_json.dumps(payload).encode("utf-8"),
        headers={"xi-api-key": key, "Content-Type": "application/json"},
        method="POST",
    )
    with urllib.request.urlopen(req, timeout=180) as resp:
        data = resp.read()
    mp3 = os.path.join(TMP_DIR, name + ".mp3")
    with open(mp3, "wb") as fh:
        fh.write(data)
    return mp3


def to_ogg(mp3, name):
    ogg = os.path.join(OUT_DIR, name + ".ogg")
    subprocess.run(
        ["ffmpeg", "-y", "-i", mp3, "-ac", "1", "-c:a", "libvorbis", "-q:a", "5", ogg],
        check=True,
        capture_output=True,
    )
    return ogg


def main():
    key = read_key()
    os.makedirs(TMP_DIR, exist_ok=True)
    os.makedirs(OUT_DIR, exist_ok=True)

    only = sys.argv[1:]
    for name, (prompt, seconds, influence) in SOUNDS.items():
        if only and name not in only:
            continue
        print("generating", name, "...")
        mp3 = generate(key, name, prompt, seconds, influence)
        ogg = to_ogg(mp3, name)
        print("  wrote %s (%d bytes)" % (ogg, os.path.getsize(ogg)))


if __name__ == "__main__":
    main()
```

- [ ] **Step 2: Run it**

```bash
python build_scripts/generate_fire_sounds.py
```

Expected: 8 lines of `wrote .../<name>.ogg (N bytes)`. Listen to each file. If any of the
eight sounds wrong (too musical, too long, too close to an existing vanilla sound), edit
that entry's prompt and re-run with just that name — e.g.
`python build_scripts/generate_fire_sounds.py lightning_snap` — rather than regenerating all
eight and spending credit on the seven that were already right.

- [ ] **Step 3: Register `FIRE_RELEASE` and point the eight ids at the generated files**

Add to `ModSounds.java`:

```java
public static final RegistryObject<SoundEvent> FIRE_RELEASE = event("release");
```

Update `sounds.json`: for each of the seven ids that already existed
(`ability.fire_whip`, `ability.fire_breathing`, `ability.lightning_charge`,
`ability.lightning_snap`, `dancing_dragon_form`, `ran_shaw_roar`, `awakening`), replace the
`"sounds"` array (the layered vanilla list from Task 11) with the single generated file, and
add the new `release` entry:

```json
{
  "release": {
    "subtitle": "subtitle.avatarbending.release",
    "sounds": [ { "name": "avatarbending:fire/release", "stream": false } ]
  },
  "ability.fire_whip": {
    "subtitle": "subtitle.avatarbending.fire_whip",
    "sounds": [ { "name": "avatarbending:fire/fire_whip", "stream": false } ]
  },
  "ability.fire_breathing": {
    "subtitle": "subtitle.avatarbending.fire_breathing",
    "sounds": [ { "name": "avatarbending:fire/fire_breathing", "stream": false } ]
  },
  "ability.lightning_charge": {
    "subtitle": "subtitle.avatarbending.lightning_charge",
    "sounds": [ { "name": "avatarbending:fire/lightning_charge", "stream": false } ]
  },
  "ability.lightning_snap": {
    "subtitle": "subtitle.avatarbending.lightning_snap",
    "sounds": [ { "name": "avatarbending:fire/lightning_snap", "stream": false } ]
  },
  "dancing_dragon_form": {
    "subtitle": "subtitle.avatarbending.dancing_dragon_form",
    "sounds": [ { "name": "avatarbending:fire/dancing_dragon_form", "stream": false } ]
  },
  "ran_shaw_roar": {
    "subtitle": "subtitle.avatarbending.ran_shaw_roar",
    "sounds": [ { "name": "avatarbending:fire/ran_shaw_roar", "stream": false } ]
  },
  "awakening": {
    "subtitle": "subtitle.avatarbending.awakening",
    "sounds": [ { "name": "avatarbending:fire/awakening", "stream": false } ]
  }
}
```

Every other entry from Task 11 (`ability.fire_stream`, `ability.blazing_ring`,
`ability.fire_blade`, `ability.flame_shield`, `ability.flame_charge`,
`ability.jet_propulsion`) is untouched — those five stay Tier 2 permanently, per the master
spec's budget, not as a temporary state.

Add to `en_us.json`: `"subtitle.avatarbending.release": "Fire ignites"`.

- [ ] **Step 4: Build and verify the sounds in game**

Run: `./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL.

In game: trigger the awakening brazier and the Dancing Dragon trial again — both must now
play the generated ElevenLabs audio, audibly different from Task 11's vanilla-layered
placeholder. This is the actual pass/fail check for this task, the same way Task 11's was.

- [ ] **Step 5: Final structure verification — flythrough of both settlements**

This is the plan's last look at the two structures as whole places, not individual details.

```bash
python build_scripts/render_flythrough.py \
  --nbt src/main/resources/data/avatarbending/structures/caldera_town.nbt --seconds 12
python build_scripts/render_flythrough.py \
  --nbt src/main/resources/data/avatarbending/structures/sun_warrior_ruins.nbt --seconds 16
```

Watch both MP4s. Confirm: Caldera Town reads as a wheel of streets around the square with
the academy identifiable as the largest building; the ruins read as an ancient stepped
pyramid distinct in material and mood from the town, with the sunstone chamber's pad ring
visible when the flythrough passes near ground level. If either does not read correctly from
a moving camera even though every static cutaway looked fine, that is the flythrough doing
its job — go back to the offending task, not around it.

- [ ] **Step 6: Run the full test and build suite one last time**

Run: `./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL, all tests from every task in this plan passing alongside 1A's
original 38.

- [ ] **Step 7: Commit**

```bash
git add -A
git commit -m "feat(sound): generate the eight Tier 3 hero cues for the Fire element"
```

---

## Self-Review

**1. Spec coverage.** Of the Fire spec: section 3 (Caldera Town, Sun Warrior Ruins) is
implemented in Tasks 5-7, with the Crescent Island Fire Temple and the Jang Hui stilt
village variant explicitly out of this plan's scope (not listed in the task's SCOPE and
not silently attempted). Section 4 (armor) is implemented in full in Task 9, with the
sculpted-silhouette pass named as follow-up work. Section 5 (items) is implemented across
Tasks 3, 9 and 10 — every named item exists except the poison knife and pearl-handled
dagger, the Fire Days Festival goods, and chili, none of which were in this plan's SCOPE
list and so are not silently included either. Section 6 (Agni Kai, top-knot) is **not**
implemented — it is absent from this plan's SCOPE and belongs with a later
PvP/culture-mechanics pass, not worldgen. Section 7 (sound) is implemented across Tasks 11
and 12, following the tiered budget exactly: Tier 1/2 free composites for all 13 abilities
plus the two moments this plan itself implements, Tier 3 for exactly the eight named cues,
no more. The master spec's section 2 (Dancing Dragon master gate) is implemented in Tasks 2
and 4, canon-exact on the sequencing rule; the Ran/Shaw follow-up rite is explicitly deferred
per the Fire spec's own stated uncertainty, not silently dropped.

**2. Placeholder scan.** Every placeholder in this plan is named and justified, following
1A's own precedent: the flat base-color armor textures (Task 9, sculpted UV pass deferred),
the plain-red insignia banner instead of a custom multi-layer pattern (Task 6, exact 1.20.1
banner NBT pattern codes were not certain enough to guess), the Sun-Blessed Peak's geometry
without Ran/Shaw NPCs (Task 7, matches the spec's own flagged uncertainty), and the one
representative booby trap instead of "heavily booby-trapped throughout" (Task 7). No
placeholder is unlabeled, and none is left as a bare "TODO."

**3. Type consistency.** `ScrollItem(Properties, String abilityId)` (1A Task 9) is used
identically in Task 8's thirteenth-abilities registration. `Abilities.REGISTRY.get(String)`
returning `Optional<Ability>` (1A Task 6) is the exact type `ScrollItem.use()` already
depends on — this plan never touches that contract, only adds ids to look up in it.
`BenderState.awaken`, `setTier`, `learn` and their `LearnResult` enum (1A Task 5) are used
with the same signatures in `AwakeningBrazierBlock` and `DancingDragonTrial`.
`ModItems.ITEMS` and `ModBlocks.BLOCKS` are both `DeferredRegister` fields registered once
each in the mod constructor, never re-registered per task. `DragonStepPlateBlock.STEP`
(`IntegerProperty`, 0-19) is written by Task 6/7's structure scripts as the string
`"step"` -> `str(i)` for `i in range(20)` and read back by `state.getValue(STEP)` as an
`int` in `DragonStepPlateBlock.entityInside` — the blockstate string representation and the
Java property's parsed range agree at both ends.

**4. Uncertain 1.20.1/Forge 47.4.23 APIs, flagged rather than guessed past.** Collected from
throughout this plan, so they can be checked once against decompiled sources before
implementation starts in earnest:

- Whether a `forge:add_structures`-style Biome Modifier exists at all (Task 6) — this plan
  found no such type and used the proven custom-biome-tag mechanism instead.
- `SavedData.Factory`'s exact constructor overload — whether the deserializer is
  `Function<CompoundTag, T>` or a `BiFunction` taking `RegistryAccess`/`HolderLookup.Provider`
  (Task 4).
- `ArmorMaterial`'s exact shape as an interface vs. enum, and `ArmorItem.Type`'s members and
  ordinal order (Task 9).
- The armor texture path convention `textures/models/armor/<name>_layer_1.png` — standard,
  but not verified against 47.4.23 specifically (Task 9).
- The exact interaction between `start_height.absolute` (negative) and
  `project_start_to_heightmap` for partially-buried jigsaw structures (Task 7) — the
  mechanism this plan relies on to put Sun Warrior Ruins' courtyard at grade with a buried
  chamber beneath it.

None of these are guessed silently past a compile error — each is called out at its own
task with what to check and what the fallback adjustment looks like.


---

## API verification (added by the controller, 2026-09-18)

Checked against the real 1.20.1 official mappings (`build/createMcpToSrg/output.tsrg`) and the
Forge 47.4.23 sources jar.

**CORRECTION 1 — `SavedData.Factory` DOES NOT EXIST in 1.20.1.** Verified: the only class under
`net/minecraft/world/level/saveddata/SavedData` is `SavedData` itself — it has no nested types.
`SavedData.Factory` was added in a later Minecraft version. Any task that uses it will not
compile.

Use `DimensionDataStorage.computeIfAbsent` instead, which IS present in 1.20.1:

```java
DimensionDataStorage storage = serverLevel.getDataStorage();
MyData data = storage.computeIfAbsent(
        MyData::load,        // Function<CompoundTag, MyData>
        MyData::new,         // Supplier<MyData>
        "avatarbending_mydata");
```

**CORRECTION 2 — the plan's decision to avoid a `forge:add_structures` biome modifier was
correct.** Confirmed: no `add_structures` / `AddStructures` biome modifier exists anywhere in
the Forge 47.4.23 sources. The custom-biome-tag mechanism the plan chose is the right approach.

**Confirmed correct — use as written:**
- `ArmorItem$Type` (with `HELMET` etc.) ✅
- `ArmorMaterial` ✅
- `BlockEvent.BreakEvent` and `BlockEvent.EntityPlaceEvent` ✅ (Forge sources)

**Still unverified and to be settled during implementation:** the armor texture path convention,
and the `start_height.absolute` + `project_start_to_heightmap` interaction for partially-buried
structures. Both are data-file conventions rather than API names, so they fail visibly and
cheaply at runtime rather than silently.
