# Phase 2 Plan A — Water Foundation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Everything waterbending needs before a single water ability exists: the lunar calendar and
eclipse schedule, water's chi conditions, source rules, passives math, phase-change / melt / world-edit
rules, the persisted per-player `WaterProfile`, the empty Water registries + creative tab + server
config, and the Minecraft-aware scanner, chi sampler, lunar announcer and passive handler — each pure
piece JUnit-tested and each world-touching piece proved by a GameTest.

**Architecture:** Pure logic (no `net.minecraft.*` / `net.minecraftforge.*` imports) lives in
`core/water/` and is covered by JUnit, exactly like Plan 1A's `ChiPool` and Plan 1D's
`FireChiConditions`. A handful of thin Minecraft-aware classes in the same package read the world and
call the pure logic (`WaterProfiles`, `WaterSourceScanner`, `WaterChiSampler`, `LunarEvents`,
`WaterPassiveHandler`). Registrations go through Water-only `DeferredRegister` classes hooked by two
lines in `AvatarBending`. `WaterChiSampler` is deliberately **not** wired into `BenderCapability` —
Plan D does that after Plan 1D rewrites the chi-tick line.

**Tech Stack:** Minecraft 1.20.1, Forge 47.4.23, Java 17, ForgeGradle 6, JUnit 5, Forge GameTests.

**Spec:**
- `docs/superpowers/specs/2026-09-17-water-tribes-design.md` (water — the authority for content; sections 1 chi conditions, 2.1 passives, 2.4 deviations, 6 Spirit Oasis)
- `docs/superpowers/specs/2026-09-17-avatar-bending-arts-design.md` (master — 5.1 chi table, 5.4 world edits, 10.1 sound, 11 verification are binding)
- `.superpowers/sdd/phase-2/architecture.md` (cross-plan contract — the "Plan A" table and "Registries" section define every name below)
- `.superpowers/sdd/phase-2/progress.md` (controller rulings P-1..P-12, binding)
- `docs/superpowers/plans/2026-09-17-phase-1d-fire-abilities.md` Task 4 (`FireChiConditions` / `SolarEclipseSchedule` / `FireChiSampler` — the water trio mirrors its shape)

## Global Constraints

- Minecraft **1.20.1**, Forge **47.4.23**, Java **17**. Never change versions. mod_id `avatarbending`, package `com.avatarbending`.
- **Memory lock — never skip.** Every Gradle command in this plan is run from the worktree root `C:\Users\alonl\avatar_wt\phase-2-water` exactly as written: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew <args> --console=plain`. Waiting for the lock is normal; never kill or bypass it.
- **No GUI, ever.** In-game verification = GameTests via `runGameTestServer`, plus `run/logs/latest.log` inspection. Never request desktop control.
- **Purity.** The classes this plan marks *pure* import nothing from `net.minecraft.*` / `net.minecraftforge.*` (they may import `com.avatarbending.core.MasteryTier`, which is itself pure). `WaterPurityTest` (Task 7) enforces it on compiled bytes; `ClientBoundaryTest` must keep passing.
- **Server authority.** Nothing here runs on the client. Every event handler returns early on the logical client.
- **World edits** (for Plan D, which consumes `WaterEditRules`): snapshot → set → post Forge place/break event with the player as actor → `snapshot.restore(true, false)` on veto; real hit face; per-cast caps (`WaterConfig.MAX_WATER_EDITS_PER_CAST`); never touch a block entity; never drop items; seed positions with `hit.getBlockPos().relative(hit.getDirection())`. Plan A performs no block edits itself.
- **Packets:** Plan A adds none. (Rule for any later change: 6-arg `registerMessage` with explicit `NetworkDirection`, bounded decoders.)
- **Namespaced resource ids** (`avatarbending:...`) in every JSON and every `ResourceLocation` string. No reflection in this plan (SRG rule therefore not exercised).
- **Merge safety:** all registrations live in `registry/Water*` classes; shared files (`AvatarBending.java`, `en_us.json`) get append-only hooks — exactly two lines in `AvatarBending`'s constructor, and new `en_us.json` keys inserted just before the closing `}`.
- **Tests that can fail:** every task that guards key behaviour has a "temporarily break X, confirm RED, restore" step. Do it and report it.
- **Git:** never commit `build/`, `.gradle/`, `run/`, `.superpowers/`. `git add` the exact paths listed. Commit trailer on every commit: `Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>`. If git complains about identity: `git -c user.email=david.bolotnikoff@gmail.com -c user.name=alonl commit ...`.
- **No invented content.** Canon names (Tui and La, lunar attunement, healer's touch, Mako vs Ming-Hua conductivity) go in Javadoc; gameplay deviations are labelled D1-D12.

---

## File Structure

Paths relative to `src/main/java/com/avatarbending/` unless they start with `src/` or `docs/`.

| File | Kind | Responsibility |
|---|---|---|
| `registry/WaterRegistries.java` | MC | `register(IEventBus)` — registers every Water `DeferredRegister` |
| `registry/WaterBlocks.java` | MC | `BLOCKS` (empty; Plans B/C fill) |
| `registry/WaterBlockEntities.java` | MC | `BLOCK_ENTITIES` (empty) |
| `registry/WaterItems.java` | MC | `ITEMS` (empty) |
| `registry/WaterEntities.java` | MC | `ENTITIES` (empty) |
| `registry/WaterSounds.java` | MC | `SOUNDS` (empty; Plan B fills) |
| `registry/WaterCreativeTab.java` | MC | `TABS`, `WATER_TRIBES` tab listing every `WaterItems` entry |
| `config/WaterConfig.java` | MC | SERVER config `avatarbending-water-server.toml` |
| `core/water/WaterPhase.java` | pure | LIQUID / ICE / VAPOR |
| `core/water/LunarCalendar.java` | pure | moon phase, night, night strength, fullness |
| `core/water/LunarEclipseSchedule.java` | pure | D8 eclipse schedule |
| `core/water/LunarWatch.java` | pure | full-moon-rise / eclipse start / end transition detection |
| `core/water/WaterIds.java` | pure | namespace stripping and family matching for ability ids |
| `core/water/WaterSourceRules.java` | pure | source kinds, report, draw rules, volume scale |
| `core/water/WaterChiConditions.java` | pure | chi / cost / construct multipliers |
| `core/water/WaterPassives.java` | pure | spec 2.1 passive math |
| `core/water/WaterProgression.java` | pure | D9 Adept rule |
| `core/water/HeldWaterTracker.java` | pure | which phase of water each player holds |
| `core/water/PhaseChangeRules.java` | pure | D1 freeze timing |
| `core/water/MeltTimer.java` | pure | D2 melt timing |
| `core/water/WaterEditRules.java` | pure | master spec 5.4 water row |
| `core/water/WaterProfile.java` | pure | per-player water data + map codec |
| `core/water/WaterProfiles.java` | MC | profile in persisted player NBT |
| `core/water/WaterSourceScanner.java` | MC | bounded source scan, 10-tick cache |
| `core/water/WaterChiSampler.java` | MC | world → `WaterChiConditions.Inputs` → `ChiPool.tick` |
| `core/water/LunarEvents.java` | MC, Forge bus | full-moon / eclipse announcements |
| `core/water/WaterPassiveHandler.java` | MC, Forge bus | healer's touch, D9 promotion, conductivity, cleanup |
| `gametest/water/WaterTestPlayers.java` | MC test helper | floor, detached / networked players, water-bender setup |
| `gametest/water/WaterFoundationGameTests.java` | GameTest | registries + config load |
| `gametest/water/WaterProfilesGameTests.java` | GameTest | profile survives death clone + is in saved NBT |
| `gametest/water/WaterSourceGameTests.java` | GameTest | scanner + chi sampler |
| `gametest/water/LunarEventsGameTests.java` | GameTest | announcer targets water benders only; sound resolves |
| `gametest/water/WaterPassiveGameTests.java` | GameTest | healer's touch, consume bonus, D9, conductivity |
| `src/test/java/com/avatarbending/core/water/*Test.java` | JUnit | one per pure class + `WaterPurityTest` |

**GameTest registration (how the existing suites do it, followed exactly):** each GameTest class is
annotated `@GameTestHolder(AvatarBending.MODID)` and `@PrefixGameTestTemplate(false)`; every test method
is `@GameTest(template = "empty")`, which resolves to the existing
`src/main/resources/data/avatarbending/structures/empty.nbt` (a block-free 16x6x12 volume). Forge finds
the holders by annotation scan regardless of package, and `build.gradle`'s `gameTestServer` run already
sets `forge.enabledGameTestNamespaces=avatarbending`. Players are built directly with
`new ServerPlayer(server, level, profile)` (never `makeMockServerPlayerInLevel`, which crashes on join
sync), and — when production code writes to `player.connection` — given a channel-less
`Connection(PacketFlow.SERVERBOUND)` exactly as `verification/ScrollAndEquipGameTests.java` does.

---

### Task 1: Deviations D8-D12, Water registries, creative tab and `WaterConfig`

**Files:**
- Modify: `docs/superpowers/specs/2026-09-17-water-tribes-design.md` (section 2.4 table — append five rows after the D7 row)
- Create: `src/main/java/com/avatarbending/registry/WaterBlocks.java`
- Create: `src/main/java/com/avatarbending/registry/WaterBlockEntities.java`
- Create: `src/main/java/com/avatarbending/registry/WaterItems.java`
- Create: `src/main/java/com/avatarbending/registry/WaterEntities.java`
- Create: `src/main/java/com/avatarbending/registry/WaterSounds.java`
- Create: `src/main/java/com/avatarbending/registry/WaterCreativeTab.java`
- Create: `src/main/java/com/avatarbending/registry/WaterRegistries.java`
- Create: `src/main/java/com/avatarbending/config/WaterConfig.java`
- Modify: `src/main/java/com/avatarbending/AvatarBending.java` (constructor — append two lines)
- Modify: `src/main/resources/assets/avatarbending/lang/en_us.json` (append one key)
- Test: `src/main/java/com/avatarbending/gametest/water/WaterFoundationGameTests.java`

**Interfaces:**
- Consumes: `AvatarBending.MODID`, `AvatarBending.LOGGER`.
- Produces:
  - `WaterBlocks.BLOCKS` (`DeferredRegister<Block>`), `WaterBlockEntities.BLOCK_ENTITIES` (`DeferredRegister<BlockEntityType<?>>`), `WaterItems.ITEMS` (`DeferredRegister<Item>`), `WaterEntities.ENTITIES` (`DeferredRegister<EntityType<?>>`), `WaterSounds.SOUNDS` (`DeferredRegister<SoundEvent>`) — all empty.
  - `WaterCreativeTab.TABS` (`DeferredRegister<CreativeModeTab>`), `WaterCreativeTab.WATER_TRIBES` (`RegistryObject<CreativeModeTab>`, id `avatarbending:water_tribes`, lists every `WaterItems.ITEMS` entry automatically, icon `Items.WATER_BUCKET` until Plan B swaps it for the water skin).
  - `WaterRegistries.register(IEventBus modBus)`.
  - `WaterConfig.SPEC`, `WaterConfig.FILE_NAME = "avatarbending-water-server.toml"`, `WaterConfig.BLOODBENDING_ENABLED` (`BooleanValue`, path `bloodbending.enabled`, default true), `WaterConfig.ECLIPSE_PERIOD_FULL_MOONS` (`IntValue`, path `lunar.eclipse_period_full_moons`, default 8, range 1..64), `WaterConfig.MAX_WATER_EDITS_PER_CAST` (`IntValue`, path `world.max_water_edits_per_cast`, default 64, range 1..4096), `WaterConfig.register()`, and safe readers `static boolean bloodbendingEnabled()`, `static int eclipsePeriod()`, `static int maxWaterEditsPerCast()` (return the default instead of throwing when the config is not loaded, e.g. in JUnit).
  - Lang key `itemGroup.avatarbending.water_tribes`.

**Why an explicit config file name:** Forge 47.4.23's `ConfigTracker.trackConfig` throws
"Config conflict detected!" when two configs share a file name, and the default SERVER name
(`avatarbending-server.toml`) is the one any other plan would also get. `WaterConfig` therefore
registers under `avatarbending-water-server.toml` (verified: `ModLoadingContext.registerConfig(Type, IConfigSpec, String)`).

- [ ] **Step 1: Append D8-D12 to the water spec's deviation table**

In `docs/superpowers/specs/2026-09-17-water-tribes-design.md`, section `### 2.4 Deviations`, insert
these five lines directly after the line that starts with `| **D7** |` (keep the blank line that
follows the table):

```markdown
| **D8** | **Lunar eclipse is a deterministic schedule**: every 8th full moon, night ticks 16000-20000 of that night. | Vanilla has no eclipse. Open item 6 recommends a shortened window over a whole night of total loss; four in-game hours (~3.3 real minutes) keeps the canon "complete loss" without benching the class for a full night. Period is the server config `lunar.eclipse_period_full_moons`. |
| **D9** | **ADEPT tier is granted on learning all five Novice water abilities.** | No spec or plan grants Adept. Promotion is checked once per second, so it also covers `/bending learn` and trial-taught abilities. |
| **D10** | **Masters and elders are interaction blocks with chat dialogue**, not NPC entities. | NPC behaviour is master-spec Phase 5 (ruling P-3). |
| **D11** | **Plantbending costs 16 emeralds** at the banyan elder. | The spec says "purchasable" without a price (ruling P-6). |
| **D12** | **The waterbending submarine is cut.** | Section 8 open item 2 recommends it; only the hull survives as a static wreck idea. |
```

- [ ] **Step 2: Write the failing GameTest**

Create `src/main/java/com/avatarbending/gametest/water/WaterFoundationGameTests.java`:

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.config.WaterConfig;
import com.avatarbending.registry.WaterCreativeTab;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Plan A Task 1: the Water registries and the Water server config actually load in a real server.
 * Shares the "empty" template (data/avatarbending/structures/empty.nbt) like every suite here.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterFoundationGameTests {

    private WaterFoundationGameTests() {}

    @GameTest(template = "empty")
    public static void waterRegistriesAndConfigLoad(GameTestHelper helper) {
        helper.assertTrue(WaterCreativeTab.WATER_TRIBES.isPresent(),
                "the avatarbending:water_tribes creative tab must be registered "
                        + "(WaterRegistries.register must run from the mod constructor)");
        helper.assertTrue(WaterConfig.SPEC.isLoaded(),
                "the Water SERVER config (" + WaterConfig.FILE_NAME + ") must be loaded by the time "
                        + "a server runs tests");
        int period = WaterConfig.ECLIPSE_PERIOD_FULL_MOONS.get();
        helper.assertTrue(period >= 1 && period <= 64,
                "lunar.eclipse_period_full_moons must be in 1..64, got " + period);
        helper.assertTrue(WaterConfig.eclipsePeriod() == period,
                "the safe reader must return the loaded value");
        helper.succeed();
    }
}
```

- [ ] **Step 3: Build to confirm it fails to compile**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew compileJava --console=plain`
Expected: FAIL — `package com.avatarbending.config does not exist` / `cannot find symbol WaterCreativeTab`.

- [ ] **Step 4: Create the five empty registers**

`src/main/java/com/avatarbending/registry/WaterBlocks.java`:

```java
package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/** Every Water Tribe block (Plans B and C add entries here, never to a shared registry class). */
public final class WaterBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, AvatarBending.MODID);

    private WaterBlocks() {}
}
```

`src/main/java/com/avatarbending/registry/WaterBlockEntities.java`:

```java
package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/** Every Water Tribe block entity type (Plans B and C). */
public final class WaterBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, AvatarBending.MODID);

    private WaterBlockEntities() {}
}
```

`src/main/java/com/avatarbending/registry/WaterItems.java`:

```java
package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/** Every Water Tribe item (Plans B and C). Each entry appears in the Water Tribes creative tab. */
public final class WaterItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, AvatarBending.MODID);

    private WaterItems() {}
}
```

`src/main/java/com/avatarbending/registry/WaterEntities.java`:

```java
package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/** Every Water Tribe entity type — koi, constructs, tangle mine (Plans B, C, D). */
public final class WaterEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, AvatarBending.MODID);

    private WaterEntities() {}
}
```

`src/main/java/com/avatarbending/registry/WaterSounds.java`:

```java
package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Every water sound event, ids {@code avatarbending:water.<name>} (Plan B registers them, master
 * spec 10.1 vanilla-first). Plan A's LunarEvents looks up {@code water.full_moon} by id so it
 * compiles before Plan B exists.
 */
public final class WaterSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, AvatarBending.MODID);

    private WaterSounds() {}
}
```

- [ ] **Step 5: Create the creative tab**

`src/main/java/com/avatarbending/registry/WaterCreativeTab.java`:

```java
package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * The single "Water Tribes" creative tab. It lists every entry of {@link WaterItems#ITEMS}
 * automatically, so Plans B and C never edit this file to show an item. While the tab is empty
 * vanilla hides it ({@code CreativeModeTab.shouldDisplay()} returns {@code hasAnyItems()}).
 * Icon is a vanilla water bucket until Plan B swaps in the water skin.
 */
public final class WaterCreativeTab {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, AvatarBending.MODID);

    public static final RegistryObject<CreativeModeTab> WATER_TRIBES = TABS.register("water_tribes",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.avatarbending.water_tribes"))
                    .icon(() -> new ItemStack(Items.WATER_BUCKET))
                    .displayItems((params, output) ->
                            WaterItems.ITEMS.getEntries().forEach(item -> output.accept(item.get())))
                    .build());

    private WaterCreativeTab() {}
}
```

- [ ] **Step 6: Create `WaterRegistries`**

`src/main/java/com/avatarbending/registry/WaterRegistries.java`:

```java
package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import net.minecraftforge.eventbus.api.IEventBus;

/**
 * The one Phase 2 hook in AvatarBending's constructor: registers every Water DeferredRegister.
 * Plans B/C/D add entries to the Water* classes, never lines here or in AvatarBending.
 */
public final class WaterRegistries {
    private WaterRegistries() {}

    public static void register(IEventBus modBus) {
        WaterBlocks.BLOCKS.register(modBus);
        WaterBlockEntities.BLOCK_ENTITIES.register(modBus);
        WaterItems.ITEMS.register(modBus);
        WaterEntities.ENTITIES.register(modBus);
        WaterSounds.SOUNDS.register(modBus);
        WaterCreativeTab.TABS.register(modBus);
        AvatarBending.LOGGER.info("Water registries registered: blocks={}, block_entities={}, items={}, "
                        + "entities={}, sounds={}, tabs={}",
                WaterBlocks.BLOCKS.getEntries().size(),
                WaterBlockEntities.BLOCK_ENTITIES.getEntries().size(),
                WaterItems.ITEMS.getEntries().size(),
                WaterEntities.ENTITIES.getEntries().size(),
                WaterSounds.SOUNDS.getEntries().size(),
                WaterCreativeTab.TABS.getEntries().size());
    }
}
```

- [ ] **Step 7: Create `WaterConfig`**

`src/main/java/com/avatarbending/config/WaterConfig.java`:

```java
package com.avatarbending.config;

import com.avatarbending.AvatarBending;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Water's SERVER config, saved per world as {@value #FILE_NAME} (an explicit name, so it can never
 * collide with another plan's SERVER config — Forge throws "Config conflict detected!" on a
 * duplicate file name).
 *
 * <ul>
 *   <li>{@code bloodbending.enabled} — ruling P-7: when false Hama's scroll never generates, the
 *       scroll refuses and the ability refuses (water spec 2.3 "Config").</li>
 *   <li>{@code lunar.eclipse_period_full_moons} — deviation D8: every Nth full moon is eclipsed.</li>
 *   <li>{@code world.max_water_edits_per_cast} — master spec 5.4 per-ability block cap.</li>
 * </ul>
 */
public final class WaterConfig {
    public static final String FILE_NAME = "avatarbending-water-server.toml";

    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue BLOODBENDING_ENABLED;
    public static final ForgeConfigSpec.IntValue ECLIPSE_PERIOD_FULL_MOONS;
    public static final ForgeConfigSpec.IntValue MAX_WATER_EDITS_PER_CAST;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("bloodbending");
        BLOODBENDING_ENABLED = b
                .comment("Whether bloodbending exists on this server at all. When false, Hama's",
                        "scroll never generates, an existing scroll refuses to teach, and the",
                        "ability refuses to cast.")
                .define("enabled", true);
        b.pop();
        b.push("lunar");
        ECLIPSE_PERIOD_FULL_MOONS = b
                .comment("Deviation D8: every Nth full moon, night ticks 16000-20000 are a lunar",
                        "eclipse and waterbending is lost entirely. 1 = every full moon.")
                .defineInRange("eclipse_period_full_moons", 8, 1, 64);
        b.pop();
        b.push("world");
        MAX_WATER_EDITS_PER_CAST = b
                .comment("Master spec 5.4: the most blocks one water cast may change.")
                .defineInRange("max_water_edits_per_cast", 64, 1, 4096);
        b.pop();
        SPEC = b.build();
    }

    private WaterConfig() {}

    /** Called exactly once, from AvatarBending's constructor. */
    public static void register() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, SPEC, FILE_NAME);
        FMLJavaModLoadingContext.get().getModEventBus().addListener(WaterConfig::onLoad);
    }

    private static void onLoad(ModConfigEvent.Loading event) {
        if (!FILE_NAME.equals(event.getConfig().getFileName())) return;
        AvatarBending.LOGGER.info("Water config loaded: bloodbending.enabled={}, "
                        + "lunar.eclipse_period_full_moons={}, world.max_water_edits_per_cast={}",
                BLOODBENDING_ENABLED.get(), ECLIPSE_PERIOD_FULL_MOONS.get(),
                MAX_WATER_EDITS_PER_CAST.get());
    }

    /** The loaded value, or the default when no server config is loaded (JUnit, early bootstrap). */
    public static boolean bloodbendingEnabled() {
        try {
            return BLOODBENDING_ENABLED.get();
        } catch (IllegalStateException notLoaded) {
            return BLOODBENDING_ENABLED.getDefault();
        }
    }

    public static int eclipsePeriod() {
        try {
            return ECLIPSE_PERIOD_FULL_MOONS.get();
        } catch (IllegalStateException notLoaded) {
            return ECLIPSE_PERIOD_FULL_MOONS.getDefault();
        }
    }

    public static int maxWaterEditsPerCast() {
        try {
            return MAX_WATER_EDITS_PER_CAST.get();
        } catch (IllegalStateException notLoaded) {
            return MAX_WATER_EDITS_PER_CAST.getDefault();
        }
    }
}
```

- [ ] **Step 8: Hook both into `AvatarBending` (append-only, two lines)**

In `src/main/java/com/avatarbending/AvatarBending.java`, the constructor currently ends with
`com.avatarbending.client.vfx.VfxConfig.register();`. Add these two lines directly after it, inside
the constructor, and change nothing else:

```java
        com.avatarbending.registry.WaterRegistries.register(modBus); // Phase 2 water registries
        com.avatarbending.config.WaterConfig.register();             // Phase 2 water server config
```

- [ ] **Step 9: Add the tab's lang key**

In `src/main/resources/assets/avatarbending/lang/en_us.json`, add a comma to the end of the current
last entry line and insert this line just before the closing `}`:

```json
  "itemGroup.avatarbending.water_tribes": "Water Tribes"
```

- [ ] **Step 10: Build**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew build --console=plain`
Expected: `BUILD SUCCESSFUL` (all existing unit tests still pass, including `ClientBoundaryTest`).

- [ ] **Step 11: Run the GameTests and check the log**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew runGameTestServer --console=plain`
Expected: exit 0 and the log line `All 16 required tests passed :)` (15 baseline + 1).

Then: `grep -n "Water registries registered\|Water config loaded" run/logs/latest.log`
Expected: both lines present — `Water registries registered: blocks=0, block_entities=0, items=0, entities=0, sounds=0, tabs=1` and `Water config loaded: bloodbending.enabled=true, lunar.eclipse_period_full_moons=8, world.max_water_edits_per_cast=64`.

- [ ] **Step 12: Prove the GameTest can fail**

Temporarily comment out the line `com.avatarbending.registry.WaterRegistries.register(modBus);` in
`AvatarBending`. Re-run `runGameTestServer` (same command as Step 11). Expected: RED —
`waterregistriesandconfigload` fails with "the avatarbending:water_tribes creative tab must be
registered". Restore the line and re-run to green.

- [ ] **Step 13: Commit**

```bash
git add docs/superpowers/specs/2026-09-17-water-tribes-design.md src/main/java/com/avatarbending/registry/WaterBlocks.java src/main/java/com/avatarbending/registry/WaterBlockEntities.java src/main/java/com/avatarbending/registry/WaterItems.java src/main/java/com/avatarbending/registry/WaterEntities.java src/main/java/com/avatarbending/registry/WaterSounds.java src/main/java/com/avatarbending/registry/WaterCreativeTab.java src/main/java/com/avatarbending/registry/WaterRegistries.java src/main/java/com/avatarbending/config/WaterConfig.java src/main/java/com/avatarbending/AvatarBending.java src/main/resources/assets/avatarbending/lang/en_us.json src/main/java/com/avatarbending/gametest/water/WaterFoundationGameTests.java
git commit -m "feat(water): add Water registries, creative tab, server config and deviations D8-D12

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 2: `WaterPhase`, `LunarCalendar`, `LunarEclipseSchedule` (D8) and `LunarWatch`

