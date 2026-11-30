package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.water.IceMeltData;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.gametest.GameTestHolder;

/**
 * Puts the shared world clock and weather back after every water batch that moves them.
 *
 * <p>The GameTest level is one world: a batch that leaves the clock on a lunar eclipse night
 * (water_eclipse) makes every later test read waterbending as negated. On the water branch that
 * batch happened to run last; once all four element suites ran together it ran before the default
 * batch and broke five healer's-touch tests. Batch order is not under our control, so each batch
 * that changes time or weather restores an ordinary, clear mid-morning when it ends.
 */
@GameTestHolder(AvatarBending.MODID)
public final class WaterBatchHygiene {
    private WaterBatchHygiene() {}

    private static void restore(ServerLevel level) {
        level.setDayTime(WaterGameTestSupport.ordinaryDayTime());
        level.setWeatherParameters(6000, 0, false, false);
        level.setRainLevel(0f);
        level.setThunderLevel(0f);
    }

    /**
     * Batches that place bent ice also leave melt entries in the level's shared queue; a later
     * batch's plot can sit on the same blocks, so the queue is emptied with the batch.
     */
    private static void forgetMelts(ServerLevel level) {
        IceMeltData.get(level).clear();
    }

    @AfterBatch(batch = WaterGameTestSupport.BATCH)
    public static void afterWater(ServerLevel level) {
        restore(level);
        forgetMelts(level);
    }

    @AfterBatch(batch = WaterGameTestSupport.BATCH_HARDENING)
    public static void afterHardening(ServerLevel level) {
        restore(level);
        forgetMelts(level);
    }

    @AfterBatch(batch = WaterGameTestSupport.BATCH_ECLIPSE)
    public static void afterEclipse(ServerLevel level) { restore(level); }

    @AfterBatch(batch = WaterGameTestSupport.BATCH_FULL_MOON)
    public static void afterFullMoon(ServerLevel level) { restore(level); }

    @AfterBatch(batch = WaterGameTestSupport.BATCH_RAIN)
    public static void afterRain(ServerLevel level) { restore(level); }

    @AfterBatch(batch = WaterGameTestSupport.BATCH_BLOOD_OFF)
    public static void afterBloodbendingOff(ServerLevel level) { restore(level); }
}
