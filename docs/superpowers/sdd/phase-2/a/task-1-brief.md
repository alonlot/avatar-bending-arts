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

