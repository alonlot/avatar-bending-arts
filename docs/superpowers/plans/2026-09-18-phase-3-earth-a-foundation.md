# Phase 3A — Earth Foundation: bendable matter, chi conditions, passives, edit journal

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Every piece of earthbending that does not depend on Plan 1D's ability engine — what matter can be bent (four data tags + a pure classifier), earth's chi conditions and passives (ground contact, bare feet, crouch-and-palm, neutral jing, spring, metal enclosure, sand fuzz, lack of need for precision), the MC-side samplers and per-player tracker that feed them, and the SavedData edit journal (permanent crash-safety + admin undo, opt-in reverting tier) — shipped as tested seams that Plan 3B plugs into after 1D merges.

**Architecture:** Decisions are pure Java in `com.avatarbending.core.earth` (no `net.minecraft.*` / `net.minecraftforge.*`, JUnit TDD). Minecraft-aware services live in `com.avatarbending.world.earth` and only gather booleans from the world, call the pure decisions, and store results. Nothing here casts an ability, spends chi or edits terrain on its own: 3B's cast hook consumes `EarthChiSampler`, `EarthPlayerTracker.jing`, `EarthCastBus`, `EarthEditJournal`, `EarthConfig` and `EarthPulses`. The only shared-file touch is one appended line in `AvatarBending.java` (config registration).

**Tech Stack:** Minecraft 1.20.1, Forge 47.4.23, Java 17, ForgeGradle 6, JUnit 5, Forge GameTests (`runGameTestServer`).

**Spec:**
- `docs/superpowers/specs/2026-09-17-earth-kingdom-design.md` (authority: section 1 chi-condition table, section 2.1–2.4 world edits/journal/bendability, section 3 passives table)
- `docs/superpowers/specs/2026-09-17-avatar-bending-arts-design.md` (master: 5.1 chi table, 5.4 world interaction + `world_edits`, 7.2 "seismic sense needs bare feet and fails on wood, ice and metal")
- Binding: `.superpowers/sdd/phase-3/progress.md` rulings P-10, P-11, P-12, P-13, P-18, P-19; `.superpowers/sdd/phase-3/interfaces.md` "3A produces"

## Global Constraints

- Minecraft **1.20.1**, Forge **47.4.23**, Java **17**. mod_id `avatarbending`, package `com.avatarbending`. Never change versions.
- Worktree root: `C:\Users\alonl\avatar_wt\phase-3-earth` (branch `phase-3-earth`). Work only there; absolute paths.
- Every Gradle command: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew <args> --console=plain`, run from the worktree root. Never run `./gradlew` directly; waiting for the lock is normal.
- Classes under `core/` import no `net.minecraft.*` / `net.minecraftforge.*`. `ClientBoundaryTest` and this plan's `EarthPurityTest` must pass.
- No GUI. In-game verification = GameTests (template `empty`, detached `ServerPlayer`, pattern `gametest/FireFistsGameTests.java`).
- Every test guarding key behaviour must be shown to fail: break the code, see red, restore, report it.
- Block tag ids: `avatarbending:bendable`, `avatarbending:unbendable`, `avatarbending:metal`, `avatarbending:platinum` (files under `src/main/resources/data/avatarbending/tags/blocks/`).
- Bendability order (P-13): block entity ⇒ never; platinum (netherite) ⇒ never, anyone; unbendable ⇒ never; metal ⇒ metalbenders only; bendable ⇒ yes; else no.
- Config file `avatarbending-earth-server.toml` (P-11): `world_edits` = `PERMANENT|REVERTING|CONSTRUCTS_ONLY` (default PERMANENT), `borrowedDurationTicks`, `journalCapPerPlayer` (default **4096**, P-12), `springDays` (default **8**), `yearDays` (default **32**, P-10), `abilityBlockCaps`.
- Journal (P-12): pure model in `core/earth`, SavedData in `world/earth`, obtained via `DimensionDataStorage.computeIfAbsent(load, create, name)` (`SavedData.Factory` does not exist in 1.20.1). Restoring never drops items and never destroys a block entity.
- Metalbender = earthbender who has learned family `avatarbending:metalbending` (interfaces.md family id).
- Shared files: only the one line in `AvatarBending.java` (Task 4). Do not touch `BenderCapability.java`, `BendCommand.java`, `Abilities.java`, `Net.java`, `en_us.json`, `build.gradle`.
- Commits: specific paths only, never `build/`, `.gradle/`, `run/`, `.superpowers/`; trailer names the model that wrote the commit (CONTROLLER_RULES, 2026-10-02): `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>` for routine tasks, `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>` for a task escalated to opus; if identity is missing use `git -c user.email=david.bolotnikoff@gmail.com -c user.name=alonl commit ...`.
- Before each task: `git log --oneline 5727180..master`; if master moved, `git merge master`, re-run tests, ledger it (CONTROLLER_RULES "Master moves while you work").

---

## File Structure

All Java paths are under `C:\Users\alonl\avatar_wt\phase-3-earth\src\main\java\com\avatarbending\` unless they start with `src/`.

| File | Responsibility | Task |
|---|---|---|
| `src/main/resources/data/avatarbending/tags/blocks/bendable.json` | spec 2.3 bendable matter | 1 |
| `src/main/resources/data/avatarbending/tags/blocks/unbendable.json` | spec 2.3 unbendable list | 1 |
| `src/main/resources/data/avatarbending/tags/blocks/metal.json` | metal families (metalbenders only) | 1 |
| `src/main/resources/data/avatarbending/tags/blocks/platinum.json` | netherite = platinum | 1 |
| `core/earth/EarthMatter.java` | pure `Bendability` classification (P-13) | 1 |
| `world/earth/EarthBlockTags.java` | the four `TagKey`s + classification of a real block | 1 |
| `gametest/earth/EarthMatterGameTests.java` | real blocks classify correctly | 1 |
| `src/test/.../core/earth/EarthMatterTest.java`, `EarthTagDataTest.java`, `EarthPurityTest.java` | JUnit | 1 |
| `core/earth/GroundKind.java` | what the bender stands on + pure classifier | 2 |
| `core/earth/EarthGround.java` | record of one ground sample | 2 |
| `core/earth/EarthChiConditions.java` | regen/range multipliers, negation, precision, spring max-chi | 2 |
| `core/earth/SeismicFidelity.java` | seismic sense quality from ground | 2 |
| `core/earth/SpringCalendar.java` | spring window (P-10) | 2 |
| `src/test/.../core/earth/GroundKindTest.java`, `EarthChiConditionsTest.java`, `SeismicFidelityTest.java`, `SpringCalendarTest.java` | JUnit | 2 |
| `core/earth/JingMeter.java` | neutral jing meter + still/fleeing math | 3 |
| `src/test/.../core/earth/JingMeterTest.java` | JUnit | 3 |
| `core/earth/BlockCapTable.java` | pure parse of per-ability block caps | 4 |
| `world/earth/EarthConfig.java` | server ForgeConfigSpec (P-11) | 4 |
| `AvatarBending.java` (modify, +1 line) | registers `EarthConfig` | 4 |
| `gametest/earth/EarthConfigGameTests.java` | config registered and loaded | 4 |
| `src/test/.../core/earth/BlockCapTableTest.java` | JUnit | 4 |
| `world/earth/EarthGroundSampler.java` | reads the world into an `EarthGround` | 5 |
| `world/earth/EarthChiSampler.java` | `regenMultiplier(ServerPlayer)` etc. for 3B | 5 |
| `gametest/earth/EarthTestPlayers.java` | shared GameTest setup (detached earthbender, floors, cages) | 5 |
| `gametest/earth/EarthGroundGameTests.java` | contact, palm, sand, wood, airborne, metal cages | 5 |
| `world/earth/EarthPlayerTracker.java` | per-tick transient state: ground cache + jing | 6 |
| `world/earth/EarthCastBus.java` | successful-cast listeners (jing interrupt) | 6 |
| `world/earth/EarthPersistentFlags.java` | persisted earth flags (Blind Bandit) | 6 |
| `gametest/earth/EarthTrackerGameTests.java` | jing fill, fleeing, interrupts, flags | 6 |
| `core/earth/EditJournalModel.java` | pure journal: ops, caps, eviction, selection | 7 |
| `src/test/.../core/earth/EditJournalModelTest.java` | JUnit | 7 |
| `world/earth/EarthEditJournal.java` | SavedData journal + exact restore | 8 |
| `world/earth/EarthJournalEvents.java` | expiry / chunk unload / level unload / stop / boot recovery | 8 |
| `gametest/earth/EarthJournalGameTests.java` | undo exactness, no drops, stale skip, expiry, rollback, chunk unload | 8 |
| `world/earth/EarthPulseKind.java`, `EarthPulseReceiver.java`, `EarthPulses.java` | bending-pulse seam for gates/lift pads (P-19) | 9 |
| `command/EarthCommand.java` | `/bending earth undo <player> [count]` (OP 2) | 9 |
| `gametest/earth/EarthCommandAndPulseGameTests.java` | command node merge + pulse dispatch | 9 |

---

### Task 1: Bendable matter — four tags, `EarthMatter`, `EarthBlockTags`

Spec 2.3: "Two data tags, both overridable by packs" — `bendable` (stone families, deepslate, tuff, calcite, dirt, coarse dirt, rooted dirt, mud, packed mud, gravel, sand, red sand, clay, terracotta of all colours, ore blocks, amethyst, coal, crystal/salt/chalk analogues) and `unbendable` (bedrock, obsidian, reinforced deepslate, end portal frame, spawners, anything with a block entity, command blocks, metal for non-metalbenders; netherite = platinum, unbendable by everyone). P-13 splits metal and platinum into their own tags so the rule is data-overridable.

Tag rulings (all ids verified against the 1.20.1 `assets/minecraft/blockstates` list — see API verification):
- Ruling: ore blocks (all `#minecraft:*_ores`, incl. deepslate ores, `nether_quartz_ore`) are BENDABLE — spec lists "the ore blocks"; they bend without dropping (spec passive "Variety of bendable matter") — cost if wrong: tag edit.
- Ruling: raw ore storage blocks (`raw_iron_block`, `raw_gold_block`, `raw_copper_block`) are METAL — they are the metal itself in crude form, while an ore block is rock with a vein — cost if wrong: tag edit.
- Ruling: `budding_amethyst`, `crying_obsidian`, `respawn_anchor`, `lodestone` (netherite-crafted), `ancient_debris` (platinum ore) are UNBENDABLE — budding amethyst is otherwise unobtainable and "earthbending is not a mining tool"; the rest are obsidian/netherite family — cost if wrong: tag edit.
- Ruling: `#minecraft:dirt` is used whole (adds grass block, podzol, mycelium, moss block, muddy mangrove roots) plus `dirt_path` and `farmland` — all soil — cost if wrong: farm griefing, tag edit.
- Ruling: Nether/End rock (netherrack, blackstone, basalt, end stone, soul sand/soil, quartz blocks, magma) is NOT bendable in 3A — the spec lists overworld earth; packs may add them — cost if wrong: tag edit.
- Ruling: gem/mineral storage blocks (`coal_block`, `diamond_block`, `emerald_block`, `lapis_block`, `redstone_block`) and amethyst block/clusters/buds are BENDABLE — spec "coal, gems, crystals" — cost if wrong: tag edit.
- Ruling: `suspicious_sand` and `suspicious_gravel` are tagged BENDABLE on purpose — they are sand and gravel — but carry block entities, so the code rule makes them NEVER; this is also the only vanilla case that proves "block entity beats every tag" against real data — cost if wrong: none (they classify NEVER either way).
- Ruling: rails, lanterns, anvils (`#minecraft:anvil`), cauldrons (`#minecraft:cauldrons`) are METAL. Hoppers, bells, blast furnaces have block entities and are never bendable regardless of tags, so they are not listed.

**Files:**
- Create: `src/main/resources/data/avatarbending/tags/blocks/bendable.json`, `unbendable.json`, `metal.json`, `platinum.json`
- Create: `src/main/java/com/avatarbending/core/earth/EarthMatter.java`
- Create: `src/main/java/com/avatarbending/world/earth/EarthBlockTags.java`
- Create: `src/main/java/com/avatarbending/gametest/earth/EarthMatterGameTests.java`
- Test: `src/test/java/com/avatarbending/core/earth/EarthMatterTest.java`, `EarthTagDataTest.java`, `EarthPurityTest.java`

**Interfaces:**
- Consumes: nothing new.
- Produces:
  - `core.earth.EarthMatter` — `enum Bendability { BENDABLE, METAL, NEVER }`; `static Bendability classify(boolean hasBlockEntity, boolean platinum, boolean unbendable, boolean metal, boolean bendable)`; `static boolean canBend(Bendability b, boolean metalbender)`; `static final String METALBENDING_FAMILY = "avatarbending:metalbending"` (addition).
  - `world.earth.EarthBlockTags` — `TagKey<Block> BENDABLE, UNBENDABLE, METAL, PLATINUM`; `static EarthMatter.Bendability of(BlockGetter level, BlockPos pos, BlockState state)`; `static boolean canBend(BlockGetter level, BlockPos pos, BlockState state, boolean metalbender)`.

- [ ] **Step 1: Write the failing pure tests**

`src/test/java/com/avatarbending/core/earth/EarthMatterTest.java`:

```java
package com.avatarbending.core.earth;

import com.avatarbending.core.earth.EarthMatter.Bendability;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EarthMatterTest {
    @Test
    void blockEntityBeatsEveryTag() {
        assertEquals(Bendability.NEVER, EarthMatter.classify(true, false, false, false, true));
        assertEquals(Bendability.NEVER, EarthMatter.classify(true, false, false, true, false));
    }

    @Test
    void platinumIsNeverEvenForMetalbenders() {
        Bendability b = EarthMatter.classify(false, true, false, true, true);
        assertEquals(Bendability.NEVER, b);
        assertFalse(EarthMatter.canBend(b, true));
    }

    @Test
    void unbendableOverridesBendableAndMetal() {
        assertEquals(Bendability.NEVER, EarthMatter.classify(false, false, true, false, true));
        assertEquals(Bendability.NEVER, EarthMatter.classify(false, false, true, true, false));
    }

    @Test
    void metalIsForMetalbendersOnly() {
        Bendability b = EarthMatter.classify(false, false, false, true, false);
        assertEquals(Bendability.METAL, b);
        assertFalse(EarthMatter.canBend(b, false));
        assertTrue(EarthMatter.canBend(b, true));
    }

    @Test
    void metalWinsOverBendableWhenAPackTagsBoth() {
        assertEquals(Bendability.METAL, EarthMatter.classify(false, false, false, true, true));
    }

    @Test
    void bendableIsForEveryEarthbender() {
        Bendability b = EarthMatter.classify(false, false, false, false, true);
        assertEquals(Bendability.BENDABLE, b);
        assertTrue(EarthMatter.canBend(b, false));
        assertTrue(EarthMatter.canBend(b, true));
    }

    @Test
    void untaggedIsNever() {
        assertEquals(Bendability.NEVER, EarthMatter.classify(false, false, false, false, false));
    }

    @Test
    void exhaustiveTruthTableMatchesTheRuleOrder() {
        for (int bits = 0; bits < 32; bits++) {
            boolean be = (bits & 1) != 0, plat = (bits & 2) != 0, unb = (bits & 4) != 0,
                    metal = (bits & 8) != 0, bend = (bits & 16) != 0;
            Bendability expected = (be || plat || unb) ? Bendability.NEVER
                    : metal ? Bendability.METAL
                    : bend ? Bendability.BENDABLE
                    : Bendability.NEVER;
            assertEquals(expected, EarthMatter.classify(be, plat, unb, metal, bend), "bits=" + bits);
        }
    }

    @Test
    void metalbendingFamilyIdMatchesTheFixedInterface() {
        assertEquals("avatarbending:metalbending", EarthMatter.METALBENDING_FAMILY);
    }
}
```

`src/test/java/com/avatarbending/core/earth/EarthTagDataTest.java`:

```java
package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/** Sanity checks on the four earth block tag files (spec 2.3, P-13). Existence of each vanilla
 *  id is proven in game by EarthMatterGameTests: a single bad id makes 1.20.1 drop the whole tag. */
class EarthTagDataTest {
    private static final Path TAGS = Paths.get("src", "main", "resources", "data", "avatarbending", "tags", "blocks");
    private static final Pattern VALUE = Pattern.compile("\"(#?[a-z0-9_.-]+:[a-z0-9_/.-]+)\"");
    private static final List<String> FILES = List.of("bendable", "unbendable", "metal", "platinum");

    private static List<String> values(String name) throws IOException {
        String json = Files.readString(TAGS.resolve(name + ".json"));
        assertTrue(json.contains("\"replace\": false"), name + ".json must not replace other packs' entries");
        int start = json.indexOf("\"values\"");
        assertTrue(start >= 0, name + ".json has no values array");
        List<String> out = new ArrayList<>();
        Matcher m = VALUE.matcher(json.substring(start));
        while (m.find()) out.add(m.group(1));
        return out;
    }

    @Test
    void platinumIsExactlyNetherite() throws IOException {
        assertEquals(List.of("minecraft:netherite_block"), values("platinum"));
    }

    @Test
    void unbendableCoversTheSpecList() throws IOException {
        assertTrue(values("unbendable").containsAll(List.of(
                "minecraft:bedrock", "minecraft:obsidian", "minecraft:reinforced_deepslate",
                "minecraft:end_portal_frame", "minecraft:spawner", "minecraft:command_block",
                "minecraft:chain_command_block", "minecraft:repeating_command_block")));
    }

    @Test
    void metalCoversIronGoldCopperAndWorkedMetal() throws IOException {
        assertTrue(values("metal").containsAll(List.of(
                "minecraft:iron_block", "minecraft:gold_block", "minecraft:copper_block",
                "minecraft:oxidized_cut_copper", "minecraft:waxed_oxidized_cut_copper_stairs",
                "minecraft:iron_bars", "minecraft:chain", "minecraft:iron_door", "minecraft:iron_trapdoor",
                "minecraft:raw_iron_block", "minecraft:heavy_weighted_pressure_plate",
                "minecraft:light_weighted_pressure_plate", "minecraft:lightning_rod",
                "#minecraft:anvil", "#minecraft:cauldrons")));
    }

    @Test
    void bendableCoversTheSpecList() throws IOException {
        assertTrue(values("bendable").containsAll(List.of(
                "#minecraft:base_stone_overworld", "#minecraft:dirt", "#minecraft:terracotta",
                "minecraft:calcite", "minecraft:mud", "minecraft:packed_mud", "minecraft:gravel",
                "minecraft:sand", "minecraft:red_sand", "minecraft:clay", "minecraft:amethyst_block",
                "minecraft:coal_block", "minecraft:sandstone", "minecraft:dripstone_block",
                "#minecraft:coal_ores", "#minecraft:iron_ores", "#minecraft:copper_ores",
                "#minecraft:gold_ores", "#minecraft:redstone_ores", "#minecraft:lapis_ores",
                "#minecraft:diamond_ores", "#minecraft:emerald_ores")));
    }

    @Test
    void tagsAreDisjoint() throws IOException {
        Map<String, String> owner = new HashMap<>();
        for (String file : FILES) {
            for (String v : values(file)) {
                String prev = owner.put(v, file);
                assertNull(prev, v + " is in both " + prev + " and " + file);
            }
        }
    }

    @Test
    void everyValueIsVanillaNamespaced() throws IOException {
        for (String file : FILES) {
            for (String v : values(file)) {
                assertTrue(v.startsWith("minecraft:") || v.startsWith("#minecraft:"), file + ": " + v);
            }
        }
    }
}
```

`src/test/java/com/avatarbending/core/earth/EarthPurityTest.java`:

```java
package com.avatarbending.core.earth;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Hard rule 4: core/earth is pure logic with no Minecraft or Forge references. */
class EarthPurityTest {
    @Test
    void coreEarthNeverReferencesMinecraftOrForge() throws IOException {
        Path dir = Paths.get("src", "main", "java", "com", "avatarbending", "core", "earth");
        Assumptions.assumeTrue(Files.isDirectory(dir), "core/earth not created yet");
        List<String> violations = new ArrayList<>();
        try (Stream<Path> files = Files.walk(dir)) {
            for (Path f : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                String src = Files.readString(f);
                if (src.contains("net.minecraft") || src.contains("net.minecraftforge")) {
                    violations.add(f.toString());
                }
            }
        }
        assertTrue(violations.isEmpty(), "core/earth must stay Minecraft-free: " + violations);
    }
}
```

- [ ] **Step 2: Run them and watch them fail**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests 'com.avatarbending.core.earth.*' --console=plain`
Expected: compilation FAIL — cannot find symbol `EarthMatter`.

- [ ] **Step 3: Implement `EarthMatter`**

`src/main/java/com/avatarbending/core/earth/EarthMatter.java`:

```java
package com.avatarbending.core.earth;

/**
 * What an earthbender can move — earth spec 2.3 ("What can be bent") and phase ruling P-13.
 * Canon: <i>variety of bendable matter</i> — earthbenders have the widest range of material of
 * the four arts; metal only for the rare metalbender; platinum (netherite) for no one.
 * Pure: the Minecraft side ({@code world.earth.EarthBlockTags}) feeds in the tag booleans.
 */
public final class EarthMatter {
    /** Family id of Metalbending (interfaces.md, fixed). A metalbender has learned it. */
    public static final String METALBENDING_FAMILY = "avatarbending:metalbending";

    public enum Bendability { BENDABLE, METAL, NEVER }

    private EarthMatter() {}

    /**
     * Rule order (P-13): a block entity is never bent (a storage room can never be dissolved);
     * platinum is never bent by anyone; unbendable never; metal only by metalbenders; bendable yes;
     * anything untagged no.
     */
    public static Bendability classify(boolean hasBlockEntity, boolean platinum, boolean unbendable,
                                       boolean metal, boolean bendable) {
        if (hasBlockEntity) return Bendability.NEVER;
        if (platinum) return Bendability.NEVER;
        if (unbendable) return Bendability.NEVER;
        if (metal) return Bendability.METAL;
        if (bendable) return Bendability.BENDABLE;
        return Bendability.NEVER;
    }