Water spec 2.1 "Lunar attunement" (power scales with night and moon phase, "absolute zenith during a
full moon") and "Lunar eclipse" (a complete loss of waterbending), with D8's schedule. Mirrors 1D's
`SolarEclipseSchedule`, but the unit is full moons, not days.

**Vanilla facts this task relies on (verified with `javap -c` on the mapped Forge jar):**
`DimensionType.moonPhase(long)` compiles to `(int)(dayTime / 24000L % 8L + 8L) % 8`;
`LevelTimeAccess.getMoonPhase()` is `dimensionType().moonPhase(dayTime())`; and
`DimensionType.MOON_BRIGHTNESS_PER_PHASE[0] == 1.0f` (the static initialiser stores `fconst_1` at
index 0), so **phase 0 is the full moon** and phase 4 the new moon. Night is `[13000, 23000)` of the
day (contract), midnight is 18000.

**Files:**
- Create: `src/main/java/com/avatarbending/core/water/WaterPhase.java`
- Create: `src/main/java/com/avatarbending/core/water/LunarCalendar.java`
- Create: `src/main/java/com/avatarbending/core/water/LunarEclipseSchedule.java`
- Create: `src/main/java/com/avatarbending/core/water/LunarWatch.java`
- Test: `src/test/java/com/avatarbending/core/water/WaterPhaseTest.java`
- Test: `src/test/java/com/avatarbending/core/water/LunarCalendarTest.java`
- Test: `src/test/java/com/avatarbending/core/water/LunarEclipseScheduleTest.java`
- Test: `src/test/java/com/avatarbending/core/water/LunarWatchTest.java`

**Interfaces:**
- Consumes: nothing.
- Produces (all pure):
  - `enum WaterPhase { LIQUID, ICE, VAPOR }`, `WaterPhase next()`, `String getSerializedName()`, `static WaterPhase byName(String)` (unknown/null → `LIQUID`).
  - `LunarCalendar`: `DAY_LENGTH = 24000L`, `NIGHT_START = 13000L`, `NIGHT_END = 23000L`, `MIDNIGHT = 18000L`; `static int moonPhase(long dayTime)`; `static long timeOfDay(long dayTime)` (`floorMod`); `static long dayIndex(long dayTime)` (`floorDiv`); `static boolean isNight(long)`; `static boolean isFullMoonNight(long)`; `static float nightStrength(long)`; `static float moonFullness(int phase)`.
  - `LunarEclipseSchedule`: `PERIOD_FULL_MOONS = 8`, `WINDOW_START = 16000L`, `WINDOW_END = 20000L`; `static boolean isEclipse(long dayTime)`; `static boolean isEclipse(long dayTime, int periodFullMoons)`; `static long nextFullMoonDay(long dayTime)` (the first full-moon **day index** strictly after the current day).
  - `LunarWatch`: `enum Event { FULL_MOON_RISE, ECLIPSE_START, ECLIPSE_END }`; `record Phase(boolean fullMoonNight, boolean eclipse)` with `static Phase at(long dayTime, int periodFullMoons)`; `static List<Event> between(Phase before, Phase after)` (`before == null` → empty list).

**Numbers, each justified against the spec:**

| Constant | Value | Why |
|---|---|---|
| `nightStrength` | 0 at 13000, 1 at 18000, 0 at 23000 (linear) | contract "0..1 peaking at 18000"; spec "stronger at night" |
| `moonFullness(p)` | `1 - min(p, 8-p)/4` → 1, .75, .5, .25, 0, .25, .5, .75 | contract "1 at 0, 0 at 4"; identical to vanilla's own moon-brightness table |
| eclipse full moon | the **8th, 16th, ...** full moon (full-moon index `% 8 == 7`, first on day 56) | D8 "every 8th full moon"; counting day 0 as the 1st means a brand-new world is never eclipsed on its first night |
| eclipse window | ticks 16000-20000 of that night | D8 / ruling P-4 (shortened per spec open item 6) |

- [ ] **Step 1: Write the failing tests**

`src/test/java/com/avatarbending/core/water/WaterPhaseTest.java`:

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WaterPhaseTest {
    @Test
    void nextCyclesLiquidIceVaporLiquid() {
        assertEquals(WaterPhase.ICE, WaterPhase.LIQUID.next());
        assertEquals(WaterPhase.VAPOR, WaterPhase.ICE.next());
        assertEquals(WaterPhase.LIQUID, WaterPhase.VAPOR.next());
    }

    @Test
    void serializedNamesRoundTrip() {
        for (WaterPhase p : WaterPhase.values()) {
            assertEquals(p, WaterPhase.byName(p.getSerializedName()));
        }
    }

    @Test
    void unknownNameFallsBackToLiquid() {
        assertEquals(WaterPhase.LIQUID, WaterPhase.byName("plasma"));
        assertEquals(WaterPhase.LIQUID, WaterPhase.byName(null));
    }
}
```

`src/test/java/com/avatarbending/core/water/LunarCalendarTest.java`:

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LunarCalendarTest {
    private static final long DAY = 24000L;

    @Test
    void moonPhaseMatchesVanillaKnownValues() {
        assertEquals(0, LunarCalendar.moonPhase(0L));
        assertEquals(0, LunarCalendar.moonPhase(23999L));
        assertEquals(1, LunarCalendar.moonPhase(DAY));
        assertEquals(7, LunarCalendar.moonPhase(7 * DAY));
        assertEquals(0, LunarCalendar.moonPhase(8 * DAY));
        assertEquals(4, LunarCalendar.moonPhase(4 * DAY + 18000L));
    }

    @Test
    void moonPhaseUsesVanillaTruncationForNegativeTimes() {
        // vanilla: (int)(dayTime / 24000L % 8L + 8L) % 8 truncates toward zero
        assertEquals(0, LunarCalendar.moonPhase(-1L));
        assertEquals(7, LunarCalendar.moonPhase(-DAY));
    }

    @Test
    void nightIsThirteenThousandToTwentyThreeThousand() {
        assertFalse(LunarCalendar.isNight(12999L));
        assertTrue(LunarCalendar.isNight(13000L));
        assertTrue(LunarCalendar.isNight(22999L));
        assertFalse(LunarCalendar.isNight(23000L));
        assertTrue(LunarCalendar.isNight(5 * DAY + 18000L));
    }

    @Test
    void nightStrengthPeaksAtMidnight() {
        assertEquals(0f, LunarCalendar.nightStrength(6000L), 1e-6f);
        assertEquals(0f, LunarCalendar.nightStrength(13000L), 1e-6f);
        assertEquals(1f, LunarCalendar.nightStrength(18000L), 1e-6f);
        assertEquals(0.5f, LunarCalendar.nightStrength(15500L), 1e-6f);
        assertEquals(0.5f, LunarCalendar.nightStrength(20500L), 1e-6f);
    }

    @Test
    void fullMoonNightNeedsBothPhaseZeroAndNight() {
        assertTrue(LunarCalendar.isFullMoonNight(18000L));
        assertFalse(LunarCalendar.isFullMoonNight(6000L));
        assertFalse(LunarCalendar.isFullMoonNight(DAY + 18000L));
        assertTrue(LunarCalendar.isFullMoonNight(8 * DAY + 14000L));
    }

    @Test
    void moonFullnessIsOneAtFullAndZeroAtNew() {
        assertEquals(1f, LunarCalendar.moonFullness(0), 1e-6f);
        assertEquals(0.75f, LunarCalendar.moonFullness(1), 1e-6f);
        assertEquals(0f, LunarCalendar.moonFullness(4), 1e-6f);
        assertEquals(0.75f, LunarCalendar.moonFullness(7), 1e-6f);
        assertEquals(1f, LunarCalendar.moonFullness(8), 1e-6f);
    }

    @Test
    void dayIndexAndTimeOfDayFloor() {
        assertEquals(3L, LunarCalendar.dayIndex(3 * DAY + 5L));
        assertEquals(5L, LunarCalendar.timeOfDay(3 * DAY + 5L));
        assertEquals(-1L, LunarCalendar.dayIndex(-1L));
        assertEquals(23999L, LunarCalendar.timeOfDay(-1L));
    }
}
```

`src/test/java/com/avatarbending/core/water/LunarEclipseScheduleTest.java`:

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LunarEclipseScheduleTest {
    private static final long DAY = 24000L;
    /** Full moons fall on days 0, 8, 16, ...; the 8th full moon is day 56. */
    private static final long FIRST_ECLIPSE_DAY = 56L;

    @Test
    void theEighthFullMoonIsEclipsedInsideTheWindow() {
        assertTrue(LunarEclipseSchedule.isEclipse(FIRST_ECLIPSE_DAY * DAY + 16000L));
        assertTrue(LunarEclipseSchedule.isEclipse(FIRST_ECLIPSE_DAY * DAY + 19999L));
    }

    @Test
    void theWindowIsHalfOpen() {
        assertFalse(LunarEclipseSchedule.isEclipse(FIRST_ECLIPSE_DAY * DAY + 15999L));
        assertFalse(LunarEclipseSchedule.isEclipse(FIRST_ECLIPSE_DAY * DAY + 20000L));
    }

    @Test
    void aNewWorldsFirstFullMoonIsNotEclipsed() {
        assertFalse(LunarEclipseSchedule.isEclipse(18000L));
    }

    @Test
    void otherFullMoonsAreNotEclipsed() {
        assertFalse(LunarEclipseSchedule.isEclipse(48L * DAY + 18000L));
        assertFalse(LunarEclipseSchedule.isEclipse(64L * DAY + 18000L));
    }

    @Test
    void theSixteenthFullMoonIsEclipsed() {
        assertTrue(LunarEclipseSchedule.isEclipse(120L * DAY + 18000L));
    }

    @Test
    void nonFullMoonNightsAreNeverEclipsed() {
        assertFalse(LunarEclipseSchedule.isEclipse((FIRST_ECLIPSE_DAY + 1) * DAY + 18000L));
    }

    @Test
    void aPeriodOfOneEclipsesEveryFullMoon() {
        assertTrue(LunarEclipseSchedule.isEclipse(18000L, 1));
        assertTrue(LunarEclipseSchedule.isEclipse(8 * DAY + 18000L, 1));
    }

    @Test
    void negativeTimesAndBadPeriodsAreNeverEclipsed() {
        assertFalse(LunarEclipseSchedule.isEclipse(-DAY + 18000L));
        assertFalse(LunarEclipseSchedule.isEclipse(FIRST_ECLIPSE_DAY * DAY + 18000L, 0));
    }

    @Test
    void nextFullMoonDayIsStrictlyAfterToday() {
        assertEquals(8L, LunarEclipseSchedule.nextFullMoonDay(0L));
        assertEquals(8L, LunarEclipseSchedule.nextFullMoonDay(18000L));
        assertEquals(8L, LunarEclipseSchedule.nextFullMoonDay(7 * DAY + 23999L));
        assertEquals(16L, LunarEclipseSchedule.nextFullMoonDay(8 * DAY + 18000L));
    }
}
```

`src/test/java/com/avatarbending/core/water/LunarWatchTest.java`:

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LunarWatchTest {
    private static final long DAY = 24000L;

    @Test
    void firstObservationFiresNothing() {
        assertEquals(List.of(), LunarWatch.between(null, LunarWatch.Phase.at(18000L, 8)));
    }

    @Test
    void enteringAFullMoonNightFiresFullMoonRiseOnce() {
        LunarWatch.Phase dusk = LunarWatch.Phase.at(12980L, 8);
        LunarWatch.Phase night = LunarWatch.Phase.at(13000L, 8);
        LunarWatch.Phase later = LunarWatch.Phase.at(13020L, 8);
        assertEquals(List.of(LunarWatch.Event.FULL_MOON_RISE), LunarWatch.between(dusk, night));
        assertEquals(List.of(), LunarWatch.between(night, later));
    }

    @Test
    void aNonFullMoonNightFiresNothing() {
        assertEquals(List.of(), LunarWatch.between(
                LunarWatch.Phase.at(DAY + 12980L, 8), LunarWatch.Phase.at(DAY + 13000L, 8)));
    }

    @Test
    void eclipseStartAndEndAreBothReported() {
        long d = 56L * DAY;
        assertEquals(List.of(LunarWatch.Event.ECLIPSE_START), LunarWatch.between(
                LunarWatch.Phase.at(d + 15980L, 8), LunarWatch.Phase.at(d + 16000L, 8)));
        assertEquals(List.of(LunarWatch.Event.ECLIPSE_END), LunarWatch.between(
                LunarWatch.Phase.at(d + 19980L, 8), LunarWatch.Phase.at(d + 20000L, 8)));
    }

    @Test
    void jumpingStraightIntoAnEclipseReportsRiseAndStart() {
        long d = 56L * DAY;
        assertEquals(List.of(LunarWatch.Event.FULL_MOON_RISE, LunarWatch.Event.ECLIPSE_START),
                LunarWatch.between(LunarWatch.Phase.at(d + 6000L, 8),
                        LunarWatch.Phase.at(d + 17000L, 8)));
    }
}
```

- [ ] **Step 2: Run them to make sure they fail**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew test --tests '*WaterPhaseTest*' --tests '*LunarCalendarTest*' --tests '*LunarEclipseScheduleTest*' --tests '*LunarWatchTest*' --console=plain`
Expected: FAIL — compilation errors, `cannot find symbol` for `WaterPhase`, `LunarCalendar`, `LunarEclipseSchedule`, `LunarWatch`.

- [ ] **Step 3: Implement `WaterPhase`**

`src/main/java/com/avatarbending/core/water/WaterPhase.java`:

```java
package com.avatarbending.core.water;

import java.util.Locale;

/**
 * The three states of water. Water spec section 1: "the mark of a master waterbender is the
 * ability to swiftly change from one state of water to another" — Pakku's deflect, freeze, slide.
 * Pure: no Minecraft types.
 */
public enum WaterPhase {
    LIQUID, ICE, VAPOR;

    /** LIQUID -> ICE -> VAPOR -> LIQUID (Phase Change #13 L re-phases along this cycle). */
    public WaterPhase next() {
        WaterPhase[] all = values();
        return all[(ordinal() + 1) % all.length];
    }

    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static WaterPhase byName(String name) {
        if (name == null) return LIQUID;
        for (WaterPhase p : values()) {
            if (p.getSerializedName().equals(name.toLowerCase(Locale.ROOT))) return p;
        }
        return LIQUID;
    }
}
```

- [ ] **Step 4: Implement `LunarCalendar`**

`src/main/java/com/avatarbending/core/water/LunarCalendar.java`:

```java
package com.avatarbending.core.water;

/**
 * Moon and night arithmetic for water spec 2.1 "Lunar attunement": "the moon was the first
 * waterbender; power is stronger at night, at its absolute zenith during a full moon". Uses
 * vanilla's own moon formula so the sky and the mod always agree. Pure: no Minecraft types.
 */
public final class LunarCalendar {
    public static final long DAY_LENGTH = 24000L;
    public static final long NIGHT_START = 13000L;
    public static final long NIGHT_END = 23000L;
    public static final long MIDNIGHT = 18000L;

    private LunarCalendar() {}

    /** 0 = full moon, 4 = new moon. Byte-for-byte vanilla DimensionType.moonPhase(long). */
    public static int moonPhase(long dayTime) {
        return (int) (dayTime / DAY_LENGTH % 8L + 8L) % 8;
    }

    public static long timeOfDay(long dayTime) {
        return Math.floorMod(dayTime, DAY_LENGTH);
    }

    public static long dayIndex(long dayTime) {
        return Math.floorDiv(dayTime, DAY_LENGTH);
    }

    public static boolean isNight(long dayTime) {
        long t = timeOfDay(dayTime);
        return t >= NIGHT_START && t < NIGHT_END;
    }

    public static boolean isFullMoonNight(long dayTime) {
        return isNight(dayTime) && moonPhase(dayTime) == 0;
    }

    /** 0 outside the night, rising linearly to 1 at midnight (18000) and back to 0 at 23000. */
    public static float nightStrength(long dayTime) {
        if (!isNight(dayTime)) return 0f;
        long t = timeOfDay(dayTime);
        float halfNight = (NIGHT_END - NIGHT_START) / 2f;
        return 1f - Math.abs(t - MIDNIGHT) / halfNight;
    }

    /** 1 at the full moon (phase 0), 0 at the new moon (phase 4); vanilla's brightness table. */
    public static float moonFullness(int phase) {
        int p = Math.floorMod(phase, 8);
        return 1f - Math.min(p, 8 - p) / 4f;
    }
}
```

- [ ] **Step 5: Implement `LunarEclipseSchedule`**

`src/main/java/com/avatarbending/core/water/LunarEclipseSchedule.java`:

```java
package com.avatarbending.core.water;

/**
 * Deviation D8 (ruling P-4). Vanilla has no eclipse, so the mod defines one: every
 * {@link #PERIOD_FULL_MOONS}th full moon (the 8th, 16th, ... counting day 0 as the first), night
 * ticks {@link #WINDOW_START}-{@link #WINDOW_END} of that night. Water spec 2.1 "Lunar eclipse": the
 * moon's absence is a complete loss of waterbending. The window is shortened per spec open item 6.
 * The period is configurable (WaterConfig lunar.eclipse_period_full_moons); callers that know the
 * config pass it to the two-argument overload. Pure: no Minecraft types.
 */
public final class LunarEclipseSchedule {
    public static final int PERIOD_FULL_MOONS = 8;
    public static final long WINDOW_START = 16000L;
    public static final long WINDOW_END = 20000L;

    private LunarEclipseSchedule() {}

    public static boolean isEclipse(long dayTime) {
        return isEclipse(dayTime, PERIOD_FULL_MOONS);
    }

    public static boolean isEclipse(long dayTime, int periodFullMoons) {
        if (dayTime < 0L || periodFullMoons < 1) return false;
        if (LunarCalendar.moonPhase(dayTime) != 0) return false;
        long t = LunarCalendar.timeOfDay(dayTime);
        if (t < WINDOW_START || t >= WINDOW_END) return false;
        long fullMoonIndex = LunarCalendar.dayIndex(dayTime) / 8L;
        return fullMoonIndex % periodFullMoons == periodFullMoons - 1;
    }

    /**
     * The day index (dayTime / 24000) of the first full moon strictly after the current day.
     * Used for "stripped until the next full moon" (water spec 6, harming the koi).
     */
    public static long nextFullMoonDay(long dayTime) {
        long day = LunarCalendar.dayIndex(dayTime);
        return (Math.floorDiv(day, 8L) + 1L) * 8L;
    }
}
```

- [ ] **Step 6: Implement `LunarWatch`**

`src/main/java/com/avatarbending/core/water/LunarWatch.java`:

```java
package com.avatarbending.core.water;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure transition detection for LunarEvents: compares the lunar state at two observations and
 * reports the full-moon rise and eclipse start/end between them. A null "before" (first
 * observation after server start) reports nothing, so a restart never replays an announcement.
 */
public final class LunarWatch {
    public enum Event { FULL_MOON_RISE, ECLIPSE_START, ECLIPSE_END }

    public record Phase(boolean fullMoonNight, boolean eclipse) {
        public static Phase at(long dayTime, int periodFullMoons) {
            return new Phase(LunarCalendar.isFullMoonNight(dayTime),
                    LunarEclipseSchedule.isEclipse(dayTime, periodFullMoons));
        }
    }

    private LunarWatch() {}

    public static List<Event> between(Phase before, Phase after) {
        List<Event> events = new ArrayList<>();
        if (before == null || after == null) return events;
        if (!before.fullMoonNight() && after.fullMoonNight()) events.add(Event.FULL_MOON_RISE);
        if (!before.eclipse() && after.eclipse()) events.add(Event.ECLIPSE_START);
        if (before.eclipse() && !after.eclipse()) events.add(Event.ECLIPSE_END);
        return events;
    }
}
```

- [ ] **Step 7: Run the tests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew test --tests '*WaterPhaseTest*' --tests '*LunarCalendarTest*' --tests '*LunarEclipseScheduleTest*' --tests '*LunarWatchTest*' --console=plain`
Expected: PASS, 24 tests (3 + 7 + 9 + 5), zero failures.

- [ ] **Step 8: Prove the eclipse tests can fail**

In `LunarEclipseSchedule.isEclipse(long, int)` temporarily change `== periodFullMoons - 1` to `== 0`.
Re-run the Step 7 command. Expected: RED — `theEighthFullMoonIsEclipsedInsideTheWindow` and
`aNewWorldsFirstFullMoonIsNotEclipsed` fail. Restore and re-run to green.

- [ ] **Step 9: Commit**

```bash
git add src/main/java/com/avatarbending/core/water/WaterPhase.java src/main/java/com/avatarbending/core/water/LunarCalendar.java src/main/java/com/avatarbending/core/water/LunarEclipseSchedule.java src/main/java/com/avatarbending/core/water/LunarWatch.java src/test/java/com/avatarbending/core/water/WaterPhaseTest.java src/test/java/com/avatarbending/core/water/LunarCalendarTest.java src/test/java/com/avatarbending/core/water/LunarEclipseScheduleTest.java src/test/java/com/avatarbending/core/water/LunarWatchTest.java
git commit -m "feat(water): add lunar calendar, D8 eclipse schedule and lunar transition watch

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 3: `WaterIds` and `WaterSourceRules` — the source-proximity rules

Water spec 2.1 "Water source proximity": "a scaling radius check on water, ice, snow, cauldrons,
rain and the water skin. Away from all of it, only Ice Claws and Ice Breath remain usable, both via
condensation." Ice Claws (#5): "uses very little water, so it is the one attack that works off pure
condensation". Plantbending (#15) draws water out of plants.

**Files:**
- Create: `src/main/java/com/avatarbending/core/water/WaterIds.java`
- Create: `src/main/java/com/avatarbending/core/water/WaterSourceRules.java`
- Test: `src/test/java/com/avatarbending/core/water/WaterIdsTest.java`
- Test: `src/test/java/com/avatarbending/core/water/WaterSourceRulesTest.java`

**Interfaces:**
- Consumes: nothing.
- Produces (pure):
  - `WaterIds`: `NAMESPACE_PREFIX = "avatarbending:"`; `static String path(String id)` (strips our prefix only, null → `""`); `static boolean inFamily(String id, String root)` (path equals `root` or starts with `root + "_"`).
  - `WaterSourceRules.SourceKind { WATER_SOURCE, FLOWING_WATER, ICE, SNOW, CAULDRON, RAIN, WATER_SKIN, PLANT, CONDENSATION }`.
  - `record WaterSourceRules.SourceReport(Set<SourceKind> kinds, double nearestDistance)` — the compact constructor copies `kinds` into an unmodifiable `EnumSet` view (null → empty) and turns NaN/negative distance into `+∞`; methods `boolean has(SourceKind)`, `boolean hasBulk()`; `static SourceReport none()`. `nearestDistance` = distance to the nearest **bulk block** (WATER_SOURCE, FLOWING_WATER, ICE, SNOW, CAULDRON), `+∞` if none.
  - Constants `BULK_KINDS` (WATER_SOURCE, FLOWING_WATER, ICE, SNOW, CAULDRON, RAIN, WATER_SKIN), `BULK_BLOCK_KINDS` (the first five), `CONDENSATION_FAMILIES = Set.of("ice_claws", "ice_breath")`, `PLANT_FAMILIES = Set.of("plantbending")`, `SOURCE_FREE_FAMILIES = Set.of("bloodbending", "phase_change")`.
  - `static boolean isBulkBlockKind(SourceKind)`; `static boolean canDraw(String abilityFamily, SourceReport)`; `static float volumeScale(SourceReport)`.
- `canDraw` takes the **family root** (`Ability.family()` per 1D ruling R-INPUT), namespaced or bare.

**Numbers:**

| Rule | Value | Why |
|---|---|---|
| bulk block scale | `clamp(1.25 - d/8, 0.5, 1.0)` → full within 2 blocks, 0.5 from 6 blocks | "power scales with water in the vicinity" |
| rain / snowfall | 0.8 | "every ability may draw from the weather with no source block" — plenty, but not a lake |
| water skin | 0.6 | a carried pouch (8 charges, Plan B) — a traveller's supply, not a river |
| plants | 0.5 | plantbending "water extraction from plants" — modest |
| condensation only | 0.25 | Ice Claws "uses very little water" |
| source-free families | `bloodbending`, `phase_change` | bloodbending bends the target's own blood; Phase Change re-phases constructs the bender already holds (Ruling A-2) |

- [ ] **Step 1: Write the failing tests**

`src/test/java/com/avatarbending/core/water/WaterIdsTest.java`:

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WaterIdsTest {
    @Test
    void pathStripsOnlyOurNamespace() {
        assertEquals("water_whip", WaterIds.path("avatarbending:water_whip"));
        assertEquals("water_whip", WaterIds.path("water_whip"));
        assertEquals("minecraft:water", WaterIds.path("minecraft:water"));
        assertEquals("", WaterIds.path(null));
    }

    @Test
    void familyMatchesRootAndVariantsButNotLookalikes() {
        assertTrue(WaterIds.inFamily("avatarbending:ice_sled", "ice_sled"));
        assertTrue(WaterIds.inFamily("avatarbending:ice_sled_mist_step", "ice_sled"));
        assertFalse(WaterIds.inFamily("avatarbending:ice_sledge", "ice_sled"));
        assertFalse(WaterIds.inFamily("avatarbending:water_whip", "ice_sled"));
    }
}
```

`src/test/java/com/avatarbending/core/water/WaterSourceRulesTest.java`:

```java
package com.avatarbending.core.water;

import com.avatarbending.core.water.WaterSourceRules.SourceKind;
import com.avatarbending.core.water.WaterSourceRules.SourceReport;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class WaterSourceRulesTest {
    private static SourceReport report(double distance, SourceKind... kinds) {
        return new SourceReport(kinds.length == 0 ? Set.of() : EnumSet.of(kinds[0], kinds), distance);
    }

    @Test
    void condensationAloneOnlyFeedsIceClawsAndIceBreath() {
        SourceReport air = report(Double.POSITIVE_INFINITY, SourceKind.CONDENSATION);
        assertTrue(WaterSourceRules.canDraw("ice_claws", air));
        assertTrue(WaterSourceRules.canDraw("avatarbending:ice_breath", air));
        assertFalse(WaterSourceRules.canDraw("water_bullet", air));
        assertFalse(WaterSourceRules.canDraw("water_whip", air));
        assertFalse(WaterSourceRules.canDraw("healing", air));
    }

    @Test
    void anyBulkSourceFeedsEveryFamily() {
        for (SourceKind bulk : WaterSourceRules.BULK_KINDS) {
            SourceReport r = report(1.0, bulk);
            assertTrue(WaterSourceRules.canDraw("water_bullet", r), bulk.name());
            assertTrue(WaterSourceRules.canDraw("water_spout", r), bulk.name());
        }
    }

    @Test
    void plantsFeedOnlyPlantbending() {
        SourceReport garden = report(2.0, SourceKind.PLANT, SourceKind.CONDENSATION);
        assertTrue(WaterSourceRules.canDraw("plantbending", garden));
        assertFalse(WaterSourceRules.canDraw("water_whip", garden));
    }

    @Test
    void bloodbendingAndPhaseChangeNeedNoSource() {
        assertTrue(WaterSourceRules.canDraw("bloodbending", SourceReport.none()));
        assertTrue(WaterSourceRules.canDraw("phase_change", SourceReport.none()));
        assertFalse(WaterSourceRules.canDraw("ice_claws", SourceReport.none()));
    }

    @Test
    void nullReportDrawsNothing() {
        assertFalse(WaterSourceRules.canDraw("water_whip", null));
        assertEquals(0f, WaterSourceRules.volumeScale(null), 1e-6f);
    }

    @Test
    void volumeScaleFallsOffWithDistanceToTheNearestBlock() {
        assertEquals(1.0f, WaterSourceRules.volumeScale(report(0.5, SourceKind.WATER_SOURCE)), 1e-6f);
        assertEquals(1.0f, WaterSourceRules.volumeScale(report(2.0, SourceKind.ICE)), 1e-6f);
        assertEquals(0.75f, WaterSourceRules.volumeScale(report(4.0, SourceKind.SNOW)), 1e-6f);
        assertEquals(0.5f, WaterSourceRules.volumeScale(report(7.0, SourceKind.CAULDRON)), 1e-6f);
    }

    @Test
    void volumeScaleTakesTheBestAvailableSource() {
        assertEquals(0.8f, WaterSourceRules.volumeScale(
                report(Double.POSITIVE_INFINITY, SourceKind.RAIN, SourceKind.CONDENSATION)), 1e-6f);
        assertEquals(0.6f, WaterSourceRules.volumeScale(
                report(Double.POSITIVE_INFINITY, SourceKind.WATER_SKIN)), 1e-6f);
        assertEquals(0.25f, WaterSourceRules.volumeScale(
                report(Double.POSITIVE_INFINITY, SourceKind.CONDENSATION)), 1e-6f);
        assertEquals(0f, WaterSourceRules.volumeScale(SourceReport.none()), 1e-6f);
    }

    @Test
    void reportIsImmutableAndSanitised() {
        SourceReport r = new SourceReport(null, Double.NaN);
        assertTrue(r.kinds().isEmpty());
        assertEquals(Double.POSITIVE_INFINITY, r.nearestDistance());
        assertThrows(UnsupportedOperationException.class,
                () -> report(1.0, SourceKind.ICE).kinds().add(SourceKind.RAIN));
    }

    @Test
    void hasBulkIgnoresPlantAndCondensation() {
        assertFalse(report(1.0, SourceKind.PLANT, SourceKind.CONDENSATION).hasBulk());
        assertTrue(report(1.0, SourceKind.FLOWING_WATER).hasBulk());
    }
}
```

- [ ] **Step 2: Run them to make sure they fail**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew test --tests '*WaterIdsTest*' --tests '*WaterSourceRulesTest*' --console=plain`
Expected: FAIL — `cannot find symbol` for `WaterIds` / `WaterSourceRules`.

- [ ] **Step 3: Implement `WaterIds`**

`src/main/java/com/avatarbending/core/water/WaterIds.java`:

```java
package com.avatarbending.core.water;

/**
 * Ability-id helpers shared by the water rules. Ability ids are stored namespaced
 * ("avatarbending:water_whip"); the contract's family lists are bare paths. Pure.
 */
public final class WaterIds {
    public static final String NAMESPACE_PREFIX = "avatarbending:";

    private WaterIds() {}

    public static String path(String id) {
        if (id == null) return "";
        return id.startsWith(NAMESPACE_PREFIX) ? id.substring(NAMESPACE_PREFIX.length()) : id;
    }

    /** True for the family root itself and its variants ("ice_sled", "ice_sled_ramp"). */
    public static boolean inFamily(String id, String root) {
        String p = path(id);
        return p.equals(root) || p.startsWith(root + "_");
    }
}
```

- [ ] **Step 4: Implement `WaterSourceRules`**

`src/main/java/com/avatarbending/core/water/WaterSourceRules.java`:

```java
package com.avatarbending.core.water;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * Water spec 2.1 "Water source proximity" — canon's defining weakness: power scales with water in
 * the vicinity. WaterSourceScanner builds a {@link SourceReport} from the world; abilities (Plan D)
 * ask {@link #canDraw} and scale their mass by {@link #volumeScale}. Pure: no Minecraft types.
 */
public final class WaterSourceRules {
    public enum SourceKind {
        WATER_SOURCE, FLOWING_WATER, ICE, SNOW, CAULDRON, RAIN, WATER_SKIN, PLANT, CONDENSATION
    }

    /** Sources any water ability can draw from. */
    public static final Set<SourceKind> BULK_KINDS = Collections.unmodifiableSet(EnumSet.of(
            SourceKind.WATER_SOURCE, SourceKind.FLOWING_WATER, SourceKind.ICE, SourceKind.SNOW,
            SourceKind.CAULDRON, SourceKind.RAIN, SourceKind.WATER_SKIN));
    /** Bulk sources that are blocks in the world, and so have a distance. */
    public static final Set<SourceKind> BULK_BLOCK_KINDS = Collections.unmodifiableSet(EnumSet.of(
            SourceKind.WATER_SOURCE, SourceKind.FLOWING_WATER, SourceKind.ICE, SourceKind.SNOW,
            SourceKind.CAULDRON));
    /** Canon: Ice Claws "uses very little water"; Ice Breath condenses vapor from the air. */
    public static final Set<String> CONDENSATION_FAMILIES = Set.of("ice_claws", "ice_breath");
    /** Plantbending #15 draws water out of plants. */
    public static final Set<String> PLANT_FAMILIES = Set.of("plantbending");
    /** Bloodbending bends the target's own blood; Phase Change re-phases water already held. */
    public static final Set<String> SOURCE_FREE_FAMILIES = Set.of("bloodbending", "phase_change");

    public static final float RAIN_SCALE = 0.8f;
    public static final float WATER_SKIN_SCALE = 0.6f;
    public static final float PLANT_SCALE = 0.5f;
    public static final float CONDENSATION_SCALE = 0.25f;

    /**
     * @param nearestDistance blocks from the player to the nearest bulk block source
     *                        (WATER_SOURCE, FLOWING_WATER, ICE, SNOW, CAULDRON); +infinity if none.
     */
    public record SourceReport(Set<SourceKind> kinds, double nearestDistance) {
        public SourceReport {
            EnumSet<SourceKind> copy = EnumSet.noneOf(SourceKind.class);
            if (kinds != null) copy.addAll(kinds);
            kinds = Collections.unmodifiableSet(copy);
            if (Double.isNaN(nearestDistance) || nearestDistance < 0) {
                nearestDistance = Double.POSITIVE_INFINITY;
            }
        }

        public static SourceReport none() {
            return new SourceReport(Set.of(), Double.POSITIVE_INFINITY);
        }

        public boolean has(SourceKind kind) {
            return kinds.contains(kind);
        }

        public boolean hasBulk() {
            for (SourceKind k : kinds) if (BULK_KINDS.contains(k)) return true;
            return false;
        }
    }

    private WaterSourceRules() {}

    public static boolean isBulkBlockKind(SourceKind kind) {
        return BULK_BLOCK_KINDS.contains(kind);
    }

    /** @param abilityFamily the family root id, namespaced or bare ("avatarbending:ice_claws"). */
    public static boolean canDraw(String abilityFamily, SourceReport report) {
        if (report == null) return false;
        String family = WaterIds.path(abilityFamily);
        if (SOURCE_FREE_FAMILIES.contains(family)) return true;
        if (report.hasBulk()) return true;
        if (CONDENSATION_FAMILIES.contains(family) && report.has(SourceKind.CONDENSATION)) return true;
        return PLANT_FAMILIES.contains(family) && report.has(SourceKind.PLANT);
    }

    /** 0..1 multiplier on how much water a cast can gather; the best available source wins. */
    public static float volumeScale(SourceReport report) {
        if (report == null) return 0f;
        float best = 0f;
        boolean anyBlock = false;
        for (SourceKind k : report.kinds()) if (isBulkBlockKind(k)) anyBlock = true;
        if (anyBlock) {
            float byDistance = (float) (1.25 - report.nearestDistance() / 8.0);
            best = Math.max(best, Math.max(0.5f, Math.min(1.0f, byDistance)));
        }
        if (report.has(SourceKind.RAIN)) best = Math.max(best, RAIN_SCALE);
        if (report.has(SourceKind.WATER_SKIN)) best = Math.max(best, WATER_SKIN_SCALE);
        if (report.has(SourceKind.PLANT)) best = Math.max(best, PLANT_SCALE);
        if (report.has(SourceKind.CONDENSATION)) best = Math.max(best, CONDENSATION_SCALE);
        return best;
    }
}
```

- [ ] **Step 5: Run the tests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew test --tests '*WaterIdsTest*' --tests '*WaterSourceRulesTest*' --console=plain`
Expected: PASS, 11 tests (2 + 9).

- [ ] **Step 6: Prove the condensation rule can fail**

In `canDraw`, temporarily replace `CONDENSATION_FAMILIES.contains(family) && report.has(SourceKind.CONDENSATION)`
with `report.has(SourceKind.CONDENSATION)`. Re-run Step 5. Expected: RED —
`condensationAloneOnlyFeedsIceClawsAndIceBreath` fails on `water_bullet`. Restore; green.

- [ ] **Step 7: Commit**

```bash
git add src/main/java/com/avatarbending/core/water/WaterIds.java src/main/java/com/avatarbending/core/water/WaterSourceRules.java src/test/java/com/avatarbending/core/water/WaterIdsTest.java src/test/java/com/avatarbending/core/water/WaterSourceRulesTest.java
git commit -m "feat(water): add water source kinds, draw rules and volume scaling

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 4: `WaterChiConditions` — water's chi, cost and construct multipliers

Water spec section 1 chi conditions table, verbatim: **stronger** — night; absolute zenith at full
moon; rain and snow; cold biomes and winter; standing in or adjacent to water. **Weaker** — hot/dry
biomes, desert, nether; no water source in range. **Negated** — lunar eclipse. Plus passives
"Lunar attunement" ("chi regen and construct size scale with moon phase and with night; at full moon,
ability cost drops sharply and construct mass roughly doubles"), "Lunar eclipse", "Rain and snow"
("chi regen bonus. Snow and cold biomes give a smaller standing bonus") and section 6's temporary
lunar blessing from the Spirit Oasis offering; spec 4's Northern Water Warrior set ("chi regen at
night"). Mirrors 1D Task 4's `FireChiConditions` shape: one `Inputs` record of booleans gathered by a
sampler, one pure `multiplier`, a clamp floor and ceiling.

**Files:**
- Create: `src/main/java/com/avatarbending/core/water/WaterChiConditions.java`
- Test: `src/test/java/com/avatarbending/core/water/WaterChiConditionsTest.java`

**Interfaces:**
- Consumes: `LunarCalendar.nightStrength/moonPhase/moonFullness`, `LunarEclipseSchedule.isEclipse(long, int)`, `LunarEclipseSchedule.PERIOD_FULL_MOONS`.
- Produces (pure):
  - `record WaterChiConditions.Inputs(long dayTime, boolean raining, boolean snowing, boolean coldBiome, boolean hotBiome, boolean nether, boolean inOrAdjacentWater, boolean anySourceInRange, boolean oasisBlessing, boolean northernWarriorArmorAtNight, boolean eclipseStripped)` — exactly the contract's field order.
  - `static boolean negated(Inputs)` / `negated(Inputs, int periodFullMoons)` — eclipse or stripped.
  - `static float multiplier(Inputs)` / `multiplier(Inputs, int periodFullMoons)` — 0 when negated, else clamped to `[MIN_MULTIPLIER, MAX_MULTIPLIER]`.
  - `static float costMultiplier(Inputs)` — ≈0.5 at full-moon midnight, 1.0 by day.
  - `static float constructScale(Inputs)` / `constructScale(Inputs, int periodFullMoons)` — 2.0 at full-moon midnight, 1.0 by day, 0 when negated (constructs collapse).
  - Constants below, all `public static final float`.

**Numbers, each justified against the spec wording:**

| Constant | Value | Why |
|---|---|---|
| base | 1.0 by day | water is not named weaker by day, only stronger at night |
| `NIGHT_BONUS` | +0.4 × nightStrength | "stronger at night" — even a new moon helps |
| `FULL_MOON_BONUS` | +0.6 × fullness × nightStrength | "absolute zenith at full moon" → full-moon midnight = 2.0, twice the day |
| `PRECIPITATION_BONUS` | +0.3 (rain **or** snowfall, not both) | "chi regen bonus" during precipitation |
| `COLD_BIOME_BONUS` | +0.15 | "a smaller standing bonus" — half the precipitation bonus |
| `WATER_CONTACT_BONUS` | +0.25 | "standing in or adjacent to water" |
| `OASIS_BLESSING_BONUS` | +0.25 | spec 6 "temporary lunar blessing" — a quarter of the moon's own bonus |
| `NORTHERN_WARRIOR_BONUS` | +0.2 | spec 4 "bonuses ... to chi regen at night" (input is already night-gated) |
| `HOT_BIOME_PENALTY` | −0.3 | "hot/dry biomes, desert" — mirrors fire's cold penalty |
| `NETHER_PENALTY` | −0.5 | "nether" — harsher than any overworld biome, mirrors fire's nether bonus |
| `NO_SOURCE_PENALTY` | −0.4 | "no water source in range" — canon's defining weakness |
| `MIN_MULTIPLIER` / `MAX_MULTIPLIER` | 0.1 / 3.0 | weakened never means zero (only the eclipse is total); cap matches fire |
| `FULL_MOON_COST_REDUCTION` | 0.5 × fullness × nightStrength | "ability cost drops sharply" → half cost at full-moon midnight |
| `NIGHT_CONSTRUCT_BONUS` / `FULL_MOON_CONSTRUCT_BONUS` | +0.25 × night / +0.75 × fullness × night | "construct mass roughly doubles" → 2.0 at full-moon midnight, 1.25 at new-moon midnight |

- [ ] **Step 1: Write the failing test**

`src/test/java/com/avatarbending/core/water/WaterChiConditionsTest.java`:

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WaterChiConditionsTest {
    private static final long DAY = 24000L;
    private static final long NOON = 6000L;
    private static final long FULL_MOON_MIDNIGHT = 18000L;             // day 0, phase 0
    private static final long NEW_MOON_MIDNIGHT = 4 * DAY + 18000L;    // phase 4
    private static final long HALF_MOON_MIDNIGHT = 2 * DAY + 18000L;   // phase 2
    private static final long ECLIPSE_MIDNIGHT = 56 * DAY + 18000L;    // 8th full moon

    /** A neutral bender: dry weather, temperate biome, overworld, a source nearby, nothing special. */
    private static WaterChiConditions.Inputs at(long dayTime) {
        return new WaterChiConditions.Inputs(dayTime, false, false, false, false, false,
                false, true, false, false, false);
    }

    @Test
    void dayBaselineIsOne() {
        assertEquals(1.0f, WaterChiConditions.multiplier(at(NOON)), 1e-4f);
    }

    @Test
    void fullMoonMidnightIsTheZenith() {
        assertEquals(2.0f, WaterChiConditions.multiplier(at(FULL_MOON_MIDNIGHT)), 1e-4f);
    }

    @Test
    void newMoonMidnightIsStillStrongerThanDay() {
        assertEquals(1.4f, WaterChiConditions.multiplier(at(NEW_MOON_MIDNIGHT)), 1e-4f);
    }

    @Test
    void eclipseNegatesEverything() {
        var best = new WaterChiConditions.Inputs(ECLIPSE_MIDNIGHT, true, false, true, false, false,
                true, true, true, true, false);
        assertEquals(0f, WaterChiConditions.multiplier(best), 0f);
        assertTrue(WaterChiConditions.negated(best));
    }

    @Test
    void strippedBenderIsNegatedAtAnyTime() {
        var stripped = new WaterChiConditions.Inputs(NOON, false, false, false, false, false,
                false, true, false, false, true);
        assertEquals(0f, WaterChiConditions.multiplier(stripped), 0f);
        assertEquals(0f, WaterChiConditions.constructScale(stripped), 0f);
    }

    @Test
    void configuredPeriodIsHonoured() {
        // with period 1 every full moon is eclipsed, so day 0's full moon at 18000 is too
        assertEquals(0f, WaterChiConditions.multiplier(at(FULL_MOON_MIDNIGHT), 1), 0f);
        assertEquals(2.0f, WaterChiConditions.multiplier(at(FULL_MOON_MIDNIGHT), 8), 1e-4f);
    }

    @Test
    void rainAndSnowGiveOneBonusNotTwo() {
        var rain = new WaterChiConditions.Inputs(NOON, true, false, false, false, false,
                false, true, false, false, false);
        var both = new WaterChiConditions.Inputs(NOON, true, true, false, false, false,
                false, true, false, false, false);
        assertEquals(1.3f, WaterChiConditions.multiplier(rain), 1e-4f);
        assertEquals(1.3f, WaterChiConditions.multiplier(both), 1e-4f);
    }

    @Test
    void coldBiomeIsASmallerStandingBonusThanPrecipitation() {
        var cold = new WaterChiConditions.Inputs(NOON, false, false, true, false, false,
                false, true, false, false, false);
        float coldGain = WaterChiConditions.multiplier(cold) - 1f;
        assertTrue(coldGain > 0f && coldGain < WaterChiConditions.PRECIPITATION_BONUS);
    }

    @Test
    void noSourceInRangeWeakens() {
        var dry = new WaterChiConditions.Inputs(NOON, false, false, false, false, false,
                false, false, false, false, false);
        assertEquals(0.6f, WaterChiConditions.multiplier(dry), 1e-4f);
    }

    @Test
    void standingInWaterStrengthens() {
        var wet = new WaterChiConditions.Inputs(NOON, false, false, false, false, false,
                true, true, false, false, false);
        assertEquals(1.25f, WaterChiConditions.multiplier(wet), 1e-4f);
    }

    @Test
    void hotNetherWithoutWaterHitsTheFloor() {
        var worst = new WaterChiConditions.Inputs(NOON, false, false, false, true, true,
                false, false, false, false, false);
        assertEquals(WaterChiConditions.MIN_MULTIPLIER, WaterChiConditions.multiplier(worst), 1e-6f);
    }

    @Test
    void everythingGoodHitsTheCeiling() {
        var best = new WaterChiConditions.Inputs(FULL_MOON_MIDNIGHT, true, false, true, false, false,
                true, true, true, true, false);
        assertEquals(WaterChiConditions.MAX_MULTIPLIER, WaterChiConditions.multiplier(best), 1e-6f);
    }

    @Test
    void costHalvesAtFullMoonMidnightAndIsFullByDay() {
        assertEquals(0.5f, WaterChiConditions.costMultiplier(at(FULL_MOON_MIDNIGHT)), 1e-4f);
        assertEquals(0.75f, WaterChiConditions.costMultiplier(at(HALF_MOON_MIDNIGHT)), 1e-4f);
        assertEquals(1.0f, WaterChiConditions.costMultiplier(at(NOON)), 1e-4f);
    }

    @Test
    void constructMassRoughlyDoublesAtFullMoon() {
        assertEquals(2.0f, WaterChiConditions.constructScale(at(FULL_MOON_MIDNIGHT)), 1e-4f);
        assertEquals(1.25f, WaterChiConditions.constructScale(at(NEW_MOON_MIDNIGHT)), 1e-4f);
        assertEquals(1.0f, WaterChiConditions.constructScale(at(NOON)), 1e-4f);
    }

    @Test
    void constructsCollapseDuringTheEclipse() {
        assertEquals(0f, WaterChiConditions.constructScale(at(ECLIPSE_MIDNIGHT)), 0f);
    }
}
```

- [ ] **Step 2: Run it to make sure it fails**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew test --tests '*WaterChiConditionsTest*' --console=plain`
Expected: FAIL — `cannot find symbol: class WaterChiConditions`.

- [ ] **Step 3: Implement `WaterChiConditions`**

`src/main/java/com/avatarbending/core/water/WaterChiConditions.java`:

```java
package com.avatarbending.core.water;

/**
 * Water's chi, cost and construct multipliers — water spec section 1 chi conditions (stronger:
 * night, full-moon zenith, rain and snow, cold biomes, in or adjacent to water; weaker: hot/dry
 * biomes, nether, no source in range; negated: lunar eclipse) and passives "Lunar attunement",
 * "Lunar eclipse", "Rain and snow", "Water source proximity". Pure logic: WaterChiSampler gathers
 * the booleans from the world, exactly as FireChiSampler does for FireChiConditions.
 */
public final class WaterChiConditions {
    public static final float MIN_MULTIPLIER = 0.1f;
    public static final float MAX_MULTIPLIER = 3.0f;

    public static final float NIGHT_BONUS = 0.4f;
    public static final float FULL_MOON_BONUS = 0.6f;
    public static final float PRECIPITATION_BONUS = 0.3f;
    public static final float COLD_BIOME_BONUS = 0.15f;
    public static final float WATER_CONTACT_BONUS = 0.25f;
    public static final float OASIS_BLESSING_BONUS = 0.25f;
    public static final float NORTHERN_WARRIOR_BONUS = 0.2f;
    public static final float HOT_BIOME_PENALTY = 0.3f;
    public static final float NETHER_PENALTY = 0.5f;
    public static final float NO_SOURCE_PENALTY = 0.4f;

    public static final float FULL_MOON_COST_REDUCTION = 0.5f;
    public static final float NIGHT_CONSTRUCT_BONUS = 0.25f;
    public static final float FULL_MOON_CONSTRUCT_BONUS = 0.75f;

    private WaterChiConditions() {}

    /**
     * @param dayTime                     the level's day time (vanilla getDayTime)
     * @param northernWarriorArmorAtNight full Northern Water Warrior set worn AND it is night
     * @param eclipseStripped             the bender's own bending is stripped (koi harm, spec 6)
     */
    public record Inputs(long dayTime, boolean raining, boolean snowing, boolean coldBiome,
                         boolean hotBiome, boolean nether, boolean inOrAdjacentWater,
                         boolean anySourceInRange, boolean oasisBlessing,
                         boolean northernWarriorArmorAtNight, boolean eclipseStripped) {}

    public static boolean negated(Inputs in) {
        return negated(in, LunarEclipseSchedule.PERIOD_FULL_MOONS);
    }

    public static boolean negated(Inputs in, int periodFullMoons) {
        return in.eclipseStripped() || LunarEclipseSchedule.isEclipse(in.dayTime(), periodFullMoons);
    }

    public static float multiplier(Inputs in) {
        return multiplier(in, LunarEclipseSchedule.PERIOD_FULL_MOONS);
    }

    public static float multiplier(Inputs in, int periodFullMoons) {
        if (negated(in, periodFullMoons)) return 0f;
        float night = LunarCalendar.nightStrength(in.dayTime());
        float fullness = LunarCalendar.moonFullness(LunarCalendar.moonPhase(in.dayTime()));

        float m = 1f + NIGHT_BONUS * night + FULL_MOON_BONUS * fullness * night;
        if (in.raining() || in.snowing()) m += PRECIPITATION_BONUS;
        if (in.coldBiome()) m += COLD_BIOME_BONUS;
        if (in.inOrAdjacentWater()) m += WATER_CONTACT_BONUS;
        if (in.oasisBlessing()) m += OASIS_BLESSING_BONUS;
        if (in.northernWarriorArmorAtNight()) m += NORTHERN_WARRIOR_BONUS;
        if (in.hotBiome()) m -= HOT_BIOME_PENALTY;
        if (in.nether()) m -= NETHER_PENALTY;
        if (!in.anySourceInRange()) m -= NO_SOURCE_PENALTY;
        return clamp(m, MIN_MULTIPLIER, MAX_MULTIPLIER);
    }

    /** "At full moon, ability cost drops sharply": 0.5 at full-moon midnight, 1.0 by day. */
    public static float costMultiplier(Inputs in) {
        float night = LunarCalendar.nightStrength(in.dayTime());
        float fullness = LunarCalendar.moonFullness(LunarCalendar.moonPhase(in.dayTime()));
        return 1f - FULL_MOON_COST_REDUCTION * fullness * night;
    }

    public static float constructScale(Inputs in) {
        return constructScale(in, LunarEclipseSchedule.PERIOD_FULL_MOONS);
    }

    /** "Construct mass roughly doubles" at full moon; 0 during an eclipse — constructs collapse. */
    public static float constructScale(Inputs in, int periodFullMoons) {
        if (negated(in, periodFullMoons)) return 0f;
        float night = LunarCalendar.nightStrength(in.dayTime());
        float fullness = LunarCalendar.moonFullness(LunarCalendar.moonPhase(in.dayTime()));
        return 1f + NIGHT_CONSTRUCT_BONUS * night + FULL_MOON_CONSTRUCT_BONUS * fullness * night;
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }
}
```

- [ ] **Step 4: Run the test**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew test --tests '*WaterChiConditionsTest*' --console=plain`
Expected: PASS, 15 tests.

- [ ] **Step 5: Prove the eclipse and full-moon tests can fail**

(a) In `multiplier(Inputs, int)` temporarily delete the line `if (negated(in, periodFullMoons)) return 0f;`.
Re-run Step 4. Expected: RED — `eclipseNegatesEverything`, `strippedBenderIsNegatedAtAnyTime`,
`configuredPeriodIsHonoured` fail. Restore.
(b) Temporarily change `FULL_MOON_BONUS` to `0.0f`. Re-run. Expected: RED —
`fullMoonMidnightIsTheZenith` fails. Restore; green.

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/avatarbending/core/water/WaterChiConditions.java src/test/java/com/avatarbending/core/water/WaterChiConditionsTest.java
git commit -m "feat(water): add WaterChiConditions lunar, weather and source multipliers

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 5: `WaterPassives`, `WaterProgression` (D9) and `HeldWaterTracker`

Every row of water spec 2.1 that is pure math: Healer's touch, Push and pull, Arm dependence,
Conductivity, Emotional state (Lunar attunement / eclipse / rain / proximity live in Tasks 3-4).
D9's Adept rule. And the per-player "what am I holding" tracker that conductivity reads and Plan D's
constructs write.

**Files:**
- Create: `src/main/java/com/avatarbending/core/water/WaterPassives.java`
- Create: `src/main/java/com/avatarbending/core/water/WaterProgression.java`
- Create: `src/main/java/com/avatarbending/core/water/HeldWaterTracker.java`
- Test: `src/test/java/com/avatarbending/core/water/WaterPassivesTest.java`
- Test: `src/test/java/com/avatarbending/core/water/WaterProgressionTest.java`
- Test: `src/test/java/com/avatarbending/core/water/HeldWaterTrackerTest.java`

**Interfaces:**
- Consumes: `WaterIds.path/inFamily`, `WaterPhase`.
- Produces (pure):
  - `WaterPassives`: `static boolean allowedWhileArmsBound(String abilityId)`; `static float conductivityMultiplier(boolean holdingLiquidConstruct)`; `static float emotionalScale(float healthFraction)`; `static float emotionalAccuracyPenalty(float healthFraction)` (extra aim spread in **degrees**); `static float healersTouchRegenPerSecond(boolean inWater, boolean inCombat)`; `static float consumeHealBonus(boolean waterBenderNearby)`; `PUSH_PULL_WINDOW_TICKS = 60`; `static float pushPullCostMultiplier(boolean windowOpen)`; `static float pushPullDamageMultiplier(boolean windowOpen)`; constants `CONDUCTIVITY_MULTIPLIER = 1.75f`, `EMOTIONAL_THRESHOLD = 0.3f`, `MAX_EMOTIONAL_SCALE = 1.5f`, `MAX_ACCURACY_PENALTY_DEGREES = 12f`, `HEALERS_TOUCH_REGEN_PER_SECOND = 0.25f`, `HEALERS_TOUCH_CONSUME_BONUS = 1.0f`, `HEALERS_TOUCH_ALLY_RADIUS = 6.0`, `PUSH_PULL_COST = 0.6f`, `PUSH_PULL_DAMAGE = 1.4f`.
  - `WaterProgression`: `NOVICE_FAMILIES = List.of("stream_the_water","water_bullet","water_whip","water_shield","ice_claws")`; `static boolean earnsAdept(Set<String> learnedIds)` (ids namespaced or bare; null → false).
  - `HeldWaterTracker`: `static void set(UUID, WaterPhase)` (null phase = clear); `static void clear(UUID)`; `static boolean holdsLiquid(UUID)`; `static WaterPhase phaseOf(UUID)` (**null** when holding nothing); `static void clearAll()` (tests and server stop).

**Numbers:**

| Constant | Value | Why |
|---|---|---|
| arm-bound allowed | `water_whip_kick`, the `ice_sled` family, the `ice_breath` family | spec "everything except #3 shift, #9 and #10" |
| `CONDUCTIVITY_MULTIPLIER` | 1.75 while holding LIQUID; 1.0 for ICE / VAPOR / nothing | "amplifies the damage. Freezing it first removes the penalty" (contract value) |
| emotional kick-in | below 30 % health | contract "kick in below 0.3" |
| `MAX_EMOTIONAL_SCALE` | 1.5 at 0 health, linear from 1.0 at 30 % | "constructs grow" — half again, not double (the full moon owns doubling) |
| `MAX_ACCURACY_PENALTY_DEGREES` | 12° at 0 health, linear from 0 | "accuracy and control degrade" — 12° misses a mob at ~10 blocks |
| healer's touch | 0.25 HP/s in water, out of combat | "slow" — below vanilla Regeneration I's 0.4 HP/s |
| consume bonus | +1 HP when a water bender is within 6 blocks | "a small bonus to potion/food effects applied to nearby allies" |
| push/pull | 60-tick window, cost ×0.6, damage ×1.4 | contract values; "costs less and hits harder" |
| D9 | all five Novice family roots learned | ruling P-5 |

- [ ] **Step 1: Write the failing tests**

`src/test/java/com/avatarbending/core/water/WaterPassivesTest.java`:

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WaterPassivesTest {
    @Test
    void armBindingAllowsOnlyLowerBodyAndBreath() {
        assertTrue(WaterPassives.allowedWhileArmsBound("avatarbending:water_whip_kick"));
        assertTrue(WaterPassives.allowedWhileArmsBound("avatarbending:ice_sled"));
        assertTrue(WaterPassives.allowedWhileArmsBound("avatarbending:ice_sled_ramp"));
        assertTrue(WaterPassives.allowedWhileArmsBound("avatarbending:ice_sled_mist_step"));
        assertTrue(WaterPassives.allowedWhileArmsBound("ice_breath"));
        assertTrue(WaterPassives.allowedWhileArmsBound("avatarbending:ice_breath_steam"));
        assertFalse(WaterPassives.allowedWhileArmsBound("avatarbending:water_whip"));
        assertFalse(WaterPassives.allowedWhileArmsBound("avatarbending:water_whip_ice"));
        assertFalse(WaterPassives.allowedWhileArmsBound("avatarbending:bloodbending"));
        assertFalse(WaterPassives.allowedWhileArmsBound(null));
    }

    @Test
    void conductivityAmplifiesOnlyLiquid() {
        assertEquals(1.75f, WaterPassives.conductivityMultiplier(true), 1e-6f);
        assertEquals(1.0f, WaterPassives.conductivityMultiplier(false), 1e-6f);
    }

    @Test
    void emotionalStateKicksInBelowThirtyPercent() {
        assertEquals(1.0f, WaterPassives.emotionalScale(1.0f), 1e-6f);
        assertEquals(1.0f, WaterPassives.emotionalScale(0.3f), 1e-6f);
        assertEquals(1.25f, WaterPassives.emotionalScale(0.15f), 1e-5f);
        assertEquals(1.5f, WaterPassives.emotionalScale(0.0f), 1e-6f);
        assertEquals(0f, WaterPassives.emotionalAccuracyPenalty(0.5f), 1e-6f);
        assertEquals(6f, WaterPassives.emotionalAccuracyPenalty(0.15f), 1e-4f);
        assertEquals(12f, WaterPassives.emotionalAccuracyPenalty(0.0f), 1e-6f);
    }

    @Test
    void emotionalStateIgnoresGarbageHealth() {
        assertEquals(1.0f, WaterPassives.emotionalScale(Float.NaN), 1e-6f);
        assertEquals(1.5f, WaterPassives.emotionalScale(-3f), 1e-6f);
        assertEquals(0f, WaterPassives.emotionalAccuracyPenalty(Float.NaN), 1e-6f);
    }

    @Test
    void healersTouchNeedsWaterAndCalm() {
        assertEquals(0.25f, WaterPassives.healersTouchRegenPerSecond(true, false), 1e-6f);
        assertEquals(0f, WaterPassives.healersTouchRegenPerSecond(true, true), 1e-6f);
        assertEquals(0f, WaterPassives.healersTouchRegenPerSecond(false, false), 1e-6f);
    }

    @Test
    void consumeBonusNeedsANearbyWaterBender() {
        assertEquals(1.0f, WaterPassives.consumeHealBonus(true), 1e-6f);
        assertEquals(0f, WaterPassives.consumeHealBonus(false), 1e-6f);
    }

    @Test
    void pushPullWindowMakesTheCounterCheaperAndHarder() {
        assertEquals(60, WaterPassives.PUSH_PULL_WINDOW_TICKS);
        assertEquals(0.6f, WaterPassives.pushPullCostMultiplier(true), 1e-6f);
        assertEquals(1.0f, WaterPassives.pushPullCostMultiplier(false), 1e-6f);
        assertEquals(1.4f, WaterPassives.pushPullDamageMultiplier(true), 1e-6f);
        assertEquals(1.0f, WaterPassives.pushPullDamageMultiplier(false), 1e-6f);
    }
}
```

`src/test/java/com/avatarbending/core/water/WaterProgressionTest.java`:

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class WaterProgressionTest {
    private static Set<String> namespaced(String... paths) {
        Set<String> ids = new HashSet<>();
        for (String p : paths) ids.add("avatarbending:" + p);
        return ids;
    }

    @Test
    void allFiveNovicesEarnAdept() {
        assertTrue(WaterProgression.earnsAdept(namespaced(
                "stream_the_water", "water_bullet", "water_whip", "water_shield", "ice_claws")));
    }

    @Test
    void bareIdsCountToo() {
        assertTrue(WaterProgression.earnsAdept(Set.of(
                "stream_the_water", "water_bullet", "water_whip", "water_shield", "ice_claws")));
    }

    @Test
    void fourOfFiveDoNot() {
        assertFalse(WaterProgression.earnsAdept(namespaced(
                "stream_the_water", "water_bullet", "water_whip", "water_shield")));
    }

    @Test
    void variantsDoNotStandInForRoots() {
        assertFalse(WaterProgression.earnsAdept(namespaced(
                "stream_the_water", "water_bullet", "water_whip", "water_shield", "ice_claws_darts")));
    }

    @Test
    void extraAbilitiesAreFine() {
        assertTrue(WaterProgression.earnsAdept(namespaced("stream_the_water", "water_bullet",
                "water_whip", "water_shield", "ice_claws", "fire_fists")));
    }

    @Test
    void nullOrEmptyEarnsNothing() {
        assertFalse(WaterProgression.earnsAdept(null));
        assertFalse(WaterProgression.earnsAdept(Set.of()));
    }
}
```

`src/test/java/com/avatarbending/core/water/HeldWaterTrackerTest.java`:

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class HeldWaterTrackerTest {
    private final UUID player = UUID.randomUUID();

    @AfterEach
    void reset() {
        HeldWaterTracker.clearAll();
    }

    @Test
    void nothingHeldByDefault() {
        assertNull(HeldWaterTracker.phaseOf(player));
        assertFalse(HeldWaterTracker.holdsLiquid(player));
    }

    @Test
    void liquidIsLiquidAndIceIsNot() {
        HeldWaterTracker.set(player, WaterPhase.LIQUID);
        assertTrue(HeldWaterTracker.holdsLiquid(player));
        HeldWaterTracker.set(player, WaterPhase.ICE);
        assertFalse(HeldWaterTracker.holdsLiquid(player));
        assertEquals(WaterPhase.ICE, HeldWaterTracker.phaseOf(player));
    }

    @Test
    void clearAndNullPhaseBothForget() {
        HeldWaterTracker.set(player, WaterPhase.LIQUID);
        HeldWaterTracker.clear(player);
        assertNull(HeldWaterTracker.phaseOf(player));
        HeldWaterTracker.set(player, WaterPhase.VAPOR);
        HeldWaterTracker.set(player, null);
        assertNull(HeldWaterTracker.phaseOf(player));
    }

    @Test
    void playersAreIndependentAndNullIdsAreIgnored() {
        UUID other = UUID.randomUUID();
        HeldWaterTracker.set(player, WaterPhase.LIQUID);
        assertFalse(HeldWaterTracker.holdsLiquid(other));
        assertFalse(HeldWaterTracker.holdsLiquid(null));
        assertDoesNotThrow(() -> HeldWaterTracker.set(null, WaterPhase.LIQUID));
    }
}
```

- [ ] **Step 2: Run them to make sure they fail**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew test --tests '*WaterPassivesTest*' --tests '*WaterProgressionTest*' --tests '*HeldWaterTrackerTest*' --console=plain`
Expected: FAIL — `cannot find symbol` for `WaterPassives`, `WaterProgression`, `HeldWaterTracker`.

- [ ] **Step 3: Implement `WaterPassives`**

`src/main/java/com/avatarbending/core/water/WaterPassives.java`:

```java
package com.avatarbending.core.water;

/**
 * Water spec 2.1 passives that are pure math. Plan A's WaterPassiveHandler applies healer's touch
 * and conductivity; Plan D's cast path applies arm dependence, emotional state and push/pull.
 * Pure: no Minecraft types.
 */
public final class WaterPassives {
    public static final float CONDUCTIVITY_MULTIPLIER = 1.75f;
    public static final float EMOTIONAL_THRESHOLD = 0.3f;
    public static final float MAX_EMOTIONAL_SCALE = 1.5f;
    public static final float MAX_ACCURACY_PENALTY_DEGREES = 12f;
    public static final float HEALERS_TOUCH_REGEN_PER_SECOND = 0.25f;
    public static final float HEALERS_TOUCH_CONSUME_BONUS = 1.0f;
    public static final double HEALERS_TOUCH_ALLY_RADIUS = 6.0;
    public static final int PUSH_PULL_WINDOW_TICKS = 60;
    public static final float PUSH_PULL_COST = 0.6f;
    public static final float PUSH_PULL_DAMAGE = 1.4f;

    private WaterPassives() {}

    /**
     * "Arm dependence": waterbending is "almost entirely dependent on the movement of the bender's
     * arms", so arm-bound, grappled or chi-blocked states disable everything except #3 shift
     * (water kick, D6), #9 Ice Sled and #10 Ice Breath.
     */
    public static boolean allowedWhileArmsBound(String abilityId) {
        if (abilityId == null) return false;
        return WaterIds.path(abilityId).equals("water_whip_kick")
                || WaterIds.inFamily(abilityId, "ice_sled")
                || WaterIds.inFamily(abilityId, "ice_breath");
    }

    /** "Conductivity": impure water conducts — how Mako beat Ming-Hua. Freezing removes it. */
    public static float conductivityMultiplier(boolean holdingLiquidConstruct) {
        return holdingLiquidConstruct ? CONDUCTIVITY_MULTIPLIER : 1.0f;
    }

    /** "Emotional state": below 30% health constructs grow, up to x1.5 at zero health. */
    public static float emotionalScale(float healthFraction) {
        return 1f + (MAX_EMOTIONAL_SCALE - 1f) * distress(healthFraction);
    }

    /** ... and accuracy degrades: extra aim spread in degrees, up to 12 at zero health. */
    public static float emotionalAccuracyPenalty(float healthFraction) {
        return MAX_ACCURACY_PENALTY_DEGREES * distress(healthFraction);
    }

    /** "Healer's touch": slow regeneration while standing in water and out of combat. */
    public static float healersTouchRegenPerSecond(boolean inWater, boolean inCombat) {
        return inWater && !inCombat ? HEALERS_TOUCH_REGEN_PER_SECOND : 0f;
    }

    /** "Healer's touch": a small bonus to food/potion effects for allies near a water bender. */
    public static float consumeHealBonus(boolean waterBenderNearby) {
        return waterBenderNearby ? HEALERS_TOUCH_CONSUME_BONUS : 0f;
    }

    /** "Push and pull": after a block or deflect with #4 or #12, the next attack costs less ... */
    public static float pushPullCostMultiplier(boolean windowOpen) {
        return windowOpen ? PUSH_PULL_COST : 1.0f;
    }

    /** ... and hits harder. */
    public static float pushPullDamageMultiplier(boolean windowOpen) {
        return windowOpen ? PUSH_PULL_DAMAGE : 1.0f;
    }

    /** 0 at or above the threshold, rising linearly to 1 at zero health. NaN counts as healthy. */
    private static float distress(float healthFraction) {
        if (Float.isNaN(healthFraction) || healthFraction >= EMOTIONAL_THRESHOLD) return 0f;
        float h = Math.max(0f, healthFraction);
        return (EMOTIONAL_THRESHOLD - h) / EMOTIONAL_THRESHOLD;
    }
}
```

- [ ] **Step 4: Implement `WaterProgression`**

`src/main/java/com/avatarbending/core/water/WaterProgression.java`:

```java
package com.avatarbending.core.water;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Deviation D9 (ruling P-5): a water bender is promoted to ADEPT on learning all five Novice
 * abilities (water spec section 2 Novice table, #1-#5). Learning teaches the family root (1D
 * ruling R-INPUT), so the check is on roots only. Pure.
 */
public final class WaterProgression {
    public static final List<String> NOVICE_FAMILIES = List.of(
            "stream_the_water", "water_bullet", "water_whip", "water_shield", "ice_claws");

    private WaterProgression() {}

    public static boolean earnsAdept(Set<String> learnedIds) {
        if (learnedIds == null || learnedIds.isEmpty()) return false;
        Set<String> paths = new HashSet<>();
        for (String id : learnedIds) paths.add(WaterIds.path(id));
        return paths.containsAll(NOVICE_FAMILIES);
    }
}
```

- [ ] **Step 5: Implement `HeldWaterTracker`**

`src/main/java/com/avatarbending/core/water/HeldWaterTracker.java`:

```java
package com.avatarbending.core.water;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Which phase of water each player is currently holding as a construct. Plan D's constructs call
 * {@link #set} when they form or re-phase and {@link #clear} when they end; WaterPassiveHandler
 * reads {@link #holdsLiquid} for the Conductivity passive and clears players on logout/death.
 * Server-thread state in a static map (no Minecraft types, so it is pure and unit tested).
 */
public final class HeldWaterTracker {
    private static final Map<UUID, WaterPhase> HELD = new ConcurrentHashMap<>();

    private HeldWaterTracker() {}

    /** A null phase clears. A null player id is ignored. */
    public static void set(UUID player, WaterPhase phase) {
        if (player == null) return;
        if (phase == null) HELD.remove(player);
        else HELD.put(player, phase);
    }

    public static void clear(UUID player) {
        if (player != null) HELD.remove(player);
    }

    public static boolean holdsLiquid(UUID player) {
        return phaseOf(player) == WaterPhase.LIQUID;
    }

    /** @return the held phase, or null when the player holds no water construct. */
    public static WaterPhase phaseOf(UUID player) {
        return player == null ? null : HELD.get(player);
    }

    public static void clearAll() {
        HELD.clear();
    }
}
```

- [ ] **Step 6: Run the tests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew test --tests '*WaterPassivesTest*' --tests '*WaterProgressionTest*' --tests '*HeldWaterTrackerTest*' --console=plain`
Expected: PASS, 17 tests (7 + 6 + 4).

- [ ] **Step 7: Prove the arm-binding and D9 tests can fail**

(a) In `allowedWhileArmsBound` temporarily replace `WaterIds.path(abilityId).equals("water_whip_kick")`
with `WaterIds.inFamily(abilityId, "water_whip")`. Re-run Step 6. Expected: RED —
`armBindingAllowsOnlyLowerBodyAndBreath` fails on `water_whip`. Restore.
(b) In `earnsAdept` temporarily replace `paths.containsAll(NOVICE_FAMILIES)` with
`paths.stream().filter(NOVICE_FAMILIES::contains).count() >= 4`. Re-run. Expected: RED —
`fourOfFiveDoNot` fails. Restore; green.

- [ ] **Step 8: Commit**

```bash
git add src/main/java/com/avatarbending/core/water/WaterPassives.java src/main/java/com/avatarbending/core/water/WaterProgression.java src/main/java/com/avatarbending/core/water/HeldWaterTracker.java src/test/java/com/avatarbending/core/water/WaterPassivesTest.java src/test/java/com/avatarbending/core/water/WaterProgressionTest.java src/test/java/com/avatarbending/core/water/HeldWaterTrackerTest.java
git commit -m "feat(water): add passive math, D9 Adept rule and held-water tracker

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 6: `PhaseChangeRules` (D1), `MeltTimer` (D2) and `WaterEditRules` (master spec 5.4)

D1: "Freezing a thrown mass (R) is available from Novice tier ... the Novice freeze is small, slow
to set, and the ice is brittle and short-lived. Phase Change (#13) is what makes it instant, free-form,
mid-flight and applicable to enemy constructs." D2: "Ice constructs persist as real world blocks and
melt on a timer. Melt timers scale with biome temperature." Master spec 5.4 water row: "picks up and
places real water source blocks; freezes water to ice and ice back to water; waterlogs blocks;
extinguishes fire; hydrates farmland and turns dirt to mud; lays snow in cold biomes".

**Files:**
- Create: `src/main/java/com/avatarbending/core/water/PhaseChangeRules.java`
- Create: `src/main/java/com/avatarbending/core/water/MeltTimer.java`
- Create: `src/main/java/com/avatarbending/core/water/WaterEditRules.java`
- Test: `src/test/java/com/avatarbending/core/water/PhaseChangeRulesTest.java`
- Test: `src/test/java/com/avatarbending/core/water/MeltTimerTest.java`
- Test: `src/test/java/com/avatarbending/core/water/WaterEditRulesTest.java`

**Interfaces:**
- Consumes: `com.avatarbending.core.MasteryTier` (pure, Plan 1A).
- Produces (pure):
  - `PhaseChangeRules.Freeze(int setTicks, int lifetimeTicks, float brittleness)` — `brittleness` is the fraction of a frozen construct's durability lost per hit (1.0 = shatters on the first hit); `static Freeze freezeFor(MasteryTier tier, boolean phaseChangeLearned)` (null tier → NOVICE); `static boolean canCounterPhase(boolean phaseChangeLearned)`; constants `NOVICE_FREEZE`, `ADEPT_FREEZE`, `MASTER_FREEZE`, `PHASE_CHANGE_FREEZE`.
  - `MeltTimer`: `FROZEN_BIOME_THRESHOLD = 0.15f`, `MELT_CONSTANT = 3900.0`, `MIN_MELT_TICKS = 600`, `MAX_FINITE_MELT_TICKS = 72000`, `PACKED_FACTOR = 3`; `static int meltTicks(float biomeTemperature, boolean packed)` (`Integer.MAX_VALUE` = never).
  - `WaterEditRules.Target { FIRE, FARMLAND, DIRT, WATER_SOURCE, ICE, SNOW_LAYER_SPOT, WATERLOGGABLE, OTHER }`, `WaterEditRules.Action { EXTINGUISH, HYDRATE, MUD, FREEZE, MELT, LAY_SNOW, WATERLOG, NONE }`; `static Action onWater(Target, boolean coldBiome)`, `static Action onFreeze(Target)`, `static Action onMelt(Target)` (null target → `NONE`). `SNOW_LAYER_SPOT` = an air position above a solid top face where a snow layer could sit. Plan D maps blocks to `Target` and executes the `Action` through its world-edit routine.
- `biomeTemperature` is the vanilla biome temperature (Plan D passes `Biome.getBaseTemperature()`; `Biome.getTemperature(BlockPos)` is private in 1.20.1).

**Numbers:**

| Rule | Value | Why |
|---|---|---|
| NOVICE freeze | 20 ticks to set, 600-tick life, brittleness 1.0 | D1 "slow to set ... brittle and short-lived" — one second to set, 30 s, shatters on the first hit |
| ADEPT freeze | 10 / 1200 / 0.6 | halfway to mastery |
| MASTER (no #13) | 5 / 2400 / 0.3 | a master's freeze without the phase-change technique is fast but still not instant |
| Phase Change learned | 0 / 6000 / 0.1 | D1 "instant ... Phase Change makes it instant"; long-lived, tough |
| counter-phase | only with Phase Change learned | D1 "applicable to *enemy* constructs — the master-tier version stays master-tier" |
| melt | `round(3900 / (t − 0.15))` ticks, clamped 600..72000 | plains (0.8) = 6000 ticks (5 min); desert (2.0) ≈ 2108 ticks; taiga (0.25) = 39000 |
| frozen biomes | t ≤ 0.15 → never | contract; 0.15 is vanilla's snow line (`coldEnoughToSnow`) |
| packed ice | × 3 | packed/blue ice is denser; vanilla never melts it, the mod still does (D2) but slowly |
| edit table | see `WaterEditRulesTest` | master spec 5.4 water row, one Action per verb |

- [ ] **Step 1: Write the failing tests**

`src/test/java/com/avatarbending/core/water/PhaseChangeRulesTest.java`:

```java
package com.avatarbending.core.water;

import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PhaseChangeRulesTest {
    @Test
    void noviceFreezeIsSlowBrittleAndShort() {
        PhaseChangeRules.Freeze f = PhaseChangeRules.freezeFor(MasteryTier.NOVICE, false);
        assertEquals(20, f.setTicks());
        assertEquals(600, f.lifetimeTicks());
        assertEquals(1.0f, f.brittleness(), 1e-6f);
    }

    @Test
    void phaseChangeMakesItInstantAtAnyTier() {
        for (MasteryTier tier : MasteryTier.values()) {
            PhaseChangeRules.Freeze f = PhaseChangeRules.freezeFor(tier, true);
            assertEquals(0, f.setTicks(), tier.name());
            assertEquals(PhaseChangeRules.PHASE_CHANGE_FREEZE, f);
        }
    }

    @Test
    void higherTiersFreezeFasterTougherAndLonger() {
        PhaseChangeRules.Freeze n = PhaseChangeRules.freezeFor(MasteryTier.NOVICE, false);
        PhaseChangeRules.Freeze a = PhaseChangeRules.freezeFor(MasteryTier.ADEPT, false);
        PhaseChangeRules.Freeze m = PhaseChangeRules.freezeFor(MasteryTier.MASTER, false);
        assertTrue(n.setTicks() > a.setTicks() && a.setTicks() > m.setTicks() && m.setTicks() > 0);
        assertTrue(n.lifetimeTicks() < a.lifetimeTicks() && a.lifetimeTicks() < m.lifetimeTicks());
        assertTrue(n.brittleness() > a.brittleness() && a.brittleness() > m.brittleness());
    }

    @Test
    void nullTierIsTreatedAsNovice() {
        assertEquals(PhaseChangeRules.NOVICE_FREEZE, PhaseChangeRules.freezeFor(null, false));
    }

    @Test
    void counterPhaseIsMasterTechniqueOnly() {
        assertTrue(PhaseChangeRules.canCounterPhase(true));
        assertFalse(PhaseChangeRules.canCounterPhase(false));
    }
}
```

`src/test/java/com/avatarbending/core/water/MeltTimerTest.java`:

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MeltTimerTest {
    @Test
    void frozenBiomesNeverMelt() {
        assertEquals(Integer.MAX_VALUE, MeltTimer.meltTicks(0.15f, false));
        assertEquals(Integer.MAX_VALUE, MeltTimer.meltTicks(0.0f, false));
        assertEquals(Integer.MAX_VALUE, MeltTimer.meltTicks(-0.5f, true));
        assertEquals(Integer.MAX_VALUE, MeltTimer.meltTicks(Float.NaN, false));
    }

    @Test
    void knownBiomes() {
        assertEquals(6000, MeltTimer.meltTicks(0.8f, false));   // plains
        assertEquals(2108, MeltTimer.meltTicks(2.0f, false));   // desert
        assertEquals(39000, MeltTimer.meltTicks(0.25f, false)); // taiga
    }

    @Test
    void hotterMeltsFaster() {
        int previous = Integer.MAX_VALUE;
        for (float t = 0.2f; t <= 2.0f; t += 0.1f) {
            int ticks = MeltTimer.meltTicks(t, false);
            assertTrue(ticks <= previous, "t=" + t);
            previous = ticks;
        }
    }

    @Test
    void finiteTimesAreClamped() {
        assertEquals(MeltTimer.MAX_FINITE_MELT_TICKS, MeltTimer.meltTicks(0.16f, false));
        assertEquals(MeltTimer.MIN_MELT_TICKS, MeltTimer.meltTicks(50f, false));
    }

    @Test
    void packedIceLastsThreeTimesLonger() {
        assertEquals(18000, MeltTimer.meltTicks(0.8f, true));
        assertEquals(Integer.MAX_VALUE, MeltTimer.meltTicks(0.1f, true));
    }
}
```

`src/test/java/com/avatarbending/core/water/WaterEditRulesTest.java`:

```java
package com.avatarbending.core.water;

import com.avatarbending.core.water.WaterEditRules.Action;
import com.avatarbending.core.water.WaterEditRules.Target;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WaterEditRulesTest {
    @Test
    void waterExtinguishesHydratesMudsAndWaterlogs() {
        assertEquals(Action.EXTINGUISH, WaterEditRules.onWater(Target.FIRE, false));
        assertEquals(Action.HYDRATE, WaterEditRules.onWater(Target.FARMLAND, false));
        assertEquals(Action.MUD, WaterEditRules.onWater(Target.DIRT, false));
        assertEquals(Action.WATERLOG, WaterEditRules.onWater(Target.WATERLOGGABLE, false));
    }

    @Test
    void waterLaysSnowOnlyInColdBiomes() {
        assertEquals(Action.LAY_SNOW, WaterEditRules.onWater(Target.SNOW_LAYER_SPOT, true));
        assertEquals(Action.NONE, WaterEditRules.onWater(Target.SNOW_LAYER_SPOT, false));
    }

    @Test
    void waterLeavesWaterIceAndEverythingElseAlone() {
        assertEquals(Action.NONE, WaterEditRules.onWater(Target.WATER_SOURCE, true));
        assertEquals(Action.NONE, WaterEditRules.onWater(Target.ICE, true));
        assertEquals(Action.NONE, WaterEditRules.onWater(Target.OTHER, true));
        assertEquals(Action.NONE, WaterEditRules.onWater(null, true));
    }

    @Test
    void freezingTurnsWaterToIceSnuffsFireAndFrostsGround() {
        assertEquals(Action.FREEZE, WaterEditRules.onFreeze(Target.WATER_SOURCE));
        assertEquals(Action.EXTINGUISH, WaterEditRules.onFreeze(Target.FIRE));
        assertEquals(Action.LAY_SNOW, WaterEditRules.onFreeze(Target.SNOW_LAYER_SPOT));
        assertEquals(Action.NONE, WaterEditRules.onFreeze(Target.WATERLOGGABLE));
        assertEquals(Action.NONE, WaterEditRules.onFreeze(Target.ICE));
        assertEquals(Action.NONE, WaterEditRules.onFreeze(Target.DIRT));
        assertEquals(Action.NONE, WaterEditRules.onFreeze(null));
    }

    @Test
    void meltingOnlyTurnsIceBackToWater() {
        assertEquals(Action.MELT, WaterEditRules.onMelt(Target.ICE));
        for (Target t : Target.values()) {
            if (t != Target.ICE) assertEquals(Action.NONE, WaterEditRules.onMelt(t), t.name());
        }
        assertEquals(Action.NONE, WaterEditRules.onMelt(null));
    }
}
```

- [ ] **Step 2: Run them to make sure they fail**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew test --tests '*PhaseChangeRulesTest*' --tests '*MeltTimerTest*' --tests '*WaterEditRulesTest*' --console=plain`
Expected: FAIL — `cannot find symbol` for `PhaseChangeRules`, `MeltTimer`, `WaterEditRules`.

- [ ] **Step 3: Implement `PhaseChangeRules`**

`src/main/java/com/avatarbending/core/water/PhaseChangeRules.java`:

```java
package com.avatarbending.core.water;

import com.avatarbending.core.MasteryTier;

/**
 * Deviation D1: freezing a held or thrown mass (R, "the phase-change rule") is available from
 * Novice, scaled so the Novice freeze is small, slow to set, brittle and short-lived. Phase Change
 * (#13, "the mark of a master waterbender") makes it instant and lets the bender counter-phase an
 * enemy's construct. Pure.
 */
public final class PhaseChangeRules {
    /**
     * @param setTicks      ticks between pressing R and the mass being solid
     * @param lifetimeTicks how long a frozen construct lasts before it breaks up
     * @param brittleness   fraction of durability lost per hit (1.0 = shatters on the first hit)
     */
    public record Freeze(int setTicks, int lifetimeTicks, float brittleness) {}

    public static final Freeze NOVICE_FREEZE = new Freeze(20, 600, 1.0f);
    public static final Freeze ADEPT_FREEZE = new Freeze(10, 1200, 0.6f);
    public static final Freeze MASTER_FREEZE = new Freeze(5, 2400, 0.3f);
    public static final Freeze PHASE_CHANGE_FREEZE = new Freeze(0, 6000, 0.1f);

    private PhaseChangeRules() {}

    public static Freeze freezeFor(MasteryTier tier, boolean phaseChangeLearned) {
        if (phaseChangeLearned) return PHASE_CHANGE_FREEZE;
        if (tier == null) return NOVICE_FREEZE;
        return switch (tier) {
            case NOVICE -> NOVICE_FREEZE;
            case ADEPT -> ADEPT_FREEZE;
            case MASTER -> MASTER_FREEZE;
        };
    }

    /** Pakku's counter: seizing an enemy's water and changing its state is Phase Change only. */
    public static boolean canCounterPhase(boolean phaseChangeLearned) {
        return phaseChangeLearned;
    }
}
```

- [ ] **Step 4: Implement `MeltTimer`**

`src/main/java/com/avatarbending/core/water/MeltTimer.java`:

```java
package com.avatarbending.core.water;

/**
 * Deviation D2: bent ice persists as real blocks and melts on a timer that scales with biome
 * temperature, keeping canon's hot-biome weakness meaningful. Frozen biomes (temperature at or
 * below vanilla's 0.15 snow line) never melt it. Pure.
 */
public final class MeltTimer {
    public static final float FROZEN_BIOME_THRESHOLD = 0.15f;
    /** Chosen so plains (0.8) melts in 6000 ticks: 3900 / (0.8 - 0.15) = 6000. */
    public static final double MELT_CONSTANT = 3900.0;
    public static final int MIN_MELT_TICKS = 600;
    public static final int MAX_FINITE_MELT_TICKS = 72000;
    public static final int PACKED_FACTOR = 3;

    private MeltTimer() {}

    /** @return ticks until the ice melts, or Integer.MAX_VALUE for never. */
    public static int meltTicks(float biomeTemperature, boolean packed) {
        if (!(biomeTemperature > FROZEN_BIOME_THRESHOLD)) return Integer.MAX_VALUE; // also NaN
        double excess = (double) biomeTemperature - (double) FROZEN_BIOME_THRESHOLD;
        long ticks = Math.round(MELT_CONSTANT / excess);
        ticks = Math.max(MIN_MELT_TICKS, Math.min(MAX_FINITE_MELT_TICKS, ticks));
        if (packed) ticks *= PACKED_FACTOR;
        return (int) ticks;
    }
}
```

- [ ] **Step 5: Implement `WaterEditRules`**

`src/main/java/com/avatarbending/core/water/WaterEditRules.java`:

```java
package com.avatarbending.core.water;

/**
 * Master spec 5.4, water row: what a water, freezing or melting effect does to the block it
 * reaches. Plan D classifies the block into a {@link Target} and performs the returned
 * {@link Action} through its vetoable, capped world-edit routine (snapshot, set, post the Forge
 * event with the player as actor, restore on veto; never block entities; never drops). Pure.
 */
public final class WaterEditRules {
    public enum Target { FIRE, FARMLAND, DIRT, WATER_SOURCE, ICE, SNOW_LAYER_SPOT, WATERLOGGABLE, OTHER }

    public enum Action { EXTINGUISH, HYDRATE, MUD, FREEZE, MELT, LAY_SNOW, WATERLOG, NONE }

    private WaterEditRules() {}

    /** Liquid water arriving: "extinguishes fire; hydrates farmland and turns dirt to mud;
     *  waterlogs blocks; lays snow in cold biomes". */
    public static Action onWater(Target target, boolean coldBiome) {
        if (target == null) return Action.NONE;
        return switch (target) {
            case FIRE -> Action.EXTINGUISH;
            case FARMLAND -> Action.HYDRATE;
            case DIRT -> Action.MUD;
            case WATERLOGGABLE -> Action.WATERLOG;
            case SNOW_LAYER_SPOT -> coldBiome ? Action.LAY_SNOW : Action.NONE;
            case WATER_SOURCE, ICE, OTHER -> Action.NONE;
        };
    }

    /** A freezing effect (R, Ice Breath): "freezes water to ice"; frost snuffs fire and lays snow. */
    public static Action onFreeze(Target target) {
        if (target == null) return Action.NONE;
        return switch (target) {
            case WATER_SOURCE -> Action.FREEZE;
            case FIRE -> Action.EXTINGUISH;
            case SNOW_LAYER_SPOT -> Action.LAY_SNOW;
            case FARMLAND, DIRT, ICE, WATERLOGGABLE, OTHER -> Action.NONE;
        };
    }

    /** A melting effect (steam, phase change back): "ice back to water". */
    public static Action onMelt(Target target) {
        return target == Target.ICE ? Action.MELT : Action.NONE;
    }
}
```

- [ ] **Step 6: Run the tests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew test --tests '*PhaseChangeRulesTest*' --tests '*MeltTimerTest*' --tests '*WaterEditRulesTest*' --console=plain`
Expected: PASS, 15 tests (5 + 5 + 5).

- [ ] **Step 7: Prove the key tests can fail**

(a) In `MeltTimer.meltTicks` temporarily change `!(biomeTemperature > FROZEN_BIOME_THRESHOLD)` to
`biomeTemperature < FROZEN_BIOME_THRESHOLD`. Re-run Step 6. Expected: RED — `frozenBiomesNeverMelt`
fails at exactly 0.15 and on NaN. Restore.
(b) In `PhaseChangeRules.freezeFor` temporarily move `if (phaseChangeLearned) return PHASE_CHANGE_FREEZE;`
below the null-tier line and change it to `if (phaseChangeLearned && tier == MasteryTier.MASTER)`.
Re-run. Expected: RED — `phaseChangeMakesItInstantAtAnyTier` fails. Restore; green.

- [ ] **Step 8: Commit**

```bash
git add src/main/java/com/avatarbending/core/water/PhaseChangeRules.java src/main/java/com/avatarbending/core/water/MeltTimer.java src/main/java/com/avatarbending/core/water/WaterEditRules.java src/test/java/com/avatarbending/core/water/PhaseChangeRulesTest.java src/test/java/com/avatarbending/core/water/MeltTimerTest.java src/test/java/com/avatarbending/core/water/WaterEditRulesTest.java
git commit -m "feat(water): add D1 freeze rules, D2 melt timer and water world-edit table

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 7: `WaterProfile` (+ codec round-trip) and `WaterPurityTest`

Ruling P-11: water-specific player data lives in a pure `WaterProfile`, not in `BenderState`
(1A-owned, shared by six plans). Its persistence format is a plain `Map<String, Object>`, the same
pattern as `core/BenderCodec`, so the format itself is unit tested without Minecraft. This task also
adds the compiled-bytes purity guard for every pure class of this plan.

**Files:**
- Create: `src/main/java/com/avatarbending/core/water/WaterProfile.java`
- Test: `src/test/java/com/avatarbending/core/water/WaterProfileTest.java`
- Test: `src/test/java/com/avatarbending/core/water/WaterPurityTest.java`

**Interfaces:**
- Consumes: nothing.
- Produces (pure) — `WaterProfile`:
  - fields with getters/setters: `boolean bloodbender` (`isBloodbender`/`setBloodbender`); `long eclipseStrippedUntilDay` (−1 = none; `get…`/`set…`); `long oasisBlessingUntil` (game time, −1 none); `long pushPullWindowUntil` (game time, −1 none); `String iceDodgingMark` (`""`/`"brave"`/`"wise"`/`"trusted"`; any other value, including null, is stored as `""`); `UUID betrothedTo` (nullable); `boolean waterSkinGranted` (`isWaterSkinGranted`/`setWaterSkinGranted`).
  - `boolean isStripped(long currentDay)`, `boolean hasOasisBlessing(long gameTime)`, `boolean pushPullWindowOpen(long gameTime)` — each "until" is exclusive; −1 means never.
  - `Map<String, Object> write()` / `static WaterProfile read(Map<String, Object>)`; key constants `BLOODBENDER`, `ECLIPSE_STRIPPED_UNTIL_DAY`, `OASIS_BLESSING_UNTIL`, `PUSH_PULL_WINDOW_UNTIL`, `ICE_DODGING_MARK`, `BETROTHED_TO`, `WATER_SKIN_GRANTED`; `MARKS = Set.of("", "brave", "wise", "trusted")`. Value types: `Boolean`, `Long` (reader accepts any `Number`), `String` (UUID as its string form; key absent when null).
  - `equals` / `hashCode` / `toString` over all fields.

- [ ] **Step 1: Write the failing tests**

`src/test/java/com/avatarbending/core/water/WaterProfileTest.java`:

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class WaterProfileTest {
    private static WaterProfile everythingSet() {
        WaterProfile p = new WaterProfile();
        p.setBloodbender(true);
        p.setEclipseStrippedUntilDay(64L);
        p.setOasisBlessingUntil(123_456L);
        p.setPushPullWindowUntil(789L);
        p.setIceDodgingMark("wise");
        p.setBetrothedTo(UUID.fromString("12345678-1234-1234-1234-123456789abc"));
        p.setWaterSkinGranted(true);
        return p;
    }

    @Test
    void defaultsAreEmpty() {
        WaterProfile p = new WaterProfile();
        assertFalse(p.isBloodbender());
        assertEquals(-1L, p.getEclipseStrippedUntilDay());
        assertEquals(-1L, p.getOasisBlessingUntil());
        assertEquals(-1L, p.getPushPullWindowUntil());
        assertEquals("", p.getIceDodgingMark());
        assertNull(p.getBetrothedTo());
        assertFalse(p.isWaterSkinGranted());
    }

    @Test
    void roundTripPreservesEveryField() {
        WaterProfile original = everythingSet();
        WaterProfile restored = WaterProfile.read(original.write());
        assertEquals(original, restored);
        assertEquals(original.hashCode(), restored.hashCode());
    }

    @Test
    void roundTripOfDefaultsOmitsThePartner() {
        Map<String, Object> flat = new WaterProfile().write();
        assertFalse(flat.containsKey(WaterProfile.BETROTHED_TO));
        assertEquals(new WaterProfile(), WaterProfile.read(flat));
    }

    @Test
    void emptyOrNullMapReadsAsDefaults() {
        assertEquals(new WaterProfile(), WaterProfile.read(Map.of()));
        assertEquals(new WaterProfile(), WaterProfile.read(null));
    }

    @Test
    void readerAcceptsAnyNumberForLongs() {
        Map<String, Object> flat = new HashMap<>();
        flat.put(WaterProfile.ECLIPSE_STRIPPED_UNTIL_DAY, 16);
        assertEquals(16L, WaterProfile.read(flat).getEclipseStrippedUntilDay());
    }

    @Test
    void badDataFallsBackInsteadOfThrowing() {
        Map<String, Object> flat = new HashMap<>();
        flat.put(WaterProfile.ICE_DODGING_MARK, "coward");
        flat.put(WaterProfile.BETROTHED_TO, "not-a-uuid");
        flat.put(WaterProfile.BLOODBENDER, "yes");
        WaterProfile p = WaterProfile.read(flat);
        assertEquals("", p.getIceDodgingMark());
        assertNull(p.getBetrothedTo());
        assertFalse(p.isBloodbender());
    }

    @Test
    void invalidMarkIsNormalised() {
        WaterProfile p = new WaterProfile();
        p.setIceDodgingMark("brave");
        assertEquals("brave", p.getIceDodgingMark());
        p.setIceDodgingMark(null);
        assertEquals("", p.getIceDodgingMark());
        p.setIceDodgingMark("Trusted");
        assertEquals("", p.getIceDodgingMark());
    }

    @Test
    void untilFieldsAreExclusiveAndMinusOneMeansNever() {
        WaterProfile p = new WaterProfile();
        assertFalse(p.isStripped(0L));
        assertFalse(p.hasOasisBlessing(0L));
        assertFalse(p.pushPullWindowOpen(0L));
        p.setEclipseStrippedUntilDay(8L);
        p.setOasisBlessingUntil(1000L);
        p.setPushPullWindowUntil(60L);
        assertTrue(p.isStripped(7L));
        assertFalse(p.isStripped(8L));
        assertTrue(p.hasOasisBlessing(999L));
        assertFalse(p.hasOasisBlessing(1000L));
        assertTrue(p.pushPullWindowOpen(59L));
        assertFalse(p.pushPullWindowOpen(60L));
    }
}
```

`src/test/java/com/avatarbending/core/water/WaterPurityTest.java`:

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.fail;

/**
 * Plan A purity rule: the pure water classes must never reference net/minecraft or
 * net/minecraftforge, so they stay JUnit-testable. core/water also holds Minecraft-aware classes
 * (WaterProfiles, WaterSourceScanner, WaterChiSampler, LunarEvents, WaterPassiveHandler), so this
 * checks an explicit list, including nested types (Outer$Inner.class). Same byte-scan technique as
 * ClientBoundaryTest; skips when nothing is compiled yet.
 */
class WaterPurityTest {
    private static final List<String> PURE = List.of(
            "WaterPhase", "LunarCalendar", "LunarEclipseSchedule", "LunarWatch", "WaterIds",
            "WaterSourceRules", "WaterChiConditions", "WaterPassives", "WaterProgression",
            "HeldWaterTracker", "PhaseChangeRules", "MeltTimer", "WaterEditRules", "WaterProfile");

    private static final List<byte[]> FORBIDDEN = List.of(
            "net/minecraft".getBytes(StandardCharsets.UTF_8),
            "net/minecraftforge".getBytes(StandardCharsets.UTF_8));

    @Test
    void pureWaterClassesNeverReferenceMinecraftOrForge() throws IOException {
        Path dir = Paths.get("build", "classes", "java", "main", "com", "avatarbending", "core", "water");
        Assumptions.assumeTrue(Files.isDirectory(dir), "nothing compiled yet at " + dir.toAbsolutePath());

        Set<String> seen = new HashSet<>();
        List<String> violations = new ArrayList<>();
        try (Stream<Path> files = Files.list(dir)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".class")).toList()) {
                String name = file.getFileName().toString();
                String outer = name.substring(0, name.length() - ".class".length()).split("\\$")[0];
                if (!PURE.contains(outer)) continue;
                seen.add(outer);
                byte[] bytes = Files.readAllBytes(file);
                for (byte[] needle : FORBIDDEN) {
                    if (indexOf(bytes, needle) >= 0) {
                        violations.add(name + " references " + new String(needle, StandardCharsets.UTF_8));
                    }
                }
            }
        }
        List<String> missing = new ArrayList<>(PURE);
        missing.removeAll(seen);
        if (!missing.isEmpty()) fail("pure water classes not found in " + dir + ": " + missing);
        if (!violations.isEmpty()) fail("pure water classes must not touch Minecraft/Forge:\n"
                + String.join("\n", violations));
    }

    private static int indexOf(byte[] haystack, byte[] needle) {
        outer:
        for (int i = 0; i <= haystack.length - needle.length; i++) {
            for (int j = 0; j < needle.length; j++) {
                if (haystack[i + j] != needle[j]) continue outer;
            }
            return i;
        }
        return -1;
    }
}
```

- [ ] **Step 2: Run them to make sure they fail**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew test --tests '*WaterProfileTest*' --tests '*WaterPurityTest*' --console=plain`
Expected: FAIL — `cannot find symbol: class WaterProfile` (compilation).

- [ ] **Step 3: Implement `WaterProfile`**

`src/main/java/com/avatarbending/core/water/WaterProfile.java`:

```java
package com.avatarbending.core.water;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Water-only per-player data (ruling P-11), persisted by WaterProfiles under the player's
 * persisted Forge NBT so it survives death. The format is a plain map, the same pattern as
 * core/BenderCodec, so it is unit tested without Minecraft.
 *
 * <ul>
 *   <li>bloodbender — learned from Hama's scroll; permanent and public (water spec 2.3)</li>
 *   <li>eclipseStrippedUntilDay — harming Tui or La strips bending until the next full moon (spec 6)</li>
 *   <li>oasisBlessingUntil — the full-moon offering's temporary lunar blessing (spec 6)</li>
 *   <li>pushPullWindowUntil — "Push and pull" window after a block or deflect (spec 2.1)</li>
 *   <li>iceDodgingMark — Mark of the Brave / Wise / Trusted (spec 6)</li>
 *   <li>betrothedTo — the betrothal partner (spec 6)</li>
 *   <li>waterSkinGranted — the ice-dodging run's first water skin was given (spec 6)</li>
 * </ul>
 */
public final class WaterProfile {
    public static final String BLOODBENDER = "bloodbender";
    public static final String ECLIPSE_STRIPPED_UNTIL_DAY = "eclipseStrippedUntilDay";
    public static final String OASIS_BLESSING_UNTIL = "oasisBlessingUntil";
    public static final String PUSH_PULL_WINDOW_UNTIL = "pushPullWindowUntil";
    public static final String ICE_DODGING_MARK = "iceDodgingMark";
    public static final String BETROTHED_TO = "betrothedTo";
    public static final String WATER_SKIN_GRANTED = "waterSkinGranted";

    public static final Set<String> MARKS = Set.of("", "brave", "wise", "trusted");

    private boolean bloodbender;
    private long eclipseStrippedUntilDay = -1L;
    private long oasisBlessingUntil = -1L;
    private long pushPullWindowUntil = -1L;
    private String iceDodgingMark = "";
    private UUID betrothedTo;
    private boolean waterSkinGranted;

    public boolean isBloodbender() { return bloodbender; }
    public void setBloodbender(boolean value) { bloodbender = value; }

    public long getEclipseStrippedUntilDay() { return eclipseStrippedUntilDay; }
    public void setEclipseStrippedUntilDay(long day) { eclipseStrippedUntilDay = day; }

    public long getOasisBlessingUntil() { return oasisBlessingUntil; }
    public void setOasisBlessingUntil(long gameTime) { oasisBlessingUntil = gameTime; }

    public long getPushPullWindowUntil() { return pushPullWindowUntil; }
    public void setPushPullWindowUntil(long gameTime) { pushPullWindowUntil = gameTime; }

    public String getIceDodgingMark() { return iceDodgingMark; }
    /** Anything other than "", "brave", "wise" or "trusted" (exact, lower case) is stored as "". */
    public void setIceDodgingMark(String mark) { iceDodgingMark = MARKS.contains(mark) ? mark : ""; }

    public UUID getBetrothedTo() { return betrothedTo; }
    public void setBetrothedTo(UUID partner) { betrothedTo = partner; }

    public boolean isWaterSkinGranted() { return waterSkinGranted; }
    public void setWaterSkinGranted(boolean value) { waterSkinGranted = value; }

    public boolean isStripped(long currentDay) {
        return eclipseStrippedUntilDay >= 0L && currentDay < eclipseStrippedUntilDay;
    }

    public boolean hasOasisBlessing(long gameTime) {
        return oasisBlessingUntil >= 0L && gameTime < oasisBlessingUntil;
    }

    public boolean pushPullWindowOpen(long gameTime) {
        return pushPullWindowUntil >= 0L && gameTime < pushPullWindowUntil;
    }

    public Map<String, Object> write() {
        Map<String, Object> out = new HashMap<>();
        out.put(BLOODBENDER, bloodbender);
        out.put(ECLIPSE_STRIPPED_UNTIL_DAY, eclipseStrippedUntilDay);
        out.put(OASIS_BLESSING_UNTIL, oasisBlessingUntil);
        out.put(PUSH_PULL_WINDOW_UNTIL, pushPullWindowUntil);
        out.put(ICE_DODGING_MARK, iceDodgingMark);
        if (betrothedTo != null) out.put(BETROTHED_TO, betrothedTo.toString());
        out.put(WATER_SKIN_GRANTED, waterSkinGranted);
        return out;
    }

    public static WaterProfile read(Map<String, Object> in) {
        WaterProfile p = new WaterProfile();
        if (in == null) return p;
        p.bloodbender = in.get(BLOODBENDER) instanceof Boolean b && b;
        p.eclipseStrippedUntilDay = readLong(in, ECLIPSE_STRIPPED_UNTIL_DAY);
        p.oasisBlessingUntil = readLong(in, OASIS_BLESSING_UNTIL);
        p.pushPullWindowUntil = readLong(in, PUSH_PULL_WINDOW_UNTIL);
        p.setIceDodgingMark(in.get(ICE_DODGING_MARK) instanceof String s ? s : "");
        if (in.get(BETROTHED_TO) instanceof String s) {
            try {
                p.betrothedTo = UUID.fromString(s);
            } catch (IllegalArgumentException malformed) {
                p.betrothedTo = null;
            }
        }
        p.waterSkinGranted = in.get(WATER_SKIN_GRANTED) instanceof Boolean b && b;
        return p;
    }

    private static long readLong(Map<String, Object> in, String key) {
        return in.get(key) instanceof Number n ? n.longValue() : -1L;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof WaterProfile p)) return false;
        return bloodbender == p.bloodbender
                && eclipseStrippedUntilDay == p.eclipseStrippedUntilDay
                && oasisBlessingUntil == p.oasisBlessingUntil
                && pushPullWindowUntil == p.pushPullWindowUntil
                && iceDodgingMark.equals(p.iceDodgingMark)
                && Objects.equals(betrothedTo, p.betrothedTo)
                && waterSkinGranted == p.waterSkinGranted;
    }

    @Override
    public int hashCode() {
        return Objects.hash(bloodbender, eclipseStrippedUntilDay, oasisBlessingUntil,
                pushPullWindowUntil, iceDodgingMark, betrothedTo, waterSkinGranted);
    }

    @Override
    public String toString() {
        return "WaterProfile" + write();
    }
}
```

- [ ] **Step 4: Run the tests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew test --tests '*WaterProfileTest*' --tests '*WaterPurityTest*' --console=plain`
Expected: PASS, 9 tests (8 + 1). `WaterPurityTest` must report PASSED, not SKIPPED (Gradle compiles main before test, so the directory exists).

- [ ] **Step 5: Prove both tests can fail**

(a) In `WaterProfile.write()` temporarily delete the line `out.put(WATER_SKIN_GRANTED, waterSkinGranted);`.
Re-run Step 4. Expected: RED — `roundTripPreservesEveryField`. Restore.
(b) In `MeltTimer.meltTicks` temporarily add, as the first statement,
`if (biomeTemperature == 12345f) return net.minecraft.util.Mth.floor(biomeTemperature);`. Re-run
Step 4. Expected: RED — `WaterPurityTest` reports `MeltTimer.class references net/minecraft`.
Restore; green.

- [ ] **Step 6: Run the whole unit suite**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew test --console=plain`
Expected: BUILD SUCCESSFUL — the 91 baseline tests plus the 91 added in Tasks 2-7 (24 + 11 + 15 + 17 + 15 + 9), zero failures; `ClientBoundaryTest` passes.

- [ ] **Step 7: Commit**

```bash
git add src/main/java/com/avatarbending/core/water/WaterProfile.java src/test/java/com/avatarbending/core/water/WaterProfileTest.java src/test/java/com/avatarbending/core/water/WaterPurityTest.java
git commit -m "feat(water): add WaterProfile with map codec and the water purity guard

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 8: `WaterProfiles` — the profile in persisted player NBT, surviving death

**How death is handled (verified, not assumed).** `javap -c` on `ServerPlayer.restoreFrom(ServerPlayer, boolean)`
in the mapped Forge 47.4.23 jar shows Forge's patch, at offsets 296-328, copying the old player's
`getPersistentData().get("PlayerPersisted")` into the new player's persistent data
**unconditionally** (for death and for End-portal return alike), and only then, at offset 340,
calling `ForgeEventFactory.onPlayerClone`. `Player.PERSISTED_NBT_TAG` is the constant
`"PlayerPersisted"`, and `Entity.saveWithoutId` writes `persistentData` under `"ForgeData"`.
So a profile stored under `PlayerPersisted` survives death and save/load with **no `PlayerEvent.Clone`
handler** — adding one would copy the same tag twice. The GameTest below proves it through the real
`restoreFrom`, and its break step proves that data stored *outside* `PlayerPersisted` is lost.

**Files:**
- Create: `src/main/java/com/avatarbending/core/water/WaterProfiles.java`
- Create: `src/main/java/com/avatarbending/gametest/water/WaterTestPlayers.java`
- Test: `src/main/java/com/avatarbending/gametest/water/WaterProfilesGameTests.java`

**Interfaces:**
- Consumes: `WaterProfile.write/read` and its key constants; `BenderData.of(Player)`, `BenderState.forceElement/setTier` (Plan 1A).
- Produces:
  - `WaterProfiles.KEY = "avatarbending_water"`; `static WaterProfile get(ServerPlayer)` (a fresh copy — callers mutate it and then `save`); `static void save(ServerPlayer, WaterProfile)`; `static CompoundTag toTag(WaterProfile)`; `static WaterProfile fromTag(CompoundTag)`.
  - Test helper `gametest/water/WaterTestPlayers` (not a GameTest holder): `WIDTH = 16`, `DEPTH = 12`; `static void buildFloor(GameTestHelper, Block)`; `static ServerPlayer detached(GameTestHelper)`; `static ServerPlayer networked(GameTestHelper)`; `static ServerPlayer at(ServerPlayer, GameTestHelper, int relX, int relY, int relZ)` (moves the player to the block centre, returns it); `static BenderState makeBender(ServerPlayer, Element, MasteryTier)`.

- [ ] **Step 1: Create the shared GameTest helper**

`src/main/java/com/avatarbending/gametest/water/WaterTestPlayers.java`:

```java
package com.avatarbending.gametest.water;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.block.Block;

import java.util.UUID;

/**
 * Shared setup for the Plan A water GameTests. Players are built exactly as FireFistsGameTests
 * (detached: never through PlayerList#placeNewPlayer, whose join sync NPEs headless) and
 * ScrollAndEquipGameTests (networked: a channel-less Connection so messages, sounds and
 * BenderCapability.sync are queued and dropped instead of NPEing). Neither is added to the level,
 * so neither appears in ServerLevel#players().
 */
public final class WaterTestPlayers {
    public static final int WIDTH = 16;
    public static final int DEPTH = 12;

    private WaterTestPlayers() {}

    public static void buildFloor(GameTestHelper helper, Block material) {
        for (int x = 0; x < WIDTH; x++) {
            for (int z = 0; z < DEPTH; z++) {
                helper.setBlock(x, 0, z, material);
            }
        }
    }

    public static ServerPlayer detached(GameTestHelper helper) {
        var level = helper.getLevel();
        return new ServerPlayer(level.getServer(), level,
                new GameProfile(UUID.randomUUID(), "avatarbending-water-test"));
    }

    public static ServerPlayer networked(GameTestHelper helper) {
        ServerPlayer player = detached(helper);
        // The constructor wires itself: player.connection = this; connection.setListener(this).
        new ServerGamePacketListenerImpl(helper.getLevel().getServer(),
                new Connection(PacketFlow.SERVERBOUND), player);
        return player;
    }

    /** Stands the player at the centre of the given relative block, looking south. */
    public static ServerPlayer at(ServerPlayer player, GameTestHelper helper, int relX, int relY, int relZ) {
        BlockPos abs = helper.absolutePos(new BlockPos(relX, relY, relZ));
        player.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, 0f, 0f);
        return player;
    }

    public static BenderState makeBender(ServerPlayer player, Element element, MasteryTier tier) {
        BenderState state = BenderData.of(player).resolve()
                .orElseThrow(() -> new IllegalStateException("BenderData not attached"))
                .state();
        state.forceElement(element);
        state.setTier(tier);
        return state;
    }
}
```

- [ ] **Step 2: Write the failing GameTests**

`src/main/java/com/avatarbending/gametest/water/WaterProfilesGameTests.java`:

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.water.WaterProfile;
import com.avatarbending.core.water.WaterProfiles;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** Plan A Task 8: WaterProfile survives death (the real ServerPlayer.restoreFrom) and saving. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterProfilesGameTests {

    private WaterProfilesGameTests() {}

    private static WaterProfile sample() {
        WaterProfile p = new WaterProfile();
        p.setBloodbender(true);
        p.setEclipseStrippedUntilDay(64L);
        p.setOasisBlessingUntil(5000L);
        p.setIceDodgingMark("wise");
        p.setBetrothedTo(UUID.randomUUID());
        p.setWaterSkinGranted(true);
        return p;
    }

    @GameTest(template = "empty")
    public static void waterProfileSurvivesDeathClone(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        ServerPlayer beforeDeath = WaterTestPlayers.networked(helper);
        WaterProfile profile = sample();
        WaterProfiles.save(beforeDeath, profile);

        ServerPlayer respawned = WaterTestPlayers.networked(helper);
        helper.assertTrue(WaterProfiles.get(respawned).equals(new WaterProfile()),
                "setup: a fresh player must start with a default profile");

        respawned.restoreFrom(beforeDeath, false); // false = the death path of PlayerList.respawn

        WaterProfile after = WaterProfiles.get(respawned);
        helper.assertTrue(after.equals(profile),
                "the water profile must survive a death clone, expected " + profile + " got " + after);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void waterProfileIsWrittenIntoSavedPlayerData(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        ServerPlayer player = WaterTestPlayers.networked(helper);
        WaterProfile profile = sample();
        WaterProfiles.save(player, profile);

        CompoundTag saved = player.saveWithoutId(new CompoundTag());
        CompoundTag stored = saved.getCompound("ForgeData")
                .getCompound(Player.PERSISTED_NBT_TAG)
                .getCompound(WaterProfiles.KEY);

        helper.assertTrue(WaterProfiles.fromTag(stored).equals(profile),
                "the saved player NBT must carry the water profile under "
                        + "ForgeData/PlayerPersisted/" + WaterProfiles.KEY);
        helper.succeed();
    }
}
```

- [ ] **Step 3: Build to confirm it fails to compile**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew compileJava --console=plain`
Expected: FAIL — `cannot find symbol: class WaterProfiles`.

- [ ] **Step 4: Implement `WaterProfiles`**

`src/main/java/com/avatarbending/core/water/WaterProfiles.java`:

```java
package com.avatarbending.core.water;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;

/**
 * Stores a player's {@link WaterProfile} at
 * {@code getPersistentData()/PlayerPersisted/avatarbending_water} (ruling P-11). Forge's patched
 * {@code ServerPlayer.restoreFrom} copies the whole {@code PlayerPersisted} compound to the new
 * player before firing {@code PlayerEvent.Clone}, on death and on End return alike, so no clone
 * handler is needed; {@code Entity.saveWithoutId} writes it under {@code ForgeData}. The format is
 * owned by WaterProfile.write/read; this class only converts to and from CompoundTag.
 */
public final class WaterProfiles {
    public static final String KEY = "avatarbending_water";

    private WaterProfiles() {}

    /** A fresh copy; mutate it and call {@link #save} to persist. */
    public static WaterProfile get(ServerPlayer player) {
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        return fromTag(persisted.getCompound(KEY));
    }

    public static void save(ServerPlayer player, WaterProfile profile) {
        CompoundTag root = player.getPersistentData();
        // getCompound returns the live child when present, or a new detached tag when absent,
        // so always put it back.
        CompoundTag persisted = root.getCompound(Player.PERSISTED_NBT_TAG);
        persisted.put(KEY, toTag(profile));
        root.put(Player.PERSISTED_NBT_TAG, persisted);
    }

    public static CompoundTag toTag(WaterProfile profile) {
        Map<String, Object> flat = profile.write();
        CompoundTag tag = new CompoundTag();
        tag.putBoolean(WaterProfile.BLOODBENDER, (Boolean) flat.get(WaterProfile.BLOODBENDER));
        tag.putLong(WaterProfile.ECLIPSE_STRIPPED_UNTIL_DAY,
                ((Number) flat.get(WaterProfile.ECLIPSE_STRIPPED_UNTIL_DAY)).longValue());
        tag.putLong(WaterProfile.OASIS_BLESSING_UNTIL,
                ((Number) flat.get(WaterProfile.OASIS_BLESSING_UNTIL)).longValue());
        tag.putLong(WaterProfile.PUSH_PULL_WINDOW_UNTIL,
                ((Number) flat.get(WaterProfile.PUSH_PULL_WINDOW_UNTIL)).longValue());
        tag.putString(WaterProfile.ICE_DODGING_MARK, (String) flat.get(WaterProfile.ICE_DODGING_MARK));
        if (flat.get(WaterProfile.BETROTHED_TO) instanceof String partner) {
            tag.putString(WaterProfile.BETROTHED_TO, partner);
        }
        tag.putBoolean(WaterProfile.WATER_SKIN_GRANTED, (Boolean) flat.get(WaterProfile.WATER_SKIN_GRANTED));
        return tag;
    }

    /** Only keys the tag actually has reach the map, so missing fields take WaterProfile's defaults. */
    public static WaterProfile fromTag(CompoundTag tag) {
        Map<String, Object> flat = new HashMap<>();
        if (tag.contains(WaterProfile.BLOODBENDER)) {
            flat.put(WaterProfile.BLOODBENDER, tag.getBoolean(WaterProfile.BLOODBENDER));
        }
        for (String key : new String[] {WaterProfile.ECLIPSE_STRIPPED_UNTIL_DAY,
                WaterProfile.OASIS_BLESSING_UNTIL, WaterProfile.PUSH_PULL_WINDOW_UNTIL}) {
            if (tag.contains(key)) flat.put(key, tag.getLong(key));
        }
        if (tag.contains(WaterProfile.ICE_DODGING_MARK)) {
            flat.put(WaterProfile.ICE_DODGING_MARK, tag.getString(WaterProfile.ICE_DODGING_MARK));
        }
        if (tag.contains(WaterProfile.BETROTHED_TO)) {
            flat.put(WaterProfile.BETROTHED_TO, tag.getString(WaterProfile.BETROTHED_TO));
        }
        if (tag.contains(WaterProfile.WATER_SKIN_GRANTED)) {
            flat.put(WaterProfile.WATER_SKIN_GRANTED, tag.getBoolean(WaterProfile.WATER_SKIN_GRANTED));
        }
        return WaterProfile.read(flat);
    }
}
```

- [ ] **Step 5: Build and run the GameTests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew build --console=plain`
Expected: `BUILD SUCCESSFUL`.

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew runGameTestServer --console=plain`
Expected: `All 18 required tests passed :)` (15 baseline + 3 water).

- [ ] **Step 6: Prove the death test can fail — and why the location matters**

In `WaterProfiles.save` temporarily replace the three body lines with
`player.getPersistentData().put(KEY, toTag(profile));` and in `get` replace the first line's
`player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG)` with `player.getPersistentData()`
(i.e. store at the root of Forge data instead of under `PlayerPersisted`). Re-run
`runGameTestServer`. Expected: RED — `waterprofilesurvivesdeathclone` fails ("the water profile must
survive a death clone"), because `restoreFrom` copies only `PlayerPersisted`. Restore both methods
and re-run to green.

- [ ] **Step 7: Commit**

```bash
git add src/main/java/com/avatarbending/core/water/WaterProfiles.java src/main/java/com/avatarbending/gametest/water/WaterTestPlayers.java src/main/java/com/avatarbending/gametest/water/WaterProfilesGameTests.java
git commit -m "feat(water): persist WaterProfile under PlayerPersisted so it survives death

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 9: `WaterSourceScanner` — bounded, cached source scan

Water spec 2.1 "Water source proximity": "a scaling radius check on water, ice, snow, cauldrons,
rain and the water skin"; condensation is always available except where water cannot exist.

**Files:**
- Create: `src/main/java/com/avatarbending/core/water/WaterSourceScanner.java`
- Test: `src/main/java/com/avatarbending/gametest/water/WaterSourceGameTests.java`

**Interfaces:**
- Consumes: `WaterSourceRules.SourceKind/SourceReport/isBulkBlockKind`; `WaterTestPlayers`.
- Produces:
  - `WaterSourceScanner.DEFAULT_RADIUS = 5`, `MAX_RADIUS = 8`, `RESCAN_INTERVAL_TICKS = 10`, `WATER_SKIN_ID = "avatarbending:water_skin"`.
  - `static WaterSourceRules.SourceReport scan(ServerPlayer player, int radius)` — radius clamped to `0..MAX_RADIUS`; cube of `(2r+1)^3` positions (1331 at the default).
  - `static WaterSourceRules.SourceReport cached(ServerPlayer player)` — rescans at `DEFAULT_RADIUS` at most once every 10 game ticks per player.
  - `static void forget(UUID player)` (logout), `static void forgetAll()` (server stop).
  - `static Biome.Precipitation precipitationAt(ServerLevel level, BlockPos pos)` — `NONE` unless it is raining, the position sees the sky, and the biome precipitates there (reused by `WaterChiSampler`).
  - `static WaterSourceRules.SourceKind classify(BlockState, FluidState)` (null when not a source).

**Classification (one kind per block, first match wins):** water fluid (includes waterlogged
blocks and kelp) → `WATER_SOURCE` if `isSource()` else `FLOWING_WATER`; `BlockTags.ICE` (ice,
packed, blue, frosted — verified in the 1.20.1 data tag) → `ICE`; `Blocks.SNOW`, `SNOW_BLOCK`,
`POWDER_SNOW` → `SNOW`; `Blocks.WATER_CAULDRON` → `CAULDRON`; `BlockTags.LEAVES`, `BlockTags.CROPS`,
`Blocks.VINE` → `PLANT`. Weather: rain **or snowfall** at the head → `RAIN` ("draw from the weather").
Inventory: any stack whose registry id is `avatarbending:water_skin` → `WATER_SKIN` (string lookup, so
this compiles before Plan B; Ruling A-4: presence counts, charge level is Plan B/D's concern).
`CONDENSATION` everywhere except `ultraWarm` dimensions (the Nether, where vanilla evaporates water).

- [ ] **Step 1: Write the failing GameTests**

`src/main/java/com/avatarbending/gametest/water/WaterSourceGameTests.java`:

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.water.WaterSourceRules;
import com.avatarbending.core.water.WaterSourceRules.SourceKind;
import com.avatarbending.core.water.WaterSourceScanner;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.EnumSet;

/**
 * Plan A Tasks 9-10: the source scanner and the chi sampler against a real level. The dry spot
 * (12, 1, 6) is more than DEFAULT_RADIUS (5) blocks from any water placed at x <= 6 in this
 * structure, and GameTestBatchRunner spaces neighbouring structures at least 5 (x) / 6 (z) blocks
 * apart, so no other test's water can reach it. GameTestServer starts with clear weather.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterSourceGameTests {

    private WaterSourceGameTests() {}

    @GameTest(template = "empty")
    public static void standingInWaterReportsWaterSource(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        helper.setBlock(3, 1, 3, Blocks.WATER);
        ServerPlayer player = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 3, 1, 3);

        WaterSourceRules.SourceReport report = WaterSourceScanner.scan(player, WaterSourceScanner.DEFAULT_RADIUS);

        helper.assertTrue(report.has(SourceKind.WATER_SOURCE),
                "a player standing in a water source must get WATER_SOURCE, got " + report.kinds());
        helper.assertTrue(report.nearestDistance() < 1.0,
                "the water block the player stands in is < 1 block away, got " + report.nearestDistance());
        helper.assertTrue(WaterSourceRules.canDraw("avatarbending:water_bullet", report),
                "any ability can draw while standing in water");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void waterCauldronCountsAsASource(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        helper.setBlock(6, 1, 3, Blocks.WATER_CAULDRON);
        ServerPlayer player = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 3, 1, 3);

        WaterSourceRules.SourceReport report = WaterSourceScanner.scan(player, WaterSourceScanner.DEFAULT_RADIUS);

        helper.assertTrue(report.has(SourceKind.CAULDRON),
                "a water cauldron 3 blocks away must be reported, got " + report.kinds());
        helper.assertTrue(report.nearestDistance() > 2.5 && report.nearestDistance() < 3.5,
                "the cauldron is ~3 blocks away, got " + report.nearestDistance());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void dryGroundLeavesOnlyCondensation(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        ServerPlayer player = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 12, 1, 6);

        WaterSourceRules.SourceReport report = WaterSourceScanner.scan(player, WaterSourceScanner.DEFAULT_RADIUS);

        helper.assertTrue(report.kinds().equals(EnumSet.of(SourceKind.CONDENSATION)),
                "dry overworld ground must report only CONDENSATION, got " + report.kinds());
        helper.assertTrue(WaterSourceRules.canDraw("ice_claws", report),
                "Ice Claws works off condensation alone");
        helper.assertFalse(WaterSourceRules.canDraw("water_whip", report),
                "Water Whip must not work with no source in range");
        helper.succeed();
    }
}
```

- [ ] **Step 2: Build to confirm it fails to compile**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew compileJava --console=plain`
Expected: FAIL — `cannot find symbol: class WaterSourceScanner`.

- [ ] **Step 3: Implement `WaterSourceScanner`**

`src/main/java/com/avatarbending/core/water/WaterSourceScanner.java`:

```java
package com.avatarbending.core.water;

import com.avatarbending.core.water.WaterSourceRules.SourceKind;
import com.avatarbending.core.water.WaterSourceRules.SourceReport;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.EnumSet;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Reads the world around a player into a {@link SourceReport} — water spec 2.1 "Water source
 * proximity". Bounded (radius clamped to {@link #MAX_RADIUS}) and cheap: {@link #cached} rescans at
 * most once every {@link #RESCAN_INTERVAL_TICKS} game ticks per player (the 16 GB constraint, as
 * FireChiSampler's throttle). Read-only: never edits a block.
 */
public final class WaterSourceScanner {
    public static final int DEFAULT_RADIUS = 5;
    public static final int MAX_RADIUS = 8;
    public static final int RESCAN_INTERVAL_TICKS = 10;
    public static final String WATER_SKIN_ID = "avatarbending:water_skin";

    private static final ResourceLocation WATER_SKIN = new ResourceLocation(WATER_SKIN_ID);
    private static final Map<UUID, Cached> CACHE = new ConcurrentHashMap<>();

    private record Cached(long gameTime, SourceReport report) {}

    private WaterSourceScanner() {}

    public static SourceReport scan(ServerPlayer player, int radius) {
        int r = Math.max(0, Math.min(MAX_RADIUS, radius));
        ServerLevel level = player.serverLevel();
        BlockPos center = player.blockPosition();
        double px = player.getX();
        double py = player.getY();
        double pz = player.getZ();

        EnumSet<SourceKind> kinds = EnumSet.noneOf(SourceKind.class);
        double nearestSq = Double.POSITIVE_INFINITY;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, -r, -r), center.offset(r, r, r))) {
            SourceKind kind = classify(level.getBlockState(pos), level.getFluidState(pos));
            if (kind == null) continue;
            kinds.add(kind);
            if (WaterSourceRules.isBulkBlockKind(kind)) {
                double dx = pos.getX() + 0.5 - px;
                double dy = pos.getY() + 0.5 - py;
                double dz = pos.getZ() + 0.5 - pz;
                nearestSq = Math.min(nearestSq, dx * dx + dy * dy + dz * dz);
            }
        }
        if (precipitationAt(level, center.above()) != Biome.Precipitation.NONE) kinds.add(SourceKind.RAIN);
        if (hasWaterSkin(player)) kinds.add(SourceKind.WATER_SKIN);
        if (!level.dimensionType().ultraWarm()) kinds.add(SourceKind.CONDENSATION);
        return new SourceReport(kinds, Math.sqrt(nearestSq));
    }

    public static SourceReport cached(ServerPlayer player) {
        long now = player.serverLevel().getGameTime();
        Cached c = CACHE.get(player.getUUID());
        if (c != null && now >= c.gameTime() && now - c.gameTime() < RESCAN_INTERVAL_TICKS) {
            return c.report();
        }
        SourceReport fresh = scan(player, DEFAULT_RADIUS);
        CACHE.put(player.getUUID(), new Cached(now, fresh));
        return fresh;
    }

    public static void forget(UUID player) {
        if (player != null) CACHE.remove(player);
    }

    public static void forgetAll() {
        CACHE.clear();
    }

    /** NONE unless it is raining, the position sees the sky, and the biome precipitates there. */
    public static Biome.Precipitation precipitationAt(ServerLevel level, BlockPos pos) {
        if (!level.isRaining() || !level.canSeeSky(pos)) return Biome.Precipitation.NONE;
        return level.getBiome(pos).value().getPrecipitationAt(pos);
    }

    /** @return the source kind this block provides, or null. One kind per block, first match wins. */
    public static SourceKind classify(BlockState state, FluidState fluid) {
        if (fluid.is(FluidTags.WATER)) {
            return fluid.isSource() ? SourceKind.WATER_SOURCE : SourceKind.FLOWING_WATER;
        }
        if (state.is(BlockTags.ICE)) return SourceKind.ICE;
        if (state.is(Blocks.SNOW) || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.POWDER_SNOW)) {
            return SourceKind.SNOW;
        }
        if (state.is(Blocks.WATER_CAULDRON)) return SourceKind.CAULDRON;
        if (state.is(BlockTags.LEAVES) || state.is(BlockTags.CROPS) || state.is(Blocks.VINE)) {
            return SourceKind.PLANT;
        }
        return null;
    }

    private static boolean hasWaterSkin(ServerPlayer player) {
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty() && WATER_SKIN.equals(ForgeRegistries.ITEMS.getKey(stack.getItem()))) {
                return true;
            }
        }
        return false;
    }
}
```

- [ ] **Step 4: Build and run the GameTests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew build --console=plain`
Expected: `BUILD SUCCESSFUL`.

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew runGameTestServer --console=plain`
Expected: `All 21 required tests passed :)` (15 baseline + 6 water).

- [ ] **Step 5: Prove the scanner tests can fail**

In `classify`, temporarily delete the whole `if (fluid.is(FluidTags.WATER)) { ... }` block. Re-run
`runGameTestServer`. Expected: RED — `standinginwaterreportswatersource` fails ("must get
WATER_SOURCE"). Restore. Then temporarily change `if (!level.dimensionType().ultraWarm())` to
`if (level.dimensionType().ultraWarm())`. Re-run. Expected: RED — `drygroundleavesonlycondensation`.
Restore; green.

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/avatarbending/core/water/WaterSourceScanner.java src/main/java/com/avatarbending/gametest/water/WaterSourceGameTests.java
git commit -m "feat(water): add bounded, cached WaterSourceScanner with GameTests

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 10: `WaterChiSampler` — world → `WaterChiConditions` → `ChiPool.tick`

The water twin of 1D Task 4's `FireChiSampler`: same public shape (`tick(ServerPlayer, ChiPool, int)`,
`multiplierFor(ServerPlayer)`, base regen `0.2f` per tick), same "the only place water's chi conditions
touch Minecraft types" role.

**Not wired here — Plan D does it.** Plan A does **not** modify `core/BenderCapability.java`. Plan 1D
Task 4 Step 8 rewrites the single chi line in `BenderCapability.tickPlayer` into an element-aware,
10-tick-throttled branch; Plan D (after merging 1D) adds the water branch there:
`else if (state.getElement() == Element.WATER) { if (player.tickCount % 10 == 0) WaterChiSampler.tick(player, state.chi(), 10); }`.
Until then water benders keep 1A's flat `0.25f` regen. The throttle matters because `inputsFor` asks
`WaterSourceScanner.cached`, which itself rescans at most every 10 ticks.

**Files:**
- Create: `src/main/java/com/avatarbending/core/water/WaterChiSampler.java`
- Modify: `src/main/java/com/avatarbending/gametest/water/WaterSourceGameTests.java` (add two GameTests)

**Interfaces:**
- Consumes: `WaterChiConditions.Inputs/multiplier/costMultiplier/constructScale/negated`; `LunarCalendar.isNight/dayIndex`; `LunarEclipseSchedule.isEclipse(long, int)`; `WaterSourceScanner.cached/precipitationAt`; `WaterProfiles.get`; `WaterProfile.hasOasisBlessing/isStripped`; `WaterConfig.eclipsePeriod()`; `ChiPool.tick(float, float)`.
- Produces:
  - `WaterChiSampler.BASE_REGEN_PER_TICK = 0.2f`, `NO_SKY_DAY_TIME = 6000L`.
  - `static WaterChiConditions.Inputs inputsFor(ServerPlayer)`; `static float multiplierFor(ServerPlayer)`; `static float costMultiplierFor(ServerPlayer)`; `static float constructScaleFor(ServerPlayer)`; `static boolean negatedNow(ServerPlayer)` (eclipse or stripped — Plan D's cast gate and construct collapse use it); `static void tick(ServerPlayer, ChiPool, int ticksElapsed)`.
  - `static long lunarDayTime(ServerLevel)` — `NO_SKY_DAY_TIME` (noon: no night, no moon) in fixed-time dimensions (Nether, End), else `getDayTime()`. Ruling A-5.
  - `static boolean inOrAdjacentWater(ServerPlayer)` — `isInWater()`, or water fluid at the feet, below the feet, or at any of the four horizontal neighbours of the feet.
  - `static void setNorthernWarriorSetCheck(Predicate<ServerPlayer>)` — seam for Plan B's Northern Water Warrior armour set (default: always false; null resets it). The input is `isNight(dayTime) && check.test(player)`.

- [ ] **Step 1: Add the failing GameTests**

In `src/main/java/com/avatarbending/gametest/water/WaterSourceGameTests.java` add these imports:

```java
import com.avatarbending.core.ChiPool;
import com.avatarbending.core.water.WaterChiConditions;
import com.avatarbending.core.water.WaterChiSampler;
```

and these two methods inside the class, after `dryGroundLeavesOnlyCondensation`:

```java
    @GameTest(template = "empty")
    public static void samplerSeesWaterContactAndSources(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        helper.setBlock(3, 1, 3, Blocks.WATER);
        ServerPlayer wet = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 3, 1, 3);
        ServerPlayer dry = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 12, 1, 6);

        WaterChiConditions.Inputs wetIn = WaterChiSampler.inputsFor(wet);
        WaterChiConditions.Inputs dryIn = WaterChiSampler.inputsFor(dry);

        helper.assertTrue(wetIn.inOrAdjacentWater(), "standing in water must set inOrAdjacentWater");
        helper.assertTrue(wetIn.anySourceInRange(), "standing in water must set anySourceInRange");
        helper.assertFalse(dryIn.inOrAdjacentWater(), "dry ground must not set inOrAdjacentWater");
        helper.assertFalse(dryIn.anySourceInRange(),
                "dry ground with only condensation must not count as a source in range");
        float wetM = WaterChiSampler.multiplierFor(wet);
        float dryM = WaterChiSampler.multiplierFor(dry);
        helper.assertTrue(wetM > dryM,
                "a water bender standing in water must regenerate faster than one on dry stone "
                        + "(wet=" + wetM + ", dry=" + dryM + ")");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void samplerTickRegeneratesChi(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        helper.setBlock(3, 1, 3, Blocks.WATER);
        ServerPlayer wet = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 3, 1, 3);
        ChiPool chi = new ChiPool(100f);
        chi.setAbsolute(10f);

        WaterChiSampler.tick(wet, chi, 10);

        helper.assertTrue(chi.get() > 10f,
                "ten ticks of water chi sampling must regenerate chi, got " + chi.get());
        helper.succeed();
    }
