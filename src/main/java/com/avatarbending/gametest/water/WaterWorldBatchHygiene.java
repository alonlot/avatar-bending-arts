package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.gametest.GameTestHolder;

/**
 * Plan C's batch hygiene (AM-2; Plan D's {@code WaterBatchHygiene} is that lane's, R-INT-6). The
 * GameTest level is one world and batch order is not under our control, so every Plan C batch
 * that moves the clock puts back the same ordinary, clear mid-morning Plan D's batches restore.
 */
@GameTestHolder(AvatarBending.MODID)
public final class WaterWorldBatchHygiene {

    private WaterWorldBatchHygiene() {}

    private static void restore(ServerLevel level) {
        level.setDayTime(WaterGameTestSupport.ordinaryDayTime());
        level.setWeatherParameters(6000, 0, false, false);
        level.setRainLevel(0f);
        level.setThunderLevel(0f);
    }

    @AfterBatch(batch = SpiritOasisGameTests.BATCH_OFFERING_FULL)
    public static void afterOfferingFull(ServerLevel level) { restore(level); }

    @AfterBatch(batch = SpiritOasisGameTests.BATCH_TEACHES)
    public static void afterTeaches(ServerLevel level) { restore(level); }

    @AfterBatch(batch = SpiritOasisGameTests.BATCH_OTHER_NIGHT)
    public static void afterOtherNight(ServerLevel level) { restore(level); }

    @AfterBatch(batch = SpiritOasisGameTests.BATCH_NOON)
    public static void afterNoon(ServerLevel level) { restore(level); }

    @AfterBatch(batch = SpiritOasisGameTests.BATCH_COUNTER)
    public static void afterCounter(ServerLevel level) { restore(level); }

    @AfterBatch(batch = SpiritOasisGameTests.BATCH_BLOODBENDER)
    public static void afterBloodbender(ServerLevel level) { restore(level); }

    @AfterBatch(batch = SpiritOasisGameTests.BATCH_KOI)
    public static void afterKoi(ServerLevel level) { restore(level); }

    @AfterBatch(batch = WaterStructureTemplateGameTests.BATCH_OASIS_MOON)
    public static void afterOasisTemplateMoon(ServerLevel level) { restore(level); }
}
