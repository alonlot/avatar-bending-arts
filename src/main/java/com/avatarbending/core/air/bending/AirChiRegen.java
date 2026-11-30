package com.avatarbending.core.air.bending;

import com.avatarbending.core.ChiPool;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Air's chi regeneration (ruling R-CHIWIRE / R4B-CHIWIRE): element conditions (4A
 * {@code AirChiSampler.multiplier}: open sky, altitude, autumn, wind; enclosed / deep underground -
 * never zero) x the spiritual unreliability band ({@code SpiritualAwareness.regenMultiplier},
 * R-SPIRIT) x (1 + the clothing chi bonus, {@code AirClothingHandler.bonusFor(p).chiRegen()}: 4A
 * monk/nun robes), composed by {@link AirCastGate#regenMultiplier}. Sampled every
 * {@link #SAMPLE_EVERY} ticks like 1D's FireChiSampler and paid in one lump. Called from the one AIR
 * branch of {@code BenderCapability.tickPlayer} (drift E9, form C). MC-aware adapter.
 */
public final class AirChiRegen {
    /** The flat default rate every element started from. */
    public static final float BASE_REGEN_PER_TICK = 0.25f;
    public static final int SAMPLE_EVERY = 10;

    private AirChiRegen() {}

    public static void tickRegen(ServerPlayer player, ChiPool chi) {
        if (!samples(player.tickCount)) return;
        chi.tick(lump(), multiplierFor(player, player.getRandom().nextFloat()));
    }

    /** True on the ticks a sample is paid. */
    public static boolean samples(int tickCount) { return tickCount % SAMPLE_EVERY == 0; }

    /** What one sample pays at multiplier 1: the ten ticks it covers. */
    public static float lump() { return BASE_REGEN_PER_TICK * SAMPLE_EVERY; }

    /** This sample's multiplier for {@code player}; {@code roll} in [0,1] picks the band's value. */
    public static float multiplierFor(Player player, float roll) {
        return AirCastGate.regenMultiplier(AirLinks.chiConditions(player), AirLinks.attachment(player), roll,
                AirLinks.clothingChiRegen(player));
    }
}
