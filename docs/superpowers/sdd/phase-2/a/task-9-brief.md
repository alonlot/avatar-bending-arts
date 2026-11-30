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