    public static boolean canBend(Bendability b, boolean metalbender) {
        return switch (b) {
            case BENDABLE -> true;
            case METAL -> metalbender;
            case NEVER -> false;
        };
    }
}
```

- [ ] **Step 4: Write the four tag files**

`src/main/resources/data/avatarbending/tags/blocks/bendable.json`:

```json
{
  "replace": false,
  "values": [
    "#minecraft:base_stone_overworld",
    "#minecraft:stone_bricks",
    "#minecraft:dirt",
    "#minecraft:terracotta",
    "#minecraft:coal_ores",
    "#minecraft:iron_ores",
    "#minecraft:copper_ores",
    "#minecraft:gold_ores",
    "#minecraft:redstone_ores",
    "#minecraft:lapis_ores",
    "#minecraft:diamond_ores",
    "#minecraft:emerald_ores",
    "minecraft:nether_quartz_ore",
    "minecraft:sand",
    "minecraft:red_sand",
    "minecraft:suspicious_sand",
    "minecraft:gravel",
    "minecraft:suspicious_gravel",
    "minecraft:clay",
    "minecraft:mud",
    "minecraft:packed_mud",
    "minecraft:mud_bricks",
    "minecraft:mud_brick_slab",
    "minecraft:mud_brick_stairs",
    "minecraft:mud_brick_wall",
    "minecraft:dirt_path",
    "minecraft:farmland",
    "minecraft:stone_slab",
    "minecraft:stone_stairs",
    "minecraft:smooth_stone",
    "minecraft:smooth_stone_slab",
    "minecraft:cobblestone",
    "minecraft:cobblestone_slab",
    "minecraft:cobblestone_stairs",
    "minecraft:cobblestone_wall",
    "minecraft:mossy_cobblestone",
    "minecraft:mossy_cobblestone_slab",
    "minecraft:mossy_cobblestone_stairs",
    "minecraft:mossy_cobblestone_wall",
    "minecraft:stone_brick_slab",
    "minecraft:stone_brick_stairs",
    "minecraft:stone_brick_wall",
    "minecraft:mossy_stone_brick_slab",
    "minecraft:mossy_stone_brick_stairs",
    "minecraft:mossy_stone_brick_wall",
    "minecraft:granite_slab",
    "minecraft:granite_stairs",
    "minecraft:granite_wall",
    "minecraft:polished_granite",
    "minecraft:polished_granite_slab",
    "minecraft:polished_granite_stairs",
    "minecraft:diorite_slab",
    "minecraft:diorite_stairs",
    "minecraft:diorite_wall",
    "minecraft:polished_diorite",
    "minecraft:polished_diorite_slab",
    "minecraft:polished_diorite_stairs",
    "minecraft:andesite_slab",
    "minecraft:andesite_stairs",
    "minecraft:andesite_wall",
    "minecraft:polished_andesite",
    "minecraft:polished_andesite_slab",
    "minecraft:polished_andesite_stairs",
    "minecraft:infested_stone",
    "minecraft:infested_cobblestone",
    "minecraft:infested_stone_bricks",
    "minecraft:infested_mossy_stone_bricks",
    "minecraft:infested_cracked_stone_bricks",
    "minecraft:infested_chiseled_stone_bricks",
    "minecraft:infested_deepslate",
    "minecraft:cobbled_deepslate",
    "minecraft:cobbled_deepslate_slab",
    "minecraft:cobbled_deepslate_stairs",
    "minecraft:cobbled_deepslate_wall",
    "minecraft:polished_deepslate",
    "minecraft:polished_deepslate_slab",
    "minecraft:polished_deepslate_stairs",
    "minecraft:polished_deepslate_wall",
    "minecraft:deepslate_bricks",
    "minecraft:deepslate_brick_slab",
    "minecraft:deepslate_brick_stairs",
    "minecraft:deepslate_brick_wall",
    "minecraft:cracked_deepslate_bricks",
    "minecraft:deepslate_tiles",
    "minecraft:deepslate_tile_slab",
    "minecraft:deepslate_tile_stairs",
    "minecraft:deepslate_tile_wall",
    "minecraft:cracked_deepslate_tiles",
    "minecraft:chiseled_deepslate",
    "minecraft:calcite",
    "minecraft:dripstone_block",
    "minecraft:pointed_dripstone",
    "minecraft:sandstone",
    "minecraft:sandstone_slab",
    "minecraft:sandstone_stairs",
    "minecraft:sandstone_wall",
    "minecraft:chiseled_sandstone",
    "minecraft:cut_sandstone",
    "minecraft:cut_sandstone_slab",
    "minecraft:smooth_sandstone",
    "minecraft:smooth_sandstone_slab",
    "minecraft:smooth_sandstone_stairs",
    "minecraft:red_sandstone",
    "minecraft:red_sandstone_slab",
    "minecraft:red_sandstone_stairs",
    "minecraft:red_sandstone_wall",
    "minecraft:chiseled_red_sandstone",
    "minecraft:cut_red_sandstone",
    "minecraft:cut_red_sandstone_slab",
    "minecraft:smooth_red_sandstone",
    "minecraft:smooth_red_sandstone_slab",
    "minecraft:smooth_red_sandstone_stairs",
    "minecraft:amethyst_block",
    "minecraft:amethyst_cluster",
    "minecraft:large_amethyst_bud",
    "minecraft:medium_amethyst_bud",
    "minecraft:small_amethyst_bud",
    "minecraft:coal_block",
    "minecraft:diamond_block",
    "minecraft:emerald_block",
    "minecraft:lapis_block",
    "minecraft:redstone_block"
  ]
}
```

`src/main/resources/data/avatarbending/tags/blocks/unbendable.json`:

```json
{
  "replace": false,
  "values": [
    "minecraft:bedrock",
    "minecraft:obsidian",
    "minecraft:crying_obsidian",
    "minecraft:reinforced_deepslate",
    "minecraft:end_portal_frame",
    "minecraft:end_portal",
    "minecraft:end_gateway",
    "minecraft:nether_portal",
    "minecraft:spawner",
    "minecraft:command_block",
    "minecraft:chain_command_block",
    "minecraft:repeating_command_block",
    "minecraft:structure_block",
    "minecraft:structure_void",
    "minecraft:jigsaw",
    "minecraft:barrier",
    "minecraft:light",
    "minecraft:budding_amethyst",
    "minecraft:respawn_anchor",
    "minecraft:lodestone",
    "minecraft:ancient_debris"
  ]
}
```

`src/main/resources/data/avatarbending/tags/blocks/metal.json`:

```json
{
  "replace": false,
  "values": [
    "minecraft:iron_block",
    "minecraft:raw_iron_block",
    "minecraft:iron_bars",
    "minecraft:iron_door",
    "minecraft:iron_trapdoor",
    "minecraft:chain",
    "minecraft:heavy_weighted_pressure_plate",
    "minecraft:light_weighted_pressure_plate",
    "minecraft:gold_block",
    "minecraft:raw_gold_block",
    "minecraft:raw_copper_block",
    "minecraft:copper_block",
    "minecraft:exposed_copper",
    "minecraft:weathered_copper",
    "minecraft:oxidized_copper",
    "minecraft:cut_copper",
    "minecraft:exposed_cut_copper",
    "minecraft:weathered_cut_copper",
    "minecraft:oxidized_cut_copper",
    "minecraft:cut_copper_slab",
    "minecraft:exposed_cut_copper_slab",
    "minecraft:weathered_cut_copper_slab",
    "minecraft:oxidized_cut_copper_slab",
    "minecraft:cut_copper_stairs",
    "minecraft:exposed_cut_copper_stairs",
    "minecraft:weathered_cut_copper_stairs",
    "minecraft:oxidized_cut_copper_stairs",
    "minecraft:waxed_copper_block",
    "minecraft:waxed_exposed_copper",
    "minecraft:waxed_weathered_copper",
    "minecraft:waxed_oxidized_copper",
    "minecraft:waxed_cut_copper",
    "minecraft:waxed_exposed_cut_copper",
    "minecraft:waxed_weathered_cut_copper",
    "minecraft:waxed_oxidized_cut_copper",
    "minecraft:waxed_cut_copper_slab",
    "minecraft:waxed_exposed_cut_copper_slab",
    "minecraft:waxed_weathered_cut_copper_slab",
    "minecraft:waxed_oxidized_cut_copper_slab",
    "minecraft:waxed_cut_copper_stairs",
    "minecraft:waxed_exposed_cut_copper_stairs",
    "minecraft:waxed_weathered_cut_copper_stairs",
    "minecraft:waxed_oxidized_cut_copper_stairs",
    "minecraft:lightning_rod",
    "#minecraft:anvil",
    "#minecraft:cauldrons",
    "minecraft:lantern",
    "minecraft:soul_lantern",
    "minecraft:rail",
    "minecraft:powered_rail",
    "minecraft:detector_rail",
    "minecraft:activator_rail"
  ]
}
```

`src/main/resources/data/avatarbending/tags/blocks/platinum.json`:

```json
{
  "replace": false,
  "values": [
    "minecraft:netherite_block"
  ]
}
```

- [ ] **Step 5: Run the pure tests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests 'com.avatarbending.core.earth.*' --console=plain`
Expected: PASS — `EarthMatterTest` 9, `EarthTagDataTest` 6, `EarthPurityTest` 1.
Prove they can fail: (a) swap the `unbendable` and `metal` checks in `classify` → `unbendableOverridesBendableAndMetal` and the truth table go red; (b) add `"minecraft:netherite_block"` to `metal.json` → `tagsAreDisjoint` goes red; (c) add `import net.minecraft.core.BlockPos;` to `EarthMatter` → `EarthPurityTest` red. Restore each and re-run green.

- [ ] **Step 6: Implement `EarthBlockTags`**

`src/main/java/com/avatarbending/world/earth/EarthBlockTags.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.EarthMatter;
import com.avatarbending.core.earth.EarthMatter.Bendability;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The four earth block tags (earth spec 2.3, P-13) and the classification of a real block.
 * Packs override the tags; the block-entity rule is code and cannot be overridden, so a chest
 * (or any inventory) can never be dissolved even if a pack tags it bendable.
 */
public final class EarthBlockTags {
    public static final TagKey<Block> BENDABLE = tag("bendable");
    public static final TagKey<Block> UNBENDABLE = tag("unbendable");
    public static final TagKey<Block> METAL = tag("metal");
    /** Netherite stands in for canon's platinum: unbendable by everyone, forever. */
    public static final TagKey<Block> PLATINUM = tag("platinum");

    private EarthBlockTags() {}

    private static TagKey<Block> tag(String path) {
        return TagKey.create(Registries.BLOCK, new ResourceLocation(AvatarBending.MODID, path));
    }

    /** Callers pass a state they just read from {@code level} at {@code pos}, so the chunk is loaded. */
    public static Bendability of(BlockGetter level, BlockPos pos, BlockState state) {
        boolean hasBlockEntity = state.hasBlockEntity() || level.getBlockEntity(pos) != null;
        return EarthMatter.classify(hasBlockEntity, state.is(PLATINUM), state.is(UNBENDABLE),
                state.is(METAL), state.is(BENDABLE));
    }

    public static boolean canBend(BlockGetter level, BlockPos pos, BlockState state, boolean metalbender) {
        return EarthMatter.canBend(of(level, pos, state), metalbender);
    }
}
```

- [ ] **Step 7: Write the GameTests**

`src/main/java/com/avatarbending/gametest/earth/EarthMatterGameTests.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.EarthMatter.Bendability;
import com.avatarbending.world.earth.EarthBlockTags;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Earth spec 2.3 against real, loaded tags. A typo'd id in a tag file empties the whole tag in
 *  1.20.1, which makes stoneAndOresBendForEveryone (or the metal/unbendable tests) go red. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthMatterGameTests {
    private EarthMatterGameTests() {}

    @GameTest(template = "empty")
    public static void stoneAndOresBendForEveryone(GameTestHelper helper) {
        check(helper, 1, Blocks.STONE, Bendability.BENDABLE, true, true);
        check(helper, 2, Blocks.DEEPSLATE, Bendability.BENDABLE, true, true);
        check(helper, 3, Blocks.IRON_ORE, Bendability.BENDABLE, true, true);
        check(helper, 4, Blocks.SAND, Bendability.BENDABLE, true, true);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blockEntitiesNeverBend(GameTestHelper helper) {
        check(helper, 1, Blocks.CHEST, Bendability.NEVER, false, false);
        // suspicious sand IS tagged bendable (Task 1 ruling) but carries a block entity: the code
        // rule must win over the tag, or an archaeology site could be bent away with its loot
        check(helper, 2, Blocks.SUSPICIOUS_SAND, Bendability.NEVER, false, false);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void netheriteNeverBendsEvenForMetalbenders(GameTestHelper helper) {
        check(helper, 1, Blocks.NETHERITE_BLOCK, Bendability.NEVER, false, false);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void unbendableBlocksNeverBend(GameTestHelper helper) {
        check(helper, 1, Blocks.BEDROCK, Bendability.NEVER, false, false);
        check(helper, 2, Blocks.OBSIDIAN, Bendability.NEVER, false, false);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ironIsForMetalbendersOnly(GameTestHelper helper) {
        check(helper, 1, Blocks.IRON_BLOCK, Bendability.METAL, false, true);
        check(helper, 2, Blocks.RAW_IRON_BLOCK, Bendability.METAL, false, true);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void untaggedBlocksNeverBend(GameTestHelper helper) {
        check(helper, 1, Blocks.OAK_PLANKS, Bendability.NEVER, false, false);
        check(helper, 2, Blocks.GLASS, Bendability.NEVER, false, false);
        helper.succeed();
    }

    private static void check(GameTestHelper helper, int x, Block block, Bendability expected,
                              boolean nonMetalbenderCanBend, boolean metalbenderCanBend) {
        BlockPos rel = new BlockPos(x, 1, 2);
        helper.setBlock(rel, block);
        ServerLevel level = helper.getLevel();
        BlockPos abs = helper.absolutePos(rel);
        BlockState state = level.getBlockState(abs);
        Bendability got = EarthBlockTags.of(level, abs, state);
        String name = String.valueOf(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block));
        helper.assertTrue(got == expected, name + ": expected " + expected + " but was " + got);
        helper.assertTrue(EarthBlockTags.canBend(level, abs, state, false) == nonMetalbenderCanBend,
                name + ": non-metalbender canBend should be " + nonMetalbenderCanBend);
        helper.assertTrue(EarthBlockTags.canBend(level, abs, state, true) == metalbenderCanBend,
                name + ": metalbender canBend should be " + metalbenderCanBend);
    }
}
```

- [ ] **Step 8: Run the GameTests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`
Expected: BUILD SUCCESSFUL; log line `All <N> required tests passed :)` where N = previous count + 6, and the six `earthmattergametests.*` names appear.
Prove they can fail: change `"minecraft:iron_block"` in `metal.json` to `"minecraft:iron_blok"` → the whole metal tag fails to load and `ironIsForMetalbendersOnly` goes red; restore. Remove `state.hasBlockEntity() ||` and `level.getBlockEntity(pos) != null` (pass `false`) → `blockEntitiesNeverBend` red (suspicious sand); restore.

- [ ] **Step 9: Commit**

```bash
git add src/main/resources/data/avatarbending/tags/blocks/bendable.json src/main/resources/data/avatarbending/tags/blocks/unbendable.json src/main/resources/data/avatarbending/tags/blocks/metal.json src/main/resources/data/avatarbending/tags/blocks/platinum.json src/main/java/com/avatarbending/core/earth/EarthMatter.java src/main/java/com/avatarbending/world/earth/EarthBlockTags.java src/main/java/com/avatarbending/gametest/earth/EarthMatterGameTests.java src/test/java/com/avatarbending/core/earth/EarthMatterTest.java src/test/java/com/avatarbending/core/earth/EarthTagDataTest.java src/test/java/com/avatarbending/core/earth/EarthPurityTest.java
git commit -m "feat(earth): bendable matter tags and EarthMatter classification" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 2: Ground and chi decisions — `GroundKind`, `EarthGround`, `EarthChiConditions`, `SeismicFidelity`, `SpringCalendar`

Earth spec section 1 chi conditions: **stronger** — feet in direct contact with natural ground, bare feet, spring, stone/mountain/badlands biomes, underground; **weaker** — wood, metal, ice, wool, glass, airborne, over water, sand ("imprecise, not weak"); **negated** — fully enclosed in metal, metalbenders excepted, and even they cannot bend purified metal. Passives table: *Ground contact* (full regen and range only on a `bendable` block; reduced on wood/wool/glass/ice; heavily reduced airborne), *Bare feet* (chi and range bonus; required for full-fidelity seismic sense; with boots it degrades to a short radius), *Spring* (flat chi and regen bonus), *Metal enclosure*, *Lack of need for precision* (no accuracy penalty sprinting or turning), *Sand fuzz* (no entity detail, no heartbeat on sand). Master spec 7.2: seismic sense "fails on wood, ice and metal". Canon note (spec 1): the lower-body reliance "can be overcome by bringing other body parts into contact with the earth" — the crouch-and-palm recovery.

**Numbers and why** (all constants public; tuning, declared in Deviations):

| Condition | Regen × | Range × | Why |
|---|---|---|---|
| bendable ground (NATURAL), SAND | 1.00 | 1.00 | spec: "full chi regeneration and full ability range only while standing on a bendable block"; sand is "imprecise, not weak" |
| METAL ground, metalbender | 1.00 | 1.00 | Ruling: metal is bendable ground to someone who bends it |
| WOOD, WOOL, GLASS, ICE, METAL (non-metalbender) | 0.60 | 0.75 | spec "reduced" |
| OTHER solid (untagged: bricks, netherrack, ...) | 0.80 | 0.90 | not named by the spec; mild — not earth, not a listed weakener |
| WATER (in / over water) | 0.40 | 0.60 | spec "weaker: over water" |
| AIR (airborne) | 0.25 | 0.50 | spec "heavily reduced airborne" |
| bare feet (or palm contact, chi only) on bendable ground | +0.25 | +0.15 (true bare feet only) | spec "empty boots slot grants a chi and range bonus"; user brief: palm counts for chi, not seismic sense |
| spring | +0.25 | — | spec "flat chi and regeneration bonus"; plus `maxChiBonus` +10 max chi |
| stone/mountain/badlands biome | +0.15 | — | spec "stronger" |
| underground | +0.15 | — | spec "stronger" |
| negated (metal enclosure / platinum) | 0 | 0 | spec "Negated" |
| cap | 2.0 | — | best case 1.80 stays under it |
| sprinting / turning | accuracy ×1.0 | | spec "Lack of need for precision": explicitly no penalty |

Seismic fidelity: FULL radius 32 (entity detail + heartbeat) barefoot on bendable ground; DEGRADED radius 8 (detail + heartbeat) with boots ("degrades to a short radius"); FUZZY radius 16 (no detail, no heartbeat) on sand regardless of boots ("sand fuzz"); NONE on wood/ice/metal (non-metalbender)/wool/glass/other/water/airborne or when negated (master 7.2). Palm contact does not raise fidelity.

**Files:**
- Create: `src/main/java/com/avatarbending/core/earth/GroundKind.java`, `EarthGround.java`, `EarthChiConditions.java`, `SeismicFidelity.java`, `SpringCalendar.java`
- Test: `src/test/java/com/avatarbending/core/earth/GroundKindTest.java`, `EarthChiConditionsTest.java`, `SeismicFidelityTest.java`, `SpringCalendarTest.java`

**Interfaces:**
- Consumes: nothing.
- Produces:
  - `enum GroundKind { NATURAL, SAND, WOOD, METAL, ICE, WOOL, GLASS, WATER, OTHER, AIR }` + `static GroundKind classify(boolean inWater, boolean onGround, boolean sand, boolean bendable, boolean metal, boolean ice, boolean wood, boolean wool, boolean glass)` (addition).
  - `record EarthGround(GroundKind kind, boolean barefoot, boolean underground, boolean stoneBiome, boolean spring, boolean enclosedInMetal, boolean enclosedInPlatinum, boolean metalbender, boolean palmContact)` — the fixed 8-argument constructor from interfaces.md is kept (palmContact=false); additions `palmContact()`, `earthContact()`, `groundIsBendable()`.
  - `EarthChiConditions.regenMultiplier(EarthGround)`, `rangeMultiplier(EarthGround)`, `negated(EarthGround)`; additions `accuracyMultiplier(boolean sprinting, boolean turning)`, `maxChiBonus(EarthGround)` and the public constants above.
  - `enum SeismicFidelity { FULL, DEGRADED, FUZZY, NONE }` with `static of(EarthGround)`, `int radius()`, `boolean entityDetail()`, `boolean heartbeat()`.
  - `SpringCalendar.isSpring(long dayTime, int springDays, int yearDays)`; `TICKS_PER_DAY = 24000L`.

- [ ] **Step 1: Write the failing tests**

`src/test/java/com/avatarbending/core/earth/GroundKindTest.java`:

```java
package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GroundKindTest {
    // flag order: inWater, onGround, sand, bendable, metal, ice, wood, wool, glass
    @Test
    void waterBeatsEverything() {
        assertEquals(GroundKind.WATER, GroundKind.classify(true, true, true, true, true, true, true, true, true));
    }

    @Test
    void notOnGroundIsAirborne() {
        assertEquals(GroundKind.AIR, GroundKind.classify(false, false, false, true, false, false, false, false, false));
    }

    @Test
    void sandBeatsBendable() {
        assertEquals(GroundKind.SAND, GroundKind.classify(false, true, true, true, false, false, false, false, false));
    }

    @Test
    void bendableIsNatural() {
        assertEquals(GroundKind.NATURAL, GroundKind.classify(false, true, false, true, false, false, false, false, false));
    }

    @Test
    void eachWeakSurfaceIsRecognised() {
        assertEquals(GroundKind.METAL, GroundKind.classify(false, true, false, false, true, false, false, false, false));
        assertEquals(GroundKind.ICE, GroundKind.classify(false, true, false, false, false, true, false, false, false));
        assertEquals(GroundKind.WOOD, GroundKind.classify(false, true, false, false, false, false, true, false, false));
        assertEquals(GroundKind.WOOL, GroundKind.classify(false, true, false, false, false, false, false, true, false));
        assertEquals(GroundKind.GLASS, GroundKind.classify(false, true, false, false, false, false, false, false, true));
    }

    @Test
    void anythingElseIsOther() {
        assertEquals(GroundKind.OTHER, GroundKind.classify(false, true, false, false, false, false, false, false, false));
    }
}
```

`src/test/java/com/avatarbending/core/earth/EarthChiConditionsTest.java`:

```java
package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static com.avatarbending.core.earth.EarthChiConditions.*;
import static org.junit.jupiter.api.Assertions.*;

class EarthChiConditionsTest {
    private static final float EPS = 1e-5f;

    private static EarthGround shod(GroundKind k) {
        return new EarthGround(k, false, false, false, false, false, false, false);
    }

    private static EarthGround barefoot(GroundKind k) {
        return new EarthGround(k, true, false, false, false, false, false, false);
    }

    @Test
    void bendableGroundIsTheBaseline() {
        assertEquals(BENDABLE_GROUND, regenMultiplier(shod(GroundKind.NATURAL)), EPS);
        assertEquals(RANGE_BENDABLE, rangeMultiplier(shod(GroundKind.NATURAL)), EPS);
    }

    @Test
    void sandIsImpreciseNotWeak() {
        assertEquals(regenMultiplier(shod(GroundKind.NATURAL)), regenMultiplier(shod(GroundKind.SAND)), EPS);
    }

    @Test
    void woodWoolGlassIceAndMetalAreReduced() {
        for (GroundKind k : new GroundKind[]{GroundKind.WOOD, GroundKind.WOOL, GroundKind.GLASS, GroundKind.ICE, GroundKind.METAL}) {
            assertEquals(REDUCED_GROUND, regenMultiplier(shod(k)), EPS, k.name());
            assertEquals(RANGE_REDUCED, rangeMultiplier(shod(k)), EPS, k.name());
            assertTrue(regenMultiplier(shod(k)) < regenMultiplier(shod(GroundKind.NATURAL)), k.name());
        }
    }

    @Test
    void airborneIsHeavilyReducedAndWaterIsWeaker() {
        assertEquals(AIRBORNE, regenMultiplier(shod(GroundKind.AIR)), EPS);
        assertEquals(OVER_WATER, regenMultiplier(shod(GroundKind.WATER)), EPS);
        assertTrue(AIRBORNE < OVER_WATER && OVER_WATER < REDUCED_GROUND);
        assertEquals(RANGE_AIRBORNE, rangeMultiplier(shod(GroundKind.AIR)), EPS);
    }

    @Test
    void bareFeetBonusOnlyCountsOnBendableGround() {
        assertEquals(BENDABLE_GROUND + BAREFOOT_BONUS, regenMultiplier(barefoot(GroundKind.NATURAL)), EPS);
        assertEquals(RANGE_BENDABLE + RANGE_BAREFOOT_BONUS, rangeMultiplier(barefoot(GroundKind.NATURAL)), EPS);
        assertEquals(REDUCED_GROUND, regenMultiplier(barefoot(GroundKind.WOOD)), EPS);
        assertEquals(AIRBORNE, regenMultiplier(barefoot(GroundKind.AIR)), EPS);
    }

    @Test
    void palmContactCountsForChiButNotRange() {
        EarthGround palm = new EarthGround(GroundKind.NATURAL, false, false, false, false, false, false, false, true);
        assertEquals(regenMultiplier(barefoot(GroundKind.NATURAL)), regenMultiplier(palm), EPS);
        assertEquals(RANGE_BENDABLE, rangeMultiplier(palm), EPS);
    }

    @Test
    void springStoneBiomeAndUndergroundAddUp() {
        EarthGround all = new EarthGround(GroundKind.NATURAL, true, true, true, true, false, false, false);
        float expected = BENDABLE_GROUND + BAREFOOT_BONUS + SPRING_BONUS + STONE_BIOME_BONUS + UNDERGROUND_BONUS;
        assertEquals(expected, regenMultiplier(all), EPS);
        assertTrue(regenMultiplier(all) <= MAX_MULTIPLIER);
        EarthGround spring = new EarthGround(GroundKind.NATURAL, false, false, false, true, false, false, false);
        assertEquals(BENDABLE_GROUND + SPRING_BONUS, regenMultiplier(spring), EPS);
        assertEquals(SPRING_MAX_CHI_BONUS, maxChiBonus(spring), EPS);
        assertEquals(0f, maxChiBonus(shod(GroundKind.NATURAL)), EPS);
    }

    @Test
    void metalEnclosureNegatesANonMetalbender() {
        EarthGround caged = new EarthGround(GroundKind.METAL, true, false, false, true, true, false, false);
        assertTrue(negated(caged));
        assertEquals(0f, regenMultiplier(caged), EPS);
        assertEquals(0f, rangeMultiplier(caged), EPS);
    }

    @Test
    void metalbendersAreExemptFromIronButNotFromPlatinum() {
        EarthGround iron = new EarthGround(GroundKind.METAL, true, false, false, false, true, false, true);
        assertFalse(negated(iron));
        assertEquals(BENDABLE_GROUND + BAREFOOT_BONUS, regenMultiplier(iron), EPS);
        EarthGround platinum = new EarthGround(GroundKind.METAL, true, false, false, false, true, true, true);
        assertTrue(negated(platinum));
        assertEquals(0f, regenMultiplier(platinum), EPS);
    }

    @Test
    void lackOfNeedForPrecisionMeansNoAccuracyPenaltyEver() {
        assertEquals(1f, accuracyMultiplier(false, false), EPS);
        assertEquals(1f, accuracyMultiplier(true, false), EPS);
        assertEquals(1f, accuracyMultiplier(false, true), EPS);
        assertEquals(1f, accuracyMultiplier(true, true), EPS);
    }
}
```

