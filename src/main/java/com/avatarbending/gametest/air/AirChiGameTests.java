package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.air.AirChiConditions;
import com.avatarbending.core.air.AirChiSampler;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirChiGameTests {

    private AirChiGameTests() {}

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