```

- [ ] **Step 2: Build to confirm it fails to compile**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew compileJava --console=plain`
Expected: FAIL — `cannot find symbol: class WaterChiSampler`.

- [ ] **Step 3: Implement `WaterChiSampler`**

`src/main/java/com/avatarbending/core/water/WaterChiSampler.java`:

```java
package com.avatarbending.core.water;

import com.avatarbending.config.WaterConfig;
import com.avatarbending.core.ChiPool;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraftforge.common.Tags;

import java.util.function.Predicate;

/**
 * Gathers the world state WaterChiConditions needs and feeds the result into a player's
 * ChiPool.tick() — the water twin of FireChiSampler, and the only place water's chi conditions
 * touch Minecraft types. NOT wired into BenderCapability by Plan A: Plan D adds the WATER branch
 * to the element-aware tick line Plan 1D writes (every 10 ticks, ticksElapsed = 10).
 */
public final class WaterChiSampler {
    public static final float BASE_REGEN_PER_TICK = 0.2f;
    /** Fixed-time dimensions (Nether, End) have no moon or night: treat them as noon. */
    public static final long NO_SKY_DAY_TIME = 6000L;

    private static volatile Predicate<ServerPlayer> northernWarriorSet = player -> false;

    private WaterChiSampler() {}

    /** Plan B installs the Northern Water Warrior full-set check here (water spec 4). */
    public static void setNorthernWarriorSetCheck(Predicate<ServerPlayer> check) {
        northernWarriorSet = check == null ? player -> false : check;
    }

    public static void tick(ServerPlayer player, ChiPool chi, int ticksElapsed) {
        chi.tick(BASE_REGEN_PER_TICK * ticksElapsed, multiplierFor(player));
    }

    public static float multiplierFor(ServerPlayer player) {
        return WaterChiConditions.multiplier(inputsFor(player), WaterConfig.eclipsePeriod());
    }

    public static float costMultiplierFor(ServerPlayer player) {
        return WaterChiConditions.costMultiplier(inputsFor(player));
    }

    public static float constructScaleFor(ServerPlayer player) {
        return WaterChiConditions.constructScale(inputsFor(player), WaterConfig.eclipsePeriod());
    }

    /** True during a lunar eclipse or while the bender is stripped (koi harm). No block scan. */
    public static boolean negatedNow(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        return WaterProfiles.get(player).isStripped(LunarCalendar.dayIndex(level.getDayTime()))
                || LunarEclipseSchedule.isEclipse(lunarDayTime(level), WaterConfig.eclipsePeriod());
    }

    public static WaterChiConditions.Inputs inputsFor(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos pos = player.blockPosition();
        long dayTime = lunarDayTime(level);
        Holder<Biome> biome = level.getBiome(pos);
        Biome.Precipitation weather = WaterSourceScanner.precipitationAt(level, pos.above());
        WaterSourceRules.SourceReport sources = WaterSourceScanner.cached(player);
        WaterProfile profile = WaterProfiles.get(player);

        return new WaterChiConditions.Inputs(
                dayTime,
                weather == Biome.Precipitation.RAIN,
                weather == Biome.Precipitation.SNOW,
                biome.is(Tags.Biomes.IS_COLD),
                biome.is(Tags.Biomes.IS_HOT) || biome.is(Tags.Biomes.IS_DRY),
                level.dimension() == Level.NETHER,
                inOrAdjacentWater(player),
                sources.hasBulk(),
                profile.hasOasisBlessing(level.getGameTime()),
                LunarCalendar.isNight(dayTime) && northernWarriorSet.test(player),
                profile.isStripped(LunarCalendar.dayIndex(level.getDayTime())));
    }

    public static long lunarDayTime(ServerLevel level) {
        return level.dimensionType().hasFixedTime() ? NO_SKY_DAY_TIME : level.getDayTime();
    }

    /** "Standing in or adjacent to water": in it, or water at/below the feet or beside them. */
    public static boolean inOrAdjacentWater(ServerPlayer player) {
        if (player.isInWater()) return true;
        ServerLevel level = player.serverLevel();
        BlockPos feet = player.blockPosition();
        for (BlockPos p : new BlockPos[] {feet, feet.below(), feet.north(), feet.south(),
                feet.east(), feet.west()}) {
            if (level.getFluidState(p).is(FluidTags.WATER)) return true;
        }
        return false;
    }
}
```