`src/test/java/com/avatarbending/core/earth/SeismicFidelityTest.java`:

```java
package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SeismicFidelityTest {
    private static EarthGround g(GroundKind k, boolean barefoot, boolean palm, boolean metalbender, boolean caged) {
        return new EarthGround(k, barefoot, false, false, false, caged, false, metalbender, palm);
    }

    @Test
    void barefootOnEarthIsFull() {
        SeismicFidelity f = SeismicFidelity.of(g(GroundKind.NATURAL, true, false, false, false));
        assertEquals(SeismicFidelity.FULL, f);
        assertTrue(f.entityDetail());
        assertTrue(f.heartbeat());
    }

    @Test
    void bootsDegradeToAShortRadius() {
        SeismicFidelity f = SeismicFidelity.of(g(GroundKind.NATURAL, false, false, false, false));
        assertEquals(SeismicFidelity.DEGRADED, f);
        assertTrue(f.radius() < SeismicFidelity.FULL.radius());
    }

    @Test
    void palmContactDoesNotRestoreSeismicSense() {
        assertEquals(SeismicFidelity.DEGRADED, SeismicFidelity.of(g(GroundKind.NATURAL, false, true, false, false)));
    }

    @Test
    void sandIsFuzzyWithNoDetailAndNoHeartbeat() {
        for (boolean barefoot : new boolean[]{true, false}) {
            SeismicFidelity f = SeismicFidelity.of(g(GroundKind.SAND, barefoot, false, false, false));
            assertEquals(SeismicFidelity.FUZZY, f);
            assertFalse(f.entityDetail());
            assertFalse(f.heartbeat());
        }
    }

    @Test
    void woodIceMetalAndEveryNonEarthSurfaceGiveNothing() {
        for (GroundKind k : new GroundKind[]{GroundKind.WOOD, GroundKind.ICE, GroundKind.METAL, GroundKind.WOOL,
                GroundKind.GLASS, GroundKind.OTHER, GroundKind.WATER, GroundKind.AIR}) {
            assertEquals(SeismicFidelity.NONE, SeismicFidelity.of(g(k, true, false, false, false)), k.name());
        }
        assertEquals(0, SeismicFidelity.NONE.radius());
    }

    @Test
    void metalbendersSenseThroughMetalGround() {
        assertEquals(SeismicFidelity.FULL, SeismicFidelity.of(g(GroundKind.METAL, true, false, true, false)));
    }

    @Test
    void negationSilencesSeismicSense() {
        assertEquals(SeismicFidelity.NONE, SeismicFidelity.of(g(GroundKind.METAL, true, false, false, true)));
    }
}
```

`src/test/java/com/avatarbending/core/earth/SpringCalendarTest.java`:

```java
package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static com.avatarbending.core.earth.SpringCalendar.TICKS_PER_DAY;
import static org.junit.jupiter.api.Assertions.*;

class SpringCalendarTest {
    @Test
    void firstEightDaysOfEachThirtyTwoDayYearAreSpring() {
        assertTrue(SpringCalendar.isSpring(0L, 8, 32));
        assertTrue(SpringCalendar.isSpring(7 * TICKS_PER_DAY + 23_999L, 8, 32));
        assertFalse(SpringCalendar.isSpring(8 * TICKS_PER_DAY, 8, 32));
        assertFalse(SpringCalendar.isSpring(31 * TICKS_PER_DAY, 8, 32));
        assertTrue(SpringCalendar.isSpring(32 * TICKS_PER_DAY, 8, 32));
    }

    @Test
    void negativeTimeDoesNotThrowAndWrapsBackwards() {
        assertFalse(SpringCalendar.isSpring(-1L, 8, 32)); // day -1 = day 31 of the previous year
    }

    @Test
    void degenerateConfigIsSafe() {
        assertFalse(SpringCalendar.isSpring(0L, 8, 0));
        assertFalse(SpringCalendar.isSpring(0L, 0, 32));
        assertTrue(SpringCalendar.isSpring(31 * TICKS_PER_DAY, 40, 32)); // springDays >= yearDays: always spring
    }
}
```

- [ ] **Step 2: Run them and watch them fail**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests 'com.avatarbending.core.earth.*' --console=plain`
Expected: compilation FAIL — cannot find symbol `GroundKind` / `EarthGround`.

- [ ] **Step 3: Implement the five classes**

`src/main/java/com/avatarbending/core/earth/GroundKind.java`:

```java
package com.avatarbending.core.earth;

/** What an earthbender is standing on — earth spec 1 chi conditions and the Ground contact passive. */
public enum GroundKind {
    NATURAL, SAND, WOOD, METAL, ICE, WOOL, GLASS, WATER, OTHER, AIR;

    /** Precedence: in water, then airborne, then sand (bendable but "imprecise, not weak"), then
     *  bendable earth, then the named weak surfaces, else OTHER. */
    public static GroundKind classify(boolean inWater, boolean onGround, boolean sand, boolean bendable,
                                      boolean metal, boolean ice, boolean wood, boolean wool, boolean glass) {
        if (inWater) return WATER;
        if (!onGround) return AIR;
        if (sand) return SAND;
        if (bendable) return NATURAL;
        if (metal) return METAL;
        if (ice) return ICE;
        if (wood) return WOOD;
        if (wool) return WOOL;
        if (glass) return GLASS;
        return OTHER;
    }
}
```

`src/main/java/com/avatarbending/core/earth/EarthGround.java`:

```java
package com.avatarbending.core.earth;

/**
 * One sample of an earthbender's footing (earth spec 1, passives table). {@code palmContact} is
 * the canon crouch-and-palm recovery: "the weakness can be overcome by bringing other body parts
 * into contact with the earth" — boots on, crouched on earth. It counts as contact for chi only;
 * seismic sense still wants bare feet ("a shoe sole interferes with seismic sense").
 */
public record EarthGround(GroundKind kind, boolean barefoot, boolean underground, boolean stoneBiome,
                          boolean spring, boolean enclosedInMetal, boolean enclosedInPlatinum,
                          boolean metalbender, boolean palmContact) {

    /** The fixed interfaces.md shape; palm contact defaults to false. */
    public EarthGround(GroundKind kind, boolean barefoot, boolean underground, boolean stoneBiome,
                       boolean spring, boolean enclosedInMetal, boolean enclosedInPlatinum,
                       boolean metalbender) {
        this(kind, barefoot, underground, stoneBiome, spring, enclosedInMetal, enclosedInPlatinum,
                metalbender, false);
    }

    /** Skin on the earth: bare feet, or the palm of a crouching bender. */
    public boolean earthContact() {
        return barefoot || palmContact;
    }

    /** Standing on something this bender can bend: earth, sand, or (for a metalbender) metal. */
    public boolean groundIsBendable() {
        return kind == GroundKind.NATURAL || kind == GroundKind.SAND
                || (kind == GroundKind.METAL && metalbender);
    }
}
```

`src/main/java/com/avatarbending/core/earth/EarthChiConditions.java`:

```java
package com.avatarbending.core.earth;

/**
 * Earth's chi conditions — earth spec 1 ("Stronger / Weaker / Negated") and the passives table
 * (Ground contact, Bare feet, Spring, Metal enclosure, Lack of need for precision). Pure; the
 * numbers are tuning and are justified in Plan 3A Task 2's table.
 */
public final class EarthChiConditions {
    public static final float BENDABLE_GROUND = 1.0f;
    public static final float REDUCED_GROUND = 0.6f;
    public static final float OTHER_GROUND = 0.8f;
    public static final float OVER_WATER = 0.4f;
    public static final float AIRBORNE = 0.25f;
    public static final float BAREFOOT_BONUS = 0.25f;
    public static final float SPRING_BONUS = 0.25f;
    public static final float STONE_BIOME_BONUS = 0.15f;
    public static final float UNDERGROUND_BONUS = 0.15f;
    public static final float MAX_MULTIPLIER = 2.0f;

    public static final float RANGE_BENDABLE = 1.0f;
    public static final float RANGE_REDUCED = 0.75f;
    public static final float RANGE_OTHER = 0.9f;
    public static final float RANGE_WATER = 0.6f;
    public static final float RANGE_AIRBORNE = 0.5f;
    public static final float RANGE_BAREFOOT_BONUS = 0.15f;

    /** Spring's "flat chi" bonus, added to max chi by 3B's wiring (default max chi is 100). */
    public static final float SPRING_MAX_CHI_BONUS = 10f;

    private EarthChiConditions() {}

    /** Canon: bending is negated inside a metal barrier; metalbenders are exempt, but nobody
     *  bends purified metal (platinum = netherite). A mixed iron/netherite cage negates only
     *  non-metalbenders, because a metalbender can bend the iron parts. */
    public static boolean negated(EarthGround g) {
        if (g.enclosedInPlatinum()) return true;
        return g.enclosedInMetal() && !g.metalbender();
    }

    public static float regenMultiplier(EarthGround g) {
        if (negated(g)) return 0f;
        float m = baseRegen(g);
        if (g.groundIsBendable() && g.earthContact()) m += BAREFOOT_BONUS;
        if (g.spring()) m += SPRING_BONUS;
        if (g.stoneBiome()) m += STONE_BIOME_BONUS;
        if (g.underground()) m += UNDERGROUND_BONUS;
        return Math.min(MAX_MULTIPLIER, m);
    }

    public static float rangeMultiplier(EarthGround g) {
        if (negated(g)) return 0f;
        float r;
        if (g.groundIsBendable()) {
            r = RANGE_BENDABLE;
        } else {
            r = switch (g.kind()) {
                case WOOD, WOOL, GLASS, ICE, METAL -> RANGE_REDUCED;
                case WATER -> RANGE_WATER;
                case AIR -> RANGE_AIRBORNE;
                case OTHER, NATURAL, SAND -> RANGE_OTHER;
            };
        }
        // True bare feet only: the palm recovery restores chi, not reach.
        if (g.groundIsBendable() && g.barefoot()) r += RANGE_BAREFOOT_BONUS;
        return r;
    }

    /** Canon strength "lack of need for precision": unlike fire's proper form, earth takes no
     *  accuracy penalty while sprinting or turning. Always 1. */
    public static float accuracyMultiplier(boolean sprinting, boolean turning) {
        return 1.0f;
    }

    public static float maxChiBonus(EarthGround g) {
        return g.spring() ? SPRING_MAX_CHI_BONUS : 0f;
    }

    private static float baseRegen(EarthGround g) {
        if (g.groundIsBendable()) return BENDABLE_GROUND;
        return switch (g.kind()) {
            case WOOD, WOOL, GLASS, ICE, METAL -> REDUCED_GROUND;
            case WATER -> OVER_WATER;
            case AIR -> AIRBORNE;
            case OTHER, NATURAL, SAND -> OTHER_GROUND; // NATURAL/SAND never reach here
        };
    }
}
```

`src/main/java/com/avatarbending/core/earth/SeismicFidelity.java`:

```java
package com.avatarbending.core.earth;

/**
 * How well <i>seismic sense</i> works from the current footing. Earth spec passives: bare feet
 * are required for full fidelity, boots degrade it to a short radius; on sand it is fuzzy (no
 * entity detail, no heartbeat/lie detection). Master spec 7.2: it fails on wood, ice and metal.
 */
public enum SeismicFidelity {
    FULL(32, true, true),
    DEGRADED(8, true, true),
    FUZZY(16, false, false),
    NONE(0, false, false);

    private final int radius;
    private final boolean entityDetail;
    private final boolean heartbeat;

    SeismicFidelity(int radius, boolean entityDetail, boolean heartbeat) {
        this.radius = radius;
        this.entityDetail = entityDetail;
        this.heartbeat = heartbeat;
    }

    public int radius() { return radius; }
    public boolean entityDetail() { return entityDetail; }
    public boolean heartbeat() { return heartbeat; }

    public static SeismicFidelity of(EarthGround g) {
        if (EarthChiConditions.negated(g)) return NONE;
        if (g.kind() == GroundKind.SAND) return FUZZY;
        if (!g.groundIsBendable()) return NONE;
        return g.barefoot() ? FULL : DEGRADED;
    }
}
```

`src/main/java/com/avatarbending/core/earth/SpringCalendar.java`:

```java
package com.avatarbending.core.earth;

/**
 * Spring — "more earthbenders are born in spring, and all earthbenders gain power during it".
 * Phase ruling P-10: no seasons mod; spring is the first {@code springDays} of every
 * {@code yearDays} in-game days, counted from world day time.
 */
public final class SpringCalendar {
    public static final long TICKS_PER_DAY = 24000L;

    private SpringCalendar() {}

