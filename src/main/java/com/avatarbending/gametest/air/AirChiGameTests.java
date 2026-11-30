package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.air.AirChiConditions;
import com.avatarbending.core.air.AirChiSampler;
import com.avatarbending.gametest.AbilityGameTestSupport;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirChiGameTests {

    /** Batch of the tests that change the weather; restored by {@link #restoreWeather} (R-INT-6). */
    public static final String BATCH_WEATHER = "air_weather";

    private AirChiGameTests() {}

    private static void weather(ServerLevel level, boolean rain, boolean thunder) {
        level.setWeatherParameters(rain ? 0 : 6000, rain ? 6000 : 0, rain, thunder);
        // isRaining/isThundering read the smoothed levels, which setWeatherParameters only ramps.
        level.setRainLevel(rain ? 1f : 0f);
        level.setThunderLevel(thunder ? 1f : 0f);
    }

    @AfterBatch(batch = BATCH_WEATHER)
    public static void restoreWeather(ServerLevel level) {
        weather(level, false, false);
    }

    /**
     * Batch-2 review n5: rain and thunder stand in for wind, and wind only reaches a player under
     * open sky. The open player stands above the real surface (the plot is under terrain, R-INT-5);
     * the covered one stands in the plot under a stone roof.
     */
    @GameTest(template = "empty", batch = BATCH_WEATHER, timeoutTicks = 100)
    public static void windOnlyCountsUnderOpenSky(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        for (int x = 9; x <= 11; x++)
            for (int z = 4; z <= 6; z++)
                helper.setBlock(x, 3, z, Blocks.STONE);
        ServerPlayer open = AirTestSupport.placedPlayer(helper, 3,
                AbilityGameTestSupport.relYAboveSurface(helper, 3, 5, 2), 5, 0f, 0f);
        ServerPlayer covered = AirTestSupport.placedPlayer(helper, 10, 1, 5, 0f, 0f);

        helper.succeedWhen(() -> {
            ServerLevel level = helper.getLevel();
            weather(level, true, true);
            AirChiConditions.Inputs openThunder = AirChiSampler.sample(open);
            AirChiConditions.Inputs coveredThunder = AirChiSampler.sample(covered);
            weather(level, true, false);
            AirChiConditions.Inputs openRain = AirChiSampler.sample(open);
            AirChiConditions.Inputs coveredRain = AirChiSampler.sample(covered);

            helper.assertTrue(openThunder.openSky(), "precondition: the open player sees the sky");
            helper.assertFalse(coveredThunder.openSky(), "precondition: the roof hides the sky");
            helper.assertTrue(openThunder.windLevel() == 2, "thunder is strong wind under open sky (got "
                    + openThunder.windLevel() + ")");
            helper.assertTrue(openRain.windLevel() == 1, "rain is light wind under open sky (got "
                    + openRain.windLevel() + ")");
            helper.assertTrue(coveredThunder.windLevel() == 0 && coveredRain.windLevel() == 0,
                    "no wind reaches a covered player (got " + coveredThunder.windLevel() + "/"
                            + coveredRain.windLevel() + ")");
        });
    }

    /**
     * A player sealed in a stone box reads as enclosed and gets less chi than one under open sky,
     * but still more than zero. Sky light is recomputed by the light engine a few ticks after the
     * blocks are placed, hence succeedWhen.
     */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void sealedRoomReducesAirChiButNeverNegatesIt(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        for (int x = 9; x <= 11; x++)
            for (int y = 1; y <= 3; y++)
                for (int z = 4; z <= 6; z++)
                    if (!(x == 10 && z == 5 && y <= 2)) helper.setBlock(x, y, z, Blocks.STONE);

        // The plot is underground (near y=-60 under natural terrain), so the open-sky player stands
        // above the real surface; the sealed one is in the stone box in the plot.
        ServerPlayer open = AirTestSupport.placedPlayer(helper, 3,
                com.avatarbending.gametest.AbilityGameTestSupport.relYAboveSurface(helper, 3, 5, 2), 5, 0f, 0f);
        ServerPlayer sealed = AirTestSupport.placedPlayer(helper, 10, 1, 5, 0f, 0f);

        helper.succeedWhen(() -> {
            AirChiConditions.Inputs openIn = AirChiSampler.sample(open);
            AirChiConditions.Inputs sealedIn = AirChiSampler.sample(sealed);
            helper.assertTrue(openIn.openSky(), "precondition: the test lane must see the sky; eye "
                    + open.getEyePosition() + " heightmap " + open.level().getHeight(
                    net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, open.getBlockX(), open.getBlockZ()));
            helper.assertFalse(sealedIn.openSky(), "the stone roof hides the sky");
            helper.assertTrue(sealedIn.enclosed(), "no sky light reaches the sealed player");
            float o = AirChiSampler.multiplier(open);
            float s = AirChiSampler.multiplier(sealed);
            helper.assertTrue(s < o, "sealed chi (" + s + ") must be below open-sky chi (" + o + ")");
            helper.assertTrue(s >= AirChiConditions.FLOOR, "air is never negated");
        });
    }
}
