package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.ChiPool;
import com.avatarbending.core.water.WaterChiConditions;
import com.avatarbending.core.water.WaterChiSampler;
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
}