- [ ] **Step 4: Build and run the GameTests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew build --console=plain`
Expected: `BUILD SUCCESSFUL` (the unit suite is unchanged and green; `WaterPurityTest` still passes because `WaterChiSampler` is not on its pure list).

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew runGameTestServer --console=plain`
Expected: `All 23 required tests passed :)` (15 baseline + 8 water).

- [ ] **Step 5: Prove the sampler test can fail**

In `inputsFor` temporarily replace `sources.hasBulk(),` with `true,`. Re-run `runGameTestServer`.
Expected: RED — `samplerseeswatercontactandsources` fails ("dry ground with only condensation must
not count as a source in range"). Restore; green.

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/avatarbending/core/water/WaterChiSampler.java src/main/java/com/avatarbending/gametest/water/WaterSourceGameTests.java
git commit -m "feat(water): add WaterChiSampler (wired into BenderCapability by Plan D)

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 11: `LunarEvents` — the full-moon rise and the eclipse, announced

Water spec 7: "**Full moon** — an ambient cue when the moon rises full, so the player learns the buff
without reading the HUD." Spec 2.1 "Lunar eclipse": waterbending is lost for the duration (D8). The
cue `avatarbending:water.full_moon` is Plan B's Tier-3 sound (ruling P-9); `LunarEvents` looks it up by
id so it compiles now and falls back to vanilla `block.amethyst_block.chime` until Plan B registers it.

**Files:**
- Create: `src/main/java/com/avatarbending/core/water/LunarEvents.java`
- Modify: `src/main/resources/assets/avatarbending/lang/en_us.json` (append three keys)
- Test: `src/main/java/com/avatarbending/gametest/water/LunarEventsGameTests.java`

**Interfaces:**
- Consumes: `LunarWatch.Phase.at/between/Event`; `WaterChiSampler.lunarDayTime`; `WaterConfig.eclipsePeriod()`; `BenderData.of`; `Element.WATER`.
- Produces:
  - `LunarEvents.FULL_MOON_SOUND_ID` (`ResourceLocation` `avatarbending:water.full_moon`).
  - `static SoundEvent fullMoonSound()` — the registered event, else `SoundEvents.AMETHYST_BLOCK_CHIME`.
  - `static int announce(List<ServerPlayer> players, LunarWatch.Event event)` — notifies only water benders; returns how many were notified.
  - `static boolean isWaterBender(ServerPlayer)`.
  - Forge-bus handlers: `onLevelTick(TickEvent.LevelTickEvent)` (server END phase, once every 20 game ticks, skips fixed-time dimensions, one `LunarWatch.Phase` remembered per dimension key; the first observation after start fires nothing) and `onServerStopped(ServerStoppedEvent)` (clears the memory).
  - Lang keys `message.avatarbending.water.full_moon`, `message.avatarbending.water.eclipse_start`, `message.avatarbending.water.eclipse_end`.
- Constructs collapsing at eclipse start is **Plan D** (constructs poll `WaterChiSampler.negatedNow`).

- [ ] **Step 1: Write the failing GameTests**

`src/main/java/com/avatarbending/gametest/water/LunarEventsGameTests.java`:

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.LunarEvents;
import com.avatarbending.core.water.LunarWatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

/** Plan A Task 11: lunar announcements reach water benders only; the full-moon cue resolves. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class LunarEventsGameTests {

    private LunarEventsGameTests() {}

    @GameTest(template = "empty")
    public static void lunarAnnouncementsReachOnlyWaterBenders(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        ServerPlayer waterBender = WaterTestPlayers.networked(helper);
        WaterTestPlayers.makeBender(waterBender, Element.WATER, MasteryTier.NOVICE);
        ServerPlayer fireBender = WaterTestPlayers.networked(helper);
        WaterTestPlayers.makeBender(fireBender, Element.FIRE, MasteryTier.NOVICE);
        ServerPlayer nonBender = WaterTestPlayers.networked(helper);
        List<ServerPlayer> everyone = List.of(waterBender, fireBender, nonBender);

        for (LunarWatch.Event event : LunarWatch.Event.values()) {
            int notified = LunarEvents.announce(everyone, event);
            helper.assertTrue(notified == 1,
                    event + " must reach exactly the one water bender, reached " + notified);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fullMoonSoundResolvesToARegisteredEvent(GameTestHelper helper) {
        SoundEvent sound = LunarEvents.fullMoonSound();
        helper.assertTrue(sound != null, "fullMoonSound() must never be null");
        helper.assertTrue(ForgeRegistries.SOUND_EVENTS.getKey(sound) != null,
                "fullMoonSound() must be a registered sound event (Plan B's water.full_moon, "
                        + "or the vanilla amethyst chime before Plan B lands)");
        helper.succeed();
    }
}
```

- [ ] **Step 2: Build to confirm it fails to compile**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew compileJava --console=plain`
Expected: FAIL — `cannot find symbol: class LunarEvents`.

- [ ] **Step 3: Implement `LunarEvents`**

`src/main/java/com/avatarbending/core/water/LunarEvents.java`:

```java
package com.avatarbending.core.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.config.WaterConfig;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Announces the lunar events of water spec 2.1 / 7 to water benders: the full moon rising (Tui,
 * the moon spirit, at her zenith — the ambient full-moon cue) and a lunar eclipse starting and
 * ending (D8). Once per transition per level: the tick handler samples every 20 game ticks and
 * LunarWatch reports only changes. Fixed-time dimensions (Nether, End) have no moon and are skipped.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class LunarEvents {
    public static final ResourceLocation FULL_MOON_SOUND_ID =
            new ResourceLocation(AvatarBending.MODID, "water.full_moon");

    private static final Map<ResourceKey<Level>, LunarWatch.Phase> LAST = new ConcurrentHashMap<>();

    private LunarEvents() {}

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side != LogicalSide.SERVER) return;
        if (!(event.level instanceof ServerLevel level)) return;
        if (level.dimensionType().hasFixedTime()) return;
        if (level.getGameTime() % 20L != 0L) return;

        LunarWatch.Phase now = LunarWatch.Phase.at(
                WaterChiSampler.lunarDayTime(level), WaterConfig.eclipsePeriod());
        LunarWatch.Phase before = LAST.put(level.dimension(), now);
        for (LunarWatch.Event e : LunarWatch.between(before, now)) {
            announce(level.players(), e);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        LAST.clear();
    }

    /** @return how many players were notified (water benders only). */
    public static int announce(List<ServerPlayer> players, LunarWatch.Event event) {
        int notified = 0;
        for (ServerPlayer player : players) {
            if (!isWaterBender(player)) continue;
            switch (event) {
                case FULL_MOON_RISE -> {
                    player.playNotifySound(fullMoonSound(), SoundSource.AMBIENT, 1.0f, 1.0f);
                    player.displayClientMessage(
                            Component.translatable("message.avatarbending.water.full_moon"), true);
                }
                case ECLIPSE_START -> player.sendSystemMessage(
                        Component.translatable("message.avatarbending.water.eclipse_start"));
                case ECLIPSE_END -> player.sendSystemMessage(
                        Component.translatable("message.avatarbending.water.eclipse_end"));
            }
            notified++;
        }
        return notified;
    }

    /** Plan B's avatarbending:water.full_moon once registered, else a vanilla chime. */
    public static SoundEvent fullMoonSound() {
        if (ForgeRegistries.SOUND_EVENTS.containsKey(FULL_MOON_SOUND_ID)) {
            SoundEvent registered = ForgeRegistries.SOUND_EVENTS.getValue(FULL_MOON_SOUND_ID);
            if (registered != null) return registered;
        }
        return SoundEvents.AMETHYST_BLOCK_CHIME;
    }

    public static boolean isWaterBender(ServerPlayer player) {
        return BenderData.of(player).map(d -> d.state().getElement() == Element.WATER).orElse(false);
    }
}
```

- [ ] **Step 4: Add the lang keys**

In `src/main/resources/assets/avatarbending/lang/en_us.json`, add a comma to the end of the current
last entry line and insert just before the closing `}`:

```json
  "message.avatarbending.water.full_moon": "The full moon rises. Your waterbending swells with it.",
  "message.avatarbending.water.eclipse_start": "The moon is gone. Your waterbending leaves you.",
  "message.avatarbending.water.eclipse_end": "The moon returns, and your waterbending with it."