    public static boolean isSpring(long dayTime, int springDays, int yearDays) {
        if (yearDays <= 0 || springDays <= 0) return false;
        long day = Math.floorDiv(dayTime, TICKS_PER_DAY);
        return Math.floorMod(day, (long) yearDays) < Math.min(springDays, yearDays);
    }
}
```

- [ ] **Step 4: Run the tests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests 'com.avatarbending.core.earth.*' --console=plain`
Expected: PASS — GroundKindTest 6, EarthChiConditionsTest 10, SeismicFidelityTest 7, SpringCalendarTest 3 (plus Task 1's 16).
Prove they can fail: (a) in `negated` delete the `enclosedInPlatinum` line → `metalbendersAreExemptFromIronButNotFromPlatinum` red; (b) in `regenMultiplier` use `g.barefoot()` instead of `g.earthContact()` → `palmContactCountsForChiButNotRange` red; (c) in `SeismicFidelity.of` move the SAND check below the `groundIsBendable` check → `sandIsFuzzyWithNoDetailAndNoHeartbeat` red. Restore each and re-run green.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/avatarbending/core/earth/GroundKind.java src/main/java/com/avatarbending/core/earth/EarthGround.java src/main/java/com/avatarbending/core/earth/EarthChiConditions.java src/main/java/com/avatarbending/core/earth/SeismicFidelity.java src/main/java/com/avatarbending/core/earth/SpringCalendar.java src/test/java/com/avatarbending/core/earth/GroundKindTest.java src/test/java/com/avatarbending/core/earth/EarthChiConditionsTest.java src/test/java/com/avatarbending/core/earth/SeismicFidelityTest.java src/test/java/com/avatarbending/core/earth/SpringCalendarTest.java
git commit -m "feat(earth): pure ground, chi-condition, seismic and spring decisions" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 3: Neutral jing — `JingMeter`

Earth spec section 1: "the key to earthbending is **neutral jing** — waiting and listening for the right moment to strike and, when that moment comes, acting decisively". Passives table: "standing still without attacking builds a **Jing** meter; releasing an ability at full Jing grants a large bonus to damage, size and knockback ... **if the bender lacks determination the earth does not respond** — Jing drains to zero and abilities cost double while the player is fleeing (moving directly away from the nearest hostile)".

Rulings (numbers; see Deviations D1/D2):
- Ruling: full after **100** consecutive still ticks (5 s); moving (not fleeing) drains 2 per tick (full→empty in 2.5 s); an attack or a successful cast (`interrupt()`) empties it; fleeing empties it instantly — combat-usable timing. The badgermole trial's "several minutes" (spec 3, Master gate) is a separate requirement on how long the meter is *held* full: `fullTicks()` counts consecutive ticks at full, for Plan 3D — cost if wrong: retune one constant.
- Ruling: release bonus **×1.5** (damage, size, knockback — 3B applies it); consumed by `releaseMultiplier()`, which resets the meter.
- Ruling: **still** = on the ground and moving less than 0.01 block/tick averaged over the tracker's 5-tick window (head turning is allowed — Toph listens with her feet, not her eyes).
- Ruling: **fleeing** = horizontal speed ≥ 0.1 block/tick (above sneaking, 0.065) averaged over the window, with the movement within 45° of the direction pointing directly away from the nearest threat (cos ≥ 0.7071); threat search (Task 6) = the nearest living `Enemy`, mob targeting the player, or the entity that hurt the player within the last 100 ticks, within 16 blocks — cost if wrong: retune angle/speed.
- Cost while fleeing ×**2.0** ("abilities cost double").

**Files:**
- Create: `src/main/java/com/avatarbending/core/earth/JingMeter.java`
- Test: `src/test/java/com/avatarbending/core/earth/JingMeterTest.java`

**Interfaces:**
- Consumes: nothing.
- Produces: `JingMeter` — `void tick(boolean still, boolean fleeing)`, `void interrupt()`, `float value()` in [0,1], `boolean full()`, `boolean fleeing()`, `float releaseMultiplier()`, `float costMultiplier()`; additions `int fullTicks()`, `static boolean isStill(double dx, double dy, double dz, boolean onGround)`, `static boolean isFleeing(double moveX, double moveZ, double awayX, double awayZ)` (per-tick averaged movement; away = player position minus threat position), constants `TICKS_TO_FULL=100`, `DRAIN_PER_TICK=2`, `FULL_RELEASE_MULTIPLIER=1.5f`, `FLEEING_COST_MULTIPLIER=2.0f`, `STILL_EPSILON_PER_TICK=0.01`, `FLEE_MIN_SPEED_PER_TICK=0.1`, `FLEE_COS_THRESHOLD`.

- [ ] **Step 1: Write the failing test**

`src/test/java/com/avatarbending/core/earth/JingMeterTest.java`:

```java
package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JingMeterTest {
    private static final float EPS = 1e-6f;

    private static JingMeter filled() {
        JingMeter m = new JingMeter();
        for (int i = 0; i < JingMeter.TICKS_TO_FULL; i++) m.tick(true, false);
        return m;
    }

    @Test
    void fillsAfterExactlyOneHundredStillTicks() {
        JingMeter m = new JingMeter();
        for (int i = 0; i < JingMeter.TICKS_TO_FULL - 1; i++) m.tick(true, false);
        assertFalse(m.full());
        m.tick(true, false);
        assertTrue(m.full());
        assertEquals(1f, m.value(), EPS);
    }

    @Test
    void fullTicksCountsTheHoldAndMovingResetsIt() {
        JingMeter m = filled();
        assertEquals(1, m.fullTicks());
        for (int i = 0; i < 40; i++) m.tick(true, false);
        assertEquals(41, m.fullTicks());
        m.tick(false, false);
        assertEquals(0, m.fullTicks());
        assertFalse(m.full());
    }

    @Test
    void movingDrainsTwiceAsFastAsStillnessFills() {
        JingMeter m = filled();
        m.tick(false, false);
        assertEquals(1f - 2f / JingMeter.TICKS_TO_FULL, m.value(), EPS);
        for (int i = 0; i < 100; i++) m.tick(false, false);
        assertEquals(0f, m.value(), EPS);
    }

    @Test
    void fleeingEmptiesTheMeterAndDoublesCost() {
        JingMeter m = filled();
        m.tick(false, true);
        assertEquals(0f, m.value(), EPS);
        assertTrue(m.fleeing());
        assertEquals(2.0f, m.costMultiplier(), EPS);
        m.tick(false, false);
        assertFalse(m.fleeing());
        assertEquals(1.0f, m.costMultiplier(), EPS);
    }

    @Test
    void interruptEmptiesTheMeter() {
        JingMeter m = filled();
        m.interrupt();
        assertEquals(0f, m.value(), EPS);
        assertEquals(0, m.fullTicks());
    }

    @Test
    void releaseAtFullPaysTheBonusOnceAndResets() {
        JingMeter m = filled();
        assertEquals(JingMeter.FULL_RELEASE_MULTIPLIER, m.releaseMultiplier(), EPS);
        assertEquals(0f, m.value(), EPS);
        assertEquals(1f, m.releaseMultiplier(), EPS);
    }

    @Test
    void releaseBelowFullGivesNoBonusAndKeepsProgress() {
        JingMeter m = new JingMeter();
        for (int i = 0; i < 50; i++) m.tick(true, false);
        assertEquals(1f, m.releaseMultiplier(), EPS);
        assertEquals(0.5f, m.value(), EPS);
    }

    @Test
    void fleeingMeansMovingDirectlyAwayFromTheThreat() {
        assertTrue(JingMeter.isFleeing(0, 0.25, 0, 3));                 // straight away
        double c30 = Math.cos(Math.toRadians(30)), s30 = Math.sin(Math.toRadians(30));
        assertTrue(JingMeter.isFleeing(0.25 * s30, 0.25 * c30, 0, 3));  // 30 degrees off
        double c60 = Math.cos(Math.toRadians(60)), s60 = Math.sin(Math.toRadians(60));
        assertFalse(JingMeter.isFleeing(0.25 * s60, 0.25 * c60, 0, 3)); // 60 degrees off
        assertFalse(JingMeter.isFleeing(0.25, 0, 0, 3));                // sideways
        assertFalse(JingMeter.isFleeing(0, -0.25, 0, 3));               // charging in
    }

    @Test
    void slowBackingAwayAndDegenerateInputsAreNotFleeing() {
        assertFalse(JingMeter.isFleeing(0, 0.05, 0, 3));
        assertFalse(JingMeter.isFleeing(0, 0.25, 0, 0));
    }

    @Test
    void stillMeansGroundedAndBarelyMoving() {
        assertTrue(JingMeter.isStill(0.001, 0, 0.001, true));
        assertFalse(JingMeter.isStill(0, 0, 0, false));
        assertFalse(JingMeter.isStill(0.05, 0, 0, true));
        assertFalse(JingMeter.isStill(0, 0.2, 0, true));
    }
}
```

- [ ] **Step 2: Run it and watch it fail**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests 'com.avatarbending.core.earth.JingMeterTest' --console=plain`
Expected: compilation FAIL — cannot find symbol `JingMeter`.

- [ ] **Step 3: Implement `JingMeter`**

`src/main/java/com/avatarbending/core/earth/JingMeter.java`:

```java
package com.avatarbending.core.earth;

/**
 * Neutral jing — "waiting and listening for the right moment to strike and, when that moment
 * comes, acting decisively" (earth spec 1, passives table). Integer ticks internally so "full"
 * is exact. The per-player instance lives in {@code world.earth.EarthPlayerTracker}.
 */
public final class JingMeter {
    public static final int TICKS_TO_FULL = 100;
    public static final int DRAIN_PER_TICK = 2;
    public static final float FULL_RELEASE_MULTIPLIER = 1.5f;
    public static final float FLEEING_COST_MULTIPLIER = 2.0f;
    public static final double STILL_EPSILON_PER_TICK = 0.01;
    public static final double FLEE_MIN_SPEED_PER_TICK = 0.1;
    public static final double FLEE_COS_THRESHOLD = Math.cos(Math.toRadians(45));

    private int charge;
    private int fullTicks;
    private boolean fleeing;

    /** One server tick. Fleeing empties the meter ("the earth does not respond"). */
    public void tick(boolean still, boolean fleeing) {
        this.fleeing = fleeing;
        if (fleeing) {
            charge = 0;
            fullTicks = 0;
            return;
        }
        if (still) {
            if (charge < TICKS_TO_FULL) charge++;
            if (charge >= TICKS_TO_FULL) fullTicks++;
        } else {
            charge = Math.max(0, charge - DRAIN_PER_TICK);
            fullTicks = 0;
        }
    }

    /** An attack or a cast breaks the wait. */
    public void interrupt() {
        charge = 0;
        fullTicks = 0;
    }

    public float value() { return charge / (float) TICKS_TO_FULL; }
    public boolean full() { return charge >= TICKS_TO_FULL; }
    public boolean fleeing() { return fleeing; }

    /** Consecutive ticks spent at full — the badgermole trial holds this for minutes (Plan 3D). */
    public int fullTicks() { return fullTicks; }

    /** "Acting decisively": at full Jing the released ability gets the bonus and the meter resets. */
    public float releaseMultiplier() {
        if (!full()) return 1f;
        charge = 0;
        fullTicks = 0;
        return FULL_RELEASE_MULTIPLIER;
    }

    /** "Abilities cost double while the player is fleeing." */
    public float costMultiplier() {
        return fleeing ? FLEEING_COST_MULTIPLIER : 1f;
    }

    /** Per-tick averaged displacement. */
    public static boolean isStill(double dx, double dy, double dz, boolean onGround) {
        if (!onGround) return false;
        double e = STILL_EPSILON_PER_TICK;
        return dx * dx + dy * dy + dz * dz < e * e;
    }

    /** Horizontal per-tick movement vs. the vector from the threat to the player. */
    public static boolean isFleeing(double moveX, double moveZ, double awayX, double awayZ) {
        double moveSq = moveX * moveX + moveZ * moveZ;
        if (moveSq < FLEE_MIN_SPEED_PER_TICK * FLEE_MIN_SPEED_PER_TICK) return false;
        double awaySq = awayX * awayX + awayZ * awayZ;
        if (awaySq < 1e-9) return false;
        double cos = (moveX * awayX + moveZ * awayZ) / Math.sqrt(moveSq * awaySq);
        return cos >= FLEE_COS_THRESHOLD;
    }
}
```

- [ ] **Step 4: Run the test**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests 'com.avatarbending.core.earth.JingMeterTest' --console=plain`
Expected: PASS, 10 tests.
Prove they can fail: (a) change `cos >= FLEE_COS_THRESHOLD` to `cos <= -FLEE_COS_THRESHOLD` → `fleeingMeansMovingDirectlyAwayFromTheThreat` red; (b) delete `charge = 0;` in the fleeing branch → `fleeingEmptiesTheMeterAndDoublesCost` red; (c) remove the reset in `releaseMultiplier` → `releaseAtFullPaysTheBonusOnceAndResets` red. Restore each.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/avatarbending/core/earth/JingMeter.java src/test/java/com/avatarbending/core/earth/JingMeterTest.java
git commit -m "feat(earth): neutral jing meter with stillness and fleeing rules" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 4: `EarthConfig` (P-11) and `BlockCapTable`

P-11: earth's world-edit settings live in earth's own server config `avatarbending-earth-server.toml` — `world_edits` (master spec 5.4 toggle: `permanent` default / `reverting` / `constructs_only`), `borrowedDurationTicks`, per-ability block caps, per-player journal cap (P-12 default 4096); plus P-10's spring window. Server configs load per world at server start; before that (and in pure unit tests) the getters fall back to defaults, mirroring `client/vfx/VfxConfig.get()`.

- Ruling: `borrowedDurationTicks` default **1200** (60 s), range 20–72000 — the spec gives no number — cost if wrong: config default.
- Ruling: per-ability caps are one list `abilityBlockCaps` of `"<ability path>=<cap>"` strings (e.g. `"earth_wall=64"`), because ForgeConfigSpec needs fixed keys and 3B owns the ability list; `capFor(path, dflt)` returns the configured cap or 3B's default; `0` is allowed and means "always construct-only"; entries may carry the `avatarbending:` prefix — cost if wrong: config shape.

**Files:**
- Create: `src/main/java/com/avatarbending/core/earth/BlockCapTable.java`
- Create: `src/main/java/com/avatarbending/world/earth/EarthConfig.java`
- Create: `src/main/java/com/avatarbending/gametest/earth/EarthConfigGameTests.java`
- Modify: `src/main/java/com/avatarbending/AvatarBending.java` (append one line in the constructor)
- Test: `src/test/java/com/avatarbending/core/earth/BlockCapTableTest.java`

**Interfaces:**
- Consumes: `SpringCalendar` (defaults only).
- Produces:
  - `BlockCapTable` — `static BlockCapTable parse(List<? extends String> entries)`, `static boolean isValidEntry(Object entry)`, `int capFor(String abilityPath, int dflt)`, `MAX_CAP = 4096`.
  - `EarthConfig` — `enum WorldEditMode { PERMANENT, REVERTING, CONSTRUCTS_ONLY }`; `ForgeConfigSpec` fields `WORLD_EDITS`, `BORROWED_DURATION_TICKS`, `JOURNAL_CAP_PER_PLAYER`, `SPRING_DAYS`, `YEAR_DAYS`, `ABILITY_BLOCK_CAPS`, `SPEC`; `static void register()`; getters `worldEdits()`, `borrowedDurationTicks()`, `journalCapPerPlayer()`, `springDays()`, `yearDays()`; `static int capFor(String abilityPath, int dflt)`.

- [ ] **Step 1: Write the failing test**

`src/test/java/com/avatarbending/core/earth/BlockCapTableTest.java`:

```java
package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BlockCapTableTest {
    @Test
    void configuredCapsOverrideTheAbilityDefault() {
        BlockCapTable t = BlockCapTable.parse(List.of("earth_wall=64", "rock_column=12"));
        assertEquals(64, t.capFor("earth_wall", 32));
        assertEquals(12, t.capFor("rock_column", 32));
        assertEquals(32, t.capFor("earth_wave", 32));
    }

    @Test
    void namespacedEntriesAndLookupsAreEquivalent() {
        BlockCapTable t = BlockCapTable.parse(List.of("avatarbending:earth_wall=8"));
        assertEquals(8, t.capFor("earth_wall", 32));
        assertEquals(8, t.capFor("avatarbending:earth_wall", 32));
    }

    @Test
    void malformedEntriesAreIgnoredAndCapsAreClamped() {
        BlockCapTable t = BlockCapTable.parse(List.of("earth_wall", "=5", "mire=abc", "mire=-3", "earth_wave=999999"));
        assertEquals(20, t.capFor("earth_wall", 20));
        assertEquals(20, t.capFor("mire", 20));
        assertEquals(BlockCapTable.MAX_CAP, t.capFor("earth_wave", 20));
    }

    @Test
    void zeroIsAllowedAndLaterEntriesWin() {
        BlockCapTable t = BlockCapTable.parse(List.of("earth_fists=4", "earth_fists=0"));
        assertEquals(0, t.capFor("earth_fists", 4));
    }

    @Test
    void validatorMatchesTheParser() {
        assertTrue(BlockCapTable.isValidEntry("earth_wall=64"));
        assertFalse(BlockCapTable.isValidEntry("earth_wall"));
        assertFalse(BlockCapTable.isValidEntry("mire=-3"));
        assertFalse(BlockCapTable.isValidEntry(42));
    }
}
```

- [ ] **Step 2: Run it and watch it fail**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests 'com.avatarbending.core.earth.BlockCapTableTest' --console=plain`
Expected: compilation FAIL — cannot find symbol `BlockCapTable`.

- [ ] **Step 3: Implement `BlockCapTable`**

`src/main/java/com/avatarbending/core/earth/BlockCapTable.java`:

```java
package com.avatarbending.core.earth;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Per-ability displaced-block caps (earth spec 2.2, master spec 5.4 "per-ability block caps,
 * configurable"). Entries are "path=cap"; the path may carry the "avatarbending:" prefix.
 */
public final class BlockCapTable {
    public static final int MAX_CAP = 4096;
    private static final String PREFIX = "avatarbending:";

    private final Map<String, Integer> caps;

    private BlockCapTable(Map<String, Integer> caps) {
        this.caps = caps;
    }

    public static BlockCapTable parse(List<? extends String> entries) {
        Map<String, Integer> caps = new HashMap<>();
        if (entries != null) {
            for (String e : entries) {
                Object[] parsed = parseEntry(e);
                if (parsed != null) caps.put((String) parsed[0], (Integer) parsed[1]);
            }
        }
        return new BlockCapTable(caps);
    }

    /** Used as the ForgeConfigSpec list-element validator. */
    public static boolean isValidEntry(Object entry) {
        return entry instanceof String s && parseEntry(s) != null;
    }

    public int capFor(String abilityPath, int dflt) {
        return caps.getOrDefault(strip(abilityPath), dflt);
    }

    private static Object[] parseEntry(String entry) {
        if (entry == null) return null;
        int eq = entry.indexOf('=');
        if (eq <= 0 || eq == entry.length() - 1) return null;
        String path = strip(entry.substring(0, eq).trim());
        if (!path.matches("[a-z0-9_./-]+")) return null;
        int cap;
        try {
            cap = Integer.parseInt(entry.substring(eq + 1).trim());
        } catch (NumberFormatException e) {
            return null;
        }
        if (cap < 0) return null;
        return new Object[]{path, Math.min(cap, MAX_CAP)};
    }

    private static String strip(String path) {
        return path.startsWith(PREFIX) ? path.substring(PREFIX.length()) : path;
    }
}
```

- [ ] **Step 4: Run the test**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests 'com.avatarbending.core.earth.BlockCapTableTest' --console=plain`
Expected: PASS, 5 tests. Prove failure: remove `Math.min(cap, MAX_CAP)` → `malformedEntriesAreIgnoredAndCapsAreClamped` red; restore.

- [ ] **Step 5: Implement `EarthConfig`**

`src/main/java/com/avatarbending/world/earth/EarthConfig.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.core.earth.BlockCapTable;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

import java.util.List;

/**
 * Earth's server config, file {@value #FILE_NAME} (phase ruling P-11). Holds master spec 5.4's
 * {@code world_edits} toggle for earth, the Borrowed-tier duration, the per-player journal cap
 * (P-12), per-ability block caps and the spring window (P-10). Getters fall back to defaults
 * before the server config is loaded.
 */
public final class EarthConfig {
    public enum WorldEditMode { PERMANENT, REVERTING, CONSTRUCTS_ONLY }

    public static final String FILE_NAME = "avatarbending-earth-server.toml";
    public static final int DEFAULT_BORROWED_DURATION_TICKS = 1200;
    public static final int DEFAULT_JOURNAL_CAP_PER_PLAYER = 4096;
    public static final int DEFAULT_SPRING_DAYS = 8;
    public static final int DEFAULT_YEAR_DAYS = 32;

    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.EnumValue<WorldEditMode> WORLD_EDITS = BUILDER
            .comment("PERMANENT (default): earthbending reshapes terrain for good. REVERTING: the Borrowed tier,"
                    + " edits are restored after borrowedDurationTicks, on chunk unload, dimension unload or"
                    + " server stop. CONSTRUCTS_ONLY: earth abilities never write blocks.")
            .defineEnum("world_edits", WorldEditMode.PERMANENT);

    public static final ForgeConfigSpec.IntValue BORROWED_DURATION_TICKS = BUILDER
            .comment("REVERTING mode only: ticks before a borrowed block is put back.")
            .defineInRange("borrowedDurationTicks", DEFAULT_BORROWED_DURATION_TICKS, 20, 72000);

    public static final ForgeConfigSpec.IntValue JOURNAL_CAP_PER_PLAYER = BUILDER
            .comment("Journal entries kept per player. PERMANENT: oldest entries beyond this are forgotten"
                    + " (limits /bending earth undo depth). REVERTING: at this many live entries abilities"
                    + " degrade to construct-only.")
            .defineInRange("journalCapPerPlayer", DEFAULT_JOURNAL_CAP_PER_PLAYER, 16, 1_000_000);

    public static final ForgeConfigSpec.IntValue SPRING_DAYS = BUILDER
            .comment("Spring = the first springDays of every yearDays in-game days (earthbenders gain power).")
            .defineInRange("springDays", DEFAULT_SPRING_DAYS, 0, 1000);

    public static final ForgeConfigSpec.IntValue YEAR_DAYS = BUILDER
            .comment("Length of the in-game year in days, for the spring window.")
            .defineInRange("yearDays", DEFAULT_YEAR_DAYS, 1, 1000);

    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> ABILITY_BLOCK_CAPS = BUILDER
            .comment("Per-ability displaced-block caps, entries \"<ability>=<cap>\", e.g. \"earth_wall=64\"."
                    + " 0 means that ability is always construct-only. Unlisted abilities use their own default.")
            .defineList("abilityBlockCaps", List.of(), BlockCapTable::isValidEntry);

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    private EarthConfig() {}

    /** Called once from the AvatarBending constructor. */
    public static void register() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, SPEC, FILE_NAME);
    }

    public static WorldEditMode worldEdits() { return read(WORLD_EDITS, WorldEditMode.PERMANENT); }
    public static int borrowedDurationTicks() { return read(BORROWED_DURATION_TICKS, DEFAULT_BORROWED_DURATION_TICKS); }
    public static int journalCapPerPlayer() { return read(JOURNAL_CAP_PER_PLAYER, DEFAULT_JOURNAL_CAP_PER_PLAYER); }
    public static int springDays() { return read(SPRING_DAYS, DEFAULT_SPRING_DAYS); }
    public static int yearDays() { return read(YEAR_DAYS, DEFAULT_YEAR_DAYS); }

    public static int capFor(String abilityPath, int dflt) {
        List<? extends String> entries = read(ABILITY_BLOCK_CAPS, List.of());
        return BlockCapTable.parse(entries).capFor(abilityPath, dflt);
    }

    private static <T> T read(ForgeConfigSpec.ConfigValue<T> value, T fallback) {
        try {
            T v = value.get();
            return v == null ? fallback : v;
        } catch (IllegalStateException | NullPointerException notLoadedYet) {
            return fallback;
        }
    }
}
```

- [ ] **Step 6: Register it — the one shared-file hook**

In `src/main/java/com/avatarbending/AvatarBending.java`, in the constructor, directly after the existing line
`        com.avatarbending.client.vfx.VfxConfig.register();`
append exactly one line:

```java
        com.avatarbending.world.earth.EarthConfig.register();
```

Ledger it: "Shared-file touch: AvatarBending.java +1 line (EarthConfig.register) — Task 4".

- [ ] **Step 7: GameTest that the config is registered and loaded**

`src/main/java/com/avatarbending/gametest/earth/EarthConfigGameTests.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.world.earth.EarthConfig;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthConfigGameTests {
    private EarthConfigGameTests() {}

    /** Without the AvatarBending hook the spec is never loaded and every getter silently returns
     *  its default — this is the only way to tell the difference. */
    @GameTest(template = "empty")
    public static void earthServerConfigIsRegisteredAndLoaded(GameTestHelper helper) {
        helper.assertTrue(EarthConfig.SPEC.isLoaded(),
                EarthConfig.FILE_NAME + " was not loaded: is EarthConfig.register() called from AvatarBending?");
        helper.assertTrue(EarthConfig.journalCapPerPlayer() >= 16, "journal cap below its range");
        helper.assertTrue(EarthConfig.capFor("not_an_earth_ability_3a", 7) == 7,
                "capFor must fall back to the ability default for an unlisted ability");
        helper.succeed();
    }
}
```

- [ ] **Step 8: Run unit tests and GameTests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --console=plain`
Expected: BUILD SUCCESSFUL, all tests pass.
Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`
Expected: `All <N> required tests passed :)` including `earthconfiggametests.earthserverconfigisregisteredandloaded`. Also `grep -r "avatarbending-earth-server.toml" run*/` finds the generated file under the run directory's `world/serverconfig/` (report the path).
Prove failure: comment out the AvatarBending hook line → the GameTest goes red; restore.

- [ ] **Step 9: Commit**

```bash
git add src/main/java/com/avatarbending/core/earth/BlockCapTable.java src/test/java/com/avatarbending/core/earth/BlockCapTableTest.java src/main/java/com/avatarbending/world/earth/EarthConfig.java src/main/java/com/avatarbending/gametest/earth/EarthConfigGameTests.java src/main/java/com/avatarbending/AvatarBending.java
git commit -m "feat(earth): earth server config (world_edits, journal cap, spring, block caps)" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 5: `EarthGroundSampler` and `EarthChiSampler` — reading the world

The MC side of Task 2: read the block under the feet, the boots slot, sneaking, sky/sea level, biome, spring and the ten blocks around the body, and turn them into an `EarthGround`.

Rulings:
- Ruling: ground block = `player.getOnPos()` (vanilla's supporting block, falling back to the block 0.2 below the feet); `WATER` when `isInWater()`; `AIR` when `!onGround()` — cost if wrong: none.
- Ruling: sand = `BlockTags.SAND`; wood = `PLANKS`, `LOGS`, `WOODEN_SLABS`, `WOODEN_STAIRS`, `WOODEN_TRAPDOORS`, `WOODEN_FENCES`, `WOODEN_DOORS`, `BAMBOO_BLOCKS`; wool = `WOOL`, `WOOL_CARPETS`; ice = `BlockTags.ICE`; glass = Forge `Tags.Blocks.GLASS`, `GLASS_PANES`; metal = `avatarbending:metal` or `avatarbending:platinum`; bendable = `EarthBlockTags.of(...) == BENDABLE` — cost if wrong: a surface counts as OTHER.
- Ruling: **crouch-and-palm** — `palmContact = boots worn && isShiftKeyDown() && ground is bendable to this bender (NATURAL, SAND, or METAL for a metalbender)`. Counts for chi only (user brief; canon "other body parts"), never for seismic sense or range — cost if wrong: none (one boolean).
- Ruling: **underground** = `!level.canSeeSky(feet.above())` AND feet Y below `level.getSeaLevel()` — sky alone would make every roofed house "underground"; sea level alone would make every ocean-floor ravine open to the sky "underground" — cost if wrong: small chi bonus mis-applied.
- Ruling: **stone biome** = biome in `#minecraft:is_mountain`, `#minecraft:is_badlands`, `#minecraft:is_hill`, or exactly `minecraft:stony_shore` / `minecraft:dripstone_caves` — cost if wrong: small chi bonus mis-applied.
- Ruling: **fully enclosed** = the 10 blocks bounding a standing 1×2 body — floor below the feet, block above the head, and the 4 horizontal neighbours at feet and head height — are all `metal` or `platinum`; **enclosedInPlatinum** = all 10 are `platinum`. Spec: "fully surrounded by unbendable metal on all six sides" — cost if wrong: a crawling (1-tall) player in a 1-high metal tube is not negated.

`EarthChiSampler` is the exact method the user brief names; it samples fresh on every call (cheap: ~12 block reads), so it has no dependency on the Task 6 tracker. **Hook for 3B (not in 3A):** after the 1D merge, 3B adds one branch next to 1D's fire branch in `BenderCapability.tickPlayer`: for `Element.EARTH`, every 10 ticks, `state.chi().tick(<1D's base regen per tick> * 10, com.avatarbending.world.earth.EarthChiSampler.regenMultiplier(player));`.

**Files:**
- Create: `src/main/java/com/avatarbending/world/earth/EarthGroundSampler.java`
- Create: `src/main/java/com/avatarbending/world/earth/EarthChiSampler.java`
- Create: `src/main/java/com/avatarbending/gametest/earth/EarthTestPlayers.java`
- Create: `src/main/java/com/avatarbending/gametest/earth/EarthGroundGameTests.java`

**Interfaces:**
- Consumes: `EarthBlockTags` (Task 1), `GroundKind`, `EarthGround`, `EarthChiConditions`, `SeismicFidelity`, `SpringCalendar` (Task 2), `EarthConfig.springDays()/yearDays()` (Task 4), `EarthMatter.METALBENDING_FAMILY`, `core.BenderData.of(Player)`, `BenderState.getElement()/hasLearned(String)`.
- Produces:
  - `EarthGroundSampler.sample(ServerPlayer)` → `EarthGround`; additions `static boolean isEarthbender(Player)`, `static boolean isMetalbender(Player)`.
  - `EarthChiSampler` (new, world.earth) — `static float regenMultiplier(ServerPlayer)`, `static float rangeMultiplier(ServerPlayer)`, `static boolean negated(ServerPlayer)`, `static SeismicFidelity seismic(ServerPlayer)`, `static float maxChiBonus(ServerPlayer)`.
  - Test helper `gametest.earth.EarthTestPlayers` — `earthbender(GameTestHelper, int, int, int, boolean metalbender)`, `firebender(GameTestHelper, int, int, int)`, `floor(GameTestHelper, Block)`, `cage(GameTestHelper, int, int, int, Block)`.

- [ ] **Step 1: Implement `EarthGroundSampler`**

`src/main/java/com/avatarbending/world/earth/EarthGroundSampler.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.core.earth.EarthGround;
import com.avatarbending.core.earth.EarthMatter;
import com.avatarbending.core.earth.GroundKind;
import com.avatarbending.core.earth.SpringCalendar;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.Tags;

/**
 * Reads an earthbender's footing from the world (earth spec 1 chi conditions; passives Ground
 * contact, Bare feet, Metal enclosure). Pure decisions live in core.earth; this class only asks
 * the world questions.
 */
public final class EarthGroundSampler {
    private EarthGroundSampler() {}

    public static EarthGround sample(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        boolean metalbender = isMetalbender(player);
        BlockPos groundPos = player.getOnPos();
        BlockState ground = level.getBlockState(groundPos);

        GroundKind kind = GroundKind.classify(
                player.isInWater(),
                player.onGround(),
                ground.is(BlockTags.SAND),
                EarthBlockTags.of(level, groundPos, ground) == EarthMatter.Bendability.BENDABLE,
                ground.is(EarthBlockTags.METAL) || ground.is(EarthBlockTags.PLATINUM),
                ground.is(BlockTags.ICE),
                isWood(ground),
                ground.is(BlockTags.WOOL) || ground.is(BlockTags.WOOL_CARPETS),
                ground.is(Tags.Blocks.GLASS) || ground.is(Tags.Blocks.GLASS_PANES));

        boolean bootsEmpty = player.getItemBySlot(EquipmentSlot.FEET).isEmpty();
        boolean earthUnderfoot = kind == GroundKind.NATURAL || kind == GroundKind.SAND
                || (kind == GroundKind.METAL && metalbender);
        // Canon crouch-and-palm: boots on, crouched, palm on the earth.
        boolean palmContact = !bootsEmpty && player.isShiftKeyDown() && earthUnderfoot;

        BlockPos feet = player.blockPosition();
        boolean underground = !level.canSeeSky(feet.above()) && feet.getY() < level.getSeaLevel();
        boolean spring = SpringCalendar.isSpring(level.getDayTime(), EarthConfig.springDays(), EarthConfig.yearDays());

        int metal = 0;
        int platinum = 0;
        for (BlockPos p : shell(feet)) {
            BlockState s = level.getBlockState(p);
            if (s.is(EarthBlockTags.PLATINUM)) {
                platinum++;
                metal++;
            } else if (s.is(EarthBlockTags.METAL)) {
                metal++;
            }
        }
        boolean enclosedInMetal = metal == SHELL_SIZE;
        boolean enclosedInPlatinum = platinum == SHELL_SIZE;

        return new EarthGround(kind, bootsEmpty, underground, stoneBiome(level.getBiome(feet)), spring,
                enclosedInMetal, enclosedInPlatinum, metalbender, palmContact);
    }

    public static boolean isEarthbender(Player player) {
        return BenderData.of(player).map(d -> d.state().getElement() == Element.EARTH).orElse(false);
    }

    public static boolean isMetalbender(Player player) {
        return BenderData.of(player)
                .map(d -> d.state().getElement() == Element.EARTH
                        && d.state().hasLearned(EarthMatter.METALBENDING_FAMILY))
                .orElse(false);
    }

    static final int SHELL_SIZE = 10;

    /** The ten blocks bounding a standing 1x2 body. */
    static BlockPos[] shell(BlockPos feet) {
        BlockPos head = feet.above();
        return new BlockPos[]{
                feet.below(), head.above(),
                feet.north(), feet.south(), feet.east(), feet.west(),
                head.north(), head.south(), head.east(), head.west()
        };
    }

    private static boolean isWood(BlockState s) {
        return s.is(BlockTags.PLANKS) || s.is(BlockTags.LOGS) || s.is(BlockTags.WOODEN_SLABS)
                || s.is(BlockTags.WOODEN_STAIRS) || s.is(BlockTags.WOODEN_TRAPDOORS)
                || s.is(BlockTags.WOODEN_FENCES) || s.is(BlockTags.WOODEN_DOORS)
                || s.is(BlockTags.BAMBOO_BLOCKS);
    }

    private static boolean stoneBiome(Holder<Biome> biome) {
        return biome.is(BiomeTags.IS_MOUNTAIN) || biome.is(BiomeTags.IS_BADLANDS) || biome.is(BiomeTags.IS_HILL)
                || biome.is(Biomes.STONY_SHORE) || biome.is(Biomes.DRIPSTONE_CAVES);
    }
}
```

- [ ] **Step 2: Implement `EarthChiSampler`**

`src/main/java/com/avatarbending/world/earth/EarthChiSampler.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.core.earth.EarthChiConditions;
import com.avatarbending.core.earth.SeismicFidelity;
import net.minecraft.server.level.ServerPlayer;

/**
 * What Plan 3B wires into chi regeneration and its cast hook. Not wired in 3A: Plan 1D is
 * rewriting BenderCapability's regen line; after that merge 3B adds one EARTH branch calling
 * {@link #regenMultiplier}. Negation and range scaling are likewise enforced by 3B's cast hook.
 */
public final class EarthChiSampler {
    private EarthChiSampler() {}

    public static float regenMultiplier(ServerPlayer player) {
        return EarthChiConditions.regenMultiplier(EarthGroundSampler.sample(player));
    }

    public static float rangeMultiplier(ServerPlayer player) {
        return EarthChiConditions.rangeMultiplier(EarthGroundSampler.sample(player));
    }

    /** Fully enclosed in metal (metalbenders exempt) or in platinum (no one exempt). */
    public static boolean negated(ServerPlayer player) {
        return EarthChiConditions.negated(EarthGroundSampler.sample(player));
    }

    public static SeismicFidelity seismic(ServerPlayer player) {
        return SeismicFidelity.of(EarthGroundSampler.sample(player));
    }

    public static float maxChiBonus(ServerPlayer player) {
        return EarthChiConditions.maxChiBonus(EarthGroundSampler.sample(player));
    }
}
```

- [ ] **Step 3: Shared GameTest setup**

`src/main/java/com/avatarbending/gametest/earth/EarthTestPlayers.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthMatter;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;

import java.util.UUID;

/**
 * Detached test players, built exactly like FireFistsGameTests#newDetachedServerPlayer (see that
 * class's javadoc: never placeNewPlayer, never added to the level, so nothing tries to send
 * packets over a channel-less connection). Earth code under test only reads the level around
 * the player, which works for a detached player whose level field is the test level.
 */
public final class EarthTestPlayers {
    public static final int FLOOR_X = 8;
    public static final int FLOOR_Z = 10;

    private EarthTestPlayers() {}

    public static ServerPlayer earthbender(GameTestHelper helper, int relX, int relY, int relZ, boolean metalbender) {
        ServerPlayer p = detached(helper, relX, relY, relZ);
        BenderData.of(p).ifPresent(d -> {
            BenderState s = d.state();
            s.forceElement(Element.EARTH);
            s.setTier(MasteryTier.MASTER);
            if (metalbender) s.learn(EarthMatter.METALBENDING_FAMILY, Element.EARTH, MasteryTier.MASTER);
        });
        return p;
    }

    public static ServerPlayer firebender(GameTestHelper helper, int relX, int relY, int relZ) {
        ServerPlayer p = detached(helper, relX, relY, relZ);
        BenderData.of(p).ifPresent(d -> d.state().forceElement(Element.FIRE));
        return p;
    }

    private static ServerPlayer detached(GameTestHelper helper, int relX, int relY, int relZ) {
        ServerLevel level = helper.getLevel();
        ServerPlayer p = new ServerPlayer(level.getServer(), level,
                new GameProfile(UUID.randomUUID(), "earth-test"));
        BlockPos abs = helper.absolutePos(new BlockPos(relX, relY, relZ));
        p.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, 0f, 0f);
        p.setOnGround(true);
        return p;
    }

    /** A FLOOR_X x FLOOR_Z floor at relative y = 0. */
    public static void floor(GameTestHelper helper, Block block) {
        for (int x = 0; x < FLOOR_X; x++) {
            for (int z = 0; z < FLOOR_Z; z++) {
                helper.setBlock(x, 0, z, block);
            }
        }
    }

    /** The ten-block shell around a player standing with feet at (x, y, z). */
    public static void cage(GameTestHelper helper, int x, int y, int z, Block block) {
        helper.setBlock(x, y - 1, z, block);
        helper.setBlock(x, y + 2, z, block);
        for (int dy = 0; dy <= 1; dy++) {
            helper.setBlock(x + 1, y + dy, z, block);
            helper.setBlock(x - 1, y + dy, z, block);
            helper.setBlock(x, y + dy, z + 1, block);
            helper.setBlock(x, y + dy, z - 1, block);
        }
    }
}
```

- [ ] **Step 4: Write the GameTests**

`src/main/java/com/avatarbending/gametest/earth/EarthGroundGameTests.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.EarthChiConditions;
import com.avatarbending.core.earth.EarthGround;
import com.avatarbending.core.earth.GroundKind;
import com.avatarbending.core.earth.SeismicFidelity;
import com.avatarbending.world.earth.EarthChiSampler;
import com.avatarbending.world.earth.EarthGroundSampler;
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
 * Earth spec 1 chi conditions and passives against the real world. Absolute multipliers depend
 * on the test world's biome, time (spring) and sea level, so each test compares two samples
 * taken at the same spot and asserts the difference the spec's table requires.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthGroundGameTests {
    private static final float EPS = 1e-4f;

    private EarthGroundGameTests() {}

    @GameTest(template = "empty")
    public static void bareFeetOnStoneBeatBoots(GameTestHelper helper) {
        EarthTestPlayers.floor(helper, Blocks.STONE);
        ServerPlayer p = EarthTestPlayers.earthbender(helper, 3, 1, 3, false);

        EarthGround bare = EarthGroundSampler.sample(p);
        helper.assertTrue(bare.kind() == GroundKind.NATURAL, "stone must be NATURAL, was " + bare.kind());
        helper.assertTrue(bare.barefoot(), "empty boots slot must read as barefoot");
        helper.assertTrue(SeismicFidelity.of(bare) == SeismicFidelity.FULL, "barefoot on stone must be FULL seismic");
        float bareRegen = EarthChiSampler.regenMultiplier(p);

        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
        EarthGround shod = EarthGroundSampler.sample(p);
        helper.assertTrue(!shod.barefoot() && !shod.palmContact(), "boots, standing: no skin contact");
        helper.assertTrue(EarthChiSampler.seismic(p) == SeismicFidelity.DEGRADED, "boots must degrade seismic sense");
        float shodRegen = EarthChiSampler.regenMultiplier(p);
        helper.assertTrue(Math.abs((bareRegen - shodRegen) - EarthChiConditions.BAREFOOT_BONUS) < EPS,
                "bare feet must add exactly the barefoot bonus: bare=" + bareRegen + " shod=" + shodRegen);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void crouchAndPalmRestoresChiButNotSeismicSense(GameTestHelper helper) {
        EarthTestPlayers.floor(helper, Blocks.DIRT);
        ServerPlayer p = EarthTestPlayers.earthbender(helper, 3, 1, 3, false);
        float bareRegen = EarthChiSampler.regenMultiplier(p);

        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
        p.setShiftKeyDown(true);
        EarthGround palm = EarthGroundSampler.sample(p);
        helper.assertTrue(palm.palmContact(), "boots + crouch on dirt must be palm contact");
        helper.assertTrue(Math.abs(EarthChiSampler.regenMultiplier(p) - bareRegen) < EPS,
                "palm contact must give the same chi as bare feet");
        helper.assertTrue(SeismicFidelity.of(palm) == SeismicFidelity.DEGRADED,
                "palm contact must not restore seismic sense");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sandMakesSeismicSenseFuzzy(GameTestHelper helper) {
        EarthTestPlayers.floor(helper, Blocks.SAND);
        ServerPlayer p = EarthTestPlayers.earthbender(helper, 3, 1, 3, false);
        EarthGround g = EarthGroundSampler.sample(p);
        helper.assertTrue(g.kind() == GroundKind.SAND, "sand floor must be SAND, was " + g.kind());
        SeismicFidelity f = SeismicFidelity.of(g);
        helper.assertTrue(f == SeismicFidelity.FUZZY && !f.entityDetail() && !f.heartbeat(),
                "sand must be fuzzy: no entity detail, no heartbeat");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void woodWeakensChiAndSilencesSeismicSense(GameTestHelper helper) {
        EarthTestPlayers.floor(helper, Blocks.STONE);
        ServerPlayer p = EarthTestPlayers.earthbender(helper, 3, 1, 3, false);
        float stone = EarthChiSampler.regenMultiplier(p);
        helper.setBlock(3, 0, 3, Blocks.OAK_PLANKS);
        EarthGround g = EarthGroundSampler.sample(p);
        helper.assertTrue(g.kind() == GroundKind.WOOD, "planks must be WOOD, was " + g.kind());
        helper.assertTrue(SeismicFidelity.of(g) == SeismicFidelity.NONE, "seismic sense fails on wood");
        float wood = EarthChiSampler.regenMultiplier(p);
        float expectedGap = EarthChiConditions.BENDABLE_GROUND + EarthChiConditions.BAREFOOT_BONUS
                - EarthChiConditions.REDUCED_GROUND;
        helper.assertTrue(Math.abs((stone - wood) - expectedGap) < EPS,
                "wood must cost the reduced-ground gap: stone=" + stone + " wood=" + wood);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void airborneIsHeavilyReduced(GameTestHelper helper) {
        EarthTestPlayers.floor(helper, Blocks.STONE);
        ServerPlayer p = EarthTestPlayers.earthbender(helper, 3, 1, 3, false);
        float grounded = EarthChiSampler.regenMultiplier(p);
        p.setOnGround(false);
        EarthGround g = EarthGroundSampler.sample(p);
        helper.assertTrue(g.kind() == GroundKind.AIR, "not on ground must be AIR, was " + g.kind());
        helper.assertTrue(EarthChiSampler.regenMultiplier(p) < grounded, "airborne must regenerate less");
        helper.assertTrue(EarthChiSampler.seismic(p) == SeismicFidelity.NONE, "no seismic sense in the air");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ironCageNegatesANonMetalbender(GameTestHelper helper) {
        EarthTestPlayers.floor(helper, Blocks.STONE);
        EarthTestPlayers.cage(helper, 3, 1, 3, Blocks.IRON_BLOCK);
        ServerPlayer p = EarthTestPlayers.earthbender(helper, 3, 1, 3, false);
        EarthGround g = EarthGroundSampler.sample(p);
        helper.assertTrue(g.enclosedInMetal() && !g.enclosedInPlatinum(), "iron cage must be metal, not platinum");
        helper.assertTrue(EarthChiSampler.negated(p), "a non-metalbender in an iron cage cannot bend");
        helper.assertTrue(EarthChiSampler.regenMultiplier(p) == 0f, "negated chi regen must be 0");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void metalbenderEscapesIronButNotPlatinum(GameTestHelper helper) {
        EarthTestPlayers.floor(helper, Blocks.STONE);
        EarthTestPlayers.cage(helper, 3, 1, 3, Blocks.IRON_BLOCK);
        ServerPlayer p = EarthTestPlayers.earthbender(helper, 3, 1, 3, true);
        helper.assertTrue(!EarthChiSampler.negated(p), "metalbenders are exempt from an iron cage");
        helper.assertTrue(EarthChiSampler.regenMultiplier(p) > 0f, "metalbender in iron must still regenerate");

        EarthTestPlayers.cage(helper, 3, 1, 3, Blocks.NETHERITE_BLOCK);
        EarthGround g = EarthGroundSampler.sample(p);
        helper.assertTrue(g.enclosedInPlatinum(), "netherite cage must read as platinum");
        helper.assertTrue(EarthChiSampler.negated(p), "no one bends inside platinum");
        helper.succeed();
    }
}
```

- [ ] **Step 5: Run the GameTests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`
Expected: `All <N> required tests passed :)` including the 7 `earthgroundgametests.*` tests.
Prove failure: (a) set `palmContact` to `false` unconditionally → `crouchAndPalmRestoresChiButNotSeismicSense` red; (b) change `enclosedInPlatinum = platinum == SHELL_SIZE` to `false` → `metalbenderEscapesIronButNotPlatinum` red; (c) remove the ceiling line `helper.setBlock(x, y + 2, z, block);` from `EarthTestPlayers.cage` → `ironCageNegatesANonMetalbender` red (an open-topped cage is not an enclosure). Restore all.

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/avatarbending/world/earth/EarthGroundSampler.java src/main/java/com/avatarbending/world/earth/EarthChiSampler.java src/main/java/com/avatarbending/gametest/earth/EarthTestPlayers.java src/main/java/com/avatarbending/gametest/earth/EarthGroundGameTests.java
git commit -m "feat(earth): ground sampler and chi sampler with contact, palm, sand and cage rules" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 6: `EarthPlayerTracker`, `EarthCastBus`, `EarthPersistentFlags`

The per-player runtime for the passives: every server tick each earthbender's ground is sampled and cached, and their `JingMeter` advances (still → fills, moving → drains, fleeing → empties and doubles cost). Attacks (`AttackEntityEvent`) and successful casts (`EarthCastBus.fire`, called by 3B's cast hook) interrupt the wait. State is transient, per UUID, dropped on logout, when the player stops being an earthbender, and at server stop. `EarthPersistentFlags` stores the Blind Bandit unlock (P-3) under the Forge persisted tag so it survives death and relog.

Order contract for 3B's cast hook (documented here, implemented in 3B): (1) refuse if `EarthChiSampler.negated(p)`; (2) cost × `EarthPlayerTracker.jing(p).costMultiplier()`; (3) on success read `jing(p).releaseMultiplier()` (bonus + reset) and apply it to damage/size/knockback; (4) `EarthCastBus.fire(p, abilityId)`.

**Files:**
- Create: `src/main/java/com/avatarbending/world/earth/EarthPlayerTracker.java`
- Create: `src/main/java/com/avatarbending/world/earth/EarthCastBus.java`
- Create: `src/main/java/com/avatarbending/world/earth/EarthPersistentFlags.java`
- Create: `src/main/java/com/avatarbending/gametest/earth/EarthTrackerGameTests.java`

**Interfaces:**
- Consumes: `JingMeter` (Task 3), `EarthGround` (Task 2), `EarthGroundSampler.sample/isEarthbender` (Task 5), `EarthTestPlayers` (Task 5).
- Produces:
  - `EarthPlayerTracker` — `@SubscribeEvent onPlayerTick(TickEvent.PlayerTickEvent)`; `static JingMeter jing(ServerPlayer)`; `static EarthGround ground(ServerPlayer)`; additions `static void tickPlayer(ServerPlayer)` (what the event calls; GameTests call it directly), `onLogout`, `onAttack`, `onServerStopped`, `static void onEarthCast(ServerPlayer, String)`, constants `WINDOW=5`, `THREAT_RADIUS=16.0`, `RECENT_ATTACKER_TICKS=100`.
  - `EarthCastBus` — `static void addListener(BiConsumer<ServerPlayer,String>)`, `static void fire(ServerPlayer caster, String abilityId)`.
  - `EarthPersistentFlags` — `KEY = "avatarbending_earth"`; `static boolean blindBandit(Player)`, `static void setBlindBandit(Player, boolean)`; additions `static boolean flag(Player, String)`, `static void setFlag(Player, String, boolean)`.

- [ ] **Step 1: Implement `EarthCastBus`**

`src/main/java/com/avatarbending/world/earth/EarthCastBus.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;

/**
 * "A successful earth cast happened." Plan 3B's cast hook calls {@link #fire} once per successful
 * cast. The neutral-jing interrupt is seeded here as the first listener, so it is wired without
 * any registration hook and before any cast can happen.
 */
public final class EarthCastBus {
    private static final List<BiConsumer<ServerPlayer, String>> LISTENERS = new CopyOnWriteArrayList<>();

    static {
        LISTENERS.add(EarthPlayerTracker::onEarthCast);
    }

    private EarthCastBus() {}

    public static void addListener(BiConsumer<ServerPlayer, String> listener) {
        LISTENERS.add(Objects.requireNonNull(listener, "listener"));
    }

    public static void fire(ServerPlayer caster, String abilityId) {
        for (BiConsumer<ServerPlayer, String> l : LISTENERS) {
            try {
                l.accept(caster, abilityId);
            } catch (RuntimeException e) {
                AvatarBending.LOGGER.error("Earth cast listener failed for {} cast by {}", abilityId,
                        caster.getGameProfile().getName(), e);
            }
        }
    }
}
```

- [ ] **Step 2: Implement `EarthPlayerTracker`**

`src/main/java/com/avatarbending/world/earth/EarthPlayerTracker.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.EarthGround;
import com.avatarbending.core.earth.JingMeter;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Transient per-earthbender state: the cached ground sample and the neutral-jing meter (earth
 * spec passives Ground contact, Neutral jing). Its own PlayerTickEvent subscriber, independent of
 * BenderCapability's tick (which Plan 1D is rewriting). Server thread only.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class EarthPlayerTracker {
    public static final int WINDOW = 5;
    public static final double THREAT_RADIUS = 16.0;
    public static final int RECENT_ATTACKER_TICKS = 100;

    private static final Map<UUID, State> STATES = new HashMap<>();

    private static final class State {
        final JingMeter jing = new JingMeter();
        final ArrayDeque<Vec3> positions = new ArrayDeque<>();
        EarthGround ground;
    }

    private EarthPlayerTracker() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer player)) return;
        tickPlayer(player);
    }

    /** One tick of bookkeeping for one player. */
    public static void tickPlayer(ServerPlayer player) {
        if (!EarthGroundSampler.isEarthbender(player)) {
            STATES.remove(player.getUUID());
            return;
        }
        State s = state(player);
        s.ground = EarthGroundSampler.sample(player);

        Vec3 now = player.position();
        s.positions.addLast(now);
        while (s.positions.size() > WINDOW + 1) s.positions.removeFirst();
        int span = s.positions.size() - 1;
        if (span == 0) {
            s.jing.tick(false, false);
            return;
        }
        Vec3 oldest = s.positions.peekFirst();
        double dx = (now.x - oldest.x) / span;
        double dy = (now.y - oldest.y) / span;
        double dz = (now.z - oldest.z) / span;

        boolean still = JingMeter.isStill(dx, dy, dz, player.onGround());
        boolean fleeing = false;
        if (!still) {
            LivingEntity threat = nearestThreat(player);
            if (threat != null) {
                fleeing = JingMeter.isFleeing(dx, dz, player.getX() - threat.getX(), player.getZ() - threat.getZ());
            }
        }
        s.jing.tick(still, fleeing);
    }

    public static JingMeter jing(ServerPlayer player) {
        return state(player).jing;
    }

    /** Last per-tick sample, or a fresh one if this player has not been ticked yet. */
    public static EarthGround ground(ServerPlayer player) {
        State s = STATES.get(player.getUUID());
        return s != null && s.ground != null ? s.ground : EarthGroundSampler.sample(player);
    }

    /** EarthCastBus listener: a cast is "acting decisively" and ends the wait. */
    static void onEarthCast(ServerPlayer player, String abilityId) {
        State s = STATES.get(player.getUUID());
        if (s != null) s.jing.interrupt();
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        State s = STATES.get(player.getUUID());
        if (s != null) s.jing.interrupt();
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        STATES.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        STATES.clear();
    }

    private static State state(ServerPlayer player) {
        return STATES.computeIfAbsent(player.getUUID(), id -> new State());
    }

    /** Nearest living Enemy, mob targeting this player, or recent attacker within 16 blocks. */
    private static LivingEntity nearestThreat(ServerPlayer player) {
        LivingEntity attacker = player.getLastHurtByMob();
        boolean recent = attacker != null
                && player.tickCount - player.getLastHurtByMobTimestamp() <= RECENT_ATTACKER_TICKS;
        AABB box = player.getBoundingBox().inflate(THREAT_RADIUS);
        List<LivingEntity> candidates = player.serverLevel().getEntitiesOfClass(LivingEntity.class, box,
                e -> e != player && e.isAlive()
                        && (e instanceof Enemy
                        || (e instanceof Mob mob && mob.getTarget() == player)
                        || (recent && e == attacker)));
        LivingEntity best = null;
        double bestSq = THREAT_RADIUS * THREAT_RADIUS;
        for (LivingEntity e : candidates) {
            double d = e.distanceToSqr(player);
            if (d <= bestSq) {
                bestSq = d;
                best = e;
            }
        }
        return best;
    }
}
```

- [ ] **Step 3: Implement `EarthPersistentFlags`**

`src/main/java/com/avatarbending/world/earth/EarthPersistentFlags.java`:

```java
package com.avatarbending.world.earth;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

/**
 * Earth flags that must survive death and relog, stored under
 * {@code getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound("avatarbending_earth")}
 * (Forge copies the persisted tag across ServerPlayer.restoreFrom). The Blind Bandit flag is the
 * P-3 unlock set by the badgermole trial (Plan 3D) and read by a later animation follow-up.
 */
public final class EarthPersistentFlags {
    public static final String KEY = "avatarbending_earth";
    public static final String BLIND_BANDIT = "blind_bandit";

    private EarthPersistentFlags() {}

    public static boolean blindBandit(Player player) {
        return flag(player, BLIND_BANDIT);
    }

    public static void setBlindBandit(Player player, boolean value) {
        setFlag(player, BLIND_BANDIT, value);
    }

    public static boolean flag(Player player, String name) {
        return earth(player).getBoolean(name);
    }

    public static void setFlag(Player player, String name, boolean value) {
        CompoundTag root = player.getPersistentData();
        // getCompound returns a detached empty tag when the key is absent: write every level back.
        CompoundTag persisted = root.getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag earth = persisted.getCompound(KEY);
        earth.putBoolean(name, value);
        persisted.put(KEY, earth);
        root.put(Player.PERSISTED_NBT_TAG, persisted);
    }

    private static CompoundTag earth(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(KEY);
    }
}
```

- [ ] **Step 4: Write the GameTests**

`src/main/java/com/avatarbending/gametest/earth/EarthTrackerGameTests.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.GroundKind;
import com.avatarbending.core.earth.JingMeter;
import com.avatarbending.world.earth.EarthCastBus;
import com.avatarbending.world.earth.EarthPersistentFlags;
import com.avatarbending.world.earth.EarthPlayerTracker;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/**
 * Neutral jing and the tracker, driven through EarthPlayerTracker.tickPlayer — the exact method
 * the PlayerTickEvent subscriber calls. Detached players are not in the level's player list, so
 * vanilla never ticks them; each call here is one simulated server tick.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthTrackerGameTests {
    private EarthTrackerGameTests() {}

    private static void fill(ServerPlayer p) {
        for (int i = 0; i < JingMeter.TICKS_TO_FULL + 2; i++) EarthPlayerTracker.tickPlayer(p);
    }

    @GameTest(template = "empty")
    public static void standingStillFillsJingAndCachesGround(GameTestHelper helper) {
        EarthTestPlayers.floor(helper, Blocks.STONE);
        ServerPlayer p = EarthTestPlayers.earthbender(helper, 3, 1, 3, false);
        fill(p);
        helper.assertTrue(EarthPlayerTracker.jing(p).full(), "100+ still ticks must fill Jing, value="
                + EarthPlayerTracker.jing(p).value());
        helper.assertTrue(EarthPlayerTracker.ground(p).kind() == GroundKind.NATURAL, "ground must be cached");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fleeingFromAHostileDrainsJingAndDoublesCost(GameTestHelper helper) {
        EarthTestPlayers.floor(helper, Blocks.STONE);
        helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 1, 1));
        ServerPlayer p = EarthTestPlayers.earthbender(helper, 3, 1, 3, false);
        fill(p);
        double x = p.getX(), y = p.getY(), z = p.getZ();

        for (int i = 1; i <= 6; i++) {           // straight away from the zombie (+z)
            p.moveTo(x, y, z + 0.25 * i, 0f, 0f);
            EarthPlayerTracker.tickPlayer(p);
        }
        JingMeter jing = EarthPlayerTracker.jing(p);
        helper.assertTrue(jing.fleeing(), "running straight away from a zombie is fleeing");
        helper.assertTrue(jing.value() == 0f, "fleeing must drain Jing to zero, was " + jing.value());
        helper.assertTrue(jing.costMultiplier() == JingMeter.FLEEING_COST_MULTIPLIER, "fleeing doubles cost");

        double z2 = z + 1.5;
        for (int i = 1; i <= 6; i++) {           // sideways: not fleeing
            p.moveTo(x + 0.25 * i, y, z2, 0f, 0f);
            EarthPlayerTracker.tickPlayer(p);
        }
        helper.assertTrue(!jing.fleeing() && jing.costMultiplier() == 1f, "strafing is not fleeing");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void attackingInterruptsJing(GameTestHelper helper) {
        EarthTestPlayers.floor(helper, Blocks.STONE);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(6, 1, 6));
        ServerPlayer p = EarthTestPlayers.earthbender(helper, 3, 1, 3, false);
        fill(p);
        MinecraftForge.EVENT_BUS.post(new AttackEntityEvent(p, zombie)); // real bus -> real subscriber
        helper.assertTrue(EarthPlayerTracker.jing(p).value() == 0f, "an attack must empty the Jing meter");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aSuccessfulCastInterruptsJing(GameTestHelper helper) {
        EarthTestPlayers.floor(helper, Blocks.STONE);
        ServerPlayer p = EarthTestPlayers.earthbender(helper, 3, 1, 3, false);
        fill(p);
        EarthCastBus.fire(p, "avatarbending:earth_fists");
        helper.assertTrue(EarthPlayerTracker.jing(p).value() == 0f, "a cast must empty the Jing meter");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void logoutAndNonEarthbendersDropState(GameTestHelper helper) {
        EarthTestPlayers.floor(helper, Blocks.STONE);
        ServerPlayer p = EarthTestPlayers.earthbender(helper, 3, 1, 3, false);
        fill(p);
        // Called directly rather than posted: posting a logout event would also reach every other
        // mod's logout listener for a player that never logged in.
        EarthPlayerTracker.onLogout(new PlayerEvent.PlayerLoggedOutEvent(p));
        helper.assertTrue(EarthPlayerTracker.jing(p).value() == 0f, "logout must clear tracker state");

        ServerPlayer fire = EarthTestPlayers.firebender(helper, 5, 1, 5);
        fill(fire);
        helper.assertTrue(EarthPlayerTracker.jing(fire).value() == 0f, "non-earthbenders are not tracked");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blindBanditFlagSurvivesSaveAndLoad(GameTestHelper helper) {
        ServerPlayer p = EarthTestPlayers.earthbender(helper, 3, 1, 3, false);
        helper.assertTrue(!EarthPersistentFlags.blindBandit(p), "flag must default to false");
        EarthPersistentFlags.setBlindBandit(p, true);
        CompoundTag saved = p.saveWithoutId(new CompoundTag());

        var level = helper.getLevel();
        ServerPlayer reloaded = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "earth-test"));
        reloaded.load(saved);
        helper.assertTrue(EarthPersistentFlags.blindBandit(reloaded), "Blind Bandit flag must persist through NBT");
        helper.succeed();
    }
}
```

- [ ] **Step 5: Run the GameTests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`
Expected: `All <N> required tests passed :)` including the 6 `earthtrackergametests.*` tests.
Prove failure: (a) remove the `@SubscribeEvent` on `onAttack` → `attackingInterruptsJing` red; (b) delete the `static { LISTENERS.add(...) }` block in `EarthCastBus` → `aSuccessfulCastInterruptsJing` red; (c) in `setFlag` remove `root.put(Player.PERSISTED_NBT_TAG, persisted);` → `blindBanditFlagSurvivesSaveAndLoad` red; (d) swap the away vector sign in `tickPlayer` (`threat.getX() - player.getX()`) → `fleeingFromAHostileDrainsJingAndDoublesCost` red. Restore all.

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/avatarbending/world/earth/EarthPlayerTracker.java src/main/java/com/avatarbending/world/earth/EarthCastBus.java src/main/java/com/avatarbending/world/earth/EarthPersistentFlags.java src/main/java/com/avatarbending/gametest/earth/EarthTrackerGameTests.java
git commit -m "feat(earth): player tracker with neutral jing, cast bus and persistent flags" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 7: `EditJournalModel` — the pure journal

Earth spec 2.2: "Every world change is written through one server-side service ... The journal record is `(BlockPos, oldState, oldBlockEntityNbt, newState, expiryTick, ownerUUID, abilityId)`." Under Permanent the journal serves crash safety and admin undo; under Borrowed, restoration fires on expiry, chunk unload, dimension unload and shutdown; "an in-flight, partially applied edit completes or rolls back on next boot"; a per-player cap on live entries degrades abilities to construct-only. P-12 fixes the shape: operation groups, per-player ring cap (default 4096) with oldest-first eviction under Permanent, undo, reverting expiry, rollback of incomplete ops on load.

This task is the pure bookkeeping, generic over the payload `P` (Task 8 uses `P = Snapshot(oldState, oldBeNbt, newState)`); positions and chunks are opaque `long` keys computed by the MC side.

Rulings:
- Ruling: expiry, owner and ability id are stored per **operation** (all blocks of one cast share them); each entry is (pos, chunk, payload). Equivalent to the spec's per-entry record — cost if wrong: none.
- Ruling: **eviction** (Permanent only) happens when a record pushes the owner's entry count over the cap: whole oldest *completed, permanent* operations of that owner are forgotten until under the cap; the operation in progress and reverting operations are never evicted (evicting a reverting op would strand a borrowed edit for ever). Overshoot is bounded by one operation's per-ability cap — cost if wrong: undo depth.
- Ruling: `liveEntries` counts entries of reverting operations only; under Permanent the live cap never triggers ("no degradation", P-12).
- Ruling: undo takes an owner's newest `count` operations (complete or not), newest first; restore order inside an operation is newest entry first, so an operation that touched one position twice unwinds correctly.
- Ruling: boot recovery takes every **incomplete** operation (roll back, never "complete" — completing needs the ability, which is gone) and every **reverting** operation still in the journal (a clean stop would have restored them, so they are crash leftovers). Completed permanent operations stay.

**Files:**
- Create: `src/main/java/com/avatarbending/core/earth/EditJournalModel.java`
- Test: `src/test/java/com/avatarbending/core/earth/EditJournalModelTest.java`

**Interfaces:**
- Consumes: nothing.
- Produces: `EditJournalModel<P>` — `NEVER = -1L`; `record Entry<P>(long pos, long chunk, P payload)`; `static final class Op<P>` with `id()`, `owner()`, `abilityId()`, `expiryTick()`, `complete()`, `reverting()`, `entries()`, `restoreOrder()`; `long begin(UUID owner, String abilityId, long expiryTick)`; `boolean record(long opId, long pos, long chunk, P payload, int capPerPlayer)`; `void end(long opId)`; `List<Op<P>> takeNewest(UUID owner, int count)`; `List<Op<P>> takeExpired(long now)`; `List<Op<P>> takeAllReverting()`; `List<Op<P>> takeForRecovery()`; `List<Entry<P>> takeRevertingInChunk(long chunk)`; `Set<Long> revertingChunks()`; `int entries(UUID)`, `int liveEntries(UUID)`, `int opCount()`; `List<Op<P>> ops()` (oldest first); `long nextId()`; `void restore(long id, UUID owner, String abilityId, long expiryTick, boolean complete, List<Entry<P>> entries)`; `void restoreNextId(long nextId)`.

- [ ] **Step 1: Write the failing test**

`src/test/java/com/avatarbending/core/earth/EditJournalModelTest.java`:

```java
package com.avatarbending.core.earth;

import com.avatarbending.core.earth.EditJournalModel.Entry;
import com.avatarbending.core.earth.EditJournalModel.Op;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static com.avatarbending.core.earth.EditJournalModel.NEVER;
import static org.junit.jupiter.api.Assertions.*;

class EditJournalModelTest {
    private static final UUID ALICE = new UUID(0L, 1L);
    private static final UUID BOB = new UUID(0L, 2L);
    private static final long CHUNK_A = 10L;
    private static final long CHUNK_B = 20L;
    private static final int BIG = 1000;

    private static EditJournalModel<String> model() {
        return new EditJournalModel<>();
    }

    private static long op(EditJournalModel<String> m, UUID owner, long expiry, int cap, String... payloads) {
        long id = m.begin(owner, "avatarbending:earth_wall", expiry);
        for (int i = 0; i < payloads.length; i++) m.record(id, i, CHUNK_A, payloads[i], cap);
        m.end(id);
        return id;
    }

    @Test
    void recordAndEndKeepTheOperation() {
        EditJournalModel<String> m = model();
        op(m, ALICE, NEVER, BIG, "a", "b");
        assertEquals(1, m.opCount());
        assertEquals(2, m.entries(ALICE));
        assertEquals(0, m.liveEntries(ALICE));
    }

    @Test
    void endingAnEmptyOperationDiscardsIt() {
        EditJournalModel<String> m = model();
        m.end(m.begin(ALICE, "avatarbending:earth_wall", NEVER));
        assertEquals(0, m.opCount());
    }

    @Test
    void recordIntoAFinishedOrUnknownOperationIsRejected() {
        EditJournalModel<String> m = model();
        long id = op(m, ALICE, NEVER, BIG, "a");
        assertFalse(m.record(id, 5, CHUNK_A, "late", BIG));
        assertFalse(m.record(999L, 5, CHUNK_A, "ghost", BIG));
        assertEquals(1, m.entries(ALICE));
    }

    @Test
    void permanentJournalForgetsOldestOperationsPastTheCap() {
        EditJournalModel<String> m = model();
        long first = op(m, ALICE, NEVER, 3, "a", "b");
        long second = op(m, ALICE, NEVER, 3, "c", "d");
        assertEquals(2, m.entries(ALICE));
        assertEquals(1, m.opCount());
        assertEquals(second, m.ops().get(0).id());
        assertNotEquals(first, m.ops().get(0).id());
    }

    @Test
    void evictionNeverTouchesTheOperationInProgress() {
        EditJournalModel<String> m = model();
        op(m, ALICE, NEVER, 2, "a", "b", "c", "d", "e");
        assertEquals(5, m.entries(ALICE));
    }

    @Test
    void evictionNeverTouchesRevertingOperations() {
        EditJournalModel<String> m = model();
        op(m, ALICE, 100L, 1, "a", "b");
        op(m, ALICE, NEVER, 1, "c");
        assertEquals(3, m.entries(ALICE));
        assertEquals(2, m.liveEntries(ALICE));
    }

    @Test
    void evictionIsPerPlayer() {
        EditJournalModel<String> m = model();
        op(m, ALICE, NEVER, 2, "a", "b");
        op(m, BOB, NEVER, 2, "c", "d");
        op(m, BOB, NEVER, 2, "e");
        assertEquals(2, m.entries(ALICE));
        assertEquals(1, m.entries(BOB));
    }

    @Test
    void takeNewestReturnsOnlyThatOwnersNewestOperationsNewestFirst() {
        EditJournalModel<String> m = model();
        long a1 = op(m, ALICE, NEVER, BIG, "a1");
        op(m, BOB, NEVER, BIG, "b1");
        long a2 = op(m, ALICE, NEVER, BIG, "a2");
        long a3 = op(m, ALICE, NEVER, BIG, "a3");
        List<Op<String>> taken = m.takeNewest(ALICE, 2);
        assertEquals(List.of(a3, a2), taken.stream().map(Op::id).toList());
        assertEquals(1, m.entries(ALICE));
        assertEquals(a1, m.ops().get(0).id());
        assertEquals(1, m.entries(BOB));
    }

    @Test
    void restoreOrderIsNewestEntryFirst() {
        EditJournalModel<String> m = model();
        op(m, ALICE, NEVER, BIG, "first", "second", "third");
        List<String> order = m.ops().get(0).restoreOrder().stream().map(Entry::payload).toList();
        assertEquals(List.of("third", "second", "first"), order);
    }

    @Test
    void takeExpiredReturnsOnlyFinishedRevertingOperationsThatAreDue() {
        EditJournalModel<String> m = model();
        op(m, ALICE, NEVER, BIG, "permanent");
        long due = op(m, ALICE, 50L, BIG, "due");
        op(m, ALICE, 200L, BIG, "later");
        long inFlight = m.begin(ALICE, "avatarbending:earth_wave", 50L);
        m.record(inFlight, 9, CHUNK_A, "in-flight", BIG);
        List<Op<String>> expired = m.takeExpired(100L);
        assertEquals(List.of(due), expired.stream().map(Op::id).toList());
        assertEquals(3, m.opCount());
    }

    @Test
    void takeRevertingInChunkRemovesOnlyThatChunksRevertingEntriesNewestFirst() {
        EditJournalModel<String> m = model();
        long rev = m.begin(ALICE, "avatarbending:earth_wall", 500L);
        m.record(rev, 1, CHUNK_A, "a1", BIG);
        m.record(rev, 2, CHUNK_B, "b1", BIG);
        m.record(rev, 3, CHUNK_A, "a2", BIG);
        m.end(rev);
        long perm = m.begin(ALICE, "avatarbending:rock_column", NEVER);
        m.record(perm, 4, CHUNK_A, "p1", BIG);
        m.end(perm);

        assertEquals(Set.of(CHUNK_A, CHUNK_B), m.revertingChunks());
        List<Entry<String>> taken = m.takeRevertingInChunk(CHUNK_A);
        assertEquals(List.of("a2", "a1"), taken.stream().map(Entry::payload).toList());
        assertEquals(1, m.liveEntries(ALICE));
        assertEquals(2, m.entries(ALICE));
        assertEquals(Set.of(CHUNK_B), m.revertingChunks());
    }

    @Test
    void recoveryTakesIncompleteAndRevertingButLeavesFinishedPermanentEdits() {
        EditJournalModel<String> m = model();
        long done = op(m, ALICE, NEVER, BIG, "done");
        long borrowed = op(m, ALICE, 9999L, BIG, "borrowed");
        long half = m.begin(ALICE, "avatarbending:earth_wave", NEVER);
        m.record(half, 7, CHUNK_A, "half", BIG);
        List<Long> recovered = m.takeForRecovery().stream().map(Op::id).toList();
        assertEquals(List.of(half, borrowed), recovered);
        assertEquals(List.of(done), m.ops().stream().map(Op::id).toList());
    }

    @Test
    void restoredOperationsKeepIdsMonotonicAndCounts() {
        EditJournalModel<String> m = model();
        m.restore(7L, ALICE, "avatarbending:earth_wall", NEVER, true, List.of(new Entry<>(1L, CHUNK_A, "a")));
        m.restoreNextId(5L);
        long next = m.begin(BOB, "avatarbending:earth_wall", NEVER);
        assertTrue(next > 7L, "ids must never be reused after a load, got " + next);
        assertEquals(1, m.entries(ALICE));
    }
}
```

- [ ] **Step 2: Run it and watch it fail**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests 'com.avatarbending.core.earth.EditJournalModelTest' --console=plain`
Expected: compilation FAIL — cannot find symbol `EditJournalModel`.

- [ ] **Step 3: Implement `EditJournalModel`**

`src/main/java/com/avatarbending/core/earth/EditJournalModel.java`:

```java
package com.avatarbending.core.earth;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The earth edit journal's bookkeeping (earth spec 2.2, phase ruling P-12), with no Minecraft
 * types: operations (one per cast) group entries; each entry is an opaque position key, chunk
 * key and payload. Insertion order of {@link #ops} is age order. Not thread-safe: server thread.
 */
public final class EditJournalModel<P> {
    /** Expiry of a permanent operation: it is never restored by time, unload or shutdown. */
    public static final long NEVER = -1L;

    public record Entry<P>(long pos, long chunk, P payload) {}

    public static final class Op<P> {
        private final long id;
        private final UUID owner;
        private final String abilityId;
        private final long expiryTick;
        private boolean complete;
        private final List<Entry<P>> entries = new ArrayList<>();

        Op(long id, UUID owner, String abilityId, long expiryTick, boolean complete) {
            this.id = id;
            this.owner = owner;
            this.abilityId = abilityId;
            this.expiryTick = expiryTick < 0 ? NEVER : expiryTick;
            this.complete = complete;
        }

        public long id() { return id; }
        public UUID owner() { return owner; }
        public String abilityId() { return abilityId; }
        public long expiryTick() { return expiryTick; }
        public boolean complete() { return complete; }
        public boolean reverting() { return expiryTick != NEVER; }
        public List<Entry<P>> entries() { return Collections.unmodifiableList(entries); }

        /** Newest entry first — the order an operation must be unwound in. */
        public List<Entry<P>> restoreOrder() {
            List<Entry<P>> r = new ArrayList<>(entries);
            Collections.reverse(r);
            return r;
        }
    }

    private final LinkedHashMap<Long, Op<P>> ops = new LinkedHashMap<>();
    private final Map<UUID, Integer> entryCounts = new HashMap<>();
    private final Map<UUID, Integer> liveCounts = new HashMap<>();
    private long nextId = 1L;

    public long begin(UUID owner, String abilityId, long expiryTick) {
        long id = nextId++;
        ops.put(id, new Op<>(id, owner, abilityId, expiryTick, false));
        return id;
    }

    /** Adds an entry to an open operation; false if the operation is unknown or already ended. */
    public boolean record(long opId, long pos, long chunk, P payload, int capPerPlayer) {
        Op<P> op = ops.get(opId);
        if (op == null || op.complete) return false;
        op.entries.add(new Entry<>(pos, chunk, payload));
        adjust(op, 1);
        evictPermanent(op.owner, Math.max(0, capPerPlayer), opId);
        return true;
    }

    public void end(long opId) {
        Op<P> op = ops.get(opId);
        if (op == null) return;
        op.complete = true;
        if (op.entries.isEmpty()) ops.remove(opId);
    }

    public List<Op<P>> takeNewest(UUID owner, int count) {
        List<Op<P>> taken = new ArrayList<>();
        if (count <= 0) return taken;
        for (Op<P> op : newestFirst()) {
            if (taken.size() >= count) break;
            if (op.owner.equals(owner)) taken.add(op);
        }
        taken.forEach(this::remove);
        return taken;
    }

    public List<Op<P>> takeExpired(long now) {
        return select(op -> op.complete && op.reverting() && op.expiryTick <= now);
    }

    public List<Op<P>> takeAllReverting() {
        return select(Op::reverting);
    }

    public List<Op<P>> takeForRecovery() {
        return select(op -> !op.complete || op.reverting());
    }

    /** Removes and returns (newest first) every reverting entry in one chunk. */
    public List<Entry<P>> takeRevertingInChunk(long chunk) {
        List<Entry<P>> taken = new ArrayList<>();
        for (Op<P> op : newestFirst()) {
            if (!op.reverting()) continue;
            for (int i = op.entries.size() - 1; i >= 0; i--) {
                Entry<P> e = op.entries.get(i);
                if (e.chunk() == chunk) {
                    taken.add(e);
                    op.entries.remove(i);
                    adjust(op, -1);
                }
            }
            if (op.complete && op.entries.isEmpty()) ops.remove(op.id);
        }
        return taken;
    }

    public Set<Long> revertingChunks() {
        Set<Long> chunks = new LinkedHashSet<>();
        for (Op<P> op : ops.values()) {
            if (!op.reverting()) continue;
            for (Entry<P> e : op.entries) chunks.add(e.chunk());
        }
        return chunks;
    }

    public int entries(UUID owner) { return entryCounts.getOrDefault(owner, 0); }
    public int liveEntries(UUID owner) { return liveCounts.getOrDefault(owner, 0); }
    public int opCount() { return ops.size(); }

    /** Oldest first, for serialization. */
    public List<Op<P>> ops() { return List.copyOf(ops.values()); }

    public long nextId() { return nextId; }

    /** Load path: re-inserts an operation exactly as saved. */
    public void restore(long id, UUID owner, String abilityId, long expiryTick, boolean complete,
                        List<Entry<P>> entries) {
        Op<P> op = new Op<>(id, owner, abilityId, expiryTick, complete);
        op.entries.addAll(entries);
        ops.put(id, op);
        adjust(op, op.entries.size());
        nextId = Math.max(nextId, id + 1);
    }

    public void restoreNextId(long saved) {
        nextId = Math.max(nextId, saved);
    }

    private void evictPermanent(UUID owner, int cap, long protectedOp) {
        if (entries(owner) <= cap) return;
        Iterator<Op<P>> it = ops.values().iterator();
        while (it.hasNext() && entries(owner) > cap) {
            Op<P> op = it.next();
            if (!op.owner.equals(owner) || op.id == protectedOp || !op.complete || op.reverting()) continue;
            it.remove();
            adjust(op, -op.entries.size());
        }
    }

    private void adjust(Op<P> op, int delta) {
        bump(entryCounts, op.owner, delta);
        if (op.reverting()) bump(liveCounts, op.owner, delta);
    }

    private static void bump(Map<UUID, Integer> counts, UUID owner, int delta) {
        counts.compute(owner, (k, v) -> {
            int n = (v == null ? 0 : v) + delta;
            return n <= 0 ? null : n;
        });
    }

    private void remove(Op<P> op) {
        ops.remove(op.id);
        adjust(op, -op.entries.size());
    }

    private List<Op<P>> newestFirst() {
        List<Op<P>> l = new ArrayList<>(ops.values());
        Collections.reverse(l);
        return l;
    }

    private List<Op<P>> select(Predicate<Op<P>> which) {
        List<Op<P>> taken = new ArrayList<>();
        for (Op<P> op : newestFirst()) if (which.test(op)) taken.add(op);
        taken.forEach(this::remove);
        return taken;
    }
}
```

- [ ] **Step 4: Run the test**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests 'com.avatarbending.core.earth.*' --console=plain`
Expected: PASS — EditJournalModelTest 13 plus every earlier core.earth test; `EarthPurityTest` still green.
Prove failure: (a) remove `op.reverting()` from the eviction skip condition → `evictionNeverTouchesRevertingOperations` red; (b) drop `op.id == protectedOp ||` → `evictionNeverTouchesTheOperationInProgress` red; (c) change `takeForRecovery` to `select(op -> !op.complete)` → `recoveryTakesIncomplete...` red. Restore each.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/avatarbending/core/earth/EditJournalModel.java src/test/java/com/avatarbending/core/earth/EditJournalModelTest.java
git commit -m "feat(earth): pure edit journal model with operation groups, caps and recovery" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 8: `EarthEditJournal` (SavedData) and `EarthJournalEvents`

The Minecraft side of the journal. One `EarthEditJournal` per dimension, stored in that level's `DimensionDataStorage` under `avatarbending_earth_journal`. 3B's `EarthWorldEdit` calls `beginOperation` → (for each block it actually changed, right after the change) `record` → `endOperation`. All of that happens on the server thread inside one tick, and SavedData is only written between ticks, so an operation is only ever saved "incomplete" if it spans ticks (Earth Wave, tunneling) — exactly the case spec 2.2's rollback exists for.

Restoration rules (spec 2.2 "state-and-NBT exact", "borrowed blocks never drop items"):
- Ruling: **stale positions are skipped** — an entry is restored only if the block there is still exactly the `newState` the edit left (`BlockState` identity) and there is no block entity there now. If anyone changed it since (a player built into the tunnel, water flowed in, a chest was placed), the entry is dropped and the world is left alone — cost if wrong: a borrowed edit occasionally does not revert where someone built over it.
- Ruling: **no neighbour updates while restoring** — `setBlock(pos, oldState, UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE)` (flags 2|16). Vanilla strips `UPDATE_SUPPRESS_DROPS` before neighbour shape updates (`flags & -34`), so the only way to guarantee a restore never pops a torch or a flower into an item is to skip neighbour reactions entirely; attached blocks may stay unsupported until their next update (WorldEdit behaves the same) — cost if wrong: a floating torch.
- Ruling: after a state restore, recorded block-entity NBT is loaded into the new block entity (`load` + `setChanged` + `sendBlockUpdated`).
- Ruling: **chunk unload** (Borrowed): `ChunkEvent.Unload` fires before the chunk is saved (verified in `ChunkMap.scheduleUnload` bytecode: `setLoaded(false)` → post `ChunkEvent.Unload` → `save(chunk)`), so the handler writes the old states straight into the unloading `LevelChunk` (`setBlockState(pos, state, false)`, block entity via `BlockEntity.loadStatic`, `setUnsaved(true)`) and they are saved with it. No light or neighbour updates happen for those blocks — cost if wrong: stale light in that chunk until relit.
- Ruling: **server stop**: `ServerStoppingEvent` (posted before `stopServer` unloads and saves chunks) restores all reverting entries in loaded chunks with normal `setBlock`. **Level unload**: `LevelEvent.Unload` (posted after the final save) restores only entries whose chunk is still loaded and never loads a chunk; anything left stays in the journal for boot recovery.
- Ruling: **boot recovery** runs on `ServerStartedEvent` for every level: incomplete operations roll back and leftover reverting operations are restored (with the stale-skip rule).
- Ruling: expiry is checked every 20 game ticks per level (`LevelTickEvent`, END, server).

**Files:**
- Create: `src/main/java/com/avatarbending/world/earth/EarthEditJournal.java`
- Create: `src/main/java/com/avatarbending/world/earth/EarthJournalEvents.java`
- Create: `src/main/java/com/avatarbending/gametest/earth/EarthJournalGameTests.java`

**Interfaces:**
- Consumes: `EditJournalModel<P>` (Task 7), `EarthConfig.worldEdits()/borrowedDurationTicks()/journalCapPerPlayer()` (Task 4).
- Produces: `EarthEditJournal extends SavedData` — `static EarthEditJournal get(ServerLevel)`; `long beginOperation(UUID owner, String abilityId)`; `void record(long op, BlockPos pos, BlockState oldState, @Nullable CompoundTag oldBeNbt, BlockState newState)`; `void endOperation(long op)`; `int undo(ServerLevel, UUID owner, int count)` (returns blocks restored); `boolean atLiveCap(UUID owner)`. Additions: `public EarthEditJournal()`, `static EarthEditJournal load(CompoundTag)`, `long beginOperation(UUID, String, long expiryTick)`, `int liveEntries(UUID)`, `int entries(UUID)`, `int restoreExpired(ServerLevel)`, `int restoreLoadedReverting(ServerLevel)`, `int restoreUnloadingChunk(LevelChunk)`, `int recoverOnLoad(ServerLevel)`, `record Snapshot(BlockState oldState, @Nullable CompoundTag oldBeNbt, BlockState newState)`, constants `DATA_NAME`, `RESTORE_FLAGS`, `EXPIRY_CHECK_PERIOD`.

- [ ] **Step 1: Implement `EarthEditJournal`**

`src/main/java/com/avatarbending/world/earth/EarthEditJournal.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.EditJournalModel;
import com.avatarbending.core.earth.EditJournalModel.Entry;
import com.avatarbending.core.earth.EditJournalModel.Op;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The earth edit journal (earth spec 2.2, P-12), one per dimension. Every earth world edit is
 * recorded here by 3B's EarthWorldEdit. PERMANENT: kept for crash safety and
 * {@code /bending earth undo}; REVERTING (the Borrowed tier): restored on expiry, chunk unload,
 * dimension unload and server stop. Restores are state-and-NBT exact, skip positions changed by
 * someone else since, never destroy a block entity and never trigger neighbour drops.
 */
public final class EarthEditJournal extends SavedData {
    public static final String DATA_NAME = "avatarbending_earth_journal";
    /** UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE: no neighbour reactions, so nothing pops into items. */
    public static final int RESTORE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    public static final int EXPIRY_CHECK_PERIOD = 20;

    public record Snapshot(BlockState oldState, @Nullable CompoundTag oldBeNbt, BlockState newState) {}

    private final EditJournalModel<Snapshot> model = new EditJournalModel<>();
    @Nullable
    private ServerLevel level;

    /** Also the DimensionDataStorage "create" supplier. */
    public EarthEditJournal() {}

    public static EarthEditJournal get(ServerLevel level) {
        EarthEditJournal journal = level.getDataStorage()
                .computeIfAbsent(EarthEditJournal::load, EarthEditJournal::new, DATA_NAME);
        journal.level = level;
        return journal;
    }

    /** Opens an operation using the configured tier: REVERTING gets an expiry, anything else never expires. */
    public long beginOperation(UUID owner, String abilityId) {
        long expiry = EditJournalModel.NEVER;
        if (level != null && EarthConfig.worldEdits() == EarthConfig.WorldEditMode.REVERTING) {
            expiry = level.getGameTime() + EarthConfig.borrowedDurationTicks();
        }
        return beginOperation(owner, abilityId, expiry);
    }

    /** Explicit expiry (game time), or {@link EditJournalModel#NEVER}. */
    public long beginOperation(UUID owner, String abilityId, long expiryTick) {
        long id = model.begin(owner, abilityId, expiryTick);
        setDirty();
        return id;
    }

    /** Call right after the block at {@code pos} was changed from oldState to newState. */
    public void record(long op, BlockPos pos, BlockState oldState, @Nullable CompoundTag oldBeNbt, BlockState newState) {
        Snapshot snapshot = new Snapshot(oldState, oldBeNbt == null ? null : oldBeNbt.copy(), newState);
        boolean ok = model.record(op, pos.asLong(), ChunkPos.asLong(pos), snapshot, EarthConfig.journalCapPerPlayer());
        if (!ok) {
            AvatarBending.LOGGER.error("Earth journal: record into unknown or finished operation {} at {}", op, pos);
        }
        setDirty();
    }

    public void endOperation(long op) {
        model.end(op);
        setDirty();
    }

    /** Admin undo: the owner's newest {@code count} operations. Returns blocks restored. */
    public int undo(ServerLevel level, UUID owner, int count) {
        return restoreOps(level, model.takeNewest(owner, count));
    }

    /** REVERTING cap reached: 3B degrades the ability to construct-only. Never true under PERMANENT. */
    public boolean atLiveCap(UUID owner) {
        return model.liveEntries(owner) >= EarthConfig.journalCapPerPlayer();
    }

    public int liveEntries(UUID owner) { return model.liveEntries(owner); }
    public int entries(UUID owner) { return model.entries(owner); }

    public int restoreExpired(ServerLevel level) {
        return restoreOps(level, model.takeExpired(level.getGameTime()));
    }

    /** Server stop / level unload: reverting entries in chunks that are loaded right now. */
    public int restoreLoadedReverting(ServerLevel level) {
        int restored = 0;
        boolean any = false;
        for (long chunk : List.copyOf(model.revertingChunks())) {
            if (!level.getChunkSource().hasChunk(ChunkPos.getX(chunk), ChunkPos.getZ(chunk))) continue;
            for (Entry<Snapshot> e : model.takeRevertingInChunk(chunk)) {
                any = true;
                if (restoreEntry(level, BlockPos.of(e.pos()), e.payload())) restored++;
            }
        }
        if (any) setDirty();
        return restored;
    }

    /** ChunkEvent.Unload: write old states straight into the chunk before it is saved. */
    public int restoreUnloadingChunk(LevelChunk chunk) {
        List<Entry<Snapshot>> entries = model.takeRevertingInChunk(chunk.getPos().toLong());
        if (entries.isEmpty()) return 0;
        int restored = 0;
        for (Entry<Snapshot> e : entries) {
            if (restoreIntoChunk(chunk, BlockPos.of(e.pos()), e.payload())) restored++;
        }
        chunk.setUnsaved(true);
        setDirty();
        return restored;
    }

    /** Boot: roll back incomplete operations and restore leftover borrowed edits. */
    public int recoverOnLoad(ServerLevel level) {
        return restoreOps(level, model.takeForRecovery());
    }

    private int restoreOps(ServerLevel level, List<Op<Snapshot>> ops) {
        int restored = 0;
        for (Op<Snapshot> op : ops) {
            for (Entry<Snapshot> e : op.restoreOrder()) {
                if (restoreEntry(level, BlockPos.of(e.pos()), e.payload())) restored++;
            }
        }
        if (!ops.isEmpty()) setDirty();
        return restored;
    }

    static boolean restoreEntry(ServerLevel level, BlockPos pos, Snapshot s) {
        // BlockStates are interned: identity means "exactly what the edit left".
        if (level.getBlockState(pos) != s.newState()) return false;
        if (level.getBlockEntity(pos) != null) return false;
        level.setBlock(pos, s.oldState(), RESTORE_FLAGS);
        if (s.oldBeNbt() != null) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be != null) {
                be.load(s.oldBeNbt());
                be.setChanged();
                level.sendBlockUpdated(pos, s.oldState(), s.oldState(), Block.UPDATE_CLIENTS);
            }
        }
        return true;
    }

    static boolean restoreIntoChunk(LevelChunk chunk, BlockPos pos, Snapshot s) {
        if (chunk.getBlockState(pos) != s.newState()) return false;
        if (chunk.getBlockEntity(pos) != null) return false;
        chunk.setBlockState(pos, s.oldState(), false);
        if (s.oldBeNbt() != null && s.oldState().hasBlockEntity()) {
            BlockEntity be = BlockEntity.loadStatic(pos, s.oldState(), s.oldBeNbt());
            if (be != null) chunk.setBlockEntity(be);
        }
        return true;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putLong("next_id", model.nextId());
        ListTag ops = new ListTag();
        for (Op<Snapshot> op : model.ops()) {
            CompoundTag o = new CompoundTag();
            o.putLong("id", op.id());
            o.putUUID("owner", op.owner());
            o.putString("ability", op.abilityId());
            o.putLong("expiry", op.expiryTick());
            o.putBoolean("complete", op.complete());
            ListTag entries = new ListTag();
            for (Entry<Snapshot> e : op.entries()) {
                CompoundTag t = new CompoundTag();
                t.putLong("pos", e.pos());
                t.put("old", NbtUtils.writeBlockState(e.payload().oldState()));
                t.put("new", NbtUtils.writeBlockState(e.payload().newState()));
                if (e.payload().oldBeNbt() != null) t.put("be", e.payload().oldBeNbt().copy());
                entries.add(t);
            }
            o.put("entries", entries);
            ops.add(o);
        }
        tag.put("ops", ops);
        return tag;
    }

    public static EarthEditJournal load(CompoundTag tag) {
        EarthEditJournal journal = new EarthEditJournal();
        HolderGetter<Block> blocks = BuiltInRegistries.BLOCK.asLookup();
        ListTag ops = tag.getList("ops", Tag.TAG_COMPOUND);
        for (int i = 0; i < ops.size(); i++) {
            CompoundTag o = ops.getCompound(i);
            if (!o.hasUUID("owner")) continue;
            ListTag list = o.getList("entries", Tag.TAG_COMPOUND);
            List<Entry<Snapshot>> entries = new ArrayList<>();
            for (int j = 0; j < list.size(); j++) {
                CompoundTag t = list.getCompound(j);
                long pos = t.getLong("pos");
                Snapshot s = new Snapshot(
                        NbtUtils.readBlockState(blocks, t.getCompound("old")),
                        t.contains("be", Tag.TAG_COMPOUND) ? t.getCompound("be") : null,
                        NbtUtils.readBlockState(blocks, t.getCompound("new")));
                entries.add(new Entry<>(pos, ChunkPos.asLong(BlockPos.of(pos)), s));
            }
            journal.model.restore(o.getLong("id"), o.getUUID("owner"), o.getString("ability"),
                    o.getLong("expiry"), o.getBoolean("complete"), entries);
        }
        journal.model.restoreNextId(tag.getLong("next_id"));
        return journal;
    }
}
```

- [ ] **Step 2: Implement `EarthJournalEvents`**

`src/main/java/com/avatarbending/world/earth/EarthJournalEvents.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;

/**
 * When the journal restores (earth spec 2.2): Borrowed edits on expiry, chunk unload, dimension
 * unload and server shutdown; on boot, incomplete operations roll back.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class EarthJournalEvents {
    private EarthJournalEvents() {}

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side != LogicalSide.SERVER) return;
        if (!(event.level instanceof ServerLevel level)) return;
        if (level.getGameTime() % EarthEditJournal.EXPIRY_CHECK_PERIOD != 0) return;
        EarthEditJournal.get(level).restoreExpired(level);
    }

    @SubscribeEvent
    public static void onChunkUnload(ChunkEvent.Unload event) {
        if (!(event.getChunk() instanceof LevelChunk chunk)) return;
        if (!(chunk.getLevel() instanceof ServerLevel level)) return;
        EarthEditJournal.get(level).restoreUnloadingChunk(chunk);
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            EarthEditJournal.get(level).restoreLoadedReverting(level);
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (ServerLevel level : event.getServer().getAllLevels()) {
            EarthEditJournal.get(level).restoreLoadedReverting(level);
        }
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        for (ServerLevel level : event.getServer().getAllLevels()) {
            int restored = EarthEditJournal.get(level).recoverOnLoad(level);
            if (restored > 0) {
                AvatarBending.LOGGER.info("Earth journal: rolled back {} block(s) left by an interrupted"
                        + " or borrowed edit in {}", restored, level.dimension().location());
            }
        }
    }
}
```

- [ ] **Step 3: Write the GameTests**

Tests 1–3, 5 and 6 use a detached `new EarthEditJournal()` so parallel GameTests sharing the overworld's real journal cannot restore each other's entries; test 4 uses the real `get(level)` because it must be driven by the real `LevelTickEvent`. Each test simulates the ability's edit by setting the block itself and calling `record` exactly as 3B's `EarthWorldEdit` will.

`src/main/java/com/avatarbending/gametest/earth/EarthJournalGameTests.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.EditJournalModel;
import com.avatarbending.world.earth.EarthEditJournal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthJournalGameTests {
    private static final String ABILITY = "avatarbending:earth_fists";

    private EarthJournalGameTests() {}

    private static boolean noItemsDropped(GameTestHelper helper) {
        AABB area = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(20);
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).isEmpty();
    }

    @GameTest(template = "empty")
    public static void undoRestoresExactStateAndBlockEntityData(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EarthEditJournal journal = new EarthEditJournal();
        UUID owner = UUID.randomUUID();

        BlockPos relA = new BlockPos(2, 1, 2);
        BlockPos a = helper.absolutePos(relA);
        BlockState sideways = Blocks.DEEPSLATE.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X);
        helper.setBlock(relA, sideways);

        BlockPos relB = new BlockPos(4, 1, 2);
        BlockPos b = helper.absolutePos(relB);
        helper.setBlock(relB, Blocks.CHEST);
        BlockState chestState = level.getBlockState(b);
        ChestBlockEntity chest = (ChestBlockEntity) level.getBlockEntity(b);
        chest.setItem(0, new ItemStack(Items.DIAMOND));
        CompoundTag chestNbt = chest.saveWithFullMetadata();
        chest.clearContent(); // so removing it below cannot spill anything

        long op = journal.beginOperation(owner, ABILITY, EditJournalModel.NEVER);
        helper.setBlock(relA, Blocks.AIR);
        journal.record(op, a, sideways, null, Blocks.AIR.defaultBlockState());
        helper.setBlock(relB, Blocks.AIR);
        journal.record(op, b, chestState, chestNbt, Blocks.AIR.defaultBlockState());
        journal.endOperation(op);

        int restored = journal.undo(level, owner, 1);
        helper.assertTrue(restored == 2, "undo must restore both blocks, restored " + restored);
        helper.assertTrue(level.getBlockState(a) == sideways, "deepslate must come back with axis=x, was " + level.getBlockState(a));
        BlockEntity be = level.getBlockEntity(b);
        helper.assertTrue(be instanceof ChestBlockEntity c && c.getItem(0).is(Items.DIAMOND),
                "the chest must come back with its diamond (NBT-exact restore)");
        helper.assertTrue(noItemsDropped(helper), "restoring must never drop items");
        helper.assertTrue(journal.entries(owner) == 0, "undone operations leave the journal");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void undoSkipsPositionsChangedSinceTheEdit(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EarthEditJournal journal = new EarthEditJournal();
        UUID owner = UUID.randomUUID();
        BlockPos rel = new BlockPos(2, 1, 2);
        BlockPos pos = helper.absolutePos(rel);
        helper.setBlock(rel, Blocks.STONE);

        long op = journal.beginOperation(owner, ABILITY, EditJournalModel.NEVER);
        helper.setBlock(rel, Blocks.AIR);
        journal.record(op, pos, Blocks.STONE.defaultBlockState(), null, Blocks.AIR.defaultBlockState());
        journal.endOperation(op);

        helper.setBlock(rel, Blocks.OAK_PLANKS); // someone built into the hole
        int restored = journal.undo(level, owner, 1);
        helper.assertTrue(restored == 0, "a changed position must be skipped, restored " + restored);
        helper.assertTrue(level.getBlockState(pos).is(Blocks.OAK_PLANKS), "the other player's block must survive");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void undoNeverKnocksAttachedBlocksIntoItems(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EarthEditJournal journal = new EarthEditJournal();
        UUID owner = UUID.randomUUID();
        BlockPos rel = new BlockPos(3, 1, 3);
        BlockPos pos = helper.absolutePos(rel);

        long op = journal.beginOperation(owner, ABILITY, EditJournalModel.NEVER); // a raised pillar
        helper.setBlock(rel, Blocks.STONE);
        journal.record(op, pos, Blocks.AIR.defaultBlockState(), null, Blocks.STONE.defaultBlockState());
        journal.endOperation(op);
        helper.setBlock(rel.above(), Blocks.TORCH); // someone put a torch on the pillar

        helper.assertTrue(journal.undo(level, owner, 1) == 1, "the pillar block must be restored to air");
        helper.assertTrue(level.getBlockState(pos).isAir(), "pillar gone");
        helper.assertTrue(noItemsDropped(helper), "the torch must not pop into an item during a restore");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void borrowedEditRevertsOnExpiryThroughTheLevelTick(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EarthEditJournal journal = EarthEditJournal.get(level); // real journal, real LevelTickEvent
        UUID owner = UUID.randomUUID();
        BlockPos rel = new BlockPos(5, 1, 5);
        BlockPos pos = helper.absolutePos(rel);
        helper.setBlock(rel, Blocks.GRAVEL);
        BlockState gravel = level.getBlockState(pos);

        long op = journal.beginOperation(owner, "avatarbending:earth_wall", level.getGameTime() + 40);
        helper.setBlock(rel, Blocks.AIR);
        journal.record(op, pos, gravel, null, Blocks.AIR.defaultBlockState());
        journal.endOperation(op);
        helper.assertTrue(journal.liveEntries(owner) == 1, "a borrowed edit is a live entry");

        helper.runAfterDelay(10, () -> helper.assertTrue(level.getBlockState(pos).isAir(),
                "a borrowed edit must not revert before its expiry"));
        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getTick() > 10, "wait past the early check");
            helper.assertTrue(level.getBlockState(pos) == gravel, "borrowed gravel must come back on expiry");
            helper.assertTrue(journal.liveEntries(owner) == 0, "expired entries leave the journal");
        });
    }

    @GameTest(template = "empty")
    public static void incompleteOperationRollsBackOnLoadButFinishedEditsStay(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EarthEditJournal journal = new EarthEditJournal();
        UUID owner = UUID.randomUUID();
        BlockPos relDone = new BlockPos(2, 1, 2);
        BlockPos done = helper.absolutePos(relDone);
        BlockPos relHalf = new BlockPos(4, 1, 2);
        BlockPos half = helper.absolutePos(relHalf);
        helper.setBlock(relDone, Blocks.STONE);
        helper.setBlock(relHalf, Blocks.DIRT);

        long finished = journal.beginOperation(owner, "avatarbending:rock_column", EditJournalModel.NEVER);
        helper.setBlock(relDone, Blocks.AIR);
        journal.record(finished, done, Blocks.STONE.defaultBlockState(), null, Blocks.AIR.defaultBlockState());
        journal.endOperation(finished);

        long inFlight = journal.beginOperation(owner, "avatarbending:earth_wave", EditJournalModel.NEVER);
        helper.setBlock(relHalf, Blocks.AIR);
        journal.record(inFlight, half, Blocks.DIRT.defaultBlockState(), null, Blocks.AIR.defaultBlockState());
        // crash: endOperation never runs; the journal is saved like this

        EarthEditJournal reloaded = EarthEditJournal.load(journal.save(new CompoundTag()));
        int rolledBack = reloaded.recoverOnLoad(level);
        helper.assertTrue(rolledBack == 1, "exactly the in-flight block rolls back, got " + rolledBack);
        helper.assertTrue(level.getBlockState(half).is(Blocks.DIRT), "the half-finished edit must be undone");
        helper.assertTrue(level.getBlockState(done).isAir(), "a completed permanent edit stays");
        helper.assertTrue(reloaded.entries(owner) == 1, "the completed edit is still journalled for undo");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void chunkUnloadWritesBorrowedBlocksBackIntoTheChunk(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EarthEditJournal journal = new EarthEditJournal();
        UUID owner = UUID.randomUUID();
        BlockPos rel = new BlockPos(3, 1, 3);
        BlockPos borrowed = helper.absolutePos(rel);
        BlockPos permanent = borrowed.above(); // same column, same chunk
        helper.setBlock(rel, Blocks.CLAY);

        long rev = journal.beginOperation(owner, "avatarbending:earth_wall", level.getGameTime() + 100_000);
        helper.setBlock(rel, Blocks.AIR);
        journal.record(rev, borrowed, Blocks.CLAY.defaultBlockState(), null, Blocks.AIR.defaultBlockState());
        journal.endOperation(rev);

        long perm = journal.beginOperation(owner, "avatarbending:rock_column", EditJournalModel.NEVER);
        helper.setBlock(rel.above(), Blocks.STONE);
        journal.record(perm, permanent, Blocks.AIR.defaultBlockState(), null, Blocks.STONE.defaultBlockState());
        journal.endOperation(perm);

        helper.assertTrue(!journal.atLiveCap(owner), "one live entry is far below the cap");
        // The exact method the ChunkEvent.Unload handler calls, on the (still loaded) chunk.
        int restored = journal.restoreUnloadingChunk(level.getChunkAt(borrowed));
        helper.assertTrue(restored == 1, "only the borrowed block is restored, got " + restored);
        helper.assertTrue(level.getBlockState(borrowed).is(Blocks.CLAY), "borrowed clay must be back");
        helper.assertTrue(level.getBlockState(permanent).is(Blocks.STONE), "permanent edits survive chunk unload");
        helper.assertTrue(journal.liveEntries(owner) == 0 && journal.entries(owner) == 1, "bookkeeping");
        helper.succeed();
    }
}
```

- [ ] **Step 4: Run everything**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --console=plain`
Expected: BUILD SUCCESSFUL.
Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`
Expected: `All <N> required tests passed :)` including the 6 `earthjournalgametests.*` tests.
Prove failure, one at a time, restoring after each: (a) change `RESTORE_FLAGS` to `Block.UPDATE_ALL` → `undoNeverKnocksAttachedBlocksIntoItems` red (torch drops); (b) delete the `!= s.newState()` stale check → `undoSkipsPositionsChangedSinceTheEdit` red; (c) remove the `be.load(...)` block → `undoRestoresExactStateAndBlockEntityData` red; (d) remove `@SubscribeEvent` from `onLevelTick` → `borrowedEditRevertsOnExpiryThroughTheLevelTick` times out; (e) drop the `"complete"` put in `save` (loads as incomplete) → the finished edit also rolls back and `incompleteOperation...` goes red.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/avatarbending/world/earth/EarthEditJournal.java src/main/java/com/avatarbending/world/earth/EarthJournalEvents.java src/main/java/com/avatarbending/gametest/earth/EarthJournalGameTests.java
git commit -m "feat(earth): SavedData edit journal with exact restore, borrowed tier and boot rollback" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 9: Earth pulses (P-19) and `/bending earth undo`, then final verification

P-19: bending-keyed doors and lift pads (Plan 3C's `EarthbentGateBlock`, `ChuteLiftPadBlock`) implement `EarthPulseReceiver`; any earth ability that hits a block calls `EarthPulses.deliver`. Spec 4: canon Ba Sing Se / Omashu gates "have no hinges or hardware and are opened by earthbending"; the Omashu chute is "driven up by earthbending" at "loading points that also operate by earthbending"; the palace "consists entirely of earthbending-operated doors". Pulse kinds name what hit the block: `STRIKE` (Earth Fists, Earth Gauntlet, Earthquake Stomp), `RAISE` (Rock Column), `WAVE` (Earth Wave), `WALL` (Earth Wall — the spec's named gate opener).

P-12: `/bending earth undo <player> [count]`, OP level 2, registered by its own `RegisterCommandsEvent` subscriber (BendCommand is not edited; Brigadier merges the second `bending` literal into the first — verified: `CommandNode.addChild` merges children of a same-named node).

- Ruling: undo acts on the journal of the **command source's dimension** (`CommandSourceStack.getLevel()`; the console's is the overworld), like most world-editing commands; `count` = operations, 1–1000, default 1; accepts any game-profile argument (online names or selectors) — cost if wrong: an admin runs it once per dimension.
- Ruling: `EarthPulses.deliver` checks the block first, then its block entity, and does not check that the bender is an earthbender (only earth abilities call it, per P-19) — cost if wrong: none.

**Files:**
- Create: `src/main/java/com/avatarbending/world/earth/EarthPulseKind.java`
- Create: `src/main/java/com/avatarbending/world/earth/EarthPulseReceiver.java`
- Create: `src/main/java/com/avatarbending/world/earth/EarthPulses.java`
- Create: `src/main/java/com/avatarbending/command/EarthCommand.java`
- Create: `src/main/java/com/avatarbending/gametest/earth/EarthCommandAndPulseGameTests.java`

**Interfaces:**
- Consumes: `EarthEditJournal.get/undo` (Task 8), `EarthTestPlayers` (Task 5).
- Produces: `EarthPulseKind { STRIKE, RAISE, WAVE, WALL }`; `interface EarthPulseReceiver { void onEarthPulse(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer bender, EarthPulseKind kind); }`; `EarthPulses.deliver(ServerLevel, BlockPos, ServerPlayer, EarthPulseKind)` → `boolean`; `command.EarthCommand` (`@SubscribeEvent register(RegisterCommandsEvent)`).

- [ ] **Step 1: Implement the pulse seam**

`src/main/java/com/avatarbending/world/earth/EarthPulseKind.java`:

```java
package com.avatarbending.world.earth;

/** What kind of earthbending struck a block (P-19). */
public enum EarthPulseKind {
    /** Earth Fists, Earth Gauntlet, Earthquake Stomp. */
    STRIKE,
    /** Rock Column — "force a column of rock up". */
    RAISE,
    /** Earth Wave. */
    WAVE,
    /** Earth Wall — spec 4: "an earthbender opens the main gate with Earth Wall aimed at it". */
    WALL
}
```

`src/main/java/com/avatarbending/world/earth/EarthPulseReceiver.java`:

```java
package com.avatarbending.world.earth;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A block (or block entity) that reacts to earthbending: canon's hardware-less earthbent gates,
 * Omashu palace doors and chute loading points (earth spec 4, P-19). Implemented by Plan 3C.
 * Called on the server thread only.
 */
public interface EarthPulseReceiver {
    void onEarthPulse(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer bender, EarthPulseKind kind);
}
```

`src/main/java/com/avatarbending/world/earth/EarthPulses.java`:

```java
package com.avatarbending.world.earth;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Delivers an earth pulse to whatever was hit (P-19). Plan 3B calls this from every earth hit. */
public final class EarthPulses {
    private EarthPulses() {}

    /** @return true if a receiver handled the pulse. */
    public static boolean deliver(ServerLevel level, BlockPos pos, ServerPlayer bender, EarthPulseKind kind) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof EarthPulseReceiver receiver) {
            receiver.onEarthPulse(level, pos, state, bender, kind);
            return true;
        }
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof EarthPulseReceiver receiver) {
            receiver.onEarthPulse(level, pos, state, bender, kind);
            return true;
        }
        return false;
    }
}
```

- [ ] **Step 2: Implement `EarthCommand`**

`src/main/java/com/avatarbending/command/EarthCommand.java`:

```java
package com.avatarbending.command;

