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