```

- [ ] **Step 5: Build and run the GameTests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew build --console=plain`
Expected: `BUILD SUCCESSFUL`.

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew runGameTestServer --console=plain`
Expected: `All 25 required tests passed :)` (15 baseline + 10 water).

- [ ] **Step 6: Prove the announcement test can fail**

In `announce` temporarily delete the line `if (!isWaterBender(player)) continue;`. Re-run
`runGameTestServer`. Expected: RED — `lunarannouncementsreachonlywaterbenders` ("must reach exactly
the one water bender, reached 3"). Restore; green.

- [ ] **Step 7: Commit**

```bash
git add src/main/java/com/avatarbending/core/water/LunarEvents.java src/main/resources/assets/avatarbending/lang/en_us.json src/main/java/com/avatarbending/gametest/water/LunarEventsGameTests.java
git commit -m "feat(water): announce full-moon rise and lunar eclipse to water benders

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 12: `WaterPassiveHandler` — healer's touch, D9 promotion, conductivity; final verification

Water spec 2.1 "Healer's touch" ("slow out-of-combat regeneration while standing in water, and a small
bonus to potion/food effects applied to nearby allies"), "Conductivity" ("holding a liquid construct
when struck by lightning amplifies the damage. Freezing it first removes the penalty"), and D9
(Adept on all five Novice abilities, checked once per second so `/bending learn` and trial-taught
abilities are covered). Also the lifecycle cleanup for the static maps of Tasks 5 and 9.

**Files:**
- Create: `src/main/java/com/avatarbending/core/water/WaterPassiveHandler.java`
- Modify: `src/main/resources/assets/avatarbending/lang/en_us.json` (append one key)
- Test: `src/main/java/com/avatarbending/gametest/water/WaterPassiveGameTests.java`

**Interfaces:**
- Consumes: `WaterPassives.healersTouchRegenPerSecond/consumeHealBonus/conductivityMultiplier/HEALERS_TOUCH_ALLY_RADIUS`; `WaterProgression.earnsAdept`; `HeldWaterTracker.holdsLiquid/clear/clearAll`; `WaterSourceScanner.forget/forgetAll`; `WaterChiSampler.negatedNow`; `LunarEvents.isWaterBender`; `BenderData.of`, `BenderState.getElement/getTier/setTier/getLearned`, `BenderCapability.sync` (Plan 1A).
- Produces:
  - `static float applyHealersTouch(ServerPlayer)` — heals and returns the amount (0 when not a water bender, eclipsed/stripped, dry, in combat, dead, or at full health).
  - `static boolean standingInWater(ServerPlayer)` — `isInWater()` or water fluid at the feet block.
  - `static boolean inCombat(LivingEntity)` — `getLastHurtByMob() != null || getLastHurtMob() != null` (vanilla clears both 100 ticks after the last exchange).
  - `static boolean checkAdeptPromotion(ServerPlayer)` — WATER + NOVICE + `earnsAdept` → sets ADEPT, syncs, sends `message.avatarbending.water.adept`; returns whether it promoted. Never demotes, never touches ADEPT/MASTER.
  - `static float applyConsumeBonus(LivingEntity consumer, ItemStack consumed)` — a **player** who finishes eating food (`isEdible()`) or drinking a `PotionItem` heals `+1` if they are, or are within 6 blocks of, a water bender; returns the amount.
  - `static boolean isLightning(DamageSource)` — `is(DamageTypes.LIGHTNING_BOLT)` or direct entity is a `LightningBolt` (1D's Lightning ability spawns a real bolt and deals `damageSources().lightningBolt()`).
  - Forge-bus handlers: `onPlayerTick` (server END, every 20 ticks: healer's touch then D9), `onHurt(LivingHurtEvent)` (lightning × conductivity), `onFinishUsing(LivingEntityUseItemEvent.Finish)`, `onLogout(PlayerEvent.PlayerLoggedOutEvent)` and `onDeath(LivingDeathEvent)` (clear held water + scanner cache), `onServerStopped(ServerStoppedEvent)` (clear all).
  - Lang key `message.avatarbending.water.adept`.

- [ ] **Step 1: Write the failing GameTests**

`src/main/java/com/avatarbending/gametest/water/WaterPassiveGameTests.java`:

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.HeldWaterTracker;
import com.avatarbending.core.water.WaterPassiveHandler;
import com.avatarbending.core.water.WaterPhase;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Plan A Task 12: WaterPassiveHandler's real entry points against real players. Conductivity is
 * driven through ForgeHooks.onLivingHurt — the exact call vanilla's LivingEntity.actuallyHurt makes
 * — rather than player.hurt(), because a freshly constructed ServerPlayer has 60 ticks of spawn
 * invulnerability that would swallow the hit before LivingHurtEvent fires.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterPassiveGameTests {

    private static final String[] NOVICES = {
            "stream_the_water", "water_bullet", "water_whip", "water_shield", "ice_claws"};

    private WaterPassiveGameTests() {}

    private static Set<String> learned(int count) {
        Set<String> ids = new LinkedHashSet<>();
        for (int i = 0; i < count; i++) ids.add("avatarbending:" + NOVICES[i]);
        return ids;
    }

    @GameTest(template = "empty")
    public static void healersTouchHealsAWaterBenderStandingInWater(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        helper.setBlock(3, 1, 3, Blocks.WATER);
        ServerPlayer wet = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 3, 1, 3);
        ServerPlayer dry = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 12, 1, 6);
        ServerPlayer wetNonBender = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 3, 1, 3);
        WaterTestPlayers.makeBender(wet, Element.WATER, MasteryTier.NOVICE);
        WaterTestPlayers.makeBender(dry, Element.WATER, MasteryTier.NOVICE);
        wet.setHealth(10f);
        dry.setHealth(10f);
        wetNonBender.setHealth(10f);

        float healed = WaterPassiveHandler.applyHealersTouch(wet);
        float healedDry = WaterPassiveHandler.applyHealersTouch(dry);
        float healedNonBender = WaterPassiveHandler.applyHealersTouch(wetNonBender);

        helper.assertTrue(healed > 0f && wet.getHealth() > 10f,
                "a damaged water bender standing in water must regenerate, healed=" + healed);
        helper.assertTrue(healedDry == 0f && dry.getHealth() == 10f,
                "a water bender on dry stone must not regenerate from healer's touch");
        helper.assertTrue(healedNonBender == 0f && wetNonBender.getHealth() == 10f,
                "a non-bender standing in water must not get healer's touch");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void healersTouchBoostsFoodForAWaterBender(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 3, 1, 3);
        ServerPlayer nonBender = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 12, 1, 6);
        WaterTestPlayers.makeBender(bender, Element.WATER, MasteryTier.NOVICE);
        bender.setHealth(10f);
        nonBender.setHealth(10f);

        float bread = WaterPassiveHandler.applyConsumeBonus(bender, new ItemStack(Items.BREAD));
        float stone = WaterPassiveHandler.applyConsumeBonus(bender, new ItemStack(Items.STONE));
        float alone = WaterPassiveHandler.applyConsumeBonus(nonBender, new ItemStack(Items.BREAD));

        helper.assertTrue(bread == 1f && bender.getHealth() == 11f,
                "a water bender eating bread must get the +1 healer's-touch bonus, got " + bread);
        helper.assertTrue(stone == 0f, "a non-food item must give no bonus");
        helper.assertTrue(alone == 0f && nonBender.getHealth() == 10f,
                "a non-bender with no water bender nearby must get no bonus");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void adeptPromotionWithAllFiveNovices(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        ServerPlayer player = WaterTestPlayers.networked(helper);
        BenderState state = WaterTestPlayers.makeBender(player, Element.WATER, MasteryTier.NOVICE);
        state.restoreLearned(learned(5));

        boolean promoted = WaterPassiveHandler.checkAdeptPromotion(player);

        helper.assertTrue(promoted, "all five Novice water abilities must promote (D9)");
        helper.assertTrue(state.getTier() == MasteryTier.ADEPT,
                "the tier must now be ADEPT, got " + state.getTier());
        helper.assertFalse(WaterPassiveHandler.checkAdeptPromotion(player),
                "promotion happens once; an ADEPT is not promoted again");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void adeptPromotionRefusals(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);

        ServerPlayer fourOfFive = WaterTestPlayers.networked(helper);
        BenderState four = WaterTestPlayers.makeBender(fourOfFive, Element.WATER, MasteryTier.NOVICE);
        four.restoreLearned(learned(4));

        ServerPlayer fireBender = WaterTestPlayers.networked(helper);
        BenderState fire = WaterTestPlayers.makeBender(fireBender, Element.FIRE, MasteryTier.NOVICE);
        fire.restoreLearned(learned(5));

        ServerPlayer master = WaterTestPlayers.networked(helper);
        BenderState masterState = WaterTestPlayers.makeBender(master, Element.WATER, MasteryTier.MASTER);
        masterState.restoreLearned(learned(5));

        helper.assertFalse(WaterPassiveHandler.checkAdeptPromotion(fourOfFive), "4 of 5 must not promote");
        helper.assertTrue(four.getTier() == MasteryTier.NOVICE, "4 of 5 stays NOVICE");
        helper.assertFalse(WaterPassiveHandler.checkAdeptPromotion(fireBender), "fire benders are not promoted");
        helper.assertTrue(fire.getTier() == MasteryTier.NOVICE, "the fire bender stays NOVICE");
        helper.assertFalse(WaterPassiveHandler.checkAdeptPromotion(master), "a MASTER is never touched");
        helper.assertTrue(masterState.getTier() == MasteryTier.MASTER, "a MASTER is never demoted");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void lightningIsAmplifiedOnlyWhileHoldingLiquid(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 3, 1, 3);
        WaterTestPlayers.makeBender(bender, Element.WATER, MasteryTier.NOVICE);
        var sources = helper.getLevel().damageSources();
        try {
            HeldWaterTracker.set(bender.getUUID(), WaterPhase.LIQUID);
            float liquid = ForgeHooks.onLivingHurt(bender, sources.lightningBolt(), 4f);
            float generic = ForgeHooks.onLivingHurt(bender, sources.generic(), 4f);
            HeldWaterTracker.set(bender.getUUID(), WaterPhase.ICE);
            float ice = ForgeHooks.onLivingHurt(bender, sources.lightningBolt(), 4f);
            HeldWaterTracker.clear(bender.getUUID());
            float empty = ForgeHooks.onLivingHurt(bender, sources.lightningBolt(), 4f);

            helper.assertTrue(Math.abs(liquid - 7f) < 1e-4f,
                    "lightning while holding LIQUID must deal 4 x 1.75 = 7, got " + liquid);
            helper.assertTrue(Math.abs(generic - 4f) < 1e-4f,
                    "non-lightning damage must not be amplified, got " + generic);
            helper.assertTrue(Math.abs(ice - 4f) < 1e-4f,
                    "freezing the construct first removes the penalty, got " + ice);
            helper.assertTrue(Math.abs(empty - 4f) < 1e-4f,
                    "holding nothing means no amplification, got " + empty);
            helper.succeed();
        } finally {
            HeldWaterTracker.clear(bender.getUUID());
        }
    }
}
```

- [ ] **Step 2: Build to confirm it fails to compile**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew compileJava --console=plain`
Expected: FAIL — `cannot find symbol: class WaterPassiveHandler`.