import com.avatarbending.AvatarBending;
import com.avatarbending.world.earth.EarthEditJournal;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Collection;

/**
 * {@code /bending earth undo <player> [count]} (OP 2, phase ruling P-12): undoes a player's newest
 * earthbending operations from the edit journal of the command's dimension. Registered on its own
 * so BendCommand is untouched; Brigadier merges this "bending" literal into BendCommand's.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class EarthCommand {
    public static final int MAX_COUNT = 1000;

    private EarthCommand() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("bending")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("earth")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.literal("undo")
                                .then(Commands.argument("player", GameProfileArgument.gameProfile())
                                        .executes(ctx -> undo(ctx, 1))
                                        .then(Commands.argument("count", IntegerArgumentType.integer(1, MAX_COUNT))
                                                .executes(ctx -> undo(ctx, IntegerArgumentType.getInteger(ctx, "count"))))))));
    }

    private static int undo(CommandContext<CommandSourceStack> ctx, int count) throws CommandSyntaxException {
        Collection<GameProfile> profiles = GameProfileArgument.getGameProfiles(ctx, "player");
        ServerLevel level = ctx.getSource().getLevel();
        EarthEditJournal journal = EarthEditJournal.get(level);
        int total = 0;
        for (GameProfile profile : profiles) {
            total += journal.undo(level, profile.getId(), count);
        }
        final int restored = total;
        ctx.getSource().sendSuccess(() -> Component.literal("Restored " + restored
                + " earthbent block(s) in " + level.dimension().location()), true);
        return restored;
    }
}
```

- [ ] **Step 3: Write the GameTests**

`src/main/java/com/avatarbending/gametest/earth/EarthCommandAndPulseGameTests.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.world.earth.EarthPulseKind;
import com.avatarbending.world.earth.EarthPulses;
import com.mojang.brigadier.tree.CommandNode;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthCommandAndPulseGameTests {
    private EarthCommandAndPulseGameTests() {}

    /** Both "bending" registrations must coexist in the live dispatcher. */
    @GameTest(template = "empty")
    public static void earthUndoMergesIntoTheBendingCommand(GameTestHelper helper) {
        CommandNode<CommandSourceStack> bending = helper.getLevel().getServer().getCommands()
                .getDispatcher().getRoot().getChild("bending");
        helper.assertTrue(bending != null, "/bending must exist");
        CommandNode<CommandSourceStack> earth = bending.getChild("earth");
        helper.assertTrue(earth != null && earth.getChild("undo") != null, "/bending earth undo must exist");
        helper.assertTrue(bending.getChild("awaken") != null, "BendCommand's /bending awaken must survive the merge");
        helper.succeed();
    }

    /** No receiver blocks exist before Plan 3C; plain terrain must report "not handled". */
    @GameTest(template = "empty")
    public static void pulsesAgainstPlainTerrainAreNotHandled(GameTestHelper helper) {
        helper.setBlock(2, 1, 2, Blocks.STONE);
        ServerPlayer bender = EarthTestPlayers.earthbender(helper, 4, 1, 4, false);
        BlockPos stone = helper.absolutePos(new BlockPos(2, 1, 2));
        BlockPos air = helper.absolutePos(new BlockPos(2, 2, 2));
        for (EarthPulseKind kind : EarthPulseKind.values()) {
            helper.assertTrue(!EarthPulses.deliver(helper.getLevel(), stone, bender, kind), "stone is not a receiver");
            helper.assertTrue(!EarthPulses.deliver(helper.getLevel(), air, bender, kind), "air is not a receiver");
        }
        helper.succeed();
    }
}
```

- [ ] **Step 4: Final verification**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --console=plain`
Expected: BUILD SUCCESSFUL; baseline unit tests + 70 new earth unit tests (EarthMatter 9, EarthTagData 6, EarthPurity 1, GroundKind 6, EarthChiConditions 10, SeismicFidelity 7, SpringCalendar 3, JingMeter 10, BlockCapTable 5, EditJournalModel 13); report the exact totals; `ClientBoundaryTest` and `EarthPurityTest` green.
Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`
Expected: `All <N> required tests passed :)` with N = baseline + 28 earth GameTests (EarthMatter 6, EarthConfig 1, EarthGround 7, EarthTracker 6, EarthJournal 6, EarthCommandAndPulse 2).
Prove failure: remove the `.then(Commands.literal("earth")...)` branch's `undo` literal → `earthUndoMergesIntoTheBendingCommand` red; restore.
Purity grep (must print nothing): `grep -rl "net.minecraft\|net.minecraftforge" src/main/java/com/avatarbending/core/earth/`
Shared-file grep (must show only the Task 4 line): `git diff 5727180 --stat -- src/main/java/com/avatarbending/AvatarBending.java src/main/java/com/avatarbending/core/BenderCapability.java src/main/java/com/avatarbending/command/BendCommand.java`

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/avatarbending/world/earth/EarthPulseKind.java src/main/java/com/avatarbending/world/earth/EarthPulseReceiver.java src/main/java/com/avatarbending/world/earth/EarthPulses.java src/main/java/com/avatarbending/command/EarthCommand.java src/main/java/com/avatarbending/gametest/earth/EarthCommandAndPulseGameTests.java
git commit -m "feat(earth): earth pulse seam and /bending earth undo" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

## Deviations

Every gameplay deviation from, or interpretation of, the earth spec made by this plan. Numbers are tuning.

- **D1 (tuning) — Jing timing.** Full after 100 still ticks (5 s), drain 2/tick when moving, release bonus ×1.5. The spec gives no numbers. The badgermole trial's "several minutes" is a hold-at-full duration via `JingMeter.fullTicks()` (Plan 3D), not the fill time.
- **D2 (interpretation) — "fleeing".** Moving ≥ 0.1 block/tick (5-tick average) within 45° of directly away from the nearest threat within 16 blocks; threats are living `Enemy` mobs, mobs targeting the player, and whoever hurt the player in the last 100 ticks (covers PvP and angered neutral mobs).
- **D3 (interpretation) — crouch-and-palm.** Boots worn + sneaking on bendable ground = contact for chi (barefoot chi bonus) but not for range or seismic sense.
- **D4 (interpretation) — metalbenders on metal.** Metal floors count as bendable ground for a metalbender (full regen/range; seismic sense works). The spec lists metal as a weak surface without distinguishing metalbenders.
- **D5 (interpretation) — mixed cages.** A cage mixing iron and netherite negates non-metalbenders only; only an all-netherite cage negates metalbenders. "Fully enclosed" = the 10 blocks bounding a standing 1×2 body.
- **D6 (interpretation) — sand with boots.** Sand gives FUZZY seismic sense (radius 16, no detail, no heartbeat) with or without boots; boots add no further penalty there. Deliberate quirk: shod on sand has radius 16 while shod on stone has radius 8 (sand is fuzzy but wide).
- **D7 (tuning) — chi table.** Regen ×: bendable/sand 1.0, wood/wool/glass/ice/metal 0.6, other 0.8, water 0.4, airborne 0.25; +0.25 bare feet, +0.25 spring, +0.15 stone biome, +0.15 underground, cap 2.0. Range ×: 1.0 / 0.75 / 0.9 / 0.6 / 0.5, +0.15 bare feet. Spring also +10 max chi (3B applies). "OTHER" (e.g. bricks, netherrack) 0.8 is not in the spec. The bare-feet (and palm) bonus applies only while standing on bendable ground; barefoot on wood, glass, water or air gets no bonus.
- **D8 (interpretation) — underground / stone biome.** Underground = no sky above the head AND below sea level. Stone biome = `#is_mountain`, `#is_badlands`, `#is_hill`, stony shore, dripstone caves.
- **D9 (interpretation) — spring.** No Serene Seasons; first 8 of every 32 in-game days (P-10).
- **D10 (safety) — restore skips changed positions.** A journalled block is only restored if the position still holds exactly the edit's result and has no block entity; otherwise the edit is not reverted there.
- **D11 (safety) — restore without neighbour updates.** Restores use flags 2|16, so attached blocks (torches, flowers) are never popped into items but may float until next updated.
- **D12 (limitation) — chunk-unload restore.** Written directly into the unloading chunk before it is saved: no light or neighbour updates for those blocks.
- **D13 (interpretation) — crash recovery rolls back.** An incomplete operation is rolled back on boot, never completed ("completes or rolls back" — rollback chosen; completing needs the ability). Borrowed edits found at boot are restored.
- **D14 (interpretation) — undo scope.** `/bending earth undo` works in the command source's dimension; count = operations.
- **D15 (tag rulings) — bendable breadth.** Ores bendable; raw ore blocks metal; `budding_amethyst`, `crying_obsidian`, `respawn_anchor`, `lodestone`, `ancient_debris` unbendable; whole `#minecraft:dirt` plus dirt path and farmland bendable; gem/mineral storage blocks bendable; Nether/End rock not bendable in 3A; rails, lanterns, anvils, cauldrons metal; suspicious sand/gravel tagged bendable but never bendable (block entity).
- **D16 (default) — `borrowedDurationTicks` 1200.** Spec gives no duration.
- **D17 (tag ruling, P-30) — glass.** Glass is bendable matter (earth spec line 27): `#forge:glass` (clear, stained, tinted; not `#forge:glass_panes`) is in `avatarbending:bendable`, while GroundKind GLASS stays a weak ground surface.

