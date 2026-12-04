package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.gametest.world.WorldgenGameTest;
import com.avatarbending.config.WaterConfig;
import com.avatarbending.core.ChiPool;
import com.avatarbending.core.water.LunarCalendar;
import com.avatarbending.core.water.WaterChiConditions;
import com.avatarbending.core.water.WaterChiSampler;
import com.avatarbending.core.water.WaterSourceRules;
import com.avatarbending.core.water.WaterSourceRules.SourceKind;
import com.avatarbending.core.water.WaterSourceScanner;
import com.avatarbending.gametest.AbilityGameTestSupport;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/**
 * Plan A Tasks 9-10: the source scanner and the chi sampler against a real level.
 *
 * <p>Isolation between tests: the dry spot (12, 1, 6) is more than DEFAULT_RADIUS (5) blocks from
 * any water placed at x <= 6 in this structure, and GameTestBatchRunner lays neighbouring
 * structures out at least 5 (x) / 6 (z) blocks apart. That only holds because every test in this
 * class starts in the same tick (one batch, one layout pass): a test started later, or from a
 * different batch, may be placed closer, or may find water left behind by an earlier structure.
 * Tests that must not depend on time or weather pin both via {@link WaterTestPlayers#pinned}, which
 * runs synchronously so tests starting in the same tick cannot see each other's pinned world.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterSourceGameTests {

    private static final long NOON = 6000L; // day 0, clear sun: no night, no eclipse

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

        // Pinned clear: the dry-ground report would also contain RAIN if a storm happened to run.
        WaterTestPlayers.pinned(helper, NOON, false, () -> {
            WaterSourceRules.SourceReport report =
                    WaterSourceScanner.scan(player, WaterSourceScanner.DEFAULT_RADIUS);

            helper.assertTrue(report.kinds().equals(EnumSet.of(SourceKind.CONDENSATION)),
                    "dry overworld ground must report only CONDENSATION, got " + report.kinds());
            helper.assertTrue(WaterSourceRules.canDraw("ice_claws", report),
                    "Ice Claws works off condensation alone");
            helper.assertFalse(WaterSourceRules.canDraw("water_whip", report),
                    "Water Whip must not work with no source in range");
        });
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void samplerSeesWaterContactAndSources(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        helper.setBlock(3, 1, 3, Blocks.WATER);
        ServerPlayer wet = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 3, 1, 3);
        ServerPlayer dry = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 12, 1, 6);

        WaterTestPlayers.pinned(helper, NOON, false, () -> {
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
        });
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void samplerTickRegeneratesChi(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        helper.setBlock(3, 1, 3, Blocks.WATER);
        ServerPlayer wet = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 3, 1, 3);
        ChiPool chi = new ChiPool(100f);
        chi.setAbsolute(10f);

        WaterTestPlayers.pinned(helper, NOON, false, () -> WaterChiSampler.tick(wet, chi, 10));

        helper.assertTrue(chi.get() > 10f,
                "ten ticks of water chi sampling must regenerate chi, got " + chi.get());
        helper.succeed();
    }

    /** Night is stronger than noon, all else equal (same player, same spot, same sources). */
    @GameTest(template = "empty")
    public static void samplerNightMultiplierBeatsNoon(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        ServerPlayer player = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 12, 1, 6);
        long dayOne = LunarCalendar.DAY_LENGTH; // day 1: not a full moon, never an eclipse
        float[] noon = new float[1];
        float[] night = new float[1];

        WaterTestPlayers.pinned(helper, dayOne + 6000L, false,
                () -> noon[0] = WaterChiSampler.multiplierFor(player));
        WaterTestPlayers.pinned(helper, dayOne + LunarCalendar.MIDNIGHT, false,
                () -> night[0] = WaterChiSampler.multiplierFor(player));

        helper.assertTrue(noon[0] > 0f, "setup: noon on day 1 must not be negated, got " + noon[0]);
        helper.assertTrue(night[0] > noon[0],
                "the night multiplier must exceed the noon one (night=" + night[0] + ", noon=" + noon[0] + ")");
        helper.succeed();
    }

    /**
     * The first eclipse day under the default period (8) is day 56: full-moon index 7, and
     * 7 % 8 == 8 - 1 (LunarEclipseSchedule). The day is derived from the configured period so the
     * test stays valid if the config default changes.
     */
    @GameTest(template = "empty")
    public static void samplerEclipseWindowNegatesAndZeroesMultiplier(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        helper.setBlock(3, 1, 3, Blocks.WATER);
        ServerPlayer player = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 3, 1, 3);
        long eclipseDay = 8L * (WaterConfig.eclipsePeriod() - 1L);
        long dayStart = eclipseDay * LunarCalendar.DAY_LENGTH;

        WaterTestPlayers.pinned(helper, dayStart + LunarCalendar.MIDNIGHT, false, () -> {
            helper.assertTrue(WaterChiSampler.negatedNow(player),
                    "mid-eclipse (day " + eclipseDay + ", t=18000) must be negated");
            helper.assertTrue(WaterChiSampler.multiplierFor(player) == 0f,
                    "the chi multiplier must be 0 during the eclipse, got " + WaterChiSampler.multiplierFor(player));
            helper.assertTrue(WaterChiSampler.constructScaleFor(player) == 0f,
                    "constructs collapse during the eclipse, got " + WaterChiSampler.constructScaleFor(player));
        });
        WaterTestPlayers.pinned(helper, dayStart + 6000L, false, () -> {
            helper.assertFalse(WaterChiSampler.negatedNow(player),
                    "noon of the eclipse day is outside the window, so not negated");
            helper.assertTrue(WaterChiSampler.multiplierFor(player) > 0f,
                    "the multiplier must be positive outside the eclipse window");
        });
        helper.succeed();
    }

    // ------------------------------------------------------------------ classify / scan branches

    private record ClassifyCase(String name, BlockState state, FluidState fluid, SourceKind expected) {}

    private static ClassifyCase dry(String name, BlockState state, SourceKind expected) {
        return new ClassifyCase(name, state, Fluids.EMPTY.defaultFluidState(), expected);
    }

    @GameTest(template = "empty")
    public static void classifyMapsEveryBlockKind(GameTestHelper helper) {
        BlockState flowing = Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 3);
        List<ClassifyCase> cases = List.of(
                new ClassifyCase("water source", Blocks.WATER.defaultBlockState(),
                        Fluids.WATER.getSource(false), SourceKind.WATER_SOURCE),
                new ClassifyCase("flowing water", flowing, flowing.getFluidState(), SourceKind.FLOWING_WATER),
                dry("ice", Blocks.ICE.defaultBlockState(), SourceKind.ICE),
                dry("packed ice", Blocks.PACKED_ICE.defaultBlockState(), SourceKind.ICE),
                dry("blue ice", Blocks.BLUE_ICE.defaultBlockState(), SourceKind.ICE),
                dry("snow layer", Blocks.SNOW.defaultBlockState(), SourceKind.SNOW),
                dry("snow block", Blocks.SNOW_BLOCK.defaultBlockState(), SourceKind.SNOW),
                dry("powder snow", Blocks.POWDER_SNOW.defaultBlockState(), SourceKind.SNOW),
                dry("water cauldron", Blocks.WATER_CAULDRON.defaultBlockState(), SourceKind.CAULDRON),
                dry("leaves", Blocks.OAK_LEAVES.defaultBlockState(), SourceKind.PLANT),
                dry("crop", Blocks.WHEAT.defaultBlockState(), SourceKind.PLANT),
                dry("vine", Blocks.VINE.defaultBlockState(), SourceKind.PLANT),
                dry("stone", Blocks.STONE.defaultBlockState(), null),
                dry("air", Blocks.AIR.defaultBlockState(), null),
                new ClassifyCase("lava", Blocks.LAVA.defaultBlockState(), Fluids.LAVA.getSource(false), null));

        List<String> wrong = new ArrayList<>();
        for (ClassifyCase c : cases) {
            SourceKind got = WaterSourceScanner.classify(c.state(), c.fluid());
            if (got != c.expected()) wrong.add(c.name() + ": expected " + c.expected() + " got " + got);
        }
        helper.assertTrue(wrong.isEmpty(), "classify mismatches: " + wrong);
        helper.succeed();
    }

    // Not covered here: the WATER_SKIN branch with the real item (the avatarbending:water_skin item
    // does not exist until Plan B); WaterHardeningGameTests covers it through the skin seam.

    /**
     * The RAIN branch of scan(). The plot sits under natural terrain (ruling R-INT-5), so the
     * player is stood above the real surface for open sky; the same player inside the plot, in the
     * same rain, sees no rain. The column's biome is pinned to plains (it precipitates) and put back.
     */
    @WorldgenGameTest("needs natural rock above the plot: it reads sky light (dark / indoors / no sky), and a roof the test builds is not lit until a later tick")
    @GameTest(template = "empty", batch = WaterGameTestSupport.BATCH_RAIN)
    public static void rainUnderOpenSkyIsASourceAndUnderRockIsNot(GameTestHelper helper) {
        WaterGameTestSupport.rainyDay(helper);
        ServerLevel level = helper.getLevel();
        int relY = AbilityGameTestSupport.relYAboveSurface(helper, 8, 6, 3);
        BlockPos sky = helper.absolutePos(new BlockPos(8, relY, 6));
        String original = level.getBiome(sky).unwrapKey().map(k -> k.location().toString()).orElse("minecraft:plains");
        fillBiome(helper, sky, "minecraft:plains");
        try {
            ServerPlayer open = WaterTestPlayers.detached(helper);
            open.moveTo(sky.getX() + 0.5, sky.getY(), sky.getZ() + 0.5, 0f, 0f);
            helper.assertTrue(level.isRaining(), "setup: it must be raining");
            helper.assertTrue(level.canSeeSky(sky.above()), "setup: the spot above the surface must see the sky");
            helper.assertTrue(WaterSourceScanner.precipitationAt(level, sky.above()) == Biome.Precipitation.RAIN,
                    "plains rain must read as RAIN, got " + WaterSourceScanner.precipitationAt(level, sky.above()));
            WaterSourceRules.SourceReport report = WaterSourceScanner.scan(open, WaterSourceScanner.DEFAULT_RADIUS);
            helper.assertTrue(report.has(SourceKind.RAIN), "rain under open sky is a source, got " + report.kinds());

            WaterTestPlayers.buildFloor(helper, Blocks.STONE);
            ServerPlayer underground = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 8, 1, 6);
            helper.assertFalse(WaterSourceScanner.scan(underground, WaterSourceScanner.DEFAULT_RADIUS).has(SourceKind.RAIN),
                    "rain does not reach a bender under rock");
        } finally {
            fillBiome(helper, sky, original);
        }
        helper.succeed();
    }

    /** One 4x4x4 biome cell around {@code center} (vanilla /fillbiome). */
    private static void fillBiome(GameTestHelper helper, BlockPos center, String biomeId) {
        MinecraftServer server = helper.getLevel().getServer();
        BlockPos a = center.offset(-2, -2, -2);
        BlockPos b = center.offset(2, 4, 2);
        int ok = server.getCommands().performPrefixedCommand(
                server.createCommandSourceStack().withSuppressedOutput().withPermission(4),
                "fillbiome " + a.getX() + " " + a.getY() + " " + a.getZ() + " "
                        + b.getX() + " " + b.getY() + " " + b.getZ() + " " + biomeId);
        helper.assertTrue(ok > 0, "setup: /fillbiome " + biomeId + " must succeed");
    }

    @GameTest(template = "empty")
    public static void scanFindsFlowingWaterAsBulk(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        helper.setBlock(5, 1, 3, Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 2));
        ServerPlayer player = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 3, 1, 3);

        WaterSourceRules.SourceReport report = WaterSourceScanner.scan(player, WaterSourceScanner.DEFAULT_RADIUS);

        helper.assertTrue(report.has(SourceKind.FLOWING_WATER) && !report.has(SourceKind.WATER_SOURCE),
                "a flowing water block must be FLOWING_WATER, got " + report.kinds());
        helper.assertTrue(report.hasBulk(), "flowing water is a bulk source");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void scanRadiusBoundary(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        int r = WaterSourceScanner.DEFAULT_RADIUS;
        ServerPlayer player = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 3, 1, 3);
        helper.setBlock(3 + r + 1, 1, 3, Blocks.WATER);

        helper.assertFalse(WaterSourceScanner.scan(player, r).has(SourceKind.WATER_SOURCE),
                "water at distance " + (r + 1) + " is outside the default radius " + r);
        helper.setBlock(3 + r, 1, 3, Blocks.WATER);
        WaterSourceRules.SourceReport edge = WaterSourceScanner.scan(player, r);
        helper.assertTrue(edge.has(SourceKind.WATER_SOURCE),
                "water at distance " + r + " is inside the default radius, got " + edge.kinds());
        helper.assertTrue(Math.abs(edge.nearestDistance() - Math.sqrt(r * r + 0.25)) < 0.01,
                "the nearest distance to the boundary water block centre is sqrt(" + r + "^2 + 0.5^2), got " + edge.nearestDistance());

        helper.succeed();
    }

    /** The radius is clamped to MAX_RADIUS: a huge request sees water at MAX but not MAX + 1. */
    @GameTest(template = "empty")
    public static void scanRadiusIsClampedToMax(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        int max = WaterSourceScanner.MAX_RADIUS;
        ServerPlayer player = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 1, 1, 6);
        helper.setBlock(1 + max + 1, 1, 6, Blocks.WATER);
        helper.assertFalse(WaterSourceScanner.scan(player, 1000).has(SourceKind.WATER_SOURCE),
                "radius must be clamped to " + max + ": water at " + (max + 1) + " must not be found");
        helper.setBlock(1 + max, 1, 6, Blocks.WATER);
        helper.assertTrue(WaterSourceScanner.scan(player, 1000).has(SourceKind.WATER_SOURCE),
                "water at the clamped maximum radius " + max + " must be found");
        helper.succeed();
    }

    // ------------------------------------------------------------------ cached()

    @GameTest(template = "empty")
    public static void cachedIsThrottledThenExpires(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        ServerPlayer player = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 3, 1, 3);

        helper.assertFalse(WaterSourceScanner.cached(player).has(SourceKind.WATER_SOURCE),
                "setup: no water yet");
        helper.setBlock(4, 1, 3, Blocks.WATER);
        helper.assertFalse(WaterSourceScanner.cached(player).has(SourceKind.WATER_SOURCE),
                "within the " + WaterSourceScanner.RESCAN_INTERVAL_TICKS
                        + "-tick window the cached (stale) report must be returned");

        helper.runAfterDelay(WaterSourceScanner.RESCAN_INTERVAL_TICKS + 1, () -> {
            helper.assertTrue(WaterSourceScanner.cached(player).has(SourceKind.WATER_SOURCE),
                    "after the window the report must be rescanned and see the water");
            WaterSourceScanner.forget(player.getUUID());
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void forgetForcesARescan(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        ServerPlayer player = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 3, 1, 3);

        WaterSourceScanner.cached(player);
        helper.setBlock(4, 1, 3, Blocks.WATER);
        helper.assertFalse(WaterSourceScanner.cached(player).has(SourceKind.WATER_SOURCE),
                "setup: the report is stale inside the window");

        WaterSourceScanner.forget(player.getUUID());

        helper.assertTrue(WaterSourceScanner.cached(player).has(SourceKind.WATER_SOURCE),
                "after forget(uuid) the next cached() must rescan");
        WaterSourceScanner.forget(player.getUUID());
        helper.succeed();
    }

    /** A teleported player must not get the report from where they used to stand. */
    @GameTest(template = "empty")
    public static void cachedRescansWhenThePlayerMoves(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        ServerPlayer player = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 1, 1, 2);
        helper.setBlock(1 + 5, 1, 8, Blocks.WATER); // dx 5, dz 6 from the start: out of range there
        helper.assertFalse(WaterSourceScanner.cached(player).has(SourceKind.WATER_SOURCE),
                "setup: the start spot sees no water");

        WaterTestPlayers.at(player, helper, 2, 1, 2); // 1 block: the cached report may stand
        helper.assertFalse(WaterSourceScanner.cached(player).has(SourceKind.WATER_SOURCE),
                "a 1-block step must keep using the cached report");

        WaterTestPlayers.at(player, helper, 5, 1, 7); // >2 blocks, next to the water
        helper.assertTrue(WaterSourceScanner.cached(player).has(SourceKind.WATER_SOURCE),
                "moving more than 2 blocks must invalidate the cached report");
        WaterSourceScanner.forget(player.getUUID());
        helper.succeed();
    }

    /** Stepping into water must count at once, even though the cached source report is stale. */
    @GameTest(template = "empty")
    public static void samplerCountsWaterContactDespiteStaleSourceCache(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        ServerPlayer player = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 3, 1, 3);

        WaterTestPlayers.pinned(helper, NOON, false, () -> {
            helper.assertFalse(WaterChiSampler.inputsFor(player).anySourceInRange(),
                    "setup: dry spot, and the report is now cached");
            helper.setBlock(3, 1, 3, Blocks.WATER); // the player steps into water; the cache is stale
            WaterChiConditions.Inputs in = WaterChiSampler.inputsFor(player);
            helper.assertTrue(in.inOrAdjacentWater(), "setup: the player is in water now");
            helper.assertTrue(in.anySourceInRange(),
                    "standing in water is a source in range even if the cached report predates it");
        });
        WaterSourceScanner.forget(player.getUUID());
        helper.succeed();
    }
}