- [ ] **Step 3: Implement `WaterPassiveHandler`**

`src/main/java/com/avatarbending/core/water/WaterPassiveHandler.java`:

```java
package com.avatarbending.core.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Optional;

/**
 * Water spec 2.1 passives that need the world: "Healer's touch" (Northern healers; Katara becomes
 * the best healer in the world), "Conductivity" (impure water conducts — how Mako beat Ming-Hua),
 * plus deviation D9's Adept promotion, checked once per second so every way of learning is covered.
 * Arm dependence, emotional state and push/pull are applied by Plan D's cast path.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class WaterPassiveHandler {
    private WaterPassiveHandler() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % 20 != 0) return;
        if (!LunarEvents.isWaterBender(player)) return;
        applyHealersTouch(player);
        checkAdeptPromotion(player);
    }

    /** One second of healer's touch. @return HP healed. */
    public static float applyHealersTouch(ServerPlayer player) {
        if (!LunarEvents.isWaterBender(player)) return 0f;
        if (player.isDeadOrDying() || player.getHealth() >= player.getMaxHealth()) return 0f;
        if (WaterChiSampler.negatedNow(player)) return 0f;
        float amount = WaterPassives.healersTouchRegenPerSecond(standingInWater(player), inCombat(player));
        if (amount > 0f) player.heal(amount);
        return amount;
    }

    public static boolean standingInWater(ServerPlayer player) {
        return player.isInWater()
                || player.serverLevel().getFluidState(player.blockPosition()).is(FluidTags.WATER);
    }

    public static boolean inCombat(LivingEntity entity) {
        return entity.getLastHurtByMob() != null || entity.getLastHurtMob() != null;
    }

    /** D9: a NOVICE water bender who knows all five Novice roots becomes ADEPT. */
    public static boolean checkAdeptPromotion(ServerPlayer player) {
        Optional<BenderData> data = BenderData.of(player).resolve();
        if (data.isEmpty()) return false;
        BenderState state = data.get().state();
        if (state.getElement() != Element.WATER || state.getTier() != MasteryTier.NOVICE) return false;
        if (!WaterProgression.earnsAdept(state.getLearned())) return false;
        state.setTier(MasteryTier.ADEPT);
        BenderCapability.sync(player);
        player.displayClientMessage(Component.translatable("message.avatarbending.water.adept"), false);
        return true;
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (!isLightning(event.getSource())) return;
        float m = WaterPassives.conductivityMultiplier(
                HeldWaterTracker.holdsLiquid(event.getEntity().getUUID()));
        if (m != 1f) event.setAmount(event.getAmount() * m);
    }

    public static boolean isLightning(DamageSource source) {
        return source.is(DamageTypes.LIGHTNING_BOLT) || source.getDirectEntity() instanceof LightningBolt;
    }

    @SubscribeEvent
    public static void onFinishUsing(LivingEntityUseItemEvent.Finish event) {
        applyConsumeBonus(event.getEntity(), event.getItem());
    }

    /** Healer's touch: +1 HP when a player finishes food or a potion near (or as) a water bender. */
    public static float applyConsumeBonus(LivingEntity consumer, ItemStack consumed) {
        if (!(consumer instanceof Player)) return 0f;
        if (!(consumer.level() instanceof ServerLevel level)) return 0f;
        if (!(consumed.isEdible() || consumed.getItem() instanceof PotionItem)) return 0f;
        if (consumer.isDeadOrDying() || consumer.getHealth() >= consumer.getMaxHealth()) return 0f;
        boolean benderNearby = consumer instanceof ServerPlayer self && LunarEvents.isWaterBender(self);
        if (!benderNearby) {
            double r2 = WaterPassives.HEALERS_TOUCH_ALLY_RADIUS * WaterPassives.HEALERS_TOUCH_ALLY_RADIUS;
            for (ServerPlayer other : level.players()) {
                if (other != consumer && other.distanceToSqr(consumer) <= r2
                        && LunarEvents.isWaterBender(other)) {
                    benderNearby = true;
                    break;
                }
            }
        }
        float bonus = WaterPassives.consumeHealBonus(benderNearby);
        if (bonus > 0f) consumer.heal(bonus);
        return bonus;
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        HeldWaterTracker.clear(event.getEntity().getUUID());
        WaterSourceScanner.forget(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide()) {
            HeldWaterTracker.clear(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        HeldWaterTracker.clearAll();
        WaterSourceScanner.forgetAll();
    }
}
```