## Deferred

| What | Owner |
|---|---|
| One-line EARTH branch in `BenderCapability.tickPlayer` calling `EarthChiSampler.regenMultiplier` (after 1D rewrites that line); applying `EarthChiSampler.maxChiBonus` | Plan 3B |
| Cast hook enforcing: refuse when `EarthChiSampler.negated`; cost × `jing.costMultiplier()`; `jing.releaseMultiplier()` on damage/size/knockback; `EarthCastBus.fire` on success; range × `rangeMultiplier` | Plan 3B (on 1D's `AbilityCaster`) |
| `EarthWorldEdit` (on 1D's block-edit routine and `BlockEditBudget`) calling `EarthEditJournal.beginOperation/record/endOperation`, `EarthConfig.worldEdits()` (CONSTRUCTS_ONLY), `EarthConfig.capFor`, `atLiveCap` → construct-only degrade | Plan 3B |
| Calling `EarthPulses.deliver` from ability hits; seismic-sense overlay using `SeismicFidelity` | Plan 3B |
| "Earth is cancelled by earth", "Concentration" (Earth Wave dismount), "Variety of bendable matter: ores bend without dropping" at edit time | Plan 3B |
| `EarthPulseReceiver` implementations (gate, chute lift pad) and their GameTests — the receiver branch of `EarthPulses.deliver` is first exercised there | Plan 3C |
| Setting `EarthPersistentFlags.setBlindBandit` and holding `jing.fullTicks()` in the badgermole trial | Plan 3D |
| Blind Bandit animation set keyed off the flag | follow-up after Plan 1C (P-3) |
| A GameTest of the real `ChunkEvent.Unload`, `LevelEvent.Unload`, `ServerStoppingEvent` and `ServerStartedEvent` paths (GameTests cannot unload chunks or restart the server); the methods they call are GameTested directly | not testable headlessly — declared |
| A GameTest of `underground`/`stoneBiome`/`spring` sampling (depend on the GameTest world's sea level, biome and time); the pure rules are unit tested | declared |
| Serene Seasons integration | not planned (P-10) |

## Cross-plan requests

No renames. Additions to the interfaces.md "3A produces" names, for 3B/3C/3D to consume:

1. `core.earth.EarthGround` gains a 9th component `palmContact` (canonical constructor has 9 args); the fixed 8-argument constructor is kept and defaults it to false. Added methods `earthContact()`, `groundIsBendable()`.
2. `core.earth.EarthMatter.METALBENDING_FAMILY = "avatarbending:metalbending"`; `world.earth.EarthGroundSampler.isEarthbender(Player)` / `isMetalbender(Player)`.
3. New class `world.earth.EarthChiSampler` (`regenMultiplier`, `rangeMultiplier`, `negated`, `seismic`, `maxChiBonus`, all `(ServerPlayer)`).
4. `JingMeter.fullTicks()`, `JingMeter.isStill(...)`, `JingMeter.isFleeing(...)`; `EarthPlayerTracker.tickPlayer(ServerPlayer)`.
5. `EarthEditJournal`: `beginOperation(UUID, String, long expiryTick)`, `liveEntries(UUID)`, `entries(UUID)`, `record Snapshot`, and the restore entry points; `undo` returns **blocks** restored.
6. `EarthChiConditions.accuracyMultiplier`, `maxChiBonus`; `EarthPersistentFlags.flag/setFlag(Player, String[, boolean])` for other persisted earth flags (Plan 3D may use it for trial state).
7. `core.earth.BlockCapTable`; config list key `abilityBlockCaps` with `"<ability path>=<cap>"` entries — 3B passes each ability's default to `EarthConfig.capFor`.
8. Cast-hook order contract for 3B (Task 6 text): negated check → cost × costMultiplier → releaseMultiplier on success → `EarthCastBus.fire`.

## API verification

Checked against `build/createMcpToSrg/output.tsrg`, `javap` on `forge-1.20.1-47.4.23_mapped_official_1.20.1.jar` (minecraft_user_repo), the fmlcore 47.4.23 jar, brigadier and authlib jars, the Forge 47.4.23 sources jar, and vanilla data in `minecraft_repo/versions/1.20.1/client-extra.jar`. Names already used on this branch (GameTest scaffolding, `BenderData.of`, `ServerPlayer` constructor, `Commands.literal`, `RegisterCommandsEvent`, `TickEvent.PlayerTickEvent`, `@Mod.EventBusSubscriber`, `ForgeConfigSpec.Builder.define`/`comment`/`build`) are not repeated.

| API | Where verified | Verdict |
|---|---|---|
| `TagKey.create(ResourceKey, ResourceLocation)`, `Registries.BLOCK` | javap mapped jar | present |
| `BlockStateBase.is(TagKey)`, `is(Block)`, `hasBlockEntity()`, `isAir()`, `getBlock()` | javap | present |
| `BlockGetter.getBlockEntity(BlockPos)`, `getBlockState(BlockPos)` | javap | present |
| `BuiltInRegistries.BLOCK` (`DefaultedRegistry`), `Registry.asLookup()` → `HolderLookup.RegistryLookup` (extends `HolderGetter`) | javap | present |
| `NbtUtils.writeBlockState(BlockState)`, `readBlockState(HolderGetter<Block>, CompoundTag)` | javap | present (1.20.1 signature takes a HolderGetter) |
| `CompoundTag.putUUID/getUUID/hasUUID`, `getList(String,int)`, `copy()`; `ListTag.getCompound(int)`; `Tag.TAG_COMPOUND = 10` | javap -constants | present |
| `SavedData.save(CompoundTag)`, `setDirty()`; `DimensionDataStorage.computeIfAbsent(Function, Supplier, String)`; `ServerLevel.getDataStorage()` | javap | present; `SavedData.Factory` absent (as known) |
| `Block.UPDATE_CLIENTS=2`, `UPDATE_KNOWN_SHAPE=16`, `UPDATE_SUPPRESS_DROPS=32`, `UPDATE_ALL=3` | javap -constants | present |
| Neighbour updates strip SUPPRESS_DROPS (`flags & -34`) | not read from bytecode; recalled vanilla behaviour, and D11 does not depend on it (neighbour updates are skipped entirely) | UNVERIFIED — design is safe either way; Task 8 fail-proof (a) demonstrates the drop with UPDATE_ALL |
| `Level.setBlock(BlockPos, BlockState, int)`, `getGameTime()`, `getDayTime()`, `getSeaLevel()`, `sendBlockUpdated(...)`, `getBlockEntity`, `getChunkAt(BlockPos)` → `LevelChunk`, `dimension()` | javap | present |
| `BlockAndTintGetter.canSeeSky(BlockPos)`; `LevelReader.getBiome(BlockPos)` → `Holder<Biome>` | javap | present |
| `Holder.is(TagKey)`, `is(ResourceKey)`; `BiomeTags.IS_MOUNTAIN/IS_BADLANDS/IS_HILL`; `Biomes.STONY_SHORE/DRIPSTONE_CAVES` | javap + vanilla biome tag JSON | present |
| `BlockTags.SAND/PLANKS/LOGS/WOODEN_SLABS/WOODEN_STAIRS/WOODEN_TRAPDOORS/WOODEN_FENCES/WOODEN_DOORS/BAMBOO_BLOCKS/WOOL/WOOL_CARPETS/ICE`; Forge `Tags.Blocks.GLASS/GLASS_PANES` | javap | present |
| Vanilla block tags `#minecraft:base_stone_overworld, stone_bricks, dirt, terracotta, coal_ores, iron_ores, copper_ores, gold_ores, redstone_ores, lapis_ores, diamond_ores, emerald_ores, anvil, cauldrons` | client-extra.jar `data/minecraft/tags/blocks/*.json` | present; contents read |
| Every plain block id in the four tag files (182 ids) | matched against the 1,005 `assets/minecraft/blockstates/*.json` names in client-extra.jar | all present, no duplicates |
| `ServerChunkCache.hasChunk(int,int)`; `ChunkPos.asLong(BlockPos)`, `getX(long)`, `getZ(long)`, `toLong()`; `BlockPos.asLong()`, `of(long)`, `ZERO`, `above(int)` | javap | present |
| `LevelChunk.setBlockState(BlockPos, BlockState, boolean)`, `getBlockState`, `getBlockEntity(BlockPos)`, `setBlockEntity(BlockEntity)`, `getLevel()`, `getPos()`; `ChunkAccess.setUnsaved(boolean)` | javap | present |
| `ChunkEvent.Unload` posted before `ChunkMap.save(chunk)` | javap -c `ChunkMap.lambda$scheduleUnload$14` | verified order: setLoaded(false) → post Unload → save |
| `ServerStoppingEvent` before chunk unload/save; `LevelEvent.Unload` after `saveAllChunks` | javap -c `MinecraftServer.runServer`/`stopServer` | verified order |
| `BlockEntity.saveWithFullMetadata()`, `load(CompoundTag)`, `loadStatic(BlockPos, BlockState, CompoundTag)`, `setChanged()` | javap | present |
| `ChestBlockEntity` → `BaseContainerBlockEntity.setItem/getItem/clearContent` | javap | present |
| `Entity.getOnPos()`, `onGround()`, `setOnGround(boolean)`, `isInWater()`, `isShiftKeyDown()`, `setShiftKeyDown(boolean)`, `position()`, `blockPosition()`, `getBoundingBox()`, `distanceToSqr(Entity)`, `getPersistentData()`, `saveWithoutId`, `load`, `moveTo(5 args)`, `tickCount`, `getX/getZ` | javap | present |
| `Player.PERSISTED_NBT_TAG = "PlayerPersisted"`, `getItemBySlot(EquipmentSlot)`, `getGameProfile()`; `EquipmentSlot.FEET` | javap -constants | present |
| `ServerPlayer.restoreFrom` copies `getPersistentData()` | javap -c | calls present (death survival of the flag) |
| `LivingEntity.getLastHurtByMob()`, `getLastHurtByMobTimestamp()`, `setItemSlot`, `isAlive()`; `Mob.getTarget()`; `monster.Enemy` | javap | present |
| `EntityGetter.getEntitiesOfClass(Class, AABB, Predicate)`; `AABB.inflate(double)`, `AABB(BlockPos)`; `Vec3.x/y/z` | javap | present |
| `TickEvent.LevelTickEvent` fields `level`, `side`, `phase`; `LogicalSide` | javap | present |
| `ChunkEvent.getChunk()`, `LevelEvent.getLevel()` → `LevelAccessor` | javap | present |
| `AttackEntityEvent(Player, Entity)`; `PlayerEvent.PlayerLoggedOutEvent(Player)`, `getEntity()` | javap | present |
| `ServerStartedEvent`, `ServerStoppingEvent`, `ServerStoppedEvent`, `getServer()`; `MinecraftServer.getAllLevels()`, `getCommands()` | javap | present |
| `ModLoadingContext.registerConfig(ModConfig.Type, IConfigSpec, String)` | javap fmlcore-1.20.1-47.4.23.jar | present |
| `ForgeConfigSpec.Builder.defineEnum(String, V)`, `defineInRange(String,int,int,int)`, `defineList(String, List, Predicate<Object>)`; `EnumValue`, `IntValue`; `ForgeConfigSpec.isLoaded()`; `ConfigValue.get()` throws `IllegalStateException` in dev before load | javap + Forge sources `ForgeConfigSpec.java` L840–860 | present; fallback needed (returns default in production) |
| `GameProfileArgument.gameProfile()`, `getGameProfiles(ctx, name)`; `IntegerArgumentType.integer(int,int)`, `getInteger`; `CommandSourceStack.getLevel()`, `sendSuccess(Supplier, boolean)`, `hasPermission(int)` | javap (brigadier jar, mapped jar) | present |
| Brigadier `CommandNode.addChild` merges same-named literals; `CommandDispatcher.getRoot()`, `CommandNode.getChild(String)` | javap -c brigadier | merge confirmed |
| `GameProfile(UUID, String)`, `getId()` | javap authlib-3.3.39 (the authlib found in the cache; signature stable across 3.x/4.x) | present |
| `GameTestHelper.spawnWithNoFreeWill(EntityType, BlockPos)`, `runAfterDelay`, `succeedWhen`, `getTick()`, `setBlock(BlockPos, Block/BlockState)`, `getBlockState`; `@GameTest.timeoutTicks` | javap | present |
| GameTest server log line `All {} required tests passed :)` | javap -constants `GameTestServer` | present |
| `BlockStateProperties.AXIS`, `Direction.Axis`; `Items.IRON_BOOTS/DIAMOND`; `EntityType.ZOMBIE`; `Blocks.*` used | javap | present |

## Self-Review

**1. Spec coverage** (interfaces.md "3A produces" and the brief):
- Four tags as data (spec 2.3, P-13) + `EarthMatter` + `EarthBlockTags` + GameTests for chest, suspicious sand, netherite, bedrock, obsidian, iron (both bender kinds), raw iron, stone, deepslate, ore, sand, untagged planks/glass — Task 1.
- `GroundKind`, `EarthGround`, `EarthChiConditions` (regen/range/negated, precision, spring max chi), `SeismicFidelity` (radius/detail/heartbeat, sand fuzz, boots, wood/ice/metal none), `SpringCalendar` — Task 2, numbers justified in its table.
- `JingMeter` incl. fleeing ×2 cost and drain — Task 3.
- `EarthConfig` (all P-11 keys, `capFor`) + registration hook — Task 4.
- `EarthGroundSampler` (crouch-and-palm, underground rule, enclosure incl. metalbender/platinum), `EarthChiSampler.regenMultiplier(ServerPlayer)` with the 3B hook note — Task 5.
- `EarthPlayerTracker` (own tick subscriber, per-UUID, cleared on logout/stop), `EarthCastBus`, `EarthPersistentFlags` — Task 6.
- `EditJournalModel` + `EarthEditJournal` (op groups, ring cap, undo, reverting expiry, chunk/level unload, stop, boot rollback, exact state+NBT, never drops, stale skip) + GameTests (undo exactness, no drops, stale skip, expiry via real tick, incomplete rollback, chunk-unload path) — Tasks 7–8.
- `EarthPulseReceiver/EarthPulseKind/EarthPulses`, `EarthCommand` undo (OP 2) — Task 9.
- "Lack of need for precision = explicitly no penalty" — `accuracyMultiplier` + test. Nothing from 1D is built (no construct, budget, world-edit, targeting, caster, families).

**2. Placeholder scan:** every step has complete code or an exact command; no TBD/TODO/"similar to". Expected GameTest counts are stated as "N = previous + k" because the baseline count changes as other plans merge.

**3. Type consistency:** `EarthGround` 8- and 9-arg constructors used consistently (tests use both); `EarthMatter.Bendability` referenced as nested enum everywhere; `EditJournalModel.Entry/Op` generics match between Task 7 and Task 8; `EarthEditJournal.beginOperation(UUID,String,long)` used by all journal GameTests; `EarthTestPlayers` defined in Task 5 before use in Tasks 6 and 9; `EarthCastBus` seeds `EarthPlayerTracker::onEarthCast` (package-private static, same package).

**Known risks for implementers:** (a) `Entity.getOnPos()` for a detached test player falls back to the block 0.2 below the feet — the tests stand the player at integer Y on a floor, which lands on the floor; (b) posting `AttackEntityEvent` on the real bus reaches any other mod's listener too — none exist in the test environment; (c) if `ServerPlayer.load(tag)` on a fresh detached player throws on missing dimension data, save/load only the persistent tag (`reloaded.getPersistentData().merge(saved.getCompound("ForgeData"))`) and say so in the report.
