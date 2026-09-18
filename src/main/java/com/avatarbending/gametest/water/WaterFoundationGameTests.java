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