- [ ] **Step 4: Add the lang key**

In `src/main/resources/assets/avatarbending/lang/en_us.json`, add a comma to the end of the current
last entry line and insert just before the closing `}`:

```json
  "message.avatarbending.water.adept": "You have mastered the five novice forms. You are now an Adept waterbender."
```

- [ ] **Step 5: Build and run the GameTests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew build --console=plain`
Expected: `BUILD SUCCESSFUL`.

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew runGameTestServer --console=plain`
Expected: `All 30 required tests passed :)` (15 baseline + 15 water).

- [ ] **Step 6: Prove each passive test can fail**

Run `runGameTestServer` after each break, confirm RED, restore:
(a) healer's touch — in `applyHealersTouch` replace `standingInWater(player)` with `true`. RED:
`healerstouchhealsawaterbenderstandinginwater` ("on dry stone must not regenerate").
(b) consume bonus — replace `consumed.isEdible() || consumed.getItem() instanceof PotionItem` with `true`.
RED: `healerstouchboostsfoodforawaterbender` ("a non-food item must give no bonus").
(c) D9 — replace `state.getTier() != MasteryTier.NOVICE` with `state.getTier() == MasteryTier.ADEPT`.
RED: `adeptpromotionrefusals` ("a MASTER is never touched").
(d) conductivity — in `onHurt` delete `if (!isLightning(event.getSource())) return;`. RED:
`lightningisamplifiedonlywhileholdingliquid` ("non-lightning damage must not be amplified").
Restore all four; green.

