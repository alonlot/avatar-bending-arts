package com.avatarbending.core.air;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;

/**
 * Reads the world into {@link AirChiConditions.Inputs}. Ruling R-CHIWIRE: built and tested here,
 * wired into chi regen by Plan 4B after Plan 1D's chi line lands. MC-aware, server-safe.
 */
public final class AirChiSampler {
    /** "Fully enclosed" = no sky light reaches the eyes at all. */
    public static final int ENCLOSED_SKY_LIGHT_MAX = 0;
    private static final long TICKS_PER_DAY = 24000L;

    private AirChiSampler() {}

    public static AirChiConditions.Inputs sample(Player player) {
        Level level = player.level();
        BlockPos eye = BlockPos.containing(player.getEyePosition());
        boolean openSky = level.canSeeSky(eye);
        int wind = !openSky ? 0 : level.isThundering() ? 2 : level.isRaining() ? 1 : 0;
        boolean enclosed = !openSky && level.getBrightness(LightLayer.SKY, eye) <= ENCLOSED_SKY_LIGHT_MAX;
        double sea = level.getSeaLevel();
        boolean autumn = AirSeason.isAutumn(level.getDayTime() / TICKS_PER_DAY);
        return new AirChiConditions.Inputs(openSky, player.getY() - sea, autumn, wind, enclosed,
                sea - player.getY());
    }

    public static float multiplier(Player player) {
        return AirChiConditions.multiplier(sample(player));
    }
}
