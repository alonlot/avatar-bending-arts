package com.avatarbending.world.earth;

import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.earth.EarthChiConditions;
import com.avatarbending.core.earth.SeismicFidelity;
import net.minecraft.server.level.ServerPlayer;

/**
 * What Plan 3B wires into chi regeneration and its cast gate. {@code BenderCapability}'s EARTH
 * regen branch calls {@link #regenMultiplier(ServerPlayer, BenderState)}; negation is enforced at
 * cast time by {@code EarthCastGate}.
 */
public final class EarthChiSampler {
    private EarthChiSampler() {}

    public static float regenMultiplier(ServerPlayer player) {
        return EarthChiConditions.regenMultiplier(EarthGroundSampler.sample(player));
    }

    /**
     * Earth's chi-regeneration multiplier for {@code BenderCapability}'s per-tick regen line (earth
     * spec passives "Ground contact", "Bare feet", "Spring"): {@code EarthChiConditions} over the
     * ground {@code EarthPlayerTracker} caches each tick (no fresh 6-neighbour sample per tick).
     * Exactly 1.0 for every other element. Added by Plan 3B Task 5.
     */
    public static float regenMultiplier(ServerPlayer player, BenderState state) {
        if (state.getElement() != Element.EARTH) return 1.0f;
        return EarthChiConditions.regenMultiplier(EarthPlayerTracker.ground(player));
    }

    public static float rangeMultiplier(ServerPlayer player) {
        return EarthChiConditions.rangeMultiplier(EarthGroundSampler.sample(player));
    }

    /** Fully enclosed in metal (metalbenders exempt) or in platinum (no one exempt). */
    public static boolean negated(ServerPlayer player) {
        return EarthChiConditions.negated(EarthGroundSampler.sample(player));
    }

    public static SeismicFidelity seismic(ServerPlayer player) {
        return SeismicFidelity.of(EarthGroundSampler.sample(player));
    }

    public static float maxChiBonus(ServerPlayer player) {
        return EarthChiConditions.maxChiBonus(EarthGroundSampler.sample(player));
    }
}