- [ ] **Step 7: Final verification of the whole plan**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew build --console=plain`
Expected: `BUILD SUCCESSFUL`; unit tests = 91 baseline + 91 water, zero failures; `ClientBoundaryTest`
and `WaterPurityTest` pass (not skipped).

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew runGameTestServer --console=plain`
Expected: `All 30 required tests passed :)`.

Then:
`grep -n "Water registries registered\|Water config loaded" run/logs/latest.log` → both lines present.
`grep -n "ERROR" run/logs/latest.log | grep -i "avatarbending\|water"` → no output.
`git diff --stat 5727180 -- src/main/java/com/avatarbending/AvatarBending.java` → exactly 2 insertions.
`git diff 5727180 --stat -- src/main/java/com/avatarbending/core/BenderCapability.java` → no output
(Plan A never touches it).

- [ ] **Step 8: Commit**

```bash
git add src/main/java/com/avatarbending/core/water/WaterPassiveHandler.java src/main/resources/assets/avatarbending/lang/en_us.json src/main/java/com/avatarbending/gametest/water/WaterPassiveGameTests.java
git commit -m "feat(water): add healer's touch, D9 Adept promotion and lightning conductivity

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

## Rulings made by this plan

- Ruling A-1: `WaterConfig` registers as `avatarbending-water-server.toml`, with dotted paths `bloodbending.enabled`, `lunar.eclipse_period_full_moons`, `world.max_water_edits_per_cast` — Forge 47.4.23 throws "Config conflict detected!" on duplicate file names and any other plan's SERVER config would default to `avatarbending-server.toml`; P-7 names the key `bloodbending.enabled` — cost if wrong: a renamed config file for server owners.
- Ruling A-2: `bloodbending` and `phase_change` families can draw with no source at all (`SOURCE_FREE_FAMILIES`) — bloodbending bends the target's own blood, Phase Change re-phases water the bender already holds; without this both are unusable away from water — cost if wrong: one set constant.
- Ruling A-3: no `PlayerEvent.Clone` handler for `WaterProfile` — verified that Forge's `ServerPlayer.restoreFrom` copies `PlayerPersisted` before firing Clone, on death too; a handler would double-copy — cost if wrong: profile lost on death (the Task 8 GameTest would catch it).
- Ruling A-4: a water skin counts as a source when present in the inventory, regardless of charges — Plan B's `WaterSkinItem.charges` does not exist yet and the contract says detect by id string — cost if wrong: an empty skin still counts until Plan D checks charges when drawing.
- Ruling A-5: fixed-time dimensions (Nether, End) are treated as noon for lunar purposes (`NO_SKY_DAY_TIME = 6000`) — no sky, no moon; the Nether's fixed 18000 would otherwise read as permanent midnight — cost if wrong: lunar bonuses in the End.
- Ruling A-6: eclipses fall on full-moon index `% period == period − 1` (first on day 56), not index 0 — "every 8th full moon", and a brand-new world is never eclipsed on its first night — cost if wrong: timing only.
- Ruling A-7: healer's touch's "bonus to potion/food effects applied to nearby allies" is a flat +1 HP when a player finishes food or a potion within 6 blocks of (or as) a water bender — vanilla effect instances cannot be safely rescaled after application — cost if wrong: a weak passive.
- Ruling A-8: `LunarEvents` samples once per 20 ticks and seeds silently on the first observation — a restart never replays an announcement — cost if wrong: an announcement up to 1 s late.

## What this plan deliberately does not include

| Item | Owner |
|---|---|
| Wiring `WaterChiSampler.tick` into `BenderCapability.tickPlayer` (after 1D rewrites that line) | Plan D |
| Eclipse/strip gate, arm-binding gate (`allowedWhileArmsBound`), emotional scale/accuracy, push-pull window, `costMultiplierFor`/`constructScaleFor` use, bloodbending config gate in the cast path | Plan D |
| Constructs collapsing when an eclipse starts; `HeldWaterTracker.set/clear` calls | Plan D |
| Executing `WaterEditRules` actions and `MeltTimer` melt timers against the world (`WaterWorldEdit`) | Plan D |
| Every sound event, including `water.full_moon`, and `sounds.json` | Plan B |
| Water skin item (and its charges), Northern Water Warrior armour + `setNorthernWarriorSetCheck` install, oasis vial, marks, betrothal items, creative-tab icon swap | Plan B |
| Spirit Oasis offering (sets `oasisBlessingUntil`), koi harm (sets `eclipseStrippedUntilDay` via `nextFullMoonDay`), Hama's scroll (sets `bloodbender`), trials, structures, scrolls | Plan C |
| Pushing the push-pull window (`pushPullWindowUntil`) when #4/#12 block | Plan D |
| Any new packet or client code | none needed |

## Self-Review

**1. Spec coverage.**

| Spec row / contract item | Task |
|---|---|
| Spec 2.4 deviations D8-D12 appended | 1 |
| `WaterRegistries` + empty `WaterBlocks`/`WaterBlockEntities`/`WaterItems`/`WaterEntities`/`WaterSounds` + `WaterCreativeTab` | 1 |
| `WaterConfig` (`BLOODBENDING_ENABLED`, `ECLIPSE_PERIOD_FULL_MOONS`, `MAX_WATER_EDITS_PER_CAST`, `register()`) | 1 |
| `WaterPhase`, `LunarCalendar`, `LunarEclipseSchedule` (D8) | 2 |
| Spec 1 chi conditions: stronger night / full moon / rain & snow / cold / in-or-adjacent water; weaker hot-dry / nether / no source; negated eclipse | 4 (math), 10 (world) |
| 2.1 Lunar attunement (regen, cost, construct size) | 2, 4 |
| 2.1 Lunar eclipse (disabled, constructs collapse → scale 0; announcements) | 2, 4, 11 |
| 2.1 Rain and snow (draw from weather, regen bonus, smaller cold bonus) | 3, 4, 9 |
| 2.1 Water source proximity (radius check; Ice Claws / Ice Breath via condensation) | 3, 9 |
| 2.1 Healer's touch (regen in water out of combat; food/potion ally bonus) | 5, 12 |
| 2.1 Push and pull (math) | 5 |
| 2.1 Arm dependence (math) | 5 |
| 2.1 Conductivity (1.75 liquid, freezing removes it) | 5, 12 |
| 2.1 Emotional state (math) | 5 |
| D1 freeze rules, D2 melt timer | 6 |
| Master spec 5.4 water row (`WaterEditRules`) | 6 |
| `WaterProfile` + codec round-trip; `WaterProfiles` persisted, survives death | 7, 8 |
| `WaterProgression` (D9) + once-per-second promotion | 5, 12 |
| `HeldWaterTracker` | 5 |
| `WaterSourceScanner` (bounded, ≤ every 10 ticks) | 9 |
| `WaterChiSampler` (not wired; symmetric with `FireChiSampler`) | 10 |
| `LunarEvents` (full-moon cue by id with vanilla fallback; eclipse messages) | 11 |
| `WaterPassiveHandler` | 12 |
| Spec 6 lunar blessing / Northern warrior night regen (inputs) | 4, 10 |
| Spec 7 full-moon ambient cue | 11 |

**2. Placeholder scan.** No "TBD", "TODO", "similar to Task N" or "add validation" — every step carries
its full code or exact command. Every test that guards a rule has a concrete break-and-restore step.

**3. Type consistency.** Contract signatures used verbatim: `WaterChiConditions.Inputs` field order;
`SourceReport(Set<SourceKind>, double)`; `canDraw(String, SourceReport)`; `volumeScale(SourceReport)`;
`freezeFor(MasteryTier, boolean)`; `meltTicks(float, boolean)`; `onWater(Target, boolean)` /
`onFreeze(Target)` / `onMelt(Target)`; `earnsAdept(Set<String>)`; `WaterProfiles.get/save(ServerPlayer…)`;
`scan(ServerPlayer, int)`; `inputsFor/multiplierFor/tick(ServerPlayer, ChiPool, int)`;
`HeldWaterTracker.set/clear/holdsLiquid/phaseOf`; `WaterRegistries.register(IEventBus)`;
`WaterConfig.register()`. Additions beyond the contract, each declared in its task's Produces block:
`LunarWatch`, `WaterIds`, `LunarCalendar.timeOfDay/dayIndex`, the two-argument `isEclipse` /
`multiplier` / `constructScale` / `negated` overloads, `WaterProfile.isStripped/hasOasisBlessing/pushPullWindowOpen`,
`WaterProfiles.toTag/fromTag/KEY`, `WaterSourceScanner.cached/forget/forgetAll/precipitationAt/classify`,
`WaterChiSampler.negatedNow/costMultiplierFor/constructScaleFor/lunarDayTime/inOrAdjacentWater/setNorthernWarriorSetCheck`,
`LunarEvents.announce/fullMoonSound/isWaterBender`, `WaterPassiveHandler.applyHealersTouch/applyConsumeBonus/checkAdeptPromotion/isLightning/standingInWater/inCombat`,
`WaterPassives.consumeHealBonus`, `HeldWaterTracker.clearAll`, `WaterConfig.FILE_NAME` and safe readers,
`WaterCreativeTab.WATER_TRIBES`, and the test helper `WaterTestPlayers`. Test counts: unit +91
(24 + 11 + 15 + 17 + 15 + 9), GameTests +15 (1 + 2 + 3 + 2 + 2 + 5).

## API verification

Checked with `javap` against `forge-1.20.1-47.4.23_mapped_official_1.20.1.jar` (official names, Forge
patches included), `javap` against `fmlcore-1.20.1-47.4.23.jar`, and the 1.20.1 `client-extra.jar` data
files. No reflection is used, so no SRG names are needed.

| Name | Where verified | Verdict |
|---|---|---|
| `DimensionType.moonPhase(long)` = `(int)(t/24000 % 8 + 8) % 8` | javap -c DimensionType | ✅ exact bytecode |
| `LevelTimeAccess.getMoonPhase()` → `dimensionType().moonPhase(dayTime())`; `MOON_BRIGHTNESS_PER_PHASE[0] = 1.0` (phase 0 = full) | javap -c LevelTimeAccess / DimensionType `<clinit>` | ✅ |
| `DimensionType.hasFixedTime()`, `fixedTime()`, `ultraWarm()` | javap DimensionType | ✅ |
| `Level.getDayTime()`, `getGameTime()`, `isRaining()`, `isRainingAt(BlockPos)`, `dimension()`, `Level.NETHER`, `damageSources()`, `isClientSide()` | javap Level | ✅ |
| `LevelReader.getBiome(BlockPos)` → `Holder<Biome>`; `BlockAndTintGetter.canSeeSky(BlockPos)` | javap | ✅ |
| `Holder.is(TagKey)`, `Holder.value()` | javap Holder | ✅ |
| `Biome.getPrecipitationAt(BlockPos)`, `Biome.Precipitation.{NONE,RAIN,SNOW}`, `getBaseTemperature()`; `getTemperature(BlockPos)` is **private** | javap -p Biome | ✅ (Plan D must use `getBaseTemperature`) |
| `ServerLevel.players()` → `List<ServerPlayer>` | javap ServerLevel | ✅ |
| `Player.PERSISTED_NBT_TAG = "PlayerPersisted"`; `Entity.getPersistentData()` | javap -constants Player / Entity | ✅ |
| `ServerPlayer.restoreFrom(ServerPlayer, boolean)` copies `PlayerPersisted` then calls `ForgeEventFactory.onPlayerClone` | javap -c ServerPlayer offsets 296-340 | ✅ (no Clone handler needed) |
| `Entity.saveWithoutId(CompoundTag)` writes `"ForgeData"` | javap -c Entity | ✅ |
| `ServerPlayer(MinecraftServer, ServerLevel, GameProfile)`, `ServerGamePacketListenerImpl(MinecraftServer, Connection, ServerPlayer)`, `Connection(PacketFlow)` | javap | ✅ |
| `ServerPlayer.serverLevel()`, `playNotifySound(SoundEvent, SoundSource, float, float)`, `sendSystemMessage(Component)`, `displayClientMessage(Component, boolean)` | javap ServerPlayer | ✅ |
| `ServerPlayer` 60-tick `spawnInvulnerableTime` in `hurt` | javap -c ServerPlayer | ✅ (why the GameTest uses `ForgeHooks.onLivingHurt`) |
| `LivingEntity.heal(float)`, `getHealth()`, `setHealth(float)`, `getMaxHealth()`, `isDeadOrDying()`, `getLastHurtByMob()`, `getLastHurtMob()` | javap LivingEntity | ✅ |
| `Entity.isInWater()`, `blockPosition()`, `getX/Y/Z()`, `getUUID()`, `level()`, `distanceToSqr(Entity)`, `moveTo(double,double,double,float,float)`, `tickCount` | javap Entity | ✅ |
| `Player.getInventory()`, `Inventory.getContainerSize()`, `getItem(int)` | javap | ✅ |
| `ItemStack.isEdible()`, `getItem()`, `isEmpty()`; `PotionItem`; `Items.BREAD/STONE/WATER_BUCKET` | javap | ✅ |
| `BlockPos.betweenClosed(BlockPos, BlockPos)`, `offset(int,int,int)`, `above()`, `below()`, `north/south/east/west()` | javap BlockPos | ✅ |
| `BlockGetter.getBlockState/getFluidState(BlockPos)`; `BlockStateBase.is(TagKey)`, `is(Block)` | javap | ✅ |
| `FluidState.is(TagKey)`, `isSource()`; `FluidTags.WATER` | javap | ✅ |
| `BlockTags.ICE` (= ice, packed_ice, blue_ice, frosted_ice), `LEAVES`, `CROPS` | javap BlockTags + client-extra data/minecraft/tags/blocks/ice.json | ✅ |
| `Blocks.WATER, SNOW, SNOW_BLOCK, POWDER_SNOW, WATER_CAULDRON, VINE, STONE` | javap Blocks | ✅ |
| `Tags.Biomes.IS_HOT`, `IS_COLD`, `IS_DRY` | javap Tags$Biomes | ✅ |
| `DamageSource.is(ResourceKey<DamageType>)`, `getDirectEntity()`; `DamageTypes.LIGHTNING_BOLT`; `DamageSources.lightningBolt()`, `generic()`; `LightningBolt` | javap | ✅ |
| `SoundEvents.AMETHYST_BLOCK_CHIME` (a `SoundEvent`), `SoundSource.AMBIENT` | javap | ✅ |
| `Component.translatable(String)` | javap Component | ✅ |
| `Registries.CREATIVE_MODE_TAB`; `CreativeModeTab.builder()`, `Builder.title/icon/displayItems/build`, `Output.accept(ItemLike)`, `shouldDisplay()`/`hasAnyItems()` | javap | ✅ |
| `ForgeRegistries.BLOCKS/ITEMS/ENTITY_TYPES/BLOCK_ENTITY_TYPES/SOUND_EVENTS`; `IForgeRegistry.containsKey/getValue/getKey` | javap | ✅ |
| `DeferredRegister.create(IForgeRegistry, String)`, `create(ResourceKey, String)`, `register(IEventBus)`, `getEntries()`; `RegistryObject.isPresent()/get()` | javap | ✅ |
| `ForgeConfigSpec.Builder.push/pop/comment(String...)/define(String, boolean)/defineInRange(String,int,int,int)/build`; `ConfigValue.get()/getDefault()`; `ForgeConfigSpec.isLoaded()` | javap | ✅ |
| `ModLoadingContext.registerConfig(Type, IConfigSpec, String)`; `ModConfig.getFileName()`; `ConfigTracker.trackConfig` throws on duplicate file name | javap fmlcore | ✅ |
| `ModConfigEvent.Loading`, `ModConfigEvent.getConfig()` | javap | ✅ |
| `GameTestServer.initServer` calls `ServerLifecycleHooks.handleServerAboutToStart` (SERVER configs load in GameTests) and sets clear weather | javap -c GameTestServer | ✅ |
| `GameTestBatchRunner` spacing: x + 5, z + 6 between structures | javap -c GameTestBatchRunner | ✅ |
| `GameTestHelper.setBlock(int,int,int,Block)`, `absolutePos`, `getLevel`, `assertTrue/assertFalse`, `succeed` | javap | ✅ |
| `ForgeHooks.onLivingHurt(LivingEntity, DamageSource, float)` → float | javap ForgeHooks | ✅ |
| `LivingHurtEvent.getSource/getAmount/setAmount`; `LivingEntityUseItemEvent.Finish` + `getItem()`; `LivingDeathEvent`; `PlayerEvent.PlayerLoggedOutEvent`; `ServerStoppedEvent` | javap | ✅ |
| `TickEvent.LevelTickEvent.level/side/phase`, `TickEvent.PlayerTickEvent.player/phase`; `LogicalSide.SERVER` | javap | ✅ |
| `CompoundTag.putBoolean/getBoolean/putLong/getLong/putString/getString/contains/getCompound/put` | javap CompoundTag | ✅ |
| `net.minecraft.util.Mth.floor(float)` (used only in the Task 7 break step) | tsrg `net/minecraft/util/Mth` | ✅ |

**UNVERIFIED:** none. One behavioural assumption is stated rather than verified by bytecode:
`ServerPlayer.saveWithoutId` on a detached (never-placed) test player completes without touching the
network (`WaterProfilesGameTests.waterProfileIsWrittenIntoSavedPlayerData`); if it throws, the Task 8
GameTest fails loudly rather than passing silently.
