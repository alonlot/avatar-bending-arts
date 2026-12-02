package com.avatarbending.core.fire;

import com.avatarbending.core.ChiPool;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.Tags;

/**
 * Gathers the world state FireChiConditions needs and feeds the result into a player's
 * ChiPool.tick(). The only place fire's chi conditions touch Minecraft types (the sun/day maths
 * itself is the pure {@link FireSunClock}); FireDamage reuses sunHeight() and isEclipseNow() so
 * the two calculations never drift apart.
 *
 * <p>Rulings (Plan 1D tasks 3-5): (1) the base regeneration is 0.25 chi/tick, identical to
 * every other element's (BenderCapability), so a neutral dawn regenerates exactly as before and
 * only the conditions differ - the plan text said 0.2; (2) rain and snow only count when the
 * player is actually exposed to the sky - standing under a roof in a storm is not "in the rain";
 * (3) a dimension without sky light (the Nether, the End) has no sun: sun height reads 0 and
 * there is no eclipse there, so the Nether's own bonus is not cancelled by an overworld calendar
 * event; (4) the full-moon penalty needs a sky AND night ({@link
 * FireChiConditions#fullMoonPenaltyApplies}, ruling R-SUNLESS): not in the Nether/End and not in
 * daylight on the full-moon day.
 */
public final class FireChiSampler {
    private static final int SCAN_RADIUS = 3;
    /** Same base rate as the non-fire branch in BenderCapability.tickPlayer. */
    public static final float BASE_REGEN_PER_TICK = 0.25f;

    private FireChiSampler() {}

    /**
     * The per-tick entry point (called every server tick for a firebender by
     * BenderCapability): regenerates only on the sampling ticks, ten ticks' worth at once.
     */
    public static void tickRegen(ServerPlayer player, ChiPool chi) {
        if (FireChiConditions.isSampleTick(player.tickCount)) {
            tick(player, chi, FireChiConditions.SAMPLE_PERIOD_TICKS);
            if (ChiliBuff.isActive(player)) {
                float base = BASE_REGEN_PER_TICK * FireChiConditions.SAMPLE_PERIOD_TICKS;
                chi.tick(ChiliBuff.bonusRegen(base), multiplierFor(player));
            }
        }
    }

    public static void tick(ServerPlayer player, ChiPool chi, int ticksElapsed) {
        chi.tick(BASE_REGEN_PER_TICK * ticksElapsed, multiplierFor(player));
    }

    public static float multiplierFor(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos pos = player.blockPosition();
        boolean exposed = level.canSeeSky(pos);
        boolean rain = level.isRainingAt(pos);
        boolean snow = level.isRaining() && exposed
                && level.getBiome(pos).value().coldEnoughToSnow(pos);

        float sunHeight = sunHeight(level);
        FireChiConditions.Inputs inputs = new FireChiConditions.Inputs(
                sunHeight,
                level.getBiome(pos).is(Tags.Biomes.IS_HOT),
                level.getBiome(pos).is(Tags.Biomes.IS_COLD),
                nearFireOrLava(level, pos),
                level.dimension() == Level.NETHER,
                rain,
                snow,
                player.isInWater(),
                FireChiConditions.fullMoonPenaltyApplies(level.dimensionType().hasSkyLight(),
                        level.getMoonPhase() == 0, sunHeight),
                isEclipseNow(level),
                BreathOfFireHandler.isActive(player));

        return FireChiConditions.multiplier(inputs);
    }

    /** -1 (midnight) .. 1 (noon); 0 in a dimension with no sun. */
    public static float sunHeight(ServerLevel level) {
        if (!level.dimensionType().hasSkyLight()) return 0f;
        return FireSunClock.sunHeight(level.getDayTime());
    }

    /** True during a scheduled solar eclipse day ({@link SolarEclipseSchedule}); never in a sunless dimension. */
    public static boolean isEclipseNow(ServerLevel level) {
        if (!level.dimensionType().hasSkyLight()) return false;
        return SolarEclipseSchedule.isEclipseDay(FireSunClock.dayCount(level.getDayTime()));
    }

    private static boolean nearFireOrLava(ServerLevel level, BlockPos center) {
        for (BlockPos pos : BlockPos.betweenClosed(
                center.offset(-SCAN_RADIUS, -SCAN_RADIUS, -SCAN_RADIUS),
                center.offset(SCAN_RADIUS, SCAN_RADIUS, SCAN_RADIUS))) {
            if (!level.hasChunkAt(pos)) continue;
            if (level.getBlockState(pos).is(BlockTags.FIRE)) return true;
            if (level.getFluidState(pos).is(FluidTags.LAVA)) return true;
        }
        return false;
    }
}
