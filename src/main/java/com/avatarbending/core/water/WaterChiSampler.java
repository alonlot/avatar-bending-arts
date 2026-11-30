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

    /**
     * The ability-cost multiplier (water spec 2.1: cost drops at full-moon night). It does not look
     * at the eclipse or the koi-harm strip, so callers must gate on {@link #negatedNow} first: a
     * negated bender cannot cast at all, and this value would otherwise still read as a discount.
     */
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
        return inputsFor(player, WaterSourceScanner.cached(player));
    }

    /** As {@link #inputsFor(ServerPlayer)} with a source report the caller already has (one scan per cast). */
    public static WaterChiConditions.Inputs inputsFor(ServerPlayer player, WaterSourceRules.SourceReport sources) {
        ServerLevel level = player.serverLevel();
        BlockPos pos = player.blockPosition();
        long dayTime = lunarDayTime(level);
        Holder<Biome> biome = level.getBiome(pos);
        Biome.Precipitation weather = WaterSourceScanner.precipitationAt(level, pos.above());
        WaterProfile profile = WaterProfiles.get(player);
        boolean inOrAdjacent = inOrAdjacentWater(player);

        return new WaterChiConditions.Inputs(
                dayTime,
                weather == Biome.Precipitation.RAIN,
                weather == Biome.Precipitation.SNOW,
                biome.is(Tags.Biomes.IS_COLD),
                biome.is(Tags.Biomes.IS_HOT) || biome.is(Tags.Biomes.IS_DRY),
                level.dimension() == Level.NETHER,
                inOrAdjacent,
                // Standing in or beside water is a source in itself; the cached report may predate
                // the step into the water.
                sources.hasBulk() || inOrAdjacent,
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
