package com.avatarbending.world.earth;

import com.avatarbending.core.earth.EarthChiConditions;
import com.avatarbending.core.earth.SeismicFidelity;
import net.minecraft.server.level.ServerPlayer;

/**
 * What Plan 3B wires into chi regeneration and its cast hook. Not wired in 3A: Plan 1D is
 * rewriting BenderCapability's regen line; after that merge 3B adds one EARTH branch calling
 * {@link #regenMultiplier}. Negation and range scaling are likewise enforced by 3B's cast hook.
 */
public final class EarthChiSampler {
    private EarthChiSampler() {}

    public static float regenMultiplier(ServerPlayer player) {
        return EarthChiConditions.regenMultiplier(EarthGroundSampler.sample(player));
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
